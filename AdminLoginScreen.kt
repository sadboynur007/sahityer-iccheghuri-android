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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.User
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatBlue
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLoginScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onAdminLoginSuccess: () -> Unit,
    onNavigateToInitialSetup: () -> Unit
) {
    val adminCount by viewModel.adminCount.collectAsState(initial = 0)
    val currentUser by viewModel.currentUser.collectAsState()

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    AdminPureWhiteTheme(accentColor = AdminCatBlue) {
        Scaffold(
            containerColor = AdminWhiteBg,
            topBar = {
                TopAppBar(
                    title = { Text("🔑 এডমিন লগইন", color = AdminPrimaryText) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("admin_login_back")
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
                if (currentUser?.role == User.ROLE_ADMIN) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = adminWhiteCardColors(),
                        elevation = adminWhiteCardElevation(),
                        border = adminWhiteCardBorder(AdminCatGreen)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "আপনি ইতিমধ্যে এডমিন হিসেবে লগইন অবস্থায় আছেন!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatGreen
                            )
                            Text(
                                text = "এডমিন অ্যাকাউন্ট: ${currentUser?.name} (${currentUser?.email})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdminPrimaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onAdminLoginSuccess,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("go_to_dashboard_btn")
                            ) {
                                Text("এডমিন ড্যাশবোর্ডে প্রবেশ করুন")
                            }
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
                            Text(
                                text = "এডমিন অথেন্টিকেশন",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = AdminCatBlue
                            )
                            Text(
                                text = "শুধুমাত্র নিবন্ধিত ৪ জন অনুমোদিত এডমিন প্যানেলে প্রবেশ করতে পারবেন। সাধারণ ইউজারদের প্রবেশ নিষেধ।",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSecondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("এডমিন ইমেইল / ID *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_email"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("পাসওয়ার্ড *") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_pass"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    val context = LocalContext.current
                    Button(
                        onClick = {
                            viewModel.loginWithEmail(emailInput, passwordInput, onSuccess = {
                                if (viewModel.currentUser.value?.role == User.ROLE_ADMIN || viewModel.currentUser.value?.isSuperAdmin == true) {
                                    onAdminLoginSuccess()
                                } else {
                                    android.widget.Toast.makeText(context, "আপনার অ্যাকাউন্ট Admin হিসেবে অনুমোদিত নয়।", android.widget.Toast.LENGTH_LONG).show()
                                    viewModel.logout()
                                }
                            })
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_login_submit_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "এডমিন লগইন করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (adminCount == 0) {
                        Spacer(modifier = Modifier.height(20.dp))
                        OutlinedButton(
                            onClick = onNavigateToInitialSetup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trigger_init_setup_btn")
                        ) {
                            Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("প্রথম এডমিন সেটআপ করুন (0/4 Admins)")
                        }
                    }
                }
            }
        }
    }
}
