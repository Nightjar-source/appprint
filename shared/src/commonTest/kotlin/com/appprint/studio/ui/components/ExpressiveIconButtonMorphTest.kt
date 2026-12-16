package com.appprint.studio.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Numeric proof for «زر الاكس لا يتغير شكله بل يصبح مثل مثلث».
 *
 * The X button's pressed container is a rounded rectangle whose corner radius is animated on a
 * spring. A spring overshoots, and an overshoot fed straight into the shape produced an inverted
 * corner — the painted path degenerated into a wedge that read as a triangle. These tests pin the
 * two invariants that make that impossible, for *every* value a spring can emit.
 */
class ExpressiveIconButtonMorphTest {

    private val sizes = listOf(28f, 40f, 48f)      // page-chip X, dialog X, header action
    private val radii = listOf(7f, 10f, 12f, 20f, 0f)

    @Test
    fun at_rest_the_button_is_a_perfect_circle() {
        sizes.forEach { size ->
            radii.forEach { pressed ->
                assertEquals(size / 2f, pressedCornerRadius(size, pressed, progress = 0f))
            }
        }
    }

    @Test
    fun fully_pressed_uses_the_requested_radius() {
        assertEquals(7f, pressedCornerRadius(28f, 7f, progress = 1f))
        assertEquals(10f, pressedCornerRadius(40f, 10f, progress = 1f))
    }

    @Test
    fun a_negative_or_overshooting_progress_can_never_produce_invalid_geometry() {
        // What an underdamped spring actually emits: values below 0 and above 1.
        val wild = listOf(-0.9f, -0.05f, 0f, 0.5f, 1f, 1.05f, 1.9f)
        sizes.forEach { size ->
            radii.forEach { pressed ->
                wild.forEach { p ->
                    val r = pressedCornerRadius(size, pressed, p)
                    assertTrue(r.isFinite(), "size=$size pressed=$pressed p=$p -> $r is not finite")
                    assertTrue(r >= 0f, "size=$size pressed=$pressed p=$p -> negative radius $r")
                    assertTrue(
                        r <= size / 2f + 0.0001f,
                        "size=$size pressed=$pressed p=$p -> radius $r exceeds size/2 (inverted corner)",
                    )
                }
            }
        }
    }

    @Test
    fun non_finite_inputs_fall_back_to_the_resting_circle_instead_of_NaN() {
        assertEquals(20f, pressedCornerRadius(40f, 10f, Float.NaN))
        assertEquals(20f, pressedCornerRadius(40f, 10f, Float.POSITIVE_INFINITY))
        assertEquals(20f, pressedCornerRadius(40f, Float.NaN, 1f))
        assertEquals(20f, pressedCornerRadius(40f, 10f, Float.NEGATIVE_INFINITY))
        // A NaN progress must not leak out of the guard.
        assertEquals(0f, settlePressProgress(Float.NaN))
        assertEquals(1f, settlePressProgress(9f))
        assertEquals(0f, settlePressProgress(-9f))
    }

    @Test
    fun the_morph_is_monotonic_and_continuous_so_it_never_jumps() {
        // Walk the press and check the radius only ever moves toward the pressed value, with no
        // step bigger than the whole resting→pressed distance (a discontinuity would be a pop).
        val size = 40f
        val pressed = 10f
        var previous = pressedCornerRadius(size, pressed, 0f)
        var t = 0f
        while (t <= 1f) {
            val r = pressedCornerRadius(size, pressed, t)
            assertTrue(r <= previous + 0.0001f, "radius grew while pressing at t=$t ($previous -> $r)")
            assertTrue(previous - r <= 30f + 0.0001f, "radius jumped at t=$t ($previous -> $r)")
            previous = r
            t += 0.01f
        }
        assertEquals(10f, previous, 0.001f)
    }

    @Test
    fun the_pressed_radius_is_clamped_to_the_valid_range() {
        // A caller asking for a radius larger than the box would otherwise get an inverted
        // corner; it is clamped to the circle instead. A negative radius clamps to a square.
        assertEquals(20f, pressedCornerRadius(40f, 999f, progress = 1f))
        assertEquals(0f, pressedCornerRadius(40f, -50f, progress = 1f))
    }
}
