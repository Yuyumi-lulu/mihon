package eu.kanade.tachiyomi.ui.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.manga.model.MangaCover
import kotlin.time.Instant

class ContinueReadingStateTest {

    private fun sampleHistory(
        mangaId: Long = 10L,
        chapterId: Long = 42L,
        chapterNumber: Double = 12.5,
        readAtMillis: Long = 1_700_000_000_000L,
    ) = HistoryWithRelations(
        id = 1L,
        chapterId = chapterId,
        mangaId = mangaId,
        title = "Sample Manga",
        chapterNumber = chapterNumber,
        readAt = Instant.fromEpochMilliseconds(readAtMillis),
        readDuration = 120_000L,
        coverData = MangaCover(
            mangaId = mangaId,
            sourceId = 1L,
            isMangaFavorite = true,
            url = null,
            lastModified = null,
        ),
    )

    @Test
    fun returnsNullWhenHistoryIsEmpty() {
        assertNull(resolveContinueReadingItem(latestHistory = null, dismissedKey = ""))
    }

    @Test
    fun returnsItemWhenNotDismissed() {
        val history = sampleHistory()
        val item = resolveContinueReadingItem(latestHistory = history, dismissedKey = "")

        assertNotNull(item)
        assertEquals("10:42:1700000000000", item?.key)
        assertEquals(10L, item?.mangaId)
        assertEquals(42L, item?.chapterId)
        assertEquals("Sample Manga", item?.title)
        assertEquals(12.5, item?.chapterNumber)
    }

    @Test
    fun hidesItemWhenDismissedKeyMatches() {
        val history = sampleHistory()
        val dismissedKey = continueReadingKey(mangaId = 10L, chapterId = 42L, readAtMillis = 1_700_000_000_000L)

        assertNull(resolveContinueReadingItem(latestHistory = history, dismissedKey = dismissedKey))
    }

    @Test
    fun reappearsWhenChapterOrTimestampChanges() {
        val previousDismissed = continueReadingKey(mangaId = 10L, chapterId = 42L, readAtMillis = 1_700_000_000_000L)

        val nextChapter = resolveContinueReadingItem(
            latestHistory = sampleHistory(chapterId = 43L, chapterNumber = 13.0),
            dismissedKey = previousDismissed,
        )
        assertNotNull(nextChapter)
        assertEquals(43L, nextChapter?.chapterId)

        val newerRead = resolveContinueReadingItem(
            latestHistory = sampleHistory(readAtMillis = 1_700_000_005_000L),
            dismissedKey = previousDismissed,
        )
        assertNotNull(newerRead)
        assertEquals("10:42:1700000005000", newerRead?.key)
    }

    @Test
    fun preservesUnknownChapterNumber() {
        val item = resolveContinueReadingItem(
            latestHistory = sampleHistory(chapterNumber = -1.0),
            dismissedKey = "",
        )
        assertEquals(-1.0, item?.chapterNumber)
    }
}
