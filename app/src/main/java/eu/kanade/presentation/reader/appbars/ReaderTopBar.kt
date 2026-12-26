package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.UpIcon
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Bookmark
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.GlassBubbleIconButton
import tachiyomi.presentation.core.components.material.LiquidGlassBackdropState
import tachiyomi.presentation.core.components.material.liquidGlassSurface
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.AliaGlassTokens
import tachiyomi.presentation.core.theme.LocalLiquidGlassEnabled

private val ReaderHudButtonSize = 44.dp
private val ReaderTitlePillShape = RoundedCornerShape(24.dp)

@Composable
fun ReaderTopBar(
    mangaTitle: String?,
    chapterTitle: String?,
    navigateUp: () -> Unit,
    onClickTitle: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,
    modifier: Modifier = Modifier,
    backdropState: LiquidGlassBackdropState? = null,
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val fallbackColor = AliaGlassTokens.hudFallbackColor(isLightSurface)
    val contentColor = if (glassEnabled) {
        AliaGlassTokens.glassContentColor(isLightSurface)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val hasOverflow = onOpenInWebView != null || onOpenInBrowser != null || onShare != null
    var showMenu by remember { mutableStateOf(false) }

    val topInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(topInsets)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassBubbleIconButton(
            onClick = navigateUp,
            backdropState = backdropState,
            size = ReaderHudButtonSize,
        ) {
            UpIcon()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (glassEnabled) {
                        Modifier.liquidGlassSurface(
                            shape = ReaderTitlePillShape,
                            backdropState = backdropState,
                            glassEnabled = true,
                            isLightSurface = isLightSurface,
                            fallbackColor = fallbackColor,
                            tintColor = AliaGlassTokens.hudGlassTint(isLightSurface),
                            elevation = 6.dp,
                        )
                    } else {
                        Modifier
                            .clip(ReaderTitlePillShape)
                            .background(fallbackColor)
                    },
                )
                .clickable(onClick = onClickTitle)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            mangaTitle?.let { title ->
                Text(
                    text = title,
                    color = contentColor,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            chapterTitle?.let { subtitle ->
                Text(
                    text = subtitle,
                    color = contentColor.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(repeatDelayMillis = 2_000),
                )
            }
        }

        GlassBubbleIconButton(
            onClick = onToggleBookmarked,
            backdropState = backdropState,
            size = ReaderHudButtonSize,
        ) {
            Icon(
                imageVector = if (bookmarked) {
                    MaterialSymbols.RoundedFilled.Bookmark
                } else {
                    MaterialSymbols.Rounded.Bookmark
                },
                tint = if (bookmarked) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                contentDescription = stringResource(
                    if (bookmarked) {
                        MR.strings.action_remove_bookmark
                    } else {
                        MR.strings.action_bookmark
                    },
                ),
            )
        }

        if (hasOverflow) {
            Box {
                GlassBubbleIconButton(
                    onClick = { showMenu = true },
                    backdropState = backdropState,
                    size = ReaderHudButtonSize,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.MoreVert,
                        contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    onOpenInWebView?.let { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.action_open_in_web_view)) },
                            onClick = {
                                showMenu = false
                                action()
                            },
                        )
                    }
                    onOpenInBrowser?.let { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.action_open_in_browser)) },
                            onClick = {
                                showMenu = false
                                action()
                            },
                        )
                    }
                    onShare?.let { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.action_share)) },
                            onClick = {
                                showMenu = false
                                action()
                            },
                        )
                    }
                }
            }
        }
    }
}
