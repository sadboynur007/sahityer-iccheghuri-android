package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.service.BadgeStatusItem
import com.example.service.ReadingBadgeType
import com.example.service.StreakManager
import com.example.service.StreakSnapshot
import com.example.ui.theme.AppBengaliFontFamily
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPink
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.OfficialColorYellow
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import kotlinx.coroutines.delay

/**
 * প্রতিটি ব্যাজের নির্ধারিত Nine-Color Accent রিটার্ন করে।
 */
fun resolveBadgeOfficialColor(badge: ReadingBadgeType): Color = when (badge) {
    ReadingBadgeType.BOIPOKA -> OfficialColorGreen         // #219653
    ReadingBadgeType.SAHITYA_RASIK -> OfficialColorPurple  // #7136B5
    ReadingBadgeType.SAHITYA_SAMRAT -> OfficialColorGolden // #C18A16
    ReadingBadgeType.NISHACHAR_PATHOK -> OfficialColorSkyBlue // #168BCB
}

/**
 * ১. Main Screen Premium Reading Streak Card + My Literary Archive Shortcut
 * Strictly follows Pure White (#FFFFFF) surface and Official Nine-Color Palette.
 */
@Composable
fun StreakCardComposable(
    onNavigateToArchive: () -> Unit,
    onNavigateToProfileBadges: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val streakManager = remember(context) { StreakManager.getInstance(context) }
    val snapshot by streakManager.snapshotFlow.collectAsState()

    LaunchedEffect(Unit) {
        streakManager.refreshMonthAndStreakState()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.todayProgressFraction,
        animationSpec = tween(durationMillis = 600),
        label = "streak_progress_bar"
    )

    // নতুন কোনো ব্যাজ আনলক হলে সেলিব্রেটরি ডায়ালগ প্রদর্শন
    val newlyUnlocked = snapshot.newlyUnlockedBadge
    if (newlyUnlocked != null) {
        BadgeUnlockDialog(
            badgeStatus = newlyUnlocked,
            onAddToProfile = {
                streakManager.addBadgeToProfile(newlyUnlocked.badge.id)
                onNavigateToProfileBadges()
            },
            onSeeLater = {
                streakManager.dismissBadgeUnlockDialog(newlyUnlocked.badge.id)
            }
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_streak_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.5.dp, OfficialColorGolden.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // শীর্ষ সারি: 🔥 বর্তমান স্ট্রিক ও সর্বোচ্চ স্ট্রিক ব্যাজ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(OfficialColorRed.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🔥", fontSize = 21.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        val streakDaysBn = StreakManager.toBengaliDigits(snapshot.currentStreak)
                        Text(
                            text = if (snapshot.currentStreak > 0) {
                                "🔥 টানা $streakDaysBn দিন পাঠ চলছে!"
                            } else {
                                "🔥 আজই আপনার পাঠের স্ট্রিক শুরু করুন!"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppBengaliFontFamily,
                                fontSize = 15.5.sp
                            ),
                            color = OfficialColorBlack
                        )
                        val longestBn = StreakManager.toBengaliDigits(snapshot.longestStreak)
                        Text(
                            text = "সর্বোচ্চ স্ট্রিক: $longestBn দিন • মোট পাঠ: ${StreakManager.toBengaliDigits(snapshot.totalReadingDays)} দিন",
                            style = MaterialTheme.typography.labelSmall,
                            color = PremiumSecondaryText
                        )
                    }
                }

                // Monthly Streak Freeze Status Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (snapshot.streakFreezeAvailable) {
                        OfficialColorSkyBlue.copy(alpha = 0.10f)
                    } else {
                        PremiumCardBorder.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (snapshot.streakFreezeAvailable) OfficialColorSkyBlue else PremiumSecondaryText.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Streak Freeze",
                            tint = if (snapshot.streakFreezeAvailable) OfficialColorSkyBlue else PremiumSecondaryText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (snapshot.streakFreezeAvailable) "ফ্রিজ সক্রিয়" else "ফ্রিজ ব্যবহৃত",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            ),
                            color = if (snapshot.streakFreezeAvailable) OfficialColorSkyBlue else PremiumSecondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // আজকের পাঠের অবস্থা ও ৪৫ সেকেন্ডের প্রগ্রেস বার
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (snapshot.todayCompleted) {
                        "✅ আজকের পাঠ সম্পন্ন হয়েছে (৪৫+ সেকেন্ড)"
                    } else {
                        val readSecBn = StreakManager.toBengaliDigits(snapshot.todayReadingSeconds)
                        "📖 আজকের পাঠ: $readSecBn / ৪৫ সেকেন্ড"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (snapshot.todayCompleted) OfficialColorGreen else OfficialColorBlack
                )

                val nextBadge = snapshot.nextStreakBadge
                if (nextBadge != null) {
                    val remDaysBn = StreakManager.toBengaliDigits(snapshot.daysRemainingForNextBadge)
                    Text(
                        text = "${nextBadge.badge.iconEmoji} ${nextBadge.badge.titleBn}: আর $remDaysBn দিন",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorPurple
                    )
                } else {
                    Text(
                        text = "👑 সব স্ট্রিক ব্যাজ অর্জিত!",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorGolden
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (snapshot.todayCompleted) OfficialColorGreen else OfficialColorYellow,
                trackColor = PremiumCardBorder
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = PremiumCardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            // নিচের শর্টকাট বাটন সারি: ব্যাজ কালেকশন ও আমার সংগ্রহশালা (My Literary Archive)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OfficialColorPureWhite,
                    border = BorderStroke(1.dp, OfficialColorGolden.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToProfileBadges() }
                        .testTag("home_streak_badges_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val unlockedCountBn = StreakManager.toBengaliDigits(snapshot.badges.count { it.isUnlocked })
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = OfficialColorGolden,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "অর্জন ব্যাজ ($unlockedCountBn/৪)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppBengaliFontFamily
                            ),
                            color = OfficialColorGolden,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OfficialColorPureWhite,
                    border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToArchive() }
                        .testTag("home_open_archive_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = OfficialColorPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "আমার সংগ্রহশালা",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppBengaliFontFamily
                            ),
                            color = OfficialColorPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = OfficialColorPurple,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * ২. Celebratory Badge Unlock Dialog (dialog_badge_unlock.xml / BadgeUnlockDialog.kt)
 */
@Composable
fun BadgeUnlockDialog(
    badgeStatus: BadgeStatusItem,
    onAddToProfile: () -> Unit,
    onSeeLater: () -> Unit
) {
    val badge = badgeStatus.badge
    val accentColor = resolveBadgeOfficialColor(badge)

    val infiniteTransition = rememberInfiniteTransition(label = "badge_unlock_pulse")
    val iconPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_icon_scale"
    )

    AlertDialog(
        onDismissRequest = onSeeLater,
        containerColor = OfficialColorPureWhite,
        titleContentColor = OfficialColorBlack,
        textContentColor = OfficialColorBlack,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(iconPulse)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = badge.iconEmoji, fontSize = 36.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "🎉 অভিনন্দন! নতুন ব্যাজ আনলক হয়েছে!",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorPink,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = badge.titleBn,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppBengaliFontFamily
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = badge.descriptionBn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OfficialColorBlack,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OfficialColorPureWhite,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "অর্জনের শর্ত: ${badge.unlockConditionBn}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAddToProfile,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = OfficialColorPureWhite
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("badge_unlock_add_to_profile_btn")
            ) {
                Text(
                    text = "প্রোফাইলে যুক্ত করুন",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onSeeLater,
                border = BorderStroke(1.dp, PremiumCardBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("badge_unlock_later_btn")
            ) {
                Text(
                    text = "পরে দেখুন",
                    color = PremiumSecondaryText,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

/**
 * ৩. Profile Screen Badge Collection Section (item_badge.xml / BadgesAdapter.kt)
 */
@Composable
fun BadgeCollectionSection(
    onNavigateToArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val streakManager = remember(context) { StreakManager.getInstance(context) }
    val snapshot by streakManager.snapshotFlow.collectAsState()

    LaunchedEffect(Unit) {
        streakManager.refreshMonthAndStreakState()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_badge_collection_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.dp, PremiumCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🏅 পাঠকের ডিজিটাল ব্যাজ ও স্ট্রিক",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppBengaliFontFamily
                        ),
                        color = OfficialColorPurple
                    )
                    val curBn = StreakManager.toBengaliDigits(snapshot.currentStreak)
                    val maxBn = StreakManager.toBengaliDigits(snapshot.longestStreak)
                    Text(
                        text = "বর্তমান স্ট্রিক: $curBn দিন • সর্বোচ্চ স্ট্রিক: $maxBn দিন",
                        style = MaterialTheme.typography.bodySmall,
                        color = PremiumSecondaryText
                    )
                }

                OutlinedButton(
                    onClick = onNavigateToArchive,
                    border = BorderStroke(1.dp, OfficialColorSkyBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("profile_open_archive_btn")
                ) {
                    Text(
                        text = "📚 সংগ্রহশালা",
                        color = OfficialColorSkyBlue,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            snapshot.badges.forEach { badgeItem ->
                val accentColor = resolveBadgeOfficialColor(badgeItem.badge)
                val isUnlocked = badgeItem.isUnlocked

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .testTag("badge_item_${badgeItem.badge.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = OfficialColorPureWhite,
                    border = BorderStroke(
                        width = if (isUnlocked) 1.5.dp else 1.dp,
                        color = if (isUnlocked) accentColor.copy(alpha = 0.65f) else PremiumCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Badge Icon Circle
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isUnlocked) accentColor.copy(alpha = 0.14f)
                                    else PremiumCardBorder.copy(alpha = 0.45f)
                                )
                                .border(
                                    1.dp,
                                    if (isUnlocked) accentColor else PremiumCardBorder,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isUnlocked) {
                                Text(text = badgeItem.badge.iconEmoji, fontSize = 22.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "লক করা ব্যাজ",
                                    tint = PremiumSecondaryText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = badgeItem.badge.titleBn,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = if (isUnlocked) accentColor else PremiumSecondaryText
                                )

                                if (isUnlocked) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = OfficialColorGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "অর্জিত (${badgeItem.unlockDateBn})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OfficialColorGreen
                                        )
                                    }
                                } else {
                                    val curProgBn = StreakManager.toBengaliDigits(badgeItem.currentProgress)
                                    val tarProgBn = StreakManager.toBengaliDigits(badgeItem.targetProgress)
                                    Text(
                                        text = "$curProgBn / $tarProgBn",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PremiumSecondaryText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = if (isUnlocked) badgeItem.badge.descriptionBn else "শর্ত: ${badgeItem.badge.unlockConditionBn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isUnlocked) OfficialColorBlack else PremiumSecondaryText
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            LinearProgressIndicator(
                                progress = { badgeItem.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (isUnlocked) accentColor else OfficialColorYellow,
                                trackColor = PremiumCardBorder
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * ৪. Reader Screen-এর জন্য ৪৫ সেকেন্ডের অফলাইন Reading Session Tracker ও স্ট্যাটাস চিপ।
 * ব্যাকগ্রাউন্ডে গেলে বা স্ক্রিন বন্ধ হলে স্বয়ংক্রিয়ভাবে পঠিত সময় সংরক্ষণ করে।
 */
@Composable
fun ReadingStreakSessionBar(
    storyId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val streakManager = remember(context) { StreakManager.getInstance(context) }
    val snapshot by streakManager.snapshotFlow.collectAsState()

    var pendingUnflushedSeconds by remember(storyId) { mutableIntStateOf(0) }

    // প্রতি সেকেন্ডে পঠিত সময় গণনা এবং প্রতি ৫ সেকেন্ডে ও ৪৫ সেকেন্ড পূর্ণ হলেই Local Storage-এ সংরক্ষণ
    LaunchedEffect(storyId) {
        streakManager.refreshMonthAndStreakState()
        while (true) {
            delay(1000L)
            pendingUnflushedSeconds += 1
            val currentTotalToday = snapshot.todayReadingSeconds + pendingUnflushedSeconds
            if (pendingUnflushedSeconds >= 5 || currentTotalToday == StreakManager.READING_THRESHOLD_SECONDS) {
                val toFlush = pendingUnflushedSeconds
                pendingUnflushedSeconds = 0
                streakManager.recordReadingSessionSeconds(addedSeconds = toFlush, storyId = storyId)
            }
        }
    }

    // Lifecycle ও onDispose-এ অবশিষ্ট সেকেন্ড নির্ভুলভাবে সংরক্ষণ
    DisposableEffect(storyId, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (pendingUnflushedSeconds > 0) {
                    val flushNow = pendingUnflushedSeconds
                    pendingUnflushedSeconds = 0
                    streakManager.recordReadingSessionSeconds(addedSeconds = flushNow, storyId = storyId)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (pendingUnflushedSeconds > 0) {
                val flushNow = pendingUnflushedSeconds
                pendingUnflushedSeconds = 0
                streakManager.recordReadingSessionSeconds(addedSeconds = flushNow, storyId = storyId)
            }
        }
    }

    // যদি পড়ার সময় নতুন ব্যাজ আনলক হয়, সাথে সাথে ডায়ালগ দেখানো হবে
    val newlyUnlocked = snapshot.newlyUnlockedBadge
    if (newlyUnlocked != null) {
        BadgeUnlockDialog(
            badgeStatus = newlyUnlocked,
            onAddToProfile = {
                streakManager.addBadgeToProfile(newlyUnlocked.badge.id)
            },
            onSeeLater = {
                streakManager.dismissBadgeUnlockDialog(newlyUnlocked.badge.id)
            }
        )
    }

    val liveTodaySeconds = (snapshot.todayReadingSeconds + pendingUnflushedSeconds)
        .coerceAtMost(if (snapshot.todayCompleted) maxOf(snapshot.todayReadingSeconds, 45) else 45)
    val isDone = snapshot.todayCompleted || liveTodaySeconds >= StreakManager.READING_THRESHOLD_SECONDS

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reader_streak_status_bar"),
        shape = RoundedCornerShape(10.dp),
        color = OfficialColorPureWhite,
        border = BorderStroke(
            1.dp,
            if (isDone) OfficialColorGreen.copy(alpha = 0.45f) else OfficialColorGolden.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = if (isDone) "🔥" else "⏳", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDone) {
                        "আজকের পাঠ লক্ষ্য পূর্ণ! (স্ট্রিক: ${StreakManager.toBengaliDigits(snapshot.currentStreak)} দিন)"
                    } else {
                        "দৈনিক পাঠ স্ট্রিক: ${StreakManager.toBengaliDigits(liveTodaySeconds)} / ৪৫ সেকেন্ড"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppBengaliFontFamily
                    ),
                    color = if (isDone) OfficialColorGreen else OfficialColorBlack
                )
            }

            if (isDone) {
                Text(
                    text = "✓ সম্পন্ন",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorGreen
                )
            }
        }
    }
}
