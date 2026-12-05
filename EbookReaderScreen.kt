package com.example.ui.screens.ebook

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Ebook
import com.example.data.model.EbookChapter
import com.example.ui.MainViewModel
import com.example.ui.theme.AdaptiveCenteredContainer
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.widgets.BengaliBookPaginator
import com.example.ui.widgets.BookPaperTheme
import com.example.ui.widgets.RealisticPageCurlPager
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ReaderTheme(val bg: Color, val surface: Color, val text: Color, val subText: Color, val title: String) {
    DARK(Color(0xFF121212), Color(0xFF1E1E1E), Color(0xFFE2E2E2), Color(0xFFA0A0A0), "ডার্ক"),
    SEPIA(Color(0xFFF7EFE2), Color(0xFFEFE5D3), Color(0xFF3B2E24), Color(0xFF6D5D51), "সেপিয়া"),
    LIGHT(Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF171717), "লাইট")
}

sealed class ReaderPageData {
    object Cover : ReaderPageData()
    object TitlePage : ReaderPageData()
    object AuthorInfo : ReaderPageData()
    object Preface : ReaderPageData()
    object TableOfContents : ReaderPageData()
    data class Chapter(
        val chapterIndex: Int,
        val chapter: EbookChapter,
        val subPageIndex: Int = 0,
        val totalSubPages: Int = 1,
        val startCharOffset: Int = 0,
        val endCharOffset: Int = chapter.content.length,
        val pageTextSlice: String = chapter.content
    ) : ReaderPageData()
    object AuthorBio : ReaderPageData()
    object EndPage : ReaderPageData()
}

internal fun buildEbookPagesList(
    ebook: Ebook,
    fontSizeSp: Int,
    isPageTurnMode: Boolean
): List<ReaderPageData> {
    val list = mutableListOf<ReaderPageData>()
    list.add(ReaderPageData.Cover)
    list.add(ReaderPageData.TitlePage)
    list.add(ReaderPageData.AuthorInfo)
    if (ebook.preface.isNotBlank()) {
        list.add(ReaderPageData.Preface)
    }
    list.add(ReaderPageData.TableOfContents)
    val safeFont = fontSizeSp.coerceIn(14, 30)
    val approxChars = (920.0 * Math.pow(18.0 / safeFont.toDouble(), 1.55)).toInt().coerceIn(380, 1450)
    ebook.chapters.forEachIndexed { index, chapter ->
        if (isPageTurnMode && chapter.content.length > approxChars) {
            val subPages = BengaliBookPaginator.fallbackPaginateByParagraphs(
                content = chapter.content,
                approxCharsPerPage = approxChars
            )
            subPages.forEachIndexed { subIdx, bookPage ->
                list.add(
                    ReaderPageData.Chapter(
                        chapterIndex = index,
                        chapter = chapter,
                        subPageIndex = subIdx,
                        totalSubPages = subPages.size,
                        startCharOffset = bookPage.startCharOffset,
                        endCharOffset = bookPage.endCharOffset,
                        pageTextSlice = bookPage.text
                    )
                )
            }
        } else {
            list.add(
                ReaderPageData.Chapter(
                    chapterIndex = index,
                    chapter = chapter,
                    subPageIndex = 0,
                    totalSubPages = 1,
                    startCharOffset = 0,
                    endCharOffset = chapter.content.length,
                    pageTextSlice = chapter.content
                )
            )
        }
    }
    if (ebook.authorBio.isNotBlank()) {
        list.add(ReaderPageData.AuthorBio)
    }
    list.add(ReaderPageData.EndPage)
    return list
}

internal fun findTargetEbookPageIndex(
    pages: List<ReaderPageData>,
    savedChapterIdx: Int,
    savedCharOffset: Int,
    fallbackPageIdx: Int
): Int {
    if (pages.isEmpty()) return 0
    if (savedChapterIdx >= 0) {
        val exactMatch = pages.indexOfFirst { page ->
            page is ReaderPageData.Chapter &&
                page.chapterIndex == savedChapterIdx &&
                savedCharOffset >= page.startCharOffset &&
                savedCharOffset < kotlin.math.max(page.startCharOffset + 1, page.endCharOffset)
        }
        if (exactMatch >= 0) return exactMatch
        val nearestPreceding = pages.indexOfLast { page ->
            page is ReaderPageData.Chapter &&
                page.chapterIndex == savedChapterIdx &&
                savedCharOffset >= page.startCharOffset
        }
        if (nearestPreceding >= 0) return nearestPreceding
        val chapterFirstPage = pages.indexOfFirst { page ->
            page is ReaderPageData.Chapter && page.chapterIndex == savedChapterIdx
        }
        if (chapterFirstPage >= 0) return chapterFirstPage
    }
    return fallbackPageIdx.coerceIn(0, pages.size - 1)
}

