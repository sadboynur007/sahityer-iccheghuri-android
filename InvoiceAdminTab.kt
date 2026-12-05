package com.example.ui.screens.invoice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoiceStatus
import com.example.data.repository.InvoiceFilterCriteria
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.pureWhiteOutlinedTextFieldColors
import com.example.util.BengaliAmountInWords

@Composable
fun InvoiceAdminTab(
    viewModel: MainViewModel,
    onOpenInvoiceDetail: (String) -> Unit,
    onCreateOfficialInvoice: () -> Unit
) {
    val allInvoices by viewModel.adminAllInvoices.collectAsState()
    val summary by viewModel.adminInvoiceSummary.collectAsState()
    val isSyncing by viewModel.isSyncingInvoices.collectAsState()
    val isOnline by viewModel.isInvoiceNetworkAvailable.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<InvoiceCategory?>(null) }
    var selectedClassification by remember { mutableStateOf<InvoiceClassification?>(null) }
    var selectedStatus by remember { mutableStateOf<InvoiceStatus?>(null) }
    var selectedPayStatus by remember { mutableStateOf<InvoicePaymentStatus?>(null) }

    val filtered = remember(allInvoices, searchQuery, selectedCategory, selectedClassification, selectedStatus, selectedPayStatus) {
        viewModel.filterAndSortInvoices(
            invoices = allInvoices,
            criteria = InvoiceFilterCriteria(
                searchQuery = searchQuery,
                categoryFilter = selectedCategory,
                statusFilter = selectedStatus,
                classificationFilter = selectedClassification,
                paymentStatusFilter = selectedPayStatus
            )
        )
    }

    val reports = remember(allInvoices) {
        viewModel.computeInvoiceCategoryReports(allInvoices)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            InvoiceHeroHeaderCard(
                title = "সাংগঠনিক ইনভয়েস ও আর্থিক নিয়ন্ত্রণ (Admin)",
                subtitle = "সংগঠন-ব্যাপী ইনভয়েস, অনুমোদন ও অডিট লগ",
                isOnline = isOnline,
                pendingSyncCount = summary.pendingSyncCount
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateOfficialInvoice,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatPurple, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_create_official_invoice_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("অফিশিয়াল ইনভয়েস তৈরি", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { viewModel.syncInvoicesNow() },
                    enabled = !isSyncing,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_sync_invoices_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isSyncing) "সিঙ্ক হচ্ছে..." else "সিঙ্ক")
                }
            }
        }

        item { InvoiceKpiSummaryGrid(summary = summary) }

        item {
            Text(
                text = "বিভাগভিত্তিক সাংগঠনিক আয়-ব্যয় সারাংশ",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = AdminPrimaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reports.forEach { row ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = AdminWhiteBg),
                        border = BorderStroke(1.dp, categoryAccentColor(row.category).copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = row.category.shortLabelBn,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = categoryAccentColor(row.category)
                            )
                            Text(
                                text = BengaliAmountInWords.formatInrFromPaisa(row.totalInvoicedPaisa),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Text(
                                text = "আদায়: ${BengaliAmountInWords.formatInrFromPaisa(row.totalCollectedPaisa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminCatGreen
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("সদস্য, গ্রাহক, ইনভয়েস নং খুঁজুন") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "মুছুন")
                        }
                    }
                },
                singleLine = true,
                colors = pureWhiteOutlinedTextFieldColors(AdminCatPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_invoice_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("সকল অবস্থা") }
                )
                FilterChip(
                    selected = selectedStatus == InvoiceStatus.PENDING,
                    onClick = {
                        selectedStatus = if (selectedStatus == InvoiceStatus.PENDING) null else InvoiceStatus.PENDING
                    },
                    label = {
                        Text("অনুমোদনের অপেক্ষায় (${BengaliAmountInWords.toBengaliDigits(summary.pendingApprovalCount.toLong())})")
                    },
                    modifier = Modifier.testTag("admin_filter_pending_chip")
                )
                InvoiceStatus.entries.filter { it != InvoiceStatus.PENDING }.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = if (selectedStatus == st) null else st },
                        label = { Text(st.labelBn) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedClassification == null,
                    onClick = { selectedClassification = null },
                    label = { Text("সকল ধরন") }
                )
                FilterChip(
                    selected = selectedClassification == InvoiceClassification.OFFICIAL_ORGANIZATION,
                    onClick = {
                        selectedClassification = if (selectedClassification == InvoiceClassification.OFFICIAL_ORGANIZATION) null else InvoiceClassification.OFFICIAL_ORGANIZATION
                    },
                    label = { Text("অফিশিয়াল সিল") }
                )
                FilterChip(
                    selected = selectedClassification == InvoiceClassification.MEMBER_GENERATED,
                    onClick = {
                        selectedClassification = if (selectedClassification == InvoiceClassification.MEMBER_GENERATED) null else InvoiceClassification.MEMBER_GENERATED
                    },
                    label = { Text("সদস্য তৈরি") }
                )
                InvoiceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.shortLabelBn) }
                    )
                }
                InvoicePaymentStatus.entries.forEach { ps ->
                    FilterChip(
                        selected = selectedPayStatus == ps,
                        onClick = { selectedPayStatus = if (selectedPayStatus == ps) null else ps },
                        label = { Text(ps.labelBn) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AdminWhiteBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "কোনো সাংগঠনিক ইনভয়েস পাওয়া যায়নি।",
                        modifier = Modifier.padding(20.dp),
                        color = AdminSecondaryText
                    )
                }
            }
        } else {
            items(filtered, key = { it.invoiceId }) { inv ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InvoiceListItemCard(
                        invoice = inv,
                        showCreatorInfo = true,
                        onClick = { onOpenInvoiceDetail(inv.invoiceId) }
                    )
                    if (inv.effectiveStatus() == InvoiceStatus.PENDING) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.approvePendingInvoice(inv.invoiceId, grantOfficialSeal = false) {} },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_quick_approve_${inv.invoiceId}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অনুমোদন", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenInvoiceDetail(inv.invoiceId) },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_review_pending_${inv.invoiceId}")
                            ) {
                                Icon(Icons.Default.RateReview, contentDescription = null, tint = AdminCatPurple, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("রিভিউ / Reject / Revision", color = AdminCatPurple, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (inv.effectiveClassification() != InvoiceClassification.OFFICIAL_ORGANIZATION &&
                        (inv.effectiveStatus() == InvoiceStatus.DRAFT || inv.effectiveStatus() == InvoiceStatus.ISSUED)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.approveOfficialOrganizationInvoice(inv.invoiceId) {} },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_approve_official_${inv.invoiceId}")
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = AdminCatGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("অফিশিয়াল সিল দিন (Official Seal Approve)", color = AdminCatGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
