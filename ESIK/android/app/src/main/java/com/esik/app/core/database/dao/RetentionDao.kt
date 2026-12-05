package com.esik.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.esik.app.core.database.entity.CommentEntity
import com.esik.app.core.database.entity.NewsEntity
import com.esik.app.core.database.entity.TimelineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RetentionDao {
    @Query("SELECT * FROM news WHERE expiresAtEpochMillis > :nowEpochMillis ORDER BY publishedAtEpochMillis DESC")
    fun observeActiveNews(nowEpochMillis: Long): Flow<List<NewsEntity>>

    @Query("SELECT * FROM event_timeline WHERE expiresAtEpochMillis > :nowEpochMillis ORDER BY publishedAtEpochMillis ASC")
    fun observeActiveTimeline(nowEpochMillis: Long): Flow<List<TimelineEntity>>

    @Query("SELECT * FROM news_comments WHERE expiresAtEpochMillis > :nowEpochMillis ORDER BY publishedAtEpochMillis ASC")
    fun observeActiveComments(nowEpochMillis: Long): Flow<List<CommentEntity>>

    @Query("DELETE FROM news WHERE expiresAtEpochMillis <= :nowEpochMillis")
    suspend fun deleteExpiredNews(nowEpochMillis: Long): Int

    @Query("DELETE FROM event_timeline WHERE expiresAtEpochMillis <= :nowEpochMillis")
    suspend fun deleteExpiredTimeline(nowEpochMillis: Long): Int

    @Query("DELETE FROM news_comments WHERE expiresAtEpochMillis <= :nowEpochMillis")
    suspend fun deleteExpiredComments(nowEpochMillis: Long): Int
}