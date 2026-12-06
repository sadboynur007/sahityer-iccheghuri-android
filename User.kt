package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String,
    val email: String,
    val name: String,
    val penName: String = "",
    val role: String = ROLE_USER, // "user", "writer", "admin"
    val phone: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val profileImageBase64: String = "",
    val location: String = "",
    val address: String = "",
    val district: String = "",
    val state: String = "",
    val country: String = "বাংলাদেশ",
    val writerBio: String = "",
    val aboutMe: String = "",
    val isSuperAdmin: Boolean = false,
    val isDisabled: Boolean = false,
    val isVerifiedMember: Boolean = false,
    val subscriptionValidUntil: Long = 0L,
    val hasPaidRegistration: Boolean = false,
    val lastVoluntaryPaymentDate: Long? = null,
    val activePlanId: String = "",
    val activePlanName: String = "",
    val membershipStartAt: Long = 0L,
    val membershipExpiresAt: Long = 0L,
    val activePaymentId: String = "",
    val membershipStatus: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isAdminUser(): Boolean {
        val cleanRole = role.trim().lowercase()
        val cleanEmail = email.trim().lowercase()
        return isSuperAdmin ||
                cleanRole == ROLE_ADMIN ||
                cleanRole == ROLE_SUPER_ADMIN ||
                cleanRole == ROLE_CMS_MANAGER ||
                cleanEmail == PRIMARY_SUPER_ADMIN_EMAIL
    }

    fun isLifetimeAccess(): Boolean {
        if (isAdminUser()) return true
        if (hasPaidRegistration) return true
        val cleanStatus = membershipStatus.trim().lowercase()
        val cleanPlanId = activePlanId.trim().lowercase()
        if (cleanStatus == "pending" || cleanStatus == "rejected") return false
        return cleanStatus == "lifetime" ||
                cleanStatus == "admin_lifetime" ||
                cleanPlanId == "lifetime" ||
                cleanPlanId == "admin_lifetime" ||
                cleanPlanId == MembershipPlan.PLAN_LIFETIME
    }

    fun effectiveExpiryMillis(): Long {
        if (isLifetimeAccess()) return 0L
        val cleanStatus = membershipStatus.trim().lowercase()
        if (!isVerifiedMember && (cleanStatus == "pending" || cleanStatus == "rejected")) {
            return 0L
        }
        val validExp = if (membershipExpiresAt in 1 until Long.MAX_VALUE) membershipExpiresAt else 0L
        val validSub = if (isVerifiedMember && subscriptionValidUntil in 1 until Long.MAX_VALUE) subscriptionValidUntil else 0L
        return maxOf(validExp, validSub)
    }

    fun isMembershipActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isLifetimeAccess()) return true
        val expiry = effectiveExpiryMillis()
        return expiry > nowMillis
    }

    fun isMembershipExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isLifetimeAccess()) return false
        val expiry = effectiveExpiryMillis()
        if (expiry > 0L) {
            return nowMillis >= expiry
        }
        return membershipStatus.trim().equals("expired", ignoreCase = true)
    }

    fun calculateCountdownState(nowMillis: Long = System.currentTimeMillis()): MembershipCountdownState {
        if (isLifetimeAccess()) {
            return MembershipCountdownState(
                isLifetime = true,
                isActive = true,
                isExpired = false,
                hasExpiryData = false,
                expiryMillis = 0L,
                startMillis = membershipStartAt,
                remainingMillis = Long.MAX_VALUE,
                remainingDays = 0L,
                remainingHours = 0L,
                remainingMinutes = 0L,
                remainingSeconds = 0L,
                statusTitle = "আজীবন সদস্য",
                formattedCountdownText = "আজীবন সদস্য",
                shortDayHourText = "আজীবন সদস্য"
            )
        }

        val expiry = effectiveExpiryMillis()
        if (expiry > nowMillis) {
            val diffMillis = expiry - nowMillis
            val totalSeconds = diffMillis / 1000L
            val totalMinutes = totalSeconds / 60L
            val days = totalMinutes / (24L * 60L)
            val hours = (totalMinutes % (24L * 60L)) / 60L
            val minutes = totalMinutes % 60L
            val seconds = totalSeconds % 60L

            val shortText = when {
                days > 0L && hours > 0L -> "${toBengaliDigits(days)} দিন ${toBengaliDigits(hours)} ঘণ্টা বাকি"
                days > 0L -> "${toBengaliDigits(days)} দিন বাকি"
                hours > 0L && minutes > 0L -> "${toBengaliDigits(hours)} ঘণ্টা ${toBengaliDigits(minutes)} মিনিট বাকি"
                hours > 0L -> "${toBengaliDigits(hours)} ঘণ্টা বাকি"
                minutes > 0L -> "${toBengaliDigits(minutes)} মিনিট বাকি"
                else -> "১ মিনিটের কম বাকি"
            }

            val fullText = when {
                days > 0L && minutes > 0L -> "${toBengaliDigits(days)} দিন ${toBengaliDigits(hours)} ঘণ্টা ${toBengaliDigits(minutes)} মিনিট বাকি"
                days > 0L && hours > 0L -> "${toBengaliDigits(days)} দিন ${toBengaliDigits(hours)} ঘণ্টা বাকি"
                days > 0L -> "${toBengaliDigits(days)} দিন বাকি"
                hours > 0L && minutes > 0L -> "${toBengaliDigits(hours)} ঘণ্টা ${toBengaliDigits(minutes)} মিনিট বাকি"
                hours > 0L -> "${toBengaliDigits(hours)} ঘণ্টা বাকি"
                minutes > 0L -> "${toBengaliDigits(minutes)} মিনিট বাকি"
                else -> "১ মিনিটের কম বাকি"
            }

            return MembershipCountdownState(
                isLifetime = false,
                isActive = true,
                isExpired = false,
                hasExpiryData = true,
                expiryMillis = expiry,
                startMillis = membershipStartAt,
                remainingMillis = diffMillis,
                remainingDays = days,
                remainingHours = hours,
                remainingMinutes = minutes,
                remainingSeconds = seconds,
                statusTitle = "সদস্যপদ সক্রিয়",
                formattedCountdownText = fullText,
                shortDayHourText = shortText
            )
        }

        if (expiry in 1..nowMillis || membershipStatus.trim().equals("expired", ignoreCase = true)) {
            return MembershipCountdownState(
                isLifetime = false,
                isActive = false,
                isExpired = true,
                hasExpiryData = expiry > 0L,
                expiryMillis = expiry,
                startMillis = membershipStartAt,
                remainingMillis = 0L,
                remainingDays = 0L,
                remainingHours = 0L,
                remainingMinutes = 0L,
                remainingSeconds = 0L,
                statusTitle = "সদস্যপদের মেয়াদ শেষ",
                formattedCountdownText = "সদস্যপদের মেয়াদ শেষ",
                shortDayHourText = "সদস্যপদের মেয়াদ শেষ"
            )
        }

        return MembershipCountdownState(
            isLifetime = false,
            isActive = false,
            isExpired = false,
            hasExpiryData = false,
            expiryMillis = 0L,
            startMillis = 0L,
            remainingMillis = 0L,
            remainingDays = 0L,
            remainingHours = 0L,
            remainingMinutes = 0L,
            remainingSeconds = 0L,
            statusTitle = "সদস্যপদ সক্রিয় নেই",
            formattedCountdownText = "মেয়াদের তথ্য উপলব্ধ নেই",
            shortDayHourText = "মেয়াদের তথ্য উপলব্ধ নেই"
        )
    }

    fun effectiveDisplayPlanName(): String {
        return when {
            isAdminUser() -> "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)"
            isLifetimeAccess() -> activePlanName.takeIf {
                it.isNotBlank() && !it.contains("ট্রায়াল") && !it.contains("মাস")
            } ?: "আজীবন সদস্যপদ (Lifetime)"
            else -> activePlanName.ifBlank { "অনুমোদিত সদস্যপদ" }
        }
    }

    fun withEnforcedAdminLifetime(): User {
        if (!isAdminUser()) return this
        val isPrimaryDev = email.trim().equals(PRIMARY_SUPER_ADMIN_EMAIL, ignoreCase = true)
        return copy(
            role = ROLE_ADMIN,
            isSuperAdmin = isSuperAdmin || isPrimaryDev || role.trim().equals(ROLE_SUPER_ADMIN, ignoreCase = true),
            isVerifiedMember = true,
            hasPaidRegistration = true,
            subscriptionValidUntil = Long.MAX_VALUE,
            membershipExpiresAt = 0L,
            membershipStatus = "lifetime",
            activePlanId = if (activePlanId.isBlank() || activePlanId.contains("free") || activePlanId.contains("month")) "admin_lifetime" else activePlanId,
            activePlanName = "অ্যাডমিন আজীবন অ্যাক্সেস (Lifetime Admin Access)"
        )
    }

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_WRITER = "writer"
        const val ROLE_ADMIN = "admin"
        const val ROLE_SUPER_ADMIN = "super_admin"
        const val ROLE_CMS_MANAGER = "cms_manager"
        const val PRIMARY_SUPER_ADMIN_EMAIL = "baborhossain225@gmail.com"

        // W-05: Strict 30-Day (30 x 24 hours) Free Trial Duration Constants
        const val FREE_TRIAL_DURATION_DAYS = 30
        const val FREE_TRIAL_DURATION_MILLIS = 30L * 24L * 60L * 60L * 1000L // 2,592,000,000L

        // W-01: Pre-canonicalization strict email format regex (1:1 parity with firestore.rules)
        private val STRICT_EMAIL_REGEX = Regex(
            "^[a-z0-9_-]+(\\.[a-z0-9_-]+)*(\\+[a-z0-9._-]+)?@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}$"
        )

        private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

        fun toBengaliDigits(value: Long): String {
            return value.toString().map { ch ->
                if (ch in '0'..'9') BENGALI_DIGITS[ch - '0'] else ch
            }.joinToString("")
        }

        /**
         * W-01: Validates email syntax with 1:1 parity to `isValidEmailFormat(rawEmail)` in `firestore.rules`.
         * Rejects blank strings, multiple '@', leading/trailing/consecutive dots, and empty local parts after alias stripping.
         */
        fun isValidStrictEmailFormat(rawEmail: String?): Boolean {
            if (rawEmail == null) return false
            val trimmed = rawEmail.trim()
            if (trimmed.length < 5 || trimmed.length > 254) return false
            return STRICT_EMAIL_REGEX.matches(trimmed.lowercase())
        }

        /**
         * W-01: Domain-isolated email canonicalization with 1:1 parity to `canonicalizeEmail(rawEmail)` in `firestore.rules`.
         * Strips '.' and '+alias' ONLY for `gmail.com` and `googlemail.com` (normalizing both to `@gmail.com`),
         * while preserving '.' and '+alias' for all non-Gmail domains.
         */
        fun normalizeCanonicalEmailOrNull(rawEmail: String?): String? {
            if (!isValidStrictEmailFormat(rawEmail)) return null
            val clean = rawEmail!!.trim().lowercase()
            val parts = clean.split("@")
            if (parts.size != 2) return null
            val local = parts[0]
            val domain = parts[1]
            return if (domain == "gmail.com" || domain == "googlemail.com") {
                val baseLocal = local.substringBefore('+').replace(".", "")
                if (baseLocal.isEmpty()) null else "$baseLocal@gmail.com"
            } else {
                "$local@$domain"
            }
        }

        /**
         * W-01: Computes lowercase 64-character SHA-256 hex digest over UTF-8 bytes of the canonicalized email,
         * matching `hashing.sha256(canonicalizeEmail(rawEmail)).toHexString().lower()` in `firestore.rules`.
         */
        fun canonicalEmailHashOrNull(rawEmail: String?): String? {
            val canonical = normalizeCanonicalEmailOrNull(rawEmail) ?: return null
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(canonical.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}

/**
 * Explicit State Model for One Account – One Free Trial Eligibility
 */
enum class TrialEligibilityState {
    ELIGIBLE,
    PENDING,
    APPROVED,
    REJECTED,
    CLAIMED,
    ALREADY_CLAIMED,
    MANUAL_REVIEW
}

data class MembershipCountdownState(
    val isLifetime: Boolean,
    val isActive: Boolean,
    val isExpired: Boolean,
    val hasExpiryData: Boolean,
    val expiryMillis: Long,
    val startMillis: Long,
    val remainingMillis: Long,
    val remainingDays: Long,
    val remainingHours: Long,
    val remainingMinutes: Long,
    val remainingSeconds: Long,
    val statusTitle: String,
    val formattedCountdownText: String,
    val shortDayHourText: String
)
