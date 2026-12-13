"""Landmark normalization shared identically between Python training and Android inference.

Feature layout per frame (144 floats total):
- Hand 1 (21 landmarks * 3 coords = 63 floats):
    - index 0 (wrist): (hand1[0] - mid_shoulder) / shoulder_width
    - indices 1..20:   (hand1[i] - hand1[0]) / shoulder_width
- Hand 2 (21 landmarks * 3 coords = 63 floats, zeros if absent):
    - index 0 (wrist): (hand2[0] - mid_shoulder) / shoulder_width
    - indices 1..20:   (hand2[i] - hand2[0]) / shoulder_width
- Pose upper body (6 landmarks * 3 coords = 18 floats):
    - [L_SHOULDER(11), R_SHOULDER(12), L_ELBOW(13), R_ELBOW(14), L_WRIST(15), R_WRIST(16)]
    - each normalized as (pose[j] - mid_shoulder) / shoulder_width
"""

from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Iterable, Optional, Sequence

import numpy as np

SEQUENCE_LENGTH = 45
NUM_HAND_LANDMARKS = 21
NUM_POSE_LANDMARKS = 6
COORDS_PER_LANDMARK = 3
FEATURES_PER_FRAME = (NUM_HAND_LANDMARKS * 2 + NUM_POSE_LANDMARKS) * COORDS_PER_LANDMARK  # 144

MIN_SHOULDER_WIDTH = 0.10
DEFAULT_SHOULDER_WIDTH = 0.25
DEFAULT_MID_SHOULDER = (0.5, 0.4, 0.0)

# MediaPipe Pose indices for upper-body reference
POSE_INDICES = (11, 12, 13, 14, 15, 16)


def compute_shoulder_frame(pose_upper: Optional[np.ndarray]) -> tuple[np.ndarray, float]:
    """Return (mid_shoulder [3], shoulder_width) from 6x3 upper-body pose landmarks."""
    if pose_upper is None or pose_upper.shape != (NUM_POSE_LANDMARKS, 3):
        return np.array(DEFAULT_MID_SHOULDER, dtype=np.float32), DEFAULT_SHOULDER_WIDTH

    left_shoulder = pose_upper[0]
    right_shoulder = pose_upper[1]
    if np.allclose(left_shoulder, 0.0) and np.allclose(right_shoulder, 0.0):
        return np.array(DEFAULT_MID_SHOULDER, dtype=np.float32), DEFAULT_SHOULDER_WIDTH

    mid = 0.5 * (left_shoulder + right_shoulder)
    dx = float(right_shoulder[0] - left_shoulder[0])
    dy = float(right_shoulder[1] - left_shoulder[1])
    width = max(math.hypot(dx, dy), MIN_SHOULDER_WIDTH)
    return mid.astype(np.float32), float(width)


def normalize_hand(
    hand_landmarks: Optional[np.ndarray],
    mid_shoulder: np.ndarray,
    shoulder_width: float,
) -> np.ndarray:
    """Normalize 21x3 hand landmarks relative to wrist and shoulder width."""
    out = np.zeros((NUM_HAND_LANDMARKS, 3), dtype=np.float32)
    if hand_landmarks is None or hand_landmarks.shape != (NUM_HAND_LANDMARKS, 3):
        return out
    if np.allclose(hand_landmarks, 0.0):
        return out

    wrist = hand_landmarks[0]
    out[0] = (wrist - mid_shoulder) / shoulder_width
    out[1:] = (hand_landmarks[1:] - wrist) / shoulder_width
    return out


def normalize_frame(
    hand1: Optional[np.ndarray],
    hand2: Optional[np.ndarray],
    pose_upper: Optional[np.ndarray],
) -> np.ndarray:
    """Normalize one frame into a 144-dim float32 vector."""
    mid_shoulder, shoulder_width = compute_shoulder_frame(pose_upper)

    norm_h1 = normalize_hand(hand1, mid_shoulder, shoulder_width).reshape(-1)
    norm_h2 = normalize_hand(hand2, mid_shoulder, shoulder_width).reshape(-1)

    norm_pose = np.zeros((NUM_POSE_LANDMARKS, 3), dtype=np.float32)
    if pose_upper is not None and pose_upper.shape == (NUM_POSE_LANDMARKS, 3):
        if not np.allclose(pose_upper, 0.0):
            norm_pose = (pose_upper - mid_shoulder) / shoulder_width

    return np.concatenate([norm_h1, norm_h2, norm_pose.reshape(-1)], axis=0).astype(np.float32)


def pad_or_truncate_sequence(frames: Sequence[np.ndarray], target_len: int = SEQUENCE_LENGTH) -> np.ndarray:
    """Pad (with zero frames at end) or center/uniformly truncate sequence to target_len x 144."""
    if len(frames) == 0:
        return np.zeros((target_len, FEATURES_PER_FRAME), dtype=np.float32)

    arr = np.asarray(frames, dtype=np.float32)
    if arr.shape[0] == target_len:
        return arr
    if arr.shape[0] > target_len:
        # Uniform temporal subsampling preserves start-to-end motion across dynamic signs
        indices = np.linspace(0, arr.shape[0] - 1, num=target_len, dtype=np.int32)
        return arr[indices]

    padded = np.zeros((target_len, FEATURES_PER_FRAME), dtype=np.float32)
    padded[: arr.shape[0]] = arr
    return padded


def export_normalization_config(
    output_path: Path,
    sign_ids: Iterable[str],
) -> None:
    """Write normalization.json so Android and Python remain strictly aligned."""
    config = {
        "sequenceLength": SEQUENCE_LENGTH,
        "featuresPerFrame": FEATURES_PER_FRAME,
        "numHands": 2,
        "handLandmarks": NUM_HAND_LANDMARKS,
        "poseLandmarks": list(POSE_INDICES),
        "coordsPerLandmark": COORDS_PER_LANDMARK,
        "minShoulderWidth": MIN_SHOULDER_WIDTH,
        "defaultShoulderWidth": DEFAULT_SHOULDER_WIDTH,
        "defaultMidShoulder": list(DEFAULT_MID_SHOULDER),
        "handWristNormalizedRelativeTo": "midShoulder",
        "handFingersNormalizedRelativeTo": "handWrist",
        "poseNormalizedRelativeTo": "midShoulder",
        "scaleBy": "shoulderWidth",
        "confidenceThreshold": 0.60,
        "labels": list(sign_ids),
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(json.dumps(config, indent=2) + "\n", encoding="utf-8")
