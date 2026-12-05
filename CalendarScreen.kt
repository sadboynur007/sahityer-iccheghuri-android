package com.example.ui.screens.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HolidayItem
import com.example.data.model.LocationData
import com.example.service.BengaliCalendarService
import com.example.service.BengaliDateInfo
import com.example.service.HolidayService
import com.example.service.MidnightRolloverManager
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
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateBack: () -> Unit
) {
    BackHandler {
        onNavigateBack()
    }

    var selectedCountry by remember { mutableStateOf(LocationData.COUNTRY_INDIA) }
    val tzId = remember(selectedCountry) { LocationData.getTimeZoneId(selectedCountry) }

    val rolloverTick by MidnightRolloverManager.currentDayEpochMillis.collectAsState()
    val currentNowCal = remember(tzId, rolloverTick) { Calendar.getInstance(TimeZone.getTimeZone(tzId)) }
    val todayYear = currentNowCal.get(Calendar.YEAR)
    val todayMonth = currentNowCal.get(Calendar.MONTH) + 1
    val todayDay = currentNowCal.get(Calendar.DAY_OF_MONTH)

    var currentYear by remember { mutableIntStateOf(todayYear.coerceIn(2025, 2036)) }
    var currentMonth by remember { mutableIntStateOf(todayMonth) } // 1..12
    var selectedDay by remember { mutableIntStateOf(todayDay) }

    val yearsRange = (2025..2036).toList()
    var isYearMenuExpanded by remember { mutableStateOf(false) }

    val monthNamesBn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    val weekDaysBn = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")

    // Days in current selected month
    val daysInMonth = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // First day of week for the 1st of month (1=Sun, 2=Mon... 7=Sat)
    val firstDayOfWeek = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday
    }

    // Selected Date Details (Set noon 12:00:00 to avoid timezone midnight jitter)
    val selectedDateCal = remember(currentYear, currentMonth, selectedDay, tzId) {
        Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth - 1)
            set(Calendar.DAY_OF_MONTH, selectedDay.coerceIn(1, daysInMonth))
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    val selectedBengaliInfo = remember(selectedDateCal, selectedCountry) {
        BengaliCalendarService.getBengaliDate(selectedDateCal, selectedCountry)
    }

    // Exact Gregorian-to-Bengali date mapping for every day of the displayed Gregorian month
    val monthlyBengaliDates = remember(currentYear, currentMonth, selectedCountry, tzId, daysInMonth) {
        val tz = TimeZone.getTimeZone(tzId)
        val map = HashMap<Int, BengaliDateInfo>(daysInMonth)
        val cellCal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth - 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (d in 1..daysInMonth) {
            cellCal.set(Calendar.DAY_OF_MONTH, d)
            map[d] = BengaliCalendarService.getBengaliDate(cellCal, selectedCountry)
        }
        map
    }

    val selectedPanchangInfo = remember(currentYear, currentMonth, selectedDay) {
        HolidayService.getPanchangInfo(currentYear, currentMonth, selectedDay.coerceIn(1, daysInMonth))
    }

    val selectedDayEvents = remember(currentYear, currentMonth, selectedDay, selectedCountry) {
        HolidayService.getHolidaysForDate(currentYear, currentMonth, selectedDay.coerceIn(1, daysInMonth), selectedCountry)
    }

    // All events in this month
    val monthlyEvents = remember(currentYear, currentMonth, selectedCountry) {
        HolidayService.getHolidaysForMonth(currentYear, currentMonth, selectedCountry)
    }

    // All events in this full year
    val yearlyEvents = remember(currentYear, selectedCountry) {
        HolidayService.getHolidaysForYear(currentYear, selectedCountry)
    }

    var holidayViewMode by remember { mutableStateOf("month") } // "month" or "year"
    var selectedCategoryFilter by remember { mutableStateOf("সব") }

    val currentDisplayEvents = remember(holidayViewMode, monthlyEvents, yearlyEvents, selectedCategoryFilter) {
        val baseList = if (holidayViewMode == "month") monthlyEvents else yearlyEvents
        if (selectedCategoryFilter == "সব") {
            baseList
        } else {
            baseList.filter { it.category == selectedCategoryFilter || (selectedCategoryFilter == "সরকারি ছুটি" && it.isGovernmentHoliday) }
        }
    }

    val filteredMonthlyEvents = remember(monthlyEvents, selectedCategoryFilter) {
        if (selectedCategoryFilter == "সব") {
            monthlyEvents
        } else {
            monthlyEvents.filter { it.category == selectedCategoryFilter || (selectedCategoryFilter == "সরকারি ছুটি" && it.isGovernmentHoliday) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "বাংলা ও ইংরেজি ক্যালেন্ডার",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "পঞ্জিকা, উৎসব ও সরকারি ছুটির সূচি (২০২৬ - ২০৩৬)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("calendar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                actions = {
                    // Country Switcher Chip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable {
                                selectedCountry = if (selectedCountry == LocationData.COUNTRY_INDIA) {
                                    LocationData.COUNTRY_BANGLADESH
                                } else {
                                    LocationData.COUNTRY_INDIA
                                }
                            }
                            .testTag("country_toggle_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedCountry == LocationData.COUNTRY_INDIA) "🇮🇳 ভারত (পশ্চিমবঙ্গ)" else "🇧🇩 বাংলাদেশ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("calendar_screen_scroll"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Year & Country Selector (2026 to 2036)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg,
                        contentColor = PureBlackCardText
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Country Selector Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "দেশ নির্বাচন:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor2RoyalPurple
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isIndia = selectedCountry == LocationData.COUNTRY_INDIA
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isIndia) CategoryColor2RoyalPurple else PureWhiteCardBg,
                                shadowElevation = if (isIndia) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.dp,
                                        color = if (isIndia) CategoryColor2RoyalPurple else PureWhiteCardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedCountry = LocationData.COUNTRY_INDIA }
                                    .testTag("country_select_india_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🇮🇳 ভারত (পশ্চিমবঙ্গ)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isIndia) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isIndia) Color.White else PureBlackCardText
                                    )
                                }
                            }

                            val isBd = selectedCountry == LocationData.COUNTRY_BANGLADESH
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isBd) CategoryColor5EmeraldGreen else PureWhiteCardBg,
                                shadowElevation = if (isBd) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.dp,
                                        color = if (isBd) CategoryColor5EmeraldGreen else PureWhiteCardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedCountry = LocationData.COUNTRY_BANGLADESH }
                                    .testTag("country_select_bd_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🇧🇩 বাংলাদেশ",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isBd) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isBd) Color.White else PureBlackCardText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বছর নির্বাচন করুন (২০২৬ - ২০৩৬):",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor3SkyBlue
                            )

                            Box {
                                OutlinedButton(
                                    onClick = { isYearMenuExpanded = true },
                                    modifier = Modifier.testTag("year_dropdown_btn"),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CategoryColor3SkyBlue),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${BengaliCalendarService.toBengaliNumerals(currentYear)} সাল ▾",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CategoryColor3SkyBlue
                                    )
                                }
                                DropdownMenu(
                                    expanded = isYearMenuExpanded,
                                    onDismissRequest = { isYearMenuExpanded = false },
                                    modifier = Modifier.background(PureWhiteCardBg)
                                ) {
                                    yearsRange.forEach { yr ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${BengaliCalendarService.toBengaliNumerals(yr)} (${yr})",
                                                    fontWeight = if (yr == currentYear) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (yr == currentYear) CategoryColor3SkyBlue else PureBlackCardText
                                                )
                                            },
                                            onClick = {
                                                currentYear = yr
                                                isYearMenuExpanded = false
                                                if (selectedDay > daysInMonth) selectedDay = 1
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Year Selector Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(yearsRange) { yr ->
                                val isSelected = yr == currentYear
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) CategoryColor3SkyBlue else PureWhiteCardBg,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) CategoryColor3SkyBlue else PureWhiteCardBorder
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            currentYear = yr
                                            if (selectedDay > daysInMonth) selectedDay = 1
                                        }
                                        .testTag("year_chip_$yr")
                                ) {
                                    Text(
                                        text = BengaliCalendarService.toBengaliNumerals(yr),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) Color.White else PureBlackCardText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Traditional Bengali Panjika Header & Responsive Bordered Date Grid
            item {
                val firstDayBn = monthlyBengaliDates[1] ?: selectedBengaliInfo
                val lastDayBn = monthlyBengaliDates[daysInMonth] ?: selectedBengaliInfo
                val engMonthShortNames = listOf(
                    "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
                    "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
                )
                val currentEngMonthShort = engMonthShortNames[(currentMonth - 1).coerceIn(0, 11)]
                val fullWeekDaysBn = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")

                val panjikaCreamBg = Color(0xFFFAF7F2)
                val panjikaEmptyCellBg = Color(0xFFF3EFE6)
                val panjikaNavy = Color(0xFF374259)
                val panjikaVermilion = Color(0xFFE04F26)
                val panjikaCrimsonText = Color(0xFFD94625)
                val panjikaGridBorder = Color(0xFF4A5568)
                val panjikaSelectedBg = Color(0xFFFFE8D6)
                val panjikaTodayBg = Color(0xFFE0F2FE)
                val panjikaFestivalBg = Color(0xFFFFF8EB)

                val density = LocalDensity.current
                val fontScale = density.fontScale.coerceAtLeast(1f)
                // Dampen extreme system font scale (e.g. 200%) inside compact 7-column grid cells so numerals never clip
                val gridFontGuard = if (fontScale > 1.25f) (1.2f / fontScale).coerceAtLeast(0.58f) else 1f

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = panjikaCreamBg,
                        contentColor = PureBlackCardText
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, panjikaNavy),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        // Month Switcher Bar (Preserves prev_month_btn, next_month_btn & full month title)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (currentMonth > 1) {
                                        currentMonth--
                                    } else if (currentYear > 2025) {
                                        currentYear--
                                        currentMonth = 12
                                    }
                                    if (selectedDay > daysInMonth) selectedDay = 1
                                },
                                enabled = currentYear > 2025 || currentMonth > 1,
                                modifier = Modifier.testTag("prev_month_btn")
                            ) {
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = "পূর্ববর্তী মাস",
                                    tint = panjikaNavy
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${monthNamesBn[currentMonth - 1]} ${BengaliCalendarService.toBengaliNumerals(currentYear)}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = panjikaNavy,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${selectedBengaliInfo.monthName} ${selectedBengaliInfo.yearBengali} • ${selectedBengaliInfo.season}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = panjikaCrimsonText,
                                    textAlign = TextAlign.Center
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (currentMonth < 12) {
                                        currentMonth++
                                    } else if (currentYear < 2036) {
                                        currentYear++
                                        currentMonth = 1
                                    }
                                    if (selectedDay > daysInMonth) selectedDay = 1
                                },
                                enabled = currentYear < 2036 || currentMonth < 12,
                                modifier = Modifier.testTag("next_month_btn")
                            ) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "পরবর্তী মাস",
                                    tint = panjikaNavy
                                )
                            }
                        }

                        // STEP 1.A: Traditional 5-Part Bengali Panjika Masthead Strip (Reference Image Header)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactHeader = maxWidth < 360.dp || fontScale > 1.3f
                            val isCompoundMonth = firstDayBn.monthName != lastDayBn.monthName
                            val centerMonthDisplay = when {
                                !isCompoundMonth -> firstDayBn.monthName
                                isCompactHeader -> "${firstDayBn.monthName}\n${lastDayBn.monthName}"
                                else -> "${firstDayBn.monthName}-${lastDayBn.monthName}"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .border(1.5.dp, panjikaNavy)
                                    .background(panjikaCreamBg),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Left Block: Dark Navy Background with Bengali Year (বাংলা সন)
                                Box(
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .fillMaxHeight()
                                        .background(panjikaNavy)
                                        .padding(horizontal = 3.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = selectedBengaliInfo.yearBengali,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = ((if (isCompactHeader) 13.5f else 16.5f) * gridFontGuard).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // 2. Left-Center Curved Badge: Opening Bengali Month + English Month
                                Box(
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 2.dp, vertical = 3.dp)
                                        .border(1.dp, panjikaNavy, RoundedCornerShape(10.dp))
                                        .background(panjikaCreamBg, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 2.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = firstDayBn.monthName,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = ((if (isCompactHeader) 7f else 8.5f) * gridFontGuard).sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                            ),
                                            color = panjikaNavy,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = currentEngMonthShort,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = ((if (isCompactHeader) 8f else 9.5f) * gridFontGuard).sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = panjikaNavy,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                // 3. Center Main Banner: Large Vermilion Orange-Red Banner with Bengali Month Name
                                Box(
                                    modifier = Modifier
                                        .weight(1.7f)
                                        .fillMaxHeight()
                                        .background(panjikaVermilion)
                                        .padding(horizontal = 4.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val centerFontBase = when {
                                        isCompoundMonth && isCompactHeader -> 11.5f
                                        isCompoundMonth -> 14f
                                        isCompactHeader -> 15.5f
                                        else -> 18.5f
                                    }
                                    Text(
                                        text = centerMonthDisplay,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = (centerFontBase * gridFontGuard).sp,
                                            lineHeight = ((centerFontBase + 2f) * gridFontGuard).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // 4. Right-Center Curved Badge: Next/Closing Bengali Month + Country Info
                                Box(
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 2.dp, vertical = 3.dp)
                                        .border(1.dp, panjikaNavy, RoundedCornerShape(10.dp))
                                        .background(panjikaCreamBg, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 2.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = lastDayBn.monthName,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = ((if (isCompactHeader) 7f else 8.5f) * gridFontGuard).sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                            ),
                                            color = panjikaNavy,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = if (selectedCountry == LocationData.COUNTRY_INDIA) "ভারত" else "বাংলাদেশ",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = ((if (isCompactHeader) 7f else 8.5f) * gridFontGuard).sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                            ),
                                            color = panjikaCrimsonText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                // 5. Right Block: Dark Navy Background with English Year
                                Box(
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .fillMaxHeight()
                                        .background(panjikaNavy)
                                        .padding(horizontal = 3.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentYear.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = ((if (isCompactHeader) 13.5f else 16.5f) * gridFontGuard).sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        // STEP 1.B: 7-Column Traditional Weekday Header Ribbon (রবিবার .. শনিবার)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactWeekHeader = maxWidth < 360.dp
                            val weekFontBase = if (isCompactWeekHeader) 7.2f else 8.6f
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .border(1.dp, panjikaNavy)
                            ) {
                                fullWeekDaysBn.forEachIndexed { index, dayName ->
                                    val isSunday = (index == 0)
                                    val headerBg = if (isSunday) panjikaVermilion else panjikaNavy
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(headerBg)
                                            .border(0.5.dp, panjikaCreamBg)
                                            .padding(vertical = 5.dp, horizontal = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayName,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = (weekFontBase * gridFontGuard).sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = ((weekFontBase + 1.5f) * gridFontGuard).sp,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // STEP 1.C, 1.D, 1.E: Responsive Traditional 7-Column Bordered Panjika Date Grid
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactGrid = maxWidth < 360.dp
                            val useStackedDualDate = maxWidth < 340.dp || fontScale > 1.35f

                            // Primary Element: Bengali Date (Largest, ExtraBold, Traditional Centerpiece)
                            val bnDateFontSize = ((if (isCompactGrid) 17.5f else 21f) * gridFontGuard).sp
                            // Secondary Element: English Gregorian Date (Smaller, beside or below Bengali Date)
                            val engDateFontSize = ((if (isCompactGrid) 9.5f else 11f) * gridFontGuard).sp
                            // Separate Bottom Slot: Tithi & Traditional Badge
                            val tithiFontSize = ((if (isCompactGrid) 7f else 8.2f) * gridFontGuard).sp
                            val badgeFontSize = ((if (isCompactGrid) 6.5f else 7.5f) * gridFontGuard).sp

                            val totalSlots = firstDayOfWeek - 1 + daysInMonth
                            val numRows = (totalSlots + 6) / 7
                            var emptySlotIndex = 0

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, panjikaGridBorder)
                                    .background(panjikaCreamBg)
                            ) {
                                for (row in 0 until numRows) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        for (col in 0 until 7) {
                                            val dayNumber = (row * 7 + col) - (firstDayOfWeek - 2)
                                            if (dayNumber in 1..daysInMonth) {
                                                val isToday = (currentYear == todayYear && currentMonth == todayMonth && dayNumber == todayDay)
                                                val isSelected = (dayNumber == selectedDay)
                                                val dayEvents = HolidayService.getHolidaysForDate(
                                                    currentYear,
                                                    currentMonth,
                                                    dayNumber,
                                                    selectedCountry,
                                                    includePanchang = true
                                                )
                                                val hasGovHoliday = dayEvents.any { it.isGovernmentHoliday }
                                                val festivalEvent = dayEvents.firstOrNull { !it.isGovernmentHoliday && it.category != "পঞ্জিকা ও তিথি" }
                                                val hasFestival = festivalEvent != null
                                                val panchang = HolidayService.getPanchangInfo(currentYear, currentMonth, dayNumber)
                                                val cellBengaliInfo = monthlyBengaliDates[dayNumber]
                                                val bengaliDayText = cellBengaliInfo?.dayBengali ?: ""
                                                val isBengaliMonthStart = (cellBengaliInfo?.day == 1)

                                                val isRedDay = (col == 0) || hasGovHoliday
                                                // Bengali Date is the primary element: Vermilion Red on Sunday/Gov Holiday, Dark Navy on weekdays
                                                val bnPrimaryColor = if (isRedDay) panjikaCrimsonText else panjikaNavy
                                                val engSecondaryColor = if (isRedDay || isBengaliMonthStart) panjikaCrimsonText else panjikaNavy

                                                val cellBgColor = when {
                                                    isSelected -> panjikaSelectedBg
                                                    isToday -> panjikaTodayBg
                                                    hasGovHoliday -> Color(0xFFFFF3EE)
                                                    hasFestival -> panjikaFestivalBg
                                                    else -> panjikaCreamBg
                                                }

                                                val cellBorderWidth = when {
                                                    isSelected -> 2.dp
                                                    isToday -> 1.5.dp
                                                    else -> 0.5.dp
                                                }
                                                val cellBorderColor = when {
                                                    isSelected -> panjikaCrimsonText
                                                    isToday -> CategoryColor3SkyBlue
                                                    else -> panjikaGridBorder
                                                }

                                                val isPurnima = panchang.specialEvent == "পূর্ণিমা"
                                                val isAmavasya = panchang.specialEvent == "অমাবস্যা"
                                                val isEkadashi = panchang.tithiName == "একাদশী"

                                                // Active Traditional Panjika Date Cell
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .heightIn(min = 70.dp)
                                                        .background(cellBgColor)
                                                        .border(cellBorderWidth, cellBorderColor)
                                                        .clickable { selectedDay = dayNumber }
                                                        .testTag("day_cell_${dayNumber}")
                                                        .padding(horizontal = 2.dp, vertical = 3.dp),
                                                    contentAlignment = Alignment.TopCenter
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        // Top Micro Header: Bengali Month Transition (1st Day) / Gov Holiday / Festival / Today
                                                        if (isBengaliMonthStart || hasGovHoliday || isToday || hasFestival) {
                                                            Text(
                                                                text = when {
                                                                    isBengaliMonthStart -> cellBengaliInfo?.monthName ?: ""
                                                                    hasGovHoliday -> "ছুটি"
                                                                    isToday -> "আজ"
                                                                    else -> "উৎসব"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = (6.5f * gridFontGuard).sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    lineHeight = (7.5f * gridFontGuard).sp,
                                                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                                ),
                                                                color = when {
                                                                    isBengaliMonthStart || hasGovHoliday -> panjikaCrimsonText
                                                                    isToday -> CategoryColor3SkyBlue
                                                                    else -> panjikaNavy
                                                                },
                                                                textAlign = TextAlign.Center
                                                            )
                                                        } else {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                        }

                                                        // Main Date Area:
                                                        // 1. Primary Element = Bengali Date (Largest, ExtraBold, Centerpiece)
                                                        // 2. Secondary Element = Gregorian Date (Smaller, beside at bottom-right baseline or directly below)
                                                        if (useStackedDualDate) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.Center
                                                            ) {
                                                                Text(
                                                                    text = bengaliDayText,
                                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                                        fontSize = bnDateFontSize,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        lineHeight = bnDateFontSize,
                                                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                                    ),
                                                                    color = bnPrimaryColor,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                                Text(
                                                                    text = dayNumber.toString(),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = engDateFontSize,
                                                                        fontWeight = FontWeight.Bold,
                                                                        lineHeight = engDateFontSize
                                                                    ),
                                                                    color = engSecondaryColor,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                        } else {
                                                            Row(
                                                                verticalAlignment = Alignment.Bottom,
                                                                horizontalArrangement = Arrangement.Center,
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                // 1. Largest Primary Element: Bengali Date
                                                                Text(
                                                                    text = bengaliDayText,
                                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                                        fontSize = bnDateFontSize,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        lineHeight = bnDateFontSize,
                                                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                                    ),
                                                                    color = bnPrimaryColor,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                // 2. Secondary Smaller Element: Gregorian Date beside lower-right baseline
                                                                Text(
                                                                    text = dayNumber.toString(),
                                                                    modifier = Modifier.padding(bottom = 1.dp),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = engDateFontSize,
                                                                        fontWeight = FontWeight.Bold,
                                                                        lineHeight = engDateFontSize
                                                                    ),
                                                                    color = engSecondaryColor,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                        }

                                                        // 3. Separate Bottom Visual Slot: Tithi & Special Tithi Traditional Rounded/Oval Badge
                                                        if (isPurnima || isAmavasya || isEkadashi) {
                                                            val badgeBg = when {
                                                                isPurnima -> panjikaVermilion
                                                                isAmavasya -> panjikaNavy
                                                                else -> Color(0xFF475569)
                                                            }
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = badgeBg,
                                                                border = androidx.compose.foundation.BorderStroke(
                                                                    0.5.dp,
                                                                    if (isPurnima) panjikaNavy else panjikaCreamBg
                                                                ),
                                                                modifier = Modifier.padding(top = 1.dp)
                                                            ) {
                                                                Text(
                                                                    text = panchang.tithiName,
                                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = badgeFontSize,
                                                                        fontWeight = FontWeight.Bold,
                                                                        lineHeight = badgeFontSize,
                                                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                                    ),
                                                                    color = Color.White,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                        } else {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center
                                                            ) {
                                                                if (hasFestival) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .padding(end = 2.dp)
                                                                            .size(3.5.dp)
                                                                            .background(panjikaCrimsonText, CircleShape)
                                                                    )
                                                                }
                                                                Text(
                                                                    text = panchang.tithiName,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = tithiFontSize,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        lineHeight = tithiFontSize,
                                                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                                    ),
                                                                    color = if (isRedDay) panjikaCrimsonText else panjikaNavy,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                // STEP 1.E: Leading/Trailing Empty Panjika Cell with authoritative monthlyEvents
                                                val emptyCellEvent = monthlyEvents.getOrNull(emptySlotIndex)
                                                emptySlotIndex++
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .heightIn(min = 70.dp, max = 82.dp)
                                                        .background(panjikaEmptyCellBg)
                                                        .border(0.5.dp, panjikaGridBorder)
                                                        .padding(2.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (emptyCellEvent != null) {
                                                        val dayPrefix = emptyCellEvent.dateString.split(" ").firstOrNull() ?: ""
                                                        Text(
                                                            text = "$dayPrefix ${emptyCellEvent.title}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = ((if (isCompactGrid) 6f else 6.8f) * gridFontGuard).sp,
                                                                lineHeight = ((if (isCompactGrid) 7f else 8f) * gridFontGuard).sp,
                                                                fontWeight = FontWeight.Medium,
                                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                                            ),
                                                            color = if (emptyCellEvent.isGovernmentHoliday) panjikaCrimsonText else panjikaNavy,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 3
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 1.F: Traditional Bottom Monthly Panjika Strip (Reference Image Footer)
                        Spacer(modifier = Modifier.height(6.dp))
                        val monthlyPanchangFooterText = remember(currentYear, currentMonth, daysInMonth, monthlyBengaliDates, monthlyEvents) {
                            val purnimaDays = mutableListOf<String>()
                            val amavasyaDays = mutableListOf<String>()
                            val ekadashiDays = mutableListOf<String>()
                            for (d in 1..daysInMonth) {
                                val pInfo = HolidayService.getPanchangInfo(currentYear, currentMonth, d)
                                val bnDayStr = monthlyBengaliDates[d]?.dayBengali ?: BengaliCalendarService.toBengaliNumerals(d)
                                val engDayStr = BengaliCalendarService.toBengaliNumerals(d)
                                val pairLabel = "$bnDayStr ($engDayStr)"
                                if (pInfo.specialEvent == "পূর্ণিমা") purnimaDays.add(pairLabel)
                                if (pInfo.specialEvent == "অমাবস্যা") amavasyaDays.add(pairLabel)
                                if (pInfo.tithiName == "একাদশী") ekadashiDays.add(pairLabel)
                            }
                            buildList {
                                if (purnimaDays.isNotEmpty()) add("পূর্ণিমা: ${purnimaDays.joinToString(", ")}")
                                if (amavasyaDays.isNotEmpty()) add("অমাবস্যা: ${amavasyaDays.joinToString(", ")}")
                                if (ekadashiDays.isNotEmpty()) add("একাদশী: ${ekadashiDays.joinToString(", ")}")
                                monthlyEvents.take(6).forEach { ev ->
                                    add("${ev.dateString}: ${ev.title}")
                                }
                            }.joinToString(" • ")
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = panjikaEmptyCellBg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, panjikaGridBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjika_monthly_footer_strip")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(
                                    text = "মাসিক পঞ্জিকা ও উৎসব সূচি (${firstDayBn.monthName}${if (firstDayBn.monthName != lastDayBn.monthName) "-${lastDayBn.monthName}" else ""} ${selectedBengaliInfo.yearBengali}):",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (9.5f * gridFontGuard).sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = panjikaCrimsonText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = monthlyPanchangFooterText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (8.8f * gridFontGuard).sp,
                                        lineHeight = (12f * gridFontGuard).sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = panjikaNavy
                                )
                            }
                        }
                    }
                }
            }

            // 3. Selected Day Detailed Info Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PureWhiteCardBg,
                        contentColor = PureBlackCardText
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "নির্বাচিত দিনের বিস্তারিত:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CategoryColor2RoyalPurple
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CategoryColor9DeepTeal.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "${selectedPanchangInfo.paksha} • ${selectedPanchangInfo.tithiName} ${selectedPanchangInfo.moonSymbol}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CategoryColor9DeepTeal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Full Date display
                        Text(
                            text = BengaliCalendarService.getFormattedGregorianDate(selectedDateCal),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText
                        )
                        Text(
                            text = "${selectedBengaliInfo.dayBengali} ${selectedBengaliInfo.monthName} ${selectedBengaliInfo.yearBengali} • ${selectedBengaliInfo.season}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = CategoryColor8CrimsonRed
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Events list for selected date
                        if (selectedDayEvents.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                selectedDayEvents.forEach { event ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (event.isGovernmentHoliday) CategoryColor8CrimsonRed.copy(alpha = 0.08f) else CategoryColor2RoyalPurple.copy(alpha = 0.06f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (event.isGovernmentHoliday) "🔴" else "✨",
                                                fontSize = 16.sp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = event.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = PureBlackCardText
                                                    )
                                                    if (event.isGovernmentHoliday) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = CategoryColor8CrimsonRed
                                                        ) {
                                                            Text(
                                                                text = "ছুটি",
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (event.description.isNotBlank()) {
                                                    Text(
                                                        text = event.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CategoryColor1Black
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CategoryColor5EmeraldGreen.copy(alpha = 0.08f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "এই দিনে কোনো নির্ধারিত সরকারি ছুটি বা সাধারণ উৎসব নেই। সাহিত্য চর্চার জন্য একটি শুভ দিন!",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureBlackCardText
                                )
                            }
                        }
                    }
                }
            }

            // 4. Festival & Holiday Schedule (Monthly or Full Year)
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (holidayViewMode == "month") {
                                "${monthNamesBn[currentMonth - 1]}-এর উৎসব ও ছুটির সূচি (${BengaliCalendarService.toBengaliNumerals(currentDisplayEvents.size)}টি):"
                            } else {
                                "${BengaliCalendarService.toBengaliNumerals(currentYear)} সালের পূর্ণ ছুটির তালিকা (${BengaliCalendarService.toBengaliNumerals(currentDisplayEvents.size)}টি):"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Switcher: [চলতি মাস] | [পুরো সাল (পূর্ণ তালিকা)]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (holidayViewMode == "month") CategoryColor2RoyalPurple else PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (holidayViewMode == "month") CategoryColor2RoyalPurple else PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { holidayViewMode = "month" }
                                .testTag("holiday_mode_month_btn")
                        ) {
                            Text(
                                text = "📅 চলতি মাস (${monthNamesBn[currentMonth - 1]})",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (holidayViewMode == "month") FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (holidayViewMode == "month") Color.White else PureBlackCardText
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (holidayViewMode == "year") CategoryColor2RoyalPurple else PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (holidayViewMode == "year") CategoryColor2RoyalPurple else PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { holidayViewMode = "year" }
                                .testTag("holiday_mode_year_btn")
                        ) {
                            Text(
                                text = "📋 পুরো ${BengaliCalendarService.toBengaliNumerals(currentYear)} সাল (পূর্ণ তালিকা)",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (holidayViewMode == "year") FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (holidayViewMode == "year") Color.White else PureBlackCardText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("সব", "সরকারি ছুটি", "ধর্মীয় উৎসব", "জাতীয় দিবস", "সাংস্কৃতিক উৎসব", "পঞ্জিকা ও তিথি")) { cat ->
                            FilterChip(
                                selected = (selectedCategoryFilter == cat),
                                onClick = { selectedCategoryFilter = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Events Cards (Monthly or Full Year)
            if (currentDisplayEvents.isNotEmpty()) {
                items(currentDisplayEvents) { holiday ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = PureWhiteCardBg,
                            contentColor = PureBlackCardText
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (holiday.isGovernmentHoliday) CategoryColor8CrimsonRed.copy(alpha = 0.12f) else CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = holiday.dateString.split(" ").firstOrNull() ?: "১",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (holiday.isGovernmentHoliday) CategoryColor8CrimsonRed else CategoryColor2RoyalPurple
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = holiday.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureBlackCardText
                                    )
                                    if (holiday.isGovernmentHoliday) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = CategoryColor8CrimsonRed
                                        ) {
                                            Text(
                                                text = "সরকারি ছুটি",
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = holiday.dateString,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CategoryColor3SkyBlue
                                )

                                if (holiday.description.isNotBlank()) {
                                    Text(
                                        text = holiday.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CategoryColor1Black
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = if (holidayViewMode == "month") "এই মাসে কোনো নির্ধারিত উৎসব নেই।" else "এই বছরে কোনো নির্ধারিত উৎসব পাওয়া যায়নি।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}
