package com.yourfutureposition.ui

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yourfutureposition.ui.screens.DepartmentScreen
import com.yourfutureposition.ui.screens.ProfileScreen
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.screens.UniversityScreen
import com.yourfutureposition.ui.theme.AppTheme
import com.yourfutureposition.ui.theme.LocalFormColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val noAnimations = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        setContent { AppTheme(reduceMotion = noAnimations) { App(vm.state) } }
    }
}

@Composable
fun App(state: AppState) {
    val reduce = LocalReduceMotion.current
    BackHandler(enabled = state.screen != Screen.PROFILE) { state.back() }
    Box(Modifier.fillMaxSize().background(LocalFormColors.current.paper)) {
        AnimatedContent(
            targetState = state.screen,
            transitionSpec = {
                if (reduce) {
                    ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                } else {
                    // İleri giderken yeni sayfa sağdan gelir, geri dönerken soldan.
                    val dir = if (state.navigatingBack) -1 else 1
                    (slideInHorizontally(tween(320)) { w -> dir * w / 4 } + fadeIn(tween(220, delayMillis = 60)))
                        .togetherWith(slideOutHorizontally(tween(320)) { w -> -dir * w / 6 } + fadeOut(tween(160)))
                }
            },
            label = "screen",
        ) { screen ->
            when (screen) {
                Screen.PROFILE -> ProfileScreen(state)
                Screen.UNIVERSITY -> UniversityScreen(state)
                Screen.DEPARTMENT -> DepartmentScreen(state)
                Screen.RESULT -> ResultScreen(state)
            }
        }
    }
}
