package eu.kanade.tachiyomi.ui.category

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.databinding.CategoriesControllerBinding
import eu.kanade.tachiyomi.ui.base.SmallToolbarInterface
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.category.CategoryPresenter.Companion.CREATE_CATEGORY_ORDER
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.materialAlertDialog
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.liftAppbarWith
import eu.kanade.tachiyomi.util.view.snack
import eu.kanade.tachiyomi.widget.GroupedCardsDecoration

/**
 * Controller to manage the categories for the users' library.
 */
class CategoryController(
    bundle: Bundle? = null,
) : BaseController<CategoriesControllerBinding>(bundle),
    FlexibleAdapter.OnItemClickListener,
    FlexibleAdapter.OnItemMoveListener,
    SmallToolbarInterface,
    CategoryAdapter.CategoryItemListener {
    // 8SIX: the categories of manga or of novels
    constructor(contentType: Int) : this(bundleOf(CONTENT_TYPE to contentType))

    val contentType: Int get() = args.getInt(CONTENT_TYPE, ContentType.MANGA)

    /**
     * Adapter containing category items.
     */
    private var adapter: CategoryAdapter? = null

    /**
     * Undo helper used for restoring a deleted category.
     */
    private var snack: Snackbar? = null

    /**
     * Creates the presenter for this controller. Not to be manually called.
     */
    private val presenter = CategoryPresenter(this)

    /**
     * Returns the toolbar title to show when this controller is attached.
     */
    override fun getTitle(): String? =
        resources?.getString(if (contentType == ContentType.NOVEL) R.string.edit_novel_categories else R.string.edit_categories)

    // 8SIX -->
    override fun onCreateOptionsMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        inflater.inflate(R.menu.categories, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != R.id.action_sort_categories) return super.onOptionsItemSelected(item)
        val activity = activity ?: return true
        val modes = CategorySortMode.entries
        val labels =
            modes
                .map {
                    when (it) {
                        CategorySortMode.NameAscending -> R.string.category_sort_name_asc
                        CategorySortMode.NameDescending -> R.string.category_sort_name_desc
                        CategorySortMode.DateAddedNewest -> R.string.category_sort_added_newest
                        CategorySortMode.DateAddedOldest -> R.string.category_sort_added_oldest
                        CategorySortMode.DateModifiedNewest -> R.string.category_sort_modified_newest
                    }
                }.map { activity.getString(it) }
                .toTypedArray()
        activity
            .materialAlertDialog()
            .setTitle(R.string.sort_by)
            .setItems(labels) { _, which ->
                presenter.sortCategories(modes[which])
                activity.toast(R.string.categories_sorted)
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
        return true
    }
    // 8SIX <--

    override fun createBinding(inflater: LayoutInflater) = CategoriesControllerBinding.inflate(inflater)

    /**
     * Called after view inflation. Used to initialize the view.
     *
     * @param view The view of this controller.
     */
    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        binding.recycler.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> placeEmptyHint() }
        binding.recycler.addOnScrollListener(
            object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: androidx.recyclerview.widget.RecyclerView,
                    dx: Int,
                    dy: Int,
                ) = placeEmptyHint()
            },
        )
        liftAppbarWith(binding.recycler, true, changeMarginsInstead = true)

        adapter = CategoryAdapter(this@CategoryController)
        binding.recycler.layoutManager = LinearLayoutManager(view.context)
        binding.recycler.setHasFixedSize(true)
        binding.recycler.adapter = adapter
        // 8SIX: the categories as one Material 3 grouped list
        binding.recycler.addItemDecoration(GroupedCardsDecoration(view.context))
        adapter?.isHandleDragEnabled = true
        adapter?.isPermanentDelete = false

        presenter.getCategories()
    }

    /**
     * Called when the view is being destroyed. Used to release references and remove callbacks.
     *
     * @param view The view of this controller.
     */
    override fun onDestroyView(view: View) {
        // Manually call callback to delete categories if required
        snack?.dismiss()
        view.clearFocus()
        confirmDelete()
        snack = null
        adapter = null
        super.onDestroyView(view)
    }

    override fun handleBack(): Boolean {
        view?.clearFocus()
        confirmDelete()
        return super.handleBack()
    }

    /**
     * Called from the presenter when the categories are updated.
     *
     * @param categories The new list of categories to display.
     */
    fun setCategories(categories: List<CategoryItem>) {
        val adapter = adapter ?: return
        adapter.updateDataSet(categories)
        // 8SIX: explain the otherwise blank screen
        binding.emptyHint.isVisible = categories.none { it.category.order != CREATE_CATEGORY_ORDER }
        placeEmptyHint()
    }

    // 8SIX: the hint sits under the "Create new category" block wherever the list puts it (toolbar size, insets)
    private fun placeEmptyHint() {
        if (!binding.emptyHint.isVisible) return
        val first = binding.recycler.getChildAt(0) ?: return
        binding.emptyHint.translationY = (binding.recycler.top + first.bottom + 24.dpToPx - binding.emptyHint.top).toFloat()
    }

    /**
     * Called when an item in the list is clicked.
     *
     * @param position The position of the clicked item.
     * @return true if this click should enable selection mode.
     */
    override fun onItemClick(
        view: View?,
        position: Int,
    ): Boolean {
        adapter?.resetEditing(position)
        return true
    }

    override fun onCategoryRename(
        position: Int,
        newName: String,
    ): Boolean {
        val category = adapter?.getItem(position)?.category ?: return false
        if (newName.isBlank()) {
            activity?.toast(R.string.category_cannot_be_blank)
            return false
        }
        if (category.order == CREATE_CATEGORY_ORDER) {
            return (presenter.createCategory(newName))
        }
        return (presenter.renameCategory(category, newName))
    }

    override fun onItemDelete(position: Int) {
        activity!!
            .materialAlertDialog()
            .setTitle(R.string.confirm_category_deletion)
            .setMessage(R.string.confirm_category_deletion_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteCategory(position)
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun deleteCategory(position: Int) {
        confirmDelete()
        adapter?.removeItem(position)
        snack =
            view?.snack(R.string.category_deleted, Snackbar.LENGTH_INDEFINITE) {
                var undoing = false
                setAction(R.string.undo) {
                    adapter?.restoreDeletedItems()
                    undoing = true
                }
                addCallback(
                    object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                        override fun onDismissed(
                            transientBottomBar: Snackbar?,
                            event: Int,
                        ) {
                            super.onDismissed(transientBottomBar, event)
                            if (!undoing) confirmDelete()
                        }
                    },
                )
            }
        (activity as? MainActivity)?.setUndoSnackBar(snack)
    }

    /**
     * Called when an item is released from a drag.
     *
     * @param position The position of the released item.
     */
    override fun onItemReleased(position: Int) {
        val adapter = adapter ?: return
        val categories = (0 until adapter.itemCount).mapNotNull { adapter.getItem(it)?.category }
        presenter.reorderCategories(categories)
    }

    fun confirmDelete() {
        val adapter = adapter ?: return
        presenter.deleteCategory(adapter.deletedItems.map { it.category }.firstOrNull())
        adapter.confirmDeletion()
        snack = null
    }

    override fun onActionStateChanged(
        viewHolder: RecyclerView.ViewHolder?,
        actionState: Int,
    ) {}

    override fun onItemMove(
        fromPosition: Int,
        toPosition: Int,
    ) {}

    override fun shouldMoveItem(
        fromPosition: Int,
        toPosition: Int,
    ): Boolean = toPosition > 0

    /**
     * Called from the presenter when a category with the given name already exists.
     */
    fun onCategoryExistsError() {
        activity?.toast(R.string.category_with_name_exists)
    }

    private companion object {
        const val CONTENT_TYPE = "content_type"
    }
}
