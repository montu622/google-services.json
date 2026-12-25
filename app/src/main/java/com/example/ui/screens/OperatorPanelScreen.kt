package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ComplaintStatus
import com.example.data.ConnectionStatus
import com.example.data.FormatUtils
import com.example.data.TxType
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.example.ui.viewmodel.PortalUiState

@Composable
fun OperatorPanelScreen(
    uiState: PortalUiState,
    currentUid: String,
    onBack: () -> Unit,
    onLoginOperator: (String, String, String) -> Unit,
    onAddTransaction: (TxType, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onUpdateComplaint: (String, ComplaintStatus, String, String, () -> Unit) -> Unit,
    onUpdateRequest: (String, ConnectionStatus, String, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val operator = uiState.currentOperator

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = if (operator != null) "অপারেটর: ${operator.fullName}" else "অপারেটর লগইন",
            subtitle = if (operator != null) "${operator.operatorCode} • ${operator.area}" else "কর্মচারী হিসাব ও কাজ প্যানেল",
            trailing = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("operator_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরে যান", tint = Color.White)
                }
            },
        )

        if (operator == null) {
            var code by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .imePadding(),
                contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 96.dp),
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BdRedPrimary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = BdRedContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Badge, null, tint = BdRedPrimary, modifier = Modifier.size(34.dp))
                                }
                            }
                            Text(
                                text = "কর্মচারী অপারেটর লগইন",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "অ্যাডমিন প্রদত্ত অপারেটর আইডি (যেমন: OP101) ও পাসওয়ার্ড দিয়ে লগইন করুন। আপনার সকল কাজ সরাসরি অ্যাডমিন প্যানেলে যুক্ত হবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text("অপারেটর আইডি") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("operator_id_input"),
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("পাসওয়ার্ড") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("operator_password_input"),
                            )
                            if (!uiState.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = uiState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BdRedPrimary,
                                )
                            }
                            Button(
                                onClick = { onLoginOperator(code, password, currentUid) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("operator_login_submit"),
                                colors = ButtonDefaults.buttonColors(containerColor = BdRedPrimary),
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("লগইন করুন")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var selectedTab by remember { mutableIntStateOf(0) }
            val tabs = listOf(
                "আমার হিসাব",
                "অভিযোগ (${uiState.pendingComplaintCount})",
                "সংযোগ (${uiState.pendingConnectionCount})",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    label = "আমার আদায়",
                    value = FormatUtils.formatTaka(uiState.totalIncome),
                    icon = Icons.Filled.TrendingUp,
                    accentColor = BdGreenPrimary,
                    containerColor = BdGreenContainer,
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    label = "আমার ব্যয়",
                    value = FormatUtils.formatTaka(uiState.totalExpense),
                    icon = Icons.Filled.MoneyOff,
                    accentColor = BdRedPrimary,
                    containerColor = BdRedContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                when (selectedTab) {
                    0 -> LedgerTab(
                        transactions = uiState.transactions,
                        isBusy = uiState.isBusy,
                        allowDelete = true,
                        onAddTransaction = onAddTransaction,
                        onDeleteTransaction = onDeleteTransaction,
                    )
                    1 -> ComplaintsManagementTab(
                        complaints = uiState.complaints,
                        isAdmin = false,
                        defaultOperatorCode = operator.operatorCode,
                        onUpdateComplaint = onUpdateComplaint,
                    )
                    2 -> ConnectionRequestsTab(
                        requests = uiState.connectionRequests,
                        isAdmin = false,
                        defaultOperatorCode = operator.operatorCode,
                        onUpdateRequest = onUpdateRequest,
                    )
                }
            }
        }
    }
}
