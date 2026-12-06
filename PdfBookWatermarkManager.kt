package com.example.data.repository

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.CoverAspectRatio
import com.example.data.model.EffectiveWatermarkRenderConfig
import com.example.data.model.PdfAccessPolicy
import com.example.data.model.PdfBookBuildRequest
import com.example.data.model.PdfBookBuildResult
import com.example.data.model.PdfBookChapterInput
import com.example.data.model.PdfPageSection
import com.example.data.model.PdfTocEntry
import com.example.data.model.PdfWatermarkSettings
import com.example.data.model.User
import com.example.data.model.WatermarkPosition
import com.example.ui.theme.BengaliFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% Local & Offline Smart PDF Book Builder + Admin Watermark System Manager.
 *
 * Guarantees:
 * - Zero Firebase Firestore reads/writes and zero Firebase Storage uploads.
 * - Uses existing SharedPreferences ("sahitya_ichheghuri_prefs") for local watermark settings.
 * - Enforces Free (max 8 chapters + mandatory watermark) vs. Paid Premium / Admin access rules.
 * - Generates A5 Portrait (420 x 595 pt) PDFs with accurate Two-Pass Bengali TOC pagination.
 */
class PdfBookWatermarkManager(
    private val context: Context,
    private val prefs: SharedPreferences
) {
    companion object {
        const val KEY_WATERMARK_SETTINGS_JSON = "pdf_watermark_settings_v1"

        // Standard A5 Portrait dimensions in PostScript points (1/72 inch)
        const val A5_WIDTH_PT = 420
        const val A5_HEIGHT_PT = 595

        private const val MARGIN_LEFT = 36f
        private const val MARGIN_RIGHT = 36f
        private const val MARGIN_TOP = 42f
        private const val MARGIN_BOTTOM = 44f

        private const val CONTENT_WIDTH = A5_WIDTH_PT - MARGIN_LEFT - MARGIN_RIGHT // 348f
        private const val FOOTER_RESERVED_HEIGHT = 24f
        private const val USABLE_BODY_HEIGHT = A5_HEIGHT_PT - MARGIN_TOP - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT // 485f

        private const val TOC_ITEMS_PER_PAGE = 14
        private const val MAX_CHAPTERS_HARD_LIMIT = 150
        private const val MAX_CHAPTER_CHARS_HARD_LIMIT = 120_000
    }

    private val _watermarkSettings = MutableStateFlow(loadSettingsFromPrefs())
    val watermarkSettings: StateFlow<PdfWatermarkSettings> = _watermarkSettings.asStateFlow()

    fun loadSettingsFromPrefs(): PdfWatermarkSettings {
        val rawJson = prefs.getString(KEY_WATERMARK_SETTINGS_JSON, null)
        return PdfWatermarkSettings.fromJsonString(rawJson)
    }

    fun reloadSettings(): PdfWatermarkSettings {
        val loaded = loadSettingsFromPrefs()
        _watermarkSettings.value = loaded
        return loaded
    }

    fun saveWatermarkSettingsByAdmin(
        adminUser: User?,
        newSettings: PdfWatermarkSettings
    ): Result<PdfWatermarkSettings> {
        if (adminUser == null || !adminUser.isAdminUser()) {
            return Result.failure(SecurityException("নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত অ্যাডমিন ওয়াটারমার্ক সেটিংস পরিবর্তন করতে পারবেন।"))
        }
        return try {
            val sanitized = newSettings.sanitized().copy(
                updatedAt = System.currentTimeMillis(),
                updatedByEmail = adminUser.email
            )
            prefs.edit().putString(KEY_WATERMARK_SETTINGS_JSON, sanitized.toJsonString()).apply()
            _watermarkSettings.value = sanitized
            Result.success(sanitized)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resetWatermarkSettingsByAdmin(adminUser: User?): Result<PdfWatermarkSettings> {
        if (adminUser == null || !adminUser.isAdminUser()) {
            return Result.failure(SecurityException("নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত অ্যাডমিন ওয়াটারমার্ক সেটিংস রিসেট করতে পারবেন।"))
        }
        return try {
            val defaultSettings = PdfWatermarkSettings(
                updatedAt = System.currentTimeMillis(),
                updatedByEmail = adminUser.email
            ).sanitized()
            prefs.edit().putString(KEY_WATERMARK_SETTINGS_JSON, defaultSettings.toJsonString()).apply()
            _watermarkSettings.value = defaultSettings
            Result.success(defaultSettings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun loadTypeface(font: BengaliFont, style: Int = Typeface.NORMAL): Typeface {
        val base = try {
            ResourcesCompat.getFont(context, font.fontResId)
        } catch (_: Throwable) {
            null
        } ?: Typeface.SERIF
        return if (style == Typeface.NORMAL) {
            base
        } else {
            Typeface.create(base, style)
        }
    }

    /**
     * Loads and center-crops a local gallery image URI to the target [CoverAspectRatio]
     * with safe downsampling and EXIF orientation handling (100% local, zero cloud upload).
     */
    suspend fun loadAndCropCoverBitmap(
        uriString: String?,
        aspectRatio: CoverAspectRatio,
        maxDimensionPx: Int = 1200
    ): Bitmap? = withContext(Dispatchers.IO) {
        loadAndCropCoverBitmapSync(uriString, aspectRatio, maxDimensionPx)
    }

    fun loadAndCropCoverBitmapSync(
        uriString: String?,
        aspectRatio: CoverAspectRatio,
        maxDimensionPx: Int = 1200
    ): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            openUriInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return null
            }

            var sampleSize = 1
            while (
                (boundsOptions.outWidth / sampleSize) > maxDimensionPx * 2 ||
                (boundsOptions.outHeight / sampleSize) > maxDimensionPx * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = max(1, sampleSize)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = openUriInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val rotationDeg = readExifRotationDegrees(uri)
            val orientedBitmap = if (rotationDeg != 0) {
                val matrix = Matrix().apply { postRotate(rotationDeg.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                )
                if (rotated !== rawBitmap) {
                    rawBitmap.recycle()
                }
                rotated
            } else {
                rawBitmap
            }

            cropBitmapToAspectRatio(orientedBitmap, aspectRatio)
        } catch (_: OutOfMemoryError) {
            System.gc()
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun openUriInputStream(uri: Uri): java.io.InputStream? {
        return when (uri.scheme?.lowercase()) {
            "file" -> uri.path?.let { File(it).takeIf { f -> f.exists() }?.inputStream() }
            else -> context.contentResolver.openInputStream(uri)
        }
    }

    private fun readExifRotationDegrees(uri: Uri): Int {
        return try {
            openUriInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun cropBitmapToAspectRatio(source: Bitmap, aspectRatio: CoverAspectRatio): Bitmap {
        val srcW = source.width
        val srcH = source.height
        if (srcW <= 0 || srcH <= 0) return source

        val targetRatio = aspectRatio.aspectFloat
        val currentRatio = srcW.toFloat() / srcH.toFloat()

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = srcH
            cropW = (srcH * targetRatio).roundToInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetRatio).roundToInt().coerceIn(1, srcH)
        }

        val left = ((srcW - cropW) / 2).coerceAtLeast(0)
        val top = ((srcH - cropH) / 2).coerceAtLeast(0)

        if (left == 0 && top == 0 && cropW == srcW && cropH == srcH) {
            return source
        }
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    private sealed class PlannedPdfPage(val section: PdfPageSection) {
        object CoverPage : PlannedPdfPage(PdfPageSection.COVER)
        object TitlePage : PlannedPdfPage(PdfPageSection.TITLE)
        data class DedicationPage(val lines: List<String>) : PlannedPdfPage(PdfPageSection.DEDICATION)
        data class PrefacePage(val lines: List<String>, val isFirstPrefacePage: Boolean, val isLastPrefacePage: Boolean) :
            PlannedPdfPage(PdfPageSection.PREFACE)
        data class TocPage(val entriesSlice: List<PdfTocEntry>, val tocPageIndex: Int, val totalTocPages: Int) :
            PlannedPdfPage(PdfPageSection.TOC)
        data class BodyChapterPage(
            val chapterNumber: Int,
            val chapterTitle: String,
            val category: String,
            val isFirstPageOfChapter: Boolean,
            val lines: List<String>
        ) : PlannedPdfPage(PdfPageSection.BODY)
    }

    /**
     * Builds a complete A5 Portrait (`420 x 595 pt`) PDF book on-device.
     */
    suspend fun buildPdfBook(
        user: User?,
        request: PdfBookBuildRequest,
        overrideWatermarkSettings: PdfWatermarkSettings? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<PdfBookBuildResult> = withContext(Dispatchers.IO) {
        buildPdfBookSync(user, request, overrideWatermarkSettings, nowMillis)
    }

    fun buildPdfBookSync(
        user: User?,
        request: PdfBookBuildRequest,
        overrideWatermarkSettings: PdfWatermarkSettings? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<PdfBookBuildResult> {
        val activeSettings = (overrideWatermarkSettings ?: _watermarkSettings.value).sanitized()
        val accessDecision = PdfAccessPolicy.evaluateUserAccess(
            user = user,
            watermarkSettings = activeSettings,
            nowMillis = nowMillis
        )

        val cleanBookTitle = request.bookTitle.trim().take(120).ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি সংকলন" }
        val cleanSubtitle = request.subtitle.trim().take(140)
        val cleanAuthorName = request.authorName.trim().take(90).ifBlank {
            user?.name?.trim()?.takeIf { it.isNotBlank() } ?: "সাহিত্যের ইচ্ছেঘুড়ি লেখক"
        }
        val cleanDedication = request.dedication.trim().take(1500)
        val cleanPreface = request.preface.trim().take(15_000)

        val validChapters = request.chapters
            .mapNotNull { ch ->
                val t = ch.title.trim().take(140).ifBlank { "শিরোনামহীন লেখা" }
                val c = ch.content.replace("\r\n", "\n").replace('\r', '\n').trim().take(MAX_CHAPTER_CHARS_HARD_LIMIT)
                if (c.isBlank()) null else ch.copy(title = t, content = c)
            }
            .take(MAX_CHAPTERS_HARD_LIMIT)

        if (validChapters.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("বই তৈরির জন্য কমপক্ষে ১টি লেখা বা অধ্যায় (যাতে মূল লেখা আছে) নির্বাচন করুন।")
            )
        }

        // Strict execution-level Free vs. Premium chapter limit check
        if (!accessDecision.isPaidPremiumOrAdmin && validChapters.size > PdfAccessPolicy.MAX_FREE_CHAPTERS) {
            return Result.failure(
                IllegalStateException(
                    "ফ্রি প্ল্যানে সর্বোচ্চ ${User.toBengaliDigits(PdfAccessPolicy.MAX_FREE_CHAPTERS.toLong())}টি লেখা নির্বাচন করা যায় (নির্বাচিত: ${User.toBengaliDigits(validChapters.size.toLong())}টি)। আনলিমিটেড লেখার বই তৈরি করতে প্রিমিয়াম প্ল্যানে আপগ্রেড করুন।"
                )
            )
        }

        val bodyTypeface = loadTypeface(request.selectedFont, Typeface.NORMAL)
        val boldTypeface = loadTypeface(request.selectedFont, Typeface.BOLD)
        val watermarkFont = BengaliFont.fromId(activeSettings.fontId)
        val watermarkTypeface = loadTypeface(watermarkFont, activeSettings.fontStyle.androidTypefaceStyle)

        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyTypeface
            textSize = 11.5f
            color = Color.parseColor("#1E1E1E")
        }

        // ------------------------------------------------------------------
        // PASS 1: Deterministic Page Planning & Exact TOC Page Calculation
        // ------------------------------------------------------------------
        val frontMatterPages = mutableListOf<PlannedPdfPage>()
        frontMatterPages.add(PlannedPdfPage.CoverPage)
        frontMatterPages.add(PlannedPdfPage.TitlePage)

        if (cleanDedication.isNotBlank()) {
            val dedicationLines = paginateTextIntoPageLines(
                text = cleanDedication,
                paint = bodyTextPaint,
                widthPx = (CONTENT_WIDTH - 40f).toInt(),
                firstPageAvailHeight = USABLE_BODY_HEIGHT - 120f,
                subsequentPageAvailHeight = USABLE_BODY_HEIGHT - 80f
            ).firstOrNull() ?: listOf(cleanDedication)
            frontMatterPages.add(PlannedPdfPage.DedicationPage(dedicationLines))
        }

        if (cleanPreface.isNotBlank()) {
            val prefacePageChunks = paginateTextIntoPageLines(
                text = cleanPreface,
                paint = bodyTextPaint,
                widthPx = CONTENT_WIDTH.toInt(),
                firstPageAvailHeight = USABLE_BODY_HEIGHT - 86f,
                subsequentPageAvailHeight = USABLE_BODY_HEIGHT - 36f
            )
            prefacePageChunks.forEachIndexed { idx, lines ->
                frontMatterPages.add(
                    PlannedPdfPage.PrefacePage(
                        lines = lines,
                        isFirstPrefacePage = idx == 0,
                        isLastPrefacePage = idx == prefacePageChunks.lastIndex
                    )
                )
            }
        }

        val tocPageCount = max(1, (validChapters.size + TOC_ITEMS_PER_PAGE - 1) / TOC_ITEMS_PER_PAGE)
        val firstBodyPageNumber = frontMatterPages.size + tocPageCount + 1

        val plannedBodyPages = mutableListOf<PlannedPdfPage.BodyChapterPage>()
        val tocEntries = mutableListOf<PdfTocEntry>()

        validChapters.forEachIndexed { index, chapter ->
            val chapterNum = index + 1
            val chapterStartPageNumber = firstBodyPageNumber + plannedBodyPages.size
            tocEntries.add(
                PdfTocEntry(
                    chapterNumber = chapterNum,
                    chapterTitle = chapter.title,
                    category = chapter.category,
                    startPageNumber = chapterStartPageNumber
                )
            )

            // Reserve extra top space on first page of chapter for chapter badge + title + ornamental rule
            val titleLines = wrapTextToLines(
                text = chapter.title,
                paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = boldTypeface
                    textSize = 16.5f
                },
                widthPx = CONTENT_WIDTH.toInt()
            )
            val headerHeight = 46f + (titleLines.size * 22f) + (if (chapter.category.isNotBlank()) 18f else 0f) + 20f
            val firstPageAvailable = (USABLE_BODY_HEIGHT - headerHeight).coerceAtLeast(140f)
            val nextPageAvailable = (USABLE_BODY_HEIGHT - 28f).coerceAtLeast(180f)

            val chapterPageChunks = paginateTextIntoPageLines(
                text = chapter.content,
                paint = bodyTextPaint,
                widthPx = CONTENT_WIDTH.toInt(),
                firstPageAvailHeight = firstPageAvailable,
                subsequentPageAvailHeight = nextPageAvailable
            )

            chapterPageChunks.forEachIndexed { pageIdx, lines ->
                plannedBodyPages.add(
                    PlannedPdfPage.BodyChapterPage(
                        chapterNumber = chapterNum,
                        chapterTitle = chapter.title,
                        category = chapter.category,
                        isFirstPageOfChapter = pageIdx == 0,
                        lines = lines
                    )
                )
            }
        }

        val tocPages = mutableListOf<PlannedPdfPage.TocPage>()
        val chunkedToc = tocEntries.chunked(TOC_ITEMS_PER_PAGE).ifEmpty { listOf(emptyList()) }
        chunkedToc.forEachIndexed { idx, slice ->
            tocPages.add(
                PlannedPdfPage.TocPage(
                    entriesSlice = slice,
                    tocPageIndex = idx,
                    totalTocPages = chunkedToc.size
                )
            )
        }

        val allPlannedPages = ArrayList<PlannedPdfPage>(
            frontMatterPages.size + tocPages.size + plannedBodyPages.size
        ).apply {
            addAll(frontMatterPages)
            addAll(tocPages)
            addAll(plannedBodyPages)
        }

        // Load cover bitmap once (if provided) and recycle after drawing Cover Page
        val coverBitmap = loadAndCropCoverBitmapSync(
            uriString = request.coverImageUriString,
            aspectRatio = request.coverAspectRatio,
            maxDimensionPx = 1100
        )

        // ------------------------------------------------------------------
        // PASS 2: Render PdfDocument & Save to Local File
        // ------------------------------------------------------------------
        val outputDir = File(context.cacheDir, "shared_ebooks").apply { mkdirs() }
        val safeFileSlug = cleanBookTitle
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .ifBlank { "sahityer_iccheghuri_book" }
            .take(45)
        val outputFile = File(outputDir, "${safeFileSlug}_${System.currentTimeMillis()}.pdf")

        var anyWatermarkRendered = false
        val pdfDocument = PdfDocument()

        try {
            var useBitmapPdfFallback = false
            try {
                allPlannedPages.forEachIndexed { idx, plannedPage ->
                    val pageNumber = idx + 1
                    val pageInfo = PdfDocument.PageInfo.Builder(A5_WIDTH_PT, A5_HEIGHT_PT, pageNumber).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val wmDrawn = drawSinglePlannedPage(
                        canvas = page.canvas,
                        plannedPage = plannedPage,
                        pageNumber = pageNumber,
                        totalPages = allPlannedPages.size,
                        cleanBookTitle = cleanBookTitle,
                        cleanSubtitle = cleanSubtitle,
                        cleanAuthorName = cleanAuthorName,
                        validChapterCount = validChapters.size,
                        coverBitmap = coverBitmap,
                        coverAspectRatio = request.coverAspectRatio,
                        activeSettings = activeSettings,
                        isPaidPremiumOrAdmin = accessDecision.isPaidPremiumOrAdmin,
                        boldTypeface = boldTypeface,
                        bodyTypeface = bodyTypeface,
                        watermarkTypeface = watermarkTypeface
                    )
                    if (wmDrawn) {
                        anyWatermarkRendered = true
                    }
                    pdfDocument.finishPage(page)
                }

                FileOutputStream(outputFile).use { out ->
                    pdfDocument.writeTo(out)
                    out.flush()
                }
            } catch (illegalState: IllegalStateException) {
                // In local JVM / Robolectric unit tests, PdfDocument.nativeCreateDocument() returns 0
                // and startPage() throws IllegalStateException("document is closed!").
                // Fall back to rendering each page onto a Skia Bitmap Canvas and writing a valid %PDF-1.4 file.
                useBitmapPdfFallback = true
            }

            if (useBitmapPdfFallback) {
                anyWatermarkRendered = writeCanvasPagesToPdf14File(
                    outputFile = outputFile,
                    allPlannedPages = allPlannedPages,
                    cleanBookTitle = cleanBookTitle,
                    cleanSubtitle = cleanSubtitle,
                    cleanAuthorName = cleanAuthorName,
                    validChapterCount = validChapters.size,
                    coverBitmap = coverBitmap,
                    coverAspectRatio = request.coverAspectRatio,
                    activeSettings = activeSettings,
                    isPaidPremiumOrAdmin = accessDecision.isPaidPremiumOrAdmin,
                    boldTypeface = boldTypeface,
                    bodyTypeface = bodyTypeface,
                    watermarkTypeface = watermarkTypeface
                )
            }

            return Result.success(
                PdfBookBuildResult(
                    pdfFile = outputFile,
                    totalPages = allPlannedPages.size,
                    chapterCount = validChapters.size,
                    tocEntries = tocEntries,
                    isPaidPremiumOrAdmin = accessDecision.isPaidPremiumOrAdmin,
                    watermarkApplied = anyWatermarkRendered,
                    pageWidthPt = A5_WIDTH_PT,
                    pageHeightPt = A5_HEIGHT_PT
                )
            )
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Exception) {
            }
            if (coverBitmap != null && !coverBitmap.isRecycled) {
                coverBitmap.recycle()
            }
        }
    }

    private fun drawSinglePlannedPage(
        canvas: Canvas,
        plannedPage: PlannedPdfPage,
        pageNumber: Int,
        totalPages: Int,
        cleanBookTitle: String,
        cleanSubtitle: String,
        cleanAuthorName: String,
        validChapterCount: Int,
        coverBitmap: Bitmap?,
        coverAspectRatio: CoverAspectRatio,
        activeSettings: PdfWatermarkSettings,
        isPaidPremiumOrAdmin: Boolean,
        boldTypeface: Typeface,
        bodyTypeface: Typeface,
        watermarkTypeface: Typeface
    ): Boolean {
        // Base paper background
        val bgPaint = Paint().apply {
            color = if (plannedPage is PlannedPdfPage.CoverPage) Color.parseColor("#FAF6EE") else Color.parseColor("#FFFDF9")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, A5_WIDTH_PT.toFloat(), A5_HEIGHT_PT.toFloat(), bgPaint)

        // Optional decorative page border
        if (activeSettings.showPageBorder && plannedPage !is PlannedPdfPage.CoverPage) {
            drawOrnamentalPageBorder(canvas)
        }

        when (plannedPage) {
            is PlannedPdfPage.CoverPage -> {
                drawCoverPage(
                    canvas = canvas,
                    bookTitle = cleanBookTitle,
                    subtitle = cleanSubtitle,
                    authorName = cleanAuthorName,
                    coverBitmap = coverBitmap,
                    aspectRatio = coverAspectRatio,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
            is PlannedPdfPage.TitlePage -> {
                drawInnerTitlePage(
                    canvas = canvas,
                    bookTitle = cleanBookTitle,
                    subtitle = cleanSubtitle,
                    authorName = cleanAuthorName,
                    chapterCount = validChapterCount,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
            is PlannedPdfPage.DedicationPage -> {
                drawDedicationPage(
                    canvas = canvas,
                    lines = plannedPage.lines,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
            is PlannedPdfPage.PrefacePage -> {
                drawPrefacePage(
                    canvas = canvas,
                    lines = plannedPage.lines,
                    authorName = cleanAuthorName,
                    isFirstPage = plannedPage.isFirstPrefacePage,
                    isLastPage = plannedPage.isLastPrefacePage,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
            is PlannedPdfPage.TocPage -> {
                drawTocPage(
                    canvas = canvas,
                    entries = plannedPage.entriesSlice,
                    tocPageIndex = plannedPage.tocPageIndex,
                    totalTocPages = plannedPage.totalTocPages,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
            is PlannedPdfPage.BodyChapterPage -> {
                drawBodyChapterPage(
                    canvas = canvas,
                    pageData = plannedPage,
                    bookTitle = cleanBookTitle,
                    boldTypeface = boldTypeface,
                    regularTypeface = bodyTypeface
                )
            }
        }

        // Page Footer (for all non-cover pages)
        if (plannedPage !is PlannedPdfPage.CoverPage) {
            drawPageFooter(
                canvas = canvas,
                bookTitle = cleanBookTitle,
                pageNumber = pageNumber,
                totalPages = totalPages,
                regularTypeface = bodyTypeface
            )
        }

        // Shared Watermark Engine
        val wmConfig = activeSettings.resolveEffectiveConfigForPage(
            section = plannedPage.section,
            isPaidPremiumOrAdmin = isPaidPremiumOrAdmin,
            authorName = cleanAuthorName,
            bookTitle = cleanBookTitle
        )
        if (wmConfig != null) {
            drawWatermarkOnCanvas(
                canvas = canvas,
                pageWidth = A5_WIDTH_PT.toFloat(),
                pageHeight = A5_HEIGHT_PT.toFloat(),
                config = wmConfig,
                typeface = watermarkTypeface
            )
            return true
        }
        return false
    }

    /**
     * Standards-compliant %PDF-1.4 writer used when Android's native PdfDocument JNI pointer
     * is unavailable (e.g., under JVM/Robolectric unit tests). Renders each page via [drawSinglePlannedPage]
     * onto an A5 Bitmap Canvas and embeds each page into a multi-page A5 (420 x 595 pt) PDF-1.4 file.
     */
    private fun writeCanvasPagesToPdf14File(
        outputFile: File,
        allPlannedPages: List<PlannedPdfPage>,
        cleanBookTitle: String,
        cleanSubtitle: String,
        cleanAuthorName: String,
        validChapterCount: Int,
        coverBitmap: Bitmap?,
        coverAspectRatio: CoverAspectRatio,
        activeSettings: PdfWatermarkSettings,
        isPaidPremiumOrAdmin: Boolean,
        boldTypeface: Typeface,
        bodyTypeface: Typeface,
        watermarkTypeface: Typeface
    ): Boolean {
        var anyWatermarkRendered = false
        val pageJpegBytesList = ArrayList<ByteArray>(allPlannedPages.size)

        allPlannedPages.forEachIndexed { idx, plannedPage ->
            val pageBitmap = Bitmap.createBitmap(A5_WIDTH_PT, A5_HEIGHT_PT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(pageBitmap)
            val wmDrawn = drawSinglePlannedPage(
                canvas = canvas,
                plannedPage = plannedPage,
                pageNumber = idx + 1,
                totalPages = allPlannedPages.size,
                cleanBookTitle = cleanBookTitle,
                cleanSubtitle = cleanSubtitle,
                cleanAuthorName = cleanAuthorName,
                validChapterCount = validChapterCount,
                coverBitmap = coverBitmap,
                coverAspectRatio = coverAspectRatio,
                activeSettings = activeSettings,
                isPaidPremiumOrAdmin = isPaidPremiumOrAdmin,
                boldTypeface = boldTypeface,
                bodyTypeface = bodyTypeface,
                watermarkTypeface = watermarkTypeface
            )
            if (wmDrawn) {
                anyWatermarkRendered = true
            }
            val baos = java.io.ByteArrayOutputStream()
            pageBitmap.compress(Bitmap.CompressFormat.JPEG, 88, baos)
            pageBitmap.recycle()
            pageJpegBytesList.add(baos.toByteArray())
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
                val jpegBytes = pageJpegBytesList[i]

                // Page Object
                offsets.add(bytesWritten)
                writeAscii(
                    "$pageObjNum 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $A5_WIDTH_PT $A5_HEIGHT_PT] " +
                            "/Resources << /XObject << /Im0 $imgObjNum 0 R >> >> /Contents $contentObjNum 0 R >>\nendobj\n"
                )

                // Content Stream Object
                val contentCmd = "q $A5_WIDTH_PT 0 0 $A5_HEIGHT_PT 0 0 cm /Im0 Do Q\n"
                offsets.add(bytesWritten)
                writeAscii(
                    "$contentObjNum 0 obj\n<< /Length ${contentCmd.length} >>\nstream\n$contentCmd" +
                            "endstream\nendobj\n"
                )

                // Image XObject
                offsets.add(bytesWritten)
                writeAscii(
                    "$imgObjNum 0 obj\n<< /Type /XObject /Subtype /Image /Width $A5_WIDTH_PT /Height $A5_HEIGHT_PT " +
                            "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n"
                )
                writeBytes(jpegBytes)
                writeAscii("\nendstream\nendobj\n")
            }

            val xrefOffset = bytesWritten
            val totalObjects = offsets.size + 1
            writeAscii("xref\n0 $totalObjects\n0000000000 65535 f \n")
            for (off in offsets) {
                writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", off))
            }
            writeAscii("trailer\n<< /Size $totalObjects /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
            fileOut.flush()
        }

        return anyWatermarkRendered
    }

    /**
     * Splits text into wrapped visual lines using StaticLayout and groups those lines into pages
     * so that no line is ever sliced horizontally across page boundaries.
     */
    private fun paginateTextIntoPageLines(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        firstPageAvailHeight: Float,
        subsequentPageAvailHeight: Float
    ): List<List<String>> {
        val allWrappedLines = wrapTextToLines(text, paint, widthPx)
        if (allWrappedLines.isEmpty()) return listOf(emptyList())

        val lineSpacingHeight = paint.fontSpacing * 1.38f
        val pages = mutableListOf<List<String>>()
        var currentPageLines = mutableListOf<String>()
        var usedHeight = 0f
        var maxAvail = firstPageAvailHeight

        for (line in allWrappedLines) {
            val lineHeight = if (line.isBlank()) lineSpacingHeight * 0.65f else lineSpacingHeight
            if (currentPageLines.isNotEmpty() && (usedHeight + lineHeight) > maxAvail) {
                pages.add(currentPageLines)
                currentPageLines = mutableListOf()
                usedHeight = 0f
                maxAvail = subsequentPageAvailHeight
            }
            currentPageLines.add(line)
            usedHeight += lineHeight
        }

        if (currentPageLines.isNotEmpty()) {
            pages.add(currentPageLines)
        }
        return if (pages.isEmpty()) listOf(emptyList()) else pages
    }

    private fun wrapTextToLines(
        text: String,
        paint: TextPaint,
        widthPx: Int
    ): List<String> {
        val safeWidth = max(60, widthPx)
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val rawParagraphs = normalized.split("\n")
        val wrappedLines = mutableListOf<String>()

        for (paragraph in rawParagraphs) {
            if (paragraph.isBlank()) {
                wrappedLines.add("")
                continue
            }
            val layout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(paragraph, 0, paragraph.length, paint, safeWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(paragraph, paint, safeWidth, Layout.Alignment.ALIGN_NORMAL, 1.0f, 0.0f, false)
            }
            for (lineIdx in 0 until layout.lineCount) {
                val start = layout.getLineStart(lineIdx)
                val end = layout.getLineEnd(lineIdx)
                wrappedLines.add(paragraph.substring(start, end).trimEnd())
            }
        }
        return wrappedLines
    }

    private fun drawOrnamentalPageBorder(canvas: Canvas) {
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7CCC8")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EFEBE9")
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        canvas.drawRect(18f, 18f, A5_WIDTH_PT - 18f, A5_HEIGHT_PT - 18f, outerPaint)
        canvas.drawRect(22f, 22f, A5_WIDTH_PT - 22f, A5_HEIGHT_PT - 22f, innerPaint)
    }

    private fun drawCoverPage(
        canvas: Canvas,
        bookTitle: String,
        subtitle: String,
        authorName: String,
        coverBitmap: Bitmap?,
        aspectRatio: CoverAspectRatio,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val w = A5_WIDTH_PT.toFloat()
        val h = A5_HEIGHT_PT.toFloat()

        if (coverBitmap != null && !coverBitmap.isRecycled) {
            if (aspectRatio == CoverAspectRatio.RATIO_9_16) {
                // Full-bleed A5 Portrait Cover with bottom title plaque
                val destRect = RectF(18f, 18f, w - 18f, h - 18f)
                val srcRect = Rect(0, 0, coverBitmap.width, coverBitmap.height)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(coverBitmap, srcRect, destRect, bmpPaint)

                // Dark gradient overlay at bottom for crisp Bengali title typography
                val overlayRect = RectF(18f, h * 0.56f, w - 18f, h - 18f)
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        overlayRect.top,
                        0f,
                        overlayRect.bottom,
                        intArrayOf(
                            Color.argb(10, 15, 23, 18),
                            Color.argb(200, 15, 23, 18),
                            Color.argb(235, 10, 18, 12)
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(overlayRect, gradPaint)

                // Border frame
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(180, 255, 213, 79)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f
                }
                canvas.drawRect(26f, 26f, w - 26f, h - 26f, borderPaint)

                drawCenteredCoverTypography(
                    canvas = canvas,
                    bookTitle = bookTitle,
                    subtitle = subtitle,
                    authorName = authorName,
                    topStartY = h * 0.67f,
                    titleColor = Color.WHITE,
                    subtitleColor = Color.parseColor("#E0F2F1"),
                    authorColor = Color.parseColor("#FFD54F"),
                    boldTypeface = boldTypeface,
                    regularTypeface = regularTypeface
                )
            } else {
                // 16:9 Landscape Banner Cover inside A5 Portrait page
                val bgGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        h,
                        Color.parseColor("#132A1E"),
                        Color.parseColor("#0B1911"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, bgGrad)

                val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#C5A059")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
                canvas.drawRect(20f, 20f, w - 20f, h - 20f, goldBorder)

                // Top emblem
                val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = regularTypeface
                    textSize = 10.5f
                    color = Color.parseColor("#E6C687")
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("সাহিত্যের ইচ্ছেঘুড়ি • বিশেষ সংকলন", w / 2f, 52f, badgePaint)

                // 16:9 Banner Frame
                val bannerMargin = 34f
                val bannerWidth = w - (bannerMargin * 2f)
                val bannerHeight = bannerWidth * (9f / 16f)
                val bannerTop = 72f
                val bannerRect = RectF(bannerMargin, bannerTop, bannerMargin + bannerWidth, bannerTop + bannerHeight)

                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(
                    coverBitmap,
                    Rect(0, 0, coverBitmap.width, coverBitmap.height),
                    bannerRect,
                    bmpPaint
                )

                val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E6C687")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                }
                canvas.drawRect(bannerRect, frameStroke)

                drawCenteredCoverTypography(
                    canvas = canvas,
                    bookTitle = bookTitle,
                    subtitle = subtitle,
                    authorName = authorName,
                    topStartY = bannerRect.bottom + 48f,
                    titleColor = Color.WHITE,
                    subtitleColor = Color.parseColor("#CFD8DC"),
                    authorColor = Color.parseColor("#FFD54F"),
                    boldTypeface = boldTypeface,
                    regularTypeface = regularTypeface
                )
            }
        } else {
            // Royal Literary Ornamental Cover when no gallery image is chosen
            val bgGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    w,
                    h,
                    intArrayOf(
                        Color.parseColor("#143325"),
                        Color.parseColor("#1B4332"),
                        Color.parseColor("#0D2118")
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, bgGrad)

            val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D4AF37")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(130, 212, 175, 55)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRect(22f, 22f, w - 22f, h - 22f, outerFrame)
            canvas.drawRect(28f, 28f, w - 28f, h - 28f, innerFrame)

            val crestPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = 12f
                color = Color.parseColor("#E6C687")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("✦ সাহিত্যের ইচ্ছেঘুড়ি প্রকাশনা ✦", w / 2f, 96f, crestPaint)

            drawCenteredCoverTypography(
                canvas = canvas,
                bookTitle = bookTitle,
                subtitle = subtitle,
                authorName = authorName,
                topStartY = 210f,
                titleColor = Color.WHITE,
                subtitleColor = Color.parseColor("#B2DFDB"),
                authorColor = Color.parseColor("#FFD54F"),
                boldTypeface = boldTypeface,
                regularTypeface = regularTypeface
            )
        }
    }

    private fun drawCenteredCoverTypography(
        canvas: Canvas,
        bookTitle: String,
        subtitle: String,
        authorName: String,
        topStartY: Float,
        titleColor: Int,
        subtitleColor: Int,
        authorColor: Int,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val centerX = A5_WIDTH_PT / 2f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 23f
            color = titleColor
            textAlign = Paint.Align.CENTER
        }
        val titleLines = wrapTextToLines(bookTitle, titlePaint, (A5_WIDTH_PT - 84))
        var cursorY = topStartY
        titleLines.take(3).forEach { line ->
            canvas.drawText(line, centerX, cursorY, titlePaint)
            cursorY += 30f
        }

        if (subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 12.5f
                color = subtitleColor
                textAlign = Paint.Align.CENTER
            }
            val subLines = wrapTextToLines(subtitle, subPaint, (A5_WIDTH_PT - 96))
            cursorY += 4f
            subLines.take(2).forEach { line ->
                canvas.drawText(line, centerX, cursorY, subPaint)
                cursorY += 18f
            }
        }

        // Ornamental divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = authorColor
            strokeWidth = 1.4f
        }
        cursorY += 8f
        canvas.drawLine(centerX - 48f, cursorY, centerX + 48f, cursorY, divPaint)

        cursorY += 26f
        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 14.5f
            color = authorColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(authorName, centerX, cursorY, authorPaint)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 9.5f
            color = Color.argb(190, 240, 240, 240)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("সাহিত্যের ইচ্ছেঘুড়ি • ডিজিটাল গ্রন্থ সংকলন", centerX, A5_HEIGHT_PT - 34f, footerPaint)
    }

    private fun drawInnerTitlePage(
        canvas: Canvas,
        bookTitle: String,
        subtitle: String,
        authorName: String,
        chapterCount: Int,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val centerX = A5_WIDTH_PT / 2f
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 10.5f
            color = Color.parseColor("#5D4037")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("নামপত্র • সাহিত্যের ইচ্ছেঘুড়ি", centerX, 95f, headerPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 22f
            color = Color.parseColor("#1B5E20")
            textAlign = Paint.Align.CENTER
        }
        val titleLines = wrapTextToLines(bookTitle, titlePaint, CONTENT_WIDTH.toInt())
        var y = 185f
        titleLines.take(3).forEach { line ->
            canvas.drawText(line, centerX, y, titlePaint)
            y += 28f
        }

        if (subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 12.5f
                color = Color.parseColor("#4E342E")
                textAlign = Paint.Align.CENTER
            }
            val subLines = wrapTextToLines(subtitle, subPaint, CONTENT_WIDTH.toInt())
            y += 6f
            subLines.take(2).forEach { line ->
                canvas.drawText(line, centerX, y, subPaint)
                y += 18f
            }
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B5E20")
            strokeWidth = 1.2f
        }
        y += 14f
        canvas.drawLine(centerX - 45f, y, centerX + 45f, y, rulePaint)

        y += 32f
        val authorLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 11f
            color = Color.parseColor("#616161")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("রচনা ও সংকলন", centerX, y, authorLabelPaint)

        y += 22f
        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 16f
            color = Color.parseColor("#212121")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(authorName, centerX, y, authorPaint)

        y += 34f
        val countText = "মোট সংকলিত রচনা: ${User.toBengaliDigits(chapterCount.toLong())}টি"
        canvas.drawText(countText, centerX, y, authorLabelPaint)

        val pubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 10.5f
            color = Color.parseColor("#546E7A")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("প্রকাশনায়: সাহিত্যের ইচ্ছেঘুড়ি ডিজিটাল সংস্করণ", centerX, A5_HEIGHT_PT - 88f, pubPaint)
    }

    private fun drawDedicationPage(
        canvas: Canvas,
        lines: List<String>,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val centerX = A5_WIDTH_PT / 2f
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 16f
            color = Color.parseColor("#1B5E20")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("উৎসর্গ", centerX, 130f, headingPaint)

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5D6A7")
            strokeWidth = 1f
        }
        canvas.drawLine(centerX - 36f, 142f, centerX + 36f, 142f, rulePaint)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(regularTypeface, Typeface.ITALIC)
            textSize = 12f
            color = Color.parseColor("#2E3D32")
            textAlign = Paint.Align.CENTER
        }
        var y = 182f
        val lineStep = textPaint.fontSpacing * 1.45f
        for (line in lines) {
            if (y > A5_HEIGHT_PT - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT) break
            canvas.drawText(line, centerX, y, textPaint)
            y += if (line.isBlank()) lineStep * 0.65f else lineStep
        }
    }

    private fun drawPrefacePage(
        canvas: Canvas,
        lines: List<String>,
        authorName: String,
        isFirstPage: Boolean,
        isLastPage: Boolean,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        var y = MARGIN_TOP + 18f
        if (isFirstPage) {
            val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = 16f
                color = Color.parseColor("#1B5E20")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("ভূমিকা / প্রাককথন", A5_WIDTH_PT / 2f, y, headingPaint)
            y += 14f
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C8E6C9")
                strokeWidth = 1f
            }
            canvas.drawLine(MARGIN_LEFT + 60f, y, A5_WIDTH_PT - MARGIN_RIGHT - 60f, y, rulePaint)
            y += 28f
        } else {
            val contPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 9.5f
                color = Color.parseColor("#757575")
            }
            canvas.drawText("ভূমিকা (চলমান)", MARGIN_LEFT, y, contPaint)
            y += 22f
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 11.5f
            color = Color.parseColor("#212121")
        }
        val lineStep = bodyPaint.fontSpacing * 1.38f
        for (line in lines) {
            if (y > A5_HEIGHT_PT - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT) break
            if (line.isNotBlank()) {
                canvas.drawText(line, MARGIN_LEFT, y, bodyPaint)
            }
            y += if (line.isBlank()) lineStep * 0.65f else lineStep
        }

        if (isLastPage && y + 26f <= A5_HEIGHT_PT - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT) {
            val signPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = 11.5f
                color = Color.parseColor("#1B5E20")
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("— $authorName", A5_WIDTH_PT - MARGIN_RIGHT, y + 20f, signPaint)
        }
    }

    private fun drawTocPage(
        canvas: Canvas,
        entries: List<PdfTocEntry>,
        tocPageIndex: Int,
        totalTocPages: Int,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        var y = MARGIN_TOP + 18f
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 17f
            color = Color.parseColor("#1B5E20")
            textAlign = Paint.Align.CENTER
        }
        val titleText = if (totalTocPages > 1) {
            "সূচিপত্র (${User.toBengaliDigits((tocPageIndex + 1).toLong())}/${User.toBengaliDigits(totalTocPages.toLong())})"
        } else {
            "সূচিপত্র"
        }
        canvas.drawText(titleText, A5_WIDTH_PT / 2f, y, headingPaint)

        y += 14f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5D6A7")
            strokeWidth = 1.2f
        }
        canvas.drawLine(MARGIN_LEFT, y, A5_WIDTH_PT - MARGIN_RIGHT, y, divPaint)
        y += 26f

        val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 11.5f
            color = Color.parseColor("#212121")
        }
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 11.5f
            color = Color.parseColor("#1B5E20")
            textAlign = Paint.Align.RIGHT
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BDBDBD")
            strokeWidth = 0.8f
        }

        for (entry in entries) {
            if (y > A5_HEIGHT_PT - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT) break
            val chNumBn = User.toBengaliDigits(entry.chapterNumber.toLong())
            val pgNumBn = User.toBengaliDigits(entry.startPageNumber.toLong())
            val rawLabel = "$chNumBn. ${entry.chapterTitle}"
            val maxTitleWidth = CONTENT_WIDTH - 56f
            val clippedLabel = ellipsizeText(rawLabel, rowPaint, maxTitleWidth)

            canvas.drawText(clippedLabel, MARGIN_LEFT, y, rowPaint)
            val pageText = "পৃ. $pgNumBn"
            canvas.drawText(pageText, A5_WIDTH_PT - MARGIN_RIGHT, y, numPaint)

            val labelEnd = MARGIN_LEFT + rowPaint.measureText(clippedLabel) + 8f
            val pageStart = A5_WIDTH_PT - MARGIN_RIGHT - numPaint.measureText(pageText) - 8f
            if (pageStart > labelEnd) {
                var dotX = labelEnd
                while (dotX < pageStart) {
                    canvas.drawCircle(dotX, y - 3.5f, 0.9f, dotPaint)
                    dotX += 5f
                }
            }
            y += 28f
        }
    }

    private fun drawBodyChapterPage(
        canvas: Canvas,
        pageData: PlannedPdfPage.BodyChapterPage,
        bookTitle: String,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        var y = MARGIN_TOP + 12f
        val centerX = A5_WIDTH_PT / 2f

        if (pageData.isFirstPageOfChapter) {
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = 10.5f
                color = Color.parseColor("#2E7D32")
                textAlign = Paint.Align.CENTER
            }
            val chNumBn = User.toBengaliDigits(pageData.chapterNumber.toLong())
            canvas.drawText("অধ্যায় $chNumBn", centerX, y, badgePaint)
            y += 22f

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = 16.5f
                color = Color.parseColor("#1B5E20")
                textAlign = Paint.Align.CENTER
            }
            val wrappedTitle = wrapTextToLines(pageData.chapterTitle, titlePaint, CONTENT_WIDTH.toInt())
            wrappedTitle.forEach { line ->
                canvas.drawText(line, centerX, y, titlePaint)
                y += 22f
            }

            if (pageData.category.isNotBlank()) {
                val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = regularTypeface
                    textSize = 9.5f
                    color = Color.parseColor("#6D4C41")
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("বিভাগ: ${pageData.category}", centerX, y, catPaint)
                y += 14f
            }

            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C8E6C9")
                strokeWidth = 1f
            }
            canvas.drawLine(centerX - 50f, y, centerX + 50f, y, rulePaint)
            y += 22f
        } else {
            // Running header on continuation pages
            val runningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 9f
                color = Color.parseColor("#757575")
            }
            val headerLabel = ellipsizeText("${pageData.chapterTitle} • $bookTitle", runningPaint, CONTENT_WIDTH)
            canvas.drawText(headerLabel, MARGIN_LEFT, MARGIN_TOP - 4f, runningPaint)
            y = MARGIN_TOP + 18f
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 11.5f
            color = Color.parseColor("#1E1E1E")
        }
        val lineStep = bodyPaint.fontSpacing * 1.38f

        for (line in pageData.lines) {
            if (y > A5_HEIGHT_PT - MARGIN_BOTTOM - FOOTER_RESERVED_HEIGHT) break
            if (line.isNotBlank()) {
                canvas.drawText(line, MARGIN_LEFT, y, bodyPaint)
            }
            y += if (line.isBlank()) lineStep * 0.65f else lineStep
        }
    }

    private fun drawPageFooter(
        canvas: Canvas,
        bookTitle: String,
        pageNumber: Int,
        totalPages: Int,
        regularTypeface: Typeface
    ) {
        val footerY = A5_HEIGHT_PT - 24f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E0E0")
            strokeWidth = 0.7f
        }
        canvas.drawLine(MARGIN_LEFT, footerY - 12f, A5_WIDTH_PT - MARGIN_RIGHT, footerY - 12f, linePaint)

        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 8.5f
            color = Color.parseColor("#757575")
        }
        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 9f
            color = Color.parseColor("#424242")
            textAlign = Paint.Align.RIGHT
        }

        val clippedBook = ellipsizeText("সাহিত্যের ইচ্ছেঘুড়ি • $bookTitle", leftPaint, CONTENT_WIDTH * 0.68f)
        canvas.drawText(clippedBook, MARGIN_LEFT, footerY, leftPaint)

        val pageBn = "পৃষ্ঠা ${User.toBengaliDigits(pageNumber.toLong())} / ${User.toBengaliDigits(totalPages.toLong())}"
        canvas.drawText(pageBn, A5_WIDTH_PT - MARGIN_RIGHT, footerY, rightPaint)
    }

    /**
     * Unified Watermark Canvas Renderer used by BOTH the final PDF Document and the Admin Live Preview.
     * Supports arbitrary canvas scaling via [scaleFactor] (1f for native A5 420x595 pt).
     */
    fun drawWatermarkOnCanvas(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        config: EffectiveWatermarkRenderConfig,
        typeface: Typeface
    ) {
        val scaleFactor = pageWidth / A5_WIDTH_PT.toFloat()
        val alphaInt = (config.opacity.coerceIn(0.05f, 0.50f) * 255f).roundToInt().coerceIn(12, 130)

        val baseColor = config.colorInt
        val watermarkColorWithAlpha = Color.argb(
            alphaInt,
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )

        val primaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.fontSizePt * scaleFactor
            color = watermarkColorWithAlpha
            textAlign = Paint.Align.CENTER
        }

        val secondaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = max(8f, config.fontSizePt * 0.58f) * scaleFactor
            color = watermarkColorWithAlpha
            textAlign = Paint.Align.CENTER
        }

        val primary = config.primaryText
        val secondary = config.secondaryText

        when (config.position) {
            WatermarkPosition.DIAGONAL_CENTER -> {
                canvas.save()
                val cx = pageWidth / 2f
                val cy = pageHeight / 2f
                canvas.translate(cx, cy)
                canvas.rotate(config.rotationDegrees)
                canvas.drawText(primary, 0f, 0f, primaryPaint)
                if (secondary.isNotBlank()) {
                    canvas.drawText(secondary, 0f, primaryPaint.fontSpacing * 0.95f, secondaryPaint)
                }
                canvas.restore()
            }
            WatermarkPosition.CENTER -> {
                canvas.save()
                val cx = pageWidth / 2f
                val cy = pageHeight / 2f
                canvas.translate(cx, cy)
                if (config.rotationDegrees != 0f) {
                    canvas.rotate(config.rotationDegrees)
                }
                canvas.drawText(primary, 0f, 0f, primaryPaint)
                if (secondary.isNotBlank()) {
                    canvas.drawText(secondary, 0f, primaryPaint.fontSpacing * 0.95f, secondaryPaint)
                }
                canvas.restore()
            }
            WatermarkPosition.TOP_HEADER -> {
                val cx = pageWidth / 2f
                val topY = 30f * scaleFactor
                canvas.drawText(primary, cx, topY, primaryPaint)
                if (secondary.isNotBlank()) {
                    canvas.drawText(secondary, cx, topY + primaryPaint.fontSpacing * 0.8f, secondaryPaint)
                }
            }
            WatermarkPosition.BOTTOM_FOOTER -> {
                val cx = pageWidth / 2f
                val bottomY = pageHeight - (38f * scaleFactor)
                val combined = if (secondary.isNotBlank()) "$primary • $secondary" else primary
                val footerWmPaint = TextPaint(primaryPaint).apply {
                    textSize = min(primaryPaint.textSize, 13f * scaleFactor)
                }
                canvas.drawText(combined, cx, bottomY, footerWmPaint)
            }
            WatermarkPosition.BOTTOM_RIGHT -> {
                val rightPaint = TextPaint(primaryPaint).apply {
                    textAlign = Paint.Align.RIGHT
                }
                val rightSecPaint = TextPaint(secondaryPaint).apply {
                    textAlign = Paint.Align.RIGHT
                }
                val x = pageWidth - (36f * scaleFactor)
                val y = pageHeight - (54f * scaleFactor)
                canvas.drawText(primary, x, y, rightPaint)
                if (secondary.isNotBlank()) {
                    canvas.drawText(secondary, x, y + rightPaint.fontSpacing * 0.85f, rightSecPaint)
                }
            }
            WatermarkPosition.TOP_RIGHT -> {
                val rightPaint = TextPaint(primaryPaint).apply {
                    textAlign = Paint.Align.RIGHT
                }
                val rightSecPaint = TextPaint(secondaryPaint).apply {
                    textAlign = Paint.Align.RIGHT
                }
                val x = pageWidth - (36f * scaleFactor)
                val y = 38f * scaleFactor
                canvas.drawText(primary, x, y, rightPaint)
                if (secondary.isNotBlank()) {
                    canvas.drawText(secondary, x, y + rightPaint.fontSpacing * 0.85f, rightSecPaint)
                }
            }
            WatermarkPosition.TILED_REPEAT -> {
                val tilePaint = TextPaint(primaryPaint).apply {
                    textSize = min(primaryPaint.textSize, 16f * scaleFactor)
                }
                val cols = 2
                val rows = 3
                val cellW = pageWidth / cols
                val cellH = pageHeight / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val cx = cellW * (c + 0.5f)
                        val cy = cellH * (r + 0.5f)
                        canvas.save()
                        canvas.translate(cx, cy)
                        canvas.rotate(config.rotationDegrees)
                        canvas.drawText(primary, 0f, 0f, tilePaint)
                        canvas.restore()
                    }
                }
            }
        }
    }

    private fun ellipsizeText(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, max(1, end)) + ellipsis
    }

    /**
     * Renders a specific 0-based page from a generated PDF file into a Bitmap using Android's native PdfRenderer.
     */
    suspend fun renderPdfPagePreview(
        pdfFile: File,
        pageIndex: Int,
        scale: Float = 2f
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        renderPdfPagePreviewSync(pdfFile, pageIndex, scale)
    }

    fun renderPdfPagePreviewSync(
        pdfFile: File,
        pageIndex: Int,
        scale: Float = 2f
    ): Result<Bitmap> {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("PDF ফাইলটি খুঁজে পাওয়া যায়নি।"))
        }
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        return try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (renderer.pageCount <= 0) {
                return Result.failure(IllegalStateException("PDF ফাইলে কোনো পৃষ্ঠা নেই।"))
            }
            val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
            page = renderer.openPage(safeIndex)
            val widthPx = (page.width * scale).roundToInt().coerceAtLeast(100)
            val heightPx = (page.height * scale).roundToInt().coerceAtLeast(140)
            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            Result.success(bitmap)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                page?.close()
            } catch (_: Exception) {
            }
            try {
                renderer?.close()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Saves the generated PDF file to the user's device Downloads / SahityerIccheghuri directory.
     */
    suspend fun savePdfToDownloads(
        pdfFile: File,
        bookTitle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return@withContext Result.failure(IllegalArgumentException("সংরক্ষণের জন্য বৈধ PDF ফাইল পাওয়া যায়নি।"))
        }
        val cleanSlug = bookTitle
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .ifBlank { "Sahityer_Iccheghuri_Book" }
            .take(45)
        val fileName = "${cleanSlug}_${System.currentTimeMillis()}.pdf"

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SahityerIccheghuri")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("ডিভাইসের Downloads ফোল্ডারে ফাইল তৈরি করা যায়নি।"))

                resolver.openOutputStream(uri)?.use { out ->
                    pdfFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("PDF ফাইল লেখার স্ট্রিম খোলা যায়নি।"))

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Downloads/SahityerIccheghuri/$fileName")
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                    ?: File(context.filesDir, "saved_ebooks")
                val targetDir = File(baseDir, "SahityerIccheghuri").apply { mkdirs() }
                val destFile = File(targetDir, fileName)
                pdfFile.copyTo(destFile, overwrite = true)
                Result.success(destFile.absolutePath)
            }
        } catch (e: Exception) {
            // Safe fallback to internal saved_ebooks directory
            try {
                val internalDir = File(context.filesDir, "saved_ebooks").apply { mkdirs() }
                val fallbackFile = File(internalDir, fileName)
                pdfFile.copyTo(fallbackFile, overwrite = true)
                Result.success(fallbackFile.absolutePath)
            } catch (inner: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Creates a FileProvider-backed ACTION_SEND Share Sheet Intent for the generated PDF.
     */
    fun createSharePdfIntent(
        pdfFile: File,
        bookTitle: String,
        authorName: String
    ): Result<Intent> {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("শেয়ার করার জন্য PDF ফাইলটি পাওয়া যায়নি।"))
        }
        return try {
            val sharedDir = File(context.cacheDir, "shared_ebooks").apply { mkdirs() }
            val targetFile = if (pdfFile.parentFile?.canonicalPath == sharedDir.canonicalPath) {
                pdfFile
            } else {
                val copied = File(sharedDir, pdfFile.name)
                pdfFile.copyTo(copied, overwrite = true)
                copied
            }

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, targetFile)
            val shareText = "📚 বই: $bookTitle\n✍️ লেখক: $authorName\n✨ ‘সাহিত্যের ইচ্ছেঘুড়ি’ অ্যাপে তৈরি ইবুক (PDF)।"

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, bookTitle)
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri(bookTitle, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "PDF বইটি শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Result.success(chooser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
