package com.example.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditLocation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HolidayItem
import com.example.data.model.LocationData
import com.example.service.BengaliCalendarService
import com.example.service.BengaliDateInfo
import com.example.service.HolidayService
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor7RosePink
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Calendar
import java.util.TimeZone

/**
 * Live Calendar & Clock Widget with synchronized Gregorian and Bengali calendars,
 * timezone switching (India / Bangladesh), and upcoming festival/holiday notification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveCalendarWidget(
    modifier: Modifier = Modifier,
    initialCountry: String = LocationData.COUNTRY_INDIA,
    initialState: String = "পশ্চিমবঙ্গ",
    initialDistrict: String = "নদীয়া",
    onOpenFullCalendar: () -> Unit = {}
) {
    var selectedCountry by remember { mutableStateOf(initialCountry) }
    var selectedState by remember { mutableStateOf(initialState) }
    var selectedDistrict by remember { mutableStateOf(initialDistrict) }

    var isLocationDialogVisible by remember { mutableStateOf(false) }

    // Timezone based on selected country
    val timeZoneId = remember(selectedCountry) {
        LocationData.getTimeZoneId(selectedCountry)
    }

    val initCal = remember(timeZoneId) { Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)) }
    var currentTimeString by remember(timeZoneId) { mutableStateOf(BengaliCalendarService.getFormattedTime(initCal)) }
    var gregorianDateString by remember(timeZoneId) { mutableStateOf(BengaliCalendarService.getFormattedGregorianDate(initCal)) }
    var bengaliDateInfo by remember(timeZoneId, selectedCountry) {
        mutableStateOf(BengaliCalendarService.getBengaliDate(initCal, selectedCountry))
    }
    var panchangDisplay by remember(timeZoneId) {
        mutableStateOf(HolidayService.getPanchangDisplay(initCal))
    }
    var upcomingHoliday by remember(timeZoneId, selectedCountry) {
        mutableStateOf(HolidayService.getUpcomingHoliday(initCal, selectedCountry))
    }

    // Live 1-second clock loop
    LaunchedEffect(timeZoneId, selectedCountry) {
        val tz = TimeZone.getTimeZone(timeZoneId)
        while (isActive) {
            val cal = Calendar.getInstance(tz)
            currentTimeString = BengaliCalendarService.getFormattedTime(cal)
            gregorianDateString = BengaliCalendarService.getFormattedGregorianDate(cal)
            bengaliDateInfo = BengaliCalendarService.getBengaliDate(cal, selectedCountry)
            panchangDisplay = HolidayService.getPanchangDisplay(cal)
            upcomingHoliday = HolidayService.getUpcomingHoliday(cal, selectedCountry)
            delay(1000)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenFullCalendar() }
            .testTag("live_calendar_widget"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg,
            contentColor = PureBlackCardText
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Location Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "স্থান",
                        tint = CategoryColor8CrimsonRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$selectedCountry • $selectedState • $selectedDistrict",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PureBlackCardText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CategoryColor2RoyalPurple.copy(alpha = 0.10f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clickable { isLocationDialogVisible = true }
                        .testTag("change_location_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditLocation,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "স্থান পরিবর্তন",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CategoryColor2RoyalPurple
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Real-Time Digital Clock
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CategoryColor2RoyalPurple.copy(alpha = 0.06f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = CategoryColor8CrimsonRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentTimeString.ifBlank { "১০:২৬:৩৫ AM" },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = PureBlackCardText,
                            modifier = Modifier.testTag("live_clock_display")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Gregorian Date
            Text(
                text = gregorianDateString.ifBlank { "সোমবার, ১৪ সেপ্টেম্বর ২০২৬" },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                ),
                color = PureBlackCardText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFullCalendar() }
                    .testTag("gregorian_date_display")
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Bengali Calendar (বঙ্গাব্দ) & Season
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CategoryColor9DeepTeal.copy(alpha = 0.06f),
                border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable { onOpenFullCalendar() }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = bengaliDateInfo.yearDisplay, // e.g. "বঙ্গাব্দ ১৪৩৩"
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CategoryColor8CrimsonRed
                    )
                    Text(
                        text = bengaliDateInfo.fullDisplay, // e.g. "২৯ ভাদ্র • শরৎকাল"
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        ),
                        color = PureBlackCardText,
                        modifier = Modifier.testTag("bengali_date_display")
                    )
                    Text(
                        text = panchangDisplay, // e.g. "শুক্লপক্ষ • পূর্ণিমা তিথি 🌕"
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CategoryColor9DeepTeal,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("panchang_display")
                    )
                }
            }

            // Divider before Holiday / Festival Section
            upcomingHoliday?.let { holiday ->
                Spacer(modifier = Modifier.height(14.dp))
                Divider(
                    color = PureWhiteCardBorder,
                    thickness = 1.dp
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Upcoming / Today Holiday Card Section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFullCalendar() }
                        .padding(vertical = 4.dp)
                        .testTag("upcoming_holiday_section"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (holiday.daysRemaining == 0L) CategoryColor5EmeraldGreen.copy(alpha = 0.12f) else CategoryColor7RosePink.copy(alpha = 0.12f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Celebration,
                                contentDescription = "উৎসব",
                                tint = if (holiday.daysRemaining == 0L) CategoryColor5EmeraldGreen else CategoryColor7RosePink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (holiday.daysRemaining == 0L) "✨ আজকের উৎসব ও বিশেষ তিথি" else "🎉 আসন্ন উৎসব / ছুটি",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor2RoyalPurple
                            )
                            if (holiday.isGovernmentHoliday) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = CategoryColor8CrimsonRed.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "সরকারি ছুটি",
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = CategoryColor8CrimsonRed
                                    )
                                }
                            } else if (holiday.daysRemaining == 0L) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = CategoryColor5EmeraldGreen.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "আজ",
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = CategoryColor5EmeraldGreen
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${holiday.title} (${holiday.dateString})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )

                        Text(
                            text = if (holiday.daysRemaining == 0L) {
                                if (holiday.description.isNotBlank()) holiday.description else "আজকের দিনটি সাহিত্য ও সৃষ্টিশীলতায় ভরে উঠুক!"
                            } else {
                                "আর ${BengaliCalendarService.toBengaliNumerals(holiday.daysRemaining.toInt())} দিন বাকি${if (holiday.description.isNotBlank()) " • " + holiday.description else ""}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryColor1Black
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "বিস্তারিত দেখুন",
                        tint = CategoryColor8CrimsonRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Open Full Interactive Calendar Button
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CategoryColor3SkyBlue.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFullCalendar() }
                    .testTag("open_full_calendar_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = CategoryColor3SkyBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "📅 সম্পূর্ণ ক্যালেন্ডার, পঞ্জিকা ও উৎসব সূচি দেখুন",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        ),
                        color = PureBlackCardText
                    )
                }
            }
        }
    }

    // Location Selection Dialog
    if (isLocationDialogVisible) {
        LocationSelectionDialog(
            currentCountry = selectedCountry,
            currentState = selectedState,
            currentDistrict = selectedDistrict,
            onDismiss = { isLocationDialogVisible = false },
            onLocationSelected = { country, state, district ->
                selectedCountry = country
                selectedState = state
                selectedDistrict = district
                isLocationDialogVisible = false
            }
        )
    }
}

/**
 * Dialog allowing user to select Country, Division/State, and District.
 */
