package com.northfield.glossmark.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [InspectionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class GlossMarkDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao

    companion object {
        @Volatile
        private var instance: GlossMarkDatabase? = null

        fun getInstance(context: Context): GlossMarkDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlossMarkDatabase::class.java,
                    "glossmark.db",
                ).build().also { instance = it }
            }
    }
}
