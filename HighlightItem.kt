package com.example.data.model

import org.json.JSONObject
import java.util.UUID

/**
 * সাহিত্যাংশ হাইলাইট করার জন্য নির্ধারিত ৩টি অফিশিয়াল হাইলাইট রঙ (Feature 02 & Universal Highlight Specification)
 */
enum class HighlightPaletteColor(
    val hex: String,
    val labelBn: String,
    val argbInt: Int
) {
    YELLOW(hex = "#FFF59D", labelBn = "হলুদ হাইলাইট", argbInt = 0xFFFFF59D.toInt()),
    GREEN(hex = "#A5D6A7", labelBn = "সবুজ হাইলাইট", argbInt = 0xFFA5D6A7.toInt()),
    PINK(hex = "#F48FB1", labelBn = "গোলাপি হাইলাইট", argbInt = 0xFFF48FB1.toInt());

    companion object {
        @JvmStatic
        fun fromHex(hex: String?): HighlightPaletteColor {
            val normalized = hex?.trim()?.uppercase() ?: ""
            return entries.find { it.hex.uppercase() == normalized } ?: YELLOW
        }
    }
}

/**
 * প্রতিটি অফলাইন হাইলাইট, ব্যক্তিগত নোট ও কোট কার্ডের ডেটা স্ট্রাকচার (HighlightItem)
 *
 * Supports Universal Literature Access + Strict Owner UID Isolation + Backward Compatibility:
 * - id
 * - ownerUid
 * - storyId
 * - storyTitle
 * - originalAuthorId
 * - originalAuthorName (and backward-compatible authorName)
 * - category ("কবিতা" অথবা "গল্প")
 * - highlightedText
 * - colorHex (#FFF59D, #A5D6A7, #F48FB1)
 * - personalNote
 * - dateBengali
 * - createdAtMillis (createdAt)
 * - updatedAtMillis (updatedAt)
 * - quoteCardReference
 * - originalContentReference
 */
