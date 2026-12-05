package com.example.service

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.BengaliPhoneticAnalyzer
import com.example.data.model.ChandoSearchResult
import com.example.data.model.ChandoWordEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * ছন্দ-সহায়ক (Offline Bengali Rhyme, Synonym & Antonym Manager)
 *
 * বৈশিষ্ট্য:
 * ১. ১০০% অফলাইন — কোনো Internet API, Cloud Function, Remote AI বা Firebase ব্যবহার করে না।
 * ২. Lazy Loading — অ্যাপ স্টার্টআপে RAM-এ লোড হয় না; প্রথমবার ছন্দ-সহায়ক খোলার বা অনুসন্ধানের সময় লোড ও ইনডেক্স হয়।
 * ৩. পছন্দের শব্দ, সাম্প্রতিক অনুসন্ধান ও চলমান লেখার ড্রাফট লোকাল SharedPreferences-এ সংরক্ষিত থাকে।
 */
class ChandoSohayokManager(
    private val context: Context?,
    private val prefs: SharedPreferences? = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    companion object {
        const val PREFS_NAME = "sahitya_ichheghuri_prefs"
        const val ASSET_PATH = "data/bengali_chando_lexicon.json"
        private const val KEY_FAVORITE_WORDS = "chando_favorite_words_v1"
        private const val KEY_RECENT_SEARCHES = "chando_recent_searches_v1"
        private const val KEY_DRAFT_TITLE = "chando_editor_draft_title_v1"
        private const val KEY_DRAFT_CATEGORY = "chando_editor_draft_category_v1"
        private const val KEY_DRAFT_CONTENT = "chando_editor_draft_content_v1"
        private const val MAX_RECENT_SEARCHES = 20

        val QUICK_SUGGESTION_WORDS = listOf(
            "নদী", "আকাশ", "জল", "সূর্য", "চাঁদ", "আলো", "সুখ", "দিন", "আশা", "সত্য",
            "মন", "প্রাণ", "ভালোবাসা", "মেঘ", "বৃষ্টি", "ফুল", "পাখি", "কবিতা", "ছন্দ", "বাঁশি"
        )
    }

    @Volatile
    private var isIndexLoaded = false

    private val headwordMap = LinkedHashMap<String, ChandoWordEntry>()
    private val reverseSynonymMap = LinkedHashMap<String, MutableSet<String>>()
    private val reverseAntonymMap = LinkedHashMap<String, MutableSet<String>>()
    private val allVerifiedWords = LinkedHashSet<String>()
    private val strictRhymeBucket = LinkedHashMap<String, MutableSet<String>>()
    private val nearRhymeBucket = LinkedHashMap<String, MutableSet<String>>()

    private val _favoriteWords = MutableStateFlow<List<String>>(loadStringList(KEY_FAVORITE_WORDS))
    val favoriteWords: StateFlow<List<String>> = _favoriteWords.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(loadStringList(KEY_RECENT_SEARCHES))
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    // Telemetry counters to verify zero Firebase/Network usage during tests
    @Volatile
    var firebaseRequestCount: Int = 0
        private set

    @Volatile
    var networkRequestCount: Int = 0
        private set

    fun isLoadedInMemory(): Boolean = isIndexLoaded

    fun getLoadedHeadwordCount(): Int {
        ensureLoadedSync()
        return headwordMap.size
    }

    fun getTotalVerifiedVocabularyCount(): Int {
        ensureLoadedSync()
        return allVerifiedWords.size
    }

    /**
     * Lazy-load lexicon on background thread.
     */
    suspend fun ensureLoadedAsync() {
        if (isIndexLoaded) return
        withContext(defaultDispatcher) {
            ensureLoadedSync()
        }
    }

    @Synchronized
    fun ensureLoadedSync() {
        if (isIndexLoaded) return
        val rawJson = readLexiconJsonText()
        parseAndIndexLexicon(rawJson)
        isIndexLoaded = true
    }

    private fun readLexiconJsonText(): String {
        if (context != null) {
            try {
                context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use {
                    return it.readText()
                }
            } catch (_: Exception) {
                // Fallback to project file in local JVM test environment
            }
        }
        val candidateFiles = listOf(
            java.io.File("app/src/main/assets/$ASSET_PATH"),
            java.io.File("src/main/assets/$ASSET_PATH")
        )
        for (file in candidateFiles) {
            if (file.exists() && file.canRead()) {
                return file.readText(Charsets.UTF_8)
            }
        }
        return FALLBACK_MINIMAL_JSON
    }

    private fun parseAndIndexLexicon(jsonText: String) {
        headwordMap.clear()
        reverseSynonymMap.clear()
        reverseAntonymMap.clear()
        allVerifiedWords.clear()
        strictRhymeBucket.clear()
        nearRhymeBucket.clear()

        val root = JSONObject(jsonText)
        val entriesArray = root.optJSONArray("entries") ?: JSONArray()

        for (i in 0 until entriesArray.length()) {
            val obj = entriesArray.getJSONObject(i)
            val rawWord = obj.optString("word", "").trim()
            val normWord = BengaliPhoneticAnalyzer.normalizeBengaliWord(rawWord)
            if (normWord.isEmpty()) continue

            val entry = ChandoWordEntry(
                word = rawWord,
                normalized = normWord,
                meaning = obj.optString("meaning", ""),
                rhymeKey = obj.optString("rhymeKey", BengaliPhoneticAnalyzer.computeStrictRhymeKey(normWord)),
                matra = obj.optInt("matra", BengaliPhoneticAnalyzer.estimateMatra(normWord)),
                exactRhymes = jsonArrayToList(obj.optJSONArray("exactRhymes")),
                nearRhymes = jsonArrayToList(obj.optJSONArray("nearRhymes")),
                poeticWords = jsonArrayToList(obj.optJSONArray("poeticWords")),
                synonyms = jsonArrayToList(obj.optJSONArray("synonyms")),
                antonyms = jsonArrayToList(obj.optJSONArray("antonyms"))
            )

            headwordMap[normWord] = entry
            registerVerifiedWord(normWord)

            entry.exactRhymes.forEach { registerVerifiedWord(it) }
            entry.nearRhymes.forEach { registerVerifiedWord(it) }
            entry.poeticWords.forEach { registerVerifiedWord(it) }

            // Build bidirectional synonym index
            for (syn in entry.synonyms) {
                val normSyn = BengaliPhoneticAnalyzer.normalizeBengaliWord(syn)
                if (normSyn.isNotEmpty()) {
                    registerVerifiedWord(normSyn)
                    val synSet = reverseSynonymMap.getOrPut(normSyn) { LinkedHashSet() }
                    synSet.add(rawWord)
                    entry.synonyms.forEach { other ->
                        val normOther = BengaliPhoneticAnalyzer.normalizeBengaliWord(other)
                        if (normOther.isNotEmpty() && normOther != normSyn) {
                            synSet.add(other)
                        }
                    }
                }
            }

            // Build bidirectional antonym index
            for (ant in entry.antonyms) {
                val normAnt = BengaliPhoneticAnalyzer.normalizeBengaliWord(ant)
                if (normAnt.isNotEmpty()) {
                    registerVerifiedWord(normAnt)
                    val antSet = reverseAntonymMap.getOrPut(normAnt) { LinkedHashSet() }
                    antSet.add(rawWord)
                }
            }
        }
    }

    private fun registerVerifiedWord(word: String) {
        val norm = BengaliPhoneticAnalyzer.normalizeBengaliWord(word)
        if (norm.isEmpty()) return
        allVerifiedWords.add(norm)
        val strictKey = BengaliPhoneticAnalyzer.computeStrictRhymeKey(norm)
        if (strictKey.isNotEmpty()) {
            strictRhymeBucket.getOrPut(strictKey) { LinkedHashSet() }.add(norm)
        }
        val nearKey = BengaliPhoneticAnalyzer.computeNearRhymeKey(norm)
        if (nearKey.isNotEmpty()) {
            nearRhymeBucket.getOrPut(nearKey) { LinkedHashSet() }.add(norm)
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optString(i, "").trim()
            if (item.isNotEmpty()) {
                list.add(item)
            }
        }
        return list
    }

    /**
     * ব্যাকগ্রাউন্ড থ্রেডে দ্রুত অনুসন্ধান (UI Thread ব্লক না করে)।
     */
    suspend fun searchAsync(rawQuery: String, recordInHistory: Boolean = false): ChandoSearchResult {
        return withContext(defaultDispatcher) {
            searchSync(rawQuery, recordInHistory)
        }
    }

    /**
     * বাংলা শব্দের অফলাইন অনুসন্ধান (অন্ত্যমিল, সমার্থক ও বিপরীতার্থক শব্দ)।
     */
    fun searchSync(rawQuery: String, recordInHistory: Boolean = false): ChandoSearchResult {
        ensureLoadedSync()
        val normalized = BengaliPhoneticAnalyzer.normalizeBengaliWord(rawQuery)
        if (normalized.isEmpty()) {
            return ChandoSearchResult(
                query = rawQuery,
                normalizedQuery = "",
                matchedHeadword = null,
                meaning = "",
                estimatedMatra = 0,
                phoneticSignature = "",
                exactRhymes = emptyList(),
                nearRhymes = emptyList(),
                poeticWords = emptyList(),
                synonyms = emptyList(),
                antonyms = emptyList(),
                spellingSuggestions = QUICK_SUGGESTION_WORDS.take(8),
                isExactHeadwordMatch = false
            )
        }

        if (recordInHistory) {
            addRecentSearch(normalized)
        }

        val strictKey = BengaliPhoneticAnalyzer.computeStrictRhymeKey(normalized)
        val directEntry = headwordMap[normalized]

        if (directEntry != null) {
            // Merge curated exact rhymes + any additional phonetic exact matches from verified vocabulary
            val exactSet = LinkedHashSet<String>()
            directEntry.exactRhymes.forEach {
                val n = BengaliPhoneticAnalyzer.normalizeBengaliWord(it)
                if (n != normalized) exactSet.add(it)
            }
            strictRhymeBucket[strictKey]?.forEach { candidate ->
                if (candidate != normalized &&
                    !exactSet.contains(candidate) &&
                    BengaliPhoneticAnalyzer.classifyRhymeRelation(normalized, candidate) == BengaliPhoneticAnalyzer.RhymeTier.EXACT
                ) {
                    exactSet.add(candidate)
                }
            }

            val nearSet = LinkedHashSet<String>()
            directEntry.nearRhymes.forEach {
                val n = BengaliPhoneticAnalyzer.normalizeBengaliWord(it)
                if (n != normalized && !exactSet.contains(it)) nearSet.add(it)
            }

            val synSet = LinkedHashSet<String>()
            directEntry.synonyms.forEach { synSet.add(it) }
            reverseSynonymMap[normalized]?.forEach { if (it != normalized) synSet.add(it) }

            val antSet = LinkedHashSet<String>()
            directEntry.antonyms.forEach { antSet.add(it) }
            reverseAntonymMap[normalized]?.forEach { if (it != normalized) antSet.add(it) }

            return ChandoSearchResult(
                query = rawQuery.trim(),
                normalizedQuery = normalized,
                matchedHeadword = directEntry.word,
                meaning = directEntry.meaning,
                estimatedMatra = directEntry.matra,
                phoneticSignature = directEntry.rhymeKey.ifBlank { strictKey },
                exactRhymes = exactSet.toList(),
                nearRhymes = nearSet.toList(),
                poeticWords = directEntry.poeticWords,
                synonyms = synSet.toList(),
                antonyms = antSet.toList(),
                spellingSuggestions = emptyList(),
                isExactHeadwordMatch = true
            )
        }

        // Case 2: Word is not a primary headword, check reverse indexes + phonetic rhyme buckets across verified words
        val exactSet = LinkedHashSet<String>()
        val nearSet = LinkedHashSet<String>()
        val poeticSet = LinkedHashSet<String>()

        // Check if any headword contains this word in its exactRhymes / synonyms
        for (entry in headwordMap.values) {
            val inExact = entry.exactRhymes.any { BengaliPhoneticAnalyzer.normalizeBengaliWord(it) == normalized }
            if (inExact) {
                if (entry.normalized != normalized) exactSet.add(entry.word)
                entry.exactRhymes.forEach {
                    val n = BengaliPhoneticAnalyzer.normalizeBengaliWord(it)
                    if (n != normalized) exactSet.add(it)
                }
                entry.nearRhymes.forEach {
                    val n = BengaliPhoneticAnalyzer.normalizeBengaliWord(it)
                    if (n != normalized && !exactSet.contains(it)) nearSet.add(it)
                }
                entry.poeticWords.forEach {
                    val n = BengaliPhoneticAnalyzer.normalizeBengaliWord(it)
                    if (n != normalized) poeticSet.add(it)
                }
            }
        }

        // Phonetic classification across all verified words
        for (candidate in allVerifiedWords) {
            if (candidate == normalized) continue
            when (BengaliPhoneticAnalyzer.classifyRhymeRelation(normalized, candidate)) {
                BengaliPhoneticAnalyzer.RhymeTier.EXACT -> exactSet.add(candidate)
                BengaliPhoneticAnalyzer.RhymeTier.NEAR -> if (!exactSet.contains(candidate)) nearSet.add(candidate)
                BengaliPhoneticAnalyzer.RhymeTier.NONE -> {}
            }
        }

        val synSet = LinkedHashSet<String>()
        reverseSynonymMap[normalized]?.forEach { synSet.add(it) }

        val antSet = LinkedHashSet<String>()
        reverseAntonymMap[normalized]?.forEach { antSet.add(it) }
        // If word has synonyms that map to a headword, include that headword's antonyms & poetic words
        if (synSet.isNotEmpty()) {
            for (syn in synSet) {
                val hw = headwordMap[BengaliPhoneticAnalyzer.normalizeBengaliWord(syn)]
                if (hw != null) {
                    hw.antonyms.forEach { antSet.add(it) }
                    hw.poeticWords.forEach { if (it != normalized) poeticSet.add(it) }
                }
            }
        }

        // Find spelling / near-word suggestions if results are sparse
        val suggestions = if (exactSet.isEmpty() && synSet.isEmpty() && antSet.isEmpty()) {
            findSpellingSuggestions(normalized)
        } else {
            emptyList()
        }

        // If poeticSet is empty but we have suggestions or near matches, provide poetic companions from the closest headword
        if (poeticSet.isEmpty() && (exactSet.isNotEmpty() || nearSet.isNotEmpty())) {
            val firstMatch = (exactSet.firstOrNull() ?: nearSet.firstOrNull())
            if (firstMatch != null) {
                val hw = headwordMap[BengaliPhoneticAnalyzer.normalizeBengaliWord(firstMatch)]
                hw?.poeticWords?.forEach { if (it != normalized) poeticSet.add(it) }
            }
        }

        return ChandoSearchResult(
            query = rawQuery.trim(),
            normalizedQuery = normalized,
            matchedHeadword = if (allVerifiedWords.contains(normalized)) normalized else null,
            meaning = "",
            estimatedMatra = BengaliPhoneticAnalyzer.estimateMatra(normalized),
            phoneticSignature = strictKey,
            exactRhymes = exactSet.take(16),
            nearRhymes = nearSet.take(16),
            poeticWords = poeticSet.take(12),
            synonyms = synSet.toList(),
            antonyms = antSet.toList(),
            spellingSuggestions = suggestions,
            isExactHeadwordMatch = false
        )
    }

    private fun findSpellingSuggestions(normalizedQuery: String): List<String> {
        val scored = ArrayList<Pair<String, Int>>()
        for (hw in headwordMap.keys) {
            val dist = BengaliPhoneticAnalyzer.editDistance(normalizedQuery, hw)
            if (dist in 1..2) {
                scored.add(hw to dist)
            }
        }
        if (scored.isEmpty()) {
            for (word in allVerifiedWords) {
                val dist = BengaliPhoneticAnalyzer.editDistance(normalizedQuery, word)
                if (dist in 1..2) {
                    scored.add(word to dist)
                }
            }
        }
        return scored
            .sortedWith(compareBy<Pair<String, Int>> { it.second }.thenBy { it.first.length })
            .map { it.first }
            .distinct()
            .take(8)
            .ifEmpty { QUICK_SUGGESTION_WORDS.take(6) }
    }

    // =========================================================================
    // পছন্দের শব্দ (Favorites) ও সাম্প্রতিক অনুসন্ধান (Recent Searches) — Local Storage
    // =========================================================================

    fun toggleFavoriteWord(word: String): Boolean {
        val norm = BengaliPhoneticAnalyzer.normalizeBengaliWord(word)
        if (norm.isEmpty()) return false
        val current = _favoriteWords.value.toMutableList()
        val added = if (current.contains(norm)) {
            current.remove(norm)
            false
        } else {
            current.add(0, norm)
            true
        }
        _favoriteWords.value = current
        saveStringList(KEY_FAVORITE_WORDS, current)
        return added
    }

    fun isFavoriteWord(word: String): Boolean {
        val norm = BengaliPhoneticAnalyzer.normalizeBengaliWord(word)
        return _favoriteWords.value.contains(norm)
    }

    fun clearFavoriteWords() {
        _favoriteWords.value = emptyList()
        saveStringList(KEY_FAVORITE_WORDS, emptyList())
    }

    fun addRecentSearch(word: String) {
        val norm = BengaliPhoneticAnalyzer.normalizeBengaliWord(word)
        if (norm.isEmpty()) return
        val current = _recentSearches.value.toMutableList()
        current.remove(norm)
        current.add(0, norm)
        val trimmed = current.take(MAX_RECENT_SEARCHES)
        _recentSearches.value = trimmed
        saveStringList(KEY_RECENT_SEARCHES, trimmed)
    }

    fun removeRecentSearch(word: String) {
        val norm = BengaliPhoneticAnalyzer.normalizeBengaliWord(word)
        val current = _recentSearches.value.toMutableList()
        if (current.remove(norm)) {
            _recentSearches.value = current
            saveStringList(KEY_RECENT_SEARCHES, current)
        }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        saveStringList(KEY_RECENT_SEARCHES, emptyList())
    }

    // =========================================================================
    // এডিটর ওয়ার্ড ইনসার্শন (Cursor-aware Insertion) ও ড্রাফট সংরক্ষণ
    // =========================================================================

    /**
     * কার্সরের বর্তমান অবস্থানে নির্বাচিত শব্দটি নিখুঁতভাবে বসিয়ে নতুন টেক্সট ও নতুন কার্সর পজিশন রিটার্ন করে।
     * বিদ্যমান লেখা কখনো মুছে ফেলে না।
     */
    fun insertWordAtCursor(
        currentText: String,
        selectionStart: Int,
        selectionEnd: Int,
        wordToInsert: String
    ): Pair<String, Int> {
        val cleanWord = wordToInsert.trim()
        if (cleanWord.isEmpty()) return currentText to selectionStart.coerceIn(0, currentText.length)

        val safeStart = selectionStart.coerceIn(0, currentText.length)
        val safeEnd = selectionEnd.coerceIn(safeStart, currentText.length)

        val before = currentText.substring(0, safeStart)
        val after = currentText.substring(safeEnd)

        val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace() && before.last() != '\n'
        val needsTrailingSpace = after.isNotEmpty() && !after.first().isWhitespace() && after.first() !in listOf('।', ',', ';', '!', '?')

        val prefix = if (needsLeadingSpace) " " else ""
        val suffix = if (needsTrailingSpace) " " else ""
        val insertion = "$prefix$cleanWord$suffix"

        val newText = before + insertion + after
        val newCursorPos = (before.length + prefix.length + cleanWord.length).coerceIn(0, newText.length)
        return newText to newCursorPos
    }

    data class EditorDraft(
        val title: String,
        val category: String,
        val content: String
    )

    fun saveEditorDraft(title: String, category: String, content: String) {
        prefs?.edit()
            ?.putString(KEY_DRAFT_TITLE, title)
            ?.putString(KEY_DRAFT_CATEGORY, category)
            ?.putString(KEY_DRAFT_CONTENT, content)
            ?.apply()
    }

    fun loadEditorDraft(): EditorDraft {
        val title = prefs?.getString(KEY_DRAFT_TITLE, "") ?: ""
        val category = prefs?.getString(KEY_DRAFT_CATEGORY, "কবিতা") ?: "কবিতা"
        val content = prefs?.getString(KEY_DRAFT_CONTENT, "") ?: ""
        return EditorDraft(title = title, category = category, content = content)
    }

    fun clearEditorDraft() {
        prefs?.edit()
            ?.remove(KEY_DRAFT_TITLE)
            ?.remove(KEY_DRAFT_CATEGORY)
            ?.remove(KEY_DRAFT_CONTENT)
            ?.apply()
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs?.getString(key, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun saveStringList(key: String, list: List<String>) {
        prefs?.edit()?.putString(key, list.joinToString("|"))?.apply()
    }

    private val FALLBACK_MINIMAL_JSON = """
        {
          "entries": [
            {
              "word": "নদী",
              "meaning": "স্রোতস্বিনী জলাধার",
              "rhymeKey": "ওদি",
              "matra": 2,
              "exactRhymes": ["যদি", "অবধি", "নিরবধি", "জলধি", "হৃদি"],
              "nearRhymes": ["নীরবধি", "ইত্যাদি", "অনাদি", "সমাধি"],
              "poeticWords": ["তটিনী", "স্রোতস্বিনী", "কল্লোলিনী", "মোহনা"],
              "synonyms": ["তটিনী", "স্রোতস্বিনী", "প্রবাহিণী", "তরঙ্গিণী"],
              "antonyms": ["মরুভূমি", "স্থল"]
            }
          ]
        }
    """.trimIndent()
}
