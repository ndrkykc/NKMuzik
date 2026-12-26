package com.nkapps.nkmuzik.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkUtilsTest {

    @Test
    fun isYouTubeVideoId_validAndInvalidCases() {
        assertTrue(ArtworkUtils.isYouTubeVideoId("dQw4w9WgXcQ"))
        assertTrue(ArtworkUtils.isYouTubeVideoId("aB12_cD-34E"))
        assertFalse(ArtworkUtils.isYouTubeVideoId(null))
        assertFalse(ArtworkUtils.isYouTubeVideoId(""))
        assertFalse(ArtworkUtils.isYouTubeVideoId("short"))
        assertFalse(ArtworkUtils.isYouTubeVideoId("toolongvideoid123"))
        assertFalse(ArtworkUtils.isYouTubeVideoId("invalid!@#1"))
    }

    @Test
    fun parseDurationSeconds_handlesMinutesHoursAndInvalidInput() {
        assertEquals(210L, ArtworkUtils.parseDurationSeconds("3:30"))
        assertEquals(3661L, ArtworkUtils.parseDurationSeconds("1:01:01"))
        assertEquals(45L, ArtworkUtils.parseDurationSeconds("45"))
        assertEquals(0L, ArtworkUtils.parseDurationSeconds(""))
        assertEquals(0L, ArtworkUtils.parseDurationSeconds(null))
        assertEquals(0L, ArtworkUtils.parseDurationSeconds("invalid"))
    }

    @Test
    fun upgradeToMaxResThumbnail_upgradesYouTubeAndGoogleUrls() {
        val ytUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
            ArtworkUtils.upgradeToMaxResThumbnail(ytUrl)
        )

        val googleUrl = "https://lh3.googleusercontent.com/abc=w120-h120-l90-rj"
        assertEquals(
            "https://lh3.googleusercontent.com/abc=w720-h720-l90-rj",
            ArtworkUtils.upgradeToMaxResThumbnail(googleUrl)
        )
    }

    @Test
    fun getSecondaryFallbackThumbnailUrl_returnsHqDefaultForYouTube() {
        val fallback = ArtworkUtils.getSecondaryFallbackThumbnailUrl(
            url = "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
            videoId = "dQw4w9WgXcQ"
        )
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", fallback)

        assertNull(ArtworkUtils.getSecondaryFallbackThumbnailUrl("https://example.com/cover.jpg", null))
    }

    @Test
    fun isOnlineMusicTrack_distinguishesMusicFromVideoAndPodcasts() {
        assertTrue(
            ArtworkUtils.isOnlineMusicTrack(
                title = "Tarkan - Kuzu Kuzu (Official Audio)",
                uploaderName = "Tarkan - Topic",
                durationString = "3:55",
                url = "https://youtube.com/watch?v=dQw4w9WgXcQ"
            )
        )
        assertFalse(
            ArtworkUtils.isOnlineMusicTrack(
                title = "Günlük Vlog Bölüm 12",
                uploaderName = "RandomChannel",
                durationString = "18:20",
                url = "https://youtube.com/watch?v=dQw4w9WgXcQ"
            )
        )
        assertTrue(
            ArtworkUtils.isOnlineMusicTrack(
                title = "Track",
                uploaderName = "Artist",
                durationString = "4:00",
                url = "file:///storage/emulated/0/Music/song.flac"
            )
        )
        assertFalse(
            ArtworkUtils.isOnlineMusicTrack(
                title = "Clip",
                uploaderName = "User",
                durationString = "2:00",
                url = "file:///storage/emulated/0/Movies/video.mp4"
            )
        )
    }
}
