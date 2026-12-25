package com.example.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.ActiveCatchUpPlayback
import com.example.data.ChannelItem
import com.example.ui.components.ChannelLogo
import com.example.ui.components.rememberIsTelevision
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LivePulseRed

/**
 * Large, distraction-free built-in live TV preview docked cleanly at the top of the menu.
 * Plays continuously with hardware-accelerated PlayerView and expands to fullscreen on click/OK
 * without cluttering transport or overlay buttons.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun DockedInlineMiniPlayer(
    exoPlayer: ExoPlayer,
    channel: ChannelItem,
    activeCatchUp: ActiveCatchUpPlayback?,
    isBuffering: Boolean,
    hasError: Boolean,
    isCompactLandscape: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = rememberIsTelevision()
    val badgeLabel = when {
        activeCatchUp?.isLiveTimeshift == true -> stringResource(R.string.live_timeshift_badge)
        activeCatchUp != null -> stringResource(R.string.catchup_watching_badge)
        else -> stringResource(R.string.live_badge)
    }
    val badgeColor = if (activeCatchUp != null) MaterialTheme.colorScheme.secondary else LivePulseRed

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isTv) 8.dp else if (isCompactLandscape) 10.dp else 14.dp,
                vertical = if (isCompactLandscape) 4.dp else 8.dp,
            ),
    ) {
        val useWideShowcase = isTv || isCompactLandscape || maxWidth >= 540.dp

        if (useWideShowcase) {
            val cardHeight = when {
                isTv -> 204.dp
                isCompactLandscape -> 116.dp
                else -> 176.dp
            }
            val shape = RoundedCornerShape(if (isCompactLandscape) 16.dp else 20.dp)

            Surface(
                shape = shape,
                color = Color(0xFF0D121D),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .tvFocusHighlight(shape = shape)
                    .clip(shape)
                    .clickable(onClick = onExpand)
                    .testTag("docked_mini_player"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF090D16),
                                    Color(0xFF131B2C),
                                    Color(0xFF0E1422),
                                )
                            )
                        )
                        .padding(if (isCompactLandscape) 6.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Large crisp 16:9 hardware video stage
                    Surface(
                        shape = RoundedCornerShape(if (isCompactLandscape) 11.dp else 14.dp),
                        color = Color.Black,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(16f / 9f)
                            .testTag("mini_player_video_preview"),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            InlineLiveVideoSurface(exoPlayer = exoPlayer)
                            InlineLiveStatusPill(
                                label = badgeLabel,
                                color = badgeColor,
                                showDot = activeCatchUp == null,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                            )
                            InlineLiveFeedbackOverlay(
                                isBuffering = isBuffering,
                                hasError = hasError,
                            )
                        }
                    }

                    Spacer(Modifier.width(if (isCompactLandscape) 14.dp else 20.dp))

                    // Right: Clean editorial live broadcast info (no buttons)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor),
                            )
                            Text(
                                text = if (activeCatchUp != null) badgeLabel else "CANLI YAYIN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                            )
                        }

                        Spacer(Modifier.height(if (isCompactLandscape) 6.dp else 10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChannelLogo(
                                title = channel.title,
                                logoUrl = channel.logoUrl,
                                size = if (isCompactLandscape) 24.dp else 28.dp,
                            )
                            Text(
                                text = channel.title,
                                style = when {
                                    isTv -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    isCompactLandscape -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    else -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                },
                                color = Color.White,
                                maxLines = if (isCompactLandscape) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val detailLine = when {
                            hasError -> stringResource(R.string.mini_player_error)
                            activeCatchUp != null -> activeCatchUp.program.title
                            channel.groupName.isNotBlank() -> channel.groupName
                            else -> ""
                        }
                        if (detailLine.isNotBlank()) {
                            Spacer(Modifier.height(if (isCompactLandscape) 4.dp else 8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            ) {
                                Text(
                                    text = detailLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasError) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Portrait phone: Sleek full-width 16:9 edge-to-edge cinema live preview card (zero buttons)
            val shape = RoundedCornerShape(18.dp)
            Surface(
                shape = shape,
                color = Color.Black,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .heightIn(max = 216.dp)
                    .tvFocusHighlight(shape = shape)
                    .clip(shape)
                    .clickable(onClick = onExpand)
                    .testTag("docked_mini_player"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InlineLiveVideoSurface(exoPlayer = exoPlayer)

                    // Subtle top-left live pill
                    InlineLiveStatusPill(
                        label = badgeLabel,
                        color = badgeColor,
                        showDot = activeCatchUp == null,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    )

                    // Subtle bottom scrim with compact logo & channel name
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xD9070A10),
                                    )
                                )
                            ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChannelLogo(
                            title = channel.title,
                            logoUrl = channel.logoUrl,
                            size = 24.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = when {
                                hasError -> stringResource(R.string.mini_player_error)
                                activeCatchUp != null -> activeCatchUp.program.title
                                channel.groupName.isNotBlank() -> channel.groupName
                                else -> ""
                            }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasError) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    InlineLiveFeedbackOverlay(
                        isBuffering = isBuffering,
                        hasError = hasError,
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun InlineLiveVideoSurface(
    exoPlayer: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                isClickable = false
                isFocusable = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
            view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        },
        onRelease = { view ->
            view.player = null
        },
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
private fun InlineLiveStatusPill(
    label: String,
    color: Color,
    showDot: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xCC090D16),
        border = BorderStroke(1.dp, color.copy(alpha = 0.72f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InlineLiveFeedbackOverlay(
    isBuffering: Boolean,
    hasError: Boolean,
) {
    if (hasError) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp),
            )
        }
    } else if (isBuffering) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
