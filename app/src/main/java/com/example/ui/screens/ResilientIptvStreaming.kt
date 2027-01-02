package com.example.ui.screens

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ParserException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.EOFException
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.util.Collections
import java.util.concurrent.TimeUnit

/**
 * Shared hardened OkHttpClient tuned specifically for continuous IPTV Live TV & VOD streaming:
 * - True HTTP/1.1 + HTTP/2 connection pooling with keep-alive reuse for rapid HLS segment bursts
 * - Automatic connection-failure retry on stale sockets and edge load-balancer resets
 * - Full cross-protocol redirect support (HTTPS <-> HTTP) common on Xtream/CDN panels
 * - Balanced timeouts (12s connect / 15s read) to detect dead half-open sockets promptly
 */
internal object IptvStreamHttpClient {
    const val DEFAULT_USER_AGENT = "IPTVSmartersPlayer"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .build()
    }

    /**
     * Cancels any lingering stream downloads and closes pooled idle TCP sockets so the IPTV server
     * never throttles or contends with the next episode's connection during episode switches.
     */
    fun cancelAllAndEvictPool() {
        runCatching { client.dispatcher.cancelAll() }
        runCatching { client.connectionPool.evictAll() }
    }
}

/**
 * Media3 HttpDataSource backed by OkHttp so live IPTV streams benefit from connection pooling,
 * clean keep-alive handling, cross-protocol redirects, instant call cancellation on channel switch,
 * and reliable byte-range seeking for VOD/catch-up.
 */
@OptIn(UnstableApi::class)
internal class OkHttpStreamDataSourceFactory(
    private val callFactory: Call.Factory = IptvStreamHttpClient.client,
    private val userAgent: String = IptvStreamHttpClient.DEFAULT_USER_AGENT,
    private val transferListener: TransferListener? = null,
) : HttpDataSource.Factory {

    private val defaultRequestProperties = HttpDataSource.RequestProperties().apply {
        set("Accept", "*/*")
        set("Connection", "keep-alive")
    }

    override fun setDefaultRequestProperties(defaultRequestProperties: MutableMap<String, String>): HttpDataSource.Factory {
        this.defaultRequestProperties.clearAndSet(defaultRequestProperties)
        return this
    }

    override fun createDataSource(): HttpDataSource {
        val dataSource = OkHttpStreamDataSource(
            callFactory = callFactory,
            userAgent = userAgent,
            defaultRequestProperties = defaultRequestProperties,
        )
        if (transferListener != null) {
            dataSource.addTransferListener(transferListener)
        }
        return dataSource
    }
}

