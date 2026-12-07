package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.StageType
import com.yourfutureposition.ui.components.AnswerOption
import com.yourfutureposition.ui.components.BubbleGrid
import com.yourfutureposition.ui.components.FormStep
import com.yourfutureposition.ui.theme.LocalFormColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

@Composable
fun ProfileScreen(state: AppState) {
    val form = LocalFormColors.current
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            ScreenHeader(
                title = "Geleceğini işaretle",
                subtitle = "Formu doldur, bölümünü seç. O bölümün mezunlarına bakıp birkaç yıl sonrana dair bir tahmin çıkaralım.",
            )
            Spacer(Modifier.height(20.dp))
            Sheet(Modifier.padding(horizontal = 16.dp)) {
                FormStep(1, "Yaşın", "Önce onlar, sonra birler basamağını işaretle.") {
                    AgeBoxes(state)
                    Spacer(Modifier.height(14.dp))
                    DigitLabel("Onlar")
                    BubbleGrid(
                        options = (1..6).toList(), selected = state.ageTens,
                        onSelect = { state.ageTens = it }, columns = 6,
                        description = { "Onlar basamağı $it" },
                    )
                    Spacer(Modifier.height(6.dp))
                    DigitLabel("Birler")
                    BubbleGrid(
                        options = (0..9).toList(), selected = state.ageOnes,
                        onSelect = { state.ageOnes = it }, columns = 5,
                        description = { "Birler basamağı $it" },
                    )
                }

                StepDivider()

                FormStep(2, "Şu an neredesin?") {
                    AnswerOption("A", "Sınava hazırlanıyorum", state.stageType == StageType.PREPARING) {
                        state.stageType = StageType.PREPARING
                    }
                    AnswerOption("B", "Üniversitedeyim", state.stageType == StageType.STUDENT) {
                        state.stageType = StageType.STUDENT
                    }
                    AnswerOption("C", "Mezunum", state.stageType == StageType.GRADUATE) {
                        state.stageType = StageType.GRADUATE
                    }
                    StageDetail(state)
                }

                StepDivider()

                FormStep(3, "Kaç yıl sonrasını görelim?", "Sonuç ekranında da değiştirebilirsin.") {
                    BubbleGrid(
                        options = (1..AppState.MAX_HORIZON).toList(), selected = state.horizon,
                        onSelect = { state.horizon = it }, columns = 5,
                        description = { "$it yıl sonra" },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Box(Modifier.fillMaxWidth().background(form.paper).navigationBarsPadding().padding(16.dp)) {
            InkButton(
                text = if (state.age == null) "Önce yaşını işaretle" else "Üniversiteni seç",
                enabled = state.age != null,
                onClick = state::goToUniversity,
            )
        }
    }
}

/** Optik formun üstündeki el yazısı kutuları: işaretlenen rakamlar burada belirir. */
@Composable
private fun AgeBoxes(state: AppState) {
    val form = LocalFormColors.current
    val tens = state.ageTens
    val ones = state.ageOnes
    val outOfRange = tens != null && ones != null && state.age == null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics {
            contentDescription = state.age?.let { "Yaş $it" } ?: "Yaş henüz seçilmedi"
        },
    ) {
        DigitBox(tens)
        Spacer(Modifier.width(8.dp))
        DigitBox(ones)
        Spacer(Modifier.width(16.dp))
        Text(
            when {
                outOfRange -> "${AppState.MIN_AGE} ile ${AppState.MAX_AGE} arasında bir yaş seç"
                state.age != null -> "yaşındayım"
                else -> ""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (outOfRange) form.ink else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DigitBox(digit: Int?) {
    val form = LocalFormColors.current
    val reduce = LocalReduceMotion.current
    Box(
        Modifier.size(width = 52.dp, height = 64.dp).clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, form.ink, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Rakam değişince eskisi yukarı kayar, yenisi alttan gelir.
        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else (slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(220)))
                    .togetherWith(slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(140)))
            },
            label = "digit",
        ) { d ->
            Text(
                d?.toString() ?: "",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DigitLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun StageDetail(state: AppState) {
    val reduce = LocalReduceMotion.current
    val enter = if (reduce) fadeIn(tween(0)) else expandVertically(tween(260)) + fadeIn(tween(200, 80))
    val exit = if (reduce) fadeOut(tween(0)) else shrinkVertically(tween(220)) + fadeOut(tween(120))
    AnimatedVisibility(state.stageType == StageType.STUDENT, enter = enter, exit = exit) {
        Column(Modifier.padding(top = 16.dp)) {
            Text("Kaçıncı sınıftasın?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "H: hazırlık sınıfı",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            BubbleGrid(
                options = (0..6).toList(), selected = state.grade,
                onSelect = { state.grade = it }, columns = 7,
                label = { if (it == 0) "H" else "$it" },
                description = { if (it == 0) "Hazırlık sınıfı" else "$it. sınıf" },
            )
        }
    }
    AnimatedVisibility(state.stageType == StageType.GRADUATE, enter = enter, exit = exit) {
        Column(Modifier.padding(top = 16.dp)) {
            Text("Kaç yıl önce mezun oldun?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "0: bu yıl mezun oldum",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            BubbleGrid(
                options = (0..10).toList(), selected = state.gradYearsAgo,
                onSelect = { state.gradYearsAgo = it }, columns = 6,
                description = { if (it == 0) "Bu yıl" else "$it yıl önce" },
            )
        }
    }
}

@Composable
private fun StepDivider() {
    val form = LocalFormColors.current
    Box(Modifier.padding(vertical = 24.dp).fillMaxWidth().height(1.dp).background(form.inkTint))
}
