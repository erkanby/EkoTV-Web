package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import com.example.ui.components.TopPlaylistsButton
import com.example.ui.components.TopProfileAvatarButton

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
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedGroupFilter = selectedGroupRaw?.let { StreamContentType.fromRaw(it) }
    val allChannels = (channelsState as? UiState.Success)?.data.orEmpty()

    val baseTabItems = remember(allChannels, selectedTab, liveArchiveDays) {
        val base = if (selectedTab == 0) {
            allChannels.filter { it.favorite }
        } else {
            allChannels.filter { it.lastPlayedAt != null }
                .sortedByDescending { it.lastPlayedAt?.toDate()?.time ?: 0L }
        }
        base.map { ch ->
            val days = liveArchiveDays[ch.streamUrl]
            if (days != null) {
                ch.copy(tvArchive = true, tvArchiveDuration = maxOf(ch.tvArchiveDuration, days))
            } else {
                ch
            }
        }
    }

    val searchFilteredItems = remember(baseTabItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            baseTabItems
        } else {
            baseTabItems.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.groupName.contains(q, ignoreCase = true)
            }
        }
    }

    val groupedByType = remember(searchFilteredItems, liveStreamUrls) {
        val live = mutableListOf<ChannelItem>()
        val series = mutableListOf<ChannelItem>()
        val movies = mutableListOf<ChannelItem>()
        searchFilteredItems.forEach { ch ->
            when (classifyFavoriteGroup(ch, liveStreamUrls)) {
                StreamContentType.LIVE -> live.add(ch)
                StreamContentType.SERIES -> series.add(ch)
                StreamContentType.VOD -> movies.add(ch)
            }
        }
        Triple(live.toList(), series.toList(), movies.toList())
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
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val useTwoColumns = maxWidth >= 700.dp || isCompactLandscape
        val posterCols = if (maxWidth >= 960.dp) 4 else if (useTwoColumns) 3 else 2
        val maxContentWidth = if (useTwoColumns) 1180.dp else 840.dp
        val horizontalPad = if (isCompactLandscape) 12.dp else if (useTwoColumns) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = if (isCompactLandscape) 8.dp else 16.dp,
                bottom = if (isCompactLandscape) 24.dp else 104.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 12.dp),
        ) {
            item(key = "title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.favorites_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TopPlaylistsButton(onClick = onOpenPlaylists)
                        TopProfileAvatarButton(
                            displayName = userDisplayName,
                            photoUrl = userPhotoUrl,
                            onClick = onOpenProfile,
                        )
                    }
                }
            }

            item(key = "segmented") {
                val tabs = listOf(
                    stringResource(R.string.tab_favorites),
                    stringResource(R.string.tab_history),
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (baseTabItems.isNotEmpty()) {
                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.search_channels_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Aramayı temizle",
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorites_search_input"),
                    )
                }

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
                            FilterChip(
                                selected = selectedGroupFilter == null,
                                onClick = { selectedGroupRaw = null },
                                label = { Text("$allLabel (${searchFilteredItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("fav_filter_all"),
                            )
                        }
                        item(key = "chip_live") {
                            FilterChip(
                                selected = selectedGroupFilter == StreamContentType.LIVE,
                                onClick = {
                                    selectedGroupRaw = if (selectedGroupFilter == StreamContentType.LIVE) {
                                        null
                                    } else {
                                        StreamContentType.LIVE.raw
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LiveTv,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("$liveLabel (${liveItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("fav_filter_live"),
                            )
                        }
                        item(key = "chip_series") {
                            FilterChip(
                                selected = selectedGroupFilter == StreamContentType.SERIES,
                                onClick = {
                                    selectedGroupRaw = if (selectedGroupFilter == StreamContentType.SERIES) {
                                        null
                                    } else {
                                        StreamContentType.SERIES.raw
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Tv,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("$seriesLabel (${seriesItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                                modifier = Modifier.testTag("fav_filter_series"),
                            )
                        }
                        item(key = "chip_movies") {
                            FilterChip(
                                selected = selectedGroupFilter == StreamContentType.VOD,
                                onClick = {
                                    selectedGroupRaw = if (selectedGroupFilter == StreamContentType.VOD) {
                                        null
                                    } else {
                                        StreamContentType.VOD.raw
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Movie,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("$moviesLabel (${movieItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ),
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
                        primaryButtonLabel = if (selectedGroupFilter != null || searchQuery.isNotBlank()) {
                            stringResource(R.string.favorites_show_all_action)
                        } else null,
                        onPrimaryClick = {
                            selectedGroupRaw = null
                            searchQuery = ""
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
private fun FavoritesGroupHeader(
    type: StreamContentType,
    icon: ImageVector,
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val badgeBg: Color
    val badgeTint: Color
    when (type) {
        StreamContentType.LIVE -> {
            badgeBg = MaterialTheme.colorScheme.primaryContainer
            badgeTint = MaterialTheme.colorScheme.onPrimaryContainer
        }
        StreamContentType.SERIES -> {
            badgeBg = MaterialTheme.colorScheme.secondaryContainer
            badgeTint = MaterialTheme.colorScheme.onSecondaryContainer
        }
        StreamContentType.VOD -> {
            badgeBg = MaterialTheme.colorScheme.tertiaryContainer
            badgeTint = MaterialTheme.colorScheme.onTertiaryContainer
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(10.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.25f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = "$count içerik",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
