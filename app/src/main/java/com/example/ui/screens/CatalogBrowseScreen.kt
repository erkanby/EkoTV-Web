package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChannelItem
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
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.TopPlaylistsButton
import com.example.ui.components.TopProfileAvatarButton
import com.example.ui.state.BrowseScrollState
import com.example.ui.state.CategoryScrollAnchor

private const val BROWSE_PAGE_SIZE = 120
private const val BROWSE_ALL_ID = "__ALL__"
private const val GRID_KEY_PREFIX = "grow::"
private const val DEFAULT_CAT_KEY = "__CAT_LIST__"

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
    modifier: Modifier = Modifier,
) {
    var selectedPlaylistFilterId by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.selectedPlaylistFilterId)
    }
    var selectedCategoryKey by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.selectedCategoryKey)
    }
    var searchQuery by rememberSaveable(contentType) {
        mutableStateOf(initialScrollState.searchQuery)
    }
    var visibleLimit by rememberSaveable(contentType) {
        mutableIntStateOf(initialScrollState.visibleLimit.coerceAtLeast(BROWSE_PAGE_SIZE))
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
    LaunchedEffect(selectedPlaylistFilterId, selectedCategoryKey, searchQuery, visibleLimit) {
        updateScrollState { state ->
            state.copy(
                selectedPlaylistFilterId = selectedPlaylistFilterId,
                selectedCategoryKey = selectedCategoryKey,
                searchQuery = searchQuery,
                visibleLimit = visibleLimit,
            )
        }
    }

    val selectPlaylistFilter: (String?) -> Unit = { filterId ->
        if (selectedPlaylistFilterId != filterId) {
            selectedPlaylistFilterId = filterId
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

    val updateSearch: (String) -> Unit = { next ->
        if (searchQuery != next) {
            searchQuery = next
            visibleLimit = BROWSE_PAGE_SIZE
        }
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

    // O(1) category lookup + lightweight filtering WITHOUT hashing/converting 20,000+ items on main thread!
    val filteredRawEntries = remember(
        xtreamCatalogs,
        cloudOnlyItems,
        contentType,
        selectedPlaylistFilterId,
        selectedCategoryKey,
        searchQuery,
    ) {
        val q = searchQuery.trim()
        val raw = ArrayList<BrowseRawEntry>(256)
        when {
            selectedCategoryKey != null &&
                selectedCategoryKey != BROWSE_ALL_ID &&
                selectedCategoryKey!!.startsWith("group::") -> {
                val targetGroup = selectedCategoryKey!!.removePrefix("group::")
                cloudOnlyItems.forEach { ch ->
                    if (ch.groupName.ifBlank { "Genel" } == targetGroup &&
                        (q.isEmpty() || ch.title.contains(q, ignoreCase = true) || ch.groupName.contains(q, ignoreCase = true))
                    ) {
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
                    val catItems = catalog.itemsForCategory(contentType, targetCat)
                    if (q.isEmpty()) {
                        catItems.forEach { raw.add(BrowseRawEntry.Xtream(targetPl, it)) }
                    } else {
                        catItems.forEach { p ->
                            if (p.title.contains(q, ignoreCase = true) || p.groupName.contains(q, ignoreCase = true)) {
                                raw.add(BrowseRawEntry.Xtream(targetPl, p))
                            }
                        }
                    }
                }
            }

            else -> {
                xtreamCatalogs.forEach { (plId, catalog) ->
                    if (selectedPlaylistFilterId != null && selectedPlaylistFilterId != plId) return@forEach
                    val itemsForType = catalog.itemsFor(contentType)
                    if (q.isEmpty()) {
                        itemsForType.forEach { raw.add(BrowseRawEntry.Xtream(plId, it)) }
                    } else {
                        itemsForType.forEach { p ->
                            if (p.title.contains(q, ignoreCase = true) || p.groupName.contains(q, ignoreCase = true)) {
                                raw.add(BrowseRawEntry.Xtream(plId, p))
                            }
                        }
                    }
                }
                cloudOnlyItems.forEach { ch ->
                    if (q.isEmpty() || ch.title.contains(q, ignoreCase = true) || ch.groupName.contains(q, ignoreCase = true)) {
                        raw.add(BrowseRawEntry.Cloud(ch))
                    }
                }
            }
        }
        raw
    }

    val filteredTotalCount = filteredRawEntries.size

    // Materialize ONLY the visible slice (<= visibleLimit) into ChannelItem with cloud favorite/progress overlays
    val displayedItems = remember(filteredRawEntries, visibleLimit, overlayByUrl, playlistUserIds) {
        val slice = filteredRawEntries.take(visibleLimit)
        val out = ArrayList<ChannelItem>(slice.size)
        val seenUrls = HashSet<String>(slice.size * 2)
        slice.forEach { entry ->
            when (entry) {
                is BrowseRawEntry.Cloud -> {
                    if (seenUrls.add(entry.channel.streamUrl)) {
                        out.add(entry.channel)
                    }
                }
                is BrowseRawEntry.Xtream -> {
                    val p = entry.parsed
                    if (seenUrls.add(p.streamUrl)) {
                        val overlay = overlayByUrl[p.streamUrl]
                        out.add(
                            overlay?.copy(
                                categoryId = p.categoryId,
                                groupName = p.groupName,
                                playlistId = entry.playlistId,
                                externalId = overlay.externalId.ifBlank { p.externalId },
                                tvArchive = overlay.tvArchive || p.tvArchive,
                                tvArchiveDuration = maxOf(overlay.tvArchiveDuration, p.tvArchiveDuration),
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

    if (selectedCategoryKey != null || searchQuery.isNotBlank()) {
        BackHandler {
            if (searchQuery.isNotBlank()) updateSearch("") else selectCategory(null)
        }
    }

    val hasAnyPlaylists = playlists.isNotEmpty()
    val showEmptyState = !isSyncingAny && totalSectionCount == 0 && playlistsState is UiState.Success && !hasAnyPlaylists
    val showPosterGrid = contentType == StreamContentType.VOD || contentType == StreamContentType.SERIES

    val activeCatName = when (selectedCategoryKey) {
        null, BROWSE_ALL_ID -> "Tümü"
        else -> sectionCategories.firstOrNull { it.first == selectedCategoryKey }?.second?.name ?: screenTitle
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val isSplitPane = maxWidth >= 660.dp || isCompactLandscape
        val posterCols = if (maxWidth >= 1040.dp) 4 else if (isSplitPane) 3 else 2
        val liveCols = if (maxWidth >= 1040.dp) 3 else if (isCompactLandscape && maxWidth >= 780.dp) 3 else 2
        val horizontalPad = if (isCompactLandscape) 10.dp else if (isSplitPane) 20.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad),
        ) {
            // Top Header: Compact single-row bar on phone landscape, generous header on portrait/tablet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (isCompactLandscape) 6.dp else 14.dp,
                        bottom = if (isCompactLandscape) 6.dp else 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 0.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (isCompactLandscape) Modifier else Modifier.weight(1f),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_akistv_fg_1798105541847),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (isCompactLandscape) 28.dp else 36.dp)
                            .clip(RoundedCornerShape(if (isCompactLandscape) 8.dp else 10.dp)),
                    )
                    Spacer(Modifier.width(if (isCompactLandscape) 8.dp else 10.dp))
                    Column {
                        Text(
                            text = screenTitle,
                            style = if (isCompactLandscape) {
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.headlineMedium
                            },
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (totalSectionCount > 0 && !isCompactLandscape) {
                            Text(
                                text = "$totalSectionCount içerik • ${sectionCategories.size} kategori",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (isCompactLandscape && !showEmptyState && totalSectionCount > 0) {
                    CompactLandscapeSearchBar(
                        value = searchQuery,
                        onValueChange = updateSearch,
                        placeholder = when (contentType) {
                            StreamContentType.LIVE -> "Kanal veya kategori ara…"
                            StreamContentType.SERIES -> "Dizi veya kategori ara…"
                            StreamContentType.VOD -> "Film veya kategori ara…"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browse_search_input"),
                    )
                } else if (isCompactLandscape) {
                    Spacer(Modifier.weight(1f))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val firstXtream = xtreamPlaylists.firstOrNull()
                    if (firstXtream != null) {
                        if (firstXtream.id in catalogLoadingIds) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            IconButton(
                                onClick = { onRefreshXtream(firstXtream) },
                                modifier = Modifier.testTag("browse_refresh_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_playlist),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                    TopPlaylistsButton(onClick = onOpenPlaylists)
                    Spacer(Modifier.width(4.dp))
                    TopProfileAvatarButton(
                        displayName = userDisplayName,
                        photoUrl = userPhotoUrl,
                        onClick = onOpenProfile,
                    )
                }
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

                val cols = if (showPosterGrid) posterCols else liveCols
                val displayed = displayedItems
                val activeCatStorageKey = selectedCategoryKey ?: BROWSE_ALL_ID
                val splitCategoryListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = scrollStateRef.value.categoryScrollIndex,
                    initialFirstVisibleItemScrollOffset = scrollStateRef.value.categoryScrollOffset,
                )
                val splitGridListState = rememberLazyListState()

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
                        splitCategoryListState.firstVisibleItemIndex to splitCategoryListState.firstVisibleItemScrollOffset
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

                // Restore split-pane item grid position (survives category switches & portrait <-> landscape rotation)
                var splitGridRestoredFor by remember { mutableStateOf<String?>(null) }
                val splitRestoreKey = "split::$activeCatStorageKey::$searchQuery::$cols"
                LaunchedEffect(splitRestoreKey, displayed.isNotEmpty()) {
                    if (displayed.isEmpty() || splitGridRestoredFor == splitRestoreKey) return@LaunchedEffect
                    val saved = scrollStateRef.value.categoryPositions[activeCatStorageKey]
                    val targetPair = computeGridRestorePosition(
                        saved = saved,
                        displayed = displayed,
                        cols = cols,
                        headerCount = 1, // split_search_and_header
                        isSplitPane = true,
                    )
                    if (targetPair != null) {
                        val maxIdx = (displayed.chunked(cols).size + 1).coerceAtLeast(1)
                        splitGridListState.scrollToItem(targetPair.first.coerceIn(0, maxIdx), targetPair.second)
                    } else {
                        splitGridListState.scrollToItem(0, 0)
                    }
                    splitGridRestoredFor = splitRestoreKey
                }

                LaunchedEffect(splitGridListState, splitRestoreKey, cols) {
                    snapshotFlow {
                        Triple(
                            splitGridListState.firstVisibleItemIndex,
                            splitGridListState.firstVisibleItemScrollOffset,
                            splitGridListState.layoutInfo.visibleItemsInfo.firstOrNull()?.key?.toString().orEmpty(),
                        )
                    }
                        .distinctUntilChanged()
                        .collect { (idx, offset, firstKey) ->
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

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 16.dp),
                ) {
                    // LEFT PANE: Strictly vertical single-column category list (narrower in phone landscape)
                    LazyColumn(
                        state = splitCategoryListState,
                        modifier = Modifier
                            .width(if (isCompactLandscape) 172.dp else 256.dp)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            top = 2.dp,
                            bottom = if (isCompactLandscape) 20.dp else 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp),
                    ) {
                        item(key = "split_cat_all") {
                            CategoryRowCard(
                                name = "Tümü",
                                count = totalSectionCount,
                                highlighted = selectedCategoryKey == null || selectedCategoryKey == BROWSE_ALL_ID,
                                onClick = { selectCategory(BROWSE_ALL_ID) },
                                compact = isCompactLandscape,
                            )
                        }
                        items(sectionCategories, key = { (key, _) -> "scat_$key" }) { (key, cat) ->
                            CategoryRowCard(
                                name = cat.name,
                                count = cat.count,
                                highlighted = selectedCategoryKey == key,
                                onClick = { selectCategory(key) },
                                compact = isCompactLandscape,
                            )
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxHeight(),
                    )

                    // RIGHT PANE: Search (non-compact) + Category Header + Side-by-side grid items
                    LazyColumn(
                        state = splitGridListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            top = 2.dp,
                            bottom = if (isCompactLandscape) 20.dp else 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 12.dp),
                    ) {
                        item(key = "split_search_and_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 4.dp else 10.dp)) {
                                if (!isCompactLandscape) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = updateSearch,
                                        placeholder = {
                                            Text(
                                                text = when (contentType) {
                                                    StreamContentType.LIVE -> "Canlı kanal veya kategori ara…"
                                                    StreamContentType.SERIES -> "Dizi veya kategori ara…"
                                                    StreamContentType.VOD -> "Film veya kategori ara…"
                                                }
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        trailingIcon = if (searchQuery.isNotBlank()) {
                                            {
                                                IconButton(onClick = { updateSearch("") }) {
                                                    Icon(Icons.Rounded.Clear, contentDescription = "Aramayı temizle")
                                                }
                                            }
                                        } else null,
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("browse_search_input"),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "Arama: $searchQuery" else activeCatName,
                                        style = if (isCompactLandscape) {
                                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        } else {
                                            MaterialTheme.typography.titleMedium
                                        },
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$filteredTotalCount içerik",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (displayed.isEmpty()) {
                            item(key = "split_no_matches") {
                                Text(
                                    text = "Aramayla eşleşen içerik bulunamadı.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp),
                                )
                            }
                        } else {
                            val rows = displayed.chunked(cols)
                            items(rows, key = { row -> GRID_KEY_PREFIX + row.first().id }) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 12.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        val handleSelect = {
                                            updateScrollState { state ->
                                                val prev = state.categoryPositions[activeCatStorageKey]
                                                val anchor = prev?.takeIf { it.anchorItemId.isNotBlank() }
                                                    ?: CategoryScrollAnchor(
                                                        anchorItemId = item.id,
                                                        rawIndex = splitGridListState.firstVisibleItemIndex,
                                                        rawOffset = splitGridListState.firstVisibleItemScrollOffset,
                                                        cols = cols,
                                                        isSplitPane = true,
                                                    )
                                                state.copy(
                                                    categoryPositions = state.categoryPositions + (activeCatStorageKey to anchor)
                                                )
                                            }
                                            onSelectChannel(item)
                                        }
                                        if (showPosterGrid) {
                                            PosterMediaCard(
                                                channel = item,
                                                onClick = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            LiveChannelGridCard(
                                                channel = item,
                                                onPlay = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                compact = isCompactLandscape,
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
            } else {
                // Phone layout (< 700dp):
                // Root view: Categories strictly 1-column vertical ("alt alta")
                // Inside category or search: Items side-by-side 2-column grid ("yan yana")
                val showingCategories = selectedCategoryKey == null && searchQuery.isBlank() && sectionCategories.size > 1
                val activeCatStorageKey = selectedCategoryKey ?: BROWSE_ALL_ID
                val displayed = displayedItems
                val phoneHeaderCount = (if (playlists.size > 1) 1 else 0) + 1 + 1 // playlistRow? + search_bar + active_cat_bar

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
                val phoneItemsRestoreKey = "phone::$activeCatStorageKey::$searchQuery::2"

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

                if (showingCategories) {
                    LazyColumn(
                        state = phoneCategoryListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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

                        item(key = "search_bar") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = updateSearch,
                                placeholder = {
                                    Text(
                                        text = when (contentType) {
                                            StreamContentType.LIVE -> "Canlı kanal veya kategori ara…"
                                            StreamContentType.SERIES -> "Dizi veya kategori ara…"
                                            StreamContentType.VOD -> "Film veya kategori ara…"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("browse_search_input"),
                            )
                        }

                        // Strictly vertical 1-column categories ("alt alta")
                        item(key = "cat_all") {
                            CategoryRowCard(
                                name = "Tümü ($screenTitle)",
                                count = totalSectionCount,
                                highlighted = true,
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
                            CategoryRowCard(
                                name = cat.name,
                                count = cat.count,
                                highlighted = false,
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
                } else {
                    LazyColumn(
                        state = phoneItemsListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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

                        item(key = "search_bar") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = updateSearch,
                                placeholder = {
                                    Text(
                                        text = when (contentType) {
                                            StreamContentType.LIVE -> "Canlı kanal veya kategori ara…"
                                            StreamContentType.SERIES -> "Dizi veya kategori ara…"
                                            StreamContentType.VOD -> "Film veya kategori ara…"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = if (searchQuery.isNotBlank()) {
                                    {
                                        IconButton(onClick = { updateSearch("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("browse_search_input"),
                            )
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
                                            updateSearch("")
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
                                    text = "Aramayla eşleşen içerik bulunamadı.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp),
                                )
                            }
                        } else {
                            // Always side-by-side 2 columns ("yan yana") for BOTH posters and Live TV!
                            val rows = displayed.chunked(2)
                            items(rows, key = { row -> GRID_KEY_PREFIX + row.first().id }) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        val handleSelect = {
                                            updateScrollState { state ->
                                                val prev = state.categoryPositions[activeCatStorageKey]
                                                val anchor = prev?.takeIf { it.anchorItemId.isNotBlank() }
                                                    ?: CategoryScrollAnchor(
                                                        anchorItemId = item.id,
                                                        rawIndex = phoneItemsListState.firstVisibleItemIndex,
                                                        rawOffset = phoneItemsListState.firstVisibleItemScrollOffset,
                                                        cols = 2,
                                                        isSplitPane = false,
                                                    )
                                                state.copy(
                                                    categoryPositions = state.categoryPositions + (activeCatStorageKey to anchor)
                                                )
                                            }
                                            onSelectChannel(item)
                                        }
                                        if (showPosterGrid) {
                                            PosterMediaCard(
                                                channel = item,
                                                onClick = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            LiveChannelGridCard(
                                                channel = item,
                                                onPlay = handleSelect,
                                                onToggleFavorite = { onToggleFavorite(item) },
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

@Composable
private fun CompactLandscapeSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotBlank()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Aramayı temizle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
