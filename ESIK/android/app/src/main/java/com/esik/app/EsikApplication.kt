package com.esik.app

import io.github.jan.supabase.auth.auth
import android.app.Application
import android.util.Log
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.worker.DailySummaryWorker
import com.esik.app.worker.NewsRetentionWorker
import com.esik.app.data.remote.SupabaseClientProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EsikApplication : Application() {
    companion object { private const val TAG = "EsikApplication" }

    override fun onCreate() {
        super.onCreate()
        NewsRetentionWorker.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                if (SupabaseClientProvider.client.auth.currentUserOrNull() == null) {
                    SupabaseClientProvider.client.auth.signInAnonymously()
                }
            }.onFailure { error ->
                Log.w(TAG, "Supabase guest session unavailable; local news remains available", error)
            }
            try {
                EsikDatabase.getInstance(this@EsikApplication).newsDao().deleteSeedArticles()
                val preferences = UserPreferencesStore(this@EsikApplication).state.first()
                DailySummaryWorker.schedule(this@EsikApplication, preferences.dailySummaryHour, preferences.dailySummaryMinute)
            } catch (exception: Exception) {
                Log.e(TAG, "Application initialization failed", exception)
            }
        }
    }
}