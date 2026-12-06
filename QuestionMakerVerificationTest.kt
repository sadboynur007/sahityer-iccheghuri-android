package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PageDesignConfig
import com.example.data.model.PaperOrientation
import com.example.data.model.PaperPageSize
import com.example.data.model.QuestionBankSortOption
import com.example.data.model.QuestionDifficulty
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionPaperMode
import com.example.data.model.User
import com.example.data.model.WrittenQuestionSubtype
import com.example.data.repository.QuestionMakerManager
import com.example.service.QuestionPaperPdfGenerator
import com.example.ui.theme.BengaliFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuestionMakerVerificationTest {

    private lateinit var context: Context
    private lateinit var manager: QuestionMakerManager
    private lateinit var pdfGenerator: QuestionPaperPdfGenerator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "question_maker_store").deleteRecursively()
        val prefs = context.getSharedPreferences("test_qm_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        manager = QuestionMakerManager(context, prefs) { false }
        pdfGenerator = QuestionPaperPdfGenerator(context)
    }

    @Test
    fun test01_allUserRolesHaveFullAccess() {
        val guestUser: User? = null
        val normalUser = User(id = "u_normal_1", email = "user@test.com", name = "সাধারণ পাঠক", role = User.ROLE_USER)
        val writerUser = User(id = "u_writer_1", email = "writer@test.com", name = "লেখক", role = User.ROLE_WRITER)
        val adminUser = User(id = "u_admin_1", email = "admin@test.com", name = "অ্যাডমিন", role = User.ROLE_ADMIN)
        val superAdminUser = User(
            id = "u_super_1",
            email = "baborhossain225@gmail.com",
            name = "সুপার অ্যাডমিন",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true
        )

        assertTrue(manager.canAccessQuestionMaker(guestUser))
        assertTrue(manager.canAccessQuestionMaker(normalUser))
        assertTrue(manager.canAccessQuestionMaker(writerUser))
        assertTrue(manager.canAccessQuestionMaker(adminUser))
        assertTrue(manager.canAccessQuestionMaker(superAdminUser))
    }

    @Test
    fun test02_strictOwnerDataIsolation_betweenNormalUsersAndAdmins() {
        val userA = User(id = "teacher_uid_101", email = "teacherA@school.edu", name = "শিক্ষক ক", role = User.ROLE_USER)
        val userB = User(id = "student_uid_202", email = "studentB@school.edu", name = "শিক্ষার্থী খ", role = User.ROLE_USER)
        val adminUser = User(id = "admin_uid_999", email = "admin@school.edu", name = "প্রশাসক", role = User.ROLE_ADMIN, isSuperAdmin = true)

        // 1. User A logs in and creates private Question Bank item, Draft, and Saved Paper
        manager.onActiveUserChanged(userA)
        val savedQ = manager.saveQuestionToBank(
            QuestionItem(
                isMcq = true,
                questionText = "রবীন্দ্রনাথ ঠাকুর কত সালে নোবেল পুরস্কার পান?",
                options = listOf("১৯১০", "১৯১৩", "১৯১৫", "১৯১৯"),
                correctAnswer = "B",
                marks = 1.0,
                subject = "বাংলা সাহিত্য"
            )
        )
        manager.addOrUpdateQuestionInWorkingPaper(savedQ)
        val savedPaperA = manager.saveWorkingPaperAsFinal()

        assertEquals(1, manager.personalQuestionBank.value.size)
        assertEquals(1, manager.savedQuestionPapers.value.size)
        assertEquals("teacher_uid_101", savedPaperA.ownerUid)

        // 2. Switch to User B: User B must see 0 of User A's private bank or papers, and cannot delete User A's data
        manager.onActiveUserChanged(userB)
        assertEquals(0, manager.personalQuestionBank.value.size)
        assertEquals(0, manager.savedQuestionPapers.value.size)
        assertEquals(0, manager.draftQuestionPapers.value.size)
        assertFalse(manager.deleteQuestionFromBank(savedQ.id))
        assertFalse(manager.deleteQuestionPaper(savedPaperA.id, fromDrafts = false))

        // 3. Switch to Super Admin: Super Admin's personal studio is also isolated from User A's private data
        manager.onActiveUserChanged(adminUser)
        assertEquals(0, manager.personalQuestionBank.value.size)
        assertEquals(0, manager.savedQuestionPapers.value.size)
        assertFalse(manager.deleteQuestionFromBank(savedQ.id))

        // 4. Switch back to User A: User A's private data is 100% intact
        manager.onActiveUserChanged(userA)
        assertEquals(1, manager.personalQuestionBank.value.size)
        assertEquals(1, manager.savedQuestionPapers.value.size)
        assertEquals("রবীন্দ্রনাথ ঠাকুর কত সালে নোবেল পুরস্কার পান?", manager.personalQuestionBank.value.first().questionText)
    }

    @Test
    fun test03_guestModeLocalCreation_andSafeConfirmedImportToLoggedInAccount() {
        // 1. Guest creates a question and a draft paper
        manager.onActiveUserChanged(null)
        assertEquals(QuestionItem.GUEST_OWNER_KEY, manager.activeOwnerUid.value)

        manager.saveQuestionToBank(
            QuestionItem(
                isMcq = true,
                questionText = "বিদ্রোহী কবিতাটি কার লেখা?",
                options = listOf("কাজী নজরুল ইসলাম", "জীবনানন্দ দাশ", "সুকান্ত ভট্টাচার্য", "জসীমউদ্দীন"),
                correctAnswer = "A",
                marks = 1.0
            )
        )
        manager.saveWorkingPaperAsDraft()
        assertEquals(1, manager.personalQuestionBank.value.size)
        assertEquals(1, manager.draftQuestionPapers.value.size)

        // 2. User logs in: Guest data is NOT auto-merged without confirmation, but flagged as importable
        val loggedInUser = User(id = "user_after_guest_55", email = "u55@test.com", name = "নতুন ইউজার")
        manager.onActiveUserChanged(loggedInUser)
        assertEquals(0, manager.personalQuestionBank.value.size)
        assertTrue(manager.hasGuestDataAvailableForImport())
        assertTrue(manager.dashboardStats.value.hasImportableGuestData)

        // 3. User confirms import
        val importedCount = manager.importGuestDataIntoActiveAccount(clearGuestAfterImport = true)
        assertEquals(2, importedCount) // 1 bank question + 1 draft paper
        assertEquals(1, manager.personalQuestionBank.value.size)
        assertEquals(1, manager.draftQuestionPapers.value.size)
        assertEquals("user_after_guest_55", manager.personalQuestionBank.value.first().ownerUid)
        assertFalse(manager.hasGuestDataAvailableForImport())
    }

    @Test
    fun test04_all10WrittenSubtypes_andMcqSearchFilterSort() {
        val user = User(id = "u_educator_1", email = "edu@test.com", name = "শিক্ষক")
        manager.onActiveUserChanged(user)

        // Verify all 10 Written Question Subtypes can be created and persisted
        assertEquals(10, WrittenQuestionSubtype.entries.size)
        WrittenQuestionSubtype.entries.forEachIndexed { idx, subtype ->
            manager.saveQuestionToBank(
                QuestionItem(
                    isMcq = false,
                    writtenSubtype = subtype,
                    questionText = "লিখিত প্রশ্ন নং ${idx + 1} - ${subtype.labelBn}",
                    marks = (idx + 2).toDouble(),
                    className = "দশম শ্রেণি",
                    subject = if (idx % 2 == 0) "বাংলা ১ম পত্র" else "বাংলা ২য় পত্র",
                    chapter = "অধ্যায় ${idx + 1}",
                    difficulty = if (idx < 3) QuestionDifficulty.EASY else QuestionDifficulty.HARD,
                    modelAnswer = "নমুনা উত্তর ${idx + 1}"
                )
            )
        }

        // Add 2 MCQ questions
        manager.saveQuestionToBank(
            QuestionItem(
                isMcq = true,
                questionText = "পদ্মা নদীর মাঝি উপন্যাসের লেখক কে?",
                options = listOf("মানিক বন্দ্যোপাধ্যায়", "তারাশঙ্কর", "বিভূতিভূষণ", "শরৎচন্দ্র"),
                correctAnswer = "A",
                marks = 1.0,
                subject = "বাংলা ১ম পত্র",
                difficulty = QuestionDifficulty.MEDIUM
            )
        )

        assertEquals(11, manager.personalQuestionBank.value.size)

        // Filter by MCQ only
        val mcqOnly = manager.filterAndSortQuestionBank(typeFilter = "MCQ")
        assertEquals(1, mcqOnly.size)

        // Filter by Written + EASY difficulty
        val easyWritten = manager.filterAndSortQuestionBank(
            typeFilter = "WRITTEN",
            difficultyFilter = QuestionDifficulty.EASY
        )
        assertEquals(3, easyWritten.size)

        // Search query
        val searchResult = manager.filterAndSortQuestionBank(searchQuery = "পদ্মা নদীর মাঝি")
        assertEquals(1, searchResult.size)

        // Sort by Marks High to Low
        val sortedDesc = manager.filterAndSortQuestionBank(sortOption = QuestionBankSortOption.MARKS_HIGH_TO_LOW)
        assertTrue(sortedDesc.first().marks >= sortedDesc.last().marks)
    }

    @Test
    fun test05_questionBankSnapshotImmutability_editingOrDeletingBankItemNeverCorruptsSavedPapers() {
        val user = User(id = "u_snapshot_1", email = "snap@test.com", name = "শিক্ষক")
        manager.onActiveUserChanged(user)

        val originalBankQ = manager.saveQuestionToBank(
            QuestionItem(
                isMcq = true,
                questionText = "মূল প্রশ্ন: গীতাঞ্জলি কাব্যের রচয়িতা কে?",
                options = listOf("রবীন্দ্রনাথ ঠাকুর", "নজরুল", "মাইকেল", "জসীমউদ্দীন"),
                correctAnswer = "A",
                marks = 2.0
            )
        )

        // Import from bank into Working Paper and save Final Paper
        val imported = manager.bulkImportFromBankToWorkingPaper(listOf(originalBankQ.id))
        assertEquals(1, imported)
        val savedPaper = manager.saveWorkingPaperAsFinal()
        assertEquals(1, savedPaper.totalQuestionsCount())
        assertEquals("মূল প্রশ্ন: গীতাঞ্জলি কাব্যের রচয়িতা কে?", savedPaper.allQuestions().first().questionText)

        // Now modify the question in the Question Bank AND then delete it from the Question Bank
        manager.saveQuestionToBank(originalBankQ.copy(questionText = "পরিবর্তিত প্রশ্ন?", marks = 10.0))
        manager.deleteQuestionFromBank(originalBankQ.id)
        assertEquals(0, manager.personalQuestionBank.value.size)

        // Verify the previously saved Question Paper still has the exact original question & marks
        val reloadedPaper = manager.savedQuestionPapers.value.first { it.id == savedPaper.id }
        assertEquals(1, reloadedPaper.totalQuestionsCount())
        assertEquals("মূল প্রশ্ন: গীতাঞ্জলি কাব্যের রচয়িতা কে?", reloadedPaper.allQuestions().first().questionText)
        assertEquals(2.0, reloadedPaper.allQuestions().first().marks, 0.001)
    }

    @Test
    fun test06_undoRedoStack_andMarksMismatchValidation() {
        manager.startNewWorkingPaper(QuestionPaperMode.MIXED)
        manager.updateExamHeaderInfo(
            ExamHeaderInfo(
                institutionName = "ঢাকা কলেজিয়েট স্কুল",
                examTitle = "বার্ষিক পরীক্ষা",
                fullMarks = 20.0
            )
        )

        manager.addOrUpdateQuestionInWorkingPaper(
            QuestionItem(isMcq = false, questionText = "প্রশ্ন ১", marks = 10.0)
        )

        // Full marks is 20, current sum is 10 -> should report mismatch (-10)
        val mismatchValidation = manager.workingPaper.value.validateMarks()
        assertFalse(mismatchValidation.isMatched)
        assertEquals(-10.0, mismatchValidation.difference, 0.001)

        // Add second 10-mark question -> now sum is 20 -> matched!
        manager.addOrUpdateQuestionInWorkingPaper(
            QuestionItem(isMcq = false, questionText = "প্রশ্ন ২", marks = 10.0)
        )
        val matchedValidation = manager.workingPaper.value.validateMarks()
        assertTrue(matchedValidation.isMatched)
        assertEquals(20.0, matchedValidation.calculatedTotalMarks, 0.001)

        // Test Undo & Redo
        assertTrue(manager.canUndo.value)
        assertTrue(manager.undoWorkingPaperEdit())
        assertEquals(1, manager.workingPaper.value.totalQuestionsCount())
        assertTrue(manager.canRedo.value)
        assertTrue(manager.redoWorkingPaperEdit())
        assertEquals(2, manager.workingPaper.value.totalQuestionsCount())
    }

    @Test
    fun test07_offlinePdfGeneration_all5BengaliFonts_allPageSizes_andAnswerKeySeparation() {
        val user = User(id = "u_pdf_tester", email = "pdf@test.com", name = "পিডিএফ পরীক্ষক")
        manager.onActiveUserChanged(user)
        manager.startNewWorkingPaper(QuestionPaperMode.MIXED)

        manager.addOrUpdateQuestionInWorkingPaper(
            QuestionItem(
                isMcq = true,
                questionText = "বাংলা সাহিত্যে সনেট বা চতুর্দশপদী কবিতার প্রবর্তক কে? (যুক্তাক্ষর পরীক্ষা: ক্ষ, জ্ঞ, ন্ত্র, শ্চ)",
                options = listOf("মাইকেল মধুসূদন দত্ত", "রবীন্দ্রনাথ ঠাকুর", "কাজী নজরুল ইসলাম", "ফররুখ আহমদ"),
                correctAnswer = "A",
                marks = 1.0,
                explanation = "মাইকেল মধুসূদন দত্ত ১৮৬৫ সালে চতুর্দশপদী কবিতাবলী রচনা করেন।"
            )
        )
        manager.addOrUpdateQuestionInWorkingPaper(
            QuestionItem(
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.CREATIVE,
                stimulusText = "সাহিত্যের ইচ্ছেঘুড়ি বাংলা ভাষা ও সাহিত্যের এক অনন্য ডিজিটাল ভাণ্ডার।",
                questionText = "ক) সনেট কী? খ) বাংলা কাব্যে অমিত্রাক্ষর ছন্দের গুরুত্ব ব্যাখ্যা করো।",
                marks = 10.0,
                answerSpaceLines = 5,
                modelAnswer = "সনেট হলো ১৪ চরণের বিশেষ ছন্দরীতির কবিতা।"
            )
        )

        // Test all 5 bundled Bengali fonts + A4, A5, Legal in Portrait & Landscape
        val testConfigs = listOf(
            Triple(BengaliFont.NOTO_SERIF.id, PaperPageSize.A4, PaperOrientation.PORTRAIT),
            Triple(BengaliFont.HIND_SILIGURI.id, PaperPageSize.A5, PaperOrientation.PORTRAIT),
            Triple(BengaliFont.NOTO_SANS.id, PaperPageSize.LEGAL, PaperOrientation.LANDSCAPE),
            Triple(BengaliFont.TIRO_BANGLA.id, PaperPageSize.A4, PaperOrientation.LANDSCAPE),
            Triple(BengaliFont.ANEK_BANGLA.id, PaperPageSize.A4, PaperOrientation.PORTRAIT)
        )

        for ((fontId, pageSize, orientation) in testConfigs) {
            manager.updatePageDesign(
                PageDesignConfig(
                    pageSize = pageSize,
                    orientation = orientation,
                    fontId = fontId,
                    showPageNumbers = true,
                    showPageBorder = true,
                    watermarkText = "সাহিত্যের ইচ্ছেঘুড়ি"
                )
            )
            val doc = manager.workingPaper.value

            val qPdf = pdfGenerator.generatePdfDocumentFile(doc, includeAnswerKey = false)
            val ansPdf = pdfGenerator.generatePdfDocumentFile(doc, includeAnswerKey = true)

            assertTrue(qPdf.pdfFile.exists() && qPdf.fileSizeBytes > 500L)
            assertTrue(ansPdf.pdfFile.exists() && ansPdf.fileSizeBytes > 500L)
            assertFalse(qPdf.isAnswerKey)
            assertTrue(ansPdf.isAnswerKey)

            // Verify valid %PDF- header bytes
            val headerStr = qPdf.pdfFile.inputStream().use { input ->
                val buf = ByteArray(5)
                input.read(buf)
                String(buf, Charsets.US_ASCII)
            }
            assertEquals("%PDF-", headerStr)
        }

        // Verify public shared paper strips Answer Key fields
        val savedPaper = manager.saveWorkingPaperAsFinal()
        val sharedRedacted = manager.shareQuestionPaperPublicly(savedPaper.id)
        assertNotNull(sharedRedacted)
        sharedRedacted!!.allQuestions().forEach { q ->
            assertEquals("", q.correctAnswer)
            assertEquals("", q.explanation)
            assertEquals("", q.modelAnswer)
        }
        // While owner's saved paper still retains the full Answer Key
        val ownerPaper = manager.savedQuestionPapers.value.first { it.id == savedPaper.id }
        assertNotEquals("", ownerPaper.allQuestions().first().correctAnswer)
    }

    @Test
    fun test08_firestoreSecurityRulesVerification_strictOwnerOnlyAndZeroExistingRuleDeletion() {
        val rulesFile = File("../firestore.rules").let { if (it.exists()) it else File("firestore.rules") }
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val rulesText = rulesFile.readText(Charsets.UTF_8)

        // Verify all 4 new Question Maker collections exist in rules
        assertTrue(rulesText.contains("match /question_bank/{questionId}"))
        assertTrue(rulesText.contains("match /question_papers/{paperId}"))
        assertTrue(rulesText.contains("match /question_paper_drafts/{draftId}"))
        assertTrue(rulesText.contains("match /shared_question_papers/{sharedId}"))

        // Verify strict owner function and immutability check
        assertTrue(rulesText.contains("function isQuestionMakerDocOwner(data)"))
        assertTrue(rulesText.contains("data.ownerUid == request.auth.uid"))
        assertTrue(rulesText.contains("function isQuestionMakerOwnerImmutable()"))
        assertTrue(rulesText.contains("!request.resource.data.keys().hasAny(['answerKeyJson', 'privateNotes'])"))

        // Verify existing critical collections remain untouched
        assertTrue(rulesText.contains("match /writings/{writingId}"))
        assertTrue(rulesText.contains("match /ebooks/{ebookId}"))
        assertTrue(rulesText.contains("match /users/{userId}/private_diary/{entryId}"))
        assertTrue(rulesText.contains("match /literary_competitions/{compId}"))
    }
}
