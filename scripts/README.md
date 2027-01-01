# Lizenzsauberes Hunde- & Katzen-Rassenmodell für PawLens

`train_pet_breed_model.py` erzeugt standardmäßig ein **lizenzsauberes Offline-Modell (~3–4 MB)** ausschließlich auf Basis von **The Oxford-IIIT Pet Dataset (CC BY-SA 4.0)**:

- **Standard (empfohlen & lizenzsauber für öffentliche Releases):**
  - 37 Rassen (**12 Katzenrassen + 25 Hunderassen**)
  - Lizenz des Datensatzes: **CC BY-SA 4.0** (mit automatischem Quellenhinweis in `output/MODEL_LICENSE.txt`)
- **Optional nur für private Tests (`--include-stanford-dogs`):**
  - Ergänzt zusätzlich 120 Hunderassen aus Stanford Dogs (ImageNet-Basis / nicht-kommerziell).
  - Bitte **nicht** fest in eine öffentliche App oder ein öffentliches GitHub-Release packen.

## So erstellst du das Modell (z. B. kostenlos in Google Colab oder Kaggle)

1. Stelle eine GPU-Laufzeit mit **Python 3.10 oder 3.11** ein (*T4 GPU* reicht völlig, Dauer ca. 10–15 Minuten; `tflite-support` läuft nicht zuverlässig unter Python 3.12+ oder TF 2.16+).
2. Installiere die Pakete:
   ```bash
   pip install "tensorflow==2.15.1" tensorflow-datasets "tflite-support==0.4.3" pillow numpy
   ```
3. Führe das Skript im **lizenzsauberen Standardmodus** aus:
   ```bash
   python scripts/train_pet_breed_model.py
   ```
   *(Nur für private Tests mit mehr Hunderassen: `python scripts/train_pet_breed_model.py --include-stanford-dogs`)*
4. Im Ordner `output/` liegen danach:
   - `pet_breed_model.tflite` (~3–4 MB, INT8-quantisiert, mit eingebetteten Labels & Metadaten)
   - `pet_breed_labels.txt`
   - `MODEL_LICENSE.txt` (passende CC BY-SA 4.0 Quellenangabe)

## In PawLens einbauen

1. **Direkt testen ohne Neubau:** Auf dem Handy unter **Optionen → Lokales .tflite-Rassenmodell → `.tflite importieren`** die Datei `pet_breed_model.tflite` auswählen.
2. **Fest in die App integrieren (nur im CC BY-SA 4.0 Standardmodus!):** `pet_breed_model.tflite` nach `app/src/main/assets/models/pet_breed_model.tflite` legen und `MODEL_LICENSE.txt` mit ins Repo übernehmen. PawLens erkennt diesen Namen automatisch als bevorzugtes Modell.

## Quellenangabe (CC BY-SA 4.0)
- *The Oxford-IIIT Pet Dataset* — O. M. Parkhi, A. Vedaldi, A. Zisserman, C. V. Jawahar (2012), https://www.robots.ox.ac.uk/~vgg/data/pets/
- Das Skript selbst steht unter **Apache-2.0**.
