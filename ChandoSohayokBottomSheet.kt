package com.example.ui.widgets

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChandoSearchResult
import com.example.data.model.ChandoTab
import com.example.service.ChandoSohayokManager
import com.example.ui.theme.CategoryColor1Black
import com.example.ui.theme.CategoryColor2RoyalPurple
import com.example.ui.theme.CategoryColor3SkyBlue
import com.example.ui.theme.CategoryColor5EmeraldGreen
import com.example.ui.theme.CategoryColor7RosePink
import com.example.ui.theme.PureBlackCardText
import com.example.ui.theme.PureWhiteCardBg
import com.example.ui.theme.PureWhiteCardBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChandoSohayokBottomSheet(
    manager: ChandoSohayokManager,
    initialQuery: String = "",
    isDarkTheme: Boolean = true,
    onDismiss: () -> Unit,
    onInsertWordToEditor: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = Color(0xFFF8F7FA)
    val sheetContentColor = PureBlackCardText

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = sheetBg,
        contentColor = sheetContentColor,
        modifier = Modifier.testTag("chando_modal_bottom_sheet")
    ) {
        ChandoSohayokSheetContent(
            manager = manager,
            initialQuery = initialQuery,
            isDarkTheme = isDarkTheme,
            onDismiss = onDismiss,
            onInsertWordToEditor = onInsertWordToEditor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChandoSohayokSheetContent(
    manager: ChandoSohayokManager,
    initialQuery: String = "",
    isDarkTheme: Boolean = true,
    onDismiss: () -> Unit,
    onInsertWordToEditor: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val sheetBg = Color(0xFFF8F7FA)
    val cardBg = PureWhiteCardBg
    val chipBg = Color(0xFFF5F3F7)
    val primaryAccent = CategoryColor3SkyBlue
    val goldAccent = CategoryColor2RoyalPurple
    val emeraldAccent = CategoryColor5EmeraldGreen
    val roseAccent = CategoryColor7RosePink
    val textPrimary = PureBlackCardText
    val textSecondary = CategoryColor1Black
    val borderSubtle = PureWhiteCardBorder

    var searchQuery by rememberSaveable { mutableStateOf(initialQuery.ifBlank { "নদী" }) }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var feedbackBannerMessage by remember { mutableStateOf<String?>(null) }

    val favoriteWords by manager.favoriteWords.collectAsState()
    val recentSearches by manager.recentSearches.collectAsState()

    // Ensure lexicon is loaded lazily when sheet opens
    LaunchedEffect(Unit) {
        manager.ensureLoadedAsync()
    }

    // Perform instant offline lookup
    val searchResult: ChandoSearchResult = remember(searchQuery) {
        manager.searchSync(searchQuery, recordInHistory = false)
    }

    val triggerCopy: (String) -> Unit = { word ->
        clipboardManager.setText(AnnotatedString(word))
        manager.addRecentSearch(word)
        val msg = "📋 '$word' ক্লিপবোর্ডে কপি হয়েছে"
        feedbackBannerMessage = msg
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val triggerInsert: (String) -> Unit = { word ->
        manager.addRecentSearch(word)
        onInsertWordToEditor(word)
        val msg = "✍️ '$word' লেখার এডিটরে যোগ হয়েছে"
        feedbackBannerMessage = msg
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(sheetBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("chando_sheet_root")
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(primaryAccent.copy(alpha = 0.25f), goldAccent.copy(alpha = 0.25f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "✨ ছন্দ-সহায়ক (অফলাইন)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        ),
                        color = textPrimary
                    )
                    Text(
                        text = "অন্ত্যমিল • সমার্থক • বিপরীতার্থক শব্দভাণ্ডার",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("chando_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "বন্ধ করুন",
                    tint = textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Instant Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                feedbackBannerMessage = null
            },
            label = { Text("বাংলা শব্দ লিখুন (যেমন: নদী, আকাশ, জল, আলো, সুখ)") },
            placeholder = { Text("শব্দ টাইপ করুন...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "অনুসন্ধান",
                    tint = primaryAccent
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotBlank()) {
                        val isFav = favoriteWords.contains(searchResult.normalizedQuery)
                        IconButton(
                            onClick = {
                                val added = manager.toggleFavoriteWord(searchQuery)
                                feedbackBannerMessage = if (added) {
                                    "❤️ '${searchResult.normalizedQuery}' পছন্দের তালিকায় যুক্ত হয়েছে"
                                } else {
                                    "পছন্দের তালিকা থেকে সরানো হয়েছে"
                                }
                            },
                            modifier = Modifier.testTag("chando_toggle_fav_query_btn")
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "পছন্দের শব্দে রাখুন",
                                tint = if (isFav) roseAccent else textSecondary
                            )
                        }
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("chando_search_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "মুছুন",
                                tint = textSecondary
                            )
                        }
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(
                focusedAccentColor = primaryAccent,
                containerColor = cardBg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chando_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Word Chips Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chando_quick_suggestions_row")
        ) {
            items(ChandoSohayokManager.QUICK_SUGGESTION_WORDS) { sampleWord ->
                val isSelected = searchResult.normalizedQuery == sampleWord
                AssistChip(
                    onClick = {
                        searchQuery = sampleWord
                        manager.addRecentSearch(sampleWord)
                    },
                    label = {
                        Text(
                            text = sampleWord,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) primaryAccent else textSecondary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (isSelected) primaryAccent.copy(alpha = 0.16f) else cardBg
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) primaryAccent else borderSubtle
                    ),
                    modifier = Modifier.testTag("chando_quick_word_$sampleWord")
                )
            }
        }

        // Feedback Banner (Copy / Insert confirmation)
        AnimatedVisibility(
            visible = feedbackBannerMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            feedbackBannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = emeraldAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("chando_feedback_banner")
                ) {
                    Text(
                        text = msg,
                        color = textPrimary,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Phonetic & Meter Info Bar when query is non-empty
        if (searchResult.normalizedQuery.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chando_word_meta_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append("শব্দ: ${searchResult.normalizedQuery}")
                                if (searchResult.meaning.isNotBlank()) {
                                    append(" • অর্থ: ${searchResult.meaning}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "আনুমানিক মাত্রা: ${searchResult.estimatedMatra} • ধ্বনি-কী: '${searchResult.phoneticSignature}'",
                            style = MaterialTheme.typography.labelSmall,
                            color = goldAccent
                        )
                    }
                    TextButton(
                        onClick = { triggerInsert(searchResult.normalizedQuery) },
                        modifier = Modifier.testTag("chando_insert_current_query_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("এডিটরে যোগ", color = primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4 Tabs: অন্ত্যমিল | সমার্থক শব্দ | বিপরীতার্থক শব্দ | প্রিয় ও সাম্প্রতিক
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = cardBg,
            contentColor = primaryAccent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            ChandoTab.entries.forEachIndexed { idx, tab ->
                val tag = when (tab) {
                    ChandoTab.RHYME -> "chando_tab_rhyme"
                    ChandoTab.SYNONYM -> "chando_tab_synonym"
                    ChandoTab.ANTONYM -> "chando_tab_antonym"
                    ChandoTab.SAVED -> "chando_tab_saved"
                }
                Tab(
                    selected = selectedTabIndex == idx,
                    onClick = { selectedTabIndex = idx },
                    modifier = Modifier.testTag(tag),
                    text = {
                        Text(
                            text = "${tab.iconEmoji} ${tab.titleBn}",
                            fontWeight = if (selectedTabIndex == idx) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTabIndex == idx) primaryAccent else textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Body Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
                .padding(bottom = 12.dp)
        ) {
            when (ChandoTab.entries[selectedTabIndex]) {
                ChandoTab.RHYME -> {
                    if (searchResult.normalizedQuery.isEmpty()) {
                        EmptyPromptStateCard(
                            message = "অন্ত্যমিল খুঁজতে উপরে যেকোনো বাংলা শব্দ লিখুন অথবা প্রস্তাবিত শব্দে ট্যাপ করুন।",
                            textSecondary = textSecondary,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else if (!searchResult.hasAnyRhymeResult) {
                        NoResultWithSuggestionsCard(
                            query = searchResult.normalizedQuery,
                            categoryLabel = "অন্ত্যমিল",
                            suggestions = searchResult.spellingSuggestions,
                            onSelectSuggestion = { searchQuery = it },
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            primaryAccent = primaryAccent,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else {
                        // 1. নিখুঁত অন্ত্যমিল
                        if (searchResult.exactRhymes.isNotEmpty()) {
                            WordCategorySection(
                                title = "১. নিখুঁত অন্ত্যমিল (${searchResult.exactRhymes.size})",
                                subtitle = "শেষের ধ্বনিগত ও স্বর-কারচিহ্নের শক্তিশালী মিল",
                                words = searchResult.exactRhymes,
                                accentColor = emeraldAccent,
                                chipBg = chipBg,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                borderSubtle = borderSubtle,
                                favoriteWords = favoriteWords,
                                sectionTag = "chando_section_exact_rhyme",
                                onCopyWord = triggerCopy,
                                onInsertWord = triggerInsert,
                                onToggleFavorite = { manager.toggleFavoriteWord(it) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // 2. কাছাকাছি অন্ত্যমিল
                        if (searchResult.nearRhymes.isNotEmpty()) {
                            WordCategorySection(
                                title = "২. কাছাকাছি অন্ত্যমিল (${searchResult.nearRhymes.size})",
                                subtitle = "উচ্চারণ বা শেষের ধ্বনিতে আংশিক মিল (কাছাকাছি মিল)",
                                words = searchResult.nearRhymes,
                                accentColor = goldAccent,
                                chipBg = chipBg,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                borderSubtle = borderSubtle,
                                favoriteWords = favoriteWords,
                                sectionTag = "chando_section_near_rhyme",
                                onCopyWord = triggerCopy,
                                onInsertWord = triggerInsert,
                                onToggleFavorite = { manager.toggleFavoriteWord(it) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // 3. কবিতায় ব্যবহারযোগ্য শব্দ
                        if (searchResult.poeticWords.isNotEmpty()) {
                            WordCategorySection(
                                title = "৩. কবিতায় ব্যবহারযোগ্য শব্দ (${searchResult.poeticWords.size})",
                                subtitle = "এই ভাব ও আবহের সঙ্গে প্রাসঙ্গিক কাব্যিক শব্দ",
                                words = searchResult.poeticWords,
                                accentColor = primaryAccent,
                                chipBg = chipBg,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                borderSubtle = borderSubtle,
                                favoriteWords = favoriteWords,
                                sectionTag = "chando_section_poetic_words",
                                onCopyWord = triggerCopy,
                                onInsertWord = triggerInsert,
                                onToggleFavorite = { manager.toggleFavoriteWord(it) }
                            )
                        }
                    }
                }

                ChandoTab.SYNONYM -> {
                    if (searchResult.normalizedQuery.isEmpty()) {
                        EmptyPromptStateCard(
                            message = "সমার্থক শব্দ খুঁজতে উপরে একটি বাংলা শব্দ লিখুন (যেমন: আকাশ, জল, সূর্য, চাঁদ)।",
                            textSecondary = textSecondary,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else if (!searchResult.hasAnySynonymResult) {
                        NoResultWithSuggestionsCard(
                            query = searchResult.normalizedQuery,
                            categoryLabel = "সমার্থক শব্দ",
                            suggestions = searchResult.spellingSuggestions,
                            onSelectSuggestion = { searchQuery = it },
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            primaryAccent = primaryAccent,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else {
                        WordCategorySection(
                            title = "📖 '${searchResult.normalizedQuery}'-এর সমার্থক শব্দ (${searchResult.synonyms.size})",
                            subtitle = "অর্থ ও কাব্যিক প্রাসঙ্গিকতা অনুযায়ী যাচাইকৃত প্রতিশব্দ",
                            words = searchResult.synonyms,
                            accentColor = primaryAccent,
                            chipBg = chipBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            borderSubtle = borderSubtle,
                            favoriteWords = favoriteWords,
                            sectionTag = "chando_section_synonyms",
                            onCopyWord = triggerCopy,
                            onInsertWord = triggerInsert,
                            onToggleFavorite = { manager.toggleFavoriteWord(it) }
                        )
                    }
                }

                ChandoTab.ANTONYM -> {
                    if (searchResult.normalizedQuery.isEmpty()) {
                        EmptyPromptStateCard(
                            message = "বিপরীতার্থক শব্দ খুঁজতে উপরে একটি বাংলা শব্দ লিখুন (যেমন: আলো, সুখ, দিন, আশা, সত্য)।",
                            textSecondary = textSecondary,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else if (!searchResult.hasAnyAntonymResult) {
                        NoResultWithSuggestionsCard(
                            query = searchResult.normalizedQuery,
                            categoryLabel = "বিপরীতার্থক শব্দ",
                            suggestions = searchResult.spellingSuggestions,
                            onSelectSuggestion = { searchQuery = it },
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            primaryAccent = primaryAccent,
                            cardBg = cardBg,
                            borderSubtle = borderSubtle
                        )
                    } else {
                        WordCategorySection(
                            title = "⚖️ '${searchResult.normalizedQuery}'-এর বিপরীতার্থক শব্দ (${searchResult.antonyms.size})",
                            subtitle = "প্রচলিত ও যাচাইকৃত বিপরীত অর্থবোধক শব্দ",
                            words = searchResult.antonyms,
                            accentColor = roseAccent,
                            chipBg = chipBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            borderSubtle = borderSubtle,
                            favoriteWords = favoriteWords,
                            sectionTag = "chando_section_antonyms",
                            onCopyWord = triggerCopy,
                            onInsertWord = triggerInsert,
                            onToggleFavorite = { manager.toggleFavoriteWord(it) }
                        )
                    }
                }

                ChandoTab.SAVED -> {
                    // Favorites Section
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chando_section_favorites")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "❤️ পছন্দের শব্দ (${favoriteWords.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = roseAccent
                                )
                                if (favoriteWords.isNotEmpty()) {
                                    TextButton(
                                        onClick = { manager.clearFavoriteWords() },
                                        modifier = Modifier.testTag("chando_clear_favorites_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            tint = roseAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("সব মুছুন", color = roseAccent, fontSize = 12.sp)
                                    }
                                }
                            }
                            if (favoriteWords.isEmpty()) {
                                Text(
                                    text = "এখনো কোনো পছন্দের শব্দ সংরক্ষণ করা হয়নি। যেকোনো শব্দের পাশের ❤️ আইকনে ট্যাপ করে সংরক্ষণ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    favoriteWords.forEach { favWord ->
                                        WordActionChip(
                                            word = favWord,
                                            accentColor = roseAccent,
                                            chipBg = chipBg,
                                            textPrimary = textPrimary,
                                            borderSubtle = borderSubtle,
                                            isFavorite = true,
                                            onSelectWord = {
                                                searchQuery = favWord
                                                selectedTabIndex = 0
                                            },
                                            onCopyWord = { triggerCopy(favWord) },
                                            onInsertWord = { triggerInsert(favWord) },
                                            onToggleFavorite = { manager.toggleFavoriteWord(favWord) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Recent Searches Section
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chando_section_recent")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "সাম্প্রতিক অনুসন্ধান (${recentSearches.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = goldAccent
                                    )
                                }
                                if (recentSearches.isNotEmpty()) {
                                    TextButton(
                                        onClick = { manager.clearRecentSearches() },
                                        modifier = Modifier.testTag("chando_clear_recent_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            tint = goldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("তালিকা মুছুন", color = goldAccent, fontSize = 12.sp)
                                    }
                                }
                            }
                            if (recentSearches.isEmpty()) {
                                Text(
                                    text = "সাম্প্রতিক অনুসন্ধানের তালিকা খালি।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    recentSearches.forEach { recentWord ->
                                        AssistChip(
                                            onClick = {
                                                searchQuery = recentWord
                                                selectedTabIndex = 0
                                            },
                                            label = {
                                                Text(
                                                    text = recentWord,
                                                    color = textPrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(containerColor = chipBg),
                                            border = BorderStroke(1.dp, borderSubtle),
                                            modifier = Modifier.testTag("chando_recent_item_$recentWord")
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordCategorySection(
    title: String,
    subtitle: String,
    words: List<String>,
    accentColor: Color,
    chipBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderSubtle: Color,
    favoriteWords: List<String>,
    sectionTag: String,
    onCopyWord: (String) -> Unit,
    onInsertWord: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = chipBg.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(sectionTag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                words.forEach { word ->
                    WordActionChip(
                        word = word,
                        accentColor = accentColor,
                        chipBg = chipBg,
                        textPrimary = textPrimary,
                        borderSubtle = borderSubtle,
                        isFavorite = favoriteWords.contains(word),
                        onSelectWord = { onInsertWord(word) },
                        onCopyWord = { onCopyWord(word) },
                        onInsertWord = { onInsertWord(word) },
                        onToggleFavorite = { onToggleFavorite(word) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WordActionChip(
    word: String,
    accentColor: Color,
    chipBg: Color,
    textPrimary: Color,
    borderSubtle: Color,
    isFavorite: Boolean,
    onSelectWord: () -> Unit,
    onCopyWord: () -> Unit,
    onInsertWord: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = chipBg,
        border = BorderStroke(1.dp, borderSubtle),
        modifier = Modifier.testTag("chando_word_chip_$word")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = word,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = textPrimary,
                modifier = Modifier
                    .clickable { onSelectWord() }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            // Insert into Editor button
            IconButton(
                onClick = onInsertWord,
                modifier = Modifier
                    .size(30.dp)
                    .testTag("chando_insert_$word")
            ) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = "$word এডিটরে যোগ করুন",
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            // Copy button
            IconButton(
                onClick = onCopyWord,
                modifier = Modifier
                    .size(30.dp)
                    .testTag("chando_copy_$word")
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "$word কপি করুন",
                    tint = textPrimary.copy(alpha = 0.8f),
                    modifier = Modifier.size(15.dp)
                )
            }
            // Favorite toggle button
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("chando_fav_$word")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "$word প্রিয় তালিকায় রাখুন",
                    tint = if (isFavorite) Color(0xFFFB7185) else textPrimary.copy(alpha = 0.55f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyPromptStateCard(
    message: String,
    textSecondary: Color,
    cardBg: Color,
    borderSubtle: Color
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chando_empty_prompt_card")
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = textSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoResultWithSuggestionsCard(
    query: String,
    categoryLabel: String,
    suggestions: List<String>,
    onSelectSuggestion: (String) -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    primaryAccent: Color,
    cardBg: Color,
    borderSubtle: Color
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chando_empty_state_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "🔍 '$query' শব্দের জন্য অফলাইন শব্দভাণ্ডারে সরাসরি কোনো $categoryLabel পাওয়া যায়নি।",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textPrimary
            )
            if (suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "বিকল্প বা কাছাকাছি শব্দের পরামর্শ:",
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { suggestion ->
                        AssistChip(
                            onClick = { onSelectSuggestion(suggestion) },
                            label = { Text(suggestion, color = textPrimary) },
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("chando_suggestion_$suggestion")
                        )
                    }
                }
            }
        }
    }
}
