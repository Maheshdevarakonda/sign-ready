package com.signready.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.signready.app.ai.FrameLandmarks
import com.signready.app.ai.LandmarkTopology

/**
 * Draws detected hand skeletons (21 points per hand) and subtle upper-body pose guide lines
 * on top of the CameraX preview or guided backup simulator.
 */
@Composable
fun LandmarkOverlay(
    landmarks: FrameLandmarks?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (landmarks == null) return@Canvas

        // Draw subtle shoulder/elbow/wrist reference lines
        val pose = landmarks.poseUpper
        if (pose != null && pose.size >= 6) {
            for ((startIdx, endIdx) in LandmarkTopology.POSE_UPPER_CONNECTIONS) {
                val p1 = pose[startIdx]
                val p2 = pose[endIdx]
                if ((p1.x != 0f || p1.y != 0f) && (p2.x != 0f || p2.y != 0f)) {
                    drawLine(
                        color = Color(0x9938BDF8),
                        start = Offset(p1.x * size.width, p1.y * size.height),
                        end = Offset(p2.x * size.width, p2.y * size.height),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            for (pt in pose) {
                if (pt.x != 0f || pt.y != 0f) {
                    drawCircle(
                        color = Color(0xCC38BDF8),
                        radius = 7f,
                        center = Offset(pt.x * size.width, pt.y * size.height)
                    )
                }
            }
        }

        // Draw each detected hand with high-contrast bones and fingertip highlights
        val handPalette = listOf(Color(0xFF2DD4BF), Color(0xFFFBBF24))
        landmarks.hands.forEachIndexed { handIdx, hand ->
            val lineColor = handPalette.getOrElse(handIdx) { Color(0xFF2DD4BF) }
            if (hand.size >= 21) {
                for ((startIdx, endIdx) in LandmarkTopology.HAND_CONNECTIONS) {
                    val a = hand[startIdx]
                    val b = hand[endIdx]
                    drawLine(
                        color = lineColor,
                        start = Offset(a.x * size.width, a.y * size.height),
                        end = Offset(b.x * size.width, b.y * size.height),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                }
                hand.forEachIndexed { idx, pt ->
                    val isTip = idx == 4 || idx == 8 || idx == 12 || idx == 16 || idx == 20
                    drawCircle(
                        color = Color.White,
                        radius = if (isTip) 11f else 8f,
                        center = Offset(pt.x * size.width, pt.y * size.height)
                    )
                    drawCircle(
                        color = if (isTip) Color(0xFF0B5D5B) else lineColor,
                        radius = if (isTip) 7f else 5f,
                        center = Offset(pt.x * size.width, pt.y * size.height)
                    )
                }
            }
        }
    }
}
