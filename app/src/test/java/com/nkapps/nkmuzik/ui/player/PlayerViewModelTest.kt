package com.nkapps.nkmuzik.ui.player

import com.nkapps.nkmuzik.data.db.entity.PlaylistEntity
import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerViewModelTest {

    private class FakePlaylistRepository : PlaylistRepository {
        private val favoritesFlow = MutableStateFlow<List<OnlineSearchResultDto>>(emptyList())

        override fun getAllPlaylists(): Flow<List<PlaylistEntity>> = flowOf(emptyList())
        override fun getPlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> = flowOf(emptyList())
        override suspend fun createPlaylist(name: String): Long = 1L
        override suspend fun deletePlaylist(playlistId: Long) {}
        override suspend fun updatePlaylistName(playlistId: Long, newName: String) {}
        override suspend fun addTrackToPlaylist(playlistId: Long, track: OnlineSearchResultDto) {}
        override suspend fun addLocalTrackToPlaylist(playlistId: Long, track: LocalTrack) {}
        override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {}
        override suspend fun deleteTrackFromAllPlaylists(trackId: String, mediaUri: String) {}
        override fun getFavoriteTracks(): Flow<List<OnlineSearchResultDto>> = favoritesFlow

        override suspend fun toggleFavorite(track: OnlineSearchResultDto) {
            if (isFavorite(track.videoId, track.url)) {
                removeFavorite(track.videoId, track.url)
            } else {
                addFavorite(track)
            }
        }

        override suspend fun isFavorite(videoId: String, url: String): Boolean {
            return favoritesFlow.value.any { it.videoId == videoId || (url.isNotBlank() && it.url == url) }
        }

        override suspend fun addFavorite(track: OnlineSearchResultDto) {
            if (!isFavorite(track.videoId, track.url)) {
                favoritesFlow.value = favoritesFlow.value + track
            }
        }

        override suspend fun removeFavorite(videoId: String, url: String) {
            favoritesFlow.value = favoritesFlow.value.filterNot {
                it.videoId == videoId || (url.isNotBlank() && it.url == url)
            }
        }
    }

    @Test
    fun toggleFavorite_addsAndRemovesTrackInRepositoryState() = runTest {
        val repo = FakePlaylistRepository()
        val dummyTrack = OnlineSearchResultDto(
            videoId = "test_1",
            title = "Test Song",
            uploaderName = "Test Artist",
            durationString = "3:30",
            thumbnailUrl = "https://example.com/thumb.jpg",
            url = "https://example.com/video"
        )

        assertFalse(repo.isFavorite(dummyTrack.videoId, dummyTrack.url))
        assertTrue(repo.getFavoriteTracks().first().isEmpty())

        repo.toggleFavorite(dummyTrack)
        assertTrue(repo.isFavorite(dummyTrack.videoId, dummyTrack.url))
        assertEquals(1, repo.getFavoriteTracks().first().size)

        repo.toggleFavorite(dummyTrack)
        assertFalse(repo.isFavorite(dummyTrack.videoId, dummyTrack.url))
        assertTrue(repo.getFavoriteTracks().first().isEmpty())
    }

    @Test
    fun onlineSearchResultDto_creationWorksAsExpected() {
        val dto = OnlineSearchResultDto(
            videoId = "v123",
            title = "Şarkı Başlığı",
            uploaderName = "Sanatçı",
            durationString = "4:00",
            thumbnailUrl = "thumb.png",
            url = "https://example.com/v123"
        )
        assertEquals("v123", dto.videoId)
        assertEquals("Şarkı Başlığı", dto.title)
        assertEquals("Sanatçı", dto.uploaderName)
    }
}
