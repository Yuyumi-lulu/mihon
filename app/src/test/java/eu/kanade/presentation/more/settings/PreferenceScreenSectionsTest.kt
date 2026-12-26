package eu.kanade.presentation.more.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PreferenceScreenSectionsTest {

    @Test
    fun buildPreferenceSectionsGroupsStandaloneItemsAndAttachesInfoFooters() {
        val items = listOf(
            Preference.PreferenceItem.TextPreference(title = "Top 1"),
            Preference.PreferenceItem.TextPreference(title = "Hidden", visible = false),
            Preference.PreferenceItem.InfoPreference(title = "Top footer"),
            Preference.PreferenceItem.TextPreference(title = "Top 2"),
            Preference.PreferenceGroup(
                title = "Empty hidden group",
                visible = false,
                preferenceItems = listOf(Preference.PreferenceItem.TextPreference(title = "Ignored")),
            ),
            Preference.PreferenceGroup(
                title = "Display",
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(title = "Theme"),
                    Preference.PreferenceItem.TextPreference(title = "Hidden inside group", visible = false),
                    Preference.PreferenceItem.InfoPreference(title = "Display info"),
                ),
            ),
        )

        val sections = buildPreferenceSections(items)
        assertEquals(3, sections.size)

        assertNull(sections[0].header)
        assertEquals(listOf("Top 1"), sections[0].items.map { it.title })
        assertEquals(listOf("Top footer"), sections[0].footers)

        assertNull(sections[1].header)
        assertEquals(listOf("Top 2"), sections[1].items.map { it.title })
        assertEquals(emptyList<String>(), sections[1].footers)

        assertEquals("Display", sections[2].header)
        assertEquals(listOf("Theme"), sections[2].items.map { it.title })
        assertEquals(listOf("Display info"), sections[2].footers)
    }

    @Test
    fun buildPreferenceSectionsSkipsGroupsWithNoVisibleEntries() {
        val items = listOf(
            Preference.PreferenceGroup(
                title = "All hidden",
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(title = "Secret", visible = false),
                ),
            ),
        )

        assertEquals(emptyList<PreferenceCardSection>(), buildPreferenceSections(items))
    }

    @Test
    fun findHighlightedSectionIndexMatchesHeaderOrItemTitle() {
        val sections = listOf(
            PreferenceCardSection(
                header = null,
                items = listOf(Preference.PreferenceItem.TextPreference(title = "Storage location")),
                footers = emptyList(),
            ),
            PreferenceCardSection(
                header = "Appearance",
                items = listOf(Preference.PreferenceItem.TextPreference(title = "Refresh rate")),
                footers = emptyList(),
            ),
        )

        assertEquals(0, sections.findHighlightedSectionIndex("Storage location"))
        assertEquals(1, sections.findHighlightedSectionIndex("Appearance"))
        assertEquals(1, sections.findHighlightedSectionIndex("Refresh rate"))
        assertEquals(-1, sections.findHighlightedSectionIndex("Missing"))
    }
}
