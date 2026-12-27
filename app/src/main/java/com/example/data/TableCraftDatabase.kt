package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FactMasteryEntity::class,
        SessionLogEntity::class,
        GameRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TableCraftDatabase : RoomDatabase() {
    abstract fun tableDao(): TableDao

    companion object {
        @Volatile
        private var INSTANCE: TableCraftDatabase? = null

        fun getInstance(context: Context): TableCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TableCraftDatabase::class.java,
                    "tablecraft_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
