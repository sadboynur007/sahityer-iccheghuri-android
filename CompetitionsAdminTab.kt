package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompetitionSubmission
import com.example.data.model.LiteraryCompetition
import com.example.ui.MainViewModel
import com.example.ui.theme.AdminBorderLight
import com.example.ui.theme.AdminCatGolden
import com.example.ui.theme.AdminCatGreen
import com.example.ui.theme.AdminCatRed
import com.example.ui.theme.AdminPrimaryText
import com.example.ui.theme.AdminPureWhiteTheme
import com.example.ui.theme.AdminSecondaryText
import com.example.ui.theme.AdminWhiteBg
import com.example.ui.theme.adminWhiteCardBorder
import com.example.ui.theme.adminWhiteCardColors
import com.example.ui.theme.adminWhiteCardElevation
import androidx.compose.foundation.background

@Composable
fun CompetitionsAdminTab(viewModel: MainViewModel) {
    val competitions by viewModel.literaryCompetitions.collectAsState()
    val submissions by viewModel.competitionSubmissions.collectAsState()

    var title by remember { mutableStateOf("") }
    var theme by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("কবিতা ও গল্প") }
    var description by remember { mutableStateOf("") }
    var rules by remember { mutableStateOf("১. লেখা মৌলিক হতে হবে।\n২. অ্যাডমিন অনুমোদনের পর ভোটিং উন্মুক্ত হবে।") }
    var startDate by remember { mutableStateOf("2026-01-01") }
    var endDate by remember { mutableStateOf("2027-12-31") }

    AdminPureWhiteTheme(accentColor = AdminCatGolden) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminWhiteBg),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = adminWhiteCardColors(),
                    elevation = adminWhiteCardElevation(),
                    border = adminWhiteCardBorder(AdminBorderLight),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🏆 নতুন সাহিত্য প্রতিযোগিতা তৈরি করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminCatGolden
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("প্রতিযোগিতার নাম") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = theme,
                            onValueChange = { theme = it },
                            label = { Text("নির্ধারিত বিষয় (Theme)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("সংক্ষিপ্ত বিবরণ") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("শুরু (YYYY-MM-DD)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("শেষ (YYYY-MM-DD)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank() && theme.isNotBlank()) {
                                    viewModel.saveCompetitionByAdmin(
                                        LiteraryCompetition(
                                            title = title.trim(),
                                            theme = theme.trim(),
                                            category = category.trim(),
                                            description = description.trim(),
                                            rules = rules.trim(),
                                            startDate = startDate.trim(),
                                            endDate = endDate.trim()
                                        )
                                    ) { ok, _ ->
                                        if (ok) {
                                            title = ""
                                            theme = ""
                                            description = ""
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCatGolden,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_competition_btn")
                        ) {
                            Text("প্রতিযোগিতা প্রকাশ করুন")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "📄 প্রতিযোগিতায় জমাকৃত লেখাসমূহ (${submissions.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminPrimaryText
                )
            }

            items(submissions, key = { it.id }) { sub ->
                Card(
                    colors = adminWhiteCardColors(),
                    elevation = adminWhiteCardElevation(),
                    border = adminWhiteCardBorder(AdminBorderLight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${sub.title} — ${sub.authorName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AdminPrimaryText
                        )
                        Text(
                            text = "${sub.competitionTitle} • স্ট্যাটাস: ${sub.status} • ভোট: ${sub.voteCount}",
                            fontSize = 12.sp,
                            color = AdminSecondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub.content,
                            fontSize = 13.sp,
                            maxLines = 4,
                            color = AdminPrimaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.updateCompetitionSubmissionStatusByAdmin(
                                        submissionId = sub.id,
                                        newStatus = CompetitionSubmission.STATUS_APPROVED
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdminCatGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("অনুমোদন", fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    viewModel.updateCompetitionSubmissionStatusByAdmin(
                                        submissionId = sub.id,
                                        newStatus = CompetitionSubmission.STATUS_HALL_OF_FAME,
                                        rankTitle = "🏆 Hall of Fame বিজয়ী"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdminCatGolden,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Hall of Fame", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateCompetitionSubmissionStatusByAdmin(
                                        submissionId = sub.id,
                                        newStatus = CompetitionSubmission.STATUS_REJECTED
                                    )
                                },
                                border = adminWhiteCardBorder(AdminCatRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCatRed)
                            ) {
                                Text("বাতিল", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
