package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.AdminConfig
import com.example.data.ComplaintStatus
import com.example.data.ComplaintTicket
import com.example.data.ConnectionRequest
import com.example.data.ConnectionStatus
import com.example.data.DEFAULT_PORTAL_URL
import com.example.data.FormatUtils
import com.example.data.LedgerTransaction
import com.example.data.MashfiCatalog
import com.example.data.OperatorAccount
import com.example.data.TxType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.buildCustomerComplaintConfirmationMessage
import com.example.ui.components.buildNewComplaintWhatsAppMessage
import com.example.ui.components.buildResolvedComplaintWhatsAppMessage
import com.example.ui.components.dialPhone
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldContainer

@Composable
fun OperatorManagerTab(
    operators: List<OperatorAccount>,
    transactions: List<LedgerTransaction>,
    isBusy: Boolean,
    onCreateOperator: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateEmail: (String, String, () -> Unit) -> Unit,
    onUpdateWhatsApp: (String, String, () -> Unit) -> Unit,
    onToggleActive: (OperatorAccount) -> Unit,
    onResetPassword: (String, String, () -> Unit) -> Unit,
    onUnbindDevice: (OperatorAccount) -> Unit,
    onDeleteOperator: (OperatorAccount) -> Unit,
) {
    val context = LocalContext.current
    var showCreateForm by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<OperatorAccount?>(null) }
    var emailTarget by remember { mutableStateOf<OperatorAccount?>(null) }
    var waTarget by remember { mutableStateOf<OperatorAccount?>(null) }

    if (showCreateForm) {
        var code by remember { mutableStateOf("OP10${operators.size + 1}") }
        var email by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var whatsapp by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("") }
        var roleTitle by remember { mutableStateOf("কালেক্টর ও টেকনিশিয়ান") }
        var password by remember { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }
        var localError by remember { mutableStateOf<String?>(null) }

        BackHandler {
            if (!isBusy) showCreateForm = false
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { if (!isBusy) showCreateForm = false },
                        enabled = !isBusy,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "নতুন অপারেটর তৈরি",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("অপারেটর আইডি *") },
                            placeholder = { Text("যেমন: OP101 বা asad001") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_code_input"),
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("কর্মচারীর জিমেইল (ঐচ্ছিক)") },
                            placeholder = { Text("খালি রাখলেও আইডি ও পাসওয়ার্ড দিয়ে লগইন হবে") },
                            supportingText = { Text("চাইলে কর্মচারীর জিমেইল দিলে এক ক্লিকেই অটো-লগইন হবে") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_email_input"),
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("কর্মচারীর নাম *") },
                            placeholder = { Text("পুরো নাম লিখুন") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_name_input"),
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
                                .testTag("operator_create_phone_input"),
                        )
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text("হোয়াটসঅ্যাপ নম্বর *") },
                            placeholder = { Text("01XXXXXXXXX") },
                            supportingText = { Text("অভিযোগের নোটিফিকেশন এই হোয়াটসঅ্যাপ নম্বরে পাঠানো হবে") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_whatsapp_input"),
                        )
                        OutlinedTextField(
                            value = area,
                            onValueChange = { area = it },
                            label = { Text("এলাকা *") },
                            placeholder = { Text("গ্রাম / এলাকার নাম") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_area_input"),
                        )
                        OutlinedTextField(
                            value = roleTitle,
                            onValueChange = { roleTitle = it },
                            label = { Text("পদবি *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_role_input"),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("লগইন পাসওয়ার্ড *") },
                            placeholder = { Text("কমপক্ষে ৪ অক্ষর") },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "পাসওয়ার্ড দেখুন",
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_create_password_input"),
                        )
                        if (!localError.isNullOrBlank()) {
                            Text(
                                text = localError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val cleanEmail = email.replace(Regex("\\s+"), "").lowercase(java.util.Locale.US)
                                val resolvedWa = whatsapp.trim().ifBlank { phone.trim() }
                                when {
                                    code.trim().length < 3 -> localError = "অপারেটর আইডি কমপক্ষে ৩ অক্ষরের দিন।"
                                    cleanEmail.isNotEmpty() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(cleanEmail) ->
                                        localError = "সঠিক জিমেইল অ্যাড্রেস লিখুন অথবা খালি রাখুন।"
                                    name.trim().length < 2 -> localError = "কর্মচারীর নাম লিখুন।"
                                    phone.trim().length < 6 -> localError = "সঠিক মোবাইল নম্বর লিখুন।"
                                    resolvedWa.filter { it.isDigit() }.length < 6 -> localError = "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
                                    area.trim().isEmpty() -> localError = "এলাকার নাম লিখুন।"
                                    roleTitle.trim().length < 2 -> localError = "পদবি লিখুন।"
                                    password.length < 4 -> localError = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"
                                    else -> {
                                        localError = null
                                        onCreateOperator(code, cleanEmail, name, phone, resolvedWa, area, roleTitle, password) {
                                            showCreateForm = false
                                        }
                                    }
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BdGreenPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("operator_create_submit_btn"),
                        ) {
                            Text("তৈরি করুন", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showCreateForm = false },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("বাতিল")
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = { showCreateForm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("admin_create_operator_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BdGreenPrimary,
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন অপারেটর আইডি তৈরি করুন")
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BdGreenContainer.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, BdGreenPrimary.copy(alpha = 0.3f)),
            ) {
                Text(
                    text = "টিপস: Google ভেরিফিকেশন ছাড়াই চালাতে চাইলে Google Cloud Console > Audience > Test users-এ অপারেটরদের জিমেইলগুলো (১০০টি পর্যন্ত ফ্রি) যোগ করে দিন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (operators.isEmpty()) {
            item {
                EmptyStateView(
                    title = "কোনো অপারেটর নেই",
                    subtitle = "কর্মচারীদের জন্য অপারেটর আইডি ও পাসওয়ার্ড তৈরি করুন।",
                )
            }
        } else {
            items(operators, key = { it.id.ifBlank { it.operatorCode } }) { op ->
                val opIncome = transactions
                    .filter { it.operatorCode == op.operatorCode && it.txType == TxType.INCOME.code }
                    .sumOf { it.amount }
                val opExpense = transactions
                    .filter { it.operatorCode == op.operatorCode && it.txType == TxType.EXPENSE.code }
                    .sumOf { it.amount }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${op.fullName} (${op.operatorCode})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${op.roleTitle} • ${op.area} • ${op.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (op.email.isNotBlank()) "জিমেইল: ${op.email}" else "আইডি ও পাসওয়ার্ড লগইন (জিমেইল ঐচ্ছিক)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (op.email.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "হোয়াটসঅ্যাপ: ${op.whatsappNumber.ifBlank { op.phone }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BdGreenPrimary,
                                )
                            }
                            StatusPill(
                                text = if (op.active) "সক্রিয়" else "বন্ধ",
                                backgroundColor = if (op.active) BdGreenContainer else BdRedContainer,
                                contentColor = if (op.active) BdGreenPrimary else BdRedPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "আদায়: ${FormatUtils.formatTaka(opIncome)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BdGreenPrimary,
                            )
                            Text(
                                text = "ব্যয়: ${FormatUtils.formatTaka(opExpense)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BdRedPrimary,
                            )
                            Text(
                                text = if (op.assignedUid.isNotBlank()) "ডিভাইস যুক্ত" else "মুক্ত",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            IconButton(onClick = { onToggleActive(op) }) {
                                Icon(
                                    imageVector = if (op.active) Icons.Filled.ToggleOn else Icons.Filled.ToggleOff,
                                    contentDescription = "সক্রিয়/বন্ধ",
                                    tint = if (op.active) BdGreenPrimary else BdRedPrimary,
                                )
                            }
                            IconButton(onClick = { waTarget = op }) {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = "হোয়াটসঅ্যাপ নম্বর পরিবর্তন করুন",
                                    tint = BdGreenPrimary,
                                )
                            }
                            IconButton(onClick = { emailTarget = op }) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = "জিমেইল যুক্ত বা পরিবর্তন করুন",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = { resetTarget = op }) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = "পাসওয়ার্ড পরিবর্তন",
                                    tint = GoldAmber,
                                )
                            }
                            if (op.assignedUid.isNotBlank()) {
                                IconButton(onClick = { onUnbindDevice(op) }) {
                                    Icon(
                                        imageVector = Icons.Filled.PhonelinkErase,
                                        contentDescription = "ডিভাইস রিসেট",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteOperator(op) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "মুছুন",
                                    tint = BdRedPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    resetTarget?.let { target ->
        var newPass by remember { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("${target.operatorCode} পাসওয়ার্ড রিসেট") },
            text = {
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("নতুন পাসওয়ার্ড *") },
                    placeholder = { Text("কমপক্ষে ৪ অক্ষর") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "পাসওয়ার্ড দেখুন",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPassword(target.operatorCode, newPass) { resetTarget = null }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdRedPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("সেভ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }) { Text("বাতিল") }
            },
        )
    }

    emailTarget?.let { target ->
        var newEmail by remember { mutableStateOf(target.email) }
        var emailErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { emailTarget = null },
            title = { Text("${target.operatorCode} এর জিমেইল") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "কর্মচারীর নিজের জিমেইল দিন—ওই জিমেইল দিয়ে অ্যাপে ঢুকলেই সরাসরি অপারেটর প্যানেল খুলবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("কর্মচারীর জিমেইল *") },
                        placeholder = { Text("যেমন: asad@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!emailErr.isNullOrBlank()) {
                        Text(
                            text = emailErr ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = newEmail.replace(Regex("\\s+"), "").lowercase(java.util.Locale.US)
                        if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(cleaned)) {
                            emailErr = "সঠিক জিমেইল অ্যাড্রেস লিখুন।"
                        } else {
                            emailErr = null
                            onUpdateEmail(target.operatorCode, cleaned) { emailTarget = null }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("সেভ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { emailTarget = null }) { Text("বাতিল") }
            },
        )
    }

    waTarget?.let { target ->
        var newWa by remember { mutableStateOf(target.whatsappNumber.ifBlank { target.phone }) }
        var waErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { waTarget = null },
            title = { Text("${target.operatorCode} এর হোয়াটসঅ্যাপ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "অভিযোগ আসলে এই হোয়াটসঅ্যাপ নম্বরে ১-ট্যাপে মেসেজ পাঠানো যাবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newWa,
                        onValueChange = { newWa = it },
                        label = { Text("হোয়াটসঅ্যাপ নম্বর *") },
                        placeholder = { Text("01XXXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!waErr.isNullOrBlank()) {
                        Text(
                            text = waErr ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                newWa,
                                "আসসালামু আলাইকুম ${target.fullName}, মাশফি অনলাইন অপারেটর হোয়াটসঅ্যাপ সংযোগ পরীক্ষা।",
                            )
                        },
                    ) { Text("টেস্ট") }
                    Button(
                        onClick = {
                            if (newWa.filter { it.isDigit() }.length < 6) {
                                waErr = "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
                            } else {
                                waErr = null
                                onUpdateWhatsApp(target.operatorCode, newWa) { waTarget = null }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BdGreenPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("সেভ করুন")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { waTarget = null }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
fun LedgerTab(
    transactions: List<LedgerTransaction>,
    isBusy: Boolean,
    allowDelete: Boolean,
    onAddTransaction: (TxType, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteTransaction: (String) -> Unit,
) {
    var filterType by remember { mutableStateOf<TxType?>(null) }
    var showAddForm by remember { mutableStateOf(false) }

    if (showAddForm) {
        var txType by remember { mutableStateOf(TxType.INCOME) }
        var category by remember { mutableStateOf(MashfiCatalog.incomeCategories.first()) }
        var customerId by remember { mutableStateOf("") }
        var customerName by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var monthLabel by remember { mutableStateOf(FormatUtils.currentMonthLabel()) }
        var note by remember { mutableStateOf("") }

        BackHandler {
            if (!isBusy) showAddForm = false
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { if (!isBusy) showAddForm = false },
                        enabled = !isBusy,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "নতুন হিসাব এন্ট্রি",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TxType.entries.forEach { t ->
                                FilterChip(
                                    selected = txType == t,
                                    onClick = {
                                        txType = t
                                        category = if (t == TxType.EXPENSE) {
                                            MashfiCatalog.expenseCategories.first()
                                        } else {
                                            MashfiCatalog.incomeCategories.first()
                                        }
                                    },
                                    label = { Text(t.labelBn) },
                                )
                            }
                        }
                        val categories = if (txType == TxType.EXPENSE) {
                            MashfiCatalog.expenseCategories
                        } else {
                            MashfiCatalog.incomeCategories
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                            label = { Text("টাকার পরিমাণ (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customerId,
                            onValueChange = { customerId = it },
                            label = { Text("গ্রাহক আইডি") },
                            placeholder = { Text("ঐচ্ছিক") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("গ্রাহক / খাত") },
                            placeholder = { Text("ঐচ্ছিক") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = monthLabel,
                            onValueChange = { monthLabel = it },
                            label = { Text("মাস") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("মন্তব্য / রসিদ নোট") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onAddTransaction(txType, category, customerId, customerName, amount, monthLabel, note) {
                                    showAddForm = false
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BdGreenPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                        ) {
                            Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showAddForm = false },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("বাতিল")
                        }
                    }
                }
            }
        }
        return
    }

    val filtered = remember(transactions, filterType) {
        if (filterType == null) transactions else transactions.filter { it.txType == filterType!!.code }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Button(
                onClick = { showAddForm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("add_transaction_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BdGreenPrimary,
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Filled.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন হিসাব (আয় / ব্যয় / বকেয়া) লিখুন")
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterType == null,
                    onClick = { filterType = null },
                    label = { Text("সব (${transactions.size})") },
                )
                TxType.entries.forEach { t ->
                    FilterChip(
                        selected = filterType == t,
                        onClick = { filterType = t },
                        label = { Text(t.labelBn) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "কোনো হিসাব পাওয়া যায়নি",
                    subtitle = "উপরের বাটন থেকে নতুন আয়, ব্যয় বা বকেয়া এন্ট্রি যোগ করুন।",
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                val type = TxType.fromCode(tx.txType)
                val accent = when (type) {
                    TxType.INCOME -> BdGreenPrimary
                    TxType.EXPENSE -> BdRedPrimary
                    TxType.DUE -> GoldAmber
                }
                val bg = when (type) {
                    TxType.INCOME -> BdGreenContainer
                    TxType.EXPENSE -> BdRedContainer
                    TxType.DUE -> GoldContainer
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusPill(text = type.labelBn, backgroundColor = bg, contentColor = accent)
                                Text(
                                    text = tx.category,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (tx.customerName.isNotBlank() || tx.customerId.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "গ্রাহক: ${tx.customerName} ${if (tx.customerId.isNotBlank()) "(${tx.customerId})" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (tx.note.isNotBlank()) {
                                Text(
                                    text = tx.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${tx.operatorName} (${tx.operatorCode}) • ${FormatUtils.formatTimestamp(tx.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FormatUtils.formatTaka(tx.amount),
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                            if (allowDelete) {
                                IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "মুছুন",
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
}

@Composable
fun ComplaintsManagementTab(
    complaints: List<ComplaintTicket>,
    isAdmin: Boolean,
    defaultOperatorCode: String,
    operators: List<OperatorAccount> = emptyList(),
    onUpdateComplaint: (String, ComplaintStatus, String, String, () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var filterStatus by remember { mutableStateOf<ComplaintStatus?>(ComplaintStatus.PENDING) }
    var editTicket by remember { mutableStateOf<ComplaintTicket?>(null) }
    var notifyOperatorTicket by remember { mutableStateOf<ComplaintTicket?>(null) }
    var resolvedNotifyInfo by remember { mutableStateOf<Pair<ComplaintTicket, String>?>(null) }

    val pendingCount = complaints.count { it.status == ComplaintStatus.PENDING.code }
    val inProgressCount = complaints.count { it.status == ComplaintStatus.IN_PROGRESS.code }
    val resolvedCount = complaints.count { it.status == ComplaintStatus.RESOLVED.code }

    val displayedComplaints = remember(complaints, filterStatus) {
        if (filterStatus == null) complaints else complaints.filter { it.status == filterStatus!!.code }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterStatus == ComplaintStatus.PENDING,
                    onClick = { filterStatus = ComplaintStatus.PENDING },
                    label = { Text("পেন্ডিং ($pendingCount)") },
                    modifier = Modifier.testTag("complaints_filter_pending"),
                )
                FilterChip(
                    selected = filterStatus == ComplaintStatus.IN_PROGRESS,
                    onClick = { filterStatus = ComplaintStatus.IN_PROGRESS },
                    label = { Text("চলমান ($inProgressCount)") },
                    modifier = Modifier.testTag("complaints_filter_progress"),
                )
                FilterChip(
                    selected = filterStatus == ComplaintStatus.RESOLVED,
                    onClick = { filterStatus = ComplaintStatus.RESOLVED },
                    label = { Text("হিস্ট্রি ($resolvedCount)") },
                    modifier = Modifier.testTag("complaints_filter_resolved"),
                )
                FilterChip(
                    selected = filterStatus == null,
                    onClick = { filterStatus = null },
                    label = { Text("সব (${complaints.size})") },
                    modifier = Modifier.testTag("complaints_filter_all"),
                )
            }
        }

        if (displayedComplaints.isEmpty()) {
            item {
                EmptyStateView(
                    title = when (filterStatus) {
                        ComplaintStatus.PENDING -> "কোনো পেন্ডিং অভিযোগ নেই"
                        ComplaintStatus.RESOLVED -> "হিস্ট্রিতে এখনো কোনো কাজ নেই"
                        else -> "এই তালিকায় কোনো অভিযোগ নেই"
                    },
                    subtitle = if (filterStatus == ComplaintStatus.PENDING && complaints.isNotEmpty()) {
                        "সব অভিযোগ বা হিস্ট্রি দেখতে উপরের বাটনে চাপ দিন।"
                    } else {
                        "গ্রাহকদের জমা দেওয়া অভিযোগ এখানে সাথে সাথে দেখা যাবে।"
                    },
                )
            }
        } else {
            items(displayedComplaints, key = { it.id }) { ticket ->
                val st = ComplaintStatus.fromCode(ticket.status)
                val (bg, fg) = when (st) {
                    ComplaintStatus.PENDING -> BdRedContainer to BdRedPrimary
                    ComplaintStatus.IN_PROGRESS -> GoldContainer to GoldAmber
                    ComplaintStatus.RESOLVED -> BdGreenContainer to BdGreenPrimary
                }
                val canEdit = isAdmin || st != ComplaintStatus.RESOLVED
                val customerWa = ticket.whatsappNumber.ifBlank { ticket.phone }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (st == ComplaintStatus.PENDING) 1.5.dp else 1.dp,
                        color = if (st == ComplaintStatus.PENDING) BdRedPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val customerTitle = if (ticket.customerId.isNotBlank()) {
                                "${ticket.customerName} (${ticket.customerId})"
                            } else {
                                "${ticket.customerName} (সরাসরি অভিযোগ)"
                            }
                            Text(
                                text = customerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPill(text = st.labelBn, backgroundColor = bg, contentColor = fg)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${ticket.category} • ${ticket.area}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BdGreenPrimary,
                        )
                        Text(
                            text = "মোবাইল: ${ticket.phone} • হোয়াটসঅ্যাপ: $customerWa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ticket.description,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (ticket.resolutionNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "সমাধান নোট: ${ticket.resolutionNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BdGreenPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { dialPhone(context, ticket.phone) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("কল")
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = if (st == ComplaintStatus.RESOLVED) {
                                        buildResolvedComplaintWhatsAppMessage(ticket, ticket.resolutionNote)
                                    } else {
                                        buildCustomerComplaintConfirmationMessage()
                                    }
                                    openWhatsApp(context, customerWa, msg)
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Chat, null, tint = BdGreenPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (st == ComplaintStatus.RESOLVED) "সমাধান WA" else "গ্রাহক WA")
                            }
                            OutlinedButton(
                                onClick = { notifyOperatorTicket = ticket },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Chat, null, tint = BdRedPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অপারেটর WA")
                            }
                            if (canEdit && st != ComplaintStatus.RESOLVED) {
                                Button(
                                    onClick = {
                                        val noteToSave = ticket.resolutionNote.ifBlank { "সমস্যার সমাধান করা হয়েছে" }
                                        val opCode = ticket.assignedOperatorId.ifBlank { defaultOperatorCode }
                                        onUpdateComplaint(ticket.id, ComplaintStatus.RESOLVED, opCode, noteToSave) {
                                            resolvedNotifyInfo = ticket to noteToSave
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BdGreenPrimary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("complaint_done_btn_${ticket.id}"),
                                ) {
                                    Text("Done", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (canEdit) {
                                OutlinedButton(
                                    onClick = { editTicket = ticket },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("আপডেট")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editTicket?.let { ticket ->
        var selectedStatus by remember { mutableStateOf(ComplaintStatus.fromCode(ticket.status)) }
        var assignedOp by remember {
            mutableStateOf(ticket.assignedOperatorId.ifBlank { defaultOperatorCode })
        }
        var note by remember { mutableStateOf(ticket.resolutionNote) }

        AlertDialog(
            onDismissRequest = { editTicket = null },
            title = {
                Text(
                    if (ticket.customerId.isNotBlank()) {
                        "অভিযোগ আপডেট (${ticket.customerId})"
                    } else {
                        "অভিযোগ আপডেট (${ticket.customerName})"
                    },
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ComplaintStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(if (st == ComplaintStatus.RESOLVED) "Done (হিস্ট্রি)" else st.labelBn) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assignedOp,
                        onValueChange = { assignedOp = it },
                        label = { Text("দায়িত্বপ্রাপ্ত অপারেটর আইডি") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("সমাধান মন্তব্য") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val savedStatus = selectedStatus
                        val savedNote = note
                        onUpdateComplaint(ticket.id, savedStatus, assignedOp, savedNote) {
                            editTicket = null
                            if (savedStatus == ComplaintStatus.RESOLVED) {
                                resolvedNotifyInfo = ticket to savedNote
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(if (selectedStatus == ComplaintStatus.RESOLVED) "Done" else "আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { editTicket = null }) { Text("বাতিল") }
            },
        )
    }

    notifyOperatorTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = { notifyOperatorTicket = null },
            title = { Text("অপারেটর ও অ্যাডমিন হোয়াটসঅ্যাপ") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "অপারেটর বা অ্যাডমিনের হোয়াটসঅ্যাপে এই অভিযোগটি পাঠান:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val targets = buildList {
                        val seenNumbers = mutableSetOf<String>()
                        operators.filter { it.active }.forEach { op ->
                            val wa = op.whatsappNumber.ifBlank { op.phone }
                            if (wa.isNotBlank() && seenNumbers.add(wa.filter { it.isDigit() })) {
                                add("${op.fullName} (${op.operatorCode})" to wa)
                            }
                        }
                        MashfiCatalog.hotlines.distinctBy { it.personName }.forEach { h ->
                            if (seenNumbers.add(h.dialNumber.filter { it.isDigit() })) {
                                val roleTag = if (h.personName.contains("মন্টু")) "অ্যাডমিন" else "অপারেটর"
                                add("${h.personName} ($roleTag • ${h.displayNumber})" to h.dialNumber)
                            }
                        }
                    }
                    targets.forEach { (label, number) ->
                        OutlinedButton(
                            onClick = {
                                openWhatsApp(context, number, buildNewComplaintWhatsAppMessage(ticket))
                                notifyOperatorTicket = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Chat, null, tint = BdGreenPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { notifyOperatorTicket = null }) { Text("বন্ধ করুন") }
            },
        )
    }

    resolvedNotifyInfo?.let { (ticket, note) ->
        val customerWa = ticket.whatsappNumber.ifBlank { ticket.phone }
        AlertDialog(
            onDismissRequest = { resolvedNotifyInfo = null },
            title = { Text("কাজ সম্পন্ন হয়েছে!") },
            text = {
                Text(
                    text = "গ্রাহক ${ticket.customerName} (${ticket.customerId}) কে হোয়াটসঅ্যাপে ($customerWa) জানিয়ে দিন যে তার অভিযোগ সমাধান হয়েছে।",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        openWhatsApp(context, customerWa, buildResolvedComplaintWhatsAppMessage(ticket, note))
                        resolvedNotifyInfo = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Filled.Chat, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("হোয়াটসঅ্যাপে জানান")
                }
            },
            dismissButton = {
                TextButton(onClick = { resolvedNotifyInfo = null }) { Text("পরে") }
            },
        )
    }
}

@Composable
fun ConnectionRequestsTab(
    requests: List<ConnectionRequest>,
    isAdmin: Boolean,
    defaultOperatorCode: String,
    onUpdateRequest: (String, ConnectionStatus, String, String, () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var editReq by remember { mutableStateOf<ConnectionRequest?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (requests.isEmpty()) {
            item {
                EmptyStateView(
                    title = "কোনো নতুন সংযোগ আবেদন নেই",
                    subtitle = "নতুন গ্রাহকদের আবেদন এখানে সাথে সাথে জমা হবে।",
                )
            }
        } else {
            items(requests, key = { it.id }) { req ->
                val st = ConnectionStatus.fromCode(req.status)
                val (bg, fg) = when (st) {
                    ConnectionStatus.PENDING -> GoldContainer to GoldAmber
                    ConnectionStatus.APPROVED -> BdGreenContainer to BdGreenPrimary
                    ConnectionStatus.CONNECTED -> BdGreenPrimary to Color.White
                    ConnectionStatus.REJECTED -> BdRedContainer to BdRedPrimary
                }
                val canEdit = isAdmin || (st != ConnectionStatus.CONNECTED && st != ConnectionStatus.REJECTED)

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = req.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPill(text = st.labelBn, backgroundColor = bg, contentColor = fg)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${req.packageSpeed} • ৳${req.packagePrice}/মাস • ${req.area}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BdRedPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "ঠিকানা: ${req.address}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (req.nidNumber.isNotBlank()) {
                            Text(
                                text = "NID: ${req.nidNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (req.note.isNotBlank()) {
                            Text(
                                text = "নোট: ${req.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { dialPhone(context, req.phone) },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(req.phone)
                            }
                            if (canEdit) {
                                Button(
                                    onClick = { editReq = req },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BdGreenPrimary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("স্ট্যাটাস")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editReq?.let { req ->
        var selectedStatus by remember { mutableStateOf(ConnectionStatus.fromCode(req.status)) }
        var assignedOp by remember {
            mutableStateOf(req.assignedOperatorId.ifBlank { defaultOperatorCode })
        }
        var note by remember { mutableStateOf(req.adminNote) }

        AlertDialog(
            onDismissRequest = { editReq = null },
            title = { Text("সংযোগ আবেদন আপডেট") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ConnectionStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.labelBn) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assignedOp,
                        onValueChange = { assignedOp = it },
                        label = { Text("অপারেটর আইডি") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("মন্তব্য") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateRequest(req.id, selectedStatus, assignedOp, note) {
                            editReq = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { editReq = null }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
fun AdminSettingsTab(
    adminConfig: AdminConfig?,
    isBusy: Boolean,
    onSaveCredentials: (String, String, String) -> Unit,
) {
    var username by remember(adminConfig) { mutableStateOf(adminConfig?.adminUsername ?: "admin") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var portalUrl by remember(adminConfig) { mutableStateOf(adminConfig?.portalUrl ?: DEFAULT_PORTAL_URL) }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "অ্যাডমিন ইউজারনেম ও পাসওয়ার্ড পরিবর্তন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BdGreenPrimary,
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("নতুন অ্যাডমিন ইউজারনেম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_new_username_input"),
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)") },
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
                            .testTag("admin_new_password_input"),
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("পাসওয়ার্ড পুনরায় লিখুন") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = portalUrl,
                        onValueChange = { portalUrl = it },
                        label = { Text("ওয়েব বিলিং পোর্টাল URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!localError.isNullOrBlank()) {
                        Text(
                            text = localError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = BdRedPrimary,
                        )
                    }

                    Button(
                        onClick = {
                            if (newPassword.length < 6) {
                                localError = "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                            } else if (newPassword != confirmPassword) {
                                localError = "পাসওয়ার্ড দুটি মেলেনি।"
                            } else {
                                localError = null
                                onSaveCredentials(username, newPassword, portalUrl)
                                newPassword = ""
                                confirmPassword = ""
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("admin_save_credentials_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BdRedPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Filled.Save, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("পরিবর্তন সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}
