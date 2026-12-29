package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/**
 * Centralized Motion System implementing the LottieFiles Motion Design Skill:
 * - Three Pillars: clear functional intent (WHY), GPU-only transform/alpha/draw properties (WHAT),
 *   theme-aligned personality archetypes (HOW).
 * - Asymmetric Timing: entrances are ~35–45% longer than exits so users absorb incoming hierarchy
 *   while dismissals snap away cleanly without dragging.
 * - Easing Discipline: ExpoOut Decelerate for entrances/settling, EaseIn Accelerate for exits;
 *   linear curves reserved exclusively for infinite continuous shimmer phases.
 */
object AuxioMotion {
    // Core Easing Vocabulary
    val DecelerateExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val AccelerateExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val EmphasizedStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Asymmetric Duration Budgets (ms)
    const val MICRO_ENTER_MS = 150
    const val MICRO_EXIT_MS = 100
    const val STANDARD_ENTER_MS = 320
    const val STANDARD_EXIT_MS = 200
    const val SCREEN_ENTER_MS = 360
    const val SCREEN_EXIT_MS = 220

    // Stagger Budget (kept crisp under 120ms total)
    const val STAGGER_STEP_MS = 32

    fun <T> enterTween(durationMs: Int = STANDARD_ENTER_MS, delayMs: Int = 0) =
        tween<T>(durationMillis = durationMs, delayMillis = delayMs, easing = DecelerateExpo)

    fun <T> exitTween(durationMs: Int = STANDARD_EXIT_MS) =
        tween<T>(durationMillis = durationMs, easing = AccelerateExit)

    fun energeticSpring() =
        spring<Float>(dampingRatio = 0.62f, stiffness = 340f)

    fun smoothSpring() =
        spring<Float>(dampingRatio = 0.78f, stiffness = 290f)

    fun precisionSpring() =
        spring<Float>(dampingRatio = 0.86f, stiffness = 320f)

    fun screenSlideSpring(style: AppVisualStyle) =
        when (style) {
            AppVisualStyle.NOTHING_OS -> spring<IntOffset>(dampingRatio = 0.86f, stiffness = 360f)
            AppVisualStyle.BLUR_THEME -> spring<IntOffset>(dampingRatio = 0.88f, stiffness = 300f)
            AppVisualStyle.LIQUID_GLASS -> spring<IntOffset>(dampingRatio = 0.80f, stiffness = 330f)
            AppVisualStyle.MATERIAL3 -> spring<IntOffset>(dampingRatio = 0.84f, stiffness = 310f)
            AppVisualStyle.INKLET -> spring<IntOffset>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        }
}
