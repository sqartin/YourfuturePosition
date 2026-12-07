package com.yourfutureposition.ui

import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.runtime.Composable
import com.yourfutureposition.ui.screens.DepartmentScreen
import com.yourfutureposition.ui.screens.ProfileScreen
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.screens.UniversityScreen
import com.yourfutureposition.ui.theme.AppTheme
import com.yourfutureposition.ui.components.AuroraBackground
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.theme.LocalReduceMotion

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val noAnimations = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        setContent { AppTheme(reduceMotion = noAnimations) { App(vm.state) } }
    }
}

@Composable
fun App(state: AppState) {
    val reduce = LocalReduceMotion.current
    BackHandler(enabled = state.screen != Screen.PROFILE || state.profileStep > 0) { state.back() }
    AuroraBackground {
        AnimatedContent(
            targetState = state.screen,
            transitionSpec = {
                if (reduce) {
                    ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                } else {
                    // İleri giderken yeni sayfa sağdan gelir, geri dönerken soldan.
                    val dir = if (state.navigatingBack) -1 else 1
                    (slideInHorizontally(tween(440, easing = EaseOutQuint)) { w -> dir * w / 3 } + fadeIn(tween(320, delayMillis = 60)))
                        .togetherWith(slideOutHorizontally(tween(320, easing = EaseOutQuint)) { w -> -dir * w / 5 } + fadeOut(tween(180)))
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
