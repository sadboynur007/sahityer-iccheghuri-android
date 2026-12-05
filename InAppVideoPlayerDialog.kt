package com.example.ui.screens.tutorial

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Tutorial
import com.example.data.model.TutorialLinkUtil
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

@Composable
fun InAppVideoPlayerDialog(
    tutorial: Tutorial,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var currentPositionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    // Stream URL resolution
    val resolvedStreamUrl = remember(tutorial.videoUrl, tutorial.videoType) {
        if (tutorial.videoType == TutorialLinkUtil.TYPE_GOOGLE_DRIVE) {
            TutorialLinkUtil.getGoogleDriveDirectStreamUrl(tutorial.videoUrl)
        } else {
            tutorial.videoUrl.trim()
        }
    }

    // Auto update progress every 500ms while playing
    LaunchedEffect(isPlaying) {
        while (isActive && isPlaying) {
            videoViewRef?.let { vv ->
                if (vv.isPlaying) {
                    currentPositionMs = vv.currentPosition
                    if (durationMs <= 0 && vv.duration > 0) {
                        durationMs = vv.duration
                    }
                }
            }
            delay(500)
        }
    }

    // Auto hide controls after 4 seconds
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(4000)
            showControls = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = !isFullscreen
        )
    ) {
        Surface(
            shape = if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp),
            color = OfficialColorPureWhite,
            border = if (isFullscreen) null else androidx.compose.foundation.BorderStroke(1.dp, PremiumCardBorder),
            modifier = Modifier
                .then(
                    if (isFullscreen) Modifier.fillMaxSize()
                    else Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(horizontal = 8.dp)
                )
                .testTag("in_app_video_player_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OfficialColorPureWhite)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = OfficialColorSkyBlue,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = TutorialLinkUtil.getVideoTypeDisplayLabel(tutorial.videoType),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = OfficialColorPureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = tutorial.title.ifBlank { "ভিডিও টিউটোরিয়াল" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "ফুলস্ক্রিন",
                                tint = OfficialColorBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "বন্ধ করুন",
                                tint = OfficialColorRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = PremiumCardBorder)

                // Video Display Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isFullscreen) Modifier.weight(1f)
                            else Modifier.height(240.dp)
                        )
                        .background(Color.Black)
                        .clickable { showControls = !showControls },
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasError) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    videoViewRef = this
                                    try {
                                        setVideoURI(Uri.parse(resolvedStreamUrl))
                                        setOnPreparedListener { mp ->
                                            mediaPlayerRef = mp
                                            isLoading = false
                                            hasError = false
                                            durationMs = mp.duration
                                            mp.isLooping = false
                                            start()
                                            isPlaying = true
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            isLoading = false
                                            hasError = true
                                            isPlaying = false
                                            errorMessage = if (tutorial.videoType == TutorialLinkUtil.TYPE_GOOGLE_DRIVE) {
                                                "এই Google Drive ভিডিওটি সরাসরি অ্যাপে চালানো যাচ্ছে না। অনুগ্রহ করে ভিডিওটির Sharing Permission পরীক্ষা করুন।"
                                            } else {
                                                "ভিডিওটি চালাতে সমস্যা হয়েছে। অনুগ্রহ করে লিংক ও ইন্টারনেট পরীক্ষা করুন।"
                                            }
                                            true // handled
                                        }
                                        setOnCompletionListener {
                                            isPlaying = false
                                            currentPositionMs = durationMs
                                        }
                                    } catch (e: Exception) {
                                        isLoading = false
                                        hasError = true
                                        errorMessage = "ভিডিও লোড করতে ব্যর্থ হয়েছে।"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Loading State Overlay
                    if (isLoading && !hasError) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(OfficialColorPureWhite.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = OfficialColorSkyBlue,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "ভিডিও লোড হচ্ছে...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OfficialColorBlack
                                )
                            }
                        }
                    }

                    // Error State Overlay
                    if (hasError) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(OfficialColorPureWhite)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = OfficialColorRed,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OfficialColorBlack,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        try {
                                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(tutorial.videoUrl))
                                            context.startActivity(webIntent)
                                        } catch (e: Exception) {
                                            // safe
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = OfficialColorSkyBlue),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInBrowser,
                                        contentDescription = null,
                                        tint = OfficialColorPureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (tutorial.videoType == TutorialLinkUtil.TYPE_GOOGLE_DRIVE) "Drive-এ দেখুন" else "ব্রাউজারে খুলুন",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OfficialColorPureWhite
                                    )
                                }
                            }
                        }
                    }

                    // On-Screen Controls Overlay
                    if (showControls && !hasError && !isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            // Center Controls: Rewind, Play/Pause, Forward
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Rewind 10s
                                IconButton(
                                    onClick = {
                                        videoViewRef?.let { vv ->
                                            val target = (vv.currentPosition - 10000).coerceAtLeast(0)
                                            vv.seekTo(target)
                                            currentPositionMs = target
                                        }
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Replay10, contentDescription = "১০ সেকেন্ড পেছনে", tint = OfficialColorPureWhite)
                                }

                                // Play / Pause
                                IconButton(
                                    onClick = {
                                        videoViewRef?.let { vv ->
                                            if (vv.isPlaying) {
                                                vv.pause()
                                                isPlaying = false
                                            } else {
                                                vv.start()
                                                isPlaying = true
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(OfficialColorSkyBlue, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "পজ" else "প্লে",
                                        tint = OfficialColorPureWhite,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                // Forward 10s
                                IconButton(
                                    onClick = {
                                        videoViewRef?.let { vv ->
                                            val target = (vv.currentPosition + 10000).coerceAtMost(durationMs)
                                            vv.seekTo(target)
                                            currentPositionMs = target
                                        }
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Forward10, contentDescription = "১০ সেকেন্ড সামনে", tint = OfficialColorPureWhite)
                                }
                            }

                            // Volume Toggle in top right
                            IconButton(
                                onClick = {
                                    mediaPlayerRef?.let { mp ->
                                        if (isMuted) {
                                            mp.setVolume(1.0f, 1.0f)
                                            isMuted = false
                                        } else {
                                            mp.setVolume(0.0f, 0.0f)
                                            isMuted = true
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(36.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = "শব্দ",
                                    tint = OfficialColorPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Control / Progress Bar Row
                if (!hasError) {
                    HorizontalDivider(color = PremiumCardBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(OfficialColorPureWhite)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        // Seek Slider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formatTime(currentPositionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = OfficialColorBlack
                            )

                            Slider(
                                value = if (durationMs > 0) currentPositionMs.toFloat() else 0f,
                                onValueChange = { newVal ->
                                    val target = newVal.toInt()
                                    currentPositionMs = target
                                    videoViewRef?.seekTo(target)
                                },
                                valueRange = 0f..(if (durationMs > 0) durationMs.toFloat() else 1f),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = OfficialColorSkyBlue,
                                    activeTrackColor = OfficialColorSkyBlue,
                                    inactiveTrackColor = PremiumCardBorder
                                )
                            )

                            Text(
                                text = formatTime(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = PremiumSecondaryText
                            )
                        }

                        if (tutorial.description.isNotBlank() && !isFullscreen) {
                            Text(
                                text = tutorial.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = PremiumSecondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Int): String {
    if (millis <= 0) return "00:00"
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
