package com.nkapps.nkmuzik.data.repository

import android.content.Context
import android.util.Log
import com.nkapps.nkmuzik.data.model.LrcLine
import com.nkapps.nkmuzik.data.model.LyricsData
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.MediaTitleParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.ServiceList
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

interface LyricsRepository {
    suspend fun getLyrics(
        title: String,
        artist: String,
        source: String = "auto",
        videoId: String? = null,
        localFilePath: String? = null
    ): LyricsData
}

@Singleton
class LyricsRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    baseOkHttpClient: OkHttpClient
) : LyricsRepository {

    private val httpClient = baseOkHttpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cacheDir: File
        get() = File(context.filesDir, "lyrics_cache").apply {
            if (!exists()) mkdirs()
        }

    private fun getLyricsBaseUrl(): String = "https://lrclib.net/api"

    override suspend fun getLyrics(
        title: String,
        artist: String,
        source: String,
        videoId: String?,
        localFilePath: String?
    ): LyricsData = withContext(Dispatchers.IO) {
        val normalizedSource = normalizeSource(source)
        val parsed = MediaTitleParser.parse(title, artist)
        val cleanTitle = parsed.title.ifBlank { cleanSearchTerm(title) }
        val cleanArtist = if (parsed.artist != "Sanatçı" && !MediaTitleParser.isUploaderChannelName(parsed.artist)) {
            parsed.artist
        } else {
            ""
        }

        // 1. In "auto" mode, check local sibling .lrc file first (instant, 100% offline)
        if (normalizedSource == SOURCE_AUTO && !localFilePath.isNullOrBlank()) {
            val localLrc = readLocalLrcFile(localFilePath)
            if (localLrc != null) {
                return@withContext localLrc
            }
        }

        if (cleanTitle.isBlank()) {
            return@withContext LyricsData()
        }

        // 2. Check source-scoped offline cache (never caches "not found" responses)
        val cacheKey = buildCacheKey(normalizedSource, cleanTitle, cleanArtist, videoId)
        readCacheFromDir(cacheDir, cacheKey)?.let { cached ->
            return@withContext cached
        }

        // 3. Query requested source(s)
        val fetched: LyricsData? = when (normalizedSource) {
            SOURCE_LRCLIB -> fetchFromLrcLib(cleanTitle, cleanArtist, title)
            SOURCE_LYRICS_OVH -> fetchFromLyricsOvh(cleanTitle, cleanArtist)
            SOURCE_YOUTUBE_CC -> fetchFromYouTubeSubtitles(videoId)
            else -> {
                // SOURCE_AUTO: LRCLIB (synced) -> Lyrics.ovh (plain) -> YouTube CC (synced)
                fetchFromLrcLib(cleanTitle, cleanArtist, title)
                    ?: fetchFromLyricsOvh(cleanTitle, cleanArtist)
                    ?: fetchFromYouTubeSubtitles(videoId)
            }
        }

        if (fetched != null && hasValidLyricsContent(fetched)) {
            writeCacheToDir(cacheDir, cacheKey, fetched)
            return@withContext fetched
        }

        return@withContext LyricsData()
    }

    private fun fetchFromLrcLib(cleanTitle: String, cleanArtist: String, rawOriginalTitle: String): LyricsData? {
        // 1. Direct Get with cleanTitle and cleanArtist
        if (cleanArtist.isNotBlank()) {
            fetchLrcLibGet(cleanTitle, cleanArtist)?.let { return it }
        }
        // 2. Search with "$cleanArtist $cleanTitle"
        if (cleanArtist.isNotBlank()) {
            fetchLrcLibSearch("$cleanArtist $cleanTitle".trim())?.let { return it }
        }
        // 3. Search with cleanTitle only
        fetchLrcLibSearch(cleanTitle)?.let { return it }

        // 4. Fallback with raw cleaned title
        val rawTitle = cleanSearchTerm(rawOriginalTitle)
        if (rawTitle.isNotBlank() && rawTitle != cleanTitle) {
            fetchLrcLibSearch(rawTitle)?.let { return it }
        }
        return null
    }

    private fun fetchLrcLibGet(title: String, artist: String): LyricsData? {
        val baseUrl = getLyricsBaseUrl()
        if (baseUrl.isBlank()) return null
        try {
            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            val encodedArtist = URLEncoder.encode(artist, "UTF-8")
            val url = "$baseUrl/get?track_name=$encodedTitle&artist_name=$encodedArtist"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return null
                    val json = JSONObject(body)
                    val syncedLrc = json.optString("syncedLyrics", "")
                    val plainLrc = json.optString("plainLyrics", "")

                    return processLyricsResponse(syncedLrc, plainLrc)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "LRCLIB get failed: ${e.message}")
        }
        return null
    }

    private fun fetchLrcLibSearch(query: String): LyricsData? {
        val baseUrl = getLyricsBaseUrl()
        if (baseUrl.isBlank()) return null
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "$baseUrl/search?q=$encodedQuery"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return null
                    val jsonArray = JSONArray(body)
                    for (i in 0 until jsonArray.length()) {
                        val item = jsonArray.optJSONObject(i) ?: continue
                        val syncedLrc = item.optString("syncedLyrics", "")
                        val plainLrc = item.optString("plainLyrics", "")

                        val result = processLyricsResponse(syncedLrc, plainLrc)
                        if (result != null && hasValidLyricsContent(result)) {
                            return result
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "LRCLIB search failed: ${e.message}")
        }
        return null
    }

    private fun fetchFromLyricsOvh(title: String, artist: String): LyricsData? {
        if (title.isBlank() || artist.isBlank()) return null
        try {
            val encodedArtist = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
            val encodedTitle = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
            val url = "https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return null
                    val json = JSONObject(body)
                    val plainLyrics = json.optString("lyrics", "").trim()
                    if (plainLyrics.isNotBlank()) {
                        return processLyricsResponse("", plainLyrics)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Lyrics.ovh fetch failed: ${e.message}")
        }
        return null
    }

    private fun fetchFromYouTubeSubtitles(videoId: String?): LyricsData? {
        if (!ArtworkUtils.isYouTubeVideoId(videoId)) return null
        try {
            val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
            extractor.fetchPage()
            val subtitles = extractor.subtitlesDefault
            if (subtitles.isNullOrEmpty()) return null

            // Prefer Turkish -> English -> first available subtitle track
            val chosen = subtitles.firstOrNull { it.languageTag.startsWith("tr", ignoreCase = true) && !it.isAutoGenerated }
                ?: subtitles.firstOrNull { it.languageTag.startsWith("tr", ignoreCase = true) }
                ?: subtitles.firstOrNull { it.languageTag.startsWith("en", ignoreCase = true) && !it.isAutoGenerated }
                ?: subtitles.firstOrNull { it.languageTag.startsWith("en", ignoreCase = true) }
                ?: subtitles.firstOrNull()
                ?: return null

            val subUrl = chosen.content ?: return null
            val request = Request.Builder()
                .url(subUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val content = response.body?.string() ?: return null
                    val parsedLines = parseTimedSubtitles(content)
                    if (parsedLines.isNotEmpty()) {
                        return LyricsData(
                            isSynced = true,
                            lines = parsedLines,
                            plainText = parsedLines.joinToString("\n") { it.text }
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "YouTube subtitles fetch failed: ${e.message}")
        }
        return null
    }

    companion object {
        private const val TAG = "LyricsRepository"
        private const val USER_AGENT = "NKMuzik-AndroidApp/2.1 (https://github.com/ndrkykc/NKMuzik)"

        const val SOURCE_AUTO = "auto"
        const val SOURCE_LRCLIB = "lrclib"
        const val SOURCE_LYRICS_OVH = "lyrics_ovh"
        const val SOURCE_YOUTUBE_CC = "youtube_cc"

        internal fun normalizeSource(source: String): String {
            return when (source.trim().lowercase(Locale.ROOT)) {
                SOURCE_LRCLIB -> SOURCE_LRCLIB
                SOURCE_LYRICS_OVH, "lyricsovh" -> SOURCE_LYRICS_OVH
                SOURCE_YOUTUBE_CC, "youtube" -> SOURCE_YOUTUBE_CC
                else -> SOURCE_AUTO
            }
        }

        internal fun hasValidLyricsContent(data: LyricsData): Boolean {
            return data.lines.isNotEmpty() || data.plainText.isNotBlank()
        }

        internal fun buildCacheKey(source: String, title: String, artist: String, videoId: String?): String {
            val raw = "${source.lowercase(Locale.ROOT)}|${title.lowercase(Locale.ROOT).trim()}|${artist.lowercase(Locale.ROOT).trim()}|${videoId?.trim().orEmpty()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        internal fun readLocalLrcFile(audioFilePath: String): LyricsData? {
            return try {
                val cleanPath = audioFilePath.removePrefix("file://")
                val audioFile = File(cleanPath)
                if (!audioFile.exists()) return null
                val lrcFile = File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc")
                if (!lrcFile.exists() || !lrcFile.canRead()) return null

                val content = lrcFile.readText(Charsets.UTF_8)
                val parsed = parseLrc(content)
                if (parsed.isNotEmpty()) {
                    LyricsData(
                        isSynced = true,
                        lines = parsed,
                        plainText = parsed.joinToString("\n") { it.text }
                    )
                } else if (content.isNotBlank()) {
                    LyricsData(
                        isSynced = false,
                        lines = content.lines().filter { it.isNotBlank() }.map { LrcLine(0L, it.trim()) },
                        plainText = content.trim()
                    )
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

        internal fun writeCacheToDir(dir: File, cacheKey: String, data: LyricsData) {
            if (!hasValidLyricsContent(data)) return
            try {
                if (!dir.exists()) dir.mkdirs()
                val json = JSONObject().apply {
                    put("isSynced", data.isSynced)
                    put("plainText", data.plainText)
                    val linesArr = JSONArray()
                    for (line in data.lines) {
                        linesArr.put(
                            JSONObject().apply {
                                put("t", line.timestampMs)
                                put("x", line.text)
                            }
                        )
                    }
                    put("lines", linesArr)
                }
                File(dir, "$cacheKey.json").writeText(json.toString(), Charsets.UTF_8)
            } catch (_: Exception) {
                // Cache failures must never break lyrics display
            }
        }

        internal fun readCacheFromDir(dir: File, cacheKey: String): LyricsData? {
            return try {
                val file = File(dir, "$cacheKey.json")
                if (!file.exists() || file.length() <= 0L) return null
                val json = JSONObject(file.readText(Charsets.UTF_8))
                val isSynced = json.optBoolean("isSynced", false)
                val plainText = json.optString("plainText", "")
                val linesArr = json.optJSONArray("lines") ?: JSONArray()
                val lines = mutableListOf<LrcLine>()
                for (i in 0 until linesArr.length()) {
                    val obj = linesArr.optJSONObject(i) ?: continue
                    lines.add(LrcLine(timestampMs = obj.optLong("t", 0L), text = obj.optString("x", "")))
                }
                val result = LyricsData(isSynced = isSynced, lines = lines, plainText = plainText)
                if (hasValidLyricsContent(result)) result else null
            } catch (_: Exception) {
                null
            }
        }

        internal fun processLyricsResponse(syncedLrc: String, plainLrc: String): LyricsData? {
            if (syncedLrc.isNotBlank()) {
                val parsedLines = parseLrc(syncedLrc)
                if (parsedLines.isNotEmpty()) {
                    return LyricsData(
                        isSynced = true,
                        lines = parsedLines,
                        plainText = plainLrc.ifBlank { parsedLines.joinToString("\n") { it.text } }
                    )
                }
            }

            if (plainLrc.isNotBlank()) {
                val staticLines = plainLrc.lines().map { LrcLine(0L, it) }
                return LyricsData(
                    isSynced = false,
                    lines = staticLines,
                    plainText = plainLrc
                )
            }

            return null
        }

        internal fun parseLrc(lrcContent: String): List<LrcLine> {
            val result = mutableListOf<LrcLine>()
            val lines = lrcContent.lines()

            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isBlank()) continue

                if (trimmed.startsWith("[ar:", ignoreCase = true) ||
                    trimmed.startsWith("[ti:", ignoreCase = true) ||
                    trimmed.startsWith("[al:", ignoreCase = true) ||
                    trimmed.startsWith("[by:", ignoreCase = true) ||
                    trimmed.startsWith("[offset:", ignoreCase = true) ||
                    trimmed.startsWith("[length:", ignoreCase = true)
                ) {
                    continue
                }

                val tagMatcher = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[\\.:](\\d{1,3}))?\\]").matcher(trimmed)
                val timestamps = mutableListOf<Long>()
                var lastTagEnd = 0
                while (tagMatcher.find()) {
                    val min = tagMatcher.group(1)?.toLongOrNull() ?: 0L
                    val sec = tagMatcher.group(2)?.toLongOrNull() ?: 0L
                    val fracStr = tagMatcher.group(3) ?: "0"
                    val frac = fracStr.toLongOrNull() ?: 0L
                    val fracMs = when (fracStr.length) {
                        1 -> frac * 100
                        2 -> frac * 10
                        3 -> frac
                        else -> 0L
                    }
                    val timestampMs = (min * 60 + sec) * 1000 + fracMs
                    timestamps.add(timestampMs)
                    lastTagEnd = tagMatcher.end()
                }

                if (timestamps.isNotEmpty()) {
                    val text = trimmed.substring(lastTagEnd).trim()
                    if (text.isNotBlank()) {
                        for (ts in timestamps) {
                            result.add(LrcLine(timestampMs = ts, text = text))
                        }
                    }
                }
            }

            return result.sortedBy { it.timestampMs }
        }

        /**
         * Parses WebVTT, SRT, or YouTube TTML/XML timed subtitles into synchronized LrcLine entries.
         */
        internal fun parseTimedSubtitles(content: String): List<LrcLine> {
            if (content.isBlank()) return emptyList()
            val trimmed = content.trim()

            // 1. YouTube XML / TTML (<text start="12.34" ...>...</text> or <p t="12340" ...>...</p>)
            if (trimmed.startsWith("<")) {
                val xmlResults = mutableListOf<LrcLine>()
                val textTagPattern = Pattern.compile("<text[^>]*start=\"([0-9.]+)\"[^>]*>(.*?)</text>", Pattern.DOTALL)
                val textMatcher = textTagPattern.matcher(trimmed)
                while (textMatcher.find()) {
                    val startSec = textMatcher.group(1)?.toDoubleOrNull() ?: continue
                    val rawText = cleanSubtitleText(textMatcher.group(2).orEmpty())
                    if (rawText.isNotBlank()) {
                        xmlResults.add(LrcLine((startSec * 1000).toLong(), rawText))
                    }
                }
                if (xmlResults.isNotEmpty()) return xmlResults.sortedBy { it.timestampMs }

                val pTagPattern = Pattern.compile("<p[^>]*t=\"(\\d+)\"[^>]*>(.*?)</p>", Pattern.DOTALL)
                val pMatcher = pTagPattern.matcher(trimmed)
                while (pMatcher.find()) {
                    val startMs = pMatcher.group(1)?.toLongOrNull() ?: continue
                    val rawText = cleanSubtitleText(pMatcher.group(2).orEmpty())
                    if (rawText.isNotBlank()) {
                        xmlResults.add(LrcLine(startMs, rawText))
                    }
                }
                if (xmlResults.isNotEmpty()) return xmlResults.sortedBy { it.timestampMs }
            }

            // 2. WebVTT / SRT cue format: 00:01:23.450 --> 00:01:26.000 (or 01:23.450 --> ...)
            val cuePattern = Pattern.compile("(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[\\.,](\\d{3})\\s*-->\\s*.*")
            val result = mutableListOf<LrcLine>()
            val lines = trimmed.lines()
            var i = 0
            while (i < lines.size) {
                val line = lines[i].trim()
                val matcher = cuePattern.matcher(line)
                if (matcher.matches()) {
                    val hours = matcher.group(1)?.toLongOrNull() ?: 0L
                    val mins = matcher.group(2)?.toLongOrNull() ?: 0L
                    val secs = matcher.group(3)?.toLongOrNull() ?: 0L
                    val ms = matcher.group(4)?.toLongOrNull() ?: 0L
                    val startMs = ((hours * 3600 + mins * 60 + secs) * 1000) + ms

                    val textBuilder = StringBuilder()
                    i++
                    while (i < lines.size && lines[i].isNotBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append(" ")
                        textBuilder.append(lines[i].trim())
                        i++
                    }
                    val cleaned = cleanSubtitleText(textBuilder.toString())
                    if (cleaned.isNotBlank()) {
                        result.add(LrcLine(startMs, cleaned))
                    }
                }
                i++
            }
            return result.sortedBy { it.timestampMs }
        }

        private fun cleanSubtitleText(raw: String): String {
            return raw
                .replace(Regex("<[^>]+>"), "")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("\n", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        internal fun cleanSearchTerm(term: String): String {
            return term
                .replace(Regex("(?i)\\(official.*?\\)"), "")
                .replace(Regex("(?i)\\[official.*?\\]"), "")
                .replace(Regex("(?i)\\(lyric.*?\\)"), "")
                .replace(Regex("(?i)\\[lyric.*?\\]"), "")
                .replace(Regex("(?i)\\(audio\\)"), "")
                .replace(Regex("(?i)ft\\..*"), "")
                .replace(Regex("(?i)feat\\..*"), "")
                .replace(Regex("(?i)video"), "")
                .replace(Regex("(?i)klip"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}
