package com.example.service

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.BorderStroke
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Validated Firestore data contract for `app_settings/update_config`.
 */
data class UpdateConfig(
    val latestBuildNumber: Int,
    val isForceUpdate: Boolean,
    val updateMessage: String,
    val releaseNotes: String? = null
)

/**
 * Verifiable outcome of an update check operation.
 */
sealed class UpdateCheckOutcome {
    data class PopupRequired(val config: UpdateConfig, val currentBuildNumber: Int) : UpdateCheckOutcome()
    data class UpToDate(val latestBuildNumber: Int, val currentBuildNumber: Int) : UpdateCheckOutcome()
    object SkippedDuplicateSession : UpdateCheckOutcome()
    object DocumentMissing : UpdateCheckOutcome()
    object InvalidConfiguration : UpdateCheckOutcome()
    object InvalidCurrentBuildNumber : UpdateCheckOutcome()
    data class PermissionDenied(val errorCode: String) : UpdateCheckOutcome()
    data class NetworkOrReadFailure(val reason: String) : UpdateCheckOutcome()
}

/**
 * Dynamic App Update Popup Notification Service for "সাহিত্যের ইচ্ছেঘুড়ি".
 *
 * Reads single document `app_settings/update_config` from Cloud Firestore,
 * validates fields safely, compares `latest_build_number > currentBuildNumber`,
 * prevents duplicate checks/popups per session while allowing retry after transient
 * network failures, and renders a Deep Purple Material 3 dialog with safe Play Store
 * launch recovery.
 */
object UpdateChecker {

    private const val TAG = "UpdateChecker"
    const val COLLECTION_SETTINGS = "settings"
    const val COLLECTION_APP_SETTINGS = "app_settings"
    const val DOCUMENT_UPDATE_CONFIG = "update_config"
    const val PLAY_STORE_MARKET_URI = "market://details?id=com.sahityericcheghuri.app"
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"
    const val DEFAULT_UPDATE_MESSAGE_BN =
        "সাহিত্যের ইচ্ছেঘুড়ির নতুন সংস্করণ এসেছে। নতুন সুবিধা পেতে অ্যাপটি আপডেট করুন।"
    const val STORE_LAUNCH_ERROR_MESSAGE_BN =
        "প্লে স্টোর বা ব্রাউজার খোলা যায়নি। অনুগ্রহ করে আপনার ডিভাইসে Google Play Store সক্রিয় আছে কি না পরীক্ষা করে পুনরায় চেষ্টা করুন।"

    private val checkMutex = Mutex()

    @Volatile
    private var hasCompletedCheckInSession: Boolean = false

    @Volatile
    private var isCheckInProgress: Boolean = false

    private val _activePopupConfig = MutableStateFlow<UpdateConfig?>(null)
    val activePopupConfig: StateFlow<UpdateConfig?> = _activePopupConfig.asStateFlow()

    private val _lastCheckOutcome = MutableStateFlow<UpdateCheckOutcome?>(null)
    val lastCheckOutcome: StateFlow<UpdateCheckOutcome?> = _lastCheckOutcome.asStateFlow()

    /**
     * Safely parses a positive integer build number from a Firestore field or String.
     * Rejects null, negative numbers, zero, fractional decimals, NaN, Infinity, booleans, and non-numeric strings.
     */
    fun parsePositiveBuildNumber(raw: Any?): Int? {
        return when (raw) {
            is Int -> if (raw > 0) raw else null
            is Long -> if (raw in 1L..Int.MAX_VALUE.toLong()) raw.toInt() else null
            is Short -> if (raw.toInt() > 0) raw.toInt() else null
            is Byte -> if (raw.toInt() > 0) raw.toInt() else null
            is Double -> {
                if (!raw.isNaN() && !raw.isInfinite() && raw % 1.0 == 0.0 && raw >= 1.0 && raw <= Int.MAX_VALUE.toDouble()) {
                    raw.toInt()
                } else {
                    null
                }
            }
            is Float -> {
                val d = raw.toDouble()
                if (!d.isNaN() && !d.isInfinite() && d % 1.0 == 0.0 && d >= 1.0 && d <= Int.MAX_VALUE.toDouble()) {
                    d.toInt()
                } else {
                    null
                }
            }
            else -> null
        }
    }

