package com.signready.app.ai

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class PredictionCandidate(
    val signId: String,
    val confidence: Float
)

data class ClassificationResult(
    val predictedSignId: String?,
    val confidence: Float,
    val isUnsure: Boolean,
    val top3: List<PredictionCandidate>,
    val inferenceLatencyMs: Long,
    val usedStub: Boolean
) {
    val displayLabel: String
        get() = if (isUnsure || predictedSignId == null) "Not sure, try again" else predictedSignId
}

interface SignClassifier {
    val isUsingStub: Boolean
    suspend fun classify(sequence: Array<FloatArray>, targetHintSignId: String? = null): ClassificationResult
    fun close() {}
}

/**
 * Fallback stub classifier used automatically if sign_ready.tflite is absent or unreadable,
 * ensuring UI development and offline testing are never blocked.
 */
class StubSignClassifier(
    private val labels: List<String>
) : SignClassifier {
    override val isUsingStub: Boolean = true

    override suspend fun classify(
        sequence: Array<FloatArray>,
        targetHintSignId: String?
    ): ClassificationResult {
        val primary = targetHintSignId?.takeIf { it in labels } ?: labels.firstOrNull() ?: "HELLO"
        val others = labels.filter { it != primary }.take(2)
        val top3 = buildList {
            add(PredictionCandidate(primary, 0.82f))
            others.getOrNull(0)?.let { add(PredictionCandidate(it, 0.10f)) }
            others.getOrNull(1)?.let { add(PredictionCandidate(it, 0.05f)) }
        }
        return ClassificationResult(
            predictedSignId = primary,
            confidence = 0.82f,
            isUnsure = false,
            top3 = top3,
            inferenceLatencyMs = 4L,
            usedStub = true
        )
    }
}

/**
 * On-device TensorFlow Lite Interpreter classifier running strictly off the main thread.
 * Falls back to StubSignClassifier if model asset is missing.
 */
class TfliteSignClassifier(
    context: Context,
    private val modelAssetName: String = "sign_ready.tflite",
    private val labelsAssetName: String = "labels.txt",
    private val confidenceThreshold: Float = CorrectiveCueEngine.CONFIDENCE_LOW_THRESHOLD
) : SignClassifier {

    private val labels: List<String> = loadLabels(context, labelsAssetName)
    private var interpreter: Interpreter? = null
    private val fallbackStub = StubSignClassifier(labels)

    override val isUsingStub: Boolean
        get() = interpreter == null

    init {
        interpreter = runCatching {
            val buffer = loadModelFile(context, modelAssetName)
            val options = Interpreter.Options().apply {
                setNumThreads(2)
            }
            Interpreter(buffer, options)
        }.getOrNull()
    }

    override suspend fun classify(
        sequence: Array<FloatArray>,
        targetHintSignId: String?
    ): ClassificationResult = withContext(Dispatchers.Default) {
        val tflite = interpreter ?: return@withContext fallbackStub.classify(sequence, targetHintSignId)

        val startMs = SystemClock.elapsedRealtime()
        val seqLen = LandmarkNormalizer.SEQUENCE_LENGTH
        val featDim = LandmarkNormalizer.FEATURES_PER_FRAME

        val inputBuffer = ByteBuffer.allocateDirect(seqLen * featDim * 4)
            .order(ByteOrder.nativeOrder())
        for (t in 0 until seqLen) {
            val frame = sequence.getOrNull(t)
            for (f in 0 until featDim) {
                inputBuffer.putFloat(frame?.getOrNull(f) ?: 0f)
            }
        }
        inputBuffer.rewind()

        val numClasses = labels.size.coerceAtLeast(1)
        val outputArray = Array(1) { FloatArray(numClasses) }

        synchronized(tflite) {
            tflite.run(inputBuffer, outputArray)
        }

        val probs = outputArray[0]
        val candidates = probs.mapIndexed { idx, score ->
            PredictionCandidate(
                signId = labels.getOrElse(idx) { "SIGN_$idx" },
                confidence = score.coerceIn(0f, 1f)
            )
        }.sortedByDescending { it.confidence }

        val best = candidates.firstOrNull()
        val bestConfidence = best?.confidence ?: 0f
        val isUnsure = best == null || bestConfidence < confidenceThreshold
        val latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)

        ClassificationResult(
            predictedSignId = if (isUnsure) null else best?.signId,
            confidence = bestConfidence,
            isUnsure = isUnsure,
            top3 = candidates.take(3),
            inferenceLatencyMs = latencyMs,
            usedStub = false
        )
    }

    override fun close() {
        interpreter?.close()
        interpreter = null
    }

    companion object {
        private fun loadLabels(context: Context, assetName: String): List<String> {
            return runCatching {
                context.assets.open(assetName).bufferedReader().useLines { lines ->
                    lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
                }
            }.getOrDefault(
                listOf(
                    "HELLO", "THANK_YOU", "YES", "NO", "PLEASE", "SORRY",
                    "HELP", "WATER", "FOOD", "MOTHER", "FATHER", "MORE"
                )
            )
        }

        private fun loadModelFile(context: Context, assetName: String): MappedByteBuffer {
            val afd = context.assets.openFd(assetName)
            FileInputStream(afd.fileDescriptor).use { inputStream ->
                val channel = inputStream.channel
                return channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
            }
        }
    }
}
