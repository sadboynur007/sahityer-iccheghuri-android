package com.example.ui.widgets

import android.provider.Settings
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Checks whether system-level Reduced Motion / Animator Duration Scale is disabled.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.01f
        }.getOrDefault(false)
    }
}

/**
 * Reusable gentle breeze floating & swaying modifier for the official brand kite logo
 * (R.drawable.ic_app_logo) in headers, drawers, and branding cards.
 * Uses hardware-accelerated graphicsLayer with safe bounds so no edge is ever clipped.
 */
fun Modifier.kiteBreezeMotion(
    intensity: Float = 1.0f,
    phaseOffsetMillis: Int = 0
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    if (reducedMotion) {
        this
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "brand_kite_breeze")
        val density = LocalDensity.current

        val floatY by infiniteTransition.animateFloat(
            initialValue = -1.4f * intensity,
            targetValue = 1.4f * intensity,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 2400 + (phaseOffsetMillis % 400),
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brand_kite_float_y"
        )

        val floatX by infiniteTransition.animateFloat(
            initialValue = -0.8f * intensity,
            targetValue = 0.8f * intensity,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 3100 + (phaseOffsetMillis % 500),
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brand_kite_float_x"
        )

        val tiltZ by infiniteTransition.animateFloat(
            initialValue = -3.2f * intensity,
            targetValue = 3.8f * intensity,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 2850 + (phaseOffsetMillis % 450),
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brand_kite_tilt_z"
        )

        val gentleScale by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.01f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 2600 + (phaseOffsetMillis % 350),
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brand_kite_scale"
        )

        val dyPx = with(density) { floatY.dp.toPx() }
        val dxPx = with(density) { floatX.dp.toPx() }

        this.graphicsLayer {
            translationX = dxPx
            translationY = dyPx
            rotationZ = tiltZ
            scaleX = gentleScale
            scaleY = gentleScale
            transformOrigin = TransformOrigin(0.5f, 0.48f)
        }
    }
}

/**
 * সাহিত্যের ইচ্ছেঘুড়ি — অফিসিয়াল ব্র্যান্ড রঙের লাইভ অ্যানিমেটেড ইচ্ছেঘুড়ি (Live Animated Kite)
 *
 * বৈশিষ্ট্য:
 * - অফিসিয়াল ব্র্যান্ডের ৬-রঙা বহুরঙা ঘুড়ির জ্যামিতি (বেগুনি, নীল, আকাশী, সোনালী-হলুদ, কমলা ও ম্যাজেন্টা-লাল)
 * - ঘুড়ির আকার (size) অনুযায়ী স্বয়ংক্রিয়ভাবে সমন্বিত অ্যানিমেশন গতি ও মাত্রা (হেডার, কার্ড ও হিরো ব্যানার)
 * - সাদা, হালকা ও গাঢ় সব ব্যাকগ্রাউন্ডেই স্পষ্টভাবে দৃশ্যমান সোনালী-লাল S-কার্ভ সুতো ও লেজ
 * - Cubic Bezier বক্ররেখার ওপর নিখুঁতভাবে সংযুক্ত ৩টি রঙিন বো-টাই রিবন ও সোয়ালো-টেইল প্রান্ত
 * - ১০০% Clipping-মুক্ত নিরাপদ বাউন্ডিং বক্স (কোনো অবস্থাতেই লেজ বা ডানা কাটা যাবে না)
 * - Reduced Motion সেটিং সম্মান করে এবং ট্যাপ করলে মসৃণ আনন্দময় স্পিন ইফেক্ট দেয়
 */
