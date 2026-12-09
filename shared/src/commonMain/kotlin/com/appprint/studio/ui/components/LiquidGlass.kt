package com.appprint.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import com.appprint.studio.ui.theme.StudioShapes
import com.appprint.studio.ui.theme.ghostCapsule
import com.appprint.studio.ui.theme.ghostRim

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
 *  - a 58 % tonal tint from the active scheme — enough body for AA text contrast over any sheet;
 *  - a vertical light sheen + hairline outline so the edge catches light like glass.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = StudioShapes.full,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    elevation: Dp = 16.dp,
    /** Non-zero for the side rail's XL-increased (32 dp) corners; 0 means a full capsule. */
    rimRadius: Dp = 0.dp,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    // A stronger tonal tint than `ultraThin`: over a white sheet the previous style let the
    // backdrop dominate, so dark-theme text could land on a light blur (black-on-black /
    // white-on-white). 58 % keeps the glass look but guarantees the scheme's onSurface ink.
    val style = HazeBlurStyle {
        blurRadius(24.dp)
        backgroundColor(container.copy(alpha = 0.58f))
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
                Modifier.background(container.copy(alpha = 0.80f), shape)
            },
        )
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.16f),
                0.42f to Color.White.copy(alpha = 0.03f),
                1f to Color.Black.copy(alpha = 0.025f),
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
 * The tint is intentionally strong (82 % of `surfaceContainerLow`): a 10 % wash looked nice
 * but let a white sheet dominate the blur, so dark-theme ink could sit on a near-white panel
 * (and vice-versa) — the «white on white / black on black» bug. 82 % keeps the blurred,
 * floating character while guaranteeing WCAG-AA contrast for `onSurface`/`onSurfaceVariant`.
 */
@Composable
fun Modifier.panelGlass(
    shape: Shape = StudioShapes.extraExtraLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    tintAlpha: Float = 0.82f,
    rimRadius: Dp = 0.dp,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    val glassTint = tint.copy(alpha = tintAlpha)
    val style = HazeBlurStyle {
        blurRadius(26.dp)
        backgroundColor(glassTint)
        noiseFactor(0f)
    }
    return this
        .clip(shape)
        .then(
            if (haze != null) {
                Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = style, expandLayerBounds = false)
            } else {
                // Screenshot hosts and previews without an AGSL/Haze source: same 10 % tint.
                Modifier.background(glassTint, shape)
            },
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.50f), shape)
        .then(if (rimRadius > 0.dp) Modifier.ghostRim(rimRadius) else Modifier.ghostCapsule())
}
