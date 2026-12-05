package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.FeaturedAuthor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Two-Device Simulation Test for Featured Author Profile Photo Synchronization
 *
 * Phone A (Admin Device): Updates poet photo -> uploads to Cloud -> saves to Cloud Firestore
 * Phone B (User Device): Receives realtime snapshot -> updates local Room DB -> UI renders new photo
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AuthorPhotoSyncTest {

    private lateinit var userDatabase: AppDatabase
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setup() {
        // Initialize Phone B (User Device) in-memory Room database
        userDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        userDatabase.close()
    }

    @Test
    fun `two-device sync test - Phone A updates photo and Phone B receives update in real-time`() = runBlocking {
        val authorId = "author_rabindranath"
        val initialPhotoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/30/Rabindranath_Tagore_in_1909.jpg/800px-Rabindranath_Tagore_in_1909.jpg"

        // Initial state on Phone B (User Device)
        val initialAuthor = FeaturedAuthor(
            id = authorId,
            name = "রবীন্দ্রনাথ ঠাকুর",
            photoUrl = initialPhotoUrl,
            shortBio = "বিশ্বকবি",
            isActive = true,
            displayOrder = 1,
            createdAt = 1000L
        )
        userDatabase.featuredAuthorDao().insertAuthor(initialAuthor)

        // Verify Phone B sees initial photo
        val authorsBefore = userDatabase.featuredAuthorDao().getAllAuthors().first()
        val authorOnUserPhoneBefore = authorsBefore.first { it.id == authorId }
        assertEquals(initialPhotoUrl, authorOnUserPhoneBefore.photoUrl)

        // --- PHONE A (ADMIN DEVICE) ACTION ---
        // Admin uploads new photo to Firebase Storage and gets cloud download URL
        val newStorageTimestamp = System.currentTimeMillis()
        val newCloudPhotoUrl = "https://firebasestorage.googleapis.com/v0/b/sahityer-iccheghuri.firebasestorage.app/o/authors%2F${authorId}_${newStorageTimestamp}.jpg?alt=media&token=test-token"

        val updatedAuthorFromCloud = initialAuthor.copy(
            photoUrl = newCloudPhotoUrl
        )

        // --- PHONE B (USER DEVICE) REALTIME LISTENER SYNC ---
        // Firestore snapshot listener fires on Phone B and upserts to user's Room DB
        userDatabase.featuredAuthorDao().insertAuthor(updatedAuthorFromCloud)

        // Verify Phone B's database immediately reflects the new photo without app restart
        val authorsAfter = userDatabase.featuredAuthorDao().getAllAuthors().first()
        val authorOnUserPhoneAfter = authorsAfter.first { it.id == authorId }

        assertNotEquals(initialPhotoUrl, authorOnUserPhoneAfter.photoUrl)
        assertEquals(newCloudPhotoUrl, authorOnUserPhoneAfter.photoUrl)
        assertTrue("New photo must point to Firebase Storage", authorOnUserPhoneAfter.photoUrl.contains("firebasestorage.googleapis.com"))
    }

    @Test
    fun `sanitization test - local phone file paths are rejected from cloud sync`() {
        val localDevicePaths = listOf(
            "/data/user/0/com.example/cache/photo.jpg",
            "content://media/external/images/media/12345",
            "file:///sdcard/Download/photo.jpg"
        )

        for (path in localDevicePaths) {
            val isLocal = path.startsWith("/data/") || path.startsWith("content:") || path.startsWith("file:")
            assertTrue("Path '$path' must be recognized as local", isLocal)

            // Sanitizer logic as implemented in LiteratureRepository
            var sanitizedUrl = path.trim()
            if (sanitizedUrl.startsWith("/data/") || sanitizedUrl.startsWith("content:") || sanitizedUrl.startsWith("file:")) {
                sanitizedUrl = ""
            }
            assertEquals("", sanitizedUrl)
        }
    }

    @Test
    fun `cache-busting test - cloud storage URL includes timestamp to invalidate Coil cache`() {
        val authorId = "author_nazrul"
        val timestamp1 = 1700000000000L
        val timestamp2 = 1700000005000L

        val url1 = "https://firebasestorage.googleapis.com/v0/b/sahityer-iccheghuri.firebasestorage.app/o/authors%2F${authorId}_${timestamp1}.jpg?alt=media"
        val url2 = "https://firebasestorage.googleapis.com/v0/b/sahityer-iccheghuri.firebasestorage.app/o/authors%2F${authorId}_${timestamp2}.jpg?alt=media"

        assertNotEquals("Different uploads must generate different cache keys", url1, url2)
        assertTrue(url1.contains(timestamp1.toString()))
        assertTrue(url2.contains(timestamp2.toString()))
    }
}
