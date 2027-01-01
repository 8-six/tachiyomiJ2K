package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class SourceSettingsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the visible settings are loaded`() =
        withViewModel(FakeSourceSettingsRepository(SETTINGS + HIDDEN)) { _, viewModel ->
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(SETTINGS, viewModel.state.value.items)
        }

    @Test
    fun `a source whose settings cannot be read is unavailable`() =
        withViewModel(FakeSourceSettingsRepository(settings = null)) { _, viewModel ->
            assertFalse(viewModel.state.value.isLoading)
            assertTrue(viewModel.state.value.isUnavailable)
        }

    @Test
    fun `a change is stored and the list shows the source's settings after it`() =
        withViewModel(FakeSourceSettingsRepository(SETTINGS)) { repository, viewModel ->
            val change = SourceSettingChange.Checked(key = NSFW.key, isChecked = false)

            viewModel.onEvent(SourceSettingsEvent.Changed(change))
            advanceUntilIdle()

            assertEquals(listOf<SourceSettingChange>(change), repository.changes)
            assertEquals(
                NSFW.copy(isChecked = false),
                viewModel.state.value.items
                    .first(),
            )
        }

    @Test
    fun `a pick from a dialog closes it and stores the value`() =
        withViewModel(FakeSourceSettingsRepository(SETTINGS)) { _, viewModel ->
            viewModel.onEvent(SourceSettingsEvent.DialogOpened(QUALITY.key))
            assertEquals(QUALITY, viewModel.state.value.dialogItem)

            viewModel
                .onEvent(SourceSettingsEvent.Changed(SourceSettingChange.Selected(key = QUALITY.key, value = "low")))
            advanceUntilIdle()

            assertNull(viewModel.state.value.openDialog)
            assertEquals(QUALITY.copy(value = "low"), viewModel.state.value.items[1])
        }

    @Test
    fun `a failed write keeps the list and shows a notice until it is shown`() =
        withViewModel(FakeSourceSettingsRepository(SETTINGS)) { repository, viewModel ->
            repository.isFailing = true

            viewModel
                .onEvent(SourceSettingsEvent.Changed(SourceSettingChange.Checked(key = NSFW.key, isChecked = false)))
            advanceUntilIdle()

            assertEquals(SETTINGS, viewModel.state.value.items)
            assertEquals(SourceSettingsNotice.SaveFailed, viewModel.state.value.notice)

            viewModel.onEvent(SourceSettingsEvent.NoticeShown)
            assertNull(viewModel.state.value.notice)
        }

    @Test
    fun `clearing the cookies says how many there were`() =
        withViewModel(FakeSourceSettingsRepository(SETTINGS)) { repository, viewModel ->
            repository.cookies = 3

            viewModel.onEvent(SourceSettingsEvent.ClearCookiesClicked)
            advanceUntilIdle()

            assertEquals(SourceSettingsNotice.CookiesCleared(3), viewModel.state.value.notice)
            assertEquals(SETTINGS, viewModel.state.value.items)
        }

    private fun withViewModel(
        repository: FakeSourceSettingsRepository,
        block: suspend TestScope.(FakeSourceSettingsRepository, SourceSettingsViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        val viewModel = SourceSettingsViewModel(sourceId = SOURCE_ID, repository = repository)

        advanceUntilIdle()
        block(repository, viewModel)
    }

    private companion object {
        const val SOURCE_ID = 7L

        val NSFW = SourceSettingItem.Switch(key = "nsfw", title = "Show adult titles", isChecked = true)
        val QUALITY =
            SourceSettingItem.Select(
                key = "quality",
                title = "Image quality",
                options =
                    listOf(
                        SourceSettingOption(label = "Original", value = "high"),
                        SourceSettingOption(label = "Data saver", value = "low"),
                    ),
                value = "high",
            )
        val HIDDEN = SourceSettingItem.Text(key = "hidden", title = "Hidden", isVisible = false)
        val SETTINGS = listOf(NSFW, QUALITY)
    }
}
