package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.text.TextRange
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import eu.kanade.tachiyomi.feature.library.state.addedTo

/** J2K's shortcut after the search builder: a backspace right after a term without a value drops all of it. */
internal class LibrarySearchTermEraser : InputTransformation {
    private var pending: TextRange? = null

    /** Types [insert] into [field] and remembers it until the next edit. */
    fun insert(
        field: TextFieldState,
        insert: LibrarySearchInsert,
    ) {
        val edit = insert.addedTo(field.text.toString())

        field.edit {
            replace(start = 0, end = length, text = edit.text)
            selection = TextRange(edit.cursor)
        }

        pending = edit.pendingStart?.let { start -> TextRange(start = start, end = edit.text.length) }
    }

    override fun TextFieldBuffer.transformInput() {
        val term = pending

        pending = null

        if (term == null || changes.changeCount != 1 || length != originalText.length - 1) return

        val erased = changes.getOriginalRange(0)

        if (erased in term) {
            revertAllChanges()
            delete(start = term.min, end = term.max)
        }
    }
}
