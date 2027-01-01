package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveCatchUpPlayback
import com.example.data.ChannelItem
import com.example.data.EpgProgram
import com.example.data.UiState
import com.example.ui.components.CatchUpBadge
import com.example.ui.components.ChannelLogo
import com.example.ui.components.FormatUtils
import com.example.ui.components.SteadyListBringIntoViewSpec
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMatePanelBg
import kotlinx.coroutines.delay

private sealed interface EpgListRow {
    data class DayHeader(val key: String, val label: String) : EpgListRow
    data class ProgramRow(val key: String, val program: EpgProgram) : EpgListRow
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpgTimelinePanel(
    channel: ChannelItem,
    epgState: UiState<List<EpgProgram>>?,
    activeCatchUp: ActiveCatchUpPlayback?,
    onSelectCatchUp: (EpgProgram) -> Unit,
    onReturnToLive: () -> Unit,
    onRefreshEpg: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    isSideDrawer: Boolean = false,
    onCloseDrawer: (() -> Unit)? = null,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val listState = rememberLazyListState()
    val rowRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val headerRefreshRequester = remember { FocusRequester() }
    val programs = (epgState as? UiState.Success)?.data.orEmpty()

    val flatRows = remember(programs, nowMs) {
        buildList<EpgListRow> {
            var lastDayKey = ""
            programs.forEachIndexed { idx, program ->
                val dayKey = FormatUtils.formatEpgDayKey(program.startTimestampMs)
                if (dayKey.isNotBlank() && dayKey != lastDayKey) {
                    lastDayKey = dayKey
                    add(
                        EpgListRow.DayHeader(
                            key = "day_$dayKey",
                            label = FormatUtils.formatEpgDayHeaderTr(program.startTimestampMs, nowMs),
                        )
                    )
                }
                add(EpgListRow.ProgramRow(key = "epg_${program.id}_${program.startTimestampMs}_$idx", program = program))
            }
        }
    }

    val initialTargetRowIndex = remember(flatRows, activeCatchUp, nowMs) {
        val catchUpIdx = if (activeCatchUp != null) {
            flatRows.indexOfFirst { row ->
                row is EpgListRow.ProgramRow &&
                    row.program.id == activeCatchUp.program.id &&
                    row.program.startTimestampMs == activeCatchUp.program.startTimestampMs
            }
        } else {
            -1
        }
        when {
            catchUpIdx >= 0 -> catchUpIdx
            else -> {
                val liveIdx = flatRows.indexOfFirst { row ->
                    row is EpgListRow.ProgramRow && row.program.isCurrentlyAiring(nowMs)
                }
                if (liveIdx >= 0) {
                    liveIdx
                } else {
                    val upcomingIdx = flatRows.indexOfFirst { row ->
                        row is EpgListRow.ProgramRow && !row.program.isPast(nowMs)
                    }
                    if (upcomingIdx >= 0) {
                        upcomingIdx
                    } else {
                        flatRows.indexOfLast { it is EpgListRow.ProgramRow }
                    }
                }
            }
        }
    }

    var scrolledChannelKey by remember { mutableStateOf("") }
    LaunchedEffect(channel.id, flatRows.size, isSideDrawer, epgState is UiState.Success) {
        if (flatRows.isNotEmpty() && initialTargetRowIndex >= 0) {
            val targetKey = "${channel.id}_${flatRows.size}"
            if (scrolledChannelKey != targetKey) {
                // Show 1-2 past catch-up programs right above the live/active program for instant discovery
                listState.scrollToItem((initialTargetRowIndex - 2).coerceAtLeast(0))
                scrolledChannelKey = targetKey
            }
            if (isSideDrawer) {
                val targetRowKey = (flatRows.getOrNull(initialTargetRowIndex) as? EpgListRow.ProgramRow)?.key
                if (targetRowKey != null) {
                    delay(70L)
                    repeat(8) {
                        val req = rowRequesters[targetRowKey]
                        if (req != null && runCatching { req.requestFocus() }.isSuccess) {
                            return@LaunchedEffect
                        }
                        delay(35L)
                    }
                }
            }
        } else if (isSideDrawer && (epgState is UiState.Error || (epgState is UiState.Success && flatRows.isEmpty()))) {
            delay(70L)
            runCatching { headerRefreshRequester.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isSideDrawer) TiviMatePanelBg
                else MaterialTheme.colorScheme.background
            ),
    ) {
        // Channel & EPG Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isSideDrawer) 12.dp else 14.dp,
                            vertical = if (isSideDrawer) 8.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isSideDrawer) {
                        ChannelLogo(
                            title = channel.title,
                            logoUrl = channel.logoUrl,
                            size = 30.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.EventNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSideDrawer) stringResource(R.string.epg_title) else channel.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isSideDrawer) channel.title else stringResource(R.string.epg_title),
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

                    if (!isSideDrawer) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape)
                                .testTag("epg_header_favorite"),
                        ) {
                            Icon(
                                imageVector = if (channel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (channel.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefreshEpg,
                        modifier = Modifier
                            .focusRequester(headerRefreshRequester)
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("epg_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.epg_refresh),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }

                    if (onCloseDrawer != null) {
                        IconButton(
                            onClick = onCloseDrawer,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape)
                                .testTag("epg_drawer_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_toggle_epg),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Active Catch-Up Banner with Return to Live CTA
                if (activeCatchUp != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (activeCatchUp.isLiveTimeshift) R.string.live_timeshift_badge
                                        else R.string.catchup_watching_badge
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = activeCatchUp.program.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onReturnToLive)
                                    .testTag("epg_return_live_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = LivePulseRed,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LiveTv,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.catchup_return_live),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }

        // Unified Chronological EPG Content
        when (epgState) {
            null, is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.secondary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = stringResource(R.string.epg_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = epgState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onRefreshEpg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.epg_refresh))
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (flatRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = stringResource(R.string.epg_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onRefreshEpg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.epg_refresh))
                            }
                        }
                    }
                } else {
                    CompositionLocalProvider(
                        LocalOverscrollFactory provides null,
                        LocalBringIntoViewSpec provides SteadyListBringIntoViewSpec,
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("epg_program_list"),
                            contentPadding = PaddingValues(
                                horizontal = if (isSideDrawer) 10.dp else 12.dp,
                                vertical = 10.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(flatRows, key = { row ->
                                when (row) {
                                    is EpgListRow.DayHeader -> row.key
                                    is EpgListRow.ProgramRow -> row.key
                                }
                            }) { row ->
                                when (row) {
                                    is EpgListRow.DayHeader -> {
                                        EpgDayDivider(label = row.label)
                                    }

                                    is EpgListRow.ProgramRow -> {
                                        val program = row.program
                                        val isCurrentLive = program.isCurrentlyAiring(nowMs)
                                        val isPlayingThisCatchUp = activeCatchUp != null &&
                                            activeCatchUp.program.id == program.id &&
                                            activeCatchUp.program.startTimestampMs == program.startTimestampMs
                                        val canCatchUp = program.canPlayCatchUp(
                                            nowMs = nowMs,
                                            channelHasArchive = channel.tvArchive,
                                            archiveDays = channel.tvArchiveDuration,
                                        )
                                        val rowRequester = remember(row.key) { FocusRequester() }
                                        DisposableEffect(row.key, rowRequester) {
                                            rowRequesters[row.key] = rowRequester
                                            onDispose { rowRequesters.remove(row.key, rowRequester) }
                                        }
                                        EpgProgramRowCard(
                                            program = program,
                                            nowMs = nowMs,
                                            isCurrentLive = isCurrentLive,
                                            isWatchingLive = isCurrentLive && activeCatchUp == null,
                                            isPlayingCatchUp = isPlayingThisCatchUp,
                                            canPlayCatchUp = canCatchUp,
                                            isSideDrawer = isSideDrawer,
                                            rowFocusRequester = rowRequester,
                                            onClick = {
                                                when {
                                                    isCurrentLive -> onReturnToLive()
                                                    canCatchUp -> onSelectCatchUp(program)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpgDayDivider(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun EpgProgramRowCard(
    program: EpgProgram,
    nowMs: Long,
    isCurrentLive: Boolean,
    isWatchingLive: Boolean,
    isPlayingCatchUp: Boolean,
    canPlayCatchUp: Boolean,
    isSideDrawer: Boolean,
    rowFocusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val clickable = isCurrentLive || canPlayCatchUp
    val isFuture = program.isFuture(nowMs)
    val startStr = FormatUtils.formatEpgTime(program.startTimestampMs, program.startRaw)
    val endStr = FormatUtils.formatEpgTime(program.stopTimestampMs, program.endRaw)
    var isFocused by remember { mutableStateOf(false) }

    val containerColor = when {
        isFocused -> TiviMateFocusFill
        isPlayingCatchUp -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        isWatchingLive -> LivePulseRed.copy(alpha = 0.14f)
        isCurrentLive -> MaterialTheme.colorScheme.surfaceContainerHigh
        canPlayCatchUp -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
    }
    val borderColor = when {
        isFocused -> TiviMateFocusAccent
        isPlayingCatchUp -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        isWatchingLive -> LivePulseRed.copy(alpha = 0.55f)
        canPlayCatchUp -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .focusRequester(rowFocusRequester)
            .onFocusChanged { state ->
                val focusedNow = state.isFocused || state.hasFocus
                if (isFocused != focusedNow) {
                    isFocused = focusedNow
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (clickable) {
                            onClick()
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT -> isSideDrawer
                    else -> false
                }
            }
            .clip(shape)
            .then(
                if (clickable) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier.focusable()
                }
            )
            .testTag("epg_item_${program.id}"),
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Time range column
                Column(
                    modifier = Modifier.width(50.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = startStr.ifBlank { "--:--" },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = when {
                            isPlayingCatchUp -> MaterialTheme.colorScheme.primary
                            isCurrentLive -> LivePulseRed
                            canPlayCatchUp -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                    if (endStr.isNotBlank()) {
                        Text(
                            text = endStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }

                // Program Title & Description
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = program.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isCurrentLive || isPlayingCatchUp) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (!clickable && !isCurrentLive) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (program.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = program.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right Status / Catch-Up Pill
                when {
                    isPlayingCatchUp -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.epg_playing_catchup),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    isCurrentLive -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LivePulseRed.copy(alpha = if (isWatchingLive) 0.22f else 0.90f),
                            border = BorderStroke(1.dp, LivePulseRed.copy(alpha = 0.65f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isWatchingLive) LivePulseRed else Color.White)
                                )
                                Text(
                                    text = if (isWatchingLive) stringResource(R.string.live_badge) else stringResource(R.string.catchup_return_live),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isWatchingLive) LivePulseRed else Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    canPlayCatchUp -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.catchup_watch_action),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    isFuture -> {
                        Text(
                            text = stringResource(R.string.epg_upcoming),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.epg_past_no_archive),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (isCurrentLive) {
                LinearProgressIndicator(
                    progress = { program.progressFraction(nowMs) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = LivePulseRed,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}
