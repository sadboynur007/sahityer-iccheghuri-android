package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * PHASE 2 — West Bengal Board Pattern Profile & Class I–XII Complete Mapping Catalog.
 *
 * Strictly enforces:
 * 1. Explicit separation between `VERIFIED_BOARD_FRAMEWORK` and `CUSTOM_UNVERIFIED`
 *    ("Custom Model Pattern — Official Pattern Not Verified").
 * 2. Complete Class I–XII mapping across WBBPE, WBBSE, WBCHSE, and Custom School patterns.
 * 3. Separate Class V mapping vs Class VI–VIII mapping under WBBSE.
 * 4. Strict separation of Class IX Annual Examination vs Class X Selection Test vs Class X Madhyamik Examination.
 * 5. Strict separation of Class XI (Semester I & II) vs Class XII (Semester III & IV) under WBCHSE.
 * 6. Support for Project-Based (80+20 -> 40+40), Practical-Based (70+30 -> 35+35),
 *    50+50 (25+25), and Vocational (50+50 -> 25+25) subjects with expandable official Subject Sets & Codes.
 * 7. Separate Examination Modes for WBCHSE Current Semester System vs Legacy Annual System,
 *    with optional OMR and flexible allowed question types in Semester I/III.
 */

enum class PatternVerificationStatus(
    val id: String,
    val displayText: String,
    val badgeTextBn: String
) {
    VERIFIED_BOARD_FRAMEWORK(
        id = "VERIFIED_BOARD_FRAMEWORK",
        displayText = "Verified Board Evaluation Framework",
        badgeTextBn = "বোর্ড অনুমোদিত পূর্ণমান ও মূল্যায়ন কাঠামো (Verified Framework)"
    ),
    CUSTOM_UNVERIFIED(
        id = "CUSTOM_UNVERIFIED",
        displayText = "Custom Model Pattern — Official Pattern Not Verified",
        badgeTextBn = "Custom Model Pattern — Official Pattern Not Verified"
    );

    companion object {
        const val UNVERIFIED_REQUIRED_LABEL = "Custom Model Pattern — Official Pattern Not Verified"

        fun fromIdOrLabel(raw: String?): PatternVerificationStatus {
            if (raw.isNullOrBlank()) return CUSTOM_UNVERIFIED
            return entries.find {
                it.id.equals(raw.trim(), ignoreCase = true) ||
                    it.displayText.equals(raw.trim(), ignoreCase = true)
            } ?: CUSTOM_UNVERIFIED
        }
    }
}

enum class WbEducationBoard(
    val id: String,
    val shortName: String,
    val fullNameBn: String,
    val fullNameEn: String,
    val officialWebsite: String
) {
    WBBPE(
        id = "WBBPE",
        shortName = "WBBPE",
        fullNameBn = "পশ্চিমবঙ্গ প্রাথমিক শিক্ষা পর্ষদ (WBBPE)",
        fullNameEn = "West Bengal Board of Primary Education",
        officialWebsite = "https://wbbpe.wb.gov.in/"
    ),
    WBBSE(
        id = "WBBSE",
        shortName = "WBBSE",
        fullNameBn = "পশ্চিমবঙ্গ মধ্যশিক্ষা পর্ষদ (WBBSE)",
        fullNameEn = "West Bengal Board of Secondary Education",
        officialWebsite = "https://wbbse.wb.gov.in/"
    ),
    WBCHSE(
        id = "WBCHSE",
        shortName = "WBCHSE",
        fullNameBn = "পশ্চিমবঙ্গ উচ্চমাধ্যমিক শিক্ষা সংসদ (WBCHSE)",
        fullNameEn = "West Bengal Council of Higher Secondary Education",
        officialWebsite = "https://wbchse.wb.gov.in/download-centre/"
    ),
    CUSTOM(
        id = "CUSTOM",
        shortName = "CUSTOM",
        fullNameBn = "কাস্টম / বিদ্যালয় নিজস্ব কাঠামো",
        fullNameEn = "Custom / School Internal Assessment",
        officialWebsite = "School / Institution Internal Assessment"
    );

    companion object {
        fun fromId(id: String?): WbEducationBoard {
            if (id.isNullOrBlank()) return WBBSE
            return entries.find {
                it.id.equals(id.trim(), ignoreCase = true) ||
                    it.shortName.equals(id.trim(), ignoreCase = true)
            } ?: CUSTOM
        }
    }
}

enum class WbClassLevel(
    val classNumber: Int,
    val romanNumeral: String,
    val labelBn: String,
    val labelEn: String,
    val primaryBoard: WbEducationBoard,
    val stageNameBn: String
) {
    CLASS_I(1, "I", "প্রথম শ্রেণি (Class I)", "Class I", WbEducationBoard.WBBPE, "প্রাথমিক স্তর (Primary)"),
    CLASS_II(2, "II", "দ্বিতীয় শ্রেণি (Class II)", "Class II", WbEducationBoard.WBBPE, "প্রাথমিক স্তর (Primary)"),
    CLASS_III(3, "III", "তৃতীয় শ্রেণি (Class III)", "Class III", WbEducationBoard.WBBPE, "প্রাথমিক স্তর (Primary)"),
    CLASS_IV(4, "IV", "চতুর্থ শ্রেণি (Class IV)", "Class IV", WbEducationBoard.WBBPE, "প্রাথমিক স্তর (Primary)"),
    CLASS_V(5, "V", "পঞ্চম শ্রেণি (Class V)", "Class V", WbEducationBoard.WBBSE, "উচ্চ প্রাথমিক স্তর (Upper Primary - Class V)"),
    CLASS_VI(6, "VI", "ষষ্ঠ শ্রেণি (Class VI)", "Class VI", WbEducationBoard.WBBSE, "উচ্চ প্রাথমিক স্তর (Upper Primary)"),
    CLASS_VII(7, "VII", "সপ্তম শ্রেণি (Class VII)", "Class VII", WbEducationBoard.WBBSE, "উচ্চ প্রাথমিক স্তর (Upper Primary)"),
    CLASS_VIII(8, "VIII", "অষ্টম শ্রেণি (Class VIII)", "Class VIII", WbEducationBoard.WBBSE, "উচ্চ প্রাথমিক স্তর (Upper Primary)"),
    CLASS_IX(9, "IX", "নবম শ্রেণি (Class IX)", "Class IX", WbEducationBoard.WBBSE, "মাধ্যমিক স্তর (Secondary - Class IX)"),
    CLASS_X(10, "X", "দশম শ্রেণি (Class X)", "Class X", WbEducationBoard.WBBSE, "মাধ্যমিক স্তর (Secondary - Class X)"),
    CLASS_XI(11, "XI", "একাদশ শ্রেণি (Class XI)", "Class XI", WbEducationBoard.WBCHSE, "উচ্চমাধ্যমিক স্তর (Higher Secondary - Class XI)"),
    CLASS_XII(12, "XII", "দ্বাদশ শ্রেণি (Class XII)", "Class XII", WbEducationBoard.WBCHSE, "উচ্চমাধ্যমিক স্তর (Higher Secondary - Class XII)");

    companion object {
        fun fromAnyString(raw: String?): WbClassLevel? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            return entries.find {
                it.labelBn.equals(trimmed, ignoreCase = true) ||
                    it.labelEn.equals(trimmed, ignoreCase = true) ||
                    it.romanNumeral.equals(trimmed, ignoreCase = true) ||
                    it.classNumber.toString() == trimmed ||
                    it.labelBn.startsWith(trimmed)
            }
        }
    }
}

enum class WbExaminationMode(
    val id: String,
    val labelBn: String,
    val descriptionBn: String
) {
    STANDARD_SUMMATIVE(
        id = "STANDARD_SUMMATIVE",
        labelBn = "পর্যায়ক্রমিক মূল্যায়ন ও বোর্ড কাঠামো (Summative / Board System)",
        descriptionBn = "WBBPE এবং WBBSE-এর বর্তমান পর্যায়ক্রমিক ও বার্ষিক/মাধ্যমিক কাঠামো"
    ),
    SEMESTER_SYSTEM(
        id = "SEMESTER_SYSTEM",
        labelBn = "বর্তমান সেমিস্টার পদ্ধতি (WBCHSE Semester System I–IV)",
        descriptionBn = "একাদশ (Semester I ও II) এবং দ্বাদশ (Semester III ও IV) শ্রেণির বর্তমান সেমিস্টার কাঠামো"
    ),
    LEGACY_ANNUAL_SYSTEM(
        id = "LEGACY_ANNUAL_SYSTEM",
        labelBn = "বার্ষিক / পূর্ণাঙ্গ পরীক্ষা পদ্ধতি (Annual / Full Paper System)",
        descriptionBn = "উচ্চমাধ্যমিকের পূর্ণাঙ্গ (৭০/৮০/৫০ নম্বর) বার্ষিক বা টেস্ট পরীক্ষার কাঠামো"
    ),
    CUSTOM_MODE(
        id = "CUSTOM_MODE",
        labelBn = "কাস্টম পরীক্ষা পদ্ধতি (Custom Mode)",
        descriptionBn = "বিদ্যালয় বা শিক্ষকের নিজস্ব কাস্টম প্রশ্নপত্র কাঠামো"
    );

    companion object {
        fun fromId(id: String?): WbExaminationMode =
            entries.find { it.id.equals(id?.trim(), ignoreCase = true) } ?: STANDARD_SUMMATIVE
    }
}

