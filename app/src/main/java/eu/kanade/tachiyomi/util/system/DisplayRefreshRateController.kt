package eu.kanade.tachiyomi.util.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import eu.kanade.domain.ui.model.DisplayRefreshRate
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import kotlin.math.abs
import kotlin.math.roundToInt

private const val REFRESH_RATE_TOLERANCE_HZ = 2.5f

internal data class DisplayModeInfo(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float,
)

/**
 * Selects the best [Display.Mode] ID matching the current physical resolution for [preference].
 * Returns `0` for [DisplayRefreshRate.SYSTEM] or when no compatible mode exists, so resolution never changes.
 */
internal fun selectDisplayModeId(
    modes: List<DisplayModeInfo>,
    currentWidth: Int,
    currentHeight: Int,
    preference: DisplayRefreshRate,
): Int {
    if (preference == DisplayRefreshRate.SYSTEM) return 0
    val sameResolution = modes.filter {
        it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
    }
    if (sameResolution.isEmpty()) return 0

    if (preference == DisplayRefreshRate.MAX) {
        return sameResolution.maxByOrNull { it.refreshRate }?.modeId ?: 0
    }

    val targetHz = preference.targetHz ?: return 0
    val exactMatch = sameResolution
        .filter { abs(it.refreshRate - targetHz) <= REFRESH_RATE_TOLERANCE_HZ }
        .minByOrNull { abs(it.refreshRate - targetHz) }
    if (exactMatch != null) return exactMatch.modeId

    val cappedMatch = sameResolution
        .filter { it.refreshRate <= targetHz + REFRESH_RATE_TOLERANCE_HZ }
        .maxByOrNull { it.refreshRate }
    if (cappedMatch != null) return cappedMatch.modeId

    return sameResolution.minByOrNull { abs(it.refreshRate - targetHz) }?.modeId ?: 0
}

fun Context.maxSupportedRefreshRateHz(): Int? {
    val display = findActivityOrNull()?.currentDisplay()
        ?: getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        ?: return null
    val currentMode = display.mode ?: return null
    return display.supportedModes
        .filter {
            it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
        }
        .maxOfOrNull { it.refreshRate.roundToInt() }
}

fun Activity.applyDisplayRefreshRate(preference: DisplayRefreshRate) {
    val display = currentDisplay() ?: return
    val currentMode = display.mode ?: return
    val modes = display.supportedModes.map { mode ->
        DisplayModeInfo(
            modeId = mode.modeId,
            physicalWidth = mode.physicalWidth,
            physicalHeight = mode.physicalHeight,
            refreshRate = mode.refreshRate,
        )
    }
    val modeId = selectDisplayModeId(
        modes = modes,
        currentWidth = currentMode.physicalWidth,
        currentHeight = currentMode.physicalHeight,
        preference = preference,
    )

    val attrs = window.attributes
    if (attrs.preferredDisplayModeId == modeId) return

    attrs.preferredDisplayModeId = modeId
    try {
        window.attributes = attrs
    } catch (e: RuntimeException) {
        logcat(LogPriority.WARN, e) { "Failed to apply display mode $modeId" }
    }
}

private fun Activity.currentDisplay(): Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    display
} else {
    @Suppress("DEPRECATION")
    windowManager.defaultDisplay
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}
