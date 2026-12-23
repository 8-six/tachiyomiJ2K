package eu.kanade.tachiyomi.core.ui.components

import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class IncognitoTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the mark shows only while incognito`() {
        val incognito = mutableStateOf(false)

        composeRule.setContent { IncognitoScope(isIncognito = incognito.value) { IncognitoMark() } }
        composeRule.onNodeWithContentDescription("Incognito mode is on").assertDoesNotExist()

        composeRule.runOnIdle { incognito.value = true }
        composeRule.onNodeWithContentDescription("Incognito mode is on").assertExists()
    }

    @Test
    fun `the keyboard is asked not to learn only while incognito`() {
        val connection = BaseInputConnection(View(RuntimeEnvironment.getApplication()), true)
        val request =
            PlatformTextInputMethodRequest { editor ->
                editor.imeOptions = EditorInfo.IME_ACTION_SEARCH
                connection
            }

        val shared = EditorInfo().also { request.withPrivacy { false }.createInputConnection(it) }
        val private = EditorInfo().also { request.withPrivacy { true }.createInputConnection(it) }

        assertEquals(EditorInfo.IME_ACTION_SEARCH, shared.imeOptions)
        assertEquals(
            EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
            private.imeOptions,
        )
    }
}
