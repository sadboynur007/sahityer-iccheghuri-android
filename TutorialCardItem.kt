package com.example.ui.screens.tutorial

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import coil.compose.AsyncImage
import com.example.data.model.Tutorial
import com.example.data.model.TutorialLinkUtil
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder

@Composable
fun TutorialCardItem(
    tutorial: Tutorial,
    onPlayInApp: (Tutorial) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val handleTutorialClick: () -> Unit = {
        if (!TutorialLinkUtil.isNetworkAvailable(context)) {
            Toast.makeText(context, "ইন্টারনেট সংযোগ নেই। টিউটোরিয়াল দেখতে ইন্টারনেট সংযোগ চালু করুন।", Toast.LENGTH_LONG).show()
        } else {
            val trimmedUrl = tutorial.videoUrl.trim()
            if (trimmedUrl.isBlank()) {
                Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
            } else {
                when (tutorial.videoType) {
                    TutorialLinkUtil.TYPE_YOUTUBE -> {
                        TutorialLinkUtil.launchExternalVideo(context, trimmedUrl, TutorialLinkUtil.TYPE_YOUTUBE)
                    }
                    TutorialLinkUtil.TYPE_FACEBOOK -> {
                        TutorialLinkUtil.launchExternalVideo(context, trimmedUrl, TutorialLinkUtil.TYPE_FACEBOOK)
                    }
                    TutorialLinkUtil.TYPE_GOOGLE_DRIVE -> {
                        onPlayInApp(tutorial)
                    }
                    TutorialLinkUtil.TYPE_DIRECT -> {
                        onPlayInApp(tutorial)
                    }
                    else -> {
                        // Check if it's a drive or youtube or fb or direct url
                        val detected = TutorialLinkUtil.detectVideoType(trimmedUrl)
                        when (detected) {
                            TutorialLinkUtil.TYPE_GOOGLE_DRIVE, TutorialLinkUtil.TYPE_DIRECT -> {
                                onPlayInApp(tutorial.copy(videoType = detected))
                            }
                            TutorialLinkUtil.TYPE_YOUTUBE, TutorialLinkUtil.TYPE_FACEBOOK -> {
                                TutorialLinkUtil.launchExternalVideo(context, trimmedUrl, detected)
                            }
                            else -> {
                                if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
                                    TutorialLinkUtil.launchExternalVideo(context, trimmedUrl, detected)
                                } else {
                                    Toast.makeText(context, "ভিডিও লিংকটি সঠিক নয়।", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { handleTutorialClick() }
            .testTag("tutorial_card_${tutorial.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = PureWhiteCardBg
        ),
        border = BorderStroke(1.dp, PureWhiteCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thumbnail Container with 16:9 Aspect Ratio and Big Play Button Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(CategoryColor3SkyBlue.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (tutorial.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = tutorial.thumbnailUrl,
                        contentDescription = tutorial.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    // Fallback clean white/sky-blue literary gradient
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        CategoryColor3SkyBlue.copy(alpha = 0.14f),
                                        CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = CategoryColor3SkyBlue.copy(alpha = 0.55f),
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                // Large Central ▶️ Play Icon
                Surface(
                    shape = CircleShape,
                    color = CategoryColor3SkyBlue,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "প্লে করুন",
                            tint = PureWhiteCardBg,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Top Left: Category Badge
                if (tutorial.category.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PureWhiteCardBg.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, PureWhiteCardBorder),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = tutorial.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = PureBlackCardText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Top Right: Video Type Source Badge
                val (badgeBg, badgeText) = when (tutorial.videoType) {
                    TutorialLinkUtil.TYPE_YOUTUBE -> CategoryColor8CrimsonRed to "YouTube"
                    TutorialLinkUtil.TYPE_FACEBOOK -> CategoryColor3SkyBlue to "Facebook"
                    TutorialLinkUtil.TYPE_GOOGLE_DRIVE -> CategoryColor5EmeraldGreen to "Drive Video"
                    TutorialLinkUtil.TYPE_DIRECT -> CategoryColor2RoyalPurple to "Direct Video"
                    else -> CategoryColor9DeepTeal to "ভিডিও"
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PureWhiteCardBg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = PureWhiteCardBorder)

            // Title & Description Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = tutorial.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    ),
                    color = PureBlackCardText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (tutorial.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tutorial.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = CategoryColor1Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
