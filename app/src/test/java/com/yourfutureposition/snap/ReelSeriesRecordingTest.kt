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
import com.yourfutureposition.data.Program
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
 * Tanıtım videosu serisi (7 kısa video) için sahneler. Kayıt düzeni [ReelRecordingTest] ile aynı:
 * 360×740 dp ekran, 2x yoğunluk, her sahne dört parça, her parça kendi testinde.
 * Yazılardaki rakamlar için [ReelSeriesDataTest] de çalışmalı. Videoları `tools/reel/make_series.py` kurar.
 *
 * Çalıştırma: `gradle :app:recordPaparazziDebug --tests '*ReelSeries*'`
 */
class ReelSeriesRecordingTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = TILE_W, screenHeight = TILE_H, xdpi = 320, ydpi = 320, density = Density.XHIGH,
        ),
    )

    private val cat = TestCatalog.catalog
    private fun program(university: String, department: String): Program = cat.program(university, department)!!

    private fun record(tx: Int, ty: Int, durationMs: Long, dark: Boolean = false, content: @Composable () -> Unit) {
        val view = ComposeView(paparazzi.context).apply {
            setContent {
                AppTheme(dark = dark, reduceMotion = false) {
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

    /**
     * Sonuç ekranı açılır (sayaç sayar); sonra sırayla yıl değişir ve/veya aşağı kaydırılır.
     * [steps]: (bekleme ms, yeni yıl ya da null, kaydırma pikseli ya da null). Kaydırma 1100 ms sürer,
     * sonraki bekleme o bitince başlar. Videoda anlatılan satır Instagram'ın alt yazı alanının üstünde
     * kalsın diye liste önce biraz yukarı kaydırılır.
     */
    private fun result(
        tx: Int, ty: Int, durationMs: Long, p: Program, dark: Boolean = false,
        steps: List<Triple<Long, Int?, Int?>>, setup: AppState.() -> Unit,
    ) = record(tx, ty, durationMs, dark) {
        val state = remember {
            AppState().apply { useCatalog(cat); setup(); showForPreview(p.university, p, Screen.RESULT) }
        }
        val scroll = rememberScrollState()
        LaunchedEffect(Unit) {
            for ((wait, year, to) in steps) {
                delay(wait)
                if (year != null) state.horizon = year
                if (to != null) scroll.animateScrollTo(minOf(to, scroll.maxValue), tween(1100, easing = Ease))
            }
        }
        ResultScreen(state, scroll)
    }

    private fun preparing(horizon: Int): AppState.() -> Unit = { setAge(18); stageType = StageType.PREPARING; this.horizon = horizon }
    private fun newGraduate(horizon: Int): AppState.() -> Unit =
        { setAge(23); stageType = StageType.GRADUATE; gradYearsAgo = 0; this.horizon = horizon }

    // 1. Tıp mı, Hukuk mu? İki sonuç yan yana; sonra ikisi de gelire kayar.
    private fun tip(tx: Int, ty: Int) = result(
        tx, ty, 6200, program("hacettepe-universitesi", "tip"),
        steps = listOf(Triple(2900L, null, SCROLL_INCOME_1)), setup = preparing(10),
    )

    private fun hukuk(tx: Int, ty: Int) = result(
        tx, ty, 6200, program("ankara-universitesi", "hukuk"),
        steps = listOf(Triple(2900L, null, SCROLL_INCOME_1)), setup = preparing(10),
    )

    // 2. Öğretmenlik: 4. sınıf öğrencisi için 1, 3, 6 ve 10 yıl sonrası.
    private fun ogretmen(tx: Int, ty: Int) = result(
        tx, ty, 9300, program("gazi-universitesi", "sinif-ogretmenligi"),
        steps = listOf(
            Triple(1500L, null, SCROLL_LIST), Triple(1400L, 3, null), Triple(1500L, 6, null), Triple(1500L, 10, null),
        ),
    ) { setAge(22); stageType = StageType.STUDENT; grade = 4; horizon = 1 }

    // 3. Tahmin et: yeni mezun için 5 yıl sonrası (koyu tema), sonra maaş listesi.
    private fun quiz(tx: Int, ty: Int) = result(
        tx, ty, 8200, program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), dark = true,
        steps = listOf(Triple(1400L, null, SCROLL_LIST_2), Triple(2100L, null, SCROLL_SALARY_2)), setup = newGraduate(5),
    )

    // 4. Psikoloji: sonuç, sonra "Mezunlar nerede çalışıyor?" listesi.
    private fun psikoloji(tx: Int, ty: Int) = result(
        tx, ty, 8200, program("istanbul-universitesi", "psikoloji"),
        steps = listOf(Triple(1500L, null, SCROLL_LIST_LOW), Triple(2000L, null, SCROLL_ROLES_1)), setup = preparing(8),
    )

    // 6a. "Mezun oldum" seçimi ve 1 yıl sonrası.
    private fun mezunProfile(tx: Int, ty: Int) = record(tx, ty, 5200) {
        val state = remember { AppState().apply { useCatalog(cat); setAge(23); goToProfileStep(1); horizon = 4 } }
        LaunchedEffect(Unit) {
            delay(700); state.stageType = StageType.GRADUATE
            delay(1500); state.nextProfileStep()
            delay(800); state.horizon = 3
            delay(200); state.horizon = 2
            delay(200); state.horizon = 1
            delay(900); state.nextProfileStep()
        }
        App(state)
    }

    // 6b. Yeni mezun, İşletme: 1, 3 ve 5 yıl sonrası.
    private fun mezunResult(tx: Int, ty: Int) = result(
        tx, ty, 7000, program("istanbul-universitesi", "isletme"),
        steps = listOf(Triple(1200L, null, SCROLL_LIST), Triple(900L, 3, null), Triple(1500L, 5, null)),
        setup = newGraduate(1),
    )

    // 7. Baştan sona tek seferde: yaş, durum, yıl, "hü" araması, Eczacılık, sonuç.
    private fun speedrun(tx: Int, ty: Int) = record(tx, ty, 9000) {
        val state = remember { AppState().apply { useCatalog(cat); setAge(17); horizon = 5 } }
        val hacettepe = cat.university("hacettepe-universitesi")!!
        LaunchedEffect(Unit) {
            delay(400); state.setAge(18)
            delay(750); state.nextProfileStep()
            delay(700); state.nextProfileStep()
            delay(550); state.horizon = 6
            delay(150); state.horizon = 7
            delay(150); state.horizon = 8
            delay(600); state.nextProfileStep()
            delay(550); state.universityQuery = "h"
            delay(140); state.universityQuery = "hü"
            delay(800); state.selectUniversity(hacettepe)
            delay(1050); state.selectProgram(program("hacettepe-universitesi", "eczacilik"))
        }
        App(state)
    }

    @Test fun tip_t00() = tip(0, 0)
    @Test fun tip_t01() = tip(0, 1)
    @Test fun tip_t10() = tip(1, 0)
    @Test fun tip_t11() = tip(1, 1)
    @Test fun hukuk_t00() = hukuk(0, 0)
    @Test fun hukuk_t01() = hukuk(0, 1)
    @Test fun hukuk_t10() = hukuk(1, 0)
    @Test fun hukuk_t11() = hukuk(1, 1)
    @Test fun ogretmen_t00() = ogretmen(0, 0)
    @Test fun ogretmen_t01() = ogretmen(0, 1)
    @Test fun ogretmen_t10() = ogretmen(1, 0)
    @Test fun ogretmen_t11() = ogretmen(1, 1)
    @Test fun quiz_t00() = quiz(0, 0)
    @Test fun quiz_t01() = quiz(0, 1)
    @Test fun quiz_t10() = quiz(1, 0)
    @Test fun quiz_t11() = quiz(1, 1)
    @Test fun psikoloji_t00() = psikoloji(0, 0)
    @Test fun psikoloji_t01() = psikoloji(0, 1)
    @Test fun psikoloji_t10() = psikoloji(1, 0)
    @Test fun psikoloji_t11() = psikoloji(1, 1)
    @Test fun mezunprofil_t00() = mezunProfile(0, 0)
    @Test fun mezunprofil_t01() = mezunProfile(0, 1)
    @Test fun mezunprofil_t10() = mezunProfile(1, 0)
    @Test fun mezunprofil_t11() = mezunProfile(1, 1)
    @Test fun mezunsonuc_t00() = mezunResult(0, 0)
    @Test fun mezunsonuc_t01() = mezunResult(0, 1)
    @Test fun mezunsonuc_t10() = mezunResult(1, 0)
    @Test fun mezunsonuc_t11() = mezunResult(1, 1)
    @Test fun hizli_t00() = speedrun(0, 0)
    @Test fun hizli_t01() = speedrun(0, 1)
    @Test fun hizli_t10() = speedrun(1, 0)
    @Test fun hizli_t11() = speedrun(1, 1)

    private companion object {
        const val FPS = 30
        const val SCREEN_W_DP = 360
        const val SCREEN_H_DP = 740
        const val TILE_W = SCREEN_W_DP // 2x yoğunlukta yarım ekran = 360 piksel
        const val TILE_H = SCREEN_H_DP

        // Kaydırma hedefleri (piksel, 2x). _1: tek satırlık bölüm adı, _2: iki satırlık.
        const val SCROLL_INCOME_1 = 1010
        const val SCROLL_LIST = 280      // yıl düğmeleri en üstte kalır
        const val SCROLL_LIST_2 = 300
        const val SCROLL_LIST_LOW = 500  // büyük yüzde en üstte kalır
        const val SCROLL_SALARY_2 = 2470
        const val SCROLL_ROLES_1 = 3745  // sayfa bu kadar uzun değilse en alta iner
        val Ease = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    }
}
