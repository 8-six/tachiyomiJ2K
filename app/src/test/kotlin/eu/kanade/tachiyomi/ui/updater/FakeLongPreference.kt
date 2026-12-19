package eu.kanade.tachiyomi.ui.updater

import eu.kanade.tachiyomi.core.preferences.Preference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeLongPreference(
    initial: Long = 0L,
) : Preference<Long> {
    private val value = MutableStateFlow(initial)

    override fun key(): String = "last_app_check"

    override fun get(): Long = value.value

    override fun set(value: Long) {
        this.value.value = value
    }

    override fun isSet(): Boolean = true

    override fun delete() {
        value.value = 0L
    }

    override fun defaultValue(): Long = 0L

    override fun changes(): Flow<Long> = value
}
