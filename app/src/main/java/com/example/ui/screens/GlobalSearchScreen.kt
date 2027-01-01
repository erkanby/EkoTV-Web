package com.example.ui.screens

import android.content.Context
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChannelItem
import com.example.data.M3uParser
import com.example.data.Playlist
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.XtreamCatalog
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.LiveChannelGridCard
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.TiviMateTopHeaderBar
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val MAX_RESULTS_PER_SECTION = 48

private data class GlobalSearchResults(
    val query: String = "",
    val liveItems: List<ChannelItem> = emptyList(),
    val seriesItems: List<ChannelItem> = emptyList(),
    val movieItems: List<ChannelItem> = emptyList(),
    val totalLiveMatches: Int = 0,
    val totalSeriesMatches: Int = 0,
    val totalMovieMatches: Int = 0,
) {
    val totalMatches: Int
        get() = totalLiveMatches + totalSeriesMatches + totalMovieMatches
}

@Composable
fun GlobalSearchScreen(
    playlistsState: UiState<List<Playlist>>,
    channelsState: UiState<List<ChannelItem>>,
    xtreamCatalogs: Map<String, XtreamCatalog>,
    userDisplayName: String,
    userPhotoUrl: String?,
    onSelectChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenProfile: () -> Unit,
    isOverlayOpen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTypeRaw by rememberSaveable { mutableStateOf<String?>(null) }
    var isEditingQuery by remember { mutableStateOf(false) }
    val searchInputFocusRequester = remember { FocusRequester() }
    val searchTriggerFocusRequester = remember { FocusRequester() }
    val selectedFilter = selectedTypeRaw?.let { StreamContentType.fromRaw(it) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val view = LocalView.current

    val hideImeOnly: () -> Unit = {
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    val dismissKeyboard: () -> Unit = {
        isEditingQuery = false
        focusManager.clearFocus(force = true)
        hideImeOnly()
    }

    LaunchedEffect(isOverlayOpen) {
        if (isOverlayOpen) {
            isEditingQuery = false
            hideImeOnly()
        }
    }

    LaunchedEffect(isEditingQuery) {
        if (isEditingQuery && !isOverlayOpen) {
            delay(40L)
            runCatching { searchInputFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    val safeSelectChannel: (ChannelItem) -> Unit = { selected ->
        dismissKeyboard()
        onSelectChannel(selected)
    }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val cloudChannels = (channelsState as? UiState.Success)?.data.orEmpty()
    val overlayByUrl = remember(cloudChannels) { cloudChannels.associateBy { it.streamUrl } }
    val playlistUserIds = remember(playlists) { playlists.associate { it.id to it.userId } }

    val catalogSummary = remember(xtreamCatalogs, cloudChannels) {
        var live = 0
        var series = 0
        var vod = 0
        xtreamCatalogs.values.forEach { cat ->
            live += cat.liveCount
            series += cat.seriesCount
            vod += cat.vodCount
        }
        cloudChannels.forEach { ch ->
            if (ch.playlistId in xtreamCatalogs) return@forEach
            when (ch.parsedType) {
                StreamContentType.LIVE -> live++
                StreamContentType.SERIES -> series++
                StreamContentType.VOD -> {
                    if (!M3uParser.isLikelySeriesEpisode(ch.streamUrl, ch.title)) vod++
                }
            }
        }
        Triple(live, series, vod)
    }

    var results by remember { mutableStateOf(GlobalSearchResults()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(query, xtreamCatalogs, cloudChannels, playlistUserIds) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            results = GlobalSearchResults()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(180L)
        val computed = withContext(Dispatchers.Default) {
            searchAcrossCatalogs(
                query = trimmed,
                xtreamCatalogs = xtreamCatalogs,
                cloudChannels = cloudChannels,
                overlayByUrl = overlayByUrl,
                playlistUserIds = playlistUserIds,
            )
        }
        results = computed
        isSearching = false
    }

    if (isEditingQuery && !isOverlayOpen) {
        BackHandler {
            isEditingQuery = false
            hideImeOnly()
        }
    } else if (query.isNotEmpty() && !isOverlayOpen) {
        BackHandler {
            dismissKeyboard()
            query = ""
        }
    }

    val liveVisible = remember(results.liveItems, overlayByUrl) {
        results.liveItems.map { item -> overlayByUrl[item.streamUrl]?.let { item.copy(favorite = it.favorite) } ?: item }
    }
    val seriesVisible = remember(results.seriesItems, overlayByUrl) {
        val merged = results.seriesItems.map { item ->
            overlayByUrl[item.streamUrl]?.let {
                item.copy(
                    favorite = it.favorite,
                    positionMs = it.positionMs,
                    durationMs = it.durationMs,
                )
            } ?: item
        }
        val (unwatched, watched) = merged.partition { !it.isWatched }
        unwatched + watched
    }
    val moviesVisible = remember(results.movieItems, overlayByUrl) {
        val merged = results.movieItems.map { item ->
            overlayByUrl[item.streamUrl]?.let {
                item.copy(
                    favorite = it.favorite,
                    positionMs = it.positionMs,
                    durationMs = it.durationMs,
                )
            } ?: item
        }
        val (unwatched, watched) = merged.partition { !it.isWatched }
        unwatched + watched
    }

    val showLiveSection = liveVisible.isNotEmpty() && (selectedFilter == null || selectedFilter == StreamContentType.LIVE)
    val showSeriesSection = seriesVisible.isNotEmpty() && (selectedFilter == null || selectedFilter == StreamContentType.SERIES)
    val showMoviesSection = moviesVisible.isNotEmpty() && (selectedFilter == null || selectedFilter == StreamContentType.VOD)
    val hasAnyVisibleResult = showLiveSection || showSeriesSection || showMoviesSection

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val useWide = maxWidth >= 700.dp || isCompactLandscape
        val horizontalPad = if (isCompactLandscape) 14.dp else if (useWide) 22.dp else 16.dp
        val effectiveContentWidth = maxWidth - (horizontalPad * 2)
        val targetPosterWidth = if (isCompactLandscape) 114.dp else if (useWide) 142.dp else 112.dp
        val posterCols = ((effectiveContentWidth + 12.dp) / (targetPosterWidth + 12.dp))
            .toInt()
            .coerceIn(3, 7)
        val liveCols = if (maxWidth >= 960.dp) 2 else 1

        Column(modifier = Modifier.fillMaxSize()) {
            TiviMateTopHeaderBar(
                title = stringResource(R.string.global_search_title),
                subtitle = if (query.trim().isNotEmpty() && !isSearching) "${results.totalMatches} sonuç" else null,
                userDisplayName = userDisplayName,
                userPhotoUrl = userPhotoUrl,
                onOpenPlaylists = onOpenPlaylists,
                onOpenProfile = onOpenProfile,
                compact = isCompactLandscape,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = if (isCompactLandscape) 10.dp else 14.dp,
                    bottom = if (isCompactLandscape) 24.dp else 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 14.dp),
            ) {
                item(key = "search_input") {
                    if (isEditingQuery && !isOverlayOpen) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { if (!isOverlayOpen) query = it },
                            enabled = !isOverlayOpen,
                            readOnly = isOverlayOpen,
                            placeholder = { Text(stringResource(R.string.global_search_hint), color = Color(0xFF7D92A8)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = TiviMateFocusAccent,
                                )
                            },
                            trailingIcon = {
                                when {
                                    isSearching -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier
                                                .padding(end = 12.dp)
                                                .size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = TiviMateFocusAccent,
                                        )
                                    }
                                    query.isNotEmpty() -> {
                                        IconButton(
                                            onClick = { query = "" },
                                            enabled = !isOverlayOpen,
                                            modifier = Modifier
                                                .focusProperties { canFocus = !isOverlayOpen }
                                                .testTag("global_search_clear_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = stringResource(R.string.global_search_clear),
                                                tint = Color(0xFFB5C7DC),
                                            )
                                        }
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = TiviMatePanelBg,
                                unfocusedContainerColor = TiviMatePanelBg,
                                focusedBorderColor = TiviMateHighlightBar,
                                unfocusedBorderColor = TiviMateDivider,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = TiviMateFocusAccent,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    isEditingQuery = false
                                    hideImeOnly()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchInputFocusRequester)
                                .focusProperties { canFocus = !isOverlayOpen }
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                                    ) {
                                        isEditingQuery = false
                                        hideImeOnly()
                                        false
                                    } else {
                                        false
                                    }
                                }
                                .testTag("global_search_input"),
                        )
                    } else {
                        var triggerFocused by remember { mutableStateOf(false) }
                        val triggerShape = RoundedCornerShape(4.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .focusRequester(searchTriggerFocusRequester)
                                    .focusProperties { canFocus = !isOverlayOpen }
                                    .onFocusChanged { state ->
                                        val next = state.isFocused || state.hasFocus
                                        if (triggerFocused != next) triggerFocused = next
                                    }
                                    .clip(triggerShape)
                                    .clickable(enabled = !isOverlayOpen) {
                                        isEditingQuery = true
                                    }
                                    .testTag("global_search_input"),
                                shape = triggerShape,
                                color = if (triggerFocused) TiviMateHighlightBar else TiviMatePanelBg,
                                border = BorderStroke(
                                    width = if (triggerFocused) 1.5.dp else 1.dp,
                                    color = if (triggerFocused) TiviMateHighlightBar else TiviMateDivider,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = if (triggerFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = query.ifBlank { stringResource(R.string.global_search_hint) },
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (triggerFocused) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = when {
                                            triggerFocused -> TiviMateHighlightContent
                                            query.isBlank() -> Color(0xFF7D92A8)
                                            else -> Color.White
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isSearching) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = if (triggerFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                                        )
                                    }
                                }
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    enabled = !isOverlayOpen,
                                    modifier = Modifier
                                        .focusProperties { canFocus = !isOverlayOpen }
                                        .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                                        .testTag("global_search_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = stringResource(R.string.global_search_clear),
                                        tint = Color(0xFFB5C7DC),
                                    )
                                }
                            }
                        }
                    }
                }

                if (query.trim().isNotEmpty()) {
                    item(key = "filter_chips") {
                        val allLabel = stringResource(R.string.favorites_filter_all)
                        val liveLabel = stringResource(R.string.nav_live)
                        val seriesLabel = stringResource(R.string.nav_series)
                        val moviesLabel = stringResource(R.string.nav_movies)

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "chip_all") {
                                TiviMateSearchTab(
                                    label = "$allLabel (${results.totalMatches})",
                                    icon = null,
                                    selected = selectedFilter == null,
                                    canFocus = !isOverlayOpen,
                                    onClick = { selectedTypeRaw = null },
                                    modifier = Modifier.testTag("search_filter_all"),
                                )
                            }
                            item(key = "chip_live") {
                                TiviMateSearchTab(
                                    label = "$liveLabel (${results.totalLiveMatches})",
                                    icon = Icons.Rounded.LiveTv,
                                    selected = selectedFilter == StreamContentType.LIVE,
                                    canFocus = !isOverlayOpen,
                                    onClick = {
                                        selectedTypeRaw = if (selectedFilter == StreamContentType.LIVE) null else StreamContentType.LIVE.raw
                                    },
                                    modifier = Modifier.testTag("search_filter_live"),
                                )
                            }
                            item(key = "chip_series") {
                                TiviMateSearchTab(
                                    label = "$seriesLabel (${results.totalSeriesMatches})",
                                    icon = Icons.Rounded.Tv,
                                    selected = selectedFilter == StreamContentType.SERIES,
                                    canFocus = !isOverlayOpen,
                                    onClick = {
                                        selectedTypeRaw = if (selectedFilter == StreamContentType.SERIES) null else StreamContentType.SERIES.raw
                                    },
                                    modifier = Modifier.testTag("search_filter_series"),
                                )
                            }
                            item(key = "chip_movies") {
                                TiviMateSearchTab(
                                    label = "$moviesLabel (${results.totalMovieMatches})",
                                    icon = Icons.Rounded.Movie,
                                    selected = selectedFilter == StreamContentType.VOD,
                                    canFocus = !isOverlayOpen,
                                    onClick = {
                                        selectedTypeRaw = if (selectedFilter == StreamContentType.VOD) null else StreamContentType.VOD.raw
                                    },
                                    modifier = Modifier.testTag("search_filter_movies"),
                                )
                            }
                        }
                    }
                }

            if (query.trim().isEmpty()) {
                item(key = "idle_overview") {
                    GlobalSearchIdlePanel(
                        liveCount = catalogSummary.first,
                        seriesCount = catalogSummary.second,
                        movieCount = catalogSummary.third,
                    )
                }
            } else if (!isSearching && !hasAnyVisibleResult) {
                item(key = "no_results") {
                    EmptyArtworkState(
                        title = stringResource(R.string.global_search_no_results_title),
                        description = stringResource(R.string.global_search_no_results_desc),
                        primaryButtonLabel = if (selectedFilter != null) {
                            stringResource(R.string.favorites_show_all_action)
                        } else null,
                        onPrimaryClick = { selectedTypeRaw = null },
                    )
                }
            } else {
                if (showLiveSection) {
                    item(key = "sec_live_header") {
                        SearchSectionHeader(
                            type = StreamContentType.LIVE,
                            icon = Icons.Rounded.LiveTv,
                            title = stringResource(R.string.nav_live),
                            shownCount = liveVisible.size,
                            totalCount = results.totalLiveMatches,
                        )
                    }
                    searchLiveGridItems(
                        itemsList = liveVisible,
                        cols = liveCols,
                        compact = isCompactLandscape,
                        canFocus = !isOverlayOpen,
                        onSelectChannel = safeSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                    )
                }

                if (showSeriesSection) {
                    item(key = "sec_series_header") {
                        SearchSectionHeader(
                            type = StreamContentType.SERIES,
                            icon = Icons.Rounded.Tv,
                            title = stringResource(R.string.nav_series),
                            shownCount = seriesVisible.size,
                            totalCount = results.totalSeriesMatches,
                            modifier = Modifier.padding(top = if (showLiveSection) 8.dp else 0.dp),
                        )
                    }
                    searchPosterGridItems(
                        prefix = "series",
                        itemsList = seriesVisible,
                        cols = posterCols,
                        canFocus = !isOverlayOpen,
                        onSelectChannel = safeSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                    )
                }

                if (showMoviesSection) {
                    item(key = "sec_movies_header") {
                        SearchSectionHeader(
                            type = StreamContentType.VOD,
                            icon = Icons.Rounded.Movie,
                            title = stringResource(R.string.nav_movies),
                            shownCount = moviesVisible.size,
                            totalCount = results.totalMovieMatches,
                            modifier = Modifier.padding(top = if (showLiveSection || showSeriesSection) 8.dp else 0.dp),
                        )
                    }
                    searchPosterGridItems(
                        prefix = "movies",
                        itemsList = moviesVisible,
                        cols = posterCols,
                        canFocus = !isOverlayOpen,
                        onSelectChannel = safeSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                    )
                }
            }
        }
        }
    }
}

