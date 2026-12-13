package com.signready.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.signready.app.SignReadyApplication
import com.signready.app.data.local.PracticeSession
import com.signready.app.data.local.SignProgress
import com.signready.app.data.local.UserStreak
import com.signready.app.data.model.SignItem
import com.signready.app.data.repository.ProgressSummary
import com.signready.app.data.repository.UserSettings
import com.signready.app.util.OfflineStatus
import com.signready.app.util.OfflineStatusChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class SignProgressRow(
    val sign: SignItem,
    val bestAccuracy: Float,
    val attemptCount: Int,
    val lastPracticedAt: Long?
)

data class StreakDayCell(
    val isoDate: String,
    val dayShort: String,
    val dayNumber: String,
    val sessionsCompleted: Int,
    val isToday: Boolean
)

data class ProgressUiState(
    val summary: ProgressSummary = ProgressSummary(),
    val signRows: List<SignProgressRow> = emptyList(),
    val streakCalendar: List<StreakDayCell> = emptyList(),
    val recentSessions: List<PracticeSession> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val offlineStatus: OfflineStatus = OfflineStatus(isAirplaneModeOn = false, hasInternetPermission = false),
    val statusBanner: String? = null
)

class ProgressViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SignReadyApplication
    private val catalog = app.signCatalogRepository
    private val progressRepository = app.progressRepository
    private val settingsRepository = app.settingsRepository

    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _offlineStatus = MutableStateFlow(OfflineStatusChecker.check(application))

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.observeProgressSummary(catalog.signs.size),
        progressRepository.observeAllSignProgress(),
        progressRepository.observeStreaks(),
        progressRepository.observeAllSessions(),
        settingsRepository.settings
    ) { summary, progressList, streaks, sessions, settings ->
        val progressById = progressList.associateBy { it.signId }
        val rows = catalog.signs.map { sign ->
            val p: SignProgress? = progressById[sign.id]
            SignProgressRow(
                sign = sign,
                bestAccuracy = p?.bestAccuracy ?: 0f,
                attemptCount = p?.attemptCount ?: 0,
                lastPracticedAt = p?.lastPracticedAt
            )
        }
        ProgressUiState(
            summary = summary,
            signRows = rows,
            streakCalendar = build14DayCalendar(streaks),
            recentSessions = sessions.take(10),
            settings = settings,
            offlineStatus = _offlineStatus.value,
            statusBanner = _statusBanner.value
        )
    }.combine(_statusBanner) { state, banner ->
        state.copy(statusBanner = banner)
    }.combine(_offlineStatus) { state, offline ->
        state.copy(offlineStatus = offline)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(
            signRows = catalog.signs.map { SignProgressRow(it, 0f, 0, null) },
            streakCalendar = build14DayCalendar(emptyList()),
            offlineStatus = _offlineStatus.value
        )
    )

    fun refreshOfflineStatus() {
        _offlineStatus.value = OfflineStatusChecker.check(getApplication())
    }

    fun preloadDemoMode() {
        viewModelScope.launch {
            progressRepository.preloadDemoAttempts()
            _statusBanner.value = "Demo Mode ready: 3 sample attempts added locally."
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            progressRepository.resetAllProgress()
            _statusBanner.value = "All local practice history has been cleared."
        }
    }

    fun setShowSkeletonOverlay(enabled: Boolean) {
        settingsRepository.setShowSkeletonOverlay(enabled)
    }

    fun setVoiceFeedbackEnabled(enabled: Boolean) {
        settingsRepository.setVoiceFeedbackEnabled(enabled)
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    companion object {
        fun build14DayCalendar(
            streaks: List<UserStreak>,
            today: LocalDate = LocalDate.now()
        ): List<StreakDayCell> {
            val map = streaks.associateBy { it.date }
            val formatter = DateTimeFormatter.ISO_LOCAL_DATE
            return (13 downTo 0).map { daysAgo ->
                val date = today.minusDays(daysAgo.toLong())
                val key = date.format(formatter)
                StreakDayCell(
                    isoDate = key,
                    dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                    dayNumber = date.dayOfMonth.toString(),
                    sessionsCompleted = map[key]?.sessionsCompleted ?: 0,
                    isToday = daysAgo == 0
                )
            }
        }
    }
}
