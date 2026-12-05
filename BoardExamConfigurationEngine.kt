package com.example.data.model

import kotlin.math.abs

/**
 * PHASE 4 — Board-Wise Exam Configuration & Verified Marks Distribution Integration Engine.
 *
 * Uses [WestBengalBoardPatternCatalog] as the single source of truth.
 * Never introduces hardcoded marks distributions outside the catalog.
 */

data class PatternVerificationEvaluation(
    val effectiveStatus: PatternVerificationStatus,
    val badgeLabel: String,
    val badgeDescriptionBn: String,
    val isMathValid: Boolean,
    val hasVerifiableOfficialSource: Boolean,
    val isModifiedByUser: Boolean,
    val requiresCustomFallback: Boolean,
    val warningOrGuidanceBn: String
)

data class OptionalQuestionValidationResult(
    val isValid: Boolean,
    val totalQuestionsGiven: Int,
    val compulsoryAttemptCount: Int,
    val optionalExtraCount: Int,
    val availableMarks: Double,
    val countedSectionMarks: Double,
    val messageBn: String
)

data class PaperBoardSafetyValidationResult(
    val isTotalMatched: Boolean,
    val areAllSectionsValid: Boolean,
    val canProceedAsVerifiedBoardPattern: Boolean,
    val configuredFullMarks: Double,
    val calculatedEffectiveMarks: Double,
    val totalAvailableMarksWithOptionals: Double,
    val effectiveVerificationBadge: String,
    val sectionValidationResults: List<OptionalQuestionValidationResult>,
    val validationErrorsBn: List<String>
)

data class BoardExamConfigurationState(
    val board: WbEducationBoard,
    val classLevel: WbClassLevel,
    val academicYear: String,
    val examinationMode: WbExaminationMode,
    val examinationType: String,
    val subject: String,
    val medium: String,
    val resolvedProfile: BoardPatternProfile,
    val verificationEvaluation: PatternVerificationEvaluation
)

object BoardExamConfigurationEngine {

    const val VERIFIED_BADGE_TEXT = "VERIFIED_BOARD_FRAMEWORK"
    const val UNVERIFIED_CUSTOM_BADGE_TEXT = PatternVerificationStatus.UNVERIFIED_REQUIRED_LABEL

    private val officialSourcePrefixes = listOf(
        "https://wbbpe.wb.gov.in/",
        "https://wbbse.wb.gov.in/",
        "https://wbchse.wb.gov.in/"
    )

    /**
     * Returns strictly allowed classes for a selected Board:
     * - WBBPE: Class I–IV
     * - WBBSE: Class V–X
     * - WBCHSE: Class XI–XII
     * - CUSTOM: Class I–XII
     */
    fun getAllowedClassesForBoard(board: WbEducationBoard): List<WbClassLevel> {
        return when (board) {
            WbEducationBoard.WBBPE -> listOf(
                WbClassLevel.CLASS_I,
                WbClassLevel.CLASS_II,
                WbClassLevel.CLASS_III,
                WbClassLevel.CLASS_IV
            )
            WbEducationBoard.WBBSE -> listOf(
                WbClassLevel.CLASS_V,
                WbClassLevel.CLASS_VI,
                WbClassLevel.CLASS_VII,
                WbClassLevel.CLASS_VIII,
                WbClassLevel.CLASS_IX,
                WbClassLevel.CLASS_X
            )
            WbEducationBoard.WBCHSE -> listOf(
                WbClassLevel.CLASS_XI,
                WbClassLevel.CLASS_XII
            )
            WbEducationBoard.CUSTOM -> WbClassLevel.entries
        }
    }

    /**
     * Checks whether a Board and Class combination is valid according to WestBengalBoardPatternCatalog.
     */
    fun isValidBoardClassCombination(board: WbEducationBoard, classLevel: WbClassLevel): Boolean {
        return WestBengalBoardPatternCatalog.isValidBoardForClass(board, classLevel) &&
            classLevel in getAllowedClassesForBoard(board)
    }

