package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StreamContentType(val raw: String, val labelTr: String) {
    LIVE("LIVE", "CANLI"),
    VOD("VOD", "VOD"),
    SERIES("SERIES", "DİZİ");

    companion object {
        fun fromRaw(raw: String?): StreamContentType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: LIVE
    }
}

enum class PlaylistSourceType(val raw: String) {
    M3U("M3U"),
    XTREAM("XTREAM"),
    MANUAL("MANUAL");

    companion object {
        fun fromRaw(raw: String?): PlaylistSourceType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: M3U
    }
}

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sourceUrl: String = "",
    val sourceType: String = PlaylistSourceType.M3U.raw,
    val xtreamServer: String = "",
    val xtreamUsername: String = "",
    val xtreamPassword: String = "",
    val channelCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedSourceType: PlaylistSourceType
        get() = PlaylistSourceType.fromRaw(sourceType)

    val isXtream: Boolean
        get() = parsedSourceType == PlaylistSourceType.XTREAM &&
            xtreamServer.isNotBlank() &&
            xtreamUsername.isNotBlank() &&
            xtreamPassword.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ChannelItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playlistId: String = "",
    val title: String = "",
    val groupName: String = "",
    val streamUrl: String = "",
    val logoUrl: String = "",
    val contentType: String = StreamContentType.LIVE.raw,
    val rating: String = "",
    val releaseYear: String = "",
    val plot: String = "",
    val externalId: String = "",
    val categoryId: String = "",
    val tvArchive: Boolean = false,
    val tvArchiveDuration: Int = 0,
    val epgChannelId: String = "",
    val favorite: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastDeviceName: String = "",
    val lastPlayedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: StreamContentType
        get() = StreamContentType.fromRaw(contentType)

    val hasValidRating: Boolean
        get() {
            val score = rating.replace(',', '.').toDoubleOrNull() ?: return false
            return score > 0.0
        }

    val isWatched: Boolean
        get() = isVodWatched(parsedType, positionMs, durationMs)

    val progressFraction: Float
        get() = when {
            isWatched -> 1f
            parsedType == StreamContentType.VOD && durationMs > 0L && positionMs > 0L ->
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val hasResumableProgress: Boolean
        get() = parsedType == StreamContentType.VOD && positionMs > 3_000L && !isWatched
}

const val WATCHED_REMAINING_THRESHOLD_MS: Long = 120_000L

fun isVodWatched(
    type: StreamContentType,
    positionMs: Long,
    durationMs: Long,
): Boolean {
    if (type != StreamContentType.VOD || durationMs <= 0L || positionMs <= 0L) return false
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    if (remainingMs > WATCHED_REMAINING_THRESHOLD_MS) return false
    return if (durationMs > WATCHED_REMAINING_THRESHOLD_MS) {
        positionMs >= 30_000L
    } else {
        positionMs >= (durationMs / 2L)
    }
}

