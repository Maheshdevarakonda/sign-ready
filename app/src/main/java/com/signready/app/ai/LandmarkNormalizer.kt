package com.signready.app.ai

import kotlin.math.hypot

/**
 * Normalizes hand and upper-body pose landmarks identically to training/normalization.py.
 *
 * Output layout per frame (144 floats):
 * - Hand 1 (63 floats): wrist relative to shoulder midpoint, fingers relative to wrist, scaled by shoulder width
 * - Hand 2 (63 floats): same, or zeros if only one hand is present
 * - Upper Pose (18 floats): [L_SH, R_SH, L_EL, R_EL, L_WR, R_WR] relative to shoulder midpoint, scaled by shoulder width
 */
object LandmarkNormalizer {
    const val SEQUENCE_LENGTH = 45
    const val NUM_HAND_LANDMARKS = 21
    const val NUM_POSE_LANDMARKS = 6
    const val COORDS_PER_LANDMARK = 3
    const val FEATURES_PER_FRAME = (NUM_HAND_LANDMARKS * 2 + NUM_POSE_LANDMARKS) * COORDS_PER_LANDMARK // 144

    const val MIN_SHOULDER_WIDTH = 0.10f
    const val DEFAULT_SHOULDER_WIDTH = 0.25f
    val DEFAULT_MID_SHOULDER = Point3D(0.5f, 0.4f, 0.0f)

    data class ShoulderFrame(
        val midShoulder: Point3D,
        val shoulderWidth: Float
    )

    fun computeShoulderFrame(poseUpper: List<Point3D>?): ShoulderFrame {
        if (poseUpper == null || poseUpper.size != NUM_POSE_LANDMARKS) {
            return ShoulderFrame(DEFAULT_MID_SHOULDER, DEFAULT_SHOULDER_WIDTH)
        }
        val leftShoulder = poseUpper[0]
        val rightShoulder = poseUpper[1]
        val allZero = (leftShoulder.x == 0f && leftShoulder.y == 0f && leftShoulder.z == 0f) &&
            (rightShoulder.x == 0f && rightShoulder.y == 0f && rightShoulder.z == 0f)
        if (allZero) {
            return ShoulderFrame(DEFAULT_MID_SHOULDER, DEFAULT_SHOULDER_WIDTH)
        }

        val mid = Point3D(
            x = (leftShoulder.x + rightShoulder.x) * 0.5f,
            y = (leftShoulder.y + rightShoulder.y) * 0.5f,
            z = (leftShoulder.z + rightShoulder.z) * 0.5f
        )
        val width = hypot(
            (rightShoulder.x - leftShoulder.x).toDouble(),
            (rightShoulder.y - leftShoulder.y).toDouble()
        ).toFloat().coerceAtLeast(MIN_SHOULDER_WIDTH)

        return ShoulderFrame(mid, width)
    }

    fun normalizeFrame(frame: FrameLandmarks): FloatArray {
        val output = FloatArray(FEATURES_PER_FRAME)
        val (midShoulder, shoulderWidth) = computeShoulderFrame(frame.poseUpper)

        writeNormalizedHand(
            hand = frame.hands.getOrNull(0),
            midShoulder = midShoulder,
            shoulderWidth = shoulderWidth,
            out = output,
            offset = 0
        )
        writeNormalizedHand(
            hand = frame.hands.getOrNull(1),
            midShoulder = midShoulder,
            shoulderWidth = shoulderWidth,
            out = output,
            offset = NUM_HAND_LANDMARKS * COORDS_PER_LANDMARK
        )

        val poseOffset = NUM_HAND_LANDMARKS * 2 * COORDS_PER_LANDMARK
        val pose = frame.poseUpper
        if (pose != null && pose.size == NUM_POSE_LANDMARKS) {
            val isZero = pose.all { it.x == 0f && it.y == 0f && it.z == 0f }
            if (!isZero) {
                for (i in 0 until NUM_POSE_LANDMARKS) {
                    val p = pose[i]
                    val base = poseOffset + i * COORDS_PER_LANDMARK
                    output[base] = (p.x - midShoulder.x) / shoulderWidth
                    output[base + 1] = (p.y - midShoulder.y) / shoulderWidth
                    output[base + 2] = (p.z - midShoulder.z) / shoulderWidth
                }
            }
        }

        return output
    }

    private fun writeNormalizedHand(
        hand: List<Point3D>?,
        midShoulder: Point3D,
        shoulderWidth: Float,
        out: FloatArray,
        offset: Int
    ) {
        if (hand == null || hand.size != NUM_HAND_LANDMARKS) return
        if (hand.all { it.x == 0f && it.y == 0f && it.z == 0f }) return

        val wrist = hand[0]
        out[offset] = (wrist.x - midShoulder.x) / shoulderWidth
        out[offset + 1] = (wrist.y - midShoulder.y) / shoulderWidth
        out[offset + 2] = (wrist.z - midShoulder.z) / shoulderWidth

        for (i in 1 until NUM_HAND_LANDMARKS) {
            val pt = hand[i]
            val base = offset + i * COORDS_PER_LANDMARK
            out[base] = (pt.x - wrist.x) / shoulderWidth
            out[base + 1] = (pt.y - wrist.y) / shoulderWidth
            out[base + 2] = (pt.z - wrist.z) / shoulderWidth
        }
    }

    fun padOrTruncateSequence(
        frames: List<FloatArray>,
        targetLength: Int = SEQUENCE_LENGTH
    ): Array<FloatArray> {
        if (frames.isEmpty()) {
            return Array(targetLength) { FloatArray(FEATURES_PER_FRAME) }
        }
        if (frames.size == targetLength) {
            return Array(targetLength) { i -> frames[i].copyOf() }
        }
        if (frames.size > targetLength) {
            return Array(targetLength) { i ->
                val srcIdx = ((i.toFloat() / (targetLength - 1)) * (frames.size - 1)).toInt()
                    .coerceIn(0, frames.size - 1)
                frames[srcIdx].copyOf()
            }
        }
        return Array(targetLength) { i ->
            if (i < frames.size) frames[i].copyOf() else FloatArray(FEATURES_PER_FRAME)
        }
    }
}
