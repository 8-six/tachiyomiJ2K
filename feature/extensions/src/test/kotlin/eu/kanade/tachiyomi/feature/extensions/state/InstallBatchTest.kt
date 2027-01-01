package eu.kanade.tachiyomi.feature.extensions.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstallBatchTest {
    private val batch = InstallBatch()

    @Test
    fun `the one at work is named before those that wait, and the finished ones count`() {
        add(id = "a", steps = emptyMap())
        add(id = "b", steps = mapOf("a" to InstallStep.DOWNLOADING))
        add(id = "c", steps = mapOf("a" to InstallStep.DOWNLOADING))

        assertEquals(
            InstallProgress(name = "c", isUpdate = false, position = 2, total = 3),
            batch.progress(mapOf("b" to InstallStep.PENDING, "c" to InstallStep.INSTALLING)),
        )
    }

    @Test
    fun `the count starts again once all ended, and a cancelled one leaves it`() {
        add(id = "a", steps = emptyMap())
        assertNull(batch.progress(mapOf("a" to InstallStep.ERROR)))

        add(id = "b", steps = mapOf("a" to InstallStep.ERROR))
        add(id = "c", steps = mapOf("b" to InstallStep.PENDING))
        batch.remove("b")

        assertEquals(
            InstallProgress(name = "c", isUpdate = false, position = 1, total = 1),
            batch.progress(mapOf("a" to InstallStep.ERROR, "c" to InstallStep.PENDING)),
        )
    }

    private fun add(
        id: String,
        steps: Map<String, InstallStep>,
    ) {
        batch.add(id = id, name = id, isUpdate = false, steps = steps)
    }
}
