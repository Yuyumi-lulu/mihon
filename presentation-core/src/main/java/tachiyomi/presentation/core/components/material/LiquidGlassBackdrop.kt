package tachiyomi.presentation.core.components.material

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.annotation.RequiresApi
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
import tachiyomi.presentation.core.components.backdrop.backdrops.LayerBackdrop
import tachiyomi.presentation.core.theme.AliaGlassTokens
import kotlin.math.abs
import kotlin.math.roundToInt
import android.graphics.RenderEffect as AndroidRenderEffect

/**
 * RenderEffect backdrop blur and cross-window blur require Android 12 (API 31) or newer.
 */
fun isLiquidGlassBlurSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

/**
 * Smootherstep curve (`6t^5 - 15t^4 + 10t^3`) with zero slope and curvature at both ends
 * so progressive blurs and scrims never show a hard starting or ending seam.
 */
fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

/**
 * Computes the height of the bottom progressive blur strip strictly below the Continue Reading pill.
 */
fun resolveBottomProgressiveBlurHeightDp(navBarHeightDp: Dp, featherDp: Dp): Dp {
    if (navBarHeightDp <= 0.dp) return 0.dp
    return navBarHeightDp + featherDp.coerceAtLeast(0.dp)
}

/**
 * Computes the height of the top-edge progressive blur: the taller of the top bar and status bar,
 * extended by [featherDp] so content softens into the header instead of cutting off.
 */
fun resolveTopProgressiveBlurHeightDp(topBarHeightDp: Dp, statusBarTopDp: Dp, featherDp: Dp): Dp {
    val feather = featherDp.coerceAtLeast(0.dp)
    val chrome = if (topBarHeightDp > 0.dp) maxOf(topBarHeightDp, statusBarTopDp) else statusBarTopDp
    return chrome + feather
}

internal data class ProgressiveBlurBandSpec(
    val radiusFraction: Float,
    val scale: Float,
    val startAt: Float,
    val endAt: Float,
)

internal val ProgressiveBlurBands = listOf(
    ProgressiveBlurBandSpec(radiusFraction = 0.25f, scale = 1.0f, startAt = 0.00f, endAt = 0.42f),
    ProgressiveBlurBandSpec(radiusFraction = 0.58f, scale = 0.5f, startAt = 0.20f, endAt = 0.68f),
    ProgressiveBlurBandSpec(radiusFraction = 1.00f, scale = 0.5f, startAt = 0.48f, endAt = 0.92f),
)

/**
 * Resolves the hardware Gaussian blur radius of each progressive blur band from [maxBlurRadius].
 */
fun resolveProgressiveBlurBandRadiiDp(maxBlurRadius: Dp): List<Dp> {
    val clamped = maxBlurRadius.coerceAtLeast(0.dp)
    return ProgressiveBlurBands.map { band -> clamped * band.radiusFraction }
}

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

private class VibrantBlurEffectCache {
    var cachedRadiusPx: Float = Float.NaN
    var cachedEffect: RenderEffect? = null

    @RequiresApi(Build.VERSION_CODES.S)
    fun getOrCreate(radiusPx: Float, saturation: Float): RenderEffect? {
        if (radiusPx <= 0.5f) return null
        if (abs(cachedRadiusPx - radiusPx) <= 0.05f && cachedEffect != null) {
            return cachedEffect
        }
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
        return vibrantBlur.asComposeRenderEffect().also {
            cachedRadiusPx = radiusPx
            cachedEffect = it
        }
    }
}

