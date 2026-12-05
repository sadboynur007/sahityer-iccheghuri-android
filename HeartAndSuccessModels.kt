package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * ❤️ হৃদয়ের জগৎ + 🪁 সাফল্যের জগৎ — Free-First Data Models (v1.2.29+31)
 *
 * Principles enforced by design:
 * 1. Zero paid APIs, zero external schedulers, zero background polling.
 * 2. Strict privacy for personal diary entries, mood notes, and future letters (`ownerId` isolation).
 * 3. Deterministic idempotency keys for daily/weekly missions (`missionId + periodKey`) and
 *    anti-spam daily caps for Literary Tree progress.
 * 4. Deterministic vote IDs (`{competitionId}_{submissionId}_{voterUserId}`) to prevent duplicate votes.
 * 5. Premium extras unlocked strictly via existing `User.isMembershipActive()` / `User.isAdminUser()`.
 */

// ============================================================================
// C1. অনুভূতির ডাকঘর (Mood Post Office)
// ============================================================================

enum class MoodType(
    val id: String,
    val titleBn: String,
    val emoji: String,
    val subtitleBn: String,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val matchingCategories: List<String>,
    val matchingKeywords: List<String>
) {
    JOY(
        id = "joy",
        titleBn = "আনন্দ",
        emoji = "😊",
        subtitleBn = "রঙিন রোদ্দুর, উৎসব ও প্রাণের উচ্ছ্বাস",
        primaryColorHex = 0xFF065F46L,
        accentColorHex = 0xFF34D399L,
        matchingCategories = listOf("ছড়া", "রম্যরচনা", "কবিতা"),
        matchingKeywords = listOf("আনন্দ", "হাসি", "উৎসব", "প্রভাত", "জয়", "গান", "নাচে", "খুশি", "স্বপ্নভঙ্গ")
    ),
    SADNESS(
        id = "sadness",
        titleBn = "মন খারাপ",
        emoji = "🌧️",
        subtitleBn = "মেঘলা বিকেলের সান্ত্বনা ও নীরব অনুভব",
        primaryColorHex = 0xFF1E3A8AL,
        accentColorHex = 0xFF60A5FAL,
        matchingCategories = listOf("স্মৃতিকথা", "কবিতা", "গল্প"),
        matchingKeywords = listOf("বৃষ্টি", "অশ্রু", "কবর", "বেদনা", "কান্না", "মেঘ", "বরষা", "ব্যথা", "হারিয়ে")
    ),
    LOVE(
        id = "love",
        titleBn = "ভালোবাসা",
        emoji = "❤️",
        subtitleBn = "হৃদয়ের গভীর টান, মায়া ও প্রেমের কাব্য",
        primaryColorHex = 0xFF831843L,
        accentColorHex = 0xFFF472B6L,
        matchingCategories = listOf("প্রেম", "কবিতা", "গল্প"),
        matchingKeywords = listOf("প্রেম", "ভালোবাসা", "হৃদয়", "বনলতা", "মায়া", "প্রিয়", "মন", "স্নেহ")
    ),
    LONELINESS(
        id = "loneliness",
        titleBn = "একাকিত্ব",
        emoji = "🌙",
        subtitleBn = "নির্জন প্রহরের সঙ্গী ও নিভৃত আত্মমগ্নতা",
        primaryColorHex = 0xFF312E81L,
        accentColorHex = 0xFFA78BFA,
        matchingCategories = listOf("কবিতা", "স্মৃতিকথা", "জীবনধর্মী"),
        matchingKeywords = listOf("একা", "নির্জন", "রাত", "অন্ধকার", "ক্লান্ত", "নীরব", "দূর", "পথ")
    ),
    HOPE(
        id = "hope",
        titleBn = "আশা",
        emoji = "🌅",
        subtitleBn = "নতুন ভোরের আলো ও এগিয়ে চলার স্বপ্ন",
        primaryColorHex = 0xFF78350FL,
        accentColorHex = 0xFFFBBF24L,
        matchingCategories = listOf("জীবনধর্মী", "সামাজিক", "ইসলামিক", "কবিতা"),
        matchingKeywords = listOf("আশা", "আলো", "ভোর", "স্বপ্ন", "নতুন", "সাম্য", "সত্য", "সুন্দর", "প্রাণ")
    ),
    INSPIRATION(
        id = "inspiration",
        titleBn = "অনুপ্রেরণা",
        emoji = "🔥",
        subtitleBn = "সাহস, আত্মশক্তি ও জাগরণের অগ্নিশিখা",
        primaryColorHex = 0xFF7C2D12L,
        accentColorHex = 0xFFFB923CL,
        matchingCategories = listOf("প্রবন্ধ", "জীবনী", "সামাজিক", "কবিতা"),
        matchingKeywords = listOf("বীর", "বিদ্রোহী", "ভয়শূন্য", "উন্নত", "শির", "শক্তি", "জয়", "জাগিয়া", "সংগ্রাম")
    );

    companion object {
        fun fromId(id: String): MoodType = entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: JOY
    }
}

