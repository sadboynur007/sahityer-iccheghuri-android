package com.example.ui.screens.heartworld

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiaryCategory
import com.example.data.model.FutureSelfLetter
import com.example.data.model.HeartAndSuccessDateUtil
import com.example.data.model.MissionActionType
import com.example.data.model.MoodCuratedItem
import com.example.data.model.MoodType
import com.example.data.model.PrivateDiaryEntry
import com.example.ui.MainViewModel
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor7RosePink
import com.example.ui.theme.CategoryColor8CrimsonRed
import com.example.ui.theme.CategoryColor9DeepTeal
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder
import com.example.ui.widgets.LiveAnimatedKite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HeartWorldScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToReader: (String) -> Unit = {},
    onNavigateToSuccessWorld: () -> Unit = {}
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsState()
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val featuredLiterature by viewModel.activeFeaturedLiterature.collectAsState(initial = emptyList())
    val selectedMood by viewModel.selectedMood.collectAsState()
    val privateMoodNotes by viewModel.privateMoodNotes.collectAsState()
    val privateDiaryEntries by viewModel.privateDiaryEntries.collectAsState()
    val futureLetters by viewModel.futureLetters.collectAsState()
    val visualTheme by viewModel.selectedWorldVisualTheme.collectAsState()

    LaunchedEffect(currentUser?.id) {
        viewModel.syncHeartAndSuccessForCurrentUser()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("💌 অনুভূতির ডাকঘর", "📓 ব্যক্তিগত ডায়েরি", "⏳ ভবিষ্যতের চিঠি")

    // Reader Modal for Mood Postcard
    var readingMoodItem by remember { mutableStateOf<MoodCuratedItem?>(null) }

    // Diary Editor Dialog State
    var showDiaryDialog by remember { mutableStateOf(false) }
    var editingDiaryEntry by remember { mutableStateOf<PrivateDiaryEntry?>(null) }

    // Future Letter Reader Modal
    var openedFutureLetter by remember { mutableStateOf<FutureSelfLetter?>(null) }
    var futureLetterStatusMsg by remember { mutableStateOf<String?>(null) }

    val moodMatchedItems = remember(selectedMood, approvedWritings, featuredLiterature) {
        viewModel.repository.heartAndSuccessManager.getLiteratureForMood(
            mood = selectedMood,
            publishedWritings = approvedWritings,
            featuredLiterature = featuredLiterature
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "❤️ হৃদয়ের জগৎ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                            ),
                            color = PureBlackCardText
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        LiveAnimatedKite(size = 22.dp)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("heart_world_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = PureBlackCardText
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onNavigateToSuccessWorld,
                        modifier = Modifier.testTag("goto_success_world_btn")
                    ) {
                        Text(
                            text = "🪁 সাফল্যের জগৎ →",
                            color = CategoryColor3SkyBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PureWhiteCardBg
                )
            )
        },
        containerColor = PureWhiteCardBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(PureWhiteCardBg)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                CategoryColor7RosePink.copy(alpha = 0.12f),
                                CategoryColor2RoyalPurple.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = "✨ আবেগ, অনুভূতি ও নিভৃত সাহিত্যচর্চার আপন ভুবন",
                        color = CategoryColor7RosePink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "🔒 আপনার ব্যক্তিগত ডায়েরি, অনুভূতির নোট ও ভবিষ্যতের চিঠি ১০০% ব্যক্তিগত—স্বয়ংক্রিয়ভাবে কোথাও প্রকাশিত হয় না।",
                        color = CategoryColor1Black,
                        fontSize = 11.sp
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhiteCardBg,
                contentColor = CategoryColor7RosePink,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.testTag("heart_world_tab_$index"),
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) CategoryColor7RosePink else CategoryColor1Black
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> MoodPostOfficeTab(
                    selectedMood = selectedMood,
                    onSelectMood = { viewModel.selectHeartWorldMood(it) },
                    moodItems = moodMatchedItems,
                    privateNotes = privateMoodNotes,
                    onOpenMoodLiterature = { item ->
                        val isStory = item.category.contains("গল্প")
                        viewModel.recordLiteraryMissionAction(
                            actionType = if (isStory) MissionActionType.READ_STORY else MissionActionType.READ_POEM,
                            uniqueTargetId = item.id
                        )
                        readingMoodItem = item
                    },
                    onSaveMoodNote = { noteText, inspiredBy ->
                        viewModel.savePrivateMoodNote(
                            mood = selectedMood,
                            noteText = noteText,
                            inspiredByTitle = inspiredBy,
                            onResult = { _, _ -> }
                        )
                    },
                    onDeleteMoodNote = { viewModel.deletePrivateMoodNote(it) }
                )

                1 -> PrivateLiteraryDiaryTab(
                    entries = privateDiaryEntries,
                    onAddEntryClick = {
                        editingDiaryEntry = null
                        showDiaryDialog = true
                    },
                    onEditEntryClick = { entry ->
                        editingDiaryEntry = entry
                        showDiaryDialog = true
                    },
                    onDeleteEntryClick = { viewModel.deletePrivateDiaryEntry(it) }
                )

                2 -> FutureSelfLettersTab(
                    letters = futureLetters,
                    statusBannerMessage = futureLetterStatusMsg,
                    onSaveLetter = { title, body, moodId, unlockDateStr ->
                        viewModel.saveFutureSelfLetter(
                            title = title,
                            body = body,
                            moodId = moodId,
                            unlockDateStr = unlockDateStr
                        ) { _, msg ->
                            futureLetterStatusMsg = msg
                        }
                    },
                    onTryOpenLetter = { letter ->
                        viewModel.readUnlockedFutureLetter(letter.id) { unlocked, err ->
                            if (unlocked != null) {
                                openedFutureLetter = unlocked
                            } else {
                                futureLetterStatusMsg = err
                            }
                        }
                    },
                    onDeleteLetter = { viewModel.deleteFutureSelfLetter(it) }
                )
            }
        }
    }

    // Modal for reading a Mood Literature Postcard
    readingMoodItem?.let { item ->
        AlertDialog(
            onDismissRequest = { readingMoodItem = null },
            containerColor = PureWhiteCardBg,
            title = {
                Column {
                    Text(
                        text = "${item.moodType.emoji} ${item.title}",
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Text(
                        text = "✍️ ${item.authorName} • ${item.category}",
                        color = CategoryColor1Black,
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = item.fullContent,
                        color = PureBlackCardText,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                }
            },
            confirmButton = {
                if (item.sourceWritingId.isNotBlank()) {
                    Button(
                        onClick = {
                            val id = item.sourceWritingId
                            readingMoodItem = null
                            onNavigateToReader(id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor2RoyalPurple)
                    ) {
                        Text("মূল পাতায় খুলুন", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { readingMoodItem = null }) {
                    Text("বন্ধ করুন", color = CategoryColor8CrimsonRed)
                }
            }
        )
    }

    // Modal for creating/editing a Private Diary Entry
    if (showDiaryDialog) {
        DiaryEntryEditorDialog(
            initialEntry = editingDiaryEntry,
            onDismiss = { showDiaryDialog = false },
            onSave = { id, title, content, category, moodId, isPinned ->
                viewModel.savePrivateDiaryEntry(
                    entryId = id,
                    title = title,
                    content = content,
                    category = category,
                    moodId = moodId,
                    isPinned = isPinned
                ) { ok, _ ->
                    if (ok) showDiaryDialog = false
                }
            }
        )
    }

    // Modal for reading an unlocked Future Letter
    openedFutureLetter?.let { letter ->
        AlertDialog(
            onDismissRequest = { openedFutureLetter = null },
            containerColor = PureWhiteCardBg,
            title = {
                Column {
                    Text(
                        text = "📬 ${letter.title}",
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Text(
                        text = "লেখার তারিখ: ${letter.createdDateStr} • আনলক তারিখ: ${letter.unlockDateStr}",
                        color = CategoryColor1Black,
                        fontSize = 11.sp
                    )
                }
            },
            text = {
                Text(
                    text = letter.body,
                    color = PureBlackCardText,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = { openedFutureLetter = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
                ) {
                    Text("যত্নে রেখে দিন", color = Color.White)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodPostOfficeTab(
    selectedMood: MoodType,
    onSelectMood: (MoodType) -> Unit,
    moodItems: List<MoodCuratedItem>,
    privateNotes: List<com.example.data.model.PrivateMoodNote>,
    onOpenMoodLiterature: (MoodCuratedItem) -> Unit,
    onSaveMoodNote: (String, String) -> Unit,
    onDeleteMoodNote: (String) -> Unit
) {
    var noteInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                border = BorderStroke(1.dp, CategoryColor7RosePink.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "💌 আজ আপনার মনের অনুভূতি কেমন?",
                        color = PureBlackCardText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${selectedMood.emoji} ${selectedMood.titleBn}: ${selectedMood.subtitleBn}",
                        color = CategoryColor1Black,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoodType.entries.forEach { mood ->
                            val isSelected = mood == selectedMood
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectMood(mood) },
                                label = {
                                    Text(
                                        text = "${mood.emoji} ${mood.titleBn}",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("mood_chip_${mood.id}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CategoryColor7RosePink,
                                    selectedLabelColor = PureWhiteCardBg,
                                    containerColor = PureWhiteCardBg,
                                    labelColor = PureBlackCardText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = PureWhiteCardBorder,
                                    selectedBorderColor = CategoryColor7RosePink
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "📚 ‘${selectedMood.titleBn}’ অনুভূতির নির্বাচিত সাহিত্য (${moodItems.size})",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        items(moodItems, key = { it.id }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMoodLiterature(item) }
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp))
                    .testTag("mood_lit_card_${item.id}"),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = CategoryColor2RoyalPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = CategoryColor7RosePink.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = item.category,
                                color = CategoryColor7RosePink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "✍️ ${item.authorName}",
                        color = CategoryColor1Black,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.excerpt,
                        color = PureBlackCardText,
                        fontSize = 13.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "📖 সম্পূর্ণ পড়ুন →",
                        color = CategoryColor3SkyBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Optional Private Mood Note Box
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🔒 ঐচ্ছিক ব্যক্তিগত অনুভূতির চিরকুট (${selectedMood.emoji} ${selectedMood.titleBn})",
                        color = CategoryColor7RosePink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "এই চিরকুটটি শুধুমাত্র আপনার নিজের কাছে থাকবে; কখনোই স্বয়ংক্রিয়ভাবে প্রকাশিত হবে না।",
                        color = CategoryColor1Black,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        placeholder = { Text("আজকের অনুভূতি বা এক লাইনের ভাবনা লিখুন...") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mood_note_input"),
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (noteInput.isNotBlank()) {
                                onSaveMoodNote(noteInput, selectedMood.titleBn)
                                noteInput = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_mood_note_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor7RosePink)
                    ) {
                        Text("💌 ব্যক্তিগত ডাকঘরে সংরক্ষণ করুন", color = Color.White)
                    }
                }
            }
        }

        if (privateNotes.isNotEmpty()) {
            item {
                Text(
                    text = "🗂️ আমার সংরক্ষিত অনুভূতির চিরকুট (${privateNotes.size})",
                    color = PureBlackCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            items(privateNotes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${note.moodType.emoji} ${note.moodType.titleBn} • 🔒 ব্যক্তিগত",
                                color = CategoryColor7RosePink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = note.noteText,
                                color = PureBlackCardText,
                                fontSize = 13.5.sp
                            )
                        }
                        IconButton(onClick = { onDeleteMoodNote(note.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "মুছে ফেলুন",
                                tint = CategoryColor8CrimsonRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateLiteraryDiaryTab(
    entries: List<PrivateDiaryEntry>,
    onAddEntryClick: () -> Unit,
    onEditEntryClick: (PrivateDiaryEntry) -> Unit,
    onDeleteEntryClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = CategoryColor5EmeraldGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ব্যক্তিগত সাহিত্য ডায়েরি (১০০% গোপনীয়)",
                            color = CategoryColor2RoyalPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "আপনার অসমাপ্ত কবিতা, গল্প, ভাবনা ও ব্যক্তিগত নোট এখানে নিরাপদে রাখুন। এটি কেবল আপনার জন্যই সংরক্ষিত।",
                        color = PureBlackCardText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onAddEntryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_diary_entry_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("নতুন ডায়েরির পাতা লিখুন", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "📓", fontSize = 36.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "আপনার ডায়েরিতে এখনো কোনো পাতা লেখা হয়নি",
                            color = PureBlackCardText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "উপরের ‘নতুন ডায়েরির পাতা লিখুন’ বাটনে চাপ দিয়ে আপনার প্রথম ভাবনা বা অসমাপ্ত কবিতা সংরক্ষণ করুন।",
                            color = CategoryColor1Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                val mood = MoodType.fromId(entry.moodId)
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp))
                        .testTag("diary_entry_card_${entry.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (entry.isPinned) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = "পিন করা",
                                        tint = CategoryColor8CrimsonRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = entry.title,
                                    color = CategoryColor2RoyalPurple,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                )
                            }
                            Text(
                                text = "🔒 ${entry.category}",
                                color = CategoryColor5EmeraldGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = entry.content,
                            color = PureBlackCardText,
                            fontSize = 14.sp,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${mood.emoji} ${mood.titleBn} • ${entry.wordCount} শব্দ",
                                color = CategoryColor1Black,
                                fontSize = 11.sp
                            )
                            Row {
                                IconButton(
                                    onClick = { onEditEntryClick(entry) },
                                    modifier = Modifier.testTag("edit_diary_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "সম্পাদনা",
                                        tint = CategoryColor3SkyBlue
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteEntryClick(entry.id) },
                                    modifier = Modifier.testTag("delete_diary_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "মুছে ফেলুন",
                                        tint = CategoryColor8CrimsonRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FutureSelfLettersTab(
    letters: List<FutureSelfLetter>,
    statusBannerMessage: String?,
    onSaveLetter: (String, String, String, String) -> Unit,
    onTryOpenLetter: (FutureSelfLetter) -> Unit,
    onDeleteLetter: (String) -> Unit
) {
    val todayStr = remember { HeartAndSuccessDateUtil.getTodayDateStringKolkata() }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var unlockDateStr by remember {
        mutableStateOf(HeartAndSuccessDateUtil.getFutureDateStringKolkata(7))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "⏳ ভবিষ্যতের নিজের কাছে চিঠি (Time Capsule)",
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "আগামী দিনের আপনার জন্য একটি ব্যক্তিগত চিঠি লিখে রাখুন। নির্ধারিত তারিখ পার হলে এই অ্যাপের ভেতরেই চিঠিটি খুলে পড়া যাবে (কোনো বাহ্যিক পেইড শিডিউলার ছাড়াই)।",
                        color = PureBlackCardText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("চিঠির শিরোনাম") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("future_letter_title_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("ভবিষ্যতের নিজেকে কী বলতে চান?") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("future_letter_body_input"),
                        minLines = 3
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "📅 চিঠি খোলার নির্ধারিত ভবিষ্যৎ তারিখ (আজ: $todayStr):",
                        color = CategoryColor3SkyBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            7 to "+৭ দিন",
                            30 to "+১ মাস",
                            90 to "+৩ মাস",
                            365 to "+১ বছর"
                        ).forEach { (days, label) ->
                            val target = HeartAndSuccessDateUtil.getFutureDateStringKolkata(days)
                            OutlinedButton(
                                onClick = { unlockDateStr = target },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("$label ($target)", fontSize = 11.sp, color = CategoryColor2RoyalPurple)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = unlockDateStr,
                        onValueChange = { unlockDateStr = it },
                        label = { Text("নির্ধারিত তারিখ (YYYY-MM-DD)") },
                        colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("future_letter_date_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank() && body.isNotBlank()) {
                                onSaveLetter(title, body, MoodType.HOPE.id, unlockDateStr)
                                title = ""
                                body = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_future_letter_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor2RoyalPurple)
                    ) {
                        Text(
                            text = "🔒 সময়-বাক্সে চিঠিটি তালাবদ্ধ করে রাখুন",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (!statusBannerMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = PureWhiteCardBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = statusBannerMessage,
                        color = CategoryColor2RoyalPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = "📬 আমার সময়-বাক্সের চিঠিসমূহ (${letters.size})",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        items(letters, key = { it.id }) { letter ->
            val unlocked = letter.isUnlockedOn(todayStr)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (unlocked) CategoryColor5EmeraldGreen.copy(alpha = 0.5f) else PureWhiteCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onTryOpenLetter(letter) }
                    .testTag("future_letter_card_${letter.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (unlocked) CategoryColor5EmeraldGreen else CategoryColor8CrimsonRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = letter.title,
                            color = PureBlackCardText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (unlocked) {
                                "🔓 নির্ধারিত তারিখ (${letter.unlockDateStr}) পূর্ণ হয়েছে — চিঠিটি খুলে পড়ুন!"
                            } else {
                                "🔒 তালাবদ্ধ • খোলার তারিখ: ${letter.unlockDateStr} (লেখা হয়েছিল: ${letter.createdDateStr})"
                            },
                            color = if (unlocked) CategoryColor5EmeraldGreen else CategoryColor1Black,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { onDeleteLetter(letter.id) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "মুছে ফেলুন",
                            tint = CategoryColor8CrimsonRed
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryEntryEditorDialog(
    initialEntry: PrivateDiaryEntry?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialEntry?.title.orEmpty()) }
    var content by remember { mutableStateOf(initialEntry?.content.orEmpty()) }
    var category by remember { mutableStateOf(initialEntry?.category ?: DiaryCategory.THOUGHT.labelBn) }
    var moodId by remember { mutableStateOf(initialEntry?.moodId ?: MoodType.JOY.id) }
    var isPinned by remember { mutableStateOf(initialEntry?.isPinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteCardBg,
        title = {
            Text(
                text = if (initialEntry == null) "📓 নতুন ব্যক্তিগত ডায়েরির পাতা" else "📝 ডায়েরির পাতা সম্পাদনা",
                color = CategoryColor2RoyalPurple,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("শিরোনাম") },
                    colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diary_dialog_title"),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiaryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.labelBn,
                            onClick = { category = cat.labelBn },
                            label = { Text("${cat.iconEmoji} ${cat.labelBn}", fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("আপনার কবিতা, ভাবনা বা ব্যক্তিগত নোট...") },
                    colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diary_dialog_content"),
                    minLines = 5
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📌 ডায়েরির শুরুতে পিন করে রাখুন", color = PureBlackCardText, fontSize = 12.sp)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(initialEntry?.id, title, content, category, moodId, isPinned)
                },
                modifier = Modifier.testTag("diary_dialog_save_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
            ) {
                Text("🔒 ব্যক্তিগত ডায়েরিতে সেভ করুন", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = CategoryColor8CrimsonRed)
            }
        }
    )
}
