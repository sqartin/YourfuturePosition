package com.yourfutureposition.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.components.Chip
import com.yourfutureposition.ui.components.glass
import com.yourfutureposition.ui.components.pressable
import com.yourfutureposition.ui.components.staggerIn
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import java.text.NumberFormat
import java.util.Locale

private val TR = Locale("tr", "TR")
private val trNumber = NumberFormat.getIntegerInstance(TR)
private val trDecimal = NumberFormat.getNumberInstance(TR).apply {
    minimumFractionDigits = 2; maximumFractionDigits = 2
}

fun formatTry(v: Number) = "${trNumber.format(v)} ₺"
fun formatEur(v: Int) = "€${trNumber.format(v)}"
fun formatInt(v: Number): String = trNumber.format(v)
fun formatScore(v: Double): String = trDecimal.format(v)

/** "%51"; 1'in altındaki pozitif değerler "<%1". */
fun formatPercent(p: Double): String {
    val pct = p * 100
    return if (pct > 0 && pct < 1) "<%1" else "%${kotlin.math.round(pct).toInt()}"
}

/** Kısa para: 161.000 ₺ -> "161 bin ₺". */
fun formatTryShort(v: Number): String {
    val d = v.toDouble()
    return if (d >= 1000) "${trNumber.format(kotlin.math.round(d / 1000))} bin ₺" else formatTry(v)
}

/** Cam yuvarlak geri düğmesi. */
@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).glass(CircleShape).pressable(onClickLabel = "Geri", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = LocalAppColors.current.text)
    }
}

/** Ekran başlığı: geri düğmesi, büyük başlık ve isteğe bağlı alt başlık (sırayla belirir). */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 8.dp)) {
        if (onBack != null) {
            BackButton(onBack)
            Spacer(Modifier.height(18.dp))
        } else {
            Spacer(Modifier.height(24.dp))
        }
        Text(
            title, style = MaterialTheme.typography.headlineLarge, color = c.text,
            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.staggerIn(0),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textMuted,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp).staggerIn(1),
            )
        }
    }
}

/** Cam arama kutusu. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)
            .glass(RoundedCornerShape(22.dp))
            .heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = c.textMuted)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.textFaint, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                cursorBrush = SolidColor(c.accentMid),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.size(40.dp).pressable(onClickLabel = "Aramayı temizle") { onChange("") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.Clear, contentDescription = "Aramayı temizle", tint = c.textMuted) }
        }
    }
}

/** Tekli seçim hapları. */
@Composable
fun <T> PillGroup(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            Chip(label, value == selected, minWidth = 88.dp) { onSelect(value) }
        }
    }
}

/** Bölüm başlığı + isteğe bağlı açıklama. */
@Composable
fun SectionHeading(title: String, hint: String? = null) {
    val c = LocalAppColors.current
    Column(Modifier.padding(bottom = 14.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = c.text)
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.textMuted, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/** Dönen degrade halka. */
@Composable
fun Loading(modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val angle = if (reduce) null else rememberInfiniteTransition(label = "spin")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "angle")
    Box(modifier.fillMaxWidth().padding(56.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(40.dp)) {
            rotate(angle?.value ?: 0f) {
                drawArc(
                    Brush.sweepGradient(listOf(c.accentStart.copy(alpha = 0f), c.accentStart, c.accentMid, c.accentEnd)),
                    startAngle = 0f, sweepAngle = 300f, useCenter = false,
                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
fun EmptyResult(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalAppColors.current.textMuted,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
    )
}