enum class WbchseSubjectCategory(
    val id: String,
    val labelBn: String,
    val annualTheoryMarks: Int,
    val annualPracticalOrProjectMarks: Int,
    val oddSemesterMarks: Int,
    val evenSemesterMarks: Int
) {
    PROJECT_BASED_80_20(
        id = "PROJECT_BASED_80_20",
        labelBn = "প্রজেক্ট-ভিত্তিক বিষয় (৮০ তত্ত্ব + ২০ প্রজেক্ট | প্রতি সেমিস্টার ৪০)",
        annualTheoryMarks = 80,
        annualPracticalOrProjectMarks = 20,
        oddSemesterMarks = 40,
        evenSemesterMarks = 40
    ),
    PRACTICAL_BASED_70_30(
        id = "PRACTICAL_BASED_70_30",
        labelBn = "ব্যবহারিক/ল্যাব-ভিত্তিক বিষয় (৭০ তত্ত্ব + ৩০ ব্যবহারিক | প্রতি সেমিস্টার ৩৫)",
        annualTheoryMarks = 70,
        annualPracticalOrProjectMarks = 30,
        oddSemesterMarks = 35,
        evenSemesterMarks = 35
    ),
    FIFTY_FIFTY_50_50(
        id = "FIFTY_FIFTY_50_50",
        labelBn = "৫০+৫০ তত্ত্ব ও ব্যবহারিক বিষয় (৫০ তত্ত্ব + ৫০ ব্যবহারিক | প্রতি সেমিস্টার ২৫)",
        annualTheoryMarks = 50,
        annualPracticalOrProjectMarks = 50,
        oddSemesterMarks = 25,
        evenSemesterMarks = 25
    ),
    VOCATIONAL_50_50(
        id = "VOCATIONAL_50_50",
        labelBn = "বৃত্তিমূলক বিষয় / Vocational (৫০ তত্ত্ব + ৫০ ব্যবহারিক | প্রতি সেমিস্টার ২৫)",
        annualTheoryMarks = 50,
        annualPracticalOrProjectMarks = 50,
        oddSemesterMarks = 25,
        evenSemesterMarks = 25
    );

    companion object {
        fun fromId(id: String?): WbchseSubjectCategory =
            entries.find { it.id.equals(id?.trim(), ignoreCase = true) } ?: PROJECT_BASED_80_20
    }
}

data class WbchseSubjectMetadata(
    val subjectNameBn: String,
    val subjectNameEn: String,
    val subjectCode: String,
    val subjectSet: String,
    val category: WbchseSubjectCategory
) {
    val annualTheoryMarks: Int get() = category.annualTheoryMarks
    val annualPracticalOrProjectMarks: Int get() = category.annualPracticalOrProjectMarks
    val oddSemesterMarks: Int get() = category.oddSemesterMarks
    val evenSemesterMarks: Int get() = category.evenSemesterMarks
}

/**
 * SectionBlueprint with strict mathematical validation of:
 * - totalQuestionsGiven (মোট প্রদত্ত প্রশ্ন)
 * - compulsoryQuestionsToAnswer (বাধ্যতামূলক উত্তর দিতে হবে)
 * - optionalExtraQuestions (ঐচ্ছিক অতিরিক্ত প্রশ্ন)
 * - marksPerQuestion (প্রতিটি প্রশ্নের নম্বর)
 * - sectionTotalMarks (বিভাগের মোট নম্বর = compulsoryQuestionsToAnswer * marksPerQuestion)
 */
data class SectionBlueprint(
    val sectionId: String,
    val sectionTitle: String,
    val questionTypeLabelBn: String,
    val totalQuestionsGiven: Int,
    val compulsoryQuestionsToAnswer: Int,
    val optionalExtraQuestions: Int,
    val marksPerQuestion: Int,
    val sectionTotalMarks: Int,
    val instructionBn: String
) {
    fun isSectionMathValid(): Boolean {
        if (compulsoryQuestionsToAnswer <= 0) return false
        if (optionalExtraQuestions < 0) return false
        if (totalQuestionsGiven != compulsoryQuestionsToAnswer + optionalExtraQuestions) return false
        if (marksPerQuestion <= 0) return false
        if (sectionTotalMarks != compulsoryQuestionsToAnswer * marksPerQuestion) return false
        return true
    }

    fun toQuestionSection(): QuestionSection {
        val subtitleText = "${toBengaliNumber(compulsoryQuestionsToAnswer)} × ${toBengaliNumber(marksPerQuestion)} = ${toBengaliNumber(sectionTotalMarks)}"
        return QuestionSection(
            id = sectionId,
            title = sectionTitle,
            subtitle = subtitleText,
            instruction = instructionBn,
            questions = emptyList()
        )
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("sectionId", sectionId)
            put("sectionTitle", sectionTitle)
            put("questionTypeLabelBn", questionTypeLabelBn)
            put("totalQuestionsGiven", totalQuestionsGiven)
            put("compulsoryQuestionsToAnswer", compulsoryQuestionsToAnswer)
            put("optionalExtraQuestions", optionalExtraQuestions)
            put("marksPerQuestion", marksPerQuestion)
            put("sectionTotalMarks", sectionTotalMarks)
            put("instructionBn", instructionBn)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): SectionBlueprint {
            val compulsory = obj.optInt("compulsoryQuestionsToAnswer", 1).coerceAtLeast(1)
            val optional = obj.optInt("optionalExtraQuestions", 0).coerceAtLeast(0)
            val totalGiven = obj.optInt("totalQuestionsGiven", compulsory + optional)
            val marksPerQ = obj.optInt("marksPerQuestion", 1).coerceAtLeast(1)
            val secTotal = obj.optInt("sectionTotalMarks", compulsory * marksPerQ)
            return SectionBlueprint(
                sectionId = obj.optString("sectionId", "sec_1"),
                sectionTitle = obj.optString("sectionTitle", "বিভাগ — ক"),
                questionTypeLabelBn = obj.optString("questionTypeLabelBn", "বহুনির্বাচনি প্রশ্ন"),
                totalQuestionsGiven = totalGiven,
                compulsoryQuestionsToAnswer = compulsory,
                optionalExtraQuestions = optional,
                marksPerQuestion = marksPerQ,
                sectionTotalMarks = secTotal,
                instructionBn = obj.optString("instructionBn", "সকল প্রশ্নের উত্তর দাও।")
            )
        }
    }
}

/**
 * BoardPatternProfile containing all 16 mandatory fields from Approval Gate 2 Part A:
 * 1. profileId
 * 2. board
 * 3. classLevel
 * 4. subject
 * 5. medium
 * 6. academicYear
 * 7. examinationType
 * 8. subjectCategory
 * 9. totalMarks (Int)
 * 10. durationText
 * 11. sectionBlueprints
 * 12. allowedQuestionTypes
 * 13. marksDistributionSummaryBn
 * 14. sourceReference
 * 15. verificationStatus (PatternVerificationStatus enum)
 * 16. lastVerifiedDate
 */
data class BoardPatternProfile(
    val profileId: String,
    val board: String,
    val classLevel: String,
    val subject: String,
    val medium: String,
    val academicYear: String,
    val examinationType: String,
    val subjectCategory: String,
    val totalMarks: Int,
    val durationText: String,
    val sectionBlueprints: List<SectionBlueprint>,
    val allowedQuestionTypes: List<String>,
    val marksDistributionSummaryBn: String,
    val sourceReference: String,
    val verificationStatus: PatternVerificationStatus,
    val lastVerifiedDate: String,
    val examinationMode: WbExaminationMode = WbExaminationMode.STANDARD_SUMMATIVE,
    val isOmrOptional: Boolean = true
) {
    fun isProfileMarksMathValid(): Boolean {
        if (totalMarks <= 0) return false
        if (sectionBlueprints.isEmpty()) return false
        if (!sectionBlueprints.all { it.isSectionMathValid() }) return false
        val sumOfSections = sectionBlueprints.sumOf { it.sectionTotalMarks }
        return sumOfSections == totalMarks
    }

    fun hasRequiredMetadata(): Boolean {
        return profileId.isNotBlank() &&
            board.isNotBlank() &&
            classLevel.isNotBlank() &&
            subject.isNotBlank() &&
            medium.isNotBlank() &&
            academicYear.isNotBlank() &&
            examinationType.isNotBlank() &&
            sourceReference.isNotBlank() &&
            lastVerifiedDate.isNotBlank()
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("profileId", profileId)
            put("board", board)
            put("classLevel", classLevel)
            put("subject", subject)
            put("medium", medium)
            put("academicYear", academicYear)
            put("examinationType", examinationType)
            put("subjectCategory", subjectCategory)
            put("totalMarks", totalMarks)
            put("durationText", durationText)
            val secArr = JSONArray()
            sectionBlueprints.forEach { secArr.put(it.toJson()) }
            put("sectionBlueprints", secArr)
            val typesArr = JSONArray()
            allowedQuestionTypes.forEach { typesArr.put(it) }
            put("allowedQuestionTypes", typesArr)
            put("marksDistributionSummaryBn", marksDistributionSummaryBn)
            put("sourceReference", sourceReference)
            put("verificationStatus", verificationStatus.id)
            put("lastVerifiedDate", lastVerifiedDate)
            put("examinationMode", examinationMode.id)
            put("isOmrOptional", isOmrOptional)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): BoardPatternProfile {
            val secList = mutableListOf<SectionBlueprint>()
            val secArr = obj.optJSONArray("sectionBlueprints")
            if (secArr != null) {
                for (i in 0 until secArr.length()) {
                    secArr.optJSONObject(i)?.let { secList.add(SectionBlueprint.fromJson(it)) }
                }
            }
            val qTypes = mutableListOf<String>()
            val qArr = obj.optJSONArray("allowedQuestionTypes")
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    val t = qArr.optString(i, "")
                    if (t.isNotBlank()) qTypes.add(t)
                }
            }
            return BoardPatternProfile(
                profileId = obj.optString("profileId", "custom_profile"),
                board = obj.optString("board", "CUSTOM"),
                classLevel = obj.optString("classLevel", "দশম শ্রেণি (Class X)"),
                subject = obj.optString("subject", "বাংলা"),
                medium = obj.optString("medium", "বাংলা"),
                academicYear = obj.optString("academicYear", "২০২৬"),
                examinationType = obj.optString("examinationType", "মডেল টেস্ট"),
                subjectCategory = obj.optString("subjectCategory", "SECONDARY_CORE"),
                totalMarks = obj.optInt("totalMarks", 90),
                durationText = obj.optString("durationText", "৩ ঘণ্টা ১৫ মিনিট"),
                sectionBlueprints = secList,
                allowedQuestionTypes = qTypes,
                marksDistributionSummaryBn = obj.optString("marksDistributionSummaryBn", ""),
                sourceReference = obj.optString("sourceReference", "Custom Pattern"),
                verificationStatus = PatternVerificationStatus.fromIdOrLabel(obj.optString("verificationStatus")),
                lastVerifiedDate = obj.optString("lastVerifiedDate", "2026-11-03"),
                examinationMode = WbExaminationMode.fromId(obj.optString("examinationMode")),
                isOmrOptional = obj.optBoolean("isOmrOptional", true)
            )
        }
    }
}

