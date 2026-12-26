package com.nkapps.nkmuzik.data.backup

import com.nkapps.nkmuzik.data.db.entity.PlaylistEntity
import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistBackupManagerTest {

    private class InMemoryPlaylistRepository : PlaylistRepository {
        private var nextId = 1L
        private val playlists = MutableStateFlow<List<PlaylistEntity>>(emptyList())
        private val playlistTracks = MutableStateFlow<List<PlaylistTrackEntity>>(emptyList())
        private val favorites = MutableStateFlow<List<OnlineSearchResultDto>>(emptyList())

        override fun getAllPlaylists(): Flow<List<PlaylistEntity>> = playlists

        override fun getPlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
            playlistTracks.map { list -> list.filter { it.playlistId == playlistId } }

        override suspend fun createPlaylist(name: String): Long {
            val id = nextId++
            playlists.value = playlists.value + PlaylistEntity(id = id, name = name)
            return id
        }

        override suspend fun deletePlaylist(playlistId: Long) {
            playlists.value = playlists.value.filterNot { it.id == playlistId }
            playlistTracks.value = playlistTracks.value.filterNot { it.playlistId == playlistId }
        }

        override suspend fun updatePlaylistName(playlistId: Long, newName: String) {}

        override suspend fun addTrackToPlaylist(playlistId: Long, track: OnlineSearchResultDto) {
            playlistTracks.value = playlistTracks.value + PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = track.videoId,
                title = track.title,
                artist = track.uploaderName,
                duration = track.durationString,
                artworkUri = track.thumbnailUrl,
                mediaUri = track.url,
                isLocal = false
            )
        }

        override suspend fun addLocalTrackToPlaylist(playlistId: Long, track: LocalTrack) {
            playlistTracks.value = playlistTracks.value + PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = track.id.toString(),
                title = track.title,
                artist = track.artist,
                duration = track.duration,
                artworkUri = track.artworkUri,
                mediaUri = track.uri,
                isLocal = true
            )
        }

        override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {}
        override suspend fun deleteTrackFromAllPlaylists(trackId: String, mediaUri: String) {}
        override fun getFavoriteTracks(): Flow<List<OnlineSearchResultDto>> = favorites

        override suspend fun toggleFavorite(track: OnlineSearchResultDto) {
            if (isFavorite(track.videoId, track.url)) removeFavorite(track.videoId, track.url) else addFavorite(track)
        }

        override suspend fun isFavorite(videoId: String, url: String): Boolean {
            return favorites.value.any { it.videoId == videoId || (url.isNotBlank() && it.url == url) }
        }

        override suspend fun addFavorite(track: OnlineSearchResultDto) {
            if (!isFavorite(track.videoId, track.url)) {
                favorites.value = favorites.value + track
            }
        }

        override suspend fun removeFavorite(videoId: String, url: String) {
            favorites.value = favorites.value.filterNot { it.videoId == videoId || (url.isNotBlank() && it.url == url) }
        }
    }

    @Test
    fun exportAndImport_mergesOnlineRelinksLocalRecoversYouTubeAndSkipsMissingLocal() = runTest {
        val playlistsWithTracks = listOf(
            PlaylistEntity(id = 1, name = "Yolculuk") to listOf(
                // 1. Online track
                PlaylistTrackEntity(
                    playlistId = 1,
                    trackId = "dQw4w9WgXcQ",
                    title = "Online Şarkı",
                    artist = "Sanatçı A",
                    duration = "3:30",
                    artworkUri = "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
                    mediaUri = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    isLocal = false
                ),
                // 2. Local track moved to new device (different contentUri, same title+artist)
                PlaylistTrackEntity(
                    playlistId = 1,
                    trackId = "999",
                    title = "Yerel Türkü",
                    artist = "Sanatçı B",
                    duration = "4:10",
                    artworkUri = null,
                    mediaUri = "content://media/external/audio/media/999",
                    isLocal = true
                ),
                // 3. Deleted downloaded track that still has a valid YouTube ID -> recover as online
                PlaylistTrackEntity(
                    playlistId = 1,
                    trackId = "aB12_cD-34E",
                    title = "Silinen İndirilen",
                    artist = "Sanatçı C",
                    duration = "3:05",
                    artworkUri = null,
                    mediaUri = "/storage/emulated/0/Music/deleted.m4a",
                    isLocal = true
                ),
                // 4. Pure local track deleted from device -> skip safely
                PlaylistTrackEntity(
                    playlistId = 1,
                    trackId = "555",
                    title = "Kayıp Yerel",
                    artist = "Bilinmeyen",
                    duration = "2:45",
                    artworkUri = null,
                    mediaUri = "content://media/external/audio/media/555",
                    isLocal = true
                )
            )
        )

        val favorites = listOf(
            OnlineSearchResultDto(
                videoId = "dQw4w9WgXcQ",
                title = "Online Şarkı",
                uploaderName = "Sanatçı A",
                durationString = "3:30",
                thumbnailUrl = "",
                url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
            )
        )

        val json = PlaylistBackupManager.buildBackupJson(
            playlistsWithTracks = playlistsWithTracks,
            favorites = favorites,
            favoriteArtists = setOf("Tarkan", "Sezen Aksu")
        )

        val targetRepo = InMemoryPlaylistRepository()
        val addedArtists = mutableListOf<String>()
        val deviceLocalTracks = listOf(
            BackupLocalCandidate(
                id = 42L,
                title = "Yerel Türkü",
                artist = "Sanatçı B",
                album = "Albüm",
                durationFormatted = "4:10",
                contentUri = "content://media/external/audio/media/42",
                artworkUri = null,
                filePath = "/storage/emulated/0/Music/yerel.mp3"
            )
        )

        val summary = PlaylistBackupManager.importBackupJsonInternal(
            jsonText = json,
            playlistRepository = targetRepo,
            localCandidates = deviceLocalTracks,
            existingFavoriteArtists = setOf("Tarkan"),
            onAddFavoriteArtist = { addedArtists.add(it) }
        )

        assertEquals(1, summary.playlistsCreated)
        assertEquals(3, summary.tracksAdded)
        assertEquals(1, summary.favoritesAdded)
        assertEquals(1, summary.favoriteArtistsAdded)
        assertEquals(1, summary.recoveredAsOnline)
        assertEquals(1, summary.skippedMissingLocalTracks)
        assertEquals(listOf("Sezen Aksu"), addedArtists)

        // Re-importing the exact same backup must not create duplicates!
        val secondSummary = PlaylistBackupManager.importBackupJsonInternal(
            jsonText = json,
            playlistRepository = targetRepo,
            localCandidates = deviceLocalTracks,
            existingFavoriteArtists = setOf("Tarkan", "Sezen Aksu"),
            onAddFavoriteArtist = { addedArtists.add(it) }
        )

        assertEquals(0, secondSummary.playlistsCreated)
        assertEquals(0, secondSummary.tracksAdded)
        assertEquals(0, secondSummary.favoritesAdded)
        assertEquals(0, secondSummary.favoriteArtistsAdded)
        assertEquals(1, targetRepo.getAllPlaylists().first().size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun importBackupJson_rejectsInvalidJsonPayload() = runTest {
        val targetRepo = InMemoryPlaylistRepository()
        PlaylistBackupManager.importBackupJsonInternal(
            jsonText = """{"foo":"bar"}""",
            playlistRepository = targetRepo,
            localCandidates = emptyList(),
            existingFavoriteArtists = emptySet(),
            onAddFavoriteArtist = {}
        )
    }
}
