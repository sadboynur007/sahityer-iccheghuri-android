package com.example.data.model

import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException

/**
 * Single Unified Category Data Model used across Firestore ('settings/categories_config'),
 * Repository, ViewModel, Home Screen, Category Details, Submit Screen, and Admin Dashboard.
 */
data class LiteratureCategoryItem(
    val id: String,
    val name: String,
    val iconImageUrl: String = "",
    val bannerImageUrl: String = "",
    val description: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val isPredefined: Boolean = false
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id.trim(),
        "name" to name.trim(),
        "iconImageUrl" to iconImageUrl.trim(),
        "bannerImageUrl" to bannerImageUrl.trim(),
        "description" to description.trim(),
        "displayOrder" to displayOrder,
        "isActive" to isActive,
        "isPredefined" to isPredefined
    )

    companion object {
        fun fromFirestoreMap(map: Map<*, *>): LiteratureCategoryItem? {
            val rawName = (map["name"] as? String ?: map["title"] as? String)?.trim().orEmpty()
            if (rawName.isBlank()) return null
            val rawId = (map["id"] as? String)?.trim()?.takeIf { it.isNotBlank() }
                ?: LiteratureCategories.generateCategoryId(rawName)
            val iconUrl = (map["iconImageUrl"] as? String ?: map["iconUrl"] as? String)?.trim().orEmpty()
            val bannerUrl = (map["bannerImageUrl"] as? String ?: map["bannerUrl"] as? String)?.trim().orEmpty()
            val desc = (map["description"] as? String ?: map["subtitle"] as? String)?.trim().orEmpty()
            val order = when (val o = map["displayOrder"] ?: map["order"]) {
                is Number -> o.toInt()
                is String -> o.toIntOrNull() ?: 999
                else -> 999
            }
            val active = when (val a = map["isActive"]) {
                is Boolean -> a
                is String -> a.equals("true", ignoreCase = true)
                else -> true
            }
            val predefined = (map["isPredefined"] as? Boolean)
                ?: LiteratureCategories.isPredefinedCategoryName(rawName)

            return LiteratureCategoryItem(
                id = rawId,
                name = rawName,
                iconImageUrl = if (ImageUrlValidator.isValidHttpsUrlSyntax(iconUrl)) iconUrl else "",
                bannerImageUrl = if (ImageUrlValidator.isValidHttpsUrlSyntax(bannerUrl)) bannerUrl else "",
                description = desc,
                displayOrder = order,
                isActive = active,
                isPredefined = predefined
            )
        }
    }
}

/**
 * Shared central literature category constants and dynamic merge utilities.
 * All original PREDEFINED_CATEGORIES (12) and SUBMISSION_CATEGORIES (16) are strictly preserved.
 */
object LiteratureCategories {
    const val ALL = "সকল"
    const val SETTINGS_COLLECTION = "settings"
    const val CATEGORIES_CONFIG_DOC = "categories_config"

    // Predefined categories for filtering and presentation (Strictly preserved 12 items)
    val PREDEFINED_CATEGORIES: List<String> = listOf(
        "সকল",
        "কবিতা",
        "ছড়া",
        "গল্প",
        "উপন্যাস",
        "ইবুক",
        "নাটক",
        "প্রবন্ধ",
        "রম্যরচনা",
        "অনুবাদ",
        "জীবনী",
        "অন্যান্য"
    )

    // Predefined categories for submission form (Strictly preserved 16 items)
    val SUBMISSION_CATEGORIES: List<String> = listOf(
        "কবিতা",
        "ছড়া",
        "গল্প",
        "উপন্যাস",
        "ইবুক",
        "নাটক",
        "প্রবন্ধ",
        "রম্যরচনা",
        "অনুবাদ",
        "জীবনী",
        "স্মৃতিকথা",
        "প্রেম",
        "সামাজিক",
        "ইসলামিক",
        "জীবনধর্মী",
        "অন্যান্য"
    )

