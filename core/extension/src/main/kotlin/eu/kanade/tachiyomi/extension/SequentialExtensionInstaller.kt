package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Lets one install at a time reach [installer]. The system shows a single install confirmation: a second one asked
 * for meanwhile is dropped without an answer.
 */
class SequentialExtensionInstaller(
    private val installer: ExtensionInstaller,
) : ExtensionInstaller {
    private val turn = Mutex()

    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? = turn.withLock { installer.install(apk, extension) }
}
