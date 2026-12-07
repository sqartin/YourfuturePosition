package com.yourfutureposition.snap

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.yourfutureposition.TestCatalog
import com.yourfutureposition.ui.App
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.Screen
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.theme.AppTheme
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.theme.LocalFormColors
import org.junit.Rule
import org.junit.Test

/**
 * Ekran görüntüleri: `gradle :app:recordPaparazziDebug`
 * (çıktı: app/src/test/snapshots/images). Animasyonlar kapalı (reduceMotion) çizilir.
 */
class ScreenSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun state(screen: Screen, uni: String? = null, dep: String? = null) = AppState().apply {
        val c = TestCatalog.catalog
        useCatalog(c)
        setAge(17)
        stageType = StageType.PREPARING
        horizon = 8
        val u = uni?.let { c.university(it) }
        val p = if (uni != null && dep != null) c.program(uni, dep) else null
        showForPreview(u, p, screen)
    }

    private fun shot(state: AppState, dark: Boolean) =
        paparazzi.snapshot { AppTheme(dark = dark, reduceMotion = true) { App(state) } }

    @Test fun profileLight() = shot(state(Screen.PROFILE), false)
    @Test fun profileDark() = shot(state(Screen.PROFILE), true)

    @Test fun profileStudent() = shot(
        state(Screen.PROFILE).apply { stageType = StageType.STUDENT; grade = 2; setAge(20) }, false,
    )

    @Test fun universityLight() = shot(state(Screen.UNIVERSITY), false)
    @Test fun departmentLight() = shot(state(Screen.DEPARTMENT, "orta-dogu-teknik-universitesi"), false)
    @Test fun departmentDark() = shot(state(Screen.DEPARTMENT, "orta-dogu-teknik-universitesi"), true)
}

/** Sonuç ekranı uzun: farklı kaydırma konumlarında birkaç parça halinde çizilir. */
class ResultSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun state(uni: String, dep: String, horizon: Int = 8) = AppState().apply {
        val c = TestCatalog.catalog
        useCatalog(c)
        setAge(17)
        this.horizon = horizon
        showForPreview(c.university(uni), c.program(uni, dep), Screen.RESULT)
    }

    private fun shots(state: AppState, dark: Boolean, parts: Int = 4) {
        repeat(parts) { i ->
            paparazzi.snapshot("part$i") {
                AppTheme(dark = dark, reduceMotion = true) {
                    Box(Modifier.fillMaxSize().background(LocalFormColors.current.paper)) {
                        ResultScreen(state, ScrollState(i * 1900))
                    }
                }
            }
        }
    }

    @Test fun resultLight() = shots(state("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), false)
    @Test fun resultDark() = shots(state("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), true, parts = 2)
    @Test fun resultStudying() = shots(state("hacettepe-universitesi", "tip", horizon = 3), false, parts = 1)
}
