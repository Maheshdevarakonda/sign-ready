"""Generate kinematic landmark sequences for all 12 signs across multiple signers.

Used to smoke-test the signer-independent training pipeline and produce an initial
on-device TFLite model before real ISL video recordings are collected.
"""

from __future__ import annotations

import json
from pathlib import Path
from typing import Dict, Tuple

import numpy as np

from normalization import (
    NUM_HAND_LANDMARKS,
    NUM_POSE_LANDMARKS,
    SEQUENCE_LENGTH,
    normalize_frame,
    pad_or_truncate_sequence,
)


def _make_hand_template(
    wrist_xy: Tuple[float, float],
    finger_curls: Tuple[float, float, float, float, float],
    spread: float = 0.035,
    scale: float = 0.14,
    tilt: float = 0.0,
) -> np.ndarray:
    """Create a 21x3 synthetic hand skeleton in normalized frame coordinates."""
    pts = np.zeros((NUM_HAND_LANDMARKS, 3), dtype=np.float32)
    wx, wy = wrist_xy
    pts[0] = [wx, wy, 0.0]

    # Finger MCP bases (thumb, index, middle, ring, pinky)
    offsets = [-1.6, -0.8, 0.0, 0.8, 1.5]
    lengths = [0.55, 0.85, 0.95, 0.88, 0.72]

    cos_t, sin_t = np.cos(tilt), np.sin(tilt)
    for f_idx, (off, length, curl) in enumerate(zip(offsets, lengths, finger_curls)):
        base_idx = 1 + f_idx * 4
        for j in range(4):
            step = (j + 1) * 0.25 * length * scale
            # Curling pulls tips inward toward palm
            curl_bend = curl * (j / 3.0) * 0.65 * step
            lx = off * spread * (1.0 + 0.15 * j)
            ly = -(step - curl_bend)
            lz = -0.02 * curl * j
            rx = lx * cos_t - ly * sin_t
            ry = lx * sin_t + ly * cos_t
            pts[base_idx + j] = [wx + rx, wy + ry, lz]
    return pts


def _make_pose(
    shoulder_width: float,
    mid_x: float,
    mid_y: float,
    r_wrist: Tuple[float, float],
    l_wrist: Tuple[float, float],
) -> np.ndarray:
    """Create 6x3 upper-body landmarks: L/R shoulder, L/R elbow, L/R wrist."""
    half = shoulder_width * 0.5
    l_sh = [mid_x + half, mid_y, 0.0]
    r_sh = [mid_x - half, mid_y, 0.0]
    l_el = [mid_x + half * 1.15, mid_y + shoulder_width * 0.65, 0.02]
    r_el = [mid_x - half * 1.15, mid_y + shoulder_width * 0.65, 0.02]
    return np.array([l_sh, r_sh, l_el, r_el, [l_wrist[0], l_wrist[1], -0.05], [r_wrist[0], r_wrist[1], -0.05]], dtype=np.float32)


