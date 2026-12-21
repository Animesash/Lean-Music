package com.lean.music.app.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.lean.music.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Reads the offline music library from MediaStore.
 *
 * Scans every external volume, so files on the internal storage and on an SD
 * card are both included (on Android 10+ each volume is queried separately; on
 * older versions the merged EXTERNAL volume already covers both).
 * Never touches the network — MediaStore is a local on-device database.
 */
class MusicRepository(private val context: Context) {

    /**
     * Returns all music files sorted by display title.
     *
     * @throws SecurityException if the audio permission was revoked mid-scan.
     * A missing/ejected SD card is tolerated: only that volume is skipped.
     */
    suspend fun loadTracks(): List<Track> = withContext(Dispatchers.IO) {
        val volumeUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.getExternalVolumeNames(context).map { volume ->
                MediaStore.Audio.Media.getContentUri(volume)
            }
        } else {
            // Pre-Android 10: EXTERNAL_CONTENT_URI already spans internal + SD card.
            listOf(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        // IS_MUSIC excludes ringtones/notifications/audiobooks; a zero duration
        // means broken metadata that could never be played anyway.
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"

        val tracks = mutableListOf<Track>()
        for (volumeUri in volumeUris) {
            try {
                context.contentResolver.query(volumeUri, projection, selection, null, null)
                    ?.use { cursor ->
                        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                        val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        val albumIdIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idIndex)
                            val fileName = cursor.getString(nameIndex)
                                ?.substringBeforeLast('.')
                                .orEmpty()
                            val rawTitle = cursor.getString(titleIndex)?.trim().orEmpty()
                            val rawArtist = cursor.getString(artistIndex)?.trim().orEmpty()

                            tracks += Track(
                                id = id,
                                displayTitle = rawTitle
                                    .ifBlank { fileName.ifBlank { context.getString(R.string.unknown_title) } },
                                displayArtist = rawArtist
                                    .takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                                    ?: context.getString(R.string.unknown_artist),
                                uri = ContentUris.withAppendedId(volumeUri, id),
                                durationMs = cursor.getLong(durationIndex),
                                // -1 means "no album" in MediaStore → placeholder.
                                albumId = cursor.getLong(albumIdIndex).takeIf { it > 0 },
                            )
                        }
                    }
            } catch (e: SecurityException) {
                // Permission revoked while scanning — surface it as an error state.
                throw e
            } catch (e: IllegalArgumentException) {
                // Volume disappeared (e.g. SD card removed) — keep the other volumes.
            }
        }

        tracks.sortedBy { it.displayTitle.lowercase(Locale.ROOT) }
    }
}
