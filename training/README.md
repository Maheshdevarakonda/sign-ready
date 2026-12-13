# Sign Ready — Training & TFLite Export Guide

This folder contains the offline landmark-extraction and model-training pipeline for **Sign Ready**.

> **Important:** All 12 sign definitions in `signs.json` and any recorded training videos must be validated by a certified Indian Sign Language (ISL) instructor before production use.

---

## 1. Dataset Layout

Organize recorded clips by `<sign_id>` and `<signer_id>` so evaluation can hold out an entire unseen signer:

```text
training/
  data/
    HELLO/
      signer_01/
        clip_01.mp4
        clip_02.mp4
      signer_02/
        clip_01.mp4
    THANK_YOU/
      signer_01/
        clip_01.mp4
    ...
```

### Recording Tips
- Record in portrait orientation at ~30 fps, 1.5–2.5 seconds per clip.
- Keep the signer's shoulders, elbows, and hands inside the camera frame.
- Include at least **3–5 different signers** so the unseen-signer split tests real generalization across body proportions and camera distances.

---

## 2. Environment Setup

```bash
cd training
python -m venv .venv
source .venv/bin/activate  # Windows: .venv\Scripts\activate
pip install -r requirements.txt
```

*(Note: `mediapipe` wheels currently target Python 3.10–3.12. If you only want to run the synthetic smoke-test and TFLite export on Python 3.13+, `numpy` and `tensorflow` are sufficient.)*

---

## 3. Extract Landmarks & Normalize

```bash
python extract_landmarks.py --data-dir data --signs-json ../signs.json --output artifacts/dataset.npz
```

What this does:
1. Runs MediaPipe Hand Landmarker (up to 2 hands × 21 landmarks) and Pose Landmarker (shoulders, elbows, wrists).
2. Normalizes coordinates relative to shoulder midpoint, wrist position, and shoulder width (`normalization.py`).
3. Uniformly pads or truncates every clip to **45 frames (1.5 seconds at 30 fps)** → shape `(N, 45, 144)`.

---

## 4. Train & Export TFLite

To train on extracted real videos and export directly into the Android app:

```bash
python train.py --dataset artifacts/dataset.npz --signs-json ../signs.json --export-android
```

To run an end-to-end smoke test using synthetic multi-signer sequences:

```bash
python train.py --synthetic --signs-json ../signs.json --export-android
```

Outputs placed in `training/artifacts/` and copied to `app/src/main/assets/`:
- `sign_ready.tflite` — quantized 1D-CNN classifier using pure `TFLITE_BUILTINS` (< 1 MB)
- `labels.txt` — ordered 12 sign IDs matching model output indices
- `normalization.json` — exact normalization & confidence threshold config
- `demo_sequences.json` — sample 45-frame normalized sequences for the camera-denied backup flow
