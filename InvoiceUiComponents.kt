package com.example.ui.screens.invoice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceClassification
import com.example.data.model.InvoiceDashboardSummary
import com.example.data.model.InvoiceEntity
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.InvoiceStatus
import com.example.data.model.InvoiceSyncStatus
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPink
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.OfficialColorYellow
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.util.BengaliAmountInWords
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InvoiceHeroHeaderCard(
    title: String,
    subtitle: String,
    isOnline: Boolean,
    pendingSyncCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF15101E), Color(0xFF2B1C40), Color(0xFF4C237D))
                    )
                )
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OfficialColorPurple.copy(alpha = 0.35f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = "ইনভয়েস মেকার",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE5DCF7)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isOnline) OfficialColorGreen.copy(alpha = 0.25f) else OfficialColorYellow.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, if (isOnline) OfficialColorGreen else OfficialColorYellow)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = if (isOnline) "অনলাইন" else "অফলাইন",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isOnline) "অনলাইন" else "অফলাইন",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                if (pendingSyncCount > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${BengaliAmountInWords.toBengaliDigits(pendingSyncCount.toLong())}টি ইনভয়েস লোকাল ডিভাইসে সংরক্ষিত ও সিঙ্কের অপেক্ষায় রয়েছে",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceKpiSummaryGrid(
    summary: InvoiceDashboardSummary,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InvoiceStatCard(
                label = "মোট ইনভয়েস মূল্য",
                value = BengaliAmountInWords.formatInrFromPaisa(summary.totalInvoicedPaisa),
                subLabel = "${BengaliAmountInWords.toBengaliDigits(summary.totalInvoicesCount.toLong())}টি ইনভয়েস",
                accent = OfficialColorPurple,
                modifier = Modifier.weight(1f),
                testTag = "kpi_total_invoiced"
            )
            InvoiceStatCard(
                label = "আদায়কৃত (Paid)",
                value = BengaliAmountInWords.formatInrFromPaisa(summary.totalCollectedPaisa),
                subLabel = "${BengaliAmountInWords.toBengaliDigits(summary.paidCount.toLong())}টি পরিশোধিত",
                accent = OfficialColorGreen,
                modifier = Modifier.weight(1f),
                testTag = "kpi_total_collected"
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InvoiceStatCard(
                label = "বকেয়া (Due)",
                value = BengaliAmountInWords.formatInrFromPaisa(summary.totalDuePaisa),
                subLabel = "${BengaliAmountInWords.toBengaliDigits((summary.unpaidCount + summary.partialCount).toLong())}টি বকেয়া",
                accent = OfficialColorRed,
                modifier = Modifier.weight(1f),
                testTag = "kpi_total_due"
            )
            InvoiceStatCard(
                label = "অবস্থা ও সিঙ্ক",
                value = if (summary.pendingApprovalCount > 0) {
                    "${BengaliAmountInWords.toBengaliDigits(summary.pendingApprovalCount.toLong())} অপেক্ষমাণ"
                } else {
                    "${BengaliAmountInWords.toBengaliDigits(summary.draftCount.toLong())} খসড়া"
                },
                subLabel = "${BengaliAmountInWords.toBengaliDigits(summary.issuedCount.toLong())} জারি • ${BengaliAmountInWords.toBengaliDigits(summary.pendingSyncCount.toLong())} সিঙ্ক বাকি",
                accent = OfficialColorSkyBlue,
                modifier = Modifier.weight(1f),
                testTag = "kpi_draft_sync"
            )
        }
    }
}

