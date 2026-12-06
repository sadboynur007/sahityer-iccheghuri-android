package com.example.ui.screens.questionmaker

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExamHeaderInfo
import com.example.data.model.PageDesignConfig
import com.example.data.model.PaperOrientation
import com.example.data.model.PaperPageSize
import com.example.data.model.QuestionBankSortOption
import com.example.data.model.QuestionDifficulty
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionPaperDocument
import com.example.data.model.QuestionPaperMode
import com.example.data.model.QuestionTextAlignment
import com.example.data.model.WrittenQuestionSubtype
import com.example.data.model.formatMarksBengali
import com.example.data.model.toBengaliNumber
import com.example.service.QuestionPaperPdfGenerator
import com.example.service.QuestionPaperPrintHelper
import com.example.ui.MainViewModel
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

// Pure White Studio Card & Nine-Color Accent Palette
private val QmBgPrimary = Color(0xFFF5F3F7)
private val QmCardBg = PureWhiteCardBg
private val QmSecondarySurface = Color(0xFFEDE8F5)
private val QmPrimaryAccent = CategoryColor2RoyalPurple
private val QmTextPrimary = PureBlackCardText
private val QmTextSecondary = CategoryColor1Black
private val QmSuccessGreen = CategoryColor5EmeraldGreen
private val QmWarningAmber = CategoryColor8CrimsonRed

private enum class QmStudioTab(val index: Int, val labelBn: String, val tag: String) {
    DASHBOARD(0, "ড্যাশবোর্ড", "qm_tab_dashboard"),
    PAPER_CREATOR(1, "প্রশ্নপত্র নির্মাতা", "qm_tab_creator"),
    QUESTION_BANK(2, "প্রশ্ন ব্যাংক", "qm_tab_bank"),
    MY_PAPERS(3, "আমার প্রশ্নপত্র", "qm_tab_mypapers")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuestionMakerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val manager = viewModel.questionMakerManager
    val currentUser by viewModel.currentUser.collectAsState()

    LaunchedEffect(currentUser) {
        manager.onActiveUserChanged(currentUser)
    }

    val stats by manager.dashboardStats.collectAsState()
    val workingPaper by manager.workingPaper.collectAsState()
    val personalBank by manager.personalQuestionBank.collectAsState()
    val savedPapers by manager.savedQuestionPapers.collectAsState()
    val draftPapers by manager.draftQuestionPapers.collectAsState()
    val sharedPapers by manager.sharedQuestionPapers.collectAsState()
    val canUndo by manager.canUndo.collectAsState()
    val canRedo by manager.canRedo.collectAsState()

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val pdfGenerator = remember(context) { QuestionPaperPdfGenerator(context) }
    val printHelper = remember(context) { QuestionPaperPrintHelper(context, pdfGenerator) }

    var selectedTab by remember { mutableStateOf(QmStudioTab.DASHBOARD) }
    var wizardStep by remember { mutableIntStateOf(1) } // Steps 1..5
    var previewAnswerKeyMode by remember { mutableStateOf(false) }

    // Question Builder Modal State
    var showQuestionModal by remember { mutableStateOf(false) }
    var modalEditingQuestion by remember { mutableStateOf<QuestionItem?>(null) }
    var modalTargetSectionId by remember { mutableStateOf<String?>(null) }
    var modalSaveDirectlyToBankOnly by remember { mutableStateOf(false) }

    // Section Creation Dialog State
    var showAddSectionDialog by remember { mutableStateOf(false) }
    var newSectionTitle by remember { mutableStateOf("") }
    var newSectionInstruction by remember { mutableStateOf("সকল প্রশ্নের উত্তর দাও।") }

    // Bank Picker Modal inside Step 3
    var showBankPickerModal by remember { mutableStateOf(false) }
    val selectedBankIdsForBulk = remember { mutableStateListOf<String>() }

    // Public Share Confirmation Dialog
    var paperPendingPublicShare by remember { mutableStateOf<QuestionPaperDocument?>(null) }

    // Live PDF Bitmap Preview State
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isGeneratingPreview by remember { mutableStateOf(false) }
    var previewZoomScale by remember { mutableFloatStateOf(1f) }

