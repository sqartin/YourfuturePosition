package com.yourfutureposition.snap

import androidx.compose.foundation.ScrollState
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.yourfutureposition.TestCatalog
import com.yourfutureposition.ui.App
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.Screen
import com.yourfutureposition.ui.StageType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.yourfutureposition.ui.theme.LocalAppColors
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

    private fun shot(state: AppState, dark: Boolean = false) =
        paparazzi.snapshot { AppTheme(dark = dark, reduceMotion = true) { App(state) } }

    @Test fun profileAge() = shot(state(Screen.PROFILE))
    @Test fun profileStage() = shot(state(Screen.PROFILE, step = 1).apply { stageType = StageType.STUDENT; grade = 2 })
    @Test fun profileHorizon() = shot(state(Screen.PROFILE, step = 2))
    @Test fun university() = shot(state(Screen.UNIVERSITY))
    @Test fun department() = shot(state(Screen.DEPARTMENT, "orta-dogu-teknik-universitesi"))
    @Test fun about() = shot(state(Screen.ABOUT))
    @Test fun profileAgeDark() = shot(state(Screen.PROFILE), dark = true)
    @Test fun universityDark() = shot(state(Screen.UNIVERSITY), dark = true)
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

    private fun shots(state: AppState, parts: Int, dark: Boolean = false) {
        repeat(parts) { i ->
            paparazzi.snapshot("part$i") {
                AppTheme(dark = dark, reduceMotion = true) {
                    Box(Modifier.fillMaxSize().background(LocalAppColors.current.bg)) { ResultScreen(state, ScrollState(i * 1900)) }
                }
            }
        }
    }

    @Test fun result() = shots(state("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), 4)
    @Test fun resultDark() = shots(state("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"), 1, dark = true)
    @Test fun resultStudying() = shots(state("hacettepe-universitesi", "tip", horizon = 3), 1)
}

/** Animasyonların GIF kaydı (gözle kontrol için). */
class AnimationGifTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun gif(name: String, end: Long, state: AppState) {
        val view = androidx.compose.ui.platform.ComposeView(paparazzi.context).apply {
            setContent { AppTheme(dark = false) { App(state) } }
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

    /** Giriş akışı: adımlar arası itme geçişi, durum seçimi ve sınıf seçiminin açılması. */
    @Test fun profileFlow() {
        val state = AppState().apply { useCatalog(TestCatalog.catalog) }
        val view = androidx.compose.ui.platform.ComposeView(paparazzi.context).apply {
            setContent {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300); state.nextProfileStep()
                    kotlinx.coroutines.delay(800); state.stageType = StageType.STUDENT
                    kotlinx.coroutines.delay(600); state.grade = 3
                    kotlinx.coroutines.delay(500); state.nextProfileStep()
                    kotlinx.coroutines.delay(700); state.horizon = 6
                    kotlinx.coroutines.delay(300); state.horizon = 7
                    kotlinx.coroutines.delay(300); state.horizon = 8
                }
                AppTheme(dark = false) { App(state) }
            }
        }
        paparazzi.gif(view, "flow", start = 0L, end = 4200L, fps = 20)
    }
}

/** Hakkında ekranının tamamı, reklam gizlilik ayarı gerektiğinde (ör. Avrupa'da). */
class AboutAdsSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = 3400))

    private object EuAds : com.yourfutureposition.ads.AdController {
        override fun prepare() = Unit
        override fun beforeResult(proceed: () -> Unit) = proceed()
        override val privacyOptionsRequired = true
        override fun showPrivacyOptions() = Unit
    }

    @Test fun aboutWithAdPrivacy() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(com.yourfutureposition.ads.LocalAds provides EuAds) {
            AppTheme(dark = false, reduceMotion = true) {
                App(AppState().apply { useCatalog(TestCatalog.catalog); showForPreview(null, null, Screen.ABOUT) })
            }
        }
    }
}
