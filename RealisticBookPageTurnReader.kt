package com.example.ui.widgets

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.BengaliCalendarService
import java.text.BreakIterator
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Paper themes for the Realistic Book Page-Turn Reader.
 * Supports Light (warm printed paper), Sepia (vintage book page), and Dark (night reading).
 */
enum class BookPaperTheme(
    val id: String,
    val labelBn: String,
    val pageBg: Color,
    val pageBackBg: Color,
    val surfaceBg: Color,
    val textColor: Color,
    val subTextColor: Color,
    val borderColor: Color,
    val accentColor: Color
) {
    LIGHT(
        id = "LIGHT",
        labelBn = "☀️ কাগজ",
        pageBg = Color(0xFFFFFFFF),
        pageBackBg = Color(0xFFF5F3F7),
        surfaceBg = Color(0xFFFFFFFF),
        textColor = Color(0xFF000000),
        subTextColor = Color(0xFF171717),
        borderColor = Color(0xFFEAE6EF),
        accentColor = Color(0xFF7136B5)
    ),
    SEPIA(
        id = "SEPIA",
        labelBn = "📜 সেপিয়া",
        pageBg = Color(0xFFF4ECD8),
        pageBackBg = Color(0xFFE5D8BC),
        surfaceBg = Color(0xFFEAE0C8),
        textColor = Color(0xFF3B2E24),
        subTextColor = Color(0xFF6D5D51),
        borderColor = Color(0xFFD4C3A3),
        accentColor = Color(0xFF7B3F00)
    ),
    DARK(
        id = "DARK",
        labelBn = "🌙 রাত",
        pageBg = Color(0xFF16181D),
        pageBackBg = Color(0xFF22262E),
        surfaceBg = Color(0xFF1E2028),
        textColor = Color(0xFFE6E3DD),
        subTextColor = Color(0xFF9E9A93),
        borderColor = Color(0xFF2E323D),
        accentColor = Color(0xFFFF80AB)
    );

    companion object {
        fun fromId(id: String?): BookPaperTheme {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: LIGHT
        }
    }
}

/**
 * Represents a single paginated page of Bengali text without losing or duplicating any character.
 */
data class BookTextPage(
    val pageIndex: Int,
    val startCharOffset: Int,
    val endCharOffset: Int,
    val text: String,
    val detectedSectionTitle: String? = null
)

/**
 * Detected chapter or episode marker inside a story/novel for quick navigation.
 */
data class DetectedBookSection(
    val title: String,
    val pageIndex: Int,
    val charOffset: Int
)

/**
 * Lossless Bengali Unicode-safe text paginator.
 * Splits text strictly along measured line boundaries from Compose TextMeasurer
 * so Bengali conjuncts (যুক্তাক্ষর) and vowel signs (কার-চিহ্ন) are never clipped or duplicated.
 */
object BengaliBookPaginator {

    private val SECTION_REGEX = Regex(
        pattern = "^\\s*(পর্ব|অধ্যায়|অধ্যায়|পরিচ্ছেদ|খণ্ড|দৃশ্য|সংখ্যা)\\s*[০-৯0-9১-৯]+.*$",
        option = RegexOption.MULTILINE
    )

    fun paginateText(
        rawContent: String,
        textMeasurer: TextMeasurer,
        textStyle: TextStyle,
        availableWidthPx: Int,
        availableHeightPx: Int
    ): List<BookTextPage> {
        val normalized = rawContent.replace("\r\n", "\n").trimEnd()
        if (normalized.isBlank()) {
            return listOf(
                BookTextPage(
                    pageIndex = 0,
                    startCharOffset = 0,
                    endCharOffset = 0,
                    text = ""
                )
            )
        }

        val safeWidth = availableWidthPx.coerceAtLeast(180)
        val safeHeight = availableHeightPx.coerceAtLeast(200)

        return try {
            val layoutResult = textMeasurer.measure(
                text = AnnotatedString(normalized),
                style = textStyle,
                constraints = Constraints(maxWidth = safeWidth)
            )

            val totalLines = layoutResult.lineCount
            if (totalLines <= 0) {
                return listOf(
                    BookTextPage(
                        pageIndex = 0,
                        startCharOffset = 0,
                        endCharOffset = normalized.length,
                        text = normalized
                    )
                )
            }

            val pages = mutableListOf<BookTextPage>()
            var currentStartLine = 0

            while (currentStartLine < totalLines) {
                val firstLineTop = layoutResult.getLineTop(currentStartLine)
                var endLine = currentStartLine

                while (endLine + 1 < totalLines) {
                    val nextLineBottom = layoutResult.getLineBottom(endLine + 1)
                    if (nextLineBottom - firstLineTop <= safeHeight) {
                        endLine++
                    } else {
                        break
                    }
                }

                val startOffset = layoutResult.getLineStart(currentStartLine)
                    .coerceIn(0, normalized.length)
                val endOffset = layoutResult.getLineEnd(endLine, visibleEnd = false)
                    .coerceIn(startOffset, normalized.length)

                if (startOffset < normalized.length && endOffset > startOffset) {
                    val rawSlice = normalized.substring(startOffset, endOffset)
                    val slice = rawSlice.removeSuffix("\n")
                    if (slice.isNotBlank() || pages.isEmpty()) {
                        val sectionMatch = SECTION_REGEX.find(slice)?.value?.trim()?.take(60)
                        pages.add(
                            BookTextPage(
                                pageIndex = pages.size,
                                startCharOffset = startOffset,
                                endCharOffset = endOffset,
                                text = if (slice.isEmpty() && rawSlice.isNotEmpty()) rawSlice else slice,
                                detectedSectionTitle = sectionMatch
                            )
                        )
                    }
                }

                currentStartLine = endLine + 1
            }

            if (pages.isEmpty()) {
                listOf(
                    BookTextPage(
                        pageIndex = 0,
                        startCharOffset = 0,
                        endCharOffset = normalized.length,
                        text = normalized
                    )
                )
            } else {
                pages
            }
        } catch (_: Throwable) {
            fallbackPaginateByParagraphs(normalized)
        }
    }

