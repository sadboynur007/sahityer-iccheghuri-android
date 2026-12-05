package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Announcement
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatOrange
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import com.example.ui.widgets.ScrollingAnnouncementBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementAdminTab(viewModel: MainViewModel) {
    AdminPureWhiteTheme(accentColor = AdminCatOrange) {
    val context = LocalContext.current
    val allAnnouncements by viewModel.allAnnouncements.collectAsState(initial = emptyList())

    var showAddEditDialog by remember { mutableStateOf(false) }
    var announcementToEdit by remember { mutableStateOf<Announcement?>(null) }
    var announcementToDelete by remember { mutableStateOf<Announcement?>(null) }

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
                        text = "📣 স্ক্রলিং ঘোষণা পরিচালনা",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatOrange
                    )
                    Text(
                        text = "মোট ঘোষণা: ${allAnnouncements.size}টি | সক্রিয়: ${allAnnouncements.count { it.isActive }}টি",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminSecondaryText
                    )
                }

                Button(
                    onClick = {
                        announcementToEdit = null
                        showAddEditDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("admin_add_announcement_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন ঘোষণা")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Announcements List
        if (allAnnouncements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "এখনো কোনো স্ক্রলিং ঘোষণা তৈরি করা হয়নি",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = {
                        announcementToEdit = null
                        showAddEditDialog = true
                    }) {
                        Text("প্রথম ঘোষণা তৈরি করুন")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(allAnnouncements, key = { it.id }) { item ->
                    AnnouncementAdminCard(
                        announcement = item,
                        onToggleActive = { active ->
                            viewModel.toggleAnnouncementActive(item.id, active) { success, err ->
                                if (success) {
                                    Toast.makeText(context, if (active) "ঘোষণা সক্রিয় করা হয়েছে" else "ঘোষণা নিষ্ক্রিয় করা হয়েছে", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "ত্রুটি: $err", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onEdit = {
                            announcementToEdit = item
                            showAddEditDialog = true
                        },
                        onDelete = {
                            announcementToDelete = item
                        }
                    )
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddEditDialog) {
        AnnouncementAddEditDialog(
            existingAnnouncement = announcementToEdit,
            onDismiss = { showAddEditDialog = false },
            onSave = { updatedAnnouncement ->
                viewModel.saveAnnouncement(updatedAnnouncement) { success, err ->
                    if (success) {
                        Toast.makeText(context, "ঘোষণা সফলভাবে সংরক্ষণ করা হয়েছে", Toast.LENGTH_SHORT).show()
                        showAddEditDialog = false
                    } else {
                        Toast.makeText(context, "সংরক্ষণ ব্যর্থ: $err", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (announcementToDelete != null) {
        val target = announcementToDelete!!
        AlertDialog(
            onDismissRequest = { announcementToDelete = null },
            containerColor = AdminWhiteBg,
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AdminCatRed) },
            title = { Text("ঘোষণা মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
            text = {
                Text("আপনি কি নিশ্চিতভাবে এই ঘোষণাটি মুছে ফেলতে চান?\n\n\"${target.text.take(60)}${if (target.text.length > 60) "..." else ""}\"", color = AdminSecondaryText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        announcementToDelete = null
                        viewModel.deleteAnnouncement(id) { success, err ->
                            if (success) {
                                Toast.makeText(context, "ঘোষণা মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "মুছে ফেলা ব্যর্থ: $err", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { announcementToDelete = null }) {
                    Text("বাতিল", color = AdminCatRed)
                }
            }
        )
    }
    }
}

@Composable
fun AnnouncementAdminCard(
    announcement: Announcement,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cardBg = remember(announcement.backgroundColor) {
        Announcement.parseColorSafely(announcement.backgroundColor, Color(0xFF1E293B))
    }
    val textColor = remember(announcement.textColor) {
        Announcement.parseColorSafely(announcement.textColor, Color(0xFFF8FAFC))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = adminWhiteCardColors(),
        border = adminWhiteCardBorder(),
        shape = RoundedCornerShape(12.dp),
        elevation = adminWhiteCardElevation()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Order badge, Active switch, Action icons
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
                            text = "ক্রম: ${announcement.order}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = if (announcement.isActive) Color(0xFF059669).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (announcement.isActive) "● সক্রিয়" else "○ নিষ্ক্রিয়",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (announcement.isActive) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = announcement.isActive,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.scale(0.8f)
                    )

                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = AdminCatBlue)
                    }

                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = AdminCatRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Announcement Text
            Text(
                text = announcement.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Details / Attributes Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Banner Background & Text Color swatches
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(textColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                    )
                }

                // Festival badge
                val festivalLabel = when (announcement.eventType) {
                    "eid" -> "🌙 ঈদ"
                    "sharadiya" -> "🪔 পূজা"
                    "rain" -> "🌧️ বর্ষা"
                    else -> "🕊️ সাধারণ"
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = festivalLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "গতি: ${announcement.scrollSpeed}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "ফন্ট: ${announcement.fontSize}sp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (announcement.targetUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "URL সংযুক্ত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementAddEditDialog(
    existingAnnouncement: Announcement?,
    onDismiss: () -> Unit,
    onSave: (Announcement) -> Unit
) {
    var text by remember { mutableStateOf(existingAnnouncement?.text ?: "") }
    var isActive by remember { mutableStateOf(existingAnnouncement?.isActive ?: true) }
    var order by remember { mutableStateOf(existingAnnouncement?.order?.toString() ?: "1") }
    var backgroundColor by remember { mutableStateOf(existingAnnouncement?.backgroundColor ?: "#1E293B") }
    var textColor by remember { mutableStateOf(existingAnnouncement?.textColor ?: "#F8FAFC") }
    var fontSize by remember { mutableStateOf(existingAnnouncement?.fontSize?.toString() ?: "14") }
    var scrollSpeed by remember { mutableStateOf(existingAnnouncement?.scrollSpeed ?: 20) }
    var targetUrl by remember { mutableStateOf(existingAnnouncement?.targetUrl ?: "") }
    var eventType by remember { mutableStateOf(existingAnnouncement?.eventType?.takeIf { it.isNotBlank() } ?: "general") }
    var eventTypeExpanded by remember { mutableStateOf(false) }

    val festivalOptions = listOf(
        "general" to "সাধারণ (পাখি)",
        "eid" to "ঈদ মোবারক",
        "sharadiya" to "শারদীয় দুর্গোৎসব",
        "rain" to "বর্ষা / বৃষ্টি"
    )

    val bgPresets = listOf(
        "#FFFFFF" to "সাদা ব্যানার",
        "#FEF3C7" to "হলুদ ব্যানার",
        "#168BCB" to "নীল ব্যানার",
        "#FCE7F3" to "গোলাপি ব্যানার",
        "#1E293B" to "নেভি ব্লু",
        "#881337" to "রক্তিম মেরুন",
        "#064E3B" to "পান্না সবুজ",
        "#312E81" to "রয়েল নীল",
        "#0F172A" to "মিডনাইট ব্ল্যাক",
        "#D49A00" to "উজ্জ্বল হলুদ",
        "#E83E91" to "উজ্জ্বল গোলাপি",
        "#219653" to "সবুজ ব্যানার",
        "#D93636" to "লাল ব্যানার"
    )

    val announcementTextColors = remember {
        listOf(
            AnnouncementTextColorItem(1, "ক্লাসিক সাদা", Color(0xFFFFFFFF), "#FFFFFF"),
            AnnouncementTextColorItem(2, "উজ্জ্বল হলুদ", Color(0xFFFFEB3B), "#FFEB3B"),
            AnnouncementTextColorItem(3, "ভাইব্রেন্ট স্কাই ব্লু", Color(0xFF29B6F6), "#29B6F6"),
            AnnouncementTextColorItem(4, "সফট কোরাল পিঙ্ক", Color(0xFFFF8A80), "#FF8A80"),
            AnnouncementTextColorItem(5, "নিয়ন লাইম গ্রিন", Color(0xFF00E676), "#00E676"),
            AnnouncementTextColorItem(6, "গোল্ডেন অরেঞ্জ", Color(0xFFFF9800), "#FF9800"),
            AnnouncementTextColorItem(7, "অ্যাকোয়া মিন্ট", Color(0xFF1DE9B6), "#1DE9B6"),
            AnnouncementTextColorItem(8, "সফট ল্যাভেন্ডার", Color(0xFFE1BEE7), "#E1BEE7"),
            AnnouncementTextColorItem(9, "প্রিমিয়াম আইভরি ক্রিম", Color(0xFFFFF9C4), "#FFF9C4"),
            AnnouncementTextColorItem(10, "উজ্জ্বল লাল", Color(0xFFD93636), "#D93636"),
            AnnouncementTextColorItem(11, "ক্লাসিক নীল", Color(0xFF168BCB), "#168BCB"),
            AnnouncementTextColorItem(12, "গাঢ় সবুজ", Color(0xFF219653), "#219653"),
            AnnouncementTextColorItem(13, "গাঢ় কালো", Color(0xFF171717), "#171717")
        )
    }

    // Temporary preview announcement
    val previewAnnouncement = remember(text, isActive, order, backgroundColor, textColor, fontSize, scrollSpeed, targetUrl, eventType) {
        Announcement(
            id = existingAnnouncement?.id ?: "preview",
            text = text.ifBlank { "এখানে আপনার স্ক্রলিং ঘোষণা টেক্সট প্রদর্শিত হবে..." },
            isActive = true,
            order = order.toIntOrNull() ?: 1,
            backgroundColor = backgroundColor,
            textColor = textColor,
            fontSize = fontSize.toIntOrNull() ?: 14,
            scrollSpeed = scrollSpeed,
            targetUrl = targetUrl,
            eventType = eventType
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = {
            Text(
                text = if (existingAnnouncement != null) "ঘোষণা সম্পাদনা করুন" else "নতুন স্ক্রলিং ঘোষণা তৈরি করুন",
                fontWeight = FontWeight.Bold,
                color = AdminPrimaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Live Preview Section
                Text(
                    text = "লাইভ প্রিভিউ (Home Screen Look):",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                ScrollingAnnouncementBar(
                    announcements = listOf(previewAnnouncement),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Announcement Text Input
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("ঘোষণার বিবরণ (বাংলায় লিখুন) *") },
                    placeholder = { Text("যেমন: বিশেষ ছড়া ও কবিতা প্রতিযোগিতা ২০২৬ শুরু হয়েছে...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Festival / Animation Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = eventTypeExpanded,
                    onExpandedChange = { eventTypeExpanded = !eventTypeExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val currentLabel = festivalOptions.find { it.first == eventType }?.second ?: "সাধারণ (পাখি)"
                    OutlinedTextField(
                        value = currentLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("উৎসব বা অ্যানিমেশনের ধরণ") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = eventTypeExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = eventTypeExpanded,
                        onDismissRequest = { eventTypeExpanded = false }
                    ) {
                        festivalOptions.forEach { (typeKey, typeLabel) ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when (typeKey) {
                                                "eid" -> "🌙 $typeLabel"
                                                "sharadiya" -> "🪔 $typeLabel"
                                                "rain" -> "🌧️ $typeLabel"
                                                else -> "🕊️ $typeLabel"
                                            },
                                            fontWeight = if (eventType == typeKey) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                onClick = {
                                    eventType = typeKey
                                    eventTypeExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active status and Order
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isActive) "সক্রিয় রাখুন" else "নিষ্ক্রিয় রাখুন",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    OutlinedTextField(
                        value = order,
                        onValueChange = { order = it.filter { char -> char.isDigit() } },
                        label = { Text("ক্রমিক নম্বর") },
                        modifier = Modifier.width(110.dp),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scroll Speed Selector
                Text(
                    text = "স্ক্রলিং গতি (গতি নির্ধারণ): ${scrollSpeed}s",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(12 to "দ্রুত (12s)", 20 to "স্বাভাবিক (20s)", 30 to "ধীর (30s)").forEach { (spd, lbl) ->
                        FilterChip(
                            selected = scrollSpeed == spd,
                            onClick = { scrollSpeed = spd },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Background Color Presets
                val selectedBgName = bgPresets.find { isHexMatching(it.first, backgroundColor) }?.second ?: backgroundColor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "পটভূমির রঙ (Background Color):",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "নির্বাচিত: $selectedBgName",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bgPresets.forEach { (hex, name) ->
                        val isSelected = isHexMatching(hex, backgroundColor)
                        val swatchColor = Announcement.parseColorSafely(hex, Color.DarkGray)
                        val isLight = (0.299 * swatchColor.red + 0.587 * swatchColor.green + 0.114 * swatchColor.blue) > 0.5
                        val checkTint = if (isLight) Color(0xFF0F172A) else Color.White
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(swatchColor)
                                .clickable { backgroundColor = hex }
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .semantics {
                                    contentDescription = "$name পটভূমির রঙ${if (isSelected) ", নির্বাচিত" else ""}"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "$name নির্বাচিত",
                                    tint = checkTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Text Color Presets
                val selectedColorItem = announcementTextColors.find { isTextColorSelected(it, textColor) } ?: announcementTextColors.first()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "লেখার রঙ (Text Color):",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "নির্বাচিত: ${selectedColorItem.name}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                // Responsive Horizontal Scrollable Swatches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    announcementTextColors.forEach { item ->
                        val isSelected = isTextColorSelected(item, textColor)
                        val isLight = (0.299 * item.color.red + 0.587 * item.color.green + 0.114 * item.color.blue) > 0.5
                        val checkTint = if (isLight) Color(0xFF0F172A) else Color.White

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(item.color)
                                .clickable {
                                    textColor = item.hex
                                }
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .semantics {
                                    contentDescription = "${item.name} লেখার রঙ${if (isSelected) ", নির্বাচিত" else ""}"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "${item.name} নির্বাচিত",
                                    tint = checkTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Target URL
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("ঐচ্ছিক ক্লিকযোগ্য লিংক (Target URL)") },
                    placeholder = { Text("https://example.com বা ফেসবুক গ্রুপ লিংক") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isBlank()) return@Button
                    val finalAnnouncement = Announcement(
                        id = existingAnnouncement?.id ?: "",
                        text = text.trim(),
                        isActive = isActive,
                        order = order.toIntOrNull() ?: 1,
                        backgroundColor = backgroundColor,
                        textColor = textColor,
                        fontSize = fontSize.toIntOrNull() ?: 14,
                        scrollSpeed = scrollSpeed,
                        targetUrl = targetUrl.trim(),
                        eventType = eventType,
                        createdAt = existingAnnouncement?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                        createdBy = existingAnnouncement?.createdBy ?: "Admin"
                    )
                    onSave(finalAnnouncement)
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White)
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}

// Scale helper for Switch
private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.size((52 * scale).dp, (32 * scale).dp)
)

data class AnnouncementTextColorItem(
    val id: Int,
    val name: String,
    val color: Color,
    val hex: String
)

private fun isHexMatching(presetHex: String, currentHex: String): Boolean {
    val cleanCurrent = currentHex.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
    val cleanPreset = presetHex.trim().removePrefix("#")
    if (cleanCurrent.equals(cleanPreset, ignoreCase = true)) return true
    if (cleanCurrent.equals("FF$cleanPreset", ignoreCase = true)) return true
    return false
}

private fun isTextColorSelected(item: AnnouncementTextColorItem, currentHex: String): Boolean {
    if (isHexMatching(item.hex, currentHex)) return true
    val cleanCurrent = currentHex.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
    return when (item.id) {
        1 -> cleanCurrent.equals("F8FAFC", ignoreCase = true) || cleanCurrent.equals("FFF", ignoreCase = true)
        2 -> cleanCurrent.equals("FDE047", ignoreCase = true) || cleanCurrent.equals("D49A00", ignoreCase = true)
        3 -> cleanCurrent.equals("38BDF8", ignoreCase = true)
        4 -> cleanCurrent.equals("FDA4AF", ignoreCase = true)
        13 -> cleanCurrent.equals("000000", ignoreCase = true) || cleanCurrent.equals("000", ignoreCase = true)
        else -> false
    }
}