@Composable
fun LiveAnimatedKite(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    contentDescription: String = "উড়ন্ত রঙিন ইচ্ছেঘুড়ি"
) {
    val reducedMotion = rememberReducedMotionEnabled()

    // আকার অনুযায়ী অ্যানিমেশনের মাত্রা ও গতি সমন্বয় (Size-aware adaptive motion profile)
    val isCompactIcon = size <= 24.dp
    val isLargeBannerKite = size >= 44.dp
    val motionScale = when {
        isCompactIcon -> 0.78f
        isLargeBannerKite -> 1.15f
        else -> 0.95f
    }
    val floatDurationMs = when {
        isCompactIcon -> 2300
        isLargeBannerKite -> 1950
        else -> 2100
    }
    val tiltDurationMs = when {
        isCompactIcon -> 2900
        isLargeBannerKite -> 2450
        else -> 2650
    }
    val tailDurationMs = when {
        isCompactIcon -> 1500
        isLargeBannerKite -> 1250
        else -> 1380
    }

    val infiniteTransition = rememberInfiniteTransition(label = "kite_flight")

    // ১. উল্লম্ব ও অনুভূমিক মৃদু ভাসমান গতি (Gentle Vertical & Horizontal Drift)
    val floatOffsetY by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0f else -1.5f * motionScale,
        targetValue = if (reducedMotion) 0f else 1.5f * motionScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = floatDurationMs, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kite_float_y"
    )

    val floatOffsetX by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0f else -0.8f * motionScale,
        targetValue = if (reducedMotion) 0f else 0.8f * motionScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = tiltDurationMs, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kite_float_x"
    )

    // ২. বাতাসে মৃদু দুলুনি (Natural Wind Sway Tilt)
    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) -3.5f else -5.2f * motionScale,
        targetValue = if (reducedMotion) -3.5f else 6.2f * motionScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = tiltDurationMs, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kite_tilt_angle"
    )

    // ৩. লেজের প্রবাহমান তরঙ্গ (Continuous Travelling Wave + Sway along Tail)
    val tailSway by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0.35f else -1.0f * motionScale,
        targetValue = if (reducedMotion) 0.35f else 1.0f * motionScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = tailDurationMs, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kite_tail_sway"
    )

    val tailWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = tailDurationMs * 2, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "kite_tail_wave_phase"
    )

    // ৪. ইন্টার‍্যাক্টিভ ট্যাপ বাউন্স ও স্পিন
    var tapSpinTarget by remember { mutableFloatStateOf(0f) }
    val tapSpinAngle by animateFloatAsState(
        targetValue = tapSpinTarget,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "tap_spin"
    )

    Box(
        modifier = modifier
            .size(size)
            .requiredSize(size)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!reducedMotion) {
                    tapSpinTarget += 360f
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.requiredSize(size)
        ) {
            val side = minOf(this.size.width, this.size.height).coerceAtLeast(1f)
            drawSoaringBrandKite(
                canvasW = side,
                canvasH = side,
                floatOffsetX = floatOffsetX * (side / 32f),
                floatOffsetY = floatOffsetY * (side / 32f),
                rotationDegrees = tiltAngle + tapSpinAngle,
                tailSway = tailSway,
                tailWavePhase = if (reducedMotion) 0.8f else tailWavePhase,
                showHeroGlow = isLargeBannerKite
            )
        }
    }
}

/**
 * সাহিত্যের ইচ্ছেঘুড়ির ৬-রঙা ব্র্যান্ড ঘুড়ি ও Cubic Bezier ভিত্তিক অ্যানিমেটেড লেজ আঁকার কোর ফাংশন।
 * এটি ছোট আইকন (20.dp), কার্ড (28.dp), হিরো ব্যানার (64.dp) এবং সাহিত্যবৃক্ষের ক্যানভাসে একইসাথে ব্যবহৃত হয়।
 */