    // Complete static base items preserving all predefined, submission, and home story categories
    val PREDEFINED_CATEGORY_ITEMS: List<LiteratureCategoryItem> = listOf(
        LiteratureCategoryItem(id = "cat_kobita", name = "কবিতা", description = "ছন্দ, আবেগ ও কাব্যের ভুবন", displayOrder = 1, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_uponyash", name = "উপন্যাস", description = "দীর্ঘ আখ্যান ও জীবনবোধের গল্প", displayOrder = 2, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_golpo", name = "গল্প", description = "ছোটগল্প ও কথাসাহিত্যের সম্ভার", displayOrder = 3, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_ebook", name = "ইবুক", description = "সম্পূর্ণ ডিজিটাল বই ও সংকলন", displayOrder = 4, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_probondho", name = "প্রবন্ধ", description = "মননশীল চিন্তা, বিশ্লেষণ ও প্রবন্ধ", displayOrder = 5, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_islamic", name = "ইসলামিক", description = "ইসলামিক সাহিত্য ও নৈতিক শিক্ষা", displayOrder = 6, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_jiboni", name = "জীবনী", description = "মণীষী ও বরেণ্য ব্যক্তিদের জীবনকথা", displayOrder = 7, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_onuprerona", name = "অনুপ্রেরণা", description = "আত্মউন্নয়ন ও ইতিবাচক প্রেরণার রচনা", displayOrder = 8, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_natok", name = "নাটক", description = "মঞ্চ ও সাহিত্যধর্মী নাট্যরচনা", displayOrder = 9, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_chora", name = "ছড়া", description = "ছন্দে ছন্দে আনন্দ ও শিশুতোষ ছড়া", displayOrder = 10, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_romyorochona", name = "রম্যরচনা", description = "নির্মল হাস্যরস ও ব্যঙ্গাত্মক সাহিত্য", displayOrder = 11, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_onubad", name = "অনুবাদ", description = "বিশ্বসাহিত্যের বাংলা রূপান্তর", displayOrder = 12, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_smritikotha", name = "স্মৃতিকথা", description = "ফেলে আসা দিনের স্মৃতি ও অভিজ্ঞতা", displayOrder = 13, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_prem", name = "প্রেম", description = "ভালোবাসা ও মানবিক সম্পর্কের সাহিত্য", displayOrder = 14, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_samajik", name = "সামাজিক", description = "সমাজ বাস্তবতা ও সমসাময়িক রচনা", displayOrder = 15, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_jibondhormi", name = "জীবনধর্মী", description = "যাপিত জীবনের বাস্তবধর্মী আখ্যান", displayOrder = 16, isActive = true, isPredefined = true),
        LiteratureCategoryItem(id = "cat_onyanyo", name = "অন্যান্য", description = "বিবিধ সাহিত্য ও সৃজনশীল রচনা", displayOrder = 17, isActive = true, isPredefined = true)
    )

    fun isPredefinedCategoryName(name: String): Boolean {
        val clean = name.trim()
        return PREDEFINED_CATEGORY_ITEMS.any { it.name == clean } ||
            PREDEFINED_CATEGORIES.contains(clean) ||
            SUBMISSION_CATEGORIES.contains(clean)
    }

    fun generateCategoryId(name: String): String {
        val clean = name.trim()
        val predefined = PREDEFINED_CATEGORY_ITEMS.firstOrNull { it.name == clean }
        if (predefined != null) return predefined.id
        return "cat_" + clean.hashCode().toUInt().toString(16)
    }

    /**
     * Merges static predefined categories with Firestore dynamic categories.
     * - Never drops any predefined static category.
     * - Prevents duplicate categories by matching normalized category `name` or `id`.
     * - Sorts by `displayOrder` ascending, then fallback predefined order.
     */
    fun mergeCategories(dynamicItems: List<LiteratureCategoryItem>): List<LiteratureCategoryItem> {
        if (dynamicItems.isEmpty()) return PREDEFINED_CATEGORY_ITEMS

        val resultByName = LinkedHashMap<String, LiteratureCategoryItem>()
        for (staticItem in PREDEFINED_CATEGORY_ITEMS) {
            resultByName[staticItem.name.trim()] = staticItem
        }

        for (dyn in dynamicItems) {
            val cleanName = dyn.name.trim()
            if (cleanName.isBlank() || cleanName == ALL) continue

            val matchedStatic = resultByName[cleanName]
                ?: resultByName.values.firstOrNull { it.id.equals(dyn.id.trim(), ignoreCase = true) }

            if (matchedStatic != null) {
                val keyName = matchedStatic.name.trim()
                resultByName[keyName] = matchedStatic.copy(
                    iconImageUrl = dyn.iconImageUrl.trim().takeIf { ImageUrlValidator.isValidHttpsUrlSyntax(it) } ?: matchedStatic.iconImageUrl,
                    bannerImageUrl = dyn.bannerImageUrl.trim().takeIf { ImageUrlValidator.isValidHttpsUrlSyntax(it) } ?: matchedStatic.bannerImageUrl,
                    description = dyn.description.trim().ifBlank { matchedStatic.description },
                    displayOrder = if (dyn.displayOrder > 0) dyn.displayOrder else matchedStatic.displayOrder,
                    isActive = dyn.isActive,
                    isPredefined = true
                )
            } else {
                resultByName[cleanName] = dyn.copy(
                    id = dyn.id.trim().ifBlank { generateCategoryId(cleanName) },
                    name = cleanName,
                    iconImageUrl = dyn.iconImageUrl.trim().takeIf { ImageUrlValidator.isValidHttpsUrlSyntax(it) }.orEmpty(),
                    bannerImageUrl = dyn.bannerImageUrl.trim().takeIf { ImageUrlValidator.isValidHttpsUrlSyntax(it) }.orEmpty(),
                    description = dyn.description.trim().ifBlank { "$cleanName বিভাগের নির্বাচিত সাহিত্যসম্ভার" },
                    displayOrder = if (dyn.displayOrder > 0) dyn.displayOrder else (resultByName.size + 1),
                    isPredefined = false
                )
            }
        }

        return resultByName.values.sortedWith(
            compareBy<LiteratureCategoryItem> { it.displayOrder }
                .thenBy { !it.isPredefined }
                .thenBy { it.name }
        )
    }

    fun getActiveCategories(mergedItems: List<LiteratureCategoryItem>): List<LiteratureCategoryItem> {
        val source = if (mergedItems.isEmpty()) PREDEFINED_CATEGORY_ITEMS else mergeCategories(mergedItems)
        return source.filter { it.isActive && it.name.isNotBlank() && it.name != ALL }
    }

    fun getActiveCategoryNamesForFilter(mergedItems: List<LiteratureCategoryItem>): List<String> {
        val activeNames = getActiveCategories(mergedItems).map { it.name }
        return (listOf(ALL) + activeNames).distinct()
    }

    fun getActiveCategoryNamesForSubmission(mergedItems: List<LiteratureCategoryItem>): List<String> {
        val activeNames = getActiveCategories(mergedItems).map { it.name }
        return (activeNames + SUBMISSION_CATEGORIES).distinct().filter { it != ALL }
    }

    /**
     * Safe fallback resolver so old/inactive/custom categories never crash or lose display metadata.
     */
    fun resolveCategoryItem(
        categoryNameOrId: String,
        mergedItems: List<LiteratureCategoryItem> = PREDEFINED_CATEGORY_ITEMS
    ): LiteratureCategoryItem {
        val clean = categoryNameOrId.trim().ifBlank { "অন্যান্য" }
        val pool = if (mergedItems.isEmpty()) PREDEFINED_CATEGORY_ITEMS else mergedItems
        return pool.firstOrNull { it.name.trim() == clean || it.id.trim().equals(clean, ignoreCase = true) }
            ?: PREDEFINED_CATEGORY_ITEMS.firstOrNull { it.name.trim() == clean }
            ?: LiteratureCategoryItem(
                id = generateCategoryId(clean),
                name = clean,
                description = "$clean বিভাগের সাহিত্য সংকলন",
                displayOrder = 999,
                isActive = true,
                isPredefined = false
            )
    }

    /**
     * Deterministic Backward-Compatible Mapping between 'bannerImageUrl' and 'coverPhotoUrl'.
     * Preserves legacy 'coverPhotoUrl' while prioritizing non-blank 'bannerImageUrl' when present.
     */
    fun resolveWritingPosterUrl(
        bannerImageUrl: String?,
        coverPhotoUrl: String?,
        localCoverPhotoUrl: String? = null
    ): String {
        val cleanBanner = bannerImageUrl?.trim().orEmpty()
        if (cleanBanner.isNotEmpty() && ImageUrlValidator.isValidHttpsUrlSyntax(cleanBanner)) {
            return cleanBanner
        }
        val cleanCover = coverPhotoUrl?.trim().orEmpty()
        if (cleanCover.isNotEmpty() && (ImageUrlValidator.isValidHttpsUrlSyntax(cleanCover) || cleanCover.startsWith("/"))) {
            return cleanCover
        }
        val cleanLocal = localCoverPhotoUrl?.trim().orEmpty()
        if (cleanLocal.isNotEmpty() && (ImageUrlValidator.isValidHttpsUrlSyntax(cleanLocal) || cleanLocal.startsWith("/"))) {
            return cleanLocal
        }
        return ""
    }
}

/**
 * Multi-layer HTTPS Direct Image URL Validator:
 * 1. Syntax, HTTPS protocol, and valid Host check (never relies solely on file extension).
 * 2. Remote probe using HTTP HEAD with automatic HTTP GET Range fallback (never rejects a valid URL just because HEAD fails).
 * 3. Content-Type inspection (rejecting text/html webpage responses) + Real Image Header/BitmapFactory decoding.
 */
object ImageUrlValidator {

