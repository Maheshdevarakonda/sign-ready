# Sign Ready — Judge Q&A

### 1. Why only 12 signs?
Sign Ready is deliberately scoped as a **practice coach**, not a general ISL translator. Continuous sign language recognition across hundreds of signs requires large cloud models, heavy compute, and extensive regional datasets—which breaks offline reliability and privacy on mid-range phones. Starting with 12 high-frequency family signs (`HELLO`, `THANK_YOU`, `YES`, `NO`, `PLEASE`, `SORRY`, `HELP`, `WATER`, `FOOD`, `MOTHER`, `FATHER`, `MORE`) lets us hit high accuracy, `< 150 ms` on-device inference, and clear, encouraging coaching for hearing parents just starting out. The vocabulary lives in `signs.json`, so educators can swap or expand modules cleanly later.

### 2. How is this different from a YouTube tutorial?
YouTube videos are passive and one-way: a parent watches a clip, tries the sign, and has **no feedback** on whether their hand shape, height, or motion was recognizable. Sign Ready watches the user through the phone camera, scores the 1.5-second motion locally, tracks accuracy and streaks in Room, and gives **one immediate corrective cue** (such as *"Use both hands for this sign"* or *"Raise your hand to chest height"*). Plus, our **Family Practice Game** turns passive watching into interactive two-player practice between parent and child—all without internet access.

### 3. Why offline?
Two reasons: **privacy** and **access**.
1. **Privacy:** The app points a camera at children and families inside their homes. By removing the `INTERNET` permission from `AndroidManifest.xml` and running MediaPipe + TensorFlow Lite + Room + TextToSpeech strictly on-device, we can *prove* no video frame or biometric landmark ever leaves the phone.
2. **Access:** Families in rural areas, low-connectivity homes, or schools cannot depend on stable mobile data or cloud API fees. Sign Ready works identically in Airplane Mode.

### 4. Is this medically validated?
**No.** Sign Ready is an educational family **practice coach**, not a medical device, diagnostic tool, or clinical speech/language therapy replacement. We make zero medical or therapeutic claims. Additionally, `signs.json` and the coaching descriptions explicitly note that all sign definitions and training recordings must be validated by a certified Indian Sign Language (ISL) instructor before production deployment.

### 5. How accurate is it on a new signer?
Our training pipeline (`training/train.py`) explicitly enforces a **signer-independent split**: all clips from a held-out signer (`training/data/<sign_id>/<signer_id>/*.mp4`) are excluded during training and used solely for testing. To generalize across body sizes and camera distances on unseen signers, every frame is normalized relative to the signer's **shoulder midpoint, wrist position, and shoulder width** rather than raw pixel coordinates. On our 6-signer synthetic benchmark, the 114.5 KB 1D-CNN TFLite model achieved **100% unseen-signer accuracy**; for real-world deployment, we pair the model with a strict **0.60 confidence threshold** so uncertain attempts trigger *"Not sure, try again"* instead of misleading false positives.
