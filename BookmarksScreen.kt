package com.example.ui.screens.bookmarks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.screens.home.WritingCardItem
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onBack: () -> Unit
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val savedWritings by viewModel.savedWritings.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val currentUser by viewModel.currentUser.collectAsState()
    var selectedFilter by remember { mutableStateOf("all") } // "all" or "offline"

    val authorPhotoMap = remember(allUsers) {
        val map = mutableMapOf<String, String>()
        for (u in allUsers) {
            val effectivePhoto = u.profileImageBase64.ifBlank { u.photoUrl }
            if (effectivePhoto.isNotBlank()) {
                if (u.id.isNotBlank()) map[u.id] = effectivePhoto
                if (u.email.isNotBlank()) map[u.email.lowercase()] = effectivePhoto
            }
        }
        map
    }

    val displayedWritings = remember(savedWritings, selectedFilter) {
        if (selectedFilter == "offline") {
            savedWritings.filter { it.isOfflineSaved }
        } else {
            savedWritings
        }
    }

    fun resolveAuthorPhoto(writing: Writing): String? {
        val authorIdKey = writing.authorId.trim()
        val authorEmailKey = writing.authorEmail.trim().lowercase()
        return when {
            authorIdKey.isNotBlank() && authorPhotoMap.containsKey(authorIdKey) -> authorPhotoMap[authorIdKey]
            authorEmailKey.isNotBlank() && authorPhotoMap.containsKey(authorEmailKey) -> authorPhotoMap[authorEmailKey]
            currentUser != null && (currentUser?.id == authorIdKey || currentUser?.email.equals(authorEmailKey, ignoreCase = true)) && !currentUser?.photoUrl.isNullOrBlank() -> currentUser?.photoUrl
            writing.authorPhotoUrl.isNotBlank() && (writing.authorPhotoUrl.startsWith("http://") || writing.authorPhotoUrl.startsWith("https://")) -> writing.authorPhotoUrl
            else -> null
        }
    }

    val containerMaxWidth = when {
        adaptiveSpec.isCompact -> Dp.Unspecified
        adaptiveSpec.isMedium -> 740.dp
        else -> adaptiveSpec.homeMaxWidth
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "🔖 সেভ করা ও অফলাইন সাহিত্য",
                            color = OfficialColorBlack,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("bookmarks_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = OfficialColorBlack
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = OfficialColorPureWhite,
                        titleContentColor = OfficialColorBlack,
                        navigationIconContentColor = OfficialColorBlack
                    )
                )
                HorizontalDivider(color = PremiumCardBorder, thickness = 1.dp)
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("bookmarks_adaptive_container")
            ) {
                // Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    FilterChip(
                        selected = selectedFilter == "all",
                        onClick = { selectedFilter = "all" },
                        label = {
                            Text(
                                text = "সব সংরক্ষিত (${savedWritings.size})",
                                fontWeight = if (selectedFilter == "all") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = OfficialColorPureWhite,
                            labelColor = OfficialColorBlack,
                            selectedContainerColor = OfficialColorSkyBlue.copy(alpha = 0.12f),
                            selectedLabelColor = OfficialColorSkyBlue
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedFilter == "all") OfficialColorSkyBlue else PremiumCardBorder
                        ),
                        modifier = Modifier.testTag("filter_all_saved")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = selectedFilter == "offline",
                        onClick = { selectedFilter = "offline" },
                        label = {
                            Text(
                                text = "📥 অফলাইন (${savedWritings.count { it.isOfflineSaved }})",
                                fontWeight = if (selectedFilter == "offline") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = OfficialColorPureWhite,
                            labelColor = OfficialColorBlack,
                            selectedContainerColor = OfficialColorSkyBlue.copy(alpha = 0.12f),
                            selectedLabelColor = OfficialColorSkyBlue
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedFilter == "offline") OfficialColorSkyBlue else PremiumCardBorder
                        ),
                        modifier = Modifier.testTag("filter_offline_saved")
                    )
                }

                if (displayedWritings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedFilter == "offline")
                                "আপনার অফলাইনে সংরক্ষিত কোনো সাহিত্য নেই। পড়ার সময় 'অফলাইনে সেভ করুন' বাটনে ট্যাপ করলে তা এখানে দেখাবে এবং ইন্টারনেট ছাড়াও পড়তে পারবেন।"
                            else
                                "আপনার সেভ করা বা বুকমার্ক করা কোনো সাহিত্য নেই। পছন্দসই লেখার বুকমার্ক আইকনে ট্যাপ করে অফলাইনে পড়ার জন্য সেভ রাখুন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PremiumSecondaryText
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp)
                            .testTag("bookmarks_list"),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (adaptiveSpec.isExpanded) {
                            items(
                                items = displayedWritings.chunked(2),
                                key = { row -> "bm_row_" + row.joinToString("_") { it.id } }
                            ) { rowWritings ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .testTag("bookmarks_two_col_row"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowWritings.forEach { writing ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            WritingCardItem(
                                                writing = writing,
                                                onClick = { onNavigateToReader(writing.id) },
                                                onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                                                authorPhotoOverride = resolveAuthorPhoto(writing)
                                            )
                                        }
                                    }
                                    if (rowWritings.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(displayedWritings, key = { it.id }) { writing ->
                                WritingCardItem(
                                    writing = writing,
                                    onClick = { onNavigateToReader(writing.id) },
                                    onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                                    authorPhotoOverride = resolveAuthorPhoto(writing)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
