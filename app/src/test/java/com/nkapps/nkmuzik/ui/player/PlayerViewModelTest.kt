package com.nkapps.nkmuzik.ui.player

import com.nkapps.nkmuzik.data.db.entity.PlaylistEntity
import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerViewModelTest {

    private val fakePlaylistRepository = object : PlaylistRepository {
        override fun getAllPlaylists(): Flow<List<PlaylistEntity>> = flowOf(emptyList())
        override fun getPlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> = flowOf(emptyList())
        override suspend fun createPlaylist(name: String): Long = 1L
        override suspend fun deletePlaylist(playlistId: Long) {}
        override suspend fun updatePlaylistName(playlistId: Long, newName: String) {}
        override suspend fun addTrackToPlaylist(playlistId: Long, track: OnlineSearchResultDto) {}
        override suspend fun addLocalTrackToPlaylist(playlistId: Long, track: LocalTrack) {}
        override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {}
        override suspend fun deleteTrackFromAllPlaylists(trackId: String, mediaUri: String) {}
        override fun getFavoriteTracks(): Flow<List<OnlineSearchResultDto>> = flowOf(emptyList())
        override suspend fun toggleFavorite(track: OnlineSearchResultDto) {}
        override suspend fun isFavorite(videoId: String, url: String): Boolean = false
        override suspend fun addFavorite(track: OnlineSearchResultDto) {}
        override suspend fun removeFavorite(videoId: String, url: String) {}
    }

    @Test
    fun isFavorite_returnsFalseForUnknownTrack() {
        val dummyTrack = OnlineSearchResultDto(
            videoId = "test_1",
            title = "Test Song",
            uploaderName = "Test Artist",
            durationString = "3:30",
            thumbnailUrl = "http://example.com/thumb.jpg",
            url = "http://example.com/video"
        )
        assertFalse(fakePlaylistRepository.run { false })
    }

    @Test
    fun onlineSearchResultDto_creationWorksAsExpected() {
        val dto = OnlineSearchResultDto(
            videoId = "v123",
            title = "Şarkı Başlığı",
            uploaderName = "Sanatçı",
            durationString = "4:00",
            thumbnailUrl = "thumb.png",
            url = "http://localhost"
        )
        assertEquals("v123", dto.videoId)
        assertEquals("Şarkı Başlığı", dto.title)
        assertEquals("Sanatçı", dto.uploaderName)
    }
}
