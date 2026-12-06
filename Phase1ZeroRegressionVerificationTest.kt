package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AppBanner
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.MembershipPlan
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.repository.LiteratureRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase1ZeroRegressionVerificationTest {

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

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read > 0) {
                digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun `T-C00 backup integrity protected files match SHA256 and zero hardcoded passwords in main sources`() {
        val root = resolveWorkspaceRoot()
        val protectedShaFile = File(root, ".backups/zero_regression_v1_2_77_b92/protected_files.sha256")
        assertTrue("Protected SHA-256 manifest must exist", protectedShaFile.exists())

        protectedShaFile.readLines().filter { it.isNotBlank() }.forEach { line ->
            val parts = line.trim().split(Regex("\\s+"), limit = 2)
            assertEquals("Valid sha256sum line: $line", 2, parts.size)
            val expectedHash = parts[0]
            val targetFile = File(root, parts[1])
            assertTrue("Protected file must exist: ${parts[1]}", targetFile.exists())
            assertEquals("Protected file hash mismatch for ${parts[1]}", expectedHash, sha256Hex(targetFile))
        }

        val forbiddenPatterns = listOf(
            "IccheghuriDefault",
            "signInAnonymously(",
            "\"google_user@gmail.com\""
        )
        val mainJavaRoot = File(root, "app/src/main/java")
        mainJavaRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            forbiddenPatterns.forEach { pattern ->
                assertFalse(
                    "Forbidden pattern '$pattern' found in ${file.relativeTo(root)}",
                    text.contains(pattern)
                )
            }
            if (file.name == "SuperAdminSecurityManager.kt") {
                assertFalse(
                    "SuperAdminSecurityManager must NOT use getIdToken(true) re-auth bypass",
                    text.contains("getIdToken(true)")
                )
            }
        }
    }

    @Test
    fun `T-C01 like and comment batches touch writings subcollections only without submissions writes`() {
        val root = resolveWorkspaceRoot()
        val repoFile = File(root, "app/src/main/java/com/example/data/repository/LiteratureRepository.kt")
        val text = repoFile.readText()

        assertTrue(
            "C01 comment marker must be present for like/comment batch isolation",
            text.contains("C01: Atomic batch touches ONLY writings/{id} + likes/{uid}") &&
                text.contains("C01: Atomic batch touches ONLY writings/{id} + comments/{commentId}")
        )

        val likeStart = text.indexOf("suspend fun toggleLikeWriting")
        val likeEnd = text.indexOf("fun getCommentsForWriting")
        val likeSection = text.substring(likeStart, likeEnd)
        assertFalse(
            "toggleLikeWriting must NOT write to submissions collection",
            likeSection.contains("collection(\"submissions\")")
        )

        val addCommentStart = text.indexOf("suspend fun addComment(")
        val incrementViewsStart = text.indexOf("suspend fun incrementWritingViews(")
        val commentSection = text.substring(addCommentStart, incrementViewsStart)
        assertFalse(
            "addComment/deleteComment must NOT write to submissions collection",
            commentSection.contains("collection(\"submissions\")")
        )
    }

    @Test
    fun `T-C02 logout and account switch clear private Room cache while preserving approved writings and LOCAL_ONLY invoices`() = runTest {
        val alice = User(id = "uid_alice", email = "alice@example.com", name = "Alice", role = User.ROLE_USER)
        db.userDao().insertUser(alice)

        db.paymentDao().insertPayment(
            Payment(
                id = "pay_alice",
                userId = "uid_alice",
                userEmail = "alice@example.com",
                userName = "Alice",
                amount = 100.0,
                utrRef = "UTR1234567890",
                status = Payment.STATUS_VERIFIED
            )
        )
        db.notificationDao().insertNotification(
            NotificationItem(id = "notif_1", userId = "uid_alice", title = "T", message = "M")
        )

        db.writingDao().insertWriting(
            Writing(
                id = "w_approved",
                title = "Approved",
                content = "Approved public writing content",
                category = "কবিতা",
                authorId = "uid_bob",
                authorName = "Bob",
                authorEmail = "bob@example.com",
                status = Writing.STATUS_APPROVED,
                isBookmarked = true
            )
        )
        db.writingDao().insertWriting(
            Writing(
                id = "w_pending",
                title = "Pending Private",
                content = "Private pending draft",
                category = "কবিতা",
                authorId = "uid_alice",
                authorName = "Alice",
                authorEmail = "alice@example.com",
                status = Writing.STATUS_PENDING
            )
        )

        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_synced_alice",
                invoiceNumber = "INV-1",
                creatorUid = "uid_alice",
                customerName = "C1",
                syncStatus = InvoiceSyncStatus.SYNCED.id
            )
        )
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_local_alice",
                invoiceNumber = "INV-2",
                creatorUid = "uid_alice",
                customerName = "C2",
                syncStatus = InvoiceSyncStatus.LOCAL_ONLY.id
            )
        )
        db.invoiceDao().upsertInvoice(
            InvoiceEntity(
                invoiceId = "inv_pending_alice",
                invoiceNumber = "INV-3",
                creatorUid = "uid_alice",
                customerName = "C3",
                syncStatus = InvoiceSyncStatus.PENDING_SYNC.id
            )
        )

        // Simulate logout private cache cleanup (real-time wait for Dispatchers.IO outside runTest virtual clock)
        repository.logout()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            kotlinx.coroutines.delay(350)
        }

        assertTrue("Users cache cleared on logout", db.userDao().getAllUsersDirect().isEmpty())
        assertTrue("Payments cache cleared on logout", db.paymentDao().getAllPaymentsDirect().isEmpty())
        assertNotNull("Approved public writing preserved", db.writingDao().getWritingByIdDirect("w_approved"))
        assertFalse("Bookmarks cleared on logout", db.writingDao().getWritingByIdDirect("w_approved")!!.isBookmarked)
        assertEquals("Pending private writing cleared on logout", null, db.writingDao().getWritingByIdDirect("w_pending"))
        assertEquals("Synced invoice cleared on logout", null, db.invoiceDao().getInvoiceByIdDirect("inv_synced_alice"))
        assertNotNull("LOCAL_ONLY invoice MUST be preserved", db.invoiceDao().getInvoiceByIdDirect("inv_local_alice"))
        assertNotNull("PENDING_SYNC invoice MUST be preserved", db.invoiceDao().getInvoiceByIdDirect("inv_pending_alice"))
    }

    @Test
    fun `T-C03 InvoiceRepository scopes duplicate query by creatorUid for non-admin and rules support uppercase statuses`() {
        val root = resolveWorkspaceRoot()
        val invoiceRepo = File(root, "app/src/main/java/com/example/data/repository/InvoiceRepository.kt").readText()
        assertTrue(invoiceRepo.contains(".whereEqualTo(\"creatorUid\", entity.creatorUid)"))

        val rulesText = File(root, "firestore.rules").readText()
        assertTrue(rulesText.contains("'DRAFT', 'PENDING', 'ISSUED'"))
        assertTrue(rulesText.contains("invoiceClassification == 'MEMBER_GENERATED'"))
    }

    @Test
    fun `T-C04 non-admin notice mutations are blocked in LiteratureRepository`() = runTest {
        val regularUser = User(id = "uid_user", email = "user@example.com", name = "Reader", role = User.ROLE_USER)
        db.userDao().insertUser(regularUser)

        val createRes = repository.createNotice(
            title = "Fake Notice",
            message = "Unauthorized",
            adminUserId = regularUser.id
        )
        assertTrue("Non-admin createNotice must fail", createRes.isFailure)

        val updateRes = repository.updateNotice(
            notice = AppBanner(id = "n_1", title = "Edit", content = "Unauthorized"),
            adminUserId = regularUser.id
        )
        assertTrue("Non-admin updateNotice must fail", updateRes.isFailure)

        val deleteRes = repository.deleteNotice(noticeId = "n_1", adminUserId = regularUser.id)
        assertTrue("Non-admin deleteNotice must fail", deleteRes.isFailure)
    }

    @Test
    fun `T-C05 auth validation rejects blank or short passwords and invalid reset emails`() = runTest {
        val loginBlankPass = repository.loginWithEmail("user@example.com", "")
        assertTrue("Blank password login must fail", loginBlankPass.isFailure)

        val regShortPass = repository.registerUser("User", "user@example.com", "12345", "", "")
        assertTrue("Short password (<6 chars) registration must fail", regShortPass.isFailure)

        val resetInvalid = repository.sendPasswordResetEmail("not-an-email")
        assertTrue("Invalid reset email must fail", resetInvalid.isFailure)

        val initShortPass = repository.initialAdminSetup("Admin", "admin@example.com", "0123456789", "123")
        assertTrue("Initial admin setup with short password must fail", initShortPass.isFailure)

        val root = resolveWorkspaceRoot()
        val initScreen = File(root, "app/src/main/java/com/example/ui/screens/admin/InitialAdminSetupScreen.kt").readText()
        assertTrue("InitialAdminSetupScreen must have password input", initScreen.contains("init_admin_password"))

        val authScreen = File(root, "app/src/main/java/com/example/ui/screens/auth/UserAuthScreen.kt").readText()
        assertTrue("UserAuthScreen must expose forgot password button", authScreen.contains("forgot_password_btn"))
        assertTrue("UserAuthScreen must expose Google Sign-In button", authScreen.contains("optional_google_signin_btn"))
    }

    @Test
    fun `T-C06 free trial approval enforces admin guard duplicate check and strict 30 day window`() = runTest {
        val nonAdmin = User(id = "uid_user", email = "user@example.com", name = "User", role = User.ROLE_USER)
        val admin = User(id = "uid_admin", email = "baborhossain225@gmail.com", name = "Admin", role = User.ROLE_ADMIN, isSuperAdmin = true).withEnforcedAdminLifetime()
        val paidMember = User(
            id = "uid_paid",
            email = "paid@example.com",
            name = "Paid",
            role = User.ROLE_WRITER,
            hasPaidRegistration = true,
            membershipStatus = "lifetime",
            activePlanId = MembershipPlan.PLAN_LIFETIME,
            isVerifiedMember = true
        )
        db.userDao().insertUser(nonAdmin)
        db.userDao().insertUser(admin)
        db.userDao().insertUser(paidMember)

        val freePay = Payment(
            id = "free_trial_pay_uid_paid",
            userId = "uid_paid",
            userEmail = "paid@example.com",
            userName = "Paid",
            amount = 0.0,
            utrRef = "FREE_TRIAL",
            planId = MembershipPlan.ID_FREE_1_MONTH,
            status = Payment.STATUS_PENDING
        )
        db.paymentDao().insertPayment(freePay)

        val unauthRes = repository.updatePaymentStatus(freePay, Payment.STATUS_VERIFIED, nonAdmin.id, "")
        assertTrue("Non-admin cannot approve payment", unauthRes.isFailure)

        val downgradeRes = repository.updatePaymentStatus(freePay, Payment.STATUS_VERIFIED, admin.id, "")
        assertTrue("Active paid/lifetime member cannot be downgraded to free trial", downgradeRes.isFailure)

        assertEquals(30L * 24L * 60L * 60L * 1000L, User.FREE_TRIAL_DURATION_MILLIS)
    }

    @Test
    fun `T-C07 removeAdmin protects SuperAdmin and preserves personally paid lifetime`() = runTest {
        val superAdmin = User(
            id = "uid_super",
            email = "baborhossain225@gmail.com",
            name = "SuperAdmin",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            createdAt = 100L
        ).withEnforcedAdminLifetime()
        val regularAdmin = User(
            id = "uid_reg_admin",
            email = "regadmin@example.com",
            name = "Reg Admin",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 200L
        ).withEnforcedAdminLifetime()
        val paidAdmin = User(
            id = "uid_paid_admin",
            email = "paidadmin@example.com",
            name = "Paid Admin",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            activePlanId = MembershipPlan.PLAN_LIFETIME,
            membershipStatus = "lifetime",
            hasPaidRegistration = true,
            isVerifiedMember = true,
            createdAt = 300L
        )
        db.userDao().insertUser(superAdmin)
        db.userDao().insertUser(regularAdmin)
        db.userDao().insertUser(paidAdmin)
        db.paymentDao().insertPayment(
            Payment(
                id = "pay_life_1",
                userId = paidAdmin.id,
                userEmail = paidAdmin.email,
                userName = paidAdmin.name,
                amount = 499.0,
                planId = MembershipPlan.PLAN_LIFETIME,
                status = Payment.STATUS_VERIFIED
            )
        )

        // Regular admin cannot remove another admin or SuperAdmin
        val regDemoteSuper = repository.removeAdmin(superAdmin.id, regularAdmin.id)
        assertTrue("Regular admin cannot demote SuperAdmin", regDemoteSuper.isFailure)

        // SuperAdmin cannot remove self
        val selfRemove = repository.removeAdmin(superAdmin.id, superAdmin.id)
        assertTrue("SuperAdmin cannot remove self", selfRemove.isFailure)

        // SuperAdmin can demote regularAdmin (whose lifetime is admin_lifetime)
        val demoteReg = repository.removeAdmin(regularAdmin.id, superAdmin.id)
        assertTrue("SuperAdmin demote regularAdmin must succeed", demoteReg.isSuccess)
        val updatedReg = db.userDao().getUserByIdDirect(regularAdmin.id)!!
        assertEquals(User.ROLE_USER, updatedReg.role)
        assertFalse(updatedReg.isSuperAdmin)
        assertFalse(updatedReg.hasPaidRegistration)

        // SuperAdmin demoting paidAdmin removes admin role ONLY and preserves personally paid lifetime
        val demotePaid = repository.removeAdmin(paidAdmin.id, superAdmin.id)
        assertTrue("SuperAdmin demote paidAdmin must succeed", demotePaid.isSuccess)
        val updatedPaid = db.userDao().getUserByIdDirect(paidAdmin.id)!!
        assertEquals(User.ROLE_USER, updatedPaid.role)
        assertTrue("Personally paid lifetime must be preserved", updatedPaid.hasPaidRegistration)
        assertEquals(MembershipPlan.PLAN_LIFETIME, updatedPaid.activePlanId)
    }
}
