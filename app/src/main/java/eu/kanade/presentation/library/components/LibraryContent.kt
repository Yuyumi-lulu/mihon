package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.core.preference.PreferenceMutableState
import eu.kanade.tachiyomi.ui.library.LibraryItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.presentation.core.components.material.GlassEdge
import tachiyomi.presentation.core.components.material.ProgressiveBlurDirection
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.isLiquidGlassBlurSupported
import tachiyomi.presentation.core.components.material.liquidGlassBarSurface
import tachiyomi.presentation.core.components.material.liquidGlassSource
import tachiyomi.presentation.core.components.material.rememberLiquidGlassBackdropState
import tachiyomi.presentation.core.theme.LocalLiquidGlassEnabled
import kotlin.time.Duration.Companion.seconds

@Composable
fun LibraryContent(
    categories: List<Category>,
    searchQuery: String?,
    selection: Set<Long>,
    contentPadding: PaddingValues,
    currentPage: Int,
    hasActiveFilters: Boolean,
    showPageTabs: Boolean,
    onChangeCurrentPage: (Int) -> Unit,
    onClickManga: (Long) -> Unit,
    onContinueReadingClicked: ((LibraryManga) -> Unit)?,
    onToggleSelection: (Category, LibraryManga) -> Unit,
    onToggleRangeSelection: (Category, LibraryManga) -> Unit,
    onRefresh: suspend () -> Boolean,
    onGlobalSearchClicked: () -> Unit,
    getItemCountForCategory: (Category) -> Int?,
    getDisplayMode: (Int) -> PreferenceMutableState<LibraryDisplayMode>,
    getColumnsForOrientation: (Boolean) -> PreferenceMutableState<Int>,
    getItemsForCategory: (Category) -> List<LibraryItem>,
) {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val pagerState = rememberPagerState(currentPage) { categories.size }
    val showTabs =
        showPageTabs && categories.isNotEmpty() && (categories.size > 1 || !categories.first().isSystemCategory)
    var tabsHeightPx by remember { mutableIntStateOf(0) }
    val tabsHeightDp = if (showTabs) with(density) { tabsHeightPx.toDp() } else 0.dp
    val pagerTopPadding = contentPadding.calculateTopPadding() + tabsHeightDp
    val pagerContentPadding = PaddingValues(
        top = pagerTopPadding,
        bottom = contentPadding.calculateBottomPadding(),
        start = contentPadding.calculateStartPadding(layoutDirection),
        end = contentPadding.calculateEndPadding(layoutDirection),
    )
    // Local backdrop keeps LibraryTabs outside its own source so blur never self-records.
    val pagerBackdrop = rememberLiquidGlassBackdropState()
    val recordPagerBackdrop = showTabs && glassEnabled && isLiquidGlassBlurSupported()

    val scope = rememberCoroutineScope()
    var isRefreshing by remember(pagerState.currentPage) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassSource(
                    state = pagerBackdrop,
                    enabled = recordPagerBackdrop,
                    backgroundColor = MaterialTheme.colorScheme.background,
                ),
        ) {
            PullRefresh(
                refreshing = isRefreshing,
                enabled = selection.isEmpty(),
                indicatorPadding = PaddingValues(top = pagerTopPadding),
                onRefresh = {
                    scope.launch {
                        if (!onRefresh()) return@launch
                        // Fake refresh status but hide it after a second as it's a long running task
                        isRefreshing = true
                        delay(1.seconds)
                        isRefreshing = false
                    }
                },
            ) {
                LibraryPager(
                    state = pagerState,
                    contentPadding = pagerContentPadding,
                    hasActiveFilters = hasActiveFilters,
                    selection = selection,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    getCategoryForPage = { page -> categories[page] },
                    getDisplayMode = getDisplayMode,
                    getColumnsForOrientation = getColumnsForOrientation,
                    getItemsForCategory = getItemsForCategory,
                    onClickManga = { category, manga ->
                        if (selection.isNotEmpty()) {
                            onToggleSelection(category, manga)
                        } else {
                            onClickManga(manga.manga.id)
                        }
                    },
                    onLongClickManga = onToggleRangeSelection,
                    onClickContinueReading = onContinueReadingClicked,
                )
            }
        }

        if (showTabs) {
            LaunchedEffect(categories) {
                if (categories.size <= pagerState.currentPage) {
                    pagerState.scrollToPage(categories.size - 1)
                }
            }
            LibraryTabs(
                categories = categories,
                pagerState = pagerState,
                getItemCountForCategory = getItemCountForCategory,
                onTabItemClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(it)
                    }
                },
                containerColor = if (glassEnabled) Color.Transparent else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        start = contentPadding.calculateStartPadding(layoutDirection),
                        end = contentPadding.calculateEndPadding(layoutDirection),
                    )
                    .onSizeChanged { tabsHeightPx = it.height }
                    .then(
                        if (glassEnabled) {
                            Modifier.liquidGlassBarSurface(
                                backdropState = pagerBackdrop,
                                glassEnabled = true,
                                isLightSurface = isLightSurface,
                                fallbackColor = MaterialTheme.colorScheme.surface,
                                edge = GlassEdge.Bottom,
                                progressiveDirection = ProgressiveBlurDirection.TopToBottom,
                            )
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onChangeCurrentPage(pagerState.currentPage)
    }
}
