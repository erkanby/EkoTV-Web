package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveCatchUpPlayback
import com.example.data.BrowseMediaPreview
import com.example.data.ChannelItem
import com.example.data.EpgProgram
import com.example.data.IptvRepository
import com.example.data.M3uParser
import com.example.data.PlaybackSyncState
import com.example.data.Playlist
import com.example.data.SeriesDetailInfo
import com.example.data.SeriesEpisode
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.VodDetailInfo
import com.example.data.XtreamCatalog
import com.example.data.XtreamCategory
import com.example.data.isVodWatched
import com.example.ui.screens.IptvStreamHttpClient
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaylistCategoryJump(
    val playlistId: String,
    val contentType: StreamContentType,
    val categoryId: String?,
)

data class CategoryScrollAnchor(
    val anchorItemId: String = "",
    val rawIndex: Int = 0,
    val rawOffset: Int = 0,
    val cols: Int = 2,
    val isSplitPane: Boolean = false,
)

data class BrowseScrollState(
    val selectedPlaylistFilterId: String? = null,
    val selectedCategoryKey: String? = null,
    val searchQuery: String = "",
    val visibleLimit: Int = 120,
    val categoryScrollIndex: Int = 0,
    val categoryScrollOffset: Int = 0,
    val categoryPositions: Map<String, CategoryScrollAnchor> = emptyMap(),
    val lastSelectedItemId: String = "",
)

data class PlaylistScrollState(
    val selectedPlaylistId: String? = null,
    val selectedSectionRaw: String = StreamContentType.LIVE.raw,
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val visibleLimit: Int = 120,
    val scrollPositions: Map<String, CategoryScrollAnchor> = emptyMap(),
)

data class PlayerLiveCategory(
    val id: String,
    val name: String,
    val count: Int,
)

