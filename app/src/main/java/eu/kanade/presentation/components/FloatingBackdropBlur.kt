package eu.kanade.presentation.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * RenderEffect backdrop blur requires Android 12 (API 31) or newer.
 */
internal fun isFloatingGlassBlurSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

class FloatingBackdropState internal constructor(
    internal val graphicsLayer: GraphicsLayer,
) {
    internal var sourceOffsetInRoot by mutableStateOf(Offset.Zero)
    internal var isRecorded by mutableStateOf(false)
}

@Composable
fun rememberFloatingBackdropState(): FloatingBackdropState {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer) { FloatingBackdropState(graphicsLayer) }
}

/**
 * Records this container into [state] for sampling by overlaid glass surfaces.
 * When [enabled] is false, returns the receiver unchanged so scrolling incurs no extra layer pass.
 */
fun Modifier.floatingBackdropSource(
    state: FloatingBackdropState,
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
 * Paints a frosted floating surface sampling [backdropState] at reduced resolution on API 31+,
 * or a solid/translucent fallback with a hairline rim when blur is disabled or unsupported.
 */
@Composable
fun Modifier.floatingGlassSurface(
    shape: Shape,
    backdropState: FloatingBackdropState?,
    glassEnabled: Boolean,
    isLightSurface: Boolean,
    fallbackColor: Color,
): Modifier {
    val borderColor = if (isLightSurface) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val glassTint = if (isLightSurface) {
        Color(0xFFFAFAFC).copy(alpha = 0.72f)
    } else {
        Color(0xFF121214).copy(alpha = 0.62f)
    }
    val shadowColor = Color.Black.copy(alpha = 0.35f)
    val base = this
        .shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)

    val useBlur = glassEnabled && isFloatingGlassBlurSupported() && backdropState != null
    val surfaceModifier = if (useBlur) {
        val blurLayer = rememberGraphicsLayer()
        var dockOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
        base
            .onGloballyPositioned { coordinates ->
                dockOffsetInRoot = coordinates.positionInRoot()
            }
            .drawBehind {
                val source = backdropState.graphicsLayer
                val blurPx = BLUR_RADIUS.toPx() * BACKDROP_DOWNSCALE
                if (
                    backdropState.isRecorded &&
                    size.width >= 1f &&
                    size.height >= 1f &&
                    source.size.width > 0 &&
                    blurPx > 0f
                ) {
                    val downscale = BACKDROP_DOWNSCALE
                    val scaledSize = IntSize(
                        width = (size.width * downscale).roundToInt().coerceAtLeast(1),
                        height = (size.height * downscale).roundToInt().coerceAtLeast(1),
                    )
                    blurLayer.renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    val offset = backdropState.sourceOffsetInRoot - dockOffsetInRoot
                    blurLayer.record(size = scaledSize) {
                        scale(scaleX = downscale, scaleY = downscale, pivot = Offset.Zero) {
                            translate(left = offset.x, top = offset.y) {
                                drawLayer(source)
                            }
                        }
                    }
                    scale(scaleX = 1f / downscale, scaleY = 1f / downscale, pivot = Offset.Zero) {
                        drawLayer(blurLayer)
                    }
                    drawRect(color = glassTint)
                } else {
                    drawRect(color = fallbackColor)
                }
            }
    } else {
        base.background(fallbackColor, shape)
    }

    return surfaceModifier.border(width = GLASS_RIM_WIDTH, color = borderColor, shape = shape)
}

private const val BACKDROP_DOWNSCALE = 0.33f
private val BLUR_RADIUS = 16.dp
private val GLASS_RIM_WIDTH = 0.5.dp
