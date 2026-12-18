package com.example.smsapp

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal class TrashCleanupWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            SmsRepository.purgeExpiredConversations(applicationContext)
            TrashCleanupScheduler.schedule(applicationContext)
            Result.success()
        } catch (_: SecurityException) {
            Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

internal object TrashCleanupScheduler {
    private const val UNIQUE_WORK_NAME = "sms-trash-expiration-cleanup"
    private const val RETRY_DELAY_MILLIS = 24L * 60 * 60 * 1000

    fun schedule(context: Context) {
        val delayMillis = SmsRepository.millisUntilNextTrashExpiration(context)
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (delayMillis == null) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val request = OneTimeWorkRequestBuilder<TrashCleanupWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(RETRY_DELAY_MILLIS.takeIf { delayMillis == 0L } ?: 0L), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
