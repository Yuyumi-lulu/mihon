package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.backdrop.Backdrop
import tachiyomi.presentation.core.components.backdrop.BackdropEffectScope
import tachiyomi.presentation.core.components.backdrop.backdrops.LayerBackdrop
import tachiyomi.presentation.core.components.backdrop.drawBackdrop
import tachiyomi.presentation.core.components.backdrop.effects.blur
import tachiyomi.presentation.core.components.backdrop.effects.lens
import tachiyomi.presentation.core.components.backdrop.effects.vibrancy
import tachiyomi.presentation.core.components.backdrop.highlight.Highlight
import tachiyomi.presentation.core.components.backdrop.isRenderEffectSupported
import tachiyomi.presentation.core.components.backdrop.isRuntimeShaderSupported
import tachiyomi.presentation.core.components.backdrop.shadow.Shadow
import tachiyomi.presentation.core.theme.AliaGlassTokens

private const val LIQUID_GLASS_SURFACE_ALPHA = 0.40f
private val LIQUID_GLASS_BLUR_RADIUS = 8.dp
private val FROST_FALLBACK_BLUR_RADIUS = 16.dp
private val LIQUID_GLASS_LENS_HEIGHT = 24.dp
private val LIQUID_GLASS_LENS_AMOUNT = 24.dp
private val AlwaysExport: () -> Boolean = { true }

/**
 * Renders a real refractive Liquid Glass surface sampling [backdrop] via the vendored Apache-2.0
 * Kyant0/AndroidLiquidGlass engine (vibrancy + blur + API 33+ AGSL lens refraction with chromatic
 * aberration + specular rim highlight + contact shadow). Falls back to a clean translucent surface
 * when disabled or on Android 11 and older.
 */
@Composable
fun Modifier.aliaLiquidGlass(
    backdrop: Backdrop?,
    shape: CornerBasedShape,
    glassEnabled: Boolean,
    isLightSurface: Boolean,
    fallbackColor: Color,
    exportedBackdrop: LayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportEnabled: () -> Boolean = AlwaysExport,
): Modifier {
    if (!glassEnabled || backdrop == null || !isRenderEffectSupported()) {
        return this
            .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
            .clip(shape)
            .background(fallbackColor, shape)
            .border(AliaGlassTokens.RimWidth, AliaGlassTokens.rimBorderColor(isLightSurface), shape)
    }

    val glassTint = if (isLightSurface) {
        Color(0xFFFAFAFA).copy(alpha = LIQUID_GLASS_SURFACE_ALPHA)
    } else {
        Color(0xFF121212).copy(alpha = LIQUID_GLASS_SURFACE_ALPHA)
    }
    val hasLens = isRuntimeShaderSupported()
    val blurRadius = if (hasLens) LIQUID_GLASS_BLUR_RADIUS else FROST_FALLBACK_BLUR_RADIUS
    val shapeProvider = remember(shape) { { shape } }
    val effectsBlock: BackdropEffectScope.() -> Unit = remember(blurRadius, hasLens) {
        {
            vibrancy()
            blur(blurRadius.toPx())
            if (hasLens) {
                lens(
                    refractionHeight = LIQUID_GLASS_LENS_HEIGHT.toPx(),
                    refractionAmount = LIQUID_GLASS_LENS_AMOUNT.toPx(),
                    depthEffect = true,
                    chromaticAberration = true,
                )
            }
        }
    }
    val highlightBlock = remember { { Highlight.Default } }
    val shadowBlock = remember { { Shadow.Default } }
    val surfaceBlock: DrawScope.() -> Unit = remember(glassTint) {
        { drawRect(color = glassTint) }
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = shapeProvider,
        backdropScale = AliaGlassTokens.DOWNSCALE,
        effects = effectsBlock,
        highlight = highlightBlock,
        shadow = shadowBlock,
        layerBlock = layerBlock,
        onDrawSurface = surfaceBlock,
        exportedBackdrop = exportedBackdrop,
        exportEnabled = exportEnabled,
    )
}
