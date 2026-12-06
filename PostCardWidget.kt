package com.example.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.User
import com.example.data.model.Writing
import com.example.service.BengaliCalendarService
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.resolveCategoryNineColor

/**
 * Reusable PostCardWidget displaying a literary post with author circular avatar,
 * fallback resolution hierarchy, category pill, excerpt, engagement stats, and dark theme styling.
 */
@Composable
fun PostCardWidget(
    writing: Writing,
    currentUser: User? = null,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onAuthorClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    authorPhotoOverride: String? = null
) {
    // Check if the post was authored by the currently logged-in user
    val isAuthoredByCurrentUser = currentUser != null && (
        (writing.authorId.isNotBlank() && currentUser.id == writing.authorId) ||
        (writing.authorEmail.isNotBlank() && currentUser.email.equals(writing.authorEmail, ignoreCase = true))
    )

    // Fallback Hierarchy for Author Name:
    // 1. Current user's profile name (if authored by current user)
    // 2. writing.authorName
    // 3. "অজানা লেখক"
    val resolvedAuthorName = when {
        isAuthoredByCurrentUser && !currentUser.name.isNullOrBlank() -> currentUser.name
        writing.authorName.isNotBlank() -> writing.authorName
        else -> "অজানা লেখক"
    }

    // Fallback Hierarchy for Author Photo URL:
    // 1. authorPhotoOverride (from centralized author resolver/cache)
    // 2. Current user's profile photo (if authored by current user)
    // 3. writing.authorPhotoUrl (if valid remote HTTP/HTTPS URL)
    // 4. null -> default person icon
    val cleanOverride = authorPhotoOverride?.trim().orEmpty()
    val cleanUserBase64 = currentUser?.profileImageBase64?.trim().orEmpty()
    val cleanUserPhoto = currentUser?.photoUrl?.trim().orEmpty()
    val cleanWritingPhoto = writing.authorPhotoUrl.trim()

    val resolvedPhotoUrl = when {
        cleanOverride.isNotBlank() -> cleanOverride
        isAuthoredByCurrentUser && cleanUserBase64.isNotBlank() -> cleanUserBase64
        isAuthoredByCurrentUser && (cleanUserPhoto.startsWith("http://") || cleanUserPhoto.startsWith("https://")) -> cleanUserPhoto
        cleanWritingPhoto.startsWith("http://") || cleanWritingPhoto.startsWith("https://") -> cleanWritingPhoto
        else -> null
    }

    val safeCategory = if (writing.category.isNotBlank()) writing.category else "অন্যান্য"
    val categoryAccentColor = remember(safeCategory) { resolveCategoryNineColor(safeCategory) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() }
            .testTag("post_card_${writing.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Author Avatar & Name on Left, Category Pill & Bookmark on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Author Profile Info (Avatar + Name)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable { onAuthorClick() }
                        .padding(end = 8.dp)
                ) {
                    AuthorAvatarView(
                        photoUrl = resolvedPhotoUrl,
                        authorName = resolvedAuthorName,
                        tag = "author_avatar_${writing.id}"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = resolvedAuthorName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureBlackCardText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "✍ সাহিত্যিক • $safeCategory",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlackCardText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Side: Category Pill & Bookmark
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = categoryAccentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = safeCategory,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = categoryAccentColor
                        )
                    }

                    if (writing.isOfflineSaved) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhiteCardBg
                        ) {
                            Text(
                                text = "📥 অফলাইন",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlackCardText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onBookmarkToggle,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("bookmark_${writing.id}")
                    ) {
                        Icon(
                            imageVector = if (writing.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "বুকমার্ক",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Post Title
            Text(
                text = writing.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = PureBlackCardText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Post Content Preview
            Text(
                text = writing.content,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = PureBlackCardText
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Footer Row: Engagement stats (views, likes) and "পড়তে ট্যাপ করুন →"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "পাঠসংখ্যা",
                            modifier = Modifier.size(15.dp),
                            tint = PureBlackCardText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = BengaliCalendarService.toBengaliNumerals(writing.views.coerceAtLeast(1)),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlackCardText
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "লাইক",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = BengaliCalendarService.toBengaliNumerals(writing.likes),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlackCardText
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ModeComment,
                            contentDescription = "মন্তব্য",
                            modifier = Modifier.size(13.dp),
                            tint = PureBlackCardText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = BengaliCalendarService.toBengaliNumerals(writing.commentCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlackCardText
                        )
                    }
                }

                Text(
                    text = "পড়তে ট্যাপ করুন →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = PureBlackCardText
                )
            }
        }
    }
}

/**
 * Robust circular author avatar with Coil AsyncImage and fallback to Person icon.
 */
@Composable
private fun AuthorAvatarView(
    photoUrl: String?,
    authorName: String,
    tag: String
) {
    val cleanUrl = photoUrl?.trim().orEmpty()
    val isValidWebUrl = cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")
    val decodedBase64Bitmap = remember(cleanUrl) {
        if (!isValidWebUrl && cleanUrl.isNotBlank()) {
            com.example.util.ProfileImageBase64Util.decodeBase64ToBitmap(cleanUrl)
        } else {
            null
        }
    }
    var isImageLoadFailed by remember(cleanUrl) { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .size(40.dp)
            .testTag(tag)
    ) {
        if (decodedBase64Bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = decodedBase64Bitmap.asImageBitmap(),
                contentDescription = "$authorName-এর ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
        } else if (isValidWebUrl && !isImageLoadFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(cleanUrl)
                    .crossfade(true)
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build(),
                contentDescription = "$authorName-এর ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
                onError = { isImageLoadFailed = true }
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = authorName,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
