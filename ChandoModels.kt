package com.example.data.model

import java.text.Normalizer

/**
 * ছন্দ-সহায়ক (Offline Bengali Rhyme, Synonym & Antonym Finder) Models & Phonetic Analyzer.
 * १००% অফলাইন, কোনো নেটওয়ার্ক বা Firebase কল ছাড়াই বাংলা ধ্বনিগত ও অর্থগত বিশ্লেষণ।
 */
data class ChandoWordEntry(
    val word: String,
    val normalized: String,
    val meaning: String = "",
    val rhymeKey: String = "",
    val matra: Int = 2,
    val exactRhymes: List<String> = emptyList(),
    val nearRhymes: List<String> = emptyList(),
    val poeticWords: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList()
)

enum class ChandoTab(val titleBn: String, val iconEmoji: String) {
    RHYME("অন্ত্যমিল", "🎵"),
    SYNONYM("সমার্থক শব্দ", "📖"),
    ANTONYM("বিপরীতার্থক শব্দ", "⚖️"),
    SAVED("প্রিয় ও সাম্প্রতিক", "❤️")
}

data class ChandoSearchResult(
    val query: String,
    val normalizedQuery: String,
    val matchedHeadword: String?,
    val meaning: String,
    val estimatedMatra: Int,
    val phoneticSignature: String,
    val exactRhymes: List<String>,
    val nearRhymes: List<String>,
    val poeticWords: List<String>,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val spellingSuggestions: List<String> = emptyList(),
    val isExactHeadwordMatch: Boolean = false
) {
    val hasAnyRhymeResult: Boolean
        get() = exactRhymes.isNotEmpty() || nearRhymes.isNotEmpty() || poeticWords.isNotEmpty()

    val hasAnySynonymResult: Boolean
        get() = synonyms.isNotEmpty()

    val hasAnyAntonymResult: Boolean
        get() = antonyms.isNotEmpty()
}

object BengaliPhoneticAnalyzer {

    private val vowelKars = setOf('া', 'ি', 'ী', 'ু', 'ূ', 'ৃ', 'ে', 'ৈ', 'ো', 'ৌ')
    private val independentVowels = setOf('অ', 'আ', 'ই', 'ঈ', 'উ', 'ঊ', 'ঋ', 'এ', 'ঐ', 'ও', 'ঔ')
    private const val HASANTA = '্'
    private const val CHANDRABINDU = 'ঁ'

