package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SequentialExtensionInstallerTest {
    private val asked = mutableListOf<String>()
    private val answers = listOf("eu.first", "eu.second").associateWith { CompletableDeferred<InstallFailure?>() }

    private val installer =
        SequentialExtensionInstaller(
            object : ExtensionInstaller {
                override suspend fun install(
                    apk: File,
                    extension: ExtensionPackage,
                ): InstallFailure? {
                    asked += extension.pkgName

                    return answers.getValue(extension.pkgName).await()
                }
            },
        )

    private suspend fun install(pkgName: String): InstallFailure? =
        installer.install(File("extension.apk"), extensionPackage(pkgName = pkgName))

    @Test
    fun `asks for the next install once the first has an answer`() =
        runTest {
            launch { install("eu.first") }
            launch { install("eu.second") }
            runCurrent()

            assertEquals(listOf("eu.first"), asked)

            answers.getValue("eu.first").complete(null)
            runCurrent()

            assertEquals(listOf("eu.first", "eu.second"), asked)
            answers.getValue("eu.second").complete(null)
        }

    @Test
    fun `a cancelled install gives its turn to the next`() =
        runTest {
            val first = launch { install("eu.first") }

            launch { install("eu.second") }
            runCurrent()
            first.cancel()
            runCurrent()

            assertEquals(listOf("eu.first", "eu.second"), asked)
            answers.getValue("eu.second").complete(null)
        }
}
