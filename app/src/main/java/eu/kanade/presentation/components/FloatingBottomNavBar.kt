package eu.kanade.presentation.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import tachiyomi.presentation.core.components.backdrop.Backdrop
import tachiyomi.presentation.core.components.backdrop.backdrops.layerBackdrop
import tachiyomi.presentation.core.components.backdrop.backdrops.rememberCombinedBackdrop
import tachiyomi.presentation.core.components.backdrop.backdrops.rememberLayerBackdrop
import tachiyomi.presentation.core.components.backdrop.drawBackdrop
import tachiyomi.presentation.core.components.backdrop.effects.lens
import tachiyomi.presentation.core.components.backdrop.highlight.Highlight
import tachiyomi.presentation.core.components.backdrop.isRuntimeShaderSupported
import tachiyomi.presentation.core.components.backdrop.shadow.InnerShadow
import tachiyomi.presentation.core.components.backdrop.shadow.Shadow
import tachiyomi.presentation.core.components.material.aliaLiquidGlass
import tachiyomi.presentation.core.theme.AliaGlassTokens
import kotlin.math.abs
import kotlin.math.roundToInt

data class FloatingNavTab(
    val key: Any,
    val label: String,
    val icon: Painter,
    val badgeCount: Int = 0,
    val badgeContentDescription: String? = null,
)

internal fun calculateTabWidthPx(rowWidthPx: Int, tabCount: Int, gapPx: Float): Float {
    if (rowWidthPx <= 0 || tabCount <= 0) return 0f
    return ((rowWidthPx - gapPx * (tabCount - 1)) / tabCount).coerceAtLeast(0f)
}

internal fun calculateTabStepPx(rowWidthPx: Int, tabCount: Int, gapPx: Float): Float {
    if (rowWidthPx <= 0 || tabCount <= 0) return 0f
    return (rowWidthPx + gapPx) / tabCount
}

internal fun resolveDraggedTabIndex(
    startIndex: Int,
    dragOffsetPx: Float,
    tabStepPx: Float,
    tabCount: Int,
): Int {
    if (tabCount <= 0) return 0
    if (tabStepPx <= 0f) return startIndex.coerceIn(0, tabCount - 1)
    val deltaSteps = (dragOffsetPx / tabStepPx).roundToInt()
    return (startIndex + deltaSteps).coerceIn(0, tabCount - 1)
}

/**
 * Floating capsule bottom navigation dock backed by real AGSL liquid glass refraction
 * (API 33+), blur (API 31-32), and a lifted refractive selection pill during tab travel or scrubbing.
 */
