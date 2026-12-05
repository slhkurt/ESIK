package com.esik.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.esik.app.data.model.CommentModel
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.TimelineEventEntity

@TypeConverters(EsikRoomConverters::class)
@Database(
    entities = [
        NewsArticleEntity::class,
        CommentModel::class,
        TimelineEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EsikDatabase : RoomDatabase() {
    abstract fun newsDao(): NewsDao

    companion object {
        @Volatile
        private var instance: EsikDatabase? = null

        fun getInstance(context: Context): EsikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EsikDatabase::class.java,
                    "esik.db"
                ).build().also { instance = it }
            }
    }
}