package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.BrowseMediaPreview
import com.example.data.ChannelItem
import com.example.data.EpgProgram
import com.example.ui.components.FormatUtils
import com.example.ui.components.LocalFavoriteMenuRequester
import com.example.ui.components.tvAwareClickable
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.TiviMateEpgBorder
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMateNowLine
import com.example.ui.theme.TiviMateRowBg
import com.example.ui.theme.TiviMateSelectedRowBg
import java.util.Calendar
import java.util.Locale

internal const val EPG_GRID_WINDOW_MS = 2L * 60L * 60L * 1000L // 2-hour horizontal EPG window (4 x 30m)

internal fun computeEpgWindowStartMs(nowMs: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMs
        val minute = get(Calendar.MINUTE)
        set(Calendar.MINUTE, if (minute < 30) 0 else 30)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/**
 * Authentic TiviMate v5.x Movies & Series Hero Backdrop Panel:
 * - Right-aligned backdrop artwork fading smoothly into the matte charcoal-slate canvas
 * - Bold white title, crisp light-gray rating box badge, year/duration/genre metadata,
 *   cast & director lines, 3-line plot summary, and category breadcrumb right above the poster grid.
 */
@Composable
internal fun TiviMateVodHeroBackdrop(
    item: ChannelItem?,
    preview: BrowseMediaPreview?,
    categoryBreadcrumb: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val activePreview = if (preview != null && item != null && preview.itemId == item.id) preview else null
    val title = activePreview?.title?.ifBlank { item?.title.orEmpty() } ?: item?.title.orEmpty()
    val ratingRaw = activePreview?.rating?.ifBlank { item?.rating.orEmpty() } ?: item?.rating.orEmpty()
    val releaseYear = activePreview?.releaseYear?.ifBlank { item?.releaseYear.orEmpty() } ?: item?.releaseYear.orEmpty()
    val durationHuman = remember(activePreview?.durationText) {
        FormatUtils.formatDurationHumanTr(activePreview?.durationText.orEmpty())
    }
    val genre = activePreview?.genre?.ifBlank { item?.groupName.orEmpty() } ?: item?.groupName.orEmpty()
    val cast = activePreview?.cast.orEmpty()
    val director = activePreview?.director.orEmpty()
    val plot = activePreview?.plot?.ifBlank { item?.plot.orEmpty() } ?: item?.plot.orEmpty()
    val artworkUrl = activePreview?.backdropUrl?.ifBlank {
        activePreview.posterUrl.ifBlank { item?.logoUrl.orEmpty() }
    } ?: item?.logoUrl.orEmpty()

    val heroHeight = if (compact) 136.dp else 206.dp
    val canvasBg = MidnightCanvas
    val context = LocalContext.current
    val artRequest = remember(context, artworkUrl) {
        if (artworkUrl.isBlank()) null else {
            ImageRequest.Builder(context)
                .data(artworkUrl)
                .crossfade(true)
                .build()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .background(canvasBg),
        ) {
            // Right-aligned cinematic backdrop fading seamlessly into left & bottom canvas
            if (artRequest != null) {
                AsyncImage(
                    model = artRequest,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.56f)
                        .fillMaxHeight(),
                )
            }
            // Smooth horizontal blend from solid canvas left into backdrop right
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to canvasBg,
                            0.44f to canvasBg,
                            0.64f to canvasBg.copy(alpha = 0.72f),
                            0.84f to canvasBg.copy(alpha = 0.25f),
                            1.0f to Color.Transparent,
                        )
                    ),
            )
            // Smooth bottom blend into poster grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, canvasBg)
                        )
                    ),
            )

            // Foreground title, score box, metadata, cast/director, and plot
            Column(
                modifier = Modifier
                    .fillMaxWidth(if (compact) 0.80f else 0.74f)
                    .fillMaxHeight()
                    .padding(
                        start = if (compact) 12.dp else 18.dp,
                        end = 12.dp,
                        top = if (compact) 8.dp else 14.dp,
                        bottom = 6.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall).copy(
                            fontSize = if (compact) 17.sp else 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Rating box + Year • Duration • Genre row
                val scoreDouble = ratingRaw.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
                val metaText = remember(releaseYear, durationHuman, genre) {
                    buildList {
                        if (releaseYear.isNotBlank()) add(releaseYear)
                        if (durationHuman.isNotBlank()) add(durationHuman)
                        if (genre.isNotBlank()) add(genre)
                    }.joinToString("  •  ")
                }
                if (scoreDouble != null || metaText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (scoreDouble != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFE5ECF4))
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", scoreDouble.coerceIn(0.0, 10.0)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = TiviMateHighlightContent,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (metaText.isNotBlank()) {
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (compact) 11.5.sp else 13.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color(0xFFD0DCE8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (!compact && cast.isNotBlank()) {
                    Text(
                        text = "Oyuncular: $cast",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color(0xFFC5D2E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!compact && director.isNotBlank()) {
                    Text(
                        text = "Yönetmen: $director",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color(0xFFC5D2E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (plot.isNotBlank()) {
                    Text(
                        text = plot,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 11.5.sp else 13.sp,
                            lineHeight = if (compact) 15.sp else 18.sp,
                        ),
                        color = Color(0xFFE5ECF4),
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Category breadcrumb row cleanly above the poster grid (e.g. "EkoTV • TR/Film Vizyon Filmler")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 12.dp else 18.dp,
                    end = if (compact) 12.dp else 18.dp,
                    top = 4.dp,
                    bottom = if (compact) 6.dp else 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "EkoTV  •  $categoryBreadcrumb",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Authentic TiviMate v5.x Live TV Top Row:
 * - Left: Rounded 16:9 Live Preview Window (embeds live ExoPlayer video surface when docked,
 *   or sleek channel preview artwork when idle).
 * - Right: Rounded bordered Program Info Card with current program title, time range,
 *   slim progress bar, remaining minutes, description, favorite star & category breadcrumb.
 */
@Composable
internal fun TiviMateLiveTopShowcase(
    focusedChannel: ChannelItem?,
    programs: List<EpgProgram>,
    categoryName: String,
    nowMs: Long,
    compact: Boolean,
    embeddedLiveVideoPreview: (@Composable () -> Unit)?,
    onPlayFocusedChannel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentProgram = remember(programs, nowMs) {
        programs.firstOrNull { it.isCurrentlyAiring(nowMs) }
    }
    val topHeight = if (compact) 114.dp else 174.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(topHeight)
            .padding(
                start = if (compact) 8.dp else 12.dp,
                end = if (compact) 8.dp else 14.dp,
                top = if (compact) 6.dp else 10.dp,
                bottom = if (compact) 4.dp else 8.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        // Left 16:9 Live Video Preview Window
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0F16))
                .border(1.dp, TiviMateEpgBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .clickable(enabled = embeddedLiveVideoPreview == null && focusedChannel != null) {
                    onPlayFocusedChannel()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (embeddedLiveVideoPreview != null) {
                embeddedLiveVideoPreview()
            } else if (focusedChannel != null) {
                val context = LocalContext.current
                val logoReq = remember(context, focusedChannel.logoUrl) {
                    if (focusedChannel.logoUrl.isBlank()) null else {
                        ImageRequest.Builder(context)
                            .data(focusedChannel.logoUrl)
                            .size(220, 140)
                            .crossfade(false)
                            .build()
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF151F2D), Color(0xFF0D141D))
                            )
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 42.dp else 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (logoReq != null) {
                            AsyncImage(
                                model = logoReq,
                                contentDescription = focusedChannel.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                            )
                        } else {
                            Text(
                                text = FormatUtils.initials(focusedChannel.title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF131A23),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = focusedChannel.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFD8E3EF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Right Bordered Program Info Card (matches TiviMate Photo 1 exactly)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF18212D),
            border = BorderStroke(1.dp, TiviMateEpgBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            ) {
                // Row 1: Program Title on left, Star icon on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = currentProgram?.title?.ifBlank { focusedChannel?.title.orEmpty() }
                            ?: focusedChannel?.title.orEmpty(),
                        style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge).copy(
                            fontSize = if (compact) 15.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (focusedChannel?.favorite == true) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.nav_favorites),
                        tint = if (focusedChannel?.favorite == true) Color(0xFFFFCA28) else Color(0xFFC5D2E0),
                        modifier = Modifier.size(if (compact) 17.dp else 20.dp),
                    )
                }

                // Row 2: Time range + slim progress bar + remaining minutes | Breadcrumb on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (currentProgram != null &&
                        currentProgram.startTimestampMs > 0L &&
                        currentProgram.stopTimestampMs > currentProgram.startTimestampMs
                    ) {
                        val rangeText = "${FormatUtils.formatEpgTime(currentProgram.startTimestampMs)} – ${FormatUtils.formatEpgTime(currentProgram.stopTimestampMs)}"
                        val progress = currentProgram.progressFraction(nowMs)
                        val remainingMin = ((currentProgram.stopTimestampMs - nowMs).coerceAtLeast(0L) / 60_000L).toInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = rangeText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (compact) 11.sp else 13.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFFE0E8F2),
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (compact) 48.dp else 72.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.24f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .background(Color.White),
                                )
                            }
                            Text(
                                text = "$remainingMin dk.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (compact) 11.sp else 13.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFFD5DFEC),
                                maxLines = 1,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.live_badge),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TiviMateFocusAccent,
                            maxLines = 1,
                        )
                    }

                    if (!compact) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "EkoTV  •  $categoryName",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color(0xFFD2DCE8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }

                // Row 3: Program description
                val desc = currentProgram?.description.orEmpty()
                if (desc.isNotBlank()) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 11.sp else 13.sp,
                            lineHeight = if (compact) 14.sp else 17.sp,
                        ),
                        color = Color(0xFFCED8E5),
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Authentic TiviMate v5.x EPG Timeline Ruler:
 * Left: "1 Ocak Cum 20:18" | Right: 20:00, 20:30, 21:00, 21:30 with sky-blue "now" dot.
 */
@Composable
internal fun TiviMateEpgTimeRuler(
    nowMs: Long,
    windowStartMs: Long,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val dateHeader = remember(nowMs / 60_000L) {
        FormatUtils.formatTiviMateDateTime(nowMs)
    }
    val nowFraction = ((nowMs - windowStartMs).toFloat() / EPG_GRID_WINDOW_MS.toFloat()).coerceIn(0f, 1f)
    val slotLabels = remember(windowStartMs) {
        (0 until 4).map { idx ->
            FormatUtils.formatEpgTime(windowStartMs + idx * 30L * 60_000L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (compact) 10.dp else 14.dp,
                end = if (compact) 8.dp else 14.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dateHeader,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 12.sp else 13.5.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = Color(0xFFE2EAF3),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.35f),
        )
        Spacer(Modifier.width(8.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(0.65f)
                .height(22.dp),
        ) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                slotLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color(0xFFD5DFEC),
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            // Sky-blue circular "now" dot perched cleanly on the bottom edge of the ruler
            val dotX = maxWidth * nowFraction
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (dotX - 3.dp).coerceAtLeast(0.dp), y = 2.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(TiviMateNowLine),
            )
        }
    }
}

/**
 * Authentic TiviMate v5.x Live Channel + Horizontal EPG Program Row:
 * - Left (35%): Tabular number + crisp white rounded-square logo tile + channel name +
 *   sky-cyan ▶ indicator (when playing) + catch-up icon. Subtle slate highlight when focused.
 * - Right (65%): Rounded charcoal-slate EPG cells (1dp border), turning into the signature
 *   bright off-white pill (#EAEFF5) with dark charcoal ink (#121922) when focused!
 * - Crossed by the continuous vertical sky-blue "now" hairline.
 */
@Composable
internal fun TiviMateLiveEpgRow(
    channel: ChannelItem,
    channelNumber: Int,
    programs: List<EpgProgram>,
    nowMs: Long,
    windowStartMs: Long,
    isPlaying: Boolean,
    compact: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onFocused: () -> Unit,
    cardFocusModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val latestOnFocused by rememberUpdatedState(onFocused)
    val favoriteMenuRequester = LocalFavoriteMenuRequester.current
    var isFocused by remember { mutableStateOf(false) }

    val windowEndMs = windowStartMs + EPG_GRID_WINDOW_MS
    val nowFraction = ((nowMs - windowStartMs).toFloat() / EPG_GRID_WINDOW_MS.toFloat()).coerceIn(0f, 1f)

    // Build visible EPG cells within the 2-hour window
    val visibleCells = remember(programs, windowStartMs, windowEndMs) {
        val overlapping = programs.filter { prog ->
            prog.startTimestampMs > 0L &&
                prog.stopTimestampMs > prog.startTimestampMs &&
                prog.stopTimestampMs > windowStartMs &&
                prog.startTimestampMs < windowEndMs
        }.sortedBy { it.startTimestampMs }

        if (overlapping.isEmpty()) {
            emptyList()
        } else {
            val out = mutableListOf<Pair<EpgProgram, Float>>()
            var cursor = windowStartMs
            for (prog in overlapping) {
                val segStart = prog.startTimestampMs.coerceAtLeast(cursor)
                val segEnd = prog.stopTimestampMs.coerceAtMost(windowEndMs)
                if (segEnd > segStart) {
                    val weight = ((segEnd - segStart).toFloat() / EPG_GRID_WINDOW_MS.toFloat()).coerceAtLeast(0.10f)
                    out.add(prog to weight)
                    cursor = segEnd
                }
                if (cursor >= windowEndMs) break
            }
            out
        }
    }

    val rowHeight = if (compact) 42.dp else 46.dp
    val leftBg = when {
        isFocused || isPlaying -> TiviMateSelectedRowBg
        else -> Color.Transparent
    }
    val context = LocalContext.current
    val logoReq = remember(context, channel.logoUrl) {
        if (channel.logoUrl.isBlank()) null else {
            ImageRequest.Builder(context)
                .data(channel.logoUrl)
                .size(96, 96)
                .crossfade(false)
                .build()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight)
            .padding(horizontal = if (compact) 8.dp else 12.dp)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
                if (state.isFocused) {
                    latestOnFocused()
                }
            }
            .then(cardFocusModifier)
            .tvAwareClickable(
                onClick = onPlay,
                onLongClick = {
                    if (favoriteMenuRequester != null) {
                        favoriteMenuRequester(channel)
                    } else {
                        onToggleFavorite()
                    }
                },
            )
            .testTag("live_grid_card_${channel.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Channel Column (Number + White Logo Box + Name + Play / Catch-Up icons)
        Row(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(leftBg)
                .padding(horizontal = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = channelNumber.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFD5DFEC),
                maxLines = 1,
                modifier = Modifier.width(if (compact) 24.dp else 30.dp),
            )
            Box(
                modifier = Modifier
                    .size(if (compact) 28.dp else 34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                if (logoReq != null) {
                    AsyncImage(
                        model = logoReq,
                        contentDescription = channel.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.5.dp),
                    )
                } else {
                    Text(
                        text = FormatUtils.initials(channel.title),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF131A23),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
            Text(
                text = channel.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (compact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isPlaying) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = TiviMateFocusAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (channel.tvArchive) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = stringResource(R.string.catchup_badge_short),
                    tint = Color(0xFFD0DCEB),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Right EPG Program Cells + continuous vertical sky-blue "now" hairline
        BoxWithConstraints(
            modifier = Modifier
                .weight(0.65f)
                .fillMaxHeight(),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (visibleCells.isEmpty()) {
                    // Single full-width EPG bar (turns bright off-white on focus!)
                    val fallbackTitle = programs.firstOrNull { it.isCurrentlyAiring(nowMs) }?.title
                        ?.ifBlank { null }
                        ?: channel.title
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isFocused) TiviMateHighlightBar else TiviMateRowBg)
                            .border(
                                width = 1.dp,
                                color = if (isFocused) TiviMateHighlightBar else TiviMateEpgBorder,
                                shape = RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = fallbackTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (compact) 12.5.sp else 14.sp,
                                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isFocused) TiviMateHighlightContent else Color(0xFFE3EAF2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    visibleCells.forEachIndexed { cellIdx, (prog, weightFraction) ->
                        val isPrimaryCell = cellIdx == 0
                        val cellFocused = isFocused && isPrimaryCell
                        Box(
                            modifier = Modifier
                                .weight(weightFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (cellFocused) TiviMateHighlightBar else TiviMateRowBg)
                                .border(
                                    width = 1.dp,
                                    color = if (cellFocused) TiviMateHighlightBar else TiviMateEpgBorder,
                                    shape = RoundedCornerShape(6.dp),
                                )
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = prog.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = if (compact) 12.sp else 13.5.sp,
                                    fontWeight = if (cellFocused) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (cellFocused) TiviMateHighlightContent else Color(0xFFE3EAF2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Continuous vertical sky-blue "now" line crossing every EPG row (matches Photos 1, 2, 3)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.25.dp)
                    .offset(x = (maxWidth * nowFraction).coerceIn(0.dp, (maxWidth - 2.dp).coerceAtLeast(0.dp)))
                    .background(TiviMateNowLine.copy(alpha = 0.85f)),
            )
        }
    }
}
