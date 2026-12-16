package com.appprint.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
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
    // Brand green gradient (primary → primaryContainer). The old primary → secondary blend
    // read as a grey slab in the light scheme; this one is unmistakably the app accent.
    val thumbBrush = Brush.verticalGradient(listOf(scheme.primary, scheme.primaryContainer))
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
            val inset = 1.dp.toPx()
            val barWpx = barW.toPx().coerceAtMost(size.width / 4f)
            val x = size.width - barWpx - inset
            val y = (state.value.toFloat() / state.maxValue.toFloat()) * (viewport - thumbH)
            // 1dp ghost track keeps the edge reading as a real rail without a gray slab.
            drawRoundRect(
                color = scheme.primary.copy(alpha = 0.10f * alpha),
                topLeft = Offset(x + barWpx / 2f - 0.5.dp.toPx(), 3.dp.toPx()),
                size = Size(1.dp.toPx(), (viewport - 6.dp.toPx()).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(0.5.dp.toPx()),
            )
            // Smart capsule: M3 gradient, proportional length, melts away when idle.
            drawRoundRect(
                brush = thumbBrush,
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
 */
@Composable
fun Modifier.fogEdges(
    state: ScrollState,
    color: Color,
    height: Dp = 18.dp,
    edge: Color = Color.Black.copy(alpha = 0.10f),
): Modifier {
    val topAlpha = remember { Animatable(0f) }
    val bottomAlpha = remember { Animatable(0f) }
    LaunchedEffect(state.value, state.maxValue) {
        topAlpha.animateTo(if (state.value > 1f) 1f else 0f, Motion.water())
        bottomAlpha.animateTo(if (state.value < state.maxValue - 1f) 1f else 0f, Motion.water())
    }
    return drawWithContent {
        drawContent()
        val h = height.toPx().coerceAtMost(size.height / 2f)
        if (h <= 0f) return@drawWithContent
        if (topAlpha.value > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(color, Color.Transparent)),
                topLeft = Offset.Zero,
                size = Size(size.width, h),
                alpha = topAlpha.value,
            )
        }
        if (bottomAlpha.value > 0.01f) {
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
 * Physical veil strengths (left, right) for a **horizontally** scrolling strip.
 *
 * The veil must sit on the edge where content is actually cut, and only there:
 *  - a strip that does not overflow gets NO veil at all (the old fixed gradient always veiled
 *    the first chip of the guide even at rest — «الجزء الغيمي على طرف فقط وليس على حافة
 *    التمرير»);
 *  - at the start of the scroll the start edge (right in RTL, left in LTR) is a hard content
 *    edge and stays clean, while the opposite edge fades;
 *  - at the end of the scroll the roles swap.
 */
fun horizontalEdgeFadeTargets(value: Int, maxValue: Int, rtl: Boolean): Pair<Float, Float> {
    if (maxValue <= 0) return 0f to 0f
    return horizontalEdgeFadeTargets(
        awayFromStart = value > 0,
        beforeEnd = value < maxValue,
        rtl = rtl,
    )
}

/**
 * The same decision from the two facts the veil actually reacts to — used by the modifier, which
 * reads those two flags through `derivedStateOf` so it does not recompose on every scrolled pixel.
 */
fun horizontalEdgeFadeTargets(
    awayFromStart: Boolean,
    beforeEnd: Boolean,
    rtl: Boolean,
): Pair<Float, Float> = if (rtl) {
    // RTL: content starts at the physical RIGHT, so the LEFT edge is the one being cut.
    (if (beforeEnd) 1f else 0f) to (if (awayFromStart) 1f else 0f)
} else {
    (if (awayFromStart) 1f else 0f) to (if (beforeEnd) 1f else 0f)
}

/**
 * Scroll-aware edge veil for a horizontal strip: a `DstIn` fade that exists **only** on the
 * edge where more content is hidden, and melts away with the water spring when that edge is
 * reached. RTL-aware (the strip is mirrored, the physical cut edge is not).
 */
@Composable
fun Modifier.horizontalEdgeFade(
    state: ScrollState,
    fadeFraction: Float = 0.09f,
    enabled: Boolean = true,
): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Two *threshold* reads instead of the raw offset: the veil only cares whether the strip is
    // away from its start and whether more content is hidden past its end, so the composable
    // must not recompose on every scrolled pixel.
    val awayFromStart by remember(state) { derivedStateOf { state.value > 0 } }
    val beforeEnd by remember(state) {
        derivedStateOf { state.maxValue > 0 && state.value < state.maxValue }
    }
    val hasOverflow by remember(state) { derivedStateOf { state.maxValue > 0 } }
    val targets: Pair<Float, Float> = if (enabled && hasOverflow) {
        horizontalEdgeFadeTargets(awayFromStart = awayFromStart, beforeEnd = beforeEnd, rtl = rtl)
    } else {
        0f to 0f
    }
    // `animateFloatAsState` retargets instead of restarting, so a fast fling keeps the veil
    // glued to the edge instead of replaying the spring from zero on every frame.
    val leftStrength by animateFloatAsState(
        targetValue = targets.first,
        animationSpec = Motion.water(),
        label = "edgeFadeLeft",
    )
    val rightStrength by animateFloatAsState(
        targetValue = targets.second,
        animationSpec = Motion.water(),
        label = "edgeFadeRight",
    )
    return this
        // `DstIn` needs an offscreen layer, otherwise it would erase what is already on screen.
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (leftStrength <= 0.01f && rightStrength <= 0.01f) return@drawWithContent
            val w = (size.width * fadeFraction).coerceAtMost(size.width / 2f)
            if (w <= 0f) return@drawWithContent
            val f = w / size.width
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 1f - leftStrength),
                    f to Color.Black,
                    (1f - f) to Color.Black,
                    1f to Color.Black.copy(alpha = 1f - rightStrength),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}
