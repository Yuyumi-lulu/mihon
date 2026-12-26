package tachiyomi.presentation.core.components.material

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import tachiyomi.presentation.core.theme.AliaGlassTokens
import kotlin.math.roundToInt
import android.graphics.RenderEffect as AndroidRenderEffect

/**
 * RenderEffect backdrop blur and cross-window blur require Android 12 (API 31) or newer.
 */
fun isLiquidGlassBlurSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

enum class ProgressiveBlurDirection {
    TopToBottom,
    BottomToTop,
}

enum class GlassEdge {
    None,
    Top,
    Bottom,
}

class LiquidGlassBackdropState internal constructor(
    internal val graphicsLayer: GraphicsLayer,
) {
    internal var sourceOffsetInRoot by mutableStateOf(Offset.Zero)
    internal var isRecorded by mutableStateOf(false)
}

val LocalTopBarBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer) { LiquidGlassBackdropState(graphicsLayer) }
}

/**
 * Records this container into [state] for sampling by overlaid Liquid Glass surfaces.
 * When [enabled] is false, returns the receiver unchanged so scrolling incurs no extra layer pass.
 */
fun Modifier.liquidGlassSource(
    state: LiquidGlassBackdropState,
    enabled: Boolean,
    backgroundColor: Color,
): Modifier {
    if (!enabled) return this
    return this
        .onGloballyPositioned { coordinates ->
            state.sourceOffsetInRoot = coordinates.positionInRoot()
        }
        .drawWithContent {
            if (size.width >= 1f && size.height >= 1f) {
                state.graphicsLayer.record {
                    drawRect(color = backgroundColor)
                    this@drawWithContent.drawContent()
                }
                state.isRecorded = true
                drawLayer(state.graphicsLayer)
            } else {
                drawContent()
            }
        }
}

/**
 * Paints a frosted floating capsule/card sampling [backdropState] at reduced resolution on API 31+
 * with saturation vibrancy and a directional top highlight, or a clean tinted surface fallback.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    backdropState: LiquidGlassBackdropState?,
    glassEnabled: Boolean,
    isLightSurface: Boolean,
    fallbackColor: Color,
    blurRadius: Dp = AliaGlassTokens.BlurRadius,
    tintColor: Color = AliaGlassTokens.glassTint(isLightSurface),
    elevation: Dp = 10.dp,
): Modifier {
    val borderColor = AliaGlassTokens.rimBorderColor(isLightSurface)
    val topHighlight = AliaGlassTokens.topHighlightColor(isLightSurface)
    val shadowColor = Color.Black.copy(alpha = 0.35f)
    val base = this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)

    val surfaceModifier = if (
        glassEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        backdropState != null
    ) {
        val blurLayer = rememberGraphicsLayer()
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        base
            .onGloballyPositioned { coordinates ->
                targetOffsetInRoot = coordinates.positionInRoot()
            }
            .drawBehind {
                val drawn = drawVibrantBlurredBackdrop(
                    blurLayer = blurLayer,
                    backdropState = backdropState,
                    targetOffsetInRoot = targetOffsetInRoot,
                    blurRadiusPx = blurRadius.toPx(),
                    progressiveMask = null,
                )
                if (drawn) {
                    drawRect(color = tintColor)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to topHighlight,
                            0.45f to Color.Transparent,
                        ),
                    )
                } else {
                    drawRect(color = fallbackColor)
                }
            }
    } else {
        base.background(fallbackColor, shape)
    }

    return surfaceModifier.border(
        width = AliaGlassTokens.RimWidth,
        color = borderColor,
        shape = shape,
    )
}

/**
 * Paints an edge-anchored frosted glass bar (such as top app bars or Reader HUD bars)
 * with optional vertical progressive fade masking and a hairline rim on [edge].
 */
