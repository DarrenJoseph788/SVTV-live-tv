package com.example.ads

import com.example.BuildConfig

object AdMobConstants {
    // Google AdMob official TEST IDs (safe fallback defaults)
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    const val INTERSTITIAL_EVERY_N_CHANNELS = 5
    const val INTERSTITIAL_MIN_INTERVAL_MS = 2L * 60L * 1000L // 2 minutes

    private val appIdRegex = Regex("""^ca-app-pub-\d{10,}~\d{6,}$""")
    private val adUnitIdRegex = Regex("""^ca-app-pub-\d{10,}/\d{6,}$""")

    val appId: String
        get() = BuildConfig.ADMOB_APP_ID.trim().ifBlank { TEST_APP_ID }

    val bannerAdUnitId: String
        get() = BuildConfig.ADMOB_BANNER_AD_UNIT_ID.trim().ifBlank { TEST_BANNER_AD_UNIT_ID }

    val interstitialAdUnitId: String
        get() = BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID.trim().ifBlank { TEST_INTERSTITIAL_AD_UNIT_ID }

    val isUsingLiveAppId: Boolean
        get() = appId != TEST_APP_ID && appIdRegex.matches(appId)

    val isUsingLiveBanner: Boolean
        get() = bannerAdUnitId != TEST_BANNER_AD_UNIT_ID && adUnitIdRegex.matches(bannerAdUnitId)

    val isUsingLiveInterstitial: Boolean
        get() = interstitialAdUnitId != TEST_INTERSTITIAL_AD_UNIT_ID && adUnitIdRegex.matches(interstitialAdUnitId)

    val isFullyConnectedToAccount: Boolean
        get() = isUsingLiveAppId && isUsingLiveBanner && isUsingLiveInterstitial

    val isPartiallyConnected: Boolean
        get() = (appId != TEST_APP_ID || bannerAdUnitId != TEST_BANNER_AD_UNIT_ID || interstitialAdUnitId != TEST_INTERSTITIAL_AD_UNIT_ID) &&
            !isFullyConnectedToAccount

    fun maskIdForDisplay(id: String): String {
        val separatorIdx = id.indexOfFirst { it == '~' || it == '/' }
        if (separatorIdx <= 15 || separatorIdx >= id.lastIndex - 3) return id
        val prefix = id.substring(0, 15)
        val suffix = id.substring(separatorIdx)
        return "$prefix...$suffix"
    }
}
