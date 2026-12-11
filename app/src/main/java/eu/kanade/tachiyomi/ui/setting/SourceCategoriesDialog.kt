package eu.kanade.tachiyomi.ui.setting

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.SourceCategoryNameDialogBinding
import eu.kanade.tachiyomi.source.SourceCategories
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.util.system.materialAlertDialog
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// KMK -->

/** Dialogs to manage source categories and to pick the one Global Search is limited to. */
class SourceCategoriesDialog(
    private val activity: Activity,
) {
    private val preferences: PreferencesHelper = Injekt.get()
    private val sourceManager: SourceManager = Injekt.get()
    private val store = SourceCategories(preferences)

    /** Lists the categories; picking one edits it, "New category" creates one. */
    fun showManager() {
        val categories = store.all()
        val names = categories.keys.sorted()
        val items = (names + activity.getString(R.string.new_source_category)).toTypedArray()
        activity
            .materialAlertDialog()
            .setTitle(R.string.source_categories)
            .setItems(items) { _, which ->
                if (which < names.size) edit(names[which], categories) else askName(categories)
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Single choice between "no category" and the existing categories. */
    fun showPicker(
        forBrowse: Boolean = false,
        onPicked: () -> Unit,
    ) {
        val pref = if (forBrowse) preferences.browseSourceCategory() else preferences.globalSearchSourceCategory()
        val names = store.all().keys.sorted()
        if (names.isEmpty()) {
            showManager()
            return
        }
        val items = (listOf(activity.getString(R.string.none)) + names).toTypedArray()
        val current = pref.get()
        val checked = names.indexOf(current) + 1
        activity
            .materialAlertDialog()
            .setTitle(R.string.global_search_source_category)
            .setSingleChoiceItems(items, checked) { dialog, which ->
                pref.set(if (which == 0) "" else names[which - 1])
                onPicked()
                dialog.dismiss()
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun askName(categories: Map<String, Set<Long>>) {
        // 8SIX -->
        val binding = SourceCategoryNameDialogBinding.inflate(activity.layoutInflater)
        val dialog =
            activity
                .materialAlertDialog()
                .setTitle(R.string.new_source_category)
                .setView(binding.root)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    val name =
                        binding.name.text
                            .toString()
                            .trim()
                    if (name.isNotEmpty() && name !in categories) edit(name, categories)
                }.setNegativeButton(android.R.string.cancel, null)
                .create()
        dialog.setOnShowListener {
            val ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

            fun validate() {
                val name =
                    binding.name.text
                        .toString()
                        .trim()
                val exists = name in categories
                binding.nameTextLayout.error = if (exists) activity.getString(R.string.category_with_name_exists) else null
                ok.isEnabled = name.isNotEmpty() && !exists
            }
            validate()
            binding.name.doAfterTextChanged { validate() }
            binding.name.requestFocus()
        }
        dialog.show()
        // 8SIX <--
    }

    private fun edit(
        name: String,
        categories: Map<String, Set<Long>>,
    ) {
        val enabledLanguages = preferences.enabledLanguages().get()
        val sources =
            sourceManager
                .getCatalogueSources()
                .filter { it.lang in enabledLanguages }
                .sortedBy { "(${it.lang}) ${it.name}" }
        val members = categories[name].orEmpty()
        val checked = BooleanArray(sources.size) { sources[it].id in members }
        val labels = sources.map { "${it.name} (${it.lang})" }.toTypedArray()
        val builder =
            activity
                .materialAlertDialog()
                .setTitle(name)
                .setMultiChoiceItems(labels, checked) { _, which, isChecked -> checked[which] = isChecked }
                .setPositiveButton(R.string.save) { _, _ ->
                    val ids = sources.filterIndexed { index, _ -> checked[index] }.map { it.id }.toSet()
                    store.save(categories + (name to ids))
                }.setNegativeButton(android.R.string.cancel, null)
        if (name in categories) {
            // 8SIX -->
            builder.setNeutralButton(R.string.delete) { _, _ ->
                activity
                    .materialAlertDialog()
                    .setTitle(R.string.confirm_category_deletion)
                    .setMessage(name)
                    .setPositiveButton(R.string.delete) { _, _ -> store.save(categories - name) }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
            // 8SIX <--
        }
        builder.show()
    }
}
// KMK <--
