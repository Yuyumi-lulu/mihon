package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.ContinueReadingPill
import eu.kanade.presentation.components.FloatingBottomNavBar
import eu.kanade.presentation.components.FloatingNavTab
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseShowExtensionsEvent
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.predictiveBackPop
import mihon.core.navigation.rememberNavigator
import mihon.core.navigation.rememberPredictiveBackNavEntryDecorator
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialFadeThroughIn
import soup.compose.material.motion.animation.materialFadeThroughOut
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.backdrop.backdrops.layerBackdrop
import tachiyomi.presentation.core.components.backdrop.backdrops.rememberLayerBackdrop
import tachiyomi.presentation.core.components.material.LocalFloatingNavBarClearance
import tachiyomi.presentation.core.components.material.ProgressiveBlurDirection
import tachiyomi.presentation.core.components.material.ProgressiveEdgeBlurOverlay
import tachiyomi.presentation.core.components.material.isLiquidGlassBlurSupported
import tachiyomi.presentation.core.components.material.resolveBottomProgressiveBlurHeightDp
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    @Composable
    fun options(isSelected: Boolean): TabOptions

    @Serializable
    data object Library : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_library)
            return TabOptions(
                title = stringResource(MR.strings.label_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Updates : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_updates)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_updates),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object History : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_history)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_manga),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Browse : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_exit)
            return TabOptions(
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }

    @Serializable
    data object More : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit)
            return TabOptions(
                title = stringResource(MR.strings.label_more),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val tabNavigator = rememberNavigator(TopLevelRoute.Library)
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val tabletUi = isTabletUi()
    val uiPreferences = remember { context.appGraph.uiPreferences }

    if (tabletUi) {
        val navigationSuiteState = rememberNavigationSuiteScaffoldState()
        LaunchedEffect(navigationSuiteState) {
            navigationSuiteState.show()
        }

        ResultEffect<ShowBottomNavEvent> {
            navigationSuiteState.show()
        }

        NavigationSuiteScaffold(
            navigationSuiteType = NavigationSuiteType.NavigationRail,
            state = navigationSuiteState,
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationRailContainerColor = MaterialTheme.colorScheme
                    .surfaceColorAtElevation(3.dp),
            ),
            navigationItemVerticalArrangement = Arrangement.Center,
            navigationItems = {
                TABS.fastForEach { NavigationSuiteItem(it, tabNavigator, NavigationSuiteType.NavigationRail) }
            },
        ) {
            HomeTabDisplay(tabNavigator = tabNavigator)
        }
    } else {
        val density = LocalDensity.current
        val homeViewModel = metroViewModel<HomeViewModel>()
        val continueReading by homeViewModel.continueReading.collectAsStateWithLifecycle()
        val glassBlurEnabled by uiPreferences.floatingNavGlassEffect.collectAsState()
        val reduceMotion by uiPreferences.floatingNavReduceMotion.collectAsState()
        var bottomNavVisible by remember { mutableStateOf(true) }
        var dockHeightPx by remember { mutableIntStateOf(0) }
        var navBarHeightPx by remember { mutableIntStateOf(0) }
        var lastContinueReadingItem by remember { mutableStateOf(continueReading) }
        if (continueReading != null) {
            lastContinueReadingItem = continueReading
        }

        LaunchedEffect(homeViewModel) {
            homeViewModel.events.collectLatest { event ->
                when (event) {
                    is HomeViewModel.Event.OpenReader -> {
                        context.startActivity(
                            ReaderActivity.newIntent(context, event.mangaId, event.chapterId),
                        )
                    }
                }
            }
        }

        ResultEffect<ShowBottomNavEvent> {
            bottomNavVisible = it.visible
        }

        val dockClearanceDp = if (bottomNavVisible && dockHeightPx > 0) {
            with(density) { dockHeightPx.toDp() } + DOCK_CONTENT_SPACING
        } else {
            0.dp
        }
        val navBarHeightDp = with(density) { navBarHeightPx.toDp() }
        val bottomBlurHeightDp = resolveBottomProgressiveBlurHeightDp(
            navBarHeightDp = navBarHeightDp,
            featherDp = DOCK_PILL_GAP,
        )
        val backgroundColor = MaterialTheme.colorScheme.background
        val appBackdrop = rememberLayerBackdrop {
            drawRect(backgroundColor)
            drawContent()
        }
        val effectiveGlass = glassBlurEnabled && isLiquidGlassBlurSupported() && bottomNavVisible
        val activeBackdrop = if (effectiveGlass) appBackdrop else null
        val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        val selectedIndex = TABS.indexOf(tabNavigator.current).coerceAtLeast(0)
        val navTabs = TABS.map { tab ->
            val selected = tabNavigator.current == tab
            val options = tab.options(selected)
            val badge = rememberTabBadgeInfo(tab)
            FloatingNavTab(
                key = tab,
                label = options.title,
                icon = options.icon,
                badgeCount = badge.count,
                badgeContentDescription = badge.contentDescription,
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (effectiveGlass) Modifier.layerBackdrop(appBackdrop) else Modifier),
            ) {
                CompositionLocalProvider(LocalFloatingNavBarClearance provides dockClearanceDp) {
                    HomeTabDisplay(tabNavigator = tabNavigator)
                }
            }

            if (bottomNavVisible && glassBlurEnabled && bottomBlurHeightDp > 0.dp) {
                ProgressiveEdgeBlurOverlay(
                    backdrop = activeBackdrop,
                    enabled = true,
                    direction = ProgressiveBlurDirection.BottomToTop,
                    isLightSurface = isLightSurface,
                    fadeBaseColor = backgroundColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(bottomBlurHeightDp),
                )
            }

            AnimatedVisibility(
                visible = bottomNavVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.onSizeChanged { dockHeightPx = it.height },
                ) {
                    AnimatedVisibility(
                        visible = continueReading != null,
                        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
                    ) {
                        val displayItem = lastContinueReadingItem
                        if (displayItem != null) {
                            ContinueReadingPill(
                                item = displayItem,
                                onClick = { homeViewModel.openContinueReading(displayItem) },
                                onDismiss = { homeViewModel.dismissContinueReading(displayItem.key) },
                                glassBlurEnabled = glassBlurEnabled,
                                reduceMotion = reduceMotion,
                                backdrop = activeBackdrop,
                                modifier = Modifier.padding(bottom = DOCK_PILL_GAP),
                            )
                        }
                    }

                    FloatingBottomNavBar(
                        tabs = navTabs,
                        selectedIndex = selectedIndex,
                        onTabSelected = { index -> tabNavigator.replaceAll(TABS[index]) },
                        onTabReselected = { index ->
                            resultEventBus.sendResult(
                                resultKey = TABS[index].reselectEventKey,
                                result = Unit,
                            )
                        },
                        glassBlurEnabled = glassBlurEnabled,
                        reduceMotion = reduceMotion,
                        backdrop = activeBackdrop,
                        modifier = Modifier.onSizeChanged { navBarHeightPx = it.height },
                    )
                }
            }
        }
    }

    ResultEffect<TabEvent> {
        val route = when (it) {
            is TabEvent.Library -> {
                if (it.query != null) resultEventBus.sendResult(LibrarySearchEvent(it.query))
                TopLevelRoute.Library
            }
            TabEvent.Updates -> TopLevelRoute.Updates
            TabEvent.History -> TopLevelRoute.History
            is TabEvent.Browse -> {
                if (it.toExtensions) resultEventBus.sendResult(BrowseShowExtensionsEvent)
                TopLevelRoute.Browse
            }
            is TabEvent.More -> TopLevelRoute.More
        }
        tabNavigator.replaceAll(route)

        if (it is TabEvent.Library && it.mangaIdToOpen != null) {
            navigator.push(MangaRoute(it.mangaIdToOpen))
        }
        if (it is TabEvent.More && it.toDownloads) {
            navigator.push(DownloadQueueRoute)
        }
    }
}

