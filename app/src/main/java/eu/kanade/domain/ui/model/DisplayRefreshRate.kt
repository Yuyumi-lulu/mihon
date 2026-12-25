package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

enum class DisplayRefreshRate(
    val titleRes: StringResource,
    val targetHz: Float?,
) {
    SYSTEM(MR.strings.pref_refresh_rate_system, null),
    HZ_60(MR.strings.pref_refresh_rate_60, 60f),
    HZ_90(MR.strings.pref_refresh_rate_90, 90f),
    HZ_120(MR.strings.pref_refresh_rate_120, 120f),
    MAX(MR.strings.pref_refresh_rate_max, null),
}
