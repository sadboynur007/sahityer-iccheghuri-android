package com.example.service

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.BoardExamConfigurationEngine
import com.example.data.model.PatternVerificationStatus
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionTextAlignment
import com.example.data.model.WrittenQuestionSubtype
import com.example.data.model.formatMarksBengali
import com.example.data.model.toBengaliNumber
import com.example.ui.theme.BengaliFont
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class GeneratedPdfResult(
    val pdfFile: File,
    val pageCount: Int,
    val isAnswerKey: Boolean,
    val fileSizeBytes: Long,
    val renderedPages: List<Bitmap> = emptyList(),
    val pageTextManifest: List<String> = emptyList(),
    val effectiveVerificationBadge: String = PatternVerificationStatus.UNVERIFIED_REQUIRED_LABEL
)

/**
 * PHASE 5 — Professional West Bengal Board-Style Question Paper & Answer Key PDF Generator.
 *
 * Strictly enforces:
 * 1. Pure Black & White (`Color.BLACK` / `Color.WHITE`) monochrome print-ready output.
 * 2. Exact A4 Portrait default (`595 x 842 pt`) with `setIncludePad(true)` so Bengali
 *    matras (কার-ফলা) and conjuncts (যুক্তাক্ষর) are NEVER clipped at top or bottom.
 * 3. Mathematical symbols, chemical equations (`->` -> `→`, `<=>` -> `⇌`), and both
 *    Unicode (`²`, `₂`) and caret/underscore (`x^2`, `H_2O`) Superscript/Subscript spans.
 * 4. Explicit Verification Status badge (`VERIFIED_BOARD_FRAMEWORK` vs
 *    `Custom Model Pattern — Official Pattern Not Verified`) — never misrepresents a
 *    Custom Pattern as an official government board question paper.
 * 5. Full Header on Page 1 and compact Running Header on Page 2+, with Roll Number slot
 *    and Bengali page numbering (`পৃষ্ঠা ১ / ৩`) in the footer.
 * 6. Automatic Page Break with zero text clipping, zero question duplication, zero missing
 *    questions, and zero trailing blank pages.
 * 7. Embeds searchable/inspectable PDF metadata & text manifest stream alongside high-DPI
 *    rasterized page streams.
 */
class QuestionPaperPdfGenerator(private val context: Context) {

