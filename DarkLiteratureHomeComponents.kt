package com.example.ui.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Ebook
import com.example.data.model.ImageUrlValidator
import com.example.data.model.LiteratureCategories
import com.example.data.model.LiteratureCategoryItem
import com.example.data.model.User
import com.example.data.model.Writing
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Strictly mapped read-only UI representation of a real Writing or Ebook.
 * Rule #4 (STRICT DATA MAPPING):
 * - No fake 5.0 ratings
 * - No fake dislike counts
 * - No fake "ধারাবাহিক" / "সম্পূর্ণ" status badges
 * - Verified badge ONLY when the author is a real verified user in `allUsers`
 * - View count ONLY from real `Writing.views`
 */
data class LiteratureCatalogItem(
    val id: String,
    val bookType: String, // "writing" or "ebook"
    val title: String,
    val authorName: String,
    val authorEmail: String,
    val authorId: String,
    val isAuthorVerified: Boolean,
    val category: String,
    val coverUrl: String,
    val summaryText: String,
    val realViews: Int?, // Non-null only for Writing
    val realLikes: Int?, // Non-null only for Writing
    val realCommentCount: Int?, // Non-null only for Writing
    val realChapterCount: Int?, // Non-null only for Ebook
    val isBookmarked: Boolean,
    val canBookmark: Boolean,
    val timestampMillis: Long
) {
    companion object {
        const val TYPE_WRITING = "writing"
        const val TYPE_EBOOK = "ebook"

        fun isUserReallyVerified(
            authorId: String,
            authorEmail: String,
            authorName: String,
            allUsers: List<User>
        ): Boolean {
            if (allUsers.isEmpty()) return false
            val cleanId = authorId.trim()
            val cleanEmail = authorEmail.trim().lowercase()
            val cleanName = authorName.trim()

            val matchedUser = allUsers.firstOrNull { u ->
                (cleanId.isNotBlank() && u.id == cleanId) ||
                    (cleanEmail.isNotBlank() && u.email.trim().lowercase() == cleanEmail) ||
                    (cleanName.isNotBlank() && (u.name.trim().equals(cleanName, ignoreCase = true) || u.penName.trim().equals(cleanName, ignoreCase = true)))
            }
            return matchedUser != null && (
                matchedUser.isVerifiedMember ||
                    matchedUser.isAdminUser() ||
                    matchedUser.isLifetimeAccess() ||
                    matchedUser.isMembershipActive()
                )
        }

        fun fromWriting(writing: Writing, allUsers: List<User>): LiteratureCatalogItem {
            val verified = isUserReallyVerified(
                authorId = writing.authorId,
                authorEmail = writing.authorEmail,
                authorName = writing.authorName,
                allUsers = allUsers
            )
            return LiteratureCatalogItem(
                id = writing.id,
                bookType = TYPE_WRITING,
                title = writing.title.ifBlank { "শিরোনামহীন রচনা" },
                authorName = writing.authorName.ifBlank { "অজ্ঞাত লেখক" },
                authorEmail = writing.authorEmail,
                authorId = writing.authorId,
                isAuthorVerified = verified,
                category = writing.category.ifBlank { "অন্যান্য" },
                coverUrl = writing.coverPhotoUrl.trim(),
                summaryText = writing.content.trim(),
                realViews = writing.views.coerceAtLeast(0),
                realLikes = writing.likes.coerceAtLeast(0),
                realCommentCount = writing.commentCount.coerceAtLeast(0),
                realChapterCount = null,
                isBookmarked = writing.isBookmarked,
                canBookmark = true,
                timestampMillis = writing.approvalDate ?: writing.submitDate
            )
        }

        fun fromEbook(ebook: Ebook, allUsers: List<User>): LiteratureCatalogItem {
            val verified = isUserReallyVerified(
                authorId = "",
                authorEmail = "",
                authorName = ebook.authorName,
                allUsers = allUsers
            )
            return LiteratureCatalogItem(
                id = ebook.ebookId,
                bookType = TYPE_EBOOK,
                title = ebook.title.ifBlank { "শিরোনামহীন ইবুক" },
                authorName = ebook.authorName.ifBlank { "সাহিত্যের ইচ্ছেঘুড়ি" },
                authorEmail = "",
                authorId = "",
                isAuthorVerified = verified,
                category = ebook.category.ifBlank { "ইবুক" },
                coverUrl = ebook.coverImage.trim(),
                summaryText = ebook.description.ifBlank { ebook.preface }.trim(),
                realViews = null,
                realLikes = null,
                realCommentCount = null,
                realChapterCount = ebook.chapters.size,
                isBookmarked = false,
                canBookmark = false,
                timestampMillis = ebook.updatedAt.takeIf { it > 0L } ?: ebook.createdAt
            )
        }

        fun buildUnifiedCatalog(
            approvedWritings: List<Writing>,
            publishedEbooks: List<Ebook>,
            allUsers: List<User>
        ): List<LiteratureCatalogItem> {
            val ebookItems = publishedEbooks.map { fromEbook(it, allUsers) }
            val writingItems = approvedWritings.map { fromWriting(it, allUsers) }
            return (ebookItems + writingItems).sortedByDescending { it.timestampMillis }
        }

        fun formatCompactCount(count: Int): String {
            return when {
                count >= 1000 -> String.format(java.util.Locale.US, "%.1fk", count / 1000.0)
                else -> count.toString()
            }
        }
    }
}