internal fun searchEbookPageIndex(
    pages: List<ReaderPageData>,
    ebook: Ebook,
    query: String
): Int {
    if (query.isBlank() || pages.isEmpty()) return -1
    return pages.indexOfFirst { page ->
        when (page) {
            is ReaderPageData.Chapter ->
                page.chapter.title.contains(query, ignoreCase = true) ||
                    page.pageTextSlice.contains(query, ignoreCase = true)
            is ReaderPageData.Preface -> ebook.preface.contains(query, ignoreCase = true)
            is ReaderPageData.AuthorBio -> ebook.authorBio.contains(query, ignoreCase = true)
            else -> false
        }
    }
}

internal fun findChapterFirstPageIndex(
    pages: List<ReaderPageData>,
    chapterIndex: Int
): Int {
    return pages.indexOfFirst {
        it is ReaderPageData.Chapter && it.chapterIndex == chapterIndex && it.subPageIndex == 0
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EbookReaderScreen(
    ebookId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToPdfBuilder: () -> Unit = {},
    onNavigateToArchive: () -> Unit = {}
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sharedPrefs = remember { context.getSharedPreferences("ebook_reader_prefs", Context.MODE_PRIVATE) }

    val allEbooks by viewModel.allEbooks.collectAsState(initial = emptyList())
    val ebook = remember(allEbooks, ebookId) {
        allEbooks.find { it.ebookId == ebookId } ?: viewModel.getEbookById(ebookId)
    }

    var timedOutWaitingForEbook by remember(ebookId) { mutableStateOf(false) }
    LaunchedEffect(ebookId, ebook) {
        if (ebook == null) {
            timedOutWaitingForEbook = false
            delay(3000L)
            timedOutWaitingForEbook = true
        }
    }

    if (ebook == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (timedOutWaitingForEbook) "বই পাওয়া যায়নি" else "বই লোড হচ্ছে...") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                if (timedOutWaitingForEbook) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ইবুকটি খুঁজে পাওয়া যায়নি অথবা বর্তমানে লোড করা সম্ভব হয়নি।",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onBack) {
                            Text("ফিরে যান")
                        }
                    }
                } else {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        return
    }

    var currentTheme by remember {
        val savedTheme = sharedPrefs.getString("reader_theme", ReaderTheme.LIGHT.name)
        mutableStateOf(ReaderTheme.entries.find { it.name == savedTheme } ?: ReaderTheme.LIGHT)
    }
    var fontSizeSp by remember {
        mutableStateOf(sharedPrefs.getInt("reader_font_size", 18))
    }
    var isPageTurnMode by remember {
        mutableStateOf(sharedPrefs.getBoolean("ebook_page_turn_mode", true))
    }
    var isCurlAnimationEnabled by remember {
        mutableStateOf(sharedPrefs.getBoolean("ebook_curl_anim_enabled", true))
    }

    val selectedBengaliFont by viewModel.selectedBengaliFont.collectAsState()
    val currentFontFamily = selectedBengaliFont.asFontFamily()

    // Build the book pages in accordance with prompt specification:
    // 1. Cover Page
    // 2. Title Page
    // 3. Author Information
    // 4. Preface / লেখকের কথা
    // 5. Table of Contents
    // 6. Chapters (paginated into book pages with exact character offsets when Page-Turn mode is active)
    // 7. Author Bio
    // 8. শেষ পৃষ্ঠা
    val pagesList = remember(ebook, fontSizeSp, isPageTurnMode) {
        buildEbookPagesList(
            ebook = ebook,
            fontSizeSp = fontSizeSp,
            isPageTurnMode = isPageTurnMode
        )
    }

    // State: Restore by (chapterIndex, charOffset) with fallback to legacy last_page_$ebookId
    var savedChapterIdx by remember(ebookId) {
        mutableStateOf(sharedPrefs.getInt("last_chapter_idx_$ebookId", -1))
    }
    var savedChapterCharOffset by remember(ebookId) {
        mutableStateOf(sharedPrefs.getInt("last_chapter_char_offset_$ebookId", 0))
    }
    val initialSavedPage = remember(ebookId) {
        val rawPage = sharedPrefs.getInt("last_page_$ebookId", 0)
        findTargetEbookPageIndex(
            pages = pagesList,
            savedChapterIdx = savedChapterIdx,
            savedCharOffset = savedChapterCharOffset,
            fallbackPageIdx = rawPage
        )
    }

    // Authoritative single source of truth for current page across both Page-Turn and HorizontalPager modes
    var currentPageIndex by rememberSaveable(ebookId) {
        mutableIntStateOf(initialSavedPage.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0)))
    }

    val pagerState = rememberPagerState(
        initialPage = currentPageIndex.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0)),
        pageCount = { pagesList.size }
    )

    fun navigateToPage(targetPage: Int, animate: Boolean = true) {
        if (pagesList.isEmpty()) return
        val clamped = targetPage.coerceIn(0, pagesList.size - 1)
        currentPageIndex = clamped
        if (!isPageTurnMode && pagerState.layoutInfo.visiblePagesInfo.isNotEmpty()) {
            coroutineScope.launch {
                try {
                    if (pagerState.currentPage != clamped) {
                        if (animate) {
                            pagerState.animateScrollToPage(clamped)
                        } else {
                            pagerState.scrollToPage(clamped)
                        }
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    // Synchronize HorizontalPager -> currentPageIndex when user swipes in non-PageTurn mode
    LaunchedEffect(isPageTurnMode, pagerState.settledPage, pagerState.isScrollInProgress) {
        if (!isPageTurnMode && !pagerState.isScrollInProgress && pagerState.layoutInfo.visiblePagesInfo.isNotEmpty()) {
            val settled = pagerState.settledPage.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0))
            if (currentPageIndex != settled) {
                currentPageIndex = settled
            }
        }
    }

    // Synchronize currentPageIndex -> HorizontalPager when switching from Page-Turn mode to HorizontalPager mode
    LaunchedEffect(isPageTurnMode) {
        if (!isPageTurnMode && pagesList.isNotEmpty()) {
            val target = currentPageIndex.coerceIn(0, pagesList.size - 1)
            try {
                if (pagerState.currentPage != target) {
                    pagerState.scrollToPage(target)
                }
            } catch (_: Throwable) {
            }
        }
    }

    // Keep reading position synchronized when fontSizeSp or isPageTurnMode rebuilds pagesList
    LaunchedEffect(pagesList) {
        if (pagesList.isEmpty()) return@LaunchedEffect
        val targetIdx = if (savedChapterIdx >= 0) {
            findTargetEbookPageIndex(
                pages = pagesList,
                savedChapterIdx = savedChapterIdx,
                savedCharOffset = savedChapterCharOffset,
                fallbackPageIdx = currentPageIndex
            )
        } else {
            currentPageIndex.coerceIn(0, pagesList.size - 1)
        }
        if (targetIdx != currentPageIndex && targetIdx in pagesList.indices) {
            currentPageIndex = targetIdx
        }
        if (!isPageTurnMode && targetIdx in pagesList.indices && pagerState.layoutInfo.visiblePagesInfo.isNotEmpty()) {
            try {
                if (pagerState.currentPage != targetIdx) {
                    pagerState.scrollToPage(targetIdx)
                }
            } catch (_: Throwable) {
            }
        }
    }

    var bookmarkedPages by remember(ebookId) {
        val set = sharedPrefs.getStringSet("bookmarks_$ebookId", emptySet()) ?: emptySet()
        mutableStateOf(set.mapNotNull { it.toIntOrNull() }.toSet())
    }
    var bookmarkedChapterOffsets by remember(ebookId) {
        val set = sharedPrefs.getStringSet("bookmarks_ch_offset_$ebookId", emptySet()) ?: emptySet()
        mutableStateOf(set.toSet())
    }

    var showTocSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = showTocSheet || showSettingsDialog || showSearchBar) {
        when {
            showSettingsDialog -> showSettingsDialog = false
            showTocSheet -> showTocSheet = false
            showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
            }
        }
    }

    // Save reading position (both page index and chapter+charOffset) automatically from authoritative currentPageIndex
    LaunchedEffect(currentPageIndex, pagesList) {
        if (pagesList.isEmpty()) return@LaunchedEffect
        val safeIdx = currentPageIndex.coerceIn(0, pagesList.size - 1)
        if (currentPageIndex != safeIdx) {
            currentPageIndex = safeIdx
        }
        val currentPageData = pagesList.getOrNull(safeIdx)
        val editor = sharedPrefs.edit().putInt("last_page_$ebookId", safeIdx)
        if (currentPageData is ReaderPageData.Chapter) {
            savedChapterIdx = currentPageData.chapterIndex
            savedChapterCharOffset = currentPageData.startCharOffset
            editor.putInt("last_chapter_idx_$ebookId", currentPageData.chapterIndex)
            editor.putInt("last_chapter_char_offset_$ebookId", currentPageData.startCharOffset)
        } else {
            savedChapterIdx = -1
            savedChapterCharOffset = 0
            editor.putInt("last_chapter_idx_$ebookId", -1)
        }
        editor.apply()
    }

    // Save font size
    fun updateFontSize(newSize: Int) {
        val clamped = newSize.coerceIn(14, 30)
        fontSizeSp = clamped
        sharedPrefs.edit().putInt("reader_font_size", clamped).apply()
    }

    // Save theme
    fun updateTheme(theme: ReaderTheme) {
        currentTheme = theme
        sharedPrefs.edit().putString("reader_theme", theme.name).apply()
    }

    // Check if a page is bookmarked (by chapter+charOffset or by page index)
    fun isPageBookmarked(pageIndex: Int): Boolean {
        val pageData = pagesList.getOrNull(pageIndex)
        if (pageData is ReaderPageData.Chapter) {
            val matchingOffsets = bookmarkedChapterOffsets.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2 && parts[0].toIntOrNull() == pageData.chapterIndex) {
                    parts[1].toIntOrNull()
                } else null
            }
            if (matchingOffsets.any { offset ->
                    offset >= pageData.startCharOffset &&
                        offset < kotlin.math.max(pageData.startCharOffset + 1, pageData.endCharOffset)
                }
            ) {
                return true
            }
        }
        return bookmarkedPages.contains(pageIndex)
    }

    // Toggle bookmark (persisting both legacy page index and chapter+charOffset)
    fun toggleBookmark(page: Int) {
        val pageData = pagesList.getOrNull(page)
        val currentlyBookmarked = isPageBookmarked(page)
        val updatedPages = if (currentlyBookmarked) {
            bookmarkedPages - page
        } else {
            bookmarkedPages + page
        }
        bookmarkedPages = updatedPages

        val editor = sharedPrefs.edit()
            .putStringSet("bookmarks_$ebookId", updatedPages.map { it.toString() }.toSet())

        if (pageData is ReaderPageData.Chapter) {
            val updatedChSet = bookmarkedChapterOffsets.toMutableSet()
            val toRemove = updatedChSet.filter { entry ->
                val parts = entry.split(":")
                val chIdx = parts.getOrNull(0)?.toIntOrNull()
                val chOff = parts.getOrNull(1)?.toIntOrNull()
                chIdx == pageData.chapterIndex && chOff != null &&
                    chOff >= pageData.startCharOffset &&
                    chOff < kotlin.math.max(pageData.startCharOffset + 1, pageData.endCharOffset)
            }
            if (currentlyBookmarked) {
                updatedChSet.removeAll(toRemove.toSet())
            } else {
                updatedChSet.add("${pageData.chapterIndex}:${pageData.startCharOffset}")
            }
            bookmarkedChapterOffsets = updatedChSet
            editor.putStringSet("bookmarks_ch_offset_$ebookId", updatedChSet)
        }
        editor.apply()
    }

    val isCurrentPageBookmarked = isPageBookmarked(currentPageIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = ebook.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = currentFontFamily
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ebook.authorName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = currentFontFamily
                            ),
                            color = currentTheme.subText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    // Search in book
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("reader_search_btn")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "বইয়ে অনুসন্ধান")
                    }

                    // Bookmark Button
                    IconButton(
                        onClick = { toggleBookmark(currentPageIndex) },
                        modifier = Modifier.testTag("reader_bookmark_btn")
                    ) {
                        if (isCurrentPageBookmarked) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = "বুকমার্ক মুছে ফেলুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                Icons.Outlined.BookmarkAdd,
                                contentDescription = "বুকমার্ক করুন"
                            )
                        }
                    }

                    // Table of contents button
                    IconButton(
                        onClick = { showTocSheet = true },
                        modifier = Modifier.testTag("reader_toc_btn")
                    ) {
                        Icon(Icons.Default.FormatListBulleted, contentDescription = "সূচিপত্র")
                    }

                    // Text styling / Theme settings
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("reader_settings_btn")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "পাঠ সেটিংস")
                    }

                    // Smart PDF Book Builder / Export
                    IconButton(
                        onClick = {
                            viewModel.openEbookInPdfBuilder(ebook)
                            onNavigateToPdfBuilder()
                        },
                        modifier = Modifier.testTag("reader_export_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF বই তৈরি ও ডাউনলোড")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = currentTheme.surface,
                    titleContentColor = currentTheme.text,
                    navigationIconContentColor = currentTheme.text,
                    actionIconContentColor = currentTheme.text
                )
            )
        },
        bottomBar = {
            // Reader Bottom Bar with Page Navigation and Progress Indicator
            Surface(
                color = currentTheme.surface,
                shadowElevation = 8.dp
            ) {
                AdaptiveCenteredContainer(maxWidth = adaptiveSpec.readerMaxWidth) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("ebook_bottom_bar_content")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Previous Page
                            IconButton(
                                onClick = {
                                    if (currentPageIndex > 0) {
                                        navigateToPage(currentPageIndex - 1, animate = true)
                                    }
                                },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.testTag("reader_prev_page_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "পূর্ববর্তী পৃষ্ঠা",
                                    tint = if (currentPageIndex > 0) currentTheme.text else currentTheme.subText.copy(alpha = 0.3f)
                                )
                            }

                            // Page Counter
                            Text(
                                text = "পৃষ্ঠা ${currentPageIndex.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0)) + 1} / ${pagesList.size}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = currentFontFamily
                                ),
                                color = currentTheme.text
                            )

                            // Next Page
                            IconButton(
                                onClick = {
                                    if (currentPageIndex < pagesList.size - 1) {
                                        navigateToPage(currentPageIndex + 1, animate = true)
                                    }
                                },
                                enabled = currentPageIndex < pagesList.size - 1,
                                modifier = Modifier.testTag("reader_next_page_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "পরবর্তী পৃষ্ঠা",
                                    tint = if (currentPageIndex < pagesList.size - 1) currentTheme.text else currentTheme.subText.copy(alpha = 0.3f)
                                )
                            }
                        }

                        // Progress Slider
                        if (pagesList.size > 1) {
                            Slider(
                                value = currentPageIndex.coerceIn(0, pagesList.size - 1).toFloat(),
                                onValueChange = { targetPage ->
                                    navigateToPage(targetPage.toInt(), animate = false)
                                },
                                valueRange = 0f..(pagesList.size - 1).toFloat(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = currentTheme.subText.copy(alpha = 0.3f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(currentTheme.bg)
        ) {
            // Search Bar (if visible)
            AnimatedVisibility(visible = showSearchBar) {
                Surface(
                    color = currentTheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdaptiveCenteredContainer(maxWidth = adaptiveSpec.readerMaxWidth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("বইয়ের মধ্যে শব্দ খুঁজুন...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reader_search_input"),
                                singleLine = true,
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "মুছুন")
                                        }
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    if (searchQuery.isNotBlank()) {
                                        val targetIndex = searchEbookPageIndex(pagesList, ebook, searchQuery)
                                        if (targetIndex >= 0) {
                                            navigateToPage(targetIndex, animate = true)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("খুঁজুন")
                            }
                        }
                    }
                }
            }

            val mappedPaperTheme = when (currentTheme) {
                ReaderTheme.LIGHT -> BookPaperTheme.LIGHT
                ReaderTheme.SEPIA -> BookPaperTheme.SEPIA
                ReaderTheme.DARK -> BookPaperTheme.DARK
            }

            @Composable
            fun RenderEbookPageContent(pageIndex: Int) {
                key(pageIndex, fontSizeSp, selectedBengaliFont) {
                    val pageData = pagesList.getOrElse(pageIndex) { pagesList.first() }
                    EbookReaderAdaptivePageContainer(
                        adaptiveSpec = adaptiveSpec,
                        backgroundColor = currentTheme.bg
                    ) {
                        when (pageData) {
                            is ReaderPageData.Cover -> {
                                CoverPageView(
                                    ebook = ebook,
                                    fontFamily = currentFontFamily,
                                    onStartReading = {
                                        navigateToPage(1.coerceAtMost((pagesList.size - 1).coerceAtLeast(0)), animate = true)
                                    }
                                )
                            }
                            is ReaderPageData.TitlePage -> {
                                TitlePageView(ebook = ebook, theme = currentTheme, fontFamily = currentFontFamily)
                            }
                            is ReaderPageData.AuthorInfo -> {
                                AuthorInfoPageView(ebook = ebook, theme = currentTheme, fontFamily = currentFontFamily)
                            }
                            is ReaderPageData.Preface -> {
                                PrefacePageView(
                                    preface = ebook.preface,
                                    authorName = ebook.authorName,
                                    fontSizeSp = fontSizeSp,
                                    theme = currentTheme,
                                    fontFamily = currentFontFamily
                                )
                            }
                            is ReaderPageData.TableOfContents -> {
                                TableOfContentsPageView(
                                    chapters = ebook.chapters,
                                    onChapterClick = { chapterIndex ->
                                        val pageIdx = findChapterFirstPageIndex(pagesList, chapterIndex)
                                        if (pageIdx >= 0) {
                                            navigateToPage(pageIdx, animate = true)
                                        }
                                    },
                                    theme = currentTheme,
                                    fontFamily = currentFontFamily
                                )
                            }
                            is ReaderPageData.Chapter -> {
                                ChapterPageView(
                                    ebook = ebook,
                                    chapter = pageData.chapter,
                                    fontSizeSp = fontSizeSp,
                                    theme = currentTheme,
                                    searchQuery = searchQuery,
                                    subPageIndex = pageData.subPageIndex,
                                    totalSubPages = pageData.totalSubPages,
                                    pageTextSlice = pageData.pageTextSlice,
                                    fontFamily = currentFontFamily,
                                    onNavigateToArchive = onNavigateToArchive
                                )
                            }
                            is ReaderPageData.AuthorBio -> {
                                AuthorBioPageView(
                                    authorName = ebook.authorName,
                                    authorPhotoUrl = ebook.authorPhotoUrl,
                                    authorBio = ebook.authorBio,
                                    fontSizeSp = fontSizeSp,
                                    theme = currentTheme,
                                    fontFamily = currentFontFamily
                                )
                            }
                            is ReaderPageData.EndPage -> {
                                EndPageView(
                                    ebook = ebook,
                                    onBackToStart = {
                                        navigateToPage(0, animate = true)
                                    },
                                    theme = currentTheme,
                                    fontFamily = currentFontFamily
                                )
                            }
                        }
                    }
                }
            }

            if (isPageTurnMode) {
                RealisticPageCurlPager(
                    pageCount = pagesList.size,
                    currentPage = currentPageIndex.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0)),
                    onPageChanged = { targetPage ->
                        navigateToPage(targetPage, animate = false)
                    },
                    paperTheme = mappedPaperTheme,
                    isAnimationEnabled = isCurlAnimationEnabled,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ebook_reader_pager")
                ) { pageIndex ->
                    RenderEbookPageContent(pageIndex)
                }
            } else {
                // Fallback Standard HorizontalPager + Vertical Scroll Mode
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ebook_reader_pager")
                ) { pageIndex ->
                    RenderEbookPageContent(pageIndex)
                }
            }
        }
    }

    // Table of Contents Modal Bottom Sheet
    if (showTocSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            containerColor = currentTheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "📑 সূচিপত্র ও অধ্যায়সমূহ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = currentFontFamily
                        ),
                        color = currentTheme.text
                    )
                    IconButton(onClick = { showTocSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = currentTheme.text)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val scrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(scrollState)) {
                    pagesList.forEachIndexed { index, page ->
                        val label = when (page) {
                            is ReaderPageData.Cover -> "১. প্রচ্ছদ (Cover)"
                            is ReaderPageData.TitlePage -> "২. নামপত্র (Title Page)"
                            is ReaderPageData.AuthorInfo -> "৩. লেখক পরিচিতি (Author Info)"
                            is ReaderPageData.Preface -> "৪. লেখকের কথা / মুখবন্ধ"
                            is ReaderPageData.TableOfContents -> "৫. সূচিপত্র (Contents)"
                            is ReaderPageData.Chapter ->
                                if (page.totalSubPages > 1) {
                                    "${page.chapter.chapterNumber}. ${page.chapter.title} (অংশ ${page.subPageIndex + 1}/${page.totalSubPages})"
                                } else {
                                    "${page.chapter.chapterNumber}. ${page.chapter.title}"
                                }
                            is ReaderPageData.AuthorBio -> "গ্রন্থপঞ্জি ও লেখক পরিচিতি"
                            is ReaderPageData.EndPage -> "সমাপ্তি ও শেষ পৃষ্ঠা"
                        }
                        val isCurrent = currentPageIndex == index
                        Surface(
                            onClick = {
                                showTocSheet = false
                                navigateToPage(index, animate = false)
                            },
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = currentFontFamily
                                    ),
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else currentTheme.text
                                )
                                Text(
                                    text = "পৃষ্ঠা ${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = currentFontFamily
                                    ),
                                    color = currentTheme.subText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Reading Settings Dialog (Font Size & Theme)
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = currentTheme.surface,
            title = {
                Text(
                    text = "⚙️ পাঠ ও থিম সেটিংস",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = currentTheme.text
                )
            },
            text = {
                Column {
                    Text(
                        text = "ফন্ট সাইজ (Font Size): ${fontSizeSp}sp",
                        style = MaterialTheme.typography.titleSmall,
                        color = currentTheme.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { updateFontSize(fontSizeSp - 2) },
                            enabled = fontSizeSp > 14
                        ) {
                            Text("A- ছোট")
                        }
                        OutlinedButton(
                            onClick = { updateFontSize(fontSizeSp + 2) },
                            enabled = fontSizeSp < 28
                        ) {
                            Text("A+ বড়")
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "পড়ার থিম (Reading Theme):",
                        style = MaterialTheme.typography.titleSmall,
                        color = currentTheme.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReaderTheme.entries.forEach { themeOption ->
                            val isSel = currentTheme == themeOption
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                                    .clickable { updateTheme(themeOption) },
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = themeOption.bg),
                                border = if (isSel) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = themeOption.title,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = themeOption.text
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "হরফ বা ফন্ট শৈলী (Bengali Font):",
                        style = MaterialTheme.typography.titleSmall,
                        color = currentTheme.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val currentBengaliFont by viewModel.selectedBengaliFont.collectAsState()
                        BengaliFont.entries.forEach { fontOption ->
                            val isSelected = fontOption == currentBengaliFont
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else currentTheme.bg,
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setBengaliFont(fontOption) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = fontOption.displayName,
                                        fontFamily = fontOption.asFontFamily(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else currentTheme.text
                                    )
                                    Text(
                                        text = fontOption.fontCategory,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = currentTheme.subText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Page-Turn Mode vs Scroll Mode Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📖 বাস্তব বই মোড (Page-Turn)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = currentTheme.text
                            )
                            Switch(
                                checked = isPageTurnMode,
                                onCheckedChange = { enabled ->
                                    isPageTurnMode = enabled
                                    sharedPrefs.edit().putBoolean("ebook_page_turn_mode", enabled).apply()
                                }
                            )
                        }

                        // Page-Curl Animation Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "✨ পাতা ভাঁজ অ্যানিমেশন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = currentTheme.text
                            )
                            Switch(
                                checked = isCurlAnimationEnabled,
                                onCheckedChange = { enabled ->
                                    isCurlAnimationEnabled = enabled
                                    sharedPrefs.edit().putBoolean("ebook_curl_anim_enabled", enabled).apply()
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSettingsDialog = false }) {
                    Text("ঠিক আছে")
                }
            }
        )
    }
}

