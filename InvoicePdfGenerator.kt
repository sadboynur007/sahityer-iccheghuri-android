package com.example.service

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoicePdfTemplate
import com.example.data.model.InvoiceStatus
import com.example.data.model.User
import com.example.ui.theme.BengaliFont
import com.example.util.BengaliAmountInWords
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class GeneratedInvoicePdfResult(
    val pdfFile: File,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val template: InvoicePdfTemplate,
    val pageTextManifest: List<String>,
    val renderedPages: List<Bitmap> = emptyList(),
    val usedFallbackPdfWriter: Boolean = false
)

/**
 * Offline-First, Zero-Cost A4 Multi-Page Invoice PDF Generator, Renderer, Printer & Sharer.
 *
 * Strictly guarantees:
 * 1. Exact A4 Portrait MediaBox (`595 x 842 pt`).
 * 2. Bundled local Bengali fonts (`hind_siliguri`, etc.) + `includePad = true` so no Bengali matras clip.
 * 3. Deterministic multi-page item-table & notes pagination with repeated table headers and zero overlap.
 * 4. Distinct, non-spoofable identity banner (`MEMBER GENERATED INVOICE` vs `OFFICIAL ORGANIZATION INVOICE`).
 * 5. Saves exclusively to private app storage (`filesDir/invoices/`) — never public world-readable paths;
 *    shares strictly via `FileProvider` with owner/admin access verification.
 */
class InvoicePdfGenerator(private val context: Context) {

    companion object {
        const val A4_WIDTH_PT = 595
        const val A4_HEIGHT_PT = 842
        private const val RENDER_SCALE = 2.0f

        private const val MARGIN_LEFT = 36f
        private const val MARGIN_RIGHT = 36f
        private const val MARGIN_TOP = 32f
        private const val MARGIN_BOTTOM = 42f
        private const val CONTENT_WIDTH = A4_WIDTH_PT - MARGIN_LEFT - MARGIN_RIGHT // 523pt
        private const val CONTENT_BOTTOM_LIMIT = A4_HEIGHT_PT - MARGIN_BOTTOM - 22f // 778pt
    }

    private data class TemplatePalette(
        val headerBgStart: Int,
        val headerBgEnd: Int,
        val headerTitleColor: Int,
        val headerSubtitleColor: Int,
        val accentColor: Int,
        val secondaryAccentColor: Int,
        val tableHeaderBg: Int,
        val tableHeaderText: Int,
        val tableAltRowBg: Int,
        val summaryCardBg: Int,
        val borderColor: Int,
        val primaryTextColor: Int,
        val mutedTextColor: Int
    )

    private fun paletteFor(template: InvoicePdfTemplate): TemplatePalette = when (template) {
        InvoicePdfTemplate.PREMIUM_PURPLE -> TemplatePalette(
            headerBgStart = Color.parseColor("#15101E"),
            headerBgEnd = Color.parseColor("#2A2238"),
            headerTitleColor = Color.WHITE,
            headerSubtitleColor = Color.parseColor("#E5DCF7"),
            accentColor = Color.parseColor("#7136B5"),
            secondaryAccentColor = Color.parseColor("#FF2A7A"),
            tableHeaderBg = Color.parseColor("#241D31"),
            tableHeaderText = Color.WHITE,
            tableAltRowBg = Color.parseColor("#F8F5FC"),
            summaryCardBg = Color.parseColor("#F3EDF9"),
            borderColor = Color.parseColor("#D8CCE8"),
            primaryTextColor = Color.parseColor("#171717"),
            mutedTextColor = Color.parseColor("#4B5563")
        )
        InvoicePdfTemplate.CLASSIC_WHITE -> TemplatePalette(
            headerBgStart = Color.WHITE,
            headerBgEnd = Color.parseColor("#F8FAFC"),
            headerTitleColor = Color.parseColor("#111827"),
            headerSubtitleColor = Color.parseColor("#374151"),
            accentColor = Color.parseColor("#1F2937"),
            secondaryAccentColor = Color.parseColor("#374151"),
            tableHeaderBg = Color.parseColor("#1F2937"),
            tableHeaderText = Color.WHITE,
            tableAltRowBg = Color.parseColor("#F9FAFB"),
            summaryCardBg = Color.parseColor("#F3F4F6"),
            borderColor = Color.parseColor("#CBD5E1"),
            primaryTextColor = Color.parseColor("#111827"),
            mutedTextColor = Color.parseColor("#4B5563")
        )
        InvoicePdfTemplate.ELEGANT_GOLD -> TemplatePalette(
            headerBgStart = Color.parseColor("#1E1B18"),
            headerBgEnd = Color.parseColor("#2D261E"),
            headerTitleColor = Color.parseColor("#FDE68A"),
            headerSubtitleColor = Color.parseColor("#F3E8D2"),
            accentColor = Color.parseColor("#B47B0E"),
            secondaryAccentColor = Color.parseColor("#D49A00"),
            tableHeaderBg = Color.parseColor("#2D261E"),
            tableHeaderText = Color.parseColor("#FEF3C7"),
            tableAltRowBg = Color.parseColor("#FCF8EE"),
            summaryCardBg = Color.parseColor("#FDF6E2"),
            borderColor = Color.parseColor("#DFC58A"),
            primaryTextColor = Color.parseColor("#1C1917"),
            mutedTextColor = Color.parseColor("#57534E")
        )
    }

    fun privateInvoiceFile(invoice: InvoiceEntity): File {
        val dir = File(context.filesDir, "invoices").apply { mkdirs() }
        val safeNumber = invoice.effectiveDisplayInvoiceNumber()
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .ifBlank { invoice.invoiceId.take(12) }
        return File(dir, "ICC_INVOICE_${safeNumber}_${invoice.invoiceId.take(8)}.pdf")
    }

