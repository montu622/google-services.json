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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.InternetPackage
import com.example.data.MashfiCatalog
import com.example.data.UserPortalRole
import com.example.ui.components.HotlineCard
import com.example.ui.components.PackageCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BdGreenDark
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedPrimary

@Composable
fun HomeScreen(
    onOpenWebPortal: () -> Unit,
    onApplyPackage: (InternetPackage) -> Unit,
    onOpenRolePortal: (UserPortalRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_isp)
    } else {
        null
    }
    val ownerPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_owner_montu)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Banner Card with owner photo logo above title & red WiFi badge on the right
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 212.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_isp,
                            contentDescription = "মাশফি অনলাইন হাই-স্পিড ফাইবার নেটওয়ার্ক ব্যানার",
                            placeholder = previewPainter,
                            error = previewPainter,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            BdGreenDark.copy(alpha = 0.92f),
                                            BdGreenPrimary.copy(alpha = 0.68f),
                                            BdGreenDark.copy(alpha = 0.40f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BdGreenDark,
                                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.92f)),
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .testTag("home_hero_owner_photo"),
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_owner_montu,
                                            contentDescription = "মাশফি অনলাইন প্রতিষ্ঠাতা মন্টু",
                                            placeholder = ownerPreviewPainter,
                                            error = ownerPreviewPainter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                        )
                                    }
                                    Surface(
                                        color = BdRedPrimary,
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Wifi,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "২৪/৭ ফাইবার ব্রডব্যান্ড",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = BdRedPrimary,
                                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.92f)),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("home_hero_wifi_logo"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Wifi,
                                            contentDescription = "মাশফি অনলাইন ওয়াইফাই লোগো",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = "মাশফি অনলাইন",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White,
                                )
                                Text(
                                    text = "দ্রুত গতি • নিরবচ্ছিন্ন ইন্টারনেট • বিশ্বস্ত সেবা",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                        }
                    }
                }
            }

            // Quick Action Tiles (Web Portal, Admin, Operator, Customer Complaint)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickPortalTile(
                            title = "ওয়েব পোর্টাল",
                            subtitle = "asthatec.net/bo/web",
                            icon = Icons.Filled.Language,
                            containerColor = BdGreenPrimary,
                            contentColor = Color.White,
                            testTag = "home_tile_web",
                            onClick = onOpenWebPortal,
                            modifier = Modifier.weight(1f),
                        )
                        QuickPortalTile(
                            title = "অভিযোগ করুন",
                            subtitle = "গ্রাহক আইডি দিয়ে লগইন",
                            icon = Icons.Filled.ReportProblem,
                            containerColor = BdRedPrimary,
                            contentColor = Color.White,
                            testTag = "home_tile_complaint",
                            onClick = { onOpenRolePortal(UserPortalRole.CUSTOMER) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickPortalTile(
                            title = "অপারেটর লগইন (কর্মচারী)",
                            subtitle = "কর্মচারী হিসাব, অভিযোগ ও সংযোগের কাজ",
                            icon = Icons.Filled.Badge,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = BdGreenPrimary,
                            outlined = true,
                            testTag = "home_tile_operator",
                            onClick = { onOpenRolePortal(UserPortalRole.OPERATOR) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Internet IP Packages
            item {
                SectionHeader(
                    title = "ইন্টারনেট আইপি প্যাকেজ",
                    icon = Icons.Filled.Router,
                    badgeText = "৩টি প্যাকেজ",
                )
            }

            itemsIndexed(MashfiCatalog.packages, key = { _, pkg -> pkg.id }) { index, pkg ->
                PackageCard(
                    pkg = pkg,
                    isFeatured = index == 1, // 25 Mbps featured!
                    onApplyClick = { onApplyPackage(pkg) },
                )
            }

            // Hotline Numbers (মন্টু & আসাদ)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "অভিযোগ ও জরুরি হটলাইন",
                    icon = Icons.Filled.PhoneInTalk,
                    badgeText = "ক্লিক করে কল করুন",
                )
            }

            itemsIndexed(MashfiCatalog.hotlines, key = { _, c -> c.dialNumber }) { _, contact ->
                HotlineCard(contact = contact)
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickPortalTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (outlined) BorderStroke(1.2.dp, contentColor.copy(alpha = 0.35f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (outlined) 1.dp else 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                color = if (outlined) contentColor.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (outlined) MaterialTheme.colorScheme.onSurface else contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (outlined) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    contentColor.copy(alpha = 0.85f)
                },
                maxLines = 1,
            )
        }
    }
}
