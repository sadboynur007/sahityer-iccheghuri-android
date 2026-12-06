package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.Writing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verification test for "আমার প্রকাশিত লেখা" (Author's Published Writings)
 *
 * Tests:
 * 1. Filtering by Firebase Authentication UID (authorId)
 * 2. Strict isolation: User A sees only User A's published writings; User B sees only User B's
 * 3. Status isolation: Pending, rejected, or unpublished writings do NOT appear in "আমার প্রকাশিত লেখা"
 * 4. Real-time unpublish / deletion reflection
 * 5. Legacy backward compatibility (email-based match when authorId is blank)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PublishedWritingsSyncTest {

    private lateinit var database: AppDatabase
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `user sees only their approved published writings and not others`() = runBlocking {
        val userAUid = "firebase_uid_user_a"
        val userBUid = "firebase_uid_user_b"

        val writingAApproved = Writing(
            id = "w_a_1",
            title = "বিকেলের কবিতা",
            category = "কবিতা",
            content = "বিকেলের এক মিষ্টি হাওয়া...",
            authorName = "লেখক ক",
            authorEmail = "user_a@example.com",
            authorId = userAUid,
            status = Writing.STATUS_APPROVED
        )

        val writingAPending = Writing(
            id = "w_a_2",
            title = "অপেক্ষমাণ গল্প",
            category = "গল্প",
            content = "এখনো অনুমোদন মেলেনি...",
            authorName = "লেখক ক",
            authorEmail = "user_a@example.com",
            authorId = userAUid,
            status = Writing.STATUS_PENDING
        )

        val writingBApproved = Writing(
            id = "w_b_1",
            title = "অন্যের মহাকাব্য",
            category = "উপন্যাস",
            content = "লেখক খ এর উপন্যাস...",
            authorName = "লেখক খ",
            authorEmail = "user_b@example.com",
            authorId = userBUid,
            status = Writing.STATUS_APPROVED
        )

        database.writingDao().insertWriting(writingAApproved)
        database.writingDao().insertWriting(writingAPending)
        database.writingDao().insertWriting(writingBApproved)

        // User A fetches their published writings
        val userAPublished = database.writingDao().getPublishedWritingsByAuthor(userAUid, "user_a@example.com").first()
        val userACount = database.writingDao().getPublishedWritingsCountByAuthor(userAUid, "user_a@example.com").first()

        assertEquals(1, userAPublished.size)
        assertEquals(1, userACount)
        assertEquals("w_a_1", userAPublished[0].id)
        assertEquals("বিকেলের কবিতা", userAPublished[0].title)

        // User B fetches their published writings
        val userBPublished = database.writingDao().getPublishedWritingsByAuthor(userBUid, "user_b@example.com").first()
        assertEquals(1, userBPublished.size)
        assertEquals("w_b_1", userBPublished[0].id)
        assertEquals("অন্যের মহাকাব্য", userBPublished[0].title)
    }

    @Test
    fun `unpublishing a writing removes it from published writings immediately`() = runBlocking {
        val userUid = "firebase_uid_user_1"

        val writing = Writing(
            id = "w_pub_1",
            title = "মেঘ রোদ্দুর",
            category = "কবিতা",
            content = "নীল আকাশে মেঘ...",
            authorName = "মেঘদূত",
            authorEmail = "megh@example.com",
            authorId = userUid,
            status = Writing.STATUS_APPROVED
        )

        database.writingDao().insertWriting(writing)

        // Verify published
        val beforeUnpublish = database.writingDao().getPublishedWritingsByAuthor(userUid, "megh@example.com").first()
        assertEquals(1, beforeUnpublish.size)

        // Admin unpublishes the writing
        val unpublished = writing.copy(status = Writing.STATUS_PENDING)
        database.writingDao().updateWriting(unpublished)

        // Verify it disappears from "আমার প্রকাশিত লেখা"
        val afterUnpublish = database.writingDao().getPublishedWritingsByAuthor(userUid, "megh@example.com").first()
        val countAfter = database.writingDao().getPublishedWritingsCountByAuthor(userUid, "megh@example.com").first()
        assertTrue(afterUnpublish.isEmpty())
        assertEquals(0, countAfter)
    }

    @Test
    fun `legacy writings with empty authorId are matched by email`() = runBlocking {
        val userUid = "user_uid_legacy"
        val userEmail = "legacy_writer@example.com"

        // Old document written before authorId existed
        val legacyWriting = Writing(
            id = "w_legacy_1",
            title = "পুরোনো সোনালী লেখা",
            category = "প্রবন্ধ",
            content = "স্মৃতির পাতা থেকে...",
            authorName = "পুরোনো লেখক",
            authorEmail = userEmail,
            authorId = "", // empty authorId
            status = Writing.STATUS_APPROVED
        )

        database.writingDao().insertWriting(legacyWriting)

        // Querying with userUid and userEmail should still find the legacy published writing
        val published = database.writingDao().getPublishedWritingsByAuthor(userUid, userEmail).first()
        assertEquals(1, published.size)
        assertEquals("w_legacy_1", published[0].id)
    }
}
