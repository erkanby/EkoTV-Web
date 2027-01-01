package com.example.ui.components

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.ChannelItem
import com.example.data.StreamContentType
import com.example.ui.theme.AmberCoralDeep
import com.example.ui.theme.AmberCoralHighlight
import com.example.ui.theme.AmberCoralPrimary
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.SignalTealDeep
import com.example.ui.theme.SignalTealHighlight
import com.example.ui.theme.SignalTealSecondary
import com.example.ui.theme.SignalTealSoft
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg
import com.example.ui.theme.WarmGoldDeep
import com.example.ui.theme.WarmGoldHighlight
import kotlinx.coroutines.delay
import kotlin.math.abs

private fun posterGradientPair(title: String): Pair<Color, Color> {
    val palettePairs = listOf(
        Color(0xFF1F4E78) to Color(0xFF0D1E30),
        Color(0xFF1A5A6E) to Color(0xFF0B222C),
        Color(0xFF2B416B) to Color(0xFF101A2E),
        Color(0xFF2E5466) to Color(0xFF11222C),
        Color(0xFF3E3B68) to Color(0xFF17162B),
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

private val TMDB_LOW_RES_REGEX = Regex(
    """(https?://image\.tmdb\.org/t/p/)(?:w92|w154|w185|w300|w342)(/)""",
    RegexOption.IGNORE_CASE,
)

internal fun upgradeArtworkUrl(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return ""
    return TMDB_LOW_RES_REGEX.replace(trimmed, "$1w780$2")
}

@Composable
fun PosterThumbnail(
    title: String,
    posterUrl: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    highQuality: Boolean = false,
) {
    val pair = posterGradientPair(title)
    val shape = RoundedCornerShape(cornerRadius)
    val context = LocalContext.current
    val resolvedUrl = remember(posterUrl) { upgradeArtworkUrl(posterUrl) }
    val request = remember(context, resolvedUrl, highQuality) {
        if (resolvedUrl.isBlank()) null else {
            ImageRequest.Builder(context)
                .data(resolvedUrl)
                .apply {
                    if (highQuality) {
                        size(Size.ORIGINAL)
                    } else {
                        size(480, 720)
                    }
                }
                .bitmapConfig(Bitmap.Config.ARGB_8888)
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
    val shape = RoundedCornerShape(5.dp)
    when (type) {
        StreamContentType.LIVE -> {
            val bgColor = if (solidBackdrop) Color(0xE8321116) else LivePulseRed.copy(alpha = 0.22f)
            Surface(
                modifier = modifier,
                shape = shape,
                color = bgColor,
                border = BorderStroke(1.dp, LivePulseRed.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(LivePulseRed)
                    )
                    Text(
                        text = stringResource(R.string.live_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFF9494),
                    )
                }
            }
        }

        StreamContentType.VOD -> {
            val bgColor = if (solidBackdrop) Color(0xE8102436) else SignalTealSecondary.copy(alpha = 0.20f)
            Surface(
                modifier = modifier,
                shape = shape,
                color = bgColor,
                border = BorderStroke(1.dp, SignalTealSecondary.copy(alpha = 0.52f)),
            ) {
                Text(
                    text = stringResource(R.string.vod_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SignalTealSoft,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        StreamContentType.SERIES -> {
            val bgColor = if (solidBackdrop) Color(0xE812263C) else AmberCoralPrimary.copy(alpha = 0.22f)
            Surface(
                modifier = modifier,
                shape = shape,
                color = bgColor,
                border = BorderStroke(1.dp, AmberCoralHighlight.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = stringResource(R.string.series_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
fun WatchedBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(if (compact) 7.dp else 9.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 4.dp,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(SignalTealHighlight.copy(alpha = 0.78f), SignalTealDeep.copy(alpha = 0.65f))),
        ),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            SignalTealSecondary.copy(alpha = 0.92f),
                            SignalTealDeep.copy(alpha = 0.96f),
                        )
                    )
                )
                .padding(
                    horizontal = if (compact) 6.dp else 8.dp,
                    vertical = if (compact) 2.dp else 3.5.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.watched_badge),
                tint = Color(0xFFEAFDF9),
                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
            )
            Text(
                text = stringResource(R.string.watched_badge),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFEAFDF9),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CatchUpBadge(
    archiveDays: Int = 0,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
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
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(SignalTealHighlight.copy(alpha = 0.58f), SignalTealDeep.copy(alpha = 0.45f))),
        ),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(SignalTealSecondary.copy(alpha = 0.24f), SignalTealDeep.copy(alpha = 0.32f))
                    )
                )
                .padding(
                    horizontal = if (compact) 5.dp else 7.dp,
                    vertical = if (compact) 2.dp else 3.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.catchup_badge_short),
                tint = SignalTealSoft,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SignalTealSoft,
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

@Composable
fun TiviMateLiveClock(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFD6E2F0),
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    Text(
        text = FormatUtils.formatEpgTime(nowMs),
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 18.sp,
            fontWeight = FontWeight.Light,
            fontFeatureSettings = "tnum",
            letterSpacing = 0.4.sp,
        ),
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
fun TiviMateTopHeaderBar(
    title: String,
    subtitle: String? = null,
    userDisplayName: String = "",
    userPhotoUrl: String? = null,
    onOpenPlaylists: (() -> Unit)? = null,
    onOpenProfile: (() -> Unit)? = null,
    compact: Boolean = false,
    trailingActions: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val usingSideRail = LocalUsingSideRail.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 18.dp,
                    vertical = if (compact) 7.dp else 11.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                trailingActions?.invoke()
                if (usingSideRail) {
                    TiviMateLiveClock()
                } else {
                    if (onOpenPlaylists != null) {
                        TopPlaylistsButton(onClick = onOpenPlaylists)
                    }
                    if (onOpenProfile != null) {
                        TopProfileAvatarButton(
                            displayName = userDisplayName,
                            photoUrl = userPhotoUrl,
                            onClick = onOpenProfile,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = TiviMateDivider, thickness = 1.dp)
    }
}

@Composable
fun PosterMediaCard(
    channel: ChannelItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    cardFocusModifier: Modifier = Modifier,
    highQualityPoster: Boolean = false,
) {
    val posterShape = RoundedCornerShape(8.dp)
    val latestOnFocused by rememberUpdatedState(onFocused)
    val favoriteMenuRequester = LocalFavoriteMenuRequester.current
    val resolvedLongClick: () -> Unit = {
        if (onLongClick != null) {
            onLongClick()
        } else if (favoriteMenuRequester != null) {
            favoriteMenuRequester(channel)
        } else {
            onToggleFavorite()
        }
    }
    var isFocused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.045f else 1f,
        animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
        label = "poster_focus_scale",
    )

    Column(
        modifier = modifier
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
                if (state.isFocused) {
                    latestOnFocused?.invoke()
                }
            }
            .then(cardFocusModifier)
            .tvAwareClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            )
            .testTag("poster_card_${channel.id}"),
    ) {
        // Authentic TiviMate v5.x 2:3 VOD poster artwork — GPU-only scale & crisp white focus outline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    shadowElevation = if (isFocused) 12.dp.toPx() else 0f
                    shape = posterShape
                    clip = false
                }
                .clip(posterShape)
                .background(TiviMateRowBg)
                .drawWithContent {
                    drawContent()
                    val outline = posterShape.createOutline(size, layoutDirection, this)
                    if (isFocused) {
                        drawOutline(
                            outline = outline,
                            color = TiviMateHighlightBar,
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    } else {
                        drawOutline(
                            outline = outline,
                            color = Color.White.copy(alpha = 0.08f),
                            style = Stroke(width = 0.75.dp.toPx()),
                        )
                    }
                },
        ) {
            PosterThumbnail(
                title = channel.title,
                posterUrl = channel.logoUrl,
                cornerRadius = 8.dp,
                highQuality = highQualityPoster,
                modifier = Modifier.fillMaxSize(),
            )

            // Authentic TiviMate bottom-left dark rounded score badge (e.g. 7.1, 6.8, 7.2)
            if (channel.hasValidRating) {
                val scoreVal = channel.rating.replace(',', '.').toDoubleOrNull()
                if (scoreVal != null && scoreVal > 0.0) {
                    val formatted = String.format(java.util.Locale.US, "%.1f", scoreVal.coerceIn(0.0, 10.0))
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xD90E141D))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Minimal watched tick indicator (top-left, only if watched)
            if (channel.isWatched) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xD90E1520),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.watched_badge),
                        tint = TiviMateFocusAccent,
                        modifier = Modifier
                            .padding(3.dp)
                            .size(14.dp),
                    )
                }
            }

            // Razor-thin TiviMate sky-cyan watch progress bar flush along bottom edge
            if (channel.progressFraction > 0f && !channel.isWatched) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(channel.progressFraction.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(TiviMateFocusAccent),
                    )
                }
            }
        }

        // Authentic TiviMate single-line crisp white title cleanly below the poster
        Spacer(Modifier.height(6.dp))
        Text(
            text = channel.title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (isFocused) Color.White else Color(0xFFDCE4EE),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ChannelCard(
    channel: ChannelItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val isPosterItem = channel.parsedType == StreamContentType.VOD || channel.parsedType == StreamContentType.SERIES
    val favoriteMenuRequester = LocalFavoriteMenuRequester.current
    val resolvedLongClick: () -> Unit = {
        if (onLongClick != null) {
            onLongClick()
        } else if (favoriteMenuRequester != null) {
            favoriteMenuRequester(channel)
        } else {
            onToggleFavorite()
        }
    }
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    val bgColor = if (isFocused) TiviMateHighlightBar else TiviMatePanelBg
    val primaryText = if (isFocused) TiviMateHighlightContent else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(shape)
            .background(bgColor)
            .tvAwareClickable(
                onClick = onPlay,
                onLongClick = resolvedLongClick,
            )
            .testTag("channel_card_${channel.id}"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isPosterItem) {
                    PosterThumbnail(
                        title = channel.title,
                        posterUrl = channel.logoUrl,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .width(42.dp)
                            .height(60.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isFocused) Color(0xFF172230) else TiviMateRowBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChannelLogo(
                            title = channel.title,
                            logoUrl = channel.logoUrl,
                            size = 28.dp,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (channel.isWatched) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.watched_badge),
                                tint = TiviMateFocusAccent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (channel.parsedType == StreamContentType.LIVE && channel.tvArchive) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.catchup_badge_short),
                                tint = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else TiviMateFocusAccent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        val meta = buildList {
                            if (channel.releaseYear.isNotBlank()) add(channel.releaseYear)
                            if (channel.groupName.isNotBlank()) add(channel.groupName)
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (channel.hasResumableProgress) {
                        Spacer(Modifier.height(3.dp))
                        val timeLabel = if (channel.durationMs > 0L) {
                            "${FormatUtils.formatDuration(channel.positionMs)} / ${FormatUtils.formatDuration(channel.durationMs)}"
                        } else {
                            FormatUtils.formatDuration(channel.positionMs)
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.8f) else TiviMateFocusAccent,
                            maxLines = 1,
                        )
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }
            if (channel.progressFraction > 0f) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (isFocused) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(channel.progressFraction.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(TiviMateFocusAccent),
                    )
                }
            }
        }
        HorizontalDivider(
            color = if (isFocused) Color.Transparent else TiviMateDivider.copy(alpha = 0.65f),
            thickness = 0.75.dp,
        )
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
    val shape = RoundedCornerShape(8.dp)
    val latestOnFocused by rememberUpdatedState(onFocused)
    var isFocused by remember { mutableStateOf(false) }

    val containerColor = when {
        isFocused -> TiviMateHighlightBar
        highlighted -> TiviMateFocusFill
        else -> Color.Transparent
    }
    val textColor = when {
        isFocused -> TiviMateHighlightContent
        highlighted -> Color.White
        else -> Color(0xFFE3EAF2)
    }
    val countColor = when {
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.78f)
        highlighted -> Color(0xFFD0DCEB)
        else -> Color(0xFFB5C3D4)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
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
            .background(containerColor)
            .then(cardFocusModifier)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 9.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium).copy(
                fontSize = if (compact) 13.sp else 14.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = countColor,
            maxLines = 1,
        )
    }
}

