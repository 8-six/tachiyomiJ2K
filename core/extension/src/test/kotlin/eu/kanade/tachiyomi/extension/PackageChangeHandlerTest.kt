package eu.kanade.tachiyomi.extension

import android.content.Intent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PackageChangeHandlerTest {
    private val calls = mutableListOf<String>()

    private val handler =
        PackageChangeHandler(
            object : PackageChangeListener {
                override suspend fun onPackageAdded(pkgName: String) {
                    calls += "added:$pkgName"
                }

                override suspend fun onPackageReplaced(pkgName: String) {
                    calls += "replaced:$pkgName"
                }

                override suspend fun onPackageRemoved(pkgName: String) {
                    calls += "removed:$pkgName"
                }
            },
        )

    private suspend fun handle(
        action: String?,
        pkgName: String? = PKG,
        isReplacing: Boolean = false,
    ) = handler.handle(action = action, pkgName = pkgName, isReplacing = isReplacing)

    @Test
    fun `a new package is added`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_ADDED)

            assertEquals(listOf("added:$PKG"), calls)
        }

    @Test
    fun `the added broadcast of an update is ignored`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_ADDED, isReplacing = true)

            assertTrue(calls.isEmpty())
        }

    @Test
    fun `the removed broadcast of an update is ignored`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_REMOVED, isReplacing = true)

            assertTrue(calls.isEmpty())
        }

    @Test
    fun `an update ends in one replaced call`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_REMOVED, isReplacing = true)
            handle(Intent.ACTION_PACKAGE_ADDED, isReplacing = true)
            handle(Intent.ACTION_PACKAGE_REPLACED, isReplacing = true)

            assertEquals(listOf("replaced:$PKG"), calls)
        }

    @Test
    fun `a package that is really removed is removed`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_REMOVED)

            assertEquals(listOf("removed:$PKG"), calls)
        }

    @Test
    fun `a missing or empty package name and another action are ignored`() =
        runTest {
            handle(Intent.ACTION_PACKAGE_ADDED, pkgName = null)
            handle(Intent.ACTION_PACKAGE_REPLACED, pkgName = "")
            handle(action = null)
            handle(action = Intent.ACTION_PACKAGE_CHANGED)

            assertTrue(calls.isEmpty())
        }

    private companion object {
        const val PKG = "eu.example.ext"
    }
}
