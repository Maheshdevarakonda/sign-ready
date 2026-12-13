package com.signready.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignReadyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: PracticeSession): Long

    @Query("SELECT * FROM practice_sessions ORDER BY timestamp DESC")
    fun observeAllSessions(): Flow<List<PracticeSession>>

    @Query("SELECT COALESCE(SUM(durationMs), 0) FROM practice_sessions")
    fun observeTotalDurationMs(): Flow<Long>

    @Query("SELECT COALESCE(AVG(accuracy), 0) FROM practice_sessions")
    fun observeAverageAccuracy(): Flow<Float>

    @Query("SELECT * FROM sign_progress ORDER BY signId ASC")
    fun observeAllSignProgress(): Flow<List<SignProgress>>

    @Query("SELECT * FROM sign_progress WHERE signId = :signId LIMIT 1")
    suspend fun getSignProgress(signId: String): SignProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSignProgress(progress: SignProgress)

    @Query("SELECT * FROM user_streaks ORDER BY date DESC")
    fun observeStreaks(): Flow<List<UserStreak>>

    @Query("SELECT * FROM user_streaks WHERE date = :date LIMIT 1")
    suspend fun getStreakForDate(date: String): UserStreak?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreak(streak: UserStreak)

    @Query("DELETE FROM practice_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM sign_progress")
    suspend fun clearSignProgress()

    @Query("DELETE FROM user_streaks")
    suspend fun clearStreaks()
}
