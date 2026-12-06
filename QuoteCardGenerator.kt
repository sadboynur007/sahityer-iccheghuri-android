package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.HighlightItem
import java.io.File
import java.io.FileOutputStream

/**
 * সম্পূর্ণ Offline-First Premium Literary Quote Card Generator.
 * Uses Android SDK Bitmap, Canvas, Paint, Typeface, StaticLayout, Bitmap Compression,
 * FileProvider, and Intent.ACTION_SEND.
 *
 * Mandatory Author Attribution Rule:
 * - Always displays the Original Author's Name (`originalAuthorName` / `authorName`) and Literature Title (`storyTitle`).
 * - Never substitutes the reader's name as the author of another writer's work.
 * - Strictly adheres to the Official Nine-Color Palette on Pure White (#FFFFFF) cards.
 */
object QuoteCardGenerator {

    // Official Nine-Color Palette HEX Constants (Verified from Color.kt)
    private const val COLOR_PURE_WHITE = 0xFFFFFFFF.toInt() // #FFFFFF
    private const val COLOR_BLACK = 0xFF171717.toInt()      // #171717
    private const val COLOR_PURPLE = 0xFF7136B5.toInt()     // #7136B5
    private const val COLOR_SKY_BLUE = 0xFF168BCB.toInt()   // #168BCB
    private const val COLOR_YELLOW = 0xFFD49A00.toInt()     // #D49A00
    private const val COLOR_GREEN = 0xFF219653.toInt()      // #219653
    private const val COLOR_GOLDEN = 0xFFC18A16.toInt()     // #C18A16
    private const val COLOR_PINK = 0xFFE83E91.toInt()       // #E83E91
    private const val COLOR_RED = 0xFFD93636.toInt()        // #D93636
    private const val COLOR_SECONDARY_GREY = 0xFF4B5563.toInt()
    private const val COLOR_BORDER_LIGHT = 0xFFE5E7EB.toInt()

    const val CARD_WIDTH = 1080
    const val CARD_HEIGHT = 1350

    /**
     * কোট কার্ডে প্রদর্শনের জন্য মূল লেখকের নাম এবং সাহিত্যের শিরোনামের ফরম্যাটকৃত অ্যাট্রিবিউশন তৈরি করে।
     */
    @JvmStatic
    fun formatOriginalAuthorAttribution(authorName: String): String {
        val clean = authorName.trim()
        return if (clean.isNotEmpty()) clean else "সাহিত্যের ইচ্ছেঘুড়ি সংকলন"
    }

    /**
     * নির্বাচিত সাহিত্যাংশ, শিরোনাম ও মূল লেখকের নাম দিয়ে উচ্চমানের কোট কার্ড Bitmap তৈরি করে।
     */
    @JvmStatic
    @JvmOverloads
    fun generateQuoteCardBitmap(
        context: Context,
        quoteText: String,
        storyTitle: String,
        authorName: String = "",
        category: String = "কবিতা",
        highlightColorHex: String = "#FFF59D",
        dateBengali: String = ""
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // ১. Pure White Background (#FFFFFF)
        canvas.drawColor(COLOR_PURE_WHITE)

        // ক্যাটাগরি অনুযায়ী Nine-Color Accent নির্বাচন
        val accentColor = when {
            category.contains("কবিতা") -> COLOR_PINK
            category.contains("গল্প") -> COLOR_SKY_BLUE
            category.contains("উপন্যাস") -> COLOR_PURPLE
            else -> COLOR_GOLDEN
        }

        val bengaliRegular = loadBengaliTypeface(context, isBold = false)
        val bengaliBold = loadBengaliTypeface(context, isBold = true)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // ২. বাইরের প্রিমিয়াম ফ্রেম ও কোণার অলঙ্করণ (Nine-Color Border System)
        val outerRect = RectF(36f, 36f, CARD_WIDTH - 36f, CARD_HEIGHT - 36f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = COLOR_BORDER_LIGHT
        canvas.drawRoundRect(outerRect, 36f, 36f, paint)

        val innerRect = RectF(54f, 54f, CARD_WIDTH - 54f, CARD_HEIGHT - 54f)
        paint.strokeWidth = 6f
        paint.color = accentColor
        canvas.drawRoundRect(innerRect, 28f, 28f, paint)

        // উপরের অ্যাকসেন্ট রিবন বার
        val topBarRect = RectF(54f, 54f, CARD_WIDTH - 54f, 72f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                54f, 54f, CARD_WIDTH - 54f, 54f,
                intArrayOf(COLOR_PURPLE, accentColor, COLOR_GOLDEN),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(topBarRect, 12f, 12f, barPaint)

        // ৩. উপরের ব্র্যান্ড ব্যাজ: “সাহিত্যের ইচ্ছেঘুড়ি • উদ্ধৃতি কার্ড”
        val headerY = 142f
        val logoDrawable = runCatching {
            ContextCompat.getDrawable(context, R.drawable.ic_app_logo)
        }.getOrNull()
        if (logoDrawable != null) {
            val logoSize = 68
            val left = 96
            val top = (headerY - 46f).toInt()
            logoDrawable.setBounds(left, top, left + logoSize, top + logoSize)
            logoDrawable.draw(canvas)
        }

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLACK
            textSize = 36f
            typeface = bengaliBold
        }
        canvas.drawText("সাহিত্যের ইচ্ছেঘুড়ি", 180f, headerY - 4f, headerTitlePaint)

        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_RED
            textSize = 24f
            typeface = bengaliRegular
        }
        val catLabel = category.ifBlank { "সাহিত্য" }
        canvas.drawText("প্রিয় সাহিত্যাংশ • $catLabel", 180f, headerY + 30f, headerSubPaint)

        // বিভাজক রেখা
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = COLOR_BORDER_LIGHT
        canvas.drawLine(96f, 204f, CARD_WIDTH - 96f, 204f, paint)

        // ৪. বড় অলঙ্কারিক উদ্ধৃতি চিহ্ন (Decorative Opening Quote Mark)
        val quoteMarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 45
            textSize = 150f
            typeface = bengaliBold
        }
        canvas.drawText("“", 92f, 340f, quoteMarkPaint)