def synthesize_sign_sequence(
    sign_id: str,
    rng: np.random.Generator,
    shoulder_width: float,
    mid_x: float,
    mid_y: float,
    jitter: float = 0.008,
) -> np.ndarray:
    """Generate one 45x144 normalized sequence with distinct kinematics per sign."""
    frames = []
    t_vals = np.linspace(0.0, 1.0, SEQUENCE_LENGTH)
    hand_scale = shoulder_width * 0.52

    for t in t_vals:
        hand2 = None
        # Default resting left wrist
        l_wrist = (mid_x + shoulder_width * 0.45, mid_y + shoulder_width * 1.15)

        if sign_id == "HELLO":
            # Open hand near forehead waving side-to-side
            wx = mid_x - shoulder_width * (0.35 + 0.16 * np.sin(2.0 * np.pi * t))
            wy = mid_y - shoulder_width * 0.55
            hand1 = _make_hand_template((wx, wy), (0.05, 0.05, 0.05, 0.05, 0.05), scale=hand_scale, tilt=0.25 * np.sin(2.0 * np.pi * t))
        elif sign_id == "THANK_YOU":
            # Flat hand moves from chin forward/downward
            wx = mid_x - shoulder_width * (0.05 - 0.12 * t)
            wy = mid_y - shoulder_width * (0.28 - 0.35 * t)
            hand1 = _make_hand_template((wx, wy), (0.1, 0.08, 0.08, 0.08, 0.08), scale=hand_scale, tilt=-0.4 * t)
        elif sign_id == "YES":
            # Fist at chest height nodding forward
            wx = mid_x - shoulder_width * 0.20
            wy = mid_y + shoulder_width * (0.20 + 0.10 * np.sin(4.0 * np.pi * t))
            hand1 = _make_hand_template((wx, wy), (0.85, 0.92, 0.92, 0.92, 0.92), scale=hand_scale, tilt=0.35 * np.sin(4.0 * np.pi * t))
        elif sign_id == "NO":
            # Index + middle tapping thumb at chest height
            tap = 0.45 * (0.5 + 0.5 * np.sin(4.0 * np.pi * t))
            wx = mid_x - shoulder_width * 0.25
            wy = mid_y + shoulder_width * 0.10
            hand1 = _make_hand_template((wx, wy), (0.4 + tap, 0.2 + tap, 0.2 + tap, 0.9, 0.9), scale=hand_scale, tilt=0.1)
        elif sign_id == "PLEASE":
            # Flat palm circling on chest
            wx = mid_x + shoulder_width * 0.12 * np.cos(2.0 * np.pi * t)
            wy = mid_y + shoulder_width * (0.35 + 0.12 * np.sin(2.0 * np.pi * t))
            hand1 = _make_hand_template((wx, wy), (0.08, 0.08, 0.08, 0.08, 0.08), spread=0.04, scale=hand_scale, tilt=0.45)
        elif sign_id == "SORRY":
            # Closed fist circling over chest
            wx = mid_x + shoulder_width * 0.10 * np.cos(2.0 * np.pi * t)
            wy = mid_y + shoulder_width * (0.32 + 0.10 * np.sin(2.0 * np.pi * t))
            hand1 = _make_hand_template((wx, wy), (0.90, 0.95, 0.95, 0.95, 0.95), scale=hand_scale, tilt=-0.2)
        elif sign_id == "HELP":
            # Two-handed: fist with thumb up lifting on flat open palm
            lift = -0.18 * t
            wx1 = mid_x - shoulder_width * 0.08
            wy1 = mid_y + shoulder_width * (0.35 + lift)
            wx2 = mid_x + shoulder_width * 0.06
            wy2 = mid_y + shoulder_width * (0.45 + lift)
            hand1 = _make_hand_template((wx1, wy1), (0.05, 0.92, 0.92, 0.92, 0.92), scale=hand_scale, tilt=0.0)
            hand2 = _make_hand_template((wx2, wy2), (0.10, 0.10, 0.10, 0.10, 0.10), scale=hand_scale, tilt=1.4)
            r_wrist = (wx1, wy1)
            l_wrist = (wx2, wy2)
        elif sign_id == "WATER":
            # Static W-shape (3 fingers up) near chin
            wx = mid_x - shoulder_width * 0.06
            wy = mid_y - shoulder_width * 0.24
            hand1 = _make_hand_template((wx, wy), (0.88, 0.05, 0.05, 0.05, 0.88), spread=0.045, scale=hand_scale, tilt=0.0)
            r_wrist = (wx, wy)
        elif sign_id == "FOOD":
            # Pinched fingers tapping mouth
            tap = 0.07 * np.sin(4.0 * np.pi * t)
            wx = mid_x - shoulder_width * (0.04 + tap)
            wy = mid_y - shoulder_width * (0.20 - abs(tap))
            hand1 = _make_hand_template((wx, wy), (0.70, 0.72, 0.72, 0.72, 0.72), spread=0.02, scale=hand_scale, tilt=-0.3)
            r_wrist = (wx, wy)
        elif sign_id == "MOTHER":
            # Static open spread hand near chin
            wx = mid_x - shoulder_width * 0.10
            wy = mid_y - shoulder_width * 0.22
            hand1 = _make_hand_template((wx, wy), (0.02, 0.05, 0.05, 0.05, 0.05), spread=0.055, scale=hand_scale, tilt=0.55)
            r_wrist = (wx, wy)
        elif sign_id == "FATHER":
            # Static open spread hand near forehead
            wx = mid_x - shoulder_width * 0.12
            wy = mid_y - shoulder_width * 0.62
            hand1 = _make_hand_template((wx, wy), (0.02, 0.05, 0.05, 0.05, 0.05), spread=0.055, scale=hand_scale, tilt=0.55)
            r_wrist = (wx, wy)
        elif sign_id == "MORE":
            # Two-handed bunched fingertips tapping together at chest
            sep = 0.18 * (0.5 + 0.5 * np.cos(4.0 * np.pi * t))
            wx1 = mid_x - shoulder_width * (0.06 + sep)
            wx2 = mid_x + shoulder_width * (0.06 + sep)
            wy = mid_y + shoulder_width * 0.30
            hand1 = _make_hand_template((wx1, wy), (0.72, 0.75, 0.75, 0.75, 0.75), spread=0.022, scale=hand_scale, tilt=0.7)
            hand2 = _make_hand_template((wx2, wy), (0.72, 0.75, 0.75, 0.75, 0.75), spread=0.022, scale=hand_scale, tilt=-0.7)
            r_wrist = (wx1, wy)
            l_wrist = (wx2, wy)
        else:
            raise ValueError(f"Unknown sign_id: {sign_id}")

        if sign_id not in ("HELP", "WATER", "FOOD", "MOTHER", "FATHER", "MORE"):
            r_wrist = (wx, wy)

        hand1 = hand1 + rng.normal(0.0, jitter, size=hand1.shape).astype(np.float32)
        if hand2 is not None:
            hand2 = hand2 + rng.normal(0.0, jitter, size=hand2.shape).astype(np.float32)
        pose = _make_pose(shoulder_width, mid_x, mid_y, r_wrist, l_wrist)
        pose = pose + rng.normal(0.0, jitter * 0.5, size=pose.shape).astype(np.float32)

        frames.append(normalize_frame(hand1, hand2, pose))

    return pad_or_truncate_sequence(frames, SEQUENCE_LENGTH)


