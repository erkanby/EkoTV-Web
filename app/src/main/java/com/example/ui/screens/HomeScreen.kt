package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.ChannelItem
import com.example.data.PlaybackSyncState
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.XtreamCatalog
import com.example.ui.components.ChannelLogo
import com.example.ui.components.EmptyArtworkState
import com.example.ui.components.FormatUtils
import com.example.ui.components.ImdbRatingBadge
import com.example.ui.components.PosterMediaCard
import com.example.ui.components.PosterThumbnail
import com.example.ui.components.StreamTypeBadge
import com.example.ui.components.TiviMateTopHeaderBar
import com.example.ui.components.tvAwareClickable
import com.example.ui.components.upgradeArtworkUrl
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg

private val EPISODE_TITLE_REGEX = Regex("""\bS\d+\s*[BE]\s*\d+\b""", RegexOption.IGNORE_CASE)
private val SERIES_PREFIX_REGEX = Regex(
    """^(.*?)(?:\s*[•\-–—:|]\s*|\s+)(?:S\d+\s*[BE]\s*\d+|\d+\.\s*Sezon\b|Sezon\s*\d+\b).*$""",
    RegexOption.IGNORE_CASE,
)

private fun normalizeSeriesTitleKey(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    val extracted = SERIES_PREFIX_REGEX.matchEntire(trimmed)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.trimEnd('•', '-', '–', '—', ':', '|', ' ')
        .orEmpty()
    val baseTitle = extracted.ifBlank { trimmed }
        .lowercase()
        .replace(Regex("""\s+"""), " ")
    return if (baseTitle.isNotBlank()) "series:$baseTitle" else ""
}

private fun extractSeriesGroupKey(channel: ChannelItem): String {
    val normalized = normalizeSeriesTitleKey(channel.title)
    return normalized.ifBlank { "id:${channel.id}" }
}

