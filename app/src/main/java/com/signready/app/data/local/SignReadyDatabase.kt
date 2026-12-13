package com.signready.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PracticeSession::class, SignProgress::class, UserStreak::class],
    version = 1,
    exportSchema = false
)
abstract class SignReadyDatabase : RoomDatabase() {
    abstract fun signReadyDao(): SignReadyDao

    companion object {
        @Volatile
        private var instance: SignReadyDatabase? = null

        fun getInstance(context: Context): SignReadyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SignReadyDatabase::class.java,
                    "sign_ready.db"
                ).build().also { instance = it }
            }
        }
    }
}
