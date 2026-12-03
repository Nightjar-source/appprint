package com.appprint.studio.core.arrange

import com.appprint.studio.core.export.PrintGeometry
import com.appprint.studio.core.model.ArrangeMode
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.CropRect
import com.appprint.studio.core.model.normalized
import com.appprint.studio.core.model.SheetFrame
import com.appprint.studio.core.model.SheetSettings
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Property-style invariant suite. Every serious bug we fixed is represented here as a
 * machine-checked property over many generated inputs, not a single hand-picked example.
 * This does not formally prove the code correct, but it actively searches for counterexamples.
 */
class InvariantsTest {

    private fun card(id: Long, w: Float, h: Float, page: Int = 0) = CardItem(
        id = id, typeKey = "custom", name = "c$id",
        baseWidthMm = w, baseHeightMm = h, widthMm = w, heightMm = h, page = page,
    )

    private fun overlaps(a: CardItem, b: CardItem): Boolean = !(
        a.xMm + a.widthMm <= b.xMm + 0.01f ||
            b.xMm + b.widthMm <= a.xMm + 0.01f ||
            a.yMm + a.heightMm <= b.yMm + 0.01f ||
            b.yMm + b.heightMm <= a.yMm + 0.01f
        )

    @Test
    fun import_never_creates_giant_or_invalid_cards() {
        val sizes = listOf(320f, 640f, 768f, 1010f, 1600f, 2048f, 3000f, 4000f)
        for (w in sizes) for (h in sizes) {
            val d = SheetArranger.detectFromRatio(w, h)
            assertTrue(d.widthMm > 0f && d.heightMm > 0f, "non-positive size for $w×$h")
            assertTrue(d.widthMm <= 120f && d.heightMm <= 125f, "giant card $w×$h -> ${d.widthMm}×${d.heightMm}")
            if (d.typeKey == "custom") {
                val source = w / h
                val built = d.widthMm / d.heightMm
                assertTrue(abs(source - built) / source < 0.02f, "aspect drift $w×$h -> $built")
            }
        }
    }

    @Test
    fun arrange_never_overlaps_and_keeps_every_card_on_paper() {
        val random = Random(20261130)
        val settings = SheetSettings(mode = ArrangeMode.COMPACT, frame = SheetFrame(guides = true))
        val sizes = listOf(85.6f to 54f, 100f to 70f, 88f to 125f, 90f to 60f, 140f to 100f)
        for (count in 1..24) for (trial in 0..5) {
            val cards = (0 until count).map { i ->
                val (w, h) = sizes[random.nextInt(sizes.size)]
                card(i.toLong(), w, h)
            }
            val result = SheetArranger.arrange(cards, settings, "smart", preserveManual = false)
            for (i in result.cards.indices) for (j in i + 1 until result.cards.size) {
                val a = result.cards[i]; val b = result.cards[j]
                if (a.page == b.page) assertTrue(!overlaps(a, b), "overlap count=$count trial=$trial: $a / $b")
            }
            for (c in result.cards) {
                assertTrue(c.xMm >= 0f && c.yMm >= 0f, "negative placement $c")
                assertTrue(c.xMm + c.widthMm <= settings.sheetWidthMm + 0.05f, "off sheet x $c")
                assertTrue(c.yMm + c.heightMm <= settings.sheetHeightMm + 0.05f, "off sheet y $c")
            }
        }
    }

    @Test
    fun manually_dragged_overlaps_are_still_resolved() {
        val cards = listOf(
            card(1, 90f, 60f).copy(xMm = 10f, yMm = 10f, manualPlacement = true),
            card(2, 90f, 60f).copy(xMm = 25f, yMm = 25f, manualPlacement = true),
            card(3, 90f, 60f).copy(xMm = 40f, yMm = 40f, manualPlacement = true),
        )
        val result = SheetArranger.arrange(cards, SheetSettings(), "smart", preserveManual = true)
        for (i in result.cards.indices) for (j in i + 1 until result.cards.size) {
            val a = result.cards[i]; val b = result.cards[j]
            if (a.page == b.page) assertTrue(!overlaps(a, b), "manual overlap remained: $a / $b")
        }
    }

