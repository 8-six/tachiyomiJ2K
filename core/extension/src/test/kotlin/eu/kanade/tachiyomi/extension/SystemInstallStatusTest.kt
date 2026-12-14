package eu.kanade.tachiyomi.extension

import android.content.pm.PackageInstaller
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SystemInstallStatusTest {
    @Test
    fun `success is no failure`() {
        assertNull(SystemInstallStatus.failureOf(PackageInstaller.STATUS_SUCCESS, null))
    }

    @Test
    fun `any other final status is a refusal that keeps the system message`() {
        val failure = SystemInstallStatus.failureOf(PackageInstaller.STATUS_FAILURE_CONFLICT, "conflict")

        assertEquals(InstallFailure.SystemRefused(PackageInstaller.STATUS_FAILURE_CONFLICT, "conflict"), failure)
    }

    @Test
    fun `a blocked status reports that unknown sources are not allowed`() {
        val failure = SystemInstallStatus.failureOf(PackageInstaller.STATUS_FAILURE_BLOCKED, "blocked")

        assertEquals(InstallFailure.UnknownSourcesNotAllowed("blocked"), failure)
    }

    @Test
    fun `only the pending user action status keeps the install open`() {
        assertTrue(SystemInstallStatus.isPendingUserAction(PackageInstaller.STATUS_PENDING_USER_ACTION))
        assertFalse(SystemInstallStatus.isPendingUserAction(PackageInstaller.STATUS_FAILURE))
    }
}
