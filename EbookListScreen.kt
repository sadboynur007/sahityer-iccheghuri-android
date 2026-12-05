package com.example.ui.screens.ebook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Ebook
import com.example.ui.MainViewModel
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EbookListScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToReader: (String) -> Unit,
    onNavigateToPdfBuilder: () -> Unit = {}
) {
    val publishedEbooks by viewModel.publishedEbooks.collectAsState(initial = emptyList())
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("সব") }

    val categories = remember(publishedEbooks) {
        val predefined = listOf("সব", "উপন্যাস", "গল্পগ্রন্থ", "কবিতা সংকলন", "প্রবন্ধ", "নাটক", "শিশু-কিশোর")
        val fromBooks = publishedEbooks.map { it.category }.filter { it.isNotBlank() }
        (predefined + fromBooks).distinct()
    }

    val filteredEbooks = remember(publishedEbooks, searchQuery, selectedCategory) {
        publishedEbooks.filter { ebook ->
            val matchCat = selectedCategory == "সব" || ebook.category.equals(selectedCategory, ignoreCase = true)
            val matchSearch = searchQuery.isBlank() ||
                    ebook.title.contains(searchQuery, ignoreCase = true) ||
                    ebook.authorName.contains(searchQuery, ignoreCase = true) ||
                    ebook.description.contains(searchQuery, ignoreCase = true)
            matchCat && matchSearch
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "📚 ইবুক সংকলন",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                )
                            )
                            Text(
                                text = "${publishedEbooks.size} টি বই উপলব্ধ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ebook_list_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onNavigateToPdfBuilder,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("ebook_list_open_pdf_builder_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF বই তৈরি",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val containerMaxWidth = when {
            adaptiveSpec.isCompact -> Dp.Unspecified
            adaptiveSpec.isMedium -> 840.dp
            else -> 1120.dp
        }
        val horizontalPad = if (adaptiveSpec.isTablet) 24.dp else 16.dp
        val gridMinCellSize = when {
            adaptiveSpec.isCompact -> 165.dp
            adaptiveSpec.isMedium -> 190.dp
            else -> 200.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search Input Field & Category Chips
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .adaptiveMaxWidth(containerMaxWidth)
                            .testTag("ebook_list_header_adaptive_container")
                            .padding(horizontal = horizontalPad, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ebook_search_input"),
                            placeholder = { Text("বইয়ের নাম, লেখক বা বিষয় খুঁজুন...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "খুঁজুন",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "পরিষ্কার করুন"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Category Filter Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 6.dp)
                        ) {
                            items(categories) { category ->
                                val isSelected = category == selectedCategory
                                val catColor = remember(category) {
                                    com.example.ui.theme.resolveCategoryNineColor(category)
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = category },
                                    label = {
                                        Text(
                                            text = category,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = com.example.ui.theme.PureWhiteCardBg,
                                        labelColor = catColor,
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Book Cards List / Grid
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .adaptiveMaxWidth(containerMaxWidth)
                        .fillMaxHeight()
                        .testTag("ebook_list_adaptive_container")
                ) {
                    if (filteredEbooks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank()) "কোনো বই খুঁজে পাওয়া যায়নি" else "বর্তমানে কোনো প্রকাশিত ইবুক নেই",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "শীঘ্রই নতুন নতুন ইবুক এখানে যুক্ত করা হবে। সাহিত্য অঙ্গনের সাথেই থাকুন!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = gridMinCellSize),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("ebook_list_grid"),
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filteredEbooks, key = { it.ebookId }) { ebook ->
                                EbookCardItem(
                                    ebook = ebook,
                                    isTablet = adaptiveSpec.isTablet,
                                    onReadClick = { onNavigateToReader(ebook.ebookId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EbookCardItem(
    ebook: Ebook,
    isTablet: Boolean = false,
    onReadClick: () -> Unit
) {
    val categoryAccentColor = remember(ebook.category) {
        com.example.ui.theme.resolveCategoryNineColor(ebook.category.ifBlank { "ইবুক" })
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReadClick() }
            .testTag("ebook_card_${ebook.ebookId}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            // Book Cover Image Container
            val coverModifier = if (isTablet) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            }
            Box(
                modifier = coverModifier
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            ) {
                if (ebook.coverImage.isNotBlank()) {
                    AsyncImage(
                        model = ebook.coverImage,
                        contentDescription = "বইয়ের প্রচ্ছদ: ${ebook.title}",
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(2.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    // Fallback Book Cover Design
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = categoryAccentColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = ebook.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Category Badge (Top Right)
                Surface(
                    color = com.example.ui.theme.PureWhiteCardBg,
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = ebook.category,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = categoryAccentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Book Details
            Column(modifier = Modifier.padding(12.dp)) {
                // Book Title
                Text(
                    text = ebook.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                        fontSize = 16.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = com.example.ui.theme.PureBlackCardText
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Author Name
                Text(
                    text = "লেখক: ${ebook.authorName}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = com.example.ui.theme.PureBlackCardText
                )

                // Description (Short)
                if (ebook.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ebook.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = com.example.ui.theme.PureBlackCardText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // “বই পড়ুন” Button (# Explicitly required in prompt)
                Button(
                    onClick = onReadClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("read_ebook_btn_${ebook.ebookId}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "বই পড়ুন",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