@Composable
fun InvoiceStatCard(
    label: String,
    value: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Card(
        modifier = modifier.then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PremiumSecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = OfficialColorBlack.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InvoiceListItemCard(
    invoice: InvoiceEntity,
    onClick: () -> Unit,
    showCreatorInfo: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dateStr = try {
        SimpleDateFormat("dd MMM yyyy", Locale("bn", "BD"))
            .format(Date(invoice.issueDateMillis.takeIf { it > 0L } ?: invoice.createdAt))
    } catch (_: Exception) {
        ""
    }

    val statusEnum = invoice.effectiveStatus()
    val payEnum = invoice.effectivePaymentStatus()
    val syncEnum = invoice.effectiveSyncStatus()
    val classification = invoice.effectiveClassification()

    val statusColor = when (statusEnum) {
        InvoiceStatus.DRAFT -> OfficialColorYellow
        InvoiceStatus.PENDING -> OfficialColorSkyBlue
        InvoiceStatus.ISSUED -> OfficialColorGreen
        InvoiceStatus.REVISION_REQUIRED -> OfficialColorGolden
        InvoiceStatus.REJECTED -> OfficialColorRed
        InvoiceStatus.CANCELLED -> OfficialColorRed
    }
    val payColor = when (payEnum) {
        InvoicePaymentStatus.PAID -> OfficialColorGreen
        InvoicePaymentStatus.PARTIAL -> OfficialColorGolden
        InvoicePaymentStatus.UNPAID -> OfficialColorRed
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("invoice_card_${invoice.invoiceId}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
        border = BorderStroke(
            width = if (syncEnum == InvoiceSyncStatus.CONFLICT) 1.5.dp else 1.dp,
            color = if (syncEnum == InvoiceSyncStatus.CONFLICT) OfficialColorRed else PremiumCardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = invoice.effectiveDisplayInvoiceNumber(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorPurple
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = PremiumSecondaryText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.customerName.ifBlank { "নাম উল্লেখহীন খসড়া" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = invoice.effectiveCategory().labelBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = PremiumSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showCreatorInfo && invoice.creatorName.isNotBlank()) {
                        Text(
                            text = "প্রস্তুতকারক: ${invoice.creatorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OfficialColorSkyBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = BengaliAmountInWords.formatInrFromPaisa(invoice.grandTotalPaisa),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack
                    )
                    if (invoice.dueAmountPaisa > 0L && statusEnum != InvoiceStatus.CANCELLED && statusEnum != InvoiceStatus.REJECTED) {
                        Text(
                            text = "বকেয়া: ${BengaliAmountInWords.formatInrFromPaisa(invoice.dueAmountPaisa)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OfficialColorRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InvoiceBadgePill(text = statusEnum.labelBn, color = statusColor)
                InvoiceBadgePill(text = payEnum.labelBn, color = payColor)
                InvoiceBadgePill(
                    text = if (classification == InvoiceClassification.OFFICIAL_ORGANIZATION) {
                        "অফিশিয়াল সিল ✓"
                    } else {
                        "সদস্য ইনভয়েস"
                    },
                    color = if (classification == InvoiceClassification.OFFICIAL_ORGANIZATION) {
                        OfficialColorGreen
                    } else {
                        OfficialColorPurple
                    }
                )
                InvoiceSyncPill(syncStatus = syncEnum)
            }
        }
    }
}

@Composable
fun InvoiceBadgePill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}

@Composable
fun InvoiceSyncPill(syncStatus: InvoiceSyncStatus) {
    val (color, icon) = when (syncStatus) {
        InvoiceSyncStatus.SYNCED -> OfficialColorGreen to Icons.Default.CloudDone
        InvoiceSyncStatus.LOCAL_ONLY, InvoiceSyncStatus.PENDING_SYNC -> OfficialColorSkyBlue to Icons.Default.CloudUpload
        InvoiceSyncStatus.SYNC_FAILED -> OfficialColorGolden to Icons.Default.WarningAmber
        InvoiceSyncStatus.CONFLICT -> OfficialColorRed to Icons.Default.ErrorOutline
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.10f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = syncStatus.labelBn,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
fun InvoiceClassificationBanner(invoice: InvoiceEntity, modifier: Modifier = Modifier) {
    val isOfficial = invoice.effectiveClassification() == InvoiceClassification.OFFICIAL_ORGANIZATION
    val bg = if (isOfficial) OfficialColorGreen.copy(alpha = 0.12f) else OfficialColorPurple.copy(alpha = 0.10f)
    val fg = if (isOfficial) OfficialColorGreen else OfficialColorPurple

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOfficial) Icons.Default.Verified else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = invoice.effectiveClassification().sealTextEn,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = fg
                )
                Text(
                    text = invoice.effectiveClassification().sealTextBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = OfficialColorBlack
                )
            }
        }
    }
}

fun categoryAccentColor(category: InvoiceCategory): Color = when (category) {
    InvoiceCategory.MEMBERSHIP_PAYMENT -> OfficialColorPurple
    InvoiceCategory.EVENTS_PICNIC -> OfficialColorPink
    InvoiceCategory.BOOK_SALES_OTHER -> OfficialColorSkyBlue
    InvoiceCategory.ADVERTISEMENT_SPONSORSHIP -> OfficialColorGolden
    InvoiceCategory.DONATIONS_INCOME -> OfficialColorGreen
}
