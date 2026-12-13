package com.signready.app

import com.signready.app.ai.CorrectiveCueEngine
import com.signready.app.ai.FrameLandmarks
import com.signready.app.ai.LandmarkNormalizer
import com.signready.app.ai.Point3D
import com.signready.app.ai.SequenceRingBuffer
import com.signready.app.data.local.UserStreak
import com.signready.app.data.model.SignItem
import com.signready.app.data.repository.ProgressRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SignReadyCoreTest {

    private fun sampleHand(offsetX: Float, offsetY: Float, scale: Float): List<Point3D> {
        return List(21) { i ->
            Point3D(
                x = offsetX + (i % 5) * 0.02f * scale,
                y = offsetY - (i / 5) * 0.03f * scale,
                z = 0f
            )
        }
    }

    private fun samplePose(midX: Float, midY: Float, shoulderWidth: Float): List<Point3D> {
        val half = shoulderWidth * 0.5f
        return listOf(
            Point3D(midX + half, midY, 0f),
            Point3D(midX - half, midY, 0f),
            Point3D(midX + half * 1.1f, midY + shoulderWidth * 0.6f, 0f),
            Point3D(midX - half * 1.1f, midY + shoulderWidth * 0.6f, 0f),
            Point3D(midX + half * 0.8f, midY + shoulderWidth, 0f),
            Point3D(midX - half * 0.8f, midY + shoulderWidth, 0f)
        )
    }

    @Test
    fun normalizationIsInvariantToCameraDistanceAndTranslation() {
        val nearFrame = FrameLandmarks(
            hands = listOf(sampleHand(0.45f, 0.35f, scale = 1.0f)),
            poseUpper = samplePose(0.50f, 0.40f, shoulderWidth = 0.30f),
            timestampMs = 100L
        )
        val farFrame = FrameLandmarks(
            hands = listOf(sampleHand(0.55f - 0.05f * 0.5f, 0.45f - 0.05f * 0.5f, scale = 0.5f)),
            poseUpper = samplePose(0.55f, 0.45f, shoulderWidth = 0.15f),
            timestampMs = 200L
        )

        val vNear = LandmarkNormalizer.normalizeFrame(nearFrame)
        val vFar = LandmarkNormalizer.normalizeFrame(farFrame)

        assertEquals(144, vNear.size)
        for (i in vNear.indices) {
            assertEquals("Mismatch at feature $i", vNear[i], vFar[i], 1e-4f)
        }
    }

    @Test
    fun ringBufferCapsAt45FramesAndPadsShortSequences() {
        val buffer = SequenceRingBuffer(45)
        repeat(10) {
            buffer.add(
                FrameLandmarks(
                    hands = listOf(sampleHand(0.5f, 0.4f, 1.0f)),
                    poseUpper = samplePose(0.5f, 0.4f, 0.25f),
                    timestampMs = it.toLong()
                )
            )
        }
        val shortSnap = buffer.snapshot()
        assertEquals(10, shortSnap.totalFramesCaptured)
        assertEquals(10, shortSnap.validHandFrames)
        assertEquals(45, shortSnap.sequence.size)

        repeat(50) {
            buffer.add(
                FrameLandmarks(
                    hands = listOf(sampleHand(0.5f, 0.4f, 1.0f)),
                    poseUpper = samplePose(0.5f, 0.4f, 0.25f),
                    timestampMs = (10 + it).toLong()
                )
            )
        }
        val fullSnap = buffer.snapshot()
        assertEquals(45, fullSnap.totalFramesCaptured)
        assertEquals(45, fullSnap.validHandFrames)
    }

    @Test
    fun correctiveCueRulesMatchSpecification() {
        val oneHandSign = SignItem(
            id = "HELLO",
            displayName = "Hello",
            description = "Wave near forehead",
            correctiveTip = "Keep fingers together",
            isDynamic = true,
            requiresTwoHands = false
        )
        val twoHandSign = SignItem(
            id = "HELP",
            displayName = "Help",
            description = "Fist on open palm",
            correctiveTip = "Lift both hands together",
            isDynamic = true,
            requiresTwoHands = true
        )

        assertEquals(
            "Keep your hand inside the frame.",
            CorrectiveCueEngine.generateCue(oneHandSign, 0, 0, null, 0.9f)
        )
        assertEquals(
            "Use both hands for this sign.",
            CorrectiveCueEngine.generateCue(twoHandSign, 30, 1, 0.5f, 0.85f)
        )
        assertEquals(
            "Hold the sign a little longer.",
            CorrectiveCueEngine.generateCue(oneHandSign, 12, 1, 0.5f, 0.85f)
        )
        assertEquals(
            "Raise your hand to chest height.",
            CorrectiveCueEngine.generateCue(oneHandSign, 35, 1, 0.78f, 0.85f)
        )
        assertEquals(
            "Almost there. Repeat the sign slowly.",
            CorrectiveCueEngine.generateCue(oneHandSign, 35, 1, 0.45f, 0.68f)
        )
        assertEquals(
            "Good. Try it once more for consistency.",
            CorrectiveCueEngine.generateCue(oneHandSign, 35, 1, 0.45f, 0.86f)
        )
        assertTrue(
            CorrectiveCueEngine.generateCue(oneHandSign, 35, 1, 0.45f, 0.40f)
                .contains("Keep fingers together")
        )
    }

    @Test
    fun streakCalculationCountsConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 13)
        val streaks = listOf(
            UserStreak("2026-12-13", 2),
            UserStreak("2026-12-12", 1),
            UserStreak("2026-12-11", 3),
            UserStreak("2026-12-09", 1)
        )
        assertEquals(3, ProgressRepository.computeConsecutiveStreak(streaks, today))
    }
}
