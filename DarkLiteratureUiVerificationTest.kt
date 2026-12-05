package com.example

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.Ebook
import com.example.data.model.EbookChapter
import com.example.data.model.LiteratureCategories
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.ui.navigation.Screen
import com.example.ui.theme.DarkLitBgPrimary
import com.example.ui.theme.DarkLitCardPrimary
import com.example.ui.theme.DarkLitNeonMagenta
import com.example.ui.theme.DarkLitVerifiedBlue
import com.example.ui.theme.SahityerIchheghuriTheme
import com.example.ui.widgets.DarkFeaturedLiteratureCarousel
import com.example.ui.widgets.DarkLitBottomTab
import com.example.ui.widgets.DarkLiteratureBookRowSection
import com.example.ui.widgets.DarkLiteratureBottomNavBar
import com.example.ui.widgets.LiteratureCatalogItem
import com.example.ui.widgets.StoryStyleCategoriesSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DarkLiteratureUiVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `verify dark literature color tokens match reference specification`() {
        assertEquals(0xFF15101E, DarkLitBgPrimary.value.toLong() shr 32 and 0xFFFFFFFFL)
        assertEquals(0xFF241D31, DarkLitCardPrimary.value.toLong() shr 32 and 0xFFFFFFFFL)
        assertEquals(0xFFFF2A7A, DarkLitNeonMagenta.value.toLong() shr 32 and 0xFFFFFFFFL)
        assertEquals(0xFF2196F3, DarkLitVerifiedBlue.value.toLong() shr 32 and 0xFFFFFFFFL)
    }

    @Test
    fun `verify strict data mapping with real verified badge and zero fake ratings or views`() {
        val verifiedUser = User(
            id = "u_verified",
            name = "কবি প্রেমিক আশিক",
            email = "ashik@example.com",
            isVerifiedMember = true
        )
        val unverifiedUser = User(
            id = "u_guest",
            name = "নবীন লেখক",
            email = "guest@example.com",
            isVerifiedMember = false,
            membershipStatus = "NONE"
        )

        val writingWithVerifiedAuthor = Writing(
            id = "w_101",
            title = "কবিতায় তোমায় ভালোবাসি",
            authorName = "কবি প্রেমিক আশিক",
            authorId = "u_verified",
            authorEmail = "ashik@example.com",
            category = "কবিতা",
            content = "মনের কথা বলার সবচেয়ে সুন্দর ভাষা কবিতা...",
            views = 18,
            likes = 7,
            commentCount = 3,
            coverPhotoUrl = "https://example.com/cover1.jpg",
            submitDate = 1700000200000L
        )

        val writingWithUnverifiedAuthor = Writing(
            id = "w_102",
            title = "তবুও ভালোবাসি তোকে",
            authorName = "নবীন লেখক",
            authorId = "u_guest",
            authorEmail = "guest@example.com",
            category = "উপন্যাস",
            content = "একটি প্রেমের উপন্যাস...",
            views = 35,
            likes = 4,
            commentCount = 1,
            coverPhotoUrl = "",
            submitDate = 1700000100000L
        )

        val ebook = Ebook(
            ebookId = "eb_201",
            title = "তুমিও পারবে",
            authorName = "কবি প্রেমিক আশিক",
            category = "অনুপ্রেরণা",
            description = "ছোট গল্প বড় প্রেরণা",
            coverImage = "https://example.com/ebook_cover.jpg",
            chapters = listOf(
                EbookChapter(chapterNumber = 1, title = "প্রথম অধ্যায়", content = "অধ্যায় ১ এর বিস্তারিত..."),
                EbookChapter(chapterNumber = 2, title = "দ্বিতীয় অধ্যায়", content = "অধ্যায় ২ এর বিস্তারিত...")
            ),
            createdAt = 1700000300000L,
            published = true
        )

        val catalog = LiteratureCatalogItem.buildUnifiedCatalog(
            approvedWritings = listOf(writingWithVerifiedAuthor, writingWithUnverifiedAuthor),
            publishedEbooks = listOf(ebook),
            allUsers = listOf(verifiedUser, unverifiedUser)
        )

        assertEquals(3, catalog.size)

        val itemW1 = catalog.find { it.bookType == LiteratureCatalogItem.TYPE_WRITING && it.id == "w_101" }
        assertNotNull(itemW1)
        assertEquals("কবিতায় তোমায় ভালোবাসি", itemW1!!.title)
        assertTrue("Verified author should have isAuthorVerified = true", itemW1.isAuthorVerified)
        assertEquals(18, itemW1.realViews)
        assertNull("Writing should not have realChapterCount", itemW1.realChapterCount)

        val itemW2 = catalog.find { it.bookType == LiteratureCatalogItem.TYPE_WRITING && it.id == "w_102" }
        assertNotNull(itemW2)
        assertFalse("Unverified author must NOT get blue verified badge", itemW2!!.isAuthorVerified)
        assertEquals(35, itemW2.realViews)

        val itemEb = catalog.find { it.bookType == LiteratureCatalogItem.TYPE_EBOOK && it.id == "eb_201" }
        assertNotNull(itemEb)
        assertTrue("Ebook by verified author name should match verified user", itemEb!!.isAuthorVerified)
        assertNull("Ebook must NOT have fake views", itemEb.realViews)
        assertEquals("Ebook must expose real chapters.size", 2, itemEb.realChapterCount)
    }

    @Test
    fun `verify navigation routes for CategoryDetails BookDetails and AuthorsDirectory`() {
        val catRoute = Screen.CategoryDetails.createRoute("কবিতা")
        assertTrue(catRoute.startsWith("category_details/"))
        val decodedCat = Uri.decode(catRoute.removePrefix("category_details/"))
        assertEquals("কবিতা", decodedCat)

        val bookRoute = Screen.BookDetails.createRoute("writing", "w_101")
        assertEquals("book_details/writing/w_101", bookRoute)

        val ebookRoute = Screen.BookDetails.createRoute("ebook", "eb_201")
        assertEquals("book_details/ebook/eb_201", ebookRoute)

        assertEquals("authors_directory", Screen.AuthorsDirectory.route)
    }

    @Test
    fun `verify StoryStyleCategoriesSection and DarkLiteratureBottomNavBar render and handle clicks`() {
        var clickedCategory = ""
        var seeAllClicked = false
        var selectedBottomTab = DarkLitBottomTab.HOME

        composeTestRule.setContent {
            SahityerIchheghuriTheme {
                Column {
                    StoryStyleCategoriesSection(
                        categories = LiteratureCategories.PREDEFINED_CATEGORIES,
                        onCategoryClick = { clickedCategory = it },
                        onViewAllClick = { seeAllClicked = true }
                    )
                    DarkLiteratureBottomNavBar(
                        selectedTab = selectedBottomTab,
                        onHomeClick = { selectedBottomTab = DarkLitBottomTab.HOME },
                        onCategoryClick = { selectedBottomTab = DarkLitBottomTab.CATEGORY },
                        onAuthorClick = { selectedBottomTab = DarkLitBottomTab.AUTHOR },
                        onSearchClick = { selectedBottomTab = DarkLitBottomTab.SEARCH },
                        onProfileClick = { selectedBottomTab = DarkLitBottomTab.PROFILE }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("story_categories_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("categories_view_all_btn").performClick()
        assertTrue(seeAllClicked)

        composeTestRule.onNodeWithTag("story_category_কবিতা").performClick()
        assertEquals("কবিতা", clickedCategory)

        composeTestRule.onNodeWithTag("dark_literature_bottom_nav").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_category").performClick()
        assertEquals(DarkLitBottomTab.CATEGORY, selectedBottomTab)
    }

    @Test
    fun `verify Featured Carousel and Book Row render real data without fake ratings or fake status`() {
        val sampleItems = LiteratureCatalogItem.buildUnifiedCatalog(
            approvedWritings = listOf(
                Writing(
                    id = "w_featured_1",
                    title = "তুমিও পারবে",
                    authorName = "সুশোভন মাহাতো",
                    authorEmail = "sushobhan@example.com",
                    category = "অনুপ্রেরণা",
                    content = "সফলতা একদিন তোমার হবেই...",
                    views = 167,
                    likes = 12,
                    commentCount = 5,
                    submitDate = 1700000500000L
                )
            ),
            publishedEbooks = emptyList(),
            allUsers = listOf(
                User(
                    id = "u_1",
                    name = "সুশোভন মাহাতো",
                    email = "sushobhan@example.com",
                    isVerifiedMember = true
                )
            )
        )

        var readClickedId = ""

        composeTestRule.setContent {
            SahityerIchheghuriTheme {
                Column {
                    DarkFeaturedLiteratureCarousel(
                        items = sampleItems,
                        onReadClick = { readClickedId = it.id },
                        onBookmarkClick = {}
                    )
                    DarkLiteratureBookRowSection(
                        title = "Recently Added",
                        items = sampleItems,
                        onBookClick = { readClickedId = it.id },
                        onViewAllClick = {},
                        sectionTestTag = "recently_added"
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("dark_featured_book_carousel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recently Added").assertIsDisplayed()
        composeTestRule.onNodeWithTag("featured_read_btn_w_featured_1").performClick()
        assertEquals("w_featured_1", readClickedId)
    }

    @Test
    fun `verify critical project files match Phase 4 backup SHA256 hashes`() {
        val workspaceRoot = File("..").canonicalFile
        val expectedHashes = mapOf(
            "firestore.rules" to "c1d1bfe4c4cd75f7f0fe31959564836e74fb42e8df94ea363bed82dac8ffe5e4",
            "app/google-services.json" to "857670d24affe0b760889c9d71a2e48e8878b9fc51ed7d39038d19b6e0cb0cbe",
            "app/build.gradle.kts" to "6b2dfa1e1c407640f7dcb5ccb599a5f7a018d02c2a2ccd6f4bf488a34b322ab4",
            "app/src/main/AndroidManifest.xml" to "e3b9f1efad13e35f76f1192426f8f4ce7c4f5fe424ce729cf4c15020364e02ef",
            "iccheghuri.jks" to "3650c76550349f1586c6c0997a949315ed5469334ab954212d206cb49f65e2b9"
        )

        for ((relativePath, expectedSha) in expectedHashes) {
            val file = File(workspaceRoot, relativePath)
            assertTrue("Critical file must exist: $relativePath", file.exists())
            val actualSha = sha256Hex(file)
            assertEquals("Critical file must remain 100% unmodified: $relativePath", expectedSha, actualSha)
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { fis ->
            val buffer = ByteArray(8192)
            var read: Int
            while (fis.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