@Composable
private fun HomeTabDisplay(tabNavigator: Navigator) {
    val tabStateHolder = rememberSaveableStateHolder()
    NavigatorDisplay(
        navigator = tabNavigator,
        entryDecorators = listOf(
            remember(tabStateHolder) {
                NavEntryDecorator { entry ->
                    tabStateHolder.SaveableStateProvider(entry.contentKey) { entry.Content() }
                }
            },
            rememberPredictiveBackNavEntryDecorator(tabNavigator),
        ),
        transitionSpec = { spec },
        popTransitionSpec = { spec },
        predictivePopTransitionSpec = { predictiveBackPop() },
        entryProvider = entryProvider {
            entry<TopLevelRoute.Library> {
                LibraryTab()
            }

            entry<TopLevelRoute.Updates> {
                UpdatesTab()
            }

            entry<TopLevelRoute.History> {
                HistoryTab()
            }

            entry<TopLevelRoute.Browse> {
                BrowseTab()
            }

            entry<TopLevelRoute.More> {
                MoreTab()
            }
        },
    )
}

@Composable
private fun NavigationSuiteItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    navigationSuiteType: NavigationSuiteType,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)

    NavigationSuiteItem(
        navigationSuiteType = navigationSuiteType,
        selected = selected,
        onClick = {
            if (!selected) {
                tabNavigator.replaceAll(tab)
            } else {
                resultEventBus.sendResult(
                    resultKey = tab.reselectEventKey,
                    result = Unit,
                )
            }
        },
        icon = {
            Icon(
                painter = options.icon,
                contentDescription = options.title,
            )
        },
        label = {
            Text(
                text = options.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        badge = tabBadge(tab),
    )
}

@Composable
private fun tabBadge(tab: TopLevelRoute): (@Composable () -> Unit)? {
    val badge = rememberTabBadgeInfo(tab)
    if (badge.count <= 0) return null
    return {
        Badge {
            Text(
                text = badge.count.toString(),
                modifier = Modifier.semantics {
                    badge.contentDescription?.let { contentDescription = it }
                },
            )
        }
    }
}

private data class TabBadgeInfo(
    val count: Int,
    val contentDescription: String?,
)

@Composable
private fun rememberTabBadgeInfo(tab: TopLevelRoute): TabBadgeInfo {
    val context = LocalContext.current
    val count by produceState(initialValue = 0, tab) {
        val graph = context.appGraph
        when (tab) {
            is TopLevelRoute.Updates -> {
                combine(
                    graph.libraryPreferences.newShowUpdatesCount.changes(),
                    graph.libraryPreferences.newUpdatesCount.changes(),
                ) { show, count ->
                    if (show) count else 0
                }
                    .collectLatest { value = it }
            }

            is TopLevelRoute.Browse -> {
                graph.sourcePreferences.extensionUpdatesCount.changes()
                    .collectLatest { value = it }
            }

            else -> value = 0
        }
    }
    if (count <= 0) return TabBadgeInfo(count = 0, contentDescription = null)
    val desc = when (tab) {
        is TopLevelRoute.Updates -> pluralStringResource(
            MR.plurals.notification_chapters_generic,
            count = count,
            count,
        )

        is TopLevelRoute.Browse -> pluralStringResource(
            MR.plurals.update_check_notification_ext_updates,
            count = count,
            count,
        )

        else -> null
    }
    return TabBadgeInfo(count = count, contentDescription = desc)
}

private val DOCK_CONTENT_SPACING = 8.dp
private val DOCK_PILL_GAP = 8.dp

sealed interface TabEvent {
    data class Library(val mangaIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data object Updates : TabEvent
    data object History : TabEvent
    data class Browse(val toExtensions: Boolean = false) : TabEvent
    data class More(val toDownloads: Boolean) : TabEvent
}

@Suppress("ConstPropertyName")
private const val TabFadeDuration = 200

data class ShowBottomNavEvent(val visible: Boolean)

data class TabOptions(
    val title: String,
    val icon: Painter,
)

private val spec = materialFadeThroughIn(
    initialScale = 1f,
    durationMillis = TabFadeDuration,
) togetherWith materialFadeThroughOut(durationMillis = TabFadeDuration)

private val TABS: List<TopLevelRoute> = listOf(
    TopLevelRoute.Library,
    TopLevelRoute.Updates,
    TopLevelRoute.History,
    TopLevelRoute.Browse,
    TopLevelRoute.More,
)
