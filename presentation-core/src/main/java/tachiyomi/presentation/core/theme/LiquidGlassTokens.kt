package tachiyomi.presentation.core.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Runtime master toggle controlling Liquid Glass blur, progressive fades, and translucent overlays.
 */
val LocalLiquidGlassEnabled = compositionLocalOf { false }

/**
 * Mirrors the user's reduced-motion preference for spring touch animations on floating chrome.
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Clean-room surface, rim, and blur tokens for Alia's Light, Dark, and AMOLED glass treatments.
 */
object AliaGlassTokens {
    val RimWidth = 0.5.dp
    val BlurRadius = 16.dp
    val ProgressiveBlurRadius = 24.dp
    val WindowBlurRadius = 24.dp
    val MenuCornerRadius = 20.dp
    val BubbleSize = 42.dp
    val BubbleSpacing = 6.dp
    val BubbleElevation = 4.dp
    const val DOWNSCALE = 0.33f
    const val VIBRANCY_SATURATION = 1.35f
    const val BUBBLE_PRESS_SCALE = 0.88f

    fun glassTint(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFFAFAFC).copy(alpha = 0.72f)
    } else {
        Color(0xFF121214).copy(alpha = 0.62f)
    }

    fun bubbleGlassTint(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFFAFAFC).copy(alpha = 0.62f)
    } else {
        Color(0xFF1A1A1F).copy(alpha = 0.56f)
    }

    fun fallbackSurfaceColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF7F7F9).copy(alpha = 0.94f)
    } else {
        Color(0xFF121214).copy(alpha = 0.94f)
    }

    fun bubbleFallbackColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF2F2F6).copy(alpha = 0.90f)
    } else {
        Color(0xFF1C1C22).copy(alpha = 0.86f)
    }

    fun bubblePressedOverlay(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

    fun glassContentColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFF111114)
    } else {
        Color(0xFFF5F5F7)
    }

    fun hudGlassTint(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFFAFAFC).copy(alpha = 0.62f)
    } else {
        Color(0xFF141418).copy(alpha = 0.50f)
    }

    fun hudFallbackColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF5F5F8).copy(alpha = 0.88f)
    } else {
        Color(0xFF16161B).copy(alpha = 0.78f)
    }

    fun overlaySurfaceColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF7F7F9).copy(alpha = 0.84f)
    } else {
        Color(0xFF16161B).copy(alpha = 0.74f)
    }

    fun rimBorderColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color.Black.copy(alpha = 0.09f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

    fun topHighlightColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
}
