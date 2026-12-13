package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import com.lambdapioneer.argon2kt.Argon2Kt
import com.lambdapioneer.argon2kt.Argon2Mode
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import java.security.SecureRandom

class SettingsRepository(private val dbHelper: WalletDbHelper) {

    private val argon2Kt by lazy { Argon2Kt() }

    fun getSetting(key: String): String? {
        val db = dbHelper.readableDatabase
        return db.rawQuery("SELECT value FROM settings WHERE key = ?", arrayOf(key)).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun setSetting(key: String, value: String) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict("settings", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllSettings(): List<Pair<String, String>> {
        val db = dbHelper.readableDatabase
        return db.rawQuery("SELECT key, value FROM settings ORDER BY key ASC", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(c.getString(0) to c.getString(1))
                }
            }
        }
    }

    fun isPinEnabled(): Boolean {
        val v = getSetting("pin_enabled") ?: "false"
        return v.equals("true", ignoreCase = true) || v == "1"
    }

    fun setMasterPin(pin: String) {
        require(pin.trim().length >= 4) { "PIN / Passphrase must be at least 4 characters long" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val result = argon2Kt.hash(
            mode = Argon2Mode.ARGON2_ID,
            password = pin.toByteArray(Charsets.UTF_8),
            salt = salt,
            tCostInIterations = 2,
            mCostInKibibyte = 19456,
            parallelism = 1,
            hashLengthInBytes = 32
        )
        setSetting("pin_hash", result.encodedOutputAsString())
        setSetting("pin_enabled", "true")
    }

    fun verifyMasterPin(pin: String): Boolean {
        if (!isPinEnabled()) return true
        val storedHash = getSetting("pin_hash")
            ?: throw IllegalStateException("PIN protection is enabled but no PIN hash is found")
        if (storedHash.isBlank()) return false
        return runCatching {
            val mode = when {
                storedHash.startsWith("\$argon2id\$") -> Argon2Mode.ARGON2_ID
                storedHash.startsWith("\$argon2i\$") -> Argon2Mode.ARGON2_I
                else -> Argon2Mode.ARGON2_D
            }
            argon2Kt.verify(
                mode = mode,
                encoded = storedHash,
                password = pin.toByteArray(Charsets.UTF_8)
            )
        }.getOrDefault(false)
    }

    fun disableMasterPin(currentPin: String) {
        if (isPinEnabled()) {
            require(verifyMasterPin(currentPin)) { "Invalid master PIN provided" }
        }
        setSetting("pin_enabled", "false")
        setSetting("pin_hash", "")
    }
}
