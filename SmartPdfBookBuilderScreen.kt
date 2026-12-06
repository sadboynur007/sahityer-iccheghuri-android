package com.example.ui.screens.ebook

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoverAspectRatio
import com.example.data.model.PdfAccessPolicy
import com.example.data.model.PdfBookBuildRequest
import com.example.data.model.PdfBookBuildResult
import com.example.data.model.PdfBookChapterInput
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartPdfBookBuilderScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToPlanSelection: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val watermarkSettings by viewModel.pdfWatermarkSettings.collectAsState()
    val preselectedEbook by viewModel.preselectedEbookForPdfBuilder.collectAsState()

    val myPublishedWritings by viewModel.myPublishedWritings.collectAsState()
    val savedWritings by viewModel.savedWritings.collectAsState(initial = emptyList())
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())

    val accessDecision = remember(currentUser, watermarkSettings) {
        PdfAccessPolicy.evaluateUserAccess(currentUser, watermarkSettings)
    }

    var bookTitle by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var authorName by remember(currentUser) {
        mutableStateOf(currentUser?.name?.takeIf { it.isNotBlank() } ?: "")
    }
    var dedication by remember { mutableStateOf("") }
    var preface by remember { mutableStateOf("") }
    var selectedFont by remember { mutableStateOf(BengaliFont.NOTO_SERIF) }

    var coverUriString by remember { mutableStateOf<String?>(null) }
    var coverAspectRatio by remember { mutableStateOf(CoverAspectRatio.RATIO_9_16) }
    var croppedCoverPreview by remember { mutableStateOf<Bitmap?>(null) }

    val selectedChapters = remember { mutableStateListOf<PdfBookChapterInput>() }

    var sourcePoolTab by remember { mutableIntStateOf(0) } // 0 = My Writings, 1 = Saved, 2 = All Approved
    var writingSearchQuery by remember { mutableStateOf("") }

    var showUpgradeLimitDialog by remember { mutableStateOf(false) }
    var showAddCustomChapterDialog by remember { mutableStateOf(false) }
    var chapterBeingRenamed by remember { mutableStateOf<PdfBookChapterInput?>(null) }

    var isBuildingPdf by remember { mutableStateOf(false) }
    var buildResult by remember { mutableStateOf<PdfBookBuildResult?>(null) }
    var previewPageIndex by remember { mutableIntStateOf(0) }
    var renderedPreviewPageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusErrorText by remember { mutableStateOf<String?>(null) }
    var statusSuccessText by remember { mutableStateOf<String?>(null) }

    BackHandler {
        viewModel.openEbookInPdfBuilder(null)
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.openEbookInPdfBuilder(null)
        }
    }

    // Pre-populate if opened from EbookReaderScreen
    LaunchedEffect(preselectedEbook, accessDecision.isPaidPremiumOrAdmin) {
        val eb = preselectedEbook ?: return@LaunchedEffect
        if (bookTitle.isBlank() && selectedChapters.isEmpty()) {
            bookTitle = eb.title
            subtitle = eb.category
            authorName = eb.authorName
            preface = eb.preface
            val maxAllowed = if (accessDecision.isPaidPremiumOrAdmin) eb.chapters.size else PdfAccessPolicy.MAX_FREE_CHAPTERS
            eb.chapters.take(maxAllowed).forEach { ch ->
                selectedChapters.add(
                    PdfBookChapterInput(
                        id = ch.id.ifBlank { UUID.randomUUID().toString() },
                        title = ch.title,
                        content = ch.content,
                        category = eb.category,
                        authorName = eb.authorName
                    )
                )
            }
            if (!accessDecision.isPaidPremiumOrAdmin && eb.chapters.size > PdfAccessPolicy.MAX_FREE_CHAPTERS) {
                statusErrorText = "ফ্রি প্ল্যানে সর্বোচ্চ ৮টি অধ্যায় প্রি-লোড করা হয়েছে। সম্পূর্ণ বইয়ের সব অধ্যায় যুক্ত করতে প্রিমিয়াম প্ল্যানে আপগ্রেড করুন।"
            }
        }
    }

    // Load cropped cover preview whenever coverUriString or coverAspectRatio changes
    LaunchedEffect(coverUriString, coverAspectRatio) {
        if (coverUriString.isNullOrBlank()) {
            croppedCoverPreview = null
        } else {
            croppedCoverPreview = viewModel.repository.pdfBookWatermarkManager.loadAndCropCoverBitmap(
                uriString = coverUriString,
                aspectRatio = coverAspectRatio,
                maxDimensionPx = 700
            )
        }
    }

    // Render current PDF page preview when buildResult or previewPageIndex changes
    LaunchedEffect(buildResult, previewPageIndex) {
        val result = buildResult ?: run {
            renderedPreviewPageBitmap = null
            return@LaunchedEffect
        }
        val bmpResult = viewModel.repository.pdfBookWatermarkManager.renderPdfPagePreview(
            pdfFile = result.pdfFile,
            pageIndex = previewPageIndex,
            scale = 2.0f
        )
        renderedPreviewPageBitmap = bmpResult.getOrNull()
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverUriString = uri.toString()
            statusErrorText = null
        }
    }

    fun tryAddChapter(input: PdfBookChapterInput) {
        if (!accessDecision.isPaidPremiumOrAdmin && selectedChapters.size >= PdfAccessPolicy.MAX_FREE_CHAPTERS) {
            showUpgradeLimitDialog = true
            statusErrorText = "ফ্রি প্ল্যানে সর্বোচ্চ ৮টি লেখা নির্বাচন করা যায়। ৯ম লেখা যুক্ত করতে প্রিমিয়াম প্ল্যানে আপগ্রেড করুন।"
            return
        }
        selectedChapters.add(input)
        statusErrorText = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "📕 স্মার্ট PDF বুক বিল্ডার",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "A5 পোর্ট্রেট বই • সূচিপত্র • কভার • অফলাইন এক্সপোর্ট",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.openEbookInPdfBuilder(null)
                            onBack()
                        },
                        modifier = Modifier.testTag("pdf_builder_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val containerMaxWidth = when {
            adaptiveSpec.isCompact -> Dp.Unspecified
            adaptiveSpec.isMedium -> 680.dp
            else -> adaptiveSpec.dashboardMaxWidth
        }

        val activeSourceList: List<Writing> = remember(
            sourcePoolTab,
            myPublishedWritings,
            savedWritings,
            approvedWritings,
            writingSearchQuery
        ) {
            val base = when (sourcePoolTab) {
                0 -> if (myPublishedWritings.isNotEmpty()) myPublishedWritings else approvedWritings
                1 -> savedWritings
                else -> approvedWritings
            }
            if (writingSearchQuery.isBlank()) {
                base.take(30)
            } else {
                base.filter {
                    it.title.contains(writingSearchQuery, ignoreCase = true) ||
                        it.authorName.contains(writingSearchQuery, ignoreCase = true) ||
                        it.category.contains(writingSearchQuery, ignoreCase = true)
                }.take(30)
            }
        }

        val onPickCoverPhoto: () -> Unit = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        val onGeneratePdfClick: () -> Unit = onGenerate@{
            val cleanTitle = bookTitle.trim().ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি সংকলন" }
            val cleanAuthor = authorName.trim().ifBlank {
                currentUser?.name?.takeIf { it.isNotBlank() } ?: "সাহিত্যের ইচ্ছেঘুড়ি লেখক"
            }
            if (selectedChapters.isEmpty()) {
                statusErrorText = "বই তৈরির জন্য কমপক্ষে ১টি লেখা বা অধ্যায় নির্বাচন করুন।"
                return@onGenerate
            }
            if (!accessDecision.isPaidPremiumOrAdmin && selectedChapters.size > PdfAccessPolicy.MAX_FREE_CHAPTERS) {
                showUpgradeLimitDialog = true
                statusErrorText = "ফ্রি প্ল্যানে সর্বোচ্চ ৮টি লেখা নিয়ে বই তৈরি করা যায়।"
                return@onGenerate
            }

            isBuildingPdf = true
            statusErrorText = null
            statusSuccessText = null

            val req = PdfBookBuildRequest(
                bookTitle = cleanTitle,
                subtitle = subtitle.trim(),
                authorName = cleanAuthor,
                dedication = dedication.trim(),
                preface = preface.trim(),
                chapters = selectedChapters.toList(),
                coverImageUriString = coverUriString,
                coverAspectRatio = coverAspectRatio,
                selectedFont = selectedFont
            )

            viewModel.buildSmartPdfBook(req) { res ->
                isBuildingPdf = false
                res.onSuccess { built ->
                    buildResult = built
                    previewPageIndex = 0
                    statusSuccessText = "🎉 সফলভাবে ${User.toBengaliDigits(built.totalPages.toLong())} পৃষ্ঠার A5 PDF বই তৈরি হয়েছে!"
                }.onFailure { err ->
                    statusErrorText = err.localizedMessage ?: "PDF তৈরি ব্যর্থ হয়েছে।"
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("pdf_builder_adaptive_container")
            ) {
                if (adaptiveSpec.isExpanded) {
                    // Expanded Tablet (>=840dp): Two-Pane Layout
                    // Left: Plan info, Book Metadata & Chapter Selection
                    // Right: Book Cover, Generate Button & Live PDF Page Preview
                    val leftScrollState = rememberScrollState()
                    val rightScrollState = rememberScrollState()

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .testTag("smart_pdf_book_builder_screen"),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                                .verticalScroll(leftScrollState)
                                .testTag("pdf_builder_left_pane"),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PdfBuilderMembershipCard(
                                accessDecision = accessDecision,
                                selectedChapterCount = selectedChapters.size,
                                onNavigateToPlanSelection = onNavigateToPlanSelection
                            )

                            PdfBuilderStatusBanners(
                                statusErrorText = statusErrorText,
                                statusSuccessText = statusSuccessText,
                                onDismissError = { statusErrorText = null }
                            )

                            PdfBuilderMetadataCard(
                                bookTitle = bookTitle,
                                onBookTitleChange = { bookTitle = it },
                                subtitle = subtitle,
                                onSubtitleChange = { subtitle = it },
                                authorName = authorName,
                                onAuthorNameChange = { authorName = it },
                                dedication = dedication,
                                onDedicationChange = { dedication = it },
                                preface = preface,
                                onPrefaceChange = { preface = it },
                                selectedFont = selectedFont,
                                onSelectFont = { selectedFont = it }
                            )

                            PdfBuilderSelectedChaptersCard(
                                selectedChapters = selectedChapters,
                                onAddCustomChapter = {
                                    if (!accessDecision.isPaidPremiumOrAdmin && selectedChapters.size >= PdfAccessPolicy.MAX_FREE_CHAPTERS) {
                                        showUpgradeLimitDialog = true
                                    } else {
                                        showAddCustomChapterDialog = true
                                    }
                                },
                                onMoveUp = { idx ->
                                    if (idx > 0) {
                                        val item = selectedChapters.removeAt(idx)
                                        selectedChapters.add(idx - 1, item)
                                    }
                                },
                                onMoveDown = { idx ->
                                    if (idx < selectedChapters.lastIndex) {
                                        val item = selectedChapters.removeAt(idx)
                                        selectedChapters.add(idx + 1, item)
                                    }
                                },
                                onRename = { chapterBeingRenamed = it },
                                onRemove = { idx -> selectedChapters.removeAt(idx) }
                            )

                            PdfBuilderSourcePickerCard(
                                sourcePoolTab = sourcePoolTab,
                                onSelectTab = { sourcePoolTab = it },
                                myPublishedCount = myPublishedWritings.size,
                                savedCount = savedWritings.size,
                                approvedCount = approvedWritings.size,
                                writingSearchQuery = writingSearchQuery,
                                onSearchChange = { writingSearchQuery = it },
                                activeSourceList = activeSourceList,
                                selectedChapters = selectedChapters,
                                onToggleWriting = { writing, alreadyAdded ->
                                    if (alreadyAdded) {
                                        selectedChapters.removeAll { it.sourceWritingId == writing.id }
                                    } else {
                                        tryAddChapter(
                                            PdfBookChapterInput(
                                                id = UUID.randomUUID().toString(),
                                                title = writing.title,
                                                content = writing.content,
                                                category = writing.category,
                                                authorName = writing.authorName,
                                                sourceWritingId = writing.id
                                            )
                                        )
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                                .verticalScroll(rightScrollState)
                                .testTag("pdf_builder_right_pane"),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PdfBuilderCoverCard(
                                coverAspectRatio = coverAspectRatio,
                                onSelectRatio = { coverAspectRatio = it },
                                croppedCoverPreview = croppedCoverPreview,
                                onPickPhoto = onPickCoverPhoto,
                                onRemovePhoto = {
                                    coverUriString = null
                                    croppedCoverPreview = null
                                }
                            )

                            PdfBuilderGenerateButton(
                                isBuildingPdf = isBuildingPdf,
                                onClick = onGeneratePdfClick
                            )

                            val currentBuild = buildResult
                            if (currentBuild != null) {
                                PdfBuilderGeneratedPreviewCard(
                                    currentBuild = currentBuild,
                                    renderedPreviewPageBitmap = renderedPreviewPageBitmap,
                                    previewPageIndex = previewPageIndex,
                                    isTablet = true,
                                    onPreviousPage = { if (previewPageIndex > 0) previewPageIndex-- },
                                    onNextPage = { if (previewPageIndex < currentBuild.totalPages - 1) previewPageIndex++ },
                                    onSaveToDevice = {
                                        val titleToSave = bookTitle.trim().ifBlank { "Sahityer_Iccheghuri_Book" }
                                        viewModel.savePdfBookToDevice(currentBuild.pdfFile, titleToSave) { ok, msg ->
                                            if (ok) {
                                                statusSuccessText = "ডিভাইসে সংরক্ষিত হয়েছে: $msg"
                                                Toast.makeText(context, "PDF সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                statusErrorText = msg
                                            }
                                        }
                                    },
                                    onSharePdf = {
                                        val cleanTitle = bookTitle.trim().ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি সংকলন" }
                                        val cleanAuthor = authorName.trim().ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি লেখক" }
                                        val shareIntentRes = viewModel.createSharePdfBookIntent(
                                            pdfFile = currentBuild.pdfFile,
                                            bookTitle = cleanTitle,
                                            authorName = cleanAuthor
                                        )
                                        shareIntentRes.onSuccess { intent ->
                                            try {
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                statusErrorText = "শেয়ার শিট খোলা যায়নি: ${e.localizedMessage}"
                                            }
                                        }.onFailure { err ->
                                            statusErrorText = err.localizedMessage ?: "শেয়ার করার সময় ত্রুটি ঘটেছে।"
                                        }
                                    }
                                )
                            } else {
                                PdfBuilderLivePageBlueprintCard(
                                    bookTitle = bookTitle,
                                    subtitle = subtitle,
                                    authorName = authorName,
                                    chapterCount = selectedChapters.size,
                                    selectedFont = selectedFont,
                                    croppedCoverPreview = croppedCoverPreview
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                } else {
                    // Compact Phone (<600dp) & Medium Tablet (600-839dp centered 680dp)
                    val scrollState = rememberScrollState()
                    val contentPadding = if (adaptiveSpec.isMedium) 24.dp else 16.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(contentPadding)
                            .testTag("smart_pdf_book_builder_screen"),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PdfBuilderMembershipCard(
                            accessDecision = accessDecision,
                            selectedChapterCount = selectedChapters.size,
                            onNavigateToPlanSelection = onNavigateToPlanSelection
                        )

                        PdfBuilderStatusBanners(
                            statusErrorText = statusErrorText,
                            statusSuccessText = statusSuccessText,
                            onDismissError = { statusErrorText = null }
                        )

                        PdfBuilderCoverCard(
                            coverAspectRatio = coverAspectRatio,
                            onSelectRatio = { coverAspectRatio = it },
                            croppedCoverPreview = croppedCoverPreview,
                            onPickPhoto = onPickCoverPhoto,
                            onRemovePhoto = {
                                coverUriString = null
                                croppedCoverPreview = null
                            }
                        )

                        PdfBuilderMetadataCard(
                            bookTitle = bookTitle,
                            onBookTitleChange = { bookTitle = it },
                            subtitle = subtitle,
                            onSubtitleChange = { subtitle = it },
                            authorName = authorName,
                            onAuthorNameChange = { authorName = it },
                            dedication = dedication,
                            onDedicationChange = { dedication = it },
                            preface = preface,
                            onPrefaceChange = { preface = it },
                            selectedFont = selectedFont,
                            onSelectFont = { selectedFont = it }
                        )

                        PdfBuilderSelectedChaptersCard(
                            selectedChapters = selectedChapters,
                            onAddCustomChapter = {
                                if (!accessDecision.isPaidPremiumOrAdmin && selectedChapters.size >= PdfAccessPolicy.MAX_FREE_CHAPTERS) {
                                    showUpgradeLimitDialog = true
                                } else {
                                    showAddCustomChapterDialog = true
                                }
                            },
                            onMoveUp = { idx ->
                                if (idx > 0) {
                                    val item = selectedChapters.removeAt(idx)
                                    selectedChapters.add(idx - 1, item)
                                }
                            },
                            onMoveDown = { idx ->
                                if (idx < selectedChapters.lastIndex) {
                                    val item = selectedChapters.removeAt(idx)
                                    selectedChapters.add(idx + 1, item)
                                }
                            },
                            onRename = { chapterBeingRenamed = it },
                            onRemove = { idx -> selectedChapters.removeAt(idx) }
                        )

                        PdfBuilderSourcePickerCard(
                            sourcePoolTab = sourcePoolTab,
                            onSelectTab = { sourcePoolTab = it },
                            myPublishedCount = myPublishedWritings.size,
                            savedCount = savedWritings.size,
                            approvedCount = approvedWritings.size,
                            writingSearchQuery = writingSearchQuery,
                            onSearchChange = { writingSearchQuery = it },
                            activeSourceList = activeSourceList,
                            selectedChapters = selectedChapters,
                            onToggleWriting = { writing, alreadyAdded ->
                                if (alreadyAdded) {
                                    selectedChapters.removeAll { it.sourceWritingId == writing.id }
                                } else {
                                    tryAddChapter(
                                        PdfBookChapterInput(
                                            id = UUID.randomUUID().toString(),
                                            title = writing.title,
                                            content = writing.content,
                                            category = writing.category,
                                            authorName = writing.authorName,
                                            sourceWritingId = writing.id
                                        )
                                    )
                                }
                            }
                        )

                        PdfBuilderGenerateButton(
                            isBuildingPdf = isBuildingPdf,
                            onClick = onGeneratePdfClick
                        )

                        val currentBuild = buildResult
                        if (currentBuild != null) {
                            PdfBuilderGeneratedPreviewCard(
                                currentBuild = currentBuild,
                                renderedPreviewPageBitmap = renderedPreviewPageBitmap,
                                previewPageIndex = previewPageIndex,
                                isTablet = adaptiveSpec.isTablet,
                                onPreviousPage = { if (previewPageIndex > 0) previewPageIndex-- },
                                onNextPage = { if (previewPageIndex < currentBuild.totalPages - 1) previewPageIndex++ },
                                onSaveToDevice = {
                                    val titleToSave = bookTitle.trim().ifBlank { "Sahityer_Iccheghuri_Book" }
                                    viewModel.savePdfBookToDevice(currentBuild.pdfFile, titleToSave) { ok, msg ->
                                        if (ok) {
                                            statusSuccessText = "ডিভাইসে সংরক্ষিত হয়েছে: $msg"
                                            Toast.makeText(context, "PDF সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            statusErrorText = msg
                                        }
                                    }
                                },
                                onSharePdf = {
                                    val cleanTitle = bookTitle.trim().ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি সংকলন" }
                                    val cleanAuthor = authorName.trim().ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি লেখক" }
                                    val shareIntentRes = viewModel.createSharePdfBookIntent(
                                        pdfFile = currentBuild.pdfFile,
                                        bookTitle = cleanTitle,
                                        authorName = cleanAuthor
                                    )
                                    shareIntentRes.onSuccess { intent ->
                                        try {
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            statusErrorText = "শেয়ার শিট খোলা যায়নি: ${e.localizedMessage}"
                                        }
                                    }.onFailure { err ->
                                        statusErrorText = err.localizedMessage ?: "শেয়ার করার সময় ত্রুটি ঘটেছে।"
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }
        }
    }

    // Free Plan Limit (Max 8 Writings) Upgrade Prompt Dialog
    if (showUpgradeLimitDialog) {
        AlertDialog(
            onDismissRequest = { showUpgradeLimitDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("ফ্রি প্ল্যানের সীমা (সর্বোচ্চ ৮টি লেখা)") },
            text = {
                Text(
                    "ফ্রি প্ল্যানে সর্বোচ্চ ৮টি লেখা নিয়ে PDF বই তৈরি করা যায় এবং জলছাপ (Watermark) বাধ্যতামূলক থাকে।\n\nআনলিমিটেড লেখা নিয়ে পূর্ণাঙ্গ বই তৈরি করতে আমাদের প্রিমিয়াম সদস্যপদ গ্রহণ করুন।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpgradeLimitDialog = false
                        onNavigateToPlanSelection()
                    },
                    modifier = Modifier.testTag("dialog_upgrade_premium_btn")
                ) {
                    Text("প্রিমিয়াম প্ল্যান দেখুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpgradeLimitDialog = false }) {
                    Text("ঠিক আছে")
                }
            }
        )
    }

    // Add Custom Chapter Dialog
    if (showAddCustomChapterDialog) {
        var customTitle by remember { mutableStateOf("") }
        var customCategory by remember { mutableStateOf("কবিতা") }
        var customContent by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddCustomChapterDialog = false },
            title = { Text("নতুন অধ্যায় বা লেখা যোগ করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("অধ্যায়ের শিরোনাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it },
                        label = { Text("বিভাগ (যেমন: কবিতা / গল্প)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customContent,
                        onValueChange = { customContent = it },
                        label = { Text("মূল লেখা *") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customContent.isBlank()) {
                            Toast.makeText(context, "মূল লেখা ফাঁকা রাখা যাবে না", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        tryAddChapter(
                            PdfBookChapterInput(
                                id = UUID.randomUUID().toString(),
                                title = customTitle.trim().ifBlank { "অধ্যায় ${selectedChapters.size + 1}" },
                                content = customContent,
                                category = customCategory.trim(),
                                authorName = authorName.trim()
                            )
                        )
                        showAddCustomChapterDialog = false
                    }
                ) {
                    Text("যোগ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomChapterDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Rename Chapter Title Dialog
    if (chapterBeingRenamed != null) {
        val target = chapterBeingRenamed!!
        var newTitle by remember(target) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { chapterBeingRenamed = null },
            title = { Text("অধ্যায়ের শিরোনাম পরিবর্তন") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("নতুন শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idx = selectedChapters.indexOfFirst { it.id == target.id }
                        if (idx >= 0 && newTitle.isNotBlank()) {
                            selectedChapters[idx] = selectedChapters[idx].copy(title = newTitle.trim())
                        }
                        chapterBeingRenamed = null
                    }
                ) {
                    Text("আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { chapterBeingRenamed = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun PdfBuilderMembershipCard(
    accessDecision: com.example.data.model.PdfUserAccessDecision,
    selectedChapterCount: Int,
    onNavigateToPlanSelection: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(
            1.dp,
            if (accessDecision.isPaidPremiumOrAdmin) CategoryColor5EmeraldGreen.copy(alpha = 0.45f) else CategoryColor2RoyalPurple.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (accessDecision.isPaidPremiumOrAdmin) Icons.Default.WorkspacePremium else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (accessDecision.isPaidPremiumOrAdmin) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = accessDecision.planBadgeTextBn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (accessDecision.isPaidPremiumOrAdmin) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple,
                            modifier = Modifier.testTag("pdf_builder_plan_badge")
                        )
                        Text(
                            text = accessDecision.statusReasonBn,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureBlackCardText
                        )
                    }
                }

                if (!accessDecision.isPaidPremiumOrAdmin) {
                    Button(
                        onClick = onNavigateToPlanSelection,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("pdf_builder_upgrade_btn")
                    ) {
                        Text("প্রিমিয়াম নিন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val chapterCountText = if (accessDecision.isPaidPremiumOrAdmin) {
                "নির্বাচিত লেখা: ${User.toBengaliDigits(selectedChapterCount.toLong())}টি (আনলিমিটেড)"
            } else {
                "নির্বাচিত লেখা: ${User.toBengaliDigits(selectedChapterCount.toLong())} / ${User.toBengaliDigits(PdfAccessPolicy.MAX_FREE_CHAPTERS.toLong())}টি"
            }
            Text(
                text = "$chapterCountText • জলছাপ: ${if (accessDecision.mandatoryWatermark) "সক্রিয়" else "মুক্ত (Clean PDF)"}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PureBlackCardText
            )
        }
    }
}

@Composable
private fun PdfBuilderStatusBanners(
    statusErrorText: String?,
    statusSuccessText: String?,
    onDismissError: () -> Unit
) {
    if (!statusErrorText.isNullOrBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pdf_builder_error_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusErrorText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismissError, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "বন্ধ", tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }

    if (!statusSuccessText.isNullOrBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusSuccessText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PdfBuilderCoverCard(
    coverAspectRatio: CoverAspectRatio,
    onSelectRatio: (CoverAspectRatio) -> Unit,
    croppedCoverPreview: Bitmap?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🖼️ ১. বইয়ের প্রচ্ছদ (Cover Photo) ও অনুপাত",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor2RoyalPurple
            )
            Text(
                text = "ফোন গ্যালারি থেকে প্রচ্ছদ ছবি নিন (১০০% অফলাইন প্রসেসিং; ক্লাউডে আপলোড হয় না)। PDF-এর মূল পৃষ্ঠা সর্বদা A5 Portrait থাকবে।",
                style = MaterialTheme.typography.bodySmall,
                color = PureBlackCardText
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoverAspectRatio.entries.forEach { ratio ->
                    val isSelected = coverAspectRatio == ratio
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectRatio(ratio) },
                        label = { Text(ratio.titleBn, fontSize = 12.sp) },
                        modifier = Modifier.testTag("cover_ratio_${ratio.id}")
                    )
                }
            }

            Text(
                text = coverAspectRatio.subtitleBn,
                style = MaterialTheme.typography.labelSmall,
                color = CategoryColor1Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            val coverPreviewBitmap = croppedCoverPreview
            if (coverPreviewBitmap != null) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = coverPreviewBitmap.asImageBitmap(),
                        contentDescription = "নির্বাচিত প্রচ্ছদ প্রিভিউ",
                        modifier = Modifier
                            .width(if (coverAspectRatio == CoverAspectRatio.RATIO_9_16) 160.dp else 240.dp)
                            .aspectRatio(coverAspectRatio.aspectFloat)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            .testTag("cover_cropped_preview"),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("replace_cover_photo_btn")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ছবি পরিবর্তন")
                    }

                    OutlinedButton(
                        onClick = onRemovePhoto,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remove_cover_photo_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ছবি সরান")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_cover_photo_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("গ্যালারি থেকে প্রচ্ছদ ছবি নির্বাচন করুন (ঐচ্ছিক)")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PdfBuilderMetadataCard(
    bookTitle: String,
    onBookTitleChange: (String) -> Unit,
    subtitle: String,
    onSubtitleChange: (String) -> Unit,
    authorName: String,
    onAuthorNameChange: (String) -> Unit,
    dedication: String,
    onDedicationChange: (String) -> Unit,
    preface: String,
    onPrefaceChange: (String) -> Unit,
    selectedFont: BengaliFont,
    onSelectFont: (BengaliFont) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📝 ২. বইয়ের তথ্য (Book Metadata) ও বাংলা ফন্ট",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor3SkyBlue
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = bookTitle,
                onValueChange = onBookTitleChange,
                label = { Text("বইয়ের নাম *") },
                placeholder = { Text("যেমন: মেঘের ডানায় ইচ্ছেঘুড়ি") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_book_title_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = subtitle,
                onValueChange = onSubtitleChange,
                label = { Text("সাবটাইটেল / সংকলনের ধরন (ঐচ্ছিক)") },
                placeholder = { Text("যেমন: নির্বাচিত কবিতা ও গল্প সংকলন") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_book_subtitle_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = authorName,
                onValueChange = onAuthorNameChange,
                label = { Text("লেখকের নাম *") },
                placeholder = { Text("লেখকের নাম লিখুন") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_book_author_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = dedication,
                onValueChange = onDedicationChange,
                label = { Text("উৎসর্গ (ঐচ্ছিক)") },
                placeholder = { Text("যাঁদের উদ্দেশ্যে বইটি উৎসর্গ করতে চান...") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_book_dedication_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = preface,
                onValueChange = onPrefaceChange,
                label = { Text("ভূমিকা বা প্রাককথন (ঐচ্ছিক)") },
                placeholder = { Text("বইটি সম্পর্কে আপনার প্রাককথন বা লেখকের কথা...") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_book_preface_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "বইয়ের মূল বাংলা ফন্ট নির্বাচন করুন:",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = PureBlackCardText
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BengaliFont.entries.forEach { font ->
                    FilterChip(
                        selected = selectedFont == font,
                        onClick = { onSelectFont(font) },
                        label = {
                            Text(
                                text = font.displayName,
                                fontFamily = font.asFontFamily(),
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfBuilderSelectedChaptersCard(
    selectedChapters: List<PdfBookChapterInput>,
    onAddCustomChapter: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRename: (PdfBookChapterInput) -> Unit,
    onRemove: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📑 ৩. নির্বাচিত অধ্যায় ও ক্রম বিন্যাস (${User.toBengaliDigits(selectedChapters.size.toLong())}টি)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor5EmeraldGreen
                    )
                    Text(
                        text = "অধ্যায়ের ক্রম উপরে-নিচে পরিবর্তন বা শিরোনাম সম্পাদনা করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = CategoryColor1Black
                    )
                }

                OutlinedButton(
                    onClick = onAddCustomChapter,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_custom_chapter_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন লেখা যোগ", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedChapters.isEmpty()) {
                Surface(
                    color = Color(0xFFF8F7FA),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PureWhiteCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "এখনো কোনো লেখা নির্বাচন করা হয়নি",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PureBlackCardText
                        )
                        Text(
                            text = "নিচের তালিকা থেকে বিদ্যমান সাহিত্য নির্বাচন করুন অথবা ‘নতুন লেখা যোগ’ বাটনে চাপুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = CategoryColor1Black,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedChapters.forEachIndexed { idx, ch ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8F7FA),
                            border = BorderStroke(1.dp, PureWhiteCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("selected_chapter_item_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "অধ্যায় ${User.toBengaliDigits((idx + 1).toLong())}: ${ch.title}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ch.content.replace("\n", " ").take(70) + "…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CategoryColor1Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { onMoveUp(idx) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { onMoveDown(idx) },
                                    enabled = idx < selectedChapters.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { onRename(ch) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "শিরোনাম সম্পাদনা", modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { onRemove(idx) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "সরান",
                                        tint = CategoryColor8CrimsonRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfBuilderSourcePickerCard(
    sourcePoolTab: Int,
    onSelectTab: (Int) -> Unit,
    myPublishedCount: Int,
    savedCount: Int,
    approvedCount: Int,
    writingSearchQuery: String,
    onSearchChange: (String) -> Unit,
    activeSourceList: List<Writing>,
    selectedChapters: List<PdfBookChapterInput>,
    onToggleWriting: (Writing, Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📚 ৪. অ্যাপের বিদ্যমান সাহিত্য থেকে লেখা নির্বাচন করুন",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor9DeepTeal
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "আমার লেখা ($myPublishedCount)",
                    1 to "সংরক্ষিত ($savedCount)",
                    2 to "সব সাহিত্য ($approvedCount)"
                ).forEach { (tabIdx, label) ->
                    FilterChip(
                        selected = sourcePoolTab == tabIdx,
                        onClick = { onSelectTab(tabIdx) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = writingSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("শিরোনাম বা লেখকের নাম দিয়ে খুঁজুন...") },
                colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (activeSourceList.isEmpty()) {
                Text(
                    text = "এই তালিকায় কোনো লেখা পাওয়া যায়নি।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeSourceList.forEach { writing ->
                        val alreadyAdded = selectedChapters.any { it.sourceWritingId == writing.id }
                        Surface(
                            onClick = { onToggleWriting(writing, alreadyAdded) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (alreadyAdded) Color(0xFFEDE8F5) else PureWhiteCardBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (alreadyAdded) CategoryColor2RoyalPurple else PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("source_writing_item_${writing.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = writing.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = PureBlackCardText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${writing.authorName} • ${writing.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CategoryColor1Black
                                    )
                                }

                                Text(
                                    text = if (alreadyAdded) "✓ যুক্ত" else "+ নির্বাচন",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (alreadyAdded) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfBuilderGenerateButton(
    isBuildingPdf: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isBuildingPdf,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("build_pdf_book_btn"),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (isBuildingPdf) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("A5 PDF বই তৈরি হচ্ছে...", fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("📄 A5 PDF বই তৈরি ও প্রিভিউ করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun PdfBuilderGeneratedPreviewCard(
    currentBuild: PdfBookBuildResult,
    renderedPreviewPageBitmap: Bitmap?,
    previewPageIndex: Int,
    isTablet: Boolean,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onSaveToDevice: () -> Unit,
    onSharePdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generated_pdf_preview_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📖 তৈরি হওয়া A5 PDF বইয়ের প্রিভিউ ও এক্সপোর্ট",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor2RoyalPurple
            )
            Text(
                text = "মোট পৃষ্ঠা: ${User.toBengaliDigits(currentBuild.totalPages.toLong())}টি • অধ্যায়: ${User.toBengaliDigits(currentBuild.chapterCount.toLong())}টি • আকার: A5 (${currentBuild.pageWidthPt}×${currentBuild.pageHeightPt} pt)",
                style = MaterialTheme.typography.bodySmall,
                color = PureBlackCardText
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Responsive PDF Page Bitmap Container preserving exact PDF page aspect ratio
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTablet) 12.dp else 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val pageAspectRatio = if (currentBuild.pageWidthPt > 0 && currentBuild.pageHeightPt > 0) {
                    currentBuild.pageWidthPt.toFloat() / currentBuild.pageHeightPt.toFloat()
                } else {
                    420f / 595f
                }
                val frameWidth = if (isTablet) minOf(maxWidth, 340.dp) else maxWidth
                val previewBitmap = renderedPreviewPageBitmap
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "PDF পৃষ্ঠা প্রিভিউ",
                        modifier = Modifier
                            .width(frameWidth)
                            .aspectRatio(pageAspectRatio)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(8.dp))
                            .testTag("pdf_preview_page_frame"),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(frameWidth)
                            .aspectRatio(pageAspectRatio)
                            .background(Color(0xFFF8F7FA))
                            .testTag("pdf_preview_page_frame"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onPreviousPage,
                    enabled = previewPageIndex > 0
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("পূর্ববর্তী")
                }

                Text(
                    text = "পৃষ্ঠা ${User.toBengaliDigits((previewPageIndex + 1).toLong())} / ${User.toBengaliDigits(currentBuild.totalPages.toLong())}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureBlackCardText
                )

                OutlinedButton(
                    onClick = onNextPage,
                    enabled = previewPageIndex < currentBuild.totalPages - 1
                ) {
                    Text("পরবর্তী")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onSaveToDevice,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_pdf_device_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ফোনে সেভ করুন", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_pdf_sheet_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("শেয়ার করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PdfBuilderLivePageBlueprintCard(
    bookTitle: String,
    subtitle: String,
    authorName: String,
    chapterCount: Int,
    selectedFont: BengaliFont,
    croppedCoverPreview: Bitmap?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_live_preview_placeholder_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, PureWhiteCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "📄 লাইভ পৃষ্ঠা প্রিভিউ (পোর্ট্রেট অনুপাত)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CategoryColor2RoyalPurple,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "বইয়ের নাম, লেখক ও প্রচ্ছদ অনুযায়ী তাৎক্ষণিক বিন্যাস — উপরের বাটনে ক্লিক করলে পূর্ণাঙ্গ PDF রেন্ডার হবে।",
                style = MaterialTheme.typography.labelSmall,
                color = CategoryColor1Black,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val frameWidth = minOf(maxWidth, 280.dp)
                Surface(
                    modifier = Modifier
                        .width(frameWidth)
                        .aspectRatio(420f / 595f)
                        .testTag("pdf_live_blueprint_page_frame"),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFCFBF8),
                    border = BorderStroke(1.dp, PureWhiteCardBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "সাহিত্যের ইচ্ছেঘুড়ি • স্মার্ট PDF",
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor2RoyalPurple
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val coverBmp = croppedCoverPreview
                            if (coverBmp != null) {
                                Image(
                                    bitmap = coverBmp.asImageBitmap(),
                                    contentDescription = "বইয়ের প্রচ্ছদ প্রিভিউ",
                                    modifier = Modifier
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Fit
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Text(
                                text = bookTitle.trim().ifBlank { "বইয়ের শিরোনাম" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = selectedFont.asFontFamily()
                                ),
                                color = PureBlackCardText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = subtitle.trim(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = selectedFont.asFontFamily()
                                    ),
                                    color = CategoryColor1Black,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                text = "লেখক: ${authorName.trim().ifBlank { "লেখকের নাম" }}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = selectedFont.asFontFamily()
                                ),
                                color = PureBlackCardText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "মোট অধ্যায়: ${User.toBengaliDigits(chapterCount.toLong())}টি • ফন্ট: ${selectedFont.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CategoryColor1Black
                            )
                        }
                    }
                }
            }
        }
    }
}
