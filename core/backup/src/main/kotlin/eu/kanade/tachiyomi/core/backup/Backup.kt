@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.schema.ProtoBufSchemaGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Backup {
    const val FORMAT = "tachibk"
    const val VERSION = 1

    val schema: String by lazy {
        ProtoBufSchemaGenerator.generateSchemaText(LegacyBackup.serializer().descriptor)
    }

    private const val APPLICATION_ID_PATTERN =
        """(?:eu\.kanade\.tachiyomi(?:\.(?:debug|nightly))?|tachiyomi)?"""

    val filenameRegex =
        Regex(
            """^${APPLICATION_ID_PATTERN}_\d{4}-\d{2}-\d{2}_\d{2}-\d{2}\.(?:tachibk|proto\.gz)$""",
        )

    fun getBackupFilename(
        applicationId: String = "eu.kanade.tachiyomi",
        date: Date = Date(),
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(date)

        return "${applicationId}_$stamp.$FORMAT"
    }
}
