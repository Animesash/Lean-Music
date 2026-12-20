package com.lean.music.app.data

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * One playable audio file found in MediaStore.
 *
 * [displayTitle] / [displayArtist] are already resolved: they fall back to the
 * file name and to a neutral "unknown artist" label when the file has no
 * metadata, so the UI never shows blank rows.
 */
data class Track(
    val id: Long,
    val displayTitle: String,
    val displayArtist: String,
    val uri: Uri,
    val durationMs: Long,
)

/** Maps a library track to the MediaItem used by ExoPlayer / the media notification. */
fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(displayTitle)
                .setArtist(displayArtist)
                .build()
        )
        .build()
