package com.appprint.studio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * What the floating chrome is actually sitting on, published by the sheet canvas.
 *
 * These are real values — the current paper colour, the current canvas colour and whether a
 * photo card exists (a photo can be any luminance, including pure white or black). The glass
 * body is therefore *computed* from the live content instead of a hard-coded opacity.
 */
object StudioBackdrop {
    var paperColor: Color by mutableStateOf(Color.White)
    var canvasColor: Color by mutableStateOf(Color.White)
    /** A user photo can be any luminance, including pure white / pure black. */
    var hasPhotos: Boolean by mutableStateOf(false)
}

/**
 * Brightest white of the vertical sheen painted over the glass body (`liquidGlass` starts at
 * 0.10 at the top edge). The solver models this worst point, not the average, so the ink stays
 * AA even along the top hairline of the glass.
 */
private const val GlassSheenWorstCase = 0.10f

/**
 * Maximum tint of a **settings** glass body. Kept below 1.0 so the heavy 95dp blur remains
 * VISIBLE (frosted glass, not a solid slab). The solver ([requiredGlassAlpha]) raises the tint
 * only as much as needed for WCAG-AA ink; this ceiling is the upper safety cap.
 */
const val GlassBodyCeiling = 0.88f

/**
 * Settings-window body opacity — customer requirement (2.1.123): the settings window is
 * essentially opaque (**99 %**) so its text is always perfectly legible over any paper, photo
 * or palette. The 95 dp backdrop blur still runs on top, and [panelModeTint] gives each mode
 * its own specialized surface (dark → deep charcoal, light → porcelain) so the window shows a
 * clear «glimpse» of the active mode instead of one generic grey slab.
 */
const val PanelBodyAlpha = 0.99f

/**
 * Mode-specialized settings-window tint («لمحة الوضع»): the same tonal container is deepened
 * toward near-black in **dark** mode and lifted toward white in **light** mode, so each mode
 * shows the surface its own ink belongs on (light ink on deep glass, dark ink on porcelain).
 * The shift is relative, so dynamic Material You palettes keep their hue.
 */
fun panelModeTint(base: Color): Color = if (base.relativeLuminance() < 0.5f) {
    // Dark mode: deepen — light ink gets maximum headroom.
    androidx.compose.ui.graphics.lerp(base, Color(0xFF0E1013), 0.40f)
} else {
    // Light mode: lift toward porcelain — dark ink gets maximum headroom.
    androidx.compose.ui.graphics.lerp(base, Color.White, 0.45f)
}

/** The tinted glass body over [backdrop], including the sheen's worst-case contribution. */
fun glassComposite(container: Color, backdrop: Color, alpha: Float): Color {
    val tinted = container.copy(alpha = alpha).compositeOver(backdrop)
    return Color.White.copy(alpha = GlassSheenWorstCase).compositeOver(tinted)
}

/**
 * Smallest tint opacity that keeps every scheme ink at WCAG AA (>= [minContrast]) on every
 * backdrop the chrome can float over.
 *
 * This is the fix for «glass panel with white text over a white image»: a dark-theme bar at
 * 58 % over a white sheet produced a light composite (1.87:1) while the ink stayed light.
 * Instead of guessing a new constant, the body is raised until the semantic ink passes — so
 * the value adapts to the theme, the paper colour and the presence of photos.
 */
fun requiredGlassAlpha(
    container: Color,
    inks: List<Color>,
    backdrops: List<Color>,
    minContrast: Float = 4.5f,
    floor: Float = 0.55f,
    ceiling: Float = GlassBodyCeiling,
): Float {
    var alpha = floor
    while (alpha <= ceiling) {
        val ok = backdrops.all { backdrop ->
            val composite = glassComposite(container, backdrop, alpha)
            inks.all { ink -> contrastRatio(ink, composite) >= minContrast }
        }
        if (ok) return alpha
        alpha += 0.01f
    }
    return ceiling
}

/**
 * Backdrops that matter for the chrome: the current paper + canvas, plus the photo extremes
 * once the document actually contains a user photo.
 */
fun glassBackdrops(): List<Color> = if (StudioBackdrop.hasPhotos) {
    listOf(StudioBackdrop.paperColor, StudioBackdrop.canvasColor, Color.White, Color.Black)
} else {
    listOf(StudioBackdrop.paperColor, StudioBackdrop.canvasColor)
}

/** Recomputes the required body whenever the theme, the tint or the live backdrop changes. */
@Composable
fun rememberGlassAlpha(
    container: Color,
    scheme: ColorScheme,
    floor: Float = 0.55f,
    ceiling: Float = GlassBodyCeiling,
): Float {
    val backdrops = glassBackdrops()
    val inks = listOf(scheme.onSurface, scheme.onSurfaceVariant)
    return remember(container, inks, backdrops, floor, ceiling) {
        requiredGlassAlpha(container, inks, backdrops, floor = floor, ceiling = ceiling)
    }
}

/**
 * Every composite the glass body can actually take right now — one per backdrop, at the same
 * opacity [rememberGlassAlpha] hands to `liquidGlass`. Anything painted *on top* of the glass
 * (the navigation indicator, its icon and its label) is solved against this list so its
 * contrast is measured against the real surface, not an assumed one.
 */
@Composable
fun rememberGlassBodies(
    container: Color,
    scheme: ColorScheme,
    floor: Float = 0.55f,
    ceiling: Float = GlassBodyCeiling,
): List<Color> {
    val backdrops = glassBackdrops()
    val inks = listOf(scheme.onSurface, scheme.onSurfaceVariant)
    return remember(container, inks, backdrops, floor, ceiling) {
        val alpha = requiredGlassAlpha(container, inks, backdrops, floor = floor, ceiling = ceiling)
        backdrops.map { glassComposite(container, it, alpha) }
    }
}
