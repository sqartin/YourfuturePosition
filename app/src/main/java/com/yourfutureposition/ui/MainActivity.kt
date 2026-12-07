package com.yourfutureposition.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import com.yourfutureposition.ui.screens.DepartmentScreen
import com.yourfutureposition.ui.screens.ProfileScreen
import com.yourfutureposition.ui.screens.ResultScreen
import com.yourfutureposition.ui.screens.UniversityScreen
import com.yourfutureposition.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { App(vm) } }
    }
}

@Composable
fun App(vm: AppViewModel) {
    BackHandler(enabled = vm.screen != Screen.PROFILE) { vm.back() }
    AnimatedContent(targetState = vm.screen, label = "screen") { screen ->
        when (screen) {
            Screen.PROFILE -> ProfileScreen(vm)
            Screen.UNIVERSITY -> UniversityScreen(vm)
            Screen.DEPARTMENT -> DepartmentScreen(vm)
            Screen.RESULT -> ResultScreen(vm)
        }
    }
}
