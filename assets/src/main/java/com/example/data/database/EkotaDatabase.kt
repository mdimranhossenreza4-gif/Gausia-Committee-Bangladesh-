package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Member::class, Notice::class, Campaign::class, FinancialTransaction::class, MemberContribution::class, MeetingAttendance::class],
    version = 4,
    exportSchema = false
)
abstract class EkotaDatabase : RoomDatabase() {
    abstract val dao: EkotaDao

    companion object {
        @Volatile
        private var INSTANCE: EkotaDatabase? = null

        fun getDatabase(context: Context): EkotaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EkotaDatabase::class.java,
                    "ekota_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
