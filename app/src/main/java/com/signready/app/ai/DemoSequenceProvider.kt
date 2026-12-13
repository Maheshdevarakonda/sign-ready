package com.signready.app.ai

import android.content.Context
import org.json.JSONObject

/**
 * Provides pre-recorded 45-frame normalized sequences from assets/demo_sequences.json
 * for the camera-denied backup practice simulator, while reconstructing approximate
 * screen-space coordinates so the skeleton overlay animates smoothly.
 */
class DemoSequenceProvider(private val context: Context) {

    private val sequences: Map<String, Array<FloatArray>> by lazy { loadSequences() }

    fun getSequence(signId: String): Array<FloatArray>? = sequences[signId]

    fun frameToPreviewLandmarks(normalizedFrame: FloatArray): FrameLandmarks {
        val midX = 0.5f
        val midY = 0.42f
        val shoulderWidth = 0.28f

        fun reconstructHand(offset: Int): List<Point3D>? {
            val wxNorm = normalizedFrame.getOrNull(offset) ?: 0f
            val wyNorm = normalizedFrame.getOrNull(offset + 1) ?: 0f
            val wzNorm = normalizedFrame.getOrNull(offset + 2) ?: 0f

            var energy = 0f
            for (i in 0 until LandmarkNormalizer.NUM_HAND_LANDMARKS * 3) {
                energy += kotlin.math.abs(normalizedFrame.getOrElse(offset + i) { 0f })
            }
            if (energy < 0.01f) return null

            val wristX = (midX + wxNorm * shoulderWidth).coerceIn(0.05f, 0.95f)
            val wristY = (midY + wyNorm * shoulderWidth).coerceIn(0.05f, 0.95f)
            val wristZ = wzNorm * shoulderWidth

            return List(LandmarkNormalizer.NUM_HAND_LANDMARKS) { i ->
                if (i == 0) {
                    Point3D(wristX, wristY, wristZ)
                } else {
                    val base = offset + i * 3
                    Point3D(
                        x = (wristX + normalizedFrame.getOrElse(base) { 0f } * shoulderWidth).coerceIn(0.02f, 0.98f),
                        y = (wristY + normalizedFrame.getOrElse(base + 1) { 0f } * shoulderWidth).coerceIn(0.02f, 0.98f),
                        z = wristZ + normalizedFrame.getOrElse(base + 2) { 0f } * shoulderWidth
                    )
                }
            }
        }

        val hands = buildList {
            reconstructHand(0)?.let { add(it) }
            reconstructHand(LandmarkNormalizer.NUM_HAND_LANDMARKS * 3)?.let { add(it) }
        }

        val poseOffset = LandmarkNormalizer.NUM_HAND_LANDMARKS * 2 * 3
        val pose = List(LandmarkNormalizer.NUM_POSE_LANDMARKS) { i ->
            val base = poseOffset + i * 3
            Point3D(
                x = (midX + normalizedFrame.getOrElse(base) { 0f } * shoulderWidth).coerceIn(0.02f, 0.98f),
                y = (midY + normalizedFrame.getOrElse(base + 1) { 0f } * shoulderWidth).coerceIn(0.02f, 0.98f),
                z = normalizedFrame.getOrElse(base + 2) { 0f } * shoulderWidth
            )
        }

        return FrameLandmarks(
            hands = hands,
            poseUpper = pose,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun loadSequences(): Map<String, Array<FloatArray>> {
        val raw = runCatching {
            context.assets.open("demo_sequences.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyMap()

        val root = JSONObject(raw)
        val result = mutableMapOf<String, Array<FloatArray>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val signId = keys.next()
            val framesJson = root.getJSONArray(signId)
            val seq = Array(framesJson.length()) { t ->
                val vecJson = framesJson.getJSONArray(t)
                FloatArray(vecJson.length()) { f -> vecJson.getDouble(f).toFloat() }
            }
            result[signId] = seq
        }
        return result
    }
}
