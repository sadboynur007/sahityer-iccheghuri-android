package com.example.service

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * ৪টি ডিজিটাল অ্যাচিভমেন্ট ব্যাজের সংজ্ঞা (Digital Achievement Badges)
 */
enum class ReadingBadgeType(
    val id: String,
    val titleBn: String,
    val descriptionBn: String,
    val unlockConditionBn: String,
    val targetCount: Int,
    val iconEmoji: String,
    val officialColorHex: String
) {
    BOIPOKA(
        id = "boipoka_7",
        titleBn = "বইপোকা",
        descriptionBn = "নিয়মিত সাহিত্যপাঠের প্রথম মাইলফলক অর্জন করেছেন। প্রতিদিন সাহিত্যের পাতায় আপনার এই বিচরণ অনন্য!",
        unlockConditionBn = "টানা ৭ দিনের Reading Streak",
        targetCount = 7,
        iconEmoji = "🐛📖",
        officialColorHex = "#219653" // Official Green
    ),
    SAHITYA_RASIK(
        id = "sahitya_rasik_15",
        titleBn = "সাহিত্যরসিক",
        descriptionBn = "টানা পনেরো দিন ধরে বাংলা কবিতা ও গল্পের রস আস্বাদন করে আপনি একজন প্রকৃত সাহিত্যরসিকের পরিচয় দিয়েছেন।",
        unlockConditionBn = "টানা ১৫ দিনের Reading Streak",
        targetCount = 15,
        iconEmoji = "🎭📚",
        officialColorHex = "#7136B5" // Official Purple
    ),
    SAHITYA_SAMRAT(
        id = "sahitya_samrat_30",
        titleBn = "সাহিত্য সম্রাট",
        descriptionBn = "টানা ত্রিশ দিনের অবিচ্ছিন্ন পাঠাভ্যাস! সাহিত্যের ইচ্ছেঘুড়ির ভুবনে আপনি এক গর্বিত সাহিত্য সম্রাট।",
        unlockConditionBn = "টানা ৩০ দিনের Reading Streak",
        targetCount = 30,
        iconEmoji = "👑🏆",
        officialColorHex = "#C18A16" // Official Golden
    ),
    NISHACHAR_PATHOK(
        id = "nishachar_pathok_3",
        titleBn = "নিশাচর পাঠক",
        descriptionBn = "নিঝুম মধ্যরাতে (রাত ১২টা থেকে ভোর ৪টা) নীরবে সাহিত্যের গভীরে ডুব দেওয়ার অনন্য স্বীকৃতি।",
        unlockConditionBn = "রাত ১২টা থেকে ভোর ৪টার মধ্যে অন্তত ৩টি সফল Reading Session",
        targetCount = 3,
        iconEmoji = "🌙🦉",
        officialColorHex = "#168BCB" // Official Sky Blue
    );

    companion object {
        @JvmStatic
        fun fromId(id: String): ReadingBadgeType? = entries.find { it.id == id }
    }
}

/**
 * প্রতিটি ব্যাজের বর্তমান অবস্থা (Locked / Unlocked, Progress, Unlock Date, Profile Status)
 */
data class BadgeStatusItem(
    val badge: ReadingBadgeType,
    val isUnlocked: Boolean,
    val unlockDateBn: String,
    val unlockDateIso: String,
    val isAddedToProfile: Boolean,
    val currentProgress: Int,
    val targetProgress: Int
) {
    val progressFraction: Float
        get() = if (targetProgress <= 0) 1f else (currentProgress.toFloat() / targetProgress.toFloat()).coerceIn(0f, 1f)
}

/**
 * স্ট্রিক ও ব্যাজের সামগ্রিক স্ন্যাপশট (UI ও প্রোফাইল প্রদর্শনের জন্য)
 */
