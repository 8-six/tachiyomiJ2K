package eu.kanade.tachiyomi.feature.extensions.state

/** The installs asked for since none was running, in order. */
internal class InstallBatch {
    private val items = linkedMapOf<String, Item>()

    fun add(
        id: String,
        name: String?,
        isUpdate: Boolean,
        steps: Map<String, InstallStep>,
    ) {
        if (steps.values.none { step -> step.isWorking }) items.clear()

        items[id] = Item(name = name, isUpdate = isUpdate)
    }

    fun remove(id: String) {
        items.remove(id)
    }

    fun progress(steps: Map<String, InstallStep>): InstallProgress? {
        val working = items.filterKeys { id -> steps[id]?.isWorking == true }
        // Those that wait for their turn come after the one at work.
        val current = working.minByOrNull { (id, _) -> steps[id] == InstallStep.PENDING } ?: return null

        return InstallProgress(
            name = current.value.name,
            isUpdate = current.value.isUpdate,
            position = items.size - working.size + 1,
            total = items.size,
        )
    }

    private data class Item(
        val name: String?,
        val isUpdate: Boolean,
    )
}
