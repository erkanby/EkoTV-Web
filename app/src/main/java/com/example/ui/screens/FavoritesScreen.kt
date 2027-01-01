package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChannelItem
import com.example.data.M3uParser
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.TiviMateTopHeaderBar
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg

private data class FavoriteGroupSpec(
    val type: StreamContentType,
    val titleRes: Int,
    val icon: ImageVector,
    val items: List<ChannelItem>,
)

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
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedGroupRaw by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedGroupFilter = selectedGroupRaw?.let { StreamContentType.fromRaw(it) }
    val allChannels = (channelsState as? UiState.Success)?.data.orEmpty()

    val baseTabItems = remember(allChannels, selectedTab, liveStreamUrls, liveArchiveDays) {
        val base = if (selectedTab == 0) {
            allChannels.filter { it.favorite }
        } else {
            allChannels.filter { it.lastPlayedAt != null }
                .sortedByDescending { it.lastPlayedAt?.toDate()?.time ?: 0L }
        }
        base.map { ch ->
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

    val groupedByType = remember(baseTabItems, liveStreamUrls) {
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

    val liveItems = groupedByType.first
    val seriesItems = groupedByType.second
    val movieItems = groupedByType.third

    val visibleGroups = remember(liveItems, seriesItems, movieItems, selectedGroupFilter) {
        val allGroups = listOf(
            FavoriteGroupSpec(
                type = StreamContentType.LIVE,
                titleRes = R.string.nav_live,
                icon = Icons.Rounded.LiveTv,
                items = liveItems,
            ),
            FavoriteGroupSpec(
                type = StreamContentType.SERIES,
                titleRes = R.string.nav_series,
                icon = Icons.Rounded.Tv,
                items = seriesItems,
            ),
            FavoriteGroupSpec(
                type = StreamContentType.VOD,
                titleRes = R.string.nav_movies,
                icon = Icons.Rounded.Movie,
                items = movieItems,
            ),
        )
        allGroups.filter { spec ->
            spec.items.isNotEmpty() && (selectedGroupFilter == null || selectedGroupFilter == spec.type)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val useTwoColumns = maxWidth >= 920.dp
        val horizontalPad = if (isCompactLandscape) 14.dp else if (maxWidth >= 700.dp) 22.dp else 16.dp
        val effectiveContentWidth = maxWidth - (horizontalPad * 2)
        val targetPosterWidth = if (isCompactLandscape) 114.dp else if (maxWidth >= 700.dp) 142.dp else 112.dp
        val posterCols = ((effectiveContentWidth + 12.dp) / (targetPosterWidth + 12.dp))
            .toInt()
            .coerceIn(3, 7)

        Column(modifier = Modifier.fillMaxSize()) {
            TiviMateTopHeaderBar(
                title = stringResource(R.string.favorites_title),
                subtitle = "${baseTabItems.size} içerik",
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
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 12.dp),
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
                        val seriesLabel = stringResource(R.string.nav_series)
                        val moviesLabel = stringResource(R.string.nav_movies)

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
                        onPrimaryClick = {
                            selectedGroupRaw = null
                        },
                    )
                }
            } else {
                visibleGroups.forEachIndexed { groupIdx, group ->
                    item(key = "group_header_${selectedTab}_${group.type.raw}") {
                        FavoritesGroupHeader(
                            type = group.type,
                            icon = group.icon,
                            title = stringResource(group.titleRes),
                            count = group.items.size,
                            modifier = Modifier.padding(top = if (groupIdx == 0) 2.dp else 10.dp),
                        )
                    }

                    val usePosterCards = selectedTab == 0 &&
                        (group.type == StreamContentType.SERIES || group.type == StreamContentType.VOD)

                    if (usePosterCards) {
                        favoritePosterGridItems(
                            tab = selectedTab,
                            groupType = group.type,
                            itemsList = group.items,
                            cols = posterCols,
                            onPlayChannel = onPlayChannel,
                            onToggleFavorite = onToggleFavorite,
                        )
                    } else {
                        favoriteChannelCardItems(
                            tab = selectedTab,
                            groupType = group.type,
                            itemsList = group.items,
                            useTwoColumns = useTwoColumns,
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
            rowItems.forEach { channel ->
                PosterMediaCard(
                    channel = channel,
                    onClick = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) },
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
                rowItems.forEach { channel ->
                    ChannelCard(
                        channel = channel,
                        onPlay = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        modifier = Modifier.weight(1f),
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
            .height(44.dp)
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
                fontWeight = if (isFocused || selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
        )
        if (selected && !isFocused) {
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
            .heightIn(min = 42.dp)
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
private fun FavoritesGroupHeader(
    type: StreamContentType,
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