class IptvViewModel(
    private val repository: IptvRepository,
    private val currentUserId: String,
) : ViewModel() {

    val playlistsState: StateFlow<UiState<List<Playlist>>> = repository.observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { list ->
            syncXtreamCatalogsFor(list)
            UiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing playlists", root)
            emit(UiState.Error(root.message ?: "Listeler yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val channelsState: StateFlow<UiState<List<ChannelItem>>> = repository.observeChannels(currentUserId)
        .map<List<ChannelItem>, UiState<List<ChannelItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing channels", root)
            emit(UiState.Error(root.message ?: "Kanallar yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val syncState: StateFlow<PlaybackSyncState?> = repository.observeSyncState(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing sync state", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences(userId = currentUserId),
        )

    private val _xtreamCatalogs = MutableStateFlow<Map<String, XtreamCatalog>>(emptyMap())
    val xtreamCatalogs: StateFlow<Map<String, XtreamCatalog>> = _xtreamCatalogs.asStateFlow()

    private val _catalogLoadingIds = MutableStateFlow<Set<String>>(emptySet())
    val catalogLoadingIds: StateFlow<Set<String>> = _catalogLoadingIds.asStateFlow()

    private val _catalogErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val catalogErrors: StateFlow<Map<String, String>> = _catalogErrors.asStateFlow()

    private val autoRequestedIds = mutableSetOf<String>()

    // Curated lightweight poster showcase for HomeScreen (combines Xtream + Firestore without flattening 30k items into UI)
    val homePosterShowcase: StateFlow<List<ChannelItem>> = combine(
        channelsState,
        _xtreamCatalogs,
    ) { chState, catalogs ->
        val cloudList = (chState as? UiState.Success)?.data.orEmpty()
        val overlayByUrl = cloudList.associateBy { it.streamUrl }
        val result = mutableListOf<ChannelItem>()
        val seenUrls = HashSet<String>()

        // Prefer Xtream VOD/Series with posters and high IMDb ratings
        catalogs.values.forEach { cat ->
            val topMovies = cat.items
                .asSequence()
                .filter { it.contentType == StreamContentType.VOD && it.logoUrl.isNotBlank() }
                .sortedByDescending { it.rating.replace(',', '.').toDoubleOrNull() ?: 0.0 }
                .take(12)
            val topSeries = cat.items
                .asSequence()
                .filter { it.contentType == StreamContentType.SERIES && it.logoUrl.isNotBlank() }
                .sortedByDescending { it.rating.replace(',', '.').toDoubleOrNull() ?: 0.0 }
                .take(12)

            (topMovies + topSeries).forEach { p ->
                if (seenUrls.add(p.streamUrl)) {
                    val overlay = overlayByUrl[p.streamUrl]
                    result.add(
                        overlay ?: ChannelItem(
                            id = M3uParser.channelDocId(p.streamUrl),
                            userId = currentUserId,
                            playlistId = cat.playlistId,
                            title = p.title,
                            groupName = p.groupName,
                            streamUrl = p.streamUrl,
                            logoUrl = p.logoUrl,
                            contentType = p.contentType.raw,
                            rating = p.rating,
                            releaseYear = p.releaseYear,
                            plot = p.plot,
                            externalId = p.externalId,
                            categoryId = p.categoryId,
                        )
                    )
                }
            }
        }

        // Fill with Firestore VOD/Series (demo or M3U movies)
        cloudList
            .filter { it.parsedType == StreamContentType.VOD || it.parsedType == StreamContentType.SERIES }
            .forEach { ch ->
                if (seenUrls.add(ch.streamUrl)) {
                    result.add(ch)
                }
            }

        result.sortedWith(
            compareByDescending<ChannelItem> { it.logoUrl.isNotBlank() }
                .thenByDescending { it.rating.replace(',', '.').toDoubleOrNull() ?: 0.0 }
        ).take(24)
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    // Top provider categories across Xtream catalogs for instant jumping on HomeScreen
    val homeProviderCategories: StateFlow<List<Pair<String, XtreamCategory>>> = _xtreamCatalogs
        .map { catalogs ->
            val out = mutableListOf<Pair<String, XtreamCategory>>()
            catalogs.values.forEach { cat ->
                cat.liveCategories.take(12).forEach { out.add(cat.playlistId to it) }
                cat.vodCategories.take(10).forEach { out.add(cat.playlistId to it) }
                cat.seriesCategories.take(10).forEach { out.add(cat.playlistId to it) }
            }
            out
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    private val _pendingJump = MutableStateFlow<PlaylistCategoryJump?>(null)
    val pendingJump: StateFlow<PlaylistCategoryJump?> = _pendingJump.asStateFlow()

    private val browseScrollStates = mutableMapOf<StreamContentType, BrowseScrollState>()
    private var playlistScrollState = PlaylistScrollState()
    // Instant in-memory per-stream progress cache so switching episodes and returning immediately
    // resumes at the exact last timestamp without waiting for Firestore round-trips.
    private val localVodProgressCache = mutableMapOf<String, Pair<Long, Long>>()

    fun getBrowseScrollState(contentType: StreamContentType): BrowseScrollState =
        browseScrollStates[contentType] ?: BrowseScrollState()

    fun updateBrowseScrollState(
        contentType: StreamContentType,
        transform: (BrowseScrollState) -> BrowseScrollState,
    ) {
        val current = browseScrollStates[contentType] ?: BrowseScrollState()
        browseScrollStates[contentType] = transform(current)
    }

    fun getPlaylistScrollState(): PlaylistScrollState = playlistScrollState

    fun updatePlaylistScrollState(transform: (PlaylistScrollState) -> PlaylistScrollState) {
        playlistScrollState = transform(playlistScrollState)
    }

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _activePlayerChannel = MutableStateFlow<ChannelItem?>(null)
    val activePlayerChannel: StateFlow<ChannelItem?> = _activePlayerChannel.asStateFlow()

    private val _isPlayerMinimized = MutableStateFlow(false)
    val isPlayerMinimized: StateFlow<Boolean> = _isPlayerMinimized.asStateFlow()

    private val _activeChannelEpgState = MutableStateFlow<UiState<List<EpgProgram>>?>(null)
    val activeChannelEpgState: StateFlow<UiState<List<EpgProgram>>?> = _activeChannelEpgState.asStateFlow()

    private val _activeCatchUp = MutableStateFlow<ActiveCatchUpPlayback?>(null)
    val activeCatchUp: StateFlow<ActiveCatchUpPlayback?> = _activeCatchUp.asStateFlow()

    val activeChannelSupportsTimeshift: StateFlow<Boolean> = combine(
        _activePlayerChannel,
        playlistsState,
        _xtreamCatalogs,
        _activeChannelEpgState,
    ) { active, plState, catalogs, epgState ->
        if (active == null || active.parsedType != StreamContentType.LIVE) {
            false
        } else {
            val playlists = (plState as? UiState.Success)?.data.orEmpty()
            val owningPlaylist = playlists.firstOrNull { it.id == active.playlistId }
                ?: playlists.firstOrNull { pl ->
                    pl.isXtream && catalogs[pl.id]?.items?.any { it.streamUrl == active.streamUrl } == true
                }
            val catalogItem = owningPlaylist?.let { catalogs[it.id] }
                ?.items?.firstOrNull { it.streamUrl == active.streamUrl }
                ?: catalogs.values.asSequence().flatMap { it.items.asSequence() }
                    .firstOrNull { it.streamUrl == active.streamUrl }
            val streamId = resolveLiveStreamId(active)
            val archiveSupported = if (catalogItem != null) {
                catalogItem.tvArchive && catalogItem.tvArchiveDuration > 0
            } else {
                active.tvArchive && active.tvArchiveDuration > 0
            }
            owningPlaylist?.isXtream == true && streamId.isNotBlank() && archiveSupported
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false,
    )

    val activeLiveArchiveWindowMs: StateFlow<Long> = combine(
        _activePlayerChannel,
        _xtreamCatalogs,
        activeChannelSupportsTimeshift,
    ) { active, catalogs, supportsArchive ->
        if (active == null || active.parsedType != StreamContentType.LIVE) {
            LIVE_TIMESHIFT_WINDOW_MS
        } else {
            val catalogItem = catalogs[active.playlistId]?.items?.firstOrNull { it.streamUrl == active.streamUrl }
                ?: catalogs.values.asSequence().flatMap { it.items.asSequence() }
                    .firstOrNull { it.streamUrl == active.streamUrl }
            val days = maxOf(active.tvArchiveDuration, catalogItem?.tvArchiveDuration ?: 0).coerceIn(0, 7)
            when {
                days > 0 -> days.toLong() * 24L * 60L * 60L * 1000L
                supportsArchive -> 24L * 60L * 60L * 1000L
                else -> LIVE_TIMESHIFT_WINDOW_MS
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LIVE_TIMESHIFT_WINDOW_MS,
    )

    private val epgCache = mutableMapOf<String, Pair<Long, List<EpgProgram>>>()
    private var epgFetchJob: Job? = null

    private val _episodeQueue = MutableStateFlow<List<ChannelItem>>(emptyList())
    private val episodeTitleRegex = Regex("""^(.*?)\s*•\s*S(\d+)B(\d+)$""", RegexOption.IGNORE_CASE)

    private val _switchingEpisodeTitle = MutableStateFlow<String?>(null)
    val switchingEpisodeTitle: StateFlow<String?> = _switchingEpisodeTitle.asStateFlow()
    private var episodeSwitchJob: Job? = null

    val activeCategoryChannels: StateFlow<List<ChannelItem>> = combine(
        _activePlayerChannel,
        _episodeQueue,
        _xtreamCatalogs,
        channelsState,
    ) { active, queue, catalogs, chState ->
        if (active == null) return@combine emptyList()
        if (queue.isNotEmpty()) return@combine queue

        val cloudList = (chState as? UiState.Success)?.data.orEmpty()
        val favMap = cloudList.associateBy { it.streamUrl }

        val catalog = catalogs[active.playlistId]
            ?: catalogs.values.firstOrNull { cat -> cat.items.any { it.streamUrl == active.streamUrl } }

        if (catalog != null && (active.parsedType == StreamContentType.LIVE || active.parsedType == StreamContentType.VOD)) {
            val targetType = active.parsedType
            val matchedCatalogItems = catalog.items.filter { item ->
                item.contentType == targetType && when {
                    active.categoryId.isNotBlank() -> item.categoryId == active.categoryId
                    active.groupName.isNotBlank() -> item.groupName.equals(active.groupName, ignoreCase = true)
                    else -> true
                }
            }.ifEmpty {
                catalog.items.filter { it.contentType == targetType }
            }

            matchedCatalogItems.map { p ->
                val cloud = favMap[p.streamUrl]
                ChannelItem(
                    id = cloud?.id ?: M3uParser.channelDocId(p.streamUrl),
                    userId = currentUserId,
                    playlistId = catalog.playlistId,
                    title = p.title,
                    groupName = p.groupName,
                    streamUrl = p.streamUrl,
                    logoUrl = p.logoUrl,
                    contentType = p.contentType.raw,
                    rating = p.rating,
                    releaseYear = p.releaseYear,
                    plot = p.plot,
                    externalId = p.externalId,
                    categoryId = p.categoryId,
                    favorite = cloud?.favorite ?: false,
                    positionMs = if (p.contentType == StreamContentType.LIVE) 0L else (cloud?.positionMs ?: 0L),
                    durationMs = if (p.contentType == StreamContentType.LIVE) 0L else (cloud?.durationMs ?: 0L),
                    tvArchive = p.tvArchive,
                    tvArchiveDuration = p.tvArchiveDuration,
                    epgChannelId = p.epgChannelId,
                )
            }
        } else {
            val sameType = cloudList.filter { it.parsedType == active.parsedType }
            val sameGroup = if (active.groupName.isNotBlank()) {
                sameType.filter { it.groupName.equals(active.groupName, ignoreCase = true) }
            } else {
                sameType
            }
            sameGroup.ifEmpty { sameType }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val activeLiveCategories: StateFlow<List<PlayerLiveCategory>> = combine(
        _activePlayerChannel,
        _xtreamCatalogs,
        channelsState,
    ) { active, catalogs, chState ->
        if (active == null || active.parsedType != StreamContentType.LIVE) return@combine emptyList()
        val catalog = catalogs[active.playlistId]
            ?: catalogs.values.firstOrNull { cat -> cat.items.any { it.streamUrl == active.streamUrl } }
        if (catalog != null) {
            val cats = catalog.categoriesFor(StreamContentType.LIVE)
            if (cats.isNotEmpty()) {
                return@combine cats.map { c ->
                    PlayerLiveCategory(id = c.id, name = c.name, count = c.count)
                }
            }
            val liveItems = catalog.itemsFor(StreamContentType.LIVE)
            return@combine liveItems.groupBy { it.groupName.ifBlank { "Genel" } }.map { (grp, list) ->
                PlayerLiveCategory(id = grp, name = grp, count = list.size)
            }
        }
        val cloudLive = (chState as? UiState.Success)?.data.orEmpty()
            .filter { it.parsedType == StreamContentType.LIVE }
        cloudLive.groupBy { it.groupName.ifBlank { "Genel" } }.map { (grp, list) ->
            PlayerLiveCategory(id = grp, name = grp, count = list.size)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    fun getLiveChannelsForCategory(categoryId: String): List<ChannelItem> {
        val active = _activePlayerChannel.value ?: return emptyList()
        val cloudList = (channelsState.value as? UiState.Success)?.data.orEmpty()
        val favMap = cloudList.associateBy { it.streamUrl }
        val catalogs = _xtreamCatalogs.value
        val catalog = catalogs[active.playlistId]
            ?: catalogs.values.firstOrNull { cat -> cat.items.any { it.streamUrl == active.streamUrl } }

        if (catalog != null) {
            val byId = catalog.itemsForCategory(StreamContentType.LIVE, categoryId)
            val matched = byId.ifEmpty {
                catalog.itemsFor(StreamContentType.LIVE).filter {
                    it.groupName.ifBlank { "Genel" }.equals(categoryId, ignoreCase = true)
                }
            }
            return matched.map { p ->
                val cloud = favMap[p.streamUrl]
                ChannelItem(
                    id = cloud?.id ?: M3uParser.channelDocId(p.streamUrl),
                    userId = currentUserId,
                    playlistId = catalog.playlistId,
                    title = p.title,
                    groupName = p.groupName,
                    streamUrl = p.streamUrl,
                    logoUrl = p.logoUrl,
                    contentType = p.contentType.raw,
                    rating = p.rating,
                    releaseYear = p.releaseYear,
                    plot = p.plot,
                    externalId = p.externalId,
                    categoryId = p.categoryId,
                    favorite = cloud?.favorite ?: false,
                    positionMs = 0L,
                    durationMs = 0L,
                    tvArchive = p.tvArchive,
                    tvArchiveDuration = p.tvArchiveDuration,
                    epgChannelId = p.epgChannelId,
                )
            }
        }
        return cloudList.filter {
            it.parsedType == StreamContentType.LIVE &&
                it.groupName.ifBlank { "Genel" }.equals(categoryId, ignoreCase = true)
        }
    }

    private val _selectedDetailItem = MutableStateFlow<ChannelItem?>(null)
    val selectedDetailItem: StateFlow<ChannelItem?> = _selectedDetailItem.asStateFlow()

    private val _seriesDetailState = MutableStateFlow<UiState<SeriesDetailInfo>?>(null)
    val seriesDetailState: StateFlow<UiState<SeriesDetailInfo>?> = _seriesDetailState.asStateFlow()

    private val _vodDetailInfo = MutableStateFlow<VodDetailInfo?>(null)
    val vodDetailInfo: StateFlow<VodDetailInfo?> = _vodDetailInfo.asStateFlow()

    // Cached VOD / Series Hero Preview for TiviMate Movies/Series top backdrop pane
    private val browsePreviewCache = LinkedHashMap<String, BrowseMediaPreview>(96, 0.75f, true)
    private var browsePreviewJob: Job? = null
    private val _browsePreviewDetail = MutableStateFlow<BrowseMediaPreview?>(null)
    val browsePreviewDetail: StateFlow<BrowseMediaPreview?> = _browsePreviewDetail.asStateFlow()

    // Cached Live TV EPG map (channelId -> programs) for TiviMate Live TV EPG Grid
    private val _browseEpgMap = MutableStateFlow<Map<String, List<EpgProgram>>>(emptyMap())
    val browseEpgMap: StateFlow<Map<String, List<EpgProgram>>> = _browseEpgMap.asStateFlow()
    private val inFlightBrowseEpgKeys = mutableSetOf<String>()
    private var browseEpgBatchJob: Job? = null

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    fun requestBrowsePreview(item: ChannelItem?) {
        browsePreviewJob?.cancel()
        if (item == null || item.parsedType == StreamContentType.LIVE) {
            return
        }
        val cached = browsePreviewCache[item.id]
        if (cached != null) {
            _browsePreviewDetail.value = cached
            return
        }
        val basePreview = BrowseMediaPreview(
            itemId = item.id,
            title = item.title,
            plot = item.plot,
            rating = item.rating,
            releaseYear = item.releaseYear,
            genre = item.groupName,
            posterUrl = item.logoUrl,
        )
        _browsePreviewDetail.value = basePreview

        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == item.playlistId }
        if (owningPlaylist == null || !owningPlaylist.isXtream || item.externalId.isBlank()) {
            return
        }

        browsePreviewJob = viewModelScope.launch {
            delay(280L)
            val fetched = if (item.parsedType == StreamContentType.SERIES) {
                repository.fetchSeriesDetail(owningPlaylist, item.externalId).getOrNull()?.let { d ->
                    BrowseMediaPreview(
                        itemId = item.id,
                        title = item.title,
                        plot = d.plot.ifBlank { item.plot },
                        rating = d.rating.ifBlank { item.rating },
                        releaseYear = d.releaseYear.ifBlank { item.releaseYear },
                        genre = d.genre.ifBlank { item.groupName },
                        cast = d.cast,
                        director = d.director,
                        backdropUrl = d.backdropUrl.ifBlank { d.coverUrl.ifBlank { item.logoUrl } },
                        posterUrl = d.coverUrl.ifBlank { item.logoUrl },
                    )
                }
            } else {
                repository.fetchVodDetail(owningPlaylist, item.externalId).getOrNull()?.let { d ->
                    BrowseMediaPreview(
                        itemId = item.id,
                        title = item.title,
                        plot = d.plot.ifBlank { item.plot },
                        rating = d.rating.ifBlank { item.rating },
                        releaseYear = d.releaseYear.ifBlank { item.releaseYear },
                        durationText = d.durationText,
                        genre = d.genre.ifBlank { item.groupName },
                        cast = d.cast,
                        director = d.director,
                        backdropUrl = d.backdropUrl.ifBlank { d.coverUrl.ifBlank { item.logoUrl } },
                        posterUrl = d.coverUrl.ifBlank { item.logoUrl },
                    )
                }
            }
            if (fetched != null) {
                if (browsePreviewCache.size >= 120) {
                    val eldest = browsePreviewCache.entries.firstOrNull()?.key
                    if (eldest != null) browsePreviewCache.remove(eldest)
                }
                browsePreviewCache[item.id] = fetched
                if (_browsePreviewDetail.value?.itemId == item.id) {
                    _browsePreviewDetail.value = fetched
                }
            }
        }
    }

    fun requestBrowseEpgBatch(channels: List<ChannelItem>) {
        if (channels.isEmpty()) return
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        if (playlists.isEmpty()) return
        val playlistById = playlists.associateBy { it.id }
        val now = System.currentTimeMillis()

        val immediateUpdates = mutableMapOf<String, List<EpgProgram>>()
        val toFetch = mutableListOf<Triple<ChannelItem, Playlist, String>>()

        for (ch in channels.take(14)) {
            if (ch.parsedType != StreamContentType.LIVE) continue
            val pl = playlistById[ch.playlistId]?.takeIf { it.isXtream } ?: continue
            val streamId = resolveLiveStreamId(ch)
            if (streamId.isBlank()) continue
            val cacheKey = "${pl.id}_$streamId"
            val cached = epgCache[cacheKey]
            if (cached != null && now - cached.first < EPG_CACHE_TTL_MS) {
                if (_browseEpgMap.value[ch.id] !== cached.second) {
                    immediateUpdates[ch.id] = cached.second
                }
            } else if (cacheKey !in inFlightBrowseEpgKeys) {
                toFetch.add(Triple(ch, pl, streamId))
            }
        }

        if (immediateUpdates.isNotEmpty()) {
            _browseEpgMap.update { it + immediateUpdates }
        }
        if (toFetch.isEmpty()) return

        browseEpgBatchJob?.cancel()
        browseEpgBatchJob = viewModelScope.launch {
            delay(180L)
            toFetch.chunked(4).forEach { chunk ->
                val batchResults = coroutineScope {
                    chunk.map { (ch, pl, streamId) ->
                        val cacheKey = "${pl.id}_$streamId"
                        inFlightBrowseEpgKeys.add(cacheKey)
                        async {
                            try {
                                val res = repository.fetchChannelEpg(pl, streamId)
                                val list = res.getOrNull().orEmpty()
                                epgCache[cacheKey] = System.currentTimeMillis() to list
                                ch.id to list
                            } finally {
                                inFlightBrowseEpgKeys.remove(cacheKey)
                            }
                        }
                    }.awaitAll()
                }
                if (batchResults.isNotEmpty()) {
                    _browseEpgMap.update { current ->
                        val next = current.toMutableMap()
                        batchResults.forEach { (id, programs) -> next[id] = programs }
                        next
                    }
                }
            }
        }
    }

    private fun syncXtreamCatalogsFor(playlists: List<Playlist>) {
        val activeIds = playlists.map { it.id }.toSet()
        // Drop deleted playlists from memory
        val staleKeys = _xtreamCatalogs.value.keys.filter { it !in activeIds }
        if (staleKeys.isNotEmpty()) {
            _xtreamCatalogs.update { current -> current.filterKeys { it in activeIds } }
            autoRequestedIds.removeAll(staleKeys.toSet())
        }

        playlists.filter { it.isXtream }.forEach { pl ->
            if (pl.id !in _xtreamCatalogs.value && pl.id !in autoRequestedIds) {
                autoRequestedIds.add(pl.id)
                loadCatalogCacheFirst(pl)
            }
        }
    }

    private val silentRefreshingIds = mutableSetOf<String>()

    private fun loadCatalogCacheFirst(playlist: Playlist) {
        viewModelScope.launch {
            val cached = repository.loadCachedXtreamCatalog(playlist.id)
            if (cached != null && cached.items.isNotEmpty()) {
                _xtreamCatalogs.update { it + (playlist.id to cached) }
                _catalogErrors.update { it - playlist.id }
                if (cached.schemaVersion < XtreamCatalog.CURRENT_SCHEMA_VERSION) {
                    // Upgrade legacy cache silently in background without showing loading banner
                    fetchFullXtreamCatalog(playlist, showToast = false, silent = true)
                }
            } else {
                // No local cache (first boot on new device OR upgrade from old 400-item version) -> fetch full catalog!
                fetchFullXtreamCatalog(playlist, showToast = false, silent = false)
            }
        }
    }

    fun fetchFullXtreamCatalog(
        playlist: Playlist,
        showToast: Boolean = true,
        silent: Boolean = false,
    ) {
        if (!playlist.isXtream) return
        if (playlist.id in _catalogLoadingIds.value || playlist.id in silentRefreshingIds) return
        viewModelScope.launch {
            if (silent) {
                silentRefreshingIds.add(playlist.id)
            } else {
                _catalogLoadingIds.update { it + playlist.id }
                _catalogErrors.update { it - playlist.id }
            }
            val result = try {
                repository.fetchAndCacheXtreamCatalog(playlist)
            } finally {
                if (silent) {
                    silentRefreshingIds.remove(playlist.id)
                } else {
                    _catalogLoadingIds.update { it - playlist.id }
                }
            }
            result.onSuccess { catalog ->
                _xtreamCatalogs.update { it + (playlist.id to catalog) }
                _catalogErrors.update { it - playlist.id }
                if (showToast) {
                    val warnSuffix = if (catalog.warnings.isNotEmpty()) {
                        " (${catalog.warnings.joinToString(", ")})"
                    } else ""
                    _toastMessage.tryEmit(
                        "${playlist.name}: ${catalog.items.size} içerik, ${catalog.totalCategoryCount} kategori yüklendi.$warnSuffix"
                    )
                }
            }.onFailure { err ->
                if (!silent) {
                    val msg = err.localizedMessage ?: "Xtream kataloğu alınamadı."
                    _catalogErrors.update { it + (playlist.id to msg) }
                    if (showToast) _toastMessage.tryEmit(msg)
                }
            }
        }
    }

    fun requestCategoryJump(playlistId: String, type: StreamContentType, categoryId: String?) {
        _pendingJump.value = PlaylistCategoryJump(playlistId, type, categoryId)
    }

    fun consumePendingJump() {
        _pendingJump.value = null
    }

    private fun isKnownLiveStream(channel: ChannelItem): Boolean {
        if (channel.parsedType == StreamContentType.LIVE) return true
        val url = channel.streamUrl
        if (url.contains("/live/", ignoreCase = true)) return true
        return _xtreamCatalogs.value.values.any { url in it.liveStreamUrlSet }
    }

    fun onItemSelected(channel: ChannelItem) {
        if (isKnownLiveStream(channel)) {
            openPlayer(
                channel.copy(
                    contentType = StreamContentType.LIVE.raw,
                    positionMs = 0L,
                    durationMs = 0L,
                )
            )
            return
        }
        when (channel.parsedType) {
            StreamContentType.LIVE -> openPlayer(channel)
            StreamContentType.VOD -> openMediaDetail(channel)
            StreamContentType.SERIES -> openMediaDetail(channel)
        }
    }

    fun openMediaDetail(channel: ChannelItem) {
        if (isKnownLiveStream(channel)) {
            openPlayer(
                channel.copy(
                    contentType = StreamContentType.LIVE.raw,
                    positionMs = 0L,
                    durationMs = 0L,
                )
            )
            return
        }
        val currentList = (channelsState.value as? UiState.Success)?.data.orEmpty()
        val matched = currentList.firstOrNull { it.id == channel.id || it.streamUrl == channel.streamUrl }
        val resolved = if (matched != null) {
            channel.copy(
                favorite = matched.favorite,
                positionMs = maxOf(channel.positionMs, matched.positionMs),
                durationMs = maxOf(channel.durationMs, matched.durationMs),
                lastDeviceName = matched.lastDeviceName.ifBlank { channel.lastDeviceName },
                lastPlayedAt = matched.lastPlayedAt ?: channel.lastPlayedAt,
            )
        } else {
            channel
        }
        _selectedDetailItem.value = resolved
        _vodDetailInfo.value = null
        _seriesDetailState.value = null

        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == resolved.playlistId }

        if (resolved.parsedType == StreamContentType.SERIES && owningPlaylist?.isXtream == true && resolved.externalId.isNotBlank()) {
            _seriesDetailState.value = UiState.Loading
            viewModelScope.launch {
                val res = repository.fetchSeriesDetail(owningPlaylist, resolved.externalId)
                res.onSuccess { detail ->
                    _seriesDetailState.value = UiState.Success(detail)
                }.onFailure { err ->
                    _seriesDetailState.value = UiState.Error(err.localizedMessage ?: "Bölümler yüklenemedi.")
                }
            }
        } else if (resolved.parsedType == StreamContentType.VOD && owningPlaylist?.isXtream == true && resolved.externalId.isNotBlank()) {
            viewModelScope.launch {
                val res = repository.fetchVodDetail(owningPlaylist, resolved.externalId)
                res.onSuccess { detail ->
                    _vodDetailInfo.value = detail
                }
            }
        }
    }

    fun closeMediaDetail() {
        _selectedDetailItem.value = null
        _seriesDetailState.value = null
        _vodDetailInfo.value = null
    }

    fun playEpisode(series: ChannelItem, episode: SeriesEpisode) {
        val loadedDetail = (_seriesDetailState.value as? UiState.Success)?.data
        val queue = if (loadedDetail != null) {
            buildEpisodeQueue(series, loadedDetail)
        } else {
            emptyList()
        }
        closeMediaDetail()
        _episodeQueue.value = queue
        val queuedMatch = queue.firstOrNull { it.streamUrl == episode.streamUrl }
        val epChannel = queuedMatch ?: ChannelItem(
            id = M3uParser.channelDocId(episode.streamUrl),
            userId = currentUserId,
            playlistId = series.playlistId,
            title = "${series.title} • S${episode.seasonNumber}B${episode.episodeNumber}",
            groupName = series.groupName,
            streamUrl = episode.streamUrl,
            logoUrl = series.logoUrl.ifBlank { episode.coverUrl },
            contentType = StreamContentType.VOD.raw,
            rating = episode.rating.ifBlank { series.rating },
            releaseYear = series.releaseYear,
            plot = episode.plot.ifBlank { series.plot },
            externalId = episode.id,
        )
        openPlayer(epChannel, keepEpisodeQueue = true)
    }

    private fun buildEpisodeQueue(series: ChannelItem, detail: SeriesDetailInfo): List<ChannelItem> {
        return detail.seasons.entries
            .sortedBy { it.key }
            .flatMap { (_, episodes) ->
                episodes.sortedBy { it.episodeNumber }
            }
            .map { ep ->
                ChannelItem(
                    id = M3uParser.channelDocId(ep.streamUrl),
                    userId = currentUserId,
                    playlistId = series.playlistId,
                    title = "${series.title} • S${ep.seasonNumber}B${ep.episodeNumber}",
                    groupName = series.groupName,
                    streamUrl = ep.streamUrl,
                    logoUrl = series.logoUrl.ifBlank { ep.coverUrl },
                    contentType = StreamContentType.VOD.raw,
                    rating = ep.rating.ifBlank { series.rating },
                    releaseYear = series.releaseYear,
                    plot = ep.plot.ifBlank { series.plot },
                    externalId = ep.id,
                )
            }
    }

    private fun tryResolveEpisodeQueueInBackground(episodeChannel: ChannelItem) {
        val match = episodeTitleRegex.matchEntire(episodeChannel.title.trim()) ?: return
        val seriesTitle = match.groupValues[1].trim()
        if (seriesTitle.isBlank()) return

        val catalog = _xtreamCatalogs.value[episodeChannel.playlistId] ?: return
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == episodeChannel.playlistId } ?: return
        if (!owningPlaylist.isXtream) return

        val seriesParsed = catalog.items.firstOrNull {
            it.contentType == StreamContentType.SERIES &&
                it.title.equals(seriesTitle, ignoreCase = true)
        } ?: return
        if (seriesParsed.externalId.isBlank()) return

        val seriesItem = ChannelItem(
            id = M3uParser.channelDocId(seriesParsed.streamUrl),
            userId = currentUserId,
            playlistId = owningPlaylist.id,
            title = seriesParsed.title,
            groupName = seriesParsed.groupName,
            streamUrl = seriesParsed.streamUrl,
            logoUrl = seriesParsed.logoUrl,
            contentType = StreamContentType.SERIES.raw,
            rating = seriesParsed.rating,
            releaseYear = seriesParsed.releaseYear,
            plot = seriesParsed.plot,
            externalId = seriesParsed.externalId,
        )

        viewModelScope.launch {
            val res = repository.fetchSeriesDetail(owningPlaylist, seriesItem.externalId)
            res.onSuccess { detail ->
                val active = _activePlayerChannel.value
                if (active != null && active.streamUrl == episodeChannel.streamUrl) {
                    _episodeQueue.value = buildEpisodeQueue(seriesItem, detail)
                }
            }
        }
    }

    private fun enrichChannelFromCatalog(channel: ChannelItem): ChannelItem {
        val catalog = _xtreamCatalogs.value[channel.playlistId]
            ?: _xtreamCatalogs.value.values.firstOrNull { cat ->
                cat.items.any { it.streamUrl == channel.streamUrl }
            }
            ?: return channel
        val parsed = catalog.items.firstOrNull {
            it.streamUrl == channel.streamUrl ||
                (channel.externalId.isNotBlank() && it.externalId == channel.externalId && it.contentType == channel.parsedType)
        } ?: return channel
        val hasRealArchive = parsed.tvArchive && parsed.tvArchiveDuration > 0
        return channel.copy(
            playlistId = channel.playlistId.ifBlank { catalog.playlistId },
            externalId = channel.externalId.ifBlank { parsed.externalId },
            categoryId = channel.categoryId.ifBlank { parsed.categoryId },
            tvArchive = hasRealArchive,
            tvArchiveDuration = if (hasRealArchive) parsed.tvArchiveDuration else 0,
            epgChannelId = channel.epgChannelId.ifBlank { parsed.epgChannelId },
        )
    }

    private fun resolveLiveStreamId(channel: ChannelItem): String {
        if (channel.externalId.isNotBlank()) return channel.externalId
        val match = Regex("""/live/[^/]+/[^/]+/(\d+)(?:\.[a-zA-Z0-9]+)?$""").find(channel.streamUrl)
        return match?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun loadEpgForChannel(channel: ChannelItem, forceRefresh: Boolean = false) {
        epgFetchJob?.cancel()
        if (channel.parsedType != StreamContentType.LIVE) {
            _activeChannelEpgState.value = null
            return
        }
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == channel.playlistId }
            ?: playlists.firstOrNull { pl ->
                pl.isXtream && _xtreamCatalogs.value[pl.id]?.items?.any { it.streamUrl == channel.streamUrl } == true
            }
        val streamId = resolveLiveStreamId(channel)
        if (owningPlaylist == null || !owningPlaylist.isXtream || streamId.isBlank()) {
            _activeChannelEpgState.value = UiState.Success(emptyList())
            return
        }

        val cacheKey = "${owningPlaylist.id}_$streamId"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = epgCache[cacheKey]
            if (cached != null && now - cached.first < EPG_CACHE_TTL_MS) {
                _activeChannelEpgState.value = UiState.Success(cached.second)
                return
            }
        }

        _activeChannelEpgState.value = UiState.Loading
        epgFetchJob = viewModelScope.launch {
            val res = repository.fetchChannelEpg(owningPlaylist, streamId)
            val active = _activePlayerChannel.value
            if (active == null || active.streamUrl != channel.streamUrl) return@launch
            res.onSuccess { programs ->
                epgCache[cacheKey] = System.currentTimeMillis() to programs
                _activeChannelEpgState.value = UiState.Success(programs)
            }.onFailure { err ->
                _activeChannelEpgState.value = UiState.Error(
                    err.localizedMessage ?: "Yayın akışı alınamadı."
                )
            }
        }
    }

    fun refreshActiveChannelEpg() {
        val active = _activePlayerChannel.value ?: return
        loadEpgForChannel(active, forceRefresh = true)
    }

    fun playCatchUpProgram(program: EpgProgram) {
        val active = _activePlayerChannel.value ?: return
        if (active.parsedType != StreamContentType.LIVE) return
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == active.playlistId }
            ?: playlists.firstOrNull { pl ->
                pl.isXtream && _xtreamCatalogs.value[pl.id]?.items?.any { it.streamUrl == active.streamUrl } == true
            }
        val streamId = resolveLiveStreamId(active)
        if (owningPlaylist == null || !owningPlaylist.isXtream || streamId.isBlank()) {
            _toastMessage.tryEmit("Bu kanalda geriye dönük oynatma bilgisi bulunamadı.")
            return
        }
        val catchUp = repository.buildCatchUpPlayback(owningPlaylist, streamId, program)
        if (catchUp == null) {
            _toastMessage.tryEmit("Program için geriye dönük akış oluşturulamadı.")
            return
        }
        _activeCatchUp.value = catchUp
    }

    fun seekLiveTimeshift(targetEpochMs: Long) {
        val active = _activePlayerChannel.value ?: return
        if (active.parsedType != StreamContentType.LIVE) return
        val nowMs = System.currentTimeMillis()
        if (targetEpochMs >= nowMs - 30_000L) {
            _activeCatchUp.value = null
            return
        }
        val maxWindowMs = activeLiveArchiveWindowMs.value.coerceAtLeast(LIVE_TIMESHIFT_WINDOW_MS)
        val clampedTarget = targetEpochMs.coerceIn(nowMs - maxWindowMs, nowMs - 60_000L)
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val owningPlaylist = playlists.firstOrNull { it.id == active.playlistId }
            ?: playlists.firstOrNull { pl ->
                pl.isXtream && _xtreamCatalogs.value[pl.id]?.items?.any { it.streamUrl == active.streamUrl } == true
            }
        val streamId = resolveLiveStreamId(active)
        if (owningPlaylist == null || !owningPlaylist.isXtream || streamId.isBlank()) {
            _toastMessage.tryEmit("Bu kanal zaman kaydırmayı desteklemiyor.")
            return
        }
        val epgPrograms = (_activeChannelEpgState.value as? UiState.Success)?.data.orEmpty()
        val timeshift = repository.buildLiveTimeshiftPlayback(
            playlist = owningPlaylist,
            streamId = streamId,
            channelTitle = active.title,
            targetEpochMs = clampedTarget,
            epgPrograms = epgPrograms,
        )
        if (timeshift == null) {
            _toastMessage.tryEmit("Zaman kaydırma akışı oluşturulamadı.")
            return
        }
        _activeCatchUp.value = timeshift
    }

    fun returnToLiveStream() {
        _activeCatchUp.value = null
    }

    fun minimizePlayer() {
        val active = _activePlayerChannel.value ?: return
        if (active.parsedType == StreamContentType.LIVE) {
            _isPlayerMinimized.value = true
        } else {
            closePlayer()
        }
    }

    fun expandPlayer() {
        if (_activePlayerChannel.value != null) {
            _isPlayerMinimized.value = false
        }
    }

    fun openPlayer(
        channel: ChannelItem,
        forceFromStart: Boolean = false,
        keepEpisodeQueue: Boolean = false,
    ) {
        closeMediaDetail()
        episodeSwitchJob?.cancel()
        episodeSwitchJob = null
        _switchingEpisodeTitle.value = null
        val currentlyActive = _activePlayerChannel.value
        if (!forceFromStart &&
            currentlyActive != null &&
            currentlyActive.streamUrl == channel.streamUrl &&
            _isPlayerMinimized.value
        ) {
            _isPlayerMinimized.value = false
            return
        }
        _isPlayerMinimized.value = false
        _activeCatchUp.value = null
        if (!keepEpisodeQueue) {
            _episodeQueue.value = emptyList()
            if (episodeTitleRegex.matches(channel.title.trim())) {
                tryResolveEpisodeQueueInBackground(channel)
            }
        }
        val currentList = (channelsState.value as? UiState.Success)?.data.orEmpty()
        val matched = currentList.firstOrNull { it.id == channel.id || it.streamUrl == channel.streamUrl }
        val candidate = matched ?: channel
        val isLiveTarget = isKnownLiveStream(channel) || isKnownLiveStream(candidate)
        val (resolvedPosition, resolvedDuration) = if (isLiveTarget) {
            0L to 0L
        } else {
            resolveVodResumeState(
                target = candidate,
                forceFromStart = forceFromStart,
            )
        }
        val enriched = enrichChannelFromCatalog(
            candidate.copy(
                contentType = if (isLiveTarget) StreamContentType.LIVE.raw else candidate.contentType,
                favorite = matched?.favorite ?: channel.favorite,
                positionMs = resolvedPosition,
                durationMs = resolvedDuration,
                externalId = candidate.externalId.ifBlank { channel.externalId },
                categoryId = candidate.categoryId.ifBlank { channel.categoryId },
                tvArchive = channel.tvArchive && channel.tvArchiveDuration > 0,
                tvArchiveDuration = if (channel.tvArchive && channel.tvArchiveDuration > 0) channel.tvArchiveDuration else 0,
                epgChannelId = candidate.epgChannelId.ifBlank { channel.epgChannelId },
            )
        )
        _activePlayerChannel.value = enriched
        loadEpgForChannel(enriched, forceRefresh = false)
    }

    private fun resolveVodResumeState(
        target: ChannelItem,
        forceFromStart: Boolean = false,
    ): Pair<Long, Long> {
        val currentList = (channelsState.value as? UiState.Success)?.data.orEmpty()
        val matched = currentList.firstOrNull { it.id == target.id || it.streamUrl == target.streamUrl }
        val latestSync = syncState.value?.takeIf { it.streamUrl == target.streamUrl }
        val localEntry = localVodProgressCache[target.streamUrl]

        val rawDuration = when {
            localEntry != null && localEntry.second > 0L -> localEntry.second
            matched != null && matched.durationMs > 0L -> matched.durationMs
            latestSync != null && latestSync.durationMs > 0L -> latestSync.durationMs
            target.durationMs > 0L -> target.durationMs
            else -> 0L
        }
        if (forceFromStart) {
            return 0L to rawDuration
        }

        val rawPosition = when {
            localEntry != null && localEntry.first > 0L -> localEntry.first
            matched != null && matched.positionMs > 0L -> matched.positionMs
            latestSync != null && latestSync.positionMs > 0L -> latestSync.positionMs
            target.positionMs > 0L -> target.positionMs
            else -> 0L
        }
        val watched = isVodWatched(StreamContentType.VOD, rawPosition, rawDuration)
        val safePosition = if (!watched && rawPosition > 1_500L) rawPosition else 0L
        return safePosition to rawDuration
    }

    private fun hydrateQueuedEpisode(episode: ChannelItem): ChannelItem {
        val currentList = (channelsState.value as? UiState.Success)?.data.orEmpty()
        val matched = currentList.firstOrNull { it.id == episode.id || it.streamUrl == episode.streamUrl }
        val (resolvedPos, resolvedDur) = resolveVodResumeState(matched ?: episode, forceFromStart = false)
        return episode.copy(
            favorite = matched?.favorite ?: episode.favorite,
            positionMs = resolvedPos,
            durationMs = resolvedDur,
        )
    }

    private fun switchToEpisodeCleanly(targetEpisode: ChannelItem) {
        episodeSwitchJob?.cancel()
        val hydrated = hydrateQueuedEpisode(targetEpisode)
        _switchingEpisodeTitle.value = hydrated.title
        _activeCatchUp.value = null
        // Completely unmount the previous PlayerScreen so its SurfaceView, hardware MediaCodec,
        // AudioSink, and TV buffer finish releasing BEFORE the new episode allocates its own.
        _activePlayerChannel.value = null
        episodeSwitchJob = viewModelScope.launch {
            delay(120L)
            withContext(Dispatchers.IO) {
                IptvStreamHttpClient.cancelAllAndEvictPool()
            }
            delay(240L)
            _activePlayerChannel.value = hydrated
            _switchingEpisodeTitle.value = null
        }
    }

    fun closePlayer() {
        epgFetchJob?.cancel()
        episodeSwitchJob?.cancel()
        episodeSwitchJob = null
        _switchingEpisodeTitle.value = null
        _isPlayerMinimized.value = false
        _activePlayerChannel.value = null
        _activeCatchUp.value = null
        _activeChannelEpgState.value = null
        _episodeQueue.value = emptyList()
    }

    fun onPlaybackEnded() {
        val current = _activePlayerChannel.value ?: return
        val activeArchive = _activeCatchUp.value
        if (activeArchive != null) {
            if (activeArchive.isLiveTimeshift) {
                val segmentMs = (activeArchive.program.stopTimestampMs - activeArchive.program.startTimestampMs)
                    .coerceAtLeast(60_000L)
                val nextStartMs = activeArchive.timeshiftStartEpochMs + segmentMs
                if (activeArchive.timeshiftStartEpochMs > 0L && nextStartMs < System.currentTimeMillis() - 90_000L) {
                    seekLiveTimeshift(nextStartMs)
                } else {
                    _activeCatchUp.value = null
                }
                return
            }
            val programs = (_activeChannelEpgState.value as? UiState.Success)?.data.orEmpty()
            val idx = programs.indexOfFirst { it.id == activeArchive.program.id && it.startTimestampMs == activeArchive.program.startTimestampMs }
            val nowMs = System.currentTimeMillis()
            if (idx in 0 until programs.lastIndex) {
                val nextProgram = programs[idx + 1]
                if (nextProgram.isCurrentlyAiring(nowMs)) {
                    _activeCatchUp.value = null
                } else if (nextProgram.canPlayCatchUp(nowMs, current.tvArchive, current.tvArchiveDuration)) {
                    playCatchUpProgram(nextProgram)
                }
            }
            return
        }
        val queue = _episodeQueue.value
        if (queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.id == current.id || it.streamUrl == current.streamUrl }
        if (idx in 0 until queue.lastIndex) {
            switchToEpisodeCleanly(queue[idx + 1])
        }
    }

    fun playAdjacentChannel(step: Int) {
        val current = _activePlayerChannel.value ?: return
        val queue = _episodeQueue.value
        if (queue.isNotEmpty()) {
            val epIdx = queue.indexOfFirst { it.id == current.id || it.streamUrl == current.streamUrl }
            if (epIdx != -1) {
                val targetIdx = epIdx + step
                if (targetIdx in queue.indices) {
                    switchToEpisodeCleanly(queue[targetIdx])
                }
                return
            }
        }

        val catalog = _xtreamCatalogs.value[current.playlistId]
        val list: List<ChannelItem> = if (catalog != null && current.parsedType == StreamContentType.LIVE) {
            val sameCat = catalog.items.filter {
                it.contentType == StreamContentType.LIVE &&
                    (current.categoryId.isBlank() || it.categoryId == current.categoryId)
            }
            sameCat.map { p ->
                ChannelItem(
                    id = M3uParser.channelDocId(p.streamUrl),
                    userId = currentUserId,
                    playlistId = catalog.playlistId,
                    title = p.title,
                    groupName = p.groupName,
                    streamUrl = p.streamUrl,
                    logoUrl = p.logoUrl,
                    contentType = p.contentType.raw,
                    externalId = p.externalId,
                    categoryId = p.categoryId,
                    tvArchive = p.tvArchive,
                    tvArchiveDuration = p.tvArchiveDuration,
                    epgChannelId = p.epgChannelId,
                )
            }
        } else {
            (channelsState.value as? UiState.Success)?.data.orEmpty()
                .filter { it.parsedType != StreamContentType.SERIES }
        }
        if (list.size <= 1) return
        val idx = list.indexOfFirst { it.id == current.id || it.streamUrl == current.streamUrl }
        val nextIdx = if (idx == -1) 0 else (idx + step + list.size) % list.size
        val nextChannel = enrichChannelFromCatalog(list[nextIdx])
        if (nextChannel.parsedType == StreamContentType.VOD) {
            switchToEpisodeCleanly(nextChannel)
            return
        }
        _activeCatchUp.value = null
        _activePlayerChannel.value = nextChannel
        loadEpgForChannel(nextChannel, forceRefresh = false)
    }

    fun selectChannelFromPlayer(channel: ChannelItem) {
        val current = _activePlayerChannel.value
        if (current != null && current.streamUrl == channel.streamUrl && _activeCatchUp.value == null) {
            return
        }
        val queue = _episodeQueue.value
        val inQueue = queue.any { it.id == channel.id || it.streamUrl == channel.streamUrl }
        if (inQueue) {
            switchToEpisodeCleanly(channel)
            return
        }
        val enriched = enrichChannelFromCatalog(channel)
        if (enriched.parsedType == StreamContentType.VOD) {
            switchToEpisodeCleanly(enriched)
            return
        }
        _activeCatchUp.value = null
        _activePlayerChannel.value = enriched
        loadEpgForChannel(enriched, forceRefresh = false)
    }

    fun importXtream(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        includeLive: Boolean,
        includeVod: Boolean,
        includeSeries: Boolean,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importXtreamPlaylist(
                name = name,
                serverUrl = serverUrl,
                username = username,
                password = password,
                includeLive = includeLive,
                includeVod = includeVod,
                includeSeries = includeSeries,
            )
            _isBusy.value = false
            result.onSuccess { summary ->
                val cat = summary.catalog
                if (cat != null) {
                    _xtreamCatalogs.update { it + (summary.playlistId to cat) }
                    _catalogErrors.update { it - summary.playlistId }
                    autoRequestedIds.add(summary.playlistId)
                }
                val warn = if (summary.warnings.isNotEmpty()) {
                    " • ${summary.warnings.joinToString(", ")}"
                } else ""
                _toastMessage.tryEmit(
                    "${summary.playlistName}: ${summary.importedCount} içerik, ${summary.categoryCount} kategori yüklendi.$warn"
                )
                onDone(true)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Xtream bağlantısı başarısız oldu.")
                onDone(false)
            }
        }
    }

    fun importFromUrl(name: String, url: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importPlaylistFromUrl(name, url)
            _isBusy.value = false
            result.onSuccess { summary ->
                val note = if (summary.capped) {
                    "${summary.importedCount}/${summary.totalParsedCount} kanal eşitlendi (ilk ${summary.importedCount})."
                } else {
                    "${summary.playlistName}: ${summary.importedCount} kanal buluta eşitlendi."
                }
                _toastMessage.tryEmit(note)
                onDone(true)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Liste eklenemedi.")
                onDone(false)
            }
        }
    }

    fun importFromText(name: String, rawText: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importPlaylistFromText(name, rawText)
            _isBusy.value = false
            result.onSuccess { summary ->
                val note = if (summary.capped) {
                    "${summary.importedCount}/${summary.totalParsedCount} kanal eşitlendi."
                } else {
                    "${summary.playlistName}: ${summary.importedCount} kanal eklendi."
                }
                _toastMessage.tryEmit(note)
                onDone(true)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "M3U içeriği okunamadı.")
                onDone(false)
            }
        }
    }

    fun loadDemoStreams() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loadDemoPlaylist()
            _isBusy.value = false
            result.onSuccess { summary ->
                _toastMessage.tryEmit("${summary.importedCount} açık test yayını kapaklarıyla yüklendi.")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Test yayınları yüklenemedi.")
            }
        }
    }

    fun addSingleStream(
        title: String,
        groupName: String,
        streamUrl: String,
        contentType: StreamContentType,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addSingleStream(title, groupName, streamUrl, contentType)
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("Yayın eklendi ve buluta eşitlendi.")
                onDone(true)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Yayın eklenemedi.")
                onDone(false)
            }
        }
    }

    fun refreshPlaylist(playlist: Playlist) {
        if (playlist.isXtream) {
            fetchFullXtreamCatalog(playlist, showToast = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.refreshPlaylist(playlist)
            _isBusy.value = false
            result.onSuccess { summary ->
                _toastMessage.tryEmit("${summary.playlistName} yenilendi (${summary.importedCount} içerik).")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Liste yenilenemedi.")
            }
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deletePlaylist(playlist.id)
            _isBusy.value = false
            result.onSuccess {
                _xtreamCatalogs.update { it - playlist.id }
                _catalogErrors.update { it - playlist.id }
                autoRequestedIds.remove(playlist.id)
                _toastMessage.tryEmit("${playlist.name} silindi.")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Liste silinemedi.")
            }
        }
    }

    fun toggleFavorite(channel: ChannelItem) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(channel)
            result.onSuccess {
                val toggled = !channel.favorite
                val active = _activePlayerChannel.value
                if (active != null && active.id == channel.id) {
                    _activePlayerChannel.value = active.copy(favorite = toggled)
                }
                val detail = _selectedDetailItem.value
                if (detail != null && detail.id == channel.id) {
                    _selectedDetailItem.value = detail.copy(favorite = toggled)
                }
                _toastMessage.tryEmit(
                    if (toggled) "${channel.title} favorilere eklendi."
                    else "${channel.title} favorilerden çıkarıldı."
                )
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Favoriler güncellenemedi.")
            }
        }
    }

    fun savePlaybackProgress(
        channel: ChannelItem,
        positionMs: Long,
        durationMs: Long,
        detectedVod: Boolean,
        onSaved: (Boolean) -> Unit = {},
    ) {
        if (detectedVod && channel.streamUrl.isNotBlank()) {
            val safePos = positionMs.coerceAtLeast(0L)
            val safeDur = durationMs.coerceAtLeast(0L)
            val existing = localVodProgressCache[channel.streamUrl]
            val resolvedDur = if (safeDur > 0L) safeDur else (existing?.second ?: channel.durationMs)
            if (safePos > 0L || existing == null) {
                localVodProgressCache[channel.streamUrl] = safePos to resolvedDur
            }
            if (_episodeQueue.value.isNotEmpty() && safePos > 0L) {
                _episodeQueue.update { queue ->
                    queue.map { ep ->
                        if (ep.id == channel.id || ep.streamUrl == channel.streamUrl) {
                            ep.copy(positionMs = safePos, durationMs = if (resolvedDur > 0L) resolvedDur else ep.durationMs)
                        } else {
                            ep
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            val result = repository.savePlaybackProgress(
                channel = channel,
                positionMs = positionMs,
                durationMs = durationMs,
                detectedVod = detectedVod,
            )
            onSaved(result.isSuccess)
        }
    }

    fun clearChannelProgress(channel: ChannelItem) {
        if (channel.streamUrl.isNotBlank()) {
            localVodProgressCache.remove(channel.streamUrl)
        }
        viewModelScope.launch {
            val result = repository.clearChannelProgress(channel.id)
            result.onSuccess {
                _toastMessage.tryEmit("Kaldığın nokta sıfırlandı.")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "İlerleme sıfırlanamadı.")
            }
        }
    }

    fun removeFromRecentlyWatched(channel: ChannelItem, clearHeroSync: Boolean = false) {
        viewModelScope.launch {
            val allChannels = (channelsState.value as? UiState.Success)?.data.orEmpty()
            val isSeriesItem = channel.parsedType == StreamContentType.SERIES ||
                RECENT_EPISODE_REGEX.containsMatchIn(channel.title)

            val matchingIds = if (isSeriesItem) {
                val targetKey = extractSeriesBaseKey(channel)
                allChannels
                    .filter {
                        it.lastPlayedAt != null &&
                            (it.parsedType == StreamContentType.SERIES || RECENT_EPISODE_REGEX.containsMatchIn(it.title)) &&
                            extractSeriesBaseKey(it) == targetKey
                    }
                    .map { it.id }
                    .ifEmpty {
                        allChannels.filter { it.id == channel.id || it.streamUrl == channel.streamUrl }.map { it.id }
                    }
            } else {
                allChannels
                    .filter { it.id == channel.id || it.streamUrl == channel.streamUrl }
                    .map { it.id }
            }

            val currentSync = syncState.value
            val matchesSync = currentSync != null && (
                clearHeroSync ||
                    currentSync.channelId in matchingIds ||
                    currentSync.streamUrl == channel.streamUrl ||
                    (isSeriesItem && extractSeriesBaseKey(currentSync.toChannelItem()) == extractSeriesBaseKey(channel))
                )

            val result = repository.removeFromRecentlyWatched(
                channelIds = matchingIds,
                clearSyncState = matchesSync,
            )
            result.onSuccess {
                _toastMessage.tryEmit("Son izlenenlerden kaldırıldı.")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Listeden kaldırılamadı.")
            }
        }
    }

    private fun extractSeriesBaseKey(channel: ChannelItem): String {
        val rawTitle = channel.title.trim()
        val extracted = RECENT_SERIES_PREFIX_REGEX.matchEntire(rawTitle)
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

    fun updatePreferences(autoResume: Boolean, seekStepSeconds: Long) {
        viewModelScope.launch {
            val result = repository.updatePreferences(autoResume, seekStepSeconds)
            result.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Ayarlar kaydedilemedi.")
            }
        }
    }

    private companion object {
        const val TAG = "IptvViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val EPG_CACHE_TTL_MS = 5 * 60 * 1000L
        const val LIVE_TIMESHIFT_WINDOW_MS = 2L * 60L * 60L * 1000L
        val RECENT_EPISODE_REGEX = Regex("""\bS\d+\s*[BE]\s*\d+\b""", RegexOption.IGNORE_CASE)
        val RECENT_SERIES_PREFIX_REGEX = Regex(
            """^(.*?)(?:\s*[•\-–—:|]\s*|\s+)(?:S\d+\s*[BE]\s*\d+|\d+\.\s*Sezon\b|Sezon\s*\d+\b).*$""",
            RegexOption.IGNORE_CASE,
        )
    }
}
