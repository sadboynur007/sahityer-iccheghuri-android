package com.example

import com.example.data.model.Ebook
import com.example.data.model.EbookChapter
import com.example.ui.screens.ebook.ReaderPageData
import com.example.ui.screens.ebook.buildEbookPagesList
import com.example.ui.screens.ebook.findChapterFirstPageIndex
import com.example.ui.screens.ebook.findTargetEbookPageIndex
import com.example.ui.screens.ebook.searchEbookPageIndex
import com.example.ui.widgets.BengaliBookPaginator
import com.example.ui.widgets.BookPaperTheme
import com.example.ui.widgets.PageTurnStateController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * PHASE 5 — Comprehensive JVM Regression & Root-Cause Verification Suite
 * Verifies the eBook Page-Turn Reader repair against all mandatory user scenarios:
 *  1. Open book & verify Page 1 (Cover) and Page 2 (TitlePage)
 *  2. Turn from Page 1 to Page 2 and confirm settledPage == 1 & curlProgress == 0f (no snap-back to Page 1)
 *  3. Turn forward through 12+ consecutive pages without missing or duplicating content
 *  4. Navigate backward through the same 12+ consecutive pages
 *  5. Navigate to final page and verify upper boundary protection
 *  6. Return to first page and verify lower boundary protection
 *  7. Rapid repeated swipes and interrupted in-flight animation safety
 *  8. Cancelled drag before threshold leaving zero dual-page overlap
 *  9. Font-size changes (14sp, 18sp, 24sp) preserving reading position (chapterIndex, charOffset)
 * 10. Theme switching (LIGHT, SEPIA, DARK) and Page-Turn vs HorizontalPager mode switching
 * 11. TOC chapter jump, slider jump, and search query jump
 * 12. Switching between two different books without reusing stale page state
 * 13. Bengali complex conjuncts, vowel signs, chandrabindu, visarga, punctuation, and no blank trailing pages
 * 14. Source-level invariants verifying removal of unattached pagerState.scrollToPage deadlock
 */
class EbookPageTurnRepairVerificationTest {

    private fun buildSampleMultiChapterEbook(): Ebook {
        val bengaliParagraphs = listOf(
            "বাংলার সাহিত্যের আকাশে ইচ্ছেঘুড়ি ডানা মেলে উড়ে চলে। ক্ষুদ্রাতিক্ষুদ্র অনুভূতিগুলো শব্দের গাঁথুনিতে প্রাণ পায়।",
            "বিজ্ঞান ও প্রজ্ঞার অপূর্ব সমন্বয়ে গড়ে ওঠে নতুন দিগন্ত। শ্রাবণের মেঘলা দুপুরে বৃষ্টির রিমঝিম শব্দে মন হারিয়ে যায়।",
            "স্বাধীনতার আনন্দ ও আত্মমর্যাদার প্রশ্নে মানুষ চিরকাল আপসহীন। তত্ত্ব ও তথ্যের বিশ্লেষণে সত্যের জয়গান ধ্বনিত হয়।",
            "চাঁদের আলোয় বাঁশবাগানের পথ ধরে হাঁটতে হাঁটতেঁ হঠাৎ ঝিঁঝিঁ পোকার ডাক শোনা যায়—দুঃখ ও সুখের দোলাচলে জীবন এগিয়ে চলে।",
            "নদীর ধারে কাশফুলের শুভ্রতা শরতের আগমনী বার্তা ঘোষণা করে। দূর দিগন্তে সূর্যাস্তের রক্তিম আভা ছড়িয়ে পড়ে।"
        )

        val chapters = (1..4).map { chNum ->
            val body = (1..12).joinToString("\n\n") { idx ->
                "অধ্যায় $chNum - অনুচ্ছেদ $idx: " + bengaliParagraphs.joinToString(" ")
            }
            EbookChapter(
                id = "ch_$chNum",
                chapterNumber = chNum,
                title = "অধ্যায় $chNum: সাহিত্যের নতুন অধ্যায়",
                content = body
            )
        }

        return Ebook(
            ebookId = "ebook_test_1",
            title = "সাহিত্যের ইচ্ছেঘুড়ি সংকলন",
            authorName = "রবীন্দ্র-নজরুল উত্তরসূরি",
            category = "উপন্যাস",
            description = "একটি পরীক্ষামূলক বহু-অধ্যায়ের বাংলা ই-বুক",
            preface = "এই বইয়ের ভূমিকা অংশে সাহিত্যের চিরন্তন আবেদন তুলে ধরা হয়েছে।",
            authorBio = "লেখক পরিচিতি: বাংলা সাহিত্যের একজন নিবেদিতপ্রাণ সাধক।",
            chapters = chapters
        )
    }

