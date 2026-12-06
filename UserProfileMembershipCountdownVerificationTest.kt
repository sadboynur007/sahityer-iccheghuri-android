package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.model.MembershipPlan
import com.example.data.model.User
import com.example.ui.screens.profile.MembershipLiveCountdownCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserProfileMembershipCountdownVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val oneMinuteMs = 60_000L
    private val oneHourMs = 60 * oneMinuteMs
    private val oneDayMs = 24 * oneHourMs

    @Test
    fun verify30DaysTo27DaysSequentialCountdown() {
        val baseNow = 1_750_000_000_000L
        val expiryAt30Days = baseNow + 30 * oneDayMs

        val user = User(
            id = "u_30d",
            email = "writer@example.com",
            name = "সাহিত্যিক",
            isVerifiedMember = true,
            activePlanId = MembershipPlan.ID_PAID_1_MONTH,
            activePlanName = "১ মাসের প্ল্যান",
            membershipStartAt = baseNow,
            membershipExpiresAt = expiryAt30Days,
            subscriptionValidUntil = expiryAt30Days,
            membershipStatus = "active"
        )

        val day30 = user.calculateCountdownState(baseNow)
        assertEquals(30L, day30.remainingDays)
        assertEquals("৩০ দিন বাকি", day30.formattedCountdownText)

        val day29 = user.calculateCountdownState(baseNow + 1 * oneDayMs)
        assertEquals(29L, day29.remainingDays)
        assertEquals("২৯ দিন বাকি", day29.formattedCountdownText)

        val day28 = user.calculateCountdownState(baseNow + 2 * oneDayMs)
        assertEquals(28L, day28.remainingDays)
        assertEquals("২৮ দিন বাকি", day28.formattedCountdownText)

        val day27 = user.calculateCountdownState(baseNow + 3 * oneDayMs)
        assertEquals(27L, day27.remainingDays)
        assertEquals("২৭ দিন বাকি", day27.formattedCountdownText)
    }

    @Test
    fun verifyDaysHoursAndMinutesFormattingAndMultiMonthSupport() {
        val baseNow = 1_750_000_000_000L
        // 29 days, 14 hours remaining
        val expiry29d14h = baseNow + 29 * oneDayMs + 14 * oneHourMs
        val user = User(
            id = "u_29d14h",
            email = "writer@example.com",
            name = "লেখক",
            isVerifiedMember = true,
            activePlanId = MembershipPlan.ID_PAID_1_MONTH,
            activePlanName = "১ মাসের প্ল্যান",
            membershipStartAt = baseNow,
            membershipExpiresAt = expiry29d14h
        )
        val stateExactHours = user.calculateCountdownState(baseNow)
        assertEquals(29L, stateExactHours.remainingDays)
        assertEquals(14L, stateExactHours.remainingHours)
        assertEquals(0L, stateExactHours.remainingMinutes)
        assertEquals("২৯ দিন ১৪ ঘণ্টা বাকি", stateExactHours.formattedCountdownText)
        assertEquals("২৯ দিন ১৪ ঘণ্টা বাকি", stateExactHours.shortDayHourText)

        // 29 days, 14 hours, 25 minutes remaining
        val expiryWithMinutes = expiry29d14h + 25 * oneMinuteMs
        val userWithMinutes = user.copy(membershipExpiresAt = expiryWithMinutes)
        val stateWithMinutes = userWithMinutes.calculateCountdownState(baseNow)
        assertEquals(29L, stateWithMinutes.remainingDays)
        assertEquals(14L, stateWithMinutes.remainingHours)
        assertEquals(25L, stateWithMinutes.remainingMinutes)
        assertEquals("২৯ দিন ১৪ ঘণ্টা ২৫ মিনিট বাকি", stateWithMinutes.formattedCountdownText)
        assertEquals("২৯ দিন ১৪ ঘণ্টা বাকি", stateWithMinutes.shortDayHourText)

        // Verify 2 months (60d), 6 months (180d), 1 year (365d)
        for (days in listOf(60L, 180L, 365L)) {
            val uMulti = user.copy(membershipExpiresAt = baseNow + days * oneDayMs + 5 * oneHourMs)
            val st = uMulti.calculateCountdownState(baseNow)
            assertTrue(st.isActive)
            assertEquals(days, st.remainingDays)
            assertEquals(5L, st.remainingHours)
        }
    }

    @Test
    fun verifyCountdownPersistsAccuratelyAcrossAppRestartAndHandlesExpiryAndLifetime() {
        val startMillis = 1_750_000_000_000L
        val expiryMillis = startMillis + 30 * oneDayMs

        val user = User(
            id = "u_persist",
            email = "member@example.com",
            name = "সদস্য",
            isVerifiedMember = true,
            membershipStartAt = startMillis,
            membershipExpiresAt = expiryMillis,
            membershipStatus = "active"
        )

        // Simulate app closed for 10 days and 10 hours, then reopened
        val reopenedNow = startMillis + 10 * oneDayMs + 10 * oneHourMs
        val reopenedState = user.calculateCountdownState(reopenedNow)
        assertTrue(reopenedState.isActive)
        assertEquals(19L, reopenedState.remainingDays)
        assertEquals(14L, reopenedState.remainingHours)
        assertEquals("১৯ দিন ১৪ ঘণ্টা বাকি", reopenedState.formattedCountdownText)

        // Simulate membership expired
        val afterExpiryNow = expiryMillis + 1000L
        val expiredState = user.calculateCountdownState(afterExpiryNow)
        assertFalse(expiredState.isActive)
        assertTrue(expiredState.isExpired)
        assertEquals("সদস্যপদের মেয়াদ শেষ", expiredState.statusTitle)
        assertEquals("সদস্যপদের মেয়াদ শেষ", expiredState.formattedCountdownText)

        // Verify lifetime membership shows "আজীবন সদস্য" and no countdown
        val lifetimeUser = user.copy(
            hasPaidRegistration = true,
            membershipStatus = "lifetime"
        )
        val lifetimeState = lifetimeUser.calculateCountdownState(reopenedNow)
        assertTrue(lifetimeState.isLifetime)
        assertTrue(lifetimeState.isActive)
        assertFalse(lifetimeState.isExpired)
        assertEquals("আজীবন সদস্য", lifetimeState.statusTitle)
        assertEquals("আজীবন সদস্য", lifetimeState.formattedCountdownText)

        // Verify missing expiry data does not fabricate an expiry
        val noDataUser = User(
            id = "u_none",
            email = "new@example.com",
            name = "নতুন ইউজার"
        )
        val noDataState = noDataUser.calculateCountdownState(reopenedNow)
        assertFalse(noDataState.isLifetime)
        assertFalse(noDataState.isActive)
        assertFalse(noDataState.isExpired)
        assertFalse(noDataState.hasExpiryData)
        assertEquals(0L, noDataState.expiryMillis)
    }

    @Test
    fun verifyMembershipLiveCountdownCardUiRendering() {
        val baseNow = 1_750_000_000_000L
        val activeUser = User(
            id = "u_ui_active",
            email = "active@example.com",
            name = "সক্রিয় লেখক",
            isVerifiedMember = true,
            activePlanName = "৬ মাসের প্ল্যান",
            membershipStartAt = baseNow,
            membershipExpiresAt = baseNow + 29 * oneDayMs + 14 * oneHourMs,
            membershipStatus = "active"
        )

        composeTestRule.setContent {
            MaterialTheme {
                MembershipLiveCountdownCard(
                    user = activeUser,
                    nowMillis = baseNow
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_membership_countdown_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_membership_countdown_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("২৯ দিন ১৪ ঘণ্টা বাকি").assertIsDisplayed()
        composeTestRule.onNodeWithTag("countdown_days_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("countdown_hours_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("countdown_minutes_box").assertIsDisplayed()
    }
}
