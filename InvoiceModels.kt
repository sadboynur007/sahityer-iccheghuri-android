package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.BengaliAmountInWords
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

enum class InvoiceCategory(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val reportTitleBn: String
) {
    MEMBERSHIP_PAYMENT(
        id = "MEMBERSHIP_PAYMENT",
        labelBn = "সদস্যপদ ও পেমেন্ট",
        shortLabelBn = "সদস্যপদ",
        reportTitleBn = "সদস্যপদ থেকে আয়"
    ),
    EVENTS_PICNIC(
        id = "EVENTS_PICNIC",
        labelBn = "অনুষ্ঠান ও বনভোজন",
        shortLabelBn = "অনুষ্ঠান/বনভোজন",
        reportTitleBn = "অনুষ্ঠান ও বনভোজন থেকে আয়"
    ),
    BOOK_SALES_OTHER(
        id = "BOOK_SALES_OTHER",
        labelBn = "বই বিক্রি ও অন্যান্য",
        shortLabelBn = "বই বিক্রি",
        reportTitleBn = "বই বিক্রি থেকে আয়"
    ),
    ADVERTISEMENT_SPONSORSHIP(
        id = "ADVERTISEMENT_SPONSORSHIP",
        labelBn = "বিজ্ঞাপন ও স্পনসরশিপ",
        shortLabelBn = "বিজ্ঞাপন/স্পনসর",
        reportTitleBn = "বিজ্ঞাপন ও স্পনসরশিপ থেকে আয়"
    ),
    DONATIONS_INCOME(
        id = "DONATIONS_INCOME",
        labelBn = "অনুদান ও অন্যান্য আয়",
        shortLabelBn = "অনুদান/আয়",
        reportTitleBn = "অনুদান ও অন্যান্য আয়"
    );

    companion object {
        fun fromId(id: String?): InvoiceCategory =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: MEMBERSHIP_PAYMENT
    }
}

enum class InvoiceStatus(val id: String, val labelBn: String) {
    DRAFT("DRAFT", "খসড়া (Draft)"),
    PENDING("PENDING", "অনুমোদনের অপেক্ষায় (Pending)"),
    ISSUED("ISSUED", "জারিকৃত (Issued)"),
    REVISION_REQUIRED("REVISION_REQUIRED", "সংশোধন প্রয়োজন (Revision)"),
    REJECTED("REJECTED", "প্রত্যাখ্যাত (Rejected)"),
    CANCELLED("CANCELLED", "বাতিলকৃত (Cancelled)");

    companion object {
        fun fromId(id: String?): InvoiceStatus =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: DRAFT
    }
}

