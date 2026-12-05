package com.esik.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.esik.app.MainActivity
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.LocationScope
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.data.seed.SeedDataProvider
import com.esik.app.widget.EsikAppWidget
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailySummaryWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        return try {
            val preferences = UserPreferencesStore(applicationContext).state.first()
            if (preferences.notificationsEnabled) {
                val now = System.currentTimeMillis()
                val location = preferences.location
                val articles = EsikDatabase.getInstance(applicationContext).newsDao().getLatestActive(now)
                    .filter { !it.isSeedData && it.expiresAtEpochMillis > now && now - it.publishedAtEpochMillis <= SeedDataProvider.RETENTION_MILLIS }
                    .sortedWith(compareByDescending<com.esik.app.data.model.NewsArticleEntity> {
                        when (location.scope) {
                            LocationScope.GLOBAL -> true
                            LocationScope.COUNTRY -> it.countryCode.equals(location.countryCode, true)
                            LocationScope.REGION -> it.countryCode.equals(location.countryCode, true) && it.region.equals(location.region, true)
                            LocationScope.CITY -> it.countryCode.equals(location.countryCode, true) && it.city.equals(location.city, true)
                        }
                    }.thenByDescending { it.publishedAtEpochMillis })
                    .take(7)
                if (articles.isNotEmpty()) {
                    val text = articles.joinToString("\n\n") { "• ${it.title}\n${it.summary}" }
                    showNotification(text)
                }
            }
            EsikAppWidget().updateAll(applicationContext)
            schedule(applicationContext, preferences.dailySummaryHour, preferences.dailySummaryMinute)
            Result.success()
        } catch (exception: SecurityException) {
            schedule(applicationContext)
            Result.success()
        } catch (exception: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(text: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "EŞİK Günün Özeti", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_AI_BRIEFING, true)
            putExtra(MainActivity.EXTRA_BRIEFING_PROMPT, "Bugün ne oldu?")
            putExtra(MainActivity.EXTRA_SOURCE, "daily_summary")
        }
        val pending = PendingIntent.getActivity(applicationContext, 803021, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Günün Özeti")
            .setContentText("Son 7 günden öne çıkan haberler")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        } catch (exception: SecurityException) {
            android.util.Log.w("DailySummaryWorker", "Notification permission is not granted", exception)
        }
    }

    companion object {
        private const val UNIQUE_WORK = "esik_daily_summary"
        private const val CHANNEL_ID = "esik_daily_summary"
        private const val NOTIFICATION_ID = 803022

        fun schedule(context: Context, hour: Int = 20, minute: Int = 30) {
            val request = OneTimeWorkRequestBuilder<DailySummaryWorker>()
                .setInitialDelay(delayUntil(hour, minute), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_WORK, ExistingWorkPolicy.REPLACE, request)
        }

        private fun delayUntil(hour: Int, minute: Int): Long {
            val now = Calendar.getInstance()
            val next = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            return (next.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
        }
    }
}