package eu.kanade.tachiyomi.motion

import android.content.pm.ApplicationInfo
import android.content.pm.FeatureInfo
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.extension.AndroidExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionLoader
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionMetadata
import eu.kanade.tachiyomi.extension.ExtensionPackage
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import java.util.concurrent.TimeUnit
import kotlin.reflect.KClass

/** Installs the example sources as extensions, and serves a repository that offers others and one update. */
internal class ExampleExtensions(
    private val app: App,
) {
    private val server = MockWebServer()

    fun install(isNovelPluginInstalled: Boolean) {
        app.graph.extensionManager.loadFromTests()

        installPackage(name = "Cais Mangá", pkgName = CAIS, source = ExampleMangaSource::class)
        installPackage(name = "Porto Scans", pkgName = PORTO, source = ExampleSecondSource::class)

        server.dispatcher = Repository
        server.start()

        val store = app.graph.extensionRepoStore

        store.repos().forEach { repo -> store.remove(repo.url) }
        store.add(server.url("/index.min.json").toString())

        runBlocking {
            app.graph.extensionStartup.awaitFirstLoad()

            for (pkgName in listOf(CAIS, PORTO)) app.graph.extensionManager.trust(pkgName)

            app.graph.extensionManager.reloadInstalled()
            app.graph.extensionManager.refreshAvailable()
        }

        // The app keeps the name of a source that was installed once.
        app.graph.preferences
            .getStringSet("source_names", emptySet())
            .set(setOf("${ExampleNovelSource.ID}:Novelaria"))

        if (isNovelPluginInstalled) {
            app.graph.sourceRegistry.replace(ExampleNovelSource.PLUGIN, listOf(ExampleNovelSource()))
            app.graph.novelPluginManager.showInstalled(novelPlugin)
        }
    }

    /** Installs one more extension, signed by somebody the user has not trusted. */
    fun installUntrusted() {
        installPackage(name = "Barco Velho", pkgName = BARCO, source = ExampleSecondSource::class, signer = 2)
        runBlocking { app.graph.extensionManager.reloadInstalled() }
    }

    fun close() {
        server.close()
    }

    private fun installPackage(
        name: String,
        pkgName: String,
        source: KClass<*>,
        signer: Byte = 1,
    ) {
        val info = PackageInfo()
        val metadata = Bundle()
        val signatures = arrayOf(Signature(byteArrayOf(signer)))

        metadata.putString(ExtensionMetadata.SOURCE_CLASS, source.java.name)
        info.packageName = pkgName
        info.versionName = "1.4.10"
        info.longVersionCode = 10L
        info.reqFeatures = arrayOf(FeatureInfo().apply { this.name = AndroidExtensionPackages.EXTENSION_FEATURE })
        info.signingInfo =
            Shadow.newInstanceOf(SigningInfo::class.java).also { signing ->
                shadowOf(signing).setSignatures(signatures)
                shadowOf(signing).setPastSigningCertificates(signatures)
            }

        info.applicationInfo =
            ApplicationInfo().apply {
                packageName = pkgName
                nonLocalizedLabel = "Tachiyomi: $name"
                metaData = metadata
            }

        val packages = shadowOf(app.packageManager)
        val picture = ExamplePictures.icon(name)

        packages.installPackage(info)
        packages.setUnbadgedApplicationIcon(
            pkgName,
            BitmapDrawable(app.resources, BitmapFactory.decodeByteArray(picture, 0, picture.size)),
        )
    }

    private companion object {
        const val CAIS = "org.example.extension.cais"
        const val PORTO = "org.example.extension.porto"
        const val BARCO = "org.example.extension.barco"

        val novelPlugin =
            InstalledNovelPlugin(
                entry =
                    NovelPluginEntry(
                        id = ExampleNovelSource.PLUGIN,
                        name = "Novelaria",
                        lang = "Português",
                        version = "1.2.0",
                        url = "",
                    ),
                meta = NovelPluginMeta(id = ExampleNovelSource.PLUGIN, name = "Novelaria", version = "1.2.0"),
            )
    }

    private object Repository : Dispatcher() {
        private const val ANSWER_MILLIS = 300L

        private val offered =
            listOf(
                offer(name = "Cais Mangá", pkgName = CAIS, language = "pt-BR"),
                offer(name = "Gaivota", pkgName = "org.example.extension.gaivota", language = "pt-BR"),
                offer(name = "Leme", pkgName = "org.example.extension.leme", language = "pt-BR"),
                offer(name = "Harbor", pkgName = "org.example.extension.harbor", language = "en"),
                offer(name = "Lighthouse", pkgName = "org.example.extension.lighthouse", language = "en"),
                offer(name = "Muelle", pkgName = "org.example.extension.muelle", language = "es"),
                offer(name = "Minato", pkgName = "org.example.extension.minato", language = "ja"),
            )

        override fun dispatch(request: RecordedRequest): MockResponse =
            if (request.url.encodedPath == "/index.min.json") {
                MockResponse
                    .Builder()
                    .body(offered.joinToString(prefix = "[", postfix = "]"))
                    .headersDelay(ANSWER_MILLIS, TimeUnit.MILLISECONDS)
                    .build()
            } else {
                MockResponse(code = 404)
            }

        private fun offer(
            name: String,
            pkgName: String,
            language: String,
        ): String =
            """{"name": "Tachiyomi: $name", "pkg": "$pkgName", "apk": "$pkgName.apk", "lang": "$language", """ +
                """"code": 12, "version": "1.4.12", "nsfw": 0, "sources": [{"name": "$name", "lang": "$language", """ +
                """"id": "${pkgName.hashCode()}", "baseUrl": ""}]}"""
    }
}

// A real plugin is JavaScript, which needs the QuickJS built for Android.
private fun NovelPluginManager.showInstalled(plugin: InstalledNovelPlugin) {
    val installed = NovelPluginManager::class.java.getDeclaredField("_installed")

    installed.isAccessible = true

    @Suppress("UNCHECKED_CAST") // The type of the field.
    val state = installed.get(this) as MutableStateFlow<List<InstalledNovelPlugin>>

    state.value = listOf(plugin)
}

// The classes of the example sources are in the tests, not in an APK that the app's class loader could open.
private fun ExtensionManager.loadFromTests() {
    val loader = ExtensionManager::class.java.getDeclaredField("loader")

    loader.isAccessible = true

    val factory = ExtensionLoader::class.java.getDeclaredField("classLoaderFactory")
    val fromTests: (ExtensionPackage) -> ClassLoader = { checkNotNull(ExampleExtensions::class.java.classLoader) }

    factory.isAccessible = true
    factory.set(loader.get(this), fromTests)
}
