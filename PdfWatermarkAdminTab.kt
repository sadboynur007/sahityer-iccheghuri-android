package com.example.ui.screens.admin

import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PdfPageSection
import com.example.data.model.PdfWatermarkPreset
import com.example.data.model.PdfWatermarkSettings
import com.example.data.model.PremiumWatermarkPolicy
import com.example.data.model.User
import com.example.data.model.WatermarkFontStyle
import com.example.data.model.WatermarkPosition
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatPurple
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.BengaliFont
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfWatermarkAdminTab(
    viewModel: MainViewModel,
    onOpenPdfBuilder: () -> Unit = {}
) {
    AdminPureWhiteTheme(accentColor = AdminCatPurple) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val savedSettings by viewModel.pdfWatermarkSettings.collectAsState()

    var draft by remember(savedSettings) { mutableStateOf(savedSettings) }
    var customHexInput by remember(savedSettings.colorHex) { mutableStateOf(savedSettings.colorHex) }
    var previewAsPremium by remember { mutableStateOf(false) }
    var previewSection by remember { mutableStateOf(PdfPageSection.BODY) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(savedSettings) {
        draft = savedSettings
        customHexInput = savedSettings.colorHex
    }

    if (currentUser?.isAdminUser() != true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminWhiteBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = AdminCatRed,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত অ্যাডমিন এই সেটিংস পরিবর্তন করতে পারবেন।",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatRed
                )
            }
        }
        return@AdminPureWhiteTheme
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminWhiteBg)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("pdf_watermark_admin_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = AdminCatPurple,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "💧 স্মার্ট PDF বুক ও ওয়াটারমার্ক নিয়ন্ত্রণ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatPurple
                            )
                            Text(
                                text = "A5 পোর্ট্রেট PDF বইয়ের জলছাপ, বাংলা ফন্ট ও প্রিমিয়াম পলিসি",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }
                    }

                    Button(
                        onClick = onOpenPdfBuilder,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCatPurple, contentColor = Color.White),
                        modifier = Modifier.testTag("admin_open_pdf_builder_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF বুক বিল্ডার")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = AdminWhiteBg,
                    border = BorderStroke(1.dp, AdminBorderLight),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = AdminCatPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "১০০% লোকাল স্টোরেজ (SharedPreferences): কোনো Firebase Read/Write বা ক্লাউড খরচ নেই। এই সেটিংস বর্তমান ডিভাইসে তৈরি সব PDF বইয়ে তাৎক্ষণিকভাবে প্রযোজ্য হবে।",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }
                }
            }
        }

        // Live A5 Preview Card (Free vs. Premium Comparison)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "👁️ লাইভ A5 পৃষ্ঠা প্রিভিউ (Free বনাম Premium তুলনা)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Mode Switch: Free vs Premium
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !previewAsPremium,
                        onClick = { previewAsPremium = false },
                        label = { Text("ফ্রি সদস্য ভিউ (বাধ্যতামূলক জলছাপ)") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("watermark_preview_free_chip")
                    )
                    FilterChip(
                        selected = previewAsPremium,
                        onClick = { previewAsPremium = true },
                        label = { Text("প্রিমিয়াম সদস্য ভিউ") },
                        leadingIcon = {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("watermark_preview_premium_chip")
                    )
                }

                // Page Section Switch: Body / TOC / Cover
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        PdfPageSection.BODY to "মূল পৃষ্ঠা (Body)",
                        PdfPageSection.TOC to "সূচিপত্র (TOC)",
                        PdfPageSection.COVER to "প্রচ্ছদ (Cover)"
                    ).forEach { (section, label) ->
                        FilterChip(
                            selected = previewSection == section,
                            onClick = { previewSection = section },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Simulated A5 Page Canvas (420:595 aspect ratio)
                val sampleAuthor = currentUser?.name?.takeIf { it.isNotBlank() } ?: "রবীন্দ্রনাথ ঠাকুর"
                val sampleBook = "নির্বাচিত কবিতা সংকলন"
                val effectivePreviewConfig = remember(draft, previewAsPremium, previewSection, sampleAuthor, sampleBook) {
                    draft.resolveEffectiveConfigForPage(
                        section = previewSection,
                        isPaidPremiumOrAdmin = previewAsPremium,
                        authorName = sampleAuthor,
                        bookTitle = sampleBook
                    )
                }
                val selectedFontEnum = remember(draft.fontId) { BengaliFont.fromId(draft.fontId) }
                val previewTypeface = remember(selectedFontEnum, draft.fontStyle) {
                    viewModel.repository.pdfBookWatermarkManager.loadTypeface(
                        selectedFontEnum,
                        draft.fontStyle.androidTypefaceStyle
                    )
                }
                val bodyTypeface = remember(selectedFontEnum) {
                    viewModel.repository.pdfBookWatermarkManager.loadTypeface(selectedFontEnum, Typeface.NORMAL)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(420f / 595f)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .testTag("watermark_live_preview_canvas")
                    ) {
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        val w = size.width
                        val h = size.height
                        val scale = w / 420f

                        // Paper fill
                        val bgPaint = Paint().apply {
                            color = if (previewSection == PdfPageSection.COVER) {
                                android.graphics.Color.parseColor("#143325")
                            } else {
                                android.graphics.Color.parseColor("#FFFDF9")
                            }
                            style = Paint.Style.FILL
                        }
                        nativeCanvas.drawRect(0f, 0f, w, h, bgPaint)

                        if (draft.showPageBorder && previewSection != PdfPageSection.COVER) {
                            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#D7CCC8")
                                style = Paint.Style.STROKE
                                strokeWidth = 1.2f * scale
                            }
                            nativeCanvas.drawRect(18f * scale, 18f * scale, w - 18f * scale, h - 18f * scale, borderPaint)
                        }

                        // Sample literary content on the preview page
                        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
                            textSize = 15f * scale
                            color = if (previewSection == PdfPageSection.COVER) {
                                android.graphics.Color.parseColor("#FFD54F")
                            } else {
                                android.graphics.Color.parseColor("#1B5E20")
                            }
                            textAlign = Paint.Align.CENTER
                        }
                        val sampleBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = bodyTypeface
                            textSize = 10.5f * scale
                            color = if (previewSection == PdfPageSection.COVER) {
                                android.graphics.Color.WHITE
                            } else {
                                android.graphics.Color.parseColor("#263238")
                            }
                        }

                        when (previewSection) {
                            PdfPageSection.COVER -> {
                                nativeCanvas.drawText("✦ সাহিত্যের ইচ্ছেঘুড়ি ✦", w / 2f, 95f * scale, headingPaint)
                                nativeCanvas.drawText(sampleBook, w / 2f, 220f * scale, headingPaint)
                                val authorPaint = TextPaint(sampleBodyPaint).apply {
                                    textAlign = Paint.Align.CENTER
                                }
                                nativeCanvas.drawText("লেখক: $sampleAuthor", w / 2f, 260f * scale, authorPaint)
                            }
                            PdfPageSection.TOC -> {
                                nativeCanvas.drawText("সূচিপত্র", w / 2f, 64f * scale, headingPaint)
                                val items = listOf(
                                    "১. আকাশ ভরা সূর্য তারা ........ পৃ. ৫",
                                    "২. নির্ঝরের স্বপ্নভঙ্গ .............. পৃ. ৭",
                                    "৩. সোনার তরী .................... পৃ. ১০",
                                    "৪. বিদ্রোহী ......................... পৃ. ১৩"
                                )
                                var y = 115f * scale
                                items.forEach { row ->
                                    nativeCanvas.drawText(row, 42f * scale, y, sampleBodyPaint)
                                    y += 28f * scale
                                }
                            }
                            else -> {
                                nativeCanvas.drawText("অধ্যায় ১ • নির্ঝরের স্বপ্নভঙ্গ", w / 2f, 68f * scale, headingPaint)
                                val poemLines = listOf(
                                    "আজি এ প্রভাতে রবির কর",
                                    "কেমনে পশিল প্রাণের পর,",
                                    "কেমনে পশিল গুহার আঁধারে",
                                    "প্রভাতপাখির গান!",
                                    "না জানি কেন রে এত দিন পরে",
                                    "জাগিয়া উঠিল প্রাণ।",
                                    "",
                                    "জাগিয়া উঠেছে প্রাণ,",
                                    "ওরে উথলি উঠেছে বারি,",
                                    "ওরে প্রাণের বাসনা প্রাণের আবেগ",
                                    "রুধিয়া রাখিতে নারি।"
                                )
                                var y = 118f * scale
                                poemLines.forEach { line ->
                                    if (line.isNotBlank()) {
                                        nativeCanvas.drawText(line, 44f * scale, y, sampleBodyPaint)
                                    }
                                    y += 22f * scale
                                }
                            }
                        }

                        // Footer
                        if (previewSection != PdfPageSection.COVER) {
                            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                typeface = bodyTypeface
                                textSize = 8.5f * scale
                                color = android.graphics.Color.parseColor("#757575")
                            }
                            nativeCanvas.drawText(
                                "সাহিত্যের ইচ্ছেঘুড়ি • পৃষ্ঠা ${User.toBengaliDigits(5)}",
                                36f * scale,
                                h - 24f * scale,
                                footerPaint
                            )
                        }

                        // Draw actual Watermark using the unified renderer
                        if (effectivePreviewConfig != null) {
                            viewModel.repository.pdfBookWatermarkManager.drawWatermarkOnCanvas(
                                canvas = nativeCanvas,
                                pageWidth = w,
                                pageHeight = h,
                                config = effectivePreviewConfig,
                                typeface = previewTypeface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (effectivePreviewConfig != null) {
                        "✅ এই পৃষ্ঠায় ওয়াটারমার্ক সক্রিয় আছে: “${effectivePreviewConfig.primaryText}”"
                    } else {
                        "✨ এই পৃষ্ঠায় কোনো ওয়াটারমার্ক নেই (প্রিমিয়াম ক্লিন ভিউ / স্কোপ বন্ধ)"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (effectivePreviewConfig != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
            }
        }

        // One-Tap Presets Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "⚡ এক-ক্লিক প্রিসেট (Quick Presets)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PdfWatermarkPreset.PRESETS.forEach { preset ->
                        AssistChip(
                            onClick = {
                                val updated = preset.applyTo(draft)
                                draft = updated
                                customHexInput = updated.colorHex
                            },
                            label = { Text(preset.titleBn) },
                            modifier = Modifier.testTag("watermark_preset_${preset.id}")
                        )
                    }
                }
            }
        }

        // Enable / Disable & Mandatory Free Policy Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সাধারণ ওয়াটারমার্ক সিস্টেম সক্রিয়",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Text(
                            text = "দ্রষ্টব্য: এটি বন্ধ করলেও ফ্রি প্ল্যানের সদস্যদের PDF-এ জলছাপ বাধ্যতামূলক থাকবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminSecondaryText
                        )
                    }
                    Switch(
                        checked = draft.isEnabled,
                        onCheckedChange = { draft = draft.copy(isEnabled = it) },
                        modifier = Modifier.testTag("watermark_enable_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = AdminBorderLight)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "👑 প্রিমিয়াম ও আজীবন সদস্যদের ওয়াটারমার্ক পলিসি",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                PremiumWatermarkPolicy.entries.forEach { policy ->
                    val selected = draft.premiumPolicy == policy
                    Surface(
                        onClick = { draft = draft.copy(premiumPolicy = policy) },
                        shape = RoundedCornerShape(10.dp),
                        color = AdminWhiteBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) AdminCatPurple else AdminBorderLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("premium_policy_${policy.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = policy.titleBn,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminPrimaryText
                                )
                                Text(
                                    text = policy.descriptionBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminSecondaryText
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = AdminCatPurple
                                )
                            }
                        }
                    }
                }
            }
        }

        // Watermark Text & Dynamic Tokens Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "✍️ ওয়াটারমার্কের লেখা ও ডায়নামিক টোকেন",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = draft.primaryText,
                    onValueChange = { draft = draft.copy(primaryText = it) },
                    label = { Text("মূল ওয়াটারমার্ক লেখা (ফাঁকা থাকলে ডিফল্ট প্রযোজ্য)") },
                    placeholder = { Text(PdfWatermarkSettings.DEFAULT_PRIMARY_TEXT) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watermark_primary_text_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = draft.secondaryText,
                    onValueChange = { draft = draft.copy(secondaryText = it) },
                    label = { Text("দ্বিতীয় লাইন / সাব-ওয়াটারমার্ক (ঐচ্ছিক)") },
                    placeholder = { Text(PdfWatermarkSettings.DEFAULT_SECONDARY_TEXT) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watermark_secondary_text_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "টোকেন যোগ করুন:",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdminSecondaryText
                    )
                    AssistChip(
                        onClick = {
                            draft = draft.copy(secondaryText = (draft.secondaryText + " {author}").trim())
                        },
                        label = { Text("+ {author} (লেখকের নাম)") }
                    )
                    AssistChip(
                        onClick = {
                            draft = draft.copy(secondaryText = (draft.secondaryText + " {book}").trim())
                        },
                        label = { Text("+ {book} (বইয়ের নাম)") }
                    )
                }
            }
        }

        // Typography: Font Family, Style, Size
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🔤 বাংলা ফন্ট, স্টাইল ও আকার",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "প্রজেক্টে যুক্ত প্রকৃত বাংলা ফন্ট নির্বাচন করুন:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                BengaliFont.entries.forEach { font ->
                    val isSel = draft.fontId == font.id
                    Surface(
                        onClick = { draft = draft.copy(fontId = font.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .testTag("watermark_font_${font.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = font.displayName,
                                fontFamily = font.asFontFamily(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            Text(
                                text = font.fontCategory,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ফন্ট স্টাইল (Normal / Bold / Italic):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WatermarkFontStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.fontStyle == style,
                            onClick = { draft = draft.copy(fontStyle = style) },
                            label = { Text(style.titleBn) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ফন্টের আকার (Font Size): ${User.toBengaliDigits(draft.fontSizePt.toLong())} pt",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = draft.fontSizePt.toFloat(),
                    onValueChange = {
                        draft = draft.copy(
                            fontSizePt = it.roundToInt().coerceIn(
                                PdfWatermarkSettings.MIN_FONT_SIZE_PT,
                                PdfWatermarkSettings.MAX_FONT_SIZE_PT
                            )
                        )
                    },
                    valueRange = PdfWatermarkSettings.MIN_FONT_SIZE_PT.toFloat()..PdfWatermarkSettings.MAX_FONT_SIZE_PT.toFloat(),
                    modifier = Modifier.testTag("watermark_font_size_slider")
                )
            }
        }

        // Color, Opacity, Position & Rotation
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🎨 রঙ, স্বচ্ছতা (Opacity), অবস্থান ও কোণ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PdfWatermarkSettings.COLOR_PRESETS.forEach { (hex, label) ->
                        val isSel = draft.colorHex.equals(hex, ignoreCase = true)
                        val parsedColor = remember(hex) {
                            Color(android.graphics.Color.parseColor(hex))
                        }
                        Surface(
                            onClick = {
                                draft = draft.copy(colorHex = hex)
                                customHexInput = hex
                            },
                            color = AdminWhiteBg,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) AdminCatPurple else AdminBorderLight
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = customHexInput,
                    onValueChange = { raw ->
                        customHexInput = raw
                        if (PdfWatermarkSettings.isValidHexColor(raw.trim())) {
                            draft = draft.copy(colorHex = PdfWatermarkSettings.normalizeHexColor(raw))
                        }
                    },
                    label = { Text("কাস্টম হেক্স রঙ (#RRGGBB)") },
                    placeholder = { Text("#1B5E20") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watermark_color_hex_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                val opacityPct = (draft.opacity * 100f).roundToInt()
                Text(
                    text = "জলছাপের স্বচ্ছতা (Opacity): ${User.toBengaliDigits(opacityPct.toLong())}%",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = draft.opacity,
                    onValueChange = {
                        draft = draft.copy(
                            opacity = it.coerceIn(
                                PdfWatermarkSettings.MIN_OPACITY,
                                PdfWatermarkSettings.MAX_OPACITY
                            )
                        )
                    },
                    valueRange = PdfWatermarkSettings.MIN_OPACITY..PdfWatermarkSettings.MAX_OPACITY,
                    modifier = Modifier.testTag("watermark_opacity_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ওয়াটারমার্কের অবস্থান (Position):",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminSecondaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WatermarkPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = draft.position == pos,
                            onClick = { draft = draft.copy(position = pos) },
                            label = { Text(pos.titleBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminCatPurple.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier.testTag("watermark_pos_${pos.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ঘূর্ণন কোণ (Rotation): ${draft.rotationDegrees.roundToInt()}°",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = draft.rotationDegrees,
                    onValueChange = {
                        draft = draft.copy(
                            rotationDegrees = it.coerceIn(
                                PdfWatermarkSettings.MIN_ROTATION_DEG,
                                PdfWatermarkSettings.MAX_ROTATION_DEG
                            )
                        )
                    },
                    valueRange = PdfWatermarkSettings.MIN_ROTATION_DEG..PdfWatermarkSettings.MAX_ROTATION_DEG,
                    modifier = Modifier.testTag("watermark_rotation_slider")
                )
            }
        }

        // Page Scope Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = adminWhiteCardColors(),
            border = adminWhiteCardBorder(),
            elevation = adminWhiteCardElevation(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📄 কোন কোন পৃষ্ঠায় ওয়াটারমার্ক বসবে (Page Scope)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatPurple
                )
                Spacer(modifier = Modifier.height(8.dp))

                ScopeSwitchRow(
                    title = "প্রচ্ছদ পৃষ্ঠায় (Cover Page)",
                    subtitle = "সাধারণত প্রচ্ছদ পরিষ্কার রাখার জন্য এটি বন্ধ রাখা হয়",
                    checked = draft.showOnCoverPage,
                    onCheckedChange = { draft = draft.copy(showOnCoverPage = it) }
                )
                ScopeSwitchRow(
                    title = "সূচিপত্র পৃষ্ঠায় (Table of Contents)",
                    subtitle = "সূচিপত্রের পৃষ্ঠাগুলোতে জলছাপ প্রদর্শন করবে",
                    checked = draft.showOnTocPage,
                    onCheckedChange = { draft = draft.copy(showOnTocPage = it) }
                )
                ScopeSwitchRow(
                    title = "বইয়ের মূল লেখার পৃষ্ঠায় (Body Pages)",
                    subtitle = "নোট: ফ্রি প্ল্যানের সদস্যদের মূল পৃষ্ঠায় জলছাপ সর্বদা বাধ্যতামূলক থাকবে",
                    checked = draft.showOnBodyPages,
                    onCheckedChange = { draft = draft.copy(showOnBodyPages = it) }
                )
                ScopeSwitchRow(
                    title = "পৃষ্ঠার চারপাশে অলংকৃত বর্ডার (Ornamental Page Border)",
                    subtitle = "ভেতরের পৃষ্ঠাগুলোতে ক্লাসিক বইয়ের বর্ডার ফ্রেম আঁকবে",
                    checked = draft.showPageBorder,
                    onCheckedChange = { draft = draft.copy(showPageBorder = it) }
                )
            }
        }

        // Action Buttons: Reset & Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed),
                border = BorderStroke(1.dp, AdminCatRed),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("watermark_reset_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ডিফল্টে রিসেট")
            }

            Button(
                onClick = {
                    val sanitizedToSave = draft.sanitized()
                    viewModel.savePdfWatermarkSettingsByAdmin(sanitizedToSave) { success, err ->
                        if (success) {
                            Toast.makeText(
                                context,
                                "ওয়াটারমার্ক সেটিংস সফলভাবে সংরক্ষিত হয়েছে!",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                err ?: "সংরক্ষণ ব্যর্থ হয়েছে",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("watermark_save_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = AdminCatGreen, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("সেটিংস সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = AdminWhiteBg,
            title = { Text("ডিফল্ট ওয়াটারমার্ক সেটিংসে ফিরে যাবেন?", color = AdminPrimaryText) },
            text = {
                Text("এটি আপনার কাস্টমাইজ করা ওয়াটারমার্ক সেটিংস রিসেট করে সাহিত্যের ইচ্ছেঘুড়ির ডিফল্ট সেটিংস প্রয়োগ করবে।", color = AdminSecondaryText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetPdfWatermarkSettingsByAdmin { success, _ ->
                            if (success) {
                                Toast.makeText(context, "ডিফল্ট সেটিংস পুনরুদ্ধার করা হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCatRed, contentColor = Color.White)
                ) {
                    Text("হ্যাঁ, রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("বাতিল", color = AdminSecondaryText)
                }
            }
        )
    }
    }
}

@Composable
private fun ScopeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
