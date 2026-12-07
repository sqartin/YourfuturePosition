package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Program
import com.yourfutureposition.data.ProgramVariant
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.components.GlassCard
import com.yourfutureposition.ui.components.GradientText
import com.yourfutureposition.ui.components.glass
import com.yourfutureposition.ui.components.pressable
import com.yourfutureposition.ui.components.rememberCountUp
import com.yourfutureposition.ui.components.staggerIn
import com.yourfutureposition.ui.theme.Display
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun ResultScreen(state: AppState, scroll: ScrollState = rememberScrollState()) {
    val program = state.program ?: return
    val catalog = state.catalog ?: return
    val age = state.age ?: return
    val stage = state.stage
    val c = LocalAppColors.current
    val timeline = remember(program, age, stage) { state.timeline() }
    val p = timeline.firstOrNull { it.horizonYears == state.horizon } ?: state.projection() ?: return
    val reveal = rememberReveal(durationMs = 1400, delayMs = 250)
    var highlighted by remember { mutableStateOf<Outcome?>(null) }
    val studying = p.yearsSinceGraduation < 0

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        ScreenHeader(title = program.department.name, subtitle = program.university.name, onBack = { state.back() })
        Spacer(Modifier.height(18.dp))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Hero(p, reveal, highlighted, { highlighted = it }, Modifier.staggerIn(2))

            GlassCard(Modifier.staggerIn(3)) {
                SectionHeading("Yıl yıl", "Bir yıla dokun; yukarıdaki halka ve aşağıdaki her şey o yıla göre değişir.")
                TimelineChart(timeline, state.horizon) { state.horizon = it }
                Spacer(Modifier.height(10.dp))
                Legend(Outcome.entries.filter { o -> timeline.any { it.probabilityOf(o) > 0.001 } })
            }

            if (!studying) {
                GlassCard(Modifier.staggerIn(4)) {
                    SectionHeading("${p.horizonYears} yıl sonra olasılıklar", "Bir satıra dokunursan halkada parlar.")
                    p.shares.filter { it.probability > 0.001 }.sortedByDescending { it.probability }.forEach { s ->
                        OutcomeRow(
                            s, highlighted = highlighted == s.outcome,
                            dimmed = highlighted != null && highlighted != s.outcome, reveal = reveal,
                        ) { highlighted = if (highlighted == s.outcome) null else s.outcome }
                    }
                }
                if (p.shares.any { it.salary != null && it.probability > 0.01 }) {
                    GlassCard(Modifier.staggerIn(5)) {
                        SectionHeading("Aylık net maaş", "Beyaz nokta ortanca maaş, renkli çubuk alt ve üst sınır.")
                        SalaryRangeChart(p.shares, reveal)
                    }
                }
            }

            YokAtlasCard(program, catalog.meta.referenceYear)

            GlassCard {
                SectionHeading("Mezunlar nerede çalışıyor?")
                catalog.rolesOf(program.department).forEach { r ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(c.accentHorizontal))
                        Spacer(Modifier.width(12.dp))
                        Text(r, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }

            Text(
                "Maaşlar aylık net ve ${catalog.meta.referenceYear} TL'si cinsinden (enflasyondan arındırılmış). " +
                    "${catalog.meta.note} Kaynak: ${catalog.meta.source}.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textFaint,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            Box(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).pressable(onClick = state::editProfile)
                    .glass(RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("Yaşımı ya da durumumu değiştir", style = MaterialTheme.typography.titleMedium, color = c.text) }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

/** Açılış anı: halka dönerek çizilir, ortadaki yüzde sayarak gelir. */
@Composable
private fun Hero(p: Projection, reveal: Float, highlighted: Outcome?, onHighlight: (Outcome?) -> Unit, modifier: Modifier) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val since = p.yearsSinceGraduation
    val focus = highlighted?.let { h -> p.shares.firstOrNull { it.outcome == h } } ?: p.mostLikely
    GlassCard(modifier, padding = 20.dp) {
        Box(
            Modifier.align(Alignment.CenterHorizontally).glass(CircleShape, strong = true)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text("${p.horizonYears} yıl sonra, ${p.ageAtHorizon} yaşında", style = MaterialTheme.typography.labelLarge, color = c.text)
        }
        Spacer(Modifier.height(18.dp))
        DonutChart(
            shares = p.shares, reveal = reveal, highlighted = highlighted, onSelect = onHighlight,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            val pct = (focus.probability * 100).roundToInt()
            val shown = rememberCountUp(pct, durationMs = 1300, delayMs = 250)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${focus.outcome.shortLabel} yüzde $pct" },
            ) {
                GradientText("%$shown", MaterialTheme.typography.displayMedium)
                AnimatedContent(
                    targetState = focus.outcome,
                    transitionSpec = {
                        if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                        else (fadeIn(tween(260, 80)) + scaleIn(tween(320, easing = EaseOutQuint), 0.85f)) togetherWith fadeOut(tween(120))
                    },
                    label = "centerLabel",
                ) { o -> Text(o.shortLabel, style = MaterialTheme.typography.titleMedium, color = c.textMuted) }
            }
        }
        Spacer(Modifier.height(18.dp))
        AnimatedContent(
            targetState = focus.outcome to (focus.probability * 100).roundToInt(),
            transitionSpec = {
                if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                else fadeIn(tween(300, 100)) togetherWith fadeOut(tween(120))
            },
            label = "phrase",
            modifier = Modifier.fillMaxWidth(),
        ) { (o, pct) ->
            Text(
                if (o == Outcome.OGRENCI && since < 0) "Bu tarihte hâlâ öğrenci olacaksın."
                else "%$pct ihtimalle ${phraseOf(o)}.",
                style = MaterialTheme.typography.headlineSmall, color = c.text, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (since < 0) {
            Text(
                "Mezuniyetine o tarihten sonra yaklaşık ${ceil(-since).toInt()} yıl kalacak. Mezuniyet sonrasını görmek için " +
                    "aşağıdan daha ileri bir yıl seç.",
                style = MaterialTheme.typography.bodyMedium, color = c.textMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        p.expectedMonthlyIncome?.let { income ->
            Spacer(Modifier.height(18.dp))
            val shownIncome = rememberCountUp(income, durationMs = 1500, delayMs = 400)
            Column(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), strong = true).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Çalışıyorsan beklenen aylık net gelir", style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
                GradientText(
                    formatTry(shownIncome), MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { contentDescription = formatTry(income) },
                )
            }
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
private fun YokAtlasCard(program: Program, year: Int) {
    val uriHandler = LocalUriHandler.current
    val c = LocalAppColors.current
    GlassCard {
        SectionHeading(
            "YÖK Atlas $year",
            "${program.info.faculty}, ${program.info.years} yıl" + (program.info.scoreType?.let { ", $it puan türü" } ?: ""),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            program.info.variants.forEach { v ->
                Column(
                    Modifier.fillMaxWidth()
                        .pressable(onClickLabel = "YÖK Atlas'ta aç") { uriHandler.openUri(v.yokAtlasUrl) }
                        .glass(RoundedCornerShape(20.dp), strong = true)
                        .padding(14.dp),
                ) {
                    Text(v.name, style = MaterialTheme.typography.titleSmall, color = c.text)
                    val place = listOfNotNull(v.faculty?.takeIf { it != program.info.faculty }, v.city).joinToString(", ")
                    if (place.isNotEmpty()) {
                        Text(place, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                    }
                    Spacer(Modifier.height(10.dp))
                    VariantStats(v)
                }
            }
        }
        Text(
            "Bir karta dokunursan programın YÖK Atlas sayfası açılır.",
            style = MaterialTheme.typography.bodySmall, color = c.textFaint,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun VariantStats(v: ProgramVariant) {
    val c = LocalAppColors.current
    val stats = buildList {
        add((v.minScore?.let(::formatScore) ?: "–") to "taban puan")
        add((v.rank?.let(::formatInt) ?: "–") to "başarı sırası")
        add("${v.quota}" to "kontenjan")
        v.fee?.let { add(formatTryShort(it) to "yıllık ücret") }
    }
    Row(Modifier.fillMaxWidth()) {
        stats.forEach { (value, label) ->
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Display), color = c.text, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
        }
    }
}
