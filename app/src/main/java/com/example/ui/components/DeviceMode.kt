package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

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
 * Clean, understated soft-white TV focus outline.
 * Keeps the modifier chain 100% structurally invariant across focus changes so Compose never
 * detaches/recreates the FocusTargetNode or triggers bounce scrolls during D-pad navigation.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(18.dp),
    @Suppress("UNUSED_PARAMETER") focusedScale: Float = 1.0f,
    focusColor: Color? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val strokeColor = focusColor ?: Color(0xFFF3F6FC)

    this
        .onFocusChanged { state ->
            val next = state.isFocused || state.hasFocus
            if (isFocused != next) {
                isFocused = next
            }
        }
        .drawWithContent {
            drawContent()
            if (isFocused) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = strokeColor,
                    style = Stroke(width = 2.dp.toPx()),
                )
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
