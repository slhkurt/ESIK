package com.esik.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.esik.app.MainActivity
import com.esik.app.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class EsikMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val newsId = message.data["newsId"]?.takeIf { it.isNotBlank() }
        val openBriefing = message.data["open_ai_briefing"] == "true"
        if (newsId == null && !openBriefing) return
        createNotificationChannel()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (newsId != null) putExtra(MainActivity.EXTRA_NEWS_ID, newsId)
            if (openBriefing) putExtra(MainActivity.EXTRA_OPEN_AI_BRIEFING, true)
            putExtra(MainActivity.EXTRA_SOURCE, "notification")
        }
        val requestCode = newsId?.hashCode() ?: BRIEFING_REQUEST_CODE
        val pendingIntent = PendingIntent.getActivity(this, requestCode, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: getString(R.string.notification_channel_news)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(requestCode, notification)
        } catch (exception: SecurityException) {
            Log.w(TAG, "Notification permission is not granted", exception)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "FCM token refreshed")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel_news), NotificationManager.IMPORTANCE_DEFAULT)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "EsikMessagingService"
        private const val CHANNEL_ID = "esik_news"
        private const val BRIEFING_REQUEST_CODE = 803020
    }
}