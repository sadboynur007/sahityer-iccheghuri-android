package com.example.ui.screens.search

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.screens.home.WritingCardItem
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onBack: () -> Unit
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val currentUser by viewModel.currentUser.collectAsState()

    val authorPhotoMap = androidx.compose.runtime.remember(allUsers) {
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

    val searchResults = if (searchQuery.isBlank()) {
        emptyList()
    } else {
        approvedWritings.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.authorName.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.content.contains(searchQuery, ignoreCase = true)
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

    val searchBarMaxWidth = when {
        adaptiveSpec.isCompact -> Dp.Unspecified
        adaptiveSpec.isMedium -> 740.dp
        else -> 840.dp
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🔍 সাহিত্য অনুসন্ধান") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("search_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("search_adaptive_container"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .adaptiveMaxWidth(searchBarMaxWidth)
                        .testTag("search_header_adaptive_container")
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("লেখার শিরোনাম, লেখক বা বিভাগের নাম দিয়ে খুঁজুন...") },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.updateSearchQuery("") },
                                    modifier = Modifier.testTag("search_clear_btn")
                                ) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("search_input_field"),
                        singleLine = true
                    )
                }

                if (searchQuery.isBlank()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "অনুসন্ধান করতে উপরে কিওয়ার্ড লিখুন",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "'${searchQuery}' সংক্রান্ত কোনো সাহিত্য পাওয়া যায়নি।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "${searchResults.size} টি ফলাফল পাওয়া গেছে:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("search_results_list"),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (adaptiveSpec.isExpanded) {
                            items(
                                items = searchResults.chunked(2),
                                key = { row -> "search_row_" + row.joinToString("_") { it.id } }
                            ) { rowWritings ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .testTag("search_results_two_col_row"),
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
                            items(searchResults, key = { it.id }) { writing ->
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
