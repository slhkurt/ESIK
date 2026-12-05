package com.esik.app

import android.app.Application
import android.util.Log
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.data.seed.SeedDataInitializer
import com.esik.app.worker.DailySummaryWorker
import com.esik.app.worker.NewsRetentionWorker
import com.google.firebase.auth.FirebaseAuth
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
        runCatching {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser == null) {
                auth.signInAnonymously().addOnFailureListener { error ->
                    Log.w(TAG, "Anonymous Firebase sign-in unavailable; AI uses local fallback", error)
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "Firebase Auth is not configured; AI uses local fallback", error)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                SeedDataInitializer(EsikDatabase.getInstance(this@EsikApplication).newsDao()).ensureSeedData()
                val preferences = UserPreferencesStore(this@EsikApplication).state.first()
                DailySummaryWorker.schedule(this@EsikApplication, preferences.dailySummaryHour, preferences.dailySummaryMinute)
            } catch (exception: Exception) {
                Log.e(TAG, "Application initialization failed", exception)
            }
        }
    }
}