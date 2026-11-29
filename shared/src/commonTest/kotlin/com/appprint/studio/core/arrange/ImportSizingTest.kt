package com.appprint.studio.core.arrange

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 1:1 import contract: a photo keeps its exact proportions. Official types are assigned only
 * when the physical size matches; anything else is a custom size with the same aspect ratio.
 */
class ImportSizingTest {

    private fun mmPerPx(dim: Int) = dim / 300f * 25.4f

    @Test
    fun national_scan_keeps_official_type() {
        // 85.6 × 54 mm at 300 dpi ≈ 1010 × 638 px
        val d = SheetArranger.detectFromRatio(1010f, 638f)
        assertEquals("national", d.typeKey)
        assertEquals(85.6f, d.widthMm)
        assertEquals(54f, d.heightMm)
    }

    @Test
    fun arbitrary_portrait_photo_becomes_custom_with_exact_aspect() {
        val d = SheetArranger.detectFromRatio(3000f, 4000f)
        assertEquals("custom", d.typeKey)
        val aspect = d.widthMm / d.heightMm
        assertTrue(kotlin.math.abs(aspect - 0.75f) < 0.01f, "aspect=$aspect")
        assertTrue(d.heightMm <= 280f, "must fit the sheet: ${d.heightMm}")
    }

    @Test
    fun arbitrary_landscape_photo_keeps_ratio_and_fits_paper() {
        val d = SheetArranger.detectFromRatio(4000f, 3000f, maxWidthMm = 190f, maxHeightMm = 280f)
        assertEquals("custom", d.typeKey)
        val aspect = d.widthMm / d.heightMm
        assertTrue(kotlin.math.abs(aspect - 4f / 3f) < 0.01f, "aspect=$aspect")
        assertTrue(d.widthMm <= 190f, "must fit the sheet: ${d.widthMm}")
    }

    @Test
    fun dimensions_are_derived_from_pixels_not_from_a_hardcoded_90mm() {
        val d = SheetArranger.detectFromRatio(600f, 400f)
        assertEquals("custom", d.typeKey)
        assertEquals(50.8f, d.widthMm, 0.11f)
        assertEquals(33.9f, d.heightMm, 0.11f)
    }

    @Test
    fun mm_conversion_is_consistent() {
        assertTrue(mmPerPx(1010) in 85.3f..85.9f)
    }
}
