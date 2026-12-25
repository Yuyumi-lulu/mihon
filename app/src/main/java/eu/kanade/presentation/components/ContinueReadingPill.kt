package eu.kanade.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.ui.home.ContinueReadingItem
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.LiquidGlassBackdropState
import tachiyomi.presentation.core.components.material.liquidGlassSurface
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.AliaGlassTokens

/**
 * Slim capsule mini-pill stacked directly above [FloatingBottomNavBar] to jump back into the last-read manga.
 * Supports swipe-down and close-button dismissal until another chapter is read.
 */
@Composable
fun ContinueReadingPill(
    item: ContinueReadingItem,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    glassBlurEnabled: Boolean,
    reduceMotion: Boolean,
    backdropState: LiquidGlassBackdropState?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val coverShape = remember { RoundedCornerShape(8.dp) }
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val fallbackColor = AliaGlassTokens.fallbackSurfaceColor(isLightSurface)
    val contentColor = if (isLightSurface) Color.Black else Color.White
    val secondaryColor = contentColor.copy(alpha = 0.66f)
    val dismissThresholdPx = with(density) { DISMISS_THRESHOLD.toPx() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    var dragOffsetY by remember(item.key) { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "continueReadingDragOffset",
    )
    val dragAlpha = if (dismissThresholdPx > 0f) {
        (1f - (animatedOffsetY / (dismissThresholdPx * 2f))).coerceIn(0.45f, 1f)
    } else {
        1f
    }

    LaunchedEffect(item.key) {
        dragOffsetY = 0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PILL_HORIZONTAL_MARGIN),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = PILL_MAX_WIDTH)
                .fillMaxWidth()
                .height(PILL_HEIGHT)
                .graphicsLayer {
                    translationY = animatedOffsetY
                    alpha = dragAlpha
                }
                .liquidGlassSurface(
                    shape = pillShape,
                    backdropState = backdropState,
                    glassEnabled = glassBlurEnabled,
                    isLightSurface = isLightSurface,
                    fallbackColor = fallbackColor,
                )
                .pointerInput(item.key) {
                    detectVerticalDragGestures(
                        onDragCancel = { dragOffsetY = 0f },
                        onDragEnd = {
                            if (dragOffsetY >= dismissThresholdPx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnDismiss()
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            if (next != dragOffsetY) {
                                change.consume()
                                dragOffsetY = next
                            }
                        },
                    )
                }
                .clickable(onClick = onClick)
                .padding(start = 8.dp, end = 4.dp),
        ) {
            MangaCover.Square(
                data = item.coverData,
                shape = coverShape,
                modifier = Modifier.size(COVER_SIZE),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = contentColor,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = if (item.chapterNumber > -1.0) {
                    stringResource(
                        MR.strings.continue_reading_chapter,
                        formatChapterNumber(item.chapterNumber),
                    )
                } else {
                    stringResource(MR.strings.continue_reading_label)
                }
                Text(
                    text = subtitle,
                    color = secondaryColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                },
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Close,
                    contentDescription = stringResource(MR.strings.action_dismiss_continue_reading),
                    tint = secondaryColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private val PILL_HEIGHT = 56.dp
private val COVER_SIZE = 40.dp
private val PILL_HORIZONTAL_MARGIN = 16.dp
private val PILL_MAX_WIDTH = 520.dp
private val DISMISS_THRESHOLD = 36.dp
