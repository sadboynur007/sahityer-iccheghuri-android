package com.example.ui.screens.submit

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import com.example.data.model.ImageUrlValidator
import com.example.data.model.LiteratureCategories
import com.example.data.model.MembershipPlan
import com.example.data.model.Writing
import com.example.service.ChandoSohayokManager
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.widgets.ChandoSohayokBottomSheet
import com.example.ui.widgets.DarkLiteratureCoverArt
import kotlinx.coroutines.delay

private val MainBgColor = PureWhiteCardBg
private val CardBgColor = PureWhiteCardBg
private val SecondarySurfaceColor = PureWhiteCardBg
private val PrimaryAccentColor = CategoryColor2RoyalPurple
private val SelectedChipFillColor = CategoryColor2RoyalPurple.copy(alpha = 0.12f)
private val TextPrimaryColor = PureBlackCardText
private val TextSecondaryColor = CategoryColor1Black
private val MutedHintColor = CategoryColor1Black
private val WarningRedColor = CategoryColor8CrimsonRed
private val GoldHighlightColor = CategoryColor5EmeraldGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubmitWritingScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToPayment: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val currentUser by viewModel.currentUser.collectAsState()
    val hasClaimedFreeTrial by viewModel.hasClaimedFreeTrial.collectAsState()
    val trialEligibilityState by viewModel.trialEligibilityState.collectAsState()
    val isAdmin = currentUser?.isAdminUser() == true
    val isLifetime = currentUser?.isLifetimeAccess() == true
    val isMemberActive = isAdmin || isLifetime || currentUser?.isMembershipActive() == true
    val isFreeTrialUsed = hasClaimedFreeTrial ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.PENDING ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.CLAIMED ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED ||
        trialEligibilityState == com.example.data.model.TrialEligibilityState.MANUAL_REVIEW

    val availablePlans by viewModel.availableMembershipPlans.collectAsState()
    val systemEnabled by viewModel.membershipPlansSystemEnabled.collectAsState()

    val activePlans = remember(availablePlans, systemEnabled) {
        if (!systemEnabled) {
            emptyList()
        } else {
            val filtered = availablePlans
                .filter { it.isActive && it.isAvailable }
                .sortedBy { it.displayOrder }
            filtered
        }
    }

    var selectedPlan by remember {
        mutableStateOf<MembershipPlan?>(
            activePlans.firstOrNull { !isFreeTrialUsed || !it.isFree }
                ?: activePlans.firstOrNull()
                ?: MembershipPlan.getDefaultPlans().firstOrNull { !isFreeTrialUsed || !it.isFree }
        )
    }

    // Automatically select the first eligible plan if the currently selected plan becomes inactive, unavailable, or locked
    LaunchedEffect(activePlans, isFreeTrialUsed, isMemberActive) {
        if (activePlans.isEmpty()) {
            selectedPlan = null
        } else {
            val currentId = selectedPlan?.id
            val updatedMatch = activePlans.find { it.id == currentId && (!isFreeTrialUsed || isMemberActive || !it.isFree) }
            selectedPlan = updatedMatch
                ?: activePlans.firstOrNull { !isFreeTrialUsed || isMemberActive || !it.isFree }
                ?: activePlans.first()
        }
    }

    var authorName by remember(currentUser?.id) { mutableStateOf(currentUser?.name ?: "") }
    var authorEmail by remember(currentUser?.id) { mutableStateOf(currentUser?.email ?: "") }
    var authorPhone by remember(currentUser?.id) { mutableStateOf(currentUser?.phone ?: "") }
    var authorLocation by remember(currentUser?.id) { mutableStateOf(currentUser?.location ?: "") }
    var authorBio by remember(currentUser?.id) { mutableStateOf(currentUser?.bio ?: "") }

    val pendingPromptTitle by viewModel.pendingMagicBoxPromptTitle.collectAsState()
    val pendingPromptCategory by viewModel.pendingMagicBoxPromptCategory.collectAsState()
    val pendingPromptStarter by viewModel.pendingMagicBoxPromptStarter.collectAsState()

    val chandoManager = remember(context) { ChandoSohayokManager(context) }
    val savedDraft = remember(chandoManager) { chandoManager.loadEditorDraft() }

    var writingTitle by remember { mutableStateOf(savedDraft.title) }
    var selectedCategory by remember { mutableStateOf(savedDraft.category.ifBlank { "কবিতা" }) }
    var isCategoryExpanded by remember { mutableStateOf(false) }
    var writingContentField by remember {
        mutableStateOf(
            TextFieldValue(
                text = savedDraft.content,
                selection = TextRange(savedDraft.content.length)
            )
        )
    }
    val writingContent = writingContentField.text
    var activePromptHint by remember { mutableStateOf("") }
    var isChandoSheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(writingTitle, selectedCategory, writingContentField.text) {
        chandoManager.saveEditorDraft(
            title = writingTitle,
            category = selectedCategory,
            content = writingContentField.text
        )
    }

    LaunchedEffect(pendingPromptTitle, pendingPromptCategory, pendingPromptStarter) {
        if (pendingPromptTitle.isNotBlank() || pendingPromptStarter.isNotBlank()) {
            if (writingTitle.isBlank() && pendingPromptTitle.isNotBlank()) {
                writingTitle = pendingPromptTitle
            }
            if (pendingPromptCategory.isNotBlank()) {
                selectedCategory = pendingPromptCategory
            }
            if (pendingPromptStarter.isNotBlank()) {
                activePromptHint = pendingPromptStarter
            }
            viewModel.consumeMagicBoxWritingPrompt()
        }
    }

    // Payment fields for paid plans
    var transactionIdInput by remember { mutableStateOf("") }
    var paymentScreenshotInput by remember { mutableStateOf("") }
    var bannerImageUrlInput by remember { mutableStateOf("") }
    var isVerifyingBannerUrl by remember { mutableStateOf(false) }
    var remoteBannerValidation by remember { mutableStateOf<ImageUrlValidator.ValidationResult?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val activeCategoriesConfig by viewModel.activeCategoriesConfig.collectAsState()
    val categories = remember(activeCategoriesConfig) {
        LiteratureCategories.getActiveCategoryNamesForSubmission(activeCategoriesConfig)
    }

    val bannerSyntaxValidation = remember(bannerImageUrlInput) {
        ImageUrlValidator.validateSyntax(bannerImageUrlInput, allowEmpty = true)
    }

    LaunchedEffect(bannerImageUrlInput) {
        val clean = bannerImageUrlInput.trim()
        if (clean.isEmpty()) {
            remoteBannerValidation = null
            isVerifyingBannerUrl = false
            return@LaunchedEffect
        }
        val syntax = ImageUrlValidator.validateSyntax(clean, allowEmpty = false)
        if (!syntax.isValid) {
            remoteBannerValidation = syntax
            isVerifyingBannerUrl = false
            return@LaunchedEffect
        }
        isVerifyingBannerUrl = true
        delay(550L)
        val result = ImageUrlValidator.verifyRemoteImageUrl(clean)
        remoteBannerValidation = result
        isVerifyingBannerUrl = false
    }

    val textFieldColors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
        focusedAccentColor = PrimaryAccentColor,
        containerColor = CardBgColor
    )

    Scaffold(
        containerColor = MainBgColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "✍ নতুন সাহিত্য জমা দিন",
                        color = TextPrimaryColor,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("submit_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = TextPrimaryColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MainBgColor
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MainBgColor)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Top Notice Card ("লেখক সদস্যপদ ও নিবন্ধন")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SecondarySurfaceColor
                ),
                border = BorderStroke(1.dp, PrimaryAccentColor.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "লেখক সদস্যপদ ও নিবন্ধন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryColor,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onNavigateToPayment,
                            border = BorderStroke(1.dp, PrimaryAccentColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryAccentColor),
                            modifier = Modifier.testTag("pay_fee_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payment,
                                contentDescription = null,
                                tint = PrimaryAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পেমেন্ট পেজ", color = TextPrimaryColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isMemberActive) {
                        Text(
                            text = when {
                                isAdmin -> "👑 আপনার অ্যাডমিন আজীবন সদস্যপদ (Lifetime Access) সক্রিয় রয়েছে! কোনো প্ল্যান বা পেমেন্ট ছাড়াই সরাসরি সাহিত্য জমা ও প্রকাশ করতে পারবেন।"
                                isLifetime -> "🎉 আপনার আজীবন লেখক নিবন্ধন সক্রিয় রয়েছে! আপনি সরাসরি সাহিত্য জমা দিতে পারবেন।"
                                else -> "🎉 আপনার সক্রিয় প্ল্যান: ${currentUser?.effectiveDisplayPlanName() ?: "অনুমোদিত সদস্যপদ"}। আপনি সরাসরি সাহিত্য প্রকাশের জন্য জমা দিতে পারবেন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldHighlightColor
                        )
                    } else {
                        Text(
                            text = "লেখা জমা দিতে সদস্যপদ প্ল্যান বা নিবন্ধন সম্পন্ন করতে হবে। পেমেন্ট পেজ থেকে আপনার পছন্দের প্ল্যান নির্বাচন করে জমা দিন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 1 — লেখকের পরিচিতি
            Text(
                text = "১. লেখকের পরিচিতি",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = PrimaryAccentColor
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = authorName,
                onValueChange = { authorName = it },
                label = { Text("লেখকের নাম *") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_name_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = authorPhone,
                onValueChange = { authorPhone = it },
                label = { Text("ফোন নম্বর *") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_phone_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = authorEmail,
                onValueChange = { authorEmail = it },
                label = { Text("ইমেইল ঠিকানা *") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_email_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = authorLocation,
                onValueChange = { authorLocation = it },
                label = { Text("ঠিকানা / স্থান") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_location_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = authorBio,
                onValueChange = { authorBio = it },
                label = { Text("লেখকের সংক্ষিপ্ত পরিচিতি") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_bio_input"),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Section 2 — লেখার তথ্য
            Text(
                text = "২. লেখার তথ্য",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = PrimaryAccentColor
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (activePromptHint.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("magic_box_prompt_hint_card"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, PrimaryAccentColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "🪁 ইচ্ছেঘুড়ির জাদুর বাক্স — আজকের লেখার চ্যালেঞ্জ",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryAccentColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activePromptHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimaryColor
                        )
                    }
                }
            }

            OutlinedTextField(
                value = writingTitle,
                onValueChange = { writingTitle = it },
                label = { Text("লেখার শিরোনাম *") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("writing_title_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Dropdown Box
            ExposedDropdownMenuBox(
                expanded = isCategoryExpanded,
                onExpandedChange = { isCategoryExpanded = !isCategoryExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("বিভাগ নির্বাচন করুন *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCategoryExpanded) },
                    colors = textFieldColors,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("category_dropdown")
                )

                ExposedDropdownMenu(
                    expanded = isCategoryExpanded,
                    onDismissRequest = { isCategoryExpanded = false },
                    modifier = Modifier.background(CardBgColor)
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat, color = TextPrimaryColor) },
                            onClick = {
                                selectedCategory = cat
                                isCategoryExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Optional 9:16 Poster / Banner Image URL Input & Live Preview
            OutlinedTextField(
                value = bannerImageUrlInput,
                onValueChange = { bannerImageUrlInput = it },
                label = { Text("ব্যানার / পোস্টার ইমেজ URL (ঐচ্ছিক - ৯:১৬ পোর্ট্রেট)") },
                placeholder = { Text("https://.../poster.jpg বা .png / .webp লিংক") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("writing_banner_url_input"),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "💡 টিপস: হোম ও ক্যাটাগরি পেজে আকর্ষণীয় কভার দেখাতে সরাসরি HTTPS ছবির লিংক (Direct Image URL - ৯:১৬ অনুপাত) দিন। খালি রাখলে ডিফল্ট সাহিত্য কভার প্রদর্শিত হবে।",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryColor.copy(alpha = 0.85f)
            )

            if (bannerImageUrlInput.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val activeValidation = remoteBannerValidation ?: bannerSyntaxValidation
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("writing_banner_preview_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SecondarySurfaceColor),
                    border = BorderStroke(
                        1.dp,
                        if (!activeValidation.isValid && !isVerifyingBannerUrl) WarningRedColor else PrimaryAccentColor.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            DarkLiteratureCoverArt(
                                title = writingTitle.ifBlank { "লেখার শিরোনাম" },
                                authorName = authorName.ifBlank { "লেখকের নাম" },
                                category = selectedCategory,
                                coverUrl = if (bannerSyntaxValidation.isValid) bannerSyntaxValidation.cleanUrl else "",
                                modifier = Modifier.fillMaxSize(),
                                compactText = true
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "৯:১৬ পোস্টার প্রিভিউ",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            when {
                                isVerifyingBannerUrl -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = PrimaryAccentColor,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ছবির লিংক ও ফরম্যাট যাচাই করা হচ্ছে...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PrimaryAccentColor
                                        )
                                    }
                                }
                                !activeValidation.isValid -> {
                                    Text(
                                        text = "⚠️ ${activeValidation.errorMessageBn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarningRedColor
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "✅ বৈধ HTTPS ইমেজ লিংক যাচাই সম্পন্ন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldHighlightColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // “ছন্দ-সহায়ক” টুলবার ও বাটন
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "কবিতা ও সাহিত্যের শব্দভাণ্ডার:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimaryColor
                )
                OutlinedButton(
                    onClick = { isChandoSheetOpen = true },
                    border = BorderStroke(1.dp, GoldHighlightColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureWhiteCardBg,
                        contentColor = GoldHighlightColor
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("open_chando_sohayok_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "ছন্দ-সহায়ক খুলুন",
                        tint = GoldHighlightColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ছন্দ-সহায়ক",
                        color = GoldHighlightColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = writingContentField,
                onValueChange = { writingContentField = it },
                label = { Text("সম্পূর্ণ সাহিত্য রচনা করুন / পেস্ট করুন *") },
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .testTag("writing_content_input"),
                maxLines = 15
            )

            // Section 3 — সদস্যপদ প্ল্যান ও পেমেন্ট
            if (!isMemberActive) {
                Spacer(modifier = Modifier.height(22.dp))

                val currentPlan = selectedPlan
                val isFreePlan = currentPlan != null && currentPlan.price <= 0.0

                val section3Title = when {
                    currentPlan == null -> "৩. সদস্যপদ প্ল্যান ও পেমেন্ট"
                    isFreePlan -> "৩. সদস্যপদ প্ল্যান ও পেমেন্ট (বিনামূল্যে)"
                    else -> "৩. সদস্যপদ প্ল্যান ও পেমেন্ট (ফি: ₹${currentPlan.price.toInt()})"
                }

                Text(
                    text = section3Title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryAccentColor,
                    modifier = Modifier.testTag("section_3_dynamic_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (!systemEnabled || activePlans.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("no_active_plans_card"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBgColor),
                        border = BorderStroke(1.dp, WarningRedColor.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "বর্তমানে কোনো সদস্যপদ প্ল্যান সক্রিয় নেই। অনুগ্রহ করে অ্যাডমিনের সাথে যোগাযোগ করুন।",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = WarningRedColor
                            )
                        }
                    }
                } else {
                    Text(
                        text = "প্ল্যান পরিবর্তন করুন:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryColor
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Responsive Wrap / FlowRow for Plan Chips
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("membership_plan_chips_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activePlans.forEach { plan ->
                            val isChipLocked = !isMemberActive && plan.isFree && isFreeTrialUsed
                            val isSelected = currentPlan?.id == plan.id && !isChipLocked
                            val chipText = if (isChipLocked) {
                                "${plan.name} (ইতিমধ্যে ব্যবহৃত)"
                            } else {
                                "${plan.name} (₹${plan.price.toInt()})"
                            }
                            FilterChip(
                                selected = isSelected,
                                enabled = !isChipLocked,
                                onClick = {
                                    if (!isChipLocked) {
                                        selectedPlan = plan
                                        if (plan.price <= 0.0) {
                                            transactionIdInput = ""
                                            paymentScreenshotInput = ""
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = chipText,
                                        color = when {
                                            isChipLocked -> MutedHintColor.copy(alpha = 0.5f)
                                            isSelected -> PrimaryAccentColor
                                            else -> TextPrimaryColor
                                        },
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PrimaryAccentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CardBgColor,
                                    selectedContainerColor = SelectedChipFillColor
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = !isChipLocked,
                                    selected = isSelected,
                                    borderColor = MutedHintColor.copy(alpha = 0.4f),
                                    selectedBorderColor = PrimaryAccentColor,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp
                                ),
                                modifier = Modifier.testTag("plan_chip_${plan.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isFreePlan && currentPlan != null) {
                        // Case A — Free Plan (price == 0)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("free_plan_info_card"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = PureWhiteCardBg
                            ),
                            border = BorderStroke(1.dp, PrimaryAccentColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "🎉 ${currentPlan.name} নির্বাচিত হয়েছে (বিনামূল্যে)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryAccentColor
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "এই প্ল্যানে কোনো পেমেন্ট লাগবে না। আপনার লেখা এবং ফ্রি সদস্যপদ অ্যাডমিন যাচাইয়ের জন্য জমা হবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimaryColor
                                )
                            }
                        }
                    } else if (currentPlan != null) {
                        // Case B — Paid Plan (price > 0)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paid_plan_upi_card"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = SecondarySurfaceColor
                            ),
                            border = BorderStroke(1.dp, PrimaryAccentColor.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "অফিসিয়াল UPI পেমেন্ট ডিটেইলস (প্ল্যান: ${currentPlan.name}):",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryAccentColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                // UPI ID Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "PhonePe / Google Pay / Paytm UPI:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondaryColor
                                        )
                                        Text(
                                            text = "08609374806",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = GoldHighlightColor
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString("08609374806"))
                                            Toast.makeText(context, "UPI নম্বর কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("copy_upi_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "UPI কপি করুন",
                                            tint = PrimaryAccentColor
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Bank Details Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bank: Punjab National Bank",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryColor
                                        )
                                        Text(
                                            text = "A/C: 1811201700107957 | IFSC: PUNB0181120",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimaryColor
                                        )
                                        Text(
                                            text = "নাম: Kutub Minar Mandal (B. H. Mondal)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryColor
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString("1811201700107957"))
                                            Toast.makeText(context, "Account নম্বর কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("copy_bank_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "ব্যাংক অ্যাকাউন্ট কপি করুন",
                                            tint = PrimaryAccentColor
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "💡 যেকোনো UPI অ্যাপে ₹${currentPlan.price.toInt()} পাঠিয়ে পেমেন্টের ১২ সংখ্যার Transaction ID / UTR নম্বর সংগ্রহ করুন এবং নিচে সঠিকভাবে দিন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = transactionIdInput,
                            onValueChange = { transactionIdInput = it },
                            label = { Text("Transaction ID / UTR নম্বর * (বাধ্যতামূলক)") },
                            placeholder = { Text("উদাঃ 4256XXXXXXXX বা UTR নম্বর") },
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_utr_input"),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = paymentScreenshotInput,
                            onValueChange = { paymentScreenshotInput = it },
                            label = { Text("পেমেন্ট স্ক্রিনশট লিংক / ড্রাইভ ইউআরএল (ঐচ্ছিক)") },
                            placeholder = { Text("https://drive.google.com/...") },
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_screenshot_input"),
                            singleLine = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            val currentPlan = selectedPlan
            val isFreeSelected = !isMemberActive && currentPlan != null && currentPlan.price <= 0.0
            val hasValidPlan = isMemberActive || (systemEnabled && currentPlan != null && activePlans.isNotEmpty())

            val isUtrValid = isMemberActive || isFreeSelected || MembershipPlan.isValidUtr(transactionIdInput)
            val isScreenshotValid = MembershipPlan.isValidOptionalHttpsUrl(paymentScreenshotInput)
            val isBannerUrlAcceptable = bannerImageUrlInput.isBlank() ||
                (bannerSyntaxValidation.isValid && (remoteBannerValidation?.isValid != false))

            if (selectedCategory.isBlank()) {
                Text(
                    text = "⚠️ অনুগ্রহ করে বিভাগ নির্বাচন করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningRedColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (!isMemberActive && !isFreeSelected && currentPlan != null && transactionIdInput.isBlank()) {
                Text(
                    text = "⚠️ লেখা প্রকাশের জন্য ₹${currentPlan.price.toInt()} পেমেন্ট সম্পন্ন করে Transaction ID / UTR দেওয়া বাধ্যতামূলক।",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningRedColor,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .testTag("paid_plan_warning_text")
                )
            } else if (!isMemberActive && !isFreeSelected && currentPlan != null && !isUtrValid) {
                Text(
                    text = "⚠️ সঠিক Transaction ID / UTR নম্বর দিন (১০ থেকে ২২ অক্ষরের আলফানিউমেরিক নম্বর)।",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningRedColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (!isScreenshotValid) {
                Text(
                    text = "⚠️ পেমেন্ট স্ক্রিনশট লিংক দিলে তা অবশ্যই বৈধ https:// লিংক হতে হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningRedColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            val isSubmitEnabled = hasValidPlan &&
                    authorName.trim().length >= 2 &&
                    writingTitle.trim().length >= 2 &&
                    selectedCategory.isNotBlank() &&
                    writingContent.trim().isNotBlank() &&
                    isUtrValid &&
                    isScreenshotValid &&
                    isBannerUrlAcceptable &&
                    !isVerifyingBannerUrl &&
                    !isSubmitting

            Button(
                onClick = {
                    val trimmedName = authorName.trim()
                    val trimmedPhone = authorPhone.trim()
                    val trimmedEmail = authorEmail.trim()
                    val trimmedTitle = writingTitle.trim()
                    val trimmedContent = writingContent.trim()
                    val cleanDigits = trimmedPhone.filter { it.isDigit() }

                    if (trimmedName.length < 2) {
                        Toast.makeText(context, "লেখকের নাম অন্তত ২ অক্ষরের হতে হবে।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanDigits.length !in 10..15) {
                        Toast.makeText(context, "সঠিক ফোন নম্বর দিন (১০–১৫ ডিজিট)।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (trimmedEmail.isBlank() || !trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                        Toast.makeText(context, "সঠিক ইমেইল ঠিকানা দিন।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (trimmedTitle.length < 2) {
                        Toast.makeText(context, "লেখার শিরোনাম অন্তত ২ অক্ষরের হতে হবে।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (selectedCategory.isBlank()) {
                        Toast.makeText(context, "অনুগ্রহ করে বিভাগ নির্বাচন করুন।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (trimmedContent.length < 20) {
                        Toast.makeText(context, "সম্পূর্ণ সাহিত্য রচনা কমপক্ষে ২০ অক্ষরের হতে হবে।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!isBannerUrlAcceptable) {
                        val errMsg = remoteBannerValidation?.errorMessageBn?.ifBlank { bannerSyntaxValidation.errorMessageBn }
                            ?: "সঠিক HTTPS ইমেজ লিংক দিন অথবা ঘরটি খালি রাখুন।"
                        Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!isMemberActive && currentPlan == null) {
                        Toast.makeText(context, "অনুগ্রহ করে একটি সক্রিয় সদস্যপদ প্ল্যান নির্বাচন করুন।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!isMemberActive && !isFreeSelected && !MembershipPlan.isValidUtr(transactionIdInput)) {
                        Toast.makeText(context, "বৈধ Transaction ID / UTR নম্বর দিন (১০–২২ অক্ষর)।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!MembershipPlan.isValidOptionalHttpsUrl(paymentScreenshotInput)) {
                        Toast.makeText(context, "স্ক্রিনশট লিংক অবশ্যই বৈধ https:// URL হতে হবে।", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSubmitting = true
                    val chosenPlan = currentPlan ?: MembershipPlan.getDefaultPlans().first()

                    viewModel.submitWriting(
                        title = trimmedTitle,
                        category = selectedCategory,
                        content = trimmedContent,
                        authorName = trimmedName,
                        authorEmail = trimmedEmail,
                        authorPhone = trimmedPhone,
                        authorLocation = authorLocation.trim(),
                        authorBio = authorBio.trim(),
                        authorPhotoUrl = currentUser?.photoUrl ?: "",
                        coverPhotoUrl = bannerSyntaxValidation.cleanUrl,
                        transactionId = if (isMemberActive || isFreeSelected) "" else transactionIdInput.trim(),
                        paymentScreenshotUrl = if (isMemberActive || isFreeSelected) "" else paymentScreenshotInput.trim(),
                        paymentAmount = if (isMemberActive || isFreeSelected) 0.0 else chosenPlan.price,
                        planId = when {
                            isAdmin -> "admin_lifetime"
                            isLifetime -> "lifetime"
                            isMemberActive -> currentUser?.activePlanId?.ifBlank { "active_member" } ?: "active_member"
                            else -> chosenPlan.id
                        },
                        planTitle = when {
                            isAdmin -> "অ্যাডমিন আজীবন অ্যাক্সেস"
                            isLifetime -> "আজীবন সদস্যপদ"
                            isMemberActive -> currentUser?.effectiveDisplayPlanName() ?: "অনুমোদিত সদস্যপদ"
                            else -> chosenPlan.name
                        },
                        planPrice = if (isMemberActive) 0.0 else chosenPlan.price,
                        planDurationMonths = if (isMemberActive) 0 else chosenPlan.durationMonths,
                        planDurationDays = if (isMemberActive) 0 else chosenPlan.durationDays,
                        onSuccess = {
                            isSubmitting = false
                            chandoManager.clearEditorDraft()
                            onBack()
                        },
                        onComplete = {
                            isSubmitting = false
                        }
                    )
                },
                enabled = isSubmitEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryAccentColor,
                    contentColor = Color.White,
                    disabledContainerColor = SecondarySurfaceColor,
                    disabledContentColor = MutedHintColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_form_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = TextPrimaryColor,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("জমা হচ্ছে...", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = "সাহিত্য জমা দিন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        if (isChandoSheetOpen) {
            ChandoSohayokBottomSheet(
                manager = chandoManager,
                initialQuery = "",
                isDarkTheme = true,
                onDismiss = { isChandoSheetOpen = false },
                onInsertWordToEditor = { selectedWord ->
                    val (updatedText, newCursor) = chandoManager.insertWordAtCursor(
                        currentText = writingContentField.text,
                        selectionStart = writingContentField.selection.start,
                        selectionEnd = writingContentField.selection.end,
                        wordToInsert = selectedWord
                    )
                    writingContentField = TextFieldValue(
                        text = updatedText,
                        selection = TextRange(newCursor)
                    )
                }
            )
        }
    }
}
