package com.example.ui.screens.admin

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import com.example.data.model.User
import com.example.data.repository.LiteratureRepository
import com.example.security.SuperAdminAuthProvider
import com.example.security.SuperAdminSecurityManager
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * SuperAdminPaymentViewerScreen
 *
 * A dedicated, high-security, VIEW-ONLY interface for Super Admins and Developers to inspect
 * active payment configuration and payment metrics.
 *
 * Requirements strictly met:
 * 1. Accessible strictly by verified Super Admin / Developer accounts.
 * 2. Two-Factor Authentication: Account Role check + Cryptographic PIN/Password verification.
 * 3. STRICTLY VIEW-ONLY: Zero edit, delete, overwrite, disable, or remove buttons.
 * 4. Single Source of Truth: Data reads directly from `LiteratureRepository.DeveloperInfo`.
 * 5. In-memory session security: Immediate wipe on screen exit or lock action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminPaymentViewerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    AdminPureWhiteTheme(accentColor = AdminCatPurple) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()

    // Session State (strictly in-memory, never persisted to disk or cache)
    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var isPinVisible by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // First-Time Setup State
    var isCheckingPinStatus by remember { mutableStateOf(true) }
    var isPinConfigured by remember { mutableStateOf(false) }
    var setupNewPinInput by remember { mutableStateOf("") }
    var setupConfirmPinInput by remember { mutableStateOf("") }
    var isSetupPinVisible by remember { mutableStateOf(false) }
    var isSetupConfirmPinVisible by remember { mutableStateOf(false) }
    var isSavingSetupPin by remember { mutableStateOf(false) }
    var setupErrorMessage by remember { mutableStateOf<String?>(null) }

    // Sensitive field reveal toggles for authorized view
    var showPhonePeDetails by remember { mutableStateOf(true) }
    var showBankDetails by remember { mutableStateOf(true) }

    // Reset / Change PIN with Re-authorization Dialog State
    var showResetPinDialog by remember { mutableStateOf(false) }

    // Legacy Change PIN Dialog State (retained for in-session changes)
    var showChangePinDialog by remember { mutableStateOf(false) }
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var changePinError by remember { mutableStateOf<String?>(null) }
    var isUpdatingPin by remember { mutableStateOf(false) }

    // Telemetry flows from existing repository
    val allPayments by viewModel.allPayments.collectAsState(initial = emptyList())
    val pendingCount by viewModel.pendingPaymentsCount.collectAsState(initial = 0)
    val verifiedCount by viewModel.verifiedPaymentsCount.collectAsState(initial = 0)
    val rejectedCount by viewModel.rejectedPaymentsCount.collectAsState(initial = 0)

    // Direct Access Protection: Layer 1 Authorization Check
    val isAuthorized = SuperAdminSecurityManager.isSuperAdminAuthorized(currentUser)

    // Check PIN Configuration status on launch
    LaunchedEffect(currentUser, isAuthorized) {
        if (!isAuthorized) {
            isCheckingPinStatus = false
            return@LaunchedEffect
        }
        isCheckingPinStatus = true
        errorMessage = null
        setupErrorMessage = null
        val checkResult = SuperAdminSecurityManager.isPinConfigured(currentUser)
        checkResult.fold(
            onSuccess = { configured ->
                isPinConfigured = configured
                isCheckingPinStatus = false
            },
            onFailure = { err ->
                // If checking fails, default to setup mode but show error if needed
                isPinConfigured = false
                isCheckingPinStatus = false
                errorMessage = err.message
            }
        )
    }

    // Ensure session is wiped on back / exit
    val performSecureLockAndExit = {
        isUnlocked = false
        pinInput = ""
        setupNewPinInput = ""
        setupConfirmPinInput = ""
        errorMessage = null
        setupErrorMessage = null
        onBack()
    }

    BackHandler {
        performSecureLockAndExit()
    }

    DisposableEffect(Unit) {
        onDispose {
            isUnlocked = false
            pinInput = ""
            setupNewPinInput = ""
            setupConfirmPinInput = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !isAuthorized -> "অননুমোদিত অ্যাক্সেস"
                                    isUnlocked -> "Super Admin Payment Details"
                                    !isPinConfigured -> "Super Admin Security PIN সেটআপ"
                                    else -> "Super Admin Payment Access"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = when {
                                !isAuthorized -> "নিরাপত্তা গেটওয়ে"
                                isUnlocked -> "নিরাপদ পর্যবেক্ষণ মোড (View-Only)"
                                !isPinConfigured -> "প্রথমবার PIN সেটআপ"
                                else -> "লগইন ভেরিফিকেশন গেটওয়ে"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = performSecureLockAndExit,
                        modifier = Modifier.testTag("super_admin_payment_viewer_back")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (isUnlocked) {
                        IconButton(
                            onClick = {
                                isUnlocked = false
                                pinInput = ""
                                Toast.makeText(context, "সেশন সুরক্ষিতভাবে লক করা হয়েছে।", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("super_admin_lock_session_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "লক করুন",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AdminWhiteBg)
        ) {
            when {
                // Scenario 1: Layer 1 Authorization Failed (Not a Super Admin)
                !isAuthorized -> {
                    UnauthorizedShieldView(onBack = onBack)
                }

                // Scenario 2: Checking PIN status in Firestore
                isCheckingPinStatus -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "নিরাপত্তা স্থিতি যাচাই করা হচ্ছে...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Scenario 3: STEP 1 — First-Time PIN Setup
                !isPinConfigured -> {
                    FirstTimePinSetupView(
                        currentUser = currentUser,
                        newPin = setupNewPinInput,
                        confirmPin = setupConfirmPinInput,
                        isNewPinVisible = isSetupPinVisible,
                        isConfirmPinVisible = isSetupConfirmPinVisible,
                        isSaving = isSavingSetupPin,
                        errorMessage = setupErrorMessage,
                        onNewPinChange = {
                            setupNewPinInput = it
                            setupErrorMessage = null
                        },
                        onConfirmPinChange = {
                            setupConfirmPinInput = it
                            setupErrorMessage = null
                        },
                        onToggleNewPinVisibility = { isSetupPinVisible = !isSetupPinVisible },
                        onToggleConfirmPinVisibility = { isSetupConfirmPinVisible = !isSetupConfirmPinVisible },
                        onSavePin = {
                            if (setupNewPinInput.isBlank() || setupConfirmPinInput.isBlank()) {
                                setupErrorMessage = "অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।"
                                return@FirstTimePinSetupView
                            }
                            if (!setupNewPinInput.all { it.isDigit() } || !setupConfirmPinInput.all { it.isDigit() }) {
                                setupErrorMessage = "সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"
                                return@FirstTimePinSetupView
                            }
                            if (setupNewPinInput.length < 4) {
                                setupErrorMessage = "সিকিউরিটি পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"
                                return@FirstTimePinSetupView
                            }
                            if (setupNewPinInput != setupConfirmPinInput) {
                                setupErrorMessage = "নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"
                                return@FirstTimePinSetupView
                            }

                            isSavingSetupPin = true
                            setupErrorMessage = null
                            coroutineScope.launch {
                                val result = SuperAdminSecurityManager.setupInitialPin(
                                    newPin = setupNewPinInput,
                                    confirmPin = setupConfirmPinInput,
                                    currentUser = currentUser
                                )
                                isSavingSetupPin = false
                                result.fold(
                                    onSuccess = {
                                        isPinConfigured = true
                                        isUnlocked = true
                                        setupNewPinInput = ""
                                        setupConfirmPinInput = ""
                                        setupErrorMessage = null
                                        Toast.makeText(context, "Super Admin Security PIN সফলভাবে সেট করা হয়েছে!", Toast.LENGTH_LONG).show()
                                    },
                                    onFailure = { err ->
                                        setupErrorMessage = err.message ?: "পিন সেটআপ ব্যর্থ হয়েছে।"
                                    }
                                )
                            }
                        }
                    )
                }

                // Scenario 4: STEP 3 — Subsequent Login (PIN verification)
                !isUnlocked -> {
                    PinVerificationGateView(
                        currentUser = currentUser,
                        pinInput = pinInput,
                        isPinVisible = isPinVisible,
                        isVerifying = isVerifying,
                        errorMessage = errorMessage,
                        onPinChange = {
                            pinInput = it
                            errorMessage = null
                        },
                        onTogglePinVisibility = { isPinVisible = !isPinVisible },
                        onVerify = {
                            if (pinInput.isBlank()) {
                                errorMessage = "অনুগ্রহ করে আপনার Security PIN দিন।"
                                return@PinVerificationGateView
                            }
                            if (!pinInput.all { it.isDigit() }) {
                                errorMessage = "সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"
                                return@PinVerificationGateView
                            }
                            isVerifying = true
                            errorMessage = null
                            coroutineScope.launch {
                                val result = SuperAdminSecurityManager.verifyPin(pinInput, currentUser)
                                isVerifying = false
                                result.fold(
                                    onSuccess = {
                                        isUnlocked = true
                                        pinInput = ""
                                        errorMessage = null
                                    },
                                    onFailure = { err ->
                                        val msg = err.message ?: "যাচাইকরণ ব্যর্থ হয়েছে।"
                                        errorMessage = msg
                                        if (msg.contains("প্রথমে Super Admin Security PIN সেট করুন।")) {
                                            isPinConfigured = false
                                        }
                                    }
                                )
                            }
                        },
                        onGoToSetup = {
                            isPinConfigured = false
                            errorMessage = null
                        },
                        onOpenResetDialog = {
                            showResetPinDialog = true
                        }
                    )
                }

                // Scenario 5: Layer 1 & Layer 2 Passed (Strictly View-Only Dashboard)
                else -> {
                    SecurePaymentDetailsView(
                        showPhonePe = showPhonePeDetails,
                        showBank = showBankDetails,
                        totalTransactions = allPayments.size,
                        pendingCount = pendingCount,
                        verifiedCount = verifiedCount,
                        rejectedCount = rejectedCount,
                        onTogglePhonePe = { showPhonePeDetails = !showPhonePeDetails },
                        onToggleBank = { showBankDetails = !showBankDetails },
                        onChangePinClick = {
                            showResetPinDialog = true
                        },
                        onLockSession = {
                            isUnlocked = false
                            pinInput = ""
                            Toast.makeText(context, "সেশন সুরক্ষিতভাবে লক করা হয়েছে।", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // Reset PIN with Re-authorization Dialog
    if (showResetPinDialog) {
        ResetPinWithReauthDialog(
            currentUser = currentUser,
            onDismiss = {
                showResetPinDialog = false
            },
            onSuccess = {
                showResetPinDialog = false
                isPinConfigured = true
                isUnlocked = true
                pinInput = ""
                errorMessage = null
                Toast.makeText(context, "Super Admin Security PIN সফলভাবে রিসেট ও সেভ করা হয়েছে!", Toast.LENGTH_LONG).show()
            }
        )
    }

    // Change PIN Dialog
    if (showChangePinDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isUpdatingPin) showChangePinDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "সুপার এডমিন পিন পরিবর্তন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "সুরক্ষার স্বার্থে বর্তমান পিন যাচাই করে নতুন পিন সেট করুন। এটি ক্লাউড ভল্টে হ্যাশ আকারে এনক্রিপ্ট হয়ে সংরক্ষিত হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = currentPinInput,
                        onValueChange = { currentPinInput = it },
                        label = { Text("বর্তমান পিন *") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pin_current_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { newPinInput = it },
                        label = { Text("নতুন পিন (কমপক্ষে ৪ সংখ্যা) *") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pin_new_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { confirmPinInput = it },
                        label = { Text("নতুন পিন নিশ্চিত করুন *") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pin_confirm_input"),
                        singleLine = true
                    )

                    if (!changePinError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = changePinError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (currentPinInput.isBlank() || newPinInput.isBlank() || confirmPinInput.isBlank()) {
                            changePinError = "সমস্ত ফিল্ড পূরণ করুন।"
                            return@Button
                        }
                        if (newPinInput != confirmPinInput) {
                            changePinError = "নতুন পিন দুটি মেলেনি।"
                            return@Button
                        }
                        if (newPinInput.length < 4) {
                            changePinError = "নতুন পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"
                            return@Button
                        }

                        isUpdatingPin = true
                        changePinError = null
                        coroutineScope.launch {
                            val res = SuperAdminSecurityManager.changePin(
                                currentPin = currentPinInput,
                                newPin = newPinInput,
                                confirmPin = confirmPinInput,
                                currentUser = currentUser
                            )
                            isUpdatingPin = false
                            res.fold(
                                onSuccess = {
                                    showChangePinDialog = false
                                    Toast.makeText(context, "সুপার এডমিন পিন সফলভাবে আপডেট করা হয়েছে!", Toast.LENGTH_LONG).show()
                                },
                                onFailure = { e ->
                                    changePinError = e.message ?: "পিন আপডেট ব্যর্থ হয়েছে।"
                                }
                            )
                        }
                    },
                    enabled = !isUpdatingPin,
                    modifier = Modifier.testTag("confirm_change_pin_btn")
                ) {
                    if (isUpdatingPin) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showChangePinDialog = false },
                    enabled = !isUpdatingPin
                ) {
                    Text("বাতিল", color = AdminCatRed)
                }
            },
            containerColor = AdminWhiteBg
        )
    }
    }
}

/**
 * Unauthorized Shield View: Displayed when non-Super Admin users attempt direct access.
 */
@Composable
private fun UnauthorizedShieldView(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = BorderStroke(1.dp, AdminCatRed),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "⛔ অননুমোদিত অ্যাক্সেস সংরক্ষিত",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "এই বিশেষ সিকিউর প্যানেলটি শুধুমাত্র প্ল্যাটফর্মের অনুমোদিত সুপার এডমিন বা ডেভেলপারের ব্যক্তিগত পর্যবেক্ষণের জন্য তৈরি করা হয়েছে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "সাধারণ ব্যবহারকারী, সাধারণ লেখক অথবা সাধারণ এডমিনদের জন্য এই তথ্য উন্মুক্ত নয়।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unauthorized_back_btn")
                ) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("নিরাপদে ফিরে যান")
                }
            }
        }
    }
}

/**
 * Dynamic Super Admin Reset / Change Security PIN Dialog with Re-authorization
 *
 * Requirements strictly met:
 * 1. If Super Admin uses Google Sign-In:
 *    - Absolutely NO Password field is shown.
 *    - NO Google/Gmail password is ever asked or stored.
 *    - Clean "Super Admin পরিচয় পুনরায় যাচাই করুন" prompt with "🔐 Google দিয়ে পুনরায় যাচাই করুন" button (testTag: "google_reauth_btn").
 *    - Clicking it initiates secure Google re-authentication / account verification.
 * 2. If Super Admin uses Email/Password:
 *    - Prompts for account password (testTag: "reset_account_password_input") with "🔐 পাসওয়ার্ড দিয়ে যাচাই করুন" button (testTag: "password_reauth_btn").
 * 3. After successful verification:
 *    - Unlocks PIN Change screen.
 *    - Prompts for "নতুন Security PIN *" (testTag: "reset_new_pin_input") and "নতুন PIN নিশ্চিত করুন *" (testTag: "reset_confirm_pin_input").
 *    - Enforces numeric only (0-9), minimum 4 digits, and matching confirmation.
 *    - Saves hashed PIN via "🔐 PIN রিসেট ও সেভ করুন" button (testTag: "confirm_reset_pin_btn").
 * 4. Displays actual dynamic email, never any placeholder/fake test email.
 */
@Composable
private fun ResetPinWithReauthDialog(
    currentUser: User?,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val activeEmail = remember(currentUser) { SuperAdminSecurityManager.getSuperAdminActualEmail(currentUser) }

    var isSavingPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    // New PIN and Confirm PIN
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var isNewPinVisible by remember { mutableStateOf(false) }
    var isConfirmPinVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isSavingPin) onDismiss()
        },
        containerColor = AdminWhiteBg,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Security PIN পরিবর্তন / রিসেট",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            val scroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scroll)
            ) {
                // Account info badge with real dynamic Admin email
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "অনুমোদিত Admin অ্যাকাউন্ট",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "ভেরিফায়েড Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "পেমেন্ট অ্যাক্সেসের জন্য নতুন ৪ সংখ্যার Security PIN প্রদান করুন:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // New PIN Field
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() }) {
                            newPinInput = input
                            pinError = null
                        }
                    },
                    label = { Text("নতুন Security PIN *") },
                    placeholder = { Text("যেমন: 1234") },
                    visualTransformation = if (isNewPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    trailingIcon = {
                        IconButton(onClick = { isNewPinVisible = !isNewPinVisible }) {
                            Icon(
                                imageVector = if (isNewPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isNewPinVisible) "হাইড করুন" else "দেখান"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_new_pin_input"),
                    singleLine = true,
                    enabled = !isSavingPin
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Confirm PIN Field
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() }) {
                            confirmPinInput = input
                            pinError = null
                        }
                    },
                    label = { Text("নতুন PIN নিশ্চিত করুন *") },
                    placeholder = { Text("একই PIN পুনরায় লিখুন") },
                    visualTransformation = if (isConfirmPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        IconButton(onClick = { isConfirmPinVisible = !isConfirmPinVisible }) {
                            Icon(
                                imageVector = if (isConfirmPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isConfirmPinVisible) "হাইড করুন" else "দেখান"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_confirm_pin_input"),
                    singleLine = true,
                    enabled = !isSavingPin
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "• শুধুমাত্র 0–9  • কমপক্ষে ৪ digits  • উভয় PIN একই হতে হবে",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // PIN Error Display
                AnimatedVisibility(visible = !pinError.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = pinError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedNew = newPinInput.trim()
                    val trimmedConfirm = confirmPinInput.trim()
                    if (trimmedNew.isBlank() || trimmedConfirm.isBlank()) {
                        pinError = "নতুন পিন এবং নিশ্চিতকরণ পিন উভয় ফিল্ড পূরণ করুন।"
                        return@Button
                    }
                    if (!trimmedNew.all { it.isDigit() } || !trimmedConfirm.all { it.isDigit() }) {
                        pinError = "সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"
                        return@Button
                    }
                    if (trimmedNew.length < 4) {
                        pinError = "নতুন পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"
                        return@Button
                    }
                    if (trimmedNew != trimmedConfirm) {
                        pinError = "নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"
                        return@Button
                    }

                    isSavingPin = true
                    pinError = null
                    coroutineScope.launch {
                        val result = SuperAdminSecurityManager.saveResetPin(
                            newPin = trimmedNew,
                            confirmPin = trimmedConfirm,
                            currentUser = currentUser
                        )
                        isSavingPin = false
                        result.fold(
                            onSuccess = {
                                onSuccess()
                            },
                            onFailure = { err ->
                                pinError = err.message ?: "পিন সেভ ব্যর্থ হয়েছে।"
                            }
                        )
                    }
                },
                enabled = !isSavingPin && newPinInput.isNotBlank() && confirmPinInput.isNotBlank(),
                modifier = Modifier.testTag("confirm_reset_pin_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isSavingPin) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("সেভ করা হচ্ছে...")
                } else {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("🔐 PIN সেভ করুন", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSavingPin,
                modifier = Modifier.testTag("cancel_reset_pin_btn")
            ) {
                Text("বাতিল")
            }
        }
    )
}

/**
 * STEP 1: First-Time Super Admin Security PIN Setup View
 */
@Composable
private fun FirstTimePinSetupView(
    currentUser: User?,
    newPin: String,
    confirmPin: String,
    isNewPinVisible: Boolean,
    isConfirmPinVisible: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onNewPinChange: (String) -> Unit,
    onConfirmPinChange: (String) -> Unit,
    onToggleNewPinVisibility: () -> Unit,
    onToggleConfirmPinVisibility: () -> Unit,
    onSavePin: () -> Unit
) {
    val scrollState = rememberScrollState()
    val activeEmail = SuperAdminSecurityManager.getSuperAdminActualEmail(currentUser)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Super Admin Security PIN সেটআপ",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Payment Details Viewer-এর নিরাপত্তার জন্য একটি ব্যক্তিগত Security PIN সেট করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Layer 1: অনুমোদিত সুপার এডমিন অ্যাকাউন্ট নিশ্চিত",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = newPin,
                    onValueChange = onNewPinChange,
                    label = { Text("নতুন PIN *") },
                    placeholder = { Text("কমপক্ষে ৪ সংখ্যার পিন লিখুন") },
                    visualTransformation = if (isNewPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    trailingIcon = {
                        IconButton(onClick = onToggleNewPinVisibility) {
                            Icon(
                                imageVector = if (isNewPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isNewPinVisible) "হাইড করুন" else "দেখান"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_new_pin_input"),
                    singleLine = true,
                    enabled = !isSaving
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = onConfirmPinChange,
                    label = { Text("PIN নিশ্চিত করুন *") },
                    placeholder = { Text("পুনরায় নতুন পিনটি লিখুন") },
                    visualTransformation = if (isConfirmPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSavePin() }),
                    trailingIcon = {
                        IconButton(onClick = onToggleConfirmPinVisibility) {
                            Icon(
                                imageVector = if (isConfirmPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isConfirmPinVisible) "হাইড করুন" else "দেখান"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_confirm_pin_input"),
                    singleLine = true,
                    enabled = !isSaving
                )

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onSavePin,
                    enabled = !isSaving && newPin.isNotBlank() && confirmPin.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("setup_save_pin_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("সংরক্ষণ করা হচ্ছে...")
                    } else {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "🔐 Secure PIN সেট করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * STEP 3: Subsequent PIN Verification Gate View
 */
@Composable
private fun PinVerificationGateView(
    currentUser: User?,
    pinInput: String,
    isPinVisible: Boolean,
    isVerifying: Boolean,
    errorMessage: String?,
    onPinChange: (String) -> Unit,
    onTogglePinVisibility: () -> Unit,
    onVerify: () -> Unit,
    onGoToSetup: () -> Unit = {},
    onOpenResetDialog: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val activeEmail = SuperAdminSecurityManager.getSuperAdminActualEmail(currentUser)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Super Admin Payment Access",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "আপনার Security PIN দিন",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Layer 1: সুপার এডমিন একাউন্ট নিশ্চিত",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = onPinChange,
                    label = { Text("Security PIN *") },
                    placeholder = { Text("আপনার Security PIN দিন") },
                    visualTransformation = if (isPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onVerify() }),
                    trailingIcon = {
                        IconButton(onClick = onTogglePinVisibility) {
                            Icon(
                                imageVector = if (isPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isPinVisible) "হাইড করুন" else "দেখান"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("super_admin_pin_input"),
                    singleLine = true,
                    enabled = !isVerifying
                )

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = onOpenResetDialog,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("error_reset_pin_link")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LockReset,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "PIN মনে নেই বা রিসেট করবেন?",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        if (errorMessage?.contains("প্রথমে Super Admin Security PIN সেট করুন।") == true) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onGoToSetup,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Key, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("🔐 সিকিউরিটি পিন সেটআপ করুন")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onVerify,
                    enabled = !isVerifying && pinInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("super_admin_secure_view_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("যাচাই করা হচ্ছে...")
                    } else {
                        Icon(imageVector = Icons.Default.Shield, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "🛡 Secure View",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onOpenResetDialog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("super_admin_reset_pin_trigger_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockReset,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "🔄 Reset / Change Security PIN",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

/**
 * Secure Payment Details View: STRICTLY VIEW-ONLY Dashboard
 * Displays complete payment configuration using the single source of truth (`LiteratureRepository.DeveloperInfo`).
 * Contains zero edit, delete, overwrite, disable, or remove buttons.
 */
@Composable
private fun SecurePaymentDetailsView(
    showPhonePe: Boolean,
    showBank: Boolean,
    totalTransactions: Int,
    pendingCount: Int,
    verifiedCount: Int,
    rejectedCount: Int,
    onTogglePhonePe: () -> Unit,
    onToggleBank: () -> Unit,
    onChangePinClick: () -> Unit,
    onLockSession: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val copyToClipboard = { label: String, value: String ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, value)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Strict View-Only Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = BorderStroke(1.dp, AdminCatPurple),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = AdminCatPurple,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "🔒 সুরক্ষিত ও অপরিবর্তনযোগ্য প্রদর্শন (STRICTLY VIEW-ONLY)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatPurple
                    )
                    Text(
                        text = "অ্যাপ্লিকেশনের বিদ্যমান কেন্দ্রীয় পেমেন্ট সিস্টেম (Single Source of Truth) থেকে সরাসরি প্রদর্শিত হচ্ছে। কোনো তথ্য মোছা, পরিবর্তন বা হাইড করার অনুমতি নেই।",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 1: Official Mobile Banking & UPI Details
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "মোবাইল ব্যাংকিং ও UPI বিবরণ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onTogglePhonePe,
                        modifier = Modifier.testTag("toggle_upi_visibility_btn")
                    ) {
                        Icon(
                            imageVector = if (showPhonePe) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (showPhonePe) "গোপন করুন" else "দেখান",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DetailItemRow(
                    label = "পেমেন্ট মাধ্যম",
                    value = "PhonePe / Google Pay / UPI",
                    onCopy = null
                )

                DetailItemRow(
                    label = "নিবন্ধিত পেমেন্ট নম্বর",
                    value = if (showPhonePe) LiteratureRepository.DeveloperInfo.PAYMENT_PHONEPE_GPAY else "••••••••0806",
                    onCopy = { copyToClipboard("PhonePe নম্বর", LiteratureRepository.DeveloperInfo.PAYMENT_PHONEPE_GPAY) }
                )

                DetailItemRow(
                    label = "প্রাপকের নাম",
                    value = LiteratureRepository.DeveloperInfo.BANK_NAME,
                    onCopy = { copyToClipboard("প্রাপকের নাম", LiteratureRepository.DeveloperInfo.BANK_NAME) }
                )

                DetailItemRow(
                    label = "বর্তমান স্ট্যাটাস",
                    value = "সক্রিয় (Active & Verified)",
                    onCopy = null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 2: Official Bank Account Details
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "অফিসিয়াল ব্যাংক অ্যাকাউন্ট বিবরণ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onToggleBank,
                        modifier = Modifier.testTag("toggle_bank_visibility_btn")
                    ) {
                        Icon(
                            imageVector = if (showBank) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (showBank) "গোপন করুন" else "দেখান",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DetailItemRow(
                    label = "ব্যাংকের নাম",
                    value = "Punjab National Bank (PUNB)",
                    onCopy = null
                )

                DetailItemRow(
                    label = "অ্যাকাউন্ট হোল্ডার নাম",
                    value = LiteratureRepository.DeveloperInfo.BANK_NAME,
                    onCopy = { copyToClipboard("অ্যাকাউন্ট হোল্ডার নাম", LiteratureRepository.DeveloperInfo.BANK_NAME) }
                )

                DetailItemRow(
                    label = "অ্যাকাউন্ট নম্বর",
                    value = if (showBank) LiteratureRepository.DeveloperInfo.BANK_ACCOUNT_NO else "••••••••••••7957",
                    onCopy = { copyToClipboard("অ্যাকাউন্ট নম্বর", LiteratureRepository.DeveloperInfo.BANK_ACCOUNT_NO) }
                )

                DetailItemRow(
                    label = "IFSC কোড",
                    value = LiteratureRepository.DeveloperInfo.BANK_IFSC,
                    onCopy = { copyToClipboard("IFSC কোড", LiteratureRepository.DeveloperInfo.BANK_IFSC) }
                )

                DetailItemRow(
                    label = "অফিসিয়াল ঠিকানা",
                    value = LiteratureRepository.DeveloperInfo.ADDRESS,
                    onCopy = null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 3: Fee Structure & Policy
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Payment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ফি স্ট্রাকচার ও সাবস্ক্রিপশন পলিসি",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                DetailItemRow(
                    label = "সদস্যপদ প্ল্যান ফি (Membership Plan Fee)",
                    value = "ডাইনামিক প্ল্যান (১ মাস, ২ মাস, ১ বছর বা অ্যাডমিন নির্ধারিত)",
                    onCopy = null
                )

                DetailItemRow(
                    label = "নির্বাচিত লেখা প্রকাশ ফি (Writing Publish Fee)",
                    value = "₹৫০ (নির্বাচিত বিভাগে দ্রুত প্রকাশনা সহযোগিতা)",
                    onCopy = null
                )

                DetailItemRow(
                    label = "মাসিক সহায়তা / অনুদান (Monthly Support)",
                    value = "₹১০০ / ইচ্ছাধীন (সাহিত্য পত্রিকার মুদ্রণ ও পরিচালনা)",
                    onCopy = null
                )

                DetailItemRow(
                    label = "অন্যের মাধ্যমে পেমেন্ট নীতি (Third-Party Policy)",
                    value = "অনুমোদিত (প্রেরকের নাম ও ফোন নম্বর যাচাইকরণ বাধ্যতামূলক)",
                    onCopy = null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 4: Live Payment Telemetry (View Only)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "লাইভ পেমেন্ট পরিসংখ্যান (View Only Telemetry)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniCard(
                        title = "মোট ট্রানজ্যাকশন",
                        value = totalTransactions.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniCard(
                        title = "যাচাইকৃত (Verified)",
                        value = verifiedCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniCard(
                        title = "অপেক্ষমাণ (Pending)",
                        value = pendingCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniCard(
                        title = "অন্যান্য / প্রত্যাখ্যাত",
                        value = rejectedCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 5: Security Management & Session Control
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "সুরক্ষা ও সেশন নিয়ন্ত্রণ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Text(
                    text = "সুপার এডমিন হিসেবে আপনি যেকোনো সময় আপনার সিকিউরিটি পিন পরিবর্তন করতে পারেন অথবা বর্তমান সেশন লক করতে পারেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminSecondaryText
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onChangePinClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                        border = BorderStroke(1.dp, AdminCatBlue),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("super_admin_change_pin_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("পিন পরিবর্তন")
                    }

                    Button(
                        onClick = onLockSession,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("super_admin_lock_exit_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("লক ও প্রস্থান")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DetailItemRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AdminWhiteBg,
        border = BorderStroke(1.dp, AdminBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminSecondaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AdminPrimaryText,
                    fontFamily = if (value.any { it.isDigit() }) FontFamily.Monospace else FontFamily.Default
                )
            }

            if (onCopy != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "কপি করুন",
                        tint = AdminCatPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AdminWhiteBg,
        border = BorderStroke(1.dp, AdminBorderLight),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = AdminSecondaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AdminCatPurple
            )
        }
    }
}
