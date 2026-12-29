#!/usr/bin/env python3
"""
Trainiert ein lizenzsauberes Offline-Rassenmodell für PawLens (Hunde & Katzen).

Standard (empfohlen & lizenzsauber für F-Droid / IzzyOnDroid):
  - Nur Oxford-IIIT Pet (37 Rassen: 12 Katzen + 25 Hunde)
  - Lizenz des Datensatzes: CC BY-SA 4.0
  - Ergebnis: ~3–4 MB großes INT8-.tflite-Modell mit eingebetteten Metadaten

Optional (nur für private/nicht-kommerzielle Tests!):
  - Flag: --include-stanford-dogs
  - Ergänzt Stanford Dogs (120 Hunderassen, ImageNet-Basis / Non-Commercial)
  - Doppelte Hunderassen werden automatisch dedupliziert (~140+ Klassen, ~4–6 MB)

Ausführung (empfohlen in Python 3.10/3.11 mit GPU, z. B. Google Colab / Kaggle):
  pip install "tensorflow==2.15.1" tensorflow-datasets "tflite-support==0.4.3" pillow numpy
  python scripts/train_pet_breed_model.py
  # Optional für private Tests mit mehr Hunderassen:
  python scripts/train_pet_breed_model.py --include-stanford-dogs

Ergebnisse im Ordner ./output/:
  - pet_breed_model.tflite   (kompakt, INT8, mit eingebetteten Metadaten für PawLens)
  - pet_breed_labels.txt     (alle Rassen-Labels in exakt gleicher Reihenfolge)
  - MODEL_LICENSE.txt        (passender Lizenz- und Quellenhinweis zum Modell)
"""

from __future__ import annotations

import argparse
import os
import re
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
import tensorflow as tf
import tensorflow_datasets as tfds

IMG_SIZE = 224
BATCH_SIZE = 64
EPOCHS_HEAD = 6
EPOCHS_FINE_TUNE = 8
OUTPUT_DIR = Path("output")
AUTOTUNE = tf.data.AUTOTUNE

# Bekannte Überlappungen zwischen Oxford-IIIT Pet und Stanford Dogs
# auf eine einheitliche Bezeichnung zusammenführen.
CANONICAL_ALIASES: Dict[str, str] = {
    "american_bulldog": "american_bulldog",
    "american_pit_bull_terrier": "american_pit_bull_terrier",
    "basset_hound": "basset_hound",
    "basset": "basset_hound",
    "beagle": "beagle",
    "boxer": "boxer",
    "chihuahua": "chihuahua",
    "english_cocker_spaniel": "cocker_spaniel",
    "cocker_spaniel": "cocker_spaniel",
    "english_setter": "english_setter",
    "german_shorthaired": "german_shorthaired_pointer",
    "german_short_haired_pointer": "german_shorthaired_pointer",
    "great_pyrenees": "great_pyrenees",
    "havanese": "havanese",
    "japanese_chin": "japanese_chin",
    "japanese_spaniel": "japanese_chin",
    "keeshond": "keeshond",
    "leonberger": "leonberger",
    "leonberg": "leonberger",
    "miniature_pinscher": "miniature_pinscher",
    "newfoundland": "newfoundland",
    "pomeranian": "pomeranian",
    "pug": "pug",
    "saint_bernard": "saint_bernard",
    "samoyed": "samoyed",
    "scottish_terrier": "scottish_terrier",
    "scotch_terrier": "scottish_terrier",
    "shiba_inu": "shiba_inu",
    "staffordshire_bull_terrier": "staffordshire_bull_terrier",
    "staffordshire_bullterrier": "staffordshire_bull_terrier",
    "wheaten_terrier": "soft_coated_wheaten_terrier",
    "soft_coated_wheaten_terrier": "soft_coated_wheaten_terrier",
    "yorkshire_terrier": "yorkshire_terrier",
    # Oxford-IIIT Pet Katzen (eindeutige Schreibweise)
    "abyssinian": "abyssinian_cat",
    "bengal": "bengal_cat",
    "birman": "birman_cat",
    "bombay": "bombay_cat",
    "british_shorthair": "british_shorthair_cat",
    "egyptian_mau": "egyptian_mau_cat",
    "maine_coon": "maine_coon_cat",
    "persian": "persian_cat",
    "ragdoll": "ragdoll_cat",
    "russian_blue": "russian_blue_cat",
    "siamese": "siamese_cat",
    "sphynx": "sphynx_cat",
}


