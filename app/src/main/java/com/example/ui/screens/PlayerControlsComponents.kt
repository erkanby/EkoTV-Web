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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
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
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import com.example.data.EpgProgram
import com.example.data.StreamContentType
import com.example.ui.components.FormatUtils
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.TiviMateBufferFill
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMateRowBg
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

internal val GlassSurfaceDark = Color(0xFF0E151F).copy(alpha = 0.82f)
internal val GlassSurfaceDock = Color(0xEE0C131C)
internal val GlassBorderLight = TiviMateDivider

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
    isTv: Boolean = false,
    nowClockMs: Long = System.currentTimeMillis(),
    finishTimeText: String? = null,
) {
    val clockText = remember(nowClockMs / 15_000L) {
        FormatUtils.formatEpgTime(nowClockMs)
    }

    // Authentic TiviMate v5.x TV top edge: clean minimal top-right clock + finish time pill
    if (isTv && !isDockedSplitMode) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xB80B111A),
                border = BorderStroke(0.75.dp, Color(0x38FFFFFF)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.6.sp,
                        ),
                        color = Color.White.copy(alpha = 0.96f),
                    )
                    if (!finishTimeText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(Color(0x45FFFFFF)),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "Bitiş",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color(0xFF93B3D1),
                            )
                            Text(
                                text = finishTimeText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFeatureSettings = "tnum",
                                    letterSpacing = 0.4.sp,
                                ),
                                color = Color(0xFFDCEAF8),
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // Touch / Phone / Tablet minimal top bar (Back + docked title + right clock & compact touch actions)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isDockedSplitMode) 6.dp else if (isLandscape) 20.dp else 12.dp,
                vertical = if (isDockedSplitMode) 2.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isDockedSplitMode) 6.dp else 10.dp),
    ) {
        PlayerGlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            modifier = Modifier.testTag("player_back_button"),
        )

        if (isDockedSplitMode) {
            Text(
                text = activeCatchUp?.program?.title ?: channel.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (isLandscape && !isDockedSplitMode) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xA60B111A),
                border = BorderStroke(0.75.dp, Color(0x30FFFFFF)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.4.sp,
                        ),
                        color = Color.White.copy(alpha = 0.94f),
                    )
                    if (!finishTimeText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(13.dp)
                                .background(Color(0x40FFFFFF)),
                        )
                        Text(
                            text = "Bitiş $finishTimeText",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color(0xFFC5DAF0),
                        )
                    }
                }
            }
        }

        // Grouped right action capsule (phone & tablet only)
        Surface(
            shape = RoundedCornerShape(6.dp),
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
                            .clip(RoundedCornerShape(4.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (channel.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (channel.favorite) TiviMateFocusAccent else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                            .clickable(onClick = onLockControls)
                            .testTag("player_lock_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = stringResource(R.string.cd_lock_controls),
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                        .clickable(onClick = onToggleRotate)
                        .testTag("player_rotate_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDockedSplitMode) Icons.Rounded.Fullscreen else Icons.Rounded.ScreenRotation,
                        contentDescription = stringResource(
                            if (isDockedSplitMode) R.string.cd_enter_fullscreen else R.string.cd_fullscreen
                        ),
                        tint = if (isLandscape) TiviMateFocusAccent else Color.White,
                        modifier = Modifier.size(if (isDockedSplitMode) 22.dp else 19.dp),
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
    buttonFocusRequester: FocusRequester? = null,
    focusModifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .tvFocusHighlight(shape = CircleShape)
            .then(if (buttonFocusRequester != null) Modifier.focusRequester(buttonFocusRequester) else Modifier)
            .then(focusModifier)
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
    focusModifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.92f
            focused -> 1.07f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 850f),
        label = "play_scale",
    )

    val primary = MaterialTheme.colorScheme.primary
    val buttonSize = if (compact) 48.dp else 66.dp

    Surface(
        modifier = modifier
            .size(buttonSize)
            .scale(scale)
            .then(if (buttonFocusRequester != null) Modifier.focusRequester(buttonFocusRequester) else Modifier)
            .then(focusModifier)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("player_play_pause_button"),
        shape = CircleShape,
        color = primary,
        border = BorderStroke(
            width = if (focused) 2.25.dp else 1.dp,
            color = if (focused) Color.White else Color.White.copy(alpha = 0.28f),
        ),
        shadowElevation = if (focused) 10.dp else 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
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
                    modifier = Modifier.size(if (compact) 24.dp else 36.dp),
                )
            }
        }
    }
}

/**
 * Authentic TiviMate v5.x Floating Bottom Info & Player Controls Panel:
 * - Row 1: Channel Logo + Channel/Title + Live EPG current/next show + Monochrome Technical Badges (Resolution/FPS, Audio, Speed)
 * - Row 2: Razor-sharp flat azure progress/seek bar (with live TV pause-buffer fill on TV & EPG program progress)
 * - Row 3: Unified horizontal TiviMate control row (Prev / Rewind / Play-Pause / Forward / Next | Kanallar / EPG / Dil / Oran / Saate Git / Hız)
 */
