package io.github.search4asraful.urpwallet.sync

import android.content.Context
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.search4asraful.urpwallet.UrpWalletApp
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Daily 9:00 PM local WorkManager worker that always reminds the user to review
 * and log today's transactions, tailoring the message to how many were recorded.
 */
class DailyTransactionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val app = applicationContext as UrpWalletApp
            val todayIso = LocalDate.now().toString()
            val todaysCount = app.container.transactionRepository.listTransactions(
                TransactionFilter(
                    startDate = todayIso,
                    endDate = todayIso
                )
            ).size
            UrpNotificationHelper.notifyDailyTransactionReminder(
                applicationContext,
                todayCount = todaysCount,
                todayIso = todayIso
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            scheduleNext(applicationContext, forceTomorrow = true)
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "urpwallet_daily_tx_reminder"
        private val REMINDER_TIME = LocalTime.of(21, 0) // 9:00 PM

        internal fun computeDelayMillis(
            now: LocalDateTime = LocalDateTime.now(),
            forceTomorrow: Boolean = false
        ): Long {
            var target = now.toLocalDate().atTime(REMINDER_TIME)
            if (forceTomorrow || !target.isAfter(now)) {
                target = now.toLocalDate().plusDays(1).atTime(REMINDER_TIME)
            }
            return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
        }

        fun scheduleNext(context: Context, forceTomorrow: Boolean = false) {
            runCatching {
                val appContext = context.applicationContext
                if (!WorkManager.isInitialized()) {
                    WorkManager.initialize(appContext, Configuration.Builder().build())
                }
                val delayMs = computeDelayMillis(forceTomorrow = forceTomorrow)
                val request = OneTimeWorkRequestBuilder<DailyTransactionReminderWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .build()
                WorkManager.getInstance(appContext).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }
    }
}
