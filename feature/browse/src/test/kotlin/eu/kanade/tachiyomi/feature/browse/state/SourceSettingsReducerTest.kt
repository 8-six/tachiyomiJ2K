package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SourceSettingsReducerTest {
    @Test
    fun `a disabled or unknown setting opens no dialog`() {
        val state = SourceSettingsUiState(isLoading = false, items = listOf(TEXT, DISABLED))

        assertNull(state.reduce(SourceSettingsEvent.DialogOpened(DISABLED.key)).openDialog)
        assertNull(state.reduce(SourceSettingsEvent.DialogOpened("missing")).openDialog)
        assertEquals(TEXT.key, state.reduce(SourceSettingsEvent.DialogOpened(TEXT.key)).openDialog)
    }

    @Test
    fun `a repeated key keeps the first setting so the list keys stay unique`() {
        val state = SourceSettingsUiState().loaded(listOf(TEXT, TEXT.copy(title = "Again")))

        assertEquals(listOf<SourceSettingItem>(TEXT), state.items)
    }

    private companion object {
        val TEXT = SourceSettingItem.EditText(key = "user", title = "User", text = "")
        val DISABLED = SourceSettingItem.EditText(key = "pass", title = "Pass", text = "", isEnabled = false)
    }
}
