package com.yourfutureposition.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

/** Ekrana giren öğeler için güçlü ease-out. */
val EaseOutQuint = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Ekranda yer değiştiren öğeler için ease-in-out. */
val EaseInOutCubic = CubicBezierEasing(0.645f, 0.045f, 0.355f, 1f)

/** Zıplamasız, kesilebilir yay (kayan seçim parçaları için). */
fun <T> smoothSpring() = spring<T>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)

/** Liste satırı tıklaması: basılıyken satır griye döner (yerel liste hücresi gibi). */
fun Modifier.rowClickable(role: Role = Role.Button, onClickLabel: String? = null, onClick: () -> Unit): Modifier = composed {
    val c = LocalAppColors.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg by animateColorAsState(
        if (pressed) c.fill else c.fill.copy(alpha = 0f),
        tween(if (pressed) 60 else 280),
        label = "rowPress",
    )
    this.background(bg).clickable(source, indication = null, role = role, onClickLabel = onClickLabel, onClick = onClick)
}

/** Düğme tıklaması: basılıyken hafifçe solar ve küçülür. */
fun Modifier.buttonClickable(enabled: Boolean = true, onClickLabel: String? = null, onClick: () -> Unit): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed && !reduce) 1f else 0f, tween(if (pressed) 80 else 220), label = "btnPress")
    this.graphicsLayer {
        alpha = 1f - 0.25f * k
        scaleX = 1f - 0.02f * k; scaleY = 1f - 0.02f * k
    }.clickable(source, indication = null, enabled = enabled, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
}

/** Ana eylem düğmesi: düz marka rengi. */
@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val bg by animateColorAsState(if (enabled) c.brand else c.fill, tween(200), label = "btnBg")
    val fg by animateColorAsState(if (enabled) c.onBrand else c.textTertiary, tween(200), label = "btnFg")
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).buttonClickable(enabled, onClick = onClick)
            .clip(RoundedCornerShape(14.dp)).background(bg),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = fg) }
}

/** İkincil düğme: kart renginde, marka renginde yazı. */
@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).buttonClickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp)).background(c.card),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = c.brand) }
}

/**
 * Gruplanmış liste bölümü: üstte küçük başlık, beyaz yuvarlatılmış blok, altta açıklama.
 */
@Composable
fun GroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAppColors.current
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title, style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
            )
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.card), content = content)
        if (footer != null) {
            Text(
                footer, style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp),
            )
        }
    }
}

/** Satırlar arası ince çizgi (soldan girintili). */
@Composable
fun RowDivider(startInset: Dp = 16.dp) {
    Box(Modifier.padding(start = startInset).fillMaxWidth().height(0.5.dp).background(LocalAppColors.current.separator))
}

/**
 * Segment kontrolü: seçili parçanın arkasındaki beyaz başparmak bir sonrakine kayar.
 */
@Composable
fun SegmentedControl(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    descriptions: List<String> = labels,
) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    BoxWithConstraints(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(9.dp)).background(c.fill).padding(2.dp),
    ) {
        val cell = maxWidth / labels.size
        val x by animateDpAsState(cell * selected, if (reduce) tween(0) else smoothSpring(), label = "segment")
        if (selected in labels.indices) {
            Box(
                Modifier.offset(x = x).width(cell).fillMaxHeight()
                    .shadow(if (c.dark) 0.dp else 1.5.dp, RoundedCornerShape(7.dp), clip = false)
                    .clip(RoundedCornerShape(7.dp)).background(c.thumb),
            )
        }
        Row(Modifier.fillMaxSize().selectableGroup()) {
            labels.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(i == selected, interactionSource = null, indication = null, role = Role.RadioButton) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = c.text, textAlign = TextAlign.Center, maxLines = 1,
                    )
                }
            }
        }
    }
}

/** İnce ilerleme çubuğu (adımlar için); doluluk yumuşakça kayar. */
@Composable
fun StepProgress(fraction: Float, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val f by animateFloatAsState(fraction, if (reduce) tween(0) else tween(450, easing = EaseInOutCubic), label = "progress")
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(c.fill)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(c.brand))
    }
}