@Keep
@IgnoreExtraProperties
data class PlaybackSyncState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val playlistId: String = "",
    val channelTitle: String = "",
    val groupName: String = "",
    val streamUrl: String = "",
    val logoUrl: String = "",
    val contentType: String = StreamContentType.LIVE.raw,
    val rating: String = "",
    val releaseYear: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val deviceName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: StreamContentType
        get() = StreamContentType.fromRaw(contentType)

    val hasValidRating: Boolean
        get() {
            val score = rating.replace(',', '.').toDoubleOrNull() ?: return false
            return score > 0.0
        }

    val isWatched: Boolean
        get() = isVodWatched(parsedType, positionMs, durationMs)

    val progressFraction: Float
        get() = when {
            isWatched -> 1f
            parsedType == StreamContentType.VOD && durationMs > 0L && positionMs > 0L ->
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    fun toChannelItem(): ChannelItem = ChannelItem(
        id = channelId,
        userId = userId,
        playlistId = playlistId,
        title = channelTitle,
        groupName = groupName.ifBlank { "Genel" },
        streamUrl = streamUrl,
        logoUrl = logoUrl,
        contentType = contentType,
        rating = rating,
        releaseYear = releaseYear,
        positionMs = positionMs,
        durationMs = durationMs,
        lastDeviceName = deviceName,
        lastPlayedAt = updatedAt,
    )
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val autoResume: Boolean = true,
    val seekStepSeconds: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ParsedChannel(
    val title: String,
    val groupName: String,
    val streamUrl: String,
    val logoUrl: String,
    val contentType: StreamContentType,
    val rating: String = "",
    val releaseYear: String = "",
    val plot: String = "",
    val externalId: String = "",
    val categoryId: String = "",
    val tvArchive: Boolean = false,
    val tvArchiveDuration: Int = 0,
    val epgChannelId: String = "",
    val addedAtEpochSec: Long = 0L,
)

data class XtreamCategory(
    val id: String,
    val name: String,
    val contentType: StreamContentType,
    val count: Int = 0,
)

data class XtreamCatalog(
    val playlistId: String,
    val liveCategories: List<XtreamCategory>,
    val vodCategories: List<XtreamCategory>,
    val seriesCategories: List<XtreamCategory>,
    val items: List<ParsedChannel>,
    val fetchedAtMs: Long = System.currentTimeMillis(),
    val warnings: List<String> = emptyList(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    val liveItems: List<ParsedChannel> by lazy { items.filter { it.contentType == StreamContentType.LIVE } }
    val vodItems: List<ParsedChannel> by lazy { items.filter { it.contentType == StreamContentType.VOD } }
    val seriesItems: List<ParsedChannel> by lazy { items.filter { it.contentType == StreamContentType.SERIES } }

    val liveItemsByCategory: Map<String, List<ParsedChannel>> by lazy { liveItems.groupBy { it.categoryId } }
    val vodItemsByCategory: Map<String, List<ParsedChannel>> by lazy { vodItems.groupBy { it.categoryId } }
    val seriesItemsByCategory: Map<String, List<ParsedChannel>> by lazy { seriesItems.groupBy { it.categoryId } }

    val liveStreamUrlSet: Set<String> by lazy {
        HashSet<String>(liveItems.size * 2).apply {
            liveItems.forEach { add(it.streamUrl) }
        }
    }
    val liveArchiveDurationMap: Map<String, Int> by lazy {
        HashMap<String, Int>().apply {
            liveItems.forEach { item ->
                if (item.tvArchive && item.tvArchiveDuration > 0) {
                    put(item.streamUrl, item.tvArchiveDuration)
                }
            }
        }
    }

    val liveCount: Int get() = liveItems.size
    val vodCount: Int get() = vodItems.size
    val seriesCount: Int get() = seriesItems.size
    val totalCategoryCount: Int
        get() = liveCategories.size + vodCategories.size + seriesCategories.size

    fun itemsFor(type: StreamContentType): List<ParsedChannel> = when (type) {
        StreamContentType.LIVE -> liveItems
        StreamContentType.VOD -> vodItems
        StreamContentType.SERIES -> seriesItems
    }

    fun itemsForCategory(type: StreamContentType, categoryId: String): List<ParsedChannel> = when (type) {
        StreamContentType.LIVE -> liveItemsByCategory[categoryId].orEmpty()
        StreamContentType.VOD -> vodItemsByCategory[categoryId].orEmpty()
        StreamContentType.SERIES -> seriesItemsByCategory[categoryId].orEmpty()
    }

    fun categoriesFor(type: StreamContentType): List<XtreamCategory> = when (type) {
        StreamContentType.LIVE -> liveCategories
        StreamContentType.VOD -> vodCategories
        StreamContentType.SERIES -> seriesCategories
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
    }
}

data class EpgProgram(
    val id: String,
    val epgId: String = "",
    val title: String,
    val description: String = "",
    val startRaw: String = "",
    val endRaw: String = "",
    val startTimestampMs: Long = 0L,
    val stopTimestampMs: Long = 0L,
    val nowPlaying: Boolean = false,
    val hasArchive: Boolean = false,
) {
    val durationMinutes: Int
        get() = if (stopTimestampMs > startTimestampMs) {
            ((stopTimestampMs - startTimestampMs) / 60_000L).toInt().coerceAtLeast(1)
        } else {
            60
        }

    fun isCurrentlyAiring(nowMs: Long): Boolean {
        if (startTimestampMs > 0L && stopTimestampMs > startTimestampMs) {
            return nowMs in startTimestampMs until stopTimestampMs
        }
        return nowPlaying
    }

    fun isPast(nowMs: Long): Boolean =
        stopTimestampMs > 0L && stopTimestampMs <= nowMs

    fun isFuture(nowMs: Long): Boolean =
        startTimestampMs > nowMs

    fun canPlayCatchUp(nowMs: Long, channelHasArchive: Boolean, archiveDays: Int): Boolean {
        if (startTimestampMs <= 0L || stopTimestampMs <= startTimestampMs) return false
        if (isFuture(nowMs) || isCurrentlyAiring(nowMs)) return false
        val archiveSupported = hasArchive || channelHasArchive
        if (!archiveSupported) return false
        if (archiveDays > 0) {
            val cutoffMs = nowMs - archiveDays.toLong() * 24L * 60L * 60L * 1000L
            if (stopTimestampMs < cutoffMs) return false
        }
        return true
    }

    fun progressFraction(nowMs: Long): Float {
        if (startTimestampMs <= 0L || stopTimestampMs <= startTimestampMs) return 0f
        return ((nowMs - startTimestampMs).toFloat() / (stopTimestampMs - startTimestampMs).toFloat())
            .coerceIn(0f, 1f)
    }
}

data class ActiveCatchUpPlayback(
    val program: EpgProgram,
    val primaryUrl: String,
    val fallbackUrl: String,
    val isLiveTimeshift: Boolean = false,
    val timeshiftStartEpochMs: Long = 0L,
    val initialSeekOffsetMs: Long = 0L,
)

data class SeriesEpisode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val streamUrl: String,
    val coverUrl: String,
    val durationText: String,
    val plot: String,
    val rating: String,
)

data class SeriesDetailInfo(
    val plot: String,
    val rating: String,
    val releaseYear: String,
    val coverUrl: String,
    val seasons: Map<Int, List<SeriesEpisode>>,
    val backdropUrl: String = "",
    val genre: String = "",
    val cast: String = "",
    val director: String = "",
)

data class VodDetailInfo(
    val plot: String,
    val rating: String,
    val releaseYear: String,
    val coverUrl: String,
    val durationText: String,
    val genre: String,
    val backdropUrl: String = "",
    val cast: String = "",
    val director: String = "",
)

data class BrowseMediaPreview(
    val itemId: String,
    val title: String,
    val plot: String = "",
    val rating: String = "",
    val releaseYear: String = "",
    val durationText: String = "",
    val genre: String = "",
    val cast: String = "",
    val director: String = "",
    val backdropUrl: String = "",
    val posterUrl: String = "",
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
