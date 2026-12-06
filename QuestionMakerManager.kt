package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PageDesignConfig
import com.example.data.model.QuestionBankSortOption
import com.example.data.model.QuestionDifficulty
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionMakerDashboardStats
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionPaperMode
import com.example.data.model.QuestionSection
import com.example.data.model.User
import com.example.data.model.WrittenQuestionSubtype
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Offline-First, All-Users Question Maker Studio Manager.
 *
 * Security & Architecture Guarantees:
 * 1. Open to ALL users: Guest (`currentUser == null`), Registered Normal Users, Writers, Admins, Super Admins.
 * 2. Strict Per-User Partitioning: Every user's Question Bank, Saved Question Papers, and Drafts are stored in
 *    an isolated directory (`filesDir/question_maker_store/<ownerKey>/`) and tagged with `ownerUid`.
 * 3. Snapshot Immutability: Importing a question from the Personal Question Bank into a Question Paper creates
 *    a deep snapshot (`deepCopySnapshot()`). Editing or deleting the bank item NEVER mutates saved papers.
 * 4. Answer Key Separation: Shared public papers strip `correctAnswer`, `explanation`, and `modelAnswer`.
 * 5. Zero Room DB Touch: Does not modify `AppDatabase` (`version = 10`), eliminating any migration risk.
 */
