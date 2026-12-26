package eu.kanade.presentation.more.settings.widget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.KeyboardArrowRight
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.presentation.core.theme.LocalReduceMotion

internal val SettingsCardShape = RoundedCornerShape(16.dp)
internal val SettingsGroupHorizontalInset = 16.dp
internal val SettingsIconSize = 22.dp
internal val SettingsIconGap = 14.dp
internal val SettingsIconTextInset = 52.dp

private val SwitchTrackWidth = 52.dp
private val SwitchTrackHeight = 28.dp
private val SwitchThumbSize = 24.dp
private val SwitchThumbPadding = 2.dp
private val SwitchThumbTravel = SwitchTrackWidth - SwitchThumbSize - (SwitchThumbPadding * 2)

private val SwitchActiveLight = Color(0xFF34C759)
private val SwitchActiveDark = Color(0xFF30D158)

@Composable
internal fun settingsCardContainerColor(): Color {
    return if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
}

@Composable
internal fun SettingsPageHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
    )
}

@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    footers: List<String> = emptyList(),
    highlightedHeader: Boolean = false,
    topSpacing: Dp = 16.dp,
    showCard: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topSpacing),
    ) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header.uppercase(locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .highlightBackground(highlightedHeader)
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
        }

        if (showCard) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SettingsGroupHorizontalInset),
                shape = SettingsCardShape,
                color = settingsCardContainerColor(),
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content,
                )
            }
        }

        val allFooters = buildList {
            if (!footer.isNullOrBlank()) add(footer)
            footers.filterTo(this) { it.isNotBlank() }
        }
        allFooters.forEach { footerText ->
            Text(
                text = footerText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }
    }
}

@Composable
internal fun SettingsRowDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = PrefsHorizontalPadding,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart, end = PrefsHorizontalPadding),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

@Composable
internal fun SettingsChevron(
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.size(20.dp),
    )
}

@Composable
internal fun SettingsSearchBarButton(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SettingsGroupHorizontalInset)
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = settingsCardContainerColor(),
        tonalElevation = 0.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun AliaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val travelPx = with(LocalDensity.current) { SwitchThumbTravel.toPx() }

    val targetTrackColor = when {
        checked && isLightSurface -> SwitchActiveLight
        checked -> SwitchActiveDark
        isLightSurface -> Color.Black.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.20f)
    }
    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 160),
        label = "aliaSwitchTrack",
    )
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.72f, stiffness = 500f)
        },
        label = "aliaSwitchThumb",
    )

    val interactionModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else DisabledAlpha)
            .size(width = SwitchTrackWidth, height = SwitchTrackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .then(interactionModifier)
            .padding(SwitchThumbPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(SwitchThumbSize)
                .graphicsLayer {
                    translationX = if (isRtl) -travelPx * thumbProgress else travelPx * thumbProgress
                }
                .background(Color.White, CircleShape),
        )
    }
}

@Composable
internal fun rememberCollapsingHeaderTitleAlpha(
    listState: LazyListState,
    fadeDistanceDp: Dp = 44.dp,
): Float {
    val fadeDistancePx = with(LocalDensity.current) { fadeDistanceDp.toPx() }
    val alpha by remember(listState, fadeDistancePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else if (fadeDistancePx <= 0f) {
                if (listState.firstVisibleItemScrollOffset > 0) 1f else 0f
            } else {
                (listState.firstVisibleItemScrollOffset / fadeDistancePx).coerceIn(0f, 1f)
            }
        }
    }
    return alpha
}
