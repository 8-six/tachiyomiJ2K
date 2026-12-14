package eu.kanade.tachiyomi.core.data

import java.io.IOException
import java.io.UncheckedIOException
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Base64

class FileKeyValueStorage(
    private val file: Path,
) : KeyValueStorage {
    private val values: MutableMap<String, String> = load()

    override fun getString(key: String): String? = values[key]

    override fun putString(
        key: String,
        value: String,
    ) {
        values[key] = value
        persist()
    }

    override fun remove(key: String) {
        if (values.remove(key) != null) persist()
    }

    private fun load(): MutableMap<String, String> {
        val loaded = linkedMapOf<String, String>()

        if (!Files.exists(file)) return loaded

        try {
            Files.readAllLines(file, StandardCharsets.UTF_8).forEach { line ->
                parseLine(line)?.let { (key, value) -> loaded[key] = value }
            }
        } catch (error: IOException) {
            throw UncheckedIOException("Failed to read key-value file $file", error)
        }

        return loaded
    }

    private fun parseLine(line: String): Pair<String, String>? {
        val separator = line.indexOf('=')

        if (separator <= 0) return null

        val key = decode(line.substring(startIndex = 0, endIndex = separator))
        val value = decode(line.substring(startIndex = separator + 1))

        return key to value
    }

    private fun persist() {
        val body =
            values.entries.joinToString("\n") { (key, value) ->
                "${encode(key)}=${encode(value)}"
            }

        val content = if (body.isEmpty()) "" else "$body\n"
        val target = file.toAbsolutePath()
        val directory = target.parent

        try {
            if (directory != null) Files.createDirectories(directory)

            val temp = Files.createTempFile(directory, target.fileName.toString(), ".tmp")

            Files.writeString(temp, content, StandardCharsets.UTF_8)
            moveReplacing(source = temp, target = target)
        } catch (error: IOException) {
            throw UncheckedIOException("Failed to write key-value file $file", error)
        }
    }

    private fun moveReplacing(
        source: Path,
        target: Path,
    ) {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decode(value: String): String = String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
}
