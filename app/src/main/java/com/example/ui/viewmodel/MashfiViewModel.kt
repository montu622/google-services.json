package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminConfig
import com.example.data.ComplaintStatus
import com.example.data.ComplaintTicket
import com.example.data.ConnectionRequest
import com.example.data.ConnectionStatus
import com.example.data.CustomerAccount
import com.example.data.DEFAULT_PORTAL_URL
import com.example.data.InternetPackage
import com.example.data.LedgerTransaction
import com.example.data.MashfiRepository
import com.example.data.OWNER_EMAIL
import com.example.data.OperatorAccount
import com.example.data.TxType
import com.example.data.UserPortalRole
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PortalUiState(
    val activeRole: UserPortalRole = UserPortalRole.NONE,
    val isAdminAuthenticated: Boolean = false,
    val isOwnerGoogleUser: Boolean = false,
    val adminConfig: AdminConfig? = null,
    val portalUrl: String = DEFAULT_PORTAL_URL,
    val currentOperator: OperatorAccount? = null,
    val operatorEmailChecked: Boolean = false,
    val operatorEmailNotLinked: Boolean = false,
    val currentCustomer: CustomerAccount? = null,
    val activeCustomerId: String = "",
    val activeCustomerName: String = "",
    val activeCustomerPhone: String = "",
    val activeCustomerWhatsapp: String = "",
    val activeCustomerArea: String = "",
    val lastSubmittedComplaint: ComplaintTicket? = null,
    val lastSubmittedPublicComplaint: ComplaintTicket? = null,
    val newComplaintAlert: ComplaintTicket? = null,
    val operators: List<OperatorAccount> = emptyList(),
    val customers: List<CustomerAccount> = emptyList(),
    val transactions: List<LedgerTransaction> = emptyList(),
    val complaints: List<ComplaintTicket> = emptyList(),
    val connectionRequests: List<ConnectionRequest> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val dataErrorMessage: String? = null,
) {
    val totalIncome: Long get() = transactions.filter { it.txType == TxType.INCOME.code }.sumOf { it.amount }
    val totalExpense: Long get() = transactions.filter { it.txType == TxType.EXPENSE.code }.sumOf { it.amount }
    val totalDue: Long get() = transactions.filter { it.txType == TxType.DUE.code }.sumOf { it.amount }
    val netBalance: Long get() = totalIncome - totalExpense
    val activeOperatorCount: Int get() = operators.count { it.active }
    val activeCustomerCount: Int get() = customers.count { it.active }
    val pendingComplaintCount: Int get() = complaints.count { it.status == ComplaintStatus.PENDING.code }
    val pendingConnectionCount: Int get() = connectionRequests.count { it.status == ConnectionStatus.PENDING.code }
}

