package com.appprint.studio.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.theme.Motion
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowWidthSizeClass

/**
 * «طبعتي» floating-chrome geometry — single source of truth.
 * Top bar floats edge-to-edge with the content scrolling beneath,
 * bottom pill (compact) or floating rail (medium+).
 *
 * Material 3 / Compose sizing:
 *  - small top app bar: 64dp (56dp in short landscape) per Material 3 specs
 *  - compact navigation bar: 56dp (M3 Expressive ShortNavigationBar)
 *  - navigation rail: 80dp wide per Material 3 specs
 */
object Chrome {
    val EdgeInset: Dp = 12.dp
    val NavBarDp: Dp = 56.dp
    val TopBarGapDp: Dp = 6.dp

    /** Adaptive top-bar heights per the design spec (measured off LocalWindowInfo — safe on Robolectric). */
    @Composable
    fun topBarHeight(): Dp {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val info = androidx.compose.ui.platform.LocalWindowInfo.current
        return with(density) {
            val w = info.containerSize.width.toDp()
            val h = info.containerSize.height.toDp()
            when {
                w < 600.dp && h < 480.dp -> 56.dp
                else -> 64.dp
            }
        }
    }

    /** Reserved space above the content so it never hides behind the floating bar. */
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    @Composable
    fun topReserve(): Dp =
        WindowInsets.statusBars
            .union(WindowInsets.captionBar)
            .union(WindowInsets.displayCutout)
            .asPaddingValues()
            .calculateTopPadding() + TopBarGapDp + topBarHeight()

    /** Reserved space below the content so it never hides behind the pill. */
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    @Composable
    fun bottomReserve(): Dp =
        WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .asPaddingValues()
            .calculateBottomPadding() + 22.dp + NavBarDp

    /** Whether the compact (bottom pill) layout is active (design: width < 768.dp). */
    @Composable
    fun isCompact(): Boolean = !railVisible()

    /** Compose-first adaptive device classes (Kotlin Multiplatform): compact / medium /
     *  expanded plus foldable posture. A 600dp landscape phone is medium and gets the rail;
     *  a foldable in tabletop posture is treated as medium+ even while folded narrow. */
    @Composable
    fun adaptiveInfo() = currentWindowAdaptiveInfo()

    /** Whether the side rail is active — medium+, expanded, or a foldable in tabletop posture. */
    @Composable
    fun railVisible(): Boolean {
        val info = currentWindowAdaptiveInfo()
        val width = info.windowSizeClass.windowWidthSizeClass
        return width == WindowWidthSizeClass.MEDIUM ||
            width == WindowWidthSizeClass.EXPANDED ||
            info.windowPosture.isTabletop
    }

    /** Whether the expanded (widest rail / panel) layout is active. */
    @Composable
    fun isExpanded(): Boolean {
        val info = currentWindowAdaptiveInfo()
        return info.windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED
    }

    /** Foldables opened flat (tabletop posture) — used to keep the dual-pane layout. */
    @Composable
    fun isFoldableTabletop(): Boolean = currentWindowAdaptiveInfo().windowPosture.isTabletop

    /** Material 3 navigation rail width (80dp), also used as the adaptive breakpoint inset. */
    fun railWidth(): Dp = 80.dp

    /** Adaptive rail width: standard 80dp, wider 96dp on expanded screens/tablets. */
    @Composable
    fun adaptiveRailWidth(): Dp = if (isExpanded()) 96.dp else railWidth()
}
