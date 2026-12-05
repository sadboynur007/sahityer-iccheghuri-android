package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontWeight
import com.example.R

/**
 * Primary App-Wide Hind Siliguri FontFamily with all 4 verified weights:
 * - Regular (400)
 * - Medium (500)
 * - SemiBold (600)
 * - Bold (700)
 *
 * Bundled 100% locally in app/src/main/res/font/ (SIL Open Font License 1.1).
 * Contains full Unicode Bengali (U+0980..U+09FF) and matched Latin (U+0020..U+00FF) glyphs.
 */
val HindSiliguriFontFamily: FontFamily by lazy {
    FontFamily(
        Font(
            resId = R.font.hind_siliguri_regular,
            weight = FontWeight.Normal,
            loadingStrategy = FontLoadingStrategy.OptionalLocal
        ),
        Font(
            resId = R.font.hind_siliguri_medium,
            weight = FontWeight.Medium,
            loadingStrategy = FontLoadingStrategy.OptionalLocal
        ),
        Font(
            resId = R.font.hind_siliguri_semibold,
            weight = FontWeight.SemiBold,
            loadingStrategy = FontLoadingStrategy.OptionalLocal
        ),
        Font(
            resId = R.font.hind_siliguri_bold,
            weight = FontWeight.Bold,
            loadingStrategy = FontLoadingStrategy.OptionalLocal
        )
    )
}

/**
 * Centralized Bengali FontFamily alias used across the entire application.
 */
val AppBengaliFontFamily: FontFamily
    get() = HindSiliguriFontFamily

/**
 * Checks whether [text] contains any Bengali Unicode characters (U+0980..U+09FF).
 */
fun containsBengaliCharacters(text: CharSequence?): Boolean {
    if (text.isNullOrEmpty()) return false
    for (i in 0 until text.length) {
        val code = text[i].code
        if (code in 0x0980..0x09FF) return true
    }
    return false
}

/**
 * Resolves the appropriate [FontFamily] for [text]: uses [bengaliFontFamily] whenever
 * Bengali script is present (or by default for unified app-wide typography), while
 * preserving explicit monospace styles when needed.
 */
fun resolveTextFontFamily(
    text: CharSequence?,
    bengaliFontFamily: FontFamily = AppBengaliFontFamily,
    latinFallbackFontFamily: FontFamily = bengaliFontFamily
): FontFamily {
    return if (containsBengaliCharacters(text)) bengaliFontFamily else latinFallbackFontFamily
}

/**
 * Centralized Bengali Font System for "সাহিত্যের ইচ্ছেঘুড়ি"
 * Bundles verified open-licensed fonts directly in app resources (res/font/).
 */
enum class BengaliFont(
    val id: String,
    val displayName: String,
    val fontCategory: String,
    val fontResId: Int,
    val boldFontResId: Int = fontResId
) {
    HIND_SILIGURI(
        id = "hind_siliguri",
        displayName = "হিন্দ শিলিগুড়ি (Hind Siliguri)",
        fontCategory = "প্রিমিয়াম স্ট্যান্ডার্ড",
        fontResId = R.font.hind_siliguri,
        boldFontResId = R.font.hind_siliguri_bold
    ),
    NOTO_SERIF(
        id = "noto_serif",
        displayName = "নোটো সেরিফ (Noto Serif)",
        fontCategory = "সেরিফ",
        fontResId = R.font.noto_serif_bengali
    ),
    NOTO_SANS(
        id = "noto_sans",
        displayName = "নোটো সান্স (Noto Sans)",
        fontCategory = "মডার্ন সান্স",
        fontResId = R.font.noto_sans_bengali
    ),
    TIRO_BANGLA(
        id = "tiro_bangla",
        displayName = "তিরো বাংলা (Tiro Bangla)",
        fontCategory = "ক্ল্যাসিক সাহিত্য",
        fontResId = R.font.tiro_bangla
    ),
    ANEK_BANGLA(
        id = "anek_bangla",
        displayName = "অনেক বাংলা (Anek Bangla)",
        fontCategory = "সমসাময়িক",
        fontResId = R.font.anek_bangla
    );

    private val cachedFontFamily: FontFamily by lazy {
        if (this == HIND_SILIGURI) {
            HindSiliguriFontFamily
        } else {
            FontFamily(
                Font(
                    resId = fontResId,
                    weight = FontWeight.Normal,
                    loadingStrategy = FontLoadingStrategy.OptionalLocal
                ),
                Font(
                    resId = fontResId,
                    weight = FontWeight.Medium,
                    loadingStrategy = FontLoadingStrategy.OptionalLocal
                ),
                Font(
                    resId = boldFontResId,
                    weight = FontWeight.SemiBold,
                    loadingStrategy = FontLoadingStrategy.OptionalLocal
                ),
                Font(
                    resId = boldFontResId,
                    weight = FontWeight.Bold,
                    loadingStrategy = FontLoadingStrategy.OptionalLocal
                )
            )
        }
    }

    fun asFontFamily(): FontFamily = cachedFontFamily

    companion object {
        val DEFAULT = HIND_SILIGURI

        fun fromId(id: String?): BengaliFont {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
        }
    }
}

val LocalBengaliFont = compositionLocalOf { BengaliFont.DEFAULT }
