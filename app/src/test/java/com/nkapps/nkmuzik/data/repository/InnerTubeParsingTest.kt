package com.nkapps.nkmuzik.data.repository

import okhttp3.OkHttpClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class InnerTubeParsingTest {

    private lateinit var repository: InnerTubeRepository

    @Before
    fun setUp() {
        repository = InnerTubeRepository(
            onlineSearchRepository = OnlineSearchRepositoryImpl(preferences = null),
            baseOkHttpClient = OkHttpClient()
        )
    }

    @Test
    fun `extractText concatenates runs array`() {
        val json = JSONObject("""{"runs":[{"text":"Tarkan"},{"text":" • "},{"text":"Kuzu Kuzu"}]}""")
        assertEquals("Tarkan • Kuzu Kuzu", repository.extractText(json))
    }

    @Test
    fun `extractText falls back to simpleText and handles null`() {
        val simple = JSONObject("""{"simpleText":"Albümler"}""")
        assertEquals("Albümler", repository.extractText(simple))
        assertEquals("", repository.extractText(null))
        assertEquals("", repository.extractText(JSONObject("{}")))
    }

    @Test
    fun `extractVideoIdFromItem resolves playlistItemData first`() {
        val item = JSONObject("""{"playlistItemData":{"videoId":"dQw4w9WgXcQ"}}""")
        assertEquals("dQw4w9WgXcQ", repository.extractVideoIdFromItem(item))
    }

    @Test
    fun `extractVideoIdFromItem resolves overlay watchEndpoint`() {
        val item = JSONObject(
            """
            {
              "overlay": {
                "musicItemHoverOverlayRenderer": {
                  "content": {
                    "musicPlayButtonRenderer": {
                      "playNavigationEndpoint": {
                        "watchEndpoint": { "videoId": "abcDEF12345" }
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent()
        )
        assertEquals("abcDEF12345", repository.extractVideoIdFromItem(item))
    }

    @Test
    fun `extractVideoIdFromItem resolves menu queueTarget and flexColumns fallback`() {
        val fromMenu = JSONObject(
            """
            {
              "menu": {
                "menuRenderer": {
                  "items": [
                    {
                      "menuServiceItemRenderer": {
                        "serviceEndpoint": {
                          "queueAddEndpoint": {
                            "queueTarget": { "videoId": "menuVid1234" }
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        )
        assertEquals("menuVid1234", repository.extractVideoIdFromItem(fromMenu))

        val fromFlex = JSONObject(
            """
            {
              "flexColumns": [
                {
                  "musicResponsiveListItemFlexColumnRenderer": {
                    "text": {
                      "runs": [
                        {
                          "text": "Song",
                          "navigationEndpoint": {
                            "watchEndpoint": { "videoId": "flexVid9876" }
                          }
                        }
                      ]
                    }
                  }
                }
              ]
            }
            """.trimIndent()
        )
        assertEquals("flexVid9876", repository.extractVideoIdFromItem(fromFlex))
        assertEquals("", repository.extractVideoIdFromItem(JSONObject("{}")))
    }

    @Test
    fun `extractThumbnail picks widest thumbnail from musicThumbnailRenderer`() {
        val thumbObj = JSONObject(
            """
            {
              "musicThumbnailRenderer": {
                "thumbnail": {
                  "thumbnails": [
                    {"url": "https://lh3.googleusercontent.com/small", "width": 60},
                    {"url": "https://lh3.googleusercontent.com/large", "width": 544},
                    {"url": "https://lh3.googleusercontent.com/medium", "width": 226}
                  ]
                }
              }
            }
            """.trimIndent()
        )
        assertEquals("https://lh3.googleusercontent.com/large", repository.extractThumbnail(thumbObj))
        assertEquals("", repository.extractThumbnail(null))
    }

    @Test
    fun `extractThumbnailFromItem falls back to thumbnailStack`() {
        val item = JSONObject(
            """
            {
              "thumbnailStack": {
                "thumbnails": [
                  {"url": "https://lh3.googleusercontent.com/first=w120-h120"},
                  {"url": "https://lh3.googleusercontent.com/best=w226-h226"}
                ]
              }
            }
            """.trimIndent()
        )
        val result = repository.extractThumbnailFromItem(item)
        assertTrue(result.contains("lh3.googleusercontent.com/best"))
    }

    @Test
    fun `normalizeArtistKey folds Turkish characters and diacritics`() {
        assertEquals("ibrahim tatlises", InnerTubeRepository.normalizeArtistKey("İbrahim Tatlıses"))
        assertEquals("muslum gurses", InnerTubeRepository.normalizeArtistKey("Müslüm Gürses"))
        assertEquals("sebnem ferah", InnerTubeRepository.normalizeArtistKey("Şebnem Ferah"))
        assertEquals("ceza", InnerTubeRepository.normalizeArtistKey("CEZA"))
    }

    @Test
    fun `isArtistNameMatch matches diacritics and rejects unrelated names`() {
        assertTrue(InnerTubeRepository.isArtistNameMatch("Ibrahim Tatlises", "İbrahim Tatlıses"))
        assertTrue(InnerTubeRepository.isArtistNameMatch("Ceza", "CEZA"))
        assertTrue(InnerTubeRepository.isArtistNameMatch("Mabel Matiz", "Mabel Matiz"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isArtistNameMatch("Tarkana", "Tarkan"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isArtistNameMatch("Random Mix Channel", "Sezen Aksu"))
    }

    @Test
    fun `isGenreOrMoodQuery detects real genres without misclassifying artists`() {
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Türkçe Pop"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Arabesk ve Fantezi"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Top 100"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Romantik"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Romance"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Egzersiz"))
        assertTrue(InnerTubeRepository.isGenreOrMoodQuery("Metal"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isGenreOrMoodQuery("Serap"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isGenreOrMoodQuery("Iggy Pop"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isGenreOrMoodQuery("A\$AP Rocky"))
    }

    @Test
    fun `compilation labels never match real artist or parse as artist`() {
        assertTrue(com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel("Tarkan En İyi 15 Şarkı"))
        org.junit.Assert.assertFalse(com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel("Tarkan"))
        org.junit.Assert.assertFalse(InnerTubeRepository.isArtistNameMatch("Tarkan", "Tarkan En İyi 15 Şarkı"))

        val parsed = com.nkapps.nkmuzik.utils.MediaTitleParser.parse(
            "Tarkan En İyi 15 Şarkı - Best Turkey Pop Remix",
            "Mix Channel"
        )
        org.junit.Assert.assertNotEquals("Tarkan En İyi 15 Şarkı", parsed.artist)
    }
}
