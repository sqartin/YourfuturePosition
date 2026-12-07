package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.components.Chip
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.components.EmojiBadge
import com.yourfutureposition.ui.components.GradientButton
import com.yourfutureposition.ui.components.GradientText
import com.yourfutureposition.ui.components.StepIndicator
import com.yourfutureposition.ui.components.StepSlider
import com.yourfutureposition.ui.components.WheelPicker
import com.yourfutureposition.ui.components.glass
import com.yourfutureposition.ui.components.pressable
import com.yourfutureposition.ui.components.staggerIn
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

/** Üç adımlı giriş: yaş (çark), durum (kartlar), kaç yıl sonrası (kaydırıcı). */
@Composable
fun ProfileScreen(state: AppState) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val step = state.profileStep
    Column(Modifier.fillMaxSize()) {
        // Üst çubuk: geri + adım göstergesi
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 8.dp).height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = step > 0,
                enter = if (reduce) fadeIn(tween(0)) else fadeIn(tween(200)) + scaleIn(tween(260, easing = EaseOutQuint), 0.6f),
                exit = if (reduce) fadeOut(tween(0)) else fadeOut(tween(150)) + scaleOut(tween(150), 0.6f),
            ) { BackButton { state.back() } }
            Spacer(Modifier.weight(1f))
            Text("${step + 1}/${AppState.PROFILE_STEPS}", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            Spacer(Modifier.width(12.dp))
            StepIndicator(AppState.PROFILE_STEPS, step)
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                else {
                    val dir = if (state.profileStepBack) -1 else 1
                    (slideInHorizontally(tween(420, easing = EaseOutQuint)) { w -> dir * w / 3 } + fadeIn(tween(300, 80)))
                        .togetherWith(slideOutHorizontally(tween(300, easing = EaseOutQuint)) { w -> -dir * w / 4 } + fadeOut(tween(180)))
                }
            },
            label = "profileStep",
            modifier = Modifier.weight(1f),
        ) { s ->
            when (s) {
                0 -> AgeStep(state)
                1 -> StageStep(state)
                else -> HorizonStep(state)
            }
        }

        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
            GradientButton(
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
    Column(Modifier.padding(horizontal = 24.dp).padding(top = 20.dp)) {
        Text(title, style = MaterialTheme.typography.displaySmall, color = c.text, modifier = Modifier.staggerIn(0, 60))
        Text(hint, style = MaterialTheme.typography.bodyLarge, color = c.textMuted,
            modifier = Modifier.padding(top = 8.dp).staggerIn(1, 60))
    }
}