data class MoodCuratedItem(
    val id: String,
    val title: String,
    val authorName: String,
    val category: String,
    val excerpt: String,
    val fullContent: String,
    val moodType: MoodType,
    val sourceWritingId: String = "",
    val sourceClassicId: String = ""
)

/**
 * Strictly private mood note saved in the user's personal postbox (`isPrivate = true` always).
 * Never auto-published to public writings or competitions.
 */
data class PrivateMoodNote(
    val id: String = "",
    val ownerId: String = "",
    val moodType: MoodType = MoodType.JOY,
    val noteText: String = "",
    val inspiredByTitle: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isPrivate: Boolean = true
)

// ============================================================================
// C2. ব্যক্তিগত সাহিত্য ডায়েরি (Private Literary Diary)
// ============================================================================

enum class DiaryCategory(val labelBn: String, val iconEmoji: String) {
    THOUGHT("ভাবনা", "💭"),
    UNFINISHED_POEM("অসমাপ্ত কবিতা", "🪶"),
    UNFINISHED_STORY("অসমাপ্ত গল্প", "📖"),
    PERSONAL_NOTE("ব্যক্তিগত নোট", "🔒");

    companion object {
        fun fromLabel(label: String): DiaryCategory =
            entries.firstOrNull { it.labelBn == label.trim() } ?: THOUGHT
    }
}

/**
 * Strictly private literary diary entry.
 * - Default & permanent privacy: `isPrivate = true`
 * - Accessible ONLY when `ownerId == currentUserId`
 * - Never auto-populated from public submissions/drafts and never auto-published.
 */
data class PrivateDiaryEntry(
    val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = DiaryCategory.THOUGHT.labelBn,
    val moodId: String = MoodType.JOY.id,
    val isPinned: Boolean = false,
    val isPrivate: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val wordCount: Int
        get() = content.trim().split("\\s+".toRegex()).count { it.isNotBlank() }

    fun canBeAccessedBy(requestingUserId: String?): Boolean {
        val cleanOwner = ownerId.trim()
        val cleanRequester = requestingUserId?.trim().orEmpty()
        return cleanOwner.isNotEmpty() && cleanOwner == cleanRequester
    }
}

// ============================================================================
// C3. ভবিষ্যতের নিজের কাছে চিঠি (Letter to Future Self)
// ============================================================================

/**
 * Private time-capsule letter to the user's future self.
 * - Unlocks in-app when `todayDateStr >= unlockDateStr` (`yyyy-MM-dd` in `Asia/Kolkata`).
 * - Does not rely on or claim paid background push/notification schedulers.
 */
data class FutureSelfLetter(
    val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val body: String = "",
    val moodId: String = MoodType.HOPE.id,
    val createdDateStr: String = "", // yyyy-MM-dd
    val unlockDateStr: String = "",  // yyyy-MM-dd
    val createdAt: Long = System.currentTimeMillis(),
    val firstOpenedAt: Long? = null,
    val isPrivate: Boolean = true
) {
    fun isUnlockedOn(todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()): Boolean {
        val cleanUnlock = unlockDateStr.trim()
        val cleanToday = todayDateStr.trim()
        if (cleanUnlock.isEmpty() || cleanToday.isEmpty()) return false
        return cleanToday >= cleanUnlock
    }

    fun canBeAccessedBy(requestingUserId: String?): Boolean {
        val cleanOwner = ownerId.trim()
        val cleanRequester = requestingUserId?.trim().orEmpty()
        return cleanOwner.isNotEmpty() && cleanOwner == cleanRequester
    }
}