data class HighlightItem @JvmOverloads constructor(
    val id: String = UUID.randomUUID().toString(),
    val ownerUid: String = DEFAULT_GUEST_UID,
    val storyId: String,
    val storyTitle: String,
    val originalAuthorId: String = "",
    val originalAuthorName: String = "",
    val authorName: String = originalAuthorName,
    val category: String = CATEGORY_POEM,
    val highlightedText: String,
    val colorHex: String = HighlightPaletteColor.YELLOW.hex,
    val personalNote: String = "",
    val dateBengali: String = "",
    val startIndex: Int = -1,
    val endIndex: Int = -1,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val quoteCardReference: String = "",
    val originalContentReference: String = ""
) {
    val resolvedAuthorName: String
        get() = originalAuthorName.ifBlank { authorName }

    val createdAt: Long
        get() = createdAtMillis

    val updatedAt: Long
        get() = updatedAtMillis

    val hasQuoteCard: Boolean
        get() = quoteCardReference.isNotBlank()

    val resolvedContentReference: String
        get() = originalContentReference.ifBlank {
            when {
                storyId.startsWith("classic_") -> "classic_reader/${storyId.removePrefix("classic_")}"
                storyId.startsWith("ebook_") -> "ebook_reader/${storyId.removePrefix("ebook_").substringBefore("_ch_")}"
                else -> "reader/$storyId"
            }
        }

    fun toJsonObject(): JSONObject {
        val effAuthor = resolvedAuthorName
        return JSONObject().apply {
            put("id", id)
            put("ownerUid", ownerUid.ifBlank { DEFAULT_GUEST_UID })
            put("storyId", storyId)
            put("storyTitle", storyTitle)
            put("originalAuthorId", originalAuthorId)
            put("originalAuthorName", effAuthor)
            put("authorName", effAuthor)
            put("category", normalizeArchiveCategory(category))
            put("highlightedText", highlightedText)
            put("colorHex", HighlightPaletteColor.fromHex(colorHex).hex)
            put("personalNote", personalNote)
            put("dateBengali", dateBengali)
            put("startIndex", startIndex)
            put("endIndex", endIndex)
            put("createdAtMillis", createdAtMillis)
            put("createdAt", createdAtMillis)
            put("updatedAtMillis", updatedAtMillis)
            put("updatedAt", updatedAtMillis)
            put("quoteCardReference", quoteCardReference)
            put("originalContentReference", resolvedContentReference)
        }
    }

    companion object {
        const val CATEGORY_POEM = "কবিতা"
        const val CATEGORY_STORY = "গল্প"
        const val DEFAULT_GUEST_UID = "guest_local"

        @JvmStatic
        fun normalizeArchiveCategory(rawCategory: String?): String {
            val clean = rawCategory?.trim().orEmpty()
            return when {
                clean.contains("কবিতা") || clean.contains("ছড়া") || clean.contains("ছড়া") || clean.contains("গীতিকবিতা") -> CATEGORY_POEM
                clean.contains("গল্প") || clean.contains("উপন্যাস") || clean.contains("প্রবন্ধ") || clean.contains("নাটক") || clean.contains("রম্য") || clean.contains("স্মৃতি") || clean.contains("জীবনী") -> CATEGORY_STORY
                else -> CATEGORY_POEM
            }
        }

        /**
         * বাংলা ইউনিকোড, যুক্তাক্ষর (ক্ষ, জ্ঞ, শ্র, ক্র), কার-ফলা (া, ি, ী, ু, ূ, ৃ, ে, ৈ, ো, ৌ),
         * চন্দ্রবিন্দু (ঁ), অনুস্বার (ং), বিসর্গ (ঃ) এবং হসন্ত (্) যেন কখনোই মাঝপথে কেটে না যায়,
         * সেজন্য সিলেকশন বাউন্ডারি স্বয়ংক্রিয়ভাবে সম্পূর্ণ বাংলা গ্রাফিম ক্লাস্টারে স্ন্যাপ করে।
         */
        @JvmStatic
        fun isBengaliDependentMarkOrVirama(ch: Char): Boolean {
            val code = ch.code
            return code == 0x0981 || // ঁ
                code == 0x0982 ||    // ং
                code == 0x0983 ||    // ঃ
                code == 0x09BC ||    // ় (Nukta)
                (code in 0x09BE..0x09CC) || // া ি ী ু ূ ৃ ৄ ে ৈ ো ৌ
                code == 0x09CD ||    // ্ (Hasant / Virama)
                code == 0x09D7 ||    // ৗ (Au length mark)
                code == 0x200C ||    // ZWNJ
                code == 0x200D       // ZWJ
        }

        @JvmStatic
        fun snapToBengaliGraphemeBoundaries(text: String, rawStart: Int, rawEnd: Int): Pair<Int, Int> {
            if (text.isEmpty()) return 0 to 0
            var start = minOf(rawStart, rawEnd).coerceIn(0, text.length)
            var end = maxOf(rawStart, rawEnd).coerceIn(0, text.length)

            // শুরুর ইনডেক্স যদি কোনো কার-ফলা বা যুক্তাক্ষরের মাঝখানে পড়ে, তবে মূল ব্যঞ্জনবর্ণ পর্যন্ত পিছিয়ে যাও
            while (start > 0 && (isBengaliDependentMarkOrVirama(text[start]) || (start > 0 && text[start - 1] == '\u09CD'))) {
                start--
            }

            // শেষের ইনডেক্স যদি কোনো ব্যঞ্জনবর্ণের পর থাকা কার-ফলা বা হসন্ত+ব্যঞ্জনবর্ণের আগে থেমে যায়, তবে সম্পূর্ণ যুক্তাক্ষর পর্যন্ত এগিয়ে যাও
            while (end < text.length && (isBengaliDependentMarkOrVirama(text[end]) || (end > 0 && text[end - 1] == '\u09CD'))) {
                end++
            }

            return start to end
        }

        @JvmStatic
        @JvmOverloads
        fun fromJsonObject(obj: JSONObject, fallbackOwnerUid: String = DEFAULT_GUEST_UID): HighlightItem? {
            return try {
                val text = obj.optString("highlightedText", "").trim()
                val storyId = obj.optString("storyId", "").trim()
                if (text.isEmpty() || storyId.isEmpty()) return null

                val rawAuthor = obj.optString("originalAuthorName", "").ifBlank {
                    obj.optString("authorName", "")
                }.trim()
                val created = obj.optLong("createdAtMillis", obj.optLong("createdAt", System.currentTimeMillis()))
                val updated = obj.optLong("updatedAtMillis", obj.optLong("updatedAt", created))
                val owner = obj.optString("ownerUid", fallbackOwnerUid).ifBlank { fallbackOwnerUid }

                HighlightItem(
                    id = obj.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
                    ownerUid = owner,
                    storyId = storyId,
                    storyTitle = obj.optString("storyTitle", "সাহিত্যকর্ম").ifBlank { "সাহিত্যকর্ম" },
                    originalAuthorId = obj.optString("originalAuthorId", ""),
                    originalAuthorName = rawAuthor,
                    authorName = rawAuthor,
                    category = normalizeArchiveCategory(obj.optString("category", CATEGORY_POEM)),
                    highlightedText = text,
                    colorHex = HighlightPaletteColor.fromHex(obj.optString("colorHex", HighlightPaletteColor.YELLOW.hex)).hex,
                    personalNote = obj.optString("personalNote", ""),
                    dateBengali = obj.optString("dateBengali", ""),
                    startIndex = obj.optInt("startIndex", -1),
                    endIndex = obj.optInt("endIndex", -1),
                    createdAtMillis = created,
                    updatedAtMillis = updated,
                    quoteCardReference = obj.optString("quoteCardReference", ""),
                    originalContentReference = obj.optString("originalContentReference", "")
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
