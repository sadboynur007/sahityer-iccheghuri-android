package com.example.data.repository

import android.content.SharedPreferences
import com.example.data.model.CompetitionSubmission
import com.example.data.model.CompetitionVote
import com.example.data.model.FeaturedLiterature
import com.example.data.model.FutureSelfLetter
import com.example.data.model.HeartAndSuccessDateUtil
import com.example.data.model.LiteraryBadge
import com.example.data.model.LiteraryCompetition
import com.example.data.model.LiteraryMission
import com.example.data.model.LiteraryTreeProgress
import com.example.data.model.MissionActionType
import com.example.data.model.MoodCuratedItem
import com.example.data.model.MoodType
import com.example.data.model.PersonalLiteraryStatistics
import com.example.data.model.PrivateDiaryEntry
import com.example.data.model.PrivateMoodNote
import com.example.data.model.TreeStage
import com.example.data.model.User
import com.example.data.model.WorldVisualTheme
import com.example.data.model.Writing
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * ❤️ হৃদয়ের জগৎ + 🪁 সাফল্যের জগৎ — Free-First Manager (v1.2.29+31)
 *
 * - Zero paid services, zero Cloud Functions, zero background polling listeners.
 * - Strict owner isolation (`ownerId`) for Private Diary, Mood Notes, and Future Letters.
 * - Deterministic idempotency for daily/weekly missions and duplicate vote prevention.
 * - Reuses existing `User.isMembershipActive()` & `User.isAdminUser()` for premium extras.
 */
