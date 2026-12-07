package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DesignProjectEntity::class, CutoutEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FolioCraftDatabase : RoomDatabase() {
    abstract fun designProjectDao(): DesignProjectDao
    abstract fun cutoutDao(): CutoutDao

    companion object {
        @Volatile
        private var instance: FolioCraftDatabase? = null

        fun getInstance(context: Context): FolioCraftDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FolioCraftDatabase::class.java,
                    "foliocraft_studio.db"
                ).build().also { instance = it }
            }
        }
    }
}
