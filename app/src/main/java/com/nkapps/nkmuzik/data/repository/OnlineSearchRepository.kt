package com.nkapps.nkmuzik.data.repository

import android.util.Log
import com.nkapps.nkmuzik.data.model.AudioStreamInfo
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.MediaTitleParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import com.nkapps.nkmuzik.ui.search.YouTubeMixSection
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withTimeoutOrNull
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException

interface OnlineSearchRepository {
    fun searchOnline(query: String, enableFilter: Boolean = false): Flow<List<OnlineSearchResultDto>>
    fun searchTracks(query: String, enableFilter: Boolean = false): Flow<List<OnlineSearchResultDto>> = searchOnline(query, enableFilter)
    suspend fun getAudioStreamUrl(videoId: String, forceRefresh: Boolean = false): Result<AudioStreamInfo>
    suspend fun getAudioStreamUrl(videoId: String): Result<AudioStreamInfo> = getAudioStreamUrl(videoId, forceRefresh = false)
    suspend fun getSearchCompletions(query: String): List<String>
    fun getCachedStreamInfo(videoId: String): AudioStreamInfo?
    suspend fun fetchPlaylistTracks(playlistUrlOrId: String): List<OnlineSearchResultDto>
    suspend fun searchAndFetchOfficialPlaylist(query: String): List<OnlineSearchResultDto>
    suspend fun fetchOfficialArtistAlbums(artistName: String): List<YouTubeMixSection>
    suspend fun findArtistYouTubeChannelUrl(artistName: String): String?
}

