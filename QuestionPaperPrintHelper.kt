package com.example.service

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.PaperOrientation
import com.example.data.model.PaperPageSize
import com.example.data.model.QuestionPaperDocument
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Android Native Print Framework Integration (`PrintManager` + `PrintDocumentAdapter`)
 * for printing Question Papers and Answer Keys directly from the device.
 */
class QuestionPaperPrintHelper(
    private val context: Context,
    private val pdfGenerator: QuestionPaperPdfGenerator = QuestionPaperPdfGenerator(context)
) {

    fun printQuestionPaperOrAnswerKey(
        document: QuestionPaperDocument,
        includeAnswerKey: Boolean,
        onStatusMessage: (String) -> Unit = {}
    ): Boolean {
        return runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                onStatusMessage("প্রিন্ট সার্ভিস এই ডিভাইসে পাওয়া যায়নি।")
                return false
            }

            val generated = pdfGenerator.generatePdfDocumentFile(
                document = document,
                includeAnswerKey = includeAnswerKey
            )
            generated.renderedPages.forEach { bmp ->
                runCatching {
                    if (!bmp.isRecycled) {
                        bmp.recycle()
                    }
                }
            }

            val jobTitle = if (includeAnswerKey) {
                "${document.examInfo.examTitle.ifBlank { "প্রশ্নপত্র" }} - উত্তরমালা (Answer Key)"
            } else {
                "${document.examInfo.examTitle.ifBlank { "প্রশ্নপত্র" }} - প্রশ্নপত্র"
            }

            val baseMediaSize = when (document.pageDesign.pageSize) {
                PaperPageSize.A4 -> PrintAttributes.MediaSize.ISO_A4
                PaperPageSize.A5 -> PrintAttributes.MediaSize.ISO_A5
                PaperPageSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
            }
            val effectiveMediaSize = if (document.pageDesign.orientation == PaperOrientation.LANDSCAPE) {
                baseMediaSize.asLandscape()
            } else {
                baseMediaSize.asPortrait()
            }

            val printAttributes = PrintAttributes.Builder()
                .setMediaSize(effectiveMediaSize)
                .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val adapter = PreRenderedPdfPrintAdapter(
                jobName = jobTitle,
                pdfFile = generated.pdfFile,
                pageCount = generated.pageCount
            )

            printManager.print(jobTitle, adapter, printAttributes)
            onStatusMessage(
                if (includeAnswerKey) "উত্তরমালা প্রিন্ট প্রিভিউ প্রস্তুত করা হয়েছে।"
                else "প্রশ্নপত্র প্রিন্ট প্রিভিউ প্রস্তুত করা হয়েছে।"
            )
            true
        }.onFailure { err ->
            onStatusMessage("প্রিন্ট ডায়ালগ খুলতে সমস্যা হয়েছে: ${err.localizedMessage ?: "অজানা ত্রুটি"}")
        }.getOrDefault(false)
    }

    class PreRenderedPdfPrintAdapter(
        private val jobName: String,
        private val pdfFile: File,
        private val pageCount: Int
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
            val cleanFileName = if (jobName.endsWith(".pdf", true)) jobName else "$jobName.pdf"
            val info = PrintDocumentInfo.Builder(cleanFileName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount.coerceAtLeast(1))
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
                callback?.onWriteFailed("প্রিন্ট আউটপুট স্ট্রিম পাওয়া যায়নি।")
                return
            }
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } >= 0) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                return
                            }
                            output.write(buffer, 0, bytesRead)
                        }
                        output.flush()
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "প্রিন্ট ফাইল লিখতে ত্রুটি হয়েছে।")
            }
        }
    }
}
