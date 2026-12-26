package com.fiilda.launcher

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import kotlin.math.roundToInt

/**
 * One place for the launcher's hand-tuned motion. The surface swipe uses a gentle, critically
 * damped spring, so the release animation has no fixed duration and is frame-rate independent.
 */

/** How far each surface travels for a complete Home <-> Drawer transition. */
internal const val LauncherSurfaceTravelFraction = 0.35f

/** Finger travel that commits the transition when the release velocity is below the fling. */
internal const val LauncherSurfaceCommitFraction = 0.30f

/** Fling threshold in dp/s. */
internal const val LauncherSurfaceFlingVelocityDpPerSecond = 800f

/** Search button press scale: short and eased, with no spring overshoot. */
internal const val LauncherContextBarPressInMs = 90
internal const val LauncherContextBarPressOutMs = 150

/** Tab highlight and page-dot color/alpha crossfade when the selected surface changes. */
internal const val LauncherContextBarSelectMs = 260

/** iOS-style tab pill: one highlight glides between the Home and Apps tabs. */
internal val LauncherContextBarPillAnimationSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/** Search field disclosure: enters a little slower than it leaves. */
internal const val LauncherSearchFieldEnterMs = 320
internal const val LauncherSearchFieldExitMs = 240

internal val LauncherSurfaceSnapAnimationSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/** Release momentum is damped so a fast fling glides into place instead of overshooting. */
internal const val LauncherSurfaceReleaseVelocityScale = 0.2f

internal fun launcherSurfaceTravelDistance(viewportWidthPx: Int): Int =
    (viewportWidthPx.coerceAtLeast(0) * LauncherSurfaceTravelFraction).roundToInt()

/** Finger-following offset for the floating bar's draggable pill, clamped to the tab strip. */
internal fun launcherContextBarPillDragOffset(
    startOffsetPx: Float,
    dragXPx: Float,
    stepPx: Float,
    lastIndex: Int,
): Float = (startOffsetPx + dragXPx).coerceIn(0f, stepPx * lastIndex.coerceAtLeast(0))

/** Snaps the released pill to the nearest tab; [offsetPx] is the pill's left edge. */
internal fun launcherContextBarPillTargetIndex(
    offsetPx: Float,
    stepPx: Float,
    lastIndex: Int,
): Int = if (stepPx <= 0f) {
    0
} else {
    (offsetPx / stepPx).roundToInt().coerceIn(0, lastIndex.coerceAtLeast(0))
}

/** The release animation is an absolute slide distance; the finger delta is applied 1:1. */
internal fun launcherSurfaceSlideForDrag(
    startSlidePx: Float,
    dragXPx: Float,
    travelDistancePx: Float,
): Float = (startSlidePx - dragXPx).coerceIn(0f, travelDistancePx)

/** Visual position that corresponds to [LauncherSurfaceCommitFraction] of the viewport width. */
internal fun launcherSurfaceCommitDistancePx(travelDistancePx: Float): Float =
    travelDistancePx * (LauncherSurfaceCommitFraction / LauncherSurfaceTravelFraction)

/**
 * Picks the page a released surface drag settles on. A fling in either direction wins; otherwise
 * the drag must pass the commit distance. [velocityXPxPerSecond] is the finger velocity, where
 * positive is right: opening the drawer moves the surfaces left.
 */
internal fun launcherSurfacePageForRelease(
    startPage: LauncherPage,
    slidePx: Float,
    travelDistancePx: Float,
    velocityXPxPerSecond: Float,
    flingVelocityPxPerSecond: Float,
): LauncherPage {
    if (travelDistancePx <= 0f) return startPage
    val commitDistance = launcherSurfaceCommitDistancePx(travelDistancePx)
    val flingToDrawer = velocityXPxPerSecond <= -flingVelocityPxPerSecond
    val flingToHome = velocityXPxPerSecond >= flingVelocityPxPerSecond
    return when (startPage) {
        LauncherPage.HOME ->
            if (flingToDrawer || slidePx >= commitDistance) LauncherPage.DRAWER else LauncherPage.HOME
        LauncherPage.DRAWER ->
            if (flingToHome || slidePx <= travelDistancePx - commitDistance) LauncherPage.HOME else LauncherPage.DRAWER
    }
}
