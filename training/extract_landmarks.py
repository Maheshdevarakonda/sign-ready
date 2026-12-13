"""Extract MediaPipe Hand + Pose landmarks from training/data/<sign_id>/<signer_id>/*.mp4.

Usage:
    python extract_landmarks.py --data-dir data --signs-json ../signs.json --output artifacts/dataset.npz
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import List, Optional, Tuple

import numpy as np

from normalization import (
    NUM_HAND_LANDMARKS,
    NUM_POSE_LANDMARKS,
    POSE_INDICES,
    SEQUENCE_LENGTH,
    normalize_frame,
    pad_or_truncate_sequence,
)


def _load_sign_ids(signs_json_path: Path) -> List[str]:
    payload = json.loads(signs_json_path.read_text(encoding="utf-8"))
    return [entry["id"] for entry in payload["signs"]]


def extract_video_sequence(video_path: Path) -> np.ndarray:
    """Extract normalized 45x144 sequence from a single MP4 clip using MediaPipe."""
    try:
        import cv2
        import mediapipe as mp
    except ImportError as exc:
        raise RuntimeError(
            "opencv-python and mediapipe are required to extract MP4 videos. "
            "Install requirements.txt (on Python 3.10-3.12) or use generate_synthetic_data.py."
        ) from exc

    cap = cv2.VideoCapture(str(video_path))
    if not cap.isOpened():
        raise ValueError(f"Could not open video: {video_path}")

    mp_hands = mp.solutions.hands
    mp_pose = mp.solutions.pose

    frames_out: List[np.ndarray] = []
    with (
        mp_hands.Hands(
            static_image_mode=False,
            max_num_hands=2,
            min_detection_confidence=0.5,
            min_tracking_confidence=0.5,
        ) as hands,
        mp_pose.Pose(
            static_image_mode=False,
            model_complexity=0,
            min_detection_confidence=0.5,
            min_tracking_confidence=0.5,
        ) as pose,
    ):
        while True:
            ok, bgr = cap.read()
            if not ok:
                break
            rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)
            hand_res = hands.process(rgb)
            pose_res = pose.process(rgb)

            hand1: Optional[np.ndarray] = None
            hand2: Optional[np.ndarray] = None
            if hand_res.multi_hand_landmarks:
                extracted = []
                for h_lm in hand_res.multi_hand_landmarks[:2]:
                    pts = np.array([[lm.x, lm.y, lm.z] for lm in h_lm.landmark], dtype=np.float32)
                    if pts.shape == (NUM_HAND_LANDMARKS, 3):
                        extracted.append(pts)
                if len(extracted) >= 1:
                    hand1 = extracted[0]
                if len(extracted) >= 2:
                    hand2 = extracted[1]

            pose_upper: Optional[np.ndarray] = None
            if pose_res.pose_landmarks:
                all_pose = pose_res.pose_landmarks.landmark
                pose_upper = np.array(
                    [[all_pose[idx].x, all_pose[idx].y, all_pose[idx].z] for idx in POSE_INDICES],
                    dtype=np.float32,
                )
                if pose_upper.shape != (NUM_POSE_LANDMARKS, 3):
                    pose_upper = None

            frames_out.append(normalize_frame(hand1, hand2, pose_upper))

    cap.release()
    return pad_or_truncate_sequence(frames_out, SEQUENCE_LENGTH)


def extract_dataset(data_dir: Path, signs_json_path: Path, output_path: Path) -> Tuple[int, int]:
    """Walk data/<sign_id>/<signer_id>/*.mp4 and save compressed dataset.npz."""
    sign_ids = _load_sign_ids(signs_json_path)
    sign_to_idx = {sid: idx for idx, sid in enumerate(sign_ids)}

    sequences: List[np.ndarray] = []
    labels: List[int] = []
    signers: List[str] = []

    for sign_id in sign_ids:
        sign_dir = data_dir / sign_id
        if not sign_dir.exists():
            continue
        for signer_dir in sorted(p for p in sign_dir.iterdir() if p.is_dir()):
            signer_id = signer_dir.name
            for video_file in sorted(signer_dir.glob("*.mp4")):
                seq = extract_video_sequence(video_file)
                sequences.append(seq)
                labels.append(sign_to_idx[sign_id])
                signers.append(signer_id)

    if not sequences:
        raise RuntimeError(
            f"No MP4 clips found under {data_dir}/<sign_id>/<signer_id>/*.mp4."
        )

    output_path.parent.mkdir(parents=True, exist_ok=True)
    np.savez_compressed(
        output_path,
        X=np.stack(sequences, axis=0).astype(np.float32),
        y=np.asarray(labels, dtype=np.int32),
        signers=np.asarray(signers),
        sign_ids=np.asarray(sign_ids),
    )
    return len(sequences), len(set(signers))


def main() -> None:
    parser = argparse.ArgumentParser(description="Extract MediaPipe landmarks from sign videos.")
    parser.add_argument("--data-dir", type=Path, default=Path("data"))
    parser.add_argument("--signs-json", type=Path, default=Path("../signs.json"))
    parser.add_argument("--output", type=Path, default=Path("artifacts/dataset.npz"))
    args = parser.parse_args()

    n_clips, n_signers = extract_dataset(args.data_dir, args.signs_json, args.output)
    print(f"Extracted {n_clips} sequences across {n_signers} signers -> {args.output}")


if __name__ == "__main__":
    main()
