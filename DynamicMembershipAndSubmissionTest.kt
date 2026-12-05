package com.example

import com.example.data.model.MembershipPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DynamicMembershipAndSubmissionTest {

    @Test
    fun `test five default membership plans match official specification`() {
        val plans = MembershipPlan.getDefaultPlans()
        assertEquals(5, plans.size)

        val free1 = plans[0]
        assertEquals("free_1_month", free1.id)
        assertEquals("১ মাসের ফ্রি ট্রায়াল", free1.title)
        assertEquals(1, free1.durationMonths)
        assertEquals(0.0, free1.price, 0.001)
        assertTrue(free1.isActive)
        assertEquals(1, free1.order)

        val paid1 = plans[1]
        assertEquals("paid_1_month", paid1.id)
        assertEquals("১ মাসের প্ল্যান", paid1.title)
        assertEquals(1, paid1.durationMonths)
        assertEquals(99.0, paid1.price, 0.001)
        assertTrue(paid1.isActive)
        assertEquals(2, paid1.order)

        val paid3 = plans[2]
        assertEquals("paid_3_months", paid3.id)
        assertEquals("৩ মাসের প্ল্যান", paid3.title)
        assertEquals(3, paid3.durationMonths)
        assertEquals(199.0, paid3.price, 0.001)
        assertTrue(paid3.isActive)
        assertEquals(3, paid3.order)

        val paid6 = plans[3]
        assertEquals("paid_6_months", paid6.id)
        assertEquals("৬ মাসের প্ল্যান", paid6.title)
        assertEquals(6, paid6.durationMonths)
        assertEquals(299.0, paid6.price, 0.001)
        assertTrue(paid6.isActive)
        assertEquals(4, paid6.order)

        val paid12 = plans[4]
        assertEquals("paid_12_months", paid12.id)
        assertEquals("১ বছরের প্ল্যান", paid12.title)
        assertEquals(12, paid12.durationMonths)
        assertEquals(499.0, paid12.price, 0.001)
        assertTrue(paid12.isActive)
        assertEquals(5, paid12.order)
    }

    @Test
    fun `test parseSettingsDocument parses dynamic active plans and respects order and price changes`() {
        val docMap = mapOf(
            "membership_plans_system_enabled" to true,
            "plans" to mapOf(
                "free_1_month" to mapOf(
                    "id" to "free_1_month",
                    "title" to "১ মাসের ফ্রি ট্রায়াল",
                    "durationMonths" to 1,
                    "price" to 0,
                    "isActive" to false, // Admin disabled free trial
                    "order" to 1,
                    "description" to "১ মাসের জন্য বিনামূল্যে সাহিত্য জমা ও লেখক সদস্যপদ সুবিধা।"
                ),
                "paid_1_month" to mapOf(
                    "id" to "paid_1_month",
                    "title" to "১ মাসের প্ল্যান",
                    "durationMonths" to 1,
                    "price" to 129, // Admin updated price from 99 to 129
                    "isActive" to true,
                    "order" to 3,
                    "description" to "১ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।"
                ),
                "paid_3_months" to mapOf(
                    "id" to "paid_3_months",
                    "title" to "৩ মাসের প্ল্যান",
                    "durationMonths" to 3,
                    "price" to 199,
                    "isActive" to true,
                    "order" to 2, // Moved before 1-month plan
                    "description" to "৩ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।"
                )
            )
        )

        val parsed = MembershipPlan.parseSettingsDocument(docMap)
        assertTrue(parsed.systemEnabled)
        val activePlans = parsed.plans.filter { it.isActive && it.isAvailable }.sortedBy { it.order }

        // Free plan was disabled, so 4 plans should remain active
        assertEquals(4, activePlans.size)
        assertFalse(activePlans.any { it.id == "free_1_month" })

        // First active plan should be paid_3_months (order 2), followed by paid_1_month (order 3, price 129)
        assertEquals("paid_3_months", activePlans[0].id)
        assertEquals("paid_1_month", activePlans[1].id)
        assertEquals(129.0, activePlans[1].price, 0.001)
    }

    @Test
    fun `test parseSettingsDocument handles system disabled and corrupted fields safely`() {
        val disabledMap = mapOf(
            "membership_plans_system_enabled" to false,
            "plans" to emptyMap<String, Any>()
        )
        val parsedDisabled = MembershipPlan.parseSettingsDocument(disabledMap)
        assertFalse(parsedDisabled.systemEnabled)

        // Null document falls back to 5 default plans safely
        val fallbackParsed = MembershipPlan.parseSettingsDocument(null)
        assertTrue(fallbackParsed.systemEnabled)
        assertEquals(5, fallbackParsed.plans.size)

        // Corrupted negative price or zero duration falls back to safe default values
        val corruptedMap = mapOf(
            "membership_plans_system_enabled" to true,
            "plans" to mapOf(
                "paid_1_month" to mapOf(
                    "id" to "paid_1_month",
                    "title" to "",
                    "durationMonths" to -5,
                    "price" to -99,
                    "isActive" to "invalid_bool",
                    "order" to 0
                )
            )
        )
        val parsedCorrupted = MembershipPlan.parseSettingsDocument(corruptedMap)
        val paid1 = parsedCorrupted.plans.first { it.id == "paid_1_month" }
        assertEquals("১ মাসের প্ল্যান", paid1.title)
        assertEquals(1, paid1.durationMonths)
        assertEquals(99.0, paid1.price, 0.001)
        assertTrue(paid1.isActive)
        assertEquals(2, paid1.order)
    }

    @Test
    fun `test calendar month arithmetic calculates accurate expiry for 1 3 6 and 12 months`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JANUARY, 31, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis

        // +1 calendar month from Jan 31, 2026 -> Feb 28, 2026
        val exp1 = MembershipPlan.calculateCalendarMonthsExpiry(startMillis, 1)
        val resCal1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = exp1 }
        assertEquals(2026, resCal1.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, resCal1.get(Calendar.MONTH))
        assertEquals(28, resCal1.get(Calendar.DAY_OF_MONTH))

        // +3 calendar months from Jan 31, 2026 -> April 30, 2026
        val exp3 = MembershipPlan.calculateCalendarMonthsExpiry(startMillis, 3)
        val resCal3 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = exp3 }
        assertEquals(2026, resCal3.get(Calendar.YEAR))
        assertEquals(Calendar.APRIL, resCal3.get(Calendar.MONTH))
        assertEquals(30, resCal3.get(Calendar.DAY_OF_MONTH))

        // +6 calendar months from Jan 31, 2026 -> July 31, 2026
        val exp6 = MembershipPlan.calculateCalendarMonthsExpiry(startMillis, 6)
        val resCal6 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = exp6 }
        assertEquals(2026, resCal6.get(Calendar.YEAR))
        assertEquals(Calendar.JULY, resCal6.get(Calendar.MONTH))
        assertEquals(31, resCal6.get(Calendar.DAY_OF_MONTH))

        // +12 calendar months from Jan 31, 2026 -> Jan 31, 2027
        val exp12 = MembershipPlan.calculateCalendarMonthsExpiry(startMillis, 12)
        val resCal12 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = exp12 }
        assertEquals(2027, resCal12.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, resCal12.get(Calendar.MONTH))
        assertEquals(31, resCal12.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `test UTR and optional HTTPS screenshot URL validators`() {
        assertTrue(MembershipPlan.isValidUtr("425612345678"))
        assertTrue(MembershipPlan.isValidUtr("UTR_9876543210"))
        assertFalse(MembershipPlan.isValidUtr("12345")) // Too short (< 10)
        assertFalse(MembershipPlan.isValidUtr("1234567890123456789012345")) // Too long (> 22)
        assertFalse(MembershipPlan.isValidUtr("UTR WITH SPACES"))

        assertTrue(MembershipPlan.isValidOptionalHttpsUrl(null))
        assertTrue(MembershipPlan.isValidOptionalHttpsUrl(""))
        assertTrue(MembershipPlan.isValidOptionalHttpsUrl("   "))
        assertTrue(MembershipPlan.isValidOptionalHttpsUrl("https://drive.google.com/file/d/12345/view"))
        assertFalse(MembershipPlan.isValidOptionalHttpsUrl("http://insecure-link.com/img.png"))
        assertFalse(MembershipPlan.isValidOptionalHttpsUrl("https://invalid link with spaces.com"))
        assertFalse(MembershipPlan.isValidOptionalHttpsUrl("not_a_url"))
    }
}