    /**
     * Checks whether an Examination Type / Semester is valid for the given Board, Class, and Mode.
     * Strictly rejects invalid combinations (e.g., Semester III/IV in Class XI, Semester I/II in Class XII,
     * Madhyamik Examination in Class IX, or unlisted exam types).
     */
    fun isValidExamTypeForBoardAndClass(
        board: WbEducationBoard,
        classLevel: WbClassLevel,
        examinationMode: WbExaminationMode,
        examinationType: String
    ): Boolean {
        if (!isValidBoardClassCombination(board, classLevel)) return false
        val allowedModes = WestBengalBoardPatternCatalog.getAllowedExaminationModes(board, classLevel)
        if (examinationMode !in allowedModes) return false
        val allowedTypes = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(board, classLevel, examinationMode)
        return allowedTypes.any { it.equals(examinationType.trim(), ignoreCase = true) }
    }

    /**
     * Evaluates the verification status of a [BoardPatternProfile], strictly enforcing:
     * 1. Non-empty, verifiable official government sourceReference required for VERIFIED_BOARD_FRAMEWORK.
     * 2. Section marks sum must equal profile.totalMarks and every section blueprint must be mathematically valid.
     * 3. If modified by user or mathematically incomplete/inconsistent, downgrades to CUSTOM_UNVERIFIED
     *    ("Custom Model Pattern — Official Pattern Not Verified").
     */
    fun evaluateProfileVerification(
        profile: BoardPatternProfile,
        isModifiedByUser: Boolean = false
    ): PatternVerificationEvaluation {
        val mathValid = profile.isProfileMarksMathValid()
        val cleanSource = profile.sourceReference.trim()
        val hasVerifiableSource = cleanSource.isNotBlank() &&
            officialSourcePrefixes.any { cleanSource.startsWith(it, ignoreCase = true) } &&
            !cleanSource.contains("Custom Model Pattern", ignoreCase = true) &&
            !cleanSource.equals("Custom Pattern", ignoreCase = true)

        if (!mathValid) {
            return PatternVerificationEvaluation(
                effectiveStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                badgeLabel = UNVERIFIED_CUSTOM_BADGE_TEXT,
                badgeDescriptionBn = "এই প্রোফাইলের বিভাগওয়ারী নম্বরের যোগফল পূর্ণমানের সঙ্গে সংগত নয়। অনুগ্রহ করে CUSTOM প্যাটার্ন নির্বাচন করুন।",
                isMathValid = false,
                hasVerifiableOfficialSource = hasVerifiableSource,
                isModifiedByUser = isModifiedByUser,
                requiresCustomFallback = true,
                warningOrGuidanceBn = "⚠️ প্রোফাইলের নম্বর বিভাজন অসম্পূর্ণ বা অসংগত। অনুগ্রহ করে CUSTOM প্যাটার্ন নির্বাচন করুন।"
            )
        }

        if (isModifiedByUser) {
            return PatternVerificationEvaluation(
                effectiveStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                badgeLabel = UNVERIFIED_CUSTOM_BADGE_TEXT,
                badgeDescriptionBn = "ব্যবহারকারী কর্তৃক পূর্ণমান বা কাঠামো পরিবর্তিত হয়েছে (কাস্টম মডেল প্যাটার্ন)।",
                isMathValid = true,
                hasVerifiableOfficialSource = hasVerifiableSource,
                isModifiedByUser = true,
                requiresCustomFallback = false,
                warningOrGuidanceBn = "ℹ️ পূর্ণমান বা বিভাগীয় কাঠামো পরিবর্তন করায় এটি কাস্টম প্যাটার্ন হিসেবে চিহ্নিত হয়েছে।"
            )
        }

        if (!hasVerifiableSource || profile.verificationStatus != PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK) {
            return PatternVerificationEvaluation(
                effectiveStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                badgeLabel = UNVERIFIED_CUSTOM_BADGE_TEXT,
                badgeDescriptionBn = "বোর্ড পূর্ণমান ও মূল্যায়ন কাঠামো অনুসৃত, তবে বিদ্যালয়ভিত্তিক বা নমুনা প্রশ্ন বিভাজন সরকারি নথিতে এককভাবে নির্ধারিত নয়।",
                isMathValid = true,
                hasVerifiableOfficialSource = hasVerifiableSource,
                isModifiedByUser = false,
                requiresCustomFallback = false,
                warningOrGuidanceBn = "ℹ️ এটি কাস্টম / বিদ্যালয়ভিত্তিক মডেল প্রশ্নপত্র কাঠামো ($UNVERIFIED_CUSTOM_BADGE_TEXT)।"
            )
        }

        return PatternVerificationEvaluation(
            effectiveStatus = PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK,
            badgeLabel = VERIFIED_BADGE_TEXT,
            badgeDescriptionBn = "সরকারি বোর্ড নথিতে প্রমাণিত পূর্ণমান, সময় ও বিভাগীয় নম্বর কাঠামো ($VERIFIED_BADGE_TEXT)।",
            isMathValid = true,
            hasVerifiableOfficialSource = true,
            isModifiedByUser = false,
            requiresCustomFallback = false,
            warningOrGuidanceBn = "✅ বোর্ড অনুমোদিত ও যাচাইকৃত কাঠামো ($VERIFIED_BADGE_TEXT)।"
        )
    }

