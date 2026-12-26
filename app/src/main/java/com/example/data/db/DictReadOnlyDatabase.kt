package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EntryIndexEntity::class,
        InflectionMapEntity::class,
        EntryDetailEntity::class,
        EntryFtsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class DictReadOnlyDatabase : RoomDatabase() {
    abstract fun dictDao(): DictDao

    companion object {
        const val DB_NAME = "dict_readonly.db"
        const val SEED_VERSION = "1.0.0-p1"

        fun create(context: Context): DictReadOnlyDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                DictReadOnlyDatabase::class.java,
                DB_NAME,
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