fun DrawScope.drawSoaringBrandKite(
    canvasW: Float,
    canvasH: Float,
    centerXBase: Float = canvasW * 0.45f,
    centerYBase: Float = canvasH * 0.31f,
    kiteScale: Float = 1.0f,
    floatOffsetX: Float = 0f,
    floatOffsetY: Float = 0f,
    rotationDegrees: Float = 0f,
    tailSway: Float = 0f,
    tailWavePhase: Float = 0f,
    showHeroGlow: Boolean = false
) {
    val unit = minOf(canvasW, canvasH) * kiteScale
    val strokeScale = (unit / 28.dp.toPx()).coerceIn(0.45f, 2.8f)

    // ঘুড়ির মূল বডি কেন্দ্র ও মাপ (নিরাপদ মার্জিন বজায় রেখে যাতে কখনো কোনো অংশ কাটা না যায়)
    val kiteWidth = unit * 0.56f
    val kiteHeight = unit * 0.46f
    val centerX = centerXBase + floatOffsetX
    val centerY = centerYBase + floatOffsetY

    if (showHeroGlow) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x33F59E0B),
                    Color(0x1806B6D4),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY + kiteHeight * 0.15f),
                radius = unit * 0.46f
            ),
            center = Offset(centerX, centerY + kiteHeight * 0.15f),
            radius = unit * 0.46f
        )
    }

    rotate(degrees = rotationDegrees, pivot = Offset(centerX, centerY)) {
        // ঘুড়ির শীর্ষবিন্দুগুলো (Official 6-Facet Diamond Kite Geometry)
        val top = Offset(centerX, centerY - kiteHeight * 0.50f)
        val right = Offset(centerX + kiteWidth * 0.50f, centerY - kiteHeight * 0.04f)
        val bottom = Offset(centerX, centerY + kiteHeight * 0.50f)
        val left = Offset(centerX - kiteWidth * 0.50f, centerY - kiteHeight * 0.04f)
        val innerCenter = Offset(centerX, centerY - kiteHeight * 0.05f)

        // উপরের বাম ও ডান মধ্যবিন্দু (৬টি রঙিন অংশের নিখুঁত বিভাজন — Reference Image 2 অনুযায়ী)
        val topLeftMid = Offset(
            top.x * 0.52f + left.x * 0.48f,
            top.y * 0.52f + left.y * 0.48f
        )
        val topRightMid = Offset(
            top.x * 0.52f + right.x * 0.48f,
            top.y * 0.52f + right.y * 0.48f
        )

        // ১) শীর্ষ-বাম ফ্যাসেট (রয়্যাল ভায়োলেট-পার্পল / Royal Violet Purple)
        val facetTopLeft = Path().apply {
            moveTo(top.x, top.y)
            lineTo(topLeftMid.x, topLeftMid.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetTopLeft,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFA855F7), Color(0xFF6D28D9)),
                start = top,
                end = innerCenter
            )
        )

        // ২) বাম প্রান্তের ফ্যাসেট (উজ্জ্বল কোবাল্ট নীল / Deep Royal Blue)
        val facetFarLeft = Path().apply {
            moveTo(topLeftMid.x, topLeftMid.y)
            lineTo(left.x, left.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetFarLeft,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)),
                start = left,
                end = innerCenter
            )
        )

        // ৩) শীর্ষ-ডান ফ্যাসেট (উজ্জ্বল আকাশী সায়ান / Luminous Cyan Teal)
        val facetTopRight = Path().apply {
            moveTo(top.x, top.y)
            lineTo(topRightMid.x, topRightMid.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetTopRight,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF22D3EE), Color(0xFF0284C7)),
                start = top,
                end = innerCenter
            )
        )

        // ৪) ডান প্রান্তের ফ্যাসেট (সোনালী হলুদ / Sunny Golden Yellow)
        val facetFarRight = Path().apply {
            moveTo(topRightMid.x, topRightMid.y)
            lineTo(right.x, right.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetFarRight,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE047), Color(0xFFEAB308)),
                start = right,
                end = innerCenter
            )
        )

        // ৫) নিচের বাম ফ্যাসেট (দীপ্তিময় ম্যাজেন্টা-লাল / Vibrant Crimson Magenta)
        val facetBottomLeft = Path().apply {
            moveTo(left.x, left.y)
            lineTo(bottom.x, bottom.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetBottomLeft,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF43F5E), Color(0xFFBE185D)),
                start = left,
                end = bottom
            )
        )

        // ৬) নিচের ডান ফ্যাসেট (উষ্ণ কমলা-সোনালী / Warm Mandarin Orange)
        val facetBottomRight = Path().apply {
            moveTo(right.x, right.y)
            lineTo(bottom.x, bottom.y)
            lineTo(innerCenter.x, innerCenter.y)
            close()
        }
        drawPath(
            path = facetBottomRight,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFB923C), Color(0xFFEA580C)),
                start = right,
                end = bottom
            )
        )

        // ৭) অভ্যন্তরীণ বাঁশের কাঠি / স্পার (Crisp Golden-Ivory Ribs)
        val ribColor = Color(0xFFFFFBEB).copy(alpha = 0.92f)
        val ribWidth = (0.95.dp.toPx() * strokeScale).coerceAtLeast(1.1f)

        // উল্লম্ব স্পার (Vertical Spine)
        drawLine(
            color = ribColor,
            start = top,
            end = bottom,
            strokeWidth = ribWidth,
            cap = StrokeCap.Round
        )

        // ধনুকাকার অনুভূমিক স্পার (Curved Bow Spar)
        val bowSparPath = Path().apply {
            moveTo(left.x, left.y)
            quadraticTo(
                centerX,
                centerY - kiteHeight * 0.18f,
                right.x,
                right.y
            )
        }
        drawPath(
            path = bowSparPath,
            color = ribColor,
            style = Stroke(width = ribWidth, cap = StrokeCap.Round)
        )

        // ৮) ঘুড়ির পরিষ্কার সোনালী-তাম্র প্রান্তরেখা (Clean Warm-Gold Outer Edge — সাদা ও গাঢ় উভয় ব্যাকগ্রাউন্ডেই স্পষ্ট)
        val outerKitePath = Path().apply {
            moveTo(top.x, top.y)
            lineTo(right.x, right.y)
            lineTo(bottom.x, bottom.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(
            path = outerKitePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF7C3AED),
                    Color(0xFFD97706),
                    Color(0xFFE11D48)
                ),
                start = top,
                end = bottom
            ),
            style = Stroke(
                width = (1.05.dp.toPx() * strokeScale).coerceAtLeast(1.2f),
                join = StrokeJoin.Round
            )
        )

        // ৯) সূক্ষ্ম গ্লসি শাইন হাইলাইট (Subtle Silk Sheen on Upper Crown)
        val sheenPath = Path().apply {
            moveTo(top.x, top.y + kiteHeight * 0.07f)
            lineTo(left.x + kiteWidth * 0.14f, left.y - kiteHeight * 0.03f)
        }
        drawPath(
            path = sheenPath,
            color = Color.White.copy(alpha = 0.48f),
            style = Stroke(
                width = (1.1.dp.toPx() * strokeScale).coerceAtLeast(1.0f),
                cap = StrokeCap.Round
            )
        )

        // ১০) ঘুড়ির মূল কাঠামো ও লেজের সংযোগ গিট (Tail Anchor Knot at Bottom Vertex)
        val knotRadius = (1.45.dp.toPx() * strokeScale).coerceAtLeast(1.6f)
        drawCircle(
            color = Color(0xFFFFFBEB),
            radius = knotRadius * 1.25f,
            center = bottom
        )
        drawCircle(
            color = Color(0xFFE11D48),
            radius = knotRadius,
            center = bottom
        )

        // ১১) বাতাসে দোদুল্যমান S-কার্ভ লেজ (Articulated Cubic Bezier Flowing Ribbon Tail)
        // লেজের দৈর্ঘ্য এমনভাবে নির্ধারিত যাতে নিচের রিবন ও প্রান্ত কখনোই Canvas-এর বাইরে না যায় (Zero Clipping)
        val tailLength = unit * 0.31f
        val waveAmp = unit * 0.085f
        val swayShift = tailSway * waveAmp
        val phaseWave1 = sin(tailWavePhase.toDouble()).toFloat() * (waveAmp * 0.55f)
        val phaseWave2 = cos(tailWavePhase.toDouble()).toFloat() * (waveAmp * 0.55f)

        val p0 = bottom
        val p1 = Offset(
            x = bottom.x - swayShift * 0.90f + phaseWave1,
            y = bottom.y + tailLength * 0.34f
        )
        val p2 = Offset(
            x = bottom.x + unit * 0.08f + swayShift * 1.05f - phaseWave2,
            y = bottom.y + tailLength * 0.68f
        )
        val p3 = Offset(
            x = bottom.x + unit * 0.12f + swayShift * 0.70f + phaseWave1 * 0.6f,
            y = bottom.y + tailLength
        )

        val tailCurvePath = Path().apply {
            moveTo(p0.x, p0.y)
            cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
        }

        // লেজের সুতোর নিচে হালকা উষ্ণ আভা যাতে সাদা ও কালো উভয় ব্যাকগ্রাউন্ডেই স্পষ্ট থাকে
        drawPath(
            path = tailCurvePath,
            color = Color(0xFFFFFBEB).copy(alpha = 0.75f),
            style = Stroke(
                width = (1.9.dp.toPx() * strokeScale).coerceAtLeast(2.2f),
                cap = StrokeCap.Round
            )
        )

        // মূল রঙিন সোনালী-লাল S-কার্ভ সুতো (High-Contrast Golden-Crimson Ribbon Cord)
        drawPath(
            path = tailCurvePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE11D48),
                    Color(0xFFF97316),
                    Color(0xFFD97706)
                ),
                start = p0,
                end = p3
            ),
            style = Stroke(
                width = (1.25.dp.toPx() * strokeScale).coerceAtLeast(1.45f),
                cap = StrokeCap.Round
            )
        )

        // ১২) লেজের প্রান্তে সূক্ষ্ম দ্বৈত ফিতা (Swallowtail Ribbon Tip at P3)
        val endTangentAngle = cubicBezierTangentAngleDeg(p0, p1, p2, p3, 0.98f)
        val tipForkLen = (2.1.dp.toPx() * strokeScale).coerceAtLeast(2.2f)
        val forkRad1 = Math.toRadians((endTangentAngle + 28f).toDouble())
        val forkRad2 = Math.toRadians((endTangentAngle - 28f).toDouble())
        drawLine(
            color = Color(0xFFF97316),
            start = p3,
            end = Offset(
                p3.x + cos(forkRad1).toFloat() * tipForkLen,
                p3.y + sin(forkRad1).toFloat() * tipForkLen
            ),
            strokeWidth = (1.0.dp.toPx() * strokeScale).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFE11D48),
            start = p3,
            end = Offset(
                p3.x + cos(forkRad2).toFloat() * tipForkLen,
                p3.y + sin(forkRad2).toFloat() * tipForkLen
            ),
            strokeWidth = (1.0.dp.toPx() * strokeScale).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )

        // ১৩) লেজের ওপর নিখুঁতভাবে বসানো ৩টি রঙিন বো-টাই রিবন (Mathematically Locked to Bezier Curve)
        val bow1Pos = cubicBezierPoint(p0, p1, p2, p3, 0.30f)
        val bow1Angle = cubicBezierTangentAngleDeg(p0, p1, p2, p3, 0.30f) - 90f
        drawRibbonBowOnTail(
            pos = bow1Pos,
            primaryColor = Color(0xFFE11D48),
            accentColor = Color(0xFFBE185D),
            size = (2.6.dp.toPx() * strokeScale).coerceAtLeast(2.6f),
            angleDeg = bow1Angle
        )

        val bow2Pos = cubicBezierPoint(p0, p1, p2, p3, 0.62f)
        val bow2Angle = cubicBezierTangentAngleDeg(p0, p1, p2, p3, 0.62f) - 90f
        drawRibbonBowOnTail(
            pos = bow2Pos,
            primaryColor = Color(0xFF06B6D4),
            accentColor = Color(0xFF0284C7),
            size = (2.4.dp.toPx() * strokeScale).coerceAtLeast(2.4f),
            angleDeg = bow2Angle
        )

        val bow3Pos = cubicBezierPoint(p0, p1, p2, p3, 0.90f)
        val bow3Angle = cubicBezierTangentAngleDeg(p0, p1, p2, p3, 0.90f) - 90f
        drawRibbonBowOnTail(
            pos = bow3Pos,
            primaryColor = Color(0xFFF59E0B),
            accentColor = Color(0xFFD97706),
            size = (2.2.dp.toPx() * strokeScale).coerceAtLeast(2.2f),
            angleDeg = bow3Angle
        )
    }
}

