package com.example.ui.screens.admin

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.data.model.AdminAction
import com.example.data.model.AppBanner
import com.example.data.model.DynamicQrMerchantArchitecture
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.PhonePeQrConfig
import com.example.data.model.User
import com.example.data.model.Writing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.graphics.Color
import com.example.data.repository.LiteratureRepository
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlack
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGolden
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatOrange
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminCatYellow
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.theme.resolveAdminTabAccentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onNavigateToSuperAdminPayment: () -> Unit = {},
    onNavigateToPdfBuilder: () -> Unit = {},
    onNavigateToInvoiceDetail: (String) -> Unit = {},
    onNavigateToCreateInvoice: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isSuperAdminUser = currentUser?.isSuperAdmin == true ||
            currentUser?.email.equals(LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true)

    val pendingWritings by viewModel.pendingWritings.collectAsState(initial = emptyList())
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val rejectedWritings by viewModel.rejectedWritings.collectAsState(initial = emptyList())
    val correctionWritings by viewModel.correctionWritings.collectAsState(initial = emptyList())
    val allPayments by viewModel.allPayments.collectAsState(initial = emptyList())
    val allAdmins by viewModel.allAdmins.collectAsState(initial = emptyList())
    val allBanners by viewModel.allBanners.collectAsState(initial = emptyList())
    val allAdminActions by viewModel.allAdminActions.collectAsState(initial = emptyList())
    val allFeaturedAuthors by viewModel.allFeaturedAuthors.collectAsState(initial = emptyList())
    val allFeaturedLiterature by viewModel.allFeaturedLiterature.collectAsState(initial = emptyList())
    val allMembershipPlans by viewModel.allMembershipPlans.collectAsState(initial = emptyList())
    val membershipPlansSystemEnabled by viewModel.membershipPlansSystemEnabled.collectAsState(initial = true)
    val phonePeQrConfig by viewModel.phonePeQrConfig.collectAsState()

    val totalUsersCount by viewModel.totalUsersCount.collectAsState(initial = 0)
    val totalWritingsCount by viewModel.totalWritingsCount.collectAsState(initial = 0)
    val pendingWritingsCount by viewModel.pendingWritingsCount.collectAsState(initial = 0)
    val approvedWritingsCount by viewModel.approvedWritingsCount.collectAsState(initial = 0)
    val rejectedWritingsCount by viewModel.rejectedWritingsCount.collectAsState(initial = 0)
    val pendingPaymentsCount by viewModel.pendingPaymentsCount.collectAsState(initial = 0)
    val verifiedPaymentsCount by viewModel.verifiedPaymentsCount.collectAsState(initial = 0)
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val allEbooks by viewModel.allEbooks.collectAsState(initial = emptyList())
    val allPromotionalBanners by viewModel.allPromotionalBanners.collectAsState(initial = emptyList())

    var selectedTabIndex by remember { mutableStateOf(0) }
    var writingSubTab by remember { mutableStateOf(0) }
    var paymentFilter by remember { mutableStateOf("all") }
    var adminSubTab by remember { mutableStateOf(0) }
    var showReviewLitScreen by remember { mutableStateOf(false) }

    BackHandler {
        if (showReviewLitScreen) {
            showReviewLitScreen = false
        } else {
            onBack()
        }
    }

    if (showReviewLitScreen) {
        ReviewLitScreen(
            viewModel = viewModel,
            onBack = { showReviewLitScreen = false }
        )
        return
    }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val tabTitles = listOf("ওভারভিউ", "লেখা পরিচালনা", "⭐ নির্বাচিত সাহিত্য", "📢 বার্তা / নোটিশ", "পেমেন্ট ভেরিফিকেশন", "📜 এডমিন লগ", "এডমিন ও ইউজার", "📚 ইবুক", "🎓 টিউটোরিয়াল", "📣 স্ক্রলিং ঘোষণা", "🖼️ প্রমোশনাল ব্যানার", "🪁 জাদুর বাক্স পরিচালনা", "🎨 শেয়ার স্টুডিও লিঙ্ক", "🏆 সাহিত্য প্রতিযোগিতা", "💧 PDF ওয়াটারমার্ক", "🗂️ ক্যাটাগরি পরিচালনা", "🧾 ইনভয়েস ও হিসাব")

    val activeAccentColor = resolveAdminTabAccentColor(selectedTabIndex)

    AdminPureWhiteTheme(accentColor = activeAccentColor) {
    // Security Gate (#4, #6): Reject access if user is not Admin
    if (currentUser?.role != User.ROLE_ADMIN && currentUser?.isSuperAdmin != true) {
        BackHandler { onBack() }
        Scaffold(containerColor = AdminWhiteBg) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminWhiteBg)
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        modifier = Modifier.padding(16.dp),
                        tint = AdminCatRed
                    )
                    Text(
                        text = "নিরাপত্তা ব্লক: আপনার এডমিন পারমিশন নেই!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatRed
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                    ) { Text("ফিরে যান") }
                }
            }
        }
        return@AdminPureWhiteTheme
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "এডমিন ড্যাশবোর্ড (CMS)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Text(
                            text = "এডমিন: ${currentUser?.name} (${currentUser?.email})",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_dashboard_back")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান", tint = AdminPrimaryText)
                    }
                },
                actions = {
                    if (isSuperAdminUser) {
                        IconButton(
                            onClick = onNavigateToSuperAdminPayment,
                            modifier = Modifier.testTag("super_admin_payment_viewer_topbar_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "সুপার এডমিন পেমেন্ট ভিউয়ার",
                                tint = AdminCatPurple
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        },
                        modifier = Modifier.testTag("admin_logout_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ExitToApp, contentDescription = "লগআউট", tint = AdminCatRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AdminWhiteBg,
                    titleContentColor = AdminPrimaryText,
                    navigationIconContentColor = AdminPrimaryText,
                    actionIconContentColor = AdminPrimaryText
                )
            )
        },
        containerColor = AdminWhiteBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AdminWhiteBg)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = AdminWhiteBg,
                contentColor = activeAccentColor,
                indicator = { tabPositions ->
                    if (selectedTabIndex in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                            height = 3.dp,
                            color = activeAccentColor
                        )
                    }
                }
            ) {
                tabTitles.forEachIndexed { index, title ->
                    val tabAccent = resolveAdminTabAccentColor(index)
                    val isSelected = selectedTabIndex == index
                    Tab(
                        selected = isSelected,
                        onClick = { selectedTabIndex = index },
                        selectedContentColor = tabAccent,
                        unselectedContentColor = AdminSecondaryText,
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) tabAccent else AdminSecondaryText
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_$index")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(AdminWhiteBg),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
                        .testTag("admin_adaptive_content_container")
                        .fillMaxHeight()
                ) {
                    when (selectedTabIndex) {
                        0 -> OverviewTab(
                            totalUsers = totalUsersCount,
                            totalWritings = totalWritingsCount,
                            pendingWritings = pendingWritingsCount,
                            approvedWritings = approvedWritingsCount,
                            rejectedWritings = rejectedWritingsCount,
                            pendingPayments = pendingPaymentsCount,
                            verifiedPayments = verifiedPaymentsCount,
                            adminCount = allAdmins.size,
                            onPendingWritingsClick = { showReviewLitScreen = true },
                            onApprovedWritingsClick = {
                                selectedTabIndex = 1
                                writingSubTab = 1
                            },
                            onPendingPaymentsClick = {
                                selectedTabIndex = 4
                                paymentFilter = "pending"
                            },
                            onVerifiedPaymentsClick = {
                                selectedTabIndex = 4
                                paymentFilter = "verified"
                            },
                            onTotalUsersClick = {
                                selectedTabIndex = 6
                                adminSubTab = 1
                            },
                            onAdminCountClick = {
                                selectedTabIndex = 6
                                adminSubTab = 0
                            },
                            totalEbooks = allEbooks.size,
                            onEbooksClick = {
                                selectedTabIndex = 7
                            },
                            totalPromotionalBanners = allPromotionalBanners.size,
                            onPromotionalBannersClick = {
                                selectedTabIndex = 10
                            },
                            isSuperAdmin = isSuperAdminUser,
                            onSuperAdminPaymentClick = onNavigateToSuperAdminPayment,
                            currentAdmin = currentUser,
                            adaptiveSpec = adaptiveSpec
                        )
                        1 -> WritingManagementTab(
                            pendingList = pendingWritings,
                            approvedList = approvedWritings,
                            rejectedList = rejectedWritings,
                            correctionList = correctionWritings,
                            initialSubTab = writingSubTab,
                            onApprove = { viewModel.verifyPaymentAndApprove(it) },
                            onReject = { id, reason -> viewModel.rejectWriting(id, reason) },
                            onRequestCorrection = { id, notes -> viewModel.requestCorrection(id, notes) },
                            onDelete = { viewModel.deleteWriting(it) },
                            onUnpublish = { viewModel.unpublishWriting(it) },
                            adaptiveSpec = adaptiveSpec
                        )
                        2 -> FeaturedAdminTab(
                            authors = allFeaturedAuthors,
                            literatures = allFeaturedLiterature,
                            viewModel = viewModel
                        )
                        3 -> NoticeManagementTab(
                            noticeList = allBanners,
                            onCreateNotice = { title, msg, imgUrl, expiryDays ->
                                val expiresAt = if (expiryDays > 0) System.currentTimeMillis() + (expiryDays * 24 * 60 * 60 * 1000L) else 0L
                                viewModel.createNotice(title, msg, imgUrl, expiresAt, {})
                            },
                            onToggleNoticeStatus = { notice ->
                                viewModel.updateNotice(notice.copy(isActive = !notice.isActive))
                            },
                            onUpdateNotice = { notice ->
                                viewModel.updateNotice(notice)
                            },
                            onDeleteNotice = { noticeId ->
                                viewModel.deleteNotice(noticeId)
                            },
                            adaptiveSpec = adaptiveSpec
                        )
                        4 -> PaymentVerificationTab(
                            paymentsList = allPayments,
                            initialFilter = paymentFilter,
                            allPlans = allMembershipPlans,
                            systemEnabled = membershipPlansSystemEnabled,
                            phonePeQrConfig = phonePeQrConfig,
                            onUpdatePhonePeQrConfig = { viewModel.updatePhonePeQrConfig(it) },
                            onUpdateSystemEnabled = { viewModel.updateMembershipPlansSystemEnabled(it) },
                            onUpdatePlan = { viewModel.updateMembershipPlan(it) },
                            onCreatePlan = { viewModel.createMembershipPlan(it) },
                            onVerify = { viewModel.approvePayment(it) },
                            onReject = { payment, reason -> viewModel.rejectPayment(payment, reason) },
                            onRequestMoreInfo = { payment, msg -> viewModel.requestMoreInfoPayment(payment, msg) },
                            adaptiveSpec = adaptiveSpec
                        )
                        5 -> AdminAuditLogsTab(
                            actionLogs = allAdminActions,
                            adaptiveSpec = adaptiveSpec
                        )
                        6 -> AdminManagementTab(
                            adminList = allAdmins,
                            userList = allUsers,
                            initialSubTab = adminSubTab,
                            currentAdmin = currentUser,
                            onAddAdmin = { name, email, phone -> viewModel.addNewAdmin(name, email, phone, {}) },
                            onRemoveAdmin = { viewModel.removeAdmin(it) },
                            adaptiveSpec = adaptiveSpec
                        )
                        7 -> EbookAdminTab(
                            viewModel = viewModel,
                            onOpenWatermarkTab = { selectedTabIndex = 14 },
                            onOpenPdfBuilder = onNavigateToPdfBuilder
                        )
                        8 -> TutorialAdminTab(viewModel = viewModel)
                        9 -> AnnouncementAdminTab(viewModel = viewModel)
                        10 -> BannerAdminTab(viewModel = viewModel)
                        11 -> MagicBoxAdminTab(viewModel = viewModel)
                        12 -> ShareStudioAdminTab(viewModel = viewModel)
                        13 -> CompetitionsAdminTab(viewModel = viewModel)
                        14 -> PdfWatermarkAdminTab(
                            viewModel = viewModel,
                            onOpenPdfBuilder = onNavigateToPdfBuilder
                        )
                        15 -> CategoryAdminTab(
                            viewModel = viewModel
                        )
                        16 -> com.example.ui.screens.invoice.InvoiceAdminTab(
                            viewModel = viewModel,
                            onOpenInvoiceDetail = onNavigateToInvoiceDetail,
                            onCreateOfficialInvoice = onNavigateToCreateInvoice
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
fun OverviewTab(
    totalUsers: Int,
    totalWritings: Int,
    pendingWritings: Int,
    approvedWritings: Int,
    rejectedWritings: Int,
    pendingPayments: Int,
    verifiedPayments: Int,
    adminCount: Int,
    totalEbooks: Int = 0,
    onPendingWritingsClick: () -> Unit = {},
    onApprovedWritingsClick: () -> Unit = {},
    onPendingPaymentsClick: () -> Unit = {},
    onVerifiedPaymentsClick: () -> Unit = {},
    onTotalUsersClick: () -> Unit = {},
    onAdminCountClick: () -> Unit = {},
    onEbooksClick: () -> Unit = {},
    totalPromotionalBanners: Int = 0,
    onPromotionalBannersClick: () -> Unit = {},
    isSuperAdmin: Boolean = false,
    onSuperAdminPaymentClick: () -> Unit = {},
    currentAdmin: User? = null,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val ttsAdminController = remember(context) {
        com.example.service.ZenAudioReaderManager(context, autoInitPlatformTts = false)
    }
    DisposableEffect(ttsAdminController) {
        onDispose {
            ttsAdminController.release()
        }
    }
    val ttsUiState by ttsAdminController.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg)
            .verticalScroll(scrollState)
            .padding(if (adaptiveSpec.isTablet) 20.dp else 16.dp)
    ) {
        Text(
            text = "📊 প্ল্যাটফর্ম ওভারভিউ & পরিসংখ্যান",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = AdminCatBlue
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (adaptiveSpec.isTablet) {
            data class OverviewStatItem(
                val label: String,
                val value: String,
                val accentColor: Color,
                val testTag: String,
                val onClick: () -> Unit
            )
            val statItems = listOf(
                OverviewStatItem("পেন্ডিং সাহিত্য", pendingWritings.toString(), AdminCatYellow, "stat_pending_writings", onPendingWritingsClick),
                OverviewStatItem("প্রকাশিত সাহিত্য", approvedWritings.toString(), AdminCatGreen, "stat_approved_writings", onApprovedWritingsClick),
                OverviewStatItem("পেন্ডিং পেমেন্ট", pendingPayments.toString(), AdminCatYellow, "stat_pending_payments", onPendingPaymentsClick),
                OverviewStatItem("ভেরিফাইড পেমেন্ট", verifiedPayments.toString(), AdminCatGreen, "stat_verified_payments", onVerifiedPaymentsClick),
                OverviewStatItem("মোট ইউজার", totalUsers.toString(), AdminCatBlack, "stat_total_users", onTotalUsersClick),
                OverviewStatItem("এডমিন সংখ্যা", "$adminCount/4", AdminCatBlack, "stat_admin_count", onAdminCountClick),
                OverviewStatItem("📚 মোট ইবুক", totalEbooks.toString(), AdminCatPurple, "stat_total_ebooks", onEbooksClick),
                OverviewStatItem("📝 মোট জমাকৃত লেখা", totalWritings.toString(), AdminCatGreen, "stat_total_writings", onApprovedWritingsClick),
                OverviewStatItem("🖼️ প্রমোশনাল ব্যানার", totalPromotionalBanners.toString(), AdminCatOrange, "stat_promotional_banners", onPromotionalBannersClick)
            )
            val columns = if (adaptiveSpec.isExpanded) 3 else 2
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_overview_adaptive_grid"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                statItems.chunked(columns).forEach { rowStats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowStats.forEach { stat ->
                            StatCard(
                                label = stat.label,
                                value = stat.value,
                                accentColor = stat.accentColor,
                                modifier = Modifier.weight(1f),
                                testTag = stat.testTag,
                                onClick = stat.onClick
                            )
                        }
                        repeat(columns - rowStats.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = "পেন্ডিং সাহিত্য",
                    value = pendingWritings.toString(),
                    accentColor = AdminCatYellow,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_pending_writings",
                    onClick = onPendingWritingsClick
                )
                StatCard(
                    label = "প্রকাশিত সাহিত্য",
                    value = approvedWritings.toString(),
                    accentColor = AdminCatGreen,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_approved_writings",
                    onClick = onApprovedWritingsClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = "পেন্ডিং পেমেন্ট",
                    value = pendingPayments.toString(),
                    accentColor = AdminCatYellow,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_pending_payments",
                    onClick = onPendingPaymentsClick
                )
                StatCard(
                    label = "ভেরিফাইড পেমেন্ট",
                    value = verifiedPayments.toString(),
                    accentColor = AdminCatGreen,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_verified_payments",
                    onClick = onVerifiedPaymentsClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = "মোট ইউজার",
                    value = totalUsers.toString(),
                    accentColor = AdminCatBlack,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_total_users",
                    onClick = onTotalUsersClick
                )
                StatCard(
                    label = "এডমিন সংখ্যা",
                    value = "$adminCount/4",
                    accentColor = AdminCatBlack,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_admin_count",
                    onClick = onAdminCountClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = "📚 মোট ইবুক",
                    value = totalEbooks.toString(),
                    accentColor = AdminCatPurple,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_total_ebooks",
                    onClick = onEbooksClick
                )
                StatCard(
                    label = "📝 মোট জমাকৃত লেখা",
                    value = totalWritings.toString(),
                    accentColor = AdminCatGreen,
                    modifier = Modifier.weight(1f),
                    testTag = "stat_total_writings",
                    onClick = onApprovedWritingsClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = "🖼️ প্রমোশনাল ব্যানার",
                    value = totalPromotionalBanners.toString(),
                    accentColor = AdminCatOrange,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "stat_promotional_banners",
                    onClick = onPromotionalBannersClick
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        @Composable
        fun AzureTtsControlCard() {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_azure_neural_tts_card"),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎧 উন্নত বাংলা ভয়েস (azure_neural_tts_enabled)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor3SkyBlue
                            )
                            Text(
                                text = if (ttsUiState.azureNeuralTtsEnabled) {
                                    "সুইচ: ON • নিরাপদ ক্লাউড প্রক্সি ছাড়া স্বয়ংক্রিয় ফ্রি অফলাইন বাংলা TTS সক্রিয়"
                                } else {
                                    "সুইচ: OFF (ডিফল্ট) • ১০০% ফ্রি অফলাইন বাংলা TTS সক্রিয়"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = PureBlackCardText
                            )
                        }
                        Switch(
                            checked = ttsUiState.azureNeuralTtsEnabled,
                            onCheckedChange = { enabled ->
                                val effectiveAdmin = currentAdmin ?: User(
                                    id = "admin_session",
                                    email = "admin@sahityericcheghuri.com",
                                    name = "Admin",
                                    role = User.ROLE_ADMIN,
                                    isSuperAdmin = isSuperAdmin
                                )
                                val res = ttsAdminController.setAzureNeuralTtsEnabled(effectiveAdmin, enabled)
                                if (res.isFailure) {
                                    android.widget.Toast.makeText(
                                        context,
                                        res.exceptionOrNull()?.localizedMessage ?: "অনুমতি নেই",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.testTag("admin_azure_neural_tts_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "নিরাপত্তা নীতি: APK-এ কোনো Azure Secret Key সংরক্ষিত নেই। সুইচ OFF থাকলে বা সার্ভার প্রক্সি না থাকলে সব ইউজার স্বয়ংক্রিয়ভাবে উন্নত অফলাইন বাংলা TTS শুনবেন।",
                        style = MaterialTheme.typography.labelSmall,
                        color = CategoryColor1Black
                    )
                }
            }
        }

        @Composable
        fun SuperAdminPaymentCard() {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSuperAdminPaymentClick() }
                    .testTag("super_admin_payment_viewer_card"),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = CategoryColor2RoyalPurple,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🔐 সিকিউর পেমেন্ট ডিটেইলস ভিউয়ার",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                        Text(
                            text = "সুপার এডমিন ও ডেভেলপার ওনলি • সংরক্ষিত ২-লেয়ার পিন ভেরিফিকেশন সহ",
                            style = MaterialTheme.typography.bodySmall,
                            color = CategoryColor1Black
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = CategoryColor2RoyalPurple
                    )
                }
            }
        }

        if (adaptiveSpec.isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1.15f)) {
                    AdminAppUpdateControlCard()
                }
                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AzureTtsControlCard()
                    if (isSuperAdmin) {
                        SuperAdminPaymentCard()
                    }
                }
            }
        } else {
            AzureTtsControlCard()
            Spacer(modifier = Modifier.height(14.dp))
            AdminAppUpdateControlCard()
            if (isSuperAdmin) {
                Spacer(modifier = Modifier.height(14.dp))
                SuperAdminPaymentCard()
            }
        }
    }

}

