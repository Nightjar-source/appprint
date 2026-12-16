package com.appprint.studio.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Numeric proof for «الجزء الغيمي على طرف فقط وليس على حافة التمرير»: the guide strip's veil
 * must sit on the edge where the content is actually cut, and must disappear when there is
 * nothing to scroll.
 */
class HorizontalEdgeFadeTest {

    @Test
    fun a_strip_that_does_not_overflow_has_no_veil_at_all() {
        // The old implementation always painted a gradient on one side, even over a strip that
        // fit its window — the first chip looked permanently «غيمي».
        assertEquals(0f to 0f, horizontalEdgeFadeTargets(value = 0, maxValue = 0, rtl = false))
        assertEquals(0f to 0f, horizontalEdgeFadeTargets(value = 0, maxValue = 0, rtl = true))
    }

    @Test
    fun ltr_veils_the_end_first_and_the_start_once_scrolled() {
        // At rest the content start (physical LEFT in LTR) is a hard edge: no veil there.
        assertEquals(0f to 1f, horizontalEdgeFadeTargets(value = 0, maxValue = 120, rtl = false))
        // Mid-scroll both edges hide content.
        assertEquals(1f to 1f, horizontalEdgeFadeTargets(value = 60, maxValue = 120, rtl = false))
        // At the very end the far edge is reached, so only the start keeps its veil.
        assertEquals(1f to 0f, horizontalEdgeFadeTargets(value = 120, maxValue = 120, rtl = false))
    }

    @Test
    fun rtl_mirrors_the_cut_edge() {
        // Arabic: the content starts at the physical RIGHT. At rest the LEFT edge is the one
        // that is cut (more chips live there) — this is the case the customer filmed.
        assertEquals(1f to 0f, horizontalEdgeFadeTargets(value = 0, maxValue = 120, rtl = true))
        assertEquals(1f to 1f, horizontalEdgeFadeTargets(value = 60, maxValue = 120, rtl = true))
        assertEquals(0f to 1f, horizontalEdgeFadeTargets(value = 120, maxValue = 120, rtl = true))
    }

    @Test
    fun the_veil_is_never_on_a_hard_content_edge() {
        // Property: the physical start edge is only veiled once it has been scrolled away.
        for (value in listOf(0, 1, 40, 119, 120)) {
            val (ltrLeft, _) = horizontalEdgeFadeTargets(value, 120, rtl = false)
            val (_, rtlRight) = horizontalEdgeFadeTargets(value, 120, rtl = true)
            val startVeiled = if (value == 0) 0f else 1f
            assertEquals(startVeiled, ltrLeft, "LTR start edge at value=$value")
            assertEquals(startVeiled, rtlRight, "RTL start edge at value=$value")
        }
    }
}
