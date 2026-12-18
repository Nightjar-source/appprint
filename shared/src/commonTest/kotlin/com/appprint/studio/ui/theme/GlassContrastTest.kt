package com.appprint.studio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Numeric proof for the «white text on a white image» class of bug.
 *
 * The glass body is no longer a constant: it is solved so the scheme's own ink clears WCAG AA
 * (4.5:1) over every backdrop the chrome can float on, including a pure-white and a pure-black
 * photo. These tests fail if anybody lowers the body, raises the sheen or drops the solver.
 */
class GlassContrastTest {

    // Brand light scheme (Theme.kt) — container low + onSurface + onSurfaceVariant.
    private val lightContainer = Color(0xFFECF1ED)
    private val lightInks = listOf(Color(0xFF161D19), Color(0xFF3F4943))

    // Brand dark scheme.
    private val darkContainer = Color(0xFF161D1A)
    private val darkInks = listOf(Color(0xFFDEE4DF), Color(0xFFBFC9C1))

    private val extremes = listOf(Color.White, Color.Black)

    @Test
    fun dark_theme_glass_over_a_white_image_reaches_aa() {
        val alpha = requiredGlassAlpha(darkContainer, darkInks, extremes)
        val composite = glassComposite(darkContainer, Color.White, alpha)
        darkInks.forEach { ink ->
            val ratio = contrastRatio(ink, composite)
            assertTrue(ratio >= 4.5f, "dark ink on white photo = $ratio:1 (alpha=$alpha)")
        }
    }

    @Test
    fun light_theme_glass_over_a_black_image_reaches_aa() {
        val alpha = requiredGlassAlpha(lightContainer, lightInks, extremes)
        val composite = glassComposite(lightContainer, Color.Black, alpha)
        lightInks.forEach { ink ->
            val ratio = contrastRatio(ink, composite)
            assertTrue(ratio >= 4.5f, "light ink on black photo = $ratio:1 (alpha=$alpha)")
        }
    }

    @Test
    fun the_body_is_derived_from_the_backdrop_not_hard_coded() {
        // Light glass stays translucent over a white sheet but must darken over a black photo;
        // the dark scheme does the opposite. If somebody hard-codes 0.58/0.82 again, this fails.
        assertTrue(requiredGlassAlpha(lightContainer, lightInks, listOf(Color.White)) < 0.60f)
        assertTrue(requiredGlassAlpha(lightContainer, lightInks, listOf(Color.Black)) > 0.70f)
        assertTrue(requiredGlassAlpha(darkContainer, darkInks, listOf(Color.White)) > 0.80f)
        assertTrue(requiredGlassAlpha(darkContainer, darkInks, listOf(Color.Black)) < 0.60f)
    }

    @Test
    fun settings_glass_is_permanently_transparent_by_at_least_five_percent_and_keeps_aa() {
        // 2.1.126 (customer): «جعل الشفافية دائمة مع وضوح بنسبة 5 % على الأقل حتى تكون
        // زجاجية» — the settings body must NEVER exceed `1 - 5 %` opacity, on any frame, in
        // either mode. A constant value (no scroll/state input) makes the transparency
        // permanent by construction; these assertions pin the number and still prove the ink
        // clears WCAG AA through the solver at floor == ceiling.
        assertTrue(
            PanelBodyAlpha <= 1f - PanelMinimumTransparency + 0.0001f,
            "settings body alpha=$PanelBodyAlpha is more opaque than the 5 % minimum " +
                "transparency allows (max ${1f - PanelMinimumTransparency})",
        )
        assertTrue(
            PanelBodyAlpha >= 0.90f,
            "settings body alpha=$PanelBodyAlpha lost its near-opaque legibility",
        )
        assertEquals(0.95f, PanelBodyAlpha, 0.0001f)
        listOf(lightContainer to lightInks, darkContainer to darkInks).forEach { (container, inks) ->
            val alpha = requiredGlassAlpha(
                container,
                inks,
                extremes,
                floor = PanelBodyAlpha,
                ceiling = PanelBodyAlpha,
            )
            assertTrue(
                kotlin.math.abs(alpha - PanelBodyAlpha) < 0.001f,
                "settings body must be PanelBodyAlpha=$PanelBodyAlpha (got $alpha)",
            )
            assertTrue(
                1f - alpha >= PanelMinimumTransparency - 0.0001f,
                "settings body transparency ${1f - alpha} fell under the 5 % minimum",
            )
            extremes.forEach { backdrop ->
                val body = glassComposite(container, backdrop, alpha)
                inks.forEach { ink ->
                    assertTrue(
                        contrastRatio(ink, body) >= 4.5f,
                        "ink on the 95 % settings body over $backdrop is under AA (alpha=$alpha)",
                    )
                }
            }
        }
    }

