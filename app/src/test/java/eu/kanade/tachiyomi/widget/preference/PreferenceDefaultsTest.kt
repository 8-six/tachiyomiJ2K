package eu.kanade.tachiyomi.widget.preference

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: a setting is marked as changed only when its stored value really differs from the declared default
class PreferenceDefaultsTest {
    @Test
    fun `same value with the same type is not a change`() {
        assertTrue(PreferenceDefaults.sameValue(true, true))
        assertTrue(PreferenceDefaults.sameValue("INCOGNITO", "INCOGNITO"))
        assertTrue(PreferenceDefaults.sameValue(2, 2))
    }

    @Test
    fun `defaults declared with another type still match`() {
        assertTrue(PreferenceDefaults.sameValue("1", 1))
        assertTrue(PreferenceDefaults.sameValue(1.0f, 1))
        assertTrue(PreferenceDefaults.sameValue(setOf("1", "2"), setOf(2, 1)))
    }

    @Test
    fun `different values are a change`() {
        assertFalse(PreferenceDefaults.sameValue(false, true))
        assertFalse(PreferenceDefaults.sameValue(0, 1))
        assertFalse(PreferenceDefaults.sameValue("NEVER", "INCOGNITO"))
        assertFalse(PreferenceDefaults.sameValue(setOf("1"), setOf("1", "2")))
        assertFalse(PreferenceDefaults.sameValue("abc", 1))
    }
}
