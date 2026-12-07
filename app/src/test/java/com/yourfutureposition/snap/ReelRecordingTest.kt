package com.yourfutureposition.snap

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.yourfutureposition.TestCatalog
import com.yourfutureposition.ui.App
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.Screen
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.theme.AppTheme
import com.yourfutureposition.ui.theme.LocalAppColors
import kotlinx.coroutines.delay
import org.junit.Rule
import org.junit.Test

/**
 * Tanıtım videosu (Reels) için uygulamanın gerçek animasyonlarını kare kare kaydeder.
 *
 * Ekran 360×740 dp, 2x yoğunlukta (720×1480 piksel). Paparazzi 1000 pikselden büyük
 * kareleri küçülttüğü için her sahne 360×740'lık dört parça halinde ayrı ayrı çizilir;
 * zaman çizelgesi her seferinde aynı olduğundan parçalar birebir birleşir.
 * Çıktı: app/src/test/snapshots/videos/ (hareketli PNG). Videoyu `tools/reel/make_reel.py` kurar.
 *
 * Çalıştırma: `gradle :app:recordPaparazziDebug --tests '*ReelRecordingTest*'`
 */
class ReelRecordingTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = TILE_W, screenHeight = TILE_H, xdpi = 320, ydpi = 320, density = Density.XHIGH,
        ),
    )

    private val cat = TestCatalog.catalog
    private val itu get() = cat.university("istanbul-teknik-universitesi")!!
    private val ituCs get() = cat.program("istanbul-teknik-universitesi", "bilgisayar-muhendisligi")!!

    /**
     * Sahnenin bir parçasını kaydeder (tx, ty: 0 ya da 1). Aynı testte ikinci bir kayıtta
     * zamanlayıcılar ilerlemediği için her parça kendi testinde çizilir.
     */
    private fun record(tx: Int, ty: Int, durationMs: Long, still: Boolean = false, content: @Composable () -> Unit) {
        run {
            val view = ComposeView(paparazzi.context).apply {
                setContent {
                    AppTheme(dark = false, reduceMotion = still) {
                        Box(Modifier.fillMaxSize().clipToBounds()) {
                            Box(
                                Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                                    .offset(x = (-SCREEN_W_DP / 2 * tx).dp, y = (-SCREEN_H_DP / 2 * ty).dp)
                                    .requiredSize(SCREEN_W_DP.dp, SCREEN_H_DP.dp)
                                    .background(LocalAppColors.current.bg),
                            ) { content() }
                        }
                    }
                }
            }
            paparazzi.gif(view, "v", start = 0L, end = durationMs, fps = FPS)
        }
    }

    /** 1. Giriş: yaş çarkı döner, "Sınava hazırlanıyorum", 5 yıl sonrası. */
    private fun s1(tx: Int, ty: Int) = record(tx, ty, 5400) {
        val state = remember { AppState().apply { useCatalog(cat); setAge(16); horizon = 3 } }
        LaunchedEffect(Unit) {
            delay(500); state.setAge(18)
            delay(1000); state.nextProfileStep()
            delay(800); state.stageType = StageType.PREPARING
            delay(700); state.nextProfileStep()
            delay(600); state.horizon = 4
            delay(250); state.horizon = 5
            delay(650); state.nextProfileStep()
        }
        App(state)
    }

    /** 2. "itü" araması, bölüm seçimi, sonucun açılması ve yıl değiştirme. */
    private fun s2(tx: Int, ty: Int) = record(tx, ty, 8800) {
        val state = remember {
            AppState().apply {
                useCatalog(cat); setAge(18); stageType = StageType.PREPARING; horizon = 5
                goToProfileStep(2)
                showForPreview(null, null, Screen.UNIVERSITY)
            }
        }
        LaunchedEffect(Unit) {
            delay(500); state.universityQuery = "i"
            delay(150); state.universityQuery = "it"
            delay(150); state.universityQuery = "itü"
            delay(900); state.selectUniversity(itu)
            delay(1200); state.selectProgram(ituCs)
            delay(2700); state.horizon = 1
            delay(1100); state.horizon = 10
        }
        App(state)
    }

    /**
     * 3. Sonuç ekranında aşağı kaydırma: yıllara göre grafik ve maaşlar. Ekran animasyonları
     * kapalı; böylece ilk kare 2. sahnenin son karesiyle aynı olur (sayaç baştan saymaz).
     */
    private fun s3(tx: Int, ty: Int) = record(tx, ty, 4600, still = true) {
        val state = remember {
            AppState().apply {
                useCatalog(cat); setAge(18); stageType = StageType.PREPARING; horizon = 10
                showForPreview(itu, ituCs, Screen.RESULT)
            }
        }
        val scroll = rememberScrollState()
        LaunchedEffect(Unit) {
            delay(150); scroll.animateScrollTo(SCROLL_1, tween(1300, easing = Ease))
            delay(900); scroll.animateScrollTo(SCROLL_2, tween(1100, easing = Ease))
        }
        ResultScreen(state, scroll)
    }

    @Test fun s1_profile_t00() = s1(0, 0)
    @Test fun s1_profile_t01() = s1(0, 1)
    @Test fun s1_profile_t10() = s1(1, 0)
    @Test fun s1_profile_t11() = s1(1, 1)
    @Test fun s2_search_t00() = s2(0, 0)
    @Test fun s2_search_t01() = s2(0, 1)
    @Test fun s2_search_t10() = s2(1, 0)
    @Test fun s2_search_t11() = s2(1, 1)
    @Test fun s3_scroll_t00() = s3(0, 0)
    @Test fun s3_scroll_t01() = s3(0, 1)
    @Test fun s3_scroll_t10() = s3(1, 0)
    @Test fun s3_scroll_t11() = s3(1, 1)

    private companion object {
        const val FPS = 30
        const val SCREEN_W_DP = 360
        const val SCREEN_H_DP = 740
        const val TILE_W = SCREEN_W_DP // 2x yoğunlukta yarım ekran = 360 piksel
        const val TILE_H = SCREEN_H_DP
        const val SCROLL_1 = 1250
        const val SCROLL_2 = 2150
        val Ease = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    }
}