    @Test
    fun arrange_is_deterministic() {
        val cards = listOf(card(1, 90f, 60f), card(2, 88f, 125f), card(3, 100f, 70f))
        val a = SheetArranger.arrange(cards, SheetSettings(), "smart", false)
        val b = SheetArranger.arrange(cards, SheetSettings(), "smart", false)
        assertEquals(a.cards, b.cards)
        assertEquals(a.pages, b.pages)
    }

    @Test
    fun aspect_resize_keeps_the_photo_ratio() {
        val random = Random(77)
        for (i in 0..500) {
            val w = 20f + random.nextFloat() * 300f
            val h = 20f + random.nextFloat() * 300f
            val nw = 20f + random.nextFloat() * 300f
            val nh = 20f + random.nextFloat() * 300f
            val (rw, rh) = SheetArranger.aspectResize(w, h, nw, nh)
            assertTrue(abs((rw / rh) - (w / h)) / (w / h) < 0.01f, "ratio drift $w/$h -> $rw/$rh")
        }
    }

    @Test
    fun cover_crop_always_stays_inside_the_image() {
        val random = Random(99)
        for (i in 0..500) {
            val iw = 1 + random.nextInt(5000)
            val ih = 1 + random.nextInt(5000)
            val bw = 1f + random.nextFloat() * 400f
            val bh = 1f + random.nextFloat() * 400f
            val c = PrintGeometry.cover(iw, ih, bw, bh)
            assertTrue(c.x >= 0f && c.y >= 0f && c.width > 0f && c.height > 0f)
            assertTrue(c.x + c.width <= 1.0001f && c.y + c.height <= 1.0001f, "crop outside image: $c")
        }
    }

    @Test
    fun manual_crop_never_leaves_the_selected_region() {
        val random = Random(4242)
        for (i in 0..500) {
            val iw = 40 + random.nextInt(4000)
            val ih = 40 + random.nextInt(4000)
            val bw = 1f + random.nextFloat() * 200f
            val bh = 1f + random.nextFloat() * 200f
            val l = random.nextFloat() * 0.7f
            val t = random.nextFloat() * 0.7f
            val crop = CropRect(l, t, (l + 0.1f + random.nextFloat() * (0.9f - l)).coerceAtMost(1f), (t + 0.1f + random.nextFloat() * (0.9f - t)).coerceAtMost(1f)).normalized()
            val card = card(1L, bw, bh).copy(crop = crop)
            val c = PrintGeometry.cover(card, iw, ih, bw, bh)
            assertTrue(c.x >= crop.left - 0.0001f && c.y >= crop.top - 0.0001f, "crop escaped top/left: $c $crop")
            assertTrue(c.x + c.width <= crop.right + 0.0001f, "crop escaped right: $c $crop")
            assertTrue(c.y + c.height <= crop.bottom + 0.0001f, "crop escaped bottom: $c $crop")
            assertTrue(c.width > 0f && c.height > 0f)
        }
    }

    @Test
    fun migration_is_a_permutation_of_pages_and_never_enlarges() {
        val random = Random(1234)
        for (trial in 0..30) {
            val pages = 1 + random.nextInt(4)
            val cards = (0 until 20).map { i ->
                card(i.toLong(), 190f, 140f + random.nextInt(30), page = i % pages)
            }
            val migrated = SheetArranger.migrateOversized(cards, SheetSettings())
            assertEquals(cards.map { it.page }.sorted(), migrated.map { it.page }.sorted())
            assertTrue(migrated.all { it.baseWidthMm <= 120f && it.baseHeightMm <= 125f })
            assertEquals(cards.map { it.id }.sorted(), migrated.map { it.id }.sorted())
        }
    }
}