/**
 * Cubic Bezier বক্ররেখার যেকোনো t (0..1) বিন্দুর নিখুঁত স্থানাঙ্ক নির্ণয়
 */
private fun cubicBezierPoint(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    t: Float
): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t

    val x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}

/**
 * Cubic Bezier বক্ররেখার যেকোনো t (0..1) বিন্দুতে স্পর্শকের কোণ (Degrees) নির্ণয়
 */
private fun cubicBezierTangentAngleDeg(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    t: Float
): Float {
    val u = 1f - t
    val dx = 3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x)
    val dy = 3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y)
    return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
}

/**
 * লেজের সুতোর ওপর নিখুঁতভাবে সংযুক্ত রঙিন বো-টাই রিবন আঁকার হেল্পার
 */
private fun DrawScope.drawRibbonBowOnTail(
    pos: Offset,
    primaryColor: Color,
    accentColor: Color,
    size: Float,
    angleDeg: Float
) {
    rotate(degrees = angleDeg, pivot = pos) {
        // বাম ডানা
        val leftWing = Path().apply {
            moveTo(pos.x, pos.y)
            lineTo(pos.x - size, pos.y - size * 0.58f)
            lineTo(pos.x - size * 0.88f, pos.y)
            lineTo(pos.x - size, pos.y + size * 0.58f)
            close()
        }
        drawPath(path = leftWing, color = primaryColor)
        drawPath(
            path = leftWing,
            color = accentColor,
            style = Stroke(width = (size * 0.14f).coerceAtLeast(0.6f), join = StrokeJoin.Round)
        )

        // ডান ডানা
        val rightWing = Path().apply {
            moveTo(pos.x, pos.y)
            lineTo(pos.x + size, pos.y - size * 0.58f)
            lineTo(pos.x + size * 0.88f, pos.y)
            lineTo(pos.x + size, pos.y + size * 0.58f)
            close()
        }
        drawPath(path = rightWing, color = primaryColor)
        drawPath(
            path = rightWing,
            color = accentColor,
            style = Stroke(width = (size * 0.14f).coerceAtLeast(0.6f), join = StrokeJoin.Round)
        )

        // কেন্দ্রের গিট (Center Knot)
        drawCircle(
            color = Color(0xFFFFFBEB),
            radius = size * 0.30f,
            center = pos
        )
        drawCircle(
            color = accentColor,
            radius = size * 0.18f,
            center = pos
        )
    }
}