    /**
     * Safely parses the platform buildNumber string (or versionCode string) into a positive Int.
     */
    fun parsePlatformBuildNumber(buildNumberStr: String?): Int? {
        val cleaned = buildNumberStr?.trim() ?: return null
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toIntOrNull() ?: return null
        return if (parsed > 0) parsed else null
    }

    /**
     * Resolves the current Android versionCode / buildNumber safely from Context with fallback to BuildConfig.
     */
    fun resolveCurrentBuildNumber(context: Context?): Int? {
        if (context != null) {
            try {
                val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                val code = PackageInfoCompat.getLongVersionCode(pkgInfo)
                if (code in 1L..Int.MAX_VALUE.toLong()) {
                    return code.toInt()
                }
            } catch (_: Exception) {
                // Fallback to BuildConfig.VERSION_CODE below
            }
        }
        return if (BuildConfig.VERSION_CODE > 0) BuildConfig.VERSION_CODE else null
    }

    /**
     * Pure validation and parsing of the `app_settings/update_config` document map.
     * Never throws on malformed data.
     */
    fun parseUpdateConfig(data: Map<String, Any?>?): UpdateConfig? {
        if (data == null || data.isEmpty()) return null

        val latestBuildNumber = parsePositiveBuildNumber(data["latest_build_number"])
            ?: return null

        val isForceUpdate = (data["is_force_update"] as? Boolean) ?: false

        val rawMessage = data["update_message"]
        val updateMessage = if (rawMessage is String && rawMessage.trim().isNotEmpty()) {
            rawMessage.trim()
        } else {
            DEFAULT_UPDATE_MESSAGE_BN
        }

        val rawReleaseNotes = data["release_notes"]
        val releaseNotes = if (rawReleaseNotes is String && rawReleaseNotes.trim().isNotEmpty()) {
            rawReleaseNotes.trim()
        } else {
            null
        }

        return UpdateConfig(
            latestBuildNumber = latestBuildNumber,
            isForceUpdate = isForceUpdate,
            updateMessage = updateMessage,
            releaseNotes = releaseNotes
        )
    }

    /**
     * Pure comparison rule: returns true strictly when `latest_build_number > currentBuildNumber`.
     */
    fun shouldShowUpdatePopup(config: UpdateConfig?, currentBuildNumber: Int?): Boolean {
        if (config == null || currentBuildNumber == null || currentBuildNumber <= 0) return false
        return config.latestBuildNumber > currentBuildNumber
    }

