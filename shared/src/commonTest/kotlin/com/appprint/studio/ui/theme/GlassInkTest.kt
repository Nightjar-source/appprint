package com.appprint.studio.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Numeric proof for the «النصوص فاتحة على خلفية لا تظهر» report.
 *
 * The panel/pill glass body is a *transparency over the live paper or photo*, and its opacity
 * is animated — so the scheme's semantic ink can be on the wrong side of the surface for a
 * moment, or for good when a dark Material You palette floats over the white sheet. These
 * tests pin [accessibleInk]: keep the semantic ink while it clears AA, otherwise fall back to
 * the pole that does, never to a fixed palette.
 */
class GlassInkTest {

    private val darkOnSurface = Color(0xFFDEE4DF)
    private val darkOnSurfaceVariant = Color(0xFFCAC4D0)
    private val lightOnSurface = Color(0xFF161D19)
    private val lightOnSurfaceVariant = Color(0xFF3F4943)

    private fun worst(ink: Color, bodies: List<Color>): Float = bodies.minOf { contrastRatio(ink, it) }

    @Test
    fun dark_palette_over_a_light_glass_body_gets_a_readable_ink() {
        // The actual failure: dark scheme ink over a pale composite (white sheet + photo).
        val paleBody = Color(0xFFE8E6E1)
        assertTrue(
            contrastRatio(darkOnSurface, paleBody) < 2f,
            "the raw dark-theme ink must be the faint case this guard exists for",
        )
        val fixed = accessibleInk(darkOnSurface, listOf(paleBody))
        assertTrue(contrastRatio(fixed, paleBody) >= 4.5f, "fixed ink $fixed on $paleBody")
        assertEquals(ContrastSlate, fixed, "on a pale body the readable pole is slate")
    }

    @Test
    fun light_palette_over_a_dark_glass_body_gets_a_readable_ink() {
        val darkBody = Color(0xFF1A211E)
        assertTrue(contrastRatio(lightOnSurface, darkBody) < 2f)
        val fixed = accessibleInk(lightOnSurface, listOf(darkBody))
        assertTrue(contrastRatio(fixed, darkBody) >= 4.5f)
        assertEquals(Color.White, fixed)
    }

    @Test
    fun an_ink_that_already_passes_is_never_replaced() {
        // Non-vacuity: the brand ink must survive on its own body instead of being overwritten.
        val body = Color(0xFFF3F7F4)
        assertEquals(lightOnSurface, accessibleInk(lightOnSurface, listOf(body)))
        assertEquals(lightOnSurfaceVariant, accessibleInk(lightOnSurfaceVariant, listOf(body)))
        val darkBody = Color(0xFF0E1512)
        assertEquals(darkOnSurface, accessibleInk(darkOnSurface, listOf(darkBody)))
    }

    @Test
    fun both_photo_extremes_are_covered_by_the_solved_body() {
        // A document with a photo can be white AND black behind the same panel. The body is
        // solved for the scheme ink first; the ink guard then has to hold on both composites.
        val container = Color(0xFF1A211E)
        val inks = listOf(darkOnSurface, darkOnSurfaceVariant)
        val backdrops = listOf(Color.White, Color.Black)
        val alpha = requiredGlassAlpha(container, inks, backdrops, floor = 0.62f)
        val bodies = backdrops.map { glassComposite(container, it, alpha) }
        inks.forEach { ink ->
            val fixed = accessibleInk(ink, bodies)
            assertTrue(
                worst(fixed, bodies) >= 4.5f - 0.001f,
                "$ink -> $fixed only reaches ${worst(fixed, bodies)}:1 on $bodies",
            )
        }
    }

    @Test
    fun the_raw_dark_ink_really_fails_before_the_guard_runs() {
        // If this ever passes vacuously the guard is dead code, so fail loudly instead.
        val paleBody = Color(0xFFEDEBE6)
        val raw = minOf(
            contrastRatio(darkOnSurface, paleBody),
            contrastRatio(darkOnSurfaceVariant, paleBody),
        )
        assertTrue(raw < 4.5f, "the reported faint case must be reproducible (was $raw:1)")
        assertTrue(accessibleInk(darkOnSurfaceVariant, listOf(paleBody)).let {
            contrastRatio(it, paleBody) >= 4.5f
        })
    }
}
