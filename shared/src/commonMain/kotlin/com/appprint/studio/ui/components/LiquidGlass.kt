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
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.StudioShapes
import com.appprint.studio.ui.theme.ghostCapsule
import com.appprint.studio.ui.theme.ghostRim
import com.appprint.studio.ui.theme.PanelBodyAlpha
import com.appprint.studio.ui.theme.StudioBackdrop
import com.appprint.studio.ui.theme.panelModeTint
import com.appprint.studio.ui.theme.relativeLuminance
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
    /** Keep chrome/panels at least 10% transparent (alpha <= PanelBodyAlpha) per product spec. */
    ceiling: Float = PanelBodyAlpha,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    val required = rememberGlassAlpha(container, scheme, floor = 0.55f, ceiling = ceiling)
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
        // The tint is NOT handed to Haze: it is painted by us *above* the blur (see below).
        // On Skia targets (desktop + PWA) Haze draws the captured backdrop as its own opaque
        // layer, so a tint fed into the style was simply painted over and the glass body
        // vanished — leaving light ink on the white sheet. One paint order for every platform.
        backgroundColor(Color.Transparent)
        noiseFactor(0f)
    }
    // No `.shadow`: a shadow (clip=false) paints outside the element and reads as a black
    // bar / empty cover at the top edge, especially above transparent bars on wide/tablet/
    // foldable screens. Strictly clipped glass with only a 1 dp ghost rim.
    val body = container.copy(alpha = alpha)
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
                // Defensive fallback (preview/tests without a source): the body below is enough.
                Modifier
            },
        )
        // ALWAYS paint the tonal body **on top of** the blur. This is the guarantee that a
        // glass surface can never come up «without a background»:
        //  * Android's AGSL shader already tints internally — painting after it is identical;
        //  * Skia (desktop / wasm PWA) draws the captured backdrop as an opaque layer, which
        //    used to cover a body painted *before* it (the reported «خلفية النافذة تختفي»);
        //  * with no Haze source at all (previews, screenshots) this is the only body.
        // The blur still reads through the body's remaining transparency (chrome 0.55–0.88).
        .background(body, shape)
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
 * Settings-window glass as a **real layout**: the backdrop blur, the tonal body and the content
 * are three sibling layers, so the body can never be covered by the blur.
 *
 * WHY (2.1.126, reported again as «تختفي الخلفية الإعدادات بعد ظهورها»): with a single modifier
 * chain the paint order between `hazeBlur` and `.background(body)` is up to the Haze/Skia
 * backend. On the wasm PWA the captured backdrop ended up painted **over** the body on the
 * taller panels (the Guide page): the window lost its surface entirely and the sheet canvas
 * (rulers, paper, photo) showed through the settings text. Here the blur is a child that is
 * painted FIRST, the body is a child painted AFTER it, and the content is painted last — on
 * every platform, independent of Haze internals.
 *
 * The body keeps a permanent **>= 5 % transparency** ([PanelBodyAlpha]) so the 95 dp blur stays
 * visible and the window always reads as glass («زجاجية»), while the ink still clears AA.
 */
@Composable
fun PanelGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = StudioShapes.extraExtraLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    rimRadius: Dp = 0.dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    val base = panelModeTint(
        tint,
        listOf(StudioBackdrop.paperColor, StudioBackdrop.canvasColor),
    )
    val required = rememberGlassAlpha(
        base,
        scheme,
        floor = PanelBodyAlpha,
        ceiling = PanelBodyAlpha,
    )
    val animated by animateFloatAsState(
        targetValue = required,
        animationSpec = Motion.water(),
        label = "panelGlassBody",
    )
    val glassTint = base.copy(alpha = animated)
    val style = HazeBlurStyle {
        // 10% transparency must remain visible: blur softens but does not fully hide the canvas.
        blurRadius(72.dp)
        backgroundColor(Color.Transparent)
        noiseFactor(0f)
    }
    val sheenTop = if (base.relativeLuminance() < 0.5f) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape),
    ) {
        // 1) Backdrop blur — its own leaf, so whatever it paints stays under the body.
        if (haze != null) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeBlur(
                        input = HazeInput.Backdrop(haze),
                        style = style,
                        expandLayerBounds = false,
                    ),
            )
        }
        // 2) Tonal body + sheen + rim — ALWAYS painted above the blur, never below it.
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassTint, shape)
                .background(
                    Brush.verticalGradient(
                        0f to sheenTop,
                        0.45f to Color.White.copy(alpha = 0.01f),
                        1f to Color.Black.copy(alpha = 0.02f),
                    ),
                    shape,
                )
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.34f), shape)
                .then(if (rimRadius > 0.dp) Modifier.ghostRim(rimRadius) else Modifier.ghostCapsule()),
        )
        // 3) The settings content itself.
        content()
    }
}

