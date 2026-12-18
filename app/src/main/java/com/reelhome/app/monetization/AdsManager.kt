package com.reelhome.app.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.reelhome.app.BuildConfig
import com.reelhome.app.data.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Frequency limits for ads. Defaults are deliberately light; the admin
 * dashboard can change them through Supabase app_configuration.
 */
data class AdPolicy(
    /** A native "Sponsored" card after every N home rows. */
    val nativeEveryRows: Int = 4,
    /** Interstitial at most every N title-detail visits... */
    val interstitialEveryDetails: Int = 4,
    /** ...and never more often than this. */
    val interstitialMinIntervalMs: Long = 4 * 60 * 1000L,
    val maxInterstitialsPerSession: Int = 3,
    /** Ad-free time a rewarded ad buys. */
    val rewardedAdFreeMs: Long = 2 * 60 * 60 * 1000L
)

/**
 * Owns consent (Google UMP), SDK start-up and full-screen ads. Ads only show
 * inside the discovery app at natural breaks: never at startup, never on the
 * home screen, never over other apps, and never tied to the launcher choice.
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val started = AtomicBoolean(false)
    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)

    private val _policy = MutableStateFlow(AdPolicy())
    val policy: StateFlow<AdPolicy> = _policy.asStateFlow()

    private val _sdkReady = MutableStateFlow(false)
    private val now = MutableStateFlow(System.currentTimeMillis())

    /** True when ads may be requested: consent obtained, not premium, no ad-free time left. */
    val adsAllowed: StateFlow<Boolean> = combine(_sdkReady, preferences.settings, now) { ready, settings, time ->
        ready && !settings.isPremium && settings.adFreeUntil < time
    }.stateIn(scope, SharingStarted.Eagerly, false)

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var detailVisits = 0
    private var lastInterstitialAt = 0L
    private var interstitialsThisSession = 0

    fun updatePolicy(policy: AdPolicy) {
        _policy.value = policy
    }

    /** Runs the consent flow once per launch, then starts the SDK if allowed. */
    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    if (consentInformation.canRequestAds()) startSdk()
                }
            },
            { _ -> if (consentInformation.canRequestAds()) startSdk() }
        )
        if (consentInformation.canRequestAds()) startSdk()
    }

    val privacyOptionsRequired: Boolean
        get() = consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> }
    }

    private fun startSdk() {
        if (!started.compareAndSet(false, true)) return
        if (BuildConfig.ADMOB_TEST_DEVICE_ID.isNotBlank()) {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder().setTestDeviceIds(listOf(BuildConfig.ADMOB_TEST_DEVICE_ID)).build()
            )
        }
        MobileAds.initialize(context) {
            _sdkReady.value = true
            preloadInterstitial()
            preloadRewarded()
        }
    }

    fun refreshClock() {
        now.value = System.currentTimeMillis()
    }

    // -------------------------------------------------------------- interstitial

    private fun preloadInterstitial() {
        InterstitialAd.load(context, BuildConfig.AD_UNIT_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
            })
    }

    /**
     * Call when the person leaves a title page (a natural break). Shows an
     * interstitial only when every frequency rule allows it, then continues.
     */
    fun onDetailsClosed(activity: Activity, onContinue: () -> Unit) {
        refreshClock()
        detailVisits++
        val p = _policy.value
        val ad = interstitial
        val dueByCount = detailVisits % p.interstitialEveryDetails == 0
        val dueByTime = System.currentTimeMillis() - lastInterstitialAt >= p.interstitialMinIntervalMs
        if (!adsAllowed.value || ad == null || !dueByCount || !dueByTime || interstitialsThisSession >= p.maxInterstitialsPerSession) {
            onContinue()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preloadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                preloadInterstitial()
                onContinue()
            }
        }
        lastInterstitialAt = System.currentTimeMillis()
        interstitialsThisSession++
        ad.show(activity)
    }

    // ------------------------------------------------------------------ rewarded

    private fun preloadRewarded() {
        RewardedAd.load(context, BuildConfig.AD_UNIT_REWARDED, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null }
            })
    }

    val rewardedReady: Boolean get() = rewarded != null && _sdkReady.value

    /** Optional: the person chooses to watch an ad for a few ad-free hours. */
    fun showRewardedForAdFreeTime(activity: Activity, onResult: (earned: Boolean) -> Unit) {
        val ad = rewarded
        if (ad == null) {
            preloadRewarded()
            onResult(false)
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                preloadRewarded()
                onResult(earned)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                preloadRewarded()
                onResult(false)
            }
        }
        ad.show(activity) { _ ->
            earned = true
            scope.launch {
                preferences.setAdFreeUntil(System.currentTimeMillis() + _policy.value.rewardedAdFreeMs)
                refreshClock()
            }
        }
    }
}
