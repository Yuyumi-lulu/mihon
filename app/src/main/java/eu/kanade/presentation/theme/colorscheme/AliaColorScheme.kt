package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Clean-room Material 3 palette for Alia featuring a pitch-black AMOLED canvas,
 * elevated neutral containers, and crisp monochrome contrast with distinct
 * unread (neutral) and downloaded (green) badge roles.
 */
internal object AliaColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFF2C2C2E),
        onPrimaryContainer = Color(0xFFFFFFFF),
        inversePrimary = Color(0xFF000000),
        secondary = Color(0xFFFFFFFF),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFF2C2C2E),
        onSecondaryContainer = Color(0xFFFFFFFF),
        tertiary = Color(0xFF30D158),
        onTertiary = Color(0xFF00210B),
        tertiaryContainer = Color(0xFF0F3D1E),
        onTertiaryContainer = Color(0xFFA7F3C0),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF0D0D0F),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF1C1C1E),
        onSurfaceVariant = Color(0xFF98989D),
        surfaceTint = Color(0xFFFFFFFF),
        inverseSurface = Color(0xFFF2F2F7),
        inverseOnSurface = Color(0xFF0D0D0F),
        error = Color(0xFFFA2D48),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFF5C0B17),
        onErrorContainer = Color(0xFFFFD9DE),
        outline = Color(0xFF2C2C2E),
        outlineVariant = Color(0xFF1F1F22),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF000000),
        surfaceBright = Color(0xFF2C2C2E),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0D0D0F),
        surfaceContainer = Color(0xFF141416),
        surfaceContainerHigh = Color(0xFF1C1C1E),
        surfaceContainerHighest = Color(0xFF2C2C2E),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF000000),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE5E5EA),
        onPrimaryContainer = Color(0xFF000000),
        inversePrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF1C1C1E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE5E5EA),
        onSecondaryContainer = Color(0xFF000000),
        tertiary = Color(0xFF1B7F37),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD2F5DC),
        onTertiaryContainer = Color(0xFF062910),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF000000),
        surface = Color(0xFFF7F7F9),
        onSurface = Color(0xFF000000),
        surfaceVariant = Color(0xFFF2F2F7),
        onSurfaceVariant = Color(0xFF636368),
        surfaceTint = Color(0xFF000000),
        inverseSurface = Color(0xFF1C1C1E),
        inverseOnSurface = Color(0xFFF2F2F7),
        error = Color(0xFFD70015),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDADF),
        onErrorContainer = Color(0xFF4A0007),
        outline = Color(0xFFD1D1D6),
        outlineVariant = Color(0xFFE5E5EA),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFE5E5EA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F7F9),
        surfaceContainer = Color(0xFFF2F2F7),
        surfaceContainerHigh = Color(0xFFEBEBF0),
        surfaceContainerHighest = Color(0xFFE5E5EA),
    )
}