    companion object {
        private const val MM_TO_PT = 2.83465f
        private const val RENDER_SCALE = 2.0f

        private val CARET_SUPERSCRIPT_REGEX = Regex("\\^(\\{[^}]+\\}|[0-9+\\-nmkxyzab]+)")
        private val UNDERSCORE_SUBSCRIPT_REGEX = Regex("(?<=[A-Za-z0-9)\\]])_(\\{[^}]+\\}|[0-9+\\-nmkxyzab]+)")

        /**
         * Normalizes chemical reaction arrows and builds a [CharSequence] with native
         * [SuperscriptSpan] and [SubscriptSpan] for caret (`^`) and subscript (`_`) notation
         * while preserving all Unicode superscripts/subscripts (`⁰¹²³⁴⁵⁶⁷⁸⁹₀₁₂₃₄₅₆₇₈₉`).
         */
        fun formatScientificAndMathSpannable(
            rawText: String,
            underlineAll: Boolean = false,
            boldPrefixLength: Int = 0
        ): CharSequence {
            if (rawText.isEmpty()) return " "
            val arrowNormalized = rawText
                .replace("<=>", "⇌")
                .replace("<->", "↔")
                .replace("->", "→")
                .replace(">=", "≥")
                .replace("<=", "≤")
                .replace("!=", "≠")

            val ssb = SpannableStringBuilder()
            var idx = 0
            val len = arrowNormalized.length

            while (idx < len) {
                val ch = arrowNormalized[idx]
                if (ch == '^' && idx + 1 < len) {
                    val match = CARET_SUPERSCRIPT_REGEX.find(arrowNormalized, idx)
                    if (match != null && match.range.first == idx) {
                        val content = match.groupValues[1].removeSurrounding("{", "}")
                        val start = ssb.length
                        ssb.append(content)
                        val end = ssb.length
                        if (end > start) {
                            ssb.setSpan(SuperscriptSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            ssb.setSpan(RelativeSizeSpan(0.75f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        idx = match.range.last + 1
                        continue
                    }
                } else if (ch == '_' && idx > 0 && idx + 1 < len) {
                    val prev = arrowNormalized[idx - 1]
                    if (prev.isLetterOrDigit() || prev == ')' || prev == ']') {
                        val match = UNDERSCORE_SUBSCRIPT_REGEX.find(arrowNormalized, idx)
                        if (match != null && match.range.first == idx) {
                            val content = match.groupValues[1].removeSurrounding("{", "}")
                            val start = ssb.length
                            ssb.append(content)
                            val end = ssb.length
                            if (end > start) {
                                ssb.setSpan(SubscriptSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                ssb.setSpan(RelativeSizeSpan(0.75f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            idx = match.range.last + 1
                            continue
                        }
                    }
                }
                ssb.append(ch)
                idx++
            }

            if (boldPrefixLength > 0 && boldPrefixLength <= ssb.length) {
                ssb.setSpan(StyleSpan(Typeface.BOLD), 0, boldPrefixLength, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (underlineAll && ssb.isNotEmpty()) {
                ssb.setSpan(UnderlineSpan(), 0, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return ssb
        }

        /**
         * Resolves the strict Pattern Verification Status label for the PDF header/footer:
         * Either `VERIFIED_BOARD_FRAMEWORK` or `Custom Model Pattern — Official Pattern Not Verified`.
         */
        fun resolveStrictVerificationBadge(document: QuestionPaperDocument): String {
            val rawStatus = document.examInfo.patternVerificationStatus.trim()
            if (rawStatus != BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT) {
                return PatternVerificationStatus.UNVERIFIED_REQUIRED_LABEL
            }
            val boardState = runCatching {
                BoardExamConfigurationEngine.createInitialStateFromExamInfo(document.examInfo)
            }.getOrNull() ?: return PatternVerificationStatus.UNVERIFIED_REQUIRED_LABEL

            val safety = BoardExamConfigurationEngine.validatePaperBoardAndMarksSafety(
                document = document,
                referenceProfile = boardState.resolvedProfile
            )
            return if (safety.canProceedAsVerifiedBoardPattern) {
                BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT
            } else {
                PatternVerificationStatus.UNVERIFIED_REQUIRED_LABEL
            }
        }
    }

    fun loadSafeTypeface(fontId: String, style: Int = Typeface.NORMAL): Typeface {
        val base = try {
            val bengaliFont = BengaliFont.fromId(fontId)
            ResourcesCompat.getFont(context, bengaliFont.fontResId)
        } catch (_: Throwable) {
            null
        } ?: Typeface.SERIF
        return try {
            if (style == Typeface.NORMAL) base else Typeface.create(base, style)
        } catch (_: Throwable) {
            base
        }
    }

    /**
     * Generates either a Question Paper PDF (`includeAnswerKey = false`) or an
     * Answer Key PDF (`includeAnswerKey = true`) completely offline in Pure Black & White.
     */
    fun generatePdfDocumentFile(
        document: QuestionPaperDocument,
        includeAnswerKey: Boolean,
        outputDir: File = File(context.cacheDir, "shared_question_papers").apply { mkdirs() },
        customFileName: String? = null
    ): GeneratedPdfResult {
        outputDir.mkdirs()
        val safeTitle = document.examInfo.examTitle
            .replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            .trim('_')
            .ifBlank { "Question_Paper" }
            .take(40)
        val suffix = if (includeAnswerKey) "Answer_Key" else "Question_Paper"
        val fileName = customFileName?.takeIf { it.isNotBlank() }
            ?: "${safeTitle}_${suffix}_${document.id.take(6)}.pdf"
        val targetFile = File(outputDir, if (fileName.endsWith(".pdf")) fileName else "$fileName.pdf")

        val design = document.pageDesign
        val info = document.examInfo
        val verificationBadge = resolveStrictVerificationBadge(document)

        val (pageWidthPt, pageHeightPt) = design.effectivePageDimensionsPt()
        val bitmapWidthPx = (pageWidthPt * RENDER_SCALE).roundToInt().coerceAtLeast(420)
        val bitmapHeightPx = (pageHeightPt * RENDER_SCALE).roundToInt().coerceAtLeast(420)

        val marginLeft = (design.marginLeftMm * MM_TO_PT).coerceIn(20f, pageWidthPt * 0.20f)
        val marginRight = (design.marginRightMm * MM_TO_PT).coerceIn(20f, pageWidthPt * 0.20f)
        val marginTop = (design.marginTopMm * MM_TO_PT).coerceIn(20f, pageHeightPt * 0.18f)
        val marginBottom = (design.marginBottomMm * MM_TO_PT).coerceIn(26f, pageHeightPt * 0.18f)

        val contentWidth = (pageWidthPt - marginLeft - marginRight).coerceAtLeast(180f)
        val footerReservedHeight = 24f
        val contentBottomLimit = pageHeightPt - marginBottom - footerReservedHeight

        val regularTypeface = loadSafeTypeface(design.fontId, Typeface.NORMAL)
        val boldTypeface = loadSafeTypeface(design.fontId, Typeface.BOLD)
        val italicTypeface = loadSafeTypeface(design.fontId, Typeface.ITALIC)

        // Pure Black & White Paint Palette (Strict Monochrome Print Quality)
        val solidBlackLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.9f
            style = Paint.Style.STROKE
        }
        val doubleRuleThickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 1.4f
            style = Paint.Style.STROKE
        }
        val thinBlackBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }
        val dottedBlackLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.65f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(2.5f, 2.5f), 0f)
        }
        val whiteFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        val renderedBitmaps = mutableListOf<Bitmap>()
        val pageTextBuilders = mutableListOf<StringBuilder>()
        var currentPageNumber = 0
        var currentBitmap: Bitmap? = null
        var currentCanvas: Canvas? = null
        var currentPageHasBodyContent = false
        var cursorY = marginTop

        fun recordTextOnCurrentPage(text: String) {
            if (text.isBlank()) return
            val sb = pageTextBuilders.lastOrNull() ?: return
            sb.append(text.trim()).append('\n')
        }

        fun closeOpenPageCanvas() {
            val bmp = currentBitmap ?: return
            val canvas = currentCanvas ?: return
            canvas.restore()
            renderedBitmaps.add(bmp)
            currentBitmap = null
            currentCanvas = null
        }

        fun drawCompactContinuationHeader(canvas: Canvas) {
            val contParts = mutableListOf<String>()
            if (info.examTitle.isNotBlank()) contParts.add(info.examTitle)
            if (info.className.isNotBlank()) contParts.add(info.className)
            if (info.subjectName.isNotBlank()) contParts.add(info.subjectName)
            if (info.showSetCodeBox && info.setCode.isNotBlank()) contParts.add("সেট: ${info.setCode}")
            val leftHeader = contParts.joinToString(" • ").ifBlank { "প্রশ্নপত্র" }
            val rightHeader = "পৃষ্ঠা ${toBengaliNumber(currentPageNumber)}"

            val runPaint = createTextPaint(boldTypeface, 8.8f, Color.BLACK)
            val runLayout = buildStaticLayout(
                text = leftHeader,
                paint = runPaint,
                widthPt = (contentWidth * 0.76f).roundToInt(),
                alignment = Layout.Alignment.ALIGN_NORMAL,
                lineSpacingMult = 1.1f
            )
            drawStaticLayout(canvas, runLayout, marginLeft, cursorY)
            val rightW = runPaint.measureText(rightHeader)
            canvas.drawText(rightHeader, pageWidthPt - marginRight - rightW, cursorY + 9f, runPaint)
            cursorY += runLayout.height + 3f
            canvas.drawLine(marginLeft, cursorY, pageWidthPt - marginRight, cursorY, thinBlackBorderPaint)
            cursorY += 6f
            recordTextOnCurrentPage("$leftHeader | $rightHeader")
        }

        fun startNewPage(isFirstPage: Boolean = false): Canvas {
            closeOpenPageCanvas()
            currentPageNumber++
            pageTextBuilders.add(StringBuilder())
            val bmp = Bitmap.createBitmap(bitmapWidthPx, bitmapHeightPx, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            val canvas = Canvas(bmp)
            canvas.save()
            canvas.scale(RENDER_SCALE, RENDER_SCALE)

            if (design.showPageBorder) {
                val borderInset = (marginLeft * 0.45f).coerceAtLeast(10f)
                val borderRect = RectF(
                    borderInset,
                    borderInset,
                    pageWidthPt - borderInset,
                    pageHeightPt - borderInset
                )
                canvas.drawRect(borderRect, solidBlackLinePaint)
            }

            currentBitmap = bmp
            currentCanvas = canvas
            currentPageHasBodyContent = false
            cursorY = marginTop

            if (!isFirstPage) {
                drawCompactContinuationHeader(canvas)
            }
            return canvas
        }

        fun ensureSpace(requiredHeightPt: Float): Canvas {
            val activeCanvas = currentCanvas ?: return startNewPage(isFirstPage = false)
            return if (cursorY + requiredHeightPt > contentBottomLimit && currentPageHasBodyContent) {
                startNewPage(isFirstPage = false)
            } else {
                activeCanvas
            }
        }

        var canvas = startNewPage(isFirstPage = true)

        // =====================================================================
        // 1. FIRST PAGE WEST BENGAL BOARD-STYLE HEADER BLOCK (PURE BLACK & WHITE)
        // =====================================================================
        val centerAlign = Layout.Alignment.ALIGN_CENTER
        val bodyAlign = when (design.textAlignment) {
            QuestionTextAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        val effectiveLineSpacing = design.lineSpacingMultiplier.coerceAtLeast(1.22f)

        // Board & Verification Status Top Banner
        val boardLabel = info.boardName.ifBlank { "WBBSE" }
        val statusDisplayLine = if (verificationBadge == BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT) {
            "বোর্ড কাঠামো: $boardLabel  •  [$verificationBadge]"
        } else {
            "কাঠামো: $boardLabel  •  [$verificationBadge]"
        }
        val statusPaint = createTextPaint(boldTypeface, 8.5f, Color.BLACK)
        val statusLayout = buildStaticLayout(statusDisplayLine, statusPaint, contentWidth.roundToInt(), centerAlign, 1.15f)
        val statusBoxRect = RectF(marginLeft, cursorY, pageWidthPt - marginRight, cursorY + statusLayout.height + 6f)
        canvas.drawRect(statusBoxRect, whiteFillPaint)
        canvas.drawRect(statusBoxRect, thinBlackBorderPaint)
        drawStaticLayout(canvas, statusLayout, marginLeft, cursorY + 3f)
        cursorY += statusLayout.height + 9f
        recordTextOnCurrentPage(statusDisplayLine)

        // School / Institution Name
        if (info.institutionName.isNotBlank()) {
            val instPaint = createTextPaint(boldTypeface, design.headerTitleSizeSp, Color.BLACK)
            val instLayout = buildStaticLayout(info.institutionName, instPaint, contentWidth.roundToInt(), centerAlign, effectiveLineSpacing)
            drawStaticLayout(canvas, instLayout, marginLeft, cursorY)
            cursorY += instLayout.height + 2f
            recordTextOnCurrentPage(info.institutionName)
        }

        // Examination Title & Academic Year
        val baseTitle = info.examTitle.ifBlank { info.examType.ifBlank { "পরীক্ষা" } }
        val yearSuffix = if (info.academicYear.isNotBlank() && !baseTitle.contains(info.academicYear)) {
            " (${info.academicYear})"
        } else ""
        val titleText = if (includeAnswerKey) {
            "$baseTitle$yearSuffix — উত্তরমালা ও সমাধান (Answer Key)"
        } else {
            "$baseTitle$yearSuffix"
        }
        val titlePaint = createTextPaint(boldTypeface, (design.headerTitleSizeSp - 1.5f).coerceAtLeast(12f), Color.BLACK)
        val titleLayout = buildStaticLayout(titleText, titlePaint, contentWidth.roundToInt(), centerAlign, effectiveLineSpacing)
        drawStaticLayout(canvas, titleLayout, marginLeft, cursorY)
        cursorY += titleLayout.height + 3f
        recordTextOnCurrentPage(titleText)

        // Class, Subject, Subject Code, Academic Year, Set Code, Chapter
        val metaParts = mutableListOf<String>()
        if (info.className.isNotBlank()) metaParts.add("শ্রেণি: ${info.className}")
        if (info.subjectName.isNotBlank()) metaParts.add("বিষয়: ${info.subjectName}")
        if (info.subjectCode.isNotBlank()) metaParts.add("বিষয় কোড: ${info.subjectCode}")
        if (info.academicYear.isNotBlank()) metaParts.add("শিক্ষাবর্ষ: ${info.academicYear}")
        if (info.showSetCodeBox && info.setCode.isNotBlank()) metaParts.add("সেট: ${info.setCode}")
        if (info.chapterOrTopic.isNotBlank()) metaParts.add("অধ্যায়: ${info.chapterOrTopic}")

        if (metaParts.isNotEmpty()) {
            val metaLine = metaParts.joinToString("   |   ")
            val metaPaint = createTextPaint(boldTypeface, design.questionTextSizeSp, Color.BLACK)
            val metaLayout = buildStaticLayout(metaLine, metaPaint, contentWidth.roundToInt(), centerAlign, 1.2f)
            drawStaticLayout(canvas, metaLayout, marginLeft, cursorY)
            cursorY += metaLayout.height + 4f
            recordTextOnCurrentPage(metaLine)
        }

        // Left: Time & Date | Right: Full Marks & Pass Marks (Wrapped safely so they never overlap)
        val leftMeta = buildString {
            if (info.durationText.isNotBlank()) append("সময়: ${info.durationText}")
            if (info.examDate.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append("তারিখ: ${info.examDate}")
            }
        }
        val rightMeta = buildString {
            append("পূর্ণমান: ${formatMarksBengali(info.fullMarks)}")
            if (info.passMarks > 0.0) {
                append(" (পাস নম্বর: ${formatMarksBengali(info.passMarks)})")
            }
        }
        val metaBoldPaint = createTextPaint(boldTypeface, design.questionTextSizeSp, Color.BLACK)
        val halfMetaWidth = ((contentWidth - 10f) / 2f).roundToInt().coerceAtLeast(80)
        val leftMetaLayout = buildStaticLayout(leftMeta, metaBoldPaint, halfMetaWidth, Layout.Alignment.ALIGN_NORMAL, 1.15f)
        val rightMetaLayout = buildStaticLayout(rightMeta, metaBoldPaint, halfMetaWidth, Layout.Alignment.ALIGN_OPPOSITE, 1.15f)
        drawStaticLayout(canvas, leftMetaLayout, marginLeft, cursorY)
        drawStaticLayout(canvas, rightMetaLayout, marginLeft + halfMetaWidth + 10f, cursorY)
        cursorY += max(leftMetaLayout.height, rightMetaLayout.height) + 4f
        recordTextOnCurrentPage("$leftMeta | $rightMeta")

        if (design.showHeaderDivider) {
            canvas.drawLine(marginLeft, cursorY, pageWidthPt - marginRight, cursorY, doubleRuleThickPaint)
            canvas.drawLine(marginLeft, cursorY + 2.2f, pageWidthPt - marginRight, cursorY + 2.2f, thinBlackBorderPaint)
            cursorY += 7f
        }

        // Candidate Name / Roll Number / Registration / Section Box
        if (!includeAnswerKey && (info.showCandidateNameBox || info.showRollNumberBox || info.showRegistrationBox || info.showSectionShiftBox)) {
            val candidateFields = mutableListOf<String>()
            if (info.showCandidateNameBox) candidateFields.add("পরীক্ষার্থীর নাম: ..........................................")
            if (info.showRollNumberBox) candidateFields.add("রোল নম্বর: ......................")
            if (info.showRegistrationBox) candidateFields.add("রেজি. নম্বর: ......................")
            if (info.showSectionShiftBox) candidateFields.add("বিভাগ/শাখা: ................")

            val candText = candidateFields.joinToString("   ")
            val candPaint = createTextPaint(regularTypeface, (design.questionTextSizeSp - 0.5f).coerceAtLeast(9f), Color.BLACK)
            val candLayout = buildStaticLayout(candText, candPaint, (contentWidth - 14f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.25f)
            val boxRect = RectF(marginLeft, cursorY, pageWidthPt - marginRight, cursorY + candLayout.height + 8f)
            canvas.drawRect(boxRect, whiteFillPaint)
            canvas.drawRect(boxRect, thinBlackBorderPaint)
            drawStaticLayout(canvas, candLayout, marginLeft + 7f, cursorY + 4f)
            cursorY += candLayout.height + 12f
            recordTextOnCurrentPage(candText)
        }

        // General Instructions or Answer Key Summary
        if (includeAnswerKey) {
            val validation = document.validateMarks()
            val summaryText = "নম্বর যাচাই: নির্ধারিত পূর্ণমান ${formatMarksBengali(validation.configuredFullMarks)} | গণনাযোগ্য মোট নম্বর: ${formatMarksBengali(validation.calculatedTotalMarks)} | মোট প্রশ্ন: ${toBengaliNumber(document.totalQuestionsCount())}টি"
            val sumPaint = createTextPaint(boldTypeface, design.optionTextSizeSp, Color.BLACK)
            val sumLayout = buildStaticLayout(summaryText, sumPaint, (contentWidth - 14f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.2f)
            val sumRect = RectF(marginLeft, cursorY, pageWidthPt - marginRight, cursorY + sumLayout.height + 8f)
            canvas.drawRect(sumRect, whiteFillPaint)
            canvas.drawRect(sumRect, solidBlackLinePaint)
            drawStaticLayout(canvas, sumLayout, marginLeft + 7f, cursorY + 4f)
            cursorY += sumLayout.height + 12f
            recordTextOnCurrentPage(summaryText)
        } else if (info.generalInstructions.isNotBlank()) {
            val instNotePaint = createTextPaint(italicTypeface, (design.optionTextSizeSp - 0.3f).coerceAtLeast(9f), Color.BLACK)
            val instText = "সাধারণ নির্দেশিকা: ${info.generalInstructions}"
            val instNoteLayout = buildStaticLayout(instText, instNotePaint, contentWidth.roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.2f)
            drawStaticLayout(canvas, instNoteLayout, marginLeft, cursorY)
            cursorY += instNoteLayout.height + 6f
            recordTextOnCurrentPage(instText)
        }

        currentPageHasBodyContent = true

        // =====================================================================
        // 2. SECTIONS & QUESTIONS RENDERING (PURE BLACK & WHITE, ZERO CLIPPING)
        // =====================================================================
        val qPaint = createTextPaint(regularTypeface, design.questionTextSizeSp, Color.BLACK)
        val qBoldPaint = createTextPaint(boldTypeface, design.questionTextSizeSp, Color.BLACK)
        val stimulusRegularPaint = createTextPaint(regularTypeface, (design.questionTextSizeSp - 0.3f).coerceAtLeast(9.5f), Color.BLACK)
        val stimulusItalicPaint = createTextPaint(italicTypeface, (design.questionTextSizeSp - 0.3f).coerceAtLeast(9.5f), Color.BLACK)
        val optPaint = createTextPaint(regularTypeface, design.optionTextSizeSp, Color.BLACK)
        val ansPaint = createTextPaint(boldTypeface, design.optionTextSizeSp, Color.BLACK)
        val expPaint = createTextPaint(regularTypeface, (design.optionTextSizeSp - 0.3f).coerceAtLeast(9f), Color.BLACK)
        val marksPaint = createTextPaint(boldTypeface, design.optionTextSizeSp, Color.BLACK)
        val specialInstPaint = createTextPaint(italicTypeface, (design.optionTextSizeSp - 0.4f).coerceAtLeast(8.8f), Color.BLACK)

        for (section in document.sections) {
            if (section.questions.isEmpty() && document.sections.size > 1) continue

            val secMarks = section.sectionTotalMarks()
            val secTitleText = buildString {
                append(section.title.ifBlank { "বিভাগ" })
                if (section.subtitle.isNotBlank()) {
                    append("  [${section.subtitle}]")
                } else if (secMarks > 0.0) {
                    append("  (পূর্ণমান: ${formatMarksBengali(secMarks)})")
                }
            }

            val effectiveInstruction = buildString {
                if (section.instruction.isNotBlank()) {
                    append(section.instruction.trim())
                }
                if (section.compulsoryQuestionCount > 0 && section.questions.size > section.compulsoryQuestionCount) {
                    val optExtra = section.questions.size - section.compulsoryQuestionCount
                    val optNote = "মোট ${toBengaliNumber(section.questions.size)}টি প্রশ্নের মধ্যে যেকোনো ${toBengaliNumber(section.compulsoryQuestionCount)}টি প্রশ্নের উত্তর দাও (বিকল্প প্রশ্ন: ${toBengaliNumber(optExtra)}টি)।"
                    if (!contains(toBengaliNumber(section.compulsoryQuestionCount))) {
                        if (isNotEmpty()) append(" ")
                        append(optNote)
                    }
                }
            }

            val secPaint = createTextPaint(boldTypeface, design.sectionHeaderSizeSp, Color.BLACK)
            val secTitleLayout = buildStaticLayout(secTitleText, secPaint, (contentWidth - 12f).roundToInt(), centerAlign, 1.2f)
            val secInstLayout = if (effectiveInstruction.isNotBlank()) {
                buildStaticLayout(
                    effectiveInstruction,
                    createTextPaint(italicTypeface, (design.optionTextSizeSp - 0.3f).coerceAtLeast(9f), Color.BLACK),
                    contentWidth.roundToInt(),
                    centerAlign,
                    1.2f
                )
            } else null

            val totalSecHeaderHeight = secTitleLayout.height + (secInstLayout?.height ?: 0) + 20f
            canvas = ensureSpace(totalSecHeaderHeight)

            val secBox = RectF(marginLeft, cursorY, pageWidthPt - marginRight, cursorY + secTitleLayout.height + 8f)
            canvas.drawRect(secBox, whiteFillPaint)
            if (design.showSectionDividers) {
                canvas.drawRect(secBox, solidBlackLinePaint)
            } else {
                canvas.drawLine(marginLeft, secBox.bottom, pageWidthPt - marginRight, secBox.bottom, thinBlackBorderPaint)
            }
            drawStaticLayout(canvas, secTitleLayout, marginLeft + 6f, cursorY + 4f)
            cursorY += secTitleLayout.height + 10f
            recordTextOnCurrentPage(secTitleText)

            if (secInstLayout != null) {
                drawStaticLayout(canvas, secInstLayout, marginLeft, cursorY)
                cursorY += secInstLayout.height + 6f
                recordTextOnCurrentPage(effectiveInstruction)
            }

            currentPageHasBodyContent = true

            section.questions.forEachIndexed { index, q ->
                val qNumBn = toBengaliNumber(index + 1)
                val indent = design.questionIndentPt.coerceIn(0f, 30f)
                val marksText = "[${formatMarksBengali(q.marks)}]"
                val marksWidth = marksPaint.measureText(marksText) + 10f
                val questionAvailableWidth = (contentWidth - indent - marksWidth).coerceAtLeast(120f).roundToInt()

                val specInstLayout = if (q.specialInstruction.isNotBlank()) {
                    val specSpannable = formatScientificAndMathSpannable("নির্দেশ: ${q.specialInstruction}")
                    buildStaticLayout(specSpannable, specialInstPaint, (contentWidth - indent).roundToInt(), bodyAlign, effectiveLineSpacing)
                } else null

                val stimLayout = if (q.stimulusText.isNotBlank()) {
                    val activeStimPaint = if (q.isItalicStimulus) stimulusItalicPaint else stimulusRegularPaint
                    val stimSpannable = formatScientificAndMathSpannable("উদ্দীপক / পাঠ্যাংশ: ${q.stimulusText}")
                    buildStaticLayout(stimSpannable, activeStimPaint, (contentWidth - indent - 10f).roundToInt(), bodyAlign, effectiveLineSpacing)
                } else null

                val subtypePrefix = if (!q.isMcq && q.writtenSubtype != WrittenQuestionSubtype.SHORT) {
                    "(${q.writtenSubtype.labelBn.substringAfter(". ").substringBefore(" (")}) "
                } else ""
                val prefixPart = "$qNumBn. $subtypePrefix"
                val rawFullQText = "$prefixPart${q.questionText}"
                val formattedQText = formatScientificAndMathSpannable(
                    rawText = rawFullQText,
                    underlineAll = q.isUnderlineHeading,
                    boldPrefixLength = prefixPart.length
                )
                val activeQPaint = if (q.isBoldQuestion) qBoldPaint else qPaint
                val qLayout = buildStaticLayout(formattedQText, activeQPaint, questionAvailableWidth, bodyAlign, effectiveLineSpacing)

                // Optional local diagram/image loading (if q.imageUrl points to an existing local file)
                val questionDiagramBitmap: Bitmap? = loadQuestionDiagramBitmapIfLocal(q.imageUrl)
                val diagramDrawHeightPt = if (questionDiagramBitmap != null) {
                    val maxDiagramW = (contentWidth - indent - 20f).coerceAtMost(240f)
                    val ratio = questionDiagramBitmap.height.toFloat() / questionDiagramBitmap.width.coerceAtLeast(1).toFloat()
                    (maxDiagramW * ratio).coerceIn(36f, 130f)
                } else 0f
                val diagramPlaceholderLayout = if (questionDiagramBitmap == null && q.imageUrl.isNotBlank()) {
                    buildStaticLayout(
                        "[চিত্র / লেখচিত্র: ${q.imageUrl.substringAfterLast('/').take(45)}]",
                        specialInstPaint,
                        (contentWidth - indent - 16f).roundToInt(),
                        Layout.Alignment.ALIGN_CENTER,
                        1.15f
                    )
                } else null

                val optionLabels = listOf("ক", "খ", "গ", "ঘ")
                val normOpts = q.normalizedOptions()

                var optionsBlockHeight = 0f
                var optLayoutsSingleCol: List<StaticLayout> = emptyList()
                var optLayoutsTwoCol: List<Pair<StaticLayout, StaticLayout>> = emptyList()
                val colWidth = ((contentWidth - indent - 16f) / 2f).coerceAtLeast(70f).roundToInt()

                if (q.isMcq) {
                    if (design.twoColumnMcqOptions) {
                        val row1Left = buildStaticLayout(
                            formatScientificAndMathSpannable("(${optionLabels[0]}) ${normOpts[0]}"),
                            optPaint,
                            colWidth,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        val row1Right = buildStaticLayout(
                            formatScientificAndMathSpannable("(${optionLabels[1]}) ${normOpts[1]}"),
                            optPaint,
                            colWidth,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        val row2Left = buildStaticLayout(
                            formatScientificAndMathSpannable("(${optionLabels[2]}) ${normOpts[2]}"),
                            optPaint,
                            colWidth,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        val row2Right = buildStaticLayout(
                            formatScientificAndMathSpannable("(${optionLabels[3]}) ${normOpts[3]}"),
                            optPaint,
                            colWidth,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        optLayoutsTwoCol = listOf(row1Left to row1Right, row2Left to row2Right)
                        optionsBlockHeight = max(row1Left.height, row1Right.height) + max(row2Left.height, row2Right.height) + 8f
                    } else {
                        optLayoutsSingleCol = normOpts.mapIndexed { optIdx, optText ->
                            buildStaticLayout(
                                formatScientificAndMathSpannable("(${optionLabels[optIdx]}) $optText"),
                                optPaint,
                                (contentWidth - indent - 12f).roundToInt(),
                                Layout.Alignment.ALIGN_NORMAL,
                                1.2f
                            )
                        }
                        optionsBlockHeight = optLayoutsSingleCol.sumOf { it.height + 2 }.toFloat() + 4f
                    }
                } else if (q.writtenSubtype == WrittenQuestionSubtype.MATCHING &&
                    (q.matchingLeftItems.isNotEmpty() || q.matchingRightItems.isNotEmpty())
                ) {
                    val rows = max(q.matchingLeftItems.size, q.matchingRightItems.size)
                    val pairs = mutableListOf<Pair<StaticLayout, StaticLayout>>()
                    val headerLeft = buildStaticLayout("স্তম্ভ – ক", qBoldPaint, colWidth - 6, Layout.Alignment.ALIGN_NORMAL, 1.15f)
                    val headerRight = buildStaticLayout("স্তম্ভ – খ", qBoldPaint, colWidth - 6, Layout.Alignment.ALIGN_NORMAL, 1.15f)
                    pairs.add(headerLeft to headerRight)
                    optionsBlockHeight += max(headerLeft.height, headerRight.height) + 6f

                    for (r in 0 until rows) {
                        val lTxt = q.matchingLeftItems.getOrElse(r) { "" }
                        val rTxt = q.matchingRightItems.getOrElse(r) { "" }
                        val lLay = buildStaticLayout(
                            formatScientificAndMathSpannable("(${toBengaliNumber(r + 1)}) $lTxt"),
                            optPaint,
                            colWidth - 6,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        val rLay = buildStaticLayout(
                            formatScientificAndMathSpannable("(${optionLabels.getOrElse(r) { toBengaliNumber(r + 1) }}) $rTxt"),
                            optPaint,
                            colWidth - 6,
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                        pairs.add(lLay to rLay)
                        optionsBlockHeight += max(lLay.height, rLay.height) + 5f
                    }
                    optLayoutsTwoCol = pairs
                }

                var answerBlockLayout: StaticLayout? = null
                var explanationLayout: StaticLayout? = null

                if (includeAnswerKey) {
                    val ansString = if (q.isMcq) {
                        val corrLabel = q.correctOptionBengaliLabel()
                        val corrText = q.correctOptionText()
                        val negNote = if (q.negativeMarks > 0.0) "  [ভুল উত্তরে কর্তন: -${formatMarksBengali(q.negativeMarks)}]" else ""
                        "✔ সঠিক উত্তর: ($corrLabel) $corrText$negNote"
                    } else {
                        val modelAns = q.modelAnswer.ifBlank { "নমুনা উত্তর সংযুক্ত করা হয়নি।" }
                        "✔ নমুনা উত্তর / সমাধান নির্দেশিকা: $modelAns"
                    }
                    answerBlockLayout = buildStaticLayout(
                        formatScientificAndMathSpannable(ansString),
                        ansPaint,
                        (contentWidth - indent - 12f).roundToInt(),
                        Layout.Alignment.ALIGN_NORMAL,
                        1.2f
                    )

                    if (q.explanation.isNotBlank()) {
                        explanationLayout = buildStaticLayout(
                            formatScientificAndMathSpannable("ব্যাখ্যা: ${q.explanation}"),
                            expPaint,
                            (contentWidth - indent - 12f).roundToInt(),
                            Layout.Alignment.ALIGN_NORMAL,
                            1.2f
                        )
                    }
                }

                // Height required to keep the question stem + stimulus + options together when possible
                val coreQuestionHeight =
                    (specInstLayout?.let { it.height + 3f } ?: 0f) +
                        (stimLayout?.let { it.height + 8f } ?: 0f) +
                        qLayout.height + 4f +
                        (if (diagramDrawHeightPt > 0f) diagramDrawHeightPt + 8f else 0f) +
                        (diagramPlaceholderLayout?.let { it.height + 8f } ?: 0f) +
                        optionsBlockHeight.coerceAtMost(140f)

                canvas = ensureSpace(coreQuestionHeight)

                if (specInstLayout != null) {
                    drawStaticLayout(canvas, specInstLayout, marginLeft + indent, cursorY)
                    cursorY += specInstLayout.height + 2f
                    recordTextOnCurrentPage("নির্দেশ: ${q.specialInstruction}")
                }

                if (stimLayout != null) {
                    val stimRect = RectF(
                        marginLeft + indent,
                        cursorY,
                        pageWidthPt - marginRight,
                        cursorY + stimLayout.height + 6f
                    )
                    canvas.drawRect(stimRect, whiteFillPaint)
                    canvas.drawRect(stimRect, thinBlackBorderPaint)
                    drawStaticLayout(canvas, stimLayout, marginLeft + indent + 5f, cursorY + 3f)
                    cursorY += stimLayout.height + 8f
                    recordTextOnCurrentPage("উদ্দীপক: ${q.stimulusText}")
                }

                // If a single question stem is extremely long (multi-page question), render line-by-line across page breaks without clipping!
                val singlePageMaxHeight = contentBottomLimit - marginTop - 30f
                if (qLayout.height > singlePageMaxHeight && qLayout.lineCount > 1) {
                    val mWidth = marksPaint.measureText(marksText)
                    canvas.drawText(marksText, pageWidthPt - marginRight - mWidth, cursorY + 11f, marksPaint)
                    for (lineIdx in 0 until qLayout.lineCount) {
                        val lineTop = qLayout.getLineTop(lineIdx).toFloat()
                        val lineBottom = qLayout.getLineBottom(lineIdx).toFloat()
                        val lineH = (lineBottom - lineTop).coerceAtLeast(12f)
                        canvas = ensureSpace(lineH + 2f)
                        val lineStart = qLayout.getLineStart(lineIdx)
                        val lineEnd = qLayout.getLineEnd(lineIdx)
                        val subSeq = formattedQText.subSequence(lineStart, lineEnd)
                        val lineLayout = buildStaticLayout(subSeq, activeQPaint, questionAvailableWidth, bodyAlign, effectiveLineSpacing)
                        drawStaticLayout(canvas, lineLayout, marginLeft + indent, cursorY)
                        cursorY += lineLayout.height
                        currentPageHasBodyContent = true
                    }
                    cursorY += 4f
                } else {
                    drawStaticLayout(canvas, qLayout, marginLeft + indent, cursorY)
                    val mWidth = marksPaint.measureText(marksText)
                    canvas.drawText(marksText, pageWidthPt - marginRight - mWidth, cursorY + 11f, marksPaint)
                    cursorY += qLayout.height + 4f
                }
                recordTextOnCurrentPage("$rawFullQText $marksText")
                currentPageHasBodyContent = true

                // Draw Diagram / Image if present
                if (questionDiagramBitmap != null && diagramDrawHeightPt > 0f) {
                    canvas = ensureSpace(diagramDrawHeightPt + 8f)
                    val maxDiagramW = (contentWidth - indent - 20f).coerceAtMost(240f)
                    val dstRect = RectF(
                        marginLeft + indent + 8f,
                        cursorY + 2f,
                        marginLeft + indent + 8f + maxDiagramW,
                        cursorY + 2f + diagramDrawHeightPt
                    )
                    canvas.drawBitmap(questionDiagramBitmap, null, dstRect, null)
                    canvas.drawRect(dstRect, thinBlackBorderPaint)
                    cursorY += diagramDrawHeightPt + 6f
                    runCatching {
                        if (!questionDiagramBitmap.isRecycled) {
                            questionDiagramBitmap.recycle()
                        }
                    }
                } else if (questionDiagramBitmap != null) {
                    runCatching {
                        if (!questionDiagramBitmap.isRecycled) {
                            questionDiagramBitmap.recycle()
                        }
                    }
                } else if (diagramPlaceholderLayout != null) {
                    canvas = ensureSpace(diagramPlaceholderLayout.height + 10f)
                    val diagBox = RectF(
                        marginLeft + indent + 4f,
                        cursorY,
                        pageWidthPt - marginRight,
                        cursorY + diagramPlaceholderLayout.height + 6f
                    )
                    canvas.drawRect(diagBox, thinBlackBorderPaint)
                    drawStaticLayout(canvas, diagramPlaceholderLayout, marginLeft + indent + 8f, cursorY + 3f)
                    cursorY += diagramPlaceholderLayout.height + 8f
                }

                // Draw MCQ Options or Matching Table
                if (optLayoutsTwoCol.isNotEmpty()) {
                    val isMatchingTable = !q.isMcq && q.writtenSubtype == WrittenQuestionSubtype.MATCHING
                    for ((rowIdx, pair) in optLayoutsTwoCol.withIndex()) {
                        val (leftLay, rightLay) = pair
                        val rowH = max(leftLay.height, rightLay.height)
                        canvas = ensureSpace(rowH + 6f)
                        if (isMatchingTable) {
                            val tableLeft = marginLeft + indent + 4f
                            val tableMid = tableLeft + colWidth
                            val tableRight = (tableMid + colWidth).coerceAtMost(pageWidthPt - marginRight)
                            val rowRect = RectF(tableLeft, cursorY, tableRight, cursorY + rowH + 4f)
                            canvas.drawRect(rowRect, thinBlackBorderPaint)
                            canvas.drawLine(tableMid, cursorY, tableMid, cursorY + rowH + 4f, thinBlackBorderPaint)
                            drawStaticLayout(canvas, leftLay, tableLeft + 4f, cursorY + 2f)
                            drawStaticLayout(canvas, rightLay, tableMid + 4f, cursorY + 2f)
                            cursorY += rowH + 4f
                        } else {
                            drawStaticLayout(canvas, leftLay, marginLeft + indent + 8f, cursorY)
                            drawStaticLayout(canvas, rightLay, marginLeft + indent + 12f + colWidth, cursorY)
                            cursorY += rowH + 3f
                        }
                        if (rowIdx == 0 && q.isMcq) {
                            recordTextOnCurrentPage("(${optionLabels[0]}) ${normOpts[0]} | (${optionLabels[1]}) ${normOpts[1]} | (${optionLabels[2]}) ${normOpts[2]} | (${optionLabels[3]}) ${normOpts[3]}")
                        }
                    }
                } else if (optLayoutsSingleCol.isNotEmpty()) {
                    for ((optIdx, optLay) in optLayoutsSingleCol.withIndex()) {
                        canvas = ensureSpace(optLay.height + 3f)
                        drawStaticLayout(canvas, optLay, marginLeft + indent + 8f, cursorY)
                        cursorY += optLay.height + 2f
                        recordTextOnCurrentPage("(${optionLabels.getOrElse(optIdx) { "" }}) ${normOpts.getOrElse(optIdx) { "" }}")
                    }
                }

                // Answer Key Block (Pure B&W bordered box)
                if (includeAnswerKey && answerBlockLayout != null) {
                    val boxH = answerBlockLayout.height + (explanationLayout?.let { it.height + 4f } ?: 0f) + 8f
                    canvas = ensureSpace(boxH + 4f)
                    val ansRect = RectF(
                        marginLeft + indent + 4f,
                        cursorY,
                        pageWidthPt - marginRight,
                        cursorY + boxH
                    )
                    canvas.drawRect(ansRect, whiteFillPaint)
                    canvas.drawRect(ansRect, solidBlackLinePaint)
                    drawStaticLayout(canvas, answerBlockLayout, marginLeft + indent + 10f, cursorY + 4f)
                    cursorY += answerBlockLayout.height + 4f
                    recordTextOnCurrentPage(answerBlockLayout.text.toString())
                    if (explanationLayout != null) {
                        drawStaticLayout(canvas, explanationLayout, marginLeft + indent + 10f, cursorY + 2f)
                        cursorY += explanationLayout.height + 4f
                        recordTextOnCurrentPage(explanationLayout.text.toString())
                    }
                    cursorY += 4f
                }

                // Written Answer Space Dotted Lines
                if (!includeAnswerKey && !q.isMcq && q.answerSpaceLines > 0) {
                    val linesToDraw = q.answerSpaceLines.coerceIn(1, 25)
                    for (lineIdx in 1..linesToDraw) {
                        canvas = ensureSpace(16f)
                        cursorY += 14f
                        canvas.drawLine(
                            marginLeft + indent + 8f,
                            cursorY,
                            pageWidthPt - marginRight,
                            cursorY,
                            dottedBlackLinePaint
                        )
                        currentPageHasBodyContent = true
                    }
                    cursorY += 4f
                }

                cursorY += design.paragraphSpacingPt
            }
        }

        closeOpenPageCanvas()

        // Remove any trailing blank page if one was ever opened without body content
        if (renderedBitmaps.size > 1 && !currentPageHasBodyContent) {
            val discardedBmp = renderedBitmaps.removeAt(renderedBitmaps.lastIndex)
            runCatching {
                if (!discardedBmp.isRecycled) {
                    discardedBmp.recycle()
                }
            }
            if (pageTextBuilders.size > renderedBitmaps.size) {
                pageTextBuilders.removeAt(pageTextBuilders.lastIndex)
            }
        }

        // =====================================================================
        // 3. STAMP PURE BLACK & WHITE FOOTER ON ALL PAGES (WITH TOTAL PAGES "পৃষ্ঠা ১ / ৩")
        // =====================================================================
        val totalPagesCount = renderedBitmaps.size.coerceAtLeast(1)
        val footerPaint = createTextPaint(regularTypeface, 8.5f, Color.BLACK)
        val footerBoldPaint = createTextPaint(boldTypeface, 8.5f, Color.BLACK)

        renderedBitmaps.forEachIndexed { pageIdx, bmp ->
            val pageNum = pageIdx + 1
            val footerCanvas = Canvas(bmp)
            footerCanvas.save()
            footerCanvas.scale(RENDER_SCALE, RENDER_SCALE)

            val footerLineY = pageHeightPt - marginBottom - 6f
            footerCanvas.drawLine(marginLeft, footerLineY, pageWidthPt - marginRight, footerLineY, thinBlackBorderPaint)

            val footerTextY = pageHeightPt - (marginBottom * 0.45f).coerceAtLeast(11f)
            val leftFooterText = when {
                design.footerText.isNotBlank() -> design.footerText.take(65)
                !includeAnswerKey && info.showRollNumberBox -> "রোল নম্বর: ..........................  •  [$verificationBadge]"
                else -> "[$verificationBadge]"
            }
            footerCanvas.drawText(leftFooterText, marginLeft, footerTextY, footerPaint)

            if (design.showPageNumbers) {
                val pageLabel = if (includeAnswerKey) {
                    "উত্তরমালা • পৃষ্ঠা ${toBengaliNumber(pageNum)} / ${toBengaliNumber(totalPagesCount)}"
                } else {
                    "পৃষ্ঠা ${toBengaliNumber(pageNum)} / ${toBengaliNumber(totalPagesCount)}"
                }
                val labelWidth = footerBoldPaint.measureText(pageLabel)
                footerCanvas.drawText(pageLabel, pageWidthPt - marginRight - labelWidth, footerTextY, footerBoldPaint)
                pageTextBuilders.getOrNull(pageIdx)?.append(pageLabel)?.append('\n')
            }

            footerCanvas.restore()
        }

        val pageManifestList = pageTextBuilders.map { it.toString() }

        writeBitmapsAsPdf14File(
            pages = renderedBitmaps,
            pageTextManifest = pageManifestList,
            verificationBadge = verificationBadge,
            outputFile = targetFile,
            pageWidthPt = pageWidthPt,
            pageHeightPt = pageHeightPt
        )

        return GeneratedPdfResult(
            pdfFile = targetFile,
            pageCount = totalPagesCount,
            isAnswerKey = includeAnswerKey,
            fileSizeBytes = targetFile.length(),
            renderedPages = renderedBitmaps,
            pageTextManifest = pageManifestList,
            effectiveVerificationBadge = verificationBadge
        )
    }

    private fun loadQuestionDiagramBitmapIfLocal(imageUrl: String): Bitmap? {
        if (imageUrl.isBlank()) return null
        return runCatching {
            val f = File(imageUrl)
            if (f.exists() && f.isFile && f.length() > 0L) {
                BitmapFactory.decodeFile(f.absolutePath)
            } else null
        }.getOrNull()
    }

    /**
     * Writes rendered page Bitmaps as a standard multi-page PDF 1.4 document with exact
     * MediaBox dimensions (`pageWidthPt` x `pageHeightPt`) and an embedded UTF-8 Page Text
     * Manifest object for deterministic text extraction and verification.
     */
    private fun writeBitmapsAsPdf14File(
        pages: List<Bitmap>,
        pageTextManifest: List<String>,
        verificationBadge: String,
        outputFile: File,
        pageWidthPt: Int,
        pageHeightPt: Int
    ) {
        val pageJpegBytesList = pages.map { bmp ->
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            baos.toByteArray() to (bmp.width to bmp.height)
        }

        FileOutputStream(outputFile).use { fileOut ->
            val offsets = mutableListOf<Long>()
            var bytesWritten = 0L

            fun writeAscii(str: String) {
                val b = str.toByteArray(Charsets.ISO_8859_1)
                fileOut.write(b)
                bytesWritten += b.size
            }

            fun writeBytes(b: ByteArray) {
                fileOut.write(b)
                bytesWritten += b.size
            }

            writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

            // Object 1: Catalog
            offsets.add(bytesWritten)
            writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

            // Object 2: Pages
            val pageCount = pageJpegBytesList.size
            val kidsRefs = (0 until pageCount).joinToString(" ") { i -> "${3 + i * 3} 0 R" }
            offsets.add(bytesWritten)
            writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kidsRefs ] /Count $pageCount >>\nendobj\n")

            for (i in 0 until pageCount) {
                val pageObjNum = 3 + i * 3
                val contentObjNum = pageObjNum + 1
                val imgObjNum = pageObjNum + 2
                val (jpegBytes, dims) = pageJpegBytesList[i]
                val (imgW, imgH) = dims

                offsets.add(bytesWritten)
                writeAscii(
                    "$pageObjNum 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageWidthPt $pageHeightPt] " +
                        "/Resources << /XObject << /Im0 $imgObjNum 0 R >> >> /Contents $contentObjNum 0 R >>\nendobj\n"
                )

                val contentCmd = "q $pageWidthPt 0 0 $pageHeightPt 0 0 cm /Im0 Do Q\n"
                offsets.add(bytesWritten)
                writeAscii(
                    "$contentObjNum 0 obj\n<< /Length ${contentCmd.length} >>\nstream\n$contentCmd" +
                        "endstream\nendobj\n"
                )

                offsets.add(bytesWritten)
                writeAscii(
                    "$imgObjNum 0 obj\n<< /Type /XObject /Subtype /Image /Width $imgW /Height $imgH " +
                        "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n"
                )
                writeBytes(jpegBytes)
                writeAscii("\nendstream\nendobj\n")
            }

            // Embedded UTF-8 Text Manifest Object for PDF text extraction & verification audit
            val manifestObjNum = 3 + pageCount * 3
            val manifestPayload = buildString {
                append("SAHITYER_ICCHEGHURI_PDF_TEXT_MANIFEST_V1\n")
                append("VERIFICATION_STATUS: ").append(verificationBadge).append('\n')
                append("PAGE_COUNT: ").append(pageCount).append('\n')
                pageTextManifest.forEachIndexed { idx, pageTxt ->
                    append("=== PAGE ").append(idx + 1).append(" ===\n")
                    append(pageTxt)
                }
            }.toByteArray(Charsets.UTF_8)

            offsets.add(bytesWritten)
            writeAscii("$manifestObjNum 0 obj\n<< /Type /Metadata /Subtype /TextManifest /Length ${manifestPayload.size} >>\nstream\n")
            writeBytes(manifestPayload)
            writeAscii("\nendstream\nendobj\n")

            val xrefOffset = bytesWritten
            val totalObjects = offsets.size + 1
            writeAscii("xref\n0 $totalObjects\n0000000000 65535 f \n")
            for (off in offsets) {
                writeAscii(String.format(Locale.US, "%010d 00000 n \n", off))
            }
            writeAscii("trailer\n<< /Size $totalObjects /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
            fileOut.flush()
        }
    }

    /**
     * Extracts the embedded UTF-8 text manifest from a generated PDF file for verification and auditing.
     */
    fun extractEmbeddedTextManifestFromPdf(pdfFile: File): String {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return ""
        val rawBytes = pdfFile.readBytes()
        val marker = "SAHITYER_ICCHEGHURI_PDF_TEXT_MANIFEST_V1".toByteArray(Charsets.UTF_8)
        val startIdx = indexOfSubArray(rawBytes, marker)
        if (startIdx < 0) return ""
        val endMarker = "\nendstream".toByteArray(Charsets.ISO_8859_1)
        val endIdx = indexOfSubArray(rawBytes, endMarker, startIdx)
        val sliceEnd = if (endIdx > startIdx) endIdx else rawBytes.size
        return String(rawBytes, startIdx, sliceEnd - startIdx, Charsets.UTF_8)
    }

    private fun indexOfSubArray(source: ByteArray, target: ByteArray, fromIndex: Int = 0): Int {
        if (target.isEmpty() || source.size < target.size) return -1
        val maxStart = source.size - target.size
        for (i in fromIndex.coerceAtLeast(0)..maxStart) {
            var matched = true
            for (j in target.indices) {
                if (source[i + j] != target[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return i
        }
        return -1
    }

    /**
     * Renders a generated PDF file into high-resolution Bitmaps for Live Preview inside Compose.
     */
    fun renderPdfPagesToBitmaps(pdfFile: File, maxPages: Int = 12, scale: Float = 1.6f): List<Bitmap> {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        var descriptor: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            descriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(descriptor)
            val total = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until total) {
                val page = renderer.openPage(i)
                val w = (page.width * scale).roundToInt().coerceAtLeast(200)
                val h = (page.height * scale).roundToInt().coerceAtLeast(280)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmaps.add(bmp)
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
        }
        return bitmaps
    }

    fun savePdfToDeviceDownloads(pdfFile: File, displayFileName: String): String? {
        if (!pdfFile.exists()) return null
        val cleanName = if (displayFileName.endsWith(".pdf", true)) displayFileName else "$displayFileName.pdf"

        val localDir = File(context.filesDir, "saved_question_papers").apply { mkdirs() }
        val localCopy = File(localDir, cleanName)
        runCatching { pdfFile.copyTo(localCopy, overwrite = true) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SahityerIccheghuri_QuestionMaker")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri: Uri? = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        pdfFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    return "Downloads/SahityerIccheghuri_QuestionMaker/$cleanName"
                }
            }
        }
        return localCopy.absolutePath
    }

    fun sharePdfViaFileProvider(pdfFile: File, shareTitleBn: String): Boolean {
        if (!pdfFile.exists()) return false
        return runCatching {
            val sharedDir = File(context.cacheDir, "shared_question_papers").apply { mkdirs() }
            val targetFile = if (pdfFile.parentFile?.canonicalPath == sharedDir.canonicalPath) {
                pdfFile
            } else {
                File(sharedDir, pdfFile.name).also { pdfFile.copyTo(it, overwrite = true) }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, shareTitleBn)
                putExtra(Intent.EXTRA_TEXT, "$shareTitleBn — সাহিত্যের ইচ্ছেঘুড়ি প্রশ্ন মেকার স্টুডিও থেকে তৈরি")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, shareTitleBn).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun createTextPaint(typeface: Typeface, sizePt: Float, textColor: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.textSize = sizePt
            this.color = textColor
        }
    }

    private fun buildStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        widthPt: Int,
        alignment: Layout.Alignment,
        lineSpacingMult: Float
    ): StaticLayout {
        val safeWidth = widthPt.coerceAtLeast(60)
        val safeText = if (text.isEmpty()) " " else text
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(safeText, 0, safeText.length, paint, safeWidth)
                .setAlignment(alignment)
                .setLineSpacing(1.5f, lineSpacingMult)
                .setIncludePad(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(safeText, paint, safeWidth, alignment, lineSpacingMult, 1.5f, true)
        }
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
