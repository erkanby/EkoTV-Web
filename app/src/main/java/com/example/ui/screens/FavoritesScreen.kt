package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChannelItem
import com.example.data.M3uParser
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.ui.components.CategoryRowCard
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.LiveChannelGridCard
import com.example.ui.components.LocalNavigationRailFocusRequester
import com.example.ui.components.LocalSidebarFocusBridge
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.SteadyListBringIntoViewSpec
import com.example.ui.components.TiviMateTopHeaderBar
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import kotlinx.coroutines.delay

private enum class MyListSection(
    val key: String,
    val titleRes: Int,
    val icon: ImageVector,
) {
    ALL("all", R.string.favorites_filter_all, Icons.Rounded.Bookmark),
    LIVE("live", R.string.nav_live, Icons.Rounded.LiveTv),
    MOVIES("movies", R.string.nav_movies, Icons.Rounded.Movie),
    SERIES("series", R.string.nav_series, Icons.Rounded.Tv),
    HISTORY("history", R.string.my_list_history, Icons.Rounded.History),
}

private data class FavoriteGroupSpec(
    val type: StreamContentType,
    val titleRes: Int,
    val icon: ImageVector,
    val items: List<ChannelItem>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(
    channelsState: UiState<List<ChannelItem>>,
    liveStreamUrls: Set<String> = emptySet(),
    liveArchiveDays: Map<String, Int> = emptyMap(),
    onPlayChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onClearProgress: (ChannelItem) -> Unit,
    userDisplayName: String = "",
    userPhotoUrl: String? = null,
    onOpenPlaylists: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedSectionKey by rememberSaveable { mutableStateOf(MyListSection.ALL.key) }
    var pendingFocusSectionKey by remember { mutableStateOf<String?>(null) }
    var pendingFocusRightTick by remember { mutableIntStateOf(0) }

    // Debounce focus-driven section switching in the 2-pane TiviMate layout so rapid Up/Down feels effortless
    LaunchedEffect(pendingFocusSectionKey) {
        val pending = pendingFocusSectionKey ?: return@LaunchedEffect
        if (pending == selectedSectionKey) return@LaunchedEffect
        delay(160L)
        selectedSectionKey = pending
    }

    val selectedSection = remember(selectedSectionKey) {
        MyListSection.entries.firstOrNull { it.key == selectedSectionKey } ?: MyListSection.ALL
    }

    val allChannels = (channelsState as? UiState.Success)?.data.orEmpty()

    fun normalizeItems(raw: List<ChannelItem>): List<ChannelItem> {
        return raw.map { ch ->
            val isLive = classifyFavoriteGroup(ch, liveStreamUrls) == StreamContentType.LIVE
            val days = liveArchiveDays[ch.streamUrl]
            if (isLive) {
                val hasArchive = if (ch.streamUrl in liveStreamUrls) {
                    days != null && days > 0
                } else {
                    ch.tvArchive && ch.tvArchiveDuration > 0
                }
                ch.copy(
                    contentType = StreamContentType.LIVE.raw,
                    positionMs = 0L,
                    durationMs = 0L,
                    tvArchive = hasArchive,
                    tvArchiveDuration = if (hasArchive) (days ?: ch.tvArchiveDuration) else 0,
                )
            } else {
                ch
            }
        }
    }

    val myListAllItems = remember(allChannels, liveStreamUrls, liveArchiveDays) {
        normalizeItems(allChannels.filter { it.favorite })
    }

    val historyAllItems = remember(allChannels, liveStreamUrls, liveArchiveDays) {
        normalizeItems(
            allChannels.filter { it.lastPlayedAt != null }
                .sortedByDescending { it.lastPlayedAt?.toDate()?.time ?: 0L }
        )
    }

    val myListGrouped = remember(myListAllItems, liveStreamUrls) {
        val live = mutableListOf<ChannelItem>()
        val series = mutableListOf<ChannelItem>()
        val movies = mutableListOf<ChannelItem>()
        myListAllItems.forEach { ch ->
            when (classifyFavoriteGroup(ch, liveStreamUrls)) {
                StreamContentType.LIVE -> live.add(ch)
                StreamContentType.SERIES -> series.add(ch)
                StreamContentType.VOD -> movies.add(ch)
            }
        }
        val (unwatchedSeries, watchedSeries) = series.partition { !it.isWatched }
        val (unwatchedMovies, watchedMovies) = movies.partition { !it.isWatched }
        Triple(live.toList(), unwatchedMovies + watchedMovies, unwatchedSeries + watchedSeries)
    }

    val myListLive = myListGrouped.first
    val myListMovies = myListGrouped.second
    val myListSeries = myListGrouped.third

    val navRailFocusRequester = LocalNavigationRailFocusRequester.current
    val sidebarFocusBridge = LocalSidebarFocusBridge.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val useSplitLayout = maxWidth >= 680.dp || isCompactLandscape

        if (useSplitLayout) {
            // Authentic TiviMate v5.x "Listem" 2-pane split layout with instant 0ms LEFT/RIGHT focus handoff
            val leftPaneWidth = if (isCompactLandscape) 210.dp else 238.dp
            val rightPaneWidth = (maxWidth - leftPaneWidth - 1.dp).coerceAtLeast(300.dp)
            val rightPad = if (isCompactLandscape) 14.dp else 20.dp
            val targetPosterWidth = if (isCompactLandscape) 114.dp else 136.dp
            val posterCols = (((rightPaneWidth - rightPad * 2) + 10.dp) / (targetPosterWidth + 10.dp))
                .toInt()
                .coerceIn(3, 7)

            val sectionFocusRequesters = remember { MyListSection.entries.associateWith { FocusRequester() } }
            val rightContentRequesters = remember { mutableMapOf<String, FocusRequester>() }

            val activeSectionRequester = sectionFocusRequesters.getValue(selectedSection)

            val activeOrderedIds = remember(selectedSection, myListLive, myListMovies, myListSeries, historyAllItems) {
                when (selectedSection) {
                    MyListSection.ALL -> (myListLive + myListMovies + myListSeries).map { it.id }
                    MyListSection.LIVE -> myListLive.map { it.id }
                    MyListSection.MOVIES -> myListMovies.map { it.id }
                    MyListSection.SERIES -> myListSeries.map { it.id }
                    MyListSection.HISTORY -> historyAllItems.map { it.id }
                }
            }

            val focusRightFirstItem: () -> Boolean = remember(activeOrderedIds, rightContentRequesters) {
                {
                    val target = activeOrderedIds.firstNotNullOfOrNull { rightContentRequesters[it] }
                    target != null && runCatching { target.requestFocus() }.isSuccess
                }
            }

            // Connect Sidebar D-pad Right / selection straight onto the active Favoriler section in 0ms
            DisposableEffect(sidebarFocusBridge, activeSectionRequester) {
                val handler: () -> Boolean = {
                    runCatching { activeSectionRequester.requestFocus() }.isSuccess
                }
                sidebarFocusBridge?.ownerKey = "FAVORITES"
                sidebarFocusBridge?.requestPrimaryContentFocus = handler
                onDispose {
                    if (sidebarFocusBridge?.requestPrimaryContentFocus === handler) {
                        sidebarFocusBridge.requestPrimaryContentFocus = null
                        if (sidebarFocusBridge.ownerKey == "FAVORITES") {
                            sidebarFocusBridge.ownerKey = ""
                        }
                    }
                }
            }

            LaunchedEffect(pendingFocusRightTick, selectedSectionKey, activeOrderedIds.firstOrNull()) {
                if (pendingFocusRightTick == 0) return@LaunchedEffect
                for (attempt in 0 until 6) {
                    if (focusRightFirstItem()) {
                        pendingFocusRightTick = 0
                        return@LaunchedEffect
                    }
                    delay(16L)
                }
                pendingFocusRightTick = 0
            }

            val rightItemLeftMod: @Composable (Boolean, String) -> Modifier = { isFirstCol, itemId ->
                val itemReq = remember(itemId) { FocusRequester() }
                DisposableEffect(itemId, itemReq) {
                    rightContentRequesters[itemId] = itemReq
                    onDispose { rightContentRequesters.remove(itemId, itemReq) }
                }
                Modifier
                    .focusRequester(itemReq)
                    .focusProperties {
                        if (isFirstCol) {
                            left = activeSectionRequester
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        if (isFirstCol &&
                            event.type == KeyEventType.KeyDown &&
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                        ) {
                            runCatching { activeSectionRequester.requestFocus() }.isSuccess
                        } else {
                            false
                        }
                    }
            }

            CompositionLocalProvider(
                LocalOverscrollFactory provides null,
                LocalBringIntoViewSpec provides SteadyListBringIntoViewSpec,
            ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left recessed TiviMate category list
                Column(
                    modifier = Modifier
                        .width(leftPaneWidth)
                        .fillMaxHeight()
                        .background(TiviMatePanelBg)
                        .padding(vertical = if (isCompactLandscape) 8.dp else 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.favorites_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (isCompactLandscape) 15.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = myListAllItems.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF7D92A8),
                        )
                    }

                    HorizontalDivider(
                        color = TiviMateDivider.copy(alpha = 0.7f),
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )

                    fun buildSectionFocusMod(section: MyListSection): Modifier {
                        val req = sectionFocusRequesters.getValue(section)
                        return Modifier
                            .focusRequester(req)
                            .focusProperties {
                                if (navRailFocusRequester != null) {
                                    left = navRailFocusRequester
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                        navRailFocusRequester != null &&
                                            runCatching { navRailFocusRequester.requestFocus() }.isSuccess
                                    }
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                        pendingFocusSectionKey = null
                                        if (selectedSectionKey != section.key) {
                                            selectedSectionKey = section.key
                                            pendingFocusRightTick++
                                            true
                                        } else {
                                            focusRightFirstItem()
                                        }
                                    }
                                    else -> false
                                }
                            }
                    }

                    val myListSections = listOf(
                        MyListSection.ALL to myListAllItems.size,
                        MyListSection.LIVE to myListLive.size,
                        MyListSection.MOVIES to myListMovies.size,
                        MyListSection.SERIES to myListSeries.size,
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(
                            items = myListSections,
                            key = { it.first.key },
                        ) { (section, count) ->
                            CategoryRowCard(
                                name = stringResource(section.titleRes),
                                count = count,
                                highlighted = selectedSection == section,
                                compact = isCompactLandscape,
                                onClick = {
                                    pendingFocusSectionKey = null
                                    selectedSectionKey = section.key
                                    pendingFocusRightTick++
                                },
                                onFocused = {
                                    pendingFocusSectionKey = section.key
                                },
                                cardFocusModifier = buildSectionFocusMod(section),
                                modifier = Modifier.testTag("mylist_section_${section.key}"),
                            )
                        }

                        item(key = "history_divider") {
                            HorizontalDivider(
                                color = TiviMateDivider.copy(alpha = 0.65f),
                                thickness = 0.75.dp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        item(key = MyListSection.HISTORY.key) {
                            CategoryRowCard(
                                name = stringResource(MyListSection.HISTORY.titleRes),
                                count = historyAllItems.size,
                                highlighted = selectedSection == MyListSection.HISTORY,
                                compact = isCompactLandscape,
                                onClick = {
                                    pendingFocusSectionKey = null
                                    selectedSectionKey = MyListSection.HISTORY.key
                                    pendingFocusRightTick++
                                },
                                onFocused = {
                                    pendingFocusSectionKey = MyListSection.HISTORY.key
                                },
                                cardFocusModifier = buildSectionFocusMod(MyListSection.HISTORY),
                                modifier = Modifier.testTag("mylist_section_history"),
                            )
                        }
                    }
                }

                VerticalDivider(color = TiviMateDivider, thickness = 1.dp)

                // Right content pane
                val activeCount = when (selectedSection) {
                    MyListSection.ALL -> myListAllItems.size
                    MyListSection.LIVE -> myListLive.size
                    MyListSection.MOVIES -> myListMovies.size
                    MyListSection.SERIES -> myListSeries.size
                    MyListSection.HISTORY -> historyAllItems.size
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    // Clean, flat TiviMate pane header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = rightPad,
                                vertical = if (isCompactLandscape) 9.dp else 13.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = selectedSection.icon,
                                contentDescription = null,
                                tint = TiviMateFocusAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(selectedSection.titleRes),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isCompactLandscape) 15.sp else 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$activeCount içerik",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF7D92A8),
                        )
                    }
                    HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.7f), thickness = 0.75.dp)

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = if (selectedSection == MyListSection.LIVE) 8.dp else rightPad,
                            end = if (selectedSection == MyListSection.LIVE) 8.dp else rightPad,
                            top = if (isCompactLandscape) 8.dp else 12.dp,
                            bottom = if (isCompactLandscape) 24.dp else 44.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(
                            if (selectedSection == MyListSection.LIVE) 0.dp
                            else if (isCompactLandscape) 8.dp else 12.dp
                        ),
                    ) {
                        when (selectedSection) {
                            MyListSection.ALL -> {
                                if (myListAllItems.isEmpty()) {
                                    item(key = "empty_mylist_all") {
                                        EmptyArtworkState(
                                            title = stringResource(R.string.favorites_empty_title),
                                            description = stringResource(R.string.favorites_empty_desc),
                                        )
                                    }
                                } else {
                                    if (myListLive.isNotEmpty()) {
                                        item(key = "split_header_live") {
                                            FavoritesGroupHeader(
                                                icon = Icons.Rounded.LiveTv,
                                                title = stringResource(R.string.nav_live),
                                                count = myListLive.size,
                                            )
                                        }
                                        itemsIndexed(
                                            items = myListLive,
                                            key = { _, ch -> "split_all_live_${ch.id}" },
                                        ) { index, channel ->
                                            LiveChannelGridCard(
                                                channel = channel,
                                                channelNumber = index + 1,
                                                compact = isCompactLandscape,
                                                cardFocusModifier = rightItemLeftMod(true, channel.id),
                                                onPlay = { onPlayChannel(channel) },
                                                onToggleFavorite = { onToggleFavorite(channel) },
                                            )
                                        }
                                    }
                                    if (myListMovies.isNotEmpty()) {
                                        item(key = "split_header_movies") {
                                            FavoritesGroupHeader(
                                                icon = Icons.Rounded.Movie,
                                                title = stringResource(R.string.nav_movies),
                                                count = myListMovies.size,
                                                modifier = Modifier.padding(top = if (myListLive.isNotEmpty()) 10.dp else 0.dp),
                                            )
                                        }
                                        favoritePosterGridItems(
                                            tab = 0,
                                            groupType = StreamContentType.VOD,
                                            itemsList = myListMovies,
                                            cols = posterCols,
                                            onPlayChannel = onPlayChannel,
                                            onToggleFavorite = onToggleFavorite,
                                            itemFocusModifierProvider = rightItemLeftMod,
                                        )
                                    }
                                    if (myListSeries.isNotEmpty()) {
                                        item(key = "split_header_series") {
                                            FavoritesGroupHeader(
                                                icon = Icons.Rounded.Tv,
                                                title = stringResource(R.string.nav_series),
                                                count = myListSeries.size,
                                                modifier = Modifier.padding(
                                                    top = if (myListLive.isNotEmpty() || myListMovies.isNotEmpty()) 10.dp else 0.dp
                                                ),
                                            )
                                        }
                                        favoritePosterGridItems(
                                            tab = 0,
                                            groupType = StreamContentType.SERIES,
                                            itemsList = myListSeries,
                                            cols = posterCols,
                                            onPlayChannel = onPlayChannel,
                                            onToggleFavorite = onToggleFavorite,
                                            itemFocusModifierProvider = rightItemLeftMod,
                                        )
                                    }
                                }
                            }

                            MyListSection.LIVE -> {
                                if (myListLive.isEmpty()) {
                                    item(key = "empty_mylist_live") {
                                        EmptyArtworkState(
                                            title = stringResource(R.string.favorites_group_empty_title),
                                            description = stringResource(R.string.favorites_empty_desc),
                                        )
                                    }
                                } else {
                                    itemsIndexed(
                                        items = myListLive,
                                        key = { _, ch -> "split_live_${ch.id}" },
                                    ) { index, channel ->
                                        LiveChannelGridCard(
                                            channel = channel,
                                            channelNumber = index + 1,
                                            compact = isCompactLandscape,
                                            cardFocusModifier = rightItemLeftMod(true, channel.id),
                                            onPlay = { onPlayChannel(channel) },
                                            onToggleFavorite = { onToggleFavorite(channel) },
                                        )
                                    }
                                }
                            }

                            MyListSection.MOVIES -> {
                                if (myListMovies.isEmpty()) {
                                    item(key = "empty_mylist_movies") {
                                        EmptyArtworkState(
                                            title = stringResource(R.string.favorites_group_empty_title),
                                            description = stringResource(R.string.favorites_empty_desc),
                                        )
                                    }
                                } else {
                                    favoritePosterGridItems(
                                        tab = 0,
                                        groupType = StreamContentType.VOD,
                                        itemsList = myListMovies,
                                        cols = posterCols,
                                        onPlayChannel = onPlayChannel,
                                        onToggleFavorite = onToggleFavorite,
                                        itemFocusModifierProvider = rightItemLeftMod,
                                    )
                                }
                            }

                            MyListSection.SERIES -> {
                                if (myListSeries.isEmpty()) {
                                    item(key = "empty_mylist_series") {
                                        EmptyArtworkState(
                                            title = stringResource(R.string.favorites_group_empty_title),
                                            description = stringResource(R.string.favorites_empty_desc),
                                        )
                                    }
                                } else {
                                    favoritePosterGridItems(
                                        tab = 0,
                                        groupType = StreamContentType.SERIES,
                                        itemsList = myListSeries,
                                        cols = posterCols,
                                        onPlayChannel = onPlayChannel,
                                        onToggleFavorite = onToggleFavorite,
                                        itemFocusModifierProvider = rightItemLeftMod,
                                    )
                                }
                            }

                            MyListSection.HISTORY -> {
                                if (historyAllItems.isEmpty()) {
                                    item(key = "empty_mylist_history") {
                                        EmptyArtworkState(
                                            title = stringResource(R.string.history_empty_title),
                                            description = stringResource(R.string.history_empty_desc),
                                        )
                                    }
                                } else {
                                    favoriteChannelCardItems(
                                        tab = 1,
                                        groupType = StreamContentType.VOD,
                                        itemsList = historyAllItems,
                                        useTwoColumns = rightPaneWidth >= 760.dp,
                                        onPlayChannel = onPlayChannel,
                                        onToggleFavorite = onToggleFavorite,
                                        onClearProgress = onClearProgress,
                                        itemFocusModifierProvider = rightItemLeftMod,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            } // end CompositionLocalProvider
        } else {
            // Narrow portrait phone layout: clean flat TiviMate top bar + Listem / Geçmiş tabs + filter strip
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            var selectedGroupRaw by rememberSaveable { mutableStateOf<String?>(null) }
            val selectedGroupFilter = selectedGroupRaw?.let { StreamContentType.fromRaw(it) }

            val baseTabItems = if (selectedTab == 0) myListAllItems else historyAllItems
            val tabGrouped = remember(baseTabItems, liveStreamUrls) {
                val live = mutableListOf<ChannelItem>()
                val series = mutableListOf<ChannelItem>()
                val movies = mutableListOf<ChannelItem>()
                baseTabItems.forEach { ch ->
                    when (classifyFavoriteGroup(ch, liveStreamUrls)) {
                        StreamContentType.LIVE -> live.add(ch)
                        StreamContentType.SERIES -> series.add(ch)
                        StreamContentType.VOD -> movies.add(ch)
                    }
                }
                val (unwatchedSeries, watchedSeries) = series.partition { !it.isWatched }
                val (unwatchedMovies, watchedMovies) = movies.partition { !it.isWatched }
                Triple(live.toList(), unwatchedSeries + watchedSeries, unwatchedMovies + watchedMovies)
            }
            val liveItems = tabGrouped.first
            val seriesItems = tabGrouped.second
            val movieItems = tabGrouped.third

            val visibleGroups = remember(liveItems, seriesItems, movieItems, selectedGroupFilter) {
                listOf(
                    FavoriteGroupSpec(StreamContentType.LIVE, R.string.nav_live, Icons.Rounded.LiveTv, liveItems),
                    FavoriteGroupSpec(StreamContentType.VOD, R.string.nav_movies, Icons.Rounded.Movie, movieItems),
                    FavoriteGroupSpec(StreamContentType.SERIES, R.string.nav_series, Icons.Rounded.Tv, seriesItems),
                ).filter { spec ->
                    spec.items.isNotEmpty() && (selectedGroupFilter == null || selectedGroupFilter == spec.type)
                }
            }

            val horizontalPad = 16.dp
            val effectiveContentWidth = maxWidth - (horizontalPad * 2)
            val posterCols = ((effectiveContentWidth + 10.dp) / (112.dp + 10.dp)).toInt().coerceIn(3, 5)

            Column(modifier = Modifier.fillMaxSize()) {
                TiviMateTopHeaderBar(
                    title = stringResource(R.string.favorites_title),
                    subtitle = "${baseTabItems.size} içerik",
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    onOpenPlaylists = onOpenPlaylists,
                    onOpenProfile = onOpenProfile,
                    compact = false,
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 12.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "segmented") {
                        val tabs = listOf(
                            stringResource(R.string.tab_favorites),
                            stringResource(R.string.tab_history),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(TiviMatePanelBg)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tabs.forEachIndexed { idx, label ->
                                TiviMateFavSegmentTab(
                                    label = label,
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    if (baseTabItems.isNotEmpty()) {
                        item(key = "group_filter_chips") {
                            val allLabel = stringResource(R.string.favorites_filter_all)
                            val liveLabel = stringResource(R.string.nav_live)
                            val moviesLabel = stringResource(R.string.nav_movies)
                            val seriesLabel = stringResource(R.string.nav_series)

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item(key = "chip_all") {
                                    TiviMateFavFilterTab(
                                        label = "$allLabel (${baseTabItems.size})",
                                        icon = null,
                                        selected = selectedGroupFilter == null,
                                        onClick = { selectedGroupRaw = null },
                                        modifier = Modifier.testTag("fav_filter_all"),
                                    )
                                }
                                item(key = "chip_live") {
                                    TiviMateFavFilterTab(
                                        label = "$liveLabel (${liveItems.size})",
                                        icon = Icons.Rounded.LiveTv,
                                        selected = selectedGroupFilter == StreamContentType.LIVE,
                                        onClick = {
                                            selectedGroupRaw = if (selectedGroupFilter == StreamContentType.LIVE) {
                                                null
                                            } else {
                                                StreamContentType.LIVE.raw
                                            }
                                        },
                                        modifier = Modifier.testTag("fav_filter_live"),
                                    )
                                }
                                item(key = "chip_movies") {
                                    TiviMateFavFilterTab(
                                        label = "$moviesLabel (${movieItems.size})",
                                        icon = Icons.Rounded.Movie,
                                        selected = selectedGroupFilter == StreamContentType.VOD,
                                        onClick = {
                                            selectedGroupRaw = if (selectedGroupFilter == StreamContentType.VOD) {
                                                null
                                            } else {
                                                StreamContentType.VOD.raw
                                            }
                                        },
                                        modifier = Modifier.testTag("fav_filter_movies"),
                                    )
                                }
                                item(key = "chip_series") {
                                    TiviMateFavFilterTab(
                                        label = "$seriesLabel (${seriesItems.size})",
                                        icon = Icons.Rounded.Tv,
                                        selected = selectedGroupFilter == StreamContentType.SERIES,
                                        onClick = {
                                            selectedGroupRaw = if (selectedGroupFilter == StreamContentType.SERIES) {
                                                null
                                            } else {
                                                StreamContentType.SERIES.raw
                                            }
                                        },
                                        modifier = Modifier.testTag("fav_filter_series"),
                                    )
                                }
                            }
                        }
                    }

                    if (baseTabItems.isEmpty()) {
                        item(key = "empty") {
                            EmptyArtworkState(
                                title = if (selectedTab == 0) {
                                    stringResource(R.string.favorites_empty_title)
                                } else {
                                    stringResource(R.string.history_empty_title)
                                },
                                description = if (selectedTab == 0) {
                                    stringResource(R.string.favorites_empty_desc)
                                } else {
                                    stringResource(R.string.history_empty_desc)
                                },
                            )
                        }
                    } else if (visibleGroups.isEmpty()) {
                        item(key = "group_empty") {
                            EmptyArtworkState(
                                title = stringResource(R.string.favorites_group_empty_title),
                                description = stringResource(R.string.favorites_group_empty_desc),
                                primaryButtonLabel = if (selectedGroupFilter != null) {
                                    stringResource(R.string.favorites_show_all_action)
                                } else null,
                                onPrimaryClick = { selectedGroupRaw = null },
                            )
                        }
                    } else {
                        visibleGroups.forEachIndexed { groupIdx, group ->
                            item(key = "group_header_${selectedTab}_${group.type.raw}") {
                                FavoritesGroupHeader(
                                    icon = group.icon,
                                    title = stringResource(group.titleRes),
                                    count = group.items.size,
                                    modifier = Modifier.padding(top = if (groupIdx == 0) 2.dp else 10.dp),
                                )
                            }

                            when {
                                selectedTab == 0 && (group.type == StreamContentType.SERIES || group.type == StreamContentType.VOD) -> {
                                    favoritePosterGridItems(
                                        tab = selectedTab,
                                        groupType = group.type,
                                        itemsList = group.items,
                                        cols = posterCols,
                                        onPlayChannel = onPlayChannel,
                                        onToggleFavorite = onToggleFavorite,
                                    )
                                }

                                selectedTab == 0 && group.type == StreamContentType.LIVE -> {
                                    itemsIndexed(
                                        items = group.items,
                                        key = { _, ch -> "phone_live_${ch.id}" },
                                    ) { index, channel ->
                                        LiveChannelGridCard(
                                            channel = channel,
                                            channelNumber = index + 1,
                                            onPlay = { onPlayChannel(channel) },
                                            onToggleFavorite = { onToggleFavorite(channel) },
                                        )
                                    }
                                }

                                else -> {
                                    favoriteChannelCardItems(
                                        tab = selectedTab,
                                        groupType = group.type,
                                        itemsList = group.items,
                                        useTwoColumns = false,
                                        onPlayChannel = onPlayChannel,
                                        onToggleFavorite = onToggleFavorite,
                                        onClearProgress = onClearProgress,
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

private fun classifyFavoriteGroup(
    channel: ChannelItem,
    liveStreamUrls: Set<String>,
): StreamContentType {
    val isLive = channel.parsedType == StreamContentType.LIVE ||
        channel.streamUrl in liveStreamUrls ||
        channel.streamUrl.contains("/live/", ignoreCase = true)
    if (isLive) return StreamContentType.LIVE

    val isSeries = channel.parsedType == StreamContentType.SERIES ||
        M3uParser.isLikelySeriesEpisode(channel.streamUrl, channel.title)
    if (isSeries) return StreamContentType.SERIES

    return StreamContentType.VOD
}

private fun LazyListScope.favoritePosterGridItems(
    tab: Int,
    groupType: StreamContentType,
    itemsList: List<ChannelItem>,
    cols: Int,
    onPlayChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    itemFocusModifierProvider: (@Composable (Boolean, String) -> Modifier)? = null,
) {
    val rows = itemsList.chunked(cols)
    items(
        items = rows,
        key = { row -> "${tab}_${groupType.raw}_prow_" + row.joinToString("_") { it.id } },
    ) { rowItems ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowItems.forEachIndexed { colIndex, channel ->
                PosterMediaCard(
                    channel = channel,
                    onClick = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    cardFocusModifier = itemFocusModifierProvider?.invoke(colIndex == 0, channel.id) ?: Modifier,
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(cols - rowItems.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.favoriteChannelCardItems(
    tab: Int,
    groupType: StreamContentType,
    itemsList: List<ChannelItem>,
    useTwoColumns: Boolean,
    onPlayChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onClearProgress: (ChannelItem) -> Unit,
    itemFocusModifierProvider: (@Composable (Boolean, String) -> Modifier)? = null,
) {
    if (useTwoColumns) {
        val pairs = itemsList.chunked(2)
        items(
            items = pairs,
            key = { row -> "${tab}_${groupType.raw}_crow_" + row.joinToString("_") { it.id } },
        ) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEachIndexed { colIndex, channel ->
                    ChannelCard(
                        channel = channel,
                        onPlay = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        modifier = Modifier
                            .weight(1f)
                            .then(itemFocusModifierProvider?.invoke(colIndex == 0, channel.id) ?: Modifier),
                        trailingAction = if (tab == 1 && channel.positionMs > 0L) {
                            {
                                IconButton(onClick = { onClearProgress(channel) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.clear_progress),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else null,
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        items(
            items = itemsList,
            key = { "${tab}_${groupType.raw}_${it.id}" },
        ) { channel ->
            ChannelCard(
                channel = channel,
                onPlay = { onPlayChannel(channel) },
                onToggleFavorite = { onToggleFavorite(channel) },
                modifier = itemFocusModifierProvider?.invoke(true, channel.id) ?: Modifier,
                trailingAction = if (tab == 1 && channel.positionMs > 0L) {
                    {
                        IconButton(onClick = { onClearProgress(channel) }) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = stringResource(R.string.clear_progress),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else null,
            )
        }
    }
}

@Composable
private fun TiviMateFavSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        selected -> TiviMateFocusFill
        else -> Color.Transparent
    }
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        selected -> Color.White
        else -> Color(0xFF9CB0C5)
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = fgColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (selected && !isFocused) TiviMateFocusAccent else Color.Transparent),
        )
    }
}

@Composable
private fun TiviMateFavFilterTab(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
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
            .heightIn(min = 48.dp)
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
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun FavoritesGroupHeader(
    icon: ImageVector,
    title: String,
    count: Int,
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
            Text(
                text = "$count içerik",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color(0xFF7D92A8),
            )
        }
        HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.65f), thickness = 0.75.dp)
    }
}
