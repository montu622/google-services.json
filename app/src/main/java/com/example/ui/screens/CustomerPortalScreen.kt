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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ComplaintStatus
import com.example.data.FormatUtils
import com.example.data.MashfiCatalog
import com.example.data.SavedCustomerAccount
import com.example.data.SavedLoginStore
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HotlineCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldContainer
import com.example.ui.viewmodel.PortalUiState

@Composable
fun CustomerPortalScreen(
    uiState: PortalUiState,
    currentUid: String,
    onBack: () -> Unit,
    onEnterPortal: (String, String, String, String, String) -> Unit,
    onSubmitComplaint: (String, String, String, String, String, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = "গ্রাহক অভিযোগ পোর্টাল",
            subtitle = if (uiState.activeCustomerId.isNotBlank()) {
                "গ্রাহক আইডি: ${uiState.activeCustomerId}"
            } else {
                "আপনার আইডি দিয়ে অভিযোগ করুন"
            },
            trailing = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customer_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরে যান", tint = Color.White)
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
            if (uiState.activeCustomerId.isBlank()) {
                item {
                    val context = LocalContext.current
                    val loginStore = remember(context) { SavedLoginStore(context) }
                    var savedAccounts by remember { mutableStateOf(loginStore.getCustomers()) }
                    var cid by remember { mutableStateOf(savedAccounts.firstOrNull()?.customerId ?: "") }
                    var password by remember { mutableStateOf(savedAccounts.firstOrNull()?.password ?: "") }
                    var showPassword by remember { mutableStateOf(false) }
                    var name by remember { mutableStateOf(savedAccounts.firstOrNull()?.name ?: "") }
                    var phone by remember { mutableStateOf(savedAccounts.firstOrNull()?.phone ?: "") }
                    var area by remember { mutableStateOf(savedAccounts.firstOrNull()?.area ?: "") }
                    var saveCredentials by remember { mutableStateOf(true) }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (savedAccounts.isNotEmpty()) {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = BdGreenContainer.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, BdGreenPrimary.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = null,
                                            tint = BdGreenPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "সংরক্ষিত গ্রাহক আইডি ও পাসওয়ার্ড",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BdGreenPrimary,
                                        )
                                    }
                                    savedAccounts.forEach { acc ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    cid = acc.customerId
                                                    password = acc.password
                                                    name = acc.name
                                                    phone = acc.phone
                                                    area = acc.area
                                                    onEnterPortal(acc.customerId, acc.name, acc.phone, acc.area, currentUid)
                                                }
                                                .testTag("saved_customer_card_${acc.customerId}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = acc.customerId + if (acc.name.isNotBlank()) " • ${acc.name}" else "",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    val meta = buildList {
                                                        if (acc.phone.isNotBlank()) add(acc.phone)
                                                        if (acc.password.isNotBlank()) add("পাসওয়ার্ড সংরক্ষিত")
                                                    }.joinToString(" • ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { savedAccounts = loginStore.removeCustomer(acc.customerId) },
                                                    modifier = Modifier.testTag("delete_saved_customer_${acc.customerId}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "সংরক্ষিত আইডি মুছুন",
                                                        tint = BdRedPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = "ট্যাপ করলেই সরাসরি সেই আইডি দিয়ে লগইন হবে।",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, BdRedPrimary.copy(alpha = 0.35f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = BdRedContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(60.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.ReportProblem, null, tint = BdRedPrimary, modifier = Modifier.size(30.dp))
                                    }
                                }
                                Text(
                                    text = "গ্রাহক আইডি দিয়ে প্রবেশ করুন",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = cid,
                                    onValueChange = { cid = it },
                                    label = { Text("গ্রাহক আইডি (যেমন: MSF-101) *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("customer_id_input"),
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("পাসওয়ার্ড / পিন (সংরক্ষণের জন্য ঐচ্ছিক)") },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = "পাসওয়ার্ড দেখুন",
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("customer_password_input"),
                                )
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("আপনার নাম") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text("মোবাইল নম্বর") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = area,
                                    onValueChange = { area = it },
                                    label = { Text("এলাকা / ঠিকানা") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { saveCredentials = !saveCredentials },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = saveCredentials,
                                        onCheckedChange = { saveCredentials = it },
                                        modifier = Modifier.testTag("customer_save_credentials_checkbox"),
                                    )
                                    Text(
                                        text = "আমার আইডি ও পাসওয়ার্ড এই ফোনে সেভ রাখুন",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (saveCredentials && cid.trim().length >= 2) {
                                            savedAccounts = loginStore.saveCustomer(
                                                SavedCustomerAccount(
                                                    customerId = cid,
                                                    password = password,
                                                    name = name,
                                                    phone = phone,
                                                    area = area,
                                                ),
                                            )
                                        }
                                        onEnterPortal(cid, name, phone, area, currentUid)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("customer_enter_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BdRedPrimary,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Text("প্রবেশ করুন")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    var name by remember(uiState.activeCustomerName) { mutableStateOf(uiState.activeCustomerName) }
                    var phone by remember(uiState.activeCustomerPhone) { mutableStateOf(uiState.activeCustomerPhone) }
                    var area by remember(uiState.activeCustomerArea) { mutableStateOf(uiState.activeCustomerArea) }
                    var category by remember { mutableStateOf(MashfiCatalog.complaintCategories.first()) }
                    var description by remember { mutableStateOf("") }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "নতুন অভিযোগ জমা দিন",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BdRedPrimary,
                            )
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
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("গ্রাহকের নাম *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("মোবাইল নম্বর *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text("এলাকা / বাসার ঠিকানা *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("সমস্যার বিস্তারিত বিবরণ *") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("complaint_desc_input"),
                            )
                            Button(
                                onClick = {
                                    onSubmitComplaint(
                                        uiState.activeCustomerId,
                                        name,
                                        phone,
                                        area,
                                        category,
                                        description,
                                    ) { description = "" }
                                },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("submit_complaint_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BdRedPrimary,
                                    contentColor = Color.White,
                                ),
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("অভিযোগ পাঠান")
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "আমার পূর্বের অভিযোগসমূহ",
                        icon = Icons.Filled.ReportProblem,
                        badgeText = "${uiState.complaints.size}টি",
                    )
                }

                if (uiState.complaints.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "কোনো অভিযোগ নেই",
                            subtitle = "সমস্যা হলে উপরের ফর্ম থেকে জানান অথবা নিচের হটলাইনে কল করুন।",
                        )
                    }
                } else {
                    items(uiState.complaints, key = { it.id }) { ticket ->
                        val st = ComplaintStatus.fromCode(ticket.status)
                        val (bg, fg) = when (st) {
                            ComplaintStatus.PENDING -> BdRedContainer to BdRedPrimary
                            ComplaintStatus.IN_PROGRESS -> GoldContainer to GoldAmber
                            ComplaintStatus.RESOLVED -> BdGreenContainer to BdGreenPrimary
                        }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = ticket.category,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    StatusPill(text = st.labelBn, backgroundColor = bg, contentColor = fg)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = ticket.description, style = MaterialTheme.typography.bodySmall)
                                if (ticket.resolutionNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "উত্তর: ${ticket.resolutionNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BdGreenPrimary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = FormatUtils.formatTimestamp(ticket.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
