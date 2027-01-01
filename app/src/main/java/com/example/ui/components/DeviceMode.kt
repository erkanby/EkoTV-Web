package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.view.KeyEvent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.data.ChannelItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Root-level CompositionLocal that opens the TV & Touch "Favorilere Ekle / Favorilerden Çıkar"
 * action dialog when the user long-presses any channel or poster card.
 */
val LocalFavoriteMenuRequester = staticCompositionLocalOf<((ChannelItem) -> Unit)?> { null }

/**
 * Root-level CompositionLocal holding the FocusRequester of the currently active left
 * NavigationRail tab so pressing D-pad Left from category lists reliably returns to the main menu.
 */
val LocalNavigationRailFocusRequester = staticCompositionLocalOf<FocusRequester?> { null }

/**
 * Lightweight bridge allowing the overlay TiviMate sidebar to transfer D-pad Right or selection
 * focus instantaneously (0ms, zero relayout) straight onto the active screen's primary focus target
 * (such as the currently selected category row in Live TV, Movies, Series, or Favoriler).
 */
class SidebarFocusBridge {
    var ownerKey: String = ""
    var requestPrimaryContentFocus: (() -> Boolean)? = null
}

val LocalSidebarFocusBridge = staticCompositionLocalOf<SidebarFocusBridge?> { null }

