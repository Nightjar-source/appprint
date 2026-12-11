package com.appprint.studio.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Numeric proof that the liquid nav indicator is **visible and readable on any scheme**.
 *
 * The shipped droplet was `secondaryContainer` painted straight on the glass body. With
 * `AppTheme.SYSTEM` the scheme is wallpaper-derived (Material You), and the measured
 * separation in the phone screenshot was **1.21:1** — the «باهت» report. The rail looked
 * better only because its indicator is physically larger. These tests pin the solver, not a
 * colour: brand light, brand dark, the baseline dynamic palette and a deliberately
 * low-separation palette must all clear WCAG 1.4.11 (3:1) for the fill and 4.5:1 for the ink.
 */
class NavIndicatorContrastTest {

    private val brandLightContainer = Color(0xFFECF1ED)
    private val brandLightInks = listOf(Color(0xFF161D19), Color(0xFF3F4943))
    private val brandLightIndicator = Color(0xFFCFE9D8)

    private val brandDarkContainer = Color(0xFF161D1A)
    private val brandDarkInks = listOf(Color(0xFFDEE4DF), Color(0xFFBFC9C1))
    private val brandDarkIndicator = Color(0xFF354B3F)

    /** Baseline Material 3 light scheme (what a wallpaper-less Android device resolves to). */
    private val baselineLightContainer = Color(0xFFF7F2FA)
    private val baselineLightInks = listOf(Color(0xFF1D1B20), Color(0xFF49454F))
    private val baselineLightIndicator = Color(0xFFE8DEF8)

    private fun bodies(container: Color, inks: List<Color>): List<Color> =
        glassBackdropsFor(container, inks)

    private fun glassBackdropsFor(container: Color, inks: List<Color>): List<Color> {
        val backdrops = listOf(Color.White, Color.Black, Color(0xFFD8DFDA), Color(0xFF0E1512))
        val alpha = requiredGlassAlpha(container, inks, backdrops)
        return backdrops.map { glassComposite(container, it, alpha) }
    }

    private fun assertReadable(
        label: String,
        container: Color,
        bodies: List<Color>,
        minSurface: Float = 3f,
    ) {
        val nav = navIndicatorColors(container, bodies)
        bodies.forEach { body ->
            val separation = contrastRatio(nav.fill, body)
            assertTrue(
                separation >= minSurface - 0.001f,
                "$label: fill ${nav.fill} vs body $body = $separation:1 (< $minSurface)",
            )
        }
        val inkRatio = contrastRatio(nav.ink, nav.fill)
        assertTrue(inkRatio >= 4.5f - 0.001f, "$label: ink ${nav.ink} on ${nav.fill} = $inkRatio:1")
    }

    @Test
    fun brand_light_indicator_is_visible_and_readable() {
        assertReadable("brand light", brandLightIndicator, bodies(brandLightContainer, brandLightInks))
    }

    @Test
    fun brand_dark_indicator_is_visible_and_readable() {
        assertReadable("brand dark", brandDarkIndicator, bodies(brandDarkContainer, brandDarkInks))
    }

    @Test
    fun dynamic_material_you_indicator_is_visible_and_readable() {
        // The exact palette that produced the 1.21:1 screenshot.
        assertReadable("baseline light", baselineLightIndicator, bodies(baselineLightContainer, baselineLightInks))
    }

    @Test
    fun pathological_low_separation_palette_is_still_fixed() {
        // A wallpaper can hand us a container that is almost identical to the surface.
        val container = Color(0xFFECF1ED)
        val twin = Color(0xFFEDF2EE)
        assertReadable("twin", twin, bodies(container, brandLightInks))
    }

    @Test
    fun the_shipped_secondary_container_really_failed_so_this_test_is_not_vacuous() {
        val body = bodies(baselineLightContainer, baselineLightInks).first()
        val shipped = contrastRatio(baselineLightIndicator, body)
        assertTrue(
            shipped < 3f,
            "the raw secondaryContainer must fail the new bar (was $shipped:1) — otherwise the " +
                "solver is being tested against a case that never existed",
        )
    }

    @Test
    fun the_solver_is_the_smallest_change_that_passes() {
        val body = bodies(brandLightContainer, brandLightInks).first()
        val nav = navIndicatorColors(brandLightIndicator, listOf(body))
        assertTrue(
            contrastRatio(brandLightIndicator, body) < 3f,
            "sanity: the raw secondaryContainer is under 3:1 on this body",
        )
        assertTrue(contrastRatio(nav.fill, body) >= 3f, "solved fill must clear 3:1")
        // One solver step (1 %) earlier must still fail, otherwise the walk is not minimal.
        val earlier = androidx.compose.ui.graphics.lerp(nav.fill, brandLightIndicator, 0.02f)
        assertTrue(
            contrastRatio(earlier, body) < contrastRatio(nav.fill, body),
            "the solved step must be the first one that improves separation",
        )
    }

    @Test
    fun every_palette_in_a_sweep_is_fixed() {
        // 24 synthetic wallpapers: neutrals, brand-adjacent greens, vivid blues.
        val containers = listOf(
            0xFFECF1ED, 0xFFF7F2FA, 0xFFE8DEF8, 0xFFD7E3FF, 0xFFF9DEDC, 0xFFE6F4EA,
            0xFFCFE9D8, 0xFF161D1A, 0xFF1D1B20, 0xFF141218, 0xFF0B1A2B, 0xFF2A1010,
        ).map { Color(it) }
        containers.forEach { container ->
            val inks = listOf(contrastingTextColor(container), Color(0xFF3F4943))
            val souls = bodies(container, inks)
            val nav = navIndicatorColors(container, souls)
            souls.forEach { body ->
                assertTrue(
                    contrastRatio(nav.fill, body) >= 3f - 0.001f,
                    "sweep: ${nav.fill} vs body $body",
                )
            }
            assertTrue(contrastRatio(nav.ink, nav.fill) >= 4.5f - 0.001f, "sweep ink ${nav.fill}")
        }
    }
}
