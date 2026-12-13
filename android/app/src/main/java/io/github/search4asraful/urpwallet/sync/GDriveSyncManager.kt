package io.github.search4asraful.urpwallet.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import io.github.search4asraful.urpwallet.data.model.FullBackupData
import io.github.search4asraful.urpwallet.data.repository.ExportImportRepository
import io.github.search4asraful.urpwallet.data.repository.SettingsRepository
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.time.Instant
import java.util.concurrent.TimeUnit

@Serializable
data class BackupFileInfo(
    val id: String,
    val name: String,
    val size: String? = null,
    @SerialName("createdTime") val createdTime: String? = null,
    @SerialName("modifiedTime") val modifiedTime: String? = null
)

data class GDriveSettings(
    val clientId: String = "",
    val clientSecret: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val tokenExpiresAt: Long = 0L,
    val userEmail: String = "",
    val folderId: String = "",
    val autoBackup: Boolean = false,
    val frequency: String = "daily",
    val retentionCount: Int = 10,
    val lastBackupTime: String = "",
    val lastBackupStatus: String = "",
    val lastBackupError: String = "",
    val lastBackupHash: String = ""
)

class GDriveSyncManager(
    private val settingsRepo: SettingsRepository,
    private val exportImportRepo: ExportImportRepository
) {
    companion object {
        const val GDRIVE_FOLDER_NAME = "urpwallet_backups"
        private const val WORK_NAME = "urpwallet_gdrive_sync"
    }

    private val credentialVault = GDriveCredentialVault(settingsRepo)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun loadSettings(): GDriveSettings {
        fun get(k: String) = settingsRepo.getSetting(k) ?: ""
        fun getSecret(k: String) = credentialVault.getSecret(k)
        return GDriveSettings(
            clientId = getSecret("gdrive_client_id"),
            clientSecret = getSecret("gdrive_client_secret"),
            accessToken = getSecret("gdrive_access_token"),
            refreshToken = getSecret("gdrive_refresh_token"),
            tokenExpiresAt = get("gdrive_token_expires_at").toLongOrNull() ?: 0L,
            userEmail = getSecret("gdrive_user_email"),
            folderId = getSecret("gdrive_folder_id"),
            autoBackup = get("gdrive_auto_backup") == "true",
            frequency = get("gdrive_backup_frequency").ifBlank { "daily" },
            retentionCount = get("gdrive_retention_count").toIntOrNull() ?: 10,
            lastBackupTime = get("gdrive_last_backup_time"),
            lastBackupStatus = get("gdrive_last_backup_status"),
            lastBackupError = get("gdrive_last_backup_error"),
            lastBackupHash = getSecret("gdrive_last_backup_hash")
        )
    }

    fun normalizeClientId(raw: String): String {
        return raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')
    }

    fun saveSettings(
        clientId: String? = null,
        clientSecret: String? = null,
        autoBackup: Boolean? = null,
        frequency: String? = null,
        retentionCount: Int? = null
    ) {
        clientId?.let { credentialVault.setSecret("gdrive_client_id", normalizeClientId(it)) }
        clientSecret?.let { credentialVault.setSecret("gdrive_client_secret", it.trim()) }
        autoBackup?.let { settingsRepo.setSetting("gdrive_auto_backup", it.toString()) }
        frequency?.let { settingsRepo.setSetting("gdrive_backup_frequency", it) }
        retentionCount?.let { settingsRepo.setSetting("gdrive_retention_count", it.toString()) }
    }

    fun saveTokens(accessToken: String, refreshToken: String?, expiresAtEpochSec: Long, email: String?) {
        credentialVault.setSecret("gdrive_access_token", accessToken)
        if (!refreshToken.isNullOrBlank()) {
            credentialVault.setSecret("gdrive_refresh_token", refreshToken)
        }
        settingsRepo.setSetting("gdrive_token_expires_at", expiresAtEpochSec.toString())
        if (!email.isNullOrBlank()) {
            credentialVault.setSecret("gdrive_user_email", email)
        }
    }

    fun disconnect() {
        listOf(
            "gdrive_access_token", "gdrive_refresh_token",
            "gdrive_user_email", "gdrive_folder_id", "gdrive_last_backup_hash"
        ).forEach { credentialVault.clearSecret(it) }
        settingsRepo.setSetting("gdrive_token_expires_at", "")
        settingsRepo.setSetting("gdrive_auto_backup", "false")
    }

    fun computeBackupHash(backup: FullBackupData): String {
        val canonical = backup.copy(exportedAt = "")
        val payload = json.encodeToString(canonical)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    @Serializable
    private data class DriveFileList(val files: List<BackupFileInfo> = emptyList())

    @Serializable
    private data class DriveCreateMeta(
        val name: String,
        val mimeType: String? = null,
        val parents: List<String>? = null
    )

    @Serializable
    private data class TokenRefreshResponse(
        @SerialName("access_token") val accessToken: String,
        @SerialName("expires_in") val expiresIn: Long = 3600
    )

    fun ensureValidAccessToken(): String {
        val s = loadSettings()
        if (s.accessToken.isBlank()) error("Not connected to Google Drive")
        val nowSec = System.currentTimeMillis() / 1000L
        if (nowSec < s.tokenExpiresAt - 60) return s.accessToken
        if (s.refreshToken.isBlank() || s.clientId.isBlank()) return s.accessToken

        val formBody = okhttp3.FormBody.Builder()
            .add("client_id", s.clientId)
            .apply { if (s.clientSecret.isNotBlank()) add("client_secret", s.clientSecret) }
            .add("refresh_token", s.refreshToken)
            .add("grant_type", "refresh_token")
            .build()

        val req = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(formBody)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Token refresh failed: HTTP ${resp.code}")
            val parsed = json.decodeFromString<TokenRefreshResponse>(resp.body!!.string())
            saveTokens(parsed.accessToken, null, nowSec + parsed.expiresIn, null)
            return parsed.accessToken
        }
    }

    private fun getOrCreateBackupFolder(token: String): String {
        val existingId = loadSettings().folderId
        if (existingId.isNotBlank()) return existingId

        val q = "name='$GDRIVE_FOLDER_NAME' and mimeType='application/vnd.google-apps.folder' and trashed=false"
        val searchUrl = "https://www.googleapis.com/drive/v3/files?q=${java.net.URLEncoder.encode(q, "UTF-8")}&fields=files(id,name)"
        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("Authorization", "Bearer $token")
            .build()

        httpClient.newCall(searchReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val list = json.decodeFromString<DriveFileList>(resp.body!!.string())
                val first = list.files.firstOrNull()
                if (first != null) {
                    credentialVault.setSecret("gdrive_folder_id", first.id)
                    return first.id
                }
            }
        }

        val metaJson = json.encodeToString(DriveCreateMeta(name = GDRIVE_FOLDER_NAME, mimeType = "application/vnd.google-apps.folder"))
        val createReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files")
            .header("Authorization", "Bearer $token")
            .post(metaJson.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(createReq).execute().use { resp ->
            if (!resp.isSuccessful) error("Failed to create Drive folder: HTTP ${resp.code}")
            val created = json.decodeFromString<BackupFileInfo>(resp.body!!.string())
            credentialVault.setSecret("gdrive_folder_id", created.id)
            return created.id
        }
    }

    fun listBackups(): Result<List<BackupFileInfo>> = runCatching {
        val token = ensureValidAccessToken()
        val folderId = getOrCreateBackupFolder(token)
        val q = "'$folderId' in parents and trashed=false"
        val url = "https://www.googleapis.com/drive/v3/files?q=${java.net.URLEncoder.encode(q, "UTF-8")}&orderBy=createdTime%20desc&fields=files(id,name,size,createdTime,modifiedTime)"
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("List backups failed: HTTP ${resp.code}")
            json.decodeFromString<DriveFileList>(resp.body!!.string()).files
        }
    }

    fun performBackup(force: Boolean = false): Result<String> = runCatching {
        val token = ensureValidAccessToken()
        val backup = exportImportRepo.exportFullBackup()
        val newHash = computeBackupHash(backup)
        val settings = loadSettings()

        if (!force && newHash == settings.lastBackupHash) {
            return@runCatching "No changes since last backup"
        }

        val folderId = getOrCreateBackupFolder(token)
        val fileName = "urpwallet_backup_${Instant.now().toString().replace(":", "-")}.json"
        val metaJson = json.encodeToString(DriveCreateMeta(name = fileName, parents = listOf(folderId)))
        val dataJson = json.encodeToString(backup)

        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(dataJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Backup upload failed: HTTP ${resp.code}")
        }

        settingsRepo.setSetting("gdrive_last_backup_time", Instant.now().toString())
        settingsRepo.setSetting("gdrive_last_backup_status", "success")
        settingsRepo.setSetting("gdrive_last_backup_error", "")
        credentialVault.setSecret("gdrive_last_backup_hash", newHash)

        // Retention pruning
        val all = listBackups().getOrNull().orEmpty()
        if (settings.retentionCount > 0 && all.size > settings.retentionCount) {
            all.drop(settings.retentionCount).forEach { old ->
                runCatching {
                    val delReq = Request.Builder()
                        .url("https://www.googleapis.com/drive/v3/files/${old.id}")
                        .header("Authorization", "Bearer $token")
                        .delete()
                        .build()
                    httpClient.newCall(delReq).execute().close()
                }
            }
        }

        "Uploaded $fileName"
    }.onFailure { err ->
        settingsRepo.setSetting("gdrive_last_backup_status", "error")
        settingsRepo.setSetting("gdrive_last_backup_error", err.message ?: "Unknown error")
    }

    fun restoreBackup(fileId: String): Result<Unit> = runCatching {
        val token = ensureValidAccessToken()
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $token")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Download failed: HTTP ${resp.code}")
            val raw = resp.body!!.string()
            exportImportRepo.importFullBackupJson(raw)
        }
    }

    fun deleteBackup(fileId: String): Result<Unit> = runCatching {
        val token = ensureValidAccessToken()
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $token")
            .delete()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 404) error("Delete failed: HTTP ${resp.code}")
        }
    }

    fun scheduleAutoBackup(context: Context) {
        val s = loadSettings()
        val wm = WorkManager.getInstance(context)
        if (!s.autoBackup || s.accessToken.isBlank()) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val (interval, unit) = when (s.frequency) {
            "hourly" -> 1L to TimeUnit.HOURS
            "weekly" -> 7L to TimeUnit.DAYS
            else -> 1L to TimeUnit.DAYS
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = PeriodicWorkRequestBuilder<GDriveSyncWorker>(interval, unit)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}