data class StreakSnapshot(
    val ownerUid: String = StreakManager.DEFAULT_LOCAL_UID,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastReadDate: String = "",
    val streakFreezeAvailable: Boolean = true,
    val streakFreezeMonth: String = "",
    val streakFreezeUsedDate: String = "",
    val totalReadingDays: Int = 0,
    val totalReadingSeconds: Long = 0L,
    val todayReadingSeconds: Int = 0,
    val todayCompleted: Boolean = false,
    val lateNightReadingCount: Int = 0,
    val badges: List<BadgeStatusItem> = emptyList(),
    val newlyUnlockedBadge: BadgeStatusItem? = null
) {
    val todayProgressFraction: Float
        get() = (todayReadingSeconds.toFloat() / StreakManager.READING_THRESHOLD_SECONDS.toFloat()).coerceIn(0f, 1f)

    val remainingSecondsToday: Int
        get() = (StreakManager.READING_THRESHOLD_SECONDS - todayReadingSeconds).coerceAtLeast(0)

    val nextStreakBadge: BadgeStatusItem?
        get() {
            val streakBadges = badges.filter {
                it.badge == ReadingBadgeType.BOIPOKA ||
                    it.badge == ReadingBadgeType.SAHITYA_RASIK ||
                    it.badge == ReadingBadgeType.SAHITYA_SAMRAT
            }
            return streakBadges.firstOrNull { !it.isUnlocked }
        }

    val daysRemainingForNextBadge: Int
        get() {
            val next = nextStreakBadge ?: return 0
            return (next.targetProgress - currentStreak).coerceAtLeast(0)
        }
}

/**
 * সম্পূর্ণ Offline-First Daily Reading Streak & Digital Achievement Badge Manager.
 * Strictly isolated per User UID (`ownerUid`) so User A's streak and badges are never visible to User B.
 * Storage: SharedPreferences + org.json.JSONObject + org.json.JSONArray
 * Java & Kotlin Interoperable (@JvmStatic / @JvmOverloads).
 */
