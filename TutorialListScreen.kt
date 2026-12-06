package com.example.ui.screens.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Tutorial
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialListScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    BackHandler {
        onNavigateBack()
    }

    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val publishedTutorials by viewModel.publishedTutorials.collectAsState(initial = emptyList())
    var selectedCategory by remember { mutableStateOf("সকল") }
    var searchQuery by remember { mutableStateOf("") }
    var playingInAppTutorial by remember { mutableStateOf<Tutorial?>(null) }

    val categories = remember(publishedTutorials) {
        val cats = publishedTutorials.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
        listOf("সকল") + cats
    }

    val filteredTutorials = remember(publishedTutorials, selectedCategory, searchQuery) {
        publishedTutorials.filter { tutorial ->
            val matchesCategory = (selectedCategory == "সকল" || tutorial.category.equals(selectedCategory, ignoreCase = true))
            val matchesSearch = searchQuery.isBlank() ||
                tutorial.title.contains(searchQuery, ignoreCase = true) ||
                tutorial.description.contains(searchQuery, ignoreCase = true) ||
                tutorial.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val containerMaxWidth = when {
        adaptiveSpec.isCompact -> Dp.Unspecified
        adaptiveSpec.isMedium -> 740.dp
        else -> adaptiveSpec.homeMaxWidth
    }

    val headerMaxWidth = when {
        adaptiveSpec.isCompact -> Dp.Unspecified
        adaptiveSpec.isMedium -> 740.dp
        else -> 840.dp
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "🎓 ভিডিও টিউটোরিয়াল",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = OfficialColorBlack
                            )
                            Text(
                                text = "অ্যাপ ব্যবহার ও সাহিত্য প্রকাশনা নির্দেশিকা",
                                style = MaterialTheme.typography.labelSmall,
                                color = PremiumSecondaryText
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("tutorial_list_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = OfficialColorBlack
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = OfficialColorPureWhite
                    )
                )
                HorizontalDivider(color = PremiumCardBorder, thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("tutorial_list_adaptive_container"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .adaptiveMaxWidth(headerMaxWidth)
                        .testTag("tutorial_header_adaptive_container")
                ) {
                    // Search Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhiteCardBg,
                        border = BorderStroke(1.dp, PureWhiteCardBorder)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "টিউটোরিয়াল খুঁজুন...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = OfficialColorSkyBlue
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "মুছুন",
                                            tint = CategoryColor1Black
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tutorial_search_input"),
                            singleLine = true,
                            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                                focusedAccentColor = OfficialColorSkyBlue,
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                    }

                    // Categories Filter Chips
                    if (categories.size > 1) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(categories) { cat ->
                                val isSelected = (selectedCategory == cat)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) OfficialColorPureWhite else PureBlackCardText
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = PureWhiteCardBg,
                                        selectedContainerColor = OfficialColorSkyBlue,
                                        selectedLabelColor = OfficialColorPureWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = PremiumCardBorder,
                                        selectedBorderColor = OfficialColorSkyBlue
                                    ),
                                    modifier = Modifier.testTag("tutorial_category_chip_$cat")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tutorials List
                if (filteredTutorials.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "অনুসন্ধানের সাথে কোনো টিউটোরিয়াল মেলেনি।" else "বর্তমানে কোনো প্রকাশিত টিউটোরিয়াল নেই।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("tutorial_list_column"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (adaptiveSpec.isExpanded) {
                            items(
                                items = filteredTutorials.chunked(2),
                                key = { row -> "tut_row_" + row.joinToString("_") { it.id } }
                            ) { rowTutorials ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tutorial_two_col_row"),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    rowTutorials.forEach { tut ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            TutorialCardItem(
                                                tutorial = tut,
                                                onPlayInApp = { targetTut ->
                                                    playingInAppTutorial = targetTut
                                                }
                                            )
                                        }
                                    }
                                    if (rowTutorials.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(filteredTutorials, key = { it.id }) { tut ->
                                TutorialCardItem(
                                    tutorial = tut,
                                    onPlayInApp = { targetTut ->
                                        playingInAppTutorial = targetTut
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // In-App Video Player Dialog for Google Drive or Direct Videos
    playingInAppTutorial?.let { targetTutorial ->
        InAppVideoPlayerDialog(
            tutorial = targetTutorial,
            onDismiss = { playingInAppTutorial = null }
        )
    }
}
