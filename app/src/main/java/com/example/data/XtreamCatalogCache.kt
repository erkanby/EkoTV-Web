package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Streaming JSON disk cache for full Xtream catalogs (10,000–50,000+ items)
 * so reopening the app or switching tabs is instant with minimal memory overhead.
 */
class XtreamCatalogCache(context: Context) {
    private val cacheDir = File(context.applicationContext.cacheDir, "xtream_catalogs").apply {
        mkdirs()
    }

    private fun fileFor(playlistId: String): File {
        val safeName = playlistId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(cacheDir, "$safeName.json")
    }

    suspend fun save(catalog: XtreamCatalog) = withContext(Dispatchers.IO) {
        val target = fileFor(catalog.playlistId)
        val temp = File(cacheDir, "${target.name}.tmp")
        try {
            JsonWriter(OutputStreamWriter(BufferedOutputStream(FileOutputStream(temp), 32 * 1024), Charsets.UTF_8)).use { w ->
                w.beginObject()
                w.name("schemaVersion").value(catalog.schemaVersion)
                w.name("playlistId").value(catalog.playlistId)
                w.name("fetchedAtMs").value(catalog.fetchedAtMs)

                w.name("liveCategories")
                writeCategories(w, catalog.liveCategories)
                w.name("vodCategories")
                writeCategories(w, catalog.vodCategories)
                w.name("seriesCategories")
                writeCategories(w, catalog.seriesCategories)

                w.name("items")
                w.beginArray()
                catalog.items.forEach { item ->
                    w.beginObject()
                    w.name("t").value(item.title)
                    w.name("g").value(item.groupName)
                    w.name("u").value(item.streamUrl)
                    if (item.logoUrl.isNotBlank()) w.name("l").value(item.logoUrl)
                    w.name("c").value(item.contentType.raw)
                    if (item.rating.isNotBlank()) w.name("r").value(item.rating)
                    if (item.releaseYear.isNotBlank()) w.name("y").value(item.releaseYear)
                    if (item.plot.isNotBlank()) w.name("p").value(item.plot)
                    if (item.externalId.isNotBlank()) w.name("e").value(item.externalId)
                    if (item.categoryId.isNotBlank()) w.name("ci").value(item.categoryId)
                    if (item.tvArchive) w.name("ta").value(1)
                    if (item.tvArchiveDuration > 0) w.name("td").value(item.tvArchiveDuration)
                    if (item.epgChannelId.isNotBlank()) w.name("epg").value(item.epgChannelId)
                    if (item.addedAtEpochSec > 0L) w.name("ad").value(item.addedAtEpochSec)
                    w.endObject()
                }
                w.endArray()
                w.endObject()
            }
            if (target.exists()) target.delete()
            temp.renameTo(target)
        } catch (_: Exception) {
            temp.delete()
        }
    }

    suspend fun load(playlistId: String): XtreamCatalog? = withContext(Dispatchers.IO) {
        val file = fileFor(playlistId)
        if (!file.exists() || file.length() < 8L) return@withContext null
        try {
            JsonReader(InputStreamReader(BufferedInputStream(FileInputStream(file), 32 * 1024), Charsets.UTF_8)).use { r ->
                var schemaVersion = 1
                var id = playlistId
                var fetchedAtMs = file.lastModified()
                var liveCats = emptyList<XtreamCategory>()
                var vodCats = emptyList<XtreamCategory>()
                var seriesCats = emptyList<XtreamCategory>()
                val items = ArrayList<ParsedChannel>(2048)

                r.beginObject()
                while (r.hasNext()) {
                    when (r.nextName()) {
                        "schemaVersion" -> schemaVersion = r.nextInt()
                        "playlistId" -> id = r.nextString()
                        "fetchedAtMs" -> fetchedAtMs = r.nextLong()
                        "liveCategories" -> liveCats = readCategories(r, StreamContentType.LIVE)
                        "vodCategories" -> vodCats = readCategories(r, StreamContentType.VOD)
                        "seriesCategories" -> seriesCats = readCategories(r, StreamContentType.SERIES)
                        "items" -> {
                            r.beginArray()
                            while (r.hasNext()) {
                                var title = ""
                                var group = ""
                                var url = ""
                                var logo = ""
                                var type = StreamContentType.LIVE
                                var rating = ""
                                var year = ""
                                var plot = ""
                                var extId = ""
                                var catId = ""
                                var tvArchive = false
                                var tvArchiveDuration = 0
                                var epgChannelId = ""
                                var addedAtEpochSec = 0L
                                r.beginObject()
                                while (r.hasNext()) {
                                    when (r.nextName()) {
                                        "t" -> title = r.nextString()
                                        "g" -> group = r.nextString()
                                        "u" -> url = r.nextString()
                                        "l" -> logo = r.nextString()
                                        "c" -> type = StreamContentType.fromRaw(r.nextString())
                                        "r" -> rating = r.nextString()
                                        "y" -> year = r.nextString()
                                        "p" -> plot = r.nextString()
                                        "e" -> extId = r.nextString()
                                        "ci" -> catId = r.nextString()
                                        "ta" -> tvArchive = r.nextInt() == 1
                                        "td" -> tvArchiveDuration = r.nextInt()
                                        "epg" -> epgChannelId = r.nextString()
                                        "ad" -> addedAtEpochSec = r.nextLong()
                                        else -> r.skipValue()
                                    }
                                }
                                r.endObject()
                                if (url.isNotBlank()) {
                                    items.add(
                                        ParsedChannel(
                                            title = title,
                                            groupName = group,
                                            streamUrl = url,
                                            logoUrl = logo,
                                            contentType = type,
                                            rating = rating,
                                            releaseYear = year,
                                            plot = plot,
                                            externalId = extId,
                                            categoryId = catId,
                                            tvArchive = tvArchive,
                                            tvArchiveDuration = tvArchiveDuration,
                                            epgChannelId = epgChannelId,
                                            addedAtEpochSec = addedAtEpochSec,
                                        )
                                    )
                                }
                            }
                            r.endArray()
                        }
                        else -> r.skipValue()
                    }
                }
                r.endObject()

                if (items.isEmpty()) null else XtreamCatalog(
                    playlistId = id,
                    liveCategories = liveCats,
                    vodCategories = vodCats,
                    seriesCategories = seriesCats,
                    items = items,
                    fetchedAtMs = fetchedAtMs,
                    schemaVersion = schemaVersion,
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun delete(playlistId: String) = withContext(Dispatchers.IO) {
        fileFor(playlistId).delete()
    }

    private fun writeCategories(w: JsonWriter, cats: List<XtreamCategory>) {
        w.beginArray()
        cats.forEach { cat ->
            w.beginObject()
            w.name("i").value(cat.id)
            w.name("n").value(cat.name)
            w.name("k").value(cat.count)
            w.endObject()
        }
        w.endArray()
    }

    private fun readCategories(r: JsonReader, type: StreamContentType): List<XtreamCategory> {
        val list = mutableListOf<XtreamCategory>()
        r.beginArray()
        while (r.hasNext()) {
            var id = ""
            var name = ""
            var count = 0
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName()) {
                    "i" -> id = r.nextString()
                    "n" -> name = r.nextString()
                    "k" -> count = r.nextInt()
                    else -> r.skipValue()
                }
            }
            r.endObject()
            if (id.isNotBlank() && name.isNotBlank()) {
                list.add(XtreamCategory(id = id, name = name, contentType = type, count = count))
            }
        }
        r.endArray()
        return list
    }
}
