package com.yourfutureposition.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Güçlü ease-out (ekrana giren öğeler için). */
val EaseOutQuint = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Ekrana/hareket eden öğeler için ease-in-out. */
val EaseInOutCubic = CubicBezierEasing(0.645f, 0.045f, 0.355f, 1f)

/**
 * Uygulamanın zemini: koyu gece rengi üzerinde yavaşça süzülen ışık lekeleri.
 * Hareket yalnızca çizim aşamasında okunur; içerik yeniden oluşturulmaz.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val phase = if (reduce) null else rememberInfiniteTransition(label = "aurora").animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing)),
        label = "auroraPhase",
    )
    Box(
        modifier.fillMaxSize().background(c.night).drawBehind {
            val t = phase?.value ?: 0.8f
            val w = size.width
            val h = size.height
            fun blob(color: Color, alpha: Float, x: Float, y: Float, r: Float) {
                val center = Offset(x, y)
                drawCircle(
                    Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = center, radius = r),
                    radius = r, center = center,
                )
            }
            blob(c.auroraViolet, 0.55f, w * (0.10f + 0.16f * sin(t)), h * (0.10f + 0.06f * cos(t)), w * 0.95f)
            blob(c.auroraPink, 0.38f, w * (0.95f + 0.10f * cos(t * 2)), h * (0.32f + 0.08f * sin(t)), w * 0.80f)
            blob(c.auroraCyan, 0.22f, w * (0.05f + 0.10f * sin(t * 3 + 2)), h * (0.62f + 0.06f * cos(t * 2)), w * 0.70f)
            blob(c.auroraOrange, 0.30f, w * (0.75f + 0.18f * sin(t + 1.5f)), h * (0.98f + 0.05f * cos(t)), w * 0.90f)
        },
        content = content,
    )
}

/** Buzlu cam yüzey: yarı saydam dolgu + ince açık kenar. */
fun Modifier.glass(shape: Shape = RoundedCornerShape(28.dp), strong: Boolean = false): Modifier = composed {
    val c = LocalAppColors.current
    this.clip(shape).background(if (strong) c.glassStrong else c.glass, shape).border(1.dp, c.glassBorder, shape)
}

/** Basınca hafifçe küçülen (yaylı) tıklanabilir öğe. */
fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !reduce) 0.965f else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = null, enabled = enabled, role = role, onClickLabel = onClickLabel, onClick = onClick)
}

/**
 * Sırayla beliren içerik: aşağıdan yukarı kayarak ve belirerek gelir.
 * [index] her öğe için ~70 ms gecikme ekler. Yalnızca ilk gösterimde çalışır.
 */
fun Modifier.staggerIn(index: Int, baseDelayMs: Int = 0): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduce) {
            delay(baseDelayMs + index * 70L)
            a.animateTo(1f, tween(520, easing = EaseOutQuint))
        }
    }
    this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 28.dp.toPx()
    }
}

/** Cam kart. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, padding: Dp = 22.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().glass().padding(padding), content = content)
}

/** Degrade dolgulu ana düğme. */
@Composable
fun GradientButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val alpha by animateFloatAsState(if (enabled) 1f else 0.35f, tween(200), label = "btnAlpha")
    Box(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .graphicsLayer { this.alpha = alpha }
            // Düğmenin altında pembe yumuşak gölge (ışıma)
            .shadow(if (enabled) 18.dp else 0.dp, RoundedCornerShape(30.dp), ambientColor = c.accentMid, spotColor = c.accentMid)
            .clip(RoundedCornerShape(30.dp))
            .background(c.accentHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = c.night)
    }
}

/** Degrade renkli metin. */
@Composable
fun GradientText(text: String, style: TextStyle, modifier: Modifier = Modifier, brush: Brush? = null) {
    Text(text, modifier = modifier, style = style.copy(brush = brush ?: LocalAppColors.current.accent))
}

/** Adım göstergesi: etkin adım uzar ve degradeyle dolar. */
@Composable
fun StepIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val w by animateDpAsState(
                if (i == current) 32.dp else 8.dp,
                if (reduce) tween(0) else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                label = "step",
            )
            Box(
                Modifier.width(w).height(8.dp).clip(CircleShape)
                    .background(if (i <= current) c.accentHorizontal else Brush.linearGradient(listOf(c.glassStrong, c.glassStrong))),
            )
        }
    }
}

/** Hap şeklinde seçim düğmesi; seçilince degradeyle dolar ve hafifçe zıplar. */
@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, minWidth: Dp = 48.dp, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val fill by animateFloatAsState(if (selected) 1f else 0f, if (reduce) tween(0) else tween(220), label = "chipFill")
    val pop by animateFloatAsState(
        if (selected) 1f else 0.94f,
        if (reduce) tween(0) else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "chipPop",
    )
    Box(
        modifier.heightIn(min = 46.dp).width(minWidth)
            .graphicsLayer { scaleX = 0.94f + 0.06f * pop; scaleY = 0.94f + 0.06f * pop }
            .pressable(role = Role.RadioButton, onClick = onClick)
            .glass(CircleShape)
            .drawBehind { if (fill > 0f) drawRect(c.accentHorizontal, alpha = fill) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = androidx.compose.ui.graphics.lerp(c.text, c.night, fill),
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

/** Sayıyı eski değerinden yenisine doğru sayarak gösterir (ilk gösterimde 0'dan). */
@Composable
fun rememberCountUp(target: Int, durationMs: Int = 1000, delayMs: Int = 0): Int {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) target.toFloat() else 0f) }
    LaunchedEffect(target, reduce) {
        if (reduce) anim.snapTo(target.toFloat())
        else anim.animateTo(target.toFloat(), tween(durationMs, delayMillis = delayMs, easing = EaseOutQuint))
    }
    return anim.value.toInt()
}

/** Bir ikon/emoji için degrade kenarlı yuvarlak rozet. */
@Composable
fun EmojiBadge(emoji: String, size: Dp = 52.dp) {
    Box(Modifier.size(size).glass(CircleShape, strong = true), contentAlignment = Alignment.Center) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
    }
}
