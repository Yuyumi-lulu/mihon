package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.zIndex
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.GlassEdge
import tachiyomi.presentation.core.components.material.ProgressiveBlurDirection
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.components.material.isLiquidGlassBlurSupported
import tachiyomi.presentation.core.components.material.liquidGlassBarSurface
import tachiyomi.presentation.core.components.material.liquidGlassSource
import tachiyomi.presentation.core.components.material.rememberLiquidGlassBackdropState
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.LocalLiquidGlassEnabled

@Composable
fun TabbedScreen(
    titleRes: StringResource,
    tabs: List<TabContent>,
    state: PagerState = rememberPagerState { tabs.size },
    searchQuery: String? = null,
    onChangeSearchQuery: (String?) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    var tabsHeightPx by remember { mutableIntStateOf(0) }
    val pagerBackdrop = rememberLiquidGlassBackdropState()
    val recordPagerBackdrop = glassEnabled && isLiquidGlassBlurSupported()

    Scaffold(
        topBar = { scrollBehavior ->
            val tab = tabs[state.currentPage]
            val searchEnabled = tab.searchEnabled

            SearchToolbar(
                titleContent = { AppBarTitle(stringResource(titleRes), prominent = true) },
                prominentTitle = true,
                searchEnabled = searchEnabled,
                searchQuery = if (searchEnabled) searchQuery else null,
                onChangeSearchQuery = onChangeSearchQuery,
                actions = { AppBarActions(tab.actions) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        val tabsHeightDp = with(density) { tabsHeightPx.toDp() }
        val tabContentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + tabsHeightDp,
            bottom = contentPadding.calculateBottomPadding(),
            start = contentPadding.calculateStartPadding(layoutDirection),
            end = contentPadding.calculateEndPadding(layoutDirection),
        )

        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassSource(
                        state = pagerBackdrop,
                        enabled = recordPagerBackdrop,
                        backgroundColor = MaterialTheme.colorScheme.background,
                    ),
                state = state,
                verticalAlignment = Alignment.Top,
            ) { page ->
                tabs[page].content(
                    tabContentPadding,
                    snackbarHostState,
                )
            }

            PrimaryTabRow(
                selectedTabIndex = state.currentPage,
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
                    )
                    .zIndex(1f),
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = state.currentPage == index,
                        onClick = { scope.launch { state.animateScrollToPage(index) } },
                        text = { TabText(text = stringResource(tab.titleRes), badgeCount = tab.badgeNumber) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
)
