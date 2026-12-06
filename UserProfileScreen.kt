package com.example.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.User
import com.example.data.repository.LiteratureRepository
import com.example.ui.MainViewModel
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.util.ImageStorageUtil
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToMySubmissions: () -> Unit,
    onNavigateToPayment: () -> Unit,
    onNavigateToReader: (String) -> Unit = {},
    onNavigateToSubmit: () -> Unit = {},
    onLogout: () -> Unit = {},
    onNavigateToSuperAdminPayment: () -> Unit = {},
    onNavigateToArchive: () -> Unit = {},
    onNavigateToInvoices: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentUser by viewModel.currentUser.collectAsState()
    val isEmailVerified by viewModel.isEmailVerified.collectAsState()
    val isRefreshingVerification by viewModel.isRefreshingVerification.collectAsState()
    val isResendingVerification by viewModel.isResendingVerification.collectAsState()
    val resendCooldown by viewModel.resendVerificationCooldownSeconds.collectAsState()
    val isPhotoUploading by viewModel.isPhotoUploading.collectAsState()
    val myPublishedWritings by viewModel.myPublishedWritings.collectAsState()
    val myPublishedCount by viewModel.myPublishedWritingsCount.collectAsState()

    // Sync active membership and email verification live from Firestore on entry & ON_RESUME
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

    var nameInput by remember { mutableStateOf(currentUser?.name ?: "") }
    var penNameInput by remember { mutableStateOf(currentUser?.penName ?: "") }
    var phoneInput by remember { mutableStateOf(currentUser?.phone ?: "") }
    var emailInput by remember { mutableStateOf(currentUser?.email ?: "") }
    var addressInput by remember { mutableStateOf(currentUser?.address ?: "") }
    var districtInput by remember { mutableStateOf(currentUser?.district ?: "") }
    var stateInput by remember { mutableStateOf(currentUser?.state ?: "") }
    var countryInput by remember { mutableStateOf(currentUser?.country ?: "বাংলাদেশ") }
    var writerBioInput by remember { mutableStateOf(currentUser?.writerBio ?: "") }
    var aboutMeInput by remember { mutableStateOf(currentUser?.aboutMe ?: "") }
    var userPhotoUrl by remember { mutableStateOf(currentUser?.photoUrl ?: "") }
    var profileImageBase64 by remember { mutableStateOf(currentUser?.profileImageBase64 ?: "") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(
        currentUser?.id,
        currentUser?.membershipExpiresAt,
        currentUser?.subscriptionValidUntil,
        currentUser?.isLifetimeAccess()
    ) {
        currentTimeMillis = System.currentTimeMillis()
        val u = currentUser
        if (u != null && !u.isLifetimeAccess() && u.effectiveExpiryMillis() > 0L) {
            while (true) {
                delay(1000L)
                currentTimeMillis = System.currentTimeMillis()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        // User cancelled gallery selection -> return safely without any error message
        if (uri != null && !isPhotoUploading) {
            viewModel.uploadAndSaveProfilePhoto(uri) { savedBase64 ->
                profileImageBase64 = savedBase64
            }
        }
    }

    LaunchedEffect(currentUser) {
        val u = currentUser
        if (u != null) {
            nameInput = u.name
            penNameInput = u.penName
            phoneInput = u.phone
            emailInput = u.email
            addressInput = u.address
            districtInput = u.district
            stateInput = u.state
            countryInput = if (u.country.isNotBlank()) u.country else "বাংলাদেশ"
            writerBioInput = u.writerBio
            aboutMeInput = u.aboutMe
            userPhotoUrl = u.photoUrl
            profileImageBase64 = u.profileImageBase64
        } else {
            // Clear state when logged out so previous user's photo/data is never shown
            nameInput = ""
            penNameInput = ""
            phoneInput = ""
            emailInput = ""
            addressInput = ""
            districtInput = ""
            stateInput = ""
            countryInput = "বাংলাদেশ"
            writerBioInput = ""
            aboutMeInput = ""
            userPhotoUrl = ""
            profileImageBase64 = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("👤 লেখক ও ইউজার প্রোফাইল") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        },
                        modifier = Modifier.testTag("user_logout_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "লগআউট"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val profileRootMaxWidth = if (adaptiveSpec.isExpanded) {
            adaptiveSpec.dashboardMaxWidth
        } else {
            adaptiveSpec.formMaxWidth
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(profileRootMaxWidth)
                    .testTag("user_profile_adaptive_container")
                    .padding(16.dp)
            ) {
                val headerCardBlock: @Composable () -> Unit = {
                    // Header Profile Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, PureWhiteCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    com.example.ui.widgets.ProfileImageWidget(
                        userId = currentUser?.id,
                        profileImageBase64 = profileImageBase64,
                        legacyPhotoUrl = userPhotoUrl,
                        size = 96.dp,
                        isUploading = isPhotoUploading,
                        showCameraBadge = true,
                        observeFirestoreDirectly = true,
                        contentDescription = "প্রোফাইল ছবি",
                        testTag = "profile_photo_box",
                        onClick = {
                            if (!isPhotoUploading) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            if (!isPhotoUploading) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = !isPhotoUploading,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("change_profile_photo_btn")
                    ) {
                        if (isPhotoUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি সংরক্ষণ হচ্ছে...", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🖼️ ছবি পরিবর্তন করুন", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (penNameInput.isNotBlank()) "$nameInput ($penNameInput)" else nameInput.ifBlank { "নতুন সাহিত্যপ্রেমী" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = emailInput.ifBlank { "ইমেইল প্রদান করা হয়নি" },
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val isAdmin = currentUser?.isAdminUser() == true
                    val isSuperAdmin = currentUser?.isSuperAdmin == true ||
                            currentUser?.email.equals(LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true) ||
                            currentUser?.role.equals(User.ROLE_SUPER_ADMIN, ignoreCase = true)
                    val isLifetime = currentUser?.isLifetimeAccess() == true

                    val roleLabel = when {
                        isSuperAdmin -> "সুপার এডমিন (Super Admin & CMS) 👑"
                        isAdmin -> "এডমিন (CMS Manager) 👑"
                        currentUser?.role == User.ROLE_WRITER -> "অনুমোদিত লেখক ✒️"
                        else -> "সাধারণ ইউজার 🌿"
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isAdmin) CategoryColor2RoyalPurple
                        else if (currentUser?.role == User.ROLE_WRITER) CategoryColor5EmeraldGreen.copy(alpha = 0.14f)
                        else Color(0xFFF5F3F7)
                    ) {
                        Text(
                            text = roleLabel,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isAdmin) Color.White
                            else if (currentUser?.role == User.ROLE_WRITER) CategoryColor5EmeraldGreen
                            else PureBlackCardText
                        )
                    }

                    val membershipBadge = when {
                        isAdmin -> "অ্যাডমিন আজীবন সদস্য (Lifetime Access) 🌟"
                        isLifetime -> "আজীবন সদস্য 🌟"
                        currentUser?.isMembershipActive(currentTimeMillis) == true -> "সদস্যপদ সক্রিয় (${currentUser?.effectiveDisplayPlanName() ?: "নিয়মিত"}) ⏳"
                        currentUser?.isMembershipExpired(currentTimeMillis) == true -> "সদস্যপদের মেয়াদ শেষ ⚠️"
                        else -> null
                    }
                    if (membershipBadge != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (currentUser?.isMembershipExpired(currentTimeMillis) == true) {
                                CategoryColor8CrimsonRed.copy(alpha = 0.14f)
                            } else {
                                CategoryColor5EmeraldGreen.copy(alpha = 0.14f)
                            }
                        ) {
                            Text(
                                text = membershipBadge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (currentUser?.isMembershipExpired(currentTimeMillis) == true) {
                                    CategoryColor8CrimsonRed
                                } else {
                                    CategoryColor5EmeraldGreen
                                }
                            )
                        }
                    }
                }
            }
            }

            val quickActionsAndStatusBlock: @Composable () -> Unit = {
            // Live Membership Countdown Card (User Requested Feature)
            currentUser?.let { activeUser ->
                MembershipLiveCountdownCard(
                    user = activeUser,
                    nowMillis = currentTimeMillis,
                    onNavigateToPayment = onNavigateToPayment
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Email Verification Sync Card (only when unverified & non-admin)
                if (currentUser?.isAdminUser() != true && !isEmailVerified) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_email_verification_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                        border = BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "ইমেইল ভেরিফিকেশন",
                                    tint = CategoryColor3SkyBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ইমেইল ভেরিফিকেশন বাকি আছে",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureBlackCardText
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ফ্রি ট্রায়াল ও পূর্ণ নিরাপত্তা সুবিধা পেতে Gmail ভেরিফাই করার পর লগআউট ছাড়াই রিফ্রেশ করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = CategoryColor1Black
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.refreshVerificationStatus(showFeedback = true) },
                                enabled = !isRefreshingVerification,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_refresh_verification_btn"),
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
                                    .testTag("profile_resend_verification_btn"),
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
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Navigation Links
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToMySubmissions() }
                        .testTag("profile_my_writings_btn"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = CategoryColor2RoyalPurple)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("আমার সাহিত্য", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureBlackCardText)
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToPayment() }
                        .testTag("profile_payment_btn"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Badge, contentDescription = null, tint = CategoryColor5EmeraldGreen)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                currentUser?.isAdminUser() == true -> "অ্যাডমিন আজীবন সদস্য 🌟"
                                currentUser?.isLifetimeAccess() == true -> "আজীবন সদস্য 🌟"
                                currentUser?.isMembershipActive() == true -> "সদস্যপদ সক্রিয়"
                                else -> "সদস্যপদ ও পেমেন্ট"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToInvoices() }
                    .testTag("profile_my_invoices_btn"),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Create,
                        contentDescription = null,
                        tint = CategoryColor2RoyalPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🧾 আমার ইনভয়েস ও রসিদ (Invoice Maker)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                        Text(
                            text = "সদস্যপদ, বই, অনুষ্ঠান ও অনুদানের ইনভয়েস এবং A4 PDF তৈরি করুন",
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

            val showSuperAdminViewer = currentUser?.isSuperAdmin == true ||
                    currentUser?.email.equals(LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true) ||
                    currentUser?.role.equals(User.ROLE_SUPER_ADMIN, ignoreCase = true)
            if (showSuperAdminViewer) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSuperAdminPayment() }
                        .testTag("profile_super_admin_payment_viewer_btn"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🔐 সুপার এডমিন পেমেন্ট ভিউয়ার (View Only)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureBlackCardText
                            )
                            Text(
                                text = "কেন্দ্রীয় পেমেন্ট অ্যাকাউন্ট ও সিকিউর ভিউয়ার",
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
            }

            if (adaptiveSpec.isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_expanded_header_row"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        headerCardBlock()
                    }
                    Column(modifier = Modifier.weight(1.1f)) {
                        quickActionsAndStatusBlock()
                    }
                }
            } else {
                headerCardBlock()
                Spacer(modifier = Modifier.height(14.dp))
                quickActionsAndStatusBlock()
            }

            Spacer(modifier = Modifier.height(16.dp))

            // FEATURE 01 & 03: Digital Achievement Badges & Literary Archive Section
            com.example.ui.widgets.BadgeCollectionSection(
                onNavigateToArchive = onNavigateToArchive
            )

            Spacer(modifier = Modifier.height(24.dp))

            // “আমার প্রকাশিত লেখা” Section (# User Requested Feature)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "আমার প্রকাশিত লেখা",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${myPublishedCount}টি প্রকাশিত",
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("my_published_writings_count"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (myPublishedWritings.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_published_writings_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, PureWhiteCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = CategoryColor2RoyalPurple
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "এখনো কোনো লেখা প্রকাশিত হয়নি",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "আপনার কবিতা, গল্প বা সাহিত্য লেখা এডমিন অনুমোদন করে Publish করলে এখানে এবং হোম পেজে একসঙ্গে দেখা যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = CategoryColor1Black
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onNavigateToSubmit() },
                            modifier = Modifier.testTag("empty_state_submit_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Create, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন লেখা জমা দিন")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_published_writings_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val renderPublishedWritingCard: @Composable (com.example.data.model.Writing) -> Unit = { writing ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToReader(writing.id) }
                                .testTag("published_writing_card_${writing.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(1.dp, PureWhiteCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CategoryColor2RoyalPurple.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = writing.category,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CategoryColor2RoyalPurple
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CategoryColor5EmeraldGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "প্রকাশিত ✓",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = CategoryColor5EmeraldGreen
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    val dateText = remember(writing.approvalDate, writing.submitDate) {
                                        val ts = writing.approvalDate ?: writing.submitDate
                                        try {
                                            SimpleDateFormat("dd MMM yyyy", Locale("bn", "BD")).format(Date(ts))
                                        } catch (e: Exception) {
                                            ""
                                        }
                                    }
                                    if (dateText.isNotBlank()) {
                                        Text(
                                            text = dateText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CategoryColor1Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = writing.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureBlackCardText
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = writing.content.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CategoryColor1Black,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = "পঠিত",
                                            modifier = Modifier.size(16.dp),
                                            tint = CategoryColor3SkyBlue
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${writing.views}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CategoryColor1Black
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = "লাইক",
                                            modifier = Modifier.size(16.dp),
                                            tint = CategoryColor8CrimsonRed
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${writing.likes}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CategoryColor1Black
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { onNavigateToReader(writing.id) },
                                        modifier = Modifier.testTag("read_published_btn_${writing.id}"),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("সম্পূর্ণ পড়ুন", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }

                    if (adaptiveSpec.isExpanded) {
                        myPublishedWritings.chunked(2).forEach { rowWritings ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_published_two_col_row"),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowWritings.forEach { writing ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        renderPublishedWritingCard(writing)
                                    }
                                }
                                if (rowWritings.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        myPublishedWritings.forEach { writing ->
                            renderPublishedWritingCard(writing)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Reading Typography Settings, Profile Edit Form, Legal & Account Cards (Centered & Width-Bounded on Tablet)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(adaptiveSpec.formMaxWidth)
                    .testTag("profile_form_adaptive_container")
            ) {
            // Reading Typography & Appearance Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                border = BorderStroke(1.dp, PureWhiteCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FontDownload,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "বাংলা হরফ ও পাঠ সেটিংস (Typography)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "পুরো অ্যাপ এবং রিডারে আপনার পছন্দের বাংলা ফন্ট নির্বাচন করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val selectedFont by viewModel.selectedBengaliFont.collectAsState()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BengaliFont.entries.forEach { fontOption ->
                            val isSelected = fontOption == selectedFont
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) CategoryColor2RoyalPurple.copy(alpha = 0.1f) else Color(0xFFF5F3F7),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setBengaliFont(fontOption) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = fontOption.displayName,
                                            fontFamily = fontOption.asFontFamily(),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isSelected) CategoryColor2RoyalPurple else PureBlackCardText
                                        )
                                        Text(
                                            text = "“আমার সোনার বাংলা, আমি তোমায় ভালোবাসি”",
                                            fontFamily = fontOption.asFontFamily(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CategoryColor1Black
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBg
                                    ) {
                                        Text(
                                            text = fontOption.fontCategory,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.White else CategoryColor1Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Profile Edit Form
            Text(
                text = "ব্যক্তিগত ও লেখক সম্পর্কিত তথ্য সম্পাদনা",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("পূর্ণ নাম *") },
                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = penNameInput,
                onValueChange = { penNameInput = it },
                label = { Text("ছদ্মনাম / লেখক নাম") },
                leadingIcon = { Icon(imageVector = Icons.Default.Badge, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_pen_name_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it },
                label = { Text("মোবাইল নম্বর *") },
                leadingIcon = { Icon(imageVector = Icons.Default.Phone, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_phone_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                label = { Text("ইমেইল ঠিকানা") },
                leadingIcon = { Icon(imageVector = Icons.Default.Email, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_email_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                label = { Text("ঠিকানা / গ্রাম") },
                leadingIcon = { Icon(imageVector = Icons.Default.Home, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_address_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = districtInput,
                    onValueChange = { districtInput = it },
                    label = { Text("জেলা") },
                    leadingIcon = { Icon(imageVector = Icons.Default.LocationCity, contentDescription = null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_district_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = stateInput,
                    onValueChange = { stateInput = it },
                    label = { Text("রাজ্য / বিভাগ") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_state_input"),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = countryInput,
                onValueChange = { countryInput = it },
                label = { Text("দেশ") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_country_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = writerBioInput,
                onValueChange = { writerBioInput = it },
                label = { Text("সংক্ষিপ্ত লেখক পরিচিতি") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_writer_bio_input"),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = aboutMeInput,
                onValueChange = { aboutMeInput = it },
                label = { Text("নিজের সম্পর্কে কিছু কথা") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_about_me_input"),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    viewModel.updateUserProfile(
                        name = nameInput,
                        penName = penNameInput,
                        phone = phoneInput,
                        email = emailInput,
                        address = addressInput,
                        district = districtInput,
                        state = stateInput,
                        country = countryInput,
                        writerBio = writerBioInput,
                        aboutMe = aboutMeInput,
                        photoUrl = userPhotoUrl,
                        onSuccess = onBack
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "প্রোফাইল তথ্য সেভ করুন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(20.dp))

            // Google Play Compliance: Privacy Policy & Terms of Service Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, PureWhiteCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📜 আইনগত ও নিরাপত্তা নীতিমালা",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "গুগল প্লে স্টোর পলিসি ও ইউজার ডেটা প্রটেকশন অনুযায়ী আপনার তথ্যের নিরাপত্তা ও শর্তাবলী পর্যালোচনা করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPrivacyPolicyDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_privacy_policy_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("গোপনীয়তা নীতি", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showTermsDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_terms_of_service_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("শর্তাবলী ও নিয়ম", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Google Play Policy Compliance: User Account Deletion Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                border = BorderStroke(1.dp, CategoryColor8CrimsonRed.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "⚠️ অ্যাকাউন্ট ব্যবস্থাপনা ও মুছে ফেলা",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor8CrimsonRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "আপনি চাইলে যেকোনো সময় আপনার সম্পূর্ণ অ্যাকাউন্ট, লগইন তথ্য এবং ব্যক্তিগত প্রোফাইল চিরতরে মুছে ফেলার আবেদন করতে পারেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_logout_action_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "লগআউট করুন (Logout)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val isAdmin = currentUser?.isSuperAdmin == true || currentUser?.role == User.ROLE_ADMIN || currentUser?.role == "super_admin"
                    if (isAdmin) {
                        Text(
                            text = "🛡️ এটি একটি এডমিন অ্যাকাউন্ট। সিস্টেমের সুরক্ষার স্বার্থে এডমিন অ্যাকাউন্ট সরাসরি মুছে ফেলা যায় না। সহায়তার জন্য মূল কর্তৃপক্ষের সাথে যোগাযোগ করুন।",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CategoryColor8CrimsonRed
                        )
                    } else {
                        OutlinedButton(
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_user_account_btn"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CategoryColor8CrimsonRed
                            ),
                            border = BorderStroke(1.dp, CategoryColor8CrimsonRed),
                            shape = RoundedCornerShape(10.dp),
                            enabled = !isDeletingAccount
                        ) {
                            if (isDeletingAccount) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CategoryColor8CrimsonRed
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("অ্যাকাউন্ট মোছা হচ্ছে...")
                            } else {
                                Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null, tint = CategoryColor8CrimsonRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলুন")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
            }
            }
            }
        }

        // Account Deletion Confirmation Dialog
        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { if (!isDeletingAccount) showDeleteConfirmDialog = false },
                title = {
                    Text(
                        text = "অ্যাকাউন্ট মুছে ফেলার নিশ্চিতকরণ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "আপনি কি নিশ্চিত যে আপনি আপনার অ্যাকাউন্টটি স্থায়ীভাবে মুছে ফেলতে চান?",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "• আপনার নাম, ফোন নম্বর, ইমেইল, প্রোফাইল ছবি এবং লগইন ক্রেডেনশিয়াল ফায়ারবেস অথেনটিকেশন ও ফায়ারস্টোর থেকে অবিলম্বে ডিলিট করা হবে।\n\n• ইতিপূর্বে প্ল্যাটফর্মে প্রকাশিত সাহিত্যসমূহ সাহিত্যিক সংরক্ষণাগারে সংরক্ষিত থাকবে (যদি না আপনি কোনো নির্দিষ্ট লেখা অপসরণের লিখিত অনুরোধ জানান)।\n\n• এই কাজটি চূড়ান্ত এবং এটি কখনোই পুনরুদ্ধার করা যাবে না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isDeletingAccount = true
                            viewModel.deleteUserAccount(
                                onSuccess = {
                                    isDeletingAccount = false
                                    showDeleteConfirmDialog = false
                                    onLogout()
                                },
                                onError = {
                                    isDeletingAccount = false
                                    showDeleteConfirmDialog = false
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("হ্যাঁ, চিরতরে মুছুন")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteConfirmDialog = false },
                        enabled = !isDeletingAccount
                    ) {
                        Text("বাতিল")
                    }
                }
            )
        }

        // Privacy Policy Dialog
        if (showPrivacyPolicyDialog) {
            AlertDialog(
                onDismissRequest = { showPrivacyPolicyDialog = false },
                title = {
                    Text(
                        text = "গোপনীয়তা নীতি (Privacy Policy)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .verticalScroll(scroll)
                    ) {
                        Text(
                            text = "সাহিত্যের ইচ্ছেঘুড়ি (Sahityer Iccheghuri) ব্যবহারকারীদের গোপনীয়তাকে সর্বোচ্চ অগ্রাধিকার প্রদান করে।\n\n" +
                                    "১. সংগৃহীত তথ্য:\n" +
                                    "আমরা শুধুমাত্র ইউজার লগইন (গুগল সাইন-ইন / ইমেইল), লেখকের নাম, কলম নাম, ইমেইল ও প্রোফাইল ছবি সংগ্রহ করি যা অ্যাপে লেখালেখি ও যোগাযোগের জন্য প্রয়োজনীয়।\n\n" +
                                    "২. তথ্যের ব্যবহার:\n" +
                                    "আপনার তথ্য সাহিত্য প্রকাশ, লেখক পরিচিতি তৈরি ও নোটিফিকেশন পাঠানোর উদ্দেশ্যে ব্যবহৃত হয়। কোনো তৃতীয় পক্ষের বিজ্ঞাপনী নেটওয়ার্কের কাছে ব্যবহারকারীর ব্যক্তিগত তথ্য বিক্রয় বা হস্তান্তর করা হয় না।\n\n" +
                                    "৩. লোকাল ও ক্লাউড স্টোরেজ:\n" +
                                    "অফলাইনে সাহিত্য পড়ার সুবিধার জন্য ডিভাইসে লোকাল ডাটাবেস (Room DB) এবং ক্লাউডে সুরক্ষার জন্য Google Firebase (Firestore, Auth, Storage) ব্যবহৃত হয়।\n\n" +
                                    "৪. অ্যাকাউন্ট ও ডাটা ডিলিট করার অধিকার:\n" +
                                    "ব্যবহারকারী যেকোনো সময় প্রোফাইল স্ক্রিন থেকে সরাসরি 'অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলুন' বাটনে ক্লিক করে নিজের অ্যাকাউন্ট ও ব্যক্তিগত তথ্য তাৎক্ষণিকভাবে মুছে ফেলতে পারেন।\n\n" +
                                    "৫. যোগাযোগ:\n" +
                                    "গোপনীয়তা সংক্রান্ত যেকোনো প্রশ্নে যোগাযোগ করুন: baborhossain225@gmail.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPrivacyPolicyDialog = false }) {
                        Text("বুঝেছি")
                    }
                }
            )
        }

        // Terms of Service Dialog
        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = {
                    Text(
                        text = "ব্যবহারের শর্তাবলী (Terms of Service)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .verticalScroll(scroll)
                    ) {
                        Text(
                            text = "সাহিত্যের ইচ্ছেঘুড়ি প্ল্যাটফর্মে স্বাগতম। এই প্ল্যাটফর্ম ব্যবহারে নিম্নলিখিত শর্তাবলী প্রযোজ্য:\n\n" +
                                    "১. সাহিত্যিক মৌলিকত্ব ও স্বত্বাধিকার:\n" +
                                    "প্ল্যাটফর্মে জমা দেওয়া প্রতিটি সাহিত্যকর্মের পূর্ণ মেধা ও কপিরাইট স্বত্ব লেখকের নিজস্ব। অন্য কারো লেখা নিজের নামে প্রকাশ করা সম্পূর্ণ নিষিদ্ধ।\n\n" +
                                    "২. নিষিদ্ধ বিষয়বস্তু:\n" +
                                    "কোনো প্রকার অশালীন, হিংসাত্মক, সাম্প্রদায়িক বা কারো মানহানিকর লেখা ও মন্তব্য কঠোরভাবে নিষিদ্ধ।\n\n" +
                                    "৩. এডমিন নিরীক্ষণ ও মডারেশন:\n" +
                                    "প্লে-স্টোর ইউজার জেনারেটেড কন্টেন্ট (UGC) পলিসি অনুসারে যে কোনো লেখা বা মন্তব্য প্রকাশের পূর্বে বা পরে কর্তৃপক্ষের নিরীক্ষণের মাধ্যমে গ্রহণ, সংশোধন বা বাতিল করার অধিকার সংরক্ষিত।\n\n" +
                                    "৪. রিপোর্ট করার সুযোগ:\n" +
                                    "পাঠকগণ যে কোনো আপত্তিজনক সাহিত্য বা মন্তব্যের বিরুদ্ধে 'রিপোর্ট' করার পূর্ণ অধিকার রাখেন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTermsDialog = false }) {
                        Text("সম্মত আছি")
                    }
                }
            )
        }
    }
}

@Composable
fun MembershipLiveCountdownCard(
    user: User,
    nowMillis: Long = System.currentTimeMillis(),
    onNavigateToPayment: () -> Unit = {}
) {
    val countdown = remember(
        user.id,
        user.role,
        user.isSuperAdmin,
        user.hasPaidRegistration,
        user.membershipStatus,
        user.activePlanId,
        user.activePlanName,
        user.membershipStartAt,
        user.membershipExpiresAt,
        user.subscriptionValidUntil,
        nowMillis / 1000L
    ) {
        user.calculateCountdownState(nowMillis)
    }

    val containerColor = PureWhiteCardBg

    val borderColor = when {
        countdown.isLifetime -> CategoryColor5EmeraldGreen.copy(alpha = 0.45f)
        countdown.isActive -> CategoryColor2RoyalPurple.copy(alpha = 0.45f)
        countdown.isExpired -> CategoryColor8CrimsonRed.copy(alpha = 0.45f)
        else -> PureWhiteCardBorder
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_membership_countdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = if (countdown.isExpired) CategoryColor8CrimsonRed else CategoryColor2RoyalPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "সদস্যপদের মেয়াদ ও স্ট্যাটাস",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        countdown.isLifetime -> CategoryColor5EmeraldGreen
                        countdown.isActive -> CategoryColor2RoyalPurple
                        countdown.isExpired -> CategoryColor8CrimsonRed
                        else -> CategoryColor1Black
                    }
                ) {
                    Text(
                        text = countdown.statusTitle,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("profile_membership_status_badge"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                countdown.isLifetime -> {
                    Text(
                        text = "আজীবন সদস্য",
                        modifier = Modifier.testTag("profile_membership_lifetime_text"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CategoryColor2RoyalPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "প্ল্যান: ${user.effectiveDisplayPlanName()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PureBlackCardText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "আপনার আজীবন সদস্যপদ সক্রিয় রয়েছে (কোনো মেয়াদ শেষ হওয়ার তারিখ নেই)।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )
                }

                countdown.isActive -> {
                    Text(
                        text = "প্ল্যান: ${user.effectiveDisplayPlanName()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PureBlackCardText
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Prominent Live Countdown Text (e.g., "২৯ দিন ১৪ ঘণ্টা ২৫ মিনিট বাকি" / "২৯ দিন ১৪ ঘণ্টা বাকি")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF5F3F7),
                        border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "অবশিষ্ট সময় (Live Countdown)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor1Black
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = countdown.formattedCountdownText,
                                modifier = Modifier.testTag("profile_membership_countdown_text"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = CategoryColor2RoyalPurple,
                                textAlign = TextAlign.Center
                            )
                            if (countdown.shortDayHourText != countdown.formattedCountdownText) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "(${countdown.shortDayHourText})",
                                    modifier = Modifier.testTag("profile_membership_short_countdown_text"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = CategoryColor1Black,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CountdownUnitBox(
                                    value = User.toBengaliDigits(countdown.remainingDays),
                                    label = "দিন",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("countdown_days_box")
                                )
                                CountdownUnitBox(
                                    value = User.toBengaliDigits(countdown.remainingHours),
                                    label = "ঘণ্টা",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("countdown_hours_box")
                                )
                                CountdownUnitBox(
                                    value = User.toBengaliDigits(countdown.remainingMinutes),
                                    label = "মিনিট",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("countdown_minutes_box")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val expiryFormatted = remember(countdown.expiryMillis) {
                        try {
                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")).format(Date(countdown.expiryMillis))
                        } catch (e: Exception) {
                            ""
                        }
                    }
                    if (expiryFormatted.isNotBlank()) {
                        Text(
                            text = "মেয়াদ উত্তীর্ণের তারিখ: $expiryFormatted",
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor1Black
                        )
                    }
                }

                countdown.isExpired -> {
                    Text(
                        text = "সদস্যপদের মেয়াদ শেষ",
                        modifier = Modifier.testTag("profile_membership_expired_text"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CategoryColor8CrimsonRed
                    )
                    if (countdown.expiryMillis > 0L) {
                        val expiredFormatted = remember(countdown.expiryMillis) {
                            try {
                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")).format(Date(countdown.expiryMillis))
                            } catch (e: Exception) {
                                ""
                            }
                        }
                        if (expiredFormatted.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "মেয়াদ শেষ হয়েছে: $expiredFormatted",
                                style = MaterialTheme.typography.bodySmall,
                                color = CategoryColor1Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onNavigateToPayment,
                        modifier = Modifier.testTag("profile_renew_membership_btn"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("সদস্যপদ নবায়ন করুন", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                else -> {
                    Text(
                        text = "কোনো সক্রিয় সদস্যপদ নেই",
                        modifier = Modifier.testTag("profile_membership_inactive_text"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PureBlackCardText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "সাহিত্য জমা ও প্রকাশের সুবিধার জন্য একটি সদস্যপদ প্ল্যান সক্রিয় করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = PureWhiteCardBg,
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = CategoryColor2RoyalPurple
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureBlackCardText
            )
        }
    }
}
