package eu.kanade.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import eu.kanade.presentation.theme.colorscheme.AliaColorScheme
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.max
import kotlin.math.min

class AliaColorSchemeTest {

    @Test
    fun amoledUsesPureBlackCanvasAndSurface() {
        val scheme = AliaColorScheme.getColorScheme(
            isDark = true,
            isAmoled = true,
            overrideDarkSurfaceContainers = true,
        )

        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.Black, scheme.surfaceContainerLowest)
    }

    @Test
    fun darkAndAmoledSurfaceContainerHierarchyProgressesMonotonically() {
        val schemes = listOf(
            AliaColorScheme.getColorScheme(isDark = true, isAmoled = false, overrideDarkSurfaceContainers = true),
            AliaColorScheme.getColorScheme(isDark = true, isAmoled = true, overrideDarkSurfaceContainers = true),
        )

        schemes.forEach { scheme ->
            assertTrue(scheme.surfaceContainerLowest.luminance() <= scheme.surfaceContainerLow.luminance())
            assertTrue(scheme.surfaceContainerLow.luminance() < scheme.surfaceContainer.luminance())
            assertTrue(scheme.surfaceContainer.luminance() < scheme.surfaceContainerHigh.luminance())
            assertTrue(scheme.surfaceContainerHigh.luminance() < scheme.surfaceContainerHighest.luminance())
        }
    }

    @Test
    fun lightSurfaceContainerHierarchySeparatesElevations() {
        val scheme = AliaColorScheme.getColorScheme(
            isDark = false,
            isAmoled = false,
            overrideDarkSurfaceContainers = true,
        )

        assertTrue(scheme.surfaceContainerLowest.luminance() > scheme.surfaceContainerLow.luminance())
        assertTrue(scheme.surfaceContainerLow.luminance() > scheme.surfaceContainer.luminance())
        assertTrue(scheme.surfaceContainer.luminance() > scheme.surfaceContainerHigh.luminance())
        assertTrue(scheme.surfaceContainerHigh.luminance() > scheme.surfaceContainerHighest.luminance())
    }

    @Test
    fun allSchemesMeetWcagAaTextContrast() {
        val schemes = mapOf(
            "dark" to AliaColorScheme.getColorScheme(
                isDark = true,
                isAmoled = false,
                overrideDarkSurfaceContainers = true,
            ),
            "amoled" to AliaColorScheme.getColorScheme(
                isDark = true,
                isAmoled = true,
                overrideDarkSurfaceContainers = true,
            ),
            "light" to AliaColorScheme.getColorScheme(
                isDark = false,
                isAmoled = false,
                overrideDarkSurfaceContainers = true,
            ),
        )

        schemes.forEach { (name, scheme) ->
            assertAaContrast("$name onBackground/background", scheme.onBackground, scheme.background)
            assertAaContrast("$name onSurface/surface", scheme.onSurface, scheme.surface)
            assertAaContrast("$name onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface)
            assertAaContrast(
                "$name onSurfaceVariant/surfaceContainerHigh",
                scheme.onSurfaceVariant,
                scheme.surfaceContainerHigh,
            )
            assertAaContrast(
                "$name onSurfaceVariant/surfaceContainerHighest",
                scheme.onSurfaceVariant,
                scheme.surfaceContainerHighest,
            )
            assertAaContrast("$name onPrimary/primary", scheme.onPrimary, scheme.primary)
            assertAaContrast("$name onSecondary/secondary", scheme.onSecondary, scheme.secondary)
            assertAaContrast("$name onTertiary/tertiary", scheme.onTertiary, scheme.tertiary)
            assertAaContrast("$name onError/error", scheme.onError, scheme.error)
        }
    }

    private fun assertAaContrast(label: String, foreground: Color, background: Color) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(ratio >= 4.5f, "$label contrast ratio was $ratio, expected >= 4.5")
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val l1 = first.luminance()
        val l2 = second.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }
}
