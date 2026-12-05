package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import com.example.data.model.MagicBoxChallenge
import com.example.data.model.MagicBoxGift
import com.example.data.model.MagicBoxSelector
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGolden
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun MagicBoxAdminTab(viewModel: MainViewModel) {
    AdminPureWhiteTheme(accentColor = AdminCatGolden) {
    val context = LocalContext.current
    val allGifts by viewModel.allMagicBoxGifts.collectAsState()
    val allChallenges by viewModel.allMagicBoxChallenges.collectAsState()

    // 0 = Gifts (Active/Draft), 1 = Challenges, 2 = Archived Gifts & Challenges
    var sectionIndex by remember { mutableIntStateOf(0) }

    var showGiftEditor by remember { mutableStateOf(false) }
    var giftToEdit by remember { mutableStateOf<MagicBoxGift?>(null) }
    var giftToPreview by remember { mutableStateOf<MagicBoxGift?>(null) }
    var giftToDelete by remember { mutableStateOf<MagicBoxGift?>(null) }

    var showChallengeEditor by remember { mutableStateOf(false) }
    var challengeToEdit by remember { mutableStateOf<MagicBoxChallenge?>(null) }
    var challengeToDelete by remember { mutableStateOf<MagicBoxChallenge?>(null) }

    val activeGifts = remember(allGifts) { allGifts.filter { !it.isArchived && it.status != MagicBoxGift.STATUS_ARCHIVED } }
    val archivedGifts = remember(allGifts) { allGifts.filter { it.isArchived || it.status == MagicBoxGift.STATUS_ARCHIVED } }
    val activeChallenges = remember(allChallenges) { allChallenges.filter { !it.isArchived && it.status != MagicBoxGift.STATUS_ARCHIVED } }
    val archivedChallenges = remember(allChallenges) { allChallenges.filter { it.isArchived || it.status == MagicBoxGift.STATUS_ARCHIVED } }

    val todayKolkata = remember { MagicBoxSelector.getTodayDateStringKolkata() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg)
            .padding(16.dp)
            .testTag("admin_magic_box_tab")
    ) {
        // Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🪁 জাদুর বাক্স পরিচালনা (Magic Box CMS)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminCatGolden
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "উপহার: ${activeGifts.size} টি (প্রকাশিত: ${activeGifts.count { it.status == MagicBoxGift.STATUS_PUBLISHED }} | ড্রাফট: ${activeGifts.count { it.status == MagicBoxGift.STATUS_DRAFT }}) • চ্যালেঞ্জ: ${activeChallenges.size} টি • আর্কাইভ: ${archivedGifts.size + archivedChallenges.size} টি",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminPrimaryText
                        )
                        Text(
                            text = "টাইমজোন: Asia/Kolkata (আজ: $todayKolkata) • ফ্রি-প্ল্যান ডেট-ভিত্তিক প্রদর্শন (কোনো পেইড সার্ভার শিডিউলার ছাড়াই)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            giftToEdit = null
                            showGiftEditor = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatGolden, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_magic_gift_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("নতুন Gift তৈরি")
                    }

                    OutlinedButton(
                        onClick = {
                            challengeToEdit = null
                            showChallengeEditor = true
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatGolden),
                        border = BorderStroke(1.dp, AdminCatGolden),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_magic_challenge_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("নতুন Challenge")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips: Gifts | Challenges | Archive
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = sectionIndex == 0,
                onClick = { sectionIndex = 0 },
                label = { Text("🎁 উপহার (${activeGifts.size})") },
                modifier = Modifier.testTag("admin_magic_filter_gifts")
            )
            FilterChip(
                selected = sectionIndex == 1,
                onClick = { sectionIndex = 1 },
                label = { Text("🏆 চ্যালেঞ্জ (${activeChallenges.size})") },
                modifier = Modifier.testTag("admin_magic_filter_challenges")
            )
            FilterChip(
                selected = sectionIndex == 2,
                onClick = { sectionIndex = 2 },
                label = { Text("🗄️ আর্কাইভ (${archivedGifts.size + archivedChallenges.size})") },
                modifier = Modifier.testTag("admin_magic_filter_archive")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (sectionIndex) {
            0 -> {
                if (activeGifts.isEmpty()) {
                    EmptyAdminSectionBox("কোনো সক্রিয় বা ড্রাফট Gift নেই। ‘নতুন Gift তৈরি’ বাটনে ক্লিক করুন।")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeGifts, key = { it.id }) { gift ->
                            AdminGiftCard(
                                gift = gift,
                                onPreview = { giftToPreview = gift },
                                onEdit = {
                                    giftToEdit = gift
                                    showGiftEditor = true
                                },
                                onTogglePublish = { publishNow ->
                                    val newStatus = if (publishNow) MagicBoxGift.STATUS_PUBLISHED else MagicBoxGift.STATUS_UNPUBLISHED
                                    viewModel.updateMagicBoxGiftStatus(gift.id, newStatus, isArchived = false) { ok, err ->
                                        Toast.makeText(
                                            context,
                                            if (ok) (if (publishNow) "Gift প্রকাশিত হয়েছে!" else "Gift অপ্রকাশিত করা হয়েছে") else "ব্যর্থ: $err",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onArchive = {
                                    viewModel.updateMagicBoxGiftStatus(gift.id, MagicBoxGift.STATUS_ARCHIVED, isArchived = true) { ok, err ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Gift আর্কাইভে পাঠানো হয়েছে" else "ব্যর্থ: $err",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onDelete = { giftToDelete = gift }
                            )
                        }
                    }
                }
            }
            1 -> {
                if (activeChallenges.isEmpty()) {
                    EmptyAdminSectionBox("কোনো সক্রিয় সাহিত্য চ্যালেঞ্জ নেই। ‘নতুন Challenge’ বাটনে ক্লিক করুন।")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeChallenges, key = { it.id }) { ch ->
                            AdminChallengeCard(
                                challenge = ch,
                                onEdit = {
                                    challengeToEdit = ch
                                    showChallengeEditor = true
                                },
                                onTogglePublish = { pub ->
                                    val newStatus = if (pub) MagicBoxGift.STATUS_PUBLISHED else MagicBoxGift.STATUS_UNPUBLISHED
                                    viewModel.saveMagicBoxChallenge(ch.copy(status = newStatus, isArchived = false)) { ok, err ->
                                        Toast.makeText(
                                            context,
                                            if (ok) (if (pub) "Challenge প্রকাশিত হয়েছে!" else "Challenge অপ্রকাশিত করা হয়েছে") else "ব্যর্থ: $err",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onArchive = {
                                    viewModel.saveMagicBoxChallenge(ch.copy(status = MagicBoxGift.STATUS_ARCHIVED, isArchived = true)) { ok, err ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Challenge আর্কাইভ করা হয়েছে" else "ব্যর্থ: $err",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onDelete = { challengeToDelete = ch }
                            )
                        }
                    }
                }
            }
            2 -> {
                if (archivedGifts.isEmpty() && archivedChallenges.isEmpty()) {
                    EmptyAdminSectionBox("আর্কাইভে কোনো পুরোনো Gift বা Challenge নেই।")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(archivedGifts, key = { "arch_gift_${it.id}" }) { gift ->
                            AdminGiftCard(
                                gift = gift,
                                onPreview = { giftToPreview = gift },
                                onEdit = {
                                    giftToEdit = gift
                                    showGiftEditor = true
                                },
                                onTogglePublish = {
                                    viewModel.updateMagicBoxGiftStatus(gift.id, MagicBoxGift.STATUS_DRAFT, isArchived = false) { ok, _ ->
                                        if (ok) Toast.makeText(context, "আর্কাইভ থেকে ড্রাফটে ফিরিয়ে আনা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onArchive = {
                                    viewModel.updateMagicBoxGiftStatus(gift.id, MagicBoxGift.STATUS_DRAFT, isArchived = false) { ok, _ ->
                                        if (ok) Toast.makeText(context, "আর্কাইভ থেকে পুনরুদ্ধার করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDelete = { giftToDelete = gift }
                            )
                        }
                        items(archivedChallenges, key = { "arch_ch_${it.id}" }) { ch ->
                            AdminChallengeCard(
                                challenge = ch,
                                onEdit = {
                                    challengeToEdit = ch
                                    showChallengeEditor = true
                                },
                                onTogglePublish = {
                                    viewModel.saveMagicBoxChallenge(ch.copy(status = MagicBoxGift.STATUS_DRAFT, isArchived = false)) { ok, _ ->
                                        if (ok) Toast.makeText(context, "চ্যালেঞ্জ পুনরুদ্ধার করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onArchive = {
                                    viewModel.saveMagicBoxChallenge(ch.copy(status = MagicBoxGift.STATUS_DRAFT, isArchived = false)) { ok, _ ->
                                        if (ok) Toast.makeText(context, "চ্যালেঞ্জ পুনরুদ্ধার করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDelete = { challengeToDelete = ch }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Gift Dialog
    if (showGiftEditor) {
        AddEditMagicGiftDialog(
            initialGift = giftToEdit,
            onDismiss = { showGiftEditor = false },
            onPreviewDraft = { draftGift ->
                giftToPreview = draftGift
            },
            onSave = { updatedGift ->
                viewModel.saveMagicBoxGift(updatedGift) { ok, err ->
                    if (ok) {
                        Toast.makeText(
                            context,
                            if (updatedGift.status == MagicBoxGift.STATUS_DRAFT) "ড্রাফট হিসেবে সংরক্ষিত হয়েছে!" else "জাদুর বাক্সের উপহার সংরক্ষিত হয়েছে!",
                            Toast.LENGTH_SHORT
                        ).show()
                        showGiftEditor = false
                    } else {
                        Toast.makeText(context, "সংরক্ষণ ব্যর্থ: $err", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // Preview Gift Dialog
    if (giftToPreview != null) {
        val g = giftToPreview!!
        AlertDialog(
            onDismissRequest = { giftToPreview = null },
            containerColor = AdminWhiteBg,
            title = { Text("👁️ প্রিভিউ: ${g.title.ifBlank { "শিরোনামহীন উপহার" }}", color = AdminPrimaryText) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "স্ট্যাটাস: ${g.status.uppercase()} | প্রকাশের তারিখ: ${g.publishDate.ifBlank { "তাৎক্ষণিক" }} | মেয়াদ: ${g.expiryDate.ifBlank { "অসীম" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminCatGolden
                    )
                    if (g.subtitle.isNotBlank()) {
                        Text(g.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(color = AdminBorderLight)
                    Text("📜 কবিতা: ${g.poemTitle} (${g.poemAuthor})", fontWeight = FontWeight.Bold)
                    Text(g.poemContent, fontSize = 13.sp)
                    HorizontalDivider(color = AdminBorderLight)
                    Text("📖 অণুগল্প: ${g.shortStoryTitle} (${g.shortStoryAuthor})", fontWeight = FontWeight.Bold)
                    Text(g.shortStoryContent, fontSize = 13.sp)
                    HorizontalDivider(color = AdminBorderLight)
                    Text("✨ বাণী: “${g.inspirationalQuote}” — ${g.quoteAuthor}", fontStyle = FontStyle.Italic, fontSize = 13.sp)
                    HorizontalDivider(color = AdminBorderLight)
                    Text("🧩 ধাঁধা: ${g.riddleQuestion}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("উত্তর: ${g.riddleAnswer} (সূত্র: ${g.riddleHint})", fontSize = 12.sp)
                    HorizontalDivider(color = AdminBorderLight)
                    Text("✍️ লেখার প্রম্পট (${g.writingPromptCategory}): ${g.writingPromptTitle}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(g.writingPromptDescription, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { giftToPreview = null }) {
                    Text("বন্ধ করুন", color = AdminCatRed)
                }
            }
        )
    }

    // Add / Edit Challenge Dialog
    if (showChallengeEditor) {
        AddEditMagicChallengeDialog(
            initialChallenge = challengeToEdit,
            onDismiss = { showChallengeEditor = false },
            onSave = { updated ->
                viewModel.saveMagicBoxChallenge(updated) { ok, err ->
                    if (ok) {
                        Toast.makeText(context, "সাহিত্য চ্যালেঞ্জ সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show()
                        showChallengeEditor = false
                    } else {
                        Toast.makeText(context, "ব্যর্থ: $err", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // Delete Gift Confirmation
    if (giftToDelete != null) {
        val target = giftToDelete!!
        AlertDialog(
            onDismissRequest = { giftToDelete = null },
            containerColor = AdminWhiteBg,
            title = { Text("Gift মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
            text = { Text("আপনি কি ‘${target.title}’ চিরস্থায়ীভাবে মুছে ফেলতে চান? (পরামর্শ: না মুছে আর্কাইভ করেও রাখতে পারেন)", color = AdminSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        giftToDelete = null
                        viewModel.deleteMagicBoxGift(target.id) { ok, err ->
                            Toast.makeText(
                                context,
                                if (ok) "Gift মুছে ফেলা হয়েছে" else "ব্যর্থ: $err",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { giftToDelete = null }) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }

    // Delete Challenge Confirmation
    if (challengeToDelete != null) {
        val target = challengeToDelete!!
        AlertDialog(
            onDismissRequest = { challengeToDelete = null },
            containerColor = AdminWhiteBg,
            title = { Text("Challenge মুছে ফেলার নিশ্চিতকরণ", color = AdminPrimaryText) },
            text = { Text("আপনি কি ‘${target.title}’ চ্যালেঞ্জটি মুছে ফেলতে চান?", color = AdminSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        challengeToDelete = null
                        viewModel.deleteMagicBoxChallenge(target.id) { ok, err ->
                            Toast.makeText(
                                context,
                                if (ok) "Challenge মুছে ফেলা হয়েছে" else "ব্যর্থ: $err",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { challengeToDelete = null }) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }
    }
}

@Composable
private fun EmptyAdminSectionBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = AdminSecondaryText
        )
    }
}

@Composable
private fun AdminGiftCard(
    gift: MagicBoxGift,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val isPublished = gift.status == MagicBoxGift.STATUS_PUBLISHED && !gift.isArchived
    val statusBadgeText = when {
        gift.isArchived || gift.status == MagicBoxGift.STATUS_ARCHIVED -> "🗄️ ARCHIVED"
        gift.status == MagicBoxGift.STATUS_PUBLISHED -> "✅ PUBLISHED"
        gift.status == MagicBoxGift.STATUS_DRAFT -> "📝 DRAFT"
        else -> "⏸️ UNPUBLISHED"
    }
    val statusColor = when {
        gift.isArchived || gift.status == MagicBoxGift.STATUS_ARCHIVED -> AdminSecondaryText
        gift.status == MagicBoxGift.STATUS_PUBLISHED -> AdminCatGreen
        gift.status == MagicBoxGift.STATUS_DRAFT -> AdminCatGolden
        else -> AdminCatRed
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_magic_gift_card_${gift.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = adminWhiteCardColors(),
        elevation = adminWhiteCardElevation(),
        border = BorderStroke(1.dp, AdminBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = statusBadgeText,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Publish: ${gift.publishDate.ifBlank { "যেকোনো দিন" }} • Expiry: ${gift.expiryDate.ifBlank { "নেই" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminSecondaryText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = gift.title.ifBlank { "শিরোনামহীন উপহার" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminPrimaryText
            )
            if (gift.subtitle.isNotBlank()) {
                Text(
                    text = gift.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminSecondaryText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "কবিতা: ${gift.poemTitle.ifBlank { "—" }} | গল্প: ${gift.shortStoryTitle.ifBlank { "—" }} | প্রম্পট: ${gift.writingPromptTitle.ifBlank { "—" }}",
                style = MaterialTheme.typography.labelSmall,
                color = AdminCatGolden
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onPreview, modifier = Modifier.testTag("admin_preview_gift_${gift.id}")) {
                        Icon(Icons.Default.Visibility, contentDescription = "প্রিভিউ", tint = AdminCatPurple)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_gift_${gift.id}")) {
                        Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = AdminCatBlue)
                    }
                    IconButton(onClick = onArchive, modifier = Modifier.testTag("admin_archive_gift_${gift.id}")) {
                        Icon(
                            imageVector = if (gift.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                            contentDescription = "আর্কাইভ",
                            tint = AdminSecondaryText
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_gift_${gift.id}")) {
                        Icon(Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = AdminCatRed)
                    }
                }

                Button(
                    onClick = { onTogglePublish(!isPublished) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPublished) AdminCatRed else AdminCatGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("admin_toggle_publish_gift_${gift.id}")
                ) {
                    Icon(
                        imageVector = if (isPublished) Icons.Default.VisibilityOff else Icons.Default.Publish,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPublished) "Unpublish" else "Publish")
                }
            }
        }
    }
}

@Composable
private fun AdminChallengeCard(
    challenge: MagicBoxChallenge,
    onEdit: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val isPublished = challenge.status == MagicBoxGift.STATUS_PUBLISHED && !challenge.isArchived
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_magic_challenge_card_${challenge.id}"),
        colors = adminWhiteCardColors(),
        border = adminWhiteCardBorder(),
        elevation = adminWhiteCardElevation(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${challenge.badgeLabel} (${challenge.category})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatGolden
                )
                Text(
                    text = "Publish: ${challenge.publishDate.ifBlank { "সবসময়" }} • Exp: ${challenge.expiryDate.ifBlank { "নেই" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminSecondaryText
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = challenge.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminPrimaryText
            )
            Text(
                text = challenge.description,
                style = MaterialTheme.typography.bodySmall,
                color = AdminSecondaryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = AdminCatBlue) }
                    IconButton(onClick = onArchive) {
                        Icon(
                            if (challenge.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                            contentDescription = "আর্কাইভ",
                            tint = AdminSecondaryText
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = AdminCatRed)
                    }
                }
                OutlinedButton(
                    onClick = { onTogglePublish(!isPublished) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isPublished) AdminCatRed else AdminCatGreen),
                    border = BorderStroke(1.dp, if (isPublished) AdminCatRed else AdminCatGreen)
                ) {
                    Text(if (isPublished) "Unpublish" else "Publish")
                }
            }
        }
    }
}

private fun getOffsetDateKolkata(daysOffset: Int): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
    cal.add(Calendar.DAY_OF_YEAR, daysOffset)
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
    return sdf.format(cal.time)
}

@Composable
private fun AddEditMagicGiftDialog(
    initialGift: MagicBoxGift?,
    onDismiss: () -> Unit,
    onPreviewDraft: (MagicBoxGift) -> Unit,
    onSave: (MagicBoxGift) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(initialGift?.title ?: "") }
    var subtitle by remember { mutableStateOf(initialGift?.subtitle ?: "") }
    var poemTitle by remember { mutableStateOf(initialGift?.poemTitle ?: "") }
    var poemAuthor by remember { mutableStateOf(initialGift?.poemAuthor ?: "") }
    var poemContent by remember { mutableStateOf(initialGift?.poemContent ?: "") }
    var shortStoryTitle by remember { mutableStateOf(initialGift?.shortStoryTitle ?: "") }
    var shortStoryAuthor by remember { mutableStateOf(initialGift?.shortStoryAuthor ?: "") }
    var shortStoryContent by remember { mutableStateOf(initialGift?.shortStoryContent ?: "") }
    var inspirationalQuote by remember { mutableStateOf(initialGift?.inspirationalQuote ?: "") }
    var quoteAuthor by remember { mutableStateOf(initialGift?.quoteAuthor ?: "") }
    var riddleQuestion by remember { mutableStateOf(initialGift?.riddleQuestion ?: "") }
    var riddleHint by remember { mutableStateOf(initialGift?.riddleHint ?: "") }
    var riddleAnswer by remember { mutableStateOf(initialGift?.riddleAnswer ?: "") }
    var writingPromptTitle by remember { mutableStateOf(initialGift?.writingPromptTitle ?: "") }
    var writingPromptCategory by remember { mutableStateOf(initialGift?.writingPromptCategory ?: "কবিতা") }
    var writingPromptDescription by remember { mutableStateOf(initialGift?.writingPromptDescription ?: "") }
    var publishDate by remember { mutableStateOf(initialGift?.publishDate ?: "") }
    var expiryDate by remember { mutableStateOf(initialGift?.expiryDate ?: "") }
    var priorityOrderStr by remember { mutableStateOf((initialGift?.priorityOrder ?: 1).toString()) }

    fun buildGift(targetStatus: String): MagicBoxGift {
        return MagicBoxGift(
            id = initialGift?.id ?: "",
            title = title.trim(),
            subtitle = subtitle.trim(),
            poemTitle = poemTitle.trim(),
            poemAuthor = poemAuthor.trim(),
            poemContent = poemContent.trim(),
            shortStoryTitle = shortStoryTitle.trim(),
            shortStoryAuthor = shortStoryAuthor.trim(),
            shortStoryContent = shortStoryContent.trim(),
            inspirationalQuote = inspirationalQuote.trim(),
            quoteAuthor = quoteAuthor.trim(),
            riddleQuestion = riddleQuestion.trim(),
            riddleHint = riddleHint.trim(),
            riddleAnswer = riddleAnswer.trim(),
            writingPromptTitle = writingPromptTitle.trim(),
            writingPromptCategory = writingPromptCategory.trim().ifBlank { "কবিতা" },
            writingPromptDescription = writingPromptDescription.trim(),
            status = targetStatus,
            isArchived = false,
            publishDate = publishDate.trim(),
            expiryDate = expiryDate.trim(),
            priorityOrder = priorityOrderStr.toIntOrNull() ?: 1,
            createdAt = initialGift?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = {
            Text(if (initialGift == null) "🎁 নতুন জাদুর বাক্স Gift তৈরি" else "✏️ জাদুর বাক্স Gift সম্পাদনা", color = AdminPrimaryText)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("উপহারের মূল শিরোনাম *") },
                    modifier = Modifier.fillMaxWidth().testTag("gift_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("উপশিরোনাম / সংক্ষিপ্ত বিবরণ") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Publish Date & Expiry Date (Asia/Kolkata)
                Text("📅 প্রকাশ ও মেয়াদের তারিখ (Asia/Kolkata — YYYY-MM-DD)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = publishDate,
                        onValueChange = { publishDate = it },
                        label = { Text("Publish Date") },
                        placeholder = { Text("2026-10-23") },
                        modifier = Modifier.weight(1f).testTag("gift_publish_date_input")
                    )
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text("Expiry Date") },
                        placeholder = { Text("2026-10-30") },
                        modifier = Modifier.weight(1f).testTag("gift_expiry_date_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { publishDate = getOffsetDateKolkata(0) }) { Text("আজ", fontSize = 12.sp) }
                    TextButton(onClick = { publishDate = getOffsetDateKolkata(1) }) { Text("আগামীকাল", fontSize = 12.sp) }
                    TextButton(onClick = { expiryDate = getOffsetDateKolkata(7) }) { Text("মেয়াদ +৭ দিন", fontSize = 12.sp) }
                    TextButton(onClick = { publishDate = ""; expiryDate = "" }) { Text("তারিখ মুছুন", fontSize = 12.sp) }
                }

                HorizontalDivider()
                Text("📜 ১. দৈনিক কবিতা (Daily Poem)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = poemTitle,
                    onValueChange = { poemTitle = it },
                    label = { Text("কবিতার শিরোনাম") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = poemAuthor,
                    onValueChange = { poemAuthor = it },
                    label = { Text("কবির নাম") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = poemContent,
                    onValueChange = { poemContent = it },
                    label = { Text("কবিতার পঙক্তি") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("gift_poem_content_input")
                )

                HorizontalDivider()
                Text("📖 ২. অণুগল্প (Short Story)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = shortStoryTitle,
                    onValueChange = { shortStoryTitle = it },
                    label = { Text("অণুগল্পের শিরোনাম") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shortStoryAuthor,
                    onValueChange = { shortStoryAuthor = it },
                    label = { Text("লেখকের নাম") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shortStoryContent,
                    onValueChange = { shortStoryContent = it },
                    label = { Text("অণুগল্পের মূল অংশ") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("✨ ৩. অনুপ্রেরণামূলক বাণী (Inspirational Quote)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = inspirationalQuote,
                    onValueChange = { inspirationalQuote = it },
                    label = { Text("বাণী") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quoteAuthor,
                    onValueChange = { quoteAuthor = it },
                    label = { Text("বাণী রচয়িতা") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("🧩 ৪. সাহিত্য ধাঁধা (Literary Riddle)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = riddleQuestion,
                    onValueChange = { riddleQuestion = it },
                    label = { Text("ধাঁধার প্রশ্ন") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = riddleHint,
                    onValueChange = { riddleHint = it },
                    label = { Text("ধাঁধার সূত্র (Hint)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = riddleAnswer,
                    onValueChange = { riddleAnswer = it },
                    label = { Text("ধাঁধার সঠিক উত্তর") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("✍️ ৫. লেখার প্রম্পট (Writing Prompt)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = writingPromptTitle,
                    onValueChange = { writingPromptTitle = it },
                    label = { Text("প্রম্পটের শিরোনাম") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = writingPromptCategory,
                    onValueChange = { writingPromptCategory = it },
                    label = { Text("বিভাগ (যেমন: কবিতা / ছোটগল্প)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = writingPromptDescription,
                    onValueChange = { writingPromptDescription = it },
                    label = { Text("প্রম্পটের নির্দেশিকা") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priorityOrderStr,
                    onValueChange = { priorityOrderStr = it },
                    label = { Text("অগ্রাধিকার ক্রম (Priority Order — 1, 2...)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "অনুগ্রহ করে শিরোনাম লিখুন", Toast.LENGTH_SHORT).show()
                        } else {
                            onPreviewDraft(buildGift(MagicBoxGift.STATUS_DRAFT))
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatPurple),
                    border = BorderStroke(1.dp, AdminCatPurple),
                    modifier = Modifier.testTag("gift_preview_btn")
                ) {
                    Text("Preview")
                }
                OutlinedButton(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "অনুগ্রহ করে শিরোনাম লিখুন", Toast.LENGTH_SHORT).show()
                        } else {
                            onSave(buildGift(MagicBoxGift.STATUS_DRAFT))
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                    border = BorderStroke(1.dp, AdminCatBlue),
                    modifier = Modifier.testTag("gift_save_draft_btn")
                ) {
                    Text("Draft")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "অনুগ্রহ করে শিরোনাম লিখুন", Toast.LENGTH_SHORT).show()
                        } else {
                            onSave(buildGift(MagicBoxGift.STATUS_PUBLISHED))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("gift_publish_btn")
                ) {
                    Text("Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}

@Composable
private fun AddEditMagicChallengeDialog(
    initialChallenge: MagicBoxChallenge?,
    onDismiss: () -> Unit,
    onSave: (MagicBoxChallenge) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialChallenge?.title ?: "") }
    var description by remember { mutableStateOf(initialChallenge?.description ?: "") }
    var category by remember { mutableStateOf(initialChallenge?.category ?: "কবিতা") }
    var promptStarter by remember { mutableStateOf(initialChallenge?.promptStarter ?: "") }
    var badgeLabel by remember { mutableStateOf(initialChallenge?.badgeLabel ?: "🌟 সৃজনশীল সাহিত্য চ্যালেঞ্জ") }
    var publishDate by remember { mutableStateOf(initialChallenge?.publishDate ?: "") }
    var expiryDate by remember { mutableStateOf(initialChallenge?.expiryDate ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminWhiteBg,
        title = { Text(if (initialChallenge == null) "🏆 নতুন Challenge তৈরি" else "✏️ Challenge সম্পাদনা", color = AdminPrimaryText) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("চ্যালেঞ্জের শিরোনাম *") },
                    modifier = Modifier.fillMaxWidth().testTag("challenge_title_input")
                )
                OutlinedTextField(
                    value = badgeLabel,
                    onValueChange = { badgeLabel = it },
                    label = { Text("ব্যাজ লেবেল") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("বিভাগ (কবিতা / ছোটগল্প / ছড়া)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("চ্যালেঞ্জের বিবরণ *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("challenge_desc_input")
                )
                OutlinedTextField(
                    value = promptStarter,
                    onValueChange = { promptStarter = it },
                    label = { Text("লেখা শুরুর সূত্র (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = publishDate,
                        onValueChange = { publishDate = it },
                        label = { Text("Publish Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text("Expiry Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "শিরোনাম আবশ্যক", Toast.LENGTH_SHORT).show()
                        } else {
                            onSave(
                                MagicBoxChallenge(
                                    id = initialChallenge?.id ?: "",
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category.trim().ifBlank { "কবিতা" },
                                    promptStarter = promptStarter.trim(),
                                    badgeLabel = badgeLabel.trim().ifBlank { "🌟 সৃজনশীল সাহিত্য চ্যালেঞ্জ" },
                                    status = MagicBoxGift.STATUS_DRAFT,
                                    isArchived = false,
                                    publishDate = publishDate.trim(),
                                    expiryDate = expiryDate.trim(),
                                    createdAt = initialChallenge?.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatBlue),
                    border = BorderStroke(1.dp, AdminCatBlue)
                ) {
                    Text("Draft")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "শিরোনাম আবশ্যক", Toast.LENGTH_SHORT).show()
                        } else {
                            onSave(
                                MagicBoxChallenge(
                                    id = initialChallenge?.id ?: "",
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category.trim().ifBlank { "কবিতা" },
                                    promptStarter = promptStarter.trim(),
                                    badgeLabel = badgeLabel.trim().ifBlank { "🌟 সৃজনশীল সাহিত্য চ্যালেঞ্জ" },
                                    status = MagicBoxGift.STATUS_PUBLISHED,
                                    isArchived = false,
                                    publishDate = publishDate.trim(),
                                    expiryDate = expiryDate.trim(),
                                    createdAt = initialChallenge?.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("challenge_publish_btn")
                ) {
                    Text("Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = AdminCatRed)
            }
        }
    )
}
