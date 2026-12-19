package eu.kanade.tachiyomi.ui.security

import eu.kanade.tachiyomi.core.preferences.PreferenceValues.SecureScreenMode
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SecureScreenTest {
    @Test
    fun `always is secure with or without incognito`() {
        assertTrue(SecureScreenMode.ALWAYS.isSecure(isIncognito = false))
        assertTrue(SecureScreenMode.ALWAYS.isSecure(isIncognito = true))
    }

    @Test
    fun `incognito only follows incognito mode`() {
        assertTrue(SecureScreenMode.INCOGNITO.isSecure(isIncognito = true))
        assertFalse(SecureScreenMode.INCOGNITO.isSecure(isIncognito = false))
    }

    @Test
    fun `never is never secure`() {
        assertFalse(SecureScreenMode.NEVER.isSecure(isIncognito = true))
        assertFalse(SecureScreenMode.NEVER.isSecure(isIncognito = false))
    }
}
