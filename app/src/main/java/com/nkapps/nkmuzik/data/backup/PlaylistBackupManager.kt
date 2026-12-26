package com.nkapps.nkmuzik.data.backup

import android.content.Context
import android.net.Uri
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import com.nkapps.nkmuzik.data.scanner.LocalMediaScanner
import com.nkapps.nkmuzik.utils.ArtworkUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class BackupLocalCandidate(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationFormatted: String,
    val contentUri: String,
    val artworkUri: String?,
    val filePath: String?
)

data class BackupImportSummary(
    val playlistsCreated: Int,
    val tracksAdded: Int,
    val favoritesAdded: Int,
    val favoriteArtistsAdded: Int,
    val recoveredAsOnline: Int,
    val skippedMissingLocalTracks: Int
)

@Singleton
class PlaylistBackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val themePreferences: ThemePreferences,
    private val localMediaScanner: LocalMediaScanner
) {

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val playlists = playlistRepository.getAllPlaylists().first()
        val playlistsWithTracks = playlists.map { playlist ->
            playlist to playlistRepository.getPlaylistTracks(playlist.id).first()
        }
        val favorites = playlistRepository.getFavoriteTracks().first()
        val favoriteArtists = themePreferences.favoriteArtists.first()

        buildBackupJson(
            playlistsWithTracks = playlistsWithTracks,
            favorites = favorites,
            favoriteArtists = favoriteArtists
        )
    }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportBackupJson()
            val outStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Dosya yazma akışı açılamadı.")
            outStream.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val inStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Dosya okuma akışı açılamadı.")
            val jsonText = inStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            importBackupJson(jsonText)
        }
    }

    suspend fun importBackupJson(jsonText: String): BackupImportSummary = withContext(Dispatchers.IO) {
        val localCandidates = try {
            localMediaScanner.scanAudioFiles().map { track ->
                BackupLocalCandidate(
                    id = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    durationFormatted = track.durationFormatted,
                    contentUri = track.contentUri.toString(),
                    artworkUri = track.artworkUri?.toString(),
                    filePath = track.filePath
                )
            }
        } catch (_: Exception) {
            emptyList()
        }

        val currentFavoriteArtists = try {
            themePreferences.favoriteArtists.first()
        } catch (_: Exception) {
            emptySet()
        }

        importBackupJsonInternal(
            jsonText = jsonText,
            playlistRepository = playlistRepository,
            localCandidates = localCandidates,
            existingFavoriteArtists = currentFavoriteArtists,
            onAddFavoriteArtist = { artist -> themePreferences.toggleFavoriteArtist(artist) }
        )
    }

    companion object {
        private const val BACKUP_VERSION = 1

        internal fun buildBackupJson(
            playlistsWithTracks: List<Pair<com.nkapps.nkmuzik.data.db.entity.PlaylistEntity, List<com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity>>>,
            favorites: List<OnlineSearchResultDto>,
            favoriteArtists: Set<String>
        ): String {
            val root = JSONObject()
            root.put("app", "NKMuzik")
            root.put("version", BACKUP_VERSION)
            root.put("exportedAt", System.currentTimeMillis())

            val playlistsArray = JSONArray()
            for ((playlist, tracks) in playlistsWithTracks) {
                val playlistObj = JSONObject()
                playlistObj.put("name", playlist.name)
                val tracksArray = JSONArray()
                for (track in tracks) {
                    val trackObj = JSONObject()
                    trackObj.put("trackId", track.trackId)
                    trackObj.put("title", track.title)
                    trackObj.put("artist", track.artist)
                    trackObj.put("duration", track.duration)
                    trackObj.put("artworkUri", track.artworkUri ?: "")
                    trackObj.put("mediaUri", track.mediaUri)
                    trackObj.put("isLocal", track.isLocal)
                    tracksArray.put(trackObj)
                }
                playlistObj.put("tracks", tracksArray)
                playlistsArray.put(playlistObj)
            }
            root.put("playlists", playlistsArray)

            val favoritesArray = JSONArray()
            for (fav in favorites) {
                val favObj = JSONObject()
                favObj.put("videoId", fav.videoId)
                favObj.put("title", fav.title)
                favObj.put("uploaderName", fav.uploaderName)
                favObj.put("durationString", fav.durationString)
                favObj.put("thumbnailUrl", fav.thumbnailUrl)
                favObj.put("url", fav.url)
                favoritesArray.put(favObj)
            }
            root.put("favorites", favoritesArray)

            val artistsArray = JSONArray()
            for (artist in favoriteArtists) {
                if (artist.isNotBlank()) {
                    artistsArray.put(artist)
                }
            }
            root.put("favoriteArtists", artistsArray)

            return root.toString(2)
        }

        internal suspend fun importBackupJsonInternal(
            jsonText: String,
            playlistRepository: PlaylistRepository,
            localCandidates: List<BackupLocalCandidate>,
            existingFavoriteArtists: Set<String>,
            onAddFavoriteArtist: suspend (String) -> Unit
        ): BackupImportSummary {
            val root = JSONObject(jsonText)
            if (!root.has("playlists") && !root.has("favorites") && !root.has("favoriteArtists")) {
                throw IllegalArgumentException("Geçerli bir NK Müzik yedek dosyası değil.")
            }

            var playlistsCreated = 0
            var tracksAdded = 0
            var favoritesAdded = 0
            var favoriteArtistsAdded = 0
            var recoveredAsOnline = 0
            var skippedMissingLocalTracks = 0

            val existingPlaylists = playlistRepository.getAllPlaylists().first().toMutableList()

            // 1. Playlists & Tracks (Non-destructive merge)
            val playlistsArray = root.optJSONArray("playlists") ?: JSONArray()
            for (i in 0 until playlistsArray.length()) {
                val pObj = playlistsArray.optJSONObject(i) ?: continue
                val name = pObj.optString("name", "").trim()
                if (name.isBlank()) continue

                val existingPlaylist = existingPlaylists.firstOrNull { it.name.equals(name, ignoreCase = true) }
                val targetPlaylistId = if (existingPlaylist != null) {
                    existingPlaylist.id
                } else {
                    val newId = playlistRepository.createPlaylist(name)
                    existingPlaylists.add(com.nkapps.nkmuzik.data.db.entity.PlaylistEntity(id = newId, name = name))
                    playlistsCreated++
                    newId
                }

                val existingTracks = playlistRepository.getPlaylistTracks(targetPlaylistId).first()
                val existingTrackKeys = existingTracks.mapTo(mutableSetOf()) { it.trackId.lowercase() }
                val existingTrackUris = existingTracks.mapTo(mutableSetOf()) { it.mediaUri.lowercase() }

                val tracksArray = pObj.optJSONArray("tracks") ?: JSONArray()
                for (j in 0 until tracksArray.length()) {
                    val tObj = tracksArray.optJSONObject(j) ?: continue
                    val trackId = tObj.optString("trackId", "").trim()
                    val title = tObj.optString("title", "").trim()
                    val artist = tObj.optString("artist", "").trim()
                    val duration = tObj.optString("duration", "")
                    val artworkUri = tObj.optString("artworkUri", "")
                    val mediaUri = tObj.optString("mediaUri", "").trim()
                    val isLocal = tObj.optBoolean("isLocal", isLocalUri(mediaUri))

                    if (title.isBlank() && trackId.isBlank()) continue

                    if (isLocal || isLocalUri(mediaUri)) {
                        val matchedLocal = findMatchingLocalCandidate(localCandidates, mediaUri, title, artist)
                        if (matchedLocal != null) {
                            val localKey = matchedLocal.id.toString().lowercase()
                            val localUriKey = matchedLocal.contentUri.lowercase()
                            if (localKey !in existingTrackKeys && localUriKey !in existingTrackUris) {
                                playlistRepository.addLocalTrackToPlaylist(
                                    targetPlaylistId,
                                    LocalTrack(
                                        id = matchedLocal.id,
                                        title = matchedLocal.title,
                                        artist = matchedLocal.artist,
                                        album = matchedLocal.album,
                                        duration = matchedLocal.durationFormatted,
                                        uri = matchedLocal.contentUri,
                                        artworkUri = matchedLocal.artworkUri,
                                        filePath = matchedLocal.filePath
                                    )
                                )
                                existingTrackKeys.add(localKey)
                                existingTrackUris.add(localUriKey)
                                tracksAdded++
                            }
                        } else if (ArtworkUtils.isYouTubeVideoId(trackId)) {
                            // Local downloaded file deleted, recover as online stream
                            val onlineUrl = "https://www.youtube.com/watch?v=$trackId"
                            if (trackId.lowercase() !in existingTrackKeys) {
                                playlistRepository.addTrackToPlaylist(
                                    targetPlaylistId,
                                    OnlineSearchResultDto(
                                        videoId = trackId,
                                        title = title,
                                        uploaderName = artist,
                                        durationString = duration,
                                        thumbnailUrl = ArtworkUtils.getDirectOnlineThumbnailUrl(trackId),
                                        url = onlineUrl
                                    )
                                )
                                existingTrackKeys.add(trackId.lowercase())
                                existingTrackUris.add(onlineUrl.lowercase())
                                tracksAdded++
                                recoveredAsOnline++
                            }
                        } else {
                            skippedMissingLocalTracks++
                        }
                    } else {
                        val key = trackId.ifBlank { mediaUri }.lowercase()
                        if (key.isNotBlank() && key !in existingTrackKeys && (mediaUri.isBlank() || mediaUri.lowercase() !in existingTrackUris)) {
                            playlistRepository.addTrackToPlaylist(
                                targetPlaylistId,
                                OnlineSearchResultDto(
                                    videoId = trackId.ifBlank { mediaUri },
                                    title = title,
                                    uploaderName = artist,
                                    durationString = duration,
                                    thumbnailUrl = artworkUri,
                                    url = mediaUri
                                )
                            )
                            existingTrackKeys.add(key)
                            if (mediaUri.isNotBlank()) existingTrackUris.add(mediaUri.lowercase())
                            tracksAdded++
                        }
                    }
                }
            }

            // 2. Favorites (Non-destructive merge)
            val favoritesArray = root.optJSONArray("favorites") ?: JSONArray()
            for (i in 0 until favoritesArray.length()) {
                val fObj = favoritesArray.optJSONObject(i) ?: continue
                val videoId = fObj.optString("videoId", "").trim()
                val title = fObj.optString("title", "").trim()
                val uploaderName = fObj.optString("uploaderName", "").trim()
                val durationString = fObj.optString("durationString", "")
                val thumbnailUrl = fObj.optString("thumbnailUrl", "")
                val url = fObj.optString("url", "").trim()

                if (videoId.isBlank() && url.isBlank()) continue

                if (isLocalUri(url)) {
                    val matchedLocal = findMatchingLocalCandidate(localCandidates, url, title, uploaderName)
                    if (matchedLocal != null) {
                        val resolvedId = matchedLocal.id.toString()
                        if (!playlistRepository.isFavorite(resolvedId, matchedLocal.contentUri)) {
                            playlistRepository.addFavorite(
                                OnlineSearchResultDto(
                                    videoId = resolvedId,
                                    title = matchedLocal.title,
                                    uploaderName = matchedLocal.artist,
                                    durationString = matchedLocal.durationFormatted,
                                    thumbnailUrl = matchedLocal.artworkUri ?: "",
                                    url = matchedLocal.contentUri
                                )
                            )
                            favoritesAdded++
                        }
                    } else if (ArtworkUtils.isYouTubeVideoId(videoId)) {
                        val onlineUrl = "https://www.youtube.com/watch?v=$videoId"
                        if (!playlistRepository.isFavorite(videoId, onlineUrl)) {
                            playlistRepository.addFavorite(
                                OnlineSearchResultDto(
                                    videoId = videoId,
                                    title = title,
                                    uploaderName = uploaderName,
                                    durationString = durationString,
                                    thumbnailUrl = ArtworkUtils.getDirectOnlineThumbnailUrl(videoId),
                                    url = onlineUrl
                                )
                            )
                            favoritesAdded++
                            recoveredAsOnline++
                        }
                    } else {
                        skippedMissingLocalTracks++
                    }
                } else {
                    if (!playlistRepository.isFavorite(videoId, url)) {
                        playlistRepository.addFavorite(
                            OnlineSearchResultDto(
                                videoId = videoId,
                                title = title,
                                uploaderName = uploaderName,
                                durationString = durationString,
                                thumbnailUrl = thumbnailUrl,
                                url = url
                            )
                        )
                        favoritesAdded++
                    }
                }
            }

            // 3. Favorite Artists (Non-destructive merge)
            val existingArtistsLower = existingFavoriteArtists.mapTo(mutableSetOf()) { it.trim().lowercase() }
            val artistsArray = root.optJSONArray("favoriteArtists") ?: JSONArray()
            for (i in 0 until artistsArray.length()) {
                val artist = artistsArray.optString(i, "").trim()
                if (artist.isNotBlank() && artist.lowercase() !in existingArtistsLower) {
                    onAddFavoriteArtist(artist)
                    existingArtistsLower.add(artist.lowercase())
                    favoriteArtistsAdded++
                }
            }

            return BackupImportSummary(
                playlistsCreated = playlistsCreated,
                tracksAdded = tracksAdded,
                favoritesAdded = favoritesAdded,
                favoriteArtistsAdded = favoriteArtistsAdded,
                recoveredAsOnline = recoveredAsOnline,
                skippedMissingLocalTracks = skippedMissingLocalTracks
            )
        }

        private fun isLocalUri(uri: String): Boolean {
            return uri.startsWith("content://") || uri.startsWith("file://") || uri.startsWith("/")
        }

        private fun findMatchingLocalCandidate(
            candidates: List<BackupLocalCandidate>,
            mediaUri: String,
            title: String,
            artist: String
        ): BackupLocalCandidate? {
            if (candidates.isEmpty()) return null
            // 1. Exact URI or file path match
            if (mediaUri.isNotBlank()) {
                candidates.firstOrNull {
                    it.contentUri.equals(mediaUri, ignoreCase = true) ||
                        (!it.filePath.isNullOrBlank() && it.filePath.equals(mediaUri, ignoreCase = true))
                }?.let { return it }
            }
            // 2. Cross-device fallback: exact title + artist match
            if (title.isNotBlank()) {
                candidates.firstOrNull {
                    it.title.equals(title, ignoreCase = true) &&
                        (artist.isBlank() || it.artist.equals(artist, ignoreCase = true))
                }?.let { return it }
            }
            return null
        }
    }
}
