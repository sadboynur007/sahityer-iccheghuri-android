package com.example

import com.example.data.model.MagicBoxChallenge
import com.example.data.model.MagicBoxGift
import com.example.data.model.MagicBoxSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MagicBoxFeatureVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun verifyDailyGiftSelectionRespectsPublishDateExpiryAndArchivedFlags() {
        val gifts = listOf(
            MagicBoxGift(
                id = "draft_gift",
                title = "খসড়া উপহার",
                status = MagicBoxGift.STATUS_DRAFT,
                isArchived = false,
                publishDate = "2026-10-23"
            ),
            MagicBoxGift(
                id = "archived_gift",
                title = "আর্কাইভ উপহার",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = true,
                publishDate = "2026-10-23"
            ),
            MagicBoxGift(
                id = "expired_gift",
                title = "মেয়াদোত্তীর্ণ উপহার",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "2026-10-20",
                expiryDate = "2026-10-22"
            ),
            MagicBoxGift(
                id = "exact_today_gift",
                title = "আজকের বিশেষ জাদুর বাক্স",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "2026-10-23",
                expiryDate = "2026-10-25"
            )
        )

        val selected = MagicBoxSelector.selectGiftForDate(gifts, "2026-10-23")
        assertNotNull("Published active gift for 2026-10-23 must be selected", selected)
        assertEquals("exact_today_gift", selected?.id)
        assertEquals("আজকের বিশেষ জাদুর বাক্স", selected?.title)
    }

    @Test
    fun verifyUnpublishedOrArchivedOnlyPoolReturnsNull() {
        val gifts = listOf(
            MagicBoxGift(id = "g1", title = "Draft", status = MagicBoxGift.STATUS_DRAFT, isArchived = false),
            MagicBoxGift(id = "g2", title = "Archived", status = MagicBoxGift.STATUS_PUBLISHED, isArchived = true)
        )
        val selected = MagicBoxSelector.selectGiftForDate(gifts, "2026-10-23")
        assertNull("When all gifts are unpublished or archived, selector must return null", selected)
    }

    @Test
    fun verifyDeterministicRotationAcrossPublishedGiftsWhenNoExactDateMatch() {
        val gifts = MagicBoxGift.getDefaultGifts()
        assertTrue("Curated defaults must include at least 3 gifts", gifts.size >= 3)

        val day1 = MagicBoxSelector.selectGiftForDate(gifts, "2026-10-23")
        val day1Repeat = MagicBoxSelector.selectGiftForDate(gifts, "2026-10-23")
        assertNotNull(day1)
        assertEquals("Same date in Asia/Kolkata must deterministically pick the same gift", day1?.id, day1Repeat?.id)
        assertTrue(
            "Selected gift must contain all 5 literary gift components",
            day1!!.poemTitle.isNotBlank() &&
                day1.shortStoryTitle.isNotBlank() &&
                day1.inspirationalQuote.isNotBlank() &&
                day1.riddleQuestion.isNotBlank() &&
                day1.writingPromptTitle.isNotBlank()
        )
    }

    @Test
    fun verifyDailyChallengeSelectionAndFirestoreRulesSecurity() {
        val challenges = listOf(
            MagicBoxChallenge(
                id = "c_unpublished",
                title = "খসড়া চ্যালেঞ্জ",
                status = MagicBoxGift.STATUS_DRAFT,
                isArchived = false,
                publishDate = "2026-10-23"
            ),
            MagicBoxChallenge(
                id = "c_active",
                title = "আজকের চ্যালেঞ্জ",
                description = "শরতের মেঘ নিয়ে ১০ লাইনের কবিতা লেখো",
                category = "কবিতা",
                status = MagicBoxGift.STATUS_PUBLISHED,
                isArchived = false,
                publishDate = "2026-10-23"
            )
        )

        val selectedList = MagicBoxSelector.selectActiveChallengesForDate(challenges, "2026-10-23")
        assertEquals(1, selectedList.size)
        assertEquals("c_active", selectedList.first().id)

        val root = resolveProjectRoot()
        val rulesText = File(root, "firestore.rules").readText()
        assertTrue("firestore.rules must include magic_box_gifts collection rules", rulesText.contains("match /magic_box_gifts/{giftId}"))
        assertTrue("firestore.rules must include magic_box_challenges collection rules", rulesText.contains("match /magic_box_challenges/{challengeId}"))
        assertTrue("firestore.rules must include magic_box_favorites collection rules", rulesText.contains("match /magic_box_favorites/{favId}"))
        assertTrue("firestore.rules must include magic_box_reading_history collection rules", rulesText.contains("match /magic_box_reading_history/{historyId}"))
        assertFalse("No paid Cloud Functions or billing dependencies should be added", File(root, "app/build.gradle.kts").readText().contains("firebase-functions"))
    }
}