@Composable
fun FloatingBottomNavBar(
    tabs: List<FloatingNavTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onTabReselected: (Int) -> Unit,
    glassBlurEnabled: Boolean,
    reduceMotion: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val fallbackColor = AliaGlassTokens.fallbackSurfaceColor(isLightSurface)
    val indicatorColor = if (isLightSurface) {
        Color.White.copy(alpha = 0.50f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
    val activeContentColor = if (isLightSurface) Color.Black else Color.White
    val inactiveContentColor = activeContentColor.copy(alpha = 0.62f)
    val indicatorSpec: AnimationSpec<Float> = if (reduceMotion) snap() else IndicatorSpring

    val safeInsets = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))
    val gapPx = with(density) { TAB_GAP.toPx() }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }
    var dragStartIndex by remember { mutableIntStateOf(selectedIndex) }

    val tabWidthPx = calculateTabWidthPx(rowSize.width, tabs.size, gapPx)
    val tabStepPx = calculateTabStepPx(rowSize.width, tabs.size, gapPx)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentTabStepPx by rememberUpdatedState(tabStepPx)
    val currentTabCount by rememberUpdatedState(tabs.size)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentIsRtl by rememberUpdatedState(isRtl)

    val targetOffsetPx = if (tabStepPx > 0f) {
        (selectedIndex * tabStepPx + dragOffsetPx).coerceIn(0f, tabs.lastIndex * tabStepPx)
    } else {
        0f
    }
    val animatedOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = indicatorSpec,
        label = "floatingDockIndicatorOffset",
    )
    val lag = if (!reduceMotion && tabStepPx > 0f) {
        (abs(targetOffsetPx - animatedOffsetPx) / tabStepPx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isInteracting = isDragging || (!reduceMotion && lag > 0.04f)
    val liftProgress by animateFloatAsState(
        targetValue = if (isInteracting && !reduceMotion) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else LiftSpring,
        label = "floatingDockLiftProgress",
    )

    val barGlassBackdrop = rememberLayerBackdrop()
    val tabsBackdrop = rememberLayerBackdrop()
    val useRefractivePill = glassBlurEnabled && isRuntimeShaderSupported() && backdrop != null && !reduceMotion

    LaunchedEffect(selectedIndex) {
        dragOffsetPx = 0f
        lastHapticIndex = selectedIndex
        dragStartIndex = selectedIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(safeInsets)
            .padding(horizontal = DOCK_HORIZONTAL_MARGIN)
            .padding(bottom = DOCK_BOTTOM_LIFT),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = DOCK_MAX_WIDTH)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aliaLiquidGlass(
                        backdrop = backdrop,
                        shape = pillShape,
                        glassEnabled = glassBlurEnabled,
                        isLightSurface = isLightSurface,
                        fallbackColor = fallbackColor,
                        exportedBackdrop = if (useRefractivePill) barGlassBackdrop else null,
                    )
                    .padding(DOCK_INNER_PADDING)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragStartIndex = currentSelectedIndex
                                dragOffsetPx = 0f
                                lastHapticIndex = currentSelectedIndex
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetPx = 0f
                                lastHapticIndex = currentSelectedIndex
                            },
                            onDragEnd = {
                                isDragging = false
                                val resolved = resolveDraggedTabIndex(
                                    startIndex = dragStartIndex,
                                    dragOffsetPx = dragOffsetPx,
                                    tabStepPx = currentTabStepPx,
                                    tabCount = currentTabCount,
                                )
                                dragOffsetPx = 0f
                                if (resolved != currentSelectedIndex) {
                                    currentOnTabSelected(resolved)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val logicalDelta = if (currentIsRtl) -dragAmount else dragAmount
                                val clamped = (dragOffsetPx + logicalDelta).coerceIn(
                                    (0 - dragStartIndex) * currentTabStepPx,
                                    (currentTabCount - 1 - dragStartIndex) * currentTabStepPx,
                                )
                                dragOffsetPx = clamped
                                val hovered = resolveDraggedTabIndex(
                                    startIndex = dragStartIndex,
                                    dragOffsetPx = clamped,
                                    tabStepPx = currentTabStepPx,
                                    tabCount = currentTabCount,
                                )
                                if (hovered != lastHapticIndex) {
                                    lastHapticIndex = hovered
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    },
            ) {
                if (tabWidthPx > 0f && rowSize.height > 0) {
                    Box(
                        modifier = Modifier
                            .width(with(density) { tabWidthPx.toDp() })
                            .height(with(density) { rowSize.height.toDp() })
                            .graphicsLayer {
                                val direction = if (isRtl) -1f else 1f
                                translationX = direction * animatedOffsetPx.coerceIn(
                                    0f,
                                    (tabs.lastIndex * tabStepPx).coerceAtLeast(0f),
                                )
                                scaleX = 1f + STRETCH_FACTOR * lag
                                scaleY = 1f - STRETCH_FACTOR * SQUASH_RATIO * lag
                                alpha = if (useRefractivePill) (1f - liftProgress).coerceIn(0f, 1f) else 1f
                            }
                            .background(color = indicatorColor, shape = pillShape),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { rowSize = it }
                        .then(if (useRefractivePill) Modifier.layerBackdrop(tabsBackdrop) else Modifier)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(TAB_GAP),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == selectedIndex
                        val tint = if (selected) activeContentColor else inactiveContentColor
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && !reduceMotion) 1.06f else 1f,
                            animationSpec = indicatorSpec,
                            label = "floatingDockIconScale",
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = {
                                        if (selected) {
                                            onTabReselected(index)
                                        } else {
                                            onTabSelected(index)
                                        }
                                    },
                                )
                                .padding(vertical = TAB_VERTICAL_PADDING, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BadgedBox(
                                badge = {
                                    if (tab.badgeCount > 0) {
                                        Badge {
                                            Text(
                                                text = tab.badgeCount.toString(),
                                                modifier = Modifier.semantics {
                                                    tab.badgeContentDescription?.let { contentDescription = it }
                                                },
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    painter = tab.icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(TAB_ICON_SIZE)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                            }
                            Spacer(modifier = Modifier.height(TAB_ICON_LABEL_GAP))
                            Text(
                                text = tab.label,
                                color = tint,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = 0.35.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (useRefractivePill && liftProgress > 0.01f && tabWidthPx > 0f && rowSize.height > 0) {
                val pillBackdrop = rememberCombinedBackdrop(backdrop, barGlassBackdrop, tabsBackdrop)
                Box(
                    modifier = Modifier
                        .padding(DOCK_INNER_PADDING)
                        .width(with(density) { tabWidthPx.toDp() })
                        .height(with(density) { rowSize.height.toDp() })
                        .drawBackdrop(
                            backdrop = pillBackdrop,
                            shape = { pillShape },
                            effects = {
                                lens(
                                    refractionHeight = LENS_HEIGHT.toPx() * liftProgress,
                                    refractionAmount = LENS_AMOUNT.toPx() * liftProgress,
                                    chromaticAberration = true,
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = liftProgress) },
                            shadow = {
                                Shadow(
                                    radius = 12.dp,
                                    offset = DpOffset(0.dp, 2.dp),
                                    color = Color.Black.copy(alpha = 0.30f * liftProgress),
                                )
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 8.dp * liftProgress,
                                    alpha = liftProgress,
                                )
                            },
                            layerBlock = {
                                val direction = if (isRtl) -1f else 1f
                                translationX = direction * animatedOffsetPx.coerceIn(
                                    0f,
                                    (tabs.lastIndex * tabStepPx).coerceAtLeast(0f),
                                )
                                val liftScale = lerp(1f, LIFT_INFLATION, liftProgress)
                                scaleX = liftScale * (1f + STRETCH_FACTOR * lag)
                                scaleY = liftScale * (1f - STRETCH_FACTOR * SQUASH_RATIO * lag)
                            },
                            onDrawSurface = {
                                drawRect(color = Color.White.copy(alpha = 0.04f * liftProgress))
                            },
                        ),
                )
            }
        }
    }
}

private val IndicatorSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)
private val LiftSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 360f)
private val LENS_HEIGHT = 10.dp
private val LENS_AMOUNT = 14.dp
private const val LIFT_INFLATION = 1.12f
private val GESTURE_BAR_FLOOR = 15.dp
private val DOCK_HORIZONTAL_MARGIN = 16.dp
private val DOCK_BOTTOM_LIFT = 6.dp
private val DOCK_MAX_WIDTH = 520.dp
private val DOCK_INNER_PADDING = 4.dp
private val TAB_GAP = 4.dp
private val TAB_VERTICAL_PADDING = 6.dp
private val TAB_ICON_SIZE = 24.dp
private val TAB_ICON_LABEL_GAP = 2.dp
private const val STRETCH_FACTOR = 0.14f
private const val SQUASH_RATIO = 0.45f
