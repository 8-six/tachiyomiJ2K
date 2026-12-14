package eu.kanade.tachiyomi.extension

import java.security.MessageDigest
import java.util.Locale

object ExtensionSignatures {
    fun sha256(certificate: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(certificate)
            .joinToString(separator = "") { byte -> String.format(Locale.ROOT, "%02x", byte) }
}