class StreakManager @JvmOverloads constructor(
    context: Context,
    private val prefsName: String = PREFS_NAME,
    private val timeZone: TimeZone = TimeZone.getDefault()
) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    @Volatile
    private var explicitActiveUid: String? = null

    private val _snapshotFlow = MutableStateFlow(loadSnapshotInternal())
    val snapshotFlow: StateFlow<StreakSnapshot> = _snapshotFlow.asStateFlow()

    init {
        refreshMonthAndStreakState()
    }

    /**
     * সক্রিয় ব্যবহারকারীর UID নির্ধারণ করে (Login / Logout / Account Switch-এর সময় কল করা হয়)।
     */
    @Synchronized
    fun setActiveUserUid(uid: String?) {
        val cleaned = uid?.trim()?.takeIf { it.isNotEmpty() }
        explicitActiveUid = cleaned
        if (cleaned != null) {
            prefs.edit().putString(KEY_LAST_ACTIVE_UID, cleaned).apply()
        } else {
            prefs.edit().remove(KEY_LAST_ACTIVE_UID).apply()
        }
        _snapshotFlow.value = loadSnapshotInternal()
    }

    /**
     * বর্তমান সক্রিয় ব্যবহারকারীর UID রিটার্ন করে।
     */
    fun getActiveUserUid(): String {
        explicitActiveUid?.takeIf { it.isNotBlank() }?.let { return it }
        val firebaseUid = runCatching {
            FirebaseAuth.getInstance().currentUser?.uid?.trim()
        }.getOrNull()
        if (!firebaseUid.isNullOrBlank()) {
            return firebaseUid
        }
        val savedUid = prefs.getString(KEY_LAST_ACTIVE_UID, null)?.trim()
        if (!savedUid.isNullOrBlank()) {
            return savedUid
        }
        return DEFAULT_LOCAL_UID
    }

    /**
     * বর্তমান স্ট্রিক ও ব্যাজের সর্বশেষ স্ন্যাপশট রিটার্ন করে।
     */
    fun getSnapshot(): StreakSnapshot {
        return _snapshotFlow.value
    }

    /**
     * মাস পরিবর্তন বা দিন পরিবর্তনের সাথে সাথে Streak Freeze Eligibility এবং Missed Day যাচাই করে।
     */
    @Synchronized
    @JvmOverloads
    fun refreshMonthAndStreakState(nowMillis: Long = System.currentTimeMillis()): StreakSnapshot {
        val activeUid = getActiveUserUid()
        val stateJson = readStateJsonSafe(activeUid)
        val todayIso = formatDateIso(nowMillis)
        val currentMonthIso = formatMonthIso(nowMillis)

        var currentStreak = stateJson.optInt(KEY_CURRENT_STREAK, 0).coerceAtLeast(0)
        var longestStreak = stateJson.optInt(KEY_LONGEST_STREAK, 0).coerceAtLeast(currentStreak)
        val lastReadDate = stateJson.optString(KEY_LAST_READ_DATE, "")
        var freezeAvailable = stateJson.optBoolean(KEY_STREAK_FREEZE_AVAILABLE, true)
        var freezeMonth = stateJson.optString(KEY_STREAK_FREEZE_MONTH, "")
        var freezeUsedDate = stateJson.optString(KEY_STREAK_FREEZE_USED_DATE, "")

        // ১. নতুন মাস শুরু হলে স্বয়ংক্রিয়ভাবে মাসিক ১টি Free Streak Freeze রিসেট হবে
        if (freezeMonth != currentMonthIso) {
            freezeMonth = currentMonthIso
            freezeAvailable = true
            stateJson.put(KEY_STREAK_FREEZE_MONTH, freezeMonth)
            stateJson.put(KEY_STREAK_FREEZE_AVAILABLE, true)
        }

        // ২. অন্য দিন শুরু হলে আজকের সেকেন্ড কাউন্টার রিসেট হবে (যদি আজকের দিন ইতিমধ্যে শেষ না হয়ে থাকে)
        val recordedTodayDate = stateJson.optString(KEY_TODAY_DATE, "")
        if (recordedTodayDate != todayIso) {
            stateJson.put(KEY_TODAY_DATE, todayIso)
            stateJson.put(KEY_TODAY_READING_SECONDS, if (lastReadDate == todayIso) READING_THRESHOLD_SECONDS else 0)
        }

        // ৩. পূর্ববর্তী পাঠের তারিখের সাথে আজকের তারিখের ব্যবধান পরীক্ষা (Missed Day & Freeze Logic)
        if (lastReadDate.isNotBlank() && lastReadDate != todayIso) {
            val daysGap = daysBetweenIsoDates(lastReadDate, todayIso)
            if (daysGap == 2) {
                // ঠিক ১ দিন পড়া মিস হয়েছে -> যদি এই মাসে Freeze উপলব্ধ থাকে, তবে স্ট্রিক সুরক্ষিত থাকবে
                val missedDateIso = addDaysToIsoDate(lastReadDate, 1)
                if (freezeUsedDate != missedDateIso) {
                    if (freezeAvailable) {
                        freezeAvailable = false
                        freezeUsedDate = missedDateIso
                        stateJson.put(KEY_STREAK_FREEZE_AVAILABLE, false)
                        stateJson.put(KEY_STREAK_FREEZE_USED_DATE, freezeUsedDate)
                    } else {
                        currentStreak = 0
                        stateJson.put(KEY_CURRENT_STREAK, 0)
                    }
                }
            } else if (daysGap > 2) {
                // ১ দিনের বেশি অনুপস্থিত থাকলে স্ট্রিক ০ থেকে নতুন করে শুরু হবে
                currentStreak = 0
                stateJson.put(KEY_CURRENT_STREAK, 0)
            }
        }

        if (currentStreak > longestStreak) {
            longestStreak = currentStreak
            stateJson.put(KEY_LONGEST_STREAK, longestStreak)
        }

        stateJson.put(KEY_OWNER_UID, activeUid)
        writeStateJsonSafe(activeUid, stateJson)
        val updated = buildSnapshotFromJson(activeUid, stateJson, nowMillis)
        _snapshotFlow.value = updated
        return updated
    }

    /**
     * ব্যবহারকারী কোনো গল্প, কবিতা বা উপন্যাস পড়ার সময় পঠিত সেকেন্ড যোগ করে।
     * দিনে মোট ৪৫ সেকেন্ড পূর্ণ হলেই সেই দিনের Reading Session সম্পন্ন হবে।
     * একই দিনে একাধিকবার পড়লে বা একাধিক Reader Screen ব্যবহার করলেও Double Counting হবে না।
     */
    @Synchronized
    @JvmOverloads
    fun recordReadingSessionSeconds(
        addedSeconds: Int,
        storyId: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): StreakSnapshot {
        if (addedSeconds <= 0) return refreshMonthAndStreakState(nowMillis)

        refreshMonthAndStreakState(nowMillis)
        val activeUid = getActiveUserUid()
        val stateJson = readStateJsonSafe(activeUid)
        val todayIso = formatDateIso(nowMillis)
        val currentMonthIso = formatMonthIso(nowMillis)

        // মোট পঠিত সময় ও আজকের পঠিত সময় বৃদ্ধি
        val prevTotalSeconds = stateJson.optLong(KEY_TOTAL_READING_SECONDS, 0L).coerceAtLeast(0L)
        val newTotalSeconds = prevTotalSeconds + addedSeconds.toLong()
        stateJson.put(KEY_TOTAL_READING_SECONDS, newTotalSeconds)

        val prevTodayDate = stateJson.optString(KEY_TODAY_DATE, "")
        val prevTodaySeconds = if (prevTodayDate == todayIso) {
            stateJson.optInt(KEY_TODAY_READING_SECONDS, 0).coerceAtLeast(0)
        } else {
            0
        }
        val newTodaySeconds = (prevTodaySeconds + addedSeconds).coerceAtMost(86400)
        stateJson.put(KEY_TODAY_DATE, todayIso)
        stateJson.put(KEY_TODAY_READING_SECONDS, newTodaySeconds)

        var currentStreak = stateJson.optInt(KEY_CURRENT_STREAK, 0).coerceAtLeast(0)
        var longestStreak = stateJson.optInt(KEY_LONGEST_STREAK, 0).coerceAtLeast(currentStreak)
        val lastReadDate = stateJson.optString(KEY_LAST_READ_DATE, "")
        var totalReadingDays = stateJson.optInt(KEY_TOTAL_READING_DAYS, 0).coerceAtLeast(0)
        var freezeAvailable = stateJson.optBoolean(KEY_STREAK_FREEZE_AVAILABLE, true)
        val freezeUsedDate = stateJson.optString(KEY_STREAK_FREEZE_USED_DATE, "")

        // ৪৫ সেকেন্ড পূর্ণ হলে দিনের স্ট্রিক সম্পন্ন (দিনে সর্বোচ্চ ১ বার গণনা)
        if (newTodaySeconds >= READING_THRESHOLD_SECONDS && lastReadDate != todayIso) {
            if (lastReadDate.isBlank()) {
                currentStreak = 1
            } else {
                val gap = daysBetweenIsoDates(lastReadDate, todayIso)
                when {
                    gap == 1 -> {
                        currentStreak += 1
                    }
                    gap == 2 -> {
                        val missedDateIso = addDaysToIsoDate(lastReadDate, 1)
                        if (freezeUsedDate == missedDateIso) {
                            currentStreak += 1
                        } else if (freezeAvailable) {
                            freezeAvailable = false
                            stateJson.put(KEY_STREAK_FREEZE_AVAILABLE, false)
                            stateJson.put(KEY_STREAK_FREEZE_MONTH, currentMonthIso)
                            stateJson.put(KEY_STREAK_FREEZE_USED_DATE, missedDateIso)
                            currentStreak += 1
                        } else {
                            currentStreak = 1
                        }
                    }
                    else -> {
                        currentStreak = 1
                    }
                }
            }

            if (currentStreak > longestStreak) {
                longestStreak = currentStreak
            }
            totalReadingDays += 1

            stateJson.put(KEY_CURRENT_STREAK, currentStreak)
            stateJson.put(KEY_LONGEST_STREAK, longestStreak)
            stateJson.put(KEY_LAST_READ_DATE, todayIso)
            stateJson.put(KEY_TOTAL_READING_DAYS, totalReadingDays)
        }

        // নিশাচর পাঠক ট্র্যাকিং: রাত ১২টা (00:00) থেকে ভোর ৪টা (03:59)-এর মধ্যে ৪৫+ সেকেন্ডের সফল সেশন
        if (newTodaySeconds >= READING_THRESHOLD_SECONDS && isLateNightHour(nowMillis)) {
            val lateNightDatesArr = stateJson.optJSONArray(KEY_LATE_NIGHT_DATES) ?: JSONArray()
            val sessionKey = if (storyId.isNotBlank()) "${todayIso}_$storyId" else todayIso
            var alreadyRecordedForKey = false
            for (i in 0 until lateNightDatesArr.length()) {
                if (lateNightDatesArr.optString(i) == sessionKey) {
                    alreadyRecordedForKey = true
                    break
                }
            }
            if (!alreadyRecordedForKey && addedSeconds >= READING_THRESHOLD_SECONDS) {
                lateNightDatesArr.put(sessionKey)
                stateJson.put(KEY_LATE_NIGHT_DATES, lateNightDatesArr)
                stateJson.put(KEY_LATE_NIGHT_COUNT, lateNightDatesArr.length())
            } else if (!alreadyRecordedForKey && prevTodaySeconds < READING_THRESHOLD_SECONDS && newTodaySeconds >= READING_THRESHOLD_SECONDS) {
                lateNightDatesArr.put(sessionKey)
                stateJson.put(KEY_LATE_NIGHT_DATES, lateNightDatesArr)
                stateJson.put(KEY_LATE_NIGHT_COUNT, lateNightDatesArr.length())
            }
        }

        // ব্যাজ আনলক যাচাইকরণ (৭, ১৫, ৩০ দিন এবং নিশাচর পাঠক ৩টি সেশন)
        evaluateAndUnlockBadges(stateJson, nowMillis)

        stateJson.put(KEY_OWNER_UID, activeUid)
        writeStateJsonSafe(activeUid, stateJson)
        val updated = buildSnapshotFromJson(activeUid, stateJson, nowMillis)
        _snapshotFlow.value = updated
        return updated
    }

    /**
     * নতুন আনলক হওয়া ব্যাজটি প্রোফাইলে যুক্ত করার বাটন ("প্রোফাইলে যুক্ত করুন") হ্যান্ডলার।
     */
    @Synchronized
    fun addBadgeToProfile(badgeId: String): StreakSnapshot {
        val activeUid = getActiveUserUid()
        val stateJson = readStateJsonSafe(activeUid)
        val unlockedObj = stateJson.optJSONObject(KEY_UNLOCKED_BADGES) ?: JSONObject()
        val badgeEntry = unlockedObj.optJSONObject(badgeId) ?: JSONObject()
        badgeEntry.put("addedToProfile", true)
        unlockedObj.put(badgeId, badgeEntry)
        stateJson.put(KEY_UNLOCKED_BADGES, unlockedObj)

        markBadgeNotificationSeenInternal(stateJson, badgeId)
        writeStateJsonSafe(activeUid, stateJson)

        val updated = buildSnapshotFromJson(activeUid, stateJson, System.currentTimeMillis())
        _snapshotFlow.value = updated
        return updated
    }

    /**
     * ব্যাজ আনলক ডায়ালগের "পরে দেখুন" বাটন হ্যান্ডলার — যাতে একই ব্যাজের ডায়ালগ বারবার না দেখায়।
     */
    @Synchronized
    fun dismissBadgeUnlockDialog(badgeId: String): StreakSnapshot {
        val activeUid = getActiveUserUid()
        val stateJson = readStateJsonSafe(activeUid)
        markBadgeNotificationSeenInternal(stateJson, badgeId)
        writeStateJsonSafe(activeUid, stateJson)

        val updated = buildSnapshotFromJson(activeUid, stateJson, System.currentTimeMillis())
        _snapshotFlow.value = updated
        return updated
    }

    private fun markBadgeNotificationSeenInternal(stateJson: JSONObject, badgeId: String) {
        val notifiedArr = stateJson.optJSONArray(KEY_NOTIFIED_BADGES) ?: JSONArray()
        var exists = false
        for (i in 0 until notifiedArr.length()) {
            if (notifiedArr.optString(i) == badgeId) {
                exists = true
                break
            }
        }
        if (!exists) {
            notifiedArr.put(badgeId)
        }
        stateJson.put(KEY_NOTIFIED_BADGES, notifiedArr)
    }

    private fun evaluateAndUnlockBadges(stateJson: JSONObject, nowMillis: Long) {
        val currentStreak = stateJson.optInt(KEY_CURRENT_STREAK, 0)
        val longestStreak = stateJson.optInt(KEY_LONGEST_STREAK, 0).coerceAtLeast(currentStreak)
        val lateNightCount = stateJson.optInt(KEY_LATE_NIGHT_COUNT, 0)
        val unlockedObj = stateJson.optJSONObject(KEY_UNLOCKED_BADGES) ?: JSONObject()
        val todayIso = formatDateIso(nowMillis)
        val todayBn = formatDateBengali(nowMillis)

        fun unlockIfEligible(badge: ReadingBadgeType, eligible: Boolean) {
            if (eligible && !unlockedObj.has(badge.id)) {
                val entry = JSONObject().apply {
                    put("id", badge.id)
                    put("titleBn", badge.titleBn)
                    put("unlockDateIso", todayIso)
                    put("unlockDateBn", todayBn)
                    put("addedToProfile", true)
                }
                unlockedObj.put(badge.id, entry)
            }
        }

        unlockIfEligible(ReadingBadgeType.BOIPOKA, longestStreak >= ReadingBadgeType.BOIPOKA.targetCount)
        unlockIfEligible(ReadingBadgeType.SAHITYA_RASIK, longestStreak >= ReadingBadgeType.SAHITYA_RASIK.targetCount)
        unlockIfEligible(ReadingBadgeType.SAHITYA_SAMRAT, longestStreak >= ReadingBadgeType.SAHITYA_SAMRAT.targetCount)
        unlockIfEligible(ReadingBadgeType.NISHACHAR_PATHOK, lateNightCount >= ReadingBadgeType.NISHACHAR_PATHOK.targetCount)

        stateJson.put(KEY_UNLOCKED_BADGES, unlockedObj)
    }

    private fun loadSnapshotInternal(): StreakSnapshot {
        val activeUid = getActiveUserUid()
        val stateJson = readStateJsonSafe(activeUid)
        return buildSnapshotFromJson(activeUid, stateJson, System.currentTimeMillis())
    }

    private fun buildSnapshotFromJson(uid: String, stateJson: JSONObject, nowMillis: Long): StreakSnapshot {
        val todayIso = formatDateIso(nowMillis)
        val currentStreak = stateJson.optInt(KEY_CURRENT_STREAK, 0).coerceAtLeast(0)
        val longestStreak = stateJson.optInt(KEY_LONGEST_STREAK, 0).coerceAtLeast(currentStreak)
        val lastReadDate = stateJson.optString(KEY_LAST_READ_DATE, "")
        val freezeAvailable = stateJson.optBoolean(KEY_STREAK_FREEZE_AVAILABLE, true)
        val freezeMonth = stateJson.optString(KEY_STREAK_FREEZE_MONTH, formatMonthIso(nowMillis))
        val freezeUsedDate = stateJson.optString(KEY_STREAK_FREEZE_USED_DATE, "")
        val totalDays = stateJson.optInt(KEY_TOTAL_READING_DAYS, 0).coerceAtLeast(0)
        val totalSeconds = stateJson.optLong(KEY_TOTAL_READING_SECONDS, 0L).coerceAtLeast(0L)
        val lateNightCount = stateJson.optInt(KEY_LATE_NIGHT_COUNT, 0).coerceAtLeast(0)

        val recordedTodayDate = stateJson.optString(KEY_TODAY_DATE, "")
        val rawTodaySeconds = if (recordedTodayDate == todayIso) {
            stateJson.optInt(KEY_TODAY_READING_SECONDS, 0).coerceAtLeast(0)
        } else {
            0
        }
        val todayCompleted = (lastReadDate == todayIso) || (rawTodaySeconds >= READING_THRESHOLD_SECONDS)
        val effectiveTodaySeconds = if (todayCompleted) {
            rawTodaySeconds.coerceAtLeast(READING_THRESHOLD_SECONDS)
        } else {
            rawTodaySeconds
        }

        val unlockedObj = stateJson.optJSONObject(KEY_UNLOCKED_BADGES) ?: JSONObject()
        val notifiedArr = stateJson.optJSONArray(KEY_NOTIFIED_BADGES) ?: JSONArray()
        val notifiedSet = mutableSetOf<String>()
        for (i in 0 until notifiedArr.length()) {
            notifiedSet.add(notifiedArr.optString(i))
        }

        val badgeItems = ReadingBadgeType.entries.map { badgeType ->
            val entry = unlockedObj.optJSONObject(badgeType.id)
            val isUnlocked = entry != null
            val progressVal = when (badgeType) {
                ReadingBadgeType.NISHACHAR_PATHOK -> lateNightCount.coerceAtMost(badgeType.targetCount)
                else -> (if (isUnlocked) badgeType.targetCount else currentStreak.coerceAtMost(badgeType.targetCount))
            }
            BadgeStatusItem(
                badge = badgeType,
                isUnlocked = isUnlocked,
                unlockDateBn = entry?.optString("unlockDateBn", "") ?: "",
                unlockDateIso = entry?.optString("unlockDateIso", "") ?: "",
                isAddedToProfile = entry?.optBoolean("addedToProfile", true) ?: false,
                currentProgress = progressVal,
                targetProgress = badgeType.targetCount
            )
        }

        val pendingPopupBadge = badgeItems.firstOrNull { it.isUnlocked && !notifiedSet.contains(it.badge.id) }

        return StreakSnapshot(
            ownerUid = uid,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            lastReadDate = lastReadDate,
            streakFreezeAvailable = freezeAvailable,
            streakFreezeMonth = freezeMonth,
            streakFreezeUsedDate = freezeUsedDate,
            totalReadingDays = totalDays,
            totalReadingSeconds = totalSeconds,
            todayReadingSeconds = effectiveTodaySeconds,
            todayCompleted = todayCompleted,
            lateNightReadingCount = lateNightCount,
            badges = badgeItems,
            newlyUnlockedBadge = pendingPopupBadge
        )
    }

    private fun primaryKeyForUid(uid: String): String = "${KEY_ROOT_V2_PREFIX}${uid}_json"
    private fun backupKeyForUid(uid: String): String = "${KEY_ROOT_V2_PREFIX}${uid}_backup_json"

    private fun readStateJsonSafe(uid: String = getActiveUserUid()): JSONObject {
        val cleanUid = uid.trim().ifEmpty { DEFAULT_LOCAL_UID }
        val primaryKey = primaryKeyForUid(cleanUid)
        val backupKey = backupKeyForUid(cleanUid)

        val raw = prefs.getString(primaryKey, null)
        if (!raw.isNullOrBlank()) {
            try {
                return JSONObject(raw)
            } catch (_: Exception) {
                // Primary JSON corrupted -> try backup key
            }
        }
        val backupRaw = prefs.getString(backupKey, null)
        if (!backupRaw.isNullOrBlank()) {
            try {
                return JSONObject(backupRaw)
            } catch (_: Exception) {
                // Fall through
            }
        }

        // One-time non-destructive migration from legacy v1 streak state
        if (!prefs.getBoolean(KEY_V1_MIGRATED_FLAG, false)) {
            val legacyRaw = prefs.getString(KEY_ROOT_JSON, null)
                ?: prefs.getString(KEY_BACKUP_JSON, null)
            if (!legacyRaw.isNullOrBlank()) {
                try {
                    val migratedObj = JSONObject(legacyRaw)
                    migratedObj.put(KEY_OWNER_UID, cleanUid)
                    writeStateJsonSafe(cleanUid, migratedObj)
                    prefs.edit().putBoolean(KEY_V1_MIGRATED_FLAG, true).apply()
                    return migratedObj
                } catch (_: Exception) {
                    // Ignore malformed legacy state
                }
            }
            prefs.edit().putBoolean(KEY_V1_MIGRATED_FLAG, true).apply()
        }

        return JSONObject().apply {
            put(KEY_OWNER_UID, cleanUid)
        }
    }

    private fun writeStateJsonSafe(uid: String, json: JSONObject) {
        val cleanUid = uid.trim().ifEmpty { DEFAULT_LOCAL_UID }
        json.put(KEY_OWNER_UID, cleanUid)
        val serialized = json.toString()
        prefs.edit()
            .putString(primaryKeyForUid(cleanUid), serialized)
            .putString(backupKeyForUid(cleanUid), serialized)
            .putBoolean(KEY_V1_MIGRATED_FLAG, true)
            .apply()
    }

    fun formatDateIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(Date(millis))
    }

    fun formatMonthIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(Date(millis))
    }

    fun formatDateBengali(millis: Long): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH))
        val monthNamesBn = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val month = monthNamesBn[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = toBengaliDigits(cal.get(Calendar.YEAR))
        return "$day $month $year"
    }

    fun isLateNightHour(millis: Long): Boolean {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour in 0..3
    }

    fun daysBetweenIsoDates(startIso: String, endIso: String): Int {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                this.timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val d1 = sdf.parse(startIso)?.time ?: return 0
            val d2 = sdf.parse(endIso)?.time ?: return 0
            ((d2 - d1) / 86_400_000L).toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun addDaysToIsoDate(baseIso: String, daysToAdd: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                this.timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = sdf.parse(baseIso) ?: return baseIso
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, daysToAdd)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            baseIso
        }
    }

    companion object {
        const val PREFS_NAME = "sahityer_iccheghuri_reading_streak_prefs"
        const val READING_THRESHOLD_SECONDS = 45
        const val DEFAULT_LOCAL_UID = "guest_local"

        private const val KEY_ROOT_JSON = "streak_state_v1_json"
        private const val KEY_BACKUP_JSON = "streak_state_v1_backup_json"
        private const val KEY_ROOT_V2_PREFIX = "streak_state_v2_"
        private const val KEY_V1_MIGRATED_FLAG = "streak_state_v1_migrated_to_v2"
        private const val KEY_LAST_ACTIVE_UID = "streak_last_active_uid"

        private const val KEY_OWNER_UID = "ownerUid"
        private const val KEY_CURRENT_STREAK = "currentStreak"
        private const val KEY_LONGEST_STREAK = "longestStreak"
        private const val KEY_LAST_READ_DATE = "lastReadDate"
        private const val KEY_STREAK_FREEZE_AVAILABLE = "streakFreezeAvailable"
        private const val KEY_STREAK_FREEZE_MONTH = "streakFreezeMonth"
        private const val KEY_STREAK_FREEZE_USED_DATE = "streakFreezeUsedDate"
        private const val KEY_TOTAL_READING_DAYS = "totalReadingDays"
        private const val KEY_TOTAL_READING_SECONDS = "totalReadingSeconds"
        private const val KEY_TODAY_DATE = "todayDate"
        private const val KEY_TODAY_READING_SECONDS = "todayReadingSeconds"
        private const val KEY_LATE_NIGHT_COUNT = "lateNightReadingCount"
        private const val KEY_LATE_NIGHT_DATES = "lateNightSessionKeys"
        private const val KEY_UNLOCKED_BADGES = "unlockedBadges"
        private const val KEY_NOTIFIED_BADGES = "notifiedBadges"

        @Volatile
        private var INSTANCE: StreakManager? = null

        @JvmStatic
        fun getInstance(context: Context): StreakManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: StreakManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        @JvmStatic
        fun toBengaliDigits(value: Int): String = toBengaliDigits(value.toString())

        @JvmStatic
        fun toBengaliDigits(input: String): String {
            val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
            val sb = StringBuilder(input.length)
            for (ch in input) {
                if (ch in '0'..'9') {
                    sb.append(map[ch - '0'])
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }
    }
}
