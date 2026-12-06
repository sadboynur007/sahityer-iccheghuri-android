package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Tutorial
import com.example.data.model.TutorialLinkUtil
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import androidx.compose.foundation.border

@Composable
fun TutorialAdminTab(viewModel: MainViewModel) {
    val context = LocalContext.current
    val allTutorials by viewModel.allTutorials.collectAsState(initial = emptyList())

    var showAddEditDialog by remember { mutableStateOf(false) }
    var tutorialToEdit by remember { mutableStateOf<Tutorial?>(null) }
    var tutorialToDelete by remember { mutableStateOf<Tutorial?>(null) }

    AdminPureWhiteTheme(accentColor = AdminCatRed) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminWhiteBg)
                .padding(16.dp)
        ) {
            // Top Action Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = adminWhiteCardColors(),
                elevation = adminWhiteCardElevation(),
                border = adminWhiteCardBorder(AdminBorderLight),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎓 টিউটোরিয়াল ম্যানেজমেন্ট",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminCatRed
                        )
                        Text(
                            text = "মোট টিউটোরিয়াল: ${allTutorials.size}টি | প্রকাশিত: ${allTutorials.count { it.published }}টি",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminSecondaryText
                        )
                    }

                    Button(
                        onClick = {
                            tutorialToEdit = null
                            showAddEditDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminCatRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("admin_add_tutorial_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("নতুন টিউটোরিয়াল")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tutorials List
            if (allTutorials.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = AdminSecondaryText,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "এখনও কোনো টিউটোরিয়াল যোগ করা হয়নি।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminSecondaryText
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("admin_tutorials_list"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(allTutorials, key = { it.id }) { tut ->
                        AdminTutorialItemCard(
                            tutorial = tut,
                            onEdit = {
                                tutorialToEdit = tut
                                showAddEditDialog = true
                            },
                            onDelete = {
                                tutorialToDelete = tut
                            },
                            onTogglePublish = { newStatus ->
                                viewModel.toggleTutorialPublish(tut.id, newStatus) { success, _ ->
                                    if (success) {
                                        Toast.makeText(context, if (newStatus) "টিউটোরিয়াল প্রকাশিত হয়েছে" else "টিউটোরিয়াল অপ্রকাশিত করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "স্ট্যাটাস পরিবর্তন ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Add / Edit Dialog
        if (showAddEditDialog) {
            AddEditTutorialDialog(
                tutorial = tutorialToEdit,
                onDismiss = {
                    showAddEditDialog = false
                    tutorialToEdit = null
                },
                onSave = { updatedTutorial ->
                    viewModel.saveTutorial(updatedTutorial) { success, err ->
                        if (success) {
                            Toast.makeText(context, "টিউটোরিয়াল সফলভাবে সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show()
                            showAddEditDialog = false
                            tutorialToEdit = null
                        } else {
                            Toast.makeText(context, "সংরক্ষণ ব্যর্থ: ${err ?: "অজানা ত্রুটি"}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }

        // Delete Confirmation Dialog
        tutorialToDelete?.let { tut ->
            AlertDialog(
                onDismissRequest = { tutorialToDelete = null },
                containerColor = AdminWhiteBg,
                icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AdminCatRed) },
                title = { Text("টিউটোরিয়াল মুছবেন?", color = AdminPrimaryText) },
                text = { Text("আপনি কি নিশ্চিত যে '${tut.title}' টিউটোরিয়ালটি মুছে ফেলতে চান? এটি আর পুনরুদ্ধার করা যাবে না।", color = AdminSecondaryText) },
                confirmButton = {
                    Button(
                        onClick = {
                            val idToDelete = tut.id
                            tutorialToDelete = null
                            viewModel.deleteTutorial(idToDelete) { success, _ ->
                                if (success) {
                                    Toast.makeText(context, "টিউটোরিয়াল সফলভাবে মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "মুছে ফেলা ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                    ) {
                        Text("মুছে ফেলুন")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { tutorialToDelete = null }) {
                        Text("বাতিল")
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminTutorialItemCard(
    tutorial: Tutorial,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePublish: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = adminWhiteCardColors(),
        elevation = adminWhiteCardElevation(),
        border = adminWhiteCardBorder(AdminBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail preview
                Box(
                    modifier = Modifier
                        .size(width = 80.dp, height = 50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AdminWhiteBg)
                        .border(1.dp, AdminBorderLight, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (tutorial.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = tutorial.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = AdminSecondaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title & Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tutorial.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = when (tutorial.videoType) {
                                TutorialLinkUtil.TYPE_YOUTUBE -> Color(0xFFE50914)
                                TutorialLinkUtil.TYPE_FACEBOOK -> Color(0xFF1877F2)
                                TutorialLinkUtil.TYPE_GOOGLE_DRIVE -> Color(0xFFF4B400)
                                TutorialLinkUtil.TYPE_DIRECT -> Color(0xFF7B1FA2)
                                else -> AdminSecondaryText
                            }
                        ) {
                            Text(
                                text = TutorialLinkUtil.getVideoTypeDisplayLabel(tutorial.videoType),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AdminWhiteBg,
                            border = adminWhiteCardBorder(AdminBorderLight)
                        ) {
                            Text(
                                text = "ক্রম: ${tutorial.displayOrder}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = AdminSecondaryText,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (tutorial.published) AdminCatGreen else AdminCatRed
                        ) {
                            Text(
                                text = if (tutorial.published) "প্রকাশিত" else "অপ্রকাশিত",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = tutorial.published,
                        onCheckedChange = { onTogglePublish(it) },
                        modifier = Modifier.scale(0.8f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (tutorial.published) "পাবলিশড" else "ড্রাফট",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminSecondaryText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "এডিট", tint = AdminCatBlue)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = AdminCatRed)
                    }
                }
            }
        }
    }
}

private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.padding(0.dp)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditTutorialDialog(
    tutorial: Tutorial?,
    onDismiss: () -> Unit,
    onSave: (Tutorial) -> Unit
) {
    var title by remember { mutableStateOf(tutorial?.title ?: "") }
    var description by remember { mutableStateOf(tutorial?.description ?: "") }
    var videoUrl by remember { mutableStateOf(tutorial?.videoUrl ?: "") }
    var thumbnailUrl by remember { mutableStateOf(tutorial?.thumbnailUrl ?: "") }
    var category by remember { mutableStateOf(tutorial?.category ?: "সাধারণ") }
    var displayOrder by remember { mutableStateOf(tutorial?.displayOrder?.toString() ?: "1") }
    var published by remember { mutableStateOf(tutorial?.published ?: true) }

    // Detected video type dynamically
    val detectedType = remember(videoUrl) {
        TutorialLinkUtil.detectVideoType(videoUrl)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = {
            Text(
                text = if (tutorial == null) "➕ নতুন টিউটোরিয়াল যোগ করুন" else "✏️ টিউটোরিয়াল সম্পাদনা",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminCatRed
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("টিউটোরিয়াল শিরোনাম *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                // Video URL
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { newUrl ->
                        videoUrl = newUrl
                        // Auto-fill thumbnail for YouTube if thumbnail field is empty
                        if (thumbnailUrl.isBlank()) {
                            val autoThumb = TutorialLinkUtil.getAutoThumbnail(newUrl, null)
                            if (autoThumb.isNotBlank()) {
                                thumbnailUrl = autoThumb
                            }
                        }
                    },
                    label = { Text("ভিডিও URL (YouTube, Facebook, Drive, Direct) *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Source Type Badge Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "শনাক্তকৃত উৎস: ",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminSecondaryText
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (detectedType) {
                            TutorialLinkUtil.TYPE_YOUTUBE -> Color(0xFFE50914)
                            TutorialLinkUtil.TYPE_FACEBOOK -> Color(0xFF1877F2)
                            TutorialLinkUtil.TYPE_GOOGLE_DRIVE -> Color(0xFFF4B400)
                            TutorialLinkUtil.TYPE_DIRECT -> Color(0xFF7B1FA2)
                            else -> AdminSecondaryText
                        }
                    ) {
                        Text(
                            text = TutorialLinkUtil.getVideoTypeDisplayLabel(detectedType),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Thumbnail URL
                OutlinedTextField(
                    value = thumbnailUrl,
                    onValueChange = { thumbnailUrl = it },
                    label = { Text("থাম্বনেইল ইমেজ URL (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (detectedType == TutorialLinkUtil.TYPE_YOUTUBE) {
                    val yId = TutorialLinkUtil.extractYouTubeVideoId(videoUrl)
                    if (!yId.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                thumbnailUrl = "https://img.youtube.com/vi/$yId/hqdefault.jpg"
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("YouTube থেকে থাম্বনেইল অটো-লোড করুন", fontSize = 11.sp, color = AdminCatBlue)
                        }
                    }
                }

                // Category
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("বিভাগ / ক্যাটাগরি (যেমন: সাধারণ, লেখা জমা সহায়িকা)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Display Order
                OutlinedTextField(
                    value = displayOrder,
                    onValueChange = { displayOrder = it.filter { ch -> ch.isDigit() } },
                    label = { Text("প্রদর্শনের ক্রম (Display Order)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Published Check
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (published) "পাবলিশড (ইউজাররা দেখতে পারবে)" else "অপ্রকাশিত (ড্রাফট)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdminPrimaryText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        return@Button
                    }
                    if (videoUrl.isBlank()) {
                        return@Button
                    }

                    val finalTutorial = Tutorial(
                        id = tutorial?.id ?: "",
                        title = title.trim(),
                        description = description.trim(),
                        videoUrl = videoUrl.trim(),
                        thumbnailUrl = thumbnailUrl.trim(),
                        videoType = detectedType,
                        category = category.trim().ifBlank { "সাধারণ" },
                        published = published,
                        displayOrder = displayOrder.toIntOrNull() ?: 1,
                        createdAt = tutorial?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    onSave(finalTutorial)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminCatGreen,
                    contentColor = Color.White
                ),
                enabled = title.isNotBlank() && videoUrl.isNotBlank()
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = adminWhiteCardBorder(AdminCatRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed)
            ) {
                Text("বাতিল")
            }
        }
    )
}