    /**
     * Creates an initial valid [BoardExamConfigurationState] from an existing [ExamHeaderInfo]
     * (preserving backward compatibility with legacy papers while snapping to valid catalog options).
     */
    fun createInitialStateFromExamInfo(examInfo: ExamHeaderInfo): BoardExamConfigurationState {
        val board = WbEducationBoard.fromId(examInfo.boardName)
        val allowedClasses = getAllowedClassesForBoard(board)
        val parsedClass = SubjectQuestionTemplateCatalog.resolveClassLevel(examInfo.className)
        val validClass = if (parsedClass != null && parsedClass in allowedClasses) {
            parsedClass
        } else {
            defaultClassForBoard(board)
        }

        val academicYear = examInfo.academicYear.trim().takeIf {
            it in WestBengalBoardPatternCatalog.SUPPORTED_ACADEMIC_YEARS
        } ?: WestBengalBoardPatternCatalog.DEFAULT_ACADEMIC_YEAR

        val allowedModes = WestBengalBoardPatternCatalog.getAllowedExaminationModes(board, validClass)
        val parsedMode = WbExaminationMode.fromId(examInfo.examinationMode)
        val validMode = if (parsedMode in allowedModes) parsedMode else allowedModes.first()

        val allowedExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(board, validClass, validMode)
        val validExam = allowedExams.find { it.equals(examInfo.examType.trim(), ignoreCase = true) }
            ?: allowedExams.first()

        val allowedSubjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(validClass)
        val normalizedSubj = SubjectQuestionTemplateCatalog.normalizeSubjectKey(examInfo.subjectName)
        val validSubject = allowedSubjects.find {
            it.equals(examInfo.subjectName.trim(), ignoreCase = true) ||
                it.equals(normalizedSubj, ignoreCase = true)
        } ?: allowedSubjects.first()

        val medium = examInfo.medium.trim().takeIf {
            it in WestBengalBoardPatternCatalog.SUPPORTED_MEDIUMS
        } ?: "বাংলা"

        val profile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = board,
            classLevel = validClass,
            subject = validSubject,
            medium = medium,
            academicYear = academicYear,
            examinationType = validExam,
            examinationMode = validMode
        )

        val isModified = abs(examInfo.fullMarks - profile.totalMarks.toDouble()) > 0.001
        val eval = evaluateProfileVerification(profile, isModifiedByUser = isModified)

