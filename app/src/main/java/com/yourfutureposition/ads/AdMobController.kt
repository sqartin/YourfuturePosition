package com.yourfutureposition.ads

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.yourfutureposition.BuildConfig

/**
 * AdMob geçiş (tam ekran) reklamı.
 *
 * - Açılışta Google'ın izin penceresi (UMP) gerekiyorsa gösterilir; izin olmadan reklam istenmez.
 * - Reklam yalnızca bölüm seçilip sonuca geçerken çıkar: ilk iki sonuç reklamsız, sonra en çok
 *   [RESULTS_PER_AD] sonuçta bir ve en az [MIN_GAP_MS] arayla.
 * - Kullanıcı 18 yaşından küçükse kişiselleştirilmiş reklam istenmez; tüm reklamlar gençlere
 *   uygun içerikle (T) sınırlıdır.
 */
class AdMobController(
    private val activity: ComponentActivity,
    private val age: () -> Int?,
) : AdController {

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)

    override var privacyOptionsRequired by mutableStateOf(false)
        private set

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

    override fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            updatePrivacyOptions()
            if (consent.canRequestAds()) initialize()
        }
    }

    override fun prepare() = load()

    override fun beforeResult(proceed: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        // Reklam açılırken gelen ikinci dokunuşu yok say. Reklam gerçekten açıksa ekranı kapattığı
        // için dokunuş gelmez; 2 saniyeden sonra gelen dokunuş takılmayı önlemek için geçer.
        if (Session.showing && now - Session.showingSince < 2_000) return
        Session.showing = false
        val loaded = Session.ad
        val due = Session.resultsSinceAd >= RESULTS_PER_AD - 1 &&
            (Session.lastShownAt == 0L || now - Session.lastShownAt >= MIN_GAP_MS)
        Session.resultsSinceAd++

        // Yaş grubu değiştiyse ya da reklam bayatladıysa bu reklamı kullanma.
        if (loaded != null && (Session.loadedUnder18 != under18() || now - Session.loadedAt > MAX_AGE_MS)) {
            Session.ad = null
            load()
        }
        val ad = Session.ad
        val visible = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        if (ad == null || !due || !visible) {
            if (ad == null) load()
            proceed()
            return
        }

        Session.ad = null
        Session.showing = true
        Session.showingSince = now
        var done = false
        val next = {
            if (!done) {
                done = true
                Session.showing = false
                proceed()
                load()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                Session.lastShownAt = SystemClock.elapsedRealtime()
                Session.resultsSinceAd = 0
            }

            override fun onAdDismissedFullScreenContent() = next()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = next()
        }
        ad.show(activity)
    }

    private fun updatePrivacyOptions() {
        privacyOptionsRequired =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun under18(): Boolean = (age() ?: 0) in 1..17

    private fun initialize() {
        if (Session.initStarted) return
        Session.initStarted = true
        val app = activity.applicationContext
        val main = Handler(Looper.getMainLooper())
        // Google'ın önerisi: başlatma ana iş parçacığını bekletmesin.
        Thread {
            MobileAds.initialize(app) {
                main.post {
                    Session.ready = true
                    if (age() != null) load()
                }
            }
        }.start()
    }

    private fun load() {
        if (!Session.ready || Session.loading || Session.ad != null || !consent.canRequestAds()) return
        Session.loading = true
        val under = under18()
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                .setTagForUnderAgeOfConsent(
                    if (under) RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
                    else RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED,
                )
                .build(),
        )
        InterstitialAd.load(
            activity.applicationContext,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Session.loading = false
                    Session.ad = ad
                    Session.loadedUnder18 = under
                    Session.loadedAt = SystemClock.elapsedRealtime()
                }

                // Başarısızsa tekrar denemek için sonraki bölüm ekranını ya da sonucu bekle.
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Session.loading = false
                }
            },
        )
    }

    /** Ekran dönse de (Activity yeniden kurulsa da) korunan oturum bilgisi. */
    private object Session {
        var initStarted = false
        var ready = false
        var loading = false
        var ad: InterstitialAd? = null
        var loadedUnder18 = false
        var loadedAt = 0L
        var lastShownAt = 0L
        var resultsSinceAd = 0
        var showing = false
        var showingSince = 0L
    }

    companion object {
        /** Kaç sonuçta bir reklam (3: üçüncü sonuçta ilk reklam, sonra her üç sonuçta bir). */
        const val RESULTS_PER_AD = 3

        /** İki reklam arasında en az bu kadar süre. */
        const val MIN_GAP_MS = 90_000L

        /** Google geçiş reklamları 1 saat sonra bayatlar. */
        private const val MAX_AGE_MS = 55 * 60_000L
    }
}
