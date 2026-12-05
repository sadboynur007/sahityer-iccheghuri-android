package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

data class CompressedBannerImage(
    val base64String: String,
    val jpegBytes: ByteArray,
    val byteSize: Int,
    val base64Length: Int,
    val width: Int,
    val height: Int,
    val qualityUsed: Int,
    val iterationsUsed: Int
)

object BannerImageCompressionUtil {

    const val TARGET_MAX_BYTES = 110 * 1024 // ~110 KB binary (~147 KB Base64) for crisp 16:9 banner quality
    const val MAX_ALLOWED_BINARY_BYTES = 210 * 1024 // 210 KB max binary (~280 KB Base64, well under Firestore 1 MiB limit)
    const val MAX_ALLOWED_BASE64_LENGTH = 350_000 // 350 KB chars max
    const val INITIAL_MAX_WIDTH = 1080
    const val INITIAL_MAX_HEIGHT = 608
    const val MIN_WIDTH = 480
    const val DEFAULT_MAX_ITERATIONS = 10

    fun encodeToPureBase64(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeBannerBase64ToBitmap(base64String: String?): Bitmap? {
        return ProfileImageBase64Util.decodeBase64ToBitmap(base64String)
    }

    fun compressBannerFromUri(
        context: Context,
        imageUri: Uri,
        targetMaxBytes: Int = TARGET_MAX_BYTES,
        maxIterations: Int = DEFAULT_MAX_ITERATIONS
    ): Result<CompressedBannerImage> {
        return try {
            val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return Result.failure(Exception("নির্বাচিত ব্যানার ছবিটি ডিভাইস থেকে পড়া সম্ভব হয়নি।"))

            if (rawBytes.isEmpty()) {
                return Result.failure(Exception("নির্বাচিত ছবির ফাইলটি খালি বা অবৈধ।"))
            }

            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return Result.failure(Exception("ছবির ফরম্যাট সমর্থিত নয়। অনুগ্রহ করে একটি বৈধ ছবি নির্বাচন করুন।"))

            compressBannerBitmap(
                originalBitmap = bitmap,
                targetMaxBytes = targetMaxBytes,
                maxIterations = maxIterations
            )
        } catch (e: SecurityException) {
            Result.failure(Exception("গ্যালারি অ্যাক্সেসের অনুমতি পাওয়া যায়নি।"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "ব্যানার ছবি প্রসেস করতে সমস্যা হয়েছে।"))
        }
    }

    fun compressBannerBitmap(
        originalBitmap: Bitmap,
        targetMaxBytes: Int = TARGET_MAX_BYTES,
        maxIterations: Int = DEFAULT_MAX_ITERATIONS
    ): Result<CompressedBannerImage> {
        return try {
            if (originalBitmap.width <= 0 || originalBitmap.height <= 0) {
                return Result.failure(Exception("অবৈধ ছবির আকার।"))
            }

            val safeMaxIterations = maxIterations.coerceIn(1, 12)
            var currentBitmap = resizeBannerBitmap(originalBitmap, INITIAL_MAX_WIDTH, INITIAL_MAX_HEIGHT)

            var quality = 84
            val minQuality = 28
            var iteration = 0
            var bestBytes = compressToJpeg(currentBitmap, quality)
            var finalQuality = quality

            while (bestBytes.size > targetMaxBytes && iteration < safeMaxIterations) {
                iteration++
                if (quality > 48) {
                    quality = (quality - 12).coerceAtLeast(minQuality)
                } else {
                    if (currentBitmap.width > MIN_WIDTH) {
                        val nextW = (currentBitmap.width * 0.82f).roundToInt().coerceAtLeast(MIN_WIDTH)
                        val nextH = (currentBitmap.height * 0.82f).roundToInt().coerceAtLeast(270)
                        val resized = resizeBannerBitmap(currentBitmap, nextW, nextH)
                        if (resized !== currentBitmap && currentBitmap !== originalBitmap) {
                            currentBitmap.recycle()
                        }
                        currentBitmap = resized
                    }
                    quality = (quality - 8).coerceAtLeast(minQuality)
                }

                val candidate = compressToJpeg(currentBitmap, quality)
                if (candidate.isNotEmpty() && candidate.size < bestBytes.size) {
                    bestBytes = candidate
                    finalQuality = quality
                }

                if (quality <= minQuality && currentBitmap.width <= MIN_WIDTH) {
                    break
                }
            }

            val finalW = currentBitmap.width
            val finalH = currentBitmap.height
            if (currentBitmap !== originalBitmap) {
                currentBitmap.recycle()
            }

            if (bestBytes.isEmpty()) {
                return Result.failure(Exception("ব্যানার ছবি কম্প্রেস করা সম্ভব হয়নি।"))
            }

            if (bestBytes.size > MAX_ALLOWED_BINARY_BYTES) {
                return Result.failure(
                    Exception("ব্যানার ছবির আকার অনুমোদিত সীমার চেয়ে বড় (${bestBytes.size / 1024} KB)। তুলনামূলক ছোট ছবি নির্বাচন করুন।")
                )
            }

            val base64Str = encodeToPureBase64(bestBytes)
            if (base64Str.isBlank() || base64Str.length > MAX_ALLOWED_BASE64_LENGTH) {
                return Result.failure(Exception("ব্যানার ছবির Base64 ডেটা অনুমোদিত সীমার চেয়ে বড়।"))
            }

            Result.success(
                CompressedBannerImage(
                    base64String = base64Str,
                    jpegBytes = bestBytes,
                    byteSize = bestBytes.size,
                    base64Length = base64Str.length,
                    width = finalW,
                    height = finalH,
                    qualityUsed = finalQuality,
                    iterationsUsed = iteration
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("ব্যানার ছবি কম্প্রেস করতে ত্রুটি: ${e.message}"))
        }
    }

    fun resizeBannerBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxWidth && h <= maxHeight) return bitmap
        val ratio = minOf(maxWidth.toFloat() / w.toFloat(), maxHeight.toFloat() / h.toFloat())
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun compressToJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(15, 100), baos)
        return baos.toByteArray()
    }
}
