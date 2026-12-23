package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** A webhook for tests that leave it off, which is the default. */
@Suppress("InjectDispatcher") // The webhook is never started.
fun unusedWebhook(preferences: Preferences): WebhookNotifier =
    WebhookNotifier(
        preferences = preferences,
        network = NetworkHelper(),
        scope = CoroutineScope(Dispatchers.Unconfined),
        ioDispatcher = Dispatchers.Unconfined,
    )
