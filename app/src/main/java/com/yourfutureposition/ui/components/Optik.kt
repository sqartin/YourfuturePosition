package com.yourfutureposition.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfutureposition.ui.theme.Display
import com.yourfutureposition.ui.theme.LocalFormColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

/**
 * Optik form yuvarlağı. Boşken mürekkep çizgili; seçilince kurşun kalemle dolar
 * (merkezden dışa doğru, hafif yaylanarak).
 */
@Composable
fun OptikBubble(text: String, selected: Boolean, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    val form = LocalFormColors.current
    val reduce = LocalReduceMotion.current
    val fill by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduce) tween(0) else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "bubbleFill",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2
            drawCircle(form.ink, radius = r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            if (fill > 0f) drawCircle(form.graphite, radius = (r - 0.5.dp.toPx()) * fill.coerceAtMost(1.08f))
        }
        Text(
            text,
            fontFamily = Display,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (text.length > 2) 11.sp else 14.sp,
            color = if (fill > 0.5f) form.onGraphite else form.ink,
            textAlign = TextAlign.Center,
        )
    }
}

/** Seçeneklerden oluşan yuvarlak ızgarası (ör. 0–9 rakamları, 1–10 yıl). */
@Composable
fun <T> BubbleGrid(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    columns: Int,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    description: (T) -> String = label,
) {
    Column(modifier.selectableGroup()) {
        options.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { option ->
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .selectable(selected = option == selected, role = Role.RadioButton) { onSelect(option) }
                            .semantics { contentDescription = description(option) },
                        contentAlignment = Alignment.Center,
                    ) { OptikBubble(label(option), option == selected) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Çoktan seçmeli soru şıkkı: "A  Sınava hazırlanıyorum". */
@Composable
fun AnswerOption(letter: String, text: String, selected: Boolean, onClick: () -> Unit) {
    val form = LocalFormColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .drawBehind {
                drawLine(form.inkTint, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OptikBubble(letter, selected, size = 30.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Numaralı form bölümü başlığı (adımlar gerçekten sıralı olduğu için numara bilgi taşır). */
@Composable
fun FormStep(number: Int, title: String, hint: String? = null, content: @Composable () -> Unit) {
    val form = LocalFormColors.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(24.dp).drawBehind { drawRect(form.ink) },
                contentAlignment = Alignment.Center,
            ) {
                Text("$number", color = form.sheet, fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 34.dp, top = 2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

/** Sayıyı eski değerinden yenisine doğru sayarak gösterir (ilk gösterimde 0'dan). */
@Composable
fun rememberCountUp(target: Int, durationMs: Int = 900): Int {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) target.toFloat() else 0f) }
    LaunchedEffect(target, reduce) {
        if (reduce) anim.snapTo(target.toFloat())
        else anim.animateTo(target.toFloat(), tween(durationMs, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    return anim.value.toInt()
}
