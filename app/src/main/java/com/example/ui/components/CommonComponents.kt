package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ChannelItem
import com.example.data.StreamContentType
import com.example.ui.theme.LivePulseRed
import kotlin.math.abs

private fun posterGradientPair(title: String): Pair<Color, Color> {
    val palettePairs = listOf(
        Color(0xFFFF6B3D) to Color(0xFF6E2212),
        Color(0xFF2EE6C5) to Color(0xFF0A4E47),
        Color(0xFFF5B841) to Color(0xFF664308),
        Color(0xFF6B8AFF) to Color(0xFF1D2E6F),
        Color(0xFFFF5C8A) to Color(0xFF6E1631),
    )
    return palettePairs[abs(title.hashCode()) % palettePairs.size]
}

@Composable
fun ChannelLogo(
    title: String,
    logoUrl: String,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier,
) {
    val pair = posterGradientPair(title)
    val corner = (size * 0.25f).coerceIn(6.dp, 10.dp)
    val shape = RoundedCornerShape(corner)
    val context = LocalContext.current
    val request = remember(context, logoUrl) {
        if (logoUrl.isBlank()) null else {
            ImageRequest.Builder(context)
                .data(logoUrl)
                .size(96, 96)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(pair.first.copy(alpha = 0.28f), pair.second.copy(alpha = 0.56f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = FormatUtils.initials(title),
            style = if (size <= 32.dp) {
                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            },
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
            )
        }
    }
}

@Composable
fun PosterThumbnail(
    title: String,
    posterUrl: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val pair = posterGradientPair(title)
    val shape = RoundedCornerShape(cornerRadius)
    val context = LocalContext.current
    val request = remember(context, posterUrl) {
        if (posterUrl.isBlank()) null else {
            ImageRequest.Builder(context)
                .data(posterUrl)
                .size(280, 420)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        pair.first.copy(alpha = 0.34f),
                        pair.second.copy(alpha = 0.85f),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = FormatUtils.initials(title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun ImdbRatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val score = rating.replace(',', '.').toDoubleOrNull() ?: return
    if (score <= 0.0) return
    val formatted = String.format(java.util.Locale.US, "%.1f", score.coerceIn(0.0, 10.0))
    val gold = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
        color = Color(0xFF0B0D12).copy(alpha = 0.82f),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "IMDb $formatted",
                tint = gold,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
            )
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = gold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StreamTypeBadge(
    type: StreamContentType,
    modifier: Modifier = Modifier,
    solidBackdrop: Boolean = false,
) {
    when (type) {
        StreamContentType.LIVE -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = if (solidBackdrop) Color(0xFF1A090B).copy(alpha = 0.88f) else LivePulseRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LivePulseRed.copy(alpha = 0.52f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(LivePulseRed)
                    )
                    Text(
                        text = stringResource(R.string.live_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LivePulseRed,
                    )
                }
            }
        }

        StreamContentType.VOD -> {
            val accent = MaterialTheme.colorScheme.secondary
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = if (solidBackdrop) Color(0xFF061B18).copy(alpha = 0.88f) else accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = stringResource(R.string.vod_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        StreamContentType.SERIES -> {
            val accent = MaterialTheme.colorScheme.primary
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = if (solidBackdrop) Color(0xFF1F0E08).copy(alpha = 0.88f) else accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.52f)),
            ) {
                Text(
                    text = stringResource(R.string.series_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun CatchUpBadge(
    archiveDays: Int = 0,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.secondary
    val label = if (archiveDays > 0) {
        "${archiveDays}g"
    } else if (compact) {
        "ARŞİV"
    } else {
        stringResource(R.string.catchup_badge_short)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.catchup_badge_short),
                tint = accent,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SyncStatusPill(
    label: String = stringResource(R.string.cloud_synced),
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterMediaCard(
    channel: ChannelItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    cardFocusModifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .tvFocusHighlight(shape = shape, focusedScale = 1.03f)
            .clip(shape)
            .then(cardFocusModifier)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        },
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .testTag("poster_card_${channel.id}"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
        ) {
            PosterThumbnail(
                title = channel.title,
                posterUrl = channel.logoUrl,
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxSize(),
            )

            // Bottom gradient scrim for readable title & metadata
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF0B0D12).copy(alpha = 0.72f),
                                Color(0xFF0B0D12).copy(alpha = 0.96f),
                            )
                        )
                    ),
            )

            // Top badges: type on left, IMDb score on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StreamTypeBadge(type = channel.parsedType, solidBackdrop = true)
                if (channel.hasValidRating) {
                    ImdbRatingBadge(rating = channel.rating, compact = true)
                }
            }

            // Bottom metadata & favorite action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, end = 6.dp, bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitleParts = buildList {
                            if (channel.releaseYear.isNotBlank()) add(channel.releaseYear)
                            if (channel.groupName.isNotBlank()) add(channel.groupName)
                        }
                        if (subtitleParts.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitleParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val isTv = rememberIsTelevision()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .focusProperties { canFocus = !isTv }
                            .tvFocusHighlight(shape = CircleShape)
                            .clickable(onClick = onToggleFavorite)
                            .testTag("poster_fav_${channel.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (channel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (channel.favorite) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (channel.progressFraction > 0f) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { channel.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 4.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelCard(
    channel: ChannelItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val isPosterItem = channel.parsedType == StreamContentType.VOD || channel.parsedType == StreamContentType.SERIES

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isPosterItem) {
                    PosterThumbnail(
                        title = channel.title,
                        posterUrl = channel.logoUrl,
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .width(48.dp)
                            .height(68.dp),
                    )
                } else {
                    ChannelLogo(
                        title = channel.title,
                        logoUrl = channel.logoUrl,
                        size = 30.dp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StreamTypeBadge(type = channel.parsedType)
                        if (channel.parsedType == StreamContentType.LIVE && channel.tvArchive) {
                            CatchUpBadge(archiveDays = channel.tvArchiveDuration, compact = true)
                        }
                        if (channel.hasValidRating) {
                            ImdbRatingBadge(rating = channel.rating, compact = true)
                        }
                        val meta = buildList {
                            if (channel.releaseYear.isNotBlank()) add(channel.releaseYear)
                            if (channel.groupName.isNotBlank()) add(channel.groupName)
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (channel.hasResumableProgress) {
                        Spacer(Modifier.height(4.dp))
                        val deviceSuffix = channel.lastDeviceName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                        val timeLabel = if (channel.durationMs > 0L) {
                            "${FormatUtils.formatDuration(channel.positionMs)} / ${FormatUtils.formatDuration(channel.durationMs)}$deviceSuffix"
                        } else {
                            "${FormatUtils.formatDuration(channel.positionMs)} noktasında$deviceSuffix"
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_button_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (channel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (channel.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (channel.progressFraction > 0f) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { channel.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun EmptyArtworkState(
    title: String,
    description: String,
    primaryButtonLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryButtonLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_playlist_1798105544069)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_playlist_1798105544069,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (primaryButtonLabel != null && onPrimaryClick != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onPrimaryClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_primary_button"),
            ) {
                Text(
                    text = primaryButtonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
        if (secondaryButtonLabel != null && onSecondaryClick != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSecondaryClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_secondary_button"),
            ) {
                Text(
                    text = secondaryButtonLabel,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun TopPlaylistsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.08f)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("top_playlists_button"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.PlaylistPlay,
                contentDescription = stringResource(R.string.nav_playlists),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun TopProfileAvatarButton(
    displayName: String,
    photoUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.08f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .testTag("top_profile_avatar"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = FormatUtils.initials(displayName.ifBlank { "AK" }),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.nav_profile),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
fun CategoryRowCard(
    name: String,
    count: Int,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onFocused: (() -> Unit)? = null,
    cardFocusModifier: Modifier = Modifier,
) {
    val corner = if (compact) 11.dp else 13.dp
    val shape = RoundedCornerShape(corner)
    val latestOnFocused by rememberUpdatedState(onFocused)
    var isFocused by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "cat_focus_progress",
    )
    val accentBarHeight by animateDpAsState(
        targetValue = when {
            isFocused -> if (compact) 18.dp else 22.dp
            highlighted -> if (compact) 12.dp else 15.dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "cat_bar_height",
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF1F2A3E)
            highlighted -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 150),
        label = "cat_bg",
    )
    val focusBorderBrush = rememberLuminousFocusBrush()
    val accentBarBrush = remember(isFocused, highlighted, primary, secondary) {
        if (isFocused) {
            Brush.verticalGradient(listOf(Color.White, secondary, primary))
        } else {
            Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.65f)))
        }
    }

    val scale = 1f + 0.022f * focusProgress
    val nudgePx = 4f * focusProgress

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = nudgePx
            }
            .then(
                if (focusProgress > 0.02f) {
                    Modifier.shadow(
                        elevation = (10f * focusProgress).dp,
                        shape = shape,
                        ambientColor = secondary.copy(alpha = 0.55f),
                        spotColor = primary.copy(alpha = 0.45f),
                    )
                } else {
                    Modifier
                }
            )
            .onFocusChanged { state ->
                val focusedNow = state.isFocused || state.hasFocus
                if (isFocused != focusedNow) {
                    isFocused = focusedNow
                }
                if (state.isFocused) {
                    latestOnFocused?.invoke()
                }
            }
            .then(
                if (onFocused != null) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Enter) {
                                    latestOnFocused?.invoke()
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(cardFocusModifier)
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        border = when {
            isFocused -> BorderStroke(1.85.dp, focusBorderBrush)
            highlighted -> BorderStroke(1.dp, primary.copy(alpha = 0.40f))
            else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (focusProgress > 0.02f) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                0f to secondary.copy(alpha = 0.14f * focusProgress),
                                0.55f to primary.copy(alpha = 0.08f * focusProgress),
                                1f to Color.White.copy(alpha = 0.04f * focusProgress),
                            )
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Row(
                modifier = Modifier.padding(
                    start = if (compact) 8.dp else 10.dp,
                    end = if (compact) 10.dp else 12.dp,
                    top = if (compact) 9.dp else 12.dp,
                    bottom = if (compact) 9.dp else 12.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(accentBarHeight)
                        .clip(RoundedCornerShape(50))
                        .background(accentBarBrush),
                )

                Text(
                    text = name,
                    style = if (compact) {
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (highlighted || isFocused) FontWeight.Bold else FontWeight.Medium,
                        )
                    } else {
                        MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (highlighted || isFocused) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    color = if (highlighted || isFocused) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = when {
                        isFocused -> Color.White.copy(alpha = 0.16f)
                        highlighted -> primary.copy(alpha = 0.18f)
                        else -> Color.White.copy(alpha = 0.06f)
                    },
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = when {
                            isFocused -> Color.White
                            highlighted -> primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(
                            horizontal = if (compact) 6.dp else 8.dp,
                            vertical = if (compact) 2.dp else 3.dp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun LiveChannelGridCard(
    channel: ChannelItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    cardFocusModifier: Modifier = Modifier,
) {
    val isTv = rememberIsTelevision()
    val shape = RoundedCornerShape(if (compact) 11.dp else 13.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = shape)
            .clip(shape)
            .then(cardFocusModifier)
            .clickable(onClick = onPlay)
            .testTag("live_grid_card_${channel.id}"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 8.dp else 10.dp,
                    end = 4.dp,
                    top = if (compact) 6.dp else 8.dp,
                    bottom = if (compact) 6.dp else 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            ChannelLogo(
                title = channel.title,
                logoUrl = channel.logoUrl,
                size = if (compact) 24.dp else 28.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = channel.title,
                    style = if (compact) {
                        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(LivePulseRed),
                    )
                    Text(
                        text = channel.groupName.ifBlank { stringResource(R.string.live_badge) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (channel.tvArchive) {
                        CatchUpBadge(
                            archiveDays = channel.tvArchiveDuration,
                            compact = true,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .focusProperties { canFocus = !isTv }
                    .tvFocusHighlight(shape = CircleShape)
                    .clickable(onClick = onToggleFavorite)
                    .testTag("live_grid_fav_${channel.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (channel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (channel.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
