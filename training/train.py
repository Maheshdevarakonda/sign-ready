"""Train a lightweight sequence classifier for Sign Ready and export to TFLite.

Features:
- Signer-independent split (tests on an unseen signer_id).
- Compact 1D-CNN architecture with Dropout using pure TFLITE_BUILTINS (no Flex ops).
- Reports overall accuracy, unseen-signer accuracy, and per-sign accuracy.
- Exports sign_ready.tflite, labels.txt, and normalization.json.

Usage:
    python train.py --dataset artifacts/dataset.npz --signs-json ../signs.json --export-android
    python train.py --synthetic --signs-json ../signs.json --export-android
"""

from __future__ import annotations

import argparse
import json
import shutil
from pathlib import Path
from typing import Dict, List

import numpy as np
import tensorflow as tf

from generate_synthetic_data import generate_dataset
from normalization import (
    FEATURES_PER_FRAME,
    SEQUENCE_LENGTH,
    export_normalization_config,
)


def build_classifier(num_classes: int) -> tf.keras.Model:
    """Build a compact 1D-CNN sequence classifier with dropout (< 500 KB in TFLite)."""
    inputs = tf.keras.Input(shape=(SEQUENCE_LENGTH, FEATURES_PER_FRAME), name="sequence_input")
    x = tf.keras.layers.Conv1D(64, kernel_size=5, padding="same", activation="relu")(inputs)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.Dropout(0.25)(x)

    x = tf.keras.layers.Conv1D(96, kernel_size=3, padding="same", activation="relu")(x)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.MaxPooling1D(pool_size=2)(x)
    x = tf.keras.layers.Dropout(0.25)(x)

    x = tf.keras.layers.Conv1D(96, kernel_size=3, padding="same", activation="relu")(x)
    x = tf.keras.layers.GlobalAveragePooling1D()(x)
    x = tf.keras.layers.Dropout(0.30)(x)
    x = tf.keras.layers.Dense(64, activation="relu")(x)
    outputs = tf.keras.layers.Dense(num_classes, activation="softmax", name="probabilities")(x)

    model = tf.keras.Model(inputs=inputs, outputs=outputs, name="sign_ready_1dcnn")
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss="sparse_categorical_crossentropy",
        metrics=["accuracy"],
    )
    return model


def evaluate_predictions(
    y_true: np.ndarray,
    y_pred: np.ndarray,
    sign_ids: List[str],
) -> Dict[str, float]:
    overall = float(np.mean(y_true == y_pred))
    per_sign: Dict[str, float] = {}
    for idx, sid in enumerate(sign_ids):
        mask = y_true == idx
        per_sign[sid] = float(np.mean(y_pred[mask] == y_true[mask])) if np.any(mask) else 0.0
    return {"overall": overall, "per_sign": per_sign}


