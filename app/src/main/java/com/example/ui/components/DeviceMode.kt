package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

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
 * Luminous glassmorphic focus ring for TV remote & keyboard navigation.
 * Combines a subtle elevation lift, ambient spotlight halo, top specular sheen,
 * and a multi-stop pearl-to-accent bevel gradient border instead of a flat single-color line.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(18.dp),
    focusedScale: Float = 1.028f,
    focusColor: Color? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val accent = focusColor ?: MaterialTheme.colorScheme.secondary

    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "tv_focus_progress",
    )

    val borderBrush = remember(accent, primary) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                accent.copy(alpha = 0.92f),
                primary.copy(alpha = 0.88f),
                Color.White.copy(alpha = 0.72f),
            )
        )
    }

    val sheenBrush = remember(accent) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.16f),
            0.38f to accent.copy(alpha = 0.05f),
            1f to Color.Transparent,
        )
    }

    this
        .zIndex(if (isFocused) 2f else 0f)
        .onFocusChanged { state ->
            val next = state.isFocused || state.hasFocus
            if (isFocused != next) {
                isFocused = next
            }
        }
        .then(
            if (focusProgress > 0.01f) {
                val scale = 1f + (focusedScale - 1f) * focusProgress
                Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = (12f * focusProgress).dp,
                        shape = shape,
                        ambientColor = accent.copy(alpha = 0.65f),
                        spotColor = primary.copy(alpha = 0.55f),
                    )
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = sheenBrush, alpha = focusProgress)
                    }
                    .border(
                        width = (1.8f + 0.4f * focusProgress).dp,
                        brush = borderBrush,
                        shape = shape,
                    )
            } else {
                Modifier
            }
        )
}

/**
 * Shared luminous bevel border brush for custom focus-aware rows (e.g. categories & player drawer).
 */
@Composable
fun rememberLuminousFocusBrush(
    accent: Color = MaterialTheme.colorScheme.secondary,
    primary: Color = MaterialTheme.colorScheme.primary,
): Brush = remember(accent, primary) {
    Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.95f),
            accent.copy(alpha = 0.88f),
            primary.copy(alpha = 0.84f),
            Color.White.copy(alpha = 0.65f),
        )
    )
}
