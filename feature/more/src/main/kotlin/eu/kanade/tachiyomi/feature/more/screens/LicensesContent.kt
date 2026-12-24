package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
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
    TachiScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.about_open_source_licenses), onBack = onBack) },
    ) { padding ->
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            licenseDialogConfirmText = stringResource(android.R.string.ok),
        )
    }
}
