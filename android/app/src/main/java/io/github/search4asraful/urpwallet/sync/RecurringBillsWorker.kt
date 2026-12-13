package io.github.search4asraful.urpwallet.sync

import android.content.Context
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.search4asraful.urpwallet.UrpWalletApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that periodically checks and records due auto-record bills.
 */
class RecurringBillsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        runCatching {
            val app = applicationContext as UrpWalletApp
            val recorded = app.container.billRepository.processDueAutoBillsDetailed()
            if (recorded.isNotEmpty()) {
                UrpNotificationHelper.notifyAutoRecordedBills(applicationContext, recorded)
            }
            val currentVersion = runCatching {
                applicationContext.packageManager
                    .getPackageInfo(applicationContext.packageName, 0)
                    .versionName
            }.getOrNull() ?: "0.1.8"
            UpdateChecker.checkLatestRelease(currentVersion).onSuccess { res ->
                if (res.isUpdateAvailable) {
                    UrpNotificationHelper.notifyNewRelease(
                        applicationContext,
                        res.latestVersion,
                        res.downloadUrl
                    )
                }
            }
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "urpwallet_recurring_bills"

        fun schedule(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                if (!WorkManager.isInitialized()) {
                    WorkManager.initialize(appContext, Configuration.Builder().build())
                }
                val request = PeriodicWorkRequestBuilder<RecurringBillsWorker>(6, TimeUnit.HOURS)
                    .build()
                WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
