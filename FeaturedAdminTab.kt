package com.example.ui.screens.admin

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FeaturedAuthor
import com.example.data.model.FeaturedLiterature
import com.example.ui.MainViewModel
import com.example.ui.screens.home.AuthorProfileImage
import com.example.ui.screens.home.getPoetFallbackDrawable
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminCatYellow
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.example.util.ImageStorageUtil
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch

@Composable
fun FeaturedAdminTab(
    authors: List<FeaturedAuthor>,
    literatures: List<FeaturedLiterature>,
    viewModel: MainViewModel
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var editingAuthor by remember { mutableStateOf<FeaturedAuthor?>(null) }
    var isCreatingNewAuthor by remember { mutableStateOf(false) }

    var editingLiterature by remember { mutableStateOf<FeaturedLiterature?>(null) }
    var isCreatingNewLiterature by remember { mutableStateOf(false) }

    AdminPureWhiteTheme(accentColor = AdminCatYellow) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminWhiteBg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "📚 নির্বাচিত লেখক ও ক্লাসিক সাহিত্য পরিচালনা",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatYellow
                )
            }

            // --- AUTHORS SECTION ---
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = adminWhiteCardColors(),
                    elevation = adminWhiteCardElevation(),
                    border = adminWhiteCardBorder(AdminBorderLight)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "👑 নির্বাচিত কবি ও সাহিত্যিকগণ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "রবীন্দ্রনাথ ঠাকুর, কাজী নজরুল ইসলাম, জীবনানন্দ দাশ, জসীমউদ্দীন সহ প্রধান কবিবৃন্দ।",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminSecondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { isCreatingNewAuthor = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCatYellow,
                                contentColor = AdminPrimaryText
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন কবি/সাহিত্যিক যোগ করুন")
                        }
                    }
                }
            }

            items(authors) { author ->
                val fallbackRes = getPoetFallbackDrawable(author.id, author.name)
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, AdminCatYellow, CircleShape)
                        ) {
                            AuthorProfileImage(
                                photoUrl = author.photoUrl,
                                authorName = author.name,
                                fallbackRes = fallbackRes,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                author.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = AdminPrimaryText
                            )
                            Text(
                                author.shortBio,
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText,
                                maxLines = 2
                            )
                        }

                        Row {
                            IconButton(onClick = { editingAuthor = author }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "সম্পাদনা",
                                    tint = AdminCatBlue
                                )
                            }
                            IconButton(onClick = {
                                coroutineScope.launch {
                                    val result = viewModel.repository.deleteFeaturedAuthor(author)
                                    result.onSuccess {
                                        Toast.makeText(context, "কবি সফলভাবে মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, "মুছতে ব্যর্থ: ${it.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "ডিলিট",
                                    tint = AdminCatRed
                                )
                            }
                        }
                    }
                }
            }

            // --- LITERATURE SECTION ---
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = adminWhiteCardColors(),
                    elevation = adminWhiteCardElevation(),
                    border = adminWhiteCardBorder(AdminBorderLight)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "📖 ক্লাসিক কবিতা ও সাহিত্য পরিচালনা",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "নির্বাচিত সাহিত্য সম্পাদনা, নতুন স্তবক যোগ বা পুনর্গঠন করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminSecondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { isCreatingNewLiterature = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCatYellow,
                                contentColor = AdminPrimaryText
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন কবিতা/সাহিত্য যোগ করুন")
                        }
                    }
                }
            }

            items(literatures) { lit ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = adminWhiteCardColors(),
                    elevation = adminWhiteCardElevation(),
                    border = adminWhiteCardBorder(AdminBorderLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                lit.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = AdminPrimaryText
                            )
                            Text(
                                "✍ ${lit.authorName} | 🏷️ ${lit.type}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminCatYellow
                            )
                            Text(
                                lit.excerpt,
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText,
                                maxLines = 1
                            )
                        }

                        Row {
                            IconButton(onClick = { editingLiterature = lit }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "সম্পাদনা",
                                    tint = AdminCatBlue
                                )
                            }
                            IconButton(onClick = {
                                coroutineScope.launch { viewModel.repository.deleteFeaturedLiterature(lit) }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "ডিলিট",
                                    tint = AdminCatRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- DIALOGS FOR EDITING / CREATING AUTHOR ---
        if (editingAuthor != null) {
            AuthorEditorDialog(
                author = editingAuthor!!,
                repository = viewModel.repository,
                onDismiss = { editingAuthor = null },
                onSave = { updatedAuthor, oldPhotoUrl ->
                    coroutineScope.launch {
                        val result = viewModel.repository.saveFeaturedAuthor(updatedAuthor, oldPhotoUrl)
                        result.onSuccess {
                            Toast.makeText(context, "কবি পরিচিতি ও ছবি ক্লাউড ফায়ারস্টোরে সফলভাবে সংরক্ষিত হয়েছে! ✅", Toast.LENGTH_SHORT).show()
                            editingAuthor = null
                        }.onFailure { err ->
                            Toast.makeText(context, "ক্লাউড সিঙ্ক ব্যর্থ: ${err.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }

        if (isCreatingNewAuthor) {
            AuthorEditorDialog(
                author = FeaturedAuthor(
                    id = "author_${System.currentTimeMillis()}",
                    name = "",
                    shortBio = "",
                    photoUrl = "",
                    displayOrder = authors.size + 1
                ),
                repository = viewModel.repository,
                onDismiss = { isCreatingNewAuthor = false },
                onSave = { newAuthor, _ ->
                    coroutineScope.launch {
                        val result = viewModel.repository.saveFeaturedAuthor(newAuthor)
                        result.onSuccess {
                            Toast.makeText(context, "নতুন কবি ফায়ারস্টোর ও লোকাল ডাটাবেজে সফলভাবে সংরক্ষিত হয়েছে! ✅", Toast.LENGTH_SHORT).show()
                            isCreatingNewAuthor = false
                        }.onFailure { err ->
                            Toast.makeText(context, "ক্লাউড সিঙ্ক ব্যর্থ: ${err.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }

        // --- DIALOGS FOR EDITING / CREATING LITERATURE ---
        if (editingLiterature != null) {
            LiteratureEditorDialog(
                authors = authors,
                literature = editingLiterature!!,
                onDismiss = { editingLiterature = null },
                onSave = { updatedLit ->
                    coroutineScope.launch {
                        viewModel.repository.saveFeaturedLiterature(updatedLit)
                        editingLiterature = null
                    }
                }
            )
        }

        if (isCreatingNewLiterature) {
            LiteratureEditorDialog(
                authors = authors,
                literature = FeaturedLiterature(
                    id = "lit_${System.currentTimeMillis()}",
                    authorId = authors.firstOrNull()?.id ?: "",
                    authorName = authors.firstOrNull()?.name ?: "",
                    title = "",
                    type = "কবিতা",
                    content = "",
                    excerpt = "",
                    displayOrder = literatures.size + 1
                ),
                onDismiss = { isCreatingNewLiterature = false },
                onSave = { newLit ->
                    coroutineScope.launch {
                        viewModel.repository.saveFeaturedLiterature(newLit)
                        isCreatingNewLiterature = false
                    }
                }
            )
        }
    }
}

@Composable
fun AuthorEditorDialog(
    author: FeaturedAuthor,
    repository: com.example.data.repository.LiteratureRepository,
    onDismiss: () -> Unit,
    onSave: (FeaturedAuthor, String?) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val originalPhotoUrl = remember { author.photoUrl }

    var name by remember { mutableStateOf(author.name) }
    var bio by remember { mutableStateOf(author.shortBio) }
    // Clean initial photoUrl if it was a legacy local device path
    var photoUrl by remember { 
        mutableStateOf(
            if (author.photoUrl.startsWith("http://") || author.photoUrl.startsWith("https://")) {
                author.photoUrl
            } else ""
        ) 
    }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val fallbackRes = getPoetFallbackDrawable(author.id, name)
    val isLocalPath = photoUrl.isNotBlank() && (
        photoUrl.startsWith("/data/") || photoUrl.startsWith("file:") || photoUrl.startsWith("content:")
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                isUploadingPhoto = true
                uploadError = null
                val result = repository.uploadFeaturedAuthorPhoto(author.id, uri)
                result.onSuccess { newUrl ->
                    photoUrl = newUrl
                    isUploadingPhoto = false
                    Toast.makeText(context, "ছবি Firebase Storage-এ সফলভাবে আপলোড হয়েছে! ✅", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    isUploadingPhoto = false
                    uploadError = err.message ?: "আপলোড ব্যর্থ হয়েছে"
                    Toast.makeText(context, "ছবি আপলোড ব্যর্থ: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isUploadingPhoto && !isSaving) onDismiss()
        },
        containerColor = AdminWhiteBg,
        title = {
            Text(
                if (author.name.isBlank()) "নতুন কবি/সাহিত্যিক যোগ" else "কবি পরিচিতি ও ছবি সম্পাদনা",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminPrimaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Photo Preview Card
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .border(3.dp, AdminCatYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            color = AdminCatPurple
                        )
                    } else {
                        AuthorProfileImage(
                            photoUrl = photoUrl,
                            authorName = name,
                            fallbackRes = fallbackRes,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Upload from phone gallery button
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isUploadingPhoto && !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminCatPurple,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (photoUrl.isBlank()) "গ্যালারি থেকে ছবি আপলোড করুন" else "নতুন ছবি আপলোড / পরিবর্তন করুন",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (photoUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { photoUrl = "" },
                        enabled = !isUploadingPhoto && !isSaving
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = AdminCatRed)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ছবি মুছে ফেলুন", color = AdminCatRed, fontSize = 12.sp)
                    }
                }

                if (isUploadingPhoto) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "ক্লাউড স্টোরেজে ছবি আপলোড হচ্ছে...",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = AdminCatPurple
                    )
                }

                if (uploadError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "⚠️ $uploadError",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = AdminCatRed
                    )
                }

                if (photoUrl.isNotBlank() && photoUrl.contains("firebasestorage.googleapis.com")) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = AdminWhiteBg,
                        border = adminWhiteCardBorder(AdminCatGreen),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AdminCatGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "ফায়ারবেস ক্লাউড স্টোরেজ সিঙ্ক সক্রিয়",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = AdminCatGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("কবির নাম *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("সংক্ষিপ্ত পরিচিতি") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { Text("ছবির ওয়েব URL (ঐচ্ছিক / সরাসরি লিংক)") },
                    placeholder = { Text("https://...") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = isLocalPath,
                    supportingText = {
                        if (isLocalPath) {
                            Text("⚠️ লোকাল ফাইল গ্রহণযোগ্য নয়! গ্যালারি বাটন চেপে আপলোড করুন।", color = AdminCatRed)
                        } else {
                            Text("গ্যালারি থেকে আপলোড করলে অটোমেটিক ক্লাউড URL তৈরি হবে।")
                        }
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Link, contentDescription = null)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "দয়া করে কবির নাম লিখুন", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val cleanUrl = photoUrl.trim()
                    if (cleanUrl.isNotBlank() && (cleanUrl.startsWith("/data/") || cleanUrl.startsWith("file:") || cleanUrl.startsWith("content:"))) {
                        Toast.makeText(context, "লোকাল ফাইল গ্রহণযোগ্য নয়! দয়া করে গ্যালারি থেকে আপলোড করুন।", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (cleanUrl.isNotBlank() && !cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                        Toast.makeText(context, "ছবির লিংক অবশ্যই https:// বা http:// হতে হবে।", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    isSaving = true
                    onSave(
                        author.copy(
                            name = name.trim(),
                            shortBio = bio.trim(),
                            photoUrl = cleanUrl
                        ),
                        originalPhotoUrl
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminCatGreen,
                    contentColor = Color.White
                ),
                enabled = !isUploadingPhoto && !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("সংরক্ষণ হচ্ছে...")
                } else {
                    Text("💾 সংরক্ষণ করুন")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUploadingPhoto && !isSaving
            ) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiteratureEditorDialog(
    authors: List<FeaturedAuthor>,
    literature: FeaturedLiterature,
    onDismiss: () -> Unit,
    onSave: (FeaturedLiterature) -> Unit
) {
    var selectedAuthor by remember {
        mutableStateOf(authors.find { it.id == literature.authorId } ?: authors.firstOrNull())
    }
    var title by remember { mutableStateOf(literature.title) }
    var type by remember { mutableStateOf(literature.type.ifBlank { "কবিতা" }) }
    var excerpt by remember { mutableStateOf(literature.excerpt) }

    // Stanzas / Paragraphs List
    val initialStanzas = remember(literature.content) {
        if (literature.content.isNotBlank()) {
            literature.content.split("\n\n").toMutableStateList()
        } else {
            mutableStateListOf("")
        }
    }

    var expanded by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = {
            Text(
                if (literature.title.isBlank()) "নতুন সাহিত্য যোগ করুন" else "সাহিত্য ও স্তবক সম্পাদনা",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminPrimaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAuthor?.name ?: "লেখক নির্বাচন করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("লেখক") },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        authors.forEach { auth ->
                            DropdownMenuItem(
                                text = { Text(auth.name) },
                                onClick = {
                                    selectedAuthor = auth
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("শিরোনাম") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = type,
                    onValueChange = { type = it },
                    label = { Text("ধরন (যেমন: কবিতা / গল্প)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = excerpt,
                    onValueChange = { excerpt = it },
                    label = { Text("সংক্ষিপ্ত প্রিভিউ (Excerpt)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "📜 স্তবক / অনুচ্ছেদ সম্পাদক (Stanza Block Editor):",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AdminCatYellow
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                initialStanzas.forEachIndexed { index, stanzaText ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = adminWhiteCardColors(),
                        elevation = adminWhiteCardElevation(),
                        border = adminWhiteCardBorder(AdminBorderLight)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "স্তবক/অনুচ্ছেদ ${index + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminPrimaryText
                                )
                                if (initialStanzas.size > 1) {
                                    IconButton(
                                        onClick = { initialStanzas.removeAt(index) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "ডিলিট",
                                            tint = AdminCatRed
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = stanzaText,
                                onValueChange = { initialStanzas[index] = it },
                                label = { Text("স্তবকের চরণসমূহ") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { initialStanzas.add("") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("➕ নতুন স্তবক/অনুচ্ছেদ যোগ করুন")
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPreview = true },
                    border = adminWhiteCardBorder(AdminCatPurple),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatPurple)
                ) {
                    Icon(imageVector = Icons.Default.Preview, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("👁️ প্রিভিউ")
                }

                Button(
                    onClick = {
                        val fullContent = initialStanzas.filter { it.isNotBlank() }.joinToString("\n\n")
                        val generatedExcerpt = if (excerpt.isNotBlank()) excerpt else fullContent.take(60) + "..."
                        if (selectedAuthor != null && title.isNotBlank() && fullContent.isNotBlank()) {
                            onSave(
                                literature.copy(
                                    authorId = selectedAuthor!!.id,
                                    authorName = selectedAuthor!!.name,
                                    title = title.trim(),
                                    type = type.trim(),
                                    excerpt = generatedExcerpt.trim(),
                                    content = fullContent.trim()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminCatGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("💾 সংরক্ষণ")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )

    // --- PREVIEW DIALOG ---
    if (showPreview) {
        val fullContent = initialStanzas.filter { it.isNotBlank() }.joinToString("\n\n")
        AlertDialog(
            onDismissRequest = { showPreview = false },
            containerColor = AdminWhiteBg,
            title = {
                Text(
                    "👁️ সাহিত্য প্রিভিউ (Reading Preview)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        title.ifBlank { "শিরোনামহীন" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = AdminPrimaryText
                        )
                    )
                    Text(
                        "✍ ${selectedAuthor?.name ?: "অজ্ঞাত লেখক"} | 🏷️ $type",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdminSecondaryText
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        fullContent.ifBlank { "লেখা ফাঁকা রয়েছে..." },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                            lineHeight = 26.sp,
                            color = AdminPrimaryText
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPreview = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminCatPurple,
                        contentColor = Color.White
                    )
                ) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }
}