        return BoardExamConfigurationState(
            board = board,
            classLevel = validClass,
            academicYear = academicYear,
            examinationMode = validMode,
            examinationType = validExam,
            subject = validSubject,
            medium = medium,
            resolvedProfile = profile,
            verificationEvaluation = eval
        )
    }

    /**
     * Step 1 in Hierarchy: Board selection.
     * Re-validates Class, Mode, Exam Type, Subject, and Pattern Profile.
     * Resets any dependent field that is invalid for the newly selected Board.
     */
    fun onBoardSelected(
        current: BoardExamConfigurationState,
        newBoard: WbEducationBoard
    ): BoardExamConfigurationState {
        val allowedClasses = getAllowedClassesForBoard(newBoard)
        val nextClass = if (current.classLevel in allowedClasses) {
            current.classLevel
        } else {
            defaultClassForBoard(newBoard)
        }
        return rebuildValidatedState(
            board = newBoard,
            classLevel = nextClass,
            academicYear = current.academicYear,
            preferredMode = current.examinationMode,
            preferredExamType = current.examinationType,
            preferredSubject = current.subject,
            medium = current.medium
        )
    }

    /**
     * Step 2 in Hierarchy: Class selection.
     * Strictly validates that [newClass] is allowed for [current.board].
     * Re-validates Mode, Exam Type, Subject, and Pattern Profile.
     */
    fun onClassSelected(
        current: BoardExamConfigurationState,
        newClass: WbClassLevel
    ): BoardExamConfigurationState {
        require(isValidBoardClassCombination(current.board, newClass)) {
            "অবৈধ বোর্ড ও শ্রেণি সমন্বয়: ${current.board.shortName} বোর্ডে ${newClass.labelBn} নির্বাচন করা যাবে না।"
        }
        return rebuildValidatedState(
            board = current.board,
            classLevel = newClass,
            academicYear = current.academicYear,
            preferredMode = current.examinationMode,
            preferredExamType = current.examinationType,
            preferredSubject = current.subject,
            medium = current.medium
        )
    }

    /**
     * Step 3 in Hierarchy: Academic Year selection.
     */
    fun onAcademicYearSelected(
        current: BoardExamConfigurationState,
        newAcademicYear: String
    ): BoardExamConfigurationState {
        val validYear = newAcademicYear.trim().takeIf {
            it in WestBengalBoardPatternCatalog.SUPPORTED_ACADEMIC_YEARS
        } ?: WestBengalBoardPatternCatalog.DEFAULT_ACADEMIC_YEAR
        return rebuildValidatedState(
            board = current.board,
            classLevel = current.classLevel,
            academicYear = validYear,
            preferredMode = current.examinationMode,
            preferredExamType = current.examinationType,
            preferredSubject = current.subject,
            medium = current.medium
        )
    }

    /**
     * Step 4a in Hierarchy: Examination Mode selection (Summative / Semester / Legacy Annual / Custom).
     */
    fun onExaminationModeSelected(
        current: BoardExamConfigurationState,
        newMode: WbExaminationMode
    ): BoardExamConfigurationState {
        val allowedModes = WestBengalBoardPatternCatalog.getAllowedExaminationModes(current.board, current.classLevel)
        require(newMode in allowedModes) {
            "অবৈধ পরীক্ষা পদ্ধতি: ${newMode.labelBn} বর্তমান বোর্ড (${current.board.shortName}) ও শ্রেণির (${current.classLevel.labelBn}) জন্য প্রযোজ্য নয়।"
        }
        return rebuildValidatedState(
            board = current.board,
            classLevel = current.classLevel,
            academicYear = current.academicYear,
            preferredMode = newMode,
            preferredExamType = current.examinationType,
            preferredSubject = current.subject,
            medium = current.medium
        )
    }

    /**
     * Step 4b in Hierarchy: Examination Type selection.
     * Strictly validates that [newExamType] belongs to [WestBengalBoardPatternCatalog.getAllowedExaminationTypes].
     */
    fun onExaminationTypeSelected(
        current: BoardExamConfigurationState,
        newExamType: String
    ): BoardExamConfigurationState {
        require(
            isValidExamTypeForBoardAndClass(
                board = current.board,
                classLevel = current.classLevel,
                examinationMode = current.examinationMode,
                examinationType = newExamType
            )
        ) {
            "অবৈধ পরীক্ষা ও শ্রেণি সমন্বয়: '$newExamType' পরীক্ষাটি ${current.classLevel.labelBn} (${current.board.shortName})-এর জন্য বৈধ নয়।"
        }
        return rebuildValidatedState(
            board = current.board,
            classLevel = current.classLevel,
            academicYear = current.academicYear,
            preferredMode = current.examinationMode,
            preferredExamType = newExamType,
            preferredSubject = current.subject,
            medium = current.medium
        )
    }

    /**
     * Step 5 in Hierarchy: Subject selection.
     * Validates subject for the active class and immediately resets/recomputes the board pattern profile.
     */
    fun onSubjectSelected(
        current: BoardExamConfigurationState,
        newSubject: String
    ): BoardExamConfigurationState {
        val allowedSubjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(current.classLevel)
        require(allowedSubjects.any { it.equals(newSubject.trim(), ignoreCase = true) }) {
            "অবৈধ বিষয়: '$newSubject' বিষয়টি ${current.classLevel.labelBn}-এর অনুমোদিত তালিকায় নেই।"
        }
        return rebuildValidatedState(
            board = current.board,
            classLevel = current.classLevel,
            academicYear = current.academicYear,
            preferredMode = current.examinationMode,
            preferredExamType = current.examinationType,
            preferredSubject = newSubject,
            medium = current.medium
        )
    }

    /**
     * Step 6 in Hierarchy: Medium selection.
     */
    fun onMediumSelected(
        current: BoardExamConfigurationState,
        newMedium: String
    ): BoardExamConfigurationState {
        val validMedium = newMedium.trim().takeIf {
            it in WestBengalBoardPatternCatalog.SUPPORTED_MEDIUMS
        } ?: "বাংলা"
        return rebuildValidatedState(
            board = current.board,
            classLevel = current.classLevel,
            academicYear = current.academicYear,
            preferredMode = current.examinationMode,
            preferredExamType = current.examinationType,
            preferredSubject = current.subject,
            medium = validMedium
        )
    }

    private fun rebuildValidatedState(
        board: WbEducationBoard,
        classLevel: WbClassLevel,
        academicYear: String,
        preferredMode: WbExaminationMode,
        preferredExamType: String,
        preferredSubject: String,
        medium: String
    ): BoardExamConfigurationState {
        val allowedModes = WestBengalBoardPatternCatalog.getAllowedExaminationModes(board, classLevel)
        val validMode = if (preferredMode in allowedModes) preferredMode else allowedModes.first()

        val allowedExams = WestBengalBoardPatternCatalog.getAllowedExaminationTypes(board, classLevel, validMode)
        val validExam = allowedExams.find { it.equals(preferredExamType.trim(), ignoreCase = true) }
            ?: allowedExams.first()

        val allowedSubjects = WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(classLevel)
        val validSubject = allowedSubjects.find { it.equals(preferredSubject.trim(), ignoreCase = true) }
            ?: allowedSubjects.first()

        val profile = WestBengalBoardPatternCatalog.buildPatternProfile(
            board = board,
            classLevel = classLevel,
            subject = validSubject,
            medium = medium,
            academicYear = academicYear,
            examinationType = validExam,
            examinationMode = validMode
        )
        val evaluation = evaluateProfileVerification(profile, isModifiedByUser = false)

        return BoardExamConfigurationState(
            board = board,
            classLevel = classLevel,
            academicYear = academicYear,
            examinationMode = validMode,
            examinationType = validExam,
            subject = validSubject,
            medium = medium,
            resolvedProfile = profile,
            verificationEvaluation = evaluation
        )
    }

    private fun defaultClassForBoard(board: WbEducationBoard): WbClassLevel {
        return when (board) {
            WbEducationBoard.WBBPE -> WbClassLevel.CLASS_IV
            WbEducationBoard.WBBSE -> WbClassLevel.CLASS_X
            WbEducationBoard.WBCHSE -> WbClassLevel.CLASS_XII
            WbEducationBoard.CUSTOM -> WbClassLevel.CLASS_X
        }
    }

    /**
     * Applies a validated [BoardPatternProfile] to [ExamHeaderInfo], preserving user-authored
     * institution name, logo, date, chapter, set code, and candidate header box settings.
     */
    fun applyProfileToExamHeaderInfo(
        currentInfo: ExamHeaderInfo,
        profile: BoardPatternProfile,
        isModifiedByUser: Boolean = false
    ): ExamHeaderInfo {
        val eval = evaluateProfileVerification(profile, isModifiedByUser = isModifiedByUser)
        val wbchseMeta = if (profile.board.equals("WBCHSE", ignoreCase = true)) {
            WestBengalBoardPatternCatalog.findWbchseSubjectMetadata(profile.subject)
        } else null

        val resolvedSubjectCode = wbchseMeta?.subjectCode ?: currentInfo.subjectCode
        val passMarksDefault = (profile.totalMarks * 0.30).toInt().toDouble()

        return currentInfo.copy(
            examTitle = "${profile.examinationType} - ${profile.academicYear}",
            examType = profile.examinationType,
            className = profile.classLevel,
            subjectName = profile.subject,
            subjectCode = resolvedSubjectCode,
            durationText = profile.durationText,
            fullMarks = profile.totalMarks.toDouble(),
            passMarks = passMarksDefault,
            boardName = if (eval.requiresCustomFallback) WbEducationBoard.CUSTOM.shortName else profile.board,
            medium = profile.medium,
            academicYear = profile.academicYear,
            examinationMode = profile.examinationMode.id,
            patternVerificationStatus = eval.badgeLabel,
            patternSourceReference = profile.sourceReference,
            isOmrOptional = profile.isOmrOptional
        )
    }

    /**
     * If the user manually changes fullMarks, durationText, className, subjectName, or examType
     * away from the active [BoardPatternProfile], downgrades verification status to
     * "Custom Model Pattern — Official Pattern Not Verified" so a modified pattern is NEVER
     * presented as an official board pattern.
     */
    fun enforceCustomBadgeOnManualModification(
        updatedInfo: ExamHeaderInfo,
        referenceProfile: BoardPatternProfile?
    ): ExamHeaderInfo {
        if (referenceProfile == null) {
            return updatedInfo.copy(
                patternVerificationStatus = UNVERIFIED_CUSTOM_BADGE_TEXT
            )
        }
        val marksChanged = abs(updatedInfo.fullMarks - referenceProfile.totalMarks.toDouble()) > 0.001
        val durationChanged = updatedInfo.durationText.trim() != referenceProfile.durationText.trim()
        val classChanged = updatedInfo.className.trim() != referenceProfile.classLevel.trim()
        val subjectChanged = updatedInfo.subjectName.trim() != referenceProfile.subject.trim()
        val examChanged = updatedInfo.examType.trim() != referenceProfile.examinationType.trim()

        return if (marksChanged || durationChanged || classChanged || subjectChanged || examChanged) {
            updatedInfo.copy(
                patternVerificationStatus = UNVERIFIED_CUSTOM_BADGE_TEXT
            )
        } else {
            val eval = evaluateProfileVerification(referenceProfile, isModifiedByUser = false)
            updatedInfo.copy(
                patternVerificationStatus = eval.badgeLabel
            )
        }
    }

    /**
     * Validates optional question parameters (Attempt Count vs Total Given vs Available Marks vs Section Target Marks).
     */
    fun validateOptionalQuestionBlueprint(
        sectionTitle: String,
        totalQuestionsGiven: Int,
        compulsoryAttemptCount: Int,
        marksPerQuestion: Double,
        expectedSectionMarks: Double
    ): OptionalQuestionValidationResult {
        if (compulsoryAttemptCount <= 0) {
            return OptionalQuestionValidationResult(
                isValid = false,
                totalQuestionsGiven = totalQuestionsGiven,
                compulsoryAttemptCount = compulsoryAttemptCount,
                optionalExtraCount = totalQuestionsGiven - compulsoryAttemptCount,
                availableMarks = totalQuestionsGiven * marksPerQuestion,
                countedSectionMarks = 0.0,
                messageBn = "❌ '$sectionTitle': আবশ্যিক প্রশ্নের সংখ্যা (Attempt Count) কমপক্ষে ১ হতে হবে।"
            )
        }
        if (totalQuestionsGiven < compulsoryAttemptCount) {
            return OptionalQuestionValidationResult(
                isValid = false,
                totalQuestionsGiven = totalQuestionsGiven,
                compulsoryAttemptCount = compulsoryAttemptCount,
                optionalExtraCount = totalQuestionsGiven - compulsoryAttemptCount,
                availableMarks = totalQuestionsGiven * marksPerQuestion,
                countedSectionMarks = compulsoryAttemptCount * marksPerQuestion,
                messageBn = "❌ '$sectionTitle': মোট প্রদত্ত প্রশ্ন (${toBengaliNumber(totalQuestionsGiven)}টি) আবশ্যিক উত্তর সংখ্যার (${toBengaliNumber(compulsoryAttemptCount)}টি) চেয়ে কম হতে পারে না।"
            )
        }
        if (marksPerQuestion <= 0.0) {
            return OptionalQuestionValidationResult(
                isValid = false,
                totalQuestionsGiven = totalQuestionsGiven,
                compulsoryAttemptCount = compulsoryAttemptCount,
                optionalExtraCount = totalQuestionsGiven - compulsoryAttemptCount,
                availableMarks = 0.0,
                countedSectionMarks = 0.0,
                messageBn = "❌ '$sectionTitle': প্রতিটি প্রশ্নের মান ০-এর বেশি হতে হবে।"
            )
        }

        val availableMarks = totalQuestionsGiven * marksPerQuestion
        val countedMarks = compulsoryAttemptCount * marksPerQuestion
        val optionalCount = totalQuestionsGiven - compulsoryAttemptCount
        val matchesExpected = abs(countedMarks - expectedSectionMarks) < 0.001 && availableMarks >= countedMarks

        val msg = if (matchesExpected) {
            "✅ '$sectionTitle': মোট ${toBengaliNumber(totalQuestionsGiven)}টি প্রশ্ন (বিকল্প ${toBengaliNumber(optionalCount)}টি), উত্তর দিতে হবে ${toBengaliNumber(compulsoryAttemptCount)}টি × ${formatMarksBengali(marksPerQuestion)} = ${formatMarksBengali(countedMarks)} নম্বর (মোট প্রদত্ত মান: ${formatMarksBengali(availableMarks)})।"
        } else {
            "❌ '$sectionTitle': আবশ্যিক প্রশ্নের মান (${formatMarksBengali(countedMarks)}) নির্ধারিত বিভাগীয় নম্বরের (${formatMarksBengali(expectedSectionMarks)}) সঙ্গে মিলছে না।"
        }

        return OptionalQuestionValidationResult(
            isValid = matchesExpected,
            totalQuestionsGiven = totalQuestionsGiven,
            compulsoryAttemptCount = compulsoryAttemptCount,
            optionalExtraCount = optionalCount,
            availableMarks = availableMarks,
            countedSectionMarks = countedMarks,
            messageBn = msg
        )
    }

    /**
     * Validates an entire [QuestionPaperDocument] against its configured Full Marks and optional [BoardPatternProfile]
     * before Save / PDF Generate.
     */
    fun validatePaperBoardAndMarksSafety(
        document: QuestionPaperDocument,
        referenceProfile: BoardPatternProfile? = null
    ): PaperBoardSafetyValidationResult {
        val errors = mutableListOf<String>()
        val sectionResults = mutableListOf<OptionalQuestionValidationResult>()

        var totalEffectiveMarks = 0.0
        var totalAvailableMarks = 0.0

        document.sections.forEachIndexed { index, sec ->
            val blueprint = referenceProfile?.sectionBlueprints?.getOrNull(index)
            val compulsoryCount = sec.compulsoryQuestionCount.takeIf { it > 0 }
                ?: blueprint?.compulsoryQuestionsToAnswer ?: 0

            val available = sec.questions.sumOf { it.marks }
            val effective = sec.sectionTotalMarks()
            totalAvailableMarks += available
            totalEffectiveMarks += effective

            val isSecValid = if (sec.compulsoryQuestionCount > 0 && sec.questions.isNotEmpty()) {
                if (sec.questions.size < sec.compulsoryQuestionCount) {
                    errors.add(
                        "⚠️ '${sec.title}': আবশ্যিক উত্তর সংখ্যা ${toBengaliNumber(sec.compulsoryQuestionCount)}টি, কিন্তু প্রশ্ন যুক্ত হয়েছে ${toBengaliNumber(sec.questions.size)}টি।"
                    )
                    false
                } else {
                    true
                }
            } else {
                true
            }

            sectionResults.add(
                OptionalQuestionValidationResult(
                    isValid = isSecValid,
                    totalQuestionsGiven = sec.questions.size,
                    compulsoryAttemptCount = if (compulsoryCount > 0) compulsoryCount else sec.questions.size,
                    optionalExtraCount = (sec.questions.size - compulsoryCount).coerceAtLeast(0),
                    availableMarks = available,
                    countedSectionMarks = effective,
                    messageBn = "${sec.title}: গণনাযোগ্য নম্বর ${formatMarksBengali(effective)} (মোট প্রদত্ত প্রশ্নের মান ${formatMarksBengali(available)})"
                )
            )
        }

        val diff = totalEffectiveMarks - document.examInfo.fullMarks
        val isMatched = abs(diff) < 0.001
        if (!isMatched) {
            errors.add(
                if (diff < 0) {
                    "❌ পূর্ণমান (${formatMarksBengali(document.examInfo.fullMarks)}) এবং বিভাগগুলোর মোট নম্বরের (${formatMarksBengali(totalEffectiveMarks)}) মধ্যে ${formatMarksBengali(abs(diff))} নম্বরের ঘাটতি রয়েছে।"
                } else {
                    "❌ পূর্ণমান (${formatMarksBengali(document.examInfo.fullMarks)}) অপেক্ষা বিভাগগুলোর মোট নম্বর (${formatMarksBengali(totalEffectiveMarks)}) ${formatMarksBengali(diff)} বেশি হয়েছে।"
                }
            )
        }

        val matchesReferenceProfile = referenceProfile != null &&
            referenceProfile.isProfileMarksMathValid() &&
            abs(document.examInfo.fullMarks - referenceProfile.totalMarks.toDouble()) < 0.001 &&
            document.sections.size == referenceProfile.sectionBlueprints.size &&
            isMatched &&
            errors.isEmpty()

        val eval = if (referenceProfile != null) {
            evaluateProfileVerification(referenceProfile, isModifiedByUser = !matchesReferenceProfile)
        } else {
            null
        }

        val badge = if (matchesReferenceProfile && eval?.effectiveStatus == PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK) {
            VERIFIED_BADGE_TEXT
        } else {
            UNVERIFIED_CUSTOM_BADGE_TEXT
        }

        return PaperBoardSafetyValidationResult(
            isTotalMatched = isMatched,
            areAllSectionsValid = errors.isEmpty(),
            canProceedAsVerifiedBoardPattern = badge == VERIFIED_BADGE_TEXT,
            configuredFullMarks = document.examInfo.fullMarks,
            calculatedEffectiveMarks = totalEffectiveMarks,
            totalAvailableMarksWithOptionals = totalAvailableMarks,
            effectiveVerificationBadge = badge,
            sectionValidationResults = sectionResults,
            validationErrorsBn = errors
        )
    }

    /**
     * Merges a [BoardPatternProfile]'s [SectionBlueprint] list into the working paper's existing sections
     * WITHOUT losing a single existing question or answer!
     * - Updates titles, subtitles (marks formula), instructions, and compulsoryQuestionCount of matching sections.
     * - Appends new sections if the profile has more sections than currently exist.
     * - Retains any extra user sections that contain questions so zero questions are ever lost.
     */
    fun mergeProfileSectionsPreservingQuestions(
        existingSections: List<QuestionSection>,
        profile: BoardPatternProfile
    ): List<QuestionSection> {
        val blueprints = profile.sectionBlueprints
        if (blueprints.isEmpty()) return existingSections

        val result = mutableListOf<QuestionSection>()
        val maxLen = maxOf(existingSections.size, blueprints.size)

        for (i in 0 until maxLen) {
            val existing = existingSections.getOrNull(i)
            val bp = blueprints.getOrNull(i)

            when {
                existing != null && bp != null -> {
                    val subtitleText = "${toBengaliNumber(bp.compulsoryQuestionsToAnswer)} × ${toBengaliNumber(bp.marksPerQuestion)} = ${toBengaliNumber(bp.sectionTotalMarks)}"
                    result.add(
                        existing.copy(
                            title = bp.sectionTitle,
                            subtitle = subtitleText,
                            instruction = bp.instructionBn,
                            compulsoryQuestionCount = bp.compulsoryQuestionsToAnswer,
                            marksPerQuestionHint = bp.marksPerQuestion.toDouble()
                        )
                    )
                }
                existing == null && bp != null -> {
                    val subtitleText = "${toBengaliNumber(bp.compulsoryQuestionsToAnswer)} × ${toBengaliNumber(bp.marksPerQuestion)} = ${toBengaliNumber(bp.sectionTotalMarks)}"
                    result.add(
                        QuestionSection(
                            id = bp.sectionId,
                            title = bp.sectionTitle,
                            subtitle = subtitleText,
                            instruction = bp.instructionBn,
                            questions = emptyList(),
                            compulsoryQuestionCount = bp.compulsoryQuestionsToAnswer,
                            marksPerQuestionHint = bp.marksPerQuestion.toDouble()
                        )
                    )
                }
                existing != null && bp == null -> {
                    // Preserve the section if it has any user-authored questions!
                    if (existing.questions.isNotEmpty()) {
                        result.add(existing)
                    }
                }
            }
        }

        if (result.isEmpty()) {
            return existingSections
        }
        return result
    }
}
