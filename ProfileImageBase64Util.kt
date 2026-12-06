package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

data class CompressedProfileImage(
    val base64String: String,
    val jpegBytes: ByteArray,
    val byteSize: Int,
    val base64Length: Int,
    val width: Int,
    val height: Int,
    val qualityUsed: Int,
    val iterationsUsed: Int,
    val isWithinTarget40Kb: Boolean
)

object ProfileImageBase64Util {

    const val TARGET_MIN_BYTES = 30 * 1024 // 30 KB
    const val TARGET_MAX_BYTES = 40 * 1024 // 40 KB
    const val MAX_ALLOWED_BINARY_BYTES = 180 * 1024 // 180 KB binary (~240 KB Base64, safely under 1 MiB Firestore doc limit)
    const val MAX_ALLOWED_BASE64_LENGTH = 300_000 // ~300 KB characters max in Firestore document
    const val DEFAULT_MAX_ITERATIONS = 10
    const val INITIAL_MAX_DIMENSION = 480
    const val MIN_DIMENSION = 160

    /**
     * Encodes raw JPEG bytes into a pure Base64 string without any "data:image/jpeg;base64," prefix.
     */
    fun encodeImageToBase64(imageBytes: ByteArray): String {
        if (imageBytes.isEmpty()) return ""
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
    }

    private val BASE64_REGEX = Regex("^[A-Za-z0-9+/=\\-_\\r\\n]+$")

