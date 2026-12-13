package io.github.search4asraful.urpwallet.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.search4asraful.urpwallet.UrpWalletApp
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that refreshes exchange rates once per day at 03:00 local time,
 * waiting for network connectivity if offline and never fetching more than once per calendar day.
 */
class ExchangeRateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as UrpWalletApp
        if (!CurrencyManager.needsRatesUpdate()) {
            scheduleNext(applicationContext, replace = true)
            return@withContext Result.success()
        }
        val fetchResult = CurrencyManager.fetchAndUpdateExchangeRatesIfNeeded(app.container.exchangeRatesFile)
        if (fetchResult.isSuccess) {
            scheduleNext(applicationContext, replace = true)
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "urpwallet_daily_exchange_rates"

        fun scheduleNext(context: Context, replace: Boolean = false) {
            runCatching {
                val appContext = context.applicationContext
                if (!WorkManager.isInitialized()) {
                    WorkManager.initialize(appContext, Configuration.Builder().build())
                }
                val delayMs = CurrencyManager.computeNextUpdateDelayMillis()
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = OneTimeWorkRequestBuilder<ExchangeRateWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(appContext).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
