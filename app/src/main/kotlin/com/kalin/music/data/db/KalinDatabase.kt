package com.kalin.music.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        LyricsEntity::class,
        SearchHistoryEntity::class,
        EqPresetEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KalinDatabase : RoomDatabase() {
    abstract fun kalinDao(): KalinDao

    companion object {
        @Volatile
        private var INSTANCE: KalinDatabase? = null

        fun getInstance(context: Context): KalinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KalinDatabase::class.java,
                    "kalin_music.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
