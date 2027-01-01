package com.example.data

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class XtreamCredentials(
    val serverUrl: String,
    val username: String,
    val password: String,
)

object XtreamClient {
    private const val MAX_TITLE_LEN = 160
    private const val MAX_GROUP_LEN = 80
    private const val MAX_PLOT_LEN = 600
    private const val MAX_RATING_LEN = 16
    private const val MAX_YEAR_LEN = 12
    private const val MAX_EXT_ID_LEN = 40
    private const val MAX_CAT_ID_LEN = 40
    private const val USER_AGENT = "IPTVSmartersPlayer"

    private val yearRegex = Regex("""(19\d{2}|20\d{2})""")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun normalizeServerUrl(raw: String): String {
        var cleaned = raw.trim().trimEnd('/')
        if (cleaned.isNotEmpty() &&
            !cleaned.startsWith("http://", ignoreCase = true) &&
            !cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned = "http://$cleaned"
        }
        return cleaned.removeSuffix("/player_api.php").trimEnd('/')
    }

    private fun buildApiUrl(
        creds: XtreamCredentials,
        action: String? = null,
        extra: Map<String, String> = emptyMap(),
    ): String {
        val base = normalizeServerUrl(creds.serverUrl)
        val u = URLEncoder.encode(creds.username.trim(), "UTF-8")
        val p = URLEncoder.encode(creds.password.trim(), "UTF-8")
        val sb = StringBuilder("$base/player_api.php?username=$u&password=$p")
        if (!action.isNullOrBlank()) {
            sb.append("&action=").append(action)
        }
        extra.forEach { (k, v) ->
            sb.append("&").append(k).append("=").append(URLEncoder.encode(v, "UTF-8"))
        }
        return sb.toString()
    }

