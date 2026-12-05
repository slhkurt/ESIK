package com.esik.app.data.seed

import com.esik.app.data.local.NewsDao

class SeedDataInitializer(
    private val newsDao: NewsDao
) {
    suspend fun ensureSeedData(nowEpochMillis: Long = System.currentTimeMillis()): Boolean {
        if (newsDao.countActiveArticles(nowEpochMillis) > 0) return false
        val seed = SeedDataProvider.create(nowEpochMillis)
        newsDao.upsertArticles(seed.articles)
        newsDao.upsertTimelineEvents(seed.timelineEvents)
        return true
    }
}