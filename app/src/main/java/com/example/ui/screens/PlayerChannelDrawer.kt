package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.SteadyListBringIntoViewSpec
import com.example.ui.state.PlayerLiveCategory
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMateRowBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

private const val DRAWER_CATEGORY_SETTLE_DELAY_MS = 450L

private enum class DrawerFocusPane {
    CHANNELS,
    CATEGORIES,
}

@OptIn(ExperimentalFoundationApi::class)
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
    var categoriesExpanded by remember { mutableStateOf(false) }
    var focusedPane by remember { mutableStateOf(DrawerFocusPane.CHANNELS) }
    var focusRequestTick by remember { mutableIntStateOf(0) }
    var browsedCategory by remember { mutableStateOf<PlayerLiveCategory?>(null) }
    var focusedCategory by remember { mutableStateOf<PlayerLiveCategory?>(null) }

    LaunchedEffect(visible) {
        if (visible) {
            categoriesExpanded = false
            focusedPane = DrawerFocusPane.CHANNELS
            browsedCategory = null
            focusedCategory = null
            focusRequestTick++
        }
    }

    val hasMultipleCategories = categories.size > 1

    BackHandler(enabled = visible && categoriesExpanded) {
        categoriesExpanded = false
        focusedPane = DrawerFocusPane.CHANNELS
        focusRequestTick++
    }

    val displayedChannels = remember(browsedCategory, channels) {
        val cat = browsedCategory
        if (cat != null) {
            onLoadCategoryChannels(cat.id).ifEmpty { channels }
        } else {
            channels
        }
    }

    val activeCategoryId = browsedCategory?.id ?: currentChannel.categoryId
    val activeCategoryTitle = browsedCategory?.name
        ?: currentChannel.groupName.ifBlank { stringResource(R.string.channel_drawer_title) }

    val highlightedCategoryId = focusedCategory?.id ?: activeCategoryId
    val highlightedCategoryTitle = focusedCategory?.name ?: activeCategoryTitle

    val activeCategoryIdx = remember(highlightedCategoryId, highlightedCategoryTitle, categories) {
        categories.indexOfFirst { cat ->
            (highlightedCategoryId.isNotBlank() && cat.id == highlightedCategoryId) ||
                (highlightedCategoryTitle.isNotBlank() && cat.name.equals(highlightedCategoryTitle, ignoreCase = true))
        }.let { if (it >= 0) it else 0 }
    }

    // Gentle alpha fade when previewing another category (zero vertical bounce)
    var lastPreviewKey by remember { mutableStateOf("$activeCategoryId::$activeCategoryTitle") }
    val previewAlpha = remember { Animatable(1f) }
    LaunchedEffect(activeCategoryId, activeCategoryTitle) {
        val key = "$activeCategoryId::$activeCategoryTitle"
        if (visible && categoriesExpanded && key != lastPreviewKey) {
            lastPreviewKey = key
            previewAlpha.snapTo(0.75f)
            previewAlpha.animateTo(1f, tween(115, easing = FastOutSlowInEasing))
        } else {
            lastPreviewKey = key
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val showDualPane = categoriesExpanded && categories.isNotEmpty()
        val targetDrawerWidth = if (isLandscape) {
            if (showDualPane) {
                (maxWidth * 0.48f).coerceIn(404.dp, 456.dp)
            } else {
                (maxWidth * 0.27f).coerceIn(224.dp, 254.dp)
            }
        } else {
            if (showDualPane) {
                (maxWidth * 0.92f).coerceAtMost(420.dp)
            } else {
                (maxWidth * 0.72f).coerceIn(236.dp, 286.dp)
            }
        }
        val animatedDrawerWidth by animateDpAsState(
            targetValue = targetDrawerWidth,
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            label = "drawer_width",
        )
        val categoriesColumnWidth = if (isLandscape) {
            (animatedDrawerWidth * 0.44f).coerceIn(178.dp, 204.dp)
        } else {
            (animatedDrawerWidth * 0.44f).coerceIn(138.dp, 182.dp)
        }

        // Ambient scrim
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
                            0.55f to Color.Black.copy(alpha = 0.26f),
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

        // Slim 1-pane Channels -> Smoothly expanding 2-pane Categories + Channels overlay
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(130)),
            exit = slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(animatedDrawerWidth),
        ) {
            val drawerBgTop = Color(0xF00B1119)
            val drawerBgBottom = Color(0xF5111924)
            val drawerShape = RoundedCornerShape(0.dp)

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("player_channel_drawer"),
                color = drawerBgTop,
                border = BorderStroke(1.dp, TiviMateDivider),
                shape = drawerShape,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(drawerBgTop, drawerBgBottom))),
                ) {
                    // LEFT PANE (Stage 2): Categories column slides in alongside Channels
                    AnimatedVisibility(
                        visible = showDualPane,
                        enter = expandHorizontally(tween(190, easing = FastOutSlowInEasing)) + fadeIn(tween(140)),
                        exit = shrinkHorizontally(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(100)),
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            PlayerDrawerCategoriesColumn(
                                active = visible && showDualPane && focusedPane == DrawerFocusPane.CATEGORIES,
                                focusTick = focusRequestTick,
                                categories = categories,
                                activeCatIndex = activeCategoryIdx,
                                fadeColor = drawerBgTop,
                                onCategoryFocused = { focusedCat ->
                                    if (focusedCategory?.id != focusedCat.id) {
                                        focusedCategory = focusedCat
                                    }
                                },
                                onCategorySettled = { settledCat ->
                                    if (browsedCategory?.id != settledCat.id) {
                                        browsedCategory = settledCat
                                    }
                                },
                                onEnterCategoryChannels = { selectedCat ->
                                    focusedCategory = selectedCat
                                    browsedCategory = selectedCat
                                    focusedPane = DrawerFocusPane.CHANNELS
                                    focusRequestTick++
                                },
                                modifier = Modifier
                                    .width(categoriesColumnWidth)
                                    .fillMaxHeight(),
                            )

                            VerticalDivider(
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.09f),
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }
                    }

                    // RIGHT PANE (Stage 1 & Stage 2): Slim Channels Column
                    PlayerDrawerChannelsColumn(
                        active = visible && focusedPane == DrawerFocusPane.CHANNELS,
                        focusTick = focusRequestTick,
                        headerTitle = activeCategoryTitle,
                        currentChannel = currentChannel,
                        channels = displayedChannels,
                        hasCategories = hasMultipleCategories,
                        categoriesExpanded = showDualPane,
                        fadeColor = drawerBgTop,
                        listAlpha = previewAlpha.value,
                        onOpenCategories = {
                            if (categories.isNotEmpty()) {
                                categoriesExpanded = true
                                focusedPane = DrawerFocusPane.CATEGORIES
                                focusRequestTick++
                            }
                        },
                        onSelectChannel = onSelectChannel,
                        onClose = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerDrawerChannelsColumn(
    active: Boolean,
    focusTick: Int,
    headerTitle: String,
    currentChannel: ChannelItem,
    channels: List<ChannelItem>,
    hasCategories: Boolean,
    categoriesExpanded: Boolean,
    fadeColor: Color,
    listAlpha: Float,
    onOpenCategories: () -> Unit,
    onSelectChannel: (ChannelItem) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val rowRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val activeIndex = remember(currentChannel.id, currentChannel.streamUrl, channels) {
        channels.indexOfFirst {
            it.id == currentChannel.id || it.streamUrl == currentChannel.streamUrl
        }.let { if (it >= 0) it else 0 }
    }

    LaunchedEffect(headerTitle, channels.size) {
        if (channels.isNotEmpty()) {
            listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LaunchedEffect(active, focusTick, channels.size) {
        if (!active || channels.isEmpty()) return@LaunchedEffect
        listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
        delay(75L)
        rowRequesters[activeIndex]?.let { req ->
            runCatching { req.requestFocus() }
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${channels.size} kanal",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                    if (hasCategories && !categoriesExpanded) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenCategories)
                                .testTag("drawer_open_categories_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = stringResource(R.string.channel_drawer_back_to_categories),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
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
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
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
                CompositionLocalProvider(
                    LocalOverscrollFactory provides null,
                    LocalBringIntoViewSpec provides SteadyListBringIntoViewSpec,
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = listAlpha }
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(
                            items = channels,
                            key = { index, item -> "${item.id}_${item.streamUrl.hashCode()}_$index" },
                        ) { index, item ->
                            val isCurrent = item.id == currentChannel.id || item.streamUrl == currentChannel.streamUrl
                            val rowRequester = remember(index) { FocusRequester() }
                            DisposableEffect(index, rowRequester) {
                                rowRequesters[index] = rowRequester
                                onDispose { rowRequesters.remove(index, rowRequester) }
                            }
                            PlayerDrawerChannelRow(
                                index = index + 1,
                                channel = item,
                                isCurrent = isCurrent,
                                rowFocusRequester = rowRequester,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerDrawerCategoriesColumn(
    active: Boolean,
    focusTick: Int,
    categories: List<PlayerLiveCategory>,
    activeCatIndex: Int,
    fadeColor: Color,
    onCategoryFocused: (PlayerLiveCategory) -> Unit,
    onCategorySettled: (PlayerLiveCategory) -> Unit,
    onEnterCategoryChannels: (PlayerLiveCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val rowRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    var pendingCategory by remember { mutableStateOf<PlayerLiveCategory?>(null) }
    var navTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(active, pendingCategory, navTick, listState) {
        val target = pendingCategory ?: return@LaunchedEffect
        if (!active) return@LaunchedEffect
        if (listState.isScrollInProgress) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
        }
        delay(DRAWER_CATEGORY_SETTLE_DELAY_MS)
        if (listState.isScrollInProgress) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
            delay(100L)
        }
        if (pendingCategory?.id == target.id) {
            onCategorySettled(target)
        }
    }

    LaunchedEffect(active, focusTick, categories.size) {
        if (!active || categories.isEmpty()) return@LaunchedEffect
        listState.scrollToItem((activeCatIndex - 2).coerceAtLeast(0))
        delay(85L)
        rowRequesters[activeCatIndex]?.let { req ->
            runCatching { req.requestFocus() }
        }
    }

    Column(
        modifier = modifier.background(Color.Black.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = stringResource(R.string.channel_drawer_categories_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${categories.size} kategori",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                maxLines = 1,
            )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            CompositionLocalProvider(
                LocalOverscrollFactory provides null,
                LocalBringIntoViewSpec provides SteadyListBringIntoViewSpec,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(
                        items = categories,
                        key = { idx, cat -> "pcat_${cat.id}_$idx" },
                    ) { index, category ->
                        val isActive = index == activeCatIndex
                        val rowRequester = remember(index) { FocusRequester() }
                        DisposableEffect(index, rowRequester) {
                            rowRequesters[index] = rowRequester
                            onDispose { rowRequesters.remove(index, rowRequester) }
                        }
                        PlayerDrawerCategoryRow(
                            category = category,
                            isActive = isActive,
                            rowFocusRequester = rowRequester,
                            onFocused = {
                                pendingCategory = category
                                onCategoryFocused(category)
                            },
                            onVerticalNavKey = { navTick++ },
                            onEnterChannels = {
                                pendingCategory = category
                                onEnterCategoryChannels(category)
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
    rowFocusRequester: FocusRequester,
    onFocused: () -> Unit,
    onVerticalNavKey: () -> Unit,
    onEnterChannels: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        isActive -> TiviMateFocusFill
        else -> Color.Transparent
    }
    val textColor = when {
        isFocused -> TiviMateHighlightContent
        isActive -> Color.White
        else -> Color(0xFFB7C7D8)
    }
    val countColor = when {
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.72f)
        isActive -> Color(0xFF7EC4FF)
        else -> Color(0xFF6B8098)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .onFocusChanged { state ->
                val focusedNow = state.isFocused || state.hasFocus
                if (isFocused != focusedNow) {
                    isFocused = focusedNow
                }
                if (state.isFocused) {
                    onFocused()
                }
            }
            .clip(shape)
            .background(bgColor)
            .focusRequester(rowFocusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        onVerticalNavKey()
                        false
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        onEnterChannels()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> true
                    else -> false
                }
            }
            .clickable(onClick = onEnterChannels)
            .padding(end = 10.dp, top = 8.dp, bottom = 8.dp)
            .testTag("drawer_category_${category.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(if (isActive && !isFocused) 18.dp else 0.dp)
                .background(TiviMateFocusAccent),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = category.count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontFeatureSettings = "tnum",
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = countColor,
        )
    }
}

@Composable
private fun PlayerDrawerChannelRow(
    index: Int,
    channel: ChannelItem,
    isCurrent: Boolean,
    rowFocusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        isCurrent -> TiviMateFocusFill
        else -> Color.Transparent
    }
    val titleColor = when {
        isFocused -> TiviMateHighlightContent
        isCurrent -> Color.White
        else -> Color(0xFFE2ECF6)
    }
    val numColor = when {
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.72f)
        isCurrent -> Color(0xFF7EC4FF)
        else -> Color(0xFF6B8098)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
            .clip(shape)
            .background(bgColor)
            .focusRequester(rowFocusRequester)
            .clickable(onClick = onClick)
            .testTag("drawer_channel_${channel.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (isCurrent && !isFocused) 22.dp else 0.dp)
                    .background(TiviMateFocusAccent),
            )
            Spacer(Modifier.width(6.dp))

            Text(
                text = "$index",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum",
                    fontWeight = if (isCurrent || isFocused) FontWeight.Bold else FontWeight.Normal,
                ),
                color = numColor,
                modifier = Modifier.width(26.dp),
            )

            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isFocused) Color(0xFF162230) else TiviMateRowBg),
                contentAlignment = Alignment.Center,
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (channel.parsedType == StreamContentType.VOD) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Spacer(Modifier.width(9.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isCurrent || isFocused) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCurrent) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.dp)
                            .background(TiviMateFocusAccent),
                    )
                }
            }

            if (channel.tvArchive) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else TiviMateFocusAccent,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
            }

            if (isCurrent) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        if (!isFocused) {
            HorizontalDivider(
                color = TiviMateDivider.copy(alpha = 0.45f),
                thickness = 0.6.dp,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}
