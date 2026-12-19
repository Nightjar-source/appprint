package com.appprint.studio.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.theme.Motion

/**
 * Press progress of [ExpressiveIconButton], settled into `0 … 1`.
 *
 * A spring can (and on the water curve does) overshoot its target. Feeding that overshoot
 * straight into a shape is what produced a degenerate painted path — a wedge that read as a
 * «مثلث». Clamping here is the single guard every animated property is derived from.
 */
fun settlePressProgress(raw: Float): Float = if (raw.isFinite()) raw.coerceIn(0f, 1f) else 0f

/**
 * Corner radius (dp) of the pressed container at [progress] (`0` resting → `1` fully pressed).
 *
 * Invariants, both required for a *valid* rounded rectangle on every backend:
 *  - the result is never negative and never larger than `size / 2` (that would be a degenerate
 *    or inverted corner) — so a spring overshoot can no longer hand Skia a broken path;
 *  - a non-finite `size`/`pressedDp`/`progress` falls back to the resting circle instead of
 *    producing NaN geometry.
 *
 * At rest the result is `size / 2` (a circle); fully pressed it is [pressedDp] clamped into
 * `0 … size / 2` (the M3 Expressive «rounded square with near-sharp corners»).
 */
fun pressedCornerRadius(sizeDp: Float, pressedDp: Float, progress: Float): Float {
    val safeSize = if (sizeDp.isFinite()) sizeDp.coerceAtLeast(1f) else 1f
    val resting = safeSize / 2f
    val target = if (pressedDp.isFinite()) pressedDp.coerceIn(0f, resting) else resting
    val t = settlePressProgress(progress)
    return (resting + (target - resting) * t).coerceIn(0f, resting)
}

/**
 * Material 3 Expressive icon button — one implementation for every close/back/action affordance.
 *
 * WHY: `IconButtonDefaults.shapes()` in this M3 build morphs the pressed container into a
 * hard, wedge-like outline on our square buttons (it read as a *triangle* while touching the
 * X of a confirmation dialog). M3 Expressive instead specifies a **smooth liquid morph from
 * the resting circle to a rounded square with near-sharp corners** — implemented here as a
 * single animated corner radius on the water spring plus a light squish, so the press is
 * unmistakable on every platform.
 *
 * 2.1.125 hardening (reported again as «زر الاكس لا يتغير شكله بل يصبح مثل مثلث»):
 *  - the container **and** the hairline are now painted by ONE `drawRoundRect` pair from the
 *    SAME radius, instead of `.background(color, shape)` + `.border(width, color, shape)`
 *    (two independent path builders that could disagree for a frame — a clipped wedge);
 *  - the radius comes from [pressedCornerRadius], which is clamped into `0 … size/2` and fed by
 *    [settlePressProgress] (`0 … 1`), so a spring overshoot can never hand Skia a degenerate
 *    (negative / NaN) corner radius;
 *  - the morph is driven by one Float progress, so clip + fill + ring + squish are always
 *    frame-consistent.
 *
 * The container always paints a tonal background (never a transparent ghost), so buttons on
 * the glass bars read as buttons again.
 *
 * @param pressedRadius corner radius while pressed. Defaults to 25 % of the button size
 *   (10 dp on a 40 dp button) — the «حدود شبه حادة» M3 Expressive pressed state.
 */
@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    contentDescription: String?,
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    elevation: Dp = 0.dp,
    enabled: Boolean = true,
    pressedRadius: Dp = size * 0.25f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val morph by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = Motion.water(),
        label = "expressiveIconButtonMorph",
    )
    // One guarded progress value drives clip, fill, ring and squish in the same frame.
    val progress = settlePressProgress(morph)
    val radiusDp = pressedCornerRadius(size.value, pressedRadius.value, progress).dp
    val shape: Shape = RoundedCornerShape(radiusDp)
    val squish = 1f - 0.06f * progress
    // Captured: inside `semantics { … }` the unqualified name would resolve to the
    // receiver's own `contentDescription` property instead of this parameter.
    val description = contentDescription
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = squish
                scaleY = 1f + (1f - squish) * 0.5f
            }
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
            .clip(shape)
            // Fill + hairline from ONE radius: the pressed container can only ever be a valid
            // rounded rectangle (circle at rest → rounded square pressed). Radius is clamped
            // again at draw time against the actual box (defensive against any platform/size
            // mismatch that would invert a corner into a wedge).
            .drawBehind {
                val maxR = (this.size.minDimension / 2f).coerceAtLeast(0f)
                val r = radiusDp.toPx().coerceIn(0f, maxR)
                val corner = CornerRadius(r, r)
                drawRoundRect(color = containerColor, cornerRadius = corner)
                if (borderColor != null) {
                    val stroke = borderWidth.toPx()
                    val inset = stroke / 2f
                    drawRoundRect(
                        color = borderColor,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(
                            (this.size.width - stroke).coerceAtLeast(0f),
                            (this.size.height - stroke).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f)),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor.copy(alpha = 0.30f)),
                enabled = enabled,
                onClick = onClick,
            )
            .then(
                if (description != null) {
                    Modifier.semantics {
                        role = Role.Button
                        this.contentDescription = description
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
