package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChannelItem
import com.example.data.M3uParser
import com.example.data.ParsedChannel
import com.example.data.Playlist
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.XtreamCatalog
import com.example.data.XtreamCategory
import com.example.ui.components.CategoryRowCard
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.FormatUtils
import com.example.ui.components.LiveChannelGridCard
import com.example.ui.components.LocalUsingSideRail
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.TiviMateLiveClock
import com.example.ui.components.TopProfileAvatarButton
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.CategoryScrollAnchor
import com.example.ui.state.PlaylistCategoryJump
import com.example.ui.state.PlaylistScrollState
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg

private const val PAGE_SIZE = 120
private const val ALL_CATEGORIES_ID = "__ALL__"
private const val PL_GRID_KEY_PREFIX = "pgrid::"

private sealed interface PlaylistRawEntry {
    data class Xtream(val parsed: ParsedChannel, val playlistId: String, val userId: String) : PlaylistRawEntry
    data class Cloud(val channel: ChannelItem) : PlaylistRawEntry
}

@Composable
fun PlaylistsScreen(
    playlistsState: UiState<List<Playlist>>,
    channelsState: UiState<List<ChannelItem>>,
    xtreamCatalogs: Map<String, XtreamCatalog>,
    catalogLoadingIds: Set<String>,
    catalogErrors: Map<String, String>,
    pendingJump: PlaylistCategoryJump?,
    onConsumeJump: () -> Unit,
    isBusy: Boolean,
    onPlayChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onRefreshPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onOpenAddSheet: () -> Unit,
    onLoadDemoStreams: () -> Unit,
    userDisplayName: String = "",
    userPhotoUrl: String? = null,
    onOpenProfile: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    initialScrollState: PlaylistScrollState = PlaylistScrollState(),
    onUpdateScrollState: ((PlaylistScrollState) -> PlaylistScrollState) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedPlaylistId by rememberSaveable { mutableStateOf(initialScrollState.selectedPlaylistId) }
    var selectedSectionRaw by rememberSaveable { mutableStateOf(initialScrollState.selectedSectionRaw) }
    val selectedSection = StreamContentType.fromRaw(selectedSectionRaw)
    var selectedCategoryId by rememberSaveable { mutableStateOf(initialScrollState.selectedCategoryId) }
    var visibleLimit by rememberSaveable { mutableIntStateOf(initialScrollState.visibleLimit.coerceAtLeast(PAGE_SIZE)) }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    val allCloudChannels = (channelsState as? UiState.Success)?.data.orEmpty()
    val overlayByUrl = remember(allCloudChannels) {
        allCloudChannels.associateBy { it.streamUrl }
    }

    val scrollStateRef = remember { PlaylistScrollHolder(initialScrollState) }
    val updateScrollState: ((PlaylistScrollState) -> PlaylistScrollState) -> Unit =
        remember(onUpdateScrollState) {
            { transform ->
                scrollStateRef.value = transform(scrollStateRef.value)
                onUpdateScrollState(transform)
            }
        }

    LaunchedEffect(selectedPlaylistId, selectedSectionRaw, selectedCategoryId, visibleLimit) {
        updateScrollState { state ->
            state.copy(
                selectedPlaylistId = selectedPlaylistId,
                selectedSectionRaw = selectedSectionRaw,
                selectedCategoryId = selectedCategoryId,
                searchQuery = "",
                visibleLimit = visibleLimit,
            )
        }
    }

    // Consume category jump from HomeScreen
    LaunchedEffect(pendingJump, playlists) {
        val jump = pendingJump ?: return@LaunchedEffect
        if (playlists.any { it.id == jump.playlistId }) {
            selectedPlaylistId = jump.playlistId
            selectedSectionRaw = jump.contentType.raw
            selectedCategoryId = jump.categoryId
            visibleLimit = PAGE_SIZE
            onConsumeJump()
        }
    }

    // Compute selected playlist's catalog, categories & items lazily (never hash 20k items upfront)
    val activeCatalog = selectedPlaylist?.let { xtreamCatalogs[it.id] }
    val isLoadingSelected = selectedPlaylist != null && selectedPlaylist.id in catalogLoadingIds
    val errorSelected = selectedPlaylist?.let { catalogErrors[it.id] }

    val cloudSectionItems = remember(selectedPlaylist?.id, activeCatalog, allCloudChannels, selectedSection) {
        val activePl = selectedPlaylist ?: return@remember emptyList()
        if (activeCatalog != null) return@remember emptyList()
        allCloudChannels.filter { ch ->
            ch.playlistId == activePl.id &&
                ch.parsedType == selectedSection &&
                !(selectedSection == StreamContentType.VOD && M3uParser.isLikelySeriesEpisode(ch.streamUrl, ch.title))
        }
    }

    val liveCount = remember(selectedPlaylist?.id, activeCatalog, allCloudChannels) {
        val activePl = selectedPlaylist ?: return@remember 0
        activeCatalog?.liveCount ?: allCloudChannels.count { it.playlistId == activePl.id && it.parsedType == StreamContentType.LIVE }
    }
    val vodCount = remember(selectedPlaylist?.id, activeCatalog, allCloudChannels) {
        val activePl = selectedPlaylist ?: return@remember 0
        activeCatalog?.vodCount ?: allCloudChannels.count { ch ->
            ch.playlistId == activePl.id &&
                ch.parsedType == StreamContentType.VOD &&
                !M3uParser.isLikelySeriesEpisode(ch.streamUrl, ch.title)
        }
    }
    val seriesCount = remember(selectedPlaylist?.id, activeCatalog, allCloudChannels) {
        val activePl = selectedPlaylist ?: return@remember 0
        activeCatalog?.seriesCount ?: allCloudChannels.count { it.playlistId == activePl.id && it.parsedType == StreamContentType.SERIES }
    }

    val sectionTotalCount = remember(activeCatalog, cloudSectionItems, selectedSection) {
        activeCatalog?.itemsFor(selectedSection)?.size ?: cloudSectionItems.size
    }

    val sectionCategories = remember(selectedPlaylist?.id, activeCatalog, cloudSectionItems, selectedSection) {
        if (selectedPlaylist == null) return@remember emptyList()
        if (activeCatalog != null) {
            activeCatalog.categoriesFor(selectedSection)
        } else {
            val grouped = cloudSectionItems.groupBy { it.groupName.ifBlank { "Genel" } }
            grouped.entries.map { (groupName, list) ->
                XtreamCategory(
                    id = groupName,
                    name = groupName,
                    contentType = selectedSection,
                    count = list.size,
                )
            }
        }
    }

    val showingCategories = selectedCategoryId == null && sectionCategories.size > 1

    val filteredRawEntries = remember(
        selectedPlaylist?.id,
        activeCatalog,
        cloudSectionItems,
        selectedSection,
        selectedCategoryId,
        showingCategories,
    ) {
        val activePl = selectedPlaylist ?: return@remember emptyList()
        if (showingCategories) return@remember emptyList()
        if (activeCatalog != null) {
            val baseList = if (selectedCategoryId == null || selectedCategoryId == ALL_CATEGORIES_ID) {
                activeCatalog.itemsFor(selectedSection)
            } else {
                activeCatalog.itemsForCategory(selectedSection, selectedCategoryId!!)
            }
            baseList.map { PlaylistRawEntry.Xtream(it, activePl.id, activePl.userId) }
        } else {
            cloudSectionItems.mapNotNull { ch ->
                val matchesCat = selectedCategoryId == null || selectedCategoryId == ALL_CATEGORIES_ID || ch.groupName == selectedCategoryId
                if (matchesCat) PlaylistRawEntry.Cloud(ch) else null
            }
        }
    }

    val watchedUrls = remember(overlayByUrl) {
        overlayByUrl.values.asSequence()
            .filter { it.isWatched }
            .mapTo(HashSet()) { it.streamUrl }
    }

    val orderedRawEntries = remember(filteredRawEntries, selectedSection, watchedUrls) {
        if (selectedSection == StreamContentType.LIVE || watchedUrls.isEmpty() || filteredRawEntries.size <= 1) {
            filteredRawEntries
        } else {
            val unwatched = ArrayList<PlaylistRawEntry>(filteredRawEntries.size)
            val watched = ArrayList<PlaylistRawEntry>()
            filteredRawEntries.forEach { entry ->
                val isWatched = when (entry) {
                    is PlaylistRawEntry.Cloud -> entry.channel.isWatched || entry.channel.streamUrl in watchedUrls
                    is PlaylistRawEntry.Xtream -> entry.parsed.streamUrl in watchedUrls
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

    val displayedSectionItems = remember(orderedRawEntries, visibleLimit, overlayByUrl) {
        orderedRawEntries.take(visibleLimit).map { entry ->
            when (entry) {
                is PlaylistRawEntry.Cloud -> entry.channel
                is PlaylistRawEntry.Xtream -> {
                    val p = entry.parsed
                    val existing = overlayByUrl[p.streamUrl]
                    existing?.copy(
                        contentType = p.contentType.raw,
                        positionMs = if (p.contentType == StreamContentType.LIVE) 0L else existing.positionMs,
                        durationMs = if (p.contentType == StreamContentType.LIVE) 0L else existing.durationMs,
                        categoryId = p.categoryId,
                        externalId = existing.externalId.ifBlank { p.externalId },
                        tvArchive = existing.tvArchive || p.tvArchive,
                        tvArchiveDuration = maxOf(existing.tvArchiveDuration, p.tvArchiveDuration),
                        epgChannelId = existing.epgChannelId.ifBlank { p.epgChannelId },
                    ) ?: ChannelItem(
                        id = M3uParser.channelDocId(p.streamUrl),
                        userId = entry.userId,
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
                }
            }
        }
    }

    // Auto-pick a non-empty section when opening a playlist that only has VOD or only LIVE
    LaunchedEffect(selectedPlaylist?.id, liveCount, vodCount, seriesCount) {
        if (selectedPlaylist == null) return@LaunchedEffect
        val currentCount = when (selectedSection) {
            StreamContentType.LIVE -> liveCount
            StreamContentType.VOD -> vodCount
            StreamContentType.SERIES -> seriesCount
        }
        if (currentCount == 0 && (liveCount > 0 || vodCount > 0 || seriesCount > 0)) {
            selectedSectionRaw = when {
                liveCount > 0 -> StreamContentType.LIVE
                vodCount > 0 -> StreamContentType.VOD
                else -> StreamContentType.SERIES
            }.raw
            selectedCategoryId = null
        }
    }

    if (selectedPlaylist != null || onBack != null) {
        BackHandler {
            when {
                selectedPlaylist != null && selectedCategoryId != null -> selectedCategoryId = null
                selectedPlaylist != null -> selectedPlaylistId = null
                else -> onBack?.invoke()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val useTwoColumns = maxWidth >= 700.dp || isCompactLandscape
        val posterCols = if (maxWidth >= 960.dp) 4 else if (maxWidth >= 560.dp) 3 else 2
        val maxContentWidth = if (useTwoColumns) 1180.dp else 840.dp
        val horizontalPad = if (isCompactLandscape) 12.dp else if (useTwoColumns) 24.dp else 16.dp
        val listState = rememberLazyListState()
        val scrollKey = "${selectedPlaylistId.orEmpty()}::${selectedSection.raw}::${selectedCategoryId.orEmpty()}"
        val currentCols = if (selectedSection == StreamContentType.VOD || selectedSection == StreamContentType.SERIES) posterCols else if (useTwoColumns) 3 else 2
        val restoreSignature = "$scrollKey::$currentCols::$useTwoColumns"
        var restoredSignature by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(restoreSignature, displayedSectionItems.isNotEmpty(), sectionCategories.isNotEmpty(), playlists.isNotEmpty()) {
            if (restoredSignature == restoreSignature) return@LaunchedEffect
            val saved = scrollStateRef.value.scrollPositions[scrollKey]
            val showingGrid = selectedPlaylist != null && !showingCategories
            if (showingGrid && displayedSectionItems.isEmpty()) return@LaunchedEffect
            if (selectedPlaylist != null && !showingGrid && sectionCategories.isEmpty()) return@LaunchedEffect
            if (saved != null) {
                val target = if (saved.isSplitPane == useTwoColumns && saved.cols == currentCols && (saved.rawIndex > 0 || saved.rawOffset > 0)) {
                    saved.rawIndex to saved.rawOffset
                } else if (showingGrid && saved.anchorItemId.isNotBlank()) {
                    val flatIdx = displayedSectionItems.indexOfFirst { it.id == saved.anchorItemId }
                    if (flatIdx >= 0) (flatIdx / currentCols.coerceAtLeast(1) + 4) to 0 else saved.rawIndex to saved.rawOffset
                } else {
                    saved.rawIndex to saved.rawOffset
                }
                listState.scrollToItem(target.first.coerceAtLeast(0), target.second.coerceAtLeast(0))
            } else {
                listState.scrollToItem(0, 0)
            }
            restoredSignature = restoreSignature
        }

        LaunchedEffect(listState, restoreSignature) {
            snapshotFlow {
                Triple(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key?.toString().orEmpty(),
                )
            }
                .distinctUntilChanged()
                .collect { (idx, offset, firstKey) ->
                    if (restoredSignature != restoreSignature) return@collect
                    val anchorId = if (firstKey.startsWith(PL_GRID_KEY_PREFIX)) {
                        firstKey.removePrefix(PL_GRID_KEY_PREFIX)
                    } else ""
                    updateScrollState { state ->
                        val prev = state.scrollPositions[scrollKey]
                        val next = CategoryScrollAnchor(
                            anchorItemId = anchorId.ifBlank { if (idx == 0) "" else prev?.anchorItemId.orEmpty() },
                            rawIndex = idx,
                            rawOffset = offset,
                            cols = currentCols,
                            isSplitPane = useTwoColumns,
                        )
                        state.copy(scrollPositions = state.scrollPositions + (scrollKey to next))
                    }
                }
        }

        val usingSideRail = LocalUsingSideRail.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            // TiviMate flat Playlists top header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompactLandscape) 12.dp else 18.dp,
                        vertical = if (isCompactLandscape) 7.dp else 11.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (selectedPlaylist != null || onBack != null) {
                        IconButton(
                            onClick = {
                                when {
                                    selectedPlaylist != null && selectedCategoryId != null -> selectedCategoryId = null
                                    selectedPlaylist != null -> selectedPlaylistId = null
                                    else -> onBack?.invoke()
                                }
                            },
                            modifier = Modifier.testTag("playlist_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color(0xFFD6E2F0),
                            )
                        }
                    }
                    Text(
                        text = selectedPlaylist?.name ?: stringResource(R.string.playlists_title),
                        style = (if (isCompactLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (selectedPlaylist != null && (selectedPlaylist.isXtream || selectedPlaylist.sourceUrl.isNotBlank())) {
                        val refreshing = isBusy || selectedPlaylist.id in catalogLoadingIds
                        if (refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(18.dp),
                                strokeWidth = 2.dp,
                                color = TiviMateFocusAccent,
                            )
                        } else {
                            IconButton(
                                onClick = { onRefreshPlaylist(selectedPlaylist) },
                                modifier = Modifier.testTag("playlist_detail_refresh"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_playlist),
                                    tint = TiviMateFocusAccent,
                                )
                            }
                        }
                    } else if (isBusy || catalogLoadingIds.isNotEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                            color = TiviMateFocusAccent,
                        )
                    }
                    if (usingSideRail) {
                        TiviMateLiveClock()
                    } else {
                        TopProfileAvatarButton(
                            displayName = userDisplayName,
                            photoUrl = userPhotoUrl,
                            onClick = onOpenProfile,
                        )
                    }
                }
            }
            HorizontalDivider(color = TiviMateDivider, thickness = 1.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = if (isCompactLandscape) 10.dp else 14.dp,
                    bottom = if (isCompactLandscape) 24.dp else 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp),
            ) {

            if (selectedPlaylist != null) {
                val activePl = selectedPlaylist
                val isLoadingThis = isLoadingSelected
                val errorThis = errorSelected

                // Loading banner while downloading full Xtream catalog
                if (isLoadingThis) {
                    item(key = "catalog_loading") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = "Yayıncıdan tüm kategoriler ve içerikler alınıyor…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // Error card with Retry button
                if (!errorThis.isNullOrBlank()) {
                    item(key = "catalog_error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = errorThis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onRefreshPlaylist(activePl) },
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text("Tekrar")
                                }
                            }
                        }
                    }
                }

                // Section selector tabs: Canlı TV / Filmler / Diziler (TiviMate flat bar)
                item(key = "section_tabs") {
                    val sections = listOf(
                        Triple(StreamContentType.LIVE, "Canlı", liveCount),
                        Triple(StreamContentType.VOD, "Film", vodCount),
                        Triple(StreamContentType.SERIES, "Dizi", seriesCount),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(TiviMatePanelBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        sections.forEach { (type, label, count) ->
                            val selected = selectedSection == type
                            var tabFocused by remember { mutableStateOf(false) }
                            val tabBg = when {
                                tabFocused -> TiviMateHighlightBar
                                selected -> TiviMateFocusFill
                                else -> Color.Transparent
                            }
                            val tabFg = when {
                                tabFocused -> TiviMateHighlightContent
                                selected -> Color.White
                                else -> Color(0xFF9CB0C5)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .onFocusChanged { state ->
                                        val next = state.isFocused || state.hasFocus
                                        if (tabFocused != next) tabFocused = next
                                    }
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(tabBg)
                                    .clickable {
                                        selectedSectionRaw = type.raw
                                        selectedCategoryId = null
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (count > 0) "$label ($count)" else label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (tabFocused || selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = tabFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected && !tabFocused) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .background(TiviMateFocusAccent),
                                    )
                                }
                            }
                        }
                    }
                }

                if (showingCategories) {
                    // Strictly vertical single-column provider categories ("alt alta")
                    item(key = "all_category_card") {
                        CategoryRowCard(
                            name = "Tümü (${selectedSection.labelTr})",
                            count = sectionTotalCount,
                            highlighted = true,
                            onClick = { selectedCategoryId = ALL_CATEGORIES_ID },
                            compact = isCompactLandscape,
                        )
                    }
                    items(sectionCategories, key = { "cat_${it.contentType}_${it.id}" }) { cat ->
                        CategoryRowCard(
                            name = cat.name,
                            count = cat.count,
                            highlighted = false,
                            onClick = { selectedCategoryId = cat.id },
                            compact = isCompactLandscape,
                        )
                    }
                } else {
                    // Active Category Header chip (to jump back to all provider categories)
                    val activeCatName = when (selectedCategoryId) {
                        null, ALL_CATEGORIES_ID -> "Tümü"
                        else -> sectionCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: selectedCategoryId!!
                    }

                    val totalFilteredCount = filteredRawEntries.size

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
                                        selectedCategoryId = null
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
                                text = "$totalFilteredCount içerik",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    val displayed = displayedSectionItems
                    val showPosterGrid = selectedSection == StreamContentType.VOD || selectedSection == StreamContentType.SERIES

                    if (displayed.isEmpty()) {
                        item(key = "no_matches") {
                            Text(
                                text = if (isLoadingThis) "Yükleniyor…" else "Bu kategoride içerik bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        val cols = if (showPosterGrid) posterCols else 1
                        val rows = displayed.chunked(cols)
                        items(rows, key = { row -> PL_GRID_KEY_PREFIX + row.first().id }) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { item ->
                                    if (showPosterGrid) {
                                        PosterMediaCard(
                                            channel = item,
                                            onClick = { onPlayChannel(item) },
                                            onToggleFavorite = { onToggleFavorite(item) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        LiveChannelGridCard(
                                            channel = item,
                                            onPlay = { onPlayChannel(item) },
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

                    if (totalFilteredCount > displayed.size) {
                        item(key = "load_more") {
                            OutlinedButton(
                                onClick = { visibleLimit += PAGE_SIZE },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(top = 4.dp),
                            ) {
                                Text("Daha fazla göster (${totalFilteredCount - displayed.size} kaldı)")
                            }
                        }
                    }
                }
            } else {
                when (playlistsState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = playlistsState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (playlistsState.data.isEmpty()) {
                            item(key = "empty") {
                                EmptyArtworkState(
                                    title = stringResource(R.string.playlists_empty_title),
                                    description = stringResource(R.string.playlists_empty_desc),
                                    primaryButtonLabel = stringResource(R.string.add_playlist),
                                    onPrimaryClick = onOpenAddSheet,
                                    secondaryButtonLabel = stringResource(R.string.load_demo_streams),
                                    onSecondaryClick = { if (!isBusy) onLoadDemoStreams() },
                                )
                            }
                        } else {
                            items(playlistsState.data, key = { it.id }) { playlist ->
                                val catalog = xtreamCatalogs[playlist.id]
                                val liveCloudCount = allCloudChannels.count { it.playlistId == playlist.id }
                                val displayCount = catalog?.items?.size
                                    ?: if (playlist.channelCount > 0L) playlist.channelCount.toInt() else liveCloudCount
                                val catCount = catalog?.totalCategoryCount ?: 0

                                PlaylistCard(
                                    playlist = playlist,
                                    channelCount = displayCount,
                                    categoryCount = catCount,
                                    isSyncing = playlist.id in catalogLoadingIds,
                                    onClick = {
                                        selectedPlaylistId = playlist.id
                                        selectedSectionRaw = StreamContentType.LIVE.raw
                                        selectedCategoryId = null
                                    },
                                    onRefresh = { onRefreshPlaylist(playlist) },
                                    onDelete = { onDeletePlaylist(playlist) },
                                )
                            }
                            item(key = "add_another_row") {
                                var addFocused by remember { mutableStateOf(false) }
                                val addBg = if (addFocused) TiviMateHighlightBar else TiviMatePanelBg
                                val addFg = if (addFocused) TiviMateHighlightContent else TiviMateFocusAccent
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .height(50.dp)
                                        .onFocusChanged { state ->
                                            val next = state.isFocused || state.hasFocus
                                            if (addFocused != next) addFocused = next
                                        }
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(addBg)
                                        .clickable(onClick = onOpenAddSheet)
                                        .padding(horizontal = 16.dp)
                                        .testTag("add_playlist_inline_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = addFg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.add_playlist),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (addFocused) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = addFg,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PlaylistCard(
    playlist: Playlist,
    channelCount: Int,
    categoryCount: Int,
    isSyncing: Boolean,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
) {
    val canRefresh = playlist.isXtream || playlist.sourceUrl.isNotBlank()
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else TiviMatePanelBg
    val primaryInk = if (isFocused) TiviMateHighlightContent else Color(0xFFEBF2F9)
    val secondaryInk = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else Color(0xFF7D92A8)
    val accentInk = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag("playlist_card_${playlist.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFocused) Color(0xFF172230) else TiviMateRowBg),
                contentAlignment = Alignment.Center,
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TiviMateFocusAccent,
                    )
                } else {
                    Icon(
                        imageVector = if (playlist.isXtream) Icons.Rounded.Dns else Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = TiviMateFocusAccent,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (playlist.isXtream) {
                        Text(
                            text = "XTREAM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (isFocused) TiviMateHighlightContent.copy(alpha = 0.14f)
                                    else TiviMateFocusAccent.copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                val metaText = buildList {
                    add("$channelCount içerik")
                    if (categoryCount > 0) add("$categoryCount kategori")
                    add(if (isSyncing) "Eşitleniyor…" else FormatUtils.formatRelativeTimeTr(playlist.updatedAt))
                }.joinToString(" • ")
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = accentInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitleUrl = if (playlist.isXtream) playlist.xtreamServer else playlist.sourceUrl
                if (subtitleUrl.isNotBlank()) {
                    Text(
                        text = subtitleUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (canRefresh) {
                IconButton(onClick = onRefresh, enabled = !isSyncing) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.refresh_playlist),
                        tint = accentInk,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_playlist),
                    tint = secondaryInk,
                )
            }
        }
        if (!isFocused) {
            HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.65f), thickness = 0.75.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaylistBottomSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onImportXtream: (
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        includeLive: Boolean,
        includeVod: Boolean,
        includeSeries: Boolean,
    ) -> Unit,
    onImportUrl: (name: String, url: String) -> Unit,
    onImportText: (name: String, rawText: String) -> Unit,
    onAddSingleStream: (title: String, group: String, url: String, type: StreamContentType) -> Unit,
    onLoadDemo: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    // Shared / M3U / single fields
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var rawText by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Genel") }
    var streamType by remember { mutableStateOf(StreamContentType.LIVE) }

    // Xtream fields
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUsername by remember { mutableStateOf("") }
    var xtreamPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var includeLive by remember { mutableStateOf(true) }
    var includeVod by remember { mutableStateOf(true) }
    var includeSeries by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.add_playlist),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("add_playlist_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val tabs = listOf(
                stringResource(R.string.add_mode_xtream),
                stringResource(R.string.add_mode_url),
                stringResource(R.string.add_mode_paste),
                stringResource(R.string.add_mode_single),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.playlist_name_label)) },
                        placeholder = { Text("Örn: Ev IPTV") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_xtream_name"),
                    )
                    OutlinedTextField(
                        value = xtreamServer,
                        onValueChange = { xtreamServer = it },
                        label = { Text(stringResource(R.string.xtream_server_label)) },
                        placeholder = { Text("http://sunucu.com:8080") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_xtream_server"),
                    )
                    OutlinedTextField(
                        value = xtreamUsername,
                        onValueChange = { xtreamUsername = it },
                        label = { Text(stringResource(R.string.xtream_username_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_xtream_username"),
                    )
                    OutlinedTextField(
                        value = xtreamPassword,
                        onValueChange = { xtreamPassword = it },
                        label = { Text(stringResource(R.string.xtream_password_label)) },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) "Şifreyi gizle" else "Şifreyi göster",
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_xtream_password"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = includeLive,
                            onClick = { includeLive = !includeLive },
                            label = { Text(stringResource(R.string.xtream_include_live), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                        FilterChip(
                            selected = includeVod,
                            onClick = { includeVod = !includeVod },
                            label = { Text(stringResource(R.string.xtream_include_vod), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                        FilterChip(
                            selected = includeSeries,
                            onClick = { includeSeries = !includeSeries },
                            label = { Text(stringResource(R.string.xtream_include_series), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                    Text(
                        text = "Tüm canlı kanallar, filmler, diziler ve yayıncının kategorileri eksiksiz olarak çekilir; favoriler ve izleme geçmişi bulutta eşitlenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                1 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.playlist_name_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_playlist_name"),
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.playlist_url_label)) },
                        placeholder = { Text("https://ornek.com/liste.m3u8") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_playlist_url"),
                    )
                }

                2 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.playlist_name_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text(stringResource(R.string.playlist_content_label)) },
                        placeholder = { Text("#EXTM3U\n#EXTINF:-1,Kanal Adı\nhttps://...") },
                        minLines = 5,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                3 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.channel_title_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = { Text(stringResource(R.string.channel_group_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.stream_url_label)) },
                        placeholder = { Text("https://.../yayin.m3u8") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(StreamContentType.LIVE, StreamContentType.VOD).forEach { type ->
                            FilterChip(
                                selected = streamType == type,
                                onClick = { streamType = type },
                                label = { Text(type.labelTr) },
                            )
                        }
                    }
                }
            }

            val canSubmit = !isBusy && (selectedTab != 0 || (includeLive || includeVod || includeSeries))

            Button(
                onClick = {
                    when (selectedTab) {
                        0 -> onImportXtream(
                            name,
                            xtreamServer,
                            xtreamUsername,
                            xtreamPassword,
                            includeLive,
                            includeVod,
                            includeSeries,
                        )
                        1 -> onImportUrl(name, url)
                        2 -> onImportText(name, rawText)
                        3 -> onAddSingleStream(name, group, url, streamType)
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sheet_save_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (selectedTab == 0) {
                            stringResource(R.string.xtream_connect_sync)
                        } else {
                            stringResource(R.string.save_and_sync)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            OutlinedButton(
                onClick = onLoadDemo,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_demo_button"),
            ) {
                Text(
                    text = stringResource(R.string.load_demo_streams),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private class PlaylistScrollHolder<T>(var value: T)
