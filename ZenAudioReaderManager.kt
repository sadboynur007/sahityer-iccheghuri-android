package com.example.service

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.annotation.RawRes
import com.example.R
import com.example.data.model.FeaturedLiterature
import com.example.data.model.User
import com.example.data.model.Writing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

/**
 * 🎧 জেন অডিও-রিডার (Zen Audio-Reader)
 * 100% Free-First, Zero-Cost, Offline-Friendly Native Bengali TTS + Ambient Audio + Sleep Timer Manager.
 * Uses zero new Firestore reads/writes and zero paid APIs.
 */
enum class ZenPlaybackStatus {
    IDLE,
    PLAYING,
    PAUSED,
    ERROR
}

enum class ZenSpeechRate(val multiplier: Float, val labelBn: String) {
    SLOW(0.8f, "০.৮x ধীর"),
    RECITATION(0.9f, "০.৯x আবৃত্তি"),
    NORMAL(1.0f, "১.০x স্বাভাবিক"),
    FAST(1.2f, "১.২x দ্রুত");

    companion object {
        fun fromMultiplier(value: Float): ZenSpeechRate {
            return entries.minByOrNull { kotlin.math.abs(it.multiplier - value) } ?: NORMAL
        }
    }
}

enum class ZenChunkBoundary(val defaultPauseMs: Long, val labelBn: String) {
    INTRO(650L, "শিরোনাম ও লেখক পরিচিতি"),
    POEM_LINE(320L, "কবিতার পঙক্তি বিরতি"),
    POEM_STANZA(700L, "স্তবক সমাপ্তি বিরতি"),
    PROSE_SENTENCE(400L, "গদ্য বাক্য বিরতি"),
    FINAL(0L, "সমাপ্তি")
}

data class ZenSpeechChunk(
    val index: Int,
    val text: String,
    val boundary: ZenChunkBoundary,
    val pauseAfterMs: Long = boundary.defaultPauseMs
)

enum class ZenAmbientSound(
    val id: String,
    val labelBn: String,
    @RawRes val rawResId: Int?,
    val assetPath: String? = null
) {
    OFF("off", "❌ বন্ধ", null, null),
    RAIN("rain", "🌧️ বৃষ্টি", R.raw.ambient_rain, null),
    CRICKETS("crickets", "🦗 রাতের ঝিঁঝিঁ", R.raw.ambient_night_crickets, null),
    WIND("wind", "🍃 হালকা বাতাস", R.raw.ambient_soft_wind, null),
    FLUTE("flute", "🪈 শান্ত বাঁশি", null, "audio/flute.mp3"),
    PIANO("piano", "🎹 মৃদু পিয়ানো", null, "audio/piano.mp3");

    val hasAudioSource: Boolean
        get() = rawResId != null || !assetPath.isNullOrBlank()

    companion object {
        fun fromId(id: String?): ZenAmbientSound {
            return entries.firstOrNull { it.id == id } ?: OFF
        }
    }
}

enum class ZenTimerPreset(val minutes: Int, val labelBn: String) {
    OFF(0, "বন্ধ"),
    MIN_10(10, "১০ মিনিট"),
    MIN_20(20, "২০ মিনিট"),
    MIN_30(30, "৩০ মিনিট"),
    CUSTOM(-1, "কাস্টম ⏱️")
}

data class RawVoiceDescriptor(
    val id: String,
    val language: String,
    val country: String = "",
    val isNetworkRequired: Boolean = false,
    val quality: Int = 300,
    val isInstalled: Boolean = true
)

data class BengaliVoiceOption(
    val id: String,
    val displayName: String,
    val localeTag: String,
    val isNetworkRequired: Boolean
)

sealed class CustomTimerValidationResult {
    data class Valid(val minutes: Int) : CustomTimerValidationResult()
    data class Invalid(val errorMessageBn: String) : CustomTimerValidationResult()
}

data class ZenAudioUiState(
    val isPanelExpanded: Boolean = false,
    val isTtsInitialized: Boolean = false,
    val isBengaliVoiceAvailable: Boolean = true,
    val playbackStatus: ZenPlaybackStatus = ZenPlaybackStatus.IDLE,
    val availableVoices: List<BengaliVoiceOption> = emptyList(),
    val selectedVoiceId: String = "",
    val speechRate: ZenSpeechRate = ZenSpeechRate.NORMAL,
    val pitch: Float = 1.0f,
    val ambientSound: ZenAmbientSound = ZenAmbientSound.OFF,
    val ambientVolume: Float = ZenAudioReaderManager.DEFAULT_AMBIENT_VOLUME,
    val activeTimerPreset: ZenTimerPreset = ZenTimerPreset.OFF,
    val activeTimerTotalMinutes: Int = 0,
    val timerRemainingSeconds: Long = 0L,
    val timerRemainingFormattedBn: String = "",
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val currentChunkText: String = "",
    val currentChunkBoundaryLabel: String = "",
    val currentPauseAfterMs: Long = 0L,
    val preferredEngineLabelBn: String = "অফলাইন বাংলা TTS (ফ্রি)",
    val azureNeuralTtsEnabled: Boolean = false,
    val isAzureProviderConfigured: Boolean = false,
    val activeTtsProviderLabelBn: String = "ফ্রি অফলাইন বাংলা কণ্ঠ",
    val cachedAudioFilesCount: Int = 0,
    val cachedAudioSizeBytes: Long = 0L,
    val statusMessageBn: String? = null,
    val errorMessageBn: String? = null
)

