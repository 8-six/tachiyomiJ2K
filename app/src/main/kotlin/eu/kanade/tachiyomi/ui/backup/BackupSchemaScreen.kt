package eu.kanade.tachiyomi.ui.backup

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import kotlinx.coroutines.launch

const val BACKUP_SCHEMA_COPY_TAG = "backup_schema_copy"

/** J2K's `BackupSchemaController`: the protobuf [schema] of the backup file, to read, select or copy whole. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSchemaScreen(
    schema: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val snackbars = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.backup_schema)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_up),
                        onClick = onBack,
                    )
                },
                actions = {
                    TachiIconButton(
                        icon = ImageVector.vectorResource(R.drawable.ic_content_copy_24dp),
                        contentDescription = stringResource(R.string.backup_schema_copy),
                        onClick = {
                            scope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(title, schema)))

                                // Android 13 shows its own confirmation for a copy.
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    snackbars.showSnackbar(resources.getString(R.string.backup_schema_copied))
                                }
                            }
                        },
                        modifier = Modifier.testTag(BACKUP_SCHEMA_COPY_TAG),
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        SelectionContainer(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = schema,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
            )
        }
    }
}

@Preview
@Composable
private fun BackupSchemaScreenPreview() {
    TachiTheme(dynamicColor = false) {
        BackupSchemaScreen(schema = "message Backup {\n  repeated BackupManga backupManga = 1;\n}", onBack = {})
    }
}
