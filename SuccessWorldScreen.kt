package com.example.ui.screens.successworld

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompetitionSubmission
import com.example.data.model.LiteraryBadge
import com.example.data.model.LiteraryCompetition
import com.example.data.model.LiteraryMission
import com.example.data.model.LiteraryTreeProgress
import com.example.data.model.PersonalLiteraryStatistics
import com.example.data.model.TreeStage
import com.example.data.model.User
import com.example.data.model.WorldVisualTheme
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
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.ui.widgets.LiveAnimatedKite
import com.example.ui.widgets.drawSoaringBrandKite
import com.example.ui.widgets.rememberReducedMotionEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuccessWorldScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToHeartWorld: () -> Unit = {},
    onNavigateToPlanSelection: () -> Unit = {}
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsState()
    val treeProgress by viewModel.literaryTreeProgress.collectAsState()
    val claimedMissionKeys by viewModel.claimedMissionKeys.collectAsState()
    val completedActionKeys by viewModel.completedActionKeys.collectAsState()
    val competitions by viewModel.literaryCompetitions.collectAsState()
    val submissions by viewModel.competitionSubmissions.collectAsState()
    val userVotedIds by viewModel.userVotedIds.collectAsState()
    val visualTheme by viewModel.selectedWorldVisualTheme.collectAsState()

    val isPremiumMember = remember(currentUser) {
        viewModel.repository.heartAndSuccessManager.isPremiumMemberOrAdmin(currentUser)
    }

    LaunchedEffect(currentUser?.id) {
        viewModel.syncHeartAndSuccessForCurrentUser()
        viewModel.refreshCompetitionsIfNeeded(force = false)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "🌳 সাহিত্যবৃক্ষ",
        "🎯 মিশন",
        "🏆 প্রতিযোগিতা",
        "🗳️ ভোট ও ব্যাজ",
        "⭐ প্রিমিয়াম ও পরিসংখ্যান"
    )

    var submittingToCompetition by remember { mutableStateOf<LiteraryCompetition?>(null) }
    var readingSubmission by remember { mutableStateOf<CompetitionSubmission?>(null) }

    val badges = remember(currentUser, treeProgress, submissions) {
        viewModel.repository.heartAndSuccessManager.getBadgesForUser(currentUser)
    }
    val personalStats = remember(currentUser, treeProgress, claimedMissionKeys, submissions) {
        viewModel.repository.heartAndSuccessManager.getPersonalStatistics(currentUser)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🪁 সাফল্যের জগৎ",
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
                        modifier = Modifier.testTag("success_world_back_btn")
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
                        onClick = onNavigateToHeartWorld,
                        modifier = Modifier.testTag("goto_heart_world_btn")
                    ) {
                        Text(
                            text = "❤️ হৃদয়ের জগৎ →",
                            color = CategoryColor8CrimsonRed,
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                CategoryColor5EmeraldGreen.copy(alpha = 0.12f),
                                CategoryColor3SkyBlue.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${treeProgress.stage.emoji} ${treeProgress.stage.titleBn} • ${treeProgress.totalPoints} পয়েন্ট",
                            color = CategoryColor5EmeraldGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "পাতা: ${treeProgress.leavesUnlocked} • ফুল: ${treeProgress.flowersUnlocked} • বই: ${treeProgress.booksUnlocked} • ঘুড়ি: ${treeProgress.kitesUnlocked}",
                            color = CategoryColor1Black,
                            fontSize = 11.sp
                        )
                    }
                    if (isPremiumMember) {
                        Surface(
                            color = CategoryColor5EmeraldGreen.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "👑 সক্রিয় সদস্য",
                                color = CategoryColor5EmeraldGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhiteCardBg,
                contentColor = CategoryColor5EmeraldGreen,
                edgePadding = 10.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.testTag("success_world_tab_$index"),
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) CategoryColor5EmeraldGreen else CategoryColor1Black
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> LiteraryTreeTab(
                    treeProgress = treeProgress,
                    isPremiumMember = isPremiumMember,
                    onGoToMissions = { selectedTab = 1 }
                )

                1 -> MissionsTab(
                    user = currentUser,
                    isPremiumMember = isPremiumMember,
                    claimedKeys = claimedMissionKeys,
                    completedActions = completedActionKeys,
                    checkSatisfied = { mission ->
                        viewModel.repository.heartAndSuccessManager.isMissionActionSatisfied(currentUser, mission)
                    },
                    checkClaimed = { mission ->
                        viewModel.repository.heartAndSuccessManager.isMissionClaimed(currentUser, mission)
                    },
                    onClaimMission = { mission ->
                        viewModel.claimMissionReward(mission) { _, _ -> }
                    }
                )

                2 -> CompetitionsTab(
                    user = currentUser,
                    competitions = competitions,
                    submissions = submissions,
                    onOpenSubmitDialog = { comp -> submittingToCompetition = comp },
                    onReadSubmission = { sub -> readingSubmission = sub }
                )

                3 -> VotingBadgesHallOfFameTab(
                    user = currentUser,
                    submissions = submissions,
                    votedIds = userVotedIds,
                    badges = badges,
                    hasVoted = { compId, subId ->
                        viewModel.repository.heartAndSuccessManager.hasUserVoted(currentUser, compId, subId)
                    },
                    onVote = { subId ->
                        viewModel.voteForCompetitionSubmission(subId) { _, _ -> }
                    },
                    onReadSubmission = { readingSubmission = it }
                )

                4 -> PremiumAndStatsTab(
                    isPremiumMember = isPremiumMember,
                    selectedTheme = visualTheme,
                    stats = personalStats,
                    onSelectTheme = { theme ->
                        viewModel.selectWorldVisualTheme(theme)
                    },
                    onNavigateToPlanSelection = onNavigateToPlanSelection
                )
            }
        }
    }

    submittingToCompetition?.let { comp ->
        CompetitionSubmissionDialog(
            competition = comp,
            onDismiss = { submittingToCompetition = null },
            onSubmit = { title, category, content ->
                viewModel.submitToLiteraryCompetition(
                    competition = comp,
                    title = title,
                    category = category,
                    content = content
                ) { ok, _ ->
                    if (ok) submittingToCompetition = null
                }
            }
        )
    }

    readingSubmission?.let { sub ->
        AlertDialog(
            onDismissRequest = { readingSubmission = null },
            containerColor = PureWhiteCardBg,
            title = {
                Column {
                    if (sub.rankTitle.isNotBlank()) {
                        Text(
                            text = sub.rankTitle,
                            color = CategoryColor8CrimsonRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = sub.title,
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Text(
                        text = "✍️ ${sub.authorName} • ${sub.category} • 🗳️ ${sub.voteCount} ভোট",
                        color = CategoryColor1Black,
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Text(
                    text = sub.content,
                    color = PureBlackCardText,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = { readingSubmission = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CategoryColor2RoyalPurple)
                ) {
                    Text("বন্ধ করুন", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun LiteraryTreeTab(
    treeProgress: LiteraryTreeProgress,
    isPremiumMember: Boolean,
    onGoToMissions: () -> Unit
) {
    val nextStage = treeProgress.nextStage
    val progressFraction = if (nextStage != null) {
        val span = (nextStage.minPoints - treeProgress.stage.minPoints).coerceAtLeast(1)
        ((treeProgress.totalPoints - treeProgress.stage.minPoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${treeProgress.stage.emoji} ${treeProgress.stage.titleBn}",
                        color = CategoryColor5EmeraldGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Text(
                        text = treeProgress.stage.subtitleBn,
                        color = PureBlackCardText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Custom Vector Canvas for the Literary Tree, Rainbow, Books, Flowers & Kites
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E1B4B),
                                        Color(0xFF064E3B)
                                    )
                                )
                            )
                            .testTag("literary_tree_canvas")
                    ) {
                        LiteraryTreeArtworkCanvas(
                            progress = treeProgress,
                            hasPremiumGoldenOrnament = isPremiumMember
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = CategoryColor5EmeraldGreen,
                        trackColor = Color(0xFFEAE6EF)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (nextStage != null) {
                            "পরবর্তী ধাপ: ${nextStage.emoji} ${nextStage.titleBn} (${nextStage.minPoints - treeProgress.totalPoints} পয়েন্ট বাকি)"
                        } else {
                            "🌈 আপনি সাহিত্যবৃক্ষের সর্বোচ্চ ধাপে পৌঁছেছেন!"
                        },
                        color = CategoryColor5EmeraldGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ℹ️ এটি আপনার ব্যক্তিগত সাহিত্যচর্চা, পাঠ ও অনুশীলনের অগ্রগতি নির্দেশ করে। একই কাজ বারবার করে অসীম পয়েন্ট তৈরি হয় না।",
                        color = CategoryColor1Black,
                        fontSize = 11.sp
                    )
                }
            }
        }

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
                        text = "🎨 সাহিত্যবৃক্ষের অর্জিত অলংকরণ",
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OrnamentStatChip("🍃 পাতা", "${treeProgress.leavesUnlocked}টি")
                        OrnamentStatChip("🌸 ফুল", "${treeProgress.flowersUnlocked}টি")
                        OrnamentStatChip("📖 বই", "${treeProgress.booksUnlocked}টি")
                        OrnamentStatChip("🪁 ঘুড়ি", "${treeProgress.kitesUnlocked}টি")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onGoToMissions,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
                    ) {
                        Text("🎯 দৈনিক ও সাপ্তাহিক মিশন দেখুন", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrnamentStatChip(label: String, countText: String) {
    Surface(
        color = Color(0xFFF5F3F7),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = CategoryColor1Black, fontSize = 11.sp)
            Text(text = countText, color = CategoryColor2RoyalPurple, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun LiteraryTreeArtworkCanvas(
    progress: LiteraryTreeProgress,
    hasPremiumGoldenOrnament: Boolean
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val infiniteTransition = rememberInfiniteTransition(label = "tree_soaring_kites")
    val kiteFloatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tree_kite_float_phase"
    )
    val kiteSway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tree_kite_sway"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val centerX = w * 0.5f
        val groundY = h * 0.88f

        // 1. Rainbow Arc (if stage >= 4 or premium member)
        if (progress.stage.stageLevel >= 4 || hasPremiumGoldenOrnament) {
            val rainbowColors = listOf(
                Color(0xFFEF4444).copy(alpha = 0.35f),
                Color(0xFFF59E0B).copy(alpha = 0.35f),
                Color(0xFF10B981).copy(alpha = 0.35f),
                Color(0xFF3B82F6).copy(alpha = 0.35f),
                Color(0xFFA855F7).copy(alpha = 0.35f)
            )
            rainbowColors.forEachIndexed { idx, color ->
                val inset = idx * 8f
                drawArc(
                    color = color,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(w * 0.1f + inset, h * 0.08f + inset),
                    size = Size(w * 0.8f - inset * 2, h * 0.9f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
        }

        // 2. Twinkling Stars in Sky
        val starCount = (progress.starsUnlocked + if (hasPremiumGoldenOrnament) 4 else 2).coerceAtMost(12)
        for (i in 0 until starCount) {
            val sx = w * (0.12f + (i * 0.075f) % 0.78f)
            val sy = h * (0.10f + ((i * 37) % 25) / 100f)
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = if (i % 2 == 0) 3.5f else 2.2f,
                center = Offset(sx, sy)
            )
        }

        // 3. Soft Ground Mound
        drawArc(
            color = Color(0xFF065F46),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.15f, groundY - 24f),
            size = Size(w * 0.70f, 52f)
        )

        // 4. Tree Trunk & Branches
        val trunkHeight = h * (0.26f + progress.stage.stageLevel * 0.04f)
        val canopyCenterY = groundY - trunkHeight
        drawLine(
            color = Color(0xFF78350F),
            start = Offset(centerX, groundY),
            end = Offset(centerX, canopyCenterY),
            strokeWidth = 18f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF92400E),
            start = Offset(centerX, groundY - trunkHeight * 0.55f),
            end = Offset(centerX - w * 0.16f, canopyCenterY + 12f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF92400E),
            start = Offset(centerX, groundY - trunkHeight * 0.60f),
            end = Offset(centerX + w * 0.16f, canopyCenterY + 10f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )

        // 5. Lush Leaf Clusters
        val leafClusters = listOf(
            Offset(centerX, canopyCenterY - 18f) to 46f,
            Offset(centerX - w * 0.14f, canopyCenterY + 6f) to 38f,
            Offset(centerX + w * 0.14f, canopyCenterY + 6f) to 38f,
            Offset(centerX - w * 0.08f, canopyCenterY - 26f) to 34f,
            Offset(centerX + w * 0.08f, canopyCenterY - 26f) to 34f
        )
        leafClusters.take((1 + progress.leavesUnlocked / 4).coerceAtMost(leafClusters.size)).forEachIndexed { idx, (pos, rad) ->
            drawCircle(
                color = if (idx % 2 == 0) Color(0xFF10B981) else Color(0xFF059669),
                radius = rad,
                center = pos
            )
        }

        // 6. Flowers on Canopy
        for (f in 0 until progress.flowersUnlocked.coerceAtMost(8)) {
            val angle = f * 0.85f
            val fx = centerX + kotlin.math.cos(angle) * (w * 0.12f)
            val fy = canopyCenterY - 8f + kotlin.math.sin(angle) * 24f
            drawCircle(
                color = if (f % 2 == 0) Color(0xFFF472B6) else Color(0xFFFBBF24),
                radius = 5.5f,
                center = Offset(fx, fy)
            )
        }

        // 7. Miniature Open Books on Branches
        for (b in 0 until progress.booksUnlocked.coerceAtMost(4)) {
            val bx = centerX + (b - 1.5f) * (w * 0.09f)
            val by = canopyCenterY + 18f
            drawRect(
                color = Color(0xFFFef3c7),
                topLeft = Offset(bx - 8f, by - 5f),
                size = Size(16f, 10f)
            )
        }

        // 8. Soaring Magical Kites above the Tree (Live Animated Multi-Faceted Brand Kites)
        val kiteCount = (progress.kitesUnlocked + if (hasPremiumGoldenOrnament) 1 else 0).coerceAtLeast(1).coerceAtMost(3)
        for (k in 0 until kiteCount) {
            val phaseShift = k * 2.1f
            val animWave = if (reducedMotion) 0f else kotlin.math.sin((kiteFloatPhase + phaseShift).toDouble()).toFloat()
            val animCos = if (reducedMotion) 0f else kotlin.math.cos((kiteFloatPhase + phaseShift).toDouble()).toFloat()
            val baseKx = when (k) {
                0 -> centerX + w * 0.25f
                1 -> centerX - w * 0.25f
                else -> centerX
            }
            val baseKy = h * (0.20f + k * 0.055f)
            val kx = baseKx + animCos * 5f
            val ky = baseKy + animWave * 6f

            // Curved golden tether string from tree canopy to soaring kite
            val tetherPath = Path().apply {
                moveTo(centerX, canopyCenterY)
                quadraticTo(
                    x1 = (centerX + kx) * 0.5f + animWave * 10f,
                    y1 = (canopyCenterY + ky) * 0.55f,
                    x2 = kx,
                    y2 = ky + 10f
                )
            }
            drawPath(
                path = tetherPath,
                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )

            // Render authentic multi-colored Sahityer Iccheghuri kite with waving tail & ribbon bows
            val kiteBoxSize = minOf(w, h) * 0.24f
            drawSoaringBrandKite(
                canvasW = kiteBoxSize,
                canvasH = kiteBoxSize,
                centerXBase = kx,
                centerYBase = ky,
                kiteScale = 1.0f,
                rotationDegrees = (if (k % 2 == 0) 1f else -1f) * (4.5f * kiteSway + animCos * 3f),
                tailSway = if (reducedMotion) 0.3f else (if (k % 2 == 0) kiteSway else -kiteSway),
                tailWavePhase = if (reducedMotion) 0.7f else (kiteFloatPhase + phaseShift),
                showHeroGlow = hasPremiumGoldenOrnament && k == 0
            )
        }
    }
}

@Composable
private fun MissionsTab(
    user: User?,
    isPremiumMember: Boolean,
    claimedKeys: Set<String>,
    completedActions: Set<String>,
    checkSatisfied: (LiteraryMission) -> Boolean,
    checkClaimed: (LiteraryMission) -> Boolean,
    onClaimMission: (LiteraryMission) -> Unit
) {
    val missions = remember { LiteraryMission.getStandardMissions() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CategoryColor5EmeraldGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🎯 দৈনিক ও সাপ্তাহিক সাহিত্য মিশন",
                        color = CategoryColor5EmeraldGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "মিশনের কাজ সম্পন্ন করে সাহিত্যবৃক্ষের জন্য পাতা, ফুল, বই ও ঘুড়ি পয়েন্ট অর্জন করুন। প্রতিটি মিশনের পুরস্কার নির্ধারিত সময়ে একবারই গ্রহণ করা যায়।",
                        color = PureBlackCardText,
                        fontSize = 12.sp
                    )
                }
            }
        }

        items(missions, key = { it.id }) { mission ->
            val satisfied = remember(completedActions, user) { checkSatisfied(mission) }
            val claimed = remember(claimedKeys, user) { checkClaimed(mission) }
            val lockedPremium = mission.isPremiumOnly && !isPremiumMember

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (claimed) CategoryColor5EmeraldGreen.copy(alpha = 0.5f) else PureWhiteCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .testTag("mission_card_${mission.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${mission.iconEmoji} ${mission.title}",
                            color = PureBlackCardText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = CategoryColor2RoyalPurple.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "+${mission.rewardPoints} পয়েন্ট",
                                color = CategoryColor2RoyalPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mission.frequency.labelBn,
                        color = CategoryColor3SkyBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mission.description,
                        color = PureBlackCardText,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    when {
                        claimed -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CategoryColor5EmeraldGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "পুরস্কার গৃহীত হয়েছে ✅",
                                    color = CategoryColor5EmeraldGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        lockedPremium -> {
                            Text(
                                text = "🔒 সক্রিয় সদস্যপদের (Active Membership) বিশেষ মিশন",
                                color = CategoryColor8CrimsonRed,
                                fontSize = 12.sp
                            )
                        }

                        satisfied -> {
                            Button(
                                onClick = { onClaimMission(mission) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("claim_mission_${mission.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
                            ) {
                                Text("🎁 +${mission.rewardPoints} পয়েন্ট গ্রহণ করুন", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        else -> {
                            Text(
                                text = "⏳ কাজটি সম্পন্ন করলে পুরস্কার আনলক হবে",
                                color = CategoryColor1Black,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompetitionsTab(
    user: User?,
    competitions: List<LiteraryCompetition>,
    submissions: List<CompetitionSubmission>,
    onOpenSubmitDialog: (LiteraryCompetition) -> Unit,
    onReadSubmission: (CompetitionSubmission) -> Unit
) {
    val mySubmissions = remember(user, submissions) {
        if (user == null) emptyList() else submissions.filter { it.authorId == user.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "🏆 চলমান সাহিত্য প্রতিযোগিতা (${competitions.size})",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        items(competitions, key = { it.id }) { comp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(16.dp))
                    .testTag("competition_card_${comp.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = comp.title,
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🎯 বিষয়: ${comp.theme} • বিভাগ: ${comp.category}",
                        color = CategoryColor3SkyBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "📅 সময়কাল: ${comp.startDate} থেকে ${comp.endDate} • সম্মাননা: ${comp.rewardBadgeTitle}",
                        color = CategoryColor1Black,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = comp.description,
                        color = PureBlackCardText,
                        fontSize = 13.sp
                    )
                    if (comp.rules.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFFF5F3F7),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "📜 নিয়মাবলি:\n${comp.rules}",
                                color = PureBlackCardText,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onOpenSubmitDialog(comp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_competition_btn_${comp.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryColor2RoyalPurple)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "প্রতিযোগিতায় মৌলিক লেখা জমা দিন",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (mySubmissions.isNotEmpty()) {
            item {
                Text(
                    text = "📄 প্রতিযোগিতায় আমার জমাকৃত লেখা (${mySubmissions.size})",
                    color = CategoryColor5EmeraldGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            items(mySubmissions, key = { it.id }) { sub ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(12.dp))
                        .clickable { onReadSubmission(sub) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = sub.title, color = PureBlackCardText, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${sub.competitionTitle} • ভোট: ${sub.voteCount}",
                                color = CategoryColor1Black,
                                fontSize = 11.sp
                            )
                        }
                        val statusLabel = when (sub.status) {
                            CompetitionSubmission.STATUS_APPROVED -> "✅ অনুমোদিত"
                            CompetitionSubmission.STATUS_HALL_OF_FAME -> "🏆 Hall of Fame"
                            CompetitionSubmission.STATUS_REJECTED -> "❌ বাতিল"
                            else -> "⏳ বিবেচনাধীন"
                        }
                        Text(text = statusLabel, color = CategoryColor2RoyalPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VotingBadgesHallOfFameTab(
    user: User?,
    submissions: List<CompetitionSubmission>,
    votedIds: Set<String>,
    badges: List<LiteraryBadge>,
    hasVoted: (String, String) -> Boolean,
    onVote: (String) -> Unit,
    onReadSubmission: (CompetitionSubmission) -> Unit
) {
    val hallOfFame = remember(submissions) {
        submissions.filter { it.status == CompetitionSubmission.STATUS_HALL_OF_FAME || it.rankTitle.isNotBlank() }
    }
    val approvedForVoting = remember(submissions) {
        submissions.filter {
            it.status == CompetitionSubmission.STATUS_APPROVED || it.status == CompetitionSubmission.STATUS_HALL_OF_FAME
        }.sortedByDescending { it.voteCount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "🏛️ Hall of Fame ও সেরা সাহিত্য সম্মাননা",
                color = CategoryColor2RoyalPurple,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        items(hallOfFame, key = { "hof_${it.id}" }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CategoryColor2RoyalPurple.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { onReadSubmission(item) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = item.rankTitle.ifBlank { "🌟 Hall of Fame সম্মাননা" },
                        color = CategoryColor8CrimsonRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.title,
                        color = PureBlackCardText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                    )
                    Text(
                        text = "✍️ ${item.authorName} • ${item.competitionTitle}",
                        color = CategoryColor2RoyalPurple,
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "🗳️ পাঠক ভোটিং ও লিডারবোর্ড",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = "প্রতিটি অনুমোদিত লেখায় একজন লগইনকৃত পাঠক কেবল একবারই ভোট দিতে পারেন (ডুপ্লিকেট ভোট প্রতিরোধী)। চূড়ান্ত ফলাফল অ্যাডমিন যাচাইকৃত।",
                color = CategoryColor1Black,
                fontSize = 11.sp
            )
        }

        items(approvedForVoting, key = { "vote_${it.id}" }) { sub ->
            val alreadyVoted = remember(votedIds, user) { hasVoted(sub.competitionId, sub.id) }
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteCardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PureWhiteCardBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onReadSubmission(sub) }
                    ) {
                        Text(
                            text = sub.title,
                            color = PureBlackCardText,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        )
                        Text(
                            text = "✍️ ${sub.authorName} • 🗳️ ${sub.voteCount} ভোট",
                            color = CategoryColor1Black,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "📖 সম্পূর্ণ লেখাটি পড়ুন →",
                            color = CategoryColor3SkyBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { onVote(sub.id) },
                        enabled = !alreadyVoted,
                        modifier = Modifier.testTag("vote_btn_${sub.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyVoted) Color(0xFF94A3B8) else CategoryColor5EmeraldGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.HowToVote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (alreadyVoted) "ভোট দেওয়া হয়েছে" else "ভোট দিন", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Text(
                text = "🎖️ আমার অর্জিত সাহিত্য ব্যাজসমূহ",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        items(badges, key = { it.id }) { badge ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (badge.isUnlocked) CategoryColor5EmeraldGreen.copy(alpha = 0.5f) else PureWhiteCardBorder,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = badge.emoji, fontSize = 26.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = badge.titleBn,
                            color = if (badge.isUnlocked) CategoryColor5EmeraldGreen else CategoryColor1Black,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = badge.descriptionBn,
                            color = PureBlackCardText,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (badge.isUnlocked) "অর্জিত ✅" else "🔒",
                        color = CategoryColor5EmeraldGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumAndStatsTab(
    isPremiumMember: Boolean,
    selectedTheme: WorldVisualTheme,
    stats: PersonalLiteraryStatistics,
    onSelectTheme: (WorldVisualTheme) -> Unit,
    onNavigateToPlanSelection: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CategoryColor2RoyalPurple.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isPremiumMember) {
                            "👑 আপনার বর্তমান সদস্যপদে প্রিমিয়াম সুবিধা সক্রিয় রয়েছে!"
                        } else {
                            "⭐ বর্তমান সদস্যপদের মধ্যেই প্রিমিয়াম সুবিধা"
                        },
                        color = CategoryColor2RoyalPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "নতুন কোনো অতিরিক্ত ফি বা পেমেন্ট গেটওয়ে ছাড়াই অ্যাপের বিদ্যমান সক্রিয় সদস্যপদে বিশেষ থিম, বোনাস মিশন, সোনালি ঘুড়ি অলংকরণ ও বিস্তারিত সাহিত্য পরিসংখ্যান উপভোগ করুন।",
                        color = PureBlackCardText,
                        fontSize = 12.sp
                    )
                    if (!isPremiumMember) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onNavigateToPlanSelection,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("সদস্যপদ প্ল্যান দেখুন", color = CategoryColor2RoyalPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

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
                        text = "📊 আমার ব্যক্তিগত সাহিত্য পরিসংখ্যান",
                        color = CategoryColor3SkyBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StatRowItem("সাহিত্যবৃক্ষের বর্তমান ধাপ", stats.treeStageTitle)
                    StatRowItem("মোট অর্জিত সাহিত্য পয়েন্ট", "${stats.totalPoints}")
                    StatRowItem("ব্যক্তিগত ডায়েরির পাতা", "${stats.totalDiaryEntries}টি (${stats.totalDiaryWords} শব্দ)")
                    StatRowItem("অনুভূতির ডাকঘরের নোট", "${stats.totalMoodNotes}টি (প্রিয় অনুভূতি: ${stats.favoriteMoodTitle})")
                    StatRowItem("ভবিষ্যতের চিঠি", "${stats.futureLettersTotal}টি (আনলকড: ${stats.futureLettersUnlocked}টি)")
                    StatRowItem("সম্পন্ন মিশন ও অর্জিত ব্যাজ", "${stats.completedMissionsCount}টি মিশন • ${stats.earnedBadgesCount}টি ব্যাজ")
                }
            }
        }

        item {
            Text(
                text = "🎨 হৃদয়ের ও সাফল্যের জগতের থিম নির্বাচন",
                color = PureBlackCardText,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        items(WorldVisualTheme.entries, key = { it.id }) { theme ->
            val isSelected = theme == selectedTheme
            val locked = theme.isPremiumOnly && !isPremiumMember
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PureWhiteCardBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) CategoryColor2RoyalPurple else PureWhiteCardBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectTheme(theme) }
                    .testTag("world_theme_${theme.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = theme.titleBn,
                            color = PureBlackCardText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = theme.subtitleBn,
                            color = CategoryColor1Black,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = when {
                            isSelected -> "সক্রিয় ✅"
                            locked -> "🔒 সদস্যপদ"
                            else -> "নির্বাচন করুন"
                        },
                        color = if (isSelected) CategoryColor5EmeraldGreen else CategoryColor2RoyalPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatRowItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = CategoryColor1Black, fontSize = 12.5.sp)
        Text(text = value, color = PureBlackCardText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompetitionSubmissionDialog(
    competition: LiteraryCompetition,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("কবিতা") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteCardBg,
        title = {
            Column {
                Text(
                    text = "🏆 প্রতিযোগিতায় লেখা জমা দিন",
                    color = CategoryColor2RoyalPurple,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = competition.title,
                    color = PureBlackCardText,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "🔒 ব্যক্তিগত ডায়েরির কোনো লেখা স্বয়ংক্রিয়ভাবে এখানে আসে না। প্রতিযোগিতার জন্য আপনার মৌলিক লেখা নিচে লিখুন:",
                    color = CategoryColor1Black,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("লেখার শিরোনাম") },
                    colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comp_submit_title"),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("কবিতা", "গল্প", "ছড়া").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("মূল কবিতা বা গল্প (কমপক্ষে ২০ অক্ষর)") },
                    colors = com.example.ui.theme.pureWhiteOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comp_submit_content"),
                    minLines = 5
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, category, content) },
                modifier = Modifier.testTag("comp_submit_confirm_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = CategoryColor5EmeraldGreen)
            ) {
                Text("জমা দিন", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = CategoryColor8CrimsonRed)
            }
        }
    )
}
