package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelItem
import com.example.data.StreamContentType
import com.example.ui.state.PlayerLiveCategory
import kotlinx.coroutines.delay

@Composable
internal fun PlayerCategoryChannelDrawerOverlay(
    visible: Boolean,
    currentChannel: ChannelItem,
    channels: List<ChannelItem>,
    categories: List<PlayerLiveCategory>,
    onLoadCategoryChannels: (String) -> List<ChannelItem>,
    isLandscape: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showingCategories by remember { mutableStateOf(false) }
    var browsedCategory by remember { mutableStateOf<PlayerLiveCategory?>(null) }

    LaunchedEffect(visible) {
        if (visible) {
            showingCategories = false
            browsedCategory = null
        }
    }

    BackHandler(enabled = visible && showingCategories) {
        showingCategories = false
    }

    val displayedChannels = remember(browsedCategory, channels) {
        val cat = browsedCategory
        if (cat != null) {
            onLoadCategoryChannels(cat.id).ifEmpty { channels }
        } else {
            channels
        }
    }

    val activeCategoryTitle = browsedCategory?.name
        ?: currentChannel.groupName.ifBlank { stringResource(R.string.channel_drawer_title) }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(130)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 0.62f),
                            0.55f to Color.Black.copy(alpha = 0.34f),
                            1f to Color.Transparent,
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(190)) { -it } + fadeIn(tween(140)),
            exit = slideOutHorizontally(tween(170)) { -it } + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(if (isLandscape) 0.40f else 0.80f)
                .widthIn(min = 276.dp, max = 370.dp),
        ) {
            val drawerBgTop = Color(0xF50A0E17)
            val drawerBgBottom = Color(0xF20E1422)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("player_channel_drawer"),
                color = drawerBgTop,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(drawerBgTop, drawerBgBottom))),
                ) {
                    if (showingCategories && categories.isNotEmpty()) {
                        PlayerDrawerCategoriesPane(
                            visible = visible && showingCategories,
                            categories = categories,
                            activeCategoryId = browsedCategory?.id ?: currentChannel.categoryId,
                            activeCategoryName = browsedCategory?.name ?: currentChannel.groupName,
                            fadeColor = drawerBgTop,
                            onSelectCategory = { selectedCat ->
                                browsedCategory = selectedCat
                                showingCategories = false
                            },
                            onBackToChannels = { showingCategories = false },
                            onClose = onDismiss,
                        )
                    } else {
                        PlayerDrawerChannelsPane(
                            visible = visible && !showingCategories,
                            headerTitle = activeCategoryTitle,
                            currentChannel = currentChannel,
                            channels = displayedChannels,
                            hasCategories = categories.size > 1,
                            fadeColor = drawerBgTop,
                            onOpenCategories = {
                                if (categories.isNotEmpty()) {
                                    showingCategories = true
                                }
                            },
                            onSelectChannel = onSelectChannel,
                            onClose = onDismiss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerDrawerChannelsPane(
    visible: Boolean,
    headerTitle: String,
    currentChannel: ChannelItem,
    channels: List<ChannelItem>,
    hasCategories: Boolean,
    fadeColor: Color,
    onOpenCategories: () -> Unit,
    onSelectChannel: (ChannelItem) -> Unit,
    onClose: () -> Unit,
) {
    val listState = rememberLazyListState()
    val activeRowFocusRequester = remember { FocusRequester() }
    val activeIndex = remember(currentChannel.id, currentChannel.streamUrl, channels) {
        channels.indexOfFirst {
            it.id == currentChannel.id || it.streamUrl == currentChannel.streamUrl
        }.let { if (it >= 0) it else 0 }
    }

    LaunchedEffect(visible, headerTitle, channels.size) {
        if (!visible || channels.isEmpty()) return@LaunchedEffect
        listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
        delay(80L)
        runCatching { activeRowFocusRequester.requestFocus() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sleek Broadcast Drawer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${channels.size} kanal",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                    if (hasCategories) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenCategories)
                                .testTag("drawer_open_categories_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.channel_drawer_back_to_categories),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("player_channel_drawer_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_player),
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.09f))

        if (channels.isEmpty()) {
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                CompositionLocalProvider(LocalOverscrollFactory provides null) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                        if (hasCategories) {
                                            onOpenCategories()
                                        }
                                        true
                                    }
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                        onClose()
                                        true
                                    }
                                    else -> false
                                }
                            },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        itemsIndexed(
                            items = channels,
                            key = { index, item -> "${item.id}_${item.streamUrl.hashCode()}_$index" },
                        ) { index, item ->
                            val isCurrent = item.id == currentChannel.id || item.streamUrl == currentChannel.streamUrl
                            PlayerDrawerChannelRow(
                                index = index + 1,
                                channel = item,
                                isCurrent = isCurrent,
                                rowFocusRequester = if (index == activeIndex) activeRowFocusRequester else null,
                                onClick = { onSelectChannel(item) },
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(fadeColor, Color.Transparent))),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, fadeColor))),
                )
            }
        }
    }
}

