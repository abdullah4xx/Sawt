package com.example.data

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class LibraryTab(val key: String) {
    SONGS("songs"),
    ALBUMS("albums"),
    ARTISTS("artists"),
    GENRES("genres"),
    PLAYLISTS("playlists"),
}

enum class SortField(val key: String) {
    NAME("name"),
    ARTIST("artist"),
    ALBUM("album"),
    DATE("date"),
    DURATION("duration"),
    TRACK("track"),
    SONG_COUNT("count"),
    DATE_ADDED("date_added"),
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE,
}

enum class SearchFilter {
    ALL,
    SONGS,
    ALBUMS,
    ARTISTS,
    GENRES,
    PLAYLISTS,
}

@Immutable
data class SortOption(
    val field: SortField = SortField.NAME,
    val ascending: Boolean = true,
)

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val path: String,
    val contentUri: Uri,
    val albumArtUri: Uri?,
)

@Immutable
data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val year: Int,
    val songCount: Int,
    val totalDurationMs: Long,
    val albumArtUri: Uri?,
    val songs: List<Song>,
)

@Immutable
data class Artist(
    val id: Long,
    val name: String,
    val albums: List<Album>,
    val songs: List<Song>,
    val albumArtUri: Uri?,
) {
    val totalDurationMs: Long
        get() = songs.sumOf { it.durationMs }
}

@Immutable
data class Genre(
    val name: String,
    val songs: List<Song>,
    val albumArtUri: Uri?,
) {
    val totalDurationMs: Long
        get() = songs.sumOf { it.durationMs }
}

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
    val createdAtMs: Long,
)

@Immutable
data class AuxioSettings(
    val themeMode: com.example.ui.theme.ThemeMode = com.example.ui.theme.ThemeMode.LIGHT,
    val visualStyle: com.example.ui.theme.AppVisualStyle = com.example.ui.theme.AppVisualStyle.INKLET,
    val roundCovers: Boolean = false,
    val hideCollaborators: Boolean = false,
    val intelligentSorting: Boolean = true,
    val excludeNonMusic: Boolean = true,
    val keepShuffle: Boolean = true,
    val rememberPause: Boolean = false,
    val rewindBeforePrev: Boolean = true,
    val repeatPause: Boolean = false,
    val reduceMotion: Boolean = false,
    val preAmpDb: Float = 0f,
    val volumeBoostEnabled: Boolean = true,
    val sepComma: Boolean = true,
    val sepSlash: Boolean = true,
    val sepAnd: Boolean = false,
    val sepPlus: Boolean = false,
    val visibleTabs: List<LibraryTab> = LibraryTab.entries,
    val crossfadeSec: Int = 0,
    val appLanguage: com.example.ui.theme.AppLanguage = com.example.ui.theme.AppLanguage.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val customWallpaperPath: String = "",
    val customWallpaperDim: Float = 0.25f,
    val customWallpaperEnabled: Boolean = true,
    val customWallpaperAllThemes: Boolean = true,
)

enum class SmartPlaylistType(val key: String) {
    RECENTLY_PLAYED("recently_played"),
    MOST_PLAYED("most_played"),
    RECENTLY_ADDED("recently_added"),
    FAVORITES("favorites"),
}

@Immutable
data class VolumeControlState(
    val systemStep: Int = 0,
    val systemMaxStep: Int = 15,
    val systemPercent: Int = 50,
    val boostPercent: Int = 100,
    val effectivePercent: Int = 50,
    val hudVisible: Boolean = false,
    val eventSeq: Long = 0L,
    val lastDirection: Int = 0,
)

@Immutable
data class PlaybackState(
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
) {
    val currentSong: Song?
        get() = queue.getOrNull(currentIndex)
}

@Immutable
data class MusicLibrary(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

sealed interface LibraryLoadState {
    data object NeedsPermission : LibraryLoadState

    data object Loading : LibraryLoadState

    data class Ready(val library: MusicLibrary) : LibraryLoadState

    data class Error(val message: String) : LibraryLoadState
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}
