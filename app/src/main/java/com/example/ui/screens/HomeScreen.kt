package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelItem
import com.example.data.PlaybackSyncState
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.ui.components.CatchUpBadge
import com.example.ui.components.ChannelLogo
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.FormatUtils
import com.example.ui.components.ImdbRatingBadge
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.PosterThumbnail
import com.example.ui.components.StreamTypeBadge
import com.example.ui.components.TopPlaylistsButton
import com.example.ui.components.TopProfileAvatarButton
import com.example.ui.components.tvAwareClickable
import com.example.ui.components.tvFocusHighlight

private val EPISODE_TITLE_REGEX = Regex("""\bS\d+\s*[BE]\s*\d+\b""", RegexOption.IGNORE_CASE)
private val SERIES_PREFIX_REGEX = Regex(
    """^(.*?)(?:\s*[•\-–—:|]\s*|\s+)(?:S\d+\s*[BE]\s*\d+|\d+\.\s*Sezon\b|Sezon\s*\d+\b).*$""",
    RegexOption.IGNORE_CASE,
)

private fun extractSeriesGroupKey(channel: ChannelItem): String {
    val rawTitle = channel.title.trim()
    val extracted = SERIES_PREFIX_REGEX.matchEntire(rawTitle)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.trimEnd('•', '-', '–', '—', ':', '|', ' ')
        .orEmpty()
    val baseTitle = extracted.ifBlank { rawTitle }
        .lowercase()
        .replace(Regex("""\s+"""), " ")
    return if (baseTitle.isNotBlank()) "series:$baseTitle" else "id:${channel.id}"
}

