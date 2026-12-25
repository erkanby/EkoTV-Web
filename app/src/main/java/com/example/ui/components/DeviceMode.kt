package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
 * Adds a crisp, zero-lag focus ring for D-pad / TV remote and keyboard navigation.
 * Avoids spring animations and graphicsLayer allocations on every card so scrolling
 * and rapid D-pad navigation stay instantaneous on low-end Android TV hardware.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(18.dp),
    @Suppress("UNUSED_PARAMETER") focusedScale: Float = 1.025f,
    focusColor: Color? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val resolvedColor = focusColor ?: MaterialTheme.colorScheme.secondary

    this
        .onFocusChanged { state ->
            val next = state.isFocused || state.hasFocus
            if (isFocused != next) {
                isFocused = next
            }
        }
        .then(
            if (isFocused) {
                Modifier.border(2.5.dp, resolvedColor, shape)
            } else {
                Modifier
            }
        )
}
