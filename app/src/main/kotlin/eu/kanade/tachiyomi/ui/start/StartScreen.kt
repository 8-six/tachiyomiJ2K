package eu.kanade.tachiyomi.ui.start

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme

// Macrobenchmarks find the list by this tag, exposed as a resource id.
const val START_LIST_TAG = "start_list"

@Composable
fun StartScreen(
    viewModel: StartViewModel,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StartContent(
        state = state,
        onEvent = { event ->
            // Library is the only section with a screen; the others still only toggle their selection.
            if (event == StartEvent.SectionClicked(StartSection.Library)) onOpenLibrary() else viewModel.onEvent(event)
        },
        modifier = modifier,
    )
}

@Composable
fun StartContent(
    state: StartUiState,
    onEvent: (StartEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.semantics { testTagsAsResourceId = true }) { padding ->
        LazyColumn(
            modifier = Modifier.testTag(START_LIST_TAG),
            contentPadding = padding,
        ) {
            item {
                StartHeader(modifier = Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 24.dp)))
            }

            items(state.sections, key = { it.name }) { section ->
                StartSectionItem(
                    section = section,
                    selected = section == state.selected,
                    onClick = { onEvent(StartEvent.SectionClicked(section)) },
                )
            }
        }
    }
}

@Composable
private fun StartHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = stringResource(R.string.start_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(R.string.start_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StartSectionItem(
    section: StartSection,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        supportingContent =
            if (selected) {
                { Text(text = stringResource(R.string.start_section_selected)) }
            } else {
                null
            },
    ) {
        Text(text = stringResource(section.title))
    }
}

@Preview
@Composable
private fun StartContentPreview() {
    TachiTheme(dynamicColor = false) {
        StartContent(state = StartUiState(selected = StartSection.Browse), onEvent = {})
    }
}
