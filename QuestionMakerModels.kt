package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class QuestionPaperMode(val id: String, val labelBn: String, val descriptionBn: String) {
    MCQ_ONLY("mcq_only", "শুধু MCQ প্রশ্নপত্র", "বহুনির্বাচনি (A, B, C, D) প্রশ্নের পরীক্ষার জন্য"),
    WRITTEN_ONLY("written_only", "শুধু লিখিত প্রশ্নপত্র", "সৃজনশীল, সংক্ষিপ্ত ও রচনামূলক পরীক্ষার জন্য"),
    MIXED("mixed", "সমন্বিত প্রশ্নপত্র (MCQ + লিখিত)", "একই প্রশ্নপত্রে বহুনির্বাচনি ও লিখিত উভয় বিভাগ");

    companion object {
        fun fromId(id: String?): QuestionPaperMode =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: MIXED
    }
}

enum class WrittenQuestionSubtype(val id: String, val labelBn: String, val defaultAnswerLines: Int) {
    VERY_SHORT("very_short", "১. অতি সংক্ষিপ্ত প্রশ্ন (এক কথায় উত্তর)", 2),
    SHORT("short", "২. সংক্ষিপ্ত প্রশ্ন", 5),
    BROAD("broad", "৩. বিস্তারিত প্রশ্ন", 12),
    ESSAY("essay", "৪. রচনামূলক প্রশ্ন", 18),
    CREATIVE("creative", "৫. সৃজনশীল / উদ্দীপকভিত্তিক প্রশ্ন (ক, খ, গ, ঘ)", 14),
    EXPLANATORY("explanatory", "৬. ব্যাখ্যামূলক / সপ্রসঙ্গ ব্যাখ্যা", 8),
    PASSAGE("passage", "৭. অনুচ্ছেদ / পাঠ্যভিত্তিক প্রশ্ন", 8),
    FILL_IN_BLANKS("fill_in_blanks", "৮. শূন্যস্থান পূরণ", 2),
    TRUE_FALSE("true_false", "৯. সত্য / মিথ্যা নির্ণয়", 2),
    MATCHING("matching", "১০. মিল খুঁজে বের করা (ডান-বাম স্তম্ভ)", 4);

    companion object {
        fun fromId(id: String?): WrittenQuestionSubtype =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: SHORT
    }
}

enum class QuestionDifficulty(val id: String, val labelBn: String) {
    EASY("easy", "সহজ"),
    MEDIUM("medium", "মধ্যম"),
    HARD("hard", "কঠিন");

    companion object {
        fun fromId(id: String?): QuestionDifficulty =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: MEDIUM
    }
}

enum class QuestionTextAlignment(val id: String, val labelBn: String) {
    LEFT("left", "বাম (Left)"),
    CENTER("center", "মাঝখান (Center)"),
    JUSTIFY("justify", "উভয় পাশ সমান (Justify)");

    companion object {
        fun fromId(id: String?): QuestionTextAlignment =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: LEFT
    }
}

enum class PaperPageSize(
    val id: String,
    val labelBn: String,
    val widthPt: Int,
    val heightPt: Int
) {
    A4("A4", "A4 (210 × 297 mm)", 595, 842),
    A5("A5", "A5 (148 × 210 mm)", 420, 595),
    LEGAL("LEGAL", "Legal (216 × 356 mm)", 612, 1008);

    companion object {
        fun fromId(id: String?): PaperPageSize =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: A4
    }
}

enum class PaperOrientation(val id: String, val labelBn: String) {
    PORTRAIT("portrait", "লম্বালম্বি (Portrait)"),
    LANDSCAPE("landscape", "আড়াআড়ি (Landscape)");

    companion object {
        fun fromId(id: String?): PaperOrientation =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: PORTRAIT
    }
}

