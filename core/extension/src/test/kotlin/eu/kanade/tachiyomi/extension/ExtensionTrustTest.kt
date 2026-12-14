package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExtensionTrustTest {
    private val store = FakeTrustedExtensionStore()
    private val trust = ExtensionTrust(store)

    @Test
    fun `an extension is untrusted until the user trusts it`() {
        val extension = extensionPackage(signers = listOf("aa"))

        assertFalse(trust.isTrusted(extension, isInstalledByApp = false))

        trust.trust(extension)

        assertTrue(trust.isTrusted(extension, isInstalledByApp = false))
    }

    @Test
    fun `an extension with several signers is trusted only when every signer is trusted`() {
        val trusted = extensionPackage(pkgName = "a.trusted", signers = listOf("aa"))
        val mixed = extensionPackage(pkgName = "b.mixed", signers = listOf("aa", "bb"))

        trust.trust(trusted)

        assertFalse(trust.isTrusted(mixed, isInstalledByApp = false))
    }

    @Test
    fun `a trusted signer trusts other packages signed only by it`() {
        val first = extensionPackage(pkgName = "a.first", signers = listOf("aa"))
        val second = extensionPackage(pkgName = "b.second", signers = listOf("aa"))

        trust.trust(first)

        assertTrue(trust.isTrusted(second, isInstalledByApp = false))
    }

    @Test
    fun `a package that gained a signer is not trusted by its old entry`() {
        val old = extensionPackage(signers = listOf("aa"))
        val gained = extensionPackage(signers = listOf("aa", "bb"))

        store.trust(old.pkgName, old.versionCode, old.signers)

        assertFalse(trust.isTrusted(gained, isInstalledByApp = false))
    }

    @Test
    fun `a new version needs a new decision when its signer is not trusted elsewhere`() {
        val v1 = extensionPackage(versionCode = 1, signers = listOf("aa"))
        val v2 = extensionPackage(versionCode = 2, signers = listOf("bb"))

        store.trust(v1.pkgName, v1.versionCode, v1.signers)

        assertFalse(trust.isTrusted(v2, isInstalledByApp = false))
    }

    @Test
    fun `trusting a multi-signer package does not trust one of its signers alone`() {
        val multi = extensionPackage(pkgName = "a.multi", signers = listOf("aa", "bb"))
        val single = extensionPackage(pkgName = "b.single", signers = listOf("aa"))

        trust.trust(multi)

        assertTrue(trust.isTrusted(multi, isInstalledByApp = false))
        assertFalse(trust.isTrusted(single, isInstalledByApp = false))
    }

    @Test
    fun `an unsigned extension is never trusted`() {
        val unsigned = extensionPackage(signers = emptyList())

        assertFalse(trust.isTrusted(unsigned, isInstalledByApp = true))
    }

    @Test
    fun `an extension installed by the app is trusted and trusts its signers`() {
        val installed = extensionPackage(pkgName = "a.installed", signers = listOf("aa"))
        val other = extensionPackage(pkgName = "b.other", signers = listOf("aa"))

        assertTrue(trust.isTrusted(installed, isInstalledByApp = true))
        assertTrue(trust.isTrusted(other, isInstalledByApp = false))
    }

    @Test
    fun `revoking removes every decision`() {
        val extension = extensionPackage(signers = listOf("aa"))

        trust.trust(extension)
        trust.revokeAll()

        assertFalse(trust.isTrusted(extension, isInstalledByApp = false))
    }
}
