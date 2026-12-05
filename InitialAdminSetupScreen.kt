package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitialAdminSetupScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSetupSuccess: () -> Unit
) {
    val adminCount by viewModel.adminCount.collectAsState(initial = 0)

    var name by remember { mutableStateOf("B. H. Mondal") }
    var email by remember { mutableStateOf("baborhossain225@gmail.com") }
    var phone by remember { mutableStateOf("08609374806") }
    var password by remember { mutableStateOf("") }

    AdminPureWhiteTheme(accentColor = AdminCatGreen) {
        Scaffold(
            containerColor = AdminWhiteBg,
            topBar = {
                TopAppBar(
                    title = { Text("🔒 প্রাথমিক এডমিন সেটআপ", color = AdminPrimaryText) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("initial_admin_back")
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান", tint = AdminPrimaryText)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AdminWhiteBg,
                        titleContentColor = AdminPrimaryText,
                        navigationIconContentColor = AdminPrimaryText
                    )
                )
            }
        ) { paddingValues ->
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(AdminWhiteBg)
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                if (adminCount > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = adminWhiteCardColors(),
                        elevation = adminWhiteCardElevation(),
                        border = adminWhiteCardBorder(AdminCatRed)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "নিরাপত্তা নোটিশ:",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatRed
                            )
                            Text(
                                text = "প্রাথমিক এডমিন সেটআপ ইতিমধ্যেই সম্পন্ন হয়েছে। একাধিকবার প্রাথমিক সেটআপ চালানো অনুমোদিত নয়। এডমিন লগইন পেজে গিয়ে আপনার তথ্য দিয়ে প্রবেশ করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdminPrimaryText
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = adminWhiteCardColors(),
                        elevation = adminWhiteCardElevation(),
                        border = adminWhiteCardBorder(AdminBorderLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = AdminCatGreen
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "প্রথম এডমিন অ্যাকাউন্ট (Super Admin)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminPrimaryText
                            )
                            Text(
                                text = "অ্যাপ চালুর পর প্রথমবার নিরাপত্তা নিশ্চিতকরণে একজন সুপার এডমিন অ্যাকাউন্ট তৈরি করা হয়। পরবর্তীতে শুধুমাত্র এই এডমিন সর্বোচ্চ ৪ জন পর্যন্ত এডমিন পরিচালনা করতে পারবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("এডমিন নাম *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("init_admin_name"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("এডমিন ইমেইল / ID *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("init_admin_email"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("ফোন নম্বর *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("init_admin_phone"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("এডমিন পাসওয়ার্ড * (কমপক্ষে ৬ অক্ষর)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("init_admin_password"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            viewModel.initialAdminSetup(name, email, phone, password, onSuccess = onSetupSuccess)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_init_admin_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "এডমিন অ্যাকাউন্ট তৈরি করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
