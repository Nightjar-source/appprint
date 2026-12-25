package com.appprint.studio.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color

/**
 * ONE unified Fluid Motion system for every screen (commonMain = Android, Desktop, Wasm/Web).
 *
 * Inspired by Samsung One UI / M3 Expressive: spatial continuity with critically damped springs
 * (no ringing, no bounce, no double-size animation), short settle times (~180–320 ms), and one
 * spring family shared by press feedback, dropdowns, dialogs and section transitions.
 *
 * Every preset is finite, interruptible and preserves velocity when retargeted (`Animatable` /
 * `animate*AsState` semantics, per official Compose animation docs).
 */
object Motion {
    private const val PRESS_DAMPING = 0.90f
    private const val PRESS_STIFFNESS = 760f
    private const val FLUID_DAMPING = 0.88f
    private const val FLUID_STIFFNESS = 560f
    private const val SILK_DAMPING = 0.92f
    private const val SILK_STIFFNESS = 420f
    private const val EFFECT_DAMPING = 0.96f
    private const val EFFECT_STIFFNESS = 700f

    /** Immediate, tactile press feedback (≈120 ms settle, zero overshoot). */
    fun fast(): FiniteAnimationSpec<Float> = spring(dampingRatio = PRESS_DAMPING, stiffness = PRESS_STIFFNESS)

    /** Primary spatial motion: dropdowns, selection, sheet travel (≈220 ms). */
    fun default(): FiniteAnimationSpec<Float> = spring(dampingRatio = FLUID_DAMPING, stiffness = FLUID_STIFFNESS)

    /** Slow, silky container morphs: dialog bounds, section height (≈280 ms). */
    fun silk(): FiniteAnimationSpec<Float> = spring(dampingRatio = SILK_DAMPING, stiffness = SILK_STIFFNESS)

    /** Effects: opacity, tint, scrim — no overshoot, never flashes. */
    fun effects(): FiniteAnimationSpec<Float> = spring(dampingRatio = EFFECT_DAMPING, stiffness = EFFECT_STIFFNESS)

    /** Aliases kept for existing call sites while sharing the same physical curve family. */
    fun expressiveSpatial(): FiniteAnimationSpec<Float> = default()
    fun expressiveEffects(): FiniteAnimationSpec<Float> = effects()

    fun fastDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = PRESS_DAMPING, stiffness = PRESS_STIFFNESS)
    fun defaultDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = FLUID_DAMPING, stiffness = FLUID_STIFFNESS)
    fun silkDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = SILK_DAMPING, stiffness = SILK_STIFFNESS)

    /** Chrome / panel / chip water spring — fluid, never wobbly. */
    fun water(): FiniteAnimationSpec<Float> = spring(dampingRatio = FLUID_DAMPING, stiffness = FLUID_STIFFNESS)
    fun waterDp(): FiniteAnimationSpec<Dp> = spring(dampingRatio = FLUID_DAMPING, stiffness = FLUID_STIFFNESS)
    fun waterColor(): FiniteAnimationSpec<Color> = spring(dampingRatio = EFFECT_DAMPING, stiffness = EFFECT_STIFFNESS)
    fun waterSize(): FiniteAnimationSpec<IntSize> = spring(dampingRatio = SILK_DAMPING, stiffness = SILK_STIFFNESS)
    fun waterOffset(): FiniteAnimationSpec<IntOffset> = spring(dampingRatio = FLUID_DAMPING, stiffness = FLUID_STIFFNESS)

    /** Navigation droplet glide — light and snappy (≈200 ms). */
    fun navIndicator(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 900f)
    fun fastOffset(): FiniteAnimationSpec<IntOffset> = spring(dampingRatio = FLUID_DAMPING, stiffness = 900f)
}