    @Test
    fun chrome_glass_stays_frosted_and_keeps_aa() {
        // The floating chrome (pill / rail / top bar) keeps its translucent ceiling so the
        // 95 dp blur remains visible behind it — separate from the 95 % settings window body.
        listOf(lightContainer to lightInks, darkContainer to darkInks).forEach { (container, inks) ->
            val alpha = requiredGlassAlpha(container, inks, extremes, floor = 0.62f)
            assertTrue(
                alpha <= GlassBodyCeiling + 0.001f,
                "chrome body must not exceed frosted ceiling ${GlassBodyCeiling} (got $alpha)",
            )
            assertTrue(alpha >= 0.62f - 0.001f, "chrome body dropped below floor (got $alpha)")
            extremes.forEach { backdrop ->
                val body = glassComposite(container, backdrop, alpha)
                inks.forEach { ink ->
                    assertTrue(
                        contrastRatio(ink, body) >= 4.5f,
                        "ink on frosted chrome over $backdrop is under AA (alpha=$alpha)",
                    )
                }
            }
        }
    }

    @Test
    fun panel_mode_tint_specializes_each_mode_and_stays_aa() {
        // «لمحة الوضع»: dark mode deepens its glass, light mode lifts it toward porcelain —
        // each mode shows the surface its own ink belongs on, and both stay AA at 95 %.
        assertTrue(
            panelModeTint(darkContainer).relativeLuminance() < darkContainer.relativeLuminance(),
            "dark mode must deepen the settings tint",
        )
        assertTrue(
            panelModeTint(lightContainer).relativeLuminance() > lightContainer.relativeLuminance(),
            "light mode must lift the settings tint",
        )
        listOf(lightContainer to lightInks, darkContainer to darkInks).forEach { (container, inks) ->
            val tinted = panelModeTint(container)
            extremes.forEach { backdrop ->
                val body = glassComposite(tinted, backdrop, PanelBodyAlpha)
                inks.forEach { ink ->
                    assertTrue(
                        contrastRatio(ink, body) >= 4.5f,
                        "mode-tinted settings ink over $backdrop is under AA",
                    )
                }
            }
        }
    }

    @Test
    fun settings_window_is_always_visible_against_the_live_paper() {
        // «خلفية نافذة الإعدادات تختفي بعد ظهورها»: the window was a porcelain slab over a white
        // sheet (light mode) and a charcoal slab over a black canvas (dark mode) — both merged
        // into the page. The tint is now pushed away from the live backdrop until it reads as a
        // window, without flipping its mode.
        val cases = listOf(
            Triple("light over a white sheet", lightContainer, Color.White),
            Triple("light over the light canvas", lightContainer, Color(0xFFD8DFDA)),
            Triple("dark over a white sheet", darkContainer, Color.White),
            Triple("dark over the dark canvas", darkContainer, Color(0xFF070B09)),
            Triple("dark over a black photo", darkContainer, Color.Black),
        )
        cases.forEach { (label, container, backdrop) ->
            val tinted = panelModeTint(container, listOf(backdrop))
            val body = glassComposite(tinted, backdrop, PanelBodyAlpha)
            val separation = contrastRatio(body, backdrop)
            val target = panelSeparationTarget(backdrop)
            assertTrue(
                separation >= target - 0.01f,
                "$label: window body is only $separation:1 from the page (target $target)",
            )
            // …and the mode is preserved (dark stays dark, light stays light).
            assertTrue(
                (tinted.relativeLuminance() < 0.5f) == (container.relativeLuminance() < 0.5f),
                "$label: separation flipped the window's ink mode",
            )
        }
    }

    @Test
    fun settings_ink_follows_the_separated_body() {
        listOf(lightContainer to lightInks, darkContainer to darkInks).forEach { (container, inks) ->
            listOf(Color.White, Color.Black, Color(0xFF070B09), Color(0xFFD8DFDA)).forEach { backdrop ->
                val tinted = panelModeTint(container, listOf(backdrop))
                val body = glassComposite(tinted, backdrop, PanelBodyAlpha)
                inks.forEach { ink ->
                    assertTrue(
                        contrastRatio(ink, body) >= 4.5f,
                        "separated settings body over $backdrop broke AA for $ink",
                    )
                }
            }
        }
    }

