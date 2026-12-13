package com.signready.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

/**
 * Runs on-device MediaPipe Hand Landmarker (21 landmarks, up to 2 hands) and
 * Pose Landmarker (shoulders, elbows, wrists) synchronously on CameraX analyzer frames.
 *
 * All frames stay strictly in RAM and are discarded immediately after landmark extraction.
 */
class MediaPipeLandmarkEngine(context: Context) {

    private var handLandmarker: HandLandmarker? = null
    private var poseLandmarker: PoseLandmarker? = null

    val isHandDetectorReady: Boolean
        get() = handLandmarker != null

    val isPoseDetectorReady: Boolean
        get() = poseLandmarker != null

    init {
        handLandmarker = runCatching {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(HAND_MODEL_ASSET)
                .setDelegate(Delegate.CPU)
                .build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(2)
                .setMinHandDetectionConfidence(0.45f)
                .setMinHandPresenceConfidence(0.45f)
                .setMinTrackingConfidence(0.45f)
                .build()
            HandLandmarker.createFromOptions(context, options)
        }.getOrNull()

        poseLandmarker = runCatching {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(POSE_MODEL_ASSET)
                .setDelegate(Delegate.CPU)
                .build()
            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.45f)
                .setMinPosePresenceConfidence(0.45f)
                .setMinTrackingConfidence(0.45f)
                .build()
            PoseLandmarker.createFromOptions(context, options)
        }.getOrNull()
    }

    fun detect(imageProxy: ImageProxy, mirrorHorizontally: Boolean): FrameLandmarks {
        val timestampMs = System.currentTimeMillis()
        val handDetector = handLandmarker
        if (handDetector == null) {
            return FrameLandmarks(hands = emptyList(), poseUpper = null, timestampMs = timestampMs)
        }

        val uprightBitmap = imageProxyToUprightBitmap(imageProxy, mirrorHorizontally)
        val mpImage = BitmapImageBuilder(uprightBitmap).build()

        val handResult = runCatching { handDetector.detect(mpImage) }.getOrNull()
        val hands = handResult?.landmarks()?.take(2)?.map { lmList ->
            lmList.map { lm -> Point3D(lm.x(), lm.y(), lm.z()) }
        } ?: emptyList()

        val poseResult = poseLandmarker?.let { detector ->
            runCatching { detector.detect(mpImage) }.getOrNull()
        }
        val poseUpper = poseResult?.landmarks()?.firstOrNull()?.let { fullPose ->
            if (fullPose.size > 16) {
                LandmarkTopology.POSE_UPPER_INDICES.map { idx ->
                    val lm = fullPose[idx]
                    Point3D(lm.x(), lm.y(), lm.z())
                }
            } else {
                null
            }
        }

        uprightBitmap.recycle()
        return FrameLandmarks(
            hands = hands,
            poseUpper = poseUpper,
            timestampMs = timestampMs
        )
    }

    fun close() {
        runCatching { handLandmarker?.close() }
        runCatching { poseLandmarker?.close() }
        handLandmarker = null
        poseLandmarker = null
    }

    private fun imageProxyToUprightBitmap(imageProxy: ImageProxy, mirrorHorizontally: Boolean): Bitmap {
        val rawBitmap = imageProxy.toBitmap()
        val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
        if (rotation == 0f && !mirrorHorizontally) {
            return rawBitmap
        }
        val matrix = Matrix().apply {
            if (rotation != 0f) {
                postRotate(rotation)
            }
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }
        val rotated = Bitmap.createBitmap(
            rawBitmap,
            0,
            0,
            rawBitmap.width,
            rawBitmap.height,
            matrix,
            true
        )
        if (rotated !== rawBitmap) {
            rawBitmap.recycle()
        }
        return rotated
    }

    companion object {
        const val HAND_MODEL_ASSET = "hand_landmarker.task"
        const val POSE_MODEL_ASSET = "pose_landmarker_lite.task"
    }
}