    /**
     * Unicode-aware paragraph, word, and Extended Grapheme Cluster safe fallback paginator.
     * Uses standard Java/Android ICU `BreakIterator` for Bengali (`bn-BD`) so conjuncts (যুক্তাক্ষর),
     * vowel signs (কার-চিহ্ন), chandrabindu, visarga, zero-width joiners, and surrogate pairs
     * are never split in the middle.
     */
    fun fallbackPaginateByParagraphs(content: String, approxCharsPerPage: Int = 950): List<BookTextPage> {
        val normalized = content.replace("\r\n", "\n").trimEnd()
        if (normalized.isBlank()) {
            return listOf(BookTextPage(0, 0, 0, ""))
        }
        val safePageChars = approxCharsPerPage.coerceAtLeast(120)
        val bengaliLocale = Locale("bn", "BD")
        val wordIterator = BreakIterator.getWordInstance(bengaliLocale).apply {
            setText(normalized)
        }
        val charIterator = BreakIterator.getCharacterInstance(bengaliLocale).apply {
            setText(normalized)
        }

        val pages = mutableListOf<BookTextPage>()
        var cursor = 0
        val length = normalized.length
        while (cursor < length) {
            val targetEnd = (cursor + safePageChars).coerceAtMost(length)
            var actualEnd = targetEnd
            if (targetEnd < length) {
                val minAcceptableBreak = cursor + (safePageChars * 3 / 4).coerceAtLeast(1)
                val newlineBreak = normalized.lastIndexOf('\n', targetEnd - 1)
                if (newlineBreak >= minAcceptableBreak) {
                    actualEnd = newlineBreak + 1
                } else {
                    val wordBreak = wordIterator.preceding(targetEnd + 1)
                    if (wordBreak != BreakIterator.DONE && wordBreak >= minAcceptableBreak) {
                        actualEnd = wordBreak
                    } else {
                        val graphemeBreak = charIterator.preceding(targetEnd + 1)
                        actualEnd = if (graphemeBreak != BreakIterator.DONE && graphemeBreak > cursor) {
                            graphemeBreak
                        } else {
                            val nextGrapheme = charIterator.following(cursor)
                            if (nextGrapheme != BreakIterator.DONE && nextGrapheme > cursor) nextGrapheme else targetEnd
                        }
                    }
                }
            }
            if (actualEnd <= cursor) {
                actualEnd = length
            }
            val rawSlice = normalized.substring(cursor, actualEnd)
            val pageSlice = rawSlice.removeSuffix("\n")
            if (pageSlice.isNotBlank() || pages.isEmpty()) {
                val sectionMatch = SECTION_REGEX.find(pageSlice)?.value?.trim()?.take(60)
                pages.add(
                    BookTextPage(
                        pageIndex = pages.size,
                        startCharOffset = cursor,
                        endCharOffset = actualEnd,
                        text = if (pageSlice.isEmpty() && rawSlice.isNotEmpty()) rawSlice else pageSlice,
                        detectedSectionTitle = sectionMatch
                    )
                )
            }
            cursor = actualEnd
            while (cursor < length && normalized[cursor] == '\n' && pages.isNotEmpty()) {
                // Skip leading blank line at the very top of a new page if it was a paragraph separator
                cursor++
            }
        }
        return if (pages.isEmpty()) {
            listOf(BookTextPage(0, 0, normalized.length, normalized))
        } else {
            pages
        }
    }

    fun findPageIndexForCharOffset(pages: List<BookTextPage>, charOffset: Int): Int {
        if (pages.isEmpty()) return 0
        val clamped = charOffset.coerceAtLeast(0)
        val matched = pages.indexOfFirst { page ->
            clamped >= page.startCharOffset && clamped < max(page.startCharOffset + 1, page.endCharOffset)
        }
        if (matched >= 0) return matched
        val nearestPreceding = pages.indexOfLast { page -> clamped >= page.startCharOffset }
        return if (nearestPreceding >= 0) nearestPreceding else (pages.size - 1).coerceAtLeast(0)
    }

    fun extractSections(pages: List<BookTextPage>, bookTitle: String): List<DetectedBookSection> {
        val sections = mutableListOf<DetectedBookSection>()
        sections.add(
            DetectedBookSection(
                title = "শুরুর পৃষ্ঠা — $bookTitle",
                pageIndex = 0,
                charOffset = 0
            )
        )
        pages.forEach { page ->
            val secTitle = page.detectedSectionTitle
            if (!secTitle.isNullOrBlank() && page.pageIndex > 0) {
                sections.add(
                    DetectedBookSection(
                        title = secTitle,
                        pageIndex = page.pageIndex,
                        charOffset = page.startCharOffset
                    )
                )
            }
        }
        return sections
    }
}

