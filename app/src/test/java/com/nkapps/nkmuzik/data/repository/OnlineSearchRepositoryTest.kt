package com.nkapps.nkmuzik.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineSearchRepositoryTest {

    @Test
    fun searchOnlineReturnsEmptyWhenQueryIsBlank() = runTest {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        val results = repository.searchOnline("").first()
        assertTrue("Blank query should return empty list", results.isEmpty())
    }

    @Test
    fun getSearchCompletionsReturnsEmptyWhenQueryIsBlank() = runTest {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        val completions = repository.getSearchCompletions("")
        assertTrue("Blank query completions should return empty list", completions.isEmpty())
    }

    @Test
    fun fetchPlaylistTracksReturnsEmptyForBlankInput() = runTest {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        assertTrue(repository.fetchPlaylistTracks("   ").isEmpty())
    }

    @Test
    fun findArtistYouTubeChannelUrlReturnsNullForBlankArtist() = runTest {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        assertNull(repository.findArtistYouTubeChannelUrl("   "))
    }

    @Test
    fun getCachedStreamInfoReturnsNullWhenNotCached() {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        assertNull(repository.getCachedStreamInfo("nonexistent_id"))
    }

    @Test
    fun formatDurationFormatsSecondsProperly() {
        val repository = OnlineSearchRepositoryImpl(preferences = null)
        assertEquals("0:00", repository.formatDuration(0))
        assertEquals("0:00", repository.formatDuration(-5))
        assertEquals("0:09", repository.formatDuration(9))
        assertEquals("3:05", repository.formatDuration(185))
        assertEquals("10:00", repository.formatDuration(600))
    }
}
