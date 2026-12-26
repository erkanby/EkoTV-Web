package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActiveCatchUpPlayback
import com.example.data.ChannelItem
import com.example.data.StreamContentType
import com.example.ui.components.FormatUtils
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LivePulseRed
import java.util.Locale

internal data class AspectPreset(
    val label: String,
    val resizeMode: Int,
    val forcedAspectRatio: Float? = null,
)

internal data class SelectableTrack(
    val group: TrackGroup,
    val trackIndex: Int,
    val label: String,
    val meta: String,
    val isSelected: Boolean,
)

internal val GlassSurfaceDark = Color(0xFF0B0F17).copy(alpha = 0.32f)
internal val GlassSurfaceDock = Color(0xFF0B0F17).copy(alpha = 0.62f)
internal val GlassBorderLight = Color.White.copy(alpha = 0.16f)

@Composable
internal fun PlayerTopHeader(
    channel: ChannelItem,
    isSeekableVod: Boolean,
    isLandscape: Boolean,
    activeAudioCodec: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLockControls: () -> Unit,
    onToggleRotate: () -> Unit,
    modifier: Modifier = Modifier,
    activeCatchUp: ActiveCatchUpPlayback? = null,
    isDockedSplitMode: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isDockedSplitMode) 6.dp else if (isLandscape) 20.dp else 12.dp,
                vertical = if (isDockedSplitMode) 2.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isDockedSplitMode) 4.dp else 10.dp),
    ) {
        PlayerGlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            modifier = Modifier.testTag("player_back_button"),
        )

        // Channel / Media Logo badge + Title + Metadata
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isDockedSplitMode) 8.dp else 10.dp),
        ) {
            if (!isDockedSplitMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GlassSurfaceDark,
                    border = BorderStroke(1.dp, GlassBorderLight),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (channel.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = channel.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(42.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isSeekableVod) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeCatchUp?.program?.title ?: channel.title,
                    style = (if (isDockedSplitMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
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
                    if (activeCatchUp != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (activeCatchUp.isLiveTimeshift) R.string.live_timeshift_badge
                                        else R.string.catchup_watching_badge
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    } else if (!isSeekableVod) {
                        LivePulseBadge(label = stringResource(R.string.live_badge))
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
                        ) {
                            Text(
                                text = stringResource(R.string.vod_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    val secondarySubtitle = if (activeCatchUp != null) channel.title else channel.groupName
                    if (secondarySubtitle.isNotBlank()) {
                        Text(
                            text = secondarySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (activeAudioCodec.isNotBlank() && isLandscape && !isDockedSplitMode) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        ) {
                            Text(
                                text = activeAudioCodec,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }

        // Grouped right action glass capsule
        Surface(
            shape = CircleShape,
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, GlassBorderLight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp),
            ) {
                if (!isDockedSplitMode) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .tvFocusHighlight(shape = CircleShape)
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (channel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (channel.favorite) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .tvFocusHighlight(shape = CircleShape)
                            .clickable(onClick = onLockControls)
                            .testTag("player_lock_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = stringResource(R.string.cd_lock_controls),
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .tvFocusHighlight(shape = CircleShape)
                        .clickable(onClick = onToggleRotate)
                        .testTag("player_rotate_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDockedSplitMode) Icons.Rounded.Fullscreen else Icons.Rounded.ScreenRotation,
                        contentDescription = stringResource(
                            if (isDockedSplitMode) R.string.cd_enter_fullscreen else R.string.cd_fullscreen
                        ),
                        tint = if (isLandscape) MaterialTheme.colorScheme.secondary else Color.White,
                        modifier = Modifier.size(if (isDockedSplitMode) 23.dp else 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlayerGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Int = 22,
    tint: Color = Color.White,
    containerColor: Color = GlassSurfaceDark,
) {
    Surface(
        modifier = modifier
            .size(48.dp)
            .tvFocusHighlight(shape = CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White),
                onClick = onClick,
            ),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, GlassBorderLight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize.dp),
            )
        }
    }
}

@Composable
internal fun HeroPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    buttonFocusRequester: FocusRequester? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 850f),
        label = "play_scale",
    )

    val primary = MaterialTheme.colorScheme.primary
    val primaryGlow = primary.copy(alpha = 0.24f)
    val outerSize = if (compact) 48.dp else 76.dp
    val innerSize = if (compact) 42.dp else 62.dp

    Box(
        modifier = modifier
            .size(outerSize)
            .scale(scale),
        contentAlignment = Alignment.Center,
    ) {
        // Outer luminous halo ring
        Box(
            modifier = Modifier
                .size(outerSize)
                .clip(CircleShape)
                .background(primaryGlow),
        )
        Box(
            modifier = Modifier
                .size(innerSize)
                .then(if (buttonFocusRequester != null) Modifier.focusRequester(buttonFocusRequester) else Modifier)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primary,
                            primary.copy(alpha = 0.85f),
                            Color(0xFFFF8C5A),
                        )
                    )
                )
                .tvFocusHighlight(shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    onClick = onClick,
                )
                .testTag("player_play_pause_button"),
            contentAlignment = Alignment.Center,
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(if (compact) 20.dp else 28.dp),
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 24.dp else 34.dp),
                )
            }
        }
    }
}

