package com.example.ui.widgets

import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.BackgroundColorSpan
import android.util.TypedValue
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.HighlightItem
import com.example.data.model.HighlightPaletteColor
import com.example.service.HighlightManager
import com.example.service.QuoteCardGenerator
import com.example.ui.theme.AppBengaliFontFamily
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.pureWhiteOutlinedTextFieldColors

/**
 * FEATURE 02 — HighlightableTextHelper.kt (Universal Literature Edition)
 *
 * Implements:
 * - Universal Text Selection & Highlight across ALL published poems, stories, classic literature & ebooks
 * - Bengali Unicode Grapheme Cluster Safety (`HighlightItem.snapToBengaliGraphemeBoundaries`) so
 *   Bengali conjuncts (যুক্তাক্ষর) and vowel signs (কার-চিহ্ন) are never broken
 * - Original Author Attribution preservation (`originalAuthorId`, `authorName`, `originalContentReference`)
 * - Custom Selection Menu:
 *   ১. হলুদ হাইলাইট (#FFF59D)
 *   ২. সবুজ হাইলাইট (#A5D6A7)
 *   ৩. গোলাপি হাইলাইট (#F48FB1)
 *   ৪. 📝 নোট লিখুন
 *   ৫. 📤 কোট কার্ড
 * - Automatic restoration of saved highlights for the active user UID on Reader reopen
 */
object HighlightableTextHelper {

    private const val MENU_ID_HIGHLIGHT_YELLOW = 9101
    private const val MENU_ID_HIGHLIGHT_GREEN = 9102
    private const val MENU_ID_HIGHLIGHT_PINK = 9103
    private const val MENU_ID_WRITE_NOTE = 9104
    private const val MENU_ID_QUOTE_CARD = 9105

    /**
     * মূল টেক্সট এবং সংরক্ষিত HighlightItem তালিকা থেকে SpannableStringBuilder তৈরি করে।
     * বাংলা যুক্তাক্ষর ও কার-চিহ্ন অক্ষত রেখে পরিষ্কার একক BackgroundColorSpan বসায়।
     */
    @JvmStatic
    fun buildHighlightedSpannable(
        fullText: String,
        savedHighlights: List<HighlightItem>
    ): SpannableStringBuilder {
        val builder = SpannableStringBuilder(fullText)
        if (fullText.isEmpty() || savedHighlights.isEmpty()) return builder

        savedHighlights.forEach { item ->
            val target = item.highlightedText.trim()
            if (target.isEmpty()) return@forEach

            val colorInt = HighlightPaletteColor.fromHex(item.colorHex).argbInt

            // ১. যদি সংরক্ষিত রেঞ্জ মিলে যায়, তবে বাংলা গ্রাফিম বাউন্ডারি বজায় রেখে স্প্যান বসানো হবে
            var applied = false
            if (item.startIndex >= 0 && item.endIndex <= fullText.length && item.startIndex < item.endIndex) {
                val (safeStart, safeEnd) = HighlightItem.snapToBengaliGraphemeBoundaries(
                    fullText,
                    item.startIndex,
                    item.endIndex
                )
                if (safeStart < safeEnd) {
                    val slice = fullText.substring(safeStart, safeEnd).trim()
                    if (slice == target || fullText.substring(item.startIndex, item.endIndex).trim() == target) {
                        applySingleBackgroundSpan(builder, safeStart, safeEnd, colorInt)
                        applied = true
                    }
                }
            }

            // ২. নতুবা সম্পূর্ণ লেখার ভেতর থেকে সাহিত্যাংশটির অবস্থান খুঁজে স্প্যান বসানো হবে
            if (!applied) {
                var searchFrom = 0
                while (searchFrom < fullText.length) {
                    val foundIdx = fullText.indexOf(target, searchFrom)
                    if (foundIdx < 0) break
                    val rawEndIdx = (foundIdx + target.length).coerceAtMost(fullText.length)
                    val (safeStart, safeEnd) = HighlightItem.snapToBengaliGraphemeBoundaries(
                        fullText,
                        foundIdx,
                        rawEndIdx
                    )
                    applySingleBackgroundSpan(builder, safeStart, safeEnd, colorInt)
                    searchFrom = safeEnd.coerceAtLeast(foundIdx + 1)
                }
            }
        }
        return builder
    }

