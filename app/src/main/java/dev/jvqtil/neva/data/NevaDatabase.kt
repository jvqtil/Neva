package dev.jvqtil.neva.data

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

@Database(
    entities = [EntryModel::class],
    version = 1,
    exportSchema = true,
)
abstract class NevaDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao

    companion object {

        @Volatile
        private var instance: NevaDatabase? = null

        fun getInstance(context: Context): NevaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder<NevaDatabase>(
                    context.applicationContext,
                    "neva.db",
                )
                    .setDriver(AndroidSQLiteDriver())
                    .build()
                    .also { instance = it }
            }
        }
    }
}