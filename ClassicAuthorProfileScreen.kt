package com.example.ui.screens.author

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.MainViewModel
import com.example.ui.screens.home.ClassicLiteratureCard
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassicAuthorProfileScreen(
    authorId: String,
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onBack: () -> Unit
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val allAuthors by viewModel.allFeaturedAuthors.collectAsState(initial = emptyList())
    val authorInfo = allAuthors.find { it.id == authorId }
    val allLiterature by viewModel.allFeaturedLiterature.collectAsState(initial = emptyList())
    val authorLiterature = allLiterature.filter { it.authorId == authorId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("কবি ও সাহিত্যিক", fontFamily = com.example.ui.theme.AppBengaliFontFamily) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("classic_author_profile_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        if (authorInfo == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("লেখকের কোনো তথ্য বা লেখা পাওয়া যায়নি।")
            }
        } else {
            val containerMaxWidth = if (adaptiveSpec.isExpanded) {
                adaptiveSpec.homeMaxWidth
            } else {
                adaptiveSpec.formMaxWidth
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    // Header Section with Premium Gradient Background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                            .padding(top = 32.dp, bottom = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val fallbackRes = com.example.ui.screens.home.getPoetFallbackDrawable(authorInfo.id, authorInfo.name)
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(CircleShape)
                                    .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            ) {
                                com.example.ui.screens.home.AuthorProfileImage(
                                    photoUrl = authorInfo.photoUrl,
                                    authorName = authorInfo.name,
                                    fallbackRes = fallbackRes,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = authorInfo.name,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .adaptiveMaxWidth(adaptiveSpec.readerMaxWidth)
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            if (authorInfo.shortBio.isNotBlank()) {
                                Text(
                                    text = authorInfo.shortBio,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.2f
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            HorizontalDivider(
                                modifier = Modifier.width(60.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                thickness = 2.dp
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .adaptiveMaxWidth(containerMaxWidth)
                                .testTag("classic_author_profile_adaptive_container")
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "📖 নির্বাচিত সাহিত্য (${authorLiterature.size})",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                    }
                }

                if (adaptiveSpec.isExpanded) {
                    items(
                        items = authorLiterature.chunked(2),
                        key = { row -> "classic_lit_row_" + row.joinToString("_") { it.id } }
                    ) { rowLiterature ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .adaptiveMaxWidth(containerMaxWidth)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("classic_author_two_col_row"),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                rowLiterature.forEach { lit ->
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ClassicLiteratureCard(
                                            literature = lit,
                                            onClick = { onNavigateToReader(lit.id) }
                                        )
                                    }
                                }
                                if (rowLiterature.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    items(authorLiterature, key = { it.id }) { lit ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ClassicLiteratureCard(
                                literature = lit,
                                onClick = { onNavigateToReader(lit.id) }
                            )
                        }
                    }
                }

                if (authorLiterature.isEmpty()) {
                    item {
                        Text(
                            text = "এখনও কোনো লেখা যুক্ত করা হয়নি।",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                }
            }
        }
    }
}
