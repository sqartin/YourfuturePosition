package com.yourfutureposition.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.components.EaseInOutCubic
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.theme.Display
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalChartColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import kotlin.math.atan2
import kotlin.math.hypot

/** Ekran ilk açıldığında 0'dan 1'e giden açılış ilerlemesi (hareket azaltılmışsa hep 1). */
@Composable
fun rememberReveal(durationMs: Int = 1100, delayMs: Int = 0): Float {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (reduce) anim.snapTo(1f)
        else anim.animateTo(1f, tween(durationMs, delayMillis = delayMs, easing = EaseOutQuint))
    }
    return anim.value
}

/** Her durumun olasılığını ayrı ayrı canlandırır; yıl değişince dilimler akarak yeni yerine geçer. */
@Composable
private fun animatedShares(shares: List<OutcomeShare>): Map<Outcome, Float> {
    val reduce = LocalReduceMotion.current
    return Outcome.entries.associateWith { o ->
        val target = shares.firstOrNull { it.outcome == o }?.probability?.toFloat() ?: 0f
        val v by animateFloatAsState(target, if (reduce) tween(0) else tween(600, easing = EaseInOutCubic), label = "share")
        v
    }
}

/**
 * Halka grafik: açılışta saat yönünde dönerek çizilir. Bir dilime dokununca o dilim kalınlaşır,
 * diğerleri solar ([onSelect] null ile seçim kalkar). Ortasına [center] çizilir.
 */
@Composable
fun DonutChart(
    shares: List<OutcomeShare>,
    reveal: Float,
    highlighted: Outcome?,
    onSelect: (Outcome?) -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 248.dp,
    center: @Composable () -> Unit,
) {
    val colors = LocalChartColors.current
    val reduce = LocalReduceMotion.current
    val values = animatedShares(shares)
    val emphasis = Outcome.entries.associateWith { o ->
        val target = when (highlighted) { null -> 0.5f; o -> 1f; else -> 0f }
        val v by animateFloatAsState(target, if (reduce) tween(0) else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "emph")
        v
    }
    val visible = shares.filter { it.probability > 0.001 }
    Box(
        modifier.size(diameter)
            .semantics { contentDescription = visible.joinToString { "${it.outcome.shortLabel} ${formatPercent(it.probability)}" } },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(shares) {
                detectTapGestures { p ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = hypot(p.x - cx, p.y - cy)
                    if (r < size.width * 0.28f || r > size.width * 0.52f) { onSelect(null); return@detectTapGestures }
                    // 12 yönünden saat yönünde açı (0..1)
                    var a = Math.toDegrees(atan2((p.y - cy).toDouble(), (p.x - cx).toDouble())).toFloat() + 90f
                    if (a < 0) a += 360f
                    val total = values.values.sum()
                    var acc = 0f
                    for (o in Outcome.entries) {
                        acc += values.getValue(o) / total * 360f
                        if (a <= acc) { onSelect(if (highlighted == o) null else o); break }
                    }
                }
            },
        ) {
            val base = 26.dp.toPx()
            val extra = 10.dp.toPx()
            val gapDeg = 2.2f
            val total = values.values.sum().coerceAtLeast(0.0001f)
            val radius = size.minDimension / 2 - (base + extra) / 2
            val sweepTotal = 360f * reveal
            // Açılışta hafif dönerek gelir.
            var start = -90f - 60f * (1f - reveal)
            val active = Outcome.entries.filter { values.getValue(it) > 0.003f }
            active.forEach { o ->
                val sweep = values.getValue(o) / total * sweepTotal
                val e = emphasis.getValue(o)
                val width = base + extra * (if (highlighted == null) 0f else e)
                val alpha = if (highlighted == null) 1f else 0.28f + 0.72f * e
                val drawSweep = (sweep - if (active.size > 1) gapDeg else 0f).coerceAtLeast(0.5f)
                drawArc(
                    color = colors.of(o).copy(alpha = alpha),
                    startAngle = start + (if (active.size > 1) gapDeg / 2 else 0f),
                    sweepAngle = drawSweep,
                    useCenter = false,
                    topLeft = Offset(size.width / 2 - radius, size.height / 2 - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width),
                )
                start += sweep
            }
        }
        center()
    }
}

