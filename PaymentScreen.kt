package com.example.ui.screens.payment

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.Intent
import android.widget.Toast
import coil.compose.AsyncImage
import com.example.data.model.DynamicQrMerchantArchitecture
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.PhonePeQrConfig
import com.example.data.repository.LiteratureRepository
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentUser by viewModel.currentUser.collectAsState()
    val hasClaimedFreeTrial by viewModel.hasClaimedFreeTrial.collectAsState()
    val trialEligibilityState by viewModel.trialEligibilityState.collectAsState()
    val isEmailVerified by viewModel.isEmailVerified.collectAsState()
    val isRefreshingVerification by viewModel.isRefreshingVerification.collectAsState()
    val isResendingVerification by viewModel.isResendingVerification.collectAsState()
    val resendCooldown by viewModel.resendVerificationCooldownSeconds.collectAsState()
    val isActivatingFreePlan by viewModel.isActivatingFreeTrial.collectAsState()
    val freeTrialErrorMessage by viewModel.freeTrialErrorMessage.collectAsState()
    val allPayments by viewModel.allPayments.collectAsState(initial = emptyList())
    val availablePlans by viewModel.availableMembershipPlans.collectAsState()
    val freePlan = remember(availablePlans) {
        availablePlans.firstOrNull { it.isFree && it.isActive && it.isAvailable }
            ?: availablePlans.firstOrNull { it.isFree }
    }
    val paidAvailablePlans = remember(availablePlans) { availablePlans.filter { !it.isFree } }
    val phonePeQrConfig by viewModel.phonePeQrConfig.collectAsState()
    val preselectedPlanId by viewModel.selectedPaymentPlanId.collectAsState()
    var selectedPlan by remember { mutableStateOf<MembershipPlan?>(null) }

    // Auto-refresh email verification & Firestore membership status on screen entry and ON_RESUME
    LaunchedEffect(Unit) {
        viewModel.refreshMembershipAndProfile()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshMembershipAndProfile()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val todayDate = remember { dateFormat.format(Date()) }
    val currentTime = remember { timeFormat.format(Date()) }

    var userName by remember(currentUser) { mutableStateOf(currentUser?.name ?: "") }
    var userEmail by remember(currentUser) { mutableStateOf(currentUser?.email ?: "") }
    var userPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var selectedPaymentType by remember { mutableStateOf(Payment.TYPE_REGISTRATION) }
    var selectedPaymentMethod by remember { mutableStateOf(Payment.METHOD_EXISTING) }
    var currentOrderReference by remember { mutableStateOf(PhonePeQrConfig.generateOrderReference()) }
    var isQrImageLoadError by remember(phonePeQrConfig.qrImageUrl) { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }

    LaunchedEffect(paidAvailablePlans, preselectedPlanId) {
        if (paidAvailablePlans.isNotEmpty()) {
            val preselected = preselectedPlanId?.let { targetId ->
                paidAvailablePlans.firstOrNull { it.id == targetId && it.isActive }
            }
            if (preselected != null) {
                selectedPlan = preselected
                selectedPaymentType = Payment.TYPE_REGISTRATION
                amountText = preselected.price.toInt().toString()
            } else if (selectedPlan == null || selectedPlan?.isFree == true) {
                selectedPlan = paidAvailablePlans.firstOrNull { it.id == MembershipPlan.PLAN_1_MONTH && it.isActive }
                    ?: paidAvailablePlans.firstOrNull { it.isActive && it.isAvailable }
                    ?: paidAvailablePlans.first()
                if (selectedPaymentType == Payment.TYPE_REGISTRATION) {
                    amountText = selectedPlan?.price?.toInt()?.toString() ?: "49"
                }
            }
        }
    }
    var isThirdPartyPayment by remember { mutableStateOf(false) }
    var senderName by remember { mutableStateOf("") }
    var senderMobileOrUpi by remember { mutableStateOf("") }
    var utrRef by remember { mutableStateOf("") }
    var paymentDate by remember { mutableStateOf(todayDate) }
    var paymentTime by remember { mutableStateOf(currentTime) }
    var screenshotUrl by remember { mutableStateOf("") }
    var isUploadingScreenshot by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var editingPaymentId by remember { mutableStateOf<String?>(null) }

    val userPayments = remember(allPayments, currentUser) {
        if (currentUser == null) emptyList()
        else allPayments.filter { it.userEmail == currentUser?.email || it.userId == currentUser?.id }
    }
    val hasPriorFreePayment = remember(userPayments) {
        userPayments.any {
            (it.utrRef == "FREE_TRIAL" || it.planId == MembershipPlan.ID_FREE_1_MONTH || it.planId == MembershipPlan.PLAN_FREE) &&
                it.status != Payment.STATUS_REJECTED
        }
    }
    val isFreeTrialLocked = hasClaimedFreeTrial ||
        hasPriorFreePayment ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.PENDING ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.CLAIMED ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.MANUAL_REVIEW

    // Photo picker for payment screenshot
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            isUploadingScreenshot = true
            viewModel.uploadPaymentScreenshot(
                userId = currentUser?.id ?: "guest",
                imageUri = it,
                onSuccess = { url ->
                    screenshotUrl = url
                    isUploadingScreenshot = false
                },
                onError = {
                    isUploadingScreenshot = false
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("💳 পেমেন্ট ও সহযোগিতা", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("নিরাপদ যাচাইকরণ প্রক্রিয়া", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("payment_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            if (currentUser?.isAdminUser() == true || currentUser?.isLifetimeAccess() == true) {
                val isAdminUser = currentUser?.isAdminUser() == true
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("admin_lifetime_payment_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = CategoryColor5EmeraldGreen,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAdminUser) "অ্যাডমিন আজীবন সদস্যপদ সক্রিয় 👑" else "আজীবন সদস্যপদ সক্রিয় 🌟",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureBlackCardText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isAdminUser) {
                                    "আপনি অনুমোদিত অ্যাডমিন। আপনার আজীবন সদস্যপদ (Lifetime Access) স্বয়ংক্রিয়ভাবে সক্রিয় রয়েছে — সাহিত্য প্রকাশ বা অ্যাপের কোনো ফিচারের জন্য আপনাকে কোনো মেম্বারশিপ প্ল্যান বা পেমেন্ট করতে হবে না।"
                                } else {
                                    "আপনার আজীবন লেখক সদস্যপদ ইতিমধ্যে সক্রিয় রয়েছে। সাহিত্য প্রকাশের জন্য পুনরায় রেজিস্ট্রেশন ফি প্রদানের প্রয়োজন নেই।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CategoryColor1Black
                            )
                        }
                    }
                }
            }

            // Additive Payment Method Selector Card (Section 5: 1. Existing Payment Method + 2. PhonePe QR Payment)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .testTag("payment_method_selector_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                border = BorderStroke(1.dp, PureWhiteCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "পেমেন্ট পদ্ধতি নির্বাচন করুন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor2RoyalPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "আপনার সুবিধামতো পূর্বের পেমেন্ট পদ্ধতি অথবা নতুন PhonePe Static QR পেমেন্ট নির্বাচন করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Option 1: Existing Payment Method
                    val isExistingSelected = selectedPaymentMethod == Payment.METHOD_EXISTING
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = Payment.METHOD_EXISTING }
                            .testTag("method_existing_payment_card"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isExistingSelected)
                                CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                            else
                                Color(0xFFF5F3F7)
                        ),
                        border = BorderStroke(if (isExistingSelected) 2.dp else 1.dp, if (isExistingSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isExistingSelected,
                                onClick = { selectedPaymentMethod = Payment.METHOD_EXISTING }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "১. পূর্বের পেমেন্ট পদ্ধতি (Existing Payment)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isExistingSelected) CategoryColor2RoyalPurple else PureBlackCardText
                                )
                                Text(
                                    text = "PhonePe / GPay নম্বর বা ব্যাংক অ্যাকাউন্টে পেমেন্ট করে UTR জমা দিন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 2: PhonePe QR Payment
                    val isPhonePeSelected = selectedPaymentMethod == Payment.METHOD_PHONEPE_QR
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = phonePeQrConfig.enabled) {
                                selectedPaymentMethod = Payment.METHOD_PHONEPE_QR
                            }
                            .testTag("method_phonepe_qr_card"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPhonePeSelected)
                                CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                            else
                                Color(0xFFF5F3F7)
                        ),
                        border = BorderStroke(if (isPhonePeSelected) 2.dp else 1.dp, if (isPhonePeSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isPhonePeSelected,
                                onClick = {
                                    if (phonePeQrConfig.enabled) {
                                        selectedPaymentMethod = Payment.METHOD_PHONEPE_QR
                                    }
                                },
                                enabled = phonePeQrConfig.enabled
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "২. PhonePe QR Payment (Static QR)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPhonePeSelected) CategoryColor2RoyalPurple else PureBlackCardText
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (phonePeQrConfig.enabled) CategoryColor2RoyalPurple else CategoryColor8CrimsonRed
                                    ) {
                                        Text(
                                            text = if (phonePeQrConfig.enabled) "নতুন" else "বন্ধ আছে",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "অফিসিয়াল PhonePe QR স্ক্যান করে পেমেন্ট ও ম্যানুয়াল অ্যাডমিন যাচাইকরণ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }
                    }
                }
            }

            // PhonePe Static QR Payment Dedicated Section (Shown when PhonePe QR Payment is selected)
            AnimatedVisibility(visible = selectedPaymentMethod == Payment.METHOD_PHONEPE_QR) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("phonepe_qr_payment_section_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.5.dp, CategoryColor2RoyalPurple.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header badge
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CategoryColor2RoyalPurple
                        ) {
                            Text(
                                text = "পে PhonePe Static QR Payment",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Selected Plan, Duration & Exact Payable Amount Summary
                        val activePlan = if (selectedPaymentType == Payment.TYPE_REGISTRATION) selectedPlan else null
                        val payableAmount = amountText.toDoubleOrNull() ?: (activePlan?.price ?: 49.0)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF5F3F7),
                            border = BorderStroke(1.dp, PureWhiteCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (activePlan != null) {
                                    Text(
                                        text = "নির্বাচিত প্ল্যান: ${activePlan.name} (${activePlan.durationDays} দিন / ${activePlan.durationMonths} মাস)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = "প্রদেয় পরিমাণ: ₹${payableAmount.toInt()}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CategoryColor2RoyalPurple
                                )
                                Text(
                                    text = "প্রাপকের নাম: ${phonePeQrConfig.payeeDisplayName}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureBlackCardText
                                )
                                Text(
                                    text = "Order Ref: $currentOrderReference",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Original PhonePe QR Image Display (Strict Integrity Rules: No Crop, No Overlay, Original Aspect Ratio)
                        if (phonePeQrConfig.isQrReadyForPayment() && !isQrImageLoadError) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PureWhiteCardBg)
                                    .border(1.dp, CategoryColor2RoyalPurple, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                                    .testTag("phonepe_qr_image_container"),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = phonePeQrConfig.qrImageUrl,
                                    contentDescription = "PhonePe Official Static QR Code - ${phonePeQrConfig.payeeDisplayName}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(420.dp),
                                    contentScale = ContentScale.Fit,
                                    onError = { isQrImageLoadError = true },
                                    onSuccess = { isQrImageLoadError = false }
                                )
                            }
                        } else {
                            // Missing or failed QR Image state -> Blocks PhonePe QR submission per Section 9
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phonepe_qr_missing_warning"),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "PhonePe QR Image এখনো কনফিগার করা হয়নি",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "অ্যাডমিন প্যানেল থেকে আসল PhonePe QR Image-এর Direct HTTPS URL সেট না করা পর্যন্ত PhonePe QR পেমেন্ট জমা দেওয়া বন্ধ থাকবে। অনুগ্রহ করে অ্যাডমিন QR সেট করা পর্যন্ত অপেক্ষা করুন অথবা 'পূর্বের পেমেন্ট পদ্ধতি' নির্বাচন করুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    if (isQrImageLoadError) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(onClick = { isQrImageLoadError = false }) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("পুনরায় QR লোড করার চেষ্টা করুন")
                                        }
                                    }
                                }
                            }
                        }

                        // Optional Verified UPI ID & Copy / Standard UPI Intent (Only if Admin configured a verified UPI ID)
                        if (phonePeQrConfig.upiId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF5F3F7))
                                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ভেরিফাইড UPI ID:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CategoryColor1Black
                                    )
                                    Text(
                                        text = phonePeQrConfig.upiId,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", phonePeQrConfig.upiId))
                                        Toast.makeText(context, "UPI ID কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("copy_phonepe_upi_id_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "UPI ID কপি করুন", tint = CategoryColor2RoyalPurple)
                                }
                            }

                            val upiUri = PhonePeQrConfig.buildStandardUpiPayUri(
                                upiId = phonePeQrConfig.upiId,
                                payeeName = phonePeQrConfig.payeeDisplayName,
                                amount = payableAmount,
                                orderReference = currentOrderReference
                            )
                            if (upiUri != null && phonePeQrConfig.isQrReadyForPayment()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, upiUri)
                                            context.startActivity(intent)
                                            Toast.makeText(
                                                context,
                                                "পেমেন্ট সম্পন্ন করার পর অবশ্যই নিচে ১২ সংখ্যার UTR / Reference নম্বর জমা দিন।",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(
                                                context,
                                                "কোনো UPI অ্যাপ পাওয়া যায়নি। অনুগ্রহ করে উপরের QR Code স্ক্যান করুন।",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("launch_upi_intent_btn")
                                ) {
                                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("UPI অ্যাপে খুলুন (পেমেন্ট শেষে UTR জমা দিন)")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Bengali Instructions
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF5F3F7),
                            border = BorderStroke(1.dp, PureWhiteCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "📌 পেমেন্ট নির্দেশিকা:",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CategoryColor2RoyalPurple
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = phonePeQrConfig.paymentInstructionsBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureBlackCardText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Section 11: Dynamic QR Integration Architecture Status (Strictly Disabled / Not Configured)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dynamic_qr_status_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF5F3F7),
                            border = BorderStroke(1.dp, PureWhiteCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "🔒 Dynamic QR Merchant Integration Status",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureBlackCardText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "• Dynamic QR: ${DynamicQrMerchantArchitecture.DYNAMIC_QR_STATUS}\n" +
                                        "• Merchant Integration: ${DynamicQrMerchantArchitecture.MERCHANT_INTEGRATION}\n" +
                                        "• Payment Verification: ${DynamicQrMerchantArchitecture.PAYMENT_VERIFICATION}\n" +
                                        "• Integration Status: ${DynamicQrMerchantArchitecture.INTEGRATION_STATUS}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }
                    }
                }
            }

            // Official Payment Info Card (Preserved & Enhanced)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, PureWhiteCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payment,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "অফিসিয়াল পেমেন্টের বিবরণ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // PhonePe / GPay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F3F7))
                            .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PhonePe / Google Pay / UPI",
                                style = MaterialTheme.typography.labelMedium,
                                color = CategoryColor1Black
                            )
                            Text(
                                text = LiteratureRepository.DeveloperInfo.PAYMENT_PHONEPE_GPAY,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureBlackCardText
                            )
                        }

                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("UPI Phone", LiteratureRepository.DeveloperInfo.PAYMENT_PHONEPE_GPAY)
                                clipboard.setPrimaryClip(clip)
                            },
                            modifier = Modifier.testTag("copy_phonepe_btn")
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "কপি করুন", tint = CategoryColor2RoyalPurple)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bank Account Details
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F3F7))
                            .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "ব্যাংক অ্যাকাউন্ট বিবরণ:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "অ্যাকাউন্ট নাম: ${LiteratureRepository.DeveloperInfo.BANK_NAME}", style = MaterialTheme.typography.bodyMedium, color = PureBlackCardText)
                        Text(text = "অ্যাকাউন্ট নম্বর: ${LiteratureRepository.DeveloperInfo.BANK_ACCOUNT_NO}", style = MaterialTheme.typography.bodyMedium, color = PureBlackCardText)
                        Text(text = "IFSC কোড: ${LiteratureRepository.DeveloperInfo.BANK_IFSC}", style = MaterialTheme.typography.bodyMedium, color = PureBlackCardText)

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                val bankInfo = "Account: ${LiteratureRepository.DeveloperInfo.BANK_ACCOUNT_NO}\nIFSC: ${LiteratureRepository.DeveloperInfo.BANK_IFSC}\nName: ${LiteratureRepository.DeveloperInfo.BANK_NAME}"
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Bank Info", bankInfo)
                                clipboard.setPrimaryClip(clip)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_bank_info_btn")
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ব্যাংক তথ্য সম্পূর্ণ কপি করুন")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Editing Banner if re-submitting
            if (editingPaymentId != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor8CrimsonRed.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = CategoryColor8CrimsonRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "পেমেন্টের তথ্য সংশোধন / অতিরিক্ত তথ্য যোগ করা হচ্ছে",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Payment Submission Form Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                border = BorderStroke(1.dp, PureWhiteCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "পেমেন্ট নিশ্চিতকরণ ফর্ম",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor2RoyalPurple
                    )
                    Text(
                        text = "পেমেন্ট সম্পন্ন করার পর নিচের বিবরণগুলো পূরণ করে জমা দিন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = Color(0xFFF5F3F7),
                        border = BorderStroke(1.dp, PureWhiteCardBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = CategoryColor3SkyBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "বিজ্ঞপ্তি: অ্যাপের সমস্ত সাহিত্য পাঠ সম্পূর্ণ বিনামূল্যে। এই পেমেন্ট শুধুমাত্র মুদ্রিত সাহিত্য পত্রিকা প্রকাশনা ও সাহিত্য সংঘের অফলাইন সদস্যপদ রেজিস্ট্রেশন সংক্রান্ত।",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlackCardText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 1. Payment Type Selector
                    Text(
                        text = "পেমেন্টের ধরন নির্বাচন করুন:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedPaymentType == Payment.TYPE_REGISTRATION,
                            onClick = {
                                selectedPaymentType = Payment.TYPE_REGISTRATION
                                amountText = (selectedPlan?.price?.toInt() ?: 49).toString()
                            },
                            label = { Text("সদস্যপদ প্ল্যান") },
                            leadingIcon = if (selectedPaymentType == Payment.TYPE_REGISTRATION) {
                                { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors()
                        )
                        FilterChip(
                            selected = selectedPaymentType == Payment.TYPE_WRITING_PUBLISH,
                            onClick = {
                                selectedPaymentType = Payment.TYPE_WRITING_PUBLISH
                                amountText = "50"
                            },
                            label = { Text("লেখা প্রকাশ") },
                            leadingIcon = if (selectedPaymentType == Payment.TYPE_WRITING_PUBLISH) {
                                { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                        FilterChip(
                            selected = selectedPaymentType == Payment.TYPE_MONTHLY_SUPPORT,
                            onClick = {
                                selectedPaymentType = Payment.TYPE_MONTHLY_SUPPORT
                                amountText = "100"
                            },
                            label = { Text("মাসিক সহায়তা") },
                            leadingIcon = if (selectedPaymentType == Payment.TYPE_MONTHLY_SUPPORT) {
                                { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }

                    // Dynamic Membership Plans Selector
                    if (selectedPaymentType == Payment.TYPE_REGISTRATION) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "আপনার সদস্যপদ প্ল্যান নির্বাচন করুন:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 1-Month Free Trial Card at the top of the plan list
                            if (freePlan != null) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("plan_card_${freePlan.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = CategoryColor5EmeraldGreen.copy(alpha = 0.08f)
                                    ),
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = CategoryColor5EmeraldGreen.copy(alpha = 0.7f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Verified,
                                                        contentDescription = null,
                                                        tint = CategoryColor5EmeraldGreen,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = freePlan.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = PureBlackCardText
                                                    )
                                                }
                                                if (freePlan.description.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = freePlan.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = CategoryColor1Black,
                                                        modifier = Modifier.padding(start = 30.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = CategoryColor5EmeraldGreen
                                            ) {
                                                Text(
                                                    text = "বিনামূল্যে (₹0)",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        if (!isFreeTrialLocked && currentUser != null && !isEmailVerified) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = PureWhiteCardBg,
                                                border = BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.5f))
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "ফ্রি ট্রায়ালের আগে জিমেইল ভেরিফাই করে রিফ্রেশ করুন (লগআউট প্রয়োজন নেই):",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = PureBlackCardText
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = { viewModel.refreshVerificationStatus(showFeedback = true) },
                                                            enabled = !isRefreshingVerification,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("payment_refresh_verification_btn"),
                                                            shape = RoundedCornerShape(8.dp)
                                                        ) {
                                                            if (isRefreshingVerification) {
                                                                CircularProgressIndicator(
                                                                    modifier = Modifier.size(14.dp),
                                                                    strokeWidth = 2.dp
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Default.Refresh,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text("ভেরিফিকেশন রিফ্রেশ করুন", fontSize = 11.sp)
                                                            }
                                                        }
                                                        OutlinedButton(
                                                            onClick = { viewModel.resendVerificationEmail() },
                                                            enabled = !isResendingVerification && resendCooldown == 0,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("payment_resend_verification_btn"),
                                                            shape = RoundedCornerShape(8.dp)
                                                        ) {
                                                            when {
                                                                isResendingVerification -> {
                                                                    CircularProgressIndicator(
                                                                        modifier = Modifier.size(14.dp),
                                                                        strokeWidth = 2.dp
                                                                    )
                                                                }
                                                                resendCooldown > 0 -> {
                                                                    Text("অপেক্ষা (${resendCooldown}সে.)", fontSize = 11.sp)
                                                                }
                                                                else -> {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Email,
                                                                        contentDescription = null,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(4.dp))
                                                                    Text("ইমেইল আবার পাঠান", fontSize = 11.sp)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                        if (!freeTrialErrorMessage.isNullOrBlank()) {
                                            Text(
                                                text = freeTrialErrorMessage ?: "",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = CategoryColor8CrimsonRed,
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (!isFreeTrialLocked && !isActivatingFreePlan) {
                                                    viewModel.activateFreePlan(freePlan)
                                                }
                                            },
                                            enabled = !isFreeTrialLocked && !isActivatingFreePlan,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CategoryColor5EmeraldGreen
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("payment_screen_activate_free_trial_btn"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            when {
                                                isActivatingFreePlan -> {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        color = Color.White,
                                                        strokeWidth = 2.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("সক্রিয় হচ্ছে...")
                                                }
                                                isFreeTrialLocked -> {
                                                    Icon(imageVector = Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("ইতিমধ্যে ১ মাসের ফ্রি ট্রায়াল ব্যবহৃত হয়েছে")
                                                }
                                                else -> {
                                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("বিনামূল্যে ১ মাসের ফ্রি ট্রায়াল সক্রিয় করুন")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            paidAvailablePlans.forEach { plan ->
                                val isSelected = selectedPlan?.id == plan.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedPlan = plan
                                            amountText = plan.price.toInt().toString()
                                        }
                                        .testTag("plan_card_${plan.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected)
                                            CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                                        else
                                            Color(0xFFF5F3F7)
                                    ),
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        selectedPlan = plan
                                                        amountText = plan.price.toInt().toString()
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = plan.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) CategoryColor2RoyalPurple else PureBlackCardText
                                                )
                                            }
                                            if (plan.description.isNotBlank()) {
                                                Text(
                                                    text = plan.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CategoryColor1Black,
                                                    modifier = Modifier.padding(start = 38.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) CategoryColor2RoyalPurple else CategoryColor2RoyalPurple.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "₹${plan.price.toInt()}",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) Color.White else CategoryColor2RoyalPurple
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Third Party / Alternative Payment Toggle (#1, #2, #3, #4)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isThirdPartyPayment)
                                CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                            else
                                Color(0xFFF5F3F7)
                        ),
                        border = BorderStroke(1.dp, if (isThirdPartyPayment) CategoryColor2RoyalPurple.copy(alpha = 0.4f) else PureWhiteCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isThirdPartyPayment = !isThirdPartyPayment },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isThirdPartyPayment,
                                    onCheckedChange = { isThirdPartyPayment = it },
                                    modifier = Modifier.testTag("third_party_payment_checkbox")
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "অন্যের ফোন বা অন্য অ্যাকাউন্ট থেকে পেমেন্ট",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                    Text(
                                        text = "যদি আপনি বন্ধু, পরিবার বা অন্য কারও ফোন থেকে পেমেন্ট করে থাকেন",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CategoryColor1Black
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isThirdPartyPayment) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    Text(
                                        text = "💡 প্রেরকের তথ্য প্রদান করুন যাতে এডমিন পেমেন্ট দ্রুত যাচাই করতে পারে:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CategoryColor2RoyalPurple
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = senderName,
                                        onValueChange = { senderName = it },
                                        label = { Text("যে ব্যক্তির ফোন থেকে Payment করা হয়েছে তার নাম *") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sender_name_input"),
                                        singleLine = true
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = senderMobileOrUpi,
                                        onValueChange = { senderMobileOrUpi = it },
                                        label = { Text("যে নম্বর / UPI ID থেকে Payment করা হয়েছে *") },
                                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sender_phone_input"),
                                        singleLine = true
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // User Personal Details
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("আপনার নাম (আবেদনকারী) *") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_user_name"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = userEmail,
                        onValueChange = { userEmail = it },
                        label = { Text("আপনার ইমেইল *") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_user_email"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { userPhone = it },
                        label = { Text("আপনার ফোন নম্বর") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_user_phone"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("পেমেন্টের পরিমাণ (₹) *") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_amount"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Transaction / UTR
                    OutlinedTextField(
                        value = utrRef,
                        onValueChange = { utrRef = it },
                        label = { Text("UTR / Transaction Reference No. *") },
                        placeholder = { Text("১২ সংখ্যার UTR বা ট্রানজেকশন আইডি") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_utr_ref"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Payment Date & Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = paymentDate,
                            onValueChange = { paymentDate = it },
                            label = { Text("পেমেন্টের তারিখ") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pay_date"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = paymentTime,
                            onValueChange = { paymentTime = it },
                            label = { Text("পেমেন্টের সময়") },
                            leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pay_time"),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Payment Screenshot Section (#4, #5)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F3F7))
                            .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "পেমেন্ট স্ক্রিনশট (ঐচ্ছিক কিন্তু দ্রুত যাচাইয়ের জন্য সুপারিশকৃত):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (screenshotUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(8.dp))
                            ) {
                                AsyncImage(
                                    model = screenshotUrl,
                                    contentDescription = "Payment Screenshot",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { screenshotUrl = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        .size(32.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "রিমুভ করুন", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        OutlinedButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_screenshot_btn"),
                            enabled = !isUploadingScreenshot
                        ) {
                            if (isUploadingScreenshot) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("স্ক্রিনশট আপলোড হচ্ছে...")
                            } else {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (screenshotUrl.isBlank()) "স্ক্রিনশট ছবি নির্বাচন করুন" else "স্ক্রিনশট পরিবর্তন করুন")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("মন্তব্য বা অতিরিক্ত তথ্য (ঐচ্ছিক)") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_note"),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Security note
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = CategoryColor2RoyalPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "আপনার সকল পেমেন্ট তথ্য এনক্রিপ্ট করে শুধুমাত্র অনুমোদিত এডমিনের জন্য সংরক্ষিত রাখা হয়।",
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor1Black
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val isPhonePeSubmissionBlocked = (selectedPaymentMethod == Payment.METHOD_PHONEPE_QR) &&
                        (!phonePeQrConfig.isQrReadyForPayment() || isQrImageLoadError)

                    if (isPhonePeSubmissionBlocked) {
                        Text(
                            text = "⚠️ PhonePe QR Image অনুপস্থিত থাকায় বর্তমানে PhonePe QR পেমেন্ট সাবমিশন বন্ধ আছে। অনুগ্রহ করে 'পূর্বের পেমেন্ট পদ্ধতি' নির্বাচন করুন অথবা অ্যাডমিন QR সেট করা পর্যন্ত অপেক্ষা করুন।",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor8CrimsonRed,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: (selectedPlan?.price ?: 49.0)
                            val plan = if (selectedPaymentType == Payment.TYPE_REGISTRATION) selectedPlan else null
                            viewModel.submitPayment(
                                userId = currentUser?.id ?: "guest",
                                userName = userName,
                                userEmail = userEmail,
                                userPhone = userPhone,
                                amount = amt,
                                utrRef = utrRef,
                                note = note,
                                paymentType = selectedPaymentType,
                                senderName = if (isThirdPartyPayment) senderName else "",
                                senderMobileOrUpi = if (isThirdPartyPayment) senderMobileOrUpi else "",
                                isThirdPartyPayment = isThirdPartyPayment,
                                paymentDate = paymentDate,
                                paymentTime = paymentTime,
                                screenshotUrl = screenshotUrl,
                                existingPaymentId = editingPaymentId,
                                planId = plan?.id ?: "",
                                planName = plan?.name ?: "",
                                planDurationMonths = plan?.durationMonths ?: 1,
                                planDurationDays = plan?.durationDays ?: 30,
                                paymentMethod = selectedPaymentMethod,
                                orderReference = if (selectedPaymentMethod == Payment.METHOD_PHONEPE_QR) currentOrderReference else "",
                                onSuccess = {
                                    utrRef = ""
                                    note = ""
                                    senderName = ""
                                    senderMobileOrUpi = ""
                                    screenshotUrl = ""
                                    editingPaymentId = null
                                    currentOrderReference = PhonePeQrConfig.generateOrderReference()
                                }
                            )
                        },
                        enabled = !isPhonePeSubmissionBlocked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_payment_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Payment, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (editingPaymentId != null) "তথ্য আপডেট করে পুনরায় পাঠান" else "পেমেন্ট তথ্য ভেরিফিকেশনের জন্য পাঠান",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // User Payment History Section (#11)
            Text(
                text = "আপনার জমাকৃত পেমেন্ট হিস্ট্রি",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (userPayments.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, PureWhiteCardBorder)
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "আপনার কোনো পেন্ডিং বা পূর্ববর্তী পেমেন্ট রেকর্ড নেই।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureBlackCardText
                        )
                    }
                }
            } else {
                userPayments.forEach { pay ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "পরিমাণ: ₹${pay.amount.toInt()} (${when(pay.paymentType) {
                                            Payment.TYPE_REGISTRATION -> "নিবন্ধন"
                                            Payment.TYPE_WRITING_PUBLISH -> "লেখা প্রকাশ"
                                            Payment.TYPE_MONTHLY_SUPPORT -> "সহায়তা"
                                            else -> "পেমেন্ট"
                                        }})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                    Text(
                                        text = "UTR: ${pay.utrRef}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CategoryColor1Black
                                    )
                                    Text(
                                        text = "মাধ্যম: ${pay.paymentMethodLabelBn()}" +
                                            if (pay.orderReference.isNotBlank()) " • Ref: ${pay.orderReference}" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (pay.isPhonePeQrPayment()) CategoryColor2RoyalPurple else CategoryColor3SkyBlue
                                    )
                                    if (pay.planName.isNotBlank()) {
                                        Text(
                                            text = "প্ল্যান: ${pay.planName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = CategoryColor2RoyalPurple
                                        )
                                    }
                                    if (pay.isThirdPartyPayment && pay.senderName.isNotBlank()) {
                                        Text(
                                            text = "প্রেরক: ${pay.senderName} (${pay.senderMobileOrUpi})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CategoryColor1Black
                                        )
                                    }
                                }

                                // Status Badge
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = when (pay.status) {
                                        Payment.STATUS_VERIFIED -> CategoryColor5EmeraldGreen.copy(alpha = 0.14f)
                                        Payment.STATUS_REJECTED -> CategoryColor8CrimsonRed.copy(alpha = 0.14f)
                                        Payment.STATUS_MORE_INFO -> CategoryColor3SkyBlue.copy(alpha = 0.14f)
                                        else -> CategoryColor2RoyalPurple.copy(alpha = 0.14f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val icon = when (pay.status) {
                                            Payment.STATUS_VERIFIED -> Icons.Default.Verified
                                            Payment.STATUS_REJECTED -> Icons.Default.Error
                                            Payment.STATUS_MORE_INFO -> Icons.Default.Help
                                            else -> Icons.Default.AccessTime
                                        }
                                        val color = when (pay.status) {
                                            Payment.STATUS_VERIFIED -> CategoryColor5EmeraldGreen
                                            Payment.STATUS_REJECTED -> CategoryColor8CrimsonRed
                                            Payment.STATUS_MORE_INFO -> CategoryColor3SkyBlue
                                            else -> CategoryColor2RoyalPurple
                                        }
                                        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when (pay.status) {
                                                Payment.STATUS_VERIFIED -> "ভেরিফাইড ✅"
                                                Payment.STATUS_REJECTED -> "বাতিল ❌"
                                                Payment.STATUS_MORE_INFO -> "তথ্য প্রয়োজন ⚠️"
                                                else -> "যাচাই চলছে ⏳"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = color
                                        )
                                    }
                                }
                            }

                            // If Admin left a message / reason
                            if (pay.adminMessage.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF5F3F7),
                                    border = BorderStroke(1.dp, PureWhiteCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "এডমিনের বার্তা:",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CategoryColor2RoyalPurple
                                        )
                                        Text(
                                            text = pay.adminMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureBlackCardText
                                        )
                                    }
                                }
                            }

                            // If More Info Required -> Button to update
                            if (pay.status == Payment.STATUS_MORE_INFO || pay.status == Payment.STATUS_REJECTED) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        editingPaymentId = pay.id
                                        userName = pay.userName
                                        userEmail = pay.userEmail
                                        userPhone = pay.userPhone
                                        amountText = pay.amount.toInt().toString()
                                        utrRef = pay.utrRef
                                        selectedPaymentType = pay.paymentType
                                        isThirdPartyPayment = pay.isThirdPartyPayment
                                        senderName = pay.senderName
                                        senderMobileOrUpi = pay.senderMobileOrUpi
                                        paymentDate = if (pay.paymentDate.isNotBlank()) pay.paymentDate else todayDate
                                        paymentTime = if (pay.paymentTime.isNotBlank()) pay.paymentTime else currentTime
                                        screenshotUrl = pay.screenshotUrl
                                        note = pay.note
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("তথ্য সংশোধন / পুনরায় জমা দিন")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