    @Test
    fun solver_never_needs_more_than_its_ceiling() {
        listOf(lightContainer to lightInks, darkContainer to darkInks).forEach { (container, inks) ->
            val alpha = requiredGlassAlpha(container, inks, extremes, ceiling = 0.92f)
            assertTrue(alpha <= 0.92f, "no body value satisfied AA (alpha=$alpha)")
        }
    }

    @Test
    fun contrasting_text_colour_always_picks_the_better_ink() {
        // `contrastingTextColor` must always return the higher of the two candidates — no
        // luminance threshold, no guessing. The worst possible backdrop is the crossover grey
        // between white and slate (≈4.29:1 at v≈122), which is a property of the two-ink
        // palette, not of the picker.
        for (v in 0..255) {
            val backdrop = Color(v, v, v)
            val ink = contrastingTextColor(backdrop)
            val chosen = contrastRatio(ink, backdrop)
            val best = maxOf(
                contrastRatio(Color.White, backdrop),
                contrastRatio(ContrastSlate, backdrop),
            )
            assertTrue(
                kotlin.math.abs(chosen - best) < 0.001f,
                "grey $v picked $chosen:1 instead of the best $best:1",
            )
            assertTrue(chosen >= 4.29f, "grey $v is only $chosen:1")
        }
    }

    @Test
    fun ink_reaches_aa_outside_the_mid_grey_crossover() {
        // The app never puts ink straight on a flat mid-grey: it sits on a glass body (>=4.5 is
        // guaranteed by `requiredGlassAlpha`) or on the 75 % black badge plate. Away from the
        // crossover both inks clear AA.
        listOf(0, 40, 80, 96, 160, 200, 255).forEach { v ->
            val backdrop = Color(v, v, v)
            val ratio = contrastRatio(contrastingTextColor(backdrop), backdrop)
            assertTrue(ratio >= 4.5f, "grey $v -> $ratio:1")
        }
    }

    @Test
    fun requiredInkAlpha_returns_the_quietest_fade_that_still_clears_AA() {
        val cases = listOf(
            // ImportMenuSheet first row: onPrimary on primary, light + dark schemes.
            Color.White to Color(0xFF006C47),
            Color(0xFF003823) to Color(0xFF70DBA7),
            // secondary-container rows.
            Color(0xFF0A1F15) to Color(0xFFCFE9D8),
            Color(0xFFCFE9D8) to Color(0xFF354B3F),
        )
        cases.forEach { (ink, background) ->
            val alpha = requiredInkAlpha(ink, background)
            val effectiveInk = ink.copy(alpha = alpha).compositeOver(background)
            val ratio = contrastRatio(effectiveInk, background)
            assertTrue(
                ratio >= 4.5f - 0.001f,
                "solved alpha=$alpha still only $ratio:1  (ink=$ink background=$background)",
            )
            if (alpha > 0.5f) {
                val weaker = ink.copy(alpha = alpha - 0.01f).compositeOver(background)
                assertTrue(
                    contrastRatio(weaker, background) < 4.5f,
                    "alpha=${alpha - 0.01f} would also pass — solver did not pick the minimum",
                )
            }
        }
    }

    @Test
    fun requiredInkAlpha_respects_floor_and_returns_opaque_when_nothing_passes() {
        val ink = Color.White
        val background = Color(0xFF006C47)
        assertTrue(requiredInkAlpha(ink, background, floor = 0.7f) >= 0.7f)
        assertTrue(requiredInkAlpha(Color.White, Color.White) == 1f)
        // The previously shipped magic 75 % fails on the primary row in both schemes.
        val oldLight = ink.copy(alpha = 0.75f).compositeOver(background)
        assertTrue(contrastRatio(oldLight, background) < 4.5f, "old value would not have failed")
        val oldDark = Color(0xFF003823).copy(alpha = 0.75f).compositeOver(Color(0xFF70DBA7))
        assertTrue(contrastRatio(oldDark, Color(0xFF70DBA7)) < 4.5f, "old value would not have failed (dark)")
    }

    @Test
    fun badges_over_a_photo_pick_a_readable_ink() {
        // ImportMenuSheet size badge: 75 % black plate over an arbitrary photo.
        val plate = Color.Black.copy(alpha = 0.75f)
        listOf(Color.White, Color.Black, Color(0xFF808080)).forEach { photo ->
            val ink = contrastInkOver(plate, photo)
            val composite = plate.compositeOver(photo)
            val ratio = contrastRatio(ink, composite)
            assertTrue(ratio >= 4.5f, "badge ink over $photo = $ratio:1")
        }
    }
}