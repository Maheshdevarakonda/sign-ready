package com.signready.app.ai

import com.signready.app.data.model.SignItem

/**
 * Generates one clear, actionable corrective cue from landmark telemetry and classifier confidence.
 */
object CorrectiveCueEngine {
    const val MIN_SEQUENCE_FRAMES = 20
    const val LOWER_THIRD_THRESHOLD = 0.667f
    const val CONFIDENCE_LOW_THRESHOLD = 0.60f
    const val CONFIDENCE_HIGH_THRESHOLD = 0.75f

    fun generateCue(
        targetSign: SignItem?,
        validHandFrames: Int,
        maxHandsDetected: Int,
        meanHandCenterY: Float?,
        confidence: Float
    ): String {
        if (validHandFrames <= 0 || maxHandsDetected <= 0) {
            return "Keep your hand inside the frame."
        }
        if (targetSign?.requiresTwoHands == true && maxHandsDetected < 2) {
            return "Use both hands for this sign."
        }
        if (validHandFrames < MIN_SEQUENCE_FRAMES) {
            return "Hold the sign a little longer."
        }
        if (meanHandCenterY != null && meanHandCenterY > LOWER_THIRD_THRESHOLD) {
            return "Raise your hand to chest height."
        }
        if (confidence < CONFIDENCE_LOW_THRESHOLD) {
            return targetSign?.correctiveTip
                ?: "Not sure yet. Keep your hand centered and try again."
        }
        if (confidence <= CONFIDENCE_HIGH_THRESHOLD) {
            return "Almost there. Repeat the sign slowly."
        }
        return "Good. Try it once more for consistency."
    }
}
