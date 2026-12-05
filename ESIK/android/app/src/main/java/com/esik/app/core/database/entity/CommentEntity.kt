package com.esik.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news_comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val newsId: String,
    val body: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
)