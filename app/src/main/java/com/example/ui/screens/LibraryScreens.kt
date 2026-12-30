package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.theme.LiquidGlassMotion
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Album
import com.example.data.Artist
import com.example.data.AuxioSettings
import com.example.data.Genre
import com.example.data.LibraryLoadState
import com.example.data.LibraryTab
import com.example.data.ListeningHistoryEntity
import com.example.data.MusicLibrary
import com.example.data.PlaybackState
import com.example.data.Playlist
import com.example.data.SmartPlaylistType
import com.example.data.Song
import com.example.data.SortOption
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.DetailRoute
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.InkCoverArt
import com.example.ui.components.InkStateMessage
import com.example.ui.components.SongCardRow
import com.example.ui.components.creativeItemEntrance
import com.example.ui.theme.AdaptiveButton as InkletButton
import com.example.ui.theme.AdaptiveCard as InkletCard
import com.example.ui.theme.AdaptiveFilterChip as InkletFilterChip
import com.example.ui.theme.AdaptiveIconButton as InkletIconButton
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioButtonInkScope
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioMotion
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
import com.example.ui.theme.rememberLiquidSurfacePhase
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.ui.theme.LocalAppReduceMotion
import dev.ggoggam.inklet.material3.InkletVariant

@Composable
fun LibraryScreen(
    loadState: LibraryLoadState,
    selectedTab: LibraryTab,
    settings: AuxioSettings,
    playbackState: PlaybackState,
    sortOptions: Map<LibraryTab, SortOption>,
    favoriteIds: Set<Long>,
    historyEntries: List<ListeningHistoryEntity>,
    showFavoritesOnly: Boolean,
    viewModel: AuxioViewModel,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleTabs = settings.visibleTabs.ifEmpty { LibraryTab.entries }
    val visualStyle = LocalAppVisualStyle.current
    val isLiquid = visualStyle == AppVisualStyle.LIQUID_GLASS
    val isBlur = visualStyle == AppVisualStyle.BLUR_THEME

    if (isBlur) {
        val libraryHazeState = rememberHazeState()
        val blurAmbientState = LocalBlurAmbientState.current
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableIntStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }

        Box(modifier = modifier.fillMaxSize()) {
            // Scrollable library content inside hazeSource so floating TopBar & TabBar genuinely blur items behind them
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .hazeSource(libraryHazeState),
            ) {
                BlurAmbientBackdrop(
                    ambientState = blurAmbientState,
                    modifier = Modifier.fillMaxSize(),
                )
                when (loadState) {
                    is LibraryLoadState.NeedsPermission -> {
                        InkStateMessage(
                            title = stringResource(R.string.empty_permission_title),
                            description = stringResource(R.string.empty_permission_desc),
                            actionLabel = stringResource(R.string.lbl_grant_permission),
                            onAction = onRequestPermission,
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp, bottom = 96.dp),
                        )
                    }
                    is LibraryLoadState.Loading -> {
                        InkStateMessage(
                            title = stringResource(R.string.lbl_indexing),
                            description = stringResource(R.string.empty_loading_desc),
                            isLoading = true,
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    }
                    is LibraryLoadState.Error -> {
                        InkStateMessage(
                            title = stringResource(R.string.empty_error_title),
                            description = loadState.message,
                            actionLabel = stringResource(R.string.lbl_retry),
                            onAction = { viewModel.scanLibrary() },
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    }
                    is LibraryLoadState.Ready -> {
                        val library = loadState.library
                        val currentSort = sortOptions[selectedTab] ?: SortOption()
                        LibraryTabContent(
                            tab = selectedTab,
                            library = library,
                            sortOption = currentSort,
                            settings = settings,
                            playbackState = playbackState,
                            favoriteIds = favoriteIds,
                            historyEntries = historyEntries,
                            showFavoritesOnly = showFavoritesOnly,
                            viewModel = viewModel,
                            topExtraPadding = headerHeightDp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Floating Frosted TopBar + TabBar anchored at top over scrolling content
            CompositionLocalProvider(LocalBlurHazeState provides libraryHazeState) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onGloballyPositioned { headerHeightPx = it.size.height },
                ) {
                    AuxioTopBar(
                        title = stringResource(R.string.app_name),
                        subtitle =
                            when (loadState) {
                                is LibraryLoadState.Ready ->
                                    stringResource(R.string.fmt_song_count, loadState.library.songs.size)
                                else -> null
                            },
                        showBrandMark = true,
                        blurHazeStateOverride = libraryHazeState,
                        actions = {
                            InkletIconButton(
                                onClick = { viewModel.openSheet(ActiveSheet.Sort) },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.testTag("library_sort_button"),
                                seed = 201,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Sort,
                                    contentDescription = stringResource(R.string.lbl_sort),
                                )
                            }
                            InkletIconButton(
                                onClick = { viewModel.scanLibrary() },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.testTag("library_refresh_button"),
                                seed = 202,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Refresh,
                                    contentDescription = stringResource(R.string.set_reindex),
                                )
                            }
                        },
                    )
                    com.example.ui.theme.BlurSegmentedTabBar(
                        items = visibleTabs.map { stringResource(tabLabelRes(it)) },
                        selectedIndex = visibleTabs.indexOf(selectedTab).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.selectTab(visibleTabs[idx]) },
                        scrollable = visibleTabs.size > 4,
                        hazeStateOverride = libraryHazeState,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs),
                    )
                }
            }
        }
        return
    }

    if (isLiquid) {
        val libraryLiquidState = rememberLayerBackdrop()
        val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableIntStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }
        val causticPhase = rememberLiquidSurfacePhase(active = true, periodMillis = 7600)

        Box(modifier = modifier.fillMaxSize()) {
            // Scrollable library content captured by layerBackdrop so floating TopBar & TabBar refract live items!
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(libraryLiquidState),
            ) {
                LiquidGlassBackdropCanvas(
                    isDark = d >= 0.5f,
                    phaseProvider = { causticPhase?.value ?: 0.7f },
                    modifier = Modifier.fillMaxSize(),
                )
                when (loadState) {
                    is LibraryLoadState.NeedsPermission -> {
                        InkStateMessage(
                            title = stringResource(R.string.empty_permission_title),
                            description = stringResource(R.string.empty_permission_desc),
                            actionLabel = stringResource(R.string.lbl_grant_permission),
                            onAction = onRequestPermission,
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp, bottom = 128.dp),
                        )
                    }
                    is LibraryLoadState.Loading -> {
                        InkStateMessage(
                            title = stringResource(R.string.lbl_indexing),
                            description = stringResource(R.string.empty_loading_desc),
                            isLoading = true,
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    }
                    is LibraryLoadState.Error -> {
                        InkStateMessage(
                            title = stringResource(R.string.empty_error_title),
                            description = loadState.message,
                            actionLabel = stringResource(R.string.lbl_retry),
                            onAction = { viewModel.scanLibrary() },
                            modifier = Modifier.fillMaxSize().padding(top = headerHeightDp),
                        )
                    }
                    is LibraryLoadState.Ready -> {
                        val library = loadState.library
                        val currentSort = sortOptions[selectedTab] ?: SortOption()
                        LibraryTabContent(
                            tab = selectedTab,
                            library = library,
                            sortOption = currentSort,
                            settings = settings,
                            playbackState = playbackState,
                            favoriteIds = favoriteIds,
                            historyEntries = historyEntries,
                            showFavoritesOnly = showFavoritesOnly,
                            viewModel = viewModel,
                            topExtraPadding = headerHeightDp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Floating Liquid Glass TopBar + Segmented TabBar anchored at top over scrolling content
            CompositionLocalProvider(LocalLiquidState provides libraryLiquidState) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onGloballyPositioned { headerHeightPx = it.size.height },
                ) {
                    AuxioTopBar(
                        title = stringResource(R.string.app_name),
                        subtitle =
                            when (loadState) {
                                is LibraryLoadState.Ready ->
                                    stringResource(R.string.fmt_song_count, loadState.library.songs.size)
                                else -> null
                            },
                        showBrandMark = true,
                        actions = {
                            InkletIconButton(
                                onClick = { viewModel.openSheet(ActiveSheet.Sort) },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.testTag("library_sort_button"),
                                seed = 201,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Sort,
                                    contentDescription = stringResource(R.string.lbl_sort),
                                )
                            }
                            InkletIconButton(
                                onClick = { viewModel.scanLibrary() },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.testTag("library_refresh_button"),
                                seed = 202,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Refresh,
                                    contentDescription = stringResource(R.string.set_reindex),
                                )
                            }
                        },
                    )
                    LiquidGlassSegmentedTabBar(
                        items = visibleTabs,
                        selectedItem = selectedTab,
                        labelProvider = { stringResource(tabLabelRes(it)) },
                        testTagProvider = { "tab_${it.name.lowercase()}" },
                        onSelect = { viewModel.selectTab(it) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        AuxioTopBar(
            title = stringResource(R.string.app_name),
            subtitle =
                when (loadState) {
                    is LibraryLoadState.Ready ->
                        stringResource(R.string.fmt_song_count, loadState.library.songs.size)
                    else -> null
                },
            showBrandMark = true,
            actions = {
                InkletIconButton(
                    onClick = { viewModel.openSheet(ActiveSheet.Sort) },
                    variant = InkletVariant.Outline,
                    modifier = Modifier.testTag("library_sort_button"),
                    seed = 201,
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Sort,
                        contentDescription = stringResource(R.string.lbl_sort),
                    )
                }
                if (isLiquid) {
                    InkletIconButton(
                        onClick = { viewModel.scanLibrary() },
                        variant = InkletVariant.Outline,
                        modifier = Modifier.testTag("library_refresh_button"),
                        seed = 202,
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Refresh,
                            contentDescription = stringResource(R.string.set_reindex),
                        )
                    }
                } else {
                    IconButton(
                        onClick = { viewModel.scanLibrary() },
                        modifier = Modifier.testTag("library_refresh_button"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Refresh,
                            contentDescription = stringResource(R.string.set_reindex),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            },
        )

        if (isLiquid) {
            LiquidGlassSegmentedTabBar(
                items = visibleTabs,
                selectedItem = selectedTab,
                labelProvider = { tab -> stringResource(tabLabelRes(tab)) },
                testTagProvider = { tab -> "tab_${tab.key}" },
                onSelect = { tab -> viewModel.selectTab(tab) },
                modifier = Modifier.padding(vertical = AuxioSpace.xs),
            )
        } else {
            // Library tabs built with InkletFilterChip
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.sm),
                contentPadding = PaddingValues(horizontal = AuxioSpace.md),
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                items(visibleTabs, key = { it.key }) { tab ->
                    InkletFilterChip(
                        selected = tab == selectedTab,
                        onClick = { viewModel.selectTab(tab) },
                        label = {
                            Text(
                                text = stringResource(tabLabelRes(tab)),
                                maxLines = 1,
                            )
                        },
                        cornerRadius = AuxioRadius.md,
                        modifier = Modifier.testTag("tab_${tab.key}"),
                        seed = tab.ordinal + 300,
                    )
                }
            }
        }

        when (loadState) {
            is LibraryLoadState.NeedsPermission -> {
                InkStateMessage(
                    title = stringResource(R.string.empty_permission_title),
                    description = stringResource(R.string.empty_permission_desc),
                    actionLabel = stringResource(R.string.lbl_grant_permission),
                    onAction = onRequestPermission,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            is LibraryLoadState.Loading -> {
                InkStateMessage(
                    title = stringResource(R.string.lbl_indexing),
                    description = stringResource(R.string.empty_loading_desc),
                    isLoading = true,
                    modifier = Modifier.weight(1f),
                )
            }

            is LibraryLoadState.Error -> {
                InkStateMessage(
                    title = stringResource(R.string.empty_error_title),
                    description = loadState.message,
                    actionLabel = stringResource(R.string.lbl_retry),
                    onAction = { viewModel.scanLibrary() },
                    modifier = Modifier.weight(1f),
                )
            }

            is LibraryLoadState.Ready -> {
                val library = loadState.library
                val currentSort = sortOptions[selectedTab] ?: SortOption()
                LibraryTabContent(
                    tab = selectedTab,
                    library = library,
                    sortOption = currentSort,
                    settings = settings,
                    playbackState = playbackState,
                    favoriteIds = favoriteIds,
                    historyEntries = historyEntries,
                    showFavoritesOnly = showFavoritesOnly,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LibraryTabContent(
    tab: LibraryTab,
    library: MusicLibrary,
    sortOption: SortOption,
    settings: AuxioSettings,
    playbackState: PlaybackState,
    favoriteIds: Set<Long>,
    historyEntries: List<ListeningHistoryEntity>,
    showFavoritesOnly: Boolean,
    viewModel: AuxioViewModel,
    topExtraPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppReduceMotion.current
    val style = LocalAppVisualStyle.current
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isBlur = style == AppVisualStyle.BLUR_THEME
    AnimatedContent(
        targetState = tab,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                val forward = targetState.ordinal >= initialState.ordinal
                val dir = if (forward) 1 else -1
                val slideSpec = AuxioMotion.screenSlideSpring(style)
                (fadeIn(AuxioMotion.enterTween(290)) +
                    slideInHorizontally(slideSpec) { (it * 0.28f).toInt() * dir } +
                    scaleIn(AuxioMotion.enterTween(290), initialScale = 0.96f)) togetherWith
                    (fadeOut(AuxioMotion.exitTween(180)) +
                        slideOutHorizontally(AuxioMotion.exitTween(195)) { -(it * 0.14f).toInt() * dir } +
                        scaleOut(AuxioMotion.exitTween(180), targetScale = 0.97f))
            }
        },
        modifier = modifier,
        label = "library_tab_transition",
    ) { activeTab ->
        when (activeTab) {
        LibraryTab.SONGS -> {
            val baseSongs by
                remember(library.songs, sortOption, settings.intelligentSorting) {
                    derivedStateOf {
                        viewModel.sortedSongs(library.songs, sortOption, settings.intelligentSorting)
                    }
                }
            val songs by
                remember(baseSongs, favoriteIds, showFavoritesOnly) {
                    derivedStateOf {
                        if (showFavoritesOnly) baseSongs.filter { it.id in favoriteIds }
                        else baseSongs
                    }
                }
            if (baseSongs.isEmpty()) {
                InkStateMessage(
                    title = stringResource(R.string.empty_songs_title),
                    description = stringResource(R.string.empty_songs_desc),
                    actionLabel = stringResource(R.string.lbl_retry),
                    onAction = { viewModel.scanLibrary() },
                    modifier = Modifier.fillMaxSize().padding(top = topExtraPadding),
                )
            } else {
                val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topExtraPadding, bottom = blurBottomPad),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    item(key = "songs_header_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = AuxioSpace.xs),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletFilterChip(
                                selected = !showFavoritesOnly,
                                onClick = { viewModel.setShowFavoritesOnly(false) },
                                label = { Text(stringResource(R.string.lbl_filter_all)) },
                                cornerRadius = AuxioRadius.md,
                                modifier = Modifier.testTag("filter_all_songs"),
                                seed = 420,
                            )
                            InkletFilterChip(
                                selected = showFavoritesOnly,
                                onClick = { viewModel.setShowFavoritesOnly(true) },
                                label = { Text(stringResource(R.string.lbl_favorites)) },
                                cornerRadius = AuxioRadius.md,
                                modifier = Modifier.testTag("filter_favorites_only"),
                                seed = 421,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            AuxioButtonInkScope {
                                InkletButton(
                                    onClick = { viewModel.playSongs(songs, 0, shuffle = true) },
                                    enabled = songs.isNotEmpty(),
                                    variant = InkletVariant.Outline,
                                    cornerRadius = AuxioRadius.md,
                                    modifier = Modifier.testTag("songs_shuffle_all"),
                                    seed = 401,
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(AuxioSpace.xs))
                                    Text(stringResource(R.string.lbl_shuffle))
                                }
                            }
                        }
                    }
                    if (songs.isEmpty()) {
                        item(key = "empty_favorites") {
                            InkStateMessage(
                                title = stringResource(R.string.empty_favorites_title),
                                description = stringResource(R.string.empty_favorites_desc),
                            )
                        }
                    } else {
                        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                            Box(
                                modifier =
                                    Modifier
                                        .animateItem()
                                        .creativeItemEntrance(index = index),
                            ) {
                                SongCardRow(
                                    song = song,
                                    isCurrent = playbackState.currentSong?.id == song.id,
                                    isPlaying = playbackState.isPlaying,
                                    roundCovers = settings.roundCovers,
                                    onClick = {
                                        viewModel.playSongs(songs, index)
                                    },
                                    onMoreClick = { viewModel.openSheet(ActiveSheet.SongMenu(song)) },
                                )
                            }
                        }
                    }
                }
            }
        }

        LibraryTab.ALBUMS -> {
            val albums by
                remember(library.albums, sortOption, settings.intelligentSorting) {
                    derivedStateOf {
                        viewModel.sortedAlbums(library.albums, sortOption, settings.intelligentSorting)
                    }
                }
            if (albums.isEmpty()) {
                InkStateMessage(
                    title = stringResource(R.string.empty_albums_title),
                    description = stringResource(R.string.empty_songs_desc),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topExtraPadding, bottom = blurBottomPad),
                    horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    items(albums, key = { it.id }) { album ->
                        Box(modifier = Modifier.animateItem()) {
                            AlbumGridCard(
                                album = album,
                                roundCovers = settings.roundCovers,
                                onClick = { viewModel.openDetail(DetailRoute.AlbumDetail(album.id)) },
                            )
                        }
                    }
                }
            }
        }

        LibraryTab.ARTISTS -> {
            val artists by
                remember(library.artists, sortOption, settings.intelligentSorting) {
                    derivedStateOf {
                        viewModel.sortedArtists(library.artists, sortOption, settings.intelligentSorting)
                    }
                }
            if (artists.isEmpty()) {
                InkStateMessage(
                    title = stringResource(R.string.empty_artists_title),
                    description = stringResource(R.string.empty_songs_desc),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topExtraPadding, bottom = blurBottomPad),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    items(artists, key = { it.id }) { artist ->
                        Box(modifier = Modifier.animateItem()) {
                            ArtistCardRow(
                                artist = artist,
                                roundCovers = settings.roundCovers,
                                onClick = { viewModel.openDetail(DetailRoute.ArtistDetail(artist.id)) },
                            )
                        }
                    }
                }
            }
        }

        LibraryTab.GENRES -> {
            val genres by
                remember(library.genres, sortOption, settings.intelligentSorting) {
                    derivedStateOf {
                        viewModel.sortedGenres(library.genres, sortOption, settings.intelligentSorting)
                    }
                }
            if (genres.isEmpty()) {
                InkStateMessage(
                    title = stringResource(R.string.empty_genres_title),
                    description = stringResource(R.string.empty_songs_desc),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topExtraPadding, bottom = blurBottomPad),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    items(genres, key = { it.name }) { genre ->
                        Box(modifier = Modifier.animateItem()) {
                            GenreCardRow(
                                genre = genre,
                                onClick = { viewModel.openDetail(DetailRoute.GenreDetail(genre.name)) },
                            )
                        }
                    }
                }
            }
        }

        LibraryTab.PLAYLISTS -> {
            val playlists by
                remember(library.playlists, sortOption, settings.intelligentSorting) {
                    derivedStateOf {
                        viewModel.sortedPlaylists(library.playlists, sortOption, settings.intelligentSorting)
                    }
                }
            val songIdSet = remember(library.songs) { library.songs.map { it.id }.toHashSet() }
            val recentCount = remember(historyEntries, songIdSet) { historyEntries.count { it.songId in songIdSet }.coerceAtMost(50) }
            val mostPlayedCount = remember(historyEntries, songIdSet) { historyEntries.count { it.playCount > 0 && it.songId in songIdSet }.coerceAtMost(50) }
            val recentAddedCount = remember(library.songs) { library.songs.size.coerceAtMost(50) }
            val favCount = remember(favoriteIds, songIdSet) { favoriteIds.count { it in songIdSet } }
            val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topExtraPadding, bottom = blurBottomPad),
                verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                item(key = "smart_lists_header") {
                    Text(
                        text = stringResource(R.string.lbl_smart_lists),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AuxioSpace.xs, vertical = AuxioSpace.xs),
                    )
                }
                item(key = "smart_lists_row_1") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        SmartListTile(
                            title = stringResource(R.string.lbl_recently_played),
                            count = recentCount,
                            icon = AuxioIcon.Timer,
                            seed = 510,
                            testTag = "smart_playlist_${SmartPlaylistType.RECENTLY_PLAYED.key}",
                            onClick = {
                                viewModel.openDetail(DetailRoute.SmartPlaylistDetail(SmartPlaylistType.RECENTLY_PLAYED))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SmartListTile(
                            title = stringResource(R.string.lbl_most_played),
                            count = mostPlayedCount,
                            icon = AuxioIcon.GraphicEq,
                            seed = 511,
                            testTag = "smart_playlist_${SmartPlaylistType.MOST_PLAYED.key}",
                            onClick = {
                                viewModel.openDetail(DetailRoute.SmartPlaylistDetail(SmartPlaylistType.MOST_PLAYED))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "smart_lists_row_2") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        SmartListTile(
                            title = stringResource(R.string.lbl_recently_added),
                            count = recentAddedCount,
                            icon = AuxioIcon.LibraryMusic,
                            seed = 512,
                            testTag = "smart_playlist_${SmartPlaylistType.RECENTLY_ADDED.key}",
                            onClick = {
                                viewModel.openDetail(DetailRoute.SmartPlaylistDetail(SmartPlaylistType.RECENTLY_ADDED))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SmartListTile(
                            title = stringResource(R.string.lbl_favorites),
                            count = favCount,
                            icon = AuxioIcon.Favorite,
                            seed = 513,
                            testTag = "smart_playlist_${SmartPlaylistType.FAVORITES.key}",
                            onClick = {
                                viewModel.openDetail(DetailRoute.SmartPlaylistDetail(SmartPlaylistType.FAVORITES))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "create_playlist_action") {
                    Spacer(modifier = Modifier.height(AuxioSpace.xs))
                    AuxioButtonInkScope {
                        InkletButton(
                            onClick = { viewModel.openSheet(ActiveSheet.NewPlaylist) },
                            variant = InkletVariant.Solid,
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.fillMaxWidth().testTag("create_playlist_button"),
                            seed = 501,
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(AuxioSpace.xs))
                            Text(stringResource(R.string.lbl_new_playlist))
                        }
                    }
                }
                if (playlists.isEmpty()) {
                    item(key = "empty_playlists") {
                        InkStateMessage(
                            title = stringResource(R.string.empty_playlists_title),
                            description = stringResource(R.string.empty_playlists_desc),
                        )
                    }
                } else {
                    items(playlists, key = { it.id }) { playlist ->
                        Box(modifier = Modifier.animateItem()) {
                            PlaylistCardRow(
                                playlist = playlist,
                                onClick = {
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
}

@Composable
private fun SmartListTile(
    title: String,
    count: Int,
    icon: AuxioIcon,
    seed: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InkletCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            AuxioThemedIcon(
                icon = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.fmt_song_count, count),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun AlbumGridCard(
    album: Album,
    roundCovers: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seed = remember(album.id) { album.id.hashCode() + 17 }
    InkletCard(
        modifier = modifier.fillMaxWidth().testTag("album_card_${album.id}"),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Column(modifier = Modifier.padding(AuxioSpace.sm)) {
            InkCoverArt(
                uri = album.albumArtUri,
                contentDescription = album.title,
                seed = seed,
                round = roundCovers,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                cornerRadius = AuxioRadius.sm,
            )
            Spacer(modifier = Modifier.height(AuxioSpace.sm))
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    if (album.year > 0) {
                        "${album.year} • ${stringResource(R.string.fmt_song_count, album.songCount)}"
                    } else {
                        stringResource(R.string.fmt_song_count, album.songCount)
                    },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ArtistCardRow(
    artist: Artist,
    roundCovers: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seed = remember(artist.id) { artist.id.hashCode() + 29 }
    InkletCard(
        modifier = modifier.fillMaxWidth().testTag("artist_card_${artist.id}"),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            InkCoverArt(
                uri = artist.albumArtUri,
                contentDescription = artist.name,
                seed = seed,
                round = roundCovers,
                modifier = Modifier.size(48.dp),
                cornerRadius = AuxioRadius.lg,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            R.string.fmt_artist_meta,
                            artist.albums.size,
                            artist.songs.size,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = formatDuration(artist.totalDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun GenreCardRow(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seed = remember(genre.name) { genre.name.hashCode() }
    InkletCard(
        modifier = modifier.fillMaxWidth().testTag("genre_card_${genre.name}"),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = genre.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.fmt_song_count, genre.songs.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatDuration(genre.totalDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PlaylistCardRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seed = remember(playlist.id) { playlist.id.hashCode() + 41 }
    InkletCard(
        modifier = modifier.fillMaxWidth().testTag("playlist_card_${playlist.id}"),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.fmt_song_count, playlist.songIds.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InkletIconButton(
                onClick = onMoreClick,
                variant = InkletVariant.Outline,
                modifier = Modifier.testTag("playlist_edit_${playlist.id}"),
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

fun tabLabelRes(tab: LibraryTab): Int =
    when (tab) {
        LibraryTab.SONGS -> R.string.lbl_songs
        LibraryTab.ALBUMS -> R.string.lbl_albums
        LibraryTab.ARTISTS -> R.string.lbl_artists
        LibraryTab.GENRES -> R.string.lbl_genres
        LibraryTab.PLAYLISTS -> R.string.lbl_playlists
    }