    BackHandler {
        when {
            showQuestionModal -> showQuestionModal = false
            showBankPickerModal -> showBankPickerModal = false
            selectedTab != QmStudioTab.DASHBOARD -> selectedTab = QmStudioTab.DASHBOARD
            else -> onBack()
        }
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun refreshLivePdfPreview(includeAnswers: Boolean = previewAnswerKeyMode) {
        scope.launch {
            isGeneratingPreview = true
            val bitmaps = withContext(Dispatchers.IO) {
                runCatching {
                    val res = pdfGenerator.generatePdfDocumentFile(
                        document = workingPaper,
                        includeAnswerKey = includeAnswers
                    )
                    res.renderedPages.ifEmpty {
                        pdfGenerator.renderPdfPagesToBitmaps(res.pdfFile, maxPages = 10, scale = 1.5f)
                    }
                }.getOrDefault(emptyList())
            }
            previewBitmaps = bitmaps
            isGeneratingPreview = false
        }
    }

    LaunchedEffect(selectedTab, wizardStep, previewAnswerKeyMode, workingPaper.updatedAt, adaptiveSpec.useTwoPaneLayout) {
        if (selectedTab == QmStudioTab.PAPER_CREATOR && (wizardStep == 5 || adaptiveSpec.useTwoPaneLayout)) {
            refreshLivePdfPreview(previewAnswerKeyMode)
        }
    }

    Scaffold(
        containerColor = QmBgPrimary,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(QmCardBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (selectedTab != QmStudioTab.DASHBOARD) {
                                selectedTab = QmStudioTab.DASHBOARD
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("qm_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = QmTextPrimary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "📚 প্রশ্ন মেকার স্টুডিও",
                            color = QmTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stats.ownerRoleLabelBn,
                            color = QmPrimaryAccent,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Undo / Redo Actions
                    IconButton(
                        onClick = {
                            if (manager.undoWorkingPaperEdit()) {
                                showMessage("পূর্বের পরিবর্তনে ফিরে যাওয়া হয়েছে (Undo)")
                            }
                        },
                        enabled = canUndo,
                        modifier = Modifier.testTag("qm_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) QmTextPrimary else QmTextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (manager.redoWorkingPaperEdit()) {
                                showMessage("পরবর্তী পরিবর্তন পুনঃস্থাপন করা হয়েছে (Redo)")
                            }
                        },
                        enabled = canRedo,
                        modifier = Modifier.testTag("qm_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (canRedo) QmTextPrimary else QmTextSecondary.copy(alpha = 0.35f)
                        )
                    }
                }

                // Studio Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QmStudioTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) QmPrimaryAccent else QmSecondarySurface,
                            modifier = Modifier
                                .clickable { selectedTab = tab }
                                .testTag(tab.tag)
                        ) {
                            Text(
                                text = tab.labelBn,
                                color = if (isSelected) Color.White else QmTextPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = QmPrimaryAccent.copy(alpha = 0.45f), thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(QmBgPrimary)
        ) {
            when (selectedTab) {
                QmStudioTab.DASHBOARD -> {
                    QuestionMakerDashboardContent(
                        stats = stats,
                        adaptiveSpec = adaptiveSpec,
                        onOpenWizardStep = { step, answerMode ->
                            previewAnswerKeyMode = answerMode
                            wizardStep = step
                            selectedTab = QmStudioTab.PAPER_CREATOR
                        },
                        onStartNewMcq = {
                            modalEditingQuestion = QuestionItem(
                                ownerUid = stats.ownerUid,
                                isMcq = true,
                                marks = 1.0,
                                className = workingPaper.examInfo.className,
                                subject = workingPaper.examInfo.subjectName,
                                chapter = workingPaper.examInfo.chapterOrTopic
                            )
                            modalSaveDirectlyToBankOnly = true
                            modalTargetSectionId = null
                            showQuestionModal = true
                        },
                        onStartNewWritten = {
                            modalEditingQuestion = QuestionItem(
                                ownerUid = stats.ownerUid,
                                isMcq = false,
                                writtenSubtype = WrittenQuestionSubtype.CREATIVE,
                                marks = 10.0,
                                answerSpaceLines = 8,
                                className = workingPaper.examInfo.className,
                                subject = workingPaper.examInfo.subjectName,
                                chapter = workingPaper.examInfo.chapterOrTopic
                            )
                            modalSaveDirectlyToBankOnly = true
                            modalTargetSectionId = null
                            showQuestionModal = true
                        },
                        onOpenBank = { selectedTab = QmStudioTab.QUESTION_BANK },
                        onOpenMyPapers = { selectedTab = QmStudioTab.MY_PAPERS },
                        onImportGuestData = {
                            val imported = manager.importGuestDataIntoActiveAccount(clearGuestAfterImport = true)
                            showMessage("অতিথি মোডের ${toBengaliNumber(imported)}টি আইটেম আপনার অ্যাকাউন্টে নিরাপদে যুক্ত হয়েছে।")
                        }
                    )
                }

                QmStudioTab.PAPER_CREATOR -> {
                    QuestionPaperWizardAndEditorContent(
                        wizardStep = wizardStep,
                        onStepChange = { wizardStep = it },
                        workingPaper = workingPaper,
                        previewAnswerKeyMode = previewAnswerKeyMode,
                        onTogglePreviewMode = {
                            previewAnswerKeyMode = it
                            refreshLivePdfPreview(it)
                        },
                        onRefreshPreview = { refreshLivePdfPreview(previewAnswerKeyMode) },
                        previewBitmaps = previewBitmaps,
                        isGeneratingPreview = isGeneratingPreview,
                        previewZoomScale = previewZoomScale,
                        onZoomChange = { previewZoomScale = it.coerceIn(0.75f, 2.25f) },
                        adaptiveSpec = adaptiveSpec,
                        onUpdateExamInfo = { manager.updateExamHeaderInfo(it) },
                        onUpdatePaperMode = { manager.updatePaperMode(it) },
                        onUpdatePageDesign = { manager.updatePageDesign(it) },
                        onApplyBoardProfile = { profile ->
                            val updatedInfo = com.example.data.model.BoardExamConfigurationEngine.applyProfileToExamHeaderInfo(
                                currentInfo = workingPaper.examInfo,
                                profile = profile,
                                isModifiedByUser = false
                            )
                            manager.updateExamHeaderInfo(updatedInfo)

                            val blueprints = profile.sectionBlueprints
                            if (blueprints.isNotEmpty()) {
                                val currentSecs = manager.workingPaper.value.sections
                                blueprints.forEachIndexed { idx, bp ->
                                    val subText = "${toBengaliNumber(bp.compulsoryQuestionsToAnswer)} × ${toBengaliNumber(bp.marksPerQuestion)} = ${toBengaliNumber(bp.sectionTotalMarks)}"
                                    if (idx < currentSecs.size) {
                                        manager.updateSectionHeader(
                                            sectionId = currentSecs[idx].id,
                                            title = bp.sectionTitle,
                                            subtitle = subText,
                                            instruction = bp.instructionBn
                                        )
                                    } else {
                                        manager.addSectionToWorkingPaper(
                                            title = bp.sectionTitle,
                                            subtitle = subText,
                                            instruction = bp.instructionBn
                                        )
                                    }
                                }
                                // Remove trailing sections ONLY if they contain zero questions (never lose existing questions)
                                val afterSecs = manager.workingPaper.value.sections
                                if (afterSecs.size > blueprints.size) {
                                    for (i in afterSecs.lastIndex downTo blueprints.size) {
                                        val extraSec = afterSecs[i]
                                        if (extraSec.questions.isEmpty()) {
                                            manager.deleteSectionFromWorkingPaper(extraSec.id)
                                        }
                                    }
                                }
                            }
                            showMessage("✅ '${profile.examinationType}' (${profile.subject}) বোর্ড কাঠামো ও বিভাগসমূহ প্রয়োগ করা হয়েছে (বিদ্যমান প্রশ্ন সুরক্ষিত)।")
                        },
                        onAddSectionClick = {
                            newSectionTitle = ""
                            newSectionInstruction = "সকল প্রশ্নের উত্তর দাও।"
                            showAddSectionDialog = true
                        },
                        onDeleteSection = { secId ->
                            if (!manager.deleteSectionFromWorkingPaper(secId)) {
                                showMessage("কমপক্ষে একটি বিভাগ থাকা আবশ্যক।")
                            }
                        },
                        onAddNewQuestionToSection = { secId, isMcq ->
                            modalEditingQuestion = QuestionItem(
                                ownerUid = stats.ownerUid,
                                isMcq = isMcq,
                                writtenSubtype = WrittenQuestionSubtype.SHORT,
                                marks = if (isMcq) 1.0 else 5.0,
                                className = workingPaper.examInfo.className,
                                subject = workingPaper.examInfo.subjectName,
                                chapter = workingPaper.examInfo.chapterOrTopic
                            )
                            modalTargetSectionId = secId
                            modalSaveDirectlyToBankOnly = false
                            showQuestionModal = true
                        },
                        onOpenBankPickerForSection = { secId ->
                            modalTargetSectionId = secId
                            selectedBankIdsForBulk.clear()
                            showBankPickerModal = true
                        },
                        onEditQuestionInPaper = { secId, q ->
                            modalEditingQuestion = q
                            modalTargetSectionId = secId
                            modalSaveDirectlyToBankOnly = false
                            showQuestionModal = true
                        },
                        onDuplicateQuestionInPaper = { secId, qId ->
                            manager.duplicateQuestionInWorkingPaper(secId, qId)
                            showMessage("প্রশ্নটি ডুপ্লিকেট করা হয়েছে।")
                        },
                        onDeleteQuestionInPaper = { secId, qId ->
                            manager.deleteQuestionFromWorkingPaper(secId, qId)
                            showMessage("প্রশ্নটি প্রশ্নপত্র থেকে সরানো হয়েছে।")
                        },
                        onMoveQuestion = { secId, qId, moveUp ->
                            manager.moveQuestionWithinSection(secId, qId, moveUp)
                        },
                        onSaveDraft = {
                            manager.saveWorkingPaperAsDraft()
                            showMessage("প্রশ্নপত্রটি ড্রাফটে সংরক্ষিত হয়েছে।")
                        },
                        onSaveFinalPaper = {
                            manager.saveWorkingPaperAsFinal()
                            showMessage("প্রশ্নপত্রটি 'আমার প্রশ্নপত্র' তালিকায় সংরক্ষিত হয়েছে।")
                        },
                        onDownloadPdf = { includeAnswers ->
                            scope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    val gen = pdfGenerator.generatePdfDocumentFile(workingPaper, includeAnswers)
                                    try {
                                        pdfGenerator.savePdfToDeviceDownloads(gen.pdfFile, gen.pdfFile.name)
                                    } finally {
                                        gen.renderedPages.forEach { bmp ->
                                            runCatching {
                                                if (!bmp.isRecycled) bmp.recycle()
                                            }
                                        }
                                    }
                                }
                                if (savedPath != null) {
                                    val label = if (includeAnswers) "উত্তরমালা (Answer Key) PDF" else "প্রশ্নপত্র PDF"
                                    showMessage("✅ $label ডাউনলোড সম্পন্ন: $savedPath")
                                } else {
                                    showMessage("পিডিএফ সংরক্ষণে ত্রুটি হয়েছে।")
                                }
                            }
                        },
                        onPrintDocument = { includeAnswers ->
                            printHelper.printQuestionPaperOrAnswerKey(
                                document = workingPaper,
                                includeAnswerKey = includeAnswers,
                                onStatusMessage = { showMessage(it) }
                            )
                        },
                        onSharePdf = { includeAnswers ->
                            scope.launch {
                                val pdfFileToShare = withContext(Dispatchers.IO) {
                                    val gen = pdfGenerator.generatePdfDocumentFile(workingPaper, includeAnswers)
                                    gen.renderedPages.forEach { bmp ->
                                        runCatching {
                                            if (!bmp.isRecycled) bmp.recycle()
                                        }
                                    }
                                    gen.pdfFile
                                }
                                val title = if (includeAnswers) {
                                    "${workingPaper.examInfo.examTitle} - উত্তরমালা (Answer Key)"
                                } else {
                                    "${workingPaper.examInfo.examTitle} - প্রশ্নপত্র"
                                }
                                pdfGenerator.sharePdfViaFileProvider(pdfFileToShare, title)
                            }
                        },
                        onResetNewPaper = {
                            manager.startNewWorkingPaper(QuestionPaperMode.MIXED)
                            wizardStep = 1
                            showMessage("নতুন প্রশ্নপত্রের টেমপ্লেট প্রস্তুত করা হয়েছে।")
                        }
                    )
                }

                QmStudioTab.QUESTION_BANK -> {
                    PersonalQuestionBankContent(
                        manager = manager,
                        personalBank = personalBank,
                        adaptiveSpec = adaptiveSpec,
                        onAddNewMcq = {
                            modalEditingQuestion = QuestionItem(
                                ownerUid = stats.ownerUid,
                                isMcq = true,
                                marks = 1.0,
                                className = workingPaper.examInfo.className,
                                subject = workingPaper.examInfo.subjectName
                            )
                            modalSaveDirectlyToBankOnly = true
                            showQuestionModal = true
                        },
                        onAddNewWritten = {
                            modalEditingQuestion = QuestionItem(
                                ownerUid = stats.ownerUid,
                                isMcq = false,
                                writtenSubtype = WrittenQuestionSubtype.SHORT,
                                marks = 5.0,
                                className = workingPaper.examInfo.className,
                                subject = workingPaper.examInfo.subjectName
                            )
                            modalSaveDirectlyToBankOnly = true
                            showQuestionModal = true
                        },
                        onEditBankQuestion = { q ->
                            modalEditingQuestion = q
                            modalSaveDirectlyToBankOnly = true
                            showQuestionModal = true
                        },
                        onDuplicateBankQuestion = { qId ->
                            manager.duplicateQuestionInBank(qId)
                            showMessage("প্রশ্ন ব্যাংকে প্রশ্নটি ডুপ্লিকেট করা হয়েছে।")
                        },
                        onDeleteBankQuestion = { qId ->
                            manager.deleteQuestionFromBank(qId)
                            showMessage("প্রশ্ন ব্যাংক থেকে প্রশ্নটি মুছে ফেলা হয়েছে (সংরক্ষিত প্রশ্নপত্র অপরিবর্তিত থাকবে)।")
                        },
                        onBulkAddToPaper = { ids ->
                            val count = manager.bulkImportFromBankToWorkingPaper(ids, targetSectionId = null)
                            showMessage("${toBengaliNumber(count)}টি প্রশ্ন বর্তমান প্রশ্নপত্রে যুক্ত করা হয়েছে।")
                            selectedTab = QmStudioTab.PAPER_CREATOR
                            wizardStep = 3
                        }
                    )
                }

                QmStudioTab.MY_PAPERS -> {
                    MySavedAndSharedPapersContent(
                        savedPapers = savedPapers,
                        draftPapers = draftPapers,
                        sharedPapers = sharedPapers,
                        adaptiveSpec = adaptiveSpec,
                        onLoadPaperIntoEditor = { paperId, fromDrafts ->
                            if (manager.loadPaperIntoWorkingEditor(paperId, fromDrafts)) {
                                selectedTab = QmStudioTab.PAPER_CREATOR
                                wizardStep = 3
                                showMessage("প্রশ্নপত্রটি এডিটরে লোড করা হয়েছে।")
                            }
                        },
                        onDuplicatePaper = { paperId ->
                            manager.duplicateSavedQuestionPaper(paperId)
                            showMessage("প্রশ্নপত্রটির কপি তৈরি করা হয়েছে।")
                        },
                        onDeletePaper = { paperId, fromDrafts ->
                            manager.deleteQuestionPaper(paperId, fromDrafts)
                            showMessage("প্রশ্নপত্রটি মুছে ফেলা হয়েছে।")
                        },
                        onRequestPublicShare = { paper ->
                            paperPendingPublicShare = paper
                        },
                        onQuickDownloadPdf = { paper, includeAnswers ->
                            scope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    val gen = pdfGenerator.generatePdfDocumentFile(paper, includeAnswers)
                                    try {
                                        pdfGenerator.savePdfToDeviceDownloads(gen.pdfFile, gen.pdfFile.name)
                                    } finally {
                                        gen.renderedPages.forEach { bmp ->
                                            runCatching {
                                                if (!bmp.isRecycled) bmp.recycle()
                                            }
                                        }
                                    }
                                }
                                if (savedPath != null) {
                                    showMessage("✅ PDF সংরক্ষিত হয়েছে: $savedPath")
                                }
                            }
                        },
                        onQuickPrintPaper = { paper, includeAnswers ->
                            printHelper.printQuestionPaperOrAnswerKey(
                                document = paper,
                                includeAnswerKey = includeAnswers,
                                onStatusMessage = { showMessage(it) }
                            )
                        }
                    )
                }
            }
        }
    }

    // Add Section Dialog
    if (showAddSectionDialog) {
        AlertDialog(
            onDismissRequest = { showAddSectionDialog = false },
            containerColor = QmCardBg,
            titleContentColor = QmTextPrimary,
            textContentColor = QmTextSecondary,
            title = { Text("নতুন বিভাগ (Section) যোগ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QmTextField(
                        value = newSectionTitle,
                        onValueChange = { newSectionTitle = it },
                        label = "বিভাগের শিরোনাম (যেমন: গ বিভাগ — সংক্ষিপ্ত প্রশ্ন)"
                    )
                    QmTextField(
                        value = newSectionInstruction,
                        onValueChange = { newSectionInstruction = it },
                        label = "বিভাগের নির্দেশনা"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        manager.addSectionToWorkingPaper(
                            title = newSectionTitle.ifBlank { "নতুন বিভাগ" },
                            instruction = newSectionInstruction
                        )
                        showAddSectionDialog = false
                        showMessage("নতুন বিভাগ যুক্ত করা হয়েছে।")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent)
                ) {
                    Text("যুক্ত করুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSectionDialog = false }) {
                    Text("বাতিল", color = QmTextSecondary)
                }
            }
        )
    }

    // Public Share Confirmation Dialog (Section 18)
    paperPendingPublicShare?.let { paperToShare ->
        AlertDialog(
            onDismissRequest = { paperPendingPublicShare = null },
            containerColor = QmCardBg,
            titleContentColor = QmTextPrimary,
            textContentColor = QmTextSecondary,
            title = { Text("প্রশ্নপত্র পাবলিক শেয়ার নিশ্চিতকরণ", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "আপনি কি '${paperToShare.examInfo.examTitle}' প্রশ্নপত্রটি কমিউনিটিতে শেয়ার করতে চান?\n\n" +
                            "🔒 নিরাপত্তা নোট: আপনার ব্যক্তিগত উত্তরমালা (Answer Key), সঠিক উত্তর ও ব্যাখ্যা স্বয়ংক্রিয়ভাবে গোপন রাখা হবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        manager.shareQuestionPaperPublicly(paperToShare.id)
                        paperPendingPublicShare = null
                        showMessage("প্রশ্নপত্রটি উত্তরমালা গোপন রেখে শেয়ার করা হয়েছে।")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent)
                ) {
                    Text("শেয়ার নিশ্চিত করুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { paperPendingPublicShare = null }) {
                    Text("বাতিল", color = QmTextSecondary)
                }
            }
        )
    }

    // Question Builder Modal (MCQ + 10 Written Subtypes)
    val editingQuestionSnapshot = modalEditingQuestion
    if (showQuestionModal && editingQuestionSnapshot != null) {
        QuestionBuilderDialog(
            initialQuestion = editingQuestionSnapshot,
            saveDirectlyToBankOnly = modalSaveDirectlyToBankOnly,
            adaptiveSpec = adaptiveSpec,
            onDismiss = { showQuestionModal = false },
            onSave = { builtQuestion, alsoSaveToBank ->
                if (modalSaveDirectlyToBankOnly) {
                    manager.saveQuestionToBank(builtQuestion)
                    showMessage("প্রশ্নটি আপনার ব্যক্তিগত প্রশ্ন ব্যাংকে সংরক্ষিত হয়েছে।")
                } else {
                    manager.addOrUpdateQuestionInWorkingPaper(
                        question = builtQuestion,
                        targetSectionId = modalTargetSectionId,
                        alsoSaveToQuestionBank = alsoSaveToBank
                    )
                    showMessage(
                        if (alsoSaveToBank) "প্রশ্নটি প্রশ্নপত্রে ও ব্যক্তিগত প্রশ্ন ব্যাংকে সংরক্ষিত হয়েছে।"
                        else "প্রশ্নটি প্রশ্নপত্রে যুক্ত করা হয়েছে।"
                    )
                }
                showQuestionModal = false
            }
        )
    }

    // Personal Question Bank Bulk Picker Modal
    if (showBankPickerModal) {
        AlertDialog(
            onDismissRequest = { showBankPickerModal = false },
            containerColor = QmCardBg,
            titleContentColor = QmTextPrimary,
            title = {
                Text(
                    "প্রশ্ন ব্যাংক থেকে প্রশ্ন নির্বাচন (${toBengaliNumber(selectedBankIdsForBulk.size)}টি নির্বাচিত)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                if (personalBank.isEmpty()) {
                    Text(
                        "আপনার ব্যক্তিগত প্রশ্ন ব্যাংকে এখনো কোনো প্রশ্ন নেই। প্রথমে প্রশ্ন তৈরি করুন।",
                        color = QmTextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(personalBank, key = { it.id }) { q ->
                            val isChecked = selectedBankIdsForBulk.contains(q.id)
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChecked) QmSecondarySurface else QmBgPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) selectedBankIdsForBulk.remove(q.id)
                                        else selectedBankIdsForBulk.add(q.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (!selectedBankIdsForBulk.contains(q.id)) selectedBankIdsForBulk.add(q.id)
                                            } else {
                                                selectedBankIdsForBulk.remove(q.id)
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = QmPrimaryAccent)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = q.questionText,
                                            color = QmTextPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (q.isMcq) "MCQ" else q.writtenSubtype.labelBn} • মান: ${formatMarksBengali(q.marks)} • ${q.subject.ifBlank { "সাধারণ" }}",
                                            color = QmTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = manager.bulkImportFromBankToWorkingPaper(
                            bankQuestionIds = selectedBankIdsForBulk.toList(),
                            targetSectionId = modalTargetSectionId
                        )
                        showBankPickerModal = false
                        showMessage("${toBengaliNumber(added)}টি প্রশ্ন প্রশ্নপত্রে যুক্ত হয়েছে।")
                    },
                    enabled = selectedBankIdsForBulk.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent)
                ) {
                    Text("প্রশ্নপত্রে যুক্ত করুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBankPickerModal = false }) {
                    Text("বন্ধ করুন", color = QmTextSecondary)
                }
            }
        )
    }
}

// =============================================================================
// TAB 0: QUESTION MAKER DASHBOARD (Section 6 & 7)
// =============================================================================