@Composable
private fun PlayerDrawerCategoriesPane(
    visible: Boolean,
    categories: List<PlayerLiveCategory>,
    activeCategoryId: String,
    activeCategoryName: String,
    fadeColor: Color,
    onSelectCategory: (PlayerLiveCategory) -> Unit,
    onBackToChannels: () -> Unit,
    onClose: () -> Unit,
) {
    val listState = rememberLazyListState()
    val activeCatFocusRequester = remember { FocusRequester() }
    val activeCatIndex = remember(activeCategoryId, activeCategoryName, categories) {
        categories.indexOfFirst { cat ->
            (activeCategoryId.isNotBlank() && cat.id == activeCategoryId) ||
                (activeCategoryName.isNotBlank() && cat.name.equals(activeCategoryName, ignoreCase = true))
        }.let { if (it >= 0) it else 0 }
    }

    LaunchedEffect(visible, categories.size) {
        if (!visible || categories.isEmpty()) return@LaunchedEffect
        listState.scrollToItem((activeCatIndex - 2).coerceAtLeast(0))
        delay(80L)
        runCatching { activeCatFocusRequester.requestFocus() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.channel_drawer_categories_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${categories.size} kategori  •  ▶ Kanallar",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("player_category_drawer_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_player),
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.09f))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    itemsIndexed(
                        items = categories,
                        key = { idx, cat -> "pcat_${cat.id}_$idx" },
                    ) { index, category ->
                        val isActive = index == activeCatIndex
                        PlayerDrawerCategoryRow(
                            category = category,
                            isActive = isActive,
                            rowFocusRequester = if (isActive) activeCatFocusRequester else null,
                            onSelect = { onSelectCategory(category) },
                            onBackToChannels = onBackToChannels,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(fadeColor, Color.Transparent))),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, fadeColor))),
            )
        }
    }
}

@Composable
private fun PlayerDrawerCategoryRow(
    category: PlayerLiveCategory,
    isActive: Boolean,
    rowFocusRequester: FocusRequester?,
    onSelect: () -> Unit,
    onBackToChannels: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
            .clip(shape)
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        onSelect()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> true
                    else -> false
                }
            }
            .clickable(onClick = onSelect)
            .testTag("drawer_category_${category.id}"),
        shape = shape,
        color = when {
            isFocused -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
            isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        border = BorderStroke(
            width = if (isFocused) 1.75.dp else 1.dp,
            color = when {
                isFocused -> MaterialTheme.colorScheme.secondary
                isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                else -> Color.White.copy(alpha = 0.07f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            isFocused -> MaterialTheme.colorScheme.secondary
                            isActive -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        }
                    ),
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isActive || isFocused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isActive || isFocused) Color.White else Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isFocused) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
            ) {
                Text(
                    text = category.count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (isFocused) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isFocused) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PlayerDrawerChannelRow(
    index: Int,
    channel: ChannelItem,
    isCurrent: Boolean,
    rowFocusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
            .clip(shape)
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .clickable(onClick = onClick)
            .testTag("drawer_channel_${channel.id}"),
        shape = shape,
        color = when {
            isFocused -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
            isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        border = BorderStroke(
            width = if (isFocused) 1.75.dp else 1.dp,
            color = when {
                isFocused -> MaterialTheme.colorScheme.secondary
                isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
                else -> Color.White.copy(alpha = 0.07f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            isFocused -> MaterialTheme.colorScheme.secondary
                            isCurrent -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        }
                    ),
            )

            Text(
                text = "$index",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontFeatureSettings = "tnum",
                    fontWeight = if (isCurrent || isFocused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = when {
                    isFocused -> MaterialTheme.colorScheme.secondary
                    isCurrent -> MaterialTheme.colorScheme.primary
                    else -> Color.White.copy(alpha = 0.45f)
                },
                modifier = Modifier.width(24.dp),
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.48f),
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
                        fontWeight = if (isCurrent || isFocused) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isCurrent || isFocused) Color.White else Color.White.copy(alpha = 0.90f),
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
