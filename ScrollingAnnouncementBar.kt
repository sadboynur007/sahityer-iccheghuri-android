package com.example.ui.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Announcement
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.PremiumCardBorder
import kotlin.math.roundToInt

@Composable
fun ScrollingAnnouncementBar(
    announcements: List<Announcement>,
    modifier: Modifier = Modifier
) {
    if (announcements.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current

    // Restore dynamic banner background color & text color from Announcement configuration
    val primaryAnnouncement = announcements.first()
    val bgColor = remember(primaryAnnouncement.backgroundColor) {
        Announcement.parseColorSafely(primaryAnnouncement.backgroundColor, OfficialColorPureWhite)
    }
    val textColor = remember(primaryAnnouncement.textColor) {
        Announcement.parseColorSafely(primaryAnnouncement.textColor, OfficialColorBlack)
    }

    // Scroll speed: average speed or primary speed (clamped between 8s and 45s)
    val baseDuration = remember(announcements) {
        val avg = announcements.map { it.scrollSpeed }.average().toInt()
        (avg.coerceIn(8, 45) * 1000)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("scrolling_announcement_bar"),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, PremiumCardBorder),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Static Badge: Megaphone + "বিশেষ ঘোষণা"
            Surface(
                color = OfficialColorRed,
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = "ঘোষণা আইকন",
                        tint = OfficialColorPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "বিশেষ ঘোষণা",
                        color = OfficialColorPureWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right Scrolling Content Container
            var containerWidthPx by remember { mutableStateOf(0) }
            var contentWidthPx by remember { mutableStateOf(0) }

            val infiniteTransition = rememberInfiniteTransition(label = "marquee_transition")
            val totalDistance = (containerWidthPx + contentWidthPx).coerceAtLeast(1).toFloat()

            // Dynamic duration scaled by text width so long texts scroll at consistent, comfortable speed
            val animatedDuration = remember(contentWidthPx, baseDuration) {
                val factor = (contentWidthPx / 400f).coerceIn(1.0f, 3.5f)
                (baseDuration * factor).toInt()
            }

            val animatedOffsetPx by infiniteTransition.animateFloat(
                initialValue = containerWidthPx.toFloat(),
                targetValue = -contentWidthPx.toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = animatedDuration, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "marquee_offset"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .onSizeChanged { containerWidthPx = it.width },
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .offset {
                            // If content is already measured, apply smooth offset; otherwise align at 0
                            val xOffset = if (containerWidthPx > 0 && contentWidthPx > 0) {
                                animatedOffsetPx.roundToInt()
                            } else {
                                0
                            }
                            IntOffset(x = xOffset, y = 0)
                        }
                        .onSizeChanged { contentWidthPx = it.width },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    announcements.forEachIndexed { index, item ->
                        val itemTextColor = remember(item.textColor, textColor) {
                            Announcement.parseColorSafely(item.textColor, textColor)
                        }
                        val itemFontSize = item.fontSize.coerceIn(11, 20).sp

                        Row(
                            modifier = Modifier
                                .clickable(enabled = item.targetUrl.isNotBlank()) {
                                    launchUrlSafely(context, item.targetUrl)
                                }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Festival Icon / Graphic
                            val festivalEmoji = when (item.eventType) {
                                "eid" -> "🌙"
                                "sharadiya" -> "🪔"
                                "rain" -> "🌧️"
                                else -> "🕊️"
                            }
                            Text(
                                text = festivalEmoji,
                                fontSize = (itemFontSize.value + 1).sp,
                                modifier = Modifier.padding(end = 4.dp)
                            )

                            Text(
                                text = item.text,
                                color = itemTextColor,
                                fontSize = itemFontSize,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                lineHeight = itemFontSize * 1.35f
                            )

                            if (item.targetUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "লিংক খুলুন",
                                    tint = itemTextColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Divider between multiple announcements
                        if (index < announcements.size - 1) {
                            Text(
                                text = "  ★  ",
                                color = textColor.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        } else {
                            // End padding buffer before repeating
                            Spacer(modifier = Modifier.width(48.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun launchUrlSafely(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return
    try {
        val validUrl = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else {
            trimmed
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "লিংকটি খোলা সম্ভব হয়নি", Toast.LENGTH_SHORT).show()
    }
}
