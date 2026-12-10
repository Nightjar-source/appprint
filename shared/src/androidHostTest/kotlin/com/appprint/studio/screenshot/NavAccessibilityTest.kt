@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.appprint.studio.screenshot

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.appprint.studio.core.platform.AndroidPlatform
import com.appprint.studio.ui.AppRoot
import com.appprint.studio.ui.StudioSection
import com.appprint.studio.ui.TabatiViewModel
import com.appprint.studio.ui.strings.Str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The navigation must stay usable when the customer is not looking at it the way we do.
 *
 * Two real failures are locked down here:
 *  1. a tab drawn with a plain `clickable` is announced as a button with no state — the current
 *     section is never read out, so a blind user cannot tell where they are;
 *  2. a 200 % system font pushed the 8.5 sp caption out of the 56 dp pill and clipped it
 *     mid-glyph. Above 1.25x the caption is dropped and the icon (with its accessibility label)
 *     carries the tab.
 *
 * The assertions read the semantics config directly (`fetchSemanticsNode`), so they do not
 * depend on which of the compose-test helpers happen to be members and which are extensions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        AndroidPlatform.set(ApplicationProvider.getApplicationContext())
        com.appprint.studio.core.platform.AppDataStore.clearUiSnapshotCacheForTests()
    }

    private fun start(fontScale: Float = 1f): TabatiViewModel {
        val viewModel = TabatiViewModel()
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale = fontScale),
            ) {
                AppRoot(viewModel = viewModel, glassEnabled = false)
            }
        }
        rule.waitForIdle()
        return viewModel
    }

    private fun select(vm: TabatiViewModel, section: StudioSection) {
        rule.runOnIdle { vm.setSection(section) }
        rule.mainClock.advanceTimeBy(400)
        rule.runOnIdle { vm.setSection(section) }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
    }

    private fun node(section: StudioSection) =
        rule.onNodeWithTag("nav-item-${section.name}").fetchSemanticsNode()

    @Test
    fun only_the_current_tab_reports_itself_as_selected() {
        val viewModel = start()
        select(viewModel, StudioSection.BORDERS)

        StudioSection.entries.forEach { section ->
            val selected = node(section).config
                .getOrElseNullable(SemanticsProperties.Selected) { null }
            if (section == StudioSection.BORDERS) {
                assertEquals("${section.name} must be announced as selected", true, selected)
            } else {
                assertEquals("${section.name} must not be announced as selected", false, selected)
            }
        }
    }

    @Test
    fun the_caption_is_visible_at_the_normal_font() {
        start()
        val texts = node(StudioSection.GUIDE).config
            .getOrElseNullable(SemanticsProperties.Text) { null }
            .orEmpty()
            .map { it.text }
        assertEquals(listOf(Str.section_guide), texts)
    }

    @Test
    fun the_caption_is_dropped_instead_of_clipped_at_200_percent_font() {
        start(fontScale = 2f)
        // No caption text left in the tab => nothing can overflow the 56 dp bar.
        // The icon keeps its contentDescription, so the tab stays labelled for TalkBack.
        assertNull(
            "caption must be hidden at 200% font, not clipped",
            node(StudioSection.GUIDE).config
                .getOrElseNullable(SemanticsProperties.Text) { null },
        )
        val description = node(StudioSection.GUIDE).config
            .getOrElseNullable(SemanticsProperties.ContentDescription) { null }
            .orEmpty()
        assertTrue("tab lost its accessibility label", description.contains(Str.section_guide))
    }

    @Test
    fun every_tab_keeps_the_material_minimum_touch_target() {
        start()
        StudioSection.entries.forEach { section ->
            val bounds = rule.onNodeWithTag("nav-item-${section.name}").getUnclippedBoundsInRoot()
            val height = (bounds.bottom - bounds.top).value
            val width = (bounds.right - bounds.left).value
            assertTrue(
                "${section.name} target is ${width}x${height}dp, below the 48dp M3 minimum",
                height >= 47.5f && width >= 47.5f,
            )
        }
    }
}