private class ProgressiveBlurBandCache {
    var cachedHeight: Int = -1
    var cachedRadiusPx: Float = Float.NaN
    var cachedDirection: Float = Float.NaN
    var cachedEffect: RenderEffect? = null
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
        val effectCache = remember { VibrantBlurEffectCache() }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        base
            .onGloballyPositioned { coordinates ->
                targetOffsetInRoot = coordinates.positionInRoot()
            }
            .drawBehind {
                val drawn = drawVibrantBlurredBackdrop(
                    blurLayer = blurLayer,
                    effectCache = effectCache,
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
 * Paints an edge-anchored frosted glass bar with optional vertical progressive fade masking
 * and a hairline rim on [edge].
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
        val effectCache = remember { VibrantBlurEffectCache() }
        val maskPaint = remember(progressiveDirection) { if (progressiveDirection != null) Paint() else null }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        this
            .onGloballyPositioned { coordinates ->
                targetOffsetInRoot = coordinates.positionInRoot()
            }
            .drawBehind {
                val drawn = drawVibrantBlurredBackdrop(
                    blurLayer = blurLayer,
                    effectCache = effectCache,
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
 * Non-interactive pure hardware-Gaussian progressive blur strip (no opaque tint wash over live blur).
 * - API 33+: 3 native Skia Gaussian blur bands (full-res entering band + 0.5x mid/edge bands) masked with
 *   a premultiplied-alpha AGSL smootherstep shader chained directly on each band's RenderEffect.
 * - API 31–32: 3 cached native Skia Gaussian blur bands feathered via `BlendMode.DstIn`.
 * - API < 31: 16-stop [smootherStep] gradient in [fadeBaseColor] (0% -> 88% alpha).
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
    ProgressiveEdgeBlurHost(
        hasLiveSource = backdropState != null,
        enabled = enabled,
        direction = direction,
        fadeBaseColor = fadeBaseColor,
        blurRadius = blurRadius,
        modifier = modifier,
        recordSource = { targetOffsetInRoot ->
            if (backdropState == null || !backdropState.isRecorded || backdropState.graphicsLayer.size.width <= 0) {
                false
            } else {
                val offset = backdropState.sourceOffsetInRoot - targetOffsetInRoot
                translate(left = offset.x, top = offset.y) {
                    drawLayer(backdropState.graphicsLayer)
                }
                true
            }
        },
    )
}

/**
 * Overload of [ProgressiveEdgeBlurOverlay] reading directly from a [LayerBackdrop]
 * so screens using [Modifier.aliaLiquidGlass] record their content only once.
 */
@Composable
fun ProgressiveEdgeBlurOverlay(
    backdrop: LayerBackdrop?,
    enabled: Boolean,
    direction: ProgressiveBlurDirection,
    isLightSurface: Boolean,
    modifier: Modifier = Modifier,
    fadeBaseColor: Color = if (isLightSurface) Color.White else Color.Black,
    blurRadius: Dp = AliaGlassTokens.ProgressiveBlurRadius,
) {
    ProgressiveEdgeBlurHost(
        hasLiveSource = backdrop != null,
        enabled = enabled,
        direction = direction,
        fadeBaseColor = fadeBaseColor,
        blurRadius = blurRadius,
        modifier = modifier,
        recordSource = { targetOffsetInRoot ->
            val layerCoordinates = backdrop?.layerCoordinates
            if (backdrop == null || layerCoordinates == null || !layerCoordinates.isAttached) {
                false
            } else {
                val offset = layerCoordinates.positionInRoot() - targetOffsetInRoot
                translate(left = offset.x, top = offset.y) {
                    drawLayer(backdrop.graphicsLayer)
                }
                true
            }
        },
    )
}

@Composable
internal fun ProgressiveEdgeBlurHost(
    hasLiveSource: Boolean,
    enabled: Boolean,
    direction: ProgressiveBlurDirection,
    fadeBaseColor: Color,
    blurRadius: Dp,
    recordSource: DrawScope.(targetOffsetInRoot: Offset) -> Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    val fallbackGradientBrush = remember(direction, fadeBaseColor) {
        buildSmootherStepScrimBrush(direction, fadeBaseColor, maxAlpha = 0.88f)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hasLiveSource) {
        val bandLayer0 = rememberGraphicsLayer()
        val bandLayer1 = rememberGraphicsLayer()
        val bandLayer2 = rememberGraphicsLayer()
        val bandLayers = remember(bandLayer0, bandLayer1, bandLayer2) {
            listOf(bandLayer0, bandLayer1, bandLayer2)
        }
        val bandShaders = remember {
            List(ProgressiveBlurBands.size) { RuntimeShader(PROGRESSIVE_MASK_AGSL) }
        }
        val bandCaches = remember {
            List(ProgressiveBlurBands.size) { ProgressiveBlurBandCache() }
        }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = modifier
                .onGloballyPositioned { coordinates ->
                    targetOffsetInRoot = coordinates.positionInRoot()
                }
                .drawBehind {
                    val drew = drawAgslMaskedGaussianBands(
                        layers = bandLayers,
                        shaders = bandShaders,
                        caches = bandCaches,
                        direction = direction,
                        maxBlurRadius = blurRadius,
                        fadeBaseColor = fadeBaseColor,
                        targetOffsetInRoot = targetOffsetInRoot,
                        recordSource = recordSource,
                    )
                    if (!drew) {
                        drawRect(brush = fallbackGradientBrush)
                    }
                },
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasLiveSource) {
        val bandLayer0 = rememberGraphicsLayer()
        val bandLayer1 = rememberGraphicsLayer()
        val bandLayer2 = rememberGraphicsLayer()
        val bandLayers = remember(bandLayer0, bandLayer1, bandLayer2) {
            listOf(bandLayer0, bandLayer1, bandLayer2)
        }
        val bandCaches = remember {
            List(ProgressiveBlurBands.size) { ProgressiveBlurBandCache() }
        }
        val bandMasks = remember(direction) {
            ProgressiveBlurBands.map { band ->
                buildBandMask(direction, startAt = band.startAt, feather = band.endAt - band.startAt)
            }
        }
        val maskPaint = remember { Paint() }
        var targetOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = modifier
                .onGloballyPositioned { coordinates ->
                    targetOffsetInRoot = coordinates.positionInRoot()
                }
                .drawBehind {
                    val drew = drawSteppedProgressiveBlur(
                        layers = bandLayers,
                        caches = bandCaches,
                        masks = bandMasks,
                        maskPaint = maskPaint,
                        maxBlurRadius = blurRadius,
                        fadeBaseColor = fadeBaseColor,
                        targetOffsetInRoot = targetOffsetInRoot,
                        recordSource = recordSource,
                    )
                    if (!drew) {
                        drawRect(brush = fallbackGradientBrush)
                    }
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

private const val PROGRESSIVE_STOPS = 16

private fun buildSmootherStepScrimBrush(
    direction: ProgressiveBlurDirection,
    baseColor: Color,
    maxAlpha: Float,
): Brush {
    val stops = Array(PROGRESSIVE_STOPS + 1) { index ->
        val t = index / PROGRESSIVE_STOPS.toFloat()
        val alpha = when (direction) {
            ProgressiveBlurDirection.TopToBottom -> (1f - smootherStep(t)) * maxAlpha
            ProgressiveBlurDirection.BottomToTop -> smootherStep(t) * maxAlpha
        }
        t to baseColor.copy(alpha = alpha)
    }
    return Brush.verticalGradient(colorStops = stops)
}

private fun buildBandMask(
    direction: ProgressiveBlurDirection,
    startAt: Float,
    feather: Float,
): Brush {
    val start = startAt.coerceIn(0f, 0.9f)
    val span = feather.coerceIn(0.05f, 1f - start)
    val stops = Array(PROGRESSIVE_STOPS + 1) { index ->
        val u = index / PROGRESSIVE_STOPS.toFloat()
        when (direction) {
            ProgressiveBlurDirection.BottomToTop -> {
                val at = start + u * span
                at to Color.Black.copy(alpha = smootherStep(u))
            }
            ProgressiveBlurDirection.TopToBottom -> {
                val at = (1f - start - span) + u * span
                at to Color.Black.copy(alpha = 1f - smootherStep(u))
            }
        }
    }
    return Brush.verticalGradient(colorStops = stops)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawAgslMaskedGaussianBands(
    layers: List<GraphicsLayer>,
    shaders: List<RuntimeShader>,
    caches: List<ProgressiveBlurBandCache>,
    direction: ProgressiveBlurDirection,
    maxBlurRadius: Dp,
    fadeBaseColor: Color,
    targetOffsetInRoot: Offset,
    recordSource: DrawScope.(Offset) -> Boolean,
): Boolean {
    if (size.width < 1f || size.height < 1f) return false
    val bandRadii = resolveProgressiveBlurBandRadiiDp(maxBlurRadius)
    val directionFlag = if (direction == ProgressiveBlurDirection.BottomToTop) 1f else 0f

    var drewAny = false
    for (index in ProgressiveBlurBands.indices) {
        val band = ProgressiveBlurBands[index]
        val layer = layers[index]
        val shader = shaders[index]
        val cache = caches[index]
        val scaledRadiusPx = bandRadii[index].toPx() * band.scale
        if (scaledRadiusPx <= 0.5f) continue

        val scaledSize = IntSize(
            width = (size.width * band.scale).roundToInt().coerceAtLeast(1),
            height = (size.height * band.scale).roundToInt().coerceAtLeast(1),
        )
        var recorded = false
        layer.record(size = scaledSize) {
            drawRect(color = fadeBaseColor)
            if (band.scale < 1f) {
                scale(scaleX = band.scale, scaleY = band.scale, pivot = Offset.Zero) {
                    recorded = recordSource(targetOffsetInRoot)
                }
            } else {
                recorded = recordSource(targetOffsetInRoot)
            }
        }
        if (!recorded) return false
        drewAny = true

        val needsEffect = cache.cachedEffect == null ||
            cache.cachedHeight != scaledSize.height ||
            abs(cache.cachedRadiusPx - scaledRadiusPx) > 0.05f ||
            cache.cachedDirection != directionFlag

        if (needsEffect) {
            shader.setFloatUniform("height", scaledSize.height.toFloat())
            shader.setFloatUniform("direction", directionFlag)
            shader.setFloatUniform("startAt", band.startAt)
            shader.setFloatUniform("endAt", band.endAt)
            val blurEffect = AndroidRenderEffect.createBlurEffect(
                scaledRadiusPx,
                scaledRadiusPx,
                Shader.TileMode.CLAMP,
            )
            val maskEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
            val chained = AndroidRenderEffect.createChainEffect(maskEffect, blurEffect).asComposeRenderEffect()
            layer.renderEffect = chained
            cache.cachedHeight = scaledSize.height
            cache.cachedRadiusPx = scaledRadiusPx
            cache.cachedDirection = directionFlag
            cache.cachedEffect = chained
        }

        if (band.scale < 1f) {
            scale(
                scaleX = size.width / scaledSize.width.toFloat(),
                scaleY = size.height / scaledSize.height.toFloat(),
                pivot = Offset.Zero,
            ) {
                drawLayer(layer)
            }
        } else {
            drawLayer(layer)
        }
    }
    return drewAny
}

@RequiresApi(Build.VERSION_CODES.S)
private fun DrawScope.drawSteppedProgressiveBlur(
    layers: List<GraphicsLayer>,
    caches: List<ProgressiveBlurBandCache>,
    masks: List<Brush>,
    maskPaint: Paint,
    maxBlurRadius: Dp,
    fadeBaseColor: Color,
    targetOffsetInRoot: Offset,
    recordSource: DrawScope.(Offset) -> Boolean,
): Boolean {
    if (size.width < 1f || size.height < 1f) return false
    val bandRadii = resolveProgressiveBlurBandRadiiDp(maxBlurRadius)

    var recordedAny = false
    for (index in ProgressiveBlurBands.indices) {
        val band = ProgressiveBlurBands[index]
        val layer = layers[index]
        val cache = caches[index]
        val mask = masks[index]
        val scaledRadiusPx = bandRadii[index].toPx() * band.scale
        if (scaledRadiusPx <= 0.5f) continue

        val scaledSize = IntSize(
            width = (size.width * band.scale).roundToInt().coerceAtLeast(1),
            height = (size.height * band.scale).roundToInt().coerceAtLeast(1),
        )
        var recorded = false
        layer.record(size = scaledSize) {
            drawRect(color = fadeBaseColor)
            if (band.scale < 1f) {
                scale(scaleX = band.scale, scaleY = band.scale, pivot = Offset.Zero) {
                    recorded = recordSource(targetOffsetInRoot)
                }
            } else {
                recorded = recordSource(targetOffsetInRoot)
            }
        }
        if (!recorded) return false
        recordedAny = true

        val needsEffect = cache.cachedEffect == null ||
            abs(cache.cachedRadiusPx - scaledRadiusPx) > 0.05f
        if (needsEffect) {
            val blurEffect = AndroidRenderEffect.createBlurEffect(
                scaledRadiusPx,
                scaledRadiusPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
            layer.renderEffect = blurEffect
            cache.cachedRadiusPx = scaledRadiusPx
            cache.cachedEffect = blurEffect
        }

        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(Offset.Zero, size), maskPaint)
        if (band.scale < 1f) {
            scale(
                scaleX = size.width / scaledSize.width.toFloat(),
                scaleY = size.height / scaledSize.height.toFloat(),
                pivot = Offset.Zero,
            ) {
                drawLayer(layer)
            }
        } else {
            drawLayer(layer)
        }
        drawRect(brush = mask, blendMode = BlendMode.DstIn)
        canvas.restore()
    }
    return recordedAny
}

private const val PROGRESSIVE_MASK_AGSL = """
uniform shader content;
uniform float height;
uniform float direction;
uniform float startAt;
uniform float endAt;

half4 main(float2 coord) {
    float u = mix(1.0 - coord.y / max(height, 1.0), coord.y / max(height, 1.0), direction);
    float t = clamp((u - startAt) / max(endAt - startAt, 0.001), 0.0, 1.0);
    float a = t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    return content.eval(coord) * a;
}
"""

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
    effectCache: VibrantBlurEffectCache,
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
    blurLayer.renderEffect = effectCache.getOrCreate(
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

    val inverseScaleX = size.width / scaledSize.width.toFloat()
    val inverseScaleY = size.height / scaledSize.height.toFloat()
    if (progressiveMask != null && maskPaint != null) {
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(Offset.Zero, size), maskPaint)
        scale(scaleX = inverseScaleX, scaleY = inverseScaleY, pivot = Offset.Zero) {
            drawLayer(blurLayer)
        }
        drawRect(brush = progressiveMask, blendMode = BlendMode.DstIn)
        canvas.restore()
    } else {
        scale(scaleX = inverseScaleX, scaleY = inverseScaleY, pivot = Offset.Zero) {
            drawLayer(blurLayer)
        }
    }
    return true
}
