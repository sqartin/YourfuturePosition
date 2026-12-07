package com.yourfutureposition.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Program
import com.yourfutureposition.data.ProgramVariant
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.GroupedSection
import com.yourfutureposition.ui.components.RowDivider
import com.yourfutureposition.ui.components.SecondaryButton
import com.yourfutureposition.ui.components.SegmentedControl
import com.yourfutureposition.ui.components.rememberCountUp
import com.yourfutureposition.ui.components.rememberReveal
import com.yourfutureposition.ui.components.rowClickable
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
    val reveal = rememberReveal(durationMs = 900, delayMs = 200)
    var highlighted by remember { mutableStateOf<Outcome?>(null) }
    val studying = p.yearsSinceGraduation < 0
    val section = Modifier.padding(horizontal = 16.dp)

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        ScreenHeader(title = program.department.name, subtitle = program.university.name, onBack = { state.back() }, backLabel = "Bölümler")

        Text(
            "Kaç yıl sonra?", style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
            modifier = Modifier.padding(start = 32.dp, top = 20.dp, bottom = 7.dp),
        )
        SegmentedControl(
            labels = (1..AppState.MAX_HORIZON).map { "$it" },
            selected = state.horizon - 1,
            onSelect = { state.horizon = it + 1 },
            descriptions = (1..AppState.MAX_HORIZON).map { "$it yıl sonra" },
            modifier = section,
        )
        Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
            GroupedSection(section) {
                Summary(p, reveal, highlighted)
                if (!studying) {
                    RowDivider()
                    p.shares.filter { it.probability > 0.001 }.sortedByDescending { it.probability }.forEachIndexed { i, s ->
                        if (i > 0) RowDivider(startInset = 38.dp)
                        OutcomeRow(
                            s, highlighted = highlighted == s.outcome,
                            dimmed = highlighted != null && highlighted != s.outcome,
                        ) { highlighted = if (highlighted == s.outcome) null else s.outcome }
                    }
                }
            }

            p.expectedMonthlyIncome?.let { income ->
                GroupedSection(section, footer = "Çalışma ihtimallerine göre ağırlıklı ortalama, ${catalog.meta.referenceYear} TL'si ile.") {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Beklenen aylık net gelir", style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f))
                        val shown = rememberCountUp(income, durationMs = 900, delayMs = 200)
                        Text(
                            formatTry(shown), style = MaterialTheme.typography.titleMedium, color = c.text,
                            modifier = Modifier.semantics { contentDescription = formatTry(income) },
                        )
                    }
                }
            }

            GroupedSection(section, title = "Yıllara göre", footer = "Bir sütuna dokunarak o yılı seçebilirsin.") {
                Column(Modifier.padding(16.dp)) {
                    TimelineChart(timeline, state.horizon) { state.horizon = it }
                    Spacer(Modifier.height(12.dp))
                    Legend(Outcome.entries.filter { o -> timeline.any { it.probabilityOf(o) > 0.001 } })
                }
            }

            if (!studying && p.shares.any { it.salary != null && it.probability > 0.01 }) {
                GroupedSection(section, title = "Aylık net maaş", footer = "Nokta ortanca maaş, çubuk alt ve üst sınır.") {
                    Column(Modifier.padding(16.dp)) { SalaryRangeChart(p.shares, reveal) }
                }
            }

            YokAtlasSection(program, catalog.meta.referenceYear, section)

            GroupedSection(section, title = "Mezunlar nerede çalışıyor?") {
                catalog.rolesOf(program.department).forEachIndexed { i, r ->
                    if (i > 0) RowDivider()
                    Text(
                        r, style = MaterialTheme.typography.bodyLarge, color = c.text,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 11.dp),
                    )
                }
            }

            Column(section) {
                SecondaryButton("Bilgilerimi değiştir", onClick = state::editProfile)
                Text(
                    "Bu bir tahmindir, kesin sonuç değildir. Resmî bir YÖK ya da ÖSYM uygulaması değildir. " +
                        "Maaşlar aylık net ve ${catalog.meta.referenceYear} TL'si cinsinden (enflasyondan arındırılmış). " +
                        "${catalog.meta.note} Kaynak: ${catalog.meta.source}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                )
                TextLink("Hakkında ve gizlilik", Modifier.padding(start = 12.dp), onClick = state::openAbout)
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

/** Üst özet: en olası durumun yüzdesi sayarak gelir, cümle ve dağılım çubuğu. */
@Composable
private fun Summary(p: Projection, reveal: Float, highlighted: Outcome?) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val since = p.yearsSinceGraduation
    val focus = highlighted?.let { h -> p.shares.firstOrNull { it.outcome == h } } ?: p.mostLikely
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(
            "${p.horizonYears} yıl sonra, ${p.ageAtHorizon} yaşında",
            style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
        )
        if (since < 0) {
            Text("Hâlâ öğrenci olacaksın", style = MaterialTheme.typography.headlineMedium, color = c.text,
                modifier = Modifier.padding(top = 6.dp))
            Text(
                "Mezuniyetine o tarihten sonra yaklaşık ${ceil(-since).toInt()} yıl kalacak. Mezuniyet sonrasını görmek için " +
                    "yukarıdan daha ileri bir yıl seç.",
                style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp),
            )
            return@Column
        }
        val pct = (focus.probability * 100).roundToInt()
        val shown = rememberCountUp(pct, durationMs = 800, delayMs = 150)
        Text(
            "%$shown", style = MaterialTheme.typography.displayLarge, color = c.brand,
            modifier = Modifier.padding(top = 2.dp).semantics { contentDescription = "Yüzde $pct" },
        )
        AnimatedContent(
            targetState = focus.outcome,
            transitionSpec = {
                if (reduce) ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
                else fadeIn(tween(220, 60)) togetherWith fadeOut(tween(100))
            },
            label = "phrase",
        ) { o -> Text("ihtimalle ${phraseOf(o)}.", style = MaterialTheme.typography.titleLarge, color = c.text) }
        Spacer(Modifier.height(16.dp))
        DistributionBar(p.shares, reveal, highlighted)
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
private fun YokAtlasSection(program: Program, year: Int, modifier: Modifier) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val c = LocalAppColors.current
    // Yalnızca YÖK Atlas adreslerini açar; tarayıcı yoksa çökmek yerine bilgi verir.
    fun open(url: String) {
        if (!url.startsWith("https://yokatlas.yok.gov.tr/")) return
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(context, "Bağlantıyı açacak bir tarayıcı bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }
    GroupedSection(
        modifier,
        title = "YÖK Atlas $year",
        footer = "${program.info.faculty}, ${program.info.years} yıl" +
            (program.info.scoreType?.let { ", $it puan türü" } ?: "") + ". Bir satıra dokunursan YÖK Atlas sayfası açılır.",
    ) {
        program.info.variants.forEachIndexed { i, v ->
            if (i > 0) RowDivider()
            Row(
                Modifier.fillMaxWidth()
                    .rowClickable(onClickLabel = "YÖK Atlas'ta aç") { open(v.yokAtlasUrl) }
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(v.name, style = MaterialTheme.typography.bodyLarge, color = c.text)
                    val place = listOfNotNull(v.faculty?.takeIf { it != program.info.faculty }, v.city).joinToString(", ")
                    if (place.isNotEmpty()) Text(place, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    VariantStats(v)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
            }
        }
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
                Text(value, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }
}