@Composable
internal fun PlayerBottomDock(
    isSeekableVod: Boolean,
    isLandscape: Boolean,
    isTv: Boolean,
    seekStepSeconds: Long,
    positionMs: Long,
    durationMs: Long,
    isDraggingSlider: Boolean,
    sliderPreviewMs: Long,
    onSliderChange: (Long) -> Unit,
    onSliderFinish: () -> Unit,
    aspectLabel: String,
    aspectHighlighted: Boolean,
    onCycleAspect: () -> Unit,
    langLabel: String,
    langHighlighted: Boolean,
    hasSubtitles: Boolean,
    onOpenTracks: () -> Unit,
    playbackSpeed: Float,
    onCycleSpeed: () -> Unit,
    activeAudioCodec: String,
    networkSpeedText: String,
    videoQualityText: String = "",
    modifier: Modifier = Modifier,
    isDockedSplitMode: Boolean = false,
    isCatchUpActive: Boolean = false,
    onReturnToLive: (() -> Unit)? = null,
    showEpgButton: Boolean = false,
    epgDrawerOpen: Boolean = false,
    onToggleEpgDrawer: (() -> Unit)? = null,
    isLiveTimelineMode: Boolean = false,
    canTimeshiftLive: Boolean = false,
    liveWindowNowMs: Long = 0L,
    liveTimelinePositionMs: Long = 0L,
    isDraggingLiveTimeline: Boolean = false,
    liveTimelinePreviewMs: Long = 0L,
    onLiveTimelineChange: (Long) -> Unit = {},
    onLiveTimelineFinish: () -> Unit = {},
    onSeekBarInteraction: () -> Unit = {},
    playPauseFocusRequester: FocusRequester? = null,
) {
    val liveWindowDurationMs = 2L * 60L * 60L * 1000L
    val safeLiveNowMs = if (liveWindowNowMs > 0L) liveWindowNowMs else System.currentTimeMillis()
    val liveWindowStartMs = safeLiveNowMs - liveWindowDurationMs
    val shownLiveWallMs = (if (isDraggingLiveTimeline) liveTimelinePreviewMs else liveTimelinePositionMs)
        .coerceIn(liveWindowStartMs, safeLiveNowMs)
    val liveBehindMs = (safeLiveNowMs - shownLiveWallMs).coerceAtLeast(0L)
    val liveOffsetFromStartMs = (shownLiveWallMs - liveWindowStartMs).coerceIn(0L, liveWindowDurationMs)
    val isLiveAtEdge = liveBehindMs < 45_000L && !isCatchUpActive

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isDockedSplitMode) 0.dp else if (isLandscape) 12.dp else 10.dp,
                vertical = if (isDockedSplitMode) 0.dp else if (isLandscape) 8.dp else 8.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Floating preview timestamp tooltip when scrubbing VOD / Catch-Up
        AnimatedVisibility(
            visible = !isLiveTimelineMode && isSeekableVod && isDraggingSlider && durationMs > 0L,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Text(
                    text = FormatUtils.formatDuration(sliderPreviewMs),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
        }

        // Floating preview timestamp tooltip when scrubbing the 2-hour Live TV timeline
        AnimatedVisibility(
            visible = isLiveTimelineMode && canTimeshiftLive && isDraggingLiveTimeline,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            val previewClock = FormatUtils.formatEpgTime(shownLiveWallMs)
            val previewLabel = if (liveBehindMs < 45_000L) {
                "$previewClock  •  ${stringResource(R.string.live_badge)}"
            } else {
                "$previewClock  •  -${formatBehindLiveLabel(liveBehindMs)}"
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (liveBehindMs < 45_000L) LivePulseRed else MaterialTheme.colorScheme.secondary.copy(alpha = 0.94f),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Text(
                    text = previewLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (liveBehindMs < 45_000L) Color.White else MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
        }

        // Transparent Control Dock so the video shines cleanly behind controls
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(0.dp),
            color = Color.Transparent,
            border = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isDockedSplitMode) 8.dp else 12.dp,
                        vertical = if (isDockedSplitMode) 0.dp else 4.dp,
                    ),
            ) {
                if (isLiveTimelineMode) {
                    // 2-Hour Live TV Timeshift Timeline (slim rounded bar with circular thumb)
                    val startClock = FormatUtils.formatEpgTime(liveWindowStartMs)
                    val currentClock = FormatUtils.formatEpgTime(shownLiveWallMs)
                    val liveFraction = (liveOffsetFromStartMs.toFloat() / liveWindowDurationMs.toFloat()).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isDockedSplitMode) {
                                stringResource(R.string.live_timeshift_window_start)
                            } else {
                                "$startClock (${stringResource(R.string.live_timeshift_window_start)})"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.70f),
                            maxLines = 1,
                        )

                        if (liveBehindMs >= 45_000L) {
                            Text(
                                text = "$currentClock  •  -${formatBehindLiveLabel(liveBehindMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                            )
                        } else if (!isDockedSplitMode) {
                            Text(
                                text = stringResource(
                                    if (canTimeshiftLive) R.string.live_timeshift_supported_hint
                                    else R.string.live_timeshift_unsupported_hint
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (canTimeshiftLive) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f)
                                } else {
                                    Color.White.copy(alpha = 0.50f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = if (canTimeshiftLive) currentClock else stringResource(R.string.live_timeshift_unsupported_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (canTimeshiftLive) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.50f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        LivePulseBadge(
                            label = stringResource(R.string.live_badge),
                        )
                    }

                    val liveStepFraction = ((maxOf(seekStepSeconds, 60L) * 1000f) / liveWindowDurationMs.toFloat())
                        .coerceIn(0.008f, 0.05f)
                    SlimPlayerSeekBar(
                        fraction = liveFraction,
                        enabled = canTimeshiftLive,
                        activeStartColor = if (isLiveAtEdge) LivePulseRed.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primary,
                        activeEndColor = if (isLiveAtEdge) LivePulseRed else MaterialTheme.colorScheme.secondary,
                        thumbRingColor = if (isLiveAtEdge) LivePulseRed else MaterialTheme.colorScheme.secondary,
                        isDragging = isDraggingLiveTimeline,
                        compact = isDockedSplitMode,
                        dpadStepFraction = liveStepFraction,
                        onDpadInteraction = onSeekBarInteraction,
                        upFocusRequester = playPauseFocusRequester,
                        onValueChange = { f ->
                            onLiveTimelineChange(liveWindowStartMs + (f * liveWindowDurationMs).toLong())
                        },
                        onValueChangeFinished = onLiveTimelineFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_live_timeline_slider"),
                    )
                } else if (isSeekableVod && durationMs > 0L) {
                    val shownPos = if (isDraggingSlider) sliderPreviewMs else positionMs
                    val remaining = (durationMs - shownPos).coerceAtLeast(0L)
                    val vodFraction = (shownPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(shownPos),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "-${FormatUtils.formatDuration(remaining)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White.copy(alpha = 0.56f),
                            )
                            Text(
                                text = "/ ${FormatUtils.formatDuration(durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    val vodStepFraction = if (durationMs > 0L) {
                        ((seekStepSeconds.coerceIn(5L, 30L) * 1000f) / durationMs.toFloat()).coerceIn(0.005f, 0.05f)
                    } else 0.02f
                    SlimPlayerSeekBar(
                        fraction = vodFraction,
                        enabled = true,
                        activeStartColor = MaterialTheme.colorScheme.primary,
                        activeEndColor = MaterialTheme.colorScheme.secondary,
                        thumbRingColor = MaterialTheme.colorScheme.primary,
                        isDragging = isDraggingSlider,
                        compact = isDockedSplitMode,
                        dpadStepFraction = vodStepFraction,
                        onDpadInteraction = onSeekBarInteraction,
                        upFocusRequester = playPauseFocusRequester,
                        onValueChange = { f -> onSliderChange((f * durationMs).toLong()) },
                        onValueChangeFinished = onSliderFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider"),
                    )
                } else if (!isDockedSplitMode) {
                    // Cinematic Live Horizon bar fallback
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LivePulseBadge(label = stringResource(R.string.player_live_now))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            LivePulseRed.copy(alpha = 0.35f),
                                            LivePulseRed,
                                            MaterialTheme.colorScheme.primary,
                                        )
                                    )
                                ),
                        )
                        Text(
                            text = "Anlık yayın",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                }

                // Compact unified bottom action strip: left chips in weight(1f) Row, right speed pill always pinned flush right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(if (isDockedSplitMode) 4.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DockActionChip(
                            icon = Icons.Rounded.AspectRatio,
                            label = aspectLabel,
                            contentDescription = stringResource(R.string.cd_aspect),
                            highlighted = aspectHighlighted,
                            onClick = onCycleAspect,
                            modifier = Modifier.testTag("player_aspect_button"),
                        )

                        DockActionChip(
                            icon = if (hasSubtitles) Icons.Rounded.Subtitles else Icons.Rounded.Translate,
                            label = langLabel,
                            contentDescription = stringResource(R.string.cd_language),
                            highlighted = langHighlighted,
                            onClick = onOpenTracks,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("player_language_button"),
                        )

                        if (showEpgButton && onToggleEpgDrawer != null && !isDockedSplitMode) {
                            DockActionChip(
                                icon = Icons.Rounded.EventNote,
                                label = stringResource(R.string.epg_button_label),
                                contentDescription = stringResource(R.string.cd_toggle_epg),
                                highlighted = epgDrawerOpen,
                                onClick = onToggleEpgDrawer,
                                modifier = Modifier.testTag("player_epg_button"),
                            )
                        }

                        if (videoQualityText.isNotBlank()) {
                            VideoQualityPill(
                                qualityText = if (isDockedSplitMode) {
                                    videoQualityText
                                        .replace(" • ", "·")
                                        .replace(" FPS", "fps")
                                } else {
                                    videoQualityText
                                },
                                modifier = Modifier.testTag("player_quality_pill"),
                            )
                        }

                        if (isCatchUpActive && onReturnToLive != null) {
                            val returnInteraction = remember { MutableInteractionSource() }
                            val returnFocused by returnInteraction.collectIsFocusedAsState()
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = returnInteraction,
                                        indication = null,
                                        onClick = onReturnToLive,
                                    )
                                    .testTag("player_return_live_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .height(DockChipHeight)
                                        .clip(DockChipShape)
                                        .indication(returnInteraction, ripple(bounded = true)),
                                    shape = DockChipShape,
                                    color = LivePulseRed.copy(alpha = 0.88f),
                                    border = BorderStroke(
                                        width = if (returnFocused) 2.5.dp else 1.dp,
                                        color = if (returnFocused) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.22f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LiveTv,
                                            contentDescription = stringResource(R.string.catchup_return_live),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.catchup_return_live),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        if (isSeekableVod && isLandscape && !isDockedSplitMode) {
                            DockActionChip(
                                icon = Icons.Rounded.Speed,
                                label = formatPlaybackSpeed(playbackSpeed),
                                contentDescription = stringResource(R.string.cd_playback_speed),
                                highlighted = playbackSpeed != 1f,
                                onClick = onCycleSpeed,
                                modifier = Modifier.testTag("player_playback_speed_button"),
                            )
                        }
                    }

                    if (activeAudioCodec.isNotBlank() && isTv) {
                        Surface(
                            modifier = Modifier.height(DockChipHeight),
                            shape = DockChipShape,
                            color = DockChipGlassFill,
                            border = BorderStroke(1.dp, DockChipGlassBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeAudioCodec,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    NetworkSpeedPill(
                        speedText = networkSpeedText,
                        modifier = Modifier.testTag("player_speed_pill"),
                    )
                }
            }
        }

        if (isTv) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Yön Tuşları: Gezin  •  Zaman Çubuğu (◀/▶): İleri/Geri Sar  •  CH+/CH-: Kanal  •  Geri: Kapat",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SlimPlayerSeekBar(
    fraction: Float,
    enabled: Boolean,
    activeStartColor: Color,
    activeEndColor: Color,
    thumbRingColor: Color,
    isDragging: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    dpadStepFraction: Float = 0.02f,
    onDpadInteraction: () -> Unit = {},
    upFocusRequester: FocusRequester? = null,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val latestClamped by rememberUpdatedState(clamped)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinish by rememberUpdatedState(onValueChangeFinished)
    val latestStepFraction by rememberUpdatedState(dpadStepFraction)
    val latestOnDpadInteraction by rememberUpdatedState(onDpadInteraction)

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var dpadScrubActive by remember { mutableStateOf(false) }
    var dpadScrubFraction by remember { mutableFloatStateOf(clamped) }
    var dpadScrubTick by remember { mutableIntStateOf(0) }

    // Commit pending D-pad seek automatically after short pause or if focus leaves the bar
    LaunchedEffect(dpadScrubActive, dpadScrubTick) {
        if (dpadScrubActive) {
            delay(450L)
            dpadScrubActive = false
            latestOnFinish()
        }
    }
    LaunchedEffect(isFocused) {
        if (!isFocused && dpadScrubActive) {
            dpadScrubActive = false
            latestOnFinish()
        }
    }

    val activeVisual = isDragging || isFocused

    val trackHeight by animateDpAsState(
        targetValue = if (activeVisual) 5.5.dp else 3.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seek_track_height",
    )
    val thumbOuterRadius by animateDpAsState(
        targetValue = if (activeVisual) 8.5.dp else 5.5.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seek_thumb_outer",
    )
    val thumbInnerRadius by animateDpAsState(
        targetValue = if (activeVisual) 5.5.dp else 3.8.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seek_thumb_inner",
    )
    val glowRadius by animateDpAsState(
        targetValue = if (activeVisual) 14.dp else 8.5.dp,
        animationSpec = tween(durationMillis = 140),
        label = "seek_thumb_glow",
    )

    val focusBorderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f)

    Box(
        modifier = modifier
            .height(if (compact) 20.dp else 30.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (isFocused && enabled) {
                    Modifier
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.5.dp, focusBorderColor, RoundedCornerShape(50))
                } else {
                    Modifier
                }
            )
            .focusProperties {
                if (upFocusRequester != null) {
                    up = upFocusRequester
                }
            }
            .onPreviewKeyEvent { event ->
                if (!enabled || !isFocused) return@onPreviewKeyEvent false
                val keyCode = event.nativeKeyEvent.keyCode
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                latestOnDpadInteraction()
                                val base = if (dpadScrubActive) dpadScrubFraction else latestClamped
                                val repeat = event.nativeKeyEvent.repeatCount
                                val boost = when {
                                    repeat >= 10 -> 3.5f
                                    repeat >= 4 -> 2.0f
                                    repeat >= 1 -> 1.35f
                                    else -> 1f
                                }
                                val step = (latestStepFraction * boost).coerceIn(0.004f, 0.08f)
                                val next = (base - step).coerceIn(0f, 1f)
                                dpadScrubActive = true
                                dpadScrubFraction = next
                                dpadScrubTick++
                                latestOnChange(next)
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                latestOnDpadInteraction()
                                val base = if (dpadScrubActive) dpadScrubFraction else latestClamped
                                val repeat = event.nativeKeyEvent.repeatCount
                                val boost = when {
                                    repeat >= 10 -> 3.5f
                                    repeat >= 4 -> 2.0f
                                    repeat >= 1 -> 1.35f
                                    else -> 1f
                                }
                                val step = (latestStepFraction * boost).coerceIn(0.004f, 0.08f)
                                val next = (base + step).coerceIn(0f, 1f)
                                dpadScrubActive = true
                                dpadScrubFraction = next
                                dpadScrubTick++
                                latestOnChange(next)
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER -> {
                                latestOnDpadInteraction()
                                if (dpadScrubActive) {
                                    dpadScrubActive = false
                                    latestOnFinish()
                                }
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_UP,
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                if (dpadScrubActive) {
                                    dpadScrubActive = false
                                    latestOnFinish()
                                }
                                false
                            }
                            else -> false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_MEDIA_REWIND,
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> dpadScrubActive
                            else -> false
                        }
                    }
                    else -> false
                }
            }
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val sidePadPx = 10.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val usableWidth = (size.width - sidePadPx * 2f).coerceAtLeast(1f)
                    val initialFraction = ((down.position.x - sidePadPx) / usableWidth).coerceIn(0f, 1f)
                    latestOnChange(initialFraction)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            latestOnFinish()
                            break
                        }
                        val nextFraction = ((change.position.x - sidePadPx) / usableWidth).coerceIn(0f, 1f)
                        latestOnChange(nextFraction)
                        change.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            val sidePadPx = 10.dp.toPx()
            val startX = sidePadPx
            val endX = (size.width - sidePadPx).coerceAtLeast(startX + 1f)
            val centerY = size.height / 2f
            val thumbX = startX + (endX - startX) * clamped
            val strokePx = trackHeight.toPx()

            // Inactive base track
            drawLine(
                color = Color.White.copy(alpha = if (enabled) 0.26f else 0.16f),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )

            // Active gradient track
            if (thumbX > startX) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeStartColor, activeEndColor),
                        startX = startX,
                        endX = endX,
                    ),
                    start = Offset(startX, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            if (enabled) {
                // Soft luminous halo
                drawCircle(
                    color = thumbRingColor.copy(alpha = if (activeVisual) 0.38f else 0.22f),
                    radius = glowRadius.toPx(),
                    center = Offset(thumbX, centerY),
                )
                // Crisp accent ring
                drawCircle(
                    color = thumbRingColor,
                    radius = thumbOuterRadius.toPx(),
                    center = Offset(thumbX, centerY),
                )
                // Clean white circular core
                drawCircle(
                    color = Color.White,
                    radius = thumbInnerRadius.toPx(),
                    center = Offset(thumbX, centerY),
                )
            } else {
                // Subtle glowing circular live-edge indicator when timeshift is unavailable
                drawCircle(
                    color = activeEndColor.copy(alpha = 0.28f),
                    radius = 7.dp.toPx(),
                    center = Offset(thumbX, centerY),
                )
                drawCircle(
                    color = activeEndColor,
                    radius = 4.dp.toPx(),
                    center = Offset(thumbX, centerY),
                )
            }
        }
    }
}