    enum class ValidationErrorType {
        NONE,
        INVALID_HTTPS,
        INVALID_HOST,
        WEBPAGE_HTML_LINK,
        HTTP_ERROR,
        TIMEOUT_OR_NETWORK,
        BROKEN_IMAGE_DECODE
    }

    data class ValidationResult(
        val isValid: Boolean,
        val cleanUrl: String = "",
        val errorType: ValidationErrorType = ValidationErrorType.NONE,
        val errorMessageBn: String = "",
        val contentType: String = "",
        val width: Int = 0,
        val height: Int = 0
    )

    private val KNOWN_WEBPAGE_PATTERNS = listOf(
        "facebook.com/share",
        "facebook.com/photo",
        "facebook.com/permalink",
        "photos.app.goo.gl/",
        "instagram.com/p/",
        "pinterest.com/pin/"
    )

    fun isValidHttpsUrlSyntax(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        return validateSyntax(rawUrl, allowEmpty = false).isValid
    }

    fun validateSyntax(rawUrl: String, allowEmpty: Boolean = true): ValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return if (allowEmpty) {
                ValidationResult(isValid = true, cleanUrl = "")
            } else {
                ValidationResult(
                    isValid = false,
                    errorType = ValidationErrorType.INVALID_HTTPS,
                    errorMessageBn = "অনুগ্রহ করে একটি বৈধ HTTPS ছবির লিংক দিন।"
                )
            }
        }

