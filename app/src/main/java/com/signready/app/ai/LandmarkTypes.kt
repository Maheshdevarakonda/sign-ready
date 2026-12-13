package com.signready.app.ai

data class Point3D(
    val x: Float,
    val y: Float,
    val z: Float = 0f
)

data class FrameLandmarks(
    val hands: List<List<Point3D>>,
    val poseUpper: List<Point3D>?,
    val timestampMs: Long
)

object LandmarkTopology {
    /** Standard 21-landmark MediaPipe hand skeleton bone pairs. */
    val HAND_CONNECTIONS: List<Pair<Int, Int>> = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4,       // Thumb
        0 to 5, 5 to 6, 6 to 7, 7 to 8,       // Index
        0 to 9, 9 to 10, 10 to 11, 11 to 12,  // Middle
        0 to 13, 13 to 14, 14 to 15, 15 to 16,// Ring
        0 to 17, 17 to 18, 18 to 19, 19 to 20,// Pinky
        5 to 9, 9 to 13, 13 to 17             // Palm arch
    )

    /** Upper body pose indices extracted from MediaPipe PoseLandmarker (33 landmarks total). */
    val POSE_UPPER_INDICES: IntArray = intArrayOf(11, 12, 13, 14, 15, 16)

    /** Connections within the 6-element poseUpper slice: [L_SH, R_SH, L_EL, R_EL, L_WR, R_WR]. */
    val POSE_UPPER_CONNECTIONS: List<Pair<Int, Int>> = listOf(
        0 to 1, // Left shoulder to Right shoulder
        0 to 2, // Left shoulder to Left elbow
        2 to 4, // Left elbow to Left wrist
        1 to 3, // Right shoulder to Right elbow
        3 to 5  // Right elbow to Right wrist
    )
}
