package com.lean.music.app

import android.app.Application
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * One-time, minimal Firebase Analytics configuration.
 *
 * [FirebaseAnalytics.getInstance] returns the process-wide singleton, so the
 * SDK creates no extra clients here and nothing runs in the background: these
 * two setters execute once at startup and never delay scanning or playback.
 *
 * Data policy (see README «Приватность и аналитика»): only device language,
 * OS/app versions and aggregated activity events leave the device. The
 * Advertising Identifier is explicitly disabled, and no event ever carries
 * track names, artists, file paths or any other library content.
 */
class LeanMusicApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val analytics = FirebaseAnalytics.getInstance(this)
        // Collection stays on (the reason Firebase is wired in) — while every
        // optional identifier we can disable is turned off.
        analytics.setAnalyticsCollectionEnabled(true)
        analytics.setAdIdCollectionEnabled(false)
    }
}
