package com.lean.music.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Root of the UI. First launch shows the two onboarding screens (welcome →
 * audio-permission explanation) until the permission is granted; afterwards
 * the app routes between the permission states and the music library.
 */
@Composable
fun LeanMusicApp(viewModel: LeanMusicViewModel) {
    val context = LocalContext.current
    val permissionState by viewModel.permissionState.collectAsState()
    val onboardingDone by viewModel.onboardingCompleted.collectAsState()
    val playerOpen by viewModel.isFullPlayerOpen.collectAsState()

    // Single aggregated screen_view with neutral names only (no user or
    // library data). The transient "checking" states are not logged, and
    // Firebase queues the event itself — nothing here touches the network
    // or delays the UI.
    val analytics = remember { FirebaseAnalytics.getInstance(context) }
    val analyticsScreen = when {
        onboardingDone == null -> null // flag still resolving: log nothing
        onboardingDone == false -> "onboarding"
        permissionState == PermissionUiState.Granted && playerOpen -> "player"
        permissionState == PermissionUiState.Granted -> "library"
        permissionState == PermissionUiState.Checking -> null
        else -> "permissions"
    }
    LaunchedEffect(analyticsScreen) {
        if (analyticsScreen != null) {
            analytics.logEvent("screen_view", bundleOf("screen_name" to analyticsScreen))
        }
    }

    val audioPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    // Used by the legacy (already-onboarded) permission screens only; the
    // onboarding flow owns its own launchers so their results can drive the
    // step sequence (audio → notifications → done).
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onAudioPermissionResult(granted)
    }

    when {
        // DataStore flag still loading: brief neutral screen (no white flash).
        onboardingDone == null -> CheckingScreen()

        // First launch (or onboarding never finished): stay on its screens
        // even after the audio grant — the optional notifications step comes
        // next, and completion is persisted when that step is answered.
        // System dialogs start only from the forward buttons.
        onboardingDone == false -> OnboardingFlow(
            permissionState = permissionState,
            onOpenSettings = { context.startActivity(appSettingsIntent(context)) },
            onAudioPermissionResult = { viewModel.onAudioPermissionResult(it) },
            onCompleteOnboarding = { viewModel.completeOnboarding() },
        )

        // Onboarding done: Granted covers returning users and re-grants from
        // system Settings — the library opens immediately.
        permissionState == PermissionUiState.Granted -> LibraryWithPlayer(viewModel)

        // Onboarding finished earlier but the permission is missing now
        // (revoked in Settings): the existing retry screen.
        else -> when (permissionState) {
            PermissionUiState.Checking -> CheckingScreen()

            PermissionUiState.Rationale -> PermissionRationaleScreen(
                onContinue = {
                    viewModel.onRationaleAccepted()
                    audioLauncher.launch(audioPermission)
                }
            )

            PermissionUiState.Denied -> PermissionDeniedScreen(
                onRetry = {
                    val activity = context as? Activity
                    val canAskAgain = activity
                        ?.shouldShowRequestPermissionRationale(audioPermission)
                        ?: true
                    if (canAskAgain) {
                        audioLauncher.launch(audioPermission)
                    } else {
                        // Permanently denied: the system dialog will no longer
                        // appear, so open this app's settings page.
                        context.startActivity(appSettingsIntent(context))
                    }
                }
            )

            PermissionUiState.Granted -> LibraryWithPlayer(viewModel)
        }
    }
}

/**
 * The library with the full-screen player overlaid on top while it is open.
 * Keeping the library composed underneath preserves its scroll position and
 * makes closing the player a pure state flip — playback never restarts.
 */
@Composable
private fun LibraryWithPlayer(viewModel: LeanMusicViewModel) {
    val playerOpen by viewModel.isFullPlayerOpen.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        LibraryScreen(viewModel)
        if (playerOpen) {
            FullScreenPlayer(
                viewModel = viewModel,
                onClose = viewModel::closeFullPlayer,
            )
        }
    }
}

private fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

@Composable
private fun CheckingScreen() {
    // Same theme background as the rest of the app (no light window underlay).
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}
