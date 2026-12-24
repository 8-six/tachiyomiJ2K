package eu.kanade.tachiyomi.core.track

import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

/** `URLDecoder.decode` and `URLEncoder.encode` with a Charset came with Android 13; the app runs from Android 10. */
class AndroidApiLevelTest {
    @Test
    fun `no tracker calls an address coder that Android 10 to 12 lack`() {
        val root =
            File(
                OAuthRedirect::class.java.protectionDomain.codeSource.location
                    .toURI(),
            )

        val offenders =
            root
                .walkTopDown()
                .filter { file -> file.extension == "class" }
                .filter { file -> hasCharsetCoder(file.readBytes().toString(Charsets.ISO_8859_1)) }
                .map { file -> file.name }
                .toList()

        assertEquals(emptyList<String>(), offenders)
    }

    private fun hasCharsetCoder(constants: String): Boolean {
        val withCharset = "(Ljava/lang/String;Ljava/nio/charset/Charset;)Ljava/lang/String;"
        val coders = listOf("java/net/URLDecoder", "java/net/URLEncoder")

        return withCharset in constants && coders.any { coder -> coder in constants }
    }
}
