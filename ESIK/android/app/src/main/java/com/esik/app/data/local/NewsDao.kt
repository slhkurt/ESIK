package com.esik.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.esik.app.data.model.CommentModel
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.TimelineEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT COUNT(*) FROM news_articles WHERE expiresAtEpochMillis > :nowMillis")
    suspend fun countActiveArticles(nowMillis: Long): Int

    @Query("SELECT * FROM news_articles WHERE expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis DESC")
    fun observeLatest(nowMillis: Long): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis DESC")
    suspend fun getLatestActive(nowMillis: Long): List<NewsArticleEntity>

    @Query("SELECT * FROM news_articles WHERE id = :articleId AND expiresAtEpochMillis > :nowMillis LIMIT 1")
    fun observeArticle(articleId: String, nowMillis: Long): Flow<NewsArticleEntity?>

    @Query("SELECT * FROM news_articles WHERE id = :articleId AND expiresAtEpochMillis > :nowMillis LIMIT 1")
    suspend fun getArticle(articleId: String, nowMillis: Long): NewsArticleEntity?

    @Query("SELECT * FROM news_articles WHERE isBookmarked = 1 AND expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis DESC")
    fun observeFavorites(nowMillis: Long): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE isBookmarked = 1 AND expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis DESC")
    suspend fun getFavorites(nowMillis: Long): List<NewsArticleEntity>

    @Query("SELECT * FROM news_articles WHERE expiresAtEpochMillis > :nowMillis AND (title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') ORDER BY publishedAtEpochMillis DESC")
    fun searchArticles(query: String, nowMillis: Long): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_comments WHERE newsId = :newsId AND expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis DESC")
    fun observeComments(newsId: String, nowMillis: Long): Flow<List<CommentModel>>

    @Query("SELECT * FROM story_timeline WHERE storyClusterId = :clusterId AND expiresAtEpochMillis > :nowMillis ORDER BY publishedAtEpochMillis ASC")
    fun observeStoryTimeline(clusterId: String, nowMillis: Long): Flow<List<TimelineEventEntity>>

    @Upsert suspend fun upsertArticles(articles: List<NewsArticleEntity>)
    @Upsert suspend fun upsertTimelineEvents(events: List<TimelineEventEntity>)
    @Upsert suspend fun upsertComments(comments: List<CommentModel>)

    @Query("DELETE FROM news_comments WHERE newsId = :newsId")
    suspend fun deleteCommentsForNews(newsId: String)

    @Transaction
    suspend fun replaceCommentsForNews(newsId: String, comments: List<CommentModel>) {
        deleteCommentsForNews(newsId)
        if (comments.isNotEmpty()) upsertComments(comments)
    }

    @Query("DELETE FROM news_comments WHERE id = :commentId")
    suspend fun deleteComment(commentId: String)

    @Query("UPDATE news_articles SET isBookmarked = :bookmarked WHERE id = :articleId")
    suspend fun setBookmarked(articleId: String, bookmarked: Boolean)

    @Query("UPDATE news_articles SET isLiked = CASE WHEN isLiked = 1 THEN 0 ELSE 1 END WHERE id = :articleId")
    suspend fun toggleLike(articleId: String)

    @Query("UPDATE news_articles SET readCount = readCount + 1, lastReadAtEpochMillis = :readAtEpochMillis WHERE id = :articleId")
    suspend fun updateReadMetrics(articleId: String, readAtEpochMillis: Long)

    @Query("DELETE FROM news_articles WHERE expiresAtEpochMillis <= :nowMillis")
    suspend fun deleteExpiredArticles(nowMillis: Long): Int

    @Query("DELETE FROM story_timeline WHERE expiresAtEpochMillis <= :nowMillis")
    suspend fun deleteExpiredTimelineEvents(nowMillis: Long): Int

    @Query("DELETE FROM news_comments WHERE expiresAtEpochMillis <= :nowMillis")
    suspend fun deleteExpiredComments(nowMillis: Long): Int

    @Query("DELETE FROM news_comments WHERE newsId NOT IN (SELECT id FROM news_articles)")
    suspend fun deleteOrphanComments(): Int

    @Transaction
    suspend fun cleanExpiredData(nowMillis: Long): Int =
        deleteExpiredArticles(nowMillis) + deleteExpiredTimelineEvents(nowMillis) + deleteExpiredComments(nowMillis) + deleteOrphanComments()

    @Query("DELETE FROM news_comments")
    suspend fun deleteAllComments()

    @Query("DELETE FROM story_timeline")
    suspend fun deleteAllTimelineEvents()

    @Query("DELETE FROM news_articles")
    suspend fun deleteAllArticles()
}