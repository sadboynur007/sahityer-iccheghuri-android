package com.example.service

import com.example.data.model.LocationData
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class BengaliDateInfo(
    val year: Int,
    val yearBengali: String,
    val monthName: String,
    val day: Int,
    val dayBengali: String,
    val season: String,
    val fullDisplay: String,
    val yearDisplay: String
)

object BengaliCalendarService {

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    val BENGALI_MONTHS = listOf(
        "বৈশাখ",
        "জ্যৈষ্ঠ",
        "আষাঢ়",
        "শ্রাবণ",
        "ভাদ্র",
        "আশ্বিন",
        "কার্তিক",
        "অগ্রহায়ণ",
        "পৌষ",
        "মাঘ",
        "ফাল্গুন",
        "চৈত্র"
    )

    val BENGALI_SEASONS = listOf(
        "গ্রীষ্মকাল", // বৈশাখ - জ্যৈষ্ঠ
        "বর্ষাকাল",  // আষাঢ় - শ্রাবণ
        "শরৎকাল",   // ভাদ্র - আশ্বিন
        "হেমন্তকাল", // কার্তিক - অগ্রহায়ণ
        "শীতকাল",    // পৌষ - মাঘ
        "বসন্তকাল"   // ফাল্গুন - চৈত্র
    )

    private val GREGORIAN_MONTHS_BN = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val DAYS_OF_WEEK_BN = listOf(
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    )

    fun toBengaliNumerals(number: Int): String {
        return toBengaliNumerals(number.toString())
    }

    fun toBengaliNumerals(str: String): String {
        val sb = StringBuilder()
        for (ch in str) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Formats Gregorian date in Bengali (e.g. "সোমবার, ২১ সেপ্টেম্বর ২০২৬").
     */
    fun getFormattedGregorianDate(cal: Calendar, targetTimeZoneId: String? = null): String {
        val localCal = if (targetTimeZoneId != null && cal.timeZone.id != targetTimeZoneId) {
            Calendar.getInstance(TimeZone.getTimeZone(targetTimeZoneId)).apply { timeInMillis = cal.timeInMillis }
        } else {
            cal
        }
        val dayOfWeekIdx = localCal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sunday
        val dayOfWeekBn = if (dayOfWeekIdx in DAYS_OF_WEEK_BN.indices) DAYS_OF_WEEK_BN[dayOfWeekIdx] else ""
        val dayOfMonth = localCal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = localCal.get(Calendar.MONTH)
        val monthBn = if (monthIdx in GREGORIAN_MONTHS_BN.indices) GREGORIAN_MONTHS_BN[monthIdx] else ""
        val year = localCal.get(Calendar.YEAR)

        return "$dayOfWeekBn, ${toBengaliNumerals(dayOfMonth)} $monthBn ${toBengaliNumerals(year)}"
    }

    /**
     * Formats live time strictly in 12-hour format with Bengali numerals and AM/PM (e.g. "১০:১৫:৩২ AM" / "০১:৩২:১৫ PM").
     */
    fun getFormattedTime(cal: Calendar, includeAmPm: Boolean = true, includeSeconds: Boolean = true): String {
        val h = cal.get(Calendar.HOUR)
        val hour12 = if (h == 0) 12 else h
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

        val timeString = if (includeSeconds) {
            String.format("%02d:%02d:%02d", hour12, minute, second)
        } else {
            String.format("%02d:%02d", hour12, minute)
        }
        val bnTime = toBengaliNumerals(timeString)
        return if (includeAmPm) {
            "$bnTime $amPm"
        } else {
            bnTime
        }
    }

    // --- Astronomical Solar Transit Engine (West Bengal Solar Nirayana Calendar) ---

    private fun getJulianDay(year: Int, month: Int, day: Int, hour: Double = 0.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        return (365.25 * (y + 4716)).toInt() + (30.6001 * (m + 1)).toInt() + day + (hour / 24.0) + b - 1524.5
    }

    private fun getSunSiderealLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = 357.52911 + 35999.05029 * t - 0.0001537 * t * t
        val mRad = Math.toRadians(m % 360.0)
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * Math.sin(mRad) +
                (0.019993 - 0.000101 * t) * Math.sin(2.0 * mRad) +
                0.000289 * Math.sin(3.0 * mRad)
        val trueLong = (l0 + c) % 360.0
        // Lahiri / Chitra-paksha Ayanamsa (23.8530556 deg at J2000.0 with 50.29 arcsec/yr precession)
        val ayanamsa = 23.8530556 + 50.290966 * (jd - 2451545.0) / 365.25 / 3600.0
        val sidereal = (trueLong - ayanamsa) % 360.0
        return if (sidereal < 0.0) sidereal + 360.0 else sidereal
    }

