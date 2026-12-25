package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelItem
import com.example.data.StreamContentType
import com.example.ui.components.tvFocusHighlight

@Composable
internal fun PlayerLeftChannelEdgeButton(
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp, topStart = 8.dp, bottomStart = 8.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("player_left_channels_button"),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier
                .height(if (compact) 40.dp else 48.dp)
                .clip(shape)
                .indication(interactionSource, ripple(bounded = true, color = Color.White)),
            shape = shape,
            color = if (isFocused) MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f) else GlassSurfaceDark,
            border = BorderStroke(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) MaterialTheme.colorScheme.secondary else GlassBorderLight,
            ),
        ) {
            Row(
                modifier = Modifier.padding(
                    start = if (compact) 6.dp else 9.dp,
                    end = if (compact) 4.dp else 6.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = stringResource(R.string.cd_channel_list),
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 17.dp else 20.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                )
            }
        }
    }
}

@Composable
internal fun PlayerCategoryChannelDrawerOverlay(
    visible: Boolean,
    currentChannel: ChannelItem,
    channels: List<ChannelItem>,
    isLandscape: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Scrim behind drawer
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        // Slide-in Left Glass Channel List Drawer
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(200)) { -it } + fadeIn(tween(150)),
            exit = slideOutHorizontally(tween(180)) { -it } + fadeOut(tween(130)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(if (isLandscape) 0.42f else 0.78f)
                .widthIn(min = 256.dp, max = 350.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("player_channel_drawer"),
                color = Color(0xFF0A0E17).copy(alpha = 0.94f),
                border = BorderStroke(1.dp, GlassBorderLight),
                shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
            ) {
                PlayerCategoryChannelDrawerContent(
                    currentChannel = currentChannel,
                    channels = channels,
                    onSelectChannel = onSelectChannel,
                    onClose = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun PlayerCategoryChannelDrawerContent(
    currentChannel: ChannelItem,
    channels: List<ChannelItem>,
    onSelectChannel: (ChannelItem) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filteredChannels = remember(channels, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) channels
        else channels.filter { it.title.contains(trimmed, ignoreCase = true) }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(currentChannel.streamUrl, channels.size) {
        if (query.isBlank()) {
            val activeIndex = channels.indexOfFirst {
                it.id == currentChannel.id || it.streamUrl == currentChannel.streamUrl
            }
            if (activeIndex >= 0) {
                listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
            }
        }
    }

    val headerTitle = currentChannel.groupName.ifBlank {
        stringResource(R.string.channel_drawer_title)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Drawer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${filteredChannels.size} kanal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f),
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("player_channel_drawer_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_player),
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Compact search bar when category has many channels
        if (channels.size > 12) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.channel_drawer_search_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.45f),
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_channel_drawer_search"),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        if (filteredChannels.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.channel_drawer_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(
                    items = filteredChannels,
                    key = { index, item -> "${item.id}_${item.streamUrl.hashCode()}_$index" },
                ) { index, item ->
                    val isCurrent = item.id == currentChannel.id || item.streamUrl == currentChannel.streamUrl
                    PlayerDrawerChannelRow(
                        index = index + 1,
                        channel = item,
                        isCurrent = isCurrent,
                        onClick = { onSelectChannel(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerDrawerChannelRow(
    index: Int,
    channel: ChannelItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .tvFocusHighlight(shape = shape)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("drawer_channel_${channel.id}"),
        shape = shape,
        color = if (isCurrent) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.04f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.07f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$index",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum",
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.width(22.dp),
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (channel.logoUrl.isNotBlank()) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = if (channel.parsedType == StreamContentType.VOD) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (channel.tvArchive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = stringResource(R.string.catchup_badge_short),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (isCurrent) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
