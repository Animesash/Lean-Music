package com.lean.music.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lean.music.app.R
import java.util.Locale
import kotlin.math.min

/**
 * Full-screen now-playing view. Rendered as an overlay above the library so
 * the list keeps its scroll position and playback never restarts on close.
 *
 * All state comes from [LeanMusicViewModel] (the single source of truth also
 * used by the mini player): track, play/pause, position and queue controls.
 * No extra menu button: the app has no other real actions for the current
 * track yet, and stub items are not allowed.
 */
@Composable
fun FullScreenPlayer(
    viewModel: LeanMusicViewModel,
    onClose: () -> Unit,
) {
    val track by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()

    // Queue gone (edge case): close instead of rendering an empty screen.
    LaunchedEffect(track) {
        if (track == null) onClose()
    }
    // System back collapses the screen, same as the down arrow.
    BackHandler { onClose() }

    val current = track ?: return
    val durationMs = current.durationMs
    val hasDuration = durationMs > 0
    val fraction = if (hasDuration) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    // Artwork ~75-85% of the width; capped by half the screen height so
    // landscape and short screens keep the controls reachable (the middle
    // area scrolls when even that does not fit).
    val configuration = LocalConfiguration.current
    val artSize = min(
        configuration.screenWidthDp * 0.8f,
        configuration.screenHeightDp * 0.5f,
    ).dp

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            // ------------------------------------------------------- top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = stringResource(R.string.player_collapse),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.player_now_playing),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp),
                )
            }

            // --------------------------------------- scrollable middle part
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.size(8.dp))

                AlbumThumb(track = current, isCurrent = false, size = artSize)

                Spacer(Modifier.size(24.dp))

                Text(
                    text = current.displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.size(6.dp))

                Text(
                    text = current.displayArtist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.size(20.dp))

                PlayerProgressSlider(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = viewModel::seekTo,
                )

                Spacer(Modifier.size(16.dp))
            }

            // ----------------------------------------------------- controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedIconButton(
                    onClick = viewModel::onPrevious,
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.outlinedIconButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_skip_previous),
                        contentDescription = stringResource(R.string.control_previous),
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(Modifier.size(24.dp))

                FilledIconButton(
                    onClick = viewModel::onPlayPause,
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                        ),
                        contentDescription = stringResource(
                            if (isPlaying) R.string.control_pause else R.string.control_play
                        ),
                        modifier = Modifier.size(34.dp),
                    )
                }

                Spacer(Modifier.size(24.dp))

                OutlinedIconButton(
                    onClick = viewModel::onNext,
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.outlinedIconButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_skip_next),
                        contentDescription = stringResource(R.string.control_next),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

/**
 * Interactive position slider with elapsed / total time labels.
 * While the user drags, the thumb follows the finger (scrub state) and the
 * position poll cannot fight it; the seek commits on release.
 * A missing/zero duration disables the slider instead of faking progress.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerProgressSlider(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val hasDuration = durationMs > 0
    val fraction = if (hasDuration) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val shownFraction = if (scrubbing) scrubFraction else fraction
    val shownPositionMs = if (hasDuration) {
        (shownFraction * durationMs).toLong()
    } else {
        0L
    }

    Slider(
        value = shownFraction,
        onValueChange = { value ->
            scrubbing = true
            scrubFraction = value
        },
        onValueChangeFinished = {
            if (hasDuration && scrubbing) {
                onSeek((scrubFraction * durationMs).toLong())
            }
            scrubbing = false
        },
        enabled = hasDuration,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatTime(shownPositionMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (hasDuration) formatTime(durationMs) else formatTime(0L),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "m:ss" (or "h:mm:ss"-style minutes) time label for the player. */
private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