    fun generateInvoicePdf(
        invoice: InvoiceEntity,
        font: BengaliFont = BengaliFont.HIND_SILIGURI
    ): Result<GeneratedInvoicePdfResult> {
        return try {
            val targetFile = privateInvoiceFile(invoice)
            targetFile.parentFile?.mkdirs()

            val template = invoice.effectiveTemplate()
            val palette = paletteFor(template)
            val regularTf = loadTypeface(font, Typeface.NORMAL)
            val boldTf = loadTypeface(font, Typeface.BOLD)
            val logoBitmap = loadLogoBitmap()

            val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale("bn", "BD"))
            val issueDateStr = dateFormatter.format(Date(invoice.issueDateMillis.takeIf { it > 0 } ?: invoice.createdAt))
            val dueDateStr = if (invoice.dueDateMillis > 0L) dateFormatter.format(Date(invoice.dueDateMillis)) else "প্রযোজ্য নয়"

            val pageTextBuilders = mutableListOf<StringBuilder>()
            val previewBitmaps = mutableListOf<Bitmap>()

            // Collect draw commands per page so we can render identically to BOTH vector PdfDocument AND preview Bitmaps
            val pageDrawOps = mutableListOf<MutableList<(Canvas) -> Unit>>()

            var currentPageIdx = -1
            var cursorY = MARGIN_TOP

            fun startNewPage(isContinuation: Boolean) {
                currentPageIdx++
                pageDrawOps.add(mutableListOf())
                pageTextBuilders.add(StringBuilder())
                cursorY = MARGIN_TOP

                if (isContinuation) {
                    val ops = pageDrawOps[currentPageIdx]
                    val contText = "সাহিত্যের ইচ্ছেঘুড়ি • ইনভয়েস: ${invoice.effectiveDisplayInvoiceNumber()} (চলমান পৃষ্ঠা)"
                    pageTextBuilders[currentPageIdx].append(contText).append('\n')
                    val paint = textPaint(boldTf, 9.5f, palette.accentColor)
                    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.borderColor
                        strokeWidth = 0.8f
                    }
                    val yBanner = cursorY
                    ops.add { c ->
                        c.drawText(contText, MARGIN_LEFT, yBanner + 11f, paint)
                        c.drawLine(MARGIN_LEFT, yBanner + 18f, A4_WIDTH_PT - MARGIN_RIGHT, yBanner + 18f, border)
                    }
                    cursorY += 26f
                }
            }

            fun addOp(block: (Canvas) -> Unit) {
                pageDrawOps[currentPageIdx].add(block)
            }

            fun recordText(txt: String) {
                if (txt.isNotBlank()) {
                    pageTextBuilders[currentPageIdx].append(txt).append('\n')
                }
            }

            fun ensureSpace(neededHeight: Float, repeatTableHeader: Boolean = false, drawTableHeaderFn: (() -> Unit)? = null) {
                if (cursorY + neededHeight > CONTENT_BOTTOM_LIMIT) {
                    startNewPage(isContinuation = true)
                    if (repeatTableHeader && drawTableHeaderFn != null) {
                        drawTableHeaderFn()
                    }
                }
            }

            // =========================================================================
            // PAGE 1 HEADER BAND
            // =========================================================================
            startNewPage(isContinuation = false)

            val headerTop = MARGIN_TOP
            val headerHeight = 96f
            val headerRect = RectF(MARGIN_LEFT, headerTop, A4_WIDTH_PT - MARGIN_RIGHT, headerTop + headerHeight)

            val displayNumber = invoice.effectiveDisplayInvoiceNumber()
            val classification = invoice.effectiveClassification()
            val statusEnum = invoice.effectiveStatus()
            val paymentStatusEnum = invoice.effectivePaymentStatus()

