package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.MoreTopBar

/**
 * The open source licenses of the app's libraries, opened from About as in J2K. [libraries] is null while the build's
 * generated list loads; a tap on a library shows its license.
 */
@Composable
fun LicensesContent(
    libraries: Libs?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    TachiScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.about_open_source_licenses), onBack = onBack) },
    ) { padding ->
        if (libraries == null) {
            DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LibraryList(libraries = libraries.libraries, contentPadding = padding, onOpen = { id -> openId = id })
        }
    }

    libraries?.libraries?.find { library -> library.uniqueId == openId }?.let { library ->
        LicenseDialog(library = library, onDismiss = { openId = null })
    }
}

@Suppress("UnstableCollections") // The build's list never changes.
@Composable
private fun LibraryList(
    libraries: List<Library>,
    contentPadding: PaddingValues,
    onOpen: (id: String) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize().tachiFadeIn(Unit), contentPadding = contentPadding) {
        itemsIndexed(items = libraries, key = { _, library -> library.uniqueId }) { index, library ->
            TachiSettingRow(
                modifier =
                    Modifier
                        .tachiCardRow(isFirst = index == 0, isLast = index == libraries.lastIndex)
                        .clickable(role = Role.Button) { onOpen(library.uniqueId) },
                isOnCard = true,
                supportingContent = library.credits().ifEmpty { null }?.let { credits -> { Text(credits) } },
                trailingContent =
                    library.artifactVersion?.let { version ->
                        {
                            Text(
                                text = version,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
            ) {
                Text(library.name)
            }
        }
    }
}

// Who made it, then the licenses it comes under.
private fun Library.credits(): String {
    val authors = developers.mapNotNull { developer -> developer.name }.filter(String::isNotBlank)
    val author = authors.joinToString().ifEmpty { organization?.name.orEmpty() }

    return (listOf(author) + licenses.map { license -> license.name }).filter(String::isNotBlank).joinToString(" • ")
}

@Composable
private fun LicenseDialog(
    library: Library,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(library.name) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                library.licenses.forEach { license ->
                    Text(text = license.licenseContent?.takeIf(String::isNotBlank) ?: license.name)
                }
            }
        },
        confirmButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
    )
}
