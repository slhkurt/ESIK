package com.esik.app

import android.app.Application
import android.util.Log
import com.esik.app.worker.NewsRetentionWorker
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.seed.SeedDataInitializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class EsikApplication : Application() {
    companion object {
        private const val TAG = "EsikApplication"
    }

    override fun onCreate() {
        super.onCreate()
        NewsRetentionWorker.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                SeedDataInitializer(EsikDatabase.getInstance(this@EsikApplication).newsDao())
                    .ensureSeedData()
            } catch (exception: Exception) {
                Log.e(TAG, "Offline seed initialization failed", exception)
            }
        }
    }
}