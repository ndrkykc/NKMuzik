package com.nkapps.nkmuzik.data.repository

import android.util.Log
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.MixDetailData
import com.nkapps.nkmuzik.ui.search.YouTubeMixSection
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class ArtistHeroCardData(
    val artistId: Long,
    val name: String,
    val imageUrl: String,
    val albumCount: Int,
    val totalTrackCount: Int = 0,
    val latestAlbumTitle: String? = null,
    val latestAlbumId: String? = null
)

@Singleton
class InnerTubeRepository @Inject constructor(
    private val onlineSearchRepository: OnlineSearchRepository,
    baseOkHttpClient: OkHttpClient
) {
    private val client = baseOkHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private fun executeForBody(request: Request): String? {
        return client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string() ?: ""
            if (response.isSuccessful && responseBody.isNotBlank()) responseBody else null
        }
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun buildClientContext(): JSONObject {
        val clientObj = JSONObject()
        clientObj.put("clientName", "WEB_REMIX")
        clientObj.put("clientVersion", "1.20241028.01.00")
        clientObj.put("hl", "tr")
        clientObj.put("gl", "TR")

        val contextObj = JSONObject()
        contextObj.put("client", clientObj)
        return contextObj
    }

    private suspend fun postInnerTubeRequest(endpoint: String, payload: JSONObject): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val url = "https://music.youtube.com/youtubei/v1/$endpoint?alt=json"
            val body = payload.toString().toRequestBody(jsonMediaType)

            val request = Request.Builder()
                .url(url)
                .post(body)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                .addHeader("X-YouTube-Client-Name", "67")
                .addHeader("X-YouTube-Client-Version", "1.20241028.01.00")
                .addHeader("Referer", "https://music.youtube.com/")
                .build()

            val responseBody = executeForBody(request)
            if (responseBody != null) {
                return@withContext JSONObject(responseBody)
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "Request to $endpoint failed: ${e.message}")
        }
        return@withContext null
    }

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]+")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        /**
         * Normalizes artist/category names with Turkish-safe folding and diacritic stripping
         * so "İbrahim Tatlıses" matches "Ibrahim Tatlises" and "CEZA" matches "Ceza".
         */
        fun normalizeArtistKey(text: String): String {
            if (text.isBlank()) return ""
            val turkishFolded = text
                .replace('İ', 'i')
                .replace('I', 'i')
                .replace('ı', 'i')
                .replace('Ş', 's')
                .replace('ş', 's')
                .replace('Ğ', 'g')
                .replace('ğ', 'g')
                .replace('Ü', 'u')
                .replace('ü', 'u')
                .replace('Ö', 'o')
                .replace('ö', 'o')
                .replace('Ç', 'c')
                .replace('ç', 'c')
                .lowercase(Locale.ROOT)
            val decomposed = Normalizer.normalize(turkishFolded, Normalizer.Form.NFD)
            val stripped = DIACRITICS_REGEX.replace(decomposed, "")
            return MULTI_SPACE_REGEX.replace(NON_ALNUM_REGEX.replace(stripped, " "), " ").trim()
        }

        /**
         * Returns true when [candidate] reliably represents [target] artist.
         * Handles Turkish diacritics, minor spacing/punctuation differences, and rejects
         * false substring collisions like "Tarkan" matching "Tarkana" or short unrelated tokens.
         */
        fun isArtistNameMatch(candidate: String, target: String): Boolean {
            if (com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel(candidate) ||
                com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel(target)
            ) {
                return false
            }
            val cand = normalizeArtistKey(candidate)
            val targ = normalizeArtistKey(target)
            if (cand.isBlank() || targ.isBlank()) return false
            if (cand == targ) return true

            val candCompact = cand.replace(" ", "")
            val targCompact = targ.replace(" ", "")
            if (candCompact == targCompact) return true

            val candWords = cand.split(" ").filter { it.isNotBlank() }
            val targWords = targ.split(" ").filter { it.isNotBlank() }

            // Multi-word target: require all significant words of the shorter side to appear as whole words
            if (candWords.size >= 2 || targWords.size >= 2) {
                val shorter = if (candWords.size <= targWords.size) candWords else targWords
                val longer = if (candWords.size <= targWords.size) targWords else candWords
                if (shorter.size >= 2 && shorter.all { it in longer }) return true
                // e.g. "Tarkan" vs "Tarkan Tevetoglu" -> allow only 2-word expansion, never 3+ word list titles
                if (shorter.size == 1 && longer.size == 2 && shorter[0].length >= 4 && longer.firstOrNull() == shorter[0]) {
                    return true
                }
            }
            return false
        }

        private val EXACT_GENRE_OR_MOOD_WORDS = setOf(
            // Turkish & English Genres
            "turku", "turkuler", "geleneksel", "arabesk", "arabesque", "fantezi",
            "pop", "rock", "rap", "hip hop", "hiphop", "caz", "jazz", "blues",
            "klasik", "classical", "klasik muzik", "tasavvuf", "nostalji", "yabanci",
            "akustik", "indie", "alternatif", "elektronik", "electronic", "trap",
            "metal", "afrika", "african", "aile", "family", "arapca", "arabic",
            "folk traditional", "folk", "traditional", "rap hip hop", "jazz blues",
            // Turkish & English Moods & Moments
            "spor", "antrenman", "egzersiz", "workout",
            "enerjik", "enerji patlamasi", "energy boost",
            "gaming", "gevseme", "rahatlama", "relaxation",
            "hanukkah", "havam yerinde", "keyifli", "feel good",
            "huzunlu", "sad", "ise gidip gelme", "commute",
            "odaklanma", "konsantrasyon", "focus",
            "parti", "party", "romantik", "romance",
            "uyku", "sleep",
            // Charts & Eras
            "yeni cikanlar", "new releases", "top 100", "trend", "trendler", "90 lar", "90lar"
        )

        /**
         * Detects genre/mood/chart categories using whole-word boundaries so artist names
         * like "Serap", "Iggy Pop", or "A$AP Rocky" are never misclassified as genres.
         */
        fun isGenreOrMoodQuery(name: String): Boolean {
            val normalized = normalizeArtistKey(name)
            if (normalized.isBlank()) return false
            if (normalized in EXACT_GENRE_OR_MOOD_WORDS) return true
            if (normalized.contains(" ve ") ||
                normalized.startsWith("turkce ") ||
                normalized.startsWith("yeni cikanlar") ||
                normalized.startsWith("top 100")
            ) return true
            val words = normalized.split(" ").filter { it.isNotBlank() }
            if (words.size >= 2 && words.all { it in EXACT_GENRE_OR_MOOD_WORDS || it == "muzik" || it == "muzigi" || it == "sarkilari" || it == "hit" || it == "hitleri" }) {
                return true
            }
            return false
        }
    }

    private fun isGenreOrMoodQuery(name: String): Boolean = InnerTubeRepository.isGenreOrMoodQuery(name)

    private fun getCleanGenreQuery(name: String): String {
        val q = name.lowercase().trim()
        return when {
            q.contains("yeni çıkanlar") -> "Yeni Çıkanlar"
            q.contains("top 100") || q.contains("trend") -> "Top 100"
            q.contains("türkü") || q.contains("geleneksel") -> "Türk Halk Müziği Türkü"
            q.contains("arabesk") -> "Arabesk Fantezi"
            q.contains("pop") -> "Türkçe Pop"
            q.contains("rock") -> "Türkçe Rock"
            q.contains("rap") || q.contains("hip-hop") -> "Türkçe Rap"
            q.contains("klasik") -> "Klasik Müzik"
            q.contains("caz") || q.contains("jazz") -> "Türkçe Caz"
            q.contains("spor") || q.contains("antrenman") -> "Antrenman Spor"
            q.contains("odaklanma") -> "Odaklanma"
            q.contains("uyku") -> "Uyku"
            else -> name
        }
    }

    suspend fun fetchOfficialAlbumsViaInnerTube(
        categoryName: String,
        resolvedArtistId: Long? = null,
        resolvedArtistName: String? = null
    ): List<YouTubeMixSection> = withContext(Dispatchers.IO) {
        if (categoryName.isBlank()) return@withContext emptyList()

        val isGenreOrMood = isGenreOrMoodQuery(categoryName)

        // 1. Primary for Specific Artists: Deezer Official API (use canonical resolvedArtistId directly when available)
        if (!isGenreOrMood) {
            if (resolvedArtistId != null && resolvedArtistId != 0L) {
                try {
                    val directAlbums = fetchDeezerAlbumsByArtistId(
                        artistId = resolvedArtistId,
                        parsedArtistName = resolvedArtistName?.ifBlank { categoryName } ?: categoryName
                    )
                    if (directAlbums.isNotEmpty()) return@withContext directAlbums
                } catch (e: Exception) {
                    Log.e("InnerTube", "Direct Deezer artistId album fetch failed: ${e.message}")
                }
            }
            try {
                val deezerAlbums = fetchDeezerOfficialAlbums(resolvedArtistName?.ifBlank { categoryName } ?: categoryName)
                if (deezerAlbums.isNotEmpty()) return@withContext deezerAlbums
            } catch (e: Exception) {
                Log.e("InnerTube", "Deezer album fetch failed: ${e.message}")
            }
        }

        // 2. Direct Primary for Genres / Moods & Fallback for Artists: YouTube Music InnerTube Official Album Search
        val cleanGenre = getCleanGenreQuery(categoryName)
        val queries = if (isGenreOrMood) {
            listOf("$cleanGenre albümleri", "$categoryName albümleri", "$cleanGenre official album", categoryName)
        } else {
            listOf("$categoryName albümleri", "$categoryName official album", categoryName)
        }

        val albumSections = mutableListOf<YouTubeMixSection>()

        for (query in queries) {
            try {
                val payload = JSONObject().apply {
                    put("context", buildClientContext())
                    put("query", query)
                    put("params", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D") // Music Albums Filter
                }

                val json = postInnerTubeRequest("search", payload) ?: continue
                val contents = extractContentsArray(json) ?: continue

                for (i in 0 until contents.length()) {
                    val shelfObj = contents.optJSONObject(i) ?: continue
                    val shelf = shelfObj.optJSONObject("musicShelfRenderer")
                        ?: shelfObj.optJSONObject("musicCarouselShelfRenderer")
                        ?: shelfObj.optJSONObject("gridRenderer")
                        ?: shelfObj.optJSONObject("itemSectionRenderer")
                    val items = shelf?.optJSONArray("contents") ?: shelf?.optJSONArray("items") ?: continue

                    for (j in 0 until items.length()) {
                        val rawItem = items.optJSONObject(j) ?: continue
                        val itemObj = rawItem.optJSONObject("musicTwoRowItemRenderer")
                            ?: rawItem.optJSONObject("musicResponsiveListItemRenderer")
                            ?: rawItem

                        val title = extractText(itemObj.optJSONObject("title"))
                        val subtitle = extractText(itemObj.optJSONObject("subtitle"))
                        val browseId = extractBrowseIdFromItem(itemObj)
                        val thumbUrl = extractThumbnailFromItem(itemObj)

                        val isCompilationTitle = !isGenreOrMood &&
                                com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel(title)

                        // STRICTLY reject 3rd party user playlists (PL / VLPL) and compilation mixes on artist pages
                        val isOfficialRelease = (browseId.startsWith("MPREb_") || 
                                                browseId.startsWith("OLAK5uy_") ||
                                                browseId.startsWith("VLOLAK5uy_")) &&
                                                !browseId.startsWith("PL") && 
                                                !browseId.startsWith("VLPL") &&
                                                !subtitle.contains("Çalma Listesi", ignoreCase = true) &&
                                                !subtitle.contains("Playlist", ignoreCase = true) &&
                                                !isCompilationTitle

                        if (title.isNotBlank() && browseId.isNotBlank() && isOfficialRelease) {
                            val cleanBrowseId = if (browseId.startsWith("VLOLAK5uy_")) {
                                browseId.removePrefix("VL")
                            } else {
                                browseId
                            }

                            val cleanSubtitle = if (subtitle.isNotBlank() && !subtitle.contains("Çalma Listesi", ignoreCase = true)) {
                                if (!subtitle.contains("Albüm", ignoreCase = true) && !subtitle.contains("Single", ignoreCase = true) && !subtitle.contains("EP", ignoreCase = true)) {
                                    "Albüm • $subtitle"
                                } else {
                                    subtitle
                                }
                            } else {
                                "Albüm • $categoryName"
                            }

                            albumSections.add(
                                YouTubeMixSection(
                                    id = "ytm_alb_$cleanBrowseId",
                                    title = title,
                                    subtitle = cleanSubtitle,
                                    thumbnailUrl = thumbUrl,
                                    seedTrack = OnlineSearchResultDto(
                                        videoId = cleanBrowseId,
                                        title = title,
                                        uploaderName = categoryName,
                                        durationString = "",
                                        thumbnailUrl = thumbUrl,
                                        url = "https://www.youtube.com/playlist?list=$cleanBrowseId"
                                    ),
                                    tracks = emptyList()
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("InnerTube", "fetchOfficialAlbumsViaInnerTube sub-query failed: ${e.message}")
            }
            if (albumSections.size >= 8) break
        }

        if (albumSections.isNotEmpty()) {
            return@withContext albumSections.distinctBy { it.title.lowercase().trim() }.take(20)
        }

        // 3. Final Fallback to NewPipe Extractor
        try {
            val fallbackAlbums = onlineSearchRepository.fetchOfficialArtistAlbums(categoryName)
            if (fallbackAlbums.isNotEmpty()) return@withContext fallbackAlbums
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchOfficialAlbumsViaInnerTube fallback failed: ${e.message}")
        }

        return@withContext emptyList()
    }

    private suspend fun fetchDeezerOfficialAlbums(artistName: String): List<YouTubeMixSection> = withContext(Dispatchers.IO) {
        val albumSections = mutableListOf<YouTubeMixSection>()
        val isGenre = isGenreOrMoodQuery(artistName)
        try {
            // 1. Try Artist Albums ONLY if it's an artist (not a broad genre/mood query)
            if (!isGenre) {
                val searchUrl = "https://api.deezer.com/search/artist?q=${java.net.URLEncoder.encode(artistName, "UTF-8")}&limit=15"
                val request = Request.Builder().url(searchUrl).get().build()
                val responseBody = executeForBody(request)
                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val dataArray = json.optJSONArray("data")
                    if (dataArray != null && dataArray.length() > 0) {
                        val normTarget = normalizeArtistKey(artistName)
                        var exactMatch: JSONObject? = null
                        var bestFuzzyMatch: JSONObject? = null
                        var bestFuzzyFans = -1

                        for (i in 0 until dataArray.length()) {
                            val cand = dataArray.optJSONObject(i) ?: continue
                            val candName = cand.optString("name", "")
                            if (candName.isBlank()) continue
                            val normCand = normalizeArtistKey(candName)
                            val fans = cand.optInt("nb_fan", 0)
                            if (normCand == normTarget) {
                                if (exactMatch == null || fans > exactMatch.optInt("nb_fan", 0)) {
                                    exactMatch = cand
                                }
                            } else if (isArtistNameMatch(candName, artistName) && fans > bestFuzzyFans) {
                                bestFuzzyMatch = cand
                                bestFuzzyFans = fans
                            }
                        }

                        val artistObj = exactMatch ?: bestFuzzyMatch
                        val artistId = artistObj?.optLong("id", 0L) ?: 0L
                        val parsedArtistName = artistObj?.optString("name", "") ?: ""

                        if (artistId != 0L && parsedArtistName.isNotBlank()) {
                            albumSections.addAll(fetchDeezerAlbumsByArtistId(artistId, parsedArtistName))
                        }
                    }
                }
            }

            // 2. Genre / Mood Album Search (ONLY for genre/mood queries, OR strict artist-matched fallback when artist albums are completely empty)
            if (isGenre || albumSections.isEmpty()) {
                val cleanQuery = if (isGenre) getCleanGenreQuery(artistName) else artistName
                val genreAlbumSearchUrl = "https://api.deezer.com/search/album?q=${java.net.URLEncoder.encode(cleanQuery, "UTF-8")}&limit=50"
                val genreReq = Request.Builder().url(genreAlbumSearchUrl).get().build()
                val genreBody = executeForBody(genreReq)
                if (genreBody != null) {
                    val genreJson = JSONObject(genreBody)
                    val genreArray = genreJson.optJSONArray("data")
                    if (genreArray != null) {
                        for (i in 0 until genreArray.length()) {
                            val albumObj = genreArray.optJSONObject(i) ?: continue
                            val albumId = albumObj.optLong("id", 0L)
                            val title = albumObj.optString("title", "")
                            val coverUrl = albumObj.optString("cover_xl", "").ifBlank { albumObj.optString("cover_big", "") }
                            val artistObj = albumObj.optJSONObject("artist")
                            val parsedArtistName = artistObj?.optString("name", "") ?: ""
                            val rawRecordType = albumObj.optString("record_type", "album").lowercase()

                            // For specific artists, strictly require the album's artist to match the requested artist!
                            if (!isGenre && !isArtistNameMatch(parsedArtistName, artistName)) {
                                continue
                            }

                            // Reject classical composers if query is Folk/Arabesk/Pop/Rock/Rap/Mood!
                            val isFolkOrTurkishGenre = cleanQuery.contains("Türk") || cleanQuery.contains("Türkü") || cleanQuery.contains("Arabesk")
                            val isClassicalArtist = parsedArtistName.contains("Beethoven", ignoreCase = true) ||
                                    parsedArtistName.contains("Mozart", ignoreCase = true) ||
                                    parsedArtistName.contains("Bach", ignoreCase = true) ||
                                    parsedArtistName.contains("Chopin", ignoreCase = true) ||
                                    parsedArtistName.contains("Vivaldi", ignoreCase = true)

                            if (isFolkOrTurkishGenre && isClassicalArtist) {
                                continue
                            }

                            val recordTypeLabel = when (rawRecordType) {
                                "single" -> "Single"
                                "ep" -> "EP"
                                "compile" -> "Derleme"
                                else -> "Albüm"
                            }

                            if (title.isNotBlank() && albumId != 0L) {
                                val displayArtist = parsedArtistName.ifBlank { artistName }
                                val subtitle = "$recordTypeLabel • $displayArtist"
                                albumSections.add(
                                    YouTubeMixSection(
                                        id = "deezer_alb_$albumId",
                                        title = title,
                                        subtitle = subtitle,
                                        thumbnailUrl = coverUrl,
                                        seedTrack = OnlineSearchResultDto(
                                            videoId = "deezer_alb_$albumId",
                                            title = title,
                                            uploaderName = displayArtist,
                                            durationString = "",
                                            thumbnailUrl = coverUrl,
                                            url = "https://www.deezer.com/album/$albumId"
                                        ),
                                        tracks = emptyList()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchDeezerOfficialAlbums failed: ${e.message}")
        }
        return@withContext albumSections.distinctBy { it.title.lowercase(Locale.ROOT).trim() }
    }

    private suspend fun fetchDeezerAlbumsByArtistId(artistId: Long, parsedArtistName: String): List<YouTubeMixSection> = withContext(Dispatchers.IO) {
        val result = mutableListOf<YouTubeMixSection>()
        try {
            val albumsUrl = "https://api.deezer.com/artist/$artistId/albums?limit=100"
            val albumsReq = Request.Builder().url(albumsUrl).get().build()
            val albumsBody = executeForBody(albumsReq) ?: return@withContext emptyList()
            val albumsJson = JSONObject(albumsBody)
            val albumsArray = albumsJson.optJSONArray("data") ?: return@withContext emptyList()
            for (i in 0 until albumsArray.length()) {
                val albumObj = albumsArray.optJSONObject(i) ?: continue
                val albumId = albumObj.optLong("id", 0L)
                val title = albumObj.optString("title", "")
                val coverUrl = albumObj.optString("cover_xl", "").ifBlank { albumObj.optString("cover_big", "") }
                val releaseDate = albumObj.optString("release_date", "")
                val rawRecordType = albumObj.optString("record_type", "album").lowercase(Locale.ROOT)

                val recordTypeLabel = when (rawRecordType) {
                    "single" -> "Single"
                    "ep" -> "EP"
                    "compile" -> "Derleme"
                    else -> "Albüm"
                }

                if (title.isNotBlank() && albumId != 0L) {
                    val year = if (releaseDate.length >= 4) releaseDate.substring(0, 4) else ""
                    val subtitle = if (year.isNotBlank()) "$recordTypeLabel • $year" else "$recordTypeLabel • $parsedArtistName"
                    result.add(
                        YouTubeMixSection(
                            id = "deezer_alb_$albumId",
                            title = title,
                            subtitle = subtitle,
                            thumbnailUrl = coverUrl,
                            seedTrack = OnlineSearchResultDto(
                                videoId = "deezer_alb_$albumId",
                                title = title,
                                uploaderName = parsedArtistName,
                                durationString = "",
                                thumbnailUrl = coverUrl,
                                url = "https://www.deezer.com/album/$albumId"
                            ),
                            tracks = emptyList()
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchDeezerAlbumsByArtistId failed for $artistId: ${e.message}")
        }
        return@withContext result.distinctBy { it.title.lowercase(Locale.ROOT).trim() }
    }

    private suspend fun fetchDeezerAlbumTracks(
        albumIdStr: String,
        artistName: String,
        albumTitle: String,
        coverUrl: String
    ): List<OnlineSearchResultDto> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<OnlineSearchResultDto>()
        try {
            val albumId = albumIdStr.removePrefix("deezer_alb_").trim()
            val url = "https://api.deezer.com/album/$albumId/tracks"
            val req = Request.Builder().url(url).get().build()
            val body = executeForBody(req)
            if (body != null) {
                val json = JSONObject(body)
                val data = json.optJSONArray("data")
                if (data != null) {
                    for (i in 0 until data.length()) {
                        val trackObj = data.optJSONObject(i) ?: continue
                        val title = trackObj.optString("title", "")
                        val durationSec = trackObj.optInt("duration", 0)
                        val artistObj = trackObj.optJSONObject("artist")
                        val trackArtist = artistObj?.optString("name", "") ?: artistName
                        val durationStr = if (durationSec > 0) String.format(java.util.Locale.US, "%d:%02d", durationSec / 60, durationSec % 60) else ""

                        if (title.isNotBlank()) {
                            val trackArtistClean = if (trackArtist.isNotBlank()) trackArtist else artistName
                            val encodedVideoId = "dz_tr_${albumId}_${i}===${trackArtistClean}===${title}"
                            tracks.add(
                                OnlineSearchResultDto(
                                    videoId = encodedVideoId,
                                    title = title,
                                    uploaderName = trackArtistClean,
                                    durationString = durationStr,
                                    thumbnailUrl = coverUrl,
                                    url = "",
                                    description = albumTitle
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchDeezerAlbumTracks failed: ${e.message}")
        }
        return@withContext tracks
    }

    suspend fun fetchDeezerTrackAlbum(artistName: String, trackTitle: String): MixDetailData? = withContext(Dispatchers.IO) {
        try {
            val queryStr = "$artistName $trackTitle".trim()
            val searchUrl = "https://api.deezer.com/search?q=${java.net.URLEncoder.encode(queryStr, "UTF-8")}"
            val req = Request.Builder().url(searchUrl).get().build()
            val body = executeForBody(req) ?: return@withContext null

            val json = JSONObject(body)
            val dataArray = json.optJSONArray("data") ?: return@withContext null
            if (dataArray.length() == 0) return@withContext null

            // Prefer full studio album over single if available in search results
            var bestAlbumObj: JSONObject? = null
            for (i in 0 until dataArray.length()) {
                val trackObj = dataArray.optJSONObject(i) ?: continue
                val albumObj = trackObj.optJSONObject("album") ?: continue
                val recordType = albumObj.optString("record_type", "").lowercase()
                if (recordType == "album") {
                    bestAlbumObj = albumObj
                    break
                } else if (bestAlbumObj == null) {
                    bestAlbumObj = albumObj
                }
            }

            val albumObj = bestAlbumObj ?: dataArray.optJSONObject(0)?.optJSONObject("album") ?: return@withContext null
            val albumId = albumObj.optLong("id", 0L)
            val albumTitle = albumObj.optString("title", "")
            val coverUrl = albumObj.optString("cover_xl", "").ifBlank { albumObj.optString("cover_big", "") }

            if (albumId != 0L && albumTitle.isNotBlank()) {
                val albumTracks = fetchDeezerAlbumTracks("deezer_alb_$albumId", artistName, albumTitle, coverUrl)
                if (albumTracks.isNotEmpty()) {
                    return@withContext MixDetailData(
                        title = albumTitle,
                        subtitle = "Albüm • ${albumTracks.size} şarkı",
                        thumbnailUrl = coverUrl,
                        seedTrack = albumTracks.firstOrNull { it.title.contains(trackTitle, ignoreCase = true) } ?: albumTracks.first(),
                        tracks = albumTracks
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchDeezerTrackAlbum failed: ${e.message}")
        }
        return@withContext null
    }

    suspend fun fetchDeezerArtistHeroCard(query: String, dominantArtistName: String? = null): ArtistHeroCardData? = withContext(Dispatchers.IO) {
        if (query.isBlank() && dominantArtistName.isNullOrBlank()) return@withContext null
        if (dominantArtistName.isNullOrBlank() && com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel(query)) {
            return@withContext null
        }
        val cleanQueries = mutableListOf<String>()

        // 1. Priority: Dominant Artist Name from search results consensus
        if (!dominantArtistName.isNullOrBlank()) {
            val cleanDom = dominantArtistName.replace("VEVO", "", ignoreCase = true)
                .replace("Official", "", ignoreCase = true).trim()
            if (cleanDom.isNotBlank()) {
                cleanQueries.add(cleanDom)
            }
        }

        val raw = query.trim()
        if (raw.isNotBlank() && !cleanQueries.contains(raw)) {
            cleanQueries.add(raw)
        }

        if (raw.contains("-")) {
            val partBeforeHyphen = raw.substringBefore("-").trim()
            if (partBeforeHyphen.isNotBlank() && !cleanQueries.contains(partBeforeHyphen)) {
                cleanQueries.add(partBeforeHyphen)
            }
        }

        // N-Gram: First 2 words (e.g. "Yüzyüzeyken Konuşuruz")
        val words = raw.split(" ").map { it.trim() }.filter { it.isNotBlank() }
        if (words.size >= 2) {
            val firstTwoWords = words.take(2).joinToString(" ")
            if (firstTwoWords.length >= 4 && !cleanQueries.contains(firstTwoWords)) {
                cleanQueries.add(firstTwoWords)
            }
        }

        // Single word fallback (e.g. "Tarkan")
        val firstWord = words.firstOrNull() ?: ""
        if (firstWord.length >= 3 && !cleanQueries.contains(firstWord)) {
            cleanQueries.add(firstWord)
        }

        for (q in cleanQueries) {
            try {
                val searchUrl = "https://api.deezer.com/search/artist?q=${java.net.URLEncoder.encode(q, "UTF-8")}&limit=15"
                val req = Request.Builder().url(searchUrl).get().build()
                val body = executeForBody(req) ?: continue

                val json = JSONObject(body)
                val dataArray = json.optJSONArray("data") ?: continue
                if (dataArray.length() == 0) continue

                // Pick the most reliable artist match using normalized Turkish-safe comparison
                val normQ = normalizeArtistKey(q)
                var exactMatch: JSONObject? = null
                var bestFuzzyMatch: JSONObject? = null
                var bestFuzzyFans = -1

                for (i in 0 until dataArray.length()) {
                    val candidateObj = dataArray.optJSONObject(i) ?: continue
                    val candName = candidateObj.optString("name", "")
                    if (candName.isBlank()) continue
                    val normCand = normalizeArtistKey(candName)
                    val fans = candidateObj.optInt("nb_fan", 0)
                    if (normCand == normQ) {
                        if (exactMatch == null || fans > exactMatch.optInt("nb_fan", 0)) {
                            exactMatch = candidateObj
                        }
                    } else if (isArtistNameMatch(candName, q) && fans > bestFuzzyFans) {
                        bestFuzzyMatch = candidateObj
                        bestFuzzyFans = fans
                    }
                }

                val artistObj = exactMatch ?: bestFuzzyMatch ?: continue
                val artistId = artistObj.optLong("id", 0L)
                val name = artistObj.optString("name", "")
                val pictureUrl = artistObj.optString("picture_xl", "").ifBlank {
                    artistObj.optString("picture_big", "").ifBlank { artistObj.optString("picture_medium", "") }
                }
                val nbAlbums = artistObj.optInt("nb_album", 0)

                // Always verify relevance even when dominantArtistName was supplied (prevents unfiltered search noise)
                val isRelevant = isArtistNameMatch(name, q) ||
                        (raw.isNotBlank() && isArtistNameMatch(name, raw)) ||
                        (!dominantArtistName.isNullOrBlank() && isArtistNameMatch(name, dominantArtistName))

                if (artistId != 0L && name.isNotBlank() && isRelevant) {
                    var latestAlbumTitle: String? = null
                    var latestAlbumId: String? = null
                    var totalTrackSum = 0
                    try {
                        val albumsUrl = "https://api.deezer.com/artist/$artistId/albums?limit=100"
                        val albumsReq = Request.Builder().url(albumsUrl).get().build()
                        val albumsBody = executeForBody(albumsReq)
                        if (albumsBody != null) {
                            val albJson = JSONObject(albumsBody)
                            val albData = albJson.optJSONArray("data")
                            if (albData != null && albData.length() > 0) {
                                val firstAlb = albData.optJSONObject(0)
                                val titleStr = firstAlb?.optString("title", "") ?: ""
                                latestAlbumTitle = if (titleStr.isNotBlank()) titleStr else null
                                val albIdNum = firstAlb?.optLong("id", 0L) ?: 0L
                                latestAlbumId = if (albIdNum != 0L) "deezer_alb_$albIdNum" else null

                                for (i in 0 until albData.length()) {
                                    val albObj = albData.optJSONObject(i) ?: continue
                                    totalTrackSum += albObj.optInt("nb_tracks", 0)
                                }
                            }
                        }
                    } catch (_: Exception) {}

                    return@withContext ArtistHeroCardData(
                        artistId = artistId,
                        name = name,
                        imageUrl = pictureUrl,
                        albumCount = nbAlbums,
                        totalTrackCount = totalTrackSum,
                        latestAlbumTitle = latestAlbumTitle,
                        latestAlbumId = latestAlbumId
                    )
                }
            } catch (e: Exception) {
                Log.e("InnerTube", "fetchDeezerArtistHeroCard failed for $q: ${e.message}")
            }
        }
        return@withContext null
    }

    private fun extractContentsArray(json: JSONObject): JSONArray? {
        val contentsObj = json.optJSONObject("contents") ?: return null

        val tabbed = contentsObj.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")
        if (tabbed != null && tabbed.length() > 0) return tabbed

        val sectionList = contentsObj.optJSONObject("sectionListRenderer")?.optJSONArray("contents")
        if (sectionList != null && sectionList.length() > 0) return sectionList

        val itemSection = contentsObj.optJSONObject("itemSectionRenderer")?.optJSONArray("contents")
        if (itemSection != null && itemSection.length() > 0) return itemSection

        return null
    }

    private fun extractBrowseIdFromItem(itemObj: JSONObject): String {
        // 1. Direct navigationEndpoint
        val directBrowseId = itemObj.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId", "")
        if (!directBrowseId.isNullOrBlank()) return directBrowseId

        // 2. Title runs[0] navigationEndpoint
        val titleRuns = itemObj.optJSONObject("title")?.optJSONArray("runs")
        if (titleRuns != null && titleRuns.length() > 0) {
            val bId = titleRuns.optJSONObject(0)
                ?.optJSONObject("navigationEndpoint")
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId", "")
            if (!bId.isNullOrBlank()) return bId
        }

        // 3. Subtitle runs[0] navigationEndpoint
        val subtitleRuns = itemObj.optJSONObject("subtitle")?.optJSONArray("runs")
        if (subtitleRuns != null) {
            for (k in 0 until subtitleRuns.length()) {
                val bId = subtitleRuns.optJSONObject(k)
                    ?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("browseId", "")
                if (!bId.isNullOrBlank()) return bId
            }
        }

        // 4. Flex columns (for musicResponsiveListItemRenderer)
        val flexColumns = itemObj.optJSONArray("flexColumns")
        if (flexColumns != null) {
            for (c in 0 until flexColumns.length()) {
                val runs = flexColumns.optJSONObject(c)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs") ?: continue
                for (r in 0 until runs.length()) {
                    val bId = runs.optJSONObject(r)
                        ?.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId", "")
                    if (!bId.isNullOrBlank()) return bId
                }
            }
        }

        // 5. Menu items
        val menuItems = itemObj.optJSONObject("menu")
            ?.optJSONObject("menuRenderer")
            ?.optJSONArray("items")
        if (menuItems != null) {
            for (k in 0 until menuItems.length()) {
                val menuItem = menuItems.optJSONObject(k)?.optJSONObject("menuNavigationEndpointRenderer")
                val bId = menuItem?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("browseId", "")
                if (!bId.isNullOrBlank()) return bId
            }
        }

        return ""
    }

    internal fun extractThumbnailFromItem(itemObj: JSONObject): String {
        val thumbObj = itemObj.optJSONObject("thumbnailRenderer")
            ?: itemObj.optJSONObject("thumbnail")
        val url = extractThumbnail(thumbObj)
        if (url.isNotBlank()) return ArtworkUtils.upgradeToMaxResThumbnail(url)

        val stackThumbs = itemObj.optJSONObject("thumbnailStack")
            ?.optJSONArray("thumbnails")
        if (stackThumbs != null && stackThumbs.length() > 0) {
            val lastUrl = stackThumbs.optJSONObject(stackThumbs.length() - 1)?.optString("url", "") ?: ""
            if (lastUrl.isNotBlank()) return ArtworkUtils.upgradeToMaxResThumbnail(lastUrl)
        }

        return ""
    }

    suspend fun fetchAlbumTracksViaInnerTube(
        browseId: String,
        albumTitle: String,
        artistName: String,
        coverUrl: String
    ): List<OnlineSearchResultDto> = withContext(Dispatchers.IO) {
        if (browseId.startsWith("deezer_alb_")) {
            val dzTracks = fetchDeezerAlbumTracks(browseId, artistName, albumTitle, coverUrl)
            if (dzTracks.isNotEmpty()) return@withContext dzTracks
        }

        val tracks = mutableListOf<OnlineSearchResultDto>()
        try {
            var cleanBrowseId = browseId.substringAfter("list=").substringAfter("browseId=").removePrefix("ytm_album://").removePrefix("ytm_alb_").trim()
            if (cleanBrowseId.startsWith("VL")) cleanBrowseId = cleanBrowseId.removePrefix("VL")

            val payload = JSONObject().apply {
                put("context", buildClientContext())
                put("browseId", if (cleanBrowseId.startsWith("OLAK5uy") || cleanBrowseId.startsWith("MPREb")) cleanBrowseId else "VL$cleanBrowseId")
            }

            val json = postInnerTubeRequest("browse", payload)
            if (json != null) {
                val contentsObj = json.optJSONObject("contents")

                // Check twoColumnBrowseResultsRenderer (Used for Albums OLAK5uy_...)
                var contentsArray = contentsObj?.optJSONObject("twoColumnBrowseResultsRenderer")
                    ?.optJSONObject("secondaryContents")
                    ?.optJSONObject("sectionListRenderer")
                    ?.optJSONArray("contents")

                // Fallback to singleColumnBrowseResultsRenderer
                if (contentsArray == null || contentsArray.length() == 0) {
                    contentsArray = contentsObj?.optJSONObject("singleColumnBrowseResultsRenderer")
                        ?.optJSONArray("tabs")
                        ?.optJSONObject(0)
                        ?.optJSONObject("tabRenderer")
                        ?.optJSONObject("content")
                        ?.optJSONObject("sectionListRenderer")
                        ?.optJSONArray("contents")
                }

                if (contentsArray != null) {
                    for (i in 0 until contentsArray.length()) {
                        val shelf = contentsArray.optJSONObject(i)?.optJSONObject("musicShelfRenderer")
                            ?: contentsArray.optJSONObject(i)?.optJSONObject("musicPlaylistShelfRenderer")
                        val items = shelf?.optJSONArray("contents") ?: continue

                        for (j in 0 until items.length()) {
                            val itemObj = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue

                            val videoId = extractVideoIdFromItem(itemObj)

                            val flexColumns = itemObj.optJSONArray("flexColumns")
                            val title = if (flexColumns != null && flexColumns.length() > 0) {
                                val col0 = flexColumns.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                extractText(col0?.optJSONObject("text"))
                            } else ""

                            val artistStr = if (flexColumns != null && flexColumns.length() > 1) {
                                val col1 = flexColumns.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                extractText(col1?.optJSONObject("text")).ifBlank { artistName }
                            } else artistName

                            val durationStr = extractText(itemObj.optJSONObject("fixedColumns")
                                ?.optJSONArray("fixedColumns")
                                ?.optJSONObject(0)
                                ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                                ?.optJSONObject("text"))

                            val thumbUrl = ArtworkUtils.upgradeToMaxResThumbnail(extractThumbnail(itemObj.optJSONObject("thumbnail")))
                                .ifBlank { coverUrl }

                            if (title.isNotBlank()) {
                                val finalVideoId = if (ArtworkUtils.isYouTubeVideoId(videoId)) videoId else "ytm_tr_${cleanBrowseId}_$j"
                                tracks.add(
                                    OnlineSearchResultDto(
                                        videoId = finalVideoId,
                                        title = title,
                                        uploaderName = if (artistStr.isNotBlank()) artistStr else artistName,
                                        durationString = durationStr,
                                        thumbnailUrl = thumbUrl,
                                        url = "https://www.youtube.com/watch?v=$finalVideoId",
                                        description = albumTitle
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                val playlistUrl = "https://www.youtube.com/playlist?list=${cleanBrowseId.replace("VL", "")}"
                val fetched = onlineSearchRepository.fetchPlaylistTracks(playlistUrl)
                if (fetched.isNotEmpty()) return@withContext fetched
            }
        } catch (e: Exception) {
            Log.e("InnerTube", "fetchAlbumTracksViaInnerTube failed: ${e.message}")
        }
        return@withContext tracks
    }

    internal fun extractVideoIdFromItem(itemObj: JSONObject): String {
        val fromPlaylistItem = itemObj.optJSONObject("playlistItemData")?.optString("videoId", "")
        if (!fromPlaylistItem.isNullOrBlank()) return fromPlaylistItem

        val fromOverlay = itemObj.optJSONObject("overlay")
            ?.optJSONObject("musicItemHoverOverlayRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("videoId", "")
        if (!fromOverlay.isNullOrBlank()) return fromOverlay

        val menuItems = itemObj.optJSONObject("menu")
            ?.optJSONObject("menuRenderer")
            ?.optJSONArray("items")
        if (menuItems != null) {
            for (k in 0 until menuItems.length()) {
                val menuItem = menuItems.optJSONObject(k)?.optJSONObject("menuNavigationEndpointRenderer")
                    ?: menuItems.optJSONObject(k)?.optJSONObject("menuServiceItemRenderer")
                val vId = menuItem?.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId", "")
                    ?: menuItem?.optJSONObject("serviceEndpoint")?.optJSONObject("queueAddEndpoint")?.optJSONObject("queueTarget")?.optString("videoId", "")
                if (!vId.isNullOrBlank()) return vId
            }
        }

        val flexColumns = itemObj.optJSONArray("flexColumns")
        if (flexColumns != null) {
            for (c in 0 until flexColumns.length()) {
                val runs = flexColumns.optJSONObject(c)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs") ?: continue
                for (r in 0 until runs.length()) {
                    val vId = runs.optJSONObject(r)
                        ?.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("watchEndpoint")
                        ?.optString("videoId", "")
                    if (!vId.isNullOrBlank()) return vId
                }
            }
        }

        return ""
    }

    internal fun extractText(jsonObj: JSONObject?): String {
        if (jsonObj == null) return ""
        val runs = jsonObj.optJSONArray("runs")
        if (runs != null && runs.length() > 0) {
            val sb = StringBuilder()
            for (i in 0 until runs.length()) {
                sb.append(runs.optJSONObject(i)?.optString("text") ?: "")
            }
            return sb.toString()
        }
        return jsonObj.optString("simpleText", "")
    }

    internal fun extractThumbnail(thumbObj: JSONObject?): String {
        if (thumbObj == null) return ""
        val thumbnails = thumbObj.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: thumbObj.optJSONObject("thumbnail")?.optJSONArray("thumbnails")

        if (thumbnails != null && thumbnails.length() > 0) {
            var bestUrl = ""
            var maxSize = 0
            for (i in 0 until thumbnails.length()) {
                val t = thumbnails.optJSONObject(i) ?: continue
                val url = t.optString("url", "")
                val w = t.optInt("width", 0)
                if (w > maxSize) {
                    maxSize = w
                    bestUrl = url
                }
            }
            if (bestUrl.isNotBlank()) return bestUrl
        }
        return ""
    }
}