// ============================================================================
// D1. সাহিত্যবৃক্ষ (Literary Tree)
// ============================================================================

enum class TreeStage(
    val stageLevel: Int,
    val titleBn: String,
    val subtitleBn: String,
    val minPoints: Int,
    val emoji: String
) {
    SEEDLING(1, "সাহিত্য অঙ্কুর", "প্রথম শব্দের কুঁড়ি থেকে যাত্রা শুরু", 0, "🌱"),
    SAPLING(2, "কিশোর চারাগাছ", "নতুন পাতা ও ছন্দের কচি ডালপালা", 50, "🌿"),
    BLOOMING_TREE(3, "পুষ্পিত সাহিত্যবৃক্ষ", "কবিতার ফুল ও গল্পের বইয়ে ভরা শাখা", 150, "🌸"),
    KITE_CROWN_TREE(4, "ইচ্ছেঘুড়ির মহীরুহ", "ডালে ডালে রঙিন বই ও আকাশে জাদুর ঘুড়ি", 300, "🪁"),
    RAINBOW_STAR_TREE(5, "রংধনু ও তারার অমর সাহিত্যবৃক্ষ", "সপ্তবর্ণ রংধনু, নক্ষত্র ও সাহিত্যের পূর্ণতা", 500, "🌈");

    companion object {
        fun forPoints(points: Int): TreeStage {
            return entries.lastOrNull { points >= it.minPoints } ?: SEEDLING
        }

        fun nextStage(points: Int): TreeStage? {
            return entries.firstOrNull { it.minPoints > points }
        }
    }
}

data class LiteraryTreeProgress(
    val userId: String = "",
    val totalPoints: Int = 0,
    val leavesUnlocked: Int = 1,
    val flowersUnlocked: Int = 0,
    val booksUnlocked: Int = 0,
    val kitesUnlocked: Int = 0,
    val starsUnlocked: Int = 0,
    val poemsReadCount: Int = 0,
    val storiesReadCount: Int = 0,
    val diaryEntriesCount: Int = 0,
    val missionsCompletedCount: Int = 0,
    val competitionsJoinedCount: Int = 0,
    val activeDaysCount: Int = 1
) {
    val stage: TreeStage
        get() = TreeStage.forPoints(totalPoints)

    val nextStage: TreeStage?
        get() = TreeStage.nextStage(totalPoints)

    companion object {
        fun computeFromPoints(
            userId: String,
            totalPoints: Int,
            poemsRead: Int = 0,
            storiesRead: Int = 0,
            diaryCount: Int = 0,
            missionsCount: Int = 0,
            competitionsCount: Int = 0,
            activeDays: Int = 1
        ): LiteraryTreeProgress {
            val safePoints = totalPoints.coerceAtLeast(0)
            return LiteraryTreeProgress(
                userId = userId,
                totalPoints = safePoints,
                leavesUnlocked = (1 + safePoints / 15).coerceAtMost(24),
                flowersUnlocked = (safePoints / 35).coerceAtMost(14),
                booksUnlocked = (safePoints / 60).coerceAtMost(10),
                kitesUnlocked = (safePoints / 90).coerceAtMost(6),
                starsUnlocked = (safePoints / 120).coerceAtMost(12),
                poemsReadCount = poemsRead.coerceAtLeast(0),
                storiesReadCount = storiesRead.coerceAtLeast(0),
                diaryEntriesCount = diaryCount.coerceAtLeast(0),
                missionsCompletedCount = missionsCount.coerceAtLeast(0),
                competitionsJoinedCount = competitionsCount.coerceAtLeast(0),
                activeDaysCount = activeDays.coerceAtLeast(1)
            )
        }
    }
}