    private data class YearMonthKey(val gYear: Int, val bMonthIdx: Int)
    private val wbMonthStartCache = ConcurrentHashMap<YearMonthKey, Triple<Int, Int, Int>>()

    /**
     * Computes the Gregorian date on which Bengali month [bMonthIdx] (0=Boishakh .. 11=Choitro)
     * begins in West Bengal for Gregorian reference year [gYear].
     *
     * Rule (West Bengal Traditional Solar / Wall Calendar / Surya & Bisuddha Siddhanta):
     * The Sun's transit (Sankranti) into each Nirayana rashi (0 deg = Mesha/Boishakh,
     * 30 deg = Vrishabha/Joishtho, ..., 330 deg = Meena/Choitro) is determined in Indian Standard Time (IST).
     * If the transit occurs after local sunrise (~06:00 IST), that day is Sankranti (the last day of month)
     * and the 1st of the new Bengali month begins on the NEXT civil day.
     * If transit occurs between midnight and sunrise (< 06:00 IST), the 1st of the new Bengali month begins on THAT civil day.
     */
    fun getWestBengalMonthStart(gYear: Int, bMonthIdx: Int): Triple<Int, Int, Int> {
        val key = YearMonthKey(gYear, bMonthIdx)
        wbMonthStartCache[key]?.let { return it }

        val targetDeg = bMonthIdx * 30.0
        val approxMonths = intArrayOf(4, 5, 6, 7, 8, 9, 10, 11, 12, 1, 2, 3)
        val approxDays = intArrayOf(14, 15, 15, 16, 17, 17, 17, 16, 16, 14, 13, 14)

        val y = if (bMonthIdx <= 8) gYear else gYear + 1
        val m = approxMonths[bMonthIdx]
        val d = approxDays[bMonthIdx]

        var low = getJulianDay(y, m, d - 3)
        var high = getJulianDay(y, m, d + 3)

        for (i in 0 until 42) {
            val mid = (low + high) / 2.0
            val deg = getSunSiderealLongitude(mid)
            val diff = (deg - targetDeg + 180.0) % 360.0 - 180.0
            if (diff < 0.0) {
                low = mid
            } else {
                high = mid
            }
        }

        // mid is UTC Julian Date of the solar ingress (Sankranti).
        // Convert to Indian Standard Time (IST = UTC + 5:30)
        val istJd = (low + high) / 2.0 + (5.5 / 24.0)

        // Convert Julian Day to Gregorian Date & Time in IST
        val z = (istJd + 0.5).toInt()
        val f = (istJd + 0.5) - z
        val a = if (z < 2299161) {
            z
        } else {
            val alpha = ((z - 1867216.25) / 36524.25).toInt()
            z + 1 + alpha - (alpha / 4)
        }
        val b = a + 1524
        val c = ((b - 122.1) / 365.25).toInt()
        val dDay = (365.25 * c).toInt()
        val e = ((b - dDay) / 30.6001).toInt()
        val day = b - dDay - (30.6001 * e).toInt()
        val month = if (e < 14) e - 1 else e - 13
        val year = if (month > 2) c - 4716 else c - 4715
        val istHour = f * 24.0

        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (istHour >= 6.0) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val result = Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        wbMonthStartCache[key] = result
        return result
    }

    private fun compareDates(y1: Int, m1: Int, d1: Int, y2: Int, m2: Int, d2: Int): Int {
        if (y1 != y2) return y1.compareTo(y2)
        if (m1 != m2) return m1.compareTo(m2)
        return d1.compareTo(d2)
    }