@OptIn(UnstableApi::class)
private class OkHttpStreamDataSource(
    private val callFactory: Call.Factory,
    private val userAgent: String,
    private val defaultRequestProperties: HttpDataSource.RequestProperties,
) : BaseDataSource(/* isNetwork = */ true), HttpDataSource {

    private val requestProperties = HttpDataSource.RequestProperties()
    private var currentDataSpec: DataSpec? = null
    private var activeCall: Call? = null
    private var response: Response? = null
    private var responseByteStream: InputStream? = null
    private var opened = false
    private var bytesToRead = 0L
    private var bytesRead = 0L
    private var responseCodeValue = -1

    override fun getUri(): Uri? {
        val finalUrl = response?.request?.url?.toString()
        return if (!finalUrl.isNullOrBlank()) Uri.parse(finalUrl) else currentDataSpec?.uri
    }

    override fun getResponseCode(): Int = if (response == null) -1 else responseCodeValue

    override fun getResponseHeaders(): MutableMap<String, MutableList<String>> {
        val hdrs = response?.headers ?: return Collections.emptyMap()
        val map = LinkedHashMap<String, MutableList<String>>()
        for (name in hdrs.names()) {
            map[name] = hdrs.values(name).toMutableList()
        }
        return map
    }

    override fun setRequestProperty(name: String, value: String) {
        requestProperties.set(name, value)
    }

    override fun clearRequestProperty(name: String) {
        requestProperties.remove(name)
    }

    override fun clearAllRequestProperties() {
        requestProperties.clear()
    }

    override fun open(dataSpec: DataSpec): Long {
        currentDataSpec = dataSpec
        bytesRead = 0L
        bytesToRead = 0L
        transferInitializing(dataSpec)

        val request = buildRequest(dataSpec)
        val call = callFactory.newCall(request)
        activeCall = call

        val executedResponse = try {
            call.execute()
        } catch (e: IOException) {
            throw HttpDataSource.HttpDataSourceException.createForIOException(
                e,
                dataSpec,
                HttpDataSource.HttpDataSourceException.TYPE_OPEN,
            )
        }

        response = executedResponse
        val body = executedResponse.body
        responseByteStream = body?.byteStream()
        responseCodeValue = executedResponse.code

        if (!executedResponse.isSuccessful) {
            val headers = responseHeaders
            val errorBodyBytes = runCatching { body?.bytes() ?: ByteArray(0) }.getOrDefault(ByteArray(0))
            closeConnectionQuietly()
            throw HttpDataSource.InvalidResponseCodeException(
                responseCodeValue,
                executedResponse.message,
                null,
                headers,
                dataSpec,
                errorBodyBytes,
            )
        }

        val contentLength = body?.contentLength() ?: -1L
        bytesToRead = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            contentLength != -1L -> contentLength
            else -> C.LENGTH_UNSET.toLong()
        }

        opened = true
        transferStarted(dataSpec)
        return bytesToRead
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val spec = currentDataSpec ?: return C.RESULT_END_OF_INPUT
        return try {
            val maxRead = if (bytesToRead != C.LENGTH_UNSET.toLong()) {
                val remaining = bytesToRead - bytesRead
                if (remaining == 0L) return C.RESULT_END_OF_INPUT
                minOf(length.toLong(), remaining).toInt()
            } else {
                length
            }
            val stream = responseByteStream ?: return C.RESULT_END_OF_INPUT
            val readCount = stream.read(buffer, offset, maxRead)
            if (readCount == -1) {
                if (bytesToRead != C.LENGTH_UNSET.toLong() && bytesRead < bytesToRead) {
                    throw EOFException("Premature EOF while streaming (${bytesRead}/${bytesToRead})")
                }
                return C.RESULT_END_OF_INPUT
            }
            bytesRead += readCount
            bytesTransferred(readCount)
            readCount
        } catch (e: IOException) {
            throw HttpDataSource.HttpDataSourceException.createForIOException(
                e,
                spec,
                HttpDataSource.HttpDataSourceException.TYPE_READ,
            )
        }
    }

    override fun close() {
        if (opened) {
            opened = false
            transferEnded()
        }
        closeConnectionQuietly()
        currentDataSpec = null
    }

    private fun closeConnectionQuietly() {
        runCatching { activeCall?.cancel() }
        activeCall = null
        runCatching { responseByteStream?.close() }
        responseByteStream = null
        runCatching { response?.close() }
        response = null
        responseCodeValue = -1
    }

    private fun buildRequest(dataSpec: DataSpec): Request {
        val builder = Request.Builder().url(dataSpec.uri.toString())

        val mergedHeaders = LinkedHashMap<String, String>()
        mergedHeaders.putAll(defaultRequestProperties.snapshot)
        mergedHeaders.putAll(requestProperties.snapshot)
        mergedHeaders.putAll(dataSpec.httpRequestHeaders)

        var hasUserAgent = false
        for ((k, v) in mergedHeaders) {
            if (k.equals("User-Agent", ignoreCase = true)) {
                hasUserAgent = true
            }
            builder.header(k, v)
        }
        if (!hasUserAgent && userAgent.isNotBlank()) {
            builder.header("User-Agent", userAgent)
        }

        if (dataSpec.position != 0L || dataSpec.length != C.LENGTH_UNSET.toLong()) {
            val rangeHeader = buildString {
                append("bytes=")
                append(dataSpec.position)
                append("-")
                if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                    append(dataSpec.position + dataSpec.length - 1L)
                }
            }
            builder.header("Range", rangeHeader)
        }

        val bodyBytes = dataSpec.httpBody
        val requestBody = when {
            bodyBytes != null -> bodyBytes.toRequestBody(null)
            dataSpec.httpMethod == DataSpec.HTTP_METHOD_POST -> ByteArray(0).toRequestBody("application/octet-stream".toMediaTypeOrNull())
            else -> null
        }
        builder.method(dataSpec.httpMethodString, requestBody)
        return builder.build()
    }
}

