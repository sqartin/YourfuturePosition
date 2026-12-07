package com.yourfutureposition.snap

import androidx.compose.foundation.ScrollState
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.yourfutureposition.TestCatalog
import com.yourfutureposition.ui.App
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.Screen
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.components.AuroraBackground
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

/**
 * Ekran görüntüleri: `gradle :app:recordPaparazziDebug --tests '*Snapshot*'`
 * (çıktı: app/src/test/snapshots/images). Animasyonlar kapalı (reduceMotion) çizilir.
 */
class ScreenSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun state(screen: Screen, uni: String? = null, step: Int = 0) = AppState().apply {
        val c = TestCatalog.catalog
        useCatalog(c)
        setAge(17)
        horizon = 5
        goToProfileStep(step)
        showForPreview(uni?.let { c.university(it) }, null, screen)
    }

    private fun shot(state: AppState) = paparazzi.snapshot { AppTheme(reduceMotion = true) { App(state) } }

    @Test fun profileAge() = shot(state(Screen.PROFILE))
    @Test fun profileStage() = shot(state(Screen.PROFILE, step = 1).apply { stageType = StageType.STUDENT; grade = 2 })
    @Test fun profileHorizon() = shot(state(Screen.PROFILE, step = 2))
    @Test fun university() = shot(state(Screen.UNIVERSITY))
    @Test fun department() = shot(state(Screen.DEPARTMENT, "orta-dogu-teknik-universitesi"))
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

    private fun shots(state: AppState, parts: Int) {
        repeat(parts) { i ->
            paparazzi.snapshot("part$i") {
                AppTheme(reduceMotion = true) { AuroraBackground { ResultScreen(state, ScrollState(i * 1900)) } }
            }
        }
    }

    @Test fun result() = shots(state("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), 4)
    @Test fun resultStudying() = shots(state("hacettepe-universitesi", "tip", horizon = 3), 1)
}

/** Animasyonların GIF kaydı (gözle kontrol için). */
class AnimationGifTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun gif(name: String, end: Long, state: AppState) {
        val view = androidx.compose.ui.platform.ComposeView(paparazzi.context).apply {
            setContent { AppTheme { App(state) } }
        }
        paparazzi.gif(view, name, start = 0L, end = end, fps = 20)
    }

    @Test fun resultReveal() = gif("result", 2200L, AppState().apply {
        val c = TestCatalog.catalog
        useCatalog(c)
        setAge(17); horizon = 8
        showForPreview(c.university("orta-dogu-teknik-universitesi"),
            c.program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), Screen.RESULT)
    })

    @Test fun universityReveal() = gif("university", 1400L, AppState().apply {
        useCatalog(TestCatalog.catalog)
        showForPreview(null, null, Screen.UNIVERSITY)
    })
}
