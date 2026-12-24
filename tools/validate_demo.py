#!/usr/bin/env python3
"""Fast, dependency-free sanity checks for the NEXT MUSIC demo catalog."""
from pathlib import Path
import sys
import wave
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
AUDIO = ROOT / "app/src/main/assets/audio"


def main() -> int:
    errors = []
    wavs = sorted(AUDIO.glob("t*.wav"))
    if len(wavs) != 24:
        errors.append(f"Expected 24 demo tracks, found {len(wavs)}")
    for path in wavs:
        try:
            with wave.open(str(path), "rb") as audio:
                seconds = audio.getnframes() / audio.getframerate()
                if audio.getnchannels() != 1 or abs(seconds - 12.0) > 0.05:
                    errors.append(f"Unexpected audio format: {path.name}")
        except Exception as exc:  # pragma: no cover - diagnostics for corrupt assets
            errors.append(f"Cannot read {path.name}: {exc}")

    for xml in (ROOT / "app/src/main").rglob("*.xml"):
        try:
            ET.parse(xml)
        except ET.ParseError as exc:
            errors.append(f"Invalid XML {xml.relative_to(ROOT)}: {exc}")

    required = [
        "app/src/main/java/com/nextmusic/app/MainActivity.kt",
        "app/src/main/java/com/nextmusic/app/NextMusicApp.kt",
        "app/src/main/java/com/nextmusic/app/data/playback/NextMusicPlaybackService.kt",
        "app/src/main/java/com/nextmusic/app/data/local/AppDatabase.kt",
    ]
    for relative in required:
        if not (ROOT / relative).is_file():
            errors.append(f"Missing {relative}")

    if errors:
        print("NEXT MUSIC validation failed:")
        for error in errors:
            print(" -", error)
        return 1
    print(f"OK: {len(wavs)} royalty-free WAV tracks, XML and required sources validated")
    return 0


if __name__ == "__main__":
    sys.exit(main())
