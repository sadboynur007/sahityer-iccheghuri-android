package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ShareStudioLinkConfig
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatOrange
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import androidx.compose.foundation.background
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShareStudioAdminTab(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val linkConfig by viewModel.shareStudioLinkConfig.collectAsState()

    val isAdmin = currentUser?.isAdminUser() == true

    LaunchedEffect(Unit) {
        viewModel.refreshShareStudioLinkConfig(force = true)
    }

    var testingLinkInput by remember(linkConfig.testingLink) {
        mutableStateOf(linkConfig.testingLink)
    }
    var publicLinkInput by remember(linkConfig.publicPlayStoreLink) {
        mutableStateOf(linkConfig.publicPlayStoreLink)
    }
    var useTestingMode by remember(linkConfig.useTestingLink) {
        mutableStateOf(linkConfig.useTestingLink)
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var verificationMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AdminPureWhiteTheme(accentColor = AdminCatBlue) {
        if (!isAdmin) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminWhiteBg)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = AdminCatRed,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "নিরাপত্তা ব্লক: শুধুমাত্র অনুমোদিত এডমিন শেয়ার স্টুডিওর লিঙ্ক সেটিংস পরিবর্তন করতে পারেন।",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminCatRed
                )
            }
            return@AdminPureWhiteTheme
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "🎨 ইচ্ছেঘুড়ি শেয়ার স্টুডিও — অ্যাপ লিঙ্ক ও ব্র্যান্ডিং নিয়ন্ত্রণ",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AdminCatBlue
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "নতুন APK/AAB বিল্ড ছাড়াই এখান থেকে বর্তমান Play Store লিঙ্ক বা Testing লিঙ্ক পরিবর্তন ও যাচাই করতে পারবেন।",
                style = MaterialTheme.typography.bodySmall,
                color = AdminSecondaryText
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Current Active Link Status Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_share_studio_active_link_card"),
                colors = adminWhiteCardColors(),
                elevation = adminWhiteCardElevation(),
                border = adminWhiteCardBorder(AdminBorderLight),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "বর্তমান সক্রিয় শেয়ার লিঙ্ক:",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminPrimaryText
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (linkConfig.useTestingLink) AdminCatOrange else AdminCatGreen
                        ) {
                            Text(
                                text = if (linkConfig.useTestingLink) "টেস্টিং লিঙ্ক মোড" else "পাবলিক প্লে স্টোর মোড",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = linkConfig.resolvedShareLink(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AdminCatBlue
                    )
                    if (linkConfig.updatedAt > 0L) {
                        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "সর্বশেষ আপডেট: ${fmt.format(Date(linkConfig.updatedAt))} (${linkConfig.updatedByAdminEmail.ifBlank { "Admin" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminSecondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Play Store Link", linkConfig.resolvedShareLink()))
                                Toast.makeText(context, "বর্তমান লিঙ্ক কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("admin_copy_active_link_btn")
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("লিঙ্ক কপি করুন")
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.refreshShareStudioLinkConfig(force = true)
                                verificationMessage = "রিমোট ও লোকাল কনফিগ থেকে বর্তমান সংরক্ষিত লিঙ্ক যাচাই করা হয়েছে: ${linkConfig.resolvedShareLink()}"
                            },
                            modifier = Modifier.testTag("admin_verify_saved_link_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সংরক্ষিত মান যাচাই")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Link Editor Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = adminWhiteCardColors(),
                elevation = adminWhiteCardElevation(),
                border = adminWhiteCardBorder(AdminBorderLight),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🔗 লিঙ্ক হালনাগাদ করুন (Admin Only)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminCatBlue
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = publicLinkInput,
                        onValueChange = {
                            publicLinkInput = it
                            validationError = null
                        },
                        label = { Text("পাবলিক প্লে স্টোর লিঙ্ক (Public Play Store URL) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_public_play_link_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = testingLinkInput,
                        onValueChange = {
                            testingLinkInput = it
                            validationError = null
                        },
                        label = { Text("টেস্টিং লিঙ্ক (Testing / Internal Track URL) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_testing_link_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "টেস্টিং লিঙ্ক সক্রিয় করুন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AdminPrimaryText
                            )
                            Text(
                                text = "চালু থাকলে শেয়ারের সময় টেস্টিং লিঙ্ক ব্যবহৃত হবে; বন্ধ থাকলে পাবলিক প্লে স্টোর লিঙ্ক ব্যবহৃত হবে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminSecondaryText
                            )
                        }
                        Switch(
                            checked = useTestingMode,
                            onCheckedChange = { useTestingMode = it },
                            modifier = Modifier.testTag("admin_use_testing_link_switch")
                        )
                    }

                    if (validationError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = adminWhiteCardColors(),
                            elevation = adminWhiteCardElevation(),
                            border = adminWhiteCardBorder(AdminCatRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_link_validation_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = AdminCatRed
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = validationError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminCatRed
                                )
                            }
                        }
                    }

                    if (verificationMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = adminWhiteCardColors(),
                            elevation = adminWhiteCardElevation(),
                            border = adminWhiteCardBorder(AdminCatGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_link_verification_success")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = AdminCatGreen
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = verificationMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminPrimaryText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                publicLinkInput = ShareStudioLinkConfig.DEFAULT_PLAY_STORE_LINK
                                testingLinkInput = ShareStudioLinkConfig.DEFAULT_PLAY_STORE_LINK
                                useTestingMode = false
                                validationError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reset_default_link_btn")
                        ) {
                            Text("ডিফল্ট লিঙ্কে ফেরান")
                        }

                        Button(
                            onClick = {
                                val (pubOk, pubErr) = ShareStudioLinkConfig.validateUrlWithMessage(publicLinkInput)
                                if (!pubOk) {
                                    validationError = "পাবলিক প্লে স্টোর লিঙ্ক সঠিক নয়: $pubErr"
                                    verificationMessage = null
                                    return@Button
                                }
                                val (testOk, testErr) = ShareStudioLinkConfig.validateUrlWithMessage(testingLinkInput)
                                if (!testOk) {
                                    validationError = "টেস্টিং লিঙ্ক সঠিক নয়: $testErr"
                                    verificationMessage = null
                                    return@Button
                                }

                                isSaving = true
                                validationError = null
                                viewModel.updateShareStudioLinkConfigByAdmin(
                                    testingLink = testingLinkInput,
                                    publicPlayStoreLink = publicLinkInput,
                                    useTestingLink = useTestingMode
                                ) { success, errMsg ->
                                    isSaving = false
                                    if (success) {
                                        verificationMessage = "নতুন লিঙ্ক সফলভাবে সংরক্ষিত ও যাচাই করা হয়েছে! সক্রিয় লিঙ্ক: ${viewModel.shareStudioLinkConfig.value.resolvedShareLink()}"
                                    } else {
                                        validationError = errMsg ?: "লিঙ্ক সংরক্ষণ করা যায়নি।"
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_save_share_link_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCatGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isSaving) "সেভ হচ্ছে..." else "লিঙ্ক সেভ করুন")
                        }
                    }
                }
            }
        }
    }
}
