package com.example.data.model

import android.graphics.Color
import android.graphics.Typeface
import com.example.ui.theme.BengaliFont
import org.json.JSONObject

enum class WatermarkPosition(val id: String, val titleBn: String) {
    DIAGONAL_CENTER("diagonal_center", "তির্যক মাঝখানে (Diagonal Center)"),
    CENTER("center", "সোজা মাঝখানে (Center)"),
    TOP_HEADER("top_header", "উপরে হেডার (Top Header)"),
    BOTTOM_FOOTER("bottom_footer", "নিচে ফুটার (Bottom Footer)"),
    BOTTOM_RIGHT("bottom_right", "নিচে ডান কোণে (Bottom Right)"),
    TOP_RIGHT("top_right", "উপরে ডান কোণে (Top Right)"),
    TILED_REPEAT("tiled_repeat", "জলছাপ গ্রিড (Tiled Pattern)");

    companion object {
        fun fromId(id: String?): WatermarkPosition {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: DIAGONAL_CENTER
        }
    }
}

enum class PremiumWatermarkPolicy(val id: String, val titleBn: String, val descriptionBn: String) {
    NO_WATERMARK(
        "no_watermark",
        "প্রিমিয়াম: সম্পূর্ণ ওয়াটারমার্ক-মুক্ত (Clean PDF)",
        "সক্রিয় প্রিমিয়াম ও আজীবন সদস্যদের তৈরি PDF-এ কোনো জলছাপ থাকবে না।"
    ),
    SUBTLE_BRANDING(
        "subtle_branding",
        "প্রিমিয়াম: হালকা ফুটার ব্র্যান্ডিং (Subtle Footer)",
        "প্রিমিয়াম সদস্যদের PDF-এর নিচে কেবল ছোট ও হালকা ব্র্যান্ডিং লাইন থাকবে।"
    ),
    SAME_AS_FREE(
        "same_as_free",
        "প্রিমিয়াম: ফ্রি সদস্যদের মতোই (Same as Free)",
        "ফ্রি এবং প্রিমিয়াম উভয় সদস্যের PDF-এই নির্ধারিত ওয়াটারমার্ক প্রদর্শিত হবে।"
    );

    companion object {
        fun fromId(id: String?): PremiumWatermarkPolicy {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: NO_WATERMARK
        }
    }
}

enum class WatermarkFontStyle(val id: String, val titleBn: String, val androidTypefaceStyle: Int) {
    NORMAL("normal", "সাধারণ (Normal)", Typeface.NORMAL),
    BOLD("bold", "গাঢ় (Bold)", Typeface.BOLD),
    ITALIC("italic", "বাঁকা (Italic)", Typeface.ITALIC),
    BOLD_ITALIC("bold_italic", "গাঢ় ও বাঁকা (Bold Italic)", Typeface.BOLD_ITALIC);

    companion object {
        fun fromId(id: String?): WatermarkFontStyle {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: BOLD
        }
    }
}

enum class CoverAspectRatio(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val widthRatio: Float,
    val heightRatio: Float
) {
    RATIO_9_16(
        id = "9:16",
        titleBn = "৯:১৬ পোর্ট্রেট কভার (Full Portrait)",
        subtitleBn = "সম্পূর্ণ A5 পৃষ্ঠা জুড়ে প্রচ্ছদ ছবি ও নিচে শিরোনাম কার্ড",
        widthRatio = 9f,
        heightRatio = 16f
    ),
    RATIO_16_9(
        id = "16:9",
        titleBn = "১৬:৯ ল্যান্ডস্কেপ ব্যানার (Banner Cover)",
        subtitleBn = "A5 পৃষ্ঠার উপরের অংশে ১৬:৯ ব্যানার ছবি এবং নিচে অলংকৃত নামফলক",
        widthRatio = 16f,
        heightRatio = 9f
    );

    val aspectFloat: Float
        get() = widthRatio / heightRatio

    companion object {
        fun fromId(id: String?): CoverAspectRatio {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: RATIO_9_16
        }
    }
}

enum class PdfPageSection {
    COVER,
    TITLE,
    DEDICATION,
    PREFACE,
    TOC,
    BODY
}