/**
 * Local SharedPreferences helper for saving reading progress, theme, mode, and bookmarks
 * with ₹0 cloud cost and zero Firebase reads/writes.
 */
class LocalBookReaderPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("iccheghuri_book_pageturn_prefs", Context.MODE_PRIVATE)

    fun isPageTurnModeEnabled(defaultValue: Boolean = true): Boolean =
        prefs.getBoolean("page_turn_mode_enabled", defaultValue)

    fun setPageTurnModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("page_turn_mode_enabled", enabled).apply()
    }

    fun isCurlAnimationEnabled(defaultValue: Boolean = true): Boolean =
        prefs.getBoolean("curl_animation_enabled", defaultValue)

    fun setCurlAnimationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("curl_animation_enabled", enabled).apply()
    }

    fun getPaperTheme(defaultTheme: BookPaperTheme = BookPaperTheme.LIGHT): BookPaperTheme =
        BookPaperTheme.fromId(prefs.getString("paper_theme", defaultTheme.id))

    fun setPaperTheme(theme: BookPaperTheme) {
        prefs.edit().putString("paper_theme", theme.id).apply()
    }

    fun getSavedCharOffset(contentId: String): Int =
        prefs.getInt("last_char_offset_$contentId", 0)

    fun getSavedPageIndex(contentId: String): Int =
        prefs.getInt("last_page_idx_$contentId", 0)

    fun saveReadingPosition(contentId: String, pageIndex: Int, charOffset: Int) {
        if (contentId.isBlank()) return
        prefs.edit()
            .putInt("last_page_idx_$contentId", pageIndex.coerceAtLeast(0))
            .putInt("last_char_offset_$contentId", charOffset.coerceAtLeast(0))
            .apply()
    }

    fun getBookmarkedCharOffsets(contentId: String): Set<Int> {
        if (contentId.isBlank()) return emptySet()
        val raw = prefs.getStringSet("bookmarks_char_$contentId", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun toggleBookmarkAtCharOffset(contentId: String, startCharOffset: Int, endCharOffset: Int): Set<Int> {
        if (contentId.isBlank()) return emptySet()
        val current = getBookmarkedCharOffsets(contentId).toMutableSet()
        val existingInPage = current.filter { it in startCharOffset until max(startCharOffset + 1, endCharOffset) }
        if (existingInPage.isNotEmpty()) {
            current.removeAll(existingInPage.toSet())
        } else {
            current.add(startCharOffset)
        }
        prefs.edit()
            .putStringSet("bookmarks_char_$contentId", current.map { it.toString() }.toSet())
            .apply()
        return current
    }
}

/**
 * Checks whether system Reduce Motion / Animator Duration Scale is disabled for accessibility.
 */
fun isSystemAnimationReduced(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale <= 0.05f
    } catch (_: Throwable) {
        false
    }
}

/**
 * Deterministic state controller for the Realistic Book Page-Turn Reader.
 * Ensures a single authoritative settledPage, prevents overlapping/stuck curl states,
 * and separates active drag/animation state from committed page navigation.
 */
class PageTurnStateController(
    initialPage: Int = 0,
    initialPageCount: Int = 1
) {
    var pageCount: Int = initialPageCount.coerceAtLeast(1)
        private set

    var settledPage: Int = initialPage.coerceIn(0, pageCount - 1)
        private set

    var curlProgress: Float = 0f
        private set

    var isDragging: Boolean = false
        private set

    var isAnimating: Boolean = false
        private set

    val isTurningForward: Boolean
        get() = curlProgress > 0.002f && settledPage < pageCount - 1

    val isTurningBackward: Boolean
        get() = curlProgress < -0.002f && settledPage > 0

    val topPageIndex: Int
        get() = if (isTurningBackward) (settledPage - 1).coerceAtLeast(0) else settledPage

    val bottomPageIndex: Int
        get() = when {
            isTurningForward -> (settledPage + 1).coerceAtMost(pageCount - 1)
            isTurningBackward -> settledPage
            else -> settledPage
        }

    val topSheetTurnFraction: Float
        get() = when {
            isTurningForward -> curlProgress.coerceIn(0f, 1f)
            isTurningBackward -> (1f + curlProgress).coerceIn(0f, 1f)
            else -> 0f
        }

    fun syncExternalState(externalPage: Int, externalPageCount: Int): Boolean {
        val newCount = externalPageCount.coerceAtLeast(1)
        val clampedExternal = externalPage.coerceIn(0, newCount - 1)
        val changed = (newCount != pageCount) || (clampedExternal != settledPage) || (curlProgress != 0f && !isDragging && !isAnimating)
        pageCount = newCount
        settledPage = clampedExternal
        if (!isDragging && !isAnimating) {
            curlProgress = 0f
        }
        return changed
    }

    fun onDragStart() {
        if (isAnimating) {
            isAnimating = false
            curlProgress = 0f
        }
        isDragging = true
    }

    fun onDragDelta(deltaFraction: Float): Float {
        if (!isDragging) return curlProgress
        val minAllowed = if (settledPage > 0) -0.98f else 0f
        val maxAllowed = if (settledPage < pageCount - 1) 0.98f else 0f
        curlProgress = (curlProgress + deltaFraction).coerceIn(minAllowed, maxAllowed)
        return curlProgress
    }

    fun evaluateDragRelease(threshold: Float = 0.18f): Int {
        isDragging = false
        return when {
            curlProgress >= threshold && settledPage < pageCount - 1 -> 1
            curlProgress <= -threshold && settledPage > 0 -> -1
            else -> 0
        }
    }

    fun updateAnimationProgress(progress: Float) {
        val minAllowed = if (settledPage > 0) -1f else 0f
        val maxAllowed = if (settledPage < pageCount - 1) 1f else 0f
        curlProgress = progress.coerceIn(minAllowed, maxAllowed)
    }

    fun beginAnimation(initialProgress: Float) {
        isDragging = false
        isAnimating = true
        updateAnimationProgress(initialProgress)
    }

    fun commitTransition(targetDelta: Int): Int {
        val targetPage = (settledPage + targetDelta).coerceIn(0, pageCount - 1)
        settledPage = targetPage
        curlProgress = 0f
        isDragging = false
        isAnimating = false
        return targetPage
    }

    fun cancelOrResetToSettled(): Int {
        curlProgress = 0f
        isDragging = false
        isAnimating = false
        settledPage = settledPage.coerceIn(0, pageCount - 1)
        return settledPage
    }
}

