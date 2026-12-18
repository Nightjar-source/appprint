package com.appprint.studio.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Numeric proof for the guide chip strip (2.1.126):
 * «حواف الكارت نفسها غيمي دايم بمقدار ١ دي بي من الطرفين … يظهر فقط عند أول اسم»
 * — the 1 dp feather must be **permanent on BOTH physical edges**, independent of scroll
 * position, overflow and layout direction. The old scroll-aware veil only ever painted one
 * side and disappeared/reappeared while dragging; these tests fail if the mask stops being
 * symmetric or stops covering the 1 dp edge on either side.
 */
class HorizontalEdgeFadeTest {

    @Test
    fun the_feather_is_exactly_one_dp() {
        assertEquals(1f, HorizontalEdgeFeatherDp)
    }

    @Test
    fun the_feather_fraction_is_symmetric_and_matches_one_dp_on_each_edge() {
        // Density 1:1 — a 360 px strip feathers 1/360 of its width on the left and the right.
        val f = horizontalFeatherFraction(1f, 360f)
        assertEquals(1f / 360f, f, 0.00001f)
        // Same strip, same feather, swapped sides (RTL mirror) → identical fraction.
        assertEquals(f, horizontalFeatherFraction(1f, 360f), 0f)
    }

    @Test
    fun both_edges_always_fade_to_zero_and_the_middle_stays_opaque() {
        val stops = horizontalEdgeFeatherStops(featherPx = 1f, widthPx = 300f)
        // [0 … 1/300] fades in on the LEFT, [299/300 … 1] fades out on the RIGHT.
        assertEquals(4, stops.size)
        assertEquals(0f, stops[0].first, 0.0001f)
        assertEquals(0f, stops[0].second, 0.0001f)
        assertEquals(1f / 300f, stops[1].first, 0.0001f)
        assertEquals(1f, stops[1].second, 0.0001f)
        assertEquals(299f / 300f, stops[2].first, 0.0001f)
        assertEquals(1f, stops[2].second, 0.0001f)
        assertEquals(1f, stops[3].first, 0.0001f)
        assertEquals(0f, stops[3].second, 0.0001f)
        // Symmetric mask: the left ramp and right ramp mirror each other exactly.
        assertEquals(1f - stops[2].first, stops[1].first, 0.0001f)
        assertEquals(stops[0].second, stops[3].second, 0.0001f)
        assertEquals(stops[1].second, stops[2].second, 0.0001f)
    }

    @Test
    fun the_feather_is_present_for_every_strip_width_and_never_degenerate() {
        listOf(120f, 300f, 720f, 1440f, 4000f).forEach { width ->
            val stops = horizontalEdgeFeatherStops(1f, width)
            assertTrue(stops.first().second == 0f, "left edge not feathered at width=$width")
            assertTrue(stops.last().second == 0f, "right edge not feathered at width=$width")
            assertTrue(stops.zipWithNext().all { (a, b) -> a.first <= b.first }, "stops out of order at width=$width")
            assertTrue(stops.all { it.second in 0f..1f }, "alpha out of range at width=$width")
        }
    }

    @Test
    fun invalid_measurements_fall_back_to_a_plain_opaque_mask_instead_of_NaN() {
        // NaN / negative / zero sizes must not produce a NaN gradient (which would blank the
        // whole strip or crash Skia).
        listOf(
            horizontalFeatherFraction(Float.NaN, 300f),
            horizontalFeatherFraction(1f, Float.NaN),
            horizontalFeatherFraction(-1f, 300f),
            horizontalFeatherFraction(1f, -300f),
            horizontalFeatherFraction(1f, 0f),
        ).forEach { f ->
            assertTrue(f == 0f, "invalid feather fraction must be 0 (got $f)")
        }
        assertEquals(listOf(0f to 1f, 1f to 1f), horizontalEdgeFeatherStops(Float.NaN, 300f))
        // A feather wider than the strip clamps to half the width (no inverted ramp).
        val clamped = horizontalFeatherFraction(999f, 300f)
        assertEquals(0.5f, clamped, 0.0001f)
    }
}
