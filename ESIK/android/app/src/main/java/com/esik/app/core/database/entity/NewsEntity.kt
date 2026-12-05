package com.esik.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news")
data class NewsEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val country: String,
    val region: String,
    val city: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
)