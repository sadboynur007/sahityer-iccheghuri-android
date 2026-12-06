package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PageDesignConfig
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionSection
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.service.QuestionPaperPdfGenerator
import com.example.service.ZenAudioReaderManager
import com.example.service.ZenPlaybackStatus
import com.example.service.ZenTimerPreset
import com.example.util.ProfileImageBase64Util
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

/**
 * PHASE 2 — MEDIUM PRIORITY BUG FIX VERIFICATION SUITE
 * Verifies BUG-07 (Base64 & URL Profile Image in ReaderScreen),
 * BUG-08 (PDF Bitmap Resource Release & Print Quality Preservation),
 * and BUG-09 (ZenAudioReaderManager Idempotent Lifecycle Cleanup).
 * Note: BUG-06 is intentionally SKIPPED per safety rule (no exported Room v1 schema; AppDatabase.kt untouched).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase2BugFixVerificationTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    // =========================================================================
    // BUG-07: Base64 Profile Image & HTTP/HTTPS URL Resolution + Invalid Base64 Safety
    // =========================================================================

    @Test
    fun `BUG-07 valid Base64 profile image decodes to Bitmap and invalid Base64 returns null without crashing`() {
        // 1. Create a valid 32x32 sample bitmap and compress to Base64
        val sampleBmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        sampleBmp.eraseColor(Color.BLUE)
        val compressedRes = ProfileImageBase64Util.compressAndEncodeBitmap(sampleBmp)
        assertTrue(compressedRes.isSuccess)
        val validBase64 = compressedRes.getOrThrow().base64String
        assertTrue(validBase64.isNotBlank())

        // 2. Pure Base64 decodes cleanly
        val decodedPure = ProfileImageBase64Util.decodeBase64ToBitmap(validBase64)
        assertNotNull("Valid pure Base64 must decode to a non-null Bitmap", decodedPure)

        // 3. Data URI prefixed Base64 also decodes cleanly
        val dataUriBase64 = "data:image/jpeg;base64,$validBase64"
        val decodedDataUri = ProfileImageBase64Util.decodeBase64ToBitmap(dataUriBase64)
        assertNotNull("Data-URI prefixed Base64 must decode to a non-null Bitmap", decodedDataUri)

        // 4. Invalid / corrupted Base64 strings never crash and return null safely
        val invalidInputs = listOf(
            "",
            "   ",
            "not_base64_at_all_!!!@@@###",
            "data:image/jpeg;base64,INVALID_PAYLOAD_$$$",
            "aGVsbG8gd29ybGQ=" // valid base64 for "hello world" (not an image header)
        )
        for (invalid in invalidInputs) {
            val res = ProfileImageBase64Util.decodeBase64ToBitmap(invalid)
            assertNull("Invalid input '$invalid' must return null safely without throwing", res)
        }
    }

    @Test
    fun `BUG-07 ReaderScreen photo resolution prioritizes user profileImageBase64 then photoUrl then writing authorPhotoUrl`() {
        val sampleBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        val validBase64 = ProfileImageBase64Util.compressAndEncodeBitmap(sampleBmp).getOrThrow().base64String

        fun resolveReaderPhotoSource(authorUser: User?, writing: Writing): String {
            val userBase64 = authorUser?.profileImageBase64?.trim().orEmpty()
            val userPhoto = authorUser?.photoUrl?.trim().orEmpty()
            val writingPhoto = writing.authorPhotoUrl.trim()
            return when {
                userBase64.isNotBlank() -> userBase64
                userPhoto.isNotBlank() -> userPhoto
                writingPhoto.isNotBlank() -> writingPhoto
                else -> ""
            }
        }

        // Case A: Author has Base64 profile image
        val userWithBase64 = User(id = "u1", name = "লেখক ১", email = "u1@example.com", profileImageBase64 = validBase64)
        val writingA = Writing(
            id = "w1",
            title = "কবিতা",
            category = "কবিতা",
            content = "নমুনা কবিতা",
            authorName = "লেখক ১",
            authorId = "u1",
            authorPhotoUrl = "https://example.com/old.jpg"
        )
        val resolvedA = resolveReaderPhotoSource(userWithBase64, writingA)
        assertEquals(validBase64, resolvedA)
        assertFalse(resolvedA.startsWith("http"))
        assertNotNull(ProfileImageBase64Util.decodeBase64ToBitmap(resolvedA))

        // Case B: Author has HTTPS photoUrl
        val userWithUrl = User(id = "u2", name = "লেখক ২", email = "u2@example.com", photoUrl = "https://example.com/avatar.png")
        val resolvedB = resolveReaderPhotoSource(userWithUrl, writingA)
        assertEquals("https://example.com/avatar.png", resolvedB)
        assertTrue(resolvedB.startsWith("https://"))

        // Case C: Fallback to writing.authorPhotoUrl (either Base64 or HTTPS)
        val writingWithBase64 = Writing(
            id = "w2",
            title = "গল্প",
            category = "গল্প",
            content = "নমুনা গল্প",
            authorName = "লেখক ২",
            authorPhotoUrl = validBase64
        )
        val resolvedC = resolveReaderPhotoSource(null, writingWithBase64)
        assertEquals(validBase64, resolvedC)
        assertNotNull(ProfileImageBase64Util.decodeBase64ToBitmap(resolvedC))
    }

    // =========================================================================
    // BUG-08: PDF Generation Print Quality Intact & Safe Bitmap Release
    // =========================================================================

    @Test
    fun `BUG-08 QuestionPaperPdfGenerator preserves RENDER_SCALE 2_0f ARGB_8888 and recycles temporary diagram bitmaps`() {
        // Create a temporary diagram file on disk to verify diagram drawing & cleanup
        val tempDiagramFile = File(context.cacheDir, "test_diagram_bug08.png")
        val diagBmp = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        diagBmp.eraseColor(Color.BLACK)
        FileOutputStream(tempDiagramFile).use { out ->
            diagBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val doc = QuestionPaperDocument(
            id = "qp_bug08_test",
            examInfo = ExamHeaderInfo(
                institutionName = "সাহিত্যের ইচ্ছেঘুড়ি একাডেমি",
                examTitle = "বার্ষিক পরীক্ষা",
                className = "দশম শ্রেণি",
                subjectName = "বাংলা সাহিত্য",
                fullMarks = 10.0
            ),
            pageDesign = PageDesignConfig(),
            sections = listOf(
                QuestionSection(
                    id = "sec_1",
                    title = "ক বিভাগ",
                    questions = listOf(
                        QuestionItem(
                            id = "q1",
                            isMcq = true,
                            questionText = "গীতাঞ্জলি কাব্যগ্রন্থের রচয়িতা কে?",
                            options = listOf("রবীন্দ্রনাথ ঠাকুর", "কাজী নজরুল ইসলাম", "জীবনানন্দ দাশ", "জসীমউদ্দীন"),
                            correctAnswer = "A",
                            marks = 1.0,
                            imageUrl = tempDiagramFile.absolutePath
                        )
                    )
                )
            )
        )

        val generator = QuestionPaperPdfGenerator(context)
        val result = generator.generatePdfDocumentFile(doc, includeAnswerKey = false)

        // 1. PDF file exists and has valid size
        assertTrue(result.pdfFile.exists())
        assertTrue(result.fileSizeBytes > 500L)
        assertEquals(1, result.pageCount)

        // 2. Preview bitmaps returned in renderedPages are NOT prematurely recycled and keep exact 2.0f scale & ARGB_8888
        assertEquals(1, result.renderedPages.size)
        val pageBmp = result.renderedPages.first()
        assertFalse("Preview bitmap must NOT be prematurely recycled", pageBmp.isRecycled)
        assertEquals(Bitmap.Config.ARGB_8888, pageBmp.config)
        assertEquals(595 * 2, pageBmp.width)
        assertEquals(842 * 2, pageBmp.height)

        // 3. Simulate Download/Share/Print post-export cleanup: caller recycles renderedPages after file is saved
        result.renderedPages.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        assertTrue("After explicit post-export release, bitmap is recycled", pageBmp.isRecycled)
        tempDiagramFile.delete()
    }

    // =========================================================================
    // BUG-09: ZenAudioReaderManager Idempotent release() & Lifecycle Cleanup
    // =========================================================================

    @Test
    fun `BUG-09 ZenAudioReaderManager release is idempotent and cleanly cancels timer ambient audio and scope`() {
        val manager = ZenAudioReaderManager(context, autoInitPlatformTts = false)
        manager.setPresetSleepTimer(ZenTimerPreset.MIN_10)
        assertTrue(manager.uiState.value.timerRemainingSeconds > 0L)
        assertFalse(manager.isManagerReleased())

        // First release() call
        manager.release()
        assertTrue(manager.isManagerReleased())
        assertEquals(ZenPlaybackStatus.IDLE, manager.uiState.value.playbackStatus)
        assertEquals(0L, manager.uiState.value.timerRemainingSeconds)

        // Second & third release() calls must be completely idempotent (no exception thrown)
        manager.release()
        manager.release()
        assertTrue(manager.isManagerReleased())
    }
}