/**
 * Core Realistic Page-Curl Container that renders any arbitrary Composable page content
 * (`pageContent(pageIndex)`) with interactive finger drag, left/right swipe, edge tap,
 * realistic paper curl geometry, fold crease shadow, and spine depth.
 */
@Composable
fun RealisticPageCurlPager(
    pageCount: Int,
    currentPage: Int,
    onPageChanged: (Int) -> Unit,
    paperTheme: BookPaperTheme,
    isAnimationEnabled: Boolean,
    modifier: Modifier = Modifier,
    pageContent: @Composable (pageIndex: Int) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val effectiveAnimation = isAnimationEnabled && !isSystemAnimationReduced(context)

    val safePageCount = pageCount.coerceAtLeast(1)
    val clampedCurrentPage = currentPage.coerceIn(0, safePageCount - 1)

    val stateController = remember { PageTurnStateController(clampedCurrentPage, safePageCount) }
    var settledPage by remember { mutableIntStateOf(clampedCurrentPage) }
    val curlAnim = remember { Animatable(0f) }
    var dragTouchYRatio by remember { mutableFloatStateOf(0.55f) }
    var containerWidthPx by remember { mutableFloatStateOf(1f) }

    var transitionJob by remember { mutableStateOf<Job?>(null) }
    var dragSnapJob by remember { mutableStateOf<Job?>(null) }

    val latestPageCount by rememberUpdatedState(safePageCount)
    val latestEffectiveAnimation by rememberUpdatedState(effectiveAnimation)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)

    // Synchronize when parent changes currentPage externally (e.g. TOC, Slider, Search, Start button, or PageCount change)
    LaunchedEffect(clampedCurrentPage, safePageCount) {
        val targetValid = clampedCurrentPage.coerceIn(0, safePageCount - 1)
        if (settledPage != targetValid || stateController.pageCount != safePageCount) {
            dragSnapJob?.cancel()
            dragSnapJob = null
            transitionJob?.cancel()
            transitionJob = null
            stateController.syncExternalState(targetValid, safePageCount)
            settledPage = stateController.settledPage
            curlAnim.snapTo(0f)
        }
    }

    fun runPageTurnTransition(targetDelta: Int, fromDragRelease: Boolean, durationMs: Int = 320) {
        dragSnapJob?.cancel()
        dragSnapJob = null
        transitionJob?.cancel()

        val currentBase = stateController.settledPage.coerceIn(0, latestPageCount - 1)
        val targetPage = (currentBase + targetDelta).coerceIn(0, latestPageCount - 1)

        if (targetDelta == 0 || targetPage == currentBase) {
            transitionJob = coroutineScope.launch {
                try {
                    if (latestEffectiveAnimation && abs(curlAnim.value) > 0.002f) {
                        curlAnim.animateTo(0f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                    }
                } finally {
                    stateController.cancelOrResetToSettled()
                    settledPage = stateController.settledPage
                    withContext(NonCancellable) {
                        curlAnim.snapTo(0f)
                    }
                }
            }
            return
        }

        if (!latestEffectiveAnimation) {
            val committedPage = stateController.commitTransition(targetDelta)
            settledPage = committedPage
            transitionJob = coroutineScope.launch {
                curlAnim.snapTo(0f)
            }
            latestOnPageChanged(committedPage)
            return
        }

        transitionJob = coroutineScope.launch {
            var committed = false
            try {
                val startProgress = if (fromDragRelease) {
                    curlAnim.value
                } else {
                    if (targetDelta > 0) 0.02f else -0.02f
                }
                stateController.beginAnimation(startProgress)
                if (!fromDragRelease) {
                    curlAnim.snapTo(startProgress)
                }
                val targetAnimValue = if (targetDelta > 0) 1f else -1f
                curlAnim.animateTo(
                    targetValue = targetAnimValue,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
                ) {
                    stateController.updateAnimationProgress(value)
                }
                val committedPage = stateController.commitTransition(targetDelta)
                settledPage = committedPage
                committed = true
                curlAnim.snapTo(0f)
                latestOnPageChanged(committedPage)
            } catch (e: CancellationException) {
                if (!committed) {
                    stateController.cancelOrResetToSettled()
                    settledPage = stateController.settledPage
                    withContext(NonCancellable) {
                        curlAnim.snapTo(0f)
                    }
                }
                throw e
            } catch (_: Throwable) {
                if (!committed) {
                    stateController.cancelOrResetToSettled()
                    settledPage = stateController.settledPage
                    withContext(NonCancellable) {
                        curlAnim.snapTo(0f)
                    }
                }
            }
        }
    }

    val activeSettledPage = settledPage.coerceIn(0, safePageCount - 1)
    val progress = curlAnim.value
    val isTurningForward = progress > 0.002f && activeSettledPage < safePageCount - 1
    val isTurningBackward = progress < -0.002f && activeSettledPage > 0

    // Determine which page is underneath and which page is curling on top
    val topPageIndex = when {
        isTurningBackward -> (activeSettledPage - 1).coerceAtLeast(0)
        else -> activeSettledPage
    }
    val bottomPageIndex = when {
        isTurningForward -> (activeSettledPage + 1).coerceAtMost(safePageCount - 1)
        isTurningBackward -> activeSettledPage
        else -> activeSettledPage
    }

    // Active curl amount of the top sheet (0f = flat/unturned, 1f = completely turned off to the left)
    val topSheetTurnFraction = when {
        isTurningForward -> progress.coerceIn(0f, 1f)
        isTurningBackward -> (1f + progress).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                if (size.width > 0) {
                    containerWidthPx = size.width.toFloat()
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val xRatio = tapOffset.x / width
                        val curSettled = stateController.settledPage.coerceIn(0, latestPageCount - 1)
                        when {
                            xRatio >= 0.76f && curSettled < latestPageCount - 1 -> {
                                dragTouchYRatio = (tapOffset.y / size.height.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                                runPageTurnTransition(targetDelta = 1, fromDragRelease = false, durationMs = 340)
                            }
                            xRatio <= 0.24f && curSettled > 0 -> {
                                dragTouchYRatio = (tapOffset.y / size.height.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                                runPageTurnTransition(targetDelta = -1, fromDragRelease = false, durationMs = 340)
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        transitionJob?.cancel()
                        transitionJob = null
                        dragSnapJob?.cancel()
                        dragSnapJob = null
                        stateController.onDragStart()
                        settledPage = stateController.settledPage
                        dragTouchYRatio = (startOffset.y / size.height.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                    },
                    onDragCancel = {
                        dragSnapJob?.cancel()
                        dragSnapJob = null
                        runPageTurnTransition(targetDelta = 0, fromDragRelease = true, durationMs = 200)
                    },
                    onDragEnd = {
                        dragSnapJob?.cancel()
                        dragSnapJob = null
                        val delta = stateController.evaluateDragRelease(threshold = 0.18f)
                        runPageTurnTransition(targetDelta = delta, fromDragRelease = true, durationMs = 240)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!stateController.isDragging) return@detectHorizontalDragGestures
                        change.consume()
                        dragTouchYRatio = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                        val deltaFraction = -dragAmount / containerWidthPx.coerceAtLeast(180f)
                        val updatedProgress = stateController.onDragDelta(deltaFraction)
                        dragSnapJob?.cancel()
                        dragSnapJob = coroutineScope.launch {
                            if (stateController.isDragging) {
                                curlAnim.snapTo(updatedProgress)
                            }
                        }
                    }
                )
            }
    ) {
        // 1. Bottom / Revealed Page Layer (only composed when actively turning)
        if (isTurningForward || isTurningBackward) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(paperTheme.pageBg)
            ) {
                pageContent(bottomPageIndex)
            }
        }

        // 2. Top / Curling Page Layer with Realistic Page-Curl Clip, Backside Flap & Shadows
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val w = size.width
                    val h = size.height

                    if (topSheetTurnFraction <= 0.002f) {
                        // Flat page with book spine shadow & right stacked page edges
                        drawContent()
                        drawBookSpineAndEdges(w, h, paperTheme)
                    } else {
                        val foldX = (w * (1f - topSheetTurnFraction)).coerceIn(0f, w)
                        // Slight vertical tilt based on finger Y position for natural corner curl feel
                        val verticalSkew = (dragTouchYRatio - 0.5f) * w * 0.14f *
                            min(topSheetTurnFraction * 2f, (1f - topSheetTurnFraction) * 2f)
                        val topFoldX = (foldX - verticalSkew).coerceIn(0f, w)
                        val bottomFoldX = (foldX + verticalSkew).coerceIn(0f, w)

                        // Clip the visible portion of the top page to the left of the fold line
                        val visiblePagePath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(topFoldX, 0f)
                            lineTo(bottomFoldX, h)
                            lineTo(0f, h)
                            close()
                        }

                        clipPath(visiblePagePath) {
                            drawRect(color = paperTheme.pageBg)
                            this@drawWithContent.drawContent()
                        }

                        // Cast drop shadow onto the revealed bottom page to the right of the fold line
                        val shadowStartX = min(topFoldX, bottomFoldX)
                        val shadowWidth = (w * 0.14f * (1f - topSheetTurnFraction * 0.4f)).coerceAtLeast(18f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.34f * (1f - topSheetTurnFraction * 0.3f)),
                                    Color.Black.copy(alpha = 0.10f * (1f - topSheetTurnFraction * 0.3f)),
                                    Color.Transparent
                                ),
                                startX = shadowStartX,
                                endX = (shadowStartX + shadowWidth).coerceAtMost(w)
                            ),
                            topLeft = Offset(shadowStartX, 0f),
                            size = Size((shadowWidth).coerceAtMost(w - shadowStartX), h)
                        )

                        // Draw the curled backside of the turning sheet
                        val flapWidth = (w * 0.22f * min(topSheetTurnFraction * 1.8f, 1f - topSheetTurnFraction * 0.5f))
                            .coerceIn(14f, w * 0.28f)
                        val flapTopLeftX = (topFoldX - flapWidth).coerceAtLeast(0f)
                        val flapBottomLeftX = (bottomFoldX - flapWidth).coerceAtLeast(0f)

                        val backsideFlapPath = Path().apply {
                            moveTo(flapTopLeftX, 0f)
                            lineTo(topFoldX, 0f)
                            lineTo(bottomFoldX, h)
                            lineTo(flapBottomLeftX, h)
                            close()
                        }

                        drawPath(
                            path = backsideFlapPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    paperTheme.pageBackBg.copy(alpha = 0.92f),
                                    paperTheme.pageBg,
                                    paperTheme.pageBackBg
                                ),
                                startX = min(flapTopLeftX, flapBottomLeftX),
                                endX = max(topFoldX, bottomFoldX)
                            )
                        )

                        // Inner shadow to the left of the curled backside flap
                        val innerShadowWidth = 22f
                        val innerShadowStart = (min(flapTopLeftX, flapBottomLeftX) - innerShadowWidth).coerceAtLeast(0f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f)
                                ),
                                startX = innerShadowStart,
                                endX = min(flapTopLeftX, flapBottomLeftX).coerceAtLeast(innerShadowStart + 1f)
                            ),
                            topLeft = Offset(innerShadowStart, 0f),
                            size = Size(innerShadowWidth, h)
                        )

                        drawBookSpineAndEdges(w, h, paperTheme)
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(paperTheme.pageBg)
            ) {
                pageContent(topPageIndex)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBookSpineAndEdges(
    w: Float,
    h: Float,
    paperTheme: BookPaperTheme
) {
    // Left Book Spine Depth Shadow
    val spineWidth = 24f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Black.copy(alpha = if (paperTheme == BookPaperTheme.DARK) 0.42f else 0.16f),
                Color.Black.copy(alpha = if (paperTheme == BookPaperTheme.DARK) 0.12f else 0.04f),
                Color.Transparent
            ),
            startX = 0f,
            endX = spineWidth
        ),
        topLeft = Offset(0f, 0f),
        size = Size(spineWidth, h)
    )

    // Right Stacked Paper Fore-edge Lines
    val edgeWidth = 6f
    if (w > edgeWidth * 2) {
        clipRect(left = w - edgeWidth, top = 0f, right = w, bottom = h) {
            drawRect(
                color = paperTheme.borderColor.copy(alpha = 0.55f),
                topLeft = Offset(w - edgeWidth, 0f),
                size = Size(edgeWidth, h)
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.12f),
                start = Offset(w - 4f, 0f),
                end = Offset(w - 4f, h),
                strokeWidth = 1f
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.18f),
                start = Offset(w - 1.5f, 0f),
                end = Offset(w - 1.5f, h),
                strokeWidth = 1f
            )
        }
    }
}

