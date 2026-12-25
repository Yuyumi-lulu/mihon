package tachiyomi.presentation.core.components.material

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Extra bottom clearance reserved by the overlaid floating navigation dock on phone layouts.
 * Screens rendered inside the dock host union this into their Scaffold insets so scroll content,
 * fast scrollers, snackbars, and FABs clear the floating capsule cleanly.
 */
val LocalFloatingNavBarClearance = compositionLocalOf { 0.dp }
