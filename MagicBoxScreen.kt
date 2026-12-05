package com.example.ui.screens.magicbox

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiObjects
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MagicBoxChallenge
import com.example.data.model.MagicBoxFavorite
import com.example.data.model.MagicBoxGift
import com.example.data.model.MagicBoxReadingHistory
import com.example.data.model.MagicBoxSelector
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val DeepRoyalBg = PureWhiteCardBg
private val MagicCardBg = PureWhiteCardBg
private val MagicAccentGold = CategoryColor2RoyalPurple
private val MagicSoftGold = CategoryColor2RoyalPurple
private val MagicCrimson = CategoryColor8CrimsonRed
private val MagicEmerald = CategoryColor5EmeraldGreen
private val MagicCyan = CategoryColor3SkyBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagicBoxScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToWriteWithPrompt: (title: String, category: String, starter: String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val todayGift by viewModel.todayMagicBoxGift.collectAsState()
    val activeChallenges by viewModel.activeMagicBoxChallenges.collectAsState()
    val favorites by viewModel.magicBoxFavorites.collectAsState()
    val readingHistory by viewModel.magicBoxReadingHistory.collectAsState()
    val isLoading by viewModel.isMagicBoxLoading.collectAsState()
    val isOfflineFallback by viewModel.isMagicBoxOffline.collectAsState()
    val errorMessage by viewModel.magicBoxError.collectAsState()
    val isBoxOpenedToday by viewModel.isMagicBoxOpenedToday.collectAsState()
    val allGifts by viewModel.allMagicBoxGifts.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectedGift by remember { mutableStateOf<MagicBoxGift?>(null) }

    // Fetch once per session (Free-Plan friendly bounded read)
    LaunchedEffect(Unit) {
        viewModel.refreshMagicBoxIfNeeded()
    }

    val todayStr = remember { MagicBoxSelector.getTodayDateStringKolkata() }

    Scaffold(
        containerColor = DeepRoyalBg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiveAnimatedKite(size = 26.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "🪁 ইচ্ছেঘুড়ির জাদুর বাক্স",
                                    color = PureBlackCardText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    )
                                )
                                Text(
                                    text = "প্রতিদিনের সাহিত্য উপহার ও সৃজনশীল চ্যালেঞ্জ • $todayStr",
                                    color = CategoryColor1Black,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("magic_box_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = PureBlackCardText
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshMagicBoxContent(force = true) },
                            modifier = Modifier.testTag("magic_box_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "রিফ্রেশ করুন",
                                tint = MagicCyan
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PureWhiteCardBg
                    )
                )
                HorizontalDivider(color = PureWhiteCardBorder, thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DeepRoyalBg)
        ) {
            // Sub-navigation Tabs: Today's Box | Favorites | Reading History
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhiteCardBg,
                contentColor = MagicAccentGold,
                divider = { HorizontalDivider(color = PureWhiteCardBorder) }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("magic_box_tab_today"),
                    text = {
                        Text(
                            text = "🎁 আজকের বাক্স",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) MagicAccentGold else CategoryColor1Black
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("magic_box_tab_favorites"),
                    text = {
                        Text(
                            text = "❤️ প্রিয় (${favorites.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) MagicCrimson else CategoryColor1Black
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("magic_box_tab_history"),
                    text = {
                        Text(
                            text = "🕰️ ইতিহাস (${readingHistory.size})",
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 2) MagicCyan else CategoryColor1Black
                        )
                    }
                )
            }

            // Status banners (Loading / Offline / Error)
            if (isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MagicCyan.copy(alpha = 0.08f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("magic_box_loading_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MagicAccentGold,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "জাদুর বাক্সের সাহিত্য সম্ভার প্রস্তুত হচ্ছে...",
                        color = MagicSoftGold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (isOfflineFallback) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MagicAccentGold.copy(alpha = 0.10f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("magic_box_offline_banner"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = MagicAccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "অফলাইন/লোকাল ক্যাশ মোড: সংরক্ষিত সাহিত্য উপহার প্রদর্শিত হচ্ছে।",
                        color = PureBlackCardText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MagicCrimson.copy(alpha = 0.10f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("magic_box_error_banner"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MagicCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        color = MagicCrimson,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearMagicBoxError() }) {
                        Text("ঠিক আছে", color = MagicSoftGold, fontSize = 12.sp)
                    }
                }
            }

            when (selectedTab) {
                0 -> TodayMagicBoxTab(
                    gift = todayGift,
                    challenges = activeChallenges,
                    isOpened = isBoxOpenedToday,
                    isFavorite = todayGift?.let { g -> favorites.any { it.giftId == g.id } } == true,
                    onOpenBox = {
                        viewModel.openTodayMagicBox()
                    },
                    onToggleFavorite = { gift ->
                        val added = viewModel.toggleMagicBoxFavorite(gift)
                        Toast.makeText(
                            context,
                            if (added) "প্রিয় তালিকায় সংরক্ষিত হয়েছে ❤️" else "প্রিয় তালিকা থেকে সরানো হয়েছে",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onCopyText = { label, text ->
                        clipboardManager.setText(AnnotatedString(text))
                        Toast.makeText(context, "$label কপি করা হয়েছে!", Toast.LENGTH_SHORT).show()
                    },
                    onWriteNow = { title, category, starter ->
                        onNavigateToWriteWithPrompt(title, category, starter)
                    }
                )
                1 -> FavoritesTab(
                    favorites = favorites,
                    onViewGift = { fav ->
                        val found = allGifts.find { it.id == fav.giftId }
                            ?: MagicBoxGift.getDefaultGifts().find { it.id == fav.giftId }
                        if (found != null) {
                            inspectedGift = found
                        } else {
                            Toast.makeText(context, "উপহারের বিস্তারিত তথ্য পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRemoveFavorite = { fav ->
                        viewModel.removeMagicBoxFavorite(fav.giftId)
                        Toast.makeText(context, "প্রিয় তালিকা থেকে সরানো হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                )
                2 -> ReadingHistoryTab(
                    history = readingHistory,
                    onViewGift = { item ->
                        val found = allGifts.find { it.id == item.giftId }
                            ?: MagicBoxGift.getDefaultGifts().find { it.id == item.giftId }
                        if (found != null) {
                            inspectedGift = found
                        } else {
                            Toast.makeText(context, "উপহারটি বর্তমানে সংরক্ষণাগারে নেই", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    if (inspectedGift != null) {
        val g = inspectedGift!!
        AlertDialog(
            onDismissRequest = { inspectedGift = null },
            containerColor = PureWhiteCardBg,
            titleContentColor = CategoryColor2RoyalPurple,
            textContentColor = PureBlackCardText,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveAnimatedKite(size = 24.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = g.title,
                        color = CategoryColor2RoyalPurple,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (g.poemContent.isNotBlank()) {
                        Text("📜 কবিতা: ${g.poemTitle}", color = CategoryColor2RoyalPurple, fontWeight = FontWeight.Bold)
                        Text(g.poemContent, color = PureBlackCardText, fontSize = 14.sp)
                    }
                    if (g.shortStoryContent.isNotBlank()) {
                        HorizontalDivider(color = PureWhiteCardBorder)
                        Text("📖 অণুগল্প: ${g.shortStoryTitle}", color = CategoryColor3SkyBlue, fontWeight = FontWeight.Bold)
                        Text(g.shortStoryContent, color = PureBlackCardText, fontSize = 14.sp)
                    }
                    if (g.inspirationalQuote.isNotBlank()) {
                        HorizontalDivider(color = PureWhiteCardBorder)
                        Text("✨ বাণী:", color = CategoryColor5EmeraldGreen, fontWeight = FontWeight.Bold)
                        Text("“${g.inspirationalQuote}” — ${g.quoteAuthor}", color = PureBlackCardText, fontStyle = FontStyle.Italic)
                    }
                    if (g.writingPromptTitle.isNotBlank()) {
                        HorizontalDivider(color = PureWhiteCardBorder)
                        Text("✍️ লেখার প্রম্পট: ${g.writingPromptTitle}", color = CategoryColor7RosePink, fontWeight = FontWeight.Bold)
                        Text(g.writingPromptDescription, color = CategoryColor1Black, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = g.writingPromptTitle.ifBlank { g.title }
                        val cat = g.writingPromptCategory.ifBlank { "কবিতা" }
                        val starter = g.writingPromptDescription
                        inspectedGift = null
                        onNavigateToWriteWithPrompt(title, cat, starter)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagicCrimson)
                ) {
                    Icon(Icons.Default.Create, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("এবার তুমিও লেখো")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedGift = null }) {
                    Text("বন্ধ করুন", color = CategoryColor2RoyalPurple)
                }
            }
        )
    }
}

@Composable
private fun TodayMagicBoxTab(
    gift: MagicBoxGift?,
    challenges: List<MagicBoxChallenge>,
    isOpened: Boolean,
    isFavorite: Boolean,
    onOpenBox: () -> Unit,
    onToggleFavorite: (MagicBoxGift) -> Unit,
    onCopyText: (String, String) -> Unit,
    onWriteNow: (String, String, String) -> Unit
) {
    var showRiddleHint by remember(gift?.id) { mutableStateOf(false) }
    var showRiddleAnswer by remember(gift?.id) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("magic_box_today_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Card with Colorful Kite + Open-Book + Sparkle Canvas + "আজকের জাদুর বাক্স খোলো" Button
        item {
            MagicBoxHeroCard(
                gift = gift,
                isOpened = isOpened,
                isFavorite = isFavorite,
                onOpenBox = onOpenBox,
                onToggleFavorite = { gift?.let(onToggleFavorite) }
            )
        }

        // Empty State if no published gift is available
        if (gift == null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("magic_box_empty_state"),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PureWhiteCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CategoryColor2RoyalPurple,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "আজকের জাদুর বাক্সের নতুন উপহার শীঘ্রই আসছে!",
                            color = CategoryColor2RoyalPurple,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ইতিমধ্যে নিচের সাহিত্য চ্যালেঞ্জে অংশ নিয়ে আপনার নতুন লেখা জমা দিতে পারেন।",
                            color = PureBlackCardText,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 2. Opened Gift Content Sections (Daily Poem, Short Story, Quote, Riddle, Writing Prompt)
        if (gift != null) {
            item {
                AnimatedVisibility(
                    visible = isOpened,
                    enter = fadeIn(tween(350)) + expandVertically(tween(350))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // A. Daily Poem Card
                        if (gift.poemContent.isNotBlank()) {
                            GiftSectionCard(
                                badge = "📜 আজকের কবিতা",
                                badgeColor = MagicAccentGold,
                                title = gift.poemTitle.ifBlank { "অনুভূতির ছন্দ" },
                                subtitle = if (gift.poemAuthor.isNotBlank()) "কবি: ${gift.poemAuthor}" else "",
                                content = gift.poemContent,
                                isCenteredPoem = true,
                                testTag = "magic_box_poem_card",
                                onCopy = { onCopyText("কবিতা", "${gift.poemTitle}\n— ${gift.poemAuthor}\n\n${gift.poemContent}") }
                            )
                        }

                        // B. Daily Short Story Card
                        if (gift.shortStoryContent.isNotBlank()) {
                            GiftSectionCard(
                                badge = "📖 আজকের অণুগল্প",
                                badgeColor = MagicCyan,
                                title = gift.shortStoryTitle.ifBlank { "অণুগল্প" },
                                subtitle = if (gift.shortStoryAuthor.isNotBlank()) "লেখক: ${gift.shortStoryAuthor}" else "",
                                content = gift.shortStoryContent,
                                isCenteredPoem = false,
                                testTag = "magic_box_story_card",
                                onCopy = { onCopyText("অণুগল্প", "${gift.shortStoryTitle}\n\n${gift.shortStoryContent}") }
                            )
                        }

                        // C. Inspirational Literary Quote Card
                        if (gift.inspirationalQuote.isNotBlank()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("magic_box_quote_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = PureWhiteCardBg
                                ),
                                border = BorderStroke(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = CategoryColor5EmeraldGreen.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.FormatQuote,
                                                    contentDescription = null,
                                                    tint = CategoryColor5EmeraldGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "✨ অনুপ্রেরণামূলক বাণী",
                                                    color = CategoryColor5EmeraldGreen,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                onCopyText("বাণী", "“${gift.inspirationalQuote}” — ${gift.quoteAuthor}")
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "বাণী কপি করুন",
                                                tint = CategoryColor5EmeraldGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "“${gift.inspirationalQuote}”",
                                        color = PureBlackCardText,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 25.sp
                                        )
                                    )
                                    if (gift.quoteAuthor.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "— ${gift.quoteAuthor}",
                                            color = CategoryColor5EmeraldGreen,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.align(Alignment.End)
                                        )
                                    }
                                }
                            }
                        }

                        // D. Literary Riddle Card
                        if (gift.riddleQuestion.isNotBlank()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("magic_box_riddle_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                                border = BorderStroke(1.dp, CategoryColor9DeepTeal.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Surface(
                                        color = CategoryColor9DeepTeal.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiObjects,
                                                contentDescription = null,
                                                tint = CategoryColor9DeepTeal,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "🧩 আজকের সাহিত্য ধাঁধা",
                                                color = CategoryColor9DeepTeal,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = gift.riddleQuestion,
                                        color = PureBlackCardText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (gift.riddleHint.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { showRiddleHint = !showRiddleHint },
                                                border = BorderStroke(1.dp, CategoryColor3SkyBlue),
                                                modifier = Modifier.testTag("magic_box_riddle_hint_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lightbulb,
                                                    contentDescription = null,
                                                    tint = CategoryColor3SkyBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (showRiddleHint) "সূত্র লুকান" else "সূত্র দেখুন",
                                                    color = CategoryColor3SkyBlue
                                                )
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = { showRiddleAnswer = !showRiddleAnswer },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = CategoryColor2RoyalPurple.copy(alpha = 0.14f),
                                                contentColor = CategoryColor2RoyalPurple
                                            ),
                                            modifier = Modifier.testTag("magic_box_riddle_answer_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (showRiddleAnswer) "উত্তর লুকান" else "উত্তর দেখুন")
                                        }
                                    }
                                    AnimatedVisibility(visible = showRiddleHint && gift.riddleHint.isNotBlank()) {
                                        Text(
                                            text = "💡 সূত্র: ${gift.riddleHint}",
                                            color = CategoryColor3SkyBlue,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(top = 10.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = showRiddleAnswer) {
                                        Surface(
                                            color = CategoryColor5EmeraldGreen.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .testTag("magic_box_riddle_answer_box")
                                        ) {
                                            Text(
                                                text = "✅ সঠিক উত্তর: ${gift.riddleAnswer}",
                                                color = CategoryColor5EmeraldGreen,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // E. Daily Writing Prompt Card + "এবার তুমিও লেখো" Action
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("magic_box_prompt_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = PureWhiteCardBg
                            ),
                            border = BorderStroke(1.5.dp, CategoryColor8CrimsonRed.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Create,
                                        contentDescription = null,
                                        tint = CategoryColor8CrimsonRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "✍️ আজকের লেখার প্রম্পট (${gift.writingPromptCategory})",
                                        color = CategoryColor8CrimsonRed,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = gift.writingPromptTitle.ifBlank { gift.title },
                                    color = PureBlackCardText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = gift.writingPromptDescription.ifBlank {
                                        "আজকের জাদুর বাক্সের বিষয়বস্তু থেকে অনুপ্রাণিত হয়ে আপনার নিজের কবিতা, গল্প বা প্রবন্ধ লিখুন।"
                                    },
                                    color = PureBlackCardText,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onWriteNow(
                                            gift.writingPromptTitle.ifBlank { gift.title },
                                            gift.writingPromptCategory.ifBlank { "কবিতা" },
                                            gift.writingPromptDescription
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("magic_box_write_now_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CategoryColor8CrimsonRed),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Create, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "এবার তুমিও লেখো",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Active Creative Challenges Section
        if (challenges.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MagicAccentGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "🏆 চলমান সৃজনশীল সাহিত্য চ্যালেঞ্জ",
                        color = MagicSoftGold,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        )
                    )
                }
            }

            items(challenges, key = { it.id }) { challenge ->
                ChallengeCard(
                    challenge = challenge,
                    onParticipate = {
                        onWriteNow(
                            challenge.title,
                            challenge.category.ifBlank { "কবিতা" },
                            challenge.promptStarter.ifBlank { challenge.description }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun MagicBoxHeroCard(
    gift: MagicBoxGift?,
    isOpened: Boolean,
    isFavorite: Boolean,
    onOpenBox: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "magic_box_sparkles")
    val sparklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )
    val bookFloat by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "book_float"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("magic_box_hero_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, MagicAccentGold.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MagicAccentGold.copy(alpha = 0.08f),
                            PureWhiteCardBg,
                            MagicCyan.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            // Lightweight Sparkle + Open Book + Kite Trail Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.52f + bookFloat

                // Subtle golden aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x44F59E0B),
                            Color(0x11E11D48),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = w * 0.42f
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.42f
                )

                // Sparkle stars around the magic box/open book
                for (i in 0 until 10) {
                    val angle = (i * 36.0) * (Math.PI / 180.0) + sparklePhase * 0.35
                    val distX = (w * 0.34f) * cos(angle).toFloat()
                    val distY = (h * 0.36f) * sin(angle).toFloat()
                    val sx = cx + distX
                    val sy = cy + distY
                    val pulse = 0.45f + 0.55f * abs(sin(sparklePhase + i * 0.7f))
                    val starRadius = (2.2f + (i % 3) * 1.3f) * pulse
                    drawCircle(
                        color = MagicSoftGold.copy(alpha = 0.75f * pulse),
                        radius = starRadius.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }

                // Stylized Open Book emblem at bottom-center of hero
                val bookW = 94.dp.toPx()
                val bookH = 38.dp.toPx()
                val bookY = cy + 16.dp.toPx()

                val leftPage = Path().apply {
                    moveTo(cx, bookY)
                    quadraticTo(cx - bookW * 0.25f, bookY - bookH * 0.5f, cx - bookW * 0.5f, bookY - bookH * 0.25f)
                    lineTo(cx - bookW * 0.5f, bookY + bookH * 0.35f)
                    quadraticTo(cx - bookW * 0.25f, bookY + bookH * 0.15f, cx, bookY + bookH * 0.5f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(cx, bookY)
                    quadraticTo(cx + bookW * 0.25f, bookY - bookH * 0.5f, cx + bookW * 0.5f, bookY - bookH * 0.25f)
                    lineTo(cx + bookW * 0.5f, bookY + bookH * 0.35f)
                    quadraticTo(cx + bookW * 0.25f, bookY + bookH * 0.15f, cx, bookY + bookH * 0.5f)
                    close()
                }
                drawPath(leftPage, color = Color(0xFFFEF3C7).copy(alpha = 0.92f))
                drawPath(rightPage, color = Color(0xFFFDE68A).copy(alpha = 0.92f))
                drawPath(
                    leftPage,
                    color = MagicAccentGold,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    rightPage,
                    color = MagicAccentGold,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Delicate animated breeze trail rising from the open book toward the soaring kite
                val waveShift = sin(sparklePhase.toDouble()).toFloat() * 14.dp.toPx()
                val kiteTrailPath = Path().apply {
                    moveTo(cx, bookY - 2.dp.toPx())
                    quadraticTo(
                        cx + waveShift,
                        cy - 12.dp.toPx(),
                        cx - waveShift * 0.35f,
                        cy - 34.dp.toPx()
                    )
                }
                drawPath(
                    path = kiteTrailPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MagicCyan.copy(alpha = 0.45f),
                            MagicAccentGold.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MagicAccentGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MagicAccentGold.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MagicAccentGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isOpened) "আজকের বাক্স খোলা হয়েছে ✨" else "আজকের সাহিত্য উপহার 🎁",
                                color = MagicSoftGold,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (gift != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("magic_box_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "প্রিয় তালিকায় রাখুন",
                                tint = if (isFavorite) MagicCrimson else MagicSoftGold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Flying colorful kite right above the open book
                LiveAnimatedKite(
                    size = 64.dp,
                    contentDescription = "ইচ্ছেঘুড়ির জাদুর বাক্সের রঙিন ঘুড়ি"
                )

                Spacer(modifier = Modifier.height(42.dp))

                Text(
                    text = gift?.title?.ifBlank { "ইচ্ছেঘুড়ির জাদুর বাক্স" } ?: "ইচ্ছেঘুড়ির জাদুর বাক্স",
                    color = PureBlackCardText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = gift?.subtitle?.ifBlank {
                        "প্রতিদিন একটি নতুন কবিতা, অণুগল্প, বাণী, ধাঁধা ও লেখার অনুপ্রেরণা"
                    } ?: "প্রতিদিন একটি নতুন কবিতা, অণুগল্প, বাণী, ধাঁধা ও লেখার অনুপ্রেরণা",
                    color = CategoryColor1Black,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (!isOpened) {
                    Button(
                        onClick = onOpenBox,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("magic_box_open_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MagicAccentGold,
                            contentColor = PureWhiteCardBg
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "আজকের জাদুর বাক্স খোলো",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                        )
                    }
                } else {
                    Surface(
                        color = MagicEmerald.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MagicEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("magic_box_opened_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MagicEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "আজকের জাদুর বাক্স উন্মুক্ত! নিচে সব উপহার পড়ুন ও লিখুন ↓",
                                color = MagicEmerald,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftSectionCard(
    badge: String,
    badgeColor: Color,
    title: String,
    subtitle: String,
    content: String,
    isCenteredPoem: Boolean,
    testTag: String,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "কপি করুন",
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                color = badgeColor,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                ),
                modifier = if (isCenteredPoem) Modifier.fillMaxWidth() else Modifier,
                textAlign = if (isCenteredPoem) TextAlign.Center else TextAlign.Start
            )

            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = CategoryColor1Black,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = if (isCenteredPoem) Modifier.fillMaxWidth() else Modifier,
                    textAlign = if (isCenteredPoem) TextAlign.Center else TextAlign.Start
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = content,
                color = PureBlackCardText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    lineHeight = 26.sp
                ),
                modifier = if (isCenteredPoem) Modifier.fillMaxWidth() else Modifier,
                textAlign = if (isCenteredPoem) TextAlign.Center else TextAlign.Start
            )
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: MagicBoxChallenge,
    onParticipate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("magic_box_challenge_${challenge.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
        border = BorderStroke(1.dp, CategoryColor2RoyalPurple.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = challenge.badgeLabel,
                        color = CategoryColor2RoyalPurple,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "বিভাগ: ${challenge.category}",
                    color = CategoryColor3SkyBlue,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = challenge.title,
                color = PureBlackCardText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = challenge.description,
                color = PureBlackCardText,
                style = MaterialTheme.typography.bodyMedium
            )
            if (challenge.promptStarter.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFFF5F3F7),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "শুরুর সূত্র: “${challenge.promptStarter}”",
                        color = CategoryColor2RoyalPurple,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            if (challenge.expiryDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "⏳ শেষ তারিখ: ${challenge.expiryDate}",
                    color = CategoryColor8CrimsonRed,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onParticipate,
                border = BorderStroke(1.dp, CategoryColor2RoyalPurple),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CategoryColor2RoyalPurple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Create, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("এই চ্যালেঞ্জে এবার তুমিও লেখো", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<MagicBoxFavorite>,
    onViewGift: (MagicBoxFavorite) -> Unit,
    onRemoveFavorite: (MagicBoxFavorite) -> Unit
) {
    if (favorites.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("magic_box_favorites_empty"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = MagicAccentGold,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "প্রিয় তালিকা এখনো খালি",
                    color = MagicSoftGold,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "আজকের জাদুর বাক্সের উপরের ❤️ আইকনে ট্যাপ করে আপনার প্রিয় সাহিত্য উপহারগুলো এখানে সংরক্ষণ করে রাখুন।",
                    color = CategoryColor1Black,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("magic_box_favorites_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(favorites, key = { it.id }) { fav ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onViewGift(fav) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor8CrimsonRed.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CategoryColor8CrimsonRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = CategoryColor8CrimsonRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fav.giftTitle.ifBlank { "জাদুর বাক্সের উপহার" },
                                color = CategoryColor2RoyalPurple,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (fav.giftSubtitle.isNotBlank()) {
                                Text(
                                    text = fav.giftSubtitle,
                                    color = PureBlackCardText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2
                                )
                            }
                            if (fav.quoteSnippet.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "“${fav.quoteSnippet}”",
                                    color = CategoryColor1Black,
                                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                    maxLines = 1
                                )
                            }
                        }
                        IconButton(onClick = { onRemoveFavorite(fav) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "সরান",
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
private fun ReadingHistoryTab(
    history: List<MagicBoxReadingHistory>,
    onViewGift: (MagicBoxReadingHistory) -> Unit
) {
    if (history.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("magic_box_history_empty"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MagicAccentGold,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "পাঠের ইতিহাস এখনো খালি",
                    color = MagicSoftGold,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "‘আজকের জাদুর বাক্স খোলো’ বাটনে ট্যাপ করলেই আপনার প্রতিদিনের পঠিত জাদুর বাক্সের তালিকা এখানে সংরক্ষিত হবে।",
                    color = CategoryColor1Black,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("magic_box_history_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(history, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onViewGift(item) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    border = BorderStroke(1.dp, CategoryColor3SkyBlue.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CategoryColor3SkyBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Book,
                                contentDescription = null,
                                tint = CategoryColor3SkyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.giftTitle.ifBlank { "জাদুর বাক্সের উপহার" },
                                color = CategoryColor3SkyBlue,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (item.giftSubtitle.isNotBlank()) {
                                Text(
                                    text = item.giftSubtitle,
                                    color = PureBlackCardText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "তারিখ: ${item.openedDate} • ${sdf.format(Date(item.openedAt))}",
                                color = CategoryColor1Black,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