class ZenAudioReaderManager(
    context: Context? = null,
    private val prefs: SharedPreferences? = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    autoInitPlatformTts: Boolean = (context != null),
    private val assetAvailabilityOverride: ((String) -> Boolean)? = null
) {
    companion object {
        const val PREFS_NAME = "zen_audio_reader_prefs"
        const val KEY_VOICE_ID = "zen_audio_voice_id"
        const val KEY_SPEECH_RATE = "zen_audio_rate"
        const val KEY_AMBIENT_SOUND = "zen_audio_ambient"
        const val KEY_AMBIENT_VOLUME = "zen_audio_ambient_vol"
        const val KEY_AZURE_NEURAL_TTS_ENABLED = "azure_neural_tts_enabled"

        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        const val TTS_CACHE_DIR_NAME = "tts_audio_cache"
        const val MAX_TTS_CACHE_BYTES = 25L * 1024L * 1024L // 25 MB cap
        const val MAX_TTS_CACHE_FILES = 120
        const val MIN_VALID_WAV_BYTES = 44L

        const val DEFAULT_AMBIENT_VOLUME = 0.18f
        const val MAX_AMBIENT_VOLUME = 0.50f
        const val DUCKING_VOLUME_FACTOR = 0.55f
        const val FADE_OUT_WINDOW_SECONDS = 5L
        const val MIN_CUSTOM_TIMER_MINUTES = 1
        const val MAX_CUSTOM_TIMER_MINUTES = 180
        const val MAX_CHUNK_CHARS = 260

        const val PROVIDER_MODE_OFFLINE = "OFFLINE_ANDROID_TTS"
        const val PROVIDER_MODE_AZURE_NEURAL = "AZURE_NEURAL_TTS"

        private val _globalAzureNeuralTtsEnabled = MutableStateFlow(false)
        val globalAzureNeuralTtsEnabled: StateFlow<Boolean> = _globalAzureNeuralTtsEnabled.asStateFlow()

        private val VOICE_TONE_DESCRIPTORS = listOf(
            "স্বাভাবিক",
            "কোমল",
            "স্পষ্ট",
            "আবৃত্তি",
            "সুললিত",
            "শান্ত"
        )

        /**
         * Normalizes Bengali text to Unicode NFC and strips HTML, Markdown, URLs,
         * and decorative noise while preserving Bengali letters, conjuncts (যুক্তাক্ষর),
         * vowel signs (কার), ফলা, চন্দ্রবিন্দু (ঁ), অনুস্বার (ং), বিসর্গ (ঃ), ZWNJ/ZWJ,
         * line/stanza breaks, and prosodic punctuation.
         */
        fun cleanBengaliTextForTts(raw: String): String {
            if (raw.isBlank()) return ""

            // 1. Canonical Unicode NFC Normalization (vital for ড়, ঢ়, য়, যুক্তাক্ষর ও কার)
            var text = try {
                Normalizer.normalize(raw, Normalizer.Form.NFC)
            } catch (_: Throwable) {
                raw
            }

            // 2. Normalize CRLF and decode common HTML entities
            text = text
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("&nbsp;", " ", ignoreCase = true)
                .replace("&amp;", " এবং ", ignoreCase = true)
                .replace("&quot;", "\"", ignoreCase = true)
                .replace("&#39;", "'", ignoreCase = true)
                .replace("&apos;", "'", ignoreCase = true)
                .replace("&lt;", " ", ignoreCase = true)
                .replace("&gt;", " ", ignoreCase = true)
                .replace("&mdash;", " — ", ignoreCase = true)
                .replace("&ndash;", " – ", ignoreCase = true)

            // 3. Convert HTML line/paragraph break tags before stripping remaining HTML tags
            text = text
                .replace(Regex("<\\s*br\\s*/?\\s*>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("</\\s*p\\s*>", RegexOption.IGNORE_CASE), "\n\n")
                .replace(Regex("<[^>]+>"), " ")

            // 4. Strip Markdown links [label](url) -> keep label; strip bare URLs
            text = text
                .replace(Regex("\\[([^\\]]+)\\]\\((?:https?://|www\\.)[^)]+\\)"), "$1")
                .replace(Regex("https?://\\S+", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("www\\.\\S+", RegexOption.IGNORE_CASE), " ")

            // 5. Strip Markdown code blocks, headers, bold/italic markers, blockquotes, and horizontal rules
            text = text
                .replace(Regex("```[\\s\\S]*?```"), " ")
                .replace(Regex("`([^`]+)`"), "$1")
                .replace(Regex("(?m)^\\s*#{1,6}\\s+"), "")
                .replace(Regex("(?m)^\\s*>+\\s*"), "")
                .replace(Regex("(?m)^\\s*[-*_═━─]{3,}\\s*$"), "\n")
                .replace("**", "")
                .replace("__", "")
                .replace("~~", "")

            // 6. Convert double danda (।।, ||, ॥) and standalone pipe (|) to single Bengali danda (।)
            text = text
                .replace("॥", "।")
                .replace(Regex("।{2,}"), "।")
                .replace(Regex("\\|{1,}"), "।")

            // 7. Remove decorative borders, box-drawing symbols, and non-speech emoji runs
            //    while keeping Bengali Unicode (\u0980-\u09FF), ZWNJ/ZWJ (\u200C-\u200D),
            //    letters, digits, whitespace, and punctuation.
            val cleanedBuilder = StringBuilder(text.length)
            for (ch in text) {
                val code = ch.code
                val isBengaliBlock = code in 0x0980..0x09FF
                val isJoiner = code == 0x200C || code == 0x200D
                val isNewline = ch == '\n'
                val isSpace = ch == ' ' || ch == '\t'
                val isPunctuation = ch == '।' || ch == ',' || ch == ';' || ch == ':' ||
                    ch == '?' || ch == '!' || ch == '—' || ch == '–' || ch == '-' ||
                    ch == '\'' || ch == '"' || ch == '“' || ch == '”' || ch == '‘' ||
                    ch == '’' || ch == '(' || ch == ')' || ch == '.'
                val isLetterOrDigit = Character.isLetterOrDigit(ch) ||
                    Character.getType(ch) == Character.NON_SPACING_MARK.toInt() ||
                    Character.getType(ch) == Character.COMBINING_SPACING_MARK.toInt()

                if (isBengaliBlock || isJoiner || isNewline || isSpace || isPunctuation || isLetterOrDigit) {
                    cleanedBuilder.append(ch)
                } else {
                    cleanedBuilder.append(' ')
                }
            }

            // 8. Collapse horizontal whitespace per line while preserving single (\n) vs double (\n\n) newlines
            val rawLines = cleanedBuilder.toString().split('\n')
            val normalizedLines = rawLines.map { line ->
                line.replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\s+([।,;:?!])"), "$1")
                    .trim()
            }

            val resultBuilder = StringBuilder()
            var consecutiveBlankLines = 0
            for (line in normalizedLines) {
                if (line.isEmpty()) {
                    consecutiveBlankLines++
                } else {
                    if (resultBuilder.isNotEmpty()) {
                        if (consecutiveBlankLines >= 1) {
                            resultBuilder.append("\n\n")
                        } else {
                            resultBuilder.append("\n")
                        }
                    }
                    resultBuilder.append(line)
                    consecutiveBlankLines = 0
                }
            }

            return resultBuilder.toString().trim()
        }

        /**
         * Pure function to filter Bengali voices (`bn`, `bn_BD`, `bn_IN`) and assign clean,
         * human-readable Bengali names instead of raw engine IDs.
         * Excludes uninstalled voices (`isInstalled == false`).
         */
        fun filterAndLabelBengaliVoices(rawVoices: List<RawVoiceDescriptor>): List<BengaliVoiceOption> {
            val bengaliOnly = rawVoices.filter { voice ->
                if (!voice.isInstalled) return@filter false
                val lang = voice.language.trim().lowercase(Locale.ROOT)
                lang == "bn" || lang == "ben" || lang.startsWith("bn-") || lang.startsWith("bn_")
            }

            val sorted = bengaliOnly.sortedWith(
                compareBy<RawVoiceDescriptor> { it.isNetworkRequired }
                    .thenBy {
                        val country = it.country.uppercase(Locale.ROOT)
                        when (country) {
                            "BD" -> 0
                            "IN" -> 1
                            else -> 2
                        }
                    }
                    .thenByDescending { it.quality }
                    .thenBy { it.id }
            ).distinctBy { it.id }

            return sorted.mapIndexed { index, descriptor ->
                val numBn = BengaliCalendarService.toBengaliNumerals(index + 1)
                val toneLabel = VOICE_TONE_DESCRIPTORS.getOrElse(index) { "বাংলা" }
                val regionSuffix = when (descriptor.country.uppercase(Locale.ROOT)) {
                    "BD" -> " (বাংলাদেশ)"
                    "IN" -> " (ভারত)"
                    else -> ""
                }
                val displayName = "কণ্ঠ $numBn — $toneLabel$regionSuffix"
                val localeTag = if (descriptor.country.isNotBlank()) {
                    "${descriptor.language}_${descriptor.country}"
                } else {
                    descriptor.language
                }
                BengaliVoiceOption(
                    id = descriptor.id,
                    displayName = displayName,
                    localeTag = localeTag,
                    isNetworkRequired = descriptor.isNetworkRequired
                )
            }
        }

        /**
         * Determines the preferred TTS engine package:
         * Prefers `com.google.android.tts` when installed and supporting Bengali;
         * otherwise falls back to `null` (system default TTS engine).
         */
        fun resolvePreferredTtsEnginePackage(
            isGoogleTtsInstalled: Boolean,
            googleSupportsBengali: Boolean = true
        ): String? {
            return if (isGoogleTtsInstalled && googleSupportsBengali) {
                GOOGLE_TTS_PACKAGE
            } else {
                null
            }
        }

        fun isGoogleTtsPackageInstalled(context: Context?): Boolean {
            if (context == null) return false
            return try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(GOOGLE_TTS_PACKAGE, 0)
                appInfo.enabled
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Validates custom sleep timer input strictly within 1..180 minutes.
         * Supports both Bengali numerals (০-৯) and English numerals (0-9).
         */
        fun validateCustomTimerMinutes(rawInput: String): CustomTimerValidationResult {
            val normalized = normalizeBengaliDigitsToAscii(rawInput.trim())
            if (normalized.isEmpty()) {
                return CustomTimerValidationResult.Invalid(
                    "অনুগ্রহ করে ১ থেকে ১৮০ মিনিটের মধ্যে একটি সংখ্যা লিখুন।"
                )
            }
            val parsed = normalized.toIntOrNull()
                ?: return CustomTimerValidationResult.Invalid(
                    "শুধুমাত্র পূর্ণসংখ্যা (১–১৮০ মিনিট) গ্রহণযোগ্য।"
                )
            if (parsed < MIN_CUSTOM_TIMER_MINUTES || parsed > MAX_CUSTOM_TIMER_MINUTES) {
                return CustomTimerValidationResult.Invalid(
                    "স্লিপ টাইমার অবশ্যই ১ থেকে ১৮০ মিনিটের মধ্যে হতে হবে।"
                )
            }
            return CustomTimerValidationResult.Valid(parsed)
        }

        fun normalizeBengaliDigitsToAscii(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                when (ch) {
                    in '০'..'৯' -> sb.append((ch - '০' + '0'.code).toChar())
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        fun isPoetryCategory(category: String?): Boolean {
            val cat = category?.trim().orEmpty()
            return cat.contains("কবিতা") ||
                cat.contains("ছড়া") ||
                cat.contains("ছড়া") ||
                cat.contains("গীতিকবিতা") ||
                cat.equals("poem", ignoreCase = true)
        }

        /**
         * Returns subtle, natural pitch based on literary category:
         * Poetry/Rhyme gets 0.98f for warm recitation cadence; Prose gets 1.0f.
         */
        fun resolveNaturalPitchForCategory(category: String?): Float {
            return if (isPoetryCategory(category)) 0.98f else 1.0f
        }

        /**
         * Security & Privacy Gate:
         * Only approved writings (or the author's own / admin's authorized view) may be read aloud.
         */
        fun canPlayWriting(writing: Writing?, currentUser: User?): Boolean {
            if (writing == null || writing.content.isBlank()) return false
            if (writing.status == Writing.STATUS_APPROVED) return true
            if (currentUser == null) return false
            val isAuthor = writing.authorId.isNotBlank() && writing.authorId == currentUser.id
            val isAdmin = currentUser.role == User.ROLE_ADMIN || currentUser.isSuperAdmin
            return isAuthor || isAdmin
        }

        fun canPlayFeaturedLiterature(literature: FeaturedLiterature?): Boolean {
            return literature != null && literature.isActive && literature.content.isNotBlank()
        }

        /**
         * Admin Role Verification Gate for Global TTS Settings (`azure_neural_tts_enabled`).
         * Strictly forbids non-admin and anonymous users.
         */
        fun canModifyGlobalTtsSetting(user: User?): Boolean {
            if (user == null) return false
            return user.role.equals(User.ROLE_ADMIN, ignoreCase = true) || user.isSuperAdmin
        }

        /**
         * Checks whether a secure server-side Azure Neural TTS proxy is configured.
         * Never embeds or reads raw Azure Secret Keys in the APK.
         */
        fun isSecureAzureProviderConfigured(proxyEndpointUrl: String? = null): Boolean {
            val clean = proxyEndpointUrl?.trim().orEmpty()
            return clean.startsWith("https://") && clean.length > 12
        }

        /**
         * Resolves the active TTS provider mode honestly:
         * Only activates AZURE_NEURAL_TTS when BOTH Admin Global Toggle is ON AND
         * a secure server-side provider endpoint is configured. Otherwise falls back
         * immediately to OFFLINE_ANDROID_TTS.
         */
        fun resolveActiveTtsProviderMode(
            azureNeuralTtsEnabled: Boolean,
            isSecureProviderConfigured: Boolean
        ): String {
            return if (azureNeuralTtsEnabled && isSecureProviderConfigured) {
                PROVIDER_MODE_AZURE_NEURAL
            } else {
                PROVIDER_MODE_OFFLINE
            }
        }

        /**
         * Builds cadence-aware speech chunks that distinguish:
         * - Title + Author intro (650ms pause)
         * - Poem single line breaks `\n` (320ms pause)
         * - Poem stanza breaks `\n\n` (700ms pause)
         * - Prose sentence chunks (400ms pause) & paragraph breaks (700ms pause)
         */
        fun buildSpeechChunks(
            title: String,
            authorName: String,
            content: String,
            category: String = ""
        ): List<ZenSpeechChunk> {
            val rawList = mutableListOf<Pair<String, ZenChunkBoundary>>()
            val cleanTitle = cleanBengaliTextForTts(title).replace("\n", " ").trim()
            val cleanAuthor = cleanBengaliTextForTts(authorName).replace("\n", " ").trim()

            if (cleanTitle.isNotEmpty()) {
                val intro = if (cleanAuthor.isNotEmpty()) {
                    "$cleanTitle। লিখেছেন $cleanAuthor।"
                } else {
                    "$cleanTitle।"
                }
                rawList.add(intro to ZenChunkBoundary.INTRO)
            }

            val cleanedBody = cleanBengaliTextForTts(content)
            if (cleanedBody.isNotEmpty()) {
                val stanzas = cleanedBody
                    .split(Regex("\\n\\s*\\n+"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val treatAsPoem = isPoetryCategory(category) ||
                    (stanzas.isNotEmpty() && cleanedBody.contains('\n') &&
                        cleanedBody.lines().filter { it.isNotBlank() }.all { it.length <= 120 })

                if (treatAsPoem) {
                    for (stanza in stanzas) {
                        val lines = stanza.split('\n')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        for ((lineIdx, line) in lines.withIndex()) {
                            val isLastLineInStanza = (lineIdx == lines.lastIndex)
                            val boundary = if (isLastLineInStanza) {
                                ZenChunkBoundary.POEM_STANZA
                            } else {
                                ZenChunkBoundary.POEM_LINE
                            }
                            val subChunks = splitLongSegmentSafely(line, MAX_CHUNK_CHARS)
                            for ((subIdx, sub) in subChunks.withIndex()) {
                                val subBoundary = if (subIdx == subChunks.lastIndex) {
                                    boundary
                                } else {
                                    ZenChunkBoundary.POEM_LINE
                                }
                                rawList.add(sub to subBoundary)
                            }
                        }
                    }
                } else {
                    for (stanza in stanzas) {
                        val paragraphText = stanza.replace(Regex("\\s*\\n\\s*"), " ").trim()
                        if (paragraphText.length <= 220) {
                            rawList.add(paragraphText to ZenChunkBoundary.POEM_STANZA)
                        } else {
                            val sentences = paragraphText
                                .split(Regex("(?<=[।?!])\\s+"))
                                .flatMap { splitLongSegmentSafely(it.trim(), 240) }
                                .filter { it.isNotEmpty() }

                            var buffer = StringBuilder()
                            for (sentence in sentences) {
                                if (buffer.length + sentence.length + 1 > 240 && buffer.isNotEmpty()) {
                                    rawList.add(buffer.toString().trim() to ZenChunkBoundary.PROSE_SENTENCE)
                                    buffer = StringBuilder(sentence)
                                } else {
                                    if (buffer.isNotEmpty()) buffer.append(" ")
                                    buffer.append(sentence)
                                }
                            }
                            if (buffer.isNotEmpty()) {
                                rawList.add(buffer.toString().trim() to ZenChunkBoundary.POEM_STANZA)
                            }
                        }
                    }
                }
            }

            return rawList.mapIndexed { idx, (text, boundary) ->
                val effectiveBoundary = if (idx == rawList.lastIndex) {
                    ZenChunkBoundary.FINAL
                } else {
                    boundary
                }
                ZenSpeechChunk(
                    index = idx,
                    text = text,
                    boundary = effectiveBoundary,
                    pauseAfterMs = effectiveBoundary.defaultPauseMs
                )
            }
        }

        private fun splitLongSegmentSafely(segment: String, maxChars: Int): List<String> {
            val trimmed = segment.trim()
            if (trimmed.isEmpty()) return emptyList()
            if (trimmed.length <= maxChars) return listOf(trimmed)

            val result = mutableListOf<String>()
            val words = trimmed.split(Regex("\\s+"))
            var current = StringBuilder()
            for (word in words) {
                if (word.length > maxChars) {
                    if (current.isNotEmpty()) {
                        result.add(current.toString().trim())
                        current = StringBuilder()
                    }
                    var start = 0
                    while (start < word.length) {
                        val end = (start + maxChars).coerceAtMost(word.length)
                        result.add(word.substring(start, end))
                        start = end
                    }
                } else if (current.length + word.length + 1 > maxChars && current.isNotEmpty()) {
                    result.add(current.toString().trim())
                    current = StringBuilder(word)
                } else {
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
            }
            if (current.isNotEmpty()) {
                result.add(current.toString().trim())
            }
            return result
        }

        /**
         * Splits title, author, and body into clean, natural sentence/stanza chunks
         * so pause/resume works reliably at sentence boundaries without losing place.
         */
        fun splitIntoReadableChunks(
            title: String,
            authorName: String,
            content: String
        ): List<String> {
            return buildSpeechChunks(title, authorName, content).map { it.text }
        }

        /**
         * Computes effective ambient audio volume with automatic ducking while TTS speaks
         * and smooth 5-second fade-out before Sleep Timer expiration.
         */
        fun computeEffectiveAmbientVolume(
            baseVolume: Float,
            isTtsSpeakingChunk: Boolean,
            timerRemainingSeconds: Long = 0L,
            isTimerActive: Boolean = false
        ): Float {
            val clampedBase = baseVolume.coerceIn(0f, MAX_AMBIENT_VOLUME)
            val ducked = if (isTtsSpeakingChunk) {
                clampedBase * DUCKING_VOLUME_FACTOR
            } else {
                clampedBase
            }
            val fadeMultiplier = if (isTimerActive && timerRemainingSeconds in 1L..FADE_OUT_WINDOW_SECONDS) {
                (timerRemainingSeconds.toFloat() / FADE_OUT_WINDOW_SECONDS.toFloat()).coerceIn(0.15f, 1.0f)
            } else {
                1.0f
            }
            return (ducked * fadeMultiplier).coerceIn(0f, MAX_AMBIENT_VOLUME)
        }

        /**
         * Computes deterministic SHA-256 cache key for local TTS audio caching.
         */
        fun computeTtsCacheKey(
            text: String,
            voiceId: String,
            rateMultiplier: Float,
            pitch: Float = 1.0f,
            cacheVersion: Int = 1
        ): String {
            val normalizedText = cleanBengaliTextForTts(text)
            val payload = "v$cacheVersion|$voiceId|$rateMultiplier|$pitch|$normalizedText"
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(payload.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        /**
         * Verifies if a cached audio file is valid (> 44-byte WAV header).
         * Automatically deletes 0-byte or corrupted files so live TTS fallback succeeds cleanly.
         */
        fun isValidCachedAudioFile(file: File?): Boolean {
            if (file == null || !file.exists() || !file.isFile) return false
            if (file.length() <= MIN_VALID_WAV_BYTES) {
                try {
                    file.delete()
                } catch (_: Throwable) {
                }
                return false
            }
            return true
        }

        /**
         * Prunes the local TTS audio cache directory using LRU order (`lastModified`)
         * so total size never exceeds `maxBytes` and file count never exceeds `maxFiles`.
         */
        fun pruneTtsCacheDirectory(
            cacheDir: File,
            maxBytes: Long = MAX_TTS_CACHE_BYTES,
            maxFiles: Int = MAX_TTS_CACHE_FILES
        ): Int {
            if (!cacheDir.exists() || !cacheDir.isDirectory) return 0
            var deletedCount = 0
            val allFiles = cacheDir.listFiles()?.filter { it.isFile }.orEmpty()

            // First remove any 0-byte or corrupted files
            val validFiles = mutableListOf<File>()
            for (f in allFiles) {
                if (f.length() <= MIN_VALID_WAV_BYTES) {
                    if (runCatching { f.delete() }.getOrDefault(false)) {
                        deletedCount++
                    }
                } else {
                    validFiles.add(f)
                }
            }

            // Sort oldest first (ascending by lastModified)
            val sortedOldestFirst = validFiles.sortedBy { it.lastModified() }.toMutableList()
            var totalBytes = sortedOldestFirst.sumOf { it.length() }

            while (sortedOldestFirst.isNotEmpty() &&
                (totalBytes > maxBytes || sortedOldestFirst.size > maxFiles)
            ) {
                val oldest = sortedOldestFirst.removeAt(0)
                val len = oldest.length()
                if (runCatching { oldest.delete() }.getOrDefault(false)) {
                    totalBytes = (totalBytes - len).coerceAtLeast(0L)
                    deletedCount++
                }
            }
            return deletedCount
        }

        fun formatRemainingSecondsBn(totalSeconds: Long): String {
            val clamped = totalSeconds.coerceAtLeast(0L)
            val mins = clamped / 60L
            val secs = clamped % 60L
            val mm = mins.toString().padStart(2, '0')
            val ss = secs.toString().padStart(2, '0')
            return "${BengaliCalendarService.toBengaliNumerals(mm)}:${BengaliCalendarService.toBengaliNumerals(ss)} বাকি"
        }
    }

    private val appContext: Context? = context?.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)

    private var tts: TextToSpeech? = null
    private var platformVoicesById: Map<String, Voice> = emptyMap()
    private var mediaPlayer: MediaPlayer? = null
    private var sleepTimerJob: Job? = null
    private var cadencePauseJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private var activeSpeechChunks: List<ZenSpeechChunk> = emptyList()
    private var activeChunks: List<String> = emptyList()
    private var activeContentId: String = ""
    private var isAdvancingChunk: Boolean = false
    private var isTtsActivelySpeakingChunk: Boolean = false
    private var triedGoogleTtsFirst: Boolean = false

    var activeAmbientTrackId: String = ZenAmbientSound.OFF.id
        private set
    var isAmbientAudioPlaying: Boolean = false
        private set
    var isAmbientAudioLooping: Boolean = false
        private set
    var currentEffectiveAmbientVolume: Float = 0f
        private set
    var ambientStopAndReleaseCount: Int = 0
        private set

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<ZenAudioUiState> = _uiState.asStateFlow()

    init {
        if (autoInitPlatformTts && appContext != null) {
            initializePlatformTts(appContext, preferGoogleEngine = true)
        }
    }

    private fun loadInitialState(): ZenAudioUiState {
        val savedVoiceId = prefs?.getString(KEY_VOICE_ID, "")?.trim().orEmpty()
        val savedRateVal = prefs?.getFloat(KEY_SPEECH_RATE, ZenSpeechRate.NORMAL.multiplier)
            ?: ZenSpeechRate.NORMAL.multiplier
        val savedAmbientId = prefs?.getString(KEY_AMBIENT_SOUND, ZenAmbientSound.OFF.id)
        val savedAmbientVol = (prefs?.getFloat(KEY_AMBIENT_VOLUME, DEFAULT_AMBIENT_VOLUME) ?: DEFAULT_AMBIENT_VOLUME)
            .coerceIn(0f, MAX_AMBIENT_VOLUME)
        val savedAzureEnabled = prefs?.getBoolean(KEY_AZURE_NEURAL_TTS_ENABLED, false) ?: false
        _globalAzureNeuralTtsEnabled.value = savedAzureEnabled

        val secureConfigured = isSecureAzureProviderConfigured(null)
        val providerLabel = if (resolveActiveTtsProviderMode(savedAzureEnabled, secureConfigured) == PROVIDER_MODE_AZURE_NEURAL) {
            "উন্নত নিউরাল বাংলা কণ্ঠ"
        } else {
            "ফ্রি অফলাইন বাংলা কণ্ঠ"
        }

        val (cacheCount, cacheBytes) = inspectLocalCacheStats()

        return ZenAudioUiState(
            selectedVoiceId = savedVoiceId,
            speechRate = ZenSpeechRate.fromMultiplier(savedRateVal),
            ambientSound = ZenAmbientSound.fromId(savedAmbientId),
            ambientVolume = savedAmbientVol,
            azureNeuralTtsEnabled = savedAzureEnabled,
            isAzureProviderConfigured = secureConfigured,
            activeTtsProviderLabelBn = providerLabel,
            cachedAudioFilesCount = cacheCount,
            cachedAudioSizeBytes = cacheBytes
        )
    }

    private fun getTtsCacheDirectory(): File? {
        val base = appContext?.cacheDir ?: return null
        val dir = File(base, TTS_CACHE_DIR_NAME)
        if (!dir.exists()) {
            runCatching { dir.mkdirs() }
        }
        return dir
    }

    private fun inspectLocalCacheStats(): Pair<Int, Long> {
        val dir = getTtsCacheDirectory() ?: return 0 to 0L
        pruneTtsCacheDirectory(dir)
        val files = dir.listFiles()?.filter { it.isFile && it.length() > MIN_VALID_WAV_BYTES }.orEmpty()
        return files.size to files.sumOf { it.length() }
    }

    /**
     * Clears local TTS cache files and updates UI state.
     */
    fun clearLocalTtsCache(): Int {
        val dir = getTtsCacheDirectory() ?: return 0
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && runCatching { file.delete() }.getOrDefault(false)) {
                removed++
            }
        }
        _uiState.update {
            it.copy(
                cachedAudioFilesCount = 0,
                cachedAudioSizeBytes = 0L,
                statusMessageBn = "অডিও ক্যাশ পরিষ্কার করা হয়েছে।"
            )
        }
        return removed
    }

    /**
     * Admin-only global toggle for `azure_neural_tts_enabled`.
     * Rejects non-admin callers with SecurityException.
     * When OFF (or when no secure backend proxy is configured), guarantees 100% Free Offline Android TTS.
     */
    fun setAzureNeuralTtsEnabled(currentUser: User?, enabled: Boolean): Result<Boolean> {
        if (!canModifyGlobalTtsSetting(currentUser)) {
            return Result.failure(
                SecurityException("শুধুমাত্র অনুমোদিত Admin এই গ্লোবাল ভয়েস সেটিং পরিবর্তন করতে পারবেন।")
            )
        }
        prefs?.edit()?.putBoolean(KEY_AZURE_NEURAL_TTS_ENABLED, enabled)?.apply()
        _globalAzureNeuralTtsEnabled.value = enabled

        val secureConfigured = isSecureAzureProviderConfigured(null)
        val activeMode = resolveActiveTtsProviderMode(enabled, secureConfigured)
        val providerLabel = if (activeMode == PROVIDER_MODE_AZURE_NEURAL) {
            "উন্নত নিউরাল বাংলা কণ্ঠ"
        } else {
            "ফ্রি অফলাইন বাংলা কণ্ঠ"
        }
        val statusNote = when {
            !enabled -> "গ্লোবাল উন্নত ভয়েস বন্ধ (OFF) — সকল ইউজারের জন্য ফ্রি অফলাইন বাংলা TTS সক্রিয়।"
            enabled && !secureConfigured -> "সুইচ ON করা হয়েছে, তবে নিরাপদ ক্লাউড প্রক্সি সংযুক্ত না থাকায় ফ্রি অফলাইন বাংলা TTS সক্রিয় থাকবে।"
            else -> "গ্লোবাল উন্নত বাংলা ভয়েস সক্রিয় করা হয়েছে।"
        }

        _uiState.update {
            it.copy(
                azureNeuralTtsEnabled = enabled,
                isAzureProviderConfigured = secureConfigured,
                activeTtsProviderLabelBn = providerLabel,
                statusMessageBn = statusNote
            )
        }
        return Result.success(enabled)
    }

    private fun initializePlatformTts(ctx: Context, preferGoogleEngine: Boolean) {
        try {
            val googleInstalled = isGoogleTtsPackageInstalled(ctx)
            val targetPackage = if (preferGoogleEngine && googleInstalled) {
                triedGoogleTtsFirst = true
                GOOGLE_TTS_PACKAGE
            } else {
                triedGoogleTtsFirst = false
                null
            }

            val onInitListener = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@OnInitListener
                    configureUtteranceListener(engine)
                    val bdLocale = Locale("bn", "BD")
                    val inLocale = Locale("bn", "IN")
                    val genericBn = Locale("bn")

                    val bdResult = engine.isLanguageAvailable(bdLocale)
                    val inResult = engine.isLanguageAvailable(inLocale)
                    val bnResult = engine.isLanguageAvailable(genericBn)

                    val languageSupported = when {
                        bdResult >= TextToSpeech.LANG_AVAILABLE -> {
                            engine.language = bdLocale
                            true
                        }
                        inResult >= TextToSpeech.LANG_AVAILABLE -> {
                            engine.language = inLocale
                            true
                        }
                        bnResult >= TextToSpeech.LANG_AVAILABLE -> {
                            engine.language = genericBn
                            true
                        }
                        else -> false
                    }

                    val rawVoices = try {
                        val voicesSet = engine.voices?.toList().orEmpty()
                        platformVoicesById = voicesSet.associateBy { it.name }
                        voicesSet.map { v ->
                            val features = v.features ?: emptySet()
                            val notInstalled = features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                            RawVoiceDescriptor(
                                id = v.name,
                                language = v.locale?.language.orEmpty(),
                                country = v.locale?.country.orEmpty(),
                                isNetworkRequired = v.isNetworkConnectionRequired,
                                quality = v.quality,
                                isInstalled = !notInstalled
                            )
                        }
                    } catch (_: Throwable) {
                        emptyList()
                    }

                    val bengaliVoicesFound = filterAndLabelBengaliVoices(rawVoices)
                    if (!languageSupported && bengaliVoicesFound.isEmpty() && triedGoogleTtsFirst) {
                        // Automatic fallback from Google TTS to system default TTS engine
                        try {
                            engine.shutdown()
                        } catch (_: Throwable) {
                        }
                        initializePlatformTts(ctx, preferGoogleEngine = false)
                        return@OnInitListener
                    }

                    val engineLabel = if (targetPackage == GOOGLE_TTS_PACKAGE) {
                        "Google বাংলা TTS (অফলাইন)"
                    } else {
                        "সিস্টেম বাংলা TTS (অফলাইন)"
                    }
                    _uiState.update { it.copy(preferredEngineLabelBn = engineLabel) }
                    applyDiscoveredVoices(rawVoices, languageSupported)
                } else if (triedGoogleTtsFirst) {
                    // Fallback to default system TTS engine if Google TTS init failed
                    initializePlatformTts(ctx, preferGoogleEngine = false)
                } else {
                    _uiState.update {
                        it.copy(
                            isTtsInitialized = false,
                            isBengaliVoiceAvailable = false,
                            playbackStatus = ZenPlaybackStatus.ERROR,
                            errorMessageBn = "ডিভাইসের Text-to-Speech ইঞ্জিন চালু করা যায়নি।"
                        )
                    }
                }
            }

            tts = if (targetPackage != null) {
                TextToSpeech(ctx, onInitListener, targetPackage)
            } else {
                TextToSpeech(ctx, onInitListener)
            }
        } catch (_: Throwable) {
            _uiState.update {
                it.copy(
                    isTtsInitialized = false,
                    isBengaliVoiceAvailable = false,
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "ডিভাইসে অডিও রিডার সাপোর্ট পাওয়া যায়নি।"
                )
            }
        }
    }

    /**
     * Populates available Bengali voices and restores user's saved voice preference if present.
     * Also callable directly in JVM unit tests without requiring an Android emulator.
     */
    fun applyDiscoveredVoices(
        rawVoices: List<RawVoiceDescriptor>,
        isLanguageSupportedByEngine: Boolean = true
    ) {
        val bengaliOptions = filterAndLabelBengaliVoices(rawVoices)
        val hasBengali = isLanguageSupportedByEngine || bengaliOptions.isNotEmpty()

        val savedId = _uiState.value.selectedVoiceId
        val resolvedVoiceId = when {
            bengaliOptions.any { it.id == savedId } -> savedId
            bengaliOptions.isNotEmpty() -> bengaliOptions.first().id
            else -> ""
        }

        if (resolvedVoiceId.isNotEmpty()) {
            platformVoicesById[resolvedVoiceId]?.let { v ->
                try {
                    tts?.voice = v
                } catch (_: Throwable) {
                }
            }
        }

        val infoNote = when {
            !hasBengali -> null
            bengaliOptions.size == 1 -> "ডিভাইসে ১টি বাংলা ভয়েস পাওয়া গেছে"
            else -> null
        }

        val errorNote = if (!hasBengali) {
            "বাংলা ভয়েস পাওয়া যায়নি। ফোনের Text-to-Speech সেটিংস থেকে বাংলা ভয়েস ডাউনলোড করুন।"
        } else {
            null
        }

        _uiState.update {
            it.copy(
                isTtsInitialized = true,
                isBengaliVoiceAvailable = hasBengali,
                availableVoices = bengaliOptions,
                selectedVoiceId = resolvedVoiceId,
                statusMessageBn = infoNote,
                errorMessageBn = errorNote
            )
        }
    }

    private fun configureUtteranceListener(engine: TextToSpeech) {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                scope.launch {
                    isTtsActivelySpeakingChunk = true
                    applyDynamicAmbientVolume()
                }
            }

            override fun onDone(utteranceId: String?) {
                scope.launch {
                    isTtsActivelySpeakingChunk = false
                    applyDynamicAmbientVolume()
                    onCurrentChunkFinished()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                scope.launch {
                    isTtsActivelySpeakingChunk = false
                    _uiState.update {
                        it.copy(
                            playbackStatus = ZenPlaybackStatus.ERROR,
                            errorMessageBn = "পাঠের সময় সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                        )
                    }
                    pauseAmbientAudio()
                }
            }
        })
    }

    fun togglePanelExpanded() {
        _uiState.update { it.copy(isPanelExpanded = !it.isPanelExpanded) }
    }

    fun setPanelExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isPanelExpanded = expanded) }
    }

    /**
     * Starts or resumes reading a Writing after verifying the security & approval gate.
     */
    fun playOrResumeWriting(writing: Writing?, currentUser: User?): Boolean {
        if (!canPlayWriting(writing, currentUser)) {
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "এই লেখাটি বর্তমানে অডিও পাঠের জন্য অনুমোদিত নয়।"
                )
            }
            return false
        }
        val w = writing!!
        return startOrResumeInternal(
            contentId = "writing_${w.id}",
            title = w.title,
            authorName = w.authorName,
            category = w.category,
            content = w.content
        )
    }

    /**
     * Starts or resumes reading a Classic / FeaturedLiterature item.
     */
    fun playOrResumeFeaturedLiterature(literature: FeaturedLiterature?): Boolean {
        if (!canPlayFeaturedLiterature(literature)) {
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "এই সাহিত্যকর্মটি অডিও পাঠের জন্য উপলব্ধ নয়।"
                )
            }
            return false
        }
        val lit = literature!!
        return startOrResumeInternal(
            contentId = "classic_${lit.id}",
            title = lit.title,
            authorName = lit.authorName,
            category = lit.type,
            content = lit.content
        )
    }

    /**
     * Starts or resumes reading a published Magic Box item (poem, short story, quote).
     */
    fun playOrResumeMagicBoxContent(
        contentId: String,
        title: String,
        authorName: String,
        category: String,
        content: String
    ): Boolean {
        if (content.isBlank()) {
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "পাঠ করার মতো কোনো লেখা পাওয়া যায়নি।"
                )
            }
            return false
        }
        return startOrResumeInternal(
            contentId = "magicbox_$contentId",
            title = title,
            authorName = authorName,
            category = category,
            content = content
        )
    }

    private fun startOrResumeInternal(
        contentId: String,
        title: String,
        authorName: String,
        category: String,
        content: String
    ): Boolean {
        if (!_uiState.value.isBengaliVoiceAvailable) {
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "বাংলা ভয়েস পাওয়া যায়নি। ফোনের Text-to-Speech সেটিংস থেকে বাংলা ভয়েস ডাউনলোড করুন।"
                )
            }
            return false
        }

        val naturalPitch = resolveNaturalPitchForCategory(category)
        if (activeContentId != contentId || activeSpeechChunks.isEmpty()) {
            activeContentId = contentId
            activeSpeechChunks = buildSpeechChunks(title, authorName, content, category)
            activeChunks = activeSpeechChunks.map { it.text }
            val firstChunk = activeSpeechChunks.firstOrNull()
            _uiState.update {
                it.copy(
                    currentChunkIndex = 0,
                    totalChunks = activeSpeechChunks.size,
                    currentChunkText = firstChunk?.text.orEmpty(),
                    currentChunkBoundaryLabel = firstChunk?.boundary?.labelBn.orEmpty(),
                    currentPauseAfterMs = firstChunk?.pauseAfterMs ?: 0L,
                    pitch = naturalPitch,
                    errorMessageBn = null
                )
            }
        } else {
            val currentChunk = activeSpeechChunks.getOrNull(_uiState.value.currentChunkIndex)
            _uiState.update {
                it.copy(
                    pitch = naturalPitch,
                    currentChunkText = currentChunk?.text.orEmpty(),
                    currentChunkBoundaryLabel = currentChunk?.boundary?.labelBn.orEmpty(),
                    currentPauseAfterMs = currentChunk?.pauseAfterMs ?: 0L,
                    errorMessageBn = null
                )
            }
        }

        if (activeSpeechChunks.isEmpty()) {
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "পাঠ করার মতো কোনো লেখা পাওয়া যায়নি।"
                )
            }
            return false
        }

        requestAudioFocus()
        _uiState.update {
            it.copy(
                playbackStatus = ZenPlaybackStatus.PLAYING,
                totalChunks = activeSpeechChunks.size,
                errorMessageBn = null
            )
        }
        speakCurrentChunk()
        syncAmbientAudioWithPlayback()
        return true
    }

    /**
     * Navigates to the previous readable chunk/line.
     */
    fun previousChunk(): Boolean {
        if (activeSpeechChunks.isEmpty()) return false
        cadencePauseJob?.cancel()
        val prevIndex = (_uiState.value.currentChunkIndex - 1).coerceAtLeast(0)
        val chunk = activeSpeechChunks[prevIndex]
        _uiState.update {
            it.copy(
                currentChunkIndex = prevIndex,
                currentChunkText = chunk.text,
                currentChunkBoundaryLabel = chunk.boundary.labelBn,
                currentPauseAfterMs = chunk.pauseAfterMs,
                errorMessageBn = null
            )
        }
        if (_uiState.value.playbackStatus == ZenPlaybackStatus.PLAYING) {
            speakCurrentChunk()
        }
        return true
    }

    /**
     * Navigates to the next readable chunk/line.
     */
    fun nextChunk(): Boolean {
        if (activeSpeechChunks.isEmpty()) return false
        val nextIndex = _uiState.value.currentChunkIndex + 1
        if (nextIndex >= activeSpeechChunks.size) return false
        cadencePauseJob?.cancel()
        val chunk = activeSpeechChunks[nextIndex]
        _uiState.update {
            it.copy(
                currentChunkIndex = nextIndex,
                currentChunkText = chunk.text,
                currentChunkBoundaryLabel = chunk.boundary.labelBn,
                currentPauseAfterMs = chunk.pauseAfterMs,
                errorMessageBn = null
            )
        }
        if (_uiState.value.playbackStatus == ZenPlaybackStatus.PLAYING) {
            speakCurrentChunk()
        }
        return true
    }

    fun pause() {
        if (_uiState.value.playbackStatus != ZenPlaybackStatus.PLAYING) return
        isAdvancingChunk = false
        isTtsActivelySpeakingChunk = false
        cadencePauseJob?.cancel()
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        pauseAmbientAudio()
        _uiState.update {
            it.copy(playbackStatus = ZenPlaybackStatus.PAUSED)
        }
    }

    fun stop(expiredByTimer: Boolean = false) {
        isAdvancingChunk = false
        isTtsActivelySpeakingChunk = false
        cadencePauseJob?.cancel()
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        stopAndReleaseAmbientAudio()
        abandonAudioFocus()

        if (!expiredByTimer) {
            cancelSleepTimerInternal(clearUiState = false)
        }

        val firstChunk = activeSpeechChunks.firstOrNull()
        _uiState.update {
            it.copy(
                playbackStatus = ZenPlaybackStatus.IDLE,
                currentChunkIndex = 0,
                currentChunkText = firstChunk?.text.orEmpty(),
                currentChunkBoundaryLabel = firstChunk?.boundary?.labelBn.orEmpty(),
                currentPauseAfterMs = firstChunk?.pauseAfterMs ?: 0L,
                statusMessageBn = if (expiredByTimer) {
                    "স্লিপ টাইমার শেষ হয়েছে — অডিও বন্ধ করা হয়েছে।"
                } else {
                    it.statusMessageBn
                }
            )
        }
    }

    fun selectVoice(voiceId: String) {
        val option = _uiState.value.availableVoices.firstOrNull { it.id == voiceId } ?: return
        prefs?.edit()?.putString(KEY_VOICE_ID, option.id)?.apply()
        platformVoicesById[option.id]?.let { platformVoice ->
            try {
                tts?.voice = platformVoice
            } catch (_: Throwable) {
            }
        }
        _uiState.update {
            it.copy(
                selectedVoiceId = option.id,
                statusMessageBn = "নির্বাচিত ভয়েস: ${option.displayName}"
            )
        }
        if (_uiState.value.playbackStatus == ZenPlaybackStatus.PLAYING) {
            speakCurrentChunk()
        }
    }

    fun selectSpeechRate(rate: ZenSpeechRate) {
        prefs?.edit()?.putFloat(KEY_SPEECH_RATE, rate.multiplier)?.apply()
        try {
            tts?.setSpeechRate(rate.multiplier)
        } catch (_: Throwable) {
        }
        _uiState.update {
            it.copy(speechRate = rate)
        }
        if (_uiState.value.playbackStatus == ZenPlaybackStatus.PLAYING) {
            speakCurrentChunk()
        }
    }

    fun selectAmbientSound(sound: ZenAmbientSound) {
        prefs?.edit()?.putString(KEY_AMBIENT_SOUND, sound.id)?.apply()
        val previous = _uiState.value.ambientSound
        _uiState.update { it.copy(ambientSound = sound) }
        if (previous != sound) {
            stopAndReleaseAmbientAudio()
            if (sound.assetPath != null && !isAmbientAssetReadable(sound.assetPath)) {
                _uiState.update {
                    it.copy(
                        statusMessageBn = "আবহ অডিও ফাইলটি (${sound.labelBn}) লোড করা যায়নি, তবে সাহিত্য পাঠ স্বাভাবিকভাবে চলবে।"
                    )
                }
                return
            }
            syncAmbientAudioWithPlayback()
        }
    }

    fun setAmbientVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, MAX_AMBIENT_VOLUME)
        prefs?.edit()?.putFloat(KEY_AMBIENT_VOLUME, clamped)?.apply()
        _uiState.update { it.copy(ambientVolume = clamped) }
        applyDynamicAmbientVolume()
    }

    private fun applyDynamicAmbientVolume() {
        val state = _uiState.value
        val effectiveVol = computeEffectiveAmbientVolume(
            baseVolume = state.ambientVolume,
            isTtsSpeakingChunk = isTtsActivelySpeakingChunk && state.playbackStatus == ZenPlaybackStatus.PLAYING,
            timerRemainingSeconds = state.timerRemainingSeconds,
            isTimerActive = state.activeTimerPreset != ZenTimerPreset.OFF
        )
        currentEffectiveAmbientVolume = effectiveVol
        try {
            mediaPlayer?.setVolume(effectiveVol, effectiveVol)
        } catch (_: Throwable) {
        }
    }

    /**
     * Sets a preset sleep timer (OFF, 10, 20, 30 minutes).
     */
    fun setPresetSleepTimer(preset: ZenTimerPreset) {
        when (preset) {
            ZenTimerPreset.OFF -> {
                cancelSleepTimerInternal(clearUiState = true)
                applyDynamicAmbientVolume()
            }
            ZenTimerPreset.MIN_10, ZenTimerPreset.MIN_20, ZenTimerPreset.MIN_30 -> {
                startSleepTimerMinutes(preset.minutes, preset)
            }
            ZenTimerPreset.CUSTOM -> {
                // Handled via applyCustomSleepTimer(input)
            }
        }
    }

    /**
     * Validates and starts a custom sleep timer (1..180 minutes).
     */
    fun applyCustomSleepTimer(rawMinutesInput: String): CustomTimerValidationResult {
        val validation = validateCustomTimerMinutes(rawMinutesInput)
        if (validation is CustomTimerValidationResult.Valid) {
            startSleepTimerMinutes(validation.minutes, ZenTimerPreset.CUSTOM)
        }
        return validation
    }

    private fun startSleepTimerMinutes(minutes: Int, preset: ZenTimerPreset) {
        sleepTimerJob?.cancel()
        val totalSeconds = minutes.toLong() * 60L
        val startRealtimeMs = elapsedRealtimeProvider()
        val targetEndMs = startRealtimeMs + (totalSeconds * 1000L)

        _uiState.update {
            it.copy(
                activeTimerPreset = preset,
                activeTimerTotalMinutes = minutes,
                timerRemainingSeconds = totalSeconds,
                timerRemainingFormattedBn = formatRemainingSecondsBn(totalSeconds),
                errorMessageBn = null
            )
        }

        sleepTimerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val nowMs = elapsedRealtimeProvider()
                val remainingMs = (targetEndMs - nowMs).coerceAtLeast(0L)
                val remainingSec = (remainingMs + 999L) / 1000L
                if (remainingMs <= 0L) {
                    _uiState.update {
                        it.copy(
                            activeTimerPreset = ZenTimerPreset.OFF,
                            activeTimerTotalMinutes = 0,
                            timerRemainingSeconds = 0L,
                            timerRemainingFormattedBn = ""
                        )
                    }
                    stop(expiredByTimer = true)
                    break
                } else {
                    _uiState.update {
                        it.copy(
                            timerRemainingSeconds = remainingSec,
                            timerRemainingFormattedBn = formatRemainingSecondsBn(remainingSec)
                        )
                    }
                    // Smooth volume fade-out during the final 5 seconds
                    if (remainingSec <= FADE_OUT_WINDOW_SECONDS) {
                        applyDynamicAmbientVolume()
                    }
                }
            }
        }
    }

    private fun cancelSleepTimerInternal(clearUiState: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (clearUiState) {
            _uiState.update {
                it.copy(
                    activeTimerPreset = ZenTimerPreset.OFF,
                    activeTimerTotalMinutes = 0,
                    timerRemainingSeconds = 0L,
                    timerRemainingFormattedBn = ""
                )
            }
        }
    }

    private fun speakCurrentChunk() {
        val state = _uiState.value
        val speechChunk = activeSpeechChunks.getOrNull(state.currentChunkIndex)
        val chunkText = speechChunk?.text ?: activeChunks.getOrNull(state.currentChunkIndex) ?: run {
            stop(expiredByTimer = false)
            return
        }
        _uiState.update {
            it.copy(
                currentChunkText = chunkText,
                currentChunkBoundaryLabel = speechChunk?.boundary?.labelBn.orEmpty(),
                currentPauseAfterMs = speechChunk?.pauseAfterMs ?: 0L
            )
        }

        val engine = tts ?: return
        try {
            platformVoicesById[state.selectedVoiceId]?.let { v ->
                engine.voice = v
            }
            engine.setSpeechRate(state.speechRate.multiplier)
            engine.setPitch(state.pitch)
            val volumeFactor = if (state.activeTimerPreset != ZenTimerPreset.OFF &&
                state.timerRemainingSeconds in 1L..FADE_OUT_WINDOW_SECONDS
            ) {
                (state.timerRemainingSeconds.toFloat() / FADE_OUT_WINDOW_SECONDS.toFloat()).coerceIn(0.2f, 1.0f)
            } else {
                1.0f
            }
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volumeFactor)
            }
            isAdvancingChunk = true
            isTtsActivelySpeakingChunk = true
            applyDynamicAmbientVolume()
            engine.speak(
                chunkText,
                TextToSpeech.QUEUE_FLUSH,
                params,
                "zen_chunk_${state.currentChunkIndex}"
            )
        } catch (_: Throwable) {
            isTtsActivelySpeakingChunk = false
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.ERROR,
                    errorMessageBn = "অডিও পাঠ শুরু করা যায়নি।"
                )
            }
        }
    }

    internal fun onCurrentChunkFinished() {
        if (_uiState.value.playbackStatus != ZenPlaybackStatus.PLAYING) return
        val currentIdx = _uiState.value.currentChunkIndex
        val currentSpeechChunk = activeSpeechChunks.getOrNull(currentIdx)
        val nextIndex = currentIdx + 1
        if (nextIndex < activeChunks.size) {
            val pauseMs = currentSpeechChunk?.pauseAfterMs ?: 0L
            val nextSpeechChunk = activeSpeechChunks.getOrNull(nextIndex)
            _uiState.update {
                it.copy(
                    currentChunkIndex = nextIndex,
                    currentChunkText = nextSpeechChunk?.text ?: activeChunks[nextIndex],
                    currentChunkBoundaryLabel = nextSpeechChunk?.boundary?.labelBn.orEmpty(),
                    currentPauseAfterMs = nextSpeechChunk?.pauseAfterMs ?: 0L
                )
            }
            if (pauseMs > 0L && tts != null) {
                cadencePauseJob?.cancel()
                cadencePauseJob = scope.launch {
                    delay(pauseMs)
                    if (_uiState.value.playbackStatus == ZenPlaybackStatus.PLAYING) {
                        speakCurrentChunk()
                    }
                }
            } else {
                speakCurrentChunk()
            }
        } else {
            // Reached end of literature cleanly
            stopAndReleaseAmbientAudio()
            abandonAudioFocus()
            _uiState.update {
                it.copy(
                    playbackStatus = ZenPlaybackStatus.IDLE,
                    currentChunkIndex = 0,
                    statusMessageBn = "সম্পূর্ণ লেখাটি পাঠ করা শেষ হয়েছে।"
                )
            }
        }
    }

    private fun isAmbientAssetReadable(assetPath: String): Boolean {
        assetAvailabilityOverride?.let { overrideCheck ->
            return runCatching { overrideCheck(assetPath) }.getOrDefault(false)
        }
        val ctx = appContext
        if (ctx != null) {
            return try {
                ctx.assets.openFd(assetPath).use { afd ->
                    afd.length > 128L
                }
            } catch (_: Throwable) {
                false
            }
        }
        return try {
            val cwd = File(System.getProperty("user.dir") ?: ".")
            val root = if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
            val assetFile = File(root, "app/src/main/assets/$assetPath")
            assetFile.exists() && assetFile.isFile && assetFile.length() > 128L
        } catch (_: Throwable) {
            false
        }
    }

    private fun syncAmbientAudioWithPlayback() {
        val state = _uiState.value
        val sound = state.ambientSound
        if (state.playbackStatus != ZenPlaybackStatus.PLAYING || !sound.hasAudioSource) {
            if (!sound.hasAudioSource) {
                stopAndReleaseAmbientAudio()
            } else {
                pauseAmbientAudio()
            }
            return
        }

        if (sound.assetPath != null && !isAmbientAssetReadable(sound.assetPath)) {
            stopAndReleaseAmbientAudio()
            _uiState.update {
                it.copy(
                    statusMessageBn = "আবহ অডিও ফাইলটি (${sound.labelBn}) লোড করা যায়নি, তবে সাহিত্য পাঠ স্বাভাবিকভাবে চলবে।"
                )
            }
            return
        }

        val ctx = appContext
        if (ctx == null) {
            activeAmbientTrackId = sound.id
            isAmbientAudioLooping = true
            isAmbientAudioPlaying = true
            applyDynamicAmbientVolume()
            return
        }

        try {
            if (mediaPlayer == null) {
                mediaPlayer = when {
                    sound.rawResId != null -> {
                        MediaPlayer.create(ctx, sound.rawResId)?.apply {
                            isLooping = true
                        }
                    }
                    !sound.assetPath.isNullOrBlank() -> {
                        ctx.assets.openFd(sound.assetPath).use { afd ->
                            MediaPlayer().apply {
                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                isLooping = true
                                prepare()
                            }
                        }
                    }
                    else -> null
                }
            }
            val player = mediaPlayer
            if (player != null) {
                player.isLooping = true
                applyDynamicAmbientVolume()
                if (!player.isPlaying) {
                    player.start()
                }
                activeAmbientTrackId = sound.id
                isAmbientAudioLooping = player.isLooping
                isAmbientAudioPlaying = true
            } else {
                activeAmbientTrackId = ZenAmbientSound.OFF.id
                isAmbientAudioLooping = false
                isAmbientAudioPlaying = false
                _uiState.update {
                    it.copy(
                        statusMessageBn = "আবহ অডিও ফাইলটি (${sound.labelBn}) লোড করা যায়নি, তবে সাহিত্য পাঠ স্বাভাবিকভাবে চলবে।"
                    )
                }
            }
        } catch (_: Throwable) {
            // Graceful fallback: TTS continues even if ambient audio fails or MediaPlayer throws on a device
            stopAndReleaseAmbientAudio()
            _uiState.update {
                it.copy(
                    statusMessageBn = "আবহ অডিও ফাইলটি (${sound.labelBn}) লোড করা যায়নি, তবে সাহিত্য পাঠ স্বাভাবিকভাবে চলবে।"
                )
            }
        }
    }

    private fun pauseAmbientAudio() {
        isAmbientAudioPlaying = false
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Throwable) {
        }
    }

    private fun stopAndReleaseAmbientAudio() {
        val hadActiveTrack = (mediaPlayer != null) || isAmbientAudioPlaying || (activeAmbientTrackId != ZenAmbientSound.OFF.id)
        if (hadActiveTrack) {
            ambientStopAndReleaseCount++
        }
        isAmbientAudioPlaying = false
        isAmbientAudioLooping = false
        activeAmbientTrackId = ZenAmbientSound.OFF.id
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun requestAudioFocus() {
        val ctx = appContext ?: return
        try {
            val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener { focusChange ->
                        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            scope.launch { pause() }
                        }
                    }
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            }
        } catch (_: Throwable) {
        }
    }

    private fun abandonAudioFocus() {
        val ctx = appContext ?: return
        try {
            val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            }
        } catch (_: Throwable) {
        }
    }

    fun openSystemTtsSettings(context: Context) {
        try {
            val ttsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(ttsIntent)
        } catch (_: Throwable) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
            } catch (_: Throwable) {
            }
        }
    }

    @Volatile
    private var isReleased: Boolean = false

    fun isManagerReleased(): Boolean = isReleased

    fun release() {
        if (isReleased) return
        isReleased = true
        runCatching { cadencePauseJob?.cancel() }
        cadencePauseJob = null
        runCatching { cancelSleepTimerInternal(clearUiState = true) }
        runCatching { stopAndReleaseAmbientAudio() }
        runCatching { abandonAudioFocus() }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        } finally {
            tts = null
        }
        _uiState.update {
            it.copy(
                playbackStatus = ZenPlaybackStatus.IDLE
            )
        }
        runCatching { scope.cancel() }
    }
}
