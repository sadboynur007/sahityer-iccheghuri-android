package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.data.local.AdminActionDao
import com.example.data.local.InvoiceDao
import com.example.data.model.AdminAction
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceCategoryReportRow
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoiceDashboardSummary
import com.example.data.model.InvoiceDateRangeFilter
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceFinancialCalculator
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentMethod
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoicePdfTemplate
import com.example.data.model.InvoiceSortOption
import com.example.data.model.InvoiceStatus
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.InvoiceWorkflowEvent
import com.example.data.model.User
import com.example.util.BengaliAmountInWords
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class InvoiceSaveInput(
    val existingInvoiceId: String? = null,
    val supersedesInvoiceId: String = "",
    val category: InvoiceCategory = InvoiceCategory.MEMBERSHIP_PAYMENT,
    val template: InvoicePdfTemplate = InvoicePdfTemplate.PREMIUM_PURPLE,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val customerOrganization: String = "",
    val items: List<InvoiceLineItem> = emptyList(),
    val discountPaisa: Long = 0L,
    val discountLabel: String = "ছাড় (Discount)",
    val extraChargesPaisa: Long = 0L,
    val extraChargesLabel: String = "অতিরিক্ত চার্জ",
    val taxPaisa: Long = 0L,
    val paidAmountPaisa: Long = 0L,
    val paymentMethod: InvoicePaymentMethod = InvoicePaymentMethod.CASH,
    val transactionReference: String = "",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = 0L,
    val notes: String = "",
    val termsAndConditions: String = "সাহিত্যের ইচ্ছেঘুড়ি ইনভয়েস ও রসিদ নীতিমালা অনুযায়ী প্রযোজ্য।",
    val issueImmediately: Boolean = false,
    val submitForApproval: Boolean = false,
    val markOfficialIfAdmin: Boolean = false,
    val treatZeroTotalAsPaid: Boolean = false
)

data class InvoiceFilterCriteria(
    val searchQuery: String = "",
    val categoryFilter: InvoiceCategory? = null,
    val statusFilter: InvoiceStatus? = null,
    val paymentStatusFilter: InvoicePaymentStatus? = null,
    val syncStatusFilter: InvoiceSyncStatus? = null,
    val classificationFilter: InvoiceClassification? = null,
    val memberUidFilter: String = "",
    val dateRangeFilter: InvoiceDateRangeFilter = InvoiceDateRangeFilter.ALL,
    val customStartMillis: Long = 0L,
    val customEndMillis: Long = 0L,
    val sortOption: InvoiceSortOption = InvoiceSortOption.NEWEST_FIRST
)

data class InvoiceSyncReport(
    val pushedCount: Int = 0,
    val pulledCount: Int = 0,
    val conflictCount: Int = 0,
    val failedCount: Int = 0,
    val blockedByRules: Boolean = false,
    val messageBn: String = ""
)

/**
 * Offline-First, Zero-Cost (Spark Plan) Invoice Maker Repository.
 *
 * Architectural Guarantees:
 * - Room (`invoices` table) is the immediate offline source of truth.
 * - Firestore (`invoice_records` collection) stores JSON metadata only (zero binary/PDF uploads).
 * - Strictly isolated from the existing `payments` verification pipeline.
 * - Normal members are locked to own `creatorUid` and `MEMBER_GENERATED` classification.
 * - Only verified Admins (`isAdminUser()`) can view org-wide records or approve `OFFICIAL_ORGANIZATION`.
 */
class InvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val adminActionDao: AdminActionDao,
    private val context: Context,
    private val prefs: SharedPreferences,
    private val firestoreProvider: () -> FirebaseFirestore? = {
        try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }
) {
    companion object {
        const val COLLECTION_INVOICES = "invoice_records"
        const val COLLECTION_ADMIN_ACTIONS = "admin_actions"
        private const val PREF_DEVICE_ID = "invoice_device_uuid"
        private const val PREF_SEQ_PREFIX = "invoice_seq_"
        private const val PREF_WORKFLOW_HISTORY_PREFIX = "invoice_wf_hist_"
        private const val FIRESTORE_TIMEOUT_SECONDS = 12L
        private const val DEFAULT_PAGE_SIZE = 30L
    }

    private val repoScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _activeUser = MutableStateFlow<User?>(null)
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncReport = MutableStateFlow<InvoiceSyncReport?>(null)
    val lastSyncReport: StateFlow<InvoiceSyncReport?> = _lastSyncReport.asStateFlow()

    private val _isNetworkAvailable = MutableStateFlow(checkCurrentNetworkAvailable())
    val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

    private val numberLock = Any()
    private val callbackRegistered = AtomicBoolean(false)

    private val deviceId: String by lazy {
        val existing = prefs.getString(PREF_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) {
            existing
        } else {
            val created = "dev_" + UUID.randomUUID().toString().take(12)
            prefs.edit().putString(PREF_DEVICE_ID, created).apply()
            created
        }
    }

    @kotlinx.coroutines.ExperimentalCoroutinesApi
    val myInvoicesFlow: Flow<List<InvoiceEntity>> = _activeUser.flatMapLatest { user ->
        if (user == null || user.id.isBlank()) {
            flowOf(emptyList())
        } else {
            invoiceDao.observeInvoicesForCreator(user.id)
        }
    }

    @kotlinx.coroutines.ExperimentalCoroutinesApi
    val adminAllInvoicesFlow: Flow<List<InvoiceEntity>> = _activeUser.flatMapLatest { user ->
        if (user != null && user.isAdminUser()) {
            invoiceDao.observeAllInvoicesForAdmin()
        } else {
            flowOf(emptyList())
        }
    }

    @kotlinx.coroutines.ExperimentalCoroutinesApi
    val myDashboardSummaryFlow: Flow<InvoiceDashboardSummary> = myInvoicesFlow.map { list ->
        computeSummary(list)
    }

    @kotlinx.coroutines.ExperimentalCoroutinesApi
    val adminDashboardSummaryFlow: Flow<InvoiceDashboardSummary> = adminAllInvoicesFlow.map { list ->
        computeSummary(list)
    }

    init {
        registerConnectivityObserverSafely()
    }

    fun onActiveUserChanged(user: User?) {
        val prevId = _activeUser.value?.id
        _activeUser.value = user
        if (user != null && user.id.isNotBlank() && user.id != prevId) {
            repoScope.launch {
                syncInvoicesForUser(user)
            }
        }
    }

    // =========================================================================
    // CRUD & STATE TRANSITION OPERATIONS
    // =========================================================================

    suspend fun saveOrIssueInvoice(
        input: InvoiceSaveInput,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }

        val cleanCustomerName = sanitizeText(input.customerName, maxLen = 120)
        val cleanPhone = sanitizeText(input.customerPhone, maxLen = 32)
        val cleanEmail = sanitizeText(input.customerEmail, maxLen = 120)
        val cleanAddress = sanitizeText(input.customerAddress, maxLen = 300)
        val cleanOrg = sanitizeText(input.customerOrganization, maxLen = 120)
        val cleanNotes = sanitizeText(input.notes, maxLen = 1000)
        val cleanTerms = sanitizeText(input.termsAndConditions, maxLen = 1000)
        val cleanDiscountLabel = sanitizeText(input.discountLabel, maxLen = 60).ifBlank { "ছাড় (Discount)" }
        val cleanExtraLabel = sanitizeText(input.extraChargesLabel, maxLen = 60).ifBlank { "অতিরিক্ত চার্জ" }
        val cleanTxRef = sanitizeText(input.transactionReference, maxLen = 80)

        val cleanedItems = input.items.map { item ->
            item.copy(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                title = sanitizeText(item.title, maxLen = 160),
                description = sanitizeText(item.description, maxLen = 400),
                unit = sanitizeText(item.unit, maxLen = 24).ifBlank { "টি" },
                quantity = sanitizeQuantityString(item.quantity),
                unitPricePaisa = item.unitPricePaisa.coerceAtLeast(0L)
            )
        }.filter { it.title.isNotBlank() || it.unitPricePaisa > 0L }

        val isSubmitApproval = input.submitForApproval
        val isDirectIssue = input.issueImmediately && !isSubmitApproval
        val requiresCompleteInvoice = isDirectIssue || isSubmitApproval

        if (requiresCompleteInvoice) {
            if (cleanCustomerName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("ইনভয়েস জমা বা জারি করার জন্য গ্রাহকের নাম আবশ্যক।"))
            }
            if (cleanedItems.isEmpty() || cleanedItems.all { it.title.isBlank() }) {
                return@withContext Result.failure(IllegalArgumentException("কমপক্ষে একটি বৈধ আইটেম যুক্ত করুন।"))
            }
        } else {
            if (cleanCustomerName.isBlank() && cleanedItems.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("খসড়া সংরক্ষণের জন্য নাম অথবা কমপক্ষে একটি আইটেম লিখুন।"))
            }
        }

        if (input.discountPaisa < 0L || input.extraChargesPaisa < 0L || input.taxPaisa < 0L || input.paidAmountPaisa < 0L) {
            return@withContext Result.failure(IllegalArgumentException("অর্থের পরিমাণ ঋণাত্মক (Negative) হতে পারে না।"))
        }

        val now = System.currentTimeMillis()
        val existing = input.existingInvoiceId?.takeIf { it.isNotBlank() }?.let {
            invoiceDao.getInvoiceByIdDirect(it)
        }

        if (existing != null) {
            val isOwner = existing.creatorUid == authUser.id
            val isAdmin = authUser.isAdminUser()
            if (!isOwner && !isAdmin) {
                return@withContext Result.failure(SecurityException("অন্য সদস্যের ইনভয়েস পরিবর্তন করা যাবে না।"))
            }
            val currentStatus = existing.effectiveStatus()
            if (currentStatus != InvoiceStatus.DRAFT && currentStatus != InvoiceStatus.REVISION_REQUIRED) {
                val errMsg = when (currentStatus) {
                    InvoiceStatus.PENDING ->
                        "অনুমোদনের অপেক্ষায় (Pending) থাকা ইনভয়েস সরাসরি পরিবর্তন করা যায় না। এডমিনের সিদ্ধান্তের জন্য অপেক্ষা করুন।"
                    InvoiceStatus.REJECTED, InvoiceStatus.CANCELLED ->
                        "প্রত্যাখ্যাত বা বাতিলকৃত ইনভয়েস স্থায়ীভাবে Read-only। প্রয়োজনে নতুন 'সংশোধিত সংস্করণ (Revision)' তৈরি করুন।"
                    else ->
                        "জারিকৃত (Issued) ইনভয়েসের গুরুত্বপূর্ণ আর্থিক তথ্য সরাসরি পরিবর্তন করা যায় না। সংশোধনের জন্য 'সংশোধিত সংস্করণ (Revision)' তৈরি করুন।"
                }
                return@withContext Result.failure(IllegalStateException(errMsg))
            }
            if (currentStatus == InvoiceStatus.REVISION_REQUIRED && isDirectIssue && !isAdmin) {
                return@withContext Result.failure(
                    IllegalStateException("সংশোধনের জন্য ফেরত পাঠানো ইনভয়েস সরাসরি জারি করা যাবে না; পুনরায় এডমিন অনুমোদনের জন্য জমা দিন।")
                )
            }
        }

        val totals = InvoiceFinancialCalculator.calculate(
            items = cleanedItems,
            rawDiscountPaisa = input.discountPaisa,
            rawExtraChargesPaisa = input.extraChargesPaisa,
            rawTaxPaisa = input.taxPaisa,
            rawPaidAmountPaisa = input.paidAmountPaisa,
            treatZeroGrandTotalAsPaid = input.treatZeroTotalAsPaid
        )

        if (input.paidAmountPaisa > totals.grandTotalPaisa && totals.grandTotalPaisa > 0L) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    "আদায়কৃত টাকা (${BengaliAmountInWords.formatInrFromPaisa(input.paidAmountPaisa)}) " +
                        "সর্বমোট (${BengaliAmountInWords.formatInrFromPaisa(totals.grandTotalPaisa)}) এর চেয়ে বেশি হতে পারবে না।"
                )
            )
        }

        val existingStatus = existing?.effectiveStatus()
        val targetStatus = when {
            isSubmitApproval -> InvoiceStatus.PENDING
            isDirectIssue -> InvoiceStatus.ISSUED
            existingStatus == InvoiceStatus.REVISION_REQUIRED -> InvoiceStatus.REVISION_REQUIRED
            else -> InvoiceStatus.DRAFT
        }

        // Strict Official Seal Guard: Normal members CANNOT self-issue OFFICIAL_ORGANIZATION
        val canMarkOfficial = authUser.isAdminUser() && input.markOfficialIfAdmin && targetStatus == InvoiceStatus.ISSUED
        val classification = if (canMarkOfficial) {
            InvoiceClassification.OFFICIAL_ORGANIZATION
        } else {
            InvoiceClassification.MEMBER_GENERATED
        }

        val invoiceId = existing?.invoiceId ?: UUID.randomUUID().toString()
        val invoiceNumber = existing?.invoiceNumber?.takeIf { it.isNotBlank() } ?: generateNextInvoiceNumber()
        val superseding = input.supersedesInvoiceId.ifBlank { existing?.supersedesInvoiceId ?: "" }
        val revision = if (existing != null) {
            if (existingStatus == InvoiceStatus.REVISION_REQUIRED && targetStatus == InvoiceStatus.PENDING) {
                existing.revision + 1
            } else {
                existing.revision
            }
        } else if (superseding.isNotBlank()) {
            val oldRev = invoiceDao.getInvoiceByIdDirect(superseding)?.revision ?: 1
            oldRev + 1
        } else {
            1
        }

        val entity = InvoiceEntity(
            invoiceId = invoiceId,
            invoiceNumber = invoiceNumber,
            conflictAlternateNumber = existing?.conflictAlternateNumber ?: "",
            creatorUid = existing?.creatorUid ?: authUser.id,
            creatorName = existing?.creatorName?.ifBlank { authUser.name } ?: authUser.name.ifBlank { authUser.penName },
            creatorEmail = existing?.creatorEmail?.ifBlank { authUser.email } ?: authUser.email,
            creatorRoleSnapshot = existing?.creatorRoleSnapshot ?: authUser.role,
            invoiceClassification = classification.id,
            isOfficialOrganizationInvoice = canMarkOfficial,
            organizationInvoiceApproved = canMarkOfficial,
            approvedByAdminUid = if (canMarkOfficial) authUser.id else "",
            approvedByAdminEmail = if (canMarkOfficial) authUser.email else "",
            approvedAt = if (canMarkOfficial) now else 0L,
            category = input.category.id,
            status = targetStatus.id,
            paymentStatus = totals.paymentStatus.id,
            paymentMethod = input.paymentMethod.id,
            transactionReference = cleanTxRef,
            templateId = input.template.id,
            customerName = cleanCustomerName,
            customerPhone = cleanPhone,
            customerEmail = cleanEmail,
            customerAddress = cleanAddress,
            customerOrganization = cleanOrg,
            lineItemsJson = InvoiceLineItem.listToJsonString(cleanedItems),
            subtotalPaisa = totals.subtotalPaisa,
            discountPaisa = totals.discountPaisa,
            discountLabel = cleanDiscountLabel,
            extraChargesPaisa = totals.extraChargesPaisa,
            extraChargesLabel = cleanExtraLabel,
            taxPaisa = totals.taxPaisa,
            grandTotalPaisa = totals.grandTotalPaisa,
            paidAmountPaisa = totals.paidAmountPaisa,
            dueAmountPaisa = totals.dueAmountPaisa,
            amountInWordsBn = totals.amountInWordsBn,
            issueDateMillis = input.issueDateMillis.takeIf { it > 0L } ?: now,
            dueDateMillis = input.dueDateMillis.coerceAtLeast(0L),
            notes = cleanNotes,
            termsAndConditions = cleanTerms,
            cancelReason = "",
            cancelledByUid = "",
            cancelledAt = 0L,
            supersedesInvoiceId = superseding,
            revision = revision,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            lastSyncError = "",
            lastSyncedAt = existing?.lastSyncedAt ?: 0L,
            deviceId = existing?.deviceId?.ifBlank { deviceId } ?: deviceId,
            localPdfPath = existing?.localPdfPath ?: "",
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        invoiceDao.upsertInvoice(entity)

        when (targetStatus) {
            InvoiceStatus.ISSUED -> {
                appendWorkflowEvent(
                    invoiceId = entity.invoiceId,
                    action = "DIRECT_ISSUE",
                    fromStatus = existingStatus?.id ?: "NEW",
                    toStatus = InvoiceStatus.ISSUED.id,
                    reason = if (canMarkOfficial) "অফিশিয়াল সিলসহ সরাসরি জারি" else "সদস্য কর্তৃক সরাসরি জারি",
                    actor = authUser,
                    timestamp = now
                )
            }
            InvoiceStatus.PENDING -> {
                val isResubmit = existingStatus == InvoiceStatus.REVISION_REQUIRED
                val wfAction = if (isResubmit) "RESUBMIT_APPROVAL" else "SUBMIT_APPROVAL"
                val wfDetails = if (isResubmit) {
                    "সংশোধনের পর পুনরায় অনুমোদনের জন্য জমা (Rev #${entity.revision})"
                } else {
                    "এডমিন অনুমোদনের জন্য জমা (#${entity.invoiceNumber})"
                }
                appendWorkflowEvent(
                    invoiceId = entity.invoiceId,
                    action = wfAction,
                    fromStatus = existingStatus?.id ?: "NEW",
                    toStatus = InvoiceStatus.PENDING.id,
                    reason = wfDetails,
                    actor = authUser,
                    timestamp = now
                )
                logLocalWorkflowActionSafe(
                    actor = authUser,
                    actionType = if (isResubmit) "resubmit_invoice_approval" else "submit_invoice_approval",
                    targetId = entity.invoiceId,
                    details = wfDetails
                )
            }
            else -> {}
        }

        if (canMarkOfficial) {
            logAdminActionSafe(
                admin = authUser,
                actionType = "create_official_invoice",
                targetId = entity.invoiceId,
                details = "অফিশিয়াল ইনভয়েস #${entity.invoiceNumber} (${BengaliAmountInWords.formatInrFromPaisa(entity.grandTotalPaisa)})"
            )
        }

        val pushed = pushSingleInvoiceIfOnline(entity)
        Result.success(pushed)
    }

    suspend fun issueDraftInvoice(
        invoiceId: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েসটি খুঁজে পাওয়া যায়নি।"))

        if (existing.creatorUid != authUser.id && !authUser.isAdminUser()) {
            return@withContext Result.failure(SecurityException("অন্যের খসড়া ইনভয়েস জারি করার অনুমতি নেই।"))
        }
        if (existing.effectiveStatus() != InvoiceStatus.DRAFT) {
            return@withContext Result.failure(IllegalStateException("শুধুমাত্র খসড়া (Draft) ইনভয়েস জারি করা যায়।"))
        }
        if (existing.customerName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("জারি করার আগে গ্রাহকের নাম যুক্ত করুন।"))
        }
        val items = existing.parsedLineItems()
        if (items.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("জারি করার আগে কমপক্ষে একটি আইটেম যুক্ত করুন।"))
        }

        val now = System.currentTimeMillis()
        val issued = existing.copy(
            status = InvoiceStatus.ISSUED.id,
            issueDateMillis = existing.issueDateMillis.takeIf { it > 0L } ?: now,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(issued)
        appendWorkflowEvent(
            invoiceId = issued.invoiceId,
            action = "DIRECT_ISSUE",
            fromStatus = InvoiceStatus.DRAFT.id,
            toStatus = InvoiceStatus.ISSUED.id,
            reason = "খসড়া থেকে সরাসরি জারি",
            actor = authUser,
            timestamp = now
        )
        Result.success(pushSingleInvoiceIfOnline(issued))
    }

    suspend fun recordPaymentOnIssuedInvoice(
        invoiceId: String,
        additionalPaymentPaisa: Long,
        paymentMethod: InvoicePaymentMethod,
        transactionReference: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        if (additionalPaymentPaisa < 0L) {
            return@withContext Result.failure(IllegalArgumentException("পেমেন্টের পরিমাণ ঋণাত্মক হতে পারে না।"))
        }
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))

        val isOwner = existing.creatorUid == authUser.id
        val isAdmin = authUser.isAdminUser()
        if (!isOwner && !isAdmin) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের ইনভয়েসে পেমেন্ট আপডেট করার অনুমতি নেই।"))
        }
        if (existing.effectiveClassification() == InvoiceClassification.OFFICIAL_ORGANIZATION && !isAdmin) {
            return@withContext Result.failure(SecurityException("সংগঠনের অনুমোদিত ইনভয়েসের পেমেন্ট শুধুমাত্র এডমিন আপডেট করতে পারবেন।"))
        }
        if (existing.effectiveStatus() != InvoiceStatus.ISSUED) {
            return@withContext Result.failure(IllegalStateException("শুধুমাত্র জারিকৃত (Issued) ইনভয়েসে পেমেন্ট রেকর্ড করা যায়।"))
        }

        val newPaidPaisa = existing.paidAmountPaisa + additionalPaymentPaisa
        if (newPaidPaisa > existing.grandTotalPaisa && existing.grandTotalPaisa > 0L) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    "মোট প্রদেয় (${BengaliAmountInWords.formatInrFromPaisa(existing.grandTotalPaisa)}) এর চেয়ে বেশি অর্থ গ্রহণ করা যায় না।"
                )
            )
        }

        val recalc = InvoiceFinancialCalculator.calculate(
            items = existing.parsedLineItems(),
            rawDiscountPaisa = existing.discountPaisa,
            rawExtraChargesPaisa = existing.extraChargesPaisa,
            rawTaxPaisa = existing.taxPaisa,
            rawPaidAmountPaisa = newPaidPaisa,
            treatZeroGrandTotalAsPaid = true
        )

        val updated = existing.copy(
            paidAmountPaisa = recalc.paidAmountPaisa,
            dueAmountPaisa = recalc.dueAmountPaisa,
            paymentStatus = recalc.paymentStatus.id,
            paymentMethod = paymentMethod.id,
            transactionReference = sanitizeText(transactionReference, maxLen = 80).ifBlank { existing.transactionReference },
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = System.currentTimeMillis()
        )
        invoiceDao.upsertInvoice(updated)
        Result.success(pushSingleInvoiceIfOnline(updated))
    }

    suspend fun cancelInvoice(
        invoiceId: String,
        cancelReason: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val cleanReason = sanitizeText(cancelReason, maxLen = 300)
        if (cleanReason.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("ইনভয়েস বাতিলের সুস্পষ্ট কারণ (কমপক্ষে ৩ অক্ষর) উল্লেখ করা বাধ্যতামূলক।"))
        }

        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))

        val isOwner = existing.creatorUid == authUser.id
        val isAdmin = authUser.isAdminUser()
        if (!isOwner && !isAdmin) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের ইনভয়েস বাতিল করার অনুমতি নেই।"))
        }
        if (existing.effectiveClassification() == InvoiceClassification.OFFICIAL_ORGANIZATION && !isAdmin) {
            return@withContext Result.failure(SecurityException("অফিশিয়াল ইনভয়েস শুধুমাত্র এডমিন বাতিল করতে পারবেন।"))
        }
        if (existing.effectiveStatus() == InvoiceStatus.CANCELLED) {
            return@withContext Result.failure(IllegalStateException("এই ইনভয়েসটি ইতিমধ্যে বাতিল করা হয়েছে।"))
        }
        if (existing.effectiveStatus() == InvoiceStatus.REJECTED) {
            return@withContext Result.failure(IllegalStateException("প্রত্যাখ্যাত (Rejected) ইনভয়েস স্থায়ীভাবে Read-only; এটি আর পরিবর্তন বা বাতিল করা যাবে না।"))
        }

        val now = System.currentTimeMillis()
        val prevStatus = existing.effectiveStatus().id
        val cancelled = existing.copy(
            status = InvoiceStatus.CANCELLED.id,
            cancelReason = cleanReason,
            cancelledByUid = authUser.id,
            cancelledAt = now,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(cancelled)

        appendWorkflowEvent(
            invoiceId = cancelled.invoiceId,
            action = "CANCEL",
            fromStatus = prevStatus,
            toStatus = InvoiceStatus.CANCELLED.id,
            reason = cleanReason,
            actor = authUser,
            timestamp = now
        )

        if (isAdmin) {
            logAdminActionSafe(
                admin = authUser,
                actionType = "cancel_invoice",
                targetId = cancelled.invoiceId,
                details = "ইনভয়েস #${cancelled.effectiveDisplayInvoiceNumber()} বাতিল: $cleanReason"
            )
        } else {
            logLocalWorkflowActionSafe(
                actor = authUser,
                actionType = "cancel_invoice",
                targetId = cancelled.invoiceId,
                details = "ইনভয়েস #${cancelled.effectiveDisplayInvoiceNumber()} বাতিল: $cleanReason"
            )
        }

        Result.success(pushSingleInvoiceIfOnline(cancelled))
    }

    /**
     * Financial Safety Rule:
     * Issued / Cancelled invoices cannot be edited directly or deleted.
     * Instead, create a new editable Revision Draft linked via `supersedesInvoiceId`.
     */
    suspend fun createAuditableRevisionDraft(
        sourceInvoiceId: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val source = invoiceDao.getInvoiceByIdDirect(sourceInvoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("মূল ইনভয়েস খুঁজে পাওয়া যায়নি।"))

        if (source.creatorUid != authUser.id && !authUser.isAdminUser()) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের ইনভয়েসের সংশোধন তৈরি করার অনুমতি নেই।"))
        }

        val now = System.currentTimeMillis()
        val newId = UUID.randomUUID().toString()
        val newNumber = generateNextInvoiceNumber()

        val revDraft = source.copy(
            invoiceId = newId,
            invoiceNumber = newNumber,
            conflictAlternateNumber = "",
            status = InvoiceStatus.DRAFT.id,
            isOfficialOrganizationInvoice = false,
            organizationInvoiceApproved = false,
            approvedByAdminUid = "",
            approvedByAdminEmail = "",
            approvedAt = 0L,
            invoiceClassification = InvoiceClassification.MEMBER_GENERATED.id,
            cancelReason = "",
            cancelledByUid = "",
            cancelledAt = 0L,
            supersedesInvoiceId = source.invoiceId,
            revision = source.revision + 1,
            syncStatus = InvoiceSyncStatus.LOCAL_ONLY.id,
            lastSyncError = "",
            localPdfPath = "",
            createdAt = now,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(revDraft)
        val revNote = "মূল ইনভয়েস #${source.effectiveDisplayInvoiceNumber()} থেকে Rev #${revDraft.revision} (#${revDraft.invoiceNumber}) তৈরি"
        appendWorkflowEvent(
            invoiceId = source.invoiceId,
            action = "REVISION_DRAFT",
            fromStatus = source.effectiveStatus().id,
            toStatus = source.effectiveStatus().id,
            reason = revNote,
            actor = authUser,
            timestamp = now
        )
        appendWorkflowEvent(
            invoiceId = revDraft.invoiceId,
            action = "REVISION_DRAFT",
            fromStatus = source.effectiveStatus().id,
            toStatus = InvoiceStatus.DRAFT.id,
            reason = revNote,
            actor = authUser,
            timestamp = now
        )
        logLocalWorkflowActionSafe(
            actor = authUser,
            actionType = "create_revision_draft",
            targetId = revDraft.invoiceId,
            details = revNote
        )
        Result.success(revDraft)
    }

    suspend fun submitInvoiceForApproval(
        invoiceId: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েসটি খুঁজে পাওয়া যায়নি।"))

        if (existing.creatorUid != authUser.id && !authUser.isAdminUser()) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের ইনভয়েস অনুমোদনের জন্য জমা দেওয়া যাবে না।"))
        }
        val currentStatus = existing.effectiveStatus()
        if (currentStatus != InvoiceStatus.DRAFT && currentStatus != InvoiceStatus.REVISION_REQUIRED) {
            return@withContext Result.failure(
                IllegalStateException("শুধুমাত্র খসড়া (Draft) বা সংশোধন প্রয়োজন (Revision Required) ইনভয়েস অনুমোদনের জন্য জমা দেওয়া যায়।")
            )
        }
        if (existing.customerName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("জমা দেওয়ার আগে গ্রাহকের নাম যুক্ত করুন।"))
        }
        val items = existing.parsedLineItems()
        if (items.isEmpty() || items.all { it.title.isBlank() }) {
            return@withContext Result.failure(IllegalArgumentException("জমা দেওয়ার আগে কমপক্ষে একটি বৈধ আইটেম যুক্ত করুন।"))
        }

        val now = System.currentTimeMillis()
        val isResubmit = currentStatus == InvoiceStatus.REVISION_REQUIRED
        val nextRev = if (isResubmit) existing.revision + 1 else existing.revision
        val submitted = existing.copy(
            status = InvoiceStatus.PENDING.id,
            revision = nextRev,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(submitted)

        val details = if (isResubmit) {
            "সংশোধনের পর পুনরায় অনুমোদনের জন্য জমা (Rev #$nextRev)"
        } else {
            "এডমিন অনুমোদনের জন্য জমা (#${submitted.effectiveDisplayInvoiceNumber()})"
        }
        appendWorkflowEvent(
            invoiceId = submitted.invoiceId,
            action = if (isResubmit) "RESUBMIT_APPROVAL" else "SUBMIT_APPROVAL",
            fromStatus = currentStatus.id,
            toStatus = InvoiceStatus.PENDING.id,
            reason = details,
            actor = authUser,
            timestamp = now
        )
        logLocalWorkflowActionSafe(
            actor = authUser,
            actionType = if (isResubmit) "resubmit_invoice_approval" else "submit_invoice_approval",
            targetId = submitted.invoiceId,
            details = details
        )

        Result.success(pushSingleInvoiceIfOnline(submitted))
    }

    suspend fun approvePendingInvoice(
        invoiceId: String,
        grantOfficialSeal: Boolean = false,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        if (!authUser.isAdminUser()) {
            return@withContext Result.failure(
                SecurityException("নিরাপত্তা ব্লক: ইনভয়েস অনুমোদন (Approve) শুধুমাত্র অনুমোদিত এডমিন করতে পারবেন।")
            )
        }

        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))
        if (existing.effectiveStatus() != InvoiceStatus.PENDING) {
            return@withContext Result.failure(
                IllegalStateException("শুধুমাত্র অনুমোদনের অপেক্ষায় (Pending) থাকা ইনভয়েস অনুমোদন করা যায়।")
            )
        }
        if (existing.customerName.isBlank() || existing.parsedLineItems().isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("অসম্পূর্ণ ইনভয়েস অনুমোদন করা যাবে না।"))
        }

        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = InvoiceStatus.ISSUED.id,
            issueDateMillis = existing.issueDateMillis.takeIf { it > 0L } ?: now,
            invoiceClassification = if (grantOfficialSeal) {
                InvoiceClassification.OFFICIAL_ORGANIZATION.id
            } else {
                existing.invoiceClassification
            },
            isOfficialOrganizationInvoice = if (grantOfficialSeal) true else existing.isOfficialOrganizationInvoice,
            organizationInvoiceApproved = if (grantOfficialSeal) true else existing.organizationInvoiceApproved,
            approvedByAdminUid = authUser.id,
            approvedByAdminEmail = authUser.email,
            approvedAt = now,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(updated)

        val reasonMsg = if (grantOfficialSeal) {
            "এডমিন কর্তৃক অফিশিয়াল সিলসহ অনুমোদিত ও জারি"
        } else {
            "এডমিন কর্তৃক যাচাই ও অনুমোদিত (Issued)"
        }
        appendWorkflowEvent(
            invoiceId = updated.invoiceId,
            action = "APPROVE",
            fromStatus = InvoiceStatus.PENDING.id,
            toStatus = InvoiceStatus.ISSUED.id,
            reason = reasonMsg,
            actor = authUser,
            timestamp = now
        )
        logAdminActionSafe(
            admin = authUser,
            actionType = "approve_invoice",
            targetId = updated.invoiceId,
            details = "ইনভয়েস #${updated.effectiveDisplayInvoiceNumber()} অনুমোদিত (${BengaliAmountInWords.formatInrFromPaisa(updated.grandTotalPaisa)})"
        )

        Result.success(pushSingleInvoiceIfOnline(updated))
    }

    suspend fun rejectPendingInvoice(
        invoiceId: String,
        rejectReason: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        if (!authUser.isAdminUser()) {
            return@withContext Result.failure(
                SecurityException("নিরাপত্তা ব্লক: ইনভয়েস প্রত্যাখ্যান (Reject) শুধুমাত্র অনুমোদিত এডমিন করতে পারবেন।")
            )
        }
        val cleanReason = sanitizeText(rejectReason, maxLen = 300)
        if (cleanReason.length < 3) {
            return@withContext Result.failure(
                IllegalArgumentException("ইনভয়েস প্রত্যাখ্যানের সুস্পষ্ট কারণ (কমপক্ষে ৩ অক্ষর) উল্লেখ করা বাধ্যতামূলক।")
            )
        }

        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))
        if (existing.effectiveStatus() != InvoiceStatus.PENDING) {
            return@withContext Result.failure(
                IllegalStateException("শুধুমাত্র অনুমোদনের অপেক্ষায় (Pending) থাকা ইনভয়েস প্রত্যাখ্যান করা যায়।")
            )
        }

        val now = System.currentTimeMillis()
        val rejected = existing.copy(
            status = InvoiceStatus.REJECTED.id,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(rejected)

        appendWorkflowEvent(
            invoiceId = rejected.invoiceId,
            action = "REJECT",
            fromStatus = InvoiceStatus.PENDING.id,
            toStatus = InvoiceStatus.REJECTED.id,
            reason = cleanReason,
            actor = authUser,
            timestamp = now
        )
        logAdminActionSafe(
            admin = authUser,
            actionType = "reject_invoice",
            targetId = rejected.invoiceId,
            details = "ইনভয়েস #${rejected.effectiveDisplayInvoiceNumber()} প্রত্যাখ্যাত: $cleanReason"
        )

        Result.success(pushSingleInvoiceIfOnline(rejected))
    }

    suspend fun requestInvoiceRevision(
        invoiceId: String,
        revisionReason: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        if (!authUser.isAdminUser()) {
            return@withContext Result.failure(
                SecurityException("নিরাপত্তা ব্লক: সংশোধনের জন্য ফেরত (Revision Required) শুধুমাত্র এডমিন দিতে পারবেন।")
            )
        }
        val cleanReason = sanitizeText(revisionReason, maxLen = 300)
        if (cleanReason.length < 3) {
            return@withContext Result.failure(
                IllegalArgumentException("সংশোধনের সুস্পষ্ট নির্দেশনা (কমপক্ষে ৩ অক্ষর) উল্লেখ করা বাধ্যতামূলক।")
            )
        }

        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))
        if (existing.effectiveStatus() != InvoiceStatus.PENDING) {
            return@withContext Result.failure(
                IllegalStateException("শুধুমাত্র অনুমোদনের অপেক্ষায় (Pending) থাকা ইনভয়েস সংশোধনের জন্য ফেরত পাঠানো যায়।")
            )
        }

        val now = System.currentTimeMillis()
        val revisionRequired = existing.copy(
            status = InvoiceStatus.REVISION_REQUIRED.id,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(revisionRequired)

        appendWorkflowEvent(
            invoiceId = revisionRequired.invoiceId,
            action = "REVISION_REQUIRED",
            fromStatus = InvoiceStatus.PENDING.id,
            toStatus = InvoiceStatus.REVISION_REQUIRED.id,
            reason = cleanReason,
            actor = authUser,
            timestamp = now
        )
        logAdminActionSafe(
            admin = authUser,
            actionType = "request_invoice_revision",
            targetId = revisionRequired.invoiceId,
            details = "ইনভয়েস #${revisionRequired.effectiveDisplayInvoiceNumber()} সংশোধন প্রয়োজন: $cleanReason"
        )

        Result.success(pushSingleInvoiceIfOnline(revisionRequired))
    }

    suspend fun getWorkflowHistory(invoiceId: String): List<InvoiceWorkflowEvent> = withContext(Dispatchers.IO) {
        val stored = InvoiceWorkflowEvent.listFromJsonString(getWorkflowHistoryJson(invoiceId)).toMutableList()
        val daoActions = runCatching {
            adminActionDao.getActionsForTargetDirect(invoiceId, "invoice")
        }.getOrDefault(emptyList())

        for (act in daoActions) {
            val alreadyTracked = stored.any {
                kotlin.math.abs(it.timestamp - act.createdAt) < 2000L &&
                    (it.reason.contains(act.details) || act.details.contains(it.reason.ifBlank { "___" }))
            }
            if (!alreadyTracked) {
                val mappedAction = when (act.actionType) {
                    "approve_invoice" -> "APPROVE"
                    "approve_official_invoice", "create_official_invoice" -> "APPROVE_OFFICIAL_SEAL"
                    "reject_invoice" -> "REJECT"
                    "request_invoice_revision" -> "REVISION_REQUIRED"
                    "cancel_invoice" -> "CANCEL"
                    "create_revision_draft" -> "REVISION_DRAFT"
                    "resubmit_invoice_approval" -> "RESUBMIT_APPROVAL"
                    "submit_invoice_approval" -> "SUBMIT_APPROVAL"
                    else -> act.actionType
                }
                stored.add(
                    InvoiceWorkflowEvent(
                        id = act.id,
                        action = mappedAction,
                        reason = act.details,
                        actorUid = act.adminUid,
                        actorEmail = act.adminEmail,
                        timestamp = act.createdAt
                    )
                )
            }
        }
        stored.sortedByDescending { it.timestamp }
    }

    suspend fun approveOfficialOrganizationInvoice(
        invoiceId: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        if (!authUser.isAdminUser()) {
            return@withContext Result.failure(
                SecurityException("নিরাপত্তা ব্লক: অফিশিয়াল অর্গানাইজেশন সিল শুধুমাত্র অনুমোদিত এডমিন দিতে পারবেন।")
            )
        }

        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))
        val prevStatus = existing.effectiveStatus()
        if (prevStatus == InvoiceStatus.CANCELLED || prevStatus == InvoiceStatus.REJECTED || prevStatus == InvoiceStatus.REVISION_REQUIRED) {
            return@withContext Result.failure(IllegalStateException("বাতিলকৃত, প্রত্যাখ্যাত বা সংশোধনাধীন ইনভয়েসে অফিশিয়াল সিল দেওয়া যায় না।"))
        }

        val now = System.currentTimeMillis()
        val promotedStatus = if (prevStatus == InvoiceStatus.DRAFT || prevStatus == InvoiceStatus.PENDING) {
            InvoiceStatus.ISSUED.id
        } else {
            existing.status
        }

        val updated = existing.copy(
            status = promotedStatus,
            invoiceClassification = InvoiceClassification.OFFICIAL_ORGANIZATION.id,
            isOfficialOrganizationInvoice = true,
            organizationInvoiceApproved = true,
            approvedByAdminUid = authUser.id,
            approvedByAdminEmail = authUser.email,
            approvedAt = now,
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            updatedAt = now
        )
        invoiceDao.upsertInvoice(updated)

        appendWorkflowEvent(
            invoiceId = updated.invoiceId,
            action = "APPROVE_OFFICIAL_SEAL",
            fromStatus = prevStatus.id,
            toStatus = promotedStatus,
            reason = "অফিশিয়াল অর্গানাইজেশন সিল অনুমোদন",
            actor = authUser,
            timestamp = now
        )

        logAdminActionSafe(
            admin = authUser,
            actionType = "approve_official_invoice",
            targetId = updated.invoiceId,
            details = "অফিশিয়াল ইনভয়েস অনুমোদন #${updated.effectiveDisplayInvoiceNumber()} (${BengaliAmountInWords.formatInrFromPaisa(updated.grandTotalPaisa)})"
        )

        Result.success(pushSingleInvoiceIfOnline(updated))
    }

    /**
     * Hard delete is strictly blocked for ISSUED or CANCELLED invoices!
     * Only the creator (or Admin) can delete an un-issued DRAFT.
     */
    suspend fun deleteDraftInvoice(
        invoiceId: String,
        actor: User?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েসটি পাওয়া যায়নি।"))

        if (existing.creatorUid != authUser.id && !authUser.isAdminUser()) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের খসড়া মুছে ফেলার অনুমতি নেই।"))
        }
        if (existing.effectiveStatus() != InvoiceStatus.DRAFT) {
            return@withContext Result.failure(
                IllegalStateException("নিরাপত্তা ও অডিট নিয়ম: জারিকৃত বা বাতিলকৃত ইনভয়েস স্থায়ীভাবে মুছে ফেলা নিষিদ্ধ। প্রয়োজনে বাতিল (Cancel) করুন।")
            )
        }

        val deletedRows = if (authUser.isAdminUser()) {
            invoiceDao.deleteDraftAsAdmin(invoiceId)
        } else {
            invoiceDao.deleteDraftForCreator(invoiceId, authUser.id)
        }
        if (deletedRows <= 0) {
            return@withContext Result.failure(IllegalStateException("খসড়া ইনভয়েস মুছে ফেলা যায়নি।"))
        }

        // Clean up remote draft doc if previously synced
        try {
            firestoreProvider()?.collection(COLLECTION_INVOICES)?.document(invoiceId)?.delete()
        } catch (_: Throwable) {
        }

        Result.success(Unit)
    }

    suspend fun getInvoiceForActor(invoiceId: String, actor: User?): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val found = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েসটি পাওয়া যায়নি।"))
        if (!authUser.isAdminUser() && found.creatorUid != authUser.id) {
            return@withContext Result.failure(SecurityException("নিরাপত্তা ব্লক: অন্য সদস্যের ইনভয়েস দেখার অনুমতি নেই।"))
        }
        Result.success(found)
    }

    suspend fun resolveNumberConflictWithNewNumber(
        invoiceId: String,
        actor: User?
    ): Result<InvoiceEntity> = withContext(Dispatchers.IO) {
        val authUser = requireAuthenticated(actor).getOrElse { return@withContext Result.failure(it) }
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId)
            ?: return@withContext Result.failure(IllegalArgumentException("ইনভয়েস পাওয়া যায়নি।"))
        if (existing.creatorUid != authUser.id && !authUser.isAdminUser()) {
            return@withContext Result.failure(SecurityException("অন্য সদস্যের কনফ্লিক্ট সমাধান করার অনুমতি নেই।"))
        }

        val freshNumber = generateNextInvoiceNumber()
        val resolved = existing.copy(
            invoiceNumber = freshNumber,
            conflictAlternateNumber = "",
            syncStatus = InvoiceSyncStatus.PENDING_SYNC.id,
            lastSyncError = "",
            updatedAt = System.currentTimeMillis()
        )
        invoiceDao.upsertInvoice(resolved)
        Result.success(pushSingleInvoiceIfOnline(resolved))
    }

    suspend fun updateLocalPdfPath(invoiceId: String, path: String) = withContext(Dispatchers.IO) {
        val existing = invoiceDao.getInvoiceByIdDirect(invoiceId) ?: return@withContext
        invoiceDao.upsertInvoice(existing.copy(localPdfPath = path))
    }

    // =========================================================================
    // SPARK-PLAN OFFLINE-FIRST SYNC & COLLISION DETECTION
    // =========================================================================

    suspend fun syncInvoicesForUser(actor: User?): InvoiceSyncReport = withContext(Dispatchers.IO) {
        val authUser = actor?.takeIf { it.id.isNotBlank() }
            ?: return@withContext InvoiceSyncReport(messageBn = "সিঙ্ক করার জন্য লগইন প্রয়োজন।")

        val fs = firestoreProvider()
            ?: return@withContext InvoiceSyncReport(messageBn = "ফায়ারস্টোর উপলব্ধ নেই; অফলাইন মোডে সংরক্ষিত আছে।")

        if (_isSyncing.value) {
            return@withContext _lastSyncReport.value ?: InvoiceSyncReport(messageBn = "সিঙ্ক প্রক্রিয়া চলছে...")
        }

        _isSyncing.value = true
        var pushed = 0
        var pulled = 0
        var conflicts = 0
        var failed = 0
        var rulesBlocked = false

        try {
            // 1. Push pending local invoices
            val pending = if (authUser.isAdminUser()) {
                invoiceDao.getAllPendingSyncInvoices()
            } else {
                invoiceDao.getPendingSyncInvoicesForCreator(authUser.id)
            }

            for (item in pending) {
                val res = pushSingleInvoiceInternal(fs, item, isAdmin = authUser.isAdminUser())
                when (res.effectiveSyncStatus()) {
                    InvoiceSyncStatus.SYNCED -> pushed++
                    InvoiceSyncStatus.CONFLICT -> conflicts++
                    InvoiceSyncStatus.SYNC_FAILED -> {
                        failed++
                        if (res.lastSyncError.contains("PERMISSION_DENIED", ignoreCase = true)) {
                            rulesBlocked = true
                        }
                    }
                    else -> {}
                }
            }

            // 2. Pull paginated remote records (Spark Plan read efficiency)
            val query: Query = if (authUser.isAdminUser()) {
                fs.collection(COLLECTION_INVOICES)
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .limit(DEFAULT_PAGE_SIZE)
            } else {
                fs.collection(COLLECTION_INVOICES)
                    .whereEqualTo("creatorUid", authUser.id)
                    .limit(DEFAULT_PAGE_SIZE)
            }

            val snap = Tasks.await(query.get(), FIRESTORE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            val allLocal = if (authUser.isAdminUser()) {
                invoiceDao.getAllInvoicesDirect()
            } else {
                invoiceDao.getInvoicesForCreatorDirect(authUser.id)
            }
            val localById = allLocal.associateBy { it.invoiceId }.toMutableMap()

            for (doc in snap.documents) {
                val data = doc.data ?: continue
                val remote = InvoiceEntity.fromFirestoreMap(doc.id, data)
                if (!authUser.isAdminUser() && remote.creatorUid != authUser.id) continue
                mergeRemoteWorkflowHistory(remote.invoiceId, data["workflowHistoryJson"] as? String)

                val localExisting = localById[remote.invoiceId]
                if (localExisting == null) {
                    // Check invoiceNumber collision with another local invoiceId
                    val sameNumOther = invoiceDao.getInvoicesByNumberDirect(remote.invoiceNumber)
                        .firstOrNull { it.invoiceId != remote.invoiceId }
                    if (sameNumOther != null && remote.conflictAlternateNumber.isBlank()) {
                        val safeAlt = "${remote.invoiceNumber}-R${remote.deviceId.takeLast(3).ifBlank { "1" }}"
                        val flagged = remote.copy(
                            conflictAlternateNumber = safeAlt,
                            syncStatus = InvoiceSyncStatus.CONFLICT.id,
                            lastSyncError = "একই ইনভয়েস নম্বর (${remote.invoiceNumber}) অন্য একটি রেকর্ডের সাথে মিলে গেছে।"
                        )
                        invoiceDao.upsertInvoice(flagged)
                        conflicts++
                    } else {
                        invoiceDao.upsertInvoice(remote)
                        pulled++
                    }
                } else {
                    val localPending = localExisting.effectiveSyncStatus() in setOf(
                        InvoiceSyncStatus.LOCAL_ONLY,
                        InvoiceSyncStatus.PENDING_SYNC,
                        InvoiceSyncStatus.SYNC_FAILED
                    )
                    if (!localPending && remote.updatedAt > localExisting.updatedAt) {
                        invoiceDao.upsertInvoice(remote.copy(localPdfPath = localExisting.localPdfPath))
                        pulled++
                    }
                }
            }

            val msg = when {
                rulesBlocked -> "লোকাল সেভ সম্পন্ন; তবে ক্লাউড ফায়ারস্টোর নিয়ম (firestore.rules) অনুমোদন বাকি থাকায় সিঙ্ক স্থগিত আছে।"
                conflicts > 0 -> "সিঙ্ক সম্পন্ন (${pushed}টি আপলোড, ${pulled}টি ডাউনলোড), ${conflicts}টি নম্বর কনফ্লিক্ট পাওয়া গেছে।"
                failed > 0 -> "অংশিক সিঙ্ক সম্পন্ন (${pushed}টি আপলোড, ${failed}টি ব্যর্থ — ইন্টারনেট যাচাই করুন)।"
                else -> "ক্লাউড সিঙ্ক সফল (${pushed}টি আপলোড, ${pulled}টি ডাউনলোড)।"
            }
            InvoiceSyncReport(pushed, pulled, conflicts, failed, rulesBlocked, msg).also {
                _lastSyncReport.value = it
            }
        } catch (e: Throwable) {
            val isPerm = isPermissionDeniedError(e)
            val msg = if (isPerm) {
                "লোকাল অফলাইন সেভ নিরাপদ আছে। ক্লাউড সিঙ্কের জন্য 'firestore.rules' অনুমোদন ও ডিপ্লয় প্রয়োজন।"
            } else {
                "অফলাইন মোড সক্রিয়: ডেটা লোকাল ডিভাইসে সংরক্ষিত আছে।"
            }
            InvoiceSyncReport(
                pushedCount = pushed,
                pulledCount = pulled,
                conflictCount = conflicts,
                failedCount = failed + 1,
                blockedByRules = isPerm,
                messageBn = msg
            ).also { _lastSyncReport.value = it }
        } finally {
            _isSyncing.value = false
        }
    }

    private suspend fun pushSingleInvoiceIfOnline(entity: InvoiceEntity): InvoiceEntity {
        val fs = firestoreProvider() ?: return entity.copy(syncStatus = InvoiceSyncStatus.LOCAL_ONLY.id)
        if (!checkCurrentNetworkAvailable()) {
            val offlineMarked = entity.copy(syncStatus = InvoiceSyncStatus.LOCAL_ONLY.id)
            invoiceDao.upsertInvoice(offlineMarked)
            return offlineMarked
        }
        return pushSingleInvoiceInternal(fs, entity)
    }

    private suspend fun pushSingleInvoiceInternal(
        fs: FirebaseFirestore,
        entity: InvoiceEntity,
        isAdmin: Boolean = _activeUser.value?.isAdminUser() == true
    ): InvoiceEntity {
        return try {
            // C03: Scope remote number collision query to match firestore.rules without requiring a composite index.
            // Admins can query org-wide by invoiceNumber; non-admin members query only their own creatorUid documents.
            val foreignCollision = if (isAdmin) {
                val dupQuery = fs.collection(COLLECTION_INVOICES)
                    .whereEqualTo("invoiceNumber", entity.invoiceNumber)
                    .limit(3)
                val dupSnap = Tasks.await(dupQuery.get(), FIRESTORE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                dupSnap.documents.any { it.id != entity.invoiceId }
            } else {
                val ownQuery = fs.collection(COLLECTION_INVOICES)
                    .whereEqualTo("creatorUid", entity.creatorUid)
                val ownSnap = Tasks.await(ownQuery.get(), FIRESTORE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                ownSnap.documents.any { doc ->
                    doc.id != entity.invoiceId && doc.getString("invoiceNumber") == entity.invoiceNumber
                }
            }

            val targetEntity = if (foreignCollision && entity.conflictAlternateNumber.isBlank()) {
                val nextSeqNo = generateNextInvoiceNumber()
                entity.copy(
                    conflictAlternateNumber = nextSeqNo,
                    syncStatus = InvoiceSyncStatus.CONFLICT.id,
                    lastSyncError = "অন্য ডিভাইসে ${entity.invoiceNumber} নম্বরটি ব্যবহৃত হয়েছে; অস্থায়ী নম্বর $nextSeqNo নির্ধারণ করা হয়েছে।"
                )
            } else {
                entity
            }

            val historyJson = getWorkflowHistoryJson(targetEntity.invoiceId)
            Tasks.await(
                fs.collection(COLLECTION_INVOICES)
                    .document(targetEntity.invoiceId)
                    .set(targetEntity.toFirestoreMap(historyJson), SetOptions.merge()),
                FIRESTORE_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
            )

            val finalEntity = if (targetEntity.effectiveSyncStatus() == InvoiceSyncStatus.CONFLICT) {
                targetEntity.copy(lastSyncedAt = System.currentTimeMillis())
            } else {
                targetEntity.copy(
                    syncStatus = InvoiceSyncStatus.SYNCED.id,
                    lastSyncError = "",
                    lastSyncedAt = System.currentTimeMillis()
                )
            }
            invoiceDao.upsertInvoice(finalEntity)
            finalEntity
        } catch (e: Throwable) {
            val permDenied = isPermissionDeniedError(e)
            val errMsg = if (permDenied) {
                "PERMISSION_DENIED: firestore.rules অনুমোদন বাকি আছে"
            } else {
                e.localizedMessage ?: "নেটওয়ার্ক অনুপলব্ধ"
            }
            val failedEntity = entity.copy(
                syncStatus = InvoiceSyncStatus.SYNC_FAILED.id,
                lastSyncError = errMsg
            )
            invoiceDao.upsertInvoice(failedEntity)
            failedEntity
        }
    }

    // =========================================================================
    // DASHBOARD SUMMARY, REPORTS, SEARCH & FILTER ENGINE
    // =========================================================================

    fun computeSummary(invoices: List<InvoiceEntity>): InvoiceDashboardSummary {
        var totalInvoiced = 0L
        var totalCollected = 0L
        var totalDue = 0L
        var paid = 0
        var partial = 0
        var unpaid = 0
        var draft = 0
        var pendingApproval = 0
        var issued = 0
        var revisionRequired = 0
        var rejected = 0
        var cancelled = 0
        var pendingSync = 0
        var conflicts = 0

        for (inv in invoices) {
            val st = inv.effectiveStatus()
            when (st) {
                InvoiceStatus.DRAFT -> draft++
                InvoiceStatus.PENDING -> pendingApproval++
                InvoiceStatus.ISSUED -> issued++
                InvoiceStatus.REVISION_REQUIRED -> revisionRequired++
                InvoiceStatus.REJECTED -> rejected++
                InvoiceStatus.CANCELLED -> cancelled++
            }
            when (inv.effectiveSyncStatus()) {
                InvoiceSyncStatus.LOCAL_ONLY,
                InvoiceSyncStatus.PENDING_SYNC,
                InvoiceSyncStatus.SYNC_FAILED -> pendingSync++
                InvoiceSyncStatus.CONFLICT -> conflicts++
                InvoiceSyncStatus.SYNCED -> {}
            }

            // Cancelled & Rejected invoices remain permanently in history/count but are excluded from active receivable/revenue totals
            if (st != InvoiceStatus.CANCELLED && st != InvoiceStatus.REJECTED) {
                totalInvoiced += inv.grandTotalPaisa.coerceAtLeast(0L)
                totalCollected += inv.paidAmountPaisa.coerceAtLeast(0L)
                totalDue += inv.dueAmountPaisa.coerceAtLeast(0L)
                when (inv.effectivePaymentStatus()) {
                    InvoicePaymentStatus.PAID -> paid++
                    InvoicePaymentStatus.PARTIAL -> partial++
                    InvoicePaymentStatus.UNPAID -> unpaid++
                }
            }
        }

        return InvoiceDashboardSummary(
            totalInvoicesCount = invoices.size,
            totalInvoicedPaisa = totalInvoiced,
            totalCollectedPaisa = totalCollected,
            totalDuePaisa = totalDue,
            paidCount = paid,
            partialCount = partial,
            unpaidCount = unpaid,
            draftCount = draft,
            issuedCount = issued,
            cancelledCount = cancelled,
            pendingSyncCount = pendingSync,
            conflictCount = conflicts,
            pendingApprovalCount = pendingApproval,
            rejectedCount = rejected,
            revisionRequiredCount = revisionRequired
        )
    }

    fun computeCategoryReports(invoices: List<InvoiceEntity>): List<InvoiceCategoryReportRow> {
        val activeInvoices = invoices.filter {
            val st = it.effectiveStatus()
            st != InvoiceStatus.CANCELLED && st != InvoiceStatus.REJECTED
        }
        return InvoiceCategory.entries.map { cat ->
            val matching = activeInvoices.filter { it.effectiveCategory() == cat }
            InvoiceCategoryReportRow(
                category = cat,
                invoiceCount = matching.size,
                totalInvoicedPaisa = matching.sumOf { it.grandTotalPaisa.coerceAtLeast(0L) },
                totalCollectedPaisa = matching.sumOf { it.paidAmountPaisa.coerceAtLeast(0L) },
                totalDuePaisa = matching.sumOf { it.dueAmountPaisa.coerceAtLeast(0L) }
            )
        }
    }

    fun filterAndSortInvoices(
        invoices: List<InvoiceEntity>,
        criteria: InvoiceFilterCriteria,
        nowMillis: Long = System.currentTimeMillis()
    ): List<InvoiceEntity> {
        val query = criteria.searchQuery.trim().lowercase(Locale.getDefault())
        val (rangeStart, rangeEnd) = resolveDateBounds(criteria.dateRangeFilter, criteria.customStartMillis, criteria.customEndMillis, nowMillis)

        val filtered = invoices.filter { inv ->
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                inv.invoiceNumber.lowercase(Locale.getDefault()).contains(query) ||
                    inv.conflictAlternateNumber.lowercase(Locale.getDefault()).contains(query) ||
                    inv.customerName.lowercase(Locale.getDefault()).contains(query) ||
                    inv.customerPhone.lowercase(Locale.getDefault()).contains(query) ||
                    inv.customerOrganization.lowercase(Locale.getDefault()).contains(query) ||
                    inv.creatorName.lowercase(Locale.getDefault()).contains(query) ||
                    inv.effectiveCategory().labelBn.lowercase(Locale.getDefault()).contains(query)
            }
            val matchesCategory = criteria.categoryFilter == null || inv.effectiveCategory() == criteria.categoryFilter
            val matchesStatus = criteria.statusFilter == null || inv.effectiveStatus() == criteria.statusFilter
            val matchesPayStatus = criteria.paymentStatusFilter == null || inv.effectivePaymentStatus() == criteria.paymentStatusFilter
            val matchesSyncStatus = criteria.syncStatusFilter == null || inv.effectiveSyncStatus() == criteria.syncStatusFilter
            val matchesClassification = criteria.classificationFilter == null || inv.effectiveClassification() == criteria.classificationFilter
            val matchesMember = criteria.memberUidFilter.isBlank() || inv.creatorUid == criteria.memberUidFilter
            val dateToCompare = inv.issueDateMillis.takeIf { it > 0L } ?: inv.createdAt
            val matchesDate = (rangeStart <= 0L || dateToCompare >= rangeStart) &&
                (rangeEnd <= 0L || dateToCompare <= rangeEnd)

            matchesQuery && matchesCategory && matchesStatus && matchesPayStatus &&
                matchesSyncStatus && matchesClassification && matchesMember && matchesDate
        }

        return when (criteria.sortOption) {
            InvoiceSortOption.NEWEST_FIRST -> filtered.sortedByDescending { it.updatedAt.coerceAtLeast(it.createdAt) }
            InvoiceSortOption.OLDEST_FIRST -> filtered.sortedBy { it.createdAt }
            InvoiceSortOption.HIGHEST_AMOUNT -> filtered.sortedByDescending { it.grandTotalPaisa }
            InvoiceSortOption.LOWEST_AMOUNT -> filtered.sortedBy { it.grandTotalPaisa }
        }
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private fun requireAuthenticated(actor: User?): Result<User> {
        return if (actor == null || actor.id.isBlank()) {
            Result.failure(SecurityException("ইনভয়েস মেকার ব্যবহার করতে অনুগ্রহ করে লগইন করুন।"))
        } else {
            Result.success(actor)
        }
    }

    suspend fun generateNextInvoiceNumber(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val prefix = "ICC-$year-"
        val existingNumbers = invoiceDao.getInvoiceNumbersMatching("$prefix%")

        return synchronized(numberLock) {
            val dbMax = existingNumbers.mapNotNull { num ->
                num.removePrefix(prefix).takeWhile { it.isDigit() }.toIntOrNull()
            }.maxOrNull() ?: 0
            val prefKey = "$PREF_SEQ_PREFIX$year"
            val storedMax = prefs.getInt(prefKey, 0)
            val next = maxOf(dbMax, storedMax) + 1
            prefs.edit().putInt(prefKey, next).apply()
            "$prefix${next.toString().padStart(4, '0')}"
        }
    }

    private fun resolveDateBounds(
        filter: InvoiceDateRangeFilter,
        customStart: Long,
        customEnd: Long,
        nowMillis: Long
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return when (filter) {
            InvoiceDateRangeFilter.ALL -> 0L to 0L
            InvoiceDateRangeFilter.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to nowMillis
            }
            InvoiceDateRangeFilter.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to nowMillis
            }
            InvoiceDateRangeFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to nowMillis
            }
            InvoiceDateRangeFilter.CUSTOM -> customStart to customEnd
        }
    }

    private fun getWorkflowHistoryJson(invoiceId: String): String {
        return prefs.getString("$PREF_WORKFLOW_HISTORY_PREFIX$invoiceId", "") ?: ""
    }

    private fun appendWorkflowEvent(
        invoiceId: String,
        action: String,
        fromStatus: String,
        toStatus: String,
        reason: String,
        actor: User,
        timestamp: Long = System.currentTimeMillis()
    ) {
        synchronized(numberLock) {
            val current = InvoiceWorkflowEvent.listFromJsonString(getWorkflowHistoryJson(invoiceId)).toMutableList()
            current.add(
                InvoiceWorkflowEvent(
                    action = action,
                    fromStatus = fromStatus,
                    toStatus = toStatus,
                    reason = reason,
                    actorUid = actor.id,
                    actorName = actor.name.ifBlank { actor.penName },
                    actorEmail = actor.email,
                    actorRole = actor.role,
                    timestamp = timestamp
                )
            )
            val trimmed = if (current.size > 50) current.takeLast(50) else current
            prefs.edit()
                .putString("$PREF_WORKFLOW_HISTORY_PREFIX$invoiceId", InvoiceWorkflowEvent.listToJsonString(trimmed))
                .apply()
        }
    }

    private fun mergeRemoteWorkflowHistory(invoiceId: String, remoteJson: String?) {
        if (remoteJson.isNullOrBlank()) return
        val remoteEvents = InvoiceWorkflowEvent.listFromJsonString(remoteJson)
        if (remoteEvents.isEmpty()) return
        synchronized(numberLock) {
            val localEvents = InvoiceWorkflowEvent.listFromJsonString(getWorkflowHistoryJson(invoiceId))
            val byId = LinkedHashMap<String, InvoiceWorkflowEvent>()
            localEvents.forEach { byId[it.id] = it }
            remoteEvents.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
            val merged = byId.values.sortedBy { it.timestamp }.takeLast(50)
            prefs.edit()
                .putString("$PREF_WORKFLOW_HISTORY_PREFIX$invoiceId", InvoiceWorkflowEvent.listToJsonString(merged))
                .apply()
        }
    }

    private suspend fun logLocalWorkflowActionSafe(
        actor: User,
        actionType: String,
        targetId: String,
        details: String
    ) {
        val action = AdminAction(
            id = "act_wf_" + UUID.randomUUID().toString().take(8),
            adminUid = actor.id,
            adminEmail = actor.email,
            actionType = actionType,
            targetId = targetId,
            targetType = "invoice",
            details = details,
            createdAt = System.currentTimeMillis()
        )
        runCatching { adminActionDao.insertAction(action) }
    }

    private suspend fun logAdminActionSafe(
        admin: User,
        actionType: String,
        targetId: String,
        details: String
    ) {
        val action = AdminAction(
            id = "act_inv_" + UUID.randomUUID().toString().take(8),
            adminUid = admin.id,
            adminEmail = admin.email,
            actionType = actionType,
            targetId = targetId,
            targetType = "invoice",
            details = details,
            createdAt = System.currentTimeMillis()
        )
        runCatching { adminActionDao.insertAction(action) }
        runCatching {
            val fs = firestoreProvider() ?: return@runCatching
            val payload = hashMapOf(
                "id" to action.id,
                "adminUid" to action.adminUid,
                "adminEmail" to action.adminEmail,
                "actionType" to action.actionType,
                "targetId" to action.targetId,
                "targetType" to action.targetType,
                "details" to action.details,
                "createdAt" to action.createdAt
            )
            fs.collection(COLLECTION_ADMIN_ACTIONS).document(action.id).set(payload)
        }
    }

    private fun isPermissionDeniedError(t: Throwable?): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is FirebaseFirestoreException && cur.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return true
            }
            val msg = cur.message ?: ""
            if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) return true
            cur = cur.cause
        }
        return false
    }

    private fun sanitizeText(raw: String, maxLen: Int): String {
        if (raw.isEmpty()) return ""
        val noControl = buildString(raw.length) {
            for (ch in raw) {
                if (ch >= ' ' || ch == '\n' || ch == '\t') append(ch)
            }
        }
        return noControl
            .replace(Regex("(?i)<script[^>]*>.*?</script>"), "")
            .replace(Regex("[<>]"), "")
            .trim()
            .take(maxLen)
    }

    private fun sanitizeQuantityString(raw: String): String {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return "1"
        return try {
            val bd = java.math.BigDecimal(cleaned)
            if (bd <= java.math.BigDecimal.ZERO) "0" else bd.stripTrailingZeros().toPlainString()
        } catch (_: Exception) {
            "1"
        }
    }

    private fun checkCurrentNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    private fun registerConnectivityObserverSafely() {
        if (!callbackRegistered.compareAndSet(false, true)) return
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isNetworkAvailable.value = true
                    val u = _activeUser.value
                    if (u != null && u.id.isNotBlank()) {
                        repoScope.launch {
                            syncInvoicesForUser(u)
                        }
                    }
                }

                override fun onLost(network: Network) {
                    _isNetworkAvailable.value = checkCurrentNetworkAvailable()
                }
            })
        } catch (_: Throwable) {
            // Safe fallback if test/sandbox denies connectivity callback
        }
    }
}
