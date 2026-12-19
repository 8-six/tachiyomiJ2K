package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import eu.kanade.tachiyomi.feature.library.R
import java.util.Locale

// The flag pictures J2K ships, by language tag with the dash as an underscore.
private val Flags: Map<String, Int> =
    mapOf(
        "ar" to R.drawable.ic_flag_ar,
        "bg" to R.drawable.ic_flag_bg,
        "bn" to R.drawable.ic_flag_bn,
        "br" to R.drawable.ic_flag_br,
        "ca" to R.drawable.ic_flag_ca,
        "cn" to R.drawable.ic_flag_cn,
        "cs" to R.drawable.ic_flag_cs,
        "da" to R.drawable.ic_flag_da,
        "de" to R.drawable.ic_flag_de,
        "el" to R.drawable.ic_flag_el,
        "en" to R.drawable.ic_flag_en,
        "es" to R.drawable.ic_flag_es,
        "fa" to R.drawable.ic_flag_fa,
        "fi" to R.drawable.ic_flag_fi,
        "fil" to R.drawable.ic_flag_fil,
        "fr" to R.drawable.ic_flag_fr,
        "he" to R.drawable.ic_flag_he,
        "hi" to R.drawable.ic_flag_hi,
        "hk" to R.drawable.ic_flag_hk,
        "hu" to R.drawable.ic_flag_hu,
        "id" to R.drawable.ic_flag_id,
        "in" to R.drawable.ic_flag_in,
        "it" to R.drawable.ic_flag_it,
        "ja" to R.drawable.ic_flag_ja,
        "ko" to R.drawable.ic_flag_ko,
        "korea" to R.drawable.ic_flag_korea,
        "kr" to R.drawable.ic_flag_kr,
        "lt" to R.drawable.ic_flag_lt,
        "mm" to R.drawable.ic_flag_mm,
        "mn" to R.drawable.ic_flag_mn,
        "ms" to R.drawable.ic_flag_ms,
        "my" to R.drawable.ic_flag_my,
        "ne" to R.drawable.ic_flag_ne,
        "nl" to R.drawable.ic_flag_nl,
        "nn" to R.drawable.ic_flag_nn,
        "pl" to R.drawable.ic_flag_pl,
        "pt" to R.drawable.ic_flag_pt,
        "ro" to R.drawable.ic_flag_ro,
        "ru" to R.drawable.ic_flag_ru,
        "sv" to R.drawable.ic_flag_sv,
        "th" to R.drawable.ic_flag_th,
        "tr" to R.drawable.ic_flag_tr,
        "uk" to R.drawable.ic_flag_uk,
        "vi" to R.drawable.ic_flag_vi,
        "zh" to R.drawable.ic_flag_zh,
    )

/**
 * The flag picture for a source language tag such as `en` or `pt-BR`, found as J2K finds it: the
 * whole tag first, then its language. Null when there is no picture, as for `all`, so no flag shows.
 */
@DrawableRes
internal fun languageFlagRes(tag: String): Int? {
    val key = tag.replace(oldChar = '-', newChar = '_').lowercase(Locale.ROOT)

    return Flags[key] ?: Flags[key.substringBefore('_')]
}
