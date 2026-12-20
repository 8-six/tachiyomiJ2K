package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.WORKER_ACTION_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.settings.components.WORKER_CANCEL_TAG
import eu.kanade.tachiyomi.feature.settings.components.WORKER_RUN_TAG
import eu.kanade.tachiyomi.feature.settings.state.WorkerAction
import eu.kanade.tachiyomi.feature.settings.state.WorkerActionType
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoEvent
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoNotice
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1000dp-450dpi", fontScale = 0.85f)
class WorkerInfoScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<WorkerInfoEvent>()

    @Test
    fun `works are listed under J2K's groups with their state`() {
        show(WORKERS)

        composeRule.onNodeWithText(string(R.string.worker_group_enqueued)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.worker_library_update)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.worker_state_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.worker_downloads)).assertIsDisplayed()
        composeRule.onNodeWithText("ID: 4f6c2b1e-library").assertIsDisplayed()
        composeRule.onNodeWithText("Tags: backup_creator").assertIsDisplayed()
    }

    @Test
    fun `an empty group says so`() {
        show(WorkerInfoUiState(isLoading = false))

        composeRule.onAllNodesWithText(string(R.string.worker_none)).assertCountEquals(3)
    }

    @Test
    fun `run and cancel are offered where they apply and send their events`() {
        show(WORKERS)

        // Run only on the runnable queued work; cancel on the queued and the running ones, not on the failed one.
        composeRule.onAllNodesWithTag(WORKER_RUN_TAG).assertCountEquals(1)
        composeRule.onAllNodesWithTag(WORKER_CANCEL_TAG).assertCountEquals(2)

        composeRule.onNodeWithTag(WORKER_RUN_TAG).assertHeightIsAtLeast(48.dp).performClick()
        composeRule
            .onAllNodesWithTag(WORKER_CANCEL_TAG)
            .onFirst()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        val library = WORKERS.workers.first()

        assertEquals(
            listOf(WorkerInfoEvent.RunRequested(library), WorkerInfoEvent.CancelRequested(library)),
            events,
        )
    }

    @Test
    fun `the confirmation names the job and confirms through its button`() {
        val library = WORKERS.workers.first()

        show(WORKERS.copy(pendingAction = WorkerAction(library, WorkerActionType.CANCEL)))

        composeRule
            .onNodeWithText(string(R.string.worker_cancel_confirm, string(R.string.worker_library_update)))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(WORKER_ACTION_CONFIRM_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<WorkerInfoEvent>(WorkerInfoEvent.ActionConfirmed), events)
    }

    @Test
    fun `a result shows once and copy has a label`() {
        show(WORKERS.copy(notice = WorkerInfoNotice.STARTED))

        composeRule.onNodeWithText(string(R.string.worker_started)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.worker_copy)).assertHeightIsAtLeast(48.dp)
        assertEquals(listOf<WorkerInfoEvent>(WorkerInfoEvent.NoticeShown), events)
    }

    private fun show(state: WorkerInfoUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                WorkerInfoScreen(state = state, onEvent = { event -> events += event }, onBack = {})
            }
        }
    }

    private fun string(
        @StringRes id: Int,
        vararg arguments: Any,
    ): String = RuntimeEnvironment.getApplication().getString(id, *arguments)
}