def normalize_breed_name(raw_name: str) -> str:
    """Entfernt Stanford-Synset-Präfixe (z. B. n02099601-) und vereinheitlicht Namen."""
    cleaned = raw_name.strip()
    cleaned = re.sub(r"^n\d+[-_\s]*", "", cleaned, flags=re.IGNORECASE)
    cleaned = re.sub(r"[^a-zA-Z0-9]+", "_", cleaned).strip("_").lower()
    return CANONICAL_ALIASES.get(cleaned, cleaned)


def build_unified_label_map(
    oxford_names: List[str],
    stanford_names: List[str],
) -> Tuple[List[str], List[int], List[int]]:
    """Erstellt eine gemeinsame, deduplizierte Label-Liste für beide Datensätze."""
    canonical_set = set()
    oxford_canonical = [normalize_breed_name(n) for n in oxford_names]
    stanford_canonical = [normalize_breed_name(n) for n in stanford_names]
    canonical_set.update(oxford_canonical)
    canonical_set.update(stanford_canonical)

    unified_labels = sorted(canonical_set)
    label_to_id = {name: idx for idx, name in enumerate(unified_labels)}

    oxford_lookup = [label_to_id[name] for name in oxford_canonical]
    stanford_lookup = [label_to_id[name] for name in stanford_canonical]
    return unified_labels, oxford_lookup, stanford_lookup


def load_and_merge_datasets(
    include_stanford_dogs: bool = False,
) -> Tuple[tf.data.Dataset, tf.data.Dataset, List[str]]:
    print("Lade Oxford-IIIT Pet (37 Hunde- & Katzenrassen, CC BY-SA 4.0) …")
    ox_train, ox_info = tfds.load(
        "oxford_iiit_pet", split="train", as_supervised=True, with_info=True
    )
    ox_test = tfds.load("oxford_iiit_pet", split="test", as_supervised=True)
    oxford_names = ox_info.features["label"].names

    def preprocess(image: tf.Tensor, label: tf.Tensor) -> Tuple[tf.Tensor, tf.Tensor]:
        image = tf.image.resize(image, (IMG_SIZE, IMG_SIZE))
        image = tf.cast(image, tf.float32)  # [0..255], MobileNetV2-Rescaling steckt im Modell
        return image, label

    augmentation = tf.keras.Sequential(
        [
            tf.keras.layers.RandomFlip("horizontal"),
            tf.keras.layers.RandomRotation(0.08),
            tf.keras.layers.RandomZoom(0.12),
            tf.keras.layers.RandomContrast(0.12),
        ],
        name="augmentation",
    )

    if not include_stanford_dogs:
        unified_labels = sorted(normalize_breed_name(n) for n in oxford_names)
        label_to_id = {name: idx for idx, name in enumerate(unified_labels)}
        ox_lookup = tf.constant(
            [label_to_id[normalize_breed_name(n)] for n in oxford_names], dtype=tf.int64
        )

        def remap_oxford_only(image: tf.Tensor, label: tf.Tensor) -> Tuple[tf.Tensor, tf.Tensor]:
            return image, ox_lookup[label]

        print(
            f"Lizenzsauberer Modus (nur Oxford-IIIT Pet, CC BY-SA 4.0): "
            f"{len(unified_labels)} Hunde- & Katzenrassen."
        )
        train_ds = (
            ox_train.map(remap_oxford_only, num_parallel_calls=AUTOTUNE)
            .map(preprocess, num_parallel_calls=AUTOTUNE)
            .shuffle(2000, seed=42)
            .batch(BATCH_SIZE)
            .map(
                lambda imgs, lbls: (augmentation(imgs, training=True), lbls),
                num_parallel_calls=AUTOTUNE,
            )
            .prefetch(AUTOTUNE)
        )
        val_ds = (
            ox_test.map(remap_oxford_only, num_parallel_calls=AUTOTUNE)
            .map(preprocess, num_parallel_calls=AUTOTUNE)
            .batch(BATCH_SIZE)
            .prefetch(AUTOTUNE)
        )
        return train_ds, val_ds, unified_labels

    print(
        "WARNUNG: --include-stanford-dogs aktiviert. Stanford Dogs basiert auf ImageNet "
        "(Non-Commercial/Forschung) – bitte NICHT ungeprüft in öffentliche App-Store-/F-Droid-Builds aufnehmen!"
    )
    print("Lade Stanford Dogs (120 Hunderassen) …")
    sd_train, sd_info = tfds.load(
        "stanford_dogs", split="train", as_supervised=True, with_info=True
    )
    sd_test = tfds.load("stanford_dogs", split="test", as_supervised=True)
    stanford_names = sd_info.features["label"].names

    unified_labels, ox_lookup_list, sd_lookup_list = build_unified_label_map(
        oxford_names, stanford_names
    )
    overlap_count = (len(oxford_names) + len(stanford_names)) - len(unified_labels)
    print(
        f"Zusammengeführt: {len(unified_labels)} eindeutige Rassen "
        f"({overlap_count} doppelte Rassen bereinigt)."
    )

    ox_lookup = tf.constant(ox_lookup_list, dtype=tf.int64)
    sd_lookup = tf.constant(sd_lookup_list, dtype=tf.int64)

    def remap_oxford(image: tf.Tensor, label: tf.Tensor) -> Tuple[tf.Tensor, tf.Tensor]:
        return image, ox_lookup[label]

    def remap_stanford(image: tf.Tensor, label: tf.Tensor) -> Tuple[tf.Tensor, tf.Tensor]:
        return image, sd_lookup[label]

    train_ox = ox_train.map(remap_oxford, num_parallel_calls=AUTOTUNE).map(
        preprocess, num_parallel_calls=AUTOTUNE
    )
    train_sd = sd_train.map(remap_stanford, num_parallel_calls=AUTOTUNE).map(
        preprocess, num_parallel_calls=AUTOTUNE
    )
    val_ox = ox_test.map(remap_oxford, num_parallel_calls=AUTOTUNE).map(
        preprocess, num_parallel_calls=AUTOTUNE
    )
    val_sd = sd_test.map(remap_stanford, num_parallel_calls=AUTOTUNE).map(
        preprocess, num_parallel_calls=AUTOTUNE
    )

    merged_train = (
        train_ox.repeat(2)
        .concatenate(train_sd)
        .shuffle(4000, seed=42)
        .batch(BATCH_SIZE)
        .map(
            lambda imgs, lbls: (augmentation(imgs, training=True), lbls),
            num_parallel_calls=AUTOTUNE,
        )
        .prefetch(AUTOTUNE)
    )
    merged_val = val_ox.concatenate(val_sd).batch(BATCH_SIZE).prefetch(AUTOTUNE)
    return merged_train, merged_val, unified_labels