class HeartAndSuccessManager(
    private val prefs: SharedPreferences?,
    private val ensureFirebaseInit: () -> Boolean = { false }
) {
    companion object {
        private const val KEY_PRIVATE_DIARY_PREFIX = "hs_private_diary_v1_"
        private const val KEY_PRIVATE_MOOD_NOTES_PREFIX = "hs_private_mood_notes_v1_"
        private const val KEY_FUTURE_LETTERS_PREFIX = "hs_future_letters_v1_"
        private const val KEY_TREE_POINTS_PREFIX = "hs_tree_points_v1_"
        private const val KEY_CLAIMED_MISSIONS_PREFIX = "hs_claimed_missions_v1_"
        private const val KEY_COMPLETED_ACTIONS_PREFIX = "hs_completed_actions_v1_"
        private const val KEY_DAILY_ACTION_SPAM_GUARD_PREFIX = "hs_daily_action_guard_v1_"
        private const val KEY_SELECTED_THEME_PREFIX = "hs_selected_theme_v1_"
        private const val KEY_COMPETITIONS_CACHE = "hs_competitions_cache_v1"
        private const val KEY_SUBMISSIONS_CACHE = "hs_comp_submissions_cache_v1"
        private const val KEY_USER_VOTES_PREFIX = "hs_user_votes_v1_"

        const val COLLECTION_COMPETITIONS = "literary_competitions"
        const val COLLECTION_COMPETITION_SUBMISSIONS = "competition_submissions"
        const val COLLECTION_COMPETITION_VOTES = "competition_votes"

        private const val LOCAL_GUEST_OWNER = "local_device_owner"
    }

    // In-memory fallback stores for unit testing or when SharedPreferences is null
    private val memoryStore = mutableMapOf<String, String>()
    private val diaryMemoryStore = mutableMapOf<String, List<PrivateDiaryEntry>>()
    private val moodNotesMemoryStore = mutableMapOf<String, List<PrivateMoodNote>>()
    private val futureLettersMemoryStore = mutableMapOf<String, List<FutureSelfLetter>>()

    private val _selectedMood = MutableStateFlow(MoodType.JOY)
    val selectedMood: StateFlow<MoodType> = _selectedMood.asStateFlow()

    private val _privateMoodNotes = MutableStateFlow<List<PrivateMoodNote>>(emptyList())
    val privateMoodNotes: StateFlow<List<PrivateMoodNote>> = _privateMoodNotes.asStateFlow()

    private val _privateDiaryEntries = MutableStateFlow<List<PrivateDiaryEntry>>(emptyList())
    val privateDiaryEntries: StateFlow<List<PrivateDiaryEntry>> = _privateDiaryEntries.asStateFlow()

    private val _futureLetters = MutableStateFlow<List<FutureSelfLetter>>(emptyList())
    val futureLetters: StateFlow<List<FutureSelfLetter>> = _futureLetters.asStateFlow()

    private val _treeProgress = MutableStateFlow(LiteraryTreeProgress())
    val treeProgress: StateFlow<LiteraryTreeProgress> = _treeProgress.asStateFlow()

    private val _claimedMissionKeys = MutableStateFlow<Set<String>>(emptySet())
    val claimedMissionKeys: StateFlow<Set<String>> = _claimedMissionKeys.asStateFlow()

    private val _completedActionKeys = MutableStateFlow<Set<String>>(emptySet())
    val completedActionKeys: StateFlow<Set<String>> = _completedActionKeys.asStateFlow()

    private val _competitions = MutableStateFlow(LiteraryCompetition.getDefaultCompetitions())
    val competitions: StateFlow<List<LiteraryCompetition>> = _competitions.asStateFlow()

    private val _competitionSubmissions = MutableStateFlow(CompetitionSubmission.getDefaultApprovedSubmissions())
    val competitionSubmissions: StateFlow<List<CompetitionSubmission>> = _competitionSubmissions.asStateFlow()

    private val _userVotedIds = MutableStateFlow<Set<String>>(emptySet())
    val userVotedIds: StateFlow<Set<String>> = _userVotedIds.asStateFlow()

    private val _selectedVisualTheme = MutableStateFlow(WorldVisualTheme.CLASSIC_EMERALD)
    val selectedVisualTheme: StateFlow<WorldVisualTheme> = _selectedVisualTheme.asStateFlow()

    private var lastSyncedUserId: String? = null
    private var lastCompetitionFetchMs: Long = 0L

    init {
        loadGlobalCompetitionsCache()
        syncForUser(null)
    }

    fun resolveOwnerId(user: User?): String {
        val uid = user?.id?.trim().orEmpty()
        return if (uid.isNotEmpty()) uid else LOCAL_GUEST_OWNER
    }

    fun isPremiumMemberOrAdmin(user: User?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (user == null) return false
        return user.isAdminUser() || user.isLifetimeAccess() || user.isMembershipActive(nowMillis)
    }

    fun syncForUser(user: User?) {
        val ownerId = resolveOwnerId(user)
        lastSyncedUserId = ownerId
        _privateDiaryEntries.value = loadDiaryEntriesForOwner(ownerId)
        _privateMoodNotes.value = loadMoodNotesForOwner(ownerId)
        _futureLetters.value = loadFutureLettersForOwner(ownerId)
        _claimedMissionKeys.value = loadStringSet(KEY_CLAIMED_MISSIONS_PREFIX + ownerId)
        _completedActionKeys.value = loadStringSet(KEY_COMPLETED_ACTIONS_PREFIX + ownerId)
        _userVotedIds.value = loadStringSet(KEY_USER_VOTES_PREFIX + ownerId)

        val savedThemeId = readString(KEY_SELECTED_THEME_PREFIX + ownerId, WorldVisualTheme.CLASSIC_EMERALD.id)
        val candidateTheme = WorldVisualTheme.fromId(savedThemeId)
        _selectedVisualTheme.value = if (candidateTheme.isPremiumOnly && !isPremiumMemberOrAdmin(user)) {
            WorldVisualTheme.CLASSIC_EMERALD
        } else {
            candidateTheme
        }

        recomputeTreeProgress(ownerId)
    }

    // ========================================================================
    // C1. অনুভূতির ডাকঘর (Mood Post Office)
    // ========================================================================

    fun selectMood(mood: MoodType, user: User?) {
        _selectedMood.value = mood
        recordActionProgress(
            user = user,
            actionType = MissionActionType.EXPLORE_MOOD_POSTBOX,
            uniqueTargetId = "mood_${mood.id}"
        )
    }

    fun getLiteratureForMood(
        mood: MoodType,
        publishedWritings: List<Writing>,
        featuredLiterature: List<FeaturedLiterature>
    ): List<MoodCuratedItem> {
        val results = mutableListOf<MoodCuratedItem>()

        // 1. Match from existing approved Writings (reusing existing data, zero paid API)
        val approved = publishedWritings.filter { it.status.equals(Writing.STATUS_APPROVED, ignoreCase = true) }
        for (w in approved) {
            val catMatch = mood.matchingCategories.any { w.category.contains(it, ignoreCase = true) }
            val kwMatch = mood.matchingKeywords.any { kw ->
                w.title.contains(kw, ignoreCase = true) || w.content.contains(kw, ignoreCase = true)
            }
            if (catMatch || kwMatch) {
                results.add(
                    MoodCuratedItem(
                        id = "writing_${w.id}",
                        title = w.title,
                        authorName = w.authorName,
                        category = w.category,
                        excerpt = w.content.take(140).let { if (w.content.length > 140) "$it..." else it },
                        fullContent = w.content,
                        moodType = mood,
                        sourceWritingId = w.id
                    )
                )
            }
        }

        // 2. Match from existing FeaturedLiterature
        for (fl in featuredLiterature) {
            val kwMatch = mood.matchingKeywords.any { kw ->
                fl.title.contains(kw, ignoreCase = true) || fl.content.contains(kw, ignoreCase = true)
            }
            if (kwMatch && results.none { it.title == fl.title }) {
                results.add(
                    MoodCuratedItem(
                        id = "classic_${fl.id}",
                        title = fl.title,
                        authorName = fl.authorName,
                        category = fl.type,
                        excerpt = fl.excerpt.ifBlank { fl.content.take(120) },
                        fullContent = fl.content,
                        moodType = mood,
                        sourceClassicId = fl.id
                    )
                )
            }
        }

        // 3. Always include curated Bengali mood postcards so every emotion has rich literature offline
        val curatedFallbacks = getCuratedMoodPostcards(mood)
        for (item in curatedFallbacks) {
            if (results.none { it.title == item.title }) {
                results.add(item)
            }
        }

        return results
    }

    fun savePrivateMoodNote(
        user: User?,
        mood: MoodType,
        noteText: String,
        inspiredByTitle: String = ""
    ): Result<PrivateMoodNote> {
        val cleanText = noteText.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("অনুভূতির নোট খালি রাখা যাবে না।"))
        }
        val ownerId = resolveOwnerId(user)
        val note = PrivateMoodNote(
            id = "mood_note_${UUID.randomUUID()}",
            ownerId = ownerId,
            moodType = mood,
            noteText = cleanText,
            inspiredByTitle = inspiredByTitle.trim(),
            createdAt = System.currentTimeMillis(),
            isPrivate = true
        )
        val updated = listOf(note) + loadMoodNotesForOwner(ownerId)
        saveMoodNotesForOwner(ownerId, updated)
        _privateMoodNotes.value = updated
        recordActionProgress(user, MissionActionType.EXPLORE_MOOD_POSTBOX, "note_${mood.id}")
        return Result.success(note)
    }

    fun deletePrivateMoodNote(user: User?, noteId: String): Boolean {
        val ownerId = resolveOwnerId(user)
        val current = loadMoodNotesForOwner(ownerId)
        val updated = current.filterNot { it.id == noteId && it.ownerId == ownerId }
        if (updated.size == current.size) return false
        saveMoodNotesForOwner(ownerId, updated)
        _privateMoodNotes.value = updated
        return true
    }

    // ========================================================================
    // C2. ব্যক্তিগত সাহিত্য ডায়েরি (Private Literary Diary)
    // ========================================================================

    fun savePrivateDiaryEntry(
        user: User?,
        entryId: String? = null,
        title: String,
        content: String,
        category: String,
        moodId: String = MoodType.JOY.id,
        isPinned: Boolean = false
    ): Result<PrivateDiaryEntry> {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("ডায়েরির শিরোনাম এবং লেখা উভয়ই প্রদান করুন।"))
        }

        val ownerId = resolveOwnerId(user)
        val existingList = loadDiaryEntriesForOwner(ownerId).toMutableList()
        val now = System.currentTimeMillis()

        val isEditingExisting = !entryId.isNullOrBlank() && existingList.any { it.id == entryId && it.ownerId == ownerId }
        val savedEntry = if (isEditingExisting) {
            val idx = existingList.indexOfFirst { it.id == entryId && it.ownerId == ownerId }
            val old = existingList[idx]
            val updated = old.copy(
                title = cleanTitle,
                content = cleanContent,
                category = category.ifBlank { old.category },
                moodId = moodId,
                isPinned = isPinned,
                isPrivate = true,
                updatedAt = now
            )
            existingList[idx] = updated
            updated
        } else {
            val created = PrivateDiaryEntry(
                id = "diary_${UUID.randomUUID()}",
                ownerId = ownerId,
                title = cleanTitle,
                content = cleanContent,
                category = category.ifBlank { "ভাবনা" },
                moodId = moodId,
                isPinned = isPinned,
                isPrivate = true,
                createdAt = now,
                updatedAt = now
            )
            existingList.add(0, created)
            created
        }

        val sorted = existingList.sortedWith(
            compareByDescending<PrivateDiaryEntry> { it.isPinned }.thenByDescending { it.updatedAt }
        )
        saveDiaryEntriesForOwner(ownerId, sorted)
        _privateDiaryEntries.value = sorted

        if (isEditingExisting) {
            recordActionProgress(user, MissionActionType.EDIT_DIARY_ENTRY, savedEntry.id)
        } else {
            recordActionProgress(user, MissionActionType.WRITE_DIARY_ENTRY, savedEntry.id)
        }
        recomputeTreeProgress(ownerId)
        return Result.success(savedEntry)
    }

    fun getPrivateDiaryEntriesForUser(requestingUser: User?): List<PrivateDiaryEntry> {
        val ownerId = resolveOwnerId(requestingUser)
        return loadDiaryEntriesForOwner(ownerId).filter { it.canBeAccessedBy(ownerId) }
    }

    fun deletePrivateDiaryEntry(user: User?, entryId: String): Boolean {
        val ownerId = resolveOwnerId(user)
        val current = loadDiaryEntriesForOwner(ownerId)
        val updated = current.filterNot { it.id == entryId && it.canBeAccessedBy(ownerId) }
        if (updated.size == current.size) return false
        saveDiaryEntriesForOwner(ownerId, updated)
        _privateDiaryEntries.value = updated
        recomputeTreeProgress(ownerId)
        return true
    }

    // ========================================================================
    // C3. ভবিষ্যতের নিজের কাছে চিঠি (Letter to Future Self)
    // ========================================================================

    fun saveFutureLetter(
        user: User?,
        title: String,
        body: String,
        moodId: String = MoodType.HOPE.id,
        unlockDateStr: String,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()
    ): Result<FutureSelfLetter> {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val cleanUnlock = unlockDateStr.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("চিঠির শিরোনাম এবং মূল বার্তা লিখুন।"))
        }
        if (!cleanUnlock.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ ফরম্যাট (YYYY-MM-DD) নির্বাচন করুন।"))
        }
        if (cleanUnlock <= todayDateStr) {
            return Result.failure(IllegalArgumentException("ভবিষ্যতের চিঠির জন্য আজকের পরবর্তী কোনো তারিখ নির্বাচন করুন।"))
        }

        val ownerId = resolveOwnerId(user)
        val letter = FutureSelfLetter(
            id = "future_letter_${UUID.randomUUID()}",
            ownerId = ownerId,
            title = cleanTitle,
            body = cleanBody,
            moodId = moodId,
            createdDateStr = todayDateStr,
            unlockDateStr = cleanUnlock,
            createdAt = System.currentTimeMillis(),
            firstOpenedAt = null,
            isPrivate = true
        )

        val updated = (listOf(letter) + loadFutureLettersForOwner(ownerId)).sortedBy { it.unlockDateStr }
        saveFutureLettersForOwner(ownerId, updated)
        _futureLetters.value = updated
        recordActionProgress(user, MissionActionType.WRITE_FUTURE_LETTER, letter.id)
        recomputeTreeProgress(ownerId)
        return Result.success(letter)
    }

    /**
     * Returns the letter content ONLY if `requestingUser` owns the letter AND `todayDateStr >= unlockDateStr`.
     */
    fun readFutureLetterIfUnlocked(
        user: User?,
        letterId: String,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()
    ): Result<FutureSelfLetter> {
        val ownerId = resolveOwnerId(user)
        val letters = loadFutureLettersForOwner(ownerId).toMutableList()
        val idx = letters.indexOfFirst { it.id == letterId && it.canBeAccessedBy(ownerId) }
        if (idx < 0) {
            return Result.failure(IllegalAccessException("এই ব্যক্তিগত চিঠিটি দেখার অনুমতি নেই।"))
        }
        val letter = letters[idx]
        if (!letter.isUnlockedOn(todayDateStr)) {
            return Result.failure(
                IllegalStateException("এই চিঠিটি এখনো সময়-বাক্সে তালাবদ্ধ আছে। নির্ধারিত তারিখ (${letter.unlockDateStr}) এলে অ্যাপের ভেতরে এটি খোলা যাবে।")
            )
        }
        if (letter.firstOpenedAt == null) {
            val opened = letter.copy(firstOpenedAt = System.currentTimeMillis())
            letters[idx] = opened
            saveFutureLettersForOwner(ownerId, letters)
            _futureLetters.value = letters
            return Result.success(opened)
        }
        return Result.success(letter)
    }

    fun deleteFutureLetter(user: User?, letterId: String): Boolean {
        val ownerId = resolveOwnerId(user)
        val current = loadFutureLettersForOwner(ownerId)
        val updated = current.filterNot { it.id == letterId && it.canBeAccessedBy(ownerId) }
        if (updated.size == current.size) return false
        saveFutureLettersForOwner(ownerId, updated)
        _futureLetters.value = updated
        return true
    }

    // ========================================================================
    // D1 & D2. সাহিত্যবৃক্ষ ও দৈনিক/সাপ্তাহিক মিশন (Literary Tree & Missions)
    // ========================================================================

    /**
     * Records a literary activity with anti-spam protection:
     * Repeating the exact same action on the same target item on the same day does NOT inflate points.
     */
    fun recordActionProgress(
        user: User?,
        actionType: MissionActionType,
        uniqueTargetId: String,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata(),
        weekStr: String = HeartAndSuccessDateUtil.getCurrentWeekKeyKolkata()
    ): Boolean {
        val ownerId = resolveOwnerId(user)
        val dailyGuardKey = "${todayDateStr}_${actionType.name}_${uniqueTargetId.trim()}"
        val guardSet = loadStringSet(KEY_DAILY_ACTION_SPAM_GUARD_PREFIX + ownerId).toMutableSet()

        // Mark action as completed for the current day & week so relevant missions can be claimed
        val completedActions = loadStringSet(KEY_COMPLETED_ACTIONS_PREFIX + ownerId).toMutableSet()
        completedActions.add("${actionType.name}_$todayDateStr")
        completedActions.add("${actionType.name}_$weekStr")
        saveStringSet(KEY_COMPLETED_ACTIONS_PREFIX + ownerId, completedActions)
        _completedActionKeys.value = completedActions

        if (guardSet.contains(dailyGuardKey)) {
            // Already awarded activity points for this specific item today — prevent point farming
            return false
        }
        guardSet.add(dailyGuardKey)
        saveStringSet(KEY_DAILY_ACTION_SPAM_GUARD_PREFIX + ownerId, guardSet)

        val currentPts = readInt(KEY_TREE_POINTS_PREFIX + ownerId, 20)
        val delta = when (actionType) {
            MissionActionType.READ_POEM -> 5
            MissionActionType.READ_STORY -> 5
            MissionActionType.EXPLORE_MOOD_POSTBOX -> 4
            MissionActionType.WRITE_DIARY_ENTRY -> 8
            MissionActionType.EDIT_DIARY_ENTRY -> 6
            MissionActionType.WRITE_FUTURE_LETTER -> 10
            MissionActionType.JOIN_COMPETITION -> 15
        }
        writeInt(KEY_TREE_POINTS_PREFIX + ownerId, currentPts + delta)
        recomputeTreeProgress(ownerId)
        return true
    }

    fun isMissionActionSatisfied(
        user: User?,
        mission: LiteraryMission,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata(),
        weekStr: String = HeartAndSuccessDateUtil.getCurrentWeekKeyKolkata()
    ): Boolean {
        val ownerId = resolveOwnerId(user)
        val actions = loadStringSet(KEY_COMPLETED_ACTIONS_PREFIX + ownerId)
        val period = when (mission.frequency) {
            com.example.data.model.MissionFrequency.DAILY -> todayDateStr
            com.example.data.model.MissionFrequency.WEEKLY -> weekStr
            com.example.data.model.MissionFrequency.PREMIUM_BONUS -> todayDateStr
        }
        return actions.contains("${mission.actionType.name}_$period")
    }

    fun isMissionClaimed(
        user: User?,
        mission: LiteraryMission,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata(),
        weekStr: String = HeartAndSuccessDateUtil.getCurrentWeekKeyKolkata()
    ): Boolean {
        val ownerId = resolveOwnerId(user)
        val claimed = loadStringSet(KEY_CLAIMED_MISSIONS_PREFIX + ownerId)
        val key = mission.buildIdempotencyKey(todayDateStr, weekStr)
        return claimed.contains(key)
    }

    /**
     * Claims a mission reward strictly once per period (`missionId_dateStr` or `missionId_weekStr`).
     * Duplicate claims for the same period are deterministically rejected.
     */
    fun claimMissionReward(
        user: User?,
        mission: LiteraryMission,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata(),
        weekStr: String = HeartAndSuccessDateUtil.getCurrentWeekKeyKolkata()
    ): Result<Int> {
        if (mission.isPremiumOnly && !isPremiumMemberOrAdmin(user)) {
            return Result.failure(IllegalAccessException("এই বোনাস মিশনটি শুধুমাত্র সক্রিয় সদস্যপদ (Active Membership) থাকা ব্যবহারকারীদের জন্য।"))
        }
        if (!isMissionActionSatisfied(user, mission, todayDateStr, weekStr)) {
            return Result.failure(IllegalStateException("মিশনটির কাজ এখনো সম্পন্ন হয়নি। প্রথমে কাজটি সম্পন্ন করুন।"))
        }

        val ownerId = resolveOwnerId(user)
        val idempotencyKey = mission.buildIdempotencyKey(todayDateStr, weekStr)
        val claimedSet = loadStringSet(KEY_CLAIMED_MISSIONS_PREFIX + ownerId).toMutableSet()
        if (claimedSet.contains(idempotencyKey)) {
            return Result.failure(IllegalStateException("এই মিশনের পুরস্কার ইতিমধ্যে গ্রহণ করা হয়েছে।"))
        }

        claimedSet.add(idempotencyKey)
        saveStringSet(KEY_CLAIMED_MISSIONS_PREFIX + ownerId, claimedSet)
        _claimedMissionKeys.value = claimedSet

        val currentPts = readInt(KEY_TREE_POINTS_PREFIX + ownerId, 20)
        val newTotal = currentPts + mission.rewardPoints
        writeInt(KEY_TREE_POINTS_PREFIX + ownerId, newTotal)
        recomputeTreeProgress(ownerId)
        return Result.success(newTotal)
    }

    private fun recomputeTreeProgress(ownerId: String) {
        val pts = readInt(KEY_TREE_POINTS_PREFIX + ownerId, 20)
        val diaries = loadDiaryEntriesForOwner(ownerId)
        val claimed = loadStringSet(KEY_CLAIMED_MISSIONS_PREFIX + ownerId)
        val guardSet = loadStringSet(KEY_DAILY_ACTION_SPAM_GUARD_PREFIX + ownerId)
        val poemsRead = guardSet.count { it.contains("_READ_POEM_") }
        val storiesRead = guardSet.count { it.contains("_READ_STORY_") }
        val compsJoined = _competitionSubmissions.value.count { it.authorId == ownerId }
        val distinctDays = guardSet.mapNotNull { it.substringBefore("_").takeIf { d -> d.length == 10 } }.distinct().size.coerceAtLeast(1)

        _treeProgress.value = LiteraryTreeProgress.computeFromPoints(
            userId = ownerId,
            totalPoints = pts,
            poemsRead = poemsRead,
            storiesRead = storiesRead,
            diaryCount = diaries.size,
            missionsCount = claimed.size,
            competitionsCount = compsJoined,
            activeDays = distinctDays
        )
    }

    // ========================================================================
    // D3 & D4. সাহিত্য প্রতিযোগিতা, ভোট, ব্যাজ ও Hall of Fame
    // ========================================================================

    suspend fun refreshCompetitionsIfNeeded(force: Boolean = false) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && now - lastCompetitionFetchMs < 5 * 60 * 1000L) return@withContext
        lastCompetitionFetchMs = now

        try {
            if (!ensureFirebaseInit()) return@withContext
            val firestore = FirebaseFirestore.getInstance()

            val compSnap = firestore.collection(COLLECTION_COMPETITIONS).limit(20).get().await()
            val remoteComps = compSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                LiteraryCompetition.fromMap(doc.id, data)
            }
            if (remoteComps.isNotEmpty()) {
                val merged = (remoteComps + LiteraryCompetition.getDefaultCompetitions())
                    .distinctBy { it.id }
                _competitions.value = merged
                saveCompetitionsCache(merged)
            }

            val subSnap = firestore.collection(COLLECTION_COMPETITION_SUBMISSIONS).limit(50).get().await()
            val remoteSubs = subSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                CompetitionSubmission.fromMap(doc.id, data)
            }
            if (remoteSubs.isNotEmpty()) {
                val mergedSubs = (remoteSubs + _competitionSubmissions.value)
                    .distinctBy { it.id }
                    .sortedByDescending { it.voteCount }
                _competitionSubmissions.value = mergedSubs
                saveSubmissionsCache(mergedSubs)
            }
        } catch (_: Exception) {
            // Gracefully stay on local cache & defaults (Spark Free-Plan offline-first resilience)
        }
    }

    /**
     * Submits an explicit entry to a literary competition.
     * - Never auto-imports from private diary or future letters.
     * - Reuses existing admin approval workflow (`PENDING` -> `APPROVED` / `HALL_OF_FAME` by Admin).
     */
    suspend fun submitToCompetition(
        user: User?,
        competition: LiteraryCompetition,
        title: String,
        category: String,
        content: String,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()
    ): Result<CompetitionSubmission> = withContext(Dispatchers.IO) {
        if (user == null || user.id.isBlank()) {
            return@withContext Result.failure(IllegalAccessException("প্রতিযোগিতায় লেখা জমা দিতে অনুগ্রহ করে প্রথমে সাইন ইন করুন।"))
        }
        if (!competition.isAcceptingSubmissions(todayDateStr)) {
            return@withContext Result.failure(IllegalStateException("এই প্রতিযোগিতায় বর্তমানে নতুন লেখা গ্রহণ করা হচ্ছে না।"))
        }
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("লেখার একটি অর্থবহ শিরোনাম দিন।"))
        }
        if (cleanContent.length < 20) {
            return@withContext Result.failure(IllegalArgumentException("প্রতিযোগিতার লেখা কমপক্ষে ২০ অক্ষরের হতে হবে।"))
        }

        // Prevent duplicate identical title submission by same user in same competition
        val duplicate = _competitionSubmissions.value.any {
            it.competitionId == competition.id &&
                it.authorId == user.id &&
                it.title.equals(cleanTitle, ignoreCase = true)
        }
        if (duplicate) {
            return@withContext Result.failure(IllegalStateException("এই প্রতিযোগিতায় একই শিরোনামের লেখা আপনি ইতিমধ্যে জমা দিয়েছেন।"))
        }

        val initialStatus = if (user.isAdminUser()) {
            CompetitionSubmission.STATUS_APPROVED
        } else {
            CompetitionSubmission.STATUS_PENDING
        }

        val submission = CompetitionSubmission(
            id = "compsub_${UUID.randomUUID()}",
            competitionId = competition.id,
            competitionTitle = competition.title,
            authorId = user.id,
            authorName = user.penName.ifBlank { user.name }.ifBlank { "সাহিত্যিক" },
            title = cleanTitle,
            category = category.ifBlank { competition.category },
            content = cleanContent,
            status = initialStatus,
            rankTitle = "",
            voteCount = 0,
            submittedAt = System.currentTimeMillis(),
            approvedByAdminId = if (user.isAdminUser()) user.id else ""
        )

        val updated = listOf(submission) + _competitionSubmissions.value
        _competitionSubmissions.value = updated
        saveSubmissionsCache(updated)

        try {
            if (ensureFirebaseInit()) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_COMPETITION_SUBMISSIONS)
                    .document(submission.id)
                    .set(submission.toMap())
                    .await()
            }
        } catch (_: Exception) {
            // Stored in local cache even if offline
        }

        recordActionProgress(user, MissionActionType.JOIN_COMPETITION, competition.id)
        recomputeTreeProgress(user.id)
        Result.success(submission)
    }

    /**
     * Casts a single verified vote for an approved competition submission.
     * - Deterministic Vote ID: `{competitionId}_{submissionId}_{voterUserId}`
     * - Prevents duplicate voting beyond UI disable state.
     */
    suspend fun voteForSubmission(
        user: User?,
        submissionId: String
    ): Result<CompetitionSubmission> = withContext(Dispatchers.IO) {
        if (user == null || user.id.isBlank()) {
            return@withContext Result.failure(IllegalAccessException("ভোট দিতে অনুগ্রহ করে প্রথমে সাইন ইন করুন।"))
        }
        val currentSubs = _competitionSubmissions.value.toMutableList()
        val idx = currentSubs.indexOfFirst { it.id == submissionId }
        if (idx < 0) {
            return@withContext Result.failure(IllegalArgumentException("নির্বাচিত লেখাটি খুঁজে পাওয়া যায়নি।"))
        }
        val target = currentSubs[idx]
        if (target.status != CompetitionSubmission.STATUS_APPROVED && target.status != CompetitionSubmission.STATUS_HALL_OF_FAME) {
            return@withContext Result.failure(IllegalStateException("শুধুমাত্র অ্যাডমিন অনুমোদিত লেখায় ভোট দেওয়া যাবে।"))
        }
        if (target.authorId == user.id) {
            return@withContext Result.failure(IllegalStateException("নিজের জমা দেওয়া লেখায় ভোট দেওয়া যাবে না।"))
        }

        val deterministicVoteId = CompetitionVote.buildVoteId(target.competitionId, target.id, user.id)
        val ownerId = resolveOwnerId(user)
        val votedSet = loadStringSet(KEY_USER_VOTES_PREFIX + ownerId).toMutableSet()
        if (votedSet.contains(deterministicVoteId)) {
            return@withContext Result.failure(IllegalStateException("আপনি এই লেখাটিতে ইতিমধ্যে ভোট দিয়েছেন। একাধিকবার ভোট দেওয়া অনুমোদিত নয়।"))
        }

        votedSet.add(deterministicVoteId)
        saveStringSet(KEY_USER_VOTES_PREFIX + ownerId, votedSet)
        _userVotedIds.value = votedSet

        val updatedSub = target.copy(voteCount = target.voteCount + 1)
        currentSubs[idx] = updatedSub
        _competitionSubmissions.value = currentSubs
        saveSubmissionsCache(currentSubs)

        try {
            if (ensureFirebaseInit()) {
                val voteObj = CompetitionVote(
                    id = deterministicVoteId,
                    competitionId = target.competitionId,
                    submissionId = target.id,
                    voterUserId = user.id,
                    votedAt = System.currentTimeMillis()
                )
                val db = FirebaseFirestore.getInstance()
                db.collection(COLLECTION_COMPETITION_VOTES)
                    .document(deterministicVoteId)
                    .set(voteObj.toMap())
                    .await()
            }
        } catch (_: Exception) {
            // Kept locally if offline
        }

        Result.success(updatedSub)
    }

    fun hasUserVoted(user: User?, competitionId: String, submissionId: String): Boolean {
        if (user == null || user.id.isBlank()) return false
        val voteId = CompetitionVote.buildVoteId(competitionId, submissionId, user.id)
        return _userVotedIds.value.contains(voteId)
    }

    // Admin Competition Operations
    suspend fun saveCompetitionByAdmin(
        adminUser: User?,
        competition: LiteraryCompetition
    ): Result<LiteraryCompetition> = withContext(Dispatchers.IO) {
        if (adminUser == null || !adminUser.isAdminUser()) {
            return@withContext Result.failure(IllegalAccessException("শুধুমাত্র অনুমোদিত অ্যাডমিন প্রতিযোগিতা তৈরি বা সম্পাদনা করতে পারেন।"))
        }
        if (competition.title.isBlank() || competition.theme.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("প্রতিযোগিতার শিরোনাম ও বিষয় উল্লেখ করুন।"))
        }
        val cleanComp = competition.copy(
            id = competition.id.ifBlank { "comp_${UUID.randomUUID()}" },
            createdByAdminId = adminUser.id
        )
        val updated = (listOf(cleanComp) + _competitions.value.filterNot { it.id == cleanComp.id })
        _competitions.value = updated
        saveCompetitionsCache(updated)

        try {
            if (ensureFirebaseInit()) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_COMPETITIONS)
                    .document(cleanComp.id)
                    .set(cleanComp.toMap())
                    .await()
            }
        } catch (_: Exception) {
        }
        Result.success(cleanComp)
    }

    suspend fun updateSubmissionStatusByAdmin(
        adminUser: User?,
        submissionId: String,
        newStatus: String,
        rankTitle: String = ""
    ): Result<CompetitionSubmission> = withContext(Dispatchers.IO) {
        if (adminUser == null || !adminUser.isAdminUser()) {
            return@withContext Result.failure(IllegalAccessException("শুধুমাত্র অনুমোদিত অ্যাডমিন লেখার স্ট্যাটাস পরিবর্তন করতে পারেন।"))
        }
        val list = _competitionSubmissions.value.toMutableList()
        val idx = list.indexOfFirst { it.id == submissionId }
        if (idx < 0) {
            return@withContext Result.failure(IllegalArgumentException("লেখাটি খুঁজে পাওয়া যায়নি।"))
        }
        val updatedSub = list[idx].copy(
            status = newStatus,
            rankTitle = rankTitle.trim(),
            approvedByAdminId = adminUser.id
        )
        list[idx] = updatedSub
        _competitionSubmissions.value = list
        saveSubmissionsCache(list)

        try {
            if (ensureFirebaseInit()) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_COMPETITION_SUBMISSIONS)
                    .document(submissionId)
                    .set(updatedSub.toMap())
                    .await()
            }
        } catch (_: Exception) {
        }
        Result.success(updatedSub)
    }

    // ========================================================================
    // Badges & Personal Statistics & Premium Theme Selection
    // ========================================================================

    fun getBadgesForUser(user: User?): List<LiteraryBadge> {
        val ownerId = resolveOwnerId(user)
        val tree = _treeProgress.value
        val diaries = loadDiaryEntriesForOwner(ownerId)
        val notes = loadMoodNotesForOwner(ownerId)
        val letters = loadFutureLettersForOwner(ownerId)
        val isPremium = isPremiumMemberOrAdmin(user)
        val userCompSubs = _competitionSubmissions.value.count { it.authorId == ownerId }

        return listOf(
            LiteraryBadge(
                id = "badge_first_sprout",
                titleBn = "প্রথম শব্দের অঙ্কুর",
                descriptionBn = "সাহিত্যবৃক্ষের যাত্রা শুরু করেছেন",
                emoji = "🌱",
                isUnlocked = tree.totalPoints >= 20
            ),
            LiteraryBadge(
                id = "badge_mood_postman",
                titleBn = "অনুভূতির ডাকপিয়ন",
                descriptionBn = "অনুভূতির ডাকঘরে মনের নোট সংরক্ষণ করেছেন",
                emoji = "💌",
                isUnlocked = notes.isNotEmpty()
            ),
            LiteraryBadge(
                id = "badge_diary_keeper",
                titleBn = "নীরব ডায়েরি লেখক",
                descriptionBn = "ব্যক্তিগত সাহিত্য ডায়েরিতে নিজের ভাবনা লিখেছেন",
                emoji = "📓",
                isUnlocked = diaries.isNotEmpty()
            ),
            LiteraryBadge(
                id = "badge_time_traveler",
                titleBn = "সময়ের অভিযাত্রী",
                descriptionBn = "ভবিষ্যতের নিজের কাছে চিঠি লিখেছেন",
                emoji = "⏳",
                isUnlocked = letters.isNotEmpty()
            ),
            LiteraryBadge(
                id = "badge_tree_gardener",
                titleBn = "পুষ্পিত সাহিত্যবৃক্ষের মালী",
                descriptionBn = "সাহিত্যবৃক্ষে ১৫০+ পয়েন্ট অর্জন করেছেন",
                emoji = "🌸",
                isUnlocked = tree.totalPoints >= 150
            ),
            LiteraryBadge(
                id = "badge_competitor",
                titleBn = "প্রতিযোগী কলমসৈনিক",
                descriptionBn = "সাহিত্য প্রতিযোগিতায় মৌলিক লেখা জমা দিয়েছেন",
                emoji = "🏆",
                isUnlocked = userCompSubs > 0
            ),
            LiteraryBadge(
                id = "badge_premium_star",
                titleBn = "ইচ্ছেঘুড়ির সোনালি নক্ষত্র (প্রিমিয়াম)",
                descriptionBn = "সক্রিয় সদস্যপদের বিশেষ সম্মাননা ব্যাজ",
                emoji = "👑",
                isUnlocked = isPremium,
                isPremiumBadge = true
            )
        )
    }

    fun getPersonalStatistics(
        user: User?,
        todayDateStr: String = HeartAndSuccessDateUtil.getTodayDateStringKolkata()
    ): PersonalLiteraryStatistics {
        val ownerId = resolveOwnerId(user)
        val diaries = loadDiaryEntriesForOwner(ownerId)
        val notes = loadMoodNotesForOwner(ownerId)
        val letters = loadFutureLettersForOwner(ownerId)
        val tree = _treeProgress.value
        val badges = getBadgesForUser(user)

        val moodFreq = (diaries.map { it.moodId } + notes.map { it.moodType.id })
            .groupingBy { it }
            .eachCount()
        val topMoodId = moodFreq.maxByOrNull { it.value }?.key ?: MoodType.JOY.id

        return PersonalLiteraryStatistics(
            totalDiaryEntries = diaries.size,
            totalDiaryWords = diaries.sumOf { it.wordCount },
            totalMoodNotes = notes.size,
            favoriteMoodTitle = MoodType.fromId(topMoodId).titleBn,
            futureLettersTotal = letters.size,
            futureLettersUnlocked = letters.count { it.isUnlockedOn(todayDateStr) },
            treeStageTitle = tree.stage.titleBn,
            totalPoints = tree.totalPoints,
            completedMissionsCount = _claimedMissionKeys.value.size,
            competitionsJoinedCount = _competitionSubmissions.value.count { it.authorId == ownerId },
            earnedBadgesCount = badges.count { it.isUnlocked }
        )
    }

    fun selectVisualTheme(
        user: User?,
        theme: WorldVisualTheme,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<WorldVisualTheme> {
        if (theme.isPremiumOnly && !isPremiumMemberOrAdmin(user, nowMillis)) {
            return Result.failure(
                IllegalAccessException("‘${theme.titleBn}’ থিমটি শুধুমাত্র সক্রিয় সদস্যপদ (Active Membership) থাকা ব্যবহারকারীদের জন্য উন্মুক্ত।")
            )
        }
        val ownerId = resolveOwnerId(user)
        writeString(KEY_SELECTED_THEME_PREFIX + ownerId, theme.id)
        _selectedVisualTheme.value = theme
        return Result.success(theme)
    }

    // ========================================================================
    // Curated Offline-First Bengali Literature Postcards per Mood
    // ========================================================================

    private fun getCuratedMoodPostcards(mood: MoodType): List<MoodCuratedItem> = when (mood) {
        MoodType.JOY -> listOf(
            MoodCuratedItem(
                id = "curated_joy_1",
                title = "রোদ্দুরের ইচ্ছেঘুড়ি",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                category = "কবিতা",
                excerpt = "সকালবেলার সোনা রোদে মন মেলেছে ডানা, আজকে খুশির আকাশ ছুঁতে নেই তো কোনো মানা...",
                fullContent = "সকালবেলার সোনা রোদে মন মেলেছে ডানা,\nআজকে খুশির আকাশ ছুঁতে নেই তো কোনো মানা।\nহাওয়ায় ভাসে রঙিন ঘুড়ি, পাতায় নাচে আলো,\nছোট্ট মনের এই আনন্দই জীবন করে ভালো।",
                moodType = MoodType.JOY
            ),
            MoodCuratedItem(
                id = "curated_joy_2",
                title = "নির্ঝরের স্বপ্নভঙ্গ (নির্বাচিত অংশ)",
                authorName = "রবীন্দ্রনাথ ঠাকুর",
                category = "কবিতা",
                excerpt = "আজি এ প্রভাতে রবির কর কেমনে পশিল প্রাণের পর...",
                fullContent = "আজি এ প্রভাতে রবির কর\nকেমনে পশিল প্রাণের পর,\nকেমনে পশিল গুহার আঁধারে প্রভাতপাখির গান!\nনা জানি কেন রে এতদিন পরে জাগিয়া উঠিল প্রাণ।",
                moodType = MoodType.JOY
            )
        )
        MoodType.SADNESS -> listOf(
            MoodCuratedItem(
                id = "curated_sad_1",
                title = "মেঘলা জানলার চিঠি",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                category = "কবিতা",
                excerpt = "মন খারাপের মেঘ জমলে জানলা খুলে রেখো, বৃষ্টির ওই ফোঁটায় ফোঁটায় নতুন কবিতা লেখো...",
                fullContent = "মন খারাপের মেঘ জমলে জানলা খুলে রেখো,\nবৃষ্টির ওই ফোঁটায় ফোঁটায় নতুন কবিতা লেখো।\nসব বেদনাই চিরদিন নয়, মেঘ কেটে যায় শেষে,\nশান্ত আলোয় ভরে ওঠে মন নিজেরই ভালোবেসে।",
                moodType = MoodType.SADNESS
            ),
            MoodCuratedItem(
                id = "curated_sad_2",
                title = "সোনার তরী (নির্বাচিত অংশ)",
                authorName = "রবীন্দ্রনাথ ঠাকুর",
                category = "কবিতা",
                excerpt = "গগনে গরজে মেঘ, ঘন বরষা। কূলে একা বসে আছি, নাহি ভরসা...",
                fullContent = "গগনে গরজে মেঘ, ঘন বরষা।\nকূলে একা বসে আছি, নাহি ভরসা।\nরাশি রাশি ভারা ভারা\nধান কাটা হল সারা,\nভরা নদী ক্ষুরধারা\nখরপরশা।",
                moodType = MoodType.SADNESS
            )
        )
        MoodType.LOVE -> listOf(
            MoodCuratedItem(
                id = "curated_love_1",
                title = "বনলতা সেন (নির্বাচিত অংশ)",
                authorName = "জীবনানন্দ দাশ",
                category = "প্রেম",
                excerpt = "আমি ক্লান্ত প্রাণ এক, চারিদিকে জীবনের সমুদ্র সফেন, আমারে দু-দণ্ড শান্তি দিয়েছিল নাটোরের বনলতা সেন...",
                fullContent = "হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে,\nসিংহল সমুদ্র থেকে নিশীথের অন্ধকারে মালয় সাগরে\nঅনেক ঘুরেছি আমি; বিম্বিসার অশোকের ধূসর জগতে\nসেখানে ছিলাম আমি; আরো দূর অন্ধকারে বিদর্ভ নগরে;\nআমি ক্লান্ত প্রাণ এক, চারিদিকে জীবনের সমুদ্র সফেন,\nআমারে দু-দণ্ড শান্তি দিয়েছিল নাটোরের বনলতা সেন।",
                moodType = MoodType.LOVE
            ),
            MoodCuratedItem(
                id = "curated_love_2",
                title = "হৃদয়ের নীরব ডাকঘর",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                category = "প্রেম",
                excerpt = "কিছু কথা খামে ভরা থাকে না কখনো, চোখের ভাষায় লেখা হয় ভালোবাসার বর্ণমালা...",
                fullContent = "কিছু কথা খামে ভরা থাকে না কখনো,\nচোখের ভাষায় লেখা হয় ভালোবাসার বর্ণমালা।\nদূরে থেকেও কাছের মানুষ ছুঁয়ে থাকে মন,\nভালোবাসাই এই পৃথিবীর সবচেয়ে প্রিয় ধন।",
                moodType = MoodType.LOVE
            )
        )
        MoodType.LONELINESS -> listOf(
            MoodCuratedItem(
                id = "curated_lone_1",
                title = "নির্জন প্রহরের বন্ধু",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                category = "জীবনধর্মী",
                excerpt = "একাকিত্ব মানেই শূন্যতা নয়—নিজের ভেতরের মানুষটির সাথে কথা বলার এক নীরব অবসর...",
                fullContent = "একাকিত্ব মানেই শূন্যতা নয়—নিজের ভেতরের মানুষটির সাথে কথা বলার এক নীরব অবসর। একটি খোলা বই আর এক কাপ চায়ের পাশে বসে মানুষ যখন নিজের মনকে শোনে, তখনই জন্ম নেয় সবচেয়ে খাঁটি সাহিত্য।",
                moodType = MoodType.LONELINESS
            )
        )
        MoodType.HOPE -> listOf(
            MoodCuratedItem(
                id = "curated_hope_1",
                title = "নতুন ভোরের অঙ্গীকার",
                authorName = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
                category = "কবিতা",
                excerpt = "রাত যত গভীর হয়, ভোরের আলো ততই কাছে আসে; ভাঙ্গা ডানায় আবার পাখি নীল আকাশে ভাসে...",
                fullContent = "রাত যত গভীর হয়, ভোরের আলো ততই কাছে আসে,\nভাঙ্গা ডানায় আবার পাখি নীল আকাশে ভাসে।\nহারিয়ে যাওয়া সুতোয় আবার বাঁধো ইচ্ছেঘুড়ি,\nআশার আলোয় নতুন করে স্বপ্নের পথ পাড়ি।",
                moodType = MoodType.HOPE
            )
        )
        MoodType.INSPIRATION -> listOf(
            MoodCuratedItem(
                id = "curated_insp_1",
                title = "চিত্ত যেথা ভয়শূন্য (গীতাঞ্জলি ৩৫)",
                authorName = "রবীন্দ্রনাথ ঠাকুর",
                category = "কবিতা",
                excerpt = "চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির, জ্ঞান যেথা মুক্ত...",
                fullContent = "চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির,\nজ্ঞান যেথা মুক্ত, যেথা গৃহের প্রাচীর\nআপন প্রাঙ্গণতলে দিবসশর্বরী\nবসুধারে রাখে নাই খণ্ড ক্ষুদ্র করি,\nযেথা বাক্য হৃদয়ের উৎসমুখ হতে\nউচ্ছ্বসিয়া উঠে...",
                moodType = MoodType.INSPIRATION
            ),
            MoodCuratedItem(
                id = "curated_insp_2",
                title = "বিদ্রোহী (নির্বাচিত অংশ)",
                authorName = "কাজী নজরুল ইসলাম",
                category = "কবিতা",
                excerpt = "বল বীর— বল উন্নত মম শির! শির নেহারি’ আমারি নতশির ঐ শিখর হিমাদ্রির!",
                fullContent = "বল বীর—\nবল উন্নত মম শির!\nশির নেহারি’ আমারি নতশির ঐ শিখর হিমাদ্রির!\nবল বীর—\nবল মহাবিশ্বের মহাকাশ ফাড়ি’\nচন্দ্র সূর্য গ্রহ তারা ছাড়ি’\nভূলোক দ্যুলোক গোলক ভেদিয়া\nউঠিয়াছি চির-বিস্ময় আমি বিশ্ব-বিধাত্রীর!",
                moodType = MoodType.INSPIRATION
            )
        )
    }

    // ========================================================================
    // JSON Serialization & Local Storage Helpers
    // ========================================================================

    private fun readString(key: String, default: String = ""): String {
        return prefs?.getString(key, default) ?: memoryStore[key] ?: default
    }

    private fun writeString(key: String, value: String) {
        memoryStore[key] = value
        prefs?.edit()?.putString(key, value)?.apply()
    }

    private fun readInt(key: String, default: Int = 0): Int {
        if (prefs != null && prefs.contains(key)) return prefs.getInt(key, default)
        return memoryStore[key]?.toIntOrNull() ?: default
    }

    private fun writeInt(key: String, value: Int) {
        memoryStore[key] = value.toString()
        prefs?.edit()?.putInt(key, value)?.apply()
    }

    private fun loadStringSet(key: String): Set<String> {
        val raw = readString(key, "")
        if (raw.isBlank()) return emptySet()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    private fun saveStringSet(key: String, set: Set<String>) {
        writeString(key, set.joinToString("|"))
    }

    private fun loadDiaryEntriesForOwner(ownerId: String): List<PrivateDiaryEntry> {
        diaryMemoryStore[ownerId]?.let { return it }
        val raw = readString(KEY_PRIVATE_DIARY_PREFIX + ownerId, "")
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PrivateDiaryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val entryOwner = obj.optString("ownerId", ownerId)
                if (entryOwner == ownerId) {
                    list.add(
                        PrivateDiaryEntry(
                            id = obj.optString("id"),
                            ownerId = entryOwner,
                            title = obj.optString("title"),
                            content = obj.optString("content"),
                            category = obj.optString("category", "ভাবনা"),
                            moodId = obj.optString("moodId", MoodType.JOY.id),
                            isPinned = obj.optBoolean("isPinned", false),
                            isPrivate = true,
                            createdAt = obj.optLong("createdAt", 0L),
                            updatedAt = obj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
            diaryMemoryStore[ownerId] = list
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveDiaryEntriesForOwner(ownerId: String, entries: List<PrivateDiaryEntry>) {
        val filtered = entries.filter { it.ownerId == ownerId }
        diaryMemoryStore[ownerId] = filtered
        if (prefs == null) return
        try {
            val arr = JSONArray()
            for (e in filtered) {
                val obj = JSONObject()
                obj.put("id", e.id)
                obj.put("ownerId", ownerId)
                obj.put("title", e.title)
                obj.put("content", e.content)
                obj.put("category", e.category)
                obj.put("moodId", e.moodId)
                obj.put("isPinned", e.isPinned)
                obj.put("isPrivate", true)
                obj.put("createdAt", e.createdAt)
                obj.put("updatedAt", e.updatedAt)
                arr.put(obj)
            }
            writeString(KEY_PRIVATE_DIARY_PREFIX + ownerId, arr.toString())
        } catch (_: Exception) {
        }
    }

    private fun loadMoodNotesForOwner(ownerId: String): List<PrivateMoodNote> {
        moodNotesMemoryStore[ownerId]?.let { return it }
        val raw = readString(KEY_PRIVATE_MOOD_NOTES_PREFIX + ownerId, "")
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PrivateMoodNote>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val noteOwner = obj.optString("ownerId", ownerId)
                if (noteOwner == ownerId) {
                    list.add(
                        PrivateMoodNote(
                            id = obj.optString("id"),
                            ownerId = noteOwner,
                            moodType = MoodType.fromId(obj.optString("moodId", MoodType.JOY.id)),
                            noteText = obj.optString("noteText"),
                            inspiredByTitle = obj.optString("inspiredByTitle"),
                            createdAt = obj.optLong("createdAt", 0L),
                            isPrivate = true
                        )
                    )
                }
            }
            moodNotesMemoryStore[ownerId] = list
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveMoodNotesForOwner(ownerId: String, notes: List<PrivateMoodNote>) {
        val filtered = notes.filter { it.ownerId == ownerId }
        moodNotesMemoryStore[ownerId] = filtered
        if (prefs == null) return
        try {
            val arr = JSONArray()
            for (n in filtered) {
                val obj = JSONObject()
                obj.put("id", n.id)
                obj.put("ownerId", ownerId)
                obj.put("moodId", n.moodType.id)
                obj.put("noteText", n.noteText)
                obj.put("inspiredByTitle", n.inspiredByTitle)
                obj.put("createdAt", n.createdAt)
                obj.put("isPrivate", true)
                arr.put(obj)
            }
            writeString(KEY_PRIVATE_MOOD_NOTES_PREFIX + ownerId, arr.toString())
        } catch (_: Exception) {
        }
    }

    private fun loadFutureLettersForOwner(ownerId: String): List<FutureSelfLetter> {
        futureLettersMemoryStore[ownerId]?.let { return it }
        val raw = readString(KEY_FUTURE_LETTERS_PREFIX + ownerId, "")
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<FutureSelfLetter>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val letterOwner = obj.optString("ownerId", ownerId)
                if (letterOwner == ownerId) {
                    val openedVal = obj.optLong("firstOpenedAt", -1L)
                    list.add(
                        FutureSelfLetter(
                            id = obj.optString("id"),
                            ownerId = letterOwner,
                            title = obj.optString("title"),
                            body = obj.optString("body"),
                            moodId = obj.optString("moodId", MoodType.HOPE.id),
                            createdDateStr = obj.optString("createdDateStr"),
                            unlockDateStr = obj.optString("unlockDateStr"),
                            createdAt = obj.optLong("createdAt", 0L),
                            firstOpenedAt = if (openedVal > 0L) openedVal else null,
                            isPrivate = true
                        )
                    )
                }
            }
            futureLettersMemoryStore[ownerId] = list
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveFutureLettersForOwner(ownerId: String, letters: List<FutureSelfLetter>) {
        val filtered = letters.filter { it.ownerId == ownerId }
        futureLettersMemoryStore[ownerId] = filtered
        if (prefs == null) return
        try {
            val arr = JSONArray()
            for (l in filtered) {
                val obj = JSONObject()
                obj.put("id", l.id)
                obj.put("ownerId", ownerId)
                obj.put("title", l.title)
                obj.put("body", l.body)
                obj.put("moodId", l.moodId)
                obj.put("createdDateStr", l.createdDateStr)
                obj.put("unlockDateStr", l.unlockDateStr)
                obj.put("createdAt", l.createdAt)
                obj.put("firstOpenedAt", l.firstOpenedAt ?: -1L)
                obj.put("isPrivate", true)
                arr.put(obj)
            }
            writeString(KEY_FUTURE_LETTERS_PREFIX + ownerId, arr.toString())
        } catch (_: Exception) {
        }
    }

    private fun loadGlobalCompetitionsCache() {
        if (prefs == null) return
        val rawComps = readString(KEY_COMPETITIONS_CACHE, "")
        if (rawComps.isNotBlank()) {
            try {
                val arr = JSONArray(rawComps)
                val list = mutableListOf<LiteraryCompetition>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        LiteraryCompetition(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            theme = obj.optString("theme"),
                            category = obj.optString("category"),
                            description = obj.optString("description"),
                            rules = obj.optString("rules"),
                            startDate = obj.optString("startDate"),
                            endDate = obj.optString("endDate"),
                            status = obj.optString("status", LiteraryCompetition.STATUS_ACTIVE),
                            rewardBadgeTitle = obj.optString("rewardBadgeTitle"),
                            createdByAdminId = obj.optString("createdByAdminId"),
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
                if (list.isNotEmpty()) _competitions.value = list
            } catch (_: Exception) {
            }
        }

        val rawSubs = readString(KEY_SUBMISSIONS_CACHE, "")
        if (rawSubs.isNotBlank()) {
            try {
                val arr = JSONArray(rawSubs)
                val list = mutableListOf<CompetitionSubmission>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        CompetitionSubmission(
                            id = obj.optString("id"),
                            competitionId = obj.optString("competitionId"),
                            competitionTitle = obj.optString("competitionTitle"),
                            authorId = obj.optString("authorId"),
                            authorName = obj.optString("authorName"),
                            title = obj.optString("title"),
                            category = obj.optString("category"),
                            content = obj.optString("content"),
                            status = obj.optString("status", CompetitionSubmission.STATUS_PENDING),
                            rankTitle = obj.optString("rankTitle"),
                            voteCount = obj.optInt("voteCount", 0),
                            submittedAt = obj.optLong("submittedAt", 0L),
                            approvedByAdminId = obj.optString("approvedByAdminId")
                        )
                    )
                }
                if (list.isNotEmpty()) _competitionSubmissions.value = list
            } catch (_: Exception) {
            }
        }
    }

    private fun saveCompetitionsCache(list: List<LiteraryCompetition>) {
        if (prefs == null) return
        try {
            val arr = JSONArray()
            for (c in list) {
                val obj = JSONObject()
                obj.put("id", c.id)
                obj.put("title", c.title)
                obj.put("theme", c.theme)
                obj.put("category", c.category)
                obj.put("description", c.description)
                obj.put("rules", c.rules)
                obj.put("startDate", c.startDate)
                obj.put("endDate", c.endDate)
                obj.put("status", c.status)
                obj.put("rewardBadgeTitle", c.rewardBadgeTitle)
                obj.put("createdByAdminId", c.createdByAdminId)
                obj.put("createdAt", c.createdAt)
                arr.put(obj)
            }
            writeString(KEY_COMPETITIONS_CACHE, arr.toString())
        } catch (_: Exception) {
        }
    }

    private fun saveSubmissionsCache(list: List<CompetitionSubmission>) {
        if (prefs == null) return
        try {
            val arr = JSONArray()
            for (s in list) {
                val obj = JSONObject()
                obj.put("id", s.id)
                obj.put("competitionId", s.competitionId)
                obj.put("competitionTitle", s.competitionTitle)
                obj.put("authorId", s.authorId)
                obj.put("authorName", s.authorName)
                obj.put("title", s.title)
                obj.put("category", s.category)
                obj.put("content", s.content)
                obj.put("status", s.status)
                obj.put("rankTitle", s.rankTitle)
                obj.put("voteCount", s.voteCount)
                obj.put("submittedAt", s.submittedAt)
                obj.put("approvedByAdminId", s.approvedByAdminId)
                arr.put(obj)
            }
            writeString(KEY_SUBMISSIONS_CACHE, arr.toString())
        } catch (_: Exception) {
        }
    }
}
