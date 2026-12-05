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
import com.example.data.model.Ebook
import com.example.data.model.EbookChapter
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatPurple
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
fun EbookAdminTab(
    viewModel: MainViewModel,
    onOpenWatermarkTab: () -> Unit = {},
    onOpenPdfBuilder: () -> Unit = {}
) {
    val context = LocalContext.current
    val allEbooks by viewModel.allEbooks.collectAsState(initial = emptyList())

    var showAddEditDialog by remember { mutableStateOf(false) }
    var ebookToEdit by remember { mutableStateOf<Ebook?>(null) }
    var ebookToDelete by remember { mutableStateOf<Ebook?>(null) }

    AdminPureWhiteTheme(accentColor = AdminCatPurple) {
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "📚 ইবুক ব্যবস্থাপনা (Ebook Management)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatPurple
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "মোট ইবুক: ${allEbooks.size} টি (প্রকাশিত: ${allEbooks.count { it.published }} | অপ্রকাশিত: ${allEbooks.count { !it.published }})",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }

                        Button(
                            onClick = {
                                ebookToEdit = null
                                showAddEditDialog = true
                            },
                            modifier = Modifier.testTag("admin_add_ebook_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCatPurple,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নতুন বই যোগ")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenWatermarkTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ebook_admin_open_watermark_btn"),
                            border = adminWhiteCardBorder(AdminCatPurple),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatPurple),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("💧 ওয়াটারমার্ক সেটিংস", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenPdfBuilder,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ebook_admin_open_pdf_builder_btn"),
                            border = adminWhiteCardBorder(AdminCatPurple),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatPurple),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("📕 স্মার্ট PDF বিল্ডার", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ebooks List
            if (allEbooks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = AdminSecondaryText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "বর্তমানে কোনো ইবুক যোগ করা হয়নি",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdminPrimaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "উপরের ‘নতুন বই যোগ’ বাটনে ক্লিক করে ইবুক যোগ করুন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminSecondaryText
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(allEbooks, key = { it.ebookId }) { ebook ->
                        EbookAdminItemCard(
                            ebook = ebook,
                            onEdit = {
                                ebookToEdit = ebook
                                showAddEditDialog = true
                            },
                            onTogglePublish = { newPublishState ->
                                viewModel.toggleEbookPublish(ebook.ebookId, newPublishState) { success, error ->
                                    if (success) {
                                        Toast.makeText(
                                            context,
                                            if (newPublishState) "ইবুকটি প্রকাশিত হয়েছে" else "ইবুকটি অপ্রকাশিত করা হয়েছে",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "ব্যর্থ হয়েছে: $error", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onDelete = {
                                ebookToDelete = ebook
                            }
                        )
                    }
                }
            }
        }

        // Add / Edit Ebook Dialog
        if (showAddEditDialog) {
            AddEditEbookDialog(
                ebook = ebookToEdit,
                onDismiss = { showAddEditDialog = false },
                onSave = { updatedEbook ->
                    viewModel.saveEbook(updatedEbook) { success, error ->
                        if (success) {
                            Toast.makeText(
                                context,
                                if (ebookToEdit == null) "নতুন ইবুক সফলভাবে যুক্ত হয়েছে!" else "ইবুক সফলভাবে আপডেট হয়েছে!",
                                Toast.LENGTH_SHORT
                            ).show()
                            showAddEditDialog = false
                        } else {
                            Toast.makeText(context, "সংরক্ষণ ব্যর্থ: $error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }

        // Delete Confirmation Dialog
        if (ebookToDelete != null) {
            val targetEbook = ebookToDelete!!
            AlertDialog(
                onDismissRequest = { ebookToDelete = null },
                containerColor = AdminWhiteBg,
                icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = AdminCatRed) },
                title = { Text("ইবুক মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
                text = {
                    Text(
                        text = "আপনি কি নিশ্চিতভাবে ‘${targetEbook.title}’ বইটি মুছে ফেলতে চান?\n\n(উল্লেখ্য: শুধুমাত্র এই ইবুক ডকুমেন্টটি মুছে যাবে, অন্য কোনো ব্যবহারকারী বা তথ্য ক্ষতিগ্রস্ত হবে না।)",
                        color = AdminSecondaryText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val idToDelete = targetEbook.ebookId
                            ebookToDelete = null
                            viewModel.deleteEbook(idToDelete) { success, error ->
                                if (success) {
                                    Toast.makeText(context, "ইবুকটি সফলভাবে মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "মুছে ফেলা ব্যর্থ: $error", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                    ) {
                        Text("হ্যাঁ, মুছে ফেলুন")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ebookToDelete = null }) {
                        Text("বাতিল", color = AdminSecondaryText)
                    }
                }
            )
        }
    }
}

@Composable
fun EbookAdminItemCard(
    ebook: Ebook,
    onEdit: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_ebook_item_${ebook.ebookId}"),
        shape = RoundedCornerShape(12.dp),
        colors = adminWhiteCardColors(),
        elevation = adminWhiteCardElevation(),
        border = adminWhiteCardBorder(AdminBorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(width = 65.dp, height = 90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AdminWhiteBg)
                    .border(1.dp, AdminBorderLight, RoundedCornerShape(8.dp))
            ) {
                if (ebook.coverImage.isNotBlank()) {
                    AsyncImage(
                        model = ebook.coverImage,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier
                            .size(32.dp)
                            .align(Alignment.Center),
                        tint = AdminCatPurple
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ebook.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminPrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "লেখক: ${ebook.authorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminCatPurple
                )
                Text(
                    text = "বিভাগ: ${ebook.category} | অধ্যায়: ${ebook.chapters.size} টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminSecondaryText
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Status Badge
                Surface(
                    color = if (ebook.published) AdminCatGreen else AdminCatRed,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (ebook.published) "প্রকাশিত (Published)" else "অপ্রকাশিত (Draft)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action Buttons
            Column(horizontalAlignment = Alignment.End) {
                Row {
                    // Toggle Publish
                    IconButton(
                        onClick = { onTogglePublish(!ebook.published) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (ebook.published) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (ebook.published) "অপ্রকাশিত করুন" else "প্রকাশ করুন",
                            tint = if (ebook.published) AdminSecondaryText else AdminCatGreen
                        )
                    }

                    // Edit
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "সম্পাদনা",
                            tint = AdminCatBlue
                        )
                    }

                    // Delete
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "মুছে ফেলুন",
                            tint = AdminCatRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditEbookDialog(
    ebook: Ebook?,
    onDismiss: () -> Unit,
    onSave: (Ebook) -> Unit
) {
    var title by remember { mutableStateOf(ebook?.title ?: "") }
    var authorName by remember { mutableStateOf(ebook?.authorName ?: "") }
    var category by remember { mutableStateOf(ebook?.category ?: "উপন্যাস") }
    var description by remember { mutableStateOf(ebook?.description ?: "") }
    var coverImage by remember { mutableStateOf(ebook?.coverImage ?: "") }
    var preface by remember { mutableStateOf(ebook?.preface ?: "") }
    var authorBio by remember { mutableStateOf(ebook?.authorBio ?: "") }
    var authorPhotoUrl by remember { mutableStateOf(ebook?.authorPhotoUrl ?: "") }
    var publisherNote by remember { mutableStateOf(ebook?.publisherNote ?: "") }
    var published by remember { mutableStateOf(ebook?.published ?: true) }

    // Chapters State
    var chapters by remember {
        mutableStateOf(
            ebook?.chapters ?: listOf(
                EbookChapter(
                    id = "ch_1",
                    chapterNumber = 1,
                    title = "প্রথম অধ্যায়",
                    content = "",
                    imageUrl = ""
                )
            )
        )
    }

    var showAddChapterDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = {
            Text(
                text = if (ebook == null) "➕ নতুন ইবুক যোগ করুন" else "✏️ ইবুক সম্পাদনা করুন",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AdminCatPurple
            )
        },
        text = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(scrollState)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("বইয়ের নাম (Title) *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text("লেখকের নাম (Author) *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("বিভাগ (যেমন: উপন্যাস, গল্প, কবিতা) *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = coverImage,
                    onValueChange = { coverImage = it },
                    label = { Text("প্রচ্ছদ ছবির লিংক (Cover Image URL)") },
                    placeholder = { Text("https://example.com/cover.jpg") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ (Description)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = preface,
                    onValueChange = { preface = it },
                    label = { Text("মুখবন্ধ / লেখকের কথা (Preface)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = authorBio,
                    onValueChange = { authorBio = it },
                    label = { Text("লেখক পরিচিতি (Author Bio)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = authorPhotoUrl,
                    onValueChange = { authorPhotoUrl = it },
                    label = { Text("লেখকের ছবির লিংক (Author Photo URL)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = publisherNote,
                    onValueChange = { publisherNote = it },
                    label = { Text("প্রকাশকের বার্তা / নোট") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Chapters Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "অধ্যায়সমূহ (${chapters.size} টি)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatPurple
                    )

                    OutlinedButton(
                        onClick = {
                            val nextNum = chapters.size + 1
                            chapters = chapters + EbookChapter(
                                id = "ch_${System.currentTimeMillis()}",
                                chapterNumber = nextNum,
                                title = "অধ্যায় $nextNum",
                                content = "",
                                imageUrl = ""
                            )
                        },
                        border = adminWhiteCardBorder(AdminCatPurple),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatPurple),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("অধ্যায় যোগ করুন")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                chapters.forEachIndexed { index, chapter ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = adminWhiteCardColors(),
                        elevation = adminWhiteCardElevation(),
                        border = adminWhiteCardBorder(AdminBorderLight)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "অধ্যায় ${index + 1}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AdminPrimaryText
                                )

                                if (chapters.size > 1) {
                                    IconButton(
                                        onClick = {
                                            chapters = chapters.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "মুছুন",
                                            tint = AdminCatRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = chapter.title,
                                onValueChange = { newTitle ->
                                    chapters = chapters.toMutableList().also {
                                        it[index] = it[index].copy(title = newTitle)
                                    }
                                },
                                label = { Text("অধ্যায়ের শিরোনাম") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = chapter.imageUrl,
                                onValueChange = { newUrl ->
                                    chapters = chapters.toMutableList().also {
                                        it[index] = it[index].copy(imageUrl = newUrl)
                                    }
                                },
                                label = { Text("অধ্যায়ের ভেতরের ছবি (Image URL - ঐচ্ছিক)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = chapter.content,
                                onValueChange = { newContent ->
                                    chapters = chapters.toMutableList().also {
                                        it[index] = it[index].copy(content = newContent)
                                    }
                                },
                                label = { Text("অধ্যায়ের বিষয়বস্তু / লেখা *") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4,
                                maxLines = 10
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Published Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "অ্যাপে তাৎক্ষণিকভাবে প্রকাশ করুন:",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AdminPrimaryText
                    )
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || authorName.isBlank()) {
                        return@Button
                    }
                    val targetId = ebook?.ebookId ?: ""
                    val updatedChapters = chapters.mapIndexed { idx, ch ->
                        ch.copy(chapterNumber = idx + 1)
                    }
                    val newEbook = Ebook(
                        ebookId = targetId,
                        title = title.trim(),
                        authorName = authorName.trim(),
                        category = category.trim(),
                        description = description.trim(),
                        coverImage = coverImage.trim(),
                        preface = preface.trim(),
                        authorBio = authorBio.trim(),
                        authorPhotoUrl = authorPhotoUrl.trim(),
                        publisherNote = publisherNote.trim(),
                        chapters = updatedChapters,
                        published = published,
                        createdAt = ebook?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    onSave(newEbook)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (ebook == null) AdminCatGreen else AdminCatBlue,
                    contentColor = Color.White
                ),
                enabled = title.isNotBlank() && authorName.isNotBlank()
            ) {
                Text(if (ebook == null) "সংরক্ষণ ও প্রকাশ" else "আপডেট করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}
