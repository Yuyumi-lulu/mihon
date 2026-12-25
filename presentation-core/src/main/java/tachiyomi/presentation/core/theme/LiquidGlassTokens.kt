package tachiyomi.presentation.core.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Runtime master toggle controlling Liquid Glass blur, progressive fades, and translucent overlays.
 */
val LocalLiquidGlassEnabled = compositionLocalOf { false }

/**
 * Clean-room surface, rim, and blur tokens for Alia's Light, Dark, and AMOLED glass treatments.
 */
object AliaGlassTokens {
    val RimWidth = 0.5.dp
    val BlurRadius = 16.dp
    val ProgressiveBlurRadius = 24.dp
    val WindowBlurRadius = 24.dp
    val MenuCornerRadius = 20.dp
    const val DOWNSCALE = 0.33f
    const val VIBRANCY_SATURATION = 1.35f

    fun glassTint(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFFAFAFC).copy(alpha = 0.72f)
    } else {
        Color(0xFF121214).copy(alpha = 0.62f)
    }

    fun fallbackSurfaceColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF7F7F9).copy(alpha = 0.94f)
    } else {
        Color(0xFF121214).copy(alpha = 0.94f)
    }

    fun overlaySurfaceColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color(0xFFF7F7F9).copy(alpha = 0.88f)
    } else {
        Color(0xFF161618).copy(alpha = 0.86f)
    }

    fun rimBorderColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }

    fun topHighlightColor(isLightSurface: Boolean): Color = if (isLightSurface) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
}
