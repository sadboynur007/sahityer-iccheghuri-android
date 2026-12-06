package com.example.data.model

import java.net.URI

/**
 * ইচ্ছেঘুড়ি শেয়ার স্টুডিও — Data Models, 6 Distinct Templates, Color Themes & Link Configuration
 */
enum class PosterTemplateType(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val categoryHint: String,
    val badgeEmoji: String,
    val defaultBgStartHex: Long,
    val defaultBgEndHex: Long,
    val defaultAccentHex: Long,
    val defaultTextHex: Long,
    val defaultCardFillHex: Long
) {
    POETRY(
        id = "template_1_poetry",
        titleBn = "টেমপ্লেট ১ — বাংলা কবিতা",
        subtitleBn = "ধ্রুপদী সোনালি ফ্রেম, পদ্ম-অলংকরণ ও কাব্যিক বিন্যাস",
        categoryHint = "কবিতা",
        badgeEmoji = "🪶",
        defaultBgStartHex = 0xFF1F1124,
        defaultBgEndHex = 0xFF3A1628,
        defaultAccentHex = 0xFFEAB308,
        defaultTextHex = 0xFFFFFBEB,
        defaultCardFillHex = 0xFF2B142C
    ),
    RHYME(
        id = "template_2_rhyme",
        titleBn = "টেমপ্লেট ২ — ছড়া",
        subtitleBn = "রঙিন, প্রাণবন্ত ও আনন্দময় ঘুড়ি-তারা অলংকরণ",
        categoryHint = "ছড়া",
        badgeEmoji = "🪁",
        defaultBgStartHex = 0xFF0F3D3E,
        defaultBgEndHex = 0xFF1B5E20,
        defaultAccentHex = 0xFFFFB300,
        defaultTextHex = 0xFFFFFFFF,
        defaultCardFillHex = 0xFF144D4A
    ),
    SHORT_STORY(
        id = "template_3_short_story",
        titleBn = "টেমপ্লেট ৩ — ছোট গল্প",
        subtitleBn = "বইয়ের পাতার পাণ্ডুলিপি ধাঁচ, মার্জিন ও অধ্যায় হেডার",
        categoryHint = "গল্প",
        badgeEmoji = "📖",
        defaultBgStartHex = 0xFFFBF5E6,
        defaultBgEndHex = 0xFFF3E5C8,
        defaultAccentHex = 0xFF8B1E1E,
        defaultTextHex = 0xFF231815,
        defaultCardFillHex = 0xFFFFFBF2
    ),
    INSPIRATIONAL_QUOTE(
        id = "template_4_quote",
        titleBn = "টেমপ্লেট ৪ — অনুপ্রেরণামূলক উক্তি",
        subtitleBn = "বড় উদ্ধৃতি চিহ্ন, আধুনিক মিনিমালিস্ট কার্ড ও বোল্ড ফোকাস",
        categoryHint = "উক্তি",
        badgeEmoji = "✨",
        defaultBgStartHex = 0xFF0B132B,
        defaultBgEndHex = 0xFF1C2541,
        defaultAccentHex = 0xFF38BDF8,
        defaultTextHex = 0xFFF8FAFC,
        defaultCardFillHex = 0xFF141E38
    ),
    ROMANTIC_LITERATURE(
        id = "template_5_romantic",
        titleBn = "টেমপ্লেট ৫ — রোমান্টিক সাহিত্য",
        subtitleBn = "নরম গোলাপি-সোনালি আভা, নান্দনিক আর্চ বর্ডার ও পুষ্প মোটিফ",
        categoryHint = "রোমান্টিক",
        badgeEmoji = "🌹",
        defaultBgStartHex = 0xFF2D132C,
        defaultBgEndHex = 0xFF511845,
        defaultAccentHex = 0xFFF472B6,
        defaultTextHex = 0xFFFDF2F8,
        defaultCardFillHex = 0xFF3D173A
    ),
    NATURE_AND_IMAGINATION(
        id = "template_6_nature",
        titleBn = "টেমপ্লেট ৬ — প্রকৃতি ও কল্পনা",
        subtitleBn = "নীল আকাশ, সাদা মেঘ, খোলা বই ও উড়ন্ত ইচ্ছেঘুড়ির দৃশ্যপট",
        categoryHint = "প্রকৃতি ও কল্পনা",
        badgeEmoji = "☁️",
        defaultBgStartHex = 0xFF0C2D48,
        defaultBgEndHex = 0xFF145DA0,
        defaultAccentHex = 0xFFFDE047,
        defaultTextHex = 0xFFF0F9FF,
        defaultCardFillHex = 0xFF103F66
    );

    companion object {
        fun fromId(id: String): PosterTemplateType {
            return entries.firstOrNull { it.id == id } ?: POETRY
        }
    }
}