// ============================================================================
// D2. দৈনিক ও সাপ্তাহিক মিশন (Daily & Weekly Missions)
// ============================================================================

enum class MissionFrequency(val labelBn: String) {
    DAILY("দৈনিক মিশন"),
    WEEKLY("সাপ্তাহিক মিশন"),
    PREMIUM_BONUS("⭐ প্রিমিয়াম বোনাস মিশন")
}

enum class MissionActionType {
    READ_POEM,
    READ_STORY,
    EXPLORE_MOOD_POSTBOX,
    WRITE_DIARY_ENTRY,
    EDIT_DIARY_ENTRY,
    WRITE_FUTURE_LETTER,
    JOIN_COMPETITION
}

data class LiteraryMission(
    val id: String,
    val title: String,
    val description: String,
    val frequency: MissionFrequency,
    val actionType: MissionActionType,
    val rewardPoints: Int,
    val iconEmoji: String,
    val isPremiumOnly: Boolean = false
) {
    fun buildIdempotencyKey(dateStr: String, weekStr: String): String {
        val period = when (frequency) {
            MissionFrequency.DAILY -> dateStr
            MissionFrequency.WEEKLY -> weekStr
            MissionFrequency.PREMIUM_BONUS -> dateStr
        }
        return "${id}_$period"
    }

    companion object {
        fun getStandardMissions(): List<LiteraryMission> = listOf(
            LiteraryMission(
                id = "daily_read_poem",
                title = "একটি কবিতা পাঠ করুন",
                description = "আজ অন্তত একটি প্রকাশিত কবিতা বা অনুভূতির ডাকঘরের কবিতা মনোযোগ দিয়ে পড়ুন।",
                frequency = MissionFrequency.DAILY,
                actionType = MissionActionType.READ_POEM,
                rewardPoints = 15,
                iconEmoji = "📜"
            ),
            LiteraryMission(
                id = "daily_read_story",
                title = "একটি গল্প পাঠ করুন",
                description = "আজ একটি ছোটগল্প বা কথাসাহিত্য পড়ে আপনার কল্পনার জগৎকে সমৃদ্ধ করুন।",
                frequency = MissionFrequency.DAILY,
                actionType = MissionActionType.READ_STORY,
                rewardPoints = 15,
                iconEmoji = "📖"
            ),
            LiteraryMission(
                id = "daily_write_diary",
                title = "ডায়েরিতে নতুন ভাবনা লিখুন",
                description = "ব্যক্তিগত সাহিত্য ডায়েরিতে আজকের অনুভূতি, কবিতার পঙক্তি বা একটি নোট সংরক্ষণ করুন।",
                frequency = MissionFrequency.DAILY,
                actionType = MissionActionType.WRITE_DIARY_ENTRY,
                rewardPoints = 20,
                iconEmoji = "✒️"
            ),
            LiteraryMission(
                id = "daily_explore_mood",
                title = "অনুভূতির ডাকঘরে মনের চিঠি খুঁজুন",
                description = "আপনার আজকের মনের ভাব বেছে নিয়ে সাহিত্য পাঠ করুন বা ঐচ্ছিক অনুভূতি নোট রাখুন।",
                frequency = MissionFrequency.DAILY,
                actionType = MissionActionType.EXPLORE_MOOD_POSTBOX,
                rewardPoints = 10,
                iconEmoji = "💌"
            ),
            LiteraryMission(
                id = "weekly_edit_diary",
                title = "নিজের লেখা পরিমার্জন ও সম্পাদনা করুন",
                description = "ডায়েরির কোনো অসমাপ্ত কবিতা বা গল্প পুনরায় পড়ে সম্পাদনা ও সুন্দর করুন।",
                frequency = MissionFrequency.WEEKLY,
                actionType = MissionActionType.EDIT_DIARY_ENTRY,
                rewardPoints = 30,
                iconEmoji = "📝"
            ),
            LiteraryMission(
                id = "weekly_join_competition",
                title = "সাহিত্য প্রতিযোগিতায় অংশ নিন",
                description = "চলমান যেকোনো একটি সাহিত্য প্রতিযোগিতায় আপনার মৌলিক কবিতা বা গল্প জমা দিন।",
                frequency = MissionFrequency.WEEKLY,
                actionType = MissionActionType.JOIN_COMPETITION,
                rewardPoints = 50,
                iconEmoji = "🏆"
            ),
            LiteraryMission(
                id = "weekly_future_letter",
                title = "ভবিষ্যতের নিজের কাছে চিঠি লিখুন",
                description = "আগামী দিনের আপনার জন্য একটি অনুপ্রেরণামূলক চিঠি লিখে সময়-বাক্সে সংরক্ষণ করুন।",
                frequency = MissionFrequency.WEEKLY,
                actionType = MissionActionType.WRITE_FUTURE_LETTER,
                rewardPoints = 35,
                iconEmoji = "⏳"
            ),
            LiteraryMission(
                id = "premium_bonus_reflection",
                title = "⭐ প্রিমিয়াম সৃজনশীল সাধনা বোনাস",
                description = "সক্রিয় সদস্যপদের বিশেষ মিশন: আজকের সাহিত্যচর্চা থেকে অতিরিক্ত সোনালি ঘুড়ি পয়েন্ট অর্জন করুন।",
                frequency = MissionFrequency.PREMIUM_BONUS,
                actionType = MissionActionType.WRITE_DIARY_ENTRY,
                rewardPoints = 25,
                iconEmoji = "👑",
                isPremiumOnly = true
            )
        )
    }
}

