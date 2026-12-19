package com.appprint.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.theme.Motion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Smart liquid scrollbar: a gradient capsule that grows under the finger, can be dragged
 * like a real thumb, shows a faint 1dp track and melts away when idle. It never reserves
 * layout space, so the settings content keeps its full width.
 */
@Composable
fun Modifier.overlayVerticalScrollbar(
    state: ScrollState,
    width: Dp = 4.dp,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val ghost = remember { Animatable(0f) }
    var active by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val barW by animateDpAsState(
        targetValue = if (active) width * 1.9f else width,
        animationSpec = tween(durationMillis = 180),
        label = "scrollbarWidth",
    )

    // Discoverability: the thumb used to start at 0 alpha, so a settings window that is
    // opened but never scrolled showed NO scrollbar at all («الشريط التمرير لم يُطبق»).
    // Every time this panel (re)composes — i.e. each time the window opens — the capsule
    // blooms in and then settles back; `idleFloor` below keeps it permanently on screen.
    val idleFloor = 0.40f
    LaunchedEffect(Unit) {
        ghost.snapTo(1f)
        delay(900)
        ghost.animateTo(0f, Motion.water())
    }

    LaunchedEffect(Unit) {
        var hideJob: Job? = null
        var first = true
        snapshotFlow { state.value }.collect { _ ->
            if (first) {
                first = false
                return@collect
            }
            if (active) return@collect
            hideJob?.cancel()
            ghost.snapTo(1f)
            hideJob = launch {
                delay(1_200)
                ghost.animateTo(0f, Motion.water())
            }
        }
    }

    return this
        // Draggable thumb: only presses on the trailing edge become thumb drags, so normal
        // one-finger scrolling everywhere else keeps working exactly as before.
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val touchZone = 24.dp.toPx()
                if (state.maxValue <= 0 || down.position.x < size.width - touchZone) {
                    return@awaitEachGesture
                }
                active = true
                scope.launch { ghost.snapTo(1f) }
                val viewport = size.height.toFloat().coerceAtLeast(1f)
                val content = state.maxValue + viewport
                val thumbH = (viewport * viewport / content)
                    .coerceIn(36.dp.toPx().coerceAtMost(viewport), viewport)
                val travel = (viewport - thumbH).coerceAtLeast(1f)
                var change = down
                change.consume()
                while (change.pressed) {
                    val fraction = ((change.position.y - thumbH / 2f) / travel).coerceIn(0f, 1f)
                    // Restricted suspension scope: move the scroll state with the non-suspend
                    // raw-delta API instead of the suspending scrollTo().
                    val target = (fraction * state.maxValue).roundToInt()
                    state.dispatchRawDelta((target - state.value).toFloat())
                    change = awaitPointerEvent().changes.firstOrNull() ?: break
                    change.consume()
                }
                active = false
                scope.launch {
                    delay(1_200)
                    ghost.animateTo(0f, Motion.water())
                }
            }
        }
        .drawBehind {
            // 40 % idle floor while scrollable: the rail is always discoverable, and the
            // interaction bloom (1f) still takes over while scrolling or dragging.
            val alpha = if (state.maxValue > 0) maxOf(ghost.value, idleFloor) else ghost.value
            if (alpha <= 0.001f || state.maxValue <= 0) return@drawBehind
            val viewport = size.height
            val content = state.maxValue + viewport
            val minThumb = 36.dp.toPx().coerceAtMost(viewport)
            val thumbH = (viewport * viewport / content).coerceAtLeast(minThumb)
            // Keep the rail INSIDE the rounded panel: at the panel's edge the thumb sat over the
            // top-right rounded corner as a squared green block («فوقه مربعة» above the first
            // guide chip). A 6 dp inset clears the corner arc on every size class.
            val insetX = 6.dp.toPx()
            val insetY = 8.dp.toPx()
            val barWpx = barW.toPx().coerceAtMost(size.width / 4f)
            val x = size.width - barWpx - insetX
            val travel = (viewport - insetY * 2f - thumbH).coerceAtLeast(1f)
            val y = insetY + (state.value.toFloat() / state.maxValue.toFloat()) * travel
            // 1dp ghost track keeps the edge reading as a real rail without a gray slab.
            drawRoundRect(
                color = scheme.primary.copy(alpha = 0.10f * alpha),
                topLeft = Offset(x + barWpx / 2f - 0.5.dp.toPx(), insetY),
                size = Size(1.dp.toPx(), (viewport - insetY * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(0.5.dp.toPx()),
            )
            // Smart capsule: M3 gradient over the thumb's own span with **feathered ends** so
            // the thumb melts into the glass instead of ending in a hard square edge.
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.10f to scheme.primary,
                    0.90f to scheme.primaryContainer,
                    1f to Color.Transparent,
                    startY = y,
                    endY = y + thumbH,
                ),
                topLeft = Offset(x, y),
                size = Size(barWpx, thumbH),
                cornerRadius = CornerRadius(barWpx / 2f),
                alpha = 0.95f * alpha,
            )
        }
}

/**
 * Scroll-aware ghost fog: the top and bottom veils appear and melt away with the water
 * spring as the user reaches the ends of the list, instead of being permanently painted.
 *
 * [top] / [bottom] let a caller keep only the useful end: the settings window disables the
 * top veil because its scroll viewport starts on the guide chip strip — a rectangular top
 * fog painted over that strip was the «فوقه مربعة» square reported above the first name.
 */
