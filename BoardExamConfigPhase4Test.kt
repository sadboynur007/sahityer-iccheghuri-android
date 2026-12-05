package com.example

import com.example.data.model.BoardExamConfigurationEngine
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PatternVerificationStatus
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionSection
import com.example.data.model.WbClassLevel
import com.example.data.model.WbEducationBoard
import com.example.data.model.WbExaminationMode
import com.example.data.model.WestBengalBoardPatternCatalog
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * PHASE 4 — Board-Wise Exam Configuration & Verified Marks Distribution Integration Tests.
 *
 * Verifies:
 * 1. WBBPE Class I–IV selection and profile resolution
 * 2. WBBSE Class V–X selection (separate Class V vs VI–VIII vs IX Annual vs X Selection vs X Madhyamik)
 * 3. WBCHSE Class XI–XII selection (Semester I/II vs III/IV vs Legacy Annual, 80/70/50/Vocational)
 * 4. Invalid board/class combination rejection
 * 5. Invalid semester/exam combination rejection
 * 6. Verified vs Custom badge evaluation and downgrade on manual modification
 * 7. Source reference missing or non-official strictly prohibited from VERIFIED_BOARD_FRAMEWORK
 * 8. Section marks total validation and inconsistent profile marks requiring CUSTOM fallback
 * 9. Optional question marks validation (Attempt Count vs Total Given vs Available vs Counted Marks)
 * 10. Subject change immediately resets/updates the resolved board pattern profile
 * 11. Board change immediately resets invalid dependent Class, Exam Mode, Exam Type, Subject, and Pattern
 * 12. Non-destructive section blueprint application preserves 100% of existing questions & legacy JSON compatibility
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoardExamConfigPhase4Test {

    @Test
    fun test1_wbbpeClassItoIVSelectionAndProfileResolution() {
        val allowedClasses = BoardExamConfigurationEngine.getAllowedClassesForBoard(WbEducationBoard.WBBPE)
        assertEquals(
            listOf(WbClassLevel.CLASS_I, WbClassLevel.CLASS_II, WbClassLevel.CLASS_III, WbClassLevel.CLASS_IV),
            allowedClasses
        )

        var state = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBBPE", className = "প্রথম শ্রেণি (Class I)")
        )
        assertEquals(WbEducationBoard.WBBPE, state.board)
        assertEquals(WbClassLevel.CLASS_I, state.classLevel)

        // Class I & II: 1st Summative = 10, 2nd Summative = 20, 3rd Summative = 30
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "১ম পর্যায়ক্রমিক মূল্যায়ন (1st Summative - বিদ্যালয়ভিত্তিক মডেল)"
        )
        assertEquals(10, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())
        assertEquals(
            "Custom Model Pattern — Official Pattern Not Verified",
            state.verificationEvaluation.badgeLabel
        )

        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "২য় পর্যায়ক্রমিক মূল্যায়ন (2nd Summative - বিদ্যালয়ভিত্তিক মডেল)"
        )
        assertEquals(20, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())

        // Switch to Class III & IV: 1st = 20, 2nd = 30, 3rd = 50
        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_III)
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "২য় পর্যায়ক্রমিক মূল্যায়ন (2nd Summative - বিদ্যালয়ভিত্তিক মডেল)"
        )
        assertEquals(30, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())

        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_IV)
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "৩য় পর্যায়ক্রমিক মূল্যায়ন (3rd Summative - বিদ্যালয়ভিত্তিক মডেল)"
        )
        assertEquals(50, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())
    }

    @Test
    fun test2_wbbseClassVtoXSelectionAndDistinctExamProfiles() {
        val allowedClasses = BoardExamConfigurationEngine.getAllowedClassesForBoard(WbEducationBoard.WBBSE)
        assertEquals(
            listOf(
                WbClassLevel.CLASS_V,
                WbClassLevel.CLASS_VI,
                WbClassLevel.CLASS_VII,
                WbClassLevel.CLASS_VIII,
                WbClassLevel.CLASS_IX,
                WbClassLevel.CLASS_X
            ),
            allowedClasses
        )

        var state = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBBSE", className = "পঞ্চম শ্রেণি (Class V)")
        )
        // Class V: 10 / 20 / 50
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "৩য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (3rd Summative - Class V)"
        )
        assertEquals(50, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())

        // Class VII: 15 / 25 / 70 (distinct from Class V!)
        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_VII)
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "৩য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (3rd Summative / Annual Evaluation)"
        )
        assertEquals(70, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())

        // Class IX: 40 / 40 / 90 (Annual / 3rd Summative)
        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_IX)
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "৩য় পর্যায়ক্রমিক মূল্যায়ন / বার্ষিক পরীক্ষা ২০২৬ (Class IX Annual Examination)"
        )
        assertEquals(90, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isProfileMarksMathValid())

        // Class X: Selection Test vs Madhyamik Examination are separate exam types
        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_X)
        val classXAllowedExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_X,
            WbExaminationMode.STANDARD_SUMMATIVE
        )
        assertTrue(classXAllowedExams.contains("নির্বাচনী পরীক্ষা ২০২৬ (Class X Selection Test)"))
        assertTrue(classXAllowedExams.contains("মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)"))

        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "নির্বাচনী পরীক্ষা ২০২৬ (Class X Selection Test)"
        )
        assertEquals(90, state.resolvedProfile.totalMarks)
        assertEquals("নির্বাচনী পরীক্ষা ২০২৬ (Class X Selection Test)", state.resolvedProfile.examinationType)

        state = BoardExamConfigurationEngine.onSubjectSelected(state, "ভৌতবিজ্ঞান")
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)"
        )
        assertEquals(90, state.resolvedProfile.totalMarks)
        assertEquals(
            BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT,
            state.verificationEvaluation.badgeLabel
        )
    }

    @Test
    fun test3_wbchseClassXItoXIISelectionSemestersAndLegacyAnnual() {
        val allowedClasses = BoardExamConfigurationEngine.getAllowedClassesForBoard(WbEducationBoard.WBCHSE)
        assertEquals(listOf(WbClassLevel.CLASS_XI, WbClassLevel.CLASS_XII), allowedClasses)

        var state = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBCHSE", className = "একাদশ শ্রেণি (Class XI)")
        )
        assertEquals(WbEducationBoard.WBCHSE, state.board)
        assertEquals(WbClassLevel.CLASS_XI, state.classLevel)
        assertEquals(WbExaminationMode.SEMESTER_SYSTEM, state.examinationMode)

        // Class XI Semester I: 40 marks for Non-Lab (বাংলা), 35 marks for Lab (ভৌতবিজ্ঞান), 25 marks for Music
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)"
        )
        state = BoardExamConfigurationEngine.onSubjectSelected(state, "বাংলা")
        assertEquals(40, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isOmrOptional)
        assertEquals(
            BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT,
            state.verificationEvaluation.badgeLabel
        )

        state = BoardExamConfigurationEngine.onSubjectSelected(state, "ভৌতবিজ্ঞান")
        assertEquals(35, state.resolvedProfile.totalMarks)
        assertTrue(state.resolvedProfile.isOmrOptional)

        state = BoardExamConfigurationEngine.onSubjectSelected(state, "সঙ্গীত / দৃশ্যকলা (৫০+৫০)")
        assertEquals(25, state.resolvedProfile.totalMarks)

        // Class XII Semester III & IV + Legacy Annual
        state = BoardExamConfigurationEngine.onClassSelected(state, WbClassLevel.CLASS_XII)
        state = BoardExamConfigurationEngine.onExaminationTypeSelected(
            state,
            "Semester IV Examination (দ্বাদশ শ্রেণি — চতুর্থ সেমিস্টার)"
        )
        state = BoardExamConfigurationEngine.onSubjectSelected(state, "ইতিহাস")
        assertEquals(40, state.resolvedProfile.totalMarks)
        assertEquals("২ ঘণ্টা", state.resolvedProfile.durationText)
        assertEquals(3, state.resolvedProfile.sectionBlueprints.size)

        // Switch to Legacy Annual Mode for Class XII
        state = BoardExamConfigurationEngine.onExaminationModeSelected(
            state,
            WbExaminationMode.LEGACY_ANNUAL_SYSTEM
        )
        assertEquals(
            "দ্বাদশ শ্রেণি নির্বাচনী / টেস্ট পরীক্ষা (Class XII Test Examination - Full Theory)",
            state.examinationType
        )
        assertEquals(80, state.resolvedProfile.totalMarks)
    }

    @Test
    fun test4_invalidBoardClassCombinationRejection() {
        // WBBPE only allows Class I–IV
        assertFalse(
            BoardExamConfigurationEngine.isValidBoardClassCombination(
                WbEducationBoard.WBBPE,
                WbClassLevel.CLASS_V
            )
        )
        assertFalse(
            BoardExamConfigurationEngine.isValidBoardClassCombination(
                WbEducationBoard.WBBPE,
                WbClassLevel.CLASS_X
            )
        )

        // WBBSE only allows Class V–X
        assertFalse(
            BoardExamConfigurationEngine.isValidBoardClassCombination(
                WbEducationBoard.WBBSE,
                WbClassLevel.CLASS_IV
            )
        )
        assertFalse(
            BoardExamConfigurationEngine.isValidBoardClassCombination(
                WbEducationBoard.WBBSE,
                WbClassLevel.CLASS_XI
            )
        )

        // WBCHSE only allows Class XI–XII
        assertFalse(
            BoardExamConfigurationEngine.isValidBoardClassCombination(
                WbEducationBoard.WBCHSE,
                WbClassLevel.CLASS_X
            )
        )

        val wbbseState = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBBSE", className = "দশম শ্রেণি (Class X)")
        )
        var rejected = false
        try {
            BoardExamConfigurationEngine.onClassSelected(wbbseState, WbClassLevel.CLASS_II)
        } catch (e: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Selecting Class II under WBBSE must throw IllegalArgumentException", rejected)
    }

    @Test
    fun test5_invalidSemesterExamCombinationRejection() {
        // Class XI cannot select Semester III or IV
        assertFalse(
            BoardExamConfigurationEngine.isValidExamTypeForBoardAndClass(
                board = WbEducationBoard.WBCHSE,
                classLevel = WbClassLevel.CLASS_XI,
                examinationMode = WbExaminationMode.SEMESTER_SYSTEM,
                examinationType = "Semester III Examination (দ্বাদশ শ্রেণি — তৃতীয় সেমিস্টার)"
            )
        )
        // Class XII cannot select Semester I or II
        assertFalse(
            BoardExamConfigurationEngine.isValidExamTypeForBoardAndClass(
                board = WbEducationBoard.WBCHSE,
                classLevel = WbClassLevel.CLASS_XII,
                examinationMode = WbExaminationMode.SEMESTER_SYSTEM,
                examinationType = "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)"
            )
        )
        // Class IX cannot select Madhyamik Examination
        assertFalse(
            BoardExamConfigurationEngine.isValidExamTypeForBoardAndClass(
                board = WbEducationBoard.WBBSE,
                classLevel = WbClassLevel.CLASS_IX,
                examinationMode = WbExaminationMode.STANDARD_SUMMATIVE,
                examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)"
            )
        )

        val xiState = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(boardName = "WBCHSE", className = "একাদশ শ্রেণি (Class XI)")
        )
        var rejected = false
        try {
            BoardExamConfigurationEngine.onExaminationTypeSelected(
                xiState,
                "Semester IV Examination (দ্বাদশ শ্রেণি — চতুর্থ সেমিস্টার)"
            )
        } catch (e: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Selecting Semester IV in Class XI must be rejected", rejected)
    }

    @Test
    fun test6_verifiedVsCustomBadgeAndManualModificationDowngrade() {
        // WBBSE Class X Madhyamik Physical Science is VERIFIED_BOARD_FRAMEWORK
        val madhyamikState = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(
                boardName = "WBBSE",
                className = "দশম শ্রেণি (Class X)",
                examType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
                subjectName = "ভৌতবিজ্ঞান",
                fullMarks = 90.0
            )
        )
        assertEquals(
            PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK,
            madhyamikState.verificationEvaluation.effectiveStatus
        )
        assertEquals(
            "VERIFIED_BOARD_FRAMEWORK",
            madhyamikState.verificationEvaluation.badgeLabel
        )

        // Apply profile to ExamHeaderInfo
        val appliedHeader = BoardExamConfigurationEngine.applyProfileToExamHeaderInfo(
            ExamHeaderInfo(),
            madhyamikState.resolvedProfile,
            isModifiedByUser = false
        )
        assertEquals("VERIFIED_BOARD_FRAMEWORK", appliedHeader.patternVerificationStatus)

        // Now user manually edits fullMarks from 90.0 to 75.0 -> MUST downgrade to Custom Model Pattern!
        val manuallyEditedHeader = appliedHeader.copy(fullMarks = 75.0)
        val downgradedHeader = BoardExamConfigurationEngine.enforceCustomBadgeOnManualModification(
            manuallyEditedHeader,
            madhyamikState.resolvedProfile
        )
        assertEquals(
            "Custom Model Pattern — Official Pattern Not Verified",
            downgradedHeader.patternVerificationStatus
        )
    }

    @Test
    fun test7_sourceReferenceMissingOrNonOfficialProhibitedFromVerifiedStatus() {
        val baseProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBBSE,
            classLevel = WbClassLevel.CLASS_X,
            subject = "ভৌতবিজ্ঞান",
            medium = "বাংলা",
            academicYear = "২০২৬",
            examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
        )

        // Even if verificationStatus enum is set to VERIFIED_BOARD_FRAMEWORK, a non-official sourceReference must be downgraded by engine
        val unverifiedSourceProfile = baseProfile.copy(
            sourceReference = "Unofficial Local Blog Guide"
        )
        val eval = BoardExamConfigurationEngine.evaluateProfileVerification(unverifiedSourceProfile)
        assertEquals(PatternVerificationStatus.CUSTOM_UNVERIFIED, eval.effectiveStatus)
        assertEquals(
            "Custom Model Pattern — Official Pattern Not Verified",
            eval.badgeLabel
        )
        assertFalse(eval.hasVerifiableOfficialSource)
    }

    @Test
    fun test8_sectionMarksTotalValidationAndInconsistentProfileRequiresCustomFallback() {
        val baseProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBBSE,
            classLevel = WbClassLevel.CLASS_X,
            subject = "ভৌতবিজ্ঞান",
            medium = "বাংলা",
            academicYear = "২০২৬",
            examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
        )
        assertTrue(baseProfile.isProfileMarksMathValid())

        // Create an intentionally inconsistent profile where totalMarks (100) != sum of sectionBlueprints (90)
        val inconsistentProfile = baseProfile.copy(totalMarks = 100)
        assertFalse(inconsistentProfile.isProfileMarksMathValid())

        val eval = BoardExamConfigurationEngine.evaluateProfileVerification(inconsistentProfile)
        assertFalse(eval.isMathValid)
        assertTrue("Inconsistent profile must require CUSTOM fallback", eval.requiresCustomFallback)
        assertEquals(PatternVerificationStatus.CUSTOM_UNVERIFIED, eval.effectiveStatus)
        assertEquals(
            "Custom Model Pattern — Official Pattern Not Verified",
            eval.badgeLabel
        )
    }

    @Test
    fun test9_optionalQuestionMarksValidation() {
        // Valid optional section: 6 questions given, attempt any 4, 2 marks each = 8 counted marks (12 available marks)
        val validResult = BoardExamConfigurationEngine.validateOptionalQuestionBlueprint(
            sectionTitle = "বিভাগ – গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)",
            totalQuestionsGiven = 6,
            compulsoryAttemptCount = 4,
            marksPerQuestion = 2.0,
            expectedSectionMarks = 8.0
        )
        assertTrue(validResult.isValid)
        assertEquals(6, validResult.totalQuestionsGiven)
        assertEquals(4, validResult.compulsoryAttemptCount)
        assertEquals(2, validResult.optionalExtraCount)
        assertEquals(12.0, validResult.availableMarks, 0.001)
        assertEquals(8.0, validResult.countedSectionMarks, 0.001)

        // Invalid optional section: totalQuestionsGiven (3) < compulsoryAttemptCount (4)
        val invalidTooFewGiven = BoardExamConfigurationEngine.validateOptionalQuestionBlueprint(
            sectionTitle = "বিভাগ – গ",
            totalQuestionsGiven = 3,
            compulsoryAttemptCount = 4,
            marksPerQuestion = 2.0,
            expectedSectionMarks = 8.0
        )
        assertFalse(invalidTooFewGiven.isValid)

        // Verify QuestionSection.sectionTotalMarks() respects compulsoryQuestionCount when optional questions exist
        val sectionWithOptionals = QuestionSection(
            id = "sec_opt",
            title = "বিভাগ – গ",
            compulsoryQuestionCount = 2,
            marksPerQuestionHint = 5.0,
            questions = listOf(
                QuestionItem(id = "q1", questionText = "প্রশ্ন ১", marks = 5.0),
                QuestionItem(id = "q2", questionText = "প্রশ্ন ২", marks = 5.0),
                QuestionItem(id = "q3", questionText = "প্রশ্ন ৩ (বিকল্প)", marks = 5.0)
            )
        )
        // 3 questions of 5 marks given (15 available), but compulsoryQuestionCount = 2 -> effective section marks = 10.0
        assertEquals(10.0, sectionWithOptionals.sectionTotalMarks(), 0.001)
    }

    @Test
    fun test10_subjectChangeResetsPatternImmediately() {
        var state = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(
                boardName = "WBCHSE",
                className = "একাদশ শ্রেণি (Class XI)",
                examinationMode = WbExaminationMode.SEMESTER_SYSTEM.id,
                examType = "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)",
                subjectName = "বাংলা"
            )
        )
        assertEquals("বাংলা", state.subject)
        assertEquals(40, state.resolvedProfile.totalMarks)

        // Change subject to ভৌতবিজ্ঞান (Lab-based 70 theory -> 35 marks in Sem I)
        state = BoardExamConfigurationEngine.onSubjectSelected(state, "ভৌতবিজ্ঞান")
        assertEquals("ভৌতবিজ্ঞান", state.subject)
        assertEquals(35, state.resolvedProfile.totalMarks)

        // Change subject to সঙ্গীত / দৃশ্যকলা (৫০+৫০) (50 theory -> 25 marks in Sem I)
        state = BoardExamConfigurationEngine.onSubjectSelected(state, "সঙ্গীত / দৃশ্যকলা (৫০+৫০)")
        assertEquals("সঙ্গীত / দৃশ্যকলা (৫০+৫০)", state.subject)
        assertEquals(25, state.resolvedProfile.totalMarks)

        // Change subject to বৃত্তিমূলক বিষয় (Vocational) (50 theory -> 25 marks in Sem I)
        state = BoardExamConfigurationEngine.onSubjectSelected(state, "বৃত্তিমূলক বিষয় (Vocational)")
        assertEquals("বৃত্তিমূলক বিষয় (Vocational)", state.subject)
        assertEquals(25, state.resolvedProfile.totalMarks)
    }

    @Test
    fun test11_boardChangeResetsInvalidDependentSelectionsImmediately() {
        // Start with WBCHSE Class XII Semester IV ভৌতবিজ্ঞান
        val wbchseState = BoardExamConfigurationEngine.createInitialStateFromExamInfo(
            ExamHeaderInfo(
                boardName = "WBCHSE",
                className = "দ্বাদশ শ্রেণি (Class XII)",
                examinationMode = WbExaminationMode.SEMESTER_SYSTEM.id,
                examType = "Semester IV Examination (দ্বাদশ শ্রেণি — চতুর্থ সেমিস্টার)",
                subjectName = "ভৌতবিজ্ঞান"
            )
        )
        assertEquals(WbEducationBoard.WBCHSE, wbchseState.board)
        assertEquals(WbClassLevel.CLASS_XII, wbchseState.classLevel)

        // Now user switches Board to WBBPE -> Class XII, Semester IV, and ভৌতবিজ্ঞান are all invalid for WBBPE!
        val wbbpeState = BoardExamConfigurationEngine.onBoardSelected(
            wbchseState,
            WbEducationBoard.WBBPE
        )
        assertEquals(WbEducationBoard.WBBPE, wbbpeState.board)
        assertTrue(
            "Class must reset to a valid WBBPE class (I–IV)",
            wbbpeState.classLevel in BoardExamConfigurationEngine.getAllowedClassesForBoard(WbEducationBoard.WBBPE)
        )
        assertEquals(WbExaminationMode.STANDARD_SUMMATIVE, wbbpeState.examinationMode)
        assertNotEquals("ভৌতবিজ্ঞান", wbbpeState.subject)
        assertTrue(wbbpeState.resolvedProfile.isProfileMarksMathValid())
    }

    @Test
    fun test12_nonDestructiveSectionMergeAndLegacyJsonCompatibility() {
        val existingQuestionsSec1 = listOf(
            QuestionItem(id = "q_user_1", questionText = "রবীন্দ্রনাথ ঠাকুরের ছদ্মনাম কী?", marks = 1.0, correctAnswer = "ভানুসিংহ"),
            QuestionItem(id = "q_user_2", questionText = "পথের পাঁচালী কার লেখা?", marks = 1.0, correctAnswer = "বিভূতিভূষণ বন্দ্যোপাধ্যায়")
        )
        val existingQuestionsSec2 = listOf(
            QuestionItem(id = "q_user_3", questionText = "সন্ধি বিচ্ছেদ করো: বিদ্যালয়", marks = 2.0, correctAnswer = "বিদ্যা + আলয়")
        )
        val existingSections = listOf(
            QuestionSection(id = "sec_1", title = "ক বিভাগ", questions = existingQuestionsSec1),
            QuestionSection(id = "sec_2", title = "খ বিভাগ", questions = existingQuestionsSec2)
        )

        val targetProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBBSE,
            classLevel = WbClassLevel.CLASS_X,
            subject = "বাংলা",
            medium = "বাংলা",
            academicYear = "২০২৬",
            examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
        )

        val mergedSections = BoardExamConfigurationEngine.mergeProfileSectionsPreservingQuestions(
            existingSections = existingSections,
            profile = targetProfile
        )

        // Blueprint has 5 sections for Madhyamik; existing questions in sections 0 and 1 must be 100% intact!
        assertEquals(targetProfile.sectionBlueprints.size, mergedSections.size)
        assertEquals(existingQuestionsSec1, mergedSections[0].questions)
        assertEquals(existingQuestionsSec2, mergedSections[1].questions)
        assertEquals(
            targetProfile.sectionBlueprints[0].compulsoryQuestionsToAnswer,
            mergedSections[0].compulsoryQuestionCount
        )

        // Verify JSON serialization/deserialization backward compatibility for QuestionPaperDocument & QuestionSection
        val legacyJsonString = JSONObject().apply {
            put("id", "legacy_doc_1")
            put("examInfo", JSONObject().apply {
                put("examTitle", "বার্ষিক পরীক্ষা")
                put("className", "দশম শ্রেণি")
                put("subjectName", "বাংলা")
                put("fullMarks", 90.0)
            })
        }.toString()

        val restoredDoc = QuestionPaperDocument.fromJson(JSONObject(legacyJsonString))
        assertEquals("legacy_doc_1", restoredDoc.id)
        assertEquals(90.0, restoredDoc.examInfo.fullMarks, 0.001)
        assertTrue(restoredDoc.sections.isNotEmpty())
        assertEquals(0, restoredDoc.sections.first().compulsoryQuestionCount)
    }
}
