package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.OutlinedButton
import com.example.data.model.LiteratureCategories
import com.example.ui.widgets.CategoryFilterBar
import com.example.ui.widgets.LiveCalendarWidget
import com.example.ui.widgets.PostCardWidget
import com.example.R
import com.example.data.model.AppBanner
import com.example.data.model.Writing
import com.example.data.model.FeaturedAuthor
import com.example.data.model.FeaturedLiterature
import com.example.data.model.Tutorial
import com.example.ui.screens.tutorial.TutorialCardItem
import com.example.ui.screens.tutorial.InAppVideoPlayerDialog
import com.example.ui.widgets.ScrollingAnnouncementBar
import com.example.ui.widgets.PromotionalBannerCarousel
import com.example.ui.widgets.LiveAnimatedKite
import com.example.ui.widgets.kiteBreezeMotion
import com.example.ui.MainViewModel
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToReader: (String) -> Unit,
    onNavigateToSubmit: () -> Unit,
    onNavigateToPayment: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onNavigateToMySubmissions: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToAuthorProfile: (String) -> Unit,
    onNavigateToClassicAuthorProfile: (String) -> Unit,
    onNavigateToClassicReader: (String) -> Unit,
    onNavigateToEbooks: () -> Unit = {},
    onNavigateToEbookReader: (String) -> Unit = {},
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToTutorials: () -> Unit = {},
    onNavigateToPlanSelection: () -> Unit = {},
    onNavigateToMagicBox: () -> Unit = {},
    onNavigateToShareStudio: () -> Unit = {},
    onNavigateToHeartWorld: () -> Unit = {},
    onNavigateToSuccessWorld: () -> Unit = {},
    onNavigateToBannerDetails: (String) -> Unit = {},
    onNavigateToCategoryDetails: (String) -> Unit = {},
    onNavigateToBookDetails: (String, String) -> Unit = { _, _ -> },
    onNavigateToAuthorsDirectory: () -> Unit = {},
    onNavigateToQuestionMaker: () -> Unit = {},
    onNavigateToArchive: () -> Unit = {},
    onNavigateToInvoices: () -> Unit = {}
) {
    val approvedWritings by viewModel.approvedWritings.collectAsState(initial = emptyList())
    val allUsers by viewModel.allUsers.collectAsState(initial = emptyList())
    val activeBanners by viewModel.activeBanners.collectAsState(initial = emptyList())
    val activePromotionalBanners by viewModel.activePromotionalBanners.collectAsState(initial = emptyList())
    val activeAnnouncements by viewModel.activeAnnouncements.collectAsState(initial = emptyList())
    val currentUser by viewModel.currentUser.collectAsState()
    val publishedEbooks by viewModel.publishedEbooks.collectAsState(initial = emptyList())
    val publishedTutorials by viewModel.publishedTutorials.collectAsState(initial = emptyList())
    var playingInAppTutorial by remember { mutableStateOf<Tutorial?>(null) }

    val unifiedCatalogItems = remember(approvedWritings, publishedEbooks, allUsers) {
        com.example.ui.widgets.LiteratureCatalogItem.buildUnifiedCatalog(
            approvedWritings = approvedWritings,
            publishedEbooks = publishedEbooks,
            allUsers = allUsers
        )
    }

    val featuredCatalogItems = remember(unifiedCatalogItems) {
        unifiedCatalogItems.sortedWith(
            compareByDescending<com.example.ui.widgets.LiteratureCatalogItem> { it.coverUrl.isNotBlank() }
                .thenByDescending { it.realViews ?: 0 }
                .thenByDescending { it.timestampMillis }
        ).take(6)
    }

    val recentlyAddedCatalogItems = remember(unifiedCatalogItems) {
        unifiedCatalogItems.sortedByDescending { it.timestampMillis }.take(12)
    }

    val popularCatalogItems = remember(unifiedCatalogItems) {
        unifiedCatalogItems.sortedWith(
            compareByDescending<com.example.ui.widgets.LiteratureCatalogItem> { it.realViews ?: 0 }
                .thenByDescending { it.realLikes ?: 0 }
                .thenByDescending { it.timestampMillis }
        ).take(12)
    }

    val authorPhotoMap = remember(allUsers) {
        val map = mutableMapOf<String, String>()
        for (u in allUsers) {
            val effectivePhoto = u.profileImageBase64.ifBlank { u.photoUrl }
            if (effectivePhoto.isNotBlank()) {
                if (u.id.isNotBlank()) map[u.id] = effectivePhoto
                if (u.email.isNotBlank()) map[u.email.lowercase()] = effectivePhoto
            }
        }
        map
    }

    androidx.compose.runtime.LaunchedEffect(activeBanners) {
        android.util.Log.d("HomeScreen", "NOTICE_HOME_RENDER: activeBanners count=${activeBanners.size}, IDs: ${activeBanners.map { it.id }}")
    }
    
    val featuredAuthors by viewModel.activeFeaturedAuthors.collectAsState(initial = emptyList())
    val featuredLiterature by viewModel.activeFeaturedLiterature.collectAsState(initial = emptyList())

    val activeCategoriesConfig by viewModel.activeCategoriesConfig.collectAsState()
    var selectedCategory by remember { mutableStateOf(LiteratureCategories.ALL) }

    val categories = remember(approvedWritings, publishedEbooks, activeCategoriesConfig) {
        val baseActive = LiteratureCategories.getActiveCategoryNamesForFilter(activeCategoriesConfig)
        val extraCategories = (approvedWritings.map { it.category } + publishedEbooks.map { it.category })
            .filter { it.isNotBlank() && !baseActive.contains(it) }
            .distinct()
        baseActive + extraCategories
    }

    val filteredWritings = remember(selectedCategory, approvedWritings) {
        if (selectedCategory == LiteratureCategories.ALL || selectedCategory.isBlank()) {
            approvedWritings
        } else {
            approvedWritings.filter { it.category == selectedCategory }
        }
    }

    val unreadNotificationCount by viewModel.unreadNotificationsCount.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    val adaptiveSpec = com.example.ui.theme.rememberAdaptiveLayoutSpec()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = com.example.ui.theme.OfficialColorPureWhite,
                drawerContentColor = com.example.ui.theme.OfficialColorBlack,
                modifier = Modifier
                    .width(310.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.example.ui.theme.OfficialColorPureWhite)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Drawer Header (Pure White)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(com.example.ui.theme.OfficialColorPureWhite)
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_app_logo),
                                    contentDescription = "লোগো",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .kiteBreezeMotion(intensity = 0.85f, phaseOffsetMillis = 200)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "সাহিত্যের ",
                                            color = com.example.ui.theme.OfficialColorBlack,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                                fontSize = 17.sp
                                            )
                                        )
                                        Text(
                                            text = "ইচ্ছেঘুড়ি",
                                            color = com.example.ui.theme.OfficialColorRed,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                                fontSize = 17.sp
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LiveAnimatedKite(
                                            size = 22.dp
                                        )
                                    }
                                    Text(
                                        text = "বইয়ে বইয়ে খুঁজে ফিরি আপনাকে...",
                                        color = com.example.ui.theme.PremiumSecondaryText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // User Profile Card (Pure White + Subtle Border)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = com.example.ui.theme.OfficialColorPureWhite,
                                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.PremiumCardBorder),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch { drawerState.close() }
                                        if (currentUser != null) onNavigateToProfile() else onNavigateToAuth()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = com.example.ui.theme.OfficialColorSkyBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentUser?.name?.takeIf { it.isNotBlank() } ?: "অতিথি পাঠক",
                                            color = com.example.ui.theme.OfficialColorBlack,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = currentUser?.email?.takeIf { it.isNotBlank() } ?: "লগইন করতে ট্যাপ করুন",
                                            color = com.example.ui.theme.PremiumSecondaryText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Clean divider below drawer header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(com.example.ui.theme.PremiumCardBorder)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    DrawerNavMenuItem(
                        icon = Icons.Default.Create,
                        title = "✍ লেখা জমা দিন",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToSubmit()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.AutoAwesome,
                        title = "🪁 ইচ্ছেঘুড়ির জাদুর বাক্স",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToMagicBox()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.Create,
                        title = "🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToShareStudio()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Outlined.Favorite,
                        title = "❤️ হৃদয়ের জগৎ (ডাকঘর ও ডায়েরি)",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToHeartWorld()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.AutoAwesome,
                        title = "🪁 সাফল্যের জগৎ (সাহিত্যবৃক্ষ ও মিশন)",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToSuccessWorld()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.MenuBook,
                        title = "📚 ইবুক কর্নার (Ebooks)",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToEbooks()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.Create,
                        title = "📚 প্রশ্ন মেকার (Question Maker)",
                        badge = "সবার জন্য",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToQuestionMaker()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.ReceiptLong,
                        title = "🧾 ইনভয়েস মেকার (Invoice Maker)",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToInvoices()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.Bookmark,
                        title = "🔖 সেভ করা সাহিত্য",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToSaved()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.MenuBook,
                        title = "📚 আমার সংগ্রহশালা (হাইলাইট ও নোট)",
                        badge = "নতুন",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToArchive()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Outlined.Book,
                        title = "📄 আমার জমাকৃত লেখা",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToMySubmissions()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.Search,
                        title = "🔍 অনুসন্ধান (Search)",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToSearch()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Outlined.Notifications,
                        title = "🔔 নোটিফিকেশন",
                        badge = if (unreadNotificationCount > 0) "$unreadNotificationCount" else null,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToNotifications()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.CalendarMonth,
                        title = "📅 লাইভ বাংলা ক্যালেন্ডার ও পঞ্জিকা",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToCalendar()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.VideoLibrary,
                        title = "🎓 ভিডিও টিউটোরিয়াল",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToTutorials()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Outlined.Favorite,
                        title = "💳 সদস্যপদ প্ল্যান ও সহযোগিতা",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            if (currentUser == null) {
                                onNavigateToAuth()
                            } else if (currentUser?.isAdminUser() == true) {
                                onNavigateToProfile()
                            } else if (currentUser?.isMembershipActive() == true) {
                                onNavigateToPayment()
                            } else {
                                onNavigateToPlanSelection()
                            }
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.AdminPanelSettings,
                        title = "🛡️ এডমিন প্যানেল",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToAdmin()
                        }
                    )
                    DrawerNavMenuItem(
                        icon = Icons.Default.Info,
                        title = "ℹ️ অ্যাপ পরিচিতি ও ডেভেলপার",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToAbout()
                        }
                    )
                    if (currentUser != null) {
                        DrawerNavMenuItem(
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            title = "🚪 লগআউট করুন (Logout)",
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                viewModel.logout()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    ) {
        com.example.ui.widgets.AdaptivePrimaryNavContainer(
            selectedTab = com.example.ui.widgets.DarkLitBottomTab.HOME,
            onHomeClick = { /* already on Home */ },
            onCategoryClick = {
                onNavigateToCategoryDetails(LiteratureCategories.ALL)
            },
            onAuthorClick = {
                onNavigateToAuthorsDirectory()
            },
            onSearchClick = {
                onNavigateToSearch()
            },
            onProfileClick = {
                if (currentUser != null) onNavigateToProfile() else onNavigateToAuth()
            },
            onDrawerClick = {
                coroutineScope.launch {
                    if (drawerState.isClosed) drawerState.open() else drawerState.close()
                }
            },
            containerColor = com.example.ui.theme.DarkLitBgPrimary
        ) { adaptiveBottomBar ->
        Scaffold(
            containerColor = com.example.ui.theme.DarkLitBgPrimary,
            topBar = {
                Surface(
                    color = com.example.ui.theme.DarkLitBgPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(66.dp)
                                .padding(horizontal = 4.dp)
                        ) {
                            val isCompactScreen = maxWidth < 365.dp
                            val isMediumPhone = maxWidth < 410.dp
                            val logoSize = when {
                                isCompactScreen -> 32.dp
                                isMediumPhone -> 36.dp
                                else -> 40.dp
                            }
                            val titleFontSize = when {
                                isCompactScreen -> 14.5.sp
                                isMediumPhone -> 16.sp
                                else -> 17.5.sp
                            }
                            val taglineFontSize = if (isCompactScreen) 9.5.sp else 10.5.sp
                            val kiteSize = when {
                                isCompactScreen -> 20.dp
                                isMediumPhone -> 22.dp
                                else -> 24.dp
                            }
                            val actionIconTouchSize = when {
                                isCompactScreen -> 32.dp
                                isMediumPhone -> 34.dp
                                else -> 38.dp
                            }
                            val actionIconSize = when {
                                isCompactScreen -> 19.dp
                                isMediumPhone -> 21.dp
                                else -> 23.dp
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Hamburger Button (Leftmost)
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(actionIconTouchSize)
                                        .testTag("drawer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "মেনু ড্রয়ার",
                                        tint = com.example.ui.theme.OfficialColorBlack,
                                        modifier = Modifier.size(if (isCompactScreen) 22.dp else if (isMediumPhone) 24.dp else 27.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(if (isCompactScreen) 3.dp else if (isMediumPhone) 4.dp else 6.dp))

                                // App Logo (Official Colorful Kite Brand Icon with Gentle Breeze Motion)
                                Image(
                                    painter = painterResource(id = R.drawable.ic_app_logo),
                                    contentDescription = "অ্যাপ লোগো",
                                    modifier = Modifier
                                        .size(logoSize)
                                        .kiteBreezeMotion(intensity = 0.80f)
                                )

                                Spacer(modifier = Modifier.width(if (isCompactScreen) 5.dp else if (isMediumPhone) 6.dp else 8.dp))

                                // Title & Tagline Column
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 2.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    // "সাহিত্যের ইচ্ছেঘুড়ি" সাথে Live Animated Kite (Exact Magic Box Kite Reuse)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f, fill = false),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "সাহিত্যের ",
                                                color = com.example.ui.theme.OfficialColorBlack,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                                    fontSize = titleFontSize,
                                                    letterSpacing = 0.1.sp
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "ইচ্ছেঘুড়ি",
                                                color = com.example.ui.theme.OfficialColorRed,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                                    fontSize = titleFontSize,
                                                    letterSpacing = 0.1.sp
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(if (isCompactScreen) 4.dp else 5.dp))
                                        LiveAnimatedKite(
                                            size = kiteSize
                                        )
                                    }

                                    // Tagline: "বইয়ে বইয়ে খুঁজে ফিরি আপনাকে..."
                                    Text(
                                        text = "বইয়ে বইয়ে খুঁজে ফিরি আপনাকে...",
                                        color = com.example.ui.theme.PremiumSecondaryText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = taglineFontSize,
                                            fontWeight = FontWeight.Normal,
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Right Action Icons: Bookmark, Notifications with dynamic badge, Search, Overflow Menu
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    // Bookmark Shortcut Icon (Reference TopBar Action)
                                    IconButton(
                                        onClick = onNavigateToSaved,
                                        modifier = Modifier
                                            .size(actionIconTouchSize)
                                            .testTag("top_bar_bookmark_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkBorder,
                                            contentDescription = "সংরক্ষিত সাহিত্য",
                                            tint = com.example.ui.theme.OfficialColorPurple,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }

                                    // Notification Bell Icon
                                    Box(
                                        modifier = Modifier.size(actionIconTouchSize),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IconButton(
                                            onClick = onNavigateToNotifications,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("notifications_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = "নোটিফিকেশন",
                                                tint = com.example.ui.theme.OfficialColorBlack,
                                                modifier = Modifier.size(actionIconSize)
                                            )
                                        }

                                        // Real unread notification count badge
                                        if (unreadNotificationCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = (-2).dp, y = 3.dp)
                                                    .background(com.example.ui.theme.OfficialColorRed, shape = CircleShape)
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString(),
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 9.sp
                                                )
                                            }
                                        }
                                    }

                                    // Search Icon
                                    IconButton(
                                        onClick = onNavigateToSearch,
                                        modifier = Modifier
                                            .size(actionIconTouchSize)
                                            .testTag("search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "খুঁজুন",
                                            tint = com.example.ui.theme.OfficialColorSkyBlue,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }

                                    // Three-dot More / Overflow Menu
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = !menuExpanded },
                                            modifier = Modifier
                                                .size(actionIconTouchSize)
                                                .testTag("more_menu_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "আরও মেনু",
                                                tint = com.example.ui.theme.OfficialColorBlack,
                                                modifier = Modifier.size(actionIconSize)
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            modifier = Modifier
                                                .background(com.example.ui.theme.OfficialColorPureWhite)
                                                .border(1.dp, com.example.ui.theme.PremiumCardBorder, RoundedCornerShape(12.dp))
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (currentUser != null) "প্রোফাইল (${currentUser?.name ?: "ইউজার"})" else "লগইন / একাউন্ট",
                                                        color = com.example.ui.theme.OfficialColorBlack
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorSkyBlue
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    if (currentUser != null) onNavigateToProfile() else onNavigateToAuth()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("সংরক্ষিত সাহিত্য", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Bookmark,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorPurple
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToSaved()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("📚 আমার সংগ্রহশালা", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.MenuBook,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorSkyBlue
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToArchive()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("আমার জমাকৃত লেখা", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Book,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorGreen
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToMySubmissions()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("📚 ইবুক কর্নার", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.MenuBook,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorGolden
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToEbooks()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("📚 প্রশ্ন মেকার স্টুডিও", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Create,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorPink
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToQuestionMaker()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("🧾 ইনভয়েস মেকার (Invoice)", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.ReceiptLong,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorPurple
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToInvoices()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("📅 বাংলা ক্যালেন্ডার ও পঞ্জিকা", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.CalendarMonth,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorRed
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToCalendar()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("🎓 ভিডিও টিউটোরিয়াল", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.VideoLibrary,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorYellow
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToTutorials()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("🛡️ এডমিন প্যানেল", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.AdminPanelSettings,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorPurple
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToAdmin()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("ℹ️ অ্যাপ পরিচিতি", color = com.example.ui.theme.OfficialColorBlack) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Info,
                                                        contentDescription = null,
                                                        tint = com.example.ui.theme.OfficialColorSkyBlue
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onNavigateToAbout()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clean border divider under the Top Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(com.example.ui.theme.PremiumCardBorder)
                        )
                    }
                }
            },
            bottomBar = adaptiveBottomBar
        ) { paddingValues ->
            HomeAdaptiveBodyContainer(
                adaptiveSpec = adaptiveSpec,
                paddingValues = paddingValues
            ) { sectionHorizontalPadding, cardBlockSpacing ->
            // 1. Featured Book / Literature Carousel (Reference Video 00:00-00:08)
            if (featuredCatalogItems.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    com.example.ui.widgets.DarkFeaturedLiteratureCarousel(
                        items = featuredCatalogItems,
                        onReadClick = { item ->
                            onNavigateToBookDetails(item.bookType, item.id)
                        },
                        onBookmarkClick = { item ->
                            if (item.canBookmark) {
                                viewModel.toggleBookmark(item.id)
                            } else {
                                onNavigateToSaved()
                            }
                        }
                    )
                }
            }

            // 2. Story-Style Circular Categories Section (Reference Video 00:00-00:08 & 00:20)
            item {
                com.example.ui.widgets.StoryStyleCategoriesSection(
                    categories = categories,
                    categoryItems = activeCategoriesConfig,
                    onCategoryClick = { category ->
                        onNavigateToCategoryDetails(category)
                    },
                    onViewAllClick = {
                        onNavigateToCategoryDetails(LiteratureCategories.ALL)
                    }
                )
            }

            // 3. Recently Added Books & Literature Section (Reference Screenshot & Video 00:00-00:19)
            if (recentlyAddedCatalogItems.isNotEmpty()) {
                item {
                    com.example.ui.widgets.DarkLiteratureBookRowSection(
                        title = "Recently Added",
                        items = recentlyAddedCatalogItems,
                        onBookClick = { item ->
                            onNavigateToBookDetails(item.bookType, item.id)
                        },
                        onViewAllClick = {
                            onNavigateToCategoryDetails(LiteratureCategories.ALL)
                        },
                        sectionTestTag = "recently_added"
                    )
                }
            }

            // 4. Popular Books & Literature Section (Reference Video 00:10-00:19)
            if (popularCatalogItems.isNotEmpty()) {
                item {
                    com.example.ui.widgets.DarkLiteratureBookRowSection(
                        title = "জনপ্রিয় সাহিত্য ও বই",
                        items = popularCatalogItems,
                        onBookClick = { item ->
                            onNavigateToBookDetails(item.bookType, item.id)
                        },
                        onViewAllClick = {
                            onNavigateToCategoryDetails(LiteratureCategories.ALL)
                        },
                        sectionTestTag = "popular_books"
                    )
                }
            }

            // Top CTA & Quick Navigation Bar
            item {
                Column(modifier = Modifier.padding(sectionHorizontalPadding)) {
                    // FEATURE 01 & 03: Daily Reading Streak Card + My Literary Archive Shortcut
                    com.example.ui.widgets.StreakCardComposable(
                        onNavigateToArchive = onNavigateToArchive,
                        onNavigateToProfileBadges = {
                            if (currentUser != null) onNavigateToProfile() else onNavigateToAuth()
                        }
                    )

                    Spacer(modifier = Modifier.height(if (adaptiveSpec.isTablet) 16.dp else 14.dp))

                    // Prominent Submit Button (Special Requirement Section 7: White Bg + #168BCB Text & Pencil Icon + Sky Blue Border + 14dp Corner + 2dp Shadow)
                    Button(
                        onClick = onNavigateToSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_writing_primary_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.OfficialColorPureWhite,
                            contentColor = com.example.ui.theme.OfficialColorSkyBlue
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            com.example.ui.theme.OfficialColorSkyBlue.copy(alpha = 0.50f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 2.dp,
                            pressedElevation = 4.dp
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Create,
                            contentDescription = null,
                            tint = com.example.ui.theme.OfficialColorSkyBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "✍ লেখা জমা দিন",
                            color = com.example.ui.theme.OfficialColorSkyBlue,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(cardBlockSpacing))

                    // Quick Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (adaptiveSpec.isTablet) Arrangement.SpaceEvenly else Arrangement.SpaceBetween
                    ) {
                        QuickActionButton(
                            icon = Icons.Default.Bookmark,
                            label = "সেরা সাহিত্য",
                            onClick = onNavigateToSaved,
                            tag = "saved_btn",
                            accentColor = com.example.ui.theme.OfficialColorGolden
                        )
                        QuickActionButton(
                            icon = Icons.Outlined.Book,
                            label = "আমার জন্য",
                            onClick = onNavigateToMySubmissions,
                            tag = "my_submissions_btn",
                            accentColor = com.example.ui.theme.OfficialColorSkyBlue
                        )
                        QuickActionButton(
                            icon = Icons.Outlined.Favorite,
                            label = "সহযোগিতা",
                            onClick = onNavigateToPayment,
                            tag = "payment_btn",
                            accentColor = com.example.ui.theme.OfficialColorPink
                        )
                        QuickActionButton(
                            icon = Icons.Default.AdminPanelSettings,
                            label = "এডমিন",
                            onClick = onNavigateToAdmin,
                            tag = "admin_btn",
                            accentColor = com.example.ui.theme.OfficialColorPurple
                        )
                    }

                    Spacer(modifier = Modifier.height(cardBlockSpacing))

                    // 📚 Ebook Library Shortcut Banner
                    val ebookCategoryColor = com.example.ui.theme.OfficialColorGolden
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToEbooks() }
                            .testTag("home_ebook_banner"),
                        colors = CardDefaults.cardColors(
                            containerColor = com.example.ui.theme.PureWhiteCardBg
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.PremiumCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ebookCategoryColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = ebookCategoryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "📚 ইবুক কর্নার (E-Books)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = ebookCategoryColor
                                )
                                Text(
                                    text = "অনলাইন ও অফলাইনে সম্পূর্ণ বিনামূল্যে সাহিত্যগ্রন্থ ও ইবুক পড়ুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ebookCategoryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 🪁 ইচ্ছেঘুড়ির জাদুর বাক্স (Magic Box Premium Shortcut Card)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMagicBox() }
                            .testTag("home_magic_box_banner"),
                        colors = CardDefaults.cardColors(
                            containerColor = com.example.ui.theme.PureWhiteCardBg
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, com.example.ui.theme.CategoryColor2RoyalPurple.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.CategoryColor2RoyalPurple.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LiveAnimatedKite(size = 28.dp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🪁 ইচ্ছেঘুড়ির জাদুর বাক্স",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = com.example.ui.theme.CategoryColor2RoyalPurple
                                )
                                Text(
                                    text = "আজকের জাদুর বাক্স খোলো — দৈনিক কবিতা, অণুগল্প, বাণী, ধাঁধা ও লেখার প্রম্পট",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = com.example.ui.theme.CategoryColor2RoyalPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও (Share Studio Shortcut Card)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToShareStudio() }
                            .testTag("home_share_studio_banner"),
                        colors = CardDefaults.cardColors(
                            containerColor = com.example.ui.theme.PureWhiteCardBg
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, com.example.ui.theme.CategoryColor3SkyBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.CategoryColor3SkyBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🎨", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = com.example.ui.theme.CategoryColor3SkyBlue
                                )
                                Text(
                                    text = "তোমার লেখাকে সাজাও, সবার সঙ্গে ভাগ করে নাও — ৬টি সাহিত্যিক পোস্টার টেমপ্লেট",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = com.example.ui.theme.CategoryColor3SkyBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // ❤️ হৃদয়ের জগৎ + 🪁 সাফল্যের জগৎ Dual Feature Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateToHeartWorld() }
                                .testTag("home_heart_world_banner"),
                            colors = CardDefaults.cardColors(
                                containerColor = com.example.ui.theme.PureWhiteCardBg
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, com.example.ui.theme.CategoryColor7RosePink.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "❤️ হৃদয়ের জগৎ",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = com.example.ui.theme.CategoryColor7RosePink
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "অনুভূতির ডাকঘর, ব্যক্তিগত ডায়েরি ও ভবিষ্যতের চিঠি",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateToSuccessWorld() }
                                .testTag("home_success_world_banner"),
                            colors = CardDefaults.cardColors(
                                containerColor = com.example.ui.theme.PureWhiteCardBg
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, com.example.ui.theme.CategoryColor5EmeraldGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "🪁 সাফল্যের জগৎ",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                        ),
                                        color = com.example.ui.theme.CategoryColor5EmeraldGreen
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    LiveAnimatedKite(size = 18.dp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "সাহিত্যবৃক্ষ, মিশন, প্রতিযোগিতা, ভোট ও ব্যাজ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 📚 প্রশ্ন মেকার (All-Users Question Paper & Question Bank Studio Card)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToQuestionMaker() }
                            .testTag("home_question_maker_banner"),
                        colors = CardDefaults.cardColors(
                            containerColor = com.example.ui.theme.PureWhiteCardBg
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, com.example.ui.theme.CategoryColor9DeepTeal.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.CategoryColor9DeepTeal.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "📚", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "📚 প্রশ্ন মেকার (Question Paper Studio)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                    ),
                                    color = com.example.ui.theme.CategoryColor9DeepTeal
                                )
                                Text(
                                    text = "সবার জন্য উন্মুক্ত — MCQ, লিখিত প্রশ্নপত্র, ব্যক্তিগত প্রশ্ন ব্যাংক, উত্তরমালা PDF ও প্রিন্ট",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.PureBlackCardText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = com.example.ui.theme.CategoryColor9DeepTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

                    // Dynamic Promotional Banner Carousel (Auto-Sliding 16:9 Carousel from Firestore 'banners')
                    if (activePromotionalBanners.isNotEmpty()) {
                        item {
                            PromotionalBannerCarousel(
                                banners = activePromotionalBanners,
                                onInternalRouteClick = { route ->
                                    when {
                                        route == "submit_writing" -> onNavigateToSubmit()
                                        route == "ebook_list" -> onNavigateToEbooks()
                                        route == "plan_selection" -> onNavigateToPlanSelection()
                                        route == "payment" -> onNavigateToPayment()
                                        route == "tutorial_list" -> onNavigateToTutorials()
                                        route == "calendar" -> onNavigateToCalendar()
                                        route == "saved_writings" -> onNavigateToSaved()
                                        route == "search" -> onNavigateToSearch()
                                        route == "my_submissions" -> onNavigateToMySubmissions()
                                        route == "notifications" -> onNavigateToNotifications()
                                        route == "user_profile" -> onNavigateToProfile()
                                        route == "about_developer" -> onNavigateToAbout()
                                        route == "magic_box" -> onNavigateToMagicBox()
                                        route == "share_studio" -> onNavigateToShareStudio()
                                        route == "heart_world" -> onNavigateToHeartWorld()
                                        route == "success_world" -> onNavigateToSuccessWorld()
                                route.startsWith("reader/") -> {
                                    val wId = route.removePrefix("reader/").trim()
                                    if (wId.isNotBlank()) onNavigateToReader(wId)
                                }
                                route.startsWith("ebook_reader/") -> {
                                    val eId = route.removePrefix("ebook_reader/").trim()
                                    if (eId.isNotBlank()) onNavigateToEbookReader(eId)
                                }
                            }
                        },
                        onNavigateToBannerDetails = { banner ->
                            if (banner.id.isNotBlank()) {
                                onNavigateToBannerDetails(banner.id)
                            }
                        },
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                }
            }

            // Announcement Banner Section
            if (activeBanners.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        activeBanners.forEach { banner ->
                            BannerCard(banner = banner)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            // Scrolling Announcement Bar (Admin-Controlled, Right below Top Banner)
            if (activeAnnouncements.isNotEmpty()) {
                item {
                    ScrollingAnnouncementBar(announcements = activeAnnouncements)
                }
            }

            // Registration / Membership Plan Alert Section
            item {
                val isAdmin = currentUser?.isAdminUser() == true
                val isLifetime = currentUser?.isLifetimeAccess() == true
                val isMember = isAdmin || isLifetime || currentUser?.isMembershipActive() == true
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable {
                            if (currentUser == null) {
                                onNavigateToAuth()
                            } else if (isMember) {
                                onNavigateToProfile()
                            } else {
                                onNavigateToPlanSelection()
                            }
                        }
                        .testTag("registration_fee_banner"),
                    colors = CardDefaults.cardColors(
                        containerColor = com.example.ui.theme.PureWhiteCardBg
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.PremiumCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMember) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isMember) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isAdmin -> "অ্যাডমিন আজীবন সদস্যপদ (Lifetime Access) 👑"
                                    isLifetime -> "আজীবন নিবন্ধিত লেখক 🌿"
                                    isMember -> "সক্রিয় লেখক সদস্যপদ 🌿"
                                    else -> "সাহিত্যিক সদস্যপদ ও সাপোর্ট 🌿"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = com.example.ui.theme.PureBlackCardText
                            )
                            Text(
                                text = when {
                                    isAdmin -> "আপনি অ্যাডমিন হিসেবে আজীবন পূর্ণ অ্যাক্সেস ও আনলিমিটেড সাহিত্য প্রকাশের সুবিধা পাচ্ছেন। কোনো মেম্বারশিপ প্ল্যান বা পেমেন্টের প্রয়োজন নেই।"
                                    isLifetime -> "আপনার আজীবন সদস্যপদ সক্রিয়। যেকোনো সময় আনলিমিটেড সাহিত্য প্রকাশ করুন।"
                                    isMember -> "আপনার সক্রিয় প্ল্যান: ${currentUser?.effectiveDisplayPlanName() ?: "অনুমোদিত সদস্যপদ"}। নিয়মিত সাহিত্য প্রকাশ করুন।"
                                    else -> "অ্যাডমিন-নিয়ন্ত্রিত সদস্যপদ প্ল্যান নির্বাচন করুন অথবা স্বেচ্ছায় সহযোগিতা প্রদান করুন। বিশদ দেখতে ট্যাপ করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = com.example.ui.theme.PureBlackCardText
                            )
                        }
                    }
                }
            }

            // Live Calendar & Real-Time Clock Widget (Part 7 - 14)
            item {
                LiveCalendarWidget(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    onOpenFullCalendar = onNavigateToCalendar
                )
            }

            // Dynamic Categories Filter Bar (Part 1 - 4)
            item {
                CategoryFilterBar(
                    selectedCategory = selectedCategory,
                    onCategorySelected = { category ->
                        selectedCategory = category
                        if (category == "ইবুক") {
                            onNavigateToEbooks()
                        }
                    },
                    categories = categories,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            // ⭐ Featured Authors Section (রবীন্দ্রনাথ, নজরুল, জীবনানন্দ, জসীমউদ্দীন)
            if (featuredAuthors.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "📚 নির্বাচিত কবি ও সাহিত্য",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featuredAuthors) { author ->
                                FeaturedAuthorCard(
                                    author = author,
                                    onClick = { onNavigateToClassicAuthorProfile(author.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 📖 Classic Featured Literature Section
            if (featuredLiterature.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "📖 নির্বাচিত ক্লাসিক কবিতা ও রচনা",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featuredLiterature) { literature ->
                                ClassicLiteratureCard(
                                    literature = literature,
                                    onClick = { onNavigateToClassicReader(literature.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 🌿 New Writers (Local Writers) Section
            val newWritersList = approvedWritings.take(8) // Just an example, taking top 8 most recent
            if (newWritersList.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "🌿 নতুন লেখকদের লেখা",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.AppBengaliFontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(newWritersList) { writing ->
                                FeaturedWritingCard(
                                    writing = writing,
                                    onClick = { onNavigateToReader(writing.id) },
                                    onAuthorClick = { onNavigateToAuthorProfile(writing.authorEmail) }
                                )
                            }
                        }
                    }
                }
            }

            // 📚 Published Ebooks Section
            if (publishedEbooks.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "📚 নির্বাচিত ইবুক সংকলন",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = onNavigateToEbooks) {
                                Text("সবগুলো দেখুন →", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(publishedEbooks.take(6), key = { it.ebookId }) { ebook ->
                                Box(modifier = Modifier.width(170.dp)) {
                                    com.example.ui.screens.ebook.EbookCardItem(
                                        ebook = ebook,
                                        onReadClick = { onNavigateToEbookReader(ebook.ebookId) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 🎓 Video Tutorials Section
            if (publishedTutorials.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🎓 টিউটোরিয়াল",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(
                                onClick = onNavigateToTutorials,
                                modifier = Modifier.testTag("home_tutorials_view_all_btn")
                            ) {
                                Text("সব দেখুন →", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(publishedTutorials.take(5), key = { it.id }) { tut ->
                                Box(modifier = Modifier.width(280.dp)) {
                                    TutorialCardItem(
                                        tutorial = tut,
                                        onPlayInApp = { targetTut ->
                                            playingInAppTutorial = targetTut
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Literature Feed List Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedCategory) {
                            "সকল" -> "📝 সর্বশেষ প্রকাশিত লেখা"
                            "ইবুক" -> "📚 প্রকাশিত ইবুক সংকলন"
                            else -> "📚 $selectedCategory"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.AppBengaliFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (selectedCategory == "ইবুক") "${publishedEbooks.size + filteredWritings.size} টি" else "${filteredWritings.size} টি লেখা",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedCategory == "ইবুক") {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = onNavigateToEbooks) {
                                Text("লাইব্রেরি →", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Literature / Ebook Feed Items
            if (selectedCategory == "ইবুক") {
                if (publishedEbooks.isEmpty() && filteredWritings.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "বর্তমানে কোনো ইবুক পাওয়া যায়নি।",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onNavigateToEbooks,
                                    modifier = Modifier.testTag("empty_state_ebook_btn")
                                ) {
                                    Icon(imageVector = Icons.Default.MenuBook, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ইবুক বিভাগে যান")
                                }
                            }
                        }
                    }
                } else {
                    // Display Published Ebooks
                    items(publishedEbooks, key = { "feed_ebook_${it.ebookId}" }) { ebook ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            com.example.ui.screens.ebook.EbookCardItem(
                                ebook = ebook,
                                onReadClick = { onNavigateToEbookReader(ebook.ebookId) }
                            )
                        }
                    }
                    // Display any writings categorized as Ebook
                    items(filteredWritings, key = { it.id }) { writing ->
                        val resolvedAuthorPhoto = remember(writing, authorPhotoMap, currentUser) {
                            val authorIdKey = writing.authorId.trim()
                            val authorEmailKey = writing.authorEmail.trim().lowercase()
                            when {
                                authorIdKey.isNotBlank() && authorPhotoMap.containsKey(authorIdKey) -> authorPhotoMap[authorIdKey]
                                authorEmailKey.isNotBlank() && authorPhotoMap.containsKey(authorEmailKey) -> authorPhotoMap[authorEmailKey]
                                currentUser != null && (currentUser?.id == authorIdKey || currentUser?.email.equals(authorEmailKey, ignoreCase = true)) && !currentUser?.photoUrl.isNullOrBlank() -> currentUser?.photoUrl
                                writing.authorPhotoUrl.isNotBlank() && (writing.authorPhotoUrl.startsWith("http://") || writing.authorPhotoUrl.startsWith("https://")) -> writing.authorPhotoUrl
                                else -> null
                            }
                        }
                        PostCardWidget(
                            writing = writing,
                            currentUser = currentUser,
                            onClick = { onNavigateToReader(writing.id) },
                            onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                            onAuthorClick = { onNavigateToAuthorProfile(writing.authorEmail) },
                            authorPhotoOverride = resolvedAuthorPhoto
                        )
                    }
                }
            } else if (filteredWritings.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "এই বিভাগে এখনো কোনো লেখা নেই।",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onNavigateToSubmit,
                                modifier = Modifier.testTag("empty_state_submit_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Create, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রথম লেখাটি আপনি প্রকাশ করুন")
                            }
                        }
                    }
                }
            } else {
                items(filteredWritings, key = { it.id }) { writing ->
                    val resolvedAuthorPhoto = remember(writing, authorPhotoMap, currentUser) {
                        val authorIdKey = writing.authorId.trim()
                        val authorEmailKey = writing.authorEmail.trim().lowercase()
                        when {
                            authorIdKey.isNotBlank() && authorPhotoMap.containsKey(authorIdKey) -> authorPhotoMap[authorIdKey]
                            authorEmailKey.isNotBlank() && authorPhotoMap.containsKey(authorEmailKey) -> authorPhotoMap[authorEmailKey]
                            currentUser != null && (currentUser?.id == authorIdKey || currentUser?.email.equals(authorEmailKey, ignoreCase = true)) && !currentUser?.photoUrl.isNullOrBlank() -> currentUser?.photoUrl
                            writing.authorPhotoUrl.isNotBlank() && (writing.authorPhotoUrl.startsWith("http://") || writing.authorPhotoUrl.startsWith("https://")) -> writing.authorPhotoUrl
                            else -> null
                        }
                    }
                    PostCardWidget(
                        writing = writing,
                        currentUser = currentUser,
                        onClick = { onNavigateToReader(writing.id) },
                        onBookmarkToggle = { viewModel.toggleBookmark(writing.id) },
                        onAuthorClick = { onNavigateToAuthorProfile(writing.authorEmail) },
                        authorPhotoOverride = resolvedAuthorPhoto
                    )
                }
            }
        }
    }
    }

    playingInAppTutorial?.let { targetTutorial ->
        InAppVideoPlayerDialog(
            tutorial = targetTutorial,
            onDismiss = { playingInAppTutorial = null }
        )
    }

    com.example.service.DynamicAppUpdatePopupHost()
}
}

@Composable
fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String,
    accentColor: Color = com.example.ui.theme.OfficialColorSkyBlue
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Surface(
            shape = CircleShape,
            color = com.example.ui.theme.OfficialColorPureWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.PremiumCardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = com.example.ui.theme.OfficialColorBlack
        )
    }
}

@Composable
fun BannerCard(banner: AppBanner) {
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")) }
    val formattedDate = remember(banner.date) { sdf.format(Date(banner.date)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notice_banner_${banner.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "📢",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "এডমিন নোটিশ / ঘোষণা",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = com.example.ui.theme.PureBlackCardText
                    )
                }
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.PureBlackCardText
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = banner.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.AppBengaliFontFamily
                ),
                color = com.example.ui.theme.PureBlackCardText
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = banner.content,
                style = MaterialTheme.typography.bodyMedium,
                color = com.example.ui.theme.PureBlackCardText
            )

            if (banner.imageUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = banner.imageUrl,
                    contentDescription = banner.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun FeaturedWritingCard(writing: Writing, onClick: () -> Unit, onAuthorClick: () -> Unit = {}) {
    val safeCategory = if (writing.category.isNotBlank()) writing.category else "অন্যান্য"
    val categoryAccentColor = remember(safeCategory) {
        com.example.ui.theme.resolveCategoryNineColor(safeCategory)
    }
    Card(
        modifier = Modifier
            .width(260.dp)
            .height(180.dp)
            .clickable { onClick() }
            .testTag("featured_${writing.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.PureWhiteCardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            com.example.ui.theme.PureWhiteCardBg,
                            com.example.ui.theme.PureWhiteCardBg
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = categoryAccentColor.copy(alpha = 0.12f),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = safeCategory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = categoryAccentColor
                    )
                }
                Text(
                    text = writing.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = com.example.ui.theme.PureBlackCardText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = writing.content,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = com.example.ui.theme.PureBlackCardText
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "✍ ${writing.authorName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = com.example.ui.theme.PureBlackCardText,
                    modifier = Modifier.clickable { onAuthorClick() }.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun WritingCardItem(
    writing: Writing,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onAuthorClick: () -> Unit = {},
    authorPhotoOverride: String? = null
) {
    PostCardWidget(
        writing = writing,
        currentUser = null,
        onClick = onClick,
        onBookmarkToggle = onBookmarkToggle,
        onAuthorClick = onAuthorClick,
        authorPhotoOverride = authorPhotoOverride
    )
}

@Composable
private fun DrawerNavMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    val itemAccentColor = remember(title) {
        when {
            title.contains("লেখা জমা") -> com.example.ui.theme.OfficialColorSkyBlue
            title.contains("জাদুর বাক্স") -> com.example.ui.theme.OfficialColorPurple
            title.contains("শেয়ার স্টুডিও") -> com.example.ui.theme.OfficialColorSkyBlue
            title.contains("হৃদয়ের জগৎ") -> com.example.ui.theme.OfficialColorPink
            title.contains("সাফল্যের জগৎ") -> com.example.ui.theme.OfficialColorGreen
            title.contains("ইবুক") -> com.example.ui.theme.OfficialColorGolden
            title.contains("প্রশ্ন মেকার") -> com.example.ui.theme.OfficialColorYellow
            title.contains("সেভ করা") -> com.example.ui.theme.OfficialColorPurple
            title.contains("জমাকৃত") -> com.example.ui.theme.OfficialColorGreen
            title.contains("অনুসন্ধান") -> com.example.ui.theme.OfficialColorSkyBlue
            title.contains("নোটিফিকেশন") -> com.example.ui.theme.OfficialColorRed
            title.contains("ক্যালেন্ডার") -> com.example.ui.theme.OfficialColorRed
            title.contains("টিউটোরিয়াল") -> com.example.ui.theme.OfficialColorGolden
            title.contains("সদস্যপদ") -> com.example.ui.theme.OfficialColorPink
            title.contains("এডমিন") -> com.example.ui.theme.OfficialColorPurple
            title.contains("লগআউট") -> com.example.ui.theme.OfficialColorRed
            else -> com.example.ui.theme.OfficialColorBlack
        }
    }

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = itemAccentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                color = com.example.ui.theme.OfficialColorBlack,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = itemAccentColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, itemAccentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = badge,
                        color = itemAccentColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

internal const val HOME_TABLET_MAX_CONTENT_WIDTH_DP = 1040

@Composable
internal fun HomeAdaptiveBodyContainer(
    adaptiveSpec: com.example.ui.theme.AdaptiveLayoutSpec,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    content: androidx.compose.foundation.lazy.LazyListScope.(
        sectionHorizontalPadding: androidx.compose.ui.unit.Dp,
        cardBlockSpacing: androidx.compose.ui.unit.Dp
    ) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .background(com.example.ui.theme.DarkLitBgPrimary)
            .testTag("home_adaptive_viewport")
    ) {
        val homeMaxContentWidth = HOME_TABLET_MAX_CONTENT_WIDTH_DP.dp
        val tabletHorizontalInset = if (adaptiveSpec.isTablet && maxWidth > homeMaxContentWidth) {
            (maxWidth - homeMaxContentWidth) / 2f
        } else {
            0.dp
        }
        val sectionHorizontalPadding = if (adaptiveSpec.isTablet) 20.dp else 16.dp
        val cardBlockSpacing = if (adaptiveSpec.isTablet) 12.dp else 10.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_content_list"),
            contentPadding = PaddingValues(
                start = tabletHorizontalInset,
                end = tabletHorizontalInset,
                top = if (adaptiveSpec.isTablet) 6.dp else 0.dp,
                bottom = if (adaptiveSpec.isTablet) 32.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (adaptiveSpec.isTablet) 6.dp else 0.dp)
        ) {
            content(sectionHorizontalPadding, cardBlockSpacing)
        }
    }
}


