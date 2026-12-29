package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreRepository(private val context: Context) {
    private companion object {
        @Volatile var cachedGenreGeneration: Long = Long.MIN_VALUE
        @Volatile var cachedGenres: Map<Long, String> = emptyMap()
    }

    suspend fun scanLibrary(settings: AuxioSettings): MusicLibrary =
        withContext(Dispatchers.IO) {
            val genreBySongId = loadGenres()
            val songs = loadSongs(settings, genreBySongId)

            val albums =
                songs
                    .groupBy { it.albumId }
                    .map { (albumId, albumSongs) ->
                        val sortedSongs =
                            albumSongs.sortedWith(compareBy({ it.discNumber }, { it.trackNumber }, { it.title.lowercase() }))
                        val sample = sortedSongs.first()
                        Album(
                            id = albumId,
                            title = sample.album,
                            artist = sample.artist,
                            artistId = sample.artistId,
                            year = sortedSongs.maxOfOrNull { it.year } ?: 0,
                            songCount = sortedSongs.size,
                            totalDurationMs = sortedSongs.sumOf { it.durationMs },
                            albumArtUri = sample.albumArtUri,
                            songs = sortedSongs,
                        )
                    }.sortedBy { sortKey(it.title, settings.intelligentSorting) }

            val artists =
                songs
                    .groupBy { it.artistId }
                    .map { (artistId, artistSongs) ->
                        val artistAlbums =
                            albums
                                .filter { it.artistId == artistId }
                                .sortedByDescending { it.year }
                        val sample = artistSongs.first()
                        Artist(
                            id = artistId,
                            name = sample.artist,
                            albums = artistAlbums,
                            songs = artistSongs.sortedBy { sortKey(it.title, settings.intelligentSorting) },
                            albumArtUri = artistAlbums.firstOrNull { it.albumArtUri != null }?.albumArtUri
                                ?: sample.albumArtUri,
                        )
                    }.sortedBy { sortKey(it.name, settings.intelligentSorting) }

            val genres =
                songs
                    .groupBy { it.genre }
                    .map { (genreName, genreSongs) ->
                        Genre(
                            name = genreName,
                            songs = genreSongs.sortedBy { sortKey(it.title, settings.intelligentSorting) },
                            albumArtUri = genreSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                        )
                    }.sortedBy { sortKey(it.name, settings.intelligentSorting) }

            MusicLibrary(
                songs = songs.sortedBy { sortKey(it.title, settings.intelligentSorting) },
                albums = albums,
                artists = artists,
                genres = genres,
            )
        }

    private fun loadSongs(
        settings: AuxioSettings,
        genreBySongId: Map<Long, String>,
    ): List<Song> {
        val result = mutableListOf<Song>()
        val collection =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
        val projection =
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ARTIST_ID,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.TRACK,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.DATA,
            )
        val selection =
            if (settings.excludeNonMusic) {
                "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            } else {
                null
            }
        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val duration = cursor.getLong(durationCol)
                if (settings.excludeNonMusic && duration < 5_000L) continue

                val rawTrack = cursor.getInt(trackCol)
                val disc = if (rawTrack >= 1000) rawTrack / 1000 else 1
                val track = if (rawTrack >= 1000) rawTrack % 1000 else rawTrack
                val albumId = cursor.getLong(albumIdCol)
                val rawArtist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                val displayArtist =
                    if (settings.hideCollaborators) {
                        splitArtist(rawArtist, settings).firstOrNull() ?: rawArtist
                    } else {
                        rawArtist
                    }
                val contentUri = ContentUris.withAppendedId(collection, id)
                val albumArtUri =
                    if (albumId > 0L) ContentUris.withAppendedId(albumArtBaseUri, albumId) else null

                result.add(
                    Song(
                        id = id,
                        title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown",
                        artist = displayArtist,
                        artistId = cursor.getLong(artistIdCol),
                        album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Album",
                        albumId = albumId,
                        genre = genreBySongId[id] ?: "Unknown Genre",
                        durationMs = duration.coerceAtLeast(0L),
                        trackNumber = track.coerceAtLeast(0),
                        discNumber = disc.coerceAtLeast(1),
                        year = cursor.getInt(yearCol).coerceAtLeast(0),
                        dateAddedSec = cursor.getLong(dateAddedCol),
                        sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                        mimeType = cursor.getString(mimeCol) ?: "audio/*",
                        path = cursor.getString(dataCol) ?: "",
                        contentUri = contentUri,
                        albumArtUri = albumArtUri,
                    ),
                )
            }
        }
        return result
    }

    private fun loadGenres(): Map<Long, String> {
        // Enumerating genres costs one MediaStore query per genre, so the result is reused until
        // MediaStore reports a different generation.
        val generation =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { MediaStore.getGeneration(context.contentResolver) }.getOrDefault(0L)
            } else {
                0L
            }
        if (generation != 0L && generation == cachedGenreGeneration) return cachedGenres
        val map = mutableMapOf<Long, String>()
        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (cursor.moveToNext()) {
                    val genreId = cursor.getLong(idCol)
                    val genreName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null,
                    )?.use { members ->
                        val audioIdCol = members.getColumnIndex(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        if (audioIdCol >= 0) {
                            while (members.moveToNext()) {
                                val audioId = members.getLong(audioIdCol)
                                if (audioId !in map) {
                                    map[audioId] = genreName
                                }
                            }
                        }
                    }
                }
            }
        }
        if (generation != 0L) {
            cachedGenreGeneration = generation
            cachedGenres = map
        }
        return map
    }

    private fun splitArtist(artist: String, settings: AuxioSettings): List<String> {
        val delimiters = mutableListOf<String>()
        if (settings.sepComma) delimiters.add(",")
        if (settings.sepSlash) delimiters.add("/")
        if (settings.sepAnd) delimiters.add("&")
        if (settings.sepPlus) delimiters.add("+")
        if (delimiters.isEmpty()) return listOf(artist)
        val regex = Regex(delimiters.joinToString("|") { Regex.escape(it) })
        return artist.split(regex).map { it.trim() }.filter { it.isNotEmpty() }
    }
}

fun sortKey(raw: String, intelligent: Boolean): String {
    val lower = raw.trim().lowercase()
    if (!intelligent) return lower
    for (prefix in listOf("the ", "a ", "an ", "ال")) {
        if (lower.startsWith(prefix) && lower.length > prefix.length) {
            return lower.removePrefix(prefix).trim()
        }
    }
    return lower
}