enum class PosterTextAlignment(val id: String, val labelBn: String) {
    LEFT("left", "বাম"),
    CENTER("center", "মাঝখানে"),
    RIGHT("right", "ডান")
}

data class PosterColorPreset(
    val id: String,
    val nameBn: String,
    val bgStartHex: Long,
    val bgEndHex: Long,
    val cardFillHex: Long,
    val accentHex: Long,
    val textHex: Long
) {
    companion object {
        val PRESETS = listOf(
            PosterColorPreset(
                id = "template_default",
                nameBn = "টেমপ্লেট ডিফল্ট",
                bgStartHex = 0L,
                bgEndHex = 0L,
                cardFillHex = 0L,
                accentHex = 0L,
                textHex = 0L
            ),
            PosterColorPreset(
                id = "royal_crimson",
                nameBn = "রাজকীয় মেরুন ও স্বর্ণ",
                bgStartHex = 0xFF2A0810,
                bgEndHex = 0xFF4A0E1C,
                cardFillHex = 0xFF380B16,
                accentHex = 0xFFFBBF24,
                textHex = 0xFFFFFBEB
            ),
            PosterColorPreset(
                id = "classic_parchment",
                nameBn = "ধ্রুপদী কাগজের পাতা",
                bgStartHex = 0xFFFDF8EC,
                bgEndHex = 0xFFF2E4C6,
                cardFillHex = 0xFFFFFDF8,
                accentHex = 0xFF820C0C,
                textHex = 0xFF1F1610
            ),
            PosterColorPreset(
                id = "midnight_ocean",
                nameBn = "নীল আকাশ ও জ্যোৎস্না",
                bgStartHex = 0xFF0A192F,
                bgEndHex = 0xFF112240,
                cardFillHex = 0xFF152A4A,
                accentHex = 0xFF64FFDA,
                textHex = 0xFFE6F1FF
            ),
            PosterColorPreset(
                id = "emerald_forest",
                nameBn = "সবুজ বনানী",
                bgStartHex = 0xFF062925,
                bgEndHex = 0xFF044A42,
                cardFillHex = 0xFF093833,
                accentHex = 0xFFFCD34D,
                textHex = 0xFFECFDF5
            ),
            PosterColorPreset(
                id = "sunset_rose",
                nameBn = "গোধূলি ও গোলাপ",
                bgStartHex = 0xFF3B0D2C,
                bgEndHex = 0xFF6D1B4B,
                cardFillHex = 0xFF4F1339,
                accentHex = 0xFFF9A8D4,
                textHex = 0xFFFFF1F2
            )
        )
    }
}

data class PosterDesignState(
    val template: PosterTemplateType = PosterTemplateType.POETRY,
    val title: String = "",
    val bodyText: String = "",
    val authorName: String = "",
    val categoryLabel: String = "কবিতা",
    val sourceWritingId: String? = null,
    val isLockedOriginalAuthor: Boolean = false,
    val colorPresetId: String = "template_default",
    val textAlignment: PosterTextAlignment = PosterTextAlignment.CENTER,
    val fontScale: Float = 1.0f, // 0.80f to 1.30f
    val showSubtitleBranding: Boolean = true,
    val showAppLogo: Boolean = true
) {
    fun resolvedBgStartHex(): Long {
        val preset = PosterColorPreset.PRESETS.firstOrNull { it.id == colorPresetId }
        return if (preset == null || preset.id == "template_default") template.defaultBgStartHex else preset.bgStartHex
    }

    fun resolvedBgEndHex(): Long {
        val preset = PosterColorPreset.PRESETS.firstOrNull { it.id == colorPresetId }
        return if (preset == null || preset.id == "template_default") template.defaultBgEndHex else preset.bgEndHex
    }

    fun resolvedCardFillHex(): Long {
        val preset = PosterColorPreset.PRESETS.firstOrNull { it.id == colorPresetId }
        return if (preset == null || preset.id == "template_default") template.defaultCardFillHex else preset.cardFillHex
    }

    fun resolvedAccentHex(): Long {
        val preset = PosterColorPreset.PRESETS.firstOrNull { it.id == colorPresetId }
        return if (preset == null || preset.id == "template_default") template.defaultAccentHex else preset.accentHex
    }

    fun resolvedTextHex(): Long {
        val preset = PosterColorPreset.PRESETS.firstOrNull { it.id == colorPresetId }
        return if (preset == null || preset.id == "template_default") template.defaultTextHex else preset.textHex
    }
}

