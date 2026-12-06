package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.service.BengaliCalendarService
import com.example.service.CustomTimerValidationResult
import com.example.service.ZenAmbientSound
import com.example.service.ZenAudioReaderManager
import com.example.service.ZenPlaybackStatus
import com.example.service.ZenSpeechRate
import com.example.service.ZenTimerPreset
import kotlin.math.roundToInt

@Composable
fun ZenAudioListenToggleChip(
    manager: ZenAudioReaderManager,
    modifier: Modifier = Modifier
) {
    val uiState by manager.uiState.collectAsState()
    val isPlaying = uiState.playbackStatus == ZenPlaybackStatus.PLAYING
    val isPaused = uiState.playbackStatus == ZenPlaybackStatus.PAUSED

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isPlaying || uiState.isPanelExpanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        modifier = modifier
            .clickable { manager.togglePanelExpanded() }
            .testTag("zen_audio_toggle_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    isPlaying -> "🎧 চলছে..."
                    isPaused -> "🎧 বিরতি"
                    else -> "🎧 শুনুন"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isPlaying || uiState.isPanelExpanded) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            if (uiState.timerRemainingFormattedBn.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "• ⏱️ ${uiState.timerRemainingFormattedBn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPlaying || uiState.isPanelExpanded) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZenAudioReaderPanel(
    manager: ZenAudioReaderManager,
    onPlayOrResumeRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by manager.uiState.collectAsState()
    var showVoiceDropdown by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var customMinutesInput by remember { mutableStateOf("15") }
    var customTimerError by remember { mutableStateOf<String?>(null) }

    if (showCustomTimerDialog) {
        AlertDialog(
            onDismissRequest = {
                showCustomTimerDialog = false
                customTimerError = null
            },
            title = {
                Text(
                    text = "⏱️ কাস্টম স্লিপ টাইমার",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column {
                    Text(
                        text = "কত মিনিট পর অডিও ও প্রকৃতির শব্দ স্বয়ংক্রিয়ভাবে বন্ধ হবে তা লিখুন (১–১৮০ মিনিট):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customMinutesInput,
                        onValueChange = {
                            if (it.length <= 5) {
                                customMinutesInput = it
                                customTimerError = null
                            }
                        },
                        label = { Text("মিনিট (১–১৮০)") },
                        placeholder = { Text("যেমন: ১৫ বা 25") },
                        singleLine = true,
                        isError = customTimerError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zen_custom_timer_input")
                    )
                    if (customTimerError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = customTimerError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("zen_custom_timer_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (val res = manager.applyCustomSleepTimer(customMinutesInput)) {
                            is CustomTimerValidationResult.Valid -> {
                                showCustomTimerDialog = false
                                customTimerError = null
                            }
                            is CustomTimerValidationResult.Invalid -> {
                                customTimerError = res.errorMessageBn
                            }
                        }
                    },
                    modifier = Modifier.testTag("zen_custom_timer_confirm_btn")
                ) {
                    Text("চালু করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCustomTimerDialog = false
                        customTimerError = null
                    }
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    AnimatedVisibility(
        visible = uiState.isPanelExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zen_audio_reader_panel"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = "জেন অডিও-রিডার",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "🎧 জেন অডিও-রিডার",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${uiState.activeTtsProviderLabelBn} • ${uiState.preferredEngineLabelBn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.totalChunks > 0 && uiState.playbackStatus != ZenPlaybackStatus.IDLE) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                val currentBn = BengaliCalendarService.toBengaliNumerals(uiState.currentChunkIndex + 1)
                                val totalBn = BengaliCalendarService.toBengaliNumerals(uiState.totalChunks)
                                Text(
                                    text = "অংশ $currentBn/$totalBn",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            modifier = Modifier.clickable { manager.setPanelExpanded(false) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = "সংকুচিত করুন",
                                modifier = Modifier.padding(4.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Error or Missing Bengali Voice Banner
                if (!uiState.isBengaliVoiceAvailable || uiState.errorMessageBn != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = uiState.errorMessageBn
                                    ?: "বাংলা ভয়েস পাওয়া যায়নি। ফোনের Text-to-Speech সেটিংস থেকে বাংলা ভয়েস ডাউনলোড করুন।",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (!uiState.isBengaliVoiceAvailable) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { manager.openSystemTtsSettings(context) },
                                    modifier = Modifier.testTag("zen_open_tts_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("TTS সেটিংস খুলুন")
                                }
                            }
                        }
                    }
                }

                // Live Current-Chunk Preview Box
                if (uiState.currentChunkText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zen_current_chunk_preview")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🎙️ বর্তমান পঠিত অংশ:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (uiState.currentChunkBoundaryLabel.isNotBlank()) {
                                    Text(
                                        text = uiState.currentChunkBoundaryLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "“${uiState.currentChunkText}”",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Playback Controls: Play/Pause + Stop
                val isPlaying = uiState.playbackStatus == ZenPlaybackStatus.PLAYING
                val isPaused = uiState.playbackStatus == ZenPlaybackStatus.PAUSED
                val hasChunks = uiState.totalChunks > 0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (isPlaying) {
                                manager.pause()
                            } else {
                                onPlayOrResumeRequested()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("zen_play_pause_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "বিরতি" else "শুনুন",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isPlaying -> "⏸️ বিরতি দিন"
                                isPaused -> "▶️ চালিয়ে যান"
                                else -> "▶️ পাঠ শুরু করুন"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedButton(
                        onClick = { manager.stop(expiredByTimer = false) },
                        enabled = isPlaying || isPaused,
                        modifier = Modifier.testTag("zen_stop_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "থামুন",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("⏹️ থামুন")
                    }
                }

                // Previous / Next Chunk Navigation Row
                if (hasChunks) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { manager.previousChunk() },
                            enabled = uiState.currentChunkIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("zen_prev_chunk_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "পূর্ববর্তী অংশ",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("পূর্ববর্তী অংশ")
                        }

                        OutlinedButton(
                            onClick = { manager.nextChunk() },
                            enabled = uiState.currentChunkIndex < uiState.totalChunks - 1,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("zen_next_chunk_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("পরবর্তী অংশ")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "পরবর্তী অংশ",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (uiState.statusMessageBn != null && uiState.errorMessageBn == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.statusMessageBn!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(12.dp))

                // 1. Smart Bengali Voice Selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "কণ্ঠ নির্বাচন:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val selectedVoice = uiState.availableVoices.firstOrNull { it.id == uiState.selectedVoiceId }
                        ?: uiState.availableVoices.firstOrNull()

                    if (uiState.availableVoices.size <= 1) {
                        Text(
                            text = selectedVoice?.displayName ?: "ডিফল্ট বাংলা কণ্ঠ",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clickable { showVoiceDropdown = true }
                                    .testTag("zen_voice_selector_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedVoice?.displayName ?: "কণ্ঠ ১ — স্বাভাবিক",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = "কণ্ঠ পরিবর্তন",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showVoiceDropdown,
                                onDismissRequest = { showVoiceDropdown = false }
                            ) {
                                uiState.availableVoices.forEach { voiceOption ->
                                    val isSelected = voiceOption.id == uiState.selectedVoiceId
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = voiceOption.displayName,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        onClick = {
                                            manager.selectVoice(voiceOption.id)
                                            showVoiceDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Speech Rate Control (0.8x, 0.9x Recitation, 1.0x, 1.2x)
                Text(
                    text = "পড়ার গতি (কবিতা আবৃত্তির জন্য ০.৯x প্রস্তাবিত):",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ZenSpeechRate.entries.forEach { rateOption ->
                        val isSelected = uiState.speechRate == rateOption
                        FilterChip(
                            selected = isSelected,
                            onClick = { manager.selectSpeechRate(rateOption) },
                            label = {
                                Text(
                                    text = rateOption.labelBn,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("zen_rate_${rateOption.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Ambient Sound Selector (Off, Rain, Night Crickets, Soft Wind)
                Text(
                    text = "প্রকৃতির আবহ (অফলাইন):",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZenAmbientSound.entries.forEach { ambientOption ->
                        val isSelected = uiState.ambientSound == ambientOption
                        FilterChip(
                            selected = isSelected,
                            onClick = { manager.selectAmbientSound(ambientOption) },
                            label = {
                                Text(
                                    text = ambientOption.labelBn,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("zen_ambient_${ambientOption.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }

                // Ambient Volume Slider (0.0f..0.50f) when ambient sound is active
                if (uiState.ambientSound != ZenAmbientSound.OFF) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "আবহ শব্দের মাত্রা",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "আবহ ভলিউম:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = uiState.ambientVolume,
                            onValueChange = { manager.setAmbientVolume(it) },
                            valueRange = 0f..ZenAudioReaderManager.MAX_AMBIENT_VOLUME,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("zen_ambient_volume_slider")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val pct = ((uiState.ambientVolume / ZenAudioReaderManager.MAX_AMBIENT_VOLUME) * 100f)
                            .roundToInt()
                            .coerceIn(0, 100)
                        Text(
                            text = "${BengaliCalendarService.toBengaliNumerals(pct)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Sleep Timer (Preset + Custom 1..180 mins)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "স্লিপ টাইমার:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (uiState.timerRemainingFormattedBn.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.testTag("zen_timer_countdown_badge")
                        ) {
                            Text(
                                text = "⏱️ ${uiState.timerRemainingFormattedBn}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ZenTimerPreset.entries.forEach { preset ->
                        val isSelected = uiState.activeTimerPreset == preset
                        val labelText = if (preset == ZenTimerPreset.CUSTOM && isSelected && uiState.activeTimerTotalMinutes > 0) {
                            "কাস্টম (${BengaliCalendarService.toBengaliNumerals(uiState.activeTimerTotalMinutes)} মি.) ⏱️"
                        } else {
                            preset.labelBn
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (preset == ZenTimerPreset.CUSTOM) {
                                    customTimerError = null
                                    showCustomTimerDialog = true
                                } else {
                                    manager.setPresetSleepTimer(preset)
                                }
                            },
                            label = {
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("zen_timer_${preset.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        )
                    }
                }
            }
        }
    }
}
