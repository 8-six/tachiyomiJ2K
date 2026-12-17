package eu.kanade.tachiyomi.source.local

import java.util.zip.ZipInputStream

/**
 * The bytes of the first entry named [fileName], in any folder, of a ZIP read front to back. A ZIP in a picked
 * folder is then not copied to disk just to read its metadata while listing chapters.
 */
internal fun LocalFile.readZipEntry(fileName: String): ByteArray? =
    openStream()?.use { input ->
        orNullOnBadFile {
            ZipInputStream(input, Charsets.ISO_8859_1).use { zip ->
                val isFound =
                    generateSequence { zip.nextEntry }.take(LocalLimits.ARCHIVE_ENTRIES).any { entry ->
                        !entry.isDirectory &&
                            entry.name
                                .substringAfterLast('/')
                                .substringAfterLast('\\')
                                .equals(fileName, ignoreCase = true)
                    }

                if (isFound) zip.readAtMost(LocalLimits.METADATA_BYTES) else null
            }
        }
    }