data class EffectiveWatermarkRenderConfig(
    val primaryText: String,
    val secondaryText: String,
    val fontId: String,
    val fontStyle: WatermarkFontStyle,
    val fontSizePt: Int,
    val colorInt: Int,
    val colorHex: String,
    val opacity: Float,
    val position: WatermarkPosition,
    val rotationDegrees: Float,
    val isMandatoryFreeEnforcement: Boolean
)

data class PdfWatermarkSettings(
    val isEnabled: Boolean = true,
    val premiumPolicy: PremiumWatermarkPolicy = PremiumWatermarkPolicy.NO_WATERMARK,
    val primaryText: String = DEFAULT_PRIMARY_TEXT,
    val secondaryText: String = DEFAULT_SECONDARY_TEXT,
    val fontId: String = BengaliFont.NOTO_SERIF.id,
    val fontStyle: WatermarkFontStyle = WatermarkFontStyle.BOLD,
    val fontSizePt: Int = 22,
    val colorHex: String = DEFAULT_COLOR_HEX,
    val opacity: Float = 0.14f,
    val position: WatermarkPosition = WatermarkPosition.DIAGONAL_CENTER,
    val rotationDegrees: Float = -32f,
    val showOnCoverPage: Boolean = false,
    val showOnTocPage: Boolean = true,
    val showOnBodyPages: Boolean = true,
    val showPageBorder: Boolean = true,
    val updatedAt: Long = 0L,
    val updatedByEmail: String = ""
) {
    fun sanitized(): PdfWatermarkSettings {
        val cleanPrimary = primaryText.trim().take(80).ifBlank { DEFAULT_PRIMARY_TEXT }
        val cleanSecondary = secondaryText.trim().take(110)
        val validFont = BengaliFont.fromId(fontId).id
        val clampedSize = fontSizePt.coerceIn(MIN_FONT_SIZE_PT, MAX_FONT_SIZE_PT)
        val validColorHex = normalizeHexColor(colorHex)
        val clampedOpacity = if (opacity.isNaN()) 0.14f else opacity.coerceIn(MIN_OPACITY, MAX_OPACITY)
        val clampedRotation = if (rotationDegrees.isNaN()) -32f else rotationDegrees.coerceIn(MIN_ROTATION_DEG, MAX_ROTATION_DEG)
        return copy(
            primaryText = cleanPrimary,
            secondaryText = cleanSecondary,
            fontId = validFont,
            fontSizePt = clampedSize,
            colorHex = validColorHex,
            opacity = clampedOpacity,
            rotationDegrees = clampedRotation
        )
    }

    fun resolvePrimaryText(authorName: String, bookTitle: String): String {
        val safeAuthor = authorName.trim().ifBlank { "অজ্ঞাত লেখক" }
        val safeBook = bookTitle.trim().ifBlank { "সাহিত্য সংকলন" }
        val base = primaryText.trim().ifBlank { DEFAULT_PRIMARY_TEXT }
        return base
            .replace("{author}", safeAuthor, ignoreCase = true)
            .replace("{book}", safeBook, ignoreCase = true)
            .trim()
            .ifBlank { DEFAULT_PRIMARY_TEXT }
    }

    fun resolveSecondaryText(authorName: String, bookTitle: String): String {
        val safeAuthor = authorName.trim().ifBlank { "অজ্ঞাত লেখক" }
        val safeBook = bookTitle.trim().ifBlank { "সাহিত্য সংকলন" }
        return secondaryText.trim()
            .replace("{author}", safeAuthor, ignoreCase = true)
            .replace("{book}", safeBook, ignoreCase = true)
            .trim()
    }

    fun parsedColorInt(): Int {
        val validHex = normalizeHexColor(colorHex)
        return try {
            Color.parseColor(validHex)
        } catch (_: Exception) {
            Color.parseColor(DEFAULT_COLOR_HEX)
        }
    }

    /**
     * Determines whether a watermark must be rendered on the given [section] and returns the exact
     * [EffectiveWatermarkRenderConfig] shared between the Admin Live Preview and final PDF Renderer.
     *
     * Policy rules:
     * 1. Free users ALWAYS receive a watermark (cannot be disabled via general admin toggle).
     *    Even if the admin unchecked all page scopes, Free users MUST have watermark on BODY pages.
     * 2. Paid Premium / Admin users follow [premiumPolicy] and [isEnabled].
     */
    fun resolveEffectiveConfigForPage(
        section: PdfPageSection,
        isPaidPremiumOrAdmin: Boolean,
        authorName: String,
        bookTitle: String
    ): EffectiveWatermarkRenderConfig? {
        val clean = sanitized()
        val pageScopeAllowed = when (section) {
            PdfPageSection.COVER -> clean.showOnCoverPage
            PdfPageSection.TOC -> clean.showOnTocPage
            PdfPageSection.TITLE,
            PdfPageSection.DEDICATION,
            PdfPageSection.PREFACE,
            PdfPageSection.BODY -> clean.showOnBodyPages || (!isPaidPremiumOrAdmin && section == PdfPageSection.BODY)
        }

        if (!isPaidPremiumOrAdmin) {
            // Mandatory Free-user watermark enforcement
            if (!pageScopeAllowed) return null
            return EffectiveWatermarkRenderConfig(
                primaryText = clean.resolvePrimaryText(authorName, bookTitle),
                secondaryText = clean.resolveSecondaryText(authorName, bookTitle),
                fontId = clean.fontId,
                fontStyle = clean.fontStyle,
                fontSizePt = clean.fontSizePt,
                colorInt = clean.parsedColorInt(),
                colorHex = clean.colorHex,
                opacity = clean.opacity,
                position = clean.position,
                rotationDegrees = clean.rotationDegrees,
                isMandatoryFreeEnforcement = true
            )
        }

        // Paid Premium or Admin user
        if (!clean.isEnabled) return null
        return when (clean.premiumPolicy) {
            PremiumWatermarkPolicy.NO_WATERMARK -> null
            PremiumWatermarkPolicy.SUBTLE_BRANDING -> {
                if (section == PdfPageSection.COVER) return null
                EffectiveWatermarkRenderConfig(
                    primaryText = clean.resolvePrimaryText(authorName, bookTitle),
                    secondaryText = clean.resolveSecondaryText(authorName, bookTitle),
                    fontId = clean.fontId,
                    fontStyle = WatermarkFontStyle.NORMAL,
                    fontSizePt = 11,
                    colorInt = clean.parsedColorInt(),
                    colorHex = clean.colorHex,
                    opacity = (clean.opacity * 0.65f).coerceIn(MIN_OPACITY, 0.16f),
                    position = WatermarkPosition.BOTTOM_FOOTER,
                    rotationDegrees = 0f,
                    isMandatoryFreeEnforcement = false
                )
            }
            PremiumWatermarkPolicy.SAME_AS_FREE -> {
                if (!pageScopeAllowed) return null
                EffectiveWatermarkRenderConfig(
                    primaryText = clean.resolvePrimaryText(authorName, bookTitle),
                    secondaryText = clean.resolveSecondaryText(authorName, bookTitle),
                    fontId = clean.fontId,
                    fontStyle = clean.fontStyle,
                    fontSizePt = clean.fontSizePt,
                    colorInt = clean.parsedColorInt(),
                    colorHex = clean.colorHex,
                    opacity = clean.opacity,
                    position = clean.position,
                    rotationDegrees = clean.rotationDegrees,
                    isMandatoryFreeEnforcement = false
                )
            }
        }
    }

    fun toJsonString(): String {
        val clean = sanitized()
        val obj = JSONObject()
        obj.put("isEnabled", clean.isEnabled)
        obj.put("premiumPolicy", clean.premiumPolicy.id)
        obj.put("primaryText", clean.primaryText)
        obj.put("secondaryText", clean.secondaryText)
        obj.put("fontId", clean.fontId)
        obj.put("fontStyle", clean.fontStyle.id)
        obj.put("fontSizePt", clean.fontSizePt)
        obj.put("colorHex", clean.colorHex)
        obj.put("opacity", clean.opacity.toDouble())
        obj.put("position", clean.position.id)
        obj.put("rotationDegrees", clean.rotationDegrees.toDouble())
        obj.put("showOnCoverPage", clean.showOnCoverPage)
        obj.put("showOnTocPage", clean.showOnTocPage)
        obj.put("showOnBodyPages", clean.showOnBodyPages)
        obj.put("showPageBorder", clean.showPageBorder)
        obj.put("updatedAt", clean.updatedAt)
        obj.put("updatedByEmail", clean.updatedByEmail)
        return obj.toString()
    }

    companion object {
        const val DEFAULT_PRIMARY_TEXT = "সাহিত্যের ইচ্ছেঘুড়ি"
        const val DEFAULT_SECONDARY_TEXT = "লেখক: {author} • বই: {book}"
        const val DEFAULT_COLOR_HEX = "#1B5E20"

        const val MIN_FONT_SIZE_PT = 10
        const val MAX_FONT_SIZE_PT = 42
        const val MIN_OPACITY = 0.05f
        const val MAX_OPACITY = 0.50f
        const val MIN_ROTATION_DEG = -60f
        const val MAX_ROTATION_DEG = 60f

        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        val COLOR_PRESETS: List<Pair<String, String>> = listOf(
            "#1B5E20" to "ইচ্ছেঘুড়ি সবুজ",
            "#37474F" to "ক্লাসিক স্লেট",
            "#5D4037" to "সাহিত্যিক বাদামী",
            "#1A237E" to "রাজকীয় নীল",
            "#880E4F" to "মেরুন",
            "#212121" to "কালচে ধূসর"
        )

        fun normalizeHexColor(rawHex: String?): String {
            if (rawHex.isNullOrBlank()) return DEFAULT_COLOR_HEX
            val trimmed = rawHex.trim().uppercase()
            val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
            return if (HEX_COLOR_REGEX.matches(withHash)) withHash else DEFAULT_COLOR_HEX
        }

        fun isValidHexColor(rawHex: String?): Boolean {
            if (rawHex.isNullOrBlank()) return false
            val trimmed = rawHex.trim()
            return HEX_COLOR_REGEX.matches(trimmed)
        }

        fun fromJsonString(json: String?): PdfWatermarkSettings {
            if (json.isNullOrBlank()) return PdfWatermarkSettings().sanitized()
            return try {
                val obj = JSONObject(json)
                PdfWatermarkSettings(
                    isEnabled = obj.optBoolean("isEnabled", true),
                    premiumPolicy = PremiumWatermarkPolicy.fromId(obj.optString("premiumPolicy", PremiumWatermarkPolicy.NO_WATERMARK.id)),
                    primaryText = obj.optString("primaryText", DEFAULT_PRIMARY_TEXT),
                    secondaryText = obj.optString("secondaryText", DEFAULT_SECONDARY_TEXT),
                    fontId = obj.optString("fontId", BengaliFont.NOTO_SERIF.id),
                    fontStyle = WatermarkFontStyle.fromId(obj.optString("fontStyle", WatermarkFontStyle.BOLD.id)),
                    fontSizePt = obj.optInt("fontSizePt", 22),
                    colorHex = obj.optString("colorHex", DEFAULT_COLOR_HEX),
                    opacity = obj.optDouble("opacity", 0.14).toFloat(),
                    position = WatermarkPosition.fromId(obj.optString("position", WatermarkPosition.DIAGONAL_CENTER.id)),
                    rotationDegrees = obj.optDouble("rotationDegrees", -32.0).toFloat(),
                    showOnCoverPage = obj.optBoolean("showOnCoverPage", false),
                    showOnTocPage = obj.optBoolean("showOnTocPage", true),
                    showOnBodyPages = obj.optBoolean("showOnBodyPages", true),
                    showPageBorder = obj.optBoolean("showPageBorder", true),
                    updatedAt = obj.optLong("updatedAt", 0L),
                    updatedByEmail = obj.optString("updatedByEmail", "")
                ).sanitized()
            } catch (_: Exception) {
                PdfWatermarkSettings().sanitized()
            }
        }
    }
}

