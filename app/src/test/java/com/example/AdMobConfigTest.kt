package com.example

import com.example.ads.AdMobConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobConfigTest {

    @Test
    fun `defaults resolve to official Google AdMob test IDs when not overridden`() {
        assertEquals(AdMobConstants.TEST_APP_ID, AdMobConstants.appId)
        assertEquals(AdMobConstants.TEST_BANNER_AD_UNIT_ID, AdMobConstants.bannerAdUnitId)
        assertEquals(AdMobConstants.TEST_INTERSTITIAL_AD_UNIT_ID, AdMobConstants.interstitialAdUnitId)
        assertFalse(AdMobConstants.isFullyConnectedToAccount)
    }

    @Test
    fun `masks AdMob publisher ID cleanly for display`() {
        val masked = AdMobConstants.maskIdForDisplay("ca-app-pub-1234567890123456~9876543210")
        assertTrue(masked.startsWith("ca-app-pub-1234"))
        assertTrue(masked.endsWith("~9876543210"))
    }
}
