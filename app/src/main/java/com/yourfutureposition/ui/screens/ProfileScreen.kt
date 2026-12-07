package com.yourfutureposition.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.AppViewModel
import com.yourfutureposition.ui.StageType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(vm: AppViewModel) {
    Scaffold { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Gelecek Pozisyonum", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Yaşını ve durumunu gir, üniversiteni ve bölümünü seç; o bölümün mezunlarının " +
                        "bugün nerede çalıştığına ve ne kazandığına göre senin geleceğini tahmin edelim.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val ageInvalid = vm.ageText.isNotEmpty() && vm.age == null
            OutlinedTextField(
                value = vm.ageText,
                onValueChange = { v -> vm.ageText = v.filter(Char::isDigit).take(2) },
                label = { Text("Yaşın") },
                singleLine = true,
                isError = ageInvalid,
                supportingText = {
                    if (ageInvalid) Text("${AppViewModel.MIN_AGE}–${AppViewModel.MAX_AGE} arası bir yaş gir")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {}),
                modifier = Modifier.fillMaxWidth(),
            )

            Section("Şu an neredesin?") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Sınava hazırlanıyorum", vm.stageType == StageType.PREPARING) { vm.stageType = StageType.PREPARING }
                    Chip("Üniversitedeyim", vm.stageType == StageType.STUDENT) { vm.stageType = StageType.STUDENT }
                    Chip("Mezunum", vm.stageType == StageType.GRADUATE) { vm.stageType = StageType.GRADUATE }
                }
            }

            when (vm.stageType) {
                StageType.STUDENT -> Section("Kaçıncı sınıftasın?") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..6).forEach { g ->
                            Chip(if (g == 0) "Hazırlık" else "$g. sınıf", vm.grade == g) { vm.grade = g }
                        }
                    }
                }
                StageType.GRADUATE -> Section("Kaç yıl önce mezun oldun? — ${if (vm.gradYearsAgo == 0) "bu yıl" else "${vm.gradYearsAgo} yıl"}") {
                    Slider(
                        value = vm.gradYearsAgo.toFloat(),
                        onValueChange = { vm.gradYearsAgo = it.toInt() },
                        valueRange = 0f..10f, steps = 9,
                    )
                }
                StageType.PREPARING -> {}
            }

            Section("Kaç yıl sonrasını görmek istersin? — ${vm.horizon} yıl") {
                Slider(
                    value = vm.horizon.toFloat(),
                    onValueChange = { vm.horizon = it.toInt() },
                    valueRange = 1f..AppViewModel.MAX_HORIZON.toFloat(),
                    steps = AppViewModel.MAX_HORIZON - 2,
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = vm::goToUniversity,
                enabled = vm.age != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Üniversiteni seç") }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}