data class PdfWatermarkPreset(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val applyTo: (PdfWatermarkSettings) -> PdfWatermarkSettings
) {
    companion object {
        val PRESETS: List<PdfWatermarkPreset> = listOf(
            PdfWatermarkPreset(
                id = "classic_diagonal",
                titleBn = "ক্লাসিক তির্যক জলছাপ",
                subtitleBn = "মাঝখানে -৩২° কোণে হালকা সবুজ জলছাপ",
                applyTo = { current ->
                    current.copy(
                        isEnabled = true,
                        position = WatermarkPosition.DIAGONAL_CENTER,
                        rotationDegrees = -32f,
                        fontSizePt = 22,
                        opacity = 0.14f,
                        colorHex = "#1B5E20",
                        fontStyle = WatermarkFontStyle.BOLD,
                        showOnCoverPage = false,
                        showOnTocPage = true,
                        showOnBodyPages = true
                    ).sanitized()
                }
            ),
            PdfWatermarkPreset(
                id = "subtle_footer",
                titleBn = "মার্জিত ফুটার ব্র্যান্ডিং",
                subtitleBn = "পৃষ্ঠার নিচে ছোট ও পরিচ্ছন্ন সাহিত্য ব্র্যান্ডিং",
                applyTo = { current ->
                    current.copy(
                        isEnabled = true,
                        position = WatermarkPosition.BOTTOM_FOOTER,
                        rotationDegrees = 0f,
                        fontSizePt = 12,
                        opacity = 0.22f,
                        colorHex = "#37474F",
                        fontStyle = WatermarkFontStyle.NORMAL,
                        showOnCoverPage = false,
                        showOnTocPage = true,
                        showOnBodyPages = true
                    ).sanitized()
                }
            ),
            PdfWatermarkPreset(
                id = "royal_emblem",
                titleBn = "রাজকীয় সাহিত্য ছাপ",
                subtitleBn = "মাঝখানে সোজা গাঢ় বাদামী ক্লাসিক ছাপ",
                applyTo = { current ->
                    current.copy(
                        isEnabled = true,
                        position = WatermarkPosition.CENTER,
                        rotationDegrees = 0f,
                        fontSizePt = 26,
                        opacity = 0.12f,
                        colorHex = "#5D4037",
                        fontId = BengaliFont.TIRO_BANGLA.id,
                        fontStyle = WatermarkFontStyle.BOLD,
                        showOnCoverPage = false,
                        showOnTocPage = true,
                        showOnBodyPages = true
                    ).sanitized()
                }
            ),
            PdfWatermarkPreset(
                id = "protected_grid",
                titleBn = "সুরক্ষিত গ্রিড জলছাপ",
                subtitleBn = "পুরো পৃষ্ঠা জুড়ে পুনরাবৃত্ত কপিরাইট সুরক্ষা ছাপ",
                applyTo = { current ->
                    current.copy(
                        isEnabled = true,
                        position = WatermarkPosition.TILED_REPEAT,
                        rotationDegrees = -28f,
                        fontSizePt = 15,
                        opacity = 0.11f,
                        colorHex = "#1A237E",
                        fontStyle = WatermarkFontStyle.BOLD,
                        showOnCoverPage = false,
                        showOnTocPage = true,
                        showOnBodyPages = true
                    ).sanitized()
                }
            )
        )
    }
}