    /**
     * Reads `settings/update_config` (publicly readable by all users and admins under existing firestore.rules)
     * with fallback to `app_settings/update_config`.
     */
    suspend fun fetchUpdateConfigFromFirestore(): Map<String, Any?>? = withContext(Dispatchers.IO) {
        val db = FirebaseFirestore.getInstance()
        try {
            val publicSnapshot = db
                .collection(COLLECTION_SETTINGS)
                .document(DOCUMENT_UPDATE_CONFIG)
                .get()
                .await()
            if (publicSnapshot.exists() && !publicSnapshot.data.isNullOrEmpty()) {
                return@withContext publicSnapshot.data
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary settings/update_config read failed (${e.javaClass.simpleName}), trying fallback.")
        }

        val snapshot = db
            .collection(COLLECTION_APP_SETTINGS)
            .document(DOCUMENT_UPDATE_CONFIG)
            .get()
            .await()

        if (!snapshot.exists()) {
            null
        } else {
            snapshot.data
        }
    }

    /**
     * Saves the update configuration from the Admin Panel to Firestore (`settings/update_config`
     * for universal read access across all users/guests/admins, plus `app_settings/update_config`).
     */
    suspend fun saveUpdateConfigToFirestore(config: UpdateConfig): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val db = FirebaseFirestore.getInstance()
            val payload = mapOf(
                "latest_build_number" to config.latestBuildNumber,
                "is_force_update" to config.isForceUpdate,
                "update_message" to config.updateMessage.trim().ifEmpty { DEFAULT_UPDATE_MESSAGE_BN },
                "release_notes" to (config.releaseNotes?.trim() ?: ""),
                "play_store_url" to PLAY_STORE_URL,
                "updated_at" to System.currentTimeMillis()
            )
            db.collection(COLLECTION_SETTINGS)
                .document(DOCUMENT_UPDATE_CONFIG)
                .set(payload)
                .await()

            try {
                db.collection(COLLECTION_APP_SETTINGS)
                    .document(DOCUMENT_UPDATE_CONFIG)
                    .set(payload)
                    .await()
            } catch (_: Exception) {
                // Best-effort mirror to app_settings/update_config
            }
            // Reset session check flag so returning to HomeScreen immediately evaluates the new build number
            hasCompletedCheckInSession = false
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save update config to Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Displays the update popup immediately (used by Admin Panel live preview or manual trigger).
     */
    fun showPreviewPopup(config: UpdateConfig) {
        _activePopupConfig.value = config
    }

    /**
     * Checks for an app update safely.
     *
     * - Prevents duplicate requests/popups within the same session once a check succeeds or while a popup is open.
     * - Does NOT permanently block future retries if a network or Firestore read exception occurs.
     */
    suspend fun checkForUpdate(
        currentBuildNumber: Int?,
        fetcher: suspend () -> Map<String, Any?>? = { fetchUpdateConfigFromFirestore() }
    ): UpdateCheckOutcome {
        if (currentBuildNumber == null || currentBuildNumber <= 0) {
            val outcome = UpdateCheckOutcome.InvalidCurrentBuildNumber
            _lastCheckOutcome.value = outcome
            return outcome
        }

        checkMutex.withLock {
            if (isCheckInProgress || hasCompletedCheckInSession || _activePopupConfig.value != null) {
                val outcome = UpdateCheckOutcome.SkippedDuplicateSession
                _lastCheckOutcome.value = outcome
                return outcome
            }
            isCheckInProgress = true
        }

        return try {
            val rawData = fetcher()
            if (rawData == null) {
                checkMutex.withLock {
                    hasCompletedCheckInSession = true
                    isCheckInProgress = false
                }
                val outcome = UpdateCheckOutcome.DocumentMissing
                _lastCheckOutcome.value = outcome
                outcome
            } else {
                val parsedConfig = parseUpdateConfig(rawData)
                if (parsedConfig == null) {
                    checkMutex.withLock {
                        hasCompletedCheckInSession = true
                        isCheckInProgress = false
                    }
                    val outcome = UpdateCheckOutcome.InvalidConfiguration
                    _lastCheckOutcome.value = outcome
                    outcome
                } else if (shouldShowUpdatePopup(parsedConfig, currentBuildNumber)) {
                    checkMutex.withLock {
                        hasCompletedCheckInSession = true
                        isCheckInProgress = false
                        _activePopupConfig.value = parsedConfig
                    }
                    val outcome = UpdateCheckOutcome.PopupRequired(parsedConfig, currentBuildNumber)
                    _lastCheckOutcome.value = outcome
                    outcome
                } else {
                    checkMutex.withLock {
                        hasCompletedCheckInSession = true
                        isCheckInProgress = false
                    }
                    val outcome = UpdateCheckOutcome.UpToDate(parsedConfig.latestBuildNumber, currentBuildNumber)
                    _lastCheckOutcome.value = outcome
                    outcome
                }
            }
        } catch (ce: CancellationException) {
            checkMutex.withLock {
                isCheckInProgress = false
            }
            throw ce
        } catch (fe: FirebaseFirestoreException) {
            // Do not set hasCompletedCheckInSession = true on transient/read failure so future retry remains possible
            checkMutex.withLock {
                isCheckInProgress = false
            }
            val outcome = if (fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Log.w(TAG, "Update config read blocked by Firestore rules (PERMISSION_DENIED).")
                UpdateCheckOutcome.PermissionDenied(fe.code.name)
            } else {
                Log.w(TAG, "Firestore read failed (${fe.code.name}).")
                UpdateCheckOutcome.NetworkOrReadFailure(fe.code.name)
            }
            _lastCheckOutcome.value = outcome
            outcome
        } catch (e: Exception) {
            checkMutex.withLock {
                isCheckInProgress = false
            }
            Log.w(TAG, "Update check failed safely (${e.javaClass.simpleName}).")
            val outcome = UpdateCheckOutcome.NetworkOrReadFailure(e.javaClass.simpleName)
            _lastCheckOutcome.value = outcome
            outcome
        }
    }

    /**
     * Dismisses the currently visible update popup.
     * If `allowForceDismissForRecovery` is false, a force-update popup cannot be dismissed.
     */
    fun dismissPopup(allowForceDismissForRecovery: Boolean = false) {
        val current = _activePopupConfig.value ?: return
        if (!current.isForceUpdate || allowForceDismissForRecovery) {
            _activePopupConfig.value = null
        }
    }

    /**
     * Resets session state (intended for unit/widget testing).
     */
    fun resetSessionForTesting() {
        hasCompletedCheckInSession = false
        isCheckInProgress = false
        _activePopupConfig.value = null
        _lastCheckOutcome.value = null
    }

    /**
     * Launches the official Google Play Store listing using `Uri.parse()`.
     * First tries the native `market://details?id=com.sahityericcheghuri.app` URI in Google Play Store
     * (`com.android.vending`), then the `https://play.google.com/...` URI in Google Play Store,
     * and finally falls back to any browser handling `https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app`.
     * Returns true ONLY if an Activity was actually started without error.
     */
    fun launchPlayStore(
        context: Context,
        storeUrl: String = PLAY_STORE_URL
    ): Boolean {
        val parsedUri = try {
            Uri.parse(storeUrl)
        } catch (_: Exception) {
            return false
        }
        if (parsedUri.scheme.isNullOrBlank()) return false

        // Attempt 1: Native market:// URI directly inside Google Play Store app
        if (storeUrl == PLAY_STORE_URL) {
            try {
                val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_MARKET_URI)).apply {
                    setPackage("com.android.vending")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(marketIntent)
                return true
            } catch (_: Exception) {
                // Fall through to HTTPS Play Store intent
            }
        }

        // Attempt 2: Explicit Google Play Store package with HTTPS URL
        try {
            val playStoreIntent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
                setPackage("com.android.vending")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(playStoreIntent)
            return true
        } catch (_: Exception) {
            // Fall through to generic browser intent
        }

        // Attempt 3: Generic browser / implicit handler for https://play.google.com/...
        return try {
            val browserIntent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
            true
        } catch (_: ActivityNotFoundException) {
            Log.w(TAG, "Neither Play Store nor browser activity found to open URL.")
            false
        } catch (_: Exception) {
            Log.w(TAG, "Failed to launch Play Store URL.")
            false
        }
    }
}

