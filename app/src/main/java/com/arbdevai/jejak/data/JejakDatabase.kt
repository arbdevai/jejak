package com.arbdevai.jejak.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ArchivedMessage::class, DebugLog::class, StoryItem::class],
    version = 1,
    exportSchema = false
)
abstract class JejakDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun debugLogDao(): DebugLogDao
    abstract fun storyDao(): StoryDao

    companion object {
        @Volatile
        private var instance: JejakDatabase? = null

        fun get(context: Context): JejakDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JejakDatabase::class.java,
                    "jejak.db"
                ).build().also { instance = it }
            }
    }
}
