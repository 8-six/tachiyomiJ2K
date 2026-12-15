package eu.kanade.tachiyomi.extension.novel

import java.util.Locale

/** LNReader names languages natively; the app uses ISO 639-1 codes like the extensions. */
object NovelPluginLanguages {
    private val codes =
        mapOf(
            "العربية" to "ar",
            "বাংলা" to "bn",
            "中文" to "zh",
            "汉语" to "zh",
            "漢語" to "zh",
            "english" to "en",
            "français" to "fr",
            "bahasa indonesia" to "id",
            "日本語" to "ja",
            "한국어" to "ko",
            "조선말" to "ko",
            "polski" to "pl",
            "português" to "pt-BR",
            "русский" to "ru",
            "español" to "es",
            "ไทย" to "th",
            "türkçe" to "tr",
            "українська" to "uk",
            "tiếng việt" to "vi",
            "deutsch" to "de",
            "italiano" to "it",
            "filipino" to "fil",
            "multi" to "all",
        )

    private val bidiMarks = Regex("""[\u200E\u200F\u202A-\u202E]""")

    fun isoCode(nativeName: String): String {
        // Names may carry bidi marks or list variants.
        val clean = nativeName.replace(bidiMarks, "").trim().lowercase(Locale.ROOT)
        val direct = codes[clean]
        val fromList = clean.split(',').map(String::trim).firstNotNullOfOrNull(codes::get)

        return direct ?: fromList ?: localeLanguage(clean)
    }

    private fun localeLanguage(clean: String): String =
        Locale
            .getAvailableLocales()
            .firstOrNull { locale -> locale.getDisplayLanguage(locale).equals(clean, ignoreCase = true) }
            ?.language
            ?: "other"
}
