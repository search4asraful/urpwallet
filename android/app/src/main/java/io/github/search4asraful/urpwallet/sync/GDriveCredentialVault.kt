package io.github.search4asraful.urpwallet.sync

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import io.github.search4asraful.urpwallet.data.repository.SettingsRepository
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Protects Google Drive OAuth credentials and tokens at rest using:
 * 1. Scrambled/hashed storage keys (so `wallet.db` has no obvious `gdrive_*` secret rows).
 * 2. AES-256-GCM encryption backed by AndroidKeyStore (with AAD bound to the logical key).
 * 3. Pre-encryption byte scrambling.
 * 4. Realistic honey-token decoys written to the legacy `gdrive_*` keys to divert attackers.
 */
class GDriveCredentialVault(private val settingsRepo: SettingsRepository) {

    companion object {
        const val VAULT_KEY_PREFIX = "sys_cache_"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "urpwallet_gdrive_vault_v2"
        private const val FALLBACK_KEY_SETTING = "sys_cache_meta_idx"
        private const val VAULT_INIT_KEY = "vault_initialized"
        private const val PAYLOAD_PREFIX = "v2:"
        private const val GCM_TAG_BITS = 128
        private const val GCM_IV_BYTES = 12

        // Obfuscated pepper parts (XOR-combined at runtime for fallback key derivation in unit tests)
        private val PEPPER_A = byteArrayOf(0x55, 0x72, 0x70, 0x57, 0x61, 0x6C, 0x6C, 0x65)
        private val PEPPER_B = byteArrayOf(0x21, 0x39, 0x4A, 0x7F, 0x13, 0x68, 0x5B, 0x2C)

        private val SENSITIVE_KEYS = setOf(
            "gdrive_client_id",
            "gdrive_client_secret",
            "gdrive_access_token",
            "gdrive_refresh_token",
            "gdrive_user_email",
            "gdrive_folder_id",
            "gdrive_last_backup_hash"
        )
    }

    private val random = SecureRandom()

    fun getSecret(logicalKey: String): String {
        val vKey = vaultKey(logicalKey)
        val encrypted = settingsRepo.getSetting(vKey)
        if (!encrypted.isNullOrBlank()) {
            return decrypt(logicalKey, encrypted) ?: ""
        }

        // One-time transparent migration from legacy plaintext storage if vault isn't initialized yet
        val initialized = settingsRepo.getSetting(vaultKey(VAULT_INIT_KEY)) == "1"
        if (!initialized && logicalKey in SENSITIVE_KEYS) {
            val legacy = settingsRepo.getSetting(logicalKey)
            if (!legacy.isNullOrBlank() && !isKnownDecoy(logicalKey, legacy)) {
                setSecret(logicalKey, legacy)
                return legacy
            }
        }
        return ""
    }

    fun setSecret(logicalKey: String, plaintext: String) {
        val vKey = vaultKey(logicalKey)
        if (plaintext.isBlank()) {
            settingsRepo.setSetting(vKey, "")
        } else {
            settingsRepo.setSetting(vKey, encrypt(logicalKey, plaintext))
        }
        settingsRepo.setSetting(vaultKey(VAULT_INIT_KEY), "1")

        // Place realistic decoy in the legacy plaintext key to divert any DB inspector
        if (logicalKey in SENSITIVE_KEYS) {
            placeDecoy(logicalKey)
        }
    }

    fun clearSecret(logicalKey: String) {
        settingsRepo.setSetting(vaultKey(logicalKey), "")
        settingsRepo.setSetting(vaultKey(VAULT_INIT_KEY), "1")
        if (logicalKey in SENSITIVE_KEYS) {
            placeDecoy(logicalKey)
        }
    }

    private fun vaultKey(logicalKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("urp_v2_key:$logicalKey").toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
        return "$VAULT_KEY_PREFIX$hex"
    }

    private fun placeDecoy(logicalKey: String) {
        val decoy = generateDecoy(logicalKey)
        settingsRepo.setSetting(logicalKey, decoy)
    }

