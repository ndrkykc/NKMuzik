package com.nkapps.nkmuzik.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningStatsCalculatorTest {

    @Test
    fun compute_ranksTopTracksAndAggregatesTopArtists() {
        val playCounts = mapOf(
            "t1" to 12,
            "t2" to 8,
            "t3" to 5,
            "unknown_id" to 3
        )
        val known = listOf(
            StatsTrackMetadata("t1", "Dudu", "Tarkan"),
            StatsTrackMetadata("t2", "Kuzu Kuzu", "tarkan"),
            StatsTrackMetadata("t3", "Gülümse", "Sezen Aksu")
        )

        val state = ListeningStatsCalculator.compute(
            playCounts = playCounts,
            knownTracks = known,
            localTrackCount = 42,
            favoriteCount = 10,
            playlistCount = 4
        )

        assertFalse(state.isLoading)
        assertEquals(28, state.totalPlays)
        assertEquals(42, state.localTrackCount)
        assertEquals(10, state.favoriteCount)
        assertEquals(4, state.playlistCount)

        assertEquals(3, state.topTracks.size)
        assertEquals("Dudu", state.topTracks[0].title)
        assertEquals(12, state.topTracks[0].playCount)

        assertEquals(2, state.topArtists.size)
        assertEquals("Tarkan", state.topArtists[0].artist)
        assertEquals(20, state.topArtists[0].totalPlays)
        assertEquals("Sezen Aksu", state.topArtists[1].artist)
        assertEquals(5, state.topArtists[1].totalPlays)
    }

    @Test
    fun compute_handlesEmptyPlayCountsGracefully() {
        val state = ListeningStatsCalculator.compute(
            playCounts = emptyMap(),
            knownTracks = emptyList(),
            localTrackCount = 0,
            favoriteCount = 0,
            playlistCount = 0
        )

        assertFalse(state.isLoading)
        assertEquals(0, state.totalPlays)
        assertTrue(state.topTracks.isEmpty())
        assertTrue(state.topArtists.isEmpty())
    }
}
