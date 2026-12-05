package com.example.ui.screens.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import com.example.service.ZenAudioReaderManager
import com.example.ui.MainViewModel
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.widgets.ZenAudioListenToggleChip
import com.example.ui.widgets.ZenAudioReaderPanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassicReaderScreen(
    literatureId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToArchive: () -> Unit = {}
) {
    val allLiterature by viewModel.allFeaturedLiterature.collectAsState(initial = emptyList())
    val literature = allLiterature.find { it.id == literatureId }
    
    val allAuthors by viewModel.allFeaturedAuthors.collectAsState(initial = emptyList())
    val author = allAuthors.find { it.id == literature?.authorId }

    val selectedBengaliFont by viewModel.selectedBengaliFont.collectAsState()
    var showFontMenu by remember { mutableStateOf(false) }

    var fontSize by remember { mutableStateOf(18f) }
    var showFontSizeMenu by remember { mutableStateOf(false) }
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val context = LocalContext.current
    val zenAudioManager = remember(literatureId) { ZenAudioReaderManager(context) }
    DisposableEffect(literatureId) {
        onDispose {
            zenAudioManager.release()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(literature?.title ?: "পড়ুন") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    // Font Selection Action & Dropdown
                    Box {
                        IconButton(onClick = { showFontMenu = true }) {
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

                    IconButton(onClick = { showFontSizeMenu = !showFontSizeMenu }) {
                        Icon(imageVector = Icons.Default.FormatSize, contentDescription = "ফন্ট সাইজ")
                    }
                    if (showFontSizeMenu) {
                        DropdownMenu(
                            expanded = showFontSizeMenu,
                            onDismissRequest = { showFontSizeMenu = false }
                        ) {
                            DropdownMenuItem(text = { Text("ছোট (Small)") }, onClick = { fontSize = 14f; showFontSizeMenu = false })
                            DropdownMenuItem(text = { Text("মাঝারি (Medium)") }, onClick = { fontSize = 18f; showFontSizeMenu = false })
                            DropdownMenuItem(text = { Text("বড় (Large)") }, onClick = { fontSize = 22f; showFontSizeMenu = false })
                            DropdownMenuItem(text = { Text("অনেক বড় (Extra Large)") }, onClick = { fontSize = 26f; showFontSizeMenu = false })
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { paddingValues ->
        if (literature == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("লেখাটি পাওয়া যায়নি।")
            }
        } else {
            ClassicReaderAdaptiveContainer(
                adaptiveSpec = adaptiveSpec,
                paddingValues = paddingValues
            ) {
                // Title
                Text(
                    text = literature.title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = PureBlackCardText
                    ),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                // Author Info (Photo + Name)
                if (author != null) {
                    val fallbackRes = com.example.ui.screens.home.getPoetFallbackDrawable(author.id, author.name)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                    ) {
                        com.example.ui.screens.home.AuthorProfileImage(
                            photoUrl = author.photoUrl,
                            authorName = author.name,
                            fallbackRes = fallbackRes,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                Text(
                    text = literature.authorName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                ZenAudioListenToggleChip(manager = zenAudioManager)

                Spacer(modifier = Modifier.height(12.dp))

                ZenAudioReaderPanel(
                    manager = zenAudioManager,
                    onPlayOrResumeRequested = {
                        zenAudioManager.playOrResumeFeaturedLiterature(literature)
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // FEATURE 01: 45-Second Daily Reading Streak Session Tracker
                com.example.ui.widgets.ReadingStreakSessionBar(
                    storyId = "classic_${literature.id}"
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Divider
                HorizontalDivider(
                    modifier = Modifier.width(100.dp),
                    color = CategoryColor2RoyalPurple.copy(alpha = 0.4f),
                    thickness = 2.dp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // FEATURE 02: Selectable & Highlightable Content with Notes & Quote Card
                com.example.ui.widgets.HighlightableSelectableReaderText(
                    storyId = "classic_${literature.id}",
                    storyTitle = literature.title,
                    authorName = literature.authorName,
                    category = "চিরায়ত সাহিত্য",
                    content = literature.content,
                    fontSizeSp = fontSize,
                    textColor = PureBlackCardText,
                    onOpenArchive = onNavigateToArchive,
                    originalAuthorId = literature.authorId,
                    originalContentReference = "classic_reader/${literature.id}"
                )
                
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }
}

/**
 * Adaptive reading container for [ClassicReaderScreen].
 * Preserves full-width background and scroll area while constraining reading typography,
 * author header, audio panel, and selectable text to 680.dp (Medium) / 740.dp (Expanded) on tablets.
 */
@Composable
fun ClassicReaderAdaptiveContainer(
    adaptiveSpec: AdaptiveLayoutSpec,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .background(PureWhiteCardBg)
            .verticalScroll(rememberScrollState())
            .testTag("classic_reader_scroll_viewport"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .adaptiveMaxWidth(adaptiveSpec.readerMaxWidth)
                .testTag("classic_reader_adaptive_container")
                .padding(
                    horizontal = if (adaptiveSpec.isTablet) adaptiveSpec.horizontalPadding else 24.dp,
                    vertical = 32.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}
