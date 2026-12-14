package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExtensionLoadRecoveryTest {
    private val boom = IllegalStateException("boom")

    @Test
    fun `a damaged package asks for a reinstall`() {
        assertEquals(
            ExtensionRecoveryAction.RequestReinstall,
            ExtensionLoadRecovery.decide(LoadFailure.MissingVersionName, hasPreviousVersion = true),
        )
        assertEquals(
            ExtensionRecoveryAction.RequestReinstall,
            ExtensionLoadRecovery.decide(LoadFailure.NotSigned, hasPreviousVersion = false),
        )
        assertEquals(
            ExtensionRecoveryAction.RequestReinstall,
            ExtensionLoadRecovery.decide(LoadFailure.UnsupportedLibVersion(Double.NaN), hasPreviousVersion = false),
        )
        assertEquals(
            ExtensionRecoveryAction.RequestReinstall,
            ExtensionLoadRecovery.decide(LoadFailure.UnsupportedLibVersion(null), hasPreviousVersion = true),
        )
    }

    @Test
    fun `the NSFW setting is not an error`() {
        assertEquals(
            ExtensionRecoveryAction.Ignore,
            ExtensionLoadRecovery.decide(LoadFailure.NsfwNotAllowed, hasPreviousVersion = true),
        )
    }

    @Test
    fun `a broken source rolls back when a previous copy exists and marks an error otherwise`() {
        val failures =
            listOf(
                LoadFailure.MissingSourceClass,
                LoadFailure.SourceClassFailed("a.B", boom),
                LoadFailure.UnknownSourceType(className = "a.B", type = "java.lang.String"),
            )

        for (failure in failures) {
            assertEquals(
                ExtensionRecoveryAction.KeepPreviousVersion,
                ExtensionLoadRecovery.decide(failure, hasPreviousVersion = true),
            )
            assertEquals(
                ExtensionRecoveryAction.MarkError,
                ExtensionLoadRecovery.decide(failure, hasPreviousVersion = false),
            )
        }
    }

    @Test
    fun `a library version outside the range rolls back or marks an error`() {
        for (lib in listOf(1.2, 1.8)) {
            val failure = LoadFailure.UnsupportedLibVersion(lib)

            assertEquals(
                ExtensionRecoveryAction.KeepPreviousVersion,
                ExtensionLoadRecovery.decide(failure, hasPreviousVersion = true),
            )
            assertEquals(
                ExtensionRecoveryAction.MarkError,
                ExtensionLoadRecovery.decide(failure, hasPreviousVersion = false),
            )
        }
    }

    @Test
    fun `a supported version that is reported as unsupported is an error, not a rollback`() {
        assertEquals(
            ExtensionRecoveryAction.MarkError,
            ExtensionLoadRecovery.decide(LoadFailure.UnsupportedLibVersion(1.5), hasPreviousVersion = true),
        )
    }
}