    private fun applySingleBackgroundSpan(
        builder: SpannableStringBuilder,
        start: Int,
        end: Int,
        colorInt: Int
    ) {
        val existingSpans = builder.getSpans(start, end, BackgroundColorSpan::class.java)
        for (span in existingSpans) {
            builder.removeSpan(span)
        }
        builder.setSpan(
            BackgroundColorSpan(colorInt),
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
    }

    /**
     * যেকোনো Android TextView-তে অফলাইন হাইলাইট, নোট ও কোট কার্ড কাস্টম সিলেকশন মেনু যুক্ত করে।
     */
    @JvmStatic
    @JvmOverloads
    fun attachToTextView(
        textView: TextView,
        storyId: String,
        storyTitle: String,
        authorName: String = "",
        category: String = "কবিতা",
        fullContent: String,
        onOpenNoteDialog: (selectedText: String, start: Int, end: Int) -> Unit,
        onOpenQuoteDialog: (selectedText: String) -> Unit,
        onHighlightSaved: (HighlightItem) -> Unit = {},
        originalAuthorId: String = "",
        originalContentReference: String = ""
    ) {
        val context = textView.context
        val manager = HighlightManager.getInstance(context)

        textView.setTextIsSelectable(true)
        val currentHighlights = manager.getHighlightsByStoryId(storyId)
        textView.setText(
            buildHighlightedSpannable(fullContent, currentHighlights),
            TextView.BufferType.SPANNABLE
        )

        textView.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                if (menu == null) return true
                menu.add(0, MENU_ID_HIGHLIGHT_YELLOW, 1, "১. হলুদ হাইলাইট")
                menu.add(0, MENU_ID_HIGHLIGHT_GREEN, 2, "২. সবুজ হাইলাইট")
                menu.add(0, MENU_ID_HIGHLIGHT_PINK, 3, "৩. গোলাপি হাইলাইট")
                menu.add(0, MENU_ID_WRITE_NOTE, 4, "৪. 📝 নোট লিখুন")
                menu.add(0, MENU_ID_QUOTE_CARD, 5, "৫. 📤 কোট কার্ড")
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean = false

            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                val rawSeq = textView.text?.toString() ?: return false
                val rawStart = minOf(textView.selectionStart, textView.selectionEnd).coerceAtLeast(0)
                val rawEnd = maxOf(textView.selectionStart, textView.selectionEnd).coerceAtMost(rawSeq.length)
                if (rawStart >= rawEnd) return false

                val (selStart, selEnd) = HighlightItem.snapToBengaliGraphemeBoundaries(rawSeq, rawStart, rawEnd)
                if (selStart >= selEnd) return false

                val selectedText = rawSeq.substring(selStart, selEnd).trim()
                if (selectedText.isBlank()) return false

                when (item?.itemId) {
                    MENU_ID_HIGHLIGHT_YELLOW -> {
                        val saved = manager.saveHighlight(
                            storyId = storyId,
                            storyTitle = storyTitle,
                            category = category,
                            highlightedText = selectedText,
                            colorHex = HighlightPaletteColor.YELLOW.hex,
                            authorName = authorName,
                            startIndex = selStart,
                            endIndex = selEnd,
                            originalAuthorId = originalAuthorId,
                            originalContentReference = originalContentReference
                        )
                        refreshTextViewSpans(textView, fullContent, manager.getHighlightsByStoryId(storyId))
                        onHighlightSaved(saved)
                        Toast.makeText(context, "হলুদ হাইলাইট সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
                        mode?.finish()
                        return true
                    }
                    MENU_ID_HIGHLIGHT_GREEN -> {
                        val saved = manager.saveHighlight(
                            storyId = storyId,
                            storyTitle = storyTitle,
                            category = category,
                            highlightedText = selectedText,
                            colorHex = HighlightPaletteColor.GREEN.hex,
                            authorName = authorName,
                            startIndex = selStart,
                            endIndex = selEnd,
                            originalAuthorId = originalAuthorId,
                            originalContentReference = originalContentReference
                        )
                        refreshTextViewSpans(textView, fullContent, manager.getHighlightsByStoryId(storyId))
                        onHighlightSaved(saved)
                        Toast.makeText(context, "সবুজ হাইলাইট সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
                        mode?.finish()
                        return true
                    }
                    MENU_ID_HIGHLIGHT_PINK -> {
                        val saved = manager.saveHighlight(
                            storyId = storyId,
                            storyTitle = storyTitle,
                            category = category,
                            highlightedText = selectedText,
                            colorHex = HighlightPaletteColor.PINK.hex,
                            authorName = authorName,
                            startIndex = selStart,
                            endIndex = selEnd,
                            originalAuthorId = originalAuthorId,
                            originalContentReference = originalContentReference
                        )
                        refreshTextViewSpans(textView, fullContent, manager.getHighlightsByStoryId(storyId))
                        onHighlightSaved(saved)
                        Toast.makeText(context, "গোলাপি হাইলাইট সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
                        mode?.finish()
                        return true
                    }
                    MENU_ID_WRITE_NOTE -> {
                        mode?.finish()
                        onOpenNoteDialog(selectedText, selStart, selEnd)
                        return true
                    }
                    MENU_ID_QUOTE_CARD -> {
                        mode?.finish()
                        onOpenQuoteDialog(selectedText)
                        return true
                    }
                }
                return false
            }

            override fun onDestroyActionMode(mode: ActionMode?) {}
        }
    }

    @JvmStatic
    fun refreshTextViewSpans(
        textView: TextView,
        fullContent: String,
        highlights: List<HighlightItem>
    ) {
        val updatedSpannable = buildHighlightedSpannable(fullContent, highlights)
        textView.setText(updatedSpannable, TextView.BufferType.SPANNABLE)
    }
}

/**
 * স্ক্রল মোডের জন্য Native Selectable & Highlightable TextView Composable Wrapper.
 * সব লেখকের প্রকাশিত কবিতা ও গল্পে সমানভাবে কাজ করে।
 */
@Composable
fun HighlightableSelectableReaderText(
    storyId: String,
    storyTitle: String,
    authorName: String,
    category: String,
    content: String,
    fontSizeSp: Float,
    textColor: Color,
    onOpenArchive: () -> Unit = {},
    originalAuthorId: String = "",
    originalContentReference: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val highlightManager = remember(context) { HighlightManager.getInstance(context) }
    val allHighlights by highlightManager.highlightsFlow.collectAsState()
    val storyHighlights = remember(allHighlights, storyId) {
        allHighlights.filter { it.storyId == storyId }
    }

    var noteDialogTargetText by remember { mutableStateOf<String?>(null) }
    var noteDialogRange by remember { mutableStateOf(-1 to -1) }
    var editingHighlightItem by remember { mutableStateOf<HighlightItem?>(null) }
    var quotePreviewText by remember { mutableStateOf<String?>(null) }

    if (noteDialogTargetText != null || editingHighlightItem != null) {
        val targetText = editingHighlightItem?.highlightedText ?: noteDialogTargetText.orEmpty()
        val initialNote = editingHighlightItem?.personalNote.orEmpty()
        val initialColor = editingHighlightItem?.colorHex ?: HighlightPaletteColor.YELLOW.hex

        PersonalNoteEditorDialog(
            quotedText = targetText,
            initialNote = initialNote,
            initialColorHex = initialColor,
            onSave = { noteText, chosenColorHex ->
                val existing = editingHighlightItem
                if (existing != null) {
                    highlightManager.editHighlight(
                        highlightId = existing.id,
                        newColorHex = chosenColorHex,
                        newPersonalNote = noteText
                    )
                } else {
                    highlightManager.savePersonalNote(
                        storyId = storyId,
                        storyTitle = storyTitle,
                        category = category,
                        highlightedText = targetText,
                        noteText = noteText,
                        colorHex = chosenColorHex,
                        authorName = authorName,
                        startIndex = noteDialogRange.first,
                        endIndex = noteDialogRange.second,
                        originalAuthorId = originalAuthorId,
                        originalContentReference = originalContentReference
                    )
                }
                noteDialogTargetText = null
                editingHighlightItem = null
            },
            onDismiss = {
                noteDialogTargetText = null
                editingHighlightItem = null
            }
        )
    }

    if (quotePreviewText != null) {
        QuoteCardPreviewDialog(
            quoteText = quotePreviewText!!,
            storyTitle = storyTitle,
            authorName = authorName,
            category = category,
            storyId = storyId,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference,
            onDismiss = { quotePreviewText = null }
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("highlightable_reader_text_view"),
            factory = { ctx ->
                TextView(ctx).apply {
                    setLineSpacing(0f, 1.55f)
                    setTextIsSelectable(true)
                }
            },
            update = { tv ->
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                tv.setTextColor(textColor.toArgb())
                HighlightableTextHelper.attachToTextView(
                    textView = tv,
                    storyId = storyId,
                    storyTitle = storyTitle,
                    authorName = authorName,
                    category = category,
                    fullContent = content,
                    onOpenNoteDialog = { selText, start, end ->
                        val existing = storyHighlights.find { it.highlightedText.trim() == selText.trim() }
                        if (existing != null) {
                            editingHighlightItem = existing
                        } else {
                            noteDialogRange = start to end
                            noteDialogTargetText = selText
                        }
                    },
                    onOpenQuoteDialog = { selText ->
                        quotePreviewText = selText
                    },
                    originalAuthorId = originalAuthorId,
                    originalContentReference = originalContentReference
                )
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // এই লেখার সংরক্ষিত হাইলাইট ও দ্রুত অ্যাকশন প্যানেল
        StoryHighlightsInteractiveBar(
            storyId = storyId,
            storyTitle = storyTitle,
            authorName = authorName,
            category = category,
            fullContent = content,
            storyHighlights = storyHighlights,
            onEditHighlight = { editingHighlightItem = it },
            onShareQuote = { quotePreviewText = it.highlightedText },
            onDeleteHighlight = { highlightManager.deleteHighlight(it.id) },
            onOpenArchive = onOpenArchive,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference
        )
    }
}

/**
 * বই মোড এবং স্ক্রল মোড উভয় জায়গায় ব্যবহারযোগ্য ইন্টারেক্টিভ হাইলাইট, নোট ও কোট কার্ড টুলবার।
 * এটি লেখার যেকোনো লাইন/স্তবক নির্বাচন করে হলুদ/সবুজ/গোলাপি হাইলাইট, ব্যক্তিগত নোট ও কোট কার্ড তৈরি করতে দেয়।
 */
@Composable
fun StoryHighlightsInteractiveBar(
    storyId: String,
    storyTitle: String,
    authorName: String,
    category: String,
    fullContent: String,
    storyHighlights: List<HighlightItem>,
    onEditHighlight: (HighlightItem) -> Unit,
    onShareQuote: (HighlightItem) -> Unit,
    onDeleteHighlight: (HighlightItem) -> Unit,
    onOpenArchive: () -> Unit = {},
    originalAuthorId: String = "",
    originalContentReference: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val highlightManager = remember(context) { HighlightManager.getInstance(context) }

    var showLinePickerDialog by remember { mutableStateOf(false) }
    var linePickerNoteTarget by remember { mutableStateOf<String?>(null) }
    var linePickerQuoteTarget by remember { mutableStateOf<String?>(null) }

    if (showLinePickerDialog) {
        ParagraphHighlightPickerDialog(
            fullContent = fullContent,
            onHighlightSelected = { text, colorHex ->
                highlightManager.saveHighlight(
                    storyId = storyId,
                    storyTitle = storyTitle,
                    category = category,
                    highlightedText = text,
                    colorHex = colorHex,
                    authorName = authorName,
                    originalAuthorId = originalAuthorId,
                    originalContentReference = originalContentReference
                )
                showLinePickerDialog = false
            },
            onWriteNoteSelected = { text ->
                showLinePickerDialog = false
                linePickerNoteTarget = text
            },
            onQuoteCardSelected = { text ->
                showLinePickerDialog = false
                linePickerQuoteTarget = text
            },
            onDismiss = { showLinePickerDialog = false }
        )
    }

    if (linePickerNoteTarget != null) {
        PersonalNoteEditorDialog(
            quotedText = linePickerNoteTarget!!,
            initialNote = "",
            initialColorHex = HighlightPaletteColor.YELLOW.hex,
            onSave = { noteText, chosenColorHex ->
                highlightManager.savePersonalNote(
                    storyId = storyId,
                    storyTitle = storyTitle,
                    category = category,
                    highlightedText = linePickerNoteTarget!!,
                    noteText = noteText,
                    colorHex = chosenColorHex,
                    authorName = authorName,
                    originalAuthorId = originalAuthorId,
                    originalContentReference = originalContentReference
                )
                linePickerNoteTarget = null
            },
            onDismiss = { linePickerNoteTarget = null }
        )
    }

    if (linePickerQuoteTarget != null) {
        QuoteCardPreviewDialog(
            quoteText = linePickerQuoteTarget!!,
            storyTitle = storyTitle,
            authorName = authorName,
            category = category,
            storyId = storyId,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference,
            onDismiss = { linePickerQuoteTarget = null }
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reader_highlight_toolbar_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.40f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ হাইলাইট, ব্যক্তিগত নোট ও কোট কার্ড",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppBengaliFontFamily
                        ),
                        color = OfficialColorPurple
                    )
                    Text(
                        text = "লেখার ওপর চেপে ধরে বা নিচের বাটনে ট্যাপ করে প্রিয় লাইন সংরক্ষণ করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = PremiumSecondaryText
                    )
                }

                OutlinedButton(
                    onClick = { showLinePickerDialog = true },
                    border = BorderStroke(1.dp, OfficialColorPurple),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("open_line_highlight_picker_btn")
                ) {
                    Text(
                        text = "🖍️ লাইন বাছুন",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorPurple
                    )
                }
            }

            if (storyHighlights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = PremiumCardBorder)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "এই লেখায় আপনার ব্যক্তিগত সংরক্ষিত অংশ (${storyHighlights.size}টি)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack
                    )
                    if (onOpenArchive != {}) {
                        Text(
                            text = "সংগ্রহশালা দেখুন →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorSkyBlue,
                            modifier = Modifier
                                .clickable { onOpenArchive() }
                                .testTag("reader_goto_archive_link")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                storyHighlights.forEach { hItem ->
                    val swatchColor = Color(HighlightPaletteColor.fromHex(hItem.colorHex).argbInt)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = OfficialColorPureWhite,
                        border = BorderStroke(1.dp, PremiumCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, OfficialColorBlack.copy(alpha = 0.25f), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "“${hItem.highlightedText}”",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = OfficialColorBlack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(swatchColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            if (hItem.personalNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "📝 নোট: ${hItem.personalNote}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = AppBengaliFontFamily
                                    ),
                                    color = OfficialColorPurple
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📝 নোট সম্পাদনা",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorPurple,
                                    modifier = Modifier
                                        .clickable { onEditHighlight(hItem) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Text(
                                    text = "📤 কোট কার্ড",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorSkyBlue,
                                    modifier = Modifier
                                        .clickable { onShareQuote(hItem) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Text(
                                    text = "🗑️ মুছুন",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorRed,
                                    modifier = Modifier
                                        .clickable { onDeleteHighlight(hItem) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ৩. Personal Notes Editor Dialog (হাইলাইট রঙ নির্বাচন ও ব্যক্তিগত নোট সংরক্ষণ/সম্পাদনা)
 */
@Composable
fun PersonalNoteEditorDialog(
    quotedText: String,
    initialNote: String,
    initialColorHex: String = HighlightPaletteColor.YELLOW.hex,
    onSave: (noteText: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteInput by remember(initialNote) { mutableStateOf(initialNote) }
    var selectedColor by remember(initialColorHex) {
        mutableStateOf(HighlightPaletteColor.fromHex(initialColorHex))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OfficialColorPureWhite,
        titleContentColor = OfficialColorBlack,
        textContentColor = OfficialColorBlack,
        title = {
            Text(
                text = "📝 ব্যক্তিগত নোট ও হাইলাইট",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppBengaliFontFamily
                ),
                color = OfficialColorPurple
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(selectedColor.argbInt).copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“$quotedText”",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AppBengaliFontFamily
                        ),
                        color = OfficialColorBlack,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "হাইলাইট রঙ নির্বাচন করুন:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorBlack
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightPaletteColor.entries.forEach { option ->
                        val isSelected = selectedColor == option
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(option.argbInt),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) OfficialColorBlack else PremiumCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedColor = option }
                                .testTag("note_dialog_color_${option.name.lowercase()}")
                        ) {
                            Text(
                                text = option.labelBn.replace(" হাইলাইট", ""),
                                modifier = Modifier.padding(vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorBlack,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("আপনার অনুভূতি বা ব্যক্তিগত নোট লিখুন...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .testTag("personal_note_input_field"),
                    colors = pureWhiteOutlinedTextFieldColors(
                        focusedAccentColor = OfficialColorPurple
                    ),
                    maxLines = 6
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteInput.trim(), selectedColor.hex) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OfficialColorPurple,
                    contentColor = OfficialColorPureWhite
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_personal_note_btn")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, PremiumCardBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("বাতিল", color = PremiumSecondaryText)
            }
        }
    )
}

/**
 * ৪. Quote Card Preview & Share Dialog (সর্বদা Original Author Attribution সহ)
 */
@Composable
fun QuoteCardPreviewDialog(
    quoteText: String,
    storyTitle: String,
    authorName: String,
    category: String,
    highlightColorHex: String = "#FFF59D",
    dateBengali: String = "",
    storyId: String = "",
    originalAuthorId: String = "",
    originalContentReference: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap = remember(quoteText, storyTitle, authorName, category, highlightColorHex) {
        QuoteCardGenerator.generateQuoteCardBitmap(
            context = context,
            quoteText = quoteText,
            storyTitle = storyTitle,
            authorName = authorName,
            category = category,
            highlightColorHex = highlightColorHex,
            dateBengali = dateBengali
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OfficialColorPureWhite,
        titleContentColor = OfficialColorBlack,
        textContentColor = OfficialColorBlack,
        title = {
            Column {
                Text(
                    text = "📤 সাহিত্য কোট কার্ড প্রিভিউ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppBengaliFontFamily
                    ),
                    color = OfficialColorSkyBlue
                )
                Text(
                    text = "মূল লেখক: ${QuoteCardGenerator.formatOriginalAuthorAttribution(authorName)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PremiumSecondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "সাহিত্য কোট কার্ড প্রিভিউ",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, PremiumCardBorder, RoundedCornerShape(12.dp))
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    QuoteCardGenerator.shareQuoteCard(
                        context = context,
                        quoteText = quoteText,
                        storyTitle = storyTitle,
                        authorName = authorName,
                        category = category,
                        highlightColorHex = highlightColorHex,
                        dateBengali = dateBengali,
                        storyId = storyId,
                        originalAuthorId = originalAuthorId,
                        originalContentReference = originalContentReference
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OfficialColorSkyBlue,
                    contentColor = OfficialColorPureWhite
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("share_quote_card_confirm_btn")
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("শেয়ার করুন")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, PremiumCardBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("বন্ধ করুন", color = PremiumSecondaryText)
            }
        }
    )
}

/**
 * ৫. বই মোড বা দ্রুত লাইন নির্বাচনের জন্য Paragraph / Line Highlight Picker Dialog
 */
@Composable
private fun ParagraphHighlightPickerDialog(
    fullContent: String,
    onHighlightSelected: (text: String, colorHex: String) -> Unit,
    onWriteNoteSelected: (text: String) -> Unit,
    onQuoteCardSelected: (text: String) -> Unit,
    onDismiss: () -> Unit
) {
    val segments = remember(fullContent) {
        fullContent.lines()
            .map { it.trim() }
            .filter { it.length >= 4 }
            .ifEmpty { listOf(fullContent.trim()) }
    }
    var selectedSegment by remember(segments) { mutableStateOf(segments.firstOrNull().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OfficialColorPureWhite,
        titleContentColor = OfficialColorBlack,
        textContentColor = OfficialColorBlack,
        title = {
            Text(
                text = "🖍️ প্রিয় লাইন বা অনুচ্ছেদ নির্বাচন করুন",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppBengaliFontFamily
                ),
                color = OfficialColorPurple
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "যে লাইনটি হাইলাইট, নোট বা কোট কার্ড করতে চান সেটিতে ট্যাপ করুন:",
                    style = MaterialTheme.typography.labelSmall,
                    color = PremiumSecondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .border(1.dp, PremiumCardBorder, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    segments.forEachIndexed { idx, line ->
                        val isChosen = selectedSegment == line
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) Color(0xFFFFF59D) else OfficialColorPureWhite,
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) OfficialColorPurple else PremiumCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSegment = line }
                                .testTag("picker_line_$idx")
                        ) {
                            Text(
                                text = line,
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = AppBengaliFontFamily,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = OfficialColorBlack
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ৫টি অ্যাকশন বাটন (১. হলুদ, ২. সবুজ, ৩. গোলাপি, ৪. নোট, ৫. কোট কার্ড)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(HighlightPaletteColor.YELLOW.argbInt),
                        border = BorderStroke(1.dp, OfficialColorBlack),
                        modifier = Modifier
                            .clickable(enabled = selectedSegment.isNotBlank()) {
                                onHighlightSelected(selectedSegment, HighlightPaletteColor.YELLOW.hex)
                            }
                            .testTag("action_highlight_yellow_btn")
                    ) {
                        Text(
                            text = "১. হলুদ হাইলাইট",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(HighlightPaletteColor.GREEN.argbInt),
                        border = BorderStroke(1.dp, OfficialColorBlack),
                        modifier = Modifier
                            .clickable(enabled = selectedSegment.isNotBlank()) {
                                onHighlightSelected(selectedSegment, HighlightPaletteColor.GREEN.hex)
                            }
                            .testTag("action_highlight_green_btn")
                    ) {
                        Text(
                            text = "২. সবুজ হাইলাইট",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(HighlightPaletteColor.PINK.argbInt),
                        border = BorderStroke(1.dp, OfficialColorBlack),
                        modifier = Modifier
                            .clickable(enabled = selectedSegment.isNotBlank()) {
                                onHighlightSelected(selectedSegment, HighlightPaletteColor.PINK.hex)
                            }
                            .testTag("action_highlight_pink_btn")
                    ) {
                        Text(
                            text = "৩. গোলাপি হাইলাইট",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onWriteNoteSelected(selectedSegment) },
                        enabled = selectedSegment.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OfficialColorPurple,
                            contentColor = OfficialColorPureWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_write_note_btn")
                    ) {
                        Text("৪. 📝 নোট লিখুন", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    Button(
                        onClick = { onQuoteCardSelected(selectedSegment) },
                        enabled = selectedSegment.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OfficialColorSkyBlue,
                            contentColor = OfficialColorPureWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_quote_card_btn")
                    ) {
                        Text("৫. 📤 কোট কার্ড", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, PremiumCardBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("বন্ধ করুন", color = PremiumSecondaryText)
            }
        }
    )
}

/**
 * বই মোড (Page-Turn Mode)-এর জন্য স্বয়ংসম্পূর্ণ হাইলাইট, নোট ও কোট কার্ড প্যানেল।
 */
@Composable
fun BookModeHighlightsPanel(
    storyId: String,
    storyTitle: String,
    authorName: String,
    category: String,
    fullContent: String,
    onOpenArchive: () -> Unit = {},
    originalAuthorId: String = "",
    originalContentReference: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val highlightManager = remember(context) { HighlightManager.getInstance(context) }
    val allHighlights by highlightManager.highlightsFlow.collectAsState()
    val storyHighlights = remember(allHighlights, storyId) {
        allHighlights.filter { it.storyId == storyId }
    }

    var editingHighlightItem by remember { mutableStateOf<HighlightItem?>(null) }
    var quotePreviewText by remember { mutableStateOf<String?>(null) }

    if (editingHighlightItem != null) {
        val existing = editingHighlightItem!!
        PersonalNoteEditorDialog(
            quotedText = existing.highlightedText,
            initialNote = existing.personalNote,
            initialColorHex = existing.colorHex,
            onSave = { noteText, chosenColorHex ->
                highlightManager.editHighlight(
                    highlightId = existing.id,
                    newColorHex = chosenColorHex,
                    newPersonalNote = noteText
                )
                editingHighlightItem = null
            },
            onDismiss = { editingHighlightItem = null }
        )
    }

    if (quotePreviewText != null) {
        QuoteCardPreviewDialog(
            quoteText = quotePreviewText!!,
            storyTitle = storyTitle,
            authorName = authorName,
            category = category,
            storyId = storyId,
            originalAuthorId = originalAuthorId,
            originalContentReference = originalContentReference,
            onDismiss = { quotePreviewText = null }
        )
    }

    StoryHighlightsInteractiveBar(
        storyId = storyId,
        storyTitle = storyTitle,
        authorName = authorName,
        category = category,
        fullContent = fullContent,
        storyHighlights = storyHighlights,
        onEditHighlight = { editingHighlightItem = it },
        onShareQuote = { quotePreviewText = it.highlightedText },
        onDeleteHighlight = { highlightManager.deleteHighlight(it.id) },
        onOpenArchive = onOpenArchive,
        originalAuthorId = originalAuthorId,
        originalContentReference = originalContentReference,
        modifier = modifier
    )
}
