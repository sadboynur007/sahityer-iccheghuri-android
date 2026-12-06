package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.repository.LiteratureRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * PHASE 1 — HIGH PRIORITY BUG FIX VERIFICATION SUITE
 * Verifies minimal fixes for BUG-01, BUG-02, BUG-03, and BUG-04 without touching production Firebase.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase1BugFixVerificationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: LiteratureRepository

    private val superAdmin = User(
        id = "uid_super_admin_main",
        name = " বাবর হোসেন ",
        email = User.PRIMARY_SUPER_ADMIN_EMAIL,
        phone = "9876543210",
        role = User.ROLE_SUPER_ADMIN,
        isSuperAdmin = true,
        isVerifiedMember = true,
        hasPaidRegistration = true,
        membershipStatus = "lifetime"
    )

    private val regularAdmin = User(
        id = "uid_regular_admin_1",
        name = "Admin Two",
        email = "admin2@example.com",
        phone = "9123456789",
        role = User.ROLE_ADMIN,
        isSuperAdmin = false,
        isVerifiedMember = true,
        hasPaidRegistration = true,
        membershipStatus = "lifetime"
    )

    private val registeredWriter = User(
        id = "firebase_auth_uid_writer_99",
        name = "রবীন্দ্র ভক্ত",
        email = "writer99@example.com",
        phone = "9000011111",
        role = User.ROLE_WRITER,
        isSuperAdmin = false,
        isVerifiedMember = true
    )

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("sahitya_ichheghuri_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        repository = LiteratureRepository(db, context)

        db.userDao().insertUser(superAdmin)
        db.userDao().insertUser(regularAdmin)
        db.userDao().insertUser(registeredWriter)
        db.membershipPlanDao().insertPlans(MembershipPlan.getDefaultPlans())
    }

    @After
    fun tearDown() {
        db.close()
    }

    // =========================================================================
    // BUG-01: Super Admin Permission Check, No Synthetic UID Creation, Preserve Real UID
    // =========================================================================

    @Test
    fun `BUG-01 regular admin or normal user cannot add a new admin`() = runBlocking {
        val attemptByRegularAdmin = repository.addNewAdmin(
            name = registeredWriter.name,
            email = registeredWriter.email,
            phone = registeredWriter.phone,
            currentAdminId = regularAdmin.id
        )
        assertTrue(attemptByRegularAdmin.isFailure)
        assertTrue(attemptByRegularAdmin.exceptionOrNull()?.message?.contains("সুপার এডমিন") == true)

        val attemptByWriter = repository.addNewAdmin(
            name = registeredWriter.name,
            email = registeredWriter.email,
            phone = registeredWriter.phone,
            currentAdminId = registeredWriter.id
        )
        assertTrue(attemptByWriter.isFailure)
    }

    @Test
    fun `BUG-01 unregistered email is rejected and never creates synthetic admin_ UID`() = runBlocking {
        val unregisteredEmail = "never_registered@example.com"
        val res = repository.addNewAdmin(
            name = "Ghost Admin",
            email = unregisteredEmail,
            phone = "9999900000",
            currentAdminId = superAdmin.id
        )
        assertTrue("Adding unregistered email as admin must fail", res.isFailure)
        assertNull("No synthetic user row should be created in Room", db.userDao().getUserByEmailDirect(unregisteredEmail))
        val allUsers = db.userDao().getAllUsersDirect()
        assertFalse("No user should have synthetic admin_ prefix", allUsers.any { it.id.startsWith("admin_") })
    }

    @Test
    fun `BUG-01 super admin promotes existing user while preserving real Firebase Auth UID and cleaning legacy synthetic duplicate`() = runBlocking {
        // Insert a legacy synthetic admin_ row with the same email to simulate pre-existing duplicate
        val legacySyntheticRow = User(
            id = "admin_deadbeef",
            name = "Old Synthetic",
            email = registeredWriter.email,
            phone = "0000000000",
            role = User.ROLE_USER,
            createdAt = 100L
        )
        db.userDao().insertUser(legacySyntheticRow)

        val res = repository.addNewAdmin(
            name = "রবীন্দ্র ভক্ত (এডমিন)",
            email = registeredWriter.email,
            phone = "9000011111",
            currentAdminId = superAdmin.id
        )
        assertTrue("SuperAdmin promotion of registered user must succeed", res.isSuccess)

        val promoted = db.userDao().getUserByEmailDirect(registeredWriter.email)
        assertNotNull(promoted)
        assertEquals("Real Firebase Auth UID must be preserved", "firebase_auth_uid_writer_99", promoted?.id)
        assertEquals(User.ROLE_ADMIN, promoted?.role)
        assertTrue(promoted?.isLifetimeAccess() == true)

        // Legacy synthetic duplicate must be removed
        assertNull("Legacy synthetic admin_ row must be cleaned up", db.userDao().getUserByIdDirect("admin_deadbeef"))
    }

    // =========================================================================
    // BUG-02: Deterministic Duplicate Email Query & Real UID Priority in UserDao
    // =========================================================================

    @Test
    fun `BUG-02 UserDao deterministically prioritizes real Firebase Auth UID over synthetic admin_ row and older duplicates`() = runBlocking {
        val duplicateEmail = "dupwriter@example.com"
        // Insert synthetic row with LATER timestamp to prove real UID still wins over synthetic admin_ row
        val syntheticUser = User(
            id = "admin_99887766",
            name = "Synthetic Dup",
            email = duplicateEmail,
            role = User.ROLE_ADMIN,
            createdAt = 5000L
        )
        val olderRealUser = User(
            id = "real_uid_older",
            name = "Older Real",
            email = duplicateEmail,
            role = User.ROLE_USER,
            createdAt = 1000L
        )
        val newerRealUser = User(
            id = "real_uid_newer",
            name = "Newer Real",
            email = duplicateEmail.uppercase(),
            role = User.ROLE_ADMIN,
            createdAt = 3000L
        )

        db.userDao().insertUser(syntheticUser)
        db.userDao().insertUser(olderRealUser)
        db.userDao().insertUser(newerRealUser)

        // 1. Single lookup must return newerRealUser (non-admin_ prefix + highest createdAt)
        val lookedUp = db.userDao().getUserByEmailDirect(duplicateEmail)
        assertNotNull(lookedUp)
        assertEquals("real_uid_newer", lookedUp?.id)

        // 2. Multi-row lookup must order real UIDs first by createdAt DESC, then synthetic last
        val allMatches = db.userDao().getUsersByEmailDirect(duplicateEmail)
        assertEquals(3, allMatches.size)
        assertEquals("real_uid_newer", allMatches[0].id)
        assertEquals("real_uid_older", allMatches[1].id)
        assertEquals("admin_99887766", allMatches[2].id)

        // 3. Deduplicated getAllUsersDirect & getAdminsDirect must pick real_uid_newer, not admin_99887766
        val allUsersDedup = db.userDao().getAllUsersDirect()
        val matchingInAll = allUsersDedup.filter { it.email.equals(duplicateEmail, ignoreCase = true) }
        assertEquals("getAllUsersDirect must deduplicate by lowercase email", 1, matchingInAll.size)
        assertEquals("real_uid_newer", matchingInAll.first().id)

        val adminsDedup = db.userDao().getAdminsDirect()
        val matchingInAdmins = adminsDedup.filter { it.email.equals(duplicateEmail, ignoreCase = true) }
        assertEquals("getAdminsDirect must deduplicate by lowercase email", 1, matchingInAdmins.size)
        assertEquals("real_uid_newer", matchingInAdmins.first().id)
    }

    // =========================================================================
    // BUG-03: SuperAdmin & Regular Admin Writing Update Permission & Field Sync
    // =========================================================================

    @Test
    fun `BUG-03 updateWriting succeeds for both SuperAdmin and regular Admin and rejects normal users`() = runBlocking {
        val sampleWriting = Writing(
            id = "w_test_bug03",
            title = "প্রাথমিক শিরোনাম",
            category = "কবিতা",
            content = "প্রাথমিক বিষয়বস্তু",
            authorId = registeredWriter.id,
            authorName = registeredWriter.name,
            authorEmail = registeredWriter.email,
            status = Writing.STATUS_APPROVED
        )
        db.writingDao().insertWriting(sampleWriting)

        // 1. Normal user cannot call updateWriting
        val writerAttempt = repository.updateWriting(
            sampleWriting.copy(title = "অবৈধ সম্পাদনা"),
            adminUserId = registeredWriter.id
        )
        assertTrue(writerAttempt.isFailure)

        // 2. SuperAdmin (role = ROLE_SUPER_ADMIN) can call updateWriting (previously blocked when role != ROLE_ADMIN)
        val superAdminEdited = sampleWriting.copy(
            title = "সুপার এডমিন সম্পাদিত শিরোনাম",
            content = "পরিমার্জিত সাহিত্যকর্ম"
        )
        val superAdminRes = repository.updateWriting(superAdminEdited, adminUserId = superAdmin.id)
        assertTrue("SuperAdmin must be permitted to update writing", superAdminRes.isSuccess)
        assertEquals("সুপার এডমিন সম্পাদিত শিরোনাম", db.writingDao().getWritingByIdDirect(sampleWriting.id)?.title)

        // 3. Regular Admin can also update writing
        val regularAdminEdited = superAdminEdited.copy(title = "এডমিন ২ সম্পাদিত শিরোনাম")
        val regularAdminRes = repository.updateWriting(regularAdminEdited, adminUserId = regularAdmin.id)
        assertTrue("Regular Admin must be permitted to update writing", regularAdminRes.isSuccess)
        assertEquals("এডমিন ২ সম্পাদিত শিরোনাম", db.writingDao().getWritingByIdDirect(sampleWriting.id)?.title)
    }

    // =========================================================================
    // BUG-04: Moderation Actions & Non-Blocking Coroutine Flow
    // =========================================================================

    @Test
    fun `BUG-04 rejectWriting requestCorrection unpublishWriting and deleteWriting update state and audit logs`() = runBlocking {
        val wId = "w_test_bug04"
        val writing = Writing(
            id = wId,
            title = "পরীক্ষামূলক গল্প",
            category = "গল্প",
            content = "গল্পের মূল অংশ...",
            authorId = registeredWriter.id,
            authorName = registeredWriter.name,
            authorEmail = registeredWriter.email,
            status = Writing.STATUS_PENDING
        )
        db.writingDao().insertWriting(writing)

        // 1. Request Correction
        val corrRes = repository.requestCorrection(wId, "বানান সংশোধন করুন", regularAdmin.id)
        assertTrue(corrRes.isSuccess)
        assertEquals(Writing.STATUS_CORRECTION, db.writingDao().getWritingByIdDirect(wId)?.status)
        assertEquals("বানান সংশোধন করুন", db.writingDao().getWritingByIdDirect(wId)?.reviewNotes)

        // 2. Approve Writing
        val appRes = repository.approveWriting(wId, superAdmin.id)
        assertTrue(appRes.isSuccess)
        assertEquals(Writing.STATUS_APPROVED, db.writingDao().getWritingByIdDirect(wId)?.status)

        // 3. Unpublish Writing
        val unpubRes = repository.unpublishWriting(wId, superAdmin.id)
        assertTrue(unpubRes.isSuccess)
        assertEquals(Writing.STATUS_PENDING, db.writingDao().getWritingByIdDirect(wId)?.status)

        // 4. Reject Writing
        val rejRes = repository.rejectWriting(wId, "নীতিমালা লঙ্ঘন", regularAdmin.id)
        assertTrue(rejRes.isSuccess)
        assertEquals(Writing.STATUS_REJECTED, db.writingDao().getWritingByIdDirect(wId)?.status)

        // 5. Delete Writing
        val delRes = repository.deleteWriting(wId, superAdmin.id)
        assertTrue(delRes.isSuccess)
        assertNull(db.writingDao().getWritingByIdDirect(wId))

        // Verify audit logs recorded all 5 moderation actions
        val logs = db.adminActionDao().getAllActions().first()
        val actionTypes = logs.filter { it.targetId == wId }.map { it.actionType }
        assertTrue(actionTypes.containsAll(listOf("correction_request", "approve_writing", "unpublish_writing", "reject_writing", "delete_writing")))
    }

    @Test
    fun `BUG-04 submitPayment and updatePaymentStatus execute non-blocking and update membership`() = runBlocking {
        val payRes = repository.submitPayment(
            userId = registeredWriter.id,
            userName = registeredWriter.name,
            userEmail = registeredWriter.email,
            userPhone = registeredWriter.phone,
            amount = 99.0,
            utrRef = "412345678901",
            note = "1 Month Plan",
            screenshotUrl = "https://example.com/proof.jpg",
            writingId = "",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের সদস্যপদ",
            planDurationMonths = 1,
            planDurationDays = 30
        )
        assertTrue(payRes.isSuccess)
        val payment = payRes.getOrNull()!!
        assertEquals(Payment.STATUS_PENDING, payment.status)

        val verifyRes = repository.updatePaymentStatus(
            payment = payment,
            newStatus = Payment.STATUS_VERIFIED,
            adminUserId = superAdmin.id
        )
        assertTrue(verifyRes.isSuccess)
        assertEquals(Payment.STATUS_VERIFIED, db.paymentDao().getPaymentByIdDirect(payment.id)?.status)
        val updatedWriter = db.userDao().getUserByIdDirect(registeredWriter.id)
        assertEquals("active", updatedWriter?.membershipStatus)
        assertTrue(updatedWriter?.isMembershipActive() == true)
    }
}
