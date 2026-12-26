package com.nkapps.nkmuzik.data.repository

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    private val repository = LyricsRepositoryImpl(OkHttpClient())

    @Test
    fun parseLrc_parsesTimestampsSkipsMetadataAndSortsChronologically() {
        val lrc = """
            [ar:Tarkan]
            [ti:Dudu]
            [al:Dudu]
            [00:15.50]İkinci satır
            [00:05.2]İlk satır
            [01:02.125]Üçüncü satır
        """.trimIndent()

        val parsed = repository.parseLrc(lrc)
        assertEquals(3, parsed.size)
        assertEquals(5_200L, parsed[0].timestampMs)
        assertEquals("İlk satır", parsed[0].text)
        assertEquals(15_500L, parsed[1].timestampMs)
        assertEquals("İkinci satır", parsed[1].text)
        assertEquals(62_125L, parsed[2].timestampMs)
        assertEquals("Üçüncü satır", parsed[2].text)
    }

    @Test
    fun parseLrc_supportsMultipleTimestampsOnSingleLine() {
        val lrc = "[00:10.00][00:40.00]Nakarat satırı"
        val parsed = repository.parseLrc(lrc)

        assertEquals(2, parsed.size)
        assertEquals(10_000L, parsed[0].timestampMs)
        assertEquals("Nakarat satırı", parsed[0].text)
        assertEquals(40_000L, parsed[1].timestampMs)
        assertEquals("Nakarat satırı", parsed[1].text)
    }

    @Test
    fun parseLrc_emptyOrInvalidContentReturnsEmptyList() {
        assertTrue(repository.parseLrc("").isEmpty())
        assertTrue(repository.parseLrc("Sadece düz metin, zaman damgası yok").isEmpty())
        assertTrue(repository.parseLrc("[00:10.00]   ").isEmpty())
    }

    @Test
    fun cleanSearchTerm_stripsOfficialAndFeaturingNoise() {
        val cleaned = repository.cleanSearchTerm("Sezen Aksu - Gülümse (Official Video) feat. Sanatçı")
        assertTrue(cleaned.contains("Sezen Aksu"))
        assertTrue(cleaned.contains("Gülümse"))
        assertTrue(!cleaned.contains("Official", ignoreCase = true))
        assertTrue(!cleaned.contains("feat.", ignoreCase = true))
    }
}