@Composable
fun LiveChannelGridCard(
    channel: ChannelItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    cardFocusModifier: Modifier = Modifier,
    channelNumber: Int? = null,
    isPlaying: Boolean = false,
) {
    val favoriteMenuRequester = LocalFavoriteMenuRequester.current
    val resolvedLongClick: () -> Unit = {
        if (onLongClick != null) {
            onLongClick()
        } else if (favoriteMenuRequester != null) {
            favoriteMenuRequester(channel)
        } else {
            onToggleFavorite()
        }
    }
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        isPlaying -> TiviMateFocusFill.copy(alpha = 0.72f)
        else -> Color.Transparent
    }
    val titleColor = when {
        isFocused -> TiviMateHighlightContent
        isPlaying -> Color.White
        else -> Color(0xFFE4ECF5)
    }
    val subtitleColor = when {
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.68f)
        else -> Color(0xFF7B90A8)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(shape)
            .background(bgColor)
            .then(cardFocusModifier)
            .tvAwareClickable(
                onClick = onPlay,
                onLongClick = resolvedLongClick,
            )
            .testTag("live_grid_card_${channel.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 0.dp,
                    end = if (compact) 10.dp else 14.dp,
                    top = if (compact) 7.dp else 9.dp,
                    bottom = if (compact) 7.dp else 9.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Fixed-height active blue bar (transparent when inactive -> zero layout pass on focus)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .background(if (isPlaying && !isFocused) TiviMateFocusAccent else Color.Transparent),
            )
            Spacer(Modifier.width(if (compact) 8.dp else 11.dp))

            // Optional TiviMate tabular channel number
            if (channelNumber != null) {
                Text(
                    text = channelNumber.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else Color(0xFF6E849C),
                    maxLines = 1,
                    modifier = Modifier.width(34.dp),
                )
            }

            // Authentic TiviMate crisp white rounded-square logo tile so broadcast channel logos pop cleanly
            val context = LocalContext.current
            val logoReq = remember(context, channel.logoUrl) {
                if (channel.logoUrl.isBlank()) null else {
                    ImageRequest.Builder(context)
                        .data(channel.logoUrl)
                        .size(120, 120)
                        .crossfade(false)
                        .build()
                }
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 30.dp else 36.dp)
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
                            .padding(3.dp),
                    )
                } else {
                    Text(
                        text = FormatUtils.initials(channel.title),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1A2433),
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.width(if (compact) 10.dp else 14.dp))

            // Channel Name + Program/Group subtitle + thin TiviMate live progress bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (compact) 13.5.sp else 15.sp,
                        fontWeight = if (isFocused || isPlaying) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = channel.groupName.ifBlank { stringResource(R.string.live_badge) },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (isPlaying) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.5.dp)
                            .background(if (isFocused) TiviMateFocusAccent.copy(alpha = 0.85f) else TiviMateFocusAccent),
                    )
                }
            }

            // Minimal right-side TiviMate indicators (no loud colored badges)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (channel.tvArchive) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.catchup_badge_short),
                        tint = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else TiviMateFocusAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (channel.favorite) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (isFocused) TiviMateHighlightContent else WarmGoldHighlight,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        HorizontalDivider(
            color = if (isFocused) Color.Transparent else TiviMateDivider.copy(alpha = 0.55f),
            thickness = 0.75.dp,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * Sleek, compact TiviMate v5.x quick-action menu shown on long-press (OK hold / touch hold).
 */
@Composable
fun ItemFavoriteActionDialog(
    channel: ChannelItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
) {
    val actionFocusRequester = remember { FocusRequester() }
    var sawFreshSelectKeyDown by remember(channel.id) { mutableStateOf(false) }

    LaunchedEffect(channel.id) {
        delay(80L)
        runCatching { actionFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 216.dp, max = 272.dp)
                .onPreviewKeyEvent { event ->
                    val code = event.nativeKeyEvent.keyCode
                    val isSelect = code == KeyEvent.KEYCODE_DPAD_CENTER ||
                        code == KeyEvent.KEYCODE_ENTER ||
                        code == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                        code == KeyEvent.KEYCODE_BUTTON_A
                    if (!isSelect) return@onPreviewKeyEvent false
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                sawFreshSelectKeyDown = true
                                false
                            } else {
                                !sawFreshSelectKeyDown
                            }
                        }

                        KeyEventType.KeyUp -> {
                            if (!sawFreshSelectKeyDown) {
                                true
                            } else {
                                sawFreshSelectKeyDown = false
                                false
                            }
                        }

                        else -> false
                    }
                }
                .testTag("item_favorite_action_dialog"),
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF131C27),
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, Color(0xFF26384C)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Compact single-line item strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChannelLogo(
                        title = channel.title,
                        logoUrl = channel.logoUrl,
                        size = 22.dp,
                    )
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color(0xFF9FB4C9),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.85f), thickness = 0.75.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TiviMateDialogMenuRow(
                        icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        iconTintOverride = if (isFavorite) TiviMateFocusAccent else null,
                        label = stringResource(
                            if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites
                        ),
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .focusRequester(actionFocusRequester)
                            .testTag("dialog_toggle_favorite_button"),
                    )

                    TiviMateDialogMenuRow(
                        icon = Icons.Rounded.Close,
                        muted = true,
                        label = stringResource(R.string.cancel_action),
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dialog_favorite_cancel_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TiviMateDialogMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTintOverride: Color? = null,
    muted: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else Color.Transparent
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        muted -> Color(0xFF9BB0C6)
        else -> Color(0xFFE6EFF8)
    }
    val iconColor = when {
        isFocused -> TiviMateHighlightContent
        iconTintOverride != null -> iconTintOverride
        muted -> Color(0xFF7E93A8)
        else -> Color(0xFFCBD9E8)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
