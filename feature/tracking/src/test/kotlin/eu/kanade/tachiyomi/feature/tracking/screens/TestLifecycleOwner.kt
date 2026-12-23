package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/** A lifecycle the test moves by hand, to leave the app and come back. */
internal class TestLifecycleOwner(
    initial: Lifecycle.State,
) : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = initial }

    override val lifecycle: Lifecycle
        get() = registry

    var currentState: Lifecycle.State
        get() = registry.currentState
        set(value) {
            registry.currentState = value
        }
}
