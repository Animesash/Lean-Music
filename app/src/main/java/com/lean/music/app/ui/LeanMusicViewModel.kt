package com.lean.music.app.ui

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.lean.music.app.R
import com.lean.music.app.data.MusicRepository
import com.lean.music.app.data.OnboardingPreferences
import com.lean.music.app.data.Track
import com.lean.music.app.data.toMediaItem
import com.lean.music.app.playback.MusicService
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Version-aware state of the audio-permission flow. */
enum class PermissionUiState {
    /** Permission is being evaluated (initial state). */
    Checking,

    /** First launch: explain why access is needed, then show the system dialog. */
    Rationale,

    /** Previously denied: clear message with a retry action. */
    Denied,

    Granted,
}

/** States of the offline library scan. */
sealed interface LibraryUiState {
    data object Idle : LibraryUiState
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data class Error(val message: String) : LibraryUiState
    data class Content(val tracks: List<Track>) : LibraryUiState
}

/**
 * Owns the library scan, the permission state and the connection to the
 * playback [MediaController] (which talks to [MusicService]).
 *
 * The controller is released in [onCleared]; the player itself lives and is
 * released inside the service, so background playback survives this ViewModel.
 */
@OptIn(markerClass = [UnstableApi::class])
class LeanMusicViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository = MusicRepository(application)
    private val onboarding = OnboardingPreferences(application)

    private val _permissionState = MutableStateFlow(PermissionUiState.Checking)
    val permissionState: StateFlow<PermissionUiState> = _permissionState.asStateFlow()

    /** null until the local onboarding flag is read, then false (show) / true (skip). */
    private val _onboardingCompleted = MutableStateFlow<Boolean?>(null)
    val onboardingCompleted: StateFlow<Boolean?> = _onboardingCompleted.asStateFlow()

    private val _library = MutableStateFlow<LibraryUiState>(LibraryUiState.Idle)
    val library: StateFlow<LibraryUiState> = _library.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /** Current playback position (ms) — feeds the mini-player progress bar. */
    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    /** Whether the full-screen player overlay is currently shown. */
    private val _isFullPlayerOpen = MutableStateFlow(false)
    val isFullPlayerOpen: StateFlow<Boolean> = _isFullPlayerOpen.asStateFlow()

    /** One-shot messages (e.g. "file can't be played") shown as snackbars. */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    /** Track the user tapped before the asynchronous controller finished connecting. */
    private var pendingTrackId: Long? = null

    init {
        connectController()
        refreshPermissionState()
        viewModelScope.launch {
            val done = onboarding.isCompleted()
            // Do not clobber a completion written concurrently by onGranted().
            if (_onboardingCompleted.value == null) {
                _onboardingCompleted.value = done
            }
        }
        // Poll the player position for the mini-player progress bar. The
        // controller is a main-thread object and viewModelScope runs on main.
        viewModelScope.launch {
            while (true) {
                delay(POLL_INTERVAL_MS)
                controller?.let { _positionMs.value = it.currentPosition }
            }
        }
    }

    // ---------------------------------------------------------------- permission

    private fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(getApplication(), requiredAudioPermission()) ==
            PackageManager.PERMISSION_GRANTED

    /** Decides between the first-launch rationale and the denied/retry screen. */
    private fun refreshPermissionState() {
        if (hasAudioPermission()) {
            onGranted()
        } else {
            _permissionState.value =
                if (prefs.getBoolean(KEY_RATIONALE_SEEN, false)) {
                    PermissionUiState.Denied
                } else {
                    PermissionUiState.Rationale
                }
        }
    }

    /**
     * Single path for "audio permission granted": switch to the library and
     * remember that the rationale (onboarding screen 2) was shown. Onboarding
     * completion is NOT written here — the flow ends at the optional
     * notifications step (see [completeOnboarding]), so the remaining
     * onboarding screens stay visible after the audio grant.
     */
    private fun onGranted() {
        _permissionState.value = PermissionUiState.Granted
        prefs.edit().putBoolean(KEY_RATIONALE_SEEN, true).apply()
        loadLibrary()
    }

    /**
     * Finishes onboarding after the notifications step (allowed, denied or
     * skipped below API 33 — the answer is optional and never blocks the
     * library). Persisted once; later launches skip onboarding entirely.
     */
    fun completeOnboarding() {
        viewModelScope.launch {
            val firstCompletion = _onboardingCompleted.value != true
            onboarding.setCompleted()
            _onboardingCompleted.value = true
            // Exactly one aggregated event per install, with no parameters —
            // no user, device or library data attached.
            if (firstCompletion) {
                FirebaseAnalytics.getInstance(getApplication())
                    .logEvent("onboarding_complete", null)
            }
        }
    }

    /** Called from the rationale screen when the user agrees to continue. */
    fun onRationaleAccepted() {
        prefs.edit().putBoolean(KEY_RATIONALE_SEEN, true).apply()
    }

    /** Result of the system audio-permission dialog. */
    fun onAudioPermissionResult(granted: Boolean) {
        if (granted) {
            if (_permissionState.value != PermissionUiState.Granted) {
                onGranted()
            }
        } else {
            _permissionState.value = PermissionUiState.Denied
        }
    }

    /**
     * Re-evaluates the permission when the host resumes, so a grant made in
     * system Settings is picked up and a revocation while running is detected.
     */
    fun recheckPermission() {
        when {
            hasAudioPermission() -> {
                if (_permissionState.value != PermissionUiState.Granted) {
                    onGranted()
                }
            }
            _permissionState.value == PermissionUiState.Granted -> {
                // Revoked while the app was open: fall back to the retry screen.
                _permissionState.value = PermissionUiState.Denied
            }
            else -> { /* Rationale/Denied decided at startup. */ }
        }
    }

    // ------------------------------------------------------------------ library

    private fun loadLibrary() {
        _library.value = LibraryUiState.Loading
        viewModelScope.launch {
            _library.value = try {
                val tracks = repository.loadTracks()
                if (tracks.isEmpty()) {
                    LibraryUiState.Empty
                } else {
                    LibraryUiState.Content(tracks).also { syncCurrentTrack() }
                }
            } catch (e: SecurityException) {
                LibraryUiState.Error(getApplication<Application>().getString(R.string.error_permission_revoked))
            } catch (e: Exception) {
                LibraryUiState.Error(getApplication<Application>().getString(R.string.error_body))
            }
        }
    }

    /** Retry button on the error/empty screens. */
    fun retryScan() {
        if (hasAudioPermission()) {
            loadLibrary()
        } else {
            recheckPermission()
        }
    }

    // --------------------------------------------------------------- playback

    private fun connectController() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, MusicService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val mediaController = try {
                future.get()
            } catch (e: Exception) {
                // Future cancelled or service unavailable — playback stays disabled.
                return@addListener
            }
            controller = mediaController
            mediaController.addListener(playerListener)
            syncFromPlayer(mediaController)
            pendingTrackId?.let { id ->
                pendingTrackId = null
                playTrackById(id)
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentTrack()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncCurrentTrack()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Missing/deleted file or unsupported codec: tell the user and, if
            // possible, skip to the next track instead of stopping dead.
            viewModelScope.launch {
                _events.emit(getApplication<Application>().getString(R.string.error_unplayable))
            }
            val mediaController = controller ?: return
            if (mediaController.hasNextMediaItem()) {
                mediaController.seekToNextMediaItem()
                mediaController.prepare()
                mediaController.play()
            } else {
                mediaController.stop()
            }
        }
    }

    private fun syncFromPlayer(mediaController: MediaController) {
        _isPlaying.value = mediaController.isPlaying
        syncCurrentTrack()
    }

    private fun syncCurrentTrack() {
        val mediaController = controller ?: return
        val tracks = (library.value as? LibraryUiState.Content)?.tracks
        val mediaId = mediaController.currentMediaItem?.mediaId
        _currentTrack.value = tracks?.find { it.id.toString() == mediaId }
        // Snap the progress bar right away on track transitions / reconnects
        // instead of waiting for the next poll tick.
        _positionMs.value = mediaController.currentPosition
    }

    /** Tapping a row: play it, or toggle playback when it is already selected. */
    fun onTrackClick(track: Track) {
        val tracks = (library.value as? LibraryUiState.Content)?.tracks ?: return
        val index = tracks.indexOfFirst { it.id == track.id }
        if (index < 0) return

        val mediaController = controller
        if (mediaController == null) {
            // Controller still connecting — play as soon as it is ready.
            pendingTrackId = track.id
            return
        }
        playTrackInternal(mediaController, tracks, index)
    }

    private fun playTrackById(id: Long) {
        val tracks = (library.value as? LibraryUiState.Content)?.tracks ?: return
        val index = tracks.indexOfFirst { it.id == id }
        val mediaController = controller ?: return
        if (index >= 0) {
            playTrackInternal(mediaController, tracks, index)
        }
    }

    private fun playTrackInternal(mediaController: MediaController, tracks: List<Track>, index: Int) {
        val expectedMediaId = tracks[index].id.toString()
        val queueMatches = mediaController.mediaItemCount == tracks.size &&
            mediaController.getMediaItemAt(index).mediaId == expectedMediaId

        if (queueMatches && mediaController.currentMediaItemIndex == index) {
            // Same row: toggle, restarting cleanly once playback has ended.
            when {
                mediaController.playbackState == Player.STATE_ENDED -> {
                    mediaController.seekTo(0L)
                    mediaController.play()
                }
                mediaController.isPlaying -> mediaController.pause()
                else -> {
                    mediaController.prepare()
                    mediaController.play()
                }
            }
            return
        }

        if (queueMatches) {
            mediaController.seekTo(index, 0L)
        } else {
            // Build the full queue once so prev/next walk the whole library.
            mediaController.setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
        }
        mediaController.prepare()
        mediaController.play()
    }

    /** Seek inside the current track (full-screen player slider). */
    fun seekTo(positionMs: Long) {
        val mediaController = controller ?: return
        mediaController.seekTo(positionMs.coerceAtLeast(0L))
        // Reflect the jump immediately; the 500ms poll keeps in sync after.
        _positionMs.value = positionMs.coerceAtLeast(0L)
    }

    /** Open / close the full-screen player overlay (state lives here so it
     *  survives rotation and stays a single source of truth). */
    fun openFullPlayer() {
        _isFullPlayerOpen.value = true
    }

    fun closeFullPlayer() {
        _isFullPlayerOpen.value = false
    }

    fun onPlayPause() {
        val mediaController = controller ?: return
        when {
            mediaController.isPlaying -> mediaController.pause()
            mediaController.playbackState == Player.STATE_ENDED -> {
                mediaController.seekTo(0L)
                mediaController.play()
            }
            mediaController.mediaItemCount == 0 -> Unit // nothing queued yet
            else -> {
                mediaController.prepare()
                mediaController.play()
            }
        }
    }

    fun onNext() {
        val mediaController = controller ?: return
        if (!mediaController.hasNextMediaItem()) return
        mediaController.seekToNextMediaItem()
        resumeIfIdle(mediaController)
    }

    fun onPrevious() {
        val mediaController = controller ?: return
        if (!mediaController.hasPreviousMediaItem()) return
        mediaController.seekToPreviousMediaItem()
        resumeIfIdle(mediaController)
    }

    private fun resumeIfIdle(mediaController: MediaController) {
        if (mediaController.playbackState == Player.STATE_IDLE ||
            mediaController.playbackState == Player.STATE_ENDED
        ) {
            mediaController.prepare()
        }
        mediaController.play()
    }

    // --------------------------------------------------------------- lifecycle

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller = null
        // Handles both cases: releases now if the future completed, otherwise
        // releases as soon as it completes (or cancels it while pending).
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onCleared()
    }

    private companion object {
        const val PREFS_NAME = "lean_music_state"
        const val KEY_RATIONALE_SEEN = "rationale_seen"

        /** Progress-bar refresh cadence: smooth enough, cheap on the main thread. */
        const val POLL_INTERVAL_MS = 500L
    }
}