// 1. Cover Page View
@Composable
fun CoverPageView(
    ebook: Ebook,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily,
    onStartReading: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .width(260.dp)
                .height(360.dp)
        ) {
            if (ebook.coverImage.isNotBlank()) {
                AsyncImage(
                    model = ebook.coverImage,
                    contentDescription = "প্রচ্ছদ: ${ebook.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(54.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = ebook.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = ebook.authorName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = fontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = ebook.title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "লেখক: ${ebook.authorName}",
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onStartReading,
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(48.dp)
                .testTag("ebook_start_reading_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.AutoStories, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("পড়া শুরু করুন", fontWeight = FontWeight.Bold, fontFamily = fontFamily)
        }
    }
}

// 2. Title Page View
@Composable
fun TitlePageView(
    ebook: Ebook,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = ebook.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = theme.text,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider(
            modifier = Modifier.width(80.dp),
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = ebook.authorName,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = fontFamily),
            color = theme.text,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            color = theme.surface,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = ebook.category,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        if (ebook.publisherNote.isNotBlank()) {
            Text(
                text = ebook.publisherNote,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontFamily = fontFamily
                ),
                color = theme.subText,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "সাহিত্যের ইচ্ছেঘুড়ি ডিজিটাল প্রকাশনা সংকলন\nঅনলাইন ও অফলাইন সাহিত্য অঙ্গন",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                color = theme.subText,
                textAlign = TextAlign.Center
            )
        }
    }
}

