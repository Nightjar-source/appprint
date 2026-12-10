package com.appprint.studio.ui

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Locks the physical direction mapping of the navigation pill.
 *
 * In Arabic the first destination (الورقة) must be the **right-most** cell, and pressing the
 * next tab must move the liquid indicator to the **left**. If these tests go red, the droplet
 * and the icons have drifted into two different direction systems again.
 */
class NavGeometryTest {

    private val width = 963f   // 321 dp pill at density 3
    private val count = 6
    private val cell = width / count

    private fun assertClose(expected: Float, actual: Float, message: String = "") {
        assertTrue(
            abs(expected - actual) <= 0.01f,
            "$message expected=$expected actual=$actual",
        )
    }

    @Test
    fun rtl_first_destination_is_the_physical_right_cell() {
        assertClose(width - cell, navCellLeftPx(0, count, width, true), "rtl left(0)")
        assertClose(width - cell / 2f, navCellCenterPx(0, count, width, true), "rtl center(0)")
    }

    @Test
    fun rtl_last_destination_is_the_physical_left_cell() {
        assertClose(0f, navCellLeftPx(count - 1, count, width, true), "rtl left(last)")
        assertClose(cell / 2f, navCellCenterPx(count - 1, count, width, true), "rtl center(last)")
    }

    @Test
    fun rtl_next_tab_moves_the_droplet_leftwards() {
        for (index in 0 until count - 1) {
            val current = navCellLeftPx(index, count, width, true)
            val next = navCellLeftPx(index + 1, count, width, true)
            assertTrue(next < current, "index $index must sit to the right of index ${index + 1} in RTL")
            assertClose(cell, current - next, "rtl step $index")
        }
    }

    @Test
    fun ltr_is_the_exact_mirror_of_rtl() {
        for (index in 0 until count) {
            val rtl = navCellLeftPx(index, count, width, true)
            val ltr = navCellLeftPx(index, count, width, false)
            assertClose(width - ltr - cell, rtl, "mirror($index)")
        }
    }

    @Test
    fun droplet_center_equals_the_icon_cell_center() {
        // The droplet is placed at cellLeft + (cell - indicatorWidth) / 2.
        val indicatorWidth = cell - 6f
        for (rtl in listOf(true, false)) {
            for (index in 0 until count) {
                val left = navCellLeftPx(index, count, width, rtl)
                val dropletCenter = left + (cell - indicatorWidth) / 2f + indicatorWidth / 2f
                assertClose(
                    navCellCenterPx(index, count, width, rtl),
                    dropletCenter,
                    "droplet must be centred on cell $index (rtl=$rtl)",
                )
            }
        }
    }

    @Test
    fun cells_cover_the_whole_pill_without_gaps_or_overlap() {
        for (rtl in listOf(true, false)) {
            val edges = (0 until count).map { navCellLeftPx(it, count, width, rtl) }.sorted()
            assertClose(0f, edges.first(), "edge first rtl=$rtl")
            assertClose(width - cell, edges.last(), "edge last rtl=$rtl")
            edges.zipWithNext().forEach { (a, b) -> assertClose(cell, b - a, "gap rtl=$rtl") }
        }
    }

    @Test
    fun degenerate_inputs_never_produce_nan_or_negative_offsets() {
        assertTrue(navCellLeftPx(0, 0, width, true) == 0f)
        assertTrue(navCellLeftPx(0, count, 0f, true) == 0f)
        // Out-of-range indices clamp instead of painting off-screen.
        assertClose(navCellLeftPx(-3, count, width, true), navCellLeftPx(0, count, width, true))
        assertClose(navCellLeftPx(99, count, width, true), navCellLeftPx(count - 1, count, width, true))
    }
}
