package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ComplaintTicket
import com.example.data.MashfiCatalog
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.CUSTOMER_COMPLAINT_CONFIRMATION_MESSAGE
import com.example.ui.components.HotlineCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.buildCustomerComplaintConfirmationMessage
import com.example.ui.components.buildNewComplaintWhatsAppMessage
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary

@Composable
fun QuickComplaintScreen(
    isBusy: Boolean,
    errorMessage: String?,
    lastSubmittedComplaint: ComplaintTicket?,
    onBack: () -> Unit,
    onSubmitPublicComplaint: (
        customerId: String,
        customerName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        category: String,
        description: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDismissConfirmation: () -> Unit,
    onOpenCustomerHistoryPortal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var customerId by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MashfiCatalog.complaintCategories.first()) }
    var description by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = "সরাসরি অভিযোগ পাঠান",
            subtitle = "কোনো জিমেইল বা লগইন ছাড়াই দ্রুত অভিযোগ করুন",
            trailing = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("quick_complaint_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ফিরে যান",
                        tint = Color.White,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (lastSubmittedComplaint != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = BdGreenContainer),
                        border = BorderStroke(1.5.dp, BdGreenPrimary),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = BdGreenPrimary)
                                Text(
                                    text = "অভিযোগ অফিসে পৌঁছে গেছে!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BdGreenPrimary,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, BdGreenPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = CUSTOMER_COMPLAINT_CONFIRMATION_MESSAGE,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                            Text(
                                text = "দ্রুত সমাধানের জন্য নিচের বাটনে চাপ দিয়ে অপারেটর ও অ্যাডমিনকে হোয়াটসঅ্যাপে জানিয়ে দিন:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            MashfiCatalog.hotlines.distinctBy { it.personName }.forEach { contact ->
                                val roleLabel = if (contact.personName.contains("মন্টু")) "অ্যাডমিন" else "অপারেটর"
                                Button(
                                    onClick = {
                                        openWhatsApp(
                                            context,
                                            contact.dialNumber,
                                            buildNewComplaintWhatsAppMessage(lastSubmittedComplaint),
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BdGreenPrimary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_notify_wa_${contact.dialNumber}"),
                                ) {
                                    Icon(Icons.Filled.Chat, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${contact.personName} ($roleLabel)-কে হোয়াটসঅ্যাপে জানান")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    openWhatsApp(
                                        context,
                                        lastSubmittedComplaint.whatsappNumber.ifBlank { lastSubmittedComplaint.phone },
                                        buildCustomerComplaintConfirmationMessage(),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Chat, null, tint = BdGreenPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("আমার হোয়াটসঅ্যাপে কনফার্মেশন নিন")
                            }
                            OutlinedButton(
                                onClick = onDismissConfirmation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("নতুন আরেকটি অভিযোগ লিখুন")
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BdRedPrimary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = BdRedContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ReportProblem,
                                            contentDescription = null,
                                            tint = BdRedPrimary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "অভিযোগ ফর্ম (লগইন ছাড়াই)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BdRedPrimary,
                                    )
                                    Text(
                                        text = "কোনো জিমেইল ছাড়াই অভিযোগ সরাসরি অফিসে চলে যাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MashfiCatalog.complaintCategories.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat) },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = customerId,
                                onValueChange = { customerId = it },
                                label = { Text("গ্রাহক আইডি (যদি জানা থাকে — ঐচ্ছিক)") },
                                placeholder = { Text("যেমন: MSF-101") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("আপনার নাম *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_complaint_name_input"),
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("মোবাইল নম্বর *") },
                                placeholder = { Text("01XXXXXXXXX") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_complaint_phone_input"),
                            )
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { whatsapp = it },
                                label = { Text("হোয়াটসঅ্যাপ নম্বর *") },
                                placeholder = { Text("01XXXXXXXXX (না থাকলে মোবাইল নম্বর দিন)") },
                                supportingText = { Text("সমস্যা সমাধান হলে এই হোয়াটসঅ্যাপে আপনাকে জানানো হবে") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_complaint_whatsapp_input"),
                            )
                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text("এলাকা / বাসার ঠিকানা *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_complaint_area_input"),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("সমস্যার বিস্তারিত বিবরণ *") },
                                placeholder = { Text("যেমন: রাউটারে লাল বাতি জ্বলছে / স্পিড কম") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_complaint_desc_input"),
                            )

                            val displayErr = formError ?: errorMessage
                            if (!displayErr.isNullOrBlank()) {
                                Text(
                                    text = displayErr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BdRedPrimary,
                                )
                            }

                            Button(
                                onClick = {
                                    val resolvedWa = whatsapp.trim().ifBlank { phone.trim() }
                                    when {
                                        customerName.trim().length < 2 -> formError = "আপনার নাম লিখুন।"
                                        phone.trim().length < 6 -> formError = "সঠিক মোবাইল নম্বর লিখুন।"
                                        resolvedWa.filter { it.isDigit() }.length < 6 ->
                                            formError = "সঠিক হোয়াটসঅ্যাপ বা মোবাইল নম্বর দিন।"
                                        area.trim().length < 2 -> formError = "এলাকা বা বাসার ঠিকানা লিখুন।"
                                        description.trim().length < 4 ->
                                            formError = "সমস্যার বিবরণ অন্তত ৪ অক্ষরে লিখুন।"
                                        else -> {
                                            formError = null
                                            onSubmitPublicComplaint(
                                                customerId,
                                                customerName,
                                                phone,
                                                resolvedWa,
                                                area,
                                                category,
                                                description,
                                            ) {
                                                description = ""
                                            }
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("quick_complaint_submit_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BdRedPrimary,
                                    contentColor = Color.White,
                                ),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text("জিমেইল ছাড়াই অভিযোগ পাঠান", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = null,
                                tint = BdGreenPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "গ্রাহক আইডি দিয়ে পূর্বের হিস্ট্রি দেখবেন?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "যদি আপনার জিমেইল অফিসের টেস্ট তালিকায় যুক্ত থাকে, তবে Google সাইন-ইন ও গ্রাহক আইডি দিয়ে আগের সব অভিযোগের স্ট্যাটাস দেখতে পারবেন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onOpenCustomerHistoryPortal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quick_open_customer_history_btn"),
                        ) {
                            Text("গ্রাহক আইডি ও Google পোর্টালে যান")
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "জরুরি হটলাইন নম্বর", icon = Icons.Filled.PhoneInTalk)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MashfiCatalog.hotlines.forEach { HotlineCard(contact = it) }
                }
            }
        }
    }
}
