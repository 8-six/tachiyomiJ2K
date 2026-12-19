package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The categories each changed work held before a bulk category change, so it can be undone. */
data class MembershipSnapshot(
    val memberships: Map<WorkKey, List<WorkMembership>> = emptyMap(),
)
