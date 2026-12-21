package com.novelune.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset

/**
 * Material 3 Expressive motion tokens for Novelune.
 *
 * Spatial motion uses soft, critically/non-bouncily damped springs (damping ≥ 0.9)
 * with a smooth initial burst of speed — responsive to touch yet calm on paper.
 * Emphasized curves are M3's EmphasizedDecelerate / EmphasizedAccelerate /
 * EmphasizedStandard cubic beziers, used for shape morphs, slides and reveals.
 */
object ExpressiveMotion {
    /** M3 Emphasized Decelerate — signature curve for arriving elements & morphs. */
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** M3 Emphasized Accelerate — signature curve for leaving elements. */
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** M3 Emphasized Standard — balance point for state-to-state movement. */
    val EmphasizedStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Gentle spring for geometry & position (never bounces: damping 0.9). */
    fun <T> spatial(damping: Float = 0.9f, stiffness: Float = 380f): SpringSpec<T> =
        spring(dampingRatio = damping.coerceAtLeast(0.9f), stiffness = stiffness)

    /** Snappy spring for press releases, chip morphs and compact controls. */
    fun <T> spatialFast(): SpringSpec<T> = spatial(damping = 0.92f, stiffness = 640f)

    /** Calm, unhurried spring for sheet movement and large morphs (no bounce). */
    fun <T> spatialGentle(): SpringSpec<T> = spatial(damping = 0.94f, stiffness = 320f)

    /** Critically-damped spring for alpha, color and emphasis. */
    fun <T> effects(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 1100f)

    /** IntOffset spring for shared-axis travel between destinations. */
    fun spatialOffset(damping: Float = 0.92f, stiffness: Float = 420f): SpringSpec<IntOffset> =
        spring(dampingRatio = damping.coerceAtLeast(0.9f), stiffness = stiffness)
}
