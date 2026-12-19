package com.leanmusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.leanmusic.app.ui.LeanMusicApp
import com.leanmusic.app.ui.LeanMusicViewModel
import com.leanmusic.app.ui.theme.LeanMusicTheme

/**
 * Single activity hosting the whole Compose UI.
 *
 * All playback and library state lives in [LeanMusicViewModel]; the activity
 * only re-checks the audio permission whenever it resumes so that a grant made
 * in system Settings is picked up immediately.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LeanMusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            LeanMusicTheme {
                LeanMusicApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.recheckPermission()
    }
}