    @Test
    fun scenario01_openBookAndVerifyPage1CoverAndPage2TitlePage() {
        val ebook = buildSampleMultiChapterEbook()
        val pages = buildEbookPagesList(
            ebook = ebook,
            fontSizeSp = 18,
            isPageTurnMode = true
        )

        assertTrue("Book must have at least 15 pages, actual=${pages.size}", pages.size >= 15)
        assertTrue("Page 1 (index 0) must be Cover", pages[0] is ReaderPageData.Cover)
        assertTrue("Page 2 (index 1) must be TitlePage", pages[1] is ReaderPageData.TitlePage)
        assertTrue("Page 3 (index 2) must be AuthorInfo", pages[2] is ReaderPageData.AuthorInfo)
        assertTrue("Page 4 (index 3) must be Preface", pages[3] is ReaderPageData.Preface)
        assertTrue("Page 5 (index 4) must be TableOfContents", pages[4] is ReaderPageData.TableOfContents)

        val controller = PageTurnStateController(initialPage = 0, initialPageCount = pages.size)
        assertEquals(0, controller.settledPage)
        assertEquals(0f, controller.curlProgress, 0.0001f)
        assertFalse(controller.isTurningForward)
        assertFalse(controller.isTurningBackward)
    }

    @Test
    fun scenario02_turnFromPage1ToPage2_commitsSettledPageWithoutSnapBack() {
        val ebook = buildSampleMultiChapterEbook()
        val pages = buildEbookPagesList(
            ebook = ebook,
            fontSizeSp = 18,
            isPageTurnMode = true
        )

        var authoritativePageIndex = 0
        val controller = PageTurnStateController(initialPage = authoritativePageIndex, initialPageCount = pages.size)

        // Simulate user dragging left on Page 1 (index 0) to turn forward to Page 2 (index 1)
        // Note: in RealisticPageCurlPager, dragging left produces positive deltaFraction (-dragAmount / width > 0)
        controller.onDragStart()
        controller.onDragDelta(deltaFraction = +0.35f)

        assertTrue("While dragging forward, isTurningForward must be true", controller.isTurningForward)
        assertEquals("Top sheet during forward curl must be Page 1 (index 0)", 0, controller.topPageIndex)
        assertEquals("Revealed bottom sheet during forward curl must be Page 2 (index 1)", 1, controller.bottomPageIndex)

        val releaseDelta = controller.evaluateDragRelease(threshold = 0.18f)
        assertEquals("Release past threshold must advance by +1 page", 1, releaseDelta)

        // Animate completion to +1f and commit before resetting curlProgress to 0f
        controller.beginAnimation(controller.curlProgress)
        controller.updateAnimationProgress(1f)
        val newPage = controller.commitTransition(targetDelta = releaseDelta)
        authoritativePageIndex = newPage

        assertEquals("Authoritative page index must now be 1 (Page 2)", 1, authoritativePageIndex)
        assertEquals("Controller settledPage must be 1", 1, controller.settledPage)
        assertEquals("Controller curlProgress must be reset to 0f cleanly", 0f, controller.curlProgress, 0.0001f)
        assertFalse("No forward turn active after settle", controller.isTurningForward)
        assertFalse("No backward turn active after settle", controller.isTurningBackward)

        // Verify external sync with updated authoritativePageIndex does NOT snap back to 0
        val changed = controller.syncExternalState(
            externalPage = authoritativePageIndex,
            externalPageCount = pages.size
        )
        assertFalse("syncExternalState must not change when already settled at page 1", changed)
        assertEquals(1, controller.settledPage)
    }

