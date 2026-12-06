package com.example.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.MainViewModel
import com.example.ui.widgets.LiveAnimatedKite
import com.example.ui.widgets.kiteBreezeMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText

/**
 * 5-Second Literary Intro Screen
 * Features:
 * - Completely silent (zero background audio playback on startup)
 * - 0–5 seconds: Literary Emblem and typography visible in high fidelity
 * - 5.0s – 5.8s: Smooth 800ms fade-out transition
 * - Immediate seamless navigation to Home Screen upon completion
 */
@Composable
fun SplashScreen(
    viewModel: MainViewModel,
    onNavigateToHome: () -> Unit
) {
    // Navigation guard to ensure single, safe transition
    var hasNavigated by remember { mutableStateOf(false) }

    fun safeNavigate() {
        if (!hasNavigated) {
            hasNavigated = true
            onNavigateToHome()
        }
    }

    // Animation progress controllers
    val bgAlpha = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val contentScale = remember { Animatable(0.92f) }
    val overallProgress = remember { Animatable(0f) }

    // 5-second choreographed timeline + 800ms smooth fade-out
    LaunchedEffect(Unit) {
        // Step 1: Smooth entrance (0 to 1.2s)
        launch {
            bgAlpha.animateTo(1f, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(1000, easing = FastOutSlowInEasing))
        }
        launch {
            contentScale.animateTo(1f, animationSpec = tween(1200, easing = FastOutSlowInEasing))
        }

        // Progress indicator bar (0 to 5000ms)
        launch {
            overallProgress.animateTo(1f, animationSpec = tween(5000, easing = LinearEasing))
        }

        // Step 2: Hold visible for full 5 seconds
        delay(5000)

        // Step 3: Smooth 800ms fade-out
        launch {
            contentAlpha.animateTo(0f, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }
        launch {
            bgAlpha.animateTo(0f, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }
        delay(800)

        // Step 4: Navigate to Home Screen
        safeNavigate()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OfficialColorPureWhite)
            .testTag("splash_screen_root")
    ) {
        // Subtle ambient atmospheric glow and floating particles on Pure White canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(bgAlpha.value)
        ) {
            val canvasW = size.width
            val canvasH = size.height

            // Soft Golden & Sky Blue ambient radial aura at upper-center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OfficialColorGolden.copy(alpha = 0.08f),
                        OfficialColorSkyBlue.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(canvasW * 0.5f, canvasH * 0.42f),
                    radius = canvasW * 0.75f
                ),
                radius = canvasW * 0.75f,
                center = Offset(canvasW * 0.5f, canvasH * 0.42f)
            )

            // Subtle particles
            val progress = overallProgress.value
            val particleCount = 20
            for (i in 0 until particleCount) {
                val seed = i * 137.5f
                val baseX = (sin(seed.toDouble()) * 0.45f + 0.5f).toFloat() * canvasW
                val baseY = (cos(seed.toDouble()) * 0.45f + 0.5f).toFloat() * canvasH

                val floatOffset = (sin((progress * 2 * Math.PI) + i).toFloat()) * 14.dp.toPx()
                val alphaVal = (0.12f + 0.18f * sin((progress * Math.PI * 3) + i).toFloat()).coerceIn(0.06f, 0.32f)
                val radius = (1.5f + (i % 3)).dp.toPx()

                drawCircle(
                    color = if (i % 2 == 0) OfficialColorGolden.copy(alpha = alphaVal) else OfficialColorSkyBlue.copy(alpha = alphaVal),
                    radius = radius,
                    center = Offset(baseX, baseY + floatOffset)
                )
            }
        }

        // Top Skip Button (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, end = 20.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OfficialColorPureWhite,
                border = BorderStroke(1.dp, PremiumCardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .clickable { safeNavigate() }
                    .testTag("intro_skip_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "বাদ দিন",
                        style = MaterialTheme.typography.labelSmall,
                        color = OfficialColorBlack
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "বাদ দিন",
                        tint = OfficialColorSkyBlue,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Main Center Content: Emblem + Typography with Fade-out Animation
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .alpha(contentAlpha.value)
                .scale(contentScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated Literary Emblem
            Box(
                modifier = Modifier.size(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.44f

                    // Outer Radiant Ring
                    drawCircle(
                        color = OfficialColorGolden.copy(alpha = 0.12f),
                        radius = r + 8.dp.toPx(),
                        center = Offset(cx, cy)
                    )

                    // Concentric Crimson, Golden & Purple Ring
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                OfficialColorRed,
                                OfficialColorGolden,
                                OfficialColorPurple,
                                OfficialColorRed
                            ),
                            center = Offset(cx, cy)
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4.dp.toPx())
                    )

                    // Inner Emblem Canvas (Pure White)
                    drawCircle(
                        color = OfficialColorPureWhite,
                        radius = r - 2.dp.toPx(),
                        center = Offset(cx, cy)
                    )

                    // Subtle Sun Rays inside emblem
                    for (angle in 0 until 12) {
                        val rad = Math.toRadians((angle * 30).toDouble())
                        val x1 = cx + (cos(rad) * (r * 0.35f)).toFloat()
                        val y1 = cy + (sin(rad) * (r * 0.35f)).toFloat()
                        val x2 = cx + (cos(rad) * (r * 0.82f)).toFloat()
                        val y2 = cy + (sin(rad) * (r * 0.82f)).toFloat()
                        drawLine(
                            color = OfficialColorGolden.copy(alpha = 0.15f),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 1.5f
                        )
                    }
                }

                // Official Uploaded App Logo (exact colors, proportions, and identity preserved)
                Image(
                    painter = painterResource(id = R.drawable.intro_welcome_logo),
                    contentDescription = "সাহিত্যের ইচ্ছেঘুড়ি অফিসিয়াল লোগো",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .testTag("splash_official_logo")
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Grand Bengali Typographic Title: “সাহিত্যের ইচ্ছেঘুড়ি” with Live Animated Kite
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "সাহিত্যের ইচ্ছেঘুড়ি",
                        style = TextStyle(
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = OfficialColorBlack,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            shadow = Shadow(
                                color = OfficialColorGolden.copy(alpha = 0.20f),
                                offset = Offset(0f, 3f),
                                blurRadius = 10f
                            )
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    LiveAnimatedKite(size = 30.dp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Elegant golden divider accent line
                Box(
                    modifier = Modifier
                        .width(80.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    OfficialColorGolden,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Literary Subtitle / Tagline
            Text(
                text = "স্বাধীন চিন্তার সাহিত্যের আসর • অনলাইন ও অফলাইন",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                ),
                color = PremiumSecondaryText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Dignified subtle message & loading hint
            Text(
                text = "সাহিত্য জগতে প্রবেশ করা হচ্ছে...",
                style = MaterialTheme.typography.labelSmall,
                color = PremiumSecondaryText
            )
        }

        // Bottom Progress Indicator (5-second duration bar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 48.dp, end = 48.dp)
                .alpha(contentAlpha.value)
        ) {
            LinearProgressIndicator(
                progress = { overallProgress.value },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = OfficialColorSkyBlue,
                trackColor = PremiumCardBorder
            )
        }
    }
}