/** Olasılık satırı: renk, ad, oranı gösteren ince çubuk ve yüzde. Dokununca halkada vurgulanır. */
@Composable
fun OutcomeRow(s: OutcomeShare, highlighted: Boolean, dimmed: Boolean, reveal: Float, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val color = LocalChartColors.current.of(s.outcome)
    val reduce = LocalReduceMotion.current
    val bar by animateFloatAsState(s.probability.toFloat(), if (reduce) tween(0) else tween(600, easing = EaseInOutCubic), label = "rowBar")
    val alpha by animateFloatAsState(if (dimmed) 0.45f else 1f, tween(200), label = "rowAlpha")
    val bg by animateFloatAsState(if (highlighted) 1f else 0f, tween(200), label = "rowBg")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(c.glassStrong.copy(alpha = c.glassStrong.alpha * bg))
            .selectable(highlighted, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color.copy(alpha = alpha)))
            Spacer(Modifier.width(12.dp))
            Text(s.outcome.label, style = MaterialTheme.typography.bodyLarge, color = c.text.copy(alpha = alpha), modifier = Modifier.weight(1f))
            Text(formatPercent(s.probability), style = MaterialTheme.typography.titleLarge, color = c.text.copy(alpha = alpha))
        }
        Canvas(Modifier.padding(start = 24.dp, top = 6.dp).fillMaxWidth().height(6.dp)) {
            drawRoundRect(c.glassStrong, cornerRadius = CornerRadius(3.dp.toPx()))
            drawRoundRect(
                color.copy(alpha = alpha), size = Size(size.width * bar * reveal, size.height),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
    }
}

/** Renk + kısa ad lejantı. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(outcomes: List<Outcome>) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        outcomes.forEach { o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors.of(o)))
                Spacer(Modifier.width(6.dp))
                Text(o.shortLabel, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            }
        }
    }
}

/**
 * Yıllara göre yığılmış sütunlar; açılışta soldan sağa sırayla yükselir. Altta, seçili yılın
 * arkasında degrade bir hap kayarak yer değiştirir. Dokunmak yılı seçer.
 * Alttan üste sıra, lejant sırasıyla aynıdır.
 */
