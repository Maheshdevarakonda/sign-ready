package com.signready.app.ai

/**
 * Thread-safe 45-frame (1.5 seconds at 30 fps) ring buffer storing normalized landmark vectors
 * alongside lightweight frame quality metadata used by the corrective cue rules.
 */
class SequenceRingBuffer(private val capacity: Int = LandmarkNormalizer.SEQUENCE_LENGTH) {

    data class Snapshot(
        val sequence: Array<FloatArray>,
        val totalFramesCaptured: Int,
        val validHandFrames: Int,
        val maxHandsDetected: Int,
        val meanHandCenterY: Float?
    )

    private data class BufferedFrame(
        val features: FloatArray,
        val handCount: Int,
        val meanHandY: Float?
    )

    private val ring = arrayOfNulls<BufferedFrame>(capacity)
    private var head = 0
    private var count = 0

    @Synchronized
    fun add(frame: FrameLandmarks) {
        val features = LandmarkNormalizer.normalizeFrame(frame)
        val handCount = frame.hands.size
        val meanY = if (frame.hands.isNotEmpty()) {
            val allPts = frame.hands.flatten()
            if (allPts.isNotEmpty()) allPts.map { it.y }.average().toFloat() else null
        } else {
            null
        }
        ring[head] = BufferedFrame(features = features, handCount = handCount, meanHandY = meanY)
        head = (head + 1) % capacity
        if (count < capacity) count++
    }

    @Synchronized
    fun addPreNormalized(features: FloatArray, handCount: Int = 1, meanHandY: Float = 0.45f) {
        ring[head] = BufferedFrame(features = features.copyOf(), handCount = handCount, meanHandY = meanHandY)
        head = (head + 1) % capacity
        if (count < capacity) count++
    }

    @Synchronized
    fun size(): Int = count

    @Synchronized
    fun clear() {
        ring.fill(null)
        head = 0
        count = 0
    }

    @Synchronized
    fun snapshot(): Snapshot {
        if (count == 0) {
            return Snapshot(
                sequence = LandmarkNormalizer.padOrTruncateSequence(emptyList(), capacity),
                totalFramesCaptured = 0,
                validHandFrames = 0,
                maxHandsDetected = 0,
                meanHandCenterY = null
            )
        }

        val ordered = ArrayList<BufferedFrame>(count)
        val start = if (count < capacity) 0 else head
        for (i in 0 until count) {
            val idx = (start + i) % capacity
            ring[idx]?.let { ordered.add(it) }
        }

        val validHandFrames = ordered.count { it.handCount > 0 }
        val maxHands = ordered.maxOfOrNull { it.handCount } ?: 0
        val yValues = ordered.mapNotNull { it.meanHandY }
        val meanY = if (yValues.isNotEmpty()) yValues.average().toFloat() else null

        val padded = LandmarkNormalizer.padOrTruncateSequence(
            frames = ordered.map { it.features },
            targetLength = capacity
        )
        return Snapshot(
            sequence = padded,
            totalFramesCaptured = count,
            validHandFrames = validHandFrames,
            maxHandsDetected = maxHands,
            meanHandCenterY = meanY
        )
    }
}
