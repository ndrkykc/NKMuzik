package com.nkapps.nkmuzik.ui.search

import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchCacheCodecTest {

    private fun sampleTrack(id: String, artist: String = "Tarkan", title: String = "Şarkı $id") =
        OnlineSearchResultDto(
            videoId = id,
            title = title,
            uploaderName = artist,
            durationString = "3:30",
            thumbnailUrl = "https://img.youtube.com/vi/$id/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=$id"
        )

    @Test
    fun `encodeDto and decodeDto round trip preserves all fields`() {
        val original = sampleTrack("abc12345678", artist = "Müslüm Gürses", title = "Nilüfer (Live)")
        val encoded = SearchCacheCodec.encodeDto(original)
        val decoded = SearchCacheCodec.decodeDto(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun `decodeDto returns null for blank or malformed input`() {
        assertNull(SearchCacheCodec.decodeDto(""))
        assertNull(SearchCacheCodec.decodeDto("   "))
        assertNull(SearchCacheCodec.decodeDto("only___PROP___two"))
    }

    @Test
    fun `mixDetailData round trip preserves seedTrack and tracks`() {
        val seed = sampleTrack("seed0000001")
        val tracks = listOf(seed, sampleTrack("trk00000002", artist = "Sezen Aksu"))
        val mix = MixDetailData(
            title = "Tarkan Radyosu",
            subtitle = "Benzer parçalar",
            thumbnailUrl = seed.thumbnailUrl,
            seedTrack = seed,
            tracks = tracks
        )

        val encoded = SearchCacheCodec.encodeMixDetailData(mix)
        val decoded = SearchCacheCodec.decodeMixDetailData(encoded)

        assertEquals(mix, decoded)
        assertEquals("", SearchCacheCodec.encodeMixDetailData(null))
        assertNull(SearchCacheCodec.decodeMixDetailData("corrupted"))
    }

    @Test
    fun `youTubeMixSections and moodSectionsMap round trip cleanly`() {
        val s1 = YouTubeMixSection(
            id = "mix_1",
            title = "Enerjik Mix",
            subtitle = "Hızlı tempo",
            thumbnailUrl = "https://example.com/1.jpg",
            seedTrack = sampleTrack("id1"),
            tracks = listOf(sampleTrack("id1"), sampleTrack("id2"))
        )
        val map = mapOf("Enerjik" to listOf(s1))

        val encoded = SearchCacheCodec.encodeMoodSectionsMap(map)
        val decoded = SearchCacheCodec.decodeMoodSectionsMap(encoded)

        assertEquals(1, decoded.size)
        assertEquals(listOf(s1), decoded["Enerjik"])
        assertTrue(SearchCacheCodec.decodeMoodSectionsMap("").isEmpty())
    }

    @Test
    fun `artistMixItems round trip preserves artistName and tracks`() {
        val item = ArtistMixItem(
            id = "artist_1",
            artistName = "Duman",
            title = "Duman Mix",
            thumbnailUrl = "https://example.com/duman.jpg",
            seedTrack = sampleTrack("d1", artist = "Duman"),
            tracks = listOf(sampleTrack("d1", artist = "Duman"), sampleTrack("d2", artist = "Mor ve Ötesi"))
        )

        val decoded = SearchCacheCodec.decodeArtistMixItems(SearchCacheCodec.encodeArtistMixItems(listOf(item)))
        assertEquals(listOf(item), decoded)
        assertTrue(SearchCacheCodec.decodeArtistMixItems("").isEmpty())
    }

    @Test
    fun `buildRadioTrackList interleaves 1 seed artist with 2 other artists and caps at 20`() {
        val seedTracks = (1..10).map { sampleTrack("seed_$it", artist = "Tarkan") }
        val otherTracks = (1..20).map { sampleTrack("other_$it", artist = "Sanatçı $it") }

        val radio = SearchCacheCodec.buildRadioTrackList("Tarkan", seedTracks + otherTracks + seedTracks)

        assertEquals(20, radio.size)
        assertEquals(20, radio.map { it.videoId }.distinct().size)
        assertEquals("seed_1", radio[0].videoId)
        assertEquals("other_1", radio[1].videoId)
        assertEquals("other_2", radio[2].videoId)
        assertEquals("seed_2", radio[3].videoId)
    }
}
