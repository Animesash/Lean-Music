package com.lean.music.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** App-wide DataStore for first-launch onboarding state (one file on disk). */
private val Context.onboardingDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "onboarding_settings")

/**
 * Local persistence of onboarding completion. The flag is written once, when
 * the audio permission has been granted, and read on every launch so the
 * two onboarding screens are shown only until the first successful grant.
 */
class OnboardingPreferences(private val context: Context) {

    private val completedKey = booleanPreferencesKey("onboarding_completed")

    /** null while the first read is in flight, then false/true. */
    suspend fun isCompleted(): Boolean =
        context.onboardingDataStore.data.first()[completedKey] ?: false

    suspend fun setCompleted() {
        context.onboardingDataStore.edit { it[completedKey] = true }
    }
}
