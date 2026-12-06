package com.example

import com.example.data.model.M3uParser
import com.example.data.model.RegionLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uParserTest {

    @Test
    fun `parses valid extinf entries and filters non-http urls`() {
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="KTN.ke" tvg-logo="https://example.com/ktn.png" group-title="News;General",KTN News
            #EXTVLCOPT:http-user-agent=Mozilla/5.0
            https://stream.example.com/ktn/index.m3u8
            #EXTINF:-1 tvg-logo="ftp://bad.logo/img.png" group-title="",Radio Channel
            rtmp://legacy.example.com/live/stream
            #EXTINF:-1 tvg-logo="http://example.com/citizen.png" group-title="Entertainment",Citizen TV, Kenya
            http://stream.example.com/citizen.m3u8
        """.trimIndent()

        val channels = M3uParser.parse("ke", sampleM3u)
        assertEquals(2, channels.size)

        assertEquals("KE", channels[0].countryCode)
        assertEquals("KTN News", channels[0].name)
        assertEquals("https://example.com/ktn.png", channels[0].logoUrl)
        assertEquals("News", channels[0].groupTitle)
        assertEquals("https://stream.example.com/ktn/index.m3u8", channels[0].streamUrl)

        assertEquals("Citizen TV, Kenya", channels[1].name)
        assertEquals("Entertainment", channels[1].groupTitle)
        assertEquals("http://stream.example.com/citizen.m3u8", channels[1].streamUrl)
    }

    @Test
    fun `drops invalid logo urls and defaults empty group`() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="not-a-url",Test TV
            https://example.com/test.m3u8
        """.trimIndent()

        val channels = M3uParser.parse("us", m3u)
        assertEquals(1, channels.size)
        assertNull(channels[0].logoUrl)
        assertEquals("General", channels[0].groupTitle)
    }

    @Test
    fun `maps country codes to expected regions`() {
        assertEquals(RegionLookup.REGION_AFRICA, RegionLookup.regionForCountryCode("ke"))
        assertEquals(RegionLookup.REGION_AMERICAS, RegionLookup.regionForCountryCode("US"))
        assertEquals(RegionLookup.REGION_EUROPE, RegionLookup.regionForCountryCode("GB"))
        assertEquals(RegionLookup.REGION_ASIA, RegionLookup.regionForCountryCode("JP"))
        assertEquals(RegionLookup.REGION_OCEANIA, RegionLookup.regionForCountryCode("AU"))
    }
}