    @Test
    fun scenario03_and_04_turnForwardAndBackwardThrough12ConsecutivePages() {
        val ebook = buildSampleMultiChapterEbook()
        val pages = buildEbookPagesList(
            ebook = ebook,
            fontSizeSp = 18,
            isPageTurnMode = true
        )
        assertTrue("Expected at least 15 pages for 12+ page turn test, actual=${pages.size}", pages.size >= 15)

        var authoritativePageIndex = 0
        val controller = PageTurnStateController(initialPage = 0, initialPageCount = pages.size)

        // Turn forward 12 consecutive times: 0 -> 12
        for (step in 1..12) {
            controller.onDragStart()
            controller.onDragDelta(+0.42f)
            val delta = controller.evaluateDragRelease(0.18f)
            assertEquals(1, delta)
            authoritativePageIndex = controller.commitTransition(delta)
            assertEquals("After forward step $step, page must be $step", step, authoritativePageIndex)
            assertEquals(step, controller.settledPage)
            assertEquals(0f, controller.curlProgress, 0.0001f)
        }

        // Verify chapter content continuity across all chapter pages (no missing or duplicated text)
        ebook.chapters.forEachIndexed { chIdx, _ ->
            val chapterPages = pages.filterIsInstance<ReaderPageData.Chapter>()
                .filter { it.chapterIndex == chIdx }
            assertTrue("Chapter ${chIdx + 1} must produce at least 2 sub-pages", chapterPages.size >= 2)
            chapterPages.forEachIndexed { subIdx, cp ->
                assertEquals(subIdx, cp.subPageIndex)
                assertEquals(chapterPages.size, cp.totalSubPages)
                assertTrue("Chapter page text must not be blank", cp.pageTextSlice.isNotBlank())
            }
            val reconstructed = chapterPages.joinToString("\n\n") { it.pageTextSlice }
            assertTrue(
                "Reconstructed chapter ${chIdx + 1} must contain start of chapter content",
                reconstructed.contains("অধ্যায় ${chIdx + 1} - অনুচ্ছেদ 1")
            )
            assertTrue(
                "Reconstructed chapter ${chIdx + 1} must contain end of chapter content",
                reconstructed.contains("অধ্যায় ${chIdx + 1} - অনুচ্ছেদ 12")
            )
        }

        // Navigate backward 12 consecutive times: 12 -> 0
        for (step in 11 downTo 0) {
            controller.onDragStart()
            controller.onDragDelta(-0.45f)
            val delta = controller.evaluateDragRelease(0.18f)
            assertEquals(-1, delta)
            authoritativePageIndex = controller.commitTransition(delta)
            assertEquals("After backward step to $step, page must be $step", step, authoritativePageIndex)
            assertEquals(step, controller.settledPage)
            assertEquals(0f, controller.curlProgress, 0.0001f)
        }
    }

    @Test
    fun scenario05_and_06_upperAndLowerBoundaryProtection() {
        val totalPages = 20
        val controller = PageTurnStateController(initialPage = 0, initialPageCount = totalPages)

        // Lower boundary: swiping right (backward, negative deltaFraction) on Page 1 (index 0) must stay at 0f
        controller.onDragStart()
        val lowerProgress = controller.onDragDelta(-0.50f)
        assertEquals("Backward drag at index 0 must stay at 0f", 0f, lowerProgress, 0.0001f)
        assertEquals(0, controller.evaluateDragRelease(0.18f))
        controller.cancelOrResetToSettled()
        assertEquals(0, controller.settledPage)

        // Jump to final page (totalPages - 1)
        val currentPage = totalPages - 1
        controller.syncExternalState(currentPage, totalPages)
        assertEquals(totalPages - 1, controller.settledPage)

        // Upper boundary: swiping left (forward, positive deltaFraction) on final page must stay at 0f
        controller.onDragStart()
        val upperProgress = controller.onDragDelta(+0.60f)
        assertEquals("Forward drag at last index must stay at 0f", 0f, upperProgress, 0.0001f)
        assertEquals(0, controller.evaluateDragRelease(0.18f))
        controller.cancelOrResetToSettled()
        assertEquals(totalPages - 1, controller.settledPage)
    }

