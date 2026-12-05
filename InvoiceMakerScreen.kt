package com.example.ui.screens.invoice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceDateRangeFilter
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoiceSortOption
import com.example.data.model.InvoiceStatus
import com.example.data.repository.InvoiceFilterCriteria
import com.example.ui.MainViewModel
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorYellow
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.pureWhiteOutlinedTextFieldColors
import com.example.util.BengaliAmountInWords

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceMakerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onCreateNewInvoice: (InvoiceCategory?) -> Unit,
    onOpenInvoiceDetail: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsState()
    val myInvoices by viewModel.myInvoices.collectAsState()
    val summary by viewModel.myInvoiceSummary.collectAsState()
    val isSyncing by viewModel.isSyncingInvoices.collectAsState()
    val isOnline by viewModel.isInvoiceNetworkAvailable.collectAsState()
    val lastSyncReport by viewModel.lastInvoiceSyncReport.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: History, 2: Financial Reports
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<InvoiceCategory?>(null) }
    var statusFilter by remember { mutableStateOf<InvoiceStatus?>(null) }
    var paymentFilter by remember { mutableStateOf<InvoicePaymentStatus?>(null) }
    var dateRangeFilter by remember { mutableStateOf(InvoiceDateRangeFilter.ALL) }
    var sortOption by remember { mutableStateOf(InvoiceSortOption.NEWEST_FIRST) }

    val filteredInvoices = remember(
        myInvoices, searchQuery, categoryFilter, statusFilter, paymentFilter, dateRangeFilter, sortOption
    ) {
        viewModel.filterAndSortInvoices(
            invoices = myInvoices,
            criteria = InvoiceFilterCriteria(
                searchQuery = searchQuery,
                categoryFilter = categoryFilter,
                statusFilter = statusFilter,
                paymentStatusFilter = paymentFilter,
                dateRangeFilter = dateRangeFilter,
                sortOption = sortOption
            )
        )
    }

    val categoryReports = remember(myInvoices) {
        viewModel.computeInvoiceCategoryReports(myInvoices)
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "🧾 ইনভয়েস মেকার (Invoice Maker)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack
                        )
                        Text(
                            text = if (currentUser != null) "${currentUser?.name} • ব্যক্তিগত হিসাব" else "অতিথি মোড",
                            style = MaterialTheme.typography.labelSmall,
                            color = PremiumSecondaryText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("invoice_hub_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = OfficialColorBlack
                        )
                    }
                },
                actions = {
                    if (currentUser?.isAdminUser() == true) {
                        IconButton(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.testTag("invoice_hub_admin_shortcut_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "এডমিন ইনভয়েস ড্যাশবোর্ড",
                                tint = OfficialColorPurple
                            )
                        }
                    }
                    if (currentUser != null) {
                        IconButton(
                            onClick = { viewModel.syncInvoicesNow() },
                            enabled = !isSyncing,
                            modifier = Modifier.testTag("invoice_hub_sync_btn")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "ক্লাউড সিঙ্ক করুন",
                                    tint = OfficialColorPurple
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OfficialColorPureWhite)
            )
        },
        floatingActionButton = {
            if (currentUser != null) {
                ExtendedFloatingActionButton(
                    onClick = { onCreateNewInvoice(null) },
                    containerColor = OfficialColorPurple,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("invoice_create_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন ইনভয়েস", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            if (currentUser == null) {
                // Auth Guard for Unauthenticated Guests
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Spacer(modifier = Modifier.height(48.dp))
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = OfficialColorPurple,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "ইনভয়েস মেকার ব্যবহার করতে লগইন করুন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "লগইন করা সদস্যরা সম্পূর্ণ অফলাইনে এবং বিনামূল্যে নিজেদের সদস্যপদ, অনুষ্ঠান, বই বিক্রি, বিজ্ঞাপন ও অনুদানের ইনভয়েস এবং A4 PDF তৈরি করতে পারবেন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PremiumSecondaryText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onNavigateToLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = OfficialColorPurple, contentColor = Color.White),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("invoice_guest_login_btn")
                    ) {
                        Text("লগইন / অ্যাকাউন্ট খুলুন", fontWeight = FontWeight.Bold)
                    }
                }
                return@Box
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = OfficialColorPureWhite,
                    contentColor = OfficialColorPurple
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("invoice_tab_overview"),
                        text = { Text("ড্যাশবোর্ড", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("invoice_tab_history"),
                        text = { Text("ইতিহাস (${myInvoices.size})", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("invoice_tab_reports"),
                        text = { Text("আর্থিক রিপোর্ট", fontWeight = FontWeight.Bold) }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                InvoiceHeroHeaderCard(
                                    title = "সাহিত্যের ইচ্ছেঘুড়ি ইনভয়েস স্টুডিও",
                                    subtitle = "অফলাইন-ফার্স্ট ও স্মার্ট ক্লাউড সিঙ্ক আর্থিক ব্যবস্থাপনা",
                                    isOnline = isOnline,
                                    pendingSyncCount = summary.pendingSyncCount
                                )
                            }

                            if (lastSyncReport != null && lastSyncReport?.messageBn?.isNotBlank() == true) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (lastSyncReport?.blockedByRules == true) {
                                            OfficialColorYellow.copy(alpha = 0.14f)
                                        } else {
                                            OfficialColorPurple.copy(alpha = 0.08f)
                                        },
                                        border = BorderStroke(1.dp, PremiumCardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = lastSyncReport!!.messageBn,
                                            modifier = Modifier.padding(10.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OfficialColorBlack
                                        )
                                    }
                                }
                            }

                            item { InvoiceKpiSummaryGrid(summary = summary) }

                            item {
                                Text(
                                    text = "বিভাগ অনুযায়ী দ্রুত ইনভয়েস তৈরি করুন:",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorBlack
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InvoiceCategory.entries.forEach { cat ->
                                        val catColor = categoryAccentColor(cat)
                                        Button(
                                            onClick = { onCreateNewInvoice(cat) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = catColor,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("quick_create_${cat.id.lowercase()}")
                                        ) {
                                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(cat.shortLabelBn, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "সাম্প্রতিক ইনভয়েসসমূহ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OfficialColorBlack
                                    )
                                    if (myInvoices.isNotEmpty()) {
                                        androidx.compose.material3.TextButton(
                                            onClick = { selectedTab = 1 },
                                            modifier = Modifier.testTag("overview_see_all_btn")
                                        ) {
                                            Text(
                                                text = "সব দেখুন →",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = OfficialColorPurple
                                            )
                                        }
                                    }
                                }
                            }

                            if (myInvoices.isEmpty()) {
                                item {
                                    InvoiceEmptyStateCard(onCreateNew = { onCreateNewInvoice(null) })
                                }
                            } else {
                                items(myInvoices.take(8), key = { it.invoiceId }) { inv ->
                                    InvoiceListItemCard(
                                        invoice = inv,
                                        onClick = { onOpenInvoiceDetail(inv.invoiceId) }
                                    )
                                }
                            }

                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("ইনভয়েস নম্বর, গ্রাহকের নাম বা মোবাইল খুঁজুন") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Clear, contentDescription = "মুছুন")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_history_search_input")
                                )
                            }

                            item {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = categoryFilter == null,
                                        onClick = { categoryFilter = null },
                                        label = { Text("সব বিভাগ") }
                                    )
                                    InvoiceCategory.entries.forEach { cat ->
                                        FilterChip(
                                            selected = categoryFilter == cat,
                                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                            label = { Text(cat.shortLabelBn) }
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InvoiceStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = statusFilter == st,
                                            onClick = { statusFilter = if (statusFilter == st) null else st },
                                            label = { Text(st.labelBn) }
                                        )
                                    }
                                    InvoicePaymentStatus.entries.forEach { ps ->
                                        FilterChip(
                                            selected = paymentFilter == ps,
                                            onClick = { paymentFilter = if (paymentFilter == ps) null else ps },
                                            label = { Text(ps.labelBn) }
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InvoiceDateRangeFilter.entries.filter { it != InvoiceDateRangeFilter.CUSTOM }.forEach { df ->
                                        FilterChip(
                                            selected = dateRangeFilter == df,
                                            onClick = { dateRangeFilter = df },
                                            label = { Text(df.labelBn) }
                                        )
                                    }
                                    InvoiceSortOption.entries.forEach { sort ->
                                        FilterChip(
                                            selected = sortOption == sort,
                                            onClick = { sortOption = sort },
                                            label = { Text(sort.labelBn) }
                                        )
                                    }
                                }
                            }

                            if (filteredInvoices.isEmpty()) {
                                item {
                                    InvoiceEmptyStateCard(
                                        message = "নির্বাচিত ফিল্টার বা অনুসন্ধানের সাথে কোনো ইনভয়েস মেলেনি।",
                                        onCreateNew = { onCreateNewInvoice(null) }
                                    )
                                }
                            } else {
                                items(filteredInvoices, key = { it.invoiceId }) { inv ->
                                    InvoiceListItemCard(
                                        invoice = inv,
                                        onClick = { onOpenInvoiceDetail(inv.invoiceId) }
                                    )
                                }
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item { InvoiceKpiSummaryGrid(summary = summary) }
                            item {
                                Text(
                                    text = "বিভাগভিত্তিক আর্থিক বিশ্লেষণ (Financial Reports)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorBlack
                                )
                                Text(
                                    text = "বাতিলকৃত (Cancelled) ইনভয়েস রাজস্ব হিসেবে গণনা করা হয়নি।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PremiumSecondaryText
                                )
                            }
                            items(categoryReports, key = { it.category.id }) { row ->
                                val accent = categoryAccentColor(row.category)
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = row.category.reportTitleBn,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = accent
                                            )
                                            InvoiceBadgePill(
                                                text = "${BengaliAmountInWords.toBengaliDigits(row.invoiceCount.toLong())}টি",
                                                color = accent
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text("মোট ইনভয়েস", style = MaterialTheme.typography.labelSmall, color = PremiumSecondaryText)
                                                Text(
                                                    BengaliAmountInWords.formatInrFromPaisa(row.totalInvoicedPaisa),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = OfficialColorBlack
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("আদায়কৃত", style = MaterialTheme.typography.labelSmall, color = PremiumSecondaryText)
                                                Text(
                                                    BengaliAmountInWords.formatInrFromPaisa(row.totalCollectedPaisa),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = OfficialColorGreen
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("বকেয়া", style = MaterialTheme.typography.labelSmall, color = PremiumSecondaryText)
                                                Text(
                                                    BengaliAmountInWords.formatInrFromPaisa(row.totalDuePaisa),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = OfficialColorRed
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceEmptyStateCard(
    message: String = "আপনার কোনো ইনভয়েস এখনো তৈরি করা হয়নি।\nপ্রথম ইনভয়েস তৈরি করতে নিচের বাটনে ট্যাপ করুন।",
    onCreateNew: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("invoice_empty_state_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.dp, PremiumCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = OfficialColorPurple,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = PremiumSecondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorPurple, contentColor = Color.White),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("প্রথম ইনভয়েস তৈরি করুন")
            }
        }
    }
}