def train_and_export(
    dataset_path: Path,
    signs_json_path: Path,
    artifacts_dir: Path,
    android_assets_dir: Path | None,
    test_signer: str | None,
    epochs: int,
) -> None:
    data = np.load(dataset_path, allow_pickle=False)
    X = data["X"].astype(np.float32)
    y = data["y"].astype(np.int32)
    signers = data["signers"].astype(str)
    sign_ids = [str(s) for s in data["sign_ids"]]

    unique_signers = sorted(set(signers.tolist()))
    if len(unique_signers) < 2:
        raise ValueError(
            f"Signer-independent split requires at least 2 signers, found {unique_signers}."
        )

    held_out_signer = test_signer or unique_signers[-1]
    if held_out_signer not in unique_signers:
        raise ValueError(f"Requested test signer '{held_out_signer}' not in {unique_signers}.")

    test_mask = signers == held_out_signer
    train_mask = ~test_mask

    X_train, y_train = X[train_mask], y[train_mask]
    X_test, y_test = X[test_mask], y[test_mask]

    # Deterministic shuffle of training set
    rng = np.random.default_rng(42)
    perm = rng.permutation(len(X_train))
    X_train, y_train = X_train[perm], y_train[perm]

    tf.keras.utils.set_random_seed(42)
    model = build_classifier(len(sign_ids))

    callbacks = [
        tf.keras.callbacks.EarlyStopping(
            monitor="val_loss",
            patience=6,
            restore_best_weights=True,
        )
    ]
    model.fit(
        X_train,
        y_train,
        validation_split=0.15,
        epochs=epochs,
        batch_size=32,
        callbacks=callbacks,
        verbose=2,
    )

    train_preds = np.argmax(model.predict(X_train, verbose=0), axis=1)
    test_preds = np.argmax(model.predict(X_test, verbose=0), axis=1)
    all_preds = np.argmax(model.predict(X, verbose=0), axis=1)

    train_metrics = evaluate_predictions(y_train, train_preds, sign_ids)
    test_metrics = evaluate_predictions(y_test, test_preds, sign_ids)
    all_metrics = evaluate_predictions(y, all_preds, sign_ids)

    print("\n=== Sign Ready Evaluation Report ===")
    print(f"Held-out unseen signer : {held_out_signer}")
    print(f"Train accuracy         : {train_metrics['overall'] * 100:.2f}%")
    print(f"Overall accuracy       : {all_metrics['overall'] * 100:.2f}%")
    print(f"Unseen-signer accuracy : {test_metrics['overall'] * 100:.2f}%")
    print("Per-sign accuracy (unseen signer):")
    for sid in sign_ids:
        print(f"  {sid:<10s}: {test_metrics['per_sign'][sid] * 100:6.2f}%")

    # Export to TFLite with standard built-in ops only
    artifacts_dir.mkdir(parents=True, exist_ok=True)
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.target_spec.supported_ops = [tf.lite.OpsSet.TFLITE_BUILTINS]
    tflite_bytes = converter.convert()

    tflite_path = artifacts_dir / "sign_ready.tflite"
    tflite_path.write_bytes(tflite_bytes)

    labels_path = artifacts_dir / "labels.txt"
    labels_path.write_text("\n".join(sign_ids) + "\n", encoding="utf-8")

    norm_path = artifacts_dir / "normalization.json"
    export_normalization_config(norm_path, sign_ids)

    # Verify TFLite interpreter parity on unseen signer
    interpreter = tf.lite.Interpreter(model_content=tflite_bytes)
    interpreter.allocate_tensors()
    in_det = interpreter.get_input_details()[0]
    out_det = interpreter.get_output_details()[0]
    tflite_preds = []
    for sample in X_test:
        interpreter.set_tensor(in_det["index"], sample[np.newaxis, ...])
        interpreter.invoke()
        probs = interpreter.get_tensor(out_det["index"])[0]
        tflite_preds.append(int(np.argmax(probs)))
    tflite_acc = float(np.mean(np.asarray(tflite_preds) == y_test))
    print(f"\nTFLite model size      : {len(tflite_bytes) / 1024:.1f} KB")
    print(f"TFLite unseen accuracy : {tflite_acc * 100:.2f}%")

    # Also export one reference sample per sign for Android camera-denied simulator
    sample_sequences = {}
    for idx, sid in enumerate(sign_ids):
        match = X_test[y_test == idx]
        sample = match[0] if len(match) > 0 else X[y == idx][0]
        sample_sequences[sid] = np.round(sample, 4).tolist()
    sample_path = artifacts_dir / "demo_sequences.json"
    sample_path.write_text(json.dumps(sample_sequences), encoding="utf-8")

    if android_assets_dir is not None:
        android_assets_dir.mkdir(parents=True, exist_ok=True)
        shutil.copy2(tflite_path, android_assets_dir / "sign_ready.tflite")
        shutil.copy2(labels_path, android_assets_dir / "labels.txt")
        shutil.copy2(norm_path, android_assets_dir / "normalization.json")
        shutil.copy2(sample_path, android_assets_dir / "demo_sequences.json")
        print(f"Copied TFLite, labels, normalization, and demo sequences to {android_assets_dir}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Train Sign Ready TFLite model.")
    parser.add_argument("--dataset", type=Path, default=Path("artifacts/dataset.npz"))
    parser.add_argument("--signs-json", type=Path, default=Path("../signs.json"))
    parser.add_argument("--artifacts-dir", type=Path, default=Path("artifacts"))
    parser.add_argument(
        "--android-assets-dir",
        type=Path,
        default=Path("../app/src/main/assets"),
    )
    parser.add_argument("--export-android", action="store_true")
    parser.add_argument("--synthetic", action="store_true")
    parser.add_argument("--test-signer", type=str, default=None)
    parser.add_argument("--epochs", type=int, default=30)
    args = parser.parse_args()

    if args.synthetic or not args.dataset.exists():
        print("Generating synthetic multi-signer training dataset...")
        stats = generate_dataset(args.signs_json, args.dataset)
        print(f"Generated {stats['clips']} clips across {stats['signers']} signers.")

    train_and_export(
        dataset_path=args.dataset,
        signs_json_path=args.signs_json,
        artifacts_dir=args.artifacts_dir,
        android_assets_dir=args.android_assets_dir if args.export_android else None,
        test_signer=args.test_signer,
        epochs=args.epochs,
    )


if __name__ == "__main__":
    main()
