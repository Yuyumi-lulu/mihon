package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.SettingsGroupCard
import eu.kanade.presentation.more.settings.widget.SettingsIconTextInset
import eu.kanade.presentation.more.settings.widget.SettingsPageHeader
import eu.kanade.presentation.more.settings.widget.SettingsRowDivider
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import kotlin.time.Duration.Companion.seconds

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    headerTitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
) {
    val sections = remember(items) { buildPreferenceSections(items) }
    val sectionOffset = if (!headerTitle.isNullOrBlank()) 1 else 0
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(sections, highlightKey) {
            val sectionIndex = sections.findHighlightedSectionIndex(highlightKey)
            if (sectionIndex >= 0) {
                delay(0.5.seconds)
                listState.animateScrollToItem(sectionOffset + sectionIndex)
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding,
    ) {
        if (!headerTitle.isNullOrBlank()) {
            item(key = "settings_page_header") {
                SettingsPageHeader(title = headerTitle)
            }
        }

        itemsIndexed(
            items = sections,
            key = { index, section -> "section_${index}_${section.header.orEmpty()}" },
        ) { index, section ->
            SettingsGroupCard(
                header = section.header,
                footers = section.footers,
                highlightedHeader = section.header == highlightKey,
                topSpacing = if (index == 0) 8.dp else 20.dp,
                showCard = section.items.isNotEmpty(),
            ) {
                section.items.forEachIndexed { itemIndex, item ->
                    PreferenceItem(
                        item = item,
                        highlightKey = highlightKey,
                    )
                    if (itemIndex < section.items.lastIndex) {
                        SettingsRowDivider(
                            insetStart = if (item.icon != null) SettingsIconTextInset else PrefsHorizontalPadding,
                        )
                    }
                }
            }
        }

        item(key = "settings_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

internal data class PreferenceCardSection(
    val header: String?,
    val items: List<Preference.PreferenceItem<*, *>>,
    val footers: List<String>,
)

internal fun buildPreferenceSections(items: List<Preference>): List<PreferenceCardSection> {
    val sections = mutableListOf<PreferenceCardSection>()
    val pendingItems = mutableListOf<Preference.PreferenceItem<*, *>>()
    val pendingFooters = mutableListOf<String>()

    fun flushPending() {
        if (pendingItems.isNotEmpty() || pendingFooters.isNotEmpty()) {
            sections.add(
                PreferenceCardSection(
                    header = null,
                    items = pendingItems.toList(),
                    footers = pendingFooters.toList(),
                ),
            )
            pendingItems.clear()
            pendingFooters.clear()
        }
    }

    items.forEach { preference ->
        if (!preference.visible) return@forEach
        when (preference) {
            is Preference.PreferenceGroup -> {
                flushPending()
                val visibleItems = mutableListOf<Preference.PreferenceItem<*, *>>()
                val footers = mutableListOf<String>()
                preference.preferenceItems.forEach { item ->
                    if (!item.visible) return@forEach
                    if (item is Preference.PreferenceItem.InfoPreference) {
                        footers.add(item.title)
                    } else {
                        visibleItems.add(item)
                    }
                }
                if (visibleItems.isNotEmpty() || footers.isNotEmpty()) {
                    sections.add(
                        PreferenceCardSection(
                            header = preference.title,
                            items = visibleItems,
                            footers = footers,
                        ),
                    )
                }
            }
            is Preference.PreferenceItem.InfoPreference -> {
                pendingFooters.add(preference.title)
            }
            is Preference.PreferenceItem<*, *> -> {
                if (pendingFooters.isNotEmpty()) {
                    flushPending()
                }
                pendingItems.add(preference)
            }
        }
    }
    flushPending()
    return sections
}

internal fun List<PreferenceCardSection>.findHighlightedSectionIndex(highlightKey: String): Int {
    return indexOfFirst { section ->
        section.header == highlightKey || section.items.any { it.title == highlightKey }
    }
}
