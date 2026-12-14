@file:Suppress("DEPRECATION") // CatalogueSource.lang is how legacy extensions declare their language.

package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.lang.reflect.InvocationTargetException

/**
 * Loads the sources of installed extensions. Failures are values: [ExtensionLoadResult.Failed] carries the reason.
 * No class of an extension is loaded before [trust] accepts it.
 *
 * @param trust decides, by signer, which extensions may load.
 * @param classLoaderFactory creates the loader of one extension (the app uses [ChildFirstPathClassLoader]).
 * @param isNsfwAllowed is read on every load, so a changed preference applies to the next load.
 */
@Suppress("ReturnCount") // Guard clauses: each check ends the load with its own failure.
class ExtensionLoader(
    private val trust: ExtensionTrust,
    private val classLoaderFactory: (ExtensionPackage) -> ClassLoader,
    private val isNsfwAllowed: () -> Boolean,
) {
    fun load(
        extension: ExtensionPackage,
        isInstalledByApp: Boolean,
    ): ExtensionLoadResult {
        val pkgName = extension.pkgName
        val versionName = extension.versionName

        if (versionName.isNullOrEmpty()) {
            return ExtensionLoadResult.Failed(pkgName, LoadFailure.MissingVersionName)
        }

        val libVersion = libVersionOf(versionName)

        if (libVersion == null || libVersion < LIB_VERSION_MIN || libVersion > LIB_VERSION_MAX) {
            return ExtensionLoadResult.Failed(pkgName, LoadFailure.UnsupportedLibVersion(libVersion))
        }

        if (extension.signers.isEmpty()) {
            return ExtensionLoadResult.Failed(pkgName, LoadFailure.NotSigned)
        }

        if (!trust.isTrusted(extension, isInstalledByApp)) {
            val untrusted =
                UntrustedExtension(
                    name = extension.name,
                    pkgName = pkgName,
                    versionName = versionName,
                    versionCode = extension.versionCode,
                    libVersion = libVersion,
                    signers = extension.signers,
                )

            return ExtensionLoadResult.Untrusted(untrusted)
        }

        if (extension.metadata.isNsfw && !isNsfwAllowed()) {
            return ExtensionLoadResult.Failed(pkgName, LoadFailure.NsfwNotAllowed)
        }

        return loadSources(extension, versionName, libVersion)
    }

    /**
     * Loads every extension on [dispatcher]. A signer learned from one extension applies to all of them, whatever the
     * order of [extensions].
     */
    suspend fun loadAll(
        extensions: List<ExtensionPackage>,
        isInstalledByApp: (ExtensionPackage) -> Boolean,
        dispatcher: CoroutineDispatcher,
    ): List<ExtensionLoadResult> {
        for (extension in extensions) {
            trust.isTrusted(extension, isInstalledByApp(extension))
        }

        return coroutineScope {
            extensions
                .map { extension -> async(dispatcher) { load(extension, isInstalledByApp(extension)) } }
                .awaitAll()
        }
    }

    private fun loadSources(
        extension: ExtensionPackage,
        versionName: String,
        libVersion: Double,
    ): ExtensionLoadResult {
        val pkgName = extension.pkgName
        val declared =
            extension.metadata.sourceClasses
                ?: return ExtensionLoadResult.Failed(pkgName, LoadFailure.MissingSourceClass)
        val classNames =
            declared.split(CLASS_SEPARATOR).map { className -> absoluteClassName(pkgName, className.trim()) }

        val classLoader = classLoaderFactory(extension)
        val sources = mutableListOf<Source>()

        for (className in classNames) {
            when (val loaded = instantiate(classLoader, className)) {
                is SourceLoad.Loaded -> sources += loaded.sources
                is SourceLoad.Rejected -> return ExtensionLoadResult.Failed(pkgName, loaded.failure)
            }
        }

        val loadedExtension =
            LoadedExtension(
                name = extension.name,
                pkgName = pkgName,
                versionName = versionName,
                versionCode = extension.versionCode,
                libVersion = libVersion,
                lang = languageOf(sources),
                isNsfw = extension.metadata.isNsfw,
                sources = sources,
                factoryClass = extension.metadata.factoryClass,
                isShared = extension.isShared,
            )

        return ExtensionLoadResult.Loaded(loadedExtension)
    }

    // Extension code is third-party: any exception from its constructor or factory must become a result.
    @Suppress("TooGenericExceptionCaught")
    private fun instantiate(
        classLoader: ClassLoader,
        className: String,
    ): SourceLoad =
        try {
            val instance = Class.forName(className, false, classLoader).getDeclaredConstructor().newInstance()

            when (instance) {
                is Source -> SourceLoad.Loaded(listOf(instance))
                is SourceFactory -> SourceLoad.Loaded(instance.createSources())
                else -> SourceLoad.Rejected(LoadFailure.UnknownSourceType(className, instance.javaClass.name))
            }
        } catch (e: ReflectiveOperationException) {
            SourceLoad.Rejected(LoadFailure.SourceClassFailed(className, e.unwrapped()))
        } catch (e: LinkageError) {
            SourceLoad.Rejected(LoadFailure.SourceClassFailed(className, e))
        } catch (e: RuntimeException) {
            SourceLoad.Rejected(LoadFailure.SourceClassFailed(className, e))
        }

    private fun Throwable.unwrapped(): Throwable = (this as? InvocationTargetException)?.cause ?: this

    private fun absoluteClassName(
        pkgName: String,
        className: String,
    ): String = if (className.startsWith('.')) "$pkgName$className" else className

    private fun languageOf(sources: List<Source>): String {
        val languages =
            sources
                .filterIsInstance<CatalogueSource>()
                .map { source -> source.lang }
                .toSet()

        return when (languages.size) {
            0 -> ""
            1 -> languages.first()
            else -> "all"
        }
    }

    private sealed interface SourceLoad {
        data class Loaded(
            val sources: List<Source>,
        ) : SourceLoad

        data class Rejected(
            val failure: LoadFailure,
        ) : SourceLoad
    }

    companion object {
        const val LIB_VERSION_MIN = 1.3
        const val LIB_VERSION_MAX = 1.7

        private const val CLASS_SEPARATOR = ";"

        /** "1.6.72" declares library 1.6. */
        fun libVersionOf(versionName: String): Double? = versionName.substringBeforeLast('.').toDoubleOrNull()
    }
}