enum class QuestionBankSortOption(val id: String, val labelBn: String) {
    NEWEST("newest", "নতুন প্রশ্ন আগে"),
    OLDEST("oldest", "পুরাতন প্রশ্ন আগে"),
    MARKS_HIGH_TO_LOW("marks_desc", "নম্বর (বেশি থেকে কম)"),
    MARKS_LOW_TO_HIGH("marks_asc", "নম্বর (কম থেকে বেশি)"),
    SUBJECT_AZ("subject_az", "বিষয় অনুসারে (ক-হ)")
}

data class QuestionItem(
    val id: String = UUID.randomUUID().toString(),
    val ownerUid: String = GUEST_OWNER_KEY,
    val ownerName: String = "ব্যবহারকারী",
    val isMcq: Boolean = true,
    val writtenSubtype: WrittenQuestionSubtype = WrittenQuestionSubtype.SHORT,
    val questionText: String = "",
    val stimulusText: String = "",
    val imageUrl: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val matchingLeftItems: List<String> = emptyList(),
    val matchingRightItems: List<String> = emptyList(),
    val correctAnswer: String = "A",
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val className: String = "",
    val subject: String = "",
    val chapter: String = "",
    val difficulty: QuestionDifficulty = QuestionDifficulty.MEDIUM,
    val explanation: String = "",
    val modelAnswer: String = "",
    val answerSpaceLines: Int = 0,
    val specialInstruction: String = "",
    val isBoldQuestion: Boolean = false,
    val isItalicStimulus: Boolean = false,
    val isUnderlineHeading: Boolean = false,
    val subjectTemplateId: String = "",
    val subjectSubcategory: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Creates an independent deep copy snapshot for embedding inside a QuestionPaperDocument.
     * Editing or deleting the original question in the Personal Question Bank will NEVER
     * alter or corrupt previously created Question Papers.
     */
    fun deepCopySnapshot(newId: String = UUID.randomUUID().toString()): QuestionItem {
        return copy(
            id = newId,
            options = ArrayList(options),
            matchingLeftItems = ArrayList(matchingLeftItems),
            matchingRightItems = ArrayList(matchingRightItems),
            updatedAt = System.currentTimeMillis()
        )
    }

    /**
     * Strips private answer key fields when creating a public shared question paper copy.
     */
    fun toRedactedPublicCopy(): QuestionItem {
        return copy(
            correctAnswer = "",
            explanation = "",
            modelAnswer = ""
        )
    }

    fun normalizedOptions(): List<String> {
        val list = options.toMutableList()
        while (list.size < 4) list.add("")
        return list.take(4)
    }

    fun correctOptionBengaliLabel(): String {
        return when (correctAnswer.trim().uppercase(Locale.US)) {
            "A", "ক" -> "ক"
            "B", "খ" -> "খ"
            "C", "গ" -> "গ"
            "D", "ঘ" -> "ঘ"
            else -> correctAnswer
        }
    }

    fun correctOptionText(): String {
        val opts = normalizedOptions()
        return when (correctAnswer.trim().uppercase(Locale.US)) {
            "A", "ক" -> opts.getOrElse(0) { "" }
            "B", "খ" -> opts.getOrElse(1) { "" }
            "C", "গ" -> opts.getOrElse(2) { "" }
            "D", "ঘ" -> opts.getOrElse(3) { "" }
            else -> ""
        }
    }

    fun toJson(includeAnswers: Boolean = true): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("ownerUid", ownerUid)
        obj.put("ownerName", ownerName)
        obj.put("isMcq", isMcq)
        obj.put("writtenSubtype", writtenSubtype.id)
        obj.put("questionText", questionText)
        obj.put("stimulusText", stimulusText)
        obj.put("imageUrl", imageUrl)
        val optArr = JSONArray()
        normalizedOptions().forEach { optArr.put(it) }
        obj.put("options", optArr)
        val leftArr = JSONArray()
        matchingLeftItems.forEach { leftArr.put(it) }
        obj.put("matchingLeftItems", leftArr)
        val rightArr = JSONArray()
        matchingRightItems.forEach { rightArr.put(it) }
        obj.put("matchingRightItems", rightArr)
        obj.put("marks", marks)
        obj.put("negativeMarks", negativeMarks)
        obj.put("className", className)
        obj.put("subject", subject)
        obj.put("chapter", chapter)
        obj.put("difficulty", difficulty.id)
        obj.put("answerSpaceLines", answerSpaceLines)
        obj.put("specialInstruction", specialInstruction)
        obj.put("isBoldQuestion", isBoldQuestion)
        obj.put("isItalicStimulus", isItalicStimulus)
        obj.put("isUnderlineHeading", isUnderlineHeading)
        obj.put("subjectTemplateId", subjectTemplateId)
        obj.put("subjectSubcategory", subjectSubcategory)
        obj.put("createdAt", createdAt)
        obj.put("updatedAt", updatedAt)
        if (includeAnswers) {
            obj.put("correctAnswer", correctAnswer)
            obj.put("explanation", explanation)
            obj.put("modelAnswer", modelAnswer)
        } else {
            obj.put("correctAnswer", "")
            obj.put("explanation", "")
            obj.put("modelAnswer", "")
        }
        return obj
    }

    companion object {
        const val GUEST_OWNER_KEY = "guest_local"

        fun fromJson(obj: JSONObject): QuestionItem {
            val optList = mutableListOf<String>()
            val optArr = obj.optJSONArray("options")
            if (optArr != null) {
                for (i in 0 until optArr.length()) {
                    optList.add(optArr.optString(i, ""))
                }
            }
            while (optList.size < 4) optList.add("")

            val leftList = mutableListOf<String>()
            val leftArr = obj.optJSONArray("matchingLeftItems")
            if (leftArr != null) {
                for (i in 0 until leftArr.length()) {
                    leftList.add(leftArr.optString(i, ""))
                }
            }

            val rightList = mutableListOf<String>()
            val rightArr = obj.optJSONArray("matchingRightItems")
            if (rightArr != null) {
                for (i in 0 until rightArr.length()) {
                    rightList.add(rightArr.optString(i, ""))
                }
            }

            return QuestionItem(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                ownerUid = obj.optString("ownerUid").ifBlank { GUEST_OWNER_KEY },
                ownerName = obj.optString("ownerName", "ব্যবহারকারী"),
                isMcq = obj.optBoolean("isMcq", true),
                writtenSubtype = WrittenQuestionSubtype.fromId(obj.optString("writtenSubtype")),
                questionText = obj.optString("questionText", ""),
                stimulusText = obj.optString("stimulusText", ""),
                imageUrl = obj.optString("imageUrl", ""),
                options = optList.take(4),
                matchingLeftItems = leftList,
                matchingRightItems = rightList,
                correctAnswer = obj.optString("correctAnswer", "A"),
                marks = obj.optDouble("marks", 1.0).let { if (it.isNaN() || it < 0.0) 1.0 else it },
                negativeMarks = obj.optDouble("negativeMarks", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it },
                className = obj.optString("className", ""),
                subject = obj.optString("subject", ""),
                chapter = obj.optString("chapter", ""),
                difficulty = QuestionDifficulty.fromId(obj.optString("difficulty")),
                explanation = obj.optString("explanation", ""),
                modelAnswer = obj.optString("modelAnswer", ""),
                answerSpaceLines = obj.optInt("answerSpaceLines", 0).coerceIn(0, 40),
                specialInstruction = obj.optString("specialInstruction", ""),
                isBoldQuestion = obj.optBoolean("isBoldQuestion", false),
                isItalicStimulus = obj.optBoolean("isItalicStimulus", false),
                isUnderlineHeading = obj.optBoolean("isUnderlineHeading", false),
                subjectTemplateId = obj.optString("subjectTemplateId", ""),
                subjectSubcategory = obj.optString("subjectSubcategory", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }
}

data class QuestionSection(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "ক বিভাগ — বহুনির্বাচনি প্রশ্ন",
    val subtitle: String = "",
    val instruction: String = "সকল প্রশ্নের উত্তর দাও। প্রতিটি প্রশ্নের মান সমান।",
    val questions: List<QuestionItem> = emptyList(),
    val compulsoryQuestionCount: Int = 0,
    val marksPerQuestionHint: Double = 0.0
) {
    fun availableQuestionsTotalMarks(): Double = questions.sumOf { it.marks }

    fun sectionTotalMarks(): Double {
        return if (compulsoryQuestionCount > 0 && questions.size > compulsoryQuestionCount) {
            questions.take(compulsoryQuestionCount).sumOf { it.marks }
        } else {
            questions.sumOf { it.marks }
        }
    }

    fun toJson(includeAnswers: Boolean = true): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("title", title)
        obj.put("subtitle", subtitle)
        obj.put("instruction", instruction)
        obj.put("compulsoryQuestionCount", compulsoryQuestionCount)
        obj.put("marksPerQuestionHint", marksPerQuestionHint)
        val qArr = JSONArray()
        questions.forEach { qArr.put(it.toJson(includeAnswers = includeAnswers)) }
        obj.put("questions", qArr)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): QuestionSection {
            val qList = mutableListOf<QuestionItem>()
            val qArr = obj.optJSONArray("questions")
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    val qObj = qArr.optJSONObject(i)
                    if (qObj != null) {
                        qList.add(QuestionItem.fromJson(qObj))
                    }
                }
            }
            return QuestionSection(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                title = obj.optString("title", "ক বিভাগ"),
                subtitle = obj.optString("subtitle", ""),
                instruction = obj.optString("instruction", ""),
                questions = qList,
                compulsoryQuestionCount = obj.optInt("compulsoryQuestionCount", 0).coerceAtLeast(0),
                marksPerQuestionHint = obj.optDouble("marksPerQuestionHint", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
            )
        }
    }
}

