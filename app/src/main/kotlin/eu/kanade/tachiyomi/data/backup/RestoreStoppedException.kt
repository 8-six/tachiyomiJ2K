package eu.kanade.tachiyomi.data.backup

import kotlin.coroutines.cancellation.CancellationException

/** The user stopped the restore. Thrown inside its transaction, so the library and the settings roll back. */
internal class RestoreStoppedException : CancellationException("The restore was stopped")
