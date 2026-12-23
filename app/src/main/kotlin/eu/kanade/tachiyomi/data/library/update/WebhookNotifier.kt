package eu.kanade.tachiyomi.data.library.update

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * J2K's library webhook: a JSON message (a Discord webhook gets a Discord embed) for each work with new chapters.
 * One worker drains a small queue, so delivery never holds the update back; a failed one is logged and dropped.
 */
@SingleIn(AppScope::class)
@Inject
class WebhookNotifier(
    private val preferences: Preferences,
    private val network: NetworkHelper,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val queue =
        Channel<LibraryUpdateNewChapters>(capacity = QUEUE_SIZE, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val worker by lazy {
        scope.launch(ioDispatcher) {
            for (update in queue) deliver(update)
        }
    }

    fun notifyNewChapters(updates: List<LibraryUpdateNewChapters>) {
        if (!preferences.webhookEnabled().get() || url().isEmpty()) return

        worker.start()
        updates.forEach { update -> queue.trySend(update) }
    }

    private fun url(): String = preferences.webhookUrl().get().trim()

    private fun deliver(update: LibraryUpdateNewChapters) {
        val url = url()

        try {
            val body = webhookPayload(url = url, title = update.work.title, chapters = update.chapterTitles)
            val request =
                Request
                    .Builder()
                    .url(url)
                    .post(body.toString().toRequestBody(JSON_TYPE))
                    .build()

            network.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) Log.w(TAG, "The webhook answered ${response.code}")
            }
        } catch (error: IOException) {
            Log.w(TAG, "Cannot deliver the webhook", error)
        } catch (error: IllegalArgumentException) {
            // The address is typed by hand and may not be one.
            Log.w(TAG, "The webhook address is not valid", error)
        }
    }

    private companion object {
        const val TAG = "LibraryWebhook"
        const val QUEUE_SIZE = 20
        val JSON_TYPE = "application/json".toMediaType()
    }
}

private val DISCORD_HOSTS = listOf("discord.com", "discordapp.com")
private const val DISCORD_TITLE_LIMIT = 256
private const val DISCORD_DESCRIPTION_LIMIT = 4000

internal fun webhookPayload(
    url: String,
    title: String,
    chapters: List<String>,
): JsonObject =
    if (DISCORD_HOSTS.any { host -> "$host/api/webhooks/" in url }) {
        buildJsonObject {
            putJsonArray("embeds") {
                addJsonObject {
                    put(key = "title", value = title.take(DISCORD_TITLE_LIMIT))
                    put(key = "description", value = chapters.joinToString("\n").take(DISCORD_DESCRIPTION_LIMIT))
                    putJsonObject("footer") { put(key = "text", value = "${chapters.size} new chapter(s)") }
                }
            }
        }
    } else {
        buildJsonObject {
            put(key = "event", value = "new_chapters")
            put(key = "manga", value = title)
            put(key = "chapter_count", value = chapters.size)
            putJsonArray("chapters") { chapters.forEach { chapter -> add(chapter) } }
        }
    }
