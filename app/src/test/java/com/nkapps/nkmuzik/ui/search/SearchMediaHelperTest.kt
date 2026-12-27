package com.nkapps.nkmuzik.ui.search

import androidx.media3.common.MimeTypes
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMediaHelperTest {

    @Test
    fun `dtoToLocalTrack maps online dto with online stream flag`() {
        val dto = OnlineSearchResultDto(
            videoId = "yt123456789",
            title = "Kuzu Kuzu",
            uploaderName = "Tarkan",
            durationString = "3:55",
            thumbnailUrl = "https://img.youtube.com/vi/yt123456789/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=yt123456789"
        )

        val local = SearchMediaHelper.dtoToLocalTrack(dto)

        assertEquals(dto.title, local.title)
        assertEquals(dto.uploaderName, local.artist)
        assertEquals(dto.videoId, local.videoId)
        assertEquals(dto.url, local.uri)
        assertEquals(dto.thumbnailUrl, local.artworkUri)
        assertTrue(local.isOnlineStream)
    }

    @Test
    fun `localTrackToDto falls back to local id when videoId is blank`() {
        val local = LocalTrack(
            id = 42L,
            title = "Sezen Aksu - Geri Dön",
            artist = "Unknown",
            album = "Downloads",
            duration = "4:10",
            uri = "content://media/external/audio/media/42",
            artworkUri = null,
            filePath = "/storage/emulated/0/Music/geri_don.mp3",
            videoId = null,
            isOnlineStream = false
        )

        val dto = SearchMediaHelper.localTrackToDto(local)

        assertEquals("42", dto.videoId)
        assertEquals(local.uri, dto.url)
        assertEquals("", dto.thumbnailUrl)
        assertEquals("4:10", dto.durationString)
    }

    @Test
    fun `inferMimeType detects common audio extensions and query parameters`() {
        assertEquals(MimeTypes.AUDIO_MPEG, SearchMediaHelper.inferMimeType("content://audio/1", "/music/song.mp3"))
        assertEquals(MimeTypes.AUDIO_MP4, SearchMediaHelper.inferMimeType("content://audio/2", "/music/song.m4a"))
        assertEquals(MimeTypes.AUDIO_WEBM, SearchMediaHelper.inferMimeType("https://rr1.googlevideo.com/videoplayback?mime=audio%2Fwebm"))
        assertEquals(MimeTypes.AUDIO_OGG, SearchMediaHelper.inferMimeType("/music/track.opus"))
        assertEquals(MimeTypes.AUDIO_FLAC, SearchMediaHelper.inferMimeType("/music/lossless.flac"))
        assertEquals(MimeTypes.AUDIO_WAV, SearchMediaHelper.inferMimeType("/music/raw.wav"))
        assertEquals(MimeTypes.AUDIO_AAC, SearchMediaHelper.inferMimeType("/music/clip.aac"))
        assertEquals(MimeTypes.AUDIO_MP4, SearchMediaHelper.inferMimeType("https://example.com/stream"))
        assertNull(SearchMediaHelper.inferMimeType("content://media/external/audio/media/99"))
    }
}