private fun searchAcrossCatalogs(
    query: String,
    xtreamCatalogs: Map<String, XtreamCatalog>,
    cloudChannels: List<ChannelItem>,
    overlayByUrl: Map<String, ChannelItem>,
    playlistUserIds: Map<String, String>,
): GlobalSearchResults {
    val liveOut = ArrayList<ChannelItem>(MAX_RESULTS_PER_SECTION)
    val seriesOut = ArrayList<ChannelItem>(MAX_RESULTS_PER_SECTION)
    val seriesWatchedOut = ArrayList<ChannelItem>()
    val movieOut = ArrayList<ChannelItem>(MAX_RESULTS_PER_SECTION)
    val movieWatchedOut = ArrayList<ChannelItem>()
    val seenLive = HashSet<String>(128)
    val seenSeries = HashSet<String>(128)
    val seenMovies = HashSet<String>(128)
    var totalLive = 0
    var totalSeries = 0
    var totalMovies = 0

    fun toChannelItem(
        playlistId: String,
        p: com.example.data.ParsedChannel,
    ): ChannelItem {
        val overlay = overlayByUrl[p.streamUrl]
        return overlay?.copy(
            contentType = p.contentType.raw,
            positionMs = if (p.contentType == StreamContentType.LIVE) 0L else overlay.positionMs,
            durationMs = if (p.contentType == StreamContentType.LIVE) 0L else overlay.durationMs,
            categoryId = p.categoryId,
            groupName = p.groupName,
            playlistId = playlistId,
            externalId = overlay.externalId.ifBlank { p.externalId },
            tvArchive = p.tvArchive,
            tvArchiveDuration = p.tvArchiveDuration,
            epgChannelId = overlay.epgChannelId.ifBlank { p.epgChannelId },
        ) ?: ChannelItem(
            id = M3uParser.channelDocId(p.streamUrl),
            userId = playlistUserIds[playlistId].orEmpty(),
            playlistId = playlistId,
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

    xtreamCatalogs.forEach { (plId, catalog) ->
        catalog.itemsFor(StreamContentType.LIVE).forEach { p ->
            if (p.title.contains(query, ignoreCase = true) || p.groupName.contains(query, ignoreCase = true)) {
                if (seenLive.add(p.streamUrl)) {
                    totalLive++
                    if (liveOut.size < MAX_RESULTS_PER_SECTION) {
                        liveOut.add(toChannelItem(plId, p))
                    }
                }
            }
        }
        catalog.itemsFor(StreamContentType.SERIES).forEach { p ->
            if (p.title.contains(query, ignoreCase = true) || p.groupName.contains(query, ignoreCase = true)) {
                if (seenSeries.add(p.streamUrl)) {
                    totalSeries++
                    val isWatched = overlayByUrl[p.streamUrl]?.isWatched == true
                    if (!isWatched) {
                        if (seriesOut.size < MAX_RESULTS_PER_SECTION) {
                            seriesOut.add(toChannelItem(plId, p))
                        }
                    } else if (seriesWatchedOut.size < MAX_RESULTS_PER_SECTION) {
                        seriesWatchedOut.add(toChannelItem(plId, p))
                    }
                }
            }
        }
        catalog.itemsFor(StreamContentType.VOD).forEach { p ->
            if (p.title.contains(query, ignoreCase = true) || p.groupName.contains(query, ignoreCase = true)) {
                if (seenMovies.add(p.streamUrl)) {
                    totalMovies++
                    val isWatched = overlayByUrl[p.streamUrl]?.isWatched == true
                    if (!isWatched) {
                        if (movieOut.size < MAX_RESULTS_PER_SECTION) {
                            movieOut.add(toChannelItem(plId, p))
                        }
                    } else if (movieWatchedOut.size < MAX_RESULTS_PER_SECTION) {
                        movieWatchedOut.add(toChannelItem(plId, p))
                    }
                }
            }
        }
    }

    cloudChannels.forEach { ch ->
        if (ch.playlistId in xtreamCatalogs) return@forEach
        if (!ch.title.contains(query, ignoreCase = true) && !ch.groupName.contains(query, ignoreCase = true)) {
            return@forEach
        }
        when (ch.parsedType) {
            StreamContentType.LIVE -> {
                if (seenLive.add(ch.streamUrl)) {
                    totalLive++
                    if (liveOut.size < MAX_RESULTS_PER_SECTION) liveOut.add(ch)
                }
            }
            StreamContentType.SERIES -> {
                if (seenSeries.add(ch.streamUrl)) {
                    totalSeries++
                    if (!ch.isWatched) {
                        if (seriesOut.size < MAX_RESULTS_PER_SECTION) seriesOut.add(ch)
                    } else if (seriesWatchedOut.size < MAX_RESULTS_PER_SECTION) {
                        seriesWatchedOut.add(ch)
                    }
                }
            }
            StreamContentType.VOD -> {
                if (!M3uParser.isLikelySeriesEpisode(ch.streamUrl, ch.title) && seenMovies.add(ch.streamUrl)) {
                    totalMovies++
                    if (!ch.isWatched) {
                        if (movieOut.size < MAX_RESULTS_PER_SECTION) movieOut.add(ch)
                    } else if (movieWatchedOut.size < MAX_RESULTS_PER_SECTION) {
                        movieWatchedOut.add(ch)
                    }
                }
            }
        }
    }

    val combinedSeries = if (seriesWatchedOut.isEmpty()) {
        seriesOut
    } else {
        (seriesOut + seriesWatchedOut).take(MAX_RESULTS_PER_SECTION)
    }
    val combinedMovies = if (movieWatchedOut.isEmpty()) {
        movieOut
    } else {
        (movieOut + movieWatchedOut).take(MAX_RESULTS_PER_SECTION)
    }

    return GlobalSearchResults(
        query = query,
        liveItems = liveOut,
        seriesItems = combinedSeries,
        movieItems = combinedMovies,
        totalLiveMatches = totalLive,
        totalSeriesMatches = totalSeries,
        totalMovieMatches = totalMovies,
    )
}

@Composable
private fun TiviMateSearchTab(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    canFocus: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        selected -> TiviMateFocusFill
        else -> TiviMatePanelBg
    }
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        selected -> Color.White
        else -> Color(0xFFB5C7DC)
    }

    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) TiviMateHighlightContent else if (selected) TiviMateFocusAccent else Color(0xFF7D92A8),
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isFocused || selected) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun GlobalSearchIdlePanel(
    liveCount: Int,
    seriesCount: Int,
    movieCount: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(TiviMatePanelBg)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = TiviMateFocusAccent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.global_search_empty_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.global_search_empty_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8CA0B6),
                )
            }
        }

        HorizontalDivider(color = TiviMateDivider, thickness = 0.75.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchScopePill(
                icon = Icons.Rounded.LiveTv,
                label = stringResource(R.string.nav_live),
                count = liveCount,
                modifier = Modifier.weight(1f),
            )
            SearchScopePill(
                icon = Icons.Rounded.Tv,
                label = stringResource(R.string.nav_series),
                count = seriesCount,
                modifier = Modifier.weight(1f),
            )
            SearchScopePill(
                icon = Icons.Rounded.Movie,
                label = stringResource(R.string.nav_movies),
                count = movieCount,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SearchScopePill(
    icon: ImageVector,
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(TiviMateRowBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TiviMateFocusAccent,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF8CA0B6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchSectionHeader(
    type: StreamContentType,
    icon: ImageVector,
    title: String,
    shownCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TiviMateFocusAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val countLabel = if (totalCount > shownCount) "$shownCount / $totalCount" else "$totalCount sonuç"
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color(0xFF7D92A8),
            )
        }
        HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.65f), thickness = 0.75.dp)
    }
}

