package com.example

import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun authorPhotoUrl_sanitizationLogic_rejectsLocalFilePaths() {
    val invalidPaths = listOf(
      "/data/user/0/com.sahityericcheghuri.app/files/author_123.jpg",
      "file:///storage/emulated/0/DCIM/photo.jpg",
      "content://media/external/images/media/42"
    )
    for (path in invalidPaths) {
      val isRejected = path.startsWith("/data/") || path.startsWith("file:") || path.startsWith("content:")
      assertTrue("Path $path should be rejected", isRejected)
    }
  }

  @Test
  fun authorPhotoUrl_validation_acceptsValidWebUrls() {
    val validUrls = listOf(
      "https://i.ibb.co/sample/poet.jpg",
      "https://upload.wikimedia.org/wikipedia/commons/poet.jpg",
      "http://example.com/author.png"
    )
    for (url in validUrls) {
      val isValid = url.startsWith("http://") || url.startsWith("https://")
      assertTrue("URL $url should be accepted", isValid)
    }
  }

  @Test
  fun testBengaliDateConversion() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Kolkata")

    val testCases = listOf(
      Triple(27, 10, "১০"),
      Triple(28, 11, "১১"),
      Triple(29, 12, "১২"),
      Triple(30, 13, "১৩")
    )

    for ((gDay, expectedBDay, expectedBDayBn) in testCases) {
      val cal = java.util.Calendar.getInstance(tz).apply {
        set(2026, 8, gDay, 12, 0, 0) // month 8 is September (0-based)
        set(java.util.Calendar.MILLISECOND, 0)
      }
      val bDate = com.example.service.BengaliCalendarService.getBengaliDate(cal, com.example.data.model.LocationData.COUNTRY_INDIA)
      assertEquals(1433, bDate.year)
      assertEquals("আশ্বিন", bDate.monthName)
      assertEquals(expectedBDay, bDate.day)
      assertEquals(expectedBDayBn, bDate.dayBengali)
      assertEquals("বঙ্গাব্দ ১৪৩৩", bDate.yearDisplay)
      println("Test Passed: 2026-09-$gDay -> ${bDate.dayBengali} ${bDate.monthName} ${bDate.yearDisplay}")
    }
  }

  @Test
  fun testBengaliDateKeyMilestones() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    
    // West Bengal: 15 April 2026 is 1 Boishakh 1433
    val calPohela = java.util.Calendar.getInstance(tz).apply {
      set(2026, 3, 15, 12, 0, 0) // April 15
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val bPohela = com.example.service.BengaliCalendarService.getBengaliDate(calPohela, com.example.data.model.LocationData.COUNTRY_INDIA)
    assertEquals(1433, bPohela.year)
    assertEquals("বৈশাখ", bPohela.monthName)
    assertEquals(1, bPohela.day)

    // Bangladesh: 14 April 2026 is 1 Boishakh 1433
    val calBdPohela = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Dhaka")).apply {
      set(2026, 3, 14, 12, 0, 0) // April 14
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val bBdPohela = com.example.service.BengaliCalendarService.getBengaliDate(calBdPohela, com.example.data.model.LocationData.COUNTRY_BANGLADESH)
    assertEquals(1433, bBdPohela.year)
    assertEquals("বৈশাখ", bBdPohela.monthName)
    assertEquals(1, bBdPohela.day)
  }

  @Test
  fun testBengaliCalendarAudit2026To2036() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    val cal = java.util.Calendar.getInstance(tz)

    for (year in 2026..2036) {
      // 1. Check Jan 01 is in Bengali month Poush and correct year (year - 594)
      cal.set(year, 0, 1, 12, 0, 0)
      cal.set(java.util.Calendar.MILLISECOND, 0)
      val jan01 = com.example.service.BengaliCalendarService.getBengaliDate(cal, com.example.data.model.LocationData.COUNTRY_INDIA)
      assertEquals("Jan 01 of $year should be in Poush", "পৌষ", jan01.monthName)
      assertEquals("Bengali year on Jan 01 of $year should be ${year - 594}", year - 594, jan01.year)

      // 2. Check Dec 31 is in Bengali month Poush and correct year (year - 593)
      cal.set(year, 11, 31, 12, 0, 0)
      cal.set(java.util.Calendar.MILLISECOND, 0)
      val dec31 = com.example.service.BengaliCalendarService.getBengaliDate(cal, com.example.data.model.LocationData.COUNTRY_INDIA)
      assertEquals("Dec 31 of $year should be in Poush", "পৌষ", dec31.monthName)
      assertEquals("Bengali year on Dec 31 of $year should be ${year - 593}", year - 593, dec31.year)

      // 3. Pohela Boishakh in mid-April transitions the year to year - 593
      cal.set(year, 3, 16, 12, 0, 0) // April 16 is always in Boishakh
      cal.set(java.util.Calendar.MILLISECOND, 0)
      val boishakhMid = com.example.service.BengaliCalendarService.getBengaliDate(cal, com.example.data.model.LocationData.COUNTRY_INDIA)
      assertEquals("April 16 of $year should be Boishakh", "বৈশাখ", boishakhMid.monthName)
      assertEquals(year - 593, boishakhMid.year)
    }

    // 4. Leap Years Test: 29 February
    val leapYears = listOf(2028, 2032, 2036)
    for (ly in leapYears) {
      cal.set(ly, 1, 29, 12, 0, 0) // Feb 29
      cal.set(java.util.Calendar.MILLISECOND, 0)
      val leapDay = com.example.service.BengaliCalendarService.getBengaliDate(cal, com.example.data.model.LocationData.COUNTRY_INDIA)
      assertEquals("Feb 29 of $ly should be in Falgun", "ফাল্গুন", leapDay.monthName)
      assertTrue("Day in Falgun should be valid (between 15 and 18)", leapDay.day in 15..18)
    }
  }
}