        // ৫. হাইলাইট রঙের সূক্ষ্ম অ্যাকসেন্ট স্ট্রিপ ও মূল সাহিত্যাংশ (Bengali Complex Script Safe Layout)
        val cleanQuote = quoteText.trim().let {
            if (it.length > 520) it.take(515).trimEnd() + "…" else it
        }
        val dynamicFontSize = when {
            cleanQuote.length <= 100 -> 48f
            cleanQuote.length <= 220 -> 42f
            cleanQuote.length <= 360 -> 36f
            else -> 32f
        }

        val quoteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = COLOR_BLACK
            textSize = dynamicFontSize
            typeface = bengaliBold
        }

        val textBoxWidth = CARD_WIDTH - 240
        val staticLayout = createStaticLayout(cleanQuote, quoteTextPaint, textBoxWidth)
        val textHeight = staticLayout.height.toFloat()
        val availableCenterAreaTop = 270f
        val availableCenterAreaBottom = 980f
        val boxCenterY = (availableCenterAreaTop + availableCenterAreaBottom) / 2f
        val textStartY = (boxCenterY - textHeight / 2f).coerceAtLeast(availableCenterAreaTop)

        // হাইলাইট রঙের কোমল ব্যাকগ্রাউন্ড পিল (Highlight Color Strip)
        val parsedHighlightColor = runCatching {
            Color.parseColor(highlightColorHex)
        }.getOrDefault(0xFFFFF59D.toInt())

        val highlightCardRect = RectF(
            96f,
            (textStartY - 32f).coerceAtLeast(240f),
            CARD_WIDTH - 96f,
            (textStartY + textHeight + 36f).coerceAtMost(1010f)
        )
        val highlightFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = parsedHighlightColor
            alpha = 65
        }
        canvas.drawRoundRect(highlightCardRect, 24f, 24f, highlightFillPaint)

        // বাম পাশে হাইলাইট রঙের স্পষ্ট নির্দেশক বার
        val sideStripRect = RectF(
            96f,
            highlightCardRect.top,
            112f,
            highlightCardRect.bottom
        )
        val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = accentColor
        }
        canvas.drawRoundRect(sideStripRect, 12f, 12f, stripPaint)

        canvas.save()
        canvas.translate(132f, textStartY)
        staticLayout.draw(canvas)
        canvas.restore()

        // ৬. গল্প বা কবিতার শিরোনাম ও মূল লেখকের নাম (Original Author Attribution)
        val metaTopY = 1055f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = COLOR_GOLDEN
        canvas.drawLine(132f, metaTopY - 30f, 320f, metaTopY - 30f, paint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PURPLE
            textSize = 36f
            typeface = bengaliBold
        }
        val cleanTitle = storyTitle.trim().ifBlank { "সাহিত্যকর্ম" }.let {
            if (it.length > 42) it.take(40) + "…" else it
        }
        canvas.drawText("📖 $cleanTitle", 132f, metaTopY + 14f, titlePaint)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLACK
            textSize = 30f
            typeface = bengaliRegular
        }
        val cleanAuthor = formatOriginalAuthorAttribution(authorName)
        canvas.drawText("✍️ মূল লেখক: $cleanAuthor", 132f, metaTopY + 62f, authorPaint)

        if (dateBengali.isNotBlank()) {
            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_SECONDARY_GREY
                textSize = 24f
                typeface = bengaliRegular
            }
            canvas.drawText("সংগ্রহের তারিখ: $dateBengali", 132f, metaTopY + 104f, datePaint)
        }

        // ৭. নিচের অফিসিয়াল ওয়াটারমার্ক ফুটার: “সাহিত্যের ইচ্ছেঘুড়ি”
        val footerRect = RectF(54f, CARD_HEIGHT - 134f, CARD_WIDTH - 54f, CARD_HEIGHT - 54f)
        val footerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_PURE_WHITE
        }
        canvas.drawRoundRect(footerRect, 24f, 24f, footerBgPaint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = COLOR_BORDER_LIGHT
        canvas.drawLine(96f, CARD_HEIGHT - 134f, CARD_WIDTH - 96f, CARD_HEIGHT - 134f, paint)

        val watermarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_GREEN
            textSize = 28f
            typeface = bengaliBold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "🪁 সাহিত্যের ইচ্ছেঘুড়ি — বইয়ে বইয়ে খুঁজে ফিরি আপনাকে...",
            CARD_WIDTH / 2f,
            CARD_HEIGHT - 82f,
            watermarkPaint
        )

        return bitmap
    }

    /**
     * HighlightItem থেকে সরাসরি কোট কার্ড Bitmap তৈরি করে (সর্বদা Original Author Name সহ)।
     */
    @JvmStatic
    fun generateQuoteCardBitmap(context: Context, item: HighlightItem): Bitmap {
        return generateQuoteCardBitmap(
            context = context,
            quoteText = item.highlightedText,
            storyTitle = item.storyTitle,
            authorName = item.originalAuthorName.ifBlank { item.authorName },
            category = item.category,
            highlightColorHex = item.colorHex,
            dateBengali = item.dateBengali
        )
    }

    /**
     * কোট কার্ডের শেয়ার ক্যাপশন তৈরি করে (মূল লেখকের নাম, সাহিত্যের শিরোনাম ও ওয়াটারমার্কসহ)।
     */
    @JvmStatic
    fun buildShareCaption(
        quoteText: String,
        storyTitle: String,
        authorName: String
    ): String {
        val cleanTitle = storyTitle.trim().ifBlank { "সাহিত্যকর্ম" }
        val cleanAuthor = formatOriginalAuthorAttribution(authorName)
        return buildString {
            append("“").append(quoteText.trim()).append("”\n")
            append("— ").append(cleanTitle)
            append(" (মূল লেখক: ").append(cleanAuthor).append(")")
            append("\n🪁 সাহিত্যের ইচ্ছেঘুড়ি")
        }
    }

    /**
     * কোট কার্ডটি ক্যাশ ডিরেক্টরিতে PNG হিসেবে সংরক্ষণ করে FileProvider Content URI রিটার্ন করে।
     */
    @JvmStatic
    fun saveQuoteCardToCacheUri(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val quotesDir = File(context.cacheDir, "shared_posters")
            if (!quotesDir.exists()) {
                quotesDir.mkdirs()
            }
            val file = File(quotesDir, "iccheghuri_quote_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * কোট কার্ড তৈরি করে সরাসরি Android Share Sheet (Intent.ACTION_SEND) ওপেন করে।
     */
    @JvmStatic
    @JvmOverloads
    fun shareQuoteCard(
        context: Context,
        quoteText: String,
        storyTitle: String,
        authorName: String = "",
        category: String = "কবিতা",
        highlightColorHex: String = "#FFF59D",
        dateBengali: String = "",
        storyId: String = "",
        originalAuthorId: String = "",
        originalContentReference: String = ""
    ): Boolean {
        return try {
            val bmp = generateQuoteCardBitmap(
                context = context,
                quoteText = quoteText,
                storyTitle = storyTitle,
                authorName = authorName,
                category = category,
                highlightColorHex = highlightColorHex,
                dateBengali = dateBengali
            )
            val uri = saveQuoteCardToCacheUri(context, bmp)
            val refId = "quote_card_${System.currentTimeMillis()}"
            runCatching {
                HighlightManager.getInstance(context).recordQuoteCardCreated(
                    storyId = storyId,
                    storyTitle = storyTitle,
                    category = category,
                    quoteText = quoteText,
                    authorName = authorName,
                    colorHex = highlightColorHex,
                    originalAuthorId = originalAuthorId,
                    originalContentReference = originalContentReference,
                    quoteCardRef = uri?.toString() ?: refId
                )
            }
            if (uri == null) return false
            val shareCaption = buildShareCaption(
                quoteText = quoteText,
                storyTitle = storyTitle,
                authorName = authorName
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareCaption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "কোট কার্ড শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun loadBengaliTypeface(context: Context, isBold: Boolean): Typeface {
        return try {
            val fontRes = if (isBold) R.font.hind_siliguri_bold else R.font.noto_serif_bengali
            ResourcesCompat.getFont(context, fontRes)
                ?: Typeface.create(Typeface.SERIF, if (isBold) Typeface.BOLD else Typeface.NORMAL)
        } catch (_: Exception) {
            Typeface.create(Typeface.SERIF, if (isBold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    @Suppress("DEPRECATION")
    private fun createStaticLayout(text: String, textPaint: TextPaint, width: Int): StaticLayout {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.25f)
                .setIncludePad(true)
                .build()
        } else {
            StaticLayout(
                text,
                textPaint,
                width,
                Layout.Alignment.ALIGN_NORMAL,
                1.25f,
                10f,
                true
            )
        }
    }
}
