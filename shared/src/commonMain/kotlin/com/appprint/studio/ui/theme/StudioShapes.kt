package com.appprint.studio.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Material 3 Expressive shape tokens (m3.material.io/styles/shape/corner-radius-scale):
 * none 0 · XS 4 · S 8 · M 12 · L 16 · L-increased 20 · XL 28 · XL-increased 32 ·
 * XXL 48 · Full (fully rounded). All corners of rectangular components are rounded by
 * default; `full` replaces the old 50%-of-size definition.
 */
object StudioShapes {
    val none: Shape = RoundedCornerShape(0.dp)
    val extraSmall: Shape = RoundedCornerShape(4.dp)
    val small: Shape = RoundedCornerShape(8.dp)
    val medium: Shape = RoundedCornerShape(12.dp)
    val large: Shape = RoundedCornerShape(16.dp)
    val largeIncreased: Shape = RoundedCornerShape(20.dp)
    val extraLarge: Shape = RoundedCornerShape(28.dp)
    val extraLargeIncreased: Shape = RoundedCornerShape(32.dp)
    val extraExtraLarge: Shape = RoundedCornerShape(48.dp)
    /** M3 Expressive «Full» — a capsule regardless of the container's size. */
    val full: Shape = RoundedCornerShape(percent = 50)

    /** Optical roundness: outer radius minus inner padding (official M3 formula). */
    fun innerOf(outer: Dp, padding: Dp): Shape = RoundedCornerShape((outer - padding).coerceAtLeast(0.dp))
}

/**
 * M3 Expressive button morph: a full capsule settles into a rounded square while pressed,
 * using the same water spring as the rest of the UI. Attach it alongside the button's own
 * interaction source so the shape reflects the real press state.
 */
@Composable
fun Modifier.pressMorph(interaction: InteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed) 12.dp else 100.dp,
        animationSpec = Motion.defaultDp(),
        label = "pressMorph",
    )
    // Cheesy, juicy squish: low damping gives the M3 Expressive overshoot/settle feel.
    val squish by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "pressSquish",
    )
    return this
        .graphicsLayer {
            scaleX = squish
            scaleY = 1f + (1f - squish) * 0.6f
        }
        .clip(RoundedCornerShape(radius))
}

/**
 * A professional ghosted glass rim: a light hairline highlight that fades into a soft
 * shadow along the edge. It is drawn inside the clip, so no square corner can leak
 * through during a transition or a cross-fade.
 */
fun Modifier.ghostRim(radius: Dp): Modifier = drawWithContent {
    drawContent()
    val r = radius.toPx().coerceAtMost(min(size.width, size.height) / 2f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.08f),
            ),
        ),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.dp.toPx()),
    )
}

/** Same rim for a full capsule; the radius is recomputed from the actual drawn size. */
fun Modifier.ghostCapsule(): Modifier = drawWithContent {
    drawContent()
    val r = min(size.width, size.height) / 2f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.05f),
                Color.Black.copy(alpha = 0.08f),
            ),
        ),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.dp.toPx()),
    )
}
