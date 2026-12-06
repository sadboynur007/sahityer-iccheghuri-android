package com.example.ui.widgets

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.BannerModel
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.util.BannerImageCompressionUtil
import kotlinx.coroutines.delay

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PromotionalBannerCarousel(
    banners: List<BannerModel>,
    onInternalRouteClick: (String) -> Unit = {},
    onNavigateToBannerDetails: ((BannerModel) -> Unit)? = null,
    autoSlideDelayMillis: Long = 4000L,
    modifier: Modifier = Modifier
) {
    val activeValidBanners = remember(banners) {
        BannerModel.filterAndSortActiveBanners(banners)
    }

    if (activeValidBanners.isEmpty()) {
        return
    }

    val context = LocalContext.current
    val pageCount = activeValidBanners.size
    val pagerState = rememberPagerState(
        initialPage = 0,
        initialPageOffsetFraction = 0f,
        pageCount = { pageCount }
    )

    var selectedBannerForDetails by remember { mutableStateOf<BannerModel?>(null) }

    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val isPressed by pagerState.interactionSource.collectIsPressedAsState()

    // Reset current page safely if banner count shrinks
    LaunchedEffect(pageCount) {
        if (pagerState.currentPage >= pageCount && pageCount > 0) {
            pagerState.scrollToPage(0, 0f)
        }
    }

    // Automatic sliding every 4 seconds when 2 or more active banners exist (paused while details dialog is open)
    LaunchedEffect(pageCount, isDragged, isPressed, selectedBannerForDetails != null) {
        if (pageCount > 1 && !isDragged && !isPressed && selectedBannerForDetails == null) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            if (pagerState.currentPageOffsetFraction != 0f) {
                val target = pagerState.settledPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                pagerState.animateScrollToPage(page = target, pageOffsetFraction = 0f)
            }
            while (true) {
                delay(autoSlideDelayMillis)
                if (!isDragged && !isPressed && selectedBannerForDetails == null && pageCount > 1) {
                    snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                    val nextPage = (pagerState.settledPage + 1) % pageCount
                    try {
                        pagerState.animateScrollToPage(
                            page = nextPage,
                            pageOffsetFraction = 0f,
                            animationSpec = tween(durationMillis = 550)
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Safe fallback if animation is interrupted
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .testTag("promotional_banner_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fill,
            contentPadding = PaddingValues(horizontal = 0.dp),
            pageSpacing = 0.dp,
            snapPosition = SnapPosition.Center,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .testTag("promotional_banner_pager")
        ) { pageIndex ->
            val banner = activeValidBanners.getOrNull(pageIndex) ?: return@HorizontalPager
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val openDetailsAction = {
                    if (onNavigateToBannerDetails != null) {
                        onNavigateToBannerDetails(banner)
                    } else {
                        selectedBannerForDetails = banner
                    }
                }
                PromotionalBannerSlideItem(
                    banner = banner,
                    onBannerTap = openDetailsAction,
                    onOpenDetails = openDetailsAction
                )
            }
        }

        // Animated page indicator dots when 2+ banners are active
        if (pageCount > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("promotional_banner_indicators"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (index in 0 until pageCount) {
                    val isSelected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 7.dp,
                        animationSpec = tween(durationMillis = 300),
                        label = "dotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) OfficialColorRed else PremiumSecondaryText.copy(alpha = 0.35f),
                        animationSpec = tween(durationMillis = 300),
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }

    selectedBannerForDetails?.let { detailBanner ->
        PromotionalBannerDetailsDialog(
            banner = detailBanner,
            onDismiss = { selectedBannerForDetails = null },
            onActionTap = {
                selectedBannerForDetails = null
                handleBannerTapSafely(
                    context = context,
                    banner = detailBanner,
                    onInternalRouteClick = onInternalRouteClick
                )
            }
        )
    }
}

@Composable
fun PromotionalBannerSlideItem(
    banner: BannerModel,
    onBannerTap: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDetails: (() -> Unit)? = null
) {
    val decodedBitmap = remember(banner.imageBase64) {
        if (banner.imageBase64.isNotBlank()) {
            BannerImageCompressionUtil.decodeBannerBase64ToBitmap(banner.imageBase64)
        } else {
            null
        }
    }

    val triggerDetailsOrTap = {
        if (onOpenDetails != null) {
            onOpenDetails()
        } else {
            onBannerTap()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("promotional_banner_slide_${banner.id}")
    ) {
        // 1. Clean 16:9 Rounded Banner Image Card (No title, subtitle, or long text inside/below the image)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { triggerDetailsOrTap() }
                .testTag("promotional_banner_card_${banner.id}"),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
            colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clipToBounds()
                    .testTag("promotional_banner_image_box_${banner.id}")
            ) {
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = banner.title.ifBlank { "প্রমোশনাল ব্যানার" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (banner.imageUrl.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = banner.imageUrl.trim(),
                        contentDescription = banner.title.ifBlank { "প্রমোশনাল ব্যানার" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            BannerShimmerPlaceholder()
                        },
                        error = {
                            BannerFallbackArtwork(title = banner.title)
                        }
                    )
                } else {
                    BannerFallbackArtwork(title = banner.title)
                }
            }
        }

        // 2. Single Compact Bottom-Right "📖 বিস্তারিত দেখুন" Pill Button (Uniform height across all slides)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = OfficialColorRed,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { triggerDetailsOrTap() }
                    .testTag("promotional_banner_read_more_${banner.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "বিস্তারিত দেখুন",
                        tint = OfficialColorPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "বিস্তারিত দেখুন",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = OfficialColorPureWhite,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PromotionalBannerDetailsScreen(
    banner: BannerModel?,
    onBack: () -> Unit,
    onInternalRouteClick: (String) -> Unit = {},
    onCustomActionTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("promotional_banner_details_screen"),
        color = OfficialColorPureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top App Bar / Header with Back Button
            Surface(
                color = OfficialColorPureWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("promotional_banner_details_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = OfficialColorBlack
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "প্রমোশনাল ব্যানারের বিস্তারিত",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                color = OfficialColorBlack,
                                fontSize = 18.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("promotional_banner_details_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = OfficialColorRed
                        )
                    }
                }
            }

            HorizontalDivider(color = PremiumCardBorder, thickness = 1.dp)

            if (banner == null) {
                // Safe Fallback if banner is missing
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = OfficialColorSkyBlue,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ব্যানারের তথ্য খুঁজে পাওয়া যায়নি।",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OfficialColorSkyBlue),
                            modifier = Modifier.testTag("promotional_banner_details_close_button")
                        ) {
                            Text("হোমপেজে ফিরে যান", color = OfficialColorSkyBlue)
                        }
                    }
                }
            } else {
                val decodedBitmap = remember(banner.imageBase64) {
                    if (banner.imageBase64.isNotBlank()) {
                        BannerImageCompressionUtil.decodeBannerBase64ToBitmap(banner.imageBase64)
                    } else {
                        null
                    }
                }

                // Scrollable Body: Full 16:9 Image + Full Title + Complete Untruncated Description
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                        .testTag("promotional_banner_details_scroll")
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(PureWhiteCardBg)
                                .testTag("promotional_banner_details_image")
                        ) {
                            if (decodedBitmap != null) {
                                Image(
                                    bitmap = decodedBitmap.asImageBitmap(),
                                    contentDescription = banner.title.ifBlank { "প্রমোশনাল ব্যানার" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (banner.imageUrl.isNotBlank()) {
                                SubcomposeAsyncImage(
                                    model = banner.imageUrl.trim(),
                                    contentDescription = banner.title.ifBlank { "প্রমোশনাল ব্যানার" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = {
                                        BannerShimmerPlaceholder()
                                    },
                                    error = {
                                        BannerFallbackArtwork(title = banner.title)
                                    }
                                )
                            } else {
                                BannerFallbackArtwork(title = banner.title)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Full Title Card / Section (No line limit, no truncation)
                    Text(
                        text = banner.title.ifBlank { "বিশেষ প্রমোশনাল ঘোষণা" },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 29.sp
                        ),
                        color = OfficialColorBlack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promotional_banner_full_title")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Full Detailed Description Card (No maxLines, no ellipsis, full vertical scroll support)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhiteCardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = PureWhiteCardBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "📖 বিস্তারিত বিবরণ",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = CategoryColor8CrimsonRed,
                                    fontSize = 13.5.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = PureWhiteCardBorder)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = banner.subtitle.ifBlank {
                                    "এই প্রমোশনাল ব্যানারটির জন্য অতিরিক্ত বিস্তারিত বিবরণ যুক্ত করা হয়নি।"
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 25.sp
                                ),
                                color = PureBlackCardText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("promotional_banner_full_description")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Bottom Action Bar (Back Button + Optional Internal Route / External Link CTA Button)
                Surface(
                    color = OfficialColorPureWhite,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = PremiumCardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PremiumCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("promotional_banner_details_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = OfficialColorBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ফিরে যান",
                                    color = OfficialColorBlack,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (banner.hasTapAction()) {
                                Button(
                                    onClick = {
                                        if (onCustomActionTap != null) {
                                            onCustomActionTap()
                                        } else {
                                            handleBannerTapSafely(
                                                context = context,
                                                banner = banner,
                                                onInternalRouteClick = onInternalRouteClick
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorRed),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("promotional_banner_details_cta_button")
                                ) {
                                    Text(
                                        text = banner.buttonText.ifBlank { "বিস্তারিত লিঙ্কে যান" },
                                        color = OfficialColorPureWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = OfficialColorPureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PromotionalBannerDetailsDialog(
    banner: BannerModel,
    onDismiss: () -> Unit,
    onActionTap: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("promotional_banner_details_dialog")
        ) {
            PromotionalBannerDetailsScreen(
                banner = banner,
                onBack = onDismiss,
                onCustomActionTap = onActionTap
            )
        }
    }
}


@Composable
private fun BannerShimmerPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhiteCardBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Campaign,
            contentDescription = null,
            tint = CategoryColor2RoyalPurple.copy(alpha = 0.35f),
            modifier = Modifier.size(42.dp)
        )
    }
}

@Composable
private fun BannerFallbackArtwork(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhiteCardBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.BrokenImage,
                contentDescription = null,
                tint = CategoryColor8CrimsonRed.copy(alpha = 0.55f),
                modifier = Modifier.size(36.dp)
            )
            if (title.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    color = PureBlackCardText,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun handleBannerTapSafely(
    context: android.content.Context,
    banner: BannerModel,
    onInternalRouteClick: (String) -> Unit
) {
    try {
        val route = banner.routeName.trim()
        val link = banner.linkUrl.trim()
        when {
            route.isNotBlank() -> {
                onInternalRouteClick(route)
            }
            BannerModel.isValidExternalUrl(link) -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
            else -> {
                // Non-clickable banner: do nothing safely
            }
        }
    } catch (e: Exception) {
        Toast.makeText(context, "লিঙ্কটি খোলা সম্ভব হয়নি", Toast.LENGTH_SHORT).show()
    }
}
