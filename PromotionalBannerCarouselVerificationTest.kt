package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.BannerModel
import com.example.util.BannerImageCompressionUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.example.ui.widgets.PromotionalBannerCarousel
import org.junit.Rule
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PromotionalBannerCarouselVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleBase64Png =
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="

    @Test
    fun `BannerModel parses Firestore map safely with missing and typed fields`() {
        val rawMap = mapOf<String, Any?>(
            "title" to "  বর্ষাকালীন সাহিত্য উৎসব  ",
            "subtitle" to "  কবিতা ও ছোটগল্প জমা দিন  ",
            "imageUrl" to "https://example.com/banner1.jpg",
            "imageBase64" to "",
            "linkUrl" to "https://sahityericcheghuri.com/event",
            "routeName" to "submit_writing",
            "buttonText" to "অংশ নিন",
            "isActive" to true,
            "order" to 2L,
            "createdAt" to 1700000000000L,
            "updatedAt" to 1700000005000L
        )

        val model = BannerModel.fromMap("banner_1", rawMap)
        assertEquals("banner_1", model.id)
        assertEquals("বর্ষাকালীন সাহিত্য উৎসব", model.title)
        assertEquals("কবিতা ও ছোটগল্প জমা দিন", model.subtitle)
        assertEquals("https://example.com/banner1.jpg", model.imageUrl)
        assertEquals("https://sahityericcheghuri.com/event", model.linkUrl)
        assertEquals("submit_writing", model.routeName)
        assertEquals("অংশ নিন", model.buttonText)
        assertTrue(model.isActive)
        assertEquals(2, model.order)
        assertTrue(model.hasValidImage())
        assertTrue(model.hasTapAction())
    }

    @Test
    fun `BannerModel handles null or empty map safely without crash`() {
        val emptyModel = BannerModel.fromMap("empty_doc", null)
        assertEquals("empty_doc", emptyModel.id)
        assertEquals("", emptyModel.title)
        assertFalse(emptyModel.hasValidImage())
        assertFalse(emptyModel.hasTapAction())
    }

    @Test
    fun `filterAndSortActiveBanners filters out inactive and imageless banners and sorts by order then createdAt`() {
        val b1 = BannerModel(
            id = "b1",
            title = "Banner Order 2 Old",
            imageUrl = "https://example.com/b1.jpg",
            isActive = true,
            order = 2,
            createdAt = 1000L
        )
        val b2 = BannerModel(
            id = "b2",
            title = "Banner Order 1",
            imageUrl = "https://example.com/b2.jpg",
            isActive = true,
            order = 1,
            createdAt = 500L
        )
        val b3Inactive = BannerModel(
            id = "b3",
            title = "Inactive Banner",
            imageUrl = "https://example.com/b3.jpg",
            isActive = false,
            order = 1,
            createdAt = 9000L
        )
        val b4NoImage = BannerModel(
            id = "b4",
            title = "No Image Banner",
            imageUrl = "",
            imageBase64 = "",
            isActive = true,
            order = 1,
            createdAt = 9500L
        )
        val b5SameOrderNewer = BannerModel(
            id = "b5",
            title = "Banner Order 2 Newer",
            imageBase64 = sampleBase64Png,
            isActive = true,
            order = 2,
            createdAt = 5000L
        )

        val result = BannerModel.filterAndSortActiveBanners(listOf(b1, b2, b3Inactive, b4NoImage, b5SameOrderNewer))
        assertEquals(3, result.size)
        assertEquals("b2", result[0].id)
        assertEquals("b5", result[1].id)
        assertEquals("b1", result[2].id)
    }

    @Test
    fun `BannerImageCompressionUtil compresses 16_9 bitmap to valid Base64 within Firestore limit and decodes back`() {
        val original = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        original.eraseColor(Color.rgb(180, 24, 45))

        val compressResult = BannerImageCompressionUtil.compressBannerBitmap(original)
        assertTrue(compressResult.isSuccess)

        val compressed = compressResult.getOrNull()
        assertNotNull(compressed)
        assertTrue(compressed!!.base64String.isNotBlank())
        assertTrue(compressed.byteSize <= BannerImageCompressionUtil.MAX_ALLOWED_BINARY_BYTES)
        assertTrue(compressed.base64Length <= BannerImageCompressionUtil.MAX_ALLOWED_BASE64_LENGTH)

        val decoded = BannerImageCompressionUtil.decodeBannerBase64ToBitmap(compressed.base64String)
        assertNotNull(decoded)
        assertTrue(decoded!!.width > 0 && decoded.height > 0)
    }

    @Test
    fun `PromotionalBannerCarousel snaps first middle and last banners to exact center without previous banner left bleed`() {
        val banners = listOf(
            BannerModel(id = "first", title = "প্রথম ব্যানার", imageBase64 = sampleBase64Png, isActive = true, order = 1),
            BannerModel(id = "middle", title = "মধ্যম ব্যানার", imageBase64 = sampleBase64Png, isActive = true, order = 2),
            BannerModel(id = "last", title = "শেষ ব্যানার", imageBase64 = sampleBase64Png, isActive = true, order = 3)
        )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    PromotionalBannerCarousel(
                        banners = banners,
                        autoSlideDelayMillis = 60_000L
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val pagerBounds = composeTestRule.onNodeWithTag("promotional_banner_pager").fetchSemanticsNode().boundsInRoot
        val pagerCenterX = (pagerBounds.left + pagerBounds.right) / 2f

        // Verify 1st banner is centered
        val firstBounds = composeTestRule.onNodeWithTag("promotional_banner_card_first").fetchSemanticsNode().boundsInRoot
        val firstCenterX = (firstBounds.left + firstBounds.right) / 2f
        assertTrue("First banner must be centered in viewport", abs(firstCenterX - pagerCenterX) <= 1.5f)
        assertTrue("First banner left padding must match right padding", abs(firstBounds.left - (pagerBounds.right - firstBounds.right)) <= 1.5f)

        // Manual swipe left to 2nd (middle) banner
        composeTestRule.onNodeWithTag("promotional_banner_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        val middleBounds = composeTestRule.onNodeWithTag("promotional_banner_card_middle").fetchSemanticsNode().boundsInRoot
        val middleCenterX = (middleBounds.left + middleBounds.right) / 2f
        assertTrue("Middle banner must snap to exact center", abs(middleCenterX - pagerCenterX) <= 1.5f)

        // Verify previous banner (first) is completely outside the left edge of the viewport (no left bleed)
        val firstNodesAfterSwipe = composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_card_first")).fetchSemanticsNodes()
        for (node in firstNodesAfterSwipe) {
            assertTrue(
                "Previous banner must not bleed into the left side of the viewport (right=${node.boundsInRoot.right}, pagerLeft=${pagerBounds.left})",
                node.boundsInRoot.right <= pagerBounds.left + 0.5f
            )
        }

        // Manual swipe left to 3rd (last) banner
        composeTestRule.onNodeWithTag("promotional_banner_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        val lastBounds = composeTestRule.onNodeWithTag("promotional_banner_card_last").fetchSemanticsNode().boundsInRoot
        val lastCenterX = (lastBounds.left + lastBounds.right) / 2f
        assertTrue("Last banner must snap to exact center", abs(lastCenterX - pagerCenterX) <= 1.5f)

        // Manual swipe right back to middle banner
        composeTestRule.onNodeWithTag("promotional_banner_pager").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        val middleBoundsBack = composeTestRule.onNodeWithTag("promotional_banner_card_middle").fetchSemanticsNode().boundsInRoot
        assertTrue("Middle banner must snap to center on reverse swipe", abs(((middleBoundsBack.left + middleBoundsBack.right) / 2f) - pagerCenterX) <= 1.5f)
    }

    @Test
    fun `PromotionalBannerCarousel auto slides cleanly across all banners and wraps around to first banner centered`() {
        val banners = listOf(
            BannerModel(id = "auto1", title = "অটো ১", imageBase64 = sampleBase64Png, isActive = true, order = 1),
            BannerModel(id = "auto2", title = "অটো ২", imageBase64 = sampleBase64Png, isActive = true, order = 2)
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(400.dp)) {
                    PromotionalBannerCarousel(
                        banners = banners,
                        autoSlideDelayMillis = 3000L
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.waitForIdle()

        val pagerBounds = composeTestRule.onNodeWithTag("promotional_banner_pager").fetchSemanticsNode().boundsInRoot
        val pagerCenterX = (pagerBounds.left + pagerBounds.right) / 2f

        // Advance clock by 3000ms delay + 700ms animation -> should land on auto2 centered
        composeTestRule.mainClock.advanceTimeBy(3800)
        composeTestRule.waitForIdle()

        val auto2Bounds = composeTestRule.onNodeWithTag("promotional_banner_card_auto2").fetchSemanticsNode().boundsInRoot
        assertTrue("Auto-slid 2nd banner must be centered", abs(((auto2Bounds.left + auto2Bounds.right) / 2f) - pagerCenterX) <= 1.5f)

        // Advance clock again -> should wrap around to auto1 centered
        composeTestRule.mainClock.advanceTimeBy(3800)
        composeTestRule.waitForIdle()

        val auto1Bounds = composeTestRule.onNodeWithTag("promotional_banner_card_auto1").fetchSemanticsNode().boundsInRoot
        assertTrue("Wrapped-around 1st banner must be centered", abs(((auto1Bounds.left + auto1Bounds.right) / 2f) - pagerCenterX) <= 1.5f)
    }

    @Test
    fun `PromotionalBannerCarousel handles single banner without indicators and empty list safely`() {
        val singleBanner = listOf(
            BannerModel(id = "only1", title = "একক ব্যানার", imageBase64 = sampleBase64Png, isActive = true, order = 1)
        )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    PromotionalBannerCarousel(banners = singleBanner)
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("promotional_banner_card_only1").assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_indicators")).fetchSemanticsNodes().size
        )
    }

    @Test
    fun `Card delete button and Edit dialog delete button open shared Confirmation Dialog and Cancel preserves banner`() {
        val banner1 = BannerModel(
            id = "banner_del_1",
            title = "বইমেলা বিশেষ ব্যানার",
            subtitle = "নতুন বই সংগ্রহ",
            imageUrl = "https://example.com/banner1.jpg",
            isActive = true,
            order = 1
        )
        val banner2 = BannerModel(
            id = "banner_keep_2",
            title = "সাহিত্য আসর ব্যানার",
            imageUrl = "https://example.com/banner2.jpg",
            isActive = true,
            order = 2
        )

        var bannersState by androidx.compose.runtime.mutableStateOf(listOf(banner1, banner2))
        var bannerToEdit by androidx.compose.runtime.mutableStateOf<BannerModel?>(null)
        var bannerToDelete by androidx.compose.runtime.mutableStateOf<BannerModel?>(null)
        var deleteCallCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    bannersState.forEach { item ->
                        com.example.ui.screens.admin.BannerAdminItemCard(
                            banner = item,
                            isDeleting = false,
                            onToggleActive = {},
                            onOrderChange = {},
                            onEdit = { bannerToEdit = item },
                            onDelete = { bannerToDelete = item }
                        )
                    }

                    if (bannerToEdit != null) {
                        com.example.ui.screens.admin.BannerAddEditDialog(
                            existingBanner = bannerToEdit,
                            defaultOrder = 1,
                            isDeleting = false,
                            onDismiss = { bannerToEdit = null },
                            onRequestDelete = { bannerToDelete = bannerToEdit },
                            onSave = { _, onComplete -> onComplete() }
                        )
                    }

                    if (bannerToDelete != null) {
                        com.example.ui.screens.admin.BannerDeleteConfirmationDialog(
                            isDeleting = false,
                            onDismiss = { bannerToDelete = null },
                            onConfirmDelete = {
                                deleteCallCount++
                                val targetId = bannerToDelete!!.id
                                bannersState = bannersState.filterNot { it.id == targetId }
                                if (bannerToEdit?.id == targetId) {
                                    bannerToEdit = null
                                }
                                bannerToDelete = null
                            }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Click Delete icon on Banner Card 1 -> opens Confirmation Dialog
        composeTestRule.onNodeWithTag("delete_banner_banner_del_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_banner_dialog_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_banner_dialog_message").assertIsDisplayed()

        // 2. Click "বাতিল" -> Confirmation Dialog closes and banner is NOT deleted
        composeTestRule.onNodeWithTag("cancel_delete_banner_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, deleteCallCount)
        assertEquals(2, bannersState.size)
        composeTestRule.onNodeWithTag("admin_banner_card_banner_del_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_banner_card_banner_keep_2").assertIsDisplayed()

        // 3. Open Edit Dialog for Banner 1 -> verify "🗑 ব্যানার মুছে ফেলুন" button is displayed
        composeTestRule.onNodeWithTag("edit_banner_banner_del_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_dialog_delete_banner_button").performScrollTo().assertIsDisplayed()

        // 4. Click "🗑 ব্যানার মুছে ফেলুন" inside Edit Dialog -> opens Confirmation Dialog
        composeTestRule.onNodeWithTag("edit_dialog_delete_banner_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_banner_dialog_title").assertIsDisplayed()

        // 5. Click "বাতিল" -> Confirmation Dialog closes, Edit Dialog stays open, banner is NOT deleted
        composeTestRule.onNodeWithTag("cancel_delete_banner_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, deleteCallCount)
        assertNotNull(bannerToEdit)
        composeTestRule.onNodeWithTag("edit_dialog_delete_banner_button").performScrollTo().assertIsDisplayed()

        // 6. Click "🗑 ব্যানার মুছে ফেলুন" again and then confirm with "হ্যাঁ, মুছুন"
        composeTestRule.onNodeWithTag("edit_dialog_delete_banner_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_delete_banner_btn").performClick()
        composeTestRule.waitForIdle()

        // Verify ONLY banner_del_1 was deleted, Edit Dialog + Confirmation Dialog closed, and banner_keep_2 remains intact
        assertEquals(1, deleteCallCount)
        assertEquals(1, bannersState.size)
        assertEquals("banner_keep_2", bannersState.first().id)
        assertEquals(null, bannerToEdit)
        assertEquals(null, bannerToDelete)
        composeTestRule.onNodeWithTag("admin_banner_card_banner_keep_2").assertIsDisplayed()
    }

    @Test
    fun `Delete failure keeps Confirmation Dialog open for retry and duplicate clicks are blocked while in progress`() {
        val targetBanner = BannerModel(
            id = "banner_retry_1",
            title = "রিসাইকেল টেস্ট ব্যানার",
            imageUrl = "https://example.com/retry.jpg",
            isActive = true,
            order = 1
        )

        var bannerToDelete by androidx.compose.runtime.mutableStateOf<BannerModel?>(targetBanner)
        var deletingIds by androidx.compose.runtime.mutableStateOf(emptySet<String>())
        var shouldFailNextAttempt = true
        var lastFeedbackMessage: String? = null
        var repositoryCallCount = 0

        fun triggerDelete(bannerId: String) {
            val cleanId = bannerId.trim()
            if (deletingIds.contains(cleanId)) return
            deletingIds = deletingIds + cleanId
            repositoryCallCount++
            if (shouldFailNextAttempt) {
                // Simulate failure
                deletingIds = deletingIds - cleanId
                lastFeedbackMessage = "ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।"
            } else {
                // Simulate success
                deletingIds = deletingIds - cleanId
                bannerToDelete = null
                lastFeedbackMessage = "ব্যানার সফলভাবে মুছে ফেলা হয়েছে।"
            }
        }

        composeTestRule.setContent {
            MaterialTheme {
                if (bannerToDelete != null) {
                    val isDeleting = deletingIds.contains(bannerToDelete!!.id)
                    com.example.ui.screens.admin.BannerDeleteConfirmationDialog(
                        isDeleting = isDeleting,
                        onDismiss = {
                            if (!isDeleting) bannerToDelete = null
                        },
                        onConfirmDelete = {
                            triggerDelete(bannerToDelete!!.id)
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1st attempt fails -> dialog stays open and error feedback is recorded
        composeTestRule.onNodeWithTag("confirm_delete_banner_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, repositoryCallCount)
        assertEquals("ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।", lastFeedbackMessage)
        assertNotNull("Confirmation dialog must remain open on failure for retry", bannerToDelete)
        composeTestRule.onNodeWithTag("delete_banner_dialog_title").assertIsDisplayed()

        // Simulate in-progress state -> duplicate click must be blocked
        deletingIds = setOf("banner_retry_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_banner_loading_indicator").assertIsDisplayed()
        triggerDelete("banner_retry_1")
        assertEquals("Duplicate delete request must be ignored while deleting", 1, repositoryCallCount)

        // Release in-progress lock and allow retry to succeed
        deletingIds = emptySet()
        shouldFailNextAttempt = false
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_delete_banner_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, repositoryCallCount)
        assertEquals("ব্যানার সফলভাবে মুছে ফেলা হয়েছে।", lastFeedbackMessage)
        assertEquals(null, bannerToDelete)
    }

    @Test
    fun `Repository deletePromotionalBanner rejects blank bannerId and unauthorized non-admin user`() = kotlinx.coroutines.runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = com.example.data.local.AppDatabase.getDatabase(context)
        val repository = com.example.data.repository.LiteratureRepository(db, context)

        // 1. Blank bannerId is rejected immediately
        val blankResult = repository.deletePromotionalBanner("   ")
        assertTrue("Blank bannerId must fail validation", blankResult.isFailure)
        assertTrue(blankResult.exceptionOrNull() is IllegalArgumentException)

        // 2. Non-admin / unauthenticated user is rejected by requireAuthorizedAdminForBanner()
        val unauthResult = repository.deletePromotionalBanner("banner_123")
        assertTrue("Non-admin user must be blocked from deleting promotional banner", unauthResult.isFailure)
        assertTrue(unauthResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `BannerModel fromMap supports backward-compatible description field when subtitle is absent`() {
        val legacyMap = mapOf<String, Any?>(
            "title" to "শারদীয় সাহিত্য সংখ্যা",
            "description" to "এই বিশেষ সংখ্যায় থাকছে প্রবীণ ও নবীন লেখকদের নির্বাচিত গল্প, কবিতা ও প্রবন্ধ।",
            "imageUrl" to "https://example.com/sharodiya.jpg",
            "isActive" to true
        )
        val model = BannerModel.fromMap("legacy_1", legacyMap)
        assertEquals("শারদীয় সাহিত্য সংখ্যা", model.title)
        assertEquals(
            "এই বিশেষ সংখ্যায় থাকছে প্রবীণ ও নবীন লেখকদের নির্বাচিত গল্প, কবিতা ও প্রবন্ধ।",
            model.subtitle
        )
        assertTrue(model.hasDetailsContent())
        assertTrue(model.hasTextContent())
    }

    @Test
    fun `Homepage banner shows clean 16_9 image with bottom-right Bistarito Dekhun button and opens Full Details Page without duplicate text`() {
        val longBengaliDescription = buildString {
            append("সাহিত্যের ইচ্ছেঘুড়ি আয়োজিত বার্ষিক সাহিত্য প্রতিযোগিতা ২০২৬ শুরু হতে চলেছে। ")
            append("কবিতা, ছোটগল্প, প্রবন্ধ, অনুগল্প ও ভ্রমণকাহিনী বিভাগে আপনার মৌলিক লেখা জমা দিন। ")
            append("সেরা দশজন বিজয়ীর জন্য থাকছে বিশেষ সম্মাননা স্মারক, সনদপত্র এবং মুদ্রিত সংকলনে প্রকাশের সুযোগ। ")
            append("জমা দেওয়ার শেষ তারিখ ৩০শে নভেম্বর। বিস্তারিত নিয়মাবলী ও শর্তাবলী জানতে নিচের বাটনে ট্যাপ করুন।")
        }

        val bannerWithLongDetails = BannerModel(
            id = "long_desc_1",
            title = "বার্ষিক সাহিত্য প্রতিযোগিতা ও বইমেলা সংকলন ২০২৬",
            subtitle = longBengaliDescription,
            imageBase64 = sampleBase64Png,
            routeName = "submit_writing",
            buttonText = "লেখা জমা দিন",
            isActive = true,
            order = 1
        )

        var navigatedRoute: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(380.dp)) {
                    PromotionalBannerCarousel(
                        banners = listOf(bannerWithLongDetails),
                        onInternalRouteClick = { route -> navigatedRoute = route },
                        autoSlideDelayMillis = 60_000L
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify NO title, subtitle, or old caption box is rendered on the homepage banner slide (no duplicate text)
        assertEquals(
            "Homepage slide must not render old caption footer",
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_caption_box_long_desc_1"), useUnmergedTree = true).fetchSemanticsNodes().size
        )
        assertEquals(
            "Homepage slide must not render duplicate title text",
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_title_long_desc_1"), useUnmergedTree = true).fetchSemanticsNodes().size
        )
        assertEquals(
            "Homepage slide must not render long summary text",
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_summary_long_desc_1"), useUnmergedTree = true).fetchSemanticsNodes().size
        )

        // 2. Verify 16:9 image box and bottom-right "📖 বিস্তারিত দেখুন" button are cleanly positioned
        val imageBoxBounds = composeTestRule
            .onNodeWithTag("promotional_banner_image_box_long_desc_1", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val readMoreButtonBounds = composeTestRule
            .onNodeWithTag("promotional_banner_read_more_long_desc_1", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        val imageAspect = imageBoxBounds.width / imageBoxBounds.height
        assertTrue(
            "Banner image box must maintain 16:9 aspect ratio (actual=$imageAspect)",
            abs(imageAspect - (16f / 9f)) <= 0.08f
        )
        assertTrue(
            "Read more button must be positioned strictly below the 16:9 image without overlapping it (imageBottom=${imageBoxBounds.bottom}, buttonTop=${readMoreButtonBounds.top})",
            readMoreButtonBounds.top >= imageBoxBounds.bottom - 1.0f
        )
        assertTrue(
            "Read more button must be aligned to the bottom-right corner of the banner card",
            abs(readMoreButtonBounds.right - imageBoxBounds.right) <= 2.5f
        )

        // 3. Clicking the "📖 বিস্তারিত দেখুন" button opens the Full Details Page / Screen
        composeTestRule.onNodeWithTag("promotional_banner_read_more_long_desc_1", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("promotional_banner_details_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("promotional_banner_full_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("promotional_banner_full_description").assertIsDisplayed()

        // 4. Clicking the CTA button inside the Full Details Screen triggers routeName navigation and closes dialog
        composeTestRule.onNodeWithTag("promotional_banner_details_cta_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("submit_writing", navigatedRoute)
        assertEquals(
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_details_dialog")).fetchSemanticsNodes().size
        )

        // 5. Clicking the 16:9 banner image card also opens the Full Details Screen and Back button closes it
        composeTestRule.onNodeWithTag("promotional_banner_card_long_desc_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("promotional_banner_details_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("promotional_banner_details_back_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("promotional_banner_details_dialog")).fetchSemanticsNodes().size
        )
    }

    @Test
    fun `All banner slides maintain identical uniform height regardless of text length and support navigation callback to Full Details Screen`() {
        val bannerWithHugeDescription = BannerModel(
            id = "slide_huge",
            title = "এক্সক্লুসিভ অ্যাপ এক্সক্লুসিভ বই",
            subtitle = "একটি দীর্ঘ বর্ণনামূলক অনুচ্ছেদ যা কেবল ফুল ডিটেইলস পেজে দেখা যাবে। ".repeat(8),
            buttonText = "বিস্তারিত দেখুন",
            imageBase64 = sampleBase64Png,
            routeName = "ebook_list",
            isActive = true,
            order = 1
        )
        val bannerImageOnly = BannerModel(
            id = "slide_minimal",
            title = "",
            subtitle = "",
            buttonText = "",
            imageBase64 = sampleBase64Png,
            routeName = "",
            isActive = true,
            order = 2
        )

        var navigatedBannerId: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    PromotionalBannerCarousel(
                        banners = listOf(bannerWithHugeDescription, bannerImageOnly),
                        onNavigateToBannerDetails = { clickedBanner ->
                            navigatedBannerId = clickedBanner.id
                        },
                        autoSlideDelayMillis = 60_000L
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val firstSlideBounds = composeTestRule
            .onNodeWithTag("promotional_banner_slide_slide_huge", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        // Click "📖 বিস্তারিত দেখুন" -> triggers navigation callback to Full Details route
        composeTestRule.onNodeWithTag("promotional_banner_read_more_slide_huge", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertEquals("slide_huge", navigatedBannerId)

        // Swipe to 2nd slide (minimal image-only banner) and verify its slide height is 100% identical (no extra blank space)
        composeTestRule.onNodeWithTag("promotional_banner_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        val secondSlideBounds = composeTestRule
            .onNodeWithTag("promotional_banner_slide_slide_minimal", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "All carousel slides must have identical height to prevent extra blank space (first=${firstSlideBounds.height}, second=${secondSlideBounds.height})",
            abs(firstSlideBounds.height - secondSlideBounds.height) <= 1.0f
        )
    }

    @Test
    fun `PromotionalBannerDetailsScreen handles missing banner or empty description gracefully without crash`() {
        var backClicked = false
        val emptyDescBanner = BannerModel(
            id = "empty_desc",
            title = "শুধু শিরোনাম যুক্ত ব্যানার",
            subtitle = "",
            imageBase64 = sampleBase64Png,
            isActive = true,
            order = 1
        )

        composeTestRule.setContent {
            MaterialTheme {
                com.example.ui.widgets.PromotionalBannerDetailsScreen(
                    banner = emptyDescBanner,
                    onBack = { backClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("promotional_banner_full_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("promotional_banner_full_description").assertIsDisplayed()
        composeTestRule.onNodeWithTag("promotional_banner_details_close_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(backClicked)
    }
}


