package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AdminAction
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.repository.InvoiceRepository
import com.example.data.repository.InvoiceSaveInput
import com.example.data.repository.LiteratureRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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
import java.net.HttpURLConnection
import java.net.URL

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase2CLocalEmulatorVerificationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    companion object {
        private const val EMULATOR_PROJECT_ID = "demo-no-project"
        private const val AUTH_HOST = "127.0.0.1"
        private const val AUTH_PORT = 9099
        private const val FS_HOST = "127.0.0.1"
        private const val FS_PORT = 8085

        @Volatile
        private var emulatorsConfiguredForAppId: String? = null

        @JvmStatic
        @org.junit.AfterClass
        fun tearDownClass() {
            try {
                val ctx = ApplicationProvider.getApplicationContext<Context>()
                FirebaseApp.getApps(ctx).toList().forEach { app ->
                    if (app.options.projectId == EMULATOR_PROJECT_ID) {
                        app.delete()
                    }
                }
            } catch (_: Throwable) {
            } finally {
                emulatorsConfiguredForAppId = null
            }
        }
    }

    private fun ensureIsolatedEmulatorFirebase(appContext: Context) {
        FirebaseApp.getApps(appContext).toList().forEach { existing ->
            if (existing.options.projectId != EMULATOR_PROJECT_ID) {
                existing.delete()
                emulatorsConfiguredForAppId = null
            }
        }
        val app = if (FirebaseApp.getApps(appContext).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("1:999999999999:android:demo0000000000000000")
                .setGcmSenderId("999999999999")
                .setApiKey("fake-emulator-api-key")
                .setProjectId(EMULATOR_PROJECT_ID)
                .setStorageBucket("$EMULATOR_PROJECT_ID.appspot.com")
                .build()
            FirebaseApp.initializeApp(appContext, options)
        } else {
            FirebaseApp.getInstance()
        }
        val activeProjectId = app.options.projectId
        assertEquals("Emulator tests must NEVER point to production project", EMULATOR_PROJECT_ID, activeProjectId)

        val appKey = System.identityHashCode(app).toString()
        if (emulatorsConfiguredForAppId != appKey) {
            FirebaseAuth.getInstance(app).useEmulator(AUTH_HOST, AUTH_PORT)
            val fs = FirebaseFirestore.getInstance(app)
            fs.useEmulator(FS_HOST, FS_PORT)
            fs.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build()
            emulatorsConfiguredForAppId = appKey
        }
    }

    private fun clearLocalEmulators() {
        val urls = listOf(
            "http://$AUTH_HOST:$AUTH_PORT/emulator/v1/projects/$EMULATOR_PROJECT_ID/accounts",
            "http://$FS_HOST:$FS_PORT/emulator/v1/projects/$EMULATOR_PROJECT_ID/databases/(default)/documents"
        )
        urls.forEach { target ->
            val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 4000
                readTimeout = 4000
            }
            val code = conn.responseCode
            conn.disconnect()
            assertTrue("Expected 200 clearing emulator $target, got $code", code in 200..299)
        }
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        ensureIsolatedEmulatorFirebase(context)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {
        }
        if (::db.isInitialized) {
            db.close()
        }
    }

    @Test
    fun `P2C-KOTLIN-ROOM-INVOICE Account switch isolates SYNCED invoices preserves LOCAL_ONLY and PENDING_SYNC and enforces creatorUid scope`() = runTest {
        val prefs = context.getSharedPreferences("p2c_invoice_test_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val invoiceRepo = InvoiceRepository(
            invoiceDao = db.invoiceDao(),
            adminActionDao = db.adminActionDao(),
            context = context,
            prefs = prefs,
            firestoreProvider = { null } // Offline Room verification
        )
        val litRepo = LiteratureRepository(db, context)

        val userA = User(id = "uid_user_a", email = "user.a@example.com", name = "User A", role = User.ROLE_WRITER)
        val userB = User(id = "uid_user_b", email = "user.b@example.com", name = "User B", role = User.ROLE_WRITER)
        val admin = User(id = "uid_admin", email = "admin2@example.com", name = "Admin", role = User.ROLE_ADMIN).withEnforcedAdminLifetime()

        db.userDao().insertUser(userA)
        db.paymentDao().insertPayment(Payment(id = "pay_a", userId = userA.id, userEmail = userA.email, userName = userA.name, amount = 199.0))
        db.notificationDao().insertNotification(NotificationItem(id = "n_a", userId = userA.id, title = "Notice", message = "Private"))
        db.adminActionDao().insertAction(AdminAction(id = "act_a", adminUid = admin.id, adminEmail = admin.email, actionType = "test", targetId = "x", targetType = "writing"))
        db.writingDao().insertWriting(
            Writing(
                id = "w_public",
                title = "Approved",
                content = "Public literature content",
                category = "কবিতা",
                authorId = "uid_author",
                authorName = "Author",
                authorEmail = "author@example.com",
                status = Writing.STATUS_APPROVED,
                isBookmarked = true
            )
        )
        db.writingDao().insertWriting(
            Writing(
                id = "w_draft_a",
                title = "Draft A",
                content = "Private pending draft",
                category = "কবিতা",
                authorId = userA.id,
                authorName = userA.name,
                authorEmail = userA.email,
                status = Writing.STATUS_PENDING
            )
        )

        // Create LOCAL_ONLY draft for User A
        val localDraft = invoiceRepo.saveOrIssueInvoice(
            InvoiceSaveInput(
                customerName = "গ্রাহক ক",
                items = listOf(InvoiceLineItem(title = "সদস্যপদ", quantity = "1", unitPricePaisa = 5000L)),
                issueImmediately = false
            ),
            actor = userA
        ).getOrThrow()
        assertEquals(InvoiceSyncStatus.LOCAL_ONLY.id, localDraft.syncStatus)

        // Create & submit PENDING_SYNC invoice for User A
        val submitDraft = invoiceRepo.saveOrIssueInvoice(
            InvoiceSaveInput(
                customerName = "গ্রাহক খ",
                items = listOf(InvoiceLineItem(title = "বই ক্রয়", quantity = "2", unitPricePaisa = 10000L)),
                submitForApproval = true
            ),
            actor = userA
        ).getOrThrow()
        val persistedPending = db.invoiceDao().getInvoiceByIdDirect(submitDraft.invoiceId)
        assertNotNull(persistedPending)
        assertEquals(InvoiceSyncStatus.PENDING_SYNC.id, persistedPending!!.syncStatus)

        // Non-admin cannot approve pending invoice
        val nonAdminApprove = invoiceRepo.approvePendingInvoice(submitDraft.invoiceId, grantOfficialSeal = false, actor = userA)
        assertTrue("Non-admin approvePendingInvoice must fail", nonAdminApprove.isFailure)

        // Admin can approve pending invoice
        val adminApprove = invoiceRepo.approvePendingInvoice(submitDraft.invoiceId, grantOfficialSeal = false, actor = admin)
        assertTrue("Admin approvePendingInvoice must succeed", adminApprove.isSuccess)
        assertTrue("ISSUED invoice delete must fail", invoiceRepo.deleteDraftInvoice(submitDraft.invoiceId, userA).isFailure)

        // Seed User A and User B SYNCED invoices in Room
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_synced_a",
                invoiceNumber = "INV-SYNC-A",
                creatorUid = userA.id,
                customerName = "Synced A",
                syncStatus = InvoiceSyncStatus.SYNCED.id
            )
        )
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_synced_b",
                invoiceNumber = "INV-SYNC-B",
                creatorUid = userB.id,
                customerName = "Synced B",
                syncStatus = InvoiceSyncStatus.SYNCED.id
            )
        )

        // Invoke private clearPrivateLocalCache(userB.id) simulating User A -> User B switch
        val clearMethod = LiteratureRepository::class.java.getDeclaredMethod(
            "clearPrivateLocalCache",
            String::class.java,
            kotlin.coroutines.Continuation::class.java
        )
        clearMethod.isAccessible = true
        kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn<Any?> { cont ->
            clearMethod.invoke(litRepo, userB.id, cont)
        }

        // Verify SYNCED isolation + LOCAL_ONLY / PENDING_SYNC preservation
        assertNull("User A SYNCED invoice must be removed on switch to User B", db.invoiceDao().getInvoiceByIdDirect("inv_synced_a"))
        assertNotNull("User B SYNCED invoice preserved when switching to User B", db.invoiceDao().getInvoiceByIdDirect("inv_synced_b"))
        assertNotNull("User A LOCAL_ONLY invoice MUST be preserved", db.invoiceDao().getInvoiceByIdDirect(localDraft.invoiceId))
        assertNotNull("User A PENDING_SYNC invoice MUST be preserved", db.invoiceDao().getInvoiceByIdDirect(submitDraft.invoiceId))

        // Verify User B's scoped creator flow does NOT expose User A's local/pending invoices
        val userBVisibleIds = db.invoiceDao().observeInvoicesForCreator(userB.id).first().map { it.invoiceId }
        assertEquals(listOf("inv_synced_b"), userBVisibleIds)
        assertFalse(userBVisibleIds.contains(localDraft.invoiceId))
        assertFalse(userBVisibleIds.contains(submitDraft.invoiceId))

        // Verify private caches cleared & approved writings preserved without bookmarks
        assertTrue(db.userDao().getAllUsersDirect().isEmpty())
        assertTrue(db.paymentDao().getAllPaymentsDirect().isEmpty())
        assertTrue(db.notificationDao().getNotificationsForUser(userA.id).first().isEmpty())
        assertTrue(db.adminActionDao().getAllActions().first().isEmpty())
        assertNull(db.writingDao().getWritingByIdDirect("w_draft_a"))
        val publicWriting = db.writingDao().getWritingByIdDirect("w_public")
        assertNotNull(publicWriting)
        assertFalse(publicWriting!!.isBookmarked)

        // Draft delete works while ISSUED delete stays blocked
        assertTrue(invoiceRepo.deleteDraftInvoice(localDraft.invoiceId, userA).isSuccess)
        assertNull(db.invoiceDao().getInvoiceByIdDirect(localDraft.invoiceId))
        litRepo.logout()
        delay(100)
    }

    @Test
    fun `P2C-KOTLIN-18-LISTENERS All 18 Firestore listener fields scope key and logout detachment verified`() = runTest {
        val litRepo = LiteratureRepository(db, context)

        val expectedListenerFields = listOf(
            "currentUserDocListener",
            "writingsListener",
            "submissionsListener",
            "paymentsListener",
            "noticesListener",
            "authorsListener",
            "featuredAuthorsListener",
            "featuredLiteratureListener",
            "usersListener",
            "ebooksListener",
            "tutorialsListener",
            "announcementsListener",
            "membershipPlansListener",
            "settingsMembershipListener",
            "submittedLiteraturesListener",
            "promotionalBannersListener",
            "categoriesConfigListener",
            "phonePeQrConfigListener"
        )
        assertEquals(18, expectedListenerFields.size)

        expectedListenerFields.forEach { fieldName ->
            val f = LiteratureRepository::class.java.getDeclaredField(fieldName)
            f.isAccessible = true
            assertEquals(
                "Field $fieldName must be a ListenerRegistration",
                com.google.firebase.firestore.ListenerRegistration::class.java,
                f.type
            )
        }

        // Verify Guest scope attaches public listeners and leaves admin/private listeners null
        litRepo.startFirestoreSyncListeners(forceRestart = true)
        val scopeField = LiteratureRepository::class.java.getDeclaredField("lastListenerScopeKey").apply { isAccessible = true }
        assertEquals("|false", scopeField.get(litRepo))

        fun getListener(name: String): Any? =
            LiteratureRepository::class.java.getDeclaredField(name).apply { isAccessible = true }.get(litRepo)

        assertNull("usersListener must be null for Guest", getListener("usersListener"))
        assertNull("submissionsListener must be null for Guest", getListener("submissionsListener"))
        assertNull("paymentsListener must be null for Guest", getListener("paymentsListener"))
        assertNull("submittedLiteraturesListener must be null for Guest", getListener("submittedLiteraturesListener"))
        assertNull("featuredAuthorsListener deprecated duplicate must remain null", getListener("featuredAuthorsListener"))

        // Verify logout clears currentUserDocListener, currentUserDocListenerUid & resets scope
        val userUidField = LiteratureRepository::class.java.getDeclaredField("currentUserDocListenerUid").apply { isAccessible = true }
        val removeMethod = LiteratureRepository::class.java.getDeclaredMethod("removeCollectionSyncListeners").apply { isAccessible = true }
        removeMethod.invoke(litRepo)
        expectedListenerFields.forEach { fieldName ->
            if (fieldName != "currentUserDocListener") {
                assertNull("$fieldName must be null after removeCollectionSyncListeners()", getListener(fieldName))
            }
        }
        litRepo.logout()
        delay(150)
        assertNull("currentUserDocListener must be null after logout", getListener("currentUserDocListener"))
        assertNull("currentUserDocListenerUid must be null after logout", userUidField.get(litRepo))
    }

    private fun <T> runRepoOnBackgroundPumpingMainLooper(
        timeoutMs: Long = 20_000L,
        block: suspend () -> T
    ): T {
        val resultRef = java.util.concurrent.atomic.AtomicReference<Result<T>?>(null)
        val worker = Thread {
            try {
                val value = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    block()
                }
                resultRef.set(Result.success(value))
            } catch (t: Throwable) {
                resultRef.set(Result.failure(t))
            }
        }
        worker.start()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (resultRef.get() == null && System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val res = resultRef.get() ?: throw AssertionError("Timed out after ${timeoutMs}ms waiting for repository call")
        return res.getOrThrow()
    }

    private fun seedWritingViaEmulatorAdminRest(writingId: String, authorId: String) {
        val url = "http://$FS_HOST:$FS_PORT/v1/projects/$EMULATOR_PROJECT_ID/databases/(default)/documents/writings?documentId=$writingId"
        val body = """
            {
              "fields": {
                "id": {"stringValue": "$writingId"},
                "title": {"stringValue": "কোটলিন ইমুলেটর কবিতা"},
                "content": {"stringValue": "স্থানীয় ইমুলেটর পরীক্ষার জন্য রচিত সাহিত্য।"},
                "authorId": {"stringValue": "$authorId"},
                "status": {"stringValue": "approved"},
                "likes": {"integerValue": "0"},
                "commentCount": {"integerValue": "0"},
                "views": {"integerValue": "0"}
              }
            }
        """.trimIndent()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer owner")
            connectTimeout = 4000
            readTimeout = 4000
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        conn.disconnect()
        assertTrue("Expected 200 seeding writing doc, got $code", code in 200..299)
    }

    @Test
    fun `P2C-KOTLIN-LIVE-EMULATOR LiteratureRepository email auth reset and like-comment against Local Emulators`() {
        clearLocalEmulators()
        val litRepo = LiteratureRepository(db, context)

        // 1. Register User A + Duplicate Email Guard via real Kotlin LiteratureRepository -> Auth & Firestore Emulators
        val regA = runRepoOnBackgroundPumpingMainLooper {
            litRepo.registerUser("User A", "kotlin.usera@example.com", "Pass12345!", "01700000001", "Bio A")
        }
        assertTrue("Kotlin registerUser A against Auth Emulator must succeed: ${regA.exceptionOrNull()?.message}", regA.isSuccess)
        val userA = regA.getOrThrow()

        val dupReg = runRepoOnBackgroundPumpingMainLooper {
            litRepo.registerUser("Dup A", "kotlin.usera@example.com", "Pass12345!", "", "")
        }
        assertTrue("Duplicate email registration must fail", dupReg.isFailure)

        // 2. Logout & Register User B -> Login switch back to User A
        litRepo.logout()
        val regB = runRepoOnBackgroundPumpingMainLooper {
            delay(150)
            litRepo.registerUser("User B", "kotlin.userb@example.com", "Pass67890!", "01700000002", "Bio B")
        }
        assertTrue("Kotlin registerUser B must succeed: ${regB.exceptionOrNull()?.message}", regB.isSuccess)
        val userB = regB.getOrThrow()

        val loginA = runRepoOnBackgroundPumpingMainLooper {
            litRepo.loginWithEmail("kotlin.usera@example.com", "Pass12345!")
        }
        assertTrue("Kotlin loginWithEmail A must succeed: ${loginA.exceptionOrNull()?.message}", loginA.isSuccess)
        assertEquals(userA.id, litRepo.currentUser.value?.id)

        val badLogin = runRepoOnBackgroundPumpingMainLooper {
            litRepo.loginWithEmail("kotlin.usera@example.com", "WrongPass999")
        }
        assertTrue("Wrong password login must fail", badLogin.isFailure)

        // 3. Password Reset email trigger against Auth Emulator
        val resetRes = runRepoOnBackgroundPumpingMainLooper {
            litRepo.sendPasswordResetEmail("kotlin.usera@example.com")
        }
        assertTrue("sendPasswordResetEmail against Auth Emulator must succeed: ${resetRes.exceptionOrNull()?.message}", resetRes.isSuccess)

        // 4. Seed writing doc via Emulator Admin REST & test Kotlin toggleLikeWriting + addComment + deleteComment
        val fs = FirebaseFirestore.getInstance()
        val writingId = "w_kotlin_emu"
        seedWritingViaEmulatorAdminRest(writingId, userB.id)

        val likeRes = runRepoOnBackgroundPumpingMainLooper {
            litRepo.toggleLikeWriting(writingId, userA.id)
        }
        assertTrue("Kotlin toggleLikeWriting(like) must succeed: ${likeRes.exceptionOrNull()?.message}", likeRes.isSuccess)
        assertEquals(true, likeRes.getOrThrow())

        val unlikeRes = runRepoOnBackgroundPumpingMainLooper {
            litRepo.toggleLikeWriting(writingId, userA.id)
        }
        assertTrue("Kotlin toggleLikeWriting(unlike) must succeed: ${unlikeRes.exceptionOrNull()?.message}", unlikeRes.isSuccess)
        assertEquals(false, unlikeRes.getOrThrow())

        val addCommentRes = runRepoOnBackgroundPumpingMainLooper {
            litRepo.addComment(writingId, userA.id, userA.name, "", "দারুণ হয়েছে!")
        }
        assertTrue("Kotlin addComment must succeed: ${addCommentRes.exceptionOrNull()?.message}", addCommentRes.isSuccess)
        val comment = addCommentRes.getOrThrow()

        val userBDel = runRepoOnBackgroundPumpingMainLooper {
            litRepo.deleteComment(writingId, comment.commentId, userB.id, isAdmin = false)
        }
        assertTrue("User B cannot delete User A comment", userBDel.isFailure)

        val userADel = runRepoOnBackgroundPumpingMainLooper {
            litRepo.deleteComment(writingId, comment.commentId, userA.id, isAdmin = false)
        }
        assertTrue("User A delete own comment must succeed: ${userADel.exceptionOrNull()?.message}", userADel.isSuccess)

        val finalWritingDoc = runRepoOnBackgroundPumpingMainLooper {
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("writings").document(writingId).get(),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )
        }
        assertEquals(0L, finalWritingDoc.getLong("likes"))
        assertEquals(0L, finalWritingDoc.getLong("commentCount"))

        litRepo.logout()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }
}
