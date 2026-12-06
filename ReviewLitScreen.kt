package com.example.ui.screens.admin

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminCatYellow
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewLitScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val pendingList by viewModel.pendingWritings.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val adaptiveSpec = rememberAdaptiveLayoutSpec()

    var searchQuery by remember { mutableStateOf("") }
    var selectedWritingForAction by remember { mutableStateOf<Writing?>(null) }
    var actionType by remember { mutableStateOf("") } // "reject", "correction"
    var actionReason by remember { mutableStateOf("") }
    var expandedWritingId by remember { mutableStateOf<String?>(null) }

    val filteredList = remember(pendingList, searchQuery) {
        if (searchQuery.isBlank()) {
            pendingList
        } else {
            pendingList.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                        it.authorName.contains(searchQuery, ignoreCase = true) ||
                        it.transactionId.contains(searchQuery, ignoreCase = true) ||
                        it.authorEmail.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    }

    AdminPureWhiteTheme(accentColor = AdminCatGreen) {
        Scaffold(
            containerColor = AdminWhiteBg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("ReviewLit_Screen"),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "পেন্ডিং সাহিত্য ও পেমেন্ট রিভিউ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatGreen
                            )
                            Text(
                                text = "মোট পেন্ডিং: ${pendingList.size} টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("review_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = AdminPrimaryText
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AdminWhiteBg,
                        titleContentColor = AdminPrimaryText,
                        navigationIconContentColor = AdminPrimaryText
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminWhiteBg)
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
                    .fillMaxSize()
            ) {
                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("শিরোনাম, লেখক বা UTR দিয়ে খুঁজুন") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("review_search_input"),
                    singleLine = true
                )

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AdminCatGreen,
                                modifier = Modifier.height(64.dp).width(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "কোনো পেন্ডিং সাহিত্য নেই!" else "সন্ধানের সাথে মেলেনি",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "সব নতুন জমা পর্যালোচিত ও অনুমোদিত হয়েছে।" else "অন্য কীওয়ার্ড দিয়ে আবার চেষ্টা করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdminSecondaryText
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        items(filteredList, key = { it.id }) { writing ->
                            val isExpanded = expandedWritingId == writing.id

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("review_item_${writing.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = adminWhiteCardColors(),
                                elevation = adminWhiteCardElevation(),
                                border = adminWhiteCardBorder(AdminBorderLight)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    // Header: Category & Date
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = true,
                                            onClick = {},
                                            label = { Text(writing.category) }
                                        )
                                        Text(
                                            text = dateFormatter.format(Date(writing.submitDate)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminSecondaryText
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Title
                                    Text(
                                        text = writing.title,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = AdminPrimaryText
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Author Details
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                AdminWhiteBg,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(1.dp, AdminBorderLight, RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "👤 লেখক: ${writing.authorName}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = AdminPrimaryText
                                        )
                                        if (writing.authorEmail.isNotBlank()) {
                                            Text(
                                                text = "📧 ইমেইল: ${writing.authorEmail}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AdminSecondaryText
                                            )
                                        }
                                        if (writing.authorPhone.isNotBlank()) {
                                            Text(
                                                text = "📞 ফোন: ${writing.authorPhone}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AdminSecondaryText
                                            )
                                        }
                                        if (writing.authorLocation.isNotBlank()) {
                                            Text(
                                                text = "📍 স্থান: ${writing.authorLocation}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AdminSecondaryText
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Payment Details Section (Highlighted)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = adminWhiteCardColors(),
                                        elevation = adminWhiteCardElevation(),
                                        border = adminWhiteCardBorder(AdminBorderLight)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Payment,
                                                        contentDescription = null,
                                                        tint = AdminCatGreen
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "পেমেন্ট তথ্য (ফি: ₹${writing.paymentAmount.toInt()})",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = AdminPrimaryText
                                                    )
                                                }
                                                Text(
                                                    text = "পেন্ডিং",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = AdminCatYellow
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Transaction ID / UTR: ${if (writing.transactionId.isNotBlank()) writing.transactionId else "দেওয়া হয়নি"}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = AdminPrimaryText,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (writing.transactionId.isNotBlank()) {
                                                    IconButton(
                                                        onClick = {
                                                            clipboardManager.setText(AnnotatedString(writing.transactionId))
                                                            Toast.makeText(context, "UTR কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                                                        },
                                                        modifier = Modifier.testTag("copy_utr_${writing.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "কপি",
                                                            tint = AdminCatBlue
                                                        )
                                                    }
                                                }
                                            }

                                            if (writing.paymentScreenshotUrl.isNotBlank()) {
                                                Text(
                                                    text = "প্রুফ লিংক / তথ্য: ${writing.paymentScreenshotUrl}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AdminSecondaryText
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // 9:16 Submission Poster Preview & Admin URL Control
                                    var adminBannerUrlInput by remember(writing.id, writing.coverPhotoUrl) {
                                        mutableStateOf(writing.coverPhotoUrl)
                                    }
                                    var showBannerUrlEditor by remember(writing.id) { mutableStateOf(false) }
                                    var bannerValidationStatus by remember(writing.id) { mutableStateOf<String?>(null) }

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = adminWhiteCardColors(),
                                        elevation = adminWhiteCardElevation(),
                                        border = adminWhiteCardBorder(AdminBorderLight)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Card(
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .width(68.dp)
                                                        .height(112.dp)
                                                ) {
                                                    com.example.ui.widgets.DarkLiteratureCoverArt(
                                                        coverUrl = adminBannerUrlInput.trim(),
                                                        title = writing.title,
                                                        category = writing.category,
                                                        authorName = writing.authorName,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "🖼️ সাবমিশন পোস্টার / ব্যানার (৯:১৬)",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = AdminPrimaryText
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = if (writing.coverPhotoUrl.isNotBlank()) {
                                                            "URL: ${writing.coverPhotoUrl}"
                                                        } else {
                                                            "কোনো পোস্টার URL দেওয়া হয়নি (ডিফল্ট কভার প্রদর্শিত)"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = AdminSecondaryText,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedButton(
                                                            onClick = { showBannerUrlEditor = !showBannerUrlEditor },
                                                            border = adminWhiteCardBorder(AdminCatBlue),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                                                            modifier = Modifier.testTag("toggle_banner_edit_${writing.id}")
                                                        ) {
                                                            Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(if (showBannerUrlEditor) "বন্ধ করুন" else "URL এডিট")
                                                        }
                                                        if (writing.coverPhotoUrl.isNotBlank()) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    adminBannerUrlInput = ""
                                                                    viewModel.updateWritingBannerUrlByAdmin(writing.id, "") { ok, msg ->
                                                                        bannerValidationStatus = msg
                                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                                    }
                                                                },
                                                                border = adminWhiteCardBorder(AdminCatRed),
                                                                colors = ButtonDefaults.outlinedButtonColors(
                                                                    contentColor = AdminCatRed
                                                                ),
                                                                modifier = Modifier.testTag("clear_banner_url_${writing.id}")
                                                            ) {
                                                                Text("URL মুছুন")
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (showBannerUrlEditor) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedTextField(
                                                    value = adminBannerUrlInput,
                                                    onValueChange = {
                                                        adminBannerUrlInput = it
                                                        bannerValidationStatus = null
                                                    },
                                                    label = { Text("Direct HTTPS Image URL (ঐচ্ছিক)") },
                                                    placeholder = { Text("https://.../poster.jpg") },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("admin_banner_url_input_${writing.id}"),
                                                    singleLine = true
                                                )
                                                if (!bannerValidationStatus.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = bannerValidationStatus!!,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = AdminCatGreen
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            val syntax = com.example.data.model.ImageUrlValidator.validateSyntax(adminBannerUrlInput, allowEmpty = true)
                                                            if (!syntax.isValid) {
                                                                bannerValidationStatus = syntax.errorMessageBn.ifBlank { "অকার্যকর URL" }
                                                            } else if (syntax.cleanUrl.isEmpty()) {
                                                                bannerValidationStatus = "খালি URL (ডিফল্ট কভার ব্যবহৃত হবে)"
                                                            } else {
                                                                bannerValidationStatus = "যাচাই করা হচ্ছে..."
                                                                viewModel.verifyRemoteImageUrl(syntax.cleanUrl) { res ->
                                                                    bannerValidationStatus = if (res.isValid) {
                                                                        "✅ কার্যকর ইমেজ URL নিশ্চিত হয়েছে"
                                                                    } else {
                                                                        "❌ ${res.errorMessageBn.ifBlank { "ইমেজ লোড করা যায়নি" }}"
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    ) {
                                                        Text("URL যাচাই করুন", color = AdminCatBlue)
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Button(
                                                        onClick = {
                                                            viewModel.updateWritingBannerUrlByAdmin(
                                                                writingId = writing.id,
                                                                newBannerUrl = adminBannerUrlInput.trim()
                                                            ) { ok, msg ->
                                                                bannerValidationStatus = msg
                                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                                if (ok) showBannerUrlEditor = false
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = AdminCatGreen,
                                                            contentColor = Color.White
                                                        ),
                                                        modifier = Modifier.testTag("save_banner_url_${writing.id}")
                                                    ) {
                                                        Text("পোস্টার URL সংরক্ষণ")
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Content preview / full content
                                    Text(
                                        text = writing.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AdminPrimaryText,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    TextButton(
                                        onClick = {
                                            expandedWritingId = if (isExpanded) null else writing.id
                                        },
                                        modifier = Modifier.testTag("toggle_expand_${writing.id}")
                                    ) {
                                        Text(if (isExpanded) "সংক্ষেপ করুন ▴" else "সম্পূর্ণ লেখা পড়ুন ▾", color = AdminCatBlue)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))


                                    // One-Tap Verify Payment & Approve Action
                                    Button(
                                        onClick = {
                                            viewModel.verifyPaymentAndApprove(writing.id)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("verify_and_approve_${writing.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AdminCatGreen,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Verify Payment & Approve (অনুমোদন করুন)",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Secondary Actions: Correction, Reject, Delete
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                selectedWritingForAction = writing
                                                actionType = "correction"
                                                actionReason = ""
                                            },
                                            border = adminWhiteCardBorder(AdminCatBlue),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                                            modifier = Modifier.testTag("request_correction_${writing.id}")
                                        ) {
                                            Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("সংশোধন")
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                selectedWritingForAction = writing
                                                actionType = "reject"
                                                actionReason = ""
                                            },
                                            border = adminWhiteCardBorder(AdminCatRed),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed),
                                            modifier = Modifier.testTag("reject_${writing.id}")
                                        ) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("বাতিল")
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                viewModel.deleteWriting(writing.id)
                                            },
                                            modifier = Modifier.testTag("delete_${writing.id}"),
                                            border = adminWhiteCardBorder(AdminCatRed),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = AdminCatRed
                                            )
                                        ) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Action dialog for Reject or Correction
        if (selectedWritingForAction != null) {
            val writing = selectedWritingForAction!!
            val isReject = actionType == "reject"

            AlertDialog(
                onDismissRequest = { selectedWritingForAction = null },
                containerColor = AdminWhiteBg,
                title = { Text(if (isReject) "লেখা বাতিল করুন" else "সংশোধনের নির্দেশ দিন", color = AdminPrimaryText) },
                text = {
                    Column {
                        Text(
                            text = "'${writing.title}' লেখার জন্য কারণ বা সংশোধনের বার্তা লিখুন:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminSecondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = actionReason,
                            onValueChange = { actionReason = it },
                            label = { Text(if (isReject) "বাতিলের কারণ" else "সংশোধনের বিবরণ") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("action_reason_input"),
                            minLines = 3
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (isReject) {
                                viewModel.rejectWriting(writing.id, actionReason)
                            } else {
                                viewModel.requestCorrection(writing.id, actionReason)
                            }
                            selectedWritingForAction = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isReject) AdminCatRed else AdminCatBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("confirm_action_btn")
                    ) {
                        Text("নিশ্চিত করুন")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedWritingForAction = null }) {
                        Text("ফিরে যান", color = AdminSecondaryText)
                    }
                }
            )
        }
    }
}
