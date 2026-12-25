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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ComplaintStatus
import com.example.data.FormatUtils
import com.example.data.MashfiCatalog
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
                    var cid by remember { mutableStateOf("") }
                    var name by remember { mutableStateOf("") }
                    var phone by remember { mutableStateOf("") }
                    var area by remember { mutableStateOf("") }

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
                            Button(
                                onClick = { onEnterPortal(cid, name, phone, area, currentUid) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("customer_enter_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = BdRedPrimary),
                            ) {
                                Text("প্রবেশ করুন")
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
                                colors = ButtonDefaults.buttonColors(containerColor = BdRedPrimary),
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
