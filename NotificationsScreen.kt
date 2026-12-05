package com.example.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.NotificationItem
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit = {}
) {
    val adaptiveSpec = rememberAdaptiveLayoutSpec()
    val currentUser by viewModel.currentUser.collectAsState()
    val notifications by viewModel.userNotifications.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.markAllNotificationsRead()
    }

    val containerMaxWidth = when {
        adaptiveSpec.isCompact -> Dp.Unspecified
        adaptiveSpec.isMedium -> 680.dp
        else -> 740.dp
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🔔 নোটিফিকেশন") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notifications_back_btn")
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
            Box(
                modifier = Modifier
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("notifications_adaptive_container")
                    .padding(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.testTag("notifications_list")
                ) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("notifications_welcome_card"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                            border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "স্বাগতম সাহিত্যের ইচ্ছেঘুড়িতে! 🌿",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CategoryColor2RoyalPurple
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "আপনার যেকোনো সাহিত্য জমার আপডেট, রিভিউ ফলাফল এবং পেমেন্ট ভেরিফিকেশন স্ট্যাটাস এখানে দেখা যাবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureBlackCardText
                                )
                            }
                        }
                    }
                    items(notifications, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onNotificationClick(item) }
                                .testTag("notification_card_${item.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = PureWhiteCardBg
                            ),
                            border = BorderStroke(
                                width = if (item.isRead) 1.dp else 1.5.dp,
                                color = if (item.isRead) PureWhiteCardBorder else CategoryColor2RoyalPurple
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (item.isRead) PureBlackCardText else CategoryColor2RoyalPurple
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CategoryColor1Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
