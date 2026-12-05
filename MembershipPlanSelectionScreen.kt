package com.example.ui.screens.membership

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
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
fun MembershipPlanSelectionScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPlanActivated: () -> Unit,
    onNavigateToPayment: (String) -> Unit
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
    val availablePlans by viewModel.availableMembershipPlans.collectAsState()
    val allPayments by viewModel.allPayments.collectAsState(initial = emptyList())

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

    val userPayments = remember(allPayments, currentUser) {
        if (currentUser == null) emptyList()
        else allPayments.filter { it.userId == currentUser?.id || it.userEmail == currentUser?.email }
    }
    val pendingPayment = userPayments.firstOrNull { it.status == Payment.STATUS_PENDING }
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

    val isAdmin = currentUser?.isAdminUser() == true
    val isLifetime = currentUser?.isLifetimeAccess() == true
    val isMemberActive = isAdmin || isLifetime || currentUser?.isMembershipActive() == true
    var selectedPlanId by remember { mutableStateOf<String?>(null) }

    val systemEnabled by viewModel.membershipPlansSystemEnabled.collectAsState()

    val displayPlans = remember(availablePlans, systemEnabled) {
        if (!systemEnabled) {
            emptyList()
        } else {
            availablePlans
                .filter { it.isActive && it.isAvailable }
                .sortedBy { it.displayOrder }
        }
    }

    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale("bn", "BD")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "সদস্যপদ প্ল্যান নির্বাচন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "সাহিত্যের ইচ্ছেঘুড়ি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("plan_selection_back")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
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
            // Case 1: Already an Active Member
            if (isMemberActive) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = CategoryColor5EmeraldGreen,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        isAdmin -> "অ্যাডমিন আজীবন সদস্যপদ সক্রিয় 👑"
                                        isLifetime -> "আজীবন নিবন্ধিত লেখক 🎉"
                                        else -> "সদস্যপদ সক্রিয় রয়েছে 🎉"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureBlackCardText
                                )
                                Text(
                                    text = "UID: ${currentUser?.id?.take(10)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val planName = currentUser?.effectiveDisplayPlanName() ?: "অনুমোদিত লেখক সদস্যপদ"
                        Text(
                            text = "আপনার বর্তমান প্ল্যান: $planName",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CategoryColor2RoyalPurple
                        )

                        if (isAdmin || isLifetime) {
                            Text(
                                text = "মেয়াদ: আজীবন আনলিমিটেড প্রকাশনা ও পূর্ণ ফিচার সুবিধা (কখনো মেয়াদোত্তীর্ণ হবে না)",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureBlackCardText
                            )
                        } else if (currentUser?.membershipExpiresAt != null && currentUser!!.membershipExpiresAt > 0L) {
                            val expiryStr = dateFormat.format(Date(currentUser!!.membershipExpiresAt))
                            Text(
                                text = "মেয়াদ উত্তীর্ণের তারিখ: $expiryStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureBlackCardText
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onPlanActivated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goto_home_from_active_plan"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("হোম পেজে প্রবেশ করুন")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Case 2: Payment Pending Verification
            if (pendingPayment != null && !isMemberActive) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = CategoryColor3SkyBlue,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "পেমেন্ট যাচাই প্রক্রিয়াধীন রয়েছে",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureBlackCardText
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "নির্বাচিত প্ল্যান: ${pendingPayment.planName.ifBlank { "সদস্যপদ প্ল্যান" }} (মূল্য: ₹${pendingPayment.amount.toInt()})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureBlackCardText
                        )
                        Text(
                            text = "Transaction ID / UTR: ${pendingPayment.utrRef}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CategoryColor2RoyalPurple
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "অ্যাডমিন কর্তৃক ব্যাংক/UPI যাচাই সম্পন্ন হলে স্বয়ংক্রিয়ভাবে আপনার সদস্যপদ সক্রিয় হবে। পুনরায় পেমেন্ট করার প্রয়োজন নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = CategoryColor1Black
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = onPlanActivated,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("হোম পেজে যান")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Case 3: Plan Selection (New User or Expired Member)
            if (!isMemberActive) {
                // Header Info
                Text(
                    text = "স্বাগতম ${currentUser?.name ?: "লেখক"}! 🌸",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "সাহিত্যের ইচ্ছেঘুড়িতে লিখতে এবং সাহিত্য চর্চা শুরু করতে অ্যাডমিন-অনুমোদিত নিচের প্ল্যানগুলোর মধ্য থেকে আপনার সুবিধাজনক প্ল্যান নির্বাচন করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Real-Time Email Verification Status & Refresh/Resend Card
                if (currentUser != null && !isFreeTrialLocked) {
                    if (isEmailVerified) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CategoryColor5EmeraldGreen.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "ইমেইল ভেরিফাইড",
                                    tint = CategoryColor5EmeraldGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ইমেইল ভেরিফাইড (${currentUser?.email ?: ""}) — ৩০ দিনের ফ্রি ট্রায়ালের জন্য প্রস্তুত ✅",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureBlackCardText
                                )
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_verification_card"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                            border = BorderStroke(1.5.dp, CategoryColor3SkyBlue.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = "ইমেইল ভেরিফিকেশন",
                                        tint = CategoryColor3SkyBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ইমেইল ভেরিফিকেশন প্রয়োজন",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "৩০ দিনের ফ্রি ট্রায়াল চালু করতে আপনার জিমেইল (${currentUser?.email ?: ""}) ভেরিফাই করুন। Gmail-এ ভেরিফাই করার পর লগআউট ছাড়াই নিচের রিফ্রেশ বাটনে চাপ দিন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CategoryColor1Black
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.refreshVerificationStatus(showFeedback = true) },
                                    enabled = !isRefreshingVerification,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("refresh_verification_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CategoryColor3SkyBlue),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    if (isRefreshingVerification) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("যাচাই করা হচ্ছে...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ভেরিফিকেশন রিফ্রেশ করুন")
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.resendVerificationEmail() },
                                    enabled = !isResendingVerification && resendCooldown == 0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("resend_verification_btn"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    when {
                                        isResendingVerification -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("ইমেইল পাঠানো হচ্ছে...")
                                        }
                                        resendCooldown > 0 -> {
                                            Text("আবার পাঠাতে অপেক্ষা করুন (${resendCooldown} সে.)")
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = Icons.Default.Email,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ভেরিফিকেশন ইমেইল আবার পাঠান")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!freeTrialErrorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("free_trial_error_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = CategoryColor8CrimsonRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, CategoryColor8CrimsonRed.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "ত্রুটি",
                                tint = CategoryColor8CrimsonRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = freeTrialErrorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = CategoryColor8CrimsonRed
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "উপলব্ধ সদস্যপদ প্ল্যানসমূহ:",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                // List of Plans
                displayPlans.forEach { plan ->
                    val isFree = plan.price <= 0.0
                    val isSelected = selectedPlanId == plan.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable(enabled = !(isFree && isFreeTrialLocked)) { selectedPlanId = plan.id }
                            .testTag("plan_item_${plan.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = PureWhiteCardBg
                        ),
                        border = if (isSelected)
                            BorderStroke(2.dp, CategoryColor2RoyalPurple)
                        else
                            BorderStroke(1.dp, PureWhiteCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isFree) Icons.Default.LockOpen else Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (isFree) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureBlackCardText
                                        )
                                        Text(
                                            text = if (plan.durationMonths >= 120) "আজীবন" else "মেয়াদ: ${plan.durationMonths} মাস (${plan.durationDays} দিন)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CategoryColor1Black
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isFree) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple
                                ) {
                                    Text(
                                        text = if (isFree) "বিনামূল্যে (₹০)" else "₹${plan.price.toInt()}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (plan.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = plan.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CategoryColor1Black
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action button based on Free or Paid
                            if (isFree) {
                                Button(
                                    onClick = {
                                        if (!isFreeTrialLocked && !isActivatingFreePlan) {
                                            viewModel.activateFreePlan(
                                                plan = plan,
                                                onSuccess = {
                                                    onPlanActivated()
                                                }
                                            )
                                        }
                                    },
                                    enabled = !isActivatingFreePlan && !isFreeTrialLocked,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CategoryColor5EmeraldGreen
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("activate_free_plan_btn"),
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
                                        trialEligibilityState == com.example.data.model.TrialEligibilityState.PENDING -> {
                                            Icon(imageVector = Icons.Default.HourglassTop, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ফ্রি ট্রায়াল আবেদন বিবেচনাধীন রয়েছে")
                                        }
                                        isFreeTrialLocked -> {
                                            Icon(imageVector = Icons.Default.Info, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ইতিমধ্যে ১ মাসের ফ্রি ট্রায়াল ব্যবহৃত হয়েছে")
                                        }
                                        else -> {
                                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("বিনামূল্যে সদস্যপদ সক্রিয় করুন (কোনো ফি লাগবে না)")
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onNavigateToPayment(plan.id)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("select_paid_plan_btn_${plan.id}"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Payment, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("এই প্ল্যানটি নির্বাচন করুন (₹${plan.price.toInt()})")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Voluntary / Guest browsing button
                OutlinedButton(
                    onClick = onPlanActivated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skip_plan_selection_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("পরে নির্বাচন করব (হোমে প্রবেশ করুন)")
                }
            }
        }
    }
}