private fun LazyListScope.searchLiveGridItems(
    itemsList: List<ChannelItem>,
    cols: Int,
    compact: Boolean,
    canFocus: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
) {
    val rows = itemsList.chunked(cols)
    items(
        items = rows,
        key = { row -> "s_live_" + row.first().id },
    ) { rowItems ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            rowItems.forEach { channel ->
                LiveChannelGridCard(
                    channel = channel,
                    onPlay = {
                        onSelectChannel(
                            channel.copy(
                                contentType = StreamContentType.LIVE.raw,
                                positionMs = 0L,
                                durationMs = 0L,
                            )
                        )
                    },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    compact = compact,
                    cardFocusModifier = Modifier.focusProperties { this.canFocus = canFocus },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(cols - rowItems.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.searchPosterGridItems(
    prefix: String,
    itemsList: List<ChannelItem>,
    cols: Int,
    canFocus: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
) {
    val rows = itemsList.chunked(cols)
    items(
        items = rows,
        key = { row -> "s_${prefix}_" + row.first().id },
    ) { rowItems ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowItems.forEach { channel ->
                PosterMediaCard(
                    channel = channel,
                    onClick = { onSelectChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    cardFocusModifier = Modifier.focusProperties { this.canFocus = canFocus },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(cols - rowItems.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
