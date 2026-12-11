@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.appprint.studio.screenshot

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.appprint.studio.core.platform.AndroidPlatform
import com.appprint.studio.ui.StudioSection
import com.appprint.studio.ui.TabatiViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The **same** UI at a large/wide window (1280×800 dp → M3 expanded, side rail instead of the
 * bottom pill). Written so the phone set (`StudioScreenshotTest`, 411 dp) and this one can be
 * compared pixel-for-pixel for the shared chrome — the liquid indicator must look identical in
 * both, which is only provable if both are rendered by CI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WideScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        AndroidPlatform.set(ApplicationProvider.getApplicationContext())
        com.appprint.studio.core.platform.AppDataStore.clearUiSnapshotCacheForTests()
    }

    private fun capture(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val out = File("build/screenshots/wide", "$name.png")
        out.parentFile?.mkdirs()
        out.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun renderStudio(): TabatiViewModel {
        val vm = TabatiViewModel()
        rule.setContent { com.appprint.studio.ui.AppRoot(viewModel = vm, glassEnabled = false) }
        rule.waitForIdle()
        rule.runOnIdle { vm.addSamples() }
        rule.waitForIdle()
        return vm
    }

    private fun goTo(vm: TabatiViewModel, section: StudioSection) {
        rule.runOnIdle { vm.setSection(section) }
        rule.mainClock.advanceTimeBy(700)
        rule.waitForIdle()
        check(vm.state.value.section == section)
    }

    @Test
    fun wide_empty_first_launch() {
        rule.setContent { com.appprint.studio.ui.AppRoot(glassEnabled = false) }
        rule.waitForIdle()
        capture("wide-01-empty-first-launch")
    }

    @Test
    fun wide_paper_panel() {
        val vm = renderStudio()
        goTo(vm, StudioSection.PAPER)
        capture("wide-02-paper-panel")
    }

    @Test
    fun wide_cards_panel() {
        val vm = renderStudio()
        goTo(vm, StudioSection.CARDS)
        capture("wide-03-cards-panel")
    }

    @Test
    fun wide_import_menu() {
        renderStudio()
        rule.onNodeWithTag("nav-add").performClick()
        rule.mainClock.advanceTimeBy(700)
        rule.waitForIdle()
        capture("wide-04-import-menu")
    }
}
