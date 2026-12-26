package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.widget.rememberCollapsingHeaderTitleAlpha
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun PreferenceScaffold(
    titleRes: StringResource,
    actions: @Composable RowScope.() -> Unit = {},
    onBackPressed: (() -> Unit)? = null,
    itemsProvider: @Composable () -> List<Preference>,
) {
    val listState = rememberLazyListState()
    val titleAlpha = rememberCollapsingHeaderTitleAlpha(listState)
    val title = stringResource(titleRes)

    Scaffold(
        topBar = {
            AppBar(
                title = title,
                titleAlpha = titleAlpha,
                navigateUp = onBackPressed,
                actions = actions,
                scrollBehavior = it,
            )
        },
        content = { contentPadding ->
            PreferenceScreen(
                items = itemsProvider(),
                headerTitle = title,
                listState = listState,
                contentPadding = contentPadding,
            )
        },
    )
}