data class InvoiceWorkflowEvent(
    val id: String = UUID.randomUUID().toString(),
    val action: String,
    val fromStatus: String = "",
    val toStatus: String = "",
    val reason: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun actionLabelBn(): String = when (action.uppercase()) {
        "DIRECT_ISSUE" -> "সরাসরি জারি (Direct Issue)"
        "SUBMIT_APPROVAL" -> "এডমিন অনুমোদনের জন্য জমা"
        "RESUBMIT_APPROVAL" -> "সংশোধনের পর পুনরায় জমা"
        "APPROVE" -> "এডমিন কর্তৃক অনুমোদিত (Issued)"
        "APPROVE_OFFICIAL_SEAL" -> "অফিশিয়াল সিল অনুমোদন"
        "REJECT" -> "এডমিন কর্তৃক প্রত্যাখ্যাত (Rejected)"
        "REVISION_REQUIRED" -> "সংশোধনের জন্য ফেরত (Revision Required)"
        "CANCEL" -> "ইনভয়েস বাতিল (Cancelled)"
        "REVISION_DRAFT" -> "নতুন সংশোধিত সংস্করণ তৈরি"
        else -> action
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("action", action)
        put("fromStatus", fromStatus)
        put("toStatus", toStatus)
        put("reason", reason)
        put("actorUid", actorUid)
        put("actorName", actorName)
        put("actorEmail", actorEmail)
        put("actorRole", actorRole)
        put("timestamp", timestamp)
    }

    companion object {
        fun fromJson(obj: JSONObject): InvoiceWorkflowEvent = InvoiceWorkflowEvent(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            action = obj.optString("action"),
            fromStatus = obj.optString("fromStatus"),
            toStatus = obj.optString("toStatus"),
            reason = obj.optString("reason"),
            actorUid = obj.optString("actorUid"),
            actorName = obj.optString("actorName"),
            actorEmail = obj.optString("actorEmail"),
            actorRole = obj.optString("actorRole"),
            timestamp = obj.optLong("timestamp", 0L)
        )

        fun listToJsonString(events: List<InvoiceWorkflowEvent>): String {
            val arr = JSONArray()
            events.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String?): List<InvoiceWorkflowEvent> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                val out = mutableListOf<InvoiceWorkflowEvent>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    out.add(fromJson(obj))
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

enum class InvoicePaymentStatus(val id: String, val labelBn: String) {
    UNPAID("UNPAID", "অপরিশোধিত (Unpaid)"),
    PARTIAL("PARTIAL", "আংশিক পরিশোধিত (Partial)"),
    PAID("PAID", "সম্পূর্ণ পরিশোধিত (Paid)");

    companion object {
        fun fromId(id: String?): InvoicePaymentStatus =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: UNPAID
    }
}

enum class InvoiceClassification(
    val id: String,
    val sealTextEn: String,
    val sealTextBn: String
) {
    MEMBER_GENERATED(
        id = "MEMBER_GENERATED",
        sealTextEn = "MEMBER GENERATED INVOICE",
        sealTextBn = "সদস্য কর্তৃক তৈরি ইনভয়েস"
    ),
    OFFICIAL_ORGANIZATION(
        id = "OFFICIAL_ORGANIZATION",
        sealTextEn = "OFFICIAL ORGANIZATION INVOICE",
        sealTextBn = "সংগঠনের অনুমোদিত আনুষ্ঠানিক ইনভয়েস"
    );

    companion object {
        fun fromId(id: String?): InvoiceClassification =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: MEMBER_GENERATED
    }
}

enum class InvoiceSyncStatus(val id: String, val labelBn: String) {
    LOCAL_ONLY("LOCAL_ONLY", "শুধুমাত্র লোকাল (অফলাইন)"),
    PENDING_SYNC("PENDING_SYNC", "সিঙ্কের অপেক্ষায়"),
    SYNCED("SYNCED", "ক্লাউডে সিঙ্কড"),
    SYNC_FAILED("SYNC_FAILED", "সিঙ্ক ব্যর্থ"),
    CONFLICT("CONFLICT", "নম্বর কনফ্লিক্ট (সমাধান প্রয়োজন)");

    companion object {
        fun fromId(id: String?): InvoiceSyncStatus =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: LOCAL_ONLY
    }
}

enum class InvoicePdfTemplate(
    val id: String,
    val labelBn: String,
    val descriptionBn: String
) {
    PREMIUM_PURPLE(
        id = "PREMIUM_PURPLE",
        labelBn = "প্রিমিয়াম পার্পল",
        descriptionBn = "সাহিত্যের ইচ্ছেঘুড়ির রয়্যাল পার্পল ও ক্রিমসন অ্যাক্সেন্ট সহ আধুনিক A4"
    ),
    CLASSIC_WHITE(
        id = "CLASSIC_WHITE",
        labelBn = "ক্ল্যাসিক হোয়াইট",
        descriptionBn = "সাশ্রয়ী সাদাকালো ও স্লেট-গ্রে আনুষ্ঠানিক প্রিন্ট ডিজাইন"
    ),
    ELEGANT_GOLD(
        id = "ELEGANT_GOLD",
        labelBn = "এলিগ্যান্ট গোল্ড",
        descriptionBn = "সাহিত্যিক সোনালি বর্ডার ও চারকোল টাইপোগ্রাফি"
    );

    companion object {
        fun fromId(id: String?): InvoicePdfTemplate =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: PREMIUM_PURPLE
    }
}

enum class InvoicePaymentMethod(val id: String, val labelBn: String) {
    CASH("CASH", "নগদ (Cash)"),
    UPI("UPI", "ইউপিআই (UPI)"),
    BANK_TRANSFER("BANK_TRANSFER", "ব্যাংক ট্রান্সফার"),
    CHEQUE("CHEQUE", "চেক (Cheque)"),
    ONLINE("ONLINE", "অনলাইন / অন্যান্য");

    companion object {
        fun fromId(id: String?): InvoicePaymentMethod =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: CASH
    }
}

enum class InvoiceSortOption(val id: String, val labelBn: String) {
    NEWEST_FIRST("newest", "নতুন থেকে পুরোনো"),
    OLDEST_FIRST("oldest", "পুরোনো থেকে নতুন"),
    HIGHEST_AMOUNT("highest", "সর্বোচ্চ টাকা"),
    LOWEST_AMOUNT("lowest", "সর্বনিম্ন টাকা")
}

enum class InvoiceDateRangeFilter(val id: String, val labelBn: String) {
    ALL("all", "সকল সময়"),
    TODAY("today", "আজকের হিসাব"),
    THIS_WEEK("week", "চলতি সপ্তাহ"),
    THIS_MONTH("month", "চলতি মাস"),
    CUSTOM("custom", "কাস্টম তারিখ")
}

data class InvoiceLineItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val quantity: String = "1",
    val unit: String = "টি",
    val unitPricePaisa: Long = 0L
) {
    fun parsedQuantity(): BigDecimal {
        val clean = quantity.trim()
        if (clean.isEmpty()) return BigDecimal.ZERO
        return try {
            val bd = BigDecimal(clean)
            if (bd < BigDecimal.ZERO) BigDecimal.ZERO else bd.setScale(3, RoundingMode.HALF_UP)
        } catch (_: Exception) {
            BigDecimal.ZERO
        }
    }

    fun calculateLineTotalPaisa(): Long {
        val qty = parsedQuantity()
        val pricePaisa = unitPricePaisa.coerceAtLeast(0L)
        if (qty.compareTo(BigDecimal.ZERO) == 0 || pricePaisa == 0L) return 0L
        return BigDecimal.valueOf(pricePaisa)
            .multiply(qty)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("description", description)
        put("quantity", quantity)
        put("unit", unit)
        put("unitPricePaisa", unitPricePaisa)
        put("lineTotalPaisa", calculateLineTotalPaisa())
    }

    companion object {
        fun fromJson(obj: JSONObject): InvoiceLineItem {
            return InvoiceLineItem(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                title = obj.optString("title"),
                description = obj.optString("description"),
                quantity = obj.optString("quantity").ifBlank { "1" },
                unit = obj.optString("unit").ifBlank { "টি" },
                unitPricePaisa = obj.optLong("unitPricePaisa", 0L).coerceAtLeast(0L)
            )
        }

        fun listToJsonString(items: List<InvoiceLineItem>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String?): List<InvoiceLineItem> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                val out = mutableListOf<InvoiceLineItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    out.add(fromJson(obj))
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class InvoiceTotalsResult(
    val subtotalPaisa: Long,
    val discountPaisa: Long,
    val extraChargesPaisa: Long,
    val taxPaisa: Long,
    val grandTotalPaisa: Long,
    val paidAmountPaisa: Long,
    val dueAmountPaisa: Long,
    val paymentStatus: InvoicePaymentStatus,
    val amountInWordsBn: String,
    val isPaidOverTotal: Boolean = false
)

/**
 * Pure deterministic financial calculator using `BigDecimal` + exact `Long` paisa.
 */
object InvoiceFinancialCalculator {

    fun calculate(
        items: List<InvoiceLineItem>,
        rawDiscountPaisa: Long = 0L,
        rawExtraChargesPaisa: Long = 0L,
        rawTaxPaisa: Long = 0L,
        rawPaidAmountPaisa: Long = 0L,
        treatZeroGrandTotalAsPaid: Boolean = false
    ): InvoiceTotalsResult {
        var subtotalBD = BigDecimal.ZERO
        for (item in items) {
            subtotalBD = subtotalBD.add(BigDecimal.valueOf(item.calculateLineTotalPaisa()))
        }
        val subtotalPaisa = subtotalBD.setScale(0, RoundingMode.HALF_UP).longValueExact().coerceAtLeast(0L)
        val extraPaisa = rawExtraChargesPaisa.coerceAtLeast(0L)
        val taxPaisa = rawTaxPaisa.coerceAtLeast(0L)
        val grossPaisa = subtotalPaisa + extraPaisa + taxPaisa
        val safeDiscountPaisa = rawDiscountPaisa.coerceAtLeast(0L).coerceAtMost(grossPaisa)
        val grandTotalPaisa = (grossPaisa - safeDiscountPaisa).coerceAtLeast(0L)

        val rawPaidNonNeg = rawPaidAmountPaisa.coerceAtLeast(0L)
        val isOverPaid = rawPaidNonNeg > grandTotalPaisa && grandTotalPaisa > 0L
        val clampedPaidPaisa = rawPaidNonNeg.coerceAtMost(grandTotalPaisa)
        val duePaisa = (grandTotalPaisa - clampedPaidPaisa).coerceAtLeast(0L)

        val derivedPaymentStatus = when {
            grandTotalPaisa == 0L -> if (treatZeroGrandTotalAsPaid) InvoicePaymentStatus.PAID else InvoicePaymentStatus.UNPAID
            clampedPaidPaisa >= grandTotalPaisa -> InvoicePaymentStatus.PAID
            clampedPaidPaisa > 0L -> InvoicePaymentStatus.PARTIAL
            else -> InvoicePaymentStatus.UNPAID
        }

        val amountInWords = BengaliAmountInWords.convertFromPaisa(grandTotalPaisa)

        return InvoiceTotalsResult(
            subtotalPaisa = subtotalPaisa,
            discountPaisa = safeDiscountPaisa,
            extraChargesPaisa = extraPaisa,
            taxPaisa = taxPaisa,
            grandTotalPaisa = grandTotalPaisa,
            paidAmountPaisa = clampedPaidPaisa,
            dueAmountPaisa = duePaisa,
            paymentStatus = derivedPaymentStatus,
            amountInWordsBn = amountInWords,
            isPaidOverTotal = isOverPaid
        )
    }
}

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["creatorUid"]),
        Index(value = ["invoiceNumber"]),
        Index(value = ["status"]),
        Index(value = ["syncStatus"]),
        Index(value = ["createdAt"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey val invoiceId: String,
    val invoiceNumber: String,
    val conflictAlternateNumber: String = "",
    val creatorUid: String,
    val creatorName: String = "",
    val creatorEmail: String = "",
    val creatorRoleSnapshot: String = User.ROLE_USER,
    val invoiceClassification: String = InvoiceClassification.MEMBER_GENERATED.id,
    val isOfficialOrganizationInvoice: Boolean = false,
    val organizationInvoiceApproved: Boolean = false,
    val approvedByAdminUid: String = "",
    val approvedByAdminEmail: String = "",
    val approvedAt: Long = 0L,
    val category: String = InvoiceCategory.MEMBERSHIP_PAYMENT.id,
    val status: String = InvoiceStatus.DRAFT.id,
    val paymentStatus: String = InvoicePaymentStatus.UNPAID.id,
    val paymentMethod: String = InvoicePaymentMethod.CASH.id,
    val transactionReference: String = "",
    val templateId: String = InvoicePdfTemplate.PREMIUM_PURPLE.id,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val customerOrganization: String = "",
    val lineItemsJson: String = "[]",
    val subtotalPaisa: Long = 0L,
    val discountPaisa: Long = 0L,
    val discountLabel: String = "ছাড় (Discount)",
    val extraChargesPaisa: Long = 0L,
    val extraChargesLabel: String = "অতিরিক্ত চার্জ",
    val taxPaisa: Long = 0L,
    val grandTotalPaisa: Long = 0L,
    val paidAmountPaisa: Long = 0L,
    val dueAmountPaisa: Long = 0L,
    val amountInWordsBn: String = "শূন্য টাকা মাত্র।",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = 0L,
    val notes: String = "",
    val termsAndConditions: String = "সাহিত্যের ইচ্ছেঘুড়ি ইনভয়েস ও রসিদ নীতিমালা অনুযায়ী প্রযোজ্য।",
    val cancelReason: String = "",
    val cancelledByUid: String = "",
    val cancelledAt: Long = 0L,
    val supersedesInvoiceId: String = "",
    val revision: Int = 1,
    val syncStatus: String = InvoiceSyncStatus.LOCAL_ONLY.id,
    val lastSyncError: String = "",
    val lastSyncedAt: Long = 0L,
    val deviceId: String = "",
    val localPdfPath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun parsedLineItems(): List<InvoiceLineItem> = InvoiceLineItem.listFromJsonString(lineItemsJson)

    fun effectiveCategory(): InvoiceCategory = InvoiceCategory.fromId(category)

    fun effectiveStatus(): InvoiceStatus = InvoiceStatus.fromId(status)

    fun effectivePaymentStatus(): InvoicePaymentStatus = InvoicePaymentStatus.fromId(paymentStatus)

    fun effectiveSyncStatus(): InvoiceSyncStatus = InvoiceSyncStatus.fromId(syncStatus)

    fun effectiveTemplate(): InvoicePdfTemplate = InvoicePdfTemplate.fromId(templateId)

    fun effectivePaymentMethod(): InvoicePaymentMethod = InvoicePaymentMethod.fromId(paymentMethod)

    fun effectiveClassification(): InvoiceClassification {
        return if (isOfficialOrganizationInvoice && organizationInvoiceApproved && approvedByAdminUid.isNotBlank()) {
            InvoiceClassification.OFFICIAL_ORGANIZATION
        } else {
            InvoiceClassification.MEMBER_GENERATED
        }
    }

    fun effectiveDisplayInvoiceNumber(): String =
        conflictAlternateNumber.takeIf { it.isNotBlank() } ?: invoiceNumber

    /**
     * Serializes metadata only for Spark Plan Firestore (`invoice_records` collection).
     * Never writes PDF bytes, Base64 images, or device-local file paths to cloud.
     */
    fun toFirestoreMap(workflowHistoryJson: String = ""): Map<String, Any> = hashMapOf<String, Any>(
        "invoiceId" to invoiceId,
        "invoiceNumber" to invoiceNumber,
        "conflictAlternateNumber" to conflictAlternateNumber,
        "creatorUid" to creatorUid,
        "creatorName" to creatorName,
        "creatorEmail" to creatorEmail,
        "creatorRoleSnapshot" to creatorRoleSnapshot,
        "invoiceClassification" to invoiceClassification,
        "isOfficialOrganizationInvoice" to isOfficialOrganizationInvoice,
        "organizationInvoiceApproved" to organizationInvoiceApproved,
        "approvedByAdminUid" to approvedByAdminUid,
        "approvedByAdminEmail" to approvedByAdminEmail,
        "approvedAt" to approvedAt,
        "category" to category,
        "status" to status,
        "paymentStatus" to paymentStatus,
        "paymentMethod" to paymentMethod,
        "transactionReference" to transactionReference,
        "templateId" to templateId,
        "customerName" to customerName,
        "customerPhone" to customerPhone,
        "customerEmail" to customerEmail,
        "customerAddress" to customerAddress,
        "customerOrganization" to customerOrganization,
        "lineItemsJson" to lineItemsJson,
        "subtotalPaisa" to subtotalPaisa,
        "discountPaisa" to discountPaisa,
        "discountLabel" to discountLabel,
        "extraChargesPaisa" to extraChargesPaisa,
        "extraChargesLabel" to extraChargesLabel,
        "taxPaisa" to taxPaisa,
        "grandTotalPaisa" to grandTotalPaisa,
        "paidAmountPaisa" to paidAmountPaisa,
        "dueAmountPaisa" to dueAmountPaisa,
        "amountInWordsBn" to amountInWordsBn,
        "issueDateMillis" to issueDateMillis,
        "dueDateMillis" to dueDateMillis,
        "notes" to notes,
        "termsAndConditions" to termsAndConditions,
        "cancelReason" to cancelReason,
        "cancelledByUid" to cancelledByUid,
        "cancelledAt" to cancelledAt,
        "supersedesInvoiceId" to supersedesInvoiceId,
        "revision" to revision,
        "deviceId" to deviceId,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    ).apply {
        if (workflowHistoryJson.isNotBlank()) {
            put("workflowHistoryJson", workflowHistoryJson)
        }
    }

    companion object {
        fun fromFirestoreMap(docId: String, map: Map<String, Any?>): InvoiceEntity {
            fun str(k: String, default: String = "") = (map[k] as? String) ?: default
            fun lng(k: String, default: Long = 0L) = (map[k] as? Number)?.toLong() ?: default
            fun bool(k: String, default: Boolean = false) = (map[k] as? Boolean) ?: default
            fun intVal(k: String, default: Int = 1) = (map[k] as? Number)?.toInt() ?: default

            val invId = str("invoiceId").ifBlank { docId }
            val subtotal = lng("subtotalPaisa").coerceAtLeast(0L)
            val grand = lng("grandTotalPaisa").coerceAtLeast(0L)
            val paid = lng("paidAmountPaisa").coerceAtLeast(0L).coerceAtMost(grand)
            val due = (grand - paid).coerceAtLeast(0L)

            return InvoiceEntity(
                invoiceId = invId,
                invoiceNumber = str("invoiceNumber"),
                conflictAlternateNumber = str("conflictAlternateNumber"),
                creatorUid = str("creatorUid"),
                creatorName = str("creatorName"),
                creatorEmail = str("creatorEmail"),
                creatorRoleSnapshot = str("creatorRoleSnapshot", User.ROLE_USER),
                invoiceClassification = str("invoiceClassification", InvoiceClassification.MEMBER_GENERATED.id),
                isOfficialOrganizationInvoice = bool("isOfficialOrganizationInvoice", false),
                organizationInvoiceApproved = bool("organizationInvoiceApproved", false),
                approvedByAdminUid = str("approvedByAdminUid"),
                approvedByAdminEmail = str("approvedByAdminEmail"),
                approvedAt = lng("approvedAt", 0L),
                category = str("category", InvoiceCategory.MEMBERSHIP_PAYMENT.id),
                status = str("status", InvoiceStatus.DRAFT.id),
                paymentStatus = str("paymentStatus", InvoicePaymentStatus.UNPAID.id),
                paymentMethod = str("paymentMethod", InvoicePaymentMethod.CASH.id),
                transactionReference = str("transactionReference"),
                templateId = str("templateId", InvoicePdfTemplate.PREMIUM_PURPLE.id),
                customerName = str("customerName"),
                customerPhone = str("customerPhone"),
                customerEmail = str("customerEmail"),
                customerAddress = str("customerAddress"),
                customerOrganization = str("customerOrganization"),
                lineItemsJson = str("lineItemsJson", "[]").ifBlank { "[]" },
                subtotalPaisa = subtotal,
                discountPaisa = lng("discountPaisa", 0L).coerceAtLeast(0L),
                discountLabel = str("discountLabel", "ছাড় (Discount)"),
                extraChargesPaisa = lng("extraChargesPaisa", 0L).coerceAtLeast(0L),
                extraChargesLabel = str("extraChargesLabel", "অতিরিক্ত চার্জ"),
                taxPaisa = lng("taxPaisa", 0L).coerceAtLeast(0L),
                grandTotalPaisa = grand,
                paidAmountPaisa = paid,
                dueAmountPaisa = due,
                amountInWordsBn = str("amountInWordsBn").ifBlank { BengaliAmountInWords.convertFromPaisa(grand) },
                issueDateMillis = lng("issueDateMillis", System.currentTimeMillis()),
                dueDateMillis = lng("dueDateMillis", 0L),
                notes = str("notes"),
                termsAndConditions = str("termsAndConditions"),
                cancelReason = str("cancelReason"),
                cancelledByUid = str("cancelledByUid"),
                cancelledAt = lng("cancelledAt", 0L),
                supersedesInvoiceId = str("supersedesInvoiceId"),
                revision = intVal("revision", 1),
                syncStatus = InvoiceSyncStatus.SYNCED.id,
                lastSyncError = "",
                lastSyncedAt = System.currentTimeMillis(),
                deviceId = str("deviceId"),
                localPdfPath = "",
                createdAt = lng("createdAt", System.currentTimeMillis()),
                updatedAt = lng("updatedAt", System.currentTimeMillis())
            )
        }
    }
}

data class InvoiceDashboardSummary(
    val totalInvoicesCount: Int = 0,
    val totalInvoicedPaisa: Long = 0L,
    val totalCollectedPaisa: Long = 0L,
    val totalDuePaisa: Long = 0L,
    val paidCount: Int = 0,
    val partialCount: Int = 0,
    val unpaidCount: Int = 0,
    val draftCount: Int = 0,
    val issuedCount: Int = 0,
    val cancelledCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val conflictCount: Int = 0,
    val pendingApprovalCount: Int = 0,
    val rejectedCount: Int = 0,
    val revisionRequiredCount: Int = 0
)

data class InvoiceCategoryReportRow(
    val category: InvoiceCategory,
    val invoiceCount: Int,
    val totalInvoicedPaisa: Long,
    val totalCollectedPaisa: Long,
    val totalDuePaisa: Long
)
