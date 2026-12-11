package com.appprint.studio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Accessibility contrast utilities — Material 3 / WCAG 2.x.
 *
 * The app floats glass panels over a paper that can be pure white, dark, or a photo.
 * Hard-coding White/Black text is therefore wrong: the same panel can end up white-on-white
 * or black-on-black. [contrastingTextColor] derives the most legible foreground from the
 * actual surface colour using the WCAG relative-luminance formula, instead of guessing.
 */

/** sRGB channel → linear-light component (WCAG 2.x definition). */
private fun linearChannel(c: Float): Float =
    if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

/** WCAG 2.x relative luminance of an sRGB colour, 0 (black) … 1 (white). */
fun Color.relativeLuminance(): Float =
    0.2126f * linearChannel(red) + 0.7152f * linearChannel(green) + 0.0722f * linearChannel(blue)

/** WCAG contrast ratio between two colours, 1:1 … 21:1. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.relativeLuminance()
    val lb = b.relativeLuminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

/** Slate ink — softer than pure black, still AAA on every light surface. */
val ContrastSlate: Color = Color(0xFF10151A)

/**
 * Smallest fade for ink-on-solid-background that still clears [minContrast].
 *
 * Used where a caption/subtitle would like to be *more* subtle than the title, but only if it
 * can afford to be. WCAG AA is not negotiable: the fade is reduced just as far as it can go,
 * and no further. If the ink cannot reach [minContrast] at all, returns [ceiling] (opaque)
 * so the caller shows its best case rather than a silently failing caption.
 */
fun requiredInkAlpha(
    ink: Color,
    background: Color,
    minContrast: Float = 4.5f,
    floor: Float = 0.5f,
    ceiling: Float = 1f,
): Float {
    if (contrastRatio(ink, background) < minContrast) return ceiling
    var a = floor
    while (a <= ceiling) {
        val flattened = ink.copy(alpha = a).compositeOver(background)
        if (contrastRatio(flattened, background) >= minContrast) return a
        a += 0.01f
    }
    return ceiling
}

/**
 * Picks the most readable foreground for [background]: pure white or [ContrastSlate],
 * whichever yields the higher WCAG contrast ratio.
 *
 * This is threshold-independent (no magic 0.5 luminance cut-off), so it stays correct for
 * mid-tone glass, brand containers, photo-backed chips and dynamic Material You palettes.
 */
fun contrastingTextColor(
    background: Color,
    light: Color = Color.White,
    dark: Color = ContrastSlate,
): Color = if (contrastRatio(background, light) >= contrastRatio(background, dark)) light else dark

/** Resolved colours for the navigation indicator (the liquid droplet). */
data class NavIndicatorColors(val fill: Color, val ink: Color)

/**
 * Adapts a tonal container into a **visible, accessible** nav indicator.
 *
 * Material 3's canonical indicator is `secondaryContainer`. That is a *tonal* role: measured
 * against our own glass body it lands at **1.21:1** (screenshots, dynamic Material You
 * palette) — far below the 3:1 that WCAG 1.4.11 requires for a state indicator, which is why
 * the droplet read as «باهت». The ratio also moves with the wallpaper, so no fixed colour can
 * fix it.
 *
 * Instead of hard-coding, this walks the container towards **both** pigments (slate and
 * white) and stops at the first step that clears both guarantees:
 *  - the fill is ≥ [minSurfaceContrast] away from **every** body it can be painted on;
 *  - the ink chosen by [contrastingTextColor] is ≥ [minInkContrast] on that fill.
 *
 * Both directions are required. Walking only "away from the body" breaks on dark schemes: the
 * dark container and its own dark glass are already ~1.1:1 apart, so the first few steps
 * towards slate get *closer*; by the time the fill is far enough the automatic ink has flipped
 * to slate and the midpoint of the walk sits in a dead band where neither pole's ink reaches
 * 4.5:1. Trying white as well escapes it (measured: brand dark falls back to the darkest 3:1
 * step with slate ink, instead of returning a failing pair).
 *
 * The smallest passing `t` wins, so the result stays as close as possible to the scheme's own
 * hue family and never becomes a fixed palette.
 */
fun navIndicatorColors(
    container: Color,
    bodies: List<Color>,
    minSurfaceContrast: Float = 3f,
    minInkContrast: Float = 4.5f,
): NavIndicatorColors {
    if (bodies.isEmpty()) return NavIndicatorColors(container, contrastingTextColor(container))
    fun worst(c: Color): Float = bodies.minOf { contrastRatio(c, it) }

    fun firstPassing(pole: Color): Pair<Float, NavIndicatorColors>? {
        var t = 0f
        while (t <= 1f + 1e-6f) {
            val fill = androidx.compose.ui.graphics.lerp(container, pole, t)
            val ink = contrastingTextColor(fill)
            if (worst(fill) >= minSurfaceContrast && contrastRatio(ink, fill) >= minInkContrast) {
                return t to NavIndicatorColors(fill, ink)
            }
            t += 0.01f
        }
        return null
    }

    val towardsSlate = firstPassing(ContrastSlate)
    val towardsWhite = firstPassing(Color.White)
    val best = when {
        towardsSlate != null && towardsWhite != null ->
            if (towardsSlate.first <= towardsWhite.first) towardsSlate else towardsWhite
        else -> towardsSlate ?: towardsWhite
    }
    if (best != null) return best.second

    // No step clears both bars (only possible for an out-of-gamut body set): return the
    // candidate with the largest surface separation, so the droplet is at least visible.
    return listOf(ContrastSlate, Color.White)
        .map { pole -> androidx.compose.ui.graphics.lerp(container, pole, 1f) }
        .maxBy { worst(it) }
        .let { NavIndicatorColors(it, contrastingTextColor(it)) }
}

/**
 * [contrastingTextColor] for a translucent overlay: first flattens [overlay] over
 * [backdrop] (the worst-case surface underneath), then picks the readable ink.
 */
fun contrastInkOver(overlay: Color, backdrop: Color): Color {
    val a = overlay.alpha
    val flattened = Color(
        red = overlay.red * a + backdrop.red * (1f - a),
        green = overlay.green * a + backdrop.green * (1f - a),
        blue = overlay.blue * a + backdrop.blue * (1f - a),
        alpha = 1f,
    )
    return contrastingTextColor(flattened)
}