/**
 * Lifecycle-aware host Composable for HomeScreen integration.
 * Waits for the first frame to render (`withFrameNanos`), respects Compose mounted lifecycle,
 * and shows the Deep Purple Material 3 update dialog when required.
 */
@Composable
fun DynamicAppUpdatePopupHost(
    playStoreLauncher: (Context, String) -> Boolean = { ctx, url ->
        UpdateChecker.launchPlayStore(ctx, url)
    }
) {
    val context = LocalContext.current
    val activeConfig by UpdateChecker.activePopupConfig.collectAsState()

    LaunchedEffect(Unit) {
        // Wait until HomeScreen's first frame has rendered (Compose post-frame callback equivalent)
        androidx.compose.runtime.withFrameNanos { }
        val currentBuild = UpdateChecker.resolveCurrentBuildNumber(context)
        UpdateChecker.checkForUpdate(currentBuildNumber = currentBuild)
    }

    activeConfig?.let { config ->
        AppUpdatePopupDialog(
            config = config,
            onDismissNonForce = {
                UpdateChecker.dismissPopup(allowForceDismissForRecovery = false)
            },
            onForceRecoveryDismiss = {
                UpdateChecker.dismissPopup(allowForceDismissForRecovery = true)
            },
            onLaunchPlayStore = {
                playStoreLauncher(context, UpdateChecker.PLAY_STORE_URL)
            }
        )
    }
}

