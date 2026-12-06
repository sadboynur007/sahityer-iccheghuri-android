package com.example.data.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.util.concurrent.ConcurrentHashMap

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String,
    val userPhone: String = "",
    val amount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val utrRef: String = "",
    val note: String = "",
    val screenshotUrl: String = "",
    val writingId: String = "",
    val paymentType: String = TYPE_REGISTRATION, // "registration", "writing_publish", "monthly_support"
    val status: String = STATUS_PENDING, // "pending", "verified", "rejected", "more_info_required"
    val senderName: String = "", // যে ব্যক্তির ফোন থেকে Payment করা হয়েছে তার নাম
    val senderMobileOrUpi: String = "", // যে নম্বর/UPI থেকে Payment করা হয়েছে
    val isThirdPartyPayment: Boolean = false, // অন্যের ফোন থেকে পেমেন্ট কিনা
    val paymentDate: String = "", // পেমেন্ট তারিখ
    val paymentTime: String = "", // পেমেন্ট সময়
    val adminMessage: String = "", // রিজেকশন কারণ বা এডমিনের চাওয়া অতিরিক্ত তথ্যের বার্তা
    val verificationDate: Long? = null,
    val verifiedByAdminId: String? = null,
    val planId: String = "", // e.g. "plan_1_month", "plan_2_months", "plan_1_year", "plan_lifetime"
    val planName: String = "", // e.g. "১ মাসের সদস্যপদ"
    val planDurationMonths: Int = 1,
    val planDurationDays: Int = 30,
    val membershipStartAt: Long = 0L,
    val membershipExpiresAt: Long = 0L
) {
    @get:Ignore
    val paymentMethod: String
        get() = getRegisteredMethod(id)

    @get:Ignore
    val orderReference: String
        get() = getRegisteredOrderReference(id)

    fun withPaymentMethod(method: String, orderRef: String = orderReference): Payment {
        registerMethodMetadata(id, method, orderRef)
        return this
    }

    fun isPhonePeQrPayment(): Boolean {
        return paymentMethod == METHOD_PHONEPE_QR || paymentMethod == METHOD_PHONEPE_UPI_INTENT
    }

    fun paymentMethodLabelBn(): String {
        return when (paymentMethod) {
            METHOD_PHONEPE_QR -> "PhonePe Static QR"
            METHOD_PHONEPE_UPI_INTENT -> "PhonePe UPI Intent"
            else -> "Existing Payment"
        }
    }

    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_VERIFIED = "verified"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_MORE_INFO = "more_info_required"

        const val TYPE_REGISTRATION = "registration"
        const val TYPE_WRITING_PUBLISH = "writing_publish"
        const val TYPE_MONTHLY_SUPPORT = "monthly_support"

        const val METHOD_EXISTING = "EXISTING_PAYMENT"
        const val METHOD_PHONEPE_QR = "PHONEPE_QR"
        const val METHOD_PHONEPE_UPI_INTENT = "PHONEPE_UPI_INTENT"

        private val methodRegistry = ConcurrentHashMap<String, Pair<String, String>>()

        fun registerMethodMetadata(
            paymentId: String,
            paymentMethod: String?,
            orderReference: String? = null
        ) {
            if (paymentId.isBlank()) return
            val existing = methodRegistry[paymentId]
            val normalizedMethod = when (paymentMethod?.trim()?.uppercase()) {
                METHOD_PHONEPE_QR -> METHOD_PHONEPE_QR
                METHOD_PHONEPE_UPI_INTENT -> METHOD_PHONEPE_UPI_INTENT
                METHOD_EXISTING -> METHOD_EXISTING
                else -> existing?.first ?: METHOD_EXISTING
            }
            val normalizedOrderRef = orderReference?.trim()?.takeIf { it.isNotEmpty() }
                ?: existing?.second.orEmpty()
            methodRegistry[paymentId] = normalizedMethod to normalizedOrderRef
        }

        fun getRegisteredMethod(paymentId: String): String {
            return methodRegistry[paymentId]?.first ?: METHOD_EXISTING
        }

        fun getRegisteredOrderReference(paymentId: String): String {
            return methodRegistry[paymentId]?.second ?: ""
        }
    }
}


