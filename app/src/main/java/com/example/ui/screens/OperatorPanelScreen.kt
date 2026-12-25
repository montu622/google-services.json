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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ComplaintStatus
import com.example.data.ConnectionStatus
import com.example.data.FormatUtils
import com.example.data.SavedLoginStore
import com.example.data.SavedOperatorAccount
import com.example.data.TxType
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.NotificationPermissionEffect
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
    currentUserEmail: String,
    isEmailVerified: Boolean,
    onBack: () -> Unit,
    onAutoLoginByEmail: (String) -> Unit,
    onSwitchAccount: () -> Unit,
    onLoginOperator: (String, String, String) -> Unit,
    onAddTransaction: (TxType, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onUpdateComplaint: (String, ComplaintStatus, String, String, () -> Unit) -> Unit,
    onUpdateRequest: (String, ConnectionStatus, String, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val operator = uiState.currentOperator

    LaunchedEffect(currentUid, currentUserEmail, isEmailVerified) {
        if (operator == null && isEmailVerified && currentUserEmail.isNotBlank() && !uiState.operatorEmailChecked) {
            onAutoLoginByEmail(currentUid)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = if (operator != null) "অপারেটর: ${operator.fullName}" else "অপারেটর লগইন",
            subtitle = if (operator != null) "${operator.operatorCode} • ${operator.area}" else "কর্মচারী নিজের জিমেইল দিয়ে লগইন",
            trailing = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("operator_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরে যান", tint = Color.White)
                }
            },
        )

        if (operator == null) {
            val context = LocalContext.current
            val loginStore = remember(context) { SavedLoginStore(context) }
            var savedOperators by remember { mutableStateOf(loginStore.getOperators()) }
            var code by remember { mutableStateOf(savedOperators.firstOrNull()?.operatorCode ?: "") }
            var password by remember { mutableStateOf(savedOperators.firstOrNull()?.password ?: "") }
            var showPassword by remember { mutableStateOf(false) }
            var saveCredentials by remember { mutableStateOf(true) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .imePadding(),
                contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BdGreenPrimary.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "আপনার সাইন-ইন করা জিমেইল",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = currentUserEmail.ifBlank { "জিমেইল পাওয়া যায়নি" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    uiState.isBusy && !uiState.operatorEmailChecked ->
                                        "আপনার জিমেইলের সাথে যুক্ত অপারেটর আইডি যাচাই করা হচ্ছে..."
                                    uiState.operatorEmailNotLinked ->
                                        "এই জিমেইলটি এখনো কোনো অপারেটর আইডির সাথে যুক্ত করা হয়নি। অফিস কর্তৃপক্ষকে আপনার এই জিমেইলটি যুক্ত করে দিতে বলুন।"
                                    else ->
                                        "অফিস থেকে আপনার জিমেইল যুক্ত করা থাকলে সরাসরি অপারেটর প্যানেল খুলে যাবে।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.operatorEmailNotLinked) BdRedPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onAutoLoginByEmail(currentUid) },
                                    enabled = !uiState.isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BdGreenPrimary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("operator_email_recheck_btn"),
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("আবার যাচাই")
                                }
                                OutlinedButton(
                                    onClick = onSwitchAccount,
                                    enabled = !uiState.isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("operator_switch_gmail_btn"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("অন্য জিমেইল")
                                }
                            }
                        }
                    }
                }
                if (savedOperators.isNotEmpty()) {
                    item {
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
                                        text = "সংরক্ষিত অপারেটর লগইন",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BdGreenPrimary,
                                    )
                                }
                                savedOperators.forEach { op ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                code = op.operatorCode
                                                password = op.password
                                                onLoginOperator(op.operatorCode, op.password, currentUid)
                                            }
                                            .testTag("saved_operator_card_${op.operatorCode}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = op.operatorCode,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = "পাসওয়ার্ড সংরক্ষিত • ট্যাপ করে লগইন করুন",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = { savedOperators = loginStore.removeOperator(op.operatorCode) },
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
                            }
                        }
                    }
                }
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
                                text = "অফিস প্রদত্ত অপারেটর আইডি (যেমন: OP101) ও পাসওয়ার্ড দিয়ে লগইন করুন। আপনার সকল কাজ সরাসরি মূল অফিসে যুক্ত হবে।",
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
                                    .testTag("operator_password_input"),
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
                                    modifier = Modifier.testTag("operator_save_credentials_checkbox"),
                                )
                                Text(
                                    text = "অপারেটর আইডি ও পাসওয়ার্ড সেভ করে রাখুন",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (!uiState.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = uiState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BdRedPrimary,
                                )
                            }
                            Button(
                                onClick = {
                                    if (saveCredentials && code.trim().length >= 3 && password.isNotBlank()) {
                                        savedOperators = loginStore.saveOperator(
                                            SavedOperatorAccount(operatorCode = code, password = password),
                                        )
                                    }
                                    onLoginOperator(code, password, currentUid)
                                },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("operator_login_submit"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BdRedPrimary,
                                    contentColor = Color.White,
                                ),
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
            NotificationPermissionEffect()
            var selectedTab by remember { mutableIntStateOf(0) }
            BackHandler(enabled = selectedTab != 0) {
                selectedTab = 0
            }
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

            if (uiState.pendingComplaintCount > 0 && selectedTab != 1) {
                Surface(
                    color = BdRedContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable { selectedTab = 1 }
                        .testTag("operator_pending_complaints_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = BdRedPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${uiState.pendingComplaintCount}টি পেন্ডিং অভিযোগ রয়েছে — দেখতে এখানে ট্যাপ করুন",
                            style = MaterialTheme.typography.labelMedium,
                            color = BdRedPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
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
