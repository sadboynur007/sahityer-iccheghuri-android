package com.example

import com.example.data.model.FeaturedLiterature
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.service.CustomTimerValidationResult
import com.example.service.RawVoiceDescriptor
import com.example.service.ZenAmbientSound
import com.example.service.ZenAudioReaderManager
import com.example.service.ZenChunkBoundary
import com.example.service.ZenPlaybackStatus
import com.example.service.ZenSpeechRate
import com.example.service.ZenTimerPreset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.text.Normalizer

@OptIn(ExperimentalCoroutinesApi::class)
class ZenAudioReaderVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun `1 verify target version 1_2_32_plus_34 and package identity`() {
        assertEquals("com.sahityericcheghuri.app", BuildConfig.APPLICATION_ID)
        assertEquals(57, BuildConfig.VERSION_CODE)
        assertEquals("1.2.54", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `2 filterAndLabelBengaliVoices filters bn locales excludes uninstalled and generates friendly Bengali names`() {
        val rawVoices = listOf(
            RawVoiceDescriptor(id = "en-us-x-sfg-local", language = "en", country = "US", isNetworkRequired = false),
            RawVoiceDescriptor(id = "hi-in-x-hia-local", language = "hi", country = "IN", isNetworkRequired = false),
            RawVoiceDescriptor(id = "bn-bd-uninstalled", language = "bn", country = "BD", isNetworkRequired = false, isInstalled = false),
            RawVoiceDescriptor(id = "bn-in-x-bnm-network", language = "bn", country = "IN", isNetworkRequired = true),
            RawVoiceDescriptor(id = "bn-bd-x-ban-local", language = "bn", country = "BD", isNetworkRequired = false),
            RawVoiceDescriptor(id = "bn-in-x-bnf-local", language = "bn", country = "IN", isNetworkRequired = false)
        )

        val options = ZenAudioReaderManager.filterAndLabelBengaliVoices(rawVoices)
        assertEquals(3, options.size)

        // First should be offline BD voice, second offline IN voice, third network IN voice
        assertEquals("bn-bd-x-ban-local", options[0].id)
        assertEquals("কণ্ঠ ১ — স্বাভাবিক (বাংলাদেশ)", options[0].displayName)

        assertEquals("bn-in-x-bnf-local", options[1].id)
        assertEquals("কণ্ঠ ২ — কোমল (ভারত)", options[1].displayName)

        assertEquals("bn-in-x-bnm-network", options[2].id)
        assertEquals("কণ্ঠ ৩ — স্পষ্ট (ভারত)", options[2].displayName)
    }

    @Test
    fun `3 single voice and zero voice fallback states work without fake voices`() {
        val dispatcher = StandardTestDispatcher()
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = dispatcher,
            autoInitPlatformTts = false
        )

        // Case A: Single Bengali voice on device
        manager.applyDiscoveredVoices(
            rawVoices = listOf(RawVoiceDescriptor(id = "bn-bd-local-1", language = "bn", country = "BD")),
            isLanguageSupportedByEngine = true
        )
        assertEquals(1, manager.uiState.value.availableVoices.size)
        assertTrue(manager.uiState.value.isBengaliVoiceAvailable)
        assertEquals("ডিভাইসে ১টি বাংলা ভয়েস পাওয়া গেছে", manager.uiState.value.statusMessageBn)
        assertNull(manager.uiState.value.errorMessageBn)

        // Case B: Zero Bengali voices on device
        manager.applyDiscoveredVoices(
            rawVoices = emptyList(),
            isLanguageSupportedByEngine = false
        )
        assertTrue(manager.uiState.value.availableVoices.isEmpty())
        assertFalse(manager.uiState.value.isBengaliVoiceAvailable)
        assertTrue(manager.uiState.value.errorMessageBn?.contains("বাংলা ভয়েস পাওয়া যায়নি") == true)

        manager.release()
    }