data class ExamHeaderInfo(
    val institutionName: String = "",
    val institutionLogoUrl: String = "",
    val examTitle: String = "বার্ষিক পরীক্ষা - ২০২৬",
    val examType: String = "বার্ষিক পরীক্ষা",
    val className: String = "দশম শ্রেণি",
    val subjectName: String = "বাংলা সাহিত্য",
    val subjectCode: String = "১০১",
    val chapterOrTopic: String = "",
    val examDate: String = "",
    val durationText: String = "২ ঘণ্টা ৩০ মিনিট",
    val fullMarks: Double = 100.0,
    val passMarks: Double = 33.0,
    val generalInstructions: String = "ডান পাশের সংখ্যা প্রশ্নের পূর্ণমান জ্ঞাপক। সকল প্রশ্নের উত্তর স্পষ্ট ও প্রাসঙ্গিক হতে হবে।",
    val showCandidateNameBox: Boolean = true,
    val showRollNumberBox: Boolean = true,
    val showRegistrationBox: Boolean = false,
    val showSectionShiftBox: Boolean = true,
    val showSetCodeBox: Boolean = true,
    val setCode: String = "ক",
    val boardName: String = "WBBSE",
    val medium: String = "বাংলা",
    val academicYear: String = "২০২৬",
    val examinationMode: String = WbExaminationMode.STANDARD_SUMMATIVE.id,
    val patternVerificationStatus: String = PatternVerificationStatus.CUSTOM_UNVERIFIED.displayText,
    val patternSourceReference: String = "",
    val isOmrOptional: Boolean = true
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("institutionName", institutionName)
        obj.put("institutionLogoUrl", institutionLogoUrl)
        obj.put("examTitle", examTitle)
        obj.put("examType", examType)
        obj.put("className", className)
        obj.put("subjectName", subjectName)
        obj.put("subjectCode", subjectCode)
        obj.put("chapterOrTopic", chapterOrTopic)
        obj.put("examDate", examDate)
        obj.put("durationText", durationText)
        obj.put("fullMarks", fullMarks)
        obj.put("passMarks", passMarks)
        obj.put("generalInstructions", generalInstructions)
        obj.put("showCandidateNameBox", showCandidateNameBox)
        obj.put("showRollNumberBox", showRollNumberBox)
        obj.put("showRegistrationBox", showRegistrationBox)
        obj.put("showSectionShiftBox", showSectionShiftBox)
        obj.put("showSetCodeBox", showSetCodeBox)
        obj.put("setCode", setCode)
        obj.put("boardName", boardName)
        obj.put("medium", medium)
        obj.put("academicYear", academicYear)
        obj.put("examinationMode", examinationMode)
        obj.put("patternVerificationStatus", patternVerificationStatus)
        obj.put("patternSourceReference", patternSourceReference)
        obj.put("isOmrOptional", isOmrOptional)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject?): ExamHeaderInfo {
            if (obj == null) return ExamHeaderInfo()
            return ExamHeaderInfo(
                institutionName = obj.optString("institutionName", ""),
                institutionLogoUrl = obj.optString("institutionLogoUrl", ""),
                examTitle = obj.optString("examTitle", "বার্ষিক পরীক্ষা - ২০২৬"),
                examType = obj.optString("examType", "বার্ষিক পরীক্ষা"),
                className = obj.optString("className", "দশম শ্রেণি"),
                subjectName = obj.optString("subjectName", "বাংলা সাহিত্য"),
                subjectCode = obj.optString("subjectCode", "১০১"),
                chapterOrTopic = obj.optString("chapterOrTopic", ""),
                examDate = obj.optString("examDate", ""),
                durationText = obj.optString("durationText", "২ ঘণ্টা ৩০ মিনিট"),
                fullMarks = obj.optDouble("fullMarks", 100.0).let { if (it.isNaN() || it <= 0.0) 100.0 else it },
                passMarks = obj.optDouble("passMarks", 33.0).let { if (it.isNaN() || it < 0.0) 33.0 else it },
                generalInstructions = obj.optString(
                    "generalInstructions",
                    "ডান পাশের সংখ্যা প্রশ্নের পূর্ণমান জ্ঞাপক। সকল প্রশ্নের উত্তর স্পষ্ট ও প্রাসঙ্গিক হতে হবে।"
                ),
                showCandidateNameBox = obj.optBoolean("showCandidateNameBox", true),
                showRollNumberBox = obj.optBoolean("showRollNumberBox", true),
                showRegistrationBox = obj.optBoolean("showRegistrationBox", false),
                showSectionShiftBox = obj.optBoolean("showSectionShiftBox", true),
                showSetCodeBox = obj.optBoolean("showSetCodeBox", true),
                setCode = obj.optString("setCode", "ক"),
                boardName = obj.optString("boardName", "WBBSE").ifBlank { "WBBSE" },
                medium = obj.optString("medium", "বাংলা").ifBlank { "বাংলা" },
                academicYear = obj.optString("academicYear", "২০২৬").ifBlank { "২০২৬" },
                examinationMode = obj.optString("examinationMode", WbExaminationMode.STANDARD_SUMMATIVE.id)
                    .ifBlank { WbExaminationMode.STANDARD_SUMMATIVE.id },
                patternVerificationStatus = obj.optString(
                    "patternVerificationStatus",
                    PatternVerificationStatus.CUSTOM_UNVERIFIED.displayText
                ).ifBlank { PatternVerificationStatus.CUSTOM_UNVERIFIED.displayText },
                patternSourceReference = obj.optString("patternSourceReference", ""),
                isOmrOptional = obj.optBoolean("isOmrOptional", true)
            )
        }
    }
}

