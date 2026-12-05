package com.esik.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "event_timeline")
data class TimelineEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val title: String,
    val description: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
)