def build_model(num_classes: int) -> Tuple[tf.keras.Model, tf.keras.Model]:
    base_model = tf.keras.applications.MobileNetV2(
        input_shape=(IMG_SIZE, IMG_SIZE, 3),
        include_top=False,
        weights="imagenet",
    )
    base_model.trainable = False

    inputs = tf.keras.Input(shape=(IMG_SIZE, IMG_SIZE, 3), name="image")
    # Normalisierung [0..255] -> [-1..1] direkt im Modell (verhindert Fehler bei TFLite!)
    x = tf.keras.layers.Rescaling(scale=1.0 / 127.5, offset=-1.0)(inputs)
    x = base_model(x, training=False)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    x = tf.keras.layers.Dropout(0.3)(x)
    outputs = tf.keras.layers.Dense(num_classes, activation="softmax", name="probabilities")(x)

    model = tf.keras.Model(inputs, outputs, name="pawlens_pet_breed_mobilenetv2")
    return model, base_model


def export_quantized_tflite(
    model: tf.keras.Model,
    val_ds: tf.data.Dataset,
    labels: List[str],
    output_dir: Path,
) -> Path:
    output_dir.mkdir(parents=True, exist_ok=True)
    labels_path = output_dir / "pet_breed_labels.txt"
    labels_path.write_text("\n".join(labels) + "\n", encoding="utf-8")

    raw_model_path = output_dir / "pet_breed_model_raw.tflite"
    final_model_path = output_dir / "pet_breed_model.tflite"

    def representative_dataset():
        count = 0
        for images, _ in val_ds.unbatch().take(300):
            # Für uint8-Repräsentationsdaten im Bereich [0..255]
            img = tf.expand_dims(tf.cast(images, tf.float32), axis=0)
            yield [img]
            count += 1
            if count >= 300:
                break

    print("Konvertiere Modell nach INT8-TFLite …")
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.representative_dataset = representative_dataset
    converter.target_spec.supported_ops = [tf.lite.OpsSet.TFLITE_BUILTINS_INT8]
    converter.inference_input_type = tf.uint8
    converter.inference_output_type = tf.uint8

    tflite_bytes = converter.convert()
    raw_model_path.write_bytes(tflite_bytes)

    # TFLite Metadata einbetten, damit PawLens (Task Vision ImageClassifier) es direkt lädt.
    try:
        from tflite_support.metadata_writers import image_classifier
        from tflite_support.metadata_writers import writer_utils

        writer = image_classifier.MetadataWriter.create_for_inference(
            writer_utils.load_file(str(raw_model_path)),
            input_norm_mean=[0.0],  # Rescaling liegt bereits im Modell-Graphen!
            input_norm_std=[1.0],
            label_file_paths=[str(labels_path)],
        )
        writer_utils.save_file(writer.populate(), str(final_model_path))
        raw_model_path.unlink(missing_ok=True)
        print(f"Fertig! Modell mit eingebetteten Metadaten: {final_model_path}")
    except ImportError:
        raw_model_path.rename(final_model_path)
        print(
            "Hinweis: 'tflite-support' ist nicht installiert. "
            f"Modell gespeichert unter {final_model_path} – bitte Metadaten nachträglich einbetten."
        )

    size_mb = final_model_path.stat().st_size / (1024 * 1024)
    print(f"Dateigröße: {size_mb:.2f} MB (Labels: {len(labels)})")
    return final_model_path


