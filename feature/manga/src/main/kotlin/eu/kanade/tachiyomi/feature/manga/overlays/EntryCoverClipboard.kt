package eu.kanade.tachiyomi.feature.manga.overlays

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.getSystemService
import eu.kanade.tachiyomi.feature.manga.R

private const val ANY_IMAGE = "image/*"

/** J2K's copy and paste of a cover through the system clipboard. */
internal object EntryCoverClipboard {
    /**
     * True while the clipboard holds a picture. It asks for the description only: Android 12 tells the user each time
     * an app reads the clip itself. Both are hidden from an app without the focus.
     */
    fun hasPicture(context: Context): Boolean =
        context.getSystemService<ClipboardManager>()?.primaryClipDescription?.hasMimeType(ANY_IMAGE) == true

    /** The picture the clipboard holds, or null. Read it only when the user pastes. */
    fun picture(context: Context): Uri? {
        val clip =
            if (hasPicture(context)) context.getSystemService<ClipboardManager>()?.primaryClip else null

        return clip?.takeIf { held -> held.itemCount > 0 }?.run { getItemAt(0).uri }
    }

    // Android 13 and later show their own copy notice; older versions get J2K's toast.
    suspend fun copy(
        context: Context,
        model: Any,
        title: String,
    ) {
        val uri = EntryCoverExport.cached(context = context, model = model, title = title)

        if (uri != null) {
            context
                .getSystemService<ClipboardManager>()
                ?.setPrimaryClip(ClipData.newUri(context.contentResolver, title, uri))
        }

        if (uri == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val notice = if (uri == null) R.string.entry_cover_save_failed else R.string.entry_cover_copied

            Toast.makeText(context, notice, Toast.LENGTH_SHORT).show()
        }
    }
}