// ============================================================================
// D3 & D4. সাহিত্য প্রতিযোগিতা, ভোট, ব্যাজ ও Hall of Fame
// ============================================================================

data class LiteraryCompetition(
    val id: String = "",
    val title: String = "",
    val theme: String = "",
    val category: String = "কবিতা ও গল্প",
    val description: String = "",
    val rules: String = "",
    val startDate: String = "", // yyyy-MM-dd
    val endDate: String = "",   // yyyy-MM-dd
    val status: String = STATUS_ACTIVE, // "ACTIVE", "VOTING", "RESULTS_PUBLISHED", "ARCHIVED"
    val rewardBadgeTitle: String = "🏅 সেরা কলমসৈনিক সম্মাননা",
    val createdByAdminId: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isAcceptingSubmissions(todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()): Boolean {
        if (status != STATUS_ACTIVE) return false
        if (startDate.isNotBlank() && todayDateStr < startDate) return false
        if (endDate.isNotBlank() && todayDateStr > endDate) return false
        return true
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "theme" to theme,
        "category" to category,
        "description" to description,
        "rules" to rules,
        "startDate" to startDate,
        "endDate" to endDate,
        "status" to status,
        "rewardBadgeTitle" to rewardBadgeTitle,
        "createdByAdminId" to createdByAdminId,
        "createdAt" to createdAt
    )

    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_VOTING = "VOTING"
        const val STATUS_RESULTS_PUBLISHED = "RESULTS_PUBLISHED"
        const val STATUS_ARCHIVED = "ARCHIVED"

        fun fromMap(docId: String, map: Map<String, Any?>): LiteraryCompetition {
            return LiteraryCompetition(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                title = (map["title"] as? String).orEmpty(),
                theme = (map["theme"] as? String).orEmpty(),
                category = (map["category"] as? String)?.ifBlank { "কবিতা ও গল্প" } ?: "কবিতা ও গল্প",
                description = (map["description"] as? String).orEmpty(),
                rules = (map["rules"] as? String).orEmpty(),
                startDate = (map["startDate"] as? String).orEmpty(),
                endDate = (map["endDate"] as? String).orEmpty(),
                status = (map["status"] as? String)?.ifBlank { STATUS_ACTIVE } ?: STATUS_ACTIVE,
                rewardBadgeTitle = (map["rewardBadgeTitle"] as? String)?.ifBlank { "🏅 সেরা কলমসৈনিক সম্মাননা" }
                    ?: "🏅 সেরা কলমসৈনিক সম্মাননা",
                createdByAdminId = (map["createdByAdminId"] as? String).orEmpty(),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }

        fun getDefaultCompetitions(): List<LiteraryCompetition> = listOf(
            LiteraryCompetition(
                id = "comp_sharad_kabyo_2026",
                title = "শারদ আকাশ ও ইচ্ছেঘুড়ি কাব্য প্রতিযোগিতা",
                theme = "বাংলার ঋতু, আকাশ ও মানুষের আশা",
                category = "কবিতা",
                description = "প্রকৃতি, শৈশবের ঘুড়ি ও মানবিক আশাবাদ নিয়ে আপনার মৌলিক কবিতা জমা দিন। সেরা কবিতাগুলো Hall of Fame ও নির্বাচিত সাহিত্যে স্থান পাবে।",
                rules = "১. কবিতা সম্পূর্ণ মৌলিক হতে হবে (কমপক্ষে ৮ লাইন)।\n২. ব্যক্তিগত ডায়েরির কোনো লেখা স্বয়ংক্রিয়ভাবে এখানে আসে না; ফর্ম পূরণ করে জমা দিতে হবে।\n৩. অ্যাডমিন অনুমোদনের পর লেখাটি ভোটিং ও প্রদর্শনের জন্য উন্মুক্ত হবে।",
                startDate = "2026-01-01",
                endDate = "2027-12-31",
                status = STATUS_ACTIVE,
                rewardBadgeTitle = "🪁 কাব্য-ইচ্ছেঘুড়ি স্বর্ণপদক",
                createdAt = 1729650000000L
            ),
            LiteraryCompetition(
                id = "comp_onugolpo_utsob_2026",
                title = "হৃদয়ের কথা — অণুগল্প ও ছোটগল্প উৎসব",
                theme = "মানুষের নীরব অনুভূতি ও জীবনের মোড়",
                category = "গল্প",
                description = "মানুষের জীবনের ছোট ছোট সুখ-দুঃখ, বন্ধুত্ব বা অপ্রত্যাশিত আলোর গল্প লিখুন।",
                rules = "১. গল্প সম্পূর্ণ মৌলিক হতে হবে (কমপক্ষে ৪০ শব্দ)।\n২. একজন লেখক প্রতিটি প্রতিযোগিতায় নিজের সেরা লেখা জমা দিতে পারবেন।\n৩. পাঠক ভোট ও অ্যাডমিন বিচারকদের মূল্যায়নে বিজয়ী নির্ধারিত হবে।",
                startDate = "2026-01-01",
                endDate = "2027-12-31",
                status = STATUS_ACTIVE,
                rewardBadgeTitle = "🏆 কথাশিল্পী সম্মাননা ব্যাজ",
                createdAt = 1729650100000L
            )
        )
    }
}

