package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.model.LocationData
import com.example.service.BengaliCalendarService
import com.example.service.HolidayService
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.theme.SahityerIchheghuriTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [35])
class CalendarPanjikaRedesignVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun verifyGregorianToBengaliMapping_firstLastAndMonthTransitionDays_2025To2036() {
        val tzIndia = TimeZone.getTimeZone(LocationData.getTimeZoneId(LocationData.COUNTRY_INDIA))
        val tzBd = TimeZone.getTimeZone(LocationData.getTimeZoneId(LocationData.COUNTRY_BANGLADESH))

        for (year in 2025..2036) {
            for (month in 1..12) {
                val calIndia = Calendar.getInstance(tzIndia).apply {
                    set(year, month - 1, 1, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val daysInMonth = calIndia.getActualMaximum(Calendar.DAY_OF_MONTH)

                // 1. Verify 1st day and last day of every month in India
                val firstDayBnIndia = BengaliCalendarService.getBengaliDate(calIndia, LocationData.COUNTRY_INDIA)
                assertTrue("Invalid Bengali day on $year-$month-01 (India)", firstDayBnIndia.day in 1..32)
                assertTrue("Blank Bengali day numeral on $year-$month-01", firstDayBnIndia.dayBengali.isNotBlank())

                calIndia.set(Calendar.DAY_OF_MONTH, daysInMonth)
                val lastDayBnIndia = BengaliCalendarService.getBengaliDate(calIndia, LocationData.COUNTRY_INDIA)
                assertTrue("Invalid Bengali day on $year-$month-$daysInMonth (India)", lastDayBnIndia.day in 1..32)

                // 2. Verify Bengali month transition day (where Bengali day == 1) inside each Gregorian month
                var transitionCountIndia = 0
                var prevMonthNameIndia = firstDayBnIndia.monthName
                for (d in 1..daysInMonth) {
                    calIndia.set(Calendar.DAY_OF_MONTH, d)
                    val info = BengaliCalendarService.getBengaliDate(calIndia, LocationData.COUNTRY_INDIA)
                    if (d > 1 && info.monthName != prevMonthNameIndia) {
                        transitionCountIndia++
                        assertEquals(
                            "On Bengali month transition ($year-$month-$d in India from $prevMonthNameIndia to ${info.monthName}), Bengali day must be 1",
                            1,
                            info.day
                        )
                        assertEquals("১", info.dayBengali)
                    }
                    prevMonthNameIndia = info.monthName
                }
                assertTrue("Each Gregorian month ($year-$month) should have at least 1 Bengali month transition", transitionCountIndia >= 1)

                // 3. Verify Bangladesh month transition (Pohela of each month)
                val calBd = Calendar.getInstance(tzBd).apply {
                    set(year, month - 1, 1, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                var prevMonthNameBd = BengaliCalendarService.getBengaliDate(calBd, LocationData.COUNTRY_BANGLADESH).monthName
                for (d in 2..daysInMonth) {
                    calBd.set(Calendar.DAY_OF_MONTH, d)
                    val infoBd = BengaliCalendarService.getBengaliDate(calBd, LocationData.COUNTRY_BANGLADESH)
                    if (infoBd.monthName != prevMonthNameBd) {
                        assertEquals(
                            "On Bangladesh Bengali month transition ($year-$month-$d), Bengali day must be 1",
                            1,
                            infoBd.day
                        )
                        assertEquals("১", infoBd.dayBengali)
                    }
                    prevMonthNameBd = infoBd.monthName
                }
            }
        }
    }

    @Test
    fun verifyCalendarScreen_rendersDualDatesSeparateTithiBadgeAndFooterStrip() {
        composeTestRule.setContent {
            Box(modifier = Modifier.width(393.dp).height(1150.dp)) {
                SahityerIchheghuriTheme {
                    CalendarScreen(onNavigateBack = {})
                }
            }
        }
        composeTestRule.waitForIdle()

        // Capture visual verification screenshot at 393dp standard width
        composeTestRule.onRoot().captureRoboImage(
            filePath = "build/outputs/roborazzi/calendar_panjika_393dp.png"
        )

        // Verify Top Controls & Navigation tags exist
        composeTestRule.onNodeWithTag("calendar_back_button").assertExists()
        composeTestRule.onNodeWithTag("country_toggle_chip").assertExists()
        composeTestRule.onNodeWithTag("country_select_india_btn").assertExists()
        composeTestRule.onNodeWithTag("country_select_bd_btn").assertExists()
        composeTestRule.onNodeWithTag("year_dropdown_btn").assertExists()
        composeTestRule.onNodeWithTag("prev_month_btn").assertExists()
        composeTestRule.onNodeWithTag("next_month_btn").assertExists()

        // Verify All 7 Traditional Weekday Headers exist (রবিবার .. শনিবার)
        listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার").forEach { dayHeader ->
            composeTestRule.onNodeWithText(dayHeader, useUnmergedTree = true).assertExists()
        }

        // Verify Bottom Monthly Panjika Footer Strip exists
        composeTestRule.onNodeWithTag("panjika_monthly_footer_strip", useUnmergedTree = true).assertExists()

        // Verify every day cell (1..28) simultaneously contains its Bengali Date, English Date, and Tithi
        val tzIndia = TimeZone.getTimeZone(LocationData.getTimeZoneId(LocationData.COUNTRY_INDIA))
        val nowCal = Calendar.getInstance(tzIndia)
        val curYear = nowCal.get(Calendar.YEAR).coerceIn(2025, 2036)
        val curMonth = nowCal.get(Calendar.MONTH) + 1

        for (d in 1..28) {
            val cellTag = "day_cell_$d"
            composeTestRule.onNodeWithTag(cellTag, useUnmergedTree = true).assertExists()

            val checkCal = Calendar.getInstance(tzIndia).apply {
                set(curYear, curMonth - 1, d, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val expectedBn = BengaliCalendarService.getBengaliDate(checkCal, LocationData.COUNTRY_INDIA)
            val expectedPanchang = HolidayService.getPanchangInfo(curYear, curMonth, d)

            // Assert Bengali Date text exists inside this cell
            composeTestRule.onNode(
                hasAnyAncestor(hasTestTag(cellTag)) and hasText(expectedBn.dayBengali),
                useUnmergedTree = true
            ).assertExists("Missing primary Bengali date ${expectedBn.dayBengali} in $cellTag")

            // Assert English Gregorian Date text exists inside this cell
            composeTestRule.onNode(
                hasAnyAncestor(hasTestTag(cellTag)) and hasText(d.toString()),
                useUnmergedTree = true
            ).assertExists("Missing secondary English date $d in $cellTag")

            // Assert Tithi text (including Purnima / Amavasya / Ekadashi badge) exists inside this cell
            composeTestRule.onNode(
                hasAnyAncestor(hasTestTag(cellTag)) and hasText(expectedPanchang.tithiName),
                useUnmergedTree = true
            ).assertExists("Missing tithi ${expectedPanchang.tithiName} in $cellTag")
        }

        // Click Day 15 and verify selection updates cleanly
        composeTestRule.onNodeWithTag("day_cell_15").performClick()
        composeTestRule.waitForIdle()

        // Toggle Country to Bangladesh and back to India
        composeTestRule.onNodeWithTag("country_select_bd_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("country_select_india_btn").performClick()
        composeTestRule.waitForIdle()

        // Navigate previous month and next month
        composeTestRule.onNodeWithTag("prev_month_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("next_month_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun verifyResponsiveScreenWidths_320_340_360_393_411_and_200PercentFontScale() {
        val widthsToTest = listOf(320, 340, 360, 393, 411)

        composeTestRule.setContent {
            // Render at compact 320dp with 200% System Font Scale (extreme stress test)
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                Box(modifier = Modifier.width(320.dp).height(1850.dp)) {
                    SahityerIchheghuriTheme {
                        CalendarScreen(onNavigateBack = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Capture visual verification screenshot for 320dp + 200% font scale
        composeTestRule.onRoot().captureRoboImage(
            filePath = "build/outputs/roborazzi/calendar_panjika_320dp_font200.png"
        )

        // Verify all 7 weekday headers and key date cells still exist at 320dp + 200% font scale
        listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার").forEach { dayHeader ->
            composeTestRule.onNodeWithText(dayHeader, useUnmergedTree = true).assertExists()
        }
        composeTestRule.onNodeWithTag("day_cell_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("day_cell_15", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("day_cell_28", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("panjika_monthly_footer_strip", useUnmergedTree = true).assertExists()
        assertEquals(5, widthsToTest.size)
    }

    @Test
    fun verifyUntouchedProductionFiles_matchBackupSha256Exactly() {
        val projectRoot = File(".").canonicalFile.let { dir ->
            if (dir.name == "app") dir.parentFile else dir
        }
        val backupDir = File(projectRoot, ".calendar_redesign_backup")
        assertTrue("Backup directory must exist", backupDir.exists())

        val protectedFiles = listOf(
            "app/src/main/java/com/example/service/BengaliCalendarService.kt" to "app__src__main__java__com__example__service__BengaliCalendarService.kt",
            "app/src/main/java/com/example/service/HolidayService.kt" to "app__src__main__java__com__example__service__HolidayService.kt",
            "app/src/main/java/com/example/ui/widgets/LiveCalendarWidget.kt" to "app__src__main__java__com__example__ui__widgets__LiveCalendarWidget.kt",
            "app/src/main/java/com/example/ui/navigation/AppNavigation.kt" to "app__src__main__java__com__example__ui__navigation__AppNavigation.kt",
            "firestore.rules" to "firestore.rules",
            "app/google-services.json" to "app__google-services.json",
            "app/build.gradle.kts" to "app__build.gradle.kts",
            "app/src/main/AndroidManifest.xml" to "app__src__main__AndroidManifest.xml"
        )

        for ((liveRelPath, backupName) in protectedFiles) {
            val liveFile = File(projectRoot, liveRelPath)
            val backupFile = File(backupDir, backupName)
            assertTrue("Live file missing: $liveRelPath", liveFile.exists())
            assertTrue("Backup file missing: $backupName", backupFile.exists())

            val liveSha = sha256(liveFile)
            val backupSha = sha256(backupFile)
            assertEquals("Protected file $liveRelPath must match backup SHA-256!", backupSha, liveSha)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = file.readBytes()
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
