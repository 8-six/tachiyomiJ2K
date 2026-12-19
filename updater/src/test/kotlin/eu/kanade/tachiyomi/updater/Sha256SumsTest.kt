package eu.kanade.tachiyomi.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class Sha256SumsTest {
    @Test
    fun `reads sha256sum output with and without the dot slash`() {
        val a = "A".repeat(64)
        val b = "b".repeat(64)

        val listing =
            listOf(
                "$a  ./tachi-v1.3.0-x86.apk",
                "$b *tachi-v1.3.0-universal.apk",
                "",
                "not a line",
            ).joinToString(separator = "\n")

        val sums = Sha256Sums.parse(listing)

        assertEquals(
            mapOf("tachi-v1.3.0-x86.apk" to "a".repeat(64), "tachi-v1.3.0-universal.apk" to b),
            sums,
        )
    }
}