@Composable
fun Modifier.liquidGlassBarSurface(
    backdropState: LiquidGlassBackdropState?,
    glassEnabled: Boolean,
    isLightSurface: Boolean,
    fallbackColor: Color,
    edge: GlassEdge,
    progressiveDirection: ProgressiveBlurDirection? = null,
    blurRadius: Dp = AliaGlassTokens.ProgressiveBlurRadius,
): Modifier {
    if (!glassEnabled) {
        return this.background(fallbackColor)
    }

    val overlayColor = AliaGlassTokens.overlaySurfaceColor(isLightSurface)
    val borderColor = AliaGlassTokens.rimBorderColor(isLightSurface)
    val tintBrush = when (progressiveDirection) {
        ProgressiveBlurDirection.TopToBottom -> Brush.verticalGradient(
            0f to overlayColor,
            0.72f to overlayColor.copy(alpha = overlayColor.alpha * 0.94f),
            1f to overlayColor.copy(alpha = overlayColor.alpha * 0.72f),
        )
        ProgressiveBlurDirection.BottomToTop -> Brush.verticalGradient(
            0f to overlayColor.copy(alpha = overlayColor.alpha * 0.72f),
            0.28f to overlayColor.copy(alpha = overlayColor.alpha * 0.94f),
            1f to overlayColor,
        )
        null -> null
    }
    val maskBrush = when (progressiveDirection) {
        ProgressiveBlurDirection.TopToBottom -> Brush.verticalGradient(
            0f to Color.Black,
            0.78f to Color.Black,
            1f to Color.Black.copy(alpha = 0.72f),
        )
        ProgressiveBlurDirection.BottomToTop -> Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.72f),
            0.22f to Color.Black,
            1f to Color.Black,
        )
        null -> null
    }

    val backdropModifier = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        backdropState != null
    ) {
        val blurLayer = rememberGraphicsLayer()
        val maskPaint = remember(progressiveDirection) { if (progressiveDirection != null) Paint() else null }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        this
            .onGloballyPositioned { coordinates ->
                targetOffsetInRoot = coordinates.positionInRoot()
            }
            .drawBehind {
                val drawn = drawVibrantBlurredBackdrop(
                    blurLayer = blurLayer,
                    backdropState = backdropState,
                    targetOffsetInRoot = targetOffsetInRoot,
                    blurRadiusPx = blurRadius.toPx(),
                    progressiveMask = maskBrush,
                    maskPaint = maskPaint,
                )
                if (drawn && tintBrush != null) {
                    drawRect(brush = tintBrush)
                } else {
                    drawRect(color = overlayColor)
                }
            }
    } else if (tintBrush != null) {
        this.drawBehind { drawRect(brush = tintBrush) }
    } else {
        this.background(overlayColor)
    }

    if (edge == GlassEdge.None) return backdropModifier

    return backdropModifier.drawWithContent {
        drawContent()
        val strokePx = AliaGlassTokens.RimWidth.toPx()
        val y = if (edge == GlassEdge.Top) strokePx / 2f else size.height - strokePx / 2f
        drawLine(
            color = borderColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokePx,
        )
    }
}

/**
 * Non-interactive soft blur strip placed behind floating chrome to progressively fade scrolling content.
 * Uses an 8-stop EaseInOut mask matching BitChord's top scroll-edge feel, with a light tint over live
 * API 31+ blur and a smooth surface gradient fallback when blur is unavailable.
 */
@Composable
fun ProgressiveEdgeBlurOverlay(
    backdropState: LiquidGlassBackdropState?,
    enabled: Boolean,
    direction: ProgressiveBlurDirection,
    isLightSurface: Boolean,
    modifier: Modifier = Modifier,
    fadeBaseColor: Color = if (isLightSurface) Color.White else Color.Black,
    blurRadius: Dp = AliaGlassTokens.ProgressiveBlurRadius,
) {
    if (!enabled) return

    val liveTintColor = fadeBaseColor.copy(alpha = 0.28f)
    val fallbackTintColor = fadeBaseColor.copy(alpha = 0.88f)
    val liveGradientBrush = remember(direction, liveTintColor) {
        buildEdgeTintBrush(direction, liveTintColor)
    }
    val fallbackGradientBrush = remember(direction, fallbackTintColor) {
        buildEdgeTintBrush(direction, fallbackTintColor)
    }
    val maskBrush = remember(direction) {
        buildProgressiveEdgeMask(direction)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null) {
        val blurLayer = rememberGraphicsLayer()
        val maskPaint = remember { Paint() }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = modifier
                .onGloballyPositioned { coordinates ->
                    targetOffsetInRoot = coordinates.positionInRoot()
                }
                .drawBehind {
                    val drewBlur = drawVibrantBlurredBackdrop(
                        blurLayer = blurLayer,
                        backdropState = backdropState,
                        targetOffsetInRoot = targetOffsetInRoot,
                        blurRadiusPx = blurRadius.toPx(),
                        progressiveMask = maskBrush,
                        maskPaint = maskPaint,
                    )
                    drawRect(brush = if (drewBlur) liveGradientBrush else fallbackGradientBrush)
                },
        )
    } else {
        Box(
            modifier = modifier.drawBehind {
                drawRect(brush = fallbackGradientBrush)
            },
        )
    }
}

private const val PROGRESSIVE_MASK_STOPS = 8
private const val PROGRESSIVE_FADE_START = 0.58f

private fun buildProgressiveEdgeMask(direction: ProgressiveBlurDirection): Brush {
    val stops = Array(PROGRESSIVE_MASK_STOPS + 1) { index ->
        val t = index / PROGRESSIVE_MASK_STOPS.toFloat()
        val easedAlpha = 1f - EaseInOut.transform(t)
        when (direction) {
            ProgressiveBlurDirection.TopToBottom -> {
                val at = PROGRESSIVE_FADE_START + (1f - PROGRESSIVE_FADE_START) * t
                at to Color.Black.copy(alpha = easedAlpha)
            }
            ProgressiveBlurDirection.BottomToTop -> {
                val at = (1f - PROGRESSIVE_FADE_START) * (1f - t)
                at to Color.Black.copy(alpha = easedAlpha)
            }
        }
    }
    if (direction == ProgressiveBlurDirection.BottomToTop) {
        stops.reverse()
    }
    return Brush.verticalGradient(colorStops = stops)
}