@Singleton
class OnlineSearchRepositoryImpl @Inject constructor(
    private val preferences: ThemePreferences?
) : OnlineSearchRepository {

    private fun logDebug(tag: String, message: String) {
        try { Log.d(tag, message) } catch (_: Throwable) {}
    }

    private fun logError(tag: String, message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
        } catch (_: Throwable) {}
    }

    private suspend fun isOnlineEnabled(): Boolean = true

    override fun searchTracks(query: String, enableFilter: Boolean): Flow<List<OnlineSearchResultDto>> = searchOnline(query, enableFilter)

    override fun searchOnline(query: String, enableFilter: Boolean): Flow<List<OnlineSearchResultDto>> = flow {
        if (!isOnlineEnabled() || query.isBlank()) {
            emit(emptyList())
            return@flow
        }

        logDebug("OnlineSearch", "Starting NewPipe search -> query: '$query', filter: $enableFilter")
        val results = performNewPipeSearch(query, enableFilter)
        emit(results)
    }.flowOn(Dispatchers.IO)

    private suspend fun performNewPipeSearch(query: String, enableFilter: Boolean): List<OnlineSearchResultDto> = withContext(Dispatchers.IO) {
        try {
            val results = withTimeoutOrNull(12_000L) {
                val searchExtractor = ServiceList.YouTube.getSearchExtractor(query)
                searchExtractor.fetchPage()

                val initialResults = searchExtractor.initialPage.items
                val list = mutableListOf<OnlineSearchResultDto>()

                for (item in initialResults) {
                    if (item is StreamInfoItem) {
                        val videoId = item.url.substringAfter("v=").substringBefore("&")
                        if (videoId.isNotBlank()) {
                            val rawTitle = item.name ?: ""
                            val rawArtist = item.uploaderName ?: ""
                            val durationStr = formatDuration(item.duration)
                            val rawThumb = item.thumbnails.maxByOrNull { it.height * it.width }?.url
                                ?: item.thumbnails.lastOrNull()?.url
                                ?: if (videoId.isNotBlank()) "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg" else ""
                            val thumbUrl = ArtworkUtils.upgradeToHighResThumbnail(rawThumb)

                            if (rawTitle.isNotBlank()) {
                                val cleanTitle = unescapeHtmlEntities(rawTitle)
                                val cleanArtist = unescapeHtmlEntities(rawArtist)
                                val parsed = MediaTitleParser.parse(cleanTitle, cleanArtist)

                                if (isOfficialStudioTrack(item, parsed.title, parsed.artist, enableFilter)) {
                                    list.add(
                                        OnlineSearchResultDto(
                                            videoId = videoId,
                                            title = parsed.title,
                                            uploaderName = parsed.artist,
                                            durationString = durationStr,
                                            thumbnailUrl = thumbUrl,
                                            url = item.url,
                                            description = ""
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                list
            } ?: emptyList()

            if (results.isNotEmpty()) {
                logDebug("OnlineSearch", "NewPipe search success -> count: ${results.size}")
                return@withContext results
            } else {
                logError("OnlineSearch", "NewPipe search boş döndü veya zaman aşımına uğradı.")
            }
        } catch (e: Exception) {
            logError("OnlineSearch", "NewPipe search failed: ${e.message}", e)
        }
        return@withContext emptyList()
    }

    private fun isOfficialStudioTrack(item: StreamInfoItem, parsedTitle: String, parsedArtist: String, enableFilter: Boolean = false): Boolean {
        if (!enableFilter) {
            return true // Filter is OFF by default -> All items allowed!
        }

        val duration = item.duration
        // Strict Duration Filter: Official studio audio tracks are between 35 seconds and 600 seconds (10 minutes)
        if (duration in 1..34 || duration > 600) {
            return false
        }

        val titleLower = parsedTitle.lowercase(java.util.Locale.ROOT)
        val artistLower = parsedArtist.lowercase(java.util.Locale.ROOT)
        val channelLower = (item.uploaderName ?: "").lowercase(java.util.Locale.ROOT)

        // Reject long compilations, fan-made 1-hour loops, DJ sets, non-stop mixes
        val rejectedKeywords = listOf(
            "1 saat", "1-saat", "1hour", "1-hour", "full album", "full-album",
            "dj mix", "dj-mix", "nonstop", "non-stop", "kolaj", "compilation",
            "10 saat", "10-hour", "30 dk", "45 dk", "saatlik", "2 saat", "3 saat",
            "canlı performans", "reaksiyon", "reaction", "remix compilation", "potpuri 1 saat",
            "en iyi ", "en iyileri", "best of", "best turkey", "top 10", "top 15", "top 20", "top 50",
            "megamix", "mega mix", "remix mix", "tüm şarkıları", "hit şarkılar", "full playlist"
        )

        for (kw in rejectedKeywords) {
            if (titleLower.contains(kw) || artistLower.contains(kw) || channelLower.contains(kw)) {
                return false
            }
        }

        return true
    }

    internal fun formatDuration(seconds: Long): String {
        if (seconds <= 0) return "0:00"
        val m = seconds / 60
        val s = seconds % 60
        return String.format("%d:%02d", m, s)
    }

    private fun unescapeHtmlEntities(text: String): String {
        if (text.isBlank() || !text.contains("&")) return text
        return try {
            android.text.Html.fromHtml(text, android.text.Html.FROM_HTML_MODE_LEGACY).toString()
        } catch (_: Exception) {
            text
        }
    }

    override suspend fun getSearchCompletions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (!isOnlineEnabled() || query.isBlank()) return@withContext emptyList()
        try {
            val suggestions = ServiceList.YouTube.suggestionExtractor.suggestionList(query)
            return@withContext suggestions.map { unescapeHtmlEntities(it) }
        } catch (e: Exception) {
            logError("OnlineSearch", "NewPipe suggestions failed: ${e.message}")
        }
        return@withContext emptyList()
    }

    override suspend fun fetchPlaylistTracks(playlistUrlOrId: String): List<OnlineSearchResultDto> = withContext(Dispatchers.IO) {
        if (!isOnlineEnabled() || playlistUrlOrId.isBlank()) return@withContext emptyList()
        try {
            var cleanPlaylistId = playlistUrlOrId.substringAfter("list=").substringBefore("&").trim()
            if (cleanPlaylistId.startsWith("OLAK5uy") && !cleanPlaylistId.startsWith("VL")) {
                cleanPlaylistId = "VL$cleanPlaylistId"
            }
            val fullUrl = if (cleanPlaylistId.startsWith("http")) cleanPlaylistId else "https://www.youtube.com/playlist?list=$cleanPlaylistId"

            logDebug("PlaylistExtract", "Fetching playlist via NewPipe: $fullUrl")
            val playlistExtractor = ServiceList.YouTube.getPlaylistExtractor(fullUrl)
            playlistExtractor.fetchPage()

            val initialPage = playlistExtractor.initialPage
            val items = initialPage?.items ?: emptyList()
            val list = mutableListOf<OnlineSearchResultDto>()

            for (item in items) {
                if (item is StreamInfoItem) {
                    val videoId = item.url.substringAfter("v=").substringBefore("&")
                    if (videoId.isNotBlank()) {
                        val rawTitle = item.name ?: ""
                        val rawArtist = item.uploaderName ?: ""
                        val durationStr = formatDuration(item.duration)
                        val rawThumb = item.thumbnails.maxByOrNull { it.height * it.width }?.url
                            ?: item.thumbnails.lastOrNull()?.url
                            ?: if (videoId.isNotBlank()) "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg" else ""
                        val thumbUrl = ArtworkUtils.upgradeToHighResThumbnail(rawThumb)

                        if (rawTitle.isNotBlank()) {
                            val cleanTitle = unescapeHtmlEntities(rawTitle)
                            val cleanArtist = unescapeHtmlEntities(rawArtist)
                            val parsed = MediaTitleParser.parse(cleanTitle, cleanArtist)

                            if (isOfficialStudioTrack(item, parsed.title, parsed.artist)) {
                                list.add(
                                    OnlineSearchResultDto(
                                        videoId = videoId,
                                        title = parsed.title,
                                        uploaderName = parsed.artist,
                                        durationString = durationStr,
                                        thumbnailUrl = thumbUrl,
                                        url = "https://www.youtube.com/watch?v=$videoId",
                                        description = ""
                                    )
                                )
                            }
                        }
                    }
                }
            }
            if (list.isNotEmpty()) {
                logDebug("PlaylistExtract", "Successfully extracted ${list.size} tracks from playlist $cleanPlaylistId")
            }
            return@withContext list
        } catch (e: Exception) {
            logError("PlaylistExtract", "Failed to extract playlist $playlistUrlOrId: ${e.message}")
            return@withContext emptyList()
        }
    }

    override suspend fun searchAndFetchOfficialPlaylist(query: String): List<OnlineSearchResultDto> = withContext(Dispatchers.IO) {
        if (!isOnlineEnabled() || query.isBlank()) return@withContext emptyList()
        try {
            logDebug("OfficialPlaylist", "Searching for official playlist: $query")
            val searchExtractor = ServiceList.YouTube.getSearchExtractor("$query playlist")
            searchExtractor.fetchPage()

            val items = searchExtractor.initialPage?.items ?: emptyList()
            val playlistItem = items.firstOrNull { it is org.schabi.newpipe.extractor.playlist.PlaylistInfoItem }
            if (playlistItem is org.schabi.newpipe.extractor.playlist.PlaylistInfoItem && playlistItem.url.isNotBlank()) {
                logDebug("OfficialPlaylist", "Found official playlist item: ${playlistItem.name} -> ${playlistItem.url}")
                val list = fetchPlaylistTracks(playlistItem.url)
                if (list.isNotEmpty()) return@withContext list
            }
        } catch (e: Exception) {
            logError("OfficialPlaylist", "Failed playlist search for $query: ${e.message}")
        }
        val isPlaylistUrl = query.contains("list=") || query.contains("playlist?") || query.startsWith("VL") || query.startsWith("PL")
        if (isPlaylistUrl) {
            val directList = fetchPlaylistTracks(query)
            if (directList.isNotEmpty()) return@withContext directList
        }
        return@withContext searchOnline(query).first()
    }

    override suspend fun fetchOfficialArtistAlbums(artistName: String): List<YouTubeMixSection> = withContext(Dispatchers.IO) {
        if (!isOnlineEnabled() || artistName.isBlank()) return@withContext emptyList()
        val albums = mutableListOf<YouTubeMixSection>()
        try {
            logDebug("OfficialAlbums", "Fetching official albums for artist: $artistName")

            val searchQueries = listOf(
                "$artistName official album",
                "$artistName albümleri"
            )

            for (q in searchQueries) {
                try {
                    val searchExtractor = ServiceList.YouTube.getSearchExtractor("$q playlist")
                    searchExtractor.fetchPage()

                    val items = searchExtractor.initialPage?.items ?: emptyList()
                    val playlistItems = items.filterIsInstance<org.schabi.newpipe.extractor.playlist.PlaylistInfoItem>()

                    for (item in playlistItems) {
                        if (item.url.isNotBlank() && item.name.isNotBlank()) {
                            val albumTitle = item.name.trim()
                            val uploader = item.uploaderName.trim()

                            val titleLower = albumTitle.lowercase(java.util.Locale.ROOT)
                            val isMixOrCompilation = titleLower.contains("mix") ||
                                    titleLower.contains("en iyi") ||
                                    titleLower.contains("best of") ||
                                    titleLower.contains("top 10") ||
                                    titleLower.contains("top 15") ||
                                    titleLower.contains("top 20") ||
                                    titleLower.contains("playlist") ||
                                    titleLower.contains("çalma listesi")

                            val isOfficialAlbum = !isMixOrCompilation && (
                                    item.url.contains("OLAK5uy", ignoreCase = true) ||
                                    item.url.contains("MPREb", ignoreCase = true) ||
                                    uploader.contains("- Topic", ignoreCase = true) ||
                                    uploader.contains("Records", ignoreCase = true) ||
                                    uploader.contains("Label", ignoreCase = true) ||
                                    (uploader.contains("Müzik", ignoreCase = true) && (albumTitle.contains("Albüm", ignoreCase = true) || albumTitle.contains("Album", ignoreCase = true)))
                            )

                            if (isOfficialAlbum) {
                                val albumId = "album_${item.url.hashCode()}"
                                val rawThumb = item.thumbnails.firstOrNull()?.url ?: ""
                                val thumbnailUrl = ArtworkUtils.upgradeToHighResThumbnail(rawThumb)
                                albums.add(
                                    YouTubeMixSection(
                                        id = albumId,
                                        title = albumTitle,
                                        subtitle = if (uploader.isNotBlank()) uploader else "$artistName • Albüm",
                                        thumbnailUrl = thumbnailUrl,
                                        seedTrack = OnlineSearchResultDto(
                                            videoId = item.url,
                                            title = albumTitle,
                                            uploaderName = artistName,
                                            durationString = "",
                                            thumbnailUrl = thumbnailUrl,
                                            url = item.url
                                        ),
                                        tracks = emptyList()
                                    )
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    logError("OfficialAlbums", "Failed sub-search $q: ${e.message}")
                }
            }
        } catch (e: Exception) {
            logError("OfficialAlbums", "Failed to fetch albums for $artistName: ${e.message}")
        }
        return@withContext albums.distinctBy { it.title.lowercase().trim() }
    }

    private data class CachedStreamEntry(
        val info: AudioStreamInfo,
        val cachedTimeMs: Long = System.currentTimeMillis()
    )

    private val STREAM_CACHE_TTL_MS = 5_400_000L // 1.5 Saat
    private val streamCache = java.util.concurrent.ConcurrentHashMap<String, CachedStreamEntry>()
    private val artistChannelUrlCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    override suspend fun findArtistYouTubeChannelUrl(artistName: String): String? = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        if (cleanName.isBlank()) return@withContext null

        val cacheKey = cleanName.lowercase(java.util.Locale.ROOT)
        artistChannelUrlCache[cacheKey]?.let { return@withContext it }

        try {
            val foundUrl = withTimeoutOrNull(5_000L) {
                val extractor = ServiceList.YouTube.getSearchExtractor(cleanName, listOf("channels"), null)
                extractor.fetchPage()
                val channels = extractor.initialPage?.items
                    ?.filterIsInstance<org.schabi.newpipe.extractor.channel.ChannelInfoItem>()
                    ?.filter { !it.url.isNullOrBlank() }
                    ?: emptyList()

                if (channels.isEmpty()) return@withTimeoutOrNull null

                val normalizedTarget = cleanName.lowercase(java.util.Locale.ROOT)
                val matchingName = channels.filter { ch ->
                    val chName = (ch.name ?: "").lowercase(java.util.Locale.ROOT)
                    chName.contains(normalizedTarget) || normalizedTarget.contains(chName)
                }

                val bestChannel = matchingName.firstOrNull { it.isVerified }
                    ?: matchingName.maxByOrNull { it.subscriberCount }
                    ?: channels.firstOrNull { it.isVerified }
                    ?: channels.firstOrNull()

                bestChannel?.url
            }

            if (!foundUrl.isNullOrBlank()) {
                artistChannelUrlCache[cacheKey] = foundUrl
                return@withContext foundUrl
            }
        } catch (e: Exception) {
            logError("ArtistChannel", "YouTube kanal URL arama hatası ($cleanName): ${e.message}")
        }
        return@withContext null
    }

    override fun getCachedStreamInfo(videoId: String): AudioStreamInfo? {
        val cleanVideoId = videoId.substringAfterLast("v=").substringBefore("&").substringBefore("?").trim()
        val cached = streamCache[cleanVideoId]
        if (cached != null && cached.info.audioUrl.isNotBlank() && (System.currentTimeMillis() - cached.cachedTimeMs < STREAM_CACHE_TTL_MS)) {
            return cached.info
        }
        return null
    }

    override suspend fun getAudioStreamUrl(videoId: String, forceRefresh: Boolean): Result<AudioStreamInfo> = withContext(Dispatchers.IO) {
        var cleanVideoId = videoId.substringAfterLast("v=").substringBefore("&").substringBefore("?").trim()

        if (!isOnlineEnabled()) {
            return@withContext Result.failure(Exception("Çevrimiçi özellikler şu an kapalı."))
        }

        if (!ArtworkUtils.isYouTubeVideoId(cleanVideoId)) {
            val (artist, songTitle) = if (cleanVideoId.contains("===")) {
                val parts = cleanVideoId.split("===")
                Pair(parts.getOrNull(1)?.trim() ?: "", parts.getOrNull(2)?.trim() ?: "")
            } else {
                Pair("", cleanVideoId)
            }

            val queryToSearch = if (artist.isNotBlank() && songTitle.isNotBlank()) {
                "$artist $songTitle official audio"
            } else if (cleanVideoId.isNotBlank()) {
                cleanVideoId.removePrefix("dz_tr_").removePrefix("mb_tr_").removePrefix("ytm_tr_").replace("_", " ") + " official audio"
            } else ""

            if (queryToSearch.isNotBlank()) {
                try {
                    val searchResults = searchOnline(queryToSearch).first()
                    val matchingTrack = searchResults.firstOrNull { ArtworkUtils.isYouTubeVideoId(it.videoId) }
                    if (matchingTrack != null) {
                        cleanVideoId = matchingTrack.videoId
                    } else {
                        return@withContext Result.failure(Exception("YouTube üzerinde şarkı akışı bulunamadı."))
                    }
                } catch (e: Exception) {
                    return@withContext Result.failure(e)
                }
            }
        }

        if (!forceRefresh) {
            val cached = getCachedStreamInfo(cleanVideoId)
            if (cached != null) return@withContext Result.success(cached)
        } else {
            streamCache.remove(cleanVideoId)
        }

        try {
            logDebug("AudioStream", "NewPipe ile stream çıkarılıyor -> $cleanVideoId")
            
            val url = "https://www.youtube.com/watch?v=$cleanVideoId"
            val streamExtractor = ServiceList.YouTube.getStreamExtractor(url)
            streamExtractor.fetchPage()

            val audioStreams = streamExtractor.audioStreams
            if (audioStreams != null && audioStreams.isNotEmpty()) {
                val m4aStream = audioStreams.find { stream ->
                    val fmtId = stream.format?.id ?: 0
                    val fmtName = stream.format?.name?.lowercase() ?: ""
                    fmtId == 140 || fmtName.contains("m4a") || fmtName.contains("aac")
                }
                val bestStream = m4aStream ?: audioStreams.maxByOrNull { it.averageBitrate } ?: audioStreams[0]

                val directUrl = bestStream.content
                if (!directUrl.isNullOrBlank()) {
                    val isWebm = bestStream.format?.name?.lowercase()?.contains("webm") == true
                    val muxedStreams = streamExtractor.videoStreams ?: emptyList()
                    val videoOnlyStreams = streamExtractor.videoOnlyStreams ?: emptyList()
                    val bestMuxedVideo = muxedStreams.maxByOrNull { it.height * it.width }
                    val bestVideoOnly = videoOnlyStreams.maxByOrNull { it.height * it.width }
                    
                    val directVideoUrl = bestVideoOnly?.content ?: bestMuxedVideo?.content ?: ""
                    val streamsToUse = (videoOnlyStreams + muxedStreams).sortedByDescending { it.height * it.width }

                    val parsedQualities = mutableListOf<com.nkapps.nkmuzik.data.model.VideoStreamQualityDto>()
                    streamsToUse.forEach { stream ->
                        val resName = stream.resolution ?: if (stream.height > 0) "${stream.height}p" else ""
                        val url = stream.content ?: ""
                        if (resName.isNotBlank() && url.isNotBlank()) {
                            if (parsedQualities.none { it.resolution == resName }) {
                                parsedQualities.add(
                                    com.nkapps.nkmuzik.data.model.VideoStreamQualityDto(
                                        resolution = resName,
                                        url = url,
                                        format = stream.format?.name ?: "mp4"
                                    )
                                )
                            }
                        }
                    }

                    val info = AudioStreamInfo(
                        audioUrl = directUrl,
                        format = bestStream.format?.name?.uppercase() ?: "M4A",
                        container = if (isWebm) "webm" else "m4a",
                        quality = "${(bestStream.averageBitrate / 1000)} kbps",
                        bitrate = bestStream.averageBitrate,
                        title = streamExtractor.name ?: "",
                        uploaderName = streamExtractor.uploaderName ?: "",
                        thumbnailUrl = (streamExtractor.thumbnails.maxByOrNull { it.height * it.width }?.url
                            ?: streamExtractor.thumbnails.lastOrNull()?.url
                            ?: if (cleanVideoId.isNotBlank()) "https://img.youtube.com/vi/$cleanVideoId/mqdefault.jpg" else "")
                            .replace("/hqdefault.", "/mqdefault.")
                            .replace("/sddefault.", "/mqdefault."),
                        headers = emptyMap(),
                        videoUrl = directVideoUrl,
                        availableVideoQualities = parsedQualities,
                        availableSubtitles = emptyList()
                    )

                    streamCache[cleanVideoId] = CachedStreamEntry(info, System.currentTimeMillis())
                    logDebug("AudioStream", "NewPipe ile şifresiz akış başarıyla alındı!")
                    return@withContext Result.success(info)
                }
            }
            throw Exception("NewPipe uygun ses formatı bulamadı.")

        } catch (e: org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException) {
            logError("AudioStream", "NewPipe geçici istek sınırı: ${e.message}", e)
            return@withContext Result.failure(Exception("Çok fazla ardışık istek gönderildi. Lütfen kısa bir süre bekleyip tekrar deneyin."))
        } catch (e: Exception) {
            logError("AudioStream", "NewPipe Stream Extraction hatası: ${e.message}", e)
            return@withContext Result.failure(Exception("Ses akışı çözülemedi (NewPipe Hatası)."))
        }
    }
}