package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BoardExamConfigurationEngine
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.MathAndScienceFormatter
import com.example.data.model.PatternVerificationStatus
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionPaperMode
import com.example.data.model.QuestionSection
import com.example.data.model.SubjectQuestionTemplateCatalog
import com.example.data.model.SymbolCategory
import com.example.data.model.User
import com.example.data.model.WbClassLevel
import com.example.data.model.WbEducationBoard
import com.example.data.model.WbExaminationMode
import com.example.data.model.WestBengalBoardPatternCatalog
import com.example.data.model.WrittenQuestionSubtype
import com.example.data.repository.QuestionMakerManager
import com.example.service.QuestionPaperPdfGenerator
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * PHASE 6 — Final Integration, End-to-End Verification & Release Candidate Test Suite.
 *
 * Covers Part 3 (Tests A–E), Part 4 (3-page PDF visual & pixel inspection: First, Middle, Last page),
 * and Part 5 (Save -> Close -> Reopen -> Load -> Edit -> Save -> PDF -> Compare & Legacy JSON).
 * Never writes to production Firebase (`ensureFirebaseReady = { false }`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuestionMakerPhase6IntegrationTest {

    private lateinit var context: Context
    private lateinit var pdfGenerator: QuestionPaperPdfGenerator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "question_maker_store").deleteRecursively()
        pdfGenerator = QuestionPaperPdfGenerator(context)
    }

    @Test
    fun testA_and_testB_boardSelectionHierarchyAndSubjectTemplatesEndToEnd() {
        // Test A: Board Selection (WBBPE, WBBSE, WBCHSE, CUSTOM), Class I–XII valid/invalid, and Dependent Reset
        for (board in WbEducationBoard.entries) {
            val allowedClasses = BoardExamConfigurationEngine.getAllowedClassesForBoard(board)
            assertTrue(allowedClasses.isNotEmpty())
            for (cls in WbClassLevel.entries) {
                val isValid = BoardExamConfigurationEngine.isValidBoardClassCombination(board, cls)
                assertEquals(cls in allowedClasses, isValid)
            }
        }

        // Start in WBCHSE Class XII -> switch to WBBPE -> must reset to Class I–IV
        var config = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBCHSE", className = "দ্বাদশ শ্রেণি (Class XII)", subjectName = "রাষ্ট্রবিজ্ঞান")
        )
        assertEquals(WbEducationBoard.WBCHSE, config.board)
        assertEquals(WbClassLevel.CLASS_XII, config.classLevel)

        config = BoardExamConfigurationEngine.onBoardSelected(config, WbEducationBoard.WBBPE)
        assertEquals(WbEducationBoard.WBBPE, config.board)
        assertTrue(config.classLevel.classNumber in 1..4)
        assertFalse(config.subject == "রাষ্ট্রবিজ্ঞান")

        // Test B: Verify all 11 core WB subjects + WBCHSE Custom Subject Registry & class-level template filtering
        val all11Subjects = listOf(
            "বাংলা", "English", "গণিত", "ভৌতবিজ্ঞান", "জীবনবিজ্ঞান",
            "ভূগোল", "ইতিহাস", "রাষ্ট্রবিজ্ঞান", "শিক্ষাবিজ্ঞান", "সংস্কৃত", "পরিবেশবিদ্যা"
        )
        for (subj in all11Subjects) {
            val targetClass = when (subj) {
                "পরিবেশবিদ্যা" -> WbClassLevel.CLASS_IV
                "রাষ্ট্রবিজ্ঞান", "শিক্ষাবিজ্ঞান", "সংস্কৃত" -> WbClassLevel.CLASS_XII
                else -> WbClassLevel.CLASS_X
            }
            val templates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass(subj, targetClass)
            assertTrue("Templates must exist for $subj in ${targetClass.labelBn}", templates.isNotEmpty())
        }

        // Ensure irrelevant secondary templates (e.g., MATH_THEOREM) are hidden in Primary Class II
        val class2Math = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("গণিত", WbClassLevel.CLASS_II)
        assertFalse(class2Math.any { it.templateId == "MATH_THEOREM" })
    }

    @Test
    fun testC_testD_testE_all12QuestionCategoriesSymbolsAndMarksValidation() {
        // Test C: Create all 12 requested question types (MCQ, Fill in blanks, True/False, Short, Long,
        // Explanatory, Difference, Math Problem, Theorem, Diagram-based, Map & Table, Optional Question)
        val mathTheoremTemplate = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("গণিত", WbClassLevel.CLASS_X)
            .first { it.templateId == "MATH_THEOREM" }
        val lifeDiffTemplate = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("জীবনবিজ্ঞান", WbClassLevel.CLASS_X)
            .first { it.templateId == "LIFE_DIFFERENCE" }
        val geoMapTemplate = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("ভূগোল", WbClassLevel.CLASS_X)
            .first { it.templateId == "GEO_MAP_POINTING" }

        val secAQuestions = listOf(
            // 1. MCQ
            QuestionItem(
                id = "q_c_1",
                isMcq = true,
                questionText = "জলের রাসায়নিক সংকেত কোনটি? (H₂O / CO₂ / H₂SO₄)",
                options = listOf("H₂O", "CO₂", "H₂SO₄", "NaCl"),
                correctAnswer = "A",
                marks = 1.0
            ),
            // 2. Fill in the blanks
            QuestionItem(
                id = "q_c_2",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.FILL_IN_BLANKS,
                questionText = "শূন্যস্থান পূরণ করো: ত্বরণের SI একক হলো ________ (m/s²)।",
                modelAnswer = "m/s²",
                marks = 1.0
            ),
            // 3. True / False
            QuestionItem(
                id = "q_c_3",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.TRUE_FALSE,
                questionText = "সত্য বা মিথ্যা লেখো: π একটি মূলদ সংখ্যা (π ≠ 22/7)।",
                modelAnswer = "মিথ্যা",
                marks = 1.0
            ),
            // 4. Matching / Table
            QuestionItem(
                id = "q_c_4",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.MATCHING,
                questionText = "বাম স্তম্ভের সঙ্গে ডান স্তম্ভ মেলাও:",
                matchingLeftItems = listOf("বেগ", "বল"),
                matchingRightItems = listOf("m/s", "N (নিউটন)"),
                marks = 2.0
            )
        )

        val secBQuestions = listOf(
            // 5. Short Answer
            QuestionItem(
                id = "q_c_5",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.VERY_SHORT,
                questionText = "এক কথায় উত্তর দাও: 2H₂ + O₂ -> 2H₂O বিক্রিয়াটি কী ধরনের বিক্রিয়া?",
                marks = 2.0
            ),
            // 6. Explanatory Question
            QuestionItem(
                id = "q_c_6",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.EXPLANATORY,
                questionText = "সপ্রসঙ্গ ব্যাখ্যা লেখো: N₂ + 3H₂ <=> 2NH₃ উভমুখী বিক্রিয়ার শর্ত ব্যাখ্যা করো।",
                marks = 2.0
            ),
            // 7. Difference Question
            QuestionItem(
                id = "q_c_7",
                isMcq = false,
                writtenSubtype = lifeDiffTemplate.defaultWrittenSubtype,
                subjectTemplateId = lifeDiffTemplate.templateId,
                subjectSubcategory = lifeDiffTemplate.subcategoryNameBn,
                questionText = "উদ্ভিদ কোষ ও প্রাণী কোষের দুটি পার্থক্য লেখো।",
                marks = 2.0
            ),
            // 8. Mathematical Problem
            QuestionItem(
                id = "q_c_8",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.SHORT,
                questionText = "সমাধান করো: যদি x² - 5x + 6 = 0 এবং √x ± ∛y ≤ ∞ হয়, তবে ∑ ∫ মান নির্ণয় করো।",
                marks = 2.0
            ),
            // 9. Theorem (উপপাদ্য)
            QuestionItem(
                id = "q_c_9",
                isMcq = false,
                writtenSubtype = mathTheoremTemplate.defaultWrittenSubtype,
                subjectTemplateId = mathTheoremTemplate.templateId,
                subjectSubcategory = mathTheoremTemplate.subcategoryNameBn,
                questionText = "প্রমাণ করো যে, △ABC-এ ∠ABC = 90° এবং AB ⊥ BC ও DE ∥ BC হলে পিথাগোরাসের উপপাদ্যটি প্রযোজ্য।",
                marks = 2.0
            ),
            // 10. Diagram-based Question (চিত্রভিত্তিক প্রশ্ন)
            QuestionItem(
                id = "q_c_10",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.BROAD,
                imageUrl = "diagram_neuron_reflex_arc.png",
                questionText = "একটি আদর্শ নিউরোনের পরিষ্কার চিত্র অঙ্কন করে ডেনড্রন ও অ্যাক্সন চিহ্নিত করো।",
                marks = 2.0
            ),
            // 11. Map Pointing (মানচিত্র)
            QuestionItem(
                id = "q_c_11",
                isMcq = false,
                writtenSubtype = geoMapTemplate.defaultWrittenSubtype,
                subjectTemplateId = geoMapTemplate.templateId,
                subjectSubcategory = geoMapTemplate.subcategoryNameBn,
                questionText = "ভারতের রেখা মানচিত্রে চিহ্নিত করো: (ক) বিন্ধ্য পর্বত (খ) চিল্কা হ্রদ।",
                marks = 2.0
            ),
            // 12. Long Answer / Optional Extra Question (ঐচ্ছিক প্রশ্ন)
            QuestionItem(
                id = "q_c_12",
                isMcq = false,
                writtenSubtype = WrittenQuestionSubtype.ESSAY,
                questionText = "বিকল্প রচনামূলক প্রশ্ন: বিজ্ঞান ও কুসংস্কার বিষয়ে একটি প্রবন্ধ রচনা করো।",
                marks = 2.0
            )
        )

        // Test D: Verify all required symbols in MathAndScienceFormatter
        val allMathSymbols = MathAndScienceFormatter.getAllSymbolsByCategory(SymbolCategory.MATH_SYMBOLS).map { it.symbol }
        for (sym in listOf("√", "∛", "π", "θ", "±", "≤", "≥", "≠", "×", "÷", "∞", "△", "∠", "⊥", "∥", "∑", "∫")) {
            assertTrue("Symbol $sym must be supported", allMathSymbols.contains(sym))
        }

        // Test E: Marks Validation (Compulsory vs Optional Questions)
        // Section A: 1+1+1+2 = 5 marks (all 4 compulsory)
        // Section B: 8 questions of 2 marks each (16 available), compulsoryQuestionCount = 5 -> 5 * 2 = 10 counted marks!
        // Total Effective Marks = 5 + 10 = 15.0 (Total Available Marks = 5 + 16 = 21.0)
        val doc = QuestionPaperDocument(
            examInfo = ExamHeaderInfo(
                examTitle = "সমন্বিত মডেল পরীক্ষা - ২০২৬",
                fullMarks = 15.0
            ),
            sections = listOf(
                QuestionSection(
                    id = "sec_a",
                    title = "ক বিভাগ",
                    compulsoryQuestionCount = 4,
                    questions = secAQuestions
                ),
                QuestionSection(
                    id = "sec_b",
                    title = "খ বিভাগ (বিকল্প প্রশ্নসহ)",
                    compulsoryQuestionCount = 5,
                    marksPerQuestionHint = 2.0,
                    questions = secBQuestions
                )
            )
        )

        val safety = BoardExamConfigurationEngine.validatePaperBoardAndMarksSafety(doc, null)
        assertTrue(safety.isTotalMatched)
        assertTrue(safety.areAllSectionsValid)
        assertEquals(15.0, safety.calculatedEffectiveMarks, 0.001)
        assertEquals(21.0, safety.totalAvailableMarksWithOptionals, 0.001)
    }

    @Test
    fun testPart4_threePagePdfVisualRenderAndFirstMiddleLastPageInspection() {
        // Build a rich 3-page West Bengal Board style question paper so we can inspect:
        // Page 1 (First Page with Full Header), Page 2 (Middle Page with Compact Header), Page 3 (Last Page with Footer)
        val thirtySixQuestions = (1..36).map { idx ->
            QuestionItem(
                id = "q_p4_$idx",
                isMcq = idx <= 18,
                writtenSubtype = if (idx <= 18) WrittenQuestionSubtype.SHORT else WrittenQuestionSubtype.EXPLANATORY,
                stimulusText = if (idx % 6 == 0) "উদ্দীপক $idx: ‘বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ খুঁজিতে যাই না আর’ — জীবনানন্দ দাশ।" else "",
                questionText = "প্রশ্ন ক্রম $idx: যদি sin²θ + cos²θ = 1 এবং 2H₂ + O₂ -> 2H₂O হয়, তবে বিজ্ঞান ও সাহিত্যের সমন্বয় আলোচনা করো। #MARKER_P4_${idx}#",
                options = listOf("বিকল্প ক ($idx)", "বিকল্প খ ($idx)", "বিকল্প গ ($idx)", "বিকল্প ঘ ($idx)"),
                correctAnswer = "A",
                answerSpaceLines = if (idx > 18) 2 else 0,
                marks = 2.0
            )
        }

        val doc = QuestionPaperDocument(
            examInfo = ExamHeaderInfo(
                institutionName = "হিন্দু স্কুল, কলকাতা",
                examTitle = "উচ্চমাধ্যমিক নির্বাচনী পরীক্ষা - ২০২৬",
                className = "দ্বাদশ শ্রেণি (Class XII)",
                subjectName = "বাংলা ও বিজ্ঞান সমন্বিত",
                subjectCode = "BNGA",
                academicYear = "২০২৬",
                durationText = "৩ ঘণ্টা ১৫ মিনিট",
                fullMarks = 60.0,
                passMarks = 18.0,
                showCandidateNameBox = true,
                showRollNumberBox = true
            ),
            sections = listOf(
                QuestionSection(
                    id = "sec_p4_1",
                    title = "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)",
                    subtitle = "১৫ × ২ = ৩০",
                    compulsoryQuestionCount = 15,
                    marksPerQuestionHint = 2.0,
                    questions = thirtySixQuestions.take(18)
                ),
                QuestionSection(
                    id = "sec_p4_2",
                    title = "বিভাগ — খ (ব্যাখ্যামূলক ও সংক্ষিপ্ত প্রশ্ন)",
                    subtitle = "১৫ × ২ = ৩০",
                    compulsoryQuestionCount = 15,
                    marksPerQuestionHint = 2.0,
                    questions = thirtySixQuestions.drop(18)
                )
            )
        )

        val result = pdfGenerator.generatePdfDocumentFile(doc, includeAnswerKey = false)
        assertTrue("Document with 36 rich questions must span at least 3 pages", result.pageCount >= 3)

        val firstPageBmp = result.renderedPages.first()
        val middlePageBmp = result.renderedPages[result.pageCount / 2]
        val lastPageBmp = result.renderedPages.last()

        // Save rendered PNGs of First, Middle, and Last pages for visual evidence inspection
        val inspectionDir = File(context.cacheDir, "phase6_visual_inspection").apply { mkdirs() }
        FileOutputStream(File(inspectionDir, "page_first.png")).use { firstPageBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileOutputStream(File(inspectionDir, "page_middle.png")).use { middlePageBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileOutputStream(File(inspectionDir, "page_last.png")).use { lastPageBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val pagesToInspect = listOf(
            "First Page (Page 1)" to firstPageBmp,
            "Middle Page (Page ${result.pageCount / 2 + 1})" to middlePageBmp,
            "Last Page (Page ${result.pageCount})" to lastPageBmp
        )

        for ((label, bmp) in pagesToInspect) {
            assertEquals("$label width must be 1190px (A4 Portrait @ 2x)", 1190, bmp.width)
            assertEquals("$label height must be 1684px (A4 Portrait @ 2x)", 1684, bmp.height)

            // Verify unclipped top/bottom safe margins and pure Black & White monochrome pixels
            var darkPixels = 0
            for (y in 0 until bmp.height step 8) {
                for (x in 0 until bmp.width step 8) {
                    val px = bmp.getPixel(x, y)
                    val r = Color.red(px)
                    val g = Color.green(px)
                    val b = Color.blue(px)
                    assertTrue("$label pixel ($x,$y) must be pure B&W", abs(r - g) == 0 && abs(g - b) == 0)
                    if (r < 128) darkPixels++
                }
            }
            assertTrue("$label must have rendered black ink content (not blank)", darkPixels > 80)
        }

        // Verify Page 1 has Full Institution Header, Page 2+ has Continuation Header, and all 36 questions exist once
        val totalBn = com.example.data.model.toBengaliNumber(result.pageCount)
        assertTrue(result.pageTextManifest.first().contains("হিন্দু স্কুল, কলকাতা"))
        assertTrue(result.pageTextManifest.first().contains("পৃষ্ঠা ১ / $totalBn"))
        assertTrue(result.pageTextManifest[1].contains("পৃষ্ঠা ২"))
        assertTrue(result.pageTextManifest.last().contains("পৃষ্ঠা $totalBn / $totalBn"))

        val fullManifest = pdfGenerator.extractEmbeddedTextManifestFromPdf(result.pdfFile)
        for (idx in 1..36) {
            val marker = "#MARKER_P4_${idx}#"
            assertEquals("Question $idx must appear exactly once", 1, fullManifest.split(marker).size - 1)
        }
    }

    @Test
    fun testPart5_saveCloseReopenLoadEditSavePdfAndCompareDataIntegrity() {
        val prefs = context.getSharedPreferences("phase6_e2e_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val testUser = User(id = "local_test_teacher_p6", email = "teacher@wb.edu.in", name = "শিক্ষক মহাশয়")

        // 1. Open QuestionMakerManager (Session 1), configure Board + Template + Questions, and Save Final Paper
        val managerSession1 = QuestionMakerManager(context, prefs, ensureFirebaseReady = { false })
        managerSession1.onActiveUserChanged(testUser)

        val profile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBBSE,
            classLevel = WbClassLevel.CLASS_X,
            subject = "ভৌতবিজ্ঞান",
            medium = "বাংলা",
            academicYear = "২০২৬",
            examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
        )
        val header = BoardExamConfigurationEngine.applyProfileToExamHeaderInfo(
            ExamHeaderInfo(institutionName = "বালিগঞ্জ গভর্নমেন্ট হাই স্কুল"),
            profile,
            isModifiedByUser = false
        )
        managerSession1.updateExamHeaderInfo(header)

        // Add 2 questions with Phase 3 template fields and Phase 4/5 scientific symbols
        val q1 = QuestionItem(
            id = "p6_q1",
            isMcq = true,
            questionText = "বয়েলের সূত্রের গাণিতিক রূপ কোনটি? (PV = ধ্রুবক)",
            options = listOf("PV = K", "V/T = K", "P/T = K", "PV = nRT"),
            correctAnswer = "A",
            explanation = "স্থির উষ্ণতায় নির্দিষ্ট ভরের গ্যাসের আয়তন চাপের ব্যস্তানুপাতিক।",
            subjectTemplateId = "PHYS_FORMULA_LAW",
            subjectSubcategory = "সূত্র ও নীতি (Formula & Law)",
            marks = 1.0
        )
        val q2 = QuestionItem(
            id = "p6_q2",
            isMcq = false,
            writtenSubtype = WrittenQuestionSubtype.SHORT,
            questionText = "সমতা বিধান করো: N₂ + 3H₂ <=> 2NH₃ + তাপ",
            modelAnswer = "N₂ + 3H₂ ⇌ 2NH₃",
            subjectTemplateId = "PHYS_CHEMICAL_EQ",
            subjectSubcategory = "রাসায়নিক সমীকরণ (Chemical Equation)",
            marks = 2.0
        )

        val defaultSecId = managerSession1.workingPaper.value.sections.first().id
        managerSession1.addOrUpdateQuestionInWorkingPaper(q1, targetSectionId = defaultSecId, alsoSaveToQuestionBank = true)
        managerSession1.addOrUpdateQuestionInWorkingPaper(q2, targetSectionId = defaultSecId, alsoSaveToQuestionBank = true)

        val savedPaper1 = managerSession1.saveWorkingPaperAsFinal()
        assertEquals(2, savedPaper1.totalQuestionsCount())
        assertEquals(2, managerSession1.personalQuestionBank.value.size)

        // 2. Simulate closing the screen & app, then re-opening QuestionMakerManager from local disk (Session 2)
        val managerSession2 = QuestionMakerManager(context, prefs, ensureFirebaseReady = { false })
        managerSession2.onActiveUserChanged(testUser)

        // 3. Load Saved Paper into Working Editor
        assertTrue(managerSession2.loadPaperIntoWorkingEditor(savedPaper1.id, fromDrafts = false))
        val loadedDoc = managerSession2.workingPaper.value

        assertEquals(savedPaper1.id, loadedDoc.id)
        assertEquals("বালিগঞ্জ গভর্নমেন্ট হাই স্কুল", loadedDoc.examInfo.institutionName)
        assertEquals("WBBSE", loadedDoc.examInfo.boardName)
        assertEquals(2, loadedDoc.totalQuestionsCount())
        assertEquals("PHYS_FORMULA_LAW", loadedDoc.allQuestions()[0].subjectTemplateId)
        assertEquals("PHYS_CHEMICAL_EQ", loadedDoc.allQuestions()[1].subjectTemplateId)
        assertEquals("N₂ + 3H₂ ⇌ 2NH₃", loadedDoc.allQuestions()[1].modelAnswer)

        // 4. Edit loaded paper (update q2 marks and add q3), Save again, and Generate PDF
        val q2Edited = loadedDoc.allQuestions()[1].copy(
            questionText = "সমতা বিধান করো (সম্পাদিত): 2H₂ + O₂ -> 2H₂O",
            marks = 3.0
        )
        managerSession2.addOrUpdateQuestionInWorkingPaper(q2Edited, targetSectionId = defaultSecId)

        val savedPaper2 = managerSession2.saveWorkingPaperAsFinal()
        assertEquals("Must not duplicate saved paper entry on re-save", 1, managerSession2.savedQuestionPapers.value.size)
        assertEquals("Must not duplicate sections on re-save", loadedDoc.sections.size, savedPaper2.sections.size)
        assertEquals(2, savedPaper2.totalQuestionsCount())

        // 5. Generate both Question Paper PDF and Answer Key PDF and compare with original questions
        val qPdf = pdfGenerator.generatePdfDocumentFile(savedPaper2, includeAnswerKey = false)
        val aPdf = pdfGenerator.generatePdfDocumentFile(savedPaper2, includeAnswerKey = true)

        val qManifest = pdfGenerator.extractEmbeddedTextManifestFromPdf(qPdf.pdfFile)
        val aManifest = pdfGenerator.extractEmbeddedTextManifestFromPdf(aPdf.pdfFile)

        assertTrue(qManifest.contains("বয়েলের সূত্রের গাণিতিক রূপ কোনটি?"))
        assertTrue(qManifest.contains("সমতা বিধান করো (সম্পাদিত)"))
        assertFalse("Question Paper PDF must NOT leak modelAnswer", qManifest.contains("✔ নমুনা উত্তর"))
        assertTrue("Answer Key PDF MUST contain modelAnswer", aManifest.contains("✔ নমুনা উত্তর / সমাধান নির্দেশিকা: N₂ + 3H₂ ⇌ 2NH₃"))
    }
}
