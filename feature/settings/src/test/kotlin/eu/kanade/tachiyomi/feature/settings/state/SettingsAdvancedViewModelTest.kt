package eu.kanade.tachiyomi.feature.settings.state

import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsAdvancedViewModelTest {
    private var clears = 0
    private var isClearOk = true
    private val viewModel =
        SettingsAdvancedViewModel(
            WebViewDataCleaner {
                clears += 1
                isClearOk
            },
        )

    @Test
    fun `the row asks first and cancel clears nothing`() {
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewRequested)

        assertTrue(viewModel.state.value.isClearWebViewConfirmVisible)

        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewDismissed)
        idle()

        assertFalse(viewModel.state.value.isClearWebViewConfirmVisible)
        assertEquals(0, clears)
    }

    @Test
    fun `confirming clears the WebView data once and reports it`() {
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewRequested)
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed)
        idle()

        assertEquals(1, clears)
        assertFalse(viewModel.state.value.isClearWebViewConfirmVisible)
        assertEquals(true, viewModel.state.value.isWebViewCleared)

        viewModel.onEvent(SettingsAdvancedEvent.ResultShown)

        assertNull(viewModel.state.value.isWebViewCleared)
    }

    @Test
    fun `a failure is reported`() {
        isClearOk = false

        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed)
        idle()

        assertEquals(false, viewModel.state.value.isWebViewCleared)
        assertFalse(viewModel.state.value.isClearingWebView)
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