    /**
     * বাংলা ইউনিকোড স্বাভাবিকীকরণ (NFC + বানান/যুক্তবর্ণ ও য-ফলা/বিন্দু সমন্বয়)।
     */
    fun normalizeBengaliWord(input: String): String {
        if (input.isBlank()) return ""
        val nfc = Normalizer.normalize(input.trim(), Normalizer.Form.NFC)
        val sb = StringBuilder()
        var i = 0
        while (i < nfc.length) {
            val ch = nfc[i]
            val next = if (i + 1 < nfc.length) nfc[i + 1] else '\u0000'
            when {
                ch == '\u200C' || ch == '\u200D' -> {
                    // Skip Zero-Width Non-Joiner / Joiner
                }
                ch == 'য' && next == '\u09BC' -> {
                    sb.append('\u09DF')
                    i++
                }
                ch == 'ড' && next == '\u09BC' -> {
                    sb.append('\u09DC')
                    i++
                }
                ch == 'ঢ' && next == '\u09BC' -> {
                    sb.append('\u09DD')
                    i++
                }
                ch.isWhitespace() || ch in listOf('।', ',', ';', ':', '!', '?', '"', '\'', '(', ')', '-', '—') -> {
                    // Ignore punctuation around the single word query
                }
                else -> sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    /**
     * ধ্বনিগত রূপান্তর (Phonetic Normalization) —
     * শুধু শেষ বর্ণ নয়, বরং শেষের স্বরধ্বনি + কারচিহ্ন + ব্যঞ্জনধ্বনির উচ্চারণগত রূপ বের করে।
     * যেমন:
     * - ঈ/ী -> ই/ি, ঊ/ূ -> উ/ু
     * - ণ -> ন, শ/ষ/স -> শ, ং -> ঙ, ৎ -> ত্
     * - দ/ধ, ত/থ, ট/ঠ, ড/ঢ, ক/খ, প/ফ, ব/ভ, জ/ঝ মহাপ্রাণ/অল্পপ্রাণ ধ্বনিগত সমতা (যেমন: নদী -> যদি/অবধি/জলধি/হৃদি)
     */
    fun toPhoneticStream(word: String): String {
        val norm = normalizeBengaliWord(word)
        if (norm.isEmpty()) return ""

        val sb = StringBuilder()
        var i = 0
        while (i < norm.length) {
            val ch = norm[i]
            val next = if (i + 1 < norm.length) norm[i + 1] else '\u0000'

            // Handle জ + ্ + ঞ -> গ্য, ক + ্ + ষ -> খ্য
            if (ch == 'ক' && next == HASANTA && i + 2 < norm.length && norm[i + 2] == 'ষ') {
                sb.append("কখ")
                i += 3
                continue
            }

            when (ch) {
                'ঈ' -> sb.append('ই')
                'ঊ' -> sb.append('উ')
                'ী' -> sb.append('ি')
                'ূ' -> sb.append('ু')
                'ণ' -> sb.append('ন')
                'ষ', 'স' -> sb.append('শ')
                'ং' -> sb.append('ঙ')
                'ৎ' -> sb.append('ত')
                'ঃ' -> sb.append('হ')
                'ঁ' -> { /* নাসিক্য রেশ ধ্বনিগত মূল কাঠামোতে ঐচ্ছিক */ }
                '\u09DC', '\u09DD' -> sb.append('র')
                '\u09DF' -> sb.append('\u09DF')
                else -> sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    /**
     * মহাপ্রাণ ও অল্পপ্রাণ ব্যঞ্জনের ধ্বনিগত ছন্দ-সমতা (যেমন দ/ধ -> দ, ক/খ -> ক, ট/ঠ -> ট, ত/থ -> ত)
     * বাংলা কবিতায় "নদী" ও "অবধি"/"জলধি", কিংবা "সুখ" ও "বুক"/"মুখ" ধ্বনিগত অন্ত্যমিল হিসেবে ব্যবহৃত হয়।
     */
    private fun foldAspiration(phonetic: String): String {
        val sb = StringBuilder(phonetic.length)
        for (ch in phonetic) {
            when (ch) {
                'খ' -> sb.append('ক')
                'ঘ' -> sb.append('গ')
                'ছ' -> sb.append('চ')
                'ঝ' -> sb.append('জ')
                'ঠ' -> sb.append('ট')
                'ঢ' -> sb.append('ড')
                'থ' -> sb.append('ত')
                'ধ' -> sb.append('দ')
                'ফ' -> sb.append('প')
                'ভ' -> sb.append('ব')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * নিখুঁত অন্ত্যমিলের ধ্বনিগত কী (Strict Phonetic Rhyme Key):
     * শব্দের শেষের অন্তত ২–৩টি ধ্বনিগত উপাদান (আগের স্বর/কার + শেষ ব্যঞ্জন + শেষ কার/স্বর) মিলতে হবে।
     * কেবল বানানের শেষ ১টি অক্ষর মিললে সেটিকে নিখুঁত অন্ত্যমিল ধরা হবে না।
     */
    fun computeStrictRhymeKey(word: String): String {
        val stream = foldAspiration(toPhoneticStream(word))
        if (stream.isEmpty()) return ""
        if (stream.length == 1) return stream

        val lastChar = stream.last()
        return if (lastChar in vowelKars || lastChar in listOf('া', 'ি', 'ু', 'ে', 'ো', 'ৈ', 'ৌ', 'ৃ')) {
            // Ends with a vowel kar (e.g., ন-দ-ি, য-দ-ি, অ-ব-ধ-ি -> অদি; আ-শ-া, ভ-া-ল-ো-ব-া-স-া -> আশা)
            val consonantBeforeKarIdx = stream.length - 2
            if (consonantBeforeKarIdx <= 0) {
                return stream
            }
            val charBeforeConsonant = stream[consonantBeforeKarIdx - 1]
            val prevVowelSound = when {
                charBeforeConsonant in vowelKars || charBeforeConsonant in independentVowels -> charBeforeConsonant.toString()
                charBeforeConsonant == HASANTA -> ""
                else -> "অ" // Inherent vowel on preceding consonant (e.g., ন in নদী, ব in অবধি, ল in জলধি)
            }
            prevVowelSound + stream.substring(consonantBeforeKarIdx)
        } else {
            // Ends with consonant (inherent vowel or closed coda, e.g., আ-ক-া-শ -> আশ, জ-ল -> অল, ম-ন -> অন, দ-ি-ন -> ইন)
            val prevChar = stream[stream.length - 2]
            val prevVowelSound = when {
                prevChar in vowelKars || prevChar in independentVowels -> prevChar.toString()
                else -> "অ"
            }
            prevVowelSound + lastChar
        }
    }

    /**
     * কাছাকাছি অন্ত্যমিলের ধ্বনিগত কী (Near / Assonance-Consonance Key):
     * স্বরধ্বনির কাঠামো বা শেষ ব্যঞ্জন+কারচিহ্নের আংশিক মিল।
     */
    fun computeNearRhymeKey(word: String): String {
        val stream = foldAspiration(toPhoneticStream(word))
        if (stream.isEmpty()) return ""
        val lastChar = stream.last()
        return if (lastChar in vowelKars || lastChar in listOf('া', 'ি', 'ু', 'ে', 'ো')) {
            stream.takeLast(minOf(2, stream.length))
        } else {
            stream.takeLast(1)
        }
    }

    /**
     * দুটি শব্দের মধ্যে ধ্বনিগত অন্ত্যমিলের সম্পর্ক যাচাই:
     * - EXACT: নিখুঁত অন্ত্যমিল (উভয় শব্দের পূর্ণ ধ্বনিগত রাইম কী এক এবং শব্দ দুটি অভিন্ন নয়)
     * - NEAR: কাছাকাছি অন্ত্যমিল (আংশিক ধ্বনিগত মিল বা স্বরবিন্যাসের মিল; শুধু বানানের শেষ বর্ণ মিললেও যদি স্বরধ্বনি ভিন্ন হয় তবে NEAR বা NONE)
     * - NONE: অমিল
     */
    fun classifyRhymeRelation(wordA: String, wordB: String): RhymeTier {
        val normA = normalizeBengaliWord(wordA)
        val normB = normalizeBengaliWord(wordB)
        if (normA.isEmpty() || normB.isEmpty() || normA == normB) return RhymeTier.NONE

        val strictA = computeStrictRhymeKey(normA)
        val strictB = computeStrictRhymeKey(normB)

        if (strictA.isNotEmpty() && strictA == strictB) {
            // Ensure that if a word ends with a vowel sign in one and consonant in another, they don't match
            val endsWithKarA = normA.last() in vowelKars
            val endsWithKarB = normB.last() in vowelKars
            if (endsWithKarA == endsWithKarB) {
                return RhymeTier.EXACT
            }
        }

        val nearA = computeNearRhymeKey(normA)
        val nearB = computeNearRhymeKey(normB)
        if (nearA.isNotEmpty() && nearA == nearB) {
            val endsWithKarA = normA.last() in vowelKars
            val endsWithKarB = normB.last() in vowelKars
            // উদাহরণ: "নদী" (ends with ী) এবং "নদ" (ends with দ) নিখুঁত মিল নয়;
            // আবার "মন" (অন) এবং "দিন" (ইন) কেবল শেষ ব্যঞ্জন 'ন' মিলেছে বলে কাছাকাছি মিলের নিচে থাকবে বা আলাদা হবে।
            if (endsWithKarA == endsWithKarB && nearA.length >= 2) {
                return RhymeTier.NEAR
            }
        }

        // Check vowel pattern + final coda similarity
        val vowelsA = extractVowelPattern(normA)
        val vowelsB = extractVowelPattern(normB)
        if (vowelsA.isNotEmpty() && vowelsA == vowelsB && nearA == nearB) {
            return RhymeTier.NEAR
        }

        return RhymeTier.NONE
    }

    enum class RhymeTier {
        EXACT,
        NEAR,
        NONE
    }

    private fun findPreviousVowelOrKarIndex(stream: String, startFrom: Int): Int {
        var idx = startFrom
        while (idx >= 0) {
            val c = stream[idx]
            if (c in vowelKars || c in independentVowels || c in listOf('া', 'ি', 'ু', 'ে', 'ো', 'অ', 'আ', 'ই', 'উ', 'এ', 'ও')) {
                return idx
            }
            // Stop if we crossed more than 2 consonants without finding a vowel sign
            if (startFrom - idx >= 2) break
            idx--
        }
        return -1
    }

    fun extractVowelPattern(word: String): String {
        val norm = toPhoneticStream(word)
        val sb = StringBuilder()
        var i = 0
        while (i < norm.length) {
            val c = norm[i]
            when {
                c in independentVowels -> sb.append(c)
                c in listOf('া', 'ি', 'ু', 'ৃ', 'ে', 'ৈ', 'ো', 'ৌ') -> sb.append(c)
                c == HASANTA -> { /* conjunct, no inherent vowel */ }
                else -> {
                    val next = if (i + 1 < norm.length) norm[i + 1] else '\u0000'
                    if (next !in listOf('া', 'ি', 'ু', 'ৃ', 'ে', 'ৈ', 'ো', 'ৌ', HASANTA)) {
                        sb.append('অ')
                    }
                }
            }
            i++
        }
        return sb.toString()
    }

    /**
     * বাংলা শব্দের আনুমানিক কাব্যিক মাত্রা (Matra) গণনা।
     */
    fun estimateMatra(word: String): Int {
        val norm = normalizeBengaliWord(word)
        if (norm.isEmpty()) return 0
        var syllables = 0
        var i = 0
        while (i < norm.length) {
            val ch = norm[i]
            val next = if (i + 1 < norm.length) norm[i + 1] else '\u0000'
            when {
                ch in independentVowels -> syllables++
                ch in vowelKars -> { /* already counted with base consonant */ }
                ch == HASANTA || ch == CHANDRABINDU -> { /* part of cluster */ }
                ch in listOf('ং', 'ঃ', 'ৎ') -> syllables++
                else -> {
                    if (next == HASANTA) {
                        // Conjunct consonant cluster
                    } else {
                        syllables++
                    }
                }
            }
            i++
        }
        return syllables.coerceAtLeast(1)
    }

    /**
     * কাছাকাছি বানানের শব্দ খোঁজার জন্য Edit Distance (Levenshtein Distance)।
     */
    fun editDistance(a: String, b: String): Int {
        val s1 = toPhoneticStream(a)
        val s2 = toPhoneticStream(b)
        if (s1 == s2) return 0
        if (s1.isEmpty()) return s2.length
        if (s2.isEmpty()) return s1.length

        val dp = IntArray(s2.length + 1) { it }
        for (i in 1..s1.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..s2.length) {
                val temp = dp[j]
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[s2.length]
    }
}
