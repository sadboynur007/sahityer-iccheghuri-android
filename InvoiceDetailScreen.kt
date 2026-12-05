package com.example.ui.screens.invoice

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoicePaymentMethod
import com.example.data.model.InvoiceStatus
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.InvoiceWorkflowEvent
import com.example.service.GeneratedInvoicePdfResult
import com.example.ui.MainViewModel
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.util.BengaliAmountInWords
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceDetailScreen(
    invoiceId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onEditDraft: (String) -> Unit,
    onOpenRevisionDraft: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.isAdminUser() == true

    var invoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    var workflowHistory by remember { mutableStateOf<List<InvoiceWorkflowEvent>>(emptyList()) }
    var accessError by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    var generatedPdf by remember { mutableStateOf<GeneratedInvoicePdfResult?>(null) }
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showDeleteDraftDialog by remember { mutableStateOf(false) }
    var showApproveDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var showRevisionDialog by remember { mutableStateOf(false) }

    var payRupeesInput by remember { mutableStateOf("") }
    var payMethodInput by remember { mutableStateOf(InvoicePaymentMethod.UPI) }
    var payRefInput by remember { mutableStateOf("") }
    var cancelReasonInput by remember { mutableStateOf("") }
    var approveWithOfficialSeal by remember { mutableStateOf(false) }
    var rejectReasonInput by remember { mutableStateOf("") }
    var revisionReasonInput by remember { mutableStateOf("") }

    fun refreshInvoice() {
        viewModel.loadInvoiceForActor(invoiceId) { res ->
            res.onSuccess {
                invoice = it
                accessError = null
                viewModel.loadInvoiceWorkflowHistory(it.invoiceId) { hist ->
                    workflowHistory = hist
                }
            }.onFailure { err ->
                accessError = err.localizedMessage ?: "ইনভয়েস প্রদর্শন করা যায়নি।"
            }
        }
    }

    LaunchedEffect(invoiceId, currentUser?.id) {
        refreshInvoice()
    }

    fun triggerPdfBuild(inv: InvoiceEntity, afterReady: (GeneratedInvoicePdfResult) -> Unit = {}) {
        isBusy = true
        viewModel.generateInvoicePdf(inv) { res ->
            isBusy = false
            res.onSuccess { pdfRes ->
                generatedPdf = pdfRes
                previewBitmaps = pdfRes.renderedPages
                afterReady(pdfRes)
            }
        }
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = invoice?.effectiveDisplayInvoiceNumber() ?: "ইনভয়েস বিবরণী",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("invoice_detail_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = OfficialColorBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OfficialColorPureWhite)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            if (accessError != null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(40.dp))
                    Icon(Icons.Default.Block, contentDescription = null, tint = OfficialColorRed, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = accessError!!,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorRed
                    )
                }
                return@Box
            }

            val inv = invoice ?: run {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OfficialColorPurple)
                }
                return@Box
            }

            val statusEnum = inv.effectiveStatus()
            val syncEnum = inv.effectiveSyncStatus()

            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InvoiceClassificationBanner(invoice = inv)

                if (syncEnum == InvoiceSyncStatus.CONFLICT) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = OfficialColorRed.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, OfficialColorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "নম্বর কনফ্লিক্ট শনাক্ত হয়েছে: ${inv.lastSyncError}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorRed
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    viewModel.resolveInvoiceConflict(inv.invoiceId) { refreshInvoice() }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed, contentColor = Color.White),
                                modifier = Modifier.testTag("resolve_conflict_btn")
                            ) {
                                Text("নতুন অনন্য নম্বর দিয়ে সমাধান করুন")
                            }
                        }
                    }
                }

                if (statusEnum == InvoiceStatus.PENDING ||
                    statusEnum == InvoiceStatus.REVISION_REQUIRED ||
                    statusEnum == InvoiceStatus.REJECTED
                ) {
                    val latestFeedback = when (statusEnum) {
                        InvoiceStatus.REJECTED -> workflowHistory.firstOrNull { it.action.equals("REJECT", ignoreCase = true) }?.reason.orEmpty()
                        InvoiceStatus.REVISION_REQUIRED -> workflowHistory.firstOrNull { it.action.equals("REVISION_REQUIRED", ignoreCase = true) }?.reason.orEmpty()
                        else -> ""
                    }
                    val bannerColor = when (statusEnum) {
                        InvoiceStatus.PENDING -> OfficialColorSkyBlue
                        InvoiceStatus.REVISION_REQUIRED -> OfficialColorGolden
                        else -> OfficialColorRed
                    }
                    val bannerTitle = when (statusEnum) {
                        InvoiceStatus.PENDING -> "এডমিন অনুমোদনের অপেক্ষায় রয়েছে (Pending Approval)"
                        InvoiceStatus.REVISION_REQUIRED -> "এডমিন সংশোধনের জন্য ফেরত পাঠিয়েছেন (Revision Required)"
                        else -> "এডমিন কর্তৃক প্রত্যাখ্যাত (Rejected — Read-only)"
                    }
                    val bannerSubtitle = when {
                        latestFeedback.isNotBlank() -> "কারণ / নির্দেশনা: $latestFeedback"
                        statusEnum == InvoiceStatus.PENDING -> "এডমিন যাচাই করে অনুমোদন, সংশোধন বা প্রত্যাখ্যান করবেন। অনুমোদন না হওয়া পর্যন্ত এটি সরাসরি সম্পাদনা করা যাবে না।"
                        statusEnum == InvoiceStatus.REVISION_REQUIRED -> "নিচের 'সংশোধন করুন' বাটনে ট্যাপ করে ইনভয়েসটি সংশোধন ও পুনরায় জমা দিন।"
                        else -> "প্রত্যাখ্যাত ইনভয়েস স্থায়ীভাবে ইতিহাসে সংরক্ষিত থাকে। প্রয়োজনে 'সংশোধিত সংস্করণ' তৈরি করতে পারেন।"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bannerColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_workflow_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = when (statusEnum) {
                                    InvoiceStatus.PENDING -> Icons.Default.HourglassEmpty
                                    InvoiceStatus.REVISION_REQUIRED -> Icons.Default.Edit
                                    else -> Icons.Default.Cancel
                                },
                                contentDescription = null,
                                tint = bannerColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = bannerTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = bannerColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = bannerSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OfficialColorBlack
                                )
                            }
                        }
                    }
                }

                // Header Summary Card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inv.customerName.ifBlank { "গ্রাহকের নাম উল্লেখ নেই" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorBlack
                            )
                            InvoiceBadgePill(
                                text = statusEnum.labelBn,
                                color = when (statusEnum) {
                                    InvoiceStatus.DRAFT -> OfficialColorGolden
                                    InvoiceStatus.PENDING -> OfficialColorSkyBlue
                                    InvoiceStatus.ISSUED -> OfficialColorGreen
                                    InvoiceStatus.REVISION_REQUIRED -> OfficialColorGolden
                                    InvoiceStatus.REJECTED -> OfficialColorRed
                                    InvoiceStatus.CANCELLED -> OfficialColorRed
                                }
                            )
                        }
                        if (inv.customerOrganization.isNotBlank()) {
                            Text("প্রতিষ্ঠান: ${inv.customerOrganization}", style = MaterialTheme.typography.bodySmall, color = PremiumSecondaryText)
                        }
                        if (inv.customerPhone.isNotBlank()) {
                            Text("মোবাইল: ${inv.customerPhone}", style = MaterialTheme.typography.bodySmall, color = PremiumSecondaryText)
                        }
                        if (inv.customerAddress.isNotBlank()) {
                            Text("ঠিকানা: ${inv.customerAddress}", style = MaterialTheme.typography.bodySmall, color = PremiumSecondaryText)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("বিভাগ: ${inv.effectiveCategory().labelBn}", style = MaterialTheme.typography.bodySmall, color = OfficialColorPurple)
                        Text("পেমেন্ট অবস্থা: ${inv.effectivePaymentStatus().labelBn} (${inv.effectivePaymentMethod().labelBn})", style = MaterialTheme.typography.bodySmall, color = OfficialColorBlack)
                        Text("সংশোধন নং: Rev #${inv.revision}", style = MaterialTheme.typography.labelSmall, color = PremiumSecondaryText)
                        if (inv.supersedesInvoiceId.isNotBlank()) {
                            Text("পূর্ববর্তী ইনভয়েস ID: ${inv.supersedesInvoiceId.take(12)}...", style = MaterialTheme.typography.labelSmall, color = OfficialColorSkyBlue)
                        }
                        if (inv.cancelReason.isNotBlank()) {
                            Text("বাতিলের কারণ: ${inv.cancelReason}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = OfficialColorRed)
                        }
                    }
                }

                // Line Items + Totals Card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "আইটেম ও আর্থিক হিসাব",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorPurple
                        )
                        inv.parsedLineItems().forEachIndexed { idx, li ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${li.title}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = OfficialColorBlack
                                    )
                                    Text(
                                        text = "${BengaliAmountInWords.formatQuantityDisplay(li.parsedQuantity(), true)} ${li.unit} × ${BengaliAmountInWords.formatInrFromPaisa(li.unitPricePaisa)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PremiumSecondaryText
                                    )
                                }
                                Text(
                                    text = BengaliAmountInWords.formatInrFromPaisa(li.calculateLineTotalPaisa()),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorBlack
                                )
                            }
                        }
                        HorizontalDivider()
                        DetailRow("উপমোট (Subtotal)", BengaliAmountInWords.formatInrFromPaisa(inv.subtotalPaisa))
                        if (inv.discountPaisa > 0L) DetailRow("${inv.discountLabel} (-)", "-${BengaliAmountInWords.formatInrFromPaisa(inv.discountPaisa)}")
                        if (inv.extraChargesPaisa > 0L) DetailRow("${inv.extraChargesLabel} (+)", BengaliAmountInWords.formatInrFromPaisa(inv.extraChargesPaisa))
                        if (inv.taxPaisa > 0L) DetailRow("কর / শুল্ক (+)", BengaliAmountInWords.formatInrFromPaisa(inv.taxPaisa))
                        DetailRow("সর্বমোট (Grand Total)", BengaliAmountInWords.formatInrFromPaisa(inv.grandTotalPaisa), bold = true, color = OfficialColorPurple)
                        DetailRow("আদায়কৃত (Paid)", BengaliAmountInWords.formatInrFromPaisa(inv.paidAmountPaisa), color = OfficialColorGreen)
                        DetailRow("বকেয়া (Due)", BengaliAmountInWords.formatInrFromPaisa(inv.dueAmountPaisa), bold = true, color = if (inv.dueAmountPaisa > 0L) OfficialColorRed else OfficialColorGreen)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = OfficialColorPurple.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "কথায়: ${inv.amountInWordsBn}",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorBlack
                            )
                        }
                    }
                }

                // Lifecycle Actions Row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (statusEnum == InvoiceStatus.DRAFT) {
                        Button(
                            onClick = { onEditDraft(inv.invoiceId) },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorSkyBlue, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_edit_draft_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সম্পাদনা")
                        }
                        Button(
                            onClick = {
                                viewModel.issueDraftInvoice(inv.invoiceId) { refreshInvoice() }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_issue_draft_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সরাসরি জারি")
                        }
                        Button(
                            onClick = {
                                viewModel.submitInvoiceForApproval(inv.invoiceId) { refreshInvoice() }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorPurple, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_submit_approval_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("অনুমোদনের জন্য জমা")
                        }
                        OutlinedButton(
                            onClick = { showDeleteDraftDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_delete_draft_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = OfficialColorRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("খসড়া মুছুন", color = OfficialColorRed)
                        }
                    }

                    if (statusEnum == InvoiceStatus.REVISION_REQUIRED) {
                        Button(
                            onClick = { onEditDraft(inv.invoiceId) },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGolden, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_edit_revision_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সংশোধন করুন")
                        }
                        Button(
                            onClick = {
                                viewModel.submitInvoiceForApproval(inv.invoiceId) { refreshInvoice() }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorSkyBlue, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_resubmit_approval_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পুনরায় জমা দিন")
                        }
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_cancel_revision_btn")
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = OfficialColorRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("বাতিল করুন", color = OfficialColorRed)
                        }
                    }

                    if (statusEnum == InvoiceStatus.PENDING) {
                        if (isAdmin) {
                            Button(
                                onClick = { showApproveDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_admin_approve_pending_btn")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("অনুমোদন করুন (Approve)")
                            }
                            Button(
                                onClick = { showRevisionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGolden, contentColor = Color.White),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_admin_request_revision_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("সংশোধন ফেরত")
                            }
                            Button(
                                onClick = { showRejectDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed, contentColor = Color.White),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_admin_reject_pending_btn")
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রত্যাখ্যান (Reject)")
                            }
                        }
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_cancel_pending_btn")
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = OfficialColorRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("বাতিল করুন", color = OfficialColorRed)
                        }
                    }

                    if (statusEnum == InvoiceStatus.ISSUED) {
                        if (inv.dueAmountPaisa > 0L && (isAdmin || inv.effectiveClassification() != InvoiceClassification.OFFICIAL_ORGANIZATION)) {
                            Button(
                                onClick = { showPaymentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_record_payment_btn")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("পেমেন্ট যুক্ত করুন")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.createAuditableRevisionDraft(inv.invoiceId) { res ->
                                    res.onSuccess { rev -> onOpenRevisionDraft(rev.invoiceId) }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_create_revision_btn")
                        ) {
                            Icon(Icons.Default.CopyAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সংশোধিত সংস্করণ")
                        }
                        if (isAdmin || inv.effectiveClassification() != InvoiceClassification.OFFICIAL_ORGANIZATION) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_cancel_invoice_btn")
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = OfficialColorRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("বাতিল করুন", color = OfficialColorRed)
                            }
                        }
                    }

                    if (statusEnum == InvoiceStatus.REJECTED || statusEnum == InvoiceStatus.CANCELLED) {
                        OutlinedButton(
                            onClick = {
                                viewModel.createAuditableRevisionDraft(inv.invoiceId) { res ->
                                    res.onSuccess { rev -> onOpenRevisionDraft(rev.invoiceId) }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_readonly_create_revision_btn")
                        ) {
                            Icon(Icons.Default.CopyAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন সংশোধিত সংস্করণ")
                        }
                    }

                    if (isAdmin &&
                        inv.effectiveClassification() != InvoiceClassification.OFFICIAL_ORGANIZATION &&
                        (statusEnum == InvoiceStatus.DRAFT || statusEnum == InvoiceStatus.ISSUED)
                    ) {
                        Button(
                            onClick = {
                                viewModel.approveOfficialOrganizationInvoice(inv.invoiceId) { refreshInvoice() }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_admin_approve_official_btn")
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("অফিশিয়াল সিল অনুমোদন")
                        }
                    }
                }

                // PDF Actions Card (A4 Preview, Print, Share, WhatsApp, Save)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "A4 PDF প্রিভিউ, প্রিন্ট ও শেয়ার (${inv.effectiveTemplate().labelBn})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorPurple
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { triggerPdfBuild(inv) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorPurple, contentColor = Color.White),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_generate_pdf_btn")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF তৈরি ও প্রিভিউ")
                            }

                            OutlinedButton(
                                onClick = {
                                    val existing = generatedPdf
                                    if (existing != null && existing.pdfFile.exists()) {
                                        viewModel.printInvoicePdf(inv, existing.pdfFile)
                                    } else {
                                        triggerPdfBuild(inv) { res ->
                                            viewModel.printInvoicePdf(inv, res.pdfFile)
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_print_pdf_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রিন্ট")
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareBlock: (GeneratedInvoicePdfResult) -> Unit = { res ->
                                        viewModel.createShareInvoiceIntent(inv, res.pdfFile, preferWhatsApp = false)
                                            .onSuccess { intent ->
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        "শেয়ার করার জন্য কোনো উপযুক্ত অ্যাপ পাওয়া যায়নি।",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                    }
                                    val existing = generatedPdf
                                    if (existing != null && existing.pdfFile.exists()) {
                                        shareBlock(existing)
                                    } else {
                                        triggerPdfBuild(inv, shareBlock)
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_share_pdf_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("শেয়ার / WhatsApp")
                            }

                            OutlinedButton(
                                onClick = {
                                    val existing = generatedPdf
                                    if (existing != null && existing.pdfFile.exists()) {
                                        viewModel.saveInvoicePdfToDownloads(inv, existing.pdfFile)
                                    } else {
                                        triggerPdfBuild(inv) { res ->
                                            viewModel.saveInvoicePdfToDownloads(inv, res.pdfFile)
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_download_pdf_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ডাউনলোড")
                            }
                        }

                        if (isBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("উচ্চমানের A4 বাংলা PDF তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (previewBitmaps.isNotEmpty()) {
                            Text(
                                text = "প্রিভিউ (${BengaliAmountInWords.toBengaliDigits(previewBitmaps.size.toLong())}টি A4 পৃষ্ঠা):",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorBlack
                            )
                            previewBitmaps.forEachIndexed { pageIdx, bmp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PremiumCardBorder),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_preview_page_$pageIdx")
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "ইনভয়েস PDF পৃষ্ঠা ${pageIdx + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(595f / 842f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (workflowHistory.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                        border = BorderStroke(1.dp, PremiumCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_workflow_history_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = OfficialColorPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Workflow ও অডিট ইতিহাস (Cancel / Reject / Revision)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorPurple
                                )
                            }
                            val timeFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")) }
                            workflowHistory.forEachIndexed { idx, ev ->
                                if (idx > 0) HorizontalDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ev.actionLabelBn(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = when (ev.action.uppercase()) {
                                                "REJECT", "CANCEL" -> OfficialColorRed
                                                "REVISION_REQUIRED" -> OfficialColorGolden
                                                "APPROVE", "APPROVE_OFFICIAL_SEAL", "DIRECT_ISSUE" -> OfficialColorGreen
                                                else -> OfficialColorPurple
                                            }
                                        )
                                        if (ev.timestamp > 0L) {
                                            Text(
                                                text = runCatching { timeFmt.format(Date(ev.timestamp)) }.getOrDefault(""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PremiumSecondaryText
                                            )
                                        }
                                    }
                                    if (ev.reason.isNotBlank()) {
                                        Text(
                                            text = ev.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OfficialColorBlack
                                        )
                                    }
                                    val actorLabel = ev.actorName.ifBlank { ev.actorEmail }
                                    if (actorLabel.isNotBlank()) {
                                        Text(
                                            text = "দ্বারা: $actorLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PremiumSecondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    val activeDialogInvoice = invoice
    if (showPaymentDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("আদায়কৃত পেমেন্ট যুক্ত করুন", fontWeight = FontWeight.Bold, color = OfficialColorBlack) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "বর্তমান বকেয়া: ${BengaliAmountInWords.formatInrFromPaisa(activeDialogInvoice.dueAmountPaisa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OfficialColorRed
                    )
                    OutlinedTextField(
                        value = payRupeesInput,
                        onValueChange = { payRupeesInput = it },
                        label = { Text("প্রদেয় টাকার পরিমাণ (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = payRefInput,
                        onValueChange = { payRefInput = it },
                        label = { Text("ট্রানজেকশন রেফারেন্স (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InvoicePaymentMethod.entries.forEach { m ->
                            FilterChip(
                                selected = payMethodInput == m,
                                onClick = { payMethodInput = m },
                                label = { Text(m.labelBn) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val paisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(payRupeesInput) ?: 0L
                        if (paisa > 0L) {
                            viewModel.recordPaymentOnIssuedInvoice(
                                invoiceId = activeDialogInvoice.invoiceId,
                                additionalPaymentPaisa = paisa,
                                paymentMethod = payMethodInput,
                                transactionReference = payRefInput
                            ) {
                                showPaymentDialog = false
                                payRupeesInput = ""
                                payRefInput = ""
                                refreshInvoice()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White)
                ) { Text("নিশ্চিত করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPaymentDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showCancelDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("ইনভয়েস বাতিল করুন", fontWeight = FontWeight.Bold, color = OfficialColorRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "অডিট ও নিরাপত্তা নীতি অনুযায়ী বাতিলকৃত ইনভয়েস মুছে ফেলা হয় না — বাতিলের কারণসহ ইতিহাসে সংরক্ষিত থাকে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = PremiumSecondaryText
                    )
                    OutlinedTextField(
                        value = cancelReasonInput,
                        onValueChange = { cancelReasonInput = it },
                        label = { Text("বাতিলের সুস্পষ্ট কারণ লিখুন *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cancel_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelInvoice(activeDialogInvoice.invoiceId, cancelReasonInput) { res ->
                            res.onSuccess {
                                showCancelDialog = false
                                cancelReasonInput = ""
                                refreshInvoice()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed, contentColor = Color.White)
                ) { Text("বাতিল নিশ্চিত করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCancelDialog = false }) { Text("ফিরে যান") }
            }
        )
    }

    if (showDeleteDraftDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDraftDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("খসড়া মুছে ফেলবেন?", fontWeight = FontWeight.Bold, color = OfficialColorRed) },
            text = { Text("এই খসড়া (Draft) ইনভয়েসটি স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDraftInvoice(activeDialogInvoice.invoiceId) { res ->
                            showDeleteDraftDialog = false
                            if (res.isSuccess) onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed, contentColor = Color.White)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDraftDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showApproveDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showApproveDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("ইনভয়েস অনুমোদন (Approve → ISSUED)", fontWeight = FontWeight.Bold, color = OfficialColorGreen) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "অনুমোদন করলে ইনভয়েস #${activeDialogInvoice.effectiveDisplayInvoiceNumber()} জারিকৃত (ISSUED) হবে এবং আর্থিক তথ্য লক হয়ে যাবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = OfficialColorBlack
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "অফিশিয়াল অর্গানাইজেশন সিল যুক্ত করুন",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorGreen,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = approveWithOfficialSeal,
                            onCheckedChange = { approveWithOfficialSeal = it },
                            modifier = Modifier.testTag("approve_dialog_official_seal_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.approvePendingInvoice(activeDialogInvoice.invoiceId, approveWithOfficialSeal) { res ->
                            res.onSuccess {
                                showApproveDialog = false
                                approveWithOfficialSeal = false
                                refreshInvoice()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("approve_dialog_confirm_btn")
                ) { Text("অনুমোদন নিশ্চিত করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showApproveDialog = false }) { Text("ফিরে যান") }
            }
        )
    }

    if (showRejectDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("ইনভয়েস প্রত্যাখ্যান (Reject)", fontWeight = FontWeight.Bold, color = OfficialColorRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "প্রত্যাখ্যাত (Rejected) ইনভয়েস মুছে ফেলা হয় না — স্থায়ীভাবে Read-only হিসেবে কারণসহ ইতিহাসে সংরক্ষিত থাকে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = PremiumSecondaryText
                    )
                    OutlinedTextField(
                        value = rejectReasonInput,
                        onValueChange = { rejectReasonInput = it },
                        label = { Text("প্রত্যাখ্যানের সুস্পষ্ট কারণ লিখুন *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reject_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rejectPendingInvoice(activeDialogInvoice.invoiceId, rejectReasonInput) { res ->
                            res.onSuccess {
                                showRejectDialog = false
                                rejectReasonInput = ""
                                refreshInvoice()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed, contentColor = Color.White),
                    modifier = Modifier.testTag("reject_dialog_confirm_btn")
                ) { Text("প্রত্যাখ্যান নিশ্চিত করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRejectDialog = false }) { Text("ফিরে যান") }
            }
        )
    }

    if (showRevisionDialog && activeDialogInvoice != null) {
        AlertDialog(
            onDismissRequest = { showRevisionDialog = false },
            containerColor = OfficialColorPureWhite,
            title = { Text("সংশোধনের জন্য ফেরত (Revision Required)", fontWeight = FontWeight.Bold, color = OfficialColorGolden) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "সদস্যকে কী সংশোধন করতে হবে তা স্পষ্টভাবে লিখুন। সংশোধনের পর সদস্য পুনরায় অনুমোদনের জন্য জমা দেবেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = PremiumSecondaryText
                    )
                    OutlinedTextField(
                        value = revisionReasonInput,
                        onValueChange = { revisionReasonInput = it },
                        label = { Text("সংশোধনের নির্দেশনা লিখুন *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("revision_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestInvoiceRevision(activeDialogInvoice.invoiceId, revisionReasonInput) { res ->
                            res.onSuccess {
                                showRevisionDialog = false
                                revisionReasonInput = ""
                                refreshInvoice()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorGolden, contentColor = Color.White),
                    modifier = Modifier.testTag("revision_dialog_confirm_btn")
                ) { Text("সংশোধনের জন্য পাঠান") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRevisionDialog = false }) { Text("ফিরে যান") }
            }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    bold: Boolean = false,
    color: Color = OfficialColorBlack
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = OfficialColorBlack
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold),
            color = color
        )
    }
}
