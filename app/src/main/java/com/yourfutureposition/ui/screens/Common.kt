package com.yourfutureposition.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.theme.LocalFormColors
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

/** Ekran başlığı: geri tuşu, büyük başlık ve isteğe bağlı alt başlık. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 20.dp, top = 4.dp)) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Dolgu zeminli arama kutusu. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val form = LocalFormColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp)).background(form.sheet)
            .heightIn(min = 52.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = form.eraser)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = form.eraser, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(form.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onChange("") }) {
                Icon(Icons.Default.Clear, contentDescription = "Aramayı temizle", tint = form.eraser)
            }
        }
    }
}

/** Seçimi kurşun kalemle doldurulmuş hap olarak gösteren tekli seçim. */
@Composable
fun <T> PillGroup(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val form = LocalFormColors.current
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSel = value == selected
            val bg by animateColorAsState(if (isSel) form.graphite else form.sheet, label = "pillBg")
            val fg by animateColorAsState(if (isSel) form.onGraphite else form.graphite, label = "pillFg")
            Box(
                Modifier.clip(CircleShape).background(bg)
                    .selectable(isSel, role = Role.RadioButton) { onSelect(value) }
                    .heightIn(min = 40.dp).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelLarge, color = fg) }
        }
    }
}

/** Kâğıt üzerindeki form alanı. */
@Composable
fun Sheet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(LocalFormColors.current.sheet)
            .padding(20.dp),
        content = content,
    )
}

/** Bölüm başlığı + isteğe bağlı açıklama. */
@Composable
fun SectionHeading(title: String, hint: String? = null) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        if (hint != null) {
            Text(
                hint, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LocalFormColors.current.ink, modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
    }
}

/** Ana eylem düğmesi (mürekkep dolgulu). */
@Composable
fun InkButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val form = LocalFormColors.current
    val bg by animateColorAsState(if (enabled) form.ink else form.inkTint, label = "btnBg")
    val fg by animateColorAsState(if (enabled) form.sheet else form.eraser, label = "btnFg")
    Box(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = fg) }
}
