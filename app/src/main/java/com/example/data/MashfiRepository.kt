package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MashfiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("অনুগ্রহ করে প্রথমে Google দিয়ে লগইন করুন।")

    private fun generateDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun isOwnerEmailCurrent(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(OWNER_EMAIL, ignoreCase = true)
    }

    // --- Admin bootstrap & credentials ---

    suspend fun ensureAdminRegistered(): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.success(false)
        val path = "admins/$uid"
        return try {
            val docRef = db.collection("admins").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                Result.success(true)
            } else if (isOwnerEmailCurrent()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (auth.currentUser?.email ?: OWNER_EMAIL),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            } else {
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun getAdminConfig(): Result<AdminConfig?> {
        val path = "admin_config/primary"
        return try {
            requireUserId()
            val snap = db.collection("admin_config").document("primary").get().await()
            Result.success(
                if (snap.exists()) {
                    snap.toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun verifyOrInitAdminLogin(username: String, password: String): Result<AdminConfig> {
        val cleanUser = username.trim()
        val path = "admin_config/primary"
        return try {
            val uid = requireUserId()
            require(cleanUser.length in 3..40) { "ইউজারনেম ৩ থেকে ৪০ অক্ষরের হতে হবে।" }
            require(password.length >= 6) { "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" }

            val docRef = db.collection("admin_config").document("primary")
            val existing = docRef.get().await()
            if (!existing.exists()) {
                if (!cleanUser.equals(DEFAULT_ADMIN_USERNAME, ignoreCase = true) ||
                    password != DEFAULT_ADMIN_INITIAL_PASS
                ) {
                    return Result.failure(
                        IllegalArgumentException("প্রথমবার লগইনের জন্য ইউজারনেম '$DEFAULT_ADMIN_USERNAME' ও পাসওয়ার্ড '$DEFAULT_ADMIN_INITIAL_PASS' দিন।"),
                    )
                }
                val salt = SecurityHasher.generateSaltHex()
                val hash = SecurityHasher.sha256Hex(salt, password)
                val payload = mapOf(
                    "userId" to uid,
                    "adminUsername" to cleanUser,
                    "passwordSalt" to salt,
                    "passwordHash" to hash,
                    "portalUrl" to DEFAULT_PORTAL_URL,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                val created = docRef.get().await()
                    .toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AdminConfig(userId = uid, adminUsername = cleanUser, portalUrl = DEFAULT_PORTAL_URL)
                Result.success(created)
            } else {
                val cfg = existing.toObject(
                    AdminConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ) ?: return Result.failure(IllegalStateException("অ্যাডমিন কনফিগারেশন পড়া যায়নি।"))
                val userMatches = cfg.adminUsername.equals(cleanUser, ignoreCase = true)
                val passMatches = SecurityHasher.verify(cfg.passwordSalt, cfg.passwordHash, password)
                if (userMatches && passMatches) {
                    Result.success(cfg)
                } else {
                    Result.failure(IllegalArgumentException("ভুল ইউজারনেম অথবা পাসওয়ার্ড!"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdminCredentials(
        newUsername: String,
        newPassword: String,
        portalUrl: String,
    ): Result<AdminConfig> {
        val cleanUser = newUsername.trim()
        val cleanUrl = portalUrl.trim().ifBlank { DEFAULT_PORTAL_URL }
        val path = "admin_config/primary"
        return try {
            val uid = requireUserId()
            require(cleanUser.length in 3..40) { "ইউজারনেম ৩ থেকে ৪০ অক্ষরের হতে হবে।" }
            require(newPassword.length >= 6) { "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" }
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "সঠিক পোর্টাল URL দিন (https://...)"
            }
            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, newPassword)
            val docRef = db.collection("admin_config").document("primary")
            docRef.update(
                mapOf(
                    "userId" to uid,
                    "adminUsername" to cleanUser,
                    "passwordSalt" to salt,
                    "passwordHash" to hash,
                    "portalUrl" to cleanUrl,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            val updated = docRef.get().await()
                .toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AdminConfig(userId = uid, adminUsername = cleanUser, portalUrl = cleanUrl)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAdminCredentialsByOwner(
        newUsername: String,
        newPassword: String,
    ): Result<AdminConfig> {
        val cleanUser = newUsername.trim()
        val path = "admin_config/primary"
        return try {
            val uid = requireUserId()
            require(isOwnerEmailCurrent()) {
                "শুধুমাত্র মালিকের ভেরিফায়েড Google অ্যাকাউন্ট ($OWNER_EMAIL) পাসওয়ার্ড রিসেট করতে পারবেন।"
            }
            require(cleanUser.length in 3..40) { "ইউজারনেম ৩ থেকে ৪০ অক্ষরের হতে হবে।" }
            require(newPassword.length >= 6) { "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" }

            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, newPassword)
            val docRef = db.collection("admin_config").document("primary")
            val existing = docRef.get().await()
            val portalUrl = if (existing.exists()) {
                existing.getString("portalUrl").orEmpty().ifBlank { DEFAULT_PORTAL_URL }
            } else {
                DEFAULT_PORTAL_URL
            }
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "userId" to uid,
                        "adminUsername" to cleanUser,
                        "passwordSalt" to salt,
                        "passwordHash" to hash,
                        "portalUrl" to portalUrl,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "adminUsername" to cleanUser,
                        "passwordSalt" to salt,
                        "passwordHash" to hash,
                        "portalUrl" to portalUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            val saved = docRef.get().await()
                .toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AdminConfig(userId = uid, adminUsername = cleanUser, portalUrl = portalUrl)
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Operators Management (Admin) & Operator Login ---

    fun observeOperators(): Flow<List<OperatorAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("operators").snapshots()
                .map { snap ->
                    snap.toObjects(OperatorAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.operatorCode }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "operators")
                    }
                    throw error
                },
        )
    }

    suspend fun createOperator(
        rawCode: String,
        email: String,
        fullName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        roleTitle: String,
        password: String,
    ): Result<Unit> {
        val code = SecurityHasher.normalizeOperatorCode(rawCode)
        val cleanEmail = email.replace(Regex("\\s+"), "").lowercase(java.util.Locale.US)
        val cleanWa = whatsappNumber.trim().ifBlank { phone.trim() }
        val path = "operators/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 3..24) { "অপারেটর আইডি ৩-২৪ অক্ষরের (A-Z, 0-9) হতে হবে।" }
            require(
                cleanEmail.isEmpty() ||
                    (Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(cleanEmail) &&
                        cleanEmail.length <= 120),
            ) {
                "সঠিক জিমেইল অ্যাড্রেস লিখুন অথবা খালি রাখুন।"
            }
            require(fullName.trim().length in 2..80) { "কর্মচারীর নাম সঠিকভাবে লিখুন।" }
            require(phone.trim().length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
            }
            require(area.trim().length in 1..100) { "এলাকার নাম লিখুন।" }
            require(roleTitle.trim().length in 2..50) { "পদবি লিখুন।" }
            require(password.length >= 4) { "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।" }

            val docRef = db.collection("operators").document(code)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalArgumentException("এই অপারেটর আইডি ($code) ইতোমধ্যেই রয়েছে!"))
            }
            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, password)
            val payload = mapOf(
                "userId" to uid,
                "operatorCode" to code,
                "email" to cleanEmail,
                "fullName" to fullName.trim(),
                "phone" to phone.trim(),
                "whatsappNumber" to cleanWa,
                "area" to area.trim(),
                "roleTitle" to roleTitle.trim(),
                "passwordSalt" to salt,
                "passwordHash" to hash,
                "active" to true,
                "assignedUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOperatorWhatsApp(operatorCode: String, newWhatsApp: String): Result<Unit> {
        val code = SecurityHasher.normalizeOperatorCode(operatorCode)
        val cleanWa = newWhatsApp.trim()
        val path = "operators/$code"
        return try {
            requireUserId()
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন (যেমন: 017XXXXXXXX)।"
            }
            db.collection("operators").document(code).update(
                mapOf(
                    "whatsappNumber" to cleanWa,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOperatorEmail(operatorCode: String, newEmail: String): Result<Unit> {
        val code = SecurityHasher.normalizeOperatorCode(operatorCode)
        val cleanEmail = newEmail.replace(Regex("\\s+"), "").lowercase(java.util.Locale.US)
        val path = "operators/$code"
        return try {
            requireUserId()
            require(
                cleanEmail.isNotEmpty() &&
                    Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(cleanEmail) &&
                    cleanEmail.length <= 120,
            ) {
                "সঠিক জিমেইল অ্যাড্রেস লিখুন (যেমন: asad@gmail.com)।"
            }
            db.collection("operators").document(code).update(
                mapOf(
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleOperatorActive(operator: OperatorAccount, newActive: Boolean): Result<Unit> {
        val code = operator.operatorCode.ifBlank { operator.id }
        val path = "operators/$code"
        return try {
            requireUserId()
            db.collection("operators").document(code).update(
                mapOf(
                    "active" to newActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            if (operator.assignedUid.isNotBlank()) {
                val sessRef = db.collection("operator_sessions").document(operator.assignedUid)
                if (sessRef.get().await().exists()) {
                    sessRef.update(
                        mapOf(
                            "active" to newActive,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetOperatorPassword(operatorCode: String, newPassword: String): Result<Unit> {
        val code = SecurityHasher.normalizeOperatorCode(operatorCode)
        val path = "operators/$code"
        return try {
            requireUserId()
            require(newPassword.length >= 4) { "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।" }
            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, newPassword)
            db.collection("operators").document(code).update(
                mapOf(
                    "passwordSalt" to salt,
                    "passwordHash" to hash,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unbindOperatorDevice(operator: OperatorAccount): Result<Unit> {
        val code = operator.operatorCode.ifBlank { operator.id }
        val path = "operators/$code"
        return try {
            requireUserId()
            db.collection("operators").document(code).update(
                mapOf(
                    "assignedUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            if (operator.assignedUid.isNotBlank()) {
                db.collection("operator_sessions").document(operator.assignedUid).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOperator(operator: OperatorAccount): Result<Unit> {
        val code = operator.operatorCode.ifBlank { operator.id }
        val path = "operators/$code"
        return try {
            requireUserId()
            if (operator.assignedUid.isNotBlank()) {
                db.collection("operator_sessions").document(operator.assignedUid).delete().await()
            }
            db.collection("operators").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun autoLoginOperatorByEmail(): Result<OperatorAccount?> {
        val path = "operators"
        return try {
            val user = auth.currentUser ?: return Result.failure(
                IllegalStateException("অনুগ্রহ করে প্রথমে নিজের জিমেইল দিয়ে Google সাইন ইন করুন।"),
            )
            val emailTrimmed = user.email?.trim().orEmpty()
            val emailLower = emailTrimmed.lowercase(java.util.Locale.US)
            if (emailLower.isBlank() || !user.isEmailVerified) {
                return Result.success(null)
            }
            var querySnap = db.collection("operators")
                .whereEqualTo("email", emailLower)
                .limit(1)
                .get()
                .await()
            if (querySnap.isEmpty && emailTrimmed != emailLower) {
                querySnap = db.collection("operators")
                    .whereEqualTo("email", emailTrimmed)
                    .limit(1)
                    .get()
                    .await()
            }
            val doc = querySnap.documents.firstOrNull() ?: return Result.success(null)
            val op = doc.toObject(OperatorAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(null)
            val code = op.operatorCode.ifBlank { doc.id }
            if (!op.active) {
                return Result.failure(IllegalStateException("এই অপারেটর আইডি ($code) বর্তমানে বন্ধ (Inactive) রয়েছে। অ্যাডমিনের সাথে যোগাযোগ করুন।"))
            }
            if (op.assignedUid.isNotBlank() && op.assignedUid != user.uid) {
                return Result.failure(IllegalStateException("এই জিমেইল/আইডি অন্য একটি ডিভাইসে যুক্ত রয়েছে। অ্যাডমিনকে ডিভাইস রিসেট করতে বলুন।"))
            }
            bindOperatorSession(code, op, user.uid)
            Result.success(op.copy(operatorCode = code, assignedUid = user.uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun loginAsOperator(rawCode: String, password: String): Result<OperatorAccount> {
        val code = SecurityHasher.normalizeOperatorCode(rawCode)
        val path = "operators/$code"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("অনুগ্রহ করে প্রথমে নিজের জিমেইল দিয়ে Google সাইন ইন করুন।")
            val uid = user.uid
            require(code.length in 3..24) { "সঠিক অপারেটর আইডি লিখুন।" }
            require(password.isNotBlank()) { "পাসওয়ার্ড লিখুন।" }

            val opRef = db.collection("operators").document(code)
            val snap = opRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("অপারেটর আইডি ($code) পাওয়া যায়নি।"))
            }
            val op = snap.toObject(OperatorAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("অপারেটর তথ্য পড়া যায়নি।"))
            if (!op.active) {
                return Result.failure(IllegalStateException("এই অপারেটর আইডি বর্তমানে বন্ধ (Inactive) রয়েছে। অ্যাডমিনের সাথে যোগাযোগ করুন।"))
            }
            if (!SecurityHasher.verify(op.passwordSalt, op.passwordHash, password)) {
                return Result.failure(IllegalArgumentException("ভুল পাসওয়ার্ড! আবার চেষ্টা করুন।"))
            }
            if (op.assignedUid.isNotBlank() && op.assignedUid != uid) {
                return Result.failure(IllegalStateException("এই আইডি অন্য একটি ডিভাইসে যুক্ত রয়েছে। অ্যাডমিনকে ডিভাইস রিসেট করতে বলুন।"))
            }

            bindOperatorSession(code, op, uid)
            Result.success(op.copy(operatorCode = code, assignedUid = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun bindOperatorSession(code: String, op: OperatorAccount, uid: String) {
        if (op.assignedUid != uid) {
            db.collection("operators").document(code).update(
                mapOf(
                    "assignedUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        val sessRef = db.collection("operator_sessions").document(uid)
        val sessSnap = sessRef.get().await()
        if (!sessSnap.exists()) {
            sessRef.set(
                mapOf(
                    "userId" to uid,
                    "operatorId" to code,
                    "operatorName" to op.fullName,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } else {
            sessRef.update(
                mapOf(
                    "operatorId" to code,
                    "operatorName" to op.fullName,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    // --- Ledger Transactions ---

    fun observeAllTransactions(): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "transactions")
                    }
                    throw error
                },
        )
    }

    fun observeMyTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "transactions")
                    }
                    throw error
                },
        )
    }

    suspend fun addTransaction(
        operatorCode: String,
        operatorName: String,
        txType: TxType,
        category: String,
        customerId: String,
        customerName: String,
        amount: Long,
        monthLabel: String,
        note: String,
    ): Result<Unit> {
        val id = generateDocId("tx")
        val path = "transactions/$id"
        return try {
            val uid = requireUserId()
            require(amount in 1..10_000_000L) { "সঠিক টাকার পরিমাণ লিখুন।" }
            require(category.trim().isNotEmpty()) { "খাত/ক্যাটাগরি নির্বাচন করুন।" }
            val payload = mapOf(
                "userId" to uid,
                "operatorCode" to operatorCode.trim().take(24),
                "operatorName" to operatorName.trim().take(80),
                "txType" to txType.code,
                "category" to category.trim().take(60),
                "customerId" to customerId.trim().take(40).ifBlank { null },
                "customerName" to customerName.trim().take(80).ifBlank { null },
                "amount" to amount,
                "monthLabel" to monthLabel.trim().ifBlank { FormatUtils.currentMonthLabel() }.take(40),
                "note" to note.trim().take(300).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("transactions").document(id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            db.collection("transactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Complaints ---

    fun observeAllComplaints(): Flow<List<ComplaintTicket>> = flow {
        val uid = requireUserId()
        val privateFlow = db.collection("complaints").snapshots()
            .map { snap ->
                snap.toObjects(ComplaintTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = error.findFirestoreError()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "complaints")
                }
                throw error
            }
        val publicFlow = db.collection("public_complaints").snapshots()
            .map { snap ->
                snap.toObjects(ComplaintTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = error.findFirestoreError()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "public_complaints")
                }
                throw error
            }
        emitAll(
            combine(privateFlow, publicFlow) { privateList, publicList ->
                (privateList + publicList).sortedByDescending { it.createdAt?.seconds ?: 0L }
            },
        )
    }

    fun observeMyComplaints(userId: String): Flow<List<ComplaintTicket>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("complaints")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ComplaintTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "complaints")
                    }
                    throw error
                },
        )
    }

    // --- Customers Management (Admin) & Customer Login ---

    fun observeCustomers(): Flow<List<CustomerAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("customers").snapshots()
                .map { snap ->
                    snap.toObjects(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.customerCode }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "customers")
                    }
                    throw error
                },
        )
    }

    suspend fun createCustomer(
        rawCode: String,
        fullName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        password: String,
    ): Result<Unit> {
        val code = SecurityHasher.normalizeCustomerCode(rawCode)
        val cleanPhone = phone.trim()
        val cleanWa = whatsappNumber.trim().ifBlank { cleanPhone }
        val path = "customers/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 2..24) { "গ্রাহক আইডি ২-২৪ অক্ষরের (A-Z, 0-9, -, _) হতে হবে।" }
            require(fullName.trim().length in 2..80) { "গ্রাহকের নাম সঠিকভাবে লিখুন।" }
            require(cleanPhone.length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
            }
            require(area.trim().length in 1..120) { "এলাকা/ঠিকানা লিখুন।" }
            require(password.length >= 4) { "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।" }

            val docRef = db.collection("customers").document(code)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalArgumentException("এই গ্রাহক আইডি ($code) ইতোমধ্যেই রয়েছে!"))
            }
            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, password)
            val payload = mapOf(
                "userId" to uid,
                "customerCode" to code,
                "fullName" to fullName.trim(),
                "phone" to cleanPhone,
                "whatsappNumber" to cleanWa,
                "area" to area.trim(),
                "passwordSalt" to salt,
                "passwordHash" to hash,
                "active" to true,
                "assignedUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCustomerActive(customer: CustomerAccount, newActive: Boolean): Result<Unit> {
        val code = customer.customerCode.ifBlank { customer.id }
        val path = "customers/$code"
        return try {
            requireUserId()
            db.collection("customers").document(code).update(
                mapOf(
                    "active" to newActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetCustomerPassword(customerCode: String, newPassword: String): Result<Unit> {
        val code = SecurityHasher.normalizeCustomerCode(customerCode)
        val path = "customers/$code"
        return try {
            requireUserId()
            require(newPassword.length >= 4) { "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।" }
            val salt = SecurityHasher.generateSaltHex()
            val hash = SecurityHasher.sha256Hex(salt, newPassword)
            db.collection("customers").document(code).update(
                mapOf(
                    "passwordSalt" to salt,
                    "passwordHash" to hash,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerWhatsApp(customerCode: String, newWhatsApp: String): Result<Unit> {
        val code = SecurityHasher.normalizeCustomerCode(customerCode)
        val cleanWa = newWhatsApp.trim()
        val path = "customers/$code"
        return try {
            requireUserId()
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন।"
            }
            db.collection("customers").document(code).update(
                mapOf(
                    "whatsappNumber" to cleanWa,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unbindCustomerDevice(customer: CustomerAccount): Result<Unit> {
        val code = customer.customerCode.ifBlank { customer.id }
        val path = "customers/$code"
        return try {
            requireUserId()
            db.collection("customers").document(code).update(
                mapOf(
                    "assignedUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(customer: CustomerAccount): Result<Unit> {
        val code = customer.customerCode.ifBlank { customer.id }
        val path = "customers/$code"
        return try {
            requireUserId()
            db.collection("customers").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun loginAsCustomer(rawCode: String, password: String): Result<CustomerAccount> {
        val code = SecurityHasher.normalizeCustomerCode(rawCode)
        val path = "customers/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 2..24) { "সঠিক গ্রাহক আইডি লিখুন (যেমন: MSF-101)।" }
            require(password.isNotBlank()) { "পাসওয়ার্ড লিখুন।" }

            val docRef = db.collection("customers").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("গ্রাহক আইডি ($code) পাওয়া যায়নি। অফিস থেকে আপনার আইডি সংগ্রহ করুন।"))
            }
            val cust = snap.toObject(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("গ্রাহকের তথ্য পড়া যায়নি।"))
            if (!cust.active) {
                return Result.failure(IllegalStateException("এই গ্রাহক আইডি ($code) বর্তমানে বন্ধ রয়েছে। অফিসের সাথে যোগাযোগ করুন।"))
            }
            if (!SecurityHasher.verify(cust.passwordSalt, cust.passwordHash, password)) {
                return Result.failure(IllegalArgumentException("ভুল পাসওয়ার্ড! আবার চেষ্টা করুন।"))
            }
            val isOwner = isOwnerEmailCurrent()
            if (!isOwner && cust.assignedUid.isNotBlank() && cust.assignedUid != uid) {
                return Result.failure(IllegalStateException("এই গ্রাহক আইডি অন্য একটি ডিভাইসে যুক্ত রয়েছে। ফোন বদলালে অফিসকে ডিভাইস রিসেট করতে বলুন।"))
            }
            val effectiveUid = if (isOwner) cust.assignedUid else uid
            if (!isOwner && cust.assignedUid != uid) {
                docRef.update(
                    mapOf(
                        "assignedUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(cust.copy(customerCode = code, assignedUid = effectiveUid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitComplaint(
        customerId: String,
        customerName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        category: String,
        description: String,
    ): Result<ComplaintTicket> {
        val id = generateDocId("cmp")
        val path = "complaints/$id"
        return try {
            val uid = requireUserId()
            val cleanWa = whatsappNumber.trim()
            require(customerId.trim().length in 2..40) { "গ্রাহক আইডি লিখুন।" }
            require(customerName.trim().length in 2..80) { "গ্রাহকের নাম লিখুন।" }
            require(phone.trim().length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "অভিযোগ জমা দিতে অবশ্যই আপনার সঠিক হোয়াটসঅ্যাপ নম্বর দিন।"
            }
            require(area.trim().length in 2..120) { "এলাকা/ঠিকানা লিখুন।" }
            require(description.trim().length in 4..500) { "সমস্যার বিবরণ অন্তত ৪ অক্ষরে লিখুন।" }

            val cleanCat = category.trim().ifBlank { "অন্যান্য" }.take(60)
            val payload = mapOf(
                "userId" to uid,
                "customerId" to customerId.trim().take(40),
                "customerName" to customerName.trim().take(80),
                "phone" to phone.trim().take(20),
                "whatsappNumber" to cleanWa.take(24),
                "area" to area.trim().take(120),
                "category" to cleanCat,
                "description" to description.trim().take(500),
                "status" to ComplaintStatus.PENDING.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("complaints").document(id).set(payload).await()
            val normalizedCustomerCode = SecurityHasher.normalizeCustomerCode(customerId)
            if (normalizedCustomerCode.length >= 2) {
                runCatching {
                    val custRef = db.collection("customers").document(normalizedCustomerCode)
                    val custSnap = custRef.get().await()
                    if (custSnap.exists()) {
                        val updateFields = mutableMapOf<String, Any>(
                            "whatsappNumber" to cleanWa.take(24),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                        if (!isOwnerEmailCurrent()) {
                            updateFields["assignedUid"] = uid
                        }
                        custRef.update(updateFields).await()
                    }
                }
            }
            val ticket = ComplaintTicket(
                id = id,
                userId = uid,
                customerId = customerId.trim().take(40),
                customerName = customerName.trim().take(80),
                phone = phone.trim().take(20),
                whatsappNumber = cleanWa.take(24),
                area = area.trim().take(120),
                category = cleanCat,
                description = description.trim().take(500),
                status = ComplaintStatus.PENDING.code,
            )
            Result.success(ticket)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPublicComplaint(
        customerId: String,
        customerName: String,
        phone: String,
        whatsappNumber: String,
        area: String,
        category: String,
        description: String,
    ): Result<ComplaintTicket> {
        val id = generateDocId("pcmp")
        val path = "public_complaints/$id"
        return try {
            val cleanId = customerId.trim().take(40)
            val cleanWa = whatsappNumber.trim()
            require(customerName.trim().length in 2..80) { "আপনার পূর্ণ নাম লিখুন।" }
            require(phone.trim().length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(cleanWa.filter { it.isDigit() }.length >= 6 && cleanWa.length <= 24) {
                "অভিযোগ জমা দিতে অবশ্যই আপনার সঠিক হোয়াটসঅ্যাপ নম্বর দিন।"
            }
            require(area.trim().length in 2..120) { "এলাকা/ঠিকানা লিখুন।" }
            require(description.trim().length in 4..500) { "সমস্যার বিবরণ অন্তত ৪ অক্ষরে লিখুন।" }

            val cleanCat = category.trim().ifBlank { "অন্যান্য" }.take(60)
            val payload = mapOf(
                "customerId" to cleanId.ifBlank { null },
                "customerName" to customerName.trim().take(80),
                "phone" to phone.trim().take(20),
                "whatsappNumber" to cleanWa.take(24),
                "area" to area.trim().take(120),
                "category" to cleanCat,
                "description" to description.trim().take(500),
                "status" to ComplaintStatus.PENDING.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("public_complaints").document(id).set(payload).await()
            val ticket = ComplaintTicket(
                id = id,
                customerId = cleanId,
                customerName = customerName.trim().take(80),
                phone = phone.trim().take(20),
                whatsappNumber = cleanWa.take(24),
                area = area.trim().take(120),
                category = cleanCat,
                description = description.trim().take(500),
                status = ComplaintStatus.PENDING.code,
            )
            Result.success(ticket)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateComplaintStatus(
        complaintId: String,
        status: ComplaintStatus,
        assignedOperatorId: String,
        resolutionNote: String,
    ): Result<Unit> {
        val collectionName = if (complaintId.startsWith("pcmp_")) "public_complaints" else "complaints"
        val path = "$collectionName/$complaintId"
        return try {
            requireUserId()
            val updateMap = mapOf(
                "status" to status.code,
                "assignedOperatorId" to assignedOperatorId.trim().take(24),
                "resolutionNote" to resolutionNote.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection(collectionName).document(complaintId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Public New Connection Requests ---

    suspend fun submitConnectionRequest(
        fullName: String,
        phone: String,
        area: String,
        address: String,
        nidNumber: String,
        selectedPackage: InternetPackage,
        note: String,
    ): Result<String> {
        val id = generateDocId("req")
        val path = "connection_requests/$id"
        return try {
            require(fullName.trim().length in 2..80) { "আপনার পূর্ণ নাম লিখুন।" }
            require(phone.trim().length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(area.trim().length in 2..100) { "এলাকা/গ্রাম/ওয়ার্ডের নাম লিখুন।" }
            require(address.trim().length in 4..240) { "বিস্তারিত ঠিকানা লিখুন।" }

            val payload = mapOf(
                "fullName" to fullName.trim().take(80),
                "phone" to phone.trim().take(20),
                "area" to area.trim().take(100),
                "address" to address.trim().take(240),
                "nidNumber" to nidNumber.trim().take(30).ifBlank { null },
                "packageSpeed" to selectedPackage.speedLabel,
                "packagePrice" to selectedPackage.priceBdt.toLong(),
                "note" to note.trim().take(300).ifBlank { null },
                "status" to ConnectionStatus.PENDING.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("connection_requests").document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeConnectionRequests(): Flow<List<ConnectionRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("connection_requests").snapshots()
                .map { snap ->
                    snap.toObjects(ConnectionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "connection_requests")
                    }
                    throw error
                },
        )
    }

    suspend fun updateConnectionRequestStatus(
        requestId: String,
        status: ConnectionStatus,
        assignedOperatorId: String,
        adminNote: String,
    ): Result<Unit> {
        val path = "connection_requests/$requestId"
        return try {
            requireUserId()
            db.collection("connection_requests").document(requestId).update(
                mapOf(
                    "status" to status.code,
                    "assignedOperatorId" to assignedOperatorId.trim().take(24),
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun Throwable.findFirestoreError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
