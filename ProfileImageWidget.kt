package com.example.ui.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.util.ProfileImageBase64Util
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Reusable circular Profile Image Widget that reads `profileImageBase64` from `users/{uid}`
 * (and/or passed state), decodes it via Base64 into an in-memory Bitmap, and renders it with
 * CircleShape + ContentScale.Crop.
 *
 * Fallback hierarchy:
 * 1. Valid `profileImageBase64` decoded via `ProfileImageBase64Util.decodeBase64ToBitmap`
 * 2. Legacy `photoUrl` / `profileImageUrl` (HTTP/HTTPS) for backward compatibility
 * 3. Default red circle avatar with white Person icon (never crashes on invalid Base64 or Firestore error)
 */
@Composable
fun ProfileImageWidget(
    userId: String?,
    profileImageBase64: String? = null,
    legacyPhotoUrl: String? = null,
    size: Dp = 96.dp,
    isUploading: Boolean = false,
    showCameraBadge: Boolean = false,
    observeFirestoreDirectly: Boolean = true,
    contentDescription: String = "প্রোফাইল ছবি",
    testTag: String = "profile_photo_box",
    onClick: (() -> Unit)? = null
) {
    val resolvedUid = remember(userId) {
        val cleanUid = userId?.trim().orEmpty()
        if (cleanUid.isNotBlank()) {
            cleanUid
        } else {
            try {
                FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
            } catch (e: Exception) {
                ""
            }
        }
    }

    var firestoreBase64 by remember(resolvedUid) { mutableStateOf("") }
    var firestoreLegacyUrl by remember(resolvedUid) { mutableStateOf("") }
    var isFetchingFirestore by remember(resolvedUid) { mutableStateOf(false) }

    DisposableEffect(resolvedUid, observeFirestoreDirectly) {
        if (!observeFirestoreDirectly || resolvedUid.isBlank()) {
            firestoreBase64 = ""
            firestoreLegacyUrl = ""
            isFetchingFirestore = false
            onDispose { }
        } else {
            isFetchingFirestore = profileImageBase64.isNullOrBlank() && legacyPhotoUrl.isNullOrBlank()
            var registration: com.google.firebase.firestore.ListenerRegistration? = null
            try {
                registration = FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(resolvedUid)
                    .addSnapshotListener { snapshot, error ->
                        isFetchingFirestore = false
                        if (error != null || snapshot == null || !snapshot.exists()) {
                            return@addSnapshotListener
                        }
                        val remoteBase64 = snapshot.getString("profileImageBase64")?.trim().orEmpty()
                        val remoteUrl = (
                            snapshot.getString("photoUrl")
                                ?: snapshot.getString("profileImageUrl")
                                ?: snapshot.getString("profilePhotoUrl")
                                ?: snapshot.getString("imageUrl")
                            )?.trim().orEmpty()

                        firestoreBase64 = remoteBase64
                        firestoreLegacyUrl = remoteUrl
                    }
            } catch (e: Exception) {
                isFetchingFirestore = false
            }

            onDispose {
                try {
                    registration?.remove()
                } catch (_: Exception) {
                }
            }
        }
    }

    // If user logged out (resolvedUid is blank and no explicit state passed), clear display immediately
    val effectiveBase64 = remember(resolvedUid, profileImageBase64, firestoreBase64) {
        when {
            !profileImageBase64.isNullOrBlank() -> profileImageBase64.trim()
            resolvedUid.isNotBlank() && firestoreBase64.isNotBlank() -> firestoreBase64
            else -> ""
        }
    }

    val effectiveLegacyUrl = remember(resolvedUid, legacyPhotoUrl, firestoreLegacyUrl) {
        val candidate = when {
            !legacyPhotoUrl.isNullOrBlank() -> legacyPhotoUrl.trim()
            resolvedUid.isNotBlank() && firestoreLegacyUrl.isNotBlank() -> firestoreLegacyUrl
            else -> ""
        }
        if (candidate.startsWith("http://") || candidate.startsWith("https://")) candidate else ""
    }

    val decodedBitmap = remember(effectiveBase64) {
        if (effectiveBase64.isNotBlank()) {
            ProfileImageBase64Util.decodeBase64ToBitmap(effectiveBase64)
        } else {
            null
        }
    }

    var isLegacyUrlFailed by remember(effectiveLegacyUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color(0xFFC62828))
                .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .let { mod ->
                    if (onClick != null && !isUploading) {
                        mod.clickable { onClick() }
                    } else {
                        mod
                    }
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            when {
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = contentDescription,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .testTag("${testTag}_base64_image"),
                        contentScale = ContentScale.Crop
                    )
                }
                effectiveLegacyUrl.isNotBlank() && !isLegacyUrlFailed -> {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(effectiveLegacyUrl)
                            .crossfade(true)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = contentDescription,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .testTag("${testTag}_legacy_url_image"),
                        contentScale = ContentScale.Crop,
                        onError = { isLegacyUrlFailed = true }
                    )
                }
                else -> {
                    // Default avatar: Red circle with white Person icon
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFC62828))
                            .testTag("${testTag}_default_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.56f)
                        )
                    }
                }
            }

            if (isUploading || isFetchingFirestore) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("${testTag}_loading"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(size * 0.35f),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                }
            }
        }

        if (showCameraBadge) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(30.dp)
                    .let { mod ->
                        if (onClick != null && !isUploading) {
                            mod.clickable { onClick() }
                        } else {
                            mod
                        }
                    }
                    .testTag("profile_camera_badge_btn")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "প্রোফাইল ছবি পরিবর্তন করুন",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
