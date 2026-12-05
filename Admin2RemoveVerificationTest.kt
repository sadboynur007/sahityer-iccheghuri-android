package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.User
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Admin2RemoveVerificationTest {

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

    @Test
    fun `1_removeAdmin successfully revokes Admin 2 (admin2 at example dot com) without deleting user document and preserves other admins`() = runTest {
        val primarySuperAdmin = User(
            id = "uid_babor",
            email = "baborhossain225@gmail.com",
            name = "বি.এইচ মন্ডল",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            createdAt = 1000L
        ).withEnforcedAdminLifetime()

        val adminAbdul = User(
            id = "uid_abdul",
            email = "msk784012@gmail.com",
            name = "Abdul samad sk",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 2000L
        ).withEnforcedAdminLifetime()

        val admin2 = User(
            id = "admin_2_id",
            email = "admin2@example.com",
            name = "Admin 2",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 3000L
        ).withEnforcedAdminLifetime()

        val adminMohaddesh = User(
            id = "uid_mohaddesh",
            email = "mohaddeshk1995@gmail.com",
            name = "Mohaddesh Sk",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 4000L
        ).withEnforcedAdminLifetime()

        db.userDao().insertUser(primarySuperAdmin)
        db.userDao().insertUser(adminAbdul)
        db.userDao().insertUser(admin2)
        db.userDao().insertUser(adminMohaddesh)

        assertEquals(4, db.userDao().getAdminCountDirect())

        // Execute removeAdmin for Admin 2 (whose email 'admin2@example.com' starts with 'a' < 'baborhossain225@gmail.com')
        val result = repository.removeAdmin(
            adminIdToRemove = admin2.id,
            requestingAdminId = primarySuperAdmin.id
        )

        assertTrue("Expected Admin 2 removal to succeed, but got: ${result.exceptionOrNull()?.message}", result.isSuccess)
        assertEquals(3, db.userDao().getAdminCountDirect())

        val remainingAdminEmails = db.userDao().getAdmins().first().map { it.email }
        assertFalse("admin2@example.com must not be in admin list", remainingAdminEmails.contains("admin2@example.com"))
        assertTrue(remainingAdminEmails.contains("baborhossain225@gmail.com"))
        assertTrue(remainingAdminEmails.contains("msk784012@gmail.com"))
        assertTrue(remainingAdminEmails.contains("mohaddeshk1995@gmail.com"))

        // Verify user record was NOT deleted (only demoted to regular user)
        val demotedUser = db.userDao().getUserByIdDirect(admin2.id)
        assertNotNull("User document must remain intact and not be deleted", demotedUser)
        assertEquals(User.ROLE_USER, demotedUser?.role)
        assertFalse(demotedUser?.isSuperAdmin ?: true)
        assertFalse(demotedUser?.isAdminUser() ?: true)
    }

    @Test
    fun `2_removeAdmin revokes admin permission across duplicate documents with same email without deleting any document`() = runTest {
        val primarySuperAdmin = User(
            id = "uid_babor",
            email = "baborhossain225@gmail.com",
            name = "বি.এইচ মন্ডল",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            createdAt = 1000L
        ).withEnforcedAdminLifetime()

        val admin2DocA = User(
            id = "admin_doc_a",
            email = "admin2@example.com",
            name = "Admin 2",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 2000L
        ).withEnforcedAdminLifetime()

        val admin2DocB = User(
            id = "admin_doc_b",
            email = "admin2@example.com",
            name = "Admin 2 Duplicate",
            role = User.ROLE_ADMIN,
            isSuperAdmin = false,
            createdAt = 2500L
        ).withEnforcedAdminLifetime()

        db.userDao().insertUser(primarySuperAdmin)
        db.userDao().insertUser(admin2DocA)
        db.userDao().insertUser(admin2DocB)

        val result = repository.removeAdmin(
            adminIdToRemove = admin2DocA.id,
            requestingAdminId = primarySuperAdmin.id
        )

        assertTrue(result.isSuccess)
        assertEquals(1, db.userDao().getAdminCountDirect())

        // Both documents must still exist in DB (no deletion) and both must have role == "user"
        val docAAfter = db.userDao().getUserByIdDirect("admin_doc_a")
        val docBAfter = db.userDao().getUserByIdDirect("admin_doc_b")
        assertNotNull(docAAfter)
        assertNotNull(docBAfter)
        assertEquals(User.ROLE_USER, docAAfter?.role)
        assertEquals(User.ROLE_USER, docBAfter?.role)
    }

    @Test
    fun `3_primarySuperAdmin protection remains strictly enforced`() = runTest {
        val primarySuperAdmin = User(
            id = "uid_babor",
            email = "baborhossain225@gmail.com",
            name = "বি.এইচ মন্ডল",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            createdAt = 5000L // Even if createdAt is later than another admin
        ).withEnforcedAdminLifetime()

        val otherSuperAdmin = User(
            id = "uid_other_sa",
            email = "other@example.com",
            name = "Other Super Admin",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            createdAt = 1000L
        ).withEnforcedAdminLifetime()

        db.userDao().insertUser(primarySuperAdmin)
        db.userDao().insertUser(otherSuperAdmin)

        // Attempting to remove Primary Super Admin must fail
        val removePrimaryAttempt = repository.removeAdmin(
            adminIdToRemove = primarySuperAdmin.id,
            requestingAdminId = otherSuperAdmin.id
        )
        assertTrue(removePrimaryAttempt.isFailure)
        assertEquals(User.ROLE_ADMIN, db.userDao().getUserByIdDirect(primarySuperAdmin.id)?.role)

        // Primary Super Admin removing the other admin must succeed even if other admin had earlier createdAt
        val removeOtherAttempt = repository.removeAdmin(
            adminIdToRemove = otherSuperAdmin.id,
            requestingAdminId = primarySuperAdmin.id
        )
        assertTrue(removeOtherAttempt.isSuccess)
        assertEquals(User.ROLE_USER, db.userDao().getUserByIdDirect(otherSuperAdmin.id)?.role)
    }
}