data class CompetitionSubmission(
    val id: String = "",
    val competitionId: String = "",
    val competitionTitle: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val category: String = "কবিতা",
    val content: String = "",
    val status: String = STATUS_PENDING, // "PENDING", "APPROVED", "REJECTED", "HALL_OF_FAME"
    val rankTitle: String = "", // e.g., "প্রথম স্থান 🥇", "দ্বিতীয় স্থান 🥈", "বিশেষ সম্মাননা 🌟"
    val voteCount: Int = 0,
    val submittedAt: Long = System.currentTimeMillis(),
    val approvedByAdminId: String = ""
) {
    fun isVisibleToPublic(currentUserId: String?, isAdmin: Boolean): Boolean {
        if (isAdmin) return true
        if (status == STATUS_APPROVED || status == STATUS_HALL_OF_FAME) return true
        return currentUserId != null && authorId == currentUserId
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "competitionId" to competitionId,
        "competitionTitle" to competitionTitle,
        "authorId" to authorId,
        "authorName" to authorName,
        "title" to title,
        "category" to category,
        "content" to content,
        "status" to status,
        "rankTitle" to rankTitle,
        "voteCount" to voteCount,
        "submittedAt" to submittedAt,
        "approvedByAdminId" to approvedByAdminId
    )

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
        const val STATUS_HALL_OF_FAME = "HALL_OF_FAME"

        fun fromMap(docId: String, map: Map<String, Any?>): CompetitionSubmission {
            return CompetitionSubmission(
                id = docId.ifBlank { (map["id"] as? String).orEmpty() },
                competitionId = (map["competitionId"] as? String).orEmpty(),
                competitionTitle = (map["competitionTitle"] as? String).orEmpty(),
                authorId = (map["authorId"] as? String).orEmpty(),
                authorName = (map["authorName"] as? String).orEmpty(),
                title = (map["title"] as? String).orEmpty(),
                category = (map["category"] as? String)?.ifBlank { "কবিতা" } ?: "কবিতা",
                content = (map["content"] as? String).orEmpty(),
                status = (map["status"] as? String)?.ifBlank { STATUS_PENDING } ?: STATUS_PENDING,
                rankTitle = (map["rankTitle"] as? String).orEmpty(),
                voteCount = (map["voteCount"] as? Number)?.toInt() ?: 0,
                submittedAt = (map["submittedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                approvedByAdminId = (map["approvedByAdminId"] as? String).orEmpty()
            )
        }

        fun getDefaultApprovedSubmissions(): List<CompetitionSubmission> = listOf(
            CompetitionSubmission(
                id = "sub_default_hof_1",
                competitionId = "comp_sharad_kabyo_2026",
                competitionTitle = "শারদ আকাশ ও ইচ্ছেঘুড়ি কাব্য প্রতিযোগিতা",
                authorId = "featured_poet_1",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                title = "শরতের মেঘে শব্দের ঘুড়ি",
                category = "কবিতা",
                content = "কাশফুলের ওই সাদা বনে হাওয়ার দোলা লাগে,\nনীল আকাশে ইচ্ছেঘুড়ি নতুন আশায় জাগে।\nছিঁড়ে যাওয়া সুতোর ব্যথা ভুলে আবার ওড়া,\nবাংলার এই মাটির সুরেই প্রাণের ছন্দ গড়া।",
                status = STATUS_HALL_OF_FAME,
                rankTitle = "🥇 প্রথম স্থান — Hall of Fame",
                voteCount = 42,
                submittedAt = 1729651000000L
            ),
            CompetitionSubmission(
                id = "sub_default_hof_2",
                competitionId = "comp_onugolpo_utsob_2026",
                competitionTitle = "হৃদয়ের কথা — অণুগল্প ও ছোটগল্প উৎসব",
                authorId = "featured_writer_2",
                authorName = "সাহিত্য ডেস্ক",
                title = "ডাকবাক্সের শেষ হলুদ খাম",
                category = "গল্প",
                content = "গ্রামের পুরোনো লাল ডাকবাক্সটা প্রায় অকেজো হয়ে পড়েছিল। কিন্তু পোস্টমাস্টার হরিপদবাবু প্রতিদিন সকালে একবার বাক্সটা খুলে দেখতেন। সেদিন সকালে সত্যিই একটি হলুদ খাম পাওয়া গেল—প্রাপকের জায়গায় লেখা ছিল, ‘যিনি আজও চিঠির অপেক্ষায় থাকেন’। ভেতরে ছিল এক তরুণ পাঠকের লেখা ছোট্ট একটি কৃতজ্ঞতার কবিতা।",
                status = STATUS_HALL_OF_FAME,
                rankTitle = "🌟 বিশেষ সম্মাননা — Hall of Fame",
                voteCount = 37,
                submittedAt = 1729652000000L
            )
        )
    }
}

/**
 * Deterministic vote record.
 * Document ID MUST equal `buildVoteId(competitionId, submissionId, voterUserId)`
 * so duplicate votes for the same submission by the same user are rejected both locally and by Firestore rules.
 */
data class CompetitionVote(
    val id: String = "",
    val competitionId: String = "",
    val submissionId: String = "",
    val voterUserId: String = "",
    val votedAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "competitionId" to competitionId,
        "submissionId" to submissionId,
        "voterUserId" to voterUserId,
        "votedAt" to votedAt
    )

    companion object {
        fun buildVoteId(competitionId: String, submissionId: String, voterUserId: String): String {
            return "${competitionId.trim()}_${submissionId.trim()}_${voterUserId.trim()}"
        }
    }
}

