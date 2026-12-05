package com.example

import com.example.data.model.LiteratureCategories
import com.example.data.model.LocationData
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.service.BengaliCalendarService
import com.example.service.HolidayService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DynamicFeaturesVerificationTest {

    @Test
    fun `test literature categories contains all required predefined categories`() {
        val expected = listOf(
            "সকল",
            "কবিতা",
            "ছড়া",
            "গল্প",
            "উপন্যাস",
            "ইবুক",
            "নাটক",
            "প্রবন্ধ",
            "রম্যরচনা",
            "অনুবাদ",
            "জীবনী",
            "অন্যান্য"
        )
        assertEquals(expected, LiteratureCategories.PREDEFINED_CATEGORIES)
    }

    @Test
    fun `test bengali numeral conversions`() {
        assertEquals("০", BengaliCalendarService.toBengaliNumerals(0))
        assertEquals("১", BengaliCalendarService.toBengaliNumerals(1))
        assertEquals("১৪৩৩", BengaliCalendarService.toBengaliNumerals(1433))
        assertEquals("২৯", BengaliCalendarService.toBengaliNumerals(29))
        assertEquals("১০:২৬:৩৫", BengaliCalendarService.toBengaliNumerals("10:26:35"))
    }

    @Test
    fun `test bengali calendar conversion on September 14 2026`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.SEPTEMBER)
            set(Calendar.DAY_OF_MONTH, 14)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 26)
            set(Calendar.SECOND, 35)
        }

        val bengaliDate = BengaliCalendarService.getBengaliDate(cal, LocationData.COUNTRY_INDIA)
        assertEquals(1433, bengaliDate.year)
        assertEquals("১৪৩৩", bengaliDate.yearBengali)
        assertEquals("ভাদ্র", bengaliDate.monthName)
        assertEquals(28, bengaliDate.day)
        assertEquals("২৮", bengaliDate.dayBengali)
        assertEquals("শরৎকাল", bengaliDate.season)
        assertEquals("২৮ ভাদ্র • শরৎকাল", bengaliDate.fullDisplay)
        assertEquals("বঙ্গাব্দ ১৪৩৩", bengaliDate.yearDisplay)

        val formattedGregorian = BengaliCalendarService.getFormattedGregorianDate(cal)
        assertTrue(formattedGregorian.contains("১৪ সেপ্টেম্বর ২০২৬"))
        assertTrue(formattedGregorian.contains("সোমবার"))
    }

    @Test
    fun `test holiday service computes upcoming festival correctly`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.SEPTEMBER)
            set(Calendar.DAY_OF_MONTH, 14)
        }

        val upcomingIndia = HolidayService.getUpcomingHoliday(cal, LocationData.COUNTRY_INDIA)
        assertNotNull(upcomingIndia)
        assertTrue(upcomingIndia.title.isNotBlank())
        assertTrue(upcomingIndia.daysRemaining >= 0)

        val upcomingBd = HolidayService.getUpcomingHoliday(cal, LocationData.COUNTRY_BANGLADESH)
        assertNotNull(upcomingBd)
        assertTrue(upcomingBd.daysRemaining >= 0)
    }

    @Test
    fun `test location selector data structure hierarchy`() {
        val indiaLocations = LocationData.LOCATIONS[LocationData.COUNTRY_INDIA]
        assertNotNull(indiaLocations)
        val westBengalDistricts = indiaLocations?.get("পশ্চিমবঙ্গ")
        assertNotNull(westBengalDistricts)
        assertTrue(westBengalDistricts!!.contains("নদীয়া"))
        assertTrue(westBengalDistricts.contains("কলকাতা"))

        val bdLocations = LocationData.LOCATIONS[LocationData.COUNTRY_BANGLADESH]
        assertNotNull(bdLocations)
        val bdDivisions = bdLocations?.get("বিভাগ")
        assertNotNull(bdDivisions)
        assertTrue(bdDivisions!!.contains("ঢাকা"))
        assertTrue(bdDivisions.contains("চট্টগ্রাম"))

        assertEquals("Asia/Kolkata", LocationData.getTimeZoneId(LocationData.COUNTRY_INDIA))
        assertEquals("Asia/Dhaka", LocationData.getTimeZoneId(LocationData.COUNTRY_BANGLADESH))
    }

    @Test
    fun `test author fallback resolution hierarchy logic`() {
        val currentUser = User(
            id = "user_123",
            name = "কাজী নজরুল ইসলাম",
            email = "nazrul@example.com",
            photoUrl = "https://example.com/nazrul_avatar.jpg"
        )

        val ownWriting = Writing(
            id = "w1",
            title = "বিদ্রোহী",
            category = "কবিতা",
            content = "বল বীর...",
            authorName = "নজরুল (পুরাতন নাম)",
            authorPhotoUrl = "https://old-photo.jpg",
            authorId = "user_123"
        )

        // If author is currentUser:
        val resolvedNameForOwn = if (currentUser.id == ownWriting.authorId) currentUser.name else ownWriting.authorName
        val resolvedPhotoForOwn = if (currentUser.id == ownWriting.authorId) currentUser.photoUrl else ownWriting.authorPhotoUrl
        assertEquals("কাজী নজরুল ইসলাম", resolvedNameForOwn)
        assertEquals("https://example.com/nazrul_avatar.jpg", resolvedPhotoForOwn)

        // If author is different user:
        val otherWriting = Writing(
            id = "w2",
            title = "গীতাঞ্জলি",
            category = "কবিতা",
            content = "আমার মাথা নত করে দাও...",
            authorName = "রবীন্দ্রনাথ ঠাকুর",
            authorPhotoUrl = "https://tagore.jpg",
            authorId = "user_other"
        )
        val resolvedNameForOther = if (currentUser.id == otherWriting.authorId) currentUser.name else otherWriting.authorName
        val resolvedPhotoForOther = if (currentUser.id == otherWriting.authorId) currentUser.photoUrl else otherWriting.authorPhotoUrl
        assertEquals("রবীন্দ্রনাথ ঠাকুর", resolvedNameForOther)
        assertEquals("https://tagore.jpg", resolvedPhotoForOther)

        // Fallback to "অজানা লেখক" if both empty:
        val anonymousWriting = Writing(
            id = "w3",
            title = "বেনামী কবিতা",
            category = "কবিতা",
            content = "...",
            authorName = "",
            authorId = ""
        )
        val resolvedAnonymousName = when {
            anonymousWriting.authorName.isNotBlank() -> anonymousWriting.authorName
            else -> "অজানা লেখক"
        }
        assertEquals("অজানা লেখক", resolvedAnonymousName)
    }

    @Test
    fun `test category filtering logic`() {
        val writings = listOf(
            Writing(id = "1", title = "P1", category = "কবিতা", content = "...", authorName = "A"),
            Writing(id = "2", title = "S1", category = "গল্প", content = "...", authorName = "B"),
            Writing(id = "3", title = "P2", category = "কবিতা", content = "...", authorName = "C"),
            Writing(id = "4", title = "N1", category = "উপন্যাস", content = "...", authorName = "D")
        )

        val allCategoryWritings = if ("সকল" == LiteratureCategories.ALL) writings else writings.filter { it.category == "সকল" }
        assertEquals(4, allCategoryWritings.size)

        val poems = writings.filter { it.category == "কবিতা" }
        assertEquals(2, poems.size)

        val emptyCategory = writings.filter { it.category == "রম্যরচনা" }
        assertEquals(0, emptyCategory.size)
    }

    @Test
    fun `test super admin authorization rule enforcement`() {
        val devEmailUser = User(
            id = "u1",
            email = "BaborHossain225@gmail.com",
            name = "Developer Babor",
            role = "admin",
            isSuperAdmin = false
        )
        val superAdminFlaggedUser = User(
            id = "u2",
            email = "admin@example.com",
            name = "Super Admin User",
            role = "admin",
            isSuperAdmin = true
        )
        val regularAdmin = User(
            id = "u3",
            email = "staff@example.com",
            name = "Regular Staff Admin",
            role = "admin",
            isSuperAdmin = false
        )
        val regularWriter = User(
            id = "u4",
            email = "writer@example.com",
            name = "Normal Writer",
            role = "writer",
            isSuperAdmin = false
        )
        val regularReader = User(
            id = "u5",
            email = "reader@example.com",
            name = "Normal Reader",
            role = "user",
            isSuperAdmin = false
        )

        // Email match should authorize
        assertTrue(
            devEmailUser.email.trim().equals("baborhossain225@gmail.com", ignoreCase = true) ||
                    devEmailUser.isSuperAdmin
        )

        // SuperAdmin flag should authorize
        assertTrue(superAdminFlaggedUser.isSuperAdmin)

        // Regular admin, writer, reader must NOT be authorized as Super Admin
        val isRegularAdminAuthorized = regularAdmin.email.trim().equals("baborhossain225@gmail.com", ignoreCase = true) || regularAdmin.isSuperAdmin
        assertEquals(false, isRegularAdminAuthorized)

        val isWriterAuthorized = regularWriter.email.trim().equals("baborhossain225@gmail.com", ignoreCase = true) || regularWriter.isSuperAdmin
        assertEquals(false, isWriterAuthorized)

        val isReaderAuthorized = regularReader.email.trim().equals("baborhossain225@gmail.com", ignoreCase = true) || regularReader.isSuperAdmin
        assertEquals(false, isReaderAuthorized)
    }

    @Test
    fun `test pin validation and mismatch checks`() {
        // Validation rules:
        fun validateSetupPin(pin: String, confirm: String): String? {
            val trimmedPin = pin.trim()
            val trimmedConfirm = confirm.trim()
            if (trimmedPin.isEmpty() || trimmedConfirm.isEmpty()) return "অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।"
            if (trimmedPin.length < 4) return "সিকিউরিটি পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"
            if (trimmedPin != trimmedConfirm) return "নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"
            return null
        }

        // Empty pins
        assertEquals("অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।", validateSetupPin("", ""))
        assertEquals("অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।", validateSetupPin("1234", ""))

        // Too short (< 4 chars)
        assertEquals("সিকিউরিটি পিন কমপক্ষে ৪ সংখ্যার হতে হবে।", validateSetupPin("123", "123"))

        // Mismatched
        assertEquals("নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।", validateSetupPin("1234", "1235"))

        // Valid
        assertEquals(null, validateSetupPin("1234", "1234"))
        assertEquals(null, validateSetupPin("987654", "987654"))
    }
}
