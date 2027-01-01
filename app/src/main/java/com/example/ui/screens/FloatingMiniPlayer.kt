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
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.data.EpgProgram
import com.example.data.UiState
import com.example.ui.components.ChannelLogo
import com.example.ui.components.FormatUtils
import com.example.ui.components.rememberIsTelevision
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LivePulseRed
import kotlinx.coroutines.delay

/**
 * Large, distraction-free built-in live TV showcase docked cleanly at the top of the menu,
 * paired with a stylish live EPG panel (current program, progress bar, and upcoming show).
 */
@OptIn(UnstableApi::class)
@Composable
internal fun DockedInlineMiniPlayer(
    exoPlayer: ExoPlayer,
    channel: ChannelItem,
    epgState: UiState<List<EpgProgram>>?,
    activeCatchUp: ActiveCatchUpPlayback?,
    isBuffering: Boolean,
    hasError: Boolean,
    isCompactLandscape: Boolean,
    onExpand: () -> Unit,
    videoOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (videoOnly) {
        val shape = RoundedCornerShape(10.dp)
        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color.Black)
                .tvFocusHighlight(shape = shape, focusedScale = 1.02f)
                .clickable(onClick = onExpand)
                .testTag("docked_mini_player"),
        ) {
            InlineLiveVideoSurface(exoPlayer = exoPlayer)
            InlineLiveFeedbackOverlay(
                isBuffering = isBuffering,
                hasError = hasError,
            )
        }
        return
    }

    val isTv = rememberIsTelevision()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(channel.id) {
        nowMs = System.currentTimeMillis()
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val programs = (epgState as? UiState.Success)?.data.orEmpty()
    val currentProgram = remember(programs, nowMs) {
        programs.firstOrNull { it.isCurrentlyAiring(nowMs) }
    }
    val nextProgram = remember(programs, currentProgram, nowMs) {
        val pivot = currentProgram?.stopTimestampMs?.takeIf { it > 0L } ?: nowMs
        programs.firstOrNull { it.startTimestampMs >= pivot && it.id != currentProgram?.id }
    }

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
                isTv -> 176.dp
                isCompactLandscape -> 124.dp
                else -> 186.dp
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

                    Spacer(Modifier.width(if (isCompactLandscape) 12.dp else 18.dp))

                    // Right: Channel Identity + Stylish Live EPG Panel (no buttons)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Top Channel Identity Header
                        Column(verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 3.dp else 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChannelLogo(
                                    title = channel.title,
                                    logoUrl = channel.logoUrl,
                                    size = if (isCompactLandscape) 22.dp else 28.dp,
                                )
                                Text(
                                    text = channel.title,
                                    style = when {
                                        isTv -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        isCompactLandscape -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        else -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    },
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (channel.groupName.isNotBlank() && !isCompactLandscape) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                    ) {
                                        Text(
                                            text = channel.groupName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Stylish EPG Card
                        InlineEpgGlassPanel(
                            epgState = epgState,
                            currentProgram = currentProgram,
                            nextProgram = nextProgram,
                            activeCatchUp = activeCatchUp,
                            nowMs = nowMs,
                            hasError = hasError,
                            compact = isCompactLandscape,
                            showNextProgram = !isCompactLandscape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = if (isCompactLandscape) 4.dp else 8.dp),
                        )
                    }
                }
            }
        } else {
            // Portrait phone: Unified sleek 16:9 video card + slim EPG footer strip underneath (zero buttons)
            val shape = RoundedCornerShape(18.dp)
            Surface(
                shape = shape,
                color = Color(0xFF0E131F),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusHighlight(shape = shape)
                    .clip(shape)
                    .clickable(onClick = onExpand)
                    .testTag("docked_mini_player"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .heightIn(max = 204.dp)
                            .background(Color.Black),
                    ) {
                        InlineLiveVideoSurface(exoPlayer = exoPlayer)

                        InlineLiveStatusPill(
                            label = badgeLabel,
                            color = badgeColor,
                            showDot = activeCatchUp == null,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0xD9070A10))
                                    )
                                ),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChannelLogo(
                                title = channel.title,
                                logoUrl = channel.logoUrl,
                                size = 24.dp,
                            )
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (channel.groupName.isNotBlank()) {
                                Text(
                                    text = channel.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        InlineLiveFeedbackOverlay(
                            isBuffering = isBuffering,
                            hasError = hasError,
                        )
                    }

                    // Sleek EPG Strip directly below video on portrait phone
                    InlineEpgGlassPanel(
                        epgState = epgState,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        activeCatchUp = activeCatchUp,
                        nowMs = nowMs,
                        hasError = hasError,
                        compact = true,
                        showNextProgram = true,
                        embeddedStrip = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineEpgGlassPanel(
    epgState: UiState<List<EpgProgram>>?,
    currentProgram: EpgProgram?,
    nextProgram: EpgProgram?,
    activeCatchUp: ActiveCatchUpPlayback?,
    nowMs: Long,
    hasError: Boolean,
    compact: Boolean,
    showNextProgram: Boolean,
    embeddedStrip: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val activeProgram = activeCatchUp?.program ?: currentProgram

    Surface(
        modifier = modifier,
        shape = if (embeddedStrip) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp),
        color = if (embeddedStrip) Color(0xFF0E131F) else Color.White.copy(alpha = 0.05f),
        border = if (embeddedStrip) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 7.dp else 10.dp,
                ),
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                hasError -> {
                    Text(
                        text = stringResource(R.string.mini_player_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                activeProgram != null -> {
                    val hasRange = activeProgram.startTimestampMs > 0L && activeProgram.stopTimestampMs > activeProgram.startTimestampMs
                    val timeRange = if (hasRange) {
                        "${FormatUtils.formatEpgTime(activeProgram.startTimestampMs)} – ${FormatUtils.formatEpgTime(activeProgram.stopTimestampMs)}"
                    } else ""
                    val progress = if (hasRange && activeCatchUp == null) {
                        ((nowMs - activeProgram.startTimestampMs).toFloat() /
                            (activeProgram.stopTimestampMs - activeProgram.startTimestampMs).toFloat())
                            .coerceIn(0f, 1f)
                    } else null
                    val remainingMin = if (hasRange && activeCatchUp == null) {
                        ((activeProgram.stopTimestampMs - nowMs).coerceAtLeast(0L) / 60_000L).toInt()
                    } else null

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = if (activeCatchUp != null) "ARŞİV" else "ŞİMDİ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                )
                            }
                            if (timeRange.isNotBlank()) {
                                Text(
                                    text = timeRange,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                )
                            }
                        }

                        if (remainingMin != null && remainingMin > 0) {
                            Text(
                                text = "$remainingMin dk kaldı",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f),
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(Modifier.height(if (compact) 4.dp else 6.dp))

                    Text(
                        text = activeProgram.title,
                        style = if (compact) {
                            MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        },
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!compact && activeProgram.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = activeProgram.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (progress != null) {
                        Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round,
                        )
                    }

                    if (showNextProgram && nextProgram != null) {
                        Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Sonraki",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.58f),
                                maxLines = 1,
                            )
                            if (nextProgram.startTimestampMs > 0L) {
                                Text(
                                    text = FormatUtils.formatEpgTime(nextProgram.startTimestampMs),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = nextProgram.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                epgState is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "Yayın akışı yükleniyor…",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                        )
                    }
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Bu kanal için yayın akışı bilgisi bulunmuyor",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.58f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
