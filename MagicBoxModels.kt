package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * 🪁 ইচ্ছেঘুড়ির জাদুর বাক্স (Magic Box) — Data Models & Free-Plan Daily Selector
 *
 * Designed for 100% Firebase Spark Free-Plan compatibility:
 * - Zero Cloud Functions or paid schedulers required.
 * - Deterministic daily selection in "Asia/Kolkata" timezone.
 * - Full JSON/Map serialization for local SharedPreferences caching & Firestore sync.
 */
data class MagicBoxGift(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val poemTitle: String = "",
    val poemAuthor: String = "",
    val poemContent: String = "",
    val shortStoryTitle: String = "",
    val shortStoryAuthor: String = "",
    val shortStoryContent: String = "",
    val inspirationalQuote: String = "",
    val quoteAuthor: String = "",
    val riddleQuestion: String = "",
    val riddleHint: String = "",
    val riddleAnswer: String = "",
    val writingPromptTitle: String = "",
    val writingPromptCategory: String = "কবিতা",
    val writingPromptDescription: String = "",
    val status: String = STATUS_PUBLISHED, // "draft", "published", "unpublished", "archived"
    val isArchived: Boolean = false,
    val publishDate: String = "", // yyyy-MM-dd in Asia/Kolkata
    val expiryDate: String = "",  // yyyy-MM-dd in Asia/Kolkata
    val priorityOrder: Int = 0,
    val createdByAdminId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun isPublishedAndEligibleOn(dateStr: String): Boolean {
        if (isArchived || status != STATUS_PUBLISHED) return false
        val cleanPub = publishDate.trim()
        val cleanExp = expiryDate.trim()
        if (cleanPub.isNotEmpty() && cleanPub > dateStr) return false
        if (cleanExp.isNotEmpty() && cleanExp < dateStr) return false
        return true
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "subtitle" to subtitle,
        "poemTitle" to poemTitle,
        "poemAuthor" to poemAuthor,
        "poemContent" to poemContent,
        "shortStoryTitle" to shortStoryTitle,
        "shortStoryAuthor" to shortStoryAuthor,
        "shortStoryContent" to shortStoryContent,
        "inspirationalQuote" to inspirationalQuote,
        "quoteAuthor" to quoteAuthor,
        "riddleQuestion" to riddleQuestion,
        "riddleHint" to riddleHint,
        "riddleAnswer" to riddleAnswer,
        "writingPromptTitle" to writingPromptTitle,
        "writingPromptCategory" to writingPromptCategory,
        "writingPromptDescription" to writingPromptDescription,
        "status" to status,
        "isArchived" to isArchived,
        "publishDate" to publishDate,
        "expiryDate" to expiryDate,
        "priorityOrder" to priorityOrder,
        "createdByAdminId" to createdByAdminId,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )

    companion object {
        const val STATUS_DRAFT = "draft"
        const val STATUS_PUBLISHED = "published"
        const val STATUS_UNPUBLISHED = "unpublished"
        const val STATUS_ARCHIVED = "archived"

        fun fromMap(docId: String, map: Map<String, Any?>): MagicBoxGift {
            val statusVal = (map["status"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: STATUS_PUBLISHED
            val archivedFlag = (map["isArchived"] as? Boolean) ?: (statusVal == STATUS_ARCHIVED)
            return MagicBoxGift(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                title = (map["title"] as? String).orEmpty(),
                subtitle = (map["subtitle"] as? String).orEmpty(),
                poemTitle = (map["poemTitle"] as? String).orEmpty(),
                poemAuthor = (map["poemAuthor"] as? String).orEmpty(),
                poemContent = (map["poemContent"] as? String).orEmpty(),
                shortStoryTitle = (map["shortStoryTitle"] as? String).orEmpty(),
                shortStoryAuthor = (map["shortStoryAuthor"] as? String).orEmpty(),
                shortStoryContent = (map["shortStoryContent"] as? String).orEmpty(),
                inspirationalQuote = (map["inspirationalQuote"] as? String).orEmpty(),
                quoteAuthor = (map["quoteAuthor"] as? String).orEmpty(),
                riddleQuestion = (map["riddleQuestion"] as? String).orEmpty(),
                riddleHint = (map["riddleHint"] as? String).orEmpty(),
                riddleAnswer = (map["riddleAnswer"] as? String).orEmpty(),
                writingPromptTitle = (map["writingPromptTitle"] as? String).orEmpty(),
                writingPromptCategory = (map["writingPromptCategory"] as? String)?.takeIf { it.isNotBlank() } ?: "কবিতা",
                writingPromptDescription = (map["writingPromptDescription"] as? String).orEmpty(),
                status = if (archivedFlag) STATUS_ARCHIVED else statusVal,
                isArchived = archivedFlag,
                publishDate = (map["publishDate"] as? String).orEmpty().trim(),
                expiryDate = (map["expiryDate"] as? String).orEmpty().trim(),
                priorityOrder = (map["priorityOrder"] as? Number)?.toInt() ?: 0,
                createdByAdminId = (map["createdByAdminId"] as? String).orEmpty(),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }

        fun getDefaultGifts(): List<MagicBoxGift> = listOf(
            MagicBoxGift(
                id = "default_magic_gift_1",
                title = "শরতের নীল আকাশ ও শব্দের ঘুড়ি",
                subtitle = "আজকের জাদুর বাক্সে থাকছে ছন্দ, অণুগল্প, ধাঁধা ও সৃষ্টির আহ্বান",
                poemTitle = "ইচ্ছেঘুড়ির ডানা",
                poemAuthor = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                poemContent = "মেঘের ভেলায় ভাসিয়ে দিলাম রঙিন কাগজের নাও,\nমন-আকাশে সুতোয় বাঁধা ইচ্ছেঘুড়িটা বাও।\nশব্দেরা সব ডানা মেলে ছুঁয়েছে দূর দিগন্ত,\nকলমের ওই আচঁড়টুকুতেই হৃদয় হলো শান্ত।",
                shortStoryTitle = "পুরোনো মলাটের চিঠি",
                shortStoryAuthor = "সাহিত্য ডেস্ক",
                shortStoryContent = "কলেজ স্ট্রিটের এক পুরোনো বইয়ের দোকান থেকে কেনা কবিতার বইটির পাতার ভাঁজে একটি হলুদ চিরকুট পেল অর্ণব। তাতে লেখা ছিল—'যদি কখনো এই বইটি কারও হাতে পৌঁছায়, তবে জেনো, কোনো এক বিকেলে এক অচেনা পাঠক তার সবচেয়ে প্রিয় স্বপ্নটি এই পাতার ভাঁজে রেখে গিয়েছিল।' অর্ণব মৃদু হেসে তার ডায়েরির পাতা খুলল; একটি নতুন গল্পের জন্ম হলো সেই মুহূর্তেই।",
                inspirationalQuote = "সহজ কথা যায় না বলা সহজে—তবু হৃদয়ের সত্যটুকু সহজ ভাষায় প্রকাশ করাই সাহিত্যের সবচেয়ে বড় জাদু।",
                quoteAuthor = "রবীন্দ্রনাথ ঠাকুর (ভাবানুষঙ্গ)",
                riddleQuestion = "ডানা নেই তবু আকাশে ওড়ে, সুতোয় বাঁধা থাকে প্রাণ,\nবাতাস পেলে নাচে সুখে, বলো তো তার কী নাম?",
                riddleHint = "শৈশবের বিকেল ও আমাদের অ্যাপের নামের সাথেই জড়িয়ে আছে উত্তরটি!",
                riddleAnswer = "ঘুড়ি (ইচ্ছেঘুড়ি)",
                writingPromptTitle = "পুরোনো বইয়ের পাতার ভাঁজে পাওয়া এক অচেনা চিঠি",
                writingPromptCategory = "ছোটগল্প",
                writingPromptDescription = "কল্পনা করুন, একটি পুরোনো বই খুলতেই ভেতর থেকে ঝরে পড়ল একটি অসমাপ্ত চিঠি। সেই চিঠির সূত্র ধরে আজ আপনার নিজের ভাষায় একটি ছোটগল্প বা কবিতা লিখুন।",
                status = STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "",
                expiryDate = "",
                priorityOrder = 1,
                createdAt = 1729600000000L,
                updatedAt = 1729600000000L
            ),
            MagicBoxGift(
                id = "default_magic_gift_2",
                title = "জোনাকির আলোয় অক্ষরের মেলা",
                subtitle = "রাতের নিস্তব্ধতায় কল্পনার ঝাঁপি খুলে দেখার আনন্দ",
                poemTitle = "অক্ষরের প্রদীপ",
                poemAuthor = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                poemContent = "অন্ধকারে জ্বলুক আলো একটি দুটি তারার মতো,\nকাগজের বুকে ফুটে উঠুক না-বলা কথা যত।\nএকটি শব্দের পাশে আরেকটি শব্দ বসে নীরবে,\nমানুষেরই হাসি-কান্না অমর হবে কাব্য-উৎসবে।",
                shortStoryTitle = "শেষ ট্রেনের সহযাত্রী",
                shortStoryAuthor = "সাহিত্য ডেস্ক",
                shortStoryContent = "রাত এগারোটার লোকাল ট্রেনে জানলার ধারে বসে থাকা বৃদ্ধ ভদ্রলোকটি হঠাৎ বললেন, 'বাবা, আমার চশমাটা ভেঙে গেছে, এই চিঠিটা একটু পড়ে দেবে?' চিঠিটি পড়তে গিয়ে তরুণ লেখক দেখল, সেটি আসলে কোনো চিঠি নয়—বৃদ্ধের মেয়ের লেখা প্রথম প্রকাশিত কবিতা, যা তিনি রোজ বাড়ি ফেরার পথে কারও না কারও কণ্ঠে শোনেন।",
                inspirationalQuote = "তুমি যদি এমন কোনো বই পড়তে চাও যা এখনো লেখা হয়নি, তবে সেই বইটি তোমাকেই লিখতে হবে।",
                quoteAuthor = "টনি মরিসন",
                riddleQuestion = "কালো ক্ষেতে সাদা জমি, লাঙল চলে হাতের ছোঁয়ায়,\nফসল ফোটে জ্ঞানের আলোয়, পড়ে সবাই মনের মায়ায়।",
                riddleHint = "লেখক যা সৃষ্টি করেন এবং পাঠক যা পাঠ করেন।",
                riddleAnswer = "বইয়ের পাতা ও কলমের লেখা",
                writingPromptTitle = "জানলার ধারে এক পশলা বৃষ্টি ও চায়ের কাপ",
                writingPromptCategory = "কবিতা",
                writingPromptDescription = "বৃষ্টিভেজা বিকেলে জানলার পাশে বসে মনে পড়া কোনো প্রিয় স্মৃতি বা অনুভূতিকে কেন্দ্র করে ৮–১২ লাইনের একটি কবিতা বা অনুভূতি লিখুন।",
                status = STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "",
                expiryDate = "",
                priorityOrder = 2,
                createdAt = 1729600100000L,
                updatedAt = 1729600100000L
            ),
            MagicBoxGift(
                id = "default_magic_gift_3",
                title = "নদীর বাঁকে শব্দেরা কথা বলে",
                subtitle = "বাংলার মাটি, নদী ও চিরায়ত সাহিত্যের ছোঁয়া",
                poemTitle = "মাটির টান",
                poemAuthor = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                poemContent = "বাঁশবাগানের মাথার ওপর চাঁদ উঠেছে ওই,\nগল্প শোনার আসর ছেড়ে আমরা যাব কই?\nনদীর জলে ছায়া পড়ে, বাতাসে ভাসে সুর,\nবাংলা মায়ের ভাষার টানে মন চলে যায় দূর।",
                shortStoryTitle = "ফেরিওয়ালার বাঁশি",
                shortStoryAuthor = "সাহিত্য ডেস্ক",
                shortStoryContent = "শহরের ব্যস্ত গলিতে দুপুরবেলা হঠাৎ বেজে উঠল এক বাঁশিওয়ালার মেঠো সুর। বহুতল ফ্ল্যাটের বারান্দায় দাঁড়িয়ে থাকা প্রবাসী প্রবীণ মানুষটির চোখ জলে ভরে এল—পঞ্চাশ বছর আগে নদীয়ার গ্রামের মেলায় ঠিক এমনই এক বাঁশির সুরে তাঁর শৈশব হারিয়ে গিয়েছিল।",
                inspirationalQuote = "সাহিত্য হলো সময়ের আয়না, যেখানে মানুষ তার নিজের অন্তরের মুখখানি খুঁজে পায়।",
                quoteAuthor = "প্রমথ চৌধুরী (ভাবানুষঙ্গ)",
                riddleQuestion = "কথা বলে না তবু শত গল্প শোনায়,\nচোখ বুলিয়ে নিলেই দেশ-বিদেশে ঘোরায়।",
                riddleHint = "আমাদের নিত্যদিনের প্রিয় সঙ্গী।",
                riddleAnswer = "বই (সাহিত্যগ্রন্থ)",
                writingPromptTitle = "হারিয়ে যাওয়া শৈশবের একটি প্রিয় বিকেল",
                writingPromptCategory = "স্মৃতিকথা",
                writingPromptDescription = "আপনার শৈশবের এমন একটি বিকেলের কথা লিখুন, যা আজও চোখ বন্ধ করলে ছবির মতো স্পষ্ট ভেসে ওঠে।",
                status = STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "",
                expiryDate = "",
                priorityOrder = 3,
                createdAt = 1729600200000L,
                updatedAt = 1729600200000L
            )
        )
    }
}

data class MagicBoxChallenge(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "কবিতা",
    val promptStarter: String = "",
    val badgeLabel: String = "🌟 সৃজনশীল সাহিত্য চ্যালেঞ্জ",
    val status: String = MagicBoxGift.STATUS_PUBLISHED, // "draft", "published", "unpublished", "archived"
    val isArchived: Boolean = false,
    val publishDate: String = "",
    val expiryDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun isPublishedAndEligibleOn(dateStr: String): Boolean {
        if (isArchived || status != MagicBoxGift.STATUS_PUBLISHED) return false
        val cleanPub = publishDate.trim()
        val cleanExp = expiryDate.trim()
        if (cleanPub.isNotEmpty() && cleanPub > dateStr) return false
        if (cleanExp.isNotEmpty() && cleanExp < dateStr) return false
        return true
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "description" to description,
        "category" to category,
        "promptStarter" to promptStarter,
        "badgeLabel" to badgeLabel,
        "status" to status,
        "isArchived" to isArchived,
        "publishDate" to publishDate,
        "expiryDate" to expiryDate,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )

    companion object {
        fun fromMap(docId: String, map: Map<String, Any?>): MagicBoxChallenge {
            val statusVal = (map["status"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: MagicBoxGift.STATUS_PUBLISHED
            val archivedFlag = (map["isArchived"] as? Boolean) ?: (statusVal == MagicBoxGift.STATUS_ARCHIVED)
            return MagicBoxChallenge(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                title = (map["title"] as? String).orEmpty(),
                description = (map["description"] as? String).orEmpty(),
                category = (map["category"] as? String)?.takeIf { it.isNotBlank() } ?: "কবিতা",
                promptStarter = (map["promptStarter"] as? String).orEmpty(),
                badgeLabel = (map["badgeLabel"] as? String)?.takeIf { it.isNotBlank() } ?: "🌟 সৃজনশীল সাহিত্য চ্যালেঞ্জ",
                status = if (archivedFlag) MagicBoxGift.STATUS_ARCHIVED else statusVal,
                isArchived = archivedFlag,
                publishDate = (map["publishDate"] as? String).orEmpty().trim(),
                expiryDate = (map["expiryDate"] as? String).orEmpty().trim(),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }

        fun getDefaultChallenges(): List<MagicBoxChallenge> = listOf(
            MagicBoxChallenge(
                id = "default_challenge_1",
                title = "১০০ শব্দের অণুগল্প চ্যালেঞ্জ: ‘অপেক্ষা’",
                description = "‘অপেক্ষা’ থিমটিকে কেন্দ্র করে সর্বোচ্চ ১০০–১৫০ শব্দের মধ্যে একটি হৃদয়স্পর্শী অণুগল্প লিখুন। সেরা লেখাগুলো নির্বাচিত সাহিত্যে স্থান পাবে।",
                category = "ছোটগল্প",
                promptStarter = "স্টেশনের ঘড়িটা তখন ঠিক বিকেল পাঁচটা ছুঁয়েছে...",
                badgeLabel = "🔥 বিশেষ লেখক চ্যালেঞ্জ",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = false,
                createdAt = 1729600000000L,
                updatedAt = 1729600000000L
            ),
            MagicBoxChallenge(
                id = "default_challenge_2",
                title = "ছন্দে ছন্দে ইচ্ছেঘুড়ি — ৮ লাইনের কবিতা",
                description = "প্রকৃতি, নদী অথবা শৈশবের ঘুড়ি নিয়ে কমপক্ষে ৮ লাইনের একটি ছন্দবদ্ধ কবিতা লিখে জমা দিন।",
                category = "কবিতা",
                promptStarter = "আকাশ জুড়ে মেঘের খেলা, ইচ্ছেঘুড়ির মেলা...",
                badgeLabel = "🪁 ইচ্ছেঘুড়ি কাব্য চ্যালেঞ্জ",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = false,
                createdAt = 1729600100000L,
                updatedAt = 1729600100000L
            )
        )
    }
}

data class MagicBoxFavorite(
    val id: String = "",
    val userId: String = "",
    val giftId: String = "",
    val giftTitle: String = "",
    val giftSubtitle: String = "",
    val poemSnippet: String = "",
    val quoteSnippet: String = "",
    val savedAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "userId" to userId,
        "giftId" to giftId,
        "giftTitle" to giftTitle,
        "giftSubtitle" to giftSubtitle,
        "poemSnippet" to poemSnippet,
        "quoteSnippet" to quoteSnippet,
        "savedAt" to savedAt
    )

    companion object {
        fun fromMap(docId: String, map: Map<String, Any?>): MagicBoxFavorite {
            return MagicBoxFavorite(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                userId = (map["userId"] as? String).orEmpty(),
                giftId = (map["giftId"] as? String).orEmpty(),
                giftTitle = (map["giftTitle"] as? String).orEmpty(),
                giftSubtitle = (map["giftSubtitle"] as? String).orEmpty(),
                poemSnippet = (map["poemSnippet"] as? String).orEmpty(),
                quoteSnippet = (map["quoteSnippet"] as? String).orEmpty(),
                savedAt = (map["savedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}

data class MagicBoxReadingHistory(
    val id: String = "",
    val userId: String = "",
    val giftId: String = "",
    val giftTitle: String = "",
    val giftSubtitle: String = "",
    val openedDate: String = "", // yyyy-MM-dd in Asia/Kolkata
    val openedAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "userId" to userId,
        "giftId" to giftId,
        "giftTitle" to giftTitle,
        "giftSubtitle" to giftSubtitle,
        "openedDate" to openedDate,
        "openedAt" to openedAt
    )

    companion object {
        fun fromMap(docId: String, map: Map<String, Any?>): MagicBoxReadingHistory {
            return MagicBoxReadingHistory(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                userId = (map["userId"] as? String).orEmpty(),
                giftId = (map["giftId"] as? String).orEmpty(),
                giftTitle = (map["giftTitle"] as? String).orEmpty(),
                giftSubtitle = (map["giftSubtitle"] as? String).orEmpty(),
                openedDate = (map["openedDate"] as? String).orEmpty(),
                openedAt = (map["openedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}

object MagicBoxSelector {
    const val TIMEZONE_KOLKATA = "Asia/Kolkata"

    fun getTodayDateStringKolkata(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(TIMEZONE_KOLKATA)
        return sdf.format(Date(nowMillis))
    }

    /**
     * Selects today's gift deterministically without any paid server scheduler:
     * 1. Filters gifts that are status == "published", !isArchived, publishDate <= dateStr (if set),
     *    and expiryDate >= dateStr (if set).
     * 2. If one or more gifts explicitly target `publishDate == dateStr`, returns the highest-priority one
     *    (lowest `priorityOrder`, then latest `updatedAt`).
     * 3. Otherwise, deterministically picks one from eligible gifts using a stable hash of `dateStr`
     *    so the same gift is shown all day across app restarts.
     */
    fun selectGiftForDate(
        allGifts: List<MagicBoxGift>,
        dateStr: String = getTodayDateStringKolkata()
    ): MagicBoxGift? {
        val eligible = allGifts.filter { it.isPublishedAndEligibleOn(dateStr) }
        if (eligible.isEmpty()) return null

        val exactDateMatches = eligible
            .filter { it.publishDate.trim() == dateStr }
            .sortedWith(compareBy<MagicBoxGift> { it.priorityOrder }.thenByDescending { it.updatedAt })
        if (exactDateMatches.isNotEmpty()) {
            return exactDateMatches.first()
        }

        val sortedEligible = eligible.sortedWith(compareBy<MagicBoxGift> { it.priorityOrder }.thenBy { it.id })
        var hash = 0
        for (ch in dateStr) {
            hash = (hash * 31 + ch.code) and 0x7FFFFFFF
        }
        val index = abs(hash) % sortedEligible.size
        return sortedEligible[index]
    }

    fun selectActiveChallengesForDate(
        allChallenges: List<MagicBoxChallenge>,
        dateStr: String = getTodayDateStringKolkata()
    ): List<MagicBoxChallenge> {
        return allChallenges
            .filter { it.isPublishedAndEligibleOn(dateStr) }
            .sortedByDescending { it.updatedAt }
    }
}
