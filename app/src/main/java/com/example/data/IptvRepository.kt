package com.example.data

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ImportSummary(
    val playlistId: String,
    val playlistName: String,
    val importedCount: Int,
    val totalParsedCount: Int,
    val capped: Boolean,
    val categoryCount: Int = 0,
    val warnings: List<String> = emptyList(),
    val catalog: XtreamCatalog? = null,
)

class IptvRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val catalogCache: XtreamCatalogCache? = null,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        catalogCache = XtreamCatalogCache(context.applicationContext),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Bulut verilerine erişmek için Google ile giriş yapmalısınız.")

    private fun playlistsCol(uid: String) =
        db.collection("users").document(uid).collection("playlists")

    private fun channelsCol(uid: String) =
        db.collection("users").document(uid).collection("channels")

    private fun syncStateDoc(uid: String) =
        db.collection("users").document(uid).collection("syncState").document("current")

    private fun preferencesDoc(uid: String) =
        db.collection("users").document(uid).collection("preferences").document("settings")

    fun observePlaylists(userId: String): Flow<List<Playlist>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/playlists"
        emitAll(
            playlistsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Playlist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeChannels(userId: String): Flow<List<ChannelItem>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/channels"
        emitAll(
            channelsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChannelItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<ChannelItem> { it.lastPlayedAt?.toDate()?.time ?: 0L }
                            .thenBy { it.title.lowercase() }
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSyncState(userId: String): Flow<PlaybackSyncState?> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/syncState/current"
        emitAll(
            syncStateDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlaybackSyncState::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/preferences/settings"
        emitAll(
            preferencesDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = uid)
                    } else {
                        UserPreferences(userId = uid, autoResume = true, seekStepSeconds = 10L)
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun loadCachedXtreamCatalog(playlistId: String): XtreamCatalog? {
        return catalogCache?.load(playlistId)
    }

    suspend fun fetchAndCacheXtreamCatalog(
        playlist: Playlist,
        includeLive: Boolean = true,
        includeVod: Boolean = true,
        includeSeries: Boolean = true,
    ): Result<XtreamCatalog> {
        if (!playlist.isXtream) {
            return Result.failure(IllegalArgumentException("Geçersiz Xtream listesi."))
        }
        val result = XtreamClient.fetchFullCatalog(
            playlistId = playlist.id,
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            includeLive = includeLive,
            includeVod = includeVod,
            includeSeries = includeSeries,
        )
        val catalog = result.getOrElse { return Result.failure(it) }
        catalogCache?.save(catalog)

        // Update total count in Firestore when changed so every device shows the real count
        val realCount = catalog.items.size.toLong().coerceAtMost(50_000L)
        if (playlist.id.matches(VALID_ID_REGEX) && playlist.channelCount != realCount) {
            val uid = auth.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                try {
                    playlistsCol(uid).document(playlist.id).update(
                        mapOf(
                            "channelCount" to realCount,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } catch (_: Exception) {
                    // Non-fatal metadata update
                }
            }
        }
        return Result.success(catalog)
    }

    suspend fun importXtreamPlaylist(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        includeLive: Boolean,
        includeVod: Boolean,
        includeSeries: Boolean,
        existingPlaylistId: String? = null,
    ): Result<ImportSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val normalizedServer = XtreamClient.normalizeServerUrl(serverUrl)
        val cleanUser = username.trim().take(120)
        val cleanPass = password.trim().take(120)
        if (!M3uParser.isValidHttpUrl(normalizedServer)) {
            return Result.failure(IllegalArgumentException("Geçerli bir Xtream sunucu adresi girin (ör. http://sunucu:8080)."))
        }
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı ve şifre boş olamaz."))
        }
        if (!includeLive && !includeVod && !includeSeries) {
            return Result.failure(IllegalArgumentException("En az bir içerik türü seçin (Canlı TV, Film veya Dizi)."))
        }

        val plId = existingPlaylistId?.takeIf { it.matches(VALID_ID_REGEX) }
            ?: "pl_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val creds = XtreamCredentials(
            serverUrl = normalizedServer,
            username = cleanUser,
            password = cleanPass,
        )

        // Fetch FULL uncapped catalog & all exact provider categories via streaming JSON parser
        val catalog = XtreamClient.fetchFullCatalog(
            playlistId = plId,
            creds = creds,
            includeLive = includeLive,
            includeVod = includeVod,
            includeSeries = includeSeries,
        ).getOrElse { return Result.failure(it) }

        val cleanName = name.trim().ifBlank { "Xtream Listem" }.take(80)
        val targetCount = catalog.items.size.toLong().coerceAtMost(50_000L)
        val plPath = "users/$uid/playlists/$plId"

        return try {
            val existingPlaylistSnap = playlistsCol(uid).document(plId).get().await()
            if (existingPlaylistSnap.exists()) {
                playlistsCol(uid).document(plId).update(
                    mapOf(
                        "name" to cleanName,
                        "sourceUrl" to "",
                        "sourceType" to PlaylistSourceType.XTREAM.raw,
                        "xtreamServer" to normalizedServer.take(500),
                        "xtreamUsername" to cleanUser,
                        "xtreamPassword" to cleanPass,
                        "channelCount" to targetCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                playlistsCol(uid).document(plId).set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "sourceUrl" to "",
                        "sourceType" to PlaylistSourceType.XTREAM.raw,
                        "xtreamServer" to normalizedServer.take(500),
                        "xtreamUsername" to cleanUser,
                        "xtreamPassword" to cleanPass,
                        "channelCount" to targetCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Persist the full catalog locally for instant startup on this device.
            // Credentials live in Firestore so every other device auto-syncs the full catalog too.
            catalogCache?.save(catalog)

            Result.success(
                ImportSummary(
                    playlistId = plId,
                    playlistName = cleanName,
                    importedCount = catalog.items.size,
                    totalParsedCount = catalog.items.size,
                    capped = false,
                    categoryCount = catalog.totalCategoryCount,
                    warnings = catalog.warnings,
                    catalog = catalog,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, plPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSeriesDetail(playlist: Playlist, seriesId: String): Result<SeriesDetailInfo> {
        if (!playlist.isXtream || seriesId.isBlank()) {
            return Result.failure(IllegalArgumentException("Bu dizi için Xtream bağlantı bilgisi bulunamadı."))
        }
        return XtreamClient.fetchSeriesDetail(
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            seriesId = seriesId,
        )
    }

    suspend fun fetchVodDetail(playlist: Playlist, vodId: String): Result<VodDetailInfo> {
        if (!playlist.isXtream || vodId.isBlank()) {
            return Result.failure(IllegalArgumentException("Bu film için Xtream bilgisi yok."))
        }
        return XtreamClient.fetchVodDetail(
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            vodId = vodId,
        )
    }

    suspend fun fetchChannelEpg(playlist: Playlist, streamId: String): Result<List<EpgProgram>> {
        if (!playlist.isXtream || streamId.isBlank()) {
            return Result.success(emptyList())
        }
        return XtreamClient.fetchChannelEpg(
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            streamId = streamId,
        )
    }

    fun buildCatchUpPlayback(
        playlist: Playlist,
        streamId: String,
        program: EpgProgram,
    ): ActiveCatchUpPlayback? {
        if (!playlist.isXtream || streamId.isBlank()) return null
        val urls = XtreamClient.buildTimeshiftUrls(
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            streamId = streamId,
            program = program,
        ) ?: return null
        return ActiveCatchUpPlayback(
            program = program,
            primaryUrl = urls.first,
            fallbackUrl = urls.second,
        )
    }

    fun buildLiveTimeshiftPlayback(
        playlist: Playlist,
        streamId: String,
        channelTitle: String,
        targetEpochMs: Long,
        epgPrograms: List<EpgProgram>,
    ): ActiveCatchUpPlayback? {
        if (!playlist.isXtream || streamId.isBlank() || targetEpochMs <= 0L) return null
        val nowMs = System.currentTimeMillis()
        val maxPastMinuteMs = ((nowMs - 60_000L) / 60_000L) * 60_000L
        val minuteStartMs = ((targetEpochMs / 60_000L) * 60_000L).coerceAtMost(maxPastMinuteMs)
        val initialOffsetMs = (targetEpochMs - minuteStartMs).coerceIn(0L, 59_000L)
        val behindMinutes = ((nowMs - minuteStartMs) / 60_000L).toInt().coerceAtLeast(1)
        // Request only already-recorded archive minutes (never future end-time that Xtream panels reject)
        val durationMin = behindMinutes.coerceIn(1, 180)
        val serverOffsetMs = XtreamClient.estimateServerClockOffsetMs(epgPrograms)
        val urls = XtreamClient.buildLiveTimeshiftUrls(
            creds = XtreamCredentials(
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
            ),
            streamId = streamId,
            startEpochMs = minuteStartMs,
            durationMinutes = durationMin,
            serverOffsetMs = serverOffsetMs,
        ) ?: return null
        val matchingProgram = epgPrograms.firstOrNull {
            it.startTimestampMs > 0L && it.stopTimestampMs > it.startTimestampMs &&
                targetEpochMs in it.startTimestampMs until it.stopTimestampMs
        }
        val syntheticProgram = matchingProgram ?: EpgProgram(
            id = "timeshift_$minuteStartMs",
            title = channelTitle,
            startTimestampMs = minuteStartMs,
            stopTimestampMs = minuteStartMs + durationMin * 60_000L,
            hasArchive = true,
        )
        return ActiveCatchUpPlayback(
            program = syntheticProgram,
            primaryUrl = urls.first,
            fallbackUrl = urls.second,
            isLiveTimeshift = true,
            timeshiftStartEpochMs = minuteStartMs,
            initialSeekOffsetMs = initialOffsetMs,
        )
    }

    suspend fun importPlaylistFromUrl(name: String, url: String): Result<ImportSummary> {
        val cleanUrl = url.trim()
        if (!M3uParser.isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Geçerli bir http:// veya https:// M3U bağlantısı girin."))
        }
        val downloaded = M3uParser.fetchFromUrl(cleanUrl)
        val content = downloaded.getOrElse { return Result.failure(it) }
        val parsed = M3uParser.parse(content)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalStateException("Bu bağlantıda geçerli bir kanal veya yayın adresi bulunamadı."))
        }
        return savePlaylistWithChannels(
            playlistName = name.ifBlank { "M3U Listesi" },
            sourceUrl = cleanUrl,
            sourceType = PlaylistSourceType.M3U,
            parsedChannels = parsed,
            existingPlaylistId = null,
        )
    }

    suspend fun importPlaylistFromText(name: String, rawText: String): Result<ImportSummary> {
        val parsed = M3uParser.parse(rawText)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalStateException("Yapıştırılan içerikte geçerli bir HTTP/HTTPS yayın adresi bulunamadı."))
        }
        return savePlaylistWithChannels(
            playlistName = name.ifBlank { "Özel Liste" },
            sourceUrl = "",
            sourceType = PlaylistSourceType.M3U,
            parsedChannels = parsed,
            existingPlaylistId = null,
        )
    }

    suspend fun loadDemoPlaylist(): Result<ImportSummary> {
        return savePlaylistWithChannels(
            playlistName = "Açık Test Yayınları",
            sourceUrl = "",
            sourceType = PlaylistSourceType.MANUAL,
            parsedChannels = M3uParser.demoChannels(),
            existingPlaylistId = "pl_demo_streams",
        )
    }

    suspend fun refreshPlaylist(playlist: Playlist): Result<ImportSummary> {
        if (playlist.isXtream) {
            return importXtreamPlaylist(
                name = playlist.name,
                serverUrl = playlist.xtreamServer,
                username = playlist.xtreamUsername,
                password = playlist.xtreamPassword,
                includeLive = true,
                includeVod = true,
                includeSeries = true,
                existingPlaylistId = playlist.id.takeIf { it.isNotBlank() },
            )
        }
        if (playlist.sourceUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Bu liste URL veya Xtream tabanlı olmadığı için yenilenemez."))
        }
        val downloaded = M3uParser.fetchFromUrl(playlist.sourceUrl)
        val content = downloaded.getOrElse { return Result.failure(it) }
        val parsed = M3uParser.parse(content)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalStateException("Yenilenen listede geçerli kanal bulunamadı."))
        }
        return savePlaylistWithChannels(
            playlistName = playlist.name,
            sourceUrl = playlist.sourceUrl,
            sourceType = PlaylistSourceType.M3U,
            parsedChannels = parsed,
            existingPlaylistId = playlist.id.takeIf { it.isNotBlank() },
        )
    }

    suspend fun addSingleStream(
        title: String,
        groupName: String,
        streamUrl: String,
        contentType: StreamContentType,
    ): Result<ImportSummary> {
        val cleanTitle = title.trim().take(160)
        val cleanGroup = groupName.trim().ifBlank { "Genel" }.take(80)
        val cleanUrl = streamUrl.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Yayın adı boş olamaz."))
        }
        if (!M3uParser.isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Geçerli bir http:// veya https:// yayın adresi girin."))
        }
        return savePlaylistWithChannels(
            playlistName = "Tekil Yayınlar",
            sourceUrl = "",
            sourceType = PlaylistSourceType.MANUAL,
            parsedChannels = listOf(
                ParsedChannel(
                    title = cleanTitle,
                    groupName = cleanGroup,
                    streamUrl = cleanUrl,
                    logoUrl = "",
                    contentType = contentType,
                )
            ),
            existingPlaylistId = "pl_single_streams",
            appendCount = true,
        )
    }

    private suspend fun savePlaylistWithChannels(
        playlistName: String,
        sourceUrl: String,
        sourceType: PlaylistSourceType,
        parsedChannels: List<ParsedChannel>,
        existingPlaylistId: String?,
        appendCount: Boolean = false,
        maxItems: Int = M3uParser.MAX_CHANNELS_PER_IMPORT,
    ): Result<ImportSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = playlistName.trim().ifBlank { "Yayın Listesi" }.take(80)
        val cleanSourceUrl = M3uParser.sanitizeOptionalUrl(sourceUrl)
        val capped = parsedChannels.size > maxItems
        val toSave = parsedChannels.take(maxItems)
        val plId = existingPlaylistId?.takeIf { it.matches(VALID_ID_REGEX) }
            ?: "pl_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val plPath = "users/$uid/playlists/$plId"

        return try {
            val existingChannelsSnap = channelsCol(uid).get().await()
            val existingChannelIds = existingChannelsSnap.documents.map { it.id }.toHashSet()
            val existingPlaylistSnap = playlistsCol(uid).document(plId).get().await()

            val targetCount = if (appendCount && existingPlaylistSnap.exists()) {
                val existingInPl = existingChannelsSnap.documents.count {
                    it.getString("playlistId") == plId
                }
                val newUnique = toSave.count { M3uParser.channelDocId(it.streamUrl) !in existingChannelIds }
                (existingInPl + newUnique).toLong().coerceAtMost(50_000L)
            } else {
                toSave.size.toLong().coerceAtMost(50_000L)
            }

            if (existingPlaylistSnap.exists()) {
                playlistsCol(uid).document(plId).update(
                    mapOf(
                        "name" to cleanName,
                        "sourceUrl" to cleanSourceUrl,
                        "sourceType" to sourceType.raw,
                        "xtreamServer" to "",
                        "xtreamUsername" to "",
                        "xtreamPassword" to "",
                        "channelCount" to targetCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                playlistsCol(uid).document(plId).set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "sourceUrl" to cleanSourceUrl,
                        "sourceType" to sourceType.raw,
                        "xtreamServer" to "",
                        "xtreamUsername" to "",
                        "xtreamPassword" to "",
                        "channelCount" to targetCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            toSave.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ch ->
                    val chId = M3uParser.channelDocId(ch.streamUrl)
                    val docRef = channelsCol(uid).document(chId)
                    val safeTitle = ch.title.trim().ifBlank { "Kanal" }.take(160)
                    val safeGroup = ch.groupName.trim().ifBlank { "Genel" }.take(80)
                    val safeLogo = M3uParser.sanitizeOptionalUrl(ch.logoUrl)
                    val safeUrl = ch.streamUrl.trim().take(2000)
                    val safeRating = ch.rating.trim().take(16)
                    val safeYear = ch.releaseYear.trim().take(12)
                    val safePlot = ch.plot.trim().take(600)
                    val safeExtId = ch.externalId.trim().take(40)
                    if (!M3uParser.isValidHttpUrl(safeUrl)) return@forEach

                    if (chId in existingChannelIds) {
                        batch.update(
                            docRef,
                            mapOf(
                                "title" to safeTitle,
                                "groupName" to safeGroup,
                                "logoUrl" to safeLogo,
                                "contentType" to ch.contentType.raw,
                                "playlistId" to plId,
                                "rating" to safeRating,
                                "releaseYear" to safeYear,
                                "plot" to safePlot,
                                "externalId" to safeExtId,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    } else {
                        batch.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "playlistId" to plId,
                                "title" to safeTitle,
                                "groupName" to safeGroup,
                                "streamUrl" to safeUrl,
                                "logoUrl" to safeLogo,
                                "contentType" to ch.contentType.raw,
                                "rating" to safeRating,
                                "releaseYear" to safeYear,
                                "plot" to safePlot,
                                "externalId" to safeExtId,
                                "favorite" to false,
                                "positionMs" to 0L,
                                "durationMs" to 0L,
                                "lastDeviceName" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            Result.success(
                ImportSummary(
                    playlistId = plId,
                    playlistName = cleanName,
                    importedCount = toSave.size,
                    totalParsedCount = parsedChannels.size,
                    capped = capped,
                    categoryCount = toSave.map { it.groupName }.distinct().size,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, plPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            require(playlistId.matches(VALID_ID_REGEX)) { "Geçersiz liste kimliği." }
            path = "users/$uid/playlists/$playlistId"

            val channelsSnap = channelsCol(uid)
                .whereEqualTo("playlistId", playlistId)
                .get()
                .await()

            channelsSnap.documents.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            playlistsCol(uid).document(playlistId).delete().await()
            catalogCache?.delete(playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Upserts favorite state into Firestore so ANY item from an uncapped Xtream catalog
     * can be favorited and synced across devices without storing 25,000+ unused docs.
     */
    suspend fun toggleFavorite(channel: ChannelItem): Result<Unit> {
        val safeChannelId = channel.id.takeIf { it.matches(VALID_ID_REGEX) }
            ?: M3uParser.channelDocId(channel.streamUrl)
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/channels/$safeChannelId"
        return try {
            val uid = requireUserId()
            val ref = channelsCol(uid).document(safeChannelId)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val existingFav = snap.getBoolean("favorite") ?: channel.favorite
                ref.update(
                    mapOf(
                        "favorite" to !existingFav,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val safeUrl = channel.streamUrl.trim().take(2000)
                if (!M3uParser.isValidHttpUrl(safeUrl)) {
                    return Result.failure(IllegalArgumentException("Geçersiz yayın adresi."))
                }
                val safePlaylistId = channel.playlistId.takeIf { it.matches(VALID_ID_REGEX) }
                    ?: "pl_single_streams"
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "playlistId" to safePlaylistId,
                        "title" to channel.title.trim().ifBlank { "Yayın" }.take(160),
                        "groupName" to channel.groupName.trim().ifBlank { "Genel" }.take(80),
                        "streamUrl" to safeUrl,
                        "logoUrl" to M3uParser.sanitizeOptionalUrl(channel.logoUrl),
                        "contentType" to channel.parsedType.raw,
                        "rating" to channel.rating.trim().take(16),
                        "releaseYear" to channel.releaseYear.trim().take(12),
                        "plot" to channel.plot.trim().take(600),
                        "externalId" to channel.externalId.trim().take(40),
                        "favorite" to true,
                        "positionMs" to channel.positionMs.coerceIn(0L, MAX_DURATION_MS),
                        "durationMs" to channel.durationMs.coerceIn(0L, MAX_DURATION_MS),
                        "lastDeviceName" to channel.lastDeviceName.trim().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePlaybackProgress(
        channel: ChannelItem,
        positionMs: Long,
        durationMs: Long,
        detectedVod: Boolean,
        deviceName: String = currentDeviceName(),
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/syncState/current"
        return try {
            val uid = requireUserId()
            val safeChannelId = channel.id.takeIf { it.matches(VALID_ID_REGEX) }
                ?: M3uParser.channelDocId(channel.streamUrl)
            val safePlaylistId = channel.playlistId.takeIf { it.matches(VALID_ID_REGEX) }
                ?: "pl_single_streams"
            val safeUrl = channel.streamUrl.trim().take(2000)
            if (!M3uParser.isValidHttpUrl(safeUrl)) {
                return Result.failure(IllegalArgumentException("Geçersiz yayın adresi."))
            }

            // Never flip a LIVE or SERIES stream into VOD even if the server exposes a DVR buffer duration.
            val resolvedType = if (safeUrl.contains("/live/", ignoreCase = true)) {
                StreamContentType.LIVE
            } else {
                channel.parsedType
            }
            val safeDuration = if (resolvedType == StreamContentType.VOD) {
                durationMs.coerceIn(0L, MAX_DURATION_MS)
            } else {
                0L
            }
            val rawPosition = if (resolvedType == StreamContentType.VOD) {
                positionMs.coerceIn(0L, MAX_DURATION_MS)
            } else {
                0L
            }
            val safePosition = if (isVodWatched(resolvedType, rawPosition, safeDuration)) {
                safeDuration
            } else {
                rawPosition
            }
            val safeDevice = deviceName.trim().ifBlank { "Android Cihaz" }.take(100)
            val safeTitle = channel.title.trim().ifBlank { "Yayın" }.take(160)
            val safeGroup = channel.groupName.trim().ifBlank { "Genel" }.take(80)
            val safeLogo = M3uParser.sanitizeOptionalUrl(channel.logoUrl)
            val safeRating = channel.rating.trim().take(16)
            val safeYear = channel.releaseYear.trim().take(12)
            val safePlot = channel.plot.trim().take(600)
            val safeExtId = channel.externalId.trim().take(40)

            // Upsert channel document so ANY Xtream live/movie/episode appears in cloud history
            val chRef = channelsCol(uid).document(safeChannelId)
            path = chRef.path
            val chSnap = chRef.get().await()
            if (chSnap.exists()) {
                chRef.update(
                    mapOf(
                        "positionMs" to safePosition,
                        "durationMs" to safeDuration,
                        "lastDeviceName" to safeDevice,
                        "lastPlayedAt" to FieldValue.serverTimestamp(),
                        "contentType" to resolvedType.raw,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "playlistId" to safePlaylistId,
                        "title" to safeTitle,
                        "groupName" to safeGroup,
                        "streamUrl" to safeUrl,
                        "logoUrl" to safeLogo,
                        "contentType" to resolvedType.raw,
                        "rating" to safeRating,
                        "releaseYear" to safeYear,
                        "plot" to safePlot,
                        "externalId" to safeExtId,
                        "favorite" to false,
                        "positionMs" to safePosition,
                        "durationMs" to safeDuration,
                        "lastDeviceName" to safeDevice,
                        "lastPlayedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (resolvedType != StreamContentType.LIVE) {
                val syncRef = syncStateDoc(uid)
                path = syncRef.path
                val syncSnap = syncRef.get().await()
                if (syncSnap.exists()) {
                    syncRef.update(
                        mapOf(
                            "channelId" to safeChannelId,
                            "playlistId" to safePlaylistId,
                            "channelTitle" to safeTitle,
                            "groupName" to safeGroup,
                            "streamUrl" to safeUrl,
                            "logoUrl" to safeLogo,
                            "contentType" to resolvedType.raw,
                            "rating" to safeRating,
                            "releaseYear" to safeYear,
                            "positionMs" to safePosition,
                            "durationMs" to safeDuration,
                            "deviceName" to safeDevice,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    syncRef.set(
                        mapOf(
                            "userId" to uid,
                            "channelId" to safeChannelId,
                            "playlistId" to safePlaylistId,
                            "channelTitle" to safeTitle,
                            "groupName" to safeGroup,
                            "streamUrl" to safeUrl,
                            "logoUrl" to safeLogo,
                            "contentType" to resolvedType.raw,
                            "rating" to safeRating,
                            "releaseYear" to safeYear,
                            "positionMs" to safePosition,
                            "durationMs" to safeDuration,
                            "deviceName" to safeDevice,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChannelProgress(channelId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/channels/$channelId"
        return try {
            val uid = requireUserId()
            require(channelId.matches(VALID_ID_REGEX)) { "Geçersiz kanal kimliği." }
            val ref = channelsCol(uid).document(channelId)
            path = ref.path
            ref.update(
                mapOf(
                    "positionMs" to 0L,
                    "durationMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromRecentlyWatched(
        channelIds: List<String>,
        clearSyncState: Boolean,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/channels"
        return try {
            val uid = requireUserId()
            val validIds = channelIds.distinct().filter { it.matches(VALID_ID_REGEX) }
            val batch = db.batch()
            var hasWrites = false
            validIds.forEach { id ->
                val ref = channelsCol(uid).document(id)
                path = ref.path
                batch.update(
                    ref,
                    mapOf(
                        "lastPlayedAt" to FieldValue.delete(),
                        "positionMs" to 0L,
                        "durationMs" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                hasWrites = true
            }
            if (clearSyncState) {
                val syncRef = syncStateDoc(uid)
                path = syncRef.path
                batch.delete(syncRef)
                hasWrites = true
            }
            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(autoResume: Boolean, seekStepSeconds: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/settings"
        return try {
            val uid = requireUserId()
            val validStep = if (seekStepSeconds in ALLOWED_SEEK_STEPS) seekStepSeconds else 10L
            val ref = preferencesDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "autoResume" to autoResume,
                        "seekStepSeconds" to validStep,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "autoResume" to autoResume,
                        "seekStepSeconds" to validStep,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        private const val MAX_DURATION_MS = 864_000_000L
        val ALLOWED_SEEK_STEPS = setOf(5L, 10L, 15L, 30L)

        fun currentDeviceName(): String {
            val manufacturer = Build.MANUFACTURER.orEmpty()
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            val model = Build.MODEL.orEmpty().trim()
            val combined = when {
                model.isBlank() -> manufacturer.ifBlank { "Android Cihaz" }
                model.startsWith(manufacturer, ignoreCase = true) -> model
                else -> "$manufacturer $model".trim()
            }
            return combined.take(100)
        }
    }
}
