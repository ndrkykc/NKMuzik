package com.nkapps.nkmuzik.data.scanner

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaFilterTest {

    @Test
    fun shouldExcludeTrack_allowsAllWhenFiltersAreOff() {
        assertFalse(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 5_000L,
                filePath = "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/AUD-1.opus",
                minDurationSeconds = 0,
                excludedFolders = emptySet()
            )
        )
    }

    @Test
    fun shouldExcludeTrack_filtersByMinimumDuration() {
        assertTrue(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 14_999L,
                filePath = "/storage/emulated/0/Music/clip.mp3",
                minDurationSeconds = 15,
                excludedFolders = emptySet()
            )
        )
        assertFalse(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 15_000L,
                filePath = "/storage/emulated/0/Music/song.mp3",
                minDurationSeconds = 15,
                excludedFolders = emptySet()
            )
        )
        // Unknown duration (0L) is not falsely excluded
        assertFalse(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 0L,
                filePath = "/storage/emulated/0/Music/unknown.mp3",
                minDurationSeconds = 30,
                excludedFolders = emptySet()
            )
        )
    }

    @Test
    fun shouldExcludeTrack_filtersExactAndNestedExcludedFoldersCaseInsensitively() {
        val excluded = setOf("/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/")

        assertTrue(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 180_000L,
                filePath = "/storage/emulated/0/whatsapp/media/whatsapp audio/voice.m4a",
                minDurationSeconds = 0,
                excludedFolders = excluded
            )
        )
        assertTrue(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 180_000L,
                filePath = "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/Sent/voice2.m4a",
                minDurationSeconds = 0,
                excludedFolders = excluded
            )
        )
        assertFalse(
            LocalMediaScanner.shouldExcludeTrack(
                durationMs = 180_000L,
                filePath = "/storage/emulated/0/Music/NK Müzik/track.m4a",
                minDurationSeconds = 0,
                excludedFolders = excluded
            )
        )
    }
}
