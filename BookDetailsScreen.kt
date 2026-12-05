package com.example.ui.screens.bookdetails

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ebook
import com.example.data.model.EbookChapter
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import com.example.ui.widgets.*

data class BookChapterEntry(
    val number: Int,
    val title: String,
    val chapterIndex: Int
)

/**
 * SECTION 6 & 7 — BOOK DETAILS SCREEN & CHAPTER LIST (Reference Video 00:44-00:51)
 * Strict Data Mapping:
 * - Only displays real data from `Writing`, `Ebook`, and `User`
 * - Zero fake ratings, zero fake dislike counts, zero fake "ধারাবাহিক"/"সম্পূর্ণ" labels
 * - Every action button (Bookmark, Like, Offline Save / PDF Download, Comment, Report, Chapter Tap)
 *   is wired to real backend / repository logic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailsScreen(
    bookType: String,
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToWritingReader: (String) -> Unit,
    onNavigateToEbookReader: (String) -> Unit,
    onNavigateToAuthorProfile: (String) -> Unit,
    onNavigateToPdfBuilder: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val allEbooks by viewModel.allEbooks.collectAsState(initial = emptyList())
    val likedIds by viewModel.userLikedWritingIds.collectAsState(initial = emptySet())

    val isEbook = bookType.equals(LiteratureCatalogItem.TYPE_EBOOK, ignoreCase = true)

    val writingFlow = remember(itemId, isEbook) {
        if (!isEbook && itemId.isNotBlank()) viewModel.getWritingById(itemId) else kotlinx.coroutines.flow.flowOf(null)
    }
    val writingFromDb by writingFlow.collectAsState(initial = null)
    val resolvedWriting = remember(writingFromDb, approvedWritings, itemId, isEbook) {
        if (isEbook) null else (writingFromDb ?: approvedWritings.find { it.id == itemId })
    }

    val resolvedEbook = remember(allEbooks, itemId, isEbook) {
        if (!isEbook) null else (allEbooks.find { it.ebookId == itemId } ?: viewModel.getEbookById(itemId))
    }

    val commentsFlow = remember(itemId, isEbook) {
        if (!isEbook && itemId.isNotBlank()) {
            viewModel.getCommentsForWriting(itemId)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }
    val realComments by commentsFlow.collectAsState(initial = emptyList())

    var isSynopsisExpanded by remember { mutableStateOf(false) }
    var showCommentDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val title = resolvedEbook?.title ?: resolvedWriting?.title ?: "বইয়ের বিস্তারিত"
    val authorName = (resolvedEbook?.authorName ?: resolvedWriting?.authorName ?: "অজ্ঞাত লেখক").ifBlank { "অজ্ঞাত লেখক" }
    val authorEmail = resolvedWriting?.authorEmail ?: ""
    val authorId = resolvedWriting?.authorId ?: ""
    val category = (resolvedEbook?.category ?: resolvedWriting?.category ?: "সাহিত্য").ifBlank { "সাহিত্য" }
    val coverUrl = (resolvedEbook?.coverImage ?: resolvedWriting?.coverPhotoUrl ?: "").trim()

    val isAuthorVerified = remember(authorId, authorEmail, authorName, allUsers) {
        LiteratureCatalogItem.isUserReallyVerified(
            authorId = authorId,
            authorEmail = authorEmail,
            authorName = authorName,
            allUsers = allUsers
        )
    }

    val synopsisText = remember(resolvedEbook, resolvedWriting) {
        when {
            resolvedEbook != null -> {
                resolvedEbook.description.ifBlank {
                    resolvedEbook.preface.ifBlank {
                        resolvedEbook.chapters.firstOrNull()?.content?.take(360) ?: ""
                    }
                }
            }
            resolvedWriting != null -> resolvedWriting.content.trim()
            else -> ""
        }
    }

    val chapterEntries = remember(resolvedEbook, resolvedWriting) {
        when {
            resolvedEbook != null -> {
                if (resolvedEbook.chapters.isNotEmpty()) {
                    resolvedEbook.chapters.mapIndexed { idx, ch ->
                        BookChapterEntry(
                            number = idx + 1,
                            title = ch.title.ifBlank { "অধ্যায় ${idx + 1}" },
                            chapterIndex = idx
                        )
                    }
                } else {
                    listOf(BookChapterEntry(number = 1, title = "${resolvedEbook.title} — সম্পূর্ণ পাঠ", chapterIndex = 0))
                }
            }
            resolvedWriting != null -> {
                listOf(
                    BookChapterEntry(
                        number = 1,
                        title = resolvedWriting.title.ifBlank { "সম্পূর্ণ রচনা" },
                        chapterIndex = 0
                    )
                )
            }
            else -> emptyList()
        }
    }

    val isBookmarked = resolvedWriting?.isBookmarked == true
    val isOfflineSaved = resolvedWriting?.isOfflineSaved == true
    val isLiked = resolvedWriting != null && likedIds.contains(resolvedWriting.id)

    Scaffold(
        containerColor = DarkLitBgPrimary,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "বিস্তারিত",
                        color = DarkLitTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("book_details_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = DarkLitTextPrimary
                        )
                    }
                },
                actions = {
                    if (resolvedWriting != null) {
                        IconButton(
                            onClick = { viewModel.toggleBookmark(resolvedWriting.id) },
                            modifier = Modifier.testTag("book_details_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "বুকমার্ক",
                                tint = if (isBookmarked) DarkLitNeonMagenta else DarkLitTextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkLitBgPrimary
                )
            )
        }
    ) { paddingValues ->
        if (resolvedWriting == null && resolvedEbook == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(DarkLitBgPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "রচনা বা বইটি খুঁজে পাওয়া যায়নি।",
                    color = DarkLitTextSecondary,
                    fontSize = 15.sp
                )
            }
            return@Scaffold
        }

        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val containerMaxWidth = when {
            adaptiveSpec.isCompact -> Dp.Unspecified
            adaptiveSpec.isMedium -> 740.dp
            else -> adaptiveSpec.dashboardMaxWidth
        }

        val onChapterClick: (BookChapterEntry) -> Unit = { chapter ->
            if (resolvedEbook != null) {
                // Store target chapter preference so EbookReaderScreen opens smoothly
                val prefs = context.getSharedPreferences("ebook_reader_prefs", Context.MODE_PRIVATE)
                // In EbookReaderScreen, pages before chapters are Cover(0), Title(1), Author(2), optional Preface, TOC
                val baseOffset = if (resolvedEbook.preface.isNotBlank()) 5 else 4
                val targetPage = (baseOffset + chapter.chapterIndex).coerceAtLeast(0)
                prefs.edit().putInt("bookmark_${resolvedEbook.ebookId}", targetPage).apply()
                onNavigateToEbookReader(resolvedEbook.ebookId)
            } else if (resolvedWriting != null) {
                viewModel.incrementWritingViews(resolvedWriting.id)
                onNavigateToWritingReader(resolvedWriting.id)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(DarkLitBgPrimary),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("book_details_adaptive_container")
            ) {
                if (adaptiveSpec.isExpanded) {
                    // Expanded Tablet (>=840dp): Two-Pane Layout
                    // Left: Book Cover, Metadata, Description & Action Buttons
                    // Right: Chapter List
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .testTag("book_details_screen"),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .testTag("book_details_left_pane"),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BookDetailsHeaderSection(
                                title = title,
                                authorName = authorName,
                                authorEmail = authorEmail,
                                category = category,
                                coverUrl = coverUrl,
                                isAuthorVerified = isAuthorVerified,
                                isEbook = isEbook,
                                chapterCount = chapterEntries.size,
                                resolvedWriting = resolvedWriting,
                                isLiked = isLiked,
                                commentCount = realComments.size,
                                isTablet = true,
                                onNavigateToAuthorProfile = onNavigateToAuthorProfile,
                                onToggleLike = { writingId -> viewModel.toggleLikeWriting(writingId) },
                                onOpenComments = { showCommentDialog = true }
                            )

                            BookDetailsSynopsisSection(
                                title = title,
                                authorName = authorName,
                                synopsisText = synopsisText,
                                isSynopsisExpanded = isSynopsisExpanded,
                                onToggleExpand = { isSynopsisExpanded = !isSynopsisExpanded }
                            )

                            BookDetailsActionButtonsRow(
                                resolvedWriting = resolvedWriting,
                                resolvedEbook = resolvedEbook,
                                isOfflineSaved = isOfflineSaved,
                                onDownloadClick = {
                                    if (resolvedWriting != null) {
                                        viewModel.toggleOfflineSaved(resolvedWriting, context)
                                    } else if (resolvedEbook != null) {
                                        viewModel.openEbookInPdfBuilder(resolvedEbook)
                                        onNavigateToPdfBuilder()
                                    }
                                },
                                onReviewClick = {
                                    if (resolvedWriting != null) {
                                        showCommentDialog = true
                                    } else if (resolvedEbook != null) {
                                        onNavigateToEbookReader(resolvedEbook.ebookId)
                                    }
                                },
                                onReportClick = { showReportDialog = true }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight()
                                .testTag("book_details_right_pane"),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "অধ্যায়সমূহ (${chapterEntries.size})",
                                    color = DarkLitTextPrimary,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    ),
                                    modifier = Modifier
                                        .padding(bottom = 4.dp)
                                        .testTag("book_details_chapters_header")
                                )
                            }

                            itemsIndexed(
                                items = chapterEntries,
                                key = { idx, ch -> "ch_${idx}_${ch.number}" }
                            ) { _, chapter ->
                                BookDetailsChapterTile(
                                    chapter = chapter,
                                    onClick = { onChapterClick(chapter) }
                                )
                            }
                        }
                    }
                } else {
                    // Compact Phone (<600dp) & Medium Tablet (600-839dp centered 740dp)
                    val horizontalPad = if (adaptiveSpec.isMedium) 24.dp else 16.dp
                    val verticalPad = if (adaptiveSpec.isMedium) 16.dp else 12.dp

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("book_details_screen"),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = verticalPad),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Top Book Cover + Metadata Card
                        item {
                            BookDetailsHeaderSection(
                                title = title,
                                authorName = authorName,
                                authorEmail = authorEmail,
                                category = category,
                                coverUrl = coverUrl,
                                isAuthorVerified = isAuthorVerified,
                                isEbook = isEbook,
                                chapterCount = chapterEntries.size,
                                resolvedWriting = resolvedWriting,
                                isLiked = isLiked,
                                commentCount = realComments.size,
                                isTablet = adaptiveSpec.isTablet,
                                onNavigateToAuthorProfile = onNavigateToAuthorProfile,
                                onToggleLike = { writingId -> viewModel.toggleLikeWriting(writingId) },
                                onOpenComments = { showCommentDialog = true }
                            )
                        }

                        // 2. কাহিনী সংক্ষেপ (Synopsis Section)
                        item {
                            BookDetailsSynopsisSection(
                                title = title,
                                authorName = authorName,
                                synopsisText = synopsisText,
                                isSynopsisExpanded = isSynopsisExpanded,
                                onToggleExpand = { isSynopsisExpanded = !isSynopsisExpanded }
                            )
                        }

                        // 3. Action Buttons Row: ডাউনলোড | রিভিউ/মন্তব্য | রিপোর্ট
                        item {
                            BookDetailsActionButtonsRow(
                                resolvedWriting = resolvedWriting,
                                resolvedEbook = resolvedEbook,
                                isOfflineSaved = isOfflineSaved,
                                onDownloadClick = {
                                    if (resolvedWriting != null) {
                                        viewModel.toggleOfflineSaved(resolvedWriting, context)
                                    } else if (resolvedEbook != null) {
                                        viewModel.openEbookInPdfBuilder(resolvedEbook)
                                        onNavigateToPdfBuilder()
                                    }
                                },
                                onReviewClick = {
                                    if (resolvedWriting != null) {
                                        showCommentDialog = true
                                    } else if (resolvedEbook != null) {
                                        onNavigateToEbookReader(resolvedEbook.ebookId)
                                    }
                                },
                                onReportClick = { showReportDialog = true }
                            )
                        }

                        // 4. Chapter Section Header: অধ্যায়সমূহ (মোট সংখ্যা)
                        item {
                            Text(
                                text = "অধ্যায়সমূহ (${chapterEntries.size})",
                                color = DarkLitTextPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 4.dp)
                                    .testTag("book_details_chapters_header")
                            )
                        }

                        // 5. Chapter Tiles List
                        itemsIndexed(
                            items = chapterEntries,
                            key = { idx, ch -> "ch_${idx}_${ch.number}" }
                        ) { _, chapter ->
                            BookDetailsChapterTile(
                                chapter = chapter,
                                onClick = { onChapterClick(chapter) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Real Comment / Review Dialog (Connected to real `viewModel.addComment` & `realComments`)
    if (showCommentDialog && resolvedWriting != null) {
        var commentInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCommentDialog = false },
            containerColor = DarkLitCardPrimary,
            title = {
                Text(
                    text = "পাঠকের মতামত (${realComments.size})",
                    color = DarkLitTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (realComments.isEmpty()) {
                        Text(
                            text = "এখনো কোনো মন্তব্য নেই। প্রথম মন্তব্যটি আপনি করুন।",
                            color = DarkLitTextSecondary,
                            fontSize = 13.sp
                        )
                    } else {
                        Column(
                            modifier = Modifier.heightIn(max = 180.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            realComments.take(5).forEach { c ->
                                Surface(
                                    color = DarkLitBgPrimary,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = c.userName.ifBlank { "পাঠক" },
                                            color = DarkLitNeonMagenta,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = c.commentText,
                                            color = DarkLitTextPrimary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("আপনার মতামত লিখুন...", color = DarkLitTextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PureBlackCardText,
                            unfocusedTextColor = PureBlackCardText,
                            focusedBorderColor = DarkLitNeonMagenta,
                            unfocusedBorderColor = PureWhiteCardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("book_details_comment_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            viewModel.addComment(resolvedWriting.id, commentInput.trim()) {
                                commentInput = ""
                                showCommentDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkLitNeonMagenta)
                ) {
                    Text("প্রকাশ করুন", color = OfficialColorPureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCommentDialog = false }) {
                    Text("বন্ধ করুন", color = DarkLitTextSecondary)
                }
            }
        )
    }

    // Real UGC Report Dialog (Connected to real `viewModel.reportContent`)
    if (showReportDialog) {
        var reportReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = DarkLitCardPrimary,
            title = {
                Text(
                    text = "রচনা সম্পর্কে রিপোর্ট করুন",
                    color = DarkLitTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    placeholder = { Text("রিপোর্টের কারণ সংক্ষেপে লিখুন...", color = DarkLitTextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureBlackCardText,
                        unfocusedTextColor = PureBlackCardText,
                        focusedBorderColor = DarkLitNeonMagenta,
                        unfocusedBorderColor = PureWhiteCardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("book_details_report_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reportReason.isNotBlank()) {
                            viewModel.reportContent(
                                contentId = itemId,
                                contentTitle = title,
                                authorName = authorName,
                                reason = reportReason.trim()
                            ) {
                                showReportDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed)
                ) {
                    Text("রিপোর্ট পাঠান", color = OfficialColorPureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("বাতিল", color = DarkLitTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun BookDetailsHeaderSection(
    title: String,
    authorName: String,
    authorEmail: String,
    category: String,
    coverUrl: String,
    isAuthorVerified: Boolean,
    isEbook: Boolean,
    chapterCount: Int,
    resolvedWriting: Writing?,
    isLiked: Boolean,
    commentCount: Int,
    isTablet: Boolean,
    onNavigateToAuthorProfile: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenComments: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Portrait Book Cover on Left (keeps portrait proportion on both phone and tablet)
        DarkLiteratureCoverArt(
            title = title,
            authorName = authorName,
            category = category,
            coverUrl = coverUrl,
            cornerRadius = 12.dp,
            modifier = Modifier
                .width(if (isTablet) 138.dp else 124.dp)
                .height(if (isTablet) 198.dp else 178.dp)
                .shadow(8.dp, RoundedCornerShape(12.dp))
        )

        Spacer(modifier = Modifier.width(16.dp))

        // Right Metadata Column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = DarkLitTextPrimary,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 25.sp
                )
            )

            // Author Pill Badge
            val categoryAccentColor = remember(category) {
                resolveCategoryNineColor(category)
            }
            Surface(
                onClick = {
                    if (authorEmail.isNotBlank()) {
                        onNavigateToAuthorProfile(authorEmail)
                    }
                },
                shape = RoundedCornerShape(50),
                color = PureWhiteCardBg,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    PureWhiteCardBorder
                ),
                modifier = Modifier.testTag("book_details_author_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(OfficialColorSkyBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = OfficialColorSkyBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = authorName,
                        color = PureBlackCardText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAuthorVerified) {
                        Spacer(modifier = Modifier.width(5.dp))
                        RealVerifiedAuthorBadge(isVerified = true, size = 15.dp)
                    }
                }
            }

            // Category & Real Content Type Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PureWhiteCardBg
                ) {
                    Text(
                        text = category,
                        color = categoryAccentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PureWhiteCardBg,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        PureWhiteCardBorder
                    )
                ) {
                    val typeLabel = if (isEbook) {
                        "ইবুক ($chapterCount অধ্যায়)"
                    } else {
                        "সাহিত্য রচনা"
                    }
                    Text(
                        text = typeLabel,
                        color = PureBlackCardText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Real Counters Row (Strictly from real fields — zero fake dislikes)
            if (resolvedWriting != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Real Views
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "ভিউ",
                            tint = DarkLitTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "ভিউ ${resolvedWriting.views}",
                            color = DarkLitTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }

                    // Real Likes (Interactive)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleLike(resolvedWriting.id) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("book_details_like_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = "পছন্দ",
                            tint = if (isLiked) DarkLitNeonMagenta else DarkLitTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "পছন্দ ${resolvedWriting.likes}",
                            color = if (isLiked) DarkLitNeonMagenta else DarkLitTextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Normal
                        )
                    }

                    // Real Comments (Interactive)
                    val effectiveCommentCount = maxOf(resolvedWriting.commentCount, commentCount)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenComments() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("book_details_comment_counter")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "কমেন্ট",
                            tint = DarkLitTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "কমেন্ট $effectiveCommentCount",
                            color = DarkLitTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookDetailsSynopsisSection(
    title: String,
    authorName: String,
    synopsisText: String,
    isSynopsisExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            text = "কাহিনী সংক্ষেপ",
            color = DarkLitTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "বই: $title",
            color = DarkLitTextSecondary,
            fontSize = 13.5.sp
        )
        Text(
            text = "লেখক: $authorName",
            color = DarkLitTextSecondary,
            fontSize = 13.5.sp
        )
        if (synopsisText.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            val displaySynopsis = if (isSynopsisExpanded || synopsisText.length <= 140) {
                synopsisText
            } else {
                synopsisText.take(140) + "..."
            }
            Text(
                text = displaySynopsis,
                color = DarkLitTextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )
            if (synopsisText.length > 140) {
                Text(
                    text = if (isSynopsisExpanded) "সংক্ষিপ্ত করুন" else "আরও দেখুন",
                    color = DarkLitNeonMagenta,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { onToggleExpand() }
                        .testTag("book_details_read_more_synopsis")
                )
            }
        }
    }
}

@Composable
private fun BookDetailsActionButtonsRow(
    resolvedWriting: Writing?,
    resolvedEbook: Ebook?,
    isOfflineSaved: Boolean,
    onDownloadClick: () -> Unit,
    onReviewClick: () -> Unit,
    onReportClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Download / Offline Save Button
        Surface(
            onClick = onDownloadClick,
            shape = RoundedCornerShape(10.dp),
            color = PureWhiteCardBg,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isOfflineSaved) DarkLitSuccessGreen else PureWhiteCardBorder
            ),
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag("book_details_download_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isOfflineSaved) "✓ ডাউনলোডেড" else "ডাউনলোড",
                    color = if (isOfflineSaved) DarkLitSuccessGreen else PureBlackCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        // Review / Comment Button
        Surface(
            onClick = onReviewClick,
            shape = RoundedCornerShape(10.dp),
            color = PureWhiteCardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag("book_details_review_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = DarkLitRatingYellow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (resolvedWriting != null) "মতামত" else if (resolvedEbook != null) "পড়ুন" else "মতামত",
                    color = PureBlackCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        // Report Button
        Surface(
            onClick = onReportClick,
            shape = RoundedCornerShape(10.dp),
            color = PureWhiteCardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag("book_details_report_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFEF5350),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "রিপোর্ট",
                    color = PureBlackCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun BookDetailsChapterTile(
    chapter: BookChapterEntry,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_tile_${chapter.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Number Badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF9C27B0).copy(alpha = 0.85f),
                                DarkLitNeonMagenta.copy(alpha = 0.85f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${chapter.number}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = chapter.title,
                color = PureBlackCardText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "অধ্যায় পড়ুন",
                tint = PureBlackCardText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
