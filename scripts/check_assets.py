from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "guitar"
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

missing = []
expected = 0
for string_zone, open_midi in STRINGS:
    for fret in range(13):
        midi = open_midi + fret
        note = NOTES[midi % 12] + str(midi // 12 - 1)
        for layer in LAYERS:
            expected += 1
            filename = f"INSGuitarNylon_{string_zone}_{layer}_{note}_01.ogg"
            if not (ASSETS / filename).is_file():
                missing.append(filename)

actual = len(list(ASSETS.glob("*.ogg")))
if missing or actual != expected:
    print(f"Expected {expected} OGG samples; found {actual}.")
    if missing:
        print("Missing files:")
        print("\n".join(missing))
    raise SystemExit(1)

print(f"OK: all {expected} guitar samples are present.")
