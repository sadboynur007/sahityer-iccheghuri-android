package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoverAspectRatio
import com.example.data.model.MembershipPlan
import com.example.data.model.PdfAccessPolicy
import com.example.data.model.PdfBookBuildRequest
import com.example.data.model.PdfBookChapterInput
import com.example.data.model.PdfPageSection
import com.example.data.model.PdfWatermarkSettings
import com.example.data.model.PremiumWatermarkPolicy
import com.example.data.model.User
import com.example.data.model.WatermarkFontStyle
import com.example.data.model.WatermarkPosition
import com.example.data.repository.PdfBookWatermarkManager
import com.example.ui.theme.BengaliFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PdfWatermarkSystemVerificationTest {

    private lateinit var context: Context
    private lateinit var manager: PdfBookWatermarkManager
    private val nowMillis = 1_750_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val prefs = context.getSharedPreferences("sahitya_ichheghuri_prefs_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        manager = PdfBookWatermarkManager(context, prefs)
    }

    private fun sampleChapters(count: Int, linesPerChapter: Int = 6): List<PdfBookChapterInput> {
        return (1..count).map { idx ->
            val body = (1..linesPerChapter).joinToString("\n") { lineIdx ->
                "অধ্যায় $idx লাইন $lineIdx: সাহিত্যের ইচ্ছেঘুড়ি বাংলা যুক্তাক্ষর পরীক্ষা — ক্ষ, জ্ঞ, শ্র, দ্ধ, ষ্ণ, ত্ত্ব, হসন্ত্ ও রেফ্।"
            }
            PdfBookChapterInput(
                id = "ch_$idx",
                title = "কবিতা ও সাহিত্য $idx",
                content = body,
                category = "কবিতা",
                authorName = "কাজী নজরুল ইসলাম"
            )
        }
    }

    @Test
    fun `free user can build up to 8 chapters and 9th chapter is strictly blocked`() {
        val freeUser = User(
            id = "u_free",
            email = "reader@example.com",
            name = "পাঠক",
            role = User.ROLE_USER,
            isVerifiedMember = false
        )

        // 8 chapters must succeed
        val req8 = PdfBookBuildRequest(
            bookTitle = "আটটি কবিতার বই",
            authorName = "পাঠক",
            chapters = sampleChapters(8)
        )
        val res8 = manager.buildPdfBookSync(freeUser, req8, nowMillis = nowMillis)
        assertTrue("8 chapters should succeed for Free user: ${res8.exceptionOrNull()?.stackTraceToString()}", res8.isSuccess)
        val built8 = res8.getOrThrow()
        assertEquals(8, built8.chapterCount)
        assertTrue("Watermark must be applied for Free user", built8.watermarkApplied)
        assertEquals(420, built8.pageWidthPt)
        assertEquals(595, built8.pageHeightPt)
        assertTrue(built8.pdfFile.exists() && built8.pdfFile.length() > 100L)

        // 9 chapters must fail for Free user
        val req9 = PdfBookBuildRequest(
            bookTitle = "নয়টি কবিতার বই",
            authorName = "পাঠক",
            chapters = sampleChapters(9)
        )
        val res9 = manager.buildPdfBookSync(freeUser, req9, nowMillis = nowMillis)
        assertTrue("9th chapter must be blocked for Free user", res9.isFailure)
    }

    @Test
    fun `pending rejected expired and free_1_month trial users are treated as Free policy`() {
        val pendingUser = User(
            id = "u_pending",
            email = "p@example.com",
            name = "পেন্ডিং",
            isVerifiedMember = false,
            activePlanId = MembershipPlan.ID_PAID_6_MONTHS,
            membershipStatus = "pending",
            membershipExpiresAt = nowMillis + 86_400_000L * 90
        )
        val rejectedUser = pendingUser.copy(id = "u_rejected", membershipStatus = "rejected")
        val expiredUser = User(
            id = "u_expired",
            email = "e@example.com",
            name = "মেয়াদোত্তীর্ণ",
            isVerifiedMember = true,
            activePlanId = MembershipPlan.ID_PAID_3_MONTHS,
            membershipStatus = "active",
            membershipExpiresAt = nowMillis - 10_000L,
            subscriptionValidUntil = nowMillis - 10_000L
        )
        val freeTrialUser = User(
            id = "u_trial",
            email = "t@example.com",
            name = "ফ্রি ট্রায়াল",
            isVerifiedMember = true,
            activePlanId = MembershipPlan.ID_FREE_1_MONTH,
            activePlanName = "১ মাসের ফ্রি ট্রায়াল",
            membershipStatus = "active",
            membershipExpiresAt = nowMillis + 86_400_000L * 25
        )

        listOf(pendingUser, rejectedUser, expiredUser, freeTrialUser).forEach { u ->
            val decision = PdfAccessPolicy.evaluateUserAccess(u, nowMillis = nowMillis)
            assertFalse("User ${u.id} must not get Paid Premium access", decision.isPaidPremiumOrAdmin)
            assertEquals(PdfAccessPolicy.MAX_FREE_CHAPTERS, decision.maxChaptersAllowed)
            assertTrue("User ${u.id} must have mandatory watermark", decision.mandatoryWatermark)

            val res10 = manager.buildPdfBookSync(
                user = u,
                request = PdfBookBuildRequest(
                    bookTitle = "পরীক্ষা বই",
                    authorName = u.name,
                    chapters = sampleChapters(10)
                ),
                nowMillis = nowMillis
            )
            assertTrue("User ${u.id} must be blocked from building 10 chapters", res10.isFailure)
        }
    }

    @Test
    fun `verified paid premium lifetime and admin users get unlimited chapters and clean policy`() {
        val activePaidUser = User(
            id = "u_paid",
            email = "paid@example.com",
            name = "প্রিমিয়াম লেখক",
            isVerifiedMember = true,
            activePlanId = MembershipPlan.ID_PAID_6_MONTHS,
            activePlanName = "৬ মাসের প্ল্যান",
            membershipStatus = "active",
            membershipExpiresAt = nowMillis + 86_400_000L * 120
        )
        val lifetimeUser = User(
            id = "u_life",
            email = "life@example.com",
            name = "আজীবন সদস্য",
            hasPaidRegistration = true,
            membershipStatus = "lifetime"
        )
        val adminUser = User(
            id = "u_admin",
            email = User.PRIMARY_SUPER_ADMIN_EMAIL,
            name = "সুপার অ্যাডমিন",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true
        )

        val defaultCleanSettings = PdfWatermarkSettings(
            isEnabled = true,
            premiumPolicy = PremiumWatermarkPolicy.NO_WATERMARK
        )

        listOf(activePaidUser, lifetimeUser, adminUser).forEach { u ->
            val decision = PdfAccessPolicy.evaluateUserAccess(u, defaultCleanSettings, nowMillis)
            assertTrue("User ${u.id} must have Paid Premium / Admin access", decision.isPaidPremiumOrAdmin)
            assertEquals(Int.MAX_VALUE, decision.maxChaptersAllowed)
            assertFalse("Clean policy should not force watermark on ${u.id}", decision.mandatoryWatermark)

            val res12 = manager.buildPdfBookSync(
                user = u,
                request = PdfBookBuildRequest(
                    bookTitle = "বারোটি অধ্যায়ের সংকলন",
                    authorName = u.name,
                    chapters = sampleChapters(12)
                ),
                overrideWatermarkSettings = defaultCleanSettings,
                nowMillis = nowMillis
            )
            assertTrue("12 chapters should succeed for ${u.id}", res12.isSuccess)
            val built = res12.getOrThrow()
            assertEquals(12, built.chapterCount)
            assertFalse("No watermark should be applied when policy is NO_WATERMARK", built.watermarkApplied)
        }
    }

    @Test
    fun `free watermark cannot be disabled even when admin general toggle and body scope are turned off`() {
        val disabledSettings = PdfWatermarkSettings(
            isEnabled = false,
            showOnCoverPage = false,
            showOnTocPage = false,
            showOnBodyPages = false,
            primaryText = "   ", // blank -> must fallback to default
            secondaryText = "লেখক: {author} | বই: {book}",
            opacity = 0.99f, // out of range -> must clamp to 0.50f
            fontSizePt = 99, // out of range -> must clamp to 42
            rotationDegrees = -120f, // out of range -> must clamp to -60f
            colorHex = "invalid_color" // invalid -> must fallback to #1B5E20
        )

        val effectiveFreeBody = disabledSettings.resolveEffectiveConfigForPage(
            section = PdfPageSection.BODY,
            isPaidPremiumOrAdmin = false,
            authorName = "জীবনানন্দ দাশ",
            bookTitle = "বনলতা সেন"
        )
        assertNotNull("Free user body page MUST still receive watermark", effectiveFreeBody)
        assertEquals(PdfWatermarkSettings.DEFAULT_PRIMARY_TEXT, effectiveFreeBody!!.primaryText)
        assertEquals("লেখক: জীবনানন্দ দাশ | বই: বনলতা সেন", effectiveFreeBody.secondaryText)
        assertEquals(42, effectiveFreeBody.fontSizePt)
        assertEquals(0.50f, effectiveFreeBody.opacity, 0.001f)
        assertEquals(-60f, effectiveFreeBody.rotationDegrees, 0.01f)
        assertEquals("#1B5E20", effectiveFreeBody.colorHex)
        assertTrue(effectiveFreeBody.isMandatoryFreeEnforcement)
    }

    @Test
    fun `admin authorization required to save or reset watermark settings in SharedPreferences`() {
        val normalUser = User(id = "u1", email = "user@example.com", name = "সাধারণ ইউজার")
        val adminUser = User(id = "a1", email = "admin@example.com", name = "অ্যাডমিন", role = User.ROLE_ADMIN)

        val customSettings = PdfWatermarkSettings(
            isEnabled = true,
            premiumPolicy = PremiumWatermarkPolicy.SUBTLE_BRANDING,
            primaryText = "সাহিত্যের ইচ্ছেঘুড়ি আর্কাইভ",
            fontId = BengaliFont.TIRO_BANGLA.id,
            fontStyle = WatermarkFontStyle.BOLD_ITALIC,
            fontSizePt = 28,
            colorHex = "#1A237E",
            opacity = 0.25f,
            position = WatermarkPosition.BOTTOM_RIGHT,
            rotationDegrees = -15f
        )

        // Non-admin must fail
        val unauthorizedSave = manager.saveWatermarkSettingsByAdmin(normalUser, customSettings)
        assertTrue(unauthorizedSave.isFailure)

        // Admin must succeed and persist in SharedPreferences
        val authorizedSave = manager.saveWatermarkSettingsByAdmin(adminUser, customSettings)
        assertTrue(authorizedSave.isSuccess)
        val reloaded = manager.reloadSettings()
        assertEquals("সাহিত্যের ইচ্ছেঘুড়ি আর্কাইভ", reloaded.primaryText)
        assertEquals(PremiumWatermarkPolicy.SUBTLE_BRANDING, reloaded.premiumPolicy)
        assertEquals(BengaliFont.TIRO_BANGLA.id, reloaded.fontId)
        assertEquals(28, reloaded.fontSizePt)
        assertEquals("#1A237E", reloaded.colorHex)

        // Reset by admin restores defaults
        val resetRes = manager.resetWatermarkSettingsByAdmin(adminUser)
        assertTrue(resetRes.isSuccess)
        assertEquals(PdfWatermarkSettings.DEFAULT_PRIMARY_TEXT, manager.reloadSettings().primaryText)
    }

    @Test
    fun `cover photo 9_16 and 16_9 cropping and two-pass pagination produce accurate TOC page numbers`() {
        // Create a temporary local image file (800x800 square)
        val tempCoverFile = File(context.cacheDir, "test_cover_input.png")
        val srcBitmap = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888)
        srcBitmap.eraseColor(Color.parseColor("#2E7D32"))
        FileOutputStream(tempCoverFile).use { out ->
            srcBitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
        srcBitmap.recycle()

        val cropped916 = manager.loadAndCropCoverBitmapSync(
            uriString = tempCoverFile.toURI().toString(),
            aspectRatio = CoverAspectRatio.RATIO_9_16
        )
        assertNotNull(cropped916)
        val ratio916 = cropped916!!.width.toFloat() / cropped916.height.toFloat()
        assertEquals(9f / 16f, ratio916, 0.02f)
        cropped916.recycle()

        val cropped169 = manager.loadAndCropCoverBitmapSync(
            uriString = tempCoverFile.toURI().toString(),
            aspectRatio = CoverAspectRatio.RATIO_16_9
        )
        assertNotNull(cropped169)
        val ratio169 = cropped169!!.width.toFloat() / cropped169.height.toFloat()
        assertEquals(16f / 9f, ratio169, 0.02f)
        cropped169.recycle()

        // Build multi-page book with Dedication, Preface, and a long Chapter 1 (spanning multiple pages) + Chapter 2
        val longChapter1 = (1..85).joinToString("\n") { line ->
            "দীর্ঘ কবিতা চরণ ${User.toBengaliDigits(line.toLong())}: বাংলার মাটি বাংলার জল বাংলার বায়ু বাংলার ফল পুণ্য হউক হে ভগবান।"
        }
        val shortChapter2 = "দ্বিতীয় অধ্যায়ের সংক্ষিপ্ত গল্প: শ্রাবণের মেঘলা দুপুরে ইচ্ছেঘুড়ি উড়ে চলে দূর দিগন্তে।"

        val req = PdfBookBuildRequest(
            bookTitle = "বহু-পৃষ্ঠার পূর্ণাঙ্গ সাহিত্য সংকলন",
            subtitle = "কবিতা ও গদ্য",
            authorName = "রবীন্দ্রনাথ ঠাকুর",
            dedication = "বাংলার সকল সাহিত্যপ্রেমী পাঠকের করকমলে",
            preface = "এই সংকলনে দীর্ঘ ও সংক্ষিপ্ত উভয় ধরনের রচনা সন্নিবেশিত হয়েছে।",
            chapters = listOf(
                PdfBookChapterInput(id = "c1", title = "প্রথম দীর্ঘ অধ্যায়", content = longChapter1, category = "কবিতা"),
                PdfBookChapterInput(id = "c2", title = "দ্বিতীয় সংক্ষিপ্ত অধ্যায়", content = shortChapter2, category = "গল্প")
            ),
            coverImageUriString = tempCoverFile.toURI().toString(),
            coverAspectRatio = CoverAspectRatio.RATIO_16_9,
            selectedFont = BengaliFont.NOTO_SERIF
        )

        val buildRes = manager.buildPdfBookSync(user = null, request = req, nowMillis = nowMillis)
        assertTrue(buildRes.isSuccess)
        val result = buildRes.getOrThrow()

        // Front matter = Cover(1) + Title(2) + Dedication(3) + Preface(4) + TOC(5) -> Chapter 1 starts at page 6!
        assertEquals(2, result.tocEntries.size)
        assertEquals(6, result.tocEntries[0].startPageNumber)
        // Since Chapter 1 has 85 lines, it spans multiple pages, so Chapter 2 must start strictly after page 7
        assertTrue(
            "Chapter 2 must start after multi-page Chapter 1 (actual=${result.tocEntries[1].startPageNumber})",
            result.tocEntries[1].startPageNumber >= 8
        )
        assertTrue(result.totalPages >= result.tocEntries[1].startPageNumber)

        // Verify PDF file header starts with %PDF-
        val headerBytes = result.pdfFile.inputStream().use { inp ->
            val buf = ByteArray(8)
            val read = inp.read(buf)
            String(buf, 0, read)
        }
        assertTrue("Output file must be a valid PDF", headerBytes.startsWith("%PDF-"))

        // Verify FileProvider Share Intent creation
        val shareRes = manager.createSharePdfIntent(
            pdfFile = result.pdfFile,
            bookTitle = req.bookTitle,
            authorName = req.authorName
        )
        assertTrue("FileProvider share intent should succeed", shareRes.isSuccess)
    }

    @Test
    fun `empty chapters list returns graceful failure`() {
        val req = PdfBookBuildRequest(
            bookTitle = "ফাঁকা বই",
            authorName = "লেখক",
            chapters = emptyList()
        )
        val res = manager.buildPdfBookSync(user = null, request = req, nowMillis = nowMillis)
        assertTrue(res.isFailure)
        assertNull(res.getOrNull())
    }

    @Test
    fun `all 5 bundled Bengali fonts have valid SFNT tables and load without crashing in UI or PDF builder`() {
        val hashes = mutableSetOf<String>()
        BengaliFont.entries.forEach { font ->
            // 1. Verify raw resource stream SFNT table integrity (no truncated tables)
            val bytes = context.resources.openRawResource(font.fontResId).use { it.readBytes() }
            assertTrue("Font ${font.id} must be non-empty", bytes.size > 1024)
            val buf = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
            val sfntVersion = buf.int
            assertTrue("Font ${font.id} must have TrueType 0x00010000 header", sfntVersion == 0x00010000)
            val numTables = buf.short.toInt() and 0xFFFF
            assertTrue("Font ${font.id} must have >= 10 SFNT tables", numTables >= 10)
            buf.position(12)
            for (i in 0 until numTables) {
                val tagBytes = ByteArray(4)
                buf.get(tagBytes)
                val tag = String(tagBytes, Charsets.US_ASCII)
                buf.int // checksum
                val offset = buf.int.toLong() and 0xFFFFFFFFL
                val length = buf.int.toLong() and 0xFFFFFFFFL
                assertTrue(
                    "Font ${font.id} table '$tag' out of bounds: offset=$offset + length=$length > size=${bytes.size}",
                    offset + length <= bytes.size.toLong()
                )
            }

            // 2. Verify SHA-256 uniqueness across all 5 fonts
            val sha256 = java.security.MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
            assertTrue("Font ${font.id} must not be a duplicate binary", hashes.add(sha256))

            // 3. Verify ResourcesCompat.getFont, manager.loadTypeface, and Compose FontFamily
            val typeface = androidx.core.content.res.ResourcesCompat.getFont(context, font.fontResId)
            assertNotNull("ResourcesCompat.getFont must succeed for ${font.id}", typeface)
            assertNotNull("manager.loadTypeface must succeed for ${font.id}", manager.loadTypeface(font))
            assertNotNull("font.asFontFamily() must succeed for ${font.id}", font.asFontFamily())

            // 4. Verify PDF build succeeds with this font selected
            val buildRes = manager.buildPdfBookSync(
                user = null,
                request = PdfBookBuildRequest(
                    bookTitle = "ফন্ট পরীক্ষা - ${font.displayName}",
                    authorName = "পরীক্ষক",
                    chapters = sampleChapters(1, linesPerChapter = 2),
                    selectedFont = font
                ),
                nowMillis = nowMillis
            )
            assertTrue("PDF build must succeed with font ${font.id}", buildRes.isSuccess)
        }
        assertEquals(5, hashes.size)
    }
}

