package com.example

import com.example.data.model.BoardPatternProfile
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PatternVerificationStatus
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.SectionBlueprint
import com.example.data.model.WbClassLevel
import com.example.data.model.WbEducationBoard
import com.example.data.model.WbExaminationMode
import com.example.data.model.WbchseSubjectCategory
import com.example.data.model.WbchseSubjectMetadata
import com.example.data.model.WestBengalBoardPatternCatalog
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WestBengalBoardPatternPhase2Test {

    @Test
    fun test_1_classIToXiiMappingAnd16FieldsVerification() {
        val allClasses = WbClassLevel.entries
        assertEquals(12, allClasses.size)

        for (cls in allClasses) {
            val primaryBoard = cls.primaryBoard
            assertTrue(WestBengalBoardPatternCatalog.isValidBoardForClass(primaryBoard, cls))

            val subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(cls)
            assertTrue("Subjects must not be empty for ${cls.labelBn}", subjects.isNotEmpty())

            val mode = if (primaryBoard == WbEducationBoard.WBCHSE) {
                WbExaminationMode.SEMESTER_SYSTEM
            } else {
                WbExaminationMode.STANDARD_SUMMATIVE
            }
            val examTypes = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(primaryBoard, cls, mode)
            assertTrue("Exam types must not be empty for ${cls.labelBn}", examTypes.isNotEmpty())

            val profile = WestBengalBoardPatternCatalog.buildPatternProfile(
                board = primaryBoard,
                classLevel = cls,
                subject = subjects.first(),
                medium = "বাংলা",
                academicYear = "২০২৬",
                examinationType = examTypes.first(),
                examinationMode = mode
            )

            // Verify all 16 mandatory fields are populated and valid
            assertTrue(profile.hasRequiredMetadata())
            assertTrue(profile.profileId.isNotBlank())
            assertEquals(primaryBoard.shortName, profile.board)
            assertEquals(cls.labelBn, profile.classLevel)
            assertEquals(subjects.first(), profile.subject)
            assertEquals("বাংলা", profile.medium)
            assertEquals("২০২৬", profile.academicYear)
            assertEquals(examTypes.first(), profile.examinationType)
            assertTrue(profile.subjectCategory.isNotBlank())
            assertTrue(profile.totalMarks > 0)
            assertTrue(profile.durationText.isNotBlank())
            assertTrue(profile.sectionBlueprints.isNotEmpty())
            assertTrue(profile.allowedQuestionTypes.isNotEmpty())
            assertTrue(profile.marksDistributionSummaryBn.isNotBlank())
            assertTrue(profile.sourceReference.isNotBlank())
            assertNotNull(profile.verificationStatus)
            assertEquals("2026-11-03", profile.lastVerifiedDate)

            // WBBPE Class I-IV must strictly be school-based model with CUSTOM_UNVERIFIED
            if (cls.classNumber in 1..4) {
                assertEquals(PatternVerificationStatus.CUSTOM_UNVERIFIED, profile.verificationStatus)
                assertEquals(
                    "Custom Model Pattern — Official Pattern Not Verified",
                    profile.verificationStatus.displayText
                )
            }
        }
    }

    @Test
    fun test_2_invalidBoardAndClassCombinationRejected() {
        // WBBPE is invalid for Class V..XII
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBPE, WbClassLevel.CLASS_V))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBPE, WbClassLevel.CLASS_X))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBPE, WbClassLevel.CLASS_XII))

        // WBBSE is invalid for Class I..IV and Class XI..XII
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBSE, WbClassLevel.CLASS_I))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBSE, WbClassLevel.CLASS_IV))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBSE, WbClassLevel.CLASS_XI))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBBSE, WbClassLevel.CLASS_XII))

        // WBCHSE is invalid for Class I..X
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBCHSE, WbClassLevel.CLASS_III))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBCHSE, WbClassLevel.CLASS_IX))
        assertFalse(WestBengalBoardPatternCatalog.isValidBoardForClass(WbEducationBoard.WBCHSE, WbClassLevel.CLASS_X))

        var thrownForInvalidBoard = false
        try {
            WestBengalBoardPatternCatalog.buildPatternProfile(
                board = WbEducationBoard.WBCHSE,
                classLevel = WbClassLevel.CLASS_X,
                subject = "বাংলা",
                examinationType = "Semester I Examination"
            )
        } catch (_: IllegalArgumentException) {
            thrownForInvalidBoard = true
        }
        assertTrue("Building WBCHSE profile for Class X must throw IllegalArgumentException", thrownForInvalidBoard)
    }

    @Test
    fun test_3_subjectFilteringByClassLevel() {
        val class1Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_I)
        assertTrue(class1Subjects.contains("বাংলা"))
        assertTrue(class1Subjects.contains("গণিত"))
        assertFalse("Class I must not contain রাষ্ট্রবিজ্ঞান", class1Subjects.contains("রাষ্ট্রবিজ্ঞান"))
        assertFalse("Class I must not contain ভৌতবিজ্ঞান", class1Subjects.contains("ভৌতবিজ্ঞান"))

        // Class V has its own separate verified mapping (বাংলা, English, গণিত, পরিবেশবিদ্যা)
        val class5Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_V)
        assertEquals(listOf("বাংলা", "English", "গণিত", "পরিবেশবিদ্যা"), class5Subjects)

        // Class VI introduces পরিবেশ ও বিজ্ঞান, ইতিহাস, ভূগোল
        val class6Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_VI)
        assertTrue(class6Subjects.contains("পরিবেশ ও বিজ্ঞান"))
        assertTrue(class6Subjects.contains("ইতিহাস"))
        assertTrue(class6Subjects.contains("ভূগোল"))
        assertFalse(class6Subjects.contains("সংস্কৃত"))

        // Class VII & VIII include সংস্কৃত
        val class7Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_VII)
        assertTrue(class7Subjects.contains("সংস্কৃত"))

        // Class IX & X have the 7 core secondary subjects and do not include রাষ্ট্রবিজ্ঞান or শিক্ষাবিজ্ঞান
        val class10Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_X)
        assertTrue(class10Subjects.contains("ভৌতবিজ্ঞান"))
        assertTrue(class10Subjects.contains("জীবনবিজ্ঞান"))
        assertFalse(class10Subjects.contains("রাষ্ট্রবিজ্ঞান"))
        assertFalse(class10Subjects.contains("শিক্ষাবিজ্ঞান"))

        // Class XI & XII include রাষ্ট্রবিজ্ঞান, শিক্ষাবিজ্ঞান, সংস্কৃত
        val class12Subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(WbClassLevel.CLASS_XII)
        assertTrue(class12Subjects.contains("রাষ্ট্রবিজ্ঞান"))
        assertTrue(class12Subjects.contains("শিক্ষাবিজ্ঞান"))
        assertTrue(class12Subjects.contains("সংস্কৃত"))
    }

    @Test
    fun test_4_examinationTypeMappingAndClassIxXSeparation() {
        // 1. Class V separate Summative marks (10 / 20 / 50)
        val classVExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_V
        )
        val pV1 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_V,
            "গণিত",
            examinationType = classVExams[0]
        )
        val pV2 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_V,
            "গণিত",
            examinationType = classVExams[1]
        )
        val pV3 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_V,
            "গণিত",
            examinationType = classVExams[2]
        )
        assertEquals(10, pV1.totalMarks)
        assertEquals(20, pV2.totalMarks)
        assertEquals(50, pV3.totalMarks)

        // 2. Class IX Annual Examination must NEVER be labeled Madhyamik
        val classIxExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_IX
        )
        assertFalse(
            "Class IX exam types must never contain Madhyamik",
            classIxExams.any { it.contains("মাধ্যমিক") || it.contains("Madhyamik", ignoreCase = true) }
        )
        val classIxAnnualProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_IX,
            "ভৌতবিজ্ঞান",
            examinationType = classIxExams[2]
        )
        assertEquals(90, classIxAnnualProfile.totalMarks)
        assertEquals("CLASS_IX_ANNUAL_90", classIxAnnualProfile.subjectCategory)

        // 3. Class X Selection Test and Class X Madhyamik have separate profiles
        val classXExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_X
        )
        val selectionExam = classXExams.first { it.contains("নির্বাচনী") }
        val madhyamikExam = classXExams.first { it.contains("মাধ্যমিক") }

        val selectionProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_X,
            "ভৌতবিজ্ঞান",
            examinationType = selectionExam
        )
        val madhyamikProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBBSE,
            WbClassLevel.CLASS_X,
            "ভৌতবিজ্ঞান",
            examinationType = madhyamikExam
        )

        assertNotEquals(selectionProfile.profileId, madhyamikProfile.profileId)
        assertEquals("CLASS_X_SELECTION_TEST_90", selectionProfile.subjectCategory)
        assertEquals("CLASS_X_MADHYAMIK_90", madhyamikProfile.subjectCategory)
        assertEquals(PatternVerificationStatus.CUSTOM_UNVERIFIED, selectionProfile.verificationStatus)
        assertEquals(PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK, madhyamikProfile.verificationStatus)
    }

    @Test
    fun test_5_wbchseSemesterMappingAndExamModes() {
        val xiSemesterExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XI,
            WbExaminationMode.SEMESTER_SYSTEM
        )
        assertTrue(xiSemesterExams.any { it.contains("Semester I ") })
        assertTrue(xiSemesterExams.any { it.contains("Semester II ") })
        assertFalse(xiSemesterExams.any { it.contains("Semester III") })
        assertFalse(xiSemesterExams.any { it.contains("Semester IV") })

        val xiiSemesterExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            WbExaminationMode.SEMESTER_SYSTEM
        )
        assertTrue(xiiSemesterExams.any { it.contains("Semester III") })
        assertTrue(xiiSemesterExams.any { it.contains("Semester IV") })
        assertFalse(xiiSemesterExams.any { it.contains("Semester I ") })
        assertFalse(xiiSemesterExams.any { it.contains("Semester II ") })

        // Cross-semester rejection test
        var crossSemesterRejected = false
        try {
            WestBengalBoardPatternCatalog.buildPatternProfile(
                board = WbEducationBoard.WBCHSE,
                classLevel = WbClassLevel.CLASS_XI,
                subject = "বাংলা",
                examinationType = "Semester III Examination",
                examinationMode = WbExaminationMode.SEMESTER_SYSTEM
            )
        } catch (_: IllegalArgumentException) {
            crossSemesterRejected = true
        }
        assertTrue("Class XI must reject Semester III", crossSemesterRejected)

        // Verify Semester I/III OMR is optional and supports non-MCQ question types
        val sem1Profile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBCHSE,
            classLevel = WbClassLevel.CLASS_XI,
            subject = "ইতিহাস",
            examinationType = xiSemesterExams[0],
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        assertTrue(sem1Profile.isOmrOptional)
        assertTrue(sem1Profile.allowedQuestionTypes.size > 1)
        assertTrue(sem1Profile.allowedQuestionTypes.any { it.contains("শূন্যস্থান") || it.contains("Assertion-Reason") })

        // Verify Legacy Annual System is separate from Semester System
        val xiAnnualExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XI,
            WbExaminationMode.LEGACY_ANNUAL_SYSTEM
        )
        val annualProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBCHSE,
            classLevel = WbClassLevel.CLASS_XI,
            subject = "ইতিহাস",
            examinationType = xiAnnualExams[0],
            examinationMode = WbExaminationMode.LEGACY_ANNUAL_SYSTEM
        )
        assertEquals(WbExaminationMode.LEGACY_ANNUAL_SYSTEM, annualProfile.examinationMode)
        assertEquals(80, annualProfile.totalMarks)
    }

    @Test
    fun test_6_projectPracticalFiftyFiftyAndVocationalMarksCalculation() {
        // 1. Project-Based Subject (80 Theory = 40 + 40)
        val histSem1 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XI,
            "ইতিহাস",
            examinationType = "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        val histSem2 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XI,
            "ইতিহাস",
            examinationType = "Semester II Examination (একাদশ শ্রেণি — দ্বিতীয় সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        assertEquals(40, histSem1.totalMarks)
        assertEquals(40, histSem2.totalMarks)

        // 2. Practical-Based Subject (70 Theory = 35 + 35)
        val bioSem3 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            "জীবনবিজ্ঞান",
            examinationType = "Semester III Examination (দ্বাদশ শ্রেণি — তৃতীয় সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        val bioSem4 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            "জীবনবিজ্ঞান",
            examinationType = "Semester IV Examination (দ্বাদশ শ্রেণি — চতুর্থ সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        val bioAnnual = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            "জীবনবিজ্ঞান",
            examinationType = "উচ্চমাধ্যমিক বার্ষিক মডেল পরীক্ষা (HS Annual Examination Pattern)",
            examinationMode = WbExaminationMode.LEGACY_ANNUAL_SYSTEM
        )
        assertEquals(35, bioSem3.totalMarks)
        assertEquals(35, bioSem4.totalMarks)
        assertEquals(70, bioAnnual.totalMarks)

        // 3. 50+50 Stream Subject (50 Theory = 25 + 25)
        val phedSem1 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XI,
            "স্বাস্থ্য ও শারীরশিক্ষা (৫০+৫০)",
            examinationType = "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        assertEquals(25, phedSem1.totalMarks)

        // 4. Vocational Subject (50 Theory = 25 + 25, Annual = 50)
        val vocSem3 = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            "বৃত্তিমূলক বিষয় (Vocational)",
            examinationType = "Semester III Examination (দ্বাদশ শ্রেণি — তৃতীয় সেমিস্টার)",
            examinationMode = WbExaminationMode.SEMESTER_SYSTEM
        )
        val vocAnnual = WestBengalBoardPatternCatalog.buildPatternProfile(
            WbEducationBoard.WBCHSE,
            WbClassLevel.CLASS_XII,
            "বৃত্তিমূলক বিষয় (Vocational)",
            examinationType = "উচ্চমাধ্যমিক বার্ষিক মডেল পরীক্ষা (HS Annual Examination Pattern)",
            examinationMode = WbExaminationMode.LEGACY_ANNUAL_SYSTEM
        )
        assertEquals(25, vocSem3.totalMarks)
        assertEquals(50, vocAnnual.totalMarks)

        // 5. Expandable Subject Registry test
        WestBengalBoardPatternCatalog.registerCustomWbchseSubject(
            WbchseSubjectMetadata(
                subjectNameBn = "কম্পিউটার সায়েন্স",
                subjectNameEn = "Computer Science",
                subjectCode = "COMS",
                subjectSet = "Set-II (Science Lab)",
                category = WbchseSubjectCategory.PRACTICAL_BASED_70_30
            )
        )
        val comsMeta = WestBengalBoardPatternCatalog.findWbchseSubjectMetadata("কম্পিউটার সায়েন্স")
        assertNotNull(comsMeta)
        assertEquals("COMS", comsMeta?.subjectCode)
        assertEquals(35, comsMeta?.oddSemesterMarks)
    }

    @Test
    fun test_7_sectionBlueprintMathematicalValidation() {
        for (cls in WbClassLevel.entries) {
            val board = cls.primaryBoard
            val subjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(cls)
            val modes = WestBengalBoardPatternCatalog.getAllowedExaminationModes(board, cls)
            for (mode in modes) {
                val examTypes = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(board, cls, mode)
                for (examType in examTypes) {
                    for (subject in subjects) {
                        val profile = WestBengalBoardPatternCatalog.buildPatternProfile(
                            board = board,
                            classLevel = cls,
                            subject = subject,
                            examinationType = examType,
                            examinationMode = mode
                        )
                        assertTrue(
                            "Profile math validation failed for ${cls.labelBn} / $subject / $examType",
                            profile.isProfileMarksMathValid()
                        )
                    }
                }
            }
        }

        // Negative validation tests for SectionBlueprint
        val invalidSectionCount = SectionBlueprint(
            sectionId = "bad_1",
            sectionTitle = "বিভাগ ক",
            questionTypeLabelBn = "MCQ",
            totalQuestionsGiven = 10,
            compulsoryQuestionsToAnswer = 8,
            optionalExtraQuestions = 5, // 8 + 5 != 10
            marksPerQuestion = 1,
            sectionTotalMarks = 8,
            instructionBn = ""
        )
        assertFalse(invalidSectionCount.isSectionMathValid())

        val invalidSectionMarks = SectionBlueprint(
            sectionId = "bad_2",
            sectionTitle = "বিভাগ খ",
            questionTypeLabelBn = "SAQ",
            totalQuestionsGiven = 10,
            compulsoryQuestionsToAnswer = 8,
            optionalExtraQuestions = 2,
            marksPerQuestion = 2,
            sectionTotalMarks = 15, // 8 * 2 != 15
            instructionBn = ""
        )
        assertFalse(invalidSectionMarks.isSectionMathValid())
    }

    @Test
    fun test_8_legacyJsonBackwardCompatibility() {
        // Legacy ExamHeaderInfo JSON without any Phase 2 fields
        val legacyExamJson = JSONObject().apply {
            put("institutionName", "কলকাতা মডেল স্কুল")
            put("examTitle", "বার্ষিক পরীক্ষা - ২০২৫")
            put("examType", "বার্ষিক পরীক্ষা")
            put("className", "দশম শ্রেণি")
            put("subjectName", "গণিত")
            put("subjectCode", "১০৯")
            put("durationText", "৩ ঘণ্টা ১৫ মিনিট")
            put("fullMarks", 90.0)
            put("passMarks", 27.0)
        }

        val parsedHeader = ExamHeaderInfo.fromJson(legacyExamJson)
        assertEquals("কলকাতা মডেল স্কুল", parsedHeader.institutionName)
        assertEquals("দশম শ্রেণি", parsedHeader.className)
        assertEquals("গণিত", parsedHeader.subjectName)
        assertEquals(90.0, parsedHeader.fullMarks, 0.001)
        // New Phase 2 fields must populate with safe backward-compatible defaults
        assertEquals("WBBSE", parsedHeader.boardName)
        assertEquals("বাংলা", parsedHeader.medium)
        assertEquals("২০২৬", parsedHeader.academicYear)
        assertEquals(WbExaminationMode.STANDARD_SUMMATIVE.id, parsedHeader.examinationMode)
        assertEquals(
            "Custom Model Pattern — Official Pattern Not Verified",
            parsedHeader.patternVerificationStatus
        )
        assertTrue(parsedHeader.isOmrOptional)

        // Legacy QuestionPaperDocument JSON round-trip test
        val legacyDocJson = JSONObject().apply {
            put("id", "legacy_doc_001")
            put("ownerUid", "user_abc")
            put("ownerName", "রবীন্দ্রনাথ")
            put("examInfo", legacyExamJson)
            put("paperMode", "mixed")
        }
        val parsedDoc = QuestionPaperDocument.fromJson(legacyDocJson)
        assertEquals("legacy_doc_001", parsedDoc.id)
        assertEquals("user_abc", parsedDoc.ownerUid)
        assertEquals("WBBSE", parsedDoc.examInfo.boardName)

        // Verify BoardPatternProfile JSON round-trip
        val sampleProfile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = WbEducationBoard.WBBSE,
            classLevel = WbClassLevel.CLASS_X,
            subject = "ইতিহাস",
            examinationType = "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)"
        )
        val roundTripped = BoardPatternProfile.fromJson(sampleProfile.toJson())
        assertEquals(sampleProfile.profileId, roundTripped.profileId)
        assertEquals(sampleProfile.totalMarks, roundTripped.totalMarks)
        assertEquals(sampleProfile.verificationStatus, roundTripped.verificationStatus)
        assertTrue(roundTripped.isProfileMarksMathValid())
    }
}