        if (trimmed.length > 2000 || trimmed.contains(" ") || trimmed.contains("\n")) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.INVALID_HTTPS,
                errorMessageBn = "ইমেজ লিংকটি বৈধ নয় (ফাঁকা স্থান বা অতিরিক্ত দীর্ঘ URL অনুমোদিত নয়)।"
            )
        }

        val lower = trimmed.lowercase()
        if (lower.startsWith("data:") || lower.startsWith("file:") || lower.startsWith("content:") || lower.startsWith("javascript:") || lower.startsWith("http://")) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.INVALID_HTTPS,
                errorMessageBn = "নিরাপত্তার স্বার্থে শুধুমাত্র নিরাপদ https:// Direct Image URL গ্রহণযোগ্য (http:// বা লোকাল ফাইল অনুমোদিত নয়)।"
            )
        }

        if (!lower.startsWith("https://")) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.INVALID_HTTPS,
                errorMessageBn = "ইমেজ লিংক অবশ্যই https:// দিয়ে শুরু হতে হবে।"
            )
        }

        val uri = try {
            URI(trimmed)
        } catch (e: Exception) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.INVALID_HOST,
                errorMessageBn = "ইমেজ লিংকের গঠন (URL Syntax) সঠিক নয়।"
            )
        }

        val host = uri.host?.trim()?.lowercase().orEmpty()
        if (host.isBlank() || !host.contains(".") || host.startsWith(".") || host.endsWith(".")) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.INVALID_HOST,
                errorMessageBn = "বৈধ ডোমেইন বা হোস্ট নাম পাওয়া যায়নি।"
            )
        }

        // Detect Google Drive "/file/d/.../view" webpage wrapper link
        if (host.contains("drive.google.com") && lower.contains("/file/d/") && (lower.contains("/view") || lower.contains("/edit"))) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.WEBPAGE_HTML_LINK,
                errorMessageBn = "এটি Google Drive-এর ওয়েবপেজ লিংক। অনুগ্রহ করে সরাসরি ইমেজ লিংক (Direct Image URL যেমন Postimages / ImgBB / GitHub / CDN) ব্যবহার করুন।"
            )
        }

        if (KNOWN_WEBPAGE_PATTERNS.any { lower.contains(it) }) {
            return ValidationResult(
                isValid = false,
                errorType = ValidationErrorType.WEBPAGE_HTML_LINK,
                errorMessageBn = "এটি একটি সোশ্যাল মিডিয়া বা ওয়েবপেজ লিংক। অনুগ্রহ করে সরাসরি ছবির লিংক (Direct Image URL) দিন।"
            )
        }

        return ValidationResult(isValid = true, cleanUrl = trimmed)
    }

    /**
     * Inspects raw byte header for authentic JPEG, PNG, WEBP, or GIF signatures,
     * plus Android BitmapFactory bounds decoding when available.
     */
    fun isAuthenticImageBytes(bytes: ByteArray): Pair<Boolean, Pair<Int, Int>> {
        if (bytes.size < 12) return false to (0 to 0)

        // Check magic bytes for JPEG, PNG, WEBP, GIF
        val isJpeg = (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte())
        val isPng = (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte())
        val isGif = (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == '8'.code.toByte())
        val isWebp = (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte())

        // Detect if payload starts with HTML tags (`<!DOCTYPE html`, `<html`, `<head`, `<body`)
        val prefixAscii = String(bytes, 0, minOf(bytes.size, 256), Charsets.UTF_8).trimStart().lowercase()
        if (prefixAscii.startsWith("<!doctype html") || prefixAscii.startsWith("<html") || prefixAscii.startsWith("<head") || prefixAscii.startsWith("<script")) {
            return false to (0 to 0)
        }

        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(ByteArrayInputStream(bytes), null, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                return true to (opts.outWidth to opts.outHeight)
            }
        } catch (_: Throwable) {
            // In pure JVM unit tests or partial stream chunks where BitmapFactory is stubbed, rely on magic byte signature
        }

        if (isJpeg || isPng || isWebp || isGif) {
            return true to (1 to 1)
        }
        return false to (0 to 0)
    }

    /**
     * Performs remote verification of an HTTPS Image URL:
     * 1. Runs syntax validation first.
     * 2. Attempts HTTP HEAD request. If HEAD returns text/html, rejects as webpage.
     *    CRITICAL: If HEAD fails (403, 405, timeout, or missing Content-Type), NEVER rejects on HEAD failure —
     *    automatically falls back to HTTP GET Range request.
     * 3. Uses HTTP GET (first 64 KB) to check HTTP status, Content-Type, and decode real image header bytes.
     */
    suspend fun verifyRemoteImageUrl(
        rawUrl: String,
        timeoutMs: Int = 7000
    ): ValidationResult = withContext(Dispatchers.IO) {
        val syntaxResult = validateSyntax(rawUrl, allowEmpty = false)
        if (!syntaxResult.isValid) return@withContext syntaxResult

        val cleanUrl = syntaxResult.cleanUrl
        var headContentType = ""

        // Step 1: Non-blocking HEAD probe (never rejects valid URLs if server disallows HEAD)
        var headConn: HttpURLConnection? = null
        try {
            headConn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "SahityerIccheghuri-Android/1.2.41")
                setRequestProperty("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.9,*/*;q=0.5")
            }
            val headCode = headConn.responseCode
            val ct = headConn.contentType?.lowercase()?.trim().orEmpty()
            headContentType = ct
            if (headCode in 200..299 && ct.startsWith("text/html")) {
                return@withContext ValidationResult(
                    isValid = false,
                    cleanUrl = cleanUrl,
                    errorType = ValidationErrorType.WEBPAGE_HTML_LINK,
                    errorMessageBn = "এই লিংকটি একটি ওয়েবপেজ (HTML) নির্দেশ করছে, সরাসরি কোনো ছবি নয়।",
                    contentType = ct
                )
            }
        } catch (_: Exception) {
            // Ignore HEAD exception and proceed to GET fallback
        } finally {
            try { headConn?.disconnect() } catch (_: Exception) {}
        }

        // Step 2: GET Range Fallback + Real Image Decoder Verification
        var getConn: HttpURLConnection? = null
        try {
            getConn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "SahityerIccheghuri-Android/1.2.41")
                setRequestProperty("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.9,*/*;q=0.5")
                setRequestProperty("Range", "bytes=0-65535")
            }

            val code = getConn.responseCode
            val contentType = getConn.contentType?.lowercase()?.trim()?.ifBlank { headContentType }.orEmpty()

            if (code !in 200..299 && code != HttpURLConnection.HTTP_PARTIAL) {
                return@withContext ValidationResult(
                    isValid = false,
                    cleanUrl = cleanUrl,
                    errorType = ValidationErrorType.HTTP_ERROR,
                    errorMessageBn = "ছবির সার্ভার থেকে ত্রুটি পাওয়া গেছে (HTTP $code)। লিংকটি সঠিক ও উন্মুক্ত কি না যাচাই করুন।",
                    contentType = contentType
                )
            }

            if (contentType.startsWith("text/html") || contentType.startsWith("application/xhtml")) {
                return@withContext ValidationResult(
                    isValid = false,
                    cleanUrl = cleanUrl,
                    errorType = ValidationErrorType.WEBPAGE_HTML_LINK,
                    errorMessageBn = "এটি একটি ওয়েবপেজ লিংক (HTML Response)। অনুগ্রহ করে সরাসরি ছবির লিংক (Direct Image URL) দিন।",
                    contentType = contentType
                )
            }

            val bytes = getConn.inputStream.use { input ->
                val buffer = ByteArray(65536)
                var totalRead = 0
                while (totalRead < buffer.size) {
                    val read = input.read(buffer, totalRead, buffer.size - totalRead)
                    if (read == -1) break
                    totalRead += read
                }
                buffer.copyOf(totalRead)
            }

            val (isAuthentic, dimensions) = isAuthenticImageBytes(bytes)
            if (!isAuthentic) {
                return@withContext ValidationResult(
                    isValid = false,
                    cleanUrl = cleanUrl,
                    errorType = ValidationErrorType.BROKEN_IMAGE_DECODE,
                    errorMessageBn = "লিংকটি থেকে কোনো বৈধ ছবি (JPG/PNG/WEBP) ডিকোড করা যায়নি বা ফাইলটি ক্ষতিগ্রস্ত।",
                    contentType = contentType
                )
            }

            return@withContext ValidationResult(
                isValid = true,
                cleanUrl = cleanUrl,
                errorType = ValidationErrorType.NONE,
                contentType = contentType.ifBlank { "image/*" },
                width = dimensions.first,
                height = dimensions.second
            )
        } catch (e: SocketTimeoutException) {
            return@withContext ValidationResult(
                isValid = false,
                cleanUrl = cleanUrl,
                errorType = ValidationErrorType.TIMEOUT_OR_NETWORK,
                errorMessageBn = "নির্ধারিত সময়ে ছবির সার্ভার থেকে সাড়া পাওয়া যায়নি (Timeout)। পুনরায় চেষ্টা করুন।"
            )
        } catch (e: UnknownHostException) {
            return@withContext ValidationResult(
                isValid = false,
                cleanUrl = cleanUrl,
                errorType = ValidationErrorType.TIMEOUT_OR_NETWORK,
                errorMessageBn = "ছবির সার্ভার খুঁজে পাওয়া যায়নি বা ইন্টারনেট সংযোগ বিচ্ছিন্ন।"
            )
        } catch (e: Exception) {
            return@withContext ValidationResult(
                isValid = false,
                cleanUrl = cleanUrl,
                errorType = ValidationErrorType.TIMEOUT_OR_NETWORK,
                errorMessageBn = "ছবি যাচাইয়ের সময় নেটওয়ার্ক ত্রুটি ঘটেছে: ${e.localizedMessage ?: "সংযোগ ব্যর্থ"}"
            )
        } finally {
            try { getConn?.disconnect() } catch (_: Exception) {}
        }
    }
}
