package eu.kanade.tachiyomi.data.extension

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PreferencesTrustedExtensionStoreTest {
    private val preferences: SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("trust-store-test", Context.MODE_PRIVATE)

    private fun store() = PreferencesTrustedExtensionStore(preferences)

    @Test
    fun `a trusted package is trusted again after a restart`() {
        store().trust("eu.example.ext", 5, listOf("aa"))

        assertTrue(store().isTrusted("eu.example.ext", 5, listOf("aa")))
    }

    @Test
    fun `an unknown signer is not trusted`() {
        store().trust("eu.example.ext", 5, listOf("aa"))

        assertFalse(store().isTrusted("eu.example.ext", 5, listOf("aa", "bb")))
    }

    @Test
    fun `another version or package is not trusted`() {
        store().trust("eu.example.ext", 5, listOf("aa"))

        assertFalse(store().isTrusted("eu.example.ext", 6, listOf("aa")))
        assertFalse(store().isTrusted("eu.example.other", 5, listOf("aa")))
    }

    @Test
    fun `no signers are never trusted`() {
        store().trust("eu.example.ext", 5, listOf("aa"))

        assertFalse(store().isTrusted("eu.example.ext", 5, emptyList()))
    }

    @Test
    fun `trusting a newer version drops the older entries`() {
        store().trust("eu.example.ext", 5, listOf("aa"))
        store().trust("eu.example.ext", 6, listOf("aa"))

        assertFalse(store().isTrusted("eu.example.ext", 5, listOf("aa")))
        assertTrue(store().isTrusted("eu.example.ext", 6, listOf("aa")))
    }

    @Test
    fun `two decisions for one version both hold`() {
        store().trust("eu.example.ext", 5, listOf("aa"))
        store().trust("eu.example.ext", 5, listOf("bb"))

        assertTrue(store().isTrusted("eu.example.ext", 5, listOf("aa")))
        assertTrue(store().isTrusted("eu.example.ext", 5, listOf("bb")))
    }

    @Test
    fun `an entry that does not parse is ignored`() {
        preferences.edit().putStringSet("entries", setOf("garbage", "eu.example.ext:x:aa")).commit()

        assertFalse(store().isTrusted("eu.example.ext", 5, listOf("aa")))
    }

    @Test
    fun `revoking all removes every decision`() {
        store().trust("eu.example.ext", 5, listOf("aa"))
        store().revokeAll()

        assertFalse(store().isTrusted("eu.example.ext", 5, listOf("aa")))
    }
}
