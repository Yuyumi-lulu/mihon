package eu.kanade.tachiyomi.util.system

import eu.kanade.domain.ui.model.DisplayRefreshRate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DisplayRefreshRateTest {

    private fun mode(id: Int, width: Int, height: Int, hz: Float) = DisplayModeInfo(
        modeId = id,
        physicalWidth = width,
        physicalHeight = height,
        refreshRate = hz,
    )

    @Test
    fun systemDefaultAlwaysReturnsZero() {
        val modes = listOf(
            mode(1, 1080, 2400, 60f),
            mode(2, 1080, 2400, 120f),
        )
        assertEquals(0, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.SYSTEM))
    }

    @Test
    fun emptyModesListReturnsZero() {
        assertEquals(0, selectDisplayModeId(emptyList(), 1080, 2400, DisplayRefreshRate.HZ_120))
        assertEquals(0, selectDisplayModeId(emptyList(), 1080, 2400, DisplayRefreshRate.MAX))
    }

    @Test
    fun sixtyHzOnlyDeviceFallsBackGracefully() {
        val modes = listOf(mode(1, 1080, 2400, 60f))
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_60))
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_90))
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_120))
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.MAX))
    }

    @Test
    fun ninetyHzDeviceCapsOneTwentyHzRequestAtNinety() {
        val modes = listOf(
            mode(1, 1080, 2400, 60f),
            mode(2, 1080, 2400, 90f),
        )
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_60))
        assertEquals(2, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_90))
        assertEquals(2, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_120))
        assertEquals(2, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.MAX))
    }

    @Test
    fun highRefreshPanelMatchesExactToleranceAndMax() {
        val modes = listOf(
            mode(1, 1080, 2400, 60f),
            mode(2, 1080, 2400, 90f),
            mode(3, 1080, 2400, 119.88f),
            mode(4, 1080, 2400, 144f),
        )
        assertEquals(1, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_60))
        assertEquals(2, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_90))
        assertEquals(3, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.HZ_120))
        assertEquals(4, selectDisplayModeId(modes, 1080, 2400, DisplayRefreshRate.MAX))
    }

    @Test
    fun neverSwitchesDisplayResolution() {
        val modes = listOf(
            mode(1, 1080, 2400, 120f),
            mode(2, 1440, 3200, 60f),
        )
        assertEquals(2, selectDisplayModeId(modes, 1440, 3200, DisplayRefreshRate.HZ_120))
        assertEquals(2, selectDisplayModeId(modes, 1440, 3200, DisplayRefreshRate.MAX))
        assertEquals(0, selectDisplayModeId(modes, 720, 1600, DisplayRefreshRate.MAX))
    }
}
