package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PosterDesignState
import com.example.data.model.PosterTemplateType
import com.example.data.model.PosterTextAlignment
import com.example.data.model.ShareStudioLinkConfig
import com.example.data.model.User
import com.example.data.repository.ShareStudioManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShareStudioVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun verifySixDistinctTemplatesAndBengaliRendering() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_share_studio_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val manager = ShareStudioManager(prefs) { false }

        assertEquals(6, PosterTemplateType.entries.size)

        val bengaliComplexSample = "শ্রাবণের মেঘে ভেসে চলে সাহিত্যের ইচ্ছেঘুড়ি — যুক্তাক্ষর: ক্ষ, জ্ঞ, ঞ্চ, ত্ত্ব, শ্র, হ্ম। দাড়ি। ডাবল দাড়ি॥ \"বাংলা ও English 2026\"!"

        PosterTemplateType.entries.forEach { template ->
            val state = PosterDesignState(
                template = template,
                title = "শিরোনাম: ${template.titleBn}",
                bodyText = bengaliComplexSample,
                authorName = "কবি রবীন্দ্রনাথ",
                categoryLabel = template.categoryHint,
                textAlignment = PosterTextAlignment.CENTER,
                fontScale = 1.0f
            )
            val result = manager.renderPosterBitmap(context, state, width = 540, height = 675)
            assertNotNull(result.bitmap)
            assertEquals(540, result.bitmap.width)
            assertEquals(675, result.bitmap.height)
            assertFalse("Normal length Bengali poem should not be truncated", result.isTruncated)
        }
    }

    @Test
    fun verifyLongBengaliTextAutoScalingAndTruncationWarning() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_share_studio_long_prefs", Context.MODE_PRIVATE)
        val manager = ShareStudioManager(prefs) { false }

        val veryLongBody = (1..80).joinToString("\n") { lineNo ->
            "লাইন $lineNo: বাংলার মাটি, বাংলার জল, বাংলার বায়ু, বাংলার ফল — পুণ্য হউক, পুণ্য হউক হে ভগবান।"
        }
        val state = PosterDesignState(
            template = PosterTemplateType.SHORT_STORY,
            title = "দীর্ঘ ছোট গল্প",
            bodyText = veryLongBody,
            authorName = "গল্পকার",
            fontScale = 1.25f
        )

        val result = manager.renderPosterBitmap(context, state, width = 540, height = 675)
        assertTrue("Extremely long 80-line text must trigger truncation indicator", result.isTruncated)
        assertNotNull("Truncation warning message in Bengali must be provided", result.warningMessage)
        assertTrue(result.warningMessage!!.contains("দীর্ঘ"))
    }

    @Test
    fun verifyShareCaptionAndCentralizedPlayStoreLinkValidation() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app",
            ShareStudioLinkConfig.DEFAULT_PLAY_STORE_LINK
        )

        val caption = ShareStudioLinkConfig.buildShareCaption(
            authorName = "জীবনানন্দ দাশ",
            playStoreLink = ShareStudioLinkConfig.DEFAULT_PLAY_STORE_LINK
        )
        assertTrue(caption.contains("আমার সাহিত্যিক পোস্টারটি দেখো।"))
        assertTrue(caption.contains("লেখক: জীবনানন্দ দাশ"))
        assertTrue(caption.contains("সাহিত্যের ইচ্ছেঘুড়ি"))
        assertTrue(caption.contains("https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"))

        // Valid URLs
        assertTrue(ShareStudioLinkConfig.isValidShareUrl("https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"))
        assertTrue(ShareStudioLinkConfig.isValidShareUrl("https://play.google.com/apps/testing/com.sahityericcheghuri.app"))

        // Invalid URLs
        assertFalse(ShareStudioLinkConfig.isValidShareUrl(""))
        assertFalse(ShareStudioLinkConfig.isValidShareUrl("http://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"))
        assertFalse(ShareStudioLinkConfig.isValidShareUrl("not a url"))
        assertFalse(ShareStudioLinkConfig.isValidShareUrl("https://play.google.com/has space"))
    }

    @Test
    fun verifyAdminOnlyPlayStoreLinkUpdateAndSavedVerification() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_share_studio_admin_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val manager = ShareStudioManager(prefs) { false }

        // 1. Non-admin user must be blocked
        val normalUser = User(id = "u1", name = "পাঠক", email = "reader@example.com", role = User.ROLE_USER)
        val blockedResult = manager.updateLinkConfigByAdmin(
            adminUser = normalUser,
            testingLink = "https://play.google.com/apps/testing/com.sahityericcheghuri.app",
            publicPlayStoreLink = ShareStudioLinkConfig.DEFAULT_PLAY_STORE_LINK,
            useTestingLink = true
        )
        assertTrue("Non-admin must be blocked from updating Play Store link", blockedResult.isFailure)

        // 2. Authorized Admin can update and switch between testing and public Play Store links
        val adminUser = User(id = "admin1", name = "এডমিন", email = "admin@example.com", role = User.ROLE_ADMIN)
        val testingUrl = "https://play.google.com/apps/testing/com.sahityericcheghuri.app"
        val publicUrl = "https://play.google.com/store/apps/details?id=com.sahityericcheghuri.app"

        val adminTestingRes = manager.updateLinkConfigByAdmin(
            adminUser = adminUser,
            testingLink = testingUrl,
            publicPlayStoreLink = publicUrl,
            useTestingLink = true
        )
        assertTrue("Admin update must succeed", adminTestingRes.isSuccess)
        assertEquals(testingUrl, manager.getCurrentShareLink())

        // 3. Invalid URL submitted by Admin must be rejected with clear Bengali message
        val invalidUrlRes = manager.updateLinkConfigByAdmin(
            adminUser = adminUser,
            testingLink = "http://insecure-link.com",
            publicPlayStoreLink = publicUrl,
            useTestingLink = true
        )
        assertTrue("Insecure non-https URL must be rejected", invalidUrlRes.isFailure)
        // Previous valid link must remain intact
        assertEquals(testingUrl, manager.getCurrentShareLink())
    }

    @Test
    fun verifyFileProviderConfiguredAndPngCacheExportWorks() {
        val root = resolveProjectRoot()
        val manifestText = File(root, "app/src/main/AndroidManifest.xml").readText()
        val filePathsXml = File(root, "app/src/main/res/xml/file_paths.xml")

        assertTrue("AndroidManifest.xml must declare FileProvider", manifestText.contains("androidx.core.content.FileProvider"))
        assertTrue("AndroidManifest.xml must declare fileprovider authority", manifestText.contains("\${applicationId}.fileprovider"))
        assertTrue("res/xml/file_paths.xml must exist", filePathsXml.exists())
        assertTrue("file_paths.xml must include shared_posters cache-path", filePathsXml.readText().contains("shared_posters"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_share_studio_export_prefs", Context.MODE_PRIVATE)
        val manager = ShareStudioManager(prefs) { false }

        val render = manager.renderPosterBitmap(
            context,
            PosterDesignState(
                template = PosterTemplateType.NATURE_AND_IMAGINATION,
                title = "প্রকৃতি ও কল্পনা",
                bodyText = "নীল আকাশে সাদা মেঘের ভেলা, সাহিত্যের ইচ্ছেঘুড়ির মেলা।",
                authorName = "কবি"
            ),
            width = 540,
            height = 675
        )
        val exportedFile = manager.saveToSharedCacheFile(context, render.bitmap)
        assertTrue("Exported PNG file must exist and be non-empty", exportedFile.exists() && exportedFile.length() > 1000)
    }
}