def write_license_notice(output_dir: Path, include_stanford_dogs: bool, num_classes: int) -> None:
    output_dir.mkdir(parents=True, exist_ok=True)
    license_path = output_dir / "MODEL_LICENSE.txt"
    if not include_stanford_dogs:
        text = (
            "PawLens pet_breed_model.tflite – Lizenz- und Quellenhinweis\n"
            "============================================================\n"
            f"Klassen: {num_classes} (Hunde & Katzen)\n"
            "Basis-Architektur: MobileNetV2 (Keras/TensorFlow, Apache-2.0)\n"
            "Trainingsdaten: The Oxford-IIIT Pet Dataset\n"
            "Autoren: O. M. Parkhi, A. Vedaldi, A. Zisserman, C. V. Jawahar (2012)\n"
            "Quelle: https://www.robots.ox.ac.uk/~vgg/data/pets/\n"
            "Lizenz des Datensatzes: CC BY-SA 4.0\n"
            "  https://creativecommons.org/licenses/by-sa/4.0/\n"
            "\n"
            "Hinweis: Dieses Modell enthält ausschließlich Daten aus Oxford-IIIT Pet\n"
            "(kein Stanford Dogs / ImageNet-Feintuning-Datensatz) und ist bei korrekter\n"
            "Quellenangabe für Open-Source-Apps (inkl. F-Droid / IzzyOnDroid) geeignet.\n"
        )
    else:
        text = (
            "PawLens pet_breed_model.tflite – WARNUNG: NICHT FÜR ÖFFENTLICHE REPOS\n"
            "=====================================================================\n"
            f"Klassen: {num_classes} (Hunde & Katzen, kombiniert)\n"
            "Trainingsdaten: Oxford-IIIT Pet (CC BY-SA 4.0) + Stanford Dogs (ImageNet-Basis)\n"
            "\n"
            "WARNUNG: Stanford Dogs basiert auf ImageNet-Bildern (Forschung / nicht-kommerziell).\n"
            "Dieses Modell ist nur für private Tests bestimmt und sollte nicht fest in eine\n"
            "öffentliche App (F-Droid / IzzyOnDroid / Play Store) integriert werden.\n"
        )
    license_path.write_text(text, encoding="utf-8")
    print(f"Lizenzhinweis geschrieben: {license_path}")


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Trainiert ein kompaktes INT8-Rassenmodell für PawLens."
    )
    parser.add_argument(
        "--include-stanford-dogs",
        action="store_true",
        help="Optional zusätzlich Stanford Dogs (120 Hunderassen, nur privat/non-commercial) einbeziehen.",
    )
    args = parser.parse_args()

    os.environ.setdefault("TF_CPP_MIN_LOG_LEVEL", "2")
    train_ds, val_ds, labels = load_and_merge_datasets(
        include_stanford_dogs=args.include_stanford_dogs
    )
    model, base_model = build_model(num_classes=len(labels))

    print("\nPhase 1: Klassifikationskopf trainieren …")
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss=tf.keras.losses.SparseCategoricalCrossentropy(),
        metrics=[tf.keras.metrics.SparseCategoricalAccuracy(name="acc")],
    )
    model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=EPOCHS_HEAD,
        callbacks=[tf.keras.callbacks.EarlyStopping(patience=2, restore_best_weights=True)],
    )

    print("\nPhase 2: Obere Schichten von MobileNetV2 feinjustieren …")
    base_model.trainable = True
    for layer in base_model.layers[:-40]:
        layer.trainable = False

    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-4),
        loss=tf.keras.losses.SparseCategoricalCrossentropy(),
        metrics=[tf.keras.metrics.SparseCategoricalAccuracy(name="acc")],
    )
    model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=EPOCHS_FINE_TUNE,
        callbacks=[
            tf.keras.callbacks.EarlyStopping(patience=3, restore_best_weights=True),
            tf.keras.callbacks.ReduceLROnPlateau(factor=0.5, patience=2, min_lr=1e-6),
        ],
    )

    export_quantized_tflite(model, val_ds, labels, OUTPUT_DIR)
    write_license_notice(OUTPUT_DIR, args.include_stanford_dogs, len(labels))


if __name__ == "__main__":
    main()
