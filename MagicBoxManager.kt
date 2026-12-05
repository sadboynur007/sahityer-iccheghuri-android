package com.example.data.repository

import android.content.SharedPreferences
import com.example.data.model.MagicBoxChallenge
import com.example.data.model.MagicBoxFavorite
import com.example.data.model.MagicBoxGift
import com.example.data.model.MagicBoxReadingHistory
import com.example.data.model.MagicBoxSelector
import com.example.data.model.User
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 🪁 ইচ্ছেঘুড়ির জাদুর বাক্স — Free-Plan Data Manager
 *
 * Strictly adheres to the Zero-Extra-Cost Spark Free-Plan Policy:
 * - No continuous realtime listeners (avoids idle read amplification).
 * - Session-deduplicated bounded queries (.limit(20..30)).
 * - Local SharedPreferences JSON cache for instant startup & full offline support.
 * - Strict separation between public published content and per-user favorites/history.
 * - Strict Admin/Super Admin authorization gate for all CMS mutations.
 */
class MagicBoxManager(
    private val prefs: SharedPreferences,
    private val ensureFirebaseInitialized: () -> Unit
) {
    companion object {
        const val COLLECTION_GIFTS = "magic_box_gifts"
        const val COLLECTION_CHALLENGES = "magic_box_challenges"
        const val COLLECTION_FAVORITES = "magic_box_favorites"
        const val COLLECTION_HISTORY = "magic_box_reading_history"

        private const val PREF_GIFTS = "cached_magic_box_gifts_json"
        private const val PREF_CHALLENGES = "cached_magic_box_challenges_json"
        private const val PREF_FAVORITES = "cached_magic_box_favorites_json"
        private const val PREF_HISTORY = "cached_magic_box_history_json"
        private const val PREF_OPENED_DATE = "magic_box_opened_date_kolkata"
    }

    private var hasFetchedSession = false
    private var lastFetchedAsAdmin = false

    private val _allGifts = MutableStateFlow<List<MagicBoxGift>>(emptyList())
    val allGifts: StateFlow<List<MagicBoxGift>> = _allGifts.asStateFlow()

    private val _todayGift = MutableStateFlow<MagicBoxGift?>(null)
    val todayGift: StateFlow<MagicBoxGift?> = _todayGift.asStateFlow()

    private val _allChallenges = MutableStateFlow<List<MagicBoxChallenge>>(emptyList())
    val allChallenges: StateFlow<List<MagicBoxChallenge>> = _allChallenges.asStateFlow()

    private val _activeChallenges = MutableStateFlow<List<MagicBoxChallenge>>(emptyList())
    val activeChallenges: StateFlow<List<MagicBoxChallenge>> = _activeChallenges.asStateFlow()

    private val _favorites = MutableStateFlow<List<MagicBoxFavorite>>(emptyList())
    val favorites: StateFlow<List<MagicBoxFavorite>> = _favorites.asStateFlow()

    private val _readingHistory = MutableStateFlow<List<MagicBoxReadingHistory>>(emptyList())
    val readingHistory: StateFlow<List<MagicBoxReadingHistory>> = _readingHistory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isOpenedToday = MutableStateFlow(false)
    val isOpenedToday: StateFlow<Boolean> = _isOpenedToday.asStateFlow()

    init {
        val cachedGifts = loadCachedGifts().ifEmpty { MagicBoxGift.getDefaultGifts() }
        val cachedChallenges = loadCachedChallenges().ifEmpty { MagicBoxChallenge.getDefaultChallenges() }
        _allGifts.value = cachedGifts
        _allChallenges.value = cachedChallenges
        _favorites.value = loadCachedFavorites()
        _readingHistory.value = loadCachedHistory()
        recomputeDailySelection()
        checkOpenedTodayState()
    }

    private fun checkOpenedTodayState() {
        val today = MagicBoxSelector.getTodayDateStringKolkata()
        val lastOpened = prefs.getString(PREF_OPENED_DATE, "") ?: ""
        _isOpenedToday.value = (lastOpened == today)
    }

    fun recomputeDailySelection(dateStr: String = MagicBoxSelector.getTodayDateStringKolkata()) {
        _todayGift.value = MagicBoxSelector.selectGiftForDate(_allGifts.value, dateStr)
        _activeChallenges.value = MagicBoxSelector.selectActiveChallengesForDate(_allChallenges.value, dateStr)
        checkOpenedTodayState()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun requireAuthorizedAdmin(user: User?): User {
        if (user == null || !user.isAdminUser()) {
            throw SecurityException("নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত অ্যাডমিন জাদুর বাক্স পরিচালনা করতে পারবেন।")
        }
        return user
    }

    suspend fun refreshIfNeeded(currentUser: User?, force: Boolean = false) = withContext(Dispatchers.IO) {
        val isAdmin = currentUser?.isAdminUser() == true
        if (hasFetchedSession && !force && isAdmin == lastFetchedAsAdmin) {
            recomputeDailySelection()
            return@withContext
        }
        _isLoading.value = true
        _errorMessage.value = null
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()

            // 1. Fetch Gifts (bounded to 25 documents to protect Spark free quota)
            val giftsQuery = if (isAdmin) {
                fs.collection(COLLECTION_GIFTS).limit(30)
            } else {
                fs.collection(COLLECTION_GIFTS)
                    .whereEqualTo("status", MagicBoxGift.STATUS_PUBLISHED)
                    .limit(20)
            }
            val giftSnap = Tasks.await(giftsQuery.get(), 6, TimeUnit.SECONDS)
            val fetchedGifts = giftSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                MagicBoxGift.fromMap(doc.id, data)
            }

            if (fetchedGifts.isNotEmpty()) {
                val mergedGifts = mergeWithDefaultsIfNeeded(fetchedGifts)
                _allGifts.value = mergedGifts
                saveCachedGifts(mergedGifts)
            } else if (_allGifts.value.isEmpty()) {
                val defaults = MagicBoxGift.getDefaultGifts()
                _allGifts.value = defaults
                saveCachedGifts(defaults)
            }

            // 2. Fetch Challenges (bounded to 15 documents)
            val challengesQuery = if (isAdmin) {
                fs.collection(COLLECTION_CHALLENGES).limit(20)
            } else {
                fs.collection(COLLECTION_CHALLENGES)
                    .whereEqualTo("status", MagicBoxGift.STATUS_PUBLISHED)
                    .limit(15)
            }
            val chSnap = Tasks.await(challengesQuery.get(), 6, TimeUnit.SECONDS)
            val fetchedChallenges = chSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                MagicBoxChallenge.fromMap(doc.id, data)
            }

            if (fetchedChallenges.isNotEmpty()) {
                _allChallenges.value = fetchedChallenges.sortedByDescending { it.updatedAt }
                saveCachedChallenges(_allChallenges.value)
            } else if (_allChallenges.value.isEmpty()) {
                val defaults = MagicBoxChallenge.getDefaultChallenges()
                _allChallenges.value = defaults
                saveCachedChallenges(defaults)
            }

            // 3. Fetch User Favorites & History only if signed in (bounded to 25 docs)
            if (currentUser != null && currentUser.id.isNotBlank()) {
                try {
                    val favSnap = Tasks.await(
                        fs.collection(COLLECTION_FAVORITES)
                            .whereEqualTo("userId", currentUser.id)
                            .limit(25)
                            .get(),
                        5,
                        TimeUnit.SECONDS
                    )
                    val remoteFavs = favSnap.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        MagicBoxFavorite.fromMap(doc.id, data)
                    }.sortedByDescending { it.savedAt }
                    if (remoteFavs.isNotEmpty()) {
                        _favorites.value = remoteFavs
                        saveCachedFavorites(remoteFavs)
                    }
                } catch (_: Exception) {
                    // Keep local favorites on error
                }
            }

            hasFetchedSession = true
            lastFetchedAsAdmin = isAdmin
            _isOffline.value = false
            recomputeDailySelection()
        } catch (e: Exception) {
            // Graceful fallback to local cached/default content without crashing
            _isOffline.value = true
            if (_allGifts.value.isEmpty()) {
                _allGifts.value = MagicBoxGift.getDefaultGifts()
            }
            if (_allChallenges.value.isEmpty()) {
                _allChallenges.value = MagicBoxChallenge.getDefaultChallenges()
            }
            recomputeDailySelection()
        } finally {
            _isLoading.value = false
        }
    }

    private fun mergeWithDefaultsIfNeeded(remote: List<MagicBoxGift>): List<MagicBoxGift> {
        val byId = LinkedHashMap<String, MagicBoxGift>()
        for (g in remote.sortedByDescending { it.updatedAt }) {
            byId[g.id] = g
        }
        return byId.values.toList()
    }

    fun openTodayBox(currentUser: User?) {
        val today = MagicBoxSelector.getTodayDateStringKolkata()
        prefs.edit().putString(PREF_OPENED_DATE, today).apply()
        _isOpenedToday.value = true

        val gift = _todayGift.value ?: return
        val uid = currentUser?.id?.ifBlank { "guest_local" } ?: "guest_local"
        val historyId = "${uid}_${gift.id}_$today"
        val entry = MagicBoxReadingHistory(
            id = historyId,
            userId = uid,
            giftId = gift.id,
            giftTitle = gift.title,
            giftSubtitle = gift.subtitle,
            openedDate = today,
            openedAt = System.currentTimeMillis()
        )
        val updatedHistory = (listOf(entry) + _readingHistory.value.filterNot { it.id == historyId })
            .take(50)
        _readingHistory.value = updatedHistory
        saveCachedHistory(updatedHistory)

        // Optional lightweight Firestore sync only if authenticated user (deterministic doc ID prevents duplicates)
        if (currentUser != null && currentUser.id.isNotBlank()) {
            try {
                ensureFirebaseInitialized()
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_HISTORY)
                    .document(historyId)
                    .set(entry.toMap(), SetOptions.merge())
            } catch (_: Exception) {
                // Local history is already saved
            }
        }
    }

    fun toggleFavorite(gift: MagicBoxGift, currentUser: User?): Boolean {
        val uid = currentUser?.id?.ifBlank { "guest_local" } ?: "guest_local"
        val favId = "${uid}_${gift.id}"
        val existing = _favorites.value.any { it.giftId == gift.id }

        return if (existing) {
            removeFavorite(gift.id, currentUser)
            false
        } else {
            val fav = MagicBoxFavorite(
                id = favId,
                userId = uid,
                giftId = gift.id,
                giftTitle = gift.title,
                giftSubtitle = gift.subtitle,
                poemSnippet = gift.poemContent.lineSequence().firstOrNull().orEmpty(),
                quoteSnippet = gift.inspirationalQuote,
                savedAt = System.currentTimeMillis()
            )
            val updated = listOf(fav) + _favorites.value.filterNot { it.giftId == gift.id }
            _favorites.value = updated
            saveCachedFavorites(updated)

            if (currentUser != null && currentUser.id.isNotBlank()) {
                try {
                    ensureFirebaseInitialized()
                    FirebaseFirestore.getInstance()
                        .collection(COLLECTION_FAVORITES)
                        .document(favId)
                        .set(fav.toMap(), SetOptions.merge())
                } catch (_: Exception) {
                    // Local cache already updated
                }
            }
            true
        }
    }

    fun removeFavorite(giftId: String, currentUser: User?) {
        val uid = currentUser?.id?.ifBlank { "guest_local" } ?: "guest_local"
        val favId = "${uid}_$giftId"
        val updated = _favorites.value.filterNot { it.giftId == giftId }
        _favorites.value = updated
        saveCachedFavorites(updated)

        if (currentUser != null && currentUser.id.isNotBlank()) {
            try {
                ensureFirebaseInitialized()
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_FAVORITES)
                    .document(favId)
                    .delete()
            } catch (_: Exception) {
                // Non-blocking
            }
        }
    }

    // =========================================================
    // ADMIN OPERATIONS (Strictly Admin/Super-Admin Gated)
    // =========================================================

    suspend fun saveGift(gift: MagicBoxGift, adminUser: User?): Result<MagicBoxGift> = withContext(Dispatchers.IO) {
        try {
            val admin = requireAuthorizedAdmin(adminUser)
            if (gift.title.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("উপহারের শিরোনাম খালি রাখা যাবে না।"))
            }
            val now = System.currentTimeMillis()
            val giftId = gift.id.ifBlank { "magic_gift_" + UUID.randomUUID().toString().replace("-", "").take(12) }
            val finalGift = gift.copy(
                id = giftId,
                createdByAdminId = gift.createdByAdminId.ifBlank { admin.id },
                updatedAt = now
            )

            // Update local state & cache immediately
            val updatedList = (listOf(finalGift) + _allGifts.value.filterNot { it.id == giftId })
                .sortedWith(compareBy<MagicBoxGift> { it.priorityOrder }.thenByDescending { it.updatedAt })
            _allGifts.value = updatedList
            saveCachedGifts(updatedList)
            recomputeDailySelection()

            // Sync to Firestore if available
            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                Tasks.await(
                    fs.collection(COLLECTION_GIFTS).document(giftId).set(finalGift.toMap(), SetOptions.merge()),
                    6,
                    TimeUnit.SECONDS
                )
            } catch (_: Exception) {
                // Kept safely in local cache even when offline/emulator
            }

            Result.success(finalGift)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateGiftStatus(
        giftId: String,
        newStatus: String,
        isArchived: Boolean,
        adminUser: User?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedAdmin(adminUser)
            val now = System.currentTimeMillis()
            val updatedList = _allGifts.value.map {
                if (it.id == giftId) it.copy(status = newStatus, isArchived = isArchived, updatedAt = now) else it
            }
            _allGifts.value = updatedList
            saveCachedGifts(updatedList)
            recomputeDailySelection()

            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                Tasks.await(
                    fs.collection(COLLECTION_GIFTS).document(giftId).set(
                        mapOf(
                            "status" to newStatus,
                            "isArchived" to isArchived,
                            "updatedAt" to now
                        ),
                        SetOptions.merge()
                    ),
                    6,
                    TimeUnit.SECONDS
                )
            } catch (_: Exception) {
                // Local state updated
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteGift(giftId: String, adminUser: User?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedAdmin(adminUser)
            val updatedList = _allGifts.value.filterNot { it.id == giftId }
            _allGifts.value = updatedList
            saveCachedGifts(updatedList)
            recomputeDailySelection()

            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                Tasks.await(fs.collection(COLLECTION_GIFTS).document(giftId).delete(), 6, TimeUnit.SECONDS)
            } catch (_: Exception) {
                // Non-blocking
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveChallenge(challenge: MagicBoxChallenge, adminUser: User?): Result<MagicBoxChallenge> = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedAdmin(adminUser)
            if (challenge.title.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("চ্যালেঞ্জের শিরোনাম আবশ্যক।"))
            }
            val now = System.currentTimeMillis()
            val chId = challenge.id.ifBlank { "magic_ch_" + UUID.randomUUID().toString().replace("-", "").take(12) }
            val finalCh = challenge.copy(id = chId, updatedAt = now)

            val updatedList = (listOf(finalCh) + _allChallenges.value.filterNot { it.id == chId })
                .sortedByDescending { it.updatedAt }
            _allChallenges.value = updatedList
            saveCachedChallenges(updatedList)
            recomputeDailySelection()

            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                Tasks.await(
                    fs.collection(COLLECTION_CHALLENGES).document(chId).set(finalCh.toMap(), SetOptions.merge()),
                    6,
                    TimeUnit.SECONDS
                )
            } catch (_: Exception) {
                // Kept in local cache
            }
            Result.success(finalCh)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteChallenge(challengeId: String, adminUser: User?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedAdmin(adminUser)
            val updatedList = _allChallenges.value.filterNot { it.id == challengeId }
            _allChallenges.value = updatedList
            saveCachedChallenges(updatedList)
            recomputeDailySelection()

            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                Tasks.await(fs.collection(COLLECTION_CHALLENGES).document(challengeId).delete(), 6, TimeUnit.SECONDS)
            } catch (_: Exception) {
                // Non-blocking
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================
    // LOCAL JSON CACHE SERIALIZATION
    // =========================================================

    private fun loadCachedGifts(): List<MagicBoxGift> {
        return try {
            val raw = prefs.getString(PREF_GIFTS, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val result = mutableListOf<MagicBoxGift>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val map = jsonToMap(obj)
                result.add(MagicBoxGift.fromMap(obj.optString("id", ""), map))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedGifts(list: List<MagicBoxGift>) {
        try {
            val arr = JSONArray()
            for (item in list) {
                arr.put(JSONObject(item.toMap().filterValues { it != null }))
            }
            prefs.edit().putString(PREF_GIFTS, arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadCachedChallenges(): List<MagicBoxChallenge> {
        return try {
            val raw = prefs.getString(PREF_CHALLENGES, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val result = mutableListOf<MagicBoxChallenge>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val map = jsonToMap(obj)
                result.add(MagicBoxChallenge.fromMap(obj.optString("id", ""), map))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedChallenges(list: List<MagicBoxChallenge>) {
        try {
            val arr = JSONArray()
            for (item in list) {
                arr.put(JSONObject(item.toMap().filterValues { it != null }))
            }
            prefs.edit().putString(PREF_CHALLENGES, arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadCachedFavorites(): List<MagicBoxFavorite> {
        return try {
            val raw = prefs.getString(PREF_FAVORITES, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val result = mutableListOf<MagicBoxFavorite>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(MagicBoxFavorite.fromMap(obj.optString("id", ""), jsonToMap(obj)))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedFavorites(list: List<MagicBoxFavorite>) {
        try {
            val arr = JSONArray()
            for (item in list) {
                arr.put(JSONObject(item.toMap().filterValues { it != null }))
            }
            prefs.edit().putString(PREF_FAVORITES, arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadCachedHistory(): List<MagicBoxReadingHistory> {
        return try {
            val raw = prefs.getString(PREF_HISTORY, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val result = mutableListOf<MagicBoxReadingHistory>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(MagicBoxReadingHistory.fromMap(obj.optString("id", ""), jsonToMap(obj)))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedHistory(list: List<MagicBoxReadingHistory>) {
        try {
            val arr = JSONArray()
            for (item in list) {
                arr.put(JSONObject(item.toMap().filterValues { it != null }))
            }
            prefs.edit().putString(PREF_HISTORY, arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun jsonToMap(obj: JSONObject): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.opt(k)
        }
        return map
    }
}
