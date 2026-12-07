package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.components.EaseInOutCubic
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.components.GroupedSection
import com.yourfutureposition.ui.components.PrimaryButton
import com.yourfutureposition.ui.components.RowDivider
import com.yourfutureposition.ui.components.SegmentedControl
import com.yourfutureposition.ui.components.StepProgress
import com.yourfutureposition.ui.components.StepSlider
import com.yourfutureposition.ui.components.WheelPicker
import com.yourfutureposition.ui.components.rowClickable
import com.yourfutureposition.ui.components.slideStep
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

/** Üç adımlı giriş: yaş (çark), durum (liste), kaç yıl sonrası (kaydırıcı). */
@Composable
fun ProfileScreen(state: AppState) {
    val reduce = LocalReduceMotion.current
    val step = state.profileStep
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp)) {
            Box(Modifier.fillMaxWidth().height(44.dp)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = step > 0,
                    enter = fadeIn(tween(if (reduce) 0 else 200)),
                    exit = fadeOut(tween(if (reduce) 0 else 150)),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) { BackButton { state.back() } }
                TextLink("Hakkında", Modifier.align(Alignment.CenterEnd), onClick = state::openAbout)
            }
            StepProgress((step + 1f) / AppState.PROFILE_STEPS, Modifier.padding(vertical = 6.dp))
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { slideStep(forward = !state.profileStepBack, reduce = reduce) },
            label = "profileStep",
            modifier = Modifier.weight(1f),
        ) { s ->
            Box(Modifier.fillMaxSize().background(LocalAppColors.current.bg)) {
                when (s) {
                    0 -> AgeStep(state)
                    1 -> StageStep(state)
                    else -> HorizonStep(state)
                }
            }
        }

        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            PrimaryButton(
                text = if (step < AppState.PROFILE_STEPS - 1) "Devam" else "Üniversiteni seç",
                enabled = state.age != null,
                onClick = state::nextProfileStep,
            )
        }
    }
}

@Composable
private fun StepTitle(title: String, hint: String) {
    val c = LocalAppColors.current
    Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp, bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = c.text)
        Text(hint, style = MaterialTheme.typography.bodyLarge, color = c.textSecondary, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun AgeStep(state: AppState) {
    Column(Modifier.fillMaxSize()) {
        StepTitle("Kaç yaşındasın?", "Tahmini senin yaşına göre hesaplıyoruz.")
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            WheelPicker(
                values = (AppState.MIN_AGE..AppState.MAX_AGE).toList(),
                selected = state.ageValue,
                onSelect = state::setAge,
                label = "Yaş",
            )
        }
    }
}

@Composable
private fun StageStep(state: AppState) {
    val reduce = LocalReduceMotion.current
    val enter = if (reduce) fadeIn(tween(0)) else expandVertically(tween(300, easing = EaseInOutCubic)) + fadeIn(tween(200, 100))
    val exit = if (reduce) fadeOut(tween(0)) else shrinkVertically(tween(250, easing = EaseInOutCubic)) + fadeOut(tween(100))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        StepTitle("Şu an ne yapıyorsun?", "Mezuniyetine kaç yıl kaldığını buna göre buluyoruz.")
        GroupedSection(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).selectableGroup()) {
            StageRow("Sınava hazırlanıyorum", "YKS'ye girip bölüm seçeceğim", state.stageType == StageType.PREPARING) {
                state.stageType = StageType.PREPARING
            }
            RowDivider()
            StageRow("Üniversitede okuyorum", null, state.stageType == StageType.STUDENT) {
                state.stageType = StageType.STUDENT
            }
            RowDivider()
            StageRow("Mezun oldum", null, state.stageType == StageType.GRADUATE) {
                state.stageType = StageType.GRADUATE
            }
        }
        AnimatedVisibility(state.stageType == StageType.STUDENT, enter = enter, exit = exit) {
            GroupedSection(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), title = "Kaçıncı sınıftasın?", footer = "H: hazırlık sınıfı") {
                SegmentedControl(
                    labels = listOf("H", "1", "2", "3", "4", "5", "6"),
                    selected = state.grade, onSelect = { state.grade = it },
                    descriptions = listOf("Hazırlık") + (1..6).map { "$it. sınıf" },
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        AnimatedVisibility(state.stageType == StageType.GRADUATE, enter = enter, exit = exit) {
            GroupedSection(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), title = "Kaç yıl önce mezun oldun?", footer = "0: bu yıl mezun oldum") {
                SegmentedControl(
                    labels = (0..10).map { "$it" },
                    selected = state.gradYearsAgo, onSelect = { state.gradYearsAgo = it },
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

/** Seçilebilir liste satırı; seçilince sağda onay işareti belirir. */
@Composable
private fun StageRow(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val check by animateFloatAsState(if (selected) 1f else 0f, tween(if (reduce) 0 else 180), label = "check")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics { this.selected = selected }
            .rowClickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
        Icon(
            Icons.Default.Check, contentDescription = null, tint = c.brand,
            modifier = Modifier.size(22.dp).graphicsLayer { alpha = check; scaleX = 0.6f + 0.4f * check; scaleY = 0.6f + 0.4f * check },
        )
    }
}

@Composable
private fun HorizonStep(state: AppState) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    Column(Modifier.fillMaxSize()) {
        StepTitle("Kaç yıl sonrasına bakalım?", "Sonuç ekranında da değiştirebilirsin.")
        GroupedSection(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    // Sayı değişince eskisi kayarak çıkar, yenisi diğer yönden gelir (sayaç gibi).
                    AnimatedContent(
                        targetState = state.horizon,
                        transitionSpec = {
                            if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                            else {
                                val up = targetState > initialState
                                (slideInVertically(tween(220, easing = EaseOutQuint)) { h -> if (up) h else -h } + fadeIn(tween(160)))
                                    .togetherWith(slideOutVertically(tween(180, easing = EaseOutQuint)) { h -> if (up) -h else h } + fadeOut(tween(120)))
                            }
                        },
                        label = "horizon",
                    ) { h -> Text("$h", style = MaterialTheme.typography.displayMedium, color = c.text) }
                    Text(" yıl sonra", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.padding(bottom = 8.dp))
                }
                Text(
                    "O zaman ${state.ageValue + state.horizon} yaşında olacaksın",
                    style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
                )
                Spacer(Modifier.height(20.dp))
                StepSlider(
                    value = state.horizon, range = 1..AppState.MAX_HORIZON,
                    onChange = { state.horizon = it }, description = "Kaç yıl sonra",
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1 yıl", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text("${AppState.MAX_HORIZON} yıl", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
        }
    }
}