@Composable
private fun AgeStep(state: AppState) {
    Column(Modifier.fillMaxSize()) {
        StepTitle("Kaç yaşındasın?", "Çarkı yukarı aşağı kaydır, yaşını ortadaki çerçeveye getir.")
        Box(Modifier.weight(1f).fillMaxWidth().staggerIn(2, 60), contentAlignment = Alignment.Center) {
            WheelPicker(
                values = (AppState.MIN_AGE..AppState.MAX_AGE).toList(),
                selected = state.ageValue,
                onSelect = state::setAge,
                label = "Yaş",
            )
            Text(
                "yaş",
                style = MaterialTheme.typography.titleMedium,
                color = LocalAppColors.current.textMuted,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 52.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageStep(state: AppState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        StepTitle("Şu an neredesin?", "Mezuniyetine kaç yıl kaldığını buna göre hesaplıyoruz.")
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.padding(horizontal = 20.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChoiceCard("📚", "Sınava hazırlanıyorum", "YKS'ye girip bölüm seçeceğim",
                state.stageType == StageType.PREPARING, Modifier.staggerIn(2, 60), onClick = { state.stageType = StageType.PREPARING })
            ChoiceCard("🎒", "Üniversitedeyim", "Hâlâ okuyorum",
                state.stageType == StageType.STUDENT, Modifier.staggerIn(3, 60), { state.stageType = StageType.STUDENT }) {
                Text("Kaçıncı sınıftasın?", style = MaterialTheme.typography.titleSmall, color = LocalAppColors.current.text)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..6).forEach { g ->
                        Chip(if (g == 0) "Hazırlık" else "$g", state.grade == g, minWidth = if (g == 0) 96.dp else 46.dp) {
                            state.grade = g
                        }
                    }
                }
            }
            ChoiceCard("🎓", "Mezunum", "Diplomamı aldım",
                state.stageType == StageType.GRADUATE, Modifier.staggerIn(4, 60), { state.stageType = StageType.GRADUATE }) {
                Text("Kaç yıl önce mezun oldun?", style = MaterialTheme.typography.titleSmall, color = LocalAppColors.current.text)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..10).forEach { y ->
                        Chip(if (y == 0) "Bu yıl" else "$y", state.gradYearsAgo == y, minWidth = if (y == 0) 88.dp else 46.dp) {
                            state.gradYearsAgo = y
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Seçilince degrade kenarlıkla parlayan, gerekirse açılıp ek soru gösteren kart. */
@Composable
private fun ChoiceCard(
    emoji: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val glow by animateFloatAsState(if (selected) 1f else 0f, if (reduce) tween(0) else tween(260), label = "cardGlow")
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.fillMaxWidth()
            .semantics { this.selected = selected }
            .glass(shape, strong = selected)
            .drawBehind {
                if (glow > 0f) {
                    drawRoundRect(
                        c.accent, cornerRadius = CornerRadius(26.dp.toPx()),
                        style = Stroke(2.dp.toPx()), alpha = glow,
                    )
                }
            },
    ) {
        Row(
            Modifier.fillMaxWidth().pressable(role = Role.RadioButton, onClick = onClick).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiBadge(emoji)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            }
            // Seçim işareti yaylanarak belirir
            val check by animateFloatAsState(
                if (selected) 1f else 0f,
                if (reduce) tween(0) else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                label = "check",
            )
            Box(
                Modifier.size(28.dp).clip(CircleShape)
                    .background(if (selected) c.accentHorizontal else androidx.compose.ui.graphics.SolidColor(c.glassStrong)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Check, contentDescription = null, tint = c.night,
                    modifier = Modifier.size(18.dp).graphicsLayer {
                        scaleX = check; scaleY = check; alpha = check.coerceIn(0f, 1f)
                    },
                )
            }
        }
        if (extra != null) {
            AnimatedVisibility(
                visible = selected,
                enter = if (reduce) fadeIn(tween(0)) else expandVertically(tween(340, easing = EaseOutQuint)) + fadeIn(tween(240, 100)),
                exit = if (reduce) fadeOut(tween(0)) else shrinkVertically(tween(240)) + fadeOut(tween(120)),
            ) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) { extra() }
            }
        }
    }
}

@Composable
private fun HorizonStep(state: AppState) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    Column(Modifier.fillMaxSize()) {
        StepTitle("Kaç yıl sonrasını görelim?", "Sonuç ekranında yıllar arasında gezebilirsin.")
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp).staggerIn(2, 60),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Sayı değişince eskisi yukarı/aşağı kayar, yenisi diğer taraftan gelir.
            AnimatedContent(
                targetState = state.horizon,
                transitionSpec = {
                    if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                    else {
                        val up = targetState > initialState
                        (slideInVertically(tween(260, easing = EaseOutQuint)) { h -> if (up) h / 2 else -h / 2 } + fadeIn(tween(200)))
                            .togetherWith(slideOutVertically(tween(200)) { h -> if (up) -h / 2 else h / 2 } + fadeOut(tween(140)))
                    }
                },
                label = "horizon",
            ) { h ->
                GradientText("$h", MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 1.6f,
                    lineHeight = MaterialTheme.typography.displayLarge.lineHeight * 1.6f))
            }
            Text("yıl sonra", style = MaterialTheme.typography.headlineSmall, color = c.text)
            Text(
                "${state.ageValue + state.horizon} yaşında olacaksın",
                style = MaterialTheme.typography.bodyLarge, color = c.textMuted, modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(36.dp))
            StepSlider(
                value = state.horizon, range = 1..AppState.MAX_HORIZON,
                onChange = { state.horizon = it }, description = "Kaç yıl sonra",
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text("1 yıl", style = MaterialTheme.typography.labelMedium, color = c.textFaint, modifier = Modifier.weight(1f))
                Text("${AppState.MAX_HORIZON} yıl", style = MaterialTheme.typography.labelMedium, color = c.textFaint)
            }
        }
    }
}
