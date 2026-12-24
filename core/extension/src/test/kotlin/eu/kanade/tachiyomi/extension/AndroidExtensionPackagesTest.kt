package eu.kanade.tachiyomi.extension

import android.content.pm.ApplicationInfo
import android.content.pm.FeatureInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowSigningInfo
import java.io.File

// Robolectric cannot verify the v2 signature block of a real APK (the framework reads it through
// java.nio.DirectByteBuffer, which the sandbox cannot access). Manifest tests read the APK without signatures and
// signer tests build the PackageInfo by hand.
@RunWith(RobolectricTestRunner::class)
class AndroidExtensionPackagesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val packageManager: PackageManager get() = RuntimeEnvironment.getApplication().packageManager

    private fun packages() = AndroidExtensionPackages(packageManager, PrivateExtensionStore(folder.newFolder("exts")))

    private fun apkInfo(name: String): PackageInfo {
        val resource = requireNotNull(javaClass.classLoader).getResource("extensions/$name.apk")

        assumeTrue("Missing fixture $name.apk", resource != null)

        val path = File(requireNotNull(resource).toURI()).absolutePath
        val flags = PackageManager.GET_CONFIGURATIONS or PackageManager.GET_META_DATA
        val info = requireNotNull(packageManager.getPackageArchiveInfo(path, flags))

        requireNotNull(info.applicationInfo).sourceDir = path

        return info
    }

    private fun signedInfo(
        history: List<ByteArray>,
        isMultiple: Boolean = false,
    ): PackageInfo {
        val info = apkInfo("kenscans")
        val signing = Shadow.newInstanceOf(SigningInfo::class.java)
        val signatures = history.map { Signature(it) }.toTypedArray()
        val shadow = Shadow.extract<ShadowSigningInfo>(signing)

// The APK contents of a rotated single signer carry the first certificate; the history ends with the current one.
        shadow.setSignatures(if (isMultiple) signatures else signatures.take(1).toTypedArray())

        if (!isMultiple) shadow.setPastSigningCertificates(signatures)
        info.signingInfo = signing

        return info
    }

    @Test
    fun `reads the manifest of a real extension APK`() {
        val extension = requireNotNull(packages().read(apkInfo("kenscans"), isShared = false))
        val metadata = extension.metadata

        assertEquals("eu.kanade.tachiyomi.extension.en.kenscans", extension.pkgName)
        assertEquals("1.6.40", extension.versionName)
        assertEquals("keiyoushi.source.Generated", metadata.sourceClasses)
        assertEquals("Ken Scans", metadata.displayName)
        assertEquals(1.6f, metadata.declaredLibVersion)
        assertFalse(metadata.isNsfw)
        assertFalse(extension.isShared)
    }

    @Test
    fun `reads the NSFW flag of a real extension APK`() {
        val metadata = requireNotNull(packages().read(apkInfo("mangago"), isShared = true)).metadata

        assertTrue(metadata.isNsfw)
        assertTrue(metadata.hasContentWarning)
    }

    @Test
    fun `content warning levels above safe set the flag and NSFW sets the NSFW flag`() {
        fun metadata(level: Int) =
            ExtensionMetadata.from(Bundle().apply { putInt(ExtensionMetadata.CONTENT_WARNING, level) })

        assertFalse(metadata(0).hasContentWarning)
        assertTrue(metadata(1).hasContentWarning)
        assertTrue(metadata(2).hasContentWarning)
        assertFalse(metadata(1).isNsfw)
        assertTrue(metadata(2).isNsfw)
    }

    @Test
    fun `a package without the extension feature is not an extension`() {
        val info = apkInfo("luascans")

        info.reqFeatures = arrayOf(FeatureInfo().also { it.name = "android.hardware.camera" })

        assertNull(packages().read(info, isShared = true))
    }

    @Test
    fun `a package without signing info has no signers`() {
        val extension = packages().read(apkInfo("kenscans"), isShared = true)

        assertEquals(emptyList<String>(), extension?.signers)
    }

    @Test
    fun `a single signer is trusted by its current certificate and updates match its history`() {
        val old = byteArrayOf(1, 2, 3)
        val current = byteArrayOf(4, 5, 6)

        val extension = packages().read(signedInfo(listOf(old, current)), isShared = true)

        assertEquals(listOf(ExtensionSignatures.sha256(current)), extension?.signers)
        assertEquals(listOf(old, current).map { ExtensionSignatures.sha256(it) }, extension?.signerHistory)
    }

    @Test
    fun `every signer of a multi-signer package is a signer`() {
        val first = byteArrayOf(1)
        val second = byteArrayOf(2)

        val extension = packages().read(signedInfo(listOf(first, second), isMultiple = true), isShared = true)

        assertEquals(listOf(first, second).map { ExtensionSignatures.sha256(it) }, extension?.signers)
    }

    @Test
    fun `a certificate digest is a lower case SHA-256 hex string`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ExtensionSignatures.sha256("abc".toByteArray()),
        )
    }

    @Test
    fun `an installed extension gives its own icon and one that is gone gives none`() {
        val pkgName = "org.example.source"
        val icon = ColorDrawable(Color.RED)
        val info = PackageInfo()

        info.packageName = pkgName
        info.applicationInfo = ApplicationInfo().apply { packageName = pkgName }
        info.reqFeatures = arrayOf(FeatureInfo().apply { name = AndroidExtensionPackages.EXTENSION_FEATURE })

        val shadow = Shadows.shadowOf(packageManager)

        shadow.installPackage(info)
        shadow.setUnbadgedApplicationIcon(pkgName, icon)

        val packages = packages()

        assertSame(icon, packages.icon(pkgName))
        assertNull(packages.icon("org.example.gone"))
    }
}
