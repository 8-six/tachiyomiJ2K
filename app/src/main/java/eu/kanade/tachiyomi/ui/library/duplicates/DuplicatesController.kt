package eu.kanade.tachiyomi.ui.library.duplicates

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.LibraryManga
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.DuplicatesControllerBinding
import eu.kanade.tachiyomi.databinding.MangaListItemBinding
import eu.kanade.tachiyomi.databinding.RecentsFooterItemBinding
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.manga.MangaDetailsController
import eu.kanade.tachiyomi.ui.migration.manga.design.PreMigrationController
import eu.kanade.tachiyomi.util.manga.LibraryDuplicates
import eu.kanade.tachiyomi.util.system.launchUI
import eu.kanade.tachiyomi.util.system.withIOContext
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.setCards
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Library entries added more than once (same title, usually from different sources). Each group can
 * be opened entry by entry or sent to migration, which keeps one and moves chapters and tracking.
 */
class DuplicatesController : BaseController<DuplicatesControllerBinding>() {
    private val db: DatabaseHelper by injectLazy()
    private val preferences: PreferencesHelper by injectLazy()
    private val sourceManager: SourceManager by injectLazy()

    private var adapter: DuplicatesAdapter? = null

    override fun getTitle(): String? = resources?.getString(R.string.find_duplicates)

    override fun createBinding(inflater: LayoutInflater) = DuplicatesControllerBinding.inflate(inflater)

    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        scrollViewWith(binding.duplicatesRecycler, padBottom = true)
        adapter =
            DuplicatesAdapter(
                showOutline = preferences.outlineOnCovers().get(),
                sourceName = { sourceManager.getOrStub(it).toString() },
                onOpen = { manga -> router.pushController(MangaDetailsController(manga).withFadeTransaction()) },
                onMigrate = { group ->
                    PreMigrationController.navigateToMigration(
                        preferences.skipPreMigration().get(),
                        router,
                        group.mapNotNull { it.id },
                    )
                },
            )
        binding.duplicatesRecycler.layoutManager = LinearLayoutManagerAccurateOffset(view.context)
        binding.duplicatesRecycler.adapter = adapter
    }

    override fun onDestroyView(view: View) {
        adapter = null
        super.onDestroyView(view)
    }

    // Reloaded each time the screen shows, so returning from a migration or a manga page is up to date
    override fun onAttach(view: View) {
        super.onAttach(view)
        load()
    }

    private fun load() {
        viewScope.launchUI {
            val groups = withIOContext { LibraryDuplicates.group(db.getLibraryMangas().executeAsBlocking()) }
            adapter?.submit(groups)
            if (groups.isEmpty()) {
                binding.emptyView.show(R.drawable.ic_content_copy_24dp, R.string.no_duplicates_found)
            } else {
                binding.emptyView.hide()
            }
            binding.duplicatesRecycler.isVisible = groups.isNotEmpty()
        }
    }
}

private class DuplicatesAdapter(
    private val showOutline: Boolean,
    private val sourceName: (Long) -> String,
    private val onOpen: (LibraryManga) -> Unit,
    private val onMigrate: (List<LibraryManga>) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private sealed interface Row {
        data class Header(
            val group: List<LibraryManga>,
        ) : Row

        data class Entry(
            val manga: LibraryManga,
        ) : Row

        data class Migrate(
            val group: List<LibraryManga>,
        ) : Row
    }

    private var rows: List<Row> = emptyList()

    fun submit(groups: List<List<LibraryManga>>) {
        rows = groups.flatMap { group -> listOf(Row.Header(group)) + group.map { Row.Entry(it) } + Row.Migrate(group) }
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) =
        when (rows[position]) {
            is Row.Header -> TYPE_HEADER
            is Row.Entry -> TYPE_ENTRY
            is Row.Migrate -> TYPE_MIGRATE
        }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderHolder(inflater.inflate(R.layout.recent_chapters_section_item, parent, false))
            TYPE_ENTRY -> EntryHolder(MangaListItemBinding.inflate(inflater, parent, false))
            else -> MigrateHolder(RecentsFooterItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        when (val row = rows[position]) {
            is Row.Header -> (holder as HeaderHolder).bind(row.group)
            is Row.Entry -> (holder as EntryHolder).bind(row.manga)
            is Row.Migrate -> (holder as MigrateHolder).bind(row.group)
        }
    }

    private class HeaderHolder(
        view: View,
    ) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.section_text)

        init {
            view.findViewById<View>(R.id.last_updated_text).isVisible = false
        }

        fun bind(group: List<LibraryManga>) {
            title.text = group.first().title
        }
    }

    private inner class EntryHolder(
        private val binding: MangaListItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            setCards(showOutline, binding.card, binding.unreadDownloadBadge.badgeView)
            binding.inLibraryBadge.badge.isVisible = false
            binding.duplicateInLibraryBadge.duplicateBadge.isVisible = false
        }

        fun bind(manga: LibraryManga) {
            val resources = itemView.resources
            binding.title.text = sourceName(manga.source)
            binding.subtitle.text = resources.getString(R.string.duplicate_read_progress, manga.read, manga.totalChapters)
            binding.coverThumbnail.dispose()
            binding.coverThumbnail.loadManga(manga)
            itemView.setOnClickListener { onOpen(manga) }
        }
    }

    private inner class MigrateHolder(
        private val binding: RecentsFooterItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.title.setText(R.string.migrate)
        }

        fun bind(group: List<LibraryManga>) {
            itemView.setOnClickListener { onMigrate(group) }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ENTRY = 1
        private const val TYPE_MIGRATE = 2
    }
}
// 8SIX <--