@Composable
fun HomeScreen(
    channelsState: UiState<List<ChannelItem>>,
    xtreamCatalogs: Map<String, XtreamCatalog> = emptyMap(),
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
    // Resolve original high-resolution catalog posters so watched episodes & movies on HomeScreen
    // always display crisp original artwork instead of low-res landscape episode thumbnails.
    val seriesPosterByKey = remember(xtreamCatalogs) {
        buildMap<String, String> {
            xtreamCatalogs.values.forEach { catalog ->
                catalog.seriesItems.forEach { item ->
                    if (item.logoUrl.isNotBlank()) {
                        val key = normalizeSeriesTitleKey(item.title)
                        if (key.isNotBlank()) putIfAbsent(key, item.logoUrl)
                    }
                }
            }
        }
    }
    val vodPosterByUrl = remember(xtreamCatalogs) {
        buildMap<String, String> {
            xtreamCatalogs.values.forEach { catalog ->
                catalog.vodItems.forEach { item ->
                    if (item.logoUrl.isNotBlank()) {
                        putIfAbsent(item.streamUrl, item.logoUrl)
                    }
                }
            }
        }
    }

    val recentSeries = remember(watchedSorted, isLiveChannel, seriesPosterByKey) {
        val matching = watchedSorted
            .filter { ch ->
                !isLiveChannel(ch) &&
                    (ch.parsedType == StreamContentType.SERIES || EPISODE_TITLE_REGEX.containsMatchIn(ch.title))
            }
            .distinctBy { extractSeriesGroupKey(it) }
            .map { ch ->
                val originalPoster = seriesPosterByKey[extractSeriesGroupKey(ch)]
                if (!originalPoster.isNullOrBlank()) ch.copy(logoUrl = originalPoster) else ch
            }
        val (unwatched, watched) = matching.partition { !it.isWatched }
        (unwatched + watched).take(12)
    }
    val recentMovies = remember(watchedSorted, isLiveChannel, vodPosterByUrl) {
        val matching = watchedSorted
            .filter { ch ->
                !isLiveChannel(ch) &&
                    ch.parsedType == StreamContentType.VOD &&
                    !EPISODE_TITLE_REGEX.containsMatchIn(ch.title)
            }
            .map { ch ->
                val originalPoster = vodPosterByUrl[ch.streamUrl]
                if (!originalPoster.isNullOrBlank()) ch.copy(logoUrl = originalPoster) else ch
            }
        val (unwatched, watched) = matching.partition { !it.isWatched }
        (unwatched + watched).take(12)
    }

    val resumableSyncState = remember(syncState, liveStreamUrls, seriesPosterByKey, vodPosterByUrl) {
        syncState?.takeUnless { state ->
            state.parsedType == StreamContentType.LIVE ||
                state.isWatched ||
                state.streamUrl in liveStreamUrls ||
                state.streamUrl.contains("/live/", ignoreCase = true)
        }?.let { state ->
            val originalPoster = if (state.parsedType == StreamContentType.SERIES || EPISODE_TITLE_REGEX.containsMatchIn(state.channelTitle)) {
                seriesPosterByKey[normalizeSeriesTitleKey(state.channelTitle)]
            } else {
                vodPosterByUrl[state.streamUrl]
            }
            if (!originalPoster.isNullOrBlank()) state.copy(logoUrl = originalPoster) else state
        }
    }

    val hasAnyRecent = recentLiveTv.isNotEmpty() || recentSeries.isNotEmpty() || recentMovies.isNotEmpty()
    val hasAnyContent = allChannels.isNotEmpty() || isCatalogSyncing || resumableSyncState != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isCompactLandscape = maxWidth >= 520.dp && maxHeight < 500.dp
        val isWide = maxWidth >= 700.dp
        val horizontalPad = if (isCompactLandscape) 14.dp else if (isWide) 22.dp else 16.dp
        val posterWidth = if (isCompactLandscape) 118.dp else if (isWide) 154.dp else 132.dp

        Column(modifier = Modifier.fillMaxSize()) {
            TiviMateTopHeaderBar(
                title = stringResource(R.string.nav_home),
                subtitle = userDisplayName.ifBlank { null },
                userDisplayName = userDisplayName,
                userPhotoUrl = userPhotoUrl,
                onOpenPlaylists = onOpenPlaylists,
                onOpenProfile = onOpenProfile,
                compact = isCompactLandscape,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = if (isCompactLandscape) 10.dp else 16.dp,
                    bottom = if (isCompactLandscape) 24.dp else 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 12.dp else 18.dp),
            ) {
                if (isCatalogSyncing) {
                    item(key = "home_sync_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(TiviMatePanelBg)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TiviMateFocusAccent,
                            )
                            Text(
                                text = "Xtream kataloğu (tüm kategoriler, filmler ve diziler) güncelleniyor…",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB5C7DC),
                            )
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
                                highQualityPoster = true,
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
                                highQualityPoster = true,
                                modifier = Modifier.width(posterWidth),
                            )
                        }
                    }
                }
            }

            // Subtle hint when user has content/playlists but hasn't watched anything yet
            if (!hasAnyRecent && hasAnyContent) {
                item(key = "recent_empty_hint") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(TiviMatePanelBg)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = TiviMateFocusAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.recent_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9CB0C5),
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
                .widthIn(min = 216.dp, max = 272.dp)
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
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF131C27),
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, Color(0xFF26384C)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChannelLogo(
                        title = targetItem.title,
                        logoUrl = targetItem.logoUrl,
                        size = 22.dp,
                    )
                    Text(
                        text = targetItem.title,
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
                    HomeDialogActionRow(
                        icon = if (targetItem.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        iconTintOverride = if (targetItem.favorite) TiviMateFocusAccent else null,
                        label = stringResource(
                            if (targetItem.favorite) R.string.remove_from_favorites else R.string.add_to_favorites
                        ),
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .focusRequester(favoriteFocusRequester)
                            .testTag("toggle_favorite_recent_button"),
                    )

                    HomeDialogActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.remove_recent_title),
                        destructive = true,
                        onClick = onConfirm,
                        modifier = Modifier.testTag("confirm_remove_recent_button"),
                    )

                    HomeDialogActionRow(
                        icon = Icons.Rounded.Close,
                        muted = true,
                        label = stringResource(R.string.cancel_action),
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cancel_remove_recent_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDialogActionRow(
    icon: ImageVector?,
    label: String,
    destructive: Boolean = false,
    muted: Boolean = false,
    iconTintOverride: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else Color.Transparent
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        destructive -> Color(0xFFF27A7A)
        muted -> Color(0xFF9BB0C6)
        else -> Color(0xFFE6EFF8)
    }
    val iconColor = when {
        isFocused -> TiviMateHighlightContent
        iconTintOverride != null -> iconTintOverride
        destructive -> Color(0xFFF27A7A)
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

@Composable
private fun HomeSectionHeader(
    icon: ImageVector,
    title: String,
    countText: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    tint = TiviMateFocusAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color(0xFF7D92A8),
                maxLines = 1,
            )
        }
        HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.65f), thickness = 0.75.dp)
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
    var isFocused by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val resolvedHeroUrl = remember(syncState.logoUrl) { upgradeArtworkUrl(syncState.logoUrl) }
    val heroBackdropRequest = remember(context, resolvedHeroUrl) {
        ImageRequest.Builder(context)
            .data(resolvedHeroUrl.ifBlank { R.drawable.img_stream_banner_1798105544246 })
            .size(Size.ORIGINAL)
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .crossfade(false)
            .build()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .tvAwareClickable(
                onClick = onResume,
                onLongClick = onLongClick,
            )
            .testTag("continue_watching_card"),
        shape = RoundedCornerShape(4.dp),
        color = TiviMatePanelBg,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) TiviMateHighlightBar else TiviMateDivider,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = heroBackdropRequest,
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
                                Color(0xFF0B1119).copy(alpha = 0.96f),
                                Color(0xFF0E141C).copy(alpha = 0.84f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.continue_watching).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = TiviMateFocusAccent,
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

                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPoster) {
                        PosterThumbnail(
                            title = syncState.channelTitle,
                            posterUrl = resolvedHeroUrl,
                            cornerRadius = 5.dp,
                            highQuality = true,
                            modifier = Modifier
                                .width(64.dp)
                                .height(96.dp),
                        )
                    } else {
                        ChannelLogo(
                            title = syncState.channelTitle,
                            logoUrl = resolvedHeroUrl,
                            size = 34.dp,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = syncState.channelTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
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
                                tint = Color(0xFF8CA0B6),
                                modifier = Modifier.size(13.dp),
                            )
                            val yearPrefix = syncState.releaseYear.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
                            Text(
                                text = "$yearPrefix${syncState.deviceName} • ${FormatUtils.formatRelativeTimeTr(syncState.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8CA0B6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isFocused) TiviMateHighlightBar else TiviMateFocusAccent)
                            .padding(horizontal = 14.dp)
                            .testTag("hero_resume_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isFocused) TiviMateHighlightContent else Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = if (syncState.parsedType == StreamContentType.VOD && syncState.positionMs > 3_000L) {
                                "${stringResource(R.string.resume_button)} (${FormatUtils.formatDuration(syncState.positionMs)})"
                            } else {
                                stringResource(R.string.watch_now)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isFocused) TiviMateHighlightContent else Color.White,
                            maxLines = 1,
                        )
                    }
                }

                if (syncState.parsedType == StreamContentType.VOD && syncState.positionMs > 0L) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(syncState.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = TiviMateFocusAccent,
                        )
                        if (syncState.durationMs > 0L) {
                            Text(
                                text = FormatUtils.formatDuration(syncState.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFF8CA0B6),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { syncState.progressFraction.coerceAtLeast(0.03f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = TiviMateFocusAccent,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Butt,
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
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else TiviMatePanelBg
    val primaryInk = if (isFocused) TiviMateHighlightContent else Color(0xFFE8F0F8)
    val secondaryInk = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else Color(0xFF7D92A8)

    Row(
        modifier = Modifier
            .width(224.dp)
            .height(66.dp)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .tvAwareClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("recent_live_card_${channel.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (isFocused) Color(0xFF172230) else TiviMateRowBg),
            contentAlignment = Alignment.Center,
        ) {
            if (channel.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = channel.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                )
            } else {
                ChannelLogo(title = channel.title, logoUrl = "", size = 28.dp)
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = channel.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (channel.tvArchive) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else TiviMateFocusAccent,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = channel.groupName.ifBlank { channel.lastDeviceName },
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
