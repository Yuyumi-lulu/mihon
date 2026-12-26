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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import tachiyomi.presentation.core.components.backdrop.Backdrop
import tachiyomi.presentation.core.components.material.aliaLiquidGlass
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.AliaGlassTokens

enum class ContinueReadingDragAction {
    NONE,
    DISMISS,
    OPEN_READER,
}

internal fun resolveContinueReadingDragAction(
    dragOffsetPx: Float,
    dismissThresholdPx: Float,
    openThresholdPx: Float,
): ContinueReadingDragAction = when {
    dismissThresholdPx > 0f && dragOffsetPx >= dismissThresholdPx -> ContinueReadingDragAction.DISMISS
    openThresholdPx > 0f && dragOffsetPx <= -openThresholdPx -> ContinueReadingDragAction.OPEN_READER
    else -> ContinueReadingDragAction.NONE
}

/**
 * Slim capsule mini-pill stacked directly above [FloatingBottomNavBar] to jump back into the last-read manga.
 * Supports tap or swipe-up expansion into the Reader, plus swipe-down and close-button dismissal.
 */
@Composable
fun ContinueReadingPill(
    item: ContinueReadingItem,
    onOpen: (Rect) -> Unit,
    onDismiss: () -> Unit,
    glassBlurEnabled: Boolean,
    reduceMotion: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    hiddenForTransition: Boolean = false,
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
    val openThresholdPx = with(density) { OPEN_THRESHOLD.toPx() }
    val maxUpwardPullPx = with(density) { MAX_UPWARD_PULL.toPx() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnOpen by rememberUpdatedState(onOpen)

    var pillBounds by remember { mutableStateOf(Rect.Zero) }
    var dragOffsetY by remember(item.key) { mutableFloatStateOf(0f) }
    var openThresholdCrossed by remember(item.key) { mutableStateOf(false) }

    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "continueReadingDragOffset",
    )
    val dragAlpha = when {
        hiddenForTransition -> 0f
        animatedOffsetY > 0f && dismissThresholdPx > 0f -> {
            (1f - (animatedOffsetY / (dismissThresholdPx * 2f))).coerceIn(0.45f, 1f)
        }
        else -> 1f
    }
    val pullUpProgress = if (animatedOffsetY < 0f && openThresholdPx > 0f) {
        (-animatedOffsetY / openThresholdPx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val dragScale = if (reduceMotion) 1f else 1f + 0.04f * pullUpProgress

    LaunchedEffect(item.key) {
        dragOffsetY = 0f
        openThresholdCrossed = false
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
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        pillBounds = coords.boundsInRoot()
                    }
                }
                .graphicsLayer {
                    translationY = animatedOffsetY
                    scaleX = dragScale
                    scaleY = dragScale
                    alpha = dragAlpha
                }
                .aliaLiquidGlass(
                    backdrop = backdrop,
                    shape = pillShape,
                    glassEnabled = glassBlurEnabled,
                    isLightSurface = isLightSurface,
                    fallbackColor = fallbackColor,
                )
                .pointerInput(item.key) {
                    detectVerticalDragGestures(
                        onDragStart = { openThresholdCrossed = false },
                        onDragCancel = {
                            dragOffsetY = 0f
                            openThresholdCrossed = false
                        },
                        onDragEnd = {
                            val currentOffset = dragOffsetY
                            val action = resolveContinueReadingDragAction(
                                dragOffsetPx = currentOffset,
                                dismissThresholdPx = dismissThresholdPx,
                                openThresholdPx = openThresholdPx,
                            )
                            openThresholdCrossed = false
                            when (action) {
                                ContinueReadingDragAction.DISMISS -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnDismiss()
                                }
                                ContinueReadingDragAction.OPEN_READER -> {
                                    val launchBounds = if (pillBounds.isEmpty) {
                                        Rect.Zero
                                    } else {
                                        pillBounds.translate(0f, currentOffset)
                                    }
                                    dragOffsetY = 0f
                                    currentOnOpen(launchBounds)
                                }
                                ContinueReadingDragAction.NONE -> dragOffsetY = 0f
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val proposed = dragOffsetY + dragAmount
                            val next = if (proposed < -maxUpwardPullPx) {
                                val overflow = proposed + maxUpwardPullPx
                                -maxUpwardPullPx + overflow * 0.25f
                            } else {
                                proposed
                            }
                            dragOffsetY = next
                            val crossedUp = next <= -openThresholdPx
                            if (crossedUp && !openThresholdCrossed) {
                                openThresholdCrossed = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (!crossedUp && openThresholdCrossed) {
                                openThresholdCrossed = false
                            }
                        },
                    )
                }
                .clickable { onOpen(pillBounds) }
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
private val OPEN_THRESHOLD = 44.dp
private val MAX_UPWARD_PULL = 96.dp
