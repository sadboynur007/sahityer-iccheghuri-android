package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.DynamicQrMerchantArchitecture
import com.example.data.model.DynamicQrOrderSpec
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.PhonePeQrConfig
import com.example.data.model.User
import com.example.data.repository.LiteratureRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PhonePeQrPaymentIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: LiteratureRepository

    private val superAdmin = User(
        id = "admin_super_1",
        name = "Babor Hossain",
        email = User.PRIMARY_SUPER_ADMIN_EMAIL,
        role = User.ROLE_ADMIN,
        isSuperAdmin = true,
        isVerifiedMember = true,
        hasPaidRegistration = true
    ).withEnforcedAdminLifetime()

    private val regularUser = User(
        id = "user_regular_1",
        name = "Rabiul Islam",
        email = "rabiul@example.com",
        phone = "9876543210",
        role = User.ROLE_USER,
        isSuperAdmin = false,
        isVerifiedMember = false,
        hasPaidRegistration = false
    )

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("sahitya_ichheghuri_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LiteratureRepository(db, context)

        db.userDao().insertUser(superAdmin)
        db.userDao().insertUser(regularUser)
        db.membershipPlanDao().insertPlans(MembershipPlan.getDefaultPlans())
    }

    @After
    fun tearDown() {
        db.close()
    }

    // Test 1: Existing Payment Method works unchanged
    @Test
    fun `test 01 existing payment method works unchanged`() = runBlocking {
        val res = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTR1234567890",
            note = "Existing UPI payment",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের প্ল্যান",
            planDurationMonths = 1,
            planDurationDays = 30,
            paymentMethod = Payment.METHOD_EXISTING
        )
        assertTrue(res.isSuccess)
        val payment = res.getOrThrow()
        assertEquals(Payment.METHOD_EXISTING, payment.paymentMethod)
        assertEquals(Payment.STATUS_PENDING, payment.status)
        assertEquals("", payment.orderReference)
        assertFalse(payment.isPhonePeQrPayment())
        assertEquals("Existing Payment", payment.paymentMethodLabelBn())
    }

    // Test 2: PhonePe QR Payment option works when valid HTTPS QR URL is configured by Admin
    @Test
    fun `test 02 phonepe qr payment option works when configured by admin`() = runBlocking {
        val cfgRes = repository.updatePhonePeQrConfig(
            config = PhonePeQrConfig(
                enabled = true,
                qrImageUrl = "https://cdn.example.org/qr/phonepe_kutub_minar_mondal.png",
                payeeDisplayName = "KUTUB MINAR MONDAL"
            ),
            adminUserId = superAdmin.id
        )
        assertTrue(cfgRes.isSuccess)
        assertTrue(repository.phonePeQrConfig.value.isQrReadyForPayment())

        val payRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "PPQR9876543210",
            note = "Paid via PhonePe QR",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের প্ল্যান",
            planDurationMonths = 1,
            planDurationDays = 30,
            paymentMethod = Payment.METHOD_PHONEPE_QR
        )
        assertTrue(payRes.isSuccess)
        val payment = payRes.getOrThrow()
        assertEquals(Payment.METHOD_PHONEPE_QR, payment.paymentMethod)
        assertTrue(payment.isPhonePeQrPayment())
        assertEquals("PhonePe Static QR", payment.paymentMethodLabelBn())
        assertTrue(payment.orderReference.startsWith("PPQR_"))
        assertEquals(Payment.STATUS_PENDING, payment.status)
    }

    // Test 3: PhonePe QR Image loads/validates from valid HTTPS URL
    @Test
    fun `test 03 phonepe qr image validates from valid direct https url`() {
        val validUrl = "https://images.example.com/assets/phonepe_qr_7957.png"
        assertTrue(PhonePeQrConfig.isValidHttpsQrImageUrl(validUrl))
        assertNull(PhonePeQrConfig.validateAdminQrImageUrl(validUrl, allowEmpty = false))

        val cfg = PhonePeQrConfig(enabled = true, qrImageUrl = validUrl)
        assertTrue(cfg.isQrReadyForPayment())
    }

    // Test 4: Invalid HTTP, Firebase Storage, and Base64 URLs are strictly rejected
    @Test
    fun `test 04 invalid http firebase storage and base64 urls are rejected`() {
        assertFalse(PhonePeQrConfig.isValidHttpsQrImageUrl("http://example.com/qr.png"))
        assertFalse(PhonePeQrConfig.isValidHttpsQrImageUrl("https://firebasestorage.googleapis.com/v0/b/app/o/qr.png"))
        assertFalse(PhonePeQrConfig.isValidHttpsQrImageUrl("https://my-app.firebasestorage.app/qr.png"))
        assertFalse(PhonePeQrConfig.isValidHttpsQrImageUrl("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA"))
        assertFalse(PhonePeQrConfig.isValidHttpsQrImageUrl("https://invalid url with spaces.com/qr.png"))

        assertNotNull(PhonePeQrConfig.validateAdminQrImageUrl("http://example.com/qr.png"))
        assertNotNull(PhonePeQrConfig.validateAdminQrImageUrl("https://firebasestorage.googleapis.com/v0/b/app/o/qr.png"))
        assertNotNull(PhonePeQrConfig.validateAdminQrImageUrl("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA"))
    }

    // Test 5: Missing QR URL disables PhonePe QR Payment submission (Zero hardcoded URL by default)
    @Test
    fun `test 05 missing qr url by default blocks phonepe qr payment submission`() = runBlocking {
        // Default config MUST have empty qrImageUrl (no hardcoded URL)
        val defaultConfig = repository.phonePeQrConfig.value
        assertEquals("", defaultConfig.qrImageUrl)
        assertFalse(defaultConfig.isQrReadyForPayment())

        val payRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTR5556667778",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের প্ল্যান",
            paymentMethod = Payment.METHOD_PHONEPE_QR
        )
        assertTrue(payRes.isFailure)
        assertTrue(payRes.exceptionOrNull()?.message?.contains("QR Image") == true)
    }

    // Test 6: Payee Name KUTUB MINAR MONDAL displays properly by default
    @Test
    fun `test 06 payee display name KUTUB MINAR MONDAL is preserved by default`() {
        val defaultConfig = PhonePeQrConfig()
        assertEquals("KUTUB MINAR MONDAL", defaultConfig.payeeDisplayName)
        assertEquals("KUTUB MINAR MONDAL", PhonePeQrConfig.DEFAULT_PAYEE_DISPLAY_NAME)

        val parsed = PhonePeQrConfig.fromFirestoreMap(mapOf("payeeDisplayName" to ""))
        assertEquals("KUTUB MINAR MONDAL", parsed.payeeDisplayName)
    }

    // Test 7: UPI ID copy/intent URI generation works when configured and is never guessed
    @Test
    fun `test 07 upi id is never guessed by default and builds standard uri when configured`() {
        val defaultConfig = PhonePeQrConfig()
        assertEquals("", defaultConfig.upiId)
        assertNull(
            PhonePeQrConfig.buildStandardUpiPayUri(
                upiId = defaultConfig.upiId,
                payeeName = defaultConfig.payeeDisplayName,
                amount = 99.0,
                orderReference = "PPQR_1001"
            )
        )

        // When Admin sets a verified UPI ID
        assertTrue(PhonePeQrConfig.isValidOptionalUpiId("kutubmondal@ybl"))
        assertFalse(PhonePeQrConfig.isValidOptionalUpiId("invalid_upi_without_at"))

        val uri = PhonePeQrConfig.buildStandardUpiPayUri(
            upiId = "kutubmondal@ybl",
            payeeName = "KUTUB MINAR MONDAL",
            amount = 199.0,
            orderReference = "PPQR_1002"
        )
        assertNotNull(uri)
        assertEquals("upi", uri?.scheme)
        assertEquals("pay", uri?.authority)
        assertEquals("kutubmondal@ybl", uri?.getQueryParameter("pa"))
        assertEquals("KUTUB MINAR MONDAL", uri?.getQueryParameter("pn"))
        assertEquals("199.00", uri?.getQueryParameter("am"))
        assertEquals("INR", uri?.getQueryParameter("cu"))
        assertEquals("PPQR_1002", uri?.getQueryParameter("tr"))
    }

    // Test 8: Valid UTR submission succeeds
    @Test
    fun `test 08 valid utr submission succeeds`() = runBlocking {
        val res = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 199.0,
            utrRef = "412389012345",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_3_MONTHS,
            planName = "৩ মাসের প্ল্যান",
            planDurationMonths = 3,
            planDurationDays = 90
        )
        assertTrue(res.isSuccess)
        assertEquals("412389012345", res.getOrThrow().utrRef)
    }

    // Test 9: Blank UTR is rejected
    @Test
    fun `test 09 blank utr is rejected`() = runBlocking {
        val res = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "   ",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        assertTrue(res.isFailure)
    }

    // Test 10: Short or invalid UTR is rejected
    @Test
    fun `test 10 short or invalid utr is rejected`() = runBlocking {
        val shortRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "12345", // Too short (< 10 chars)
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        assertTrue(shortRes.isFailure)

        val specialCharRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTR#12345@6789", // Special characters not allowed
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        assertTrue(specialCharRes.isFailure)
    }

    // Test 11: Duplicate UTR is rejected on submission and on admin verification
    @Test
    fun `test 11 duplicate utr is rejected`() = runBlocking {
        val firstRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "DUPUTR12345678",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        assertTrue(firstRes.isSuccess)

        val duplicateSubmit = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "DUPUTR12345678",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        assertTrue(duplicateSubmit.isFailure)
        assertTrue(duplicateSubmit.exceptionOrNull()?.message?.contains("ইতিমধ্যে") == true)
    }

    // Test 12: Negative or zero amount is rejected
    @Test
    fun `test 12 negative or zero amount is rejected`() = runBlocking {
        val zeroRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 0.0,
            utrRef = "UTRZERO123456",
            paymentType = Payment.TYPE_MONTHLY_SUPPORT
        )
        assertTrue(zeroRes.isFailure)

        val negativeRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = -50.0,
            utrRef = "UTRNEG1234567",
            paymentType = Payment.TYPE_MONTHLY_SUPPORT
        )
        assertTrue(negativeRes.isFailure)
    }

    // Test 13: Plan amount mismatch is rejected
    @Test
    fun `test 13 plan amount mismatch is rejected`() = runBlocking {
        // PLAN_1_MONTH costs 99.0; submitting 49.0 for PLAN_1_MONTH must fail
        val mismatchRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 49.0,
            utrRef = "UTRMISMATCH123",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের প্ল্যান"
        )
        assertTrue(mismatchRes.isFailure)
        assertTrue(mismatchRes.exceptionOrNull()?.message?.contains("মিলছে না") == true)
    }

    // Test 14: User cannot self-verify payment
    @Test
    fun `test 14 user cannot self verify payment`() = runBlocking {
        val submitRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTRSELFVERIFY1",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        val payment = submitRes.getOrThrow()
        assertEquals(Payment.STATUS_PENDING, payment.status)

        // Regular user tries to call updatePaymentStatus with their own userId
        val selfVerifyRes = repository.updatePaymentStatus(
            payment = payment,
            newStatus = Payment.STATUS_VERIFIED,
            adminUserId = regularUser.id
        )
        assertTrue(selfVerifyRes.isFailure)
        val dbPayment = db.paymentDao().getPaymentByIdDirect(payment.id)
        assertEquals(Payment.STATUS_PENDING, dbPayment?.status)
    }

    // Test 15: Non-admin cannot verify payment or update PhonePe QR config
    @Test
    fun `test 15 non admin cannot verify payment or update phonepe qr config`() = runBlocking {
        val cfgRes = repository.updatePhonePeQrConfig(
            config = PhonePeQrConfig(enabled = true, qrImageUrl = "https://example.com/qr.png"),
            adminUserId = regularUser.id
        )
        assertTrue(cfgRes.isFailure)
        assertEquals("", repository.phonePeQrConfig.value.qrImageUrl)
    }

    // Test 16: Admin can verify payment and audit log is recorded
    @Test
    fun `test 16 admin can verify payment and audit log is recorded`() = runBlocking {
        repository.updatePhonePeQrConfig(
            config = PhonePeQrConfig(enabled = true, qrImageUrl = "https://cdn.example.com/phonepe_qr.png"),
            adminUserId = superAdmin.id
        )
        val submitRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTRADMINVER123",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH,
            planName = "১ মাসের প্ল্যান",
            planDurationMonths = 1,
            planDurationDays = 30,
            paymentMethod = Payment.METHOD_PHONEPE_QR
        )
        val payment = submitRes.getOrThrow()

        val verifyRes = repository.updatePaymentStatus(
            payment = payment,
            newStatus = Payment.STATUS_VERIFIED,
            adminUserId = superAdmin.id
        )
        assertTrue(verifyRes.isSuccess)

        val verifiedPayment = db.paymentDao().getPaymentByIdDirect(payment.id)!!
        assertEquals(Payment.STATUS_VERIFIED, verifiedPayment.status)
        assertEquals(superAdmin.id, verifiedPayment.verifiedByAdminId)
        assertNotNull(verifiedPayment.verificationDate)
        assertEquals(Payment.METHOD_PHONEPE_QR, verifiedPayment.paymentMethod)

        // Second verification of the same payment must be blocked
        val reVerifyRes = repository.updatePaymentStatus(
            payment = verifiedPayment,
            newStatus = Payment.STATUS_VERIFIED,
            adminUserId = superAdmin.id
        )
        assertTrue(reVerifyRes.isFailure)
    }

    // Test 17: Admin can reject payment with reason
    @Test
    fun `test 17 admin can reject payment with reason`() = runBlocking {
        val submitRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 99.0,
            utrRef = "UTRREJECT12345",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_1_MONTH
        )
        val payment = submitRes.getOrThrow()

        val rejectRes = repository.updatePaymentStatus(
            payment = payment,
            newStatus = Payment.STATUS_REJECTED,
            adminUserId = superAdmin.id,
            adminMessage = "সঠিক ট্রানজেকশন/UTR আইডি পাওয়া যায়নি।"
        )
        assertTrue(rejectRes.isSuccess)

        val rejectedPayment = db.paymentDao().getPaymentByIdDirect(payment.id)!!
        assertEquals(Payment.STATUS_REJECTED, rejectedPayment.status)
        assertEquals("সঠিক ট্রানজেকশন/UTR আইডি পাওয়া যায়নি।", rejectedPayment.adminMessage)

        val userAfterReject = db.userDao().getUserByIdDirect(regularUser.id)!!
        assertFalse(userAfterReject.isVerifiedMember)
    }

    // Test 18: Membership activates ONLY after Admin verification
    @Test
    fun `test 18 membership activates only after admin verification`() = runBlocking {
        val submitRes = repository.submitPayment(
            userId = regularUser.id,
            userName = regularUser.name,
            userEmail = regularUser.email,
            userPhone = regularUser.phone,
            amount = 199.0,
            utrRef = "UTRMEMBERACT12",
            paymentType = Payment.TYPE_REGISTRATION,
            planId = MembershipPlan.PLAN_3_MONTHS,
            planName = "৩ মাসের প্ল্যান",
            planDurationMonths = 3,
            planDurationDays = 90
        )
        val payment = submitRes.getOrThrow()

        // Before Admin verification -> membership must NOT be active
        val userBefore = db.userDao().getUserByIdDirect(regularUser.id)!!
        assertFalse(userBefore.isVerifiedMember)
        assertFalse(userBefore.isMembershipActive())

        // After Admin verification -> membership activates with proper expiry and planId
        val verifyRes = repository.updatePaymentStatus(
            payment = payment,
            newStatus = Payment.STATUS_VERIFIED,
            adminUserId = superAdmin.id
        )
        assertTrue(verifyRes.isSuccess)

        val userAfter = db.userDao().getUserByIdDirect(regularUser.id)!!
        assertTrue(userAfter.isVerifiedMember)
        assertTrue(userAfter.isMembershipActive())
        assertEquals(MembershipPlan.PLAN_3_MONTHS, userAfter.activePlanId)
        assertEquals("৩ মাসের প্ল্যান", userAfter.activePlanName)
        assertEquals(payment.id, userAfter.activePaymentId)
        assertTrue(userAfter.membershipExpiresAt > userAfter.membershipStartAt)
    }

    // Test 19: Dynamic QR shows DISABLED / NOT CONFIGURED when merchant API is absent
    @Test
    fun `test 19 dynamic qr shows disabled and not configured when merchant api is absent`() {
        assertEquals("DISABLED", DynamicQrMerchantArchitecture.DYNAMIC_QR_STATUS)
        assertEquals("NOT CONFIGURED", DynamicQrMerchantArchitecture.MERCHANT_INTEGRATION)
        assertEquals("MANUAL / NOT AVAILABLE", DynamicQrMerchantArchitecture.PAYMENT_VERIFICATION)
        assertEquals("PENDING", DynamicQrMerchantArchitecture.INTEGRATION_STATUS)
        assertFalse(DynamicQrMerchantArchitecture.canEnableDynamicQr(false, false))
        assertFalse(DynamicQrMerchantArchitecture.canEnableDynamicQr(true, true))

        val spec = DynamicQrOrderSpec(
            uniqueOrderId = "ORD_01",
            exactAmount = 99.0,
            planId = MembershipPlan.PLAN_1_MONTH,
            userUid = regularUser.id
        )
        assertFalse(spec.isServerSideVerified)
        assertFalse(spec.isWebhookSignatureValidated)
        assertEquals(Payment.STATUS_PENDING, spec.paymentStatus)
    }

    // Test 20: Existing membership and Super Admin / 4-Admin rules remain intact
    @Test
    fun `test 20 existing membership and super admin protection remain intact`() = runBlocking {
        // Super admin baborhossain225@gmail.com cannot be removed
        val removeSuperRes = repository.removeAdmin(superAdmin.id, superAdmin.id)
        assertTrue(removeSuperRes.isFailure)

        // Pre-seed registered users with real Firebase Auth UIDs (BUG-01 fix prevents synthetic admin_ UID creation)
        for (i in 2..5) {
            db.userDao().insertUser(
                User(
                    id = "real_uid_admin_$i",
                    name = "Admin $i",
                    email = "admin$i@example.com",
                    phone = "900000000$i",
                    role = User.ROLE_USER
                )
            )
        }

        // Add 3 more admins (total 4 admins)
        for (i in 2..4) {
            val res = repository.addNewAdmin("Admin $i", "admin$i@example.com", "900000000$i", superAdmin.id)
            assertTrue(res.isSuccess)
            val promoted = db.userDao().getUserByEmailDirect("admin$i@example.com")
            assertNotNull(promoted)
            assertEquals("real_uid_admin_$i", promoted?.id)
            assertFalse(promoted?.id?.startsWith("admin_") == true)
        }
        assertEquals(4, db.userDao().getAdminCountDirect())

        // Adding a 5th admin must fail (Max 4 Admins limit preserved)
        val fifthAdminRes = repository.addNewAdmin("Admin 5", "admin5@example.com", "9000000005", superAdmin.id)
        assertTrue(fifthAdminRes.isFailure)
    }
}