    private suspend fun getBody(url: String): Result<String> = withContext(Dispatchers.IO) {
        if (!M3uParser.isValidHttpUrl(url)) {
            return@withContext Result.failure(IllegalArgumentException("Geçerli bir Xtream sunucu adresi girin."))
        }
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Sunucu yanıt vermedi (HTTP ${response.code}).")
                    )
                }
                val body = response.body?.string().orEmpty().removePrefix("\uFEFF").trim()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Xtream sunucusu boş yanıt döndürdü.")
                    )
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Sunucuya bağlanılamadı: ${e.localizedMessage ?: "Bağlantı hatası"}")
            )
        }
    }

    private suspend fun <T> streamJson(
        url: String,
        parser: (JsonReader) -> T,
    ): Result<T> = withContext(Dispatchers.IO) {
        if (!M3uParser.isValidHttpUrl(url)) {
            return@withContext Result.failure(IllegalArgumentException("Geçerli bir Xtream sunucu adresi girin."))
        }
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Sunucu yanıt vermedi (HTTP ${response.code}).")
                    )
                }
                val rawStream = response.body?.byteStream()
                    ?: return@withContext Result.failure(IllegalStateException("Xtream sunucusu boş yanıt döndürdü."))
                val bomSkipped = skipUtf8Bom(rawStream)
                JsonReader(InputStreamReader(bomSkipped, Charsets.UTF_8)).use { reader ->
                    reader.isLenient = true
                    Result.success(parser(reader))
                }
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Sunucu verisi okunamadı: ${e.localizedMessage ?: "Bağlantı hatası"}")
            )
        }
    }

    private fun skipUtf8Bom(input: InputStream): BufferedInputStream {
        val bis = BufferedInputStream(input, 16 * 1024)
        bis.mark(4)
        val b0 = bis.read()
        val b1 = bis.read()
        val b2 = bis.read()
        if (!(b0 == 0xEF && b1 == 0xBB && b2 == 0xBF)) {
            bis.reset()
        }
        return bis
    }

    suspend fun authenticate(creds: XtreamCredentials): Result<String> {
        val body = getBody(buildApiUrl(creds)).getOrElse { return Result.failure(it) }
        return try {
            val root = JSONObject(body)
            val userInfo = root.optJSONObject("user_info")
                ?: return Result.failure(IllegalStateException("Xtream API yanıtı geçersiz. Sunucu adresini kontrol edin."))
            val authRaw = userInfo.opt("auth")
            val isAuthed = when (authRaw) {
                is Boolean -> authRaw
                is Number -> authRaw.toInt() == 1
                is String -> authRaw.trim() == "1" || authRaw.equals("true", ignoreCase = true)
                else -> false
            }
            if (!isAuthed) {
                return Result.failure(IllegalStateException("Kullanıcı adı veya şifre hatalı."))
            }
            val status = userInfo.optString("status", "")
            if (status.isNotBlank() && !status.equals("Active", ignoreCase = true)) {
                return Result.failure(IllegalStateException("Hesap durumu aktif değil ($status)."))
            }
            Result.success(userInfo.optString("username", creds.username))
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Xtream bilgileri doğrulanamadı."))
        }
    }

    suspend fun fetchFullCatalog(
        playlistId: String,
        creds: XtreamCredentials,
        includeLive: Boolean = true,
        includeVod: Boolean = true,
        includeSeries: Boolean = true,
    ): Result<XtreamCatalog> {
        val base = normalizeServerUrl(creds.serverUrl)
        val u = creds.username.trim()
        val p = creds.password.trim()
        val warnings = Collections.synchronizedList(mutableListOf<String>())

        val authCheck = authenticate(creds)
        if (authCheck.isFailure) {
            return Result.failure(authCheck.exceptionOrNull()!!)
        }

        val (livePair, vodPair, seriesPair) = coroutineScope {
            val liveDeferred = if (includeLive) {
                async {
                    val rawCats = fetchCategories(
                        creds,
                        "get_live_categories",
                        StreamContentType.LIVE,
                        warnings,
                        "Canlı TV kategorileri",
                    )
                    fetchLiveStreams(base, u, p, creds, rawCats, warnings)
                }
            } else {
                null
            }

            val vodDeferred = if (includeVod) {
                async {
                    val rawCats = fetchCategories(
                        creds,
                        "get_vod_categories",
                        StreamContentType.VOD,
                        warnings,
                        "Film kategorileri",
                    )
                    fetchVodStreams(base, u, p, creds, rawCats, warnings)
                }
            } else {
                null
            }

            val seriesDeferred = if (includeSeries) {
                async {
                    val rawCats = fetchCategories(
                        creds,
                        "get_series_categories",
                        StreamContentType.SERIES,
                        warnings,
                        "Dizi kategorileri",
                    )
                    fetchSeriesList(base, u, p, creds, rawCats, warnings)
                }
            } else {
                null
            }

            Triple(
                liveDeferred?.await() ?: (emptyList<ParsedChannel>() to emptyList<XtreamCategory>()),
                vodDeferred?.await() ?: (emptyList<ParsedChannel>() to emptyList<XtreamCategory>()),
                seriesDeferred?.await() ?: (emptyList<ParsedChannel>() to emptyList<XtreamCategory>()),
            )
        }

        val (liveItems, liveCategories) = livePair
        val (vodItems, vodCategories) = vodPair
        val (seriesItems, seriesCategories) = seriesPair
        val allItems = ArrayList<ParsedChannel>(liveItems.size + vodItems.size + seriesItems.size).apply {
            addAll(liveItems)
            addAll(vodItems)
            addAll(seriesItems)
        }
        val warningsSnapshot = synchronized(warnings) { warnings.toList() }

        if (allItems.isEmpty()) {
            val detail = if (warningsSnapshot.isNotEmpty()) " (${warningsSnapshot.joinToString("; ")})" else ""
            return Result.failure(IllegalStateException("Seçilen bölümlerde içerik bulunamadı$detail."))
        }

        return Result.success(
            XtreamCatalog(
                playlistId = playlistId,
                liveCategories = liveCategories,
                vodCategories = vodCategories,
                seriesCategories = seriesCategories,
                items = allItems,
                fetchedAtMs = System.currentTimeMillis(),
                warnings = warningsSnapshot,
            )
        )
    }

    private suspend fun fetchCategories(
        creds: XtreamCredentials,
        action: String,
        type: StreamContentType,
        warnings: MutableList<String>,
        labelTr: String,
    ): LinkedHashMap<String, XtreamCategory> {
        val result = streamJson(buildApiUrl(creds, action)) { reader ->
            val map = LinkedHashMap<String, XtreamCategory>()
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                reader.skipValue()
                return@streamJson map
            }
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var id = ""
                var name = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "category_id" -> id = readScalarAsString(reader).take(MAX_CAT_ID_LEN)
                        "category_name" -> name = readScalarAsString(reader).trim().take(MAX_GROUP_LEN)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isNotBlank() && name.isNotBlank()) {
                    map[id] = XtreamCategory(id = id, name = name, contentType = type, count = 0)
                }
            }
            reader.endArray()
            map
        }
        return result.getOrElse {
            warnings.add("$labelTr alınamadı")
            LinkedHashMap()
        }
    }

    private suspend fun fetchLiveStreams(
        base: String,
        u: String,
        p: String,
        creds: XtreamCredentials,
        catMap: LinkedHashMap<String, XtreamCategory>,
        warnings: MutableList<String>,
    ): Pair<List<ParsedChannel>, List<XtreamCategory>> {
        val counts = HashMap<String, Int>()
        val itemsResult = streamJson(buildApiUrl(creds, "get_live_streams")) { reader ->
            val list = ArrayList<ParsedChannel>(2048)
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                reader.skipValue()
                return@streamJson list
            }
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var id = ""
                var name = ""
                var catId = ""
                var catNameInline = ""
                var icon = ""
                var directSource = ""
                var tvArchive = false
                var tvArchiveDuration = 0
                var epgChannelId = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "stream_id" -> id = readScalarAsString(reader).take(MAX_EXT_ID_LEN)
                        "name" -> name = readScalarAsString(reader).trim().take(MAX_TITLE_LEN)
                        "category_id" -> {
                            val v = readScalarAsString(reader).take(MAX_CAT_ID_LEN)
                            if (v.isNotBlank()) catId = v
                        }
                        "category_ids" -> {
                            val first = readFirstArrayScalar(reader).take(MAX_CAT_ID_LEN)
                            if (catId.isBlank() && first.isNotBlank()) catId = first
                        }
                        "category_name" -> catNameInline = readScalarAsString(reader).trim().take(MAX_GROUP_LEN)
                        "stream_icon" -> icon = readScalarAsString(reader)
                        "direct_source" -> directSource = readScalarAsString(reader)
                        "tv_archive" -> {
                            val v = readScalarAsString(reader).trim()
                            tvArchive = v == "1" || v.equals("true", ignoreCase = true)
                        }
                        "tv_archive_duration" -> {
                            tvArchiveDuration = readScalarAsString(reader).trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                        }
                        "epg_channel_id" -> epgChannelId = readScalarAsString(reader).trim().take(80)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isBlank() && directSource.isBlank()) continue
                val streamUrl = if (directSource.isNotBlank() && M3uParser.isValidHttpUrl(directSource)) {
                    directSource.trim()
                } else {
                    "$base/live/$u/$p/$id.m3u8"
                }
                if (!M3uParser.isValidHttpUrl(streamUrl)) continue

                val resolvedCatId = catId.ifBlank { "other_live" }
                val group = catMap[resolvedCatId]?.name
                    ?: catNameInline.ifBlank { "Canlı TV" }
                if (resolvedCatId !in catMap) {
                    catMap[resolvedCatId] = XtreamCategory(
                        id = resolvedCatId,
                        name = group,
                        contentType = StreamContentType.LIVE,
                    )
                }
                counts[resolvedCatId] = (counts[resolvedCatId] ?: 0) + 1
                val archiveEnabled = tvArchive && tvArchiveDuration > 0
                list.add(
                    ParsedChannel(
                        title = name.ifBlank { "Kanal $id" },
                        groupName = group,
                        streamUrl = streamUrl,
                        logoUrl = sanitizeCoverUrl(icon),
                        contentType = StreamContentType.LIVE,
                        externalId = id,
                        categoryId = resolvedCatId,
                        tvArchive = archiveEnabled,
                        tvArchiveDuration = if (archiveEnabled) tvArchiveDuration else 0,
                        epgChannelId = epgChannelId,
                    )
                )
            }
            reader.endArray()
            list
        }
        val items = itemsResult.getOrElse {
            warnings.add("Canlı kanallar alınamadı")
            emptyList()
        }
        return items to buildOrderedCategories(catMap, counts)
    }

    private suspend fun fetchVodStreams(
        base: String,
        u: String,
        p: String,
        creds: XtreamCredentials,
        catMap: LinkedHashMap<String, XtreamCategory>,
        warnings: MutableList<String>,
    ): Pair<List<ParsedChannel>, List<XtreamCategory>> {
        val counts = HashMap<String, Int>()
        val itemsResult = streamJson(buildApiUrl(creds, "get_vod_streams")) { reader ->
            val list = ArrayList<ParsedChannel>(2048)
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                reader.skipValue()
                return@streamJson list
            }
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var id = ""
                var name = ""
                var ext = "mp4"
                var catId = ""
                var catNameInline = ""
                var icon = ""
                var rating10 = ""
                var rating5 = ""
                var rawYear = ""
                var added = ""
                var plot = ""
                var directSource = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "stream_id" -> id = readScalarAsString(reader).take(MAX_EXT_ID_LEN)
                        "name" -> name = readScalarAsString(reader).trim().take(MAX_TITLE_LEN)
                        "container_extension" -> {
                            val v = readScalarAsString(reader).trim().trimStart('.')
                            if (v.isNotBlank()) ext = v
                        }
                        "category_id" -> {
                            val v = readScalarAsString(reader).take(MAX_CAT_ID_LEN)
                            if (v.isNotBlank()) catId = v
                        }
                        "category_ids" -> {
                            val first = readFirstArrayScalar(reader).take(MAX_CAT_ID_LEN)
                            if (catId.isBlank() && first.isNotBlank()) catId = first
                        }
                        "category_name" -> catNameInline = readScalarAsString(reader).trim().take(MAX_GROUP_LEN)
                        "stream_icon" -> icon = readScalarAsString(reader)
                        "rating" -> rating10 = readScalarAsString(reader)
                        "rating_5based" -> rating5 = readScalarAsString(reader)
                        "year" -> rawYear = readScalarAsString(reader)
                        "added" -> added = readScalarAsString(reader)
                        "plot" -> plot = readScalarAsString(reader).trim().take(MAX_PLOT_LEN)
                        "direct_source" -> directSource = readScalarAsString(reader)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isBlank() && directSource.isBlank()) continue
                val streamUrl = if (directSource.isNotBlank() && M3uParser.isValidHttpUrl(directSource)) {
                    directSource.trim()
                } else {
                    "$base/movie/$u/$p/$id.$ext"
                }
                if (!M3uParser.isValidHttpUrl(streamUrl)) continue

                val resolvedCatId = catId.ifBlank { "other_vod" }
                val group = catMap[resolvedCatId]?.name
                    ?: catNameInline.ifBlank { "Filmler" }
                if (resolvedCatId !in catMap) {
                    catMap[resolvedCatId] = XtreamCategory(
                        id = resolvedCatId,
                        name = group,
                        contentType = StreamContentType.VOD,
                    )
                }
                val title = name.ifBlank { "Film $id" }
                counts[resolvedCatId] = (counts[resolvedCatId] ?: 0) + 1
                list.add(
                    ParsedChannel(
                        title = title,
                        groupName = group,
                        streamUrl = streamUrl,
                        logoUrl = sanitizeCoverUrl(icon),
                        contentType = StreamContentType.VOD,
                        rating = normalizeRating(rating10, rating5),
                        releaseYear = extractYear(rawYear, added, title),
                        plot = plot,
                        externalId = id,
                        categoryId = resolvedCatId,
                        addedAtEpochSec = parseAddedEpochSec(added),
                    )
                )
            }
            reader.endArray()
            list
        }
        val items = itemsResult.getOrElse {
            warnings.add("Filmler alınamadı")
            emptyList()
        }
        return items to buildOrderedCategories(catMap, counts)
    }

    private suspend fun fetchSeriesList(
        base: String,
        u: String,
        p: String,
        creds: XtreamCredentials,
        catMap: LinkedHashMap<String, XtreamCategory>,
        warnings: MutableList<String>,
    ): Pair<List<ParsedChannel>, List<XtreamCategory>> {
        val counts = HashMap<String, Int>()
        val itemsResult = streamJson(buildApiUrl(creds, "get_series")) { reader ->
            val list = ArrayList<ParsedChannel>(1024)
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                reader.skipValue()
                return@streamJson list
            }
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var seriesId = ""
                var name = ""
                var catId = ""
                var catNameInline = ""
                var cover = ""
                var rating10 = ""
                var rating5 = ""
                var releaseDate = ""
                var lastModified = ""
                var added = ""
                var plot = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "series_id" -> seriesId = readScalarAsString(reader).take(MAX_EXT_ID_LEN)
                        "name" -> name = readScalarAsString(reader).trim().take(MAX_TITLE_LEN)
                        "category_id" -> {
                            val v = readScalarAsString(reader).take(MAX_CAT_ID_LEN)
                            if (v.isNotBlank()) catId = v
                        }
                        "category_ids" -> {
                            val first = readFirstArrayScalar(reader).take(MAX_CAT_ID_LEN)
                            if (catId.isBlank() && first.isNotBlank()) catId = first
                        }
                        "category_name" -> catNameInline = readScalarAsString(reader).trim().take(MAX_GROUP_LEN)
                        "cover" -> cover = readScalarAsString(reader)
                        "rating" -> rating10 = readScalarAsString(reader)
                        "rating_5based" -> rating5 = readScalarAsString(reader)
                        "releaseDate", "release_date", "year" -> {
                            val v = readScalarAsString(reader)
                            if (releaseDate.isBlank() && v.isNotBlank()) releaseDate = v
                        }
                        "last_modified" -> lastModified = readScalarAsString(reader)
                        "added" -> added = readScalarAsString(reader)
                        "plot" -> plot = readScalarAsString(reader).trim().take(MAX_PLOT_LEN)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (seriesId.isBlank()) continue
                val pseudoUrl = "$base/series/$u/$p/$seriesId"
                if (!M3uParser.isValidHttpUrl(pseudoUrl)) continue

                val resolvedCatId = catId.ifBlank { "other_series" }
                val group = catMap[resolvedCatId]?.name
                    ?: catNameInline.ifBlank { "Diziler" }
                if (resolvedCatId !in catMap) {
                    catMap[resolvedCatId] = XtreamCategory(
                        id = resolvedCatId,
                        name = group,
                        contentType = StreamContentType.SERIES,
                    )
                }
                val title = name.ifBlank { "Dizi $seriesId" }
                counts[resolvedCatId] = (counts[resolvedCatId] ?: 0) + 1
                val addedEpochSec = maxOf(
                    parseAddedEpochSec(lastModified),
                    parseAddedEpochSec(added),
                )
                list.add(
                    ParsedChannel(
                        title = title,
                        groupName = group,
                        streamUrl = pseudoUrl,
                        logoUrl = sanitizeCoverUrl(cover),
                        contentType = StreamContentType.SERIES,
                        rating = normalizeRating(rating10, rating5),
                        releaseYear = extractYear(releaseDate, lastModified, title),
                        plot = plot,
                        externalId = seriesId,
                        categoryId = resolvedCatId,
                        addedAtEpochSec = addedEpochSec,
                    )
                )
            }
            reader.endArray()
            list
        }
        val items = itemsResult.getOrElse {
            warnings.add("Diziler alınamadı")
            emptyList()
        }
        return items to buildOrderedCategories(catMap, counts)
    }

    private fun parseAddedEpochSec(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        val numeric = trimmed.toLongOrNull()
        if (numeric != null && numeric > 0L) {
            return if (numeric > 10_000_000_000L) numeric / 1000L else numeric
        }
        val dateFormats = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd")
        for (pattern in dateFormats) {
            val parsed = runCatching {
                java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.parse(trimmed)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) {
                return parsed / 1000L
            }
        }
        return 0L
    }

    private fun buildOrderedCategories(
        catMap: LinkedHashMap<String, XtreamCategory>,
        counts: Map<String, Int>,
    ): List<XtreamCategory> {
        return catMap.values
            .map { cat -> cat.copy(count = counts[cat.id] ?: 0) }
            .filter { it.count > 0 }
    }

    suspend fun fetchSeriesDetail(
        creds: XtreamCredentials,
        seriesId: String,
    ): Result<SeriesDetailInfo> {
        val body = getBody(buildApiUrl(creds, "get_series_info", mapOf("series_id" to seriesId)))
            .getOrElse { return Result.failure(it) }
        val base = normalizeServerUrl(creds.serverUrl)
        val u = creds.username.trim()
        val p = creds.password.trim()
        return try {
            val root = JSONObject(body)
            val info = root.optJSONObject("info")
            val plot = info?.optString("plot", "").orEmpty().trim().take(MAX_PLOT_LEN)
            val rating = normalizeRating(info?.optString("rating", ""), info?.optString("rating_5based", ""))
            val year = extractYear(
                info?.optString("releaseDate", info.optString("release_date", "")).orEmpty(),
                "",
                "",
            )
            val cover = sanitizeCoverUrl(info?.optString("cover", "").orEmpty())
            val backdrop = sanitizeCoverUrl(extractBackdropUrl(info))
            val genre = info?.optString("genre", "").orEmpty().trim()
            val cast = info?.optString("cast", "").orEmpty().trim()
            val director = info?.optString("director", "").orEmpty().trim()
            val seasonsMap = sortedMapOf<Int, MutableList<SeriesEpisode>>()
            val episodesObj = root.optJSONObject("episodes")
            if (episodesObj != null) {
                val seasonKeys = episodesObj.keys()
                while (seasonKeys.hasNext()) {
                    val key = seasonKeys.next()
                    val seasonNum = key.toIntOrNull() ?: 1
                    val epArray = episodesObj.optJSONArray(key) ?: continue
                    val list = seasonsMap.getOrPut(seasonNum) { mutableListOf() }
                    for (i in 0 until epArray.length()) {
                        val ep = epArray.optJSONObject(i) ?: continue
                        val epId = ep.optString("id", "")
                        if (epId.isBlank()) continue
                        val ext = ep.optString("container_extension", "mp4").ifBlank { "mp4" }.trimStart('.')
                        val streamUrl = "$base/series/$u/$p/$epId.$ext"
                        if (!M3uParser.isValidHttpUrl(streamUrl)) continue
                        val epNum = ep.optInt("episode_num", i + 1)
                        val epTitle = ep.optString("title", "Bölüm $epNum").ifBlank { "Bölüm $epNum" }
                        val epInfo = ep.optJSONObject("info")
                        val epCover = sanitizeCoverUrl(
                            epInfo?.optString("movie_image", "").orEmpty().ifBlank { cover }
                        )
                        val epDuration = epInfo?.optString("duration", "").orEmpty()
                        val epPlot = epInfo?.optString("plot", "").orEmpty().trim().take(MAX_PLOT_LEN)
                        val epRating = normalizeRating(epInfo?.optString("rating", ""), "").ifBlank { rating }
                        list.add(
                            SeriesEpisode(
                                id = epId,
                                seasonNumber = seasonNum,
                                episodeNumber = epNum,
                                title = epTitle.take(MAX_TITLE_LEN),
                                streamUrl = streamUrl,
                                coverUrl = epCover,
                                durationText = epDuration,
                                plot = epPlot,
                                rating = epRating,
                            )
                        )
                    }
                    list.sortBy { it.episodeNumber }
                }
            }
            Result.success(
                SeriesDetailInfo(
                    plot = plot,
                    rating = rating,
                    releaseYear = year,
                    coverUrl = cover,
                    seasons = seasonsMap,
                    backdropUrl = backdrop,
                    genre = genre,
                    cast = cast,
                    director = director,
                )
            )
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Dizi bölümleri yüklenemedi."))
        }
    }

    suspend fun fetchVodDetail(
        creds: XtreamCredentials,
        vodId: String,
    ): Result<VodDetailInfo> {
        val body = getBody(buildApiUrl(creds, "get_vod_info", mapOf("vod_id" to vodId)))
            .getOrElse { return Result.failure(it) }
        return try {
            val root = JSONObject(body)
            val info = root.optJSONObject("info")
            val plot = info?.optString("plot", info.optString("description", "")).orEmpty().trim().take(MAX_PLOT_LEN)
            val rating = normalizeRating(info?.optString("rating", ""), info?.optString("rating_5based", ""))
            val year = extractYear(
                info?.optString("releasedate", info.optString("release_date", "")).orEmpty(),
                "",
                "",
            )
            val cover = sanitizeCoverUrl(
                info?.optString("movie_image", info.optString("cover_big", "")).orEmpty()
            )
            val backdrop = sanitizeCoverUrl(extractBackdropUrl(info))
            val duration = info?.optString("duration", "").orEmpty()
            val genre = info?.optString("genre", "").orEmpty().trim()
            val cast = info?.optString("cast", info.optString("actors", "")).orEmpty().trim()
            val director = info?.optString("director", "").orEmpty().trim()
            Result.success(
                VodDetailInfo(
                    plot = plot,
                    rating = rating,
                    releaseYear = year,
                    coverUrl = cover,
                    durationText = duration,
                    genre = genre,
                    backdropUrl = backdrop,
                    cast = cast,
                    director = director,
                )
            )
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Film detayları alınamadı."))
        }
    }

    private fun extractBackdropUrl(info: JSONObject?): String {
        if (info == null) return ""
        val arr = info.optJSONArray("backdrop_path")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val candidate = arr.optString(i, "").trim()
                if (candidate.startsWith("http", ignoreCase = true)) return candidate
            }
        }
        val single = info.optString("backdrop_path", "").trim()
        if (single.startsWith("http", ignoreCase = true)) return single
        val big = info.optString("cover_big", "").trim()
        if (big.startsWith("http", ignoreCase = true)) return big
        return ""
    }

    suspend fun fetchChannelEpg(
        creds: XtreamCredentials,
        streamId: String,
    ): Result<List<EpgProgram>> {
        if (streamId.isBlank()) {
            return Result.success(emptyList())
        }
        val fullTableResult = getBody(
            buildApiUrl(creds, "get_simple_data_table", mapOf("stream_id" to streamId))
        )
        val fullList = fullTableResult.getOrNull()?.let { parseEpgListings(it) }.orEmpty()
        if (fullList.isNotEmpty()) {
            return Result.success(fullList)
        }

        val shortResult = getBody(
            buildApiUrl(creds, "get_short_epg", mapOf("stream_id" to streamId, "limit" to "60"))
        )
        val shortList = shortResult.getOrNull()?.let { parseEpgListings(it) }.orEmpty()
        if (shortList.isNotEmpty()) {
            return Result.success(shortList)
        }

        val err = fullTableResult.exceptionOrNull() ?: shortResult.exceptionOrNull()
        return if (err != null && fullTableResult.isFailure && shortResult.isFailure) {
            Result.failure(err)
        } else {
            Result.success(emptyList())
        }
    }

    fun buildTimeshiftUrls(
        creds: XtreamCredentials,
        streamId: String,
        program: EpgProgram,
    ): Pair<String, String>? {
        if (streamId.isBlank()) return null
        val base = normalizeServerUrl(creds.serverUrl)
        val u = creds.username.trim()
        val p = creds.password.trim()
        val durationMin = program.durationMinutes
        val startFormatted = formatTimeshiftStart(program.startRaw, program.startTimestampMs) ?: return null
        val tsUrl = "$base/timeshift/$u/$p/$durationMin/$startFormatted/$streamId.ts"
        val m3u8Url = "$base/timeshift/$u/$p/$durationMin/$startFormatted/$streamId.m3u8"
        if (!M3uParser.isValidHttpUrl(tsUrl)) return null
        return tsUrl to m3u8Url
    }

    /**
     * Estimates Xtream server timezone offset (ms relative to UTC) by comparing an EPG entry's
     * server-local `startRaw` string against its UTC `startTimestampMs`.
     */
    fun estimateServerClockOffsetMs(programs: List<EpgProgram>): Long? {
        val patterns = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
        for (p in programs) {
            if (p.startTimestampMs <= 0L || p.startRaw.isBlank()) continue
            val raw = p.startRaw.trim()
            for (pattern in patterns) {
                try {
                    val utcFmt = SimpleDateFormat(pattern, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    val parsedAsUtc = utcFmt.parse(raw)?.time ?: continue
                    val diff = parsedAsUtc - p.startTimestampMs
                    if (kotlin.math.abs(diff) <= 14L * 3_600_000L) {
                        return diff
                    }
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    /**
     * Builds Xtream live timeshift URLs (.ts primary + .m3u8 fallback) for an arbitrary
     * wall-clock epoch within the 2-hour live timeline.
     */
    fun buildLiveTimeshiftUrls(
        creds: XtreamCredentials,
        streamId: String,
        startEpochMs: Long,
        durationMinutes: Int,
        serverOffsetMs: Long? = null,
    ): Pair<String, String>? {
        if (streamId.isBlank() || startEpochMs <= 0L) return null
        val base = normalizeServerUrl(creds.serverUrl)
        val u = creds.username.trim()
        val p = creds.password.trim()
        val safeDuration = durationMinutes.coerceIn(1, 360)
        val startFormatted = if (serverOffsetMs != null) {
            SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(startEpochMs + serverOffsetMs))
        } else {
            SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US).format(Date(startEpochMs))
        }
        val tsUrl = "$base/timeshift/$u/$p/$safeDuration/$startFormatted/$streamId.ts"
        val m3u8Url = "$base/timeshift/$u/$p/$safeDuration/$startFormatted/$streamId.m3u8"
        if (!M3uParser.isValidHttpUrl(tsUrl)) return null
        return tsUrl to m3u8Url
    }

    private fun formatTimeshiftStart(startRaw: String, startTimestampMs: Long): String? {
        val rawMatch = Regex("""^(\d{4}-\d{2}-\d{2})[ T](\d{2}):(\d{2})""").find(startRaw.trim())
        if (rawMatch != null) {
            return "${rawMatch.groupValues[1]}:${rawMatch.groupValues[2]}-${rawMatch.groupValues[3]}"
        }
        if (startTimestampMs > 0L) {
            val fmt = SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US)
            return fmt.format(Date(startTimestampMs))
        }
        return null
    }

    private fun parseEpgListings(body: String): List<EpgProgram> {
        return try {
            val root = JSONObject(body)
            val arr = root.optJSONArray("epg_listings") ?: return emptyList()
            val out = ArrayList<EpgProgram>(arr.length())
            val seenKeys = HashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = decodeXtreamText(obj.optString("title", "")).take(MAX_TITLE_LEN)
                if (title.isBlank()) continue
                val description = decodeXtreamText(obj.optString("description", "")).take(MAX_PLOT_LEN)
                val startRaw = obj.optString("start", "").trim()
                val endRaw = obj.optString("end", "").trim()
                val startMs = parseEpgTimestampMs(obj.opt("start_timestamp"), startRaw)
                val stopMs = parseEpgTimestampMs(obj.opt("stop_timestamp"), endRaw)
                val nowPlaying = parseJsonFlag(obj.opt("now_playing"))
                val hasArchive = parseJsonFlag(obj.opt("has_archive"))
                val id = obj.optString("id", "").ifBlank { "${startMs}_${i}" }
                val epgId = obj.optString("epg_id", "")
                val dedupeKey = "${startMs}_${title.lowercase(Locale.ROOT)}"
                if (seenKeys.add(dedupeKey)) {
                    out.add(
                        EpgProgram(
                            id = id,
                            epgId = epgId,
                            title = title,
                            description = description,
                            startRaw = startRaw,
                            endRaw = endRaw,
                            startTimestampMs = startMs,
                            stopTimestampMs = stopMs,
                            nowPlaying = nowPlaying,
                            hasArchive = hasArchive,
                        )
                    )
                }
            }
            out.sortBy { it.startTimestampMs }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseJsonFlag(raw: Any?): Boolean = when (raw) {
        is Boolean -> raw
        is Number -> raw.toInt() == 1
        is String -> raw.trim() == "1" || raw.trim().equals("true", ignoreCase = true)
        else -> false
    }

    private fun parseEpgTimestampMs(rawEpoch: Any?, rawDateText: String): Long {
        val epochSec = when (rawEpoch) {
            is Number -> rawEpoch.toLong()
            is String -> rawEpoch.trim().toLongOrNull() ?: 0L
            else -> 0L
        }
        if (epochSec > 100_000_000_000L) {
            return epochSec
        }
        if (epochSec > 0L) {
            return epochSec * 1000L
        }
        if (rawDateText.isNotBlank()) {
            val patterns = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
            for (pattern in patterns) {
                try {
                    val parsed = SimpleDateFormat(pattern, Locale.US).parse(rawDateText)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
        }
        return 0L
    }

    private fun decodeXtreamText(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val looksLikeBase64 = trimmed.length >= 4 &&
            trimmed.length % 4 == 0 &&
            trimmed.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '+' || it == '/' || it == '=' }
        if (looksLikeBase64) {
            try {
                val decoded = String(Base64.decode(trimmed, Base64.DEFAULT), Charsets.UTF_8).trim()
                val isReadable = decoded.isNotEmpty() &&
                    decoded.none { ch -> ch == '\uFFFD' || (ch.code < 0x20 && ch != '\n' && ch != '\r' && ch != '\t') }
                if (isReadable) return decoded
            } catch (_: Exception) {
            }
        }
        return trimmed
    }

    private fun readScalarAsString(reader: JsonReader): String = when (reader.peek()) {
        JsonToken.STRING -> reader.nextString()
        JsonToken.NUMBER -> reader.nextString()
        JsonToken.BOOLEAN -> reader.nextBoolean().toString()
        JsonToken.NULL -> {
            reader.nextNull()
            ""
        }
        else -> {
            reader.skipValue()
            ""
        }
    }

    private fun readFirstArrayScalar(reader: JsonReader): String {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return ""
        }
        var first = ""
        reader.beginArray()
        while (reader.hasNext()) {
            val v = readScalarAsString(reader)
            if (first.isBlank() && v.isNotBlank()) first = v
        }
        reader.endArray()
        return first
    }

    private fun sanitizeCoverUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val normalized = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
        return M3uParser.sanitizeOptionalUrl(normalized)
    }

    private fun normalizeRating(raw10: String?, raw5: String?): String {
        val from10 = raw10?.trim()?.replace(',', '.')?.toDoubleOrNull()
        val score = when {
            from10 != null && from10 > 0.0 -> from10.coerceAtMost(10.0)
            else -> {
                val from5 = raw5?.trim()?.replace(',', '.')?.toDoubleOrNull()
                if (from5 != null && from5 > 0.0) (from5 * 2.0).coerceAtMost(10.0) else null
            }
        } ?: return ""
        return String.format(Locale.US, "%.1f", score).take(MAX_RATING_LEN)
    }

    private fun extractYear(rawDate: String, fallback: String, title: String): String {
        return (yearRegex.find(rawDate)?.value
            ?: yearRegex.find(title)?.value
            ?: yearRegex.find(fallback)?.value
            ?: "").take(MAX_YEAR_LEN)
    }
}
