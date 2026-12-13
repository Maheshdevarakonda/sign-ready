# Keep TensorFlow Lite, MediaPipe, and Room classes intact in release builds
-keep class org.tensorflow.lite.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class com.signready.app.data.local.** { *; }