data class LiteraryBadge(
    val id: String,
    val titleBn: String,
    val descriptionBn: String,
    val emoji: String,
    val isUnlocked: Boolean,
    val isPremiumBadge: Boolean = false
)

// ============================================================================
// F. বর্তমান সদস্যপদের মধ্যেই প্রিমিয়াম (Premium Extras within Existing Membership)
// ============================================================================

enum class WorldVisualTheme(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val isPremiumOnly: Boolean,
    val headerGradientStartHex: Long,
    val headerGradientEndHex: Long,
    val accentHex: Long
) {
    CLASSIC_EMERALD(
        id = "classic_emerald",
        titleBn = "সবুজ সাহিত্য কানন (ডিফল্ট)",
        subtitleBn = "শান্ত সবুজ ও সোনালি রোদ্দুর",
        isPremiumOnly = false,
        headerGradientStartHex = 0xFF064E3BL,
        headerGradientEndHex = 0xFF0F172AL,
        accentHex = 0xFF34D399L
    ),
    CRIMSON_HEART(
        id = "crimson_heart",
        titleBn = "হৃদয়ের রক্তিম আকাশ",
        subtitleBn = "আবেগময় গোলাপি ও গভীর মেরুন",
        isPremiumOnly = false,
        headerGradientStartHex = 0xFF831843L,
        headerGradientEndHex = 0xFF0F172AL,
        accentHex = 0xFFF472B6L
    ),
    GOLDEN_TWILIGHT_PREMIUM(
        id = "golden_twilight_premium",
        titleBn = "👑 সোনালি গোধূলি ও জাদুর ঘুড়ি (প্রিমিয়াম)",
        subtitleBn = "সক্রিয় সদস্যদের জন্য রাজকীয় সোনালি থিম",
        isPremiumOnly = true,
        headerGradientStartHex = 0xFF78350FL,
        headerGradientEndHex = 0xFF1E1B4BL,
        accentHex = 0xFFFBBF24L
    ),
    RAINBOW_STARLIGHT_PREMIUM(
        id = "rainbow_starlight_premium",
        titleBn = "🌈 সপ্তবর্ণ রংধনু ও নক্ষত্রলোক (প্রিমিয়াম)",
        subtitleBn = "সক্রিয় সদস্যদের জন্য রংধনু ও তারার বিশেষ আভা",
        isPremiumOnly = true,
        headerGradientStartHex = 0xFF3B0764L,
        headerGradientEndHex = 0xFF0F172AL,
        accentHex = 0xFFC084FCL
    );

    companion object {
        fun fromId(id: String): WorldVisualTheme =
            entries.firstOrNull { it.id == id } ?: CLASSIC_EMERALD
    }
}