    /**
     * Checks whether a byte array starts with a recognized image magic header (JPEG, PNG, WEBP, GIF, BMP).
     */
    fun hasValidImageHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        // JPEG: FF D8 FF
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return true
        // PNG: 89 50 4E 47
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return true
        // WEBP / RIFF: 52 49 46 46
        if (b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46) return true
        // GIF: 47 49 46 38
        if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) return true
        // BMP: 42 4D
        if (b0 == 0x42 && b1 == 0x4D) return true
        return false
    }

    /**
     * Strips any optional "data:image/...;base64," prefix and decodes a Base64 string to bytes.
     * Returns null safely if the string is blank or not valid Base64.
     */
    fun decodeBase64Image(base64String: String?): ByteArray? {
        if (base64String.isNullOrBlank()) return null
        return try {
            val cleaned = stripDataUriPrefix(base64String).trim()
            if (cleaned.isEmpty() || cleaned.length > MAX_ALLOWED_BASE64_LENGTH + 50_000) {
                return null
            }
            if (!BASE64_REGEX.matches(cleaned)) {
                return null
            }
            val decoded = Base64.decode(cleaned, Base64.DEFAULT)
            if (decoded == null || decoded.isEmpty()) null else decoded
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decodes a Base64 profile image string into an Android Bitmap safely.
     * Returns null if the Base64 data is invalid or cannot be decoded as an image.
     */
    fun decodeBase64ToBitmap(base64String: String?): Bitmap? {
        val bytes = decodeBase64Image(base64String) ?: return null
        if (!hasValidImageHeader(bytes)) return null
        return try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Removes any "data:image/...;base64," prefix if present so only pure Base64 is stored.
     */
    fun stripDataUriPrefix(input: String): String {
        val trimmed = input.trim()
        val commaIndex = trimmed.indexOf(',')
        return if (trimmed.startsWith("data:image", ignoreCase = true) && commaIndex != -1) {
            trimmed.substring(commaIndex + 1).trim()
        } else {
            trimmed
        }
    }

    /**
     * Validates that a Base64 string is non-empty, has no data URI prefix, is within safe Firestore
     * document size limits, and decodes to a valid non-empty byte array.
     */
    fun isValidProfileImageBase64(base64String: String?): Boolean {
        if (base64String.isNullOrBlank()) return false
        val trimmed = base64String.trim()
        if (trimmed.startsWith("data:image", ignoreCase = true)) return false
        if (trimmed.length > MAX_ALLOWED_BASE64_LENGTH) return false
        val decoded = decodeBase64Image(trimmed) ?: return false
        return decoded.isNotEmpty() && decoded.size <= MAX_ALLOWED_BINARY_BYTES
    }

    /**
     * Reads an image from a gallery Uri, resizes it preserving aspect ratio, compresses it to JPEG
     * targeting 30–40 KB, and converts it to a pure Base64 string.
     */
    fun compressAndEncodeFromUri(
        context: Context,
        imageUri: Uri,
        targetMaxBytes: Int = TARGET_MAX_BYTES,
        maxIterations: Int = DEFAULT_MAX_ITERATIONS
    ): Result<CompressedProfileImage> {
        return try {
            val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return Result.failure(Exception("নির্বাচিত ছবিটি ডিভাইস থেকে পড়া সম্ভব হয়নি।"))

            if (rawBytes.isEmpty()) {
                return Result.failure(Exception("নির্বাচিত ছবির ফাইলটি খালি বা অবৈধ।"))
            }

            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return Result.failure(Exception("ছবির ফরম্যাট সমর্থিত নয়। অনুগ্রহ করে একটি বৈধ ছবি নির্বাচন করুন।"))

            compressAndEncodeBitmap(
                originalBitmap = bitmap,
                targetMaxBytes = targetMaxBytes,
                maxIterations = maxIterations
            )
        } catch (e: SecurityException) {
            Result.failure(Exception("ছবি নির্বাচনের অনুমতি পাওয়া যায়নি। অনুগ্রহ করে গ্যালারি অ্যাক্সেসের অনুমতি দিন।"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "ছবি প্রসেস করতে সমস্যা হয়েছে। অন্য একটি ছবি চেষ্টা করুন।"))
        }
    }

    /**
     * Resizes a Bitmap preserving aspect ratio and iteratively compresses it to JPEG targeting
     * 30–40 KB with a strict maximum iteration bound (never runs an infinite loop).
     */
    fun compressAndEncodeBitmap(
        originalBitmap: Bitmap,
        targetMaxBytes: Int = TARGET_MAX_BYTES,
        maxIterations: Int = DEFAULT_MAX_ITERATIONS
    ): Result<CompressedProfileImage> {
        return try {
            if (originalBitmap.width <= 0 || originalBitmap.height <= 0) {
                return Result.failure(Exception("অবৈধ ছবির আকার।"))
            }

            val safeMaxIterations = maxIterations.coerceIn(1, 15)
            var currentBitmap = resizePreservingAspectRatio(originalBitmap, INITIAL_MAX_DIMENSION)

            var quality = 85
            val minQuality = 24
            var iteration = 0
            var bestBytes = compressToJpegBytes(currentBitmap, quality)
            var previousSize = bestBytes.size
            var finalQuality = quality

            while (bestBytes.size > targetMaxBytes && iteration < safeMaxIterations) {
                iteration++

                if (quality > 45) {
                    quality = (quality - 12).coerceAtLeast(minQuality)
                } else {
                    // Also step down dimensions preserving aspect ratio when image is complex
                    val maxDim = maxOf(currentBitmap.width, currentBitmap.height)
                    if (maxDim > MIN_DIMENSION) {
                        val nextMaxDim = (maxDim * 0.82f).roundToInt().coerceAtLeast(MIN_DIMENSION)
                        val resized = resizePreservingAspectRatio(currentBitmap, nextMaxDim)
                        if (resized !== currentBitmap && currentBitmap !== originalBitmap) {
                            currentBitmap.recycle()
                        }
                        currentBitmap = resized
                    }
                    quality = (quality - 8).coerceAtLeast(minQuality)
                }

                val candidateBytes = compressToJpegBytes(currentBitmap, quality)

                // Verify whether size is decreasing; if no reduction and already at minimum dimension & quality, break safely
                if (candidateBytes.isNotEmpty() && candidateBytes.size < bestBytes.size) {
                    bestBytes = candidateBytes
                    finalQuality = quality
                }

                val currentMaxDim = maxOf(currentBitmap.width, currentBitmap.height)
                if (candidateBytes.size >= previousSize && quality <= minQuality && currentMaxDim <= MIN_DIMENSION) {
                    break
                }
                previousSize = candidateBytes.size
            }

            val finalWidth = currentBitmap.width
            val finalHeight = currentBitmap.height
            if (currentBitmap !== originalBitmap) {
                currentBitmap.recycle()
            }

            if (bestBytes.isEmpty()) {
                return Result.failure(Exception("ছবি কম্প্রেস করা সম্ভব হয়নি।"))
            }

            if (bestBytes.size > MAX_ALLOWED_BINARY_BYTES) {
                return Result.failure(
                    Exception("ছবিটির আকার অনেক বেশি (${bestBytes.size / 1024} KB)। অনুগ্রহ করে তুলনামূলক ছোট বা সাধারণ ছবি নির্বাচন করুন।")
                )
            }

            val base64String = encodeImageToBase64(bestBytes)
            if (base64String.isBlank() || base64String.length > MAX_ALLOWED_BASE64_LENGTH) {
                return Result.failure(
                    Exception("ছবির Base64 ডেটা অনুমোদিত সীমার চেয়ে বড়। অনুগ্রহ করে অন্য একটি ছবি নির্বাচন করুন।")
                )
            }

            Result.success(
                CompressedProfileImage(
                    base64String = base64String,
                    jpegBytes = bestBytes,
                    byteSize = bestBytes.size,
                    base64Length = base64String.length,
                    width = finalWidth,
                    height = finalHeight,
                    qualityUsed = finalQuality,
                    iterationsUsed = iteration,
                    isWithinTarget40Kb = bestBytes.size <= targetMaxBytes
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("ছবি কম্প্রেস করতে ত্রুটি হয়েছে: ${e.message}"))
        }
    }

    /**
     * Resizes a Bitmap while strictly preserving its aspect ratio.
     */
    fun resizePreservingAspectRatio(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }
        val ratio = minOf(maxDimension.toFloat() / width.toFloat(), maxDimension.toFloat() / height.toFloat())
        val targetWidth = (width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun compressToJpegBytes(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 100), baos)
        return baos.toByteArray()
    }
}
