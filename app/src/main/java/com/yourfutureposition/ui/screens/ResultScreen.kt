package com.yourfutureposition.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.AppViewModel
import com.yourfutureposition.ui.theme.LocalChartColors
import kotlin.math.ceil

@Composable
fun ResultScreen(vm: AppViewModel) {
    val uni = vm.university ?: return
    val dep = vm.department ?: return
    val age = vm.age ?: return
    val stage = vm.stage
    val timeline = remember(uni, dep, age, stage) { vm.timeline() }
    val p = timeline.firstOrNull { it.horizonYears == vm.horizon } ?: vm.projection() ?: return

    Scaffold(topBar = { AppBar(dep.name, uni.name, onBack = { vm.back() }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Headline(p)

            SectionCard("${p.horizonYears} yıl sonra seni bekleyen olasılıklar") {
                if (p.yearsSinceGraduation < 0) {
                    val left = ceil(-p.yearsSinceGraduation).toInt()
                    Text(
                        "Bu tarihte hâlâ öğrenci olacaksın. Mezuniyetine bu tarihten itibaren yaklaşık $left yıl var — " +
                            "aşağıdaki grafikten mezuniyet sonrası yıllara dokun.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    DistributionBar(p.shares)
                    Spacer(Modifier.size(4.dp))
                    p.shares.sortedByDescending { it.probability }.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider()
                        OutcomeRow(s)
                    }
                }
            }

            SectionCard("Yıllara göre dağılım") {
                Text(
                    "Bir yıla dokunarak o yılın sonucunu gör.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TimelineChart(timeline, vm.horizon) { vm.horizon = it }
                Text(
                    "yıl sonra",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                val present = Outcome.entries.filter { o -> timeline.any { it.probabilityOf(o) > 0.001 } }
                Legend(present)
            }

            SectionCard("Bu bölümün mezunları nerede çalışıyor?") {
                vm.catalog.rolesOf(dep).forEach { r ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", modifier = Modifier.width(16.dp))
                        Text(r, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Disclaimer(vm.catalog.meta.note, vm.catalog.meta.referenceYear)

            OutlinedButton(onClick = vm::editProfile, modifier = Modifier.fillMaxWidth()) {
                Text("Yaş / durum bilgilerini değiştir")
            }
        }
    }
}

@Composable
private fun Headline(p: Projection) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val since = p.yearsSinceGraduation
            Text(
                "${p.horizonYears} yıl sonra · ${p.ageAtHorizon} yaşında" +
                    if (since >= 0) " · mezuniyetin üzerinden ${since.toInt()} yıl" else " · öğrenci",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            val top = p.mostLikely
            Text(
                if (since < 0) "Hâlâ öğrenci olacaksın"
                else "En olası: ${top.outcome.label} (${formatPercent(top.probability)})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            p.expectedMonthlyIncome?.let {
                Text(
                    "Çalışıyorsan beklenen ortalama gelir: ${formatTry(it)} / ay (net)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun OutcomeRow(s: OutcomeShare) {
    val color = LocalChartColors.current.of(s.outcome)
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 4.dp).size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(s.outcome.label, style = MaterialTheme.typography.bodyLarge)
            val salary = s.salary
            if (salary != null) {
                val fmt: (Int) -> String = if (salary.currency == "EUR") ::formatEur else ::formatTry
                Text(
                    "Maaş: ${fmt(salary.low)} – ${fmt(salary.high)} · medyan ${fmt(salary.median)}" +
                        (s.salaryTryEquivalent?.let { " (≈ ${formatTry(it)})" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(formatPercent(s.probability), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun Disclaimer(note: String, year: Int) {
    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "Maaşlar aylık net ve $year TL'si cinsindendir (enflasyondan arındırılmış). $note",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
