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
 * Advertising Identifier is refused through the consent API (the legacy
 * setAdIdCollectionEnabled method no longer exists in the SDK), and no
 * event ever carries track names, artists, file paths or library content.
 */
class LeanMusicApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val analytics = FirebaseAnalytics.getInstance(this)
        // Collection stays on (the reason Firebase is wired in) — while
        // advertising identifiers and ad signals are explicitly denied.
        analytics.setAnalyticsCollectionEnabled(true)
        analytics.setConsent(
            mapOf(
                FirebaseAnalytics.ConsentType.AD_STORAGE to
                    FirebaseAnalytics.ConsentStatus.DENIED,
            ),
        )
    }
}
