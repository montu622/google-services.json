package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InternetPackage
import com.example.data.MashfiCatalog
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.components.HotlineCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedPrimary

@Composable
fun NewConnectionScreen(
    preselectedPackage: InternetPackage?,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmit: (
        fullName: String,
        phone: String,
        area: String,
        address: String,
        nid: String,
        pkg: InternetPackage,
        note: String,
        onDone: (String) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPkg by remember(preselectedPackage) {
        mutableStateOf(preselectedPackage ?: MashfiCatalog.packages[1])
    }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var nidNumber by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var submittedRequestId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = "নতুন সংযোগের আবেদন",
            subtitle = "কোনো লগইন ছাড়াই দ্রুত আবেদন করুন",
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (submittedRequestId != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = BdGreenContainer),
                        border = BorderStroke(1.5.dp, BdGreenPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                color = BdGreenPrimary,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "আবেদন সফলভাবে জমা হয়েছে!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BdGreenPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "আবেদন নম্বর: ${submittedRequestId?.takeLast(8)?.uppercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "প্যাকেজ: ${selectedPkg.speedLabel} (৳ ${selectedPkg.priceBdt}/মাস)\nশীঘ্রই আমাদের প্রতিনিধি আপনার সাথে যোগাযোগ করবেন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            OutlinedButton(
                                onClick = {
                                    submittedRequestId = null
                                    fullName = ""
                                    phone = ""
                                    area = ""
                                    address = ""
                                    nidNumber = ""
                                    note = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text("আরেকটি নতুন আবেদন করুন")
                            }
                        }
                    }
                }
            } else {
                item {
                    SectionHeader(
                        title = "১. ইন্টারনেট প্যাকেজ নির্বাচন করুন",
                        icon = Icons.Filled.Speed,
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MashfiCatalog.packages.forEach { pkg ->
                            val isSelected = selectedPkg.id == pkg.id
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPkg = pkg }
                                    .testTag("select_pkg_${pkg.speedMbps}"),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        BdGreenContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) BdRedPrimary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.Speed,
                                            contentDescription = null,
                                            tint = if (isSelected) BdRedPrimary else BdGreenPrimary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "${pkg.speedLabel} — ${pkg.titleBn}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = pkg.badgeBn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "৳ ${pkg.priceBdt}/-",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (isSelected) BdRedPrimary else BdGreenPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "২. আপনার তথ্য দিন",
                        icon = Icons.Filled.AddCircle,
                    )
                }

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
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("পূর্ণ নাম *") },
                                leadingIcon = { Icon(Icons.Filled.Person, null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_name_input"),
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("মোবাইল নম্বর *") },
                                leadingIcon = { Icon(Icons.Filled.Phone, null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_phone_input"),
                            )
                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text("এলাকা / গ্রাম / ওয়ার্ড *") },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_area_input"),
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("বিস্তারিত বাসা/দোকানের ঠিকানা *") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_address_input"),
                            )
                            OutlinedTextField(
                                value = nidNumber,
                                onValueChange = { nidNumber = it },
                                label = { Text("জাতীয় পরিচয়পত্র (NID) নম্বর (ঐচ্ছিক)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("মন্তব্য / কখন সংযোগ চান (ঐচ্ছিক)") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (!errorMessage.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSubmit(
                                        fullName,
                                        phone,
                                        area,
                                        address,
                                        nidNumber,
                                        selectedPkg,
                                        note,
                                    ) { reqId ->
                                        submittedRequestId = reqId
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("submit_connection_request_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BdRedPrimary,
                                    contentColor = Color.White,
                                ),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(
                                        text = "${selectedPkg.speedLabel} (৳${selectedPkg.priceBdt}) সংযোগের আবেদন জমা দিন",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "সরাসরি যোগাযোগ ও হটলাইন",
                    icon = Icons.Filled.PhoneInTalk,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MashfiCatalog.hotlines.forEach { contact ->
                        HotlineCard(contact = contact)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
