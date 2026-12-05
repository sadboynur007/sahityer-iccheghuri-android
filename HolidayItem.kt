package com.example.data.model

/**
 * Data model representing an upcoming holiday, observance, or cultural festival.
 */
data class HolidayItem(
    val title: String,
    val dateString: String, // e.g. "২ অক্টোবর ২০২৬"
    val region: String,     // "ভারত", "পশ্চিমবঙ্গ", "বাংলাদেশ", "সব"
    val daysRemaining: Long,
    val isGovernmentHoliday: Boolean = false,
    val description: String = "",
    val category: String = "উৎসব" // "সরকারি ছুটি", "ধর্মীয় উৎসব", "জাতীয় দিবস", "সাংস্কৃতিক উৎসব", "পঞ্জিকা ও তিথি"
)
