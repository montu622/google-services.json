package com.example

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.signOutGoogle
import com.example.data.InternetPackage
import com.example.data.MashfiRepository
import com.example.data.UserPortalRole
import com.example.ui.components.NotificationHelper
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MashfiAiAssistantScreen
import com.example.ui.screens.NewConnectionScreen
import com.example.ui.screens.OperatorPanelScreen
import com.example.ui.screens.PortalHubScreen
import com.example.ui.screens.QuickComplaintScreen
import com.example.ui.screens.WebPortalScreen
import com.example.ui.theme.BdGreenContainer
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedPrimary
import com.example.ui.theme.MashfiOnlineTheme
import com.example.ui.viewmodel.MashfiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    WEB("ওয়েব", Icons.Filled.Language, Icons.Outlined.Language, "nav_web"),
    APPLY("সংযোগ", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_apply"),
    PORTAL("পোর্টাল", Icons.Filled.Badge, Icons.Outlined.Badge, "nav_portal"),
    ADMIN("অ্যাডমিন", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent/ViewModels/Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MashfiOnlineTheme {
                MashfiOnlineApp()
            }
        }
    }
}

@Composable
fun MashfiOnlineApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    val tabBackStack = remember { mutableStateListOf<AppTab>() }
    var lastBackPressAt by remember { mutableLongStateOf(0L) }
    var preselectedPackage by remember { mutableStateOf<InternetPackage?>(null) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var showQuickComplaint by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MashfiViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MashfiViewModel(MashfiRepository(db))
            }
        },
    )

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            viewModel.syncGoogleUser(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val navigateToTab: (AppTab) -> Unit = { target ->
        showAiAssistant = false
        showQuickComplaint = false
        if (target != selectedTab) {
            if (tabBackStack.size >= 10) {
                tabBackStack.removeAt(0)
            }
            if (tabBackStack.lastOrNull() != selectedTab) {
                tabBackStack.add(selectedTab)
            }
            selectedTab = target
        }
    }

    val navigateBackStep: () -> Unit = {
        when {
            showAiAssistant -> showAiAssistant = false
            showQuickComplaint -> showQuickComplaint = false
            selectedTab == AppTab.PORTAL && uiState.activeRole != UserPortalRole.NONE && currentUser != null -> {
                viewModel.logoutPortalRole()
            }
            tabBackStack.isNotEmpty() -> {
                if (selectedTab == AppTab.PORTAL || selectedTab == AppTab.ADMIN) {
                    viewModel.logoutPortalRole()
                }
                selectedTab = tabBackStack.removeAt(tabBackStack.lastIndex)
            }
            selectedTab != AppTab.HOME -> {
                if (selectedTab == AppTab.PORTAL || selectedTab == AppTab.ADMIN) {
                    viewModel.logoutPortalRole()
                }
                selectedTab = AppTab.HOME
            }
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackPressAt < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressAt = now
                    Toast.makeText(
                        context,
                        "অ্যাপ থেকে বের হতে আবার ব্যাক বাটন চাপুন",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    BackHandler(enabled = true) {
        navigateBackStep()
    }
    val visibleTabs = remember { AppTab.entries.filter { it != AppTab.ADMIN } }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.statusMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(uiState.newComplaintAlert) {
        val ticket = uiState.newComplaintAlert ?: return@LaunchedEffect
        if (uiState.isAdminAuthenticated || uiState.currentOperator != null) {
            NotificationHelper.showComplaintNotification(
                context = context,
                title = "নতুন অভিযোগ: ${ticket.category}",
                body = "${ticket.customerName} (${ticket.customerId}) • ${ticket.area} — ${ticket.description}",
                notificationId = ticket.id.hashCode(),
            )
            snackbarHostState.showSnackbar("নতুন পেন্ডিং অভিযোগ এসেছে: ${ticket.customerName} (${ticket.customerId})")
        }
        viewModel.clearNewComplaintAlert()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (!showAiAssistant && !showQuickComplaint && selectedTab == AppTab.HOME) {
                    FloatingActionButton(
                        onClick = { showAiAssistant = true },
                        containerColor = BdRedPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_ai_assistant"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "স্মার্ট সহায়িকা খুলুন",
                        )
                    }
                }
            },
            bottomBar = {
                if (!isExpanded && !showAiAssistant && !showQuickComplaint) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        visibleTabs.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn,
                                    )
                                },
                                label = { Text(tab.labelBn, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BdGreenPrimary,
                                    selectedTextColor = BdGreenPrimary,
                                    indicatorColor = BdGreenContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded && !showAiAssistant && !showQuickComplaint) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        visibleTabs.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn,
                                    )
                                },
                                label = { Text(tab.labelBn) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BdGreenPrimary,
                                    selectedTextColor = BdGreenPrimary,
                                    indicatorColor = BdGreenContainer,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (showAiAssistant) {
                        MashfiAiAssistantScreen(
                            onBack = { showAiAssistant = false },
                        )
                    } else if (showQuickComplaint) {
                        QuickComplaintScreen(
                            isBusy = uiState.isBusy,
                            errorMessage = uiState.errorMessage,
                            lastSubmittedComplaint = uiState.lastSubmittedPublicComplaint,
                            onBack = { showQuickComplaint = false },
                            onSubmitPublicComplaint = { cid, name, phone, wa, area, cat, desc, done ->
                                viewModel.submitPublicComplaint(
                                    customerId = cid,
                                    customerName = name,
                                    phone = phone,
                                    whatsappNumber = wa,
                                    area = area,
                                    category = cat,
                                    description = desc,
                                ) { done() }
                            },
                            onDismissConfirmation = { viewModel.clearLastPublicComplaint() },
                            onOpenCustomerHistoryPortal = {
                                showQuickComplaint = false
                                viewModel.selectRolePortal(UserPortalRole.CUSTOMER)
                                navigateToTab(AppTab.PORTAL)
                            },
                        )
                    } else {
                        when (selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                onOpenWebPortal = { navigateToTab(AppTab.WEB) },
                                onApplyPackage = { pkg ->
                                    preselectedPackage = pkg
                                    navigateToTab(AppTab.APPLY)
                                },
                                onOpenRolePortal = { role ->
                                    when {
                                        role == UserPortalRole.ADMIN -> {
                                            viewModel.selectRolePortal(UserPortalRole.ADMIN)
                                            navigateToTab(AppTab.ADMIN)
                                        }
                                        role == UserPortalRole.CUSTOMER && currentUser == null -> {
                                            showQuickComplaint = true
                                        }
                                        else -> {
                                            viewModel.selectRolePortal(role)
                                            navigateToTab(AppTab.PORTAL)
                                        }
                                    }
                                },
                            )

                            AppTab.WEB -> WebPortalScreen(
                                homeUrl = uiState.portalUrl,
                            )

                            AppTab.APPLY -> NewConnectionScreen(
                                preselectedPackage = preselectedPackage,
                                isBusy = uiState.isBusy,
                                errorMessage = uiState.errorMessage,
                                onSubmit = { name, phone, area, address, nid, pkg, note, onDone ->
                                    viewModel.submitPublicConnectionRequest(
                                        fullName = name,
                                        phone = phone,
                                        area = area,
                                        address = address,
                                        nidNumber = nid,
                                        selectedPackage = pkg,
                                        note = note,
                                        onSuccess = onDone,
                                    )
                                },
                            )

                            AppTab.PORTAL -> {
                                val user = currentUser
                                if (user == null || uiState.activeRole == UserPortalRole.NONE) {
                                    PortalHubScreen(
                                        currentUser = user,
                                        isOwnerGoogleUser = uiState.isOwnerGoogleUser,
                                        pendingRole = uiState.activeRole,
                                        onAuthSuccess = {
                                            currentUser = Firebase.auth.currentUser
                                            viewModel.syncGoogleUser(currentUser)
                                        },
                                        onSignedOut = {
                                            currentUser = null
                                            viewModel.logoutPortalRole()
                                        },
                                        onSelectRole = { role -> viewModel.selectRolePortal(role) },
                                        onOpenQuickComplaint = { showQuickComplaint = true },
                                        onOpenWebPortal = { navigateToTab(AppTab.WEB) },
                                        onOpenAiAssistant = { showAiAssistant = true },
                                    )
                                } else {
                                    when (uiState.activeRole) {
                                        UserPortalRole.ADMIN -> AdminPanelScreen(
                                            uiState = uiState,
                                            onBack = { viewModel.logoutPortalRole() },
                                            onLoginAdmin = { u, p -> viewModel.loginAdmin(u, p) },
                                            onCreateOperator = { c, em, n, ph, wa, a, r, pw, done ->
                                                viewModel.createOperator(c, em, n, ph, wa, a, r, pw, done)
                                            },
                                            onUpdateOperatorEmail = { c, em, done ->
                                                viewModel.updateOperatorEmail(c, em, done)
                                            },
                                            onUpdateOperatorWhatsApp = { c, wa, done ->
                                                viewModel.updateOperatorWhatsApp(c, wa, done)
                                            },
                                            onToggleOperator = { viewModel.toggleOperatorActive(it) },
                                            onResetOperatorPassword = { c, pw, done ->
                                                viewModel.resetOperatorPassword(c, pw, done)
                                            },
                                            onUnbindDevice = { viewModel.unbindOperatorDevice(it) },
                                            onDeleteOperator = { viewModel.deleteOperator(it) },
                                            onCreateCustomer = { c, n, ph, wa, a, pw, done ->
                                                viewModel.createCustomer(c, n, ph, wa, a, pw, done)
                                            },
                                            onUpdateCustomerWhatsApp = { c, wa, done ->
                                                viewModel.updateCustomerWhatsApp(c, wa, done)
                                            },
                                            onToggleCustomer = { viewModel.toggleCustomerActive(it) },
                                            onResetCustomerPassword = { c, pw, done ->
                                                viewModel.resetCustomerPassword(c, pw, done)
                                            },
                                            onUnbindCustomerDevice = { viewModel.unbindCustomerDevice(it) },
                                            onDeleteCustomer = { viewModel.deleteCustomer(it) },
                                            onAddTransaction = { t, cat, cid, cname, amt, m, n, done ->
                                                viewModel.addTransaction(t, cat, cid, cname, amt, m, n, done)
                                            },
                                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                            onUpdateComplaint = { id, st, op, n, done ->
                                                viewModel.updateComplaintStatus(id, st, op, n, done)
                                            },
                                            onUpdateRequest = { id, st, op, n, done ->
                                                viewModel.updateConnectionRequestStatus(id, st, op, n, done)
                                            },
                                            onSaveCredentials = { u, pw, url ->
                                                viewModel.updateAdminCredentials(u, pw, url)
                                            },
                                            onResetCredentials = { u, pw, done ->
                                                viewModel.resetAdminPasswordAsOwner(u, pw, done)
                                            },
                                        )

                                        UserPortalRole.OPERATOR -> OperatorPanelScreen(
                                            uiState = uiState,
                                            currentUid = user.uid,
                                            currentUserEmail = user.email.orEmpty(),
                                            isEmailVerified = user.isEmailVerified,
                                            onBack = { viewModel.logoutPortalRole() },
                                            onAutoLoginByEmail = { uid ->
                                                viewModel.autoLoginOperatorByEmail(uid)
                                            },
                                            onSwitchAccount = {
                                                signOutGoogle(credentialManager, scope) {
                                                    currentUser = null
                                                    viewModel.logoutPortalRole()
                                                }
                                            },
                                            onLoginOperator = { code, pw, uid ->
                                                viewModel.loginOperator(code, pw, uid)
                                            },
                                            onAddTransaction = { t, cat, cid, cname, amt, m, n, done ->
                                                viewModel.addTransaction(t, cat, cid, cname, amt, m, n, done)
                                            },
                                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                            onUpdateComplaint = { id, st, op, n, done ->
                                                viewModel.updateComplaintStatus(id, st, op, n, done)
                                            },
                                            onUpdateRequest = { id, st, op, n, done ->
                                                viewModel.updateConnectionRequestStatus(id, st, op, n, done)
                                            },
                                        )

                                        UserPortalRole.CUSTOMER -> CustomerPortalScreen(
                                            uiState = uiState,
                                            currentUid = user.uid,
                                            onBack = { viewModel.logoutPortalRole() },
                                            onLoginCustomer = { cid, pw, uid, onSuccess ->
                                                viewModel.loginCustomer(cid, pw, uid, onSuccess)
                                            },
                                            onSubmitComplaint = { cid, name, phone, wa, area, cat, desc, done ->
                                                viewModel.submitComplaint(cid, name, phone, wa, area, cat, desc) {
                                                    done()
                                                }
                                            },
                                            onDismissLastComplaint = { viewModel.clearLastSubmittedComplaint() },
                                        )

                                        UserPortalRole.NONE -> Unit
                                    }
                                }
                            }

                            AppTab.ADMIN -> {
                                val user = currentUser
                                if (user == null || !uiState.isOwnerGoogleUser) {
                                    PortalHubScreen(
                                        currentUser = user,
                                        isOwnerGoogleUser = uiState.isOwnerGoogleUser,
                                        pendingRole = UserPortalRole.ADMIN,
                                        onAuthSuccess = {
                                            currentUser = Firebase.auth.currentUser
                                            viewModel.syncGoogleUser(currentUser)
                                        },
                                        onSignedOut = {
                                            currentUser = null
                                            viewModel.logoutPortalRole()
                                        },
                                        onSelectRole = { role ->
                                            viewModel.selectRolePortal(role)
                                            if (role != UserPortalRole.ADMIN) navigateToTab(AppTab.PORTAL)
                                        },
                                        onOpenQuickComplaint = { showQuickComplaint = true },
                                        onOpenWebPortal = { navigateToTab(AppTab.WEB) },
                                        onOpenAiAssistant = { showAiAssistant = true },
                                    )
                                } else {
                                    AdminPanelScreen(
                                        uiState = uiState,
                                        onBack = {
                                            navigateBackStep()
                                        },
                                        onLoginAdmin = { u, p -> viewModel.loginAdmin(u, p) },
                                        onCreateOperator = { c, em, n, ph, wa, a, r, pw, done ->
                                            viewModel.createOperator(c, em, n, ph, wa, a, r, pw, done)
                                        },
                                        onUpdateOperatorEmail = { c, em, done ->
                                            viewModel.updateOperatorEmail(c, em, done)
                                        },
                                        onUpdateOperatorWhatsApp = { c, wa, done ->
                                            viewModel.updateOperatorWhatsApp(c, wa, done)
                                        },
                                        onToggleOperator = { viewModel.toggleOperatorActive(it) },
                                        onResetOperatorPassword = { c, pw, done ->
                                            viewModel.resetOperatorPassword(c, pw, done)
                                        },
                                        onUnbindDevice = { viewModel.unbindOperatorDevice(it) },
                                        onDeleteOperator = { viewModel.deleteOperator(it) },
                                        onCreateCustomer = { c, n, ph, wa, a, pw, done ->
                                            viewModel.createCustomer(c, n, ph, wa, a, pw, done)
                                        },
                                        onUpdateCustomerWhatsApp = { c, wa, done ->
                                            viewModel.updateCustomerWhatsApp(c, wa, done)
                                        },
                                        onToggleCustomer = { viewModel.toggleCustomerActive(it) },
                                        onResetCustomerPassword = { c, pw, done ->
                                            viewModel.resetCustomerPassword(c, pw, done)
                                        },
                                        onUnbindCustomerDevice = { viewModel.unbindCustomerDevice(it) },
                                        onDeleteCustomer = { viewModel.deleteCustomer(it) },
                                        onAddTransaction = { t, cat, cid, cname, amt, m, n, done ->
                                            viewModel.addTransaction(t, cat, cid, cname, amt, m, n, done)
                                        },
                                        onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        onUpdateComplaint = { id, st, op, n, done ->
                                            viewModel.updateComplaintStatus(id, st, op, n, done)
                                        },
                                        onUpdateRequest = { id, st, op, n, done ->
                                            viewModel.updateConnectionRequestStatus(id, st, op, n, done)
                                        },
                                        onSaveCredentials = { u, pw, url ->
                                            viewModel.updateAdminCredentials(u, pw, url)
                                        },
                                        onResetCredentials = { u, pw, done ->
                                            viewModel.resetAdminPasswordAsOwner(u, pw, done)
                                        },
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