@Composable
private fun QuestionMakerDashboardContent(
    stats: com.example.data.model.QuestionMakerDashboardStats,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onOpenWizardStep: (Int, Boolean) -> Unit,
    onStartNewMcq: () -> Unit,
    onStartNewWritten: () -> Unit,
    onOpenBank: () -> Unit,
    onOpenMyPapers: () -> Unit,
    onImportGuestData: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
            .testTag("qm_adaptive_dashboard_container")
            .fillMaxHeight()
            .padding(horizontal = if (adaptiveSpec.isTablet) adaptiveSpec.horizontalPadding else 14.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = QmSecondarySurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, QmPrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📚 সর্বজনীন প্রশ্নপত্র তৈরি ও সম্পাদনা স্টুডিও",
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "শিক্ষক, শিক্ষার্থী, লেখক ও সাধারণ ব্যবহারকারী — সবার জন্য উন্মুক্ত। সম্পূর্ণ অফলাইনে MCQ ও লিখিত প্রশ্নপত্র, ব্যক্তিগত প্রশ্ন ব্যাংক, আলাদা উত্তরমালা (Answer Key) PDF এবং সরাসরি প্রিন্ট সুবিধা।",
                        color = QmTextSecondary,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenWizardStep(1, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("qm_hero_create_paper_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন প্রশ্নপত্র তৈরি", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenBank,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("qm_hero_open_bank_btn")
                        ) {
                            Text("প্রশ্ন ব্যাংক", color = QmTextPrimary)
                        }
                    }
                }
            }
        }

        // Guest-to-Account Safe Import Confirmation Banner
        if (stats.hasImportableGuestData) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, QmSuccessGreen, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "অতিথি মোডের ডেটা পাওয়া গেছে",
                                color = QmTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "লগইন করার পূর্বে আপনার ডিভাইসে তৈরি করা প্রশ্ন ও প্রশ্নপত্র কি বর্তমান অ্যাকাউন্টে যুক্ত করতে চান?",
                                color = QmTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onImportGuestData,
                            colors = ButtonDefaults.buttonColors(containerColor = QmSuccessGreen),
                            modifier = Modifier.testTag("qm_import_guest_data_btn")
                        ) {
                            Text("যুক্ত করুন", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Personal Statistics Row (Strictly Current User's Own Data — Section 7)
        item {
            Text(
                text = "📊 আপনার ব্যক্তিগত পরিসংখ্যান",
                color = QmTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (adaptiveSpec.isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalSavedPapers), labelBn = "মোট প্রশ্নপত্র")
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalMcqQuestions), labelBn = "মোট MCQ")
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalWrittenQuestions), labelBn = "লিখিত প্রশ্ন")
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalQuestionBankItems), labelBn = "প্রশ্ন ব্যাংক আইটেম")
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalDraftPapers), labelBn = "ড্রাফট প্রশ্নপত্র")
                    QmStatMiniCard(modifier = Modifier.weight(1f), valueBn = toBengaliNumber(stats.totalSharedByMe), labelBn = "শেয়ারকৃত প্রশ্নপত্র")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalSavedPapers),
                        labelBn = "মোট প্রশ্নপত্র"
                    )
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalMcqQuestions),
                        labelBn = "মোট MCQ"
                    )
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalWrittenQuestions),
                        labelBn = "লিখিত প্রশ্ন"
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalQuestionBankItems),
                        labelBn = "প্রশ্ন ব্যাংক আইটেম"
                    )
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalDraftPapers),
                        labelBn = "ড্রাফট প্রশ্নপত্র"
                    )
                    QmStatMiniCard(
                        modifier = Modifier.weight(1f),
                        valueBn = toBengaliNumber(stats.totalSharedByMe),
                        labelBn = "শেয়ারকৃত প্রশ্নপত্র"
                    )
                }
            }
        }

        // 10 Core Dashboard Modules (Section 7)
        item {
            Text(
                text = "🛠️ প্রশ্ন মেকার মডিউলসমূহ (১০টি বিভাগ)",
                color = QmTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        item {
            data class QmModuleItem(
                val title: String,
                val subtitle: String,
                val badge: String,
                val testTag: String,
                val onClick: () -> Unit
            )
            val moduleItems = listOf(
                QmModuleItem(
                    title = "১. নতুন প্রশ্নপত্র তৈরি করুন (5-Step Studio)",
                    subtitle = "প্রতিষ্ঠানের নাম, পূর্ণমান, বিভাগ ও প্রশ্ন সাজিয়ে পূর্ণাঙ্গ প্রশ্নপত্র তৈরি করুন",
                    badge = "প্রধান স্টুডিও",
                    testTag = "qm_module_create_paper",
                    onClick = { onOpenWizardStep(1, false) }
                ),
                QmModuleItem(
                    title = "২. নতুন MCQ প্রশ্ন তৈরি করুন",
                    subtitle = "৪টি অপশন (ক, খ, গ, ঘ), সঠিক উত্তর, নেগেটিভ নম্বর ও ব্যাখ্যাসহ বহুনির্বাচনি প্রশ্ন",
                    badge = "MCQ Builder",
                    testTag = "qm_module_create_mcq",
                    onClick = onStartNewMcq
                ),
                QmModuleItem(
                    title = "৩. নতুন লিখিত ও সৃজনশীল প্রশ্ন তৈরি করুন",
                    subtitle = "সৃজনশীল, সংক্ষিপ্ত, রচনামূলক, শূন্যস্থান, সত্য-মিথ্যা ও মিলকরণসহ ১০ ধরনের প্রশ্ন",
                    badge = "Written Builder",
                    testTag = "qm_module_create_written",
                    onClick = onStartNewWritten
                ),
                QmModuleItem(
                    title = "৪. ব্যক্তিগত প্রশ্ন ব্যাংক (Question Bank)",
                    subtitle = "আপনার সংরক্ষিত সকল প্রশ্ন সার্চ, ফিল্টার, সর্টিং ও যেকোনো পরীক্ষায় পুনর্ব্যবহার করুন",
                    badge = "${toBengaliNumber(stats.totalQuestionBankItems)}টি প্রশ্ন",
                    testTag = "qm_module_bank",
                    onClick = onOpenBank
                ),
                QmModuleItem(
                    title = "৫. আমার তৈরি প্রশ্নপত্র (My Question Papers)",
                    subtitle = "পূর্বে সংরক্ষিত সকল প্রশ্নপত্র দেখুন, সম্পাদনা করুন বা ডুপ্লিকেট তৈরি করুন",
                    badge = "${toBengaliNumber(stats.totalSavedPapers)}টি সংরক্ষিত",
                    testTag = "qm_module_my_papers",
                    onClick = onOpenMyPapers
                ),
                QmModuleItem(
                    title = "৬. ড্রাফট প্রশ্ন ও প্রশ্নপত্র (Drafts)",
                    subtitle = "অসমাপ্ত প্রশ্নপত্রগুলো যেখান থেকে রেখেছিলেন সেখান থেকেই পুনরায় শুরু করুন",
                    badge = "${toBengaliNumber(stats.totalDraftPapers)}টি ড্রাফট",
                    testTag = "qm_module_drafts",
                    onClick = onOpenMyPapers
                ),
                QmModuleItem(
                    title = "৭. প্রফেশনাল PDF জেনারেটর ও লাইভ প্রিভিউ",
                    subtitle = "A4, A5 ও Legal সাইজে ৫টি বাংলা ফন্টে শতভাগ অফলাইনে ঝকঝকে PDF তৈরি করুন",
                    badge = "100% Offline",
                    testTag = "qm_module_pdf_generator",
                    onClick = { onOpenWizardStep(5, false) }
                ),
                QmModuleItem(
                    title = "৮. প্রিন্ট সেন্টার (Native Print Center)",
                    subtitle = "Wi-Fi, Bluetooth, USB প্রিন্টার অথবা Save as PDF-এর মাধ্যমে সরাসরি প্রিন্ট করুন",
                    badge = "Direct Print",
                    testTag = "qm_module_print_center",
                    onClick = { onOpenWizardStep(5, false) }
                ),
                QmModuleItem(
                    title = "৯. উত্তরপত্র ও সমাধান কী (Answer Key Studio)",
                    subtitle = "সঠিক MCQ উত্তর, ব্যাখ্যা, লিখিত মডেল উত্তর ও নম্বর বণ্টনসহ আলাদা Answer Key PDF",
                    badge = "Answer Key",
                    testTag = "qm_module_answer_key",
                    onClick = { onOpenWizardStep(5, true) }
                ),
                QmModuleItem(
                    title = "১০. শেয়ারকৃত প্রশ্নপত্র (Shared Question Papers)",
                    subtitle = "উত্তরমালা গোপন রেখে অন্য শিক্ষক ও শিক্ষার্থীদের সাথে প্রশ্নপত্র শেয়ার করুন",
                    badge = "ঐচ্ছিক শেয়ার",
                    testTag = "qm_module_shared_papers",
                    onClick = onOpenMyPapers
                )
            )
            if (adaptiveSpec.isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qm_tablet_module_grid"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    moduleItems.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { modItem ->
                                Box(modifier = Modifier.weight(1f)) {
                                    QmModuleCard(
                                        title = modItem.title,
                                        subtitle = modItem.subtitle,
                                        badge = modItem.badge,
                                        onClick = modItem.onClick,
                                        testTag = modItem.testTag
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    moduleItems.forEach { modItem ->
                        QmModuleCard(
                            title = modItem.title,
                            subtitle = modItem.subtitle,
                            badge = modItem.badge,
                            onClick = modItem.onClick,
                            testTag = modItem.testTag
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun QmStatMiniCard(
    modifier: Modifier = Modifier,
    valueBn: String,
    labelBn: String
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valueBn,
                color = QmPrimaryAccent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = labelBn,
                color = QmTextSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QmModuleCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = QmSecondarySurface,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badge,
                            color = QmPrimaryAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = QmTextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// =============================================================================
// TAB 1: 5-STEP QUESTION PAPER CREATOR, EDITOR, PREVIEW & PRINT CENTER
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionPaperWizardAndEditorContent(
    wizardStep: Int,
    onStepChange: (Int) -> Unit,
    workingPaper: QuestionPaperDocument,
    previewAnswerKeyMode: Boolean,
    onTogglePreviewMode: (Boolean) -> Unit,
    onRefreshPreview: () -> Unit,
    previewBitmaps: List<Bitmap>,
    isGeneratingPreview: Boolean,
    previewZoomScale: Float,
    onZoomChange: (Float) -> Unit,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onUpdateExamInfo: (ExamHeaderInfo) -> Unit,
    onUpdatePaperMode: (QuestionPaperMode) -> Unit,
    onUpdatePageDesign: (PageDesignConfig) -> Unit,
    onApplyBoardProfile: (com.example.data.model.BoardPatternProfile) -> Unit,
    onAddSectionClick: () -> Unit,
    onDeleteSection: (String) -> Unit,
    onAddNewQuestionToSection: (String, Boolean) -> Unit,
    onOpenBankPickerForSection: (String) -> Unit,
    onEditQuestionInPaper: (String, QuestionItem) -> Unit,
    onDuplicateQuestionInPaper: (String, String) -> Unit,
    onDeleteQuestionInPaper: (String, String) -> Unit,
    onMoveQuestion: (String, String, Boolean) -> Unit,
    onSaveDraft: () -> Unit,
    onSaveFinalPaper: () -> Unit,
    onDownloadPdf: (Boolean) -> Unit,
    onPrintDocument: (Boolean) -> Unit,
    onSharePdf: (Boolean) -> Unit,
    onResetNewPaper: () -> Unit
) {
    val marksValidation = remember(workingPaper) { workingPaper.validateMarks() }
    val boardConfigState = remember(workingPaper.examInfo) {
        com.example.data.model.BoardExamConfigurationEngine.createInitialStateFromExamInfo(workingPaper.examInfo)
    }
    val boardSafetyValidation = remember(workingPaper, boardConfigState.resolvedProfile) {
        com.example.data.model.BoardExamConfigurationEngine.validatePaperBoardAndMarksSafety(
            document = workingPaper,
            referenceProfile = boardConfigState.resolvedProfile
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 5-Step Wizard Progress Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QmSecondarySurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val steps = listOf(
                1 to "১. পরীক্ষার তথ্য",
                2 to "২. প্রশ্নের ধরন",
                3 to "৩. প্রশ্ন সংযোজন",
                4 to "৪. পেজ ও ফন্ট সজ্জা",
                5 to "৫. প্রিভিউ, PDF ও প্রিন্ট"
            )
            steps.forEach { (stepNum, label) ->
                val active = wizardStep == stepNum
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) QmPrimaryAccent else QmCardBg,
                    modifier = Modifier
                        .clickable { onStepChange(stepNum) }
                        .testTag("qm_wizard_step_$stepNum")
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.White else QmTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Persistent Marks & Board Pattern Validation Banner
        Surface(
            color = if (marksValidation.isMatched) QmSuccessGreen.copy(alpha = 0.16f) else QmWarningAmber.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (marksValidation.isMatched) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (marksValidation.isMatched) QmSuccessGreen else QmWarningAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = marksValidation.statusMessageBn,
                        color = QmTextPrimary,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "প্যাটার্ন স্ট্যাটাস: ${workingPaper.examInfo.patternVerificationStatus}",
                        color = if (workingPaper.examInfo.patternVerificationStatus == com.example.data.model.BoardExamConfigurationEngine.VERIFIED_BADGE_TEXT) {
                            QmSuccessGreen
                        } else {
                            QmWarningAmber
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("qm_persistent_verification_badge")
                    )
                }
            }
        }

        // Step Body (Compact & Medium = Single-Pane; Expanded = Two-Pane Editor + Live A4 PDF Preview)
        fun androidx.compose.foundation.lazy.LazyListScope.qmWizardStepsContent(
            showInlineLivePreviewCard: Boolean
        ) {
            when (wizardStep) {
                1 -> {
                    item {
                        Step1ExamInfoSection(
                            examInfo = workingPaper.examInfo,
                            boardConfigState = boardConfigState,
                            onUpdateExamInfo = { updated ->
                                val enforced = com.example.data.model.BoardExamConfigurationEngine
                                    .enforceCustomBadgeOnManualModification(updated, boardConfigState.resolvedProfile)
                                onUpdateExamInfo(enforced)
                            },
                            onApplyBoardProfile = onApplyBoardProfile,
                            onResetNewPaper = onResetNewPaper
                        )
                    }
                }

                2 -> {
                    item {
                        Step2PaperModeSection(
                            currentMode = workingPaper.paperMode,
                            boardConfigState = boardConfigState,
                            boardSafetyValidation = boardSafetyValidation,
                            onSelectMode = onUpdatePaperMode,
                            onApplyBoardProfile = onApplyBoardProfile
                        )
                    }
                }

                3 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বিভাগ ও প্রশ্ন তালিকা (${toBengaliNumber(workingPaper.totalQuestionsCount())}টি প্রশ্ন)",
                                color = QmTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            OutlinedButton(
                                onClick = onAddSectionClick,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("qm_add_section_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("নতুন বিভাগ", color = QmTextPrimary, fontSize = 12.sp)
                            }
                        }
                    }

                    items(workingPaper.sections, key = { it.id }) { section ->
                        SectionQuestionsEditorCard(
                            section = section,
                            canDeleteSection = workingPaper.sections.size > 1,
                            onDeleteSection = { onDeleteSection(section.id) },
                            onAddMcq = { onAddNewQuestionToSection(section.id, true) },
                            onAddWritten = { onAddNewQuestionToSection(section.id, false) },
                            onPickFromBank = { onOpenBankPickerForSection(section.id) },
                            onEditQuestion = { q -> onEditQuestionInPaper(section.id, q) },
                            onDuplicateQuestion = { qId -> onDuplicateQuestionInPaper(section.id, qId) },
                            onDeleteQuestion = { qId -> onDeleteQuestionInPaper(section.id, qId) },
                            onMoveQuestion = { qId, up -> onMoveQuestion(section.id, qId, up) }
                        )
                    }
                }

                4 -> {
                    item {
                        Step4PageDesignAndMarksReviewSection(
                            pageDesign = workingPaper.pageDesign,
                            marksValidation = marksValidation,
                            onUpdatePageDesign = onUpdatePageDesign
                        )
                    }
                }

                5 -> {
                    item {
                        if (boardSafetyValidation.validationErrorsBn.isNotEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1D1D)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, QmWarningAmber, RoundedCornerShape(12.dp))
                                    .testTag("qm_step5_validation_error_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "⚠️ প্রশ্নপত্র জেনারেট ও চূড়ান্ত সংরক্ষণের পূর্বে নম্বর যাচাই ত্রুটি:",
                                        color = QmWarningAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    boardSafetyValidation.validationErrorsBn.forEach { err ->
                                        Text(
                                            text = err,
                                            color = QmTextPrimary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text(
                                        text = "প্যাটার্ন স্ট্যাটাস: ${boardSafetyValidation.effectiveVerificationBadge}",
                                        color = QmTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Step5PreviewPdfAndPrintCenterSection(
                            workingPaper = workingPaper,
                            previewAnswerKeyMode = previewAnswerKeyMode,
                            onTogglePreviewMode = onTogglePreviewMode,
                            previewBitmaps = previewBitmaps,
                            isGeneratingPreview = isGeneratingPreview,
                            previewZoomScale = previewZoomScale,
                            onZoomChange = onZoomChange,
                            onSaveDraft = onSaveDraft,
                            onSaveFinalPaper = onSaveFinalPaper,
                            onDownloadPdf = onDownloadPdf,
                            onPrintDocument = onPrintDocument,
                            onSharePdf = onSharePdf,
                            showLivePreviewCard = showInlineLivePreviewCard
                        )
                    }
                }
            }

            // Bottom Wizard Step Navigation Buttons
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (wizardStep > 1) {
                        OutlinedButton(
                            onClick = { onStepChange(wizardStep - 1) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("⬅ পূর্ববর্তী ধাপ", color = QmTextPrimary)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    if (wizardStep < 5) {
                        Button(
                            onClick = { onStepChange(wizardStep + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("qm_next_step_btn")
                        ) {
                            Text("পরবর্তী ধাপ ➡", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (adaptiveSpec.useTwoPaneLayout) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
                        .testTag("qm_expanded_two_pane")
                        .fillMaxHeight()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .testTag("qm_editor_left_pane"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        qmWizardStepsContent(showInlineLivePreviewCard = false)
                    }

                    QmExpandedLiveA4PreviewPane(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .testTag("qm_live_a4_preview_pane"),
                        workingPaper = workingPaper,
                        previewAnswerKeyMode = previewAnswerKeyMode,
                        onTogglePreviewMode = onTogglePreviewMode,
                        onRefreshPreview = onRefreshPreview,
                        previewBitmaps = previewBitmaps,
                        isGeneratingPreview = isGeneratingPreview,
                        previewZoomScale = previewZoomScale,
                        onZoomChange = onZoomChange,
                        onDownloadPdf = onDownloadPdf,
                        onPrintDocument = onPrintDocument
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .adaptiveMaxWidth(adaptiveSpec.formMaxWidth)
                        .testTag("qm_adaptive_form_container")
                        .fillMaxHeight()
                        .padding(horizontal = if (adaptiveSpec.isTablet) 20.dp else 14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    qmWizardStepsContent(showInlineLivePreviewCard = true)
                }
            }
        }
    }
}

@Composable
private fun QmExpandedLiveA4PreviewPane(
    modifier: Modifier = Modifier,
    workingPaper: QuestionPaperDocument,
    previewAnswerKeyMode: Boolean,
    onTogglePreviewMode: (Boolean) -> Unit,
    onRefreshPreview: () -> Unit,
    previewBitmaps: List<Bitmap>,
    isGeneratingPreview: Boolean,
    previewZoomScale: Float,
    onZoomChange: (Float) -> Unit,
    onDownloadPdf: (Boolean) -> Unit,
    onPrintDocument: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, QmPrimaryAccent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📄 লাইভ A4 PDF প্রিভিউ",
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${workingPaper.examInfo.subjectName.ifBlank { "বিষয়" }} • ${workingPaper.pageDesign.pageSize.name} • ${toBengaliNumber(previewBitmaps.size)} পৃষ্ঠা",
                        color = QmTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                TextButton(onClick = onRefreshPreview) {
                    Text("রিফ্রেশ", color = QmPrimaryAccent, fontSize = 12.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !previewAnswerKeyMode,
                    onClick = { onTogglePreviewMode(false) },
                    label = { Text("প্রশ্নপত্র", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QmPrimaryAccent,
                        selectedLabelColor = Color.White,
                        containerColor = QmSecondarySurface,
                        labelColor = QmTextSecondary
                    )
                )
                FilterChip(
                    selected = previewAnswerKeyMode,
                    onClick = { onTogglePreviewMode(true) },
                    label = { Text("উত্তরমালা (Answer Key)", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QmSuccessGreen,
                        selectedLabelColor = Color.White,
                        containerColor = QmSecondarySurface,
                        labelColor = QmTextSecondary
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("জুম: ${(previewZoomScale * 100).toInt()}%", color = QmTextSecondary, fontSize = 12.sp)
                TextButton(onClick = { onZoomChange(previewZoomScale - 0.25f) }) {
                    Text("➖", color = QmTextPrimary, fontSize = 12.sp)
                }
                TextButton(onClick = { onZoomChange(1.0f) }) {
                    Text("১০০%", color = QmPrimaryAccent, fontSize = 12.sp)
                }
                TextButton(onClick = { onZoomChange(previewZoomScale + 0.25f) }) {
                    Text("➕", color = QmTextPrimary, fontSize = 12.sp)
                }
            }

            if (isGeneratingPreview) {
                Surface(
                    color = QmBgPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(210f / 297f)
                        .border(1.dp, QmSecondarySurface, RoundedCornerShape(10.dp))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = QmPrimaryAccent)
                    }
                }
            } else if (previewBitmaps.isEmpty()) {
                Surface(
                    color = QmBgPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(210f / 297f)
                        .border(1.dp, QmSecondarySurface, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = QmPrimaryAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = workingPaper.examInfo.institutionName.ifBlank { "প্রতিষ্ঠানের নাম" },
                            color = QmTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${workingPaper.examInfo.examTitle.ifBlank { "পরীক্ষা" }} • পূর্ণমান: ${formatMarksBengali(workingPaper.examInfo.fullMarks)}",
                            color = QmTextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                previewBitmaps.forEachIndexed { idx, bmp ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "A4 পৃষ্ঠা ${toBengaliNumber(idx + 1)} / ${toBengaliNumber(previewBitmaps.size)}",
                            color = QmTextSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "লাইভ A4 পৃষ্ঠা প্রিভিউ ${idx + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth(previewZoomScale.coerceIn(0.75f, 1.0f))
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, QmSecondarySurface, RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDownloadPdf(previewAnswerKeyMode) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmPrimaryAccent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF সেভ", color = QmTextPrimary, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { onPrintDocument(previewAnswerKeyMode) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmPrimaryAccent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("প্রিন্ট", color = QmTextPrimary, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Step1ExamInfoSection(
    examInfo: ExamHeaderInfo,
    boardConfigState: com.example.data.model.BoardExamConfigurationState,
    onUpdateExamInfo: (ExamHeaderInfo) -> Unit,
    onApplyBoardProfile: (com.example.data.model.BoardPatternProfile) -> Unit,
    onResetNewPaper: () -> Unit
) {
    var fullMarksInput by remember(examInfo.fullMarks) {
        mutableStateOf(examInfo.fullMarks.toInt().toString())
    }
    var passMarksInput by remember(examInfo.passMarks) {
        mutableStateOf(examInfo.passMarks.toInt().toString())
    }

    val activeBoard = boardConfigState.board
    val activeClass = boardConfigState.classLevel
    val activeYear = boardConfigState.academicYear
    val activeMode = boardConfigState.examinationMode
    val activeExamType = boardConfigState.examinationType
    val activeSubject = boardConfigState.subject
    val activeMedium = boardConfigState.medium
    val resolvedProfile = boardConfigState.resolvedProfile
    val verificationEval = boardConfigState.verificationEvaluation

    val allowedClassesForBoard = remember(activeBoard) {
        com.example.data.model.BoardExamConfigurationEngine.getAllowedClassesForBoard(activeBoard)
    }
    val allowedModesForBoardAndClass = remember(activeBoard, activeClass) {
        com.example.data.model.WestBengalBoardPatternCatalog.getAllowedExaminationModes(activeBoard, activeClass)
    }
    val allowedExamsForSelection = remember(activeBoard, activeClass, activeMode) {
        com.example.data.model.WestBengalBoardPatternCatalog.getAllowedExaminationTypes(activeBoard, activeClass, activeMode)
    }
    val allowedSubjectsForClass = remember(activeClass) {
        com.example.data.model.WestBengalBoardPatternCatalog.getAllowedSubjectsForClass(activeClass)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ধাপ ১: বোর্ড কনফিগারেশন ও পরীক্ষার মূল তথ্য",
                    color = QmTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
                TextButton(onClick = onResetNewPaper) {
                    Text("নতুন ফাঁকা ফর্ম", color = QmPrimaryAccent, fontSize = 12.sp)
                }
            }

            // =================================================================
            // PHASE 4: 7-STEP WEST BENGAL BOARD CONFIGURATION HIERARCHY
            // 1. Board -> 2. Class -> 3. Academic Year -> 4. Exam Mode/Type ->
            // 5. Subject -> 6. Medium -> 7. Applicable Board Pattern & Badge
            // =================================================================
            Card(
                colors = CardDefaults.cardColors(containerColor = QmSecondarySurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, QmPrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🏛️ পশ্চিমবঙ্গ বোর্ড প্রশ্নপত্র কনফিগারেশন (Class I–XII)",
                        color = QmPrimaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    // 1. Board Selection (WBBPE, WBBSE, WBCHSE, CUSTOM)
                    Text("১. শিক্ষা পর্ষদ / বোর্ড নির্বাচন করুন:", color = QmTextSecondary, fontSize = 11.5.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.data.model.WbEducationBoard.entries.forEach { boardItem ->
                            FilterChip(
                                selected = activeBoard == boardItem,
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onBoardSelected(boardConfigState, boardItem)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text("${boardItem.shortName} (${boardItem.fullNameBn.substringBefore("(").trim()})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                ),
                                modifier = Modifier.testTag("qm_board_chip_${boardItem.id}")
                            )
                        }
                    }

                    // 2. Class Selection (Strictly filtered by Board: WBBPE I-IV, WBBSE V-X, WBCHSE XI-XII, CUSTOM I-XII)
                    Text(
                        text = "২. শ্রেণি নির্বাচন করুন (${activeBoard.shortName} অনুমোদিত শ্রেণিসমূহ):",
                        color = QmTextSecondary,
                        fontSize = 11.5.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedClassesForBoard.forEach { clsItem ->
                            FilterChip(
                                selected = activeClass == clsItem,
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onClassSelected(boardConfigState, clsItem)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text(clsItem.labelBn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                ),
                                modifier = Modifier.testTag("qm_class_chip_${clsItem.romanNumeral}")
                            )
                        }
                    }

                    // 3. Academic Year & 6. Medium Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("৩. শিক্ষাবর্ষ (Academic Year):", color = QmTextSecondary, fontSize = 11.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                com.example.data.model.WestBengalBoardPatternCatalog.SUPPORTED_ACADEMIC_YEARS.forEach { yr ->
                                    FilterChip(
                                        selected = activeYear == yr,
                                        onClick = {
                                            val nextState = com.example.data.model.BoardExamConfigurationEngine
                                                .onAcademicYearSelected(boardConfigState, yr)
                                            val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                                .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                            onUpdateExamInfo(nextInfo)
                                        },
                                        label = { Text(yr, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = QmPrimaryAccent,
                                            selectedLabelColor = Color.White,
                                            containerColor = QmCardBg,
                                            labelColor = QmTextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4a. Examination Mode (Summative / Semester / Annual / Custom)
                    Text("৪(ক). পরীক্ষা পদ্ধতি (Examination Mode):", color = QmTextSecondary, fontSize = 11.5.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedModesForBoardAndClass.forEach { modeItem ->
                            FilterChip(
                                selected = activeMode == modeItem,
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onExaminationModeSelected(boardConfigState, modeItem)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text(modeItem.labelBn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    // 4b. Valid Examination Types from WestBengalBoardPatternCatalog
                    Text("৪(খ). বোর্ড অনুমোদিত পরীক্ষার ধরন (Examination Type):", color = QmTextSecondary, fontSize = 11.5.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedExamsForSelection.forEach { examTypeItem ->
                            FilterChip(
                                selected = activeExamType == examTypeItem,
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onExaminationTypeSelected(boardConfigState, examTypeItem)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text(examTypeItem, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    // 5. Subject Selection (Strictly filtered by Class)
                    Text("৫. বিষয় নির্বাচন করুন (${activeClass.labelBn}):", color = QmTextSecondary, fontSize = 11.5.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedSubjectsForClass.forEach { subjItem ->
                            FilterChip(
                                selected = activeSubject.equals(subjItem, ignoreCase = true),
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onSubjectSelected(boardConfigState, subjItem)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text(subjItem, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmSuccessGreen,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    // 6. Medium Selection
                    Text("৬. প্রশ্নপত্রের মাধ্যম (Medium):", color = QmTextSecondary, fontSize = 11.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.example.data.model.WestBengalBoardPatternCatalog.SUPPORTED_MEDIUMS.forEach { med ->
                            FilterChip(
                                selected = activeMedium == med,
                                onClick = {
                                    val nextState = com.example.data.model.BoardExamConfigurationEngine
                                        .onMediumSelected(boardConfigState, med)
                                    val nextInfo = com.example.data.model.BoardExamConfigurationEngine
                                        .applyProfileToExamHeaderInfo(examInfo, nextState.resolvedProfile)
                                    onUpdateExamInfo(nextInfo)
                                },
                                label = { Text(med, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmCardBg,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = QmCardBg, thickness = 1.dp)

                    // 7. Applicable Board Pattern Summary & Mandatory Verification Badge
                    Text(
                        text = "৭. প্রযোজ্য বোর্ড প্যাটার্ন ও নম্বর বণ্টন সারসংক্ষেপ:",
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )

                    val isVerifiedFramework = verificationEval.effectiveStatus == com.example.data.model.PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK
                    Surface(
                        color = if (isVerifiedFramework) QmSuccessGreen.copy(alpha = 0.18f) else QmWarningAmber.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qm_step1_verification_badge_box")
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = verificationEval.badgeLabel,
                                color = if (isVerifiedFramework) QmSuccessGreen else QmWarningAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = verificationEval.badgeDescriptionBn,
                                color = QmTextPrimary,
                                fontSize = 11.sp
                            )
                            if (resolvedProfile.sourceReference.isNotBlank()) {
                                Text(
                                    text = "উৎস: ${resolvedProfile.sourceReference}",
                                    color = QmTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "• পূর্ণমান (Total Marks): ${toBengaliNumber(resolvedProfile.totalMarks)} | সময়: ${resolvedProfile.durationText}",
                        color = QmTextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• পরীক্ষা পদ্ধতি: ${resolvedProfile.examinationMode.labelBn}",
                        color = QmTextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "• বিভাগওয়ারী নম্বর বণ্টন: ${resolvedProfile.marksDistributionSummaryBn}",
                        color = QmPrimaryAccent,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "• অনুমোদিত প্রশ্নের ধরন: ${resolvedProfile.allowedQuestionTypes.joinToString(", ")}",
                        color = QmTextSecondary,
                        fontSize = 11.sp
                    )

                    if (verificationEval.requiresCustomFallback) {
                        Text(
                            text = verificationEval.warningOrGuidanceBn,
                            color = QmWarningAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = { onApplyBoardProfile(resolvedProfile) },
                        colors = ButtonDefaults.buttonColors(containerColor = QmSuccessGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qm_apply_board_profile_btn")
                    ) {
                        Text(
                            text = "✅ এই বোর্ড প্যাটার্ন ও বিভাগসমূহ প্রয়োগ করুন (${toBengaliNumber(resolvedProfile.sectionBlueprints.size)}টি বিভাগ)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            QmTextField(
                value = examInfo.institutionName,
                onValueChange = { onUpdateExamInfo(examInfo.copy(institutionName = it)) },
                label = "প্রতিষ্ঠান / স্কুল / কলেজ / কোচিংয়ের নাম",
                tag = "qm_institution_input"
            )

            QmTextField(
                value = examInfo.examTitle,
                onValueChange = { onUpdateExamInfo(examInfo.copy(examTitle = it)) },
                label = "পরীক্ষার নাম (যেমন: বার্ষিক পরীক্ষা - ২০২৬)",
                tag = "qm_exam_title_input"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.className,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(className = it)) },
                    label = "শ্রেণি / বিভাগ"
                )
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.subjectName,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(subjectName = it)) },
                    label = "বিষয়"
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.subjectCode,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(subjectCode = it)) },
                    label = "বিষয় কোড (ঐচ্ছিক)"
                )
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.setCode,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(setCode = it)) },
                    label = "প্রশ্ন সেট কোড (ক/খ/গ)"
                )
            }

            QmTextField(
                value = examInfo.chapterOrTopic,
                onValueChange = { onUpdateExamInfo(examInfo.copy(chapterOrTopic = it)) },
                label = "অধ্যায় / টপিক (ঐচ্ছিক)"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.examDate,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(examDate = it)) },
                    label = "তারিখ"
                )
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = examInfo.durationText,
                    onValueChange = { onUpdateExamInfo(examInfo.copy(durationText = it)) },
                    label = "পূর্ণ সময় (যেমন: ২ ঘণ্টা)"
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = fullMarksInput,
                    onValueChange = { raw ->
                        fullMarksInput = raw
                        val parsed = raw.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onUpdateExamInfo(examInfo.copy(fullMarks = parsed))
                        }
                    },
                    label = "পূর্ণমান (Full Marks — পরিবর্তন করলে Custom হবে)",
                    keyboardType = KeyboardType.Number,
                    tag = "qm_full_marks_input"
                )
                QmTextField(
                    modifier = Modifier.weight(1f),
                    value = passMarksInput,
                    onValueChange = { raw ->
                        passMarksInput = raw
                        val parsed = raw.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            onUpdateExamInfo(examInfo.copy(passMarks = parsed))
                        }
                    },
                    label = "পাস নম্বর (ঐচ্ছিক)",
                    keyboardType = KeyboardType.Number
                )
            }

            QmTextField(
                value = examInfo.generalInstructions,
                onValueChange = { onUpdateExamInfo(examInfo.copy(generalInstructions = it)) },
                label = "সাধারণ নির্দেশাবলি (Instructions)",
                singleLine = false
            )

            QmTextField(
                value = examInfo.institutionLogoUrl,
                onValueChange = { onUpdateExamInfo(examInfo.copy(institutionLogoUrl = it)) },
                label = "প্রতিষ্ঠানের লোগো HTTPS URL (ঐচ্ছিক)"
            )

            Text(
                text = "প্রশ্নপত্রের হেডারে পরীক্ষার্থীর তথ্যের ঘর:",
                color = QmTextSecondary,
                fontSize = 12.sp
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QmCheckboxChip(
                    checked = examInfo.showCandidateNameBox,
                    label = "পরীক্ষার্থীর নাম",
                    onCheckedChange = { onUpdateExamInfo(examInfo.copy(showCandidateNameBox = it)) }
                )
                QmCheckboxChip(
                    checked = examInfo.showRollNumberBox,
                    label = "রোল নম্বর",
                    onCheckedChange = { onUpdateExamInfo(examInfo.copy(showRollNumberBox = it)) }
                )
                QmCheckboxChip(
                    checked = examInfo.showRegistrationBox,
                    label = "রেজিস্ট্রেশন নম্বর",
                    onCheckedChange = { onUpdateExamInfo(examInfo.copy(showRegistrationBox = it)) }
                )
                QmCheckboxChip(
                    checked = examInfo.showSectionShiftBox,
                    label = "শাখা / শিফট",
                    onCheckedChange = { onUpdateExamInfo(examInfo.copy(showSectionShiftBox = it)) }
                )
            }
        }
    }
}

@Composable
private fun Step2PaperModeSection(
    currentMode: QuestionPaperMode,
    boardConfigState: com.example.data.model.BoardExamConfigurationState,
    boardSafetyValidation: com.example.data.model.PaperBoardSafetyValidationResult,
    onSelectMode: (QuestionPaperMode) -> Unit,
    onApplyBoardProfile: (com.example.data.model.BoardPatternProfile) -> Unit
) {
    val profile = boardConfigState.resolvedProfile
    val eval = boardConfigState.verificationEvaluation

    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ধাপ ২: প্রশ্নপত্রের মোড ও বোর্ড বিভাগীয় ব্লুপ্রিন্ট",
                color = QmTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )
            QuestionPaperMode.entries.forEach { mode ->
                val isSelected = currentMode == mode
                Surface(
                    color = if (isSelected) QmSecondarySurface else QmBgPrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) QmPrimaryAccent else QmSecondarySurface,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectMode(mode) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = mode.labelBn,
                            color = if (isSelected) QmPrimaryAccent else QmTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mode.descriptionBn,
                            color = QmTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = QmSecondarySurface, thickness = 1.dp)

            // Detailed Board Section Blueprints & Optional Question Verification
            Text(
                text = "📋 নির্বাচিত বোর্ড প্রোফাইলের বিভাগওয়ারী নম্বর ও বিকল্প প্রশ্নের হিসাব:",
                color = QmPrimaryAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
            Text(
                text = "বোর্ড: ${profile.board} • ${profile.classLevel} • ${profile.subject} • পূর্ণমান: ${toBengaliNumber(profile.totalMarks)} • সময়: ${profile.durationText}",
                color = QmTextPrimary,
                fontSize = 12.sp
            )
            Text(
                text = "স্ট্যাটাস: ${eval.badgeLabel}",
                color = if (eval.effectiveStatus == com.example.data.model.PatternVerificationStatus.VERIFIED_BOARD_FRAMEWORK) QmSuccessGreen else QmWarningAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            )

            profile.sectionBlueprints.forEach { bp ->
                Surface(
                    color = QmBgPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${bp.sectionTitle} — [${toBengaliNumber(bp.compulsoryQuestionsToAnswer)} × ${toBengaliNumber(bp.marksPerQuestion)} = ${toBengaliNumber(bp.sectionTotalMarks)} নম্বর]",
                            color = QmTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "প্রশ্নের ধরন: ${bp.questionTypeLabelBn} | মোট প্রদত্ত প্রশ্ন: ${toBengaliNumber(bp.totalQuestionsGiven)}টি (উত্তর দিতে হবে: ${toBengaliNumber(bp.compulsoryQuestionsToAnswer)}টি, অতিরিক্ত বিকল্প: ${toBengaliNumber(bp.optionalExtraQuestions)}টি)",
                            color = QmTextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "নির্দেশনা: ${bp.instructionBn}",
                            color = QmPrimaryAccent,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Button(
                onClick = { onApplyBoardProfile(profile) },
                colors = ButtonDefaults.buttonColors(containerColor = QmSuccessGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "প্রশ্নপত্রে এই বিভাগীয় কাঠামো বসান (বিদ্যমান প্রশ্ন অক্ষুণ্ণ রেখে)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionQuestionsEditorCard(
    section: com.example.data.model.QuestionSection,
    canDeleteSection: Boolean,
    onDeleteSection: () -> Unit,
    onAddMcq: () -> Unit,
    onAddWritten: () -> Unit,
    onPickFromBank: () -> Unit,
    onEditQuestion: (QuestionItem) -> Unit,
    onDuplicateQuestion: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onMoveQuestion: (String, Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.title,
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "প্রশ্ন সংখ্যা: ${toBengaliNumber(section.questions.size)}টি • বিভাগীয় নম্বর: ${formatMarksBengali(section.sectionTotalMarks())}",
                        color = QmPrimaryAccent,
                        fontSize = 12.sp
                    )
                }
                if (canDeleteSection) {
                    IconButton(onClick = onDeleteSection) {
                        Icon(Icons.Default.Delete, contentDescription = "বিভাগ মুছুন", tint = QmTextSecondary)
                    }
                }
            }

            // Add Question Action Buttons
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddMcq,
                    colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("qm_sec_add_mcq_${section.id}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন MCQ", fontSize = 12.sp)
                }
                Button(
                    onClick = onAddWritten,
                    colors = ButtonDefaults.buttonColors(containerColor = QmSecondarySurface),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("qm_sec_add_written_${section.id}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন লিখিত প্রশ্ন", fontSize = 12.sp, color = QmTextPrimary)
                }
                OutlinedButton(
                    onClick = onPickFromBank,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("qm_sec_pick_bank_${section.id}")
                ) {
                    Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmPrimaryAccent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("প্রশ্ন ব্যাংক থেকে নির্বাচন", fontSize = 12.sp, color = QmTextPrimary)
                }
            }

            if (section.questions.isEmpty()) {
                Surface(
                    color = QmBgPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "এই বিভাগে এখনো কোনো প্রশ্ন যোগ করা হয়নি। উপরের বাটন থেকে নতুন প্রশ্ন তৈরি করুন অথবা ব্যক্তিগত প্রশ্ন ব্যাংক থেকে বেছে নিন।",
                        color = QmTextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                section.questions.forEachIndexed { idx, q ->
                    Surface(
                        color = QmBgPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${toBengaliNumber(idx + 1)}. ",
                                    color = QmPrimaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    if (q.stimulusText.isNotBlank()) {
                                        Text(
                                            text = "উদ্দীপক: ${q.stimulusText}",
                                            color = QmTextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = q.questionText,
                                        color = QmTextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp
                                    )
                                    if (q.isMcq) {
                                        val opts = q.normalizedOptions()
                                        Text(
                                            text = "(ক) ${opts[0]}   (খ) ${opts[1]}   (গ) ${opts[2]}   (ঘ) ${opts[3]}",
                                            color = QmTextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = "${q.writtenSubtype.labelBn} • কঠিনতা: ${q.difficulty.labelBn}",
                                            color = QmTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Surface(
                                    color = QmSecondarySurface,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "[${formatMarksBengali(q.marks)}]",
                                        color = QmTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { onMoveQuestion(q.id, true) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "উপরে নিন", tint = QmTextSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onMoveQuestion(q.id, false) },
                                    enabled = idx < section.questions.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "নিচে নিন", tint = QmTextSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onEditQuestion(q) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = QmPrimaryAccent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onDuplicateQuestion(q.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "ডুপ্লিকেট", tint = QmTextSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteQuestion(q.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Step4PageDesignAndMarksReviewSection(
    pageDesign: PageDesignConfig,
    marksValidation: com.example.data.model.MarksValidationSummary,
    onUpdatePageDesign: (PageDesignConfig) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QmCardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ধাপ ৪: পেজ সেটআপ, বাংলা টাইপোগ্রাফি ও নম্বর যাচাই",
                color = QmTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )

            // Section-by-Section Marks Breakdown Table
            Surface(
                color = QmBgPrimary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "🧮 বিভাগওয়ারী নম্বর বণ্টন ও যাচাই",
                        color = QmPrimaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    marksValidation.sectionSubtotals.forEach { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${sub.sectionTitle} (${toBengaliNumber(sub.questionCount)}টি প্রশ্ন)",
                                color = QmTextSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${formatMarksBengali(sub.subtotalMarks)} নম্বর",
                                color = QmTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = QmSecondarySurface, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = marksValidation.statusMessageBn,
                        color = if (marksValidation.isMatched) QmSuccessGreen else QmWarningAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }

            // Bengali Font Selection (5 Bundled Fonts)
            Text("বাংলা ফন্ট নির্বাচন করুন:", color = QmTextSecondary, fontSize = 12.5.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BengaliFont.entries.forEach { font ->
                    FilterChip(
                        selected = pageDesign.fontId == font.id,
                        onClick = { onUpdatePageDesign(pageDesign.copy(fontId = font.id)) },
                        label = { Text(font.displayName, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QmPrimaryAccent,
                            selectedLabelColor = Color.White,
                            containerColor = QmSecondarySurface,
                            labelColor = QmTextSecondary
                        )
                    )
                }
            }

            // Page Size Selection (A4, A5, Legal)
            Text("কাগজের মাপ (Page Size):", color = QmTextSecondary, fontSize = 12.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaperPageSize.entries.forEach { size ->
                    FilterChip(
                        selected = pageDesign.pageSize == size,
                        onClick = { onUpdatePageDesign(pageDesign.copy(pageSize = size)) },
                        label = { Text(size.labelBn, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QmPrimaryAccent,
                            selectedLabelColor = Color.White,
                            containerColor = QmSecondarySurface,
                            labelColor = QmTextSecondary
                        )
                    )
                }
            }

            // Page Orientation (Portrait / Landscape)
            Text("পৃষ্ঠার দিক (Orientation):", color = QmTextSecondary, fontSize = 12.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaperOrientation.entries.forEach { orient ->
                    FilterChip(
                        selected = pageDesign.orientation == orient,
                        onClick = { onUpdatePageDesign(pageDesign.copy(orientation = orient)) },
                        label = { Text(orient.labelBn, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QmPrimaryAccent,
                            selectedLabelColor = Color.White,
                            containerColor = QmSecondarySurface,
                            labelColor = QmTextSecondary
                        )
                    )
                }
            }

            // Font Size & Spacing Sliders
            Text(
                text = "প্রশ্নের ফন্ট সাইজ: ${toBengaliNumber(pageDesign.questionTextSizeSp.toInt())} pt",
                color = QmTextPrimary,
                fontSize = 12.5.sp
            )
            Slider(
                value = pageDesign.questionTextSizeSp,
                onValueChange = {
                    onUpdatePageDesign(
                        pageDesign.copy(
                            questionTextSizeSp = it,
                            optionTextSizeSp = (it - 0.5f).coerceAtLeast(8.5f)
                        )
                    )
                },
                valueRange = 9f..16f,
                colors = SliderDefaults.colors(thumbColor = QmPrimaryAccent, activeTrackColor = QmPrimaryAccent)
            )

            Text(
                text = "লাইন স্পেসিং: ${String.format("%.2f", pageDesign.lineSpacingMultiplier)}x  |  মার্জিন: ${toBengaliNumber(pageDesign.marginLeftMm)} মি.মি.",
                color = QmTextPrimary,
                fontSize = 12.5.sp
            )
            Slider(
                value = pageDesign.marginLeftMm.toFloat(),
                onValueChange = {
                    val mm = it.toInt().coerceIn(8, 28)
                    onUpdatePageDesign(
                        pageDesign.copy(
                            marginTopMm = mm,
                            marginBottomMm = mm,
                            marginLeftMm = mm,
                            marginRightMm = mm
                        )
                    )
                },
                valueRange = 8f..28f,
                colors = SliderDefaults.colors(thumbColor = QmPrimaryAccent, activeTrackColor = QmPrimaryAccent)
            )

            // Layout Checkboxes
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QmCheckboxChip(
                    checked = pageDesign.twoColumnMcqOptions,
                    label = "২-কলামে MCQ অপশন",
                    onCheckedChange = { onUpdatePageDesign(pageDesign.copy(twoColumnMcqOptions = it)) }
                )
                QmCheckboxChip(
                    checked = pageDesign.showPageNumbers,
                    label = "পৃষ্ঠা নম্বর",
                    onCheckedChange = { onUpdatePageDesign(pageDesign.copy(showPageNumbers = it)) }
                )
                QmCheckboxChip(
                    checked = pageDesign.showPageBorder,
                    label = "পৃষ্ঠার চারপাশে বর্ডার",
                    onCheckedChange = { onUpdatePageDesign(pageDesign.copy(showPageBorder = it)) }
                )
                QmCheckboxChip(
                    checked = pageDesign.showSectionDividers,
                    label = "বিভাগ বিভাজক বক্স",
                    onCheckedChange = { onUpdatePageDesign(pageDesign.copy(showSectionDividers = it)) }
                )
            }

            QmTextField(
                value = pageDesign.watermarkText,
                onValueChange = { onUpdatePageDesign(pageDesign.copy(watermarkText = it)) },
                label = "জলছাপ / Watermark টেক্সট (ঐচ্ছিক)"
            )
            QmTextField(
                value = pageDesign.footerText,
                onValueChange = { onUpdatePageDesign(pageDesign.copy(footerText = it)) },
                label = "পৃষ্ঠার নিচের ফুটার নোট (ঐচ্ছিক)"
            )
        }
    }
}

@Composable
private fun Step5PreviewPdfAndPrintCenterSection(
    workingPaper: QuestionPaperDocument,
    previewAnswerKeyMode: Boolean,
    onTogglePreviewMode: (Boolean) -> Unit,
    previewBitmaps: List<Bitmap>,
    isGeneratingPreview: Boolean,
    previewZoomScale: Float,
    onZoomChange: (Float) -> Unit,
    onSaveDraft: () -> Unit,
    onSaveFinalPaper: () -> Unit,
    onDownloadPdf: (Boolean) -> Unit,
    onPrintDocument: (Boolean) -> Unit,
    onSharePdf: (Boolean) -> Unit,
    showLivePreviewCard: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Save Draft & Save Final Paper Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = QmCardBg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ধাপ ৫: সংরক্ষণ, লাইভ পেজ প্রিভিউ, PDF ও প্রিন্ট সেন্টার",
                    color = QmTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveDraft,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_save_draft_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmTextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ড্রাফট সেভ", color = QmTextPrimary)
                    }
                    Button(
                        onClick = onSaveFinalPaper,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_save_final_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = QmSuccessGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("প্রশ্নপত্র চূড়ান্ত সেভ", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6 Mandatory Print & PDF Actions (Section 15 & 16)
        Card(
            colors = CardDefaults.cardColors(containerColor = QmCardBg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "🖨️ পিডিএফ ডাউনলোড, সরাসরি প্রিন্ট ও শেয়ার সেন্টার",
                    color = QmPrimaryAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Text(
                    text = "প্রশ্নপত্রের PDF-এ উত্তর গোপন থাকবে এবং উত্তরমালা (Answer Key) PDF-এ সঠিক উত্তর, ব্যাখ্যা ও সমাধান সংযুক্ত থাকবে।",
                    color = QmTextSecondary,
                    fontSize = 11.5.sp
                )

                // Row 1: Question Paper PDF & Print
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDownloadPdf(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_download_question_pdf_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("প্রশ্নপত্র PDF ডাউনলোড", fontSize = 11.5.sp)
                    }
                    Button(
                        onClick = { onPrintDocument(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_print_question_paper_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = QmSecondarySurface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("প্রশ্নপত্র প্রিন্ট", fontSize = 11.5.sp, color = QmTextPrimary)
                    }
                }

                // Row 2: Answer Key PDF & Print
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDownloadPdf(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_download_answer_key_pdf_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("উত্তরমালা PDF ডাউনলোড", fontSize = 11.5.sp)
                    }
                    Button(
                        onClick = { onPrintDocument(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_print_answer_key_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = QmSecondarySurface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("উত্তরমালা প্রিন্ট", fontSize = 11.5.sp, color = QmTextPrimary)
                    }
                }

                // Row 3: Share Question Paper & Share Answer Key
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onSharePdf(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_share_question_pdf_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmTextPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("প্রশ্নপত্র শেয়ার", fontSize = 11.5.sp, color = QmTextPrimary)
                    }
                    OutlinedButton(
                        onClick = { onSharePdf(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qm_share_answer_key_pdf_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = QmSuccessGreen)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("উত্তরমালা শেয়ার", fontSize = 11.5.sp, color = QmTextPrimary)
                    }
                }
            }
        }

        if (showLivePreviewCard) {
        // Live Page Preview Card (Question Paper vs Answer Key Toggle)
        Card(
            colors = CardDefaults.cardColors(containerColor = QmCardBg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📄 লাইভ পেজ প্রিভিউ (${toBengaliNumber(previewBitmaps.size)} পৃষ্ঠা)",
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !previewAnswerKeyMode,
                            onClick = { onTogglePreviewMode(false) },
                            label = { Text("প্রশ্নপত্র", fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QmPrimaryAccent,
                                selectedLabelColor = Color.White,
                                containerColor = QmSecondarySurface,
                                labelColor = QmTextSecondary
                            )
                        )
                        FilterChip(
                            selected = previewAnswerKeyMode,
                            onClick = { onTogglePreviewMode(true) },
                            label = { Text("উত্তরমালা (Answer Key)", fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QmSuccessGreen,
                                selectedLabelColor = Color.White,
                                containerColor = QmSecondarySurface,
                                labelColor = QmTextSecondary
                            )
                        )
                    }
                }

                // Zoom Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("জুম: ${(previewZoomScale * 100).toInt()}%", color = QmTextSecondary, fontSize = 12.sp)
                    TextButton(onClick = { onZoomChange(previewZoomScale - 0.25f) }) {
                        Text("➖ কমান", color = QmTextPrimary, fontSize = 12.sp)
                    }
                    TextButton(onClick = { onZoomChange(1.0f) }) {
                        Text("১০০%", color = QmPrimaryAccent, fontSize = 12.sp)
                    }
                    TextButton(onClick = { onZoomChange(previewZoomScale + 0.25f) }) {
                        Text("➕ বাড়ান", color = QmTextPrimary, fontSize = 12.sp)
                    }
                }

                if (isGeneratingPreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = QmPrimaryAccent)
                    }
                } else if (previewBitmaps.isEmpty()) {
                    Text(
                        text = "প্রিভিউ লোড হচ্ছে...",
                        color = QmTextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    previewBitmaps.forEachIndexed { idx, bmp ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "পৃষ্ঠা ${toBengaliNumber(idx + 1)} / ${toBengaliNumber(previewBitmaps.size)}",
                                color = QmTextSecondary,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "পৃষ্ঠা প্রিভিউ ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth(previewZoomScale.coerceIn(0.75f, 1.0f))
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, QmSecondarySurface, RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
        }
    }
}

// =============================================================================
// TAB 2: PERSONAL QUESTION BANK (Section 11)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalQuestionBankContent(
    manager: com.example.data.repository.QuestionMakerManager,
    personalBank: List<QuestionItem>,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onAddNewMcq: () -> Unit,
    onAddNewWritten: () -> Unit,
    onEditBankQuestion: (QuestionItem) -> Unit,
    onDuplicateBankQuestion: (String) -> Unit,
    onDeleteBankQuestion: (String) -> Unit,
    onBulkAddToPaper: (List<String>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var difficultyFilter by remember { mutableStateOf<QuestionDifficulty?>(null) }
    var sortOption by remember { mutableStateOf(QuestionBankSortOption.NEWEST) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filteredItems = remember(personalBank, searchQuery, typeFilter, difficultyFilter, sortOption) {
        manager.filterAndSortQuestionBank(
            searchQuery = searchQuery,
            typeFilter = typeFilter,
            difficultyFilter = difficultyFilter,
            sortOption = sortOption
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
            .testTag("qm_adaptive_bank_container")
            .fillMaxHeight()
            .padding(horizontal = if (adaptiveSpec.isTablet) adaptiveSpec.horizontalPadding else 14.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = QmCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "🏦 আমার ব্যক্তিগত প্রশ্ন ব্যাংক (${toBengaliNumber(personalBank.size)}টি প্রশ্ন)",
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onAddNewMcq,
                            colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qm_bank_new_mcq_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নতুন MCQ যোগ", fontSize = 12.sp)
                        }
                        Button(
                            onClick = onAddNewWritten,
                            colors = ButtonDefaults.buttonColors(containerColor = QmSecondarySurface),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qm_bank_new_written_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নতুন লিখিত যোগ", fontSize = 12.sp, color = QmTextPrimary)
                        }
                    }

                    QmTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "🔍 প্রশ্ন, বিষয়, শ্রেণি বা অধ্যায় দিয়ে খুঁজুন...",
                        tag = "qm_bank_search_input"
                    )

                    // Type & Difficulty Filters
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL" to "সকল ধরন", "MCQ" to "শুধু MCQ", "WRITTEN" to "শুধু লিখিত").forEach { (key, label) ->
                            FilterChip(
                                selected = typeFilter == key,
                                onClick = { typeFilter = key },
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmSecondarySurface,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                        QuestionDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = difficultyFilter == diff,
                                onClick = { difficultyFilter = if (difficultyFilter == diff) null else diff },
                                label = { Text(diff.labelBn, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmSecondarySurface,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    // Sort Options
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestionBankSortOption.entries.forEach { opt ->
                            FilterChip(
                                selected = sortOption == opt,
                                onClick = { sortOption = opt },
                                label = { Text(opt.labelBn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmSecondarySurface,
                                    selectedLabelColor = QmPrimaryAccent,
                                    containerColor = QmBgPrimary,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }

                    if (selectedIds.isNotEmpty()) {
                        Button(
                            onClick = {
                                val toImport = selectedIds.toList()
                                selectedIds.clear()
                                onBulkAddToPaper(toImport)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QmSuccessGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qm_bank_bulk_import_btn")
                        ) {
                            Text(
                                text = "নির্বাচিত ${toBengaliNumber(selectedIds.size)}টি প্রশ্ন বর্তমান প্রশ্নপত্রে যুক্ত করুন",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = QmCardBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "কোনো প্রশ্ন পাওয়া যায়নি। উপরের বাটন থেকে আপনার ব্যক্তিগত প্রশ্ন ব্যাংকে প্রশ্ন যোগ করুন।",
                        color = QmTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else if (adaptiveSpec.isExpanded) {
            items(filteredItems.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowQuestions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowQuestions.forEach { q ->
                        val isSelected = selectedIds.contains(q.id)
                        Box(modifier = Modifier.weight(1f)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = QmCardBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    if (!selectedIds.contains(q.id)) selectedIds.add(q.id)
                                                } else {
                                                    selectedIds.remove(q.id)
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = QmPrimaryAccent)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = q.questionText,
                                                color = QmTextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            if (q.isMcq) {
                                                val opts = q.normalizedOptions()
                                                Text(
                                                    text = "(ক) ${opts[0]}  (খ) ${opts[1]}  (গ) ${opts[2]}  (ঘ) ${opts[3]}",
                                                    color = QmTextSecondary,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = "সঠিক উত্তর: (${q.correctOptionBengaliLabel()}) • মান: ${formatMarksBengali(q.marks)}",
                                                    color = QmSuccessGreen,
                                                    fontSize = 11.5.sp
                                                )
                                            } else {
                                                Text(
                                                    text = "${q.writtenSubtype.labelBn} • মান: ${formatMarksBengali(q.marks)}",
                                                    color = QmPrimaryAccent,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            Text(
                                                text = "শ্রেণি: ${q.className.ifBlank { "-" }} | বিষয়: ${q.subject.ifBlank { "-" }} | অধ্যায়: ${q.chapter.ifBlank { "-" }} | স্তর: ${q.difficulty.labelBn}",
                                                color = QmTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { onBulkAddToPaper(listOf(q.id)) }) {
                                            Text("+ প্রশ্নপত্রে নিন", color = QmSuccessGreen, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = { onEditBankQuestion(q) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = QmPrimaryAccent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDuplicateBankQuestion(q.id) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "ডুপ্লিকেট", tint = QmTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteBankQuestion(q.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (rowQuestions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { q ->
                val isSelected = selectedIds.contains(q.id)
                Card(
                    colors = CardDefaults.cardColors(containerColor = QmCardBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!selectedIds.contains(q.id)) selectedIds.add(q.id)
                                    } else {
                                        selectedIds.remove(q.id)
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = QmPrimaryAccent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = q.questionText,
                                    color = QmTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                if (q.isMcq) {
                                    val opts = q.normalizedOptions()
                                    Text(
                                        text = "(ক) ${opts[0]}  (খ) ${opts[1]}  (গ) ${opts[2]}  (ঘ) ${opts[3]}",
                                        color = QmTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "সঠিক উত্তর: (${q.correctOptionBengaliLabel()}) • মান: ${formatMarksBengali(q.marks)}",
                                        color = QmSuccessGreen,
                                        fontSize = 11.5.sp
                                    )
                                } else {
                                    Text(
                                        text = "${q.writtenSubtype.labelBn} • মান: ${formatMarksBengali(q.marks)}",
                                        color = QmPrimaryAccent,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Text(
                                    text = "শ্রেণি: ${q.className.ifBlank { "-" }} | বিষয়: ${q.subject.ifBlank { "-" }} | অধ্যায়: ${q.chapter.ifBlank { "-" }} | স্তর: ${q.difficulty.labelBn}",
                                    color = QmTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onBulkAddToPaper(listOf(q.id)) }) {
                                Text("+ প্রশ্নপত্রে নিন", color = QmSuccessGreen, fontSize = 12.sp)
                            }
                            IconButton(onClick = { onEditBankQuestion(q) }) {
                                Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = QmPrimaryAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDuplicateBankQuestion(q.id) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "ডুপ্লিকেট", tint = QmTextSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteBankQuestion(q.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

// =============================================================================
// TAB 3: MY SAVED QUESTION PAPERS, DRAFTS & OPTIONAL SHARED PAPERS
// =============================================================================

@Composable
private fun MySavedAndSharedPapersContent(
    savedPapers: List<QuestionPaperDocument>,
    draftPapers: List<QuestionPaperDocument>,
    sharedPapers: List<QuestionPaperDocument>,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onLoadPaperIntoEditor: (String, Boolean) -> Unit,
    onDuplicatePaper: (String) -> Unit,
    onDeletePaper: (String, Boolean) -> Unit,
    onRequestPublicShare: (QuestionPaperDocument) -> Unit,
    onQuickDownloadPdf: (QuestionPaperDocument, Boolean) -> Unit,
    onQuickPrintPaper: (QuestionPaperDocument, Boolean) -> Unit
) {
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Saved, 1 = Drafts, 2 = Shared

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .adaptiveMaxWidth(adaptiveSpec.dashboardMaxWidth)
            .testTag("qm_adaptive_mypapers_container")
            .fillMaxHeight()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "সংরক্ষিত (${toBengaliNumber(savedPapers.size)})",
                1 to "ড্রাফট (${toBengaliNumber(draftPapers.size)})",
                2 to "শেয়ারকৃত (${toBengaliNumber(sharedPapers.size)})"
            ).forEach { (idx, title) ->
                FilterChip(
                    selected = activeSubTab == idx,
                    onClick = { activeSubTab = idx },
                    label = { Text(title, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QmPrimaryAccent,
                        selectedLabelColor = Color.White,
                        containerColor = QmSecondarySurface,
                        labelColor = QmTextSecondary
                    )
                )
            }
        }

        val currentList = when (activeSubTab) {
            0 -> savedPapers
            1 -> draftPapers
            else -> sharedPapers
        }

        @Composable
        fun SavedPaperCard(paper: QuestionPaperDocument, modifier: Modifier = Modifier) {
            Card(
                colors = CardDefaults.cardColors(containerColor = QmCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = paper.examInfo.examTitle.ifBlank { "প্রশ্নপত্র" },
                        color = QmTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${paper.examInfo.institutionName.ifBlank { "ব্যক্তিগত প্রশ্নপত্র" }} • ${paper.examInfo.className} • ${paper.examInfo.subjectName}",
                        color = QmTextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "পূর্ণমান: ${formatMarksBengali(paper.examInfo.fullMarks)} • মোট প্রশ্ন: ${toBengaliNumber(paper.totalQuestionsCount())}টি (MCQ: ${toBengaliNumber(paper.mcqCount())}, লিখিত: ${toBengaliNumber(paper.writtenCount())})",
                        color = QmPrimaryAccent,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeSubTab != 2) {
                            OutlinedButton(
                                onClick = { onLoadPaperIntoEditor(paper.id, activeSubTab == 1) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("এডিটরে খুলুন", color = QmTextPrimary, fontSize = 11.5.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = { onQuickDownloadPdf(paper, false) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("প্রশ্নপত্র PDF", color = QmTextPrimary, fontSize = 11.5.sp)
                        }
                        if (activeSubTab != 2) {
                            OutlinedButton(
                                onClick = { onQuickDownloadPdf(paper, true) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("উত্তরমালা PDF", color = QmSuccessGreen, fontSize = 11.5.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = { onQuickPrintPaper(paper, false) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("প্রিন্ট", color = QmTextPrimary, fontSize = 11.5.sp)
                        }
                        if (activeSubTab == 0) {
                            OutlinedButton(
                                onClick = { onDuplicatePaper(paper.id) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("কপি", color = QmTextSecondary, fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = { onRequestPublicShare(paper) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("শেয়ার", color = QmPrimaryAccent, fontSize = 11.5.sp)
                            }
                        }
                        if (activeSubTab != 2) {
                            IconButton(onClick = { onDeletePaper(paper.id, activeSubTab == 1) }) {
                                Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }

        if (currentList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "এই তালিকায় এখনো কোনো প্রশ্নপত্র নেই।",
                    color = QmTextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (adaptiveSpec.isExpanded) {
                    items(currentList.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowPapers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowPapers.forEach { paper ->
                                SavedPaperCard(paper = paper, modifier = Modifier.weight(1f))
                            }
                            if (rowPapers.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(currentList, key = { it.id }) { paper ->
                        SavedPaperCard(paper = paper)
                    }
                }
            }
        }
    }
    }
}

// =============================================================================
// QUESTION BUILDER DIALOG (MCQ + 10 WRITTEN SUBTYPES — Section 9 & 10)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionBuilderDialog(
    initialQuestion: QuestionItem,
    saveDirectlyToBankOnly: Boolean,
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onDismiss: () -> Unit,
    onSave: (QuestionItem, Boolean) -> Unit
) {
    var isMcq by remember { mutableStateOf(initialQuestion.isMcq) }
    var writtenSubtype by remember { mutableStateOf(initialQuestion.writtenSubtype) }
    var questionText by remember { mutableStateOf(initialQuestion.questionText) }
    var stimulusText by remember { mutableStateOf(initialQuestion.stimulusText) }
    var imageUrl by remember { mutableStateOf(initialQuestion.imageUrl) }

    val normOpts = initialQuestion.normalizedOptions()
    var optA by remember { mutableStateOf(normOpts[0]) }
    var optB by remember { mutableStateOf(normOpts[1]) }
    var optC by remember { mutableStateOf(normOpts[2]) }
    var optD by remember { mutableStateOf(normOpts[3]) }
    var correctAnswer by remember { mutableStateOf(initialQuestion.correctAnswer.ifBlank { "A" }) }

    var marksInput by remember { mutableStateOf(initialQuestion.marks.toString()) }
    var negativeMarksInput by remember { mutableStateOf(initialQuestion.negativeMarks.toString()) }
    var answerSpaceLinesInput by remember { mutableStateOf(initialQuestion.answerSpaceLines.toString()) }

    var className by remember { mutableStateOf(initialQuestion.className) }
    var subject by remember { mutableStateOf(initialQuestion.subject) }
    var chapter by remember { mutableStateOf(initialQuestion.chapter) }
    var specialInstruction by remember { mutableStateOf(initialQuestion.specialInstruction) }
    var subjectTemplateId by remember { mutableStateOf(initialQuestion.subjectTemplateId) }
    var subjectSubcategory by remember { mutableStateOf(initialQuestion.subjectSubcategory) }
    var difficulty by remember { mutableStateOf(initialQuestion.difficulty) }
    var explanation by remember { mutableStateOf(initialQuestion.explanation) }
    var modelAnswer by remember { mutableStateOf(initialQuestion.modelAnswer) }
    var alsoSaveToBank by remember { mutableStateOf(true) }

    val resolvedClassLevel = remember(className) {
        com.example.data.model.SubjectQuestionTemplateCatalog.resolveClassLevel(className)
    }
    val availableTemplates = remember(subject, resolvedClassLevel) {
        com.example.data.model.SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass(
            rawSubject = subject,
            classLevel = resolvedClassLevel
        )
    }
    val applicableWrittenSubtypes = remember(subject, resolvedClassLevel) {
        com.example.data.model.SubjectQuestionTemplateCatalog.getApplicableWrittenSubtypes(
            rawSubject = subject,
            classLevel = resolvedClassLevel
        )
    }
    val activeTemplate = remember(subjectTemplateId, subject, resolvedClassLevel) {
        com.example.data.model.SubjectQuestionTemplateCatalog.validateTemplateForSubjectAndClass(
            templateId = subjectTemplateId,
            rawSubject = subject,
            classLevel = resolvedClassLevel
        )
    }

    // Automatically reset inapplicable template or writtenSubtype when Subject or Class changes
    LaunchedEffect(subject, resolvedClassLevel) {
        if (subjectTemplateId.isNotBlank() && activeTemplate == null) {
            subjectTemplateId = ""
            subjectSubcategory = ""
        }
        if (!isMcq && writtenSubtype !in applicableWrittenSubtypes && applicableWrittenSubtypes.isNotEmpty()) {
            writtenSubtype = applicableWrittenSubtypes.first()
            answerSpaceLinesInput = writtenSubtype.defaultAnswerLines.toString()
        }
    }

    val isMathOrScience = remember(subject, subjectTemplateId) {
        com.example.data.model.SubjectQuestionTemplateCatalog.isMathOrScienceSubject(subject, subjectTemplateId)
    }
    var showSymbolToolbar by remember(isMathOrScience) { mutableStateOf(isMathOrScience) }
    var activeSymbolCategory by remember {
        mutableStateOf(com.example.data.model.SymbolCategory.MATH_SYMBOLS)
    }
    var symbolTargetField by remember { mutableIntStateOf(0) } // 0 = মূল প্রশ্ন, 1 = উদ্দীপক, 2 = নমুনা উত্তর

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (adaptiveSpec.isTablet) Modifier.widthIn(max = 640.dp) else Modifier,
        containerColor = QmCardBg,
        titleContentColor = QmTextPrimary,
        title = {
            Text(
                text = if (isMcq) "📝 বহুনির্বাচনি (MCQ) প্রশ্ন নির্মাতা" else "✍️ লিখিত ও সৃজনশীল প্রশ্ন নির্মাতা",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (adaptiveSpec.isTablet) {
                            Modifier.heightIn(min = 430.dp, max = 540.dp)
                        } else {
                            Modifier.height(430.dp)
                        }
                    )
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Switch between MCQ and Written
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isMcq,
                        onClick = { isMcq = true },
                        label = { Text("MCQ প্রশ্ন") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QmPrimaryAccent,
                            selectedLabelColor = Color.White,
                            containerColor = QmSecondarySurface,
                            labelColor = QmTextSecondary
                        )
                    )
                    FilterChip(
                        selected = !isMcq,
                        onClick = { isMcq = false },
                        label = { Text("লিখিত প্রশ্ন (${toBengaliNumber(applicableWrittenSubtypes.size)} ধরন)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QmPrimaryAccent,
                            selectedLabelColor = Color.White,
                            containerColor = QmSecondarySurface,
                            labelColor = QmTextSecondary
                        )
                    )
                }

                // Quick Subject & Class Filter Selector (Phase 3 Subject-Wise Templates)
                Text("বিষয় নির্বাচন করুন (বিষয়ভিত্তিক টেমপ্লেট ও টুলবার সক্রিয় হবে):", color = QmTextSecondary, fontSize = 11.5.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.data.model.SubjectQuestionTemplateCatalog.getAllSupportedSubjects().forEach { subjItem ->
                        val isSelectedSubj = com.example.data.model.SubjectQuestionTemplateCatalog.normalizeSubjectKey(subject) == subjItem
                        FilterChip(
                            selected = isSelectedSubj,
                            onClick = { subject = subjItem },
                            label = { Text(subjItem, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QmPrimaryAccent,
                                selectedLabelColor = Color.White,
                                containerColor = QmSecondarySurface,
                                labelColor = QmTextSecondary
                            )
                        )
                    }
                }

                if (availableTemplates.isNotEmpty()) {
                    Text(
                        text = "বিষয়ভিত্তিক প্রশ্নের কাঠামো (${availableTemplates.first().subjectNameBn}${resolvedClassLevel?.let { " • ${it.labelBn}" } ?: ""}):",
                        color = QmPrimaryAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableTemplates.forEach { tmpl ->
                            val selected = subjectTemplateId == tmpl.templateId
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    subjectTemplateId = tmpl.templateId
                                    subjectSubcategory = tmpl.subcategoryNameBn
                                    if (!isMcq) {
                                        writtenSubtype = tmpl.defaultWrittenSubtype
                                        marksInput = tmpl.defaultMarks.toString()
                                        answerSpaceLinesInput = tmpl.defaultAnswerLines.toString()
                                    }
                                    if (specialInstruction.isBlank()) {
                                        specialInstruction = tmpl.defaultInstructionBn
                                    }
                                    if (questionText.isBlank()) {
                                        questionText = tmpl.sampleStarterPrompt
                                    }
                                    if (tmpl.requiresMathScienceToolbar) {
                                        showSymbolToolbar = true
                                    }
                                },
                                label = { Text(tmpl.subcategoryNameBn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmSuccessGreen,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmSecondarySurface,
                                    labelColor = QmTextPrimary
                                )
                            )
                        }
                    }

                    activeTemplate?.let { tmpl ->
                        Surface(
                            color = QmSecondarySurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "📌 বোর্ড ফরম্যাটিং নিয়ম: ${tmpl.formattingRuleBn}",
                                    color = QmTextPrimary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "নির্দেশিকা: ${tmpl.defaultInstructionBn}",
                                    color = QmTextSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }

                // Written Question Subtypes dynamically filtered by Class & Subject
                if (!isMcq) {
                    Text(
                        text = "লিখিত প্রশ্নের ধরন (${toBengaliNumber(applicableWrittenSubtypes.size)}টি অনুমোদিত ক্যাটাগরি):",
                        color = QmTextSecondary,
                        fontSize = 12.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        applicableWrittenSubtypes.forEach { subtype ->
                            FilterChip(
                                selected = writtenSubtype == subtype,
                                onClick = {
                                    writtenSubtype = subtype
                                    answerSpaceLinesInput = subtype.defaultAnswerLines.toString()
                                },
                                label = { Text(subtype.labelBn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmPrimaryAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmSecondarySurface,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }
                }

                // Mathematical & Scientific Symbol Toolbar (Phase 3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🧮 গাণিতিক, জ্যামিতিক ও বৈজ্ঞানিক চিহ্ন টুলবার",
                        color = if (isMathOrScience) QmSuccessGreen else QmTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = { showSymbolToolbar = !showSymbolToolbar },
                        modifier = Modifier.testTag("qm_toggle_symbol_toolbar_btn")
                    ) {
                        Text(
                            text = if (showSymbolToolbar) "আড়াল করুন" else "চিহ্ন টুলবার খুলুন",
                            color = QmPrimaryAccent,
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (showSymbolToolbar) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = QmSecondarySurface),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "মূল প্রশ্নে বসান",
                                    1 to "উদ্দীপকে বসান",
                                    2 to "নমুনা উত্তরে বসান"
                                ).forEach { (idx, label) ->
                                    FilterChip(
                                        selected = symbolTargetField == idx,
                                        onClick = { symbolTargetField = idx },
                                        label = { Text(label, fontSize = 10.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = QmPrimaryAccent,
                                            selectedLabelColor = Color.White,
                                            containerColor = QmCardBg,
                                            labelColor = QmTextSecondary
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.example.data.model.SymbolCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = activeSymbolCategory == cat,
                                        onClick = { activeSymbolCategory = cat },
                                        label = { Text(cat.labelBn, fontSize = 10.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = QmSuccessGreen,
                                            selectedLabelColor = Color.White,
                                            containerColor = QmCardBg,
                                            labelColor = QmTextSecondary
                                        )
                                    )
                                }
                            }

                            val symbols = remember(activeSymbolCategory) {
                                com.example.data.model.MathAndScienceFormatter.getAllSymbolsByCategory(activeSymbolCategory)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                symbols.forEach { item ->
                                    Surface(
                                        color = QmCardBg,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clickable {
                                            when (symbolTargetField) {
                                                1 -> stimulusText = com.example.data.model.MathAndScienceFormatter
                                                    .insertSymbolPreservingBengaliUnicode(stimulusText, item.symbol)
                                                2 -> modelAnswer = com.example.data.model.MathAndScienceFormatter
                                                    .insertSymbolPreservingBengaliUnicode(modelAnswer, item.symbol)
                                                else -> questionText = com.example.data.model.MathAndScienceFormatter
                                                    .insertSymbolPreservingBengaliUnicode(questionText, item.symbol)
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = item.symbol,
                                            color = QmTextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                QmTextField(
                    value = stimulusText,
                    onValueChange = { stimulusText = it },
                    label = "উদ্দীপক / অনুচ্ছেদ (ঐচ্ছিক)",
                    singleLine = false
                )

                QmTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = "মূল প্রশ্ন লিখুন *",
                    singleLine = false,
                    tag = "qm_modal_question_text"
                )

                if (isMcq) {
                    QmTextField(value = optA, onValueChange = { optA = it }, label = "অপশন (ক / A)", tag = "qm_modal_opt_a")
                    QmTextField(value = optB, onValueChange = { optB = it }, label = "অপশন (খ / B)", tag = "qm_modal_opt_b")
                    QmTextField(value = optC, onValueChange = { optC = it }, label = "অপশন (গ / C)", tag = "qm_modal_opt_c")
                    QmTextField(value = optD, onValueChange = { optD = it }, label = "অপশন (ঘ / D)", tag = "qm_modal_opt_d")

                    Text("সঠিক উত্তর নির্বাচন করুন (প্রশ্নপত্রে গোপন থাকবে, শুধু Answer Key-তে দেখাবে):", color = QmSuccessGreen, fontSize = 11.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A" to "ক (A)", "B" to "খ (B)", "C" to "গ (C)", "D" to "ঘ (D)").forEach { (code, label) ->
                            FilterChip(
                                selected = correctAnswer.equals(code, ignoreCase = true),
                                onClick = { correctAnswer = code },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QmSuccessGreen,
                                    selectedLabelColor = Color.White,
                                    containerColor = QmSecondarySurface,
                                    labelColor = QmTextSecondary
                                )
                            )
                        }
                    }
                } else {
                    QmTextField(
                        value = modelAnswer,
                        onValueChange = { modelAnswer = it },
                        label = "নমুনা উত্তর / সমাধান নির্দেশিকা (শুধুমাত্র Answer Key PDF-এ থাকবে)",
                        singleLine = false
                    )
                    QmTextField(
                        value = answerSpaceLinesInput,
                        onValueChange = { answerSpaceLinesInput = it },
                        label = "প্রশ্নপত্রে উত্তর লেখার জন্য ফাঁকা লাইনের সংখ্যা (০ = লাইন ছাড়া)",
                        keyboardType = KeyboardType.Number
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QmTextField(
                        modifier = Modifier.weight(1f),
                        value = marksInput,
                        onValueChange = { marksInput = it },
                        label = "নম্বর (Marks)",
                        keyboardType = KeyboardType.Number
                    )
                    if (isMcq) {
                        QmTextField(
                            modifier = Modifier.weight(1f),
                            value = negativeMarksInput,
                            onValueChange = { negativeMarksInput = it },
                            label = "নেগেটিভ নম্বর (ঐচ্ছিক)",
                            keyboardType = KeyboardType.Number
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QmTextField(
                        modifier = Modifier.weight(1f),
                        value = className,
                        onValueChange = { className = it },
                        label = "শ্রেণি"
                    )
                    QmTextField(
                        modifier = Modifier.weight(1f),
                        value = subject,
                        onValueChange = { subject = it },
                        label = "বিষয়"
                    )
                }

                QmTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = "অধ্যায় / টপিক"
                )

                QmTextField(
                    value = specialInstruction,
                    onValueChange = { specialInstruction = it },
                    label = "বিশেষ নির্দেশিকা (ঐচ্ছিক — যেমন: যেকোনো ১টি / চিত্রসহ)",
                    singleLine = false
                )

                Text("কঠিনতার স্তর (Difficulty):", color = QmTextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestionDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            label = { Text(diff.labelBn, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QmPrimaryAccent,
                                selectedLabelColor = Color.White,
                                containerColor = QmSecondarySurface,
                                labelColor = QmTextSecondary
                            )
                        )
                    }
                }

                QmTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = "ব্যাখ্যা / রেফারেন্স নোট (ঐচ্ছিক — Answer Key-তে যুক্ত হবে)",
                    singleLine = false
                )

                QmTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = "প্রশ্নের চিত্রের HTTPS URL (ঐচ্ছিক)"
                )

                if (!saveDirectlyToBankOnly) {
                    QmCheckboxChip(
                        checked = alsoSaveToBank,
                        label = "একই সাথে আমার ব্যক্তিগত প্রশ্ন ব্যাংকেও সংরক্ষণ করুন",
                        onCheckedChange = { alsoSaveToBank = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanQ = initialQuestion.copy(
                        isMcq = isMcq,
                        writtenSubtype = writtenSubtype,
                        questionText = questionText.trim().ifBlank { "নমুনা প্রশ্ন" },
                        stimulusText = stimulusText.trim(),
                        imageUrl = imageUrl.trim(),
                        options = listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim()),
                        correctAnswer = correctAnswer,
                        marks = marksInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0,
                        negativeMarks = negativeMarksInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        answerSpaceLines = answerSpaceLinesInput.toIntOrNull()?.coerceIn(0, 30) ?: 0,
                        className = className.trim(),
                        subject = subject.trim(),
                        chapter = chapter.trim(),
                        specialInstruction = specialInstruction.trim(),
                        subjectTemplateId = subjectTemplateId.trim(),
                        subjectSubcategory = subjectSubcategory.trim(),
                        difficulty = difficulty,
                        explanation = explanation.trim(),
                        modelAnswer = modelAnswer.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                    onSave(cleanQ, alsoSaveToBank)
                },
                colors = ButtonDefaults.buttonColors(containerColor = QmPrimaryAccent),
                modifier = Modifier.testTag("qm_modal_save_question_btn")
            ) {
                Text("সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = QmTextSecondary)
            }
        }
    )
}

@Composable
private fun QmTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    tag: String? = null
) {
    val mod = if (tag != null) modifier.fillMaxWidth().testTag(tag) else modifier.fillMaxWidth()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
            focusedAccentColor = QmPrimaryAccent
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = mod
    )
}

@Composable
private fun QmCheckboxChip(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = QmPrimaryAccent)
        )
        Text(text = label, color = QmTextPrimary, fontSize = 12.sp)
    }
}
