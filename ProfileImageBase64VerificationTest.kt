package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.data.model.User
import com.example.util.ProfileImageBase64Util
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileImageBase64VerificationTest {

    @Test
    fun `1_newUserWithoutProfileImage_hasEmptyBase64AndFallbackState`() {
        val newUser = User(
            id = "uid_new_user_1",
            email = "newuser@example.com",
            name = "নতুন পাঠক"
        )
        assertEquals("", newUser.profileImageBase64)
        assertEquals("", newUser.photoUrl)
        assertNull(ProfileImageBase64Util.decodeBase64ToBitmap(newUser.profileImageBase64))
    }

    @Test
    fun `2_resizePreservingAspectRatio_maintainsExactAspectRatio`() {
        val landscape = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
        val resizedLandscape = ProfileImageBase64Util.resizePreservingAspectRatio(landscape, 480)
        assertEquals(480, resizedLandscape.width)
        assertEquals(360, resizedLandscape.height)

        val portrait = Bitmap.createBitmap(900, 1800, Bitmap.Config.ARGB_8888)
        val resizedPortrait = ProfileImageBase64Util.resizePreservingAspectRatio(portrait, 480)
        assertEquals(240, resizedPortrait.width)
        assertEquals(480, resizedPortrait.height)
    }

    @Test
    fun `3_compressAndEncodeBitmap_producesPureBase64WithinTargetSizeAndDecodesBackToBitmap`() {
        val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.color = Color.rgb(31, 110, 92)
        canvas.drawRect(0f, 0f, 1200f, 1200f, paint)
        paint.color = Color.rgb(239, 236, 230)
        canvas.drawCircle(600f, 600f, 400f, paint)

        val result = ProfileImageBase64Util.compressAndEncodeBitmap(
            originalBitmap = bitmap,
            targetMaxBytes = ProfileImageBase64Util.TARGET_MAX_BYTES,
            maxIterations = 10
        )

        assertTrue("Compression must succeed", result.isSuccess)
        val compressed = result.getOrNull()!!
        assertTrue("Compressed JPEG size should be <= 40 KB, was ${compressed.byteSize}", compressed.byteSize <= 40 * 1024)
        assertFalse(
            "Base64 string must NOT contain data:image/jpeg;base64, prefix",
            compressed.base64String.startsWith("data:image", ignoreCase = true)
        )
        assertTrue(
            "Base64 string must pass validity and size check",
            ProfileImageBase64Util.isValidProfileImageBase64(compressed.base64String)
        )

        val decodedBitmap = ProfileImageBase64Util.decodeBase64ToBitmap(compressed.base64String)
        assertNotNull("Decoded Bitmap from Base64 must not be null", decodedBitmap)
        assertEquals(480, decodedBitmap!!.width)
        assertEquals(480, decodedBitmap.height)
    }

    @Test
    fun `4_complexHighEntropyImage_respectsMaxIterationsAndNeverLoopsInfinitely`() {
        val width = 800
        val height = 800
        val noisyBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val rng = Random(42L)
        val pixels = IntArray(width * height) {
            Color.rgb(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256))
        }
        noisyBitmap.setPixels(pixels, 0, width, 0, 0, width, height)

        val maxIter = 8
        val result = ProfileImageBase64Util.compressAndEncodeBitmap(
            originalBitmap = noisyBitmap,
            targetMaxBytes = ProfileImageBase64Util.TARGET_MAX_BYTES,
            maxIterations = maxIter
        )

        assertTrue("High-entropy image compression must terminate safely", result.isSuccess)
        val compressed = result.getOrNull()!!
        assertTrue("Iterations used must not exceed maxIterations", compressed.iterationsUsed <= maxIter)
        assertTrue("Compressed binary size must stay within safe Firestore limit", compressed.byteSize <= ProfileImageBase64Util.MAX_ALLOWED_BINARY_BYTES)
    }

    @Test
    fun `5_invalidOrCorruptedBase64_returnsNullWithoutCrashing`() {
        assertNull(ProfileImageBase64Util.decodeBase64Image(null))
        assertNull(ProfileImageBase64Util.decodeBase64Image(""))
        assertNull(ProfileImageBase64Util.decodeBase64Image("   "))
        assertNull(ProfileImageBase64Util.decodeBase64ToBitmap("!!!not_valid_base64_@@@###"))
        assertNull(ProfileImageBase64Util.decodeBase64ToBitmap("YWJjZGVmZw==")) // Valid base64 text ("abcdefg") but not an image
    }

    @Test
    fun `6_stripDataUriPrefix_removesPrefixCleanly`() {
        val raw = "/9j/4AAQSkZJRgABAQAAAQABAAD/"
        val withPrefix = "data:image/jpeg;base64,$raw"
        assertEquals(raw, ProfileImageBase64Util.stripDataUriPrefix(withPrefix))
        assertFalse(ProfileImageBase64Util.isValidProfileImageBase64(withPrefix))
    }

    @Test
    fun `7_existingUserSchemaAndLegacyPhotoUrlCompatibility_preservedOnBase64Update`() {
        val existingAdminUser = User(
            id = "admin_uid_123",
            email = "baborhossain225@gmail.com",
            name = "বি.এইচ মন্ডল",
            role = User.ROLE_ADMIN,
            isSuperAdmin = true,
            isVerifiedMember = true,
            hasPaidRegistration = true,
            photoUrl = "https://example.com/legacy_avatar.jpg",
            activePlanId = "paid_1_month",
            activePlanName = "১ মাস ₹99",
            membershipStatus = "active"
        )

        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val base64 = ProfileImageBase64Util.compressAndEncodeBitmap(bitmap).getOrThrow().base64String

        val updatedUser = existingAdminUser.copy(profileImageBase64 = base64)

        // Verify all existing fields (admin, super admin, membership, legacy photoUrl) remain intact
        assertEquals("admin_uid_123", updatedUser.id)
        assertEquals(User.ROLE_ADMIN, updatedUser.role)
        assertTrue(updatedUser.isSuperAdmin)
        assertTrue(updatedUser.isVerifiedMember)
        assertTrue(updatedUser.hasPaidRegistration)
        assertEquals("https://example.com/legacy_avatar.jpg", updatedUser.photoUrl)
        assertEquals(base64, updatedUser.profileImageBase64)
        assertTrue(updatedUser.isMembershipActive())
    }
}
