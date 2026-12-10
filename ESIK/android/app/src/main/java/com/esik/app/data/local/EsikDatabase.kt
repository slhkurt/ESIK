package com.esik.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 2,
    exportSchema = false
)
abstract class EsikDatabase : RoomDatabase() {
    abstract fun newsDao(): NewsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE news_articles ADD COLUMN authorName TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: EsikDatabase? = null

        fun getInstance(context: Context): EsikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EsikDatabase::class.java,
                    "esik.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}