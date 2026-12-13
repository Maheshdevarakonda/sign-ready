package com.signready.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.signready.app.SignReadyApplication
import com.signready.app.ai.ClassificationResult
import com.signready.app.ai.CorrectiveCueEngine
import com.signready.app.ai.DemoSequenceProvider
import com.signready.app.ai.FrameLandmarks
import com.signready.app.ai.LandmarkNormalizer
import com.signready.app.ai.OfflineTextToSpeech
import com.signready.app.ai.SequenceRingBuffer
import com.signready.app.ai.SignClassifier
import com.signready.app.ai.TfliteSignClassifier
import com.signready.app.data.model.SignItem
import com.signready.app.util.OfflineStatus
import com.signready.app.util.OfflineStatusChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PracticeOutcome(
    val targetSign: SignItem,
    val predictedSign: SignItem?,
    val isUnsure: Boolean,
    val isMatch: Boolean,
    val confidence: Float,
    val correctiveCue: String,
    val top3: List<Pair<SignItem, Float>>,
    val durationMs: Long,
    val validHandFrames: Int,
    val inferenceLatencyMs: Long
)

data class PracticeUiState(
    val signs: List<SignItem> = emptyList(),
    val targetSign: SignItem? = null,
    val isCapturing: Boolean = false,
    val captureProgress: Float = 0f,
    val liveLandmarks: FrameLandmarks? = null,
    val handsDetectedNow: Int = 0,
    val outcome: PracticeOutcome? = null,
    val isClassifying: Boolean = false,
    val isSimulatorRunning: Boolean = false,
    val isUsingStubModel: Boolean = false,
    val offlineStatus: OfflineStatus = OfflineStatus(isAirplaneModeOn = false, hasInternetPermission = false),
    val demoLoadedMessage: String? = null
)

class PracticeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SignReadyApplication
    private val catalog = app.signCatalogRepository
    private val practiceRepository = app.practiceRepository
    private val progressRepository = app.progressRepository
    private val settingsRepository = app.settingsRepository

    private val classifier: SignClassifier = TfliteSignClassifier(application)
    private val demoSequenceProvider = DemoSequenceProvider(application)
    private val ringBuffer = SequenceRingBuffer(LandmarkNormalizer.SEQUENCE_LENGTH)
    private val tts = OfflineTextToSpeech(application)

    private var captureTimerJob: Job? = null
    private var simulatorJob: Job? = null
    private var captureStartTimeMs: Long = 0L

    val settings = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = settingsRepository.settings.value
    )

    private val _uiState = MutableStateFlow(
        PracticeUiState(
            signs = catalog.signs,
            targetSign = catalog.signs.firstOrNull(),
            isUsingStubModel = classifier.isUsingStub,
            offlineStatus = OfflineStatusChecker.check(application)
        )
    )
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    fun refreshOfflineStatus() {
        _uiState.update {
            it.copy(offlineStatus = OfflineStatusChecker.check(getApplication()))
        }
    }

    fun selectSign(signId: String) {
        val sign = catalog.getSignById(signId) ?: return
        cancelActiveJobs()
        ringBuffer.clear()
        _uiState.update {
            it.copy(
                targetSign = sign,
                isCapturing = false,
                captureProgress = 0f,
                outcome = null,
                isClassifying = false,
                isSimulatorRunning = false
            )
        }
    }

    fun nextSign() {
        val currentId = _uiState.value.targetSign?.id ?: return
        val next = catalog.getNextSign(currentId)
        selectSign(next.id)
    }

    fun startCapture() {
        if (_uiState.value.isCapturing || _uiState.value.isClassifying) return
        cancelActiveJobs()
        ringBuffer.clear()
        captureStartTimeMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                isCapturing = true,
                captureProgress = 0f,
                outcome = null,
                isSimulatorRunning = false
            )
        }

        captureTimerJob = viewModelScope.launch {
            val totalMs = 1500L
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs && _uiState.value.isCapturing) {
                delay(stepMs)
                elapsed += stepMs
                val timeRatio = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                val frameRatio = (ringBuffer.size().toFloat() / LandmarkNormalizer.SEQUENCE_LENGTH).coerceIn(0f, 1f)
                _uiState.update {
                    it.copy(captureProgress = maxOf(timeRatio, frameRatio))
                }
                if (ringBuffer.size() >= LandmarkNormalizer.SEQUENCE_LENGTH) {
                    break
                }
            }
            if (_uiState.value.isCapturing) {
                finishCapture()
            }
        }
    }

    fun onCameraLandmarks(landmarks: FrameLandmarks) {
        _uiState.update {
            it.copy(
                liveLandmarks = landmarks,
                handsDetectedNow = landmarks.hands.size
            )
        }
        if (_uiState.value.isCapturing && !_uiState.value.isSimulatorRunning) {
            ringBuffer.add(landmarks)
            if (ringBuffer.size() >= LandmarkNormalizer.SEQUENCE_LENGTH) {
                finishCapture()
            }
        }
    }

    /**
     * Guided backup practice flow when camera permission is denied or unavailable.
     * Replays a 45-frame normalized sequence through the real on-device classifier and cue engine.
     */
    fun runBackupPracticeSimulation(simulateUnsure: Boolean = false) {
        val target = _uiState.value.targetSign ?: return
        if (_uiState.value.isCapturing || _uiState.value.isClassifying) return

        cancelActiveJobs()
        ringBuffer.clear()
        captureStartTimeMs = System.currentTimeMillis()

        val sourceSequence = if (simulateUnsure) {
            Array(LandmarkNormalizer.SEQUENCE_LENGTH) {
                FloatArray(LandmarkNormalizer.FEATURES_PER_FRAME) { 0f }
            }
        } else {
            demoSequenceProvider.getSequence(target.id)
                ?: Array(LandmarkNormalizer.SEQUENCE_LENGTH) {
                    FloatArray(LandmarkNormalizer.FEATURES_PER_FRAME)
                }
        }

        _uiState.update {
            it.copy(
                isCapturing = true,
                isSimulatorRunning = true,
                captureProgress = 0f,
                outcome = null
            )
        }

        simulatorJob = viewModelScope.launch {
            val totalFrames = LandmarkNormalizer.SEQUENCE_LENGTH
            for (i in 0 until totalFrames) {
                val vec = sourceSequence[i]
                val preview = if (simulateUnsure) {
                    FrameLandmarks(emptyList(), null, System.currentTimeMillis())
                } else {
                    demoSequenceProvider.frameToPreviewLandmarks(vec)
                }
                val handCount = if (simulateUnsure) 0 else preview.hands.size.coerceAtLeast(1)
                ringBuffer.addPreNormalized(
                    features = vec,
                    handCount = handCount,
                    meanHandY = 0.45f
                )
                _uiState.update {
                    it.copy(
                        liveLandmarks = preview,
                        handsDetectedNow = preview.hands.size,
                        captureProgress = (i + 1).toFloat() / totalFrames
                    )
                }
                delay(33L)
            }
            finishCapture()
        }
    }

    fun retryCurrentSign() {
        cancelActiveJobs()
        ringBuffer.clear()
        _uiState.update {
            it.copy(
                isCapturing = false,
                captureProgress = 0f,
                outcome = null,
                isClassifying = false,
                isSimulatorRunning = false
            )
        }
    }

    fun activateDemoMode() {
        viewModelScope.launch {
            progressRepository.preloadDemoAttempts()
            _uiState.update {
                it.copy(demoLoadedMessage = "Loaded 3 sample attempts for Hello, Thank You, and Water.")
            }
        }
    }

    fun clearDemoMessage() {
        _uiState.update { it.copy(demoLoadedMessage = null) }
    }

    private fun finishCapture() {
        captureTimerJob?.cancel()
        captureTimerJob = null

        val target = _uiState.value.targetSign ?: return
        val snapshot = ringBuffer.snapshot()
        val durationMs = (System.currentTimeMillis() - captureStartTimeMs).coerceAtLeast(500L)

        _uiState.update {
            it.copy(
                isCapturing = false,
                isSimulatorRunning = false,
                captureProgress = 1f,
                isClassifying = true
            )
        }

        viewModelScope.launch {
            val rawResult: ClassificationResult = if (snapshot.validHandFrames == 0) {
                ClassificationResult(
                    predictedSignId = null,
                    confidence = 0f,
                    isUnsure = true,
                    top3 = emptyList(),
                    inferenceLatencyMs = 1L,
                    usedStub = classifier.isUsingStub
                )
            } else {
                classifier.classify(snapshot.sequence, targetHintSignId = target.id)
            }

            // Treat low valid hand count (< 20 frames) as unsure so we never show a false positive
            val isUnsure = rawResult.isUnsure ||
                snapshot.validHandFrames < CorrectiveCueEngine.MIN_SEQUENCE_FRAMES

            val predictedItem = if (isUnsure) {
                null
            } else {
                rawResult.predictedSignId?.let { catalog.getSignById(it) }
            }

            val cue = CorrectiveCueEngine.generateCue(
                targetSign = target,
                validHandFrames = snapshot.validHandFrames,
                maxHandsDetected = snapshot.maxHandsDetected,
                meanHandCenterY = snapshot.meanHandCenterY,
                confidence = rawResult.confidence
            )

            val top3Items = rawResult.top3.mapNotNull { cand ->
                catalog.getSignById(cand.signId)?.let { item -> item to cand.confidence }
            }

            val isMatch = !isUnsure && predictedItem?.id == target.id

            // Record practice session locally in Room when hands were visible
            if (snapshot.validHandFrames >= CorrectiveCueEngine.MIN_SEQUENCE_FRAMES) {
                val recordedAccuracy = if (isUnsure) {
                    rawResult.confidence.coerceAtMost(0.55f)
                } else if (isMatch) {
                    rawResult.confidence
                } else {
                    (rawResult.confidence * 0.5f).coerceAtMost(0.49f)
                }
                practiceRepository.recordPracticeAttempt(
                    signId = target.id,
                    accuracy = recordedAccuracy,
                    durationMs = durationMs
                )
            }

            val outcome = PracticeOutcome(
                targetSign = target,
                predictedSign = predictedItem,
                isUnsure = isUnsure,
                isMatch = isMatch,
                confidence = rawResult.confidence,
                correctiveCue = cue,
                top3 = top3Items,
                durationMs = durationMs,
                validHandFrames = snapshot.validHandFrames,
                inferenceLatencyMs = rawResult.inferenceLatencyMs
            )

            _uiState.update {
                it.copy(
                    isClassifying = false,
                    outcome = outcome
                )
            }

            if (settingsRepository.settings.value.voiceFeedbackEnabled) {
                val spoken = when {
                    isUnsure -> "Not sure, try again. $cue"
                    isMatch -> "${target.displayName}, ${(rawResult.confidence * 100).toInt()} percent. $cue"
                    else -> "Looks like ${predictedItem?.displayName ?: "another sign"}. $cue"
                }
                tts.speak(spoken)
            }
        }
    }

    private fun cancelActiveJobs() {
        captureTimerJob?.cancel()
        captureTimerJob = null
        simulatorJob?.cancel()
        simulatorJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelActiveJobs()
        classifier.close()
        tts.shutdown()
    }
}