@Composable
fun TimelineChart(timeline: List<Projection>, selectedYear: Int, onSelect: (Int) -> Unit) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val reveal = rememberReveal(durationMs = 1300, delayMs = 250)
    val n = timeline.size.coerceAtLeast(1)
    val selectedIndex = timeline.indexOfFirst { it.horizonYears == selectedYear }.coerceAtLeast(0)
    Column {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            timeline.forEachIndexed { i, p ->
                val selected = i == selectedIndex
                val alpha by animateFloatAsState(if (selected) 1f else 0.5f, if (reduce) tween(0) else tween(260), label = "colAlpha")
                val start = i.toFloat() / n * 0.5f
                val local = EaseOutQuint.transform(((reveal - start) / 0.5f).coerceIn(0f, 1f))
                val top = p.mostLikely
                Box(
                    Modifier.weight(1f)
                        .selectable(selected, role = Role.RadioButton) { onSelect(p.horizonYears) }
                        .semantics {
                            contentDescription = "${p.horizonYears} yıl sonra: en olası ${top.outcome.shortLabel} ${formatPercent(top.probability)}"
                        },
                ) {
                    Canvas(Modifier.padding(horizontal = 3.dp).fillMaxWidth().height(160.dp).clip(RoundedCornerShape(10.dp))) {
                        val gap = 2.dp.toPx()
                        val shares = p.shares.filter { it.probability > 0.001 }
                        val usable = size.height - gap * (shares.size - 1).coerceAtLeast(0)
                        val total = shares.sumOf { it.probability }.toFloat().coerceAtLeast(0.0001f)
                        val limitTop = size.height * (1f - local)
                        var bottom = size.height
                        shares.forEach { s ->
                            val h = usable * s.probability.toFloat() / total
                            val segTop = maxOf(bottom - h, limitTop)
                            if (bottom > segTop) {
                                drawRect(colors.of(s.outcome).copy(alpha = alpha), Offset(0f, segTop), Size(size.width, bottom - segTop))
                            }
                            bottom -= h + gap
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Yıl etiketleri + kayan degrade hap
        BoxWithConstraints(Modifier.fillMaxWidth().height(40.dp)) {
            val cell = maxWidth / n
            val x by animateDpAsState(
                cell * selectedIndex,
                if (reduce) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "yearPill",
            )
            Box(
                Modifier.offset(x = x).width(cell).fillMaxSize().padding(horizontal = 2.dp)
                    .clip(CircleShape).background(c.accentHorizontal),
            )
            Row(Modifier.fillMaxSize()) {
                timeline.forEachIndexed { i, p ->
                    val selected = i == selectedIndex
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(CircleShape)
                            .selectable(selected, role = Role.RadioButton) { onSelect(p.horizonYears) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${p.horizonYears}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) c.night else c.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Text(
            "yıl sonra",
            style = MaterialTheme.typography.labelSmall, color = c.textFaint,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
        )
    }
}

/**
 * Aylık net maaş aralıkları ortak bir ₺ ekseninde: alt–üst aralık çubuğu ve ortanca noktası.
 * Yurt dışı maaşları (€) TL karşılığına çevrilerek aynı eksene konur.
 */
@Composable
fun SalaryRangeChart(shares: List<OutcomeShare>, reveal: Float) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val rows = shares.filter { it.salary != null && it.probability > 0.01 }
    if (rows.isEmpty()) return

    fun tryRange(s: OutcomeShare): Triple<Float, Float, Float> {
        val r = s.salary!!
        val k = if (r.currency == "EUR") (s.salaryTryEquivalent ?: r.median).toFloat() / r.median else 1f
        return Triple(r.low * k, r.median * k, r.high * k)
    }
    val axisMax = niceCeil(rows.maxOf { tryRange(it).third })

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        rows.forEach { s ->
            val (low, median, high) = tryRange(s)
            val color = colors.of(s.outcome)
            val spec = if (reduce) tween<Float>(0) else tween(600, easing = EaseInOutCubic)
            val aLow by animateFloatAsState(low / axisMax, spec, label = "low")
            val aMed by animateFloatAsState(median / axisMax, spec, label = "med")
            val aHigh by animateFloatAsState(high / axisMax, spec, label = "high")
            val r = s.salary!!
            val fmt: (Int) -> String = if (r.currency == "EUR") ::formatEur else ::formatTry
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "${s.outcome.label}: ${fmt(r.low)} ile ${fmt(r.high)} arası, ortanca ${fmt(r.median)}"
                },
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.padding(bottom = 5.dp).size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(8.dp))
                    Text(s.outcome.shortLabel, style = MaterialTheme.typography.titleSmall, color = c.text, modifier = Modifier.weight(1f))
                    Text(fmt(r.median), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Display), color = c.text)
                }
                Canvas(Modifier.fillMaxWidth().height(22.dp)) {
                    val cy = size.height / 2
                    val w = size.width
                    drawRoundRect(c.glassStrong, Offset(0f, cy - 2.dp.toPx()), Size(w, 4.dp.toPx()), CornerRadius(4f))
                    val x0 = aLow * w * reveal
                    val x1 = aHigh * w * reveal
                    val bar = 10.dp.toPx()
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.75f), color.copy(alpha = 0.35f)), startX = x0, endX = x1),
                        Offset(x0, cy - bar / 2), Size((x1 - x0).coerceAtLeast(0f), bar), CornerRadius(bar / 2),
                    )
                    val xm = aMed * w * reveal
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent), Offset(xm, cy), 14.dp.toPx()), 14.dp.toPx(), Offset(xm, cy))
                    drawCircle(Color.White, 6.dp.toPx(), Offset(xm, cy))
                    drawCircle(color, 3.5.dp.toPx(), Offset(xm, cy))
                }
                Text(
                    "${fmt(r.low)} ile ${fmt(r.high)} arası" + (s.salaryTryEquivalent?.let { ", yaklaşık ${formatTry(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = c.textMuted,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(0f, axisMax / 2, axisMax).forEachIndexed { i, v ->
                Text(
                    if (v == 0f) "0" else formatTryShort(v),
                    style = MaterialTheme.typography.labelSmall, color = c.textFaint,
                    textAlign = when (i) { 0 -> TextAlign.Start; 1 -> TextAlign.Center; else -> TextAlign.End },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Eksen için yuvarlak üst sınır (ör. 187.000 -> 200.000). */
private fun niceCeil(v: Float): Float {
    if (v <= 0f) return 1f
    val step = when {
        v <= 50_000 -> 10_000f
        v <= 200_000 -> 25_000f
        v <= 500_000 -> 50_000f
        else -> 100_000f
    }
    return kotlin.math.ceil(v / step) * step
}
