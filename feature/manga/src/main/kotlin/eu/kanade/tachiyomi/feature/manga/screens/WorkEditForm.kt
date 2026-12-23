package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields

private const val SAVED_TEXT_FIELDS = 5

/** What the edit sheet holds while the user types: each text field's own state, the status, the tags and [tag]. */
@Stable
internal class WorkEditForm(
    initial: WorkEditFields,
    typedTag: String = "",
) {
    val title = TextFieldState(initial.title)
    val author = TextFieldState(initial.author)
    val artist = TextFieldState(initial.artist)
    val description = TextFieldState(initial.description)

    /** The tag still being typed. */
    val tag = TextFieldState(typedTag)

    var status by mutableIntStateOf(initial.status)
    var genres by mutableStateOf(initial.genres)

    val fields: WorkEditFields
        get() =
            WorkEditFields(
                title = title.text.toString(),
                author = author.text.toString(),
                artist = artist.text.toString(),
                description = description.text.toString(),
                status = status,
                genres = genres,
            )

    /** Replaces everything but the tag being typed; a text that stays the same keeps its cursor. */
    fun fill(fields: WorkEditFields) {
        title.replaceWith(fields.title)
        author.replaceWith(fields.author)
        artist.replaceWith(fields.artist)
        description.replaceWith(fields.description)
        status = fields.status
        genres = fields.genres
    }

    fun addTypedTags() {
        genres = fields.withTags(tag.text.toString()).genres
        tag.clearText()
    }

    companion object {
        /** Keeps the typed values across rotation and process death. */
        val Saver: Saver<WorkEditForm, *> =
            listSaver(
                save = { form -> listOf(form.tag.text.toString()) + form.fields.toSaved() },
                restore = { saved ->
                    WorkEditForm(initial = workEditFieldsOf(saved.drop(1)), typedTag = saved.first())
                },
            )
    }
}

private fun TextFieldState.replaceWith(text: String) {
    if (!this.text.contentEquals(text)) setTextAndPlaceCursorAtEnd(text)
}

/** Keeps the compare dialog's picks across rotation. */
internal val WorkEditFieldsSaver =
    listSaver<WorkEditFields, String>(save = { fields -> fields.toSaved() }, restore = ::workEditFieldsOf)

/** These fields as one list a Bundle can hold; the genres follow the five text fields. */
internal fun WorkEditFields.toSaved(): List<String> =
    listOf(title, author, artist, description, status.toString()) + genres

/** The fields [toSaved] wrote. */
internal fun workEditFieldsOf(saved: List<String>): WorkEditFields =
    WorkEditFields(
        title = saved[0],
        author = saved[1],
        artist = saved[2],
        description = saved[3],
        status = saved[4].toInt(),
        genres = saved.drop(SAVED_TEXT_FIELDS),
    )