data class PersonalLiteraryStatistics(
    val totalDiaryEntries: Int = 0,
    val totalDiaryWords: Int = 0,
    val totalMoodNotes: Int = 0,
    val favoriteMoodTitle: String = "আনন্দ",
    val futureLettersTotal: Int = 0,
    val futureLettersUnlocked: Int = 0,
    val treeStageTitle: String = "সাহিত্য অঙ্কুর",
    val totalPoints: Int = 0,
    val completedMissionsCount: Int = 0,
    val competitionsJoinedCount: Int = 0,
    val earnedBadgesCount: Int = 0
)

object HeartAndSuccessDateUtil {
    const val TIMEZONE_KOLKATA = "Asia/Kolkata"

    fun getTodayDateStringKolkata(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(TIMEZONE_KOLKATA)
        return sdf.format(Date(nowMillis))
    }

    fun getCurrentWeekKeyKolkata(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(TIMEZONE_KOLKATA), Locale.US)
        cal.timeInMillis = nowMillis
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun getFutureDateStringKolkata(daysAhead: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(TIMEZONE_KOLKATA), Locale.US)
        cal.timeInMillis = nowMillis
        cal.add(Calendar.DAY_OF_YEAR, daysAhead.coerceAtLeast(1))
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(TIMEZONE_KOLKATA)
        return sdf.format(cal.time)
    }
}
