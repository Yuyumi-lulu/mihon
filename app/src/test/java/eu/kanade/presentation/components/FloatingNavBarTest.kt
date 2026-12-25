package eu.kanade.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.components.material.isLiquidGlassBlurSupported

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
}
