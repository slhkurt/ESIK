package com.esik.app.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.esik.app.core.database.EsikDatabase
import java.util.concurrent.TimeUnit

class NewsRetentionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = try {
        val now = System.currentTimeMillis()
        val dao = EsikDatabase.getInstance(applicationContext).retentionDao()
        val deleted = dao.deleteExpiredNews(now) +
            dao.deleteExpiredTimeline(now) +
            dao.deleteExpiredComments(now)
        Log.i(TAG, "Deleted $deleted expired local records")
        Result.success()
    } catch (exception: Exception) {
        Log.e(TAG, "Room retention cleanup failed", exception)
        Result.retry()
    }

    companion object {
        private const val TAG = "NewsRetentionWorker"
        private const val UNIQUE_WORK_NAME = "esik-seven-day-retention"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NewsRetentionWorker>(
                15,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}