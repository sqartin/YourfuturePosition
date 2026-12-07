package com.yourfutureposition.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalReduceMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Döner tambur seçici (iOS saat seçicisi gibi): kaydırınca yuvaya oturur, her adımda titreşir.
 * Ortadaki değer büyük ve degradeli; uzaklaştıkça küçülür, solar ve geriye doğru eğilir.
 */
@Composable
fun WheelPicker(
    values: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 76.dp,
    visibleCount: Int = 5,
    label: String = "",
) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val startIndex = values.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = listState)
    val itemPx = with(LocalDensity.current) { itemHeight.toPx() }
    val onSelectNow by rememberUpdatedState(onSelect)

    // Ortadaki öğe: ilk görünen öğe + kaydırma payı yarıyı geçtiyse bir sonraki.
    val centerIndex by remember {
        derivedStateOf {
            val extra = if (listState.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0
            (listState.firstVisibleItemIndex + extra).coerceIn(0, values.lastIndex)
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }.distinctUntilChanged().drop(1).collect { i ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectNow(values[i])
        }
    }

    Box(
        modifier.fillMaxWidth().height(itemHeight * visibleCount)
            .semantics {
                contentDescription = label
                stateDescription = "${values[centerIndex]}"
            },
        contentAlignment = Alignment.Center,
    ) {
        // Seçim bandı
        Box(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(itemHeight)
                .glass(RoundedCornerShape(26.dp), strong = true),
        )
        Canvas(Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(itemHeight)) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(c.accentStart, c.accentMid, c.accentEnd)),
                cornerRadius = CornerRadius(26.dp.toPx()),
                style = Stroke(1.5.dp.toPx()),
                alpha = 0.8f,
            )
        }
        LazyColumn(
            state = listState,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = itemHeight * (visibleCount / 2)),
            modifier = Modifier.fillMaxWidth().height(itemHeight * visibleCount)
                // Üst ve alt kenarlarda yumuşak solma
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent, 0.28f to Color.Black, 0.72f to Color.Black, 1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            itemsIndexed(values) { i, v ->
                val isCenter = i == centerIndex
                Box(
                    Modifier.fillMaxWidth().height(itemHeight)
                        .pointerInput(i) {
                            detectTapGestures {
                                scope.launch {
                                    if (reduce) listState.scrollToItem(i) else listState.animateScrollToItem(i)
                                }
                            }
                        }
                        .graphicsLayer {
                            // Öğenin merkeze uzaklığı (öğe yüksekliği cinsinden)
                            val info = listState.layoutInfo
                            val item = info.visibleItemsInfo.firstOrNull { it.index == i }
                            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val d = if (item == null) 2f
                            else (item.offset + item.size / 2f - viewportCenter) / itemPx
                            val ad = abs(d).coerceAtMost(2.5f)
                            val s = 1f - 0.22f * ad
                            scaleX = s; scaleY = s
                            alpha = (1f - 0.32f * ad).coerceAtLeast(0.15f)
                            rotationX = -d * 22f
                            cameraDistance = 12f * density
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val style = MaterialTheme.typography.displayMedium
                    if (isCenter) GradientText("$v", style)
                    else Text("$v", style = style, color = c.textMuted)
                }
            }
        }
    }
}

/**
 * Adımlı kaydırıcı: degrade dolgu, parlayan tutamak, her adımda titreşim.
 * Dokunarak ya da sürükleyerek seçilir.
 */
@Composable
fun StepSlider(
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String = "",
) {
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val onChangeNow by rememberUpdatedState(onChange)
    val steps = range.last - range.first
    val pos = remember { Animatable((value - range.first).toFloat() / steps) }
    LaunchedEffect(value) {
        val target = (value - range.first).toFloat() / steps
        if (reduce) pos.snapTo(target) else pos.animateTo(target, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().height(56.dp)
            .semantics {
                contentDescription = description
                stateDescription = "$value"
                setProgress { f ->
                    val v = f.roundToInt().coerceIn(range)
                    onChangeNow(v); true
                }
            },
    ) {
        val thumbR = with(LocalDensity.current) { 14.dp.toPx() }
        val widthPx = constraints.maxWidth.toFloat()
        fun valueAt(x: Float): Int {
            val f = ((x - thumbR) / (widthPx - 2 * thumbR)).coerceIn(0f, 1f)
            return range.first + (f * steps).roundToInt()
        }
        fun set(x: Float) {
            val v = valueAt(x)
            if (v != value) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChangeNow(v)
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(56.dp)
                .pointerInput(range) { detectTapGestures { set(it.x) } }
                .pointerInput(range) { detectHorizontalDragGestures { change, _ -> set(change.position.x) } },
        ) {
            val cy = size.height / 2
            val left = thumbR
            val right = size.width - thumbR
            val track = 8.dp.toPx()
            drawRoundRect(c.glassStrong, Offset(left, cy - track / 2), Size(right - left, track), CornerRadius(track / 2))
            val x = left + (right - left) * pos.value
            drawRoundRect(
                Brush.horizontalGradient(listOf(c.accentStart, c.accentMid, c.accentEnd), startX = left, endX = right),
                Offset(left, cy - track / 2), Size(x - left, track), CornerRadius(track / 2),
            )
            // Adım noktaları
            for (i in 0..steps) {
                val tx = left + (right - left) * i / steps
                drawCircle(if (tx <= x) c.night.copy(alpha = 0.35f) else c.textFaint, 2.dp.toPx(), Offset(tx, cy))
            }
            // Parlayan tutamak
            drawCircle(
                Brush.radialGradient(listOf(c.accentMid.copy(alpha = 0.55f), Color.Transparent), center = Offset(x, cy), radius = thumbR * 2.4f),
                thumbR * 2.4f, Offset(x, cy),
            )
            drawCircle(Color.White, thumbR, Offset(x, cy))
            drawCircle(c.accentMid, thumbR * 0.38f, Offset(x, cy))
        }
    }
}
