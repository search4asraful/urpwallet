package io.github.search4asraful.urpwallet.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.search4asraful.urpwallet.UrpWalletApp

class GDriveSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as UrpWalletApp
        val res = app.container.gdriveSyncManager.performBackup(force = false)
        return if (res.isSuccess) Result.success() else Result.retry()
    }
}
