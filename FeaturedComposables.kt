package com.example.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FeaturedAuthor
import com.example.data.model.FeaturedLiterature
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.resolveCategoryNineColor

fun getPoetFallbackDrawable(authorId: String, authorName: String): Int {
    return when {
        authorId.contains("rabindranath", ignoreCase = true) || authorName.contains("রবীন্দ্রনাথ") -> R.drawable.ic_poet_rabindranath
        authorId.contains("nazrul", ignoreCase = true) || authorName.contains("নজরুল") -> R.drawable.ic_poet_nazrul
        authorId.contains("jibanananda", ignoreCase = true) || authorName.contains("জীবনানন্দ") -> R.drawable.ic_poet_jibanananda
        authorId.contains("jasimuddin", ignoreCase = true) || authorName.contains("জসীমউদ্দীন") -> R.drawable.ic_poet_jasimuddin
        else -> R.drawable.ic_app_logo
    }
}

/**
 * Standardized Author Profile Image Component with Automatic Cache Invalidation
 * Ensures seamless real-time visual synchronization whenever photoUrl changes.
 */
@Composable
fun AuthorProfileImage(
    photoUrl: String,
    authorName: String,
    fallbackRes: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val cleanPhoto = photoUrl.trim()
    val isWebPhoto = cleanPhoto.startsWith("http://") || cleanPhoto.startsWith("https://")

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (isWebPhoto) {
            val imageRequest = androidx.compose.runtime.remember(cleanPhoto, fallbackRes) {
                coil.request.ImageRequest.Builder(context)
                    .data(cleanPhoto)
                    .crossfade(true)
                    .placeholder(fallbackRes)
                    .error(fallbackRes)
                    .fallback(fallbackRes)
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = authorName,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = authorName,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        }
    }
}

@Composable
fun FeaturedAuthorCard(author: FeaturedAuthor, onClick: () -> Unit) {
    val fallbackRes = getPoetFallbackDrawable(author.id, author.name)

    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                AuthorProfileImage(
                    photoUrl = author.photoUrl,
                    authorName = author.name,
                    fallbackRes = fallbackRes,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = author.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                ),
                color = PureBlackCardText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = author.shortBio,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = 11.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = PureBlackCardText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhiteCardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📖 দেখুন ও পড়ুন",
                    modifier = Modifier.padding(vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = PureBlackCardText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ClassicLiteratureCard(literature: FeaturedLiterature, onClick: () -> Unit) {
    val fallbackRes = getPoetFallbackDrawable(literature.authorId, literature.authorName)
    val categoryAccentColor = resolveCategoryNineColor(literature.type)

    Card(
        modifier = Modifier
            .width(270.dp)
            .height(190.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PureWhiteCardBg,
                            PureWhiteCardBg
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = categoryAccentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = literature.type,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = categoryAccentColor
                        )
                    }

                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = literature.authorName,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = literature.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureBlackCardText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = literature.excerpt,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                        fontSize = 12.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = PureBlackCardText
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✍ ${literature.authorName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureBlackCardText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = onClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "পড়ুন",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