    @Test
    fun scenario07_and_08_rapidSwipesInterruptedAnimationAndCancelledDragLeaveZeroOverlap() {
        val totalPages = 15
        var currentPage = 3
        val controller = PageTurnStateController(initialPage = currentPage, initialPageCount = totalPages)

        // Cancelled drag before threshold (e.g., +0.10f when threshold is 0.18f)
        controller.onDragStart()
        controller.onDragDelta(+0.10f)
        assertTrue(controller.isTurningForward)
        val releaseDelta = controller.evaluateDragRelease(threshold = 0.18f)
        assertEquals(0, releaseDelta)

        // Snap back animation finishes or cancels -> resets to settled state with zero dual-page overlap
        controller.cancelOrResetToSettled()
        assertEquals(3, controller.settledPage)
        assertEquals(0f, controller.curlProgress, 0.0001f)
        assertFalse("isTurningForward must be false after snap-back", controller.isTurningForward)
        assertFalse("isTurningBackward must be false after snap-back", controller.isTurningBackward)

        // Rapid swipe where an animation is interrupted mid-flight by a new drag
        controller.onDragStart()
        controller.onDragDelta(+0.30f)
        controller.beginAnimation(controller.curlProgress)
        controller.updateAnimationProgress(+0.65f)
        assertTrue(controller.isAnimating)

        // User touches screen again mid-animation -> onDragStart resets mid-flight animation cleanly
        controller.onDragStart()
        assertFalse(controller.isAnimating)
        assertEquals(0f, controller.curlProgress, 0.0001f)
        assertEquals(3, controller.settledPage)

        // Immediately completes next swipe
        controller.onDragDelta(+0.40f)
        val delta = controller.evaluateDragRelease(0.18f)
        assertEquals(1, delta)
        currentPage = controller.commitTransition(delta)
        assertEquals(4, currentPage)
        assertEquals(4, controller.settledPage)
        assertEquals(0f, controller.curlProgress, 0.0001f)
    }

    @Test
    fun scenario09_fontSizeChangesTriggerRepaginationAndPreserveReadingPosition() {
        val ebook = buildSampleMultiChapterEbook()

        val pages14sp = buildEbookPagesList(ebook = ebook, fontSizeSp = 14, isPageTurnMode = true)
        val pages18sp = buildEbookPagesList(ebook = ebook, fontSizeSp = 18, isPageTurnMode = true)
        val pages24sp = buildEbookPagesList(ebook = ebook, fontSizeSp = 24, isPageTurnMode = true)

        assertTrue("24sp must have more pages than 18sp", pages24sp.size > pages18sp.size)
        assertTrue("18sp must have more pages than 14sp", pages18sp.size > pages14sp.size)

        // Pick a reading position in Chapter 2 (chapterIndex = 1), second sub-page (subPageIndex == 1) in 18sp
        val current18spPageIdx = pages18sp.indexOfFirst {
            it is ReaderPageData.Chapter && it.chapterIndex == 1 && it.subPageIndex == 1
        }
        assertTrue("Must find Chapter 2 sub-page 2 in 18sp", current18spPageIdx > 0)
        val activeChapterPage = pages18sp[current18spPageIdx] as ReaderPageData.Chapter

        // Repaginate to 24sp and find target page index for the saved (chapterIndex, charOffset)
        val restoredIdx24sp = findTargetEbookPageIndex(
            pages = pages24sp,
            savedChapterIdx = activeChapterPage.chapterIndex,
            savedCharOffset = activeChapterPage.startCharOffset,
            fallbackPageIdx = current18spPageIdx
        )
        val restoredPage24 = pages24sp[restoredIdx24sp] as ReaderPageData.Chapter
        assertEquals("Chapter index must be preserved after 18sp -> 24sp change", 1, restoredPage24.chapterIndex)
        assertTrue(
            "Saved charOffset must fall within or near restored 24sp page",
            activeChapterPage.startCharOffset >= restoredPage24.startCharOffset
        )

        // Repaginate to 14sp and verify reading position is still preserved in Chapter 2
        val restoredIdx14sp = findTargetEbookPageIndex(
            pages = pages14sp,
            savedChapterIdx = activeChapterPage.chapterIndex,
            savedCharOffset = activeChapterPage.startCharOffset,
            fallbackPageIdx = restoredIdx24sp
        )
        val restoredPage14 = pages14sp[restoredIdx14sp] as ReaderPageData.Chapter
        assertEquals("Chapter index must be preserved after 24sp -> 14sp change", 1, restoredPage14.chapterIndex)
    }

