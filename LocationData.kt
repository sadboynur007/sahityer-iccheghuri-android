package com.example.data.model

/**
 * Structured geographic location hierarchy for the Live Calendar and Location Selector.
 */
object LocationData {
    const val COUNTRY_INDIA = "ভারত"
    const val COUNTRY_BANGLADESH = "বাংলাদেশ"

    val COUNTRIES = listOf(COUNTRY_INDIA, COUNTRY_BANGLADESH)

    val LOCATIONS: Map<String, Map<String, List<String>>> = mapOf(
        COUNTRY_INDIA to mapOf(
            "পশ্চিমবঙ্গ" to listOf(
                "নদীয়া",
                "কলকাতা",
                "মুর্শিদাবাদ",
                "উত্তর ২৪ পরগনা",
                "দক্ষিণ ২৪ পরগনা",
                "দার্জিলিং",
                "অন্যান্য"
            )
        ),
        COUNTRY_BANGLADESH to mapOf(
            "বিভাগ" to listOf(
                "ঢাকা",
                "চট্টগ্রাম",
                "রাজশাহী",
                "খুলনা",
                "বরিশাল",
                "সিলেট",
                "রংপুর",
                "ময়মনসিংহ"
            )
        )
    )

    fun getTimeZoneId(country: String): String {
        return when (country) {
            COUNTRY_INDIA -> "Asia/Kolkata"
            COUNTRY_BANGLADESH -> "Asia/Dhaka"
            else -> "Asia/Kolkata"
        }
    }
}
