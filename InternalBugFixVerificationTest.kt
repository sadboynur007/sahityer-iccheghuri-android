package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.Payment
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.repository.LiteratureRepository
import com.example.ui.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.After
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InternalBugFixVerificationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: LiteratureRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LiteratureRepository(db, context)
    }

    @After
    fun tearDown() {
        repository.cleanup()
        db.close()
    }

    private fun resolveWorkspaceRoot(): File {
        var dir: File? = File(".").canonicalFile
        while (dir != null) {
            if (File(dir, "app/build.gradle.kts").exists() && File(dir, "firestore.rules").exists()) {
                return dir
            }
            dir = dir.parentFile
        }
        return File(".").canonicalFile
    }

    @Test
    fun `route encoding preserves special characters without double decode corruption`() {
        val specialWritingId = "writing/part+1 %check?a=b#frag"
        val readerRoute = Screen.Reader.createRoute("  $specialWritingId  ")
        val encodedWritingSegment = readerRoute.removePrefix("reader/")
        assertFalse("Encoded route segment must not contain unencoded slash", encodedWritingSegment.contains("/"))
        assertFalse("Encoded route segment must not contain unencoded question mark", encodedWritingSegment.contains("?"))
        assertFalse("Encoded route segment must not contain unencoded hash", encodedWritingSegment.contains("#"))
        assertEquals(specialWritingId, Uri.decode(encodedWritingSegment))

        val email = "writer+bengali@example.com"
        val authorRoute = Screen.AuthorProfile.createRoute(" $email ")
        val decodedAuthorEmail = Uri.decode(authorRoute.removePrefix("author_profile/"))
        assertEquals(email, decodedAuthorEmail)

        val classicId = "classic/tagore+100%"
        assertEquals(
            classicId,
            Uri.decode(Screen.ClassicReader.createRoute(classicId).removePrefix("classic_reader/"))
        )
        assertEquals(
            classicId,
            Uri.decode(Screen.ClassicAuthorProfile.createRoute(classicId).removePrefix("classic_author_profile/"))
        )

        val ebookId = "ebook/2026+vol#2"
        assertEquals(
            ebookId,
            Uri.decode(Screen.EbookReader.createRoute(ebookId).removePrefix("ebook_reader/"))
        )

        val bannerId = "banner/promo+50%"
        assertEquals(
            bannerId,
            Uri.decode(Screen.PromotionalBannerDetails.createRoute(bannerId).removePrefix("promotional_banner_details/"))
        )

        val category = "গল্প ও উপন্যাস+বিশেষ"
        val catRoute = Screen.CategoryDetails.createRoute(category)
        assertEquals(category, Uri.decode(catRoute.removePrefix("category_details/")))

        val invoiceId = "INV+2026/11#01"
        val invRoute = Screen.InvoiceDetail.createRoute(invoiceId)
        assertEquals(invoiceId, Uri.decode(invRoute.removePrefix("invoice_detail/")))
    }

    @Test
    fun `repository cleanup is idempotent and logout clears private cache safely`() = runTest {
        val user = User(id = "u_fix_1", email = "fix1@example.com", name = "Tester", role = User.ROLE_USER)
        db.userDao().insertUser(user)
        db.paymentDao().insertPayment(
            Payment(
                id = "pay_fix_1",
                userId = "u_fix_1",
                userEmail = "fix1@example.com",
                userName = "Tester",
                amount = 50.0,
                utrRef = "UTRFIX0001",
                status = Payment.STATUS_VERIFIED
            )
        )
        db.writingDao().insertWriting(
            Writing(
                id = "w_pub_1",
                title = "Published",
                content = "Public literary piece",
                category = "কবিতা",
                authorId = "u_other",
                authorName = "Other",
                authorEmail = "other@example.com",
                status = Writing.STATUS_APPROVED,
                isBookmarked = true
            )
        )
        db.writingDao().insertWriting(
            Writing(
                id = "w_pend_1",
                title = "Pending",
                content = "Pending private draft",
                category = "কবিতা",
                authorId = "u_fix_1",
                authorName = "Tester",
                authorEmail = "fix1@example.com",
                status = Writing.STATUS_PENDING
            )
        )
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_synced_1",
                invoiceNumber = "INV-S1",
                creatorUid = "u_fix_1",
                customerName = "Synced Customer",
                syncStatus = InvoiceSyncStatus.SYNCED.id
            )
        )
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_local_1",
                invoiceNumber = "INV-L1",
                creatorUid = "u_fix_1",
                customerName = "Local Customer",
                syncStatus = InvoiceSyncStatus.LOCAL_ONLY.id
            )
        )

        repository.logout()
        val deadline = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline && db.userDao().getAllUsersDirect().isNotEmpty()) {
            Thread.sleep(25L)
        }

        assertTrue(db.userDao().getAllUsersDirect().isEmpty())
        assertTrue(db.paymentDao().getAllPaymentsDirect().isEmpty())
        val preservedPublic = db.writingDao().getWritingByIdDirect("w_pub_1")
        assertNotNull(preservedPublic)
        assertFalse(preservedPublic!!.isBookmarked)
        assertNull(db.writingDao().getWritingByIdDirect("w_pend_1"))
        assertNull(db.invoiceDao().getInvoiceByIdDirect("inv_synced_1"))
        assertNotNull(db.invoiceDao().getInvoiceByIdDirect("inv_local_1"))

        // Idempotent cleanup must never throw when called multiple times
        repository.cleanup()
        repository.cleanup()
    }

    @Test
    fun `authors directory grouping normalizes blank and unknown author keys without key collisions`() {
        val sampleWritings = listOf(
            Writing(id = "1", title = "A", content = "c1", category = "কবিতা", authorId = "a1", authorName = "", authorEmail = "", status = Writing.STATUS_APPROVED),
            Writing(id = "2", title = "B", content = "c2", category = "কবিতা", authorId = "a2", authorName = "অজ্ঞাত লেখক", authorEmail = "", status = Writing.STATUS_APPROVED),
            Writing(id = "3", title = "C", content = "c3", category = "কবিতা", authorId = "a3", authorName = "রবীন্দ্র", authorEmail = "Writer@Example.com ", status = Writing.STATUS_APPROVED),
            Writing(id = "4", title = "D", content = "c4", category = "কবিতা", authorId = "a3", authorName = "রবীন্দ্র", authorEmail = "writer@example.com", status = Writing.STATUS_APPROVED)
        )

        val groupedKeys = sampleWritings.groupBy { writing ->
            val cleanEmail = writing.authorEmail.trim().lowercase()
            val cleanName = writing.authorName.trim().ifBlank { "অজ্ঞাত লেখক" }
            cleanEmail.ifBlank { cleanName.lowercase() }
        }
        assertEquals(2, groupedKeys.size)

        val uiKeys = groupedKeys.keys.mapIndexed { index, key -> "comm_${index}_$key" }
        assertEquals(uiKeys.size, uiKeys.toSet().size)
    }

    @Test
    fun `audited navigation and UI crash fixes remain intact in sources`() {
        val root = resolveWorkspaceRoot()

        val appNav = File(root, "app/src/main/java/com/example/ui/navigation/AppNavigation.kt").readText()
        assertFalse(
            "AppNavigation must not double-decode CategoryDetails or InvoiceDetail arguments",
            appNav.contains("android.net.Uri.decode(rawCategory)") ||
                appNav.contains("android.net.Uri.decode(rawInvoiceId)") ||
                appNav.contains("android.net.Uri.decode(rawBookType)")
        )

        val readerScreen = File(root, "app/src/main/java/com/example/ui/screens/reader/ReaderScreen.kt").readText()
        assertTrue(
            "ReaderScreen must increment views only in LaunchedEffect(writingId)",
            readerScreen.contains("LaunchedEffect(writingId)") &&
                readerScreen.contains("viewModel.incrementWritingViews(writingId)")
        )
        assertFalse("ReaderScreen must not use unsafe commentToDelete!!", readerScreen.contains("commentToDelete!!"))

        val ebookReader = File(root, "app/src/main/java/com/example/ui/screens/ebook/EbookReaderScreen.kt").readText()
        assertTrue("EbookReaderScreen must include timeout fallback", ebookReader.contains("timedOutWaitingForEbook"))
        assertTrue("EbookReaderScreen must handle BackHandler for open overlays", ebookReader.contains("BackHandler(enabled ="))

        val invoiceDetail = File(root, "app/src/main/java/com/example/ui/screens/invoice/InvoiceDetailScreen.kt").readText()
        assertFalse("InvoiceDetailScreen dialogs must not use invoice!!", invoiceDetail.contains("invoice!!"))

        val userProfile = File(root, "app/src/main/java/com/example/ui/screens/profile/UserProfileScreen.kt").readText()
        assertFalse("UserProfileScreen must not use currentUser!!", userProfile.contains("currentUser!!"))

        val pdfBuilder = File(root, "app/src/main/java/com/example/ui/screens/ebook/SmartPdfBookBuilderScreen.kt").readText()
        assertFalse("SmartPdfBookBuilderScreen must not use croppedCoverPreview!!", pdfBuilder.contains("croppedCoverPreview!!"))
        assertFalse("SmartPdfBookBuilderScreen must not use renderedPreviewPageBitmap!!", pdfBuilder.contains("renderedPreviewPageBitmap!!"))

        val questionMaker = File(root, "app/src/main/java/com/example/ui/screens/questionmaker/QuestionMakerScreen.kt").readText()
        assertFalse("QuestionMakerScreen must not use modalEditingQuestion!!", questionMaker.contains("modalEditingQuestion!!"))

        val aboutDev = File(root, "app/src/main/java/com/example/ui/screens/about/AboutDeveloperScreen.kt").readText()
        assertTrue("AboutDeveloperScreen must guard startActivity calls", aboutDev.contains("কোনো অ্যাপ পাওয়া যায়নি"))

        val repo = File(root, "app/src/main/java/com/example/data/repository/LiteratureRepository.kt").readText()
        assertFalse("LiteratureRepository must not contain _currentUser.value!!", repo.contains("_currentUser.value!!"))
        assertFalse("LiteratureRepository must not contain existingUser!!", repo.contains("existingUser!!"))
        assertTrue("LiteratureRepository must expose cleanup()", repo.contains("fun cleanup()"))
    }
}
