package com.example

import android.content.Context
import android.text.style.BackgroundColorSpan
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.HighlightItem
import com.example.data.model.HighlightPaletteColor
import com.example.service.HighlightManager
import com.example.service.QuoteCardGenerator
import com.example.service.ReadingBadgeType
import com.example.service.StreakManager
import com.example.ui.widgets.HighlightableTextHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/**
 * STEP 6 — 33 Mandatory Verification Tests for:
 * 1. Universal Literature Reading (Other Author's Poem, Story, Classic Literature, Ebook & Own Published Works)
 * 2. Smart Text Selection & Bengali Unicode Grapheme Cluster Safety (যুক্তাক্ষর ও কার-চিহ্ন)
 * 3. Highlight Creation, Restoration, Edit, Delete & 3 Palette Colors (#FFF59D, #A5D6A7, #F48FB1)
 * 4. Personal Notes Creation, Update, Delete & Archive Search/Filter
 * 5. Quote Card Generation & Mandatory Original Author Attribution
 * 6. Strict UID-Based Data Isolation (User A vs User B) for Highlights, Notes, Archive, Streak & Badges
 * 7. Firestore Security Rules Verification for Private User Profiles (/users/{userId})
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreakAndArchiveVerificationTest {

    private lateinit var context: Context
    private val testTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun buildTimestamp(
        year: Int,
        monthOneBased: Int,
        day: Int,
        hour24: Int = 14,
        minute: Int = 30
    ): Long {
        val cal = Calendar.getInstance(testTimeZone)
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthOneBased - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, hour24)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun verify45SecondThresholdAndDuplicateSessionPrevention() {
        val prefsName = "test_streak_prefs_1"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
        val manager = StreakManager(context, prefsName, testTimeZone)
        manager.setActiveUserUid("reader_uid_1")
        val day1 = buildTimestamp(2026, 11, 1, 10, 0)

        // Reading 30 seconds (< 45s) should NOT complete the day's streak
        val snap30 = manager.recordReadingSessionSeconds(addedSeconds = 30, storyId = "s1", nowMillis = day1)
        assertEquals(0, snap30.currentStreak)
        assertFalse(snap30.todayCompleted)
        assertEquals(30, snap30.todayReadingSeconds)

        // Reading 15 more seconds (total 45s) completes the day's streak
        val snap45 = manager.recordReadingSessionSeconds(addedSeconds = 15, storyId = "s1", nowMillis = day1)
        assertEquals(1, snap45.currentStreak)
        assertTrue(snap45.todayCompleted)

        // Duplicate reading sessions on the same day across multiple stories must NOT double-count the streak
        val snapExtra = manager.recordReadingSessionSeconds(addedSeconds = 120, storyId = "s2", nowMillis = day1)
        assertEquals(1, snapExtra.currentStreak)
        assertEquals(1, snapExtra.totalReadingDays)
    }

    @Test
    fun verifyStreakFreezeProtectionAndMonthlyReset() {
        val prefsName = "test_streak_prefs_freeze"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
        val manager = StreakManager(context, prefsName, testTimeZone)
        manager.setActiveUserUid("reader_uid_freeze")

        val nov1 = buildTimestamp(2026, 11, 1)
        val nov2 = buildTimestamp(2026, 11, 2)
        manager.recordReadingSessionSeconds(45, "s1", nov1)
        val afterDay2 = manager.recordReadingSessionSeconds(45, "s2", nov2)
        assertEquals(2, afterDay2.currentStreak)
        assertTrue(afterDay2.streakFreezeAvailable)

        // Miss Nov 3, read on Nov 4 -> 1 missed day protected by monthly Streak Freeze
        val nov4 = buildTimestamp(2026, 11, 4)
        val afterDay4 = manager.recordReadingSessionSeconds(45, "s3", nov4)
        assertEquals(3, afterDay4.currentStreak)
        assertFalse(afterDay4.streakFreezeAvailable)
        assertEquals("2026-11-03", afterDay4.streakFreezeUsedDate)

        // Miss Nov 5 when freeze is already used -> on Nov 6 streak resets and starts at 1
        val nov6 = buildTimestamp(2026, 11, 6)
        val afterDay6 = manager.recordReadingSessionSeconds(45, "s4", nov6)
        assertEquals(1, afterDay6.currentStreak)
        assertEquals(3, afterDay6.longestStreak)

        // Move to December 2026 -> Monthly Streak Freeze automatically resets to available (true)
        val dec1 = buildTimestamp(2026, 12, 1)
        val decSnap = manager.refreshMonthAndStreakState(dec1)
        assertTrue(decSnap.streakFreezeAvailable)
        assertEquals("2026-12", decSnap.streakFreezeMonth)
    }

    @Test
    fun verify7Day15Day30DayBadgesAndMidnightOwlBadge() {
        val prefsName = "test_streak_prefs_badges"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
        val manager = StreakManager(context, prefsName, testTimeZone)
        manager.setActiveUserUid("reader_uid_badges")

        for (day in 1..30) {
            val hour = if (day <= 3) 1 else 15
            val ts = buildTimestamp(2026, 11, day, hour24 = hour, minute = 30)
            val snap = manager.recordReadingSessionSeconds(
                addedSeconds = 45,
                storyId = "story_$day",
                nowMillis = ts
            )

            if (day == 3) {
                val owlBadge = snap.badges.first { it.badge == ReadingBadgeType.NISHACHAR_PATHOK }
                assertTrue("Nishachar Pathok should unlock on 3rd late night session", owlBadge.isUnlocked)
            }
            if (day == 7) {
                val boipoka = snap.badges.first { it.badge == ReadingBadgeType.BOIPOKA }
                assertTrue("Boipoka should unlock on 7th consecutive day", boipoka.isUnlocked)
            }
            if (day == 15) {
                val rasik = snap.badges.first { it.badge == ReadingBadgeType.SAHITYA_RASIK }
                assertTrue("Sahitya Rasik should unlock on 15th consecutive day", rasik.isUnlocked)
            }
            if (day == 30) {
                val samrat = snap.badges.first { it.badge == ReadingBadgeType.SAHITYA_SAMRAT }
                assertTrue("Sahitya Samrat should unlock on 30th consecutive day", samrat.isUnlocked)
            }
        }

        val finalSnap = manager.getSnapshot()
        assertEquals(30, finalSnap.currentStreak)
        assertEquals(30, finalSnap.longestStreak)
        assertEquals(4, finalSnap.badges.count { it.isUnlocked })
    }

    @Test
    fun verifyUniversalLiteratureHighlightNotesAndOriginalAuthorAttribution() {
        val prefsName = "test_universal_literature_prefs"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
        val manager = HighlightManager(context, prefsName)

        // Active Reader is User A ("user_a_uid")
        manager.setActiveUserUid("user_a_uid")

        // 1. User A highlights another author's published Poem (Author B: "author_b_uid", "শামসুর রাহমান")
        val otherPoemHighlight = manager.saveHighlight(
            storyId = "poem_other_101",
            storyTitle = "স্বাধীনতা তুমি",
            category = "কবিতা",
            highlightedText = "স্বাধীনতা তুমি রবিঠাকুরের অজর কবিতা, অবিনাশী গান।",
            colorHex = HighlightPaletteColor.YELLOW.hex,
            personalNote = "অন্য লেখকের প্রকাশিত কবিতায় আমার ব্যক্তিগত অনুভূতি",
            authorName = "শামসুর রাহমান",
            startIndex = 0,
            endIndex = 50,
            originalAuthorId = "author_b_uid",
            originalContentReference = "reader/poem_other_101"
        )

        // 2. User A highlights another author's published Story (Author C: "author_c_uid", "হুমায়ূন আহমেদ")
        val otherStoryHighlight = manager.saveHighlight(
            storyId = "story_other_202",
            storyTitle = "জোছনা ও জননীর গল্প",
            category = "গল্প",
            highlightedText = "জোছনার আলোয় সমস্ত উঠোন ভেসে যাচ্ছে।",
            colorHex = HighlightPaletteColor.GREEN.hex,
            personalNote = "অসাধারণ দৃশ্যকল্প",
            authorName = "হুমায়ূন আহমেদ",
            startIndex = 10,
            endIndex = 47,
            originalAuthorId = "author_c_uid",
            originalContentReference = "reader/story_other_202"
        )

        // 3. User A highlights their own published Poem (Author A: "user_a_uid")
        val ownPoemHighlight = manager.saveHighlight(
            storyId = "poem_own_303",
            storyTitle = "আমার নিজের কবিতা",
            category = "কবিতা",
            highlightedText = "মেঘের ডানায় ইচ্ছেঘুড়ি উড়ে চলে দিগন্তে।",
            colorHex = HighlightPaletteColor.PINK.hex,
            personalNote = "নিজের লেখার প্রিয় লাইন",
            authorName = "পাঠক ও লেখক ক",
            originalAuthorId = "user_a_uid",
            originalContentReference = "reader/poem_own_303"
        )

        // Verify ownership vs original author attribution
        assertEquals("user_a_uid", otherPoemHighlight.ownerUid)
        assertEquals("author_b_uid", otherPoemHighlight.originalAuthorId)
        assertEquals("শামসুর রাহমান", otherPoemHighlight.originalAuthorName)
        assertEquals("reader/poem_other_101", otherPoemHighlight.originalContentReference)

        assertEquals("user_a_uid", otherStoryHighlight.ownerUid)
        assertEquals("author_c_uid", otherStoryHighlight.originalAuthorId)
        assertEquals("হুমায়ূন আহমেদ", otherStoryHighlight.originalAuthorName)

        assertEquals("user_a_uid", ownPoemHighlight.ownerUid)
        assertEquals("user_a_uid", ownPoemHighlight.originalAuthorId)

        // Verify Quote Card caption and attribution always preserve Original Author Name
        val shareCaption = QuoteCardGenerator.buildShareCaption(
            quoteText = otherPoemHighlight.highlightedText,
            storyTitle = otherPoemHighlight.storyTitle,
            authorName = otherPoemHighlight.originalAuthorName
        )
        assertTrue(shareCaption.contains("স্বাধীনতা তুমি"))
        assertTrue(shareCaption.contains("মূল লেখক: শামসুর রাহমান"))
        assertFalse(shareCaption.contains("পাঠক ও লেখক ক"))

        // Verify Quote Card Recording in Archive
        val quoteRecorded = manager.recordQuoteCardCreated(
            storyId = otherPoemHighlight.storyId,
            storyTitle = otherPoemHighlight.storyTitle,
            category = otherPoemHighlight.category,
            quoteText = otherPoemHighlight.highlightedText,
            authorName = otherPoemHighlight.originalAuthorName,
            colorHex = otherPoemHighlight.colorHex,
            originalAuthorId = otherPoemHighlight.originalAuthorId,
            originalContentReference = otherPoemHighlight.originalContentReference,
            quoteCardRef = "quote_card_test_1"
        )
        assertTrue(quoteRecorded.hasQuoteCard)
        assertEquals(1, manager.getQuoteCardHighlights().size)

        // Verify Color Filtering (#FFF59D, #A5D6A7, #F48FB1) & Search in Archive
        assertEquals(1, manager.getHighlightsByColor("#FFF59D").size)
        assertEquals(1, manager.getHighlightsByColor("#A5D6A7").size)
        assertEquals(1, manager.getHighlightsByColor("#F48FB1").size)
        assertEquals(1, manager.searchHighlights("শামসুর রাহমান").size)
        assertEquals(1, manager.searchHighlights("হুমায়ূন আহমেদ").size)
        assertEquals(1, manager.searchHighlights("ইচ্ছেঘুড়ি").size)
    }

    @Test
    fun verifyStrictUidIsolationBetweenUserAAndUserB() {
        val highlightPrefs = "test_uid_isolation_highlights"
        val streakPrefs = "test_uid_isolation_streak"
        context.getSharedPreferences(highlightPrefs, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(streakPrefs, Context.MODE_PRIVATE).edit().clear().commit()

        val highlightManager = HighlightManager(context, highlightPrefs)
        val streakManager = StreakManager(context, streakPrefs, testTimeZone)

        // --- SESSION 1: User A ("uid_user_a") ---
        highlightManager.setActiveUserUid("uid_user_a")
        streakManager.setActiveUserUid("uid_user_a")

        val itemA = highlightManager.saveHighlight(
            storyId = "shared_public_poem_1",
            storyTitle = "বনলতা সেন",
            category = "কবিতা",
            highlightedText = "হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে",
            colorHex = HighlightPaletteColor.YELLOW.hex,
            personalNote = "User A-এর একান্ত ব্যক্তিগত নোট",
            authorName = "জীবনানন্দ দাশ",
            originalAuthorId = "author_jibanananda"
        )
        streakManager.recordReadingSessionSeconds(45, "shared_public_poem_1", buildTimestamp(2026, 11, 10))

        assertEquals(1, highlightManager.getAllHighlights().size)
        assertEquals(1, streakManager.getSnapshot().currentStreak)

        // --- SESSION 2: Logout User A & Login User B ("uid_user_b") ---
        highlightManager.setActiveUserUid("uid_user_b")
        streakManager.setActiveUserUid("uid_user_b")

        // User B MUST NOT see User A's highlights, notes, or reading streak!
        assertTrue("User B archive must be empty initially", highlightManager.getAllHighlights().isEmpty())
        assertTrue(
            "User B opening the same public poem must NOT see User A's highlights",
            highlightManager.getHighlightsByStoryId("shared_public_poem_1").isEmpty()
        )
        assertEquals("User B streak must be 0", 0, streakManager.getSnapshot().currentStreak)

        // User B attempts to edit or delete User A's highlight ID -> MUST BE REJECTED
        assertFalse(highlightManager.canAccessHighlight(itemA, "uid_user_b"))
        val unauthorizedEdit = highlightManager.editHighlight(
            highlightId = itemA.id,
            newPersonalNote = "Hacked by User B",
            requestingUid = "uid_user_b"
        )
        assertNull("User B must not be able to edit User A's highlight", unauthorizedEdit)

        val unauthorizedDelete = highlightManager.deleteHighlight(
            highlightId = itemA.id,
            requestingUid = "uid_user_b"
        )
        assertFalse("User B must not be able to delete User A's highlight", unauthorizedDelete)

        // User B creates their own highlight on the exact same public poem
        val itemB = highlightManager.saveHighlight(
            storyId = "shared_public_poem_1",
            storyTitle = "বনলতা সেন",
            category = "কবিতা",
            highlightedText = "পাখির নীড়ের মতো চোখ তুলে নাটোরের বনলতা সেন।",
            colorHex = HighlightPaletteColor.PINK.hex,
            personalNote = "User B-এর নিজস্ব নোট",
            authorName = "জীবনানন্দ দাশ",
            originalAuthorId = "author_jibanananda"
        )
        assertEquals("uid_user_b", itemB.ownerUid)
        assertEquals(1, highlightManager.getAllHighlights().size)
        assertEquals("User B-এর নিজস্ব নোট", highlightManager.getAllHighlights().first().personalNote)

        // --- SESSION 3: Switch back to User A ("uid_user_a") ---
        highlightManager.setActiveUserUid("uid_user_a")
        streakManager.setActiveUserUid("uid_user_a")

        val userAList = highlightManager.getAllHighlights()
        assertEquals(1, userAList.size)
        assertEquals(itemA.id, userAList.first().id)
        assertEquals("User A-এর একান্ত ব্যক্তিগত নোট", userAList.first().personalNote)
        assertEquals(1, streakManager.getSnapshot().currentStreak)
    }

    @Test
    fun verifyBengaliUnicodeConjunctAndVowelMarkSelectionSafety() {
        val text = "বিদ্রোহী রণ-ক্লান্ত আমি সেই দিন হব শান্ত, বিশ্ব-বিধাত্রীর কৃপায় শ্রদ্ধা ও প্রীতি।"

        // Suppose raw selection lands in the middle of "শ্রদ্ধা" (শ + ্ + র + দ + ্ + ধ + া) or "ক্লান্ত"
        val shroddhaIdx = text.indexOf("শ্রদ্ধা")
        // Start inside the virama/conjunct (shroddhaIdx + 1) and end before the trailing আ-কার (shroddhaIdx + 6)
        val (safeStart, safeEnd) = HighlightItem.snapToBengaliGraphemeBoundaries(
            text = text,
            rawStart = shroddhaIdx + 1,
            rawEnd = shroddhaIdx + 6
        )
        val snappedSlice = text.substring(safeStart, safeEnd)
        assertEquals("শ্রদ্ধা", snappedSlice)

        // Verify SpannableStringBuilder applies clean BackgroundColorSpan without breaking text length
        val item = HighlightItem(
            id = "test_bn_1",
            ownerUid = "uid_1",
            storyId = "s_bn",
            storyTitle = "বিদ্রোহী",
            authorName = "কাজী নজরুল ইসলাম",
            category = "কবিতা",
            highlightedText = "শ্রদ্ধা",
            colorHex = HighlightPaletteColor.YELLOW.hex,
            personalNote = "",
            dateBengali = "১৬ নভেম্বর ২০২৬",
            startIndex = safeStart,
            endIndex = safeEnd
        )
        val spannable = HighlightableTextHelper.buildHighlightedSpannable(text, listOf(item))
        assertEquals(text, spannable.toString())
        val spans = spannable.getSpans(0, spannable.length, BackgroundColorSpan::class.java)
        assertEquals(1, spans.size)
        assertEquals(safeStart, spannable.getSpanStart(spans[0]))
        assertEquals(safeEnd, spannable.getSpanEnd(spans[0]))
    }

    @Test
    fun verifyFirestoreRulesEnforcePrivateUserProfileAndPublicWritings() {
        val rulesFile = File("../firestore.rules").let { if (it.exists()) it else File("firestore.rules") }
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val rulesContent = rulesFile.readText()

        // Verify /users/{userId} is strictly private to owner or admin (not allow read: if true)
        val usersBlockRegex = Regex("""match\s+/users/\{userId\}\s*\{[^}]*allow\s+read:\s*if\s+isAuthenticated\(\)\s*&&\s*\(request\.auth\.uid\s*==\s*userId\s*\|\|\s*isAdmin\(\)\);""")
        assertTrue(
            "Firestore rules must restrict /users/{userId} read access to request.auth.uid == userId || isAdmin()",
            usersBlockRegex.containsMatchIn(rulesContent)
        )

        // Verify public writings remain readable by everyone
        val writingsBlockRegex = Regex("""match\s+/writings/\{writingId\}\s*\{[^}]*allow\s+read:\s*if\s+true;""")
        assertTrue(
            "Firestore rules must keep /writings/{writingId} readable for universal literature reading",
            writingsBlockRegex.containsMatchIn(rulesContent)
        )
    }

    @Test
    fun verifyQuoteCardBitmapGeneration() {
        val bitmap = QuoteCardGenerator.generateQuoteCardBitmap(
            context = context,
            quoteText = "বইয়ে বইয়ে খুঁজে ফিরি আপনাকে, সাহিত্যের প্রতিটি পাতায় জেগে উঠুক প্রাণের ছোঁয়া।",
            storyTitle = "সাহিত্যের সন্ধানে",
            authorName = "রবীন্দ্রনাথ ঠাকুর",
            category = "কবিতা"
        )
        assertNotNull(bitmap)
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
    }
}
