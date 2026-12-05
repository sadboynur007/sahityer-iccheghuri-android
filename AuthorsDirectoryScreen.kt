package com.example.ui.screens.author

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import com.example.ui.widgets.*

data class CommunityAuthorSummary(
    val authorName: String,
    val authorEmail: String,
    val authorId: String,
    val isVerified: Boolean,
    val publishedCount: Int,
    val totalViews: Int
)

/**
 * Authors Directory Screen for the 3rd Tab ("লেখক") of the Premium Dark Bottom Navigation Bar.
 * Uses strictly real data from `activeFeaturedAuthors`, `approvedWritings`, and `allUsers`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorsDirectoryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToClassicAuthor: (String) -> Unit,
    onNavigateToAuthorProfile: (String) -> Unit,
    onNavigateToHome: () -> Unit = onBack,
    onNavigateToCategories: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    BackHandler { onBack() }

    val featuredAuthors by viewModel.activeFeaturedAuthors.collectAsState(initial = emptyList())
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())

    val communityAuthors = remember(approvedWritings, allUsers) {
        approvedWritings
            .groupBy { writing ->
                val cleanEmail = writing.authorEmail.trim().lowercase()
                val cleanName = writing.authorName.trim().ifBlank { "অজ্ঞাত লেখক" }
                cleanEmail.ifBlank { cleanName.lowercase() }
            }
            .map { (_, list) ->
                val sample = list.first()
                val verified = LiteratureCatalogItem.isUserReallyVerified(
                    authorId = sample.authorId,
                    authorEmail = sample.authorEmail,
                    authorName = sample.authorName,
                    allUsers = allUsers
                )
                CommunityAuthorSummary(
                    authorName = sample.authorName.trim().ifBlank { "অজ্ঞাত লেখক" },
                    authorEmail = sample.authorEmail.trim(),
                    authorId = sample.authorId,
                    isVerified = verified,
                    publishedCount = list.size,
                    totalViews = list.sumOf { it.views.coerceAtLeast(0) }
                )
            }
            .sortedWith(compareByDescending<CommunityAuthorSummary> { it.publishedCount }.thenByDescending { it.totalViews })
    }

    AdaptivePrimaryNavContainer(
        selectedTab = DarkLitBottomTab.AUTHOR,
        onHomeClick = onNavigateToHome,
        onCategoryClick = onNavigateToCategories,
        onAuthorClick = { /* Already on Author tab */ },
        onSearchClick = onNavigateToSearch,
        onProfileClick = onNavigateToProfile,
        containerColor = DarkLitBgPrimary
    ) { adaptiveBottomBar ->
    Scaffold(
        containerColor = DarkLitBgPrimary,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "লেখকবৃন্দ",
                        color = DarkLitTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("authors_directory_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = DarkLitTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkLitBgPrimary
                )
            )
        },
        bottomBar = adaptiveBottomBar
    ) { paddingValues ->
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(DarkLitBgPrimary),
            contentAlignment = Alignment.TopCenter
        ) {
        Box(
            modifier = Modifier
                .adaptiveMaxWidth(adaptiveSpec.homeMaxWidth)
                .fillMaxHeight()
                .testTag("authors_directory_adaptive_container")
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("authors_directory_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (featuredAuthors.isNotEmpty()) {
                item {
                    Text(
                        text = "নির্বাচিত চিরায়ত সাহিত্যিক",
                        color = DarkLitNeonMagenta,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                        fontSize = 17.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                val renderClassicAuthorCard: @Composable (com.example.data.model.FeaturedAuthor, Modifier) -> Unit = { author, cardModifier ->
                    Surface(
                        onClick = { onNavigateToClassicAuthor(author.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhiteCardBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                        modifier = cardModifier
                            .fillMaxWidth()
                            .testTag("classic_author_item_${author.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(DarkLitNeonMagenta.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = DarkLitNeonMagenta,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = author.name,
                                    color = PureBlackCardText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (author.shortBio.isNotBlank()) {
                                    Text(
                                        text = author.shortBio,
                                        color = PureBlackCardText,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = PureBlackCardText
                            )
                        }
                    }
                }
                if (adaptiveSpec.isExpanded) {
                    items(
                        items = featuredAuthors.chunked(2),
                        key = { row -> "classic_row_" + row.joinToString("_") { it.id } }
                    ) { rowAuthors ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("authors_directory_classic_two_col_row"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowAuthors.forEach { author ->
                                Box(modifier = Modifier.weight(1f)) {
                                    renderClassicAuthorCard(author, Modifier)
                                }
                            }
                            if (rowAuthors.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(featuredAuthors, key = { "classic_${it.id}" }) { author ->
                        renderClassicAuthorCard(author, Modifier)
                    }
                }
            }

            item {
                Text(
                    text = "সাহিত্যের ইচ্ছেঘুড়ির লেখকবৃন্দ (${communityAuthors.size})",
                    color = DarkLitTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            val renderCommunityAuthorCard: @Composable (CommunityAuthorSummary) -> Unit = { author ->
                Surface(
                    onClick = {
                        if (author.authorEmail.isNotBlank()) {
                            onNavigateToAuthorProfile(author.authorEmail)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCardBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, PureWhiteCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_author_${author.authorName}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DarkLitCardSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = author.authorName,
                                    color = PureBlackCardText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (author.isVerified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    RealVerifiedAuthorBadge(isVerified = true, size = 15.dp)
                                }
                            }
                            Text(
                                text = "প্রকাশিত রচনা: ${author.publishedCount}টি • মোট পাঠ: ${author.totalViews}",
                                color = PureBlackCardText,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = PureBlackCardText
                        )
                    }
                }
            }

            if (adaptiveSpec.isExpanded) {
                itemsIndexed(
                    items = communityAuthors.chunked(2),
                    key = { index, row -> "comm_row_${index}_" + row.joinToString("_") { "${it.authorEmail}_${it.authorName}" } }
                ) { _, rowAuthors ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("authors_directory_community_two_col_row"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowAuthors.forEach { author ->
                            Box(modifier = Modifier.weight(1f)) {
                                renderCommunityAuthorCard(author)
                            }
                        }
                        if (rowAuthors.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = communityAuthors,
                    key = { index, it -> "comm_${index}_${it.authorEmail}_${it.authorName}" }
                ) { _, author ->
                    renderCommunityAuthorCard(author)
                }
            }
        }
        }
        }
    }
    }
}
