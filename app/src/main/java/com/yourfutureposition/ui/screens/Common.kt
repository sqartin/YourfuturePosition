package com.yourfutureposition.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.components.buttonClickable
import com.yourfutureposition.ui.theme.LocalAppColors
import java.text.NumberFormat
import java.util.Locale

private val TR = Locale.forLanguageTag("tr-TR")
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

/** Üst çubuktaki "‹ Geri" düğmesi. */
@Composable
fun BackButton(label: String = "Geri", onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.heightIn(min = 44.dp).buttonClickable(onClickLabel = label, onClick = onClick).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = c.brand, modifier = Modifier.size(30.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = c.brand)
    }
}

/** Başlık çubuğundaki yazı bağlantısı ("Hakkında"). */
@Composable
fun TextLink(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 44.dp).buttonClickable(onClickLabel = text, onClick = onClick).padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.bodyLarge, color = LocalAppColors.current.brand) }
}

/** Ekran başlığı: geri düğmesi ve büyük başlık. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, backLabel: String = "Geri") {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp)) {
        Box(Modifier.height(44.dp), contentAlignment = Alignment.CenterStart) {
            if (onBack != null) Box(Modifier.padding(start = 0.dp)) { BackButton(backLabel, onBack) }
        }
        Text(
            title, style = MaterialTheme.typography.headlineLarge, color = c.text,
            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
        )
        if (subtitle != null) {
            Text(
                subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** Gri dolgulu arama kutusu. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(10.dp)).background(c.fill)
            .heightIn(min = 40.dp).padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.textSecondary, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                cursorBrush = SolidColor(c.brand),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.size(40.dp).buttonClickable(onClickLabel = "Aramayı temizle") { onChange("") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.Clear, contentDescription = "Aramayı temizle", tint = c.textSecondary, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LocalAppColors.current.textSecondary, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
    }
}

@Composable
fun EmptyResult(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalAppColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
    )
}
