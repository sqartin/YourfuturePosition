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

    private fun base() = AppState().apply {
        useCatalog(TestCatalog.catalog)
        setAge(18)
        horizon = 5
    }

    private fun result(dark: Boolean, scroll: Int) {
        val c = TestCatalog.catalog
        val s = base().apply {
            horizon = 8
            showForPreview(
                c.university("orta-dogu-teknik-universitesi"),
                c.program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"),
                Screen.RESULT,
            )
        }
        tiles(dark) { ResultScreen(s, ScrollState(scroll)) }
    }

    @Test fun s1_age() = tiles { App(base()) }
    @Test fun s2_stage() = tiles { App(base().apply { goToProfileStep(1); stageType = StageType.STUDENT; grade = 3 }) }
    @Test fun s3_university() = tiles { App(base().apply { showForPreview(null, null, Screen.UNIVERSITY) }) }
    @Test fun s4_result() = result(dark = false, scroll = 0)
    @Test fun s5_timeline() = result(dark = false, scroll = 1500)
    @Test fun s6_dark() = result(dark = true, scroll = 0)
}