data class ShareStudioLinkConfig(
    val activePlayStoreLink: String = DEFAULT_PLAY_STORE_LINK,
    val testingLink: String = DEFAULT_PLAY_STORE_LINK,
    val publicPlayStoreLink: String = DEFAULT_PLAY_STORE_LINK,
    val useTestingLink: Boolean = false,
    val updatedByAdminEmail: String = "",
    val updatedAt: Long = 0L
) {
    fun resolvedShareLink(): String {
        val candidate = if (useTestingLink) testingLink.trim() else publicPlayStoreLink.trim()
        return if (isValidShareUrl(candidate)) {
            candidate
        } else if (isValidShareUrl(activePlayStoreLink.trim())) {
            activePlayStoreLink.trim()
        } else {
            DEFAULT_PLAY_STORE_LINK
        }
    }

    fun toMap(): Map<String, Any> = mapOf(
        "activePlayStoreLink" to resolvedShareLink(),
        "testingLink" to testingLink.trim(),
        "publicPlayStoreLink" to publicPlayStoreLink.trim(),
        "useTestingLink" to useTestingLink,
        "updatedByAdminEmail" to updatedByAdminEmail,
        "updatedAt" to updatedAt
    )

    companion object {
        const val DEFAULT_PLAY_STORE_LINK = "https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"
        const val BRANDING_TITLE_BN = "সাহিত্যের ইচ্ছেঘুড়ি"
        const val BRANDING_SUBTITLE_BN = "বাংলা সাহিত্যের সঙ্গে থাকুন"
        const val STUDIO_TITLE_BN = "ইচ্ছেঘুড়ি শেয়ার স্টুডিও"
        const val STUDIO_SUBTITLE_BN = "তোমার লেখাকে সাজাও, সবার সঙ্গে ভাগ করে নাও।"

        fun isValidShareUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || trimmed.contains(" ") || trimmed.contains("\n")) return false
            if (!trimmed.startsWith("https://", ignoreCase = true)) return false
            return try {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase() ?: return false
                val host = uri.host?.lowercase() ?: return false
                scheme == "https" && host.contains(".") && host.length >= 4 && !host.startsWith(".") && !host.endsWith(".")
            } catch (e: Exception) {
                false
            }
        }

        fun validateUrlWithMessage(rawUrl: String): Pair<Boolean, String?> {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) {
                return false to "লিঙ্ক ফাঁকা রাখা যাবে না। অনুগ্রহ করে একটি বৈধ https:// লিঙ্ক দিন।"
            }
            if (trimmed.contains(" ") || trimmed.contains("\n")) {
                return false to "লিঙ্কের ভেতরে কোনো ফাঁকা স্থান (Space) বা লাইন ব্রেক থাকা যাবে না।"
            }
            if (!trimmed.startsWith("https://", ignoreCase = true)) {
                return false to "নিরাপত্তার স্বার্থে শুধুমাত্র https:// দিয়ে শুরু হওয়া বৈধ লিঙ্ক গ্রহণযোগ্য।"
            }
            if (!isValidShareUrl(trimmed)) {
                return false to "লিঙ্কটির ফরম্যাট সঠিক নয়। অনুগ্রহ করে সঠিক Play Store বা Testing URL দিন।"
            }
            return true to null
        }

        fun buildShareCaption(authorName: String, playStoreLink: String): String {
            val cleanAuthor = authorName.trim().ifBlank { "অজ্ঞাত লেখক" }
            val safeLink = if (isValidShareUrl(playStoreLink)) playStoreLink.trim() else DEFAULT_PLAY_STORE_LINK
            return "আমার সাহিত্যিক পোস্টারটি দেখো।\n\nলেখক: $cleanAuthor\n\n$BRANDING_TITLE_BN\n$safeLink"
        }

        fun fromMap(map: Map<String, Any>?): ShareStudioLinkConfig {
            if (map == null) return ShareStudioLinkConfig()
            val testing = (map["testingLink"] as? String)?.trim()?.takeIf { isValidShareUrl(it) } ?: DEFAULT_PLAY_STORE_LINK
            val pub = (map["publicPlayStoreLink"] as? String)?.trim()?.takeIf { isValidShareUrl(it) } ?: DEFAULT_PLAY_STORE_LINK
            val useTesting = (map["useTestingLink"] as? Boolean) ?: false
            val active = (map["activePlayStoreLink"] as? String)?.trim()?.takeIf { isValidShareUrl(it) }
                ?: if (useTesting) testing else pub
            val byEmail = (map["updatedByAdminEmail"] as? String) ?: ""
            val updated = (map["updatedAt"] as? Number)?.toLong() ?: 0L
            return ShareStudioLinkConfig(
                activePlayStoreLink = active,
                testingLink = testing,
                publicPlayStoreLink = pub,
                useTestingLink = useTesting,
                updatedByAdminEmail = byEmail,
                updatedAt = updated
            )
        }
    }
}
