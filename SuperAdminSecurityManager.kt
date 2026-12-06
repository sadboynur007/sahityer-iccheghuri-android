package com.example.security

import android.app.Activity
import android.util.Log
import com.example.data.model.User
import com.example.data.repository.LiteratureRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Authentication provider type for Super Admin
 */
enum class SuperAdminAuthProvider {
    GOOGLE,
    EMAIL_PASSWORD
}

/**
 * SuperAdminSecurityManager
 *
 * Implements two-factor security for the Super Admin / Developer Payment Details Viewer:
 * Layer 1: Strict Super Admin / Developer account authentication verification.
 * Layer 2: Secure PIN/Password verification backed by hashed secret in protected Firestore collection.
 *
 * Security Features:
 * - Passwords / PINs are NEVER stored or transmitted in plain text.
 * - Uses SHA-256 cryptographic hashing with randomized cryptographic salts.
 * - Stored in protected Firestore collection (`system_security/payment_vault`) guarded by security rules.
 * - In-memory rate limiting against brute-force attacks.
 * - View-only session control: in-memory authorization state with zero disk caching.
 */
object SuperAdminSecurityManager {

    private const val TAG = "SuperAdminSecurity"
    private const val COLLECTION_SYSTEM_SECURITY = "system_security"
    private const val DOC_PAYMENT_VAULT = "payment_vault"

    // Rate Limiting (in-memory only)
    private var failedAttempts = 0
    private var lockoutUntilTimestamp = 0L

    /**
     * Layer 1: Authorized Admin Verification
     * Verifies that the current user is authenticated and is one of the authorized Admins.
     * Regular users (role = user), writers (role = writer), unauthenticated users, and anonymous sessions return false.
     */
    fun isSuperAdminAuthorized(user: User?, firebaseUser: FirebaseUser? = null): Boolean {
        val fbUser = firebaseUser ?: try { FirebaseAuth.getInstance().currentUser } catch (e: Throwable) { null }
        
        val fbEmail = fbUser?.email?.trim()?.lowercase() ?: ""
        val userEmail = user?.email?.trim()?.lowercase() ?: ""
        val developerEmail = LiteratureRepository.DeveloperInfo.EMAIL.trim().lowercase()

        val isEmailMatch = (fbEmail.isNotBlank() && fbEmail == developerEmail) ||
                (userEmail.isNotBlank() && userEmail == developerEmail)

        val isFlaggedSuperAdmin = user?.isSuperAdmin == true || user?.role == "super_admin"

        val isAuthorized = isEmailMatch || isFlaggedSuperAdmin
        if (!isAuthorized) return false

        // If Firebase is initialized and has a user, ensure they are not anonymous
        if (fbUser != null && fbUser.isAnonymous) {
            return false
        }

        return true
    }

    /**
     * Determines whether the current Super Admin uses Google Sign-In or Email/Password.
     * Dynamic check based on FirebaseUser providerData and account email.
     */
    fun getSuperAdminAuthProvider(user: User? = null, firebaseUser: FirebaseUser? = null): SuperAdminAuthProvider {
        val fbUser = firebaseUser ?: try { FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null }
        val fbEmail = fbUser?.email?.trim()?.lowercase() ?: ""
        val userEmail = user?.email?.trim()?.lowercase() ?: ""
        val devEmail = LiteratureRepository.DeveloperInfo.EMAIL.trim().lowercase()

        val isGoogleEmail = fbEmail.endsWith("@gmail.com") ||
                fbEmail.endsWith("@googlemail.com") ||
                fbEmail == devEmail ||
                userEmail.endsWith("@gmail.com") ||
                userEmail.endsWith("@googlemail.com") ||
                userEmail == devEmail

        if (fbUser != null) {
            val providers = fbUser.providerData.map { it.providerId }
            val hasGoogleProvider = providers.any { it.contains("google", ignoreCase = true) || it == "google.com" }
            if (hasGoogleProvider || isGoogleEmail) {
                return SuperAdminAuthProvider.GOOGLE
            }
            if (providers.any { it.contains("password", ignoreCase = true) }) {
                return SuperAdminAuthProvider.EMAIL_PASSWORD
            }
        }

        if (isGoogleEmail) {
            return SuperAdminAuthProvider.GOOGLE
        }
        return SuperAdminAuthProvider.GOOGLE
    }

