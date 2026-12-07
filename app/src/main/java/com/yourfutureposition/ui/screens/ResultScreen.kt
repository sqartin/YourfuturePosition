package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Program
import com.yourfutureposition.data.ProgramVariant
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.rememberCountUp
import com.yourfutureposition.ui.theme.LocalChartColors
import com.yourfutureposition.ui.theme.LocalFormColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun ResultScreen(state: AppState, scroll: ScrollState = rememberScrollState()) {
    val program = state.program ?: return
    val catalog = state.catalog ?: return
    val age = state.age ?: return
    val stage = state.stage
    val timeline = remember(program, age, stage) { state.timeline() }
    val p = timeline.firstOrNull { it.horizonYears == state.horizon } ?: state.projection() ?: return
    val reveal = rememberReveal(durationMs = 1000, delayMs = 150)
    val studying = p.yearsSinceGraduation < 0

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        ScreenHeader(title = program.department.name, subtitle = program.university.name, onBack = { state.back() })
        Spacer(Modifier.height(16.dp))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Hero(p, reveal)

            Sheet {
                SectionHeading("Yıl yıl", "Bir yılı işaretle; sayfadaki her şey o yıla göre değişir.")
                TimelineChart(timeline, state.horizon) { state.horizon = it }
                Spacer(Modifier.height(4.dp))
                Legend(Outcome.entries.filter { o -> timeline.any { it.probabilityOf(o) > 0.001 } })
            }

            if (!studying) {
                Sheet {
                    SectionHeading("${p.horizonYears} yıl sonra olasılıklar")
                    DistributionBar(p.shares, reveal)
                    Spacer(Modifier.height(8.dp))
                    p.shares.filter { it.probability > 0.001 }.sortedByDescending { it.probability }.forEach { OutcomeRow(it) }
                }
                if (p.shares.any { it.salary != null && it.probability > 0.01 }) {
                    Sheet {
                        SectionHeading("Aylık net maaş", "Nokta ortanca maaş, çubuk alt ve üst sınır.")
                        SalaryRangeChart(p.shares, reveal)
                    }
                }
            }

            YokAtlasSheet(program, catalog.meta.referenceYear)

            Sheet {
                SectionHeading("Mezunlar nerede çalışıyor?")
                catalog.rolesOf(program.department).forEach { r ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.padding(top = 8.dp).size(6.dp).clip(RoundedCornerShape(3.dp))
                                .background(LocalFormColors.current.ink),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(r, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Text(
                "Maaşlar aylık net ve ${catalog.meta.referenceYear} TL'si cinsinden (enflasyondan arındırılmış). " +
                    "${catalog.meta.note} Kaynak: ${catalog.meta.source}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            OutlineButton("Yaşımı ya da durumumu değiştir", state::editProfile)
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

/** Sayfanın açılış anı: büyük yüzde sayarak gelir, altında cümle ve gelir. */
@Composable
private fun Hero(p: Projection, reveal: Float) {
    val form = LocalFormColors.current
    val reduce = LocalReduceMotion.current
    val since = p.yearsSinceGraduation
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(form.inkTint).padding(22.dp),
    ) {
        Text(
            "${p.horizonYears} yıl sonra, ${p.ageAtHorizon} yaşında",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (since < 0) {
            val left = ceil(-since).toInt()
            Text("Hâlâ öğrenci olacaksın", style = MaterialTheme.typography.displaySmall, color = form.ink,
                modifier = Modifier.padding(top = 8.dp))
            Text(
                "Mezuniyetine o tarihten sonra yaklaşık $left yıl kalacak. Mezuniyet sonrasını görmek için " +
                    "aşağıdan daha ileri bir yıl seç.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
            return@Column
        }
        val top = p.mostLikely
        val pct = (top.probability * 100).roundToInt()
        val shown = rememberCountUp(pct)
        Text(
            "%$shown",
            style = MaterialTheme.typography.displayLarge,
            color = form.ink,
            modifier = Modifier.padding(top = 4.dp).semantics { contentDescription = "Yüzde $pct" },
        )
        AnimatedContent(
            targetState = top.outcome,
            transitionSpec = {
                if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(260, 120)) togetherWith fadeOut(tween(120))
            },
            label = "phrase",
        ) { o ->
            Text(
                "ihtimalle ${phraseOf(o)}.",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(16.dp))
        DistributionBar(p.shares, reveal, height = 10)
        p.expectedMonthlyIncome?.let { income ->
            Spacer(Modifier.height(16.dp))
            val shownIncome = rememberCountUp(income, durationMs = 1100)
            Text(
                "Çalışıyorsan beklenen aylık net gelir",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                formatTry(shownIncome),
                style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { contentDescription = formatTry(income) },
            )
        }
    }
}

private fun phraseOf(o: Outcome) = when (o) {
    Outcome.KAMU -> "devlette (kamuda) çalışıyor olacaksın"
    Outcome.KURUMSAL -> "kurumsal bir şirkette çalışıyor olacaksın"
    Outcome.KOBI -> "küçük ya da orta ölçekli bir işletmede çalışıyor olacaksın"
    Outcome.SERBEST -> "kendi işini yapıyor olacaksın"
    Outcome.YURTDISI -> "yurt dışında çalışıyor olacaksın"
    Outcome.AKADEMI -> "akademide ya da lisansüstü eğitimde olacaksın"
    Outcome.OGRENCI -> "hâlâ öğrenci olacaksın"
    Outcome.ISSIZ -> "iş arıyor olacaksın"
}

@Composable
private fun OutcomeRow(s: OutcomeShare) {
    val color = LocalChartColors.current.of(s.outcome)
    val shown = rememberCountUp((s.probability * 100).roundToInt(), durationMs = 700)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(12.dp))
        Text(s.outcome.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f))
        Text(
            if (s.probability < 0.01) formatPercent(s.probability) else "%$shown",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun YokAtlasSheet(program: Program, year: Int) {
    val uriHandler = LocalUriHandler.current
    val form = LocalFormColors.current
    Sheet {
        SectionHeading(
            "YÖK Atlas $year",
            "${program.info.faculty}, ${program.info.years} yıl" + (program.info.scoreType?.let { ", $it puan türü" } ?: ""),
        )
        program.info.variants.forEachIndexed { i, v ->
            if (i > 0) Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(form.inkTint))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClickLabel = "YÖK Atlas'ta aç") { uriHandler.openUri(v.yokAtlasUrl) }
                    .padding(vertical = 10.dp),
            ) {
                Text(v.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                val place = listOfNotNull(v.faculty?.takeIf { it != program.info.faculty }, v.city).joinToString(", ")
                if (place.isNotEmpty()) {
                    Text(place, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                VariantStats(v)
            }
        }
        Text(
            "Bir satıra dokunursan programın YÖK Atlas sayfası açılır.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun VariantStats(v: ProgramVariant) {
    val stats = buildList {
        add((v.minScore?.let(::formatScore) ?: "–") to "taban puan")
        add((v.rank?.let(::formatInt) ?: "–") to "başarı sırası")
        add("${v.quota}" to "kontenjan")
        v.fee?.let { add(formatTryShort(it) to "yıllık ücret") }
    }
    Row(Modifier.fillMaxWidth()) {
        stats.forEach { (value, label) ->
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.yourfutureposition.ui.theme.Display),
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit) {
    val form = LocalFormColors.current
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, form.ink, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleSmall, color = form.ink, fontWeight = FontWeight.SemiBold) }
}