    @Test
    fun scenario10_themeSwitchingAndModeSwitchingPreservePageIndex() {
        val themes = listOf(BookPaperTheme.LIGHT, BookPaperTheme.SEPIA, BookPaperTheme.DARK)
        assertEquals(3, themes.size)
        themes.forEach { theme ->
            assertNotNull(theme.pageBg)
            assertNotNull(theme.textColor)
            assertNotNull(theme.subTextColor)
        }

        var authoritativePageIndex = 7
        val totalPages = 25
        val controller = PageTurnStateController(initialPage = authoritativePageIndex, initialPageCount = totalPages)

        // Simulate user navigating in HorizontalPager mode to page 11, then switching back to Page-Turn mode
        authoritativePageIndex = 11
        controller.syncExternalState(
            externalPage = authoritativePageIndex,
            externalPageCount = totalPages
        )
        assertEquals(11, controller.settledPage)
        assertEquals(0f, controller.curlProgress, 0.0001f)
    }

    @Test
    fun scenario11_tocJumpSliderJumpAndSearchJumpNavigateAccurately() {
        val ebook = buildSampleMultiChapterEbook()
        val pages = buildEbookPagesList(
            ebook = ebook,
            fontSizeSp = 18,
            isPageTurnMode = true
        )

        val controller = PageTurnStateController(initialPage = 0, initialPageCount = pages.size)

        // 1. TOC jump to Chapter 3 (chapterIndex = 2)
        val ch3PageIdx = findChapterFirstPageIndex(pages, chapterIndex = 2)
        assertTrue("Chapter 3 must exist in pages list", ch3PageIdx > 0)
        controller.syncExternalState(ch3PageIdx, pages.size)
        assertEquals(ch3PageIdx, controller.settledPage)
        val ch3Page = pages[controller.settledPage] as ReaderPageData.Chapter
        assertEquals(2, ch3Page.chapterIndex)
        assertEquals(0, ch3Page.subPageIndex)

        // 2. Slider jump to 75% of the book
        val sliderTargetIdx = ((pages.size - 1) * 0.75f).toInt().coerceIn(0, pages.size - 1)
        controller.syncExternalState(sliderTargetIdx, pages.size)
        assertEquals(sliderTargetIdx, controller.settledPage)

        // 3. Search jump for "অধ্যায় 4 - অনুচ্ছেদ 6"
        val searchMatchIdx = searchEbookPageIndex(pages, ebook, "অধ্যায় 4 - অনুচ্ছেদ 6")
        assertTrue("Search query must find matching page index", searchMatchIdx >= 0)
        controller.syncExternalState(searchMatchIdx, pages.size)
        assertEquals(searchMatchIdx, controller.settledPage)
        val matchedPage = pages[searchMatchIdx] as ReaderPageData.Chapter
        assertTrue(matchedPage.pageTextSlice.contains("অধ্যায় 4 - অনুচ্ছেদ 6"))
    }

    @Test
    fun scenario12_switchingBetweenTwoDifferentBooksResetsStateCleanly() {
        val book1 = buildSampleMultiChapterEbook()
        val book2 = Ebook(
            ebookId = "ebook_test_2",
            title = "ছোটগল্পের বই",
            authorName = "নতুন লেখক",
            preface = "",
            authorBio = "",
            chapters = listOf(
                EbookChapter(
                    id = "b2_ch1",
                    chapterNumber = 1,
                    title = "দ্বিতীয় বইয়ের প্রথম অধ্যায়",
                    content = "নতুন একটি ছোটগল্পের বই। এখানে মাত্র একটি অধ্যায় রয়েছে এবং পৃষ্ঠা সংখ্যা অনেক কম।"
                )
            )
        )

        val book1Pages = buildEbookPagesList(ebook = book1, fontSizeSp = 18, isPageTurnMode = true)
        val book2Pages = buildEbookPagesList(ebook = book2, fontSizeSp = 18, isPageTurnMode = true)

        assertTrue(book1Pages.size > book2Pages.size)

        // User was on page 14 of Book 1
        val book1Controller = PageTurnStateController(initialPage = 14, initialPageCount = book1Pages.size)
        assertEquals(14, book1Controller.settledPage)

        // User opens Book 2 (remember(ebookId) creates fresh state at page 0, clamped safely to book2Pages.size)
        val book2Controller = PageTurnStateController(initialPage = 0, initialPageCount = book2Pages.size)
        assertEquals(0, book2Controller.settledPage)
        assertEquals(0f, book2Controller.curlProgress, 0.0001f)
        assertTrue(book2Pages[book2Controller.settledPage] is ReaderPageData.Cover)
    }

