package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.MusicLibrary
import com.example.data.PlaybackState
import com.example.data.SearchFilter
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.DetailRoute
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.InkStateMessage
import com.example.ui.components.SongCardRow
import com.example.ui.theme.AdaptiveIconButton as InkletIconButton
import com.example.ui.theme.AdaptiveFilterChip as InkletFilterChip
import com.example.ui.theme.AdaptiveTextField as InkletTextField
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurAmbientBackdrop
import com.example.ui.theme.LiquidGlassBackdropCanvas
import com.example.ui.theme.LiquidGlassSegmentedTabBar
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalBlurAmbientState
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.NothingSegmentedTabBar
import com.example.ui.theme.rememberLiquidSurfacePhase
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun SearchScreen(
    library: MusicLibrary,
    query: String,
    filter: SearchFilter,
    settings: AuxioSettings,
    playbackState: PlaybackState,
    viewModel: AuxioViewModel,
    modifier: Modifier = Modifier,
) {
    val q = query.trim().lowercase()
    val matchedSongs by
        remember(library.songs, q) {
            derivedStateOf {
                if (q.isEmpty()) emptyList()
                else library.songs.filter {
                    it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q)
                }
            }
        }
    val matchedAlbums by
        remember(library.albums, q) {
            derivedStateOf {
                if (q.isEmpty()) emptyList()
                else library.albums.filter {
                    it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                }
            }
        }
    val matchedArtists by
        remember(library.artists, q) {
            derivedStateOf {
                if (q.isEmpty()) emptyList()
                else library.artists.filter { it.name.lowercase().contains(q) }
            }
        }
    val matchedGenres by
        remember(library.genres, q) {
            derivedStateOf {
                if (q.isEmpty()) emptyList()
                else library.genres.filter { it.name.lowercase().contains(q) }
            }
        }
    val matchedPlaylists by
        remember(library.playlists, q) {
            derivedStateOf {
                if (q.isEmpty()) emptyList()
                else library.playlists.filter { it.name.lowercase().contains(q) }
            }
        }

    val isBlur = LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME
    if (isBlur) {
        val searchHazeState = rememberHazeState()
        val blurAmbientState = LocalBlurAmbientState.current
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableIntStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }

        Box(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().hazeSource(searchHazeState)) {
                BlurAmbientBackdrop(ambientState = blurAmbientState, modifier = Modifier.fillMaxSize())
                if (q.isEmpty()) {
                    InkStateMessage(
                        title = stringResource(R.string.lbl_search),
                        description = stringResource(R.string.empty_search_prompt),
                        modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                    )
                } else {
                    val hasResults =
                        when (filter) {
                            SearchFilter.ALL ->
                                matchedSongs.isNotEmpty() ||
                                    matchedAlbums.isNotEmpty() ||
                                    matchedArtists.isNotEmpty() ||
                                    matchedGenres.isNotEmpty() ||
                                    matchedPlaylists.isNotEmpty()
                            SearchFilter.SONGS -> matchedSongs.isNotEmpty()
                            SearchFilter.ALBUMS -> matchedAlbums.isNotEmpty()
                            SearchFilter.ARTISTS -> matchedArtists.isNotEmpty()
                            SearchFilter.GENRES -> matchedGenres.isNotEmpty()
                            SearchFilter.PLAYLISTS -> matchedPlaylists.isNotEmpty()
                        }
                    if (!hasResults) {
                        InkStateMessage(
                            title = stringResource(R.string.empty_search_title),
                            description = stringResource(R.string.empty_search_desc),
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = headerHeightDp + AuxioSpace.sm, bottom = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.SONGS) && matchedSongs.isNotEmpty()) {
                                item(key = "sec_songs") {
                                    SectionHeader(stringResource(R.string.lbl_songs))
                                }
                                items(matchedSongs, key = { "song_${it.id}" }) { song ->
                                    SongCardRow(
                                        song = song,
                                        isCurrent = playbackState.currentSong?.id == song.id,
                                        isPlaying = playbackState.isPlaying,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            val idx = matchedSongs.indexOf(song).coerceAtLeast(0)
                                            viewModel.playSongs(matchedSongs, idx)
                                        },
                                        onMoreClick = { viewModel.openSheet(ActiveSheet.SongMenu(song)) },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.ALBUMS) && matchedAlbums.isNotEmpty()) {
                                item(key = "sec_albums") {
                                    SectionHeader(stringResource(R.string.lbl_albums))
                                }
                                items(matchedAlbums, key = { "album_${it.id}" }) { album ->
                                    AlbumGridCard(
                                        album = album,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.AlbumDetail(album.id))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) && matchedArtists.isNotEmpty()) {
                                item(key = "sec_artists") {
                                    SectionHeader(stringResource(R.string.lbl_artists))
                                }
                                items(matchedArtists, key = { "artist_${it.id}" }) { artist ->
                                    ArtistCardRow(
                                        artist = artist,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.ArtistDetail(artist.id))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.GENRES) && matchedGenres.isNotEmpty()) {
                                item(key = "sec_genres") {
                                    SectionHeader(stringResource(R.string.lbl_genres))
                                }
                                items(matchedGenres, key = { "genre_${it.name}" }) { genre ->
                                    GenreCardRow(
                                        genre = genre,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.GenreDetail(genre.name))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) && matchedPlaylists.isNotEmpty()) {
                                item(key = "sec_playlists") {
                                    SectionHeader(stringResource(R.string.lbl_playlists))
                                }
                                items(matchedPlaylists, key = { "playlist_${it.id}" }) { playlist ->
                                    PlaylistCardRow(
                                        playlist = playlist,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.PlaylistDetail(playlist.id))
                                        },
                                        onMoreClick = {
                                            viewModel.openSheet(ActiveSheet.RenamePlaylist(playlist))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalBlurHazeState provides searchHazeState) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onGloballyPositioned { headerHeightPx = it.size.height },
                ) {
                    AuxioTopBar(title = stringResource(R.string.lbl_search), blurHazeStateOverride = searchHazeState)
                    InkletTextField(
                        value = query,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                                .testTag("search_input"),
                        placeholder = { Text(stringResource(R.string.hint_search)) },
                        leadingIcon = {
                            AuxioThemedIcon(icon = AuxioIcon.Search, contentDescription = null)
                        },
                        trailingIcon =
                            if (query.isNotEmpty()) {
                                {
                                    InkletIconButton(
                                        onClick = { viewModel.updateSearchQuery("") },
                                        modifier = Modifier.testTag("search_clear"),
                                    ) {
                                        AuxioThemedIcon(
                                            icon = AuxioIcon.Close,
                                            contentDescription = stringResource(R.string.lbl_clear),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        cornerRadius = AuxioRadius.md,
                        singleLine = true,
                        seed = 1201,
                    )
                    com.example.ui.theme.BlurSegmentedTabBar(
                        items = SearchFilter.entries.map { stringResource(searchFilterLabel(it)) },
                        selectedIndex = SearchFilter.entries.indexOf(filter).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.updateSearchFilter(SearchFilter.entries[idx]) },
                        scrollable = true,
                        hazeStateOverride = searchHazeState,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs),
                    )
                }
            }
        }
        return
    }

    val isLiquid = LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS
    if (isLiquid) {
        val searchLiquidState = rememberLayerBackdrop()
        val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableIntStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }
        val causticPhase = rememberLiquidSurfacePhase(active = true, periodMillis = 7600)

        Box(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().layerBackdrop(searchLiquidState)) {
                LiquidGlassBackdropCanvas(
                    isDark = d >= 0.5f,
                    phaseProvider = { causticPhase?.value ?: 0.7f },
                    modifier = Modifier.fillMaxSize(),
                )
                if (q.isEmpty()) {
                    InkStateMessage(
                        title = stringResource(R.string.lbl_search),
                        description = stringResource(R.string.empty_search_prompt),
                        modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                    )
                } else {
                    val hasResults =
                        when (filter) {
                            SearchFilter.ALL ->
                                matchedSongs.isNotEmpty() ||
                                    matchedAlbums.isNotEmpty() ||
                                    matchedArtists.isNotEmpty() ||
                                    matchedGenres.isNotEmpty() ||
                                    matchedPlaylists.isNotEmpty()
                            SearchFilter.SONGS -> matchedSongs.isNotEmpty()
                            SearchFilter.ALBUMS -> matchedAlbums.isNotEmpty()
                            SearchFilter.ARTISTS -> matchedArtists.isNotEmpty()
                            SearchFilter.GENRES -> matchedGenres.isNotEmpty()
                            SearchFilter.PLAYLISTS -> matchedPlaylists.isNotEmpty()
                        }
                    if (!hasResults) {
                        InkStateMessage(
                            title = stringResource(R.string.empty_search_title),
                            description = stringResource(R.string.empty_search_desc),
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = headerHeightDp + AuxioSpace.sm, bottom = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.SONGS) && matchedSongs.isNotEmpty()) {
                                item(key = "sec_songs") {
                                    SectionHeader(stringResource(R.string.lbl_songs))
                                }
                                items(matchedSongs, key = { "song_${it.id}" }) { song ->
                                    SongCardRow(
                                        song = song,
                                        isCurrent = playbackState.currentSong?.id == song.id,
                                        isPlaying = playbackState.isPlaying,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            val idx = matchedSongs.indexOf(song).coerceAtLeast(0)
                                            viewModel.playSongs(matchedSongs, idx)
                                        },
                                        onMoreClick = { viewModel.openSheet(ActiveSheet.SongMenu(song)) },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.ALBUMS) && matchedAlbums.isNotEmpty()) {
                                item(key = "sec_albums") {
                                    SectionHeader(stringResource(R.string.lbl_albums))
                                }
                                items(matchedAlbums, key = { "album_${it.id}" }) { album ->
                                    AlbumGridCard(
                                        album = album,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.AlbumDetail(album.id))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) && matchedArtists.isNotEmpty()) {
                                item(key = "sec_artists") {
                                    SectionHeader(stringResource(R.string.lbl_artists))
                                }
                                items(matchedArtists, key = { "artist_${it.id}" }) { artist ->
                                    ArtistCardRow(
                                        artist = artist,
                                        roundCovers = settings.roundCovers,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.ArtistDetail(artist.id))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.GENRES) && matchedGenres.isNotEmpty()) {
                                item(key = "sec_genres") {
                                    SectionHeader(stringResource(R.string.lbl_genres))
                                }
                                items(matchedGenres, key = { "genre_${it.name}" }) { genre ->
                                    GenreCardRow(
                                        genre = genre,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.GenreDetail(genre.name))
                                        },
                                    )
                                }
                            }
                            if ((filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) && matchedPlaylists.isNotEmpty()) {
                                item(key = "sec_playlists") {
                                    SectionHeader(stringResource(R.string.lbl_playlists))
                                }
                                items(matchedPlaylists, key = { "playlist_${it.id}" }) { playlist ->
                                    PlaylistCardRow(
                                        playlist = playlist,
                                        onClick = {
                                            viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                            viewModel.openDetail(DetailRoute.PlaylistDetail(playlist.id))
                                        },
                                        onMoreClick = {
                                            viewModel.openSheet(ActiveSheet.RenamePlaylist(playlist))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalLiquidState provides searchLiquidState) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onGloballyPositioned { headerHeightPx = it.size.height },
                ) {
                    AuxioTopBar(title = stringResource(R.string.lbl_search))
                    InkletTextField(
                        value = query,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                                .testTag("search_input"),
                        placeholder = { Text(stringResource(R.string.hint_search)) },
                        leadingIcon = {
                            AuxioThemedIcon(icon = AuxioIcon.Search, contentDescription = null)
                        },
                        trailingIcon =
                            if (query.isNotEmpty()) {
                                {
                                    InkletIconButton(
                                        onClick = { viewModel.updateSearchQuery("") },
                                        modifier = Modifier.testTag("search_clear"),
                                    ) {
                                        AuxioThemedIcon(
                                            icon = AuxioIcon.Close,
                                            contentDescription = stringResource(R.string.lbl_clear),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        cornerRadius = AuxioRadius.md,
                        singleLine = true,
                        seed = 1201,
                    )
                    LiquidGlassSegmentedTabBar(
                        items = SearchFilter.entries,
                        selectedItem = filter,
                        labelProvider = { stringResource(searchFilterLabel(it)) },
                        testTagProvider = { "search_filter_${it.name.lowercase()}" },
                        onSelect = { viewModel.updateSearchFilter(it) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        AuxioTopBar(title = stringResource(R.string.lbl_search))

        InkletTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                    .testTag("search_input"),
            placeholder = { Text(stringResource(R.string.hint_search)) },
            leadingIcon = {
                AuxioThemedIcon(
                    icon = AuxioIcon.Search,
                    contentDescription = null,
                )
            },
            trailingIcon =
                if (query.isNotEmpty()) {
                    {
                        InkletIconButton(
                            onClick = { viewModel.updateSearchQuery("") },
                            modifier = Modifier.testTag("search_clear"),
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.Close,
                                contentDescription = stringResource(R.string.lbl_clear),
                            )
                        }
                    }
                } else {
                    null
                },
            cornerRadius = AuxioRadius.md,
            singleLine = true,
            seed = 1201,
        )

        when (LocalAppVisualStyle.current) {
            AppVisualStyle.BLUR_THEME -> Unit
            AppVisualStyle.LIQUID_GLASS -> {
                LiquidGlassSegmentedTabBar(
                    items = SearchFilter.entries,
                    selectedItem = filter,
                    labelProvider = { item -> stringResource(searchFilterLabel(item)) },
                    testTagProvider = { item -> "search_filter_${item.name.lowercase()}" },
                    onSelect = { item -> viewModel.updateSearchFilter(item) },
                    modifier = Modifier.padding(bottom = AuxioSpace.sm),
                )
            }
            AppVisualStyle.NOTHING_OS -> {
                val filterLabels = SearchFilter.entries.map { stringResource(searchFilterLabel(it)) }
                val selectedIndex = SearchFilter.entries.indexOf(filter).coerceAtLeast(0)
                NothingSegmentedTabBar(
                    items = filterLabels,
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        SearchFilter.entries.getOrNull(index)?.let { viewModel.updateSearchFilter(it) }
                    },
                    scrollable = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs),
                )
            }
            else -> {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = AuxioSpace.sm),
                    contentPadding = PaddingValues(horizontal = AuxioSpace.md),
                    horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    items(SearchFilter.entries, key = { it.name }) { item ->
                        InkletFilterChip(
                            selected = item == filter,
                            onClick = { viewModel.updateSearchFilter(item) },
                            label = { Text(stringResource(searchFilterLabel(item))) },
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.testTag("search_filter_${item.name.lowercase()}"),
                            seed = 1300 + item.ordinal,
                        )
                    }
                }
            }
        }

        if (q.isEmpty()) {
            InkStateMessage(
                title = stringResource(R.string.lbl_search),
                description = stringResource(R.string.empty_search_prompt),
                modifier = Modifier.weight(1f),
            )
        } else {
            val hasResults =
                when (filter) {
                    SearchFilter.ALL ->
                        matchedSongs.isNotEmpty() ||
                            matchedAlbums.isNotEmpty() ||
                            matchedArtists.isNotEmpty() ||
                            matchedGenres.isNotEmpty() ||
                            matchedPlaylists.isNotEmpty()
                    SearchFilter.SONGS -> matchedSongs.isNotEmpty()
                    SearchFilter.ALBUMS -> matchedAlbums.isNotEmpty()
                    SearchFilter.ARTISTS -> matchedArtists.isNotEmpty()
                    SearchFilter.GENRES -> matchedGenres.isNotEmpty()
                    SearchFilter.PLAYLISTS -> matchedPlaylists.isNotEmpty()
                }
            if (!hasResults) {
                InkStateMessage(
                    title = stringResource(R.string.empty_search_title),
                    description = stringResource(R.string.empty_search_desc),
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md, bottom = AuxioSpace.md),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    if ((filter == SearchFilter.ALL || filter == SearchFilter.SONGS) && matchedSongs.isNotEmpty()) {
                        item(key = "sec_songs") {
                            SectionHeader(stringResource(R.string.lbl_songs))
                        }
                        items(matchedSongs, key = { "song_${it.id}" }) { song ->
                            SongCardRow(
                                song = song,
                                isCurrent = playbackState.currentSong?.id == song.id,
                                isPlaying = playbackState.isPlaying,
                                roundCovers = settings.roundCovers,
                                onClick = {
                                    val idx = matchedSongs.indexOf(song).coerceAtLeast(0)
                                    viewModel.playSongs(matchedSongs, idx)
                                },
                                onMoreClick = { viewModel.openSheet(ActiveSheet.SongMenu(song)) },
                            )
                        }
                    }
                    if ((filter == SearchFilter.ALL || filter == SearchFilter.ALBUMS) && matchedAlbums.isNotEmpty()) {
                        item(key = "sec_albums") {
                            SectionHeader(stringResource(R.string.lbl_albums))
                        }
                        items(matchedAlbums, key = { "album_${it.id}" }) { album ->
                            AlbumGridCard(
                                album = album,
                                roundCovers = settings.roundCovers,
                                onClick = {
                                    viewModel.openDetail(DetailRoute.AlbumDetail(album.id))
                                    viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                    viewModel.openDetail(DetailRoute.AlbumDetail(album.id))
                                },
                            )
                        }
                    }
                    if ((filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) && matchedArtists.isNotEmpty()) {
                        item(key = "sec_artists") {
                            SectionHeader(stringResource(R.string.lbl_artists))
                        }
                        items(matchedArtists, key = { "artist_${it.id}" }) { artist ->
                            ArtistCardRow(
                                artist = artist,
                                roundCovers = settings.roundCovers,
                                onClick = {
                                    viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                    viewModel.openDetail(DetailRoute.ArtistDetail(artist.id))
                                },
                            )
                        }
                    }
                    if ((filter == SearchFilter.ALL || filter == SearchFilter.GENRES) && matchedGenres.isNotEmpty()) {
                        item(key = "sec_genres") {
                            SectionHeader(stringResource(R.string.lbl_genres))
                        }
                        items(matchedGenres, key = { "genre_${it.name}" }) { genre ->
                            GenreCardRow(
                                genre = genre,
                                onClick = {
                                    viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                    viewModel.openDetail(DetailRoute.GenreDetail(genre.name))
                                },
                            )
                        }
                    }
                    if ((filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) && matchedPlaylists.isNotEmpty()) {
                        item(key = "sec_playlists") {
                            SectionHeader(stringResource(R.string.lbl_playlists))
                        }
                        items(matchedPlaylists, key = { "playlist_${it.id}" }) { playlist ->
                            PlaylistCardRow(
                                playlist = playlist,
                                onClick = {
                                    viewModel.selectRoot(com.example.ui.RootDestination.LIBRARY)
                                    viewModel.openDetail(DetailRoute.PlaylistDetail(playlist.id))
                                },
                                onMoreClick = {
                                    viewModel.openSheet(ActiveSheet.RenamePlaylist(playlist))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = AuxioSpace.sm, bottom = AuxioSpace.xs),
    )
}

private fun searchFilterLabel(filter: SearchFilter): Int =
    when (filter) {
        SearchFilter.ALL -> R.string.lbl_filter_all
        SearchFilter.SONGS -> R.string.lbl_songs
        SearchFilter.ALBUMS -> R.string.lbl_albums
        SearchFilter.ARTISTS -> R.string.lbl_artists
        SearchFilter.GENRES -> R.string.lbl_genres
        SearchFilter.PLAYLISTS -> R.string.lbl_playlists
    }