/**
 * Local Placeholder & Network Cover Renderer for Book Cards.
 * When `coverUrl` is blank, renders a rich Dark Maroon/Plum literary cover placeholder
 * matching the Reference Video (`00:23` - `00:30`).
 */
@Composable
fun DarkLiteratureCoverArt(
    title: String,
    authorName: String,
    category: String,
    coverUrl: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    compactText: Boolean = false
) {
    val categoryAccent = remember(category, title) {
        resolveCategoryNineColor(category.ifBlank { title })
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    listOf(
                        categoryAccent.copy(alpha = 0.10f),
                        OfficialColorPureWhite,
                        categoryAccent.copy(alpha = 0.05f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = categoryAccent.copy(alpha = 0.28f),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        // Always render stylized placeholder underneath so network failure or empty URL looks polished
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compactText) 8.dp else 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = categoryAccent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = category.takeIf { it.isNotBlank() } ?: "সাহিত্য",
                    color = categoryAccent,
                    fontSize = if (compactText) 8.5.sp else 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = categoryAccent,
                    modifier = Modifier.size(if (compactText) 18.dp else 22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = OfficialColorBlack,
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = if (compactText) 11.sp else 12.5.sp,
                    lineHeight = if (compactText) 14.sp else 16.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = authorName,
                color = PremiumSecondaryText,
                fontSize = if (compactText) 8.5.sp else 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        val validRemoteOrLocalCover = remember(coverUrl) {
            val trimmed = coverUrl.trim()
            trimmed.isNotEmpty() && (ImageUrlValidator.isValidHttpsUrlSyntax(trimmed) || trimmed.startsWith("/"))
        }
        if (validRemoteOrLocalCover) {
            AsyncImage(
                model = coverUrl.trim(),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/**
 * Blue Verified Tick Icon — ONLY shown when `isVerified == true`.
 */
@Composable
fun RealVerifiedAuthorBadge(
    isVerified: Boolean,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    if (!isVerified) return
    Icon(
        imageVector = Icons.Default.Verified,
        contentDescription = "ভেরিফায়েড লেখক",
        tint = DarkLitVerifiedBlue,
        modifier = modifier
            .size(size)
            .testTag("verified_author_badge")
    )
}

const val FEATURED_BOOK_AUTOPLAY_INTERVAL_MS = 4000L

internal fun calculateNextFeaturedBookPage(currentPage: Int, pageCount: Int): Int {
    if (pageCount <= 1) return 0
    val safeCurrent = currentPage.coerceIn(0, pageCount - 1)
    return (safeCurrent + 1) % pageCount
}

/**
 * SECTION 4.2 — FEATURED BOOK CAROUSEL (Reference Video 00:00-00:08, 00:18-00:22)
 */
@Composable
fun DarkFeaturedLiteratureCarousel(
    items: List<LiteratureCatalogItem>,
    onReadClick: (LiteratureCatalogItem) -> Unit,
    onBookmarkClick: (LiteratureCatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val featuredList = remember(items) { items.take(6) }
    if (featuredList.isEmpty()) return

    val latestFeaturedList by rememberUpdatedState(featuredList)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { latestFeaturedList.size }
    )

    // Keep currentPage within valid bounds if Firebase updates and shrinks the Featured Book list
    LaunchedEffect(featuredList.size) {
        if (featuredList.isNotEmpty() && pagerState.currentPage >= featuredList.size) {
            pagerState.scrollToPage(0)
        }
    }

    // Pause AutoPlay when App is in Background and Resume when in Foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppInForeground by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isAppInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Track physical user touch/drag only (never cancels programmatic animateScrollToPage)
    val isUserDragging by pagerState.interactionSource.collectIsDraggedAsState()

    // Single safe AutoPlay loop: advances every 4 seconds, wraps around from last slide to first,
    // pauses during user swipe or background state, and never runs when size <= 1.
    LaunchedEffect(featuredList.size, isUserDragging, isAppInForeground) {
        if (featuredList.size <= 1 || isUserDragging || !isAppInForeground) {
            return@LaunchedEffect
        }
        while (isActive) {
            delay(FEATURED_BOOK_AUTOPLAY_INTERVAL_MS)
            val totalPages = latestFeaturedList.size
            if (totalPages > 1 && !isUserDragging && isAppInForeground) {
                while (pagerState.isScrollInProgress && !isUserDragging && isActive) {
                    delay(50L)
                }
                if (!isUserDragging && isAppInForeground && isActive) {
                    val next = calculateNextFeaturedBookPage(pagerState.currentPage, totalPages)
                    try {
                        pagerState.animateScrollToPage(
                            page = next,
                            animationSpec = tween(durationMillis = 550)
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        // Safe fallback if layout is mid-measure during dynamic list update
                    }
                }
            }
        }
    }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val horizontalPad = if (adaptiveSpec.isTablet) 20.dp else 16.dp
    val coverWidth = if (adaptiveSpec.isTablet) 122.dp else 110.dp
    val coverHeight = if (adaptiveSpec.isTablet) 178.dp else 162.dp
    val cardInternalPadding = if (adaptiveSpec.isTablet) 16.dp else 14.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .testTag("dark_featured_book_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!adaptiveSpec.isTablet) {
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fill,
                key = { page ->
                    val item = featuredList.getOrNull(page)
                    if (item != null) "${item.bookType}_${item.id}" else "page_$page"
                },
                contentPadding = PaddingValues(horizontal = 0.dp),
                pageSpacing = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
            ) { page ->
                val item = featuredList.getOrNull(page) ?: return@HorizontalPager
                FeaturedCarouselBookCard(
                    item = item,
                    onReadClick = onReadClick,
                    onBookmarkClick = onBookmarkClick,
                    coverWidth = coverWidth,
                    coverHeight = coverHeight,
                    cardInternalPadding = cardInternalPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("featured_carousel_tablet_layout")
            ) {
                val availableWidth = maxWidth
                val cardSpacing = 16.dp
                if (featuredList.size == 1) {
                    val item = featuredList.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad),
                        contentAlignment = Alignment.Center
                    ) {
                        FeaturedCarouselBookCard(
                            item = item,
                            onReadClick = onReadClick,
                            onBookmarkClick = onBookmarkClick,
                            coverWidth = coverWidth,
                            coverHeight = coverHeight,
                            cardInternalPadding = cardInternalPadding,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        )
                    }
                } else {
                    val pageWidth = if (adaptiveSpec.isExpanded && availableWidth >= 820.dp) {
                        ((availableWidth - horizontalPad * 2 - cardSpacing) / 2f).coerceAtLeast(360.dp)
                    } else {
                        minOf(480.dp, (availableWidth - horizontalPad * 2) * 0.78f).coerceAtLeast(320.dp)
                    }
                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(pageWidth),
                        key = { page ->
                            val item = featuredList.getOrNull(page)
                            if (item != null) "${item.bookType}_${item.id}" else "page_$page"
                        },
                        contentPadding = PaddingValues(horizontal = horizontalPad),
                        pageSpacing = cardSpacing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clipToBounds()
                    ) { page ->
                        val item = featuredList.getOrNull(page) ?: return@HorizontalPager
                        FeaturedCarouselBookCard(
                            item = item,
                            onReadClick = onReadClick,
                            onBookmarkClick = onBookmarkClick,
                            coverWidth = coverWidth,
                            coverHeight = coverHeight,
                            cardInternalPadding = cardInternalPadding,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Smooth Page Indicator Dots (Reference Video style)
        if (featuredList.size > 1) {
            val activeSlideIndex = pagerState.currentPage.coerceIn(0, featuredList.size - 1)
            Spacer(modifier = Modifier.height(if (adaptiveSpec.isTablet) 12.dp else 10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("featured_carousel_pagination_dots")
            ) {
                repeat(featuredList.size) { index ->
                    val isSelected = activeSlideIndex == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 8.dp,
                        animationSpec = tween(250),
                        label = "dotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) DarkLitNeonMagenta else Color(0xFFB0A8BA).copy(alpha = 0.55f),
                        animationSpec = tween(250),
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(50))
                            .background(dotColor)
                            .testTag("featured_carousel_dot_$index")
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedCarouselBookCard(
    item: LiteratureCatalogItem,
    onReadClick: (LiteratureCatalogItem) -> Unit,
    onBookmarkClick: (LiteratureCatalogItem) -> Unit,
    coverWidth: Dp,
    coverHeight: Dp,
    cardInternalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val categoryAccentColor = remember(item.category) {
        resolveCategoryNineColor(item.category)
    }
    Card(
        modifier = modifier
            .heightIn(min = 190.dp)
            .clickable { onReadClick(item) }
            .testTag("featured_carousel_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 190.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            PureWhiteCardBg,
                            PureWhiteCardBg,
                            PureWhiteCardBg
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = PureWhiteCardBorder,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(cardInternalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Portrait Book Cover
            DarkLiteratureCoverArt(
                title = item.title,
                authorName = item.authorName,
                category = item.category,
                coverUrl = item.coverUrl,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .width(coverWidth)
                    .height(coverHeight)
                    .shadow(6.dp, RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Right: Title, Author + Verified Tick, Real Metadata, Read & Bookmark Buttons
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.title,
                    color = PureBlackCardText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        lineHeight = 23.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.authorName,
                        color = PureBlackCardText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isAuthorVerified) {
                        Spacer(modifier = Modifier.width(5.dp))
                        RealVerifiedAuthorBadge(isVerified = true, size = 16.dp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real Metadata Row (Views or Chapters + Category)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.realViews != null) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "ভিউ",
                            tint = PureBlackCardText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = LiteratureCatalogItem.formatCompactCount(item.realViews),
                            color = PureBlackCardText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "•", color = PureBlackCardText, fontSize = 12.sp)
                    } else if (item.realChapterCount != null && item.realChapterCount > 0) {
                        Text(
                            text = "${item.realChapterCount} অধ্যায়",
                            color = PureBlackCardText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "•", color = PureBlackCardText, fontSize = 12.sp)
                    }

                    Text(
                        text = item.category,
                        color = categoryAccentColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons Row: Pill Read Button + Circular Bookmark Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onReadClick(item) },
                        shape = RoundedCornerShape(50),
                        color = PureWhiteCardBg,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            PureWhiteCardBorder
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("featured_read_btn_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(text = "📖", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "পড়ুন",
                                color = PureBlackCardText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (item.canBookmark) {
                        Surface(
                            onClick = { onBookmarkClick(item) },
                            shape = CircleShape,
                            color = PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                PureWhiteCardBorder
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("featured_bookmark_btn_${item.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (item.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "বুকমার্ক",
                                    tint = if (item.isBookmarked) DarkLitNeonMagenta else PureBlackCardText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Section Header with Left Neon Pink Accent Bar + Title + "সব দেখুন >"
 */
@Composable
fun DarkLitSectionHeader(
    title: String,
    onViewAllClick: (() -> Unit)? = null,
    viewAllTestTag: String = "section_view_all"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(OfficialColorPurple, OfficialColorSkyBlue)
                        )
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = OfficialColorBlack,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = 20.sp
                )
            )
        }

        if (onViewAllClick != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onViewAllClick() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag(viewAllTestTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "সব দেখুন",
                    color = OfficialColorSkyBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "সব দেখুন",
                    tint = OfficialColorSkyBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * SECTION 4.3 — CATEGORIES (PREMIUM STORY STYLE)
 * Circular Image + Thick Neon Pink/Magenta Ring + Inner White Border + Pill-Shaped Category Name
 * Matches Reference Screenshot & Screen Recording (00:00-00:08, 00:20, 00:39)
 */
@Composable
fun StoryStyleCategoriesSection(
    categories: List<String>,
    onCategoryClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    categoryItems: List<LiteratureCategoryItem> = emptyList()
) {
    // Combine dynamic/merged LiteratureCategoryItem configs and existing app categories (excluding "সকল")
    val storyItems = remember(categories, categoryItems) {
        val baseMerged = LiteratureCategories.getActiveCategories(categoryItems)
        val resultMap = LinkedHashMap<String, LiteratureCategoryItem>()
        for (item in baseMerged) {
            if (item.name.isNotBlank() && item.name != LiteratureCategories.ALL) {
                resultMap[item.name.trim()] = item
            }
        }
        for (catName in categories) {
            val clean = catName.trim()
            if (clean.isNotBlank() && clean != LiteratureCategories.ALL && !resultMap.containsKey(clean)) {
                resultMap[clean] = LiteratureCategories.resolveCategoryItem(clean, baseMerged)
            }
        }
        resultMap.values.toList()
    }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("story_categories_section")
    ) {
        DarkLitSectionHeader(
            title = "Categories",
            onViewAllClick = onViewAllClick,
            viewAllTestTag = "categories_view_all_btn"
        )

        LazyRow(
            contentPadding = PaddingValues(
                horizontal = if (adaptiveSpec.isTablet) 20.dp else 16.dp,
                vertical = if (adaptiveSpec.isTablet) 8.dp else 6.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 18.dp else 14.dp)
        ) {
            itemsIndexed(storyItems, key = { _, item -> item.name }) { index, catItem ->
                StoryCategoryCircleItem(
                    categoryName = catItem.name,
                    iconImageUrl = catItem.iconImageUrl,
                    onClick = { onCategoryClick(catItem.name) },
                    categoryIndex = index
                )
            }
        }
    }
}

@Composable
fun StoryCategoryCircleItem(
    categoryName: String,
    onClick: () -> Unit,
    iconImageUrl: String = "",
    categoryIndex: Int? = null
) {
    val visualTheme = remember(categoryName) { getCategoryVisualTheme(categoryName) }
    val categoryAccentColor = remember(categoryName, categoryIndex) {
        resolveCategoryNineColor(categoryName, categoryIndex)
    }
    val hasValidIconUrl = remember(iconImageUrl) {
        ImageUrlValidator.isValidHttpsUrlSyntax(iconImageUrl.trim())
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clickable { onClick() }
            .testTag("story_category_$categoryName")
    ) {
        // Outer Category Accent Ring + White Inner Border + Circular Artwork
        Box(
            modifier = Modifier
                .size(78.dp)
                .shadow(
                    elevation = 3.dp,
                    shape = CircleShape,
                    ambientColor = categoryAccentColor,
                    spotColor = categoryAccentColor
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            categoryAccentColor,
                            categoryAccentColor.copy(alpha = 0.80f)
                        )
                    )
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(PureWhiteCardBg)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(PureWhiteCardBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visualTheme.icon,
                        contentDescription = categoryName,
                        tint = categoryAccentColor,
                        modifier = Modifier.size(30.dp)
                    )
                    if (hasValidIconUrl) {
                        AsyncImage(
                            model = iconImageUrl.trim(),
                            contentDescription = categoryName,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        // Pill-shaped Category Name Label (Pure White #FFFFFF + Official 8-Accent Category Title)
        Surface(
            shape = RoundedCornerShape(50),
            color = PureWhiteCardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, PremiumCardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = categoryName,
                color = categoryAccentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

private data class CategoryVisualStyle(
    val gradientColors: List<Color>,
    val icon: ImageVector,
    val iconTint: Color
)

private fun getCategoryVisualTheme(category: String): CategoryVisualStyle {
    return when {
        category.contains("অনুপ্রেরণা") || category.contains("জীবন") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFFF59E0B), Color(0xFF78350F)),
            icon = Icons.Default.WbSunny,
            iconTint = Color(0xFFFFFBEB)
        )
        category.contains("উপন্যাস") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF6D28D9), Color(0xFF1E1B4B)),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            iconTint = Color(0xFFEDE9FE)
        )
        category.contains("কবিতা") || category.contains("ছড়া") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFFBE185D), Color(0xFF4C0519)),
            icon = Icons.Default.AutoAwesome,
            iconTint = Color(0xFFFCE7F3)
        )
        category.contains("গল্প") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF0284C7), Color(0xFF082F49)),
            icon = Icons.Default.MenuBook,
            iconTint = Color(0xFFE0F2FE)
        )
        category.contains("ইসলামিক") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF065F46), Color(0xFF022C22)),
            icon = Icons.Default.NightsStay,
            iconTint = Color(0xFFFDE68A)
        )
        category.contains("জীবনী") || category.contains("স্মৃতি") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF92400E), Color(0xFF451A03)),
            icon = Icons.Default.HistoryEdu,
            iconTint = Color(0xFFFEF3C7)
        )
        category.contains("ইবুক") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF1D4ED8), Color(0xFF172554)),
            icon = Icons.Default.LibraryBooks,
            iconTint = Color(0xFFDBEAFE)
        )
        category.contains("প্রবন্ধ") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF0F766E), Color(0xFF042F2E)),
            icon = Icons.Default.Article,
            iconTint = Color(0xFFCCFBF1)
        )
        category.contains("নাটক") -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF9D174D), Color(0xFF3B0764)),
            icon = Icons.Default.TheaterComedy,
            iconTint = Color(0xFFFCE7F3)
        )
        else -> CategoryVisualStyle(
            gradientColors = listOf(Color(0xFF4338CA), Color(0xFF1E1B4B)),
            icon = Icons.Default.Create,
            iconTint = Color(0xFFE0E7FF)
        )
    }
}

