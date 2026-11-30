package com.appprint.studio.core.arrange

import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.SheetSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests mirror the reference HTML engine's `detectCardFromRatio` and the sample print file
 * supplied by the designer (a 768×606 px photo placed on a 90×71 mm card).
 */
class ImportSizingTest {

    @Test
    fun national_scan_keeps_official_type() {
        val d = SheetArranger.detectFromRatio(1010f, 638f)
        assertEquals("national", d.typeKey)
        assertEquals(85.6f, d.widthMm)
        assertEquals(54f, d.heightMm)
    }

    @Test
    fun reference_sample_768x606_becomes_90x71() {
        val d = SheetArranger.detectFromRatio(768f, 606f)
        assertEquals("custom", d.typeKey)
        assertEquals(90f, d.widthMm)
        assertEquals(71f, d.heightMm)
    }

    @Test
    fun landscape_phone_photo_uses_reference_anchor_not_a_giant_size() {
        // 4:3 is close enough to the reference residence ratio to be recognised as one;
        // either way it can never become a giant DPI-derived card.
        val d = SheetArranger.detectFromRatio(4000f, 3000f)
        assertEquals("residence", d.typeKey)
        assertTrue(d.widthMm <= 120f && d.heightMm <= 125f)
    }

    @Test
    fun wide_photo_uses_90mm_anchor_with_its_exact_ratio() {
        val d = SheetArranger.detectFromRatio(1200f, 500f)
        assertEquals("custom", d.typeKey)
        assertEquals(90f, d.widthMm)
        assertEquals(37.5f, d.heightMm)
    }

    @Test
    fun portrait_photo_keeps_reference_aspect_and_stays_printable() {
        val d = SheetArranger.detectFromRatio(3000f, 4000f)
        assertEquals("passport", d.typeKey)
        assertTrue(d.heightMm <= 125f)
    }

    @Test
    fun migration_preserves_saved_pages_and_fixes_giant_sizes() {
        fun giant(id: Long, page: Int) = CardItem(
            id = id, typeKey = "custom", name = "old-$id",
            baseWidthMm = 190f, baseHeightMm = 142f, widthMm = 190f, heightMm = 142f,
            xMm = 10f, yMm = 10f, page = page,
        )
        val cards = listOf(giant(1, 0), giant(2, 1), giant(3, 2))
        val migrated = SheetArranger.migrateOversized(cards, SheetSettings())
        assertEquals(listOf(0, 1, 2), migrated.map { it.page }.sorted())
        assertTrue(migrated.all { it.baseWidthMm <= 120f && it.baseHeightMm <= 125f })
    }

    @Test
    fun small_image_keeps_reference_recognition() {
        // 3:2 falls inside the reference national-ratio tolerance.
        val d = SheetArranger.detectFromRatio(600f, 400f)
        assertEquals("national", d.typeKey)
        assertEquals(85.6f, d.widthMm)
        assertEquals(54f, d.heightMm)
    }
}
