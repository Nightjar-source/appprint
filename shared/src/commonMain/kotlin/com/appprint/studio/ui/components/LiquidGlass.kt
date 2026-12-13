package com.appprint.studio.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.StudioShapes
import com.appprint.studio.ui.theme.ghostCapsule
import com.appprint.studio.ui.theme.ghostRim
import com.appprint.studio.ui.theme.GlassBodyCeiling
import com.appprint.studio.ui.theme.rememberGlassAlpha

/**
 * Shared Haze state. The studio canvas is the *source*; every floating piece of chrome
 * (top bar, side rail, bottom pill, toast) samples it through a real backdrop blur.
 *
 * This is the fix for the «white patch»: a plain translucent layer simply lets a white
 * sheet or the canvas edge show through as a hard stripe, whereas a backdrop blur diffuses
 * whatever is behind the glass into one continuous liquid surface.
 */
val LocalLiquidGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * M3 Expressive liquid glass:
 *  - real backdrop blur (Haze, 24 dp) — not an alpha fake;
 *  - a tonal body whose opacity is **computed** (see [rememberGlassAlpha]) so the scheme ink
 *    clears WCAG AA over the live paper/canvas *and* over a white or black photo;
 *  - a soft vertical sheen + hairline outline so the edge catches light like glass.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = StudioShapes.full,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    elevation: Dp = 16.dp,
    /** Non-zero for the side rail's XL-increased (32 dp) corners; 0 means a full capsule. */
    rimRadius: Dp = 0.dp,
    /** Explicit body, used by tests. `null` derives it from the live backdrop. */
    tintAlpha: Float? = null,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    val required = rememberGlassAlpha(container, scheme, floor = 0.55f)
    // Glide between bodies when the paper/theme changes: the surface never snaps.
    val animated by animateFloatAsState(
        targetValue = tintAlpha ?: required,
        animationSpec = Motion.water(),
        label = "liquidGlassBody",
    )
    val alpha = tintAlpha ?: animated
    val style = HazeBlurStyle {
        // Strong diffusion: the chrome reads as frosted water, never as a translucent sheet
        // with text floating over the paper.
        blurRadius(95.dp)
        backgroundColor(container.copy(alpha = alpha))
        noiseFactor(0f)
    }
    // No `.shadow`: a shadow (clip=false) paints outside the element and reads as a black
    // bar / empty cover at the top edge, especially above transparent bars on wide/tablet/
    // foldable screens. Strictly clipped glass with only a 1 dp ghost rim.
    return this
        .clip(shape)
        .then(
            if (haze != null) {
                // expandLayerBounds=false: never paint blur outside the element. The default
                // `true` expanded the layer above/around the glass, producing a **1px/empty
                // colored cover at the top edge**, a black bar, and haze transparency leaking
                // from below/sides on large/wide/tablet/foldable screens. Strictly clipped.
                Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = style, expandLayerBounds = false)
            } else {
                // Defensive fallback (preview/tests without a source): still translucent.
                Modifier.background(container.copy(alpha = alpha), shape)
            },
        )
        .background(
            // Sheen is intentionally faint (<= 10 %): a 16 % white wash was enough to turn a
            // dark-theme bar into a light surface over a white sheet and break the ink.
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.10f),
                0.45f to Color.White.copy(alpha = 0.01f),
                1f to Color.Black.copy(alpha = 0.02f),
            ),
            shape,
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.30f), shape)
        .then(if (rimRadius > 0.dp) Modifier.ghostRim(rimRadius) else Modifier.ghostCapsule())
}

/**
 * Settings-window glass: a **scheme-toned frosted surface** over a real **backdrop blur**,
 * with a **1 dp ghost edge** and no shadow and no opaque flat fill.
 *
 * The body is derived the same way as the pill's, with a higher floor so a large panel over a
 * white sheet still guarantees AA for `onSurface`/`onSurfaceVariant` in both themes.
 */
@Composable
fun Modifier.panelGlass(
    shape: Shape = StudioShapes.extraExtraLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    tintAlpha: Float? = null,
    rimRadius: Dp = 0.dp,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    // «النص على الخلفية البيضاء»: the settings body is frosted at 95 % (not 62 %), so its ink
    // is resolved against a stable, decisive surface. `requiredGlassAlpha` still guards AA and
    // the 36 dp blur keeps the real glass diffusion instead of a flat opaque rectangle.
    val required = rememberGlassAlpha(tint, scheme, floor = GlassBodyCeiling)
    val animated by animateFloatAsState(
        targetValue = tintAlpha ?: required,
        animationSpec = Motion.water(),
        label = "panelGlassBody",
    )
    val alpha = tintAlpha ?: animated
    val glassTint = tint.copy(alpha = alpha)
    val style = HazeBlurStyle {
        // Heavy blur so the paper/photo never reads through as text noise.
        blurRadius(95.dp)
        backgroundColor(glassTint)
        noiseFactor(0f)
    }
    return this
        .clip(shape)
        .then(
            if (haze != null) {
                Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = style, expandLayerBounds = false)
            } else {
                // Screenshot hosts and previews without an AGSL/Haze source: same body.
                Modifier.background(glassTint, shape)
            },
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.50f), shape)
        .then(if (rimRadius > 0.dp) Modifier.ghostRim(rimRadius) else Modifier.ghostCapsule())
}