class MashfiViewModel(
    private val repository: MashfiRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PortalUiState())
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

    private var operatorsJob: Job? = null
    private var customersJob: Job? = null
    private var transactionsJob: Job? = null
    private var complaintsJob: Job? = null
    private var requestsJob: Job? = null

    private val knownPendingComplaintIds = mutableSetOf<String>()
    private var complaintsInitialLoaded = false

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun clearNewComplaintAlert() {
        _uiState.update { it.copy(newComplaintAlert = null) }
    }

    fun clearLastSubmittedComplaint() {
        _uiState.update { it.copy(lastSubmittedComplaint = null) }
    }

    fun clearLastPublicComplaint() {
        _uiState.update { it.copy(lastSubmittedPublicComplaint = null) }
    }

    fun syncGoogleUser(user: FirebaseUser?) {
        val isOwner = user != null &&
            user.isEmailVerified &&
            user.email.equals(OWNER_EMAIL, ignoreCase = true)
        if (user == null) {
            stopAllListeners()
            _uiState.update {
                it.copy(
                    isOwnerGoogleUser = false,
                    isAdminAuthenticated = false,
                    currentOperator = null,
                    currentCustomer = null,
                    operatorEmailChecked = false,
                    operatorEmailNotLinked = false,
                    activeRole = UserPortalRole.NONE,
                    activeCustomerId = "",
                    activeCustomerWhatsapp = "",
                    lastSubmittedComplaint = null,
                    newComplaintAlert = null,
                    operators = emptyList(),
                    customers = emptyList(),
                    transactions = emptyList(),
                    complaints = emptyList(),
                    connectionRequests = emptyList(),
                    dataErrorMessage = null,
                )
            }
        } else {
            _uiState.update { it.copy(isOwnerGoogleUser = isOwner) }
            if (isOwner) {
                viewModelScope.launch {
                    repository.ensureAdminRegistered()
                    repository.getAdminConfig().onSuccess { cfg ->
                        if (cfg != null) {
                            _uiState.update {
                                it.copy(
                                    adminConfig = cfg,
                                    portalUrl = cfg.portalUrl.ifBlank { DEFAULT_PORTAL_URL },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectRolePortal(role: UserPortalRole) {
        _uiState.update { it.copy(activeRole = role, errorMessage = null, statusMessage = null) }
    }

    fun logoutPortalRole() {
        stopAllListeners()
        _uiState.update {
            it.copy(
                activeRole = UserPortalRole.NONE,
                isAdminAuthenticated = false,
                currentOperator = null,
                currentCustomer = null,
                operatorEmailChecked = false,
                operatorEmailNotLinked = false,
                activeCustomerId = "",
                activeCustomerWhatsapp = "",
                lastSubmittedComplaint = null,
                newComplaintAlert = null,
                operators = emptyList(),
                customers = emptyList(),
                transactions = emptyList(),
                complaints = emptyList(),
                connectionRequests = emptyList(),
                dataErrorMessage = null,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    // --- Public Connection Request (works without login!) ---

    fun submitPublicConnectionRequest(
        fullName: String,
        phone: String,
        area: String,
        address: String,
        nidNumber: String,
        selectedPackage: InternetPackage,
        note: String,
        onSuccess: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.submitConnectionRequest(
                fullName = fullName,
                phone = phone,
                area = area,
                address = address,
                nidNumber = nidNumber,
                selectedPackage = selectedPackage,
                note = note,
            ).onSuccess { reqId ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "আপনার নতুন সংযোগ আবেদন সফলভাবে জমা হয়েছে!",
                    )
                }
                onSuccess(reqId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = friendlyFirestoreMessage(err, "আবেদন জমা দেওয়া যায়নি।"),
                    )
                }
            }
        }
    }

    fun submitPublicComplaint(
        customerId: String,
        customerName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        category: String,
        description: String,
        onDone: (ComplaintTicket) -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.submitPublicComplaint(
                customerId = customerId,
                customerName = customerName,
                phone = phone,
                whatsappNumber = whatsappNumber,
                area = area,
                category = category,
                description = description,
            ).onSuccess { ticket ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lastSubmittedPublicComplaint = ticket,
                        statusMessage = "আপনার অভিযোগ সফলভাবে জমা হয়েছে!",
                    )
                }
                onDone(ticket)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = friendlyFirestoreMessage(err, "অভিযোগ জমা দেওয়া যায়নি।"),
                    )
                }
            }
        }
    }

    // --- Admin Authentication & Control ---

    fun loginAdmin(username: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val reg = repository.ensureAdminRegistered()
            if (reg.getOrNull() != true) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "শুধুমাত্র অনুমোদিত অ্যাডমিন Google অ্যাকাউন্ট ($OWNER_EMAIL) দিয়ে অ্যাডমিন প্যানেলে প্রবেশ করা যাবে।",
                    )
                }
                return@launch
            }
            repository.verifyOrInitAdminLogin(username, password)
                .onSuccess { cfg ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAdminAuthenticated = true,
                            activeRole = UserPortalRole.ADMIN,
                            adminConfig = cfg,
                            portalUrl = cfg.portalUrl.ifBlank { DEFAULT_PORTAL_URL },
                            statusMessage = "অ্যাডমিন প্যানেলে স্বাগতম!",
                        )
                    }
                    startAdminListeners()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "অ্যাডমিন লগইন ব্যর্থ হয়েছে।"),
                        )
                    }
                }
        }
    }

    fun updateAdminCredentials(newUsername: String, newPassword: String, portalUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.updateAdminCredentials(newUsername, newPassword, portalUrl)
                .onSuccess { cfg ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            adminConfig = cfg,
                            portalUrl = cfg.portalUrl.ifBlank { DEFAULT_PORTAL_URL },
                            statusMessage = "অ্যাডমিন ইউজারনেম, পাসওয়ার্ড ও সেটিংস আপডেট হয়েছে!",
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "সেটিংস আপডেট করা যায়নি।"),
                        )
                    }
                }
        }
    }

    fun resetAdminPasswordAsOwner(
        newUsername: String,
        newPassword: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val reg = repository.ensureAdminRegistered()
            if (reg.getOrNull() != true) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "শুধুমাত্র অনুমোদিত অ্যাডমিন Google অ্যাকাউন্ট ($OWNER_EMAIL) পাসওয়ার্ড রিসেট করতে পারবেন।",
                    )
                }
                return@launch
            }
            repository.resetAdminCredentialsByOwner(newUsername, newPassword)
                .onSuccess { cfg ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAdminAuthenticated = true,
                            activeRole = UserPortalRole.ADMIN,
                            adminConfig = cfg,
                            portalUrl = cfg.portalUrl.ifBlank { DEFAULT_PORTAL_URL },
                            statusMessage = "নতুন অ্যাডমিন ইউজারনেম ও পাসওয়ার্ড সেট হয়েছে!",
                        )
                    }
                    startAdminListeners()
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "পাসওয়ার্ড রিসেট করা যায়নি।"),
                        )
                    }
                }
        }
    }

    fun createOperator(
        code: String,
        email: String,
        fullName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        roleTitle: String,
        password: String,
        onCreated: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.createOperator(code, email, fullName, phone, whatsappNumber, area, roleTitle, password)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, statusMessage = "নতুন অপারেটর আইডি, জিমেইল ও হোয়াটসঅ্যাপ যুক্ত হয়েছে!")
                    }
                    onCreated()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "অপারেটর তৈরি করা যায়নি।"),
                        )
                    }
                }
        }
    }

    fun updateOperatorWhatsApp(operatorCode: String, newWhatsApp: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOperatorWhatsApp(operatorCode, newWhatsApp)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "$operatorCode এর হোয়াটসঅ্যাপ নম্বর আপডেট হয়েছে।")
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "হোয়াটসঅ্যাপ নম্বর আপডেট হয়নি।"))
                    }
                }
        }
    }

    fun updateOperatorEmail(operatorCode: String, newEmail: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOperatorEmail(operatorCode, newEmail)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "$operatorCode এর জিমেইল আপডেট করা হয়েছে।")
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "জিমেইল আপডেট করা যায়নি।"))
                    }
                }
        }
    }

    // --- Admin Customer Accounts Management ---

    fun createCustomer(
        code: String,
        fullName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        password: String,
        onCreated: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.createCustomer(code, fullName, phone, whatsappNumber, area, password)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, statusMessage = "নতুন গ্রাহক আইডি ও পাসওয়ার্ড তৈরি হয়েছে!")
                    }
                    onCreated()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "গ্রাহক আইডি তৈরি করা যায়নি।"),
                        )
                    }
                }
        }
    }

    fun toggleCustomerActive(customer: CustomerAccount) {
        viewModelScope.launch {
            repository.toggleCustomerActive(customer, !customer.active)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = if (!customer.active) {
                                "${customer.customerCode} চালু করা হয়েছে।"
                            } else {
                                "${customer.customerCode} বন্ধ করা হয়েছে।"
                            },
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "স্ট্যাটাস পরিবর্তন হয়নি।"))
                    }
                }
        }
    }

    fun resetCustomerPassword(customerCode: String, newPassword: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.resetCustomerPassword(customerCode, newPassword)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "$customerCode এর পাসওয়ার্ড পরিবর্তন করা হয়েছে।")
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "পাসওয়ার্ড পরিবর্তন হয়নি।"))
                    }
                }
        }
    }

    fun updateCustomerWhatsApp(customerCode: String, newWhatsApp: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCustomerWhatsApp(customerCode, newWhatsApp)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "$customerCode এর হোয়াটসঅ্যাপ নম্বর আপডেট হয়েছে।")
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "হোয়াটসঅ্যাপ আপডেট হয়নি।"))
                    }
                }
        }
    }

    fun unbindCustomerDevice(customer: CustomerAccount) {
        viewModelScope.launch {
            repository.unbindCustomerDevice(customer)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${customer.customerCode} এর ডিভাইস আনবাইন্ড করা হয়েছে।")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "ডিভাইস আনবাইন্ড ব্যর্থ।"))
                    }
                }
        }
    }

    fun deleteCustomer(customer: CustomerAccount) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${customer.customerCode} মুছে ফেলা হয়েছে।")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "গ্রাহক মুছে ফেলা যায়নি।"))
                    }
                }
        }
    }

    fun toggleOperatorActive(operator: OperatorAccount) {
        viewModelScope.launch {
            repository.toggleOperatorActive(operator, !operator.active)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = if (!operator.active) {
                                "${operator.operatorCode} চালু করা হয়েছে।"
                            } else {
                                "${operator.operatorCode} বন্ধ (Inactive) করা হয়েছে।"
                            },
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "স্ট্যাটাস পরিবর্তন হয়নি।"))
                    }
                }
        }
    }

    fun resetOperatorPassword(operatorCode: String, newPassword: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.resetOperatorPassword(operatorCode, newPassword)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "$operatorCode এর পাসওয়ার্ড পরিবর্তন করা হয়েছে।")
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "পাসওয়ার্ড পরিবর্তন হয়নি।"))
                    }
                }
        }
    }

    fun unbindOperatorDevice(operator: OperatorAccount) {
        viewModelScope.launch {
            repository.unbindOperatorDevice(operator)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${operator.operatorCode} এর ডিভাইস আনবাইন্ড করা হয়েছে।")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "ডিভাইস আনবাইন্ড ব্যর্থ।"))
                    }
                }
        }
    }

    fun deleteOperator(operator: OperatorAccount) {
        viewModelScope.launch {
            repository.deleteOperator(operator)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${operator.operatorCode} মুছে ফেলা হয়েছে।")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "অপারেটর মুছে ফেলা যায়নি।"))
                    }
                }
        }
    }

    // --- Operator Portal ---

    fun autoLoginOperatorByEmail(currentUid: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    statusMessage = null,
                    operatorEmailNotLinked = false,
                )
            }
            repository.autoLoginOperatorByEmail()
                .onSuccess { op ->
                    if (op != null) {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                currentOperator = op,
                                operatorEmailChecked = true,
                                operatorEmailNotLinked = false,
                                activeRole = UserPortalRole.OPERATOR,
                                statusMessage = "স্বাগতম, ${op.fullName} (${op.operatorCode})!",
                            )
                        }
                        startOperatorListeners(currentUid)
                    } else {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                operatorEmailChecked = true,
                                operatorEmailNotLinked = true,
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            operatorEmailChecked = true,
                            operatorEmailNotLinked = false,
                            errorMessage = friendlyFirestoreMessage(err, "জিমেইল দিয়ে অপারেটর লগইন ব্যর্থ হয়েছে।"),
                        )
                    }
                }
        }
    }

    fun loginOperator(operatorCode: String, password: String, currentUid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.loginAsOperator(operatorCode, password)
                .onSuccess { op ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            currentOperator = op,
                            operatorEmailChecked = true,
                            operatorEmailNotLinked = false,
                            activeRole = UserPortalRole.OPERATOR,
                            statusMessage = "স্বাগতম, ${op.fullName} (${op.operatorCode})!",
                        )
                    }
                    startOperatorListeners(currentUid)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "অপারেটর লগইন ব্যর্থ হয়েছে।"),
                        )
                    }
                }
        }
    }

    // --- Ledger Transactions ---

    fun addTransaction(
        txType: TxType,
        category: String,
        customerId: String,
        customerName: String,
        amountText: String,
        monthLabel: String,
        note: String,
        onDone: () -> Unit = {},
    ) {
        val amount = amountText.trim().toLongOrNull() ?: 0L
        if (amount <= 0L) {
            _uiState.update { it.copy(errorMessage = "সঠিক টাকার পরিমাণ লিখুন।") }
            return
        }
        val state = _uiState.value
        val opCode = if (state.activeRole == UserPortalRole.ADMIN) {
            "ADMIN"
        } else {
            state.currentOperator?.operatorCode ?: "STAFF"
        }
        val opName = if (state.activeRole == UserPortalRole.ADMIN) {
            state.adminConfig?.adminUsername ?: "অ্যাডমিন"
        } else {
            state.currentOperator?.fullName ?: "অপারেটর"
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.addTransaction(
                operatorCode = opCode,
                operatorName = opName,
                txType = txType,
                category = category,
                customerId = customerId,
                customerName = customerName,
                amount = amount,
                monthLabel = monthLabel,
                note = note,
            ).onSuccess {
                _uiState.update { it.copy(isBusy = false, statusMessage = "হিসাব সফলভাবে সংরক্ষিত হয়েছে!") }
                onDone()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = friendlyFirestoreMessage(err, "হিসাব সংরক্ষণ করা যায়নি।"),
                    )
                }
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            repository.deleteTransaction(txId)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "এন্ট্রি মুছে ফেলা হয়েছে।") }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "এন্ট্রি মুছে ফেলা যায়নি।"))
                    }
                }
        }
    }

    // --- Customer Portal (Admin-Issued ID + Password Login) ---

    fun loginCustomer(
        customerCode: String,
        password: String,
        currentUid: String,
        onSuccess: (CustomerAccount) -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.loginAsCustomer(customerCode, password)
                .onSuccess { cust ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            activeRole = UserPortalRole.CUSTOMER,
                            currentCustomer = cust,
                            activeCustomerId = cust.customerCode,
                            activeCustomerName = cust.fullName,
                            activeCustomerPhone = cust.phone,
                            activeCustomerWhatsapp = cust.whatsappNumber,
                            activeCustomerArea = cust.area,
                            lastSubmittedComplaint = null,
                            statusMessage = "স্বাগতম, ${cust.fullName} (${cust.customerCode})!",
                        )
                    }
                    startCustomerListeners(currentUid)
                    onSuccess(cust)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "গ্রাহক লগইন ব্যর্থ হয়েছে।"),
                        )
                    }
                }
        }
    }

    fun submitComplaint(
        customerId: String,
        customerName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        category: String,
        description: String,
        onDone: (ComplaintTicket) -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            repository.submitComplaint(customerId, customerName, phone, whatsappNumber, area, category, description)
                .onSuccess { ticket ->
                    _uiState.update {
                        val updatedWa = whatsappNumber.trim()
                        it.copy(
                            isBusy = false,
                            currentCustomer = it.currentCustomer?.copy(whatsappNumber = updatedWa),
                            activeCustomerId = customerId.trim(),
                            activeCustomerName = customerName.trim(),
                            activeCustomerPhone = phone.trim(),
                            activeCustomerWhatsapp = updatedWa,
                            activeCustomerArea = area.trim(),
                            lastSubmittedComplaint = ticket,
                            statusMessage = "আপনার অভিযোগ সফলভাবে জমা হয়েছে! আপনার হোয়াটসঅ্যাপ নম্বর ($updatedWa) প্রোফাইলে সেভ হয়েছে।",
                        )
                    }
                    onDone(ticket)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = friendlyFirestoreMessage(err, "অভিযোগ জমা দেওয়া যায়নি।"),
                        )
                    }
                }
        }
    }

    fun updateComplaintStatus(
        complaintId: String,
        status: ComplaintStatus,
        assignedOperatorId: String,
        resolutionNote: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateComplaintStatus(complaintId, status, assignedOperatorId, resolutionNote)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "অভিযোগের স্ট্যাটাস আপডেট হয়েছে।") }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "স্ট্যাটাস আপডেট ব্যর্থ।"))
                    }
                }
        }
    }

    fun updateConnectionRequestStatus(
        requestId: String,
        status: ConnectionStatus,
        assignedOperatorId: String,
        adminNote: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateConnectionRequestStatus(requestId, status, assignedOperatorId, adminNote)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "সংযোগ আবেদনের স্ট্যাটাস আপডেট হয়েছে।") }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = friendlyFirestoreMessage(err, "স্ট্যাটাস আপডেট ব্যর্থ।"))
                    }
                }
        }
    }

    // --- Real-time Snapshot Listeners (Two-Tier Flow Error Handling) ---

    private fun handleIncomingStaffComplaints(list: List<ComplaintTicket>) {
        val currentPending = list.filter { it.status == ComplaintStatus.PENDING.code }
        val newlyArrived = if (!complaintsInitialLoaded) {
            complaintsInitialLoaded = true
            knownPendingComplaintIds.clear()
            knownPendingComplaintIds.addAll(currentPending.map { it.id })
            null
        } else {
            val fresh = currentPending.firstOrNull { it.id !in knownPendingComplaintIds }
            knownPendingComplaintIds.clear()
            knownPendingComplaintIds.addAll(currentPending.map { it.id })
            fresh
        }
        _uiState.update { state ->
            state.copy(
                complaints = list,
                newComplaintAlert = newlyArrived ?: state.newComplaintAlert,
            )
        }
    }

    private fun startAdminListeners() {
        stopAllListeners()
        operatorsJob = viewModelScope.launch {
            repository.observeOperators()
                .catch { error -> handleStreamError("অপারেটর তালিকা লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(operators = list, dataErrorMessage = null) } }
        }
        customersJob = viewModelScope.launch {
            repository.observeCustomers()
                .catch { error -> handleStreamError("গ্রাহক তালিকা লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(customers = list) } }
        }
        transactionsJob = viewModelScope.launch {
            repository.observeAllTransactions()
                .catch { error -> handleStreamError("হিসাব খাতা লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(transactions = list) } }
        }
        complaintsJob = viewModelScope.launch {
            repository.observeAllComplaints()
                .catch { error -> handleStreamError("অভিযোগ তালিকা লোড করা যায়নি", error) }
                .collect { list -> handleIncomingStaffComplaints(list) }
        }
        requestsJob = viewModelScope.launch {
            repository.observeConnectionRequests()
                .catch { error -> handleStreamError("নতুন সংযোগ আবেদন লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(connectionRequests = list) } }
        }
    }

    private fun startOperatorListeners(currentUid: String) {
        stopAllListeners()
        transactionsJob = viewModelScope.launch {
            repository.observeMyTransactions(currentUid)
                .catch { error -> handleStreamError("আপনার হিসাব লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(transactions = list, dataErrorMessage = null) } }
        }
        complaintsJob = viewModelScope.launch {
            repository.observeAllComplaints()
                .catch { error -> handleStreamError("অভিযোগ তালিকা লোড করা যায়নি", error) }
                .collect { list -> handleIncomingStaffComplaints(list) }
        }
        requestsJob = viewModelScope.launch {
            repository.observeConnectionRequests()
                .catch { error -> handleStreamError("সংযোগ আবেদন লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(connectionRequests = list) } }
        }
    }

    private fun startCustomerListeners(currentUid: String) {
        stopAllListeners()
        complaintsJob = viewModelScope.launch {
            repository.observeMyComplaints(currentUid)
                .catch { error -> handleStreamError("আপনার অভিযোগগুলো লোড করা যায়নি", error) }
                .collect { list -> _uiState.update { it.copy(complaints = list, dataErrorMessage = null) } }
        }
    }

    private fun handleStreamError(label: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "$label: ${root.message}", root)
        _uiState.update {
            it.copy(dataErrorMessage = friendlyFirestoreMessage(root, label))
        }
    }

    private fun stopAllListeners() {
        operatorsJob?.cancel()
        customersJob?.cancel()
        transactionsJob?.cancel()
        complaintsJob?.cancel()
        requestsJob?.cancel()
        operatorsJob = null
        customersJob = null
        transactionsJob = null
        complaintsJob = null
        requestsJob = null
        knownPendingComplaintIds.clear()
        complaintsInitialLoaded = false
    }

    override fun onCleared() {
        super.onCleared()
        stopAllListeners()
    }

    private companion object {
        const val TAG = "MashfiViewModel"
    }
}
