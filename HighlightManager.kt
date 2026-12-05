package com.example.service

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.HighlightItem
import com.example.data.model.HighlightPaletteColor
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.UUID

/**
 * সম্পূর্ণ Offline-First Universal Highlight, Personal Note & Private Literary Archive Manager.
 *
 * Core Principles:
 * 1. Universal Literature Reading: Works on ALL published poems, stories, classic literature, and ebooks
 *    by any author while preserving Original Author Attribution (`originalAuthorId`, `originalAuthorName`).
 * 2. Strict UID Data Isolation: Every Highlight, Note, and Quote Card is isolated by `ownerUid`.
 *    User A can never read, edit, or delete User B's highlights or notes.
 * 3. 100% Local Private Storage: SharedPreferences + org.json.JSONArray + org.json.JSONObject
 *    with dual-key backup and non-destructive migration from v1 storage.
 */
class HighlightManager @JvmOverloads constructor(
    context: Context,
    private val prefsName: String = PREFS_NAME
) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    @Volatile
    private var explicitActiveUid: String? = null

    private val _highlightsFlow = MutableStateFlow(loadHighlightsInternal())
    val highlightsFlow: StateFlow<List<HighlightItem>> = _highlightsFlow.asStateFlow()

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
        _highlightsFlow.value = loadHighlightsInternal()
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
     * কোনো নির্দিষ্ট HighlightItem-এ প্রদত্ত UID-এর প্রবেশাধিকার আছে কি না যাচাই করে।
     */
    fun canAccessHighlight(
        item: HighlightItem,
        requestingUid: String = getActiveUserUid()
    ): Boolean {
        val cleanReq = requestingUid.trim().ifEmpty { DEFAULT_LOCAL_UID }
        return item.ownerUid == cleanReq
    }

    /**
     * ১. Save Highlight (নিজের বা অন্য যেকোনো লেখকের প্রকাশিত লেখায় হাইলাইট সংরক্ষণ)
     * একই লেখায় একই সাহিত্যাংশ বা রেঞ্জ পুনরায় হাইলাইট করলে ডুপ্লিকেট না বানিয়ে বিদ্যমানটি আপডেট করে।
     */
    @Synchronized
    @JvmOverloads
    fun saveHighlight(
        storyId: String,
        storyTitle: String,
        category: String,
        highlightedText: String,
        colorHex: String = HighlightPaletteColor.YELLOW.hex,
        personalNote: String = "",
        authorName: String = "",
        startIndex: Int = -1,
        endIndex: Int = -1,
        dateBengali: String = StreakManager.getInstance(appContext).formatDateBengali(System.currentTimeMillis()),
        originalAuthorId: String = "",
        originalContentReference: String = "",
        quoteCardReference: String = ""
    ): HighlightItem {
        val cleanText = highlightedText.trim()
        require(cleanText.isNotEmpty()) { "Highlighted text cannot be empty" }
        val activeUid = getActiveUserUid()
        val cleanStoryId = storyId.trim().ifEmpty { "unknown_story" }
        val normalizedCategory = HighlightItem.normalizeArchiveCategory(category)
        val validColorHex = HighlightPaletteColor.fromHex(colorHex).hex
        val now = System.currentTimeMillis()
        val resolvedContentRef = originalContentReference.trim().ifEmpty { "reader/$cleanStoryId" }

        val currentList = loadHighlightsInternal(activeUid).toMutableList()

        // Check for duplicate or overlapping highlight in the same story for the same ownerUid
        val existingIndex = currentList.indexOfFirst { existing ->
            existing.ownerUid == activeUid &&
                existing.storyId == cleanStoryId && (
                    existing.highlightedText.trim() == cleanText ||
                        (startIndex >= 0 && endIndex > startIndex && existing.startIndex == startIndex && existing.endIndex == endIndex)
                    )
        }

        val savedItem: HighlightItem
        if (existingIndex >= 0) {
            val prev = currentList[existingIndex]
            val resolvedAuthor = authorName.ifBlank { prev.originalAuthorName.ifBlank { prev.authorName } }
            savedItem = prev.copy(
                ownerUid = activeUid,
                storyTitle = storyTitle.ifBlank { prev.storyTitle },
                originalAuthorId = originalAuthorId.ifBlank { prev.originalAuthorId },
                originalAuthorName = resolvedAuthor,
                authorName = resolvedAuthor,
                category = normalizedCategory,
                highlightedText = cleanText,
                colorHex = validColorHex,
                personalNote = if (personalNote.isNotBlank()) personalNote.trim() else prev.personalNote,
                startIndex = if (startIndex >= 0) startIndex else prev.startIndex,
                endIndex = if (endIndex > startIndex) endIndex else prev.endIndex,
                dateBengali = dateBengali.ifBlank { prev.dateBengali },
                updatedAtMillis = now,
                quoteCardReference = quoteCardReference.ifBlank { prev.quoteCardReference },
                originalContentReference = resolvedContentRef.ifBlank { prev.originalContentReference }
            )
            currentList[existingIndex] = savedItem
        } else {
            val resolvedAuthor = authorName.trim()
            savedItem = HighlightItem(
                id = UUID.randomUUID().toString(),
                ownerUid = activeUid,
                storyId = cleanStoryId,
                storyTitle = storyTitle.trim().ifEmpty { "সাহিত্যকর্ম" },
                originalAuthorId = originalAuthorId.trim(),
                originalAuthorName = resolvedAuthor,
                authorName = resolvedAuthor,
                category = normalizedCategory,
                highlightedText = cleanText,
                colorHex = validColorHex,
                personalNote = personalNote.trim(),
                dateBengali = dateBengali,
                startIndex = startIndex,
                endIndex = endIndex,
                createdAtMillis = now,
                updatedAtMillis = now,
                quoteCardReference = quoteCardReference.trim(),
                originalContentReference = resolvedContentRef
            )
            currentList.add(0, savedItem)
        }

        val sorted = currentList.sortedByDescending { it.createdAtMillis }
        persistHighlightsSafe(activeUid, sorted)
        _highlightsFlow.value = sorted
        return savedItem
    }

    /**
     * ২. Edit Highlight (রঙ, টেক্সট বা নোট আপডেট — শুধুমাত্র মালিকের UID দ্বারা অনুমোদিত)
     */
    @Synchronized
    @JvmOverloads
    fun editHighlight(
        highlightId: String,
        newColorHex: String? = null,
        newPersonalNote: String? = null,
        newHighlightedText: String? = null,
        requestingUid: String = getActiveUserUid()
    ): HighlightItem? {
        val activeUid = getActiveUserUid()
        if (requestingUid.trim() != activeUid) return null

        val currentList = loadHighlightsInternal(activeUid).toMutableList()
        val idx = currentList.indexOfFirst { it.id == highlightId }
        if (idx < 0) return null

        val old = currentList[idx]
        if (!canAccessHighlight(old, requestingUid)) return null

        val updated = old.copy(
            colorHex = if (!newColorHex.isNullOrBlank()) HighlightPaletteColor.fromHex(newColorHex).hex else old.colorHex,
            personalNote = newPersonalNote?.trim() ?: old.personalNote,
            highlightedText = if (!newHighlightedText.isNullOrBlank()) newHighlightedText.trim() else old.highlightedText,
            updatedAtMillis = System.currentTimeMillis()
        )
        currentList[idx] = updated
        val sorted = currentList.sortedByDescending { it.createdAtMillis }
        persistHighlightsSafe(activeUid, sorted)
        _highlightsFlow.value = sorted
        return updated
    }

    /**
     * ৩. Delete Highlight (শুধুমাত্র মালিকের UID দ্বারা অনুমোদিত)
     */
    @Synchronized
    @JvmOverloads
    fun deleteHighlight(
        highlightId: String,
        requestingUid: String = getActiveUserUid()
    ): Boolean {
        val activeUid = getActiveUserUid()
        if (requestingUid.trim() != activeUid) return false

        val currentList = loadHighlightsInternal(activeUid).toMutableList()
        val removed = currentList.removeAll { it.id == highlightId && canAccessHighlight(it, requestingUid) }
        if (removed) {
            persistHighlightsSafe(activeUid, currentList)
            _highlightsFlow.value = currentList
        }
        return removed
    }

    /**
     * ৪. Save Personal Note (নির্বাচিত সাহিত্যাংশের সাথে নতুন নোট সংরক্ষণ বা আপডেট)
     */
    @Synchronized
    @JvmOverloads
    fun savePersonalNote(
        storyId: String,
        storyTitle: String,
        category: String,
        highlightedText: String,
        noteText: String,
        colorHex: String = HighlightPaletteColor.YELLOW.hex,
        authorName: String = "",
        startIndex: Int = -1,
        endIndex: Int = -1,
        originalAuthorId: String = "",
        originalContentReference: String = ""
    ): HighlightItem {
        return saveHighlight(
            storyId = storyId,
            storyTitle = storyTitle,
            category = category,
            highlightedText = highlightedText,
            colorHex = colorHex,
            personalNote = noteText.trim(),
            authorName = authorName,
            startIndex = startIndex,
            endIndex = endIndex,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference
        )
    }

    /**
     * ৫. Update Personal Note (বিদ্যমান হাইলাইটের ব্যক্তিগত নোট সম্পাদনা বা মুছে ফেলা)
     */
    @Synchronized
    @JvmOverloads
    fun updatePersonalNote(
        highlightId: String,
        updatedNote: String,
        requestingUid: String = getActiveUserUid()
    ): HighlightItem? {
        return editHighlight(
            highlightId = highlightId,
            newPersonalNote = updatedNote.trim(),
            requestingUid = requestingUid
        )
    }

    /**
     * ৫ক. Record Quote Card Created (কোট কার্ড তৈরি বা শেয়ার করলে সংগ্রহশালার Quote Cards বিভাগে যুক্ত করে)
     */
    @Synchronized
    @JvmOverloads
    fun recordQuoteCardCreated(
        storyId: String,
        storyTitle: String,
        category: String,
        quoteText: String,
        authorName: String = "",
        colorHex: String = HighlightPaletteColor.YELLOW.hex,
        originalAuthorId: String = "",
        originalContentReference: String = "",
        quoteCardRef: String = "quote_card_${System.currentTimeMillis()}"
    ): HighlightItem {
        return saveHighlight(
            storyId = storyId.ifBlank { "quote_${quoteText.hashCode()}" },
            storyTitle = storyTitle,
            category = category,
            highlightedText = quoteText,
            colorHex = colorHex,
            authorName = authorName,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference,
            quoteCardReference = quoteCardRef
        )
    }

    /**
     * ৬. Retrieve All Highlights for Active User (Newest First Sorting)
     */
    @Synchronized
    fun getAllHighlights(): List<HighlightItem> {
        val loaded = loadHighlightsInternal()
        _highlightsFlow.value = loaded
        return loaded
    }

    /**
     * ৭. Retrieve Highlights by Story ID (শুধুমাত্র বর্তমান ব্যবহারকারীর হাইলাইট)
     */
    @Synchronized
    fun getHighlightsByStoryId(storyId: String): List<HighlightItem> {
        val cleanId = storyId.trim()
        return getAllHighlights().filter { it.storyId == cleanId }
    }

    /**
     * ৮. Retrieve Highlights by Category ("কবিতা" অথবা "গল্প")
     */
    @Synchronized
    fun getHighlightsByCategory(category: String): List<HighlightItem> {
        val normalized = HighlightItem.normalizeArchiveCategory(category)
        return getAllHighlights().filter {
            HighlightItem.normalizeArchiveCategory(it.category) == normalized
        }
    }

    /**
     * ৯. Retrieve Highlights with Notes (শুধুমাত্র যেগুলোতে ব্যক্তিগত নোট রয়েছে)
     */
    @Synchronized
    fun getHighlightsWithNotes(): List<HighlightItem> {
        return getAllHighlights().filter { it.personalNote.isNotBlank() }
    }

    /**
     * ১০. Retrieve Highlights by Color (#FFF59D, #A5D6A7, #F48FB1)
     */
    @Synchronized
    fun getHighlightsByColor(colorHex: String): List<HighlightItem> {
        val targetHex = HighlightPaletteColor.fromHex(colorHex).hex
        return getAllHighlights().filter {
            HighlightPaletteColor.fromHex(it.colorHex).hex.equals(targetHex, ignoreCase = true)
        }
    }

    /**
     * ১১. Retrieve Quote Card Items (যেগুলোতে Quote Card তৈরি হয়েছে)
     */
    @Synchronized
    fun getQuoteCardHighlights(): List<HighlightItem> {
        return getAllHighlights().filter { it.hasQuoteCard }
    }

    /**
     * ১২. Search Highlights & Notes in Private Archive
     */
    @Synchronized
    fun searchHighlights(query: String): List<HighlightItem> {
        val q = query.trim()
        if (q.isEmpty()) return getAllHighlights()
        return getAllHighlights().filter { item ->
            item.highlightedText.contains(q, ignoreCase = true) ||
                item.personalNote.contains(q, ignoreCase = true) ||
                item.storyTitle.contains(q, ignoreCase = true) ||
                item.authorName.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true)
        }
    }

    private fun primaryKeyForUid(uid: String): String = "${KEY_HIGHLIGHTS_V2_PREFIX}${uid}_json"
    private fun backupKeyForUid(uid: String): String = "${KEY_HIGHLIGHTS_V2_PREFIX}${uid}_backup_json"

    private fun loadHighlightsInternal(uid: String = getActiveUserUid()): List<HighlightItem> {
        val cleanUid = uid.trim().ifEmpty { DEFAULT_LOCAL_UID }
        val primaryKey = primaryKeyForUid(cleanUid)
        val backupKey = backupKeyForUid(cleanUid)

        val primaryRaw = prefs.getString(primaryKey, null)
        if (!primaryRaw.isNullOrBlank()) {
            parseJsonArraySafe(primaryRaw, cleanUid)?.let { return it }
        }
        val backupRaw = prefs.getString(backupKey, null)
        if (!backupRaw.isNullOrBlank()) {
            parseJsonArraySafe(backupRaw, cleanUid)?.let { return it }
        }

        // One-time non-destructive migration from legacy v1 storage if not migrated yet
        if (!prefs.getBoolean(KEY_V1_MIGRATED_FLAG, false)) {
            val legacyRaw = prefs.getString(KEY_HIGHLIGHTS_JSON, null)
                ?: prefs.getString(KEY_HIGHLIGHTS_BACKUP_JSON, null)
            if (!legacyRaw.isNullOrBlank()) {
                val migrated = parseJsonArraySafe(legacyRaw, cleanUid)
                if (!migrated.isNullOrEmpty()) {
                    persistHighlightsSafe(cleanUid, migrated)
                    prefs.edit().putBoolean(KEY_V1_MIGRATED_FLAG, true).apply()
                    return migrated
                }
            }
            prefs.edit().putBoolean(KEY_V1_MIGRATED_FLAG, true).apply()
        }

        return emptyList()
    }

    private fun parseJsonArraySafe(rawJson: String, expectedUid: String): List<HighlightItem>? {
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<HighlightItem>()
            val seenIds = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = HighlightItem.fromJsonObject(obj) ?: continue
                val itemOwner = parsed.ownerUid.trim()
                if (itemOwner.isNotEmpty() && itemOwner != expectedUid && itemOwner != DEFAULT_LOCAL_UID) {
                    continue
                }
                val normalizedItem = if (parsed.ownerUid != expectedUid) {
                    parsed.copy(ownerUid = expectedUid)
                } else {
                    parsed
                }
                if (seenIds.add(normalizedItem.id)) {
                    result.add(normalizedItem)
                }
            }
            result.sortedByDescending { it.createdAtMillis }
        } catch (_: Exception) {
            null
        }
    }

    private fun persistHighlightsSafe(uid: String, items: List<HighlightItem>) {
        val cleanUid = uid.trim().ifEmpty { DEFAULT_LOCAL_UID }
        val arr = JSONArray()
        items.forEach { item ->
            val ownedItem = if (item.ownerUid == cleanUid) item else item.copy(ownerUid = cleanUid)
            arr.put(ownedItem.toJsonObject())
        }
        val serialized = arr.toString()
        prefs.edit()
            .putString(primaryKeyForUid(cleanUid), serialized)
            .putString(backupKeyForUid(cleanUid), serialized)
            .putBoolean(KEY_V1_MIGRATED_FLAG, true)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "sahityer_iccheghuri_highlights_prefs"
        const val DEFAULT_LOCAL_UID = "guest_local"

        private const val KEY_HIGHLIGHTS_JSON = "highlights_archive_v1_json"
        private const val KEY_HIGHLIGHTS_BACKUP_JSON = "highlights_archive_v1_backup_json"
        private const val KEY_HIGHLIGHTS_V2_PREFIX = "highlights_archive_v2_"
        private const val KEY_V1_MIGRATED_FLAG = "highlights_archive_v1_migrated_to_v2"
        private const val KEY_LAST_ACTIVE_UID = "highlights_last_active_uid"

        @Volatile
        private var INSTANCE: HighlightManager? = null

        @JvmStatic
        fun getInstance(context: Context): HighlightManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HighlightManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
