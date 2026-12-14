package eu.kanade.tachiyomi.debug

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.data.download.SafDownloadStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Asks for a folder through the system picker (or reuses the one granted before) and runs every [DownloadStorage]
 * operation on it through SAF, logging each result under [TAG]. Debug builds only.
 */
class DebugSafActivity : ComponentActivity() {
    private val pick =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) {
                Log.w(TAG, "saf: no folder picked")
                finish()
            } else {
                contentResolver.takePersistableUriPermission(uri, GRANT_FLAGS)
                getPreferences(MODE_PRIVATE).edit { putString(KEY_TREE, uri.toString()) }
                probe(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) return

        val saved = getPreferences(MODE_PRIVATE).getString(KEY_TREE, null)?.let(Uri::parse)
        val isGranted = contentResolver.persistedUriPermissions.any { it.uri == saved && it.isWritePermission }

        if (saved != null && isGranted) probe(saved) else pick.launch(null)
    }

    // Debug-only activity outside the app graph; only storage failures are logged, cancellation is not caught.
    @Suppress("InjectDispatcher", "SuspendFunSwallowedCancellation")
    private fun probe(tree: Uri) {
        lifecycleScope.launch {
            val started = System.currentTimeMillis()

            try {
                withContext(Dispatchers.IO) { run(SafDownloadStorage(contentResolver, tree)) }
                Log.i(TAG, "saf: all steps passed in ${System.currentTimeMillis() - started} ms")
            } catch (e: IOException) {
                Log.e(TAG, FAILED, e)
            } catch (e: IllegalStateException) {
                Log.e(TAG, FAILED, e)
            }

            finish()
        }
    }

    private fun run(storage: DownloadStorage) {
        val base = DownloadPath(listOf(PROBE_DIR))
        val work = listOf(PROBE_DIR, "Source", "Work")
        val temporary = work + "Chapter_tmp"
        val page = "002.jpg"
        val first = DownloadPath(temporary + "001.jpg")
        val renamed = DownloadPath(temporary + page)
        val moved = DownloadPath(work + "Chapter" + page)
        val bytes = ByteArray(PAYLOAD_BYTES) { (it % BYTE_RANGE).toByte() }

        storage.delete(base)
        storage.createDirectories(moved.parent())
        storage.writeBytes(first, bytes)
        step("write+read", storage.readBytes(first)?.contentEquals(bytes) == true)
        storage.writeBytes(first, bytes.copyOf(OVERWRITTEN_BYTES))
        step("overwrite truncates", storage.readBytes(first)?.size == OVERWRITTEN_BYTES)
        step("isDirectory", storage.isDirectory(first.parent()) && !storage.isDirectory(first))
        storage.move(from = first, to = renamed)
        step("rename", storage.exists(renamed) && !storage.exists(first))
        storage.move(from = renamed, to = moved)
        step("move across folders", storage.exists(moved) && !storage.exists(renamed))
        step("list", storage.list(moved.parent()).map { it.name } == listOf(page))
        step("delete tree", storage.delete(base) && !storage.exists(base))
    }

    private fun step(
        name: String,
        isPassed: Boolean,
    ) {
        Log.i(TAG, "saf: $name -> ${if (isPassed) "ok" else "FAILED"}")
        check(isPassed) { "saf step failed: $name" }
    }

    private fun DownloadPath.parent() = DownloadPath(segments.dropLast(1))

    private companion object {
        const val TAG = "TachiDebug"
        const val KEY_TREE = "tree"
        const val FAILED = "saf: failed"
        const val PROBE_DIR = "tachi-saf-probe"
        const val PAYLOAD_BYTES = 300_000
        const val BYTE_RANGE = 251
        const val OVERWRITTEN_BYTES = 3
        const val GRANT_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
