package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BrowseMediaPreview
import com.example.data.ChannelItem
import com.example.data.EpgProgram
import com.example.data.M3uParser
import com.example.data.ParsedChannel
import com.example.data.PlaybackSyncState
import com.example.data.Playlist
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.XtreamCatalog
import com.example.data.XtreamCategory
import com.example.ui.components.CategoryRowCard
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.LiveChannelGridCard
import com.example.ui.components.LocalNavigationRailFocusRequester
import com.example.ui.components.LocalSidebarFocusBridge
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.SteadyListBringIntoViewSpec
import com.example.ui.components.TiviMateTopHeaderBar
import com.example.ui.components.TopPlaylistsButton
import com.example.ui.components.TopProfileAvatarButton
import com.example.ui.components.rememberIsTelevision
import com.example.ui.components.verticalViewportEdgeEffect
import com.example.ui.state.BrowseScrollState
import com.example.ui.state.CategoryScrollAnchor
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMatePanelBg

private const val BROWSE_PAGE_SIZE = 120
private const val BROWSE_ALL_ID = "__ALL__"
private const val BROWSE_RECENTLY_ADDED_ID = "__RECENTLY_ADDED__"
private const val RECENTLY_ADDED_LIMIT = 150
private const val GRID_KEY_PREFIX = "grow::"
private const val DEFAULT_CAT_KEY = "__CAT_LIST__"
private const val CATEGORY_FOCUS_SETTLE_DELAY_MS = 260L

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogBrowseScreen(
    contentType: StreamContentType,
    playlistsState: UiState<List<Playlist>>,
    channelsState: UiState<List<ChannelItem>>,
    xtreamCatalogs: Map<String, XtreamCatalog>,
    catalogLoadingIds: Set<String>,
    catalogErrors: Map<String, String>,
    syncState: PlaybackSyncState?,
    userDisplayName: String,
    userPhotoUrl: String?,
    isBusy: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onRefreshXtream: (Playlist) -> Unit,
    onOpenAddPlaylist: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemoStreams: () -> Unit,
    onOpenProfile: () -> Unit,
    initialScrollState: BrowseScrollState = BrowseScrollState(),
    onUpdateScrollState: ((BrowseScrollState) -> BrowseScrollState) -> Unit = {},
    isOverlayOpen: Boolean = false,
    hasInlineMiniPlayer: Boolean = false,
    activePlayingChannelId: String? = null,
    browsePreviewDetail: BrowseMediaPreview? = null,
    onRequestBrowsePreview: (ChannelItem?) -> Unit = {},
    browseEpgMap: Map<String, List<EpgProgram>> = emptyMap(),
    onRequestEpgBatch: (List<ChannelItem>) -> Unit = {},
    activePlayerEpgState: UiState<List<EpgProgram>>? = null,
    embeddedLiveVideoPreview: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isTv = rememberIsTelevision()
    var selectedPlaylistFilterId by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.selectedPlaylistFilterId)
    }
    var selectedCategoryKey by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.selectedCategoryKey)
    }
    var focusedCategoryKey by remember(contentType) {
        mutableStateOf(selectedCategoryKey)
    }
    var categoryNavTick by remember(contentType) {
        mutableIntStateOf(0)
    }
    var pendingFocusContentTick by remember(contentType) {
        mutableIntStateOf(0)
    }
    var visibleLimit by rememberSaveable(contentType) {
        mutableIntStateOf(initialScrollState.visibleLimit.coerceAtLeast(BROWSE_PAGE_SIZE))
    }
    var lastSelectedItemId by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.lastSelectedItemId)
    }
    var suppressCategoryFocusSwitch by remember(contentType) {
        mutableStateOf(true)
    }

    LaunchedEffect(contentType) {
        delay(350L)
        if (!isOverlayOpen) {
            suppressCategoryFocusSwitch = false
        }
    }

    val scrollStateRef = remember(contentType) { ScrollStateHolder(initialScrollState) }
    val updateScrollState: ((BrowseScrollState) -> BrowseScrollState) -> Unit =
        remember(contentType, onUpdateScrollState) {
            { transform ->
                scrollStateRef.value = transform(scrollStateRef.value)
                onUpdateScrollState(transform)
            }
        }

    // Sync filter metadata back to ViewModel without clobbering visibleLimit on re-entry/rotation
    LaunchedEffect(selectedPlaylistFilterId, selectedCategoryKey, visibleLimit, lastSelectedItemId) {
        updateScrollState { state ->
            state.copy(
                selectedPlaylistFilterId = selectedPlaylistFilterId,
                selectedCategoryKey = selectedCategoryKey,
                searchQuery = "",
                visibleLimit = visibleLimit,
                lastSelectedItemId = lastSelectedItemId,
            )
        }
    }

    val selectPlaylistFilter: (String?) -> Unit = { filterId ->
        if (selectedPlaylistFilterId != filterId) {
            selectedPlaylistFilterId = filterId
            focusedCategoryKey = null
            selectedCategoryKey = null
            visibleLimit = BROWSE_PAGE_SIZE
            updateScrollState { state ->
                state.copy(
                    categoryScrollIndex = 0,
                    categoryScrollOffset = 0,
                )
            }
        }
    }

    val selectCategory: (String?) -> Unit = { catKey ->
        if (selectedCategoryKey != catKey) {
            selectedCategoryKey = catKey
            visibleLimit = BROWSE_PAGE_SIZE
        }
    }

    val openCategoryAndFocusContent: (String?) -> Unit = { catKey ->
        focusedCategoryKey = catKey
        selectCategory(catKey)
        pendingFocusContentTick++
    }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val cloudChannels = (channelsState as? UiState.Success)?.data.orEmpty()
    val overlayByUrl = remember(cloudChannels) {
        cloudChannels.associateBy { it.streamUrl }
    }
    val xtreamPlaylists = remember(playlists) { playlists.filter { it.isXtream } }
    val isSyncingAny = catalogLoadingIds.isNotEmpty()
    val firstError = remember(catalogErrors) { catalogErrors.entries.firstOrNull() }

    val cloudOnlyItems = remember(cloudChannels, xtreamCatalogs, contentType, selectedPlaylistFilterId) {
        cloudChannels.filter { ch ->
            if (selectedPlaylistFilterId != null && selectedPlaylistFilterId != ch.playlistId) return@filter false
            // Xtream playlists already provide their complete catalog; ignore cloud-history
            // overlay records (such as watched series episodes saved as VOD) so they never append
            // stray categories or items at the bottom of Movies/Series/Live TV.
            if (ch.playlistId in xtreamCatalogs) return@filter false
            if (contentType == StreamContentType.VOD && M3uParser.isLikelySeriesEpisode(ch.streamUrl, ch.title)) {
                return@filter false
            }
            ch.parsedType == contentType
        }
    }

    val totalSectionCount = remember(xtreamCatalogs, cloudOnlyItems, contentType, selectedPlaylistFilterId) {
        var count = cloudOnlyItems.size
        xtreamCatalogs.forEach { (plId, catalog) ->
            if (selectedPlaylistFilterId == null || selectedPlaylistFilterId == plId) {
                count += catalog.itemsFor(contentType).size
            }
        }
        count
    }

    val sectionCategories = remember(xtreamCatalogs, cloudOnlyItems, contentType, selectedPlaylistFilterId) {
        val result = mutableListOf<Pair<String, XtreamCategory>>()
        val usedIds = HashSet<String>()

        xtreamCatalogs.forEach { (plId, catalog) ->
            if (selectedPlaylistFilterId != null && selectedPlaylistFilterId != plId) return@forEach
            catalog.categoriesFor(contentType).forEach { cat ->
                val key = "${plId}::${cat.id}"
                if (usedIds.add(key)) {
                    result.add(key to cat)
                }
            }
        }

        if (cloudOnlyItems.isNotEmpty()) {
            cloudOnlyItems.groupBy { it.groupName.ifBlank { "Genel" } }.forEach { (groupName, list) ->
                val key = "group::$groupName"
                if (usedIds.add(key)) {
                    result.add(
                        key to XtreamCategory(
                            id = groupName,
                            name = groupName,
                            contentType = contentType,
                            count = list.size,
                        )
                    )
                }
            }
        }
        result
    }

    val playlistUserIds = remember(playlists) {
        playlists.associate { it.id to it.userId }
    }

    // O(1) category lookup WITHOUT hashing/converting 20,000+ items on main thread!
    val filteredRawEntries = remember(
        xtreamCatalogs,
        cloudOnlyItems,
        contentType,
        selectedPlaylistFilterId,
        selectedCategoryKey,
    ) {
        val raw = ArrayList<BrowseRawEntry>(256)
        when {
            selectedCategoryKey == BROWSE_RECENTLY_ADDED_ID -> {
                val allForType = ArrayList<BrowseRawEntry>(512)
                xtreamCatalogs.forEach { (plId, catalog) ->
                    if (selectedPlaylistFilterId != null && selectedPlaylistFilterId != plId) return@forEach
                    catalog.itemsFor(contentType).forEach {
                        allForType.add(BrowseRawEntry.Xtream(plId, it))
                    }
                }
                cloudOnlyItems.forEach { ch ->
                    allForType.add(BrowseRawEntry.Cloud(ch))
                }
                allForType.sortWith(
                    compareByDescending<BrowseRawEntry> { entry ->
                        when (entry) {
                            is BrowseRawEntry.Xtream -> entry.parsed.addedAtEpochSec
                            is BrowseRawEntry.Cloud -> entry.channel.createdAt?.seconds ?: 0L
                        }
                    }.thenByDescending { entry ->
                        when (entry) {
                            is BrowseRawEntry.Xtream -> entry.parsed.externalId.toLongOrNull() ?: 0L
                            is BrowseRawEntry.Cloud -> entry.channel.externalId.toLongOrNull() ?: 0L
                        }
                    }
                )
                val limit = minOf(allForType.size, RECENTLY_ADDED_LIMIT)
                for (i in 0 until limit) {
                    raw.add(allForType[i])
                }
            }

            selectedCategoryKey != null &&
                selectedCategoryKey != BROWSE_ALL_ID &&
                selectedCategoryKey!!.startsWith("group::") -> {
                val targetGroup = selectedCategoryKey!!.removePrefix("group::")
                cloudOnlyItems.forEach { ch ->
                    if (ch.groupName.ifBlank { "Genel" } == targetGroup) {
                        raw.add(BrowseRawEntry.Cloud(ch))
                    }
                }
            }

            selectedCategoryKey != null && selectedCategoryKey != BROWSE_ALL_ID -> {
                val parts = selectedCategoryKey!!.split("::", limit = 2)
                val targetPl = parts.getOrNull(0).orEmpty()
                val targetCat = parts.getOrNull(1).orEmpty()
                val catalog = xtreamCatalogs[targetPl]
                if (catalog != null && (selectedPlaylistFilterId == null || selectedPlaylistFilterId == targetPl)) {
                    catalog.itemsForCategory(contentType, targetCat).forEach {
                        raw.add(BrowseRawEntry.Xtream(targetPl, it))
                    }
                }
            }

            else -> {
                xtreamCatalogs.forEach { (plId, catalog) ->
                    if (selectedPlaylistFilterId != null && selectedPlaylistFilterId != plId) return@forEach
                    catalog.itemsFor(contentType).forEach {
                        raw.add(BrowseRawEntry.Xtream(plId, it))
                    }
                }
                cloudOnlyItems.forEach { ch ->
                    raw.add(BrowseRawEntry.Cloud(ch))
                }
            }
        }
        raw
    }

    val watchedUrls = remember(overlayByUrl) {
        overlayByUrl.values.asSequence()
            .filter { it.isWatched }
            .mapTo(HashSet()) { it.streamUrl }
    }

    val orderedRawEntries = remember(filteredRawEntries, contentType, watchedUrls) {
        if (contentType == StreamContentType.LIVE || watchedUrls.isEmpty() || filteredRawEntries.size <= 1) {
            filteredRawEntries
        } else {
            val unwatched = ArrayList<BrowseRawEntry>(filteredRawEntries.size)
            val watched = ArrayList<BrowseRawEntry>()
            filteredRawEntries.forEach { entry ->
                val isWatched = when (entry) {
                    is BrowseRawEntry.Cloud -> entry.channel.isWatched || entry.channel.streamUrl in watchedUrls
                    is BrowseRawEntry.Xtream -> entry.parsed.streamUrl in watchedUrls
                }
                if (isWatched) watched.add(entry) else unwatched.add(entry)
            }
            if (watched.isEmpty()) {
                filteredRawEntries
            } else {
                unwatched.addAll(watched)
                unwatched
            }
        }
    }

    val filteredTotalCount = orderedRawEntries.size

    // Ensure the active playing channel or last-selected item is within visibleLimit after zapping/returning
    LaunchedEffect(activePlayingChannelId, lastSelectedItemId, orderedRawEntries.size) {
        val desiredId = (if (contentType == StreamContentType.LIVE && !activePlayingChannelId.isNullOrBlank()) {
            activePlayingChannelId
        } else {
            lastSelectedItemId
        }).takeIf { it.isNotBlank() } ?: return@LaunchedEffect

        if (orderedRawEntries.size <= visibleLimit) return@LaunchedEffect
        val matchIdx = orderedRawEntries.indexOfFirst { entry ->
            when (entry) {
                is BrowseRawEntry.Cloud -> entry.channel.id == desiredId
                is BrowseRawEntry.Xtream -> {
                    val overlayId = overlayByUrl[entry.parsed.streamUrl]?.id
                    overlayId == desiredId || M3uParser.channelDocId(entry.parsed.streamUrl) == desiredId
                }
            }
        }
        if (matchIdx >= visibleLimit) {
            visibleLimit = ((matchIdx / BROWSE_PAGE_SIZE) + 1) * BROWSE_PAGE_SIZE
        }
    }

    // Materialize ONLY the visible slice (<= visibleLimit) into ChannelItem with cloud favorite/progress overlays
    val displayedItems = remember(orderedRawEntries, visibleLimit, overlayByUrl, playlistUserIds) {
        val slice = orderedRawEntries.take(visibleLimit)
        val out = ArrayList<ChannelItem>(slice.size)
        val seenUrls = HashSet<String>(slice.size * 2)
        slice.forEach { entry ->
            when (entry) {
                is BrowseRawEntry.Cloud -> {
                    if (seenUrls.add(entry.channel.streamUrl)) {
                        out.add(
                            if (contentType == StreamContentType.LIVE) {
                                entry.channel.copy(
                                    contentType = StreamContentType.LIVE.raw,
                                    positionMs = 0L,
                                    durationMs = 0L,
                                )
                            } else {
                                entry.channel
                            }
                        )
                    }
                }
                is BrowseRawEntry.Xtream -> {
                    val p = entry.parsed
                    if (seenUrls.add(p.streamUrl)) {
                        val overlay = overlayByUrl[p.streamUrl]
                        out.add(
                            overlay?.copy(
                                contentType = p.contentType.raw,
                                positionMs = if (p.contentType == StreamContentType.LIVE) 0L else overlay.positionMs,
                                durationMs = if (p.contentType == StreamContentType.LIVE) 0L else overlay.durationMs,
                                categoryId = p.categoryId,
                                groupName = p.groupName,
                                playlistId = entry.playlistId,
                                externalId = overlay.externalId.ifBlank { p.externalId },
                                tvArchive = p.tvArchive,
                                tvArchiveDuration = p.tvArchiveDuration,
                                epgChannelId = overlay.epgChannelId.ifBlank { p.epgChannelId },
                            ) ?: ChannelItem(
                                id = M3uParser.channelDocId(p.streamUrl),
                                userId = playlistUserIds[entry.playlistId].orEmpty(),
                                playlistId = entry.playlistId,
                                title = p.title,
                                groupName = p.groupName,
                                streamUrl = p.streamUrl,
                                logoUrl = p.logoUrl,
                                contentType = p.contentType.raw,
                                rating = p.rating,
                                releaseYear = p.releaseYear,
                                plot = p.plot,
                                externalId = p.externalId,
                                categoryId = p.categoryId,
                                tvArchive = p.tvArchive,
                                tvArchiveDuration = p.tvArchiveDuration,
                                epgChannelId = p.epgChannelId,
                            )
                        )
                    }
                }
            }
        }
        out
    }

    val screenTitle = when (contentType) {
        StreamContentType.LIVE -> stringResource(R.string.nav_live)
        StreamContentType.SERIES -> stringResource(R.string.nav_series)
        StreamContentType.VOD -> stringResource(R.string.nav_movies)
    }

    val hasAnyPlaylists = playlists.isNotEmpty()
    val showEmptyState = !isSyncingAny && totalSectionCount == 0 && playlistsState is UiState.Success && !hasAnyPlaylists
    val showPosterGrid = contentType == StreamContentType.VOD || contentType == StreamContentType.SERIES
    val recentlyAddedCount = minOf(totalSectionCount, RECENTLY_ADDED_LIMIT)

    val activeCatName = when (selectedCategoryKey) {
        BROWSE_RECENTLY_ADDED_ID -> "Yeni Eklenenler"
        null, BROWSE_ALL_ID -> "Tümü"
        else -> sectionCategories.firstOrNull { it.first == selectedCategoryKey }?.second?.name ?: screenTitle
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactLandscape = !isTv && maxWidth >= 520.dp && maxHeight < 500.dp
        val isSplitPane = isTv || maxWidth >= 660.dp || isCompactLandscape
        val posterCols = if (maxWidth >= 820.dp) 5 else if (isSplitPane) 4 else 2
        val liveCols = 1

        if (!isSplitPane && selectedCategoryKey != null) {
            BackHandler {
                selectCategory(null)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // TiviMate v5.x fills TV/wide split-pane edge-to-edge without an extra top header bar;
            // portrait phone keeps the compact header with Playlists & Profile controls.
            if (!isSplitPane) {
                val subtitleText = if (totalSectionCount > 0 && !isCompactLandscape) {
                    "$totalSectionCount içerik • ${sectionCategories.size} kategori"
                } else null
                TiviMateTopHeaderBar(
                    title = screenTitle,
                    subtitle = subtitleText,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    onOpenPlaylists = onOpenPlaylists,
                    onOpenProfile = onOpenProfile,
                    compact = isCompactLandscape,
                    trailingActions = {
                        val firstXtream = xtreamPlaylists.firstOrNull()
                        if (firstXtream != null) {
                            if (firstXtream.id in catalogLoadingIds) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                IconButton(
                                    onClick = { onRefreshXtream(firstXtream) },
                                    modifier = Modifier.testTag("browse_refresh_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.refresh_playlist),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    },
                )
            }

            if (isSyncingAny) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "Yayıncıdan tüm kategoriler ve içerikler alınıyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            if (firstError != null) {
                val errPl = playlists.firstOrNull { it.id == firstError.key }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = firstError.value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        if (errPl != null) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onRefreshXtream(errPl) },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Tekrar")
                            }
                        }
                    }
                }
            }

            if (showEmptyState) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp),
                ) {
                    item {
                        EmptyArtworkState(
                            title = stringResource(R.string.welcome_empty_title),
                            description = stringResource(R.string.welcome_empty_desc),
                            primaryButtonLabel = if (isBusy) "Yükleniyor…" else stringResource(R.string.add_playlist),
                            onPrimaryClick = { if (!isBusy) onOpenAddPlaylist() },
                            secondaryButtonLabel = stringResource(R.string.load_demo_streams),
                            onSecondaryClick = { if (!isBusy) onLoadDemoStreams() },
                        )
                    }
                }
            } else if (totalSectionCount == 0 && !isSyncingAny && playlistsState is UiState.Success) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp),
                ) {
                    item {
                        EmptyArtworkState(
                            title = "Bu bölümde içerik yok",
                            description = "$screenTitle kategorisinde henüz içerik bulunamadı. Listeler sekmesinden Xtream veya M3U listenizi yenileyebilir veya yeni liste ekleyebilirsiniz.",
                            primaryButtonLabel = stringResource(R.string.add_playlist),
                            onPrimaryClick = onOpenAddPlaylist,
                        )
                    }
                }
            } else if (isSplitPane) {
                // Split-Pane Layout for Tablets & Google TV / Landscape Phone:
                // Left pane: Vertical single-column categories ("alt alta")
                // Right pane: Side-by-side grid items ("yan yana")
                if (playlists.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        item(key = "pl_all") {
                            FilterChip(
                                selected = selectedPlaylistFilterId == null,
                                onClick = { selectPlaylistFilter(null) },
                                label = { Text("Tümü") },
                            )
                        }
                        items(playlists, key = { "pl_${it.id}" }) { pl ->
                            FilterChip(
                                selected = selectedPlaylistFilterId == pl.id,
                                onClick = { selectPlaylistFilter(pl.id) },
                                label = { Text(pl.name, maxLines = 1) },
                            )
                        }
                    }
                }

                // On TV/Tablet split-pane, default Movies & Series directly to "Yeni Eklenenler" (top category)
                LaunchedEffect(isSplitPane, showPosterGrid, selectedPlaylistFilterId) {
                    if (isSplitPane && showPosterGrid && selectedCategoryKey == null) {
                        selectedCategoryKey = BROWSE_RECENTLY_ADDED_ID
                        focusedCategoryKey = BROWSE_RECENTLY_ADDED_ID
                    }
                }

                val cols = if (showPosterGrid) posterCols else liveCols
                val displayed = displayedItems
                val activeCatStorageKey = selectedCategoryKey ?: BROWSE_ALL_ID
                val splitCategoryListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = scrollStateRef.value.categoryScrollIndex,
                    initialFirstVisibleItemScrollOffset = scrollStateRef.value.categoryScrollOffset,
                )
                val splitGridListState = rememberLazyListState()
                val categoryFocusRequesters = remember(contentType) { mutableMapOf<String, FocusRequester>() }
                val itemFocusRequesters = remember(contentType) { mutableMapOf<String, FocusRequester>() }
                val selectedCatRowKey = remember(selectedCategoryKey) {
                    when (selectedCategoryKey) {
                        BROWSE_RECENTLY_ADDED_ID -> "split_cat_recent"
                        null, BROWSE_ALL_ID -> "split_cat_all"
                        else -> "scat_$selectedCategoryKey"
                    }
                }
                val targetRestoreItemId = remember(contentType, activePlayingChannelId, lastSelectedItemId, displayed) {
                    when {
                        contentType == StreamContentType.LIVE &&
                            !activePlayingChannelId.isNullOrBlank() &&
                            displayed.any { it.id == activePlayingChannelId } -> activePlayingChannelId
                        lastSelectedItemId.isNotBlank() &&
                            displayed.any { it.id == lastSelectedItemId } -> lastSelectedItemId
                        else -> ""
                    }
                }

                // Guard against stray TV focus jumping to "Tümü" when PlayerScreen or MediaDetailSheet opens/closes,
                // and immediately restore TV focus right onto the exact channel/movie/series card on Back.
                var wasOverlayOpen by remember(contentType) { mutableStateOf(isOverlayOpen) }
                LaunchedEffect(isOverlayOpen) {
                    if (isOverlayOpen) {
                        suppressCategoryFocusSwitch = true
                        wasOverlayOpen = true
                    } else if (wasOverlayOpen) {
                        wasOverlayOpen = false
                        suppressCategoryFocusSwitch = true
                        if (targetRestoreItemId.isNotBlank()) {
                            val flatIdx = displayed.indexOfFirst { it.id == targetRestoreItemId }
                            if (flatIdx >= 0) {
                                val targetRowIdx = flatIdx / cols.coerceAtLeast(1)
                                val alreadyVisible = splitGridListState.layoutInfo.visibleItemsInfo.any {
                                    it.index == targetRowIdx
                                }
                                if (!alreadyVisible) {
                                    splitGridListState.scrollToItem(targetRowIdx, 0)
                                }
                            }
                        }
                        delay(90L)
                        val restored = if (targetRestoreItemId.isNotBlank()) {
                            val itemReq = itemFocusRequesters[targetRestoreItemId]
                            itemReq != null && runCatching { itemReq.requestFocus() }.isSuccess
                        } else {
                            false
                        }
                        if (!restored) {
                            categoryFocusRequesters[selectedCatRowKey]?.let { catReq ->
                                runCatching { catReq.requestFocus() }
                            }
                        }
                        delay(240L)
                        suppressCategoryFocusSwitch = false
                    }
                }

                // Restore split-pane category list position once when categories become available
                var splitCatRestored by remember(contentType, selectedPlaylistFilterId) { mutableStateOf(false) }
                LaunchedEffect(isSplitPane, sectionCategories.isNotEmpty(), selectedPlaylistFilterId) {
                    if (sectionCategories.isEmpty() || splitCatRestored) return@LaunchedEffect
                    val saved = scrollStateRef.value
                    val savedIdx = saved.categoryScrollIndex
                    val savedOffset = saved.categoryScrollOffset
                    if (savedIdx > 0 || savedOffset > 0) {
                        splitCategoryListState.scrollToItem(
                            savedIdx.coerceIn(0, sectionCategories.size),
                            savedOffset.coerceAtLeast(0),
                        )
                    } else {
                        val selectedIdx = sectionCategories.indexOfFirst { it.first == selectedCategoryKey }
                        if (selectedIdx > 0) {
                            splitCategoryListState.scrollToItem(selectedIdx)
                        }
                    }
                    splitCatRestored = true
                }

                LaunchedEffect(splitCategoryListState, splitCatRestored) {
                    if (!splitCatRestored) return@LaunchedEffect
                    snapshotFlow {
                        if (splitCategoryListState.isScrollInProgress) {
                            null
                        } else {
                            splitCategoryListState.firstVisibleItemIndex to splitCategoryListState.firstVisibleItemScrollOffset
                        }
                    }
                        .distinctUntilChanged()
                        .collect { settled ->
                            val (idx, offset) = settled ?: return@collect
                            updateScrollState { state ->
                                state.copy(
                                    categoryScrollIndex = idx,
                                    categoryScrollOffset = offset,
                                )
                            }
                        }
                }

                // Keep the right-hand content pane steady while rapidly moving up/down across categories,
                // switching only after navigation & scrolling settle (or immediately on OK / D-pad Right).
                LaunchedEffect(focusedCategoryKey, categoryNavTick, splitCategoryListState) {
                    val targetKey = focusedCategoryKey
                    val alreadyMatches = targetKey == selectedCategoryKey ||
                        (targetKey == BROWSE_ALL_ID && selectedCategoryKey == null) ||
                        (targetKey == null && selectedCategoryKey == BROWSE_ALL_ID)
                    if (alreadyMatches) return@LaunchedEffect
                    if (splitCategoryListState.isScrollInProgress) {
                        snapshotFlow { splitCategoryListState.isScrollInProgress }.first { !it }
                    }
                    delay(CATEGORY_FOCUS_SETTLE_DELAY_MS)
                    if (splitCategoryListState.isScrollInProgress) {
                        snapshotFlow { splitCategoryListState.isScrollInProgress }.first { !it }
                        delay(120L)
                    }
                    if (focusedCategoryKey == targetKey && selectedCategoryKey != targetKey) {
                        selectCategory(targetKey)
                    }
                }

                val resolveVisibleCategoryRequester: () -> FocusRequester? = remember(
                    splitCategoryListState,
                    categoryFocusRequesters,
                    selectedCatRowKey,
                ) {
                    {
                        val visible = splitCategoryListState.layoutInfo.visibleItemsInfo
                        val activeReq = categoryFocusRequesters[selectedCatRowKey]
                        var activeVisible = false
                        if (activeReq != null) {
                            for (i in 0 until visible.size) {
                                if (visible[i].key == selectedCatRowKey) {
                                    activeVisible = true
                                    break
                                }
                            }
                        }
                        if (activeVisible) {
                            activeReq
                        } else {
                            var fallback: FocusRequester? = null
                            for (i in 0 until visible.size) {
                                val req = categoryFocusRequesters[visible[i].key as? String]
                                if (req != null) {
                                    fallback = req
                                    break
                                }
                            }
                            fallback ?: activeReq
                        }
                    }
                }

                val focusFirstVisibleContentItem: () -> Boolean = remember(
                    splitGridListState,
                    itemFocusRequesters,
                    displayed,
                    lastSelectedItemId,
                ) {
                    {
                        val visible = splitGridListState.layoutInfo.visibleItemsInfo
                        var firstVisibleReq: FocusRequester? = null
                        for (i in 0 until visible.size) {
                            val keyStr = visible[i].key.toString()
                            if (keyStr.startsWith(GRID_KEY_PREFIX)) {
                                val anchorId = extractAnchorItemId(keyStr)
                                val req = itemFocusRequesters[anchorId]
                                if (req != null) {
                                    firstVisibleReq = req
                                    break
                                }
                            }
                        }
                        val targetReq = firstVisibleReq
                            ?: displayed.firstNotNullOfOrNull { itemFocusRequesters[it.id] }
                        targetReq != null && runCatching { targetReq.requestFocus() }.isSuccess
                    }
                }

                // Register active category row with the overlay SidebarFocusBridge so pressing
                // D-pad Right or selecting a tab on the left menu glides straight onto the active category in 0ms.
                val sidebarFocusBridge = LocalSidebarFocusBridge.current
                val bridgeOwnerKey = when (contentType) {
                    StreamContentType.LIVE -> "LIVE"
                    StreamContentType.SERIES -> "SERIES"
                    StreamContentType.VOD -> "MOVIES"
                }
                DisposableEffect(sidebarFocusBridge, resolveVisibleCategoryRequester, bridgeOwnerKey) {
                    val handler: () -> Boolean = {
                        val req = resolveVisibleCategoryRequester()
                        req != null && runCatching { req.requestFocus() }.isSuccess
                    }
                    sidebarFocusBridge?.ownerKey = bridgeOwnerKey
                    sidebarFocusBridge?.requestPrimaryContentFocus = handler
                    onDispose {
                        if (sidebarFocusBridge?.requestPrimaryContentFocus === handler) {
                            sidebarFocusBridge.requestPrimaryContentFocus = null
                            if (sidebarFocusBridge.ownerKey == bridgeOwnerKey) {
                                sidebarFocusBridge.ownerKey = ""
                            }
                        }
                    }
                }

                // When user clicks or presses Right on a pending category, immediately transfer focus
                // into the first visible item on the right content pane as soon as it mounts.
                LaunchedEffect(pendingFocusContentTick, selectedCategoryKey, displayed.firstOrNull()?.id) {
                    if (pendingFocusContentTick == 0 || isOverlayOpen) return@LaunchedEffect
                    if (selectedCategoryKey != focusedCategoryKey || displayed.isEmpty()) return@LaunchedEffect
                    for (attempt in 0 until 6) {
                        if (focusFirstVisibleContentItem()) {
                            pendingFocusContentTick = 0
                            return@LaunchedEffect
                        }
                        delay(16L)
                    }
                    pendingFocusContentTick = 0
                }

                // Restore split-pane item grid position (survives category switches & portrait <-> landscape rotation)
                var splitGridRestoredFor by remember { mutableStateOf<String?>(null) }
                val splitRestoreKey = "split::$activeCatStorageKey::$cols"
                LaunchedEffect(splitRestoreKey, displayed.isNotEmpty()) {
                    if (displayed.isEmpty() || splitGridRestoredFor == splitRestoreKey) return@LaunchedEffect
                    val saved = scrollStateRef.value.categoryPositions[activeCatStorageKey]
                    val targetPair = computeGridRestorePosition(
                        saved = saved,
                        displayed = displayed,
                        cols = cols,
                        headerCount = 0,
                        isSplitPane = true,
                    )
                    if (targetPair != null) {
                        val maxIdx = displayed.chunked(cols).size.coerceAtLeast(1)
                        splitGridListState.scrollToItem(targetPair.first.coerceIn(0, maxIdx), targetPair.second)
                    } else {
                        splitGridListState.scrollToItem(0, 0)
                    }
                    splitGridRestoredFor = splitRestoreKey
                }

                LaunchedEffect(splitGridListState, splitRestoreKey, cols) {
                    snapshotFlow {
                        if (splitGridListState.isScrollInProgress) {
                            null
                        } else {
                            Triple(
                                splitGridListState.firstVisibleItemIndex,
                                splitGridListState.firstVisibleItemScrollOffset,
                                splitGridListState.layoutInfo.visibleItemsInfo.firstOrNull()?.key?.toString().orEmpty(),
                            )
                        }
                    }
                        .distinctUntilChanged()
                        .collect { settled ->
                            val (idx, offset, firstKey) = settled ?: return@collect
                            if (splitGridRestoredFor != splitRestoreKey) return@collect
                            val anchorId = extractAnchorItemId(firstKey)
                            updateScrollState { state ->
                                val prev = state.categoryPositions[activeCatStorageKey]
                                val nextAnchor = CategoryScrollAnchor(
                                    anchorItemId = anchorId.ifBlank {
                                        if (idx == 0) "" else prev?.anchorItemId.orEmpty()
                                    },
                                    rawIndex = idx,
                                    rawOffset = offset,
                                    cols = cols,
                                    isSplitPane = true,
                                )
                                state.copy(
                                    categoryPositions = state.categoryPositions + (activeCatStorageKey to nextAnchor)
                                )
                            }
                        }
                }

                val edgeFadeBg = TiviMatePanelBg
                val rightEdgeFadeBg = MaterialTheme.colorScheme.background
                CompositionLocalProvider(
                    LocalOverscrollFactory provides null,
                    LocalBringIntoViewSpec provides SteadyListBringIntoViewSpec,
                ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val navRailFocusRequester = LocalNavigationRailFocusRequester.current
                    // LEFT PANE: TiviMate v5.x recessed matte dark Groups column
                    Box(
                        modifier = Modifier
                            .width(if (isCompactLandscape) 176.dp else 238.dp)
                            .fillMaxHeight()
                            .background(TiviMatePanelBg),
                    ) {
                        LazyColumn(
                            state = splitCategoryListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 8.dp,
                                bottom = if (isCompactLandscape) 24.dp else 44.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (showPosterGrid && recentlyAddedCount > 0) {
                                item(key = "split_cat_recent") {
                                    val isRecentSelected = focusedCategoryKey == BROWSE_RECENTLY_ADDED_ID
                                    val rowRequester = remember { FocusRequester() }
                                    DisposableEffect(rowRequester) {
                                        categoryFocusRequesters["split_cat_recent"] = rowRequester
                                        onDispose { categoryFocusRequesters.remove("split_cat_recent", rowRequester) }
                                    }
                                    CategoryRowCard(
                                        name = "Yeni Eklenenler",
                                        count = recentlyAddedCount,
                                        highlighted = isRecentSelected,
                                        onClick = { openCategoryAndFocusContent(BROWSE_RECENTLY_ADDED_ID) },
                                        onFocused = {
                                            if (!suppressCategoryFocusSwitch) {
                                                focusedCategoryKey = BROWSE_RECENTLY_ADDED_ID
                                            }
                                        },
                                        compact = isCompactLandscape,
                                        modifier = Modifier.verticalViewportEdgeEffect(
                                            listState = splitCategoryListState,
                                            itemKey = "split_cat_recent",
                                        ),
                                        cardFocusModifier = Modifier
                                            .focusRequester(rowRequester)
                                            .focusProperties {
                                                canFocus = !isOverlayOpen
                                                if (navRailFocusRequester != null) {
                                                    left = navRailFocusRequester
                                                }
                                            }
                                            .onPreviewKeyEvent { event ->
                                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                                when (event.nativeKeyEvent.keyCode) {
                                                    KeyEvent.KEYCODE_DPAD_UP,
                                                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                                                        categoryNavTick++
                                                        false
                                                    }
                                                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                        if (selectedCategoryKey != BROWSE_RECENTLY_ADDED_ID) {
                                                            openCategoryAndFocusContent(BROWSE_RECENTLY_ADDED_ID)
                                                            true
                                                        } else {
                                                            focusFirstVisibleContentItem()
                                                        }
                                                    }
                                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                        if (navRailFocusRequester != null) {
                                                            runCatching { navRailFocusRequester.requestFocus() }.isSuccess
                                                        } else {
                                                            false
                                                        }
                                                    }
                                                    else -> false
                                                }
                                            },
                                    )
                                }
                            }
                            item(key = "split_cat_all") {
                                val isAllSelected = focusedCategoryKey == null || focusedCategoryKey == BROWSE_ALL_ID
                                val rowRequester = remember { FocusRequester() }
                                DisposableEffect(rowRequester) {
                                    categoryFocusRequesters["split_cat_all"] = rowRequester
                                    onDispose { categoryFocusRequesters.remove("split_cat_all", rowRequester) }
                                }
                                CategoryRowCard(
                                    name = if (contentType == StreamContentType.LIVE) "Tüm kanallar" else "Tümü",
                                    count = totalSectionCount,
                                    highlighted = isAllSelected,
                                    onClick = { openCategoryAndFocusContent(BROWSE_ALL_ID) },
                                    onFocused = {
                                        if (!suppressCategoryFocusSwitch) {
                                            focusedCategoryKey = BROWSE_ALL_ID
                                        }
                                    },
                                    compact = isCompactLandscape,
                                    modifier = Modifier.verticalViewportEdgeEffect(
                                        listState = splitCategoryListState,
                                        itemKey = "split_cat_all",
                                    ),
                                    cardFocusModifier = Modifier
                                        .focusRequester(rowRequester)
                                        .focusProperties {
                                            canFocus = !isOverlayOpen
                                            if (navRailFocusRequester != null) {
                                                left = navRailFocusRequester
                                            }
                                        }
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (event.nativeKeyEvent.keyCode) {
                                                KeyEvent.KEYCODE_DPAD_UP,
                                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                                    categoryNavTick++
                                                    false
                                                }
                                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                    val alreadyAll = selectedCategoryKey == null || selectedCategoryKey == BROWSE_ALL_ID
                                                    if (!alreadyAll) {
                                                        openCategoryAndFocusContent(BROWSE_ALL_ID)
                                                        true
                                                    } else {
                                                        focusFirstVisibleContentItem()
                                                    }
                                                }
                                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                    if (navRailFocusRequester != null) {
                                                        runCatching { navRailFocusRequester.requestFocus() }.isSuccess
                                                    } else {
                                                        false
                                                    }
                                                }
                                                else -> false
                                            }
                                        },
                                )
                            }
                            items(sectionCategories, key = { (key, _) -> "scat_$key" }) { (key, cat) ->
                                val isCatSelected = focusedCategoryKey == key
                                val rowKey = "scat_$key"
                                val rowRequester = remember(rowKey) { FocusRequester() }
                                DisposableEffect(rowKey, rowRequester) {
                                    categoryFocusRequesters[rowKey] = rowRequester
                                    onDispose { categoryFocusRequesters.remove(rowKey, rowRequester) }
                                }
                                CategoryRowCard(
                                    name = cat.name,
                                    count = cat.count,
                                    highlighted = isCatSelected,
                                    onClick = { openCategoryAndFocusContent(key) },
                                    onFocused = {
                                        if (!suppressCategoryFocusSwitch) {
                                            focusedCategoryKey = key
                                        }
                                    },
                                    compact = isCompactLandscape,
                                    modifier = Modifier.verticalViewportEdgeEffect(
                                        listState = splitCategoryListState,
                                        itemKey = rowKey,
                                    ),
                                    cardFocusModifier = Modifier
                                        .focusRequester(rowRequester)
                                        .focusProperties {
                                            canFocus = !isOverlayOpen
                                            if (navRailFocusRequester != null) {
                                                left = navRailFocusRequester
                                            }
                                        }
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (event.nativeKeyEvent.keyCode) {
                                                KeyEvent.KEYCODE_DPAD_UP,
                                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                                    categoryNavTick++
                                                    false
                                                }
                                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                    if (selectedCategoryKey != key) {
                                                        openCategoryAndFocusContent(key)
                                                        true
                                                    } else {
                                                        focusFirstVisibleContentItem()
                                                    }
                                                }
                                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                    if (navRailFocusRequester != null) {
                                                        runCatching { navRailFocusRequester.requestFocus() }.isSuccess
                                                    } else {
                                                        false
                                                    }
                                                }
                                                else -> false
                                            }
                                        },
                                )
                            }
                        }

                        // Soft top & bottom fade scrims so scrolling categories never hard-clip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .align(Alignment.TopCenter)
                                .background(Brush.verticalGradient(listOf(edgeFadeBg, Color.Transparent))),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .align(Alignment.BottomCenter)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, edgeFadeBg))),
                        )
                    }

                    // RIGHT PANE: Authentic TiviMate v5.x Live TV EPG Showcase OR Movies/Series Hero + 5-col Poster Grid
                    var focusedItemId by remember(contentType, activeCatStorageKey) { mutableStateOf<String?>(null) }
                    val focusedOrFirstItem = remember(focusedItemId, activePlayingChannelId, displayed, contentType) {
                        displayed.firstOrNull { it.id == focusedItemId }
                            ?: (if (contentType == StreamContentType.LIVE && !activePlayingChannelId.isNullOrBlank()) {
                                displayed.firstOrNull { it.id == activePlayingChannelId }
                            } else null)
                            ?: displayed.firstOrNull()
                    }

                    // Fetch rich VOD/Series backdrop, cast, director & plot whenever focus settles
                    LaunchedEffect(showPosterGrid, focusedOrFirstItem?.id) {
                        if (showPosterGrid) {
                            onRequestBrowsePreview(focusedOrFirstItem)
                        }
                    }

                    // Live TV EPG clock + visible-window EPG batch loader
                    var liveNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(showPosterGrid) {
                        if (!showPosterGrid) {
                            liveNowMs = System.currentTimeMillis()
                            while (true) {
                                delay(30_000L)
                                liveNowMs = System.currentTimeMillis()
                            }
                        }
                    }
                    LaunchedEffect(showPosterGrid, displayed, splitGridListState) {
                        if (showPosterGrid || displayed.isEmpty()) return@LaunchedEffect
                        snapshotFlow { splitGridListState.firstVisibleItemIndex }
                            .distinctUntilChanged()
                            .collect { firstIdx ->
                                val start = firstIdx.coerceIn(0, (displayed.size - 1).coerceAtLeast(0))
                                val end = (start + 12).coerceAtMost(displayed.size)
                                if (end > start) {
                                    onRequestEpgBatch(displayed.subList(start, end))
                                }
                            }
                    }

                    val activePlayerPrograms = (activePlayerEpgState as? UiState.Success)?.data
                    val resolveEpgFor: (ChannelItem) -> List<EpgProgram> = { ch ->
                        if (activePlayingChannelId != null && ch.id == activePlayingChannelId && !activePlayerPrograms.isNullOrEmpty()) {
                            activePlayerPrograms
                        } else {
                            browseEpgMap[ch.id].orEmpty()
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        if (showPosterGrid) {
                            // Photo 4: TiviMate Movies/Series Hero Backdrop + Metadata + Category Breadcrumb
                            TiviMateVodHeroBackdrop(
                                item = focusedOrFirstItem,
                                preview = browsePreviewDetail,
                                categoryBreadcrumb = activeCatName,
                                compact = isCompactLandscape,
                            )
                        } else {
                            // Photos 1, 2, 3: TiviMate Live TV 16:9 Preview + Bordered Program Info + EPG Time Ruler
                            val windowStartMs = remember(liveNowMs / 60_000L) {
                                computeEpgWindowStartMs(liveNowMs)
                            }
                            TiviMateLiveTopShowcase(
                                focusedChannel = focusedOrFirstItem,
                                programs = focusedOrFirstItem?.let(resolveEpgFor).orEmpty(),
                                categoryName = activeCatName,
                                nowMs = liveNowMs,
                                compact = isCompactLandscape,
                                embeddedLiveVideoPreview = embeddedLiveVideoPreview,
                                onPlayFocusedChannel = { focusedOrFirstItem?.let(onSelectChannel) },
                            )
                            TiviMateEpgTimeRuler(
                                nowMs = liveNowMs,
                                windowStartMs = windowStartMs,
                                compact = isCompactLandscape,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            val splitRows = remember(displayed, cols) { displayed.chunked(cols) }
                            val epgWindowStartMs = remember(liveNowMs / 60_000L) {
                                computeEpgWindowStartMs(liveNowMs)
                            }
                            LazyColumn(
                                state = splitGridListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = if (showPosterGrid) (if (isCompactLandscape) 12.dp else 18.dp) else 0.dp,
                                    end = if (showPosterGrid) (if (isCompactLandscape) 12.dp else 18.dp) else 0.dp,
                                    top = if (showPosterGrid) 4.dp else 2.dp,
                                    bottom = if (isCompactLandscape) 24.dp else 44.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(
                                    if (showPosterGrid) (if (isCompactLandscape) 10.dp else 14.dp) else 3.dp
                                ),
                            ) {
                                if (displayed.isEmpty()) {
                                    item(key = "split_no_matches") {
                                        Text(
                                            text = "Bu kategoride içerik bulunamadı.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                                        )
                                    }
                                } else {
                                    itemsIndexed(splitRows, key = { _, row -> GRID_KEY_PREFIX + row.first().id }) { rowIndex, rowItems ->
                                        val rowKey = GRID_KEY_PREFIX + rowItems.first().id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .verticalViewportEdgeEffect(
                                                    listState = splitGridListState,
                                                    itemKey = rowKey,
                                                ),
                                            horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 12.dp),
                                        ) {
                                            rowItems.forEachIndexed { colIndex, item ->
                                                val handleSelect = {
                                                    lastSelectedItemId = item.id
                                                    updateScrollState { state ->
                                                        val anchor = CategoryScrollAnchor(
                                                            anchorItemId = item.id,
                                                            rawIndex = splitGridListState.firstVisibleItemIndex,
                                                            rawOffset = splitGridListState.firstVisibleItemScrollOffset,
                                                            cols = cols,
                                                            isSplitPane = true,
                                                        )
                                                        state.copy(
                                                            lastSelectedItemId = item.id,
                                                            categoryPositions = state.categoryPositions + (activeCatStorageKey to anchor),
                                                        )
                                                    }
                                                    onSelectChannel(item)
                                                }
                                                val itemRequester = remember(item.id) { FocusRequester() }
                                                DisposableEffect(item.id, itemRequester) {
                                                    itemFocusRequesters[item.id] = itemRequester
                                                    onDispose { itemFocusRequesters.remove(item.id, itemRequester) }
                                                }
                                                val cardFocusMod = Modifier
                                                    .focusRequester(itemRequester)
                                                    .focusProperties {
                                                        canFocus = !isOverlayOpen
                                                        if (colIndex == 0) {
                                                            val catReq = resolveVisibleCategoryRequester()
                                                            if (catReq != null) {
                                                                left = catReq
                                                            }
                                                        }
                                                    }
                                                    .onPreviewKeyEvent { event ->
                                                        if (colIndex == 0 &&
                                                            event.type == KeyEventType.KeyDown &&
                                                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                                                        ) {
                                                            val catReq = resolveVisibleCategoryRequester()
                                                            if (catReq != null) {
                                                                runCatching { catReq.requestFocus() }.isSuccess
                                                            } else {
                                                                false
                                                            }
                                                        } else {
                                                            false
                                                        }
                                                    }
                                                if (showPosterGrid) {
                                                    PosterMediaCard(
                                                        channel = item,
                                                        onClick = handleSelect,
                                                        onToggleFavorite = { onToggleFavorite(item) },
                                                        onFocused = { focusedItemId = item.id },
                                                        cardFocusModifier = cardFocusMod,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                } else {
                                                    TiviMateLiveEpgRow(
                                                        channel = item,
                                                        channelNumber = rowIndex * cols + colIndex + 1,
                                                        programs = resolveEpgFor(item),
                                                        nowMs = liveNowMs,
                                                        windowStartMs = epgWindowStartMs,
                                                        isPlaying = activePlayingChannelId != null && item.id == activePlayingChannelId,
                                                        compact = isCompactLandscape,
                                                        onPlay = handleSelect,
                                                        onToggleFavorite = { onToggleFavorite(item) },
                                                        onFocused = { focusedItemId = item.id },
                                                        cardFocusModifier = cardFocusMod,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                            repeat(cols - rowItems.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                if (filteredTotalCount > displayed.size) {
                                    item(key = "split_load_more") {
                                        OutlinedButton(
                                            onClick = { visibleLimit += BROWSE_PAGE_SIZE },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = if (showPosterGrid) 0.dp else 12.dp, vertical = 8.dp)
                                                .height(48.dp),
                                        ) {
                                            Text("Daha fazla göster (${filteredTotalCount - displayed.size} kaldı)")
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, rightEdgeFadeBg))),
                            )
                        }
                    }
                }
                }
            } else {
                // Phone layout (< 700dp):
                // Root view: Categories strictly 1-column vertical ("alt alta")
                // Inside category: Items side-by-side 2-column grid ("yan yana")
                val showingCategories = selectedCategoryKey == null && sectionCategories.size > 1
                val activeCatStorageKey = selectedCategoryKey ?: BROWSE_ALL_ID
                val displayed = displayedItems
                val phoneHeaderCount = (if (playlists.size > 1) 1 else 0) + 1 // playlistRow? + active_cat_bar

                // Separate LazyListStates so entering a category never clamps or resets the category list position!
                val phoneCategoryListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = scrollStateRef.value.categoryScrollIndex,
                    initialFirstVisibleItemScrollOffset = scrollStateRef.value.categoryScrollOffset,
                )
                val phoneItemsListState = rememberLazyListState()

                var phoneCatRestored by remember(contentType, selectedPlaylistFilterId) { mutableStateOf(false) }
                LaunchedEffect(showingCategories, sectionCategories.isNotEmpty(), selectedPlaylistFilterId) {
                    if (!showingCategories || sectionCategories.isEmpty() || phoneCatRestored) return@LaunchedEffect
                    val saved = scrollStateRef.value
                    val maxIdx = (sectionCategories.size + 2).coerceAtLeast(1)
                    if (saved.categoryScrollIndex > 0 || saved.categoryScrollOffset > 0) {
                        phoneCategoryListState.scrollToItem(
                            saved.categoryScrollIndex.coerceIn(0, maxIdx),
                            saved.categoryScrollOffset.coerceAtLeast(0),
                        )
                    } else {
                        phoneCategoryListState.scrollToItem(0, 0)
                    }
                    phoneCatRestored = true
                }

                LaunchedEffect(phoneCategoryListState, showingCategories, phoneCatRestored) {
                    if (!showingCategories || !phoneCatRestored) return@LaunchedEffect
                    snapshotFlow {
                        phoneCategoryListState.firstVisibleItemIndex to phoneCategoryListState.firstVisibleItemScrollOffset
                    }
                        .distinctUntilChanged()
                        .collect { (idx, offset) ->
                            updateScrollState { state ->
                                state.copy(
                                    categoryScrollIndex = idx,
                                    categoryScrollOffset = offset,
                                )
                            }
                        }
                }

                var phoneItemsRestoredFor by remember { mutableStateOf<String?>(null) }
                val phoneItemsRestoreKey = "phone::$activeCatStorageKey::2"

                LaunchedEffect(showingCategories, phoneItemsRestoreKey, displayed.isNotEmpty()) {
                    if (showingCategories || displayed.isEmpty() || phoneItemsRestoredFor == phoneItemsRestoreKey) {
                        return@LaunchedEffect
                    }
                    val saved = scrollStateRef.value.categoryPositions[activeCatStorageKey]
                    val targetPair = computeGridRestorePosition(
                        saved = saved,
                        displayed = displayed,
                        cols = 2,
                        headerCount = phoneHeaderCount,
                        isSplitPane = false,
                    )
                    if (targetPair != null) {
                        val maxIdx = (displayed.chunked(2).size + phoneHeaderCount).coerceAtLeast(1)
                        phoneItemsListState.scrollToItem(targetPair.first.coerceIn(0, maxIdx), targetPair.second)
                    } else {
                        phoneItemsListState.scrollToItem(0, 0)
                    }
                    phoneItemsRestoredFor = phoneItemsRestoreKey
                }

                LaunchedEffect(phoneItemsListState, showingCategories, phoneItemsRestoreKey) {
                    if (showingCategories) return@LaunchedEffect
                    snapshotFlow {
                        Triple(
                            phoneItemsListState.firstVisibleItemIndex,
                            phoneItemsListState.firstVisibleItemScrollOffset,
                            phoneItemsListState.layoutInfo.visibleItemsInfo.firstOrNull()?.key?.toString().orEmpty(),
                        )
                    }
                        .distinctUntilChanged()
                        .collect { (idx, offset, firstKey) ->
                            if (phoneItemsRestoredFor != phoneItemsRestoreKey) return@collect
                            val anchorId = extractAnchorItemId(firstKey)
                            updateScrollState { state ->
                                val prev = state.categoryPositions[activeCatStorageKey]
                                val nextAnchor = CategoryScrollAnchor(
                                    anchorItemId = anchorId.ifBlank {
                                        if (idx == 0) "" else prev?.anchorItemId.orEmpty()
                                    },
                                    rawIndex = idx,
                                    rawOffset = offset,
                                    cols = 2,
                                    isSplitPane = false,
                                )
                                state.copy(
                                    categoryPositions = state.categoryPositions + (activeCatStorageKey to nextAnchor)
                                )
                            }
                        }
                }

                val phoneEdgeFadeBg = MaterialTheme.colorScheme.background
                if (showingCategories) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                    ) {
                        CompositionLocalProvider(LocalOverscrollFactory provides null) {
                            LazyColumn(
                                state = phoneCategoryListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                        if (playlists.size > 1) {
                            item(key = "playlist_filter_row") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "pl_all") {
                                        FilterChip(
                                            selected = selectedPlaylistFilterId == null,
                                            onClick = { selectPlaylistFilter(null) },
                                            label = { Text("Tümü") },
                                        )
                                    }
                                    items(playlists, key = { "pl_${it.id}" }) { pl ->
                                        FilterChip(
                                            selected = selectedPlaylistFilterId == pl.id,
                                            onClick = { selectPlaylistFilter(pl.id) },
                                            label = { Text(pl.name, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }

                        // Strictly vertical 1-column categories ("alt alta")
                        if (showPosterGrid && recentlyAddedCount > 0) {
                            item(key = "cat_recent") {
                                CategoryRowCard(
                                    name = "Yeni Eklenenler",
                                    count = recentlyAddedCount,
                                    highlighted = true,
                                    modifier = Modifier.verticalViewportEdgeEffect(
                                        listState = phoneCategoryListState,
                                        itemKey = "cat_recent",
                                    ),
                                    onClick = {
                                        updateScrollState { state ->
                                            state.copy(
                                                categoryScrollIndex = phoneCategoryListState.firstVisibleItemIndex,
                                                categoryScrollOffset = phoneCategoryListState.firstVisibleItemScrollOffset,
                                            )
                                        }
                                        selectCategory(BROWSE_RECENTLY_ADDED_ID)
                                    },
                                )
                            }
                        }
                        item(key = "cat_all") {
                            CategoryRowCard(
                                name = "Tümü ($screenTitle)",
                                count = totalSectionCount,
                                highlighted = !showPosterGrid,
                                modifier = Modifier.verticalViewportEdgeEffect(
                                    listState = phoneCategoryListState,
                                    itemKey = "cat_all",
                                ),
                                onClick = {
                                    updateScrollState { state ->
                                        state.copy(
                                            categoryScrollIndex = phoneCategoryListState.firstVisibleItemIndex,
                                            categoryScrollOffset = phoneCategoryListState.firstVisibleItemScrollOffset,
                                        )
                                    }
                                    selectCategory(BROWSE_ALL_ID)
                                },
                            )
                        }
                        items(sectionCategories, key = { (key, _) -> "cat_$key" }) { (key, cat) ->
                            val rowKey = "cat_$key"
                            CategoryRowCard(
                                name = cat.name,
                                count = cat.count,
                                highlighted = false,
                                modifier = Modifier.verticalViewportEdgeEffect(
                                    listState = phoneCategoryListState,
                                    itemKey = rowKey,
                                ),
                                onClick = {
                                    updateScrollState { state ->
                                        state.copy(
                                            categoryScrollIndex = phoneCategoryListState.firstVisibleItemIndex,
                                            categoryScrollOffset = phoneCategoryListState.firstVisibleItemScrollOffset,
                                        )
                                    }
                                    selectCategory(key)
                                },
                            )
                        }
                    }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .align(Alignment.TopCenter)
                                .background(Brush.verticalGradient(listOf(phoneEdgeFadeBg, Color.Transparent))),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .align(Alignment.BottomCenter)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, phoneEdgeFadeBg))),
                        )
                    }
                } else {
                    LazyColumn(
                        state = phoneItemsListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(
                            start = if (showPosterGrid) 14.dp else 6.dp,
                            end = if (showPosterGrid) 14.dp else 6.dp,
                            top = 4.dp,
                            bottom = 104.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (showPosterGrid) 12.dp else 1.dp),
                    ) {
                        if (playlists.size > 1) {
                            item(key = "playlist_filter_row") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "pl_all") {
                                        FilterChip(
                                            selected = selectedPlaylistFilterId == null,
                                            onClick = { selectPlaylistFilter(null) },
                                            label = { Text("Tümü") },
                                        )
                                    }
                                    items(playlists, key = { "pl_${it.id}" }) { pl ->
                                        FilterChip(
                                            selected = selectedPlaylistFilterId == pl.id,
                                            onClick = { selectPlaylistFilter(pl.id) },
                                            label = { Text(pl.name, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "active_cat_bar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (sectionCategories.size > 1) {
                                    FilterChip(
                                        selected = true,
                                        onClick = {
                                            selectCategory(null)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = activeCatName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    )
                                } else {
                                    Text(
                                        text = activeCatName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                Text(
                                    text = "$filteredTotalCount içerik",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (displayed.isEmpty()) {
                            item(key = "no_matches") {
                                Text(
                                    text = "Bu kategoride içerik bulunamadı.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp),
                                )
                            }
                        } else {
                            // Always side-by-side 2 columns ("yan yana") for BOTH posters and Live TV!
                            val rows = displayed.chunked(2)
                            items(rows, key = { row -> GRID_KEY_PREFIX + row.first().id }) { rowItems ->
                                val rowKey = GRID_KEY_PREFIX + rowItems.first().id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalViewportEdgeEffect(
                                            listState = phoneItemsListState,
                                            itemKey = rowKey,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        val handleSelect = {
                                            lastSelectedItemId = item.id
                                            updateScrollState { state ->
                                                val anchor = CategoryScrollAnchor(
                                                    anchorItemId = item.id,
                                                    rawIndex = phoneItemsListState.firstVisibleItemIndex,
                                                    rawOffset = phoneItemsListState.firstVisibleItemScrollOffset,
                                                    cols = 2,
                                                    isSplitPane = false,
                                                )
                                                state.copy(
                                                    lastSelectedItemId = item.id,
                                                    categoryPositions = state.categoryPositions + (activeCatStorageKey to anchor),
                                                )
                                            }
                                            onSelectChannel(item)
                                        }
                                        val phoneFocusMod = Modifier.focusProperties { canFocus = !isOverlayOpen }
                                        if (showPosterGrid) {
                                            PosterMediaCard(
                                                channel = item,
                                                onClick = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                cardFocusModifier = phoneFocusMod,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            LiveChannelGridCard(
                                                channel = item,
                                                onPlay = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                cardFocusModifier = phoneFocusMod,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (filteredTotalCount > displayed.size) {
                            item(key = "load_more") {
                                OutlinedButton(
                                    onClick = { visibleLimit += BROWSE_PAGE_SIZE },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Text("Daha fazla göster (${filteredTotalCount - displayed.size} kaldı)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface BrowseRawEntry {
    data class Xtream(val playlistId: String, val parsed: ParsedChannel) : BrowseRawEntry
    data class Cloud(val channel: ChannelItem) : BrowseRawEntry
}

private class ScrollStateHolder<T>(var value: T)

private fun extractAnchorItemId(rawKey: String): String {
    return if (rawKey.startsWith(GRID_KEY_PREFIX)) rawKey.removePrefix(GRID_KEY_PREFIX) else ""
}

private fun computeGridRestorePosition(
    saved: CategoryScrollAnchor?,
    displayed: List<ChannelItem>,
    cols: Int,
    headerCount: Int,
    isSplitPane: Boolean,
): Pair<Int, Int>? {
    if (saved == null) return null
    if (saved.isSplitPane == isSplitPane && saved.cols == cols && (saved.rawIndex > 0 || saved.rawOffset > 0)) {
        return saved.rawIndex to saved.rawOffset
    }
    if (saved.anchorItemId.isNotBlank()) {
        val flatIdx = displayed.indexOfFirst { it.id == saved.anchorItemId }
        if (flatIdx >= 0) {
            return (flatIdx / cols.coerceAtLeast(1) + headerCount) to 0
        }
    }
    return if (saved.rawIndex > 0 || saved.rawOffset > 0) {
        saved.rawIndex to saved.rawOffset
    } else null
}
