package com.example

import com.example.data.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminLifetimeAccessVerificationTest {

    @Test
    fun `super admin email automatically grants admin and lifetime membership access`() {
        val superAdmin = User(
            id = "uid_super",
            name = "Babor Hossain",
            email = User.PRIMARY_SUPER_ADMIN_EMAIL,
            role = User.ROLE_USER,
            isSuperAdmin = false,
            hasPaidRegistration = false,
            membershipExpiresAt = 0L
        )

        assertTrue(superAdmin.isAdminUser())
        assertTrue(superAdmin.isLifetimeAccess())
        assertTrue(superAdmin.isMembershipActive())
        assertEquals(
            "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)",
            superAdmin.effectiveDisplayPlanName()
        )

        val enforced = superAdmin.withEnforcedAdminLifetime()
        assertEquals(User.ROLE_ADMIN, enforced.role)
        assertTrue(enforced.isAdminUser())
        assertTrue(enforced.isSuperAdmin)
        assertTrue(enforced.isLifetimeAccess())
        assertTrue(enforced.isVerifiedMember)
        assertTrue(enforced.hasPaidRegistration)
        assertEquals("lifetime", enforced.membershipStatus)
        assertEquals("admin_lifetime", enforced.activePlanId)
        assertEquals(
            "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)",
            enforced.activePlanName
        )
        assertEquals(0L, enforced.membershipExpiresAt)
        assertEquals(Long.MAX_VALUE, enforced.subscriptionValidUntil)
    }

    @Test
    fun `role admin grants lifetime membership even if membershipExpiresAt is in the past`() {
        val expiredTimestamp = System.currentTimeMillis() - 86_400_000L * 30 // 30 days ago
        val adminUser = User(
            id = "uid_admin_1",
            name = "CMS Admin",
            email = "admin1@example.com",
            role = User.ROLE_ADMIN,
            membershipStatus = "expired",
            activePlanId = "free_1_month",
            membershipExpiresAt = expiredTimestamp,
            hasPaidRegistration = false
        )

        assertTrue(adminUser.isAdminUser())
        assertTrue(adminUser.isLifetimeAccess())
        assertTrue(adminUser.isMembershipActive())
        assertEquals(
            "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)",
            adminUser.effectiveDisplayPlanName()
        )

        val enforced = adminUser.withEnforcedAdminLifetime()
        assertTrue(enforced.isAdminUser())
        assertTrue(enforced.isLifetimeAccess())
        assertTrue(enforced.isVerifiedMember)
        assertTrue(enforced.hasPaidRegistration)
        assertEquals("lifetime", enforced.membershipStatus)
        assertEquals("admin_lifetime", enforced.activePlanId)
        assertEquals(0L, enforced.membershipExpiresAt)
        assertEquals(
            "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)",
            enforced.activePlanName
        )
    }

    @Test
    fun `cms_manager and super_admin roles and isSuperAdmin flag grant lifetime access`() {
        val cmsManager = User(
            id = "uid_cms",
            name = "CMS Manager",
            email = "cms@example.com",
            role = User.ROLE_CMS_MANAGER
        )
        assertTrue(cmsManager.isAdminUser())
        assertTrue(cmsManager.isLifetimeAccess())
        assertTrue(cmsManager.isMembershipActive())

        val superAdminRole = User(
            id = "uid_sa",
            name = "Super Admin Role",
            email = "sa@example.com",
            role = User.ROLE_SUPER_ADMIN
        )
        assertTrue(superAdminRole.isAdminUser())
        assertTrue(superAdminRole.isLifetimeAccess())
        assertTrue(superAdminRole.isMembershipActive())
        assertTrue(superAdminRole.withEnforcedAdminLifetime().isSuperAdmin)

        val booleanSuperAdmin = User(
            id = "uid_bool_admin",
            name = "Boolean Super Admin",
            email = "bool@example.com",
            role = User.ROLE_USER,
            isSuperAdmin = true
        )
        assertTrue(booleanSuperAdmin.isAdminUser())
        assertTrue(booleanSuperAdmin.isLifetimeAccess())
        assertTrue(booleanSuperAdmin.isMembershipActive())
    }

    @Test
    fun `normal user cannot gain unauthorized admin lifetime access via withEnforcedAdminLifetime or plan name`() {
        val normalUser = User(
            id = "uid_normal",
            name = "Regular Reader",
            email = "reader@example.com",
            role = User.ROLE_USER,
            activePlanName = "আজীবন সদস্যপদ (Lifetime)",
            hasPaidRegistration = false,
            isVerifiedMember = false,
            membershipExpiresAt = 0L
        )

        assertFalse(normalUser.isAdminUser())
        assertFalse(normalUser.isLifetimeAccess())
        assertFalse(normalUser.isMembershipActive())

        val afterEnforceAttempt = normalUser.withEnforcedAdminLifetime()
        assertEquals(normalUser, afterEnforceAttempt)
        assertFalse(afterEnforceAttempt.isAdminUser())
        assertFalse(afterEnforceAttempt.isLifetimeAccess())
        assertFalse(afterEnforceAttempt.isMembershipActive())
    }

    @Test
    fun `pending payment and unverified normal users do not get active membership`() {
        val pendingPaymentUser = User(
            id = "uid_pending",
            name = "Pending Writer",
            email = "pending@example.com",
            role = User.ROLE_WRITER,
            activePlanId = "paid_12_months",
            activePlanName = "১ বছরের প্ল্যান",
            activePaymentId = "payment_pending_001",
            membershipStatus = "pending",
            isVerifiedMember = false,
            hasPaidRegistration = false,
            membershipExpiresAt = 0L,
            subscriptionValidUntil = 0L
        )

        assertFalse(pendingPaymentUser.isAdminUser())
        assertFalse(pendingPaymentUser.isLifetimeAccess())
        assertFalse(pendingPaymentUser.isMembershipActive())

        val unverifiedExpiredUser = User(
            id = "uid_unverified",
            name = "Unverified User",
            email = "unverified@example.com",
            role = User.ROLE_USER,
            isVerifiedMember = false,
            hasPaidRegistration = false,
            membershipStatus = "active_free",
            membershipExpiresAt = System.currentTimeMillis() - 10_000L,
            subscriptionValidUntil = System.currentTimeMillis() + 86_400_000L
        )

        assertFalse(unverifiedExpiredUser.isAdminUser())
        assertFalse(unverifiedExpiredUser.isLifetimeAccess())
        assertFalse(unverifiedExpiredUser.isMembershipActive())
    }

    @Test
    fun `verified normal member with future expiry has active membership but is not lifetime or admin`() {
        val activeTrialUser = User(
            id = "uid_active_trial",
            name = "Active Trial Writer",
            email = "trial@example.com",
            role = User.ROLE_WRITER,
            activePlanId = "free_1_month",
            activePlanName = "১ মাসের ফ্রি ট্রায়াল",
            membershipStatus = "active_free",
            membershipExpiresAt = System.currentTimeMillis() + 86_400_000L * 15
        )

        assertFalse(activeTrialUser.isAdminUser())
        assertFalse(activeTrialUser.isLifetimeAccess())
        assertTrue(activeTrialUser.isMembershipActive())
        assertEquals("১ মাসের ফ্রি ট্রায়াল", activeTrialUser.effectiveDisplayPlanName())

        val verifiedSubscriptionUser = User(
            id = "uid_verified_sub",
            name = "Verified Paid Writer",
            email = "paid@example.com",
            role = User.ROLE_WRITER,
            activePlanId = "paid_3_months",
            activePlanName = "৩ মাসের প্ল্যান",
            isVerifiedMember = true,
            membershipExpiresAt = 0L,
            subscriptionValidUntil = System.currentTimeMillis() + 86_400_000L * 60
        )

        assertFalse(verifiedSubscriptionUser.isAdminUser())
        assertFalse(verifiedSubscriptionUser.isLifetimeAccess())
        assertTrue(verifiedSubscriptionUser.isMembershipActive())
        assertEquals("৩ মাসের প্ল্যান", verifiedSubscriptionUser.effectiveDisplayPlanName())
    }

    @Test
    fun `legacy lifetime membership records remain active without granting admin privileges`() {
        val paidRegistrationLegacyUser = User(
            id = "uid_legacy_paid",
            name = "Legacy Lifetime Member",
            email = "legacy@example.com",
            role = User.ROLE_WRITER,
            hasPaidRegistration = true
        )
        assertFalse(paidRegistrationLegacyUser.isAdminUser())
        assertTrue(paidRegistrationLegacyUser.isLifetimeAccess())
        assertTrue(paidRegistrationLegacyUser.isMembershipActive())
        assertEquals(
            "আজীবন সদস্যপদ (Lifetime)",
            paidRegistrationLegacyUser.effectiveDisplayPlanName()
        )

        val statusLifetimeUser = User(
            id = "uid_status_lifetime",
            name = "Status Lifetime Member",
            email = "status_lifetime@example.com",
            role = User.ROLE_USER,
            membershipStatus = "lifetime",
            activePlanId = "lifetime"
        )
        assertFalse(statusLifetimeUser.isAdminUser())
        assertTrue(statusLifetimeUser.isLifetimeAccess())
        assertTrue(statusLifetimeUser.isMembershipActive())
    }
}
