package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val REPO_ADD_TAG = "repo_add"

/** The repositories the extensions come from, under a title that adds one. */
internal fun LazyListScope.repositories(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    onOpen: (String) -> Unit,
) {
    item(key = "repositories", contentType = "title") {
        TachiSectionTitle(
            title = stringResource(R.string.repos_section),
            modifier = tachiRowMotion(),
            action = {
                TachiTextButton(
                    onClick = { onEvent(ReposEvent.AddClicked()) },
                    modifier = Modifier.testTag(REPO_ADD_TAG),
                ) {
                    Text(text = stringResource(R.string.repos_section_add))
                }
            },
        )
    }

    if (state.isFailed) {
        item(key = "repositories_failed", contentType = "failed") {
            FailedRow(
                onRetry = { onEvent(ReposEvent.Retried) },
                modifier = tachiRowMotion().tachiCardRow(isFirst = true, isLast = true),
            )
        }
    }

    itemsIndexed(
        items = state.repos,
        key = { _, repo -> "${repo.kind}/${repo.url}" },
        contentType = { _, _ -> "repository" },
    ) { index, repo ->
        RepoRow(
            repo = repo,
            onEvent = onEvent,
            onOpen = onOpen,
            modifier = tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == state.repos.lastIndex),
        )
    }
}

@Composable
private fun FailedRow(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCompactRow(
        title = stringResource(R.string.repos_section),
        summary = stringResource(R.string.repos_failed),
        icon = null,
        modifier = modifier,
        isProblem = true,
    ) {
        RowButton(label = stringResource(UiR.string.ui_retry), onClick = onRetry)
    }
}
