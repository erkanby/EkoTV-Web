package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChannelItem
import com.example.data.SeriesDetailInfo
import com.example.data.SeriesEpisode
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.VodDetailInfo
import com.example.ui.components.FormatUtils
import com.example.ui.components.ImdbRatingBadge
import com.example.ui.components.PosterThumbnail
import com.example.ui.components.StreamTypeBadge
import com.example.ui.components.WatchedBadge
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailSheet(
    item: ChannelItem,
    seriesDetailState: UiState<SeriesDetailInfo>?,
    vodDetailInfo: VodDetailInfo?,
    onDismiss: () -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onPlayVod: (ChannelItem, Boolean) -> Unit,
    onPlayEpisode: (ChannelItem, SeriesEpisode) -> Unit,
    watchedChannels: List<ChannelItem> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isSeries = item.parsedType == StreamContentType.SERIES
    val primaryActionFocusRequester = remember(item.id) { FocusRequester() }

    val seriesDetail = (seriesDetailState as? UiState.Success)?.data
    val watchedByUrl = remember(watchedChannels) {
        watchedChannels.associateBy { it.streamUrl }
    }
    val seriesResumeTarget = remember(seriesDetail, watchedByUrl) {
        if (seriesDetail == null) return@remember null
        val allEpisodes = seriesDetail.seasons.entries
            .sortedBy { it.key }
            .flatMap { (_, eps) -> eps.sortedBy { it.episodeNumber } }
        if (allEpisodes.isEmpty()) return@remember null
        val watchedMatches = allEpisodes.mapNotNull { ep ->
            val progress = watchedByUrl[ep.streamUrl]
            if (progress != null && (progress.lastPlayedAt != null || progress.positionMs > 0L)) {
                ep to progress
            } else {
                null
            }
        }
        val latestWatched = watchedMatches.maxWithOrNull(
            compareBy<Pair<SeriesEpisode, ChannelItem>> { it.second.lastPlayedAt?.seconds ?: 0L }
                .thenBy { it.second.lastPlayedAt?.nanoseconds ?: 0 }
                .thenBy { it.second.updatedAt?.seconds ?: 0L }
        )
        if (latestWatched != null && latestWatched.second.isWatched) {
            val latestIdx = allEpisodes.indexOfFirst { it.id == latestWatched.first.id }
            val nextEpisode = if (latestIdx >= 0 && latestIdx + 1 < allEpisodes.size) {
                allEpisodes[latestIdx + 1]
            } else {
                null
            }
            if (nextEpisode != null) {
                Triple(nextEpisode, watchedByUrl[nextEpisode.streamUrl], true)
            } else {
                Triple(latestWatched.first, latestWatched.second, false)
            }
        } else if (latestWatched != null) {
            Triple(latestWatched.first, latestWatched.second, false)
        } else {
            Triple(allEpisodes.first(), null, false)
        }
    }

    LaunchedEffect(item.id, isSeries, seriesResumeTarget?.first?.id) {
        if (!isSeries || seriesResumeTarget != null) {
            delay(120L)
            try {
                primaryActionFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore if primary action isn't attached yet
            }
        }
    }
    val displayPoster = when {
        !vodDetailInfo?.coverUrl.isNullOrBlank() -> vodDetailInfo!!.coverUrl
        !seriesDetail?.coverUrl.isNullOrBlank() -> seriesDetail!!.coverUrl
        else -> item.logoUrl
    }
    val displayRating = when {
        !vodDetailInfo?.rating.isNullOrBlank() -> vodDetailInfo!!.rating
        !seriesDetail?.rating.isNullOrBlank() -> seriesDetail!!.rating
        else -> item.rating
    }
    val displayYear = when {
        !vodDetailInfo?.releaseYear.isNullOrBlank() -> vodDetailInfo!!.releaseYear
        !seriesDetail?.releaseYear.isNullOrBlank() -> seriesDetail!!.releaseYear
        else -> item.releaseYear
    }
    val displayPlot = when {
        !vodDetailInfo?.plot.isNullOrBlank() -> vodDetailInfo!!.plot
        !seriesDetail?.plot.isNullOrBlank() -> seriesDetail!!.plot
        else -> item.plot
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        containerColor = TiviMatePanelBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top poster + title + badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                PosterThumbnail(
                    title = item.title,
                    posterUrl = displayPoster,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .width(114.dp)
                        .aspectRatio(2f / 3f),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleFavorite(item) },
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape)
                                    .testTag("detail_favorite_button"),
                            ) {
                                Icon(
                                    imageVector = if (item.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = stringResource(R.string.cd_favorite),
                                    tint = if (item.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape)
                                    .testTag("detail_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close_player),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StreamTypeBadge(type = item.parsedType)
                        if (!isSeries && item.isWatched) {
                            WatchedBadge(compact = true)
                        }
                        if (displayRating.isNotBlank()) {
                            ImdbRatingBadge(rating = displayRating)
                        }
                    }

                    val metaParts = buildList {
                        if (displayYear.isNotBlank()) add(displayYear)
                        if (!vodDetailInfo?.durationText.isNullOrBlank()) add(vodDetailInfo!!.durationText)
                        val genreOrGroup = vodDetailInfo?.genre?.takeIf { it.isNotBlank() } ?: item.groupName
                        if (genreOrGroup.isNotBlank()) add(genreOrGroup)
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (!isSeries && item.hasResumableProgress) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (item.durationMs > 0L) {
                                    "${FormatUtils.formatDuration(item.positionMs)} / ${FormatUtils.formatDuration(item.durationMs)}"
                                } else {
                                    "${FormatUtils.formatDuration(item.positionMs)} noktasında"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = TiviMateFocusAccent,
                            )
                            if (item.progressFraction > 0f) {
                                LinearProgressIndicator(
                                    progress = { item.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp),
                                    color = TiviMateFocusAccent,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    strokeCap = StrokeCap.Butt,
                                )
                            }
                        }
                    }
                }
            }

            if (displayPlot.isNotBlank()) {
                Text(
                    text = displayPlot,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!isSeries) {
                // VOD Action Buttons — auto-focused so pressing OK resumes/plays immediately
                Button(
                    onClick = { onPlayVod(item, item.isWatched) },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TiviMateFocusAccent,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .focusRequester(primaryActionFocusRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                        .testTag("detail_play_button"),
                ) {
                    Icon(
                        imageVector = if (item.isWatched) Icons.Rounded.RestartAlt else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            item.isWatched -> stringResource(R.string.rewatch_button)
                            item.hasResumableProgress -> "${stringResource(R.string.resume_button)} (${FormatUtils.formatDuration(item.positionMs)})"
                            else -> stringResource(R.string.watch_now)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (item.hasResumableProgress) {
                    OutlinedButton(
                        onClick = { onPlayVod(item, true) },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, TiviMateDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                            .testTag("detail_restart_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(text = stringResource(R.string.restart_from_start))
                    }
                }
            } else {
                // Series Seasons & Episodes
                Text(
                    text = stringResource(R.string.episodes_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                when (seriesDetailState) {
                    is UiState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.episodes_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is UiState.Error -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = seriesDetailState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    is UiState.Success -> {
                        val seasonKeys = remember(seriesDetailState.data) {
                            seriesDetailState.data.seasons.keys.sorted()
                        }
                        if (seasonKeys.isEmpty()) {
                            Text(
                                text = "Bu dizi için bölüm bilgisi bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val resumeEp = seriesResumeTarget?.first
                            val resumeProgress = seriesResumeTarget?.second
                            val isNextAfterWatched = seriesResumeTarget?.third == true
                            val initialSeason = resumeEp?.seasonNumber?.takeIf { it in seasonKeys } ?: seasonKeys.first()
                            var selectedSeason by remember(seasonKeys, initialSeason) { mutableIntStateOf(initialSeason) }
                            val episodes = remember(seriesDetailState.data, selectedSeason, watchedByUrl) {
                                val rawEpisodes = seriesDetailState.data.seasons[selectedSeason].orEmpty()
                                val (unwatched, watched) = rawEpisodes.partition { ep ->
                                    watchedByUrl[ep.streamUrl]?.isWatched != true
                                }
                                unwatched + watched
                            }

                            if (resumeEp != null) {
                                val hasProgress = resumeProgress != null && resumeProgress.hasResumableProgress
                                val isWatchedEp = resumeProgress != null && resumeProgress.isWatched
                                val label = when {
                                    hasProgress -> "${stringResource(R.string.resume_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber} (${FormatUtils.formatDuration(resumeProgress!!.positionMs)})"
                                    isNextAfterWatched -> "${stringResource(R.string.next_episode_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                    isWatchedEp -> "${stringResource(R.string.rewatch_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                    resumeProgress != null -> "${stringResource(R.string.resume_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                    else -> "${stringResource(R.string.watch_now)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                }
                                Button(
                                    onClick = { onPlayEpisode(item, resumeEp) },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TiviMateFocusAccent,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .focusRequester(primaryActionFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(4.dp))
                                        .testTag("detail_series_continue_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isWatchedEp) Icons.Rounded.RestartAlt else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (seasonKeys.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(seasonKeys, key = { it }) { season ->
                                        val selected = season == selectedSeason
                                        var chipFocused by remember { mutableStateOf(false) }
                                        val chipBg = when {
                                            chipFocused -> TiviMateHighlightBar
                                            selected -> TiviMateFocusFill
                                            else -> TiviMateRowBg
                                        }
                                        val chipFg = when {
                                            chipFocused -> TiviMateHighlightContent
                                            selected -> Color.White
                                            else -> Color(0xFFB5C7DC)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .onFocusChanged { state ->
                                                    val next = state.isFocused || state.hasFocus
                                                    if (chipFocused != next) chipFocused = next
                                                }
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(chipBg)
                                                .clickable { selectedSeason = season }
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Sezon $season",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (chipFocused || selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = chipFg,
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                episodes.forEach { ep ->
                                    EpisodeRowCard(
                                        episode = ep,
                                        fallbackPoster = displayPoster,
                                        watchedProgress = watchedByUrl[ep.streamUrl],
                                        onClick = { onPlayEpisode(item, ep) },
                                    )
                                }
                            }
                        }
                    }

                    null -> {
                        Text(
                            text = "Bu dizi için Xtream sunucu bilgisi gerekli.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: SeriesEpisode,
    fallbackPoster: String,
    watchedProgress: ChannelItem?,
    onClick: () -> Unit,
) {
    val isWatched = watchedProgress?.isWatched == true
    val hasPartial = watchedProgress?.hasResumableProgress == true
    val progressFrac = watchedProgress?.progressFraction ?: 0f
    var isFocused by remember { mutableStateOf(false) }

    val bgColor = if (isFocused) TiviMateHighlightBar else Color.Transparent
    val primaryInk = if (isFocused) TiviMateHighlightContent else Color(0xFFEBF2F9)
    val secondaryInk = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else Color(0xFF7D92A8)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag("episode_card_${episode.id}"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PosterThumbnail(
                    title = "B${episode.episodeNumber}",
                    posterUrl = episode.coverUrl.ifBlank { fallbackPoster },
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .width(72.dp)
                        .height(48.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "S${episode.seasonNumber}B${episode.episodeNumber} • ${episode.title}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 3.dp),
                    ) {
                        if (isWatched) {
                            WatchedBadge(compact = true)
                        } else if (hasPartial && watchedProgress != null) {
                            Text(
                                text = FormatUtils.formatDuration(watchedProgress.positionMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                            )
                        }
                        if (episode.rating.isNotBlank()) {
                            ImdbRatingBadge(rating = episode.rating, compact = true)
                        }
                        if (episode.durationText.isNotBlank()) {
                            Text(
                                text = episode.durationText,
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryInk,
                            )
                        }
                    }
                    if (episode.plot.isNotBlank()) {
                        Text(
                            text = episode.plot,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (isWatched) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isWatched) R.string.watched_badge else R.string.watch_now),
                    tint = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (progressFrac > 0f) {
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { progressFrac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                    trackColor = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Butt,
                )
            }
        }
        if (!isFocused) {
            HorizontalDivider(color = TiviMateDivider.copy(alpha = 0.6f), thickness = 0.75.dp)
        }
    }
}