private val DockChipHeight = 30.dp
private val DockChipShape = RoundedCornerShape(10.dp)
private val DockChipGlassFill = Color.Black.copy(alpha = 0.24f)
private val DockChipGlassBorder = Color.White.copy(alpha = 0.18f)

@Composable
internal fun DockActionChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .height(DockChipHeight)
                .clip(DockChipShape)
                .indication(interactionSource, ripple(bounded = true)),
            shape = DockChipShape,
            color = if (highlighted || isFocused) {
                MaterialTheme.colorScheme.secondary.copy(alpha = if (isFocused) 0.30f else 0.22f)
            } else {
                DockChipGlassFill
            },
            border = BorderStroke(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = when {
                    isFocused -> MaterialTheme.colorScheme.secondary
                    highlighted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.60f)
                    else -> DockChipGlassBorder
                },
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (highlighted) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun LivePulseBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = LivePulseRed.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, LivePulseRed.copy(alpha = 0.52f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(LivePulseRed.copy(alpha = pulseAlpha)),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun VideoQualityPill(
    qualityText: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(DockChipHeight),
        shape = DockChipShape,
        color = DockChipGlassFill,
        border = BorderStroke(1.dp, DockChipGlassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.HighQuality,
                contentDescription = stringResource(R.string.cd_video_quality),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = qualityText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun NetworkSpeedPill(
    speedText: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(DockChipHeight),
        shape = DockChipShape,
        color = DockChipGlassFill,
        border = BorderStroke(1.dp, DockChipGlassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Anlık indirme hızı",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = speedText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PlayerBufferingOverlay(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, GlassBorderLight),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                trackColor = Color.White.copy(alpha = 0.14f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.player_connecting),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.88f),
            )
        }
    }
}

@Composable
internal fun PlayerLockedPill(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onUnlock)
            .testTag("player_unlock_button"),
        shape = RoundedCornerShape(50),
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_lock_controls),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.player_locked_hint),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun PlayerAdjustHud(
    isBrightness: Boolean,
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val accent = if (isBrightness) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, GlassBorderLight),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isBrightness) Icons.Rounded.BrightnessHigh else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = stringResource(if (isBrightness) R.string.player_brightness else R.string.player_volume),
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(110.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(clamped)
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
            }
            Text(
                text = "${(clamped * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun PlayerSeekFlashBadge(
    seconds: Long,
    forward: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (forward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = if (forward) "+${seconds} sn" else "-${seconds} sn",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun PlayerErrorCard(
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .padding(24.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.48f)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.player_error_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                ) {
                    Text(stringResource(R.string.player_back), color = Color.White)
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(stringResource(R.string.player_retry))
                }
            }
        }
    }
}