    @Test
    fun `4 validateCustomTimerMinutes accepts 1 to 180 in Bengali or ASCII and rejects invalid inputs`() {
        val validAscii = ZenAudioReaderManager.validateCustomTimerMinutes("15")
        assertTrue(validAscii is CustomTimerValidationResult.Valid && validAscii.minutes == 15)

        val validBengali = ZenAudioReaderManager.validateCustomTimerMinutes("৪৫")
        assertTrue(validBengali is CustomTimerValidationResult.Valid && validBengali.minutes == 45)

        val validMin = ZenAudioReaderManager.validateCustomTimerMinutes("১")
        assertTrue(validMin is CustomTimerValidationResult.Valid && validMin.minutes == 1)

        val validMax = ZenAudioReaderManager.validateCustomTimerMinutes("১৮০")
        assertTrue(validMax is CustomTimerValidationResult.Valid && validMax.minutes == 180)

        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("0") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("০") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("-10") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("181") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("১৮১") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("   ") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("পনেরো") is CustomTimerValidationResult.Invalid)
        assertTrue(ZenAudioReaderManager.validateCustomTimerMinutes("12.5") is CustomTimerValidationResult.Invalid)
    }

    @Test
    fun `5 security gate blocks unapproved writings for non-owners and allows approved writings`() {
        val author = User(id = "author_1", email = "author1@example.com", name = "লেখক")
        val stranger = User(id = "stranger_2", email = "stranger2@example.com", name = "অন্য পাঠক")
        val admin = User(id = "admin_1", email = "admin1@example.com", name = "অ্যাডমিন", role = User.ROLE_ADMIN)

        val approvedPoem = Writing(
            id = "w_approved",
            title = "শরতের মেঘ",
            category = "কবিতা",
            content = "নীল আকাশে সাদা মেঘ ভাসে।",
            authorId = author.id,
            authorName = author.name,
            status = Writing.STATUS_APPROVED
        )

        val pendingPoem = approvedPoem.copy(
            id = "w_pending",
            status = Writing.STATUS_PENDING
        )

        assertTrue(ZenAudioReaderManager.canPlayWriting(approvedPoem, null))
        assertTrue(ZenAudioReaderManager.canPlayWriting(approvedPoem, stranger))

        assertFalse(ZenAudioReaderManager.canPlayWriting(pendingPoem, null))
        assertFalse(ZenAudioReaderManager.canPlayWriting(pendingPoem, stranger))

        assertTrue(ZenAudioReaderManager.canPlayWriting(pendingPoem, author))
        assertTrue(ZenAudioReaderManager.canPlayWriting(pendingPoem, admin))

        val activeClassic = FeaturedLiterature(
            id = "lit_1",
            title = "বিদ্রোহী",
            authorId = "poet_nazrul",
            authorName = "কাজী নজরুল ইসলাম",
            type = "কবিতা",
            content = "বল বীর — বল উন্নত মম শির!",
            isActive = true
        )
        assertTrue(ZenAudioReaderManager.canPlayFeaturedLiterature(activeClassic))
        assertFalse(ZenAudioReaderManager.canPlayFeaturedLiterature(activeClassic.copy(isActive = false)))
    }

    @Test
    fun `6 playback state machine and sleep timer expiration stop TTS and ambient audio cleanly`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        var fakeElapsedRealtimeMs = 1_000_000L

        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = testDispatcher,
            elapsedRealtimeProvider = { fakeElapsedRealtimeMs },
            autoInitPlatformTts = false
        )

        manager.applyDiscoveredVoices(
            rawVoices = listOf(
                RawVoiceDescriptor("bn-bd-1", "bn", "BD"),
                RawVoiceDescriptor("bn-in-2", "bn", "IN")
            ),
            isLanguageSupportedByEngine = true
        )

        val approvedPoem = Writing(
            id = "poem_101",
            title = "বাংলার মুখ",
            category = "কবিতা",
            content = "বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ খুঁজিতে যাই না আর।",
            authorName = "জীবনানন্দ দাশ",
            status = Writing.STATUS_APPROVED
        )

        val started = manager.playOrResumeWriting(approvedPoem, currentUser = null)
        assertTrue(started)
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertEquals(0.98f, manager.uiState.value.pitch, 0.001f)

        manager.pause()
        assertEquals(ZenPlaybackStatus.PAUSED, manager.uiState.value.playbackStatus)

        manager.playOrResumeWriting(approvedPoem, currentUser = null)
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)

        manager.selectSpeechRate(ZenSpeechRate.RECITATION)
        assertEquals(ZenSpeechRate.RECITATION, manager.uiState.value.speechRate)
        assertEquals(0.9f, manager.uiState.value.speechRate.multiplier, 0.001f)

        manager.selectAmbientSound(ZenAmbientSound.RAIN)
        assertEquals(ZenAmbientSound.RAIN, manager.uiState.value.ambientSound)

        val timerRes = manager.applyCustomSleepTimer("১")
        assertTrue(timerRes is CustomTimerValidationResult.Valid)
        assertEquals(ZenTimerPreset.CUSTOM, manager.uiState.value.activeTimerPreset)
        assertEquals(60L, manager.uiState.value.timerRemainingSeconds)

        fakeElapsedRealtimeMs += 30_000L
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertEquals(30L, manager.uiState.value.timerRemainingSeconds)

        fakeElapsedRealtimeMs += 30_000L
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(ZenPlaybackStatus.IDLE, manager.uiState.value.playbackStatus)
        assertEquals(ZenTimerPreset.OFF, manager.uiState.value.activeTimerPreset)
        assertEquals(0L, manager.uiState.value.timerRemainingSeconds)
        assertEquals("স্লিপ টাইমার শেষ হয়েছে — অডিও বন্ধ করা হয়েছে।", manager.uiState.value.statusMessageBn)

        manager.release()
    }

    @Test
    fun `7 local offline ambient audio WAV assets and ASSET_LICENSE exist and have valid RIFF WAVE headers`() {
        val root = resolveProjectRoot()
        val licenseFile = File(root, "ASSET_LICENSE.md")
        assertTrue("ASSET_LICENSE.md must exist", licenseFile.exists() && licenseFile.length() > 200)

        val rawFiles = listOf(
            "ambient_rain.wav",
            "ambient_night_crickets.wav",
            "ambient_soft_wind.wav"
        )
        for (fileName in rawFiles) {
            val wavFile = File(root, "app/src/main/res/raw/$fileName")
            assertTrue("$fileName must exist and be non-empty", wavFile.exists() && wavFile.length() > 50_000L)
            val header = wavFile.inputStream().use { input ->
                val bytes = ByteArray(12)
                input.read(bytes)
                String(bytes, Charsets.US_ASCII)
            }
            assertTrue("$fileName must start with RIFF", header.startsWith("RIFF"))
            assertTrue("$fileName must contain WAVE format marker", header.endsWith("WAVE"))
        }
    }

    @Test
    fun `8 Bengali conjuncts vowel signs chandrabindu and decomposed NFD text normalize cleanly to NFC`() {
        val rawNfd = Normalizer.normalize(
            "সাহিত্যের ইচ্ছেঘুড়ি — বিদ্রোহী হৃৎপিণ্ডে স্বাধীনতা ও চাঁদের জ্যোৎস্না দুঃখ সঙ্ঘ",
            Normalizer.Form.NFD
        )
        val cleaned = ZenAudioReaderManager.cleanBengaliTextForTts(rawNfd)
        assertTrue(Normalizer.isNormalized(cleaned, Normalizer.Form.NFC))
        assertTrue(cleaned.contains("সাহিত্যের ইচ্ছেঘুড়ি"))
        assertTrue(cleaned.contains("বিদ্রোহী"))
        assertTrue(cleaned.contains("স্বাধীনতা"))
        assertTrue(cleaned.contains("চাঁদের জ্যোৎস্না"))
        assertTrue(cleaned.contains("দুঃখ"))
        assertTrue(cleaned.contains("সঙ্ঘ"))
    }

    @Test
    fun `9 Bengali punctuation double danda and ASCII pipe normalize to standard Bengali danda`() {
        val raw = "চিত্ত যেথা ভয়শূন্য || উচ্চ যেথা শির ।। জ্ঞান যেথা মুক্ত | সেখানেই মুক্তি ॥"
        val cleaned = ZenAudioReaderManager.cleanBengaliTextForTts(raw)
        assertEquals(
            "চিত্ত যেথা ভয়শূন্য। উচ্চ যেথা শির। জ্ঞান যেথা মুক্ত। সেখানেই মুক্তি।",
            cleaned
        )
    }

    @Test
    fun `10 poem line break vs stanza break produces distinct pause durations`() {
        val poemContent = """
            আকাশ ভরা সূর্য তারা,
            বিশ্ব ভরা প্রাণ,

            তাহারি মাঝখানে আমি
            পেয়েছি মোর স্থান।
        """.trimIndent()

        val chunks = ZenAudioReaderManager.buildSpeechChunks(
            title = "আকাশ ভরা সূর্য তারা",
            authorName = "রবীন্দ্রনাথ ঠাকুর",
            content = poemContent,
            category = "কবিতা"
        )

        assertEquals(5, chunks.size)
        // Chunk 0: Intro (650ms)
        assertEquals(ZenChunkBoundary.INTRO, chunks[0].boundary)
        assertEquals(650L, chunks[0].pauseAfterMs)

        // Chunk 1: Stanza 1 Line 1 -> POEM_LINE (320ms)
        assertEquals("আকাশ ভরা সূর্য তারা,", chunks[1].text)
        assertEquals(ZenChunkBoundary.POEM_LINE, chunks[1].boundary)
        assertEquals(320L, chunks[1].pauseAfterMs)

        // Chunk 2: Stanza 1 Line 2 (end of stanza 1) -> POEM_STANZA (700ms)
        assertEquals("বিশ্ব ভরা প্রাণ,", chunks[2].text)
        assertEquals(ZenChunkBoundary.POEM_STANZA, chunks[2].boundary)
        assertEquals(700L, chunks[2].pauseAfterMs)

        // Chunk 3: Stanza 2 Line 1 -> POEM_LINE (320ms)
        assertEquals("তাহারি মাঝখানে আমি", chunks[3].text)
        assertEquals(ZenChunkBoundary.POEM_LINE, chunks[3].boundary)
        assertEquals(320L, chunks[3].pauseAfterMs)

        // Chunk 4: Final line -> FINAL (0ms)
        assertEquals("পেয়েছি মোর স্থান।", chunks[4].text)
        assertEquals(ZenChunkBoundary.FINAL, chunks[4].boundary)
        assertEquals(0L, chunks[4].pauseAfterMs)
    }

    @Test
    fun `11 long prose story splits into safe sentence chunks under 260 characters`() {
        val sentence = "গ্রামের মেঠো পথ ধরে হাঁটতে হাঁটতে অপু দেখল নদীর ওপারে কাশফুলের সাদা ঢেউ বাতাসে দুলছে। "
        val longStory = sentence.repeat(18)
        val chunks = ZenAudioReaderManager.buildSpeechChunks(
            title = "পথের পাঁচালী",
            authorName = "বিভূতিভূষণ বন্দ্যোপাধ্যায়",
            content = longStory,
            category = "গল্প"
        )

        assertTrue("Long story should be split into multiple chunks", chunks.size >= 5)
        for (chunk in chunks) {
            assertTrue(
                "Every chunk must be <= 260 chars but was ${chunk.text.length}",
                chunk.text.length <= ZenAudioReaderManager.MAX_CHUNK_CHARS
            )
        }
    }

    @Test
    fun `12 cleanBengaliTextForTts strips HTML Markdown URLs and decorative noise safely`() {
        val noisy = """
            ### **কবিতার শিরোনাম**
            ══════════════════════
            <p>বাংলার মাটি &amp; বাংলার জল&nbsp;<b>পুণ্য</b> হোক।</p>
            বিস্তারিত পড়ুন: [সাহিত্যের ইচ্ছেঘুড়ি](https://sahityericcheghuri.com/poem/123) এবং https://example.com/test
            🎉🎊✨ ফুল ফোটে পাখি গায় ||
        """.trimIndent()

        val cleaned = ZenAudioReaderManager.cleanBengaliTextForTts(noisy)
        assertFalse(cleaned.contains("https://"))
        assertFalse(cleaned.contains("<p>"))
        assertFalse(cleaned.contains("<b>"))
        assertFalse(cleaned.contains("&amp;"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("═"))
        assertTrue(cleaned.contains("কবিতার শিরোনাম"))
        assertTrue(cleaned.contains("বাংলার মাটি এবং বাংলার জল পুণ্য হোক।"))
        assertTrue(cleaned.contains("সাহিত্যের ইচ্ছেঘুড়ি"))
        assertTrue(cleaned.contains(Normalizer.normalize("ফুল ফোটে পাখি গায়।", Normalizer.Form.NFC)))
        assertEquals(
            ZenAudioReaderManager.cleanBengaliTextForTts("ফুল ফোটে পাখি গায় ||"),
            ZenAudioReaderManager.cleanBengaliTextForTts("ফুল ফোটে পাখি গায় ।।")
        )
    }

    @Test
    fun `13 Google Speech Services engine selection prefers com_google_android_tts and falls back to system`() {
        assertEquals(
            ZenAudioReaderManager.GOOGLE_TTS_PACKAGE,
            ZenAudioReaderManager.resolvePreferredTtsEnginePackage(
                isGoogleTtsInstalled = true,
                googleSupportsBengali = true
            )
        )
        assertNull(
            ZenAudioReaderManager.resolvePreferredTtsEnginePackage(
                isGoogleTtsInstalled = true,
                googleSupportsBengali = false
            )
        )
        assertNull(
            ZenAudioReaderManager.resolvePreferredTtsEnginePackage(
                isGoogleTtsInstalled = false,
                googleSupportsBengali = true
            )
        )
    }

    @Test
    fun `14 recitation 0_9x speed option and previous next chunk navigation update live preview`() {
        val rates = ZenSpeechRate.entries.map { it.multiplier }
        assertEquals(listOf(0.8f, 0.9f, 1.0f, 1.2f), rates)
        assertEquals(ZenSpeechRate.RECITATION, ZenSpeechRate.fromMultiplier(0.9f))
        assertEquals("০.৯x আবৃত্তি", ZenSpeechRate.RECITATION.labelBn)

        val dispatcher = StandardTestDispatcher()
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = dispatcher,
            autoInitPlatformTts = false
        )
        manager.applyDiscoveredVoices(
            rawVoices = listOf(RawVoiceDescriptor("bn-bd-1", "bn", "BD")),
            isLanguageSupportedByEngine = true
        )

        val poem = Writing(
            id = "nav_poem",
            title = "প্রভাত",
            authorName = "কবি",
            category = "কবিতা",
            content = "প্রথম লাইন।\nদ্বিতীয় লাইন।\n\nতৃতীয় লাইন।",
            status = Writing.STATUS_APPROVED
        )

        assertTrue(manager.playOrResumeWriting(poem, null))
        assertEquals(4, manager.uiState.value.totalChunks)
        assertEquals(0, manager.uiState.value.currentChunkIndex)
        assertEquals("প্রভাত। লিখেছেন কবি।", manager.uiState.value.currentChunkText)

        assertTrue(manager.nextChunk())
        assertEquals(1, manager.uiState.value.currentChunkIndex)
        assertEquals("প্রথম লাইন।", manager.uiState.value.currentChunkText)

        assertTrue(manager.nextChunk())
        assertEquals(2, manager.uiState.value.currentChunkIndex)
        assertEquals("দ্বিতীয় লাইন।", manager.uiState.value.currentChunkText)

        assertTrue(manager.previousChunk())
        assertEquals(1, manager.uiState.value.currentChunkIndex)
        assertEquals("প্রথম লাইন।", manager.uiState.value.currentChunkText)

        manager.release()
    }

    @Test
    fun `15 Admin Global ON OFF azure_neural_tts_enabled and unconfigured cloud provider fallback`() {
        val dispatcher = StandardTestDispatcher()
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = dispatcher,
            autoInitPlatformTts = false
        )

        val admin = User(id = "admin_1", email = "admin@example.com", name = "Admin", role = User.ROLE_ADMIN)

        // Default is OFF (false)
        assertFalse(manager.uiState.value.azureNeuralTtsEnabled)
        assertEquals(
            ZenAudioReaderManager.PROVIDER_MODE_OFFLINE,
            ZenAudioReaderManager.resolveActiveTtsProviderMode(
                azureNeuralTtsEnabled = false,
                isSecureProviderConfigured = true
            )
        )

        // Admin turns ON, but no cloud proxy is configured -> must honestly stay OFFLINE
        val onRes = manager.setAzureNeuralTtsEnabled(admin, true)
        assertTrue(onRes.isSuccess)
        assertTrue(manager.uiState.value.azureNeuralTtsEnabled)
        assertFalse(manager.uiState.value.isAzureProviderConfigured)
        assertEquals(
            ZenAudioReaderManager.PROVIDER_MODE_OFFLINE,
            ZenAudioReaderManager.resolveActiveTtsProviderMode(
                azureNeuralTtsEnabled = true,
                isSecureProviderConfigured = false
            )
        )
        assertEquals("ফ্রি অফলাইন বাংলা কণ্ঠ", manager.uiState.value.activeTtsProviderLabelBn)

        // Only when BOTH Admin ON and secure proxy endpoint configured does it resolve to AZURE_NEURAL_TTS
        assertEquals(
            ZenAudioReaderManager.PROVIDER_MODE_AZURE_NEURAL,
            ZenAudioReaderManager.resolveActiveTtsProviderMode(
                azureNeuralTtsEnabled = true,
                isSecureProviderConfigured = ZenAudioReaderManager.isSecureAzureProviderConfigured("https://tts-proxy.example.org/synthesize")
            )
        )

        // Admin turns OFF -> immediately forces OFFLINE for everyone
        val offRes = manager.setAzureNeuralTtsEnabled(admin, false)
        assertTrue(offRes.isSuccess)
        assertFalse(manager.uiState.value.azureNeuralTtsEnabled)

        manager.release()
    }

    @Test
    fun `16 non-admin and anonymous users cannot modify azure_neural_tts_enabled`() {
        val dispatcher = StandardTestDispatcher()
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = dispatcher,
            autoInitPlatformTts = false
        )

        val normalUser = User(id = "u_1", email = "reader@example.com", name = "পাঠক", role = User.ROLE_USER)
        assertFalse(ZenAudioReaderManager.canModifyGlobalTtsSetting(null))
        assertFalse(ZenAudioReaderManager.canModifyGlobalTtsSetting(normalUser))

        val anonAttempt = manager.setAzureNeuralTtsEnabled(null, true)
        assertTrue(anonAttempt.isFailure)
        assertFalse(manager.uiState.value.azureNeuralTtsEnabled)

        val userAttempt = manager.setAzureNeuralTtsEnabled(normalUser, true)
        assertTrue(userAttempt.isFailure)
        assertFalse(manager.uiState.value.azureNeuralTtsEnabled)

        manager.release()
    }

    @Test
    fun `17 local TTS cache key determinism LRU pruning and corrupted 0-byte file recovery`() {
        val key1 = ZenAudioReaderManager.computeTtsCacheKey("বাংলার মুখ", "bn-bd-1", 0.9f, 0.98f)
        val key2 = ZenAudioReaderManager.computeTtsCacheKey("বাংলার মুখ", "bn-bd-1", 0.9f, 0.98f)
        val keyDiffRate = ZenAudioReaderManager.computeTtsCacheKey("বাংলার মুখ", "bn-bd-1", 1.0f, 0.98f)
        assertEquals(key1, key2)
        assertNotEquals(key1, keyDiffRate)

        // Create temporary directory to test corrupted file cleanup and LRU pruning
        val tempDir = Files.createTempDirectory("zen_tts_cache_test").toFile()
        try {
            val zeroByteFile = File(tempDir, "corrupted_zero.wav").apply { createNewFile() }
            assertFalse(ZenAudioReaderManager.isValidCachedAudioFile(zeroByteFile))
            assertFalse("Corrupted 0-byte file must be deleted automatically", zeroByteFile.exists())

            val valid1 = File(tempDir, "valid_1.wav").apply {
                writeBytes(ByteArray(200) { 1 })
                setLastModified(1_000L)
            }
            val valid2 = File(tempDir, "valid_2.wav").apply {
                writeBytes(ByteArray(200) { 2 })
                setLastModified(2_000L)
            }
            val valid3 = File(tempDir, "valid_3.wav").apply {
                writeBytes(ByteArray(200) { 3 })
                setLastModified(3_000L)
            }

            assertTrue(ZenAudioReaderManager.isValidCachedAudioFile(valid1))
            // Prune to max 2 files / 450 bytes -> oldest (valid1) must be evicted
            val removed = ZenAudioReaderManager.pruneTtsCacheDirectory(
                cacheDir = tempDir,
                maxBytes = 450L,
                maxFiles = 2
            )
            assertEquals(1, removed)
            assertFalse(valid1.exists())
            assertTrue(valid2.exists())
            assertTrue(valid3.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `18 ambient audio ducking during speech and smooth fade-out during final 5 seconds of timer`() {
        val baseVol = 0.20f
        // When TTS is paused/between stanzas and timer is not in fade window -> full base volume
        val normalVol = ZenAudioReaderManager.computeEffectiveAmbientVolume(
            baseVolume = baseVol,
            isTtsSpeakingChunk = false,
            timerRemainingSeconds = 30L,
            isTimerActive = true
        )
        assertEquals(0.20f, normalVol, 0.001f)

        // When TTS is actively speaking -> ducked to 55% of base volume
        val duckedVol = ZenAudioReaderManager.computeEffectiveAmbientVolume(
            baseVolume = baseVol,
            isTtsSpeakingChunk = true,
            timerRemainingSeconds = 30L,
            isTimerActive = true
        )
        assertEquals(0.11f, duckedVol, 0.001f)

        // When sleep timer is at 2 seconds left -> faded further down smoothly
        val fadingVol = ZenAudioReaderManager.computeEffectiveAmbientVolume(
            baseVolume = baseVol,
            isTtsSpeakingChunk = false,
            timerRemainingSeconds = 2L,
            isTimerActive = true
        )
        assertTrue(fadingVol < normalVol && fadingVol > 0f)
    }

    @Test
    fun `19 flute and piano MP3 assets exist in single Android assets location and match ASSET_LICENSE SHA-256`() {
        val root = resolveProjectRoot()
        val licenseText = File(root, "ASSET_LICENSE.md").readText()

        assertEquals("🪈 শান্ত বাঁশি", ZenAmbientSound.FLUTE.labelBn)
        assertEquals("audio/flute.mp3", ZenAmbientSound.FLUTE.assetPath)
        assertNull(ZenAmbientSound.FLUTE.rawResId)
        assertTrue(ZenAmbientSound.FLUTE.hasAudioSource)
        assertEquals(ZenAmbientSound.FLUTE, ZenAmbientSound.fromId("flute"))

        assertEquals("🎹 মৃদু পিয়ানো", ZenAmbientSound.PIANO.labelBn)
        assertEquals("audio/piano.mp3", ZenAmbientSound.PIANO.assetPath)
        assertNull(ZenAmbientSound.PIANO.rawResId)
        assertTrue(ZenAmbientSound.PIANO.hasAudioSource)
        assertEquals(ZenAmbientSound.PIANO, ZenAmbientSound.fromId("piano"))

        val fluteFile = File(root, "app/src/main/assets/audio/flute.mp3")
        val pianoFile = File(root, "app/src/main/assets/audio/piano.mp3")
        assertTrue("flute.mp3 must exist in app/src/main/assets/audio/", fluteFile.exists() && fluteFile.length() > 100_000L)
        assertTrue("piano.mp3 must exist in app/src/main/assets/audio/", pianoFile.exists() && pianoFile.length() > 100_000L)

        // Ensure no duplicate copies were created in root assets/audio/
        assertFalse("Duplicate root assets/audio/flute.mp3 must not exist", File(root, "assets/audio/flute.mp3").exists())
        assertFalse("Duplicate root assets/audio/piano.mp3 must not exist", File(root, "assets/audio/piano.mp3").exists())

        val sha256 = java.security.MessageDigest.getInstance("SHA-256")
        val fluteHash = sha256.digest(fluteFile.readBytes()).joinToString("") { "%02x".format(it) }
        sha256.reset()
        val pianoHash = sha256.digest(pianoFile.readBytes()).joinToString("") { "%02x".format(it) }

        assertNotEquals("Flute and Piano MP3 streams must be distinct compositions", fluteHash, pianoHash)
        assertTrue("ASSET_LICENSE.md must document flute.mp3 SHA-256", licenseText.contains(fluteHash))
        assertTrue("ASSET_LICENSE.md must document piano.mp3 SHA-256", licenseText.contains(pianoHash))
    }

    @Test
    fun `20 flute and piano playback looping track switching volume slider pause resume stop and release`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = testDispatcher,
            autoInitPlatformTts = false
        )
        manager.applyDiscoveredVoices(
            rawVoices = listOf(RawVoiceDescriptor("bn-bd-1", "bn", "BD")),
            isLanguageSupportedByEngine = true
        )

        val poem = Writing(
            id = "poem_ambient_test",
            title = "বনলতা সেন",
            authorName = "জীবনানন্দ দাশ",
            category = "কবিতা",
            content = "হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে;\nসিংহল সমুদ্র থেকে নিশীথের অন্ধকারে মালয় সাগরে।",
            status = Writing.STATUS_APPROVED
        )

        // Start TTS playback
        assertTrue(manager.playOrResumeWriting(poem, null))
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertFalse(manager.isAmbientAudioPlaying)

        // 1. Select Peaceful Flute (শান্ত বাঁশি) -> starts playing & looping alongside TTS
        manager.selectAmbientSound(ZenAmbientSound.FLUTE)
        assertEquals(ZenAmbientSound.FLUTE, manager.uiState.value.ambientSound)
        assertTrue(manager.isAmbientAudioPlaying)
        assertTrue(manager.isAmbientAudioLooping)
        assertEquals("flute", manager.activeAmbientTrackId)

        // 2. Switch from Flute to Soft Piano (মৃদু পিয়ানো) -> stops previous track & starts Piano
        val stopsBeforeSwitch = manager.ambientStopAndReleaseCount
        manager.selectAmbientSound(ZenAmbientSound.PIANO)
        assertEquals(ZenAmbientSound.PIANO, manager.uiState.value.ambientSound)
        assertTrue("Previous ambient track must be stopped & released on switch", manager.ambientStopAndReleaseCount > stopsBeforeSwitch)
        assertTrue(manager.isAmbientAudioPlaying)
        assertTrue(manager.isAmbientAudioLooping)
        assertEquals("piano", manager.activeAmbientTrackId)

        // 3. Switch to existing Rain sound -> stops Piano & starts Rain
        val stopsBeforeRain = manager.ambientStopAndReleaseCount
        manager.selectAmbientSound(ZenAmbientSound.RAIN)
        assertEquals(ZenAmbientSound.RAIN, manager.uiState.value.ambientSound)
        assertTrue(manager.ambientStopAndReleaseCount > stopsBeforeRain)
        assertTrue(manager.isAmbientAudioPlaying)
        assertEquals("rain", manager.activeAmbientTrackId)

        // 4. Switch back to Flute & adjust volume slider
        manager.selectAmbientSound(ZenAmbientSound.FLUTE)
        manager.setAmbientVolume(0.40f)
        assertEquals(0.40f, manager.uiState.value.ambientVolume, 0.001f)
        assertEquals(0.40f, manager.currentEffectiveAmbientVolume, 0.001f)

        // 5. Pause -> pauses both TTS and ambient track
        manager.pause()
        assertEquals(ZenPlaybackStatus.PAUSED, manager.uiState.value.playbackStatus)
        assertFalse(manager.isAmbientAudioPlaying)

        // 6. Resume -> resumes both TTS and Flute ambient track
        assertTrue(manager.playOrResumeWriting(poem, null))
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertTrue(manager.isAmbientAudioPlaying)
        assertEquals("flute", manager.activeAmbientTrackId)

        // 7. Stop -> stops and releases ambient track
        manager.stop()
        assertEquals(ZenPlaybackStatus.IDLE, manager.uiState.value.playbackStatus)
        assertFalse(manager.isAmbientAudioPlaying)
        assertEquals("off", manager.activeAmbientTrackId)

        // 8. Screen exit / release() cleans up safely
        manager.release()
        assertFalse(manager.isAmbientAudioPlaying)
    }

    @Test
    fun `21 missing or corrupted audio asset is handled safely with Bengali message without stopping TTS`() {
        val dispatcher = StandardTestDispatcher()
        val manager = ZenAudioReaderManager(
            context = null,
            prefs = null,
            mainDispatcher = dispatcher,
            autoInitPlatformTts = false,
            assetAvailabilityOverride = { path ->
                // Simulate missing/corrupted flute.mp3 while piano.mp3 is valid
                path != "audio/flute.mp3"
            }
        )
        manager.applyDiscoveredVoices(
            rawVoices = listOf(RawVoiceDescriptor("bn-bd-1", "bn", "BD")),
            isLanguageSupportedByEngine = true
        )

        val story = Writing(
            id = "story_safe_fallback",
            title = "ছুটি",
            authorName = "রবীন্দ্রনাথ ঠাকুর",
            category = "গল্প",
            content = "ফটিক চক্রবর্তী নদীর তীরে দাঁড়াইয়া ছিল।",
            status = Writing.STATUS_APPROVED
        )

        assertTrue(manager.playOrResumeWriting(story, null))
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)

        // Selecting missing flute.mp3 must NOT crash and must keep TTS PLAYING
        manager.selectAmbientSound(ZenAmbientSound.FLUTE)
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertFalse(manager.isAmbientAudioPlaying)
        assertEquals("off", manager.activeAmbientTrackId)
        assertTrue(
            "Friendly Bengali fallback message must be set",
            manager.uiState.value.statusMessageBn?.contains("লোড করা যায়নি, তবে সাহিত্য পাঠ স্বাভাবিকভাবে চলবে") == true
        )

        // Selecting valid piano.mp3 starts ambient playback normally
        manager.selectAmbientSound(ZenAmbientSound.PIANO)
        assertEquals(ZenPlaybackStatus.PLAYING, manager.uiState.value.playbackStatus)
        assertTrue(manager.isAmbientAudioPlaying)
        assertEquals("piano", manager.activeAmbientTrackId)

        manager.release()
    }
}
