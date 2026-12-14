package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExtensionClasspathContractTest {
    @Test
    fun `host classpath provides every library referenced by real extensions`() {
        val loader = ExtensionClasspathContractTest::class.java.classLoader
        val missing =
            REQUIRED_CLASSES.filter { className ->
                try {
                    Class.forName(className, false, loader)
                    false
                } catch (_: ClassNotFoundException) {
                    true
                }
            }

        assertTrue(missing.isEmpty(), "Missing from host classpath: ${missing.joinToString()}")
    }

    private companion object {
        val REQUIRED_CLASSES =
            listOf(
                "androidx.preference.PreferenceScreen",
                "app.cash.quickjs.QuickJs",
                "com.squareup.zstd.okio.OkioZstd",
                "eu.kanade.tachiyomi.AppInfo",
                "eu.kanade.tachiyomi.network.NetworkHelper",
                "eu.kanade.tachiyomi.network.OkHttpExtensionsKt",
                "eu.kanade.tachiyomi.network.RequestsKt",
                "eu.kanade.tachiyomi.source.online.HttpSource",
                "eu.kanade.tachiyomi.source.model.Page",
                "eu.kanade.tachiyomi.source.model.SManga",
                "kotlin.Unit",
                "kotlin.time.Instant",
                "kotlinx.coroutines.CoroutineScope",
                "kotlinx.serialization.KSerializer",
                "kotlinx.serialization.internal.PluginGeneratedSerialDescriptor",
                "kotlinx.serialization.json.Json",
                "kotlinx.serialization.json.okio.OkioStreamsKt",
                "okhttp3.OkHttpClient",
                "okhttp3.brotli.Brotli",
                "okhttp3.zstd.Zstd",
                "okio.Buffer",
                "okio.Okio",
                "org.jsoup.Jsoup",
                "rx.Observable",
                "uy.kohesive.injekt.InjektKt",
                "uy.kohesive.injekt.api.FullTypeReference",
                "uy.kohesive.injekt.api.InjektFactory",
            )
    }
}