@Composable
internal fun PlayerBottomDock(
    channel: ChannelItem,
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
    isPlaying: Boolean = true,
    isBuffering: Boolean = false,
    canSeekTransport: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    onPreviousChannel: () -> Unit = {},
    onNextChannel: () -> Unit = {},
    onRewindStep: () -> Unit = {},
    onForwardStep: () -> Unit = {},
    onLeftFromPrev: (() -> Unit)? = null,
    activeCatchUp: ActiveCatchUpPlayback? = null,
    currentEpgProgram: EpgProgram? = null,
    nextEpgProgram: EpgProgram? = null,
    bufferedPositionMs: Long = 0L,
    bufferedAheadMs: Long = 0L,
    isDockedSplitMode: Boolean = false,
    isCatchUpActive: Boolean = false,
    onReturnToLive: (() -> Unit)? = null,
    showEpgButton: Boolean = false,
    epgDrawerOpen: Boolean = false,
    onToggleEpgDrawer: (() -> Unit)? = null,
    showChannelsButton: Boolean = false,
    onOpenChannels: (() -> Unit)? = null,
    isLiveTimelineMode: Boolean = false,
    canTimeshiftLive: Boolean = false,
    liveWindowDurationMs: Long = 2L * 60L * 60L * 1000L,
    liveWindowNowMs: Long = 0L,
    liveTimelinePositionMs: Long = 0L,
    isDraggingLiveTimeline: Boolean = false,
    liveTimelinePreviewMs: Long = 0L,
    onLiveTimelineChange: (Long) -> Unit = {},
    onLiveTimelineFinish: () -> Unit = {},
    onOpenTimeJump: (() -> Unit)? = null,
    onSeekBarInteraction: () -> Unit = {},
    playPauseFocusRequester: FocusRequester? = null,
    prevButtonFocusRequester: FocusRequester? = null,
    rewindButtonFocusRequester: FocusRequester? = null,
    forwardButtonFocusRequester: FocusRequester? = null,
    nextButtonFocusRequester: FocusRequester? = null,
    seekBarFocusRequester: FocusRequester? = null,
) {
    val safeLiveWindowDurationMs = liveWindowDurationMs.coerceAtLeast(60_000L)
    val safeLiveNowMs = if (liveWindowNowMs > 0L) liveWindowNowMs else System.currentTimeMillis()
    val liveWindowStartMs = safeLiveNowMs - safeLiveWindowDurationMs
    val shownLiveWallMs = (if (isDraggingLiveTimeline) liveTimelinePreviewMs else liveTimelinePositionMs)
        .coerceIn(liveWindowStartMs, safeLiveNowMs)
    val liveBehindMs = (safeLiveNowMs - shownLiveWallMs).coerceAtLeast(0L)
    val liveOffsetFromStartMs = (shownLiveWallMs - liveWindowStartMs).coerceIn(0L, safeLiveWindowDurationMs)
    val isLiveAtEdge = liveBehindMs < 30_000L && !isCatchUpActive
    val windowStartShortLabel = remember(safeLiveWindowDurationMs) {
        val totalHours = (safeLiveWindowDurationMs / 3_600_000L).coerceAtLeast(1L)
        if (totalHours >= 24L && totalHours % 24L == 0L) {
            "-${totalHours / 24L}g"
        } else {
            "-${totalHours} sa"
        }
    }

    val floatingCard = !isDockedSplitMode && (isTv || isLandscape)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (floatingCard) 20.dp else 0.dp,
                end = if (floatingCard) 20.dp else 0.dp,
                top = 0.dp,
                bottom = if (floatingCard) 10.dp else 0.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Floating preview timestamp tooltip when scrubbing VOD / Catch-Up
        AnimatedVisibility(
            visible = !isLiveTimelineMode && isSeekableVod && isDraggingSlider && durationMs > 0L,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = TiviMateHighlightBar,
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Text(
                    text = FormatUtils.formatDuration(sliderPreviewMs),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = TiviMateHighlightContent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        // Floating preview timestamp tooltip when scrubbing Live TV archive timeline
        AnimatedVisibility(
            visible = isLiveTimelineMode && canTimeshiftLive && isDraggingLiveTimeline,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
        ) {
            val previewClock = formatLiveWallClock(shownLiveWallMs, safeLiveNowMs)
            val previewLabel = if (liveBehindMs < 30_000L) {
                "$previewClock  •  ${stringResource(R.string.live_badge)}"
            } else {
                "$previewClock  •  -${formatBehindLiveLabel(liveBehindMs)}"
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (liveBehindMs < 30_000L) LivePulseRed else TiviMateHighlightBar,
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Text(
                    text = previewLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (liveBehindMs < 30_000L) Color.White else TiviMateHighlightContent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        // Iconic TiviMate v5.x Compact Bottom Info + Timeline + Controls Card
        val panelShape = if (floatingCard) RoundedCornerShape(8.dp) else RoundedCornerShape(0.dp)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = panelShape,
            color = if (isDockedSplitMode) Color(0xCC0A1018) else Color(0xF00D141E),
            border = if (floatingCard) BorderStroke(1.dp, Color(0xFF233447)) else null,
            shadowElevation = if (floatingCard) 12.dp else 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isDockedSplitMode) 8.dp else if (floatingCard) 14.dp else 10.dp,
                        end = if (isDockedSplitMode) 8.dp else if (floatingCard) 14.dp else 10.dp,
                        top = if (isDockedSplitMode) 3.dp else 8.dp,
                        bottom = if (isDockedSplitMode) 2.dp else 2.dp,
                    ),
            ) {
                // SECTION 1: Compact TiviMate Channel Logo + Title + EPG Program + Technical Badges
                if (!isDockedSplitMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Crisp rectangular matte broadcast logo tile
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF16202C),
                            border = BorderStroke(0.75.dp, Color(0xFF26384C)),
                            modifier = Modifier
                                .width(if (isLandscape) 50.dp else 42.dp)
                                .height(if (isLandscape) 34.dp else 28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (channel.logoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = channel.logoUrl,
                                        contentDescription = channel.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight()
                                            .padding(3.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isSeekableVod) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                                        contentDescription = null,
                                        tint = TiviMateFocusAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Channel Title + Live EPG Current & Next Show
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = channel.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (isLandscape) 15.5.sp else 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.1).sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                when {
                                    activeCatchUp != null -> {
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = TiviMateFocusAccent.copy(alpha = 0.20f),
                                            border = BorderStroke(0.75.dp, TiviMateFocusAccent.copy(alpha = 0.55f)),
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (activeCatchUp.isLiveTimeshift) R.string.live_timeshift_badge
                                                    else R.string.catchup_watching_badge
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color(0xFF7EC4FF),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    !isSeekableVod -> {
                                        LivePulseBadge(label = stringResource(R.string.live_badge))
                                    }
                                    channel.releaseYear.isNotBlank() -> {
                                        Text(
                                            text = channel.releaseYear,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = Color(0xFF8CA2B8),
                                        )
                                    }
                                }
                            }

                            // EPG Current & Next Show OR Group Subtitle
                            val programLine = when {
                                activeCatchUp != null -> {
                                    val cuProg = activeCatchUp.program
                                    if (cuProg.startTimestampMs > 0L && cuProg.stopTimestampMs > cuProg.startTimestampMs) {
                                        "${FormatUtils.formatEpgTime(cuProg.startTimestampMs)} - ${FormatUtils.formatEpgTime(cuProg.stopTimestampMs)}  ${cuProg.title}"
                                    } else {
                                        cuProg.title
                                    }
                                }
                                currentEpgProgram != null -> {
                                    val timeRange = if (currentEpgProgram.startTimestampMs > 0L && currentEpgProgram.stopTimestampMs > currentEpgProgram.startTimestampMs) {
                                        "${FormatUtils.formatEpgTime(currentEpgProgram.startTimestampMs)} - ${FormatUtils.formatEpgTime(currentEpgProgram.stopTimestampMs)}  "
                                    } else ""
                                    "$timeRange${currentEpgProgram.title}"
                                }
                                else -> channel.groupName
                            }

                            if (programLine.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = programLine,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = if (isLandscape) 13.sp else 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = Color(0xFFCAD8E6),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isLandscape && activeCatchUp == null && nextEpgProgram != null) {
                                        Text(
                                            text = "Sonraki: ${FormatUtils.formatEpgTime(nextEpgProgram.startTimestampMs)} ${nextEpgProgram.title}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = Color(0xFF7B90A6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.8f, fill = false),
                                        )
                                    }
                                }
                            }
                        }

                        // TiviMate signature right-side monochrome technical spec tags
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (videoQualityText.isNotBlank()) {
                                VideoQualityPill(
                                    qualityText = videoQualityText,
                                    modifier = Modifier.testTag("player_quality_pill"),
                                )
                            }
                            if (activeAudioCodec.isNotBlank() && (isTv || isLandscape)) {
                                TiviMateTechBadge(text = activeAudioCodec)
                            }
                            if (isTv || isLandscape) {
                                NetworkSpeedPill(
                                    speedText = networkSpeedText,
                                    modifier = Modifier.testTag("player_speed_pill"),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(5.dp))
                }

                // SECTION 2: Razor-Sharp TiviMate Progress / Timeline Bar (with TV pause-buffer fill!)
                if (isLiveTimelineMode) {
                    val startClock = FormatUtils.formatEpgTime(liveWindowStartMs)
                    val currentClock = formatLiveWallClock(shownLiveWallMs, safeLiveNowMs)
                    val liveFraction = (liveOffsetFromStartMs.toFloat() / safeLiveWindowDurationMs.toFloat()).coerceIn(0f, 1f)
                    val liveStepFraction = (60_000f / safeLiveWindowDurationMs.toFloat()).coerceIn(0.00015f, 0.05f)
                    val liveTvBufferedFraction = if (isTv && bufferedAheadMs >= 1_000L) {
                        if (canTimeshiftLive) {
                            val bufferedWallMs = (shownLiveWallMs + bufferedAheadMs).coerceAtMost(safeLiveNowMs)
                            ((bufferedWallMs - liveWindowStartMs).toFloat() / safeLiveWindowDurationMs.toFloat())
                                .coerceIn(liveFraction, 1f)
                        } else if (!isPlaying) {
                            (bufferedAheadMs.toFloat() / 300_000f).coerceIn(0.02f, 1f)
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                    val showLivePauseBufferBar = isTv && !canTimeshiftLive && !isPlaying && bufferedAheadMs >= 1_000L
                    val showEpgProgressBar = !canTimeshiftLive && !showLivePauseBufferBar &&
                        currentEpgProgram != null &&
                        currentEpgProgram.startTimestampMs > 0L &&
                        currentEpgProgram.stopTimestampMs > currentEpgProgram.startTimestampMs

                    if (showLivePauseBufferBar) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Duraklatıldı • Önbellek doluyor",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = TiviMateBufferFill,
                                maxLines = 1,
                            )
                            Text(
                                text = "+${FormatUtils.formatDuration(bufferedAheadMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = TiviMateBufferFill,
                                maxLines = 1,
                            )
                        }
                    } else if (showEpgProgressBar && currentEpgProgram != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = FormatUtils.formatEpgTime(currentEpgProgram.startTimestampMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFF9CB0C5),
                            )
                            Text(
                                text = FormatUtils.formatEpgTime(currentEpgProgram.stopTimestampMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFF9CB0C5),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isDockedSplitMode) windowStartShortLabel else "$startClock ($windowStartShortLabel)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFF8CA2B8),
                                maxLines = 1,
                            )
                            if (liveBehindMs >= 30_000L) {
                                Text(
                                    text = "$currentClock  •  -${formatBehindLiveLabel(liveBehindMs)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = TiviMateFocusAccent,
                                    maxLines = 1,
                                )
                            } else if (!isDockedSplitMode && canTimeshiftLive) {
                                Text(
                                    text = stringResource(R.string.live_timeshift_supported_hint),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = Color(0xFF7B92AA),
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = currentClock,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                            )
                        }
                    }

                    val displayFraction = when {
                        showLivePauseBufferBar -> 0f
                        showEpgProgressBar && currentEpgProgram != null -> currentEpgProgram.progressFraction(safeLiveNowMs)
                        else -> liveFraction
                    }
                    SlimPlayerSeekBar(
                        fraction = displayFraction,
                        bufferedFraction = liveTvBufferedFraction,
                        enabled = canTimeshiftLive,
                        activeStartColor = TiviMateFocusAccent,
                        activeEndColor = TiviMateFocusAccent,
                        thumbRingColor = TiviMateHighlightBar,
                        isDragging = isDraggingLiveTimeline,
                        compact = isDockedSplitMode,
                        dpadStepFraction = liveStepFraction,
                        dpadCommitDelayMs = 900L,
                        onDpadInteraction = onSeekBarInteraction,
                        downFocusRequester = playPauseFocusRequester,
                        seekBarFocusRequester = seekBarFocusRequester,
                        onValueChange = { f ->
                            onLiveTimelineChange(liveWindowStartMs + (f * safeLiveWindowDurationMs).toLong())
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
                    val vodBufferedFraction = if (isTv && bufferedPositionMs > shownPos) {
                        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(vodFraction, 1f)
                    } else {
                        null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = FormatUtils.formatDuration(shownPos),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White,
                            )
                            if (isTv && bufferedAheadMs >= 2_000L) {
                                Text(
                                    text = if (!isPlaying) {
                                        "• Yüklü ${FormatUtils.formatDuration(bufferedPositionMs.coerceAtMost(durationMs))} (+${FormatUtils.formatDuration(bufferedAheadMs)})"
                                    } else {
                                        "• +${FormatUtils.formatDuration(bufferedAheadMs)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = TiviMateBufferFill,
                                    maxLines = 1,
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "-${FormatUtils.formatDuration(remaining)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFF8AA0B6),
                            )
                            Text(
                                text = "/ ${FormatUtils.formatDuration(durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFFD6E3F0),
                            )
                        }
                    }
                    val vodStepFraction = if (durationMs > 0L) {
                        ((seekStepSeconds.coerceIn(5L, 30L) * 1000f) / durationMs.toFloat()).coerceIn(0.001f, 0.05f)
                    } else 0.02f
                    SlimPlayerSeekBar(
                        fraction = vodFraction,
                        bufferedFraction = vodBufferedFraction,
                        enabled = true,
                        activeStartColor = TiviMateFocusAccent,
                        activeEndColor = TiviMateFocusAccent,
                        thumbRingColor = TiviMateHighlightBar,
                        isDragging = isDraggingSlider,
                        compact = isDockedSplitMode,
                        dpadStepFraction = vodStepFraction,
                        dpadCommitDelayMs = 550L,
                        onDpadInteraction = onSeekBarInteraction,
                        downFocusRequester = playPauseFocusRequester,
                        seekBarFocusRequester = seekBarFocusRequester,
                        onValueChange = { f -> onSliderChange((f * durationMs).toLong()) },
                        onValueChangeFinished = onSliderFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider"),
                    )
                }

                if (!isDockedSplitMode) {
                    HorizontalDivider(
                        color = TiviMateDivider.copy(alpha = 0.65f),
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 0.dp),
                    )
                }

                // SECTION 3: Authentic TiviMate v5.x Unified Horizontal Bottom Control Row
                // Transport controls (Prev / Rewind / Play-Pause / Forward / Next) + Action chips all inline!
                val controlScrollState = rememberScrollState()
                val upToSeekMod = if (seekBarFocusRequester != null) {
                    Modifier.focusProperties { up = seekBarFocusRequester }
                } else {
                    Modifier
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(controlScrollState),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isDockedSplitMode) 2.dp else 4.dp),
                ) {
                    // Prev Channel / Episode
                    TiviMateTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_channel),
                        onClick = onPreviousChannel,
                        modifier = Modifier
                            .then(if (prevButtonFocusRequester != null) Modifier.focusRequester(prevButtonFocusRequester) else Modifier)
                            .then(upToSeekMod)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown &&
                                    event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT &&
                                    onLeftFromPrev != null
                                ) {
                                    onLeftFromPrev()
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("player_prev_button"),
                    )

                    if (canSeekTransport) {
                        TiviMateTransportButton(
                            icon = Icons.Rounded.Replay10,
                            contentDescription = stringResource(R.string.cd_rewind),
                            onClick = onRewindStep,
                            modifier = Modifier
                                .then(if (rewindButtonFocusRequester != null) Modifier.focusRequester(rewindButtonFocusRequester) else Modifier)
                                .then(upToSeekMod),
                        )
                    }

                    // Clean, flat TiviMate Play / Pause button (no floating center circle, no weird pattern)
                    TiviMateTransportButton(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        primary = true,
                        isBuffering = isBuffering,
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .then(if (playPauseFocusRequester != null) Modifier.focusRequester(playPauseFocusRequester) else Modifier)
                            .then(upToSeekMod)
                            .testTag("player_play_pause_button"),
                    )

                    if (canSeekTransport) {
                        TiviMateTransportButton(
                            icon = Icons.Rounded.Forward10,
                            contentDescription = stringResource(R.string.cd_forward),
                            onClick = onForwardStep,
                            modifier = Modifier
                                .then(if (forwardButtonFocusRequester != null) Modifier.focusRequester(forwardButtonFocusRequester) else Modifier)
                                .then(upToSeekMod),
                        )
                    }

                    // Next Channel / Episode
                    TiviMateTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_channel),
                        onClick = onNextChannel,
                        modifier = Modifier
                            .then(if (nextButtonFocusRequester != null) Modifier.focusRequester(nextButtonFocusRequester) else Modifier)
                            .then(upToSeekMod)
                            .testTag("player_next_button"),
                    )

                    // Subtle TiviMate vertical hairline separating transport from quick actions
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(TiviMateDivider),
                    )

                    if (showChannelsButton && onOpenChannels != null) {
                        DockActionChip(
                            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            label = stringResource(R.string.channel_drawer_button_label),
                            contentDescription = stringResource(R.string.cd_channel_list),
                            highlighted = false,
                            onClick = onOpenChannels,
                            modifier = upToSeekMod.testTag("player_channels_dock_button"),
                        )
                    }

                    if (showEpgButton && onToggleEpgDrawer != null && !isDockedSplitMode) {
                        DockActionChip(
                            icon = Icons.Rounded.EventNote,
                            label = stringResource(R.string.epg_button_label),
                            contentDescription = stringResource(R.string.cd_toggle_epg),
                            highlighted = epgDrawerOpen,
                            onClick = onToggleEpgDrawer,
                            modifier = upToSeekMod.testTag("player_epg_button"),
                        )
                    }

                    DockActionChip(
                        icon = if (hasSubtitles) Icons.Rounded.Subtitles else Icons.Rounded.Translate,
                        label = langLabel,
                        contentDescription = stringResource(R.string.cd_language),
                        highlighted = langHighlighted,
                        onClick = onOpenTracks,
                        modifier = upToSeekMod.testTag("player_language_button"),
                    )

                    DockActionChip(
                        icon = Icons.Rounded.AspectRatio,
                        label = aspectLabel,
                        contentDescription = stringResource(R.string.cd_aspect),
                        highlighted = aspectHighlighted,
                        onClick = onCycleAspect,
                        modifier = upToSeekMod.testTag("player_aspect_button"),
                    )

                    if (canTimeshiftLive && onOpenTimeJump != null) {
                        DockActionChip(
                            icon = Icons.Rounded.Schedule,
                            label = stringResource(R.string.live_time_jump_button),
                            contentDescription = stringResource(R.string.cd_live_time_jump),
                            highlighted = isCatchUpActive,
                            onClick = onOpenTimeJump,
                            modifier = upToSeekMod.testTag("player_time_jump_button"),
                        )
                    }

                    if (isCatchUpActive && onReturnToLive != null) {
                        val returnInteraction = remember { MutableInteractionSource() }
                        val returnFocused by returnInteraction.collectIsFocusedAsState()
                        Box(
                            modifier = upToSeekMod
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
                                color = if (returnFocused) TiviMateHighlightBar else LivePulseRed.copy(alpha = 0.85f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LiveTv,
                                        contentDescription = stringResource(R.string.catchup_return_live),
                                        tint = if (returnFocused) TiviMateHighlightContent else Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.catchup_return_live),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (returnFocused) TiviMateHighlightContent else Color.White,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    if (isSeekableVod && !isDockedSplitMode) {
                        DockActionChip(
                            icon = Icons.Rounded.Speed,
                            label = formatPlaybackSpeed(playbackSpeed),
                            contentDescription = stringResource(R.string.cd_playback_speed),
                            highlighted = playbackSpeed != 1f,
                            onClick = onCycleSpeed,
                            modifier = upToSeekMod.testTag("player_playback_speed_button"),
                        )
                    }

                    if (isDockedSplitMode && videoQualityText.isNotBlank()) {
                        Spacer(Modifier.width(4.dp))
                        VideoQualityPill(
                            qualityText = videoQualityText.replace(" • ", "·").replace(" FPS", "fps"),
                            modifier = Modifier.testTag("player_quality_pill"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TiviMateTransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    isBuffering: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val containerColor = when {
        isFocused -> TiviMateHighlightBar
        primary -> Color(0xFF1D2C3E)
        else -> Color.Transparent
    }
    val iconColor = when {
        isFocused -> TiviMateHighlightContent
        primary -> Color.White
        else -> Color(0xFFD6E3F0)
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = if (primary) 42.dp else 36.dp, height = 32.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            if (isBuffering && primary) {
                CircularProgressIndicator(
                    color = iconColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconColor,
                    modifier = Modifier.size(if (primary) 22.dp else 19.dp),
                )
            }
        }
    }
}

@Composable
private fun TiviMateTechBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(3.dp),
        color = Color(0xFF15202D),
        border = BorderStroke(0.75.dp, Color(0xFF283B50)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = Color(0xFFABC0D6),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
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
    bufferedFraction: Float? = null,
    compact: Boolean = false,
    dpadStepFraction: Float = 0.02f,
    dpadCommitDelayMs: Long = 550L,
    onDpadInteraction: () -> Unit = {},
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    seekBarFocusRequester: FocusRequester? = null,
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
            delay(dpadCommitDelayMs)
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
        targetValue = if (activeVisual) 5.dp else 3.5.dp,
        animationSpec = tween(durationMillis = 100),
        label = "seek_track_height",
    )
    val thumbOuterRadius by animateDpAsState(
        targetValue = if (activeVisual) 7.5.dp else 5.dp,
        animationSpec = tween(durationMillis = 100),
        label = "seek_thumb_outer",
    )
    val thumbInnerRadius by animateDpAsState(
        targetValue = if (activeVisual) 5.dp else 3.5.dp,
        animationSpec = tween(durationMillis = 100),
        label = "seek_thumb_inner",
    )
    val glowRadius by animateDpAsState(
        targetValue = if (activeVisual) 11.dp else 6.dp,
        animationSpec = tween(durationMillis = 100),
        label = "seek_thumb_glow",
    )

    val focusBorderColor = TiviMateHighlightBar.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .height(if (compact) 16.dp else 20.dp)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (isFocused && enabled) {
                    Modifier
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.25.dp, focusBorderColor, RoundedCornerShape(4.dp))
                } else {
                    Modifier
                }
            )
            .then(if (seekBarFocusRequester != null) Modifier.focusRequester(seekBarFocusRequester) else Modifier)
            .focusProperties {
                if (upFocusRequester != null) {
                    up = upFocusRequester
                }
                if (downFocusRequester != null) {
                    down = downFocusRequester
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
                                    repeat >= 18 -> 30f
                                    repeat >= 10 -> 15f
                                    repeat >= 4 -> 5f
                                    repeat >= 1 -> 2f
                                    else -> 1f
                                }
                                val step = (latestStepFraction * boost).coerceIn(0.0001f, 0.08f)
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
                                    repeat >= 18 -> 30f
                                    repeat >= 10 -> 15f
                                    repeat >= 4 -> 5f
                                    repeat >= 1 -> 2f
                                    else -> 1f
                                }
                                val step = (latestStepFraction * boost).coerceIn(0.0001f, 0.08f)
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
                color = Color(0xFF29384B).copy(alpha = if (enabled) 0.92f else 0.72f),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )

            // TV buffered-ahead track (visibly grows while paused on TV)
            val clampedBuffered = bufferedFraction?.coerceIn(clamped, 1f)
            if (clampedBuffered != null && clampedBuffered > clamped) {
                val bufferedX = startX + (endX - startX) * clampedBuffered
                drawLine(
                    color = TiviMateBufferFill.copy(alpha = 0.80f),
                    start = Offset(startX, centerY),
                    end = Offset(bufferedX, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = (strokePx * 0.65f).coerceAtLeast(2.dp.toPx()),
                    center = Offset(bufferedX, centerY),
                )
            }

            // Active played track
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
            } else if (clamped > 0f) {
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
private val DockChipShape = RoundedCornerShape(4.dp)
private val DockChipGlassFill = Color.White.copy(alpha = 0.06f)
private val DockChipGlassBorder = Color.Transparent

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
    val containerColor = when {
        isFocused -> TiviMateHighlightBar
        highlighted -> TiviMateFocusFill
        else -> Color.Transparent
    }
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        highlighted -> Color(0xFF63B8FF)
        else -> Color(0xFFD6E2F0)
    }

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
            color = containerColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (isFocused || highlighted) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = fgColor,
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

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(LivePulseRed.copy(alpha = 0.18f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(LivePulseRed.copy(alpha = pulseAlpha)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            ),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
internal fun VideoQualityPill(
    qualityText: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(3.dp),
        color = Color(0xFF15202D),
        border = BorderStroke(0.75.dp, Color(0xFF283B50)),
    ) {
        Text(
            text = qualityText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = Color(0xFFC2D4E6),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
internal fun NetworkSpeedPill(
    speedText: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(94.dp),
        shape = RoundedCornerShape(3.dp),
        color = Color(0xFF15202D),
        border = BorderStroke(0.75.dp, Color(0xFF283B50)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Anlık indirme hızı",
                tint = Color(0xFF7EC4FF),
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = speedText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFC2D4E6),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
internal fun PlayerBufferingOverlay(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = GlassSurfaceDock,
        border = BorderStroke(1.dp, GlassBorderLight),
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                trackColor = Color.White.copy(alpha = 0.16f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp),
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
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Text(stringResource(R.string.player_back), color = Color.White)
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEAF1F9),
                        contentColor = Color(0xFF0E1621),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.player_retry),
                        color = Color(0xFF0E1621),
                        fontWeight = FontWeight.SemiBold,
                    )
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
    val base = when {
        turkishName.isNotBlank() && rawLabel.isNotBlank() && !rawLabel.contains(turkishName, ignoreCase = true) ->
            "$turkishName ($rawLabel)"
        turkishName.isNotBlank() -> turkishName
        rawLabel.isNotBlank() -> rawLabel
        else -> fallback
    }
    val isForced = (format.selectionFlags and androidx.media3.common.C.SELECTION_FLAG_FORCED) != 0
    return if (isForced && !base.contains("forced", ignoreCase = true) && !base.contains("zorunlu", ignoreCase = true)) {
        "$base (Forced)"
    } else {
        base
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
    val days = totalMin / (24L * 60L)
    val hours = (totalMin % (24L * 60L)) / 60L
    val mins = totalMin % 60L
    return when {
        days > 0L && hours > 0L -> "${days}g ${hours} sa"
        days > 0L -> "${days}g"
        hours > 0L && mins > 0L -> "${hours} sa ${mins} dk"
        hours > 0L -> "${hours} sa"
        totalMin > 0L -> "${totalMin} dk"
        else -> "${(behindMs / 1000L).coerceAtLeast(1L)} sn"
    }
}

internal fun formatLiveWallClock(targetEpochMs: Long, nowEpochMs: Long): String {
    val calNow = java.util.Calendar.getInstance().apply { timeInMillis = nowEpochMs }
    val calTarget = java.util.Calendar.getInstance().apply { timeInMillis = targetEpochMs }
    val dayDiff = ((calNow.apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis - java.util.Calendar.getInstance().apply {
        timeInMillis = targetEpochMs
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
    val hhmm = FormatUtils.formatEpgTime(calTarget.timeInMillis)
    return when {
        dayDiff <= 0 -> hhmm
        dayDiff == 1 -> "Dün $hhmm"
        else -> "${dayDiff}g önce $hhmm"
    }
}

@Composable
internal fun PlayerTimeJumpDialog(
    currentWallMs: Long,
    nowMs: Long,
    maxWindowMs: Long,
    onJumpToEpoch: (Long) -> Unit,
    onReturnToLive: () -> Unit,
    onDismiss: () -> Unit,
) {
    val safeNowMs = remember(nowMs) { nowMs.coerceAtLeast(System.currentTimeMillis()) }
    val minEpochMs = remember(safeNowMs, maxWindowMs) {
        safeNowMs - maxWindowMs.coerceAtLeast(60_000L)
    }
    val initialCal = remember(currentWallMs, safeNowMs, minEpochMs) {
        val start = currentWallMs.coerceIn(minEpochMs, safeNowMs - 60_000L)
        java.util.Calendar.getInstance().apply { timeInMillis = start }
    }
    val nowStartOfDayMs = remember(safeNowMs) {
        java.util.Calendar.getInstance().apply {
            timeInMillis = safeNowMs
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val maxDayBack = remember(safeNowMs, minEpochMs) {
        val minStartOfDay = java.util.Calendar.getInstance().apply {
            timeInMillis = minEpochMs
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        ((nowStartOfDayMs - minStartOfDay) / (24L * 60L * 60L * 1000L)).toInt().coerceIn(0, 7)
    }
    val initialDayBack = remember(initialCal, nowStartOfDayMs, maxDayBack) {
        val selStartOfDay = java.util.Calendar.getInstance().apply {
            timeInMillis = initialCal.timeInMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        ((nowStartOfDayMs - selStartOfDay) / (24L * 60L * 60L * 1000L)).toInt().coerceIn(0, maxDayBack)
    }

    var dayBack by remember { mutableIntStateOf(initialDayBack) }
    var hour by remember { mutableIntStateOf(initialCal.get(java.util.Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(initialCal.get(java.util.Calendar.MINUTE)) }

    val selectedEpochMs = remember(dayBack, hour, minute, nowStartOfDayMs) {
        java.util.Calendar.getInstance().apply {
            timeInMillis = nowStartOfDayMs - dayBack * 24L * 60L * 60L * 1000L
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val clampedEpochMs = selectedEpochMs.coerceIn(minEpochMs, safeNowMs - 30_000L)
    val isInFuture = selectedEpochMs > safeNowMs - 30_000L
    val isTooOld = selectedEpochMs < minEpochMs

    val confirmFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { confirmFocusRequester.requestFocus() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF101522),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = stringResource(R.string.live_time_jump_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Quick jump presets
                val presets = remember(maxWindowMs) {
                    buildList {
                        add("-5 dk" to 5L * 60_000L)
                        add("-15 dk" to 15L * 60_000L)
                        add("-30 dk" to 30L * 60_000L)
                        add("-1 sa" to 60L * 60_000L)
                        if (maxWindowMs >= 3L * 3_600_000L) add("-3 sa" to 3L * 3_600_000L)
                        if (maxWindowMs >= 12L * 3_600_000L) add("-12 sa" to 12L * 3_600_000L)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.take(3).forEach { (label, offsetMs) ->
                        TimeJumpPresetButton(
                            label = label,
                            onClick = { onJumpToEpoch((safeNowMs - offsetMs).coerceAtLeast(minEpochMs)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.drop(3).forEach { (label, offsetMs) ->
                        TimeJumpPresetButton(
                            label = label,
                            onClick = { onJumpToEpoch((safeNowMs - offsetMs).coerceAtLeast(minEpochMs)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TimeJumpPresetButton(
                        label = stringResource(R.string.live_badge),
                        highlighted = true,
                        onClick = onReturnToLive,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                // Day selector row (if archive spans > 1 day)
                if (maxDayBack > 0) {
                    val dayLabel = when (dayBack) {
                        0 -> stringResource(R.string.live_time_jump_day_today)
                        1 -> stringResource(R.string.live_time_jump_day_yesterday)
                        2 -> stringResource(R.string.live_time_jump_day_two_ago)
                        else -> "$dayBack gün önce"
                    }
                    TimeStepperRow(
                        label = "Gün",
                        valueText = dayLabel,
                        onDecrement = { dayBack = (dayBack + 1).coerceAtMost(maxDayBack) },
                        onIncrement = { dayBack = (dayBack - 1).coerceAtLeast(0) },
                        decrementLabel = "Önceki gün",
                        incrementLabel = "Sonraki gün",
                    )
                }

                // Hour stepper row
                TimeStepperRow(
                    label = "Saat",
                    valueText = String.format(Locale.US, "%02d", hour),
                    onDecrement = { hour = (hour + 23) % 24 },
                    onIncrement = { hour = (hour + 1) % 24 },
                    decrementLabel = "Saati azalt",
                    incrementLabel = "Saati artır",
                )

                // Minute stepper row (1-minute precision between - and +)
                TimeStepperRow(
                    label = "Dakika",
                    valueText = String.format(Locale.US, "%02d", minute),
                    onDecrement = { minute = (minute + 59) % 60 },
                    onIncrement = { minute = (minute + 1) % 60 },
                    decrementLabel = "Dakikayı 1 azalt",
                    incrementLabel = "Dakikayı 1 artır",
                )

                val summaryText = when {
                    isInFuture -> "Seçilen saat henüz yayınlanmadı — en yakın zamana gidilecek."
                    isTooOld -> "Seçilen saat arşiv sınırından eski — en eski kayda gidilecek."
                    else -> "${formatLiveWallClock(clampedEpochMs, safeNowMs)}  •  -${formatBehindLiveLabel((safeNowMs - clampedEpochMs).coerceAtLeast(0L))}"
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (isInFuture || isTooOld) Color(0xFFFFB74D) else MaterialTheme.colorScheme.secondary,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp)),
            ) {
                Text(text = stringResource(R.string.cancel_action), color = Color.White.copy(alpha = 0.8f))
            }
        },
        confirmButton = {
            Button(
                onClick = { onJumpToEpoch(clampedEpochMs) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .focusRequester(confirmFocusRequester)
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    .testTag("player_time_jump_confirm"),
            ) {
                Text(text = stringResource(R.string.live_time_jump_confirm))
            }
        },
    )
}

@Composable
private fun TimeJumpPresetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) LivePulseRed.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, if (highlighted) Color.White.copy(alpha = 0.3f) else GlassBorderLight),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decrementLabel: String,
    incrementLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White.copy(alpha = 0.85f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .tvFocusHighlight(shape = CircleShape)
                    .clickable(onClick = onDecrement),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, GlassBorderLight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = decrementLabel,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 68.dp),
            )
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .tvFocusHighlight(shape = CircleShape)
                    .clickable(onClick = onIncrement),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, GlassBorderLight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = incrementLabel,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
