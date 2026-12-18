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
 * Settings-window body opacity — customer requirement (2.1.126): the window must be
 * **permanently transparent by at least 5 %** («شفافية دائمة مع وضوح بنسبة 5% على الأقل حتى
 * تكون زجاجية»). 99 % read as a solid slab: the 95 dp blur was invisible and the window looked
 * like a grey plate (which is also why a momentarily empty panel read as «the background
 * disappeared»). At 95 % the blur is visible through the body on every frame while the ink
 * still clears WCAG AA (see `GlassContrastTest`).
 */
const val PanelBodyAlpha = 0.95f

/** The customer's minimum transparency: the body may never exceed `1 - 5 %`. */
const val PanelMinimumTransparency = 0.05f

/** Upper bound the body may ever reach while keeping the required 5 % transparency. */
const val PanelBodyAlphaMax = 1f - PanelMinimumTransparency

/**
 * Mode-specialized settings-window tint («لمحة الوضع»): the same tonal container is deepened
 * toward near-black in **dark** mode and lifted toward porcelain in **light** mode, so each mode
 * shows the surface its own ink belongs on (light ink on deep glass, dark ink on porcelain).
 * The shift is relative, so dynamic Material You palettes keep their hue.
 *
 * [backdrops] are the live surfaces the window floats over (paper + canvas). When supplied, the
 * tint is pushed further in the mode's own direction until the window is *visibly* a window
 * (see [PanelSeparation]) — a porcelain tint over a white sheet, or a charcoal tint over a black
 * canvas, used to merge into the page and read as «the background disappeared».
 */
fun panelModeTint(base: Color, backdrops: List<Color> = emptyList()): Color {
    val dark = base.relativeLuminance() < 0.5f
    val tint = if (dark) {
        // Dark mode: deepen — light ink gets maximum headroom.
        androidx.compose.ui.graphics.lerp(base, Color(0xFF0E1013), 0.40f)
    } else {
        // Light mode: lift toward porcelain — dark ink gets maximum headroom.
        androidx.compose.ui.graphics.lerp(base, Color.White, 0.45f)
    }
    if (backdrops.isEmpty()) return tint
    // Separate from the *hardest* backdrop (the one closest to the tint) — the window then
    // stands out over every surface it can float on.
    val hardest = backdrops.minByOrNull { contrastRatio(tint, it) } ?: return tint
    return separateSurface(tint, hardest)
}

/**
 * Minimum contrast between the settings window body and a **dark** page behind it. A glass
 * window only needs to read as a distinct surface (with its own rim + soft elevation), so the
 * bar is deliberately gentle: enough to lift a charcoal window off a black canvas, never
 * enough to turn the glass into a solid color block.
 */
const val PanelSeparation = 1.18f

/**
 * The same guarantee over a **light** page. Two light colours are inherently close; the window
 * already sits on its own tone one step below porcelain, and the rim + 12 dp elevation carry
 * the floating edge. Requiring more would force a mid-grey slab instead of glass.
 */
const val PanelSeparationLight = 1.10f

/** The separation the window must clear against [backdrop]. */
fun panelSeparationTarget(backdrop: Color): Float =
    if (backdrop.relativeLuminance() < 0.5f) PanelSeparation else PanelSeparationLight

/**
 * Pushes [body] away from [backdrop] until they are at least [minRatio] apart, **without
 * flipping the body's mode** (a dark window stays dark, a light window stays light) so the ink
 * resolved against it stays valid. Never replaces the tint with a fixed colour: the walk keeps
 * the palette's hue and stops at the first passing step.
 */
fun separateSurface(
    body: Color,
    backdrop: Color,
    minRatio: Float = panelSeparationTarget(backdrop),
): Color {
    if (contrastRatio(body, backdrop) >= minRatio) return body
    val lighten = backdrop.relativeLuminance() < 0.5f
    // Caps keep the walk inside the body's own ink mode (and keep it elegant).
    val cap = if (lighten) 0.34f else 0.22f
    val pole = if (lighten) Color.White else Color(0xFF101815)
    var t = 0.02f
    while (t <= cap) {
        val candidate = androidx.compose.ui.graphics.lerp(body, pole, t)
        if (contrastRatio(candidate, backdrop) >= minRatio) return candidate
        t += 0.02f
    }
    return androidx.compose.ui.graphics.lerp(body, pole, cap)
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
