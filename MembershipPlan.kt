package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.net.URI
import java.util.Calendar
import java.util.TimeZone

data class ParsedMembershipConfig(
    val systemEnabled: Boolean,
    val plans: List<MembershipPlan>,
    val isFromFallback: Boolean = false
)

@Entity(tableName = "membership_plans")
data class MembershipPlan(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val durationMonths: Int = 1,
    val durationDays: Int = 30,
    val description: String = "",
    val isActive: Boolean = true,
    val isAvailable: Boolean = true,
    val displayOrder: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isFree: Boolean
        get() = price <= 0.0

    val title: String
        get() = name

    val order: Int
        get() = displayOrder

    val enabled: Boolean
        get() = isActive && isAvailable

    fun toPlanMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to name,
        "name" to name,
        "durationMonths" to durationMonths,
        "durationDays" to durationDays,
        "price" to (if (price % 1.0 == 0.0) price.toInt() else price),
        "isActive" to (isActive && isAvailable),
        "isAvailable" to (isActive && isAvailable),
        "enabled" to (isActive && isAvailable),
        "order" to displayOrder,
        "displayOrder" to displayOrder,
        "description" to description,
        "updatedAt" to updatedAt
    )

    companion object {
        // Official 5 Plan IDs (Version 1.0.14 / VersionCode 16)
        const val ID_FREE_1_MONTH = "free_1_month"
        const val ID_PAID_1_MONTH = "paid_1_month"
        const val ID_PAID_3_MONTHS = "paid_3_months"
        const val ID_PAID_6_MONTHS = "paid_6_months"
        const val ID_PAID_12_MONTHS = "paid_12_months"

        // Backward-compatible constants
        const val PLAN_FREE = ID_FREE_1_MONTH
        const val PLAN_1_MONTH = ID_PAID_1_MONTH
        const val PLAN_2_MONTHS = "2_months"
        const val PLAN_3_MONTHS = ID_PAID_3_MONTHS
        const val PLAN_6_MONTHS = ID_PAID_6_MONTHS
        const val PLAN_12_MONTHS = ID_PAID_12_MONTHS
        const val PLAN_1_YEAR = ID_PAID_12_MONTHS
        const val PLAN_LIFETIME = "plan_lifetime"

        const val LEGACY_PLAN_1_MONTH = "plan_1_month"
        const val LEGACY_PLAN_2_MONTHS = "plan_2_months"
        const val LEGACY_PLAN_1_YEAR = "plan_1_year"

        fun getDefaultPlans(): List<MembershipPlan> {
            return listOf(
                MembershipPlan(
                    id = ID_FREE_1_MONTH,
                    name = "১ মাসের ফ্রি ট্রায়াল",
                    price = 0.0,
                    durationMonths = 1,
                    durationDays = 30,
                    description = "১ মাসের জন্য বিনামূল্যে সাহিত্য জমা ও লেখক সদস্যপদ সুবিধা।",
                    isActive = true,
                    isAvailable = true,
                    displayOrder = 1
                ),
                MembershipPlan(
                    id = ID_PAID_1_MONTH,
                    name = "১ মাসের প্ল্যান",
                    price = 99.0,
                    durationMonths = 1,
                    durationDays = 30,
                    description = "১ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।",
                    isActive = true,
                    isAvailable = true,
                    displayOrder = 2
                ),
                MembershipPlan(
                    id = ID_PAID_3_MONTHS,
                    name = "৩ মাসের প্ল্যান",
                    price = 199.0,
                    durationMonths = 3,
                    durationDays = 90,
                    description = "৩ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।",
                    isActive = true,
                    isAvailable = true,
                    displayOrder = 3
                ),
                MembershipPlan(
                    id = ID_PAID_6_MONTHS,
                    name = "৬ মাসের প্ল্যান",
                    price = 299.0,
                    durationMonths = 6,
                    durationDays = 180,
                    description = "৬ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও বিশেষ লেখক সুবিধা।",
                    isActive = true,
                    isAvailable = true,
                    displayOrder = 4
                ),
                MembershipPlan(
                    id = ID_PAID_12_MONTHS,
                    name = "১ বছরের প্ল্যান",
                    price = 499.0,
                    durationMonths = 12,
                    durationDays = 365,
                    description = "পূর্ণ ১ বছরের জন্য আনলিমিটেড সাহিত্য প্রকাশ ও প্রিমিয়াম লেখক সদস্যপদ।",
                    isActive = true,
                    isAvailable = true,
                    displayOrder = 5
                )
            )
        }

        private fun parseSinglePlanMap(
            rawId: String,
            map: Map<*, *>,
            fallback: MembershipPlan?
        ): MembershipPlan? {
            val id = ((map["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() })
                ?: rawId.trim().takeIf { it.isNotEmpty() }
                ?: fallback?.id
                ?: return null

            val title = ((map["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() })
                ?: ((map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() })
                ?: fallback?.name
                ?: return null

            val rawDuration = (map["durationMonths"] as? Number)?.toInt()
            val durationMonths = if (rawDuration != null && rawDuration > 0) {
                rawDuration
            } else {
                fallback?.durationMonths ?: 1
            }

            val rawPrice = (map["price"] as? Number)?.toDouble()
            val price = if (rawPrice != null && rawPrice >= 0.0 && !rawPrice.isNaN() && !rawPrice.isInfinite()) {
                rawPrice
            } else {
                fallback?.price ?: 0.0
            }

            val isActive = when {
                map["isActive"] is Boolean -> map["isActive"] as Boolean
                map["enabled"] is Boolean -> map["enabled"] as Boolean
                else -> fallback?.isActive ?: true
            }

            val isAvailable = when {
                map["isAvailable"] is Boolean -> map["isAvailable"] as Boolean
                map["isActive"] is Boolean -> map["isActive"] as Boolean
                map["enabled"] is Boolean -> map["enabled"] as Boolean
                else -> fallback?.isAvailable ?: true
            }

            val rawOrder = ((map["order"] as? Number) ?: (map["displayOrder"] as? Number))?.toInt()
            val order = if (rawOrder != null && rawOrder > 0) {
                rawOrder
            } else {
                fallback?.displayOrder ?: 1
            }

            val description = ((map["description"] as? String)?.trim()?.takeIf { it.isNotEmpty() })
                ?: fallback?.description
                ?: "$title সদস্যপদ সুবিধা।"

            return MembershipPlan(
                id = id,
                name = title,
                price = price,
                durationMonths = durationMonths,
                durationDays = if (durationMonths == 12) 365 else durationMonths * 30,
                description = description,
                isActive = isActive && isAvailable,
                isAvailable = isActive && isAvailable,
                displayOrder = order,
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }

        /**
         * Parses Firestore document `settings/membership_plans`.
         * Supports the canonical Map structure (`membership_plans_system_enabled` + `plans: Map<String, Map>`)
         * as well as list-based structures, with safe fallback to the 5 default plans if missing or corrupted.
         */
        fun parseSettingsDocument(data: Map<String, Any?>?): ParsedMembershipConfig {
            val defaults = getDefaultPlans()
            val defaultsById = defaults.associateBy { it.id }

            if (data == null || data.isEmpty()) {
                return ParsedMembershipConfig(
                    systemEnabled = true,
                    plans = defaults,
                    isFromFallback = true
                )
            }

            val systemEnabled = when {
                data["membership_plans_system_enabled"] is Boolean -> data["membership_plans_system_enabled"] as Boolean
                data["enabled"] is Boolean -> data["enabled"] as Boolean
                else -> true
            }

            val rawPlans = data["plans"]
            val parsedMap = linkedMapOf<String, MembershipPlan>()

            when (rawPlans) {
                is Map<*, *> -> {
                    // First parse all default plan keys in order, merging with Firestore values
                    for (defPlan in defaults) {
                        val entry = rawPlans[defPlan.id] as? Map<*, *>
                        if (entry != null) {
                            val parsed = parseSinglePlanMap(defPlan.id, entry, defPlan) ?: defPlan
                            parsedMap[parsed.id] = parsed
                        } else {
                            parsedMap[defPlan.id] = defPlan
                        }
                    }
                    // Also include any custom plans added by admin in the map
                    for ((k, v) in rawPlans) {
                        val keyStr = k?.toString()?.trim().orEmpty()
                        val entryMap = v as? Map<*, *> ?: continue
                        if (keyStr.isNotEmpty() && !parsedMap.containsKey(keyStr)) {
                            val parsed = parseSinglePlanMap(keyStr, entryMap, defaultsById[keyStr])
                            if (parsed != null) {
                                parsedMap[parsed.id] = parsed
                            }
                        }
                    }
                }
                is List<*> -> {
                    for (item in rawPlans) {
                        val entryMap = item as? Map<*, *> ?: continue
                        val idStr = (entryMap["id"] as? String)?.trim().orEmpty()
                        val parsed = parseSinglePlanMap(idStr, entryMap, defaultsById[idStr])
                        if (parsed != null) {
                            parsedMap[parsed.id] = parsed
                        }
                    }
                    if (parsedMap.isEmpty()) {
                        defaults.forEach { parsedMap[it.id] = it }
                    }
                }
                else -> {
                    defaults.forEach { parsedMap[it.id] = it }
                }
            }

            val sortedPlans = parsedMap.values.sortedBy { it.displayOrder }
            return ParsedMembershipConfig(
                systemEnabled = systemEnabled,
                plans = sortedPlans,
                isFromFallback = false
            )
        }

        fun toSettingsDocumentMap(
            plans: List<MembershipPlan>,
            systemEnabled: Boolean = true
        ): Map<String, Any> {
            val sourcePlans = if (plans.isEmpty()) getDefaultPlans() else plans
            val plansMap = linkedMapOf<String, Map<String, Any>>()
            sourcePlans.sortedBy { it.displayOrder }.forEach { plan ->
                plansMap[plan.id] = mapOf(
                    "id" to plan.id,
                    "title" to plan.name,
                    "durationMonths" to plan.durationMonths,
                    "price" to (if (plan.price % 1.0 == 0.0) plan.price.toInt() else plan.price),
                    "isActive" to (plan.isActive && plan.isAvailable),
                    "order" to plan.displayOrder,
                    "description" to plan.description
                )
            }
            return mapOf(
                "membership_plans_system_enabled" to systemEnabled,
                "plans" to plansMap,
                "updatedAt" to System.currentTimeMillis()
            )
        }

        fun toSettingsMap(
            plans: List<MembershipPlan>,
            systemEnabled: Boolean = true
        ): Map<String, Any> = toSettingsDocumentMap(plans, systemEnabled)

        /**
         * Calculates membership expiry timestamp using true calendar-month arithmetic
         * (1, 3, 6, 12 calendar months).
         */
        fun calculateCalendarMonthsExpiry(startMillis: Long, durationMonths: Int): Long {
            val validMonths = if (durationMonths > 0) durationMonths else 1
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = startMillis
            cal.add(Calendar.MONTH, validMonths)
            return cal.timeInMillis
        }

        fun calculateCalendarMonthExpiry(startMillis: Long, durationMonths: Int): Long =
            calculateCalendarMonthsExpiry(startMillis, durationMonths)

        /**
         * Validates UTR / Transaction ID: 10 to 22 alphanumeric characters (`[A-Za-z0-9_-]`).
         */
        fun isValidUtr(rawUtr: String?): Boolean {
            if (rawUtr == null) return false
            val trimmed = rawUtr.trim()
            if (trimmed.length !in 10..22) return false
            return Regex("^[A-Za-z0-9_-]{10,22}$").matches(trimmed)
        }

        fun validateUtr(rawUtr: String): String? {
            val trimmed = rawUtr.trim()
            if (trimmed.isEmpty()) {
                return "Transaction ID / UTR নম্বর প্রদান বাধ্যতামূলক।"
            }
            if (!isValidUtr(trimmed)) {
                return "Transaction ID / UTR নম্বর ১০ থেকে ২২ অক্ষরের (ইংরেজি অক্ষর বা সংখ্যা) হতে হবে।"
            }
            return null
        }

        /**
         * Validates optional payment screenshot / Google Drive link:
         * - Empty/blank is allowed
         * - Must use https:// scheme with a valid host and no spaces
         */
        fun isValidOptionalHttpsUrl(rawUrl: String?): Boolean {
            if (rawUrl == null) return true
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return true
            if (trimmed.contains(" ") || trimmed.length > 500) return false
            return try {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase()
                val host = uri.host
                scheme == "https" && !host.isNullOrBlank() && host.contains(".")
            } catch (e: Exception) {
                false
            }
        }

        fun validateScreenshotUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return null
            if (!isValidOptionalHttpsUrl(trimmed)) {
                return "স্ক্রিনশট লিংক দিলে তা অবশ্যই বৈধ https:// লিংক হতে হবে।"
            }
            return null
        }
    }
}
