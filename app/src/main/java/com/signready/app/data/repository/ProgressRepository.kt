package com.signready.app.data.repository

import com.signready.app.data.local.PracticeSession
import com.signready.app.data.local.SignProgress
import com.signready.app.data.local.SignReadyDao
import com.signready.app.data.local.UserStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ProgressSummary(
    val signsPracticed: Int = 0,
    val totalSigns: Int = 12,
    val averageAccuracy: Float = 0f,
    val currentStreakDays: Int = 0,
    val totalPracticeMs: Long = 0L
)

class ProgressRepository(
    private val dao: SignReadyDao,
    private val practiceRepository: PracticeRepository
) {
    fun observeAllSessions(): Flow<List<PracticeSession>> = dao.observeAllSessions()

    fun observeAllSignProgress(): Flow<List<SignProgress>> = dao.observeAllSignProgress()

    fun observeStreaks(): Flow<List<UserStreak>> = dao.observeStreaks()

    fun observeProgressSummary(totalSigns: Int = 12): Flow<ProgressSummary> = combine(
        dao.observeAllSignProgress(),
        dao.observeAverageAccuracy(),
        dao.observeStreaks(),
        dao.observeTotalDurationMs()
    ) { progressList, avgAcc, streaks, totalMs ->
        ProgressSummary(
            signsPracticed = progressList.count { it.attemptCount > 0 },
            totalSigns = totalSigns,
            averageAccuracy = avgAcc,
            currentStreakDays = computeConsecutiveStreak(streaks),
            totalPracticeMs = totalMs
        )
    }

    /**
     * One-tap Demo Mode: preloads 3 realistic local practice attempts across recent days
     * so judges can immediately inspect Home stats, Progress bars, and Streak Calendar offline.
     */
    suspend fun preloadDemoAttempts() {
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE

        practiceRepository.recordPracticeAttempt(
            signId = "HELLO",
            accuracy = 0.89f,
            durationMs = 1500L,
            timestamp = now - 2L * 86_400_000L,
            dateKey = today.minusDays(2).format(formatter)
        )
        practiceRepository.recordPracticeAttempt(
            signId = "THANK_YOU",
            accuracy = 0.81f,
            durationMs = 1500L,
            timestamp = now - 86_400_000L,
            dateKey = today.minusDays(1).format(formatter)
        )
        practiceRepository.recordPracticeAttempt(
            signId = "WATER",
            accuracy = 0.72f,
            durationMs = 1500L,
            timestamp = now - 60_000L,
            dateKey = today.format(formatter)
        )
    }

    suspend fun resetAllProgress() {
        dao.clearSessions()
        dao.clearSignProgress()
        dao.clearStreaks()
    }

    companion object {
        fun computeConsecutiveStreak(
            streaks: List<UserStreak>,
            today: LocalDate = LocalDate.now()
        ): Int {
            val activeDates = streaks
                .filter { it.sessionsCompleted > 0 }
                .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                .toSet()

            if (activeDates.isEmpty()) return 0

            var cursor = if (today in activeDates) today else today.minusDays(1)
            if (cursor !in activeDates) return 0

            var count = 0
            while (cursor in activeDates) {
                count++
                cursor = cursor.minusDays(1)
            }
            return count
        }
    }
}
