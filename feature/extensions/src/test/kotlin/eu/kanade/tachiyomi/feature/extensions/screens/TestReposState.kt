package eu.kanade.tachiyomi.feature.extensions.screens

import eu.kanade.tachiyomi.feature.extensions.state.RepoEditor
import eu.kanade.tachiyomi.feature.extensions.state.RepoError
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.TestRepos

internal val REPOS_STATE = ReposUiState(isLoading = false, repos = TestRepos.all)

internal val ONE_REPO_STATE = ReposUiState(isLoading = false, repos = listOf(TestRepos.keiyoushi))

internal val REPOS_ADD_STATE = REPOS_STATE.copy(editor = RepoEditor(kind = RepoKind.EXTENSION))

internal val REPOS_EDITOR_STATE =
    REPOS_STATE.copy(
        editor =
            RepoEditor(
                kind = RepoKind.EXTENSION,
                original = TestRepos.offline.url,
                text = "https://example.org/other/index.min.json",
                error = RepoError.UNREACHABLE,
            ),
    )
