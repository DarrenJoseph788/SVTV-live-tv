package com.example.ads

import android.app.Activity
import android.content.Context
import com.example.data.local.UserPreferencesRepository
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ConsentUiState(
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val statusText: String = "Consent check pending"
)

class AdManager(
    private val appContext: Context,
    private val prefsRepo: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val adChangeMutex = Mutex()

    private var isMobileAdsInitialized = false
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false

    private val _consentState = MutableStateFlow(ConsentUiState())
    val consentState: StateFlow<ConsentUiState> = _consentState.asStateFlow()

    fun initializeConsentAndAds(activity: Activity) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    refreshConsentUiState(consentInfo)
                    if (consentInfo.canRequestAds()) {
                        initializeMobileAdsIfNeeded()
                    }
                }
            },
            { error ->
                _consentState.value = ConsentUiState(
                    canRequestAds = consentInfo.canRequestAds(),
                    isPrivacyOptionsRequired = consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
                    statusText = "Consent check unavailable: ${error.message}"
                )
                if (consentInfo.canRequestAds()) {
                    initializeMobileAdsIfNeeded()
                }
            }
        )

        if (consentInfo.canRequestAds()) {
            initializeMobileAdsIfNeeded()
        }
        refreshConsentUiState(consentInfo)
    }

    fun openConsentForm(activity: Activity, onResult: (String) -> Unit) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                refreshConsentUiState(consentInfo)
                if (consentInfo.privacyOptionsRequirementStatus ==
                    ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                ) {
                    UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                        refreshConsentUiState(consentInfo)
                        if (formError != null) {
                            onResult("Privacy form error: ${formError.message}")
                        } else {
                            onResult("Privacy preferences updated")
                        }
                    }
                } else {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        refreshConsentUiState(consentInfo)
                        if (formError != null) {
                            onResult("Consent form: ${formError.message}")
                        } else if (consentInfo.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED) {
                            onResult("Consent not required in your current region")
                        } else {
                            onResult("Consent preferences confirmed")
                        }
                    }
                }
            },
            { requestError ->
                onResult("Unable to reach UMP consent service: ${requestError.message}")
            }
        )
    }

    private fun refreshConsentUiState(consentInfo: ConsentInformation) {
        val statusLabel = when (consentInfo.consentStatus) {
            ConsentInformation.ConsentStatus.OBTAINED -> "Consent obtained"
            ConsentInformation.ConsentStatus.NOT_REQUIRED -> "Consent not required in region"
            ConsentInformation.ConsentStatus.REQUIRED -> "Consent required"
            else -> "Consent status unknown"
        }
        _consentState.value = ConsentUiState(
            canRequestAds = consentInfo.canRequestAds(),
            isPrivacyOptionsRequired = consentInfo.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
            statusText = statusLabel
        )
    }

    private fun initializeMobileAdsIfNeeded() {
        if (isMobileAdsInitialized) return
        isMobileAdsInitialized = true
        runCatching {
            MobileAds.initialize(appContext) {
                preloadInterstitial()
            }
        }
    }

    fun preloadInterstitial() {
        if (!isMobileAdsInitialized || !_consentState.value.canRequestAds) return
        if (isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            AdMobConstants.interstitialAdUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoadingInterstitial = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoadingInterstitial = false
                }
            }
        )
    }

    /**
     * Enforces: Interstitial at most once every 5 channel changes AND never within 2 minutes of the last one.
     */
    fun recordChannelChangeAndMaybeShowAd(
        activity: Activity?,
        onBeforeAdShow: () -> Unit,
        onAfterAdDismiss: () -> Unit
    ) {
        scope.launch {
            adChangeMutex.withLock {
                val snapshot = prefsRepo.getSnapshotOnce()
                val newCount = snapshot.channelChangesSinceAd + 1
                val now = System.currentTimeMillis()
                val elapsedSinceLast = now - snapshot.lastInterstitialShownAtMs
                val eligibleByCount = newCount >= AdMobConstants.INTERSTITIAL_EVERY_N_CHANNELS
                val eligibleByTime = snapshot.lastInterstitialShownAtMs == 0L ||
                    elapsedSinceLast >= AdMobConstants.INTERSTITIAL_MIN_INTERVAL_MS

                val ad = interstitialAd
                if (eligibleByCount && eligibleByTime && ad != null && activity != null && !activity.isFinishing) {
                    interstitialAd = null
                    prefsRepo.setAdFrequencyState(channelChanges = 0, lastShownAtMs = now)
                    onBeforeAdShow()
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            onAfterAdDismiss()
                            preloadInterstitial()
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            onAfterAdDismiss()
                            preloadInterstitial()
                        }
                    }
                    ad.show(activity)
                } else {
                    prefsRepo.setAdFrequencyState(
                        channelChanges = newCount,
                        lastShownAtMs = snapshot.lastInterstitialShownAtMs
                    )
                    if (ad == null) {
                        preloadInterstitial()
                    }
                }
            }
        }
    }
}