/**
 * SECTION 4.4 & 4.5 — RECENTLY ADDED & POPULAR BOOK HORIZONTAL SECTIONS
 * Strict Data Mapping:
 * - Shows real `realViews` badge at top-left ONLY when `realViews != null`
 * - Shows real `realChapterCount` or ` category ` badge at bottom-left
 * - Shows `📖 পড়ুন` badge at bottom-right
 * - Shows real `isAuthorVerified` blue badge ONLY when verified
 * - Zero fake 5.0 ratings!
 */
@Composable
fun DarkLiteratureBookRowSection(
    title: String,
    items: List<LiteratureCatalogItem>,
    onBookClick: (LiteratureCatalogItem) -> Unit,
    onViewAllClick: (() -> Unit)? = null,
    sectionTestTag: String = "dark_lit_book_row"
) {
    if (items.isEmpty()) return

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (adaptiveSpec.isTablet) 8.dp else 6.dp)
            .testTag(sectionTestTag)
    ) {
        DarkLitSectionHeader(
            title = title,
            onViewAllClick = onViewAllClick,
            viewAllTestTag = "${sectionTestTag}_view_all"
        )

        LazyRow(
            contentPadding = PaddingValues(
                horizontal = if (adaptiveSpec.isTablet) 20.dp else 16.dp,
                vertical = if (adaptiveSpec.isTablet) 6.dp else 4.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 16.dp else 12.dp)
        ) {
            items(items, key = { "${it.bookType}_${it.id}" }) { item ->
                DarkLiteratureHomeBookCard(
                    item = item,
                    onClick = { onBookClick(item) }
                )
            }
        }
    }
}

