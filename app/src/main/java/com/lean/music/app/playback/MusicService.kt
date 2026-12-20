package com.lean.music.app.playback

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Hosts the [ExoPlayer] instance and the Media3 [MediaSession].
 *
 * Because the session lives in a mediaPlayback foreground service, playback
 * continues in the background and Media3 posts the system media notification
 * (play/pause, next/previous) automatically via its default notification
 * provider — no extra UI code is needed for that.
 *
 * Resource release is handled here: the player and the session are torn down
 * in [onDestroy], which the system calls when the service stops.
 */
@OptIn(markerClass = [UnstableApi::class])
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        // Music content type + media usage lets AudioFocus and the system
        // media controls treat playback as music.
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            // Request/abandon audio focus automatically (ducking, pauses on calls).
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            // Pause when headphones are unplugged / Bluetooth disconnects.
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
