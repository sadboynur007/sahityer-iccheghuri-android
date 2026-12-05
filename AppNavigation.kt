package com.example.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.profile.UserProfileScreen
import com.example.ui.screens.about.AboutDeveloperScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminLoginScreen
import com.example.ui.screens.admin.InitialAdminSetupScreen
import com.example.ui.screens.admin.SuperAdminPaymentViewerScreen
import com.example.ui.screens.auth.UserAuthScreen
import com.example.ui.screens.author.MySubmissionsScreen
import com.example.ui.screens.bookmarks.BookmarksScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.payment.PaymentScreen
import com.example.ui.screens.reader.ReaderScreen
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.submit.SubmitWritingScreen
import com.example.ui.screens.splash.SplashScreen
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()

    LaunchedEffect(currentUser?.id) {
        val activeUid = currentUser?.id?.takeIf { it.isNotBlank() }
        com.example.service.HighlightManager.getInstance(context).setActiveUserUid(activeUid)
        com.example.service.StreakManager.getInstance(context).setActiveUserUid(activeUid)
    }

    LaunchedEffect(key1 = true) {
        viewModel.userMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    viewModel = viewModel,
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onNavigateToSubmit = { navController.navigate(Screen.SubmitWriting.route) },
                    onNavigateToPayment = { navController.navigate(Screen.Payment.route) },
                    onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                    onNavigateToSaved = { navController.navigate(Screen.SavedWritings.route) },
                    onNavigateToMySubmissions = { navController.navigate(Screen.MySubmissions.route) },
                    onNavigateToAdmin = { 
                        val user = viewModel.currentUser.value
                        if (user != null && user.isAdminUser()) {
                            navController.navigate(Screen.AdminDashboard.route) {
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(Screen.AdminLogin.route) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateToAbout = { navController.navigate(Screen.AboutDeveloper.route) },
                    onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) },
                    onNavigateToProfile = { navController.navigate(Screen.UserProfile.route) },
                    onNavigateToAuth = { navController.navigate(Screen.UserAuth.route) },
                    onNavigateToAuthorProfile = { email -> 
                        if (email.isNotBlank()) navController.navigate(Screen.AuthorProfile.createRoute(email)) 
                    },
                    onNavigateToClassicAuthorProfile = { id -> 
                        if (id.isNotBlank()) navController.navigate(Screen.ClassicAuthorProfile.createRoute(id)) 
                    },
                    onNavigateToClassicReader = { id -> 
                        if (id.isNotBlank()) navController.navigate(Screen.ClassicReader.createRoute(id)) 
                    },
                    onNavigateToEbooks = { navController.navigate(Screen.EbookList.route) },
                    onNavigateToEbookReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.EbookReader.createRoute(id)) },
                    onNavigateToCalendar = { navController.navigate(Screen.Calendar.route) },
                    onNavigateToTutorials = { navController.navigate(Screen.TutorialList.route) },
                    onNavigateToPlanSelection = { navController.navigate(Screen.PlanSelection.route) },
                    onNavigateToMagicBox = { navController.navigate(Screen.MagicBox.route) },
                    onNavigateToShareStudio = { navController.navigate(Screen.ShareStudio.route) },
                    onNavigateToHeartWorld = { navController.navigate(Screen.HeartWorld.route) },
                    onNavigateToSuccessWorld = { navController.navigate(Screen.SuccessWorld.route) },
                    onNavigateToBannerDetails = { bannerId ->
                        if (bannerId.isNotBlank()) {
                            navController.navigate(Screen.PromotionalBannerDetails.createRoute(bannerId))
                        }
                    },
                    onNavigateToCategoryDetails = { categoryName ->
                        navController.navigate(Screen.CategoryDetails.createRoute(categoryName))
                    },
                    onNavigateToBookDetails = { bookType, itemId ->
                        if (itemId.isNotBlank()) {
                            navController.navigate(Screen.BookDetails.createRoute(bookType, itemId))
                        }
                    },
                    onNavigateToAuthorsDirectory = {
                        navController.navigate(Screen.AuthorsDirectory.route)
                    },
                    onNavigateToQuestionMaker = {
                        navController.navigate(Screen.QuestionMaker.route)
                    },
                    onNavigateToArchive = {
                        navController.navigate(Screen.LiteraryArchive.route)
                    },
                    onNavigateToInvoices = {
                        navController.navigate(Screen.InvoiceHub.route)
                    }
                )
            }

            composable(
                route = Screen.Reader.route,
                arguments = listOf(navArgument("writingId") { type = NavType.StringType })
            ) { backStackEntry ->
                val writingId = backStackEntry.arguments?.getString("writingId") ?: ""
                ReaderScreen(
                    writingId = writingId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToShareStudio = { writing ->
                        viewModel.openWritingInShareStudio(writing)
                        navController.navigate(Screen.ShareStudio.route)
                    },
                    onNavigateToArchive = {
                        navController.navigate(Screen.LiteraryArchive.route)
                    }
                )
            }

            composable(
                route = Screen.ClassicReader.route,
                arguments = listOf(navArgument("literatureId") { type = NavType.StringType })
            ) { backStackEntry ->
                val litId = backStackEntry.arguments?.getString("literatureId") ?: ""
                com.example.ui.screens.reader.ClassicReaderScreen(
                    literatureId = litId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToArchive = {
                        navController.navigate(Screen.LiteraryArchive.route)
                    }
                )
            }

            composable(Screen.SubmitWriting.route) {
                SubmitWritingScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToPayment = { navController.navigate(Screen.Payment.route) }
                )
            }

            composable(Screen.Payment.route) {
                PaymentScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.SavedWritings.route) {
                BookmarksScreen(
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.MySubmissions.route) {
                MySubmissionsScreen(
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.AdminLogin.route) {
                AdminLoginScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onAdminLoginSuccess = { 
                        navController.navigate(Screen.AdminDashboard.route) {
                            popUpTo(Screen.AdminLogin.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToInitialSetup = { navController.navigate(Screen.InitialAdminSetup.route) }
                )
            }

            composable(Screen.InitialAdminSetup.route) {
                InitialAdminSetupScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSetupSuccess = { 
                        navController.navigate(Screen.AdminDashboard.route) {
                            popUpTo(Screen.InitialAdminSetup.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.AdminDashboard.route) {
                AdminDashboardScreen(
                    viewModel = viewModel,
                    onBack = {
                        val popped = navController.popBackStack()
                        if (!popped) {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Home.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onLogout = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSuperAdminPayment = {
                        navController.navigate(Screen.SuperAdminPaymentViewer.route)
                    },
                    onNavigateToPdfBuilder = {
                        navController.navigate(Screen.SmartPdfBookBuilder.route)
                    },
                    onNavigateToInvoiceDetail = { invId ->
                        if (invId.isNotBlank()) navController.navigate(Screen.InvoiceDetail.createRoute(invId))
                    },
                    onNavigateToCreateInvoice = {
                        navController.navigate(Screen.InvoiceForm.createRoute())
                    }
                )
            }

            composable(Screen.UserAuth.route) {
                UserAuthScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onAuthSuccess = { 
                        val user = viewModel.currentUser.value
                        if (user != null && (user.isAdminUser() || user.isLifetimeAccess() || user.isMembershipActive())) {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.UserAuth.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(Screen.PlanSelection.route) {
                                popUpTo(Screen.UserAuth.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(Screen.UserProfile.route) {
                UserProfileScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToMySubmissions = { navController.navigate(Screen.MySubmissions.route) },
                    onNavigateToPayment = { navController.navigate(Screen.Payment.route) },
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onNavigateToSubmit = { navController.navigate(Screen.SubmitWriting.route) },
                    onLogout = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSuperAdminPayment = {
                        navController.navigate(Screen.SuperAdminPaymentViewer.route)
                    },
                    onNavigateToArchive = {
                        navController.navigate(Screen.LiteraryArchive.route)
                    },
                    onNavigateToInvoices = {
                        navController.navigate(Screen.InvoiceHub.route)
                    }
                )
            }

            composable(Screen.SuperAdminPaymentViewer.route) {
                SuperAdminPaymentViewerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.AuthorProfile.route,
                arguments = listOf(navArgument("authorEmail") { type = NavType.StringType })
            ) { backStackEntry ->
                val email = backStackEntry.arguments?.getString("authorEmail") ?: ""
                com.example.ui.screens.author.AuthorProfileScreen(
                    authorEmail = email,
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.ClassicAuthorProfile.route,
                arguments = listOf(navArgument("authorId") { type = NavType.StringType })
            ) { backStackEntry ->
                val authorId = backStackEntry.arguments?.getString("authorId") ?: ""
                com.example.ui.screens.author.ClassicAuthorProfileScreen(
                    authorId = authorId,
                    viewModel = viewModel,
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.ClassicReader.createRoute(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.AboutDeveloper.route) {
                AboutDeveloperScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Notifications.route) {
                NotificationsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.EbookList.route) {
                com.example.ui.screens.ebook.EbookListScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToReader = { ebookId ->
                        if (ebookId.isNotBlank()) navController.navigate(Screen.EbookReader.createRoute(ebookId))
                    },
                    onNavigateToPdfBuilder = {
                        viewModel.openEbookInPdfBuilder(null)
                        navController.navigate(Screen.SmartPdfBookBuilder.route)
                    }
                )
            }

            composable(
                route = Screen.EbookReader.route,
                arguments = listOf(navArgument("ebookId") { type = NavType.StringType })
            ) { backStackEntry ->
                val ebookId = backStackEntry.arguments?.getString("ebookId") ?: ""
                com.example.ui.screens.ebook.EbookReaderScreen(
                    ebookId = ebookId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToPdfBuilder = {
                        navController.navigate(Screen.SmartPdfBookBuilder.route)
                    },
                    onNavigateToArchive = {
                        navController.navigate(Screen.LiteraryArchive.route)
                    }
                )
            }

            composable(Screen.Calendar.route) {
                com.example.ui.screens.calendar.CalendarScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.TutorialList.route) {
                com.example.ui.screens.tutorial.TutorialListScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.PlanSelection.route) {
                com.example.ui.screens.membership.MembershipPlanSelectionScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onPlanActivated = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToPayment = { planId ->
                        viewModel.selectPlanForPayment(planId)
                        navController.navigate(Screen.Payment.route)
                    }
                )
            }

            composable(Screen.MagicBox.route) {
                com.example.ui.screens.magicbox.MagicBoxScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToWriteWithPrompt = { title, category, starter ->
                        viewModel.setMagicBoxWritingPrompt(title, category, starter)
                        navController.navigate(Screen.SubmitWriting.route)
                    }
                )
            }

            composable(Screen.ShareStudio.route) {
                com.example.ui.screens.sharestudio.ShareStudioScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.HeartWorld.route) {
                com.example.ui.screens.heartworld.HeartWorldScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToReader = { id -> if (id.isNotBlank()) navController.navigate(Screen.Reader.createRoute(id)) },
                    onNavigateToSuccessWorld = {
                        navController.navigate(Screen.SuccessWorld.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.SuccessWorld.route) {
                com.example.ui.screens.successworld.SuccessWorldScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToHeartWorld = {
                        navController.navigate(Screen.HeartWorld.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToPlanSelection = {
                        navController.navigate(Screen.PlanSelection.route)
                    }
                )
            }

            composable(Screen.SmartPdfBookBuilder.route) {
                com.example.ui.screens.ebook.SmartPdfBookBuilderScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToPlanSelection = {
                        navController.navigate(Screen.PlanSelection.route)
                    }
                )
            }

            composable(
                route = Screen.PromotionalBannerDetails.route,
                arguments = listOf(navArgument("bannerId") { type = NavType.StringType })
            ) { backStackEntry ->
                val bannerId = backStackEntry.arguments?.getString("bannerId") ?: ""
                val activePromotionalBanners by viewModel.activePromotionalBanners.collectAsState(initial = emptyList())
                val allPromotionalBanners by viewModel.allPromotionalBanners.collectAsState(initial = emptyList())
                val selectedBanner = remember(bannerId, activePromotionalBanners, allPromotionalBanners) {
                    activePromotionalBanners.find { it.id == bannerId }
                        ?: allPromotionalBanners.find { it.id == bannerId }
                }

                com.example.ui.widgets.PromotionalBannerDetailsScreen(
                    banner = selectedBanner,
                    onBack = { navController.popBackStack() },
                    onInternalRouteClick = { route ->
                        when {
                            route == "submit_writing" -> navController.navigate(Screen.SubmitWriting.route)
                            route == "ebook_list" -> navController.navigate(Screen.EbookList.route)
                            route == "plan_selection" -> navController.navigate(Screen.PlanSelection.route)
                            route == "payment" -> navController.navigate(Screen.Payment.route)
                            route == "tutorial_list" -> navController.navigate(Screen.TutorialList.route)
                            route == "calendar" -> navController.navigate(Screen.Calendar.route)
                            route == "saved_writings" -> navController.navigate(Screen.SavedWritings.route)
                            route == "search" -> navController.navigate(Screen.Search.route)
                            route == "my_submissions" -> navController.navigate(Screen.MySubmissions.route)
                            route == "notifications" -> navController.navigate(Screen.Notifications.route)
                            route == "user_profile" -> navController.navigate(Screen.UserProfile.route)
                            route == "about_developer" -> navController.navigate(Screen.AboutDeveloper.route)
                            route == "magic_box" -> navController.navigate(Screen.MagicBox.route)
                            route == "share_studio" -> navController.navigate(Screen.ShareStudio.route)
                            route == "heart_world" -> navController.navigate(Screen.HeartWorld.route)
                            route == "success_world" -> navController.navigate(Screen.SuccessWorld.route)
                            route == "question_maker" -> navController.navigate(Screen.QuestionMaker.route)
                            route.startsWith("reader/") -> {
                                val wId = route.removePrefix("reader/").trim()
                                if (wId.isNotBlank()) navController.navigate(Screen.Reader.createRoute(wId))
                            }
                            route.startsWith("ebook_reader/") -> {
                                val eId = route.removePrefix("ebook_reader/").trim()
                                if (eId.isNotBlank()) navController.navigate(Screen.EbookReader.createRoute(eId))
                            }
                        }
                    }
                )
            }

            composable(
                route = Screen.CategoryDetails.route,
                arguments = listOf(navArgument("categoryName") { type = NavType.StringType })
            ) { backStackEntry ->
                val decodedCategory = backStackEntry.arguments?.getString("categoryName")?.ifBlank { "সকল" } ?: "সকল"
                com.example.ui.screens.category.CategoryDetailsScreen(
                    initialCategory = decodedCategory,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToBookDetails = { bookType, itemId ->
                        if (itemId.isNotBlank()) {
                            navController.navigate(Screen.BookDetails.createRoute(bookType, itemId))
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAuthors = {
                        navController.navigate(Screen.AuthorsDirectory.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSearch = {
                        navController.navigate(Screen.Search.route)
                    },
                    onNavigateToProfile = {
                        val user = viewModel.currentUser.value
                        if (user != null) {
                            navController.navigate(Screen.UserProfile.route)
                        } else {
                            navController.navigate(Screen.UserAuth.route)
                        }
                    }
                )
            }

            composable(
                route = Screen.BookDetails.route,
                arguments = listOf(
                    navArgument("bookType") { type = NavType.StringType },
                    navArgument("itemId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val rawBookType = backStackEntry.arguments?.getString("bookType") ?: "writing"
                val decodedItemId = backStackEntry.arguments?.getString("itemId") ?: ""
                com.example.ui.screens.bookdetails.BookDetailsScreen(
                    bookType = rawBookType,
                    itemId = decodedItemId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToWritingReader = { writingId ->
                        if (writingId.isNotBlank()) {
                            navController.navigate(Screen.Reader.createRoute(writingId))
                        }
                    },
                    onNavigateToEbookReader = { ebookId ->
                        if (ebookId.isNotBlank()) {
                            navController.navigate(Screen.EbookReader.createRoute(ebookId))
                        }
                    },
                    onNavigateToAuthorProfile = { email ->
                        if (email.isNotBlank()) {
                            navController.navigate(Screen.AuthorProfile.createRoute(email))
                        }
                    },
                    onNavigateToPdfBuilder = {
                        navController.navigate(Screen.SmartPdfBookBuilder.route)
                    }
                )
            }

            composable(Screen.AuthorsDirectory.route) {
                com.example.ui.screens.author.AuthorsDirectoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToClassicAuthor = { authorId ->
                        if (authorId.isNotBlank()) {
                            navController.navigate(Screen.ClassicAuthorProfile.createRoute(authorId))
                        }
                    },
                    onNavigateToAuthorProfile = { email ->
                        if (email.isNotBlank()) {
                            navController.navigate(Screen.AuthorProfile.createRoute(email))
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCategories = {
                        navController.navigate(Screen.CategoryDetails.createRoute("সকল"))
                    },
                    onNavigateToSearch = {
                        navController.navigate(Screen.Search.route)
                    },
                    onNavigateToProfile = {
                        val user = viewModel.currentUser.value
                        if (user != null) {
                            navController.navigate(Screen.UserProfile.route)
                        } else {
                            navController.navigate(Screen.UserAuth.route)
                        }
                    }
                )
            }

            composable(Screen.QuestionMaker.route) {
                com.example.ui.screens.questionmaker.QuestionMakerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.LiteraryArchive.route) {
                com.example.ui.screens.archive.ArchiveScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToReader = { storyRef ->
                        val ref = storyRef.trim()
                        when {
                            ref.isBlank() -> {}
                            ref.startsWith("classic_reader/") -> {
                                val rawLitId = ref.removePrefix("classic_reader/").trim()
                                if (rawLitId.isNotBlank()) navController.navigate(Screen.ClassicReader.createRoute(rawLitId))
                            }
                            ref.startsWith("classic_") -> {
                                val rawLitId = ref.removePrefix("classic_").trim()
                                if (rawLitId.isNotBlank()) navController.navigate(Screen.ClassicReader.createRoute(rawLitId))
                            }
                            ref.startsWith("ebook_reader/") -> {
                                val rawEbookId = ref.removePrefix("ebook_reader/").trim()
                                if (rawEbookId.isNotBlank()) navController.navigate(Screen.EbookReader.createRoute(rawEbookId))
                            }
                            ref.startsWith("ebook_") -> {
                                val rawEbookId = ref.removePrefix("ebook_").trim()
                                if (rawEbookId.isNotBlank()) navController.navigate(Screen.EbookReader.createRoute(rawEbookId))
                            }
                            ref.startsWith("reader/") -> {
                                val rawWritingId = ref.removePrefix("reader/").trim()
                                if (rawWritingId.isNotBlank()) navController.navigate(Screen.Reader.createRoute(rawWritingId))
                            }
                            else -> {
                                navController.navigate(Screen.Reader.createRoute(ref))
                            }
                        }
                    }
                )
            }

            composable(Screen.InvoiceHub.route) {
                com.example.ui.screens.invoice.InvoiceMakerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onCreateNewInvoice = { cat ->
                        navController.navigate(Screen.InvoiceForm.createRoute(invoiceId = null, categoryId = cat?.id))
                    },
                    onOpenInvoiceDetail = { invId ->
                        if (invId.isNotBlank()) navController.navigate(Screen.InvoiceDetail.createRoute(invId))
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.UserAuth.route)
                    },
                    onOpenAdminPanel = {
                        val user = viewModel.currentUser.value
                        if (user != null && user.isAdminUser()) {
                            navController.navigate(Screen.AdminDashboard.route) { launchSingleTop = true }
                        } else {
                            navController.navigate(Screen.AdminLogin.route) { launchSingleTop = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.InvoiceForm.route,
                arguments = listOf(
                    navArgument("invoiceId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    },
                    navArgument("categoryId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val rawInvId = backStackEntry.arguments?.getString("invoiceId").orEmpty()
                val rawCatId = backStackEntry.arguments?.getString("categoryId").orEmpty()
                com.example.ui.screens.invoice.InvoiceFormScreen(
                    viewModel = viewModel,
                    editingInvoiceId = rawInvId.takeIf { it.isNotBlank() },
                    initialCategoryId = rawCatId.takeIf { it.isNotBlank() },
                    onBack = { navController.popBackStack() },
                    onSavedSuccess = { savedId ->
                        if (savedId.isNotBlank()) {
                            navController.navigate(Screen.InvoiceDetail.createRoute(savedId)) {
                                popUpTo(Screen.InvoiceForm.route) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = Screen.InvoiceDetail.route,
                arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
            ) { backStackEntry ->
                val decodedId = backStackEntry.arguments?.getString("invoiceId").orEmpty()
                com.example.ui.screens.invoice.InvoiceDetailScreen(
                    invoiceId = decodedId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEditDraft = { draftId ->
                        if (draftId.isNotBlank()) navController.navigate(Screen.InvoiceForm.createRoute(invoiceId = draftId))
                    },
                    onOpenRevisionDraft = { revDraftId ->
                        if (revDraftId.isNotBlank()) navController.navigate(Screen.InvoiceForm.createRoute(invoiceId = revDraftId))
                    }
                )
            }
        }
    }
}


