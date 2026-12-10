package com.appprint.studio.ui.theme

import androidx.compose.ui.graphics.Color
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
        val flattened = Color(
            red = ink.red * a + background.red * (1f - a),
            green = ink.green * a + background.green * (1f - a),
            blue = ink.blue * a + background.blue * (1f - a),
            alpha = 1f,
        )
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