    private fun daysBetween(y1: Int, m1: Int, d1: Int, y2: Int, m2: Int, d2: Int, tz: TimeZone): Long {
        val c1 = Calendar.getInstance(tz).apply {
            set(y1, m1 - 1, d1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val c2 = Calendar.getInstance(tz).apply {
            set(y2, m2 - 1, d2, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (c2.timeInMillis - c1.timeInMillis) / (1000L * 60 * 60 * 24)
    }

    /**
     * Accurately converts a Gregorian date to Bengali calendar date (বঙ্গাব্দ, মাস, দিন, ঋতু).
     *
     * West Bengal Standard:
     * Authoritative Nirayana Solar Calendar (Surya & Bisuddha Siddhanta / West Bengal Wall Calendar convention).
     * Automatically determined via solar transit calculation without fragile hardcoded day subtraction.
     *
     * Bangladesh Standard:
     * Bangla Academy Civil Calendar standard (April 14 = 1 Boishakh, first 6 months 31 days).
     */
    fun getBengaliDate(cal: Calendar, country: String = LocationData.COUNTRY_INDIA): BengaliDateInfo {
        val targetTzId = LocationData.getTimeZoneId(country)
        val targetTz = TimeZone.getTimeZone(targetTzId)
        val localCal = if (cal.timeZone.id == targetTz.id) {
            cal
        } else {
            Calendar.getInstance(targetTz).apply { timeInMillis = cal.timeInMillis }
        }

        val gYear = localCal.get(Calendar.YEAR)
        val gMonth = localCal.get(Calendar.MONTH) + 1 // 1..12
        val gDay = localCal.get(Calendar.DAY_OF_MONTH)

        val bYear: Int
        val bMonthIdx: Int
        val bDay: Int

        if (country == LocationData.COUNTRY_BANGLADESH) {
            // Bangladesh Bangla Academy Rules:
            // 14 April = 1 Boishakh.
            // Months 0..5 (Boishakh to Ashwin) = 31 days each.
            // Months 6..10 (Kartik to Falgun) = 30 days each (Falgun has 31 in leap year).
            // Month 11 (Choitro) = 30 days.
            val isBeforeBoishakh = (gMonth < 4) || (gMonth == 4 && gDay < 14)
            val refYear = if (isBeforeBoishakh) gYear - 1 else gYear
            bYear = refYear - 593

            val nextFebYear = refYear + 1
            val isLeapYear = (nextFebYear % 4 == 0 && nextFebYear % 100 != 0) || (nextFebYear % 400 == 0)

            val monthLengths = intArrayOf(
                31, 31, 31, 31, 31, 31, // Boishakh to Ashwin
                30, 30, 30, 30,         // Kartik to Magh
                if (isLeapYear) 31 else 30, // Falgun
                30                      // Choitro
            )

            var daysRemaining = daysBetween(refYear, 4, 14, gYear, gMonth, gDay, targetTz).toInt()
            var mIdx = 0
            while (mIdx < 11 && daysRemaining >= monthLengths[mIdx]) {
                daysRemaining -= monthLengths[mIdx]
                mIdx++
            }
            bMonthIdx = mIdx
            bDay = daysRemaining + 1
        } else {
            // West Bengal Standard / Traditional Civil Calendar (Solar Nirayana Transit):
            val boishakhStart = getWestBengalMonthStart(gYear, 0)
            val isBeforeBoishakh = compareDates(gYear, gMonth, gDay, boishakhStart.first, boishakhStart.second, boishakhStart.third) < 0
            val refYear = if (isBeforeBoishakh) gYear - 1 else gYear
            bYear = refYear - 593

            val monthStarts = Array(13) { idx ->
                if (idx < 12) {
                    getWestBengalMonthStart(refYear, idx)
                } else {
                    getWestBengalMonthStart(refYear + 1, 0)
                }
            }

            var chosenMonth = 11
            var calculatedDay = 1
            for (idx in 0 until 12) {
                val start = monthStarts[idx]
                val nextStart = monthStarts[idx + 1]
                val cmpStart = compareDates(gYear, gMonth, gDay, start.first, start.second, start.third)
                val cmpNext = compareDates(gYear, gMonth, gDay, nextStart.first, nextStart.second, nextStart.third)
                if (cmpStart >= 0 && cmpNext < 0) {
                    chosenMonth = idx
                    calculatedDay = daysBetween(start.first, start.second, start.third, gYear, gMonth, gDay, targetTz).toInt() + 1
                    break
                }
            }

            bMonthIdx = chosenMonth
            bDay = calculatedDay
        }

        val bMonthName = BENGALI_MONTHS[bMonthIdx.coerceIn(0, 11)]
        val seasonIdx = (bMonthIdx / 2).coerceIn(0, 5)
        val bSeason = BENGALI_SEASONS[seasonIdx]

        val dayBn = toBengaliNumerals(bDay)
        val yearBn = toBengaliNumerals(bYear)

        return BengaliDateInfo(
            year = bYear,
            yearBengali = yearBn,
            monthName = bMonthName,
            day = bDay,
            dayBengali = dayBn,
            season = bSeason,
            fullDisplay = "$dayBn $bMonthName • $bSeason",
            yearDisplay = "বঙ্গাব্দ $yearBn"
        )
    }
}

