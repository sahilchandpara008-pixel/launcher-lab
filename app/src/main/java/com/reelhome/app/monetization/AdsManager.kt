package com.reelhome.app.monetization

import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.ump.FormError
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Diagnostics only on SDK-recognized test devices. Never log IDs or ad content. */
internal fun traceTestAd(context: Context, result: String) {
    if (AdRequest.Builder().build().isTestDevice(context)) {
        android.util.Log.i("ReelTestAds", result)
    }
}

/**
 * Frequency limits for ads. Defaults are deliberately light; the admin
 * dashboard can change them through Supabase app_configuration.
 */
data class AdPolicy(
    val enabled: Boolean = true,
    val nativeEnabled: Boolean = true,
    val detailsEnabled: Boolean = false,
    val searchEnabled: Boolean = false,
    val searchAfterRows: Int = 2,
    val interstitialEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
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
    private val consentInformation: ConsentInformation by lazy { UserMessagingPlatform.getConsentInformation(context) }

    private val _policy = MutableStateFlow(AdPolicy())
    val policy: StateFlow<AdPolicy> = _policy.asStateFlow()

    private val _sdkReady = MutableStateFlow(false)
    private val consentGranted = MutableStateFlow(false)
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired = _privacyOptionsRequired.asStateFlow()
    private val _adsAllowed = MutableStateFlow(false)
    val adsAllowed = _adsAllowed.asStateFlow()

    private val interstitial = AdSlot<InterstitialAd>(SystemClock::elapsedRealtime)
    private val rewarded = AdSlot<RewardedAd>(SystemClock::elapsedRealtime)
    private var consentUpdating = false
    private var detailVisits = 0
    private var lastInterstitialAt: Long? = null
    private var interstitialsThisSession = 0

    // A pause can end without a screen change. Re-evaluate at the saved expiry.
    init {
        scope.launch {
            combine(_sdkReady, consentGranted, preferences.settings, _policy) { ready, granted, settings, policy ->
                if (ready && granted && policy.enabled) settings.adFreeUntil to policy else null
            }.distinctUntilChanged().collectLatest { state ->
                val until = state?.first
                _adsAllowed.value = false
                interstitial.reset()
                rewarded.reset()
                if (until == null) return@collectLatest
                delay((until - System.currentTimeMillis()).coerceAtLeast(0L))
                if (!consentInformation.canRequestAds()) return@collectLatest
                _adsAllowed.value = true
                preloadInterstitial()
                preloadRewarded()
            }
        }
    }

    fun updatePolicy(policy: AdPolicy) {
        _policy.value = policy
    }

    /** Runs the consent flow once per launch, then starts the SDK if allowed. */
    fun gatherConsent(activity: Activity) {
        if (consentUpdating || activity.isFinishing || activity.isDestroyed) return
        consentUpdating = true
        consentInformation.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (activity.isFinishing || activity.isDestroyed) {
                    finishConsent("activity-closed", null)
                } else {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                        finishConsent("form", error)
                    }
                }
            },
            { error -> finishConsent("update", error) }
        )
        // A previous session may already allow ads. Never override Google's response.
        refreshConsent()
    }

    private fun finishConsent(stage: String, error: FormError?) {
        consentUpdating = false
        if (error != null) {
            traceTestAd(context, "consent $stage error ${error.errorCode} ${consentReason(error.message)}")
        }
        refreshConsent()
        traceTestAd(context, "consent canRequestAds=${consentInformation.canRequestAds()}")
    }

    private fun refreshConsent() {
        _privacyOptionsRequired.value = consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        consentGranted.value = consentInformation.canRequestAds()
        if (consentGranted.value) startSdk()
    }

    fun showPrivacyOptions(activity: Activity) {
        if (consentUpdating) return
        consentUpdating = true
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { finishConsent("privacy", it) }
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
            traceTestAd(context, "SDK ready")
        }
    }

    /** Retry on real discovery activity, never in an automatic background loop. */
    fun prepareAds() {
        preloadInterstitial()
        preloadRewarded()
    }

    // -------------------------------------------------------------- interstitial

    private fun preloadInterstitial() {
        if (!policy.value.enabled || !policy.value.interstitialEnabled || policy.value.maxInterstitialsPerSession == 0) return
        if (!adsAllowed.value || !consentInformation.canRequestAds()) return
        val ticket = interstitial.begin() ?: return
        traceTestAd(context, "interstitial requested")
        InterstitialAd.load(context, BuildConfig.AD_UNIT_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    traceTestAd(context, "interstitial loaded")
                    if (adsAllowed.value) interstitial.loaded(ticket, ad)
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    traceTestAd(context, "interstitial failed ${error.code} ${adReason(error.message)}")
                    interstitial.failed(ticket)
                }
            })
    }

    /**
     * Call when the person leaves a title page (a natural break). Shows an
     * interstitial only when every frequency rule allows it, then continues.
     */
    fun onDetailsClosed(activity: Activity, onContinue: () -> Unit) {
        if (activity.isFinishing || activity.isDestroyed) return onContinue()
        detailVisits++
        val p = _policy.value
        preloadInterstitial()
        val dueByCount = detailVisits % p.interstitialEveryDetails == 0
        val dueByTime = lastInterstitialAt?.let { SystemClock.elapsedRealtime() - it >= p.interstitialMinIntervalMs } ?: true
        if (!p.enabled || !p.interstitialEnabled || !adsAllowed.value || !consentInformation.canRequestAds() || !dueByCount || !dueByTime || interstitialsThisSession >= p.maxInterstitialsPerSession) {
            onContinue()
            return
        }
        val ad = interstitial.take() ?: return onContinue()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastInterstitialAt = SystemClock.elapsedRealtime()
                interstitialsThisSession++
                traceTestAd(context, "interstitial shown")
            }
            override fun onAdDismissedFullScreenContent() {
                traceTestAd(context, "interstitial dismissed")
                preloadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                traceTestAd(context, "interstitial show failed")
                preloadInterstitial()
                onContinue()
            }
        }
        ad.show(activity)
    }

    // ------------------------------------------------------------------ rewarded

    private fun preloadRewarded() {
        if (!policy.value.enabled || !policy.value.rewardedEnabled) return
        if (!adsAllowed.value || !consentInformation.canRequestAds()) return
        val ticket = rewarded.begin() ?: return
        traceTestAd(context, "rewarded requested")
        RewardedAd.load(context, BuildConfig.AD_UNIT_REWARDED, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    traceTestAd(context, "rewarded loaded")
                    if (adsAllowed.value) rewarded.loaded(ticket, ad)
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    traceTestAd(context, "rewarded failed ${error.code} ${adReason(error.message)}")
                    rewarded.failed(ticket)
                }
            })
    }

    /** Optional: the person chooses to watch an ad for a few ad-free hours. */
    fun showRewardedForAdFreeTime(activity: Activity, onResult: (earned: Boolean) -> Unit) {
        if (activity.isFinishing || activity.isDestroyed || !policy.value.enabled || !policy.value.rewardedEnabled || !adsAllowed.value || !consentInformation.canRequestAds()) {
            onResult(false)
            return
        }
        val duration = policy.value.rewardedAdFreeMs
        val ad = rewarded.take()
        if (ad == null) {
            preloadRewarded()
            onResult(false)
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { traceTestAd(context, "rewarded shown") }
            override fun onAdDismissedFullScreenContent() {
                traceTestAd(context, "rewarded dismissed")
                if (!earned) preloadRewarded()
                onResult(earned)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                traceTestAd(context, "rewarded show failed")
                preloadRewarded()
                onResult(false)
            }
        }
        ad.show(activity) { _ ->
            traceTestAd(context, "rewarded earned")
            earned = true
            scope.launch {
                preferences.setAdFreeUntil(System.currentTimeMillis() + duration)
                Campaign.record(CampaignAction.REWARD)
            }
        }
    }
}