// Official Nine-Color System Semantic Mapping for Update Popup
private val UpdatePopupCardSurface = OfficialColorPureWhite      // #FFFFFF — Card & Surface Background
private val UpdatePopupHeaderPrimary = OfficialColorPurple       // #7136B5 — Header Primary Brand Color
private val UpdatePopupHeaderSecondary = OfficialColorSkyBlue    // #168BCB — Header Secondary Brand Accent
private val UpdatePopupHeaderText = OfficialColorPureWhite       // #FFFFFF — Header Title & Subtitle Text
private val UpdatePopupTextPrimary = OfficialColorBlack          // #171717 — Update Description & Feature List Text
private val UpdatePopupTextSecondary = OfficialColorPurple       // #7136B5 — Feature Box Heading & Secondary Button Text
private val UpdatePopupBorderAccent = OfficialColorPurple        // #7136B5 — Card & Secondary Button Border
private val UpdatePopupFeatureAccent = OfficialColorGolden       // #C18A16 — Feature List Box Border Accent
private val UpdatePopupPrimaryButtonBg = OfficialColorPurple     // #7136B5 — Primary CTA Button ("আপডেট করুন") Background
private val UpdatePopupPrimaryButtonText = OfficialColorPureWhite// #FFFFFF — Primary CTA Button Text
private val UpdatePopupSecondaryButtonBg = OfficialColorPureWhite// #FFFFFF — Secondary Button ("পরে করবো") Background
private val UpdatePopupErrorColor = OfficialColorRed             // #D93636 — Error Banner Border, Icon & Text

/**
 * Material 3 Official Nine-Color App Update Popup Dialog.
 *
 * - When `config.isForceUpdate == true`:
 *   - `dismissOnBackPress = false` and `dismissOnClickOutside = false`
 *   - `BackHandler(enabled = true)` intercepts system back navigation
 *   - "পরে করবো" button is hidden
 *   - If Play Store launch fails (`storeLaunchFailed == true`), shows helpful Bengali recovery
 *     message, retry action, and an emergency recovery exit so the user is never permanently trapped.
 */