def generate_dataset(
    signs_json_path: Path,
    output_path: Path,
    num_signers: int = 6,
    clips_per_signer: int = 16,
    seed: int = 42,
) -> Dict[str, int]:
    """Generate signer-diverse synthetic dataset and save to output_path."""
    payload = json.loads(signs_json_path.read_text(encoding="utf-8"))
    sign_ids = [entry["id"] for entry in payload["signs"]]

    rng = np.random.default_rng(seed)
    sequences = []
    labels = []
    signers = []

    for signer_idx in range(num_signers):
        signer_id = f"signer_{signer_idx + 1:02d}"
        # Vary body proportions & camera distance per signer to verify normalization
        base_sw = float(rng.uniform(0.20, 0.42))
        base_mx = float(rng.uniform(0.42, 0.58))
        base_my = float(rng.uniform(0.35, 0.48))

        for label_idx, sign_id in enumerate(sign_ids):
            for _ in range(clips_per_signer):
                sw = base_sw * float(rng.uniform(0.90, 1.10))
                mx = base_mx + float(rng.uniform(-0.04, 0.04))
                my = base_my + float(rng.uniform(-0.04, 0.04))
                seq = synthesize_sign_sequence(sign_id, rng, sw, mx, my)
                sequences.append(seq)
                labels.append(label_idx)
                signers.append(signer_id)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    np.savez_compressed(
        output_path,
        X=np.stack(sequences, axis=0).astype(np.float32),
        y=np.asarray(labels, dtype=np.int32),
        signers=np.asarray(signers),
        sign_ids=np.asarray(sign_ids),
    )
    return {"clips": len(sequences), "signers": num_signers, "signs": len(sign_ids)}
