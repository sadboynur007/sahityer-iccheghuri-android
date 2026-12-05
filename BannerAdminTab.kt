package com.example.ui.screens.admin

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.example.data.model.BannerModel
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatOrange
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.example.ui.widgets.PromotionalBannerSlideItem
import com.example.util.BannerImageCompressionUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BannerAdminTab(viewModel: MainViewModel) {
    AdminPureWhiteTheme(accentColor = AdminCatOrange) {
    val context = LocalContext.current
    val allBanners by viewModel.allPromotionalBanners.collectAsState(initial = emptyList())
    val deletingBannerIds by viewModel.deletingBannerIds.collectAsState()

    var showAddEditDialog by remember { mutableStateOf(false) }
    var bannerToEdit by remember { mutableStateOf<BannerModel?>(null) }
    var bannerToDelete by remember { mutableStateOf<BannerModel?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg)
            .padding(16.dp)
            .testTag("admin_banner_tab")
    ) {
        // Top Summary & Action Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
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
                        text = "🖼️ প্রমোশনাল ব্যানার ব্যবস্থাপনা",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatOrange
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "মোট ব্যানার: ${allBanners.size}টি | সক্রিয়: ${allBanners.count { it.isActive && it.hasValidImage() }}টি | নিষ্ক্রিয়: ${allBanners.count { !it.isActive }}টি",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                }

                Button(
                    onClick = {
                        bannerToEdit = null
                        showAddEditDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("admin_add_promotional_banner_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন ব্যানার যোগ করুন")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (allBanners.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ViewCarousel,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "এখনো কোনো প্রমোশনাল ব্যানার যোগ করা হয়নি",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "হোম স্ক্রিনে অটো-স্লাইডিং প্রমোশনাল ব্যানার দেখাতে নতুন ব্যানার যুক্ত করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            bannerToEdit = null
                            showAddEditDialog = true
                        },
                        modifier = Modifier.testTag("admin_empty_add_banner_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("প্রথম ব্যানার তৈরি করুন")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allBanners, key = { it.id }) { item ->
                    BannerAdminItemCard(
                        banner = item,
                        isDeleting = deletingBannerIds.contains(item.id),
                        onToggleActive = { active ->
                            viewModel.togglePromotionalBannerActive(item.id, active) { success, err ->
                                if (success) {
                                    Toast.makeText(
                                        context,
                                        if (active) "ব্যানার সক্রিয় করা হয়েছে" else "ব্যানার নিষ্ক্রিয় করা হয়েছে",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    Toast.makeText(context, "ত্রুটি: $err", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onOrderChange = { newOrder ->
                            viewModel.updatePromotionalBannerOrder(item.id, newOrder) { success, err ->
                                if (success) {
                                    Toast.makeText(context, "ব্যানারের ক্রম আপডেট হয়েছে ($newOrder)", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "ত্রুটি: $err", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onEdit = {
                            bannerToEdit = item
                            showAddEditDialog = true
                        },
                        onDelete = {
                            bannerToDelete = item
                        }
                    )
                }
            }
        }
    }

    if (showAddEditDialog) {
        val nextDefaultOrder = remember(allBanners) {
            (allBanners.maxOfOrNull { it.order } ?: 0) + 1
        }
        val editingBanner = bannerToEdit
        BannerAddEditDialog(
            existingBanner = editingBanner,
            defaultOrder = nextDefaultOrder,
            isDeleting = editingBanner != null && deletingBannerIds.contains(editingBanner.id),
            onDismiss = {
                showAddEditDialog = false
                bannerToEdit = null
            },
            onRequestDelete = if (editingBanner != null) {
                { bannerToDelete = editingBanner }
            } else {
                null
            },
            onSave = { updatedBanner, onComplete ->
                viewModel.savePromotionalBanner(updatedBanner) { success, err ->
                    onComplete()
                    if (success) {
                        Toast.makeText(
                            context,
                            if (bannerToEdit == null) "নতুন ব্যানার সফলভাবে সংরক্ষণ করা হয়েছে!" else "ব্যানার সফলভাবে আপডেট করা হয়েছে!",
                            Toast.LENGTH_SHORT
                        ).show()
                        showAddEditDialog = false
                        bannerToEdit = null
                    } else {
                        Toast.makeText(context, "সংরক্ষণ ব্যর্থ: $err", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    if (bannerToDelete != null) {
        val target = bannerToDelete!!
        val isDeletingTarget = deletingBannerIds.contains(target.id)
        BannerDeleteConfirmationDialog(
            isDeleting = isDeletingTarget,
            onDismiss = {
                if (!isDeletingTarget) {
                    bannerToDelete = null
                }
            },
            onConfirmDelete = {
                val targetId = target.id
                viewModel.deletePromotionalBanner(targetId) { success, message ->
                    if (success) {
                        bannerToDelete = null
                        if (bannerToEdit?.id == targetId) {
                            showAddEditDialog = false
                            bannerToEdit = null
                        }
                        Toast.makeText(
                            context,
                            message ?: "ব্যানার সফলভাবে মুছে ফেলা হয়েছে।",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            message ?: "ব্যানার মুছে ফেলা যায়নি। আবার চেষ্টা করুন।",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
    }
}

@Composable
internal fun BannerDeleteConfirmationDialog(
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isDeleting) {
                onDismiss()
            }
        },
        containerColor = AdminWhiteBg,
        icon = {
            Icon(
                Icons.Default.Delete,
                contentDescription = "ব্যানার মুছে ফেলুন",
                tint = AdminCatRed
            )
        },
        title = {
            Text(
                text = "ব্যানার মুছে ফেলবেন?",
                color = AdminPrimaryText,
                modifier = Modifier.testTag("delete_banner_dialog_title")
            )
        },
        text = {
            Text(
                text = "আপনি কি নিশ্চিতভাবে এই ব্যানারটি স্থায়ীভাবে মুছে ফেলতে চান? এটি আর ফিরিয়ে আনা যাবে না।",
                color = AdminSecondaryText,
                modifier = Modifier.testTag("delete_banner_dialog_message")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isDeleting) {
                        onConfirmDelete()
                    }
                },
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_delete_banner_btn")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(16.dp)
                            .testTag("delete_banner_loading_indicator"),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("হ্যাঁ, মুছুন")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    if (!isDeleting) {
                        onDismiss()
                    }
                },
                enabled = !isDeleting,
                modifier = Modifier.testTag("cancel_delete_banner_btn")
            ) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}

@Composable
internal fun BannerAdminItemCard(
    banner: BannerModel,
    isDeleting: Boolean = false,
    onToggleActive: (Boolean) -> Unit,
    onOrderChange: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val decodedBitmap = remember(banner.imageBase64) {
        if (banner.imageBase64.isNotBlank()) {
            BannerImageCompressionUtil.decodeBannerBase64ToBitmap(banner.imageBase64)
        } else {
            null
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_banner_card_${banner.id}"),
        colors = adminWhiteCardColors(),
        border = adminWhiteCardBorder(),
        shape = RoundedCornerShape(14.dp),
        elevation = adminWhiteCardElevation()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top bar: Order controls, Active badge & switch, Edit/Delete actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "ক্রম (Order): ${banner.order}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = { if (banner.order > 1) onOrderChange(banner.order - 1) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "ক্রম কমান",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = { onOrderChange(banner.order + 1) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "ক্রম বাড়ান",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        color = if (banner.isActive) Color(0xFF059669).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (banner.isActive) "● সক্রিয়" else "○ নিষ্ক্রিয়",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (banner.isActive) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = banner.isActive,
                        onCheckedChange = onToggleActive,
                        enabled = !isDeleting,
                        modifier = Modifier
                            .scale(0.8f)
                            .testTag("toggle_banner_${banner.id}")
                    )
                    IconButton(
                        onClick = onEdit,
                        enabled = !isDeleting,
                        modifier = Modifier.testTag("edit_banner_${banner.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = AdminCatBlue)
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        modifier = Modifier.testTag("delete_banner_${banner.id}")
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = AdminCatRed
                            )
                        } else {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "ব্যানার মুছে ফেলুন",
                                tint = AdminCatRed
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Banner Preview Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AdminWhiteBg)
                        .border(1.dp, AdminBorderLight, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (decodedBitmap != null) {
                        Image(
                            bitmap = decodedBitmap.asImageBitmap(),
                            contentDescription = banner.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (banner.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = banner.imageUrl,
                            contentDescription = banner.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = AdminSecondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = banner.title.ifBlank { "(শিরোনামহীন ব্যানার)" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (banner.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val actionSummary = when {
                        banner.routeName.isNotBlank() -> "অভ্যন্তরীণ রুট: ${banner.routeName}"
                        banner.linkUrl.isNotBlank() -> "বাহ্যিক লিঙ্ক: ${banner.linkUrl}"
                        else -> "ট্যাপ অ্যাকশন নেই"
                    }
                    Text(
                        text = actionSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (banner.buttonText.isNotBlank()) {
                        Text(
                            text = "বাটন টেক্সট: ${banner.buttonText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BannerAddEditDialog(
    existingBanner: BannerModel?,
    defaultOrder: Int,
    isDeleting: Boolean = false,
    onDismiss: () -> Unit,
    onRequestDelete: (() -> Unit)? = null,
    onSave: (BannerModel, onComplete: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existingBanner?.title ?: "") }
    var subtitle by remember { mutableStateOf(existingBanner?.subtitle ?: "") }
    var imageUrl by remember { mutableStateOf(existingBanner?.imageUrl ?: "") }
    var imageBase64 by remember { mutableStateOf(existingBanner?.imageBase64 ?: "") }
    var buttonText by remember { mutableStateOf(existingBanner?.buttonText ?: "") }
    var linkUrl by remember { mutableStateOf(existingBanner?.linkUrl ?: "") }
    var routeName by remember { mutableStateOf(existingBanner?.routeName ?: "") }
    var orderText by remember { mutableStateOf((existingBanner?.order ?: defaultOrder).toString()) }
    var isActive by remember { mutableStateOf(existingBanner?.isActive ?: true) }

    var isCompressingImage by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var compressionInfoText by remember { mutableStateOf("") }
    var routeDropdownExpanded by remember { mutableStateOf(false) }

    val predefinedRoutes = remember {
        listOf(
            "" to "কোনো অভ্যন্তরীণ পেজ নয় (None)",
            "submit_writing" to "✍ লেখা জমা দিন (Submit Writing)",
            "ebook_list" to "📚 ইবুক কর্নার (Ebook Library)",
            "plan_selection" to "🌿 সদস্যপদ প্ল্যান (Membership Plans)",
            "payment" to "💳 সহযোগিতা ও পেমেন্ট (Payment)",
            "tutorial_list" to "🎓 ভিডিও টিউটোরিয়াল (Tutorials)",
            "calendar" to "📅 বাংলা ক্যালেন্ডার (Calendar)",
            "saved_writings" to "🔖 সেরা সাহিত্য (Saved Writings)",
            "search" to "🔍 অনুসন্ধান (Search)"
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressingImage = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    BannerImageCompressionUtil.compressBannerFromUri(context, uri)
                }
                isCompressingImage = false
                result.onSuccess { compressed ->
                    imageBase64 = compressed.base64String
                    compressionInfoText = "গ্যালারি ছবি প্রস্তুত (${compressed.width}x${compressed.height}, ${compressed.byteSize / 1024} KB)"
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "ছবি লোড ব্যর্থ হয়েছে", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val previewBanner = remember(title, subtitle, imageUrl, imageBase64, buttonText, linkUrl, routeName, isActive, orderText) {
        BannerModel(
            id = existingBanner?.id ?: "preview",
            title = title,
            subtitle = subtitle,
            imageUrl = imageUrl,
            imageBase64 = imageBase64,
            linkUrl = linkUrl,
            routeName = routeName,
            buttonText = buttonText,
            isActive = isActive,
            order = orderText.toIntOrNull() ?: 1
        )
    }

    Dialog(
        onDismissRequest = { if (!isSaving && !isDeleting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = AdminWhiteBg,
            border = BorderStroke(1.dp, AdminBorderLight),
            tonalElevation = 0.dp,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (existingBanner == null) "🖼️ নতুন প্রমোশনাল ব্যানার তৈরি করুন" else "✏️ প্রমোশনাল ব্যানার সম্পাদনা করুন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatOrange
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live Preview Box
                var showPreviewDetailsDialog by remember { mutableStateOf(false) }
                Text(
                    text = "লাইভ প্রিভিউ (১৬:৯ ক্যারোসেল কার্ড — ক্লিক করে বিস্তারিত প্রিভিউ দেখুন):",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AdminSecondaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                PromotionalBannerSlideItem(
                    banner = previewBanner,
                    onBannerTap = {},
                    onOpenDetails = { showPreviewDetailsDialog = true }
                )

                if (showPreviewDetailsDialog) {
                    com.example.ui.widgets.PromotionalBannerDetailsDialog(
                        banner = previewBanner,
                        onDismiss = { showPreviewDetailsDialog = false },
                        onActionTap = { showPreviewDetailsDialog = false }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Image Selection Source Buttons (Gallery Picker OR Image URL)
                Text(
                    text = "১. ব্যানারের ছবি নির্বাচন (আবশ্যক):",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminPrimaryText
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isCompressingImage && !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatPurple, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("banner_pick_gallery_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isCompressingImage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("প্রসেস হচ্ছে...")
                        } else {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("গ্যালারি থেকে ছবি নিন")
                        }
                    }

                    if (imageBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                imageBase64 = ""
                                compressionInfoText = ""
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("রিসেট")
                        }
                    }
                }

                if (compressionInfoText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "✓ $compressionInfoText",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF10B981)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("অথবা ছবির সরাসরি লিঙ্ক (Image URL - https://...)") },
                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_image_url_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Title & Subtitle
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ব্যানারের শিরোনাম (Title - ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_title_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("সাবটাইটেল / বিস্তারিত বিবরণ (Subtitle - ঐচ্ছিক)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_subtitle_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = buttonText,
                    onValueChange = { buttonText = it },
                    label = { Text("বাটন টেক্সট (যেমন: বিস্তারিত দেখুন / অংশ নিন - ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_button_text_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Navigation Target: Internal Route OR External Link
                Text(
                    text = "২. ক্লিক অ্যাকশন (ঐচ্ছিক - অ্যাপ পেজ অথবা বাহ্যিক লিঙ্ক):",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                ExposedDropdownMenuBox(
                    expanded = routeDropdownExpanded,
                    onExpandedChange = { routeDropdownExpanded = !routeDropdownExpanded }
                ) {
                    val selectedRouteLabel = predefinedRoutes.find { it.first == routeName }?.second
                        ?: if (routeName.isBlank()) "কোনো অভ্যন্তরীণ পেজ নয় (None)" else routeName

                    OutlinedTextField(
                        value = selectedRouteLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("অভ্যন্তরীণ অ্যাপ পেজ (Internal Route)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = routeDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = routeDropdownExpanded,
                        onDismissRequest = { routeDropdownExpanded = false }
                    ) {
                        predefinedRoutes.forEach { (routeKey, routeLabel) ->
                            DropdownMenuItem(
                                text = { Text(routeLabel) },
                                onClick = {
                                    routeName = routeKey
                                    routeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = linkUrl,
                    onValueChange = { linkUrl = it },
                    label = { Text("বাহ্যিক ওয়েব লিঙ্ক (External Link - https://...)") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_link_url_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Display Order & Active Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = orderText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                orderText = input
                            }
                        },
                        label = { Text("প্রদর্শনের ক্রম (Order)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("banner_order_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isActive = !isActive }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isActive) "সক্রিয়" else "নিষ্ক্রিয়",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            modifier = Modifier.testTag("banner_active_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (existingBanner != null && onRequestDelete != null) {
                    OutlinedButton(
                        onClick = onRequestDelete,
                        enabled = !isSaving && !isCompressingImage && !isDeleting,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_dialog_delete_banner_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "ব্যানার মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🗑 ব্যানার মুছে ফেলুন")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Save & Cancel Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving && !isDeleting
                    ) {
                        Text("বাতিল", color = AdminCatRed)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = {
                            val trimmedUrl = imageUrl.trim()
                            if (imageBase64.isBlank() && trimmedUrl.isBlank()) {
                                Toast.makeText(
                                    context,
                                    "অনুগ্রহ করে গ্যালারি থেকে ব্যানারের ছবি নির্বাচন করুন অথবা ছবির বৈধ লিঙ্ক দিন।",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@Button
                            }
                            if (imageBase64.isBlank() && !BannerModel.isValidExternalUrl(trimmedUrl)) {
                                Toast.makeText(
                                    context,
                                    "ছবির লিঙ্কটি অবশ্যই http:// অথবা https:// দিয়ে শুরু হতে হবে।",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@Button
                            }
                            val trimmedLink = linkUrl.trim()
                            if (trimmedLink.isNotBlank() && !BannerModel.isValidExternalUrl(trimmedLink)) {
                                Toast.makeText(
                                    context,
                                    "বাহ্যিক লিঙ্কটি অবশ্যই http:// অথবা https:// দিয়ে শুরু হতে হবে।",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@Button
                            }
                            val parsedOrder = orderText.toIntOrNull()?.coerceAtLeast(1) ?: 1

                            isSaving = true
                            val finalBanner = BannerModel(
                                id = existingBanner?.id ?: "",
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                imageUrl = trimmedUrl,
                                imageBase64 = imageBase64.trim(),
                                linkUrl = trimmedLink,
                                routeName = routeName.trim(),
                                buttonText = buttonText.trim(),
                                isActive = isActive,
                                order = parsedOrder,
                                createdAt = existingBanner?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )
                            onSave(finalBanner) {
                                isSaving = false
                            }
                        },
                        enabled = !isSaving && !isCompressingImage && !isDeleting,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                        modifier = Modifier.testTag("banner_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সংরক্ষণ হচ্ছে...")
                        } else {
                            Text(if (existingBanner == null) "ব্যানার সংরক্ষণ করুন" else "আপডেট সংরক্ষণ করুন")
                        }
                    }
                }
            }
        }
    }
}
