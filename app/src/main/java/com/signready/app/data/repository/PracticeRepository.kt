package com.signready.app.data.repository

import com.signready.app.data.local.PracticeSession
import com.signready.app.data.local.SignProgress
import com.signready.app.data.local.SignReadyDao
import com.signready.app.data.local.UserStreak
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PracticeRepository(private val dao: SignReadyDao) {

    suspend fun recordPracticeAttempt(
        signId: String,
        accuracy: Float,
        durationMs: Long,
        timestamp: Long = System.currentTimeMillis(),
        dateKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    ) {
        val clampedAccuracy = accuracy.coerceIn(0f, 1f)
        dao.insertSession(
            PracticeSession(
                signId = signId,
                accuracy = clampedAccuracy,
                timestamp = timestamp,
                durationMs = durationMs
            )
        )

        val existing = dao.getSignProgress(signId)
        val updatedProgress = if (existing == null) {
            SignProgress(
                signId = signId,
                bestAccuracy = clampedAccuracy,
                attemptCount = 1,
                lastPracticedAt = timestamp
            )
        } else {
            existing.copy(
                bestAccuracy = maxOf(existing.bestAccuracy, clampedAccuracy),
                attemptCount = existing.attemptCount + 1,
                lastPracticedAt = timestamp
            )
        }
        dao.upsertSignProgress(updatedProgress)

        val streak = dao.getStreakForDate(dateKey)
        val updatedStreak = if (streak == null) {
            UserStreak(date = dateKey, sessionsCompleted = 1)
        } else {
            streak.copy(sessionsCompleted = streak.sessionsCompleted + 1)
        }
        dao.upsertStreak(updatedStreak)
    }
}
