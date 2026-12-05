package com.example.ui.screens.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.widgets.kiteBreezeMotion
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.LiteratureRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutDeveloperScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showAccountDeletionInfoDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Developer Information & About") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_btn")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // App Branding Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "সাহিত্যের ইচ্ছেঘুড়ি অফিসিয়াল লোগো",
                            modifier = Modifier
                                .size(56.dp)
                                .kiteBreezeMotion(intensity = 0.90f)
                                .testTag("about_official_logo")
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "সাহিত্যের ইচ্ছেঘুড়ি",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = com.example.ui.theme.AppBengaliFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "সংস্করণ: ১.২.২৩ (Build 25 — Production)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "বাংলা ভাষার উদীয়মান ও প্রতিষ্ঠিত কবি, সাহিত্যিক, লেখক এবং প্রজ্ঞাবান পাঠকদের একটি সম্পূর্ণ নিরাপদ, আধুনিক ও সাহিত্যকেন্দ্রিক ডিজিটাল প্ল্যাটফর্ম।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Developer Information Section (EXACT MATCH FOR REQUIREMENTS #27)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Developer Information",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Developed By",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LiteratureRepository.DeveloperInfo.DEVELOPER_NAME,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Address:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LiteratureRepository.DeveloperInfo.ADDRESS,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Mobile:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LiteratureRepository.DeveloperInfo.MOBILE,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Email:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LiteratureRepository.DeveloperInfo.EMAIL,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Contact Actions
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${LiteratureRepository.DeveloperInfo.MOBILE}"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "কল করার জন্য কোনো উপযুক্ত অ্যাপ পাওয়া যায়নি।",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_dev_btn")
                        ) {
                            Text("কল করুন")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${LiteratureRepository.DeveloperInfo.EMAIL}"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "ইমেইল পাঠানোর জন্য কোনো অ্যাপ পাওয়া যায়নি।",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("email_dev_btn")
                        ) {
                            Text("ইমেইল পাঠান")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Play Store Compliance: Privacy, Terms & Data Safety Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "নীতিমালা ও আইনি নিরাপত্তা",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "গুগল প্লে স্টোর পলিসি ও ব্যবহারকারীর ব্যক্তিগত তথ্যের পূর্ণ সুরক্ষার লক্ষ্যে আমাদের স্বচ্ছ গোপনীয়তা ও শর্তাবলী প্রযোজ্য।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_privacy_btn")
                        ) {
                            Text("গোপনীয়তা নীতি")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = { showTermsDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_terms_btn")
                        ) {
                            Text("শর্তাবলী ও নিয়ম")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { showAccountDeletionInfoDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_account_deletion_btn")
                    ) {
                        Text("অ্যাকাউন্ট ও ডাটা মুছে ফেলার নির্দেশিকা")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Privacy Policy Dialog
        if (showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = { showPrivacyDialog = false },
                title = {
                    Text(
                        text = "গোপনীয়তা নীতি (Privacy Policy)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .verticalScroll(scroll)
                    ) {
                        Text(
                            text = "সাহিত্যের ইচ্ছেঘুড়ি (Sahityer Iccheghuri) ব্যবহারকারীদের গোপনীয়তাকে সর্বোচ্চ অগ্রাধিকার প্রদান করে।\n\n" +
                                    "১. সংগৃহীত তথ্য:\n" +
                                    "আমরা শুধুমাত্র ইউজার লগইন (গুগল সাইন-ইন / ইমেইল), লেখকের নাম, কলম নাম, ইমেইল ও প্রোফাইল ছবি সংগ্রহ করি যা অ্যাপে লেখালেখি ও যোগাযোগের জন্য প্রয়োজনীয়।\n\n" +
                                    "২. তথ্যের ব্যবহার:\n" +
                                    "আপনার তথ্য সাহিত্য প্রকাশ, লেখক পরিচিতি তৈরি ও নোটিফিকেশন পাঠানোর উদ্দেশ্যে ব্যবহৃত হয়। কোনো তৃতীয় পক্ষের বিজ্ঞাপনী নেটওয়ার্কের কাছে ব্যবহারকারীর ব্যক্তিগত তথ্য বিক্রয় বা হস্তান্তর করা হয় না।\n\n" +
                                    "৩. লোকাল ও ক্লাউড স্টোরেজ:\n" +
                                    "অফলাইনে সাহিত্য পড়ার সুবিধার জন্য ডিভাইসে লোকাল ডাটাবেস (Room DB) এবং ক্লাউডে সুরক্ষার জন্য Google Firebase (Firestore, Auth, Storage) ব্যবহৃত হয়।\n\n" +
                                    "৪. অ্যাকাউন্ট ও ডাটা ডিলিট করার অধিকার:\n" +
                                    "ব্যবহারকারী যেকোনো সময় প্রোফাইল স্ক্রিন থেকে সরাসরি 'অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলুন' বাটনে ক্লিক করে নিজের অ্যাকাউন্ট ও ব্যক্তিগত তথ্য তাৎক্ষণিকভাবে মুছে ফেলতে পারেন।\n\n" +
                                    "৫. যোগাযোগ:\n" +
                                    "গোপনীয়তা সংক্রান্ত যেকোনো প্রশ্নে যোগাযোগ করুন: baborhossain225@gmail.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPrivacyDialog = false }) {
                        Text("বুঝেছি")
                    }
                }
            )
        }

        // Terms Dialog
        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = {
                    Text(
                        text = "ব্যবহারের শর্তাবলী (Terms of Service)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .verticalScroll(scroll)
                    ) {
                        Text(
                            text = "সাহিত্যের ইচ্ছেঘুড়ি প্ল্যাটফর্মে স্বাগতম। এই প্ল্যাটফর্ম ব্যবহারে নিম্নলিখিত শর্তাবলী প্রযোজ্য:\n\n" +
                                    "১. সাহিত্যিক মৌলিকত্ব ও স্বত্বাধিকার:\n" +
                                    "প্ল্যাটফর্মে জমা দেওয়া প্রতিটি সাহিত্যকর্মের পূর্ণ মেধা ও কপিরাইট স্বত্ব লেখকের নিজস্ব। অন্য কারো লেখা নিজের নামে প্রকাশ করা সম্পূর্ণ নিষিদ্ধ।\n\n" +
                                    "২. নিষিদ্ধ বিষয়বস্তু:\n" +
                                    "কোনো প্রকার অশালীন, হিংসাত্মক, সাম্প্রদায়িক বা কারো মানহানিকর লেখা ও মন্তব্য কঠোরভাবে নিষিদ্ধ।\n\n" +
                                    "৩. এডমিন নিরীক্ষণ ও মডারেশন:\n" +
                                    "প্লে-স্টোর ইউজার জেনারেটেড কন্টেন্ট (UGC) পলিসি অনুসারে যে কোনো লেখা বা মন্তব্য প্রকাশের পূর্বে বা পরে কর্তৃপক্ষের নিরীক্ষণের মাধ্যমে গ্রহণ, সংশোধন বা বাতিল করার অধিকার সংরক্ষিত।\n\n" +
                                    "৪. রিপোর্ট করার সুযোগ:\n" +
                                    "পাঠকগণ যে কোনো আপত্তিজনক সাহিত্য বা মন্তব্যের বিরুদ্ধে 'রিপোর্ট' করার পূর্ণ অধিকার রাখেন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTermsDialog = false }) {
                        Text("সম্মত আছি")
                    }
                }
            )
        }

        // Account Deletion Info Dialog
        if (showAccountDeletionInfoDialog) {
            AlertDialog(
                onDismissRequest = { showAccountDeletionInfoDialog = false },
                title = {
                    Text(
                        text = "অ্যাকাউন্ট ও ডাটা মুছে ফেলা (Account Deletion)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = "গুগল প্লে স্টোর নীতি অনুযায়ী ব্যবহারকারীর অ্যাকাউন্ট মুছে ফেলার পূর্ণ অধিকার রয়েছে:\n\n" +
                                "১. ইন-অ্যাপ ডিলিট:\n" +
                                "আপনার প্রোফাইল পেজে গিয়ে নিচে থাকা 'অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলুন' বাটনে চাপ দিয়ে তাৎক্ষণিকভাবে আপনার একাউন্ট, প্রোফাইল ডাটা ও লগইন ক্রেডেনশিয়াল মুছে ফেলতে পারেন।\n\n" +
                                "২. রিমোট/ইমেইল আবেদন:\n" +
                                "আপনি যদি অ্যাপ ছাড়া সরাসরি অ্যাকাউন্ট ও তথ্য মোছার আবেদন জানাতে চান, তবে আপনার নিবন্ধিত ইমেইল থেকে baborhossain225@gmail.com ঠিকানায় 'Account Deletion Request' লিখে পাঠালে ৪৮ ঘণ্টার মধ্যে তা নিশ্চিত করা হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showAccountDeletionInfoDialog = false }) {
                        Text("ঠিক আছে")
                    }
                }
            )
        }
    }
}
