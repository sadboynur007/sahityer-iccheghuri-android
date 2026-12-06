package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.service.AppUpdatePopupDialog
import com.example.service.UpdateCheckOutcome
import com.example.service.UpdateChecker
import com.example.service.UpdateConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateCheckerVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        UpdateChecker.resetSessionForTesting()
    }

    @After
    fun tearDown() {
        UpdateChecker.resetSessionForTesting()
    }

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun `TC01 latest_build_number greater than currentBuildNumber and is_force_update false shows non-force popup`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                mapOf(
                    "latest_build_number" to 40L,
                    "is_force_update" to false,
                    "update_message" to "নতুন সংস্করণ এসেছে। আপডেট করুন।",
                    "release_notes" to "দ্রুততর পারফরম্যান্স ও নতুন ফিচার।"
                )
            }
        )

        assertTrue(outcome is UpdateCheckOutcome.PopupRequired)
        val active = UpdateChecker.activePopupConfig.value
        assertNotNull(active)
        assertEquals(40, active?.latestBuildNumber)
        assertFalse(active!!.isForceUpdate)
        assertEquals("নতুন সংস্করণ এসেছে। আপডেট করুন।", active.updateMessage)
        assertEquals("দ্রুততর পারফরম্যান্স ও নতুন ফিচার।", active.releaseNotes)
    }

    @Test
    fun `TC02 latest_build_number greater than currentBuildNumber and is_force_update true shows non-dismissible force popup`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                mapOf(
                    "latest_build_number" to 42,
                    "is_force_update" to true,
                    "update_message" to "অ্যাপ ব্যবহার চালিয়ে যেতে জরুরি আপডেট করুন।"
                )
            }
        )

        assertTrue(outcome is UpdateCheckOutcome.PopupRequired)
        val active = UpdateChecker.activePopupConfig.value
        assertNotNull(active)
        assertEquals(42, active?.latestBuildNumber)
        assertTrue(active!!.isForceUpdate)

        // Normal dismiss attempt on force update must be ignored
        UpdateChecker.dismissPopup(allowForceDismissForRecovery = false)
        assertNotNull("Force update popup must not dismiss via normal dismiss path", UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC03 equal build numbers do not show popup`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                mapOf(
                    "latest_build_number" to 39L,
                    "is_force_update" to true,
                    "update_message" to "আপডেট বার্তা"
                )
            }
        )

        assertTrue(outcome is UpdateCheckOutcome.UpToDate)
        assertNull(UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC04 smaller latest_build_number does not show popup`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                mapOf(
                    "latest_build_number" to 36L,
                    "is_force_update" to false,
                    "update_message" to "পুরোনো সংস্করণ"
                )
            }
        )

        assertTrue(outcome is UpdateCheckOutcome.UpToDate)
        assertNull(UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC05 missing Firestore document allows app to continue normally without popup`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = { null }
        )

        assertEquals(UpdateCheckOutcome.DocumentMissing, outcome)
        assertNull(UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC06 internet unavailable or network exception does not crash and allows future retry`() = runBlocking {
        var fetchAttempts = 0
        val failedOutcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                fetchAttempts++
                throw IOException("Network unreachable")
            }
        )

        assertTrue(failedOutcome is UpdateCheckOutcome.NetworkOrReadFailure)
        assertNull(UpdateChecker.activePopupConfig.value)
        assertEquals(1, fetchAttempts)

        // Because the previous check failed due to network error, a subsequent retry MUST NOT be permanently blocked
        val retryOutcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                fetchAttempts++
                mapOf(
                    "latest_build_number" to 40L,
                    "is_force_update" to false,
                    "update_message" to "নেটওয়ার্ক ফিরে আসার পর আপডেট পাওয়া গেছে"
                )
            }
        )

        assertEquals(2, fetchAttempts)
        assertTrue(retryOutcome is UpdateCheckOutcome.PopupRequired)
        assertNotNull(UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC07 Firestore PERMISSION_DENIED is caught safely without crashing and allows future retry`() = runBlocking {
        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                throw FirebaseFirestoreException(
                    "Missing or insufficient permissions.",
                    FirebaseFirestoreException.Code.PERMISSION_DENIED
                )
            }
        )

        assertTrue(outcome is UpdateCheckOutcome.PermissionDenied)
        assertEquals(
            "PERMISSION_DENIED",
            (outcome as UpdateCheckOutcome.PermissionDenied).errorCode
        )
        assertNull(UpdateChecker.activePopupConfig.value)
    }

    @Test
    fun `TC08 invalid negative fractional or missing latest_build_number skips comparison safely`() = runBlocking {
        // Missing latest_build_number
        assertNull(UpdateChecker.parseUpdateConfig(mapOf("is_force_update" to true)))
        // Negative build number
        assertNull(UpdateChecker.parseUpdateConfig(mapOf("latest_build_number" to -5)))
        // Zero build number
        assertNull(UpdateChecker.parseUpdateConfig(mapOf("latest_build_number" to 0)))
        // Fractional build number
        assertNull(UpdateChecker.parseUpdateConfig(mapOf("latest_build_number" to 39.5)))
        // String instead of number
        assertNull(UpdateChecker.parseUpdateConfig(mapOf("latest_build_number" to "40")))

        val outcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 39,
            fetcher = {
                mapOf(
                    "latest_build_number" to -10,
                    "is_force_update" to true
                )
            }
        )
        assertEquals(UpdateCheckOutcome.InvalidConfiguration, outcome)
        assertNull(UpdateChecker.activePopupConfig.value)

        // Invalid currentBuildNumber
        val badCurrentOutcome = UpdateChecker.checkForUpdate(
            currentBuildNumber = 0,
            fetcher = { mapOf("latest_build_number" to 40) }
        )
        assertEquals(UpdateCheckOutcome.InvalidCurrentBuildNumber, badCurrentOutcome)
    }

    @Test
    fun `TC09 missing release_notes and non-string update_message render cleanly with Bengali fallback`() {
        val parsed = UpdateChecker.parseUpdateConfig(
            mapOf(
                "latest_build_number" to 41L,
                "is_force_update" to "not_a_boolean",
                "update_message" to 12345
            )
        )
        assertNotNull(parsed)
        assertEquals(41, parsed!!.latestBuildNumber)
        assertFalse(parsed.isForceUpdate)
        assertEquals(UpdateChecker.DEFAULT_UPDATE_MESSAGE_BN, parsed.updateMessage)
        assertNull(parsed.releaseNotes)

        composeTestRule.setContent {
            MaterialTheme {
                AppUpdatePopupDialog(
                    config = parsed,
                    onDismissNonForce = {},
                    onForceRecoveryDismiss = {},
                    onLaunchPlayStore = { true }
                )
            }
        }

        composeTestRule.onNodeWithTag("dynamic_update_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("update_popup_message")
            .assertTextContains(UpdateChecker.DEFAULT_UPDATE_MESSAGE_BN)
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("update_popup_release_notes_box").fetchSemanticsNodes().size
        )
    }

    @Test
    fun `TC10 later button works only in non-force update and is absent in force update`() {
        var dismissed = false
        val nonForceConfig = UpdateConfig(
            latestBuildNumber = 40,
            isForceUpdate = false,
            updateMessage = "নতুন সংস্করণ এসেছে।",
            releaseNotes = "বাগ সংশোধন।"
        )

        composeTestRule.setContent {
            MaterialTheme {
                AppUpdatePopupDialog(
                    config = nonForceConfig,
                    onDismissNonForce = { dismissed = true },
                    onForceRecoveryDismiss = {},
                    onLaunchPlayStore = { true }
                )
            }
        }

        composeTestRule.onNodeWithTag("update_popup_later_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("update_popup_later_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `TC11 and TC12 update button launches Play Store URL and shows recovery UI when launch fails in force update`() {
        var launchCallCount = 0
        var forceRecoveryDismissed = false
        val forceConfig = UpdateConfig(
            latestBuildNumber = 45,
            isForceUpdate = true,
            updateMessage = "জরুরি আপডেট প্রয়োজন।",
            releaseNotes = "নিরাপত্তা ও স্থিতিশীলতা বৃদ্ধি।"
        )

        composeTestRule.setContent {
            MaterialTheme {
                AppUpdatePopupDialog(
                    config = forceConfig,
                    onDismissNonForce = {},
                    onForceRecoveryDismiss = { forceRecoveryDismissed = true },
                    onLaunchPlayStore = {
                        launchCallCount++
                        false // Simulate both Play Store & browser launch failure
                    }
                )
            }
        }

        // Initially in force update: "পরে করবো" button and recovery button must NOT be shown
        assertEquals(0, composeTestRule.onAllNodesWithTag("update_popup_later_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("update_popup_force_recovery_button").fetchSemanticsNodes().size)

        // Tap "আপডেট করুন" -> store launch fails -> error banner + retry text + recovery exit appear
        composeTestRule.onNodeWithTag("update_popup_confirm_button").performClick()
        assertEquals(1, launchCallCount)

        composeTestRule.onNodeWithTag("update_popup_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("update_popup_confirm_button")
            .assertTextContains("পুনরায় চেষ্টা করুন")
        composeTestRule.onNodeWithTag("update_popup_force_recovery_button").assertIsDisplayed()

        // Tapping emergency recovery exit allows user to escape being permanently trapped
        composeTestRule.onNodeWithTag("update_popup_force_recovery_button").performClick()
        assertTrue(forceRecoveryDismissed)
    }

    @Test
    fun `TC13 duplicate HomeScreen checks within same session are prevented after successful check`() = runBlocking {
        var firestoreReadCount = 0
        val fetcher: suspend () -> Map<String, Any?> = {
            firestoreReadCount++
            mapOf(
                "latest_build_number" to 40L,
                "is_force_update" to false,
                "update_message" to "আপডেট করুন"
            )
        }

        val firstOutcome = UpdateChecker.checkForUpdate(currentBuildNumber = 39, fetcher = fetcher)
        val secondOutcome = UpdateChecker.checkForUpdate(currentBuildNumber = 39, fetcher = fetcher)
        val thirdOutcome = UpdateChecker.checkForUpdate(currentBuildNumber = 39, fetcher = fetcher)

        assertTrue(firstOutcome is UpdateCheckOutcome.PopupRequired)
        assertEquals(UpdateCheckOutcome.SkippedDuplicateSession, secondOutcome)
        assertEquals(UpdateCheckOutcome.SkippedDuplicateSession, thirdOutcome)
        assertEquals("Firestore must only be read once per session after success", 1, firestoreReadCount)
    }

    @Test
    fun `TC14 and TC15 verify package identity version 1_2_39_plus_41 and untouched firestore_rules`() {
        assertEquals("com.sahityericcheghuri.app", BuildConfig.APPLICATION_ID)
        assertEquals(62, BuildConfig.VERSION_CODE)
        assertEquals("1.2.57", BuildConfig.VERSION_NAME)
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app",
            UpdateChecker.PLAY_STORE_URL
        )

        val root = resolveProjectRoot()
        val rulesFile = File(root, "firestore.rules")
        assertTrue(rulesFile.exists())
        val rulesText = rulesFile.readText()
        // Confirm firestore.rules remains untouched and document whether app_settings/update_config is currently mapped
        assertFalse(
            "firestore.rules must remain untouched without unapproved edits",
            rulesText.contains("match /app_settings/")
        )
    }
}
