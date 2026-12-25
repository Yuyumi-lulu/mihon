package eu.kanade.tachiyomi.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.ui.UiPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.history.interactor.GetHistory
import tachiyomi.domain.history.interactor.GetNextChapters
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.manga.model.MangaCover

@Immutable
data class ContinueReadingItem(
    val key: String,
    val mangaId: Long,
    val chapterId: Long,
    val title: String,
    val chapterNumber: Double,
    val coverData: MangaCover,
)

internal fun continueReadingKey(mangaId: Long, chapterId: Long, readAtMillis: Long): String =
    "$mangaId:$chapterId:$readAtMillis"

internal fun resolveContinueReadingItem(
    latestHistory: HistoryWithRelations?,
    dismissedKey: String,
): ContinueReadingItem? {
    latestHistory ?: return null
    val key = continueReadingKey(
        mangaId = latestHistory.mangaId,
        chapterId = latestHistory.chapterId,
        readAtMillis = latestHistory.readAt?.toEpochMilliseconds() ?: 0L,
    )
    if (key == dismissedKey) return null
    return ContinueReadingItem(
        key = key,
        mangaId = latestHistory.mangaId,
        chapterId = latestHistory.chapterId,
        title = latestHistory.title,
        chapterNumber = latestHistory.chapterNumber,
        coverData = latestHistory.coverData,
    )
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HomeViewModel(
    private val getHistory: GetHistory,
    private val getNextChapters: GetNextChapters,
    private val uiPreferences: UiPreferences,
) : ViewModel() {

    private val _events = Channel<Event>(Channel.BUFFERED)
    val events: Flow<Event> = _events.receiveAsFlow()

    val continueReading: StateFlow<ContinueReadingItem?> = combine(
        getHistory.subscribe("")
            .map { it.firstOrNull() }
            .distinctUntilChanged()
            .catch { error ->
                logcat(LogPriority.ERROR, error)
                emit(null)
            },
        uiPreferences.dismissedContinueReadingKey.changes()
            .distinctUntilChanged(),
        ::resolveContinueReadingItem,
    )
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun dismissContinueReading(key: String) {
        uiPreferences.dismissedContinueReadingKey.set(key)
    }

    fun openContinueReading(item: ContinueReadingItem) {
        viewModelScope.launch {
            val nextChapter = runCatching {
                withContext(Dispatchers.IO) {
                    getNextChapters.await(item.mangaId, item.chapterId, onlyUnread = false).firstOrNull()
                }
            }.getOrNull()
            _events.send(
                Event.OpenReader(
                    mangaId = nextChapter?.mangaId ?: item.mangaId,
                    chapterId = nextChapter?.id ?: item.chapterId,
                ),
            )
        }
    }

    sealed interface Event {
        data class OpenReader(val mangaId: Long, val chapterId: Long) : Event
    }
}
