package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AdminAction
import com.example.data.model.AppBanner
import com.example.data.model.NotificationItem
import com.example.data.model.Payment
import com.example.data.model.User
import com.example.data.model.Writing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Writing::class,
        User::class,
        Payment::class,
        NotificationItem::class,
        AppBanner::class,
        AdminAction::class,
        com.example.data.model.FeaturedAuthor::class,
        com.example.data.model.FeaturedLiterature::class,
        com.example.data.model.MembershipPlan::class,
        com.example.data.model.InvoiceEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun writingDao(): WritingDao
    abstract fun userDao(): UserDao
    abstract fun paymentDao(): PaymentDao
    abstract fun notificationDao(): NotificationDao
    abstract fun appBannerDao(): AppBannerDao
    abstract fun adminActionDao(): AdminActionDao
    abstract fun featuredAuthorDao(): FeaturedAuthorDao
    abstract fun featuredLiteratureDao(): FeaturedLiteratureDao
    abstract fun membershipPlanDao(): MembershipPlanDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `featured_authors` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `shortBio` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `displayOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `featured_literature` (`id` TEXT NOT NULL, `authorId` TEXT NOT NULL, `authorName` TEXT NOT NULL, `title` TEXT NOT NULL, `type` TEXT NOT NULL, `content` TEXT NOT NULL, `excerpt` TEXT NOT NULL, `coverImageUrl` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `displayOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Rabindranath
                database.execSQL("INSERT OR REPLACE INTO featured_authors (id, name, photoUrl, shortBio, isActive, displayOrder, createdAt) VALUES ('author_rabindranath', 'রবীন্দ্রনাথ ঠাকুর', 'https://upload.wikimedia.org/wikipedia/commons/thumb/3/30/Rabindranath_Tagore_in_1909.jpg/800px-Rabindranath_Tagore_in_1909.jpg', 'বাঙালি পলিম্যাথ - কবি, ঔপন্যাসিক, নাট্যকার, প্রাবন্ধিক, দার্শনিক ও সুরকার।', 1, 1, 0)")
                
                // Nazrul
                database.execSQL("INSERT OR REPLACE INTO featured_authors (id, name, photoUrl, shortBio, isActive, displayOrder, createdAt) VALUES ('author_nazrul', 'কাজী নজরুল ইসলাম', 'https://upload.wikimedia.org/wikipedia/commons/thumb/c/ca/Kazi_Nazrul_Islam_1922.jpg/800px-Kazi_Nazrul_Islam_1922.jpg', 'বাংলাদেশের জাতীয় কবি ও বাংলার বিদ্রোহী কবি।', 1, 2, 0)")
                
                // Jibanananda
                database.execSQL("INSERT OR REPLACE INTO featured_authors (id, name, photoUrl, shortBio, isActive, displayOrder, createdAt) VALUES ('author_jibanananda', 'জীবনানন্দ দাশ', 'https://upload.wikimedia.org/wikipedia/commons/thumb/c/cb/Jibanananda_Das.jpg/800px-Jibanananda_Das.jpg', 'রবীন্দ্র-পরবর্তী যুগের অন্যতম প্রধান আধুনিক বাঙালি কবি ও লেখক।', 1, 3, 0)")
                
                // Jasimuddin
                database.execSQL("INSERT OR REPLACE INTO featured_authors (id, name, photoUrl, shortBio, isActive, displayOrder, createdAt) VALUES ('author_jasimuddin', 'জসীমউদ্দীন', 'https://upload.wikimedia.org/wikipedia/commons/thumb/d/db/Jasimuddin_1950.jpg/800px-Jasimuddin_1950.jpg', 'বাংলাদেশের পল্লীকবি হিসেবে খ্যাত।', 1, 4, 0)")

                // Literature - Rabindranath
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_rabi_1', 'author_rabindranath', 'রবীন্দ্রনাথ ঠাকুর', 'সোনার তরী', 'কবিতা', 'গগনে গরজে মেঘ, ঘন বরষা।\nকূলে একা বসে আছি, নাহি ভরসা।\nরাশি রাশি ভারা ভারা\nধান কাটা হল সারা,\nভরা নদী ক্ষুরধারা\nখরপরশা।\nকাটিতে কাটিতে ধান এল বরষা।', 'গগনে গরজে মেঘ, ঘন বরষা...', '', 1, 1, 0)")
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_rabi_2', 'author_rabindranath', 'রবীন্দ্রনাথ ঠাকুর', 'গীতাঞ্জলি (৩৫)', 'কবিতা', 'চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির,\nজ্ঞান যেথা মুক্ত, যেথা গৃহের প্রাচীর\nআপন প্রাঙ্গণতলে দিবসশর্বরী\nবসুধারে রাখে নাই খণ্ড ক্ষুদ্র করি,\nযেথা বাক্য হৃদয়ের উৎসমুখ হতে\nউচ্ছ্বসিয়া উঠে, যেথা নির্বারিত স্রোতে\nদেশে দেশে দিশে দিশে কর্মধারা ধায়\nঅজস্র সহস্রবিধ চরিতার্থতায়।', 'চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির...', '', 1, 2, 0)")

                // Literature - Nazrul
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_nazrul_1', 'author_nazrul', 'কাজী নজরুল ইসলাম', 'বিদ্রোহী', 'কবিতা', 'বল বীর-\nবল উন্নত মম শির!\nশির নেহারি আমারি, নত-শির ওই শিখর হিমাদ্রির!\nবল বীর-\nবল মহাবিশ্বের মহাকাশ ফাড়ি\nচন্দ্র সূর্য গ্রহ তারা ছাড়ি\nভূলোক দ্যুলোক গোলক ভেদিয়া\nখোদার আসন আরশ ছেদিয়া\nউঠিয়াছি চির-বিস্ময় আমি বিশ্ব-বিধাত্রীর!', 'বল বীর- বল উন্নত মম শির!...', '', 1, 3, 0)")
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_nazrul_2', 'author_nazrul', 'কাজী নজরুল ইসলাম', 'সাম্যবাদী', 'কবিতা', 'গাহি সাম্যের গান-\nযেখানে আসিয়া এক হয়ে গেছে সব বাধা-ব্যবধান,\nযেখানে মিশেছে হিন্দু-বৌদ্ধ-মুসলিম-ক্রীশ্চান।\nগাহি সাম্যের গান!\nকে তুমি?- পার্সী? জৈন? ইহুদী? সাঁওতাল, ভীল, গারো?\nকন্ফুসিয়াস্? চার্বাক-চেলা? বলে যাও, বল আরো!\nবন্ধু, যা-খুশি হও,\nপেটে পিঠে কাঁধে মগজে যা-খুশি পুঁথি ও কেতাব বও।', 'গাহি সাম্যের গান- যেখানে আসিয়া এক হয়ে গেছে...', '', 1, 4, 0)")

                // Literature - Jibanananda
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_jiban_1', 'author_jibanananda', 'জীবনানন্দ দাশ', 'বনলতা সেন', 'কবিতা', 'হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে,\nসিংহল সমুদ্র থেকে নিশীথের অন্ধকারে মালয় সাগরে\nঅনেক ঘুরেছি আমি; বিম্বিসার অশোকের ধূসর জগতে\nসেখানে ছিলাম আমি; আরো দূর অন্ধকারে বিদর্ভ নগরে;\nআমি ক্লান্ত প্রাণ এক, চারিদিকে জীবনের সমুদ্র সফেন,\nআমারে দু-দণ্ড শান্তি দিয়েছিল নাটোরের বনলতা সেন।', 'হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে...', '', 1, 5, 0)")
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_jiban_2', 'author_jibanananda', 'জীবনানন্দ দাশ', 'রূপসী বাংলা', 'কবিতা', 'বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ\nখুঁজিতে যাই না আর: অন্ধকারে জেগে উঠে ডুমুরের গাছে\nচেয়ে দেখি ছাতার মতন বড়ো পাতাটির নিচে বসে আছে\nভোরের দোয়েলপাখি—চারিদিকে চেয়ে দেখি পল্লবের স্তূপ\nজাম-বট-কাঁঠালের-হিজলের-অশথের করে আছে চুপ;\nফণীমনসার ঝোপে শটিবনে তাহাদের ছায়া পড়িয়াছে।', 'বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ...', '', 1, 6, 0)")

                // Literature - Jasimuddin
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_jasim_1', 'author_jasimuddin', 'জসীমউদ্দীন', 'কবর', 'কবিতা', 'ঐখানে তোর দাদীর কবর ডালিম গাছের তলে,\nতিরিশ বছর ভিজিয়ে রেখেছি দুই নয়নের জলে।\nএতটুকু তারে ঘরে এনেছিনু সোনার মতন মুখ,\nপুতুলের বিয়ে ভেঙে গেল বলে কেঁদে ভাসাইত বুক।\nএখানে সেখানে ঘুরিয়া ফিরিতে ভেবে হইতাম সারা,\nসারা বাড়ি ভরি এত সোনা মোর ছড়াইয়া দিল কারা।', 'ঐখানে তোর দাদীর কবর ডালিম গাছের তলে...', '', 1, 7, 0)")
                database.execSQL("INSERT OR REPLACE INTO featured_literature (id, authorId, authorName, title, type, content, excerpt, coverImageUrl, isActive, displayOrder, createdAt) VALUES ('lit_jasim_2', 'author_jasimuddin', 'জসীমউদ্দীন', 'নিমন্ত্রণ', 'কবিতা', 'তুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়,\nগাছের ছায়ায় লতায় পাতায় উদাসী বনের বায়;\nমায়া মমতায় জড়াজড়ি করি\nমোর গেহখানি রহিয়াছে ভরি,\nমায়ের বুকেতে, বোনের আদরে, ভাইয়ের স্নেহের ছায়,\nতুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়?', 'তুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়...', '', 1, 8, 0)")
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `writings` ADD COLUMN `authorId` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `senderName` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `senderMobileOrUpi` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `isThirdPartyPayment` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `paymentDate` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `paymentTime` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `adminMessage` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `writings` ADD COLUMN `commentCount` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `users` ADD COLUMN `hasPaidRegistration` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `lastVoluntaryPaymentDate` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Payments plan snapshot
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `planId` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `planName` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `planDurationMonths` INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `planDurationDays` INTEGER NOT NULL DEFAULT 30")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `membershipStartAt` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `payments` ADD COLUMN `membershipExpiresAt` INTEGER NOT NULL DEFAULT 0")

                // Users membership snapshot
                database.execSQL("ALTER TABLE `users` ADD COLUMN `activePlanId` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `activePlanName` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `membershipStartAt` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `membershipExpiresAt` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `activePaymentId` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `users` ADD COLUMN `membershipStatus` TEXT NOT NULL DEFAULT ''")

                // Membership Plans table
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `membership_plans` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `price` REAL NOT NULL, `durationMonths` INTEGER NOT NULL DEFAULT 1, `durationDays` INTEGER NOT NULL DEFAULT 30, `description` TEXT NOT NULL DEFAULT '', `isActive` INTEGER NOT NULL DEFAULT 1, `isAvailable` INTEGER NOT NULL DEFAULT 1, `displayOrder` INTEGER NOT NULL DEFAULT 1, `updatedAt` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `users` ADD COLUMN `profileImageBase64` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invoices` (" +
                        "`invoiceId` TEXT NOT NULL, " +
                        "`invoiceNumber` TEXT NOT NULL, " +
                        "`conflictAlternateNumber` TEXT NOT NULL, " +
                        "`creatorUid` TEXT NOT NULL, " +
                        "`creatorName` TEXT NOT NULL, " +
                        "`creatorEmail` TEXT NOT NULL, " +
                        "`creatorRoleSnapshot` TEXT NOT NULL, " +
                        "`invoiceClassification` TEXT NOT NULL, " +
                        "`isOfficialOrganizationInvoice` INTEGER NOT NULL, " +
                        "`organizationInvoiceApproved` INTEGER NOT NULL, " +
                        "`approvedByAdminUid` TEXT NOT NULL, " +
                        "`approvedByAdminEmail` TEXT NOT NULL, " +
                        "`approvedAt` INTEGER NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`paymentStatus` TEXT NOT NULL, " +
                        "`paymentMethod` TEXT NOT NULL, " +
                        "`transactionReference` TEXT NOT NULL, " +
                        "`templateId` TEXT NOT NULL, " +
                        "`customerName` TEXT NOT NULL, " +
                        "`customerPhone` TEXT NOT NULL, " +
                        "`customerEmail` TEXT NOT NULL, " +
                        "`customerAddress` TEXT NOT NULL, " +
                        "`customerOrganization` TEXT NOT NULL, " +
                        "`lineItemsJson` TEXT NOT NULL, " +
                        "`subtotalPaisa` INTEGER NOT NULL, " +
                        "`discountPaisa` INTEGER NOT NULL, " +
                        "`discountLabel` TEXT NOT NULL, " +
                        "`extraChargesPaisa` INTEGER NOT NULL, " +
                        "`extraChargesLabel` TEXT NOT NULL, " +
                        "`taxPaisa` INTEGER NOT NULL, " +
                        "`grandTotalPaisa` INTEGER NOT NULL, " +
                        "`paidAmountPaisa` INTEGER NOT NULL, " +
                        "`dueAmountPaisa` INTEGER NOT NULL, " +
                        "`amountInWordsBn` TEXT NOT NULL, " +
                        "`issueDateMillis` INTEGER NOT NULL, " +
                        "`dueDateMillis` INTEGER NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "`termsAndConditions` TEXT NOT NULL, " +
                        "`cancelReason` TEXT NOT NULL, " +
                        "`cancelledByUid` TEXT NOT NULL, " +
                        "`cancelledAt` INTEGER NOT NULL, " +
                        "`supersedesInvoiceId` TEXT NOT NULL, " +
                        "`revision` INTEGER NOT NULL, " +
                        "`syncStatus` TEXT NOT NULL, " +
                        "`lastSyncError` TEXT NOT NULL, " +
                        "`lastSyncedAt` INTEGER NOT NULL, " +
                        "`deviceId` TEXT NOT NULL, " +
                        "`localPdfPath` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`invoiceId`))"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_creatorUid` ON `invoices` (`creatorUid`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_invoiceNumber` ON `invoices` (`invoiceNumber`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_status` ON `invoices` (`status`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_syncStatus` ON `invoices` (`syncStatus`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_createdAt` ON `invoices` (`createdAt`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sahityer_ichheghuri_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val context: Context
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database)
                    }
                }
            }
        }

        private suspend fun populateInitialData(db: AppDatabase) {
            val sampleWritings = listOf(
                Writing(
                    id = "init_writing_1",
                    title = "নির্ঝরের স্বপ্নভঙ্গ",
                    category = "কবিতা",
                    authorName = "রবীন্দ্রনাথ ঠাকুর",
                    authorEmail = "rabindranath@bengal.org",
                    authorBio = "বিশ্বকবি রবীন্দ্রনাথ ঠাকুর, নোবেলজয়ী সাহিত্যিক।",
                    authorLocation = "জোড়াসাঁকো, কলকাতা",
                    content = """আজি এ প্রভাতে রবির কর
কেমনে পশিল প্রাণের পর,
কেমনে পশিল গুহার আঁধারে প্রভাতপাখির গান!
না জানি কেন রে এতদিন পরে জাগিয়া উঠিল প্রাণ।
জাগিয়া উঠেছে প্রাণ,
ওরে উথলি উঠেছে বারি,
ওরে প্রাণের বাসনা প্রাণের আবেগ রুধিয়া রাখিতে নারি।
থরথর করি কাঁপিছে ভূধর,
ঝরঝর করি ঝরিছে নির্ঝর,
আকুল হইয়া বহিয়া চলেছে ভূধরের গাত্র কাটি।
জয় জয় গান গাহিছে নদী,
সাগরে মিলাবে জাগিয়া যদি—
কেমনে বাঁধিয়া রাখিবি ওরে,
কেমনে রাখিব আঁটি!""",
                    status = Writing.STATUS_APPROVED,
                    isFeatured = true,
                    isTrending = true,
                    views = 1240,
                    likes = 310
                ),
                Writing(
                    id = "init_writing_2",
                    title = "বিদ্রোহী",
                    category = "কবিতা",
                    authorName = "কাজী নজরুল ইসলাম",
                    authorEmail = "nazrul@bengal.org",
                    authorBio = "জাতীয় কবি কাজী নজরুল ইসলাম, সাম্যবাদ ও বিদ্রোহের মহান কবি।",
                    authorLocation = "চুরুলিয়া, আসানসোল",
                    content = """বল বীর—
বল উন্নত মম শির!
শির নেহারি’ আমারি নতশির ঐ শিখর হিমাদ্রির!
বল বীর—
বল মহাবিশ্বের মহাকাশ ফাড়ি’
চন্দ্র সূর্য গ্রহ তারা চারি’
ভূলোক দ্যুলোক গোলক ভেদিয়া,
খোদার আসন ‘আরশ’ ছেদিয়া,
উঠিয়াছি মহাবিশ্বের বিস্ময় আমি বিশ্ববিধাত্রীর!
মম ললাটে রুদ্র-ভগবান জ্বলে রাজ-রাজটীকা দীপ্ত জয়শ্রীর!""",
                    status = Writing.STATUS_APPROVED,
                    isFeatured = true,
                    isTrending = true,
                    views = 1890,
                    likes = 512
                ),
                Writing(
                    id = "init_writing_3",
                    title = "বনলতা সেন",
                    category = "প্রেম",
                    authorName = "জীবনানন্দ দাশ",
                    authorEmail = "jibanananda@bengal.org",
                    authorBio = "রূপসী বাংলার কবি জীবনানন্দ দাশ।",
                    authorLocation = "বরিশাল",
                    content = """হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে,
সিংহলা সমুদ্র থেকে নিশীথের অন্ধকারে মালয় সাগরে
অনেক ঘুরেছি আমি; বিম্বিসার অজাতশত্রুর ধূসর জগতে
সেখানে ছিলাম আমি; আরও দূর অন্ধকারে বিদর্ভ নগরে;
আমি ক্লান্ত প্রাণ এক, চারিপাশে জীবনের সমুদ্র ফেনিল,
আমারে দু-দণ্ড শান্তি দিয়েছিল নাটোরের বনলতা সেন।""",
                    status = Writing.STATUS_APPROVED,
                    isFeatured = true,
                    views = 980,
                    likes = 240
                ),
                Writing(
                    id = "init_writing_4",
                    title = "একুশের স্মৃতিকথা",
                    category = "স্মৃতিকথা",
                    authorName = "আব্দুল গফফার চৌধুরী",
                    authorEmail = "gaffar@bengal.org",
                    authorBio = "প্রখ্যাত ভাষা আন্দোলন কর্মী ও সাহিত্যিক।",
                    authorLocation = "বরিশাল",
                    content = """আমার ভাইয়ের রক্তে রাঙানো একুশে ফেব্রুয়ারি
আমি কি ভুলিতে পারি।
ছেলেহারা শত মায়ের অশ্রু গড়া এ ফেব্রুয়ারি
আমি কি ভুলিতে পারি।
আমার সোনার দেশের রক্তে রাঙানো একুশে ফেব্রুয়ারি
আমি কি ভুলিতে পারি।""",
                    status = Writing.STATUS_APPROVED,
                    views = 760,
                    likes = 180
                ),
                Writing(
                    id = "init_writing_5",
                    title = "সাম্যের ডাক",
                    category = "সামাজিক",
                    authorName = "বি. এইচ. মণ্ডল",
                    authorEmail = "baborhossain225@gmail.com",
                    authorBio = "সাহিত্যের ইচ্ছেঘুড়ি প্ল্যাটফর্মের প্রতিষ্ঠাতা ও অনুরাগী লেখক।",
                    authorLocation = "পলাশী, নদীয়া",
                    authorPhone = "08609374806",
                    content = """সমাজ গড়তে মানুষের সাথে মানুষের ভালোবাসার বন্ধন প্রয়োজন।
হিংসা ও বিদ্বেষ ভুলে আমরা যদি একে অপরের পাশে দাঁড়াই, তবেই গড়ে উঠবে একটি সুন্দর ও সমৃদ্ধ পৃথিবী।
সাহিত্যের হাত ধরে মানুষ মানুষের হৃদয়কে স্পর্শ করে, দূর করে মনের অনৈক্য।""",
                    status = Writing.STATUS_APPROVED,
                    isFeatured = true,
                    views = 1120,
                    likes = 290
                ),
                Writing(
                    id = "init_writing_6",
                    title = "ইসলাম ও নৈতিক সাহিত্য",
                    category = "ইসলামিক",
                    authorName = "মাওলানা নূর মোহাম্মদ",
                    authorEmail = "noor@islamiclit.org",
                    authorBio = "ইসলামিক গবেষণা ও সাহিত্য চর্চাকারী।",
                    authorLocation = "কলকাতা",
                    content = """ইসলামের শিক্ষা মানুষের চরিত্র গঠনে এবং সৎ পথের দিশা দিতে অতুলনীয়।
সত্য, ন্যায় ও সহমর্মিতার বার্তা ছড়িয়ে দেওয়া সাহিত্যের অন্যতম মূল উদ্দেশ্য। কুরআনের বাণী ও হাদিসের আলোকে জীবনকে সুন্দরভাবে সাজানোর প্রেরণা দেয় ইসলামিক সাহিত্য।""",
                    status = Writing.STATUS_APPROVED,
                    views = 850,
                    likes = 210
                )
            )

            db.writingDao().insertWritings(sampleWritings)

            val rabindranath = com.example.data.model.FeaturedAuthor(
                id = "author_rabindranath",
                name = "রবীন্দ্রনাথ ঠাকুর",
                photoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/30/Rabindranath_Tagore_in_1909.jpg/800px-Rabindranath_Tagore_in_1909.jpg",
                shortBio = "বাঙালি পলিম্যাথ - কবি, ঔপন্যাসিক, নাট্যকার, প্রাবন্ধিক, দার্শনিক ও সুরকার।",
                displayOrder = 1
            )
            val nazrul = com.example.data.model.FeaturedAuthor(
                id = "author_nazrul",
                name = "কাজী নজরুল ইসলাম",
                photoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/ca/Kazi_Nazrul_Islam_1922.jpg/800px-Kazi_Nazrul_Islam_1922.jpg",
                shortBio = "বাংলাদেশের জাতীয় কবি ও বাংলার বিদ্রোহী কবি।",
                displayOrder = 2
            )
            val jibanananda = com.example.data.model.FeaturedAuthor(
                id = "author_jibanananda",
                name = "জীবনানন্দ দাশ",
                photoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/cb/Jibanananda_Das.jpg/800px-Jibanananda_Das.jpg",
                shortBio = "রবীন্দ্র-পরবর্তী যুগের অন্যতম প্রধান আধুনিক বাঙালি কবি ও লেখক।",
                displayOrder = 3
            )
            val jasimuddin = com.example.data.model.FeaturedAuthor(
                id = "author_jasimuddin",
                name = "জসীমউদ্দীন",
                photoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/db/Jasimuddin_1950.jpg/800px-Jasimuddin_1950.jpg",
                shortBio = "বাংলাদেশের পল্লীকবি হিসেবে খ্যাত।",
                displayOrder = 4
            )
            
            db.featuredAuthorDao().insertAuthor(rabindranath)
            db.featuredAuthorDao().insertAuthor(nazrul)
            db.featuredAuthorDao().insertAuthor(jibanananda)
            db.featuredAuthorDao().insertAuthor(jasimuddin)

            val initialLiteratures = listOf(
                com.example.data.model.FeaturedLiterature(
                    id = "lit_rabi_1",
                    authorId = "author_rabindranath",
                    authorName = "রবীন্দ্রনাথ ঠাকুর",
                    title = "সোনার তরী",
                    type = "কবিতা",
                    content = "গগনে গরজে মেঘ, ঘন বরষা।\nকূলে একা বসে আছি, নাহি ভরসা।\nরাশি রাশি ভারা ভারা\nধান কাটা হল সারা,\nভরা নদী ক্ষুরধারা\nখরপরশা।\nকাটিতে কাটিতে ধান এল বরষা।",
                    excerpt = "গগনে গরজে মেঘ, ঘন বরষা...",
                    displayOrder = 1
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_rabi_2",
                    authorId = "author_rabindranath",
                    authorName = "রবীন্দ্রনাথ ঠাকুর",
                    title = "গীতাঞ্জলি (৩৫)",
                    type = "কবিতা",
                    content = "চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির,\nজ্ঞান যেথা মুক্ত, যেথা গৃহের প্রাচীর\nআপন প্রাঙ্গণতলে দিবসশর্বরী\nবসুধারে রাখে নাই খণ্ড ক্ষুদ্র করি,\nযেথা বাক্য হৃদয়ের উৎসমুখ হতে\nউচ্ছ্বসিয়া উঠে, যেথা নির্বারিত স্রোতে\nদেশে দেশে দিশে দিশে কর্মধারা ধায়\nঅজস্র সহস্রবিধ চরিতার্থতায়।",
                    excerpt = "চিত্ত যেথা ভয়শূন্য, উচ্চ যেথা শির...",
                    displayOrder = 2
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_nazrul_1",
                    authorId = "author_nazrul",
                    authorName = "কাজী নজরুল ইসলাম",
                    title = "বিদ্রোহী",
                    type = "কবিতা",
                    content = "বল বীর-\nবল উন্নত মম শির!\nশির নেহারি আমারি, নত-শির ওই শিখর হিমাদ্রির!\nবল বীর-\nবল মহাবিশ্বের মহাকাশ ফাড়ি\nচন্দ্র সূর্য গ্রহ তারা ছাড়ি\nভূলোক দ্যুলোক গোলক ভেদিয়া\nখোদার আসন আরশ ছেদিয়া\nউঠিয়াছি চির-বিস্ময় আমি বিশ্ব-বিধাত্রীর!",
                    excerpt = "বল বীর- বল উন্নত মম শির!...",
                    displayOrder = 3
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_nazrul_2",
                    authorId = "author_nazrul",
                    authorName = "কাজী নজরুল ইসলাম",
                    title = "সাম্যবাদী",
                    type = "কবিতা",
                    content = "গাহি সাম্যের গান-\nযেখানে আসিয়া এক হয়ে গেছে সব বাধা-ব্যবধান,\nযেখানে মিশেছে হিন্দু-বৌদ্ধ-মুসলিম-ক্রীশ্চান।\nগাহি সাম্যের গান!\nকে তুমি?- পার্সী? জৈন? ইহুদী? সাঁওতাল, ভীল, গারো?\nকন্ফুসিয়াস্? চার্বাক-চেলা? বলে যাও, বল আরো!\nবন্ধু, যা-খুশি হও,\nপেটে পিঠে কাঁধে মগজে যা-খুশি পুঁথি ও কেতাব বও।",
                    excerpt = "গাহি সাম্যের গান- যেখানে আসিয়া এক হয়ে গেছে...",
                    displayOrder = 4
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_jiban_1",
                    authorId = "author_jibanananda",
                    authorName = "জীবনানন্দ দাশ",
                    title = "বনলতা সেন",
                    type = "কবিতা",
                    content = "হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে,\nসিংহল সমুদ্র থেকে নিশীথের অন্ধকারে মালয় সাগরে\nঅনেক ঘুরেছি আমি; বিম্বিসার অশোকের ধূসর জগতে\nসেখানে ছিলাম আমি; আরো দূর অন্ধকারে বিদর্ভ নগরে;\nআমি ক্লান্ত প্রাণ এক, চারিদিকে জীবনের সমুদ্র সফেন,\nআমারে দু-দণ্ড শান্তি দিয়েছিল নাটোরের বনলতা সেন।",
                    excerpt = "হাজার বছর ধরে আমি পথ হাঁটিতেছি পৃথিবীর পথে...",
                    displayOrder = 5
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_jiban_2",
                    authorId = "author_jibanananda",
                    authorName = "জীবনানন্দ দাশ",
                    title = "রূপসী বাংলা",
                    type = "কবিতা",
                    content = "বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ\nখুঁজিতে যাই না আর: অন্ধকারে জেগে উঠে ডুমুরের গাছে\nচেয়ে দেখি ছাতার মতন বড়ো পাতাটির নিচে বসে আছে\nভোরের দোয়েলপাখি—চারিদিকে চেয়ে দেখি পল্লবের স্তূপ\nজাম-বট-কাঁঠালের-হিজলের-অশথের করে আছে চুপ;\nফণীমনসার ঝোপে শটিবনে তাহাদের ছায়া পড়িয়াছে।",
                    excerpt = "বাংলার মুখ আমি দেখিয়াছি, তাই আমি পৃথিবীর রূপ...",
                    displayOrder = 6
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_jasim_1",
                    authorId = "author_jasimuddin",
                    authorName = "জসীমউদ্দীন",
                    title = "কবর",
                    type = "কবিতা",
                    content = "ঐখানে তোর দাদীর কবর ডালিম গাছের তলে,\nতিরিশ বছর ভিজিয়ে রেখেছি দুই নয়নের জলে।\nএতটুকু তারে ঘরে এনেছিনু সোনার মতন মুখ,\nপুতুলের বিয়ে ভেঙে গেল বলে কেঁদে ভাসাইত বুক।\nএখানে সেখানে ঘুরিয়া ফিরিতে ভেবে হইতাম সারা,\nসারা বাড়ি ভরি এত সোনা মোর ছড়াইয়া দিল কারা।",
                    excerpt = "ঐখানে তোর দাদীর কবর ডালিম গাছের তলে...",
                    displayOrder = 7
                ),
                com.example.data.model.FeaturedLiterature(
                    id = "lit_jasim_2",
                    authorId = "author_jasimuddin",
                    authorName = "জসীমউদ্দীন",
                    title = "নিমন্ত্রণ",
                    type = "কবিতা",
                    content = "তুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়,\nগাছের ছায়ায় লতায় পাতায় উদাসী বনের বায়;\nমায়া মমতায় জড়াজড়ি করি\nমোর গেহখানি রহিয়াছে ভরি,\nমায়ের বুকেতে, বোনের আদরে, ভাইয়ের স্নেহের ছায়,\nতুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়?",
                    excerpt = "তুমি যাবে ভাই যাবে মোর সাথে আমাদের ছোট গাঁয়...",
                    displayOrder = 8
                )
            )
            initialLiteratures.forEach { db.featuredLiteratureDao().insertLiterature(it) }
        }
    }
}
