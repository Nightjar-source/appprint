package com.appprint.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.theme.Motion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Liquid-ghost scroll capsule: it appears on scroll, then melts away with the water spring.
 * It never reserves layout space and is drawn behind the content, so scrolling stays buttery.
 */
@Composable
fun Modifier.overlayVerticalScrollbar(
    state: ScrollState,
    width: Dp = 4.dp,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val thumbBrush = Brush.verticalGradient(listOf(scheme.primary, scheme.secondary))
    val ghost = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        var hideJob: Job? = null
        var first = true
        snapshotFlow { state.value }.collect { _ ->
            if (first) {
                first = false
                return@collect
            }
            hideJob?.cancel()
            ghost.snapTo(1f)
            hideJob = launch {
                delay(1_200)
                ghost.animateTo(0f, Motion.water())
            }
        }
    }
    return drawBehind {
        val alpha = ghost.value
        if (alpha <= 0.001f || state.maxValue <= 0) return@drawBehind
        val viewport = size.height
        val content = state.maxValue + viewport
        val minThumb = 36.dp.toPx().coerceAtMost(viewport)
        val thumbH = (viewport * viewport / content).coerceAtLeast(minThumb)
        val inset = 1.dp.toPx()
        val barW = width.toPx().coerceAtMost(size.width / 4f)
        val y = (state.value.toFloat() / state.maxValue.toFloat()) * (viewport - thumbH)
        // Smart capsule: M3 colours, proportional length, 1dp ghost edge, melts away when idle.
        drawRoundRect(
            brush = thumbBrush,
            topLeft = Offset(size.width - barW - inset, y),
            size = Size(barW, thumbH),
            cornerRadius = CornerRadius(barW / 2f),
            alpha = 0.9f * alpha,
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

/** Soft fog at the top/bottom of scroll areas — content fades instead of being cut. */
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