// 3. Author Info Page View
@Composable
fun AuthorInfoPageView(
    ebook: Ebook,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "লেখক পরিচিতি",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (ebook.authorPhotoUrl.isNotBlank()) {
            AsyncImage(
                model = ebook.authorPhotoUrl,
                contentDescription = ebook.authorName,
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .shadow(4.dp),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = ebook.authorName,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = theme.text
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = theme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (ebook.authorBio.isNotBlank()) ebook.authorBio else "সাহিত্যের ইচ্ছেঘুড়ির একজন বিশিষ্ট লেখক ও সৃষ্টিশীল সাহিত্যিক।",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        lineHeight = 26.sp,
                        fontFamily = fontFamily
                    ),
                    color = theme.text
                )
            }
        }
    }
}

// 4. Preface View
@Composable
fun PrefacePageView(
    preface: String,
    authorName: String,
    fontSizeSp: Int,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "লেখকের কথা / মুখবন্ধ",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = preface,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.6).sp,
                fontFamily = fontFamily
            ),
            color = theme.text
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "— $authorName",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// 5. Table of Contents View
@Composable
fun TableOfContentsPageView(
    chapters: List<EbookChapter>,
    onChapterClick: (Int) -> Unit,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "সূচিপত্র",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (chapters.isEmpty()) {
            Text(
                text = "কোনো পৃথক অধ্যায় তালিকাভুক্ত করা নেই।",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
                color = theme.subText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            chapters.forEachIndexed { index, chapter ->
                Surface(
                    onClick = { onChapterClick(index) },
                    color = theme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${chapter.chapterNumber}.",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = fontFamily
                                )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily
                                ),
                                color = theme.text
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = theme.subText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// 6. Chapter Page View
@Composable
fun ChapterPageView(
    ebook: Ebook,
    chapter: EbookChapter,
    fontSizeSp: Int,
    theme: ReaderTheme,
    searchQuery: String,
    subPageIndex: Int = 0,
    totalSubPages: Int = 1,
    pageTextSlice: String = chapter.content,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily,
    onNavigateToArchive: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(0))
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        if (subPageIndex == 0) {
            // Chapter Header on first page of chapter
            Text(
                text = "অধ্যায় ${chapter.chapterNumber}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = fontFamily
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = chapter.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = theme.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Inside page illustration image (Original uploaded image quality)
            if (chapter.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = chapter.imageUrl,
                    contentDescription = "অধ্যায়ের চিত্র: ${chapter.title}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shadow(2.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            // Running Header for continuation sub-pages of the chapter
            Text(
                text = "${chapter.title} • অংশ ${subPageIndex + 1}/$totalSubPages",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                ),
                color = theme.subText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Chapter Content Bengali Typography
        Text(
            text = pageTextSlice,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.65).sp,
                fontFamily = fontFamily
            ),
            color = theme.text,
            textAlign = TextAlign.Justify
        )

        if (ebook.published) {
            Spacer(modifier = Modifier.height(16.dp))

            com.example.ui.widgets.ReadingStreakSessionBar(
                storyId = "ebook_${ebook.ebookId}"
            )

            Spacer(modifier = Modifier.height(12.dp))

            com.example.ui.widgets.BookModeHighlightsPanel(
                storyId = "ebook_${ebook.ebookId}",
                storyTitle = "${ebook.title} — ${chapter.title}",
                authorName = ebook.authorName,
                category = ebook.category.ifBlank { "গল্প" },
                fullContent = pageTextSlice,
                onOpenArchive = onNavigateToArchive,
                originalAuthorId = ebook.authorName,
                originalContentReference = "ebook_reader/${ebook.ebookId}"
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// 7. Author Bio Page View
@Composable
fun AuthorBioPageView(
    authorName: String,
    authorPhotoUrl: String,
    authorBio: String,
    fontSizeSp: Int,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(0))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "লেখক পরিচিতি ও গ্রন্থপঞ্জি",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (authorPhotoUrl.isNotBlank()) {
            AsyncImage(
                model = authorPhotoUrl,
                contentDescription = authorName,
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = authorName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = theme.text
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = authorBio,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.5).sp,
                fontFamily = fontFamily
            ),
            color = theme.text
        )
    }
}

// 8. End Page View (সমাপ্ত)
@Composable
fun EndPageView(
    ebook: Ebook,
    onBackToStart: () -> Unit,
    theme: ReaderTheme,
    fontFamily: FontFamily = com.example.ui.theme.AppBengaliFontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState(0)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(54.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "— সমাপ্ত —",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = theme.text
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "‘${ebook.title}’ বইটি সফলভাবে পড়া সম্পন্ন হয়েছে।",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
            color = theme.subText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(
            onClick = onBackToStart,
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("প্রথম থেকে আবার পড়ুন", fontFamily = fontFamily)
        }
    }
}

/**
 * Adaptive page container for [EbookReaderScreen].
 * Keeps full-screen background and page-curl gesture surface edge-to-edge while
 * centering eBook pages within 680.dp (Medium) / 740.dp (Expanded) on tablets.
 */
@Composable
fun EbookReaderAdaptivePageContainer(
    adaptiveSpec: AdaptiveLayoutSpec,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .adaptiveMaxWidth(adaptiveSpec.readerMaxWidth)
                .fillMaxHeight()
                .testTag("ebook_adaptive_page_container")
                .padding(
                    horizontal = if (adaptiveSpec.isTablet) adaptiveSpec.horizontalPadding else 20.dp,
                    vertical = if (adaptiveSpec.isTablet) 24.dp else 16.dp
                ),
            content = content
        )
    }
}
