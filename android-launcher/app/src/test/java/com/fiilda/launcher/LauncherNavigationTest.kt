package com.fiilda.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherNavigationTest {
    @Test
    fun wideGlassRevealKeepsFadeAndScaleWithoutFullScreenBlur() {
        for (page in LauncherPage.entries) {
            for (layer in LauncherPage.entries) {
                val glass = launcherSurfaceLayerVisualTarget(
                    visiblePage = page,
                    layer = layer,
                    posture = Posture.INNER_LANDSCAPE,
                    viewportWidthPx = 2152,
                    transparentBackground = true,
                )
                val opaque = launcherSurfaceLayerVisualTarget(
                    visiblePage = page,
                    layer = layer,
                    posture = Posture.INNER_LANDSCAPE,
                    viewportWidthPx = 2152,
                )
                assertEquals(opaque.offsetPx, glass.offsetPx)
                assertEquals(opaque.alpha, glass.alpha, 0f)
                assertEquals(opaque.scale, glass.scale, 0f)
                assertEquals(0f, glass.blurRadiusDp, 0f)
                assertEquals(if (page == layer) 0f else 18f, opaque.blurRadiusDp, 0f)
            }
        }
    }

    @Test
    fun failedCanonicalMigrationRemainsRetryableUntilCommitted() {
        assertEquals(
            false,
            launcherStateLoadCompletedAfterMigration(
                needsCanonicalMigration = true,
                migrationCommitted = false,
            ),
        )
        assertTrue(
            launcherStateLoadCompletedAfterMigration(
                needsCanonicalMigration = true,
                migrationCommitted = true,
            ),
        )
        assertTrue(
            launcherStateLoadCompletedAfterMigration(
                needsCanonicalMigration = false,
                migrationCommitted = false,
            ),
        )
    }

    @Test
    fun postureClassifierUsesWholeWindowDimensionsAndStableBoundaries() {
        assertEquals(
            Posture.COVER,
            launcherPostureForWindow(widthDp = 599, heightDp = 900),
        )
        assertEquals(
            Posture.INNER_PORTRAIT,
            launcherPostureForWindow(widthDp = 600, heightDp = 900),
        )
        assertEquals(
            Posture.INNER_PORTRAIT,
            launcherPostureForWindow(widthDp = 852, heightDp = 883),
        )
        assertEquals(
            Posture.INNER_LANDSCAPE,
            launcherPostureForWindow(widthDp = 883, heightDp = 852),
        )
        assertEquals(
            Posture.INNER_PORTRAIT,
            launcherPostureForWindow(widthDp = 852, heightDp = 852),
        )
    }

    @Test
    fun pageTokensRoundTripAndRejectUnknownValuesSafely() {
        assertEquals(
            LauncherPage.HOME,
            launcherPageFromToken(launcherPageToken(LauncherPage.HOME)),
        )
        assertEquals(
            LauncherPage.DRAWER,
            launcherPageFromToken(launcherPageToken(LauncherPage.DRAWER)),
        )
        assertEquals(LauncherPage.HOME, launcherPageFromToken(null))
        assertEquals(LauncherPage.HOME, launcherPageFromToken("old-ordinal-99"))
    }

    @Test
    fun destinationFollowsHomePageAndSurface() {
        assertEquals(
            LauncherDestination.HOME,
            launcherDestinationFor(LauncherPage.HOME, selectedHomePage = 0),
        )
        assertEquals(
            LauncherDestination.HOME,
            launcherDestinationFor(LauncherPage.HOME, selectedHomePage = 1),
        )
        assertEquals(
            LauncherDestination.HOME,
            launcherDestinationFor(LauncherPage.HOME, selectedHomePage = 99),
        )
        assertEquals(
            LauncherDestination.DRAWER,
            launcherDestinationFor(LauncherPage.DRAWER, selectedHomePage = 0),
        )
    }

    @Test
    fun repeatedAppsTabTapResetsOnlyAnAlreadyActiveDrawer() {
        assertTrue(
            shouldResetDrawerOnExplicitTabTap(
                currentDestination = LauncherDestination.DRAWER,
                destination = LauncherDestination.DRAWER,
                explicitTabTap = true,
            ),
        )
        assertTrue(
            !shouldResetDrawerOnExplicitTabTap(
                currentDestination = LauncherDestination.HOME,
                destination = LauncherDestination.DRAWER,
                explicitTabTap = true,
            ),
        )
        assertTrue(
            !shouldResetDrawerOnExplicitTabTap(
                currentDestination = LauncherDestination.DRAWER,
                destination = LauncherDestination.DRAWER,
                explicitTabTap = false,
            ),
        )
    }

    @Test
    fun appsTabAccessibilityExplainsTheActiveResetAction() {
        assertEquals(
            "検索をクリアしてアプリ一覧の先頭へ戻る",
            launcherDrawerTabActionLabel(active = true),
        )
        assertEquals(
            "アプリ一覧を表示",
            launcherDrawerTabActionLabel(active = false),
        )
        assertEquals(
            "選択中。タップで検索をクリアしてアプリ一覧の先頭へ戻る",
            launcherDrawerTabStateDescription(active = true),
        )
        assertEquals("", launcherDrawerTabStateDescription(active = false))
    }

    @Test
    fun searchButtonAccessibilityExplainsOpenAndClose() {
        assertEquals("アプリ・Web・端末内を検索", launcherSearchButtonActionLabel(active = false))
        assertEquals("検索を閉じる", launcherSearchButtonActionLabel(active = true))
        assertEquals("検索欄を表示中", launcherSearchButtonStateDescription(active = true))
        assertEquals("", launcherSearchButtonStateDescription(active = false))
    }

    @Test
    fun drawerSearchFieldAppearsOnlyOnRequestWhileTheBarIsShown() {
        assertFalse(drawerSearchFieldVisible(navigationVisible = true, searchOpen = false, query = ""))
        assertTrue(drawerSearchFieldVisible(navigationVisible = true, searchOpen = true, query = ""))
        // Typed text keeps the field, so it cannot hide a query the user can no longer clear.
        assertTrue(drawerSearchFieldVisible(navigationVisible = true, searchOpen = false, query = "map"))
        // The inner landscape canvas has no bar and therefore no search button.
        assertTrue(drawerSearchFieldVisible(navigationVisible = false, searchOpen = false, query = ""))
    }

    @Test
    fun dualPaneDestinationKeepsHomeActiveForEitherStoredPage() {
        assertEquals(
            LauncherDestination.HOME,
            launcherDestinationFor(
                page = LauncherPage.HOME,
                selectedHomePage = 0,
                presentation = LauncherHomePresentation.DUAL_PANE,
            ),
        )
        assertEquals(
            LauncherDestination.HOME,
            launcherDestinationFor(
                page = LauncherPage.HOME,
                selectedHomePage = 1,
                presentation = LauncherHomePresentation.DUAL_PANE,
            ),
        )
        assertEquals(
            LauncherDestination.DRAWER,
            launcherDestinationFor(
                page = LauncherPage.DRAWER,
                selectedHomePage = 1,
                presentation = LauncherHomePresentation.DUAL_PANE,
            ),
        )
    }

    @Test
    fun contextDestinationsConsolidateHomeTabsInBothPresentations() {
        assertEquals(
            listOf(
                LauncherDestination.HOME,
                LauncherDestination.DRAWER,
            ),
            launcherContextDestinations(LauncherHomePresentation.PAGER),
        )
        assertEquals(
            listOf(LauncherDestination.HOME, LauncherDestination.DRAWER),
            launcherContextDestinations(LauncherHomePresentation.DUAL_PANE),
        )
    }

    @Test
    fun consolidatedHomeDestinationRoutesToHomeWithoutChangingTargetPage() {
        assertEquals(LauncherPage.HOME, LauncherDestination.HOME.page)
        assertEquals(null, LauncherDestination.HOME.homePage)
    }

    @Test
    fun homeDestinationAlwaysReturnsConsolidatedHome() {
        assertEquals(LauncherDestination.HOME, launcherHomeDestination(-1))
        assertEquals(LauncherDestination.HOME, launcherHomeDestination(0))
        assertEquals(LauncherDestination.HOME, launcherHomeDestination(1))
        assertEquals(LauncherDestination.HOME, launcherHomeDestination(99))
    }

    @Test
    fun explicitHomeTapTogglesPagerPageAndClampsMalformedState() {
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 0,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
            ),
        )
        assertEquals(
            0,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 1,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
            ),
        )
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = -1,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
            ),
        )
        assertEquals(
            0,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 99,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
            ),
        )
    }

    @Test
    fun explicitHomeTapFromDrawerPreservesSelectedPagerPage() {
        assertEquals(
            0,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 0,
                currentDestination = LauncherDestination.DRAWER,
                presentation = LauncherHomePresentation.PAGER,
                explicitHomeTap = true,
            ),
        )
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 1,
                currentDestination = LauncherDestination.DRAWER,
                presentation = LauncherHomePresentation.PAGER,
                explicitHomeTap = true,
            ),
        )
    }

    @Test
    fun nonExplicitHomeNavigationPreservesSelectedPagerPage() {
        assertEquals(
            0,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 0,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
                explicitHomeTap = false,
            ),
        )
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 1,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.PAGER,
                explicitHomeTap = false,
            ),
        )
    }

    @Test
    fun sequentialExplicitHomeTapsTogglePagerPageBackAndForth() {
        val afterFirstTap = launcherHomePageAfterExplicitTap(
            selectedHomePage = 0,
            currentDestination = LauncherDestination.HOME,
            presentation = LauncherHomePresentation.PAGER,
            explicitHomeTap = true,
        )
        val afterSecondTap = launcherHomePageAfterExplicitTap(
            selectedHomePage = afterFirstTap,
            currentDestination = LauncherDestination.HOME,
            presentation = LauncherHomePresentation.PAGER,
            explicitHomeTap = true,
        )

        assertEquals(1, afterFirstTap)
        assertEquals(0, afterSecondTap)
    }

    @Test
    fun explicitHomeTapDoesNotChangeSelectedPageInStartCanvas() {
        assertEquals(
            0,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 0,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.START_CANVAS,
            ),
        )
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 1,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.START_CANVAS,
            ),
        )
        assertEquals(
            1,
            launcherHomePageAfterExplicitTap(
                selectedHomePage = 99,
                currentDestination = LauncherDestination.HOME,
                presentation = LauncherHomePresentation.START_CANVAS,
            ),
        )
    }

    @Test
    fun homeTabAccessibilityDescribesTheActivePagerSurfaceAndToggleTarget() {
        assertEquals(
            LauncherHomeTabAccessibility(
                contentDescription = "ホーム1表示中",
                stateDescription = "ホーム1表示中。タップでホーム2へ切り替え",
                actionLabel = "ホーム2へ切り替え",
            ),
            launcherHomeTabAccessibility(
                presentation = LauncherHomePresentation.PAGER,
                destination = LauncherDestination.HOME,
                selectedHomePage = 0,
            ),
        )
        assertEquals(
            LauncherHomeTabAccessibility(
                contentDescription = "ホーム。アプリ一覧を表示中",
                stateDescription = "アプリ一覧を表示中。タップでホーム1へ戻る",
                actionLabel = "ホーム1へ戻る",
            ),
            launcherHomeTabAccessibility(
                presentation = LauncherHomePresentation.PAGER,
                destination = LauncherDestination.DRAWER,
                selectedHomePage = 0,
            ),
        )
        assertEquals(
            LauncherHomeTabAccessibility(
                contentDescription = "ホーム。検索を表示中",
                stateDescription = "検索を表示中。タップで検索を閉じる",
                actionLabel = "検索を閉じる",
            ),
            launcherHomeTabAccessibility(
                presentation = LauncherHomePresentation.PAGER,
                destination = LauncherDestination.HOME,
                selectedHomePage = 0,
                searchOpen = true,
            ),
        )
    }

    @Test
    fun homeTabAccessibilityKeepsStartCanvasCopyStable() {
        assertEquals(
            LauncherHomeTabAccessibility(
                contentDescription = "ホーム。横スクロールのStartキャンバス",
                stateDescription = "ホームタイルを横スクロール",
                actionLabel = "ホームタイルを横スクロール",
            ),
            launcherHomeTabAccessibility(
                presentation = LauncherHomePresentation.START_CANVAS,
                destination = LauncherDestination.DRAWER,
                selectedHomePage = 1,
            ),
        )
    }

    @Test
    fun stableSurfaceLayerOffsetUsesTheFullViewportWidthContract() {
        assertEquals(
            0,
            launcherSurfaceLayerTargetOffset(
                visiblePage = LauncherPage.HOME,
                layer = LauncherPage.HOME,
                viewportWidthPx = 400,
            ),
        )
        assertEquals(
            140,
            launcherSurfaceLayerTargetOffset(
                visiblePage = LauncherPage.HOME,
                layer = LauncherPage.DRAWER,
                viewportWidthPx = 400,
            ),
        )
        assertEquals(
            -140,
            launcherSurfaceLayerTargetOffset(
                visiblePage = LauncherPage.DRAWER,
                layer = LauncherPage.HOME,
                viewportWidthPx = 400,
            ),
        )
    }

    @Test
    fun centeredSurfaceRevealIsLimitedToTheInnerLandscapeCanvas() {
        listOf(Posture.COVER, Posture.INNER_PORTRAIT).forEach { posture ->
            assertEquals(
                LauncherSurfaceLayerVisualTarget(
                    offsetPx = 140,
                    alpha = 1f,
                    scale = 1f,
                    blurRadiusDp = 0f,
                ),
                launcherSurfaceLayerVisualTarget(
                    visiblePage = LauncherPage.HOME,
                    layer = LauncherPage.DRAWER,
                    posture = posture,
                    viewportWidthPx = 400,
                ),
            )
        }

        assertEquals(
            LauncherSurfaceLayerVisualTarget(
                offsetPx = 0,
                alpha = 1f,
                scale = 1f,
                blurRadiusDp = 0f,
            ),
            launcherSurfaceLayerVisualTarget(
                visiblePage = LauncherPage.DRAWER,
                layer = LauncherPage.DRAWER,
                posture = Posture.INNER_LANDSCAPE,
                viewportWidthPx = 400,
            ),
        )
        assertEquals(
            LauncherSurfaceLayerVisualTarget(
                offsetPx = 0,
                alpha = 0f,
                scale = 0.96f,
                blurRadiusDp = 18f,
            ),
            launcherSurfaceLayerVisualTarget(
                visiblePage = LauncherPage.HOME,
                layer = LauncherPage.DRAWER,
                posture = Posture.INNER_LANDSCAPE,
                viewportWidthPx = 400,
            ),
        )
    }

    @Test
    fun transparentNarrowSurfaceHidesOnlyTheInactiveLayer() {
        assertEquals(
            LauncherSurfaceLayerVisualTarget(
                offsetPx = 140,
                alpha = 0f,
                scale = 1f,
                blurRadiusDp = 0f,
            ),
            launcherSurfaceLayerVisualTarget(
                visiblePage = LauncherPage.HOME,
                layer = LauncherPage.DRAWER,
                posture = Posture.INNER_PORTRAIT,
                viewportWidthPx = 400,
                transparentBackground = true,
            ),
        )
        assertEquals(
            LauncherSurfaceLayerVisualTarget(
                offsetPx = 0,
                alpha = 1f,
                scale = 1f,
                blurRadiusDp = 0f,
            ),
            launcherSurfaceLayerVisualTarget(
                visiblePage = LauncherPage.HOME,
                layer = LauncherPage.HOME,
                posture = Posture.COVER,
                viewportWidthPx = 400,
                transparentBackground = true,
            ),
        )
    }

    @Test
    fun wideHeaderAlwaysTargetsTheOtherSurface() {
        assertEquals(LauncherDestination.DRAWER, wideHeaderTargetDestination(LauncherPage.HOME))
        assertEquals(LauncherDestination.HOME, wideHeaderTargetDestination(LauncherPage.DRAWER))
    }

    @Test
    fun postureTransitionMapsDrawerAndHomeAcrossTheTwoSurfaceModels() {
        assertEquals(
            LauncherPostureTransition(
                page = LauncherPage.DRAWER,
                wideAnchor = LauncherDestination.DRAWER,
                selectedHomePage = 1,
            ),
            mapLauncherPostureTransition(
                from = LauncherHomePresentation.PAGER,
                to = LauncherHomePresentation.START_CANVAS,
                page = LauncherPage.DRAWER,
                wideAnchor = LauncherDestination.HOME,
                selectedHomePage = 1,
            ),
        )
        assertEquals(
            LauncherPostureTransition(
                page = LauncherPage.DRAWER,
                wideAnchor = LauncherDestination.DRAWER,
                selectedHomePage = 0,
            ),
            mapLauncherPostureTransition(
                from = LauncherHomePresentation.START_CANVAS,
                to = LauncherHomePresentation.PAGER,
                page = LauncherPage.HOME,
                wideAnchor = LauncherDestination.DRAWER,
                selectedHomePage = 0,
            ),
        )
        assertEquals(
            LauncherPostureTransition(
                page = LauncherPage.HOME,
                wideAnchor = LauncherDestination.HOME,
                selectedHomePage = 1,
            ),
            mapLauncherPostureTransition(
                from = LauncherHomePresentation.START_CANVAS,
                to = LauncherHomePresentation.PAGER,
                page = LauncherPage.HOME,
                wideAnchor = LauncherDestination.HOME,
                selectedHomePage = 0,
                wideHomeOwnerPage = 1,
            ),
        )
    }

    @Test
    fun surfaceDragFollowsTheFingerAndClampsAtBothEnds() {
        val travel = launcherSurfaceTravelDistance(400).toFloat()
        assertEquals(140f, travel, 0f)
        assertEquals(0f, launcherSurfaceSlideForDrag(0f, 80f, travel), 0f)
        assertEquals(60f, launcherSurfaceSlideForDrag(0f, -60f, travel), 0f)
        assertEquals(travel, launcherSurfaceSlideForDrag(0f, -900f, travel), 0f)
        assertEquals(70f, launcherSurfaceSlideForDrag(travel, 70f, travel), 0f)
        assertEquals(0f, launcherSurfaceSlideForDrag(travel, 900f, travel), 0f)
    }

    @Test
    fun surfaceReleaseUsesDistanceOrFlingAndSnapsBackOtherwise() {
        val travel = launcherSurfaceTravelDistance(400).toFloat()
        val commitDistance = launcherSurfaceCommitDistancePx(travel)
        // 30% of the 400 px viewport; the surface itself travels 35% of it.
        assertEquals(120f, commitDistance, 0.01f)
        assertEquals(
            LauncherPage.DRAWER,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.HOME,
                slidePx = commitDistance,
                travelDistancePx = travel,
                velocityXPxPerSecond = 0f,
                flingVelocityPxPerSecond = 2000f,
            ),
        )
        assertEquals(
            LauncherPage.HOME,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.HOME,
                slidePx = commitDistance - 1f,
                travelDistancePx = travel,
                velocityXPxPerSecond = 0f,
                flingVelocityPxPerSecond = 2000f,
            ),
        )
        assertEquals(
            LauncherPage.DRAWER,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.HOME,
                slidePx = 4f,
                travelDistancePx = travel,
                velocityXPxPerSecond = -2000f,
                flingVelocityPxPerSecond = 1600f,
            ),
        )
        assertEquals(
            LauncherPage.HOME,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.DRAWER,
                slidePx = travel - commitDistance,
                travelDistancePx = travel,
                velocityXPxPerSecond = 0f,
                flingVelocityPxPerSecond = 2000f,
            ),
        )
        assertEquals(
            LauncherPage.HOME,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.DRAWER,
                slidePx = travel - 4f,
                travelDistancePx = travel,
                velocityXPxPerSecond = 2000f,
                flingVelocityPxPerSecond = 1600f,
            ),
        )
        assertEquals(
            LauncherPage.DRAWER,
            launcherSurfacePageForRelease(
                startPage = LauncherPage.DRAWER,
                slidePx = travel - 4f,
                travelDistancePx = travel,
                velocityXPxPerSecond = 0f,
                flingVelocityPxPerSecond = 2000f,
            ),
        )
    }

    @Test
    fun swipeLeftOpensDrawerOnlyFromTheLastHomePage() {
        assertEquals(
            LauncherPage.DRAWER,
            launcherSwipeDestination(
                page = LauncherPage.HOME,
                lastHomePage = true,
                drawerSearchVisible = false,
                dragX = -200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.HOME,
                lastHomePage = false,
                drawerSearchVisible = false,
                dragX = -200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.HOME,
                lastHomePage = true,
                drawerSearchVisible = false,
                dragX = 200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
    }

    @Test
    fun drawerSwipeRightReturnsHomeUnlessSearchIsVisible() {
        assertEquals(
            LauncherPage.HOME,
            launcherSwipeDestination(
                page = LauncherPage.DRAWER,
                lastHomePage = false,
                drawerSearchVisible = false,
                dragX = 200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.DRAWER,
                lastHomePage = false,
                drawerSearchVisible = true,
                dragX = 200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.DRAWER,
                lastHomePage = false,
                drawerSearchVisible = false,
                dragX = -200f,
                dragY = 10f,
                minDistancePx = 100f,
            ),
        )
    }

    @Test
    fun diagonalOrShortDragsKeepTheirOwnScrollGesture() {
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.HOME,
                lastHomePage = true,
                drawerSearchVisible = false,
                dragX = -120f,
                dragY = 180f,
                minDistancePx = 100f,
            ),
        )
        assertNull(
            launcherSwipeDestination(
                page = LauncherPage.DRAWER,
                lastHomePage = false,
                drawerSearchVisible = false,
                dragX = 99f,
                dragY = 4f,
                minDistancePx = 100f,
            ),
        )
    }

    @Test
    fun currentStableSurfaceLayerAlwaysRendersAboveTheOtherLayer() {
        assertTrue(
            launcherSurfaceLayerZIndex(LauncherPage.HOME, LauncherPage.HOME) >
                launcherSurfaceLayerZIndex(LauncherPage.HOME, LauncherPage.DRAWER),
        )
        assertTrue(
            launcherSurfaceLayerZIndex(LauncherPage.DRAWER, LauncherPage.DRAWER) >
                launcherSurfaceLayerZIndex(LauncherPage.DRAWER, LauncherPage.HOME),
        )
    }

    @Test
    fun contextBarTakesAboutHalfTheWidthWithinLimits() {
        // 266dp is the bar's width at scale 1.
        assertEquals(555 * 0.5f, contextBarScale(555) * 266, 1f)
        assertEquals(1.4f, contextBarScale(1088), 0f)
        // The lower limit keeps the search button at 48dp, the minimum touch target.
        assertEquals(0.75f, contextBarScale(374), 0f)
    }

    @Test
    fun barGlyphsFollowEachWidgetLanguage() {
        assertEquals(ContextBarIconStyle.OUTLINED, contextBarIconStyle(WidgetLanguage.KEYBOARD, active = true))
        assertEquals(ContextBarIconStyle.SHARP, contextBarIconStyle(WidgetLanguage.NISHIKIGOI, active = false))
        assertEquals(ContextBarIconStyle.OUTLINED, contextBarIconStyle(WidgetLanguage.METRO, active = true))
        assertEquals(ContextBarIconStyle.FILLED, contextBarIconStyle(WidgetLanguage.MATERIAL, active = true))
        assertEquals(ContextBarIconStyle.OUTLINED, contextBarIconStyle(WidgetLanguage.MATERIAL, active = false))
        assertEquals(ContextBarIconStyle.ROUNDED, contextBarIconStyle(WidgetLanguage.GLASS, active = false))
    }

    @Test
    fun wideSwitcherShowsTheLogoAtZeroAndTheHouseAtOneWithAnOverlap() {
        assertEquals(1f, wideSwitcherLogoAssembly(0f), 0f)
        assertEquals(0f, wideSwitcherHouseProgress(0f), 0f)
        assertEquals(0f, wideSwitcherLogoAssembly(1f), 0f)
        assertEquals(1f, wideSwitcherHouseProgress(1f), 0f)
        assertTrue(wideSwitcherLogoAssembly(0.5f) > 0f && wideSwitcherHouseProgress(0.5f) > 0f)
    }

    @Test
    fun contextBarPillDragFollowsTheFingerAndStopsAtTheTabs() {
        assertEquals(
            100f,
            launcherContextBarPillDragOffset(
                startOffsetPx = 50f,
                dragXPx = 50f,
                stepPx = 100f,
                lastIndex = 1,
            ),
            0f,
        )
        assertEquals(
            0f,
            launcherContextBarPillDragOffset(
                startOffsetPx = 0f,
                dragXPx = -40f,
                stepPx = 100f,
                lastIndex = 1,
            ),
            0f,
        )
        assertEquals(
            100f,
            launcherContextBarPillDragOffset(
                startOffsetPx = 0f,
                dragXPx = 300f,
                stepPx = 100f,
                lastIndex = 1,
            ),
            0f,
        )
    }

    @Test
    fun contextBarPillReleaseSnapsToTheNearestTab() {
        assertEquals(0, launcherContextBarPillTargetIndex(offsetPx = 49f, stepPx = 100f, lastIndex = 1))
        assertEquals(1, launcherContextBarPillTargetIndex(offsetPx = 51f, stepPx = 100f, lastIndex = 1))
        assertEquals(0, launcherContextBarPillTargetIndex(offsetPx = 0f, stepPx = 0f, lastIndex = 1))
    }
}
