#!/usr/bin/env python3
"""Fetch only the samples required by the 6-string, 12-fret app."""
from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "guitar"
SOURCE_REPO = "https://github.com/facebookincubator/Meta-open-sound.git"
SOURCE_COLLECTION = "systems/instruments/meta-nylon-guitar"
STRINGS = [
    ("StringHighE", 64),
    ("StringB", 59),
    ("StringG", 55),
    ("StringD", 50),
    ("StringA", 45),
    ("StringLowE", 40),
]
LAYERS = ["Vel01Finger", "Vel02Pick", "Vel03Pick"]
NOTES = ["C", "Cs", "D", "Ds", "E", "F", "Fs", "G", "Gs", "A", "As", "B"]


def expected_files():
    for string_zone, open_midi in STRINGS:
        for fret in range(13):
            midi = open_midi + fret
            note = NOTES[midi % 12] + str(midi // 12 - 1)
            for layer in LAYERS:
                yield f"INSGuitarNylon_{string_zone}_{layer}_{note}_01.ogg"


def main():
    ASSETS.mkdir(parents=True, exist_ok=True)
    files = list(expected_files())
    missing = [name for name in files if not (ASSETS / name).is_file()]
    license_file = ASSETS / "ASSET-LICENSE-CC0-1.0.txt"

    if not missing and license_file.is_file():
        print(f"All {len(files)} audio samples already exist; no download needed.")
        return

    with tempfile.TemporaryDirectory(prefix="nylon-guitar-samples-") as temp_dir:
        checkout = Path(temp_dir) / "meta-open-sound"
        subprocess.run(
            ["git", "clone", "--quiet", "--depth", "1", "--filter=blob:none", "--sparse", SOURCE_REPO, str(checkout)],
            check=True,
        )
        subprocess.run(
            ["git", "-C", str(checkout), "sparse-checkout", "set", SOURCE_COLLECTION],
            check=True,
        )

        source_ogg = checkout / SOURCE_COLLECTION / "ogg"
        for name in missing:
            source = source_ogg / name
            if not source.is_file():
                raise FileNotFoundError(f"Upstream sample not found: {source}")
            shutil.copy2(source, ASSETS / name)

        source_license = checkout / SOURCE_COLLECTION / "LICENSE"
        if source_license.is_file():
            shutil.copy2(source_license, license_file)

    print(f"Prepared {len(files)} OGG samples in {ASSETS}.")


if __name__ == "__main__":
    main()
