package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.CustomerAccount
import com.example.data.DEFAULT_ADMIN_INITIAL_PASS
import com.example.data.DEFAULT_ADMIN_USERNAME
import com.example.data.FormatUtils
import com.example.data.OWNER_EMAIL
import com.example.data.OperatorAccount
import com.example.data.SavedAdminAccount
import com.example.data.SavedLoginStore
import com.example.data.TxType
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.NotificationPermissionEffect
import com.example.ui.components.StatSummaryCard
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldContainer
import com.example.ui.viewmodel.PortalUiState

@Composable
fun AdminPanelScreen(
    uiState: PortalUiState,
    onBack: () -> Unit,
    onLoginAdmin: (String, String) -> Unit,
    onCreateOperator: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateOperatorEmail: (String, String, () -> Unit) -> Unit,
    onUpdateOperatorWhatsApp: (String, String, () -> Unit) -> Unit,
    onToggleOperator: (OperatorAccount) -> Unit,
    onResetOperatorPassword: (String, String, () -> Unit) -> Unit,
    onUnbindDevice: (OperatorAccount) -> Unit,
    onDeleteOperator: (OperatorAccount) -> Unit,
    onCreateCustomer: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCustomerWhatsApp: (String, String, () -> Unit) -> Unit,
    onToggleCustomer: (CustomerAccount) -> Unit,
    onResetCustomerPassword: (String, String, () -> Unit) -> Unit,
    onUnbindCustomerDevice: (CustomerAccount) -> Unit,
    onDeleteCustomer: (CustomerAccount) -> Unit,
    onAddTransaction: (TxType, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onUpdateComplaint: (String, ComplaintStatus, String, String, () -> Unit) -> Unit,
    onUpdateRequest: (String, ConnectionStatus, String, String, () -> Unit) -> Unit,
    onSaveCredentials: (String, String, String) -> Unit,
    onResetCredentials: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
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
            title = "অ্যাডমিন কন্ট্রোল প্যানেল",
            subtitle = if (uiState.isAdminAuthenticated) {
                "লগইনকৃত: ${uiState.adminConfig?.adminUsername ?: "admin"}"
            } else {
                "সুরক্ষিত অ্যাডমিন লগইন"
            },
            trailing = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরে যান", tint = Color.White)
                }
            },
        )

        if (!uiState.isAdminAuthenticated) {
            AdminLoginForm(
                isOwnerGoogleUser = uiState.isOwnerGoogleUser,
                hasExistingConfig = uiState.adminConfig != null,
                savedUsername = uiState.adminConfig?.adminUsername ?: DEFAULT_ADMIN_USERNAME,
                isBusy = uiState.isBusy,
                errorMessage = uiState.errorMessage,
                onLogin = onLoginAdmin,
                onResetCredentials = onResetCredentials,
            )
        } else {
            NotificationPermissionEffect()
            var selectedTab by remember { mutableIntStateOf(0) }
            BackHandler(enabled = selectedTab != 0) {
                selectedTab = 0
            }
            val tabs = listOf(
                "ড্যাশবোর্ড",
                "গ্রাহক (${uiState.customers.size})",
                "অপারেটর (${uiState.operators.size})",
                "হিসাব খাতা",
                "অভিযোগ (${uiState.pendingComplaintCount})",
                "নতুন সংযোগ (${uiState.pendingConnectionCount})",
                "সেটিংস",
            )

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BdGreenPrimary,
                edgePadding = 8.dp,
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            if (uiState.pendingComplaintCount > 0 && selectedTab != 4) {
                Surface(
                    color = BdRedContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTab = 4 }
                        .testTag("admin_pending_complaints_banner"),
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

            uiState.dataErrorMessage?.let { err ->
                Surface(
                    color = BdRedContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = BdRedPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
            ) {
                when (selectedTab) {
                    0 -> AdminDashboardOverview(uiState = uiState)
                    1 -> CustomerManagerTab(
                        customers = uiState.customers,
                        isBusy = uiState.isBusy,
                        onCreateCustomer = onCreateCustomer,
                        onUpdateWhatsApp = onUpdateCustomerWhatsApp,
                        onToggleActive = onToggleCustomer,
                        onResetPassword = onResetCustomerPassword,
                        onUnbindDevice = onUnbindCustomerDevice,
                        onDeleteCustomer = onDeleteCustomer,
                    )
                    2 -> OperatorManagerTab(
                        operators = uiState.operators,
                        transactions = uiState.transactions,
                        isBusy = uiState.isBusy,
                        onCreateOperator = onCreateOperator,
                        onUpdateEmail = onUpdateOperatorEmail,
                        onUpdateWhatsApp = onUpdateOperatorWhatsApp,
                        onToggleActive = onToggleOperator,
                        onResetPassword = onResetOperatorPassword,
                        onUnbindDevice = onUnbindDevice,
                        onDeleteOperator = onDeleteOperator,
                    )
                    3 -> LedgerTab(
                        transactions = uiState.transactions,
                        isBusy = uiState.isBusy,
                        allowDelete = true,
                        onAddTransaction = onAddTransaction,
                        onDeleteTransaction = onDeleteTransaction,
                    )
                    4 -> ComplaintsManagementTab(
                        complaints = uiState.complaints,
                        isAdmin = true,
                        defaultOperatorCode = "ADMIN",
                        operators = uiState.operators,
                        onUpdateComplaint = onUpdateComplaint,
                    )
                    5 -> ConnectionRequestsTab(
                        requests = uiState.connectionRequests,
                        isAdmin = true,
                        defaultOperatorCode = "ADMIN",
                        onUpdateRequest = onUpdateRequest,
                    )
                    6 -> AdminSettingsTab(
                        adminConfig = uiState.adminConfig,
                        isBusy = uiState.isBusy,
                        onSaveCredentials = onSaveCredentials,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminLoginForm(
    isOwnerGoogleUser: Boolean,
    hasExistingConfig: Boolean,
    savedUsername: String,
    isBusy: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onResetCredentials: (String, String, () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val loginStore = remember(context) { SavedLoginStore(context) }
    var savedAdmin by remember { mutableStateOf(if (isOwnerGoogleUser) loginStore.getAdmin() else null) }
    var username by remember(savedUsername, savedAdmin) {
        mutableStateOf(
            savedAdmin?.username
                ?: if (hasExistingConfig) savedUsername else "",
        )
    }
    var password by remember(savedAdmin) { mutableStateOf(savedAdmin?.password ?: "") }
    var saveCredentials by remember { mutableStateOf(savedAdmin != null) }
    var showPassword by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, BdGreenPrimary.copy(alpha = 0.4f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = BdGreenContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = BdGreenPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Text(
                        text = "অ্যাডমিন লগইন",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!isOwnerGoogleUser) {
                        Surface(
                            color = BdRedContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "সতর্কতা: অ্যাডমিন প্যানেল শুধুমাত্র মালিকের ভেরিফায়েড Google অ্যাকাউন্ট ($OWNER_EMAIL) এর জন্য অনুমোদিত।",
                                style = MaterialTheme.typography.bodySmall,
                                color = BdRedPrimary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else if (!hasExistingConfig) {
                        Surface(
                            color = BdGreenContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "প্রথমবার সেটআপ: ইউজারনেম '$DEFAULT_ADMIN_USERNAME' ও পাসওয়ার্ড '$DEFAULT_ADMIN_INITIAL_PASS' দিয়ে লগইন করুন। প্রবেশের পর সেটিংস থেকে সাথে সাথে পরিবর্তন করতে পারবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = BdGreenPrimary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("অ্যাডমিন ইউজারনেম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_username"),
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
                            .testTag("admin_login_password"),
                    )

                    if (isOwnerGoogleUser) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { saveCredentials = !saveCredentials },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = saveCredentials,
                                onCheckedChange = { saveCredentials = it },
                                modifier = Modifier.testTag("admin_save_credentials_checkbox"),
                            )
                            Text(
                                text = "অ্যাডমিন ইউজারনেম ও পাসওয়ার্ড এই ফোনে সেভ রাখুন",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (savedAdmin != null) {
                            TextButton(
                                onClick = {
                                    loginStore.clearAdmin()
                                    savedAdmin = null
                                    password = ""
                                    saveCredentials = false
                                },
                                modifier = Modifier.testTag("admin_clear_saved_btn"),
                            ) {
                                Text(
                                    text = "সংরক্ষিত পাসওয়ার্ড মুছে ফেলুন",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = BdRedPrimary,
                        )
                    }

                    Button(
                        onClick = {
                            if (isOwnerGoogleUser) {
                                if (saveCredentials && username.trim().isNotEmpty() && password.isNotEmpty()) {
                                    val acc = SavedAdminAccount(username.trim(), password)
                                    loginStore.saveAdmin(acc)
                                    savedAdmin = acc
                                } else if (!saveCredentials) {
                                    loginStore.clearAdmin()
                                    savedAdmin = null
                                }
                            }
                            onLogin(username, password)
                        },
                        enabled = !isBusy && isOwnerGoogleUser,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("admin_login_submit"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BdGreenPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("অ্যাডমিন প্যানেলে প্রবেশ করুন")
                        }
                    }

                    if (isOwnerGoogleUser) {
                        TextButton(
                            onClick = { showResetDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_forgot_password_btn"),
                        ) {
                            Text(
                                text = "পাসওয়ার্ড ভুলে গেছেন? নতুন পাসওয়ার্ড সেট করুন",
                                color = BdRedPrimary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        var resetUsername by remember { mutableStateOf(savedUsername.ifBlank { DEFAULT_ADMIN_USERNAME }) }
        var resetPass by remember { mutableStateOf("") }
        var resetConfirm by remember { mutableStateOf("") }
        var showResetPass by remember { mutableStateOf(false) }
        var localResetError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isBusy) showResetDialog = false },
            title = { Text("অ্যাডমিন পাসওয়ার্ড রিসেট") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "আপনার ভেরিফায়েড মালিক অ্যাকাউন্ট ($OWNER_EMAIL) দিয়ে নতুন ইউজারনেম ও পাসওয়ার্ড সেট করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = resetUsername,
                        onValueChange = { resetUsername = it },
                        label = { Text("নতুন অ্যাডমিন ইউজারনেম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reset_username_input"),
                    )
                    OutlinedTextField(
                        value = resetPass,
                        onValueChange = { resetPass = it },
                        label = { Text("নতুন পাসওয়ার্ড *") },
                        placeholder = { Text("কমপক্ষে ৬ অক্ষর") },
                        singleLine = true,
                        visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showResetPass = !showResetPass }) {
                                Icon(
                                    imageVector = if (showResetPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "পাসওয়ার্ড দেখুন",
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reset_password_input"),
                    )
                    OutlinedTextField(
                        value = resetConfirm,
                        onValueChange = { resetConfirm = it },
                        label = { Text("পাসওয়ার্ড আবার লিখুন") },
                        singleLine = true,
                        visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reset_confirm_input"),
                    )
                    if (!localResetError.isNullOrBlank()) {
                        Text(
                            text = localResetError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = BdRedPrimary,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            resetUsername.trim().length < 3 ->
                                localResetError = "ইউজারনেম কমপক্ষে ৩ অক্ষরের হতে হবে।"
                            resetPass.length < 6 ->
                                localResetError = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                            resetPass != resetConfirm ->
                                localResetError = "দুইটি পাসওয়ার্ড মেলেনি!"
                            else -> {
                                localResetError = null
                                onResetCredentials(resetUsername, resetPass) {
                                    showResetDialog = false
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("admin_reset_submit_btn"),
                ) {
                    Text("সেট করে প্রবেশ করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    enabled = !isBusy,
                ) {
                    Text("বাতিল")
                }
            },
        )
    }
}

@Composable
private fun AdminDashboardOverview(uiState: PortalUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    label = "মোট আয়",
                    value = FormatUtils.formatTaka(uiState.totalIncome),
                    icon = Icons.Filled.TrendingUp,
                    accentColor = BdGreenPrimary,
                    containerColor = BdGreenContainer,
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    label = "মোট ব্যয়",
                    value = FormatUtils.formatTaka(uiState.totalExpense),
                    icon = Icons.Filled.MoneyOff,
                    accentColor = BdRedPrimary,
                    containerColor = BdRedContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    label = "নীট ব্যালেন্স",
                    value = FormatUtils.formatTaka(uiState.netBalance),
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = BdGreenPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    label = "মোট বকেয়া",
                    value = FormatUtils.formatTaka(uiState.totalDue),
                    icon = Icons.Filled.PendingActions,
                    accentColor = GoldAmber,
                    containerColor = GoldContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    label = "সক্রিয় অপারেটর",
                    value = "${uiState.activeOperatorCount} / ${uiState.operators.size}",
                    icon = Icons.Filled.Badge,
                    accentColor = BdGreenPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    label = "নতুন অভিযোগ",
                    value = "${uiState.pendingComplaintCount}",
                    icon = Icons.Filled.ReportProblem,
                    accentColor = BdRedPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    label = "সক্রিয় গ্রাহক আইডি",
                    value = "${uiState.activeCustomerCount} / ${uiState.customers.size}",
                    icon = Icons.Filled.Group,
                    accentColor = BdGreenPrimary,
                    containerColor = BdGreenContainer,
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    label = "নতুন সংযোগ আবেদন",
                    value = "${uiState.pendingConnectionCount}",
                    icon = Icons.Filled.PendingActions,
                    accentColor = GoldAmber,
                    containerColor = GoldContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
