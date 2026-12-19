package com.leanmusic.app.ui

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

/**
 * Root of the UI: routes between the permission flow (checking → rationale →
 * denied → granted) and the music library.
 */
@Composable
fun LeanMusicApp(viewModel: LeanMusicViewModel) {
    val context = LocalContext.current
    val permissionState by viewModel.permissionState.collectAsState()

    val audioPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    // Declared first because the audio callback chains into it after a grant.
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best effort: playback works even if the notification is declined. */ }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onAudioPermissionResult(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Needed for the media notification on Android 13+.
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    when (permissionState) {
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
                    // Permanently denied: the system dialog will no longer appear,
                    // so send the user straight to this app's settings page.
                    context.startActivity(appSettingsIntent(context))
                }
            }
        )

        PermissionUiState.Granted -> LibraryScreen(viewModel)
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
