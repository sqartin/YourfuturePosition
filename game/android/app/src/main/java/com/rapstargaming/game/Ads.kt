package com.rapstargaming.game

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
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

/**
 * AdMob reklamları: ödüllü (oyuncu kendi isteğiyle izler, karşılığında ödül alır) ve geçiş
 * (yalnızca oyun bittikten sonraki doğal aralarda).
 *
 * - Açılışta Google'ın izin penceresi (UMP) gerekiyorsa gösterilir; izin olmadan reklam istenmez.
 * - Ne zaman reklam gösterileceğine oyun karar verir; burada ek bir güvenlik sınırı vardır:
 *   iki geçiş reklamı arasında en az [MIN_INTERSTITIAL_GAP_MS] geçmelidir.
 * - Reklam yüklenemezse oyun hiçbir zaman bekletilmez: sonuç hemen "gösterilmedi" olarak döner.
 * - Tüm reklamlar gençlere uygun içerikle (T) sınırlıdır.
 *
 * Bütün metotlar ana iş parçacığında çağrılmalıdır; `...Ready` alanları her yerden okunabilir.
 */
class Ads(private val activity: ComponentActivity, private val listener: Listener) {

    interface Listener {
        fun onRewardedClosed(tag: String, earned: Boolean)
        fun onInterstitialClosed(tag: String, shown: Boolean)
        fun onAdStateChanged()
    }

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    var rewardedReady = false
        private set

    @Volatile
    var interstitialReady = false
        private set

    @Volatile
    var privacyOptionsRequired = false
        private set

    private var initStarted = false
    private var sdkReady = false
    private var destroyed = false
    private var showing = false

    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var rewardedLoadedAt = 0L
    private var rewardedRetry = 0

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var interstitialLoadedAt = 0L
    private var interstitialRetry = 0
    private var lastInterstitialAt = 0L

    /** Açılışta bir kez çağrılır. */
    fun start() {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    updatePrivacyOptions()
                    if (consent.canRequestAds()) initialize()
                }
            },
            { if (consent.canRequestAds()) initialize() },
        )
        // Önceki açılışta izin alındıysa beklemeden başla.
        if (consent.canRequestAds()) initialize()
        updatePrivacyOptions()
    }

    fun destroy() {
        destroyed = true
        main.removeCallbacksAndMessages(null)
        rewarded = null
        interstitial = null
    }

    fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            updatePrivacyOptions()
            if (consent.canRequestAds()) initialize()
        }
    }

    fun showRewarded(tag: String) {
        dropStale()
        val ad = rewarded
        if (ad == null || showing || !resumed()) {
            listener.onRewardedClosed(tag, false)
            loadRewarded()
            return
        }
        rewarded = null
        rewardedReady = false
        showing = true
        listener.onAdStateChanged()
        var earned = false
        var done = false
        val finish = {
            if (!done) {
                done = true
                showing = false
                listener.onRewardedClosed(tag, earned)
                loadRewarded()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = finish()
        }
        ad.show(activity) { earned = true }
    }

    fun showInterstitial(tag: String) {
        dropStale()
        val now = SystemClock.elapsedRealtime()
        val ad = interstitial
        val tooSoon = lastInterstitialAt != 0L && now - lastInterstitialAt < MIN_INTERSTITIAL_GAP_MS
        if (ad == null || showing || tooSoon || !resumed()) {
            listener.onInterstitialClosed(tag, false)
            loadInterstitial()
            return
        }
        interstitial = null
        interstitialReady = false
        showing = true
        listener.onAdStateChanged()
        var shown = false
        var done = false
        val finish = {
            if (!done) {
                done = true
                showing = false
                listener.onInterstitialClosed(tag, shown)
                loadInterstitial()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                shown = true
                lastInterstitialAt = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = finish()
        }
        ad.show(activity)
    }

    private fun resumed() = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    private fun updatePrivacyOptions() {
        val required =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (required != privacyOptionsRequired) {
            privacyOptionsRequired = required
            listener.onAdStateChanged()
        }
    }

    private fun initialize() {
        if (initStarted || destroyed) return
        initStarted = true
        val app = activity.applicationContext
        // Google'ın önerisi: başlatma ana iş parçacığını bekletmesin.
        Thread {
            MobileAds.initialize(app) {
                main.post {
                    if (destroyed) return@post
                    sdkReady = true
                    MobileAds.setRequestConfiguration(
                        RequestConfiguration.Builder()
                            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                            .build(),
                    )
                    loadRewarded()
                    loadInterstitial()
                }
            }
        }.start()
    }

    /** Google reklamları yaklaşık 1 saat sonra bayatlar; bayat reklamı at, yenisini iste. */
    private fun dropStale() {
        val now = SystemClock.elapsedRealtime()
        if (rewarded != null && now - rewardedLoadedAt > MAX_AGE_MS) {
            rewarded = null
            rewardedReady = false
            listener.onAdStateChanged()
        }
        if (interstitial != null && now - interstitialLoadedAt > MAX_AGE_MS) {
            interstitial = null
            interstitialReady = false
            listener.onAdStateChanged()
        }
    }

    private fun canLoad() = sdkReady && !destroyed && consent.canRequestAds()

    private fun loadRewarded() {
        if (!canLoad() || rewardedLoading || rewarded != null) return
        rewardedLoading = true
        RewardedAd.load(
            activity.applicationContext,
            BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedLoading = false
                    if (destroyed) return
                    rewarded = ad
                    rewardedLoadedAt = SystemClock.elapsedRealtime()
                    rewardedRetry = 0
                    rewardedReady = true
                    listener.onAdStateChanged()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedLoading = false
                    if (destroyed) return
                    // Arayı açarak yeniden dene: 15 sn, 30 sn, 1 dk ... en çok 5 dk.
                    main.postDelayed({ loadRewarded() }, retryDelay(rewardedRetry++))
                }
            },
        )
    }

    private fun loadInterstitial() {
        if (!canLoad() || interstitialLoading || interstitial != null) return
        interstitialLoading = true
        InterstitialAd.load(
            activity.applicationContext,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialLoading = false
                    if (destroyed) return
                    interstitial = ad
                    interstitialLoadedAt = SystemClock.elapsedRealtime()
                    interstitialRetry = 0
                    interstitialReady = true
                    listener.onAdStateChanged()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                    if (destroyed) return
                    main.postDelayed({ loadInterstitial() }, retryDelay(interstitialRetry++))
                }
            },
        )
    }

    private fun retryDelay(attempt: Int): Long = minOf(15_000L shl attempt.coerceAtMost(5), 300_000L)

    companion object {
        /** İki geçiş reklamı arasında en az bu kadar süre (oyunun kendi kuralına ek güvenlik sınırı). */
        const val MIN_INTERSTITIAL_GAP_MS = 60_000L

        private const val MAX_AGE_MS = 55 * 60_000L
    }
}