/**
 * Aggressive LoadErrorHandlingPolicy built for IPTV servers:
 * - Retries up to 12 times per manifest/segment/chunk (vs ExoPlayer's default of 3)
 * - Recovers from transient HTTP 403/404/408/410/429/5xx edge-proxy hiccups instead of fatally aborting
 * - Uses fast capped retry intervals (350ms -> 3000ms) so live playback bridges brief network blips seamlessly
 */
@OptIn(UnstableApi::class)
internal class ResilientIptvLoadErrorHandlingPolicy(
    private val maxRetryCount: Int = 12,
) : DefaultLoadErrorHandlingPolicy(maxRetryCount) {

    override fun getMinimumLoadableRetryCount(dataType: Int): Int = maxRetryCount

    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val error = loadErrorInfo.exception
        val count = loadErrorInfo.errorCount

        if (error is ParserException || error is FileNotFoundException) {
            return C.TIME_UNSET
        }
        if (error is InterruptedIOException && error.cause is InterruptedException) {
            return C.TIME_UNSET
        }

        if (error is HttpDataSource.InvalidResponseCodeException) {
            return when (error.responseCode) {
                401 -> if (count <= 2) 1_000L else C.TIME_UNSET
                403, 404, 408, 410, 429, in 500..599 -> fastBackoffMs(count)
                else -> if (count <= 3) fastBackoffMs(count) else C.TIME_UNSET
            }
        }

        return fastBackoffMs(count)
    }

    private fun fastBackoffMs(errorCount: Int): Long {
        return when {
            errorCount <= 1 -> 350L
            errorCount == 2 -> 700L
            errorCount == 3 -> 1_100L
            errorCount == 4 -> 1_600L
            errorCount == 5 -> 2_200L
            else -> 3_000L
        }
    }
}

/**
 * Computes an alternate IPTV live stream format URL (.ts <-> .m3u8) for Xtream/IPTV servers
 * so if one container endpoint drops or stalls, the player can automatically fail over to the other.
 */
internal fun alternateLiveStreamUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return null
    val queryIdx = trimmed.indexOf('?')
    val base = if (queryIdx >= 0) trimmed.substring(0, queryIdx) else trimmed
    val query = if (queryIdx >= 0) trimmed.substring(queryIdx) else ""
    val lower = base.lowercase()

    return when {
        lower.endsWith(".ts") -> base.dropLast(3) + ".m3u8" + query
        lower.endsWith(".m3u8") -> base.dropLast(5) + ".ts" + query
        lower.contains("/live/") && !base.substringAfterLast('/').contains('.') -> "$base.m3u8$query"
        else -> null
    }
}

/**
 * Computes capped reconnect delay for persistent Live TV recovery (fast initial retries,
 * smoothly capped at 5 seconds so streams resume immediately when the server recovers).
 */
internal fun computeLiveReconnectDelayMs(attempt: Int): Long = when {
    attempt <= 1 -> 450L
    attempt == 2 -> 900L
    attempt == 3 -> 1_400L
    attempt == 4 -> 2_000L
    attempt == 5 -> 3_000L
    attempt == 6 -> 4_000L
    attempt <= 8 -> 5_000L
    else -> 6_000L
}