data class PageDesignConfig(
    val pageSize: PaperPageSize = PaperPageSize.A4,
    val orientation: PaperOrientation = PaperOrientation.PORTRAIT,
    val fontId: String = "noto_serif",
    val englishFontStyle: String = "SERIF",
    val headerTitleSizeSp: Float = 16f,
    val sectionHeaderSizeSp: Float = 12.5f,
    val questionTextSizeSp: Float = 11f,
    val optionTextSizeSp: Float = 10.5f,
    val textAlignment: QuestionTextAlignment = QuestionTextAlignment.LEFT,
    val lineSpacingMultiplier: Float = 1.25f,
    val paragraphSpacingPt: Float = 6f,
    val questionIndentPt: Float = 0f,
    val marginTopMm: Int = 14,
    val marginBottomMm: Int = 14,
    val marginLeftMm: Int = 14,
    val marginRightMm: Int = 14,
    val showHeaderDivider: Boolean = true,
    val showSectionDividers: Boolean = true,
    val showPageNumbers: Boolean = true,
    val showPageBorder: Boolean = false,
    val twoColumnMcqOptions: Boolean = true,
    val watermarkText: String = "",
    val footerText: String = ""
) {
    fun effectivePageDimensionsPt(): Pair<Int, Int> {
        return if (orientation == PaperOrientation.PORTRAIT) {
            pageSize.widthPt to pageSize.heightPt
        } else {
            pageSize.heightPt to pageSize.widthPt
        }
    }

    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("pageSize", pageSize.id)
        obj.put("orientation", orientation.id)
        obj.put("fontId", fontId)
        obj.put("englishFontStyle", englishFontStyle)
        obj.put("headerTitleSizeSp", headerTitleSizeSp.toDouble())
        obj.put("sectionHeaderSizeSp", sectionHeaderSizeSp.toDouble())
        obj.put("questionTextSizeSp", questionTextSizeSp.toDouble())
        obj.put("optionTextSizeSp", optionTextSizeSp.toDouble())
        obj.put("textAlignment", textAlignment.id)
        obj.put("lineSpacingMultiplier", lineSpacingMultiplier.toDouble())
        obj.put("paragraphSpacingPt", paragraphSpacingPt.toDouble())
        obj.put("questionIndentPt", questionIndentPt.toDouble())
        obj.put("marginTopMm", marginTopMm)
        obj.put("marginBottomMm", marginBottomMm)
        obj.put("marginLeftMm", marginLeftMm)
        obj.put("marginRightMm", marginRightMm)
        obj.put("showHeaderDivider", showHeaderDivider)
        obj.put("showSectionDividers", showSectionDividers)
        obj.put("showPageNumbers", showPageNumbers)
        obj.put("showPageBorder", showPageBorder)
        obj.put("twoColumnMcqOptions", twoColumnMcqOptions)
        obj.put("watermarkText", watermarkText)
        obj.put("footerText", footerText)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject?): PageDesignConfig {
            if (obj == null) return PageDesignConfig()
            return PageDesignConfig(
                pageSize = PaperPageSize.fromId(obj.optString("pageSize", "A4")),
                orientation = PaperOrientation.fromId(obj.optString("orientation", "portrait")),
                fontId = obj.optString("fontId", "noto_serif"),
                englishFontStyle = obj.optString("englishFontStyle", "SERIF"),
                headerTitleSizeSp = obj.optDouble("headerTitleSizeSp", 16.0).toFloat().coerceIn(11f, 26f),
                sectionHeaderSizeSp = obj.optDouble("sectionHeaderSizeSp", 12.5).toFloat().coerceIn(9f, 20f),
                questionTextSizeSp = obj.optDouble("questionTextSizeSp", 11.0).toFloat().coerceIn(8f, 18f),
                optionTextSizeSp = obj.optDouble("optionTextSizeSp", 10.5).toFloat().coerceIn(8f, 16f),
                textAlignment = QuestionTextAlignment.fromId(obj.optString("textAlignment", "left")),
                lineSpacingMultiplier = obj.optDouble("lineSpacingMultiplier", 1.25).toFloat().coerceIn(1.0f, 2.2f),
                paragraphSpacingPt = obj.optDouble("paragraphSpacingPt", 6.0).toFloat().coerceIn(2f, 24f),
                questionIndentPt = obj.optDouble("questionIndentPt", 0.0).toFloat().coerceIn(0f, 36f),
                marginTopMm = obj.optInt("marginTopMm", 14).coerceIn(6, 35),
                marginBottomMm = obj.optInt("marginBottomMm", 14).coerceIn(6, 35),
                marginLeftMm = obj.optInt("marginLeftMm", 14).coerceIn(6, 35),
                marginRightMm = obj.optInt("marginRightMm", 14).coerceIn(6, 35),
                showHeaderDivider = obj.optBoolean("showHeaderDivider", true),
                showSectionDividers = obj.optBoolean("showSectionDividers", true),
                showPageNumbers = obj.optBoolean("showPageNumbers", true),
                showPageBorder = obj.optBoolean("showPageBorder", false),
                twoColumnMcqOptions = obj.optBoolean("twoColumnMcqOptions", true),
                watermarkText = obj.optString("watermarkText", ""),
                footerText = obj.optString("footerText", "")
            )
        }
    }
}

