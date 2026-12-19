package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.ExtensionAutoUpdateMode
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppExtensionAutoInstallerTest {
    private val installed = mutableListOf<String>()
    private var retries = 0
    private val pending = listOf(availableExtension("a"), availableExtension("b"))

    private fun installer(
        mode: ExtensionAutoUpdateMode = ExtensionAutoUpdateMode.ANY_NETWORK,
        canInstallSilently: Boolean = true,
        isMetered: Boolean = false,
        canUpdate: (String) -> Boolean = { true },
        failing: Set<String> = emptySet(),
    ) = AppExtensionAutoInstaller(
        mode = { mode },
        canInstallSilently = { canInstallSilently },
        isMetered = { isMetered },
        canUpdate = canUpdate,
        install = { extension: AvailableExtension ->
            installed += extension.pkgName
            extension.pkgName !in failing
        },
        retryWhenUnmetered = { retries++ },
    )

    @Test
    fun `every eligible update installs in order and the installed ones come back`() =
        runTest {
            val result = installer(failing = setOf("b")).installAllowed(pending)

            assertEquals(listOf("a", "b"), installed)
            assertEquals(setOf("a"), result)
        }

    @Test
    fun `the never setting installs nothing`() =
        runTest {
            val result = installer(mode = ExtensionAutoUpdateMode.NEVER).installAllowed(pending)

            assertEquals(emptyList<String>(), installed)
            assertEquals(emptySet<String>(), result)
        }

    @Test
    fun `an installer that would prompt installs nothing`() =
        runTest {
            installer(canInstallSilently = false).installAllowed(pending)

            assertEquals(emptyList<String>(), installed)
        }

    @Test
    fun `only the updates the app may replace install`() =
        runTest {
            val result = installer(canUpdate = { pkgName -> pkgName == "b" }).installAllowed(pending)

            assertEquals(listOf("b"), installed)
            assertEquals(setOf("b"), result)
        }

    @Test
    fun `wifi only on a metered network waits and asks for an unmetered retry`() =
        runTest {
            val result =
                installer(mode = ExtensionAutoUpdateMode.UNMETERED_ONLY, isMetered = true).installAllowed(pending)

            assertEquals(emptyList<String>(), installed)
            assertEquals(emptySet<String>(), result)
            assertEquals(1, retries)
        }

    @Test
    fun `wifi only on an unmetered network installs without a retry`() =
        runTest {
            installer(mode = ExtensionAutoUpdateMode.UNMETERED_ONLY).installAllowed(pending)

            assertEquals(listOf("a", "b"), installed)
            assertEquals(0, retries)
        }

    @Test
    fun `any network installs on a metered connection`() =
        runTest {
            installer(isMetered = true).installAllowed(pending)

            assertEquals(listOf("a", "b"), installed)
            assertEquals(0, retries)
        }
}