@Composable
fun AdminAppUpdateControlCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentInstalledBuild = com.example.BuildConfig.VERSION_CODE
    val currentInstalledVersionName = com.example.BuildConfig.VERSION_NAME

    var latestBuildText by remember { mutableStateOf(currentInstalledBuild.toString()) }
    var isForceUpdate by remember { mutableStateOf(false) }
    var updateMessage by remember {
        mutableStateOf(com.example.service.UpdateChecker.DEFAULT_UPDATE_MESSAGE_BN)
    }
    var releaseNotes by remember {
        mutableStateOf("উন্নত Royal Plum থিম, দ্রুততর পারফরম্যান্স ও নতুন ফিচার যুক্ত করা হয়েছে।")
    }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var previewConfig by remember { mutableStateOf<com.example.service.UpdateConfig?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        try {
            val data = com.example.service.UpdateChecker.fetchUpdateConfigFromFirestore()
            val parsed = com.example.service.UpdateChecker.parseUpdateConfig(data)
            if (parsed != null) {
                latestBuildText = parsed.latestBuildNumber.toString()
                isForceUpdate = parsed.isForceUpdate
                updateMessage = parsed.updateMessage
                releaseNotes = parsed.releaseNotes ?: ""
            }
        } catch (_: Exception) {
            // Keep defaults if offline or not yet configured
        }
    }

    previewConfig?.let { cfg ->
        com.example.service.AppUpdatePopupDialog(
            config = cfg,
            onDismissNonForce = { previewConfig = null },
            onForceRecoveryDismiss = { previewConfig = null },
            onLaunchPlayStore = {
                com.example.service.UpdateChecker.launchPlayStore(
                    context,
                    com.example.service.UpdateChecker.PLAY_STORE_URL
                )
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_app_update_control_card"),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📲 অ্যাপ আপডেট পপআপ কন্ট্রোল (Google Play Update)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor2RoyalPurple
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "বর্তমান অ্যাপ ভার্সন: v$currentInstalledVersionName (Build #$currentInstalledBuild) • প্লে স্টোরে নতুন ভার্সন দিলে এখান থেকে বিল্ড নম্বর বাড়িয়ে পাবলিশ করলেই সব ইউজার ও এডমিনের ফোনে আপডেট পপআপ শো হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureBlackCardText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = latestBuildText,
                    onValueChange = { input ->
                        latestBuildText = input.filter { it.isDigit() }
                    },
                    label = { Text("প্লে স্টোর লেটেস্ট বিল্ড নম্বর (যেমন: ${currentInstalledBuild + 1})") },
                    colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_update_build_number_input")
                )
                OutlinedButton(
                    onClick = {
                        val currentVal = latestBuildText.toIntOrNull() ?: currentInstalledBuild
                        latestBuildText = (currentVal + 1).toString()
                    },
                    modifier = Modifier.testTag("admin_increment_build_btn")
                ) {
                    Text("+১ বিল্ড")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "জরুরি বাধ্যতামূলক আপডেট (Force Update)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PureBlackCardText
                    )
                    Text(
                        text = if (isForceUpdate) {
                            "চালু: ইউজারকে অবশ্যই প্লে স্টোর থেকে আপডেট করতে হবে"
                        } else {
                            "বন্ধ: ইউজার 'পরে করবো' বা 'আপডেট করুন' বেছে নিতে পারবেন"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CategoryColor1Black
                    )
                }
                Switch(
                    checked = isForceUpdate,
                    onCheckedChange = { isForceUpdate = it },
                    modifier = Modifier.testTag("admin_force_update_switch")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = updateMessage,
                onValueChange = { updateMessage = it },
                label = { Text("আপডেট পপআপ বার্তা (Update Message)") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_message_input"),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = releaseNotes,
                onValueChange = { releaseNotes = it },
                label = { Text("নতুন সংস্করণে যা থাকছে (Release Notes)") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_release_notes_input"),
                maxLines = 4
            )

            statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val parsedBuild = latestBuildText.toIntOrNull()?.takeIf { it > 0 } ?: (currentInstalledBuild + 1)
                        previewConfig = com.example.service.UpdateConfig(
                            latestBuildNumber = parsedBuild,
                            isForceUpdate = isForceUpdate,
                            updateMessage = updateMessage.trim().ifEmpty {
                                com.example.service.UpdateChecker.DEFAULT_UPDATE_MESSAGE_BN
                            },
                            releaseNotes = releaseNotes.trim().ifEmpty { null }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_preview_update_popup_btn")
                ) {
                    Text("প্রিভিউ পপআপ")
                }

                Button(
                    onClick = {
                        val parsedBuild = latestBuildText.toIntOrNull()
                        if (parsedBuild == null || parsedBuild <= 0) {
                            Toast.makeText(context, "সঠিক বিল্ড নম্বর দিন (যেমন: ${currentInstalledBuild + 1})", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val cfg = com.example.service.UpdateConfig(
                            latestBuildNumber = parsedBuild,
                            isForceUpdate = isForceUpdate,
                            updateMessage = updateMessage.trim().ifEmpty {
                                com.example.service.UpdateChecker.DEFAULT_UPDATE_MESSAGE_BN
                            },
                            releaseNotes = releaseNotes.trim().ifEmpty { null }
                        )
                        isSaving = true
                        statusMessage = null
                        scope.launch {
                            val res = com.example.service.UpdateChecker.saveUpdateConfigToFirestore(cfg)
                            isSaving = false
                            if (res.isSuccess) {
                                statusMessage = "✅ সফলভাবে সেভ হয়েছে! Build #$parsedBuild-এর চেয়ে পুরোনো সব ফোনে পপআপ শো হবে।"
                                Toast.makeText(
                                    context,
                                    "আপডেট পপআপ কনফিগারেশন সব ইউজারের জন্য প্রকাশিত হয়েছে!",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                statusMessage = "❌ সেভ করা যায়নি: ${res.exceptionOrNull()?.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"}"
                                Toast.makeText(
                                    context,
                                    "সেভ করতে সমস্যা হয়েছে",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_save_update_config_btn")
                ) {
                    Text(if (isSaving) "সেভ হচ্ছে..." else "সেভ ও পাবলিশ")
                }
            }
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureBlackCardText
                )
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "দেখুন",
                        modifier = Modifier.size(16.dp),
                        tint = CategoryColor2RoyalPurple
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
    }
}

@Composable
fun WritingManagementTab(
    pendingList: List<Writing>,
    approvedList: List<Writing>,
    rejectedList: List<Writing>,
    correctionList: List<Writing>,
    initialSubTab: Int = 0,
    onApprove: (String) -> Unit,
    onReject: (String, String) -> Unit,
    onRequestCorrection: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onUnpublish: (String) -> Unit = {},
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    var subTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var selectedWritingForAction by remember { mutableStateOf<Writing?>(null) }
    var writingToDelete by remember { mutableStateOf<Writing?>(null) }
    var actionReason by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("") } // "reject", "correction"

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            OutlinedButton(
                onClick = { subTab = 0 },
                modifier = Modifier.testTag("subtab_pending")
            ) { Text("পেন্ডিং (${pendingList.size})") }

            OutlinedButton(
                onClick = { subTab = 1 },
                modifier = Modifier.testTag("subtab_approved")
            ) { Text("প্রকাশিত (${approvedList.size})") }

            OutlinedButton(
                onClick = { subTab = 2 },
                modifier = Modifier.testTag("subtab_rejected")
            ) { Text("বাতিল (${rejectedList.size})") }
        }

        val activeList = when (subTab) {
            0 -> pendingList
            1 -> approvedList
            else -> rejectedList
        }

        @Composable
        fun WritingCard(writing: Writing, modifier: Modifier = Modifier) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = adminWhiteCardColors(),
                border = adminWhiteCardBorder(),
                elevation = adminWhiteCardElevation()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = writing.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Text(
                            text = writing.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminCatGreen
                        )
                    }
                    Text(
                        text = "লেখক: ${writing.authorName} (${writing.authorEmail})",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                    if (writing.transactionId.isNotBlank() || writing.paymentScreenshotUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "💳 UTR / Trx ID: ${writing.transactionId.ifBlank { "N/A" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminCatBlue
                        )
                        if (writing.paymentScreenshotUrl.isNotBlank()) {
                            Text(
                                text = "🖼️ পেমেন্ট স্ক্রিনশট প্রুফ: ${writing.paymentScreenshotUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminCatBlue
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = writing.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdminPrimaryText,
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (writing.status == Writing.STATUS_PENDING) {
                            Button(
                                onClick = { onApprove(writing.id) },
                                modifier = Modifier.testTag("approve_${writing.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                                Text(if (writing.transactionId.isNotBlank()) "ভেরিফাই ও অনুমোদন" else "অনুমোদন")
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            OutlinedButton(
                                onClick = {
                                    selectedWritingForAction = writing
                                    actionType = "reject"
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed),
                                border = BorderStroke(1.dp, AdminCatRed),
                                modifier = Modifier.testTag("reject_${writing.id}")
                            ) {
                                Text("বাতিল")
                            }
                        } else if (writing.status == Writing.STATUS_APPROVED) {
                            OutlinedButton(
                                onClick = { onUnpublish(writing.id) },
                                modifier = Modifier.testTag("unpublish_${writing.id}"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed),
                                border = BorderStroke(1.dp, AdminCatRed)
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অপ্রকাশিত করুন")
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { writingToDelete = writing },
                            modifier = Modifier.testTag("delete_${writing.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = AdminCatRed)
                        }
                    }
                }
            }
        }

        if (activeList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("এই তালিকায় কোনো সাহিত্য নেই।")
            }
        } else {
            LazyColumn(modifier = Modifier.padding(12.dp)) {
                if (adaptiveSpec.isExpanded) {
                    items(activeList.chunked(2)) { rowWritings ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowWritings.forEach { writing ->
                                WritingCard(writing = writing, modifier = Modifier.weight(1f))
                            }
                            if (rowWritings.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(activeList) { writing ->
                        WritingCard(writing = writing)
                    }
                }
            }
        }
    }

    // Deletion Confirmation Dialog (#7 Requirement)
    if (writingToDelete != null) {
        AlertDialog(
            onDismissRequest = { writingToDelete = null },
            containerColor = AdminWhiteBg,
            title = { Text("লেখাটি মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
            text = { Text("আপনি কি নিশ্চিতভাবে '${writingToDelete?.title}' লেখাটি মুছে ফেলতে চান? এই কাজটি পুনরায় ফিরিয়ে আনা নাও যেতে পারে।", color = AdminSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        writingToDelete?.let { onDelete(it.id) }
                        writingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("স্থায়ীভাবে মুছে ফেলুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { writingToDelete = null }) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }

    // Reason Dialog
    if (selectedWritingForAction != null) {
        AlertDialog(
            onDismissRequest = { selectedWritingForAction = null },
            containerColor = AdminWhiteBg,
            title = { Text(if (actionType == "reject") "লেখা বাতিলের কারণ" else "সংশোধনের নির্দেশ", color = AdminPrimaryText) },
            text = {
                OutlinedTextField(
                    value = actionReason,
                    onValueChange = { actionReason = it },
                    label = { Text("কারণ / বিস্তারিত মন্তব্য") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedWritingForAction?.let { w ->
                            if (actionType == "reject") onReject(w.id, actionReason)
                            else onRequestCorrection(w.id, actionReason)
                        }
                        selectedWritingForAction = null
                        actionReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (actionType == "reject") AdminCatRed else AdminCatBlue, contentColor = Color.White)
                ) { Text("কনফার্ম করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { selectedWritingForAction = null }) { Text("বাতিল", color = AdminSecondaryText) }
            }
        )
    }
}

@Composable
fun NoticeManagementTab(
    noticeList: List<AppBanner>,
    onCreateNotice: (String, String, String, Int) -> Unit,
    onToggleNoticeStatus: (AppBanner) -> Unit,
    onUpdateNotice: (AppBanner) -> Unit,
    onDeleteNotice: (String) -> Unit,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPublishing by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var expiryDaysText by remember { mutableStateOf("0") }

    var noticeToDelete by remember { mutableStateOf<AppBanner?>(null) }
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📢 এডমিন নোটিশ ও বার্তা (${noticeList.size})",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("create_notice_btn")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Text("নতুন নোটিশ")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        @Composable
        fun NoticeCard(notice: AppBanner, modifier: Modifier = Modifier) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = adminWhiteCardColors(),
                border = adminWhiteCardBorder(),
                elevation = adminWhiteCardElevation()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (notice.isActive) AdminCatGreen.copy(alpha = 0.14f) else AdminCatRed.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (notice.isActive) "প্রকাশিত (Active)" else "ড্রাফট (Inactive)",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (notice.isActive) AdminCatGreen else AdminCatRed
                            )
                        }

                        Text(
                            text = sdf.format(Date(notice.date)),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = notice.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminPrimaryText
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = notice.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdminSecondaryText
                    )

                    if (notice.imageUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🖼️ ফটো লিংক: ${notice.imageUrl}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminCatBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onToggleNoticeStatus(notice) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (notice.isActive) AdminCatRed else AdminCatGreen),
                            border = BorderStroke(1.dp, if (notice.isActive) AdminCatRed else AdminCatGreen),
                            modifier = Modifier.testTag("toggle_notice_${notice.id}")
                        ) {
                            Text(if (notice.isActive) "আনপাবলিশ" else "পাবলিশ")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { noticeToDelete = notice },
                            modifier = Modifier.testTag("delete_notice_${notice.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = AdminCatRed)
                        }
                    }
                }
            }
        }

        if (noticeList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("কোনো প্রকাশিত বা ড্রাফট বার্তা নেই।")
            }
        } else {
            LazyColumn {
                if (adaptiveSpec.isExpanded) {
                    items(noticeList.chunked(2)) { rowNotices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowNotices.forEach { notice ->
                                NoticeCard(notice = notice, modifier = Modifier.weight(1f))
                            }
                            if (rowNotices.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(noticeList) { notice ->
                        NoticeCard(notice = notice)
                    }
                }
            }
        }
    }

    // Create Notice Dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = AdminWhiteBg,
            title = { Text("📢 নতুন এডমিন বার্তা প্রকাশ করুন", color = AdminPrimaryText) },
            text = {
                Column {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("বিজ্ঞপ্তির শিরোনাম *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("বিজ্ঞপ্তির মূল মেসেজ *") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("ছবি / ইউআরএল লিংক (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = expiryDaysText,
                        onValueChange = { expiryDaysText = it },
                        label = { Text("মেয়াদ (দিনে, ০ হলে অনির্দিষ্টকাল)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isPublishing,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                    onClick = {
                        if (isPublishing) return@Button
                        val trimmedTitle = title.trim()
                        val trimmedMessage = message.trim()
                        val trimmedImageUrl = imageUrl.trim()

                        if (trimmedTitle.isBlank() || trimmedMessage.isBlank()) {
                            Toast.makeText(context, "বিজ্ঞপ্তির শিরোনাম এবং মেসেজ প্রদান করুন।", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isPublishing = true
                        val expiryDays = expiryDaysText.toIntOrNull() ?: 0

                        scope.launch(Dispatchers.Main) {
                            try {
                                onCreateNotice(trimmedTitle, trimmedMessage, trimmedImageUrl, expiryDays)
                                Toast.makeText(context, "নোটিশ সফলভাবে প্রকাশিত হয়েছে!", Toast.LENGTH_SHORT).show()
                                title = ""
                                message = ""
                                imageUrl = ""
                                expiryDaysText = "0"
                                isPublishing = false
                                showCreateDialog = false
                            } catch (e: Exception) {
                                isPublishing = false
                                android.util.Log.e("AdminDashboardScreen", "Error publishing notice: ${e.javaClass.name} - ${e.message}", e)
                                val errorMsg = if (e.message?.contains("network", ignoreCase = true) == true || e is java.io.IOException) {
                                    "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। পরে আবার চেষ্টা করুন।"
                                } else {
                                    "নোটিশ প্রকাশ করা যায়নি। আবার চেষ্টা করুন।"
                                }
                                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    if (isPublishing) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("প্রকাশ করা হচ্ছে...")
                        }
                    } else {
                        Text("প্রকাশ করুন")
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    enabled = !isPublishing,
                    onClick = { 
                        if (!isPublishing) showCreateDialog = false 
                    }
                ) {
                    Text("বাতিল", color = AdminCatRed)
                }
            }
        )
    }

    // Delete Notice Confirmation Dialog
    if (noticeToDelete != null) {
        AlertDialog(
            onDismissRequest = { noticeToDelete = null },
            containerColor = AdminWhiteBg,
            title = { Text("বিজ্ঞপ্তি মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
            text = { Text("আপনি কি নিশ্চিতভাবে '${noticeToDelete?.title}' বিজ্ঞপ্তিটি মুছে ফেলতে চান? এই কাজটি পুনরায় ফিরিয়ে আনা যাবে না।", color = AdminSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        noticeToDelete?.let { onDeleteNotice(it.id) }
                        noticeToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("স্থায়ীভাবে মুছে ফেলুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { noticeToDelete = null }) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }
}

@Composable
fun AdminAuditLogsTab(
    actionLogs: List<AdminAction>,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale("bn", "BD")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg)
            .padding(12.dp)
    ) {
        Text(
            text = "📜 এডমিন অ্যাকশন লগের রেকর্ড (${actionLogs.size})",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = AdminCatBlack
        )

        Spacer(modifier = Modifier.height(12.dp))

        @Composable
        fun AuditLogCard(log: AdminAction, modifier: Modifier = Modifier) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                colors = adminWhiteCardColors(),
                border = adminWhiteCardBorder(),
                elevation = adminWhiteCardElevation()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = when (log.actionType) {
                                "delete_writing", "delete_notice", "reject_writing", "reject_payment" -> AdminCatRed.copy(alpha = 0.14f)
                                "approve_writing", "verify_payment" -> AdminCatGreen.copy(alpha = 0.14f)
                                "create_notice", "edit_notice" -> AdminCatBlue.copy(alpha = 0.14f)
                                else -> AdminBorderLight
                            }
                        ) {
                            Text(
                                text = when (log.actionType) {
                                    "delete_writing" -> "🗑 লেখা মুছে ফেলা"
                                    "delete_notice" -> "🗑 নোটিশ মুছে ফেলা"
                                    "approve_writing" -> "✅ লেখা অনুমোদন"
                                    "reject_writing" -> "❌ লেখা বাতিল"
                                    "create_notice" -> "📢 নোটিশ তৈরি"
                                    "edit_notice" -> "✏️ নোটিশ এডিট"
                                    "verify_payment" -> "💳 পেমেন্ট ভেরিফাই"
                                    "reject_payment" -> "💳 পেমেন্ট বাতিল"
                                    else -> log.actionType
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = when (log.actionType) {
                                    "delete_writing", "delete_notice", "reject_writing", "reject_payment" -> AdminCatRed
                                    "approve_writing", "verify_payment" -> AdminCatGreen
                                    "create_notice", "edit_notice" -> AdminCatBlue
                                    else -> AdminPrimaryText
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = sdf.format(Date(log.createdAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "এডমিন: ${log.adminEmail}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AdminCatBlack
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = log.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                }
            }
        }

        if (actionLogs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("এখনো কোনো এডমিন অ্যাকশন রেকর্ড তৈরি হয়নি।", color = AdminSecondaryText)
            }
        } else {
            LazyColumn {
                if (adaptiveSpec.isExpanded) {
                    items(actionLogs.chunked(2)) { rowLogs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowLogs.forEach { log ->
                                AuditLogCard(log = log, modifier = Modifier.weight(1f))
                            }
                            if (rowLogs.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(actionLogs) { log ->
                        AuditLogCard(log = log)
                    }
                }
            }
        }
    }

}

@Composable
fun PaymentVerificationTab(
    paymentsList: List<Payment>,
    initialFilter: String = "all",
    allPlans: List<MembershipPlan> = emptyList(),
    systemEnabled: Boolean = true,
    phonePeQrConfig: PhonePeQrConfig = PhonePeQrConfig(),
    onUpdatePhonePeQrConfig: (PhonePeQrConfig) -> Unit = {},
    onUpdateSystemEnabled: (Boolean) -> Unit = {},
    onUpdatePlan: (MembershipPlan) -> Unit = {},
    onCreatePlan: (MembershipPlan) -> Unit = {},
    onVerify: (Payment) -> Unit,
    onReject: (Payment, String) -> Unit,
    onRequestMoreInfo: (Payment, String) -> Unit,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }

    var paymentToReject by remember { mutableStateOf<Payment?>(null) }
    var rejectionReason by remember { mutableStateOf("") }

    var paymentForMoreInfo by remember { mutableStateOf<Payment?>(null) }
    var moreInfoMessage by remember { mutableStateOf("") }

    var previewScreenshotUrl by remember { mutableStateOf<String?>(null) }
    var processingPaymentIds by remember { mutableStateOf(setOf<String>()) }
    var showPlanManagerDialog by remember { mutableStateOf(false) }
    var showPhonePeQrConfigDialog by remember { mutableStateOf(false) }

    val filteredList = remember(paymentsList, selectedFilter) {
        when (selectedFilter) {
            "pending" -> paymentsList.filter { it.status == Payment.STATUS_PENDING }
            "verified" -> paymentsList.filter { it.status == Payment.STATUS_VERIFIED }
            "more_info" -> paymentsList.filter { it.status == Payment.STATUS_MORE_INFO }
            "rejected" -> paymentsList.filter { it.status == Payment.STATUS_REJECTED }
            else -> paymentsList
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "💳 পেমেন্ট ও সদস্যপদ যাচাইকরণ",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { showPhonePeQrConfigDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("admin_phonepe_qr_settings_btn")
                ) {
                    Icon(imageVector = Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PhonePe QR", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { showPlanManagerDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("admin_manage_plans_btn")
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("প্ল্যান (${allPlans.size})", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // PhonePe QR Readiness Status Banner for Admin
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clickable { showPhonePeQrConfigDialog = true },
            shape = RoundedCornerShape(10.dp),
            color = if (phonePeQrConfig.isQrReadyForPayment())
                androidx.compose.ui.graphics.Color(0xFF2E7D32).copy(alpha = 0.12f)
            else
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!phonePeQrConfig.enabled) {
                        "PhonePe Static QR: নিষ্ক্রিয় (ট্যাপ করে চালু করুন)"
                    } else if (phonePeQrConfig.isQrReadyForPayment()) {
                        "PhonePe Static QR: সক্রিয় ✅ (${phonePeQrConfig.payeeDisplayName})"
                    } else {
                        "PhonePe Static QR: QR Image HTTPS URL সেট করা হয়নি ⚠️ (ট্যাপ করে সেট করুন)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (phonePeQrConfig.isQrReadyForPayment())
                        androidx.compose.ui.graphics.Color(0xFF2E7D32)
                    else
                        MaterialTheme.colorScheme.onSecondaryContainer
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "all",
                onClick = { selectedFilter = "all" },
                label = { Text("সব (${paymentsList.size})") }
            )
            FilterChip(
                selected = selectedFilter == "pending",
                onClick = { selectedFilter = "pending" },
                label = { Text("পেন্ডিং (${paymentsList.count { it.status == Payment.STATUS_PENDING }})") }
            )
            FilterChip(
                selected = selectedFilter == "verified",
                onClick = { selectedFilter = "verified" },
                label = { Text("ভেরিফাইড (${paymentsList.count { it.status == Payment.STATUS_VERIFIED }})") }
            )
            FilterChip(
                selected = selectedFilter == "more_info",
                onClick = { selectedFilter = "more_info" },
                label = { Text("তথ্য প্রয়োজন (${paymentsList.count { it.status == Payment.STATUS_MORE_INFO }})") }
            )
            FilterChip(
                selected = selectedFilter == "rejected",
                onClick = { selectedFilter = "rejected" },
                label = { Text("বাতিল (${paymentsList.count { it.status == Payment.STATUS_REJECTED }})") }
            )
        }

        @Composable
        fun PaymentItemCard(pay: Payment, modifier: Modifier = Modifier) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("pay_card_${pay.id}"),
                colors = adminWhiteCardColors(),
                border = adminWhiteCardBorder(),
                shape = RoundedCornerShape(14.dp),
                elevation = adminWhiteCardElevation()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header Row: Amount & Category & Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "পরিমাণ: ₹${pay.amount.toInt()}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Text(
                                text = "ধরন: ${when(pay.paymentType) {
                                    Payment.TYPE_REGISTRATION -> "সাহিত্যিক নিবন্ধন"
                                    Payment.TYPE_WRITING_PUBLISH -> "লেখা প্রকাশ ফি"
                                    Payment.TYPE_MONTHLY_SUPPORT -> "মাসিক সাহিত্য সহায়তা"
                                    else -> "পেমেন্ট"
                                }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AdminCatGreen
                            )
                            if (pay.planName.isNotBlank()) {
                                Text(
                                    text = "প্ল্যান: ${pay.planName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AdminCatBlue
                                )
                            }
                            Text(
                                text = "মাধ্যম: ${pay.paymentMethodLabelBn()}" +
                                    if (pay.orderReference.isNotBlank()) " • Ref: ${pay.orderReference}" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (pay.isPhonePeQrPayment())
                                    AdminCatPurple
                                else
                                    AdminSecondaryText
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when (pay.status) {
                                Payment.STATUS_VERIFIED -> AdminCatGreen.copy(alpha = 0.15f)
                                Payment.STATUS_REJECTED -> AdminCatRed.copy(alpha = 0.15f)
                                Payment.STATUS_MORE_INFO -> AdminCatOrange.copy(alpha = 0.15f)
                                else -> AdminCatYellow.copy(alpha = 0.18f)
                            }
                        ) {
                            Text(
                                text = when (pay.status) {
                                    Payment.STATUS_VERIFIED -> "ভেরিফাইড ✅"
                                    Payment.STATUS_REJECTED -> "বাতিল ❌"
                                    Payment.STATUS_MORE_INFO -> "তথ্য প্রয়োজন ⚠️"
                                    else -> "পেন্ডিং ⏳"
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when (pay.status) {
                                    Payment.STATUS_VERIFIED -> AdminCatGreen
                                    Payment.STATUS_REJECTED -> AdminCatRed
                                    Payment.STATUS_MORE_INFO -> AdminCatOrange
                                    else -> AdminCatYellow
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Applicant Info
                    Text(text = "আবেদনকারী: ${pay.userName} (${pay.userEmail})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = AdminPrimaryText)
                    Text(
                        text = "ইউজার আইডি (UID): ${pay.userId.ifBlank { "উল্লেখ নেই" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminSecondaryText
                    )
                    if (pay.userPhone.isNotBlank()) {
                        Text(text = "ফোন: ${pay.userPhone}", style = MaterialTheme.typography.bodySmall, color = AdminSecondaryText)
                    }

                    // Third Party / Sender Information Highlight (#1, #2, #3, #4)
                    if (pay.isThirdPartyPayment) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AdminWhiteBg,
                            border = BorderStroke(1.dp, AdminBorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = AdminCatBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "অন্যের ফোন বা একাউন্ট থেকে প্রেরিত",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AdminCatBlue
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "প্রেরকের নাম: ${if (pay.senderName.isNotBlank()) pay.senderName else "উল্লেখ নেই"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminPrimaryText
                                )
                                Text(
                                    text = "প্রেরকের নম্বর/UPI: ${if (pay.senderMobileOrUpi.isNotBlank()) pay.senderMobileOrUpi else "উল্লেখ নেই"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminPrimaryText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // UTR & Date/Time
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AdminWhiteBg)
                            .border(1.dp, AdminBorderLight, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UTR Ref: ${pay.utrRef}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatBlue
                            )
                            if (pay.paymentDate.isNotBlank() || pay.paymentTime.isNotBlank()) {
                                Text(
                                    text = "তারিখ ও সময়: ${pay.paymentDate} ${pay.paymentTime}".trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminSecondaryText
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(pay.utrRef))
                                Toast.makeText(context, "UTR কপি হয়েছে", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("copy_pay_utr_${pay.id}")
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "কপি", tint = AdminCatBlue)
                        }
                    }

                    // Screenshot Preview
                    if (pay.screenshotUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AdminWhiteBg)
                                .border(1.dp, AdminBorderLight, RoundedCornerShape(8.dp))
                                .clickable { previewScreenshotUrl = pay.screenshotUrl }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = pay.screenshotUrl,
                                contentDescription = "Payment Screenshot Thumbnail",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("পেমেন্ট স্ক্রিনশট সংযুক্ত আছে", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AdminPrimaryText)
                                Text("বড় আকারে দেখতে ট্যাপ করুন", style = MaterialTheme.typography.labelSmall, color = AdminCatPurple)
                            }
                            Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = AdminCatPurple)
                        }
                    }

                    if (pay.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "নোট: ${pay.note}", style = MaterialTheme.typography.bodySmall, color = AdminPrimaryText)
                    }

                    if (pay.adminMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "এডমিন বার্তা: ${pay.adminMessage}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (pay.status == Payment.STATUS_REJECTED) AdminCatRed else AdminCatBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Buttons (Pending or More Info)
                    if (pay.status == Payment.STATUS_PENDING || pay.status == Payment.STATUS_MORE_INFO) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isProcessing = processingPaymentIds.contains(pay.id) || pay.status == Payment.STATUS_VERIFIED
                            Button(
                                onClick = {
                                    if (!isProcessing) {
                                        processingPaymentIds = processingPaymentIds + pay.id
                                        onVerify(pay)
                                    }
                                },
                                enabled = !isProcessing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("verify_pay_${pay.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdminCatGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                if (processingPaymentIds.contains(pay.id)) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("অনুমোদন ✅", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    paymentForMoreInfo = pay
                                    moreInfoMessage = ""
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                                border = BorderStroke(1.dp, AdminCatBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("more_info_pay_${pay.id}")
                            ) {
                                Text("তথ্য চান ⚠️", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    paymentToReject = pay
                                    rejectionReason = ""
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reject_pay_${pay.id}"),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = AdminCatRed
                                ),
                                border = BorderStroke(1.dp, AdminCatRed)
                            ) {
                                Text("বাতিল ❌", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("এই ফিল্টারে কোনো পেমেন্ট রেকর্ড নেই।")
            }
        } else {
            LazyColumn(modifier = Modifier.padding(horizontal = 12.dp)) {
                if (adaptiveSpec.isExpanded) {
                    items(filteredList.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowPayments ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowPayments.forEach { pay ->
                                PaymentItemCard(pay = pay, modifier = Modifier.weight(1f))
                            }
                            if (rowPayments.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredList, key = { it.id }) { pay ->
                        PaymentItemCard(pay = pay)
                    }
                }
            }
        }
    }

    // Rejection Reason Dialog (#7)
    if (paymentToReject != null) {
        AlertDialog(
            onDismissRequest = { paymentToReject = null },
            containerColor = AdminWhiteBg,
            title = { Text("পেমেন্ট বাতিলের কারণ উল্লেখ করুন", color = AdminPrimaryText) },
            text = {
                Column {
                    Text(
                        text = "ব্যবহারকারীকে বাতিলের সঠিক কারণ জানানো হবে যাতে তারা সঠিক তথ্য দিয়ে পুনরায় চেষ্টা করতে পারেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick reason chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rejectionReason = "সঠিক ট্রানজেকশন/UTR আইডি পাওয়া যায়নি।" },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ভুল UTR", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { rejectionReason = "ব্যাংক অ্যাকাউন্টে টাকা জমা হয়নি।" },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("জমা হয়নি", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        label = { Text("বাতিলের বিস্তারিত কারণ *") },
                        placeholder = { Text("যেমন: উল্লেখিত UTR অ্যাকাউন্টের সাথে মিলছে না।") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = rejectionReason.ifBlank { "পেমেন্ট তথ্য যাচাই করা সম্ভব হয়নি।" }
                        paymentToReject?.let { onReject(it, reason) }
                        paymentToReject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("বাতিল নিশ্চিত করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { paymentToReject = null }) {
                    Text("ফিরে যান", color = AdminSecondaryText)
                }
            }
        )
    }

    // Request More Info Dialog (#8)
    if (paymentForMoreInfo != null) {
        AlertDialog(
            onDismissRequest = { paymentForMoreInfo = null },
            containerColor = AdminWhiteBg,
            title = { Text("অতিরিক্ত তথ্যের অনুরোধ পাঠান", color = AdminPrimaryText) },
            text = {
                Column {
                    Text(
                        text = "ব্যবহারকারীকে কী অতিরিক্ত তথ্য বা স্পষ্ট স্ক্রিনশট দিতে হবে তা লিখে পাঠান।",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = moreInfoMessage,
                        onValueChange = { moreInfoMessage = it },
                        label = { Text("প্রয়োজনীয় তথ্যের বিবরণ *") },
                        placeholder = { Text("যেমন: প্রেরকের ব্যাংক অ্যাকাউন্টের শেষ ৪ ডিজিট বা স্পষ্ট স্ক্রিনশট দিন।") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val msg = moreInfoMessage.ifBlank { "অনুগ্রহ করে সঠিক পেমেন্ট স্ক্রিনশট ও তথ্য পুনরায় জমা দিন।" }
                        paymentForMoreInfo?.let { onRequestMoreInfo(it, msg) }
                        paymentForMoreInfo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatBlue, contentColor = Color.White)
                ) {
                    Text("মেসেজ পাঠান")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { paymentForMoreInfo = null }) {
                    Text("বাতিল", color = AdminCatRed)
                }
            }
        )
    }

    // Screenshot Fullscreen Preview Dialog
    if (previewScreenshotUrl != null) {
        AlertDialog(
            onDismissRequest = { previewScreenshotUrl = null },
            containerColor = AdminWhiteBg,
            title = { Text("পেমেন্ট স্ক্রিনশট প্রিভিউ", color = AdminPrimaryText) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = previewScreenshotUrl,
                        contentDescription = "Payment Full Screenshot",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { previewScreenshotUrl = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatPurple, contentColor = Color.White)
                ) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }

    // Membership Plans Control Dialog
    var editingPlan by remember { mutableStateOf<MembershipPlan?>(null) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }

    if (showPlanManagerDialog) {
        AlertDialog(
            onDismissRequest = { showPlanManagerDialog = false },
            containerColor = AdminWhiteBg,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📋 সদস্যপদ প্ল্যান কন্ট্রোল", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AdminPrimaryText)
                    IconButton(onClick = { showCreatePlanDialog = true }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "নতুন প্ল্যান", tint = AdminCatGreen)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Master System Switch (settings/membership_plans.system_enabled)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = adminWhiteCardColors(),
                        border = adminWhiteCardBorder()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "সদস্যপদ প্ল্যান সিস্টেম সক্রিয়",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminPrimaryText
                                )
                                Text(
                                    text = if (systemEnabled) "ইউজাররা সক্রিয় প্ল্যানগুলো দেখতে ও নির্বাচন করতে পারবেন" else "সকল প্ল্যান সাময়িকভাবে বন্ধ আছে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminSecondaryText
                                )
                            }
                            Switch(
                                checked = systemEnabled,
                                onCheckedChange = { onUpdateSystemEnabled(it) },
                                modifier = Modifier.testTag("admin_plan_system_enabled_switch")
                            )
                        }
                    }

                    Text(
                        text = "ব্যবহারকারীদের জন্য সক্রিয় বা নিষ্ক্রিয় প্ল্যান, ক্রম (order), মেয়াদ ও মূল্য এখান থেকে নিয়ন্ত্রণ করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    if (allPlans.isEmpty()) {
                        Text("কোনো প্ল্যান লোড হয়নি।", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        allPlans.sortedBy { it.displayOrder }.forEach { plan ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = adminWhiteCardColors(),
                                border = adminWhiteCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "#${plan.displayOrder} ${plan.name}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = AdminPrimaryText)
                                        Text(text = "মূল্য: ₹${plan.price.toInt()} | মেয়াদ: ${plan.durationMonths} মাস (${plan.durationDays} দিন)", style = MaterialTheme.typography.labelSmall, color = AdminCatGreen)
                                        if (plan.description.isNotBlank()) {
                                            Text(text = plan.description, style = MaterialTheme.typography.labelSmall, color = AdminSecondaryText, maxLines = 2)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { editingPlan = plan }) {
                                            Icon(imageVector = Icons.Default.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp), tint = AdminCatBlue)
                                        }
                                        Switch(
                                            checked = plan.isActive && plan.isAvailable,
                                            onCheckedChange = { checked ->
                                                onUpdatePlan(plan.copy(isActive = checked, isAvailable = checked, updatedAt = System.currentTimeMillis()))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPlanManagerDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
                ) {
                    Text("সম্পন্ন")
                }
            }
        )
    }

    // Edit Existing Plan Dialog
    if (editingPlan != null) {
        val plan = editingPlan!!
        var editName by remember(plan) { mutableStateOf(plan.name) }
        var editPrice by remember(plan) { mutableStateOf(plan.price.toInt().toString()) }
        var editMonths by remember(plan) { mutableStateOf(plan.durationMonths.toString()) }
        var editOrder by remember(plan) { mutableStateOf(plan.displayOrder.toString()) }
        var editDesc by remember(plan) { mutableStateOf(plan.description) }

        AlertDialog(
            onDismissRequest = { editingPlan = null },
            containerColor = AdminWhiteBg,
            title = { Text("প্ল্যান সম্পাদনা: ${plan.name}", color = AdminPrimaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("প্ল্যানের নাম *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPrice,
                        onValueChange = { editPrice = it },
                        label = { Text("মূল্য (₹ >= 0) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editMonths,
                        onValueChange = { editMonths = it },
                        label = { Text("মেয়াদ (মাস >= 1) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editOrder,
                        onValueChange = { editOrder = it },
                        label = { Text("প্রদর্শন ক্রম (Order >= 1) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("বিবরণ") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = editPrice.toDoubleOrNull()
                        val m = editMonths.toIntOrNull()
                        val ord = editOrder.toIntOrNull()
                        if (editName.isBlank()) {
                            android.widget.Toast.makeText(context, "প্ল্যানের নাম খালি রাখা যাবে না।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (p == null || p < 0.0) {
                            android.widget.Toast.makeText(context, "মূল্য ০ বা তার বেশি হতে হবে।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (m == null || m < 1) {
                            android.widget.Toast.makeText(context, "মেয়াদ কমপক্ষে ১ মাস হতে হবে।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (ord == null || ord < 1) {
                            android.widget.Toast.makeText(context, "প্রদর্শন ক্রম কমপক্ষে ১ হতে হবে।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onUpdatePlan(plan.copy(
                            name = editName.trim(),
                            price = p,
                            durationMonths = m,
                            durationDays = if (m == 12) 365 else m * 30,
                            displayOrder = ord,
                            description = editDesc.trim(),
                            updatedAt = System.currentTimeMillis()
                        ))
                        editingPlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingPlan = null }) {
                    Text("বাতিল", color = AdminCatRed)
                }
            }
        )
    }

    // Create New Plan Dialog
    if (showCreatePlanDialog) {
        var newName by remember { mutableStateOf("") }
        var newPrice by remember { mutableStateOf("") }
        var newMonths by remember { mutableStateOf("1") }
        var newOrder by remember { mutableStateOf((allPlans.size + 1).toString()) }
        var newDesc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreatePlanDialog = false },
            containerColor = AdminWhiteBg,
            title = { Text("নতুন সদস্যপদ প্ল্যান যুক্ত করুন", color = AdminPrimaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("প্ল্যানের নাম (যেমন: ৬ মাসের প্ল্যান) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPrice,
                        onValueChange = { newPrice = it },
                        label = { Text("মূল্য (₹ >= 0) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newMonths,
                        onValueChange = { newMonths = it },
                        label = { Text("মেয়াদ (মাস >= 1) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newOrder,
                        onValueChange = { newOrder = it },
                        label = { Text("প্রদর্শন ক্রম (Order >= 1) *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("বিবরণ") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = newPrice.toDoubleOrNull()
                        val m = newMonths.toIntOrNull()
                        val ord = newOrder.toIntOrNull() ?: (allPlans.size + 1)
                        if (newName.isBlank()) {
                            android.widget.Toast.makeText(context, "প্ল্যানের নাম দিন।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (p == null || p < 0.0) {
                            android.widget.Toast.makeText(context, "মূল্য ০ বা তার বেশি হতে হবে।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (m == null || m < 1) {
                            android.widget.Toast.makeText(context, "মেয়াদ কমপক্ষে ১ মাস হতে হবে।", android.widget.Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val newPlan = MembershipPlan(
                            id = "plan_" + System.currentTimeMillis(),
                            name = newName.trim(),
                            price = p,
                            durationMonths = m,
                            durationDays = if (m == 12) 365 else m * 30,
                            description = newDesc.trim(),
                            isActive = true,
                            isAvailable = true,
                            displayOrder = ord.coerceAtLeast(1),
                            updatedAt = System.currentTimeMillis()
                        )
                        onCreatePlan(newPlan)
                        showCreatePlanDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
                ) {
                    Text("যুক্ত করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreatePlanDialog = false }) {
                    Text("বাতিল", color = AdminCatRed)
                }
            }
        )
    }

    // Section 12: PhonePe Static QR Admin Configuration Dialog (Direct HTTPS URL, Live Preview, Dynamic QR Status)
    if (showPhonePeQrConfigDialog) {
        var editEnabled by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.enabled) }
        var editQrUrl by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.qrImageUrl) }
        var editPayeeName by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.payeeDisplayName) }
        var editUpiId by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.upiId) }
        var editInstructions by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.paymentInstructionsBn) }
        var editMinAmount by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.minAmount.toInt().toString()) }
        var editMaxAmount by remember(phonePeQrConfig) { mutableStateOf(phonePeQrConfig.maxAmount.toInt().toString()) }
        var previewLoadFailed by remember(editQrUrl) { mutableStateOf(false) }

        val urlValidationError = PhonePeQrConfig.validateAdminQrImageUrl(editQrUrl, allowEmpty = true)
        val upiValidationError = PhonePeQrConfig.validateOptionalUpiId(editUpiId)
        val isPreviewUrlValid = PhonePeQrConfig.isValidHttpsQrImageUrl(editQrUrl)

        AlertDialog(
            onDismissRequest = { showPhonePeQrConfigDialog = false },
            containerColor = AdminWhiteBg,
            title = {
                Text(
                    text = "পে PhonePe Static QR পেমেন্ট সেটিংস",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminPrimaryText
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Enable / Disable Toggle
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = adminWhiteCardColors(),
                        border = adminWhiteCardBorder()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PhonePe QR পেমেন্ট সক্রিয়",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminPrimaryText
                                )
                                Text(
                                    text = if (editEnabled) "ব্যবহারকারীরা PhonePe QR অপশন দেখতে পাবেন" else "PhonePe QR অপশন বন্ধ থাকবে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminSecondaryText
                                )
                            }
                            Switch(
                                checked = editEnabled,
                                onCheckedChange = { editEnabled = it },
                                modifier = Modifier.testTag("admin_phonepe_qr_enable_switch")
                            )
                        }
                    }

                    // Direct HTTPS QR Image URL Input
                    OutlinedTextField(
                        value = editQrUrl,
                        onValueChange = { editQrUrl = it },
                        label = { Text("Direct HTTPS QR Image URL *") },
                        placeholder = { Text("https://.../phonepe_qr.png") },
                        isError = urlValidationError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_qr_url_input"),
                        maxLines = 2
                    )
                    if (urlValidationError != null) {
                        Text(
                            text = urlValidationError,
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminCatRed
                        )
                    } else {
                        Text(
                            text = "নোট: শুধুমাত্র বাহ্যিক Direct HTTPS Image URL ব্যবহার করুন। Firebase Storage এবং Base64 সম্পূর্ণ নিষিদ্ধ।",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }

                    // Live QR Preview Before Saving
                    if (isPreviewUrlValid) {
                        Text(
                            text = "🔍 সংরক্ষণের পূর্বে QR প্রিভিউ (আসল অনুপাত ও স্ক্যান এরিয়া অক্ষুণ্ণ):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminCatPurple
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AdminWhiteBg)
                                .border(1.dp, AdminBorderLight, RoundedCornerShape(12.dp))
                                .padding(8.dp)
                                .testTag("admin_phonepe_qr_preview_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = editQrUrl.trim(),
                                contentDescription = "Admin PhonePe QR Preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                onError = { previewLoadFailed = true },
                                onSuccess = { previewLoadFailed = false }
                            )
                            if (previewLoadFailed) {
                                Text(
                                    text = "⚠️ প্রদত্ত HTTPS লিংক থেকে ছবিটি লোড করা যায়নি। লিংকটি পরীক্ষা করুন।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // Payee Display Name
                    OutlinedTextField(
                        value = editPayeeName,
                        onValueChange = { editPayeeName = it },
                        label = { Text("প্রাপকের নাম (Payee Display Name) *") },
                        placeholder = { Text("KUTUB MINAR MONDAL") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_payee_input"),
                        singleLine = true
                    )

                    // Optional Verified UPI ID
                    OutlinedTextField(
                        value = editUpiId,
                        onValueChange = { editUpiId = it },
                        label = { Text("ভেরিফাইড UPI ID (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: merchant@ybl (নিশ্চিত না হলে খালি রাখুন)") },
                        isError = upiValidationError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_upi_input"),
                        singleLine = true
                    )
                    if (upiValidationError != null) {
                        Text(
                            text = upiValidationError,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Min & Max Amount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editMinAmount,
                            onValueChange = { editMinAmount = it },
                            label = { Text("সর্বনিম্ন পরিমাণ (₹)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editMaxAmount,
                            onValueChange = { editMaxAmount = it },
                            label = { Text("সর্বোচ্চ পরিমাণ (₹)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    // Bengali Payment Instructions
                    OutlinedTextField(
                        value = editInstructions,
                        onValueChange = { editInstructions = it },
                        label = { Text("পেমেন্ট নির্দেশনা (বাংলা)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_instructions_input"),
                        maxLines = 4
                    )

                    // Future Dynamic QR Merchant Integration Architecture Status (Locked / Disabled)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "🔒 Future Dynamic QR Merchant Architecture",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Dynamic QR: ${DynamicQrMerchantArchitecture.DYNAMIC_QR_STATUS} | " +
                                    "Merchant Integration: ${DynamicQrMerchantArchitecture.MERCHANT_INTEGRATION} | " +
                                    "Verification: ${DynamicQrMerchantArchitecture.PAYMENT_VERIFICATION} | " +
                                    "Status: ${DynamicQrMerchantArchitecture.INTEGRATION_STATUS}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (urlValidationError != null) {
                            Toast.makeText(context, urlValidationError, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (upiValidationError != null) {
                            Toast.makeText(context, upiValidationError, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val minAmt = editMinAmount.toDoubleOrNull() ?: PhonePeQrConfig.DEFAULT_MIN_AMOUNT
                        val maxAmt = editMaxAmount.toDoubleOrNull() ?: PhonePeQrConfig.DEFAULT_MAX_AMOUNT
                        if (minAmt <= 0.0 || maxAmt < minAmt) {
                            Toast.makeText(context, "সর্বনিম্ন ও সর্বোচ্চ পরিমাণ সঠিক দিন।", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onUpdatePhonePeQrConfig(
                            phonePeQrConfig.copy(
                                enabled = editEnabled,
                                qrImageUrl = editQrUrl.trim(),
                                payeeDisplayName = editPayeeName.trim().ifBlank { PhonePeQrConfig.DEFAULT_PAYEE_DISPLAY_NAME },
                                upiId = editUpiId.trim(),
                                paymentInstructionsBn = editInstructions.trim().ifBlank { PhonePeQrConfig.DEFAULT_PAYMENT_INSTRUCTIONS_BN },
                                minAmount = minAmt,
                                maxAmount = maxAmt
                            )
                        )
                        showPhonePeQrConfigDialog = false
                    },
                    modifier = Modifier.testTag("admin_save_phonepe_qr_btn")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPhonePeQrConfigDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
fun AdminManagementTab(
    adminList: List<User>,
    userList: List<User> = emptyList(),
    initialSubTab: Int = 0,
    currentAdmin: User?,
    onAddAdmin: (String, String, String) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    var subTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newAdminName by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminPhone by remember { mutableStateOf("") }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var adminToRemove by remember { mutableStateOf<User?>(null) }

    Column(modifier = Modifier.padding(16.dp)) {
        // SubTabs for Admin vs User
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("এডমিন দল (${adminList.size}/4)") },
                modifier = Modifier.testTag("subtab_admin_team")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("সকল ইউজার (${userList.size})") },
                modifier = Modifier.testTag("subtab_all_users")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "এডমিন তালিকা (${adminList.size}/4 Max)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                if (adminList.size < 4) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_admin_dialog_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Text("এডমিন যোগ")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val primaryAdminId = adminList.firstOrNull {
                it.email.equals(com.example.data.repository.LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true)
            }?.id ?: adminList.firstOrNull()?.id
            val isCurrentSuperAdmin = currentAdmin?.isSuperAdmin == true ||
                currentAdmin?.email?.equals(com.example.data.repository.LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true) == true
            @Composable
            fun AdminMemberCard(admin: User, modifier: Modifier = Modifier) {
                val isPrimary = admin.id == primaryAdminId || admin.email.equals(com.example.data.repository.LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true)
                Card(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = adminWhiteCardColors(),
                    border = adminWhiteCardBorder(),
                    elevation = adminWhiteCardElevation()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = admin.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Text(text = admin.email, style = MaterialTheme.typography.bodySmall, color = AdminSecondaryText)

                            Spacer(modifier = Modifier.height(4.dp))
                            if (isPrimary) {
                                Text(
                                    text = "প্রধান Super Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AdminCatBlack,
                                    modifier = Modifier.background(AdminBorderLight, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            } else {
                                Text(
                                    text = "Super Admin/Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminCatBlue,
                                    modifier = Modifier.background(AdminCatBlue.copy(alpha = 0.14f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (!isPrimary && isCurrentSuperAdmin) {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    adminToRemove = admin
                                    showRemoveDialog = true
                                },
                                modifier = Modifier.testTag("remove_admin_${admin.id}")
                            ) {
                                Text("এডমিন রিমুভ", color = AdminCatRed)
                            }
                        } else if (isPrimary) {
                            Text(
                                text = "Protected",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }
                    }
                }
            }

            if (adaptiveSpec.isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    adminList.chunked(2).forEach { rowAdmins ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowAdmins.forEach { admin ->
                                AdminMemberCard(admin = admin, modifier = Modifier.weight(1f))
                            }
                            if (rowAdmins.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                adminList.forEach { admin ->
                    AdminMemberCard(admin = admin)
                }
            }
        } else {
            // User List view
            Text(
                text = "নিবন্ধিত ব্যবহারকারী তালিকা (${userList.size} জন)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AdminCatBlack
            )
            Spacer(modifier = Modifier.height(12.dp))

            @Composable
            fun RegisteredUserCard(u: User, modifier: Modifier = Modifier) {
                Card(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("user_item_${u.id}"),
                    colors = adminWhiteCardColors(),
                    border = adminWhiteCardBorder(),
                    elevation = adminWhiteCardElevation()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = u.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (u.isVerifiedMember) AdminCatGreen.copy(alpha = 0.14f) else AdminBorderLight
                            ) {
                                Text(
                                    text = if (u.isVerifiedMember) "সদস্যপদ: সক্রিয় ✅" else "সাধারণ ব্যবহারকারী",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (u.isVerifiedMember) AdminCatGreen else AdminSecondaryText
                                )
                            }
                        }
                        Text(text = "ইমেইল: ${u.email}", style = MaterialTheme.typography.bodySmall, color = AdminSecondaryText)
                        if (u.phone.isNotBlank()) {
                            Text(text = "ফোন: ${u.phone}", style = MaterialTheme.typography.bodySmall, color = AdminSecondaryText)
                        }
                        if (u.location.isNotBlank()) {
                            Text(text = "ঠিকানা: ${u.location}", style = MaterialTheme.typography.bodySmall, color = AdminSecondaryText)
                        }
                    }
                }
            }

            if (userList.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("কোনো ব্যবহারকারী পাওয়া যায়নি।", color = AdminSecondaryText)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (adaptiveSpec.isExpanded) {
                        items(userList.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowUsers ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowUsers.forEach { u ->
                                    RegisteredUserCard(u = u, modifier = Modifier.weight(1f))
                                }
                                if (rowUsers.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(userList, key = { it.id }) { u ->
                            RegisteredUserCard(u = u)
                        }
                    }
                }
            }
        }
    }


    if (showRemoveDialog && adminToRemove != null) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            containerColor = AdminWhiteBg,
            title = { Text("এডমিন রিমুভ নিশ্চিত করুন", color = AdminPrimaryText) },
            text = { Text("আপনি কি ${adminToRemove?.name}-এর Admin অনুমতি সরাতে চান?", color = AdminSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveAdmin(adminToRemove!!.id)
                        showRemoveDialog = false
                        adminToRemove = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("Admin Remove")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRemoveDialog = false }
                ) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = AdminWhiteBg,
            title = { Text("নতুন এডমিন যোগ করুন (সর্বোচ্চ ৪ জন)", color = AdminPrimaryText) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newAdminName,
                        onValueChange = { newAdminName = it },
                        label = { Text("নাম *") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newAdminEmail,
                        onValueChange = { newAdminEmail = it },
                        label = { Text("ইমেইল / ID *") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newAdminPhone,
                        onValueChange = { newAdminPhone = it },
                        label = { Text("ফোন নম্বর") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAdmin(newAdminName, newAdminEmail, newAdminPhone)
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
                ) { Text("এডমিন যোগ করুন") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) { Text("বাতিল", color = AdminCatRed) }
            }
        )
    }


}