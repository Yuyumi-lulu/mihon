// Adapted from https://github.com/Kyant0/AndroidLiquidGlass
// Copyright 2025 Kyant0, Apache License 2.0

package tachiyomi.presentation.core.components.backdrop.highlight

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceAtMost
import tachiyomi.presentation.core.components.backdrop.RuntimeShaderCacheImpl
import tachiyomi.presentation.core.components.backdrop.internal.ShapeProvider
import tachiyomi.presentation.core.components.backdrop.internal.blur
import tachiyomi.presentation.core.components.backdrop.internal.clipOutline
import tachiyomi.presentation.core.components.backdrop.internal.setRuntimeShader
import tachiyomi.presentation.core.components.backdrop.isRuntimeShaderSupported
import kotlin.math.ceil

internal class HighlightElement(
    val shapeProvider: ShapeProvider,
    val highlight: () -> Highlight?,
    val enabled: () -> Boolean = { true },
) : ModifierNodeElement<HighlightNode>() {

    override fun create(): HighlightNode {
        return HighlightNode(shapeProvider, highlight, enabled)
    }

    override fun update(node: HighlightNode) {
        node.shapeProvider = shapeProvider
        node.highlight = highlight
        node.enabled = enabled
        node.clearCache()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "highlight"
        properties["shapeProvider"] = shapeProvider
        properties["highlight"] = highlight
        properties["enabled"] = enabled
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HighlightElement) return false

        if (shapeProvider != other.shapeProvider) return false
        if (highlight != other.highlight) return false
        if (enabled != other.enabled) return false

        return true
    }

    override fun hashCode(): Int {
        var result = shapeProvider.hashCode()
        result = 31 * result + highlight.hashCode()
        result = 31 * result + enabled.hashCode()
        return result
    }
}

internal class HighlightNode(
    var shapeProvider: ShapeProvider,
    var highlight: () -> Highlight?,
    var enabled: () -> Boolean,
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var highlightLayer: GraphicsLayer? = null

    private val paint =
        Paint().apply {
            style = PaintingStyle.Stroke
        }
    private var clipPath: Path? = null

    private val runtimeShaderCache = RuntimeShaderCacheImpl()

    private var prevSize: Size = Size.Unspecified
    private var prevLayoutDirection: LayoutDirection? = null
    private var prevDensity: Float = Float.NaN
    private var prevHighlight: Highlight? = null

    fun clearCache() {
        prevSize = Size.Unspecified
        prevLayoutDirection = null
        prevDensity = Float.NaN
        prevHighlight = null
    }

    override fun ContentDrawScope.draw() {
        if (!enabled() || size.width < 1f || size.height < 1f) {
            return drawContent()
        }
        val highlight = highlight()
        if (highlight == null || highlight.width.value <= 0f) {
            return drawContent()
        }

        drawContent()

        val highlightLayer = highlightLayer ?: return
        val density: Density = this
        val needsRecord = prevSize != size ||
            prevLayoutDirection != layoutDirection ||
            prevDensity != density.density ||
            prevHighlight != highlight

        if (needsRecord) {
            val safeSize = IntSize(
                ceil(size.width).toInt() + 2,
                ceil(size.height).toInt() + 2,
            )
            val outline = shapeProvider.shape.createOutline(size, layoutDirection, density)
            val reusableClipPath =
                if (outline is Outline.Rounded) {
                    clipPath ?: Path().also { clipPath = it }
                } else {
                    null
                }

            configurePaint(highlight)

            highlightLayer.alpha = highlight.alpha
            highlightLayer.blendMode = highlight.style.blendMode
            highlightLayer.record(safeSize) {
                translate(1f, 1f) {
                    val canvas = drawContext.canvas
                    canvas.save()
                    canvas.clipOutline(outline, reusableClipPath)
                    canvas.drawOutline(outline, paint)
                    canvas.restore()
                }
            }

            prevSize = size
            prevLayoutDirection = layoutDirection
            prevDensity = density.density
            prevHighlight = highlight
        }

        translate(-1f, -1f) {
            drawLayer(highlightLayer)
        }
    }

    override fun onAttach() {
        val graphicsContext = requireGraphicsContext()
        highlightLayer = graphicsContext.createGraphicsLayer()
    }

    override fun onDetach() {
        val graphicsContext = requireGraphicsContext()
        highlightLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            highlightLayer = null
        }
        clipPath = null
        runtimeShaderCache.clear()
        clearCache()
    }

    private fun DrawScope.configurePaint(highlight: Highlight) {
        paint.color = highlight.style.color
        paint.strokeWidth = ceil(highlight.width.toPx().fastCoerceAtMost(size.minDimension / 2f)) * 2f
        paint.blur(highlight.blurRadius.toPx())
        if (isRuntimeShaderSupported()) {
            val shader =
                with(highlight.style) {
                    createShader(
                        shape = shapeProvider.shape,
                        runtimeShaderCache = runtimeShaderCache,
                    )
                }
            paint.setRuntimeShader(shader)
        }
    }
}
