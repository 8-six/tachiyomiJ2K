package eu.kanade.tachiyomi.widget.preference

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.ReplacementSpan
import androidx.core.content.edit
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.TwoStatePreference
import eu.kanade.tachiyomi.R

// 8SIX -->

/**
 * Finds settings the user changed from their default and puts them back. The default is the one the settings page
 * declares (`defaultValue`, or `bindTo()` of the app preference); settings without one are never marked.
 */
object PreferenceDefaults {
    // androidx.preference keeps the declared default private; proguard-rules.pro keeps the field's name
    private val defaultField by lazy {
        runCatching { Preference::class.java.getDeclaredField("mDefaultValue").apply { isAccessible = true } }.getOrNull()
    }

    fun defaultOf(preference: Preference): Any? = runCatching { defaultField?.get(preference) }.getOrNull()

    /** True when the stored value differs from the declared default. A value never stored is the default. */
    fun isModified(preference: Preference): Boolean {
        val key = preference.key ?: return false
        if (!preference.isPersistent || preference.preferenceDataStore != null) return false
        val default = defaultOf(preference) ?: return false
        val stored = preference.sharedPreferences?.all?.get(key) ?: return false
        return !sameValue(stored, default)
    }

    /** Compares a stored value with a default that may be declared with another type (1 and "1", 1 and 1.0). */
    fun sameValue(
        stored: Any,
        default: Any,
    ): Boolean {
        if (stored is Set<*> || default is Set<*>) {
            return (stored as? Set<*>)?.map { it.toString() }?.toSet() == (default as? Set<*>)?.map { it.toString() }?.toSet()
        }
        val a = stored.toString()
        val b = default.toString()
        if (a == b) return true
        val x = a.toDoubleOrNull() ?: return false
        return x == b.toDoubleOrNull()
    }

    /**
     * Puts the default back the same way a pick does: the page's change listener runs first (so a theme or layout
     * change still applies), then the stored value is removed so the default is read from now on.
     * Returns false when the listener refused the change.
     */
    fun restore(preference: Preference): Boolean {
        val default = defaultOf(preference) ?: return false
        if (!preference.callChangeListener(default)) return false
        when (preference) {
            is TwoStatePreference -> (default as? Boolean)?.let { preference.isChecked = it }
            is EditTextPreference -> preference.text = default.toString()
        }
        preference.sharedPreferences?.edit { remove(preference.key) }
        return true
    }

    /** What the default is called on screen: the option's own label for choices, On or Off for switches. */
    fun defaultLabel(preference: Preference): String? {
        val default = defaultOf(preference) ?: return null
        val context = preference.context
        return when (preference) {
            is TwoStatePreference -> context.getString(if (default == true) R.string.switch_on else R.string.switch_off)
            is IntListMatPreference ->
                preference.entries.getOrNull(preference.entryValues.indexOfFirst { sameValue(it, default) })
            is MultiListMatPreference ->
                (default as? Set<*>)
                    ?.mapNotNull { value -> preference.entries.getOrNull(preference.entryValues.indexOf(value.toString())) }
                    ?.joinToString()
            is ListMatPreference ->
                preference.entries.getOrNull(preference.entryValues.indexOfFirst { sameValue(it, default) })
            else -> default.toString().takeIf { it.isNotBlank() }
        }
    }
}

/** The small accent dot after the title of a changed setting. */
class ModifiedDotSpan(
    private val color: Int,
    private val radius: Float,
    private val gap: Float,
) : ReplacementSpan() {
    override fun getSize(
        paint: Paint,
        text: CharSequence?,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?,
    ): Int = (gap + radius * 2).toInt()

    override fun draw(
        canvas: Canvas,
        text: CharSequence?,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        val old = paint.color
        paint.color = color
        // Centered on the text's x-height, not the line box, so it lines up with the title in any font
        val centerY = y + (paint.ascent() + paint.descent()) / 2f
        canvas.drawCircle(x + gap + radius, centerY, radius, paint)
        paint.color = old
    }
}
// 8SIX <--