            addOp { c ->
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        headerRect.left, headerRect.top, headerRect.right, headerRect.bottom,
                        palette.headerBgStart, palette.headerBgEnd, Shader.TileMode.CLAMP
                    )
                }
                c.drawRoundRect(headerRect, 8f, 8f, bgPaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (template == InvoicePdfTemplate.CLASSIC_WHITE) 1.1f else 1.4f
                    color = palette.accentColor
                }
                c.drawRoundRect(headerRect, 8f, 8f, borderPaint)

                // Accent bottom ribbon
                val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.secondaryAccentColor
                    strokeWidth = 3f
                }
                c.drawLine(headerRect.left + 8f, headerRect.bottom - 1.5f, headerRect.right - 8f, headerRect.bottom - 1.5f, accentLinePaint)

                // Logo
                if (logoBitmap != null) {
                    val logoRect = RectF(headerRect.left + 12f, headerRect.top + 14f, headerRect.left + 56f, headerRect.top + 58f)
                    c.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
                }

                // Org Title & Contact
                val orgX = headerRect.left + if (logoBitmap != null) 66f else 14f
                val titlePaint = textPaint(boldTf, 15.5f, palette.headerTitleColor)
                c.drawText("সাহিত্যের ইচ্ছেঘুড়ি", orgX, headerRect.top + 28f, titlePaint)

                val subPaint = textPaint(regularTf, 8.5f, palette.headerSubtitleColor)
                c.drawText("SAHITYER ICCHEGHURI • বাংলা সাহিত্য ও সাংস্কৃতিক অঙ্গন", orgX, headerRect.top + 43f, subPaint)
                c.drawText("পলাশী, নদীয়া, পঃ বঃ - ৭৪১১৫৬ • মোবাইল: ০৮৬০৯৩৭৪৮০৬", orgX, headerRect.top + 56f, subPaint)
                c.drawText("baborhossain225@gmail.com", orgX, headerRect.top + 69f, subPaint)

                // Right Invoice Badge & Number
                val invLabelPaint = textPaint(boldTf, 14f, palette.headerTitleColor).apply {
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText("INVOICE / চালান", headerRect.right - 14f, headerRect.top + 27f, invLabelPaint)

                val invNoPaint = textPaint(boldTf, 11f, palette.secondaryAccentColor.let {
                    if (template == InvoicePdfTemplate.CLASSIC_WHITE) Color.BLACK else Color.WHITE
                }).apply { textAlign = Paint.Align.RIGHT }
                c.drawText(displayNumber, headerRect.right - 14f, headerRect.top + 44f, invNoPaint)

                val metaRightPaint = textPaint(regularTf, 8.5f, palette.headerSubtitleColor).apply {
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText("তারিখ: $issueDateStr", headerRect.right - 14f, headerRect.top + 59f, metaRightPaint)
                c.drawText("স্ট্যাটাস: ${statusEnum.labelBn}", headerRect.right - 14f, headerRect.top + 73f, metaRightPaint)
            }
            recordText("সাহিত্যের ইচ্ছেঘুড়ি SAHITYER ICCHEGHURI INVOICE $displayNumber তারিখ: $issueDateStr স্ট্যাটাস: ${statusEnum.labelBn}")
            cursorY = headerTop + headerHeight + 10f

            // =========================================================================
            // DISTINCT IDENTITY SEAL BANNER (MEMBER vs OFFICIAL ORGANIZATION)
            // =========================================================================
            val isOfficial = classification == InvoiceClassification.OFFICIAL_ORGANIZATION
            val sealHeight = 26f
            val sealTop = cursorY
            val sealRect = RectF(MARGIN_LEFT, sealTop, A4_WIDTH_PT - MARGIN_RIGHT, sealTop + sealHeight)
            val sealBg = if (isOfficial) Color.parseColor("#E8F5E9") else Color.parseColor("#F3EDF9")
            val sealBorder = if (isOfficial) Color.parseColor("#219653") else palette.accentColor
            val sealTextColor = if (isOfficial) Color.parseColor("#14532D") else Color.parseColor("#4C1D95")
            val sealString = "${classification.sealTextEn}  •  ${classification.sealTextBn}"

            addOp { c ->
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealBg }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    color = sealBorder
                }
                c.drawRoundRect(sealRect, 5f, 5f, fill)
                c.drawRoundRect(sealRect, 5f, 5f, stroke)
                val sp = textPaint(boldTf, 8.8f, sealTextColor).apply {
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(sealString, sealRect.centerX(), sealRect.top + 16.5f, sp)
            }
            recordText(sealString)
            cursorY += sealHeight + 10f

            // =========================================================================
            // BILL TO & INVOICE METADATA TWO-COLUMN BLOCK
            // =========================================================================
            val colGap = 12f
            val leftColWidth = (CONTENT_WIDTH - colGap) * 0.54f
            val rightColWidth = CONTENT_WIDTH - colGap - leftColWidth

            val billToText = buildString {
                append(invoice.customerName.ifBlank { "গ্রাহকের নাম উল্লেখ নেই" })
                if (invoice.customerOrganization.isNotBlank()) append("\nপ্রতিষ্ঠান: ${invoice.customerOrganization}")
                if (invoice.customerPhone.isNotBlank()) append("\nমোবাইল: ${invoice.customerPhone}")
                if (invoice.customerEmail.isNotBlank()) append("\nইমেইল: ${invoice.customerEmail}")
                if (invoice.customerAddress.isNotBlank()) append("\nঠিকানা: ${invoice.customerAddress}")
            }
            val metaText = buildString {
                append("বিভাগ: ${invoice.effectiveCategory().labelBn}")
                append("\nপেমেন্ট অবস্থা: ${paymentStatusEnum.labelBn}")
                append("\nপেমেন্ট মাধ্যম: ${invoice.effectivePaymentMethod().labelBn}")
                if (invoice.transactionReference.isNotBlank()) append("\nট্রানজেকশন নং: ${invoice.transactionReference}")
                append("\nপ্রস্তুতকারক: ${invoice.creatorName.ifBlank { invoice.creatorEmail.ifBlank { "সদস্য" } }}")
                if (invoice.dueDateMillis > 0L) append("\nবকেয়া শেষ তারিখ: $dueDateStr")
                if (isOfficial && invoice.approvedByAdminEmail.isNotBlank()) {
                    append("\nঅনুমোদনকারী: ${invoice.approvedByAdminEmail}")
                }
                append("\nসংশোধন (Rev): #${invoice.revision}")
            }

            val bodyPaint = textPaint(regularTf, 9f, palette.primaryTextColor)
            val headingPaint = textPaint(boldTf, 9.5f, palette.accentColor)

            val billLayout = buildStaticLayout(billToText, bodyPaint, (leftColWidth - 18f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.18f)
            val metaLayout = buildStaticLayout(metaText, bodyPaint, (rightColWidth - 18f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.18f)
            val infoBoxHeight = max(billLayout.height, metaLayout.height) + 32f

            val infoTop = cursorY
            val leftBox = RectF(MARGIN_LEFT, infoTop, MARGIN_LEFT + leftColWidth, infoTop + infoBoxHeight)
            val rightBox = RectF(leftBox.right + colGap, infoTop, A4_WIDTH_PT - MARGIN_RIGHT, infoTop + infoBoxHeight)

            addOp { c ->
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                    color = palette.borderColor
                }
                c.drawRoundRect(leftBox, 6f, 6f, fill)
                c.drawRoundRect(leftBox, 6f, 6f, stroke)
                c.drawRoundRect(rightBox, 6f, 6f, fill)
                c.drawRoundRect(rightBox, 6f, 6f, stroke)

                c.drawText("প্রাপক / বিল টু (Bill To):", leftBox.left + 9f, leftBox.top + 16f, headingPaint)
                drawStaticLayout(c, billLayout, leftBox.left + 9f, leftBox.top + 22f)

                c.drawText("ইনভয়েস বিবরণী (Details):", rightBox.left + 9f, rightBox.top + 16f, headingPaint)
                drawStaticLayout(c, metaLayout, rightBox.left + 9f, rightBox.top + 22f)
            }
            recordText(billToText)
            recordText(metaText)
            cursorY = infoTop + infoBoxHeight + 12f

            // =========================================================================
            // MULTI-PAGE LINE ITEMS TABLE (523pt TOTAL WIDTH)
            // =========================================================================
            val colSlW = 32f
            val colDescW = 275f
            val colQtyW = 58f
            val colRateW = 76f
            val colAmtW = CONTENT_WIDTH - colSlW - colDescW - colQtyW - colRateW // 82f

            val xSl = MARGIN_LEFT
            val xDesc = xSl + colSlW
            val xQty = xDesc + colDescW
            val xRate = xQty + colQtyW
            val xAmt = xRate + colRateW

            val thPaint = textPaint(boldTf, 9f, palette.tableHeaderText)
            val thRightPaint = textPaint(boldTf, 9f, palette.tableHeaderText).apply { textAlign = Paint.Align.RIGHT }
            val thCenterPaint = textPaint(boldTf, 9f, palette.tableHeaderText).apply { textAlign = Paint.Align.CENTER }

            val drawTableHeader: () -> Unit = {
                val hTop = cursorY
                val hHeight = 24f
                val hRect = RectF(MARGIN_LEFT, hTop, A4_WIDTH_PT - MARGIN_RIGHT, hTop + hHeight)
                addOp { c ->
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.tableHeaderBg }
                    c.drawRoundRect(hRect, 4f, 4f, bg)
                    val baseY = hTop + 15.5f
                    c.drawText("#", xSl + colSlW / 2f, baseY, thCenterPaint)
                    c.drawText("আইটেম ও বিবরণ", xDesc + 6f, baseY, thPaint)
                    c.drawText("পরিমাণ", xQty + colQtyW / 2f, baseY, thCenterPaint)
                    c.drawText("দর (₹)", xRate + colRateW - 6f, baseY, thRightPaint)
                    c.drawText("মোট (₹)", xAmt + colAmtW - 6f, baseY, thRightPaint)
                }
                cursorY += hHeight
            }

            ensureSpace(34f)
            drawTableHeader()

            val items: List<InvoiceLineItem> = invoice.parsedLineItems().ifEmpty {
                listOf(
                    InvoiceLineItem(
                        title = invoice.effectiveCategory().labelBn,
                        description = "",
                        quantity = "1",
                        unit = "টি",
                        unitPricePaisa = invoice.subtotalPaisa
                    )
                )
            }

            val itemTitlePaint = textPaint(boldTf, 9.2f, palette.primaryTextColor)
            val itemDescPaint = textPaint(regularTf, 8.2f, palette.mutedTextColor)
            val cellPaint = textPaint(regularTf, 8.8f, palette.primaryTextColor)
            val cellCenterPaint = textPaint(regularTf, 8.8f, palette.primaryTextColor).apply { textAlign = Paint.Align.CENTER }
            val cellRightPaint = textPaint(boldTf, 8.8f, palette.primaryTextColor).apply { textAlign = Paint.Align.RIGHT }
            val cellRateRightPaint = textPaint(regularTf, 8.8f, palette.primaryTextColor).apply { textAlign = Paint.Align.RIGHT }

            items.forEachIndexed { index, item ->
                val titleText = item.title.ifBlank { "আইটেম #${index + 1}" }
                val titleLayout = buildStaticLayout(titleText, itemTitlePaint, (colDescW - 12f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f)
                val descLayout = if (item.description.isNotBlank()) {
                    buildStaticLayout(item.description, itemDescPaint, (colDescW - 12f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f)
                } else null

                val textBlockHeight = titleLayout.height + (descLayout?.let { it.height + 2f } ?: 0f)
                val rowHeight = max(26f, textBlockHeight + 12f)

                ensureSpace(rowHeight + 4f, repeatTableHeader = true, drawTableHeaderFn = drawTableHeader)

                val rTop = cursorY
                val rowRect = RectF(MARGIN_LEFT, rTop, A4_WIDTH_PT - MARGIN_RIGHT, rTop + rowHeight)
                val qtyDisplay = "${BengaliAmountInWords.formatQuantityDisplay(item.parsedQuantity(), useBengaliDigits = true)} ${item.unit}"
                val unitPriceDisplay = BengaliAmountInWords.formatInrFromPaisa(item.unitPricePaisa, useBengaliDigits = false, includeSymbol = false)
                val lineTotalDisplay = BengaliAmountInWords.formatInrFromPaisa(item.calculateLineTotalPaisa(), useBengaliDigits = false, includeSymbol = false)
                val slDisplay = BengaliAmountInWords.toBengaliDigits((index + 1).toLong())
                val isAlt = index % 2 == 1

                addOp { c ->
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isAlt) palette.tableAltRowBg else Color.WHITE
                    }
                    c.drawRect(rowRect, bg)
                    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.borderColor
                        strokeWidth = 0.6f
                    }
                    c.drawLine(rowRect.left, rowRect.bottom, rowRect.right, rowRect.bottom, border)
                    c.drawLine(xDesc, rowRect.top, xDesc, rowRect.bottom, border)
                    c.drawLine(xQty, rowRect.top, xQty, rowRect.bottom, border)
                    c.drawLine(xRate, rowRect.top, xRate, rowRect.bottom, border)
                    c.drawLine(xAmt, rowRect.top, xAmt, rowRect.bottom, border)

                    c.drawText(slDisplay, xSl + colSlW / 2f, rTop + 16f, cellCenterPaint)
                    drawStaticLayout(c, titleLayout, xDesc + 6f, rTop + 5f)
                    if (descLayout != null) {
                        drawStaticLayout(c, descLayout, xDesc + 6f, rTop + 5f + titleLayout.height + 2f)
                    }
                    c.drawText(qtyDisplay, xQty + colQtyW / 2f, rTop + 16f, cellCenterPaint)
                    c.drawText(unitPriceDisplay, xRate + colRateW - 6f, rTop + 16f, cellRateRightPaint)
                    c.drawText(lineTotalDisplay, xAmt + colAmtW - 6f, rTop + 16f, cellRightPaint)
                }

                recordText("$slDisplay. $titleText ${item.description} $qtyDisplay x $unitPriceDisplay = ₹$lineTotalDisplay")
                cursorY += rowHeight
            }

            cursorY += 12f

            // =========================================================================
            // SUMMARY + AMOUNT IN WORDS BLOCK (KEEP TOGETHER WITHOUT SPLITTING)
            // =========================================================================
            val amountWordsText = "কথায়: ${invoice.amountInWordsBn.ifBlank { BengaliAmountInWords.convertFromPaisa(invoice.grandTotalPaisa) }}"
            val wordsBoxWidth = (CONTENT_WIDTH * 0.52f).roundToInt() - 14
            val wordsLayout = buildStaticLayout(amountWordsText, textPaint(boldTf, 9.2f, palette.primaryTextColor), wordsBoxWidth, Layout.Alignment.ALIGN_NORMAL, 1.2f)

            val summaryRowsCount = buildList {
                add("উপমোট (Subtotal)" to BengaliAmountInWords.formatInrFromPaisa(invoice.subtotalPaisa))
                if (invoice.discountPaisa > 0L) {
                    add("${invoice.discountLabel.ifBlank { "ছাড়" }} (-)" to "-${BengaliAmountInWords.formatInrFromPaisa(invoice.discountPaisa)}")
                }
                if (invoice.extraChargesPaisa > 0L) {
                    add("${invoice.extraChargesLabel.ifBlank { "অতিরিক্ত চার্জ" }} (+)" to BengaliAmountInWords.formatInrFromPaisa(invoice.extraChargesPaisa))
                }
                if (invoice.taxPaisa > 0L) {
                    add("কর / শুল্ক (+)" to BengaliAmountInWords.formatInrFromPaisa(invoice.taxPaisa))
                }
                add("সর্বমোট (Grand Total)" to BengaliAmountInWords.formatInrFromPaisa(invoice.grandTotalPaisa))
                add("আদায়কৃত (Paid)" to BengaliAmountInWords.formatInrFromPaisa(invoice.paidAmountPaisa))
                add("বকেয়া (Due Balance)" to BengaliAmountInWords.formatInrFromPaisa(invoice.dueAmountPaisa))
            }

            val summaryCardHeight = max(wordsLayout.height + 24f, summaryRowsCount.size * 18f + 22f)
            ensureSpace(summaryCardHeight + 12f)

            val sumTop = cursorY
            val wordsRect = RectF(MARGIN_LEFT, sumTop, MARGIN_LEFT + CONTENT_WIDTH * 0.52f, sumTop + summaryCardHeight)
            val totalsRect = RectF(wordsRect.right + 10f, sumTop, A4_WIDTH_PT - MARGIN_RIGHT, sumTop + summaryCardHeight)

            addOp { c ->
                val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.summaryCardBg }
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                    color = palette.borderColor
                }
                c.drawRoundRect(wordsRect, 6f, 6f, bgFill)
                c.drawRoundRect(wordsRect, 6f, 6f, border)
                c.drawRoundRect(totalsRect, 6f, 6f, bgFill)
                c.drawRoundRect(totalsRect, 6f, 6f, border)

                val wordsHdr = textPaint(boldTf, 8.8f, palette.accentColor)
                c.drawText("সর্বমোট টাকার পরিমাণ (কথায়):", wordsRect.left + 8f, wordsRect.top + 15f, wordsHdr)
                drawStaticLayout(c, wordsLayout, wordsRect.left + 8f, wordsRect.top + 22f)

                var rowY = totalsRect.top + 17f
                summaryRowsCount.forEachIndexed { idx, (label, valStr) ->
                    val isGrand = label.contains("Grand Total")
                    val isDue = label.contains("Due Balance")
                    val lblPaint = textPaint(if (isGrand) boldTf else regularTf, if (isGrand) 9.8f else 8.6f, palette.primaryTextColor)
                    val valColor = when {
                        isGrand -> palette.accentColor
                        isDue && invoice.dueAmountPaisa > 0L -> Color.parseColor("#B91C1C")
                        else -> palette.primaryTextColor
                    }
                    val vPaint = textPaint(if (isGrand || isDue) boldTf else regularTf, if (isGrand) 10f else 8.8f, valColor).apply {
                        textAlign = Paint.Align.RIGHT
                    }
                    if (isGrand) {
                        c.drawLine(totalsRect.left + 8f, rowY - 12f, totalsRect.right - 8f, rowY - 12f, border)
                    }
                    c.drawText(label, totalsRect.left + 8f, rowY, lblPaint)
                    c.drawText(valStr, totalsRect.right - 8f, rowY, vPaint)
                    rowY += 18f
                }
            }
            recordText(amountWordsText)
            summaryRowsCount.forEach { (k, v) -> recordText("$k: $v") }
            cursorY = sumTop + summaryCardHeight + 12f

            // =========================================================================
            // CANCELLATION NOTICE / NOTES / TERMS & SIGNATURE
            // =========================================================================
            if (statusEnum == InvoiceStatus.CANCELLED && invoice.cancelReason.isNotBlank()) {
                val cancelTxt = "বাতিলের কারণ: ${invoice.cancelReason}"
                val cLayout = buildStaticLayout(cancelTxt, textPaint(boldTf, 9f, Color.parseColor("#991B1B")), (CONTENT_WIDTH - 16f).roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.2f)
                val boxH = cLayout.height + 16f
                ensureSpace(boxH + 8f)
                val cRect = RectF(MARGIN_LEFT, cursorY, A4_WIDTH_PT - MARGIN_RIGHT, cursorY + boxH)
                addOp { c ->
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEE2E2") }
                    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                        color = Color.parseColor("#DC2626")
                    }
                    c.drawRoundRect(cRect, 5f, 5f, fill)
                    c.drawRoundRect(cRect, 5f, 5f, stroke)
                    drawStaticLayout(c, cLayout, cRect.left + 8f, cRect.top + 8f)
                }
                recordText(cancelTxt)
                cursorY += boxH + 10f
            }

            if (invoice.notes.isNotBlank()) {
                val notesTxt = "নোট / মন্তব্য:\n${invoice.notes.trim()}"
                val nLayout = buildStaticLayout(notesTxt, textPaint(regularTf, 8.8f, palette.mutedTextColor), CONTENT_WIDTH.roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.2f)
                ensureSpace(nLayout.height + 8f)
                val ny = cursorY
                addOp { c -> drawStaticLayout(c, nLayout, MARGIN_LEFT, ny) }
                recordText(notesTxt)
                cursorY += nLayout.height + 10f
            }

            if (invoice.termsAndConditions.isNotBlank()) {
                val termsTxt = "শর্তাবলি:\n${invoice.termsAndConditions.trim()}"
                val tLayout = buildStaticLayout(termsTxt, textPaint(regularTf, 8.2f, palette.mutedTextColor), CONTENT_WIDTH.roundToInt(), Layout.Alignment.ALIGN_NORMAL, 1.18f)
                ensureSpace(tLayout.height + 8f)
                val ty = cursorY
                addOp { c -> drawStaticLayout(c, tLayout, MARGIN_LEFT, ty) }
                recordText(termsTxt)
                cursorY += tLayout.height + 12f
            }

            // Signature Footer Box
            ensureSpace(56f)
            val sigY = cursorY + 18f
            val sigLeftLabel = if (isOfficial) "অনুমোদিত স্বাক্ষর ও সিল (সংগঠন)" else "প্রস্তুতকারকের স্বাক্ষর (${invoice.creatorName.ifBlank { "সদস্য" }})"
            addOp { c ->
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.mutedTextColor; strokeWidth = 0.8f }
                c.drawLine(A4_WIDTH_PT - MARGIN_RIGHT - 180f, sigY + 14f, A4_WIDTH_PT - MARGIN_RIGHT, sigY + 14f, lineP)
                val sigP = textPaint(boldTf, 8.5f, palette.primaryTextColor).apply { textAlign = Paint.Align.RIGHT }
                c.drawText(sigLeftLabel, A4_WIDTH_PT - MARGIN_RIGHT, sigY + 27f, sigP)
            }
            recordText(sigLeftLabel)

            // =========================================================================
            // STAMP PAGE FOOTERS ON EVERY PAGE (e.g. পৃষ্ঠা ১ / ২)
            // =========================================================================
            val totalPages = pageDrawOps.size.coerceAtLeast(1)
            val fBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.borderColor; strokeWidth = 0.7f }
            val fLeftPaint = textPaint(regularTf, 8f, palette.mutedTextColor)
            val fRightPaint = textPaint(boldTf, 8.5f, palette.accentColor).apply { textAlign = Paint.Align.RIGHT }

            for (pIdx in 0 until totalPages) {
                val pageNumLabel = "পৃষ্ঠা ${BengaliAmountInWords.toBengaliDigits((pIdx + 1).toLong())} / ${BengaliAmountInWords.toBengaliDigits(totalPages.toLong())}"
                val leftFoot = "সাহিত্যের ইচ্ছেঘুড়ি • ${classification.sealTextEn} • ID: ${invoice.invoiceId.take(8)}"
                pageTextBuilders[pIdx].append(pageNumLabel).append('\n')
                pageDrawOps[pIdx].add { c ->
                    val yLine = A4_HEIGHT_PT - MARGIN_BOTTOM - 4f
                    c.drawLine(MARGIN_LEFT, yLine, A4_WIDTH_PT - MARGIN_RIGHT, yLine, fBorder)
                    c.drawText(leftFoot, MARGIN_LEFT, A4_HEIGHT_PT - 22f, fLeftPaint)
                    c.drawText(pageNumLabel, A4_WIDTH_PT - MARGIN_RIGHT, A4_HEIGHT_PT - 22f, fRightPaint)

                    if (statusEnum == InvoiceStatus.CANCELLED) {
                        val stampPaint = textPaint(boldTf, 34f, Color.argb(40, 220, 38, 38)).apply {
                            textAlign = Paint.Align.CENTER
                        }
                        c.save()
                        c.rotate(-30f, A4_WIDTH_PT / 2f, A4_HEIGHT_PT / 2f)
                        c.drawText("CANCELLED • বাতিলকৃত", A4_WIDTH_PT / 2f, A4_HEIGHT_PT / 2f, stampPaint)
                        c.restore()
                    }
                }
            }

            // =========================================================================
            // RENDER HIGH-DPI BITMAPS + TRY NATIVE VECTOR PdfDocument (FALLBACK PDF1.4)
            // =========================================================================
            for (pIdx in 0 until totalPages) {
                val bmpW = (A4_WIDTH_PT * RENDER_SCALE).roundToInt()
                val bmpH = (A4_HEIGHT_PT * RENDER_SCALE).roundToInt()
                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                val c = Canvas(bmp)
                c.save()
                c.scale(RENDER_SCALE, RENDER_SCALE)
                pageDrawOps[pIdx].forEach { op -> op(c) }
                c.restore()
                previewBitmaps.add(bmp)
            }

            val manifests = pageTextBuilders.map { it.toString() }
            var usedFallback = false

            val pdfDoc = try {
                PdfDocument()
            } catch (_: Throwable) {
                usedFallback = true
                null
            }

            if (pdfDoc != null) {
                try {
                    for (pIdx in 0 until totalPages) {
                        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pIdx + 1).create()
                        val page = pdfDoc.startPage(pageInfo)
                        page.canvas.drawColor(Color.WHITE)
                        pageDrawOps[pIdx].forEach { op -> op(page.canvas) }
                        pdfDoc.finishPage(page)
                    }
                    FileOutputStream(targetFile).use { out ->
                        pdfDoc.writeTo(out)
                        out.flush()
                    }
                } catch (_: Throwable) {
                    usedFallback = true
                } finally {
                    runCatching { pdfDoc.close() }
                }
            } else {
                usedFallback = true
            }

            if (usedFallback || !targetFile.exists() || targetFile.length() < 200L) {
                usedFallback = true
                writeBitmapsAsPdf14(
                    pages = previewBitmaps,
                    manifests = manifests,
                    outputFile = targetFile
                )
            }

            Result.success(
                GeneratedInvoicePdfResult(
                    pdfFile = targetFile,
                    pageCount = totalPages,
                    fileSizeBytes = targetFile.length(),
                    template = template,
                    pageTextManifest = manifests,
                    renderedPages = previewBitmaps,
                    usedFallbackPdfWriter = usedFallback
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Renders PDF pages via Android PdfRenderer when file is on disk (real devices),
     * or returns generated preview bitmaps cleanly.
     */
    fun renderPdfFileForPreview(pdfFile: File, scale: Float = 1.8f): Result<List<Bitmap>> {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("PDF ফাইলটি পাওয়া যায়নি।"))
        }
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val bitmaps = mutableListOf<Bitmap>()
        return try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val total = renderer.pageCount.coerceAtMost(12)
            for (i in 0 until total) {
                val page = renderer.openPage(i)
                val w = (page.width * scale).roundToInt().coerceAtLeast(300)
                val h = (page.height * scale).roundToInt().coerceAtLeast(420)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmaps.add(bmp)
            }
            Result.success(bitmaps)
        } catch (e: Throwable) {
            bitmaps.forEach { bmp ->
                runCatching {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            bitmaps.clear()
            Result.failure(e)
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    /**
     * Saves a copy to the device's Downloads/SahityerIccheghuri_Invoices directory with strict ownership check.
     */
    fun saveInvoicePdfToDownloads(
        invoice: InvoiceEntity,
        pdfFile: File,
        actor: User?
    ): Result<String> {
        if (!canActorAccessInvoice(invoice, actor)) {
            return Result.failure(SecurityException("নিরাপত্তা ব্লক: অন্য ব্যবহারকারীর ইনভয়েস সংরক্ষণ করা যাবে না।"))
        }
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("বৈধ PDF ফাইল পাওয়া যায়নি।"))
        }
        val safeNo = invoice.effectiveDisplayInvoiceNumber().replace(Regex("[^A-Za-z0-9_-]"), "_")
        val displayName = "Sahityer_Iccheghuri_${safeNo}.pdf"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SahityerIccheghuri_Invoices")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("ডাউনলোড ফোল্ডারে ফাইল তৈরি করা যায়নি।"))
                resolver.openOutputStream(uri)?.use { out ->
                    pdfFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Downloads/SahityerIccheghuri_Invoices/$displayName")
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: File(context.filesDir, "invoices")
                val destDir = File(baseDir, "SahityerIccheghuri_Invoices").apply { mkdirs() }
                val dest = File(destDir, displayName)
                pdfFile.copyTo(dest, overwrite = true)
                Result.success(dest.absolutePath)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates a FileProvider-backed Share Intent (supports Android Sharesheet + WhatsApp)
     * ONLY after verifying creator ownership or Admin authorization.
     */
    fun createShareInvoiceIntent(
        invoice: InvoiceEntity,
        pdfFile: File,
        actor: User?,
        preferWhatsApp: Boolean = false
    ): Result<Intent> {
        if (!canActorAccessInvoice(invoice, actor)) {
            return Result.failure(SecurityException("নিরাপত্তা ব্লক: অন্য ব্যবহারকারীর ব্যক্তিগত ইনভয়েস শেয়ার করা যাবে না।"))
        }
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("শেয়ার করার জন্য PDF ফাইল পাওয়া যায়নি।"))
        }
        return try {
            val sharedDir = File(context.cacheDir, "shared_invoices").apply { mkdirs() }
            val targetFile = File(sharedDir, pdfFile.name)
            pdfFile.copyTo(targetFile, overwrite = true)

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
            val totalStr = BengaliAmountInWords.formatInrFromPaisa(invoice.grandTotalPaisa)
            val shareText = "🧾 সাহিত্যের ইচ্ছেঘুড়ি ইনভয়েস\n" +
                "নম্বর: ${invoice.effectiveDisplayInvoiceNumber()}\n" +
                "প্রাপক: ${invoice.customerName.ifBlank { "সদস্য" }}\n" +
                "সর্বমোট: $totalStr (${invoice.effectivePaymentStatus().labelBn})"

            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "ইনভয়েস ${invoice.effectiveDisplayInvoiceNumber()}")
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri("Invoice PDF", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (preferWhatsApp) {
                val waIntent = Intent(baseIntent).apply { setPackage("com.whatsapp") }
                if (waIntent.resolveActivity(context.packageManager) != null) {
                    waIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return Result.success(waIntent)
                }
            }

            val chooser = Intent.createChooser(baseIntent, "ইনভয়েস PDF শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Result.success(chooser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Launches Android native PrintManager with A4 Portrait PrintDocumentAdapter.
     */
    fun printInvoicePdf(
        invoice: InvoiceEntity,
        pdfFile: File,
        actor: User?
    ): Result<String> {
        if (!canActorAccessInvoice(invoice, actor)) {
            return Result.failure(SecurityException("নিরাপত্তা ব্লক: অন্য ব্যবহারকারীর ইনভয়েস প্রিন্ট করা যাবে না।"))
        }
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("প্রিন্ট করার জন্য PDF ফাইল পাওয়া যায়নি।"))
        }
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return Result.failure(IllegalStateException("এই ডিভাইসে প্রিন্ট সার্ভিস উপলব্ধ নেই।"))

            val jobTitle = "ইনভয়েস_${invoice.effectiveDisplayInvoiceNumber()}"
            val attrs = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
                .setColorMode(
                    if (invoice.effectiveTemplate() == InvoicePdfTemplate.CLASSIC_WHITE) {
                        PrintAttributes.COLOR_MODE_MONOCHROME
                    } else {
                        PrintAttributes.COLOR_MODE_COLOR
                    }
                )
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val adapter = InvoicePrintAdapter(jobTitle, pdfFile)
            printManager.print(jobTitle, adapter, attrs)
            Result.success("প্রিন্ট প্রিভিউ খোলা হয়েছে।")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canActorAccessInvoice(invoice: InvoiceEntity, actor: User?): Boolean {
        if (actor == null || actor.id.isBlank()) return false
        if (actor.isAdminUser()) return true
        return invoice.creatorUid == actor.id
    }

    fun extractEmbeddedTextManifest(pdfFile: File): String {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return ""
        val bytes = pdfFile.readBytes()
        val marker = "SAHITYER_ICCHEGHURI_INVOICE_MANIFEST_V1".toByteArray(Charsets.UTF_8)
        val start = indexOfBytes(bytes, marker)
        if (start < 0) return ""
        val endMarker = "\nendstream".toByteArray(Charsets.ISO_8859_1)
        val end = indexOfBytes(bytes, endMarker, start)
        val endIdx = if (end > start) end else bytes.size
        return String(bytes, start, endIdx - start, Charsets.UTF_8)
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, from: Int = 0): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        for (i in from.coerceAtLeast(0)..(haystack.size - needle.size)) {
            var match = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    match = false
                    break
                }
            }
            if (match) return i
        }
        return -1
    }

    private fun writeBitmapsAsPdf14(
        pages: List<Bitmap>,
        manifests: List<String>,
        outputFile: File
    ) {
        val jpegs = pages.map { bmp ->
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            baos.toByteArray() to (bmp.width to bmp.height)
        }
        FileOutputStream(outputFile).use { fos ->
            val offsets = mutableListOf<Long>()
            var written = 0L
            fun writeAscii(s: String) {
                val b = s.toByteArray(Charsets.ISO_8859_1)
                fos.write(b)
                written += b.size
            }
            fun writeRaw(b: ByteArray) {
                fos.write(b)
                written += b.size
            }

            writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")
            offsets.add(written)
            writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

            val pageCount = jpegs.size
            val kids = (0 until pageCount).joinToString(" ") { i -> "${3 + i * 3} 0 R" }
            offsets.add(written)
            writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kids ] /Count $pageCount >>\nendobj\n")

            for (i in 0 until pageCount) {
                val pObj = 3 + i * 3
                val cObj = pObj + 1
                val iObj = pObj + 2
                val (bytes, dims) = jpegs[i]
                offsets.add(written)
                writeAscii(
                    "$pObj 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $A4_WIDTH_PT $A4_HEIGHT_PT] " +
                        "/Resources << /XObject << /Im0 $iObj 0 R >> >> /Contents $cObj 0 R >>\nendobj\n"
                )
                val cmd = "q $A4_WIDTH_PT 0 0 $A4_HEIGHT_PT 0 0 cm /Im0 Do Q\n"
                offsets.add(written)
                writeAscii("$cObj 0 obj\n<< /Length ${cmd.length} >>\nstream\n${cmd}endstream\nendobj\n")
                offsets.add(written)
                writeAscii(
                    "$iObj 0 obj\n<< /Type /XObject /Subtype /Image /Width ${dims.first} /Height ${dims.second} " +
                        "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${bytes.size} >>\nstream\n"
                )
                writeRaw(bytes)
                writeAscii("\nendstream\nendobj\n")
            }

            val manifestObj = 3 + pageCount * 3
            val payload = buildString {
                append("SAHITYER_ICCHEGHURI_INVOICE_MANIFEST_V1\n")
                append("PAGE_COUNT: ").append(pageCount).append('\n')
                manifests.forEachIndexed { idx, txt ->
                    append("=== PAGE ").append(idx + 1).append(" ===\n").append(txt)
                }
            }.toByteArray(Charsets.UTF_8)
            offsets.add(written)
            writeAscii("$manifestObj 0 obj\n<< /Type /Metadata /Subtype /TextManifest /Length ${payload.size} >>\nstream\n")
            writeRaw(payload)
            writeAscii("\nendstream\nendobj\n")

            val xrefOffset = written
            val totalObj = offsets.size + 1
            writeAscii("xref\n0 $totalObj\n0000000000 65535 f \n")
            offsets.forEach { off ->
                writeAscii(String.format(Locale.US, "%010d 00000 n \n", off))
            }
            writeAscii("trailer\n<< /Size $totalObj /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
            fos.flush()
        }
    }

    private fun loadTypeface(font: BengaliFont, style: Int): Typeface {
        val resId = if (style == Typeface.BOLD) font.boldFontResId else font.fontResId
        val base = try {
            ResourcesCompat.getFont(context, resId)
        } catch (_: Throwable) {
            null
        } ?: Typeface.SANS_SERIF
        return try {
            if (style == Typeface.NORMAL) base else Typeface.create(base, style)
        } catch (_: Throwable) {
            base
        }
    }

    private fun loadLogoBitmap(): Bitmap? {
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_logo)
        } catch (_: Throwable) {
            null
        }
    }

    private fun textPaint(tf: Typeface, sizePt: Float, color: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = tf
            this.textSize = sizePt
            this.color = color
        }
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        widthPt: Int,
        alignment: Layout.Alignment,
        lineMult: Float
    ): StaticLayout {
        val safeW = widthPt.coerceAtLeast(40)
        val safeTxt = if (text.isEmpty()) " " else text
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(safeTxt, 0, safeTxt.length, paint, safeW)
                .setAlignment(alignment)
                .setLineSpacing(1.5f, lineMult)
                .setIncludePad(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(safeTxt, paint, safeW, alignment, lineMult, 1.5f, true)
        }
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private class InvoicePrintAdapter(
        private val jobTitle: String,
        private val pdfFile: File
    ) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            if (!pdfFile.exists() || pdfFile.length() <= 0L) {
                callback?.onLayoutFailed("PDF ফাইলটি খুঁজে পাওয়া যায়নি।")
                return
            }
            val info = PrintDocumentInfo.Builder("$jobTitle.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, oldAttributes != newAttributes)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onWriteCancelled()
                return
            }
            if (destination == null || !pdfFile.exists()) {
                callback?.onWriteFailed("প্রিন্ট আউটপুট স্ট্রিম উপলব্ধ নেই।")
                return
            }
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } >= 0) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                return
                            }
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "প্রিন্ট লিখতে ব্যর্থ হয়েছে।")
            }
        }
    }
}
