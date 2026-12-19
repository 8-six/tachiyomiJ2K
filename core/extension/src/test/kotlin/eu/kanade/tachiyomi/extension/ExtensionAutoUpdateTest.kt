package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExtensionAutoUpdateTest {
    private val own = available("eu.kanade.tachiyomi.extension.en.own")
    private val foreign = available("eu.kanade.tachiyomi.extension.en.foreign")

    @Test
    fun `installs the app's own updates over any network`() {
        val plan = plan(mode = ExtensionAutoUpdateMode.ANY_NETWORK, isMetered = true)

        assertEquals(listOf(own), plan.install)
        assertFalse(plan.isWaitingForUnmetered)
    }

    @Test
    fun `wifi only installs on an unmetered connection`() {
        val plan = plan(mode = ExtensionAutoUpdateMode.UNMETERED_ONLY, isMetered = false)

        assertEquals(listOf(own), plan.install)
        assertFalse(plan.isWaitingForUnmetered)
    }

    @Test
    fun `wifi only on a metered connection installs nothing and waits for wifi`() {
        val plan = plan(mode = ExtensionAutoUpdateMode.UNMETERED_ONLY, isMetered = true)

        assertTrue(plan.install.isEmpty())
        assertTrue(plan.isWaitingForUnmetered)
    }

    @Test
    fun `never installs nothing and does not wait`() {
        val plan = plan(mode = ExtensionAutoUpdateMode.NEVER, isMetered = false)

        assertEquals(ExtensionAutoUpdatePlan(install = emptyList(), isWaitingForUnmetered = false), plan)
    }

    @Test
    fun `an installer that would prompt installs nothing`() {
        val plan = plan(mode = ExtensionAutoUpdateMode.ANY_NETWORK, isMetered = false, canInstallSilently = false)

        assertEquals(ExtensionAutoUpdatePlan(install = emptyList(), isWaitingForUnmetered = false), plan)
    }

    @Test
    fun `no pending update or none of the app's own neither installs nor waits`() {
        val none =
            ExtensionAutoUpdate.plan(
                pending = emptyList(),
                mode = ExtensionAutoUpdateMode.UNMETERED_ONLY,
                canInstallSilently = true,
                isMetered = true,
                canUpdate = { true },
            )
        val foreignOnly =
            ExtensionAutoUpdate.plan(
                pending = listOf(foreign),
                mode = ExtensionAutoUpdateMode.UNMETERED_ONLY,
                canInstallSilently = true,
                isMetered = true,
                canUpdate = { pkgName -> pkgName == own.pkgName },
            )

        assertEquals(ExtensionAutoUpdatePlan(install = emptyList(), isWaitingForUnmetered = false), none)
        assertEquals(ExtensionAutoUpdatePlan(install = emptyList(), isWaitingForUnmetered = false), foreignOnly)
    }

    @Test
    fun `the mode reads j2k's stored values and waits for wifi on an unknown one`() {
        assertEquals(ExtensionAutoUpdateMode.ANY_NETWORK, ExtensionAutoUpdateMode.fromValue(0))
        assertEquals(ExtensionAutoUpdateMode.UNMETERED_ONLY, ExtensionAutoUpdateMode.fromValue(1))
        assertEquals(ExtensionAutoUpdateMode.NEVER, ExtensionAutoUpdateMode.fromValue(2))
        assertEquals(ExtensionAutoUpdateMode.UNMETERED_ONLY, ExtensionAutoUpdateMode.fromValue(7))
    }

    private fun plan(
        mode: ExtensionAutoUpdateMode,
        isMetered: Boolean,
        canInstallSilently: Boolean = true,
    ): ExtensionAutoUpdatePlan =
        ExtensionAutoUpdate.plan(
            pending = listOf(own, foreign),
            mode = mode,
            canInstallSilently = canInstallSilently,
            isMetered = isMetered,
            canUpdate = { pkgName -> pkgName == own.pkgName },
        )

    private fun available(pkgName: String) =
        AvailableExtension(
            name = pkgName,
            pkgName = pkgName,
            versionName = "1.4.2",
            versionCode = 2,
            libVersion = 1.4,
            lang = "en",
            isNsfw = false,
            apkName = "x.apk",
            iconUrl = "x.png",
            sources = emptyList(),
            repoUrl = "https://repo.example",
        )
}
