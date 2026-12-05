package com.esik.app

import android.app.Application
import com.esik.app.worker.NewsRetentionWorker
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.seed.SeedDataInitializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class EsikApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NewsRetentionWorker.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            SeedDataInitializer(EsikDatabase.getInstance(this@EsikApplication).newsDao())
                .ensureSeedData()
        }
    }
}