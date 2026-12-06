package com.example.ui.screens.sharestudio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PosterColorPreset
import com.example.data.model.PosterDesignState
import com.example.data.model.PosterTemplateType
import com.example.data.model.PosterTextAlignment
import com.example.data.model.ShareStudioLinkConfig
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareStudioScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val savedWritings by viewModel.savedWritings.collectAsState(initial = emptyList())
    val myPublishedWritings by viewModel.myPublishedWritings.collectAsState()
    val linkConfig by viewModel.shareStudioLinkConfig.collectAsState()
    val preselectedWriting by viewModel.pendingShareStudioWriting.collectAsState()

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        viewModel.refreshShareStudioLinkConfig(force = false)
    }

    val defaultAuthorName = remember(currentUser) {
        currentUser?.penName?.takeIf { it.isNotBlank() }
            ?: currentUser?.name?.takeIf { it.isNotBlank() }
            ?: "সাহিত্যপ্রেমী লেখক"
    }

    var designState by remember {
        mutableStateOf(
            PosterDesignState(
                template = PosterTemplateType.POETRY,
                title = "আকাশের ঠিকানায় ইচ্ছেঘুড়ি",
                bodyText = "মেঘের ভেলায় ভাসিয়ে দিলাম মনের রঙিন ঘুড়ি,\nশব্দের ডানায় ছন্দে-গানে স্বপ্নলোকে উড়ি।\nকলমের প্রতিটি আঁচড়ে জাগুক প্রাণের গান,\nবাংলা সাহিত্যের আলোর পথে থাকুক চিরটান।",
                authorName = defaultAuthorName,
                categoryLabel = "কবিতা",
                isLockedOriginalAuthor = false
            )
        )
    }

    // If user navigated from ReaderScreen or another writing, load a non-destructive copy
    LaunchedEffect(preselectedWriting) {
        val w = preselectedWriting
        if (w != null) {
            val isOwnWriting = currentUser != null && (
                (w.authorId.isNotBlank() && w.authorId == currentUser?.id) ||
                    (w.authorEmail.isNotBlank() && w.authorEmail.equals(currentUser?.email, ignoreCase = true))
                )
            val matchedTemplate = when {
                w.category.contains("ছড়া") -> PosterTemplateType.RHYME
                w.category.contains("গল্প") || w.category.contains("উপন্যাস") || w.category.contains("প্রবন্ধ") -> PosterTemplateType.SHORT_STORY
                w.category.contains("উক্তি") || w.category.contains("বাণী") -> PosterTemplateType.INSPIRATIONAL_QUOTE
                w.category.contains("প্রেম") || w.category.contains("রোমান্টিক") -> PosterTemplateType.ROMANTIC_LITERATURE
                w.category.contains("প্রকৃতি") || w.category.contains("ভ্রমণ") -> PosterTemplateType.NATURE_AND_IMAGINATION
                else -> PosterTemplateType.POETRY
            }
            designState = designState.copy(
                template = matchedTemplate,
                title = w.title,
                bodyText = w.content,
                authorName = w.authorName.ifBlank { defaultAuthorName },
                categoryLabel = w.category.ifBlank { matchedTemplate.categoryHint },
                sourceWritingId = w.id,
                isLockedOriginalAuthor = !isOwnWriting
            )
            viewModel.consumeShareStudioWriting()
        }
    }

    var showSelectWritingDialog by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }
    var isSharingImage by remember { mutableStateOf(false) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    // Render live high-resolution poster preview deterministically
    val renderResult = remember(designState) {
        viewModel.renderShareStudioPoster(context, designState)
    }

    if (showSelectWritingDialog) {
        SelectExistingWritingDialog(
            myWritings = myPublishedWritings,
            savedWritings = savedWritings,
            publishedWritings = approvedWritings,
            currentUserId = currentUser?.id ?: "",
            currentUserEmail = currentUser?.email ?: "",
            onSelectWriting = { w, isOwn ->
                val matchedTemplate = when {
                    w.category.contains("ছড়া") -> PosterTemplateType.RHYME
                    w.category.contains("গল্প") || w.category.contains("উপন্যাস") || w.category.contains("প্রবন্ধ") -> PosterTemplateType.SHORT_STORY
                    w.category.contains("উক্তি") || w.category.contains("বাণী") -> PosterTemplateType.INSPIRATIONAL_QUOTE
                    w.category.contains("প্রেম") || w.category.contains("রোমান্টিক") -> PosterTemplateType.ROMANTIC_LITERATURE
                    w.category.contains("প্রকৃতি") || w.category.contains("ভ্রমণ") -> PosterTemplateType.NATURE_AND_IMAGINATION
                    else -> PosterTemplateType.POETRY
                }
                designState = designState.copy(
                    template = matchedTemplate,
                    title = w.title,
                    bodyText = w.content,
                    authorName = w.authorName.ifBlank { defaultAuthorName },
                    categoryLabel = w.category.ifBlank { matchedTemplate.categoryHint },
                    sourceWritingId = w.id,
                    isLockedOriginalAuthor = !isOwn
                )
                statusBannerText = "লেখাটি পোস্টার এডিটরে লোড হয়েছে। (মূল লেখা অপরিবর্তিত থাকবে)"
                showSelectWritingDialog = false
            },
            onDismiss = { showSelectWritingDialog = false }
        )
    }

    Scaffold(
        containerColor = PureWhiteCardBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "🎨 ${ShareStudioLinkConfig.STUDIO_TITLE_BN}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                            ),
                            color = PureBlackCardText
                        )
                        Text(
                            text = ShareStudioLinkConfig.STUDIO_SUBTITLE_BN,
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor1Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("share_studio_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = PureBlackCardText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PureWhiteCardBg
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(PureWhiteCardBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Source Mode Bar: Write New vs Pick Existing Writing
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "১. লেখার উৎস নির্বাচন করুন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor2RoyalPurple
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                designState = designState.copy(
                                    title = "",
                                    bodyText = "",
                                    authorName = defaultAuthorName,
                                    sourceWritingId = null,
                                    isLockedOriginalAuthor = false
                                )
                                statusBannerText = "নতুন কাস্টম পোস্টার মোড চালু হয়েছে।"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_studio_new_custom_btn"),
                            border = BorderStroke(1.dp, CategoryColor2RoyalPurple)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = CategoryColor2RoyalPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন লেখা", color = CategoryColor2RoyalPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { showSelectWritingDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_studio_pick_existing_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CategoryColor8CrimsonRed)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryBooks,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("বিদ্যমান লেখা বাছুন", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6 Distinct Templates Selector
            Text(
                text = "২. সাহিত্যিক পোস্টার টেমপ্লেট (৬টি স্বতন্ত্র ডিজাইন)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor2RoyalPurple
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.testTag("share_studio_template_row")
            ) {
                items(PosterTemplateType.entries) { tmpl ->
                    val isSelected = designState.template == tmpl
                    Card(
                        modifier = Modifier
                            .width(215.dp)
                            .clickable {
                                designState = designState.copy(
                                    template = tmpl,
                                    categoryLabel = if (designState.sourceWritingId == null) tmpl.categoryHint else designState.categoryLabel
                                )
                            }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("template_card_${tmpl.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(tmpl.defaultCardFillHex)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = tmpl.badgeEmoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tmpl.titleBn,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(tmpl.defaultAccentHex),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tmpl.subtitleBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(tmpl.defaultTextHex).copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Poster Preview Card
            Text(
                text = "৩. লাইভ পোস্টার প্রিভিউ (সংরক্ষিত ছবির হুবহু রূপ)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor2RoyalPurple
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .border(1.5.dp, CategoryColor2RoyalPurple.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .testTag("share_studio_live_preview"),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Image(
                    bitmap = renderResult.bitmap.asImageBitmap(),
                    contentDescription = "সাহিত্যিক পোস্টার প্রিভিউ",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Truncation / Long Text Warning Banner (Phase 7)
            if (renderResult.isTruncated && renderResult.warningMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_studio_truncation_warning"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor8CrimsonRed.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = CategoryColor8CrimsonRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = renderResult.warningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureBlackCardText
                        )
                    }
                }
            }

            // Status notification banner
            if (!statusBannerText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CategoryColor5EmeraldGreen.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = CategoryColor5EmeraldGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusBannerText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureBlackCardText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Export & Share Actions (Phases 9 & 10)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Save to Gallery Button
                        Button(
                            onClick = {
                                if (designState.bodyText.isBlank()) {
                                    Toast.makeText(context, "পোস্টার তৈরির আগে অনুগ্রহ করে লেখার মূল অংশ দিন।", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isSavingImage = true
                                viewModel.saveShareStudioPoster(
                                    context = context,
                                    bitmap = renderResult.bitmap,
                                    title = designState.title.ifBlank { designState.template.categoryHint }
                                ) { success, msg ->
                                    isSavingImage = false
                                    statusBannerText = msg
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            },
                            enabled = !isSavingImage,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("save_poster_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CategoryColor9DeepTeal),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSavingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ছবি সেভ করুন", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        // Native Share Button
                        Button(
                            onClick = {
                                if (designState.bodyText.isBlank()) {
                                    Toast.makeText(context, "শেয়ার করার আগে অনুগ্রহ করে লেখার মূল অংশ দিন।", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isSharingImage = true
                                viewModel.shareShareStudioPoster(
                                    context = context,
                                    bitmap = renderResult.bitmap,
                                    authorName = designState.authorName
                                ) { _, msg ->
                                    isSharingImage = false
                                    statusBannerText = msg
                                }
                            },
                            enabled = !isSharingImage,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_poster_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CategoryColor8CrimsonRed),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("শেয়ার করুন", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Dedicated Copy Caption + Play Store Link Button (Fallback for apps that ignore EXTRA_TEXT with images)
                    OutlinedButton(
                        onClick = {
                            val activeLink = linkConfig.resolvedShareLink()
                            val caption = ShareStudioLinkConfig.buildShareCaption(designState.authorName, activeLink)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("সাহিত্যের ইচ্ছেঘুড়ি ক্যাপশন", caption))
                            statusBannerText = "ক্যাপশন ও বর্তমান প্লে স্টোর লিঙ্ক কপি করা হয়েছে! যেকোনো অ্যাপে পেস্ট করতে পারেন।"
                            Toast.makeText(context, "ক্যাপশন ও অ্যাপ লিঙ্ক কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_share_caption_btn"),
                        border = BorderStroke(1.dp, CategoryColor2RoyalPurple),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ক্যাপশন ও প্লে স্টোর লিঙ্ক আলাদা কপি করুন",
                            color = CategoryColor2RoyalPurple,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Poster Content & Typography Editor (Phase 6)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "৪. পোস্টার এডিটর ও কাস্টমাইজেশন",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                        TextButton(
                            onClick = {
                                val sample = getSampleForTemplate(designState.template)
                                designState = designState.copy(
                                    title = sample.first,
                                    bodyText = sample.second,
                                    categoryLabel = designState.template.categoryHint,
                                    sourceWritingId = null,
                                    isLockedOriginalAuthor = false
                                )
                            },
                            modifier = Modifier.testTag("load_sample_text_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = CategoryColor2RoyalPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নমুনা লেখা", color = CategoryColor2RoyalPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = designState.title,
                        onValueChange = { designState = designState.copy(title = it) },
                        label = { Text("শিরোনাম (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poster_title_input"),
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                            focusedAccentColor = CategoryColor2RoyalPurple
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = designState.bodyText,
                        onValueChange = { designState = designState.copy(bodyText = it) },
                        label = { Text("মূল কবিতা / ছড়া / গল্প / উক্তি *") },
                        minLines = 4,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poster_body_input"),
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                            focusedAccentColor = CategoryColor2RoyalPurple
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = designState.authorName,
                            onValueChange = {
                                if (!designState.isLockedOriginalAuthor) {
                                    designState = designState.copy(authorName = it)
                                }
                            },
                            readOnly = designState.isLockedOriginalAuthor,
                            label = {
                                Text(
                                    text = if (designState.isLockedOriginalAuthor) "মূল লেখক (সংরক্ষিত)" else "লেখকের নাম"
                                )
                            },
                            trailingIcon = {
                                if (designState.isLockedOriginalAuthor) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "মূল লেখক সংরক্ষিত",
                                        tint = CategoryColor8CrimsonRed
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("poster_author_input"),
                            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                                focusedAccentColor = CategoryColor2RoyalPurple
                            )
                        )

                        OutlinedTextField(
                            value = designState.categoryLabel,
                            onValueChange = { designState = designState.copy(categoryLabel = it) },
                            label = { Text("বিভাগ ব্যাজ") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.75f)
                                .testTag("poster_category_input"),
                            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                                focusedAccentColor = CategoryColor2RoyalPurple
                            )
                        )
                    }

                    if (designState.isLockedOriginalAuthor) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "🔒 কপিরাইট সুরক্ষা: অন্য লেখকের প্রকাশিত সাহিত্য নির্বাচন করায় মূল লেখকের নাম অক্ষুণ্ণ রাখা হয়েছে। পোস্টার এডিট করলে মূল লেখা পরিবর্তন হবে না।",
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor8CrimsonRed
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Color Theme Presets
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "রঙ ও থিম প্যালেট:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosterColorPreset.PRESETS.forEach { preset ->
                            val selected = designState.colorPresetId == preset.id
                            FilterChip(
                                selected = selected,
                                onClick = { designState = designState.copy(colorPresetId = preset.id) },
                                label = { Text(preset.nameBn, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CategoryColor2RoyalPurple,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF5F3F7),
                                    labelColor = PureBlackCardText
                                ),
                                modifier = Modifier.testTag("color_preset_${preset.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Text Alignment Controls
                    Text(
                        text = "লেখার অ্যালাইনমেন্ট (Alignment):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosterTextAlignment.entries.forEach { alignOpt ->
                            val selected = designState.textAlignment == alignOpt
                            val icon = when (alignOpt) {
                                PosterTextAlignment.LEFT -> Icons.Default.FormatAlignLeft
                                PosterTextAlignment.CENTER -> Icons.Default.FormatAlignCenter
                                PosterTextAlignment.RIGHT -> Icons.Default.FormatAlignRight
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { designState = designState.copy(textAlignment = alignOpt) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(alignOpt.labelBn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CategoryColor2RoyalPurple,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF5F3F7),
                                    labelColor = PureBlackCardText
                                ),
                                modifier = Modifier.testTag("align_${alignOpt.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Font Size Scale Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "হরফের আকার (Font Scale): ${(designState.fontScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                        Text(
                            text = "কার্যকর সাইজ: ${renderResult.effectiveFontSp.toInt()}px",
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor1Black
                        )
                    }
                    Slider(
                        value = designState.fontScale,
                        onValueChange = { designState = designState.copy(fontScale = it) },
                        valueRange = 0.80f..1.30f,
                        steps = 9,
                        modifier = Modifier.testTag("poster_font_scale_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Branding Footer Toggles (Phase 8)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ফুটারে সাবটাইটেল দেখান",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PureBlackCardText
                            )
                            Text(
                                text = "“${ShareStudioLinkConfig.BRANDING_SUBTITLE_BN}”",
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor1Black
                            )
                        }
                        Switch(
                            checked = designState.showSubtitleBranding,
                            onCheckedChange = { designState = designState.copy(showSubtitleBranding = it) },
                            modifier = Modifier.testTag("toggle_subtitle_branding")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "অ্যাপের বিদ্যমান লোগো যুক্ত করুন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PureBlackCardText
                            )
                            Text(
                                text = "“${ShareStudioLinkConfig.BRANDING_TITLE_BN}” ব্র্যান্ডিং ফুটারে",
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor1Black
                            )
                        }
                        Switch(
                            checked = designState.showAppLogo,
                            onCheckedChange = { designState = designState.copy(showAppLogo = it) },
                            modifier = Modifier.testTag("toggle_app_logo_branding")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Share Caption Preview Card (Phase 10 & 11)
            val activeShareLink = linkConfig.resolvedShareLink()
            val captionPreview = ShareStudioLinkConfig.buildShareCaption(designState.authorName, activeShareLink)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "৫. শেয়ার ক্যাপশন ও বর্তমান প্লে স্টোর লিঙ্ক প্রিভিউ",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor3SkyBlue
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = Color(0xFFF5F3F7),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = captionPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureBlackCardText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SelectExistingWritingDialog(
    myWritings: List<Writing>,
    savedWritings: List<Writing>,
    publishedWritings: List<Writing>,
    currentUserId: String,
    currentUserEmail: String,
    onSelectWriting: (Writing, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        "আমার লেখা (${myWritings.size})",
        "সেভ করা (${savedWritings.size})",
        "প্রকাশিত সাহিত্য (${publishedWritings.size})"
    )

    val activeList = when (selectedTab) {
        0 -> myWritings
        1 -> savedWritings
        else -> publishedWritings
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "পোস্টারের জন্য লেখা নির্বাচন করুন",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (activeList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("এই তালিকায় কোনো লেখা পাওয়া যায়নি।")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                    ) {
                        items(activeList, key = { it.id }) { w ->
                            val isOwn = currentUserId.isNotBlank() && (
                                w.authorId == currentUserId ||
                                    (currentUserEmail.isNotBlank() && w.authorEmail.equals(currentUserEmail, ignoreCase = true))
                                )
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                                    .clickable { onSelectWriting(w, isOwn) },
                                colors = CardDefaults.cardColors(
                                    containerColor = PureWhiteCardBg
                                )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = w.title,
                                        color = PureBlackCardText,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "লেখক: ${w.authorName} • ${w.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CategoryColor2RoyalPurple
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = w.content,
                                        color = PureBlackCardText,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}

private fun getSampleForTemplate(template: PosterTemplateType): Pair<String, String> {
    return when (template) {
        PosterTemplateType.POETRY -> "আকাশের ঠিকানায় ইচ্ছেঘুড়ি" to
            "মেঘের ভেলায় ভাসিয়ে দিলাম মনের রঙিন ঘুড়ি,\nশব্দের ডানায় ছন্দে-গানে স্বপ্নলোকে উড়ি।\nকলমের প্রতিটি আঁচড়ে জাগুক প্রাণের গান,\nবাংলা সাহিত্যের আলোর পথে থাকুক চিরটান।"
        PosterTemplateType.RHYME -> "রঙিন ঘুড়ির ছড়া" to
            "লাল ঘুড়িটা নীল আকাশে মেঘের সাথে হাসে,\nহালকা হাওয়ায় দুলতে দুলতে সূর্যিমামার পাশে।\nসুতোয় বাঁধা খুশির মেলা, ছন্দে কাটে সারাবেলা!"
        PosterTemplateType.SHORT_STORY -> "বিকেলের শেষ চিঠিটা" to
            "পুরোনো কাঠের আলমারিটা খুলতেই হলুদ হয়ে যাওয়া খামটা টুপ করে মেঝেতে পড়ল। বাইরের বারান্দায় তখন শ্রাবণের অঝোর ধারা। তিন দশক আগে লেখা অক্ষরগুলো আজও যেন ঠিক আগের মতোই জীবন্ত হয়ে কথা বলছে।"
        PosterTemplateType.INSPIRATIONAL_QUOTE -> "আলোর পথযাত্রী" to
            "“একটি ভালো বই ও একটি সৎ চিন্তা শত অন্ধকারের মাঝেও মানুষের মনে চিরন্তন আলোর প্রদীপ জ্বালাতে পারে।”"
        PosterTemplateType.ROMANTIC_LITERATURE -> "শ্রাবণ সন্ধ্যার নীরবতা" to
            "তোমার চোখের তারায় যেদিন প্রথম দেখেছিলাম মেঘের ছায়া,\nসেদিন থেকেই আমার সমস্ত কবিতা জুড়ে শুধু তোমারই মায়া।"
        PosterTemplateType.NATURE_AND_IMAGINATION -> "দিগন্তের ওপারে" to
            "কাশফুলের সাদা ঢেউ আর শরতের নির্মল নীল আকাশের নিচে দাঁড়িয়ে মনে হয়—কল্পনার কোনো সীমানা নেই, ইচ্ছেঘুড়ি উড়ে চলে অসীমের পানে।"
    }
}