    private fun generateDecoy(logicalKey: String): String {
        return when (logicalKey) {
            "gdrive_client_id" -> {
                val num = deterministicDigits("cid", 12)
                val tok = deterministicAlnum("cid_tok", 32)
                "$num-$tok.apps.googleusercontent.com"
            }
            "gdrive_client_secret" -> "GOCSPX-${deterministicAlnum("csec", 28)}"
            "gdrive_access_token" -> "ya29.a0AfH6SM${deterministicAlnum("atok", 64)}"
            "gdrive_refresh_token" -> "1//0g${deterministicAlnum("rtok", 48)}"
            "gdrive_user_email" -> "backup.node.${deterministicDigits("mail", 4)}@gmail.com"
            "gdrive_folder_id" -> "1${deterministicAlnum("fld", 32)}"
            "gdrive_last_backup_hash" -> deterministicHex("hash", 64)
            else -> ""
        }
    }

    private fun isKnownDecoy(logicalKey: String, value: String): Boolean {
        return value == generateDecoy(logicalKey)
    }

    private fun deterministicDigits(tag: String, len: Int): String {
        val bytes = sha256("decoy:$tag")
        val sb = StringBuilder(len)
        for (i in 0 until len) {
            val b = bytes[i % bytes.size].toInt() and 0xFF
            sb.append(('0'.code + (b % 10)).toChar())
        }
        return sb.toString()
    }

    private fun deterministicAlnum(tag: String, len: Int): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_-"
        val sb = StringBuilder(len)
        var counter = 0
        while (sb.length < len) {
            val bytes = sha256("decoy:$tag:$counter")
            for (b in bytes) {
                if (sb.length >= len) break
                val idx = (b.toInt() and 0xFF) % alphabet.length
                sb.append(alphabet[idx])
            }
            counter++
        }
        return sb.toString()
    }

    private fun deterministicHex(tag: String, len: Int): String {
        val sb = StringBuilder(len)
        var counter = 0
        while (sb.length < len) {
            val bytes = sha256("decoy:$tag:$counter")
            for (b in bytes) {
                sb.append("%02x".format(b))
            }
            counter++
        }
        return sb.toString().take(len)
    }

    private fun sha256(input: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))

    private fun scrambleBytes(logicalKey: String, input: ByteArray): ByteArray {
        val mask = sha256("scramble:$logicalKey")
        return ByteArray(input.size) { i ->
            (input[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        // Prefer hardware-backed AndroidKeyStore when running on Android
        val keystoreKey = runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()

        if (keystoreKey != null) return keystoreKey

        // Fallback for JVM / Robolectric unit test environments where AndroidKeyStore is absent
        val existingRaw = settingsRepo.getSetting(FALLBACK_KEY_SETTING)
        val rawBytes = if (!existingRaw.isNullOrBlank()) {
            runCatching {
                val decoded = Base64.getDecoder().decode(existingRaw)
                unmaskFallbackKey(decoded)
            }.getOrNull()
        } else null

        val keyBytes = if (rawBytes != null && rawBytes.size == 32) {
            rawBytes
        } else {
            ByteArray(32).also { random.nextBytes(it) }.also { fresh ->
                val masked = unmaskFallbackKey(fresh) // XOR is symmetric
                settingsRepo.setSetting(FALLBACK_KEY_SETTING, Base64.getEncoder().encodeToString(masked))
            }
        }
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun unmaskFallbackKey(bytes: ByteArray): ByteArray {
        val pepper = ByteArray(PEPPER_A.size) { i -> (PEPPER_A[i].toInt() xor PEPPER_B[i].toInt()).toByte() }
        return ByteArray(bytes.size) { i -> (bytes[i].toInt() xor pepper[i % pepper.size].toInt()).toByte() }
    }

    private fun encrypt(logicalKey: String, plaintext: String): String {
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(logicalKey.toByteArray(Charsets.UTF_8))
        val scrambled = scrambleBytes(logicalKey, plaintext.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(scrambled)
        val iv = cipher.iv
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return PAYLOAD_PREFIX + Base64.getEncoder().encodeToString(combined)
    }

    private fun decrypt(logicalKey: String, encoded: String): String? {
        if (!encoded.startsWith(PAYLOAD_PREFIX)) return null
        return runCatching {
            val combined = Base64.getDecoder().decode(encoded.removePrefix(PAYLOAD_PREFIX))
            if (combined.size <= GCM_IV_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val key = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(logicalKey.toByteArray(Charsets.UTF_8))
            val scrambled = cipher.doFinal(ciphertext)
            val plainBytes = scrambleBytes(logicalKey, scrambled)
            String(plainBytes, Charsets.UTF_8)
        }.getOrNull()
    }
}
