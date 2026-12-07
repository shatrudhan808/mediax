package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.MediaType

class MediaTypeConverters {
    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.name

    @TypeConverter
    fun toMediaType(value: String): MediaType =
        MediaType.entries.firstOrNull { it.name == value } ?: MediaType.VIDEO
}

@Database(
    entities = [
        MediaItemEntity::class,
        MediaFolderEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MediaTypeConverters::class)
abstract class MediaXDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao

    companion object {
        @Volatile
        private var INSTANCE: MediaXDatabase? = null

        fun getInstance(context: Context): MediaXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MediaXDatabase::class.java,
                    "mediax_library.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
