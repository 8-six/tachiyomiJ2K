package eu.kanade.tachiyomi.extension

/** Decides what to do with an installed extension whose load failed. The caller performs the action. */
object ExtensionLoadRecovery {
    /**
     * [hasPreviousVersion] says a previous private copy exists. The caller passes false while it loads that copy, so a
     * copy that fails too ends in [ExtensionRecoveryAction.MarkError] instead of a loop.
     */
    fun decide(
        failure: LoadFailure,
        hasPreviousVersion: Boolean,
    ): ExtensionRecoveryAction =
        when (failure) {
            LoadFailure.NsfwNotAllowed -> ExtensionRecoveryAction.Ignore

            LoadFailure.MissingVersionName, LoadFailure.NotSigned -> ExtensionRecoveryAction.RequestReinstall

            is LoadFailure.UnsupportedLibVersion -> unsupportedLib(failure, hasPreviousVersion)

            LoadFailure.MissingSourceClass,
            is LoadFailure.SourceClassFailed,
            is LoadFailure.UnknownSourceType,
            -> rollbackOrError(hasPreviousVersion)
        }

    private fun unsupportedLib(
        failure: LoadFailure.UnsupportedLibVersion,
        hasPreviousVersion: Boolean,
    ): ExtensionRecoveryAction =
        when (LibCompatibility.classify(failure.libVersion)) {
            LibCompatClass.Malformed -> ExtensionRecoveryAction.RequestReinstall

            // A too old extension waits for a repository update, and a too new one for an app update.
            LibCompatClass.TooOld, LibCompatClass.TooNew -> rollbackOrError(hasPreviousVersion)

            LibCompatClass.Supported -> ExtensionRecoveryAction.MarkError
        }

    private fun rollbackOrError(hasPreviousVersion: Boolean): ExtensionRecoveryAction =
        if (hasPreviousVersion) ExtensionRecoveryAction.KeepPreviousVersion else ExtensionRecoveryAction.MarkError
}