@Composable
fun LocationSelectionDialog(
    currentCountry: String,
    currentState: String,
    currentDistrict: String,
    onDismiss: () -> Unit,
    onLocationSelected: (String, String, String) -> Unit
) {
    var tempCountry by remember { mutableStateOf(currentCountry) }
    val statesMap = LocationData.LOCATIONS[tempCountry] ?: emptyMap()
    val availableStates = statesMap.keys.toList()

    var tempState by remember(tempCountry) {
        mutableStateOf(if (availableStates.contains(currentState)) currentState else availableStates.firstOrNull() ?: "")
    }

    val availableDistricts = statesMap[tempState] ?: emptyList()
    var tempDistrict by remember(tempState) {
        mutableStateOf(if (availableDistricts.contains(currentDistrict)) currentDistrict else availableDistricts.firstOrNull() ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteCardBg,
        titleContentColor = PureBlackCardText,
        textContentColor = PureBlackCardText,
        title = {
            Text(
                text = "📍 স্থান ও সময় অঞ্চল নির্বাচন করুন",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PureBlackCardText
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "দেশ নির্বাচন করুন:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CategoryColor2RoyalPurple
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LocationData.COUNTRIES.forEach { country ->
                        val isSelected = (country == tempCountry)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    tempCountry = country
                                }
                                .testTag("select_country_$country")
                        ) {
                            Text(
                                text = country,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) Color.White else PureBlackCardText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (tempCountry == LocationData.COUNTRY_INDIA) "রাজ্য / অঞ্চল:" else "বিভাগ:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CategoryColor3SkyBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableStates.forEach { state ->
                        val isSelected = (state == tempState)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) CategoryColor3SkyBlue else PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) CategoryColor3SkyBlue else PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tempState = state }
                        ) {
                            Text(
                                text = state,
                                modifier = Modifier.padding(vertical = 6.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) Color.White else PureBlackCardText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "জেলা / এলাকা নির্বাচন:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CategoryColor9DeepTeal
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Grid or Flow of Districts
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableDistricts.chunked(3).forEach { rowDistricts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowDistricts.forEach { dist ->
                                val isSelected = (dist == tempDistrict)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) CategoryColor9DeepTeal.copy(alpha = 0.14f) else PureWhiteCardBg,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) CategoryColor9DeepTeal else PureWhiteCardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { tempDistrict = dist }
                                        .testTag("district_pill_$dist")
                                ) {
                                    Text(
                                        text = dist,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) CategoryColor9DeepTeal else PureBlackCardText
                                    )
                                }
                            }
                            // Fill remaining slots in row for alignment
                            repeat(3 - rowDistricts.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onLocationSelected(tempCountry, tempState, tempDistrict)
                },
                modifier = Modifier.testTag("confirm_location_btn")
            ) {
                Text("নিশ্চিত করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = CategoryColor8CrimsonRed)
            }
        }
    )
}

