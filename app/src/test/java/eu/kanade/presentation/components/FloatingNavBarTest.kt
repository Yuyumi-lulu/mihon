package eu.kanade.presentation.components

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.components.material.isLiquidGlassBlurSupported
import tachiyomi.presentation.core.components.material.resolveBottomProgressiveBlurHeightDp
import tachiyomi.presentation.core.components.material.resolveProgressiveBlurBandRadiiDp
import tachiyomi.presentation.core.components.material.resolveTopProgressiveBlurHeightDp
import tachiyomi.presentation.core.components.material.smootherStep

class FloatingNavBarTest {

    @Test
    fun glassBlurRequiresApi31OrNewer() {
        assertFalse(isLiquidGlassBlurSupported(26))
        assertFalse(isLiquidGlassBlurSupported(29))
        assertFalse(isLiquidGlassBlurSupported(30))
        assertTrue(isLiquidGlassBlurSupported(31))
        assertTrue(isLiquidGlassBlurSupported(33))
        assertTrue(isLiquidGlassBlurSupported(36))
    }

    @Test
    fun tabGeometryHandlesNormalAndZeroWidthLayouts() {
        assertEquals(0f, calculateTabWidthPx(rowWidthPx = 0, tabCount = 5, gapPx = 4f))
        assertEquals(0f, calculateTabStepPx(rowWidthPx = 0, tabCount = 5, gapPx = 4f))
        assertEquals(0f, calculateTabWidthPx(rowWidthPx = 500, tabCount = 0, gapPx = 4f))
        assertEquals(0f, calculateTabStepPx(rowWidthPx = 500, tabCount = 0, gapPx = 4f))

        // 5 tabs, 4 gaps of 10px inside 540px => each tab 100px, step 110px
        assertEquals(100f, calculateTabWidthPx(rowWidthPx = 540, tabCount = 5, gapPx = 10f))
        assertEquals(110f, calculateTabStepPx(rowWidthPx = 540, tabCount = 5, gapPx = 10f))
    }

    @Test
    fun draggedTabResolutionClampsEdgesAndRoundsToNearestTab() {
        assertEquals(0, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = -1000f, tabStepPx = 100f, tabCount = 5))
        assertEquals(4, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = 1000f, tabStepPx = 100f, tabCount = 5))
        assertEquals(3, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = 90f, tabStepPx = 100f, tabCount = 5))
        assertEquals(2, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = 40f, tabStepPx = 100f, tabCount = 5))
        assertEquals(1, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = -95f, tabStepPx = 100f, tabCount = 5))
        assertEquals(2, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = 200f, tabStepPx = 0f, tabCount = 5))
        assertEquals(0, resolveDraggedTabIndex(startIndex = 2, dragOffsetPx = 200f, tabStepPx = 100f, tabCount = 0))
    }

    @Test
    fun smootherStepClampsAndFollowsSymmetricCurve() {
        assertEquals(0f, smootherStep(-0.5f), 0.0001f)
        assertEquals(0f, smootherStep(0f), 0.0001f)
        assertEquals(0.5f, smootherStep(0.5f), 0.0001f)
        assertEquals(1f, smootherStep(1f), 0.0001f)
        assertEquals(1f, smootherStep(1.5f), 0.0001f)
        assertTrue(smootherStep(0.25f) < 0.25f)
        assertTrue(smootherStep(0.75f) > 0.75f)
        assertEquals(1f, smootherStep(0.2f) + smootherStep(0.8f), 0.0001f)
    }

    @Test
    fun bottomProgressiveBlurHeightStaysZeroWithoutNavBar() {
        assertEquals(0.dp, resolveBottomProgressiveBlurHeightDp(navBarHeightDp = 0.dp, featherDp = 8.dp))
        assertEquals(0.dp, resolveBottomProgressiveBlurHeightDp(navBarHeightDp = (-4).dp, featherDp = 8.dp))
        assertEquals(80.dp, resolveBottomProgressiveBlurHeightDp(navBarHeightDp = 72.dp, featherDp = 8.dp))
        assertEquals(72.dp, resolveBottomProgressiveBlurHeightDp(navBarHeightDp = 72.dp, featherDp = (-4).dp))
    }

    @Test
    fun topProgressiveBlurHeightRespectsTopBarStatusBarAndFeather() {
        assertEquals(
            80.dp,
            resolveTopProgressiveBlurHeightDp(topBarHeightDp = 64.dp, statusBarTopDp = 24.dp, featherDp = 16.dp),
        )
        assertEquals(
            40.dp,
            resolveTopProgressiveBlurHeightDp(topBarHeightDp = 0.dp, statusBarTopDp = 24.dp, featherDp = 16.dp),
        )
        assertEquals(
            32.dp,
            resolveTopProgressiveBlurHeightDp(topBarHeightDp = 16.dp, statusBarTopDp = 32.dp, featherDp = 0.dp),
        )
        assertEquals(
            64.dp,
            resolveTopProgressiveBlurHeightDp(topBarHeightDp = 64.dp, statusBarTopDp = 24.dp, featherDp = (-8).dp),
        )
    }

    @Test
    fun progressiveBlurBandRadiiAreOrderedAndClamped() {
        val bands = resolveProgressiveBlurBandRadiiDp(24.dp)
        assertEquals(3, bands.size)
        assertTrue(bands[0] > 0.dp)
        assertTrue(bands[0] < bands[1])
        assertTrue(bands[1] < bands[2])
        assertEquals(24.dp, bands[2])

        assertEquals(listOf(0.dp, 0.dp, 0.dp), resolveProgressiveBlurBandRadiiDp(0.dp))
        assertEquals(listOf(0.dp, 0.dp, 0.dp), resolveProgressiveBlurBandRadiiDp((-12).dp))
    }
}
