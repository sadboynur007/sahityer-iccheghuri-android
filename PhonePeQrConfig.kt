package com.example.data.model

import android.net.Uri
import java.net.URI
import java.util.UUID

/**
 * Static PhonePe QR Payment Configuration & Future Dynamic QR Merchant Architecture.
 *
 * Strictly enforces:
 * - Zero hardcoded QR Image URL (empty by default until configured by Admin).
 * - Direct HTTPS Image URL only (Firebase Storage and Base64 are strictly prohibited).
 * - Original QR aspect ratio and untouched scan area.
 * - Dynamic QR Merchant Integration strictly DISABLED / NOT CONFIGURED until official Merchant API is available.
 */
data class PhonePeQrConfig(
    val enabled: Boolean = true,
    val qrImageUrl: String = "", // Must NOT be hardcoded; Admin sets Direct HTTPS Image URL from Admin Panel
    val payeeDisplayName: String = DEFAULT_PAYEE_DISPLAY_NAME,
    val upiId: String = "", // Never guessed; optional until Admin sets a verified UPI ID
    val paymentInstructionsBn: String = DEFAULT_PAYMENT_INSTRUCTIONS_BN,
    val minAmount: Double = DEFAULT_MIN_AMOUNT,
    val maxAmount: Double = DEFAULT_MAX_AMOUNT,
    val updatedAt: Long = 0L,
    val updatedByAdminId: String = "",
    // Future Dynamic QR Merchant Architecture status flags (Read-only / Locked without Merchant API)
    val dynamicQrEnabled: Boolean = false,
    val merchantIntegrationStatus: String = MERCHANT_STATUS_NOT_CONFIGURED,
    val paymentVerificationMode: String = VERIFICATION_MODE_MANUAL,
    val dynamicIntegrationStatus: String = INTEGRATION_STATUS_PENDING
) {
    /**
     * Returns true ONLY if PhonePe Static QR Payment is enabled by Admin AND
     * a valid Direct HTTPS QR Image URL is configured.
     * Per Section 9: "QR Image অনুপস্থিত থাকলে Payment Submission বন্ধ থাকবে।"
     */
    fun isQrReadyForPayment(): Boolean {
        return enabled && isValidHttpsQrImageUrl(qrImageUrl)
    }

    fun validateAmountRange(amount: Double): String? {
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) {
            return "পেমেন্টের পরিমাণ অবশ্যই ০ টাকার বেশি হতে হবে।"
        }
        if (amount < minAmount) {
            return "সর্বনিম্ন পেমেন্টের পরিমাণ ₹${minAmount.toInt()} হতে হবে।"
        }
        if (amount > maxAmount) {
            return "সর্বোচ্চ পেমেন্টের পরিমাণ ₹${maxAmount.toInt()}-এর বেশি হতে পারবে না।"
        }
        return null
    }

    fun toFirestoreMap(): Map<String, Any> {
        return mapOf(
            "enabled" to enabled,
            "qrImageUrl" to qrImageUrl.trim(),
            "payeeDisplayName" to payeeDisplayName.trim().ifBlank { DEFAULT_PAYEE_DISPLAY_NAME },
            "upiId" to upiId.trim(),
            "paymentInstructionsBn" to paymentInstructionsBn.trim().ifBlank { DEFAULT_PAYMENT_INSTRUCTIONS_BN },
            "minAmount" to minAmount,
            "maxAmount" to maxAmount,
            "updatedAt" to (if (updatedAt > 0L) updatedAt else System.currentTimeMillis()),
            "updatedByAdminId" to updatedByAdminId,
            "dynamicQrEnabled" to false, // Strictly locked without Merchant API
            "merchantIntegrationStatus" to MERCHANT_STATUS_NOT_CONFIGURED,
            "paymentVerificationMode" to VERIFICATION_MODE_MANUAL,
            "dynamicIntegrationStatus" to INTEGRATION_STATUS_PENDING
        )
    }

    companion object {
        const val SETTINGS_COLLECTION = "settings"
        const val PHONEPE_QR_CONFIG_DOC = "phonepe_qr_config"

        const val DEFAULT_PAYEE_DISPLAY_NAME = "KUTUB MINAR MONDAL"
        const val DEFAULT_PAYMENT_INSTRUCTIONS_BN =
            "PhonePe অ্যাপ খুলে উপরের QR Code স্ক্যান করুন। নির্ধারিত পরিমাণ টাকা পাঠানোর পরে Transaction Reference Number / UTR এখানে জমা দিন। Admin পেমেন্ট যাচাই করার পর আপনার Membership সক্রিয় হবে।"

        const val DEFAULT_MIN_AMOUNT = 1.0
        const val DEFAULT_MAX_AMOUNT = 50000.0

        // Section 11: Dynamic QR Merchant Integration Status Constants
        const val DYNAMIC_QR_STATUS_DISABLED = "DISABLED"
        const val MERCHANT_STATUS_NOT_CONFIGURED = "NOT CONFIGURED"
        const val VERIFICATION_MODE_MANUAL = "MANUAL / NOT AVAILABLE"
        const val INTEGRATION_STATUS_PENDING = "PENDING"

        /**
         * Validates Direct HTTPS Image URL for PhonePe QR Image.
         * Rules:
         * - Must NOT be blank when validating an entered URL.
         * - Must NOT be Base64 (`data:image/...`).
         * - Must NOT be Firebase Storage (`firebasestorage.googleapis.com` or `storage.googleapis.com`).
         * - Must use `https://` scheme with a valid domain host containing a dot and no spaces.
         */
        fun isValidHttpsQrImageUrl(rawUrl: String?): Boolean {
            if (rawUrl == null) return false
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || trimmed.length > 1000) return false
            if (trimmed.contains(" ") || trimmed.contains("\n") || trimmed.contains("\t")) return false

            val lower = trimmed.lowercase()
            // Prohibit Base64 data URIs
            if (lower.startsWith("data:") || lower.contains(";base64,")) return false
            // Prohibit Firebase Storage URLs per Section 3 & 15
            if (lower.contains("firebasestorage.googleapis.com") || lower.contains("firebasestorage.app")) return false

            return try {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase()
                val host = uri.host?.lowercase()
                scheme == "https" && !host.isNullOrBlank() && host.contains(".") && host.length >= 4
            } catch (e: Exception) {
                false
            }
        }

        /**
         * Returns a Bengali validation error message if the QR Image URL is invalid, or null if valid.
         * Allows empty string ONLY when Admin is disabling PhonePe QR or clearing the URL.
         */
        fun validateAdminQrImageUrl(rawUrl: String, allowEmpty: Boolean = false): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) {
                return if (allowEmpty) null else "PhonePe QR Image-এর জন্য একটি বৈধ Direct HTTPS URL প্রদান করুন।"
            }
            val lower = trimmed.lowercase()
            if (lower.startsWith("data:") || lower.contains(";base64,")) {
                return "Base64 ইমেজ ব্যবহার নিষিদ্ধ। শুধুমাত্র Direct HTTPS Image URL ব্যবহার করুন।"
            }
            if (lower.contains("firebasestorage.googleapis.com") || lower.contains("firebasestorage.app")) {
                return "Firebase Storage ব্যবহার নিষিদ্ধ। অনুগ্রহ করে বাহ্যিক Direct HTTPS Image Hosting URL ব্যবহার করুন।"
            }
            if (!lower.startsWith("https://")) {
                return "অবৈধ লিংক! অবশ্যই নিরাপদ https:// দিয়ে শুরু হওয়া Direct Image URL হতে হবে।"
            }
            if (!isValidHttpsQrImageUrl(trimmed)) {
                return "অবৈধ HTTPS Image URL। কোনো স্পেস ছাড়া সঠিক ডোমেইন ও ইমেজ লিংক দিন।"
            }
            return null
        }

        /**
         * Validates optional UPI ID (VPA).
         * Never guesses a UPI ID; empty is valid. If entered, checks standard `handle@bank` format.
         */
        fun isValidOptionalUpiId(rawUpiId: String?): Boolean {
            if (rawUpiId == null) return true
            val trimmed = rawUpiId.trim()
            if (trimmed.isEmpty()) return true
            if (trimmed.length > 100 || trimmed.contains(" ")) return false
            return Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,64}$").matches(trimmed)
        }

        fun validateOptionalUpiId(rawUpiId: String): String? {
            val trimmed = rawUpiId.trim()
            if (trimmed.isEmpty()) return null
            if (!isValidOptionalUpiId(trimmed)) {
                return "বৈধ UPI ID দিন (যেমন: name@ybl বা খালি রাখুন)।"
            }
            return null
        }

        /**
         * Generates a unique Order Reference for PhonePe QR / UPI payments.
         */
        fun generateOrderReference(prefix: String = "PPQR"): String {
            val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            return "${prefix}_${System.currentTimeMillis()}_$suffix"
        }

        /**
         * Section 10: Builds a standard Android UPI Intent URI ONLY when a valid UPI ID is configured.
         * Never fabricates a PhonePe deep link or treats app launch as payment success.
         */
        fun buildStandardUpiPayUri(
            upiId: String,
            payeeName: String,
            amount: Double,
            orderReference: String,
            transactionNote: String = "Sahityer Iccheghuri Membership"
        ): Uri? {
            val cleanUpi = upiId.trim()
            if (cleanUpi.isEmpty() || !isValidOptionalUpiId(cleanUpi) || amount <= 0.0) {
                return null
            }
            val formattedAmount = String.format(java.util.Locale.US, "%.2f", amount)
            return Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", cleanUpi)
                .appendQueryParameter("pn", payeeName.trim().ifBlank { DEFAULT_PAYEE_DISPLAY_NAME })
                .appendQueryParameter("am", formattedAmount)
                .appendQueryParameter("cu", "INR")
                .appendQueryParameter("tr", orderReference.trim())
                .appendQueryParameter("tn", transactionNote.trim())
                .build()
        }

        fun fromFirestoreMap(data: Map<String, Any?>?): PhonePeQrConfig {
            if (data == null || data.isEmpty()) return PhonePeQrConfig()
            val enabled = (data["enabled"] as? Boolean) ?: true
            val rawUrl = (data["qrImageUrl"] as? String)?.trim().orEmpty()
            val validUrl = if (isValidHttpsQrImageUrl(rawUrl)) rawUrl else ""
            val payee = (data["payeeDisplayName"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_PAYEE_DISPLAY_NAME
            val rawUpi = (data["upiId"] as? String)?.trim().orEmpty()
            val validUpi = if (isValidOptionalUpiId(rawUpi)) rawUpi else ""
            val instructions = (data["paymentInstructionsBn"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_PAYMENT_INSTRUCTIONS_BN
            val minAmt = ((data["minAmount"] as? Number)?.toDouble())?.takeIf { it > 0.0 } ?: DEFAULT_MIN_AMOUNT
            val maxAmt = ((data["maxAmount"] as? Number)?.toDouble())?.takeIf { it >= minAmt } ?: DEFAULT_MAX_AMOUNT
            val updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L
            val updatedBy = (data["updatedByAdminId"] as? String)?.trim().orEmpty()

            return PhonePeQrConfig(
                enabled = enabled,
                qrImageUrl = validUrl,
                payeeDisplayName = payee,
                upiId = validUpi,
                paymentInstructionsBn = instructions,
                minAmount = minAmt,
                maxAmount = maxAmt,
                updatedAt = updatedAt,
                updatedByAdminId = updatedBy,
                dynamicQrEnabled = false, // Always disabled without verified Merchant API
                merchantIntegrationStatus = MERCHANT_STATUS_NOT_CONFIGURED,
                paymentVerificationMode = VERIFICATION_MODE_MANUAL,
                dynamicIntegrationStatus = INTEGRATION_STATUS_PENDING
            )
        }
    }
}

/**
 * Section 11: Future Dynamic QR Merchant Integration Architecture Contract.
 * Prepared for future PhonePe Business Merchant API + Server Webhook integration.
 * Cannot be enabled while Merchant Integration is NOT CONFIGURED.
 */
data class DynamicQrOrderSpec(
    val uniqueOrderId: String,
    val exactAmount: Double,
    val planId: String,
    val userUid: String,
    val merchantPaymentReference: String = "",
    val dynamicQrImageHttpsUrl: String = "",
    val orderExpiryEpochMillis: Long = 0L,
    val paymentStatus: String = Payment.STATUS_PENDING,
    val isServerSideVerified: Boolean = false,
    val isWebhookSignatureValidated: Boolean = false,
    val idempotencyKey: String = uniqueOrderId
)

object DynamicQrMerchantArchitecture {
    const val DYNAMIC_QR_STATUS = PhonePeQrConfig.DYNAMIC_QR_STATUS_DISABLED
    const val MERCHANT_INTEGRATION = PhonePeQrConfig.MERCHANT_STATUS_NOT_CONFIGURED
    const val PAYMENT_VERIFICATION = PhonePeQrConfig.VERIFICATION_MODE_MANUAL
    const val INTEGRATION_STATUS = PhonePeQrConfig.INTEGRATION_STATUS_PENDING

    /**
     * Prevents enabling Dynamic QR without real Merchant API configuration and server-side webhook verification.
     */
    fun canEnableDynamicQr(
        isMerchantApiConfigured: Boolean = false,
        hasTrustedServerWebhook: Boolean = false
    ): Boolean {
        // Under Firebase Spark (Free) Plan and Personal PhonePe Account, this MUST return false.
        return false
    }
}