data class PdfUserAccessDecision(
    val isPaidPremiumOrAdmin: Boolean,
    val isAdmin: Boolean,
    val maxChaptersAllowed: Int,
    val mandatoryWatermark: Boolean,
    val planBadgeTextBn: String,
    val statusReasonBn: String
)

object PdfAccessPolicy {
    const val MAX_FREE_CHAPTERS = 8

    /**
     * Strictly evaluates whether [user] has Paid Premium / Verified Admin privileges for the PDF Builder.
     *
     * Security guarantees:
     * - Unauthenticated (`null`) or disabled (`isDisabled == true`) users are ALWAYS Free.
     * - Pending (`"pending"`), Rejected (`"rejected"`), or Expired (`"expired"`) memberships are ALWAYS Free.
     * - Free trial (`"free_1_month"`, `"free"`) is treated as Free (max 8 writings + mandatory watermark),
     *   even if `isVerifiedMember == true` or `membershipExpiresAt > nowMillis`.
     * - Verified Admins (`user.isAdminUser()`) get full access.
     * - Lifetime Paid/Verified members (`user.isLifetimeAccess()`) get full access.
     * - Active Verified Paid members (`user.isVerifiedMember && user.isMembershipActive(nowMillis)` on a non-free plan)
     *   get full access.
     */
    fun evaluateUserAccess(
        user: User?,
        watermarkSettings: PdfWatermarkSettings = PdfWatermarkSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): PdfUserAccessDecision {
        if (user == null || user.isDisabled) {
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = false,
                isAdmin = false,
                maxChaptersAllowed = MAX_FREE_CHAPTERS,
                mandatoryWatermark = true,
                planBadgeTextBn = "ফ্রি প্ল্যান (সর্বোচ্চ ৮টি লেখা)",
                statusReasonBn = "ফ্রি সদস্যপদে সর্বোচ্চ ৮টি লেখা নিয়ে বই তৈরি করা যায় এবং জলছাপ (Watermark) বাধ্যতামূলক।"
            )
        }

