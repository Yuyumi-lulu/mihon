package tachiyomi.presentation.core.components.material

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.theme.AliaGlassTokens
import tachiyomi.presentation.core.theme.LocalLiquidGlassEnabled
import tachiyomi.presentation.core.theme.LocalReduceMotion

fun resolveBubblePressScale(
    isPressed: Boolean,
    enabled: Boolean,
    reduceMotion: Boolean,
): Float {
    if (!enabled || reduceMotion || !isPressed) return 1f
    return AliaGlassTokens.BUBBLE_PRESS_SCALE
}

fun resolveBubbleHighlightAlpha(
    isPressed: Boolean,
    enabled: Boolean,
): Float = if (enabled && isPressed) 1f else 0f

/**
 * Circular floating glass bubble icon button with spring press scale feedback and translucent fallback
 * on API < 31 or when the master Liquid Glass toggle is disabled.
 */
@Composable
fun GlassBubbleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdropState: LiquidGlassBackdropState? = LocalTopBarBackdrop.current,
    size: Dp = AliaGlassTokens.BubbleSize,
    nestedInGlass: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    val reduceMotion = LocalReduceMotion.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = resolveBubblePressScale(
            isPressed = isPressed,
            enabled = enabled,
            reduceMotion = reduceMotion,
        ),
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.52f, stiffness = 520f)
        },
        label = "glassBubbleScale",
    )
    val highlightAlpha by animateFloatAsState(
        targetValue = resolveBubbleHighlightAlpha(isPressed = isPressed, enabled = enabled),
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.7f, stiffness = 600f)
        },
        label = "glassBubbleHighlight",
    )

    val baseContentColor = AliaGlassTokens.glassContentColor(isLightSurface)
    val contentColor = if (enabled) baseContentColor else baseContentColor.copy(alpha = 0.38f)
    val pressedOverlay = AliaGlassTokens.bubblePressedOverlay(isLightSurface)
    val fallbackColor = if (nestedInGlass && glassEnabled) {
        if (isLightSurface) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.09f)
    } else {
        AliaGlassTokens.bubbleFallbackColor(isLightSurface)
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .liquidGlassSurface(
                shape = CircleShape,
                backdropState = if (nestedInGlass) null else backdropState,
                glassEnabled = glassEnabled,
                isLightSurface = isLightSurface,
                fallbackColor = fallbackColor,
                tintColor = AliaGlassTokens.bubbleGlassTint(isLightSurface),
                elevation = if (glassEnabled && !nestedInGlass) AliaGlassTokens.BubbleElevation else 0.dp,
            )
            .drawWithContent {
                drawContent()
                if (highlightAlpha > 0f) {
                    drawCircle(color = pressedOverlay.copy(alpha = pressedOverlay.alpha * highlightAlpha))
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = baseContentColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
