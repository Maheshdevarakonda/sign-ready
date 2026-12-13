package com.signready.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.signready.app.SignReadyApplication
import com.signready.app.data.model.SignItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameRound(
    val targetSign: SignItem,
    val options: List<SignItem>,
    val selectedOptionId: String? = null,
    val isCorrect: Boolean? = null
)

data class GameUiState(
    val childScore: Int = 0,
    val parentScore: Int = 0,
    val roundsPlayed: Int = 0,
    val secondsRemaining: Int = 45,
    val isTimerRunning: Boolean = false,
    val isRoundComplete: Boolean = false,
    val showChildGuide: Boolean = true,
    val currentRound: GameRound? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SignReadyApplication
    private val signs = app.signCatalogRepository.signs
    private var timerJob: Job? = null

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        nextRound(resetScores = false)
    }

    fun nextRound(resetScores: Boolean = false) {
        if (signs.size < 4) return
        val previousId = _uiState.value.currentRound?.targetSign?.id
        val pool = if (signs.size > 4 && previousId != null) {
            signs.filter { it.id != previousId }
        } else {
            signs
        }
        val target = pool.random()
        val distractors = signs.filter { it.id != target.id }.shuffled().take(3)
        val options = (distractors + target).shuffled()

        _uiState.update { state ->
            state.copy(
                childScore = if (resetScores) 0 else state.childScore,
                parentScore = if (resetScores) 0 else state.parentScore,
                roundsPlayed = if (resetScores) 0 else state.roundsPlayed,
                currentRound = GameRound(targetSign = target, options = options),
                showChildGuide = true
            )
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isTimerRunning) {
            timerJob?.cancel()
            _uiState.update { it.copy(isTimerRunning = false) }
            return
        }

        timerJob?.cancel()
        _uiState.update {
            it.copy(
                secondsRemaining = if (it.secondsRemaining <= 0) 45 else it.secondsRemaining.coerceAtMost(60),
                isTimerRunning = true,
                isRoundComplete = false
            )
        }
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 && _uiState.value.isTimerRunning) {
                delay(1000L)
                _uiState.update { state ->
                    val next = (state.secondsRemaining - 1).coerceAtLeast(0)
                    state.copy(
                        secondsRemaining = next,
                        isTimerRunning = next > 0,
                        isRoundComplete = next == 0
                    )
                }
            }
        }
    }

    fun resetGame() {
        timerJob?.cancel()
        _uiState.value = GameUiState()
        nextRound(resetScores = true)
    }

    fun toggleChildGuide() {
        _uiState.update { it.copy(showChildGuide = !it.showChildGuide) }
    }

    fun submitParentGuess(optionId: String) {
        val round = _uiState.value.currentRound ?: return
        if (round.selectedOptionId != null) return

        val correct = optionId == round.targetSign.id
        _uiState.update { state ->
            state.copy(
                childScore = state.childScore + 1, // Child earns a point for signing!
                parentScore = state.parentScore + if (correct) 1 else 0,
                roundsPlayed = state.roundsPlayed + 1,
                currentRound = round.copy(
                    selectedOptionId = optionId,
                    isCorrect = correct
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