private fun buildEdgeTintBrush(direction: ProgressiveBlurDirection, baseColor: Color): Brush =
    when (direction) {
        ProgressiveBlurDirection.TopToBottom -> Brush.verticalGradient(
            0f to baseColor,
            0.55f to baseColor.copy(alpha = baseColor.alpha * 0.45f),
            1f to Color.Transparent,
        )
        ProgressiveBlurDirection.BottomToTop -> Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to baseColor.copy(alpha = baseColor.alpha * 0.45f),
            1f to baseColor,
        )
    }

/**
 * Applies native Android 12+ cross-window blur behind a dialog or modal bottom sheet window
 * when [enabled] is true and the device reports cross-window blur enabled.
 */
@Composable
fun ApplyWindowBlur(
    enabled: Boolean,
    blurRadius: Dp = AliaGlassTokens.WindowBlurRadius,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { blurRadius.roundToPx() }

    DisposableEffect(enabled, view, blurRadiusPx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return@DisposableEffect onDispose {}
        }
        val window = (view.parent as? DialogWindowProvider)?.window
            ?: return@DisposableEffect onDispose {}
        val windowManager = context.getSystemService(WindowManager::class.java)
        val canBlur = enabled && windowManager?.isCrossWindowBlurEnabled == true

        setWindowBlurBehind(window = window, enabled = canBlur, blurRadiusPx = blurRadiusPx)

        onDispose {
            setWindowBlurBehind(window = window, enabled = false, blurRadiusPx = 0)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun setWindowBlurBehind(
    window: android.view.Window,
    enabled: Boolean,
    blurRadiusPx: Int,
) {
    try {
        val attrs = window.attributes
        if (enabled) {
            attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            attrs.blurBehindRadius = blurRadiusPx
        } else {
            attrs.flags = attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            attrs.blurBehindRadius = 0
        }
        window.attributes = attrs
    } catch (_: RuntimeException) {
        // Some OEM window implementations reject blur-behind attribute mutations.
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun DrawScope.drawVibrantBlurredBackdrop(
    blurLayer: GraphicsLayer,
    backdropState: LiquidGlassBackdropState,
    targetOffsetInRoot: Offset,
    blurRadiusPx: Float,
    progressiveMask: Brush?,
    maskPaint: Paint? = null,
): Boolean {
    val source = backdropState.graphicsLayer
    val downscale = AliaGlassTokens.DOWNSCALE
    val scaledBlurPx = blurRadiusPx * downscale
    if (
        !backdropState.isRecorded ||
        size.width < 1f ||
        size.height < 1f ||
        source.size.width <= 0 ||
        scaledBlurPx <= 0.5f
    ) {
        return false
    }

    val scaledSize = IntSize(
        width = (size.width * downscale).roundToInt().coerceAtLeast(1),
        height = (size.height * downscale).roundToInt().coerceAtLeast(1),
    )
    blurLayer.renderEffect = createVibrantBlurRenderEffect(
        radiusPx = scaledBlurPx,
        saturation = AliaGlassTokens.VIBRANCY_SATURATION,
    )
    val offset = backdropState.sourceOffsetInRoot - targetOffsetInRoot
    blurLayer.record(size = scaledSize) {
        scale(scaleX = downscale, scaleY = downscale, pivot = Offset.Zero) {
            translate(left = offset.x, top = offset.y) {
                drawLayer(source)
            }
        }
    }

    if (progressiveMask != null && maskPaint != null) {
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(Offset.Zero, size), maskPaint)
        scale(scaleX = 1f / downscale, scaleY = 1f / downscale, pivot = Offset.Zero) {
            drawLayer(blurLayer)
        }
        drawRect(brush = progressiveMask, blendMode = BlendMode.DstIn)
        canvas.restore()
    } else {
        scale(scaleX = 1f / downscale, scaleY = 1f / downscale, pivot = Offset.Zero) {
            drawLayer(blurLayer)
        }
    }
    return true
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createVibrantBlurRenderEffect(
    radiusPx: Float,
    saturation: Float,
): RenderEffect? {
    if (radiusPx <= 0.5f) return null
    val blur = AndroidRenderEffect.createBlurEffect(
        radiusPx,
        radiusPx,
        Shader.TileMode.CLAMP,
    )
    val colorMatrix = ColorMatrix().apply { setSaturation(saturation) }
    val vibrantBlur = AndroidRenderEffect.createColorFilterEffect(
        ColorMatrixColorFilter(colorMatrix),
        blur,
    )
    return vibrantBlur.asComposeRenderEffect()
}