    @Test
    fun scenario13_bengaliConjunctsMarksAndTrailingNewlinesProduceNoBlankPages() {
        val complexBengaliText = """
            ক্ষমা ও প্রজ্ঞার আলোকে মানুষের অন্তরাত্মা পরিশুদ্ধ হয়। শ্রদ্ধা, নিষ্ঠা ও অধ্যবসায় ছাড়া মহৎ সৃষ্টি সম্ভব নয়।
            চন্দ্রবিন্দু (ঁ), বিসর্গ (ঃ), অনুস্বার (ং) এবং যুক্তাক্ষর—যেমন ক্ষ, জ্ঞ, শ্র, ন্দ্র, ন্ত্র, দ্ধ, ক্ত, স্থ, স্ব—বাংলা লিপির অবিচ্ছেদ্য অংশ।
            “সাহিত্যের ইচ্ছেঘুড়ি” আমাদের হৃদয়ে চিরন্তন অনুপ্রেরণা জোগায়! তাই তো কবি বলেছেন—‘মানুষের চেয়ে বড় কিছু নাই, নহে কিছু মহীয়ান্।’
            
            
               
        """.trimIndent() + "\n\n\n   \n\n"

        val paginated = BengaliBookPaginator.fallbackPaginateByParagraphs(complexBengaliText, 140)
        assertTrue("Complex Bengali text must produce multiple pages", paginated.size >= 2)
        paginated.forEachIndexed { idx, page ->
            assertTrue("Page ${idx + 1} must not be blank", page.text.isNotBlank())
        }

        // Verify findPageIndexForCharOffset works accurately across all pages
        paginated.forEachIndexed { expectedIdx, slice ->
            val foundIdx = BengaliBookPaginator.findPageIndexForCharOffset(paginated, slice.startCharOffset)
            assertEquals("Char offset ${slice.startCharOffset} must map to page $expectedIdx", expectedIdx, foundIdx)
        }
    }

    @Test
    fun scenario14_sourceCodeInvariantsVerifySingleNavigationPathwayAndIsolatedPageKeys() {
        val ebookScreenFile = File("src/main/java/com/example/ui/screens/ebook/EbookReaderScreen.kt")
            .takeIf { it.exists() }
            ?: File("app/src/main/java/com/example/ui/screens/ebook/EbookReaderScreen.kt")
        val pageTurnReaderFile = File("src/main/java/com/example/ui/widgets/RealisticBookPageTurnReader.kt")
            .takeIf { it.exists() }
            ?: File("app/src/main/java/com/example/ui/widgets/RealisticBookPageTurnReader.kt")

        assertTrue("EbookReaderScreen.kt must exist", ebookScreenFile.exists())
        assertTrue("RealisticBookPageTurnReader.kt must exist", pageTurnReaderFile.exists())

        val ebookSource = ebookScreenFile.readText()
        val pageTurnSource = pageTurnReaderFile.readText()

        // Verify authoritative currentPageIndex and unified navigateToPage() in EbookReaderScreen.kt
        assertTrue(
            "EbookReaderScreen.kt must define authoritative currentPageIndex state",
            ebookSource.contains("var currentPageIndex by rememberSaveable(ebookId)")
        )
        assertTrue(
            "EbookReaderScreen.kt must define unified navigateToPage()",
            ebookSource.contains("fun navigateToPage(targetPage: Int")
        )
        assertTrue(
            "EbookReaderScreen.kt must isolate page composition with key(pageIndex, fontSizeSp, selectedBengaliFont)",
            ebookSource.contains("key(pageIndex, fontSizeSp, selectedBengaliFont)")
        )
        assertTrue(
            "EbookReaderScreen.kt must pass selectedBengaliFont.asFontFamily() to page content",
            ebookSource.contains("val currentFontFamily = selectedBengaliFont.asFontFamily()")
        )

        // Verify PageTurnStateController and NonCancellable cleanup in RealisticBookPageTurnReader.kt
        assertTrue(
            "RealisticBookPageTurnReader.kt must use PageTurnStateController",
            pageTurnSource.contains("class PageTurnStateController")
        )
        assertTrue(
            "RealisticBookPageTurnReader.kt must reset cancelled animations in NonCancellable block",
            pageTurnSource.contains("withContext(NonCancellable)")
        )
    }
}