/**
 * Settings-window glass: a **mode-specialized, 95 % opaque frosted surface** over a real
 * **backdrop blur** (95 dp), with a **1 dp ghost edge** and a soft elevation.
 *
 * 2.1.126 (customer requirement):
 *  - body = [PanelBodyAlpha] (0.95) — a **permanent >= 5 % transparency** so the window is
 *    visibly glassy on every frame, while the ink still clears WCAG AA (the solver runs at
 *    floor == ceiling, so AA is proven against the sheen worst case, not assumed);
 *  - tint = [panelModeTint] — dark mode shows a deep charcoal glass, light mode a porcelain
 *    one: each mode gets its own specialized surface and a clear «glimpse» of itself;
 *  - a mode-aware sheen (brighter on light, restrained on dark) so the window still reads as
 *    glass catching light, never as a flat fill.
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
    // Mode-specialized base, separated from the live paper/canvas, then the 95 % body.
    // `requiredGlassAlpha` at floor == ceiling still validates AA (it returns PanelBodyAlpha
    // only if the ink clears 4.5:1).
    val base = panelModeTint(
        tint,
        listOf(StudioBackdrop.paperColor, StudioBackdrop.canvasColor),
    )
    val required = rememberGlassAlpha(
        base,
        scheme,
        floor = PanelBodyAlpha,
        ceiling = PanelBodyAlpha,
    )
    val animated by animateFloatAsState(
        targetValue = tintAlpha ?: required,
        animationSpec = Motion.water(),
        label = "panelGlassBody",
    )
    val alpha = tintAlpha ?: animated
    val glassTint = base.copy(alpha = alpha)
    val style = HazeBlurStyle {
        // Heavy blur so the paper/photo never reads through as text noise.
        blurRadius(95.dp)
        // Transparent on purpose: the 95 % body is painted by us *above* the blur, so no
        // platform can draw the captured backdrop over it (see `liquidGlass`).
        backgroundColor(Color.Transparent)
        noiseFactor(0f)
    }
    // «لمحة» of the mode: glass catches light along the top edge — a brighter white sheen on
    // the light surface, a restrained one on the dark surface (never enough to lift it out of
    // its mode; `glassComposite` models this 0.10 worst case for the ink solver).
    val sheenTop = if (base.relativeLuminance() < 0.5f) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    return this
        // A soft, strictly bounded elevation. The chrome *bars* stay shadow-less (a shadow
        // above a transparent bar read as a black stripe), but a settings *window* must read
        // as a floating surface by its edge too — the missing shadow is why a porcelain body
        // over a white sheet looked like «no background at all».
        .then(
            Modifier.shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            ),
        )
        .clip(shape)
        .then(
            if (haze != null) {
                Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = style, expandLayerBounds = false)
            } else {
                // Screenshot hosts and previews without an AGSL/Haze source: same body.
                Modifier
            },
        )
        // ALWAYS paint the tonal body: the settings window must never come up without a
        // background (the Haze backdrop only renders once its source has a valid frame).
        // Painted AFTER the blur so it can never be covered by it on Skia targets.
        .background(glassTint, shape)
        .background(
            Brush.verticalGradient(
                0f to sheenTop,
                0.45f to Color.White.copy(alpha = 0.01f),
                1f to Color.Black.copy(alpha = 0.02f),
            ),
            shape,
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.50f), shape)
        .then(if (rimRadius > 0.dp) Modifier.ghostRim(rimRadius) else Modifier.ghostCapsule())
}