@Composable
fun Modifier.fogEdges(
    state: ScrollState,
    color: Color,
    height: Dp = 18.dp,
    edge: Color = Color.Black.copy(alpha = 0.10f),
    top: Boolean = true,
    bottom: Boolean = true,
): Modifier {
    val topAlpha = remember { Animatable(0f) }
    val bottomAlpha = remember { Animatable(0f) }
    LaunchedEffect(state.value, state.maxValue) {
        if (top) topAlpha.animateTo(if (state.value > 1f) 1f else 0f, Motion.water())
        if (bottom) bottomAlpha.animateTo(if (state.value < state.maxValue - 1f) 1f else 0f, Motion.water())
    }
    return drawWithContent {
        drawContent()
        val h = height.toPx().coerceAtMost(size.height / 2f)
        if (h <= 0f) return@drawWithContent
        if (top && topAlpha.value > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(color, Color.Transparent)),
                topLeft = Offset.Zero,
                size = Size(size.width, h),
                alpha = topAlpha.value,
            )
        }
        if (bottom && bottomAlpha.value > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, color)),
                topLeft = Offset(0f, size.height - h),
                size = Size(size.width, h),
                alpha = bottomAlpha.value,
            )
        }
    }
}

/**
 * Soft fog at the top/bottom of scroll areas — content fades instead of being cut.
 */
fun Modifier.fogEdges(
    color: Color,
    height: Dp = 18.dp,
    edge: Color = Color.Black.copy(alpha = 0.10f),
): Modifier = drawWithContent {
    drawContent()
    val h = height.toPx().coerceAtMost(size.height / 2f)
    if (h <= 0f) return@drawWithContent
    drawRect(
        brush = Brush.verticalGradient(listOf(color, Color.Transparent)),
        topLeft = Offset.Zero,
        size = Size(size.width, h),
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, color)),
        topLeft = Offset(0f, size.height - h),
        size = Size(size.width, h),
    )
    // 1dp hairline at both fade boundaries so content edges read as soft, not cut.
    val line = 1.dp.toPx()
    drawRect(color = edge, topLeft = Offset.Zero, size = Size(size.width, line))
    drawRect(color = edge, topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
}

/**
 * Permanent edge feather of a horizontally scrolling strip — customer spec (2.1.126):
 * «حواف الكارت نفسها غيمي دايم بمقدار ١ دي بي من الطرفين» — **1 dp of fade on BOTH physical
 * edges, always**, independent of scroll position and of overflow.
 *
 * The previous implementation was scroll-aware (veil only on the side that still hides
 * content), which the customer filmed as «يظهر فقط عند أول اسم»: the first chip at rest was
 * cut hard on its own side, and the veil jumped from side to side while dragging. A constant
 * 1 dp feather softens the cut edge on both sides at every scroll offset, so the strip reads
 * as a card sliding under a soft aperture rather than being chopped by a rectangle.
 */
const val HorizontalEdgeFeatherDp = 1f

/**
 * Fraction of the strip width occupied by the 1 dp feather at **each** edge, for a strip
 * [widthPx] wide. Pure + symmetric by construction (same value on left and right; clamped to
 * half the width and to finite non-negative input so it can never produce a degenerate mask).
 */
fun horizontalFeatherFraction(featherPx: Float, widthPx: Float): Float {
    if (!featherPx.isFinite() || !widthPx.isFinite() || featherPx <= 0f || widthPx <= 0f) return 0f
    return (featherPx / widthPx).coerceIn(0f, 0.5f)
}

/**
 * The gradient stops of the permanent feather as fractions of the strip width:
 * `[0 … f]` fades in on the LEFT edge, `[1 - f … 1]` fades out on the RIGHT edge, and the
 * middle stays fully opaque. Always present (both ends), never conditional on scroll state.
 */
fun horizontalEdgeFeatherStops(featherPx: Float, widthPx: Float): List<Pair<Float, Float>> {
    val f = horizontalFeatherFraction(featherPx, widthPx)
    if (f <= 0f) return listOf(0f to 1f, 1f to 1f)
    val stops = ArrayList<Pair<Float, Float>>(4)
    stops += 0f to 0f
    stops += f to 1f
    stops += (1f - f) to 1f
    stops += 1f to 0f
    return stops
}

/**
 * Mouse-wheel / trackpad scroll for a horizontal strip (desktop/web). Vertical wheel delta is
 * translated to horizontal scroll so the guide chips can be moved without dragging.
 */
fun Modifier.horizontalWheelScroll(state: ScrollState): Modifier = this.pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: continue
            val dy = change.scrollDelta.y
            val dx = change.scrollDelta.x
            val delta = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) dx else dy
            if (delta != 0f && state.maxValue > 0) {
                state.dispatchRawDelta(-delta * 48f)
                change.consume()
            }
        }
    }
}

/**
 * Permanent 1 dp edge feather (`DstIn` mask) on **both** ends of a horizontal strip.
 * Scroll-independent, RTL/LTR-identical, and zero-allocation per frame (no state reads).
 */
@Composable
fun Modifier.horizontalEdgeFade(feather: Dp = HorizontalEdgeFeatherDp.dp): Modifier = this
    // `DstIn` needs an offscreen layer, otherwise it would erase what is already on screen.
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val px = feather.toPx()
        val pattern = horizontalEdgeFeatherStops(px, size.width)
        if (pattern.first().second >= 1f && pattern.last().second >= 1f) return@drawWithContent
        val stops = Array(pattern.size) { i ->
            val (frac, alpha) = pattern[i]
            frac to Color.Black.copy(alpha = alpha)
        }
        drawRect(
            brush = Brush.horizontalGradient(*stops),
            blendMode = BlendMode.DstIn,
        )
    }
