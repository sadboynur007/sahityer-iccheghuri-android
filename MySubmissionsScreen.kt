package com.example.ui.screens.author

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Writing
import com.example.ui.MainViewModel
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.OfficialColorYellow
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.theme.resolveCategoryNineColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MySubmissionsScreen(
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onBack: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val pendingWritings by viewModel.pendingWritings.collectAsState(initial = emptyList())
    val rejectedWritings by viewModel.rejectedWritings.collectAsState(initial = emptyList())
    val correctionWritings by viewModel.correctionWritings.collectAsState(initial = emptyList())

    val userEmail = currentUser?.email ?: ""

    val myWritings = (approvedWritings + pendingWritings + rejectedWritings + correctionWritings)
        .filter { it.authorEmail == userEmail || (userEmail.isBlank() && it.authorName == currentUser?.name) }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "📚 আমার সাহিত্য জমা তালিকা",
                            color = OfficialColorBlack,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("my_submissions_back_btn")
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
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val submissionsMaxWidth = if (adaptiveSpec.isExpanded) {
            adaptiveSpec.dashboardMaxWidth
        } else {
            adaptiveSpec.formMaxWidth
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .adaptiveMaxWidth(submissionsMaxWidth)
                    .fillMaxHeight()
                    .testTag("my_submissions_adaptive_container")
            ) {
            if (myWritings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "আপনার জমা দেওয়া কোনো সাহিত্য রেকর্ড পাওয়া যায়নি। 'লেখা জমা দিন' সেকশন থেকে নতুন সাহিত্য জমা দিন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PremiumSecondaryText
                    )
                }
            } else {
                val renderSubmissionCard: @Composable (Writing) -> Unit = { writing ->
                    val categoryAccent = remember(writing.category) {
                        resolveCategoryNineColor(writing.category.ifBlank { "অন্যান্য" })
                    }
                    val statusText = when (writing.status) {
                        Writing.STATUS_PENDING -> "Pending Approval ⏳"
                        Writing.STATUS_APPROVED -> "Published ✅"
                        Writing.STATUS_REJECTED -> "Rejected ❌"
                        else -> "Correction Needed ⚠️"
                    }
                    val statusBgColor = when (writing.status) {
                        Writing.STATUS_APPROVED -> OfficialColorGreen.copy(alpha = 0.12f)
                        Writing.STATUS_PENDING -> OfficialColorYellow.copy(alpha = 0.16f)
                        Writing.STATUS_REJECTED -> OfficialColorRed.copy(alpha = 0.12f)
                        else -> OfficialColorSkyBlue.copy(alpha = 0.12f)
                    }
                    val statusTextColor = when (writing.status) {
                        Writing.STATUS_APPROVED -> OfficialColorGreen
                        Writing.STATUS_PENDING -> OfficialColorBlack
                        Writing.STATUS_REJECTED -> OfficialColorRed
                        else -> OfficialColorSkyBlue
                    }
                    val statusBorderColor = when (writing.status) {
                        Writing.STATUS_APPROVED -> OfficialColorGreen.copy(alpha = 0.35f)
                        Writing.STATUS_PENDING -> OfficialColorYellow.copy(alpha = 0.45f)
                        Writing.STATUS_REJECTED -> OfficialColorRed.copy(alpha = 0.35f)
                        else -> OfficialColorSkyBlue.copy(alpha = 0.35f)
                    }

                    Card(
                        onClick = {
                            if (writing.status == Writing.STATUS_APPROVED) {
                                onNavigateToReader(writing.id)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("my_submission_card_${writing.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = OfficialColorPureWhite,
                            contentColor = OfficialColorBlack
                        ),
                        border = BorderStroke(1.dp, PremiumCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 9:16 Poster Thumbnail Preview — preserves phone layout while preventing stretching on tablets
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .height(92.dp)
                                    .then(
                                        if (adaptiveSpec.isTablet) {
                                            Modifier.width(52.dp)
                                        } else {
                                            Modifier.fillMaxWidth(0.18f)
                                        }
                                    )
                                    .testTag("my_submission_thumbnail_${writing.id}")
                            ) {
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                                    border = BorderStroke(1.dp, PremiumCardBorder)
                                ) {
                                    com.example.ui.widgets.DarkLiteratureCoverArt(
                                        coverUrl = writing.coverPhotoUrl,
                                        title = writing.title,
                                        category = writing.category,
                                        authorName = writing.authorName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = writing.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OfficialColorBlack,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusBgColor,
                                        border = BorderStroke(1.dp, statusBorderColor)
                                    ) {
                                        Text(
                                            text = statusText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = statusTextColor
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "বিভাগ: ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PremiumSecondaryText
                                    )
                                    Text(
                                        text = writing.category.ifBlank { "অন্যান্য" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = categoryAccent
                                    )
                                    if (writing.coverPhotoUrl.isNotBlank()) {
                                        Text(
                                            text = " • 🖼️ পোস্টার সংযুক্ত",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PremiumSecondaryText
                                        )
                                    }
                                }

                                if (writing.reviewNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "এডমিন নোট: ${writing.reviewNotes}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = when (writing.status) {
                                            Writing.STATUS_APPROVED -> OfficialColorGreen
                                            Writing.STATUS_REJECTED -> OfficialColorRed
                                            else -> OfficialColorSkyBlue
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(modifier = Modifier.padding(12.dp)) {
                    if (adaptiveSpec.isExpanded) {
                        items(
                            items = myWritings.chunked(2),
                            key = { row -> "sub_row_" + row.joinToString("_") { it.id } }
                        ) { rowWritings ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("my_submissions_two_col_row"),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowWritings.forEach { writing ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        renderSubmissionCard(writing)
                                    }
                                }
                                if (rowWritings.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(myWritings, key = { it.id }) { writing ->
                            renderSubmissionCard(writing)
                        }
                    }
                }
            }
        }
        }
    }
}
