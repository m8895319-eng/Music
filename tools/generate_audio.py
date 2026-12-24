#!/usr/bin/env python3
"""Generate royalty-free demo audio for NEXT MUSIC.

Each track is a short, distinct synth melody (arpeggio + soft bass) written as a
16-bit PCM WAV into app/src/main/assets/audio/. Media3/ExoPlayer plays these via
the `asset:///audio/<name>` URI. This keeps the app fully functional with zero
copyrighted material.
"""
import math
import os
import struct
import wave

SR = 22050
DUR = 12.0
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "audio")

# Semitone -> frequency (A4 = 440)
def note(semitones_from_a4):
    return 440.0 * (2 ** (semitones_from_a4 / 12.0))

# Chord roots (semitone offsets from A4) per track id.
ROOTS = {
    "t01": 0, "t02": 3, "t03": 5, "t04": -2, "t05": 7, "t06": 2,
    "t07": -3, "t08": 4, "t09": 9, "t10": -4, "t11": 5, "t12": 7,
    "t13": 10, "t14": -5, "t15": 0, "t16": 3, "t17": -7, "t18": 2,
    "t19": 5, "t20": 8, "t21": -2, "t22": 4, "t23": -1, "t24": 7,
}

# Major triad + octave offsets.
CHORD = [0, 4, 7, 12, 7, 4]
BASS = [-12, -12, -5, -5]


def adsr(i, n, total):
    # simple attack/decay/release envelope, looped per note
    a = int(0.02 * SR)
    r = int(0.08 * SR)
    if i < a:
        return i / a
    if i > n - r:
        return max(0.0, (n - i) / r)
    return 1.0


def make_track(name, root):
    n = int(SR * DUR)
    total = int(SR * DUR)
    data = [0.0] * total
    note_dur = 0.45  # seconds per arpeggio step
    step = int(note_dur * SR)
    t_idx = 0
    chord_i = 0
    bass_i = 0
    while t_idx < total:
        # melody note
        semi = root + CHORD[chord_i % len(CHORD)]
        f = note(semi)
        for i in range(step):
            idx = t_idx + i
            if idx >= total:
                break
            env = adsr(i, step, total)
            # vibrato
            vib = 1 + 0.004 * math.sin(2 * math.pi * 5 * (idx / SR))
            s = math.sin(2 * math.pi * f * vib * (idx / SR))
            # soft harmonics
            s += 0.3 * math.sin(2 * math.pi * 2 * f * (idx / SR))
            s += 0.15 * math.sin(2 * math.pi * 3 * f * (idx / SR))
            data[idx] += env * s * 0.22
        # bass note every other step
        if chord_i % 2 == 0:
            bsemi = root + BASS[bass_i % len(BASS)]
            bf = note(bsemi)
            for i in range(step * 4):
                idx = t_idx + i
                if idx >= total:
                    break
                s = math.sin(2 * math.pi * bf * (idx / SR))
                s += 0.2 * math.sin(2 * math.pi * 2 * bf * (idx / SR))
                data[idx] += 0.18 * s
            bass_i += 1
        t_idx += step
        chord_i += 1

    # normalize
    peak = max(1e-6, max(abs(x) for x in data))
    data = [max(-1.0, min(1.0, x / peak * 0.9)) for x in data]

    frames = b"".join(struct.pack("<h", int(x * 32767)) for x in data)
    path = os.path.join(OUT, name)
    with wave.open(path, "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(frames)
    return os.path.getsize(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    for tid, root in ROOTS.items():
        size = make_track(f"{tid}.wav", root)
        print(f"  {tid}.wav  {size//1024} KB")
    print(f"Generated {len(ROOTS)} audio files in {os.path.abspath(OUT)}")


if __name__ == "__main__":
    main()
