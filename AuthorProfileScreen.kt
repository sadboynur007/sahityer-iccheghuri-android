package com.example.ui.screens.author

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.MainViewModel
import com.example.ui.screens.home.WritingCardItem
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileScreen(
    authorEmail: String,
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onBack: () -> Unit
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val authorWritings = approvedWritings.filter { it.authorEmail.equals(authorEmail, ignoreCase = true) }
    val authorWritingSample = authorWritings.firstOrNull()

    val resolvedAuthorName = authorWritingSample?.authorName?.ifBlank { null }
        ?: authorEmail.substringBefore("@")

    val resolvedAuthorPhoto = authorWritings.firstOrNull { it.authorPhotoUrl.isNotBlank() }?.authorPhotoUrl
        ?: ""

    val resolvedAuthorBio = authorWritingSample?.authorBio
        ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("লেখকের প্রকাশিত সাহিত্যকর্ম") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("author_profile_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (authorWritingSample == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("লেখকের কোনো প্রকাশিত লেখা পাওয়া যায়নি।")
            }
        } else {
            val containerMaxWidth = if (adaptiveSpec.isExpanded) {
                adaptiveSpec.homeMaxWidth
            } else {
                adaptiveSpec.formMaxWidth
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .adaptiveMaxWidth(containerMaxWidth)
                        .fillMaxHeight()
                        .testTag("author_profile_adaptive_container")
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .adaptiveMaxWidth(adaptiveSpec.readerMaxWidth)
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (resolvedAuthorPhoto.isNotBlank()) {
                                        AsyncImage(
                                            model = resolvedAuthorPhoto,
                                            contentDescription = "$resolvedAuthorName-এর ছবি",
                                            modifier = Modifier
                                                .size(120.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(120.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                modifier = Modifier.padding(24.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = resolvedAuthorName,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (resolvedAuthorBio.isNotBlank()) {
                                        Text(
                                            text = resolvedAuthorBio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = if (adaptiveSpec.isTablet) TextAlign.Center else TextAlign.Start
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "প্রকাশিত লেখা (${authorWritings.size})",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        if (adaptiveSpec.isExpanded) {
                            items(
                                items = authorWritings.chunked(2),
                                key = { row -> "ap_row_" + row.joinToString("_") { it.id } }
                            ) { rowWritings ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .testTag("author_profile_two_col_row"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowWritings.forEach { writing ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            WritingCardItem(
                                                writing = writing,
                                                onClick = { onNavigateToReader(writing.id) },
                                                onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                                                authorPhotoOverride = if (writing.authorPhotoUrl.isNotBlank()) writing.authorPhotoUrl else resolvedAuthorPhoto
                                            )
                                        }
                                    }
                                    if (rowWritings.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(authorWritings, key = { it.id }) { writing ->
                                WritingCardItem(
                                    writing = writing,
                                    onClick = { onNavigateToReader(writing.id) },
                                    onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                                    authorPhotoOverride = if (writing.authorPhotoUrl.isNotBlank()) writing.authorPhotoUrl else resolvedAuthorPhoto
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
