package com.yourfutureposition.snap

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import org.junit.Rule
import org.junit.Test

/**
 * Play Store ekran görüntüleri (1080×1920).
 *
 * Paparazzi 1000 pikselden büyük görüntüleri küçülttüğü için her ekran 540×960'lık
 * dört parça halinde çizilir; `python3 tools/store_assets.py` parçaları birleştirir.
 * Çalıştırma: `gradle :app:recordPaparazziDebug --tests '*StoreScreenshotTest*'`
 */
class StoreScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 540, screenHeight = 960, xdpi = 480, ydpi = 480, density = Density.XXHIGH,
        ),
    )

    /** 360×640 dp'lik ekranın (tx, ty) çeyreğini çizer. */
    private fun tiles(dark: Boolean = false, content: @Composable () -> Unit) {
        for (ty in 0..1) for (tx in 0..1) {
            paparazzi.snapshot("t${tx}${ty}") {
                AppTheme(dark = dark, reduceMotion = true) {
                    Box(Modifier.fillMaxSize().clipToBounds()) {
                        Box(
                            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                                .offset(x = (-180 * tx).dp, y = (-320 * ty).dp)
                                .requiredSize(360.dp, 640.dp)
                                .background(LocalAppColors.current.bg),
                        ) { content() }
                    }
                }
            }
        }
    }

    private val cat = TestCatalog.catalog
    private val itu get() = cat.university("istanbul-teknik-universitesi")!!
    private val ituCs get() = cat.program("istanbul-teknik-universitesi", "bilgisayar-muhendisligi")!!

    /** Tanıtım videosundaki akış: 18 yaş, sınava hazırlanıyor, 5 yıl sonrası, İTÜ Bilgisayar. */
    private fun base() = AppState().apply {
        useCatalog(cat)
        setAge(18)
        stageType = StageType.PREPARING
        horizon = 5
    }

    private fun result(scroll: Int) {
        val s = base().apply { showForPreview(itu, ituCs, Screen.RESULT) }
        tiles { ResultScreen(s, ScrollState(scroll)) }
    }

    @Test fun s1_age() = tiles { App(base()) }
    @Test fun s2_stage() = tiles { App(base().apply { goToProfileStep(1) }) }
    @Test fun s3_horizon() = tiles { App(base().apply { goToProfileStep(2) }) }
    @Test fun s4_search() = tiles {
        App(base().apply { goToProfileStep(2); universityQuery = "itü"; showForPreview(null, null, Screen.UNIVERSITY) })
    }
    @Test fun s5_department() = tiles { App(base().apply { showForPreview(itu, null, Screen.DEPARTMENT) }) }
    @Test fun s6_result() = result(scroll = 0)
    @Test fun s7_timeline() = result(scroll = SCROLL_TIMELINE)
    @Test fun s8_salary() = result(scroll = SCROLL_SALARY)

    private companion object {
        // Piksel (3x yoğunluk). Sonuç ekranında grafiğe ve maaş listesine kaydırma.
        const val SCROLL_TIMELINE = 2350
        const val SCROLL_SALARY = 3650
    }
}