@Composable
internal fun TrackSelectionDialog(
    audioTracks: List<SelectableTrack>,
    subtitleTracks: List<SelectableTrack>,
    audioOverrideActive: Boolean,
    subtitlesDisabled: Boolean,
    onSelectAutoAudio: () -> Unit,
    onSelectAudio: (SelectableTrack) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitle: (SelectableTrack) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = stringResource(R.string.track_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.track_audio_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                TrackOptionRow(
                    title = stringResource(R.string.track_auto),
                    subtitle = "Türkçe öncelikli sistem seçimi",
                    selected = !audioOverrideActive,
                    onClick = onSelectAutoAudio,
                )

                if (audioTracks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.track_no_audio),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    audioTracks.forEach { track ->
                        TrackOptionRow(
                            title = track.label,
                            subtitle = track.meta,
                            selected = audioOverrideActive && track.isSelected,
                            onClick = { onSelectAudio(track) },
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.track_subtitle_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                TrackOptionRow(
                    title = stringResource(R.string.track_off),
                    subtitle = "",
                    selected = subtitlesDisabled || subtitleTracks.none { it.isSelected },
                    onClick = onDisableSubtitles,
                )

                if (subtitleTracks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.track_no_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    subtitleTracks.forEach { track ->
                        TrackOptionRow(
                            title = track.label,
                            subtitle = track.meta,
                            selected = !subtitlesDisabled && track.isSelected,
                            onClick = { onSelectSubtitle(track) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tamam", fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun TrackOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f) else Color.Transparent,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

internal fun formatTrackLabel(format: Format, fallback: String): String {
    val rawLang = format.language?.trim().orEmpty()
    val turkishName = if (rawLang.isNotBlank() && rawLang != "und") {
        val locale = Locale.forLanguageTag(rawLang.replace('_', '-'))
        val display = locale.getDisplayLanguage(Locale.forLanguageTag("tr"))
        if (display.isNotBlank() && display.lowercase(Locale.ROOT) != "und") {
            display.replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr")) }
        } else rawLang.uppercase(Locale.ROOT)
    } else ""

    val rawLabel = format.label?.trim().orEmpty()
    return when {
        turkishName.isNotBlank() && rawLabel.isNotBlank() && !rawLabel.contains(turkishName, ignoreCase = true) ->
            "$turkishName ($rawLabel)"
        turkishName.isNotBlank() -> turkishName
        rawLabel.isNotBlank() -> rawLabel
        else -> fallback
    }
}

internal fun formatAudioMeta(format: Format): String {
    val codec = when (format.sampleMimeType) {
        MimeTypes.AUDIO_AC3 -> "AC3"
        MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "E-AC3"
        MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_HD, MimeTypes.AUDIO_DTS_EXPRESS -> "DTS"
        MimeTypes.AUDIO_TRUEHD -> "TrueHD"
        MimeTypes.AUDIO_AAC -> "AAC"
        MimeTypes.AUDIO_OPUS -> "Opus"
        MimeTypes.AUDIO_VORBIS -> "Vorbis"
        MimeTypes.AUDIO_FLAC -> "FLAC"
        MimeTypes.AUDIO_MPEG -> "MP3"
        else -> format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.ROOT).orEmpty()
    }
    val ch = when (format.channelCount) {
        1 -> "1.0"
        2 -> "2.0"
        6 -> "5.1"
        8 -> "7.1"
        in 3..16 -> "${format.channelCount}ch"
        else -> ""
    }
    return listOf(codec, ch).filter { it.isNotBlank() }.joinToString(" ")
}

internal fun formatDownloadSpeed(bytesPerSec: Long): String {
    return when {
        bytesPerSec >= 1_048_576L -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_048_576.0)
        bytesPerSec >= 1_024L -> "${bytesPerSec / 1_024L} KB/s"
        else -> "0 KB/s"
    }
}

internal fun formatPlaybackSpeed(speed: Float): String {
    return when (speed) {
        1f -> "1x"
        1.25f -> "1.25x"
        1.5f -> "1.5x"
        2f -> "2x"
        else -> String.format(Locale.US, "%.2gx", speed)
    }
}

internal fun formatBehindLiveLabel(behindMs: Long): String {
    val totalMin = (behindMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours} sa ${mins} dk"
        hours > 0L -> "${hours} sa"
        totalMin > 0L -> "${totalMin} dk"
        else -> "${(behindMs / 1000L).coerceAtLeast(1L)} sn"
    }
}
