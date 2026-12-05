package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoiceFinancialCalculator
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentMethod
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoicePdfTemplate
import com.example.data.model.InvoiceSortOption
import com.example.data.model.InvoiceStatus
import com.example.data.model.InvoiceSyncStatus
import com.example.data.model.User
import com.example.data.repository.InvoiceFilterCriteria
import com.example.data.repository.InvoiceRepository
import com.example.data.repository.InvoiceSaveInput
import com.example.service.InvoicePdfGenerator
import com.example.util.BengaliAmountInWords
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InvoiceMakerVerificationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: InvoiceRepository
    private lateinit var pdfGenerator: InvoicePdfGenerator

    private val memberA = User(
        id = "uid_member_a",
        email = "member.a@sahityer.org",
        name = "অরুণ কুমার সেন",
        role = User.ROLE_USER
    )

    private val memberB = User(
        id = "uid_member_b",
        email = "member.b@sahityer.org",
        name = "সুমি রায়",
        role = User.ROLE_WRITER
    )

    private val adminUser = User(
        id = "uid_admin_1",
        email = User.PRIMARY_SUPER_ADMIN_EMAIL,
        name = "বি. এইচ. মণ্ডল",
        role = User.ROLE_ADMIN,
        isSuperAdmin = true
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = context.getSharedPreferences("test_invoice_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)
        repository = InvoiceRepository(
            invoiceDao = db.invoiceDao(),
            adminActionDao = db.adminActionDao(),
            context = context,
            prefs = prefs,
            firestoreProvider = { null } // Pure offline unit test mode
        )
        pdfGenerator = InvoicePdfGenerator(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // =========================================================================
    // 1. FINANCIAL CALCULATION & BIGDECIMAL / PAISA ARITHMETIC TESTS
    // =========================================================================

    @Test
    fun test01_financialCalculatorPrecisionAndEdgeCases() {
        // Fractional qty 2.5 x ₹120.50 = ₹301.25 (30125 paisa) + extra ₹50 (5000) + tax ₹18.75 (1875) - discount ₹20 (2000) = ₹350.00 (35000)
        val items = listOf(
            InvoiceLineItem(title = "সাহিত্য সংকলন", quantity = "2.5", unit = "কপি", unitPricePaisa = 12050L),
            InvoiceLineItem(title = "বুকমার্ক সেট", quantity = "3", unit = "টি", unitPricePaisa = 3333L) // 9999 paisa
        )
        val res = InvoiceFinancialCalculator.calculate(
            items = items,
            rawDiscountPaisa = 2000L,
            rawExtraChargesPaisa = 5000L,
            rawTaxPaisa = 1875L,
            rawPaidAmountPaisa = 25000L
        )
        // Subtotal = 30125 + 9999 = 40124
        assertEquals(40124L, res.subtotalPaisa)
        // Gross = 40124 + 5000 + 1875 = 46999; Discount = 2000 -> Grand = 44999 paisa
        assertEquals(44999L, res.grandTotalPaisa)
        assertEquals(25000L, res.paidAmountPaisa)
        assertEquals(19999L, res.dueAmountPaisa)
        assertEquals(InvoicePaymentStatus.PARTIAL, res.paymentStatus)

        // Discount greater than gross must clamp cleanly without negative Grand Total
        val overDiscount = InvoiceFinancialCalculator.calculate(
            items = listOf(InvoiceLineItem(title = "পণ্য", quantity = "1", unitPricePaisa = 10000L)),
            rawDiscountPaisa = 99999L,
            rawPaidAmountPaisa = 0L
        )
        assertEquals(10000L, overDiscount.discountPaisa)
        assertEquals(0L, overDiscount.grandTotalPaisa)
        assertEquals(0L, overDiscount.dueAmountPaisa)
        assertEquals(InvoicePaymentStatus.UNPAID, overDiscount.paymentStatus)

        // Zero value invoice treated as paid when configured
        val zeroPaid = InvoiceFinancialCalculator.calculate(
            items = emptyList(),
            treatZeroGrandTotalAsPaid = true
        )
        assertEquals(0L, zeroPaid.grandTotalPaisa)
        assertEquals(InvoicePaymentStatus.PAID, zeroPaid.paymentStatus)

        // Full payment check
        val paidFull = InvoiceFinancialCalculator.calculate(
            items = listOf(InvoiceLineItem(title = "সদস্যপদ ফি", quantity = "1", unitPricePaisa = 35000L)),
            rawPaidAmountPaisa = 35000L
        )
        assertEquals(35000L, paidFull.grandTotalPaisa)
        assertEquals(0L, paidFull.dueAmountPaisa)
        assertEquals(InvoicePaymentStatus.PAID, paidFull.paymentStatus)

        // Parse decimal string accurately using BigDecimal without IEEE-754 drift (19.99)
        assertEquals(1999L, BengaliAmountInWords.parseRupeesToPaisaOrNull("19.99"))
        assertEquals(0L, BengaliAmountInWords.parseRupeesToPaisaOrNull("0"))
    }

    // =========================================================================
    // 2. BENGALI AMOUNT-IN-WORDS EXACT CONVERSION TESTS
    // =========================================================================

    @Test
    fun test02_bengaliAmountInWordsIndianNumbering() {
        assertEquals("শূন্য টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(0L))
        assertEquals("পঞ্চাশ পয়সা মাত্র।", BengaliAmountInWords.convertFromPaisa(50L))
        assertEquals("তিনশো পঞ্চাশ টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(35000L))
        assertEquals("সাতশো নিরানব্বই টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(79900L))
        assertEquals("এক হাজার দুইশো পঞ্চাশ টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(125000L))
        assertEquals("দশ হাজার টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(1000000L))
        assertEquals("এক লক্ষ পঁচিশ হাজার টাকা মাত্র।", BengaliAmountInWords.convertFromPaisa(12500000L))
        assertEquals(
            "এক কোটি পাঁচ লক্ষ চল্লিশ হাজার পঁচিশ টাকা এবং পঁচাত্তর পয়সা মাত্র।",
            BengaliAmountInWords.convertFromBigDecimal(BigDecimal("10540025.75"))
        )
    }

    // =========================================================================
    // 3. A4 PDF TEMPLATES, BENGALI UNICODE, MULTI-PAGE & SEAL TESTS
    // =========================================================================

    @Test
    fun test03_allThreeTemplatesA4AndIdentitySeals() {
        for (tpl in InvoicePdfTemplate.entries) {
            val inv = InvoiceEntity(
                invoiceId = "inv_tpl_${tpl.id}",
                invoiceNumber = "ICC-2026-0001",
                creatorUid = memberA.id,
                creatorName = memberA.name,
                creatorEmail = memberA.email,
                invoiceClassification = if (tpl == InvoicePdfTemplate.ELEGANT_GOLD) {
                    InvoiceClassification.OFFICIAL_ORGANIZATION.id
                } else {
                    InvoiceClassification.MEMBER_GENERATED.id
                },
                isOfficialOrganizationInvoice = tpl == InvoicePdfTemplate.ELEGANT_GOLD,
                organizationInvoiceApproved = tpl == InvoicePdfTemplate.ELEGANT_GOLD,
                approvedByAdminUid = if (tpl == InvoicePdfTemplate.ELEGANT_GOLD) adminUser.id else "",
                approvedByAdminEmail = if (tpl == InvoicePdfTemplate.ELEGANT_GOLD) adminUser.email else "",
                category = InvoiceCategory.BOOK_SALES_OTHER.id,
                status = InvoiceStatus.ISSUED.id,
                paymentStatus = InvoicePaymentStatus.PARTIAL.id,
                paymentMethod = InvoicePaymentMethod.UPI.id,
                templateId = tpl.id,
                customerName = "রবীন্দ্রনাথ সেনগুপ্ত (Mixed English-বাংলা)",
                customerPhone = "01711000000",
                customerAddress = "পলাশী, নদীয়া, পশ্চিমবঙ্গ - ৭৪১১৫৬",
                lineItemsJson = InvoiceLineItem.listToJsonString(
                    listOf(
                        InvoiceLineItem(title = "বিজ্ঞান ও প্রযুক্তি সংকলন (ক্ষ/জ্ঞ/শ্র/দ্ধ)", quantity = "2", unit = "খণ্ড", unitPricePaisa = 62500L)
                    )
                ),
                subtotalPaisa = 125000L,
                grandTotalPaisa = 125000L,
                paidAmountPaisa = 50000L,
                dueAmountPaisa = 75000L,
                amountInWordsBn = BengaliAmountInWords.convertFromPaisa(125000L),
                notes = "ডাকযোগে পাঠানো হয়েছে।"
            )

            val res = pdfGenerator.generateInvoicePdf(inv)
            assertTrue("Template ${tpl.id} failed: ${res.exceptionOrNull()}", res.isSuccess)
            val pdfResult = res.getOrThrow()
            assertTrue(pdfResult.pdfFile.exists())
            assertTrue(pdfResult.pdfFile.length() > 1000L)
            assertEquals(1, pdfResult.pageCount)
            assertEquals(1, pdfResult.renderedPages.size)
            // Exact A4 at 2.0x render scale -> 1190 x 1684 px
            assertEquals(InvoicePdfGenerator.A4_WIDTH_PT * 2, pdfResult.renderedPages[0].width)
            assertEquals(InvoicePdfGenerator.A4_HEIGHT_PT * 2, pdfResult.renderedPages[0].height)

            val manifestAll = pdfResult.pageTextManifest.joinToString("\n")
            assertTrue(manifestAll.contains("ICC-2026-0001"))
            assertTrue(manifestAll.contains("এক হাজার দুইশো পঞ্চাশ টাকা মাত্র।"))
            assertTrue(manifestAll.contains("পৃষ্ঠা ১ / ১"))
            if (tpl == InvoicePdfTemplate.ELEGANT_GOLD) {
                assertTrue(manifestAll.contains("OFFICIAL ORGANIZATION INVOICE"))
            } else {
                assertTrue(manifestAll.contains("MEMBER GENERATED INVOICE"))
            }
        }
    }

    @Test
    fun test04_multiPagePaginationAndCancelledStamp() {
        val manyItems = (1..28).map { i ->
            InvoiceLineItem(
                title = "সাংস্কৃতিক অনুষ্ঠান ও বই বিক্রয় আইটেম #$i",
                description = "বাংলা বর্ণনা ও মিক্সড টেক্সট Item Detail Row $i",
                quantity = "1",
                unit = "টি",
                unitPricePaisa = 10000L
            )
        }
        val totals = InvoiceFinancialCalculator.calculate(manyItems, rawPaidAmountPaisa = 100000L)
        val inv = InvoiceEntity(
            invoiceId = "inv_multipage_28",
            invoiceNumber = "ICC-2026-0099",
            creatorUid = adminUser.id,
            creatorName = adminUser.name,
            creatorEmail = adminUser.email,
            category = InvoiceCategory.EVENTS_PICNIC.id,
            status = InvoiceStatus.CANCELLED.id,
            cancelReason = "সদস্যের অনুরোধে অনুষ্ঠান বুকিং বাতিল করা হয়েছে।",
            paymentStatus = totals.paymentStatus.id,
            customerName = "অনুষ্ঠান কমিটি",
            lineItemsJson = InvoiceLineItem.listToJsonString(manyItems),
            subtotalPaisa = totals.subtotalPaisa,
            grandTotalPaisa = totals.grandTotalPaisa,
            paidAmountPaisa = totals.paidAmountPaisa,
            dueAmountPaisa = totals.dueAmountPaisa,
            amountInWordsBn = totals.amountInWordsBn
        )

        val pdfRes = pdfGenerator.generateInvoicePdf(inv).getOrThrow()
        assertTrue("28 items must paginate to >= 2 A4 pages", pdfRes.pageCount >= 2)
        assertEquals(pdfRes.pageCount, pdfRes.renderedPages.size)
        val fullManifest = pdfRes.pageTextManifest.joinToString("\n")
        for (i in 1..28) {
            assertTrue("Missing item #$i in PDF manifest", fullManifest.contains("আইটেম #$i"))
        }
        assertTrue(fullManifest.contains(inv.cancelReason))
        val bnTotal = BengaliAmountInWords.toBengaliDigits(pdfRes.pageCount.toLong())
        assertTrue(pdfRes.pageTextManifest.first().contains("পৃষ্ঠা ১ / $bnTotal"))
        assertTrue(pdfRes.pageTextManifest.last().contains("পৃষ্ঠা $bnTotal / $bnTotal"))
    }

    // =========================================================================
    // 4. NON-DESTRUCTIVE ROOM MIGRATION v10 -> v11 & PERSISTENCE TESTS
    // =========================================================================

    @Test
    fun test05_nonDestructiveMigrationV10ToV11PreservesExistingData() {
        val dbFile = File(context.cacheDir, "migration_test_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        // Create authentic v10 database schema & insert existing users/payments/writings
        val rawV10 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawV10.execSQL(
            "CREATE TABLE IF NOT EXISTS `writings` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `content` TEXT NOT NULL, `authorName` TEXT NOT NULL, `authorEmail` TEXT NOT NULL, `authorPhone` TEXT NOT NULL, `authorLocation` TEXT NOT NULL, `authorBio` TEXT NOT NULL, `authorPhotoUrl` TEXT NOT NULL, `coverPhotoUrl` TEXT NOT NULL, `status` TEXT NOT NULL, `submitDate` INTEGER NOT NULL, `approvalDate` INTEGER, `reviewNotes` TEXT NOT NULL, `views` INTEGER NOT NULL, `likes` INTEGER NOT NULL, `isFeatured` INTEGER NOT NULL, `isTrending` INTEGER NOT NULL, `isBookmarked` INTEGER NOT NULL, `isOfflineSaved` INTEGER NOT NULL, `transactionId` TEXT NOT NULL, `paymentScreenshotUrl` TEXT NOT NULL, `paymentAmount` REAL NOT NULL, `authorId` TEXT NOT NULL, `commentCount` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        rawV10.execSQL(
            "CREATE TABLE IF NOT EXISTS `users` (`id` TEXT NOT NULL, `email` TEXT NOT NULL, `name` TEXT NOT NULL, `penName` TEXT NOT NULL, `role` TEXT NOT NULL, `phone` TEXT NOT NULL, `bio` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `profileImageBase64` TEXT NOT NULL, `location` TEXT NOT NULL, `address` TEXT NOT NULL, `district` TEXT NOT NULL, `state` TEXT NOT NULL, `country` TEXT NOT NULL, `writerBio` TEXT NOT NULL, `aboutMe` TEXT NOT NULL, `isSuperAdmin` INTEGER NOT NULL, `isDisabled` INTEGER NOT NULL, `isVerifiedMember` INTEGER NOT NULL, `subscriptionValidUntil` INTEGER NOT NULL, `hasPaidRegistration` INTEGER NOT NULL, `lastVoluntaryPaymentDate` INTEGER, `activePlanId` TEXT NOT NULL, `activePlanName` TEXT NOT NULL, `membershipStartAt` INTEGER NOT NULL, `membershipExpiresAt` INTEGER NOT NULL, `activePaymentId` TEXT NOT NULL, `membershipStatus` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        rawV10.execSQL(
            "CREATE TABLE IF NOT EXISTS `payments` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `userName` TEXT NOT NULL, `userEmail` TEXT NOT NULL, `userPhone` TEXT NOT NULL, `amount` REAL NOT NULL, `date` INTEGER NOT NULL, `utrRef` TEXT NOT NULL, `note` TEXT NOT NULL, `screenshotUrl` TEXT NOT NULL, `writingId` TEXT NOT NULL, `paymentType` TEXT NOT NULL, `status` TEXT NOT NULL, `senderName` TEXT NOT NULL, `senderMobileOrUpi` TEXT NOT NULL, `isThirdPartyPayment` INTEGER NOT NULL, `paymentDate` TEXT NOT NULL, `paymentTime` TEXT NOT NULL, `adminMessage` TEXT NOT NULL, `verificationDate` INTEGER, `verifiedByAdminId` TEXT, `planId` TEXT NOT NULL, `planName` TEXT NOT NULL, `planDurationMonths` INTEGER NOT NULL, `planDurationDays` INTEGER NOT NULL, `membershipStartAt` INTEGER NOT NULL, `membershipExpiresAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `notifications` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `title` TEXT NOT NULL, `message` TEXT NOT NULL, `date` INTEGER NOT NULL, `isRead` INTEGER NOT NULL, `writingId` TEXT, PRIMARY KEY(`id`))")
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `app_banners` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `date` INTEGER NOT NULL, `expiresAt` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `createdBy` TEXT NOT NULL, PRIMARY KEY(`id`))")
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `admin_actions` (`id` TEXT NOT NULL, `adminUid` TEXT NOT NULL, `adminEmail` TEXT NOT NULL, `actionType` TEXT NOT NULL, `targetId` TEXT NOT NULL, `targetType` TEXT NOT NULL, `details` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `featured_authors` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `shortBio` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `displayOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `featured_literature` (`id` TEXT NOT NULL, `authorId` TEXT NOT NULL, `authorName` TEXT NOT NULL, `title` TEXT NOT NULL, `type` TEXT NOT NULL, `content` TEXT NOT NULL, `excerpt` TEXT NOT NULL, `coverImageUrl` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `displayOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        rawV10.execSQL("CREATE TABLE IF NOT EXISTS `membership_plans` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `price` REAL NOT NULL, `durationMonths` INTEGER NOT NULL, `durationDays` INTEGER NOT NULL, `description` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `isAvailable` INTEGER NOT NULL, `displayOrder` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")

        rawV10.execSQL(
            "INSERT INTO users (id, email, name, penName, role, phone, bio, photoUrl, profileImageBase64, location, address, district, state, country, writerBio, aboutMe, isSuperAdmin, isDisabled, isVerifiedMember, subscriptionValidUntil, hasPaidRegistration, lastVoluntaryPaymentDate, activePlanId, activePlanName, membershipStartAt, membershipExpiresAt, activePaymentId, membershipStatus, createdAt) " +
                "VALUES ('u_keep_1', 'baborhossain225@gmail.com', 'Babor', '', 'admin', '08609374806', '', '', '', '', '', '', '', 'India', '', '', 1, 0, 1, 999999999, 1, 1000, 'plan_annual', 'বার্ষিক', 1000, 999999999, 'pay_keep_1', 'active', 1000)"
        )
        rawV10.execSQL(
            "INSERT INTO payments (id, userId, userName, userEmail, userPhone, amount, date, utrRef, note, screenshotUrl, writingId, paymentType, status, senderName, senderMobileOrUpi, isThirdPartyPayment, paymentDate, paymentTime, adminMessage, verificationDate, verifiedByAdminId, planId, planName, planDurationMonths, planDurationDays, membershipStartAt, membershipExpiresAt) " +
                "VALUES ('pay_keep_1', 'u_keep_1', 'Babor', 'baborhossain225@gmail.com', '08609374806', 199.0, 1000, 'TXN123456', '', '', 'w_1', 'membership', 'verified', 'Babor', '08609374806', 0, '2026-01-01', '10:00', '', 1000, 'admin_1', 'plan_annual', 'বার্ষিক', 12, 365, 1000, 999999999)"
        )
        rawV10.execSQL(
            "INSERT INTO writings (id, title, category, content, authorName, authorEmail, authorPhone, authorLocation, authorBio, authorPhotoUrl, coverPhotoUrl, status, submitDate, approvalDate, reviewNotes, views, likes, isFeatured, isTrending, isBookmarked, isOfflineSaved, transactionId, paymentScreenshotUrl, paymentAmount, authorId, commentCount) " +
                "VALUES ('w_keep_1', 'ইচ্ছেঘুড়ি কবিতা', 'কবিতা', 'কবিতার লাইন', 'Babor', 'baborhossain225@gmail.com', '08609374806', 'Kolkata', '', '', '', 'approved', 1000, 1000, '', 10, 5, 0, 0, 0, 0, '', '', 0.0, 'u_keep_1', 0)"
        )
        rawV10.version = 10
        rawV10.close()

        // Migrate v10 -> v11 WITHOUT fallbackToDestructiveMigration so Room validates schema 1:1
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
            .addMigrations(AppDatabase.MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val preservedUser = migratedDb.userDao().getUserByIdDirect("u_keep_1")
            assertNotNull("Pre-existing user lost during migration!", preservedUser)
            assertEquals("baborhossain225@gmail.com", preservedUser?.email)

            val preservedPayment = migratedDb.paymentDao().getPaymentByIdDirect("pay_keep_1")
            assertNotNull("Pre-existing payment lost during migration!", preservedPayment)
            assertEquals("TXN123456", preservedPayment?.utrRef)

            val preservedWriting = migratedDb.writingDao().getWritingByIdDirect("w_keep_1")
            assertNotNull("Pre-existing writing lost during migration!", preservedWriting)
            assertEquals("ইচ্ছেঘুড়ি কবিতা", preservedWriting?.title)

            val migratedDao = migratedDb.invoiceDao()
            migratedDao.upsertInvoice(
                InvoiceEntity(
                    invoiceId = "inv_after_mig",
                    invoiceNumber = "ICC-2026-0001",
                    creatorUid = "u_keep_1",
                    customerName = "মাইগ্রেশন পরীক্ষা"
                )
            )
            assertNotNull(migratedDao.getInvoiceByIdDirect("inv_after_mig"))
        }

        migratedDb.close()
        dbFile.delete()
    }

    // =========================================================================
    // 5. LIFECYCLE, ACCESS CONTROL, SECURITY & ISOLATION TESTS
    // =========================================================================

    @Test
    fun test06_accessControlAndLifecycleEnforcement() = runBlocking {
        // 1. Unauthenticated guest blocked
        val guestRes = repository.saveOrIssueInvoice(
            InvoiceSaveInput(customerName = "Guest Attempt", items = listOf(InvoiceLineItem(title = "Test", unitPricePaisa = 1000L))),
            actor = null
        )
        assertTrue(guestRes.isFailure)
        assertTrue(guestRes.exceptionOrNull() is SecurityException)

        // 2. Normal member tries to escalate Official Organization Seal -> forced back to MEMBER_GENERATED!
        val draftRes = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.DONATIONS_INCOME,
                customerName = "দাতা সুভাষ বসু",
                items = listOf(InvoiceLineItem(title = "সাহিত্য অনুদান", quantity = "1", unitPricePaisa = 50000L)),
                markOfficialIfAdmin = true, // Spoofed by member!
                issueImmediately = false
            ),
            actor = memberA
        )
        assertTrue(draftRes.isSuccess)
        val savedDraft = draftRes.getOrThrow()
        assertEquals(InvoiceStatus.DRAFT, savedDraft.effectiveStatus())
        assertEquals(InvoiceClassification.MEMBER_GENERATED, savedDraft.effectiveClassification())
        assertFalse(savedDraft.isOfficialOrganizationInvoice)
        assertFalse(savedDraft.organizationInvoiceApproved)

        // 3. Another member (memberB) CANNOT read, edit, delete, or share memberA's invoice!
        val crossRead = repository.getInvoiceForActor(savedDraft.invoiceId, memberB)
        assertTrue(crossRead.exceptionOrNull() is SecurityException)
        val crossDelete = repository.deleteDraftInvoice(savedDraft.invoiceId, memberB)
        assertTrue(crossDelete.exceptionOrNull() is SecurityException)
        val crossApprove = repository.approveOfficialOrganizationInvoice(savedDraft.invoiceId, memberB)
        assertTrue(crossApprove.exceptionOrNull() is SecurityException)

        val pdfA = pdfGenerator.generateInvoicePdf(savedDraft).getOrThrow()
        val crossShare = pdfGenerator.createShareInvoiceIntent(savedDraft, pdfA.pdfFile, memberB)
        assertTrue(crossShare.exceptionOrNull() is SecurityException)

        // 4. MemberA issues draft -> ISSUED invoices CANNOT be silently edited or hard-deleted!
        val issued = repository.issueDraftInvoice(savedDraft.invoiceId, memberA).getOrThrow()
        assertEquals(InvoiceStatus.ISSUED, issued.effectiveStatus())

        val silentEditAttempt = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = issued.invoiceId,
                customerName = "Tampered",
                items = listOf(InvoiceLineItem(title = "X", unitPricePaisa = 100L))
            ),
            actor = memberA
        )
        assertTrue(silentEditAttempt.isFailure)

        val deleteIssuedAttempt = repository.deleteDraftInvoice(issued.invoiceId, memberA)
        assertTrue(deleteIssuedAttempt.isFailure)
        assertNotNull(db.invoiceDao().getInvoiceByIdDirect(issued.invoiceId))

        // 5. Partial payment update on Issued invoice works accurately
        val afterPay = repository.recordPaymentOnIssuedInvoice(
            invoiceId = issued.invoiceId,
            additionalPaymentPaisa = 20000L,
            paymentMethod = InvoicePaymentMethod.UPI,
            transactionReference = "UPI_INV_001",
            actor = memberA
        ).getOrThrow()
        assertEquals(20000L, afterPay.paidAmountPaisa)
        assertEquals(30000L, afterPay.dueAmountPaisa)
        assertEquals(InvoicePaymentStatus.PARTIAL, afterPay.effectivePaymentStatus())

        // 6. Admin approves Official Organization Seal -> upgrades classification & logs AdminAction
        val official = repository.approveOfficialOrganizationInvoice(issued.invoiceId, adminUser).getOrThrow()
        assertEquals(InvoiceClassification.OFFICIAL_ORGANIZATION, official.effectiveClassification())
        assertTrue(official.isOfficialOrganizationInvoice)
        assertEquals(adminUser.id, official.approvedByAdminUid)

        // 7. Cancellation requires mandatory reason; retains record forever
        val badCancel = repository.cancelInvoice(official.invoiceId, " ", adminUser)
        assertTrue(badCancel.isFailure)
        val cancelled = repository.cancelInvoice(official.invoiceId, "ডুপ্লিকেট এন্ট্রি বাতিল", adminUser).getOrThrow()
        assertEquals(InvoiceStatus.CANCELLED, cancelled.effectiveStatus())
        assertTrue(repository.deleteDraftInvoice(cancelled.invoiceId, adminUser).isFailure)

        // 8. Existing `payments` table strictly untouched
        assertEquals(null, db.paymentDao().getPaymentByIdDirect("UPI_INV_001"))
    }

    @Test
    fun test07_revisionCollisionAndFinancialSummary() = runBlocking {
        val inv1 = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.ADVERTISEMENT_SPONSORSHIP,
                customerName = "প্রথম স্পনসর",
                items = listOf(InvoiceLineItem(title = "ম্যাগাজিন বিজ্ঞাপন", quantity = "1", unitPricePaisa = 100000L)),
                paidAmountPaisa = 100000L,
                issueImmediately = true
            ),
            actor = memberA
        ).getOrThrow()

        // Create auditable revision draft linked cleanly via supersedesInvoiceId
        val revDraft = repository.createAuditableRevisionDraft(inv1.invoiceId, memberA).getOrThrow()
        assertEquals(inv1.invoiceId, revDraft.supersedesInvoiceId)
        assertEquals(2, revDraft.revision)
        assertNotEquals(inv1.invoiceId, revDraft.invoiceId)
        assertNotEquals(inv1.invoiceNumber, revDraft.invoiceNumber)

        // Conflict resolution preserves both records & generates unique number
        val conflicted = revDraft.copy(
            invoiceNumber = inv1.invoiceNumber,
            syncStatus = InvoiceSyncStatus.CONFLICT.id
        )
        db.invoiceDao().upsertInvoice(conflicted)
        val resolved = repository.resolveNumberConflictWithNewNumber(conflicted.invoiceId, memberA).getOrThrow()
        assertNotEquals(inv1.invoiceNumber, resolved.invoiceNumber)
        assertNotNull(db.invoiceDao().getInvoiceByIdDirect(inv1.invoiceId))

        // Summary & search/filter verification
        val all = db.invoiceDao().getInvoicesForCreatorDirect(memberA.id)
        val summary = repository.computeSummary(all)
        assertEquals(2, summary.totalInvoicesCount)
        assertEquals(200000L, summary.totalInvoicedPaisa)

        val filtered = repository.filterAndSortInvoices(
            all,
            InvoiceFilterCriteria(
                searchQuery = "প্রথম",
                sortOption = InvoiceSortOption.HIGHEST_AMOUNT
            )
        )
        assertTrue(filtered.isNotEmpty())
    }

    @Test
    fun test08_firestoreRulesZeroTrustInvoiceRecordsPolicyCheck() {
        val rulesFile = File("../firestore.rules").takeIf { it.exists() } ?: File("firestore.rules")
        assertTrue("Root firestore.rules must exist", rulesFile.exists())
        val content = rulesFile.readText(Charsets.UTF_8)
        assertTrue("invoice_records rule must be present after explicit user approval", content.contains("match /invoice_records/{invoiceId}"))
        assertTrue("Read must be restricted to creator or admin", content.contains("resource.data.creatorUid == request.auth.uid || isAdmin()"))
        assertTrue("Member creation must forbid Official Seal escalation", content.contains("request.resource.data.invoiceClassification == 'member_generated'"))
        assertTrue("Hard delete must be restricted strictly to draft status", content.contains("resource.data.status == 'draft'"))
    }

    // =========================================================================
    // 6. DUAL WORKFLOW (DIRECT ISSUE + ADMIN APPROVAL) VERIFICATION TESTS
    // =========================================================================

    @Test
    fun test09_dualWorkflowDirectIssueAndAdminApprovalHappyPath() = runBlocking {
        // 1. Workflow A — Direct Issue: Member directly issues invoice -> ISSUED + PDF + locked financial fields
        val directIssued = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.BOOK_SALES_OTHER,
                customerName = "সরাসরি গ্রাহক",
                items = listOf(InvoiceLineItem(title = "কাব্যগ্রন্থ", quantity = "2", unitPricePaisa = 25000L)),
                paidAmountPaisa = 50000L,
                issueImmediately = true,
                submitForApproval = false
            ),
            actor = memberA
        ).getOrThrow()

        assertEquals(InvoiceStatus.ISSUED, directIssued.effectiveStatus())
        assertEquals(50000L, directIssued.grandTotalPaisa)
        assertEquals(InvoiceClassification.MEMBER_GENERATED, directIssued.effectiveClassification())
        val pdfRes = pdfGenerator.generateInvoicePdf(directIssued)
        assertTrue("PDF generation must succeed for Direct Issue invoice", pdfRes.isSuccess)
        assertTrue("Direct edit on ISSUED must be blocked", repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = directIssued.invoiceId,
                customerName = "Tampered",
                items = listOf(InvoiceLineItem(title = "Hack", unitPricePaisa = 100L))
            ),
            actor = memberA
        ).isFailure)
        assertTrue("Hard delete on ISSUED must be blocked", repository.deleteDraftInvoice(directIssued.invoiceId, memberA).isFailure)

        // 2. Workflow B — Admin Approval: Member submits -> PENDING
        val pendingInv = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.EVENTS_PICNIC,
                customerName = "বনভোজন অংশগ্রহণকারী",
                items = listOf(InvoiceLineItem(title = "বনভোজন ফি", quantity = "1", unitPricePaisa = 75000L)),
                submitForApproval = true,
                issueImmediately = false
            ),
            actor = memberA
        ).getOrThrow()

        assertEquals(InvoiceStatus.PENDING, pendingInv.effectiveStatus())
        assertFalse(pendingInv.isOfficialOrganizationInvoice)

        // Member CANNOT self-approve, edit while PENDING, or hard-delete PENDING
        val memberSelfApprove = repository.approvePendingInvoice(pendingInv.invoiceId, grantOfficialSeal = false, actor = memberA)
        assertTrue(memberSelfApprove.exceptionOrNull() is SecurityException)
        val editWhilePending = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = pendingInv.invoiceId,
                customerName = "Sneaky Edit",
                items = listOf(InvoiceLineItem(title = "X", unitPricePaisa = 100L))
            ),
            actor = memberA
        )
        assertTrue(editWhilePending.isFailure)
        assertTrue(repository.deleteDraftInvoice(pendingInv.invoiceId, memberA).isFailure)

        // Admin approves PENDING -> ISSUED + AdminAction + Workflow History recorded
        val approved = repository.approvePendingInvoice(
            invoiceId = pendingInv.invoiceId,
            grantOfficialSeal = true,
            actor = adminUser
        ).getOrThrow()
        assertEquals(InvoiceStatus.ISSUED, approved.effectiveStatus())
        assertEquals(InvoiceClassification.OFFICIAL_ORGANIZATION, approved.effectiveClassification())
        assertEquals(adminUser.id, approved.approvedByAdminUid)

        val history = repository.getWorkflowHistory(approved.invoiceId)
        assertTrue(history.any { it.action == "SUBMIT_APPROVAL" })
        assertTrue(history.any { it.action == "APPROVE" })

        val actions = db.adminActionDao().getActionsForTargetDirect(approved.invoiceId, "invoice")
        assertTrue(actions.any { it.actionType == "approve_invoice" })
    }

    @Test
    fun test10_dualWorkflowRejectReadOnlyAndRevenueExclusion() = runBlocking {
        val pendingInv = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.ADVERTISEMENT_SPONSORSHIP,
                customerName = "অসম্পূর্ণ স্পনসর",
                items = listOf(InvoiceLineItem(title = "ব্যানার", quantity = "1", unitPricePaisa = 120000L)),
                submitForApproval = true
            ),
            actor = memberA
        ).getOrThrow()
        assertEquals(InvoiceStatus.PENDING, pendingInv.effectiveStatus())

        // Non-admin reject blocked
        assertTrue(repository.rejectPendingInvoice(pendingInv.invoiceId, "অবৈধ চেষ্টা", memberB).exceptionOrNull() is SecurityException)

        // Blank reason blocked
        assertTrue(repository.rejectPendingInvoice(pendingInv.invoiceId, "  ", adminUser).isFailure)

        // Admin rejects with valid reason -> REJECTED
        val rejected = repository.rejectPendingInvoice(
            invoiceId = pendingInv.invoiceId,
            rejectReason = "বিজ্ঞাপনের মূল্য তালিকা অনুযায়ী সঠিক নয়",
            actor = adminUser
        ).getOrThrow()
        assertEquals(InvoiceStatus.REJECTED, rejected.effectiveStatus())

        // Permanently Read-only: direct edit, cancel, payment, and hard delete ALL blocked
        assertTrue(repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = rejected.invoiceId,
                customerName = "Changed",
                items = listOf(InvoiceLineItem(title = "Changed", unitPricePaisa = 500L))
            ),
            actor = memberA
        ).isFailure)
        assertTrue(repository.cancelInvoice(rejected.invoiceId, "বাতিল চেষ্টা", adminUser).isFailure)
        assertTrue(repository.recordPaymentOnIssuedInvoice(rejected.invoiceId, 1000L, InvoicePaymentMethod.CASH, "", adminUser).isFailure)
        assertTrue(repository.deleteDraftInvoice(rejected.invoiceId, adminUser).isFailure)
        assertNotNull(db.invoiceDao().getInvoiceByIdDirect(rejected.invoiceId))

        // Excluded from active revenue totals, counted in rejectedCount
        val summary = repository.computeSummary(listOf(rejected))
        assertEquals(1, summary.totalInvoicesCount)
        assertEquals(1, summary.rejectedCount)
        assertEquals(0L, summary.totalInvoicedPaisa)
        assertEquals(0L, summary.totalDuePaisa)

        // Rejection reason & AdminAction preserved in history
        val history = repository.getWorkflowHistory(rejected.invoiceId)
        assertTrue(history.any { it.action == "REJECT" && it.reason.contains("সঠিক নয়") })
        val adminLogs = db.adminActionDao().getActionsForTargetDirect(rejected.invoiceId, "invoice")
        assertTrue(adminLogs.any { it.actionType == "reject_invoice" })
    }

    @Test
    fun test11_dualWorkflowRevisionRequiredResubmitAndHistory() = runBlocking {
        // 1. Member creates Draft -> submits for Admin approval -> PENDING
        val draft = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                category = InvoiceCategory.DONATIONS_INCOME,
                customerName = "অনুদান দাতা",
                items = listOf(InvoiceLineItem(title = "সাহিত্য তহবিল", quantity = "1", unitPricePaisa = 30000L)),
                issueImmediately = false,
                submitForApproval = false
            ),
            actor = memberA
        ).getOrThrow()
        assertEquals(InvoiceStatus.DRAFT, draft.effectiveStatus())

        val submitted = repository.submitInvoiceForApproval(draft.invoiceId, memberA).getOrThrow()
        assertEquals(InvoiceStatus.PENDING, submitted.effectiveStatus())

        // 2. Admin requests revision (reason mandatory) -> REVISION_REQUIRED
        assertTrue(repository.requestInvoiceRevision(submitted.invoiceId, "", adminUser).isFailure)
        val revRequired = repository.requestInvoiceRevision(
            invoiceId = submitted.invoiceId,
            revisionReason = "দাতার মোবাইল নম্বর ও সঠিক পরিমাণ ৫০,০০০ পয়সা যুক্ত করুন",
            actor = adminUser
        ).getOrThrow()
        assertEquals(InvoiceStatus.REVISION_REQUIRED, revRequired.effectiveStatus())

        // Hard delete blocked on REVISION_REQUIRED; Member cannot bypass directly to ISSUED
        assertTrue(repository.deleteDraftInvoice(revRequired.invoiceId, memberA).isFailure)
        val bypassDirect = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = revRequired.invoiceId,
                customerName = "অনুদান দাতা",
                customerPhone = "9876543210",
                items = listOf(InvoiceLineItem(title = "সাহিত্য তহবিল", quantity = "1", unitPricePaisa = 50000L)),
                issueImmediately = true,
                submitForApproval = false
            ),
            actor = memberA
        )
        assertTrue("Member must NOT bypass Admin approval on REVISION_REQUIRED", bypassDirect.isFailure)

        // 3. Member edits and resubmits -> PENDING (revision incremented)
        val resubmitted = repository.saveOrIssueInvoice(
            InvoiceSaveInput(
                existingInvoiceId = revRequired.invoiceId,
                category = InvoiceCategory.DONATIONS_INCOME,
                customerName = "অনুদান দাতা",
                customerPhone = "9876543210",
                items = listOf(InvoiceLineItem(title = "সাহিত্য তহবিল", quantity = "1", unitPricePaisa = 50000L)),
                submitForApproval = true
            ),
            actor = memberA
        ).getOrThrow()
        assertEquals(InvoiceStatus.PENDING, resubmitted.effectiveStatus())
        assertEquals(2, resubmitted.revision)
        assertEquals(50000L, resubmitted.grandTotalPaisa)

        // 4. Admin approves revised submission -> ISSUED
        val finalIssued = repository.approvePendingInvoice(resubmitted.invoiceId, grantOfficialSeal = false, actor = adminUser).getOrThrow()
        assertEquals(InvoiceStatus.ISSUED, finalIssued.effectiveStatus())

        // Full workflow history preserved chronologically
        val history = repository.getWorkflowHistory(finalIssued.invoiceId)
        val actionsSet = history.map { it.action }.toSet()
        assertTrue(actionsSet.contains("SUBMIT_APPROVAL"))
        assertTrue(actionsSet.contains("REVISION_REQUIRED"))
        assertTrue(actionsSet.contains("RESUBMIT_APPROVAL"))
        assertTrue(actionsSet.contains("APPROVE"))
        assertTrue(history.any { it.action == "REVISION_REQUIRED" && it.reason.contains("মোবাইল নম্বর") })
    }
}
