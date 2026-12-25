package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.CustomerAccount
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.example.ui.theme.GoldAmber

@Composable
fun CustomerManagerTab(
    customers: List<CustomerAccount>,
    isBusy: Boolean,
    onCreateCustomer: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateWhatsApp: (String, String, () -> Unit) -> Unit,
    onToggleActive: (CustomerAccount) -> Unit,
    onResetPassword: (String, String, () -> Unit) -> Unit,
    onUnbindDevice: (CustomerAccount) -> Unit,
    onDeleteCustomer: (CustomerAccount) -> Unit,
) {
    val context = LocalContext.current
    var showCreateForm by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<CustomerAccount?>(null) }
    var waTarget by remember { mutableStateOf<CustomerAccount?>(null) }

    if (showCreateForm) {
        var code by remember { mutableStateOf("MSF-${101 + customers.size}") }
        var fullName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var whatsapp by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("") }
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
                        text = "নতুন গ্রাহক আইডি তৈরি",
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
                            label = { Text("গ্রাহক আইডি *") },
                            placeholder = { Text("যেমন: MSF-101") },
                            supportingText = { Text("গ্রাহক অভিযোগ জানাতে এই আইডি দিয়ে লগইন করবে") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_create_code_input"),
                        )
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("গ্রাহকের নাম *") },
                            placeholder = { Text("পুরো নাম লিখুন") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_create_name_input"),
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
                                .testTag("customer_create_phone_input"),
                        )
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text("হোয়াটসঅ্যাপ নম্বর *") },
                            placeholder = { Text("01XXXXXXXXX") },
                            supportingText = { Text("খালি রাখলে মোবাইল নম্বরই হোয়াটসঅ্যাপ হিসেবে সেভ হবে") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_create_whatsapp_input"),
                        )
                        OutlinedTextField(
                            value = area,
                            onValueChange = { area = it },
                            label = { Text("এলাকা / ঠিকানা *") },
                            placeholder = { Text("গ্রাম / রোড / বাড়ি") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_create_area_input"),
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
                                .testTag("customer_create_password_input"),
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
                                val resolvedWa = whatsapp.trim().ifBlank { phone.trim() }
                                when {
                                    code.trim().length < 2 -> localError = "গ্রাহক আইডি কমপক্ষে ২ অক্ষরের দিন।"
                                    fullName.trim().length < 2 -> localError = "গ্রাহকের নাম লিখুন।"
                                    phone.trim().length < 6 -> localError = "সঠিক মোবাইল নম্বর লিখুন।"
                                    resolvedWa.filter { it.isDigit() }.length < 6 -> localError = "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
                                    area.trim().isEmpty() -> localError = "এলাকা/ঠিকানা লিখুন।"
                                    password.length < 4 -> localError = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"
                                    else -> {
                                        localError = null
                                        onCreateCustomer(code, fullName, phone, resolvedWa, area, password) {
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
                                .testTag("customer_create_submit_btn"),
                        ) {
                            Text("গ্রাহক আইডি তৈরি করুন", fontWeight = FontWeight.Bold)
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
                    .testTag("admin_create_customer_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BdGreenPrimary,
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন গ্রাহক আইডি তৈরি করুন")
            }
        }

        if (customers.isEmpty()) {
            item {
                EmptyStateView(
                    title = "কোনো গ্রাহক আইডি নেই",
                    subtitle = "প্রতিটি গ্রাহকের জন্য একটি আইডি ও পাসওয়ার্ড তৈরি করে দিন যাতে তারা অভিযোগ জানাতে পারেন।",
                )
            }
        } else {
            items(customers, key = { it.id.ifBlank { it.customerCode } }) { cust ->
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
                                    text = "${cust.fullName} (${cust.customerCode})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${cust.area} • মোবাইল: ${cust.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "হোয়াটসঅ্যাপ: ${cust.whatsappNumber.ifBlank { cust.phone }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BdGreenPrimary,
                                )
                            }
                            StatusPill(
                                text = if (cust.active) "সক্রিয়" else "বন্ধ",
                                backgroundColor = if (cust.active) BdGreenContainer else BdRedContainer,
                                contentColor = if (cust.active) BdGreenPrimary else BdRedPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (cust.assignedUid.isNotBlank()) "ডিভাইস যুক্ত" else "ডিভাইস মুক্ত",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        openWhatsApp(
                                            context,
                                            cust.whatsappNumber.ifBlank { cust.phone },
                                            "আসসালামু আলাইকুম ${cust.fullName}, মাশফি অনলাইন থেকে আপনার গ্রাহক আইডি: ${cust.customerCode}।",
                                        )
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Chat,
                                        contentDescription = "হোয়াটসঅ্যাপে মেসেজ পাঠান",
                                        tint = BdGreenPrimary,
                                    )
                                }
                                IconButton(onClick = { waTarget = cust }) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "হোয়াটসঅ্যাপ নম্বর পরিবর্তন",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { onToggleActive(cust) }) {
                                    Icon(
                                        imageVector = if (cust.active) Icons.Filled.ToggleOn else Icons.Filled.ToggleOff,
                                        contentDescription = "সক্রিয়/বন্ধ",
                                        tint = if (cust.active) BdGreenPrimary else BdRedPrimary,
                                    )
                                }
                                IconButton(onClick = { resetTarget = cust }) {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = "পাসওয়ার্ড পরিবর্তন",
                                        tint = GoldAmber,
                                    )
                                }
                                if (cust.assignedUid.isNotBlank()) {
                                    IconButton(onClick = { onUnbindDevice(cust) }) {
                                        Icon(
                                            imageVector = Icons.Filled.PhonelinkErase,
                                            contentDescription = "ডিভাইস রিসেট",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteCustomer(cust) }) {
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
    }

    resetTarget?.let { target ->
        var newPass by remember { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("${target.customerCode} পাসওয়ার্ড রিসেট") },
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
                        onResetPassword(target.customerCode, newPass) { resetTarget = null }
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

    waTarget?.let { target ->
        var newWa by remember { mutableStateOf(target.whatsappNumber.ifBlank { target.phone }) }
        var waErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { waTarget = null },
            title = { Text("${target.customerCode} হোয়াটসঅ্যাপ নম্বর") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Button(
                    onClick = {
                        if (newWa.filter { it.isDigit() }.length < 6) {
                            waErr = "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
                        } else {
                            waErr = null
                            onUpdateWhatsApp(target.customerCode, newWa) { waTarget = null }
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
                TextButton(onClick = { waTarget = null }) { Text("বাতিল") }
            },
        )
    }
}
