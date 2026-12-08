package com.yourfutureposition.ui

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.yourfutureposition.ads.AdMobController
import com.yourfutureposition.ads.LocalAds
import com.yourfutureposition.ui.components.slideStep
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.screens.AboutScreen
import com.yourfutureposition.ui.screens.DepartmentScreen
import com.yourfutureposition.ui.screens.ProfileScreen
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.screens.UniversityScreen
import com.yourfutureposition.ui.theme.AppTheme
import com.yourfutureposition.ui.theme.LocalReduceMotion

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val noAnimations = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val ads = AdMobController(this) { vm.state.age }.also { it.start() }
        setContent {
            CompositionLocalProvider(LocalAds provides ads) {
                AppTheme(reduceMotion = noAnimations) { App(vm.state) }
            }
        }
    }
}

@Composable
fun App(state: AppState) {
    val reduce = LocalReduceMotion.current
    val c = LocalAppColors.current
    BackHandler(enabled = state.screen != Screen.PROFILE || state.profileStep > 0) { state.back() }
    AnimatedContent(
        targetState = state.screen,
        transitionSpec = { slideStep(forward = !state.navigatingBack, reduce = reduce) },
        label = "screen",
        modifier = Modifier.fillMaxSize().background(c.bg),
    ) { screen ->
        // Her sayfanın kendi zemini olmalı: geçişte alttaki sayfa görünmesin.
        Box(Modifier.fillMaxSize().background(c.bg)) {
            when (screen) {
                Screen.PROFILE -> ProfileScreen(state)
                Screen.UNIVERSITY -> UniversityScreen(state)
                Screen.DEPARTMENT -> DepartmentScreen(state)
                Screen.RESULT -> ResultScreen(state)
                Screen.ABOUT -> AboutScreen(state)
            }
        }
    }
}
