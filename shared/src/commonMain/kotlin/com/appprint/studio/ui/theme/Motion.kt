package com.appprint.studio.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp

/**
 * Ultra-Fluid Spring engine — design tokens from the approved HTML:
 *   Fast   : cubic-bezier(0.28, 1.38, 0.42, 1)
 *   Default: cubic-bezier(0.20, 1.24, 0.34, 1)
 *   Silk   : cubic-bezier(0.16, 1.12, 0.28, 1)
 *   Effects: cubic-bezier(0.18, 0.00, 0.12, 1.0)
 *
 * Expressive MotionScheme already covers Material components; these presets are
 * for direct manual animations (droplets, sheets, press feedback).
 */
object Motion {
    /** Damping/stiffness pairs closest to the design's cubic-bezier curves. */
    fun fast(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 460f)

    fun default(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 310f)

    fun silk(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.84f, stiffness = 240f)

    /** Effects curve — fast attack, soft settle. */
    fun effects(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.96f, stiffness = 380f)

    /** M3 Expressive spatial spring: playful but controlled (shape/position). */
    fun expressiveSpatial(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 520f)

    /** M3 Expressive effects spring: snappy color/alpha without overshoot. */
    fun expressiveEffects(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.92f, stiffness = 700f)

    fun fastDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.72f, stiffness = 460f)

    fun defaultDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.78f, stiffness = 310f)

    fun silkDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.84f, stiffness = 240f)

    /**
     * Liquid chrome (panels, chips, toast size) — quick and light with a barely-there
     * overshoot so it reads as water settling, never as a heavy slab sliding.
     */
    fun water(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.84f, stiffness = 760f)

    /** Same water spring for Dp-driven geometry (paper preview shift, insets). */
    fun waterDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.84f, stiffness = 760f)

    /** Navigation droplet glide — light and snappy (≈200 ms), not heavy or bouncy. */
    fun navIndicator(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.74f, stiffness = 900f)

    /** Water spring for colour transitions (icon tints in the pill/rail). */
    fun waterColor(): FiniteAnimationSpec<androidx.compose.ui.graphics.Color> =
        spring(dampingRatio = 0.84f, stiffness = 760f)

    /** Water spring for size-driven transitions (toast bubble growing to its text). */
    fun waterSize(): FiniteAnimationSpec<androidx.compose.ui.unit.IntSize> =
        spring(dampingRatio = 0.84f, stiffness = 760f)

    /** Same water spring for offset-based transitions (panels sliding from a screen edge). */
    fun waterOffset(): FiniteAnimationSpec<androidx.compose.ui.unit.IntOffset> =
        spring(dampingRatio = 0.84f, stiffness = 760f)

    /** Quicker offset spring for tab switches inside the settings window. */
    fun fastOffset(): FiniteAnimationSpec<androidx.compose.ui.unit.IntOffset> =
        spring(dampingRatio = 0.78f, stiffness = 900f)
}
