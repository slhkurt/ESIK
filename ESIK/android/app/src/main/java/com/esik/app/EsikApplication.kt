package com.esik.app

import android.app.Application
import com.esik.app.worker.NewsRetentionWorker

class EsikApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NewsRetentionWorker.schedule(this)
    }
}