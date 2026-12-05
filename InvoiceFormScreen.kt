package com.example.ui.screens.invoice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceCategory
import com.example.data.model.InvoiceFinancialCalculator
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentMethod
import com.example.data.model.InvoicePdfTemplate
import com.example.data.model.InvoiceStatus
import com.example.data.repository.InvoiceSaveInput
import com.example.ui.MainViewModel
import com.example.ui.theme.OfficialColorBlack
import com.example.ui.theme.OfficialColorGolden
import com.example.ui.theme.OfficialColorGreen
import com.example.ui.theme.OfficialColorPureWhite
import com.example.ui.theme.OfficialColorPurple
import com.example.ui.theme.OfficialColorRed
import com.example.ui.theme.OfficialColorSkyBlue
import com.example.ui.theme.PremiumCardBorder
import com.example.ui.theme.PremiumSecondaryText
import com.example.ui.theme.pureWhiteOutlinedTextFieldColors
import com.example.util.BengaliAmountInWords
import java.util.UUID

private data class EditableItemRow(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val quantity: String = "1",
    val unit: String = "টি",
    val unitPriceRupees: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceFormScreen(
    viewModel: MainViewModel,
    editingInvoiceId: String? = null,
    initialCategoryId: String? = null,
    onBack: () -> Unit,
    onSavedSuccess: (String) -> Unit
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.isAdminUser() == true

    var loadedExisting by remember { mutableStateOf(false) }
    var category by remember {
        mutableStateOf(
            initialCategoryId?.let { InvoiceCategory.fromId(it) } ?: InvoiceCategory.MEMBERSHIP_PAYMENT
        )
    }
    var template by remember { mutableStateOf(InvoicePdfTemplate.PREMIUM_PURPLE) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerOrg by remember { mutableStateOf("") }

    val items = remember {
        mutableStateListOf(EditableItemRow())
    }

    var discountRupees by remember { mutableStateOf("") }
    var discountLabel by remember { mutableStateOf("ছাড় (Discount)") }
    var extraChargesRupees by remember { mutableStateOf("") }
    var extraChargesLabel by remember { mutableStateOf("অতিরিক্ত চার্জ") }
    var taxRupees by remember { mutableStateOf("") }
    var paidAmountRupees by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(InvoicePaymentMethod.CASH) }
    var transactionRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf("সাহিত্যের ইচ্ছেঘুড়ি ইনভয়েস ও রসিদ নীতিমালা অনুযায়ী প্রযোজ্য।") }
    var markOfficialIfAdmin by remember { mutableStateOf(false) }
    var supersedesId by remember { mutableStateOf("") }
    var loadedStatus by remember { mutableStateOf(InvoiceStatus.DRAFT) }
    var revisionFeedbackNote by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editingInvoiceId) {
        if (!editingInvoiceId.isNullOrBlank() && !loadedExisting) {
            viewModel.loadInvoiceForActor(editingInvoiceId) { res ->
                res.onSuccess { inv ->
                    loadedStatus = inv.effectiveStatus()
                    category = inv.effectiveCategory()
                    template = inv.effectiveTemplate()
                    customerName = inv.customerName
                    customerPhone = inv.customerPhone
                    customerEmail = inv.customerEmail
                    customerAddress = inv.customerAddress
                    customerOrg = inv.customerOrganization
                    discountLabel = inv.discountLabel
                    discountRupees = formatPaisaToRupeeInput(inv.discountPaisa)
                    extraChargesLabel = inv.extraChargesLabel
                    extraChargesRupees = formatPaisaToRupeeInput(inv.extraChargesPaisa)
                    taxRupees = formatPaisaToRupeeInput(inv.taxPaisa)
                    paidAmountRupees = formatPaisaToRupeeInput(inv.paidAmountPaisa)
                    paymentMethod = inv.effectivePaymentMethod()
                    transactionRef = inv.transactionReference
                    notes = inv.notes
                    terms = inv.termsAndConditions
                    markOfficialIfAdmin = inv.isOfficialOrganizationInvoice
                    supersedesId = inv.supersedesInvoiceId

                    val parsed = inv.parsedLineItems()
                    items.clear()
                    if (parsed.isEmpty()) {
                        items.add(EditableItemRow())
                    } else {
                        parsed.forEach { li ->
                            items.add(
                                EditableItemRow(
                                    id = li.id,
                                    title = li.title,
                                    description = li.description,
                                    quantity = li.quantity,
                                    unit = li.unit,
                                    unitPriceRupees = formatPaisaToRupeeInput(li.unitPricePaisa)
                                )
                            )
                        }
                    }
                    if (inv.effectiveStatus() == InvoiceStatus.REVISION_REQUIRED) {
                        viewModel.loadInvoiceWorkflowHistory(inv.invoiceId) { hist ->
                            revisionFeedbackNote = hist.firstOrNull {
                                it.action.equals("REVISION_REQUIRED", ignoreCase = true)
                            }?.reason.orEmpty()
                        }
                    }
                    loadedExisting = true
                }.onFailure { err ->
                    validationError = err.localizedMessage
                }
            }
        }
    }

    val modelItems = items.map { row ->
        InvoiceLineItem(
            id = row.id,
            title = row.title,
            description = row.description,
            quantity = row.quantity.ifBlank { "1" },
            unit = row.unit.ifBlank { "টি" },
            unitPricePaisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(row.unitPriceRupees) ?: 0L
        )
    }

    val discountPaisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(discountRupees) ?: 0L
    val extraPaisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(extraChargesRupees) ?: 0L
    val taxPaisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(taxRupees) ?: 0L
    val paidPaisa = BengaliAmountInWords.parseRupeesToPaisaOrNull(paidAmountRupees) ?: 0L

    val liveTotals = remember(
        modelItems, discountPaisa, extraPaisa, taxPaisa, paidPaisa
    ) {
        InvoiceFinancialCalculator.calculate(
            items = modelItems,
            rawDiscountPaisa = discountPaisa,
            rawExtraChargesPaisa = extraPaisa,
            rawTaxPaisa = taxPaisa,
            rawPaidAmountPaisa = paidPaisa
        )
    }

    fun submit(issueNow: Boolean, submitForApproval: Boolean = false) {
        validationError = null
        val requiresComplete = issueNow || submitForApproval
        if (requiresComplete && customerName.trim().isBlank()) {
            validationError = "ইনভয়েস জমা বা জারি করতে অনুগ্রহ করে গ্রাহকের নাম লিখুন।"
            return
        }
        val validItems = modelItems.filter { it.title.isNotBlank() || it.unitPricePaisa > 0L }
        if (requiresComplete && (validItems.isEmpty() || validItems.any { it.title.isBlank() })) {
            validationError = "প্রতিটি আইটেমের নাম সঠিকভাবে লিখুন।"
            return
        }
        if (paidPaisa > liveTotals.grandTotalPaisa && liveTotals.grandTotalPaisa > 0L) {
            validationError = "আদায়কৃত টাকা সর্বমোট টাকার চেয়ে বেশি হতে পারবে না।"
            return
        }
        isSaving = true
        viewModel.saveOrIssueInvoice(
            input = InvoiceSaveInput(
                existingInvoiceId = editingInvoiceId,
                supersedesInvoiceId = supersedesId,
                category = category,
                template = template,
                customerName = customerName,
                customerPhone = customerPhone,
                customerEmail = customerEmail,
                customerAddress = customerAddress,
                customerOrganization = customerOrg,
                items = validItems,
                discountPaisa = discountPaisa,
                discountLabel = discountLabel,
                extraChargesPaisa = extraPaisa,
                extraChargesLabel = extraChargesLabel,
                taxPaisa = taxPaisa,
                paidAmountPaisa = paidPaisa,
                paymentMethod = paymentMethod,
                transactionReference = transactionRef,
                notes = notes,
                termsAndConditions = terms,
                issueImmediately = issueNow && !submitForApproval,
                submitForApproval = submitForApproval,
                markOfficialIfAdmin = markOfficialIfAdmin && isAdmin && issueNow && !submitForApproval
            )
        ) { res ->
            isSaving = false
            res.onSuccess { saved ->
                onSavedSuccess(saved.invoiceId)
            }.onFailure { err ->
                validationError = err.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।"
            }
        }
    }

    Scaffold(
        containerColor = OfficialColorPureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            editingInvoiceId.isNullOrBlank() -> "নতুন ইনভয়েস তৈরি"
                            loadedStatus == InvoiceStatus.REVISION_REQUIRED -> "সংশোধনের জন্য ফেরত ইনভয়েস"
                            else -> "ইনভয়েস খসড়া সম্পাদনা"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OfficialColorBlack
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("invoice_form_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = OfficialColorBlack
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OfficialColorPureWhite)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(OfficialColorPureWhite),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (loadedStatus == InvoiceStatus.REVISION_REQUIRED) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OfficialColorGolden.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, OfficialColorGolden),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_revision_feedback_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "এডমিন সংশোধনের জন্য ফেরত পাঠিয়েছেন (Revision Required)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorBlack
                            )
                            if (revisionFeedbackNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "নির্দেশনা: $revisionFeedbackNote",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OfficialColorBlack
                                )
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OfficialColorRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, OfficialColorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorRed
                        )
                    }
                }

                // 1. Category Selection
                Text(
                    text = "১. ইনভয়েসের বিভাগ নির্বাচন করুন",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OfficialColorPurple
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InvoiceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelBn) },
                            modifier = Modifier.testTag("form_cat_${cat.id.lowercase()}")
                        )
                    }
                }

                // 2. Customer / Member Info
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "২. গ্রাহক / সদস্যের তথ্য (Bill To)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorPurple
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("গ্রাহক / সদস্যের নাম *") },
                            singleLine = true,
                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invoice_customer_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it },
                                label = { Text("মোবাইল নম্বর") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_customer_phone_input")
                            )
                            OutlinedTextField(
                                value = customerEmail,
                                onValueChange = { customerEmail = it },
                                label = { Text("ইমেইল") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_customer_email_input")
                            )
                        }
                        OutlinedTextField(
                            value = customerOrg,
                            onValueChange = { customerOrg = it },
                            label = { Text("প্রতিষ্ঠান / স্পনসরের নাম (ঐচ্ছিক)") },
                            singleLine = true,
                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customerAddress,
                            onValueChange = { customerAddress = it },
                            label = { Text("ঠিকানা") },
                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. Dynamic Line Items
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "৩. আইটেম ও সেবার তালিকা",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OfficialColorPurple
                            )
                            OutlinedButton(
                                onClick = { items.add(EditableItemRow()) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("invoice_add_item_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("আইটেম যোগ করুন")
                            }
                        }

                        items.forEachIndexed { index, row ->
                            val lineTotal = modelItems.getOrNull(index)?.calculateLineTotalPaisa() ?: 0L
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFAF8FC),
                                border = BorderStroke(1.dp, OfficialColorPurple.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "আইটেম #${BengaliAmountInWords.toBengaliDigits((index + 1).toLong())}  •  ${BengaliAmountInWords.formatInrFromPaisa(lineTotal)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = OfficialColorPurple
                                        )
                                        if (items.size > 1) {
                                            IconButton(
                                                onClick = { items.removeAt(index) },
                                                modifier = Modifier.testTag("invoice_remove_item_$index")
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = OfficialColorRed)
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = row.title,
                                        onValueChange = { items[index] = row.copy(title = it) },
                                        label = { Text("আইটেম / সেবার নাম *") },
                                        singleLine = true,
                                        colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("invoice_item_title_$index")
                                    )
                                    OutlinedTextField(
                                        value = row.description,
                                        onValueChange = { items[index] = row.copy(description = it) },
                                        label = { Text("বিবরণ (ঐচ্ছিক)") },
                                        colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = row.quantity,
                                            onValueChange = { items[index] = row.copy(quantity = it) },
                                            label = { Text("পরিমাণ") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("invoice_item_qty_$index")
                                        )
                                        OutlinedTextField(
                                            value = row.unit,
                                            onValueChange = { items[index] = row.copy(unit = it) },
                                            label = { Text("একক") },
                                            singleLine = true,
                                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                            modifier = Modifier.weight(0.9f)
                                        )
                                        OutlinedTextField(
                                            value = row.unitPriceRupees,
                                            onValueChange = { items[index] = row.copy(unitPriceRupees = it) },
                                            label = { Text("দর (₹)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .testTag("invoice_item_rate_$index")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Financial Adjustments & Payment
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "৪. হিসাব ও পেমেন্ট বিবরণী",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorPurple
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = discountRupees,
                                onValueChange = { discountRupees = it },
                                label = { Text("ছাড় (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_discount_input")
                            )
                            OutlinedTextField(
                                value = extraChargesRupees,
                                onValueChange = { extraChargesRupees = it },
                                label = { Text("অতিরিক্ত চার্জ (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_extra_input")
                            )
                            OutlinedTextField(
                                value = taxRupees,
                                onValueChange = { taxRupees = it },
                                label = { Text("কর (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("invoice_tax_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = paidAmountRupees,
                                onValueChange = { paidAmountRupees = it },
                                label = { Text("আদায়কৃত / পরিশোধিত (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_paid_input")
                            )
                            OutlinedTextField(
                                value = transactionRef,
                                onValueChange = { transactionRef = it },
                                label = { Text("ট্রানজেকশন রেফারেন্স") },
                                singleLine = true,
                                colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            InvoicePaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method.labelBn) }
                                )
                            }
                        }

                        HorizontalDivider()

                        // Live Totals Card
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OfficialColorPurple.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SummaryLine("উপমোট (Subtotal)", BengaliAmountInWords.formatInrFromPaisa(liveTotals.subtotalPaisa))
                                if (liveTotals.discountPaisa > 0L) {
                                    SummaryLine("ছাড় (-)", "-${BengaliAmountInWords.formatInrFromPaisa(liveTotals.discountPaisa)}")
                                }
                                if (liveTotals.extraChargesPaisa > 0L) {
                                    SummaryLine("অতিরিক্ত চার্জ (+)", BengaliAmountInWords.formatInrFromPaisa(liveTotals.extraChargesPaisa))
                                }
                                if (liveTotals.taxPaisa > 0L) {
                                    SummaryLine("কর (+)", BengaliAmountInWords.formatInrFromPaisa(liveTotals.taxPaisa))
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                SummaryLine(
                                    "সর্বমোট (Grand Total)",
                                    BengaliAmountInWords.formatInrFromPaisa(liveTotals.grandTotalPaisa),
                                    isBold = true,
                                    valueColor = OfficialColorPurple
                                )
                                SummaryLine(
                                    "আদায়কৃত (Paid)",
                                    BengaliAmountInWords.formatInrFromPaisa(liveTotals.paidAmountPaisa),
                                    valueColor = OfficialColorGreen
                                )
                                SummaryLine(
                                    "বকেয়া (Due)",
                                    BengaliAmountInWords.formatInrFromPaisa(liveTotals.dueAmountPaisa),
                                    isBold = true,
                                    valueColor = if (liveTotals.dueAmountPaisa > 0L) OfficialColorRed else OfficialColorGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "কথায়: ${liveTotals.amountInWordsBn}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = OfficialColorBlack
                                )
                                Text(
                                    text = "অবস্থা: ${liveTotals.paymentStatus.labelBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OfficialColorPurple
                                )
                            }
                        }
                    }
                }

                // 5. PDF Template & Notes & Official Seal (Admin only)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = OfficialColorPureWhite),
                    border = BorderStroke(1.dp, PremiumCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "৫. A4 PDF টেমপ্লেট ও মন্তব্য",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OfficialColorPurple
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InvoicePdfTemplate.entries.forEach { tpl ->
                                val isSelected = template == tpl
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) OfficialColorPurple.copy(alpha = 0.12f) else OfficialColorPureWhite,
                                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) OfficialColorPurple else PremiumCardBorder),
                                    modifier = Modifier
                                        .clickable { template = tpl }
                                        .testTag("form_template_${tpl.id.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Description,
                                            contentDescription = null,
                                            tint = OfficialColorPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tpl.labelBn,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = OfficialColorBlack
                                        )
                                    }
                                }
                            }
                        }

                        if (isAdmin) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OfficialColorGreen.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, OfficialColorGreen.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = OfficialColorGreen)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "OFFICIAL ORGANIZATION INVOICE সিল যুক্ত করুন",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = OfficialColorGreen
                                            )
                                            Text(
                                                text = "শুধুমাত্র অনুমোদিত এডমিন আনুষ্ঠানিক ইনভয়েস জারি করতে পারবেন",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PremiumSecondaryText
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = markOfficialIfAdmin,
                                        onCheckedChange = { markOfficialIfAdmin = it },
                                        modifier = Modifier.testTag("form_official_seal_switch")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("অতিরিক্ত নোট / মন্তব্য") },
                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = terms,
                            onValueChange = { terms = it },
                            label = { Text("শর্তাবলি (Terms & Conditions)") },
                            colors = pureWhiteOutlinedTextFieldColors(OfficialColorPurple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Dual Workflow Action Buttons (Direct Issue + Admin Approval)
                if (loadedStatus == InvoiceStatus.REVISION_REQUIRED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { submit(issueNow = false, submitForApproval = false) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("invoice_save_revision_progress_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পরিবর্তন সেভ", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { submit(issueNow = false, submitForApproval = true) },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorSkyBlue, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1.2f)
                                .minimumInteractiveComponentSize()
                                .testTag("invoice_resubmit_approval_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পুনরায় জমা দিন", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { submit(issueNow = false, submitForApproval = false) },
                                enabled = !isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("invoice_save_draft_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("খসড়া সংরক্ষণ", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { submit(issueNow = true, submitForApproval = false) },
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(containerColor = OfficialColorPurple, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("invoice_issue_save_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("সরাসরি জারি", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { submit(issueNow = false, submitForApproval = true) },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = OfficialColorSkyBlue, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("invoice_submit_approval_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("এডমিন অনুমোদনের জন্য জমা দিন (Admin Approval)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: Color = OfficialColorBlack
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            ),
            color = OfficialColorBlack
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}

private fun formatPaisaToRupeeInput(paisa: Long): String {
    if (paisa <= 0L) return ""
    val rupees = paisa / 100L
    val rem = paisa % 100L
    return if (rem == 0L) {
        rupees.toString()
    } else {
        "$rupees.${rem.toString().padStart(2, '0')}"
    }
}
