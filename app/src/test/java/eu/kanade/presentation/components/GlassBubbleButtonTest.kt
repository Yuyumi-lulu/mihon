package eu.kanade.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.components.material.resolveBubbleHighlightAlpha
import tachiyomi.presentation.core.components.material.resolveBubblePressScale
import tachiyomi.presentation.core.theme.AliaGlassTokens

class GlassBubbleButtonTest {

    @Test
    fun pressScaleRespondsOnlyWhenEnabledAndMotionAllowed() {
        assertEquals(
            AliaGlassTokens.BUBBLE_PRESS_SCALE,
            resolveBubblePressScale(isPressed = true, enabled = true, reduceMotion = false),
        )
        assertEquals(1f, resolveBubblePressScale(isPressed = false, enabled = true, reduceMotion = false))
        assertEquals(1f, resolveBubblePressScale(isPressed = true, enabled = false, reduceMotion = false))
        assertEquals(1f, resolveBubblePressScale(isPressed = true, enabled = true, reduceMotion = true))
        assertEquals(1f, resolveBubblePressScale(isPressed = false, enabled = false, reduceMotion = true))
    }

    @Test
    fun highlightAlphaShowsOnlyWhenEnabledAndPressed() {
        assertEquals(1f, resolveBubbleHighlightAlpha(isPressed = true, enabled = true))
        assertEquals(0f, resolveBubbleHighlightAlpha(isPressed = false, enabled = true))
        assertEquals(0f, resolveBubbleHighlightAlpha(isPressed = true, enabled = false))
        assertEquals(0f, resolveBubbleHighlightAlpha(isPressed = false, enabled = false))
    }
}
