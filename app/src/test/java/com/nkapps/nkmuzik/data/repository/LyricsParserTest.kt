package com.nkapps.nkmuzik.data.repository

import com.nkapps.nkmuzik.data.model.LrcLine
import com.nkapps.nkmuzik.data.model.LyricsData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class LyricsParserTest {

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

        val parsed = LyricsRepositoryImpl.parseLrc(lrc)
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
        val parsed = LyricsRepositoryImpl.parseLrc(lrc)

        assertEquals(2, parsed.size)
        assertEquals(10_000L, parsed[0].timestampMs)
        assertEquals("Nakarat satırı", parsed[0].text)
        assertEquals(40_000L, parsed[1].timestampMs)
        assertEquals("Nakarat satırı", parsed[1].text)
    }

    @Test
    fun parseLrc_emptyOrInvalidContentReturnsEmptyList() {
        assertTrue(LyricsRepositoryImpl.parseLrc("").isEmpty())
        assertTrue(LyricsRepositoryImpl.parseLrc("Sadece düz metin, zaman damgası yok").isEmpty())
        assertTrue(LyricsRepositoryImpl.parseLrc("[00:10.00]   ").isEmpty())
    }

    @Test
    fun cleanSearchTerm_stripsOfficialAndFeaturingNoise() {
        val cleaned = LyricsRepositoryImpl.cleanSearchTerm("Sezen Aksu - Gülümse (Official Video) feat. Sanatçı")
        assertTrue(cleaned.contains("Sezen Aksu"))
        assertTrue(cleaned.contains("Gülümse"))
        assertTrue(!cleaned.contains("Official", ignoreCase = true))
        assertTrue(!cleaned.contains("feat.", ignoreCase = true))
    }

    @Test
    fun parseTimedSubtitles_parsesWebVttAndXmlCaptions() {
        val vtt = """
            WEBVTT

            00:00:04.500 --> 00:00:08.000
            İlk <i>altyazı</i> satırı

            00:01:02.250 --> 00:01:05.000
            İkinci satır
        """.trimIndent()

        val vttLines = LyricsRepositoryImpl.parseTimedSubtitles(vtt)
        assertEquals(2, vttLines.size)
        assertEquals(4_500L, vttLines[0].timestampMs)
        assertEquals("İlk altyazı satırı", vttLines[0].text)
        assertEquals(62_250L, vttLines[1].timestampMs)
        assertEquals("İkinci satır", vttLines[1].text)

        val xml = """<transcript><text start="3.5" dur="2.0">Merhaba &amp; Hoşgeldin</text></transcript>"""
        val xmlLines = LyricsRepositoryImpl.parseTimedSubtitles(xml)
        assertEquals(1, xmlLines.size)
        assertEquals(3_500L, xmlLines[0].timestampMs)
        assertEquals("Merhaba & Hoşgeldin", xmlLines[0].text)
    }

    @Test
    fun readLocalLrcFile_loadsSiblingLrcNextToAudioFile() {
        val tempDir = createTempDirectory("nk_lrc_test").toFile()
        try {
            val audioFile = File(tempDir, "Gulumse.mp3").apply { writeText("fake-audio") }
            File(tempDir, "Gulumse.lrc").writeText("[00:02.00]Gülümse hadi gülümse")

            val result = LyricsRepositoryImpl.readLocalLrcFile(audioFile.absolutePath)
            assertNotNull(result)
            assertTrue(result!!.isSynced)
            assertEquals(1, result.lines.size)
            assertEquals(2_000L, result.lines[0].timestampMs)
            assertEquals("Gülümse hadi gülümse", result.lines[0].text)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun offlineCache_isSourceScopedAndSkipsEmptyResults() {
        val tempDir = createTempDirectory("nk_lyrics_cache_test").toFile()
        try {
            val keyLrcLib = LyricsRepositoryImpl.buildCacheKey("lrclib", "Dudu", "Tarkan", "dQw4w9WgXcQ")
            val keyOvh = LyricsRepositoryImpl.buildCacheKey("lyrics_ovh", "Dudu", "Tarkan", "dQw4w9WgXcQ")
            assertNotEquals(keyLrcLib, keyOvh)

            val sampleData = LyricsData(
                isSynced = true,
                lines = listOf(LrcLine(1000L, "Ağlama yar")),
                plainText = "Ağlama yar"
            )
            LyricsRepositoryImpl.writeCacheToDir(tempDir, keyLrcLib, sampleData)

            val loaded = LyricsRepositoryImpl.readCacheFromDir(tempDir, keyLrcLib)
            assertNotNull(loaded)
            assertEquals("Ağlama yar", loaded!!.lines.first().text)
            assertNull(LyricsRepositoryImpl.readCacheFromDir(tempDir, keyOvh))

            // Empty lyrics must not be cached
            LyricsRepositoryImpl.writeCacheToDir(tempDir, keyOvh, LyricsData())
            assertNull(LyricsRepositoryImpl.readCacheFromDir(tempDir, keyOvh))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
