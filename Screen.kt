package com.example.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Reader : Screen("reader/{writingId}") {
        fun createRoute(writingId: String) = "reader/${android.net.Uri.encode(writingId.trim())}"
    }
    object ClassicReader : Screen("classic_reader/{literatureId}") {
        fun createRoute(literatureId: String) = "classic_reader/${android.net.Uri.encode(literatureId.trim())}"
    }
    object SubmitWriting : Screen("submit_writing")
    object Payment : Screen("payment")
    object Search : Screen("search")
    object SavedWritings : Screen("saved_writings")
    object MySubmissions : Screen("my_submissions")
    object AuthorProfile : Screen("author_profile/{authorEmail}") {
        fun createRoute(authorEmail: String) = "author_profile/${android.net.Uri.encode(authorEmail.trim())}"
    }
    object ClassicAuthorProfile : Screen("classic_author_profile/{authorId}") {
        fun createRoute(authorId: String) = "classic_author_profile/${android.net.Uri.encode(authorId.trim())}"
    }
    object AdminDashboard : Screen("admin_dashboard")
    object AdminLogin : Screen("admin_login")
    object InitialAdminSetup : Screen("initial_admin_setup")
    object UserAuth : Screen("user_auth")
    object UserProfile : Screen("user_profile")
    object AboutDeveloper : Screen("about_developer")
    object SuperAdminPaymentViewer : Screen("super_admin_payment_viewer")
    object Notifications : Screen("notifications")
    object Splash : Screen("splash")
    object EbookList : Screen("ebook_list")
    object EbookReader : Screen("ebook_reader/{ebookId}") {
        fun createRoute(ebookId: String) = "ebook_reader/${android.net.Uri.encode(ebookId.trim())}"
    }
    object Calendar : Screen("calendar")
    object TutorialList : Screen("tutorial_list")
    object PlanSelection : Screen("plan_selection")
    object MagicBox : Screen("magic_box")
    object ShareStudio : Screen("share_studio")
    object HeartWorld : Screen("heart_world")
    object SuccessWorld : Screen("success_world")
    object SmartPdfBookBuilder : Screen("smart_pdf_book_builder")
    object PromotionalBannerDetails : Screen("promotional_banner_details/{bannerId}") {
        fun createRoute(bannerId: String) = "promotional_banner_details/${android.net.Uri.encode(bannerId.trim())}"
    }
    object CategoryDetails : Screen("category_details/{categoryName}") {
        fun createRoute(categoryName: String): String {
            val encoded = android.net.Uri.encode(categoryName.ifBlank { "সকল" })
            return "category_details/$encoded"
        }
    }
    object BookDetails : Screen("book_details/{bookType}/{itemId}") {
        fun createRoute(bookType: String, itemId: String): String {
            val safeType = android.net.Uri.encode(bookType.ifBlank { "writing" })
            val safeId = android.net.Uri.encode(itemId)
            return "book_details/$safeType/$safeId"
        }
    }
    object AuthorsDirectory : Screen("authors_directory")
    object QuestionMaker : Screen("question_maker")
    object LiteraryArchive : Screen("literary_archive")
    object InvoiceHub : Screen("invoice_hub")
    object InvoiceForm : Screen("invoice_form?invoiceId={invoiceId}&categoryId={categoryId}") {
        fun createRoute(invoiceId: String? = null, categoryId: String? = null): String {
            val iPart = android.net.Uri.encode(invoiceId ?: "")
            val cPart = android.net.Uri.encode(categoryId ?: "")
            return "invoice_form?invoiceId=$iPart&categoryId=$cPart"
        }
    }
    object InvoiceDetail : Screen("invoice_detail/{invoiceId}") {
        fun createRoute(invoiceId: String): String {
            val safeId = android.net.Uri.encode(invoiceId)
            return "invoice_detail/$safeId"
        }
    }
}