object DeviceFormFactor {
    fun isTelevision(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
}

@Composable
fun rememberIsTelevision(): Boolean {
    val context = LocalContext.current
    return remember(context) { DeviceFormFactor.isTelevision(context) }
}

/**
 * Reliable click + long-press modifier for BOTH touch screens AND Android TV remotes.
 * Compose's built-in `combinedClickable` does not reliably fire `onLongClick` for hardware
 * `KEYCODE_DPAD_CENTER` / `KEYCODE_ENTER` holds on TV remotes; this modifier handles select-key
 * holds (>= 430ms) and `KEYCODE_MENU` directly via `onPreviewKeyEvent` while swallowing repeats
 * and the trailing `KeyUp` so long-press menus open cleanly and never auto-dismiss.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvAwareClickable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier = composed {
    if (onLongClick == null) {
        return@composed this.clickable(onClick = onClick)
    }

    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val stateHolder = remember {
        object {
            var keyDownActive: Boolean = false
            var longPressTriggered: Boolean = false
            var longPressJob: Job? = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stateHolder.longPressJob?.cancel()
            stateHolder.longPressJob = null
            stateHolder.keyDownActive = false
            stateHolder.longPressTriggered = false
        }
    }

    this
        .onFocusChanged { state ->
            if (!state.isFocused && !state.hasFocus) {
                stateHolder.longPressJob?.cancel()
                stateHolder.longPressJob = null
                stateHolder.keyDownActive = false
                stateHolder.longPressTriggered = false
            }
        }
        .onPreviewKeyEvent { event ->
            val keyCode = event.nativeKeyEvent.keyCode
            val isSelectKey = keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                keyCode == KeyEvent.KEYCODE_BUTTON_A
            val isMenuKey = keyCode == KeyEvent.KEYCODE_MENU ||
                keyCode == KeyEvent.KEYCODE_BOOKMARK

            if (isMenuKey && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                stateHolder.longPressJob?.cancel()
                stateHolder.longPressJob = null
                stateHolder.keyDownActive = false
                stateHolder.longPressTriggered = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnLongClick()
                return@onPreviewKeyEvent true
            }

            if (!isSelectKey) return@onPreviewKeyEvent false

            when (event.type) {
                KeyEventType.KeyDown -> {
                    if (!stateHolder.keyDownActive && event.nativeKeyEvent.repeatCount == 0) {
                        stateHolder.keyDownActive = true
                        stateHolder.longPressTriggered = false
                        stateHolder.longPressJob?.cancel()
                        stateHolder.longPressJob = scope.launch {
                            delay(430L)
                            if (stateHolder.keyDownActive && !stateHolder.longPressTriggered) {
                                stateHolder.longPressTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnLongClick()
                            }
                        }
                    } else if (stateHolder.keyDownActive && !stateHolder.longPressTriggered && event.nativeKeyEvent.repeatCount >= 6) {
                        stateHolder.longPressJob?.cancel()
                        stateHolder.longPressJob = null
                        stateHolder.longPressTriggered = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnLongClick()
                    }
                    true
                }

                KeyEventType.KeyUp -> {
                    stateHolder.longPressJob?.cancel()
                    stateHolder.longPressJob = null
                    if (stateHolder.keyDownActive) {
                        val wasLong = stateHolder.longPressTriggered
                        stateHolder.keyDownActive = false
                        stateHolder.longPressTriggered = false
                        if (!wasLong) {
                            latestOnClick()
                        }
                        true
                    } else {
                        false
                    }
                }

                else -> false
            }
        }
        .combinedClickable(
            onClick = { latestOnClick() },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnLongClick()
            },
        )
}

val LocalUsingSideRail = staticCompositionLocalOf { false }

/**
 * Refined, GPU-only TV focus highlight with crisp TiviMate v5.x bright icy-white focus frame.
 * Keeps the modifier chain 100% structurally invariant across focus changes so Compose never
 * detaches/recreates the FocusTargetNode or triggers bounce scrolls during D-pad navigation.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(4.dp),
    focusedScale: Float = 1.022f,
    focusColor: Color? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val strokeColor = focusColor ?: com.example.ui.theme.TiviMateHighlightBar
    val effectiveScale = focusedScale.coerceAtLeast(1.0f)
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing),
        label = "tv_focus_progress",
    )

    this
        .onFocusChanged { state ->
            val next = state.isFocused || state.hasFocus
            if (isFocused != next) {
                isFocused = next
            }
        }
        .graphicsLayer {
            if (effectiveScale > 1.0f) {
                val scale = 1f + (effectiveScale - 1f) * focusProgress
                scaleX = scale
                scaleY = scale
                shadowElevation = if (focusProgress > 0.01f) 8.dp.toPx() * focusProgress else 0f
                this.shape = shape
                clip = false
            }
        }
        .drawWithContent {
            drawContent()
            if (focusProgress > 0.01f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = strokeColor.copy(alpha = 0.20f * focusProgress),
                    style = Stroke(width = 4.dp.toPx()),
                )
                drawOutline(
                    outline = outline,
                    color = strokeColor.copy(alpha = 0.96f * focusProgress),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
}

/**
 * Lightweight, zero-recomposition vertical scroll edge depth effect for category and content lists.
 * Reads `listState.layoutInfo` strictly inside the GPU `graphicsLayer` render phase so rapid
 * D-pad up/down scrolling remains 60fps smooth with a subtle dimensional glide near viewport edges.
 */
fun Modifier.verticalViewportEdgeEffect(
    listState: LazyListState,
    itemKey: Any,
): Modifier = this.graphicsLayer {
    val layoutInfo = listState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    var itemInfo: androidx.compose.foundation.lazy.LazyListItemInfo? = null
    for (i in 0 until visibleItems.size) {
        val candidate = visibleItems[i]
        if (candidate.key == itemKey) {
            itemInfo = candidate
            break
        }
    }
    if (itemInfo != null) {
        val viewportStart = layoutInfo.viewportStartOffset.toFloat()
        val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
        val viewportHeight = (viewportEnd - viewportStart).coerceAtLeast(1f)
        val edgeZone = (viewportHeight * 0.14f).coerceIn(42f, 128f)
        val itemCenter = itemInfo.offset + itemInfo.size * 0.5f
        val distFromTop = (itemCenter - viewportStart).coerceAtLeast(0f)
        val distFromBottom = (viewportEnd - itemCenter).coerceAtLeast(0f)
        val minEdgeDist = minOf(distFromTop, distFromBottom)
        if (minEdgeDist < edgeZone) {
            val t = (minEdgeDist / edgeZone).coerceIn(0f, 1f)
            val eased = t * (2f - t)
            val scale = 0.972f + 0.028f * eased
            scaleX = scale
            scaleY = scale
            alpha = 0.76f + 0.24f * eased
            val edgeSign = if (distFromTop < distFromBottom) 1f else -1f
            translationY = edgeSign * (1f - eased) * 4.5f
        } else {
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            translationY = 0f
        }
    }
}

/**
 * Minimal-scroll BringIntoViewSpec for TV LazyColumn / LazyRow lists.
 * Unlike Android TV's default PivotBringIntoViewSpec (which aggressively yanks rows to 30% from
 * top and can oscillate on rapid D-pad presses), this spec scrolls ONLY the exact minimal distance
 * needed to keep the focused item comfortably inside the viewport with gentle edge breathing room.
 */
@OptIn(ExperimentalFoundationApi::class)
val SteadyListBringIntoViewSpec: BringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float {
        if (containerSize <= 0f || size >= containerSize) {
            return 0f
        }
        val margin = (containerSize * 0.06f).coerceIn(14f, 40f)
        val leading = offset
        val trailing = offset + size
        return when {
            leading >= margin && trailing <= containerSize - margin -> 0f
            leading < margin -> leading - margin
            else -> trailing - (containerSize - margin)
        }
    }
}
