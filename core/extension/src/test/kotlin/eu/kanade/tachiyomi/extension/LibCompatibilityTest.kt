package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class LibCompatibilityTest {
    @ParameterizedTest
    @ValueSource(doubles = [1.3, 1.4, 1.5, 1.6, 1.7])
    fun `every version in the range is supported`(lib: Double) {
        assertEquals(LibCompatClass.Supported, LibCompatibility.classify(lib))
    }

    @ParameterizedTest
    @ValueSource(doubles = [1.2, 1.29, 0.0, -1.0, 1.0])
    fun `a version below the range is too old`(lib: Double) {
        assertEquals(LibCompatClass.TooOld, LibCompatibility.classify(lib))
    }

    @ParameterizedTest
    @ValueSource(doubles = [1.71, 1.8, 2.0, Double.MAX_VALUE])
    fun `a version above the range is too new`(lib: Double) {
        assertEquals(LibCompatClass.TooNew, LibCompatibility.classify(lib))
    }

    @Test
    fun `null, NaN and infinities are malformed`() {
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classify(null))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classify(Double.NaN))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classify(Double.POSITIVE_INFINITY))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classify(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun `the class agrees with the loader range`() {
        assertEquals(LibCompatClass.Supported, LibCompatibility.classify(ExtensionLoader.LIB_VERSION_MIN))
        assertEquals(LibCompatClass.Supported, LibCompatibility.classify(ExtensionLoader.LIB_VERSION_MAX))
    }

    @Test
    fun `a version name is read like the loader reads it`() {
        assertEquals(LibCompatClass.Supported, LibCompatibility.classifyVersionName("1.6.72"))
        assertEquals(LibCompatClass.TooNew, LibCompatibility.classifyVersionName("1.8.1"))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classifyVersionName(null))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classifyVersionName(""))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classifyVersionName("abc.1"))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classifyVersionName("NaN.1"))
        assertEquals(LibCompatClass.Malformed, LibCompatibility.classifyVersionName("Infinity.1"))
    }

    @Test
    fun `each version adds to the earlier one and lib 1_3 has only AppInfo`() {
        val v13 = LibCompatibility.featuresOf(1.3)
        val v14 = LibCompatibility.featuresOf(1.4)
        val v16 = LibCompatibility.featuresOf(1.6)
        val v17 = LibCompatibility.featuresOf(1.7)

        assertEquals(setOf(LibCompatFeature.AppInfo), v13)
        assertTrue(v16.containsAll(v14))
        assertTrue(v17.containsAll(v16))
        assertEquals(LibCompatFeature.entries.toSet(), v17)
    }

    @Test
    fun `lib 1_4 adds the JavaScript engine and web urls and lib 1_7 adds the content rating`() {
        val v14 = LibCompatibility.featuresOf(1.4)
        val v16 = LibCompatibility.featuresOf(1.6)

        assertEquals(
            setOf(
                LibCompatFeature.AppInfo,
                LibCompatFeature.JavaScriptEngine,
                LibCompatFeature.RequestHelpers,
                LibCompatFeature.WebUrls,
            ),
            v14,
        )
        assertTrue(LibCompatFeature.SuspendSourceApi in v16)
        assertFalse(LibCompatFeature.ContentRating in v16)
    }

    @Test
    fun `an unsupported version has no features`() {
        assertTrue(LibCompatibility.featuresOf(1.2).isEmpty())
        assertTrue(LibCompatibility.featuresOf(1.8).isEmpty())
        assertTrue(LibCompatibility.featuresOf(Double.NaN).isEmpty())
        assertTrue(LibCompatibility.featuresOf(null).isEmpty())
    }
}