data class SectionMarksSubtotal(
    val sectionId: String,
    val sectionTitle: String,
    val questionCount: Int,
    val subtotalMarks: Double
)

data class MarksValidationSummary(
    val configuredFullMarks: Double,
    val calculatedTotalMarks: Double,
    val sectionSubtotals: List<SectionMarksSubtotal>,
    val isMatched: Boolean,
    val difference: Double,
    val statusMessageBn: String
)

data class QuestionPaperDocument(
    val id: String = UUID.randomUUID().toString(),
    val ownerUid: String = QuestionItem.GUEST_OWNER_KEY,
    val ownerName: String = "ব্যবহারকারী",
    val examInfo: ExamHeaderInfo = ExamHeaderInfo(),
    val paperMode: QuestionPaperMode = QuestionPaperMode.MIXED,
    val sections: List<QuestionSection> = listOf(
        QuestionSection(
            id = "sec_mcq",
            title = "ক বিভাগ — বহুনির্বাচনি প্রশ্ন",
            instruction = "সঠিক উত্তরটি নির্বাচন করো।"
        ),
        QuestionSection(
            id = "sec_written",
            title = "খ বিভাগ — সৃজনশীল ও লিখিত প্রশ্ন",
            instruction = "প্রদত্ত উদ্দীপক ও প্রশ্নগুলোর যথাযথ উত্তর দাও।"
        )
    ),
    val pageDesign: PageDesignConfig = PageDesignConfig(),
    val isDraft: Boolean = false,
    val isSharedPublicly: Boolean = false,
    val shareId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun allQuestions(): List<QuestionItem> = sections.flatMap { it.questions }

    fun mcqCount(): Int = allQuestions().count { it.isMcq }

    fun writtenCount(): Int = allQuestions().count { !it.isMcq }

    fun totalQuestionsCount(): Int = allQuestions().size

    fun validateMarks(): MarksValidationSummary {
        val subtotals = sections.map { sec ->
            SectionMarksSubtotal(
                sectionId = sec.id,
                sectionTitle = sec.title,
                questionCount = sec.questions.size,
                subtotalMarks = sec.sectionTotalMarks()
            )
        }
        val calcTotal = subtotals.sumOf { it.subtotalMarks }
        val diff = calcTotal - examInfo.fullMarks
        val matched = abs(diff) < 0.001
        val msg = when {
            matched -> "✅ পূর্ণমান (${formatMarksBengali(examInfo.fullMarks)}) এবং প্রশ্নের মোট নম্বর (${formatMarksBengali(calcTotal)}) সম্পূর্ণ মিলেছে।"
            diff < 0 -> "⚠️ সতর্কতা: নির্ধারিত পূর্ণমান ${formatMarksBengali(examInfo.fullMarks)}, কিন্তু প্রশ্নের যোগফল ${formatMarksBengali(calcTotal)} (${formatMarksBengali(abs(diff))} নম্বর কম)।"
            else -> "⚠️ সতর্কতা: নির্ধারিত পূর্ণমান ${formatMarksBengali(examInfo.fullMarks)}, কিন্তু প্রশ্নের যোগফল ${formatMarksBengali(calcTotal)} (${formatMarksBengali(diff)} নম্বর বেশি)।"
        }
        return MarksValidationSummary(
            configuredFullMarks = examInfo.fullMarks,
            calculatedTotalMarks = calcTotal,
            sectionSubtotals = subtotals,
            isMatched = matched,
            difference = diff,
            statusMessageBn = msg
        )
    }

    fun toJson(includeAnswers: Boolean = true): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("ownerUid", ownerUid)
        obj.put("ownerName", ownerName)
        obj.put("title", examInfo.examTitle.ifBlank { "প্রশ্নপত্র" })
        obj.put("examInfo", examInfo.toJson())
        obj.put("paperMode", paperMode.id)
        val secArr = JSONArray()
        sections.forEach { secArr.put(it.toJson(includeAnswers = includeAnswers)) }
        obj.put("sections", secArr)
        obj.put("pageDesign", pageDesign.toJson())
        obj.put("isDraft", isDraft)
        obj.put("isSharedPublicly", isSharedPublicly)
        obj.put("shareId", shareId)
        obj.put("createdAt", createdAt)
        obj.put("updatedAt", updatedAt)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): QuestionPaperDocument {
            val secList = mutableListOf<QuestionSection>()
            val secArr = obj.optJSONArray("sections")
            if (secArr != null) {
                for (i in 0 until secArr.length()) {
                    val sObj = secArr.optJSONObject(i)
                    if (sObj != null) {
                        secList.add(QuestionSection.fromJson(sObj))
                    }
                }
            }
            if (secList.isEmpty()) {
                secList.add(
                    QuestionSection(
                        id = "sec_default",
                        title = "ক বিভাগ",
                        instruction = "সকল প্রশ্নের উত্তর দাও।"
                    )
                )
            }
            return QuestionPaperDocument(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                ownerUid = obj.optString("ownerUid").ifBlank { QuestionItem.GUEST_OWNER_KEY },
                ownerName = obj.optString("ownerName", "ব্যবহারকারী"),
                examInfo = ExamHeaderInfo.fromJson(obj.optJSONObject("examInfo")),
                paperMode = QuestionPaperMode.fromId(obj.optString("paperMode")),
                sections = secList,
                pageDesign = PageDesignConfig.fromJson(obj.optJSONObject("pageDesign")),
                isDraft = obj.optBoolean("isDraft", false),
                isSharedPublicly = obj.optBoolean("isSharedPublicly", false),
                shareId = obj.optString("shareId", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }
}

data class QuestionMakerDashboardStats(
    val ownerUid: String = QuestionItem.GUEST_OWNER_KEY,
    val ownerRoleLabelBn: String = "অতিথি মোড (লোকাল)",
    val totalSavedPapers: Int = 0,
    val totalMcqQuestions: Int = 0,
    val totalWrittenQuestions: Int = 0,
    val totalQuestionBankItems: Int = 0,
    val totalDraftPapers: Int = 0,
    val totalSharedByMe: Int = 0,
    val hasImportableGuestData: Boolean = false
)

fun toBengaliDigits(input: String): String {
    val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') {
            sb.append(map[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun toBengaliNumber(number: Int): String = toBengaliDigits(number.toString())

fun formatMarksBengali(marks: Double): String {
    val formatted = if (abs(marks - marks.toLong()) < 0.001) {
        marks.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", marks).trimEnd('0').trimEnd('.')
    }
    return toBengaliDigits(formatted)
}
