@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.appprint.studio.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.test.core.app.ApplicationProvider
import com.appprint.studio.core.platform.AndroidPlatform
import com.appprint.studio.ui.AppRoot
import com.appprint.studio.ui.StudioSection
import com.appprint.studio.ui.TabatiViewModel
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * The real regression guard for the Arabic liquid indicator.
 *
 * Previous attempts verified the droplet against a *formula*, and the six possible positions
 * are the same set under both the RTL and the LTR mapping — so a mirrored droplet still
 * "looked right" in the numbers. This test compares the droplet against the **actual bounds of
 * the pressed tab**: if the two ever land on mirror-image cells, it fails.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DropletGeometryTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        AndroidPlatform.set(ApplicationProvider.getApplicationContext())
        com.appprint.studio.core.platform.AppDataStore.clearUiSnapshotCacheForTests()
    }

    /** Restore is async-ish: write twice and run the clock so the state is final. */
    private fun select(vm: TabatiViewModel, section: StudioSection) {
        rule.runOnIdle { vm.setSection(section) }
        rule.mainClock.advanceTimeBy(400)
        rule.runOnIdle { vm.setSection(section) }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
    }

    @Test
    fun droplet_is_centred_on_the_selected_tab_for_every_section() {
        val viewModel = TabatiViewModel()
        rule.setContent { AppRoot(viewModel = viewModel, glassEnabled = false) }
        rule.waitForIdle()

        StudioSection.entries.forEach { section ->
            select(viewModel, section)

            val droplet = rule.onNodeWithTag("nav-droplet", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            val tab = rule.onNodeWithTag("nav-item-${section.name}", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

            val dropletWidth = droplet.right - droplet.left
            val dropletHeight = droplet.bottom - droplet.top
            val dropletCenter = droplet.left + dropletWidth / 2f
            val tabCenter = tab.left + (tab.right - tab.left) / 2f
            val delta = abs((dropletCenter - tabCenter).value)
            assertTrue(
                "droplet is ${delta}dp away from the ${section.name} tab (RTL mirroring?)",
                delta <= 1.5f,
            )
            assertTrue(
                "droplet collapsed for ${section.name}",
                dropletWidth.value > 0f && dropletHeight.value > 0f,
            )
        }
    }

    @Test
    fun the_indicator_covers_the_icon_and_the_caption() {
        // Customer requirement: the liquid indicator must cover the icon **and** the feature
        // name (caliq5 proportions — the indicator IS the whole cell). It must never be a small
        // badge behind the glyph that leaves the caption sitting on bare glass.
        val viewModel = TabatiViewModel()
        rule.setContent { AppRoot(viewModel = viewModel, glassEnabled = false) }
        rule.waitForIdle()

        select(viewModel, StudioSection.PAPER)

        val droplet = rule.onNodeWithTag("nav-droplet", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val tab = rule.onNodeWithTag("nav-item-${StudioSection.PAPER.name}", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val dropletH = (droplet.bottom - droplet.top).value
        val dropletW = (droplet.right - droplet.left).value
        val tabH = (tab.bottom - tab.top).value
        val tabW = (tab.right - tab.left).value

        assertTrue(
            "indicator must cover the caption vertically: ${dropletH}dp of the ${tabH}dp cell",
            dropletH >= tabH - 8f,
        )
        assertTrue(
            "indicator must cover the caption horizontally: ${dropletW}dp of the ${tabW}dp cell",
            dropletW >= tabW - 8f,
        )
        assertTrue(
            "indicator must stay an oval/pill, got ${dropletW}x${dropletH}dp",
            dropletW > 0f && dropletH > 0f,
        )
    }

    @Test
    fun first_section_sits_on_the_physical_right_in_arabic() {
        val viewModel = TabatiViewModel()
        rule.setContent { AppRoot(viewModel = viewModel, glassEnabled = false) }
        rule.waitForIdle()

        select(viewModel, StudioSection.SHEET)

        val first = rule.onNodeWithTag("nav-item-${StudioSection.SHEET.name}", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val last = rule.onNodeWithTag("nav-item-${StudioSection.GUIDE.name}", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Arabic navigation must start on the right: SHEET=${first.left.value} GUIDE=${last.left.value}",
            first.left.value > last.left.value,
        )
    }
}
