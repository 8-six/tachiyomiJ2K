package eu.kanade.tachiyomi.feature.extensions.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's repository screen (`RepoPresenter`) for extension and LNReader plugin repositories. A URL is checked offline,
 * then read over the network, and saved only when it is an index of its kind. Every change reads the repositories
 * again, so the extension list shows it without a manual refresh.
 */
@Inject
@Suppress("TooManyFunctions", "TooGenericExceptionCaught") // One handler per event; a failure is shown, not thrown.
class ReposViewModel(
    private val repos: ReposCatalog,
    private val catalog: ExtensionsCatalog,
) : ViewModel() {
    private val _state = MutableStateFlow(ReposUiState())
    private val logger = Logger.getLogger(ReposViewModel::class.java.name)

    // Changes in a row read the repositories once more after the read in progress, not once per change.
    private val refreshes = Channel<Unit>(Channel.CONFLATED)
    private var watchJob: Job? = null

    val state: StateFlow<ReposUiState> = _state.asStateFlow()

    init {
        watch()
        viewModelScope.launch {
            refreshes.receiveAsFlow().collect { refresh() }
        }
    }

    fun onEvent(event: ReposEvent) {
        when (event) {
            is ReposEvent.KindPicked -> {
                _state.update { state -> state.copy(kind = event.kind) }
            }

            is ReposEvent.AddClicked -> {
                _state.update { state -> state.copy(editor = RepoEditor(kind = state.kind, text = event.url)) }
            }

            is ReposEvent.EditClicked -> {
                edit(event.repo)
            }

            is ReposEvent.TextChanged -> {
                updateEditor { editor -> editor.copy(text = event.text, error = null) }
            }

            ReposEvent.EditSaved -> {
                save()
            }

            ReposEvent.EditDismissed -> {
                dismissEditor()
            }

            is ReposEvent.EnabledToggled -> {
                toggle(event.repo)
            }

            ReposEvent.RemoveClicked -> {
                askRemoval()
            }

            ReposEvent.RemoveConfirmed -> {
                remove()
            }

            ReposEvent.RemoveDismissed -> {
                _state.update { state -> state.copy(removing = null) }
            }

            is ReposEvent.RemoveUndone -> {
                restore(event.repo)
            }

            ReposEvent.MessageShown -> {
                _state.update { state -> state.copy(message = null) }
            }

            ReposEvent.Retried -> {
                watch()
            }
        }
    }

    private fun watch() {
        watchJob?.cancel()
        _state.update { state -> state.copy(isLoading = true, isFailed = false) }

        val listed =
            repos.repos.catch { error ->
                logger.log(Level.WARNING, "The repositories failed to load", error)
                _state.update { state -> state.copy(isLoading = false, isFailed = true) }
            }

        watchJob = viewModelScope.launch { listed.collect(::show) }
    }

    // J2K lists the repositories by URL.
    private fun show(list: List<RepoInfo>) {
        val sorted = list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { repo -> repo.url })

        _state.update { state -> state.copy(isLoading = false, isFailed = false, repos = sorted) }
    }

    private fun edit(repo: RepoInfo) {
        _state.update { state ->
            state.copy(editor = RepoEditor(kind = repo.kind, original = repo.url, text = repo.url))
        }
    }

    private fun updateEditor(change: (RepoEditor) -> RepoEditor) {
        _state.update { state -> state.copy(editor = state.editor?.let(change)) }
    }

    // A save in progress finishes on its own; closing the dialog then would hide its result.
    private fun dismissEditor() {
        if (_state.value.editor?.isSaving == true) return

        _state.update { state -> state.copy(editor = null) }
    }

    private fun save() {
        val editor = _state.value.editor?.takeUnless { editor -> editor.isSaving } ?: return
        val url = editor.text.trim()
        val error = offlineError(editor, url)

        when {
            error != null -> updateEditor { current -> current.copy(error = error) }
            editor.original.equals(url, ignoreCase = true) -> _state.update { state -> state.copy(editor = null) }
            else -> validateAndSave(editor, url)
        }
    }

    private fun offlineError(
        editor: RepoEditor,
        url: String,
    ): RepoError? =
        when {
            url.isBlank() -> RepoError.BLANK
            !RepoUrls.isValid(url) -> RepoError.INVALID
            isTaken(editor, url) -> RepoError.DUPLICATE
            else -> null
        }

    private fun validateAndSave(
        editor: RepoEditor,
        url: String,
    ) {
        updateEditor { current -> current.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            val error =
                try {
                    store(editor, url)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.log(Level.INFO, "$url is not a readable repository", e)
                    RepoError.UNREACHABLE
                }

            if (error == null) {
                _state.update { state -> state.copy(editor = null) }
                refreshes.trySend(Unit)
            } else {
                updateEditor { current -> current.copy(isSaving = false, error = error) }
            }
        }
    }

    // A pointer can lead to an index that is already listed.
    private suspend fun store(
        editor: RepoEditor,
        url: String,
    ): RepoError? {
        val resolved = repos.validate(kind = editor.kind, url = url)

        if (resolved != url && isTaken(editor, resolved)) return RepoError.DUPLICATE

        repos.save(kind = editor.kind, url = resolved, replaced = editor.original)

        return null
    }

    private fun isTaken(
        editor: RepoEditor,
        url: String,
    ): Boolean =
        _state.value.repos.any { repo ->
            repo.kind == editor.kind &&
                repo.url.equals(url, ignoreCase = true) &&
                !repo.url.equals(editor.original, ignoreCase = true)
        }

    private fun toggle(repo: RepoInfo) {
        if (!repo.isSwitchable) return

        change { repos.setEnabled(url = repo.url, isEnabled = !repo.isEnabled) }
    }

    private fun askRemoval() {
        val editor = _state.value.editor ?: return
        val repo = _state.value.repos.firstOrNull { repo -> repo.kind == editor.kind && repo.url == editor.original }

        _state.update { state -> state.copy(editor = null, removing = repo) }
    }

    private fun remove() {
        val repo = _state.value.removing ?: return

        _state.update { state -> state.copy(removing = null) }
        change(onDone = { _state.update { state -> state.copy(message = ReposMessage.Removed(repo)) } }) {
            repos.remove(kind = repo.kind, url = repo.url)
        }
    }

    private fun restore(repo: RepoInfo) {
        change {
            repos.save(kind = repo.kind, url = repo.url, replaced = null)

            if (!repo.isEnabled) repos.setEnabled(url = repo.url, isEnabled = false)
        }
    }

    private fun change(
        onDone: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            try {
                block()
                onDone()
                refreshes.trySend(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Changing the repositories failed", e)
                _state.update { state -> state.copy(message = ReposMessage.ChangeFailed) }
            }
        }
    }

    private suspend fun refresh() {
        _state.update { state -> state.copy(isRefreshing = true) }

        try {
            catalog.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Reading the repositories failed", e)
        } finally {
            _state.update { state -> state.copy(isRefreshing = false) }
        }
    }
}