@Composable
fun AppUpdatePopupDialog(
    config: UpdateConfig,
    onDismissNonForce: () -> Unit,
    onForceRecoveryDismiss: () -> Unit,
    onLaunchPlayStore: () -> Boolean
) {
    var storeLaunchFailed by remember(config) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            if (!config.isForceUpdate) {
                onDismissNonForce()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !config.isForceUpdate,
            dismissOnClickOutside = !config.isForceUpdate,
            usePlatformDefaultWidth = false
        )
    ) {
        // Explicit system back interceptor inside dialog when force update is active
        BackHandler(enabled = config.isForceUpdate) {
            // Intentionally blocked during mandatory update
        }

        Card(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .border(
                    width = 1.5.dp,
                    color = UpdatePopupBorderAccent.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(24.dp)
                )
                .testTag("dynamic_update_popup_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = UpdatePopupCardSurface,
                contentColor = UpdatePopupTextPrimary
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UpdatePopupCardSurface)
                    .verticalScroll(rememberScrollState())
            ) {
                // Official Brand Header (Purple -> Sky Blue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(UpdatePopupHeaderPrimary, UpdatePopupHeaderSecondary)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = UpdatePopupHeaderText.copy(alpha = 0.20f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "আপডেট আইকন",
                                    tint = UpdatePopupHeaderText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = if (config.isForceUpdate) {
                                    "জরুরি অ্যাপ আপডেট প্রয়োজন"
                                } else {
                                    "নতুন সংস্করণ এসেছে!"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = UpdatePopupHeaderText
                                ),
                                color = UpdatePopupHeaderText,
                                modifier = Modifier.testTag("update_popup_title")
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "সাহিত্যের ইচ্ছেঘুড়ি • Build #${config.latestBuildNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = UpdatePopupHeaderText
                                ),
                                color = UpdatePopupHeaderText
                            )
                        }
                    }
                }

                // Body Content on Pure White Surface
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UpdatePopupCardSurface)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = config.updateMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 22.sp,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = UpdatePopupTextPrimary
                        ),
                        color = UpdatePopupTextPrimary,
                        modifier = Modifier.testTag("update_popup_message")
                    )

                    if (!config.releaseNotes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(UpdatePopupHeaderPrimary.copy(alpha = 0.06f))
                                .border(
                                    width = 1.dp,
                                    color = UpdatePopupFeatureAccent.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(14.dp)
                                .testTag("update_popup_release_notes_box")
                        ) {
                            Text(
                                text = "✨ এই সংস্করণে যা থাকছে:",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = UpdatePopupTextSecondary
                                ),
                                color = UpdatePopupTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = config.releaseNotes,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 20.sp,
                                    fontSize = 13.5.sp,
                                    color = UpdatePopupTextPrimary
                                ),
                                color = UpdatePopupTextPrimary,
                                modifier = Modifier.testTag("update_popup_release_notes")
                            )
                        }
                    }

                    // Store Launch Failure Recovery Message
                    if (storeLaunchFailed) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(UpdatePopupErrorColor.copy(alpha = 0.08f))
                                .border(1.dp, UpdatePopupErrorColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                                .testTag("update_popup_error_banner"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "সতর্কবার্তা",
                                tint = UpdatePopupErrorColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = UpdateChecker.STORE_LAUNCH_ERROR_MESSAGE_BN,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = UpdatePopupErrorColor
                                ),
                                color = UpdatePopupErrorColor,
                                modifier = Modifier.testTag("update_popup_error_text")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!config.isForceUpdate) {
                            OutlinedButton(
                                onClick = onDismissNonForce,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, UpdatePopupBorderAccent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = UpdatePopupSecondaryButtonBg,
                                    contentColor = UpdatePopupTextSecondary
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("update_popup_later_button")
                            ) {
                                Text(
                                    text = "পরে করবো",
                                    color = UpdatePopupTextSecondary,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = UpdatePopupTextSecondary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        Button(
                            onClick = {
                                val launched = onLaunchPlayStore()
                                storeLaunchFailed = !launched
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UpdatePopupPrimaryButtonBg,
                                contentColor = UpdatePopupPrimaryButtonText
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .let { mod ->
                                    if (config.isForceUpdate) mod.fillMaxWidth() else mod
                                }
                                .testTag("update_popup_confirm_button")
                        ) {
                            Text(
                                text = if (storeLaunchFailed) "পুনরায় চেষ্টা করুন" else "আপডেট করুন",
                                color = UpdatePopupPrimaryButtonText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = UpdatePopupPrimaryButtonText
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Dedicated Force-Update Recovery Escape Path (ONLY visible if Play Store / Browser launch failed)
                    if (config.isForceUpdate && storeLaunchFailed) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = onForceRecoveryDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_popup_force_recovery_button")
                        ) {
                            Text(
                                text = "অ্যাপে ফিরে যান (স্টোর খোলা যায়নি)",
                                color = UpdatePopupErrorColor,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = UpdatePopupErrorColor
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
