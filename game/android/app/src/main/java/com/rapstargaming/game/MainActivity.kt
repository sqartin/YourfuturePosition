package com.rapstargaming.game

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Oyunun Android kabuğu. Oyunun kendisi `game/web` içinde yazılıdır ve tek bir index.html olarak
 * uygulamanın içine (assets/www) gömülür; internet gerekmez.
 *
 * Kabuğun işi: sayfayı tam ekran göstermek ve sayfanın yapamadığı şeyleri [Bridge] üzerinden
 * sağlamak (titreşim, reklam, kayıt yedeği, paylaşım, geri tuşu, çentik boşlukları).
 */
class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var prefs: SharedPreferences
    private lateinit var ads: Ads
    private lateinit var assetLoader: WebViewAssetLoader
    private var vibrator: Vibrator? = null

    /** Sayfa "hazırım" dedikten sonra true olur; önce JS çağrısı gönderilmez. */
    @Volatile
    private var pageReady = false

    /** Çentik/kamera deliği boşlukları, CSS pikseli: üst, sağ, alt, sol. */
    private var safeInsets = floatArrayOf(0f, 0f, 0f, 0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        prefs = getSharedPreferences("game", Context.MODE_PRIVATE)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        ads = Ads(this, object : Ads.Listener {
            override fun onRewardedClosed(tag: String, earned: Boolean) =
                js("window.__native&&window.__native.onRewarded&&window.__native.onRewarded(${JSONObject.quote(tag)},$earned)")

            override fun onInterstitialClosed(tag: String, shown: Boolean) =
                js("window.__native&&window.__native.onInterstitial&&window.__native.onInterstitial(${JSONObject.quote(tag)},$shown)")

            override fun onAdStateChanged() = pushAdState()
        })

        createWebView()
        hideSystemBars()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Geri tuşuna ne olacağına oyun karar verir (duraklat, menüye dön, çık).
                if (pageReady) js("window.__native&&window.__native.onBack&&window.__native.onBack()") else finish()
            }
        })

        ads.start()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView() {
        pageReady = false
        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#05060F"))
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isLongClickable = false
            isHapticFeedbackEnabled = false
            setOnLongClickListener { true }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                textZoom = 100
            }
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    assetLoader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    if (url.host == WebViewAssetLoader.DEFAULT_DOMAIN) return false
                    // Oyun sayfası dışındaki her bağlantı (ör. gizlilik politikası) tarayıcıda açılır.
                    openExternal(url)
                    return true
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    // Sistem belleği boşaltmak için sayfayı kapattıysa uygulama çökmesin: sayfayı yeniden kur.
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                    createWebView()
                    return true
                }
            }
            addJavascriptInterface(Bridge(), "AndroidBridge")
        }
        ViewCompat.setOnApplyWindowInsetsListener(webView) { _, insets ->
            val cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val d = resources.displayMetrics.density
            safeInsets = floatArrayOf(cut.top / d, cut.right / d, cut.bottom / d, cut.left / d)
            pushInsets()
            insets
        }
        setContentView(webView)
        webView.loadUrl("https://${WebViewAssetLoader.DEFAULT_DOMAIN}/assets/www/index.html")
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        js("window.__native&&window.__native.onPause&&window.__native.onPause()")
        webView.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        hideSystemBars()
        js("window.__native&&window.__native.onResume&&window.__native.onResume()")
    }

    override fun onDestroy() {
        ads.destroy()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
        super.onDestroy()
    }

    /** Sayfada JavaScript çalıştırır (her zaman ana iş parçacığında). */
    private fun js(code: String) {
        if (!pageReady) return
        webView.post { webView.evaluateJavascript(code, null) }
    }

    private fun pushInsets() {
        val (t, r, b, l) = safeInsets
        js("window.__native&&window.__native.onInsets&&window.__native.onInsets($t,$r,$b,$l)")
    }

    private fun pushAdState() {
        js(
            "window.__native&&window.__native.onAdState&&window.__native.onAdState(" +
                "${ads.rewardedReady},${ads.interstitialReady},${ads.privacyOptionsRequired})",
        )
    }

    private fun openExternal(url: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (_: Exception) {
            // Tarayıcı yoksa sessizce geç.
        }
    }

    private fun doHaptic(kind: String) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effect = when (kind) {
                    "tick" -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    "click" -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    "heavy" -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    "double" -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
                    "success" -> VibrationEffect.createWaveform(longArrayOf(0, 18, 60, 30), intArrayOf(0, 120, 0, 230), -1)
                    "fail" -> VibrationEffect.createWaveform(longArrayOf(0, 45, 50, 80), intArrayOf(0, 200, 0, 255), -1)
                    else -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                }
                v.vibrate(effect)
            } else {
                val ms = when (kind) {
                    "tick" -> 8L
                    "click" -> 14L
                    "heavy" -> 28L
                    "double" -> 16L
                    "success" -> 32L
                    "fail" -> 70L
                    else -> 10L
                }
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
            // Bazı cihazlarda titreşim servisi hata verebilir; oyun etkilenmesin.
        }
    }

    private fun doShare(text: String, pngDataUrl: String) {
        try {
            val send = Intent(Intent.ACTION_SEND)
            if (pngDataUrl.isNotEmpty()) {
                val dir = File(cacheDir, "shared").apply { mkdirs() }
                val file = File(dir, "share.png")
                file.writeBytes(Base64.decode(pngDataUrl.substringAfter("base64,"), Base64.DEFAULT))
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                send.type = "image/png"
                send.putExtra(Intent.EXTRA_STREAM, uri)
                send.clipData = ClipData.newRawUri(null, uri)
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                send.type = "text/plain"
            }
            send.putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(send, null))
        } catch (_: Exception) {
            // Paylaşım uygulaması yoksa sessizce geç.
        }
    }

    /**
     * Oyun sayfasının çağırabildiği metotlar (`window.AndroidBridge`). Yalnızca uygulamanın kendi
     * içindeki sayfa yüklenir; dış sayfalar tarayıcıda açıldığı için bu köprüye erişemez.
     * Metotlar arka plan iş parçacığında çağrılır; arayüze dokunanlar ana iş parçacığına geçer.
     */
    inner class Bridge {
        /** Sayfa açıldı ve `window.__native` dinleyicilerini kurdu. */
        @JavascriptInterface
        fun ready() {
            pageReady = true
            runOnUiThread {
                pushInsets()
                pushAdState()
            }
        }

        @JavascriptInterface
        fun appInfo(): String = JSONObject()
            .put("platform", "android")
            .put("version", BuildConfig.VERSION_NAME)
            .put("locale", Locale.getDefault().toLanguageTag())
            .put("testAds", BuildConfig.TEST_ADS)
            .put("sdk", Build.VERSION.SDK_INT)
            .toString()

        @JavascriptInterface
        fun haptic(kind: String) = runOnUiThread { doHaptic(kind) }

        /** Kayıt yedeği: WebView deposu silinse de ilerleme kaybolmasın diye uygulama tarafında da tutulur. */
        @JavascriptInterface
        fun saveState(json: String) {
            prefs.edit().putString("save", json).apply()
        }

        @JavascriptInterface
        fun loadState(): String = prefs.getString("save", "") ?: ""

        @JavascriptInterface
        fun rewardedReady(): Boolean = ads.rewardedReady

        @JavascriptInterface
        fun interstitialReady(): Boolean = ads.interstitialReady

        /** Sonuç `window.__native.onRewarded(tag, earned)` ile döner. */
        @JavascriptInterface
        fun showRewarded(tag: String) = runOnUiThread { ads.showRewarded(tag) }

        /** Sonuç `window.__native.onInterstitial(tag, shown)` ile döner. */
        @JavascriptInterface
        fun showInterstitial(tag: String) = runOnUiThread { ads.showInterstitial(tag) }

        @JavascriptInterface
        fun privacyOptionsRequired(): Boolean = ads.privacyOptionsRequired

        @JavascriptInterface
        fun showPrivacyOptions() = runOnUiThread { ads.showPrivacyOptions() }

        @JavascriptInterface
        fun share(text: String, pngDataUrl: String) = runOnUiThread { doShare(text, pngDataUrl) }

        @JavascriptInterface
        fun openUrl(url: String) = runOnUiThread {
            val uri = Uri.parse(url)
            if (uri.scheme == "https") openExternal(uri)
        }

        @JavascriptInterface
        fun exitApp() = runOnUiThread { moveTaskToBack(true) }
    }
}