class QuestionMakerManager(
    private val context: Context,
    private val prefs: SharedPreferences,
    private val ensureFirebaseReady: () -> Boolean = { false }
) {
    companion object {
        const val COLLECTION_QUESTION_BANK = "question_bank"
        const val COLLECTION_QUESTION_PAPERS = "question_papers"
        const val COLLECTION_QUESTION_DRAFTS = "question_paper_drafts"
        const val COLLECTION_SHARED_PAPERS = "shared_question_papers"
        private const val MAX_UNDO_HISTORY = 35
    }

    private val rootStoreDir: File = File(context.filesDir, "question_maker_store").apply { mkdirs() }

    private val _activeOwnerUid = MutableStateFlow(QuestionItem.GUEST_OWNER_KEY)
    val activeOwnerUid: StateFlow<String> = _activeOwnerUid.asStateFlow()

    private val _activeOwnerName = MutableStateFlow("অতিথি ব্যবহারকারী")
    val activeOwnerName: StateFlow<String> = _activeOwnerName.asStateFlow()

    private val _activeRoleLabelBn = MutableStateFlow("অতিথি মোড (লোকাল)")
    val activeRoleLabelBn: StateFlow<String> = _activeRoleLabelBn.asStateFlow()

    private val _personalQuestionBank = MutableStateFlow<List<QuestionItem>>(emptyList())
    val personalQuestionBank: StateFlow<List<QuestionItem>> = _personalQuestionBank.asStateFlow()

    private val _savedQuestionPapers = MutableStateFlow<List<QuestionPaperDocument>>(emptyList())
    val savedQuestionPapers: StateFlow<List<QuestionPaperDocument>> = _savedQuestionPapers.asStateFlow()

    private val _draftQuestionPapers = MutableStateFlow<List<QuestionPaperDocument>>(emptyList())
    val draftQuestionPapers: StateFlow<List<QuestionPaperDocument>> = _draftQuestionPapers.asStateFlow()

    private val _sharedQuestionPapers = MutableStateFlow<List<QuestionPaperDocument>>(emptyList())
    val sharedQuestionPapers: StateFlow<List<QuestionPaperDocument>> = _sharedQuestionPapers.asStateFlow()

    private val _workingPaper = MutableStateFlow(createDefaultWorkingPaper(QuestionItem.GUEST_OWNER_KEY, "অতিথি ব্যবহারকারী"))
    val workingPaper: StateFlow<QuestionPaperDocument> = _workingPaper.asStateFlow()

    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _dashboardStats = MutableStateFlow(QuestionMakerDashboardStats())
    val dashboardStats: StateFlow<QuestionMakerDashboardStats> = _dashboardStats.asStateFlow()

    private val _lastAutoSaveTimestamp = MutableStateFlow(0L)
    val lastAutoSaveTimestamp: StateFlow<Long> = _lastAutoSaveTimestamp.asStateFlow()

    init {
        reloadActiveOwnerPartition()
    }

    /**
     * Verifies that Question Maker is accessible to ALL user types (Guest, Normal User, Admin, Super Admin).
     */
    fun canAccessQuestionMaker(user: User?): Boolean {
        // Explicitly open to all users (Guest when user == null, or any active user role)
        return user == null || !user.isDisabled
    }

    fun resolveRoleLabelBn(user: User?): String {
        if (user == null || user.id.isBlank()) return "অতিথি মোড (লোকাল সংরক্ষণ)"
        return when {
            user.isSuperAdmin -> "সুপার অ্যাডমিন (ব্যক্তিগত স্টুডিও)"
            user.isAdminUser() -> "প্রশাসক / অ্যাডমিন (ব্যক্তিগত স্টুডিও)"
            user.role.equals(User.ROLE_WRITER, ignoreCase = true) -> "লেখক ও শিক্ষক (ব্যক্তিগত স্টুডিও)"
            else -> "নিবন্ধিত ব্যবহারকারী (ব্যক্তিগত স্টুডিও)"
        }
    }

    /**
     * Switches the active data partition whenever the logged-in user changes.
     * Never leaks data across different `ownerUid` partitions.
     */
    @Synchronized
    fun onActiveUserChanged(user: User?) {
        val nextOwnerUid = user?.id?.trim()?.takeIf { it.isNotBlank() } ?: QuestionItem.GUEST_OWNER_KEY
        val nextOwnerName = user?.name?.trim()?.takeIf { it.isNotBlank() }
            ?: if (nextOwnerUid == QuestionItem.GUEST_OWNER_KEY) "অতিথি ব্যবহারকারী" else "নিবন্ধিত ব্যবহারকারী"
        val nextRoleLabel = resolveRoleLabelBn(user)

        val ownerChanged = _activeOwnerUid.value != nextOwnerUid
        _activeOwnerUid.value = nextOwnerUid
        _activeOwnerName.value = nextOwnerName
        _activeRoleLabelBn.value = nextRoleLabel

        if (ownerChanged) {
            undoStack.clear()
            redoStack.clear()
            updateUndoRedoFlags()
            reloadActiveOwnerPartition()
        } else {
            refreshDashboardStats()
        }
    }

    private fun sanitizeOwnerDirName(ownerUid: String): String {
        val safe = ownerUid.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return safe.ifBlank { QuestionItem.GUEST_OWNER_KEY }
    }

    private fun ownerDir(ownerUid: String = _activeOwnerUid.value): File {
        return File(rootStoreDir, sanitizeOwnerDirName(ownerUid)).apply { mkdirs() }
    }

    private fun bankFile(ownerUid: String = _activeOwnerUid.value): File =
        File(ownerDir(ownerUid), "question_bank.json")

    private fun papersFile(ownerUid: String = _activeOwnerUid.value): File =
        File(ownerDir(ownerUid), "question_papers.json")

    private fun draftsFile(ownerUid: String = _activeOwnerUid.value): File =
        File(ownerDir(ownerUid), "question_paper_drafts.json")

    private fun workingPaperFile(ownerUid: String = _activeOwnerUid.value): File =
        File(ownerDir(ownerUid), "active_working_paper.json")

    private fun sharedPapersFile(): File =
        File(rootStoreDir, "shared_question_papers_public.json")

    @Synchronized
    fun reloadActiveOwnerPartition() {
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value

        val loadedBank = readQuestionsFromFile(bankFile(uid), uid)
        val loadedPapers = readPapersFromFile(papersFile(uid), uid)
        val loadedDrafts = readPapersFromFile(draftsFile(uid), uid)
        val loadedShared = readSharedPapersFromFile(sharedPapersFile())

        _personalQuestionBank.value = loadedBank
        _savedQuestionPapers.value = loadedPapers
        _draftQuestionPapers.value = loadedDrafts
        _sharedQuestionPapers.value = loadedShared

        val activeFile = workingPaperFile(uid)
        val restoredWorking = if (activeFile.exists()) {
            runCatching {
                val raw = activeFile.readText(Charsets.UTF_8)
                val doc = QuestionPaperDocument.fromJson(JSONObject(raw))
                if (doc.ownerUid == uid) doc else null
            }.getOrNull()
        } else null

        _workingPaper.value = restoredWorking ?: createDefaultWorkingPaper(uid, name)
        refreshDashboardStats()
    }

    private fun createDefaultWorkingPaper(ownerUid: String, ownerName: String): QuestionPaperDocument {
        return QuestionPaperDocument(
            id = UUID.randomUUID().toString(),
            ownerUid = ownerUid,
            ownerName = ownerName,
            examInfo = ExamHeaderInfo(
                institutionName = "আদর্শ বিদ্যাপীঠ ও সাহিত্য একাডেমি",
                examTitle = "মডেল টেস্ট পরীক্ষা - ২০২৬",
                examType = "মডেল টেস্ট",
                className = "দশম শ্রেণি",
                subjectName = "বাংলা প্রথম পত্র",
                subjectCode = "১০১",
                chapterOrTopic = "গদ্য ও কবিতা",
                examDate = "১৫ নভেম্বর ২০২৬",
                durationText = "২ ঘণ্টা ৩০ মিনিট",
                fullMarks = 50.0,
                passMarks = 17.0
            ),
            paperMode = QuestionPaperMode.MIXED,
            sections = listOf(
                QuestionSection(
                    id = "sec_mcq_default",
                    title = "ক বিভাগ — বহুনির্বাচনি প্রশ্ন (MCQ)",
                    instruction = "সঠিক উত্তরটি নির্বাচন করো। প্রতিটি প্রশ্নের মান ১।"
                ),
                QuestionSection(
                    id = "sec_written_default",
                    title = "খ বিভাগ — সৃজনশীল ও লিখিত প্রশ্ন",
                    instruction = "প্রদত্ত প্রশ্নগুলোর উত্তর দাও। ডান পাশের সংখ্যা পূর্ণমান জ্ঞাপক।"
                )
            ),
            pageDesign = PageDesignConfig()
        )
    }

    private fun readQuestionsFromFile(file: File, expectedOwnerUid: String): List<QuestionItem> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val list = mutableListOf<QuestionItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val item = QuestionItem.fromJson(obj)
                // Enforce strict owner isolation on read
                if (item.ownerUid == expectedOwnerUid) {
                    list.add(item)
                }
            }
            list.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private fun writeQuestionsToFile(file: File, items: List<QuestionItem>, ownerUid: String) {
        runCatching {
            val arr = JSONArray()
            items.filter { it.ownerUid == ownerUid }.forEach { arr.put(it.toJson(includeAnswers = true)) }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun readPapersFromFile(file: File, expectedOwnerUid: String): List<QuestionPaperDocument> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val list = mutableListOf<QuestionPaperDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val doc = QuestionPaperDocument.fromJson(obj)
                // Enforce strict owner isolation on read
                if (doc.ownerUid == expectedOwnerUid) {
                    list.add(doc)
                }
            }
            list.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private fun writePapersToFile(file: File, papers: List<QuestionPaperDocument>, ownerUid: String) {
        runCatching {
            val arr = JSONArray()
            papers.filter { it.ownerUid == ownerUid }.forEach { arr.put(it.toJson(includeAnswers = true)) }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun readSharedPapersFromFile(file: File): List<QuestionPaperDocument> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val list = mutableListOf<QuestionPaperDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val doc = QuestionPaperDocument.fromJson(obj)
                if (doc.isSharedPublicly) {
                    list.add(doc)
                }
            }
            list.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private fun writeSharedPapersToFile(file: File, papers: List<QuestionPaperDocument>) {
        runCatching {
            val arr = JSONArray()
            // Always strip answers when writing to shared public repository
            papers.filter { it.isSharedPublicly }.forEach { arr.put(it.toJson(includeAnswers = false)) }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun persistWorkingPaperLocally(doc: QuestionPaperDocument) {
        val uid = _activeOwnerUid.value
        val ownedDoc = doc.copy(
            ownerUid = uid,
            ownerName = _activeOwnerName.value,
            updatedAt = System.currentTimeMillis()
        )
        _workingPaper.value = ownedDoc
        runCatching {
            workingPaperFile(uid).writeText(ownedDoc.toJson(includeAnswers = true).toString(), Charsets.UTF_8)
            _lastAutoSaveTimestamp.value = ownedDoc.updatedAt
        }
    }

    private fun pushUndoSnapshot() {
        val currentJson = _workingPaper.value.toJson(includeAnswers = true).toString()
        if (undoStack.lastOrNull() != currentJson) {
            if (undoStack.size >= MAX_UNDO_HISTORY) {
                undoStack.removeFirst()
            }
            undoStack.addLast(currentJson)
        }
        redoStack.clear()
        updateUndoRedoFlags()
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    @Synchronized
    fun undoWorkingPaperEdit(): Boolean {
        if (undoStack.isEmpty()) return false
        val currentJson = _workingPaper.value.toJson(includeAnswers = true).toString()
        redoStack.addLast(currentJson)
        val previousJson = undoStack.removeLast()
        runCatching {
            val restored = QuestionPaperDocument.fromJson(JSONObject(previousJson))
            persistWorkingPaperLocally(restored)
        }
        updateUndoRedoFlags()
        return true
    }

    @Synchronized
    fun redoWorkingPaperEdit(): Boolean {
        if (redoStack.isEmpty()) return false
        val currentJson = _workingPaper.value.toJson(includeAnswers = true).toString()
        undoStack.addLast(currentJson)
        val nextJson = redoStack.removeLast()
        runCatching {
            val restored = QuestionPaperDocument.fromJson(JSONObject(nextJson))
            persistWorkingPaperLocally(restored)
        }
        updateUndoRedoFlags()
        return true
    }

    // =========================================================================
    // GUEST-TO-ACCOUNT SAFE IMPORT (Requires Explicit User Confirmation)
    // =========================================================================

    fun hasGuestDataAvailableForImport(): Boolean {
        val uid = _activeOwnerUid.value
        if (uid == QuestionItem.GUEST_OWNER_KEY) return false
        val guestBank = readQuestionsFromFile(bankFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)
        val guestPapers = readPapersFromFile(papersFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)
        val guestDrafts = readPapersFromFile(draftsFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)
        return guestBank.isNotEmpty() || guestPapers.isNotEmpty() || guestDrafts.isNotEmpty()
    }

    /**
     * Imports local Guest questions, papers, and drafts into the currently logged-in user's account
     * ONLY when the user explicitly confirms. Never overwrites existing account data.
     */
    @Synchronized
    fun importGuestDataIntoActiveAccount(clearGuestAfterImport: Boolean = true): Int {
        val targetUid = _activeOwnerUid.value
        val targetName = _activeOwnerName.value
        if (targetUid == QuestionItem.GUEST_OWNER_KEY) return 0

        val guestBank = readQuestionsFromFile(bankFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)
        val guestPapers = readPapersFromFile(papersFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)
        val guestDrafts = readPapersFromFile(draftsFile(QuestionItem.GUEST_OWNER_KEY), QuestionItem.GUEST_OWNER_KEY)

        var importedCount = 0

        if (guestBank.isNotEmpty()) {
            val currentIds = _personalQuestionBank.value.map { it.id }.toSet()
            val migratedBank = guestBank.map { q ->
                val newId = if (currentIds.contains(q.id)) UUID.randomUUID().toString() else q.id
                q.copy(id = newId, ownerUid = targetUid, ownerName = targetName, updatedAt = System.currentTimeMillis())
            }
            val mergedBank = (migratedBank + _personalQuestionBank.value).distinctBy { it.id }
            _personalQuestionBank.value = mergedBank
            writeQuestionsToFile(bankFile(targetUid), mergedBank, targetUid)
            importedCount += migratedBank.size
        }

        if (guestPapers.isNotEmpty()) {
            val currentPaperIds = _savedQuestionPapers.value.map { it.id }.toSet()
            val migratedPapers = guestPapers.map { p ->
                val newId = if (currentPaperIds.contains(p.id)) UUID.randomUUID().toString() else p.id
                p.copy(
                    id = newId,
                    ownerUid = targetUid,
                    ownerName = targetName,
                    sections = p.sections.map { sec ->
                        sec.copy(questions = sec.questions.map { q -> q.copy(ownerUid = targetUid, ownerName = targetName) })
                    },
                    updatedAt = System.currentTimeMillis()
                )
            }
            val mergedPapers = (migratedPapers + _savedQuestionPapers.value).distinctBy { it.id }
            _savedQuestionPapers.value = mergedPapers
            writePapersToFile(papersFile(targetUid), mergedPapers, targetUid)
            importedCount += migratedPapers.size
        }

        if (guestDrafts.isNotEmpty()) {
            val currentDraftIds = _draftQuestionPapers.value.map { it.id }.toSet()
            val migratedDrafts = guestDrafts.map { d ->
                val newId = if (currentDraftIds.contains(d.id)) UUID.randomUUID().toString() else d.id
                d.copy(
                    id = newId,
                    ownerUid = targetUid,
                    ownerName = targetName,
                    sections = d.sections.map { sec ->
                        sec.copy(questions = sec.questions.map { q -> q.copy(ownerUid = targetUid, ownerName = targetName) })
                    },
                    updatedAt = System.currentTimeMillis()
                )
            }
            val mergedDrafts = (migratedDrafts + _draftQuestionPapers.value).distinctBy { it.id }
            _draftQuestionPapers.value = mergedDrafts
            writePapersToFile(draftsFile(targetUid), mergedDrafts, targetUid)
            importedCount += migratedDrafts.size
        }

        if (clearGuestAfterImport) {
            runCatching {
                bankFile(QuestionItem.GUEST_OWNER_KEY).delete()
                papersFile(QuestionItem.GUEST_OWNER_KEY).delete()
                draftsFile(QuestionItem.GUEST_OWNER_KEY).delete()
                workingPaperFile(QuestionItem.GUEST_OWNER_KEY).delete()
            }
        }

        refreshDashboardStats()
        return importedCount
    }

    // =========================================================================
    // PERSONAL QUESTION BANK CRUD, SEARCH, FILTER, SORT & BULK OPERATIONS
    // =========================================================================

    @Synchronized
    fun saveQuestionToBank(question: QuestionItem): QuestionItem {
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value
        val now = System.currentTimeMillis()

        val ownedQuestion = question.copy(
            id = question.id.ifBlank { UUID.randomUUID().toString() },
            ownerUid = uid,
            ownerName = name,
            options = question.normalizedOptions(),
            updatedAt = now
        )

        val current = _personalQuestionBank.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == ownedQuestion.id && it.ownerUid == uid }
        if (existingIdx >= 0) {
            current[existingIdx] = ownedQuestion
        } else {
            current.add(0, ownedQuestion.copy(createdAt = now))
        }

        _personalQuestionBank.value = current
        writeQuestionsToFile(bankFile(uid), current, uid)
        refreshDashboardStats()
        syncBankQuestionToFirestoreIfEligible(ownedQuestion)
        return ownedQuestion
    }

    @Synchronized
    fun deleteQuestionFromBank(questionId: String): Boolean {
        val uid = _activeOwnerUid.value
        val current = _personalQuestionBank.value
        val target = current.find { it.id == questionId && it.ownerUid == uid } ?: return false
        val updated = current.filterNot { it.id == target.id }
        _personalQuestionBank.value = updated
        writeQuestionsToFile(bankFile(uid), updated, uid)
        refreshDashboardStats()
        deleteFirestoreDocIfEligible(COLLECTION_QUESTION_BANK, target.id)
        return true
    }

    @Synchronized
    fun duplicateQuestionInBank(questionId: String): QuestionItem? {
        val uid = _activeOwnerUid.value
        val source = _personalQuestionBank.value.find { it.id == questionId && it.ownerUid == uid } ?: return null
        val copyItem = source.deepCopySnapshot(newId = UUID.randomUUID().toString()).copy(
            questionText = "${source.questionText} (কপি)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return saveQuestionToBank(copyItem)
    }

    fun filterAndSortQuestionBank(
        searchQuery: String = "",
        classFilter: String = "",
        subjectFilter: String = "",
        chapterFilter: String = "",
        typeFilter: String = "ALL", // "ALL", "MCQ", "WRITTEN"
        writtenSubtypeFilter: WrittenQuestionSubtype? = null,
        difficultyFilter: QuestionDifficulty? = null,
        marksFilter: Double? = null,
        sortOption: QuestionBankSortOption = QuestionBankSortOption.NEWEST
    ): List<QuestionItem> {
        val uid = _activeOwnerUid.value
        val query = searchQuery.trim().lowercase()

        val filtered = _personalQuestionBank.value.Sequence()
            .filter { it.ownerUid == uid }
            .filter { q ->
                if (query.isEmpty()) true
                else q.questionText.lowercase().contains(query) ||
                        q.subject.lowercase().contains(query) ||
                        q.chapter.lowercase().contains(query) ||
                        q.className.lowercase().contains(query) ||
                        q.stimulusText.lowercase().contains(query) ||
                        q.options.any { opt -> opt.lowercase().contains(query) }
            }
            .filter { q ->
                classFilter.isBlank() || q.className.equals(classFilter.trim(), ignoreCase = true)
            }
            .filter { q ->
                subjectFilter.isBlank() || q.subject.equals(subjectFilter.trim(), ignoreCase = true)
            }
            .filter { q ->
                chapterFilter.isBlank() || q.chapter.equals(chapterFilter.trim(), ignoreCase = true)
            }
            .filter { q ->
                when (typeFilter.uppercase()) {
                    "MCQ" -> q.isMcq
                    "WRITTEN" -> !q.isMcq
                    else -> true
                }
            }
            .filter { q ->
                writtenSubtypeFilter == null || (!q.isMcq && q.writtenSubtype == writtenSubtypeFilter)
            }
            .filter { q ->
                difficultyFilter == null || q.difficulty == difficultyFilter
            }
            .filter { q ->
                marksFilter == null || kotlin.math.abs(q.marks - marksFilter) < 0.001
            }
            .toList()

        return when (sortOption) {
            QuestionBankSortOption.NEWEST -> filtered.sortedByDescending { it.updatedAt }
            QuestionBankSortOption.OLDEST -> filtered.sortedBy { it.createdAt }
            QuestionBankSortOption.MARKS_HIGH_TO_LOW -> filtered.sortedByDescending { it.marks }
            QuestionBankSortOption.MARKS_LOW_TO_HIGH -> filtered.sortedBy { it.marks }
            QuestionBankSortOption.SUBJECT_AZ -> filtered.sortedBy { it.subject }
        }
    }

    private fun <T> List<T>.Sequence(): Sequence<T> = asSequence()

    // =========================================================================
    // WORKING QUESTION PAPER EDITOR OPERATIONS (With Undo/Redo & Auto-Save)
    // =========================================================================

    @Synchronized
    fun startNewWorkingPaper(mode: QuestionPaperMode = QuestionPaperMode.MIXED): QuestionPaperDocument {
        pushUndoSnapshot()
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value
        val defaultSections = when (mode) {
            QuestionPaperMode.MCQ_ONLY -> listOf(
                QuestionSection(
                    id = UUID.randomUUID().toString(),
                    title = "বহুনির্বাচনি প্রশ্ন (MCQ)",
                    instruction = "সঠিক উত্তরটি নির্বাচন করো।"
                )
            )
            QuestionPaperMode.WRITTEN_ONLY -> listOf(
                QuestionSection(
                    id = UUID.randomUUID().toString(),
                    title = "সৃজনশীল ও লিখিত প্রশ্ন",
                    instruction = "প্রদত্ত প্রশ্নগুলোর যথাযথ উত্তর দাও।"
                )
            )
            QuestionPaperMode.MIXED -> listOf(
                QuestionSection(
                    id = UUID.randomUUID().toString(),
                    title = "ক বিভাগ — বহুনির্বাচনি প্রশ্ন (MCQ)",
                    instruction = "সঠিক উত্তরটি নির্বাচন করো।"
                ),
                QuestionSection(
                    id = UUID.randomUUID().toString(),
                    title = "খ বিভাগ — সৃজনশীল ও লিখিত প্রশ্ন",
                    instruction = "প্রদত্ত প্রশ্নগুলোর যথাযথ উত্তর দাও।"
                )
            )
        }
        val fresh = createDefaultWorkingPaper(uid, name).copy(
            id = UUID.randomUUID().toString(),
            paperMode = mode,
            sections = defaultSections,
            isDraft = false,
            isSharedPublicly = false
        )
        persistWorkingPaperLocally(fresh)
        return fresh
    }

    @Synchronized
    fun updateExamHeaderInfo(newInfo: ExamHeaderInfo) {
        pushUndoSnapshot()
        persistWorkingPaperLocally(_workingPaper.value.copy(examInfo = newInfo))
    }

    @Synchronized
    fun updatePaperMode(newMode: QuestionPaperMode) {
        pushUndoSnapshot()
        persistWorkingPaperLocally(_workingPaper.value.copy(paperMode = newMode))
    }

    @Synchronized
    fun updatePageDesign(newDesign: PageDesignConfig) {
        pushUndoSnapshot()
        persistWorkingPaperLocally(_workingPaper.value.copy(pageDesign = newDesign))
    }

    @Synchronized
    fun addSectionToWorkingPaper(
        title: String,
        subtitle: String = "",
        instruction: String = "সকল প্রশ্নের উত্তর দাও।"
    ): QuestionSection {
        pushUndoSnapshot()
        val newSec = QuestionSection(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "নতুন বিভাগ" },
            subtitle = subtitle,
            instruction = instruction,
            questions = emptyList()
        )
        val updatedSections = _workingPaper.value.sections + newSec
        persistWorkingPaperLocally(_workingPaper.value.copy(sections = updatedSections))
        return newSec
    }

    @Synchronized
    fun updateSectionHeader(sectionId: String, title: String, subtitle: String, instruction: String) {
        pushUndoSnapshot()
        val updatedSections = _workingPaper.value.sections.map { sec ->
            if (sec.id == sectionId) {
                sec.copy(title = title, subtitle = subtitle, instruction = instruction)
            } else sec
        }
        persistWorkingPaperLocally(_workingPaper.value.copy(sections = updatedSections))
    }

    @Synchronized
    fun deleteSectionFromWorkingPaper(sectionId: String): Boolean {
        val currentSections = _workingPaper.value.sections
        if (currentSections.size <= 1) return false
        pushUndoSnapshot()
        val updatedSections = currentSections.filterNot { it.id == sectionId }
        persistWorkingPaperLocally(_workingPaper.value.copy(sections = updatedSections))
        return true
    }

    @Synchronized
    fun addOrUpdateQuestionInWorkingPaper(
        question: QuestionItem,
        targetSectionId: String? = null,
        alsoSaveToQuestionBank: Boolean = false
    ): QuestionItem {
        pushUndoSnapshot()
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value
        val snapshotQuestion = question.deepCopySnapshot(
            newId = question.id.ifBlank { UUID.randomUUID().toString() }
        ).copy(ownerUid = uid, ownerName = name)

        val currentDoc = _workingPaper.value
        val sections = currentDoc.sections.toMutableList()
        if (sections.isEmpty()) {
            sections.add(QuestionSection(id = "sec_default", title = "ক বিভাগ"))
        }

        val existingSecIdx = sections.indexOfFirst { sec -> sec.questions.any { it.id == snapshotQuestion.id } }
        if (existingSecIdx >= 0) {
            val sec = sections[existingSecIdx]
            sections[existingSecIdx] = sec.copy(
                questions = sec.questions.map { if (it.id == snapshotQuestion.id) snapshotQuestion else it }
            )
        } else {
            val chosenIdx = when {
                targetSectionId != null -> sections.indexOfFirst { it.id == targetSectionId }.takeIf { it >= 0 } ?: 0
                snapshotQuestion.isMcq -> sections.indexOfFirst { it.title.contains("MCQ", true) || it.title.contains("বহুনির্বাচনি") }.takeIf { it >= 0 } ?: 0
                else -> sections.lastIndex
            }
            val sec = sections[chosenIdx]
            sections[chosenIdx] = sec.copy(questions = sec.questions + snapshotQuestion)
        }

        persistWorkingPaperLocally(currentDoc.copy(sections = sections))

        if (alsoSaveToQuestionBank) {
            // Save a separate copy with its own bank ID so bank edits never mutate the paper snapshot
            saveQuestionToBank(snapshotQuestion.deepCopySnapshot(newId = UUID.randomUUID().toString()))
        }
        return snapshotQuestion
    }

    /**
     * Bulk-imports selected questions from the Personal Question Bank into the Working Paper
     * as independent deep snapshots (`deepCopySnapshot()`).
     */
    @Synchronized
    fun bulkImportFromBankToWorkingPaper(
        bankQuestionIds: List<String>,
        targetSectionId: String? = null
    ): Int {
        if (bankQuestionIds.isEmpty()) return 0
        val uid = _activeOwnerUid.value
        val bankItems = _personalQuestionBank.value.filter { it.ownerUid == uid && it.id in bankQuestionIds }
        if (bankItems.isEmpty()) return 0

        pushUndoSnapshot()
        val currentDoc = _workingPaper.value
        val sections = currentDoc.sections.toMutableList()
        if (sections.isEmpty()) {
            sections.add(QuestionSection(id = "sec_default", title = "ক বিভাগ"))
        }

        var addedCount = 0
        for (bankQ in bankItems) {
            val independentCopy = bankQ.deepCopySnapshot(newId = UUID.randomUUID().toString())
            val secIdx = when {
                targetSectionId != null -> sections.indexOfFirst { it.id == targetSectionId }.takeIf { it >= 0 } ?: 0
                independentCopy.isMcq -> sections.indexOfFirst { it.title.contains("MCQ", true) || it.title.contains("বহুনির্বাচনি") }.takeIf { it >= 0 } ?: 0
                else -> sections.lastIndex
            }
            val sec = sections[secIdx]
            sections[secIdx] = sec.copy(questions = sec.questions + independentCopy)
            addedCount++
        }

        persistWorkingPaperLocally(currentDoc.copy(sections = sections))
        return addedCount
    }

    @Synchronized
    fun deleteQuestionFromWorkingPaper(sectionId: String, questionId: String): Boolean {
        val currentDoc = _workingPaper.value
        val targetSec = currentDoc.sections.find { it.id == sectionId } ?: return false
        if (targetSec.questions.none { it.id == questionId }) return false

        pushUndoSnapshot()
        val updatedSections = currentDoc.sections.map { sec ->
            if (sec.id == sectionId) {
                sec.copy(questions = sec.questions.filterNot { it.id == questionId })
            } else sec
        }
        persistWorkingPaperLocally(currentDoc.copy(sections = updatedSections))
        return true
    }

    @Synchronized
    fun duplicateQuestionInWorkingPaper(sectionId: String, questionId: String): QuestionItem? {
        val currentDoc = _workingPaper.value
        val targetSec = currentDoc.sections.find { it.id == sectionId } ?: return null
        val srcIdx = targetSec.questions.indexOfFirst { it.id == questionId }
        if (srcIdx < 0) return null

        pushUndoSnapshot()
        val duplicated = targetSec.questions[srcIdx].deepCopySnapshot(newId = UUID.randomUUID().toString())
        val updatedSections = currentDoc.sections.map { sec ->
            if (sec.id == sectionId) {
                val mutable = sec.questions.toMutableList()
                mutable.add(srcIdx + 1, duplicated)
                sec.copy(questions = mutable)
            } else sec
        }
        persistWorkingPaperLocally(currentDoc.copy(sections = updatedSections))
        return duplicated
    }

    @Synchronized
    fun moveQuestionWithinSection(sectionId: String, questionId: String, moveUp: Boolean): Boolean {
        val currentDoc = _workingPaper.value
        val sec = currentDoc.sections.find { it.id == sectionId } ?: return false
        val idx = sec.questions.indexOfFirst { it.id == questionId }
        if (idx < 0) return false
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in sec.questions.indices) return false

        pushUndoSnapshot()
        val reordered = sec.questions.toMutableList()
        val item = reordered.removeAt(idx)
        reordered.add(targetIdx, item)

        val updatedSections = currentDoc.sections.map {
            if (it.id == sectionId) it.copy(questions = reordered) else it
        }
        persistWorkingPaperLocally(currentDoc.copy(sections = updatedSections))
        return true
    }

    // =========================================================================
    // SAVING DRAFTS, SAVING FINAL QUESTION PAPERS & OPTIONAL PUBLIC SHARING
    // =========================================================================

    @Synchronized
    fun saveWorkingPaperAsDraft(): QuestionPaperDocument {
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value
        val now = System.currentTimeMillis()
        val draftDoc = _workingPaper.value.copy(
            ownerUid = uid,
            ownerName = name,
            isDraft = true,
            updatedAt = now
        )
        persistWorkingPaperLocally(draftDoc)

        val drafts = _draftQuestionPapers.value.toMutableList()
        val idx = drafts.indexOfFirst { it.id == draftDoc.id && it.ownerUid == uid }
        if (idx >= 0) {
            drafts[idx] = draftDoc
        } else {
            drafts.add(0, draftDoc)
        }
        _draftQuestionPapers.value = drafts
        writePapersToFile(draftsFile(uid), drafts, uid)
        refreshDashboardStats()
        syncPaperToFirestoreIfEligible(COLLECTION_QUESTION_DRAFTS, draftDoc, includeAnswers = true)
        return draftDoc
    }

    @Synchronized
    fun saveWorkingPaperAsFinal(): QuestionPaperDocument {
        val uid = _activeOwnerUid.value
        val name = _activeOwnerName.value
        val now = System.currentTimeMillis()
        val finalDoc = _workingPaper.value.copy(
            ownerUid = uid,
            ownerName = name,
            isDraft = false,
            updatedAt = now
        )
        persistWorkingPaperLocally(finalDoc)

        val papers = _savedQuestionPapers.value.toMutableList()
        val idx = papers.indexOfFirst { it.id == finalDoc.id && it.ownerUid == uid }
        if (idx >= 0) {
            papers[idx] = finalDoc
        } else {
            papers.add(0, finalDoc)
        }
        _savedQuestionPapers.value = papers
        writePapersToFile(papersFile(uid), papers, uid)

        // If this paper was previously in drafts, remove it from drafts
        val remainingDrafts = _draftQuestionPapers.value.filterNot { it.id == finalDoc.id && it.ownerUid == uid }
        if (remainingDrafts.size != _draftQuestionPapers.value.size) {
            _draftQuestionPapers.value = remainingDrafts
            writePapersToFile(draftsFile(uid), remainingDrafts, uid)
            deleteFirestoreDocIfEligible(COLLECTION_QUESTION_DRAFTS, finalDoc.id)
        }

        refreshDashboardStats()
        syncPaperToFirestoreIfEligible(COLLECTION_QUESTION_PAPERS, finalDoc, includeAnswers = true)
        return finalDoc
    }

    @Synchronized
    fun loadPaperIntoWorkingEditor(paperId: String, fromDrafts: Boolean = false): Boolean {
        val uid = _activeOwnerUid.value
        val sourceList = if (fromDrafts) _draftQuestionPapers.value else _savedQuestionPapers.value
        val found = sourceList.find { it.id == paperId && it.ownerUid == uid } ?: return false
        pushUndoSnapshot()
        persistWorkingPaperLocally(found)
        return true
    }

    @Synchronized
    fun duplicateSavedQuestionPaper(paperId: String): QuestionPaperDocument? {
        val uid = _activeOwnerUid.value
        val original = _savedQuestionPapers.value.find { it.id == paperId && it.ownerUid == uid } ?: return null
        val now = System.currentTimeMillis()
        val copyDoc = original.copy(
            id = UUID.randomUUID().toString(),
            examInfo = original.examInfo.copy(examTitle = "${original.examInfo.examTitle} (কপি)"),
            sections = original.sections.map { sec ->
                sec.copy(
                    id = UUID.randomUUID().toString(),
                    questions = sec.questions.map { it.deepCopySnapshot() }
                )
            },
            isSharedPublicly = false,
            shareId = "",
            createdAt = now,
            updatedAt = now
        )
        val updated = listOf(copyDoc) + _savedQuestionPapers.value
        _savedQuestionPapers.value = updated
        writePapersToFile(papersFile(uid), updated, uid)
        refreshDashboardStats()
        syncPaperToFirestoreIfEligible(COLLECTION_QUESTION_PAPERS, copyDoc, includeAnswers = true)
        return copyDoc
    }

    @Synchronized
    fun deleteQuestionPaper(paperId: String, fromDrafts: Boolean = false): Boolean {
        val uid = _activeOwnerUid.value
        if (fromDrafts) {
            val existing = _draftQuestionPapers.value.find { it.id == paperId && it.ownerUid == uid } ?: return false
            val updated = _draftQuestionPapers.value.filterNot { it.id == existing.id }
            _draftQuestionPapers.value = updated
            writePapersToFile(draftsFile(uid), updated, uid)
            deleteFirestoreDocIfEligible(COLLECTION_QUESTION_DRAFTS, existing.id)
        } else {
            val existing = _savedQuestionPapers.value.find { it.id == paperId && it.ownerUid == uid } ?: return false
            val updated = _savedQuestionPapers.value.filterNot { it.id == existing.id }
            _savedQuestionPapers.value = updated
            writePapersToFile(papersFile(uid), updated, uid)
            deleteFirestoreDocIfEligible(COLLECTION_QUESTION_PAPERS, existing.id)

            if (existing.isSharedPublicly && existing.shareId.isNotBlank()) {
                val updatedShared = _sharedQuestionPapers.value.filterNot { it.shareId == existing.shareId || it.id == existing.id }
                _sharedQuestionPapers.value = updatedShared
                writeSharedPapersToFile(sharedPapersFile(), updatedShared)
                deleteFirestoreDocIfEligible(COLLECTION_SHARED_PAPERS, existing.shareId)
            }
        }
        refreshDashboardStats()
        return true
    }

    /**
     * Shares a saved Question Paper to the optional public community list AFTER stripping all private
     * Answer Key fields (`correctAnswer`, `explanation`, `modelAnswer`).
     */
    @Synchronized
    fun shareQuestionPaperPublicly(paperId: String): QuestionPaperDocument? {
        val uid = _activeOwnerUid.value
        val paper = _savedQuestionPapers.value.find { it.id == paperId && it.ownerUid == uid } ?: return null
        val shareId = paper.shareId.ifBlank { "shr_${UUID.randomUUID().toString().take(10)}" }
        val updatedOwnerPaper = paper.copy(
            isSharedPublicly = true,
            shareId = shareId,
            updatedAt = System.currentTimeMillis()
        )

        val updatedOwnerList = _savedQuestionPapers.value.map { if (it.id == paperId) updatedOwnerPaper else it }
        _savedQuestionPapers.value = updatedOwnerList
        writePapersToFile(papersFile(uid), updatedOwnerList, uid)

        // Strip Answer Key before publishing to shared collection
        val redactedSections = updatedOwnerPaper.sections.map { sec ->
            sec.copy(questions = sec.questions.map { q -> q.toRedactedPublicCopy() })
        }
        val publicRedactedDoc = updatedOwnerPaper.copy(sections = redactedSections)

        val currentShared = _sharedQuestionPapers.value.filterNot { it.id == publicRedactedDoc.id || it.shareId == shareId }
        val newSharedList = listOf(publicRedactedDoc) + currentShared
        _sharedQuestionPapers.value = newSharedList
        writeSharedPapersToFile(sharedPapersFile(), newSharedList)
        refreshDashboardStats()

        syncPaperToFirestoreIfEligible(COLLECTION_SHARED_PAPERS, publicRedactedDoc, includeAnswers = false, docIdOverride = shareId)
        return publicRedactedDoc
    }

    @Synchronized
    fun refreshDashboardStats() {
        val uid = _activeOwnerUid.value
        val bank = _personalQuestionBank.value.filter { it.ownerUid == uid }
        val papers = _savedQuestionPapers.value.filter { it.ownerUid == uid }
        val drafts = _draftQuestionPapers.value.filter { it.ownerUid == uid }
        val sharedByMe = _sharedQuestionPapers.value.count { it.ownerUid == uid }

        val bankMcq = bank.count { it.isMcq }
        val bankWritten = bank.count { !it.isMcq }
        val paperMcq = papers.sumOf { it.mcqCount() }
        val paperWritten = papers.sumOf { it.writtenCount() }

        _dashboardStats.value = QuestionMakerDashboardStats(
            ownerUid = uid,
            ownerRoleLabelBn = _activeRoleLabelBn.value,
            totalSavedPapers = papers.size,
            totalMcqQuestions = bankMcq + paperMcq,
            totalWrittenQuestions = bankWritten + paperWritten,
            totalQuestionBankItems = bank.size,
            totalDraftPapers = drafts.size,
            totalSharedByMe = sharedByMe,
            hasImportableGuestData = hasGuestDataAvailableForImport()
        )
    }

    // =========================================================================
    // SPARK FREE-TIER SAFE FIRESTORE SYNC HELPERS (Authenticated Users Only)
    // =========================================================================

    private fun syncBankQuestionToFirestoreIfEligible(item: QuestionItem) {
        if (item.ownerUid == QuestionItem.GUEST_OWNER_KEY) return
        runCatching {
            if (!ensureFirebaseReady()) return
            val db = FirebaseFirestore.getInstance()
            val map = jsonObjectToMap(item.toJson(includeAnswers = true))
            db.collection(COLLECTION_QUESTION_BANK).document(item.id).set(map)
        }
    }

    private fun syncPaperToFirestoreIfEligible(
        collectionName: String,
        doc: QuestionPaperDocument,
        includeAnswers: Boolean,
        docIdOverride: String? = null
    ) {
        if (doc.ownerUid == QuestionItem.GUEST_OWNER_KEY) return
        runCatching {
            if (!ensureFirebaseReady()) return
            val db = FirebaseFirestore.getInstance()
            val map = jsonObjectToMap(doc.toJson(includeAnswers = includeAnswers)).toMutableMap()
            map["isPublic"] = doc.isSharedPublicly
            val targetDocId = docIdOverride?.takeIf { it.isNotBlank() } ?: doc.id
            db.collection(collectionName).document(targetDocId).set(map)
        }
    }

    private fun deleteFirestoreDocIfEligible(collectionName: String, docId: String) {
        if (_activeOwnerUid.value == QuestionItem.GUEST_OWNER_KEY || docId.isBlank()) return
        runCatching {
            if (!ensureFirebaseReady()) return
            FirebaseFirestore.getInstance().collection(collectionName).document(docId).delete()
        }
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            map[k] = when (v) {
                null, JSONObject.NULL -> null
                is JSONObject -> jsonObjectToMap(v)
                is JSONArray -> jsonArrayToList(v)
                else -> v
            }
        }
        return map
    }

    private fun jsonArrayToList(arr: JSONArray): List<Any?> {
        val list = mutableListOf<Any?>()
        for (i in 0 until arr.length()) {
            val v = arr.opt(i)
            list.add(
                when (v) {
                    null, JSONObject.NULL -> null
                    is JSONObject -> jsonObjectToMap(v)
                    is JSONArray -> jsonArrayToList(v)
                    else -> v
                }
            )
        }
        return list
    }
}
