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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.GoogleSignInButton
import com.example.auth.signOutGoogle
import com.example.data.UserPortalRole
import com.example.ui.components.BangladeshFlagHeader
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedContainer
import com.example.ui.theme.BdRedPrimary
import com.google.firebase.auth.FirebaseUser

@Composable
fun PortalHubScreen(
    currentUser: FirebaseUser?,
    isOwnerGoogleUser: Boolean = false,
    pendingRole: UserPortalRole = UserPortalRole.NONE,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit,
    onSelectRole: (UserPortalRole) -> Unit,
    onOpenQuickComplaint: () -> Unit = {},
    onOpenWebPortal: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BangladeshFlagHeader(
            title = "লগইন ও সেবা পোর্টাল",
            subtitle = if (currentUser != null) {
                currentUser.email ?: "সংযুক্ত"
            } else {
                when (pendingRole) {
                    UserPortalRole.CUSTOMER -> "গ্রাহক পোর্টালে প্রবেশ"
                    UserPortalRole.OPERATOR -> "অপারেটর পোর্টালে প্রবেশ"
                    UserPortalRole.ADMIN -> "অ্যাডমিন কন্ট্রোল প্যানেল"
                    UserPortalRole.NONE -> "অপারেটর • গ্রাহক"
                }
            },
            trailing = if (currentUser != null) {
                {
                    IconButton(
                        onClick = {
                            signOutGoogle(credentialManager, scope) {
                                onSignedOut()
                            }
                        },
                        modifier = Modifier.testTag("google_sign_out_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "সাইন আউট",
                            tint = Color.White,
                        )
                    }
                }
            } else {
                null
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (currentUser == null) {
                item {
                    RoleOptionCard(
                        title = "সরাসরি অভিযোগ করুন (জিমেইল ছাড়াই)",
                        subtitle = "গ্রাহক হলে Google সাইন-ইন ছাড়াই সাথে সাথে অভিযোগ পাঠান",
                        icon = Icons.Filled.ReportProblem,
                        accent = BdRedPrimary,
                        iconBg = BdRedContainer,
                        testTag = "portal_quick_complaint_card",
                        onClick = onOpenQuickComplaint,
                    )
                }
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BdGreenPrimary.copy(alpha = 0.4f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                color = BdGreenContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = BdGreenPrimary,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when (pendingRole) {
                                    UserPortalRole.CUSTOMER -> "গ্রাহক হিস্ট্রি লগইন (Google)"
                                    UserPortalRole.OPERATOR -> "অপারেটর লগইন (Google সাইন-ইন)"
                                    UserPortalRole.ADMIN -> "অ্যাডমিন Google সাইন ইন"
                                    UserPortalRole.NONE -> "অ্যাডমিন ও অপারেটর সাইন-ইন"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (pendingRole) {
                                    UserPortalRole.ADMIN ->
                                        "অ্যাডমিন প্যানেলে প্রবেশের জন্য মালিকের ভেরিফায়েড Gmail দিয়ে সাইন ইন করুন।"
                                    UserPortalRole.OPERATOR ->
                                        "অফিস অপারেটরদের ক্ষেত্রে আপনার জিমেইল Google Cloud Console > Audience > Test users-এ যুক্ত থাকতে হবে; তারপর অপারেটর আইডি ও পাসওয়ার্ড দিয়ে ঢুকবেন।"
                                    else ->
                                        "সাধারণ গ্রাহকের অভিযোগ ও নতুন সংযোগের জন্য জিমেইল লাগবে না। শুধু অ্যাডমিন ও অপারেটর প্যানেলের জন্য অনুমোদিত Gmail দিয়ে সাইন-ইন করুন।"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    authError = null
                                    onAuthSuccess()
                                },
                                onAuthError = { msg -> authError = msg },
                            )
                            if (!authError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = BdRedContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = authError ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BdRedPrimary,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (isOwnerGoogleUser) {
                    item {
                        RoleOptionCard(
                            title = "মালিকানা কন্ট্রোল প্যানেল",
                            subtitle = "অপারেটর পরিচালনা, সকল হিসাব, অভিযোগ ও নতুন সংযোগ নিয়ন্ত্রণ",
                            icon = Icons.Filled.AdminPanelSettings,
                            accent = BdGreenPrimary,
                            iconBg = BdGreenContainer,
                            testTag = "portal_admin_card",
                            onClick = { onSelectRole(UserPortalRole.ADMIN) },
                        )
                    }
                }
                item {
                    RoleOptionCard(
                        title = "অপারেটর লগইন (কর্মচারী)",
                        subtitle = "আপনার অপারেটর আইডি ও পাসওয়ার্ড দিয়ে প্রবেশ করুন",
                        icon = Icons.Filled.Badge,
                        accent = BdRedPrimary,
                        iconBg = BdRedContainer,
                        testTag = "portal_operator_card",
                        onClick = { onSelectRole(UserPortalRole.OPERATOR) },
                    )
                }
                item {
                    RoleOptionCard(
                        title = "গ্রাহক অভিযোগ পোর্টাল",
                        subtitle = "আপনার গ্রাহক আইডি ও পাসওয়ার্ড দিয়ে অভিযোগ জমা দিন ও সমাধান দেখুন",
                        icon = Icons.Filled.ReportProblem,
                        accent = BdRedPrimary,
                        iconBg = BdRedContainer,
                        testTag = "portal_customer_card",
                        onClick = { onSelectRole(UserPortalRole.CUSTOMER) },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                RoleOptionCard(
                    title = "ওয়েব বিলিং পোর্টাল (asthatec.net)",
                    subtitle = "কোনো অতিরিক্ত লগইন ছাড়াই সরাসরি asthatec.net/bo/web এ কাজ করুন",
                    icon = Icons.Filled.Language,
                    accent = BdGreenPrimary,
                    iconBg = BdGreenContainer,
                    testTag = "portal_web_card",
                    onClick = onOpenWebPortal,
                )
            }

            item {
                RoleOptionCard(
                    title = "স্মার্ট বাংলা সহায়িকা (AI)",
                    subtitle = "রাউটার সমস্যা, প্যাকেজ পরামর্শ ও গ্রাহক বিল রিমাইন্ডার তৈরি করুন",
                    icon = Icons.Filled.AutoAwesome,
                    accent = BdRedPrimary,
                    iconBg = BdRedContainer,
                    testTag = "portal_ai_card",
                    onClick = onOpenAiAssistant,
                )
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = iconBg,
                shape = CircleShape,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