@Composable
fun HomeScreen(
    channelsState: UiState<List<ChannelItem>>,
    liveStreamUrls: Set<String>,
    liveArchiveDays: Map<String, Int> = emptyMap(),
    isCatalogSyncing: Boolean,
    syncState: PlaybackSyncState?,
    userDisplayName: String,
    userPhotoUrl: String?,
    isBusy: Boolean,
    onSelectChannel: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onOpenAddPlaylist: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemoStreams: () -> Unit,
    onOpenProfile: () -> Unit,
    onRemoveRecent: (ChannelItem, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var pendingRemoveTarget by remember { mutableStateOf<Pair<ChannelItem, Boolean>?>(null) }
    val allChannels = (channelsState as? UiState.Success)?.data.orEmpty()

    val watchedSorted = remember(allChannels) {
        allChannels
            .filter { it.lastPlayedAt != null }
            .sortedWith(
                compareByDescending<ChannelItem> { it.lastPlayedAt?.seconds ?: 0L }
                    .thenByDescending { it.lastPlayedAt?.nanoseconds ?: 0 }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
    }

    val isLiveChannel: (ChannelItem) -> Boolean = remember(liveStreamUrls) {
        { ch ->
            ch.parsedType == StreamContentType.LIVE ||
                ch.streamUrl in liveStreamUrls ||
                ch.streamUrl.contains("/live/", ignoreCase = true)
        }
    }

    val recentLiveTv = remember(watchedSorted, isLiveChannel, liveArchiveDays) {
        watchedSorted
            .filter { isLiveChannel(it) }
            .take(12)
            .map { ch ->
                val days = liveArchiveDays[ch.streamUrl]
                val hasArchive = if (ch.streamUrl in liveStreamUrls) {
                    days != null && days > 0
                } else {
                    ch.tvArchive && ch.tvArchiveDuration > 0
                }
                ch.copy(
                    contentType = StreamContentType.LIVE.raw,
                    positionMs = 0L,
                    durationMs = 0L,
                    tvArchive = hasArchive,
                    tvArchiveDuration = if (hasArchive) (days ?: ch.tvArchiveDuration) else 0,
                )
            }
    }
    val recentSeries = remember(watchedSorted, isLiveChannel) {
        val matching = watchedSorted
            .filter { ch ->
                !isLiveChannel(ch) &&
                    (ch.parsedType == StreamContentType.SERIES || EPISODE_TITLE_REGEX.containsMatchIn(ch.title))
            }
            .distinctBy { extractSeriesGroupKey(it) }
        val (unwatched, watched) = matching.partition { !it.isWatched }
        (unwatched + watched).take(12)
    }
    val recentMovies = remember(watchedSorted, isLiveChannel) {
        val matching = watchedSorted
            .filter { ch ->
                !isLiveChannel(ch) &&
                    ch.parsedType == StreamContentType.VOD &&
                    !EPISODE_TITLE_REGEX.containsMatchIn(ch.title)
            }
        val (unwatched, watched) = matching.partition { !it.isWatched }
        (unwatched + watched).take(12)
    }

    val resumableSyncState = remember(syncState, liveStreamUrls) {
        syncState?.takeUnless { state ->
            state.parsedType == StreamContentType.LIVE ||
                state.isWatched ||
                state.streamUrl in liveStreamUrls ||
                state.streamUrl.contains("/live/", ignoreCase = true)
        }
    }

    val hasAnyRecent = recentLiveTv.isNotEmpty() || recentSeries.isNotEmpty() || recentMovies.isNotEmpty()
    val hasAnyContent = allChannels.isNotEmpty() || isCatalogSyncing || resumableSyncState != null

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val isWide = maxWidth >= 700.dp
        val maxContentWidth = if (isWide) 1240.dp else 840.dp
        val horizontalPad = if (isCompactLandscape) 12.dp else if (isWide) 24.dp else 16.dp
        val posterWidth = if (isCompactLandscape) 122.dp else if (isWide) 164.dp else 140.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = if (isCompactLandscape) 8.dp else 16.dp,
                bottom = if (isCompactLandscape) 24.dp else 104.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 12.dp else 20.dp),
        ) {
            // Top Brand Header + Profile Avatar on top-right
            item(key = "home_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = Color(0xFF0B1014),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_ekotv_logo_3d_1798446801440),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(11.dp)),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.nav_home),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = userDisplayName.ifBlank { stringResource(R.string.app_name) },
                                style = MaterialTheme.typography.bodySmall,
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
                        TopPlaylistsButton(onClick = onOpenPlaylists)
                        TopProfileAvatarButton(
                            displayName = userDisplayName,
                            photoUrl = userPhotoUrl,
                            onClick = onOpenProfile,
                        )
                    }
                }
            }

            if (isCatalogSyncing) {
                item(key = "home_sync_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = "Xtream kataloğu (tüm kategoriler, filmler ve diziler) güncelleniyor…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // Continue Watching Hero Card (Movies & Series only; Live TV opens directly)
            if (resumableSyncState != null) {
                item(key = "home_continue_hero") {
                    ContinueWatchingHeroCard(
                        syncState = resumableSyncState,
                        onResume = { onSelectChannel(resumableSyncState.toChannelItem()) },
                        onLongClick = { pendingRemoveTarget = resumableSyncState.toChannelItem() to true },
                    )
                }
            }

            when (channelsState) {
                is UiState.Loading -> {
                    if (!hasAnyContent) {
                        item(key = "home_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "home_error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = channelsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (!hasAnyContent) {
                        item(key = "home_empty") {
                            EmptyArtworkState(
                                title = stringResource(R.string.welcome_empty_title),
                                description = stringResource(R.string.welcome_empty_desc),
                                primaryButtonLabel = if (isBusy) "Yükleniyor…" else stringResource(R.string.add_playlist),
                                onPrimaryClick = { if (!isBusy) onOpenAddPlaylist() },
                                secondaryButtonLabel = stringResource(R.string.load_demo_streams),
                                onSecondaryClick = { if (!isBusy) onLoadDemoStreams() },
                            )
                        }
                    }
                }
            }

            // Recently Watched TV Channels
            if (recentLiveTv.isNotEmpty()) {
                item(key = "recent_live_header") {
                    HomeSectionHeader(
                        icon = Icons.Rounded.LiveTv,
                        title = stringResource(R.string.recent_live_tv),
                        countText = "${recentLiveTv.size} kanal",
                    )
                }
                item(key = "recent_live_rail") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentLiveTv, key = { "rlive_${it.id}" }) { ch ->
                            RecentLiveCard(
                                channel = ch,
                                onClick = { onSelectChannel(ch) },
                                onLongClick = { pendingRemoveTarget = ch to false },
                            )
                        }
                    }
                }
            }

            // Recently Watched Series
            if (recentSeries.isNotEmpty()) {
                item(key = "recent_series_header") {
                    HomeSectionHeader(
                        icon = Icons.Rounded.Tv,
                        title = stringResource(R.string.recent_series),
                        countText = "${recentSeries.size} dizi",
                    )
                }
                item(key = "recent_series_rail") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentSeries, key = { "rseries_${it.id}" }) { item ->
                            PosterMediaCard(
                                channel = item,
                                onClick = { onSelectChannel(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                onLongClick = { pendingRemoveTarget = item to false },
                                modifier = Modifier.width(posterWidth),
                            )
                        }
                    }
                }
            }

            // Recently Watched Movies
            if (recentMovies.isNotEmpty()) {
                item(key = "recent_movies_header") {
                    HomeSectionHeader(
                        icon = Icons.Rounded.Movie,
                        title = stringResource(R.string.recent_movies),
                        countText = "${recentMovies.size} film",
                    )
                }
                item(key = "recent_movies_rail") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentMovies, key = { "rmovie_${it.id}" }) { item ->
                            PosterMediaCard(
                                channel = item,
                                onClick = { onSelectChannel(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                onLongClick = { pendingRemoveTarget = item to false },
                                modifier = Modifier.width(posterWidth),
                            )
                        }
                    }
                }
            }

            // Subtle hint when user has content/playlists but hasn't watched anything yet
            if (!hasAnyRecent && hasAnyContent) {
                item(key = "recent_empty_hint") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = stringResource(R.string.recent_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    val removeTarget = pendingRemoveTarget
    if (removeTarget != null) {
        val (targetItem, isHeroCard) = removeTarget
        val liveFavorite = allChannels.firstOrNull { it.id == targetItem.id || it.streamUrl == targetItem.streamUrl }?.favorite
            ?: targetItem.favorite
        val resolvedTarget = targetItem.copy(favorite = liveFavorite)
        RemoveRecentConfirmDialog(
            targetItem = resolvedTarget,
            onToggleFavorite = {
                pendingRemoveTarget = null
                onToggleFavorite(resolvedTarget)
            },
            onConfirm = {
                pendingRemoveTarget = null
                onRemoveRecent(resolvedTarget, isHeroCard)
            },
            onDismiss = { pendingRemoveTarget = null },
        )
    }
}

@Composable
private fun RemoveRecentConfirmDialog(
    targetItem: ChannelItem,
    onToggleFavorite: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val favoriteFocusRequester = remember { FocusRequester() }
    var dialogReady by remember { mutableStateOf(false) }
    var sawFreshSelectKeyDown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { favoriteFocusRequester.requestFocus() }
        delay(260L)
        dialogReady = true
    }

    Dialog(
        onDismissRequest = {
            if (dialogReady) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 384.dp)
                .onPreviewKeyEvent { event ->
                    val code = event.nativeKeyEvent.keyCode
                    val isSelectKey = code == KeyEvent.KEYCODE_DPAD_CENTER ||
                        code == KeyEvent.KEYCODE_ENTER ||
                        code == KeyEvent.KEYCODE_NUMPAD_ENTER
                    if (!isSelectKey) return@onPreviewKeyEvent false
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0 && dialogReady) {
                                sawFreshSelectKeyDown = true
                                false
                            } else {
                                // Swallow auto-repeat key downs from the long-press that opened this dialog
                                true
                            }
                        }
                        KeyEventType.KeyUp -> {
                            if (!sawFreshSelectKeyDown) {
                                // Swallow the trailing KeyUp of the long-press so it never auto-clicks or closes
                                true
                            } else {
                                sawFreshSelectKeyDown = false
                                false
                            }
                        }
                        else -> false
                    }
                },
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 18.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.42f),
                        outlineColor.copy(alpha = 0.7f),
                    )
                ),
            ),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.12f),
                                    Color.Transparent,
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Recessed item preview strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ChannelLogo(
                                title = targetItem.title,
                                logoUrl = targetItem.logoUrl,
                                size = 34.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = targetItem.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (targetItem.groupName.isNotBlank()) {
                                    Text(
                                        text = targetItem.groupName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Action 1: Add / Remove Favorite
                    Surface(
                        onClick = onToggleFavorite,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .focusRequester(favoriteFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                            .testTag("toggle_favorite_recent_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (targetItem.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (targetItem.favorite) "Favorilerden Çıkar" else "Favorilere Ekle",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                            )
                        }
                    }

                    // Action 2: Remove from Recently Watched
                    Surface(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                            .testTag("confirm_remove_recent_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.remove_recent_title),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                            )
                        }
                    }

                    // Action 3: Cancel
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                            .testTag("cancel_remove_recent_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.cancel_action),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    icon: ImageVector,
    title: String,
    countText: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ContinueWatchingHeroCard(
    syncState: PlaybackSyncState,
    onResume: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_stream_banner_1798105544246)
    } else null
    val isPoster = syncState.parsedType == StreamContentType.VOD || syncState.parsedType == StreamContentType.SERIES

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(24.dp), focusedScale = 1.015f)
            .clip(RoundedCornerShape(24.dp))
            .tvAwareClickable(
                onClick = onResume,
                onLongClick = onLongClick,
            )
            .testTag("continue_watching_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = syncState.logoUrl.ifBlank { R.drawable.img_stream_banner_1798105544246 },
                contentDescription = null,
                placeholder = bannerPreview,
                error = painterResource(R.drawable.img_stream_banner_1798105544246),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0B0D12).copy(alpha = 0.94f),
                                Color(0xFF0B0D12).copy(alpha = 0.70f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.continue_watching),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (syncState.hasValidRating) {
                            ImdbRatingBadge(rating = syncState.rating, compact = true)
                        }
                        StreamTypeBadge(type = syncState.parsedType, solidBackdrop = true)
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPoster) {
                        PosterThumbnail(
                            title = syncState.channelTitle,
                            posterUrl = syncState.logoUrl,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .width(54.dp)
                                .height(78.dp),
                        )
                    } else {
                        ChannelLogo(
                            title = syncState.channelTitle,
                            logoUrl = syncState.logoUrl,
                            size = 34.dp,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = syncState.channelTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            val yearPrefix = syncState.releaseYear.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
                            Text(
                                text = "$yearPrefix${syncState.deviceName} • ${FormatUtils.formatRelativeTimeTr(syncState.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (syncState.parsedType == StreamContentType.VOD && syncState.positionMs > 0L) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(syncState.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        if (syncState.durationMs > 0L) {
                            Text(
                                text = FormatUtils.formatDuration(syncState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { syncState.progressFraction.coerceAtLeast(0.03f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_resume_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (syncState.parsedType == StreamContentType.VOD && syncState.positionMs > 3_000L) {
                            "${stringResource(R.string.resume_button)} (${FormatUtils.formatDuration(syncState.positionMs)})"
                        } else {
                            stringResource(R.string.watch_now)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentLiveCard(
    channel: ChannelItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(188.dp)
            .height(94.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .tvAwareClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("recent_live_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
            ) {
                ChannelLogo(title = channel.title, logoUrl = channel.logoUrl, size = 30.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (channel.tvArchive) {
                        CatchUpBadge(archiveDays = channel.tvArchiveDuration, compact = true)
                    }
                    StreamTypeBadge(type = StreamContentType.LIVE)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = channel.lastDeviceName.ifBlank { channel.groupName },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