        if (user.isAdminUser()) {
            val wmMandatory = watermarkSettings.isEnabled &&
                    watermarkSettings.premiumPolicy != PremiumWatermarkPolicy.NO_WATERMARK
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = true,
                isAdmin = true,
                maxChaptersAllowed = Int.MAX_VALUE,
                mandatoryWatermark = wmMandatory,
                planBadgeTextBn = "অ্যাডমিন অ্যাক্সেস (আনলিমিটেড লেখা)",
                statusReasonBn = "অ্যাডমিন হিসেবে আপনি আনলিমিটেড লেখা নিয়ে বই তৈরি করতে পারবেন।"
            )
        }

        val cleanStatus = user.membershipStatus.trim().lowercase()
        val cleanPlanId = user.activePlanId.trim().lowercase()
        val cleanPlanName = user.activePlanName.trim().lowercase()

        // Explicit rejection of pending, rejected, or expired states
        if (cleanStatus == "pending" || cleanStatus == "rejected" || cleanStatus == "expired") {
            val reason = when (cleanStatus) {
                "pending" -> "আপনার পেমেন্ট এখনো যাচাইয়ের অপেক্ষায় (Pending)। অনুমোদনের আগ পর্যন্ত ফ্রি প্ল্যানের নিয়ম (সর্বোচ্চ ৮টি লেখা ও জলছাপ) প্রযোজ্য।"
                "rejected" -> "আপনার সর্বশেষ পেমেন্ট আবেদন অনুমোদিত হয়নি। বর্তমানে ফ্রি প্ল্যানের নিয়ম (সর্বোচ্চ ৮টি লেখা ও জলছাপ) প্রযোজ্য।"
                else -> "আপনার সদস্যপদের মেয়াদ শেষ হয়েছে। বর্তমানে ফ্রি প্ল্যানের নিয়ম (সর্বোচ্চ ৮টি লেখা ও জলছাপ) প্রযোজ্য।"
            }
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = false,
                isAdmin = false,
                maxChaptersAllowed = MAX_FREE_CHAPTERS,
                mandatoryWatermark = true,
                planBadgeTextBn = "ফ্রি প্ল্যান (সর্বোচ্চ ৮টি লেখা)",
                statusReasonBn = reason
            )
        }

        // Explicit check for 1-month Free Trial (free_1_month) -> gets Free PDF limits (8 chapters + watermark)
        val isFreeTrialPlan = cleanPlanId == MembershipPlan.ID_FREE_1_MONTH.lowercase() ||
                cleanPlanId == "free" ||
                cleanPlanId.startsWith("free_") ||
                cleanPlanName.contains("ফ্রি ট্রায়াল") ||
                cleanPlanName.contains("free trial")

        if (isFreeTrialPlan && !user.hasPaidRegistration && cleanStatus != "lifetime" && cleanStatus != "admin_lifetime") {
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = false,
                isAdmin = false,
                maxChaptersAllowed = MAX_FREE_CHAPTERS,
                mandatoryWatermark = true,
                planBadgeTextBn = "ফ্রি ট্রায়াল (সর্বোচ্চ ৮টি লেখা)",
                statusReasonBn = "ফ্রি ট্রায়াল সদস্যপদে সর্বোচ্চ ৮টি লেখা নিয়ে PDF বই তৈরি করা যায় এবং জলছাপ বাধ্যতামূলক। আনলিমিটেড লেখার জন্য পেইড প্রিমিয়াম প্ল্যানে আপগ্রেড করুন।"
            )
        }

        // Check Lifetime Access (verified lifetime or hasPaidRegistration)
        if (user.isLifetimeAccess()) {
            val wmMandatory = watermarkSettings.isEnabled &&
                    watermarkSettings.premiumPolicy != PremiumWatermarkPolicy.NO_WATERMARK
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = true,
                isAdmin = false,
                maxChaptersAllowed = Int.MAX_VALUE,
                mandatoryWatermark = wmMandatory,
                planBadgeTextBn = "আজীবন প্রিমিয়াম সদস্য (আনলিমিটেড লেখা)",
                statusReasonBn = "আজীবন প্রিমিয়াম সদস্য হিসেবে আপনি আনলিমিটেড লেখা নিয়ে সম্পূর্ণ বই তৈরি করতে পারবেন।"
            )
        }

        // Check active verified paid subscription
        if (user.isVerifiedMember && cleanPlanId.isNotBlank() && !isFreeTrialPlan && user.isMembershipActive(nowMillis)) {
            val wmMandatory = watermarkSettings.isEnabled &&
                    watermarkSettings.premiumPolicy != PremiumWatermarkPolicy.NO_WATERMARK
            return PdfUserAccessDecision(
                isPaidPremiumOrAdmin = true,
                isAdmin = false,
                maxChaptersAllowed = Int.MAX_VALUE,
                mandatoryWatermark = wmMandatory,
                planBadgeTextBn = "প্রিমিয়াম সদস্য (আনলিমিটেড লেখা)",
                statusReasonBn = "সক্রিয় প্রিমিয়াম সদস্য হিসেবে আপনি আনলিমিটেড লেখা নিয়ে বই তৈরি করতে পারবেন।"
            )
        }

        return PdfUserAccessDecision(
            isPaidPremiumOrAdmin = false,
            isAdmin = false,
            maxChaptersAllowed = MAX_FREE_CHAPTERS,
            mandatoryWatermark = true,
            planBadgeTextBn = "ফ্রি প্ল্যান (সর্বোচ্চ ৮টি লেখা)",
            statusReasonBn = "ফ্রি প্ল্যানে সর্বোচ্চ ৮টি লেখা নির্বাচন করা যায় এবং জলছাপ (Watermark) বাধ্যতামূলক।"
        )
    }
}

data class PdfBookChapterInput(
    val id: String,
    val title: String,
    val content: String,
    val category: String = "",
    val authorName: String = "",
    val sourceWritingId: String? = null
)

data class PdfBookBuildRequest(
    val bookTitle: String,
    val subtitle: String = "",
    val authorName: String,
    val dedication: String = "",
    val preface: String = "",
    val chapters: List<PdfBookChapterInput>,
    val coverImageUriString: String? = null,
    val coverAspectRatio: CoverAspectRatio = CoverAspectRatio.RATIO_9_16,
    val selectedFont: BengaliFont = BengaliFont.NOTO_SERIF
)

data class PdfTocEntry(
    val chapterNumber: Int,
    val chapterTitle: String,
    val category: String,
    val startPageNumber: Int
)

data class PdfBookBuildResult(
    val pdfFile: java.io.File,
    val totalPages: Int,
    val chapterCount: Int,
    val tocEntries: List<PdfTocEntry>,
    val isPaidPremiumOrAdmin: Boolean,
    val watermarkApplied: Boolean,
    val pageWidthPt: Int,
    val pageHeightPt: Int
)
