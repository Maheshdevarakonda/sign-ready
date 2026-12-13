# Sign Ready

**Sign Ready** is an offline, on-device Indian Sign Language (ISL) **practice coach** for hearing parents and deaf children.

- **100% On-Device & Private:** Zero cloud calls, zero accounts, zero analytics, and **`INTERNET` permission explicitly removed** from `AndroidManifest.xml`.
- **Fixed 12-Sign Vocabulary:** `HELLO`, `THANK_YOU`, `YES`, `NO`, `PLEASE`, `SORRY`, `HELP`, `WATER`, `FOOD`, `MOTHER`, `FATHER`, `MORE` (configured in `signs.json` and `app/src/main/assets/signs.json`).
- **Real-Time Pipeline:** CameraX (`30 fps` target) → MediaPipe Hand Landmarker (21 landmarks × 2 hands) & Pose Landmarker (shoulders, elbows, wrists) → shoulder-width/wrist normalization → 45-frame ring buffer (`1.5 s`) → TFLite 1D-CNN sequence classifier → confidence thresholding (`< 0.60` returns `"Not sure, try again"`) → single corrective cue.
- **Resilient Live Demo Features:** Visible Airplane Mode / Offline badge, one-tap **Demo Mode** (preloads 3 sample attempts), graceful unsure retry state, and a **Guided Practice Backup Flow** if camera permission is denied.

> **Disclaimer:** Sign Ready is a focused family **practice coach**, not a full ISL translator or medical/therapeutic tool. All 12 signs in `signs.json` must be validated by a certified ISL instructor before production use.

---

## Project Layout

```text
app/
  src/main/
    AndroidManifest.xml          # Portrait lock, CAMERA only, INTERNET removed
    assets/
      signs.json                 # 12-sign vocabulary config
      sign_ready.tflite          # Quantized 1D-CNN classifier (114.5 KB)
      labels.txt                 # 12 ordered class IDs
      normalization.json         # Shared normalization spec
      demo_sequences.json        # Backup sequences for camera-denied flow
      hand_landmarker.task       # Bundled MediaPipe Hand Landmarker
      pose_landmarker_lite.task  # Bundled MediaPipe Pose Landmarker
    java/com/signready/app/
      ai/                        # Normalizer, RingBuffer, CueEngine, MediaPipe, TFLite, Offline TTS
      data/                      # Room entities, DAO, DB, SignCatalog/Practice/Progress/Settings repos
      ui/                        # Theme, Components, NavGraph, ViewModels, and all 6 Compose screens
training/
  normalization.py               # Identical normalization to LandmarkNormalizer.kt
  extract_landmarks.py           # MediaPipe extraction from training/data/<sign_id>/<signer_id>/*.mp4
  generate_synthetic_data.py     # Multi-signer synthetic dataset generator for pipeline testing
  train.py                       # Signer-independent training & TFLite export
  README.md                      # Recording, training, and export guide
DEMO.md                          # 90-second live demo script
JUDGE_QA.md                      # Answers to core judge questions
```

---

## Build & Run

1. Open the repository in **Android Studio** (JDK 17+, Android SDK 35, minSdk 26) or run Gradle:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
2. Install on a physical Android device (Android 8.0+ / API 26+) for live CameraX + MediaPipe testing, turn on **Airplane Mode**, and follow `DEMO.md`.
