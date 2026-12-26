package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import mihon.icons.custommaterialsymbols.CustomMaterialSymbols
import mihon.icons.custommaterialsymbols.rounded.CropOff
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Crop
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.GlassBubbleIconButton
import tachiyomi.presentation.core.components.material.LiquidGlassBackdropState
import tachiyomi.presentation.core.components.material.liquidGlassSurface
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.AliaGlassTokens
import tachiyomi.presentation.core.theme.LocalLiquidGlassEnabled

private val ReaderBottomCapsuleShape = RoundedCornerShape(percent = 50)
private val ReaderBottomButtonSize = 44.dp

@Composable
fun ReaderBottomBar(
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    modifier: Modifier = Modifier,
    backdropState: LiquidGlassBackdropState? = null,
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val fallbackColor = AliaGlassTokens.hudFallbackColor(isLightSurface)
    val bottomInsets = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(bottomInsets)
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .then(
                    if (glassEnabled) {
                        Modifier.liquidGlassSurface(
                            shape = ReaderBottomCapsuleShape,
                            backdropState = backdropState,
                            glassEnabled = true,
                            isLightSurface = isLightSurface,
                            fallbackColor = fallbackColor,
                            tintColor = AliaGlassTokens.hudGlassTint(isLightSurface),
                            elevation = 8.dp,
                        )
                    } else {
                        Modifier
                            .clip(ReaderBottomCapsuleShape)
                            .background(fallbackColor)
                    },
                )
                .pointerInput(Unit) {}
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBubbleIconButton(
                onClick = onClickReadingMode,
                nestedInGlass = true,
                size = ReaderBottomButtonSize,
            ) {
                Icon(
                    imageVector = readingMode.icon,
                    contentDescription = stringResource(MR.strings.viewer),
                )
            }

            GlassBubbleIconButton(
                onClick = onClickOrientation,
                nestedInGlass = true,
                size = ReaderBottomButtonSize,
            ) {
                Icon(
                    imageVector = orientation.icon,
                    contentDescription = stringResource(MR.strings.rotation_type),
                )
            }

            GlassBubbleIconButton(
                onClick = onClickCropBorder,
                nestedInGlass = true,
                size = ReaderBottomButtonSize,
            ) {
                Icon(
                    imageVector = if (cropEnabled) {
                        MaterialSymbols.Rounded.Crop
                    } else {
                        CustomMaterialSymbols.Rounded.CropOff
                    },
                    contentDescription = stringResource(MR.strings.pref_crop_borders),
                )
            }

            GlassBubbleIconButton(
                onClick = onClickSettings,
                nestedInGlass = true,
                size = ReaderBottomButtonSize,
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Settings,
                    contentDescription = stringResource(MR.strings.action_settings),
                )
            }
        }
    }
}