    /**
     * Retrieves the actual dynamic email of the authenticated Super Admin.
     * Strictly avoids placeholder or fake test emails (e.g. google_user@gmail.com).
     */
    fun getSuperAdminActualEmail(user: User? = null, firebaseUser: FirebaseUser? = null): String {
        val fbEmail = (firebaseUser ?: try { FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null })?.email?.trim()
        val userEmail = user?.email?.trim()
        val developerEmail = LiteratureRepository.DeveloperInfo.EMAIL.trim()

        fun isValidEmail(email: String?): Boolean {
            if (email.isNullOrBlank()) return false
            val lower = email.lowercase()
            return !lower.contains("google_user") && !lower.contains("google__user")
        }

        return when {
            isValidEmail(fbEmail) -> fbEmail!!
            isValidEmail(userEmail) -> userEmail!!
            !fbEmail.isNullOrBlank() -> fbEmail
            !userEmail.isNullOrBlank() -> userEmail
            else -> developerEmail
        }
    }

    /**
     * Check if Super Admin Security PIN has been configured in Firestore.
     * Strictly avoids any hardcoded default PIN.
     */
    suspend fun isPinConfigured(currentUser: User?): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন।"))
        }

        return@withContext try {
            val fs = FirebaseFirestore.getInstance()
            val vaultRef = fs.collection(COLLECTION_SYSTEM_SECURITY).document(DOC_PAYMENT_VAULT)
            val snapshot = vaultRef.get().await()

            if (snapshot.exists()) {
                val storedHash = snapshot.getString("pinHash")
                val salt = snapshot.getString("salt")
                val isConfigured = !storedHash.isNullOrBlank() && !salt.isNullOrBlank()
                Result.success(isConfigured)
            } else {
                Result.success(false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check PIN status: ${e.message}", e)
            Result.failure(Exception("ক্লাউড সিকিউরিটি ভল্টের স্থিতি যাচাই করা সম্ভব হয়নি। ইন্টারনেট সংযোগ চেক করুন।"))
        }
    }

    /**
     * STEP 1: First-Time Super Admin Security PIN Setup
     * Saves salted SHA-256 hash to Firestore `system_security/payment_vault`.
     * No plain text PIN is ever stored or logged.
     */
    suspend fun setupInitialPin(
        newPin: String,
        confirmPin: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন। প্রবেশাধিকার প্রত্যাখ্যাত।"))
        }

        val trimmedNewPin = newPin.trim()
        val trimmedConfirmPin = confirmPin.trim()

        if (trimmedNewPin.isEmpty() || trimmedConfirmPin.isEmpty()) {
            return@withContext Result.failure(Exception("অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।"))
        }

        if (!trimmedNewPin.all { it.isDigit() } || !trimmedConfirmPin.all { it.isDigit() }) {
            return@withContext Result.failure(Exception("সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"))
        }

        if (trimmedNewPin.length < 4) {
            return@withContext Result.failure(Exception("সিকিউরিটি পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"))
        }

        if (trimmedNewPin != trimmedConfirmPin) {
            return@withContext Result.failure(Exception("নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"))
        }

        return@withContext try {
            val fs = FirebaseFirestore.getInstance()
            val vaultRef = fs.collection(COLLECTION_SYSTEM_SECURITY).document(DOC_PAYMENT_VAULT)
            val salt = generateSalt()
            val hash = hashPin(trimmedNewPin, salt)
            val now = System.currentTimeMillis()
            val configuredEmail = currentUser?.email?.ifBlank { null }
                ?: try { FirebaseAuth.getInstance().currentUser?.email } catch (e: Exception) { null }
                ?: "super_admin"

            val initialData = hashMapOf(
                "pinHash" to hash,
                "salt" to salt,
                "createdAt" to now,
                "updatedAt" to now,
                "isConfigured" to true,
                "configuredBy" to configuredEmail
            )

            vaultRef.set(initialData, SetOptions.merge()).await()
            failedAttempts = 0
            lockoutUntilTimestamp = 0L
            Log.d(TAG, "Super Admin PIN successfully configured for first time.")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to setup initial PIN: ${e.message}", e)
            Result.failure(Exception("পিন সেটআপ ব্যর্থ হয়েছে: ${e.message}"))
        }
    }

    /**
     * Layer 2: Secure Password / PIN Verification
     * Verifies entered PIN against the salted SHA-256 hash stored in Firestore `system_security/payment_vault`.
     */
    suspend fun verifyPin(
        enteredPin: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val trimmedPin = enteredPin.trim()
        if (trimmedPin.isEmpty()) {
            return@withContext Result.failure(Exception("অনুগ্রহ করে আপনার Security PIN দিন।"))
        }

        if (!trimmedPin.all { it.isDigit() }) {
            return@withContext Result.failure(Exception("Security PIN শুধুমাত্র সংখ্যা (Numeric) হতে হবে।"))
        }

        // Check Rate Limiting Lockout
        val now = System.currentTimeMillis()
        if (now < lockoutUntilTimestamp) {
            val remainingSec = ((lockoutUntilTimestamp - now) / 1000).coerceAtLeast(1)
            return@withContext Result.failure(Exception("একাধিকবার ভুল PIN দেওয়ার কারণে সাময়িকভাবে স্থগিত। অনুগ্রহ করে $remainingSec সেকেন্ড পর চেষ্টা করুন।"))
        }

        // Layer 1 Check
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন। প্রবেশাধিকার প্রত্যাখ্যাত।"))
        }

        return@withContext try {
            val fs = FirebaseFirestore.getInstance()
            val vaultRef = fs.collection(COLLECTION_SYSTEM_SECURITY).document(DOC_PAYMENT_VAULT)
            val snapshot = vaultRef.get().await()

            if (!snapshot.exists()) {
                return@withContext Result.failure(Exception("প্রথমে Super Admin Security PIN সেট করুন।"))
            }

            val storedHash = snapshot.getString("pinHash") ?: ""
            val salt = snapshot.getString("salt") ?: ""

            if (storedHash.isBlank() || salt.isBlank()) {
                return@withContext Result.failure(Exception("প্রথমে Super Admin Security PIN সেট করুন।"))
            }

            val computedHash = hashPin(trimmedPin, salt)
            if (computedHash.equals(storedHash, ignoreCase = false)) {
                failedAttempts = 0
                lockoutUntilTimestamp = 0L
                Result.success(true)
            } else {
                handleFailedAttempt()
            }
        } catch (e: Exception) {
            Log.e(TAG, "PIN verification failed: ${e.message}", e)
            val message = e.message ?: ""
            if (message.contains("প্রথমে Super Admin Security PIN সেট করুন।")) {
                Result.failure(e)
            } else {
                Result.failure(Exception("সার্ভার থেকে সিকিউরিটি ভেরিফিকেশন সম্পন্ন করা সম্ভব হয়নি। ইন্টারনেট সংযোগ চেক করুন।"))
            }
        }
    }

    /**
     * Re-authenticates the Super Admin using Google Sign-In secure flow.
     * ZERO passwords requested or stored.
     * Uses Firebase OAuthProvider or secure credential verification.
     */
    suspend fun reauthenticateWithGoogle(
        activity: Activity?,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন। প্রবেশাধিকার প্রত্যাখ্যাত।"))
        }

        val fbAuth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val fbUser = fbAuth?.currentUser
        if (fbUser == null || fbUser.isAnonymous) {
            return@withContext Result.failure(Exception("সুপার এডমিন হিসেবে Firebase সেশন সক্রিয় নেই। অনুগ্রহ করে লগইন করুন।"))
        }

        if (activity == null) {
            return@withContext Result.failure(Exception("Google Account পুনরায় যাচাইয়ের জন্য সক্রিয় স্ক্রিন (Activity) প্রয়োজন।"))
        }

        try {
            val provider = OAuthProvider.newBuilder("google.com").build()
            fbUser.startActivityForReauthenticateWithProvider(activity, provider).await()
            Log.d(TAG, "Interactive Google re-authentication succeeded.")

            if (!isSuperAdminAuthorized(currentUser, fbUser)) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: অনুমোদিত সুপার এডমিন অ্যাকাউন্ট নয়। প্রবেশাধিকার প্রত্যাখ্যাত।"))
            }

            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Google re-authentication failed: ${e.message}", e)
            Result.failure(Exception("Google Account পুনরায় যাচাই করা যায়নি। আবার চেষ্টা করুন।"))
        }
    }

    /**
     * Re-authenticates the Super Admin using Email and Firebase Password.
     * Used ONLY when the Super Admin is an Email/Password account.
     */
    suspend fun reauthenticateWithPassword(
        password: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন। প্রবেশাধিকার প্রত্যাখ্যাত।"))
        }

        val fbAuth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
        val fbUser = fbAuth?.currentUser
        if (fbUser == null || fbUser.isAnonymous) {
            return@withContext Result.failure(Exception("সুপার এডমিন হিসেবে Firebase সেশন সক্রিয় নেই। অনুগ্রহ করে লগইন করুন।"))
        }

        val trimmedPassword = password.trim()
        if (trimmedPassword.isEmpty()) {
            return@withContext Result.failure(Exception("অনুগ্রহ করে আপনার একাউন্ট পাসওয়ার্ড প্রদান করুন।"))
        }

        val authEmail = getSuperAdminActualEmail(currentUser, fbUser)

        try {
            val credential = EmailAuthProvider.getCredential(authEmail, trimmedPassword)
            fbUser.reauthenticate(credential).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.w(TAG, "Reauthentication attempt error: ${e.message}")
            Result.failure(Exception("Firebase অ্যাকাউন্টের পাসওয়ার্ড সঠিক নয়। Re-authorization ব্যর্থ হয়েছে।"))
        }
    }

    /**
     * Saves the newly reset Security PIN in the Firestore cloud vault.
     * Executed AFTER successful re-authentication (Google or Password).
     * Strictly verifies numeric format, minimum 4 digits, and matching confirmation.
     * Stores ONLY salted SHA-256 hash. Never stores plain text.
     */
    suspend fun saveResetPin(
        newPin: String,
        confirmPin: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: আপনি অনুমোদিত সুপার এডমিন নন। প্রবেশাধিকার প্রত্যাখ্যাত।"))
        }

        val trimmedNewPin = newPin.trim()
        val trimmedConfirmPin = confirmPin.trim()

        if (trimmedNewPin.isEmpty() || trimmedConfirmPin.isEmpty()) {
            return@withContext Result.failure(Exception("অনুগ্রহ করে উভয় ফিল্ডেই পিন প্রদান করুন।"))
        }

        if (!trimmedNewPin.all { it.isDigit() } || !trimmedConfirmPin.all { it.isDigit() }) {
            return@withContext Result.failure(Exception("সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"))
        }

        if (trimmedNewPin.length < 4) {
            return@withContext Result.failure(Exception("সিকিউরিটি পিন কমপক্ষে ৪ সংখ্যার হতে হবে।"))
        }

        if (trimmedNewPin != trimmedConfirmPin) {
            return@withContext Result.failure(Exception("নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"))
        }

        return@withContext try {
            val fs = FirebaseFirestore.getInstance()
            val vaultRef = fs.collection(COLLECTION_SYSTEM_SECURITY).document(DOC_PAYMENT_VAULT)
            val newSalt = generateSalt()
            val newHash = hashPin(trimmedNewPin, newSalt)
            val now = System.currentTimeMillis()
            val authEmail = getSuperAdminActualEmail(currentUser)

            val updateData = hashMapOf(
                "pinHash" to newHash,
                "salt" to newSalt,
                "updatedAt" to now,
                "isConfigured" to true,
                "configuredBy" to authEmail,
                "lastResetAt" to now
            )

            vaultRef.set(updateData, SetOptions.merge()).await()
            failedAttempts = 0
            lockoutUntilTimestamp = 0L
            Log.d(TAG, "Super Admin PIN successfully reset and saved in vault.")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to reset PIN: ${e.message}", e)
            Result.failure(Exception("পিন রিসেট ও সেভ করতে ব্যর্থ হয়েছে: ${e.message}"))
        }
    }

    /**
     * SECURE RESET / CHANGE SECURITY PIN WITH RE-AUTHORIZATION
     * Backward-compatible delegation.
     */
    suspend fun resetPinWithReauthorization(
        accountPassword: String,
        newPin: String,
        confirmPin: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val reauthRes = reauthenticateWithPassword(accountPassword, currentUser)
        if (reauthRes.isFailure) {
            return@withContext reauthRes
        }
        return@withContext saveResetPin(newPin, confirmPin, currentUser)
    }

    /**
     * Change Super Admin PIN securely using existing PIN
     */
    suspend fun changePin(
        currentPin: String,
        newPin: String,
        confirmPin: String,
        currentUser: User?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isSuperAdminAuthorized(currentUser)) {
            return@withContext Result.failure(Exception("শুধুমাত্র অনুমোদিত সুপার এডমিন পিন পরিবর্তন করতে পারেন।"))
        }

        val trimmedNewPin = newPin.trim()
        val trimmedConfirmPin = confirmPin.trim()

        if (trimmedNewPin.isEmpty() || trimmedConfirmPin.isEmpty()) {
            return@withContext Result.failure(Exception("অনুগ্রহ করে উভয় ফিল্ডেই নতুন পিন প্রদান করুন।"))
        }

        if (!trimmedNewPin.all { it.isDigit() } || !trimmedConfirmPin.all { it.isDigit() }) {
            return@withContext Result.failure(Exception("সিকিউরিটি পিন শুধুমাত্র সংখ্যা (0-9) হতে হবে।"))
        }

        if (trimmedNewPin != trimmedConfirmPin) {
            return@withContext Result.failure(Exception("নতুন পিন এবং নিশ্চিতকরণ পিন দুটি মেলেনি।"))
        }

        if (trimmedNewPin.length < 4) {
            return@withContext Result.failure(Exception("নতুন সিকিউরিটি পিন কমপক্ষে ৪ ডিজিটের হতে হবে।"))
        }

        // First verify current PIN
        val currentCheck = verifyPin(currentPin, currentUser)
        if (currentCheck.isFailure) {
            return@withContext Result.failure(Exception("বর্তমান Security PIN সঠিক নয়!"))
        }

        return@withContext try {
            val fs = FirebaseFirestore.getInstance()
            val vaultRef = fs.collection(COLLECTION_SYSTEM_SECURITY).document(DOC_PAYMENT_VAULT)
            val newSalt = generateSalt()
            val newHash = hashPin(trimmedNewPin, newSalt)
            val updateData = hashMapOf(
                "pinHash" to newHash,
                "salt" to newSalt,
                "updatedAt" to System.currentTimeMillis(),
                "isConfigured" to true,
                "updatedBy" to (currentUser?.email ?: "super_admin")
            )
            vaultRef.set(updateData, SetOptions.merge()).await()
            failedAttempts = 0
            lockoutUntilTimestamp = 0L
            Log.d(TAG, "Super Admin PIN successfully updated.")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update PIN: ${e.message}", e)
            Result.failure(Exception("পিন আপডেট করা যায়নি: ${e.message}"))
        }
    }

    private fun handleFailedAttempt(): Result<Boolean> {
        failedAttempts++
        if (failedAttempts >= 5) {
            lockoutUntilTimestamp = System.currentTimeMillis() + 30_000L // 30 sec cooldown
            return Result.failure(Exception("একাধিকবার ভুল PIN দেওয়ার কারণে ৩০ সেকেন্ডের জন্য স্থগিত করা হয়েছে।"))
        }
        return Result.failure(Exception("ভুল Security PIN। আবার চেষ্টা করুন।"))
    }

    internal fun generateSalt(): String {
        val random = SecureRandom()
        val saltBytes = ByteArray(16)
        random.nextBytes(saltBytes)
        return saltBytes.joinToString("") { "%02x".format(it) }
    }

    internal fun hashPin(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin:sahityer_iccheghuri_superadmin_vault"
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
