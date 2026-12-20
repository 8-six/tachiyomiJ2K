package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class DuplicatesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<WorkKey>()
    private val migrated = mutableListOf<List<WorkKey>>()

    @Test
    fun `a group lists its works, opens one and migrates the group`() {
        val first = entry(path = "/a", title = "Berserk", sourceName = "MangaDex")
        val second = entry(path = "/b", title = "berserk", sourceName = "Comick")

        show(DuplicatesUiState(isLoading = false, groups = listOf(DuplicateGroup(listOf(first, second)))))

        composeRule.onNodeWithText("Comick").assertIsDisplayed()
        composeRule.onNodeWithText("Berserk").performClick()
        composeRule.onNodeWithText(string(R.string.library_migrate)).performClick()

        assertEquals(listOf(first.key), opened)
        assertEquals(listOf(listOf(first.key, second.key)), migrated)
    }

    @Test
    fun `an empty library says nothing is duplicated`() {
        show(DuplicatesUiState(isLoading = false))

        composeRule.onNodeWithText(string(R.string.library_no_duplicates_found)).assertIsDisplayed()
    }

    private fun show(state: DuplicatesUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DuplicatesContent(
                    state = state,
                    onEntryClick = { key -> opened += key },
                    onMigrate = { keys -> migrated += keys },
                    onBack = {},
                )
            }
        }
    }

    private fun entry(
        path: String,
        title: String,
        sourceName: String,
    ) = DuplicateEntry(
        key = WorkKey(sourceId = 1L, path = path),
        title = title,
        sourceName = sourceName,
        coverUrl = null,
        unreadCount = 0,
    )

    private fun string(id: Int): String = RuntimeEnvironment.getApplication().getString(id)
}
