package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AdminAction
import com.example.data.model.AppBanner
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.PhonePeQrConfig
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.model.Ebook
import com.example.data.model.Tutorial
import com.example.data.model.TutorialLinkUtil
import com.example.data.model.Announcement
import com.example.data.model.BannerModel
import com.example.data.model.WritingComment
import com.example.data.model.MembershipPlan
import com.example.data.model.LiteratureCategories
import com.example.data.model.LiteratureCategoryItem
import com.example.data.model.ImageUrlValidator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

class LiteratureRepository(
    private val db: AppDatabase,
    private val context: Context
) {

    private val writingDao = db.writingDao()
    private val userDao = db.userDao()
    private val paymentDao = db.paymentDao()
    private val notificationDao = db.notificationDao()
    private val appBannerDao = db.appBannerDao()
    private val adminActionDao = db.adminActionDao()
    private val featuredAuthorDao = db.featuredAuthorDao()
    private val featuredLiteratureDao = db.featuredLiteratureDao()
    private val membershipPlanDao = db.membershipPlanDao()
    private val invoiceDao = db.invoiceDao()

    val allMembershipPlans: Flow<List<MembershipPlan>> = membershipPlanDao.getAllPlans()
    val availableMembershipPlans: Flow<List<MembershipPlan>> = membershipPlanDao.getAvailablePlans()

    val activeFeaturedAuthors = featuredAuthorDao.getActiveAuthors()
    val activeFeaturedLiterature = featuredLiteratureDao.getActiveLiterature()
    val allFeaturedAuthors = featuredAuthorDao.getAllAuthors()
    val allFeaturedLiterature = featuredLiteratureDao.getAllLiterature()

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs = context.getSharedPreferences("sahitya_ichheghuri_prefs", Context.MODE_PRIVATE)

    // Current Session State
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // One Account – One Free Trial Eligibility State
    private val _hasClaimedFreeTrial = MutableStateFlow(false)
    val hasClaimedFreeTrial: StateFlow<Boolean> = _hasClaimedFreeTrial.asStateFlow()

    private val _trialEligibilityState = MutableStateFlow(com.example.data.model.TrialEligibilityState.ELIGIBLE)
    val trialEligibilityState: StateFlow<com.example.data.model.TrialEligibilityState> = _trialEligibilityState.asStateFlow()

    // Auth Initialization / Checking State
    private val _isAuthChecking = MutableStateFlow(true)
    val isAuthChecking: StateFlow<Boolean> = _isAuthChecking.asStateFlow()

    // Real-time Firebase Email Verification State (never trusted blindly from cache)
    private val _isEmailVerified = MutableStateFlow(false)
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    // Firestore Listener Registrations & Session Concurrency Guards
    private val listenerLock = Any()
    private val sessionMutex = kotlinx.coroutines.sync.Mutex()
    @Volatile
    private var sessionGeneration: Long = 0L
    private var authStateListener: FirebaseAuth.AuthStateListener? = null
    private var currentUserDocListener: ListenerRegistration? = null
    @Volatile
    private var currentUserDocListenerUid: String? = null
    private var writingsListener: ListenerRegistration? = null
    private var submissionsListener: ListenerRegistration? = null
    private var paymentsListener: ListenerRegistration? = null
    private var noticesListener: ListenerRegistration? = null
    private var authorsListener: ListenerRegistration? = null
    private var featuredAuthorsListener: ListenerRegistration? = null
    private var featuredLiteratureListener: ListenerRegistration? = null
    private var usersListener: ListenerRegistration? = null
    private var ebooksListener: ListenerRegistration? = null
    private var tutorialsListener: ListenerRegistration? = null
    private var announcementsListener: ListenerRegistration? = null
    private var membershipPlansListener: ListenerRegistration? = null
    private var settingsMembershipListener: ListenerRegistration? = null
    private var submittedLiteraturesListener: ListenerRegistration? = null
    private var promotionalBannersListener: ListenerRegistration? = null
    private var categoriesConfigListener: ListenerRegistration? = null
    private var phonePeQrConfigListener: ListenerRegistration? = null
    @Volatile
    private var lastListenerScopeKey: String? = null

    private fun DocumentSnapshot.safeString(field: String, default: String = ""): String {
        val raw = get(field) ?: return default
        return when (raw) {
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> default
        }
    }

    private fun DocumentSnapshot.safeStringOrNull(field: String): String? {
        val raw = get(field) ?: return null
        return when (raw) {
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> null
        }
    }

    private fun DocumentSnapshot.safeLongOrNull(field: String): Long? {
        val raw = get(field) ?: return null
        return when (raw) {
            is Number -> raw.toLong()
            is com.google.firebase.Timestamp -> raw.toDate().time
            is String -> raw.trim().toLongOrNull()
            else -> null
        }
    }

    private fun DocumentSnapshot.safeDoubleOrNull(field: String): Double? {
        val raw = get(field) ?: return null
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        }
    }

    private fun DocumentSnapshot.safeBooleanOrNull(field: String): Boolean? {
        val raw = get(field) ?: return null
        return when (raw) {
            is Boolean -> raw
            is Number -> raw.toInt() != 0
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> null
            }
            else -> null
        }
    }

    // PhonePe Static QR Configuration Stream ('settings/phonepe_qr_config')
    private val _phonePeQrConfig = MutableStateFlow(loadCachedPhonePeQrConfig())
    val phonePeQrConfig: StateFlow<PhonePeQrConfig> = _phonePeQrConfig.asStateFlow()

    // Dynamic + Static Merged Categories Streams ('settings/categories_config')
    private val _allCategoriesConfig = MutableStateFlow<List<LiteratureCategoryItem>>(LiteratureCategories.PREDEFINED_CATEGORY_ITEMS)
    val allCategoriesConfig: StateFlow<List<LiteratureCategoryItem>> = _allCategoriesConfig.asStateFlow()
    val activeCategoriesConfig: Flow<List<LiteratureCategoryItem>> = _allCategoriesConfig.map { list ->
        LiteratureCategories.getActiveCategories(list)
    }

    private val _membershipPlansSystemEnabled = MutableStateFlow(true)
    val membershipPlansSystemEnabled: StateFlow<Boolean> = _membershipPlansSystemEnabled.asStateFlow()

    // Promotional Banners Streams (Dynamic Promotional Banner Carousel Feature)
    private val _allPromotionalBanners = MutableStateFlow<List<BannerModel>>(emptyList())
    val allPromotionalBanners: StateFlow<List<BannerModel>> = _allPromotionalBanners.asStateFlow()
    val activePromotionalBanners: Flow<List<BannerModel>> = _allPromotionalBanners.map { list ->
        BannerModel.filterAndSortActiveBanners(list)
    }

    // Announcements Streams (Scrolling Announcement Feature)
    private val _allAnnouncements = MutableStateFlow<List<Announcement>>(emptyList())
    val allAnnouncements: StateFlow<List<Announcement>> = _allAnnouncements.asStateFlow()
    val activeAnnouncements: Flow<List<Announcement>> = _allAnnouncements.map { list ->
        list.filter { it.isActive }.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })
    }

    // Ebooks Streams
    private val _allEbooks = MutableStateFlow<List<Ebook>>(emptyList())
    val allEbooks: StateFlow<List<Ebook>> = _allEbooks.asStateFlow()
    val publishedEbooks: Flow<List<Ebook>> = _allEbooks.map { list -> list.filter { it.published } }

    // Tutorials Streams
    private val _allTutorials = MutableStateFlow<List<Tutorial>>(getDefaultTutorials())
    val allTutorials: StateFlow<List<Tutorial>> = _allTutorials.asStateFlow()
    val publishedTutorials: Flow<List<Tutorial>> = _allTutorials.map { list ->
        list.filter { it.published }.sortedWith(compareBy<Tutorial> { it.displayOrder }.thenByDescending { it.createdAt })
    }

    // 🪁 ইচ্ছেঘুড়ির জাদুর বাক্স (Magic Box Free-Plan Manager)
    val magicBoxManager = MagicBoxManager(prefs) { ensureFirebaseInitialized() }

    // 🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও (Share Studio Free-Plan Manager)
    val shareStudioManager = ShareStudioManager(prefs) { ensureFirebaseInitialized() }

    // ❤️ হৃদয়ের জগৎ + 🪁 সাফল্যের জগৎ (Heart & Success World Free-First Manager)
    val heartAndSuccessManager = HeartAndSuccessManager(prefs) { ensureFirebaseInitialized() }

    // 📚 স্মার্ট ইবুক ও PDF বুক বিল্ডার + লোকাল ওয়াটারমার্ক সিস্টেম (100% Free & Local)
    val pdfBookWatermarkManager = PdfBookWatermarkManager(context, prefs)

    // 📚 সর্বজনীন প্রশ্ন মেকার স্টুডিও (All-Users Offline-First Question Maker Manager)
    val questionMakerManager = QuestionMakerManager(context, prefs) { ensureFirebaseInitialized() }

    init {
        ensureFirebaseInitialized()
        _allAnnouncements.value = loadCachedAnnouncements()
        _allPromotionalBanners.value = loadCachedPromotionalBanners()
        _allCategoriesConfig.value = loadCachedCategoriesConfig()
        repositoryScope.launch(Dispatchers.IO) {
            restoreSession()
            ensureInitialBanner()
            ensureInitialPlans()
        }
        repositoryScope.launch(Dispatchers.IO) {
            _currentUser.collect { user ->
                questionMakerManager.onActiveUserChanged(user)
                attachCurrentUserDocumentListener(user?.id)
                refreshTrialEligibilityState(user)
                startFirestoreSyncListeners(forceRestart = false)
            }
        }
        startFirestoreSyncListeners(forceRestart = true)
        setupAuthStateListener()
    }

    private fun parseUserFromDocumentSnapshot(
        snap: DocumentSnapshot,
        existing: User?,
        fallbackEmail: String = ""
    ): User {
        val docEmail = snap.getString("email") ?: existing?.email ?: fallbackEmail
        val isPrimaryEmail = docEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)
        val cloudProfileImageBase64 = snap.getString("profileImageBase64")?.trim() ?: ""
        val rawPhotoUrl = snap.getString("photoUrl")
            ?: snap.getString("profileImageUrl")
            ?: snap.getString("profilePhotoUrl")
            ?: snap.getString("imageUrl")
            ?: snap.getString("photo")
            ?: ""
        val cleanPhotoUrl = if (rawPhotoUrl.startsWith("http://") || rawPhotoUrl.startsWith("https://")) {
            rawPhotoUrl.trim()
        } else {
            ""
        }
        val explicitRole = snap.getString("role")?.takeIf { it.isNotBlank() }
        val isExplicitUserRole = !isPrimaryEmail && explicitRole != null && explicitRole.equals(User.ROLE_USER, ignoreCase = true)
        val isDocAdminFlag = !isExplicitUserRole && (snap.getBoolean("isAdmin") == true || snap.getBoolean("isSuperAdmin") == true)
        val resolvedRole = when {
            isPrimaryEmail -> User.ROLE_ADMIN
            explicitRole != null -> explicitRole
            isDocAdminFlag -> User.ROLE_ADMIN
            else -> existing?.role ?: User.ROLE_USER
        }
        val cloudMembershipStatus = snap.getString("membershipStatus")?.takeIf { it.isNotBlank() }
            ?: snap.getString("status")?.takeIf { it.isNotBlank() }
            ?: existing?.membershipStatus
            ?: ""
        val cloudExpiresAt = snap.getLong("membershipExpiresAt")
            ?: snap.getLong("subscriptionValidUntil")
            ?: existing?.membershipExpiresAt
            ?: 0L
        val cloudSubValidUntil = snap.getLong("subscriptionValidUntil")
            ?: cloudExpiresAt.takeIf { it > 0L }
            ?: existing?.subscriptionValidUntil
            ?: 0L
        val isStatusActive = cloudMembershipStatus.equals("active", ignoreCase = true) ||
            cloudMembershipStatus.equals("active_free", ignoreCase = true)
        val resolvedVerifiedMember = (snap.getBoolean("isVerifiedMember") ?: existing?.isVerifiedMember ?: false) ||
            (isStatusActive && cloudExpiresAt > System.currentTimeMillis())

        return User(
            id = snap.id,
            email = docEmail,
            name = snap.getString("name")
                ?: snap.getString("displayName")
                ?: existing?.name
                ?: docEmail.substringBefore("@"),
            penName = snap.getString("penName") ?: (existing?.penName ?: ""),
            role = resolvedRole,
            phone = snap.getString("phone") ?: (existing?.phone ?: ""),
            bio = snap.getString("bio") ?: (existing?.bio ?: ""),
            photoUrl = if (cleanPhotoUrl.isNotBlank()) cleanPhotoUrl else (existing?.photoUrl ?: ""),
            profileImageBase64 = if (cloudProfileImageBase64.isNotBlank()) cloudProfileImageBase64 else (existing?.profileImageBase64 ?: ""),
            location = snap.getString("location") ?: (existing?.location ?: ""),
            address = snap.getString("address") ?: (existing?.address ?: ""),
            district = snap.getString("district") ?: (existing?.district ?: ""),
            state = snap.getString("state") ?: (existing?.state ?: ""),
            country = snap.getString("country") ?: (existing?.country ?: "বাংলাদেশ"),
            writerBio = snap.getString("writerBio") ?: (existing?.writerBio ?: ""),
            aboutMe = snap.getString("aboutMe") ?: (existing?.aboutMe ?: ""),
            isSuperAdmin = if (isExplicitUserRole) false else ((snap.getBoolean("isSuperAdmin") ?: (existing?.isSuperAdmin ?: false)) || isPrimaryEmail),
            isDisabled = snap.getBoolean("isDisabled") ?: (existing?.isDisabled ?: false),
            isVerifiedMember = resolvedVerifiedMember,
            subscriptionValidUntil = cloudSubValidUntil,
            hasPaidRegistration = snap.getBoolean("hasPaidRegistration") ?: (existing?.hasPaidRegistration ?: false),
            lastVoluntaryPaymentDate = snap.getTimestamp("lastVoluntaryPaymentDate")?.toDate()?.time
                ?: snap.getLong("lastVoluntaryPaymentDate")
                ?: existing?.lastVoluntaryPaymentDate,
            activePlanId = snap.getString("activePlanId") ?: (existing?.activePlanId ?: ""),
            activePlanName = snap.getString("activePlanName") ?: (existing?.activePlanName ?: ""),
            membershipStartAt = snap.getLong("membershipStartAt") ?: (existing?.membershipStartAt ?: 0L),
            membershipExpiresAt = cloudExpiresAt,
            activePaymentId = snap.getString("activePaymentId") ?: (existing?.activePaymentId ?: ""),
            membershipStatus = cloudMembershipStatus,
            createdAt = snap.getLong("createdAt") ?: (existing?.createdAt ?: System.currentTimeMillis())
        ).withEnforcedAdminLifetime()
    }

    /**
     * Attaches a dedicated Firestore document listener to `users/{uid}` so non-admin users
     * (who cannot list the full `users` collection) always receive live membership & profile sync.
     */
    private fun attachCurrentUserDocumentListener(uid: String?) {
        val cleanUid = uid?.trim().orEmpty()
        synchronized(listenerLock) {
            if (cleanUid.isBlank()) {
                currentUserDocListener?.remove()
                currentUserDocListener = null
                currentUserDocListenerUid = null
                return
            }
            if (currentUserDocListenerUid == cleanUid && currentUserDocListener != null) {
                return
            }
            try {
                if (!ensureFirebaseInitialized()) return
                val fbUser = FirebaseAuth.getInstance().currentUser
                if (fbUser == null || fbUser.isAnonymous || fbUser.uid != cleanUid) {
                    return
                }
                currentUserDocListener?.remove()
                currentUserDocListenerUid = cleanUid
                val fs = FirebaseFirestore.getInstance()
                currentUserDocListener = fs.collection("users").document(cleanUid)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                        repositoryScope.launch(Dispatchers.IO) {
                            try {
                                val localUser = userDao.getUserByIdDirect(cleanUid) ?: _currentUser.value
                                val syncedUser = parseUserFromDocumentSnapshot(
                                    snap = snapshot,
                                    existing = localUser,
                                    fallbackEmail = fbUser.email ?: ""
                                )
                                userDao.insertUser(syncedUser)
                                if (syncedUser.photoUrl.isNotBlank()) {
                                    writingDao.updateAuthorPhotoForUser(syncedUser.id, syncedUser.email, syncedUser.photoUrl)
                                }
                                if (_currentUser.value?.id == syncedUser.id) {
                                    _currentUser.value = syncedUser
                                }
                            } catch (e: Exception) {
                                android.util.Log.w("LiteratureRepository", "currentUserDocListener sync warning: ${e.message}")
                            }
                        }
                    }
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "attachCurrentUserDocumentListener warning: ${e.message}")
            }
        }
    }

    /**
     * Explicitly refreshes the logged-in user's profile & active membership state from Firestore (`users/{uid}`)
     * and updates both Room and `_currentUser` so Membership and Profile screens stay in sync.
     */
    suspend fun refreshCurrentUserFromFirestore(): User? = withContext(Dispatchers.IO) {
        try {
            if (!ensureFirebaseInitialized()) return@withContext _currentUser.value
            val fbUser = FirebaseAuth.getInstance().currentUser
            val targetUid = fbUser?.uid?.takeIf { !fbUser.isAnonymous }
                ?: _currentUser.value?.id
                ?: return@withContext null
            val fs = FirebaseFirestore.getInstance()
            val snap = withTimeout(10_000L) {
                fs.collection("users").document(targetUid).get().await()
            }
            if (snap != null && snap.exists()) {
                val localUser = userDao.getUserByIdDirect(targetUid) ?: _currentUser.value
                val syncedUser = parseUserFromDocumentSnapshot(
                    snap = snap,
                    existing = localUser,
                    fallbackEmail = fbUser?.email ?: localUser?.email ?: ""
                )
                userDao.insertUser(syncedUser)
                _currentUser.value = syncedUser
                attachCurrentUserDocumentListener(syncedUser.id)
                refreshTrialEligibilityState(syncedUser)
                return@withContext syncedUser
            }
            _currentUser.value?.also { refreshTrialEligibilityState(it) }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            _currentUser.value
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "refreshCurrentUserFromFirestore warning: ${e.message}")
            _currentUser.value
        }
    }

    private fun setupAuthStateListener() {
        try {
            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()
            authStateListener?.let { oldListener ->
                try {
                    fbAuth.removeAuthStateListener(oldListener)
                } catch (_: Exception) {
                }
            }
            val listener = FirebaseAuth.AuthStateListener { auth ->
                val fbUser = auth.currentUser
                val observedGen = sessionGeneration
                if (fbUser != null && !fbUser.isAnonymous) {
                    repositoryScope.launch(Dispatchers.IO) {
                        if (observedGen != sessionGeneration) return@launch
                        val firebaseUserEmail = fbUser.email ?: ""
                        val firebaseUserUid = fbUser.uid
                        val isAdminEmail = firebaseUserEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)

                        var user = userDao.getUserByIdDirect(firebaseUserUid)
                        if (user == null && firebaseUserEmail.isNotBlank()) {
                            user = userDao.getUserByEmailDirect(firebaseUserEmail)
                        }

                        if (observedGen != sessionGeneration) return@launch
                        if (user != null && !user.isDisabled) {
                            if (!user.isLifetimeAccess() && user.isVerifiedMember && user.subscriptionValidUntil > 0 && user.subscriptionValidUntil <= System.currentTimeMillis()) {
                                val expiredUser = user.copy(isVerifiedMember = false)
                                userDao.updateUser(expiredUser)
                                user = expiredUser
                            }
                            if (isAdminEmail || user.isAdminUser()) {
                                val adminUser = user.copy(
                                    role = User.ROLE_ADMIN,
                                    isSuperAdmin = user.isSuperAdmin || isAdminEmail
                                ).withEnforcedAdminLifetime()
                                userDao.updateUser(adminUser)
                                user = adminUser
                            }
                            if (observedGen == sessionGeneration &&
                                (_currentUser.value?.id != user.id || _currentUser.value?.role != user.role || _currentUser.value?.hasPaidRegistration != user.hasPaidRegistration)
                            ) {
                                _currentUser.value = user
                                prefs.edit().putString("active_user_id", user.id).apply()
                            }
                        }
                    }
                } else if (fbUser == null && !_isAuthChecking.value) {
                    // Only clear session when Firebase auth is truly null and not during splash auth check
                    val savedUserId = prefs.getString("active_user_id", null)
                    if (savedUserId == null && observedGen == sessionGeneration) {
                        _currentUser.value = null
                    }
                }
            }
            authStateListener = listener
            fbAuth.addAuthStateListener(listener)
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "setupAuthStateListener warning: ${e.message}")
        }
    }

    private suspend fun restoreSession() = kotlinx.coroutines.withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()
            val fbUser = fbAuth.currentUser

            android.util.Log.d("LiteratureRepository", "restoreSession: fbUser=${fbUser?.uid}, email=${fbUser?.email}")

            if (fbUser != null && !fbUser.isAnonymous) {
                val firebaseUserUid = fbUser.uid
                val firebaseUserEmail = fbUser.email ?: ""
                val isAdminEmail = firebaseUserEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)

                var user = userDao.getUserByIdDirect(firebaseUserUid)
                if (user == null && firebaseUserEmail.isNotBlank()) {
                    user = userDao.getUserByEmailDirect(firebaseUserEmail)
                }

                // Fetch latest user document from Firestore users collection
                try {
                    val doc = FirebaseFirestore.getInstance().collection("users").document(firebaseUserUid).get()
                    val snap = com.google.android.gms.tasks.Tasks.await(doc, 5, java.util.concurrent.TimeUnit.SECONDS)
                    if (snap != null && snap.exists()) {
                        val cloudProfileImageBase64 = snap.getString("profileImageBase64")?.trim() ?: ""
                        val cloudPhotoUrl = snap.getString("photoUrl")
                            ?: snap.getString("profileImageUrl")
                            ?: snap.getString("profilePhotoUrl")
                            ?: snap.getString("imageUrl")
                            ?: snap.getString("photo")
                            ?: ""
                        android.util.Log.d(
                            "LiteratureRepository",
                            "PROFILE_LOAD_RESTORE_SESSION: docId=${snap.id}, base64Len=${cloudProfileImageBase64.length}, savedUrl='$cloudPhotoUrl'"
                        )
                        val isDocAdminFlag = snap.getBoolean("isAdmin") == true || snap.getBoolean("isSuperAdmin") == true
                        val resolvedRole = snap.getString("role")?.takeIf { it.isNotBlank() }
                            ?: (if (isDocAdminFlag || isAdminEmail) User.ROLE_ADMIN else (user?.role ?: User.ROLE_USER))
                        val parsedUser = User(
                            id = snap.id,
                            email = snap.getString("email") ?: (user?.email ?: firebaseUserEmail),
                            name = snap.getString("name") ?: (user?.name ?: firebaseUserEmail.substringBefore("@")),
                            penName = snap.getString("penName") ?: (user?.penName ?: ""),
                            role = resolvedRole,
                            phone = snap.getString("phone") ?: (user?.phone ?: ""),
                            bio = snap.getString("bio") ?: (user?.bio ?: ""),
                            photoUrl = if (cloudPhotoUrl.isNotBlank()) cloudPhotoUrl else (user?.photoUrl ?: ""),
                            profileImageBase64 = if (cloudProfileImageBase64.isNotBlank()) cloudProfileImageBase64 else (user?.profileImageBase64 ?: ""),
                            location = snap.getString("location") ?: (user?.location ?: ""),
                            address = snap.getString("address") ?: (user?.address ?: ""),
                            district = snap.getString("district") ?: (user?.district ?: ""),
                            state = snap.getString("state") ?: (user?.state ?: ""),
                            country = snap.getString("country") ?: (user?.country ?: "বাংলাদেশ"),
                            writerBio = snap.getString("writerBio") ?: (user?.writerBio ?: ""),
                            aboutMe = snap.getString("aboutMe") ?: (user?.aboutMe ?: ""),
                            isSuperAdmin = snap.getBoolean("isSuperAdmin") ?: (user?.isSuperAdmin ?: isAdminEmail),
                            isDisabled = snap.getBoolean("isDisabled") ?: (user?.isDisabled ?: false),
                            isVerifiedMember = snap.getBoolean("isVerifiedMember") ?: (user?.isVerifiedMember ?: false),
                            subscriptionValidUntil = snap.getLong("subscriptionValidUntil") ?: (user?.subscriptionValidUntil ?: 0L),
                            hasPaidRegistration = snap.getBoolean("hasPaidRegistration") ?: (user?.hasPaidRegistration ?: false),
                            lastVoluntaryPaymentDate = snap.getTimestamp("lastVoluntaryPaymentDate")?.toDate()?.time
                                ?: snap.getLong("lastVoluntaryPaymentDate") ?: user?.lastVoluntaryPaymentDate,
                            activePlanId = snap.getString("activePlanId") ?: (user?.activePlanId ?: ""),
                            activePlanName = snap.getString("activePlanName") ?: (user?.activePlanName ?: ""),
                            membershipStartAt = snap.getLong("membershipStartAt") ?: (user?.membershipStartAt ?: 0L),
                            membershipExpiresAt = snap.getLong("membershipExpiresAt") ?: (user?.membershipExpiresAt ?: 0L),
                            activePaymentId = snap.getString("activePaymentId") ?: (user?.activePaymentId ?: ""),
                            membershipStatus = snap.getString("membershipStatus") ?: (user?.membershipStatus ?: ""),
                            createdAt = snap.getLong("createdAt") ?: (user?.createdAt ?: System.currentTimeMillis())
                        )
                        user = parsedUser.withEnforcedAdminLifetime()
                        userDao.insertUser(user)
                    }
                } catch (e: Exception) {
                    android.util.Log.w("LiteratureRepository", "restoreSession Firestore fetch warning: ${e.message}")
                }

                if (user != null) {
                    if (!user.isDisabled) {
                        // Check subscription validity only for non-lifetime / non-admin users
                        if (!user.isLifetimeAccess() && user.isVerifiedMember && user.subscriptionValidUntil > 0 && user.subscriptionValidUntil <= System.currentTimeMillis()) {
                            val expiredUser = user.copy(isVerifiedMember = false)
                            userDao.updateUser(expiredUser)
                            user = expiredUser
                        }
                        if (isAdminEmail || user.isAdminUser()) {
                            val adminUser = user.copy(
                                role = User.ROLE_ADMIN,
                                isSuperAdmin = user.isSuperAdmin || isAdminEmail
                            ).withEnforcedAdminLifetime()
                            userDao.updateUser(adminUser)
                            user = adminUser
                        }
                        _currentUser.value = user
                        prefs.edit().putString("active_user_id", user.id).apply()
                    } else {
                        // Disabled account
                        fbAuth.signOut()
                        prefs.edit().remove("active_user_id").apply()
                        _currentUser.value = null
                    }
                } else {
                    // Create local user profile for the authenticated Firebase user
                    val displayName = fbUser.displayName?.takeIf { it.isNotBlank() }
                        ?: firebaseUserEmail.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "সাহিত্যপ্রেমী" }
                    val newUser = User(
                        id = firebaseUserUid,
                        email = firebaseUserEmail,
                        name = displayName,
                        role = if (isAdminEmail) User.ROLE_ADMIN else User.ROLE_USER,
                        isSuperAdmin = isAdminEmail
                    ).withEnforcedAdminLifetime()
                    userDao.insertUser(newUser)
                    _currentUser.value = newUser
                    prefs.edit().putString("active_user_id", newUser.id).apply()
                }
            } else {
                // No active Firebase Authentication session
                prefs.edit().remove("active_user_id").apply()
                _currentUser.value = null
            }
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "restoreSession error: ${e.message}", e)
        } finally {
            _isAuthChecking.value = false
        }
    }

    private suspend fun ensureInitialBanner() {
        try {
            val banners = appBannerDao.getAllBanners().firstOrNull() ?: emptyList()
            val realBanners = banners.filter { it.id != "init_welcome_banner" }
            if (realBanners.isNotEmpty()) {
                // Real notices exist in Room DB; clean up any initial placeholder
                appBannerDao.deleteBannerById("init_welcome_banner")
            } else if (banners.isEmpty()) {
                // Only seed initial welcome banner on first installation if absolutely ZERO banners exist
                val defaultBanner = AppBanner(
                    id = "init_welcome_banner",
                    title = "সাহিত্যের ইচ্ছেঘুড়িতে আপনাকে স্বাগতম",
                    content = "অনলাইন ও অফলাইন সাহিত্য অঙ্গন। আপনার লেখা কবিতা, গল্প বা উপন্যাস জমা দিতে উপরের 'লেখা জমা দিন' অপশনটি ব্যবহার করুন।",
                    imageUrl = "",
                    date = System.currentTimeMillis(),
                    expiresAt = System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000),
                    isActive = true,
                    createdBy = "এডমিন"
                )
                appBannerDao.insertBanner(defaultBanner)
            }
        } catch (e: Exception) {
            // Safe fallback
        }
    }

    // Helper to ensure FirebaseApp is initialized
    private fun ensureFirebaseInitialized(): Boolean {
        return try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                true
            } else {
                val apiKey = "AIzaSyCm6x_3rY6RcCJ3Le99NE4D38MJR8PhrHk"
                val options = com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId("1:808439804820:android:676c61a80d658eff711581")
                    .setGcmSenderId("808439804820")
                    .setApiKey(apiKey)
                    .setProjectId("sahityer-iccheghuri")
                    .setStorageBucket("sahityer-iccheghuri.firebasestorage.app")
                    .build()
                com.google.firebase.FirebaseApp.initializeApp(context, options)
                android.util.Log.d("LiteratureRepository", "NOTICE_FIREBASE_PROJECT: Initialized FirebaseApp with fallback configuration")
                true
            }
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "NOTICE_FIREBASE_PROJECT: FirebaseApp initialization fallback: ${e.message}")
            false
        }
    }

    /**
     * Returns true when Firebase is initialized and either an authenticated Firebase user session is active
     * OR the active FirebaseApp is pointing to the local emulator project (`demo-no-project`).
     * Prevents unauthenticated offline JVM/Robolectric tests from attempting network writes to production Firebase.
     */
    private fun hasActiveAuthenticatedFirebaseSession(): Boolean {
        return try {
            if (!ensureFirebaseInitialized()) return false
            val app = com.google.firebase.FirebaseApp.getInstance()
            val isEmulatorProject = app.options.projectId == "demo-no-project"
            val fbUser = FirebaseAuth.getInstance(app).currentUser
            isEmulatorProject || (fbUser != null && !fbUser.isAnonymous)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * C02: Cleanly removes and nulls all 17 collection/settings Firestore listeners
     * (18 total when paired with currentUserDocListener) to prevent leaks and stale role scopes.
     */
    private fun removeCollectionSyncListeners() {
        synchronized(listenerLock) {
            writingsListener?.remove(); writingsListener = null
            submissionsListener?.remove(); submissionsListener = null
            paymentsListener?.remove(); paymentsListener = null
            noticesListener?.remove(); noticesListener = null
            authorsListener?.remove(); authorsListener = null
            featuredAuthorsListener?.remove(); featuredAuthorsListener = null
            featuredLiteratureListener?.remove(); featuredLiteratureListener = null
            usersListener?.remove(); usersListener = null
            ebooksListener?.remove(); ebooksListener = null
            tutorialsListener?.remove(); tutorialsListener = null
            announcementsListener?.remove(); announcementsListener = null
            membershipPlansListener?.remove(); membershipPlansListener = null
            settingsMembershipListener?.remove(); settingsMembershipListener = null
            submittedLiteraturesListener?.remove(); submittedLiteraturesListener = null
            promotionalBannersListener?.remove(); promotionalBannersListener = null
            categoriesConfigListener?.remove(); categoriesConfigListener = null
            phonePeQrConfigListener?.remove(); phonePeQrConfigListener = null
        }
    }

    /**
     * C02: Clears private user-scoped Room cache on logout or account switch while
     * preserving public approved literature and all unsynced/local-only invoices.
     */
    private suspend fun clearPrivateLocalCache(nextActiveUid: String) {
        try {
            db.withTransaction {
                userDao.clearAllUsers()
                paymentDao.clearAllPayments()
                notificationDao.clearAllNotifications()
                adminActionDao.clearAllActions()
                writingDao.clearNonApprovedWritings()
                writingDao.clearAllBookmarks()
                invoiceDao.clearSyncedInvoicesForOtherUsers(nextActiveUid)
            }
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "clearPrivateLocalCache warning: ${e.message}")
        }
        _hasClaimedFreeTrial.value = false
        _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ELIGIBLE
        _isEmailVerified.value = false
        _userLikedWritingIds.value = emptySet()
    }

    // Real-time Firestore Sync Engine (C02: Auth-State & Role-Scoped Queries)
    fun startFirestoreSyncListeners(forceRestart: Boolean = false) {
        try {
            if (!ensureFirebaseInitialized()) {
                android.util.Log.w("LiteratureRepository", "NOTICE_FIREBASE_PROJECT: FirebaseApp not initialized; Firestore listeners deferred.")
                return
            }

            val fbApp = com.google.firebase.FirebaseApp.getInstance()
            val fbOptions = fbApp.options
            android.util.Log.d("LiteratureRepository", "NOTICE_FIREBASE_PROJECT: projectId=${fbOptions.projectId}, projectNumber=${fbOptions.gcmSenderId}, applicationId=${fbOptions.applicationId}")

            val fbUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
            val authUid = fbUser?.takeIf { !it.isAnonymous }?.uid.orEmpty()
            val activeUser = _currentUser.value
            val isAdminScope = authUid.isNotBlank() && (
                (activeUser?.isAdminUser() == true) ||
                    fbUser?.email.equals(DeveloperInfo.EMAIL, ignoreCase = true)
            )
            val scopeKey = "$authUid|$isAdminScope"
            val fs: FirebaseFirestore
            synchronized(listenerLock) {
                if (!forceRestart && lastListenerScopeKey == scopeKey && writingsListener != null) {
                    return
                }
                lastListenerScopeKey = scopeKey
                removeCollectionSyncListeners()
                fs = FirebaseFirestore.getInstance()
            }

            // 1. Writings Listener (Publicly readable writings collection)
            val newWritingsListener = fs.collection("writings")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (change in snapshot.documentChanges) {
                                if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                                    writingDao.deleteWritingById(change.document.id)
                                }
                            }

                            val writingList = mutableListOf<Writing>()
                            for (doc in snapshot.documents) {
                                try {
                                    val id = doc.id
                                    val title = doc.safeString("title")
                                    val category = doc.safeString("category", "কবিতা")
                                    val content = doc.safeString("content")
                                    val authorName = doc.safeString("authorName")
                                    val authorEmail = doc.safeString("authorEmail")
                                    val authorPhone = doc.safeString("authorPhone")
                                    val authorLocation = doc.safeString("authorLocation")
                                    val authorBio = doc.safeString("authorBio")
                                    val rawAuthorPhotoUrl = doc.safeStringOrNull("authorPhotoUrl")
                                        ?: doc.safeStringOrNull("profilePhotoUrl")
                                        ?: doc.safeStringOrNull("authorImageUrl")
                                        ?: ""
                                    val bannerImageUrl = doc.safeString("bannerImageUrl")
                                    val coverPhotoUrl = doc.safeString("coverPhotoUrl")
                                    val authorId = doc.safeStringOrNull("authorId")
                                        ?: doc.safeStringOrNull("userId")
                                        ?: doc.safeStringOrNull("uid")
                                        ?: doc.safeStringOrNull("authorUid")
                                        ?: ""

                                    val rawStatus = doc.safeString("status")
                                    val isApproved = doc.safeBooleanOrNull("isApproved") ?: false
                                    val isPublished = doc.safeBooleanOrNull("isPublished") ?: false

                                    val status = when {
                                        rawStatus.equals("approved", ignoreCase = true) ||
                                        rawStatus.equals("published", ignoreCase = true) ||
                                        isApproved || isPublished -> Writing.STATUS_APPROVED
                                        rawStatus.equals("rejected", ignoreCase = true) -> Writing.STATUS_REJECTED
                                        rawStatus.equals("correction_required", ignoreCase = true) -> Writing.STATUS_CORRECTION
                                        else -> Writing.STATUS_PENDING
                                    }

                                    val submitDate = doc.safeLongOrNull("submitDate") ?: doc.safeLongOrNull("createdAt") ?: System.currentTimeMillis()
                                    val approvalDate = doc.safeLongOrNull("approvalDate") ?: doc.safeLongOrNull("publishedAt")
                                    val reviewNotes = doc.safeString("reviewNotes")
                                    val views = doc.safeLongOrNull("views")?.toInt() ?: 0
                                    val likes = doc.safeLongOrNull("likes")?.toInt() ?: 0
                                    val commentCount = doc.safeLongOrNull("commentCount")?.toInt() ?: 0
                                    val isFeatured = doc.safeBooleanOrNull("isFeatured") ?: false
                                    val isTrending = doc.safeBooleanOrNull("isTrending") ?: false
                                    val transactionId = doc.safeString("transactionId")
                                    val paymentScreenshotUrl = doc.safeString("paymentScreenshotUrl")
                                    val paymentAmount = doc.safeDoubleOrNull("paymentAmount") ?: 0.0

                                    val existingLocal = writingDao.getWritingByIdDirect(id)
                                    val isBookmarked = existingLocal?.isBookmarked ?: false
                                    val isOfflineSaved = existingLocal?.isOfflineSaved ?: false
                                    val cleanRawPhoto = rawAuthorPhotoUrl.trim()
                                    val cleanLocalPhoto = existingLocal?.authorPhotoUrl?.trim().orEmpty()
                                    val authorUser = if (authorId.isNotBlank()) userDao.getUserByIdDirect(authorId) else if (authorEmail.isNotBlank()) userDao.getUserByEmailDirect(authorEmail) else null
                                    val userCloudPhoto = authorUser?.photoUrl?.trim().orEmpty()

                                    val resolvedAuthorPhoto = when {
                                        userCloudPhoto.startsWith("http://") || userCloudPhoto.startsWith("https://") -> userCloudPhoto
                                        cleanRawPhoto.startsWith("http://") || cleanRawPhoto.startsWith("https://") -> cleanRawPhoto
                                        cleanLocalPhoto.startsWith("http://") || cleanLocalPhoto.startsWith("https://") -> cleanLocalPhoto
                                        else -> ""
                                    }
                                    val effectiveAuthorPhoto = if (resolvedAuthorPhoto.startsWith("http://") || resolvedAuthorPhoto.startsWith("https://")) resolvedAuthorPhoto else ""
                                    val effectiveCoverPhoto = LiteratureCategories.resolveWritingPosterUrl(
                                        bannerImageUrl = bannerImageUrl,
                                        coverPhotoUrl = coverPhotoUrl,
                                        localCoverPhotoUrl = existingLocal?.coverPhotoUrl
                                    )

                                    val writing = Writing(
                                        id = id,
                                        title = title,
                                        category = category,
                                        content = content,
                                        authorName = authorName,
                                        authorEmail = authorEmail,
                                        authorPhone = authorPhone,
                                        authorLocation = authorLocation,
                                        authorBio = authorBio,
                                        authorPhotoUrl = effectiveAuthorPhoto,
                                        coverPhotoUrl = effectiveCoverPhoto,
                                        status = status,
                                        submitDate = submitDate,
                                        approvalDate = approvalDate,
                                        reviewNotes = reviewNotes,
                                        views = views,
                                        likes = likes,
                                        isFeatured = isFeatured,
                                        isTrending = isTrending,
                                        isBookmarked = isBookmarked,
                                        isOfflineSaved = isOfflineSaved,
                                        transactionId = transactionId,
                                        paymentScreenshotUrl = paymentScreenshotUrl,
                                        paymentAmount = paymentAmount,
                                        authorId = authorId,
                                        commentCount = commentCount
                                    )
                                    writingList.add(writing)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed writing doc ${doc.id}: ${docEx.message}")
                                }
                            }
                            if (writingList.isNotEmpty()) {
                                writingDao.insertWritings(writingList)
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }
            synchronized(listenerLock) {
                writingsListener = newWritingsListener
            }

            // 2. Notices Listener (Syncs Banners/Notices across devices in real-time)
            noticesListener?.remove()
            android.util.Log.d("LiteratureRepository", "NOTICE_LISTENER_ATTACHED: attaching real-time listener to Firestore collection 'notices'")
            noticesListener = fs.collection("notices")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("LiteratureRepository", "NOTICE_SYNC_WARNING: errorCode=${error.code}, errorMessage=${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null) {
                        android.util.Log.w("LiteratureRepository", "NOTICE_LISTENER_EVENT: documentCount=0, documentIds=[], snapshot is null")
                        return@addSnapshotListener
                    }

                    val docIds = snapshot.documents.map { it.id }
                    android.util.Log.d("LiteratureRepository", "NOTICE_LISTENER_EVENT: documentCount=${snapshot.documents.size}, documentIds=$docIds")

                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val bannerList = mutableListOf<AppBanner>()

                            // Handle document changes for explicit removals from Firestore
                            for (change in snapshot.documentChanges) {
                                if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                                    val removedId = change.document.id
                                    appBannerDao.deleteBannerById(removedId)
                                    android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: deleted notice $removedId via REMOVED event")
                                }
                            }

                            for (doc in snapshot.documents) {
                                val id = doc.id

                                val title = doc.getString("title") 
                                    ?: doc.getString("name") 
                                    ?: ""
                                val content = doc.getString("content") 
                                    ?: doc.getString("description")
                                    ?: doc.getString("message") 
                                    ?: doc.getString("details") 
                                    ?: ""
                                val imageUrl = doc.getString("imageUrl") 
                                    ?: doc.getString("image") 
                                    ?: ""

                                val dateVal = doc.get("date") ?: doc.get("createdAt") ?: doc.get("timestamp")
                                val date = when (dateVal) {
                                    is Number -> dateVal.toLong()
                                    is com.google.firebase.Timestamp -> dateVal.seconds * 1000
                                    is String -> dateVal.toLongOrNull() ?: System.currentTimeMillis()
                                    else -> System.currentTimeMillis()
                                }

                                val expiresAtVal = doc.get("expiresAt")
                                val expiresAt = when (expiresAtVal) {
                                    is Number -> expiresAtVal.toLong()
                                    is com.google.firebase.Timestamp -> expiresAtVal.seconds * 1000
                                    is String -> expiresAtVal.toLongOrNull() ?: 0L
                                    else -> 0L
                                }

                                val statusStr = doc.getString("status")
                                val isActiveVal = doc.get("isActive") ?: doc.get("isPublished") ?: doc.get("active")
                                val isActive = when {
                                    statusStr != null -> statusStr.equals("published", ignoreCase = true)
                                    isActiveVal is Boolean -> isActiveVal
                                    isActiveVal is String -> isActiveVal.equals("true", ignoreCase = true) || isActiveVal.equals("published", ignoreCase = true)
                                    isActiveVal is Number -> isActiveVal.toInt() != 0
                                    else -> true
                                }

                                val createdBy = doc.getString("createdBy") 
                                    ?: doc.getString("authorEmail")
                                    ?: doc.getString("author") 
                                    ?: doc.getString("admin") 
                                    ?: "Admin"

                                android.util.Log.d("LiteratureRepository", "NOTICE_LISTENER_EVENT: docId=$id, title='$title', statusStr=$statusStr, isActive=$isActive")

                                if (title.isNotBlank() || content.isNotBlank()) {
                                    val banner = AppBanner(
                                        id = id,
                                        title = title,
                                        content = content,
                                        imageUrl = imageUrl,
                                        date = date,
                                        expiresAt = expiresAt,
                                        isActive = isActive,
                                        createdBy = createdBy
                                    )
                                    bannerList.add(banner)
                                }
                            }

                            if (bannerList.isNotEmpty()) {
                                for (b in bannerList) {
                                    android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: documentId=${b.id}, title='${b.title}', isActive=${b.isActive}")
                                }
                                appBannerDao.insertBanners(bannerList)
                                // Clean up initial placeholder banner once real notices are received
                                appBannerDao.deleteBannerById("init_welcome_banner")
                                android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: synced ${bannerList.size} notices from Firestore to Room DB")
                            }
                            // ZERO REGRESSION: NEVER delete existing notices with deleteAllBanners() or blind deleteBannersNotIn.
                            // Local room notices remain intact across cold starts and offline sessions.
                        } catch (e: Exception) {
                            android.util.Log.w("LiteratureRepository", "NOTICE_SYNC_WARNING: error processing notices snapshot: ${e.message}")
                        }
                    }
                }

            // 3. Authors Collection Realtime Listener (Single Source of Truth for Selected Writers)
            authorsListener?.remove()
            authorsListener = fs.collection("authors")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("LiteratureRepository", "AUTHOR_SYNC_ERROR: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener

                    if (snapshot.isEmpty) {
                        // Bootstrap migration: If authors collection is empty on legacy database, pull from featured_authors once
                        fs.collection("featured_authors").get().addOnSuccessListener { legacySnap ->
                            if (!legacySnap.isEmpty) {
                                for (legacyDoc in legacySnap.documents) {
                                    val data = legacyDoc.data
                                    if (data != null) {
                                        fs.collection("authors").document(legacyDoc.id).set(data, SetOptions.merge())
                                    }
                                }
                            }
                        }
                        return@addSnapshotListener
                    }

                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (doc in snapshot.documents) {
                                val id = doc.id
                                val name = doc.getString("name") ?: ""
                                var photoUrl = doc.getString("photoUrl") 
                                    ?: doc.getString("imageUrl") 
                                    ?: doc.getString("photo") 
                                    ?: ""
                                // Strictly reject local device paths
                                if (photoUrl.startsWith("/data/") || photoUrl.startsWith("content:") || photoUrl.startsWith("file:")) {
                                    photoUrl = ""
                                }
                                val shortBio = doc.getString("shortBio") 
                                    ?: doc.getString("bio") 
                                    ?: ""
                                val isActive = doc.getBoolean("isActive") ?: true
                                val displayOrder = doc.getLong("displayOrder")?.toInt() ?: 0
                                val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()

                                val author = com.example.data.model.FeaturedAuthor(
                                    id = id,
                                    name = name,
                                    photoUrl = photoUrl,
                                    shortBio = shortBio,
                                    isActive = isActive,
                                    displayOrder = displayOrder,
                                    createdAt = createdAt
                                )
                                featuredAuthorDao.insertAuthor(author)
                                android.util.Log.d("LiteratureRepository", "AUTHOR_REALTIME_SYNC: Synced author '${author.name}', photoUrl='$photoUrl'")
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("LiteratureRepository", "AUTHOR_SYNC_PROCESSING_ERROR: ${e.message}")
                        }
                    }
                }

            // Remove legacy conflicting listener registration
            featuredAuthorsListener?.remove()
            featuredAuthorsListener = null

            // 4. Featured Literature Listener
            featuredLiteratureListener?.remove()
            featuredLiteratureListener = fs.collection("featured_literature")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (doc in snapshot.documents) {
                                val lit = com.example.data.model.FeaturedLiterature(
                                    id = doc.id,
                                    authorId = doc.getString("authorId") ?: "",
                                    authorName = doc.getString("authorName") ?: "",
                                    title = doc.getString("title") ?: "",
                                    type = doc.getString("type") ?: "কবিতা",
                                    content = doc.getString("content") ?: "",
                                    excerpt = doc.getString("excerpt") ?: "",
                                    coverImageUrl = doc.getString("coverImageUrl") ?: "",
                                    isActive = doc.getBoolean("isActive") ?: true,
                                    displayOrder = doc.getLong("displayOrder")?.toInt() ?: 0,
                                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                                )
                                featuredLiteratureDao.insertLiterature(lit)
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 5. Users Listener (C02: Strictly Admin-only to match firestore.rules; non-admins use currentUserDocListener)
            usersListener?.remove()
            usersListener = if (isAdminScope) {
                fs.collection("users")
                    .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (doc in snapshot.documents) {
                                try {
                                    val rawProfileImageBase64 = doc.safeString("profileImageBase64").trim()
                                    val rawPhotoUrl = doc.safeStringOrNull("photoUrl")
                                        ?: doc.safeStringOrNull("profileImageUrl")
                                        ?: doc.safeStringOrNull("profilePhotoUrl")
                                        ?: doc.safeStringOrNull("imageUrl")
                                        ?: doc.safeStringOrNull("photo")
                                        ?: ""
                                    val cleanPhotoUrl = if (rawPhotoUrl.startsWith("http://") || rawPhotoUrl.startsWith("https://")) rawPhotoUrl.trim() else ""
                                    val docEmail = doc.safeString("email")
                                    val isPrimaryEmail = docEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)
                                    val explicitRole = doc.safeStringOrNull("role")?.takeIf { it.isNotBlank() }
                                    val isExplicitUserRole = !isPrimaryEmail && explicitRole != null && explicitRole.equals(User.ROLE_USER, ignoreCase = true)
                                    val isDocAdminFlag = !isExplicitUserRole && (doc.safeBooleanOrNull("isAdmin") == true || doc.safeBooleanOrNull("isSuperAdmin") == true)
                                    val rawRole = if (isPrimaryEmail) {
                                        User.ROLE_ADMIN
                                    } else {
                                        explicitRole ?: (if (isDocAdminFlag) User.ROLE_ADMIN else User.ROLE_USER)
                                    }
                                    val user = User(
                                        id = doc.id,
                                        email = docEmail,
                                        name = doc.safeStringOrNull("name") ?: doc.safeStringOrNull("displayName") ?: "",
                                        penName = doc.safeString("penName"),
                                        role = rawRole,
                                        phone = doc.safeString("phone"),
                                        bio = doc.safeString("bio"),
                                        photoUrl = cleanPhotoUrl,
                                        profileImageBase64 = rawProfileImageBase64,
                                        location = doc.safeString("location"),
                                        address = doc.safeString("address"),
                                        district = doc.safeString("district"),
                                        state = doc.safeString("state"),
                                        country = doc.safeString("country", "বাংলাদেশ"),
                                        writerBio = doc.safeString("writerBio"),
                                        aboutMe = doc.safeString("aboutMe"),
                                        isSuperAdmin = if (isExplicitUserRole) false else ((doc.safeBooleanOrNull("isSuperAdmin") ?: false) || isPrimaryEmail),
                                        isDisabled = doc.safeBooleanOrNull("isDisabled") ?: false,
                                        isVerifiedMember = doc.safeBooleanOrNull("isVerifiedMember") ?: false,
                                        subscriptionValidUntil = doc.safeLongOrNull("subscriptionValidUntil") ?: 0L,
                                        hasPaidRegistration = doc.safeBooleanOrNull("hasPaidRegistration") ?: false,
                                        lastVoluntaryPaymentDate = doc.safeLongOrNull("lastVoluntaryPaymentDate"),
                                        activePlanId = doc.safeString("activePlanId"),
                                        activePlanName = doc.safeString("activePlanName"),
                                        membershipStartAt = doc.safeLongOrNull("membershipStartAt") ?: 0L,
                                        membershipExpiresAt = doc.safeLongOrNull("membershipExpiresAt") ?: 0L,
                                        activePaymentId = doc.safeString("activePaymentId"),
                                        membershipStatus = doc.safeString("membershipStatus"),
                                        createdAt = doc.safeLongOrNull("createdAt") ?: System.currentTimeMillis()
                                    ).withEnforcedAdminLifetime()
                                    userDao.insertUser(user)
                                    if (cleanPhotoUrl.isNotBlank()) {
                                        writingDao.updateAuthorPhotoForUser(user.id, user.email, cleanPhotoUrl)
                                    }
                                    if (_currentUser.value?.id == user.id || _currentUser.value?.email.equals(user.email, ignoreCase = true)) {
                                        _currentUser.value = user
                                    }
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed user doc ${doc.id}: ${docEx.message}")
                                }
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }
            } else {
                null
            }

            // 6. Submissions Listener (C02: Admin reads all, authenticated non-admin reads own userId, guest skips)
            submissionsListener?.remove()
            submissionsListener = when {
                isAdminScope -> fs.collection("submissions")
                authUid.isNotBlank() -> fs.collection("submissions").whereEqualTo("userId", authUid)
                else -> null
            }?.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (change in snapshot.documentChanges) {
                                if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                                    writingDao.deleteWritingById(change.document.id)
                                }
                            }

                            val writingList = mutableListOf<Writing>()
                            for (doc in snapshot.documents) {
                                try {
                                    val id = doc.id
                                    val title = doc.safeString("title")
                                    val category = doc.safeString("category", "কবিতা")
                                    val content = doc.safeString("content")
                                    val authorName = doc.safeString("authorName")
                                    val authorEmail = doc.safeString("authorEmail")
                                    val authorPhone = doc.safeString("authorPhone")
                                    val authorLocation = doc.safeString("authorLocation")
                                    val authorBio = doc.safeString("authorBio")
                                    val rawAuthorPhotoUrl = doc.safeStringOrNull("authorPhotoUrl")
                                        ?: doc.safeStringOrNull("profilePhotoUrl")
                                        ?: doc.safeStringOrNull("authorImageUrl")
                                        ?: ""
                                    val bannerImageUrl = doc.safeString("bannerImageUrl")
                                    val coverPhotoUrl = doc.safeString("coverPhotoUrl")
                                    val authorId = doc.safeStringOrNull("authorId")
                                        ?: doc.safeStringOrNull("userId")
                                        ?: doc.safeStringOrNull("uid")
                                        ?: doc.safeStringOrNull("authorUid")
                                        ?: ""
                                    val rawStatus = doc.safeString("status")
                                    val isApproved = doc.safeBooleanOrNull("isApproved") ?: false
                                    val isPublished = doc.safeBooleanOrNull("isPublished") ?: false
                                    val status = when {
                                        rawStatus.equals("approved", ignoreCase = true) || isApproved || isPublished -> Writing.STATUS_APPROVED
                                        rawStatus.equals("rejected", ignoreCase = true) -> Writing.STATUS_REJECTED
                                        rawStatus.equals("correction_required", ignoreCase = true) -> Writing.STATUS_CORRECTION
                                        else -> Writing.STATUS_PENDING
                                    }
                                    val submitDate = doc.safeLongOrNull("submitDate") ?: doc.safeLongOrNull("createdAt") ?: System.currentTimeMillis()
                                    val approvalDate = doc.safeLongOrNull("approvalDate")
                                    val reviewNotes = doc.safeString("reviewNotes")
                                    val views = doc.safeLongOrNull("views")?.toInt() ?: 0
                                    val likes = doc.safeLongOrNull("likes")?.toInt() ?: 0
                                    val commentCount = doc.safeLongOrNull("commentCount")?.toInt() ?: 0
                                    val transactionId = doc.safeStringOrNull("transactionId") ?: doc.safeStringOrNull("paymentReference") ?: doc.safeStringOrNull("utrRef") ?: ""
                                    val paymentScreenshotUrl = doc.safeString("paymentScreenshotUrl")
                                    val paymentAmount = doc.safeDoubleOrNull("paymentAmount") ?: 0.0

                                    val existingLocal = writingDao.getWritingByIdDirect(id)
                                    val isBookmarked = existingLocal?.isBookmarked ?: false
                                    val isOfflineSaved = existingLocal?.isOfflineSaved ?: false
                                    val cleanRawPhoto = rawAuthorPhotoUrl.trim()
                                    val cleanLocalPhoto = existingLocal?.authorPhotoUrl?.trim().orEmpty()
                                    val authorUser = if (authorId.isNotBlank()) userDao.getUserByIdDirect(authorId) else if (authorEmail.isNotBlank()) userDao.getUserByEmailDirect(authorEmail) else null
                                    val userCloudPhoto = authorUser?.photoUrl?.trim().orEmpty()

                                    val resolvedAuthorPhoto = when {
                                        userCloudPhoto.startsWith("http://") || userCloudPhoto.startsWith("https://") -> userCloudPhoto
                                        cleanRawPhoto.startsWith("http://") || cleanRawPhoto.startsWith("https://") -> cleanRawPhoto
                                        cleanLocalPhoto.startsWith("http://") || cleanLocalPhoto.startsWith("https://") -> cleanLocalPhoto
                                        else -> ""
                                    }
                                    val effectiveAuthorPhoto = if (resolvedAuthorPhoto.startsWith("http://") || resolvedAuthorPhoto.startsWith("https://")) resolvedAuthorPhoto else ""
                                    val effectiveCoverPhoto = LiteratureCategories.resolveWritingPosterUrl(
                                        bannerImageUrl = bannerImageUrl,
                                        coverPhotoUrl = coverPhotoUrl,
                                        localCoverPhotoUrl = existingLocal?.coverPhotoUrl
                                    )

                                    val writing = Writing(
                                        id = id,
                                        title = title,
                                        category = category,
                                        content = content,
                                        authorName = authorName,
                                        authorEmail = authorEmail,
                                        authorPhone = authorPhone,
                                        authorLocation = authorLocation,
                                        authorBio = authorBio,
                                        authorPhotoUrl = effectiveAuthorPhoto,
                                        coverPhotoUrl = effectiveCoverPhoto,
                                        status = status,
                                        submitDate = submitDate,
                                        approvalDate = approvalDate,
                                        reviewNotes = reviewNotes,
                                        views = maxOf(existingLocal?.views ?: 0, views),
                                        likes = existingLocal?.likes ?: likes,
                                        isFeatured = existingLocal?.isFeatured ?: false,
                                        isTrending = existingLocal?.isTrending ?: false,
                                        isBookmarked = isBookmarked,
                                        isOfflineSaved = isOfflineSaved,
                                        transactionId = transactionId,
                                        paymentScreenshotUrl = paymentScreenshotUrl,
                                        paymentAmount = paymentAmount,
                                        authorId = authorId,
                                        commentCount = existingLocal?.commentCount ?: commentCount
                                    )
                                    writingList.add(writing)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed submission doc ${doc.id}: ${docEx.message}")
                                }
                            }
                            if (writingList.isNotEmpty()) {
                                writingDao.insertWritings(writingList)
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 7. Payments Listener (C02: Admin reads all, authenticated non-admin reads own userId, guest skips)
            paymentsListener?.remove()
            paymentsListener = when {
                isAdminScope -> fs.collection("payments")
                authUid.isNotBlank() -> fs.collection("payments").whereEqualTo("userId", authUid)
                else -> null
            }?.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val payList = mutableListOf<Payment>()
                            for (doc in snapshot.documents) {
                                try {
                                    val pay = Payment(
                                        id = doc.id,
                                        userId = doc.safeString("userId"),
                                        userName = doc.safeString("userName"),
                                        userEmail = doc.safeString("userEmail"),
                                        userPhone = doc.safeString("userPhone"),
                                        amount = doc.safeDoubleOrNull("amount") ?: 0.0,
                                        date = doc.safeLongOrNull("date") ?: System.currentTimeMillis(),
                                        utrRef = doc.safeStringOrNull("utrRef") ?: doc.safeStringOrNull("transactionId") ?: "",
                                        note = doc.safeString("note"),
                                        screenshotUrl = doc.safeString("screenshotUrl"),
                                        writingId = doc.safeString("writingId"),
                                        paymentType = doc.safeString("paymentType", Payment.TYPE_REGISTRATION),
                                        status = doc.safeString("status", Payment.STATUS_PENDING),
                                        senderName = doc.safeString("senderName"),
                                        senderMobileOrUpi = doc.safeString("senderMobileOrUpi"),
                                        isThirdPartyPayment = doc.safeBooleanOrNull("isThirdPartyPayment") ?: false,
                                        paymentDate = doc.safeString("paymentDate"),
                                        paymentTime = doc.safeString("paymentTime"),
                                        adminMessage = doc.safeString("adminMessage"),
                                        verifiedByAdminId = doc.safeStringOrNull("verifiedByAdminId"),
                                        verificationDate = doc.safeLongOrNull("verificationDate"),
                                        planId = doc.safeString("planId"),
                                        planName = doc.safeString("planName"),
                                        planDurationMonths = doc.safeLongOrNull("planDurationMonths")?.toInt() ?: 1,
                                        planDurationDays = doc.safeLongOrNull("planDurationDays")?.toInt() ?: 30,
                                        membershipStartAt = doc.safeLongOrNull("membershipStartAt") ?: 0L,
                                        membershipExpiresAt = doc.safeLongOrNull("membershipExpiresAt") ?: 0L
                                    ).withPaymentMethod(
                                        method = doc.safeString("paymentMethod", Payment.METHOD_EXISTING),
                                        orderRef = doc.safeString("orderReference")
                                    )
                                    payList.add(pay)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed payment doc ${doc.id}: ${docEx.message}")
                                }
                            }
                            if (payList.isNotEmpty()) {
                                paymentDao.insertPayments(payList)
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 8. Ebooks Listener (C02: Admin reads all; non-admin/guest reads published == true)
            ebooksListener?.remove()
            ebooksListener = (if (isAdminScope) {
                fs.collection("ebooks")
            } else {
                fs.collection("ebooks").whereEqualTo("published", true)
            }).addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val list = snapshot.documents.mapNotNull { doc ->
                                try {
                                    val data = doc.data ?: return@mapNotNull null
                                    Ebook.fromMap(doc.id, data)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed ebook doc ${doc.id}: ${docEx.message}")
                                    null
                                }
                            }.sortedByDescending { it.createdAt }
                            _allEbooks.value = list
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 9. Tutorials Listener (C02: Admin reads all; non-admin/guest reads published == true)
            tutorialsListener?.remove()
            tutorialsListener = (if (isAdminScope) {
                fs.collection("tutorials")
            } else {
                fs.collection("tutorials").whereEqualTo("published", true)
            }).addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val list = snapshot.documents.mapNotNull { doc ->
                                try {
                                    val data = doc.data ?: return@mapNotNull null
                                    Tutorial.fromMap(doc.id, data)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed tutorial doc ${doc.id}: ${docEx.message}")
                                    null
                                }
                            }.sortedWith(compareBy<Tutorial> { it.displayOrder }.thenByDescending { it.createdAt })
                            _allTutorials.value = if (list.isNotEmpty()) list else getDefaultTutorials()
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 10. Announcements Listener (syncs all scrolling announcements in real-time from Firestore)
            announcementsListener?.remove()
            announcementsListener = fs.collection("announcements")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val list = snapshot.documents.mapNotNull { doc ->
                                try {
                                    val data = doc.data ?: return@mapNotNull null
                                    Announcement.fromMap(doc.id, data)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed announcement doc ${doc.id}: ${docEx.message}")
                                    null
                                }
                            }.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })
                            _allAnnouncements.value = list
                            saveCachedAnnouncements(list)
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 10b. Promotional Banners Listener (C02: Admin reads all; non-admin/guest reads isActive == true)
            promotionalBannersListener?.remove()
            promotionalBannersListener = (if (isAdminScope) {
                fs.collection("banners")
            } else {
                fs.collection("banners").whereEqualTo("isActive", true)
            }).addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            val list = snapshot.documents.mapNotNull { doc ->
                                try {
                                    val data = doc.data ?: return@mapNotNull null
                                    BannerModel.fromMap(doc.id, data)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed banner doc ${doc.id}: ${docEx.message}")
                                    null
                                }
                            }
                            val sorted = BannerModel.sortAllBannersForAdmin(list)
                            _allPromotionalBanners.value = sorted
                            saveCachedPromotionalBanners(sorted)
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 11. Settings Membership Plans Document Listener (Primary source: settings/membership_plans)
            settingsMembershipListener?.remove()
            settingsMembershipListener = fs.collection("settings").document("membership_plans")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            if (snapshot != null && snapshot.exists() && snapshot.data != null) {
                                val parsed = MembershipPlan.parseSettingsDocument(snapshot.data)
                                _membershipPlansSystemEnabled.value = parsed.systemEnabled
                                if (parsed.plans.isNotEmpty()) {
                                    // Clean up legacy IDs if canonical 5 plans are present
                                    membershipPlanDao.deletePlanById(MembershipPlan.LEGACY_PLAN_1_MONTH)
                                    membershipPlanDao.deletePlanById(MembershipPlan.LEGACY_PLAN_2_MONTHS)
                                    membershipPlanDao.deletePlanById(MembershipPlan.LEGACY_PLAN_1_YEAR)
                                    membershipPlanDao.insertPlans(parsed.plans)
                                }
                            } else if (snapshot != null && !snapshot.exists()) {
                                seedDefaultPlansToFirestore()
                            }
                        } catch (e: Exception) {
                            // Safe offline fallback
                        }
                    }
                }

            // 12. Membership Plans Collection Listener (Secondary compatibility sync)
            membershipPlansListener?.remove()
            membershipPlansListener = fs.collection("membership_plans")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            if (snapshot.isEmpty) {
                                seedDefaultPlansToFirestore()
                            } else {
                                val planList = mutableListOf<MembershipPlan>()
                                for (doc in snapshot.documents) {
                                    try {
                                        // Skip legacy duplicate IDs if standard IDs exist
                                        if (doc.id == MembershipPlan.LEGACY_PLAN_1_MONTH ||
                                            doc.id == MembershipPlan.LEGACY_PLAN_2_MONTHS ||
                                            doc.id == MembershipPlan.LEGACY_PLAN_1_YEAR
                                        ) continue
                                        val priceVal = doc.safeDoubleOrNull("price") ?: 49.0
                                        val monthsVal = doc.safeLongOrNull("durationMonths")?.toInt() ?: 1
                                        if (priceVal > 0.0 && monthsVal > 0) {
                                            val isEnabled = (doc.safeBooleanOrNull("enabled") ?: doc.safeBooleanOrNull("isActive") ?: true) &&
                                                _membershipPlansSystemEnabled.value
                                            val plan = MembershipPlan(
                                                id = doc.id,
                                                name = doc.safeStringOrNull("title") ?: doc.safeStringOrNull("name") ?: "${monthsVal} মাস",
                                                price = priceVal,
                                                durationMonths = monthsVal,
                                                durationDays = doc.safeLongOrNull("durationDays")?.toInt() ?: (monthsVal * 30),
                                                description = doc.safeString("description"),
                                                isActive = isEnabled,
                                                isAvailable = doc.safeBooleanOrNull("isAvailable") ?: isEnabled,
                                                displayOrder = doc.safeLongOrNull("displayOrder")?.toInt() ?: 1,
                                                updatedAt = doc.safeLongOrNull("updatedAt") ?: System.currentTimeMillis()
                                            )
                                            planList.add(plan)
                                        }
                                    } catch (docEx: Exception) {
                                        android.util.Log.w("LiteratureRepository", "Skipping malformed plan doc ${doc.id}: ${docEx.message}")
                                    }
                                }
                                if (planList.isNotEmpty()) {
                                    membershipPlanDao.insertPlans(planList)
                                }
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 13. Submitted Literatures Listener (C02: Admin reads all, authenticated non-admin reads own userId, guest skips)
            submittedLiteraturesListener?.remove()
            submittedLiteraturesListener = when {
                isAdminScope -> fs.collection("submitted_literatures")
                authUid.isNotBlank() -> fs.collection("submitted_literatures").whereEqualTo("userId", authUid)
                else -> null
                }?.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            for (change in snapshot.documentChanges) {
                                if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                                    val removedDoc = change.document
                                    val removedWritingId = removedDoc.safeStringOrNull("writingId") ?: removedDoc.id
                                    writingDao.deleteWritingById(removedWritingId)
                                }
                            }
                            val writingList = mutableListOf<Writing>()
                            for (doc in snapshot.documents) {
                                try {
                                    val id = doc.safeStringOrNull("writingId") ?: doc.id
                                    val title = doc.safeStringOrNull("title") ?: continue
                                    if (title.isBlank()) continue
                                    val category = doc.safeString("category", "কবিতা")
                                    val content = doc.safeString("content")
                                    val authorName = doc.safeString("authorName")
                                    val authorEmail = doc.safeString("authorEmail")
                                    val authorPhone = doc.safeString("authorPhone")
                                    val authorLocation = doc.safeString("authorLocation")
                                    val authorBio = doc.safeString("authorBio")
                                    val authorId = doc.safeStringOrNull("userId") ?: doc.safeStringOrNull("authorId") ?: ""
                                    val rawStatus = doc.safeString("status", "STATUS_PENDING")
                                    val status = when {
                                        rawStatus.equals("approved", ignoreCase = true) || rawStatus.equals("STATUS_APPROVED", ignoreCase = true) -> Writing.STATUS_APPROVED
                                        rawStatus.equals("rejected", ignoreCase = true) || rawStatus.equals("STATUS_REJECTED", ignoreCase = true) -> Writing.STATUS_REJECTED
                                        rawStatus.equals("correction_required", ignoreCase = true) || rawStatus.equals("STATUS_CORRECTION", ignoreCase = true) -> Writing.STATUS_CORRECTION
                                        else -> Writing.STATUS_PENDING
                                    }
                                    val utr = doc.safeStringOrNull("utrNumber") ?: doc.safeStringOrNull("transactionId") ?: ""
                                    val screenshotUrl = doc.safeString("paymentScreenshotUrl")
                                    val amount = doc.safeDoubleOrNull("amount") ?: doc.safeDoubleOrNull("paymentAmount") ?: 0.0
                                    val submitDate = doc.safeLongOrNull("submitDate")
                                        ?: doc.safeLongOrNull("createdAt")
                                        ?: System.currentTimeMillis()
                                    val existingLocal = writingDao.getWritingByIdDirect(id)
                                    val effectiveCoverPhoto = LiteratureCategories.resolveWritingPosterUrl(
                                        bannerImageUrl = doc.safeStringOrNull("bannerImageUrl"),
                                        coverPhotoUrl = doc.safeStringOrNull("coverPhotoUrl"),
                                        localCoverPhotoUrl = existingLocal?.coverPhotoUrl
                                    )
                                    val writing = Writing(
                                        id = id,
                                        title = title,
                                        category = category,
                                        content = content,
                                        authorName = authorName,
                                        authorEmail = authorEmail,
                                        authorPhone = authorPhone,
                                        authorLocation = authorLocation,
                                        authorBio = authorBio,
                                        authorPhotoUrl = existingLocal?.authorPhotoUrl ?: doc.safeString("authorPhotoUrl"),
                                        coverPhotoUrl = effectiveCoverPhoto,
                                        status = status,
                                        submitDate = submitDate,
                                        approvalDate = doc.safeLongOrNull("approvalDate") ?: doc.safeLongOrNull("approvedAt") ?: existingLocal?.approvalDate,
                                        reviewNotes = doc.safeStringOrNull("reviewNotes") ?: existingLocal?.reviewNotes ?: "",
                                        views = existingLocal?.views ?: 0,
                                        likes = existingLocal?.likes ?: 0,
                                        isFeatured = existingLocal?.isFeatured ?: false,
                                        isTrending = existingLocal?.isTrending ?: false,
                                        isBookmarked = existingLocal?.isBookmarked ?: false,
                                        isOfflineSaved = existingLocal?.isOfflineSaved ?: false,
                                        transactionId = utr,
                                        paymentScreenshotUrl = screenshotUrl,
                                        paymentAmount = amount,
                                        authorId = authorId,
                                        commentCount = existingLocal?.commentCount ?: 0
                                    )
                                    writingList.add(writing)
                                } catch (docEx: Exception) {
                                    android.util.Log.w("LiteratureRepository", "Skipping malformed submitted doc ${doc.id}: ${docEx.message}")
                                }
                            }
                            if (writingList.isNotEmpty()) {
                                writingDao.insertWritings(writingList)
                            }
                        } catch (e: Exception) {
                            // Safe fallback
                        }
                    }
                }

            // 14. Categories Configuration Listener ('settings/categories_config')
            categoriesConfigListener?.remove()
            categoriesConfigListener = fs.collection(LiteratureCategories.SETTINGS_COLLECTION)
                .document(LiteratureCategories.CATEGORIES_CONFIG_DOC)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            if (snapshot.exists()) {
                                val rawList = snapshot.get("categories") as? List<*>
                                val parsed = rawList?.mapNotNull { item ->
                                    (item as? Map<*, *>)?.let { LiteratureCategoryItem.fromFirestoreMap(it) }
                                }.orEmpty()
                                val merged = LiteratureCategories.mergeCategories(parsed)
                                _allCategoriesConfig.value = merged
                                cacheCategoriesConfig(merged)
                            } else {
                                _allCategoriesConfig.value = LiteratureCategories.PREDEFINED_CATEGORY_ITEMS
                            }
                        } catch (e: Exception) {
                            // Keep current categories on parse failure
                        }
                    }
                }

            // 15. PhonePe Static QR Configuration Listener ('settings/phonepe_qr_config')
            phonePeQrConfigListener?.remove()
            phonePeQrConfigListener = fs.collection(PhonePeQrConfig.SETTINGS_COLLECTION)
                .document(PhonePeQrConfig.PHONEPE_QR_CONFIG_DOC)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    repositoryScope.launch(Dispatchers.IO) {
                        try {
                            if (snapshot.exists()) {
                                val parsed = PhonePeQrConfig.fromFirestoreMap(snapshot.data)
                                _phonePeQrConfig.value = parsed
                                cachePhonePeQrConfig(parsed)
                            }
                        } catch (e: Exception) {
                            // Keep cached config on parse failure
                        }
                    }
                }
        } catch (e: Exception) {
            // Firestore optional init safety check
        }
    }

    private fun loadCachedPhonePeQrConfig(): PhonePeQrConfig {
        return try {
            val enabled = prefs.getBoolean("phonepe_qr_enabled", true)
            val rawUrl = prefs.getString("phonepe_qr_image_url", "")?.trim().orEmpty()
            val validUrl = if (PhonePeQrConfig.isValidHttpsQrImageUrl(rawUrl)) rawUrl else ""
            val payee = prefs.getString("phonepe_qr_payee_name", PhonePeQrConfig.DEFAULT_PAYEE_DISPLAY_NAME)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: PhonePeQrConfig.DEFAULT_PAYEE_DISPLAY_NAME
            val rawUpi = prefs.getString("phonepe_qr_upi_id", "")?.trim().orEmpty()
            val validUpi = if (PhonePeQrConfig.isValidOptionalUpiId(rawUpi)) rawUpi else ""
            val instructions = prefs.getString("phonepe_qr_instructions_bn", PhonePeQrConfig.DEFAULT_PAYMENT_INSTRUCTIONS_BN)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: PhonePeQrConfig.DEFAULT_PAYMENT_INSTRUCTIONS_BN
            val minAmt = prefs.getFloat("phonepe_qr_min_amount", PhonePeQrConfig.DEFAULT_MIN_AMOUNT.toFloat()).toDouble()
                .takeIf { it > 0.0 } ?: PhonePeQrConfig.DEFAULT_MIN_AMOUNT
            val maxAmt = prefs.getFloat("phonepe_qr_max_amount", PhonePeQrConfig.DEFAULT_MAX_AMOUNT.toFloat()).toDouble()
                .takeIf { it >= minAmt } ?: PhonePeQrConfig.DEFAULT_MAX_AMOUNT
            val updatedAt = prefs.getLong("phonepe_qr_updated_at", 0L)
            val updatedBy = prefs.getString("phonepe_qr_updated_by", "").orEmpty()
            PhonePeQrConfig(
                enabled = enabled,
                qrImageUrl = validUrl,
                payeeDisplayName = payee,
                upiId = validUpi,
                paymentInstructionsBn = instructions,
                minAmount = minAmt,
                maxAmount = maxAmt,
                updatedAt = updatedAt,
                updatedByAdminId = updatedBy
            )
        } catch (e: Exception) {
            PhonePeQrConfig()
        }
    }

    private fun cachePhonePeQrConfig(config: PhonePeQrConfig) {
        try {
            prefs.edit()
                .putBoolean("phonepe_qr_enabled", config.enabled)
                .putString("phonepe_qr_image_url", config.qrImageUrl.trim())
                .putString("phonepe_qr_payee_name", config.payeeDisplayName.trim())
                .putString("phonepe_qr_upi_id", config.upiId.trim())
                .putString("phonepe_qr_instructions_bn", config.paymentInstructionsBn.trim())
                .putFloat("phonepe_qr_min_amount", config.minAmount.toFloat())
                .putFloat("phonepe_qr_max_amount", config.maxAmount.toFloat())
                .putLong("phonepe_qr_updated_at", config.updatedAt)
                .putString("phonepe_qr_updated_by", config.updatedByAdminId)
                .apply()
        } catch (e: Exception) {
            // Safe fallback
        }
    }

    suspend fun updatePhonePeQrConfig(
        config: PhonePeQrConfig,
        adminUserId: String
    ): Result<PhonePeQrConfig> {
        return try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন PhonePe QR সেটিংস পরিবর্তন করতে পারেন।"))
            }

            val urlError = PhonePeQrConfig.validateAdminQrImageUrl(
                rawUrl = config.qrImageUrl,
                allowEmpty = true
            )
            if (urlError != null) {
                return Result.failure(Exception(urlError))
            }

            val upiError = PhonePeQrConfig.validateOptionalUpiId(config.upiId)
            if (upiError != null) {
                return Result.failure(Exception(upiError))
            }

            if (config.minAmount <= 0.0 || config.maxAmount < config.minAmount) {
                return Result.failure(Exception("সর্বনিম্ন ও সর্বোচ্চ পেমেন্টের পরিমাণ সঠিক নয়।"))
            }

            val now = System.currentTimeMillis()
            val sanitized = PhonePeQrConfig(
                enabled = config.enabled,
                qrImageUrl = config.qrImageUrl.trim(),
                payeeDisplayName = config.payeeDisplayName.trim().ifBlank { PhonePeQrConfig.DEFAULT_PAYEE_DISPLAY_NAME },
                upiId = config.upiId.trim(),
                paymentInstructionsBn = config.paymentInstructionsBn.trim().ifBlank { PhonePeQrConfig.DEFAULT_PAYMENT_INSTRUCTIONS_BN },
                minAmount = config.minAmount,
                maxAmount = config.maxAmount,
                updatedAt = now,
                updatedByAdminId = admin.id,
                dynamicQrEnabled = false,
                merchantIntegrationStatus = PhonePeQrConfig.MERCHANT_STATUS_NOT_CONFIGURED,
                paymentVerificationMode = PhonePeQrConfig.VERIFICATION_MODE_MANUAL,
                dynamicIntegrationStatus = PhonePeQrConfig.INTEGRATION_STATUS_PENDING
            )

            _phonePeQrConfig.value = sanitized
            cachePhonePeQrConfig(sanitized)

            try {
                FirebaseFirestore.getInstance()
                    .collection(PhonePeQrConfig.SETTINGS_COLLECTION)
                    .document(PhonePeQrConfig.PHONEPE_QR_CONFIG_DOC)
                    .set(sanitized.toFirestoreMap(), SetOptions.merge())
            } catch (e: Exception) {
                // Local cache updated
            }

            logAdminAction(
                admin = admin,
                actionType = "update_phonepe_qr_config",
                targetId = PhonePeQrConfig.PHONEPE_QR_CONFIG_DOC,
                targetType = "settings",
                details = "PhonePe QR কনফিগারেশন আপডেট: সক্রিয়=${sanitized.enabled}, প্রাপক=${sanitized.payeeDisplayName}"
            )

            Result.success(sanitized)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Reading Font Preferences
    private val _fontSizeSp = MutableStateFlow(prefs.getInt("app_font_size_sp", 18))
    val fontSizeSp: StateFlow<Int> = _fontSizeSp.asStateFlow()

    private val _selectedBengaliFont = MutableStateFlow(
        com.example.ui.theme.BengaliFont.fromId(
            prefs.getString("app_bengali_font_v2_id", com.example.ui.theme.BengaliFont.DEFAULT.id)
        )
    )
    val selectedBengaliFont: StateFlow<com.example.ui.theme.BengaliFont> = _selectedBengaliFont.asStateFlow()

    fun setFontSize(sizeSp: Int) {
        _fontSizeSp.value = sizeSp
        prefs.edit().putInt("app_font_size_sp", sizeSp).apply()
    }

    fun setBengaliFont(font: com.example.ui.theme.BengaliFont) {
        _selectedBengaliFont.value = font
        prefs.edit()
            .putString("app_bengali_font_v2_id", font.id)
            .putString("app_bengali_font_id", font.id)
            .apply()
    }

    // Public Writings Streams
    val approvedWritings: Flow<List<Writing>> = writingDao.getAllApprovedWritings()
    val savedWritings: Flow<List<Writing>> = writingDao.getSavedWritings()
    val pendingWritings: Flow<List<Writing>> = writingDao.getWritingsByStatus(Writing.STATUS_PENDING)
    val rejectedWritings: Flow<List<Writing>> = writingDao.getWritingsByStatus(Writing.STATUS_REJECTED)
    val correctionWritings: Flow<List<Writing>> = writingDao.getWritingsByStatus(Writing.STATUS_CORRECTION)
    val activeBanners: Flow<List<AppBanner>> = appBannerDao.getActiveBanners()
    val allBanners: Flow<List<AppBanner>> = appBannerDao.getAllBanners()
    val allAdminActions: Flow<List<AdminAction>> = adminActionDao.getAllActions()

    // Admin & Stats Flows
    val allUsers: Flow<List<User>> = userDao.getAllUsers()
    val allAdmins: Flow<List<User>> = userDao.getAdmins()
    val adminCount: Flow<Int> = userDao.getAdminCount()
    val totalUsersCount: Flow<Int> = userDao.getTotalUsersCount()
    val totalWritingsCount: Flow<Int> = writingDao.getTotalCount()
    val pendingWritingsCount: Flow<Int> = writingDao.getCountByStatus(Writing.STATUS_PENDING)
    val approvedWritingsCount: Flow<Int> = writingDao.getCountByStatus(Writing.STATUS_APPROVED)
    val rejectedWritingsCount: Flow<Int> = writingDao.getCountByStatus(Writing.STATUS_REJECTED)
    val pendingPaymentsCount: Flow<Int> = paymentDao.getPendingPaymentsCount()
    val verifiedPaymentsCount: Flow<Int> = paymentDao.getVerifiedPaymentsCount()
    val rejectedPaymentsCount: Flow<Int> = paymentDao.getRejectedPaymentsCount()
    val allPayments: Flow<List<Payment>> = paymentDao.getAllPayments()

    // C05: Returns only a genuinely authenticated non-anonymous Firebase Auth UID (no default password or anonymous fallback)
    private fun ensureFirebaseAuth(): String? {
        return try {
            if (!ensureFirebaseInitialized()) {
                android.util.Log.w("LiteratureRepository", "ensureFirebaseAuth: FirebaseApp could not be initialized")
                return null
            }
            val currentUser = FirebaseAuth.getInstance().currentUser
            currentUser?.takeIf { !it.isAnonymous }?.uid
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "ensureFirebaseAuth error: ${e.message}", e)
            null
        }
    }

    /**
     * C05 Cloud-First User Profile Hydration:
     * Reads `users/{uid}` from Firestore FIRST so existing UID, Role, Admin status,
     * Membership, and Payment history are never overwritten with empty defaults.
     */
    private suspend fun hydrateAndActivateAuthenticatedUser(
        fbAuth: FirebaseAuth,
        authUser: com.google.firebase.auth.FirebaseUser,
        fallbackEmail: String
    ): Result<User> {
        val canonicalUserId = authUser.uid
        val trimmedEmail = (authUser.email?.takeIf { it.isNotBlank() } ?: fallbackEmail).trim()
        val isAdminEmail = trimmedEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)
        sessionGeneration += 1L

        return sessionMutex.withLock {
            // C02: Isolate previous account's private Room cache when switching accounts
            val previousUid = _currentUser.value?.id.orEmpty()
            if (previousUid.isNotBlank() && previousUid != canonicalUserId) {
                clearPrivateLocalCache(canonicalUserId)
            }

        val existingLocal = userDao.getUserByIdDirect(canonicalUserId)
        val fs = FirebaseFirestore.getInstance()
        val cloudSnap = try {
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("users").document(canonicalUserId).get(),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "Cloud-first user fetch warning: ${e.message}")
            null
        }

        val userToLogin = if (cloudSnap != null && cloudSnap.exists()) {
            parseUserFromDocumentSnapshot(
                snap = cloudSnap,
                existing = existingLocal,
                fallbackEmail = trimmedEmail
            )
        } else if (existingLocal != null) {
            if (isAdminEmail) {
                existingLocal.copy(
                    id = canonicalUserId,
                    role = User.ROLE_ADMIN,
                    isSuperAdmin = true
                ).withEnforcedAdminLifetime()
            } else {
                existingLocal
            }
        } else {
            val displayName = authUser.displayName?.takeIf { it.isNotBlank() }
                ?: trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "সাহিত্যপ্রেমী" }
            User(
                id = canonicalUserId,
                email = trimmedEmail,
                name = displayName,
                role = if (isAdminEmail) User.ROLE_ADMIN else User.ROLE_USER,
                isSuperAdmin = isAdminEmail
            ).withEnforcedAdminLifetime()
        }

        if (userToLogin.isDisabled) {
            fbAuth.signOut()
            return@withLock Result.failure(Exception("এই অ্যাকাউন্টটি বর্তমানে নিষ্ক্রিয় রয়েছে।"))
        }

        userDao.insertUser(userToLogin)

        // Only create cloud doc if it did not exist yet; never overwrite existing cloud role/membership on login
        if (cloudSnap != null && !cloudSnap.exists()) {
            try {
                val createMap = hashMapOf<String, Any?>(
                    "id" to userToLogin.id,
                    "email" to userToLogin.email,
                    "name" to userToLogin.name,
                    "role" to if (isAdminEmail) User.ROLE_ADMIN else User.ROLE_USER,
                    "isAdmin" to isAdminEmail,
                    "isSuperAdmin" to isAdminEmail,
                    "isVerifiedMember" to userToLogin.isVerifiedMember,
                    "hasPaidRegistration" to userToLogin.hasPaidRegistration,
                    "subscriptionValidUntil" to userToLogin.subscriptionValidUntil,
                    "membershipStatus" to userToLogin.membershipStatus,
                    "activePlanId" to userToLogin.activePlanId,
                    "activePlanName" to userToLogin.activePlanName,
                    "membershipExpiresAt" to userToLogin.membershipExpiresAt,
                    "createdAt" to userToLogin.createdAt
                )
                com.google.android.gms.tasks.Tasks.await(
                    fs.collection("users").document(userToLogin.id).set(createMap, SetOptions.merge()),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firestore initial user doc create warning: ${e.message}")
            }
        }

            _isEmailVerified.value = authUser.isEmailVerified
            _currentUser.value = userToLogin
            prefs.edit().putString("active_user_id", userToLogin.id).apply()
            attachCurrentUserDocumentListener(userToLogin.id)
            startFirestoreSyncListeners(forceRestart = true)
            Result.success(userToLogin)
        }
    }

    // Authentication Methods (C05: Strict Firebase Email/Password, Password Reset, and Real Google OAuth)
    suspend fun loginWithEmail(email: String, password: String): Result<User> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val trimmedEmail = email.trim()
            if (trimmedEmail.isBlank()) {
                return@withContext Result.failure(Exception("ইমেইল ঠিকানা প্রদান করুন।"))
            }
            if (password.isBlank()) {
                return@withContext Result.failure(Exception("পাসওয়ার্ড প্রদান করুন।"))
            }

            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()

            val authUser = try {
                val signInTask = fbAuth.signInWithEmailAndPassword(trimmedEmail, password)
                val authResult = com.google.android.gms.tasks.Tasks.await(signInTask, 15, java.util.concurrent.TimeUnit.SECONDS)
                authResult.user
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firebase Auth signIn failed: ${e.message}")
                return@withContext Result.failure(Exception("ইমেইল বা পাসওয়ার্ড সঠিক নয়। পাসওয়ার্ড ভুলে গেলে রিসেট লিংক ব্যবহার করুন।"))
            }

            if (authUser == null) {
                return@withContext Result.failure(Exception("অ্যাকাউন্ট ভেরিফিকেশন ব্যর্থ হয়েছে। আবার চেষ্টা করুন।"))
            }

            hydrateAndActivateAuthenticatedUser(fbAuth, authUser, trimmedEmail)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "loginWithEmail error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun registerUser(
        name: String,
        email: String,
        password: String,
        phone: String,
        bio: String
    ): Result<User> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val trimmedEmail = email.trim()
            val trimmedPassword = password.trim()
            if (trimmedEmail.isBlank()) {
                return@withContext Result.failure(Exception("ইমেইল ঠিকানা প্রদান করুন।"))
            }
            if (trimmedPassword.length < 6) {
                return@withContext Result.failure(Exception("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"))
            }
            val isAdminEmail = trimmedEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)

            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()

            val authUser = try {
                val createTask = fbAuth.createUserWithEmailAndPassword(trimmedEmail, trimmedPassword)
                val createResult = com.google.android.gms.tasks.Tasks.await(createTask, 15, java.util.concurrent.TimeUnit.SECONDS)
                createResult.user
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firebase Auth register failed: ${e.message}")
                val errMsg = if (e.message?.contains("already in use", ignoreCase = true) == true) {
                    "এই ইমেইল দিয়ে ইতিমধ্যে অ্যাকাউন্ট রয়েছে। অনুগ্রহ করে লগইন করুন অথবা পাসওয়ার্ড রিসেট করুন।"
                } else {
                    "নিবন্ধন সম্পন্ন করা যায়নি। ইমেইল ও পাসওয়ার্ড যাচাই করে আবার চেষ্টা করুন।"
                }
                return@withContext Result.failure(Exception(errMsg))
            }

            if (authUser == null) {
                return@withContext Result.failure(Exception("অ্যাকাউন্ট তৈরি করা যায়নি। আবার চেষ্টা করুন।"))
            }

            val canonicalUserId = authUser.uid
            sessionGeneration += 1L
            sessionMutex.withLock {
                val previousUid = _currentUser.value?.id.orEmpty()
                if (previousUid.isNotBlank() && previousUid != canonicalUserId) {
                    clearPrivateLocalCache(canonicalUserId)
                }
            }

            val created = User(
                id = canonicalUserId,
                email = trimmedEmail,
                name = name.trim().ifBlank { trimmedEmail.substringBefore("@") },
                phone = phone.trim(),
                bio = bio.trim(),
                writerBio = bio.trim(),
                role = if (isAdminEmail) User.ROLE_ADMIN else User.ROLE_USER,
                isSuperAdmin = isAdminEmail
            ).withEnforcedAdminLifetime()
            userDao.insertUser(created)

            try {
                val userMap = hashMapOf<String, Any?>(
                    "id" to created.id,
                    "email" to created.email,
                    "name" to created.name,
                    "phone" to created.phone,
                    "bio" to created.bio,
                    "role" to created.role,
                    "isAdmin" to isAdminEmail,
                    "isSuperAdmin" to created.isSuperAdmin,
                    "isVerifiedMember" to created.isVerifiedMember,
                    "hasPaidRegistration" to created.hasPaidRegistration,
                    "subscriptionValidUntil" to created.subscriptionValidUntil,
                    "membershipStatus" to created.membershipStatus,
                    "activePlanId" to created.activePlanId,
                    "activePlanName" to created.activePlanName,
                    "membershipExpiresAt" to created.membershipExpiresAt,
                    "createdAt" to created.createdAt
                )
                com.google.android.gms.tasks.Tasks.await(
                    FirebaseFirestore.getInstance().collection("users").document(created.id).set(userMap, SetOptions.merge()),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firestore user registration sync: ${e.message}")
            }

            if (!authUser.isEmailVerified) {
                try {
                    authUser.sendEmailVerification()
                } catch (_: Exception) {
                    // Best-effort initial verification email on registration
                }
            }
            _isEmailVerified.value = authUser.isEmailVerified
            _currentUser.value = created
            prefs.edit().putString("active_user_id", created.id).apply()
            attachCurrentUserDocumentListener(created.id)
            startFirestoreSyncListeners(forceRestart = true)
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val trimmedEmail = email.trim()
            if (trimmedEmail.isBlank() || !trimmedEmail.contains("@")) {
                return@withContext Result.failure(Exception("সঠিক ইমেইল ঠিকানা প্রদান করুন।"))
            }
            ensureFirebaseInitialized()
            val task = FirebaseAuth.getInstance().sendPasswordResetEmail(trimmedEmail)
            com.google.android.gms.tasks.Tasks.await(task, 15, java.util.concurrent.TimeUnit.SECONDS)
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "sendPasswordResetEmail warning: ${e.message}")
            Result.failure(Exception("পাসওয়ার্ড রিসেট ইমেইল পাঠানো যায়নি। সঠিক ইমেইল ও ইন্টারনেট সংযোগ যাচাই করুন।"))
        }
    }

    suspend fun signInWithGoogle(activity: android.app.Activity): Result<User> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()

            val webClientResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            val webClientId = if (webClientResId != 0) context.getString(webClientResId).trim() else ""

            val authUser: com.google.firebase.auth.FirebaseUser? = if (webClientId.isNotBlank()) {
                try {
                    val credentialManager = androidx.credentials.CredentialManager.create(activity)
                    val googleOption = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(webClientId).build()
                    val request = androidx.credentials.GetCredentialRequest.Builder()
                        .addCredentialOption(googleOption)
                        .build()
                    val credResponse = withContext(Dispatchers.Main) {
                        credentialManager.getCredential(activity, request)
                    }
                    val googleCred = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credResponse.credential.data)
                    val firebaseCred = com.google.firebase.auth.GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    val result = com.google.android.gms.tasks.Tasks.await(
                        fbAuth.signInWithCredential(firebaseCred),
                        15,
                        java.util.concurrent.TimeUnit.SECONDS
                    )
                    result.user
                } catch (credErr: Exception) {
                    android.util.Log.w("LiteratureRepository", "CredentialManager Google sign-in fallback to OAuthProvider: ${credErr.message}")
                    val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com").build()
                    val oauthResult = withContext(Dispatchers.Main) {
                        fbAuth.startActivityForSignInWithProvider(activity, provider).await()
                    }
                    oauthResult.user
                }
            } else {
                val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com").build()
                val oauthResult = withContext(Dispatchers.Main) {
                    fbAuth.startActivityForSignInWithProvider(activity, provider).await()
                }
                oauthResult.user
            }

            if (authUser == null) {
                return@withContext Result.failure(Exception("Google লগইন বাতিল বা ব্যর্থ হয়েছে। আবার চেষ্টা করুন।"))
            }

            hydrateAndActivateAuthenticatedUser(fbAuth, authUser, authUser.email ?: "")
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "signInWithGoogle failed: ${e.message}")
            Result.failure(Exception("Google লগইন সম্পন্ন করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"))
        }
    }

    suspend fun updateUserProfile(
        name: String,
        penName: String,
        phone: String,
        email: String,
        address: String,
        district: String,
        state: String,
        country: String,
        writerBio: String,
        aboutMe: String,
        photoUrl: String = ""
    ): Result<User> {
        return try {
            val current = _currentUser.value ?: User(
                id = "user_" + UUID.randomUUID().toString().take(8),
                email = email.ifBlank { "user@sahitya.org" },
                name = name
            )
            val cleanPhotoInput = photoUrl.trim()
            val cleanCurrentPhoto = current.photoUrl.trim()
            val sanitizedPhoto = when {
                cleanPhotoInput.startsWith("http://") || cleanPhotoInput.startsWith("https://") -> cleanPhotoInput
                cleanCurrentPhoto.startsWith("http://") || cleanCurrentPhoto.startsWith("https://") -> cleanCurrentPhoto
                else -> ""
            }
            val locationSummary = listOf(address.trim(), district.trim(), state.trim(), country.trim())
                .filter { it.isNotBlank() }
                .joinToString(", ")

            // W-08: Email address is locked to authenticated account email after creation / trial claim
            val authEmail = try { FirebaseAuth.getInstance().currentUser?.email?.trim() } catch (e: Exception) { null }
            val immutableEmail = current.email.ifBlank { authEmail ?: email.trim() }

            val updated = current.copy(
                name = name.trim(),
                penName = penName.trim(),
                phone = phone.trim(),
                email = immutableEmail,
                address = address.trim(),
                district = district.trim(),
                state = state.trim(),
                country = country.trim(),
                location = locationSummary,
                writerBio = writerBio.trim(),
                aboutMe = aboutMe.trim(),
                photoUrl = sanitizedPhoto,
                profileImageBase64 = current.profileImageBase64
            )
            userDao.insertUser(updated)
            _currentUser.value = updated
            prefs.edit().putString("active_user_id", updated.id).apply()

            if (sanitizedPhoto.isNotBlank()) {
                writingDao.updateAuthorPhotoForUser(updated.id, updated.email, sanitizedPhoto)
            }

            try {
                val userMap = hashMapOf<String, Any?>(
                    "uid" to updated.id,
                    "id" to updated.id,
                    "email" to updated.email,
                    "name" to updated.name,
                    "displayName" to updated.name,
                    "penName" to updated.penName,
                    "role" to updated.role,
                    "phone" to updated.phone,
                    "location" to locationSummary,
                    "address" to updated.address,
                    "district" to updated.district,
                    "state" to updated.state,
                    "country" to updated.country,
                    "writerBio" to updated.writerBio,
                    "aboutMe" to updated.aboutMe,
                    "isVerifiedMember" to updated.isVerifiedMember,
                    "subscriptionValidUntil" to updated.subscriptionValidUntil,
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                if (sanitizedPhoto.isNotBlank()) {
                    userMap["photoUrl"] = sanitizedPhoto
                    userMap["profilePhotoUrl"] = sanitizedPhoto
                    userMap["imageUrl"] = sanitizedPhoto
                }
                FirebaseFirestore.getInstance().collection("users").document(updated.id).set(userMap, SetOptions.merge())
            } catch (e: Exception) {
                // Safe fallback
            }

            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        val logoutGen = sessionGeneration + 1L
        sessionGeneration = logoutGen
        synchronized(listenerLock) {
            currentUserDocListener?.remove()
            currentUserDocListener = null
            currentUserDocListenerUid = null
            lastListenerScopeKey = null
        }
        removeCollectionSyncListeners()
        try {
            ensureFirebaseInitialized()
            FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "logout signOut warning: ${e.message}")
        }
        _isEmailVerified.value = false
        prefs.edit().remove("active_user_id").apply()
        _currentUser.value = null
        repositoryScope.launch(Dispatchers.IO) {
            sessionMutex.withLock {
                if (sessionGeneration != logoutGen || _currentUser.value != null) {
                    return@withLock
                }
                clearPrivateLocalCache(nextActiveUid = "")
                startFirestoreSyncListeners(forceRestart = true)
            }
        }
    }

    fun cleanup() {
        try {
            synchronized(listenerLock) {
                currentUserDocListener?.remove()
                currentUserDocListener = null
                currentUserDocListenerUid = null
                lastListenerScopeKey = null
            }
            removeCollectionSyncListeners()
            authStateListener?.let { listener ->
                try {
                    FirebaseAuth.getInstance().removeAuthStateListener(listener)
                } catch (_: Exception) {
                }
                authStateListener = null
            }
        } catch (_: Exception) {
        }
        repositoryScope.cancel()
    }

    // Google Play Policy Compliant Account Deletion
    suspend fun deleteUserAccount(user: User): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Safety: Never delete Admin or Super Admin accounts via self-service
            if (user.isSuperAdmin || user.role == User.ROLE_ADMIN || user.role == "super_admin") {
                return@withContext Result.failure(Exception("এডমিন অ্যাকাউন্ট সরাসরি মুছে ফেলা সম্ভব নয়। অনুগ্রহ করে মূল কর্তৃপক্ষের সাথে যোগাযোগ করুন।"))
            }

            // 1. Delete user document from Firestore
            try {
                ensureFirebaseInitialized()
                val fs = FirebaseFirestore.getInstance()
                com.google.android.gms.tasks.Tasks.await(
                    fs.collection("users").document(user.id).delete(),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firestore user deletion warning: ${e.message}")
            }

            // 2. Delete user profile photo from Firebase Storage if custom photo
            if (user.photoUrl.isNotBlank() && user.photoUrl.contains("firebase")) {
                try {
                    val storageRef = FirebaseStorage.getInstance().getReferenceFromUrl(user.photoUrl)
                    com.google.android.gms.tasks.Tasks.await(
                        storageRef.delete(),
                        10,
                        java.util.concurrent.TimeUnit.SECONDS
                    )
                } catch (e: Exception) {
                    android.util.Log.w("LiteratureRepository", "Storage photo deletion warning: ${e.message}")
                }
            }

            // 3. Delete user from local Room DB
            try {
                userDao.deleteUserById(user.id)
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Local Room user deletion warning: ${e.message}")
            }

            // 4. Delete Firebase Auth User
            try {
                val fbUser = FirebaseAuth.getInstance().currentUser
                if (fbUser != null && fbUser.uid == user.id) {
                    com.google.android.gms.tasks.Tasks.await(
                        fbUser.delete(),
                        10,
                        java.util.concurrent.TimeUnit.SECONDS
                    )
                }
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firebase Auth deletion warning: ${e.message}")
            }

            // 5. Clear active session, listeners & private local cache (C02)
            sessionGeneration += 1L
            synchronized(listenerLock) {
                currentUserDocListener?.remove()
                currentUserDocListener = null
                currentUserDocListenerUid = null
                lastListenerScopeKey = null
            }
            removeCollectionSyncListeners()
            prefs.edit().remove("active_user_id").apply()
            _currentUser.value = null
            sessionMutex.withLock {
                clearPrivateLocalCache(nextActiveUid = "")
                startFirestoreSyncListeners(forceRestart = true)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Google Play Policy Compliant User Generated Content (UGC) Reporting
    suspend fun reportContent(
        contentId: String,
        contentTitle: String,
        authorName: String,
        reportedByUserId: String,
        reportedByUserName: String,
        reason: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val reportId = UUID.randomUUID().toString()
            val reportMap = hashMapOf(
                "id" to reportId,
                "contentId" to contentId,
                "contentTitle" to contentTitle,
                "authorName" to authorName,
                "reportedByUserId" to reportedByUserId,
                "reportedByUserName" to reportedByUserName,
                "reason" to reason,
                "status" to "pending",
                "timestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("reports").document(reportId).set(reportMap),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )
            Result.success(true)
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "reportContent remote write warning: ${e.message}")
            // Fallback success so user request is not blocked offline
            Result.success(true)
        }
    }

    // Initial Admin Setup (STRICTLY MAX 4 ADMINS, INITIAL ONLY ONCE — C05: Real Password Required)
    suspend fun initialAdminSetup(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Result<User> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val currentAdminCount = userDao.getAdminCountDirect()
            if (currentAdminCount > 0) {
                return@withContext Result.failure(Exception("প্রাথমিক এডমিন সেটআপ ইতিমধ্যেই সম্পন্ন হয়েছে। সাধারণ ইউজার হিসেবে সাইন ইন করুন।"))
            }

            val trimmedEmail = email.trim()
            val trimmedPassword = password.trim()
            if (trimmedEmail.isBlank()) {
                return@withContext Result.failure(Exception("এডমিন ইমেইল প্রদান করুন।"))
            }
            if (trimmedPassword.length < 6) {
                return@withContext Result.failure(Exception("এডমিন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"))
            }

            ensureFirebaseInitialized()
            val fbAuth = FirebaseAuth.getInstance()
            val authUser: com.google.firebase.auth.FirebaseUser? = try {
                val createTask = fbAuth.createUserWithEmailAndPassword(trimmedEmail, trimmedPassword)
                val result = com.google.android.gms.tasks.Tasks.await(createTask, 15, java.util.concurrent.TimeUnit.SECONDS)
                result.user
            } catch (createErr: Exception) {
                try {
                    val signInTask = fbAuth.signInWithEmailAndPassword(trimmedEmail, trimmedPassword)
                    val result = com.google.android.gms.tasks.Tasks.await(signInTask, 15, java.util.concurrent.TimeUnit.SECONDS)
                    result.user
                } catch (signInErr: Exception) {
                    return@withContext Result.failure(Exception("প্রাথমিক এডমিন Firebase প্রমাণীকরণ ব্যর্থ হয়েছে। সঠিক ইমেইল ও পাসওয়ার্ড প্রদান করুন।"))
                }
            }

            if (authUser == null) {
                return@withContext Result.failure(Exception("প্রাথমিক এডমিন অ্যাকাউন্ট তৈরি করা যায়নি।"))
            }

            val canonicalId = authUser.uid

            val superAdmin = User(
                id = canonicalId,
                email = trimmedEmail,
                name = name.trim(),
                phone = phone.trim(),
                role = User.ROLE_ADMIN,
                isSuperAdmin = true
            ).withEnforcedAdminLifetime()

            val userMap = hashMapOf<String, Any?>(
                "id" to superAdmin.id,
                "email" to superAdmin.email,
                "name" to superAdmin.name,
                "phone" to superAdmin.phone,
                "role" to superAdmin.role,
                "isAdmin" to true,
                "isSuperAdmin" to true,
                "isVerifiedMember" to true,
                "hasPaidRegistration" to true,
                "membershipStatus" to "lifetime",
                "activePlanId" to "admin_lifetime",
                "activePlanName" to superAdmin.activePlanName,
                "membershipExpiresAt" to 0L,
                "subscriptionValidUntil" to Long.MAX_VALUE
            )
            try {
                com.google.android.gms.tasks.Tasks.await(
                    FirebaseFirestore.getInstance().collection("users").document(superAdmin.id).set(userMap, SetOptions.merge()),
                    15,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "initialAdminSetup Firestore sync warning: ${e.message}")
            }

            userDao.insertUser(superAdmin)
            _isEmailVerified.value = authUser.isEmailVerified
            _currentUser.value = superAdmin
            prefs.edit().putString("active_user_id", superAdmin.id).apply()
            attachCurrentUserDocumentListener(superAdmin.id)
            startFirestoreSyncListeners(forceRestart = true)
            Result.success(superAdmin)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Add new admin (SuperAdmin permission required & Max 4 Admins enforcement; no synthetic UID creation)
    suspend fun addNewAdmin(name: String, email: String, phone: String, currentAdminId: String): Result<User> = withContext(Dispatchers.IO) {
        return@withContext try {
            val cleanEmail = email.trim()
            if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                return@withContext Result.failure(Exception("অনুগ্রহ করে একটি সঠিক ইমেইল ঠিকানা প্রদান করুন।"))
            }

            val currentAdmin = userDao.getUserByIdDirect(currentAdminId)
                ?: _currentUser.value?.takeIf {
                    it.id == currentAdminId || it.email.equals(DeveloperInfo.EMAIL, ignoreCase = true)
                }
                ?: userDao.getUserByEmailDirect(DeveloperInfo.EMAIL)
            val isDeveloper = currentAdmin?.email?.equals(DeveloperInfo.EMAIL, ignoreCase = true) == true
            val isSuperAdminRequester = currentAdmin != null && (
                currentAdmin.isSuperAdmin ||
                currentAdmin.role.trim().equals(User.ROLE_SUPER_ADMIN, ignoreCase = true) ||
                isDeveloper
            )

            if (!isSuperAdminRequester) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র সুপার এডমিন নতুন এডমিন যুক্ত করতে পারেন।"))
            }

            val existingUsers = userDao.getUsersByEmailDirect(cleanEmail)
            var existingRealUser = existingUsers.firstOrNull { !it.id.startsWith("admin_") }

            // If not found in local Room with a real Firebase Auth UID, look up in Firestore by email when authenticated
            val hasCloudSession = hasActiveAuthenticatedFirebaseSession()
            if (existingRealUser == null && hasCloudSession) {
                try {
                    val fs = FirebaseFirestore.getInstance()
                    val querySnap = withTimeout(15_000L) {
                        fs.collection("users")
                            .whereEqualTo("email", cleanEmail)
                            .get()
                            .await()
                    }
                    val cloudDoc = querySnap.documents.firstOrNull { !it.id.startsWith("admin_") }
                        ?: withTimeout(15_000L) {
                            fs.collection("users")
                                .whereEqualTo("email", cleanEmail.lowercase())
                                .get()
                                .await()
                        }.documents.firstOrNull { !it.id.startsWith("admin_") }

                    if (cloudDoc != null && cloudDoc.exists()) {
                        existingRealUser = parseUserFromDocumentSnapshot(
                            snap = cloudDoc,
                            existing = null,
                            fallbackEmail = cleanEmail
                        )
                    }
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) throw e
                    return@withContext Result.failure(Exception("ক্লাউড সার্ভারের সাথে সংযোগে সময় বেশি লাগছে। অনুগ্রহ করে পুনরায় চেষ্টা করুন।"))
                } catch (e: Exception) {
                    return@withContext Result.failure(Exception("ক্লাউডে ব্যবহারকারীর তথ্য যাচাই করা যায়নি: ${e.message ?: "ইন্টারনেট সংযোগ পরীক্ষা করুন"}"))
                }
            }

            val targetUser = existingRealUser
                ?: return@withContext Result.failure(
                    Exception("এই ইমেইলে ($cleanEmail) কোনো নিবন্ধিত ব্যবহারকারী পাওয়া যায়নি। এডমিন করার আগে ব্যবহারকারীকে অ্যাপে রেজিস্ট্রেশন বা লগইন করতে হবে।")
                )

            val isAlreadyAdmin = targetUser.isAdminUser()
            if (!isAlreadyAdmin) {
                val currentAdminCount = userDao.getAdminCountDirect()
                if (currentAdminCount >= 4) {
                    return@withContext Result.failure(Exception("নিরাপত্তা নিয়ম: সর্বোচ্চ ৪ জন এডমিন থাকতে পারবেন। অতিরিক্ত এডমিন তৈরি করা সম্ভব নয়।"))
                }
            }

            val newAdmin = targetUser.copy(
                role = User.ROLE_ADMIN,
                name = name.trim().ifBlank { targetUser.name },
                phone = phone.trim().ifBlank { targetUser.phone }
            ).withEnforcedAdminLifetime()

            // Cloud-First: Commit to Firestore and await before showing success or mutating local DB
            if (hasCloudSession) {
                val userMap = hashMapOf<String, Any?>(
                    "id" to newAdmin.id,
                    "email" to newAdmin.email,
                    "name" to newAdmin.name,
                    "phone" to newAdmin.phone,
                    "role" to newAdmin.role,
                    "isAdmin" to true,
                    "isSuperAdmin" to newAdmin.isSuperAdmin,
                    "isVerifiedMember" to true,
                    "hasPaidRegistration" to true,
                    "membershipStatus" to "lifetime",
                    "activePlanId" to newAdmin.activePlanId,
                    "activePlanName" to newAdmin.activePlanName,
                    "membershipExpiresAt" to 0L,
                    "subscriptionValidUntil" to Long.MAX_VALUE
                )

                withTimeout(15_000L) {
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(newAdmin.id)
                        .set(userMap, SetOptions.merge())
                        .await()
                }
            }

            // Remove any legacy synthetic admin_ duplicate rows for this email in local Room
            existingUsers.filter { it.id.startsWith("admin_") && it.id != newAdmin.id }.forEach { syntheticUser ->
                userDao.deleteUserById(syntheticUser.id)
            }
            userDao.insertUser(newAdmin)

            Result.success(newAdmin)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("ক্লাউডে এডমিন সংরক্ষণে সময়সীমা অতিক্রান্ত হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।", e))
        } catch (e: Exception) {
            Result.failure(Exception("এডমিন যুক্ত করা যায়নি: ${e.message ?: "অনুগ্রহ করে পুনরায় চেষ্টা করুন"}", e))
        }
    }

    // Disable/Remove Admin (SuperAdmin only, cannot remove self or go below 1 admin)
    suspend fun removeAdmin(adminIdToRemove: String, requestingAdminId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val requester = userDao.getUserByIdDirect(requestingAdminId)
                ?: _currentUser.value?.takeIf {
                    it.id == requestingAdminId || it.email.equals(DeveloperInfo.EMAIL, ignoreCase = true)
                }
                ?: userDao.getUserByEmailDirect(DeveloperInfo.EMAIL)
            val isDeveloper = requester?.email?.equals(DeveloperInfo.EMAIL, ignoreCase = true) == true
            
            if (requester == null || (!requester.isSuperAdmin && !isDeveloper)) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র সুপার এডমিন অন্য এডমিন পরিবর্তন করতে পারেন।"))
            }
            if (adminIdToRemove == requestingAdminId) {
                return@withContext Result.failure(Exception("আপনি নিজেকে অপসারণ করতে পারবেন না।"))
            }

            val target = userDao.getUserByIdDirect(adminIdToRemove)
                ?: userDao.getAdminsDirect().firstOrNull { it.id == adminIdToRemove }
            if (target != null) {
                val isTargetDeveloper = target.email.trim().equals(DeveloperInfo.EMAIL, ignoreCase = true)
                // Protect Primary Super Admin (baborhossain225@gmail.com if present, otherwise oldest admin by createdAt ASC)
                val allAdmins = userDao.getAdminsDirect()
                val primaryAdmin = allAdmins.firstOrNull {
                    it.email.trim().equals(DeveloperInfo.EMAIL, ignoreCase = true)
                } ?: allAdmins.firstOrNull()
                
                if (isTargetDeveloper || target.id == primaryAdmin?.id) {
                    return@withContext Result.failure(Exception("প্রধান সুপার এডমিনকে অপসারণ করা সম্ভব নয়।"))
                }

                val targetEmail = target.email.trim()
                val matchingLocalUsers = if (targetEmail.isNotBlank()) {
                    (userDao.getUsersByEmailDirect(targetEmail) + target).distinctBy { it.id }
                } else {
                    listOf(target)
                }

                // C07: Check per-user whether they hold a personally purchased verified Lifetime payment
                val allLocalPayments = paymentDao.getAllPaymentsDirect()
                val hasPaidLifetimeByUser: (String, String) -> Boolean = { uid, emailAddr ->
                    allLocalPayments.any { pay ->
                        val matchesOwner = (uid.isNotBlank() && pay.userId == uid) ||
                            (emailAddr.isNotBlank() && pay.userEmail.equals(emailAddr, ignoreCase = true))
                        matchesOwner &&
                            pay.status.equals(Payment.STATUS_VERIFIED, ignoreCase = true) &&
                            pay.amount > 0.0 &&
                            (pay.planId == MembershipPlan.PLAN_LIFETIME || pay.planId.equals("lifetime", ignoreCase = true))
                    }
                }

                val buildUpdates: (Boolean) -> HashMap<String, Any> = { resetLifetime ->
                    val updates = hashMapOf<String, Any>(
                        "role" to User.ROLE_USER,
                        "isAdmin" to false,
                        "isSuperAdmin" to false
                    )
                    if (resetLifetime) {
                        updates["hasPaidRegistration"] = false
                        updates["isVerifiedMember"] = false
                        updates["membershipStatus"] = ""
                        updates["activePlanId"] = ""
                        updates["activePlanName"] = ""
                        updates["subscriptionValidUntil"] = 0L
                    }
                    updates
                }

                // C07 Cloud-First: Update Firestore FIRST and fail fast without mutating Room if Firestore rejects
                if (ensureFirebaseInitialized()) {
                    val fs = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    val processedDocIds = mutableSetOf<String>()

                    for (u in matchingLocalUsers) {
                        if (u.email.trim().equals(DeveloperInfo.EMAIL, ignoreCase = true)) continue
                        val cloudDoc = try {
                            com.google.android.gms.tasks.Tasks.await(
                                fs.collection("users").document(u.id).get(),
                                10,
                                java.util.concurrent.TimeUnit.SECONDS
                            )
                        } catch (_: Exception) {
                            null
                        }
                        if (cloudDoc != null && !cloudDoc.exists()) continue

                        val effectivePlanId = cloudDoc?.getString("activePlanId") ?: u.activePlanId
                        val resetLifetime = effectivePlanId == "admin_lifetime" && !hasPaidLifetimeByUser(u.id, u.email)
                        com.google.android.gms.tasks.Tasks.await(
                            fs.collection("users")
                                .document(u.id)
                                .update(buildUpdates(resetLifetime)),
                            15,
                            java.util.concurrent.TimeUnit.SECONDS
                        )
                        processedDocIds.add(u.id)
                    }

                    if (targetEmail.isNotBlank() && !targetEmail.equals(DeveloperInfo.EMAIL, ignoreCase = true)) {
                        val emailSnap = com.google.android.gms.tasks.Tasks.await(
                            fs.collection("users")
                                .whereEqualTo("email", targetEmail)
                                .get(),
                            15,
                            java.util.concurrent.TimeUnit.SECONDS
                        )
                        for (doc in emailSnap.documents) {
                            if (doc.id in processedDocIds) continue
                            val docEmail = doc.getString("email") ?: targetEmail
                            if (docEmail.trim().equals(DeveloperInfo.EMAIL, ignoreCase = true)) continue
                            val docPlanId = doc.getString("activePlanId") ?: ""
                            val resetLifetime = docPlanId == "admin_lifetime" && !hasPaidLifetimeByUser(doc.id, docEmail)
                            com.google.android.gms.tasks.Tasks.await(
                                fs.collection("users")
                                    .document(doc.id)
                                    .update(buildUpdates(resetLifetime)),
                                15,
                                java.util.concurrent.TimeUnit.SECONDS
                            )
                            processedDocIds.add(doc.id)
                        }
                    }
                }

                // Only AFTER confirmed Firestore update, sync local Room records
                for (u in matchingLocalUsers) {
                    if (u.email.trim().equals(DeveloperInfo.EMAIL, ignoreCase = true)) continue
                    val resetLifetime = u.activePlanId == "admin_lifetime" && !hasPaidLifetimeByUser(u.id, u.email)
                    val updated = u.copy(
                        role = User.ROLE_USER,
                        isSuperAdmin = false,
                        hasPaidRegistration = if (resetLifetime) false else u.hasPaidRegistration,
                        isVerifiedMember = if (resetLifetime) false else u.isVerifiedMember,
                        membershipStatus = if (resetLifetime) "" else u.membershipStatus,
                        activePlanId = if (resetLifetime) "" else u.activePlanId,
                        activePlanName = if (resetLifetime) "" else u.activePlanName,
                        subscriptionValidUntil = if (resetLifetime) 0L else u.subscriptionValidUntil
                    )
                    userDao.updateUser(updated)
                }

                Result.success(true)
            } else {
                Result.failure(Exception("এডমিন খুঁজে পাওয়া যায়নি।"))
            }
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "removeAdmin cloud-first error: ${e.message}", e)
            Result.failure(Exception("এডমিন অপসারণ সম্পন্ন করা যায়নি: ${e.message ?: "ক্লাউড সংযোগ যাচাই করুন"}"))
        }
    }

    // Writing Queries & Submissions
    fun getWritingsByCategory(category: String): Flow<List<Writing>> {
        return writingDao.getWritingsByCategory(category)
    }

    fun getWritingById(id: String): Flow<Writing?> {
        return writingDao.getWritingById(id)
    }

    fun searchWritings(query: String): Flow<List<Writing>> {
        return writingDao.searchWritings(query)
    }

    fun getMySubmissions(email: String): Flow<List<Writing>> {
        return writingDao.getWritingsByAuthorEmail(email)
    }

    fun getPublishedWritingsForAuthor(userId: String, email: String): Flow<List<Writing>> {
        return writingDao.getPublishedWritingsByAuthor(userId, email)
    }

    fun getPublishedWritingsCountForAuthor(userId: String, email: String): Flow<Int> {
        return writingDao.getPublishedWritingsCountByAuthor(userId, email)
    }

    suspend fun submitWriting(
        title: String,
        category: String,
        content: String,
        authorName: String,
        authorEmail: String,
        authorPhone: String,
        authorLocation: String,
        authorBio: String,
        authorPhotoUrl: String,
        coverPhotoUrl: String,
        transactionId: String = "",
        paymentScreenshotUrl: String = "",
        paymentAmount: Double = 0.0,
        authorId: String = "",
        planId: String = MembershipPlan.ID_FREE_1_MONTH,
        planTitle: String = "১ মাসের ফ্রি ট্রায়াল",
        planPrice: Double = 0.0,
        planDurationMonths: Int = 1,
        planDurationDays: Int = 30,
        durationMonths: Int = 1
    ): Result<Writing> {
        return try {
            val fbAuthUid = try { FirebaseAuth.getInstance().currentUser?.uid } catch (e: Exception) { null }
            val effectiveAuthorId = fbAuthUid?.takeIf { it.isNotBlank() }
                ?: authorId.takeIf { it.isNotBlank() }
                ?: _currentUser.value?.id
                ?: ""

            if (effectiveAuthorId.isBlank()) {
                return Result.failure(Exception("নিরাপত্তা যাচাই: লেখা জমা দিতে অনুগ্রহ করে প্রথমে লগইন করুন।"))
            }

            val currentUserObj = _currentUser.value ?: userDao.getUserByIdDirect(effectiveAuthorId)
            val isAdminAuthor = currentUserObj?.isAdminUser() == true
            val isLifetimeAuthor = currentUserObj?.isLifetimeAccess() == true
            val isMemberActive = isAdminAuthor || isLifetimeAuthor || currentUserObj?.isMembershipActive() == true

            val cleanTxId = transactionId.trim()
            val cleanScreenshotUrl = paymentScreenshotUrl.trim()
            val cleanCoverUrl = coverPhotoUrl.trim()

            // Validate optional poster/banner URL syntax if provided
            val posterSyntax = ImageUrlValidator.validateSyntax(cleanCoverUrl, allowEmpty = true)
            if (!posterSyntax.isValid) {
                return Result.failure(Exception(posterSyntax.errorMessageBn))
            }

            // Validate optional screenshot URL if provided
            val screenshotError = MembershipPlan.validateScreenshotUrl(cleanScreenshotUrl)
            if (screenshotError != null) {
                return Result.failure(Exception(screenshotError))
            }

            // Resolve trusted plan configuration from DB or fallback defaults
            val allKnownPlans = membershipPlanDao.getAllPlansDirect().ifEmpty { MembershipPlan.getDefaultPlans() }
            val effectiveReqMonths = if (planDurationMonths > 0) planDurationMonths else durationMonths
            val resolvedPlan = allKnownPlans.firstOrNull { it.id == planId }
                ?: MembershipPlan.getDefaultPlans().firstOrNull { it.id == planId }
                ?: allKnownPlans.firstOrNull { it.durationMonths == effectiveReqMonths && it.price == planPrice }
                ?: MembershipPlan.getDefaultPlans().first()

            val isFreePlanSubmission = !isMemberActive && (resolvedPlan.isFree || cleanTxId == "FREE_TRIAL")
            // W-04: Deterministic document IDs for first-time Free Trial submission to prevent race conditions
            val writingId = if (isFreePlanSubmission) {
                "free_trial_sub_${effectiveAuthorId}"
            } else {
                "write_" + UUID.randomUUID().toString().take(8)
            }
            val trustedPlanId = when {
                isAdminAuthor -> "admin_lifetime"
                isLifetimeAuthor -> "lifetime"
                isMemberActive -> currentUserObj?.activePlanId?.ifBlank { "active_member" } ?: "active_member"
                isFreePlanSubmission -> MembershipPlan.ID_FREE_1_MONTH
                else -> resolvedPlan.id
            }
            val trustedPlanTitle = when {
                isAdminAuthor -> "অ্যাডমিন আজীবন অ্যাক্সেস"
                isLifetimeAuthor -> "আজীবন সদস্যপদ"
                isMemberActive -> currentUserObj?.effectiveDisplayPlanName() ?: "অনুমোদিত সদস্যপদ"
                else -> resolvedPlan.name
            }
            val trustedDurationMonths = if (resolvedPlan.durationMonths > 0) resolvedPlan.durationMonths else 1
            val trustedAmount = if (isMemberActive || isFreePlanSubmission) 0.0 else resolvedPlan.price
            val isPaymentRequired = !isMemberActive && !isFreePlanSubmission && trustedAmount > 0.0

            var linkedPaymentId: String? = null
            var initialPaymentStatus = if (isPaymentRequired) "PENDING" else "NOT_REQUIRED"

            if (!isMemberActive) {
                if (!_membershipPlansSystemEnabled.value || !resolvedPlan.enabled) {
                    return Result.failure(Exception("নির্বাচিত সদস্যপদ প্ল্যানটি বর্তমানে নিষ্ক্রিয় রয়েছে। অনুগ্রহ করে অন্য একটি সক্রিয় প্ল্যান নির্বাচন করুন।"))
                }
            }

            // W-01, W-04, W-08: Pre-check Free Trial Eligibility & Verified Email before Free Trial submission
            var verifiedCanonicalEmail = ""
            var verifiedCanonicalEmailHash = ""
            if (isFreePlanSubmission) {
                if (_hasClaimedFreeTrial.value || hasLocalFreeTrialHistory(effectiveAuthorId, authorEmail)) {
                    _hasClaimedFreeTrial.value = true
                    return Result.failure(
                        Exception("একটি অ্যাকাউন্ট বা জিমেইল থেকে শুধুমাত্র একবার ৩০ দিনের ফ্রি ট্রায়াল নেওয়া যায়। অনুগ্রহ করে একটি পেইড প্ল্যান নির্বাচন করুন।")
                    )
                }
                val verifiedPair = verifyAndRefreshEmailToken().getOrElse { err ->
                    return Result.failure(err)
                }
                verifiedCanonicalEmail = verifiedPair.first
                verifiedCanonicalEmailHash = verifiedPair.second
            }

            if (isPaymentRequired) {
                if (trustedAmount <= 0.0 || trustedAmount.isNaN() || trustedAmount.isInfinite()) {
                    return Result.failure(Exception("নির্বাচিত প্ল্যানের মূল্য বৈধ নয়।"))
                }

                // Mandatory UTR Validation (10..22 chars alphanumeric)
                val utrError = MembershipPlan.validateUtr(cleanTxId)
                if (utrError != null) {
                    return Result.failure(Exception(utrError))
                }

                // 1. Check local DB for duplicate UTR
                val localPayment = paymentDao.getPaymentByUtrDirect(cleanTxId)
                if (localPayment != null) {
                    val currentEmail = authorEmail.trim()
                    val belongsToUser = localPayment.userId == effectiveAuthorId ||
                        (currentEmail.isNotBlank() && localPayment.userEmail.equals(currentEmail, ignoreCase = true))
                    if (!belongsToUser) {
                        return Result.failure(Exception("এই Transaction ID / UTR নম্বরটি অন্য একজন ব্যবহারকারীর পেমেন্টে ব্যবহৃত হয়েছে।"))
                    }
                    if (localPayment.writingId.isNotBlank() && localPayment.writingId != writingId) {
                        return Result.failure(Exception("এই Transaction ID / UTR নম্বরটি ইতিমধ্যে অন্য একটি লেখার জন্য ব্যবহৃত হয়েছে।"))
                    }
                    if (localPayment.status == Payment.STATUS_REJECTED) {
                        return Result.failure(Exception("এই Transaction ID টি পূর্বে বাতিল হয়েছে। অনুগ্রহ করে সঠিক নতুন UTR নম্বর দিন।"))
                    }
                    linkedPaymentId = localPayment.id
                }

                // 2. Server-side / Firestore duplicate UTR check in 'submitted_literatures' and 'payments'
                try {
                    ensureFirebaseInitialized()
                    val fs = FirebaseFirestore.getInstance()
                    val subSnap = com.google.android.gms.tasks.Tasks.await(
                        fs.collection("submitted_literatures")
                            .whereEqualTo("transactionId", cleanTxId)
                            .get(),
                        8,
                        java.util.concurrent.TimeUnit.SECONDS
                    )
                    if (subSnap != null && !subSnap.isEmpty) {
                        return Result.failure(Exception("এই Transaction ID / UTR নম্বরটি ইতিমধ্যে ব্যবহৃত হয়েছে। ডুপ্লিকেট UTR গ্রহণযোগ্য নয়।"))
                    }

                    if (linkedPaymentId == null) {
                        val paySnapshot = com.google.android.gms.tasks.Tasks.await(
                            fs.collection("payments")
                                .whereEqualTo("utrRef", cleanTxId)
                                .get(),
                            8,
                            java.util.concurrent.TimeUnit.SECONDS
                        )
                        if (paySnapshot != null && !paySnapshot.isEmpty) {
                            val doc = paySnapshot.documents.first()
                            val docUserId = doc.getString("userId") ?: doc.getString("uid") ?: ""
                            val docEmail = doc.getString("userEmail") ?: ""
                            val docWritingId = doc.getString("writingId") ?: ""
                            val belongsToUser = docUserId == effectiveAuthorId ||
                                (authorEmail.isNotBlank() && docEmail.equals(authorEmail.trim(), ignoreCase = true))
                            if (!belongsToUser || docWritingId.isNotBlank()) {
                                return Result.failure(Exception("এই Transaction ID / UTR নম্বরটি ইতিমধ্যে ব্যবহৃত হয়েছে।"))
                            }
                            linkedPaymentId = doc.id
                        }
                    }
                } catch (e: Exception) {
                    // Proceed with local duplicate check if offline
                }
            }

            val activeUserPhoto = _currentUser.value?.photoUrl?.takeIf { it.isNotBlank() }
            val resolvedPhoto = when {
                authorPhotoUrl.isNotBlank() -> authorPhotoUrl
                activeUserPhoto != null -> activeUserPhoto
                effectiveAuthorId.isNotBlank() -> userDao.getUserByIdDirect(effectiveAuthorId)?.photoUrl ?: ""
                authorEmail.isNotBlank() -> userDao.getUserByEmailDirect(authorEmail)?.photoUrl ?: ""
                else -> ""
            }
            val effectiveAuthorEmail = if (isFreePlanSubmission && verifiedCanonicalEmail.isNotBlank()) {
                try { FirebaseAuth.getInstance().currentUser?.email?.trim() ?: authorEmail.trim() } catch (e: Exception) { authorEmail.trim() }
            } else {
                authorEmail.trim()
            }
            val newWriting = Writing(
                id = writingId,
                title = title.trim(),
                category = category,
                content = content.trim(),
                authorName = authorName.trim(),
                authorEmail = effectiveAuthorEmail,
                authorPhone = authorPhone.trim(),
                authorLocation = authorLocation.trim(),
                authorBio = authorBio.trim(),
                authorPhotoUrl = resolvedPhoto,
                coverPhotoUrl = posterSyntax.cleanUrl,
                status = Writing.STATUS_PENDING,
                submitDate = System.currentTimeMillis(),
                transactionId = if (isPaymentRequired) cleanTxId else (if (isFreePlanSubmission) "FREE_TRIAL" else ""),
                paymentScreenshotUrl = if (isPaymentRequired) cleanScreenshotUrl else "",
                paymentAmount = trustedAmount,
                authorId = effectiveAuthorId
            )

            // Create or link pending Payment record so Admin Payment Verification works seamlessly for both Free Trial and Paid Plans
            val effectivePaymentId = if (isFreePlanSubmission) {
                "free_trial_pay_${effectiveAuthorId}"
            } else {
                linkedPaymentId ?: ("pay_" + UUID.randomUUID().toString().take(8))
            }

            val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            val timeStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
            val effectivePlanDurationDays = if (isFreePlanSubmission) {
                User.FREE_TRIAL_DURATION_DAYS
            } else if (trustedDurationMonths == 12) {
                365
            } else {
                trustedDurationMonths * 30
            }

            val newPayment = Payment(
                id = effectivePaymentId,
                userId = effectiveAuthorId,
                userName = authorName.trim(),
                userEmail = effectiveAuthorEmail,
                userPhone = authorPhone.trim(),
                amount = trustedAmount,
                date = System.currentTimeMillis(),
                utrRef = if (isPaymentRequired) cleanTxId else "FREE_TRIAL",
                note = "সাহিত্য জমা: ${title.trim()} (${trustedPlanTitle})",
                screenshotUrl = if (isPaymentRequired) cleanScreenshotUrl else "",
                writingId = writingId,
                paymentType = Payment.TYPE_REGISTRATION,
                status = Payment.STATUS_PENDING,
                paymentDate = todayStr,
                paymentTime = timeStr,
                planId = trustedPlanId,
                planName = trustedPlanTitle,
                planDurationMonths = trustedDurationMonths,
                planDurationDays = effectivePlanDurationDays
            )

            val paymentMap = hashMapOf<String, Any?>(
                "id" to newPayment.id,
                "userId" to newPayment.userId,
                "userName" to newPayment.userName,
                "userEmail" to newPayment.userEmail,
                "userPhone" to newPayment.userPhone,
                "amount" to (if (isFreePlanSubmission) 0 else newPayment.amount),
                "currency" to "INR",
                "date" to newPayment.date,
                "utrRef" to newPayment.utrRef,
                "transactionId" to newPayment.utrRef,
                "screenshotUrl" to newPayment.screenshotUrl,
                "writingId" to newPayment.writingId,
                "paymentType" to newPayment.paymentType,
                "note" to newPayment.note,
                "status" to Payment.STATUS_PENDING,
                "paymentDate" to newPayment.paymentDate,
                "paymentTime" to newPayment.paymentTime,
                "planId" to trustedPlanId,
                "planName" to trustedPlanTitle,
                "planDurationMonths" to trustedDurationMonths,
                "planDurationDays" to newPayment.planDurationDays,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val submittedLiteratureMap = hashMapOf<String, Any?>(
                "submissionId" to writingId,
                "id" to writingId,
                "writingId" to writingId,
                "paymentId" to (if (!isMemberActive) effectivePaymentId else ""),
                "userId" to effectiveAuthorId,
                "authorName" to newWriting.authorName,
                "phone" to newWriting.authorPhone,
                "authorPhone" to newWriting.authorPhone,
                "email" to newWriting.authorEmail,
                "authorEmail" to newWriting.authorEmail,
                "address" to newWriting.authorLocation,
                "authorLocation" to newWriting.authorLocation,
                "authorBio" to newWriting.authorBio,
                "title" to newWriting.title,
                "category" to newWriting.category,
                "content" to newWriting.content,
                "bannerImageUrl" to newWriting.coverPhotoUrl,
                "coverPhotoUrl" to newWriting.coverPhotoUrl,
                "planId" to trustedPlanId,
                "planTitle" to trustedPlanTitle,
                "planDurationMonths" to trustedDurationMonths,
                "durationMonths" to trustedDurationMonths,
                "planPrice" to (if (trustedAmount % 1.0 == 0.0) trustedAmount.toInt() else trustedAmount),
                "amount" to trustedAmount,
                "currency" to "INR",
                "paymentRequired" to isPaymentRequired,
                "transactionId" to (if (isPaymentRequired) cleanTxId else null),
                "utrNumber" to (if (isPaymentRequired) cleanTxId else ""),
                "paymentScreenshotUrl" to (if (isPaymentRequired && cleanScreenshotUrl.isNotBlank()) cleanScreenshotUrl else null),
                "paymentStatus" to initialPaymentStatus,
                "status" to "PENDING",
                "membershipActivated" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "submitDate" to newWriting.submitDate,
                "approvedBy" to null,
                "approvedAt" to null
            )

            val writingMap = hashMapOf<String, Any?>(
                "id" to writingId,
                "paymentId" to (if (!isMemberActive) effectivePaymentId else ""),
                "planId" to trustedPlanId,
                "planTitle" to trustedPlanTitle,
                "durationMonths" to trustedDurationMonths,
                "title" to newWriting.title,
                "category" to newWriting.category,
                "content" to newWriting.content,
                "authorName" to newWriting.authorName,
                "authorEmail" to newWriting.authorEmail,
                "authorPhone" to newWriting.authorPhone,
                "authorLocation" to newWriting.authorLocation,
                "authorBio" to newWriting.authorBio,
                "authorPhotoUrl" to newWriting.authorPhotoUrl,
                "bannerImageUrl" to newWriting.coverPhotoUrl,
                "coverPhotoUrl" to newWriting.coverPhotoUrl,
                "status" to Writing.STATUS_PENDING,
                "isApproved" to false,
                "isPublished" to false,
                "submitDate" to newWriting.submitDate,
                "createdAt" to FieldValue.serverTimestamp(),
                "transactionId" to newWriting.transactionId,
                "utrNumber" to newWriting.transactionId,
                "paymentReference" to newWriting.transactionId,
                "paymentStatus" to (if (isMemberActive) Payment.STATUS_VERIFIED else Payment.STATUS_PENDING),
                "paymentScreenshotUrl" to newWriting.paymentScreenshotUrl,
                "paymentAmount" to newWriting.paymentAmount,
                "amount" to newWriting.paymentAmount,
                "currency" to "INR",
                "authorId" to effectiveAuthorId,
                "userId" to effectiveAuthorId,
                "uid" to effectiveAuthorId
            )

            if (isFreePlanSubmission) {
                // W-04: Atomic 6-Document Firestore Transaction for First-Time Free Trial Submission
                try {
                    ensureFirebaseInitialized()
                    val fs = FirebaseFirestore.getInstance()
                    val trialStartAt = System.currentTimeMillis() - 1000L
                    val trialEndAt = trialStartAt + User.FREE_TRIAL_DURATION_MILLIS

                    val uidClaimRef = fs.collection("trial_claims").document(effectiveAuthorId)
                    val emailClaimRef = fs.collection("trial_email_claims").document(verifiedCanonicalEmailHash)
                    val payRef = fs.collection("payments").document(effectivePaymentId)
                    val subLitRef = fs.collection("submitted_literatures").document(writingId)
                    val writingRef = fs.collection("writings").document(writingId)
                    val subRef = fs.collection("submissions").document(writingId)

                    val claimPayload = hashMapOf<String, Any?>(
                        "uid" to effectiveAuthorId,
                        "canonicalEmail" to verifiedCanonicalEmail,
                        "canonicalEmailHash" to verifiedCanonicalEmailHash,
                        "planId" to MembershipPlan.ID_FREE_1_MONTH,
                        "claimSource" to "self_free_submission",
                        "status" to "PENDING_APPROVAL",
                        "trialStartAt" to trialStartAt,
                        "trialEndAt" to trialEndAt,
                        "submissionId" to writingId,
                        "paymentId" to effectivePaymentId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    com.google.android.gms.tasks.Tasks.await(
                        fs.runTransaction { tx ->
                            val existingUidClaim = tx.get(uidClaimRef)
                            val existingEmailClaim = tx.get(emailClaimRef)
                            if (existingUidClaim.exists() || existingEmailClaim.exists()) {
                                throw IllegalStateException("ALREADY_CLAIMED_FREE_TRIAL")
                            }
                            tx.set(uidClaimRef, claimPayload)
                            tx.set(emailClaimRef, claimPayload)
                            tx.set(payRef, paymentMap)
                            tx.set(subLitRef, submittedLiteratureMap)
                            tx.set(writingRef, writingMap)
                            tx.set(subRef, writingMap)
                            null
                        },
                        15,
                        java.util.concurrent.TimeUnit.SECONDS
                    )

                    _hasClaimedFreeTrial.value = true
                    _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.PENDING
                } catch (e: Exception) {
                    val msg = e.message ?: ""
                    if (msg.contains("ALREADY_CLAIMED_FREE_TRIAL") || msg.contains("PERMISSION_DENIED")) {
                        _hasClaimedFreeTrial.value = true
                        _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED
                        return Result.failure(
                            Exception("এই অ্যাকাউন্ট বা ইমেইল থেকে ইতিমধ্যে ১ মাসের ফ্রি ট্রায়াল ব্যবহৃত হয়েছে। অনুগ্রহ করে একটি পেইড প্ল্যান নির্বাচন করুন।")
                        )
                    }
                    return Result.failure(
                        Exception("ফ্রি ট্রায়াল যাচাই করতে ইন্টারনেট সংযোগ প্রয়োজন। অনুগ্রহ করে সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।")
                    )
                }

                paymentDao.insertPayment(newPayment)
                writingDao.insertWriting(newWriting)
            } else {
                // Non-free submission: Commit to Firestore ('submitted_literatures', 'writings', 'submissions', and 'payments')
                // with coroutine-compatible non-blocking await() before returning success
                var updatedExistingPayment: Payment? = null
                var shouldInsertNewPayment = false

                if (!isMemberActive) {
                    val existingPayment = if (linkedPaymentId != null) paymentDao.getPaymentByIdDirect(linkedPaymentId) else null
                    if (existingPayment != null) {
                        updatedExistingPayment = existingPayment.copy(
                            writingId = writingId,
                            planId = trustedPlanId,
                            planName = trustedPlanTitle,
                            planDurationMonths = trustedDurationMonths,
                            planDurationDays = effectivePlanDurationDays,
                            amount = trustedAmount
                        )
                    } else {
                        shouldInsertNewPayment = true
                    }
                }

                if (hasActiveAuthenticatedFirebaseSession()) {
                    try {
                        val fs = FirebaseFirestore.getInstance()
                        withTimeout(15_000L) {
                            if (shouldInsertNewPayment) {
                                fs.collection("payments").document(effectivePaymentId).set(paymentMap).await()
                            } else if (updatedExistingPayment != null) {
                                val linkMap = hashMapOf<String, Any?>(
                                    "writingId" to writingId,
                                    "planId" to trustedPlanId,
                                    "planName" to trustedPlanTitle,
                                    "planDurationMonths" to trustedDurationMonths,
                                    "planDurationDays" to effectivePlanDurationDays,
                                    "amount" to trustedAmount
                                )
                                fs.collection("payments").document(updatedExistingPayment.id).set(linkMap, SetOptions.merge()).await()
                            }
                            fs.collection("submitted_literatures").document(writingId).set(submittedLiteratureMap).await()
                            fs.collection("writings").document(writingId).set(writingMap).await()
                            fs.collection("submissions").document(writingId).set(writingMap).await()
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        return Result.failure(
                            Exception("লেখা ক্লাউডে জমা দিতে সময়সীমা অতিক্রান্ত হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।", e)
                        )
                    } catch (e: Exception) {
                        return Result.failure(
                            Exception("লেখা ক্লাউডে জমা দেওয়া যায়নি: ${e.message ?: "ইন্টারনেট সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন"}", e)
                        )
                    }
                }

                if (updatedExistingPayment != null) {
                    paymentDao.insertPayment(updatedExistingPayment)
                } else if (shouldInsertNewPayment) {
                    paymentDao.insertPayment(newPayment)
                }
                writingDao.insertWriting(newWriting)
            }

            // Notify user of pending status
            val notification = NotificationItem(
                id = "notif_" + UUID.randomUUID().toString().take(8),
                userId = authorEmail.trim(),
                title = "লেখা ও সদস্যপদ যাচাইয়ের জন্য জমা হয়েছে",
                message = when {
                    isMemberActive -> "আপনার '${title}' লেখাটি এডমিন রিভিউতে পেন্ডিং অবস্থায় রাখা হয়েছে। এডমিন রিভিউ শেষে আপনাকে জানানো হবে।"
                    isFreePlanSubmission -> "আপনার '${title}' লেখা এবং ফ্রি সদস্যপদ (${trustedPlanTitle}) এডমিন যাচাইয়ের জন্য জমা হয়েছে। এডমিন অনুমোদনের পর সদস্যপদ ও লেখা সক্রিয় হবে।"
                    else -> "আপনার '${title}' লেখা এবং ₹${trustedAmount.toInt()} (${trustedPlanTitle}) পেমেন্ট রেফারেন্স ($cleanTxId) জমা হয়েছে। এডমিন পেমেন্ট যাচাইয়ের পর সদস্যপদ ও লেখা প্রকাশিত হবে।"
                },
                writingId = writingId
            )
            notificationDao.insertNotification(notification)

            Result.success(newWriting)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা জমা দিতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Audit Logger
    private suspend fun logAdminAction(
        admin: User,
        actionType: String,
        targetId: String,
        targetType: String,
        details: String
    ) {
        try {
            adminActionDao.insertAction(
                AdminAction(
                    id = "act_" + UUID.randomUUID().toString().take(8),
                    adminUid = admin.id,
                    adminEmail = admin.email,
                    actionType = actionType,
                    targetId = targetId,
                    targetType = targetType,
                    details = details,
                    createdAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            // Silently handle log errors
        }
    }

    // Admin Notice / Announcement Management
    suspend fun createNotice(
        title: String,
        message: String,
        imageUrl: String = "",
        expiresAt: Long = 0L,
        adminUserId: String
    ): Result<AppBanner> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি প্রকাশ করতে পারেন।"))
            }
            val creatorName = admin.name.ifBlank { admin.email }

            val noticeId = "notice_" + UUID.randomUUID().toString().take(8)
            val expiresAtCalc = if (expiresAt > 0) expiresAt else (System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000))
            val notice = AppBanner(
                id = noticeId,
                title = title.trim(),
                content = message.trim(),
                imageUrl = imageUrl.trim(),
                date = System.currentTimeMillis(),
                expiresAt = expiresAtCalc,
                isActive = true,
                createdBy = creatorName
            )

            val now = System.currentTimeMillis()
            val noticeMap = hashMapOf<String, Any?>(
                "id" to noticeId,
                "title" to notice.title,
                "content" to notice.content,
                "description" to notice.content,
                "message" to notice.content,
                "imageUrl" to notice.imageUrl,
                "type" to "admin",
                "status" to "published",
                "isPublished" to true,
                "isActive" to true,
                "date" to notice.date,
                "createdAt" to notice.date,
                "updatedAt" to now,
                "expiresAt" to notice.expiresAt,
                "createdBy" to notice.createdBy,
                "authorId" to adminUserId,
                "authorEmail" to (admin?.email ?: "")
            )

            ensureFirebaseInitialized()

            val authUid = ensureFirebaseAuth()
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_WRITE_START: docId=$noticeId, path=notices/$noticeId, authUid=$authUid, adminUserId=$adminUserId")

            // 1. Mandatory Remote Write First: Push to Cloud Firestore 'notices' collection
            val fs = FirebaseFirestore.getInstance()
            val task = fs.collection("notices").document(noticeId).set(noticeMap)
            com.google.android.gms.tasks.Tasks.await(task, 15, java.util.concurrent.TimeUnit.SECONDS)
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_WRITE_SUCCESS: docId=$noticeId, title=${notice.title}")

            // 2. Only after confirmed successful Firestore write, sync to local Room DB
            appBannerDao.deleteBannerById("init_welcome_banner")
            appBannerDao.insertBanner(notice)
            android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: documentId=$noticeId, title='${notice.title}'")

            if (admin != null && admin.role == User.ROLE_ADMIN) {
                logAdminAction(
                    admin = admin,
                    actionType = "create_notice",
                    targetId = notice.id,
                    targetType = "notice",
                    details = "বিজ্ঞপ্তি শিরোনাম: ${notice.title}"
                )
            }

            Result.success(notice)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "createNotice error: ${e.javaClass.name} - ${e.message}", e)
            Result.failure(Exception("ফায়ারস্টোরে নোটিশ পাবলিশ ব্যর্থ হয়েছে: ${e.message ?: "ক্লাউড সংযোগ চেক করুন"}", e))
        }
    }

    suspend fun updateNotice(
        notice: AppBanner,
        adminUserId: String
    ): Result<Boolean> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি পরিবর্তন করতে পারেন।"))
            }

            ensureFirebaseInitialized()
            val authUid = ensureFirebaseAuth()
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_UPDATE_START: docId=${notice.id}, authUid=$authUid")

            val now = System.currentTimeMillis()
            val noticeMap = hashMapOf<String, Any?>(
                "id" to notice.id,
                "title" to notice.title,
                "content" to notice.content,
                "description" to notice.content,
                "message" to notice.content,
                "imageUrl" to notice.imageUrl,
                "type" to "admin",
                "status" to if (notice.isActive) "published" else "unpublished",
                "isPublished" to notice.isActive,
                "isActive" to notice.isActive,
                "date" to notice.date,
                "updatedAt" to now,
                "expiresAt" to notice.expiresAt,
                "createdBy" to notice.createdBy
            )

            // 1. Mandatory Remote Write to Cloud Firestore FIRST
            val task = FirebaseFirestore.getInstance().collection("notices").document(notice.id).set(noticeMap, SetOptions.merge())
            com.google.android.gms.tasks.Tasks.await(task, 15, java.util.concurrent.TimeUnit.SECONDS)
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_WRITE_SUCCESS: docId=${notice.id}, updated status=${if (notice.isActive) "published" else "unpublished"}")

            // 2. Only after confirmed remote write, sync to local Room DB
            appBannerDao.updateBanner(notice)
            android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: noticeId=${notice.id} updated in local Room DB")

            if (admin != null && admin.role == User.ROLE_ADMIN) {
                logAdminAction(
                    admin = admin,
                    actionType = "edit_notice",
                    targetId = notice.id,
                    targetType = "notice",
                    details = "বিজ্ঞপ্তি সংশোধন: ${notice.title} (Status: ${if (notice.isActive) "Published" else "Unpublished"})"
                )
            }

            Result.success(true)
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "updateNotice error: ${e.message}")
            Result.failure(Exception("ফায়ারস্টোরে নোটিশ আপডেট ব্যর্থ হয়েছে: ${e.message ?: "ক্লাউড সংযোগ চেক করুন"}", e))
        }
    }

    suspend fun deleteNotice(
        noticeId: String,
        adminUserId: String
    ): Result<Boolean> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি মুছে ফেলতে পারেন।"))
            }

            ensureFirebaseInitialized()
            val authUid = ensureFirebaseAuth()
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_DELETE_START: docId=$noticeId, authUid=$authUid")

            // 1. Mandatory Remote Deletion from Cloud Firestore FIRST
            val task = FirebaseFirestore.getInstance().collection("notices").document(noticeId).delete()
            com.google.android.gms.tasks.Tasks.await(task, 15, java.util.concurrent.TimeUnit.SECONDS)
            android.util.Log.d("LiteratureRepository", "NOTICE_FIRESTORE_WRITE_SUCCESS: deleted docId=$noticeId")

            // 2. Only after confirmed remote deletion, delete from local Room DB
            appBannerDao.deleteBannerById(noticeId)
            android.util.Log.d("LiteratureRepository", "NOTICE_ROOM_UPSERT: noticeId=$noticeId deleted from local Room DB")

            if (admin != null && admin.role == User.ROLE_ADMIN) {
                logAdminAction(
                    admin = admin,
                    actionType = "delete_notice",
                    targetId = noticeId,
                    targetType = "notice",
                    details = "বিজ্ঞপ্তি স্থায়ীভাবে মুছে ফেলা হয়েছে (ID: $noticeId)"
                )
            }

            Result.success(true)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "deleteNotice error: ${e.message}", e)
            Result.failure(Exception("ফায়ারস্টোর থেকে নোটিশ মোছা ব্যর্থ হয়েছে: ${e.message ?: "ক্লাউড সংযোগ চেক করুন"}", e))
        }
    }

    private data class FreeTrialAtomicOutcome(
        val startAt: Long,
        val expiresAt: Long,
        val skippedForPaidOrLifetime: Boolean = false,
        val updatedSubmittedLiteratureInBatch: Boolean = false,
        val updatedPaymentIdInBatch: String? = null
    )

    /**
     * C06: Cloud-First Atomic Free Trial Approval Engine (States A, B, C, D).
     * Strictly honors `trial_claims/{uid}` immutability (`allow update: if false`),
     * `firestore.rules` `isSafeAdminUserUpdate` (`getAfter` on `submitted_literatures` or
     * `existsAfter` on `trial_claims`), strict 30-day window, and zero local mutation on failure.
     */
    private suspend fun executeAtomicFreeTrialApproval(
        targetUser: User,
        adminUserId: String,
        approvedPlanName: String,
        paymentId: String? = null,
        submissionId: String? = null,
        coverPhotoUrl: String = "",
        rejectIfPaidOrLifetime: Boolean = true
    ): Result<FreeTrialAtomicOutcome> = withContext(Dispatchers.IO) {
        try {
            if (!ensureFirebaseInitialized()) {
                return@withContext Result.failure(Exception("ফায়ারবেস সংযোগ উপলব্ধ নয়। ফ্রি ট্রায়াল অনুমোদনের জন্য ইন্টারনেট প্রয়োজন।"))
            }
            val fs = FirebaseFirestore.getInstance()
            val uid = targetUser.id.trim()
            if (uid.isBlank()) {
                return@withContext Result.failure(Exception("সংশ্লিষ্ট ইউজার UID পাওয়া যায়নি।"))
            }

            // 1. Pre-check cloud state across users, trial_claims, trial_email_claims, and submitted_literatures
            val userSnap = com.google.android.gms.tasks.Tasks.await(
                fs.collection("users").document(uid).get(),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )
            val cloudEmail = userSnap.getString("email")?.takeIf { it.isNotBlank() } ?: targetUser.email
            val canonicalEmail = User.normalizeCanonicalEmailOrNull(cloudEmail)
            val canonicalEmailHash = User.canonicalEmailHashOrNull(cloudEmail)

            // State D check: Active Paid or Lifetime member non-downgrade guard
            val nowCheck = System.currentTimeMillis()
            val cloudStatus = userSnap.getString("membershipStatus") ?: targetUser.membershipStatus
            val cloudPlanId = userSnap.getString("activePlanId") ?: targetUser.activePlanId
            val cloudExpires = userSnap.getLong("membershipExpiresAt") ?: targetUser.membershipExpiresAt
            val cloudHasPaid = userSnap.getBoolean("hasPaidRegistration") ?: targetUser.hasPaidRegistration
            val cloudRole = userSnap.getString("role") ?: targetUser.role
            val cloudIsSuper = userSnap.getBoolean("isSuperAdmin") ?: targetUser.isSuperAdmin
            val isPaidOrLifetime = cloudHasPaid ||
                cloudIsSuper ||
                cloudRole in listOf("admin", "super_admin", "cms_manager") ||
                cloudStatus in listOf("lifetime", "admin_lifetime") ||
                cloudPlanId in listOf("lifetime", "admin_lifetime", "plan_lifetime") ||
                (cloudStatus.equals("active", ignoreCase = true) && cloudExpires > nowCheck) ||
                targetUser.isLifetimeAccess() ||
                (targetUser.membershipStatus.equals("active", ignoreCase = true) && targetUser.isMembershipActive())

            if (isPaidOrLifetime) {
                return@withContext if (rejectIfPaidOrLifetime) {
                    Result.failure(Exception("সক্রিয় পেইড বা আজীবন সদস্যকে ফ্রি ট্রায়ালে ডাউনগ্রেড করা যাবে না।"))
                } else {
                    Result.success(FreeTrialAtomicOutcome(0L, 0L, skippedForPaidOrLifetime = true))
                }
            }

            if (cloudStatus.equals("active_free", ignoreCase = true)) {
                return@withContext Result.failure(Exception("এই ব্যবহারকারীর ফ্রি ট্রায়াল ইতিমধ্যে সক্রিয় করা হয়েছে।"))
            }

            val trialClaimRef = fs.collection("trial_claims").document(uid)
            val trialClaimSnap = com.google.android.gms.tasks.Tasks.await(
                trialClaimRef.get(),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )
            val emailClaimSnap = if (!canonicalEmailHash.isNullOrBlank()) {
                com.google.android.gms.tasks.Tasks.await(
                    fs.collection("trial_email_claims").document(canonicalEmailHash).get(),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } else {
                null
            }

            val freeSubDocId = "free_trial_sub_$uid"
            val freeSubRef = fs.collection("submitted_literatures").document(freeSubDocId)
            val freeSubSnap = com.google.android.gms.tasks.Tasks.await(
                freeSubRef.get(),
                10,
                java.util.concurrent.TimeUnit.SECONDS
            )

            val startAt = System.currentTimeMillis() - 1000L
            val strictTrialExpiry = startAt + User.FREE_TRIAL_DURATION_MILLIS
            val nextRole = if (targetUser.role == User.ROLE_USER) User.ROLE_WRITER else targetUser.role
            val effectivePayId = paymentId?.takeIf { it.isNotBlank() }

            val userUpdateMap = hashMapOf<String, Any?>(
                "isVerifiedMember" to true,
                "subscriptionValidUntil" to strictTrialExpiry,
                "hasPaidRegistration" to false,
                "activePlanId" to MembershipPlan.ID_FREE_1_MONTH,
                "activePlanName" to approvedPlanName,
                "membershipStartAt" to startAt,
                "membershipExpiresAt" to strictTrialExpiry,
                "membershipStatus" to "active_free",
                "role" to nextRole
            )
            if (effectivePayId != null) {
                userUpdateMap["activePaymentId"] = effectivePayId
            }

            val payUpdateMap = hashMapOf<String, Any?>(
                "status" to Payment.STATUS_VERIFIED,
                "verificationDate" to startAt,
                "verifiedAt" to startAt,
                "verifiedByAdminId" to adminUserId,
                "verifiedBy" to adminUserId,
                "membershipStartAt" to startAt,
                "membershipExpiresAt" to strictTrialExpiry
            )

            // State A: Pending Free Trial Claim exists -> Atomic batch updates submitted_literatures + users (+ optional payment).
            // NEVER updates trial_claims/{uid} (immutable per firestore.rules).
            if (trialClaimSnap.exists()) {
                val claimStatus = trialClaimSnap.getString("status") ?: ""
                val freeSubAlreadyActivated = freeSubSnap.getBoolean("membershipActivated") == true
                if (claimStatus == "PENDING_APPROVAL" && freeSubSnap.exists() && !freeSubAlreadyActivated) {
                    val batch = fs.batch()
                    val subLitUpdate = hashMapOf<String, Any?>(
                        "status" to "STATUS_APPROVED",
                        "paymentStatus" to "VERIFIED",
                        "membershipActivated" to true,
                        "approvedBy" to adminUserId,
                        "approvedAt" to startAt,
                        "approvalDate" to startAt
                    )
                    if (coverPhotoUrl.isNotBlank()) {
                        subLitUpdate["bannerImageUrl"] = coverPhotoUrl
                        subLitUpdate["coverPhotoUrl"] = coverPhotoUrl
                    }
                    batch.set(freeSubRef, subLitUpdate, SetOptions.merge())
                    batch.set(fs.collection("users").document(uid), userUpdateMap, SetOptions.merge())
                    var updatedPayId: String? = null
                    if (effectivePayId != null) {
                        val paySnap = com.google.android.gms.tasks.Tasks.await(
                            fs.collection("payments").document(effectivePayId).get(),
                            10,
                            java.util.concurrent.TimeUnit.SECONDS
                        )
                        if (paySnap.exists() && paySnap.getString("status") != Payment.STATUS_VERIFIED) {
                            batch.set(fs.collection("payments").document(effectivePayId), payUpdateMap, SetOptions.merge())
                            updatedPayId = effectivePayId
                        }
                    }
                    com.google.android.gms.tasks.Tasks.await(batch.commit(), 15, java.util.concurrent.TimeUnit.SECONDS)
                    return@withContext Result.success(
                        FreeTrialAtomicOutcome(
                            startAt = startAt,
                            expiresAt = strictTrialExpiry,
                            updatedSubmittedLiteratureInBatch = true,
                            updatedPaymentIdInBatch = updatedPayId
                        )
                    )
                }

                // State C: Already claimed / already activated / invalid state
                return@withContext Result.failure(
                    Exception("এই অ্যাকাউন্টে ইতিমধ্যে ফ্রি ট্রায়াল গ্রহণ বা অনুমোদন করা হয়েছে। পুনরায় অনুমোদন সম্ভব নয়।")
                )
            }

            // State C (Email collision): trial_email_claims already exists for this canonical email
            if (emailClaimSnap != null && emailClaimSnap.exists()) {
                return@withContext Result.failure(
                    Exception("এই ইমেইল ঠিকানা থেকে ইতিমধ্যে ফ্রি ট্রায়াল গ্রহণ করা হয়েছে। পুনরায় অনুমোদন সম্ভব নয়।")
                )
            }

            // State B (Legacy): Neither trial_claims/{uid} nor trial_email_claims/{emailHash} exists ->
            // Single atomic 4-document batch creates both immutable locks + activates users/{uid} + updates payment or submission.
            if (canonicalEmail.isNullOrBlank() || canonicalEmailHash.isNullOrBlank()) {
                return@withContext Result.failure(
                    Exception("ফ্রি ট্রায়াল অনুমোদনের জন্য ব্যবহারকারীর বৈধ ইমেইল ঠিকানা প্রয়োজন।")
                )
            }

            val claimPayload = hashMapOf<String, Any?>(
                "uid" to uid,
                "planId" to MembershipPlan.ID_FREE_1_MONTH,
                "canonicalEmail" to canonicalEmail,
                "canonicalEmailHash" to canonicalEmailHash,
                "claimSource" to "admin_free_approval",
                "status" to "CLAIMED",
                "trialStartAt" to startAt,
                "trialEndAt" to strictTrialExpiry,
                "approvedBy" to adminUserId,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val emailClaimPayload = hashMapOf<String, Any?>(
                "uid" to uid,
                "planId" to MembershipPlan.ID_FREE_1_MONTH,
                "canonicalEmail" to canonicalEmail,
                "canonicalEmailHash" to canonicalEmailHash,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = fs.batch()
            batch.set(trialClaimRef, claimPayload)
            batch.set(fs.collection("trial_email_claims").document(canonicalEmailHash), emailClaimPayload)
            batch.set(fs.collection("users").document(uid), userUpdateMap, SetOptions.merge())

            var updatedPayId: String? = null
            var updatedSubLit = false
            if (effectivePayId != null) {
                val paySnap = com.google.android.gms.tasks.Tasks.await(
                    fs.collection("payments").document(effectivePayId).get(),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
                if (paySnap.exists() && paySnap.getString("status") != Payment.STATUS_VERIFIED) {
                    batch.set(fs.collection("payments").document(effectivePayId), payUpdateMap, SetOptions.merge())
                    updatedPayId = effectivePayId
                }
            } else if (!submissionId.isNullOrBlank()) {
                val subLitRef = fs.collection("submitted_literatures").document(submissionId)
                val subSnap = com.google.android.gms.tasks.Tasks.await(
                    subLitRef.get(),
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
                if (subSnap.exists() && subSnap.getBoolean("membershipActivated") != true) {
                    val subLitUpdate = hashMapOf<String, Any?>(
                        "status" to "STATUS_APPROVED",
                        "paymentStatus" to "VERIFIED",
                        "membershipActivated" to true,
                        "approvedBy" to adminUserId,
                        "approvedAt" to startAt,
                        "approvalDate" to startAt
                    )
                    batch.set(subLitRef, subLitUpdate, SetOptions.merge())
                    updatedSubLit = true
                }
            }

            com.google.android.gms.tasks.Tasks.await(batch.commit(), 15, java.util.concurrent.TimeUnit.SECONDS)
            Result.success(
                FreeTrialAtomicOutcome(
                    startAt = startAt,
                    expiresAt = strictTrialExpiry,
                    updatedSubmittedLiteratureInBatch = updatedSubLit,
                    updatedPaymentIdInBatch = updatedPayId
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "executeAtomicFreeTrialApproval failed: ${e.message}", e)
            Result.failure(Exception("ফ্রি ট্রায়াল অনুমোদন ক্লাউডে সম্পন্ন হয়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    // Admin Approval & Review System (STRICT ROLE LOCK)
    suspend fun approveWriting(
        writingId: String,
        adminUserId: String,
        skipMembershipActivation: Boolean = false,
        skipSubmittedLiteratureUpdate: Boolean = false
    ): Result<Boolean> {
        return try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন লেখা অনুমোদন করতে পারেন।"))
            }

            val writing = writingDao.getWritingByIdDirect(writingId)
            if (writing != null) {
                // W-05: Idempotency check — prevent duplicate approval of an already approved writing
                if (writing.status == Writing.STATUS_APPROVED) {
                    return Result.failure(Exception("এই লেখাটি ইতিমধ্যে অনুমোদিত হয়েছে। পুনরায় অনুমোদন করা যাবে না।"))
                }

                var effectiveAuthorId = writing.authorId
                if (effectiveAuthorId.isBlank() && writing.authorEmail.isNotBlank()) {
                    val authorUser = userDao.getUserByEmailDirect(writing.authorEmail)
                    if (authorUser != null && authorUser.id.isNotBlank()) {
                        effectiveAuthorId = authorUser.id
                    }
                }

                var effectiveAuthorPhoto = writing.authorPhotoUrl
                if (effectiveAuthorPhoto.isBlank()) {
                    val authorUser = if (effectiveAuthorId.isNotBlank()) userDao.getUserByIdDirect(effectiveAuthorId) else userDao.getUserByEmailDirect(writing.authorEmail)
                    if (authorUser != null && authorUser.photoUrl.isNotBlank()) {
                        effectiveAuthorPhoto = authorUser.photoUrl
                    }
                }

                val isFreeTrialSubmission = writing.id.startsWith("free_trial_sub_") || writing.transactionId == "FREE_TRIAL"

                val author = (if (effectiveAuthorId.isNotBlank()) userDao.getUserByIdDirect(effectiveAuthorId) else null)
                    ?: userDao.getUserByEmailDirect(writing.authorEmail)

                // Resolve matching payments (read-only first so we never mutate Room before cloud atomic batch)
                var approvedDurationMonths = 1
                var approvedPlanId = if (isFreeTrialSubmission) MembershipPlan.ID_FREE_1_MONTH else MembershipPlan.PLAN_1_MONTH
                var approvedPlanName = if (isFreeTrialSubmission) "১ মাসের ফ্রি ট্রায়াল" else "১ মাস"
                val matchedPayments = mutableListOf<Payment>()
                if (!skipMembershipActivation) {
                    val allLocalPayments = paymentDao.getAllPaymentsDirect()
                    for (pay in allLocalPayments) {
                        val matchesWriting = pay.writingId == writingId ||
                            (writing.transactionId.isNotBlank() && writing.transactionId != "FREE_TRIAL" && pay.utrRef == writing.transactionId) ||
                            (isFreeTrialSubmission && pay.id == "free_trial_pay_${effectiveAuthorId}")
                        if (matchesWriting) {
                            matchedPayments.add(pay)
                            if (pay.planDurationMonths > 0) approvedDurationMonths = pay.planDurationMonths
                            if (pay.planId.isNotBlank()) approvedPlanId = pay.planId
                            if (pay.planName.isNotBlank()) approvedPlanName = pay.planName
                        }
                    }
                }
                val hasLinkedPlanPayment = matchedPayments.isNotEmpty()
                val isFreeApproval = isFreeTrialSubmission ||
                    approvedPlanId == MembershipPlan.ID_FREE_1_MONTH ||
                    approvedPlanId == MembershipPlan.PLAN_FREE

                // C06 Cloud-First Atomic Free Trial Approval BEFORE any Room mutation
                var freeTrialOutcome: FreeTrialAtomicOutcome? = null
                if (!skipMembershipActivation && isFreeApproval && author != null) {
                    val linkedFreePayId = matchedPayments.firstOrNull()?.id
                        ?: if (isFreeTrialSubmission && effectiveAuthorId.isNotBlank()) "free_trial_pay_$effectiveAuthorId" else null
                    val atomicRes = executeAtomicFreeTrialApproval(
                        targetUser = author,
                        adminUserId = adminUserId,
                        approvedPlanName = approvedPlanName,
                        paymentId = linkedFreePayId,
                        submissionId = writingId,
                        coverPhotoUrl = writing.coverPhotoUrl,
                        rejectIfPaidOrLifetime = false
                    )
                    if (atomicRes.isFailure) {
                        return Result.failure(atomicRes.exceptionOrNull() ?: Exception("ফ্রি ট্রায়াল অনুমোদন ব্যর্থ হয়েছে।"))
                    }
                    freeTrialOutcome = atomicRes.getOrNull()
                }

                val approved = writing.copy(
                    status = Writing.STATUS_APPROVED,
                    approvalDate = freeTrialOutcome?.startAt?.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    reviewNotes = "এডমিন কর্তৃক অনুমোদিত।",
                    authorId = effectiveAuthorId,
                    authorPhotoUrl = effectiveAuthorPhoto
                )

                val updateMap = hashMapOf<String, Any?>(
                    "status" to Writing.STATUS_APPROVED,
                    "isApproved" to true,
                    "isPublished" to true,
                    "paymentStatus" to Payment.STATUS_VERIFIED,
                    "approvalDate" to approved.approvalDate,
                    "reviewNotes" to approved.reviewNotes,
                    "authorPhotoUrl" to effectiveAuthorPhoto,
                    "bannerImageUrl" to approved.coverPhotoUrl,
                    "coverPhotoUrl" to approved.coverPhotoUrl
                )
                if (effectiveAuthorId.isNotBlank()) {
                    updateMap["authorId"] = effectiveAuthorId
                    updateMap["userId"] = effectiveAuthorId
                    updateMap["uid"] = effectiveAuthorId
                }

                if (hasActiveAuthenticatedFirebaseSession()) {
                    try {
                        val fs = FirebaseFirestore.getInstance()
                        withTimeout(15_000L) {
                            fs.collection("writings").document(writingId).set(updateMap, SetOptions.merge()).await()
                            fs.collection("submissions").document(writingId).set(updateMap, SetOptions.merge()).await()
                            val alreadyUpdatedSubLit = skipSubmittedLiteratureUpdate ||
                                (freeTrialOutcome?.updatedSubmittedLiteratureInBatch == true)
                            if (!alreadyUpdatedSubLit) {
                                val subLitDoc = fs.collection("submitted_literatures").document(writingId).get().await()
                                if (subLitDoc.exists()) {
                                    fs.collection("submitted_literatures").document(writingId).set(
                                        mapOf(
                                            "status" to "STATUS_APPROVED",
                                            "paymentStatus" to "VERIFIED",
                                            "membershipActivated" to true,
                                            "approvedBy" to adminUserId,
                                            "approvedAt" to approved.approvalDate,
                                            "approvalDate" to approved.approvalDate,
                                            "bannerImageUrl" to approved.coverPhotoUrl,
                                            "coverPhotoUrl" to approved.coverPhotoUrl
                                        ),
                                        SetOptions.merge()
                                    ).await()
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        return Result.failure(Exception("লেখা ক্লাউডে প্রকাশ করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
                    } catch (e: Exception) {
                        return Result.failure(Exception("লেখা ক্লাউডে প্রকাশ ব্যর্থ হয়েছে: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
                    }
                }

                writingDao.updateWriting(approved)

                if (!skipMembershipActivation) {
                    try {
                        val nowMillis = freeTrialOutcome?.startAt?.takeIf { it > 0L } ?: (System.currentTimeMillis() - 1000L)
                        for (pay in matchedPayments) {
                            val isFreePay = isFreeTrialSubmission || pay.utrRef == "FREE_TRIAL" ||
                                pay.planId == MembershipPlan.ID_FREE_1_MONTH || pay.planId == MembershipPlan.PLAN_FREE
                            val calcExpiry = if (isFreePay) {
                                freeTrialOutcome?.expiresAt?.takeIf { it > 0L } ?: (nowMillis + User.FREE_TRIAL_DURATION_MILLIS)
                            } else {
                                MembershipPlan.calculateCalendarMonthExpiry(nowMillis, approvedDurationMonths)
                            }
                            if (pay.status != Payment.STATUS_VERIFIED) {
                                val verifiedPay = pay.copy(
                                    status = Payment.STATUS_VERIFIED,
                                    verificationDate = nowMillis,
                                    verifiedByAdminId = adminUserId,
                                    membershipStartAt = nowMillis,
                                    membershipExpiresAt = calcExpiry
                                )
                                if (hasActiveAuthenticatedFirebaseSession() && freeTrialOutcome?.updatedPaymentIdInBatch != pay.id) {
                                    val payMap = hashMapOf<String, Any?>(
                                        "status" to Payment.STATUS_VERIFIED,
                                        "verificationDate" to verifiedPay.verificationDate,
                                        "verifiedByAdminId" to adminUserId,
                                        "membershipStartAt" to nowMillis,
                                        "membershipExpiresAt" to calcExpiry
                                    )
                                    withTimeout(15_000L) {
                                        FirebaseFirestore.getInstance().collection("payments").document(pay.id).set(payMap, SetOptions.merge()).await()
                                    }
                                }
                                paymentDao.updatePayment(verifiedPay)
                            }
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                    } catch (e: Exception) {
                        // Safe fallback for non-free local payment sync
                    }
                }

                // Log Audit
                logAdminAction(
                    admin = admin,
                    actionType = "approve_writing",
                    targetId = writingId,
                    targetType = "writing",
                    details = "অনুমোদিত লেখা: '${writing.title}' (লেখক: ${writing.authorName})"
                )

                // C-02 & C-03 & C06: Sync author membership to local Room (Free Trial already committed atomically to Firestore above)
                if (!skipMembershipActivation && author != null) {
                    val isAlreadyActiveMember = author.isLifetimeAccess() || author.isMembershipActive()
                    val shouldActivateMembership = hasLinkedPlanPayment || isFreeTrialSubmission || !isAlreadyActiveMember
                    if (shouldActivateMembership) {
                        val isLifetime = author.isLifetimeAccess()
                        val isActivePaid = author.membershipStatus.equals("active", ignoreCase = true) && author.isMembershipActive()

                        if (isFreeApproval && (isLifetime || isActivePaid || freeTrialOutcome?.skippedForPaidOrLifetime == true)) {
                            approvedPlanName = author.effectiveDisplayPlanName()
                        } else if (isFreeApproval && freeTrialOutcome != null) {
                            val updatedAuthor = author.copy(
                                isVerifiedMember = true,
                                subscriptionValidUntil = freeTrialOutcome.expiresAt,
                                hasPaidRegistration = false,
                                activePlanId = MembershipPlan.ID_FREE_1_MONTH,
                                activePlanName = approvedPlanName,
                                membershipStartAt = freeTrialOutcome.startAt,
                                membershipExpiresAt = freeTrialOutcome.expiresAt,
                                membershipStatus = "active_free",
                                role = if (author.role == User.ROLE_USER) User.ROLE_WRITER else author.role
                            )
                            userDao.updateUser(updatedAuthor)
                        } else if (!isFreeApproval) {
                            // Paid Plan Approval: preserve calendar-month calculation & lifetime status
                            val startAt = System.currentTimeMillis()
                            val calculatedExpiry = MembershipPlan.calculateCalendarMonthExpiry(startAt, approvedDurationMonths)
                            val finalExpiry = maxOf(author.membershipExpiresAt, author.subscriptionValidUntil, calculatedExpiry)
                            val updatedAuthor = author.copy(
                                isVerifiedMember = true,
                                subscriptionValidUntil = finalExpiry,
                                hasPaidRegistration = isLifetime,
                                activePlanId = if (isLifetime) author.activePlanId else approvedPlanId,
                                activePlanName = if (isLifetime) author.activePlanName else approvedPlanName,
                                membershipStartAt = if (author.membershipStartAt > 0L) author.membershipStartAt else startAt,
                                membershipExpiresAt = finalExpiry,
                                membershipStatus = if (isLifetime) "lifetime" else "active",
                                role = if (author.role == User.ROLE_USER) User.ROLE_WRITER else author.role
                            )
                            if (hasActiveAuthenticatedFirebaseSession()) {
                                try {
                                    val uMap = hashMapOf<String, Any?>(
                                        "isVerifiedMember" to true,
                                        "subscriptionValidUntil" to finalExpiry,
                                        "activePlanId" to updatedAuthor.activePlanId,
                                        "activePlanName" to updatedAuthor.activePlanName,
                                        "membershipStartAt" to updatedAuthor.membershipStartAt,
                                        "membershipExpiresAt" to finalExpiry,
                                        "membershipStatus" to updatedAuthor.membershipStatus,
                                        "role" to updatedAuthor.role
                                    )
                                    withTimeout(15_000L) {
                                        FirebaseFirestore.getInstance().collection("users").document(updatedAuthor.id).set(uMap, SetOptions.merge()).await()
                                    }
                                } catch (e: CancellationException) {
                                    if (e !is TimeoutCancellationException) throw e
                                } catch (e: Exception) {
                                    // Safe fallback
                                }
                            }
                            userDao.updateUser(updatedAuthor)
                        }
                    } else {
                        approvedPlanName = author.effectiveDisplayPlanName()
                    }
                }

                // Notify author
                notificationDao.insertNotification(
                    NotificationItem(
                        id = "notif_" + UUID.randomUUID().toString().take(8),
                        userId = writing.authorEmail,
                        title = "লেখা প্রকাশিত হয়েছে! 🎉",
                        message = "অভিনন্দন! আপনার '${writing.title}' লেখাটি এডমিন কর্তৃক অনুমোদিত ও প্রকাশিত হয়েছে। আপনার $approvedPlanName লেখক সদস্যপদ সক্রিয়!",
                        writingId = writing.id
                    )
                )
                Result.success(true)
            } else {
                Result.failure(Exception("লেখাটি খুঁজে পাওয়া যায়নি।"))
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা প্রকাশে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectWriting(writingId: String, reason: String, adminUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন পর্যালোচনা পরিচালনা করতে পারেন।"))
            }

            val writing = writingDao.getWritingByIdDirect(writingId)
                ?: return@withContext Result.failure(Exception("লেখাটি খুঁজে পাওয়া যায়নি।"))

            val rejected = writing.copy(
                status = Writing.STATUS_REJECTED,
                reviewNotes = reason.ifBlank { "নিয়মাবলী অনুসরণ না করায় প্রত্যাখ্যান করা হয়েছে।" }
            )

            if (hasActiveAuthenticatedFirebaseSession()) {
                val fs = FirebaseFirestore.getInstance()
                val updateMap = hashMapOf<String, Any?>(
                    "status" to Writing.STATUS_REJECTED,
                    "isApproved" to false,
                    "isPublished" to false,
                    "reviewNotes" to rejected.reviewNotes
                )
                val subLitUpdateMap = hashMapOf<String, Any?>(
                    "status" to "STATUS_REJECTED",
                    "reviewNotes" to rejected.reviewNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                withTimeout(15_000L) {
                    fs.collection("writings").document(writingId).set(updateMap, SetOptions.merge()).await()
                    fs.collection("submissions").document(writingId).set(updateMap, SetOptions.merge()).await()
                    val subLitDoc = fs.collection("submitted_literatures").document(writingId).get().await()
                    if (subLitDoc.exists()) {
                        fs.collection("submitted_literatures").document(writingId).set(subLitUpdateMap, SetOptions.merge()).await()
                    }
                }
            }

            writingDao.updateWriting(rejected)

            // Log Audit
            logAdminAction(
                admin = admin,
                actionType = "reject_writing",
                targetId = writingId,
                targetType = "writing",
                details = "প্রত্যাখ্যাত লেখা: '${writing.title}' (কারণ: ${rejected.reviewNotes})"
            )

            notificationDao.insertNotification(
                NotificationItem(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = writing.authorEmail,
                    title = "লেখা প্রত্যাখ্যান করা হয়েছে",
                    message = "আপনার '${writing.title}' লেখাটি বাতিল করা হয়েছে। কারণ: ${rejected.reviewNotes}",
                    writingId = writing.id
                )
            )
            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা প্রত্যাখ্যান ক্লাউডে সংরক্ষণ করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("লেখা প্রত্যাখ্যান ক্লাউডে সংরক্ষণ করা যায়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    suspend fun requestCorrection(writingId: String, notes: String, adminUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন সংশোধনের অনুরোধ পাঠাতে পারেন।"))
            }

            val writing = writingDao.getWritingByIdDirect(writingId)
                ?: return@withContext Result.failure(Exception("লেখাটি খুঁজে পাওয়া যায়নি।"))

            val correction = writing.copy(
                status = Writing.STATUS_CORRECTION,
                reviewNotes = notes
            )

            if (hasActiveAuthenticatedFirebaseSession()) {
                val fs = FirebaseFirestore.getInstance()
                val updateMap = hashMapOf<String, Any?>(
                    "status" to Writing.STATUS_CORRECTION,
                    "isApproved" to false,
                    "isPublished" to false,
                    "reviewNotes" to notes
                )
                val subLitUpdateMap = hashMapOf<String, Any?>(
                    "status" to Writing.STATUS_CORRECTION,
                    "reviewNotes" to notes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                withTimeout(15_000L) {
                    fs.collection("writings").document(writingId).set(updateMap, SetOptions.merge()).await()
                    fs.collection("submissions").document(writingId).set(updateMap, SetOptions.merge()).await()
                    val subLitDoc = fs.collection("submitted_literatures").document(writingId).get().await()
                    if (subLitDoc.exists()) {
                        fs.collection("submitted_literatures").document(writingId).set(subLitUpdateMap, SetOptions.merge()).await()
                    }
                }
            }

            writingDao.updateWriting(correction)

            logAdminAction(
                admin = admin,
                actionType = "correction_request",
                targetId = writingId,
                targetType = "writing",
                details = "সংশোধনের অনুরোধ: '${writing.title}' (নোট: $notes)"
            )

            notificationDao.insertNotification(
                NotificationItem(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = writing.authorEmail,
                    title = "লেখায় সংশোধন প্রয়োজন",
                    message = "আপনার '${writing.title}' লেখাটিতে এডমিন সংশোধনের অনুরোধ করেছেন: $notes",
                    writingId = writing.id
                )
            )
            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("সংশোধনের অনুরোধ ক্লাউডে সংরক্ষণ করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("সংশোধনের অনুরোধ ক্লাউডে সংরক্ষণ করা যায়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    suspend fun deleteWriting(writingId: String, adminUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন লেখা মুছে ফেলতে পারেন। সাধারণ ইউজার বা লেখকদের মুছে ফেলার অনুমতি নেই।"))
            }

            val writing = writingDao.getWritingByIdDirect(writingId)
                ?: return@withContext Result.failure(Exception("লেখাটি খুঁজে পাওয়া যায়নি।"))

            if (hasActiveAuthenticatedFirebaseSession()) {
                val fs = FirebaseFirestore.getInstance()
                withTimeout(15_000L) {
                    fs.collection("writings").document(writingId).delete().await()
                    fs.collection("submissions").document(writingId).delete().await()
                    fs.collection("submitted_literatures").document(writingId).delete().await()
                }
            }

            writingDao.deleteWritingById(writingId)

            logAdminAction(
                admin = admin,
                actionType = "delete_writing",
                targetId = writingId,
                targetType = "writing",
                details = "স্থায়ীভাবে মুছে ফেলা হয়েছে: '${writing.title}' (লেখক: ${writing.authorName})"
            )

            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা ক্লাউড থেকে মুছে ফেলতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("লেখা ক্লাউড থেকে মুছে ফেলা যায়নি: ${e.message ?: "ইন্টারনেট সংযোগ পরীক্ষা করুন"}", e))
        }
    }

    suspend fun unpublishWriting(writingId: String, adminUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন লেখা অপ্রকাশিত করতে পারেন।"))
            }

            val writing = writingDao.getWritingByIdDirect(writingId)
                ?: return@withContext Result.failure(Exception("লেখাটি খুঁজে পাওয়া যায়নি।"))

            val unpublished = writing.copy(
                status = Writing.STATUS_PENDING,
                reviewNotes = "এডমিন কর্তৃক অপ্রকাশিত করা হয়েছে।"
            )

            if (hasActiveAuthenticatedFirebaseSession()) {
                val fs = FirebaseFirestore.getInstance()
                val updateMap = hashMapOf<String, Any?>(
                    "status" to Writing.STATUS_PENDING,
                    "isApproved" to false,
                    "isPublished" to false,
                    "reviewNotes" to unpublished.reviewNotes
                )
                val subLitUpdateMap = hashMapOf<String, Any?>(
                    "status" to "PENDING",
                    "reviewNotes" to unpublished.reviewNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                withTimeout(15_000L) {
                    fs.collection("writings").document(writingId).set(updateMap, SetOptions.merge()).await()
                    fs.collection("submissions").document(writingId).set(updateMap, SetOptions.merge()).await()
                    val subLitDoc = fs.collection("submitted_literatures").document(writingId).get().await()
                    if (subLitDoc.exists()) {
                        fs.collection("submitted_literatures").document(writingId).set(subLitUpdateMap, SetOptions.merge()).await()
                    }
                }
            }

            writingDao.updateWriting(unpublished)

            logAdminAction(
                admin = admin,
                actionType = "unpublish_writing",
                targetId = writingId,
                targetType = "writing",
                details = "অপ্রকাশিত করা হয়েছে: '${writing.title}' (লেখক: ${writing.authorName})"
            )

            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা অপ্রকাশিত করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("লেখা ক্লাউডে অপ্রকাশিত করা যায়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    suspend fun updateWriting(writing: Writing, adminUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন লেখা সংশোধন করতে পারেন।"))
            }

            val writingMap = hashMapOf<String, Any?>(
                "id" to writing.id,
                "title" to writing.title,
                "category" to writing.category,
                "content" to writing.content,
                "authorName" to writing.authorName,
                "authorEmail" to writing.authorEmail,
                "authorPhone" to writing.authorPhone,
                "authorLocation" to writing.authorLocation,
                "authorBio" to writing.authorBio,
                "authorPhotoUrl" to writing.authorPhotoUrl,
                "bannerImageUrl" to writing.coverPhotoUrl,
                "coverPhotoUrl" to writing.coverPhotoUrl,
                "status" to writing.status,
                "isApproved" to (writing.status == Writing.STATUS_APPROVED),
                "isPublished" to (writing.status == Writing.STATUS_APPROVED),
                "submitDate" to writing.submitDate,
                "approvalDate" to writing.approvalDate,
                "reviewNotes" to writing.reviewNotes,
                "views" to writing.views,
                "likes" to writing.likes,
                "isFeatured" to writing.isFeatured,
                "isTrending" to writing.isTrending
            )
            if (writing.authorId.isNotBlank()) {
                writingMap["authorId"] = writing.authorId
                writingMap["userId"] = writing.authorId
                writingMap["uid"] = writing.authorId
            }

            val subLitStatus = when (writing.status) {
                Writing.STATUS_APPROVED -> "STATUS_APPROVED"
                Writing.STATUS_REJECTED -> "STATUS_REJECTED"
                Writing.STATUS_CORRECTION -> Writing.STATUS_CORRECTION
                else -> "PENDING"
            }
            val subLitUpdateMap = hashMapOf<String, Any?>(
                "title" to writing.title,
                "category" to writing.category,
                "content" to writing.content,
                "authorName" to writing.authorName,
                "authorEmail" to writing.authorEmail,
                "email" to writing.authorEmail,
                "authorPhone" to writing.authorPhone,
                "phone" to writing.authorPhone,
                "authorLocation" to writing.authorLocation,
                "address" to writing.authorLocation,
                "authorBio" to writing.authorBio,
                "bannerImageUrl" to writing.coverPhotoUrl,
                "coverPhotoUrl" to writing.coverPhotoUrl,
                "status" to subLitStatus,
                "reviewNotes" to writing.reviewNotes,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (hasActiveAuthenticatedFirebaseSession()) {
                val fs = FirebaseFirestore.getInstance()
                withTimeout(15_000L) {
                    fs.collection("writings").document(writing.id).set(writingMap, SetOptions.merge()).await()
                    val subDoc = fs.collection("submissions").document(writing.id).get().await()
                    if (subDoc.exists()) {
                        fs.collection("submissions").document(writing.id).set(writingMap, SetOptions.merge()).await()
                    }
                    val subLitDoc = fs.collection("submitted_literatures").document(writing.id).get().await()
                    if (subLitDoc.exists()) {
                        fs.collection("submitted_literatures").document(writing.id).set(subLitUpdateMap, SetOptions.merge()).await()
                    }
                }
            }

            writingDao.updateWriting(writing)

            logAdminAction(
                admin = admin,
                actionType = "edit_writing",
                targetId = writing.id,
                targetType = "writing",
                details = "লেখা সংশোধন: '${writing.title}' (Status: ${writing.status})"
            )

            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("লেখা সংশোধন ক্লাউডে সংরক্ষণ করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("লেখা সংশোধন ক্লাউডে সংরক্ষণ করা যায়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    // Toggle Bookmarking & Offline Saved
    suspend fun toggleBookmark(writingId: String) {
        val writing = writingDao.getWritingByIdDirect(writingId)
        if (writing != null) {
            val updated = writing.copy(isBookmarked = !writing.isBookmarked)
            writingDao.insertWriting(updated)
        }
    }

    suspend fun toggleOfflineSaved(writingId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val writing = writingDao.getWritingByIdDirect(writingId)
                if (writing != null) {
                    val newState = !writing.isOfflineSaved
                    val updated = writing.copy(isOfflineSaved = newState)
                    writingDao.insertWriting(updated)
                    android.util.Log.d("OfflineSave", "Toggled offline save for id $writingId: $newState")
                    Result.success(newState)
                } else {
                    android.util.Log.w("OfflineSave", "Writing not found in local DB for id $writingId")
                    Result.failure(Exception("লেখাটি লোকাল ডাটাবেজে পাওয়া যায়নি।"))
                }
            } catch (e: Exception) {
                android.util.Log.e("OfflineSave", "Failed to toggle offline save for id $writingId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun toggleOfflineSavedWithImage(writing: Writing, context: android.content.Context): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val existing = writingDao.getWritingByIdDirect(writing.id) ?: writing
                val newSavedState = !existing.isOfflineSaved

                var authorPhoto = if (existing.authorPhotoUrl.isNotBlank()) existing.authorPhotoUrl else writing.authorPhotoUrl
                var coverPhoto = if (existing.coverPhotoUrl.isNotBlank()) existing.coverPhotoUrl else writing.coverPhotoUrl

                if (newSavedState) {
                    if (authorPhoto.startsWith("http://") || authorPhoto.startsWith("https://")) {
                        val cached = com.example.util.ImageStorageUtil.cacheRemoteImageLocally(context, authorPhoto, "author_${writing.id}")
                        if (!cached.isNullOrBlank()) {
                            authorPhoto = cached
                        }
                    }
                    if (coverPhoto.startsWith("http://") || coverPhoto.startsWith("https://")) {
                        val cached = com.example.util.ImageStorageUtil.cacheRemoteImageLocally(context, coverPhoto, "cover_${writing.id}")
                        if (!cached.isNullOrBlank()) {
                            coverPhoto = cached
                        }
                    }
                }

                val updated = existing.copy(
                    isOfflineSaved = newSavedState,
                    authorPhotoUrl = authorPhoto,
                    coverPhotoUrl = coverPhoto
                )
                writingDao.insertWriting(updated)
                android.util.Log.d("OfflineSave", "Successfully toggled offline save with image for ${writing.id}: isOfflineSaved=$newSavedState")
                Result.success(newSavedState)
            } catch (e: Exception) {
                android.util.Log.e("OfflineSave", "Error toggling offline save with image for ${writing.id}", e)
                Result.failure(e)
            }
        }
    }

    // Payment Screenshot Upload to Firebase Storage with local fallback
    suspend fun uploadPaymentScreenshot(
        userId: String,
        imageUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()

            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("স্ক্রিনশট ফাইল ডিভাইস থেকে পড়া সম্ভব হয়নি।"))

            val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) {
                return@withContext Result.failure(Exception("স্ক্রিনশটের ছবি ডিকোড করা সম্ভব হয়নি।"))
            }

            val maxDimension = 1280
            val width = originalBitmap.width
            val height = originalBitmap.height
            val scaledBitmap = if (width > maxDimension || height > maxDimension) {
                val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
                val newWidth = (width * ratio).toInt()
                val newHeight = (height * ratio).toInt()
                android.graphics.Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
            } else {
                originalBitmap
            }

            val baos = java.io.ByteArrayOutputStream()
            scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos)
            val imageBytes = baos.toByteArray()

            val fileName = "pay_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val localFile = java.io.File(context.filesDir, fileName)
            try {
                val fos = java.io.FileOutputStream(localFile)
                fos.write(imageBytes)
                fos.flush()
                fos.close()
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Local screenshot write warning: ${e.message}")
            }

            var downloadUrl = "file://${localFile.absolutePath}"
            try {
                val storageRef = FirebaseStorage.getInstance().reference
                    .child("payment_screenshots")
                    .child(userId)
                    .child(fileName)

                val uploadTask = storageRef.putBytes(imageBytes)
                com.google.android.gms.tasks.Tasks.await(uploadTask)
                val uri = com.google.android.gms.tasks.Tasks.await(storageRef.downloadUrl)
                downloadUrl = uri.toString()
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "Firebase Storage screenshot upload fallback to local cache: ${e.message}")
            }

            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Payment Submission & Admin Verification (#2, #4, #5, #10)
    suspend fun submitPayment(
        userId: String,
        userName: String,
        userEmail: String,
        userPhone: String,
        amount: Double = 149.0,
        utrRef: String,
        note: String = "",
        paymentType: String = Payment.TYPE_REGISTRATION,
        senderName: String = "",
        senderMobileOrUpi: String = "",
        isThirdPartyPayment: Boolean = false,
        paymentDate: String = "",
        paymentTime: String = "",
        screenshotUrl: String = "",
        writingId: String = "",
        existingPaymentId: String? = null,
        planId: String = "",
        planName: String = "",
        planDurationMonths: Int = 1,
        planDurationDays: Int = 30,
        paymentMethod: String = Payment.METHOD_EXISTING,
        orderReference: String = ""
    ): Result<Payment> {
        return try {
            val cleanUtr = utrRef.trim()
            if (cleanUtr.isBlank()) {
                return Result.failure(Exception("Transaction ID / UTR / Reference Number প্রদান বাধ্যতামূলক।"))
            }
            if (!MembershipPlan.isValidUtr(cleanUtr)) {
                return Result.failure(Exception("অবৈধ Transaction ID / UTR ফরম্যাট! ১০ থেকে ২২ অক্ষরের সঠিক আলফানিউমেরিক UTR প্রদান করুন।"))
            }
            if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) {
                return Result.failure(Exception("পেমেন্টের পরিমাণ অবশ্যই ০ টাকার বেশি হতে হবে।"))
            }

            // Expected Plan Amount Verification
            if (paymentType == Payment.TYPE_REGISTRATION && planId.isNotBlank()) {
                val expectedPlan = membershipPlanDao.getPlanByIdDirect(planId)
                    ?: MembershipPlan.getDefaultPlans().find { it.id == planId }
                if (expectedPlan == null) {
                    return Result.failure(Exception("নির্বাচিত সদস্যপদ প্ল্যানটি বৈধ নয়।"))
                }
                if (kotlin.math.abs(amount - expectedPlan.price) > 0.01) {
                    return Result.failure(Exception("নির্বাচিত প্ল্যানের নির্ধারিত মূল্যের (₹${expectedPlan.price.toInt()}) সাথে পেমেন্টের পরিমাণ মিলছে না।"))
                }
            }

            val normalizedMethod = when (paymentMethod.trim().uppercase()) {
                Payment.METHOD_PHONEPE_QR -> Payment.METHOD_PHONEPE_QR
                Payment.METHOD_PHONEPE_UPI_INTENT -> Payment.METHOD_PHONEPE_UPI_INTENT
                else -> Payment.METHOD_EXISTING
            }

            // PhonePe Static QR Payment specific security & readiness validation
            if (normalizedMethod == Payment.METHOD_PHONEPE_QR || normalizedMethod == Payment.METHOD_PHONEPE_UPI_INTENT) {
                val qrCfg = _phonePeQrConfig.value
                if (!qrCfg.enabled) {
                    return Result.failure(Exception("PhonePe QR পেমেন্ট বর্তমানে বন্ধ আছে। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি ব্যবহার করুন।"))
                }
                if (normalizedMethod == Payment.METHOD_PHONEPE_QR && !qrCfg.isQrReadyForPayment()) {
                    return Result.failure(Exception("PhonePe QR Image এখনো কনফিগার করা হয়নি। QR Image ছাড়া পেমেন্ট জমা দেওয়া যাবে না।"))
                }
                val amountError = qrCfg.validateAmountRange(amount)
                if (amountError != null) {
                    return Result.failure(Exception(amountError))
                }
            }

            // Duplicate Transaction Protection (#10)
            val existingPaymentByUtr = paymentDao.getPaymentByUtrDirect(cleanUtr)
            if (existingPaymentByUtr != null && (existingPaymentId == null || existingPaymentByUtr.id != existingPaymentId)) {
                return Result.failure(Exception("এই Transaction ID ইতিমধ্যে একটি Payment Request-এ ব্যবহৃত হয়েছে।"))
            }

            // Remote duplicate check
            try {
                val fs = FirebaseFirestore.getInstance()
                val dupSnapshot = com.google.android.gms.tasks.Tasks.await(
                    fs.collection("payments")
                        .whereEqualTo("utrRef", cleanUtr)
                        .get()
                )
                if (dupSnapshot != null && !dupSnapshot.isEmpty) {
                    val matchingDoc = dupSnapshot.documents.firstOrNull()
                    if (matchingDoc != null && (existingPaymentId == null || matchingDoc.id != existingPaymentId)) {
                        return Result.failure(Exception("এই Transaction ID ইতিমধ্যে একটি Payment Request-এ ব্যবহৃত হয়েছে।"))
                    }
                }
            } catch (e: Exception) {
                // If offline or security rule, proceed with local check
            }

            val payId = existingPaymentId ?: ("pay_" + UUID.randomUUID().toString().take(8))
            val effectiveOrderRef = orderReference.trim().ifEmpty {
                if (normalizedMethod == Payment.METHOD_PHONEPE_QR || normalizedMethod == Payment.METHOD_PHONEPE_UPI_INTENT) {
                    PhonePeQrConfig.generateOrderReference()
                } else {
                    ""
                }
            }
            val now = System.currentTimeMillis()
            val payment = Payment(
                id = payId,
                userId = userId,
                userName = userName.trim(),
                userEmail = userEmail.trim(),
                userPhone = userPhone.trim(),
                amount = amount,
                date = now,
                utrRef = cleanUtr,
                note = note.trim(),
                screenshotUrl = screenshotUrl.trim(),
                writingId = writingId.trim(),
                paymentType = paymentType,
                status = Payment.STATUS_PENDING,
                senderName = senderName.trim(),
                senderMobileOrUpi = senderMobileOrUpi.trim(),
                isThirdPartyPayment = isThirdPartyPayment,
                paymentDate = paymentDate.trim(),
                paymentTime = paymentTime.trim(),
                adminMessage = "",
                planId = planId,
                planName = planName,
                planDurationMonths = planDurationMonths,
                planDurationDays = planDurationDays
            ).withPaymentMethod(normalizedMethod, effectiveOrderRef)
            val payMap = hashMapOf<String, Any?>(
                "userId" to payment.userId,
                "userUid" to payment.userId,
                "userName" to payment.userName,
                "userEmail" to payment.userEmail,
                "userPhone" to payment.userPhone,
                "amount" to payment.amount,
                "date" to payment.date,
                "submittedAt" to payment.date,
                "utrRef" to payment.utrRef,
                "utr" to payment.utrRef,
                "transactionId" to payment.utrRef,
                "paymentMethod" to payment.paymentMethod,
                "orderReference" to payment.orderReference,
                "note" to payment.note,
                "screenshotUrl" to payment.screenshotUrl,
                "writingId" to payment.writingId,
                "paymentType" to payment.paymentType,
                "status" to payment.status,
                "senderName" to payment.senderName,
                "senderMobileOrUpi" to payment.senderMobileOrUpi,
                "isThirdPartyPayment" to payment.isThirdPartyPayment,
                "paymentDate" to payment.paymentDate,
                "paymentTime" to payment.paymentTime,
                "adminMessage" to payment.adminMessage,
                "planId" to payment.planId,
                "planName" to payment.planName,
                "planDurationMonths" to payment.planDurationMonths,
                "planDurationDays" to payment.planDurationDays
            )

            if (hasActiveAuthenticatedFirebaseSession()) {
                withTimeout(15_000L) {
                    FirebaseFirestore.getInstance()
                        .collection("payments")
                        .document(payId)
                        .set(payMap, SetOptions.merge())
                        .await()
                }
            }

            paymentDao.insertPayment(payment)

            notificationDao.insertNotification(
                NotificationItem(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = userEmail.trim(),
                    title = "পেমেন্ট যাচাইকরণের জন্য জমা হয়েছে",
                    message = "আপনার ₹${amount.toInt()} পেমেন্ট রেফারেন্স (${cleanUtr}) জমা হয়েছে। এডমিন পেমেন্ট যাচাইকরণের পর সদস্যপদ/লেখা প্রকাশ সক্রিয় হবে।",
                    writingId = if (writingId.isNotBlank()) writingId else null
                )
            )

            Result.success(payment)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("পেমেন্ট ক্লাউডে জমা দিতে সময়সীমা অতিক্রান্ত হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।", e))
        } catch (e: Exception) {
            Result.failure(Exception("পেমেন্ট জমা দেওয়া যায়নি: ${e.message ?: "অনুগ্রহ করে পুনরায় চেষ্টা করুন"}", e))
        }
    }

    suspend fun verifyPayment(paymentId: String, adminUserId: String): Result<Boolean> {
        val payment = paymentDao.getPaymentByIdDirect(paymentId)
            ?: return Result.failure(Exception("পেমেন্ট রেকর্ড পাওয়া যায়নি।"))
        return updatePaymentStatus(payment, Payment.STATUS_VERIFIED, adminUserId)
    }

    suspend fun updatePaymentStatus(
        payment: Payment,
        newStatus: String,
        adminUserId: String,
        adminMessage: String = ""
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            // Check 1: Admin is authenticated and exists in authorized admins
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন পেমেন্ট যাচাই বা পরিবর্তন করতে পারেন।"))
            }

            // Check 2: Payment Request exists
            if (payment.id.isBlank()) {
                return@withContext Result.failure(Exception("পেমেন্ট রেকর্ড পাওয়া যায়নি।"))
            }
            val existingDbPayment = paymentDao.getPaymentByIdDirect(payment.id)

            // Resolve target user early for verification validation
            val resolvedUser = (if (payment.userId.isNotBlank()) userDao.getUserByIdDirect(payment.userId) else null)
                ?: userDao.getUserByEmailDirect(payment.userEmail)

            if (newStatus == Payment.STATUS_VERIFIED) {
                // Check 3: Payment status is not already verified
                if (payment.status == Payment.STATUS_VERIFIED || existingDbPayment?.status == Payment.STATUS_VERIFIED) {
                    return@withContext Result.failure(Exception("এই পেমেন্টটি ইতিমধ্যে যাচাই (Verified) করা হয়েছে। পুনরায় যাচাই করা যাবে না।"))
                }

                // Check 4: UTR format is valid
                if (payment.utrRef != "FREE_TRIAL" && !MembershipPlan.isValidUtr(payment.utrRef)) {
                    return@withContext Result.failure(Exception("অবৈধ UTR ফরম্যাট! পেমেন্ট যাচাই করা সম্ভব নয়।"))
                }

                // Check 5: UTR was not already verified on another payment
                if (payment.utrRef != "FREE_TRIAL") {
                    val duplicateVerified = paymentDao.getAllPaymentsDirect().firstOrNull {
                        it.id != payment.id &&
                            it.utrRef.equals(payment.utrRef, ignoreCase = true) &&
                            it.status == Payment.STATUS_VERIFIED
                    }
                    if (duplicateVerified != null) {
                        return@withContext Result.failure(Exception("এই UTR (${payment.utrRef}) ইতিমধ্যে অন্য একটি যাচাইকৃত পেমেন্টে ব্যবহৃত হয়েছে!"))
                    }
                }

                // Check 6: Amount matches expected plan amount
                if (payment.amount.isNaN() || payment.amount.isInfinite() || payment.amount <= 0.0) {
                    if (payment.utrRef != "FREE_TRIAL") {
                        return@withContext Result.failure(Exception("পেমেন্টের পরিমাণ অবৈধ।"))
                    }
                }
                if (payment.planId.isNotBlank() && payment.utrRef != "FREE_TRIAL") {
                    val expectedPlan = membershipPlanDao.getPlanByIdDirect(payment.planId)
                        ?: MembershipPlan.getDefaultPlans().find { it.id == payment.planId }
                    if (expectedPlan == null || kotlin.math.abs(payment.amount - expectedPlan.price) > 0.01) {
                        return@withContext Result.failure(Exception("নির্বাচিত প্ল্যানের নির্ধারিত মূল্যের সাথে পেমেন্টের পরিমাণ মিলছে না।"))
                    }
                }

                // Check 7: User UID / Account exists for registration/membership payment
                if (payment.paymentType == Payment.TYPE_REGISTRATION && resolvedUser == null) {
                    return@withContext Result.failure(Exception("সংশ্লিষ্ট ইউজার অ্যাকাউন্ট পাওয়া যায়নি।"))
                }

                // Check 8: Prevent duplicate membership activation for the same payment
                if (resolvedUser != null && resolvedUser.activePaymentId == payment.id && resolvedUser.isVerifiedMember) {
                    return@withContext Result.failure(Exception("এই পেমেন্টের বিপরীতে সদস্যপদ ইতিমধ্যে সক্রিয় করা হয়েছে।"))
                }

                // W-05 & W-06: Free Trial non-downgrade & duplicate approval guards
                val isFreeTrialPayCheck = payment.utrRef == "FREE_TRIAL" ||
                    payment.planId == MembershipPlan.ID_FREE_1_MONTH ||
                    payment.planId == MembershipPlan.PLAN_FREE ||
                    payment.amount == 0.0
                if (isFreeTrialPayCheck && resolvedUser != null) {
                    if (resolvedUser.isLifetimeAccess() ||
                        (resolvedUser.membershipStatus.equals("active", ignoreCase = true) && resolvedUser.isMembershipActive())
                    ) {
                        return@withContext Result.failure(Exception("সক্রিয় পেইড বা আজীবন সদস্যকে ফ্রি ট্রায়ালে ডাউনগ্রেড করা যাবে না।"))
                    }
                    if (resolvedUser.membershipStatus.equals("active_free", ignoreCase = true)) {
                        return@withContext Result.failure(Exception("এই ব্যবহারকারীর ফ্রি ট্রায়াল ইতিমধ্যে সক্রিয় করা হয়েছে।"))
                    }
                }
            }

            val isFreeTrialPayment = payment.utrRef == "FREE_TRIAL" ||
                payment.planId == MembershipPlan.ID_FREE_1_MONTH ||
                payment.planId == MembershipPlan.PLAN_FREE ||
                payment.amount == 0.0

            // C06 Cloud-First Atomic Free Trial Approval BEFORE any Room write
            var freeTrialOutcome: FreeTrialAtomicOutcome? = null
            if (newStatus == Payment.STATUS_VERIFIED && isFreeTrialPayment) {
                val targetUser = resolvedUser
                    ?: return@withContext Result.failure(Exception("ফ্রি ট্রায়াল অনুমোদনের জন্য সংশ্লিষ্ট ইউজার অ্যাকাউন্ট পাওয়া যায়নি।"))
                val atomicRes = executeAtomicFreeTrialApproval(
                    targetUser = targetUser,
                    adminUserId = adminUserId,
                    approvedPlanName = payment.planName.ifBlank { "১ মাসের ফ্রি ট্রায়াল" },
                    paymentId = payment.id,
                    submissionId = payment.writingId.takeIf { it.isNotBlank() },
                    rejectIfPaidOrLifetime = true
                )
                if (atomicRes.isFailure) {
                    return@withContext Result.failure(atomicRes.exceptionOrNull() ?: Exception("ফ্রি ট্রায়াল অনুমোদন ব্যর্থ হয়েছে।"))
                }
                freeTrialOutcome = atomicRes.getOrNull()
            }

            val startAt = freeTrialOutcome?.startAt?.takeIf { it > 0L }
                ?: if (isFreeTrialPayment) System.currentTimeMillis() - 1000L else System.currentTimeMillis()
            val newExpiry = freeTrialOutcome?.expiresAt?.takeIf { it > 0L }
                ?: if (isFreeTrialPayment) {
                    // W-05: Strict 30-day window (30 x 24 hours) for Free Trial
                    startAt + User.FREE_TRIAL_DURATION_MILLIS
                } else if (payment.planDurationMonths > 0) {
                    MembershipPlan.calculateCalendarMonthExpiry(startAt, payment.planDurationMonths)
                } else {
                    MembershipPlan.calculateCalendarMonthExpiry(startAt, 1)
                }

            val updatedPayment = payment.copy(
                status = newStatus,
                adminMessage = adminMessage.trim(),
                verificationDate = startAt,
                verifiedByAdminId = adminUserId,
                membershipStartAt = if (newStatus == Payment.STATUS_VERIFIED) startAt else payment.membershipStartAt,
                membershipExpiresAt = if (newStatus == Payment.STATUS_VERIFIED) newExpiry else payment.membershipExpiresAt
            ).withPaymentMethod(payment.paymentMethod, payment.orderReference)

            var updatedUserToSave: User? = null
            var nonFreeUserMap: HashMap<String, Any?>? = null

            // Requirement #7: When Payment is Approved (VERIFIED)
            if (newStatus == Payment.STATUS_VERIFIED) {
                // If Registration/Plan Payment -> Activate Lifetime / Subscription Membership
                val user = resolvedUser

                if (user != null) {
                    val isLifetime = user.isLifetimeAccess() || payment.planId == MembershipPlan.PLAN_LIFETIME ||
                        (payment.paymentType == Payment.TYPE_REGISTRATION && payment.planId.isBlank() && payment.amount >= 149.0)
                    val isVoluntary = payment.amount == 50.0 || payment.amount == 100.0 ||
                        payment.paymentType == Payment.TYPE_MONTHLY_SUPPORT ||
                        payment.paymentType == Payment.TYPE_WRITING_PUBLISH

                    val effectiveExpiry = if (isFreeTrialPayment) {
                        newExpiry
                    } else {
                        maxOf(user.membershipExpiresAt, user.subscriptionValidUntil, newExpiry)
                    }
                    val effectiveStatus = when {
                        isLifetime -> "lifetime"
                        isFreeTrialPayment -> "active_free"
                        else -> "active"
                    }
                    val effectivePlanId = when {
                        isLifetime && user.activePlanId.isNotBlank() && payment.planId != MembershipPlan.PLAN_LIFETIME -> user.activePlanId
                        isFreeTrialPayment -> MembershipPlan.ID_FREE_1_MONTH
                        else -> payment.planId
                    }

                    val updatedUser = user.copy(
                        isVerifiedMember = true,
                        subscriptionValidUntil = effectiveExpiry,
                        hasPaidRegistration = if (isLifetime) true else user.hasPaidRegistration,
                        lastVoluntaryPaymentDate = if (isVoluntary) startAt else user.lastVoluntaryPaymentDate,
                        activePlanId = effectivePlanId,
                        activePlanName = if (isLifetime && user.isLifetimeAccess() && payment.planId != MembershipPlan.PLAN_LIFETIME) user.activePlanName else payment.planName.ifBlank { if (isFreeTrialPayment) "১ মাসের ফ্রি ট্রায়াল" else "" },
                        membershipStartAt = startAt,
                        membershipExpiresAt = effectiveExpiry,
                        activePaymentId = payment.id,
                        membershipStatus = effectiveStatus,
                        role = if (user.role == User.ROLE_USER) User.ROLE_WRITER else user.role
                    )
                    updatedUserToSave = updatedUser

                    if (!isFreeTrialPayment) {
                        val uMap = hashMapOf<String, Any?>(
                            "isVerifiedMember" to true,
                            "subscriptionValidUntil" to effectiveExpiry,
                            "role" to updatedUser.role,
                            "activePlanId" to updatedUser.activePlanId,
                            "activePlanName" to updatedUser.activePlanName,
                            "membershipStartAt" to startAt,
                            "membershipExpiresAt" to effectiveExpiry,
                            "activePaymentId" to payment.id,
                            "membershipStatus" to updatedUser.membershipStatus
                        )
                        if (isLifetime) {
                            uMap["hasPaidRegistration"] = true
                        }
                        if (isVoluntary) {
                            uMap["lastVoluntaryPaymentDate"] = com.google.firebase.firestore.FieldValue.serverTimestamp()
                        }
                        nonFreeUserMap = uMap
                    }
                }
            }

            // Sync payment and non-free user status to Firestore first (skip if already committed atomically in freeTrialOutcome)
            if (hasActiveAuthenticatedFirebaseSession() && (freeTrialOutcome?.updatedPaymentIdInBatch != payment.id || nonFreeUserMap != null)) {
                val fs = FirebaseFirestore.getInstance()
                withTimeout(15_000L) {
                    if (nonFreeUserMap != null && updatedUserToSave != null) {
                        fs.collection("users").document(updatedUserToSave.id).set(nonFreeUserMap, SetOptions.merge()).await()
                    }
                    if (freeTrialOutcome?.updatedPaymentIdInBatch != payment.id) {
                        val payMap = hashMapOf<String, Any?>(
                            "status" to newStatus,
                            "adminMessage" to adminMessage.trim(),
                            "verificationDate" to updatedPayment.verificationDate,
                            "verifiedAt" to updatedPayment.verificationDate,
                            "verifiedByAdminId" to adminUserId,
                            "verifiedBy" to adminUserId,
                            "paymentMethod" to updatedPayment.paymentMethod,
                            "orderReference" to updatedPayment.orderReference,
                            "membershipStartAt" to updatedPayment.membershipStartAt,
                            "membershipExpiresAt" to updatedPayment.membershipExpiresAt
                        )
                        fs.collection("payments").document(payment.id).set(payMap, SetOptions.merge()).await()
                    }
                }
            }

            paymentDao.updatePayment(updatedPayment)
            if (updatedUserToSave != null) {
                userDao.updateUser(updatedUserToSave)
            }

            // C-03 & C06: If Writing Submission Payment -> Approve Writing with skipMembershipActivation = true
            // and skipSubmittedLiteratureUpdate when already activated in atomic batch
            if (newStatus == Payment.STATUS_VERIFIED && payment.writingId.isNotBlank()) {
                val approveRes = approveWriting(
                    writingId = payment.writingId,
                    adminUserId = adminUserId,
                    skipMembershipActivation = true,
                    skipSubmittedLiteratureUpdate = (freeTrialOutcome?.updatedSubmittedLiteratureInBatch == true)
                )
                if (approveRes.isFailure) {
                    return@withContext Result.failure(approveRes.exceptionOrNull() ?: Exception("সংশ্লিষ্ট লেখা প্রকাশ ব্যর্থ হয়েছে।"))
                }
            }

            // User Notification (#7, #8, #9)
            val notifTitle: String
            val notifMsg: String
            when (newStatus) {
                Payment.STATUS_VERIFIED -> {
                    notifTitle = "আপনার পেমেন্ট সফলভাবে যাচাই করা হয়েছে ✅"
                    notifMsg = if (payment.paymentType == Payment.TYPE_REGISTRATION) {
                        "আপনার পেমেন্ট সফলভাবে যাচাই করা হয়েছে। আপনার সাহিত্যিক সদস্যপদ এবং লেখা প্রকাশের সুবিধা সক্রিয় করা হয়েছে।"
                    } else if (payment.writingId.isNotBlank()) {
                        "আপনার পেমেন্ট সফলভাবে যাচাই করা হয়েছে। আপনার লেখাটি প্রকাশিত হয়েছে।"
                    } else {
                        "আপনার পেমেন্ট সফলভাবে যাচাই করা হয়েছে।"
                    }
                }
                Payment.STATUS_REJECTED -> {
                    notifTitle = "পেমেন্ট যাচাই করা যায়নি ❌"
                    notifMsg = if (adminMessage.isNotBlank()) {
                        "আপনার পেমেন্ট যাচাই করা যায়নি। কারণ: $adminMessage। অনুগ্রহ করে Payment Information পরীক্ষা করে পুনরায় জমা দিন।"
                    } else {
                        "আপনার পেমেন্ট যাচাই করা যায়নি। অনুগ্রহ করে Payment Information পরীক্ষা করে পুনরায় জমা দিন।"
                    }
                }
                Payment.STATUS_MORE_INFO -> {
                    notifTitle = "পেমেন্ট সম্পর্কিত অতিরিক্ত তথ্য প্রয়োজন ⚠️"
                    notifMsg = if (adminMessage.isNotBlank()) {
                        "আপনার পেমেন্ট যাচাইয়ের জন্য অতিরিক্ত তথ্য প্রয়োজন। এডমিনের বার্তা: $adminMessage। অনুগ্রহ করে 'আমার পেমেন্ট' সেকশন থেকে তথ্য আপডেট করুন।"
                    } else {
                        "আপনার পেমেন্ট যাচাইয়ের জন্য অতিরিক্ত তথ্য প্রয়োজন। অনুগ্রহ করে 'আমার পেমেন্ট' সেকশন থেকে তথ্য পরীক্ষা করুন।"
                    }
                }
                else -> {
                    notifTitle = "পেমেন্ট আপডেট"
                    notifMsg = "আপনার পেমেন্ট স্ট্যাটাস আপডেট হয়েছে: $newStatus"
                }
            }

            notificationDao.insertNotification(
                NotificationItem(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = payment.userEmail,
                    title = notifTitle,
                    message = notifMsg,
                    writingId = if (payment.writingId.isNotBlank()) payment.writingId else null
                )
            )

            // Audit Action Log
            val logActionType = when (newStatus) {
                Payment.STATUS_VERIFIED -> "verify_payment"
                Payment.STATUS_REJECTED -> "reject_payment"
                Payment.STATUS_MORE_INFO -> "request_payment_info"
                else -> "update_payment"
            }
            val methodTag = updatedPayment.paymentMethodLabelBn()
            val logDetails = when (newStatus) {
                Payment.STATUS_VERIFIED -> "পেমেন্ট অনুমোদন ($methodTag): UTR ${payment.utrRef}, ₹${payment.amount.toInt()}, ইউজার: ${payment.userName}"
                Payment.STATUS_REJECTED -> "পেমেন্ট বাতিল ($methodTag): UTR ${payment.utrRef}, কারণ: $adminMessage"
                Payment.STATUS_MORE_INFO -> "অতিরিক্ত তথ্য অনুরোধ ($methodTag): UTR ${payment.utrRef}, বার্তা: $adminMessage"
                else -> "পেমেন্ট স্ট্যাটাস পরিবর্তন ($methodTag): $newStatus"
            }
            logAdminAction(
                admin = admin,
                actionType = logActionType,
                targetId = payment.id,
                targetType = "payment",
                details = logDetails
            )

            Result.success(true)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Result.failure(Exception("পেমেন্ট স্ট্যাটাস ক্লাউডে আপডেট করতে সময়সীমা অতিক্রান্ত হয়েছে।", e))
        } catch (e: Exception) {
            Result.failure(Exception("পেমেন্ট স্ট্যাটাস ক্লাউডে আপডেট করা যায়নি: ${e.message ?: "পুনরায় চেষ্টা করুন"}", e))
        }
    }

    suspend fun verifyPaymentAndApproveWriting(writingId: String, adminUserId: String): Result<Boolean> {
        return approveWriting(writingId, adminUserId)
    }

    // User Profile Photo Compression & Base64 Save directly to Cloud Firestore (No Firebase Storage)
    suspend fun uploadUserProfilePhoto(
        userId: String,
        imageUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()

            val fbUser = try {
                FirebaseAuth.getInstance().currentUser
            } catch (e: Exception) {
                null
            }
            val canonicalUid = fbUser?.uid?.takeIf { it.isNotBlank() } ?: userId.trim()
            if (canonicalUid.isBlank()) {
                return@withContext Result.failure(Exception("প্রথমে লগইন করুন।"))
            }
            if (canonicalUid.contains("@")) {
                return@withContext Result.failure(Exception("ইউজার আইডি হিসেবে ইমেইল ব্যবহার করা যাবে না। অনুগ্রহ করে পুনরায় লগইন করুন।"))
            }

            val compressResult = com.example.util.ProfileImageBase64Util.compressAndEncodeFromUri(
                context = context,
                imageUri = imageUri
            )
            if (compressResult.isFailure) {
                val err = compressResult.exceptionOrNull()
                return@withContext Result.failure(
                    Exception(err?.message ?: "প্রোফাইল ছবি কম্প্রেস করা সম্ভব হয়নি। অন্য একটি ছবি নির্বাচন করুন।")
                )
            }

            val compressed = compressResult.getOrNull()
                ?: return@withContext Result.failure(Exception("প্রোফাইল ছবি প্রসেস করা সম্ভব হয়নি।"))

            val base64String = compressed.base64String
            if (!com.example.util.ProfileImageBase64Util.isValidProfileImageBase64(base64String)) {
                return@withContext Result.failure(
                    Exception("প্রোফাইল ছবির Base64 ডেটা বৈধ নয় অথবা অনুমোদিত আকারের চেয়ে বড়।")
                )
            }

            saveProfileImageBase64ToFirestore(canonicalUid, base64String)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "USER_PROFILE_BASE64_SAVE_FATAL_ERROR: ${e.message}", e)
            Result.failure(Exception(e.message ?: "প্রোফাইল ছবিটি সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।"))
        }
    }

    suspend fun saveProfileImageBase64ToFirestore(
        userId: String,
        base64String: String
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val cleanUid = userId.trim()
            if (cleanUid.isBlank() || cleanUid.contains("@")) {
                return@withContext Result.failure(Exception("প্রথমে লগইন করুন।"))
            }

            val cleanBase64 = com.example.util.ProfileImageBase64Util.stripDataUriPrefix(base64String)
            if (!com.example.util.ProfileImageBase64Util.isValidProfileImageBase64(cleanBase64)) {
                return@withContext Result.failure(Exception("প্রোফাইল ছবির Base64 ডেটা বৈধ নয় বা আকার বেশি।"))
            }

            ensureFirebaseInitialized()
            val updateData = mapOf<String, Any>(
                "profileImageBase64" to cleanBase64
            )

            try {
                val task = FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(cleanUid)
                    .set(updateData, SetOptions.merge())
                com.google.android.gms.tasks.Tasks.await(task, 15, java.util.concurrent.TimeUnit.SECONDS)
                android.util.Log.d(
                    "LiteratureRepository",
                    "USER_PROFILE_BASE64_SAVED_FIRESTORE: uid=$cleanUid, base64Len=${cleanBase64.length}"
                )
            } catch (e: Exception) {
                android.util.Log.e("LiteratureRepository", "USER_PROFILE_BASE64_FIRESTORE_ERROR: ${e.message}", e)
                val msg = e.message.orEmpty()
                val friendlyError = when {
                    msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                        "আপনার প্রোফাইল ছবি পরিবর্তনের অনুমতি নেই (Permission Denied)।"
                    msg.contains("UNAVAILABLE", ignoreCase = true) || msg.contains("network", ignoreCase = true) || msg.contains("Timeout", ignoreCase = true) ->
                        "ইন্টারনেট সংযোগ বিচ্ছিন্ন বা ধীরগতির। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                    else ->
                        "প্রোফাইল ছবিটি ক্লাউডে সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।"
                }
                return@withContext Result.failure(Exception(friendlyError))
            }

            // Update local Room user without overwriting any other profile/admin/membership fields
            val existingUser = userDao.getUserByIdDirect(cleanUid) ?: _currentUser.value
            if (existingUser != null && existingUser.id == cleanUid) {
                val updatedUser = existingUser.copy(profileImageBase64 = cleanBase64)
                userDao.insertUser(updatedUser)
                _currentUser.value = updatedUser
                prefs.edit().putString("active_user_id", updatedUser.id).apply()
            }

            Result.success(cleanBase64)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "প্রোফাইল ছবি সংরক্ষণ ব্যর্থ হয়েছে।"))
        }
    }

    suspend fun updateUserProfilePhoto(userId: String, photoUrlOrBase64: String): Result<User> = withContext(Dispatchers.IO) {
        return@withContext try {
            val cleanInput = photoUrlOrBase64.trim()
            if (cleanInput.isBlank()) {
                return@withContext Result.failure(Exception("প্রোফাইল ছবির ডেটা পাওয়া যায়নি।"))
            }

            val isHttpUrl = cleanInput.startsWith("http://") || cleanInput.startsWith("https://")
            val user = userDao.getUserByIdDirect(userId) ?: _currentUser.value
                ?: return@withContext Result.failure(Exception("ইউজার খুঁজে পাওয়া যায়নি।"))

            val updated = if (isHttpUrl) {
                user.copy(photoUrl = cleanInput)
            } else {
                val cleanBase64 = com.example.util.ProfileImageBase64Util.stripDataUriPrefix(cleanInput)
                user.copy(profileImageBase64 = cleanBase64)
            }

            userDao.insertUser(updated)
            _currentUser.value = updated
            prefs.edit().putString("active_user_id", updated.id).apply()

            Result.success(updated)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "USER_PROFILE_PHOTO_UPDATE_ERROR: ${e.message}", e)
            Result.failure(Exception("প্রোফাইল ছবি সেভ করতে সমস্যা হয়েছে। আবার চেষ্টা করুন।"))
        }
    }

    // Featured Item Admin Actions: Upload Photo directly to Firebase Storage
    suspend fun uploadFeaturedAuthorPhoto(
        authorId: String,
        imageUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()
            val storage = FirebaseStorage.getInstance()

            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("ছবির ফাইল ডিভাইস থেকে পড়া সম্ভব হয়নি।"))

            val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) {
                return@withContext Result.failure(Exception("ছবির ফরম্যাট ডিকোড করা সম্ভব হয়নি।"))
            }

            val maxDimension = 1024
            val width = originalBitmap.width
            val height = originalBitmap.height
            val scaledBitmap = if (width > maxDimension || height > maxDimension) {
                val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
                val newWidth = (width * ratio).toInt()
                val newHeight = (height * ratio).toInt()
                android.graphics.Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
            } else {
                originalBitmap
            }

            val baos = java.io.ByteArrayOutputStream()
            scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos)
            val imageBytes = baos.toByteArray()
            if (scaledBitmap != originalBitmap) {
                scaledBitmap.recycle()
            }
            originalBitmap.recycle()

            val timestamp = System.currentTimeMillis()
            val filename = "${authorId}_${timestamp}.jpg"
            val photoRef = storage.reference.child("authors/$filename")

            val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .setCustomMetadata("authorId", authorId)
                .setCustomMetadata("uploadedAt", timestamp.toString())
                .build()

            val uploadTask = photoRef.putBytes(imageBytes, metadata)
            com.google.android.gms.tasks.Tasks.await(uploadTask, 45, java.util.concurrent.TimeUnit.SECONDS)

            val downloadUrlTask = photoRef.downloadUrl
            val downloadUrl = com.google.android.gms.tasks.Tasks.await(downloadUrlTask, 15, java.util.concurrent.TimeUnit.SECONDS).toString()

            android.util.Log.d("LiteratureRepository", "AUTHOR_STORAGE_UPLOAD_SUCCESS: $downloadUrl")
            Result.success(downloadUrl)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "AUTHOR_STORAGE_UPLOAD_ERROR: ${e.message}", e)
            Result.failure(e)
        }
    }

    private suspend fun safeCleanupOldStoragePhoto(oldPhotoUrl: String) {
        if (oldPhotoUrl.isBlank()) return
        if (!oldPhotoUrl.contains("firebasestorage.googleapis.com") || !oldPhotoUrl.contains("/authors%2F")) {
            return
        }
        try {
            val storage = FirebaseStorage.getInstance()
            val oldRef = storage.getReferenceFromUrl(oldPhotoUrl)
            com.google.android.gms.tasks.Tasks.await(oldRef.delete(), 10, java.util.concurrent.TimeUnit.SECONDS)
            android.util.Log.d("LiteratureRepository", "CLEANUP_OLD_PHOTO_SUCCESS: $oldPhotoUrl")
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "CLEANUP_OLD_PHOTO_SKIPPED: ${e.message}")
        }
    }

    suspend fun saveFeaturedAuthor(
        author: com.example.data.model.FeaturedAuthor,
        oldPhotoUrl: String? = null
    ): Result<Boolean> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()

            // 1. Sanitize photoUrl: strictly reject local file paths (/data/user/..., content://..., file://...)
            var cleanPhotoUrl = author.photoUrl.trim()
            if (cleanPhotoUrl.startsWith("/data/") || cleanPhotoUrl.startsWith("content:") || cleanPhotoUrl.startsWith("file:")) {
                cleanPhotoUrl = ""
            }

            val sanitizedAuthor = author.copy(photoUrl = cleanPhotoUrl)
            val now = System.currentTimeMillis()

            val authorMap = hashMapOf<String, Any?>(
                "id" to sanitizedAuthor.id,
                "name" to sanitizedAuthor.name,
                "photoUrl" to sanitizedAuthor.photoUrl,
                "imageUrl" to sanitizedAuthor.photoUrl,
                "photo" to sanitizedAuthor.photoUrl,
                "shortBio" to sanitizedAuthor.shortBio,
                "bio" to sanitizedAuthor.shortBio,
                "isActive" to sanitizedAuthor.isActive,
                "displayOrder" to sanitizedAuthor.displayOrder,
                "createdAt" to sanitizedAuthor.createdAt,
                "updatedAt" to now
            )

            // 2. Remote Write to Cloud Firestore 'authors' collection (and mirror to 'featured_authors')
            val fs = FirebaseFirestore.getInstance()
            val taskAuthors = fs.collection("authors").document(sanitizedAuthor.id).set(authorMap, SetOptions.merge())
            com.google.android.gms.tasks.Tasks.await(taskAuthors, 12, java.util.concurrent.TimeUnit.SECONDS)

            try {
                val taskFeatured = fs.collection("featured_authors").document(sanitizedAuthor.id).set(authorMap, SetOptions.merge())
                com.google.android.gms.tasks.Tasks.await(taskFeatured, 6, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: Exception) {
                // Secondary mirror fallback
            }

            android.util.Log.d("LiteratureRepository", "AUTHOR_FIRESTORE_WRITE_SUCCESS: docId=${sanitizedAuthor.id}, name=${sanitizedAuthor.name}, photoUrl=${sanitizedAuthor.photoUrl}")

            // 3. Sync to local Room DB ONLY after remote Firestore write succeeds
            featuredAuthorDao.insertAuthor(sanitizedAuthor)
            android.util.Log.d("LiteratureRepository", "AUTHOR_ROOM_UPSERT: docId=${sanitizedAuthor.id}, name=${sanitizedAuthor.name}")

            // 4. Safely cleanup old storage photo if replaced and different
            if (!oldPhotoUrl.isNullOrBlank() && oldPhotoUrl != sanitizedAuthor.photoUrl) {
                safeCleanupOldStoragePhoto(oldPhotoUrl)
            }

            Result.success(true)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "AUTHOR_WRITE_ERROR: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteFeaturedAuthor(author: com.example.data.model.FeaturedAuthor): Result<Boolean> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        return@withContext try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val taskAuthors = fs.collection("authors").document(author.id).delete()
            com.google.android.gms.tasks.Tasks.await(taskAuthors, 10, java.util.concurrent.TimeUnit.SECONDS)

            try {
                val taskFeatured = fs.collection("featured_authors").document(author.id).delete()
                com.google.android.gms.tasks.Tasks.await(taskFeatured, 5, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: Exception) {
                // Secondary mirror fallback
            }

            featuredAuthorDao.deleteAuthor(author)
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveFeaturedLiterature(literature: com.example.data.model.FeaturedLiterature): Result<Boolean> {
        return try {
            featuredLiteratureDao.insertLiterature(literature)
            try {
                val litMap = hashMapOf<String, Any?>(
                    "id" to literature.id,
                    "authorId" to literature.authorId,
                    "authorName" to literature.authorName,
                    "title" to literature.title,
                    "type" to literature.type,
                    "content" to literature.content,
                    "excerpt" to literature.excerpt,
                    "coverImageUrl" to literature.coverImageUrl,
                    "isActive" to literature.isActive,
                    "displayOrder" to literature.displayOrder,
                    "createdAt" to literature.createdAt
                )
                FirebaseFirestore.getInstance().collection("featured_literature").document(literature.id).set(litMap, SetOptions.merge())
            } catch (e: Exception) {
                // Safe fallback
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFeaturedLiterature(literature: com.example.data.model.FeaturedLiterature): Result<Boolean> {
        return try {
            featuredLiteratureDao.deleteLiterature(literature)
            try {
                FirebaseFirestore.getInstance().collection("featured_literature").document(literature.id).delete()
            } catch (e: Exception) {
                // Safe fallback
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // Realtime Like System (Atomic Firestore Subcollections)
    // ==========================================
    private val _userLikedWritingIds = MutableStateFlow<Set<String>>(emptySet())
    val userLikedWritingIds: StateFlow<Set<String>> = _userLikedWritingIds.asStateFlow()

    fun isWritingLiked(writingId: String): Boolean {
        return _userLikedWritingIds.value.contains(writingId)
    }

    suspend fun checkIsWritingLiked(writingId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        if (writingId.isBlank() || userId.isBlank()) return@withContext false
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val doc = com.google.android.gms.tasks.Tasks.await(
                fs.collection("writings").document(writingId).collection("likes").document(userId).get(),
                5,
                java.util.concurrent.TimeUnit.SECONDS
            )
            val isLiked = doc.exists()
            if (isLiked) {
                _userLikedWritingIds.value = _userLikedWritingIds.value + writingId
            }
            isLiked
        } catch (e: Exception) {
            _userLikedWritingIds.value.contains(writingId)
        }
    }

    suspend fun toggleLikeWriting(
        writingId: String,
        userId: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (writingId.isBlank()) return@withContext Result.failure(Exception("লেখার আইডি পাওয়া যায়নি।"))
        val effectiveUid = userId.ifBlank {
            _currentUser.value?.id ?: try { FirebaseAuth.getInstance().currentUser?.uid } catch (e: Exception) { null } ?: ""
        }
        if (effectiveUid.isBlank()) {
            return@withContext Result.failure(Exception("লাইক দিতে সাইন ইন করুন।"))
        }

        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val writingRef = fs.collection("writings").document(writingId)
            val likeRef = writingRef.collection("likes").document(effectiveUid)

            val existingLikeDoc = com.google.android.gms.tasks.Tasks.await(
                likeRef.get(),
                8,
                java.util.concurrent.TimeUnit.SECONDS
            )

            val currentlyLiked = existingLikeDoc.exists()
            val newLikedState = !currentlyLiked

            // C01: Atomic batch touches ONLY writings/{id} + likes/{uid} (never admin-only submissions/{id})
            val batch = fs.batch()
            if (currentlyLiked) {
                // Unlike
                batch.delete(likeRef)
                batch.update(writingRef, "likes", FieldValue.increment(-1))
            } else {
                // Like
                val likeData = hashMapOf(
                    "uid" to effectiveUid,
                    "likedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to System.currentTimeMillis()
                )
                batch.set(likeRef, likeData)
                batch.update(writingRef, "likes", FieldValue.increment(1))
            }

            com.google.android.gms.tasks.Tasks.await(batch.commit(), 10, java.util.concurrent.TimeUnit.SECONDS)

            // Update local state
            if (newLikedState) {
                _userLikedWritingIds.value = _userLikedWritingIds.value + writingId
            } else {
                _userLikedWritingIds.value = _userLikedWritingIds.value - writingId
            }

            // Sync with local Room database
            val localWriting = writingDao.getWritingByIdDirect(writingId)
            if (localWriting != null) {
                val newCount = if (newLikedState) localWriting.likes + 1 else maxOf(0, localWriting.likes - 1)
                writingDao.updateLikeCount(writingId, newCount)
            }

            Result.success(newLikedState)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "toggleLikeWriting error: ${e.message}", e)
            Result.failure(Exception(e.message ?: "লাইক আপডেট ব্যর্থ হয়েছে।"))
        }
    }

    // ==========================================
    // Realtime Comment System (Atomic Firestore Subcollections)
    // ==========================================
    fun getCommentsForWriting(writingId: String): Flow<List<WritingComment>> = kotlinx.coroutines.flow.callbackFlow {
        if (writingId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val listener = fs.collection("writings")
                .document(writingId)
                .collection("comments")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("LiteratureRepository", "getCommentsForWriting listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener

                    val commentList = snapshot.documents.mapNotNull { doc ->
                        try {
                            val commentId = doc.getString("commentId") ?: doc.id
                            val uid = doc.getString("userId") ?: doc.getString("uid") ?: ""
                            val name = doc.getString("userName") ?: doc.getString("name") ?: "পাঠক"
                            var photo = doc.getString("userPhotoUrl") ?: doc.getString("photoUrl") ?: ""
                            if (photo.startsWith("/data/") || photo.startsWith("content:") || photo.startsWith("file:")) {
                                photo = ""
                            }
                            val text = doc.getString("commentText") ?: doc.getString("text") ?: doc.getString("content") ?: ""
                            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()

                            WritingComment(
                                commentId = commentId,
                                writingId = writingId,
                                userId = uid,
                                userName = name,
                                userPhotoUrl = photo,
                                commentText = text,
                                createdAt = createdAt
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(commentList)
                }

            awaitClose { listener.remove() }
        } catch (e: Exception) {
            trySend(emptyList())
            close()
        }
    }

    suspend fun addComment(
        writingId: String,
        userId: String,
        userName: String,
        userPhotoUrl: String,
        commentText: String
    ): Result<WritingComment> = withContext(Dispatchers.IO) {
        val trimmedText = commentText.trim()
        if (trimmedText.isBlank()) {
            return@withContext Result.failure(Exception("মন্তব্য লিখুন।"))
        }
        if (trimmedText.length > 500) {
            return@withContext Result.failure(Exception("মন্তব্য ৫০০ অক্ষরের মধ্যে লিখুন।"))
        }

        val effectiveUid = userId.ifBlank {
            _currentUser.value?.id ?: try { FirebaseAuth.getInstance().currentUser?.uid } catch (e: Exception) { null } ?: ""
        }
        if (effectiveUid.isBlank()) {
            return@withContext Result.failure(Exception("মন্তব্য করতে সাইন ইন করুন।"))
        }

        val effectiveName = userName.ifBlank {
            _currentUser.value?.name ?: "পাঠক"
        }

        val activeCommentPhoto = _currentUser.value?.photoUrl?.takeIf { it.isNotBlank() }
        val cleanPhoto = when {
            userPhotoUrl.startsWith("http://") || userPhotoUrl.startsWith("https://") -> userPhotoUrl
            activeCommentPhoto != null -> activeCommentPhoto
            else -> ""
        }

        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val commentId = "cmt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val now = System.currentTimeMillis()

            val comment = WritingComment(
                commentId = commentId,
                writingId = writingId,
                userId = effectiveUid,
                userName = effectiveName,
                userPhotoUrl = cleanPhoto,
                commentText = trimmedText,
                createdAt = now
            )

            val commentData = hashMapOf(
                "commentId" to comment.commentId,
                "writingId" to comment.writingId,
                "userId" to comment.userId,
                "uid" to comment.userId,
                "userName" to comment.userName,
                "userPhotoUrl" to comment.userPhotoUrl,
                "commentText" to comment.commentText,
                "createdAt" to comment.createdAt,
                "timestamp" to FieldValue.serverTimestamp()
            )

            val writingRef = fs.collection("writings").document(writingId)
            val commentRef = writingRef.collection("comments").document(commentId)

            // C01: Atomic batch touches ONLY writings/{id} + comments/{commentId} (never admin-only submissions/{id})
            val batch = fs.batch()
            batch.set(commentRef, commentData)
            batch.update(writingRef, "commentCount", FieldValue.increment(1))

            com.google.android.gms.tasks.Tasks.await(batch.commit(), 10, java.util.concurrent.TimeUnit.SECONDS)

            // Sync with local Room database
            val localWriting = writingDao.getWritingByIdDirect(writingId)
            if (localWriting != null) {
                writingDao.updateCommentCount(writingId, localWriting.commentCount + 1)
            }

            Result.success(comment)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "addComment error: ${e.message}", e)
            Result.failure(Exception(e.message ?: "মন্তব্য পাঠানো সম্ভব হয়নি।"))
        }
    }

    suspend fun deleteComment(
        writingId: String,
        commentId: String,
        userId: String,
        isAdmin: Boolean
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (writingId.isBlank() || commentId.isBlank()) {
            return@withContext Result.failure(Exception("মন্তব্য তথ্য পাওয়া যায়নি।"))
        }

        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val writingRef = fs.collection("writings").document(writingId)
            val commentRef = writingRef.collection("comments").document(commentId)

            val commentDoc = com.google.android.gms.tasks.Tasks.await(commentRef.get(), 8, java.util.concurrent.TimeUnit.SECONDS)
            if (!commentDoc.exists()) {
                return@withContext Result.failure(Exception("মন্তব্যটি খুঁজে পাওয়া যায়নি।"))
            }

            val authorUid = commentDoc.getString("userId") ?: commentDoc.getString("uid") ?: ""
            if (!isAdmin && authorUid != userId) {
                return@withContext Result.failure(Exception("শুধুমাত্র নিজের মন্তব্য বা এডমিন মুছে ফেলতে পারবেন।"))
            }

            // C01: Atomic batch touches ONLY writings/{id} + comments/{commentId} (never admin-only submissions/{id})
            val batch = fs.batch()
            batch.delete(commentRef)
            batch.update(writingRef, "commentCount", FieldValue.increment(-1))

            com.google.android.gms.tasks.Tasks.await(batch.commit(), 10, java.util.concurrent.TimeUnit.SECONDS)

            // Update local Room database
            val localWriting = writingDao.getWritingByIdDirect(writingId)
            if (localWriting != null) {
                writingDao.updateCommentCount(writingId, maxOf(0, localWriting.commentCount - 1))
            }

            Result.success(true)
        } catch (e: Exception) {
            android.util.Log.e("LiteratureRepository", "deleteComment error: ${e.message}", e)
            Result.failure(Exception(e.message ?: "মন্তব্য মুছে ফেলা সম্ভব হয়নি।"))
        }
    }

    suspend fun incrementWritingViews(writingId: String) = withContext(Dispatchers.IO) {
        if (writingId.isBlank()) return@withContext
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            fs.collection("writings").document(writingId).update("views", FieldValue.increment(1))
            val local = writingDao.getWritingByIdDirect(writingId)
            if (local != null) {
                writingDao.updateWriting(local.copy(views = local.views + 1))
            }
        } catch (e: Exception) {
            // Safe fallback
        }
    }

    // ==========================================
    // 📚 EBOOK MANAGEMENT METHODS (Firestore: ebooks)
    // ==========================================

    suspend fun saveEbook(ebook: Ebook): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val ebookId = if (ebook.ebookId.isBlank()) "ebook_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12) else ebook.ebookId
            val finalEbook = ebook.copy(
                ebookId = ebookId,
                updatedAt = System.currentTimeMillis()
            )
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("ebooks").document(ebookId).set(finalEbook.toMap(), SetOptions.merge())
            )
            val current = _allEbooks.value.toMutableList()
            val index = current.indexOfFirst { it.ebookId == ebookId }
            if (index >= 0) {
                current[index] = finalEbook
            } else {
                current.add(0, finalEbook)
            }
            _allEbooks.value = current
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleEbookPublish(ebookId: String, publish: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("ebooks").document(ebookId).update(
                    mapOf(
                        "published" to publish,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            )
            val current = _allEbooks.value.map {
                if (it.ebookId == ebookId) it.copy(published = publish, updatedAt = System.currentTimeMillis()) else it
            }
            _allEbooks.value = current
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEbook(ebookId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            // Strictly delete only the ebook document from the ebooks collection
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("ebooks").document(ebookId).delete()
            )
            val current = _allEbooks.value.filterNot { it.ebookId == ebookId }
            _allEbooks.value = current
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getEbookById(ebookId: String): Ebook? {
        return _allEbooks.value.find { it.ebookId == ebookId }
    }

    // ==========================================
    // 🎓 TUTORIAL MANAGEMENT METHODS (Firestore: tutorials)
    // ==========================================

    suspend fun saveTutorial(tutorial: Tutorial): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val tutorialId = if (tutorial.id.isNotBlank()) tutorial.id else UUID.randomUUID().toString()
            val finalTutorial = tutorial.copy(
                id = tutorialId,
                updatedAt = System.currentTimeMillis()
            )
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("tutorials").document(tutorialId).set(finalTutorial.toMap(), SetOptions.merge())
            )
            val current = _allTutorials.value.toMutableList()
            val index = current.indexOfFirst { it.id == tutorialId }
            if (index >= 0) {
                current[index] = finalTutorial
            } else {
                current.add(finalTutorial)
            }
            _allTutorials.value = current.sortedWith(compareBy<Tutorial> { it.displayOrder }.thenByDescending { it.createdAt })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleTutorialPublish(tutorialId: String, publish: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("tutorials").document(tutorialId).update(
                    mapOf(
                        "published" to publish,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            )
            val current = _allTutorials.value.map {
                if (it.id == tutorialId) it.copy(published = publish, updatedAt = System.currentTimeMillis()) else it
            }
            _allTutorials.value = current
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTutorialDisplayOrder(tutorialId: String, order: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("tutorials").document(tutorialId).update(
                    mapOf(
                        "displayOrder" to order,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            )
            val current = _allTutorials.value.map {
                if (it.id == tutorialId) it.copy(displayOrder = order, updatedAt = System.currentTimeMillis()) else it
            }
            _allTutorials.value = current.sortedWith(compareBy<Tutorial> { it.displayOrder }.thenByDescending { it.createdAt })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTutorial(tutorialId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("tutorials").document(tutorialId).delete()
            )
            val current = _allTutorials.value.filterNot { it.id == tutorialId }
            _allTutorials.value = current
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getTutorialById(tutorialId: String): Tutorial? {
        return _allTutorials.value.find { it.id == tutorialId }
    }

    private fun getDefaultTutorials(): List<Tutorial> {
        return listOf(
            Tutorial(
                id = "default_tut_submit",
                title = "সাহিত্যের ইচ্ছেঘুড়িতে কীভাবে নতুন লেখা জমা দেবেন?",
                description = "সহজ কয়েকটি ধাপে আপনার স্বরচিত কবিতা, গল্প বা প্রবন্ধ প্রকাশ করার পূর্ণাঙ্গ নির্দেশিকা ভিডিও।",
                videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                thumbnailUrl = "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                videoType = TutorialLinkUtil.TYPE_YOUTUBE,
                category = "লেখা প্রকাশ",
                published = true,
                displayOrder = 1
            ),
            Tutorial(
                id = "default_tut_ebook",
                title = "ইবুক কর্নার ও অফলাইন লাইব্রেরি ব্যবহারের নিয়ম",
                description = "অনলাইন ও অফলাইনে সম্পূর্ণ বিনামূল্যে সাহিত্যগ্রন্থ ও ক্লাসিক বই পড়ার সহজ নির্দেশিকা।",
                videoUrl = "https://www.facebook.com/watch/?v=1234567890",
                thumbnailUrl = "",
                videoType = TutorialLinkUtil.TYPE_FACEBOOK,
                category = "ইবুক গাইড",
                published = true,
                displayOrder = 2
            ),
            Tutorial(
                id = "default_tut_profile",
                title = "লেখক প্রোফাইল সাজানো ও সাহিত্য পুরস্কার নির্দেশিকা",
                description = "প্রোফাইল ফটো, সোশ্যাল লিঙ্ক ও বায়ো যুক্ত করে পাঠক মহলে সংযোগ বাড়ানোর পদ্ধতি।",
                videoUrl = "https://drive.google.com/file/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs/view",
                thumbnailUrl = "",
                videoType = TutorialLinkUtil.TYPE_GOOGLE_DRIVE,
                category = "প্রোফাইল গাইড",
                published = true,
                displayOrder = 3
            )
        )
    }

    // -------------------------------------------------------------
    // Announcements Admin Operations (Scrolling Announcement Feature)
    // -------------------------------------------------------------
    suspend fun createAnnouncement(announcement: Announcement): Result<String> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val docRef = if (announcement.id.isNotBlank()) {
                fs.collection("announcements").document(announcement.id)
            } else {
                fs.collection("announcements").document()
            }
            val finalObj = announcement.copy(
                id = docRef.id,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            com.google.android.gms.tasks.Tasks.await(docRef.set(finalObj.toMap()))
            val current = _allAnnouncements.value.filterNot { it.id == finalObj.id } + finalObj
            val sorted = current.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })
            _allAnnouncements.value = sorted
            saveCachedAnnouncements(sorted)
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAnnouncement(announcement: Announcement): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val finalObj = announcement.copy(updatedAt = System.currentTimeMillis())
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("announcements").document(finalObj.id).set(finalObj.toMap(), SetOptions.merge())
            )
            val current = _allAnnouncements.value.map {
                if (it.id == finalObj.id) finalObj else it
            }
            val sorted = current.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })
            _allAnnouncements.value = sorted
            saveCachedAnnouncements(sorted)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleAnnouncementActive(announcementId: String, isActive: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("announcements").document(announcementId).update(
                    mapOf(
                        "isActive" to isActive,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            )
            val current = _allAnnouncements.value.map {
                if (it.id == announcementId) it.copy(isActive = isActive, updatedAt = System.currentTimeMillis()) else it
            }
            _allAnnouncements.value = current
            saveCachedAnnouncements(current)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("announcements").document(announcementId).delete()
            )
            val current = _allAnnouncements.value.filterNot { it.id == announcementId }
            _allAnnouncements.value = current
            saveCachedAnnouncements(current)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getAnnouncementById(announcementId: String): Announcement? {
        return _allAnnouncements.value.find { it.id == announcementId }
    }

    private fun loadCachedAnnouncements(): List<Announcement> {
        return try {
            val json = prefs.getString("cached_announcements_json", null) ?: return emptyList()
            val arr = org.json.JSONArray(json)
            val list = mutableListOf<Announcement>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                val map = mutableMapOf<String, Any?>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.opt(key)
                }
                list.add(Announcement.fromMap(id, map))
            }
            list.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveCachedAnnouncements(list: List<Announcement>) {
        try {
            val arr = org.json.JSONArray()
            for (item in list) {
                val obj = org.json.JSONObject(item.toMap().filterValues { it != null }.plus("id" to item.id))
                arr.put(obj)
            }
            prefs.edit().putString("cached_announcements_json", arr.toString()).apply()
        } catch (e: Exception) {
            // Non-blocking caching
        }
    }

    // Promotional Banners Operations (Dynamic Promotional Banner Carousel Feature)
    private fun requireAuthorizedAdminForBanner(): User {
        val admin = _currentUser.value
        if (admin == null || !admin.isAdminUser()) {
            throw SecurityException("নিরাপত্তা ত্রুটি: শুধুমাত্র অনুমোদিত অ্যাডমিন ব্যানার পরিবর্তন করতে পারবেন।")
        }
        return admin
    }

    suspend fun createPromotionalBanner(banner: BannerModel): Result<String> = withContext(Dispatchers.IO) {
        try {
            val admin = requireAuthorizedAdminForBanner()
            if (!banner.hasValidImage()) {
                return@withContext Result.failure(Exception("ব্যানারের জন্য একটি বৈধ ছবি (গ্যালারি বা ছবির লিঙ্ক) আবশ্যক।"))
            }
            if (banner.linkUrl.isNotBlank() && !BannerModel.isValidExternalUrl(banner.linkUrl)) {
                return@withContext Result.failure(Exception("বাহ্যিক লিঙ্ক অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে।"))
            }
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val docRef = if (banner.id.isNotBlank()) {
                fs.collection("banners").document(banner.id)
            } else {
                fs.collection("banners").document()
            }
            val now = System.currentTimeMillis()
            val finalObj = banner.copy(
                id = docRef.id,
                createdAt = now,
                updatedAt = now
            )
            com.google.android.gms.tasks.Tasks.await(docRef.set(finalObj.toMap()))
            val current = _allPromotionalBanners.value.filterNot { it.id == finalObj.id } + finalObj
            val sorted = BannerModel.sortAllBannersForAdmin(current)
            _allPromotionalBanners.value = sorted
            saveCachedPromotionalBanners(sorted)
            logAdminAction(
                admin = admin,
                actionType = "CREATE_PROMOTIONAL_BANNER",
                targetId = finalObj.id,
                targetType = "promotional_banner",
                details = "Created promotional banner: ${finalObj.title.ifBlank { finalObj.id }}"
            )
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePromotionalBanner(banner: BannerModel): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val admin = requireAuthorizedAdminForBanner()
            if (banner.id.isBlank()) {
                return@withContext Result.failure(Exception("ব্যানার আইডি পাওয়া যায়নি।"))
            }
            if (!banner.hasValidImage()) {
                return@withContext Result.failure(Exception("ব্যানারের জন্য একটি বৈধ ছবি (গ্যালারি বা ছবির লিঙ্ক) আবশ্যক।"))
            }
            if (banner.linkUrl.isNotBlank() && !BannerModel.isValidExternalUrl(banner.linkUrl)) {
                return@withContext Result.failure(Exception("বাহ্যিক লিঙ্ক অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে।"))
            }
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val finalObj = banner.copy(updatedAt = System.currentTimeMillis())
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("banners").document(finalObj.id).set(finalObj.toMap(), SetOptions.merge())
            )
            val current = _allPromotionalBanners.value.map {
                if (it.id == finalObj.id) finalObj else it
            }.let { list ->
                if (list.any { it.id == finalObj.id }) list else list + finalObj
            }
            val sorted = BannerModel.sortAllBannersForAdmin(current)
            _allPromotionalBanners.value = sorted
            saveCachedPromotionalBanners(sorted)
            logAdminAction(
                admin = admin,
                actionType = "UPDATE_PROMOTIONAL_BANNER",
                targetId = finalObj.id,
                targetType = "promotional_banner",
                details = "Updated promotional banner: ${finalObj.title.ifBlank { finalObj.id }}"
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun togglePromotionalBannerActive(bannerId: String, isActive: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val admin = requireAuthorizedAdminForBanner()
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val now = System.currentTimeMillis()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("banners").document(bannerId).update(
                    mapOf(
                        "isActive" to isActive,
                        "updatedAt" to now
                    )
                )
            )
            val current = _allPromotionalBanners.value.map {
                if (it.id == bannerId) it.copy(isActive = isActive, updatedAt = now) else it
            }
            val sorted = BannerModel.sortAllBannersForAdmin(current)
            _allPromotionalBanners.value = sorted
            saveCachedPromotionalBanners(sorted)
            logAdminAction(
                admin = admin,
                actionType = "TOGGLE_PROMOTIONAL_BANNER",
                targetId = bannerId,
                targetType = "promotional_banner",
                details = "Toggled promotional banner active=$isActive"
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePromotionalBannerOrder(bannerId: String, newOrder: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedAdminForBanner()
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val now = System.currentTimeMillis()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("banners").document(bannerId).update(
                    mapOf(
                        "order" to newOrder,
                        "updatedAt" to now
                    )
                )
            )
            val current = _allPromotionalBanners.value.map {
                if (it.id == bannerId) it.copy(order = newOrder, updatedAt = now) else it
            }
            val sorted = BannerModel.sortAllBannersForAdmin(current)
            _allPromotionalBanners.value = sorted
            saveCachedPromotionalBanners(sorted)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePromotionalBanner(bannerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanId = bannerId.trim()
            if (cleanId.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("ব্যানার আইডি পাওয়া যায়নি।"))
            }
            val admin = requireAuthorizedAdminForBanner()
            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            com.google.android.gms.tasks.Tasks.await(
                fs.collection("banners").document(cleanId).delete()
            )
            val current = _allPromotionalBanners.value.filterNot { it.id == cleanId }
            val sorted = BannerModel.sortAllBannersForAdmin(current)
            _allPromotionalBanners.value = sorted
            saveCachedPromotionalBanners(sorted)
            logAdminAction(
                admin = admin,
                actionType = "DELETE_PROMOTIONAL_BANNER",
                targetId = cleanId,
                targetType = "promotional_banner",
                details = "Deleted promotional banner: $cleanId"
            )
            Result.success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun loadCachedPromotionalBanners(): List<BannerModel> {
        return try {
            val json = prefs.getString("cached_promotional_banners_json", null) ?: return emptyList()
            val arr = org.json.JSONArray(json)
            val list = mutableListOf<BannerModel>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                val map = mutableMapOf<String, Any?>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.opt(key)
                }
                list.add(BannerModel.fromMap(id, map))
            }
            BannerModel.sortAllBannersForAdmin(list)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveCachedPromotionalBanners(list: List<BannerModel>) {
        try {
            val arr = org.json.JSONArray()
            for (item in list) {
                val obj = org.json.JSONObject(item.toMap().filterValues { it != null }.plus("id" to item.id))
                arr.put(obj)
            }
            prefs.edit().putString("cached_promotional_banners_json", arr.toString()).apply()
        } catch (e: Exception) {
            // Non-blocking caching
        }
    }

    // Notifications Queries & Operations
    fun getUnreadNotificationsCount(userId: String, userEmail: String): Flow<Int> {
        return notificationDao.getUnreadCount(userId, userEmail)
    }

    fun getUserNotifications(userId: String, userEmail: String): Flow<List<NotificationItem>> {
        return notificationDao.getNotificationsForUserOrEmail(userId, userEmail)
    }

    suspend fun markNotificationsAsRead(userId: String, userEmail: String) = withContext(Dispatchers.IO) {
        notificationDao.markAllAsReadForUser(userId, userEmail)
    }

    // Membership Plans Operations (Admin & Dynamic Controls via settings/membership_plans)
    suspend fun ensureInitialPlans() = withContext(Dispatchers.IO) {
        try {
            // Remove legacy plan IDs so the canonical 5 plans are cleanly shown
            val legacyIds = listOf(
                MembershipPlan.LEGACY_PLAN_1_MONTH,
                MembershipPlan.LEGACY_PLAN_2_MONTHS,
                MembershipPlan.LEGACY_PLAN_1_YEAR,
                "1_month",
                "2_months",
                "3_months",
                "6_months",
                "12_months",
                "plan_free"
            )
            legacyIds.forEach { membershipPlanDao.deletePlanById(it) }

            val existing = membershipPlanDao.getAllPlansDirect()
            val defaultPlans = MembershipPlan.getDefaultPlans()
            val existingIds = existing.map { it.id }.toSet()
            val missingDefaults = defaultPlans.filter { it.id !in existingIds }
            if (existing.isEmpty() || missingDefaults.isNotEmpty()) {
                membershipPlanDao.insertPlans(defaultPlans)
                seedDefaultPlansToFirestore()
            }
        } catch (e: Exception) {
            // Non-blocking
        }
    }

    suspend fun seedDefaultPlansToFirestore() = withContext(Dispatchers.IO) {
        try {
            val fs = FirebaseFirestore.getInstance()
            val defaults = MembershipPlan.getDefaultPlans()
            for (p in defaults) {
                val map = hashMapOf<String, Any?>(
                    "id" to p.id,
                    "title" to p.name,
                    "name" to p.name,
                    "price" to p.price,
                    "durationMonths" to p.durationMonths,
                    "durationDays" to p.durationDays,
                    "description" to p.description,
                    "enabled" to (p.isActive && p.isAvailable),
                    "isActive" to p.isActive,
                    "isAvailable" to p.isAvailable,
                    "order" to p.displayOrder,
                    "displayOrder" to p.displayOrder,
                    "updatedAt" to System.currentTimeMillis()
                )
                fs.collection("membership_plans").document(p.id).set(map, SetOptions.merge())
            }
            val settingsMap = MembershipPlan.toSettingsDocumentMap(defaults, _membershipPlansSystemEnabled.value)
            fs.collection("settings").document("membership_plans").set(settingsMap, SetOptions.merge())
            membershipPlanDao.insertPlans(defaults)
        } catch (e: Exception) {
            // Non-blocking
        }
    }

    private suspend fun syncAllPlansToSettingsDoc() {
        try {
            val allPlans = membershipPlanDao.getAllPlansDirect().ifEmpty { MembershipPlan.getDefaultPlans() }
            val settingsMap = MembershipPlan.toSettingsDocumentMap(allPlans, _membershipPlansSystemEnabled.value)
            FirebaseFirestore.getInstance()
                .collection("settings")
                .document("membership_plans")
                .set(settingsMap, SetOptions.merge())
        } catch (e: Exception) {
            // Non-blocking
        }
    }

    suspend fun setMembershipSystemEnabled(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _membershipPlansSystemEnabled.value = enabled
            syncAllPlansToSettingsDoc()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMembershipPlansSystemEnabled(enabled: Boolean): Result<Unit> =
        setMembershipSystemEnabled(enabled)

    suspend fun updateMembershipPlan(plan: MembershipPlan): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (plan.price < 0.0 || plan.price.isNaN() || plan.price.isInfinite()) {
                return@withContext Result.failure(Exception("প্ল্যানের মূল্য ০ বা তার বেশি বৈধ সংখ্যা হতে হবে।"))
            }
            if (plan.durationMonths <= 0) {
                return@withContext Result.failure(Exception("প্ল্যানের মেয়াদ কমপক্ষে ১ মাস হতে হবে।"))
            }
            membershipPlanDao.updatePlan(plan)
            val fs = FirebaseFirestore.getInstance()
            val map = hashMapOf<String, Any?>(
                "id" to plan.id,
                "title" to plan.name,
                "name" to plan.name,
                "price" to plan.price,
                "durationMonths" to plan.durationMonths,
                "durationDays" to plan.durationDays,
                "description" to plan.description,
                "enabled" to (plan.isActive && plan.isAvailable),
                "isActive" to plan.isActive,
                "isAvailable" to plan.isAvailable,
                "order" to plan.displayOrder,
                "displayOrder" to plan.displayOrder,
                "updatedAt" to System.currentTimeMillis()
            )
            fs.collection("membership_plans").document(plan.id).set(map, SetOptions.merge())
            syncAllPlansToSettingsDoc()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createMembershipPlan(plan: MembershipPlan): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (plan.price < 0.0 || plan.price.isNaN() || plan.price.isInfinite()) {
                return@withContext Result.failure(Exception("প্ল্যানের মূল্য ০ বা তার বেশি বৈধ সংখ্যা হতে হবে।"))
            }
            if (plan.durationMonths <= 0) {
                return@withContext Result.failure(Exception("প্ল্যানের মেয়াদ কমপক্ষে ১ মাস হতে হবে।"))
            }
            membershipPlanDao.insertPlan(plan)
            val fs = FirebaseFirestore.getInstance()
            val map = hashMapOf<String, Any?>(
                "id" to plan.id,
                "title" to plan.name,
                "name" to plan.name,
                "price" to plan.price,
                "durationMonths" to plan.durationMonths,
                "durationDays" to plan.durationDays,
                "description" to plan.description,
                "enabled" to (plan.isActive && plan.isAvailable),
                "isActive" to plan.isActive,
                "isAvailable" to plan.isAvailable,
                "order" to plan.displayOrder,
                "displayOrder" to plan.displayOrder,
                "updatedAt" to System.currentTimeMillis()
            )
            fs.collection("membership_plans").document(plan.id).set(map, SetOptions.merge())
            syncAllPlansToSettingsDoc()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks local Room database (user, payments, writings) for any prior Free Trial usage.
     */
    private suspend fun hasLocalFreeTrialHistory(userId: String, userEmail: String): Boolean {
        val cleanEmail = userEmail.trim()
        val canonicalTarget = User.normalizeCanonicalEmailOrNull(cleanEmail)
        val user = if (userId.isNotBlank()) userDao.getUserByIdDirect(userId) else null
        if (user != null) {
            if (user.membershipStatus.equals("active_free", ignoreCase = true) ||
                user.activePlanId == MembershipPlan.ID_FREE_1_MONTH ||
                user.activePlanId == MembershipPlan.PLAN_FREE
            ) {
                return true
            }
        }
        val payments = paymentDao.getAllPaymentsDirect()
        val hasFreePayment = payments.any { pay ->
            val sameUser = (userId.isNotBlank() && pay.userId == userId) ||
                (cleanEmail.isNotBlank() && pay.userEmail.equals(cleanEmail, ignoreCase = true)) ||
                (canonicalTarget != null && User.normalizeCanonicalEmailOrNull(pay.userEmail) == canonicalTarget)
            val isFreeTrial = pay.utrRef == "FREE_TRIAL" ||
                pay.planId == MembershipPlan.ID_FREE_1_MONTH ||
                pay.planId == MembershipPlan.PLAN_FREE
            sameUser && isFreeTrial && pay.status != Payment.STATUS_REJECTED
        }
        if (hasFreePayment) return true

        if (userId.isNotBlank()) {
            val deterministicSub = writingDao.getWritingByIdDirect("free_trial_sub_$userId")
            if (deterministicSub != null && deterministicSub.status != Writing.STATUS_REJECTED) {
                return true
            }
        }
        return false
    }

    /**
     * Real-time Email Verification reload: NEVER trusts cached `currentUser.isEmailVerified`.
     * Always reloads FirebaseAuth user within a 10s timeout, refreshes the ID token when verified
     * (so Firestore rules see `request.auth.token.email_verified == true` without logout/login),
     * and updates `_isEmailVerified`.
     */
    suspend fun refreshVerificationStatus(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!ensureFirebaseInitialized()) {
                _isEmailVerified.value = false
                return@withContext false
            }
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null || user.isAnonymous) {
                _isEmailVerified.value = false
                return@withContext false
            }
            try {
                withTimeout(10_000L) {
                    user.reload().await()
                }
            } catch (e: TimeoutCancellationException) {
                android.util.Log.w("LiteratureRepository", "refreshVerificationStatus reload timed out")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "refreshVerificationStatus reload warning: ${e.message}")
            }
            val freshUser = FirebaseAuth.getInstance().currentUser
            val verified = freshUser?.isEmailVerified == true
            if (verified && freshUser != null) {
                try {
                    withTimeout(8_000L) {
                        freshUser.getIdToken(true).await()
                    }
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) throw e
                } catch (_: Exception) {
                    // Best-effort fresh ID token refresh for Firestore rules
                }
            }
            _isEmailVerified.value = verified
            verified
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("LiteratureRepository", "refreshVerificationStatus error: ${e.message}")
            false
        }
    }

    /**
     * Sends a Firebase Auth email verification link using `sendEmailVerification().await()`
     * with clear Bengali error handling for rate-limits and network failures.
     */
    suspend fun resendVerificationEmail(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!ensureFirebaseInitialized()) {
                return@withContext Result.failure(Exception("ফায়ারবেস সংযোগ প্রস্তুত নয়। অনুগ্রহ করে পরে চেষ্টা করুন।"))
            }
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null || user.isAnonymous) {
                return@withContext Result.failure(Exception("ভেরিফিকেশন ইমেইল পাঠাতে প্রথমে আপনার অ্যাকাউন্টে লগইন করুন।"))
            }
            // Reload first to check if already verified
            val alreadyVerified = refreshVerificationStatus()
            if (alreadyVerified) {
                return@withContext Result.failure(Exception("আপনার ইমেইল ইতিমধ্যে ভেরিফাই করা হয়েছে! ✅"))
            }
            val freshUser = FirebaseAuth.getInstance().currentUser
                ?: return@withContext Result.failure(Exception("অনুগ্রহ করে পুনরায় লগইন করুন।"))
            withTimeout(10_000L) {
                freshUser.sendEmailVerification().await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("ইমেইল পাঠাতে সময় বেশি লাগছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val raw = e.message?.lowercase() ?: ""
            val msg = when {
                raw.contains("too-many-requests") || raw.contains("blocked all requests") || raw.contains("unusual activity") ->
                    "অল্প সময়ে অনেকবার চেষ্টা করা হয়েছে। অনুগ্রহ করে কিছুক্ষণ অপেক্ষা করে পুনরায় চেষ্টা করুন।"
                raw.contains("network") || raw.contains("unable to resolve") ->
                    "ইন্টারনেট সংযোগ পাওয়া যায়নি। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                else -> "ভেরিফিকেশন ইমেইল পাঠানো যায়নি। অনুগ্রহ করে একটু পর আবার চেষ্টা করুন।"
            }
            Result.failure(Exception(msg))
        }
    }

    /**
     * W-08: Enforces Firebase Auth Email Verification (`reload().await()` + `isEmailVerified` + `getIdToken(true).await()`)
     * and returns `(canonicalEmail, canonicalEmailHash)` before any Free Trial claim.
     */
    private suspend fun verifyAndRefreshEmailToken(): Result<Pair<String, String>> {
        return try {
            ensureFirebaseInitialized()
            val fbUser = FirebaseAuth.getInstance().currentUser
                ?: return Result.failure(Exception("নিরাপত্তা যাচাই: অনুগ্রহ করে প্রথমে লগইন করুন।"))
            if (fbUser.isAnonymous) {
                return Result.failure(Exception("ভেরিফাইড জিমেইল অ্যাকাউন্ট ছাড়া ফ্রি ট্রায়াল গ্রহণ করা যাবে না।"))
            }
            try {
                withTimeout(10_000L) {
                    fbUser.reload().await()
                }
            } catch (e: TimeoutCancellationException) {
                return Result.failure(Exception("ইমেইল ভেরিফিকেশন যাচাই করতে সময় বেশি লাগছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!fbUser.isEmailVerified) {
                    return Result.failure(Exception("ইমেইল স্ট্যাটাস যাচাই করতে ইন্টারনেট সংযোগ প্রয়োজন। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"))
                }
            }
            val freshUser = FirebaseAuth.getInstance().currentUser
                ?: return Result.failure(Exception("নিরাপত্তা যাচাই: অনুগ্রহ করে প্রথমে লগইন করুন।"))
            val isVerifiedNow = freshUser.isEmailVerified
            _isEmailVerified.value = isVerifiedNow
            if (!isVerifiedNow) {
                return Result.failure(
                    Exception("ফ্রি ট্রায়াল পেতে অনুগ্রহ করে প্রথমে আপনার ইমেইল ভেরিফাই (Email Verify) করুন এবং 'ভেরিফিকেশন রিফ্রেশ করুন' বাটনে চাপ দিন।")
                )
            }
            try {
                withTimeout(10_000L) {
                    freshUser.getIdToken(true).await()
                }
            } catch (e: TimeoutCancellationException) {
                return Result.failure(Exception("সার্ভার টোকেন রিফ্রেশ করতে সময় বেশি লাগছে। অনুগ্রহ করে আবার চেষ্টা করুন।"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return Result.failure(Exception("ভেরিফিকেশন টোকেন রিফ্রেশ ব্যর্থ হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।"))
            }
            val rawEmail = freshUser.email ?: ""
            val canonicalEmail = User.normalizeCanonicalEmailOrNull(rawEmail)
                ?: return Result.failure(Exception("আপনার ইমেইল ঠিকানাটি বৈধ নয়।"))
            val canonicalHash = User.canonicalEmailHashOrNull(rawEmail)
                ?: return Result.failure(Exception("ইমেইল যাচাই হ্যাশ তৈরি করা সম্ভব হয়নি।"))
            Result.success(canonicalEmail to canonicalHash)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Refreshes `_hasClaimedFreeTrial` and `_trialEligibilityState` from local Room + remote Firestore
     * (`trial_claims/{uid}` and `trial_email_claims/{emailHash}`), performing safe self-legacy backfill if needed.
     */
    suspend fun refreshTrialEligibilityState(user: User?) {
        if (user == null || user.id.isBlank()) {
            _hasClaimedFreeTrial.value = false
            _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ELIGIBLE
            return
        }
        try {
            val localClaimed = hasLocalFreeTrialHistory(user.id, user.email)
            if (localClaimed) {
                _hasClaimedFreeTrial.value = true
                _trialEligibilityState.value = if (user.membershipStatus.equals("active_free", ignoreCase = true)) {
                    com.example.data.model.TrialEligibilityState.CLAIMED
                } else {
                    com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED
                }
            }

            ensureFirebaseInitialized()
            val fs = FirebaseFirestore.getInstance()
            val uidSnap = try {
                com.google.android.gms.tasks.Tasks.await(
                    fs.collection("trial_claims").document(user.id).get(),
                    6,
                    java.util.concurrent.TimeUnit.SECONDS
                )
            } catch (e: Exception) {
                null
            }

            val canonicalEmail = User.normalizeCanonicalEmailOrNull(user.email)
            val emailHash = User.canonicalEmailHashOrNull(user.email)
            val emailSnap = if (emailHash != null) {
                try {
                    com.google.android.gms.tasks.Tasks.await(
                        fs.collection("trial_email_claims").document(emailHash).get(),
                        6,
                        java.util.concurrent.TimeUnit.SECONDS
                    )
                } catch (e: Exception) {
                    null
                }
            } else null

            if (uidSnap != null && uidSnap.exists()) {
                _hasClaimedFreeTrial.value = true
                val status = uidSnap.getString("status") ?: "CLAIMED"
                _trialEligibilityState.value = when (status) {
                    "PENDING_APPROVAL" -> com.example.data.model.TrialEligibilityState.PENDING
                    "REJECTED" -> com.example.data.model.TrialEligibilityState.REJECTED
                    else -> com.example.data.model.TrialEligibilityState.CLAIMED
                }
                return
            }

            if (emailSnap != null && emailSnap.exists()) {
                _hasClaimedFreeTrial.value = true
                val claimedUid = emailSnap.getString("uid") ?: ""
                _trialEligibilityState.value = if (claimedUid.isNotBlank() && claimedUid != user.id) {
                    com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED
                } else {
                    com.example.data.model.TrialEligibilityState.CLAIMED
                }
                return
            }

            // W-07: Safe self-legacy backfill if user has verified historical Free Trial evidence on profile
            if (canonicalEmail != null && emailHash != null &&
                !user.isLifetimeAccess() &&
                !(user.membershipStatus.equals("active", ignoreCase = true) && user.isMembershipActive()) &&
                (user.membershipStatus.equals("active_free", ignoreCase = true) ||
                    user.activePlanId == MembershipPlan.ID_FREE_1_MONTH ||
                    user.activePlanId == MembershipPlan.PLAN_FREE)
            ) {
                _hasClaimedFreeTrial.value = true
                _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.CLAIMED
                val fbUser = FirebaseAuth.getInstance().currentUser
                if (fbUser != null && fbUser.uid == user.id && fbUser.isEmailVerified) {
                    try {
                        val uidRef = fs.collection("trial_claims").document(user.id)
                        val emailRef = fs.collection("trial_email_claims").document(emailHash)
                        val backfillPayload = hashMapOf<String, Any?>(
                            "uid" to user.id,
                            "canonicalEmail" to canonicalEmail,
                            "canonicalEmailHash" to emailHash,
                            "planId" to MembershipPlan.ID_FREE_1_MONTH,
                            "claimSource" to "self_legacy_backfill",
                            "status" to "CLAIMED",
                            "evidenceType" to "EVIDENCE_USER_PROFILE",
                            "evidenceDocId" to user.id,
                            "trialStartAt" to (if (user.membershipStartAt > 0L) user.membershipStartAt else user.createdAt),
                            "trialEndAt" to user.membershipExpiresAt,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        com.google.android.gms.tasks.Tasks.await(
                            fs.runTransaction { tx ->
                                if (!tx.get(uidRef).exists() && !tx.get(emailRef).exists()) {
                                    tx.set(uidRef, backfillPayload)
                                    tx.set(emailRef, backfillPayload)
                                }
                                null
                            },
                            8,
                            java.util.concurrent.TimeUnit.SECONDS
                        )
                    } catch (e: Exception) {
                        // Non-blocking backfill attempt
                    }
                }
                return
            }

            if (!localClaimed) {
                _hasClaimedFreeTrial.value = false
                _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ELIGIBLE
            }
        } catch (e: Exception) {
            // Preserve existing state on transient error
        }
    }

    suspend fun activateFreePlan(plan: MembershipPlan, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            withTimeout(15_000L) {
                if (!plan.isFree) {
                    return@withTimeout Result.failure(Exception("এটি বিনামূল্যের প্ল্যান নয়।"))
                }
                val localUser = userDao.getUserByIdDirect(userId) ?: _currentUser.value
                    ?: return@withTimeout Result.failure(Exception("ব্যবহারকারী অ্যাকাউন্ট পাওয়া যায়নি।"))

                // W-06: Active Paid & Lifetime non-downgrade protection
                if (localUser.isLifetimeAccess() || localUser.isMembershipActive()) {
                    return@withTimeout Result.failure(Exception("আপনার সদস্যপদ ইতিমধ্যে সক্রিয় রয়েছে।"))
                }

                // W-04: Single Free Trial enforcement (Local + StateFlow pre-check)
                if (_hasClaimedFreeTrial.value || hasLocalFreeTrialHistory(localUser.id, localUser.email)) {
                    _hasClaimedFreeTrial.value = true
                    _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED
                    return@withTimeout Result.failure(
                        Exception("একটি অ্যাকাউন্ট বা জিমেইল থেকে শুধুমাত্র একবার ৩০ দিনের ফ্রি ট্রায়াল নেওয়া যায়।")
                    )
                }

                // W-08: Mandatory Verified Email (reload().await() + fresh ID token)
                val (canonicalEmail, canonicalEmailHash) = verifyAndRefreshEmailToken().getOrElse { err ->
                    return@withTimeout Result.failure(err)
                }

                val activeUid = FirebaseAuth.getInstance().currentUser?.uid ?: localUser.id
                val user = if (localUser.id != activeUid) localUser.copy(id = activeUid) else localUser

                // W-05: Strict 30-day window (30 x 24 hours = 2,592,000,000 ms) & deterministic payment ID
                val startAt = System.currentTimeMillis() - 1000L
                val newExpiry = startAt + User.FREE_TRIAL_DURATION_MILLIS
                val paymentId = "free_trial_pay_${user.id}"

                val freePayment = Payment(
                    id = paymentId,
                    userId = user.id,
                    userEmail = user.email,
                    userName = user.name,
                    userPhone = user.phone,
                    paymentType = Payment.TYPE_REGISTRATION,
                    amount = 0.0,
                    utrRef = "FREE_TRIAL",
                    paymentDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(startAt)),
                    paymentTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(startAt)),
                    status = Payment.STATUS_VERIFIED,
                    adminMessage = "অ্যাডমিন অনুমোদিত ফ্রি প্ল্যান অ্যাক্টিভেশন",
                    verifiedByAdminId = "system_free_plan",
                    verificationDate = startAt,
                    planId = MembershipPlan.ID_FREE_1_MONTH,
                    planName = plan.name,
                    planDurationMonths = 1,
                    planDurationDays = User.FREE_TRIAL_DURATION_DAYS,
                    membershipStartAt = startAt,
                    membershipExpiresAt = newExpiry
                )

                val updatedUser = user.copy(
                    isVerifiedMember = true,
                    subscriptionValidUntil = newExpiry,
                    hasPaidRegistration = false,
                    activePlanId = MembershipPlan.ID_FREE_1_MONTH,
                    activePlanName = plan.name,
                    membershipStartAt = startAt,
                    membershipExpiresAt = newExpiry,
                    activePaymentId = paymentId,
                    membershipStatus = "active_free",
                    role = if (user.role == User.ROLE_USER) User.ROLE_WRITER else user.role
                )

                // W-04: Atomic 4-Document Firestore Transaction (trial_claims, trial_email_claims, users, payments)
                try {
                    ensureFirebaseInitialized()
                    val fs = FirebaseFirestore.getInstance()
                    val uidClaimRef = fs.collection("trial_claims").document(user.id)
                    val emailClaimRef = fs.collection("trial_email_claims").document(canonicalEmailHash)
                    val userRef = fs.collection("users").document(user.id)
                    val payRef = fs.collection("payments").document(paymentId)

                    // Ensure users/{uid} exists before the atomic transaction so Firestore evaluates `allow update`
                    val existingUserSnap = userRef.get().await()
                    if (!existingUserSnap.exists()) {
                        val baseUserMap = hashMapOf<String, Any?>(
                            "id" to user.id,
                            "email" to (FirebaseAuth.getInstance().currentUser?.email ?: user.email),
                            "name" to user.name,
                            "role" to if (user.role == User.ROLE_WRITER) User.ROLE_WRITER else User.ROLE_USER,
                            "isSuperAdmin" to false,
                            "hasPaidRegistration" to false,
                            "membershipStatus" to "",
                            "createdAt" to user.createdAt
                        )
                        userRef.set(baseUserMap, SetOptions.merge()).await()
                    }

                    val claimPayload = hashMapOf<String, Any?>(
                        "uid" to user.id,
                        "canonicalEmail" to canonicalEmail,
                        "canonicalEmailHash" to canonicalEmailHash,
                        "planId" to MembershipPlan.ID_FREE_1_MONTH,
                        "claimSource" to "self_free_plan",
                        "status" to "CLAIMED",
                        "trialStartAt" to startAt,
                        "trialEndAt" to newExpiry,
                        "paymentId" to paymentId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    // Omit `hasPaidRegistration` to avoid affectedKeys rule mismatch on older user docs;
                    // save both `status = "active"` and `membershipStatus = "active_free"` with 30-day expiry.
                    val uMap = hashMapOf<String, Any?>(
                        "isVerifiedMember" to true,
                        "subscriptionValidUntil" to newExpiry,
                        "activePlanId" to MembershipPlan.ID_FREE_1_MONTH,
                        "activePlanName" to plan.name,
                        "membershipStartAt" to startAt,
                        "membershipExpiresAt" to newExpiry,
                        "activePaymentId" to paymentId,
                        "status" to "active",
                        "membershipStatus" to "active_free",
                        "role" to updatedUser.role,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    val payMap = hashMapOf<String, Any?>(
                        "id" to freePayment.id,
                        "userId" to freePayment.userId,
                        "userEmail" to freePayment.userEmail,
                        "userName" to freePayment.userName,
                        "paymentType" to freePayment.paymentType,
                        "amount" to 0,
                        "utrRef" to "FREE_TRIAL",
                        "status" to Payment.STATUS_VERIFIED,
                        "planId" to MembershipPlan.ID_FREE_1_MONTH,
                        "planName" to plan.name,
                        "planDurationMonths" to 1,
                        "planDurationDays" to User.FREE_TRIAL_DURATION_DAYS,
                        "membershipStartAt" to startAt,
                        "membershipExpiresAt" to newExpiry,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    fs.runTransaction { tx ->
                        val uidSnap = tx.get(uidClaimRef)
                        val emailSnap = tx.get(emailClaimRef)
                        if (uidSnap.exists() || emailSnap.exists()) {
                            throw IllegalStateException("ALREADY_CLAIMED_FREE_TRIAL")
                        }
                        tx.set(uidClaimRef, claimPayload)
                        tx.set(emailClaimRef, claimPayload)
                        tx.set(userRef, uMap, SetOptions.merge())
                        tx.set(payRef, payMap)
                        null
                    }.await()
                } catch (e: TimeoutCancellationException) {
                    throw e
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.message ?: ""
                    if (msg.contains("ALREADY_CLAIMED_FREE_TRIAL")) {
                        _hasClaimedFreeTrial.value = true
                        _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.ALREADY_CLAIMED
                        return@withTimeout Result.failure(
                            Exception("এই অ্যাকাউন্ট বা ইমেইল থেকে ইতিমধ্যে ১ মাসের ফ্রি ট্রায়াল ব্যবহৃত হয়েছে।")
                        )
                    }
                    if (msg.contains("PERMISSION_DENIED")) {
                        return@withTimeout Result.failure(
                            Exception("অনুমতি যাচাই ব্যর্থ হয়েছে। অনুগ্রহ করে 'ভেরিফিকেশন রিফ্রেশ করুন' বাটনে চাপ দিয়ে ইমেইল ভেরিফিকেশন নিশ্চিত করে আবার চেষ্টা করুন।")
                        )
                    }
                    return@withTimeout Result.failure(
                        Exception("ফ্রি ট্রায়াল সক্রিয় করতে ইন্টারনেট সংযোগ প্রয়োজন। অনুগ্রহ করে সংযোগ পরীক্ষা করে পুনরায় চেষ্টা করুন।")
                    )
                }

                paymentDao.insertPayment(freePayment)
                userDao.insertUser(updatedUser)
                _currentUser.value = updatedUser
                _hasClaimedFreeTrial.value = true
                _trialEligibilityState.value = com.example.data.model.TrialEligibilityState.CLAIMED
                attachCurrentUserDocumentListener(updatedUser.id)

                Result.success(true)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(
                Exception("সার্ভারের সাথে সংযোগে সময় বেশি লাগছে। অনুগ্রহ করে ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "ফ্রি ট্রায়াল সক্রিয় করা সম্ভব হয়নি। আবার চেষ্টা করুন।"))
        }
    }

    // =========================================================================
    // URL-BASED CATEGORY MANAGEMENT & WRITING POSTER URL UPDATES (ADMIN ONLY)
    // =========================================================================

    private fun cacheCategoriesConfig(items: List<LiteratureCategoryItem>) {
        try {
            val arr = org.json.JSONArray()
            for (item in items) {
                val obj = org.json.JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("iconImageUrl", item.iconImageUrl)
                    put("bannerImageUrl", item.bannerImageUrl)
                    put("description", item.description)
                    put("displayOrder", item.displayOrder)
                    put("isActive", item.isActive)
                    put("isPredefined", item.isPredefined)
                }
                arr.put(obj)
            }
            prefs.edit().putString("cached_categories_config_json", arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadCachedCategoriesConfig(): List<LiteratureCategoryItem> {
        return try {
            val raw = prefs.getString("cached_categories_config_json", null)
            if (raw.isNullOrBlank()) return LiteratureCategories.PREDEFINED_CATEGORY_ITEMS
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<LiteratureCategoryItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val map = mapOf(
                    "id" to obj.optString("id"),
                    "name" to obj.optString("name"),
                    "iconImageUrl" to obj.optString("iconImageUrl"),
                    "bannerImageUrl" to obj.optString("bannerImageUrl"),
                    "description" to obj.optString("description"),
                    "displayOrder" to obj.optInt("displayOrder", i + 1),
                    "isActive" to obj.optBoolean("isActive", true),
                    "isPredefined" to obj.optBoolean("isPredefined", false)
                )
                LiteratureCategoryItem.fromFirestoreMap(map)?.let { list.add(it) }
            }
            LiteratureCategories.mergeCategories(list)
        } catch (_: Exception) {
            LiteratureCategories.PREDEFINED_CATEGORY_ITEMS
        }
    }

    /**
     * Updates a Writing's 9:16 Poster / Banner URL safely using SetOptions.merge()
     * so ZERO existing fields in 'submitted_literatures', 'writings', or 'submissions' are lost.
     */
    suspend fun updateWritingBannerUrl(
        writingId: String,
        newBannerUrl: String,
        adminUserId: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন পোস্টার URL পরিবর্তন করতে পারেন।"))
            }

            val cleanUrl = newBannerUrl.trim()
            val syntaxCheck = ImageUrlValidator.validateSyntax(cleanUrl, allowEmpty = true)
            if (!syntaxCheck.isValid) {
                return@withContext Result.failure(Exception(syntaxCheck.errorMessageBn))
            }

            val existing = writingDao.getWritingByIdDirect(writingId)
            if (existing != null) {
                writingDao.updateWriting(existing.copy(coverPhotoUrl = syntaxCheck.cleanUrl))
            }

            try {
                ensureFirebaseInitialized()
                ensureFirebaseAuth()
                val patch = mapOf(
                    "bannerImageUrl" to syntaxCheck.cleanUrl,
                    "coverPhotoUrl" to syntaxCheck.cleanUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val fs = FirebaseFirestore.getInstance()
                fs.collection("submitted_literatures").document(writingId).set(patch, SetOptions.merge())
                fs.collection("writings").document(writingId).set(patch, SetOptions.merge())
                fs.collection("submissions").document(writingId).set(patch, SetOptions.merge())
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "updateWritingBannerUrl remote sync warning: ${e.message}")
            }

            logAdminAction(
                admin = admin,
                actionType = "update_writing_poster_url",
                targetId = writingId,
                targetType = "writing",
                details = if (syntaxCheck.cleanUrl.isBlank()) "পোস্টার ইমেজ URL সরানো হয়েছে" else "পোস্টার ইমেজ URL আপডেট করা হয়েছে"
            )
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Saves or updates a Category Item in 'settings/categories_config' (Admin only).
     */
    suspend fun saveCategoryItem(
        item: LiteratureCategoryItem,
        adminUserId: String
    ): Result<List<LiteratureCategoryItem>> = withContext(Dispatchers.IO) {
        try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন ক্যাটাগরি পরিবর্তন করতে পারেন।"))
            }

            val cleanName = item.name.trim()
            if (cleanName.isBlank() || cleanName == LiteratureCategories.ALL) {
                return@withContext Result.failure(Exception("অনুগ্রহ করে একটি বৈধ ক্যাটাগরির নাম দিন।"))
            }

            val iconCheck = ImageUrlValidator.validateSyntax(item.iconImageUrl, allowEmpty = true)
            if (!iconCheck.isValid) {
                return@withContext Result.failure(Exception("ক্যাটাগরি আইকন URL ত্রুটি: ${iconCheck.errorMessageBn}"))
            }

            val bannerCheck = ImageUrlValidator.validateSyntax(item.bannerImageUrl, allowEmpty = true)
            if (!bannerCheck.isValid) {
                return@withContext Result.failure(Exception("ক্যাটাগরি ব্যানার URL ত্রুটি: ${bannerCheck.errorMessageBn}"))
            }

            val sanitizedItem = item.copy(
                id = item.id.trim().ifBlank { LiteratureCategories.generateCategoryId(cleanName) },
                name = cleanName,
                iconImageUrl = iconCheck.cleanUrl,
                bannerImageUrl = bannerCheck.cleanUrl,
                description = item.description.trim(),
                displayOrder = item.displayOrder.coerceAtLeast(1),
                isPredefined = LiteratureCategories.isPredefinedCategoryName(cleanName)
            )

            val currentList = _allCategoriesConfig.value.toMutableList()
            val idx = currentList.indexOfFirst {
                it.name.trim() == cleanName || it.id.trim().equals(sanitizedItem.id, ignoreCase = true)
            }
            if (idx >= 0) {
                currentList[idx] = sanitizedItem
            } else {
                currentList.add(sanitizedItem)
            }

            val merged = LiteratureCategories.mergeCategories(currentList)
            _allCategoriesConfig.value = merged
            cacheCategoriesConfig(merged)

            try {
                ensureFirebaseInitialized()
                ensureFirebaseAuth()
                val docData = mapOf(
                    "updatedAt" to System.currentTimeMillis(),
                    "updatedBy" to admin.email,
                    "categories" to merged.map { it.toFirestoreMap() }
                )
                val task = FirebaseFirestore.getInstance()
                    .collection(LiteratureCategories.SETTINGS_COLLECTION)
                    .document(LiteratureCategories.CATEGORIES_CONFIG_DOC)
                    .set(docData, SetOptions.merge())
                com.google.android.gms.tasks.Tasks.await(task, 10, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "saveCategoryItem Firestore sync warning: ${e.message}")
            }

            logAdminAction(
                admin = admin,
                actionType = "save_category_config",
                targetId = sanitizedItem.id,
                targetType = "category",
                details = "ক্যাটাগরি আপডেট: ${sanitizedItem.name}"
            )

            Result.success(merged)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Deletes a custom dynamic category or resets a predefined category's custom URLs to default.
     */
    suspend fun deleteOrResetCategoryItem(
        categoryIdOrName: String,
        adminUserId: String
    ): Result<List<LiteratureCategoryItem>> = withContext(Dispatchers.IO) {
        try {
            val admin = userDao.getUserByIdDirect(adminUserId) ?: _currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                return@withContext Result.failure(Exception("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন ক্যাটাগরি পরিবর্তন করতে পারেন।"))
            }

            val cleanTarget = categoryIdOrName.trim()
            val updatedList = _allCategoriesConfig.value.mapNotNull { existing ->
                val matches = existing.id.equals(cleanTarget, ignoreCase = true) || existing.name == cleanTarget
                if (!matches) {
                    existing
                } else if (existing.isPredefined || LiteratureCategories.isPredefinedCategoryName(existing.name)) {
                    val base = LiteratureCategories.PREDEFINED_CATEGORY_ITEMS.firstOrNull { it.name == existing.name }
                    base ?: existing.copy(iconImageUrl = "", bannerImageUrl = "", isActive = true)
                } else {
                    null
                }
            }

            val merged = LiteratureCategories.mergeCategories(updatedList)
            _allCategoriesConfig.value = merged
            cacheCategoriesConfig(merged)

            try {
                ensureFirebaseInitialized()
                ensureFirebaseAuth()
                val docData = mapOf(
                    "updatedAt" to System.currentTimeMillis(),
                    "updatedBy" to admin.email,
                    "categories" to merged.map { it.toFirestoreMap() }
                )
                val task = FirebaseFirestore.getInstance()
                    .collection(LiteratureCategories.SETTINGS_COLLECTION)
                    .document(LiteratureCategories.CATEGORIES_CONFIG_DOC)
                    .set(docData, SetOptions.merge())
                com.google.android.gms.tasks.Tasks.await(task, 10, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: Exception) {
                android.util.Log.w("LiteratureRepository", "deleteOrResetCategoryItem Firestore sync warning: ${e.message}")
            }

            Result.success(merged)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // App Info Constants
    object DeveloperInfo {
        const val DEVELOPER_NAME = "B. H. Mondal"
        const val ADDRESS = "Baranaldaha, Chotonaldaha, Plassey, Nadia, West Bengal – 741156"
        const val MOBILE = "08609374806"
        const val EMAIL = "baborhossain225@gmail.com"

        const val PAYMENT_PHONEPE_GPAY = "08609374806"
        const val BANK_ACCOUNT_NO = "1811201700107957"
        const val BANK_IFSC = "PUNB0181120"
        const val BANK_NAME = "Kutub Minar Mandal"
    }
}
