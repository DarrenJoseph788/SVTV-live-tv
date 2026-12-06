package com.example

import com.example.data.model.ChannelMerger
import com.example.data.model.FamelackParser
import com.example.data.model.ParsedChannelCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FamelackAndMergerTest {

    @Test
    fun `parses famelack json defensively with iptv_urls and youtube_urls`() {
        val rawJson = """
            [
              {
                "nanoid": "abc123",
                "name": "Citizen TV",
                "iptv_urls": ["https://stream.example.com/citizen.m3u8"],
                "youtube_urls": ["https://www.youtube.com/watch?v=dQw4w9WgXcQ"],
                "logo": "https://img.example.com/citizen.png",
                "category": "news",
                "unknown_future_field": 42
              },
              {
                "name": "NTV Kenya",
                "iptv_urls": [],
                "youtube_urls": ["https://www.youtube.com/channel/UCekb_m1_fakeChannelId123/live"]
              },
              {
                "name": "Broken Empty Channel",
                "iptv_urls": [],
                "youtube_urls": []
              }
            ]
        """.trimIndent()

        val parsed = FamelackParser.parse(rawJson)
        assertEquals(2, parsed.size)

        assertEquals("Citizen TV", parsed[0].name)
        assertEquals("News", parsed[0].groupTitle)
        assertEquals("https://img.example.com/citizen.png", parsed[0].logoUrl)
        assertEquals(listOf("https://stream.example.com/citizen.m3u8"), parsed[0].hlsUrls)
        assertEquals("dQw4w9WgXcQ", parsed[0].youtubeRefs.first().videoId)

        assertEquals("NTV Kenya", parsed[1].name)
        assertEquals("General", parsed[1].groupTitle)
        assertTrue(parsed[1].hlsUrls.isEmpty())
        assertEquals("UCekb_m1_fakeChannelId123", parsed[1].youtubeRefs.first().channelId)
    }

    @Test
    fun `normalizes names by stripping tv, hd, and punctuation`() {
        assertEquals("citizen", ChannelMerger.normalizeName("Citizen TV"))
        assertEquals("citizen", ChannelMerger.normalizeName("Citizen-TV HD"))
        assertEquals("citizen", ChannelMerger.normalizeName("Citizen TV (720p)"))
        assertEquals("ktnnews", ChannelMerger.normalizeName("KTN News HD"))
    }

    @Test
    fun `merges iptv-org and famelack channels preferring hls and keeping youtube fallback`() {
        val iptvOrg = listOf(
            ParsedChannelCandidate(
                name = "KTN News HD",
                logoUrl = null,
                groupTitle = "General",
                hlsUrls = listOf("https://iptv.example.com/ktn.m3u8"),
                youtubeRefs = emptyList(),
                sourceTag = "iptv-org"
            )
        )
        val famelack = listOf(
            ParsedChannelCandidate(
                name = "KTN News",
                logoUrl = "https://famelack.example.com/ktn.png",
                groupTitle = "News",
                hlsUrls = listOf("https://famelack.example.com/ktn.m3u8"),
                youtubeRefs = listOf(
                    FamelackParser.parseYouTubeRef("https://www.youtube.com/watch?v=9bZkp7q19f0")!!
                ),
                sourceTag = "famelack"
            ),
            ParsedChannelCandidate(
                name = "TV47",
                logoUrl = "https://famelack.example.com/tv47.png",
                groupTitle = "Entertainment",
                hlsUrls = emptyList(),
                youtubeRefs = listOf(
                    FamelackParser.parseYouTubeRef("https://youtu.be/kJQP7kiw5Fk")!!
                ),
                sourceTag = "famelack"
            )
        )

        val merged = ChannelMerger.merge("ke", iptvOrg, famelack)
        assertEquals(2, merged.size)

        val ktn = merged[0]
        assertEquals("https://iptv.example.com/ktn.m3u8", ktn.streamUrl)
        assertEquals(
            listOf("https://iptv.example.com/ktn.m3u8", "https://famelack.example.com/ktn.m3u8"),
            ktn.allHlsUrls()
        )
        assertEquals("9bZkp7q19f0", ktn.youtubeVideoId)
        assertEquals("https://famelack.example.com/ktn.png", ktn.logoUrl)
        assertEquals("News", ktn.groupTitle)
        assertFalse(ktn.isYoutubeOnly)

        val tv47 = merged[1]
        assertEquals("", tv47.streamUrl)
        assertEquals("kJQP7kiw5Fk", tv47.youtubeVideoId)
        assertTrue(tv47.isYoutubeOnly)
        assertNull(tv47.youtubeChannelId)
    }

    @Test
    fun `parses youtube handles, embed live_stream channel queries, and camelCase fields`() {
        val rawJson = """
            [
              {
                "name": "Citizen TV",
                "youtubeUrls": ["https://www.youtube.com/@CitizenTVKenya"],
                "category": "News"
              },
              {
                "name": "KTN Home",
                "youtube_urls": ["https://www.youtube.com/embed/live_stream?channel=UCkW9mX7sZ3pL8yN2qR4tV1A"],
                "iptvUrls": []
              }
            ]
        """.trimIndent()

        val parsed = FamelackParser.parse(rawJson)
        assertEquals(2, parsed.size)

        assertEquals("Citizen TV", parsed[0].name)
        assertNull(parsed[0].youtubeRefs[0].videoId)
        assertEquals("https://www.youtube.com/@CitizenTVKenya", parsed[0].youtubeRefs[0].pageUrl)

        assertEquals("KTN Home", parsed[1].name)
        assertNull(parsed[1].youtubeRefs[0].videoId)
        assertEquals("UCkW9mX7sZ3pL8yN2qR4tV1A", parsed[1].youtubeRefs[0].channelId)
    }
}