@Composable
fun DarkLiteratureHomeBookCard(
    item: LiteratureCatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryAccentColor = remember(item.category) {
        resolveCategoryNineColor(item.category)
    }
    Card(
        modifier = modifier
            .width(164.dp)
            .clickable { onClick() }
            .testTag("home_book_card_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    PureWhiteCardBorder,
                    RoundedCornerShape(14.dp)
                )
        ) {
            // Portrait Cover + Overlay Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(6.dp)
            ) {
                DarkLiteratureCoverArt(
                    title = item.title,
                    authorName = item.authorName,
                    category = item.category,
                    coverUrl = item.coverUrl,
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left Pure White View Badge (ONLY when realViews != null)
                if (item.realViews != null) {
                    Surface(
                        color = OfficialColorPureWhite.copy(alpha = 0.94f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PremiumCardBorder),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "ভিউ",
                                tint = OfficialColorSkyBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = LiteratureCatalogItem.formatCompactCount(item.realViews),
                                color = OfficialColorBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Bottom-left Real Type/Chapter Badge & Bottom-right "📖 পড়ুন" Badge
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = OfficialColorPureWhite.copy(alpha = 0.94f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, categoryAccentColor.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        val badgeLabel = if (item.bookType == LiteratureCatalogItem.TYPE_EBOOK && (item.realChapterCount ?: 0) > 0) {
                            "${item.realChapterCount} অধ্যায়"
                        } else {
                            item.category
                        }
                        Text(
                            text = badgeLabel,
                            color = categoryAccentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        color = OfficialColorPureWhite.copy(alpha = 0.94f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OfficialColorSkyBlue.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "📖", fontSize = 10.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "পড়ুন",
                                color = OfficialColorSkyBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Card Footer: Title, Author + Real Verified Tick, Category & Real Likes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.title,
                    color = PureBlackCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.authorName,
                        color = PureBlackCardText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isAuthorVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        RealVerifiedAuthorBadge(isVerified = true, size = 14.dp)
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.category,
                        color = categoryAccentColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if ((item.realLikes ?: 0) > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "পছন্দ",
                                tint = DarkLitNeonMagenta,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${item.realLikes}",
                                color = PureBlackCardText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * SECTION 8 — PREMIUM DARK 5-TAB BOTTOM NAVIGATION BAR
 * Tabs:
 * 1. হোম (Home)
 * 2. ক্যাটাগরি (Category)
 * 3. লেখক (Author)
 * 4. খুঁজুন (Search)
 * 5. প্রোফাইল (Profile)
 */
enum class DarkLitBottomTab {
    HOME,
    CATEGORY,
    AUTHOR,
    SEARCH,
    PROFILE
}

@Composable
fun DarkLiteratureBottomNavBar(
    selectedTab: DarkLitBottomTab,
    onHomeClick: () -> Unit,
    onCategoryClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OfficialColorPureWhite,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dark_literature_bottom_nav")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(OfficialColorPureWhite)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(PremiumCardBorder)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "হোম",
                    icon = Icons.Default.Home,
                    selected = selectedTab == DarkLitBottomTab.HOME,
                    activeColor = OfficialColorSkyBlue,
                    onClick = onHomeClick,
                    testTag = "bottom_nav_home"
                )
                BottomNavItem(
                    label = "ক্যাটাগরি",
                    icon = Icons.Default.GridView,
                    selected = selectedTab == DarkLitBottomTab.CATEGORY,
                    activeColor = OfficialColorPurple,
                    onClick = onCategoryClick,
                    testTag = "bottom_nav_category"
                )
                BottomNavItem(
                    label = "লেখক",
                    icon = Icons.Default.Groups,
                    selected = selectedTab == DarkLitBottomTab.AUTHOR,
                    activeColor = OfficialColorGreen,
                    onClick = onAuthorClick,
                    testTag = "bottom_nav_author"
                )
                BottomNavItem(
                    label = "খুঁজুন",
                    icon = Icons.Default.Search,
                    selected = selectedTab == DarkLitBottomTab.SEARCH,
                    activeColor = OfficialColorGolden,
                    onClick = onSearchClick,
                    testTag = "bottom_nav_search"
                )
                BottomNavItem(
                    label = "প্রোফাইল",
                    icon = Icons.Default.Person,
                    selected = selectedTab == DarkLitBottomTab.PROFILE,
                    activeColor = OfficialColorPink,
                    onClick = onProfileClick,
                    testTag = "bottom_nav_profile"
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) activeColor.copy(alpha = 0.12f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else OfficialColorBlack,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) activeColor else PremiumSecondaryText,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Material 3 NavigationRail shown exclusively on Tablet Medium (>= 600.dp) and
 * Expanded (>= 840.dp) layouts. Uses the exact same tabs, labels, colors, and
 * navigation callbacks as [DarkLiteratureBottomNavBar].
 */
@Composable
fun DarkLiteratureNavigationRail(
    selectedTab: DarkLitBottomTab,
    onHomeClick: () -> Unit,
    onCategoryClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDrawerClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(OfficialColorPureWhite)
            .testTag("tablet_navigation_rail")
    ) {
        NavigationRail(
            containerColor = OfficialColorPureWhite,
            contentColor = OfficialColorBlack,
            windowInsets = NavigationRailDefaults.windowInsets,
            header = if (onDrawerClick != null) {
                {
                    IconButton(
                        onClick = onDrawerClick,
                        modifier = Modifier
                            .padding(top = 8.dp, bottom = 12.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("rail_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "মেনু ড্রয়ার",
                            tint = OfficialColorBlack
                        )
                    }
                }
            } else {
                null
            }
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            TabletNavRailItem(
                label = "হোম",
                icon = Icons.Default.Home,
                selected = selectedTab == DarkLitBottomTab.HOME,
                activeColor = OfficialColorSkyBlue,
                onClick = onHomeClick,
                testTag = "rail_nav_home"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TabletNavRailItem(
                label = "ক্যাটাগরি",
                icon = Icons.Default.GridView,
                selected = selectedTab == DarkLitBottomTab.CATEGORY,
                activeColor = OfficialColorPurple,
                onClick = onCategoryClick,
                testTag = "rail_nav_category"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TabletNavRailItem(
                label = "লেখক",
                icon = Icons.Default.Groups,
                selected = selectedTab == DarkLitBottomTab.AUTHOR,
                activeColor = OfficialColorGreen,
                onClick = onAuthorClick,
                testTag = "rail_nav_author"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TabletNavRailItem(
                label = "খুঁজুন",
                icon = Icons.Default.Search,
                selected = selectedTab == DarkLitBottomTab.SEARCH,
                activeColor = OfficialColorGolden,
                onClick = onSearchClick,
                testTag = "rail_nav_search"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TabletNavRailItem(
                label = "প্রোফাইল",
                icon = Icons.Default.Person,
                selected = selectedTab == DarkLitBottomTab.PROFILE,
                activeColor = OfficialColorPink,
                onClick = onProfileClick,
                testTag = "rail_nav_profile"
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(PremiumCardBorder)
        )
    }
}

@Composable
private fun ColumnScope.TabletNavRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        alwaysShowLabel = true,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = activeColor,
            selectedTextColor = activeColor,
            indicatorColor = activeColor.copy(alpha = 0.14f),
            unselectedIconColor = OfficialColorBlack,
            unselectedTextColor = PremiumSecondaryText
        ),
        modifier = Modifier.testTag(testTag)
    )
}

/**
 * Adaptive primary navigation shell:
 * - On Compact (< 600.dp) phones and narrow split-screen windows: delegates directly
 *   with [DarkLiteratureBottomNavBar] untouched.
 * - On Medium/Expanded (>= 600.dp) tablets: displays [DarkLiteratureNavigationRail]
 *   on the start edge and omits the bottom bar.
 */
@Composable
fun AdaptivePrimaryNavContainer(
    selectedTab: DarkLitBottomTab,
    onHomeClick: () -> Unit,
    onCategoryClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDrawerClick: (() -> Unit)? = null,
    containerColor: Color = DarkLitBgPrimary,
    content: @Composable (bottomBar: @Composable () -> Unit) -> Unit
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    if (!adaptiveSpec.useNavigationRail) {
        content {
            DarkLiteratureBottomNavBar(
                selectedTab = selectedTab,
                onHomeClick = onHomeClick,
                onCategoryClick = onCategoryClick,
                onAuthorClick = onAuthorClick,
                onSearchClick = onSearchClick,
                onProfileClick = onProfileClick
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(containerColor)
        ) {
            DarkLiteratureNavigationRail(
                selectedTab = selectedTab,
                onHomeClick = onHomeClick,
                onCategoryClick = onCategoryClick,
                onAuthorClick = onAuthorClick,
                onSearchClick = onSearchClick,
                onProfileClick = onProfileClick,
                onDrawerClick = onDrawerClick
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                content {}
            }
        }
    }
}

/**
 * Category Banner & Icon Header Card for CategoryDetailsScreen.
 * Renders the category's HTTPS `bannerImageUrl` (with fallback dark literary gradient),
 * circular `iconImageUrl` (with fallback vector icon), `name`, `description`, and item count.
 */
@Composable
fun DarkCategoryBannerHeaderCard(
    categoryItem: LiteratureCategoryItem,
    itemCount: Int,
    modifier: Modifier = Modifier
) {
    val visualTheme = remember(categoryItem.name) { getCategoryVisualTheme(categoryItem.name) }
    val categoryAccentColor = remember(categoryItem.name) {
        resolveCategoryNineColor(categoryItem.name)
    }
    val hasValidBanner = remember(categoryItem.bannerImageUrl) {
        ImageUrlValidator.isValidHttpsUrlSyntax(categoryItem.bannerImageUrl.trim())
    }
    val hasValidIcon = remember(categoryItem.iconImageUrl) {
        ImageUrlValidator.isValidHttpsUrlSyntax(categoryItem.iconImageUrl.trim())
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(PureWhiteCardBg, PureWhiteCardBg)
                )
            )
            .border(
                width = 1.dp,
                color = PureWhiteCardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("category_banner_header_card")
    ) {
        if (hasValidBanner) {
            AsyncImage(
                model = categoryItem.bannerImageUrl.trim(),
                contentDescription = categoryItem.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            // Light scrim so Pure Black text & 9-color category title remain legible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                PureWhiteCardBg.copy(alpha = 0.90f),
                                PureWhiteCardBg.copy(alpha = 0.82f),
                                PureWhiteCardBg.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFAD1457), DarkLitNeonMagenta)
                        )
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(PureWhiteCardBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visualTheme.icon,
                        contentDescription = categoryItem.name,
                        tint = categoryAccentColor,
                        modifier = Modifier.size(28.dp)
                    )
                    if (hasValidIcon) {
                        AsyncImage(
                            model = categoryItem.iconImageUrl.trim(),
                            contentDescription = categoryItem.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = categoryItem.name,
                        color = categoryAccentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = categoryAccentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder)
                    ) {
                        Text(
                            text = "$itemCount টি রচনা",
                            color = PureBlackCardText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = categoryItem.description.ifBlank { "${categoryItem.name} বিভাগের নির্বাচিত সাহিত্য ও বইসমূহ" },
                    color = PureBlackCardText,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

