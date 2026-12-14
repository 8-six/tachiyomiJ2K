package eu.kanade.tachiyomi.extension

import dalvik.system.PathClassLoader
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.util.Collections
import java.util.Enumeration

/**
 * Parent-last loader for extension code. It asks, in order: the system loader, the extension's own dex files, then
 * [parent]. Extensions ship their own copies of libraries (Kotlin, OkHttp) and must not see the app's versions.
 */
class ChildFirstPathClassLoader(
    dexPath: String,
    librarySearchPath: String?,
    parent: ClassLoader,
) : PathClassLoader(dexPath, librarySearchPath, parent) {
    private val systemClassLoader: ClassLoader? = getSystemClassLoader()

    override fun loadClass(
        name: String?,
        resolve: Boolean,
    ): Class<*> {
        val loaded = findLoadedClass(name) ?: loadFromSystem(name) ?: loadFromChildOrParent(name, resolve)

        if (resolve) {
            resolveClass(loaded)
        }

        return loaded
    }

    override fun getResource(name: String?): URL? =
        systemClassLoader?.getResource(name) ?: findResource(name) ?: super.getResource(name)

    override fun getResources(name: String?): Enumeration<URL> {
        val urls =
            buildList {
                systemClassLoader?.getResources(name)?.let { addAll(Collections.list(it)) }
                findResources(name)?.let { addAll(Collections.list(it)) }
                parent?.getResources(name)?.let { addAll(Collections.list(it)) }
            }

        return Collections.enumeration(urls)
    }

    override fun getResourceAsStream(name: String?): InputStream? =
        try {
            getResource(name)?.openStream()
        } catch (_: IOException) {
            null
        }

    private fun loadFromSystem(name: String?): Class<*>? =
        try {
            systemClassLoader?.loadClass(name)
        } catch (_: ClassNotFoundException) {
            null
        }

    private fun loadFromChildOrParent(
        name: String?,
        resolve: Boolean,
    ): Class<*> =
        try {
            findClass(name)
        } catch (_: ClassNotFoundException) {
            super.loadClass(name, resolve)
        }
}
