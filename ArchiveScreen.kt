package com.example.ui.screens.archive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HighlightItem
import com.example.data.model.HighlightPaletteColor
import com.example.service.HighlightManager
import com.example.service.StreakManager
import com.example.ui.theme.AppBengaliFontFamily
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPink
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.OfficialColorYellow
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.adaptiveMaxWidth
import com.example.ui.theme.pureWhiteOutlinedTextFieldColors
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import com.example.ui.widgets.LiveAnimatedKite
import com.example.ui.widgets.PersonalNoteEditorDialog
import com.example.ui.widgets.QuoteCardPreviewDialog

/**
 * ব্যক্তিগত সংগ্রহশালার ৪টি মূল বিভাগ (PART 6 — Personal Literary Archive Sections)
 */
enum class ArchiveSectionType(
    val id: String,
    val labelBn: String
) {
    FAVORITE_LINES("favorite_lines", "📌 প্রিয় পঙ্ক্তি"),
    SAVED_HIGHLIGHTS("saved_highlights", "🖍️ সংরক্ষিত Highlights"),
    PERSONAL_NOTES("personal_notes", "📝 ব্যক্তিগত অনুভূতি ও Notes"),
    QUOTE_CARDS("quote_cards", "💎 তৈরি করা Quote Cards")
}

/**
 * সংগ্রহশালার ৪টি ক্যাটাগরি ফিল্টার অপশন (Filter Chips)
 */
enum class ArchiveFilterType(
    val id: String,
    val labelBn: String
) {
    ALL("all", "সবগুলো"),
    POEMS("poem", "কবিতা"),
    STORIES("story", "গল্প"),
    WITH_NOTES("notes", "নোটসহ")
}