/**
 * Complete Story & Novel Realistic Page-Turn Reader Card used inside `ReaderScreen.kt`.
 * Includes:
 * - Automatic Bengali pagination based on screen size, font family, and font size
 * - Realistic Page-Curl animation (drag, swipe, tap)
 * - Light / Sepia / Dark paper themes
 * - Page bookmark toggle & saved reading position (auto-resume)
 * - Section / Chapter quick jump sheet
 * - Page X / Y counter and slider
 * - Instant fallback to Scroll Mode if any error occurs or user toggles mode
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryNovelBookPageTurnSection(
    contentId: String,
    title: String,
    authorName: String,
    category: String,
    content: String,
    fontSizeSp: Int,
    fontFamily: FontFamily,
    paperTheme: BookPaperTheme,
    onPaperThemeChange: (BookPaperTheme) -> Unit,
    isAnimationEnabled: Boolean,
    onAnimationToggle: (Boolean) -> Unit,
    onSwitchToScrollMode: () -> Unit,
    onCurrentCharOffsetChanged: (Int) -> Unit = {},
    headerComposable: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val readerPrefs = remember(context) { LocalBookReaderPreferences(context) }
    val textMeasurer = rememberTextMeasurer()

    var pageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var innerTextBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var showSectionsSheet by remember { mutableStateOf(false) }

    val bodyTextStyle = remember(fontSizeSp, fontFamily, paperTheme) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.65f).sp,
            color = paperTheme.textColor
        )
    }

    val horizontalPaddingPx = with(density) { 40.dp.roundToPx() }
    val verticalPaddingPx = with(density) { 88.dp.roundToPx() }
    val safetyLineMarginPx = with(density) { (fontSizeSp * 0.55f).dp.roundToPx().coerceAtLeast(10) }

    val availableTextWidthPx = if (innerTextBoxSize.width > 0) {
        innerTextBoxSize.width.coerceAtLeast(200)
    } else {
        (pageBoxSize.width - horizontalPaddingPx).coerceAtLeast(240)
    }
    val availableTextHeightPx = if (innerTextBoxSize.height > 0) {
        (innerTextBoxSize.height - safetyLineMarginPx).coerceAtLeast(220)
    } else {
        (pageBoxSize.height - verticalPaddingPx - safetyLineMarginPx).coerceAtLeast(300)
    }

    val pages = remember(content, bodyTextStyle, availableTextWidthPx, availableTextHeightPx) {
        BengaliBookPaginator.paginateText(
            rawContent = content,
            textMeasurer = textMeasurer,
            textStyle = bodyTextStyle,
            availableWidthPx = availableTextWidthPx,
            availableHeightPx = availableTextHeightPx
        )
    }

    val sections = remember(pages, title) {
        BengaliBookPaginator.extractSections(pages, title)
    }

    // Track current reading position by character offset so font size / rotation changes never lose position
    var currentCharOffset by remember(contentId) {
        mutableIntStateOf(readerPrefs.getSavedCharOffset(contentId))
    }

    LaunchedEffect(currentCharOffset) {
        onCurrentCharOffsetChanged(currentCharOffset)
    }

    val currentPageIndex = remember(pages, currentCharOffset) {
        BengaliBookPaginator.findPageIndexForCharOffset(pages, currentCharOffset)
    }

    var bookmarkedOffsets by remember(contentId) {
        mutableStateOf(readerPrefs.getBookmarkedCharOffsets(contentId))
    }

    val currentPageObj = pages.getOrNull(currentPageIndex) ?: BookTextPage(0, 0, content.length, content)
    val isCurrentPageBookmarked = remember(bookmarkedOffsets, currentPageObj) {
        bookmarkedOffsets.any {
            it in currentPageObj.startCharOffset until max(currentPageObj.startCharOffset + 1, currentPageObj.endCharOffset)
        }
    }

    fun goToPage(targetPage: Int) {
        val safePage = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val targetOffset = pages.getOrNull(safePage)?.startCharOffset ?: 0
        currentCharOffset = targetOffset
        readerPrefs.saveReadingPosition(contentId, safePage, targetOffset)
        onCurrentCharOffsetChanged(targetOffset)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("realistic_book_page_turn_section")
    ) {
        // Optional header metadata bar on top of the book reader
        if (headerComposable != null) {
            headerComposable()
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Book Page Container Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = paperTheme.pageBg),
            border = BorderStroke(1.dp, paperTheme.borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 470.dp, max = 640.dp)
                .onSizeChanged { pageBoxSize = it }
        ) {
            RealisticPageCurlPager(
                pageCount = pages.size,
                currentPage = currentPageIndex,
                onPageChanged = { newPage -> goToPage(newPage) },
                paperTheme = paperTheme,
                isAnimationEnabled = isAnimationEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(520.dp)
            ) { renderedPageIdx ->
                key(renderedPageIdx, fontSizeSp) {
                    val pageData = pages.getOrNull(renderedPageIdx) ?: currentPageObj
                    val pageBookmarked = bookmarkedOffsets.any {
                        it in pageData.startCharOffset until max(pageData.startCharOffset + 1, pageData.endCharOffset)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Running Book Header (Book Title + Bookmark ribbon)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (renderedPageIdx == 0) "$category • $authorName" else title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = paperTheme.subTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        bookmarkedOffsets = readerPrefs.toggleBookmarkAtCharOffset(
                                            contentId = contentId,
                                            startCharOffset = pageData.startCharOffset,
                                            endCharOffset = pageData.endCharOffset
                                        )
                                    },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("book_page_bookmark_btn")
                                ) {
                                    Icon(
                                        imageVector = if (pageBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "পৃষ্ঠা বুকমার্ক",
                                        tint = if (pageBookmarked) paperTheme.accentColor else paperTheme.subTextColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = paperTheme.borderColor.copy(alpha = 0.6f),
                            thickness = 0.7.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Main Paginated Bengali Text Body (Measured via innerTextBoxSize for 1:1 height accuracy)
                        val pageSafetyScrollState = rememberScrollState(0)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onSizeChanged { sz ->
                                    if (sz.width > 0 && sz.height > 0 && renderedPageIdx == currentPageIndex) {
                                        if (innerTextBoxSize.width != sz.width || innerTextBoxSize.height != sz.height) {
                                            innerTextBoxSize = sz
                                        }
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(pageSafetyScrollState)
                            ) {
                                Text(
                                    text = pageData.text,
                                    style = bodyTextStyle,
                                    color = paperTheme.textColor,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        HorizontalDivider(
                            color = paperTheme.borderColor.copy(alpha = 0.5f),
                            thickness = 0.7.dp
                        )

                        // Running Book Footer (Swipe hint + Bengali Page Counter)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⇄ পাতা টেনে বা কোণায় ছুঁয়ে উল্টান",
                                style = MaterialTheme.typography.labelSmall,
                                color = paperTheme.subTextColor.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "পৃষ্ঠা ${BengaliCalendarService.toBengaliNumerals(renderedPageIdx + 1)} / ${BengaliCalendarService.toBengaliNumerals(pages.size)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = paperTheme.textColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom Reader Navigation & Quick Controls Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = paperTheme.surfaceBg,
            border = BorderStroke(1.dp, paperTheme.borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPageIndex > 0) goToPage(currentPageIndex - 1) },
                        enabled = currentPageIndex > 0,
                        modifier = Modifier.testTag("book_prev_page_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "আগের পৃষ্ঠা",
                            tint = if (currentPageIndex > 0) paperTheme.textColor else paperTheme.subTextColor.copy(alpha = 0.35f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "পৃষ্ঠা ${BengaliCalendarService.toBengaliNumerals(currentPageIndex + 1)} / ${BengaliCalendarService.toBengaliNumerals(pages.size)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = paperTheme.textColor
                        )

                        if (sections.size > 1 || bookmarkedOffsets.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = paperTheme.pageBg,
                                border = BorderStroke(1.dp, paperTheme.borderColor),
                                modifier = Modifier
                                    .clickable { showSectionsSheet = true }
                                    .testTag("book_sections_toc_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FormatListBulleted,
                                        contentDescription = "পর্ব ও বুকমার্ক",
                                        tint = paperTheme.textColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "সূচি",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = paperTheme.textColor
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { if (currentPageIndex < pages.size - 1) goToPage(currentPageIndex + 1) },
                        enabled = currentPageIndex < pages.size - 1,
                        modifier = Modifier.testTag("book_next_page_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "পরের পৃষ্ঠা",
                            tint = if (currentPageIndex < pages.size - 1) paperTheme.textColor else paperTheme.subTextColor.copy(alpha = 0.35f)
                        )
                    }
                }

                if (pages.size > 1) {
                    Slider(
                        value = currentPageIndex.toFloat(),
                        onValueChange = { value -> goToPage(value.toInt()) },
                        valueRange = 0f..(pages.size - 1).toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = paperTheme.accentColor,
                            activeTrackColor = paperTheme.accentColor,
                            inactiveTrackColor = paperTheme.subTextColor.copy(alpha = 0.25f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Quick Theme (Light / Sepia / Dark), Animation On/Off, and Scroll Mode Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookPaperTheme.entries.forEach { themeOption ->
                            val isSelected = paperTheme == themeOption
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = themeOption.pageBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) paperTheme.accentColor else themeOption.borderColor
                                ),
                                modifier = Modifier
                                    .clickable { onPaperThemeChange(themeOption) }
                                    .testTag("paper_theme_${themeOption.id.lowercase()}")
                            ) {
                                Text(
                                    text = themeOption.labelBn,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = themeOption.textColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Animation On / Off Toggle
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = paperTheme.pageBg,
                            border = BorderStroke(1.dp, paperTheme.borderColor),
                            modifier = Modifier
                                .clickable { onAnimationToggle(!isAnimationEnabled) }
                                .testTag("toggle_page_curl_anim_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAnimationEnabled) Icons.Default.MotionPhotosOn else Icons.Default.MotionPhotosOff,
                                    contentDescription = "অ্যানিমেশন চালু বা বন্ধ",
                                    tint = paperTheme.textColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isAnimationEnabled) "ভাঁজ: চালু" else "ভাঁজ: বন্ধ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperTheme.textColor
                                )
                            }
                        }

                        // Switch back to Scroll Mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = paperTheme.pageBg,
                            border = BorderStroke(1.dp, paperTheme.borderColor),
                            modifier = Modifier
                                .clickable { onSwitchToScrollMode() }
                                .testTag("switch_to_scroll_mode_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = "স্ক্রল মোডে ফিরে যান",
                                    tint = paperTheme.textColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "স্ক্রল",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = paperTheme.textColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Sections & Bookmarks Quick Navigation Sheet
    if (showSectionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSectionsSheet = false },
            containerColor = paperTheme.surfaceBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "📑 সূচিপত্র ও বুকমার্ক করা পৃষ্ঠা",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = paperTheme.textColor
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (bookmarkedOffsets.isNotEmpty()) {
                    Text(
                        text = "🔖 বুকমার্ক করা পৃষ্ঠাসমূহ",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = paperTheme.accentColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    bookmarkedOffsets.sorted().forEach { offset ->
                        val bPage = BengaliBookPaginator.findPageIndexForCharOffset(pages, offset)
                        val preview = pages.getOrNull(bPage)?.text?.take(55)?.replace("\n", " ") ?: ""
                        Surface(
                            onClick = {
                                showSectionsSheet = false
                                goToPage(bPage)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = paperTheme.pageBg,
                            border = BorderStroke(1.dp, paperTheme.borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "পৃষ্ঠা ${BengaliCalendarService.toBengaliNumerals(bPage + 1)}: $preview...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = paperTheme.textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = paperTheme.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "📖 পর্ব ও পৃষ্ঠা তালিকা",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = paperTheme.textColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                sections.forEach { sec ->
                    Surface(
                        onClick = {
                            showSectionsSheet = false
                            goToPage(sec.pageIndex)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sec.pageIndex == currentPageIndex) paperTheme.accentColor.copy(alpha = 0.15f) else paperTheme.pageBg,
                        border = BorderStroke(1.dp, paperTheme.borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sec.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = paperTheme.textColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "পৃষ্ঠা ${BengaliCalendarService.toBengaliNumerals(sec.pageIndex + 1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = paperTheme.subTextColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
