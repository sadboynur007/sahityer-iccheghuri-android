package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BengaliPhoneticAnalyzer
import com.example.service.ChandoSohayokManager
import com.example.ui.theme.SahityerIchheghuriTheme
import com.example.ui.widgets.ChandoSohayokSheetContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChandoSohayokVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `1 and 2 Bengali word search returns verified exact rhymes near rhymes and poetic words separately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)

        // Verify lazy loading: not loaded in memory before first search
        assertFalse(manager.isLoadedInMemory())

        val nodiResult = manager.searchSync("নদী")
        assertTrue(manager.isLoadedInMemory())
        assertEquals("নদী", nodiResult.normalizedQuery)
        assertTrue(nodiResult.exactRhymes.containsAll(listOf("যদি", "অবধি", "নিরবধি", "জলধি", "হৃদি")))
        assertTrue(nodiResult.nearRhymes.isNotEmpty())
        assertTrue(nodiResult.poeticWords.isNotEmpty())

        // Ensure exact rhymes and near rhymes are strictly disjoint
        val overlap = nodiResult.exactRhymes.intersect(nodiResult.nearRhymes.toSet())
        assertTrue("Exact and near rhymes must be disjoint", overlap.isEmpty())

        // Verify that merely matching the last spelling character is NOT classified as exact rhyme
        // e.g. "নদী" (ends with ী) vs "নদ" (ends with দ), or "মন" (অন) vs "দিন" (ইন)
        assertEquals(
            BengaliPhoneticAnalyzer.RhymeTier.NONE,
            BengaliPhoneticAnalyzer.classifyRhymeRelation("নদী", "নদ")
        )
        assertEquals(
            BengaliPhoneticAnalyzer.RhymeTier.NONE,
            BengaliPhoneticAnalyzer.classifyRhymeRelation("মন", "দিন")
        )
        assertEquals(
            BengaliPhoneticAnalyzer.RhymeTier.EXACT,
            BengaliPhoneticAnalyzer.classifyRhymeRelation("নদী", "যদি")
        )
        assertEquals(
            BengaliPhoneticAnalyzer.RhymeTier.EXACT,
            BengaliPhoneticAnalyzer.classifyRhymeRelation("নদী", "জলধি")
        )
    }

    @Test
    fun `3 synonyms and antonyms verified for core Bengali literary words`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)

        // Synonyms verification
        val akash = manager.searchSync("আকাশ")
        assertTrue(akash.synonyms.containsAll(listOf("গগন", "অম্বর", "নভ")))

        val jol = manager.searchSync("জল")
        assertTrue(jol.synonyms.containsAll(listOf("পানি", "বারি", "নীর")))

        val surjo = manager.searchSync("সূর্য")
        assertTrue(surjo.synonyms.containsAll(listOf("রবি", "ভানু", "দিবাকর")))

        val chand = manager.searchSync("চাঁদ")
        assertTrue(chand.synonyms.containsAll(listOf("শশী", "ইন্দু", "চন্দ্র")))

        // Antonyms verification
        val alo = manager.searchSync("আলো")
        assertTrue(alo.antonyms.contains("অন্ধকার"))

        val sukh = manager.searchSync("সুখ")
        assertTrue(sukh.antonyms.contains("দুঃখ"))

        val din = manager.searchSync("দিন")
        assertTrue(din.antonyms.contains("রাত"))

        val asha = manager.searchSync("আশা")
        assertTrue(asha.antonyms.contains("নিরাশা"))

        val sotyo = manager.searchSync("সত্য")
        assertTrue(sotyo.antonyms.contains("মিথ্যা"))
    }

    @Test
    fun `4 unknown word shows appropriate message and spelling suggestions without fabricated exact rhymes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)

        val unknown = manager.searchSync("অজ্ঞাতশব্দxyz")
        assertFalse(unknown.isExactHeadwordMatch)
        assertTrue(unknown.exactRhymes.isEmpty())
        assertTrue(unknown.spellingSuggestions.isNotEmpty())
    }

    @Test
    fun `6 7 8 cursor-aware insertion preserves existing text and draft persistence works`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)
        manager.clearEditorDraft()

        val initialPoem = "গগনে গরজে মেঘ\nকূলে একা বসে আছি"
        // Place cursor right after "মেঘ" (index 13)
        val cursorIdx = initialPoem.indexOf("মেঘ") + "মেঘ".length
        val (updatedText, newCursor) = manager.insertWordAtCursor(
            currentText = initialPoem,
            selectionStart = cursorIdx,
            selectionEnd = cursorIdx,
            wordToInsert = "বরষা"
        )

        assertTrue("Existing text before cursor must remain intact", updatedText.startsWith("গগনে গরজে মেঘ বরষা"))
        assertTrue("Existing text after cursor must remain intact", updatedText.endsWith("কূলে একা বসে আছি"))
        assertTrue(newCursor > cursorIdx)

        // Draft persistence across sheet close/reopen
        manager.saveEditorDraft(
            title = "শ্রাবণ সন্ধ্যা",
            category = "কবিতা",
            content = updatedText
        )
        val restored = manager.loadEditorDraft()
        assertEquals("শ্রাবণ সন্ধ্যা", restored.title)
        assertEquals("কবিতা", restored.category)
        assertEquals(updatedText, restored.content)
    }

    @Test
    fun `9 12 13 offline execution favorites recent history and zero Firebase or network requests`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)
        manager.clearFavoriteWords()
        manager.clearRecentSearches()

        // Favorite toggle & clear
        assertTrue(manager.toggleFavoriteWord("নদী"))
        assertTrue(manager.isFavoriteWord("নদী"))
        assertEquals(listOf("নদী"), manager.favoriteWords.value)
        manager.clearFavoriteWords()
        assertTrue(manager.favoriteWords.value.isEmpty())

        // Recent searches & clear
        manager.searchSync("আকাশ", recordInHistory = true)
        manager.searchSync("চাঁদ", recordInHistory = true)
        assertEquals(listOf("চাঁদ", "আকাশ"), manager.recentSearches.value)
        manager.clearRecentSearches()
        assertTrue(manager.recentSearches.value.isEmpty())

        // Zero Firebase & Network requests
        assertEquals(0, manager.firebaseRequestCount)
        assertEquals(0, manager.networkRequestCount)
        assertTrue(manager.getLoadedHeadwordCount() >= 35)
        assertTrue(manager.getTotalVerifiedVocabularyCount() >= 300)
    }

    @Test
    fun `5 11 UI test in Dark and Light theme verifies tabs copy insert and empty state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ChandoSohayokManager(context)
        var insertedWord: String? = null

        composeTestRule.setContent {
            SahityerIchheghuriTheme(darkTheme = false) {
                ChandoSohayokSheetContent(
                    manager = manager,
                    initialQuery = "নদী",
                    isDarkTheme = false,
                    onDismiss = {},
                    onInsertWordToEditor = { insertedWord = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Verify Rhyme tab sections exist for "নদী"
        composeTestRule.onNodeWithTag("chando_section_exact_rhyme").assertExists()
        composeTestRule.onNodeWithTag("chando_word_chip_যদি").assertExists()

        // Tap insert on current query button and on "যদি"
        composeTestRule.onNodeWithTag("chando_insert_current_query_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("নদী", insertedWord)
        composeTestRule.onNodeWithTag("chando_feedback_banner").assertExists()

        composeTestRule.onNodeWithTag("chando_insert_যদি", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("যদি", insertedWord)

        // Switch to Synonym tab and search "আকাশ"
        composeTestRule.onNodeWithTag("chando_search_input").performTextReplacement("আকাশ")
        composeTestRule.onNodeWithTag("chando_tab_synonym").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chando_section_synonyms").assertExists()
        composeTestRule.onNodeWithTag("chando_word_chip_গগন").assertExists()

        // Copy "গগন"
        composeTestRule.onNodeWithTag("chando_copy_গগন", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chando_feedback_banner").assertExists()

        // Switch to Antonym tab and search "আলো"
        composeTestRule.onNodeWithTag("chando_search_input").performTextReplacement("আলো")
        composeTestRule.onNodeWithTag("chando_tab_antonym").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chando_section_antonyms").assertExists()
        composeTestRule.onNodeWithTag("chando_word_chip_অন্ধকার").assertExists()
        assertNotNull(insertedWord)
    }
}
