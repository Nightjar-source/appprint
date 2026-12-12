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
 * Maximum tint of a **settings** glass body: 95 % of the scheme container, so the frosted
 * surface is decisive even above a pure-white sheet. The 24–36 dp blur still diffuses the
 * sheet behind it; only 5 % of the backdrop comes through, which is what makes captions read
 * as text on a surface instead of text on paper.
 */
const val GlassBodyCeiling = 0.95f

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
): Float {
    val backdrops = glassBackdrops()
    val inks = listOf(scheme.onSurface, scheme.onSurfaceVariant)
    return remember(container, inks, backdrops, floor) {
        requiredGlassAlpha(container, inks, backdrops, floor = floor)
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
): List<Color> {
    val backdrops = glassBackdrops()
    val inks = listOf(scheme.onSurface, scheme.onSurfaceVariant)
    return remember(container, inks, backdrops, floor) {
        val alpha = requiredGlassAlpha(container, inks, backdrops, floor = floor)
        backdrops.map { glassComposite(container, it, alpha) }
    }
}
