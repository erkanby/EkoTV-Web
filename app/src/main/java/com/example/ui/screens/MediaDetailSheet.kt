package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.example.ui.components.tvFocusHighlight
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
        latestWatched ?: (allEpisodes.first() to null)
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                    cornerRadius = 16.dp,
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
                                    imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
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
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            if (item.progressFraction > 0f) {
                                LinearProgressIndicator(
                                    progress = { item.progressFraction },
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
                    onClick = { onPlayVod(item, false) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .focusRequester(primaryActionFocusRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                        .testTag("detail_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (item.hasResumableProgress) {
                            "${stringResource(R.string.resume_button)} (${FormatUtils.formatDuration(item.positionMs)})"
                        } else {
                            stringResource(R.string.watch_now)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (item.hasResumableProgress) {
                    OutlinedButton(
                        onClick = { onPlayVod(item, true) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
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
                            val initialSeason = resumeEp?.seasonNumber?.takeIf { it in seasonKeys } ?: seasonKeys.first()
                            var selectedSeason by remember(seasonKeys, initialSeason) { mutableIntStateOf(initialSeason) }
                            val episodes = seriesDetailState.data.seasons[selectedSeason].orEmpty()

                            if (resumeEp != null) {
                                val hasProgress = resumeProgress != null && resumeProgress.hasResumableProgress
                                val label = if (hasProgress) {
                                    "${stringResource(R.string.resume_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber} (${FormatUtils.formatDuration(resumeProgress!!.positionMs)})"
                                } else if (resumeProgress != null) {
                                    "${stringResource(R.string.resume_button)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                } else {
                                    "${stringResource(R.string.watch_now)} • S${resumeEp.seasonNumber}B${resumeEp.episodeNumber}"
                                }
                                Button(
                                    onClick = { onPlayEpisode(item, resumeEp) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .focusRequester(primaryActionFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                                        .testTag("detail_series_continue_button"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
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
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedSeason = season },
                                            label = { Text("Sezon $season") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                episodes.forEach { ep ->
                                    EpisodeRowCard(
                                        episode = ep,
                                        fallbackPoster = displayPoster,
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
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("episode_card_${episode.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PosterThumbnail(
                title = "B${episode.episodeNumber}",
                posterUrl = episode.coverUrl.ifBlank { fallbackPoster },
                cornerRadius = 10.dp,
                modifier = Modifier
                    .width(72.dp)
                    .height(50.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "S${episode.seasonNumber}B${episode.episodeNumber} • ${episode.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 3.dp),
                ) {
                    if (episode.rating.isNotBlank()) {
                        ImdbRatingBadge(rating = episode.rating, compact = true)
                    }
                    if (episode.durationText.isNotBlank()) {
                        Text(
                            text = episode.durationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (episode.plot.isNotBlank()) {
                    Text(
                        text = episode.plot,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.watch_now),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