object WestBengalBoardPatternCatalog {

    const val DEFAULT_ACADEMIC_YEAR = "২০২৬"
    const val LAST_VERIFIED_DATE = "2026-11-03"

    val SUPPORTED_MEDIUMS: List<String> = listOf("বাংলা", "English")
    val SUPPORTED_ACADEMIC_YEARS: List<String> = listOf("২০২৬", "২০২৬-২৭", "২০২৫-২৬")

    // Expandable Registry for WBCHSE Subjects with Official Subject Codes & Subject Sets
    private val wbchseSubjectsRegistry: MutableList<WbchseSubjectMetadata> = mutableListOf(
        WbchseSubjectMetadata("বাংলা", "Bengali (A)", "BNGA", "Set-I (First Language)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("English", "English (B)", "ENGB", "Set-I (Second Language)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("গণিত", "Mathematics", "MATH", "Set-II / Set-III", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("ইতিহাস", "History", "HIST", "Set-IV (Humanities)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("রাষ্ট্রবিজ্ঞান", "Political Science", "POLS", "Set-IV (Humanities)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("শিক্ষাবিজ্ঞান", "Education", "EDUC", "Set-IV (Humanities)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("সংস্কৃত", "Sanskrit", "SNSK", "Set-IV (Classical Language)", WbchseSubjectCategory.PROJECT_BASED_80_20),
        WbchseSubjectMetadata("ভৌতবিজ্ঞান", "Physics / Chemistry", "PHYS/CHEM", "Set-II (Science Lab)", WbchseSubjectCategory.PRACTICAL_BASED_70_30),
        WbchseSubjectMetadata("জীবনবিজ্ঞান", "Biological Sciences", "BIOS", "Set-II (Science Lab)", WbchseSubjectCategory.PRACTICAL_BASED_70_30),
        WbchseSubjectMetadata("ভূগোল", "Geography", "GEGR", "Set-II / Set-IV (Lab)", WbchseSubjectCategory.PRACTICAL_BASED_70_30),
        WbchseSubjectMetadata("পরিবেশবিদ্যা", "Environmental Studies", "ENVS", "Set-IV (Practical/Field)", WbchseSubjectCategory.PRACTICAL_BASED_70_30),
        WbchseSubjectMetadata("স্বাস্থ্য ও শারীরশিক্ষা (৫০+৫০)", "Health & Physical Education", "PHED", "Set-IV (50+50 Stream)", WbchseSubjectCategory.FIFTY_FIFTY_50_50),
        WbchseSubjectMetadata("সঙ্গীত / দৃশ্যকলা (৫০+৫০)", "Music / Visual Arts", "MUSC/VISA", "Set-IV (50+50 Stream)", WbchseSubjectCategory.FIFTY_FIFTY_50_50),
        WbchseSubjectMetadata("বৃত্তিমূলক বিষয় (Vocational)", "Vocational Stream Subject", "VOCS", "Vocational Set (50+50)", WbchseSubjectCategory.VOCATIONAL_50_50)
    )

    @Synchronized
    fun getWbchseSubjectMetadataList(): List<WbchseSubjectMetadata> = wbchseSubjectsRegistry.toList()

    @Synchronized
    fun registerCustomWbchseSubject(metadata: WbchseSubjectMetadata) {
        val existingIdx = wbchseSubjectsRegistry.indexOfFirst {
            it.subjectNameBn.equals(metadata.subjectNameBn, ignoreCase = true) ||
                it.subjectCode.equals(metadata.subjectCode, ignoreCase = true)
        }
        if (existingIdx >= 0) {
            wbchseSubjectsRegistry[existingIdx] = metadata
        } else {
            wbchseSubjectsRegistry.add(metadata)
        }
    }

    @Synchronized
    fun findWbchseSubjectMetadata(subjectName: String): WbchseSubjectMetadata? {
        val clean = subjectName.trim()
        return wbchseSubjectsRegistry.find {
            it.subjectNameBn.equals(clean, ignoreCase = true) ||
                it.subjectNameEn.equals(clean, ignoreCase = true) ||
                it.subjectCode.equals(clean, ignoreCase = true)
        }
    }

    /**
     * Returns allowed Boards for a given Class (I–XII).
     * Prevents invalid Board/Class combinations (e.g., WBBPE for Class X or WBCHSE for Class IV).
     */
    fun getAllowedBoardsForClass(classLevel: WbClassLevel): List<WbEducationBoard> {
        return when (classLevel.classNumber) {
            in 1..4 -> listOf(WbEducationBoard.WBBPE, WbEducationBoard.CUSTOM)
            in 5..10 -> listOf(WbEducationBoard.WBBSE, WbEducationBoard.CUSTOM)
            11, 12 -> listOf(WbEducationBoard.WBCHSE, WbEducationBoard.CUSTOM)
            else -> listOf(WbEducationBoard.CUSTOM)
        }
    }

    fun isValidBoardForClass(board: WbEducationBoard, classLevel: WbClassLevel): Boolean {
        return getAllowedBoardsForClass(classLevel).contains(board)
    }

    /**
     * Class-wise strictly filtered Subject List (Class I to Class XII).
     * Never exposes inapplicable subjects in a class where they do not belong.
     */
    fun getAllowedSubjectsForClass(classLevel: WbClassLevel): List<String> {
        return when (classLevel) {
            // Primary: Class I & II (WBBPE)
            WbClassLevel.CLASS_I, WbClassLevel.CLASS_II -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "সমন্বিত শারীরিক ও শিল্প শিক্ষা"
            )
            // Primary: Class III & IV (WBBPE — introduces আমাদের পরিবেশ / পরিবেশবিদ্যা)
            WbClassLevel.CLASS_III, WbClassLevel.CLASS_IV -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "পরিবেশবিদ্যা"
            )
            // Upper Primary: Class V (WBBSE — Separate Verified Mapping for Class V!)
            WbClassLevel.CLASS_V -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "পরিবেশবিদ্যা"
            )
            // Upper Primary: Class VI (WBBSE — Science, History, Geography introduced)
            WbClassLevel.CLASS_VI -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "পরিবেশ ও বিজ্ঞান",
                "ইতিহাস",
                "ভূগোল"
            )
            // Upper Primary: Class VII & VIII (WBBSE — includes সংস্কৃত 3rd Language)
            WbClassLevel.CLASS_VII, WbClassLevel.CLASS_VIII -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "পরিবেশ ও বিজ্ঞান",
                "ইতিহাস",
                "ভূগোল",
                "সংস্কৃত"
            )
            // Secondary: Class IX & X (WBBSE — 7 Core Secondary Subjects)
            WbClassLevel.CLASS_IX, WbClassLevel.CLASS_X -> listOf(
                "বাংলা",
                "English",
                "গণিত",
                "ভৌতবিজ্ঞান",
                "জীবনবিজ্ঞান",
                "ইতিহাস",
                "ভূগোল"
            )
            // Higher Secondary: Class XI & XII (WBCHSE)
            WbClassLevel.CLASS_XI, WbClassLevel.CLASS_XII -> getWbchseSubjectMetadataList().map { it.subjectNameBn }
        }
    }

    /**
     * Returns allowed Examination Modes for a given Board & Class.
     * For WBCHSE (Class XI & XII), distinctly separates SEMESTER_SYSTEM and LEGACY_ANNUAL_SYSTEM.
     */
    fun getAllowedExaminationModes(board: WbEducationBoard, classLevel: WbClassLevel): List<WbExaminationMode> {
        return when {
            board == WbEducationBoard.WBCHSE && (classLevel == WbClassLevel.CLASS_XI || classLevel == WbClassLevel.CLASS_XII) ->
                listOf(WbExaminationMode.SEMESTER_SYSTEM, WbExaminationMode.LEGACY_ANNUAL_SYSTEM, WbExaminationMode.CUSTOM_MODE)
            board == WbEducationBoard.CUSTOM ->
                listOf(WbExaminationMode.CUSTOM_MODE)
            else ->
                listOf(WbExaminationMode.STANDARD_SUMMATIVE, WbExaminationMode.CUSTOM_MODE)
        }
    }

    /**
     * Returns strictly valid Examination Types for the selected Board, Class, and Mode.
     * - Class IX NEVER includes "Madhyamik Examination".
     * - Class X distinctly separates "Selection Test (নির্বাচনী পরীক্ষা)" and "Madhyamik Examination (মাধ্যমিক পরীক্ষা)".
     * - Class XI only includes Semester I & Semester II (in Semester Mode) or Class XI Annual Exam (in Annual Mode).
     * - Class XII only includes Semester III & Semester IV (in Semester Mode) or Selection Test / HS Annual Exam.
     */
    fun getAllowedExaminationTypes(
        board: WbEducationBoard,
        classLevel: WbClassLevel,
        mode: WbExaminationMode = WbExaminationMode.STANDARD_SUMMATIVE
    ): List<String> {
        if (!isValidBoardForClass(board, classLevel)) return emptyList()

        if (board == WbEducationBoard.CUSTOM || mode == WbExaminationMode.CUSTOM_MODE) {
            return listOf(
                "Unit Test (ইউনিট টেস্ট)",
                "Formative Assessment (গঠনমূলক মূল্যায়ন)",
                "Half-Yearly Examination (অর্ধবার্ষিক পরীক্ষা)",
                "Annual Examination (বার্ষিক পরীক্ষা)",
                "Model Test (মডেল টেস্ট)",
                "Practice Test (অনুশীলন পরীক্ষা)",
                "Custom Examination (কাস্টম পরীক্ষা)"
            )
        }

        return when (classLevel) {
            WbClassLevel.CLASS_I, WbClassLevel.CLASS_II, WbClassLevel.CLASS_III, WbClassLevel.CLASS_IV -> listOf(
                "১ম পর্যায়ক্রমিক মূল্যায়ন (1st Summative - বিদ্যালয়ভিত্তিক মডেল)",
                "২য় পর্যায়ক্রমিক মূল্যায়ন (2nd Summative - বিদ্যালয়ভিত্তিক মডেল)",
                "৩য় পর্যায়ক্রমিক মূল্যায়ন (3rd Summative - বিদ্যালয়ভিত্তিক মডেল)",
                "Formative Assessment (গঠনমূলক মূল্যায়ন)",
                "Unit Test (ইউনিট টেস্ট)"
            )
            WbClassLevel.CLASS_V -> listOf(
                "১ম পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (1st Summative - Class V)",
                "২য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (2nd Summative - Class V)",
                "৩য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (3rd Summative - Class V)",
                "Formative Assessment (গঠনমূলক মূল্যায়ন)",
                "Model Test (মডেল টেস্ট)"
            )
            WbClassLevel.CLASS_VI, WbClassLevel.CLASS_VII, WbClassLevel.CLASS_VIII -> listOf(
                "১ম পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (1st Summative Evaluation)",
                "২য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (2nd Summative Evaluation)",
                "৩য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (3rd Summative / Annual Evaluation)",
                "Formative Assessment (গঠনমূলক মূল্যায়ন)",
                "Model Test (মডেল টেস্ট)"
            )
            WbClassLevel.CLASS_IX -> listOf(
                "১ম পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (1st Summative Evaluation)",
                "২য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (2nd Summative Evaluation)",
                "৩য় পর্যায়ক্রমিক মূল্যায়ন / বার্ষিক পরীক্ষা ২০২৬ (Class IX Annual Examination)",
                "Unit Test (ইউনিট টেস্ট)",
                "Model Test (মডেল টেস্ট)"
            )
            WbClassLevel.CLASS_X -> listOf(
                "১ম পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (1st Summative Evaluation)",
                "২য় পর্যায়ক্রমিক মূল্যায়ন ২০২৬ (2nd Summative Evaluation)",
                "নির্বাচনী পরীক্ষা ২০২৬ (Class X Selection Test)",
                "মাধ্যমিক পরীক্ষা মডেল ২০২৬ (WBBSE Madhyamik Examination Pattern)",
                "Model Test (মডেল টেস্ট)"
            )
            WbClassLevel.CLASS_XI -> {
                if (mode == WbExaminationMode.LEGACY_ANNUAL_SYSTEM) {
                    listOf(
                        "একাদশ শ্রেণি বার্ষিক পরীক্ষা (Class XI Annual Examination - Full Theory)",
                        "Half-Yearly / Unit Test (একাদশ শ্রেণি অর্ধবার্ষিক পরীক্ষা)",
                        "Model Test (মডেল টেস্ট)"
                    )
                } else {
                    listOf(
                        "Semester I Examination (একাদশ শ্রেণি — প্রথম সেমিস্টার)",
                        "Semester II Examination (একাদশ শ্রেণি — দ্বিতীয় সেমিস্টার)",
                        "Unit Test / Tutorial Assessment (একাদশ শ্রেণি)"
                    )
                }
            }
            WbClassLevel.CLASS_XII -> {
                if (mode == WbExaminationMode.LEGACY_ANNUAL_SYSTEM) {
                    listOf(
                        "দ্বাদশ শ্রেণি নির্বাচনী / টেস্ট পরীক্ষা (Class XII Test Examination - Full Theory)",
                        "উচ্চমাধ্যমিক বার্ষিক মডেল পরীক্ষা (HS Annual Examination Pattern)",
                        "Model Test (মডেল টেস্ট)"
                    )
                } else {
                    listOf(
                        "Semester III Examination (দ্বাদশ শ্রেণি — তৃতীয় সেমিস্টার)",
                        "Semester IV Examination (দ্বাদশ শ্রেণি — চতুর্থ সেমিস্টার)",
                        "Selection Test / Pre-Semester Model Test (দ্বাদশ শ্রেণি)"
                    )
                }
            }
        }
    }

    /**
     * Allowed question types by Class Level & Exam Type.
     * Note: For WBCHSE Semester I & III, OMR is optional and allowed question types include
     * MCQ as well as Very Short Answer, Assertion-Reason, Fill in the Blanks, Matching, and Stimulus-Based questions.
     */
    fun getAllowedQuestionTypes(
        classLevel: WbClassLevel,
        subject: String,
        examinationType: String
    ): List<String> {
        return when (classLevel.classNumber) {
            in 1..4 -> listOf(
                "সঠিক উত্তর নির্বাচন (MCQ)",
                "শূন্যস্থান পূরণ (Fill in the Blanks)",
                "বাম-ডান স্তম্ভ মেলানো (Matching)",
                "সত্য / মিথ্যা নির্ণয় (True / False)",
                "ছবি দেখে উত্তর (Picture Identification)",
                "এক কথায় বা সংক্ষিপ্ত বাক্যে উত্তর (Very Short Answer)"
            )
            in 5..8 -> listOf(
                "বহুনির্বাচনি প্রশ্ন (MCQ)",
                "অতি সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (VSAQ)",
                "শূন্যস্থান পূরণ (Fill in the Blanks)",
                "সত্য / মিথ্যা নির্ণয় (True / False)",
                "স্তম্ভ মেলানো (Matching)",
                "সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (SAQ)",
                "ব্যাখ্যামূলক / রচনামূলক প্রশ্ন (Descriptive)",
                "ব্যাকরণ / গাণিতিক সমস্যা / চিত্রভিত্তিক প্রশ্ন"
            )
            9, 10 -> {
                val base = mutableListOf(
                    "বহুনির্বাচনি প্রশ্ন (MCQ)",
                    "অতি সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (VSAQ - ১ নম্বর)",
                    "শূন্যস্থান পূরণ (Fill in the Blanks)",
                    "সত্য / মিথ্যা নির্ণয় (True / False)",
                    "বাম-ডান স্তম্ভ মেলানো (Matching)",
                    "সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (SAQ - ২ নম্বর)",
                    "বিশ্লেষণধর্মী / সংক্ষিপ্ত ব্যাখ্যামূলক প্রশ্ন (৩/৪ নম্বর)",
                    "রচনামূলক / দীর্ঘ উত্তরধর্মী প্রশ্ন (৫/৮/১০ নম্বর)"
                )
                if (subject.contains("ভূগোল")) base.add("মানচিত্র চিহ্নিতকরণ (Map Pointing)")
                if (subject.contains("জীবনবিজ্ঞান") || subject.contains("ভৌতবিজ্ঞান")) base.add("চিত্র অঙ্কন ও চিহ্নিতকরণ (Diagram & Labeling)")
                if (subject.contains("গণিত")) base.add("উপপাদ্য / সম্পাদ্য / গাণিতিক সমস্যা (Theorem / Construction / Numericals)")
                base
            }
            11, 12 -> {
                val isOddSemester = examinationType.contains("Semester I ") ||
                    examinationType.contains("Semester III") ||
                    examinationType.contains("প্রথম সেমিস্টার") ||
                    examinationType.contains("তৃতীয় সেমিস্টার")
                if (isOddSemester) {
                    listOf(
                        "বহুনির্বাচনি প্রশ্ন (MCQ - OMR ঐচ্ছিক)",
                        "বিবৃতি ও কারণ নির্ণয় (Assertion-Reason MCQ)",
                        "স্তম্ভ মেলানো ও ক্রম বিন্যাস (Matching / Arrangement)",
                        "শূন্যস্থান পূরণ (Fill in the Blanks)",
                        "উদ্দীপক / কেস-ভিত্তিক প্রশ্ন (Case / Stimulus Based)",
                        "অতি সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (VSAQ - অনুমোদিত ক্ষেত্রে)"
                    )
                } else {
                    listOf(
                        "অতি সংক্ষিপ্ত / সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন (SAQ - ২/৩ নম্বর)",
                        "বিশ্লেষণধর্মী প্রশ্ন (Analytical - ৩/৪ নম্বর)",
                        "রচনামূলক / দীর্ঘ উত্তরধর্মী প্রশ্ন (Descriptive - ৫/৮/১০ নম্বর)",
                        "গাণিতিক সমস্যা / সমীকরণ / চিত্র ও মানচিত্র প্রশ্ন",
                        "বহুনির্বাচনি প্রশ্ন (MCQ - পূর্ণাঙ্গ বা কাস্টম পেপারে)"
                    )
                }
            }
            else -> listOf("বহুনির্বাচনি প্রশ্ন (MCQ)", "সংক্ষিপ্ত প্রশ্ন", "রচনামূলক প্রশ্ন")
        }
    }

    /**
     * Generates or resolves a deterministic, mathematically validated `BoardPatternProfile`
     * for any valid combination of Board, Class (I–XII), Subject, Medium, Academic Year, and Exam Type.
     */
    fun buildPatternProfile(
        board: WbEducationBoard,
        classLevel: WbClassLevel,
        subject: String,
        medium: String = "বাংলা",
        academicYear: String = DEFAULT_ACADEMIC_YEAR,
        examinationType: String,
        examinationMode: WbExaminationMode = WbExaminationMode.STANDARD_SUMMATIVE
    ): BoardPatternProfile {
        require(isValidBoardForClass(board, classLevel)) {
            "অবৈধ বোর্ড ও শ্রেণি সমন্বয়: ${board.shortName} বোর্ড ${classLevel.labelBn}-এর জন্য প্রযোজ্য নয়।"
        }
        val allowedSubjects = getAllowedSubjectsForClass(classLevel)
        require(allowedSubjects.any { it.equals(subject.trim(), ignoreCase = true) }) {
            "অবৈধ বিষয়: '$subject' বিষয়টী ${classLevel.labelBn}-এর অনুমোদিত তালিকায় নেই।"
        }

        return when (board) {
            WbEducationBoard.WBBPE -> buildWbbpePrimaryProfile(classLevel, subject, medium, academicYear, examinationType)
            WbEducationBoard.WBBSE -> buildWbbseProfile(classLevel, subject, medium, academicYear, examinationType)
            WbEducationBoard.WBCHSE -> buildWbchseProfile(classLevel, subject, medium, academicYear, examinationType, examinationMode)
            WbEducationBoard.CUSTOM -> buildCustomSchoolProfile(classLevel, subject, medium, academicYear, examinationType)
        }
    }

    private fun buildWbbpePrimaryProfile(
        classLevel: WbClassLevel,
        subject: String,
        medium: String,
        academicYear: String,
        examinationType: String
    ): BoardPatternProfile {
        val isFirstTerm = examinationType.contains("১ম") || examinationType.contains("1st", ignoreCase = true)
        val isSecondTerm = examinationType.contains("২য়") || examinationType.contains("2nd", ignoreCase = true)
        val isThirdTerm = examinationType.contains("৩য়") || examinationType.contains("3rd", ignoreCase = true)

        val (totalMarks, duration, sections) = when {
            (classLevel == WbClassLevel.CLASS_I || classLevel == WbClassLevel.CLASS_II) && isFirstTerm -> Triple(
                10,
                "৪০ মিনিট",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর ও শূন্যস্থান", "সঠিক উত্তর নির্বাচন ও শূন্যস্থান পূরণ", 5, 4, 1, 1, 4, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — মিল খোঁজা ও ছবি দেখে উত্তর", "বাম-ডান মিল ও সংক্ষিপ্ত উত্তর", 4, 3, 1, 2, 6, "যেকোনো ৩টি প্রশ্নের উত্তর দাও।")
                )
            )
            (classLevel == WbClassLevel.CLASS_I || classLevel == WbClassLevel.CLASS_II) && isSecondTerm -> Triple(
                20,
                "১ ঘণ্টা",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর নির্বাচন", "সঠিক উত্তর নির্বাচন", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — শূন্যস্থান ও মিলকরণ", "শূন্যস্থান পূরণ ও বাম-ডান মিল", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_3", "গ বিভাগ — সংক্ষিপ্ত বাক্যে উত্তর", "ছোট প্রশ্ন", 5, 4, 1, 2, 8, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                )
            )
            (classLevel == WbClassLevel.CLASS_I || classLevel == WbClassLevel.CLASS_II) && isThirdTerm -> Triple(
                30,
                "১ ঘণ্টা ৩০ মিনিট",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর নির্বাচন", "সঠিক উত্তর নির্বাচন", 9, 8, 1, 1, 8, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — শূন্যস্থান ও মিল খোঁজা", "শূন্যস্থান ও স্তম্ভ মেলানো", 12, 10, 2, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_3", "গ বিভাগ — সংক্ষিপ্ত প্রশ্ন", "ছোট প্রশ্ন ও ছবি দেখে উত্তর", 8, 6, 2, 2, 12, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।")
                )
            )
            isFirstTerm -> Triple(
                20,
                "৪০ মিনিট",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর নির্বাচন", "MCQ", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — শূন্যস্থান ও সত্য/মিথ্যা", "শূন্যস্থান ও সত্য/মিথ্যা", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_3", "গ বিভাগ — সংক্ষিপ্ত উত্তর", "সংক্ষিপ্ত প্রশ্ন", 5, 4, 1, 2, 8, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                )
            )
            isSecondTerm -> Triple(
                30,
                "১ ঘণ্টা",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর নির্বাচন", "MCQ", 9, 8, 1, 1, 8, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — শূন্যস্থান ও মিলকরণ", "শূন্যস্থান ও বাম-ডান মিল", 12, 10, 2, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_3", "গ বিভাগ — সংক্ষিপ্ত প্রশ্ন", "সংক্ষিপ্ত উত্তর", 8, 6, 2, 2, 12, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।")
                )
            )
            else -> Triple(
                50,
                "১ ঘণ্টা ৩০ মিনিট",
                listOf(
                    SectionBlueprint("sec_1", "ক বিভাগ — সঠিক উত্তর নির্বাচন", "MCQ", 12, 10, 2, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_2", "খ বিভাগ — এক কথায় উত্তর ও শূন্যস্থান", "অতি সংক্ষিপ্ত ও শূন্যস্থান", 14, 12, 2, 1, 12, "যেকোনো ১২টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_3", "গ বিভাগ — সংক্ষিপ্ত প্রশ্ন", "সংক্ষিপ্ত উত্তর", 10, 8, 2, 2, 16, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_4", "ঘ বিভাগ — বর্ণনামূলক / অঙ্ক ও অনুচ্ছেদ", "বর্ণনামূলক প্রশ্ন", 6, 4, 2, 3, 12, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                )
            )
        }

        val summary = sections.joinToString(" | ") { "${it.sectionTitle.substringBefore("—").trim()}: ${toBengaliNumber(it.sectionTotalMarks)}" }

        // WBBPE primary papers are school-level model papers: strictly CUSTOM_UNVERIFIED per Part B Rule 1
        return BoardPatternProfile(
            profileId = "wbbpe_${classLevel.classNumber}_${subject.hashCode()}_${totalMarks}",
            board = WbEducationBoard.WBBPE.shortName,
            classLevel = classLevel.labelBn,
            subject = subject,
            medium = medium,
            academicYear = academicYear,
            examinationType = examinationType,
            subjectCategory = "PRIMARY_SCHOOL_MODEL",
            totalMarks = totalMarks,
            durationText = duration,
            sectionBlueprints = sections,
            allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
            marksDistributionSummaryBn = summary,
            sourceReference = "https://wbbpe.wb.gov.in/ (School-Based Primary Evaluation Model)",
            verificationStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
            lastVerifiedDate = LAST_VERIFIED_DATE,
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE,
            isOmrOptional = true
        )
    }

    private fun buildWbbseProfile(
        classLevel: WbClassLevel,
        subject: String,
        medium: String,
        academicYear: String,
        examinationType: String
    ): BoardPatternProfile {
        val isFirstSummative = examinationType.contains("১ম") || examinationType.contains("1st", ignoreCase = true)
        val isSecondSummative = examinationType.contains("২য়") || examinationType.contains("2nd", ignoreCase = true)
        val isSelectionTest = examinationType.contains("নির্বাচনী") || examinationType.contains("Selection Test", ignoreCase = true)
        val isMadhyamikBoardModel = classLevel == WbClassLevel.CLASS_X &&
            (examinationType.contains("মাধ্যমিক") || examinationType.contains("Madhyamik", ignoreCase = true))

        // Separate Verified Mapping for Class V (10 / 20 / 50 Marks)
        if (classLevel == WbClassLevel.CLASS_V) {
            val (marks, duration, sections) = when {
                isFirstSummative -> Triple(
                    10,
                    "৩০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_v_1", "বিভাগ — ক (MCQ ও অতি সংক্ষিপ্ত)", "সঠিক উত্তর নির্বাচন ও এক কথায় উত্তর", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_2", "বিভাগ — খ (সংক্ষিপ্ত উত্তর)", "সংক্ষিপ্ত প্রশ্ন", 3, 2, 1, 2, 4, "যেকোনো ২টি প্রশ্নের উত্তর দাও।")
                    )
                )
                isSecondSummative -> Triple(
                    20,
                    "৪০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_v_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_2", "বিভাগ — খ (অতি সংক্ষিপ্ত ও শূন্যস্থান)", "এক কথায় উত্তর ও শূন্যস্থান", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "সংক্ষিপ্ত উত্তর", 5, 4, 1, 2, 8, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                    )
                )
                else -> Triple(
                    50,
                    "১ ঘণ্টা ৩০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_v_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 12, 10, 2, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "এক কথায় উত্তর, শূন্যস্থান ও স্তম্ভ মেলানো", 14, 12, 2, 1, 12, "যেকোনো ১২টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "সংক্ষিপ্ত উত্তর", 10, 8, 2, 2, 16, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_v_4", "বিভাগ — ঘ (বর্ণনামূলক প্রশ্ন)", "বর্ণনামূলক উত্তর", 6, 4, 2, 3, 12, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                    )
                )
            }
            val summary = sections.joinToString(" | ") { "${it.sectionTitle.substringBefore("(").trim()}: ${toBengaliNumber(it.sectionTotalMarks)}" }
            return BoardPatternProfile(
                profileId = "wbbse_class_v_${subject.hashCode()}_${marks}",
                board = WbEducationBoard.WBBSE.shortName,
                classLevel = classLevel.labelBn,
                subject = subject,
                medium = medium,
                academicYear = academicYear,
                examinationType = examinationType,
                subjectCategory = "WBBSE_CLASS_V_SUMMATIVE",
                totalMarks = marks,
                durationText = duration,
                sectionBlueprints = sections,
                allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
                marksDistributionSummaryBn = summary,
                sourceReference = "https://wbbse.wb.gov.in/ (Class V Summative Evaluation Framework 10/20/50)",
                verificationStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                lastVerifiedDate = LAST_VERIFIED_DATE,
                examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
            )
        }

        // Upper Primary Class VI, VII, VIII (2026 Summative Evaluation: 15 / 25 / 50 or 70)
        if (classLevel == WbClassLevel.CLASS_VI || classLevel == WbClassLevel.CLASS_VII || classLevel == WbClassLevel.CLASS_VIII) {
            val thirdTermMarks = if (classLevel == WbClassLevel.CLASS_VI) 50 else 70
            val (marks, duration, sections) = when {
                isFirstSummative -> Triple(
                    15,
                    "৩০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_up_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 6, 5, 1, 1, 5, "যেকোনো ৫টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "VSAQ", 5, 4, 1, 1, 4, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "SAQ", 4, 3, 1, 2, 6, "যেকোনো ৩টি প্রশ্নের উত্তর দাও।")
                    )
                )
                isSecondSummative -> Triple(
                    25,
                    "৫০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_up_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 8, 7, 1, 1, 7, "যেকোনো ৭টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "VSAQ", 7, 6, 1, 1, 6, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "SAQ", 4, 3, 1, 2, 6, "যেকোনো ৩টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_4", "বিভাগ — ঘ (ব্যাখ্যামূলক প্রশ্ন)", "LAQ", 3, 2, 1, 3, 6, "যেকোনো ২টি প্রশ্নের উত্তর দাও।")
                    )
                )
                thirdTermMarks == 50 -> Triple(
                    50,
                    "১ ঘণ্টা ৩০ মিনিট",
                    listOf(
                        SectionBlueprint("sec_up_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 12, 10, 2, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "VSAQ", 14, 12, 2, 1, 12, "যেকোনো ১২টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "SAQ", 10, 8, 2, 2, 16, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_4", "বিভাগ — ঘ (রচনামূলক প্রশ্ন)", "LAQ", 6, 4, 2, 3, 12, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                    )
                )
                else -> Triple(
                    70,
                    "২ ঘণ্টা ১৫ মিনিট",
                    listOf(
                        SectionBlueprint("sec_up_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 16, 14, 2, 1, 14, "যেকোনো ১৪টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "VSAQ", 18, 16, 2, 1, 16, "যেকোনো ১৬টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_3", "বিভাগ — গ (সংক্ষিপ্ত প্রশ্ন)", "SAQ", 12, 10, 2, 2, 20, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                        SectionBlueprint("sec_up_4", "বিভাগ — ঘ (রচনামূলক ও বিশ্লেষণধর্মী প্রশ্ন)", "LAQ", 6, 4, 2, 5, 20, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                    )
                )
            }
            val summary = sections.joinToString(" | ") { "${it.sectionTitle.substringBefore("(").trim()}: ${toBengaliNumber(it.sectionTotalMarks)}" }
            return BoardPatternProfile(
                profileId = "wbbse_up_${classLevel.classNumber}_${subject.hashCode()}_${marks}",
                board = WbEducationBoard.WBBSE.shortName,
                classLevel = classLevel.labelBn,
                subject = subject,
                medium = medium,
                academicYear = academicYear,
                examinationType = examinationType,
                subjectCategory = "UPPER_PRIMARY_SUMMATIVE_2026",
                totalMarks = marks,
                durationText = duration,
                sectionBlueprints = sections,
                allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
                marksDistributionSummaryBn = summary,
                sourceReference = "https://wbbse.wb.gov.in/ (2026 Upper Primary Summative Evaluation Guidelines)",
                verificationStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                lastVerifiedDate = LAST_VERIFIED_DATE,
                examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
            )
        }

        // Secondary Class IX & Class X — 1st and 2nd Summative (40 Marks, 1 Hr 30 Min)
        if (isFirstSummative || isSecondSummative) {
            val sections40 = listOf(
                SectionBlueprint("sec_ix_x_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন - MCQ)", "MCQ", 8, 8, 0, 1, 8, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                SectionBlueprint("sec_ix_x_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন - VSAQ)", "এক কথায় উত্তর, শূন্যস্থান ও সত্য/মিথ্যা", 10, 8, 2, 1, 8, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ix_x_3", "বিভাগ — গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন - SAQ)", "সংক্ষিপ্ত প্রশ্ন", 6, 4, 2, 2, 8, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ix_x_4", "বিভাগ — ঘ (রচনামূলক ও বিশ্লেষণধর্মী প্রশ্ন)", "দীর্ঘ উত্তরধর্মী প্রশ্ন", 6, 4, 2, 4, 16, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
            )
            return BoardPatternProfile(
                profileId = "wbbse_sec_${classLevel.classNumber}_summative40_${subject.hashCode()}",
                board = WbEducationBoard.WBBSE.shortName,
                classLevel = classLevel.labelBn,
                subject = subject,
                medium = medium,
                academicYear = academicYear,
                examinationType = examinationType,
                subjectCategory = "SECONDARY_SUMMATIVE_40",
                totalMarks = 40,
                durationText = "১ ঘণ্টা ৩০ মিনিট",
                sectionBlueprints = sections40,
                allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
                marksDistributionSummaryBn = "বিভাগ ক: ৮ | বিভাগ খ: ৮ | বিভাগ গ: ৮ | বিভাগ ঘ: ১৬ (মোট ৪০)",
                sourceReference = "https://wbbse.wb.gov.in/ (2026 Secondary 40-Mark Summative Evaluation Structure)",
                verificationStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
                lastVerifiedDate = LAST_VERIFIED_DATE,
                examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
            )
        }

        // Secondary Class IX Annual (90 Marks) vs Class X Selection Test (90 Marks) vs Class X Madhyamik (90 Marks)
        val sections90 = buildWbbse90MarkSectionsForSubject(subject)
        val summary90 = sections90.joinToString(" | ") { "${it.sectionTitle.substringBefore("(").trim()}: ${toBengaliNumber(it.sectionTotalMarks)}" }

        val profileTag = when {
            classLevel == WbClassLevel.CLASS_IX -> "wbbse_ix_annual_2026"
            isSelectionTest -> "wbbse_x_selection_test_2026"
            isMadhyamikBoardModel -> "wbbse_x_madhyamik_board_2026"
            else -> "wbbse_sec_90_${classLevel.classNumber}"
        }

        val verification = if (isMadhyamikBoardModel && (subject == "ভৌতবিজ্ঞান" || subject == "জীবনবিজ্ঞান" || subject == "ইতিহাস" || subject == "ভূগোল")) {
            PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK
        } else {
            PatternVerificationStatus.CUSTOM_UNVERIFIED
        }

        return BoardPatternProfile(
            profileId = "${profileTag}_${subject.hashCode()}",
            board = WbEducationBoard.WBBSE.shortName,
            classLevel = classLevel.labelBn,
            subject = subject,
            medium = medium,
            academicYear = academicYear,
            examinationType = examinationType,
            subjectCategory = if (classLevel == WbClassLevel.CLASS_IX) "CLASS_IX_ANNUAL_90" else if (isSelectionTest) "CLASS_X_SELECTION_TEST_90" else "CLASS_X_MADHYAMIK_90",
            totalMarks = 90,
            durationText = "৩ ঘণ্টা ১৫ মিনিট (প্রথম ১৫ মিনিট প্রশ্নপত্র পড়ার জন্য)",
            sectionBlueprints = sections90,
            allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
            marksDistributionSummaryBn = summary90,
            sourceReference = "https://wbbse.wb.gov.in/ (WBBSE 90-Mark 3h 15m Examination Structure)",
            verificationStatus = verification,
            lastVerifiedDate = LAST_VERIFIED_DATE,
            examinationMode = WbExaminationMode.STANDARD_SUMMATIVE
        )
    }

    private fun buildWbbse90MarkSectionsForSubject(subject: String): List<SectionBlueprint> {
        return when {
            subject.contains("ভৌতবিজ্ঞান") -> listOf(
                SectionBlueprint("sec_ps_a", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 15, 15, 0, 1, 15, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                SectionBlueprint("sec_ps_b", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "এক কথায় উত্তর, শূন্যস্থান, সত্য/মিথ্যা ও স্তম্ভ মেলানো", 25, 21, 4, 1, 21, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ২১টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ps_c", "বিভাগ — গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "সংক্ষিপ্ত ও গাণিতিক সমস্যা", 13, 9, 4, 2, 18, "বিকল্প প্রশ্নগুলির মধ্য থেকে ৯টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ps_d", "বিভাগ — ঘ (দীর্ঘ ও বিশ্লেষণধর্মী প্রশ্ন)", "বিশ্লেষণধর্মী ও গাণিতিক প্রশ্ন", 18, 12, 6, 3, 36, "বিকল্প প্রশ্নগুলির মধ্য থেকে ১২টি প্রশ্নের উত্তর দাও।")
            )
            subject.contains("জীবনবিজ্ঞান") -> listOf(
                SectionBlueprint("sec_ls_a", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 15, 15, 0, 1, 15, "সকল প্রশ্নের উত্তর দেওয়া আবশ্যিক।"),
                SectionBlueprint("sec_ls_b", "বিভাগ — খ (অতি সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "শূন্যস্থান, সত্য/মিথ্যা, স্তম্ভ মেলানো ও এক কথায় উত্তর", 26, 21, 5, 1, 21, "২৬টি প্রশ্নের মধ্যে যেকোনো ২১টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ls_c", "বিভাগ — গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "২-৩ বাক্যে সংক্ষিপ্ত উত্তর", 17, 12, 5, 2, 24, "১৭টি প্রশ্নের মধ্যে যেকোনো ১২টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ls_d", "বিভাগ — ঘ (রচনামূলক ও চিত্রাঙ্কন প্রশ্ন)", "দীর্ঘ উত্তর ও চিত্র চিহ্নিতকরণ", 12, 6, 6, 5, 30, "বিকল্প প্রশ্নগুলির মধ্য থেকে ৬টি প্রশ্নের উত্তর দাও।")
            )
            subject.contains("ইতিহাস") -> listOf(
                SectionBlueprint("sec_hi_a", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 20, 20, 0, 1, 20, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                SectionBlueprint("sec_hi_b", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "এক কথায় উত্তর, ঠিক/ভুল, স্তম্ভ মেলানো, মানচিত্র ও বিবৃতি-ব্যাখ্যা", 20, 16, 4, 1, 16, "যেকোনো ১৬টি প্রশ্নের উত্তর দাও (প্রতিটি উপবিভাগ থেকে অন্তত ১টি)।"),
                SectionBlueprint("sec_hi_c", "বিভাগ — গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "২-৩টি বাক্যে উত্তর", 16, 11, 5, 2, 22, "যেকোনো ১১টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_hi_d", "বিভাগ — ঘ (বিশ্লেষণধর্মী প্রশ্ন)", "৭-৮টি বাক্যে উত্তর", 8, 6, 2, 4, 24, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_hi_e", "বিভাগ — ঙ (রচনামূলক প্রশ্ন)", "১৫-১৬টি বাক্যে উত্তর", 3, 1, 2, 8, 8, "যেকোনো ১টি প্রশ্নের উত্তর দাও।")
            )
            subject.contains("ভূগোল") -> listOf(
                SectionBlueprint("sec_ge_a", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 14, 14, 0, 1, 14, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                SectionBlueprint("sec_ge_b", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন)", "শূন্যস্থান, শুদ্ধ/অশুদ্ধ, স্তম্ভ মেলানো ও এক কথায় উত্তর", 26, 22, 4, 1, 22, "যেকোনো ২২টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ge_c", "বিভাগ — গ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "সংজ্ঞা ও সংক্ষিপ্ত টীকা", 12, 6, 6, 2, 12, "বিকল্প প্রশ্নগুলির মধ্য থেকে ৬টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ge_d", "বিভাগ — ঘ (সংক্ষিপ্ত ব্যাখ্যামূলক প্রশ্ন)", "পার্থক্য ও কারণ ব্যাখ্যা", 8, 4, 4, 3, 12, "বিকল্প প্রশ্নগুলির মধ্য থেকে ৪টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ge_e", "বিভাগ — ঙ (রচনামূলক ও চিত্রসহ বিশ্লেষণ)", "দীর্ঘ উত্তরধর্মী প্রশ্ন", 8, 4, 4, 5, 20, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_ge_f", "বিভাগ — চ (মানচিত্র চিহ্নিতকরণ / Map Pointing)", "রেখা মানচিত্রে চিহ্নিতকরণ", 10, 10, 0, 1, 10, "প্রদত্ত রেখা মানচিত্রে উপযুক্ত প্রতীক ও নামসহ ১০টি স্থান চিহ্নিত করো।")
            )
            else -> listOf(
                SectionBlueprint("sec_gen_a", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 17, 17, 0, 1, 17, "সকল প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_gen_b", "বিভাগ — খ (অতি সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "এক কথায় উত্তর ও ব্যাকরণ/সংক্ষিপ্ত সমাধান", 23, 19, 4, 1, 19, "যেকোনো ১৯টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_gen_c", "বিভাগ — গ (সংক্ষিপ্ত ও ব্যাখ্যামূলক প্রশ্ন)", "সংক্ষিপ্ত ব্যাখ্যা", 12, 8, 4, 3, 24, "যেকোনো ৮টি প্রশ্নের উত্তর দাও।"),
                SectionBlueprint("sec_gen_d", "বিভাগ — ঘ (রচনামূলক ও নির্মিতি / দীর্ঘ প্রশ্ন)", "রচনামূলক প্রশ্ন", 9, 6, 3, 5, 30, "যেকোনো ৬টি প্রশ্নের উত্তর দাও।")
            )
        }
    }

    private fun buildWbchseProfile(
        classLevel: WbClassLevel,
        subject: String,
        medium: String,
        academicYear: String,
        examinationType: String,
        examinationMode: WbExaminationMode
    ): BoardPatternProfile {
        require(classLevel == WbClassLevel.CLASS_XI || classLevel == WbClassLevel.CLASS_XII) {
            "WBCHSE বোর্ড শুধুমাত্র একাদশ (Class XI) ও দ্বাদশ (Class XII) শ্রেণির জন্য প্রযোজ্য।"
        }

        // Enforce strict separation of Semester I/II (Class XI) vs Semester III/IV (Class XII)
        if (classLevel == WbClassLevel.CLASS_XI) {
            require(!examinationType.contains("Semester III", ignoreCase = true) && !examinationType.contains("Semester IV", ignoreCase = true)) {
                "একাদশ শ্রেণিতে (Class XI) Semester III বা Semester IV নির্বাচন করা যাবে না।"
            }
        }
        if (classLevel == WbClassLevel.CLASS_XII) {
            require(!examinationType.contains("Semester I ", ignoreCase = true) && !examinationType.contains("Semester II ", ignoreCase = true)) {
                "দ্বাদশ শ্রেণিতে (Class XII) Semester I বা Semester II নির্বাচন করা যাবে না।"
            }
        }

        val metadata = findWbchseSubjectMetadata(subject)
            ?: WbchseSubjectMetadata(subject, subject, "CUST", "Custom Set", WbchseSubjectCategory.PROJECT_BASED_80_20)
        val category = metadata.category

        val isLegacyAnnual = examinationMode == WbExaminationMode.LEGACY_ANNUAL_SYSTEM ||
            examinationType.contains("Annual", ignoreCase = true) ||
            examinationType.contains("বার্ষিক") ||
            examinationType.contains("Full Theory", ignoreCase = true)

        val isOddSemester = !isLegacyAnnual && (
            examinationType.contains("Semester I ") ||
                examinationType.contains("Semester III") ||
                examinationType.contains("প্রথম সেমিস্টার") ||
                examinationType.contains("তৃতীয় সেমিস্টার")
            )

        val totalMarks: Int
        val durationText: String
        val sections: List<SectionBlueprint>

        if (isLegacyAnnual) {
            totalMarks = category.annualTheoryMarks
            durationText = "৩ ঘণ্টা ১৫ মিনিট"
            sections = when (totalMarks) {
                80 -> listOf(
                    SectionBlueprint("sec_hs_ann_1", "Part-B / বিভাগ — ক (বহুনির্বাচনি প্রশ্ন - MCQ)", "MCQ", 24, 24, 0, 1, 24, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                    SectionBlueprint("sec_hs_ann_2", "Part-B / বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন - SAQ)", "এক কথায় উত্তর", 20, 16, 4, 1, 16, "যেকোনো ১৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_hs_ann_3", "Part-A / বিভাগ — গ (রচনামূলক ও বিশ্লেষণধর্মী প্রশ্ন)", "বর্ণনামূলক প্রশ্ন", 8, 5, 3, 8, 40, "যেকোনো ৫টি প্রশ্নের উত্তর দাও।")
                )
                70 -> listOf(
                    SectionBlueprint("sec_hs_ann_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন - MCQ)", "MCQ", 21, 21, 0, 1, 21, "সকল প্রশ্নের উত্তর আবশ্যিক।"),
                    SectionBlueprint("sec_hs_ann_2", "বিভাগ — খ (অতি সংক্ষিপ্ত প্রশ্ন - SAQ)", "এক কথায় উত্তর", 18, 14, 4, 1, 14, "যেকোনো ১৪টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_hs_ann_3", "বিভাগ — গ (সংক্ষিপ্ত ও বিশ্লেষণধর্মী প্রশ্ন)", "বর্ণনামূলক প্রশ্ন", 10, 7, 3, 5, 35, "যেকোনো ৭টি প্রশ্নের উত্তর দাও।")
                )
                else -> listOf(
                    SectionBlueprint("sec_hs_ann_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 15, 15, 0, 1, 15, "সকল প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_hs_ann_2", "বিভাগ — খ (সংক্ষিপ্ত প্রশ্ন)", "SAQ", 14, 10, 4, 1, 10, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_hs_ann_3", "বিভাগ — গ (রচনামূলক প্রশ্ন)", "LAQ", 8, 5, 3, 5, 25, "যেকোনো ৫টি প্রশ্নের উত্তর দাও।")
                )
            }
        } else if (isOddSemester) {
            // Semester I (Class XI) or Semester III (Class XII) — OMR Optional + MCQ & Objective Types
            totalMarks = category.oddSemesterMarks
            durationText = "১ ঘণ্টা ১৫ মিনিট"
            sections = when (totalMarks) {
                40 -> listOf(
                    SectionBlueprint("sec_sem_odd_1", "বিভাগ — ক (বহুনির্বাচনি ও বস্তুনিষ্ঠ প্রশ্ন)", "MCQ / শূন্যস্থান / স্তম্ভ মেলানো (OMR ঐচ্ছিক)", 30, 30, 0, 1, 30, "সকল প্রশ্নের উত্তর দাও (OMR শিট অথবা প্রশ্নোত্তর পত্রে)।"),
                    SectionBlueprint("sec_sem_odd_2", "বিভাগ — খ (বিবৃতি-কারণ ও উদ্দীপকভিত্তিক প্রশ্ন)", "Assertion-Reason ও Case-Based প্রশ্ন", 5, 5, 0, 2, 10, "সকল প্রশ্নের উত্তর দাও।")
                )
                35 -> listOf(
                    SectionBlueprint("sec_sem_odd_1", "বিভাগ — ক (বহুনির্বাচনি ও বস্তুনিষ্ঠ প্রশ্ন)", "MCQ / একক ও সমীকরণভিত্তিক প্রশ্ন (OMR ঐচ্ছিক)", 25, 25, 0, 1, 25, "সকল প্রশ্নের উত্তর দাও (OMR শিট অথবা উত্তরপত্রে)।"),
                    SectionBlueprint("sec_sem_odd_2", "বিভাগ — খ (বিশ্লেষণধর্মী ও গাণিতিক বস্তুনিষ্ঠ প্রশ্ন)", "Assertion-Reason ও Numerical MCQ/Objective", 5, 5, 0, 2, 10, "সকল প্রশ্নের উত্তর দাও।")
                )
                else -> listOf(
                    SectionBlueprint("sec_sem_odd_1", "বিভাগ — ক (বহুনির্বাচনি ও বস্তুনিষ্ঠ প্রশ্ন)", "MCQ ও অতি সংক্ষিপ্ত বস্তুনিষ্ঠ প্রশ্ন (OMR ঐচ্ছিক)", 25, 25, 0, 1, 25, "সকল প্রশ্নের উত্তর দাও।")
                )
            }
        } else {
            // Semester II (Class XI) or Semester IV (Class XII) — SAQ & Descriptive (2x Alternatives)
            totalMarks = category.evenSemesterMarks
            durationText = "২ ঘণ্টা"
            sections = when (totalMarks) {
                40 -> listOf(
                    SectionBlueprint("sec_sem_even_1", "বিভাগ — ক (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন - SAQ)", "সংক্ষিপ্ত প্রশ্ন (2x বিকল্পসহ)", 12, 6, 6, 2, 12, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ৬টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_sem_even_2", "বিভাগ — খ (বিশ্লেষণধর্মী প্রশ্ন)", "বিশ্লেষণধর্মী উত্তর (2x বিকল্পসহ)", 8, 4, 4, 3, 12, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ৪টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_sem_even_3", "বিভাগ — গ (রচনামূলক ও দীর্ঘ উত্তরধর্মী প্রশ্ন)", "রচনামূলক প্রশ্ন (2x বিকল্পসহ)", 8, 4, 4, 4, 16, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
                )
                35 -> listOf(
                    SectionBlueprint("sec_sem_even_1", "বিভাগ — ক (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন - SAQ)", "সংক্ষিপ্ত প্রশ্ন (2x বিকল্পসহ)", 10, 5, 5, 2, 10, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ৫টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_sem_even_2", "বিভাগ — খ (বিশ্লেষণধর্মী ও গাণিতিক প্রশ্ন)", "বিশ্লেষণধর্মী উত্তর (2x বিকল্পসহ)", 10, 5, 5, 3, 15, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ৫টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_sem_even_3", "বিভাগ — গ (দীর্ঘ উত্তরধর্মী প্রশ্ন)", "রচনামূলক ও চিত্রভিত্তিক প্রশ্ন (2x বিকল্পসহ)", 4, 2, 2, 5, 10, "প্রদত্ত বিকল্পগুলির মধ্য থেকে যেকোনো ২টি প্রশ্নের উত্তর দাও।")
                )
                else -> listOf(
                    SectionBlueprint("sec_sem_even_1", "বিভাগ — ক (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "সংক্ষিপ্ত প্রশ্ন (2x বিকল্পসহ)", 10, 5, 5, 2, 10, "যেকোনো ৫টি প্রশ্নের উত্তর দাও।"),
                    SectionBlueprint("sec_sem_even_2", "বিভাগ — খ (বর্ণনামূলক প্রশ্ন)", "বর্ণনামূলক উত্তর (2x বিকল্পসহ)", 6, 3, 3, 5, 15, "যেকোনো ৩টি প্রশ্নের উত্তর দাও।")
                )
            }
        }

        val summary = sections.joinToString(" | ") { "${it.sectionTitle.substringBefore("(").trim()}: ${toBengaliNumber(it.sectionTotalMarks)}" }

        return BoardPatternProfile(
            profileId = "wbchse_${classLevel.classNumber}_${metadata.subjectCode}_${if (isLegacyAnnual) "annual" else if (isOddSemester) "sem_odd" else "sem_even"}_${totalMarks}",
            board = WbEducationBoard.WBCHSE.shortName,
            classLevel = classLevel.labelBn,
            subject = subject,
            medium = medium,
            academicYear = academicYear,
            examinationType = examinationType,
            subjectCategory = "${category.id} (${metadata.subjectSet} • Code: ${metadata.subjectCode})",
            totalMarks = totalMarks,
            durationText = durationText,
            sectionBlueprints = sections,
            allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
            marksDistributionSummaryBn = summary,
            sourceReference = "https://wbchse.wb.gov.in/download-centre/ (${category.labelBn})",
            verificationStatus = PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK,
            lastVerifiedDate = LAST_VERIFIED_DATE,
            examinationMode = if (isLegacyAnnual) WbExaminationMode.LEGACY_ANNUAL_SYSTEM else WbExaminationMode.SEMESTER_SYSTEM,
            isOmrOptional = true
        )
    }

    private fun buildCustomSchoolProfile(
        classLevel: WbClassLevel,
        subject: String,
        medium: String,
        academicYear: String,
        examinationType: String
    ): BoardPatternProfile {
        val sections = listOf(
            SectionBlueprint("sec_cust_1", "বিভাগ — ক (বহুনির্বাচনি প্রশ্ন)", "MCQ", 10, 10, 0, 1, 10, "সকল প্রশ্নের উত্তর দাও।"),
            SectionBlueprint("sec_cust_2", "বিভাগ — খ (সংক্ষিপ্ত উত্তরধর্মী প্রশ্ন)", "সংক্ষিপ্ত প্রশ্ন", 12, 10, 2, 2, 20, "যেকোনো ১০টি প্রশ্নের উত্তর দাও।"),
            SectionBlueprint("sec_cust_3", "বিভাগ — গ (রচনামূলক প্রশ্ন)", "রচনামূলক প্রশ্ন", 6, 4, 2, 5, 20, "যেকোনো ৪টি প্রশ্নের উত্তর দাও।")
        )
        return BoardPatternProfile(
            profileId = "custom_${classLevel.classNumber}_${subject.hashCode()}",
            board = WbEducationBoard.CUSTOM.shortName,
            classLevel = classLevel.labelBn,
            subject = subject,
            medium = medium,
            academicYear = academicYear,
            examinationType = examinationType,
            subjectCategory = "CUSTOM_SCHOOL_MODEL",
            totalMarks = 50,
            durationText = "১ ঘণ্টা ৩০ মিনিট",
            sectionBlueprints = sections,
            allowedQuestionTypes = getAllowedQuestionTypes(classLevel, subject, examinationType),
            marksDistributionSummaryBn = "বিভাগ ক: ১০ | বিভাগ খ: ২০ | বিভাগ গ: ২০ (মোট ৫০)",
            sourceReference = "Custom Model Pattern — Official Pattern Not Verified",
            verificationStatus = PatternVerificationStatus.CUSTOM_UNVERIFIED,
            lastVerifiedDate = LAST_VERIFIED_DATE,
            examinationMode = WbExaminationMode.CUSTOM_MODE,
            isOmrOptional = true
        )
    }
}
