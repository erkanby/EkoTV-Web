package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object M3uParser {
    private const val MAX_TITLE_LEN = 160
    private const val MAX_GROUP_LEN = 80
    private const val MAX_URL_LEN = 2000
    const val MAX_CHANNELS_PER_IMPORT = 300

    private val attrRegex = Regex("""([a-zA-Z0-9\-]+)="([^"]*)"""")
    private val vodExtensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".webm")
    private val seriesGroupHints = listOf("dizi", "series", "sezon")
    private val vodGroupHints = listOf("vod", "film", "movie", "sinema", "belgesel", "archive")
    private val seriesEpisodeTitleRegex = Regex(
        """(?:^|[\s•\-–—:|])S\d{1,2}\s*[EB]\d{1,3}(?:\b|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun fetchFromUrl(url: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!isValidHttpUrl(cleanUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("Geçerli bir http:// veya https:// bağlantısı girin.")
            )
        }
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "EkoTV-Android/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Liste indirilemedi (HTTP ${response.code}).")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("İndirilen M3U dosyası boş görünüyor.")
                    )
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Bağlantı kurulamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            )
        }
    }

    fun parse(rawContent: String): List<ParsedChannel> {
        val lines = rawContent
            .removePrefix("\uFEFF")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val result = mutableListOf<ParsedChannel>()
        val seenUrls = hashSetOf<String>()

        var pendingTitle = ""
        var pendingGroup = "Genel"
        var pendingLogo = ""
        var pendingHasExtInf = false

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pendingHasExtInf = true
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }
                    pendingLogo = sanitizeOptionalUrl(attrs["tvg-logo"] ?: attrs["logo"].orEmpty())
                    pendingGroup = (attrs["group-title"] ?: attrs["tvg-group"] ?: "Genel")
                        .ifBlank { "Genel" }
                        .take(MAX_GROUP_LEN)

                    val commaIdx = line.lastIndexOf(',')
                    val rawTitle = if (commaIdx in 0 until line.lastIndex) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty()
                    }
                    pendingTitle = rawTitle.ifBlank { "Kanal ${result.size + 1}" }.take(MAX_TITLE_LEN)
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    pendingGroup = line.substringAfter(':').trim().ifBlank { "Genel" }.take(MAX_GROUP_LEN)
                }

                line.startsWith("#") -> Unit // Skip other directives

                isValidHttpUrl(line) -> {
                    val cleanUrl = line.take(MAX_URL_LEN)
                    if (seenUrls.add(cleanUrl)) {
                        val title = if (pendingHasExtInf && pendingTitle.isNotBlank()) {
                            pendingTitle
                        } else {
                            deriveTitleFromUrl(cleanUrl, result.size + 1)
                        }
                        val type = detectContentType(cleanUrl, pendingGroup, title)
                        result.add(
                            ParsedChannel(
                                title = title.take(MAX_TITLE_LEN),
                                groupName = pendingGroup.ifBlank { "Genel" }.take(MAX_GROUP_LEN),
                                streamUrl = cleanUrl,
                                logoUrl = pendingLogo,
                                contentType = type,
                            )
                        )
                    }
                    pendingTitle = ""
                    pendingGroup = "Genel"
                    pendingLogo = ""
                    pendingHasExtInf = false
                }
            }
        }

        return result
    }

    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.length <= MAX_URL_LEN &&
            (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)) &&
            trimmed.length > 10 &&
            !trimmed.contains(' ')
    }

    fun sanitizeOptionalUrl(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.isNotEmpty() && isValidHttpUrl(trimmed)) trimmed else ""
    }

    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun channelDocId(streamUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(streamUrl.trim().toByteArray(Charsets.UTF_8))
        val out = CharArray(35)
        out[0] = 'c'
        out[1] = 'h'
        out[2] = '_'
        for (i in 0 until 16) {
            val v = digest[i].toInt() and 0xFF
            out[3 + i * 2] = HEX_CHARS[v ushr 4]
            out[4 + i * 2] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    fun isLikelySeriesEpisode(streamUrl: String, title: String): Boolean {
        val lowerUrl = streamUrl.substringBefore('?').lowercase()
        return lowerUrl.contains("/series/") || seriesEpisodeTitleRegex.containsMatchIn(title)
    }

    private fun detectContentType(url: String, group: String, title: String): StreamContentType {
        val lowerUrl = url.substringBefore('?').lowercase()
        val lowerGroup = group.lowercase()
        return when {
            lowerUrl.contains("/series/") -> StreamContentType.SERIES
            seriesGroupHints.any { lowerGroup.contains(it) } -> StreamContentType.SERIES
            seriesEpisodeTitleRegex.containsMatchIn(title) -> StreamContentType.SERIES
            lowerUrl.contains("/movie/") -> StreamContentType.VOD
            vodExtensions.any { lowerUrl.endsWith(it) } -> StreamContentType.VOD
            vodGroupHints.any { lowerGroup.contains(it) } -> StreamContentType.VOD
            else -> StreamContentType.LIVE
        }
    }

    private fun deriveTitleFromUrl(url: String, index: Int): String {
        val last = url.substringBefore('?').substringAfterLast('/')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return if (last.length in 2..60) last else "Yayın $index"
    }

    fun demoChannels(): List<ParsedChannel> = listOf(
        ParsedChannel(
            title = "Big Buck Bunny",
            groupName = "Test VOD",
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Big_buck_bunny_poster_big.jpg/640px-Big_buck_bunny_poster_big.jpg",
            contentType = StreamContentType.VOD,
            rating = "6.5",
            releaseYear = "2008",
            plot = "Blender Foundation tarafından hazırlanan açık kaynaklı kısa animasyon filmi.",
        ),
        ParsedChannel(
            title = "Tears of Steel",
            groupName = "Bilim Kurgu",
            streamUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/70/Tos-poster.png/640px-Tos-poster.png",
            contentType = StreamContentType.VOD,
            rating = "5.8",
            releaseYear = "2012",
            plot = "Amsterdam'da geçen açık kaynaklı bilim kurgu kısa filmi. Uyarlamalı HLS akışı.",
        ),
        ParsedChannel(
            title = "Sintel Open Movie",
            groupName = "Fantastik",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/640px-Sintel_poster.jpg",
            contentType = StreamContentType.VOD,
            rating = "7.5",
            releaseYear = "2010",
            plot = "Yavru ejderhasını arayan genç bir gezginin epik yolculuğunu konu alan açık film.",
        ),
        ParsedChannel(
            title = "Apple Bipbop Adv fMP4",
            groupName = "Test VOD",
            streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            logoUrl = "",
            contentType = StreamContentType.VOD,
            rating = "",
            releaseYear = "2024",
            plot = "Çoklu ses/altyazı ve adaptif bitrate testi için resmi HLS akışı.",
        ),
        ParsedChannel(
            title = "Canlı Akış Testi (HLS Live)",
            groupName = "Canlı Test",
            streamUrl = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8",
            logoUrl = "",
            contentType = StreamContentType.LIVE,
        ),
    )
}
