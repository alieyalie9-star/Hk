#!/usr/bin/env python3
"""Create SoundPool-ready guitar samples without changing source recordings."""
from __future__ import annotations

import argparse
import concurrent.futures
import json
import shutil
import subprocess
from pathlib import Path

SAMPLE_LIMIT_SECONDS = 9.0
SAMPLE_RATE = 32_000
EXPECTED_SAMPLES = 234
WORKERS = 4


def run(command: list[str]) -> str:
    result = subprocess.run(command, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    return result.stdout.strip()


def is_prepared(path: Path) -> bool:
    if not path.is_file():
        return False
    try:
        info = json.loads(run([
            "ffprobe", "-v", "error", "-show_entries",
            "stream=sample_rate,channels:format=duration", "-of", "json", str(path)
        ]))
        streams = info.get("streams", [])
        duration = float(info.get("format", {}).get("duration", 0))
        return bool(
            streams
            and int(streams[0].get("sample_rate", 0)) == SAMPLE_RATE
            and int(streams[0].get("channels", 0)) == 1
            and 0 < duration <= SAMPLE_LIMIT_SECONDS + 0.05
        )
    except (OSError, ValueError, KeyError, TypeError, json.JSONDecodeError, subprocess.CalledProcessError):
        return False


def prepare_one(source: Path, destination: Path) -> None:
    if is_prepared(destination):
        return
    run([
        "ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
        "-i", str(source),
        "-map_metadata", "-1",
        "-ac", "1",
        "-ar", str(SAMPLE_RATE),
        "-t", str(SAMPLE_LIMIT_SECONDS),
        "-af", "volume=7dB,afade=t=out:st=8.0:d=1.0",
        "-c:a", "libvorbis", "-q:a", "5",
        str(destination),
    ])
    if not is_prepared(destination):
        raise RuntimeError(f"Audio conversion failed validation: {destination}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()

    if shutil.which("ffmpeg") is None or shutil.which("ffprobe") is None:
        raise SystemExit("ffmpeg and ffprobe are required to prepare low-latency audio assets.")

    sources = sorted(args.source.glob("*.ogg"))
    if len(sources) != EXPECTED_SAMPLES:
        raise SystemExit(f"Expected {EXPECTED_SAMPLES} source samples; found {len(sources)} in {args.source}.")

    args.output.mkdir(parents=True, exist_ok=True)
    license_file = args.source / "ASSET-LICENSE-CC0-1.0.txt"
    if license_file.exists():
        shutil.copy2(license_file, args.output / license_file.name)

    for start in range(0, len(sources), WORKERS):
        batch = sources[start:start + WORKERS]
        with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as executor:
            futures = [executor.submit(prepare_one, source, args.output / source.name) for source in batch]
            for future in futures:
                future.result()
        done = min(start + len(batch), len(sources))
        print(f"Prepared {done}/{len(sources)} guitar samples", flush=True)

    outputs = list(args.output.glob("*.ogg"))
    if len(outputs) != EXPECTED_SAMPLES:
        raise SystemExit(f"Expected {EXPECTED_SAMPLES} prepared samples; found {len(outputs)}.")
    # Every output is checked in prepare_one(); avoid a second 234-file ffprobe pass.
    print(f"OK: {len(outputs)} validated mono {SAMPLE_RATE} Hz samples, max duration {SAMPLE_LIMIT_SECONDS}s.")


if __name__ == "__main__":
    main()
