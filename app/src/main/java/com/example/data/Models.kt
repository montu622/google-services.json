package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val OWNER_EMAIL = "montu622@gmail.com"
const val DEFAULT_PORTAL_URL = "https://asthatec.net/bo/web"
const val DEFAULT_ADMIN_USERNAME = "admin"
const val DEFAULT_ADMIN_INITIAL_PASS = "admin1234"

enum class UserPortalRole {
    NONE,
    ADMIN,
    OPERATOR,
    CUSTOMER,
}

enum class TxType(val code: String, val labelBn: String) {
    INCOME("INCOME", "আয়"),
    EXPENSE("EXPENSE", "ব্যয়"),
    DUE("DUE", "বকেয়া"),
    ;

    companion object {
        fun fromCode(raw: String): TxType = entries.firstOrNull { it.code == raw } ?: INCOME
    }
}

enum class ComplaintStatus(val code: String, val labelBn: String) {
    PENDING("PENDING", "অপেক্ষমান"),
    IN_PROGRESS("IN_PROGRESS", "চলমান"),
    RESOLVED("RESOLVED", "সমাধান"),
    ;

    companion object {
        fun fromCode(raw: String): ComplaintStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

enum class ConnectionStatus(val code: String, val labelBn: String) {
    PENDING("PENDING", "নতুন আবেদন"),
    APPROVED("APPROVED", "অনুমোদিত"),
    CONNECTED("CONNECTED", "সংযুক্ত"),
    REJECTED("REJECTED", "বাতিল"),
    ;

    companion object {
        fun fromCode(raw: String): ConnectionStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

data class InternetPackage(
    val id: String,
    val speedLabel: String,
    val speedMbps: Int,
    val priceBdt: Int,
    val titleBn: String,
    val badgeBn: String,
    val featuresBn: List<String>,
)

data class HotlineContact(
    val displayNumber: String,
    val dialNumber: String,
    val personName: String,
    val roleBn: String,
)

object MashfiCatalog {
    val packages = listOf(
        InternetPackage(
            id = "pkg_20",
            speedLabel = "20 Mbps",
            speedMbps = 20,
            priceBdt = 400,
            titleBn = "বেসিক হাই-স্পিড",
            badgeBn = "সাশ্রয়ী",
            featuresBn = listOf(
                "আনলিমিটেড ডাটা ও ২৪/৭ নিরবচ্ছিন্ন সংযোগ",
                "ইউটিউব, ফেসবুক ও BDIX হাই-স্পিড",
                "ছোট পরিবার ও শিক্ষার্থীদের জন্য সেরা",
            ),
        ),
        InternetPackage(
            id = "pkg_25",
            speedLabel = "25 Mbps",
            speedMbps = 25,
            priceBdt = 465,
            titleBn = "ফ্যামিলি স্মার্ট",
            badgeBn = "জনপ্রিয়",
            featuresBn = listOf(
                "একাধিক মোবাইল ও স্মার্ট টিভিতে স্মুথ স্ট্রিমিং",
                "অনলাইন ক্লাস, ফ্রিল্যান্সিং ও ভিডিও কল",
                "দ্রুততম টেকনিক্যাল সাপোর্ট",
            ),
        ),
        InternetPackage(
            id = "pkg_35",
            speedLabel = "35 Mbps",
            speedMbps = 35,
            priceBdt = 560,
            titleBn = "প্রো সুপার স্পিড",
            badgeBn = "সেরা স্পিড",
            featuresBn = listOf(
                "৪কে স্ট্রিমিং ও হাই-স্পিড অনলাইন গেমিং",
                "অফিস ও বড় পরিবারের জন্য পারফেক্ট",
                "অগ্রাধিকার ভিত্তিক জরুরি লাইন সাপোর্ট",
            ),
        ),
    )

    val hotlines = listOf(
        HotlineContact("০১৭১২-৩৩৩৬২২", "01712333622", "মন্টু", "প্রধান হটলাইন ও অভিযোগ"),
        HotlineContact("০১৬১৭-৩৩৩৬২২", "01617333622", "মন্টু", "বিকল্প হটলাইন"),
        HotlineContact("০১৭১৪-৯০৭৮৯৬", "01714907896", "আসাদ", "টেকনিক্যাল ও অভিযোগ"),
        HotlineContact("০১৬১৩-৯০৭৮৯৬", "01613907896", "আসাদ", "সংযোগ ও বিলিং সহায়তা"),
    )

    val incomeCategories = listOf("মাসিক বিল", "নতুন সংযোগ ফি", "রাউটার/ONU বিক্রি", "বকেয়া আদায়", "অন্যান্য আয়")
    val expenseCategories = listOf("ব্যান্ডউইথ বিল", "ফাইবার ক্যাবল ও সরঞ্জাম", "কর্মচারী বেতন", "বিদ্যুৎ ও অফিস ভাড়া", "অন্যান্য ব্যয়")
    val complaintCategories = listOf("ইন্টারনেট নেই", "ধীর গতি", "রাউটার সমস্যা", "ফাইবার কাটা", "বিল সংক্রান্ত", "অন্যান্য")
}

// --- Firestore Models (Every field defaulted, @Keep, @IgnoreExtraProperties, @DocumentId, no is-prefix Booleans) ---

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val adminUsername: String = DEFAULT_ADMIN_USERNAME,
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val portalUrl: String = DEFAULT_PORTAL_URL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OperatorAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val operatorCode: String = "",
    val email: String = "",
    val fullName: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val area: String = "",
    val roleTitle: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val active: Boolean = true,
    val assignedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OperatorSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val operatorId: String = "",
    val operatorName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val operatorCode: String = "",
    val operatorName: String = "",
    val txType: String = TxType.INCOME.code,
    val category: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Long = 0L,
    val monthLabel: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ComplaintTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val area: String = "",
    val category: String = "",
    val description: String = "",
    val status: String = ComplaintStatus.PENDING.code,
    val assignedOperatorId: String = "",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomerAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerCode: String = "",
    val fullName: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val area: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val active: Boolean = true,
    val assignedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ConnectionRequest(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val area: String = "",
    val address: String = "",
    val nidNumber: String = "",
    val packageSpeed: String = "20 Mbps",
    val packagePrice: Long = 400L,
    val note: String = "",
    val status: String = ConnectionStatus.PENDING.code,
    val assignedOperatorId: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object SecurityHasher {
    private val random = SecureRandom()

    fun generateSaltHex(bytes: Int = 16): String {
        val buf = ByteArray(bytes)
        random.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(salt: String, secret: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$secret".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verify(salt: String, expectedHash: String, candidate: String): Boolean {
        if (salt.isBlank() || expectedHash.length != 64) return false
        val actual = sha256Hex(salt, candidate)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    fun normalizeOperatorCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "")

    fun normalizeCustomerCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "")
}

object FormatUtils {
    fun formatTaka(amount: Long): String = "৳ %,d".format(Locale.US, amount)

    fun formatTimestamp(timestamp: Timestamp?): String {
        val date: Date = timestamp?.toDate() ?: return "এখনই"
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return formatter.format(date)
    }

    fun currentMonthLabel(): String {
        val formatter = SimpleDateFormat("MMMM yyyy", Locale.US)
        return formatter.format(Date())
    }
}