/** Baş harf rozeti (rehberdeki kişi rozetleri gibi düz gri). */
@Composable
fun Monogram(text: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val size = when {
        text.length <= 3 -> 15.sp
        text.length <= 4 -> 13.sp
        text.length <= 6 -> 10.sp
        else -> 8.sp
    }
    Box(modifier.size(44.dp).clip(CircleShape).background(c.fill), contentAlignment = Alignment.Center) {
        Text(
            text, fontSize = size, lineHeight = size, fontWeight = FontWeight.SemiBold,
            color = c.textSecondary, textAlign = TextAlign.Center, maxLines = 2,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 3.dp),
        )
    }
}

/** Sayıyı eski değerinden yenisine doğru sayarak gösterir (ilk gösterimde 0'dan). */
@Composable
fun rememberCountUp(target: Int, durationMs: Int = 900, delayMs: Int = 0): Int {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) target.toFloat() else 0f) }
    LaunchedEffect(target, reduce) {
        if (reduce) anim.snapTo(target.toFloat())
        else anim.animateTo(target.toFloat(), tween(durationMs, delayMillis = delayMs, easing = EaseOutQuint))
    }
    return anim.value.toInt()
}

/** Ekran ilk açıldığında 0'dan 1'e giden açılış ilerlemesi (hareket azaltılmışsa hep 1). */
@Composable
fun rememberReveal(durationMs: Int = 900, delayMs: Int = 0): Float {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (reduce) anim.snapTo(1f)
        else anim.animateTo(1f, tween(durationMs, delayMillis = delayMs, easing = EaseOutQuint))
    }
    return anim.value
}

/** Sayfa itme eğrisi: hızlı başlar, yumuşakça yerine oturur. */
private val PushEasing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

/**
 * Yerel uygulamalardaki "sayfa itme" geçişi: yeni sayfa sağdan tam gelir, eskisi üçte bir
 * sola kayıp kararır; geri dönüşte tersi. İkisi aynı süre ve eğriyle hareket eder.
 */
fun slideStep(forward: Boolean, reduce: Boolean): androidx.compose.animation.ContentTransform {
    if (reduce) {
        return androidx.compose.animation.ContentTransform(
            androidx.compose.animation.fadeIn(tween(0)), androidx.compose.animation.fadeOut(tween(0)),
        )
    }
    val spec = tween<androidx.compose.ui.unit.IntOffset>(420, easing = PushEasing)
    val fade = tween<Float>(420, easing = PushEasing)
    return if (forward) {
        androidx.compose.animation.ContentTransform(
            androidx.compose.animation.slideInHorizontally(spec) { it },
            androidx.compose.animation.slideOutHorizontally(spec) { -it / 3 } + androidx.compose.animation.fadeOut(fade, 0.4f),
            targetContentZIndex = 1f,
        )
    } else {
        androidx.compose.animation.ContentTransform(
            androidx.compose.animation.slideInHorizontally(spec) { -it / 3 } + androidx.compose.animation.fadeIn(fade, 0.4f),
            androidx.compose.animation.slideOutHorizontally(spec) { it },
            targetContentZIndex = -1f,
        )
    }
}

/**
 * Tembel listede gruplanmış bölüm görünümü: her satır kendi zeminini çizer; ilk satırın üst,
 * son satırın alt köşeleri yuvarlaktır.
 */
fun Modifier.groupedItem(index: Int, count: Int): Modifier = composed {
    val c = LocalAppColors.current
    val r = 12.dp
    val shape = RoundedCornerShape(
        topStart = if (index == 0) r else 0.dp, topEnd = if (index == 0) r else 0.dp,
        bottomStart = if (index == count - 1) r else 0.dp, bottomEnd = if (index == count - 1) r else 0.dp,
    )
    this.clip(shape).background(c.card)
}