/**
 * FEATURE 03 — সংগ্রহশালা (MY PRIVATE LITERARY ARCHIVE)
 *
 * Dedicated 100% Offline & Strictly Private Literary Archive Screen:
 * - Header: “আমার সংগ্রহশালা” (ব্যক্তিগত ও গোপনীয়)
 * - 4 Sections: 📌 প্রিয় পঙ্ক্তি, 🖍️ সংরক্ষিত Highlights, 📝 ব্যক্তিগত অনুভূতি ও Notes, 💎 তৈরি করা Quote Cards
 * - Category Filter Chips: সবগুলো, কবিতা, গল্প, নোটসহ
 * - Highlight Color Filter Chips: সব রঙ, হলুদ (#FFF59D), সবুজ (#A5D6A7), গোলাপি (#F48FB1)
 * - Search Bar: কবিতা, গল্প, মূল লেখক, হাইলাইট বা ব্যক্তিগত নোট অনুসন্ধান
 * - Direct Navigation back to the Original Literature (`মূল লেখাটি পড়ুন →`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    onBack: () -> Unit,
    onNavigateToReader: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val highlightManager = remember(context) { HighlightManager.getInstance(context) }
    val allHighlights by highlightManager.highlightsFlow.collectAsState()

    var selectedSection by remember { mutableStateOf(ArchiveSectionType.SAVED_HIGHLIGHTS) }
    var selectedFilter by remember { mutableStateOf(ArchiveFilterType.ALL) }
    var selectedColorHex by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var itemToDelete by remember { mutableStateOf<HighlightItem?>(null) }
    var itemToEditNote by remember { mutableStateOf<HighlightItem?>(null) }
    var itemToShareQuote by remember { mutableStateOf<HighlightItem?>(null) }

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        highlightManager.getAllHighlights()
    }

    val filteredHighlights = remember(allHighlights, selectedSection, selectedFilter, selectedColorHex, searchQuery) {
        val bySection = when (selectedSection) {
            ArchiveSectionType.FAVORITE_LINES -> allHighlights
            ArchiveSectionType.SAVED_HIGHLIGHTS -> allHighlights
            ArchiveSectionType.PERSONAL_NOTES -> allHighlights.filter { it.personalNote.isNotBlank() }
            ArchiveSectionType.QUOTE_CARDS -> {
                val explicitQuotes = allHighlights.filter { it.hasQuoteCard }
                if (explicitQuotes.isNotEmpty()) explicitQuotes else allHighlights
            }
        }
        val byCategory = when (selectedFilter) {
            ArchiveFilterType.ALL -> bySection
            ArchiveFilterType.POEMS -> bySection.filter {
                HighlightItem.normalizeArchiveCategory(it.category) == HighlightItem.CATEGORY_POEM
            }
            ArchiveFilterType.STORIES -> bySection.filter {
                HighlightItem.normalizeArchiveCategory(it.category) == HighlightItem.CATEGORY_STORY
            }
            ArchiveFilterType.WITH_NOTES -> bySection.filter {
                it.personalNote.isNotBlank()
            }
        }
        val byColor = if (selectedColorHex.isNullOrBlank()) {
            byCategory
        } else {
            byCategory.filter {
                HighlightPaletteColor.fromHex(it.colorHex).hex.equals(selectedColorHex, ignoreCase = true)
            }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            byColor
        } else {
            byColor.filter { item ->
                item.highlightedText.contains(q, ignoreCase = true) ||
                    item.personalNote.contains(q, ignoreCase = true) ||
                    item.storyTitle.contains(q, ignoreCase = true) ||
                    item.originalAuthorName.contains(q, ignoreCase = true) ||
                    item.authorName.contains(q, ignoreCase = true)
            }
        }
    }

    // Delete Confirmation Dialog
    if (itemToDelete != null) {
        val target = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = OfficialColorPureWhite,
            titleContentColor = OfficialColorBlack,
            textContentColor = OfficialColorBlack,
            title = {
                Text(
                    text = "হাইলাইট মুছে ফেলার নিশ্চিতকরণ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppBengaliFontFamily
                    ),
                    color = OfficialColorRed
                )
            },
            text = {
                Text(
                    text = "আপনি কি নিশ্চিত যে আপনি “${target.storyTitle}”-এর এই সংরক্ষিত সাহিত্যাংশ ও নোটটি আপনার ব্যক্তিগত সংগ্রহশালা থেকে মুছে ফেলতে চান?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OfficialColorBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        highlightManager.deleteHighlight(target.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OfficialColorRed,
                        contentColor = OfficialColorPureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("archive_confirm_delete_btn")
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { itemToDelete = null },
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("বাতিল", color = PremiumSecondaryText)
                }
            }
        )
    }

    // Edit Personal Note Dialog
    if (itemToEditNote != null) {
        val target = itemToEditNote!!
        PersonalNoteEditorDialog(
            quotedText = target.highlightedText,
            initialNote = target.personalNote,
            initialColorHex = target.colorHex,
            onSave = { updatedNote, updatedColorHex ->
                highlightManager.editHighlight(
                    highlightId = target.id,
                    newColorHex = updatedColorHex,
                    newPersonalNote = updatedNote
                )
                itemToEditNote = null
            },
            onDismiss = { itemToEditNote = null }
        )
    }

    // Quote Card Preview & Share Dialog
    if (itemToShareQuote != null) {
        val target = itemToShareQuote!!
        QuoteCardPreviewDialog(
            quoteText = target.highlightedText,
            storyTitle = target.storyTitle,
            authorName = target.originalAuthorName.ifBlank { target.authorName },
            category = target.category,
            highlightColorHex = target.colorHex,
            dateBengali = target.dateBengali,
            storyId = target.storyId,
            originalAuthorId = target.originalAuthorId,
            originalContentReference = target.originalContentReference,
            onDismiss = { itemToShareQuote = null }
        )
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveAnimatedKite(size = 24.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "আমার সংগ্রহশালা",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = AppBengaliFontFamily,
                                    fontSize = 18.sp
                                ),
                                color = OfficialColorBlack
                            )
                            Text(
                                text = "প্রিয় সাহিত্যাংশ, মনের কথা ও ব্যক্তিগত স্মৃতির নিজস্ব ঠিকানা।",
                                style = MaterialTheme.typography.labelSmall,
                                color = PremiumSecondaryText,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("archive_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = OfficialColorBlack
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OfficialColorPureWhite
                )
            )
        }
    ) { paddingValues ->
        val adaptiveSpec = rememberAdaptiveLayoutSpec()
        val containerMaxWidth = when {
            adaptiveSpec.isCompact -> Dp.Unspecified
            adaptiveSpec.isMedium -> 740.dp
            else -> adaptiveSpec.homeMaxWidth
        }
        val headerMaxWidth = when {
            adaptiveSpec.isCompact -> Dp.Unspecified
            adaptiveSpec.isMedium -> 740.dp
            else -> 840.dp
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
                    .adaptiveMaxWidth(containerMaxWidth)
                    .fillMaxHeight()
                    .testTag("archive_adaptive_container"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .adaptiveMaxWidth(headerMaxWidth)
                        .testTag("archive_header_adaptive_container")
                ) {
                    // Header Banner Card with Privacy Badge & Count Summary
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                        border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "আমার সংগ্রহশালা",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = OfficialColorPurple
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = OfficialColorGreen.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, OfficialColorGreen.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = OfficialColorGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "শুধুমাত্র আপনার জন্য ব্যক্তিগত",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OfficialColorGreen
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "অন্য যেকোনো লেখকের কিংবা নিজের প্রকাশিত কবিতা ও গল্পের প্রিয় লাইন ও ব্যক্তিগত নোট এখানে সুরক্ষিত থাকে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = OfficialColorBlack
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val totalBn = StreakManager.toBengaliDigits(allHighlights.size)
                            val notesBn = StreakManager.toBengaliDigits(allHighlights.count { it.personalNote.isNotBlank() })
                            val authorsBn = StreakManager.toBengaliDigits(
                                allHighlights.map { it.originalAuthorName.ifBlank { it.authorName } }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .size
                            )
                            Text(
                                text = "মোট সংরক্ষিত উদ্ধৃতি: $totalBn টি • ব্যক্তিগত নোটসহ: $notesBn টি • লেখক: $authorsBn জন",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = OfficialColorGreen
                            )
                        }
                    }

                    // Search Bar inside Archive
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "কবিতা, গল্প, মূল লেখক, হাইলাইট বা নোট খুঁজুন...",
                                style = MaterialTheme.typography.bodySmall,
                                color = PremiumSecondaryText
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "খুঁজুন",
                                tint = OfficialColorPurple
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "মুছুন",
                                        tint = PremiumSecondaryText
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = pureWhiteOutlinedTextFieldColors(focusedAccentColor = OfficialColorPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("archive_search_input")
                    )

                    // 4 Archive Section Tabs: 📌 প্রিয় পঙ্ক্তি | 🖍️ সংরক্ষিত Highlights | 📝 ব্যক্তিগত অনুভূতি ও Notes | 💎 তৈরি করা Quote Cards
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArchiveSectionType.entries.forEach { section ->
                            val isSelected = selectedSection == section
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) OfficialColorPurple else OfficialColorPureWhite,
                                border = BorderStroke(1.dp, if (isSelected) OfficialColorPurple else PremiumCardBorder),
                                modifier = Modifier
                                    .clickable { selectedSection = section }
                                    .testTag("archive_section_tab_${section.id}")
                            ) {
                                Text(
                                    text = section.labelBn,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = if (isSelected) OfficialColorPureWhite else OfficialColorPurple
                                )
                            }
                        }
                    }

                    // Category & Color Filter Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArchiveFilterType.entries.forEach { filterOption ->
                            val isSelected = selectedFilter == filterOption
                            val chipAccent = when (filterOption) {
                                ArchiveFilterType.ALL -> OfficialColorBlack
                                ArchiveFilterType.POEMS -> OfficialColorPink
                                ArchiveFilterType.STORIES -> OfficialColorSkyBlue
                                ArchiveFilterType.WITH_NOTES -> OfficialColorPurple
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) chipAccent else OfficialColorPureWhite,
                                border = BorderStroke(1.dp, if (isSelected) chipAccent else PremiumCardBorder),
                                modifier = Modifier
                                    .clickable { selectedFilter = filterOption }
                                    .testTag("archive_filter_chip_${filterOption.id}")
                            ) {
                                Text(
                                    text = filterOption.labelBn,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = if (isSelected) OfficialColorPureWhite else chipAccent
                                )
                            }
                        }

                        // Color Filter Chips (#FFF59D, #A5D6A7, #F48FB1)
                        HighlightPaletteColor.entries.forEach { colorOption ->
                            val isColorSelected = selectedColorHex.equals(colorOption.hex, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(colorOption.argbInt).copy(alpha = if (isColorSelected) 1f else 0.45f),
                                border = BorderStroke(
                                    width = if (isColorSelected) 2.dp else 1.dp,
                                    color = if (isColorSelected) OfficialColorBlack else PremiumCardBorder
                                ),
                                modifier = Modifier
                                    .clickable {
                                        selectedColorHex = if (isColorSelected) null else colorOption.hex
                                    }
                                    .testTag("archive_color_filter_${colorOption.name.lowercase()}")
                            ) {
                                Text(
                                    text = colorOption.labelBn.replace(" হাইলাইট", ""),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorBlack
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp),
                    color = PremiumCardBorder
                )

                // Archive Items List or Empty State
                if (filteredHighlights.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                            .testTag("archive_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                tint = OfficialColorPurple,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "আপনার সংগ্রহশালায় এখনো কোনো সাহিত্যাংশ নেই",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = AppBengaliFontFamily
                                ),
                                color = OfficialColorBlack,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "নিজের বা অন্য যেকোনো লেখকের প্রকাশিত কবিতা ও গল্প পড়ার সময় প্রিয় লাইন সিলেক্ট করে হলুদ, সবুজ বা গোলাপি হাইলাইট করুন এবং মনের কথা নোট করে রাখুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = PremiumSecondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("archive_items_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (adaptiveSpec.isExpanded) {
                            items(
                                items = filteredHighlights.chunked(2),
                                key = { row -> "arch_row_" + row.joinToString("_") { it.id } }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("archive_two_col_row"),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            ArchiveHighlightCard(
                                                item = item,
                                                onOpenStory = {
                                                    val navTarget = item.originalContentReference.ifBlank { item.storyId }
                                                    if (navTarget.isNotBlank()) {
                                                        onNavigateToReader(navTarget)
                                                    }
                                                },
                                                onEditNote = { itemToEditNote = item },
                                                onShareQuote = { itemToShareQuote = item },
                                                onDelete = { itemToDelete = item }
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(filteredHighlights, key = { it.id }) { item ->
                                ArchiveHighlightCard(
                                    item = item,
                                    onOpenStory = {
                                        val navTarget = item.originalContentReference.ifBlank { item.storyId }
                                        if (navTarget.isNotBlank()) {
                                            onNavigateToReader(navTarget)
                                        }
                                    },
                                    onEditNote = { itemToEditNote = item },
                                    onShareQuote = { itemToShareQuote = item },
                                    onDelete = { itemToDelete = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveHighlightCard(
    item: HighlightItem,
    onOpenStory: () -> Unit,
    onEditNote: () -> Unit,
    onShareQuote: () -> Unit,
    onDelete: () -> Unit
) {
    val paletteColor = HighlightPaletteColor.fromHex(item.colorHex)
    val swatchColor = Color(paletteColor.argbInt)
    val categoryAccent = if (item.category == HighlightItem.CATEGORY_POEM) {
        OfficialColorPink
    } else {
        OfficialColorSkyBlue
    }
    val displayAuthor = item.originalAuthorName.ifBlank { item.authorName }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archive_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.dp, PremiumCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // ১. ক্যাটাগরি ব্যাজ, হাইলাইট কালার ইন্ডিকেটর ও বাংলা তারিখ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, OfficialColorBlack.copy(alpha = 0.35f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = categoryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, categoryAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.category,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppBengaliFontFamily
                            ),
                            color = categoryAccent
                        )
                    }
                    if (item.hasQuoteCard) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = OfficialColorYellow.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, OfficialColorYellow.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "💎 কোট কার্ড",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorGolden
                            )
                        }
                    }
                }

                if (item.dateBengali.isNotBlank()) {
                    Text(
                        text = item.dateBengali,
                        style = MaterialTheme.typography.labelSmall,
                        color = PremiumSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ২. Highlighted Quote Box (নির্ধারিত হাইলাইট রঙে চিহ্নিত)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = swatchColor.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, swatchColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStory() }
            ) {
                Text(
                    text = "“${item.highlightedText}”",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AppBengaliFontFamily,
                        lineHeight = 24.sp
                    ),
                    color = OfficialColorBlack
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ৩. Story / Poem Title & Original Author Attribution + Direct Reader Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStory() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📖 ${item.storyTitle}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppBengaliFontFamily
                        ),
                        color = OfficialColorGolden
                    )
                    if (displayAuthor.isNotBlank()) {
                        Text(
                            text = "✍️ মূল লেখক: $displayAuthor",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OfficialColorBlack
                        )
                    }
                }

                Text(
                    text = "মূল লেখাটি পড়ুন →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorSkyBlue,
                    modifier = Modifier
                        .clickable { onOpenStory() }
                        .padding(start = 8.dp)
                        .testTag("archive_open_original_${item.id}")
                )
            }

            // ৪. Personal Note (থাকলে আলাদা সুন্দর Typography ও বর্ডার বক্সে প্রদর্শন)
            if (item.personalNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OfficialColorPureWhite,
                    border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "📝 আমার ব্যক্তিগত নোট:",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppBengaliFontFamily
                            ),
                            color = OfficialColorPurple
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.personalNote,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = AppBengaliFontFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = OfficialColorBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = PremiumCardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            // ৫. নিচের অ্যাকশন বাটন: নোট সম্পাদনা, কোট কার্ড শেয়ার এবং ডিলিট বাটন
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEditNote,
                    border = BorderStroke(1.dp, OfficialColorPurple),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("archive_edit_note_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = OfficialColorPurple,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (item.personalNote.isBlank()) "নোট যুক্ত করুন" else "নোট সম্পাদনা",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorPurple
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onShareQuote,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OfficialColorSkyBlue,
                            contentColor = OfficialColorPureWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("archive_share_quote_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "কোট কার্ড শেয়ার",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "কোট কার্ড",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("archive_delete_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "মুছে ফেলুন",
                            tint = OfficialColorRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
