package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedCustomerAccount(
    val customerId: String,
    val password: String = "",
    val name: String = "",
    val phone: String = "",
    val area: String = "",
)

data class SavedOperatorAccount(
    val operatorCode: String,
    val password: String,
)

data class SavedAdminAccount(
    val username: String,
    val password: String,
)

/**
 * Device-local credential vault encrypted with Android Keystore (AES-256-GCM).
 * Stores customer, operator, and opt-in admin login credentials so users can
 * save and reuse their own ID/password on their device without retyping.
 */
class SavedLoginStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()

    private fun decrypt(encoded: String?): String? {
        if (encoded.isNullOrBlank()) return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen <= 0 || combined.size <= 1 + ivLen) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrNull()
    }

    // --- Customers ---

    fun getCustomers(): List<SavedCustomerAccount> {
        val raw = decrypt(prefs.getString(KEY_CUSTOMERS, null)) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cid = obj.optString("customerId").trim()
                    if (cid.isNotEmpty()) {
                        add(
                            SavedCustomerAccount(
                                customerId = cid,
                                password = obj.optString("password"),
                                name = obj.optString("name"),
                                phone = obj.optString("phone"),
                                area = obj.optString("area"),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomer(account: SavedCustomerAccount): List<SavedCustomerAccount> {
        val cleanId = account.customerId.trim()
        if (cleanId.isEmpty()) return getCustomers()
        val updated = buildList {
            add(account.copy(customerId = cleanId))
            addAll(getCustomers().filterNot { it.customerId.equals(cleanId, ignoreCase = true) })
        }.take(MAX_SAVED_ITEMS)
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("customerId", item.customerId)
                    put("password", item.password)
                    put("name", item.name.trim())
                    put("phone", item.phone.trim())
                    put("area", item.area.trim())
                },
            )
        }
        encrypt(arr.toString())?.let { prefs.edit().putString(KEY_CUSTOMERS, it).apply() }
        return updated
    }

    fun removeCustomer(customerId: String): List<SavedCustomerAccount> {
        val updated = getCustomers().filterNot { it.customerId.equals(customerId.trim(), ignoreCase = true) }
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("customerId", item.customerId)
                    put("password", item.password)
                    put("name", item.name)
                    put("phone", item.phone)
                    put("area", item.area)
                },
            )
        }
        if (updated.isEmpty()) {
            prefs.edit().remove(KEY_CUSTOMERS).apply()
        } else {
            encrypt(arr.toString())?.let { prefs.edit().putString(KEY_CUSTOMERS, it).apply() }
        }
        return updated
    }

    // --- Operators ---

    fun getOperators(): List<SavedOperatorAccount> {
        val raw = decrypt(prefs.getString(KEY_OPERATORS, null)) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val code = obj.optString("operatorCode").trim()
                    if (code.isNotEmpty()) {
                        add(
                            SavedOperatorAccount(
                                operatorCode = code,
                                password = obj.optString("password"),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveOperator(account: SavedOperatorAccount): List<SavedOperatorAccount> {
        val cleanCode = SecurityHasher.normalizeOperatorCode(account.operatorCode)
        if (cleanCode.isEmpty()) return getOperators()
        val updated = buildList {
            add(SavedOperatorAccount(operatorCode = cleanCode, password = account.password))
            addAll(getOperators().filterNot { it.operatorCode.equals(cleanCode, ignoreCase = true) })
        }.take(MAX_SAVED_ITEMS)
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("operatorCode", item.operatorCode)
                    put("password", item.password)
                },
            )
        }
        encrypt(arr.toString())?.let { prefs.edit().putString(KEY_OPERATORS, it).apply() }
        return updated
    }

    fun removeOperator(operatorCode: String): List<SavedOperatorAccount> {
        val cleanCode = SecurityHasher.normalizeOperatorCode(operatorCode)
        val updated = getOperators().filterNot { it.operatorCode.equals(cleanCode, ignoreCase = true) }
        if (updated.isEmpty()) {
            prefs.edit().remove(KEY_OPERATORS).apply()
        } else {
            val arr = JSONArray()
            updated.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("operatorCode", item.operatorCode)
                        put("password", item.password)
                    },
                )
            }
            encrypt(arr.toString())?.let { prefs.edit().putString(KEY_OPERATORS, it).apply() }
        }
        return updated
    }

    // --- Admin (opt-in) ---

    fun getAdmin(): SavedAdminAccount? {
        val raw = decrypt(prefs.getString(KEY_ADMIN, null)) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val user = obj.optString("username").trim()
            val pass = obj.optString("password")
            if (user.isNotEmpty() && pass.isNotEmpty()) SavedAdminAccount(user, pass) else null
        }.getOrNull()
    }

    fun saveAdmin(account: SavedAdminAccount) {
        val obj = JSONObject().apply {
            put("username", account.username.trim())
            put("password", account.password)
        }
        encrypt(obj.toString())?.let { prefs.edit().putString(KEY_ADMIN, it).apply() }
    }

    fun clearAdmin() {
        prefs.edit().remove(KEY_ADMIN).apply()
    }

    private companion object {
        const val PREFS_NAME = "mashfi_saved_logins"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mashfi_login_vault_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_CUSTOMERS = "saved_customers_enc"
        const val KEY_OPERATORS = "saved_operators_enc"
        const val KEY_ADMIN = "saved_admin_enc"
        const val MAX_SAVED_ITEMS = 12
    }
}
