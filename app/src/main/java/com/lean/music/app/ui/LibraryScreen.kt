package com.lean.music.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lean.music.app.R
import com.lean.music.app.data.Track
import com.lean.music.app.data.albumArtUri

/**
 * Main screen: library (scanning / empty / error / list states) and the mini
 * player docked at the bottom whenever a track is loaded. There is no top app
 * bar — the list starts directly below the status bar insets.
 */
@Composable
fun LibraryScreen(viewModel: LeanMusicViewModel) {
    val library by viewModel.library.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Surface one-shot playback errors (e.g. a file that disappeared).
    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        // No top app bar: the list starts right below the status bar
        // (Scaffold pads content with contentWindowInsets.top).
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            currentTrack?.let { track ->
                MiniPlayer(
                    track = track,
                    isPlaying = isPlaying,
                    onPlayPause = viewModel::onPlayPause,
                    onPrevious = viewModel::onPrevious,
                    onNext = viewModel::onNext,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val state = library) {
                LibraryUiState.Idle,
                LibraryUiState.Loading
                -> LoadingContent()

                LibraryUiState.Empty
                -> EmptyContent(onScanAgain = viewModel::retryScan)

                is LibraryUiState.Error -> ErrorContent(
                    message = state.message,
                    onRetry = viewModel::retryScan,
                )

                is LibraryUiState.Content -> TrackList(
                    tracks = state.tracks,
                    currentTrackId = currentTrack?.id,
                    onTrackClick = viewModel::onTrackClick,
                )
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.size(16.dp))
            Text(
                text = stringResource(R.string.scanning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyContent(onScanAgain: () -> Unit) {
    CenteredMessage(
        title = stringResource(R.string.empty_title),
        body = stringResource(R.string.empty_body),
        actionLabel = stringResource(R.string.empty_action),
        onAction = onScanAgain,
    )
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    CenteredMessage(
        title = stringResource(R.string.error_title),
        body = message,
        actionLabel = stringResource(R.string.retry),
        onAction = onRetry,
    )
}

@Composable
private fun CenteredMessage(title: String, body: String, actionLabel: String, onAction: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.size(12.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(24.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<Track>,
    currentTrackId: Long?,
    onTrackClick: (Track) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(tracks, key = { it.id }) { track ->
            TrackRow(
                track = track,
                isCurrent = track.id == currentTrackId,
                onClick = { onTrackClick(track) },
            )
        }
    }
}

/**
 * Compact list row (no card chrome): rounded artwork thumb, two ellipsized
 * text lines and an overflow menu. Tapping the row plays the track; the menu
 * button is a separate target so it never triggers playback.
 */
@Composable
private fun TrackRow(track: Track, isCurrent: Boolean, onClick: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val playingLabel = stringResource(R.string.track_playing)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics {
                if (isCurrent) stateDescription = playingLabel
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumThumb(track = track, isCurrent = isCurrent)
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 4.dp),
        ) {
            Text(
                text = track.displayTitle,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = track.displayArtist,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vertical),
                    contentDescription = stringResource(R.string.track_menu_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                // Only the action the app really implements today.
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.control_play)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onClick()
                    },
                )
            }
        }
    }
}

/**
 * 48dp rounded artwork thumb. The music-note placeholder is the base layer,
 * so it shows while loading and whenever artwork is missing, corrupt or the
 * file has no album; [AsyncImage] (local content:// URI, Coil memory/disk
 * cache) draws over it once loaded. The current track gets a small accent
 * dot badge overlaid — no layout shift.
 */
@Composable
private fun AlbumThumb(track: Track, isCurrent: Boolean) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_music_note),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        AsyncImage(
            model = track.albumArtUri(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}
