package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AppBanner
import com.example.data.model.BannerModel
import com.example.data.model.Ebook
import com.example.data.model.Tutorial
import com.example.data.model.Announcement
import com.example.data.model.Payment
import com.example.data.model.PhonePeQrConfig
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.data.model.WritingComment
import com.example.data.model.MembershipPlan
import com.example.data.model.MagicBoxGift
import com.example.data.model.MagicBoxChallenge
import com.example.data.model.MagicBoxFavorite
import com.example.data.model.MagicBoxReadingHistory
import com.example.data.model.PosterDesignState
import com.example.data.model.ShareStudioLinkConfig
import com.example.data.model.LiteratureCategories
import com.example.data.model.LiteratureCategoryItem
import com.example.data.model.ImageUrlValidator
import com.example.data.repository.LiteratureRepository
import com.example.data.repository.PosterRenderResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = LiteratureRepository(db, application)
    private val invoicePrefs = application.getSharedPreferences("sahitya_ichheghuri_invoice_prefs", android.content.Context.MODE_PRIVATE)
    val invoiceRepository = com.example.data.repository.InvoiceRepository(
        invoiceDao = db.invoiceDao(),
        adminActionDao = db.adminActionDao(),
        context = application,
        prefs = invoicePrefs
    )
    val invoicePdfGenerator = com.example.service.InvoicePdfGenerator(application)

    val currentUser: StateFlow<User?> = repository.currentUser

    init {
        viewModelScope.launch {
            currentUser.collect { user ->
                invoiceRepository.onActiveUserChanged(user)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        resendCooldownJob?.cancel()
        repository.cleanup()
    }
    val hasClaimedFreeTrial: StateFlow<Boolean> = repository.hasClaimedFreeTrial
    val trialEligibilityState: StateFlow<com.example.data.model.TrialEligibilityState> = repository.trialEligibilityState
    val isEmailVerified: StateFlow<Boolean> = repository.isEmailVerified
    val isAuthChecking: StateFlow<Boolean> = repository.isAuthChecking
    val fontSizeSp: StateFlow<Int> = repository.fontSizeSp
    val selectedBengaliFont: StateFlow<com.example.ui.theme.BengaliFont> = repository.selectedBengaliFont

    // Email Verification & Free Trial Activation UI State
    private val _isRefreshingVerification = MutableStateFlow(false)
    val isRefreshingVerification: StateFlow<Boolean> = _isRefreshingVerification.asStateFlow()

    private val _isResendingVerification = MutableStateFlow(false)
    val isResendingVerification: StateFlow<Boolean> = _isResendingVerification.asStateFlow()

    private val _resendVerificationCooldownSeconds = MutableStateFlow(0)
    val resendVerificationCooldownSeconds: StateFlow<Int> = _resendVerificationCooldownSeconds.asStateFlow()
    private var resendCooldownJob: Job? = null

    private val _isActivatingFreeTrial = MutableStateFlow(false)
    val isActivatingFreeTrial: StateFlow<Boolean> = _isActivatingFreeTrial.asStateFlow()

    private val _freeTrialErrorMessage = MutableStateFlow<String?>(null)
    val freeTrialErrorMessage: StateFlow<String?> = _freeTrialErrorMessage.asStateFlow()

    // UI Message Events
    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    // Public Writings Streams
    val approvedWritings = repository.approvedWritings
    val savedWritings = repository.savedWritings
    val pendingWritings = repository.pendingWritings
    val rejectedWritings = repository.rejectedWritings
    val correctionWritings = repository.correctionWritings

    val allMembershipPlans: StateFlow<List<MembershipPlan>> = repository.allMembershipPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val availableMembershipPlans: StateFlow<List<MembershipPlan>> = repository.availableMembershipPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val membershipPlansSystemEnabled: StateFlow<Boolean> = repository.membershipPlansSystemEnabled

    // PhonePe Static QR Configuration & Preselected Plan State
    val phonePeQrConfig: StateFlow<PhonePeQrConfig> = repository.phonePeQrConfig
    private val _selectedPaymentPlanId = MutableStateFlow<String?>(null)
    val selectedPaymentPlanId: StateFlow<String?> = _selectedPaymentPlanId.asStateFlow()

    fun selectPlanForPayment(planId: String?) {
        _selectedPaymentPlanId.value = planId?.takeIf { it.isNotBlank() }
    }

    // Author's Published Writings (Filtered by UID and fallback to Email for legacy compatibility)
    @OptIn(ExperimentalCoroutinesApi::class)
    val myPublishedWritings: StateFlow<List<Writing>> = currentUser.flatMapLatest { user ->
        if (user != null) {
            repository.getPublishedWritingsForAuthor(userId = user.id, email = user.email)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val myPublishedWritingsCount: StateFlow<Int> = currentUser.flatMapLatest { user ->
        if (user != null) {
            repository.getPublishedWritingsCountForAuthor(userId = user.id, email = user.email)
        } else {
            flowOf(0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val activeBanners = repository.activeBanners
    val allBanners = repository.allBanners
    val allAdminActions = repository.allAdminActions
    val activeFeaturedAuthors = repository.activeFeaturedAuthors
    val activeFeaturedLiterature = repository.activeFeaturedLiterature
    val allFeaturedAuthors = repository.allFeaturedAuthors
    val allFeaturedLiterature = repository.allFeaturedLiterature

    // Admin & Stats Flows
    val allUsers = repository.allUsers
    val allAdmins = repository.allAdmins
    val adminCount = repository.adminCount
    val totalUsersCount = repository.totalUsersCount
    val totalWritingsCount = repository.totalWritingsCount
    val pendingWritingsCount = repository.pendingWritingsCount
    val approvedWritingsCount = repository.approvedWritingsCount
    val rejectedWritingsCount = repository.rejectedWritingsCount
    val pendingPaymentsCount = repository.pendingPaymentsCount
    val verifiedPaymentsCount = repository.verifiedPaymentsCount
    val rejectedPaymentsCount = repository.rejectedPaymentsCount
    val allPayments = repository.allPayments

    // Ebooks Streams & Operations
    val allEbooks = repository.allEbooks
    val publishedEbooks = repository.publishedEbooks

    // Tutorials Streams & Operations
    val allTutorials = repository.allTutorials
    val publishedTutorials = repository.publishedTutorials

    // Announcements Streams & Operations (Scrolling Announcement Feature)
    val allAnnouncements = repository.allAnnouncements
    val activeAnnouncements = repository.activeAnnouncements

    // Promotional Banners Streams & Operations (Dynamic Promotional Banner Carousel)
    val allPromotionalBanners = repository.allPromotionalBanners
    val activePromotionalBanners = repository.activePromotionalBanners
    private val _deletingBannerIds = MutableStateFlow<Set<String>>(emptySet())
    val deletingBannerIds: StateFlow<Set<String>> = _deletingBannerIds.asStateFlow()

    // 📚 সর্বজনীন প্রশ্ন মেকার স্টুডিও (All-Users Question Maker Studio Manager)
    val questionMakerManager = repository.questionMakerManager

    // Dynamic + Static Merged Categories Streams ('settings/categories_config')
    val allCategoriesConfig: StateFlow<List<LiteratureCategoryItem>> = repository.allCategoriesConfig
    val activeCategoriesConfig: StateFlow<List<LiteratureCategoryItem>> = repository.activeCategoriesConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiteratureCategories.PREDEFINED_CATEGORY_ITEMS)

    // Notification Streams
    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadNotificationsCount: StateFlow<Int> = currentUser.flatMapLatest { user ->
        if (user != null) {
            repository.getUnreadNotificationsCount(user.id.trim(), user.email.trim().lowercase())
        } else {
            flowOf(0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val userNotifications: StateFlow<List<com.example.data.model.NotificationItem>> = currentUser.flatMapLatest { user ->
        if (user != null) {
            repository.getUserNotifications(user.id.trim(), user.email.trim().lowercase())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val user = currentUser.value
            if (user != null) {
                repository.markNotificationsAsRead(user.id.trim(), user.email.trim().lowercase())
            }
        }
    }

    fun saveEbook(ebook: Ebook, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.saveEbook(ebook)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun toggleEbookPublish(ebookId: String, publish: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.toggleEbookPublish(ebookId, publish)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteEbook(ebookId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteEbook(ebookId)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun getEbookById(ebookId: String): Ebook? {
        return repository.getEbookById(ebookId)
    }

    // Tutorial Operations
    fun saveTutorial(tutorial: Tutorial, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.saveTutorial(tutorial)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun toggleTutorialPublish(tutorialId: String, publish: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.toggleTutorialPublish(tutorialId, publish)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun updateTutorialDisplayOrder(tutorialId: String, order: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateTutorialDisplayOrder(tutorialId, order)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteTutorial(tutorialId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteTutorial(tutorialId)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun getTutorialById(tutorialId: String): Tutorial? {
        return repository.getTutorialById(tutorialId)
    }

    // Announcement Operations (Scrolling Announcement Feature)
    fun saveAnnouncement(announcement: Announcement, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = if (announcement.id.isBlank()) {
                repository.createAnnouncement(announcement)
            } else {
                repository.updateAnnouncement(announcement)
            }
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun toggleAnnouncementActive(announcementId: String, isActive: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.toggleAnnouncementActive(announcementId, isActive)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    // Promotional Banner Operations (Dynamic Promotional Banner Carousel Feature)
    fun savePromotionalBanner(banner: BannerModel, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = if (banner.id.isBlank()) {
                repository.createPromotionalBanner(banner)
            } else {
                repository.updatePromotionalBanner(banner)
            }
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun togglePromotionalBannerActive(bannerId: String, isActive: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.togglePromotionalBannerActive(bannerId, isActive)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun updatePromotionalBannerOrder(bannerId: String, order: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.updatePromotionalBannerOrder(bannerId, order)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deletePromotionalBanner(bannerId: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        val cleanId = bannerId.trim()
        if (cleanId.isEmpty()) {
            onResult(false, "ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।")
            return
        }
        if (_deletingBannerIds.value.contains(cleanId)) {
            return
        }
        _deletingBannerIds.value = _deletingBannerIds.value + cleanId
        viewModelScope.launch {
            try {
                val result = repository.deletePromotionalBanner(cleanId)
                if (result.isSuccess) {
                    onResult(true, "ব্যানার সফলভাবে মুছে ফেলা হয়েছে।")
                } else {
                    onResult(false, "ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(false, "ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।")
            } finally {
                _deletingBannerIds.value = _deletingBannerIds.value - cleanId
            }
        }
    }

    fun deleteAnnouncement(announcementId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteAnnouncement(announcementId)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun getAnnouncementById(announcementId: String): Announcement? {
        return repository.getAnnouncementById(announcementId)
    }

    // Search Query State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFontSize(sizeSp: Int) {
        repository.setFontSize(sizeSp)
    }

    fun setBengaliFont(font: com.example.ui.theme.BengaliFont) {
        repository.setBengaliFont(font)
    }

    fun loginWithEmail(email: String, pass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (email.isBlank() || pass.isBlank()) {
                _userMessage.emit("ইমেইল এবং পাসওয়ার্ড প্রদান করুন।")
                return@launch
            }
            val res = repository.loginWithEmail(email, pass)
            res.onSuccess {
                _userMessage.emit("স্বাগতম ${it.name}!")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "লগইন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun registerUser(name: String, email: String, password: String, phone: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (name.isBlank() || email.isBlank()) {
                _userMessage.emit("নাম এবং ইমেইল পূরণ বাধ্যতামূলক।")
                return@launch
            }
            if (password.trim().length < 6) {
                _userMessage.emit("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।")
                return@launch
            }
            val res = repository.registerUser(name, email, password, phone, bio)
            res.onSuccess {
                _userMessage.emit("নিবন্ধন সফল হয়েছে!")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "নিবন্ধন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        viewModelScope.launch {
            if (email.isBlank()) {
                _userMessage.emit("পাসওয়ার্ড রিসেট করতে প্রথমে আপনার ইমেইল ঠিকানা লিখুন।")
                return@launch
            }
            val res = repository.sendPasswordResetEmail(email)
            res.onSuccess {
                _userMessage.emit("আপনার ইমেইলে পাসওয়ার্ড রিসেট লিংক পাঠানো হয়েছে। ইনবক্স বা স্প্যাম ফোল্ডার চেক করুন।")
            }.onFailure {
                _userMessage.emit(it.message ?: "পাসওয়ার্ড রিসেট ইমেইল পাঠানো যায়নি।")
            }
        }
    }

    fun signInWithGoogle(activity: android.app.Activity?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (activity == null) {
                _userMessage.emit("Google লগইন শুরু করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
                return@launch
            }
            val res = repository.signInWithGoogle(activity)
            res.onSuccess {
                _userMessage.emit("স্বাগতম ${it.name}!")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "Google লগইন ব্যর্থ হয়েছে।")
            }
        }
    }

    // Profile Photo Upload State
    private val _isPhotoUploading = MutableStateFlow(false)
    val isPhotoUploading: StateFlow<Boolean> = _isPhotoUploading.asStateFlow()

    fun uploadAndSaveProfilePhoto(uri: android.net.Uri, onSuccess: (String) -> Unit = {}) {
        if (_isPhotoUploading.value) {
            return
        }
        val user = currentUser.value
        if (user == null || user.id.isBlank()) {
            viewModelScope.launch {
                _userMessage.emit("প্রথমে লগইন করুন।")
            }
            return
        }
        viewModelScope.launch {
            _isPhotoUploading.value = true
            try {
                val uploadRes = repository.uploadUserProfilePhoto(user.id, uri)
                uploadRes.onSuccess { base64Data ->
                    _userMessage.emit("প্রোফাইল ছবি সফলভাবে সংরক্ষণ করা হয়েছে! 📸")
                    onSuccess(base64Data)
                }.onFailure { err ->
                    _userMessage.emit(err.message ?: "প্রোফাইল ছবিটি সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
                }
            } finally {
                _isPhotoUploading.value = false
            }
        }
    }

    fun updateUserProfile(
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
        photoUrl: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _userMessage.emit("নাম প্রদান বাধ্যতামূলক।")
                return@launch
            }
            val res = repository.updateUserProfile(
                name, penName, phone, email, address, district, state, country, writerBio, aboutMe, photoUrl
            )
            res.onSuccess {
                _userMessage.emit("প্রোফাইল তথ্য সফলভাবে সেভ করা হয়েছে! 🎉")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "প্রোফাইল আপডেট ব্যর্থ হয়েছে।")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _userMessage.emit("লগআউট সফল হয়েছে।")
        }
    }

    // Google Play Policy Compliant Account Deletion
    fun deleteUserAccount(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val user = currentUser.value
        if (user == null) {
            onError("কোনো সক্রিয় ইউজার পাওয়া যায়নি।")
            return
        }
        viewModelScope.launch {
            val result = repository.deleteUserAccount(user)
            result.onSuccess {
                _userMessage.emit("আপনার অ্যাকাউন্ট সফলভাবে মুছে ফেলা হয়েছে।")
                onSuccess()
            }.onFailure {
                val errorMsg = it.message ?: "অ্যাকাউন্ট মোছা সম্ভব হয়নি।"
                _userMessage.emit(errorMsg)
                onError(errorMsg)
            }
        }
    }

    // Google Play Policy Compliant UGC Reporting
    fun reportContent(
        contentId: String,
        contentTitle: String,
        authorName: String,
        reason: String,
        onResult: (Boolean) -> Unit
    ) {
        val user = currentUser.value
        val userId = user?.id ?: "guest_reporter"
        val userName = user?.name ?: "বেনামী পাঠক"
        viewModelScope.launch {
            val res = repository.reportContent(
                contentId = contentId,
                contentTitle = contentTitle,
                authorName = authorName,
                reportedByUserId = userId,
                reportedByUserName = userName,
                reason = reason
            )
            _userMessage.emit("আপনার রিপোর্ট গৃহীত হয়েছে। কর্তৃপক্ষ এটি দ্রুত পর্যালোচনা করবে।")
            onResult(res.isSuccess)
        }
    }

    // Initial Admin Setup
    fun initialAdminSetup(name: String, email: String, phone: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (name.isBlank() || email.isBlank()) {
                _userMessage.emit("সকল প্রয়োজনীয় তথ্য প্রদান করুন।")
                return@launch
            }
            if (password.trim().length < 6) {
                _userMessage.emit("এডমিন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।")
                return@launch
            }
            val res = repository.initialAdminSetup(name, email, phone, password)
            res.onSuccess {
                _userMessage.emit("প্রথম এডমিন অ্যাকাউন্ট সফলভাবে তৈরি হয়েছে! এডমিন ড্যাশবোর্ডে স্বাগতম।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "এডমিন সেটআপ ব্যর্থ হয়েছে।")
            }
        }
    }

    // Add New Admin (SuperAdmin only, Max 4 Admins)
    fun addNewAdmin(name: String, email: String, phone: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val admin = currentUser.value
            val isDeveloper = admin?.email?.equals(LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true) == true
            val isSuperAdminRequester = admin != null && (
                admin.isSuperAdmin ||
                admin.role.trim().equals(User.ROLE_SUPER_ADMIN, ignoreCase = true) ||
                isDeveloper
            )
            if (!isSuperAdminRequester) {
                _userMessage.emit("নিরাপত্তা সতর্কতা: শুধুমাত্র সুপার এডমিন নতুন এডমিন যুক্ত করতে পারেন।")
                return@launch
            }
            val res = repository.addNewAdmin(name, email, phone, admin!!.id)
            res.onSuccess {
                _userMessage.emit("এই ব্যবহারকারীকে পুনরায় Admin হিসেবে যুক্ত করা হয়েছে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "এডমিন যোগ করা যায়নি।")
            }
        }
    }

    fun removeAdmin(adminIdToRemove: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            val isDeveloper = admin?.email?.equals(LiteratureRepository.DeveloperInfo.EMAIL, ignoreCase = true) == true
            if (admin == null || (!admin.isSuperAdmin && !isDeveloper)) {
                _userMessage.emit("শুধুমাত্র সুপার এডমিন অন্য এডমিন পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.removeAdmin(adminIdToRemove, admin.id)
            res.onSuccess {
                _userMessage.emit("এডমিন রোল অপসারণ করা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "অপসারণ সম্ভব হয়নি।")
            }
        }
    }

    // Submit Writing
    fun submitWriting(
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
        planId: String = "",
        planTitle: String = "",
        planPrice: Double = 0.0,
        planDurationMonths: Int = 0,
        planDurationDays: Int = 0,
        onSuccess: () -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (category.isBlank()) {
                _userMessage.emit("অনুগ্রহ করে বিভাগ নির্বাচন করুন।")
                onComplete?.invoke(false)
                return@launch
            }
            if (title.isBlank() || content.isBlank() || authorName.isBlank()) {
                _userMessage.emit("শিরোনাম, লেখকের নাম এবং লেখার বিষয়বস্তু প্রদান আবশ্যক।")
                onComplete?.invoke(false)
                return@launch
            }
            val authorUid = currentUser.value?.id ?: ""
            val res = repository.submitWriting(
                title = title,
                category = category,
                content = content,
                authorName = authorName,
                authorEmail = authorEmail,
                authorPhone = authorPhone,
                authorLocation = authorLocation,
                authorBio = authorBio,
                authorPhotoUrl = authorPhotoUrl,
                coverPhotoUrl = coverPhotoUrl,
                transactionId = transactionId,
                paymentScreenshotUrl = paymentScreenshotUrl,
                paymentAmount = paymentAmount,
                authorId = authorUid,
                planId = planId,
                planTitle = planTitle,
                planPrice = planPrice,
                planDurationMonths = planDurationMonths,
                planDurationDays = planDurationDays
            )
            res.onSuccess {
                _userMessage.emit("আপনার লেখা সফলভাবে জমা হয়েছে! এডমিন রিভিউর পর প্রকাশিত হবে।")
                onComplete?.invoke(true)
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "লেখা জমা দেওয়া সম্ভব হয়নি।")
                onComplete?.invoke(false)
            }
        }
    }

    // Admin Writing Review Actions
    fun approveWriting(writingId: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন লেখা অনুমোদন করতে পারেন।")
                return@launch
            }
            val res = repository.approveWriting(writingId, admin.id)
            res.onSuccess {
                _userMessage.emit("লেখাটি সফলভাবে অনুমোদিত ও প্রকাশিত হয়েছে! 🎉")
            }.onFailure {
                _userMessage.emit(it.message ?: "অনুমোদন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun unpublishWriting(writingId: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন লেখা অপ্রকাশিত করতে পারেন।")
                return@launch
            }
            val res = repository.unpublishWriting(writingId, admin.id)
            res.onSuccess {
                _userMessage.emit("লেখাটি সফলভাবে অপ্রকাশিত করা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "অপ্রকাশিত করা সম্ভব হয়নি।")
            }
        }
    }

    fun rejectWriting(writingId: String, reason: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন লেখা প্রত্যাখ্যান করতে পারেন।")
                return@launch
            }
            val res = repository.rejectWriting(writingId, reason, admin.id)
            res.onSuccess {
                _userMessage.emit("লেখাটি প্রত্যাখ্যান করা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "প্রত্যাখ্যান সম্ভব হয়নি।")
            }
        }
    }

    fun requestCorrection(writingId: String, notes: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন সংশোধনের নির্দেশ পাঠাতে পারেন।")
                return@launch
            }
            val res = repository.requestCorrection(writingId, notes, admin.id)
            res.onSuccess {
                _userMessage.emit("লেখকের নিকট সংশোধনের বার্তা পাঠানো হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "বার্তা পাঠানো যায়নি।")
            }
        }
    }

    fun deleteWriting(writingId: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র এডমিন লেখা মুছে ফেলতে পারেন।")
                return@launch
            }
            val res = repository.deleteWriting(writingId, admin.id)
            res.onSuccess {
                _userMessage.emit("লেখাটি মুছে ফেলা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "মুছে ফেলা সম্ভব হয়নি।")
            }
        }
    }

    fun toggleBookmark(writingId: String) {
        viewModelScope.launch {
            repository.toggleBookmark(writingId)
            _userMessage.emit("বুকমার্ক আপডেট করা হয়েছে।")
        }
    }

    fun getWritingById(id: String): kotlinx.coroutines.flow.Flow<Writing?> {
        return repository.getWritingById(id)
    }

    fun toggleOfflineSaved(writingId: String) {
        viewModelScope.launch {
            val res = repository.toggleOfflineSaved(writingId)
            res.onSuccess { isSaved ->
                if (isSaved) {
                    _userMessage.emit("লেখাটি সফলভাবে অফলাইনে সেভ হয়েছে।")
                } else {
                    _userMessage.emit("অফলাইন সেভ থেকে মুছে ফেলা হয়েছে।")
                }
            }.onFailure {
                _userMessage.emit("অফলাইন সেভ করতে সমস্যা হয়েছে।")
            }
        }
    }

    fun toggleOfflineSaved(writing: Writing, context: android.content.Context) {
        viewModelScope.launch {
            val res = repository.toggleOfflineSavedWithImage(writing, context)
            res.onSuccess { isSaved ->
                if (isSaved) {
                    _userMessage.emit("লেখাটি সফলভাবে অফলাইনে সেভ হয়েছে।")
                } else {
                    _userMessage.emit("অফলাইন সেভ থেকে মুছে ফেলা হয়েছে।")
                }
            }.onFailure {
                _userMessage.emit("অফলাইন সেভ করতে সমস্যা হয়েছে।")
            }
        }
    }

    // Payment Submission, Screenshot Upload & Verification (#2, #4, #5, #7, #8, #9, #10)
    fun uploadPaymentScreenshot(
        userId: String,
        imageUri: android.net.Uri,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.uploadPaymentScreenshot(userId, imageUri)
            res.onSuccess { url ->
                onSuccess(url)
            }.onFailure { e ->
                val err = e.message ?: "স্ক্রিনশট আপলোড ব্যর্থ হয়েছে।"
                _userMessage.emit(err)
                onError(err)
            }
        }
    }

    fun submitPayment(
        userId: String,
        userName: String,
        userEmail: String,
        userPhone: String,
        amount: Double,
        utrRef: String,
        note: String,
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
        orderReference: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (utrRef.isBlank()) {
                _userMessage.emit("ইউটিআর / ট্রানজেকশন নম্বর প্রদান বাধ্যতামূলক।")
                return@launch
            }
            val res = repository.submitPayment(
                userId = userId,
                userName = userName,
                userEmail = userEmail,
                userPhone = userPhone,
                amount = amount,
                utrRef = utrRef,
                note = note,
                paymentType = paymentType,
                senderName = senderName,
                senderMobileOrUpi = senderMobileOrUpi,
                isThirdPartyPayment = isThirdPartyPayment,
                paymentDate = paymentDate,
                paymentTime = paymentTime,
                screenshotUrl = screenshotUrl,
                writingId = writingId,
                existingPaymentId = existingPaymentId,
                planId = planId,
                planName = planName,
                planDurationMonths = planDurationMonths,
                planDurationDays = planDurationDays,
                paymentMethod = paymentMethod,
                orderReference = orderReference
            )
            res.onSuccess {
                _userMessage.emit("পেমেন্ট যাচাইয়ের জন্য সফলভাবে জমা হয়েছে — এডমিন ভেরিফিকেশনের পর সক্রিয় হবে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "পেমেন্ট জমা দেওয়া যায়নি।")
            }
        }
    }

    fun updatePhonePeQrConfig(
        config: PhonePeQrConfig,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত এডমিন PhonePe QR সেটিংস পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.updatePhonePeQrConfig(config, admin.id)
            res.onSuccess {
                _userMessage.emit("PhonePe QR পেমেন্ট সেটিংস সফলভাবে সংরক্ষিত হয়েছে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "PhonePe QR সেটিংস আপডেট ব্যর্থ হয়েছে।")
            }
        }
    }

    fun updateMembershipPlan(plan: MembershipPlan) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || (admin.role != User.ROLE_ADMIN && !admin.isSuperAdmin)) {
                _userMessage.emit("নিরাপত্তা ব্লক: শুধুমাত্র এডমিন সদস্যপদ প্ল্যান পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.updateMembershipPlan(plan)
            res.onSuccess {
                _userMessage.emit("সদস্যপদ প্ল্যান সফলভাবে আপডেট করা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "প্ল্যান আপডেট ব্যর্থ হয়েছে।")
            }
        }
    }

    fun updateMembershipPlansSystemEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || (admin.role != User.ROLE_ADMIN && !admin.isSuperAdmin)) {
                _userMessage.emit("নিরাপত্তা ব্লক: শুধুমাত্র এডমিন সিস্টেম সেটিংস পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.updateMembershipPlansSystemEnabled(enabled)
            res.onSuccess {
                val statusMsg = if (enabled) "সদস্যপদ প্ল্যান সিস্টেম সক্রিয় করা হয়েছে।" else "সদস্যপদ প্ল্যান সিস্টেম নিষ্ক্রিয় করা হয়েছে।"
                _userMessage.emit(statusMsg)
            }.onFailure {
                _userMessage.emit(it.message ?: "সিস্টেম স্ট্যাটাস আপডেট ব্যর্থ হয়েছে।")
            }
        }
    }

    fun createMembershipPlan(plan: MembershipPlan) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || (admin.role != User.ROLE_ADMIN && !admin.isSuperAdmin)) {
                _userMessage.emit("নিরাপত্তা ব্লক: শুধুমাত্র এডমিন সদস্যপদ প্ল্যান তৈরি করতে পারেন।")
                return@launch
            }
            val res = repository.createMembershipPlan(plan)
            res.onSuccess {
                _userMessage.emit("নতুন সদস্যপদ প্ল্যান সফলভাবে যুক্ত করা হয়েছে।")
            }.onFailure {
                _userMessage.emit(it.message ?: "প্ল্যান তৈরি ব্যর্থ হয়েছে।")
            }
        }
    }

    fun clearFreeTrialError() {
        _freeTrialErrorMessage.value = null
    }

    /**
     * Real-time reload of FirebaseAuth user (`user.reload().await()`), never trusting cached `isEmailVerified`.
     * Also syncs latest Firestore membership/profile data so users never need to logout & login again.
     */
    fun refreshVerificationStatus(showFeedback: Boolean = false) {
        if (_isRefreshingVerification.value) return
        viewModelScope.launch {
            _isRefreshingVerification.value = true
            try {
                val verified = repository.refreshVerificationStatus()
                if (verified) {
                    _freeTrialErrorMessage.value = null
                    repository.refreshCurrentUserFromFirestore()
                    if (showFeedback) {
                        _userMessage.emit("অভিনন্দন! আপনার ইমেইল ভেরিফিকেশন সফলভাবে নিশ্চিত হয়েছে। ✅")
                    }
                } else if (showFeedback) {
                    _userMessage.emit("ইমেইল এখনো ভেরিফাই হয়নি। অনুগ্রহ করে আপনার জিমেইল ইনবক্স (বা স্প্যাম ফোল্ডার) থেকে ভেরিফিকেশন লিংকে ক্লিক করে আবার রিফ্রেশ করুন।")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (showFeedback) {
                    _userMessage.emit("ভেরিফিকেশন স্ট্যাটাস রিফ্রেশ করতে সমস্যা হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।")
                }
            } finally {
                _isRefreshingVerification.value = false
            }
        }
    }

    /**
     * Sends verification email via `user.sendEmailVerification().await()` with a 60-second cooldown timer.
     */
    fun resendVerificationEmail() {
        if (_isResendingVerification.value) return
        val remaining = _resendVerificationCooldownSeconds.value
        if (remaining > 0) {
            viewModelScope.launch {
                _userMessage.emit("অনুগ্রহ করে $remaining সেকেন্ড পর আবার ভেরিফিকেশন ইমেইল পাঠান।")
            }
            return
        }
        viewModelScope.launch {
            _isResendingVerification.value = true
            try {
                val res = repository.resendVerificationEmail()
                res.onSuccess {
                    startResendVerificationCooldown(60)
                    _userMessage.emit("ভেরিফিকেশন ইমেইল পাঠানো হয়েছে! আপনার জিমেইল ইনবক্স বা স্প্যাম ফোল্ডার চেক করুন। 📧")
                }.onFailure { err ->
                    _userMessage.emit(err.message ?: "ভেরিফিকেশন ইমেইল পাঠানো যায়নি। একটু পর আবার চেষ্টা করুন।")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _userMessage.emit("ভেরিফিকেশন ইমেইল পাঠানো যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।")
            } finally {
                _isResendingVerification.value = false
            }
        }
    }

    private fun startResendVerificationCooldown(seconds: Int) {
        resendCooldownJob?.cancel()
        resendCooldownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                _resendVerificationCooldownSeconds.value = remaining
                delay(1000L)
                remaining -= 1
            }
            _resendVerificationCooldownSeconds.value = 0
        }
    }

    /**
     * Refreshes both real-time email verification status and Firestore user/membership document.
     * Called automatically on ON_RESUME in Membership, Payment, and Profile screens.
     */
    fun refreshMembershipAndProfile() {
        viewModelScope.launch {
            try {
                repository.refreshVerificationStatus()
                repository.refreshCurrentUserFromFirestore()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep existing state on transient offline resume
            }
        }
    }

    fun activateFreePlan(
        plan: MembershipPlan,
        onSuccess: () -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (_isActivatingFreeTrial.value) return
        viewModelScope.launch {
            _isActivatingFreeTrial.value = true
            _freeTrialErrorMessage.value = null
            try {
                val user = currentUser.value
                if (user == null) {
                    val msg = "প্ল্যান সক্রিয় করতে অনুগ্রহ করে প্রথমে লগইন করুন।"
                    _freeTrialErrorMessage.value = msg
                    _userMessage.emit(msg)
                    return@launch
                }
                val res = withTimeout(15_000L) {
                    repository.activateFreePlan(plan, user.id)
                }
                res.onSuccess {
                    _freeTrialErrorMessage.value = null
                    // Sync fresh membership document from Firestore so Membership & Profile screens stay aligned
                    repository.refreshCurrentUserFromFirestore()
                    _userMessage.emit("অভিনন্দন! আপনার ${plan.name} (৩০ দিন) সফলভাবে সক্রিয় হয়েছে। 🎉")
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.message ?: "ফ্রি ট্রায়াল সক্রিয় করা সম্ভব হয়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    _freeTrialErrorMessage.value = msg
                    _userMessage.emit(msg)
                }
            } catch (e: TimeoutCancellationException) {
                val msg = "ফ্রি ট্রায়াল সক্রিয় করতে সময় বেশি লাগছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                _freeTrialErrorMessage.value = msg
                _userMessage.emit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: "ফ্রি ট্রায়াল সক্রিয় করা সম্ভব হয়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                _freeTrialErrorMessage.value = msg
                _userMessage.emit(msg)
            } finally {
                _isActivatingFreeTrial.value = false
                onFinished()
            }
        }
    }

    fun updatePaymentStatus(payment: Payment, status: String, adminMessage: String = "") {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন পেমেন্ট ভেরিফাই বা পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.updatePaymentStatus(payment, status, admin.id, adminMessage)
            res.onSuccess {
                val msg = when (status) {
                    Payment.STATUS_VERIFIED -> "পেমেন্ট সফলভাবে ভেরিফাই ও সক্রিয় করা হয়েছে! ✅"
                    Payment.STATUS_REJECTED -> "পেমেন্ট বাতিল করা হয়েছে এবং ব্যবহারকারীকে জানানো হয়েছে। ❌"
                    Payment.STATUS_MORE_INFO -> "অতিরিক্ত তথ্যের অনুরোধ ব্যবহারকারীর কাছে পাঠানো হয়েছে। ⚠️"
                    else -> "পেমেন্ট স্ট্যাটাস '${status}' হিসেবে সেভ করা হয়েছে।"
                }
                _userMessage.emit(msg)
            }.onFailure {
                _userMessage.emit(it.message ?: "পেমেন্ট ভেরিফিকেশন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun approvePayment(payment: Payment) {
        updatePaymentStatus(payment, Payment.STATUS_VERIFIED)
    }

    fun rejectPayment(payment: Payment, reason: String) {
        if (reason.isBlank()) {
            viewModelScope.launch {
                _userMessage.emit("পেমেন্ট বাতিলের কারণ উল্লেখ করা আবশ্যক।")
            }
            return
        }
        updatePaymentStatus(payment, Payment.STATUS_REJECTED, reason)
    }

    fun requestMoreInfoPayment(payment: Payment, adminMessage: String) {
        if (adminMessage.isBlank()) {
            viewModelScope.launch {
                _userMessage.emit("কী তথ্য প্রয়োজন তা এডমিন মেসেজে লিখুন।")
            }
            return
        }
        updatePaymentStatus(payment, Payment.STATUS_MORE_INFO, adminMessage)
    }

    fun verifyPaymentAndApprove(writingId: String) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন পেমেন্ট ভেরিফাই ও অনুমোদন করতে পারেন।")
                return@launch
            }
            val res = repository.verifyPaymentAndApproveWriting(writingId, admin.id)
            res.onSuccess {
                _userMessage.emit("পেমেন্ট ভেরিফাইড এবং সাহিত্য সফলভাবে অনুমোদিত ও প্রকাশিত হয়েছে! লেখক সদস্যপদ সক্রিয়। ✅")
            }.onFailure {
                _userMessage.emit(it.message ?: "অনুমোদন ব্যর্থ হয়েছে।")
            }
        }
    }

    // Notice / Announcement Operations
    fun createNotice(
        title: String,
        message: String,
        imageUrl: String = "",
        expiresAt: Long = 0L,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (title.isBlank() || message.isBlank()) {
                _userMessage.emit("বিজ্ঞপ্তির শিরোনাম এবং মেসেজ প্রদান করুন।")
                return@launch
            }
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("নিরাপত্তা সতর্কতা: শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি প্রকাশ করতে পারেন।")
                return@launch
            }
            val res = repository.createNotice(title, message, imageUrl, expiresAt, admin.id)
            res.onSuccess {
                _userMessage.emit("বিজ্ঞপ্তি সফলভাবে প্রকাশিত হয়েছে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "বিজ্ঞপ্তি প্রকাশ ব্যর্থ হয়েছে।")
            }
        }
    }

    fun updateNotice(notice: AppBanner, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি পরিবর্তন করতে পারেন।")
                return@launch
            }
            val res = repository.updateNotice(notice, admin.id)
            res.onSuccess {
                _userMessage.emit("বিজ্ঞপ্তি আপডেট করা হয়েছে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "বিজ্ঞপ্তি আপডেট সম্ভব হয়নি।")
            }
        }
    }

    fun deleteNotice(noticeId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val admin = currentUser.value
            if (admin == null || !admin.isAdminUser()) {
                _userMessage.emit("শুধুমাত্র অনুমোদিত এডমিন বিজ্ঞপ্তি মুছে ফেলতে পারেন।")
                return@launch
            }
            val res = repository.deleteNotice(noticeId, admin.id)
            res.onSuccess {
                _userMessage.emit("বিজ্ঞপ্তিটি স্থায়ীভাবে মুছে ফেলা হয়েছে।")
                onSuccess()
            }.onFailure {
                _userMessage.emit(it.message ?: "বিজ্ঞপ্তি মুছে ফেলা যায়নি।")
            }
        }
    }

    // ==========================================
    // Realtime Like System
    // ==========================================
    val userLikedWritingIds: StateFlow<Set<String>> = repository.userLikedWritingIds

    fun isWritingLiked(writingId: String): Boolean = repository.isWritingLiked(writingId)

    fun toggleLikeWriting(writingId: String) {
        val user = currentUser.value
        if (user == null) {
            viewModelScope.launch {
                _userMessage.emit("লাইক দিতে প্রথমে সাইন ইন করুন।")
            }
            return
        }
        viewModelScope.launch {
            val res = repository.toggleLikeWriting(writingId, user.id)
            res.onFailure { err ->
                _userMessage.emit(err.message ?: "লাইক ব্যর্থ হয়েছে।")
            }
        }
    }

    // ==========================================
    // Realtime Comment System
    // ==========================================
    fun getCommentsForWriting(writingId: String): Flow<List<WritingComment>> {
        return repository.getCommentsForWriting(writingId)
    }

    fun addComment(writingId: String, commentText: String, onSuccess: () -> Unit = {}) {
        val user = currentUser.value
        if (user == null) {
            viewModelScope.launch {
                _userMessage.emit("মন্তব্য করতে প্রথমে সাইন ইন করুন।")
            }
            return
        }
        if (commentText.isBlank()) {
            viewModelScope.launch {
                _userMessage.emit("মন্তব্য লিখুন।")
            }
            return
        }
        viewModelScope.launch {
            val res = repository.addComment(
                writingId = writingId,
                userId = user.id,
                userName = user.name,
                userPhotoUrl = user.photoUrl,
                commentText = commentText
            )
            res.onSuccess {
                _userMessage.emit("আপনার মন্তব্য প্রকাশিত হয়েছে! 💬")
                onSuccess()
            }.onFailure { err ->
                _userMessage.emit(err.message ?: "মন্তব্য পাঠানো যায়নি।")
            }
        }
    }

    fun deleteComment(writingId: String, commentId: String, onSuccess: () -> Unit = {}) {
        val user = currentUser.value
        if (user == null) {
            viewModelScope.launch {
                _userMessage.emit("অনুগ্রহ করে সাইন ইন করুন।")
            }
            return
        }
        val isAdmin = user.isAdminUser()
        viewModelScope.launch {
            val res = repository.deleteComment(
                writingId = writingId,
                commentId = commentId,
                userId = user.id,
                isAdmin = isAdmin
            )
            res.onSuccess {
                _userMessage.emit("মন্তব্যটি সফলভাবে মুছে ফেলা হয়েছে।")
                onSuccess()
            }.onFailure { err ->
                _userMessage.emit(err.message ?: "মন্তব্য মুছে ফেলা সম্ভব হয়নি।")
            }
        }
    }

    fun incrementWritingViews(writingId: String) {
        viewModelScope.launch {
            repository.incrementWritingViews(writingId)
        }
    }

    // ==========================================
    // 🪁 ইচ্ছেঘুড়ির জাদুর বাক্স (Magic Box Free-Plan Streams & Actions)
    // ==========================================
    val allMagicBoxGifts: StateFlow<List<MagicBoxGift>> = repository.magicBoxManager.allGifts
    val todayMagicBoxGift: StateFlow<MagicBoxGift?> = repository.magicBoxManager.todayGift
    val allMagicBoxChallenges: StateFlow<List<MagicBoxChallenge>> = repository.magicBoxManager.allChallenges
    val activeMagicBoxChallenges: StateFlow<List<MagicBoxChallenge>> = repository.magicBoxManager.activeChallenges
    val magicBoxFavorites: StateFlow<List<MagicBoxFavorite>> = repository.magicBoxManager.favorites
    val magicBoxReadingHistory: StateFlow<List<MagicBoxReadingHistory>> = repository.magicBoxManager.readingHistory
    val isMagicBoxLoading: StateFlow<Boolean> = repository.magicBoxManager.isLoading
    val isMagicBoxOffline: StateFlow<Boolean> = repository.magicBoxManager.isOffline
    val magicBoxError: StateFlow<String?> = repository.magicBoxManager.errorMessage
    val isMagicBoxOpenedToday: StateFlow<Boolean> = repository.magicBoxManager.isOpenedToday

    // Pre-filled prompt state for "এবার তুমিও লেখো" action into SubmitWritingScreen
    private val _pendingMagicBoxPromptTitle = MutableStateFlow("")
    val pendingMagicBoxPromptTitle: StateFlow<String> = _pendingMagicBoxPromptTitle.asStateFlow()

    private val _pendingMagicBoxPromptCategory = MutableStateFlow("")
    val pendingMagicBoxPromptCategory: StateFlow<String> = _pendingMagicBoxPromptCategory.asStateFlow()

    private val _pendingMagicBoxPromptStarter = MutableStateFlow("")
    val pendingMagicBoxPromptStarter: StateFlow<String> = _pendingMagicBoxPromptStarter.asStateFlow()

    fun setMagicBoxWritingPrompt(title: String, category: String, starter: String) {
        _pendingMagicBoxPromptTitle.value = title
        _pendingMagicBoxPromptCategory.value = category
        _pendingMagicBoxPromptStarter.value = starter
    }

    fun consumeMagicBoxWritingPrompt() {
        _pendingMagicBoxPromptTitle.value = ""
        _pendingMagicBoxPromptCategory.value = ""
        _pendingMagicBoxPromptStarter.value = ""
    }

    fun refreshMagicBoxIfNeeded() {
        viewModelScope.launch {
            repository.magicBoxManager.refreshIfNeeded(currentUser.value, force = false)
        }
    }

    fun refreshMagicBoxContent(force: Boolean = true) {
        viewModelScope.launch {
            repository.magicBoxManager.refreshIfNeeded(currentUser.value, force = force)
        }
    }

    fun openTodayMagicBox() {
        repository.magicBoxManager.openTodayBox(currentUser.value)
    }

    fun toggleMagicBoxFavorite(gift: MagicBoxGift): Boolean {
        return repository.magicBoxManager.toggleFavorite(gift, currentUser.value)
    }

    fun removeMagicBoxFavorite(giftId: String) {
        repository.magicBoxManager.removeFavorite(giftId, currentUser.value)
    }

    fun clearMagicBoxError() {
        repository.magicBoxManager.clearError()
    }

    // Admin Magic Box Operations
    fun saveMagicBoxGift(gift: MagicBoxGift, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.magicBoxManager.saveGift(gift, currentUser.value)
            if (res.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun updateMagicBoxGiftStatus(
        giftId: String,
        newStatus: String,
        isArchived: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.magicBoxManager.updateGiftStatus(giftId, newStatus, isArchived, currentUser.value)
            if (res.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteMagicBoxGift(giftId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.magicBoxManager.deleteGift(giftId, currentUser.value)
            if (res.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveMagicBoxChallenge(challenge: MagicBoxChallenge, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.magicBoxManager.saveChallenge(challenge, currentUser.value)
            if (res.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteMagicBoxChallenge(challengeId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.magicBoxManager.deleteChallenge(challengeId, currentUser.value)
            if (res.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    // ==========================================
    // 🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও (Share Studio Streams & Actions)
    // ==========================================
    val shareStudioLinkConfig: StateFlow<ShareStudioLinkConfig> = repository.shareStudioManager.linkConfig

    private val _pendingShareStudioWriting = MutableStateFlow<Writing?>(null)
    val pendingShareStudioWriting: StateFlow<Writing?> = _pendingShareStudioWriting.asStateFlow()

    fun openWritingInShareStudio(writing: Writing) {
        // Store a detached copy so editing in Share Studio never mutates the original Writing
        _pendingShareStudioWriting.value = writing.copy()
    }

    fun consumeShareStudioWriting() {
        _pendingShareStudioWriting.value = null
    }

    fun refreshShareStudioLinkConfig(force: Boolean = false) {
        viewModelScope.launch {
            repository.shareStudioManager.refreshLinkConfigIfNeeded(force = force)
        }
    }

    fun renderShareStudioPoster(
        context: android.content.Context?,
        designState: PosterDesignState
    ): PosterRenderResult {
        return repository.shareStudioManager.renderPosterBitmap(context, designState)
    }

    fun saveShareStudioPoster(
        context: android.content.Context,
        bitmap: android.graphics.Bitmap,
        title: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.shareStudioManager.savePosterToGallery(context, bitmap, title)
            res.onSuccess {
                val msg = "পোস্টার ছবিটি সফলভাবে গ্যালারিতে (Pictures/SahityerIccheghuri) সংরক্ষিত হয়েছে! 📸"
                _userMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val errMsg = "ছবি সংরক্ষণ ব্যর্থ হয়েছে: ${err.localizedMessage ?: "অজানা ত্রুটি"}"
                _userMessage.emit(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun shareShareStudioPoster(
        context: android.content.Context,
        bitmap: android.graphics.Bitmap,
        authorName: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.shareStudioManager.sharePosterViaAndroidSheet(context, bitmap, authorName)
            res.onSuccess {
                // Note: Launching Android Chooser does not confirm target app completed sharing
                val msg = "শেয়ার অপশন খোলা হয়েছে। কোনো অ্যাপে ক্যাপশন যুক্ত না হলে 'ক্যাপশন ও প্লে স্টোর লিঙ্ক আলাদা কপি করুন' বাটনটি ব্যবহার করুন।"
                onResult(true, msg)
            }.onFailure { err ->
                val errMsg = "শেয়ার অপশন খোলা যায়নি: ${err.localizedMessage ?: "অজানা ত্রুটি"}"
                _userMessage.emit(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun updateShareStudioLinkConfigByAdmin(
        testingLink: String,
        publicPlayStoreLink: String,
        useTestingLink: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.shareStudioManager.updateLinkConfigByAdmin(
                adminUser = currentUser.value,
                testingLink = testingLink,
                publicPlayStoreLink = publicPlayStoreLink,
                useTestingLink = useTestingLink
            )
            res.onSuccess {
                _userMessage.emit("অ্যাপ শেয়ার লিঙ্ক সফলভাবে আপডেট করা হয়েছে! 🔗")
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "লিঙ্ক আপডেট ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    // ==========================================
    // ❤️ হৃদয়ের জগৎ + 🪁 সাফল্যের জগৎ (Heart & Success World)
    // ==========================================
    val selectedMood = repository.heartAndSuccessManager.selectedMood
    val privateMoodNotes = repository.heartAndSuccessManager.privateMoodNotes
    val privateDiaryEntries = repository.heartAndSuccessManager.privateDiaryEntries
    val futureLetters = repository.heartAndSuccessManager.futureLetters
    val literaryTreeProgress = repository.heartAndSuccessManager.treeProgress
    val claimedMissionKeys = repository.heartAndSuccessManager.claimedMissionKeys
    val completedActionKeys = repository.heartAndSuccessManager.completedActionKeys
    val literaryCompetitions = repository.heartAndSuccessManager.competitions
    val competitionSubmissions = repository.heartAndSuccessManager.competitionSubmissions
    val userVotedIds = repository.heartAndSuccessManager.userVotedIds
    val selectedWorldVisualTheme = repository.heartAndSuccessManager.selectedVisualTheme

    fun syncHeartAndSuccessForCurrentUser() {
        repository.heartAndSuccessManager.syncForUser(currentUser.value)
    }

    fun selectHeartWorldMood(mood: com.example.data.model.MoodType) {
        repository.heartAndSuccessManager.selectMood(mood, currentUser.value)
    }

    fun savePrivateMoodNote(
        mood: com.example.data.model.MoodType,
        noteText: String,
        inspiredByTitle: String = "",
        onResult: (Boolean, String) -> Unit
    ) {
        val res = repository.heartAndSuccessManager.savePrivateMoodNote(
            user = currentUser.value,
            mood = mood,
            noteText = noteText,
            inspiredByTitle = inspiredByTitle
        )
        res.onSuccess {
            val msg = "আপনার অনুভূতির নোট সম্পূর্ণ ব্যক্তিগতভাবে সংরক্ষিত হয়েছে। 💌"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "নোট সংরক্ষণ করা যায়নি।"
            onResult(false, msg)
        }
    }

    fun deletePrivateMoodNote(noteId: String) {
        repository.heartAndSuccessManager.deletePrivateMoodNote(currentUser.value, noteId)
    }

    fun savePrivateDiaryEntry(
        entryId: String? = null,
        title: String,
        content: String,
        category: String,
        moodId: String,
        isPinned: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        val res = repository.heartAndSuccessManager.savePrivateDiaryEntry(
            user = currentUser.value,
            entryId = entryId,
            title = title,
            content = content,
            category = category,
            moodId = moodId,
            isPinned = isPinned
        )
        res.onSuccess {
            val msg = "আপনার ব্যক্তিগত সাহিত্য ডায়েরিতে লেখাটি নিরাপদে সংরক্ষিত হয়েছে। 🔒"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "ডায়েরি সংরক্ষণ ব্যর্থ হয়েছে।"
            onResult(false, msg)
        }
    }

    fun deletePrivateDiaryEntry(entryId: String) {
        repository.heartAndSuccessManager.deletePrivateDiaryEntry(currentUser.value, entryId)
    }

    fun saveFutureSelfLetter(
        title: String,
        body: String,
        moodId: String,
        unlockDateStr: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val res = repository.heartAndSuccessManager.saveFutureLetter(
            user = currentUser.value,
            title = title,
            body = body,
            moodId = moodId,
            unlockDateStr = unlockDateStr
        )
        res.onSuccess { letter ->
            val msg = "ভবিষ্যতের চিঠি সময়-বাক্সে সংরক্ষিত হয়েছে! ${letter.unlockDateStr} তারিখে বা তার পরে অ্যাপের ভেতরে এটি খোলা যাবে। ⏳"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "চিঠি সংরক্ষণ করা যায়নি।"
            onResult(false, msg)
        }
    }

    fun readUnlockedFutureLetter(
        letterId: String,
        onResult: (com.example.data.model.FutureSelfLetter?, String?) -> Unit
    ) {
        val res = repository.heartAndSuccessManager.readFutureLetterIfUnlocked(currentUser.value, letterId)
        res.onSuccess { letter ->
            onResult(letter, null)
        }.onFailure { err ->
            onResult(null, err.localizedMessage ?: "চিঠিটি এখনো তালাবদ্ধ।")
        }
    }

    fun deleteFutureSelfLetter(letterId: String) {
        repository.heartAndSuccessManager.deleteFutureLetter(currentUser.value, letterId)
    }

    fun recordLiteraryMissionAction(
        actionType: com.example.data.model.MissionActionType,
        uniqueTargetId: String
    ) {
        repository.heartAndSuccessManager.recordActionProgress(
            user = currentUser.value,
            actionType = actionType,
            uniqueTargetId = uniqueTargetId
        )
    }

    fun claimMissionReward(
        mission: com.example.data.model.LiteraryMission,
        onResult: (Boolean, String) -> Unit
    ) {
        val res = repository.heartAndSuccessManager.claimMissionReward(currentUser.value, mission)
        res.onSuccess { newTotal ->
            val msg = "অভিনন্দন! ‘${mission.title}’ সম্পন্ন করে +${mission.rewardPoints} সাহিত্যবৃক্ষ পয়েন্ট পেয়েছেন (মোট: $newTotal)। 🌳"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "মিশন পুরস্কার গ্রহণ করা যায়নি।"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(false, msg)
        }
    }

    fun refreshCompetitionsIfNeeded(force: Boolean = false) {
        viewModelScope.launch {
            repository.heartAndSuccessManager.refreshCompetitionsIfNeeded(force = force)
        }
    }

    fun submitToLiteraryCompetition(
        competition: com.example.data.model.LiteraryCompetition,
        title: String,
        category: String,
        content: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.heartAndSuccessManager.submitToCompetition(
                user = currentUser.value,
                competition = competition,
                title = title,
                category = category,
                content = content
            )
            res.onSuccess { sub ->
                val statusMsg = if (sub.status == com.example.data.model.CompetitionSubmission.STATUS_APPROVED) {
                    "আপনার লেখাটি প্রতিযোগিতায় সরাসরি প্রকাশিত হয়েছে! 🏆"
                } else {
                    "আপনার লেখাটি প্রতিযোগিতায় জমা হয়েছে এবং অ্যাডমিন অনুমোদনের অপেক্ষায় রয়েছে। ✨"
                }
                _userMessage.emit(statusMsg)
                onResult(true, statusMsg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "প্রতিযোগিতায় লেখা জমা দেওয়া যায়নি।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun voteForCompetitionSubmission(
        submissionId: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.heartAndSuccessManager.voteForSubmission(currentUser.value, submissionId)
            res.onSuccess {
                val msg = "আপনার মূল্যবান ভোট সফলভাবে গৃহীত হয়েছে! 🗳️"
                _userMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ভোট দেওয়া যায়নি।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun saveCompetitionByAdmin(
        competition: com.example.data.model.LiteraryCompetition,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.heartAndSuccessManager.saveCompetitionByAdmin(currentUser.value, competition)
            res.onSuccess {
                _userMessage.emit("সাহিত্য প্রতিযোগিতা সফলভাবে সংরক্ষিত হয়েছে! 🏆")
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun updateCompetitionSubmissionStatusByAdmin(
        submissionId: String,
        newStatus: String,
        rankTitle: String = "",
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.heartAndSuccessManager.updateSubmissionStatusByAdmin(
                adminUser = currentUser.value,
                submissionId = submissionId,
                newStatus = newStatus,
                rankTitle = rankTitle
            )
            res.onSuccess {
                _userMessage.emit("প্রতিযোগিতার লেখার স্ট্যাটাস আপডেট করা হয়েছে! ✅")
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "স্ট্যাটাস আপডেট ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun selectWorldVisualTheme(
        theme: com.example.data.model.WorldVisualTheme,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val res = repository.heartAndSuccessManager.selectVisualTheme(currentUser.value, theme)
        res.onSuccess {
            val msg = "‘${theme.titleBn}’ থিম সক্রিয় করা হয়েছে! 🎨"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "থিম পরিবর্তন করা যায়নি।"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(false, msg)
        }
    }

    // =========================================================================
    // 📚 Smart PDF Book Builder & Admin Watermark System (100% Local & Offline)
    // =========================================================================
    val pdfWatermarkSettings: StateFlow<com.example.data.model.PdfWatermarkSettings> =
        repository.pdfBookWatermarkManager.watermarkSettings

    private val _preselectedEbookForPdfBuilder = MutableStateFlow<Ebook?>(null)
    val preselectedEbookForPdfBuilder: StateFlow<Ebook?> = _preselectedEbookForPdfBuilder.asStateFlow()

    fun openEbookInPdfBuilder(ebook: Ebook?) {
        _preselectedEbookForPdfBuilder.value = ebook
    }

    fun evaluatePdfBookAccess(nowMillis: Long = System.currentTimeMillis()): com.example.data.model.PdfUserAccessDecision {
        return com.example.data.model.PdfAccessPolicy.evaluateUserAccess(
            user = currentUser.value,
            watermarkSettings = pdfWatermarkSettings.value,
            nowMillis = nowMillis
        )
    }

    fun savePdfWatermarkSettingsByAdmin(
        settings: com.example.data.model.PdfWatermarkSettings,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val res = repository.pdfBookWatermarkManager.saveWatermarkSettingsByAdmin(
            adminUser = currentUser.value,
            newSettings = settings
        )
        res.onSuccess {
            val msg = "PDF ওয়াটারমার্ক সেটিংস সফলভাবে এই ডিভাইসে সংরক্ষিত হয়েছে! 💧"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, null)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "ওয়াটারমার্ক সেটিংস সংরক্ষণ ব্যর্থ হয়েছে।"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(false, msg)
        }
    }

    fun resetPdfWatermarkSettingsByAdmin(
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val res = repository.pdfBookWatermarkManager.resetWatermarkSettingsByAdmin(
            adminUser = currentUser.value
        )
        res.onSuccess {
            val msg = "PDF ওয়াটারমার্ক সেটিংস ডিফল্ট অবস্থায় রিসেট করা হয়েছে।"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(true, null)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "ওয়াটারমার্ক সেটিংস রিসেট ব্যর্থ হয়েছে।"
            viewModelScope.launch { _userMessage.emit(msg) }
            onResult(false, msg)
        }
    }

    fun buildSmartPdfBook(
        request: com.example.data.model.PdfBookBuildRequest,
        onResult: (Result<com.example.data.model.PdfBookBuildResult>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.pdfBookWatermarkManager.buildPdfBook(
                user = currentUser.value,
                request = request
            )
            res.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "PDF বই তৈরি করা যায়নি।")
            }
            onResult(res)
        }
    }

    fun savePdfBookToDevice(
        pdfFile: java.io.File,
        bookTitle: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.pdfBookWatermarkManager.savePdfToDownloads(pdfFile, bookTitle)
            res.onSuccess { savedPath ->
                val msg = "PDF বইটি ডিভাইসে সংরক্ষিত হয়েছে: $savedPath"
                _userMessage.emit(msg)
                onResult(true, savedPath)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ডিভাইসে PDF সংরক্ষণ করা যায়নি।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun createSharePdfBookIntent(
        pdfFile: java.io.File,
        bookTitle: String,
        authorName: String
    ): Result<android.content.Intent> {
        return repository.pdfBookWatermarkManager.createSharePdfIntent(pdfFile, bookTitle, authorName)
    }

    // =========================================================================
    // 🗂️ URL-Based Category Management & Writing Poster URL Operations
    // =========================================================================

    fun verifyRemoteImageUrl(
        rawUrl: String,
        onResult: (ImageUrlValidator.ValidationResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = ImageUrlValidator.verifyRemoteImageUrl(rawUrl)
            onResult(res)
        }
    }

    fun saveCategoryItemByAdmin(
        item: LiteratureCategoryItem,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.id ?: ""
        viewModelScope.launch {
            val res = repository.saveCategoryItem(item, adminId)
            res.onSuccess {
                val msg = "ক্যাটাগরি '${item.name}' সফলভাবে সংরক্ষিত হয়েছে! ✅"
                _userMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ক্যাটাগরি সংরক্ষণ ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun deleteOrResetCategoryItemByAdmin(
        categoryIdOrName: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.id ?: ""
        viewModelScope.launch {
            val res = repository.deleteOrResetCategoryItem(categoryIdOrName, adminId)
            res.onSuccess {
                val msg = "ক্যাটাগরি কনফিগারেশন আপডেট করা হয়েছে।"
                _userMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ক্যাটাগরি অপসারণ বা রিসেট ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun updateWritingBannerUrlByAdmin(
        writingId: String,
        newBannerUrl: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.id ?: ""
        viewModelScope.launch {
            val res = repository.updateWritingBannerUrl(writingId, newBannerUrl, adminId)
            res.onSuccess {
                val msg = if (newBannerUrl.isBlank()) "পোস্টার ইমেজ URL মুছে ফেলা হয়েছে।" else "লেখার ৯:১৬ পোস্টার URL সফলভাবে আপডেট করা হয়েছে! 🖼️"
                _userMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "পোস্টার URL আপডেট ব্যর্থ হয়েছে।"
                _userMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    // =========================================================================
    // 🧾 INVOICE MAKER & FINANCIAL MANAGEMENT SYSTEM (OFFLINE-FIRST + SPARK SYNC)
    // =========================================================================

    @OptIn(ExperimentalCoroutinesApi::class)
    val myInvoices: StateFlow<List<com.example.data.model.InvoiceEntity>> =
        invoiceRepository.myInvoicesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAllInvoices: StateFlow<List<com.example.data.model.InvoiceEntity>> =
        invoiceRepository.adminAllInvoicesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val myInvoiceSummary: StateFlow<com.example.data.model.InvoiceDashboardSummary> =
        invoiceRepository.myDashboardSummaryFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.model.InvoiceDashboardSummary())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminInvoiceSummary: StateFlow<com.example.data.model.InvoiceDashboardSummary> =
        invoiceRepository.adminDashboardSummaryFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.model.InvoiceDashboardSummary())

    val isSyncingInvoices: StateFlow<Boolean> = invoiceRepository.isSyncing
    val isInvoiceNetworkAvailable: StateFlow<Boolean> = invoiceRepository.isNetworkAvailable
    val lastInvoiceSyncReport: StateFlow<com.example.data.repository.InvoiceSyncReport?> = invoiceRepository.lastSyncReport

    fun filterAndSortInvoices(
        invoices: List<com.example.data.model.InvoiceEntity>,
        criteria: com.example.data.repository.InvoiceFilterCriteria
    ): List<com.example.data.model.InvoiceEntity> = invoiceRepository.filterAndSortInvoices(invoices, criteria)

    fun computeInvoiceCategoryReports(
        invoices: List<com.example.data.model.InvoiceEntity>
    ): List<com.example.data.model.InvoiceCategoryReportRow> = invoiceRepository.computeCategoryReports(invoices)

    fun loadInvoiceForActor(
        invoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(invoiceRepository.getInvoiceForActor(invoiceId, currentUser.value))
        }
    }

    fun saveOrIssueInvoice(
        input: com.example.data.repository.InvoiceSaveInput,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.saveOrIssueInvoice(input, currentUser.value)
            res.onSuccess { inv ->
                val label = when (inv.effectiveStatus()) {
                    com.example.data.model.InvoiceStatus.ISSUED ->
                        "ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} সফলভাবে জারি হয়েছে! 🧾"
                    com.example.data.model.InvoiceStatus.PENDING ->
                        "ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} এডমিন অনুমোদনের জন্য জমা হয়েছে! ⏳"
                    com.example.data.model.InvoiceStatus.REVISION_REQUIRED ->
                        "সংশোধিত পরিবর্তন সংরক্ষিত হয়েছে (${inv.effectiveDisplayInvoiceNumber()})।"
                    else ->
                        "খসড়া ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} সংরক্ষিত হয়েছে।"
                }
                _userMessage.emit(label)
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "ইনভয়েস সংরক্ষণ ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun issueDraftInvoice(
        invoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.issueDraftInvoice(invoiceId, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} জারি হয়েছে! ✅")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "ইনভয়েস জারি করা যায়নি।")
            }
            onResult(res)
        }
    }

    fun recordPaymentOnIssuedInvoice(
        invoiceId: String,
        additionalPaymentPaisa: Long,
        paymentMethod: com.example.data.model.InvoicePaymentMethod,
        transactionReference: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.recordPaymentOnIssuedInvoice(
                invoiceId = invoiceId,
                additionalPaymentPaisa = additionalPaymentPaisa,
                paymentMethod = paymentMethod,
                transactionReference = transactionReference,
                actor = currentUser.value
            )
            res.onSuccess {
                _userMessage.emit("পেমেন্ট হিসাব আপডেট হয়েছে! ✅")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "পেমেন্ট আপডেট ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun cancelInvoice(
        invoiceId: String,
        cancelReason: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.cancelInvoice(invoiceId, cancelReason, currentUser.value)
            res.onSuccess {
                _userMessage.emit("ইনভয়েস বাতিলকৃত হিসেবে সংরক্ষিত হয়েছে।")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "বাতিল করা যায়নি।")
            }
            onResult(res)
        }
    }

    fun createAuditableRevisionDraft(
        sourceInvoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.createAuditableRevisionDraft(sourceInvoiceId, currentUser.value)
            res.onSuccess {
                _userMessage.emit("নতুন সংশোধিত খসড়া ইনভয়েস তৈরি হয়েছে।")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "সংশোধিত সংস্করণ তৈরি ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun submitInvoiceForApproval(
        invoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.submitInvoiceForApproval(invoiceId, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} এডমিন অনুমোদনের জন্য জমা হয়েছে! ⏳")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "অনুমোদনের জন্য জমা দেওয়া যায়নি।")
            }
            onResult(res)
        }
    }

    fun approvePendingInvoice(
        invoiceId: String,
        grantOfficialSeal: Boolean = false,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.approvePendingInvoice(invoiceId, grantOfficialSeal, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} অনুমোদিত ও জারি হয়েছে! ✅")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "অনুমোদন ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun rejectPendingInvoice(
        invoiceId: String,
        rejectReason: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.rejectPendingInvoice(invoiceId, rejectReason, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} প্রত্যাখ্যাত (Rejected) হিসেবে সংরক্ষিত হয়েছে।")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "প্রত্যাখ্যান করা যায়নি।")
            }
            onResult(res)
        }
    }

    fun requestInvoiceRevision(
        invoiceId: String,
        revisionReason: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.requestInvoiceRevision(invoiceId, revisionReason, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("ইনভয়েস ${inv.effectiveDisplayInvoiceNumber()} সংশোধনের জন্য ফেরত পাঠানো হয়েছে।")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "সংশোধনের নির্দেশনা পাঠানো যায়নি।")
            }
            onResult(res)
        }
    }

    fun loadInvoiceWorkflowHistory(
        invoiceId: String,
        onResult: (List<com.example.data.model.InvoiceWorkflowEvent>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(invoiceRepository.getWorkflowHistory(invoiceId))
        }
    }

    fun approveOfficialOrganizationInvoice(
        invoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.approveOfficialOrganizationInvoice(invoiceId, currentUser.value)
            res.onSuccess { inv ->
                _userMessage.emit("অফিশিয়াল সিল অনুমোদিত হয়েছে (${inv.effectiveDisplayInvoiceNumber()}) ✓")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "অফিশিয়াল সিল অনুমোদন ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun deleteDraftInvoice(
        invoiceId: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.deleteDraftInvoice(invoiceId, currentUser.value)
            res.onSuccess {
                _userMessage.emit("খসড়া ইনভয়েস মুছে ফেলা হয়েছে।")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "খসড়া মুছে ফেলা যায়নি।")
            }
            onResult(res)
        }
    }

    fun resolveInvoiceConflict(
        invoiceId: String,
        onResult: (Result<com.example.data.model.InvoiceEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = invoiceRepository.resolveNumberConflictWithNewNumber(invoiceId, currentUser.value)
            res.onSuccess {
                _userMessage.emit("নম্বর কনফ্লিক্ট সমাধান হয়েছে (${it.invoiceNumber}) ✅")
            }.onFailure { err ->
                _userMessage.emit(err.localizedMessage ?: "কনফ্লিক্ট সমাধান ব্যর্থ হয়েছে।")
            }
            onResult(res)
        }
    }

    fun syncInvoicesNow() {
        viewModelScope.launch {
            val report = invoiceRepository.syncInvoicesForUser(currentUser.value)
            if (report.messageBn.isNotBlank()) {
                _userMessage.emit(report.messageBn)
            }
        }
    }

    fun generateInvoicePdf(
        invoice: com.example.data.model.InvoiceEntity,
        onResult: (Result<com.example.service.GeneratedInvoicePdfResult>) -> Unit
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val actor = currentUser.value
            if (!invoicePdfGenerator.canActorAccessInvoice(invoice, actor)) {
                val denied = Result.failure<com.example.service.GeneratedInvoicePdfResult>(
                    SecurityException("নিরাপত্তা ব্লক: অন্য সদস্যের ইনভয়েসের PDF তৈরি করা যাবে না।")
                )
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _userMessage.emit("নিরাপত্তা ব্লক: অনুমতি নেই।")
                    onResult(denied)
                }
                return@launch
            }
            val res = invoicePdfGenerator.generateInvoicePdf(invoice, selectedBengaliFont.value)
            res.onSuccess { pdfRes ->
                invoiceRepository.updateLocalPdfPath(invoice.invoiceId, pdfRes.pdfFile.absolutePath)
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                res.onFailure { err ->
                    _userMessage.emit(err.localizedMessage ?: "PDF তৈরি ব্যর্থ হয়েছে।")
                }
                onResult(res)
            }
        }
    }

    fun saveInvoicePdfToDownloads(
        invoice: com.example.data.model.InvoiceEntity,
        pdfFile: java.io.File
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val res = invoicePdfGenerator.saveInvoicePdfToDownloads(invoice, pdfFile, currentUser.value)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                res.onSuccess { path ->
                    _userMessage.emit("ইনভয়েস PDF সংরক্ষিত হয়েছে: $path")
                }.onFailure { err ->
                    _userMessage.emit(err.localizedMessage ?: "ডাউনলোডে সংরক্ষণ ব্যর্থ হয়েছে।")
                }
            }
        }
    }

    fun createShareInvoiceIntent(
        invoice: com.example.data.model.InvoiceEntity,
        pdfFile: java.io.File,
        preferWhatsApp: Boolean = false
    ): Result<android.content.Intent> {
        val res = invoicePdfGenerator.createShareInvoiceIntent(invoice, pdfFile, currentUser.value, preferWhatsApp)
        res.onFailure { err ->
            viewModelScope.launch { _userMessage.emit(err.localizedMessage ?: "শেয়ার করা যায়নি।") }
        }
        return res
    }

    fun printInvoicePdf(
        invoice: com.example.data.model.InvoiceEntity,
        pdfFile: java.io.File
    ) {
        val res = invoicePdfGenerator.printInvoicePdf(invoice, pdfFile, currentUser.value)
        viewModelScope.launch {
            res.onSuccess { msg -> _userMessage.emit(msg) }
                .onFailure { err -> _userMessage.emit(err.localizedMessage ?: "প্রিন্ট শুরু করা যায়নি।") }
        }
    }
}


