package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Deterministic Bengali Amount-to-Words & Indian Numbering Currency Utility.
 *
 * Uses `java.math.BigDecimal` and exact integer paisa (`Long`) arithmetic exclusively —
 * never floating point — ensuring 100% parity between numeric Grand Total and words.
 */
object BengaliAmountInWords {

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val WORDS_0_TO_99 = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চোদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "উনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "উনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "উনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বাহান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "উনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "উনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "উনআশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "উননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

    fun toBengaliDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toBengaliDigits(value: Long): String = toBengaliDigits(value.toString())

    fun bigDecimalToPaisa(amount: BigDecimal): Long {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        return scaled.movePointRight(2).longValueExact()
    }

    fun paisaToBigDecimal(paisa: Long): BigDecimal {
        return BigDecimal.valueOf(paisa, 2)
    }

    fun parseRupeesToPaisaOrNull(raw: String): Long? {
        val clean = raw.trim()
            .replace(",", "")
            .replace("₹", "")
            .replace("৳", "")
            .replace("INR", "", ignoreCase = true)
            .trim()
            .map { ch ->
                val idx = BENGALI_DIGITS.indexOf(ch)
                if (idx >= 0) ('0' + idx) else ch
            }
            .joinToString("")
        if (clean.isEmpty()) return 0L
        return try {
            val bd = BigDecimal(clean)
            if (bd < BigDecimal.ZERO) return null
            bigDecimalToPaisa(bd)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Formats paisa (`Long`) into Indian comma-grouped INR string, e.g. `₹1,250.00` or `₹1,00,000.50`.
     */
    fun formatInrFromPaisa(paisa: Long, useBengaliDigits: Boolean = false, includeSymbol: Boolean = true): String {
        val negative = paisa < 0L
        val absPaisa = kotlin.math.abs(paisa)
        val rupees = absPaisa / 100L
        val remPaisa = absPaisa % 100L
        val groupedRupees = formatIndianGrouping(rupees)
        val raw = if (remPaisa == 0L && absPaisa >= 0L) {
            "$groupedRupees.00"
        } else {
            val pStr = remPaisa.toString().padStart(2, '0')
            "$groupedRupees.$pStr"
        }
        val prefixed = buildString {
            if (negative) append("-")
            if (includeSymbol) append("₹")
            append(raw)
        }
        return if (useBengaliDigits) toBengaliDigits(prefixed) else prefixed
    }

    /**
     * Compact display (`₹350` when whole rupees, `₹350.50` when paisa > 0).
     */
    fun formatCompactInrFromPaisa(paisa: Long, useBengaliDigits: Boolean = false): String {
        val negative = paisa < 0L
        val absPaisa = kotlin.math.abs(paisa)
        val rupees = absPaisa / 100L
        val remPaisa = absPaisa % 100L
        val groupedRupees = formatIndianGrouping(rupees)
        val raw = if (remPaisa == 0L) {
            "₹$groupedRupees"
        } else {
            "₹$groupedRupees.${remPaisa.toString().padStart(2, '0')}"
        }
        val finalStr = if (negative) "-$raw" else raw
        return if (useBengaliDigits) toBengaliDigits(finalStr) else finalStr
    }

    private fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count % 2 == 0 && i != 0) {
                sb.append(',')
            }
        }
        return sb.reverse().toString() + "," + last3
    }

    fun formatQuantityDisplay(qty: BigDecimal, useBengaliDigits: Boolean = false): String {
        val normalized = qty.stripTrailingZeros()
        val str = if (normalized.scale() <= 0) {
            DecimalFormat("0", DecimalFormatSymbols(Locale.US)).format(normalized)
        } else {
            normalized.toPlainString()
        }
        return if (useBengaliDigits) toBengaliDigits(str) else str
    }

    fun convertFromPaisa(totalPaisa: Long): String {
        if (totalPaisa <= 0L) {
            return "শূন্য টাকা মাত্র।"
        }
        val rupees = totalPaisa / 100L
        val paisa = (totalPaisa % 100L).toInt()

        val rupeeWords = if (rupees > 0L) convertWholeNumberToWords(rupees) else ""
        val paisaWords = if (paisa > 0) WORDS_0_TO_99[paisa] else ""

        return when {
            rupees > 0L && paisa > 0 -> "$rupeeWords টাকা এবং $paisaWords পয়সা মাত্র।"
            rupees > 0L -> "$rupeeWords টাকা মাত্র।"
            else -> "$paisaWords পয়সা মাত্র।"
        }
    }

    fun convertFromBigDecimal(amount: BigDecimal): String {
        val clamped = if (amount < BigDecimal.ZERO) BigDecimal.ZERO else amount
        return convertFromPaisa(bigDecimalToPaisa(clamped))
    }

    /**
     * Converts a non-negative integer using Indian numbering scale (শত, হাজার, লক্ষ, কোটি).
     */
    fun convertWholeNumberToWords(number: Long): String {
        if (number <= 0L) return "শূন্য"

        val parts = mutableListOf<String>()

        val crorePart = number / 10_000_000L
        val afterCrore = number % 10_000_000L
        if (crorePart > 0L) {
            // Recursive support for multi-crore values (e.g. ১২৫ কোটি = একশো পঁচিশ কোটি)
            val croreWord = if (crorePart >= 100L) {
                convertWholeNumberToWords(crorePart)
            } else {
                WORDS_0_TO_99[crorePart.toInt()]
            }
            parts.add("$croreWord কোটি")
        }

        val lakhPart = (afterCrore / 100_000L).toInt()
        val afterLakh = afterCrore % 100_000L
        if (lakhPart > 0) {
            parts.add("${WORDS_0_TO_99[lakhPart]} লক্ষ")
        }

        val thousandPart = (afterLakh / 1_000L).toInt()
        val afterThousand = (afterLakh % 1_000L).toInt()
        if (thousandPart > 0) {
            parts.add("${WORDS_0_TO_99[thousandPart]} হাজার")
        }

        val belowThousandWords = convertBelowThousand(afterThousand)
        if (belowThousandWords.isNotEmpty()) {
            parts.add(belowThousandWords)
        }

        return parts.joinToString(" ").trim()
    }

    private fun convertBelowThousand(n: Int): String {
        if (n <= 0) return ""
        val hundreds = n / 100
        val remainder = n % 100
        val parts = mutableListOf<String>()
        if (hundreds > 0) {
            parts.add("${WORDS_0_TO_99[hundreds]}শো")
        }
        if (remainder > 0) {
            parts.add(WORDS_0_TO_99[remainder])
        }
        return parts.joinToString(" ")
    }
}
