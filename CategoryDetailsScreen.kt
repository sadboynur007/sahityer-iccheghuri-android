package com.example.ui.screens.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LiteratureCategories
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import com.example.ui.widgets.*

/**
 * SECTION 5 — CATEGORY DETAILS SCREEN (Reference Video 00:09-00:17, 00:23-00:37, 00:41-00:43)
 * - Responsive 3-Column Book Grid (`GridCells.Fixed(3)`)
 * - Lazy Pagination (`PAGE_SIZE = 18` items per page, never loading 1000 items at once)
 * - Strict Data Mapping (Only real views, real verified status, real category/chapters; zero fake ratings)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailsScreen(
    initialCategory: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToBookDetails: (bookType: String, itemId: String) -> Unit,
    onNavigateToHome: () -> Unit = onBack,
    onNavigateToAuthors: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    BackHandler { onBack() }

    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val publishedEbooks by viewModel.publishedEbooks.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val activeCategoriesConfig by viewModel.activeCategoriesConfig.collectAsState()

    var selectedCategory by remember(initialCategory) {
        mutableStateOf(initialCategory.ifBlank { LiteratureCategories.ALL })
    }

    val allCatalogItems = remember(approvedWritings, publishedEbooks, allUsers) {
        LiteratureCatalogItem.buildUnifiedCatalog(
            approvedWritings = approvedWritings,
            publishedEbooks = publishedEbooks,
            allUsers = allUsers
        )
    }

    val availableCategories = remember(allCatalogItems, activeCategoriesConfig) {
        val base = LiteratureCategories.getActiveCategoryNamesForFilter(activeCategoriesConfig)
        val extra = allCatalogItems.map { it.category }.filter { it.isNotBlank() }
        (base + extra).distinct()
    }

    val selectedCategoryItem = remember(selectedCategory, activeCategoriesConfig) {
        LiteratureCategories.resolveCategoryItem(selectedCategory, activeCategoriesConfig)
    }

    val filteredItems = remember(selectedCategory, allCatalogItems) {
        if (selectedCategory == LiteratureCategories.ALL || selectedCategory.isBlank()) {
            allCatalogItems
        } else if (selectedCategory == "ইবুক") {
            allCatalogItems.filter {
                it.bookType == LiteratureCatalogItem.TYPE_EBOOK ||
                    it.category.equals("ইবুক", ignoreCase = true)
            }
        } else {
            allCatalogItems.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()

    // Pagination state: load 18 items at a time on phone, 24 on tablet
    val pageSize = if (adaptiveSpec.isTablet) 24 else 18
    var visibleCount by remember(selectedCategory) { mutableIntStateOf(pageSize) }
    val paginatedItems = remember(filteredItems, visibleCount) {
        filteredItems.take(visibleCount)
    }

    val gridState = rememberLazyGridState()

    // Auto-increment visibleCount when user scrolls near the bottom of the grid
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleIndex >= totalItems - 6
        }
    }

    LaunchedEffect(shouldLoadMore, filteredItems.size) {
        if (shouldLoadMore && visibleCount < filteredItems.size) {
            visibleCount = (visibleCount + pageSize).coerceAtMost(filteredItems.size)
        }
    }

    CategoryDetailsContent(
        selectedCategory = selectedCategory,
        selectedCategoryItem = selectedCategoryItem,
        availableCategories = availableCategories,
        filteredItems = filteredItems,
        paginatedItems = paginatedItems,
        visibleCount = visibleCount,
        gridState = gridState,
        adaptiveSpec = adaptiveSpec,
        onSelectCategory = { selectedCategory = it },
        onLoadMore = { visibleCount = (visibleCount + pageSize).coerceAtMost(filteredItems.size) },
        onBack = onBack,
        onNavigateToBookDetails = onNavigateToBookDetails,
        onNavigateToHome = onNavigateToHome,
        onNavigateToAuthors = onNavigateToAuthors,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToProfile = onNavigateToProfile
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryDetailsContent(
    selectedCategory: String,
    selectedCategoryItem: com.example.data.model.LiteratureCategoryItem,
    availableCategories: List<String>,
    filteredItems: List<LiteratureCatalogItem>,
    paginatedItems: List<LiteratureCatalogItem>,
    visibleCount: Int,
    gridState: LazyGridState = rememberLazyGridState(),
    adaptiveSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec(),
    onSelectCategory: (String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onBack: () -> Unit = {},
    onNavigateToBookDetails: (bookType: String, itemId: String) -> Unit = { _, _ -> },
    onNavigateToHome: () -> Unit = {},
    onNavigateToAuthors: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    AdaptivePrimaryNavContainer(
        selectedTab = DarkLitBottomTab.CATEGORY,
        onHomeClick = onNavigateToHome,
        onCategoryClick = { /* Already on Category screen */ },
        onAuthorClick = onNavigateToAuthors,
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
                        text = if (selectedCategory == "সকল") "সকল ক্যাটাগরি" else selectedCategory,
                        color = DarkLitTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("category_details_back_btn")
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(DarkLitBgPrimary)
                .testTag("category_details_screen")
        ) {
            val tabletMaxContentWidth = 1120.dp
            val tabletHorizontalInset = if (adaptiveSpec.isTablet && maxWidth > tabletMaxContentWidth) {
                (maxWidth - tabletMaxContentWidth) / 2f
            } else {
                0.dp
            }
            val horizontalEdgePad = tabletHorizontalInset + if (adaptiveSpec.isTablet) 20.dp else 12.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Horizontal Category Filter Pills
                LazyRow(
                    contentPadding = PaddingValues(
                        horizontal = if (adaptiveSpec.isTablet) horizontalEdgePad else 14.dp,
                        vertical = if (adaptiveSpec.isTablet) 10.dp else 8.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 10.dp else 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(availableCategories, key = { _, it -> it }) { index, cat ->
                        val isSelected = cat == selectedCategory
                        val categoryAccentColor = remember(cat, index) {
                            resolveCategoryNineColor(cat, index)
                        }
                        Surface(
                            onClick = { onSelectCategory(cat) },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) DarkLitNeonMagenta else PureWhiteCardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) DarkLitNeonMagenta else PureWhiteCardBorder
                            ),
                            modifier = Modifier.testTag("category_chip_$cat")
                        ) {
                            Text(
                                text = cat,
                                color = if (isSelected) Color.White else categoryAccentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (adaptiveSpec.isTablet) 13.5.sp else 12.5.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Category Banner & Icon Header Card when a specific category is selected (or if custom banner exists)
                if (selectedCategory != LiteratureCategories.ALL || selectedCategoryItem.bannerImageUrl.isNotBlank()) {
                    DarkCategoryBannerHeaderCard(
                        categoryItem = selectedCategoryItem,
                        itemCount = filteredItems.size,
                        modifier = Modifier.padding(
                            horizontal = horizontalEdgePad,
                            vertical = if (adaptiveSpec.isTablet) 6.dp else 4.dp
                        )
                    )
                }

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                            .testTag("category_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = DarkLitNeonMagenta.copy(alpha = 0.75f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "‘$selectedCategory’ বিভাগে এখনো কোনো বই বা লেখা প্রকাশিত হয়নি।",
                                color = DarkLitTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "অন্য একটি ক্যাটাগরি নির্বাচন করে দেখুন।",
                                color = DarkLitTextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Phone (< 600.dp): Fixed 3-Column Book Grid untouched.
                    // Tablet (>= 600.dp): Adaptive Grid respecting card aspect ratio and readability.
                    LazyVerticalGrid(
                        columns = if (adaptiveSpec.isTablet) {
                            GridCells.Adaptive(minSize = adaptiveSpec.categoryGridMinCellSize)
                        } else {
                            GridCells.Fixed(3)
                        },
                        state = gridState,
                        contentPadding = PaddingValues(
                            horizontal = horizontalEdgePad,
                            vertical = if (adaptiveSpec.isTablet) 14.dp else 10.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 14.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 18.dp else 16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("category_3col_grid")
                    ) {
                        items(
                            items = paginatedItems,
                            key = { "${it.bookType}_${it.id}" }
                        ) { item ->
                            CategoryGridBookItem(
                                item = item,
                                onClick = { onNavigateToBookDetails(item.bookType, item.id) },
                                isTablet = adaptiveSpec.isTablet
                            )
                        }

                        if (visibleCount < filteredItems.size) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkLitNeonMagenta),
                                        modifier = Modifier.testTag("category_load_more_btn")
                                    ) {
                                        Text(
                                            text = "আরও লোড করুন (${filteredItems.size - visibleCount}টি বাকি)",
                                            color = DarkLitNeonMagenta,
                                            fontWeight = FontWeight.Bold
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
    }
}

@Composable
fun CategoryGridBookItem(
    item: LiteratureCatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val categoryAccentColor = remember(item.category) {
        resolveCategoryNineColor(item.category)
    }
    val cardShape = RoundedCornerShape(if (isTablet) 12.dp else 10.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(PureWhiteCardBg)
            .then(
                if (isTablet) {
                    Modifier.border(1.dp, PureWhiteCardBorder, cardShape)
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(if (isTablet) 8.dp else 6.dp)
            .testTag("category_grid_item_${item.id}")
    ) {
        // Portrait Cover + Bottom-Left Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(10.dp))
        ) {
            DarkLiteratureCoverArt(
                title = item.title,
                authorName = item.authorName,
                category = item.category,
                coverUrl = item.coverUrl,
                cornerRadius = 10.dp,
                compactText = true,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom-left real category or chapter badge
            val badgeText = if (item.bookType == LiteratureCatalogItem.TYPE_EBOOK && (item.realChapterCount ?: 0) > 0) {
                "${item.realChapterCount} অধ্যায়"
            } else {
                item.category
            }

            Surface(
                color = PureWhiteCardBg,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = badgeText,
                    color = categoryAccentColor,
                    fontSize = if (isTablet) 10.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isTablet) 8.dp else 6.dp))

        // Book Title (up to 2 lines, Pure Black)
        Text(
            text = item.title,
            color = PureBlackCardText,
            fontWeight = FontWeight.Bold,
            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
            fontSize = if (isTablet) 13.5.sp else 13.sp,
            lineHeight = if (isTablet) 17.sp else 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        // Author Name + Real Verified Tick
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = item.authorName,
                color = PureBlackCardText,
                fontSize = if (isTablet) 11.5.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (item.isAuthorVerified) {
                Spacer(modifier = Modifier.width(3.dp))
                RealVerifiedAuthorBadge(isVerified = true, size = 12.5.dp)
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Bottom Metric Row: Real Views (for Writing) or Chapter Count (for Ebook)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (item.realViews != null) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "ভিউ",
                    tint = PureBlackCardText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "${item.realViews}",
                    color = PureBlackCardText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            } else if (item.realChapterCount != null) {
                Text(
                    text = "ইবুক • ${item.realChapterCount}টি অধ্যায়",
                    color = PureBlackCardText,
                    fontSize = 10.5.sp
                )
            }
        }
    }
}
