package com.example.ui.screens.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.runtime.DisposableEffect
import com.example.data.model.User
import com.example.data.model.WritingComment
import com.example.service.BengaliCalendarService
import com.example.service.ZenAudioReaderManager
import androidx.compose.foundation.BorderStroke
import com.example.ui.MainViewModel
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor7RosePink
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.widgets.BookPaperTheme
import com.example.ui.widgets.LocalBookReaderPreferences
import com.example.ui.widgets.StoryNovelBookPageTurnSection
import com.example.ui.widgets.ZenAudioListenToggleChip
import com.example.ui.widgets.ZenAudioReaderPanel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    writingId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToShareStudio: (com.example.data.model.Writing) -> Unit = {},
    onNavigateToArchive: () -> Unit = {}
) {
    val context = LocalContext.current
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val savedWritings by viewModel.savedWritings.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    // Realtime Like and Comment states
    val userLikedWritingIds by viewModel.userLikedWritingIds.collectAsState()
    val isLiked = userLikedWritingIds.contains(writingId)
    val comments by viewModel.getCommentsForWriting(writingId).collectAsState(initial = emptyList())

    val selectedBengaliFont by viewModel.selectedBengaliFont.collectAsState()
    var showFontMenu by remember { mutableStateOf(false) }

    // Increment view count once per opened writingId
    LaunchedEffect(writingId) {
        if (writingId.isNotBlank()) {
            viewModel.incrementWritingViews(writingId)
        }
    }

    // Record literary reading mission progress once the writing is loaded
    var missionRecorded by remember(writingId) { mutableStateOf(false) }
    LaunchedEffect(writingId, approvedWritings.size, savedWritings.size) {
        if (!missionRecorded) {
            val w = approvedWritings.find { it.id == writingId } ?: savedWritings.find { it.id == writingId }
            if (w != null) {
                missionRecorded = true
                val isStory = w.category.contains("গল্প") || w.category.contains("উপন্যাস")
                viewModel.recordLiteraryMissionAction(
                    actionType = if (isStory) {
                        com.example.data.model.MissionActionType.READ_STORY
                    } else {
                        com.example.data.model.MissionActionType.READ_POEM
                    },
                    uniqueTargetId = writingId
                )
            }
        }
    }

    // Query Room direct flow for instant offline reactivity
    val localWritingFlow = remember(writingId) { viewModel.getWritingById(writingId) }
    val directWriting by localWritingFlow.collectAsState(initial = null)

    // Find writing either in direct local database, approved list, or saved list
    val writing = directWriting ?: (approvedWritings + savedWritings).firstOrNull { it.id == writingId }

    val bookReaderPrefs = remember(context) { LocalBookReaderPreferences(context) }
    var isPageTurnMode by remember {
        mutableStateOf(bookReaderPrefs.isPageTurnModeEnabled(defaultValue = true))
    }
    var paperTheme by remember {
        mutableStateOf(bookReaderPrefs.getPaperTheme(BookPaperTheme.LIGHT))
    }
    var isCurlAnimationEnabled by remember {
        mutableStateOf(bookReaderPrefs.isCurlAnimationEnabled(defaultValue = true))
    }
    var isDarkReadingMode by remember {
        mutableStateOf(paperTheme == BookPaperTheme.DARK)
    }
    var syncedCharOffset by remember(writingId) {
        mutableStateOf(bookReaderPrefs.getSavedCharOffset(writingId))
    }
    val zenAudioManager = remember(writingId) { ZenAudioReaderManager(context) }
    DisposableEffect(writingId) {
        onDispose {
            zenAudioManager.release()
        }
    }
    var commentInputText by remember { mutableStateOf("") }
    var isSendingComment by remember { mutableStateOf(false) }
    var commentToDelete by remember { mutableStateOf<WritingComment?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedReportReason by remember { mutableStateOf("অশ্লীল বা কুরুচিপূর্ণ বিষয়বস্তু") }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val bgColor = when (paperTheme) {
        BookPaperTheme.DARK -> BookPaperTheme.DARK.pageBg
        BookPaperTheme.SEPIA -> BookPaperTheme.SEPIA.pageBg
        BookPaperTheme.LIGHT -> PureWhiteCardBg
    }
    val textColor = when (paperTheme) {
        BookPaperTheme.DARK -> BookPaperTheme.DARK.textColor
        BookPaperTheme.SEPIA -> BookPaperTheme.SEPIA.textColor
        BookPaperTheme.LIGHT -> PureBlackCardText
    }

    // Google Play UGC: Report Content Dialog
    if (showReportDialog && writing != null) {
        val w = writing
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = {
                Text(
                    text = "আপত্তিজনক কন্টেন্ট রিপোর্ট করুন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Column {
                    Text(
                        text = "আপনি \"${w.title}\" লেখাটির বিরুদ্ধে রিপোর্ট করছেন। অনুগ্রহ করে কারণ নির্বাচন করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val reasons = listOf(
                        "অশ্লীল বা কুরুচিপূর্ণ বিষয়বস্তু",
                        "কপিরাইট লঙ্ঘন / অন্যের লেখা চুরি",
                        "হিংসাত্মক বা সাম্প্রদায়িক বক্তব্য",
                        "স্প্যাম বা বিভ্রান্তিকর তথ্য"
                    )
                    reasons.forEach { reasonText ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReportReason = reasonText }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedReportReason == reasonText),
                                onClick = { selectedReportReason = reasonText }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = reasonText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportContent(
                            contentId = w.id,
                            contentTitle = w.title,
                            authorName = w.authorName,
                            reason = selectedReportReason
                        ) {
                            showReportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("submit_report_dialog_btn")
                ) {
                    Text("রিপোর্ট জমা দিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Delete comment confirmation dialog
    commentToDelete?.let { comment ->
        AlertDialog(
            onDismissRequest = { commentToDelete = null },
            title = { Text("মন্তব্য মুছুন") },
            text = { Text("আপনি কি নিশ্চিতভাবে এই মন্তব্যটি মুছে ফেলতে চান?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteComment(writingId, comment.commentId) {
                            commentToDelete = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_comment_btn")
                ) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { commentToDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = writing?.category ?: "পাঠ ঘর",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                actions = {
                    // Font Selection Action & Dropdown
                    Box {
                        IconButton(
                            onClick = { showFontMenu = true },
                            modifier = Modifier.testTag("reader_font_selector_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FontDownload,
                                contentDescription = "হরফ নির্বাচন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        DropdownMenu(
                            expanded = showFontMenu,
                            onDismissRequest = { showFontMenu = false }
                        ) {
                            BengaliFont.entries.forEach { fontOption ->
                                val isSelected = fontOption == selectedBengaliFont
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${fontOption.displayName} (${fontOption.fontCategory})",
                                            fontFamily = fontOption.asFontFamily(),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBengaliFont(fontOption)
                                        showFontMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Font Size Toggle
                    IconButton(
                        onClick = {
                            val nextSize = when (fontSizeSp) {
                                16 -> 18
                                18 -> 22
                                else -> 16
                            }
                            viewModel.setFontSize(nextSize)
                        },
                        modifier = Modifier.testTag("font_size_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = "ফন্ট সাইজ"
                        )
                    }

                    // Offline Save Top Action
                    writing?.let { w ->
                        IconButton(
                            onClick = { viewModel.toggleOfflineSaved(w, context) },
                            modifier = Modifier.testTag("reader_offline_toggle_top")
                        ) {
                            Icon(
                                imageVector = if (w.isOfflineSaved) Icons.Default.CheckCircle else Icons.Default.Download,
                                contentDescription = if (w.isOfflineSaved) "অফলাইন সংরক্ষণ সরান" else "অফলাইন সংরক্ষণ করুন",
                                tint = if (w.isOfflineSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Bookmark
                        IconButton(
                            onClick = { viewModel.toggleBookmark(w.id) },
                            modifier = Modifier.testTag("reader_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (w.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "বুকমার্ক",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Share
                        IconButton(
                            onClick = {
                                val currentLink = viewModel.shareStudioLinkConfig.value.resolvedShareLink()
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "\"${w.title}\" — ${w.authorName}\n\n${w.content}\n\nপাঠ করা হয়েছে: সাহিত্যের ইচ্ছেঘুড়ি অ্যাপ থেকে।\n$currentLink"
                                    )
                                    type = "text/plain"
                                }
                                try {
                                    context.startActivity(Intent.createChooser(shareIntent, "সাহিত্য শেয়ার করুন"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "শেয়ার করার জন্য কোনো অ্যাপ পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("reader_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "শেয়ার"
                            )
                        }

                        // Google Play UGC Policy: Report objectionable writing
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("reader_report_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "রিপোর্ট করুন",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor
                )
            )
        }
    ) { paddingValues ->
        if (writing == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("লেখাটি পাওয়া যায়নি।")
            }
        } else {
            val scrollState = rememberScrollState()

            LaunchedEffect(isPageTurnMode, scrollState.maxValue) {
                if (!isPageTurnMode && scrollState.maxValue > 0 && writing.content.isNotEmpty()) {
                    val safeOffset = syncedCharOffset.coerceIn(0, writing.content.length)
                    val fraction = (safeOffset.toFloat() / writing.content.length.toFloat()).coerceIn(0f, 1f)
                    val targetScrollPx = (fraction * scrollState.maxValue).toInt().coerceIn(0, scrollState.maxValue)
                    scrollState.scrollTo(targetScrollPx)
                } else if (isPageTurnMode && scrollState.value > 0) {
                    scrollState.scrollTo(0)
                }
            }

            ReaderAdaptiveScrollContainer(
                adaptiveSpec = adaptiveSpec,
                paddingValues = paddingValues,
                bgColor = bgColor,
                scrollState = scrollState
            ) {
                // Category badge and font size indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "📖 ${writing.category}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "ফন্ট: ${if (fontSizeSp == 16) "ছোট" else if (fontSizeSp == 18) "মাঝারি" else "বড়"}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Optional 9:16 Portrait Poster / Cover Image if available
                val hasValidReaderPoster = remember(writing.coverPhotoUrl) {
                    val trimmed = writing.coverPhotoUrl.trim()
                    trimmed.isNotEmpty() && (
                        trimmed.startsWith("/") ||
                            com.example.data.model.ImageUrlValidator.isValidHttpsUrlSyntax(trimmed)
                        )
                }
                if (hasValidReaderPoster) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .width(190.dp)
                                .height(320.dp)
                                .testTag("reader_poster_card"),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            com.example.ui.widgets.DarkLiteratureCoverArt(
                                coverUrl = writing.coverPhotoUrl,
                                title = writing.title,
                                category = writing.category,
                                authorName = writing.authorName,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title
                Text(
                    text = writing.title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = (fontSizeSp + 10).sp
                    ),
                    color = textColor
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Author Info Bar
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_author_info_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, PureWhiteCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val authorUser = when {
                            writing.authorId.isNotBlank() -> allUsers.firstOrNull { it.id == writing.authorId }
                            writing.authorEmail.isNotBlank() -> allUsers.firstOrNull { it.email.equals(writing.authorEmail, ignoreCase = true) }
                            else -> null
                        }
                        val rawAuthorPhotoSource = remember(authorUser, writing.authorPhotoUrl) {
                            val userBase64 = authorUser?.profileImageBase64?.trim().orEmpty()
                            val userPhoto = authorUser?.photoUrl?.trim().orEmpty()
                            val writingPhoto = writing.authorPhotoUrl.trim()
                            when {
                                userBase64.isNotBlank() -> userBase64
                                userPhoto.isNotBlank() -> userPhoto
                                writingPhoto.isNotBlank() -> writingPhoto
                                else -> ""
                            }
                        }
                        val isWebPhotoUrl = rawAuthorPhotoSource.startsWith("http://") || rawAuthorPhotoSource.startsWith("https://")
                        val decodedBase64Avatar = remember(rawAuthorPhotoSource) {
                            if (!isWebPhotoUrl && rawAuthorPhotoSource.isNotBlank()) {
                                com.example.util.ProfileImageBase64Util.decodeBase64ToBitmap(rawAuthorPhotoSource)
                            } else {
                                null
                            }
                        }
                        var isRemoteAvatarFailed by remember(rawAuthorPhotoSource) { mutableStateOf(false) }

                        Surface(
                            shape = CircleShape,
                            color = CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            if (decodedBase64Avatar != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = decodedBase64Avatar.asImageBitmap(),
                                    contentDescription = writing.authorName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else if (isWebPhotoUrl && !isRemoteAvatarFailed) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(rawAuthorPhotoSource)
                                        .crossfade(true)
                                        .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                        .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                        .build(),
                                    contentDescription = writing.authorName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    onError = { isRemoteAvatarFailed = true }
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize().background(CategoryColor2RoyalPurple.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = CategoryColor2RoyalPurple
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = writing.authorName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor2RoyalPurple
                            )
                            if (writing.authorLocation.isNotBlank()) {
                                Text(
                                    text = "📍 ${writing.authorLocation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor1Black
                                )
                            }
                        }
                    }
                }

                // Reading Mode Color Theme & Book Page-Turn selector
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPageTurnMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable {
                                val nextMode = !isPageTurnMode
                                if (nextMode) {
                                    // Scroll Mode -> Book Mode: map scroll fraction to character offset safely
                                    if (writing.content.isNotEmpty() && scrollState.maxValue > 0) {
                                        val fraction = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                                        val targetCharOffset = (fraction * writing.content.length).toInt()
                                            .coerceIn(0, (writing.content.length - 1).coerceAtLeast(0))
                                        syncedCharOffset = targetCharOffset
                                        bookReaderPrefs.saveReadingPosition(writing.id, 0, targetCharOffset)
                                    }
                                }
                                isPageTurnMode = nextMode
                                bookReaderPrefs.setPageTurnModeEnabled(nextMode)
                            }
                            .testTag("reader_mode_toggle_chip")
                    ) {
                        Text(
                            text = if (isPageTurnMode) "📖 বই মোড" else "📜 স্ক্রল মোড",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isPageTurnMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (paperTheme == BookPaperTheme.LIGHT) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable {
                                isDarkReadingMode = false
                                paperTheme = BookPaperTheme.LIGHT
                                bookReaderPrefs.setPaperTheme(BookPaperTheme.LIGHT)
                            }
                            .testTag("reader_theme_light_chip")
                    ) {
                        Text(
                            text = "☀️ আলো",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (paperTheme == BookPaperTheme.SEPIA) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable {
                                isDarkReadingMode = false
                                paperTheme = BookPaperTheme.SEPIA
                                bookReaderPrefs.setPaperTheme(BookPaperTheme.SEPIA)
                            }
                            .testTag("reader_theme_sepia_chip")
                    ) {
                        Text(
                            text = "📜 সেপিয়া",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (paperTheme == BookPaperTheme.DARK) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable {
                                isDarkReadingMode = true
                                paperTheme = BookPaperTheme.DARK
                                bookReaderPrefs.setPaperTheme(BookPaperTheme.DARK)
                            }
                            .testTag("reader_theme_dark_chip")
                    ) {
                        Text(
                            text = "🌙 রাত",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    ZenAudioListenToggleChip(manager = zenAudioManager)

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .clickable { onNavigateToShareStudio(writing) }
                            .testTag("reader_open_in_share_studio_btn")
                    ) {
                        Text(
                            text = "🎨 পোস্টার বানান",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ZenAudioReaderPanel(
                    manager = zenAudioManager,
                    onPlayOrResumeRequested = {
                        zenAudioManager.playOrResumeWriting(writing, currentUser)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // FEATURE 01: 45-Second Daily Reading Streak Session Tracker
                com.example.ui.widgets.ReadingStreakSessionBar(
                    storyId = writing.id
                )

                Spacer(modifier = Modifier.height(12.dp))

                val isPublishedLiterature = remember(writing.id, writing.status, approvedWritings) {
                    writing.status.equals("approved", ignoreCase = true) ||
                        writing.status.equals("published", ignoreCase = true) ||
                        approvedWritings.any { it.id == writing.id }
                }

                // Writing Main Content body (Realistic Book Page-Turn or Classic Scroll Mode)
                if (isPageTurnMode) {
                    StoryNovelBookPageTurnSection(
                        contentId = writing.id,
                        title = writing.title,
                        authorName = writing.authorName,
                        category = writing.category,
                        content = writing.content,
                        fontSizeSp = fontSizeSp,
                        fontFamily = selectedBengaliFont.asFontFamily(),
                        paperTheme = paperTheme,
                        onPaperThemeChange = { newTheme ->
                            paperTheme = newTheme
                            isDarkReadingMode = (newTheme == BookPaperTheme.DARK)
                            bookReaderPrefs.setPaperTheme(newTheme)
                        },
                        isAnimationEnabled = isCurlAnimationEnabled,
                        onAnimationToggle = { enabled ->
                            isCurlAnimationEnabled = enabled
                            bookReaderPrefs.setCurlAnimationEnabled(enabled)
                        },
                        onSwitchToScrollMode = {
                            isPageTurnMode = false
                            bookReaderPrefs.setPageTurnModeEnabled(false)
                        },
                        onCurrentCharOffsetChanged = { charOffset ->
                            syncedCharOffset = charOffset
                        }
                    )

                    if (isPublishedLiterature) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // FEATURE 02: Book Mode Universal Interactive Highlights, Personal Notes & Quote Card Panel
                        com.example.ui.widgets.BookModeHighlightsPanel(
                            storyId = writing.id,
                            storyTitle = writing.title,
                            authorName = writing.authorName,
                            category = writing.category,
                            fullContent = writing.content,
                            onOpenArchive = onNavigateToArchive,
                            originalAuthorId = writing.authorId,
                            originalContentReference = "reader/${writing.id}"
                        )
                    }
                } else {
                    if (isPublishedLiterature) {
                        // FEATURE 02: Scroll Mode Universal Selectable & Highlightable TextView + Interactive Bar
                        com.example.ui.widgets.HighlightableSelectableReaderText(
                            storyId = writing.id,
                            storyTitle = writing.title,
                            authorName = writing.authorName,
                            category = writing.category,
                            content = writing.content,
                            fontSizeSp = fontSizeSp.toFloat(),
                            textColor = textColor,
                            onOpenArchive = onNavigateToArchive,
                            originalAuthorId = writing.authorId,
                            originalContentReference = "reader/${writing.id}"
                        )
                    } else {
                        Text(
                            text = writing.content,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.65).sp,
                                fontFamily = selectedBengaliFont.asFontFamily()
                            ),
                            color = textColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // ==========================================
                // Interactive Engagement Action Bar
                // ==========================================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, PureWhiteCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Like Button (Atomic toggle with animation)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { viewModel.toggleLikeWriting(writing.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("like_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isLiked) "লাইক সরান" else "লাইক দিন",
                                tint = if (isLiked) CategoryColor7RosePink else CategoryColor1Black,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = BengaliCalendarService.toBengaliNumerals(writing.likes),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isLiked) CategoryColor7RosePink else PureBlackCardText
                            )
                        }

                        // Total Comments
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ModeComment,
                                contentDescription = "মন্তব্য",
                                tint = CategoryColor3SkyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = BengaliCalendarService.toBengaliNumerals(comments.size.coerceAtLeast(writing.commentCount)),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor3SkyBlue
                            )
                        }

                        // Total Views
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "পাঠসংখ্যা",
                                tint = CategoryColor5EmeraldGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = BengaliCalendarService.toBengaliNumerals(writing.views.coerceAtLeast(1)),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = CategoryColor5EmeraldGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Utility Actions: Offline Save and Copy Content
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Offline Save Action Button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (writing.isOfflineSaved) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .clickable {
                                viewModel.toggleOfflineSaved(writing, context)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("offline_save_btn"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (writing.isOfflineSaved) Icons.Default.CheckCircle else Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (writing.isOfflineSaved) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (writing.isOfflineSaved) "অফলাইন সংরক্ষিত" else "অফলাইনে সেভ করুন",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (writing.isOfflineSaved) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Copy Content
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Writing Content", writing.content)
                                clipboard.setPrimaryClip(clip)
                                android.widget.Toast.makeText(context, "লেখাটি ক্লিপবোর্ডে কপি করা হয়েছে।", android.widget.Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("copy_content_btn"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "কপি করুন",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // Comments Section (Realtime & Moderated)
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_comments_section")
                ) {
                Text(
                    text = "মন্তব্যসমূহ (${BengaliCalendarService.toBengaliNumerals(comments.size.coerceAtLeast(writing.commentCount))})",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Write Comment Input Box
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg
                    ),
                    border = BorderStroke(1.dp, PureWhiteCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (currentUser != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // User circular avatar with HTTPS safe fallback
                                val userPhoto = currentUser?.photoUrl?.trim().orEmpty()
                                val isSafePhoto = userPhoto.startsWith("http://") || userPhoto.startsWith("https://")
                                Surface(
                                    shape = CircleShape,
                                    color = CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    if (isSafePhoto) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(userPhoto)
                                                .crossfade(true)
                                                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                                .build(),
                                            contentDescription = currentUser?.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize().background(CategoryColor2RoyalPurple.copy(alpha = 0.12f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = CategoryColor2RoyalPurple,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = currentUser?.name ?: "লেখক/পাঠক",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureBlackCardText
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = commentInputText,
                                onValueChange = {
                                    if (it.length <= 500) commentInputText = it
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("comment_input_field"),
                                placeholder = { Text("আপনার মূল্যবান মন্তব্য বা পর্যালোচনা লিখুন...") },
                                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${BengaliCalendarService.toBengaliNumerals(commentInputText.length)}/৫০০",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor1Black
                                )

                                Button(
                                    onClick = {
                                        if (commentInputText.isNotBlank()) {
                                            isSendingComment = true
                                            viewModel.addComment(
                                                writingId = writing.id,
                                                commentText = commentInputText.trim()
                                            ) {
                                                commentInputText = ""
                                                isSendingComment = false
                                            }
                                        }
                                    },
                                    enabled = commentInputText.isNotBlank() && !isSendingComment,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("submit_comment_btn")
                                ) {
                                    if (isSendingComment) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = "পাঠান",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("মন্তব্য করুন")
                                    }
                                }
                            }
                        } else {
                            // User not logged in message
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "💡 মন্তব্য করতে অনুগ্রহ করে সাইন ইন করুন।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureBlackCardText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Comments List
                if (comments.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = PureWhiteCardBg
                        ),
                        border = BorderStroke(1.dp, PureWhiteCardBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "💬",
                                    fontSize = 32.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "এখনো কোনো মন্তব্য জমা হয়নি।",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = PureBlackCardText
                                )
                                Text(
                                    text = "প্রথম মন্তব্যটি আপনিই করুন!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CategoryColor2RoyalPurple
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        comments.forEach { comment ->
                            val canDelete = currentUser != null && (
                                currentUser?.id == comment.userId ||
                                currentUser?.role == User.ROLE_ADMIN
                            )

                            CommentItemCard(
                                comment = comment,
                                canDelete = canDelete,
                                onDeleteClick = { commentToDelete = comment }
                            )
                        }
                    }
                }

                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

/**
 * Adaptive reading viewport wrapper for [ReaderScreen].
 * Keeps outer scroll & background edge-to-edge while centering reading content,
 * author info, and comments within 680.dp (Medium) or 740.dp (Expanded) on tablets,
 * leaving Compact phones (<600.dp) untouched.
 */
@Composable
fun ReaderAdaptiveScrollContainer(
    adaptiveSpec: AdaptiveLayoutSpec,
    paddingValues: PaddingValues,
    bgColor: Color,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .background(bgColor)
            .verticalScroll(scrollState)
            .testTag("reader_scroll_viewport"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .adaptiveMaxWidth(adaptiveSpec.readerMaxWidth)
                .testTag("reader_adaptive_content_container")
                .padding(
                    horizontal = if (adaptiveSpec.isTablet) adaptiveSpec.horizontalPadding else 20.dp,
                    vertical = if (adaptiveSpec.isTablet) 24.dp else 16.dp
                ),
            content = content
        )
    }
}

/**
 * Single Comment Item Card displaying user avatar, author name, timestamp, text, and optional delete action.
 */
@Composable
private fun CommentItemCard(
    comment: WritingComment,
    canDelete: Boolean,
    onDeleteClick: () -> Unit
) {
    val cleanPhoto = comment.userPhotoUrl.trim()
    val isValidPhoto = cleanPhoto.startsWith("http://") || cleanPhoto.startsWith("https://")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comment_item_${comment.commentId}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        border = BorderStroke(1.dp, PureWhiteCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        if (isValidPhoto) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(cleanPhoto)
                                    .crossfade(true)
                                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                    .build(),
                                contentDescription = comment.userName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize().background(CategoryColor2RoyalPurple.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = CategoryColor2RoyalPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = if (comment.userName.isNotBlank()) comment.userName else "পাঠক",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                        if (comment.createdAt > 0) {
                            val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                            val dateStr = sdf.format(Date(comment.createdAt))
                            Text(
                                text = BengaliCalendarService.toBengaliNumerals(dateStr),
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor9DeepTeal
                            )
                        }
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("delete_comment_${comment.commentId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "মন্তব্য মুছুন",
                            tint = CategoryColor8CrimsonRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = comment.commentText,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = PureBlackCardText,
                modifier = Modifier.padding(start = 44.dp)
            )
        }
    }
}
