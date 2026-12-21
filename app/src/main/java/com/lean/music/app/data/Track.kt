package com.lean.music.app.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * One playable audio file found in MediaStore.
 *
 * [displayTitle] / [displayArtist] are already resolved: they fall back to the
 * file name and to a neutral "unknown artist" label when the file has no
 * metadata, so the UI never shows blank rows.
 * [albumId] is null when the file has no album association — the UI then
 * shows a placeholder instead of artwork.
 */
data class Track(
    val id: Long,
    val displayTitle: String,
    val displayArtist: String,
    val uri: Uri,
    val durationMs: Long,
    val albumId: Long? = null,
)

/**
 * Local MediaStore album-art URI for this track, or null when unknown.
 * Resolves on-device only — never a network source. The albums table has no
 * plain CONTENT_URI in the SDK: it exposes EXTERNAL_CONTENT_URI / INTERNAL.
 */
fun Track.albumArtUri(): Uri? = albumId?.let { id ->
    ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, id)
}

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
