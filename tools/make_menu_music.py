"""Writes the menu's music, assets/music/menu.ogg, synthesized from the score below.

Run by hand after changing the score or an instrument, never by the build: python tools/make_menu_music.py
Needs numpy, and ffmpeg on the PATH. The same score gives the same file.

The piece is a circle: whatever still rings at the end, echoes included, is mixed into the beginning, so it loops
without a seam and must be exactly as long as its bars.
"""
import re
import subprocess
from functools import cache
from pathlib import Path

import numpy as np

from make_sounds import RATE, decay, sine, times, triangle

OUT = Path(__file__).resolve().parent.parent / "assets" / "music" / "menu.ogg"
# Slow, and a whole number of samples per beat.
BPM = 72
BEAT = 60 / BPM
BEATS_PER_BAR = 4
# Loudest sample of the file.
PEAK = 0.8

# One entry per bar, in G major: the bass note, then the notes of the chord from low to high.
CHORDS = [
    # The theme, twice.
    "G2 G3 B3 D4 A4", "F#2 A3 D4 F#4 A4", "E2 G3 B3 D4 G4", "C2 G3 B3 E4 G4",
    "B2 G3 B3 D4 G4", "A2 G3 C4 E4 G4", "C3 G3 C4 E4 G4", "D2 A3 D4 G4 A4",
    "G2 G3 B3 D4 A4", "F#2 A3 D4 F#4 A4", "E2 G3 B3 D4 G4", "C2 G3 B3 E4 G4",
    "B2 G3 B3 D4 G4", "A2 G3 C4 E4 G4", "C3 G3 C4 E4 G4", "D2 A3 D4 G4 A4",
    # The middle: higher, a little wistful.
    "E2 G3 B3 D4 G4", "B2 A3 D4 F#4 A4", "C3 G3 B3 E4 G4", "G2 G3 B3 D4 G4",
    "A2 G3 C4 E4 A4", "B2 A3 D4 F#4 A4", "C3 G3 B3 E4 G4", "D2 A3 D4 G4 A4",
    # Rest: mostly the harp, leading back to the start.
    "C3 G3 B3 E4 G4", "C3 A3 D4 F#4 A4", "B2 A3 D4 F#4 A4", "E2 G3 B3 D4 G4",
    "A2 G3 C4 E4 G4", "D2 G3 C4 D4 A4", "G2 G3 B3 D4 A4", "D2 G3 C4 D4 A4",
]
# One entry per bar: note:beats, "-" for a rest.
MELODY = [
    "B4:1.5 A4:.5 G4:1 D4:1", "A4:3 -:1", "G4:1.5 F#4:.5 G4:1 B4:1", "E4:3 -:1",
    "D4:1 G4:1 B4:1.5 D5:.5", "C5:2 B4:1 A4:1", "G4:1.5 A4:.5 B4:1 G4:1", "A4:3 -:1",
    "B4:1.5 A4:.5 G4:1 D5:1", "A4:2 F#4:1 A4:1", "G4:1.5 F#4:.5 G4:1 B4:1", "E5:3 D5:1",
    "D5:1.5 B4:.5 G4:1 B4:1", "C5:1.5 B4:.5 A4:1 E4:1", "G4:1 A4:1 B4:1 E5:1", "D5:2 A4:1 -:1",
    "G5:1.5 F#5:.5 E5:1 B4:1", "D5:3 -:1", "E5:1.5 D5:.5 C5:1 G4:1", "B4:3 -:1",
    "C5:1 E5:1 A5:1.5 G5:.5", "F#5:2 D5:1 B4:1", "E5:1.5 D5:.5 E5:1 G5:1", "E5:2 D5:1 -:1",
    "-:1 B5:.5 G5:.5 E5:2", "-:1 A5:.5 F#5:.5 D5:2", "-:1 F#5:.5 D5:.5 A4:2", "-:1 G5:.5 D5:.5 B4:2",
    "C5:1.5 B4:.5 A4:1 E4:1", "G4:3 -:1", "-:4", "-:4",
]
# Which chord note the harp plays on each half beat: up, and gently back.
HARP = [0, 1, 2, 3, 4, 3, 2, 3]
LENGTH = round(len(CHORDS) * BEATS_PER_BAR * BEAT * RATE)


def pitch(name):
    """Hz of a note such as F#4."""
    letter, sharp, octave = re.fullmatch(r"([A-G])(#?)(\d)", name).groups()
    semitone = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}[letter] + len(sharp)
    return 440 * 2 ** ((int(octave) - 4) + (semitone - 9) / 12)


class Track:
    """A stereo recording that goes round in a circle."""

    def __init__(self):
        self.samples = np.zeros((LENGTH, 2))

    def add(self, beat, x, gain, pan=0.0):
        """Mixes `x` in from `beat` on; `pan` from -1, left, to 1, right."""
        at = (round(beat * BEAT * RATE) + np.arange(len(x))) % LENGTH
        angle = (pan + 1) * np.pi / 4
        self.samples[at, 0] += x * gain * np.cos(angle)
        self.samples[at, 1] += x * gain * np.sin(angle)


def swell(t, length, rise, fall):
    """Loudness of a held note: rises over `rise` seconds, falls over `fall` seconds after `length`."""
    up = np.clip(t / rise, 0, 1)
    down = np.clip((length + fall - t) / fall, 0, 1)
    return np.sin(up * np.pi / 2) ** 2 * np.sin(down * np.pi / 2) ** 2


@cache
def harp(freq):
    """A plucked string: higher partials die first."""
    t = times(2.6)
    return sum(sine(k * freq * t) * decay(t, 0.5 / k) / k ** 1.7 for k in range(1, 6)) * np.minimum(t / 0.004, 1)


@cache
def bell(freq):
    """A music box: a clear note with a short glint above it."""
    t = times(3.2)
    glint = 0.25 * sine(4 * freq * t) * decay(t, 0.09) + 0.2 * sine(2 * freq * t) * decay(t, 0.3)
    return (sine(freq * t) * decay(t, 0.6) + glint) * np.minimum(t / 0.003, 1)


def flute(freq, seconds):
    """A soft held whistle, whose vibrato comes in late."""
    t = times(seconds + 0.25)
    vibrato = 0.004 * np.clip((t - 0.35) / 0.5, 0, 1) * np.sin(2 * np.pi * 4.8 * t)
    phase = np.cumsum(freq * (1 + vibrato)) / RATE
    return (0.8 * sine(phase) + 0.2 * triangle(phase) + 0.12 * sine(2 * phase)) * swell(t, seconds, 0.07, 0.25)


@cache
def pad(freq, seconds, detune):
    """Soft strings far behind: few partials, slightly out of tune with the other side."""
    t = times(seconds + 1.2)
    phase = freq * detune * t
    return sum(sine(k * phase + 0.13 * k) / k ** 2.2 for k in range(1, 5)) * swell(t, seconds, 1.0, 1.2)


@cache
def bass(freq, seconds):
    t = times(seconds + 0.3)
    # The octave above is what small speakers can still play.
    return (sine(freq * t) + 0.35 * sine(2 * freq * t)) * swell(t, seconds, 0.03, 0.3) * decay(t, 1.4)


def room(track, rng):
    """The echo of a wide hall, going round with the track."""
    t = times(2.8)
    tail = rng.normal(size=(len(t), 2)) * (decay(t, 0.38) * np.minimum(t / 0.02, 1))[:, None]
    spectrum = np.fft.rfft(tail, LENGTH, axis=0)
    freqs = np.fft.rfftfreq(LENGTH, 1 / RATE)
    # Dark, and without the lows, which would blur the bass.
    spectrum *= ((freqs / 200) ** 2 / (1 + (freqs / 200) ** 2) / (1 + (freqs / 2500) ** 2))[:, None]
    spectrum /= np.sqrt((tail ** 2).sum(axis=0))
    return np.fft.irfft(np.fft.rfft(track, axis=0) * spectrum, LENGTH, axis=0)


def melody_notes():
    """(bar, beat within the piece, beats, name) of every note."""
    for bar, line in enumerate(MELODY):
        beat = bar * BEATS_PER_BAR
        for part in line.split():
            name, beats = part.split(":")
            if name != "-":
                yield bar, beat, float(beats), name
            beat += float(beats)
        assert beat == (bar + 1) * BEATS_PER_BAR, f"Bar {bar + 1} of the melody has the wrong length: {line}"


def compose():
    assert len(MELODY) == len(CHORDS)
    rng = np.random.default_rng(72)
    dry, wet = Track(), Track()

    def play(beat, x, gain, pan, echo):
        dry.add(beat, x, gain, pan)
        wet.add(beat, x, gain * echo, pan)

    for bar, chord in enumerate(CHORDS):
        low, *notes = chord.split()
        start = bar * BEATS_PER_BAR
        for half, pick in enumerate(HARP):
            # A hand is never quite even.
            late = rng.uniform(0, 0.012) / BEAT
            strength = (1.0 if half == 0 else 0.7) * rng.uniform(0.85, 1.1)
            # The lowest harp note of a bar is the chord's root, an octave above the bass.
            name = pitch(low) * 2 if pick == 0 else pitch(notes[pick - 1])
            play(start + half / 2 + late, harp(name), 0.2 * strength, -0.35 + 0.2 * pick, 0.6)
        for note in notes:
            for side, detune in ((-0.9, 0.9985), (0.9, 1.0015)):
                play(start, pad(pitch(note), BEATS_PER_BAR * BEAT, detune), 0.05, side, 0.5)
        play(start, bass(pitch(low), 2.5 * BEAT), 0.3, 0, 0.1)
        play(start + 2.5, bass(pitch(low), 1.4 * BEAT), 0.18, 0, 0.1)

    for bar, beat, beats, name in melody_notes():
        # The theme on a music box, then on a flute with the box an octave above; the end on the box alone.
        if 8 <= bar < 24:
            play(beat, flute(pitch(name), beats * BEAT * 0.95), 0.2, 0.1, 0.8)
            if beats >= 1:
                play(beat, bell(2 * pitch(name)), 0.05, -0.3, 1)
        else:
            play(beat, bell(pitch(name)), 0.3, 0.1, 0.9)

    mix = dry.samples + 0.8 * room(wet.samples, rng)
    mix -= mix.mean(axis=0)
    return mix * PEAK / np.abs(mix).max()


def main():
    x = compose()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    # bitexact: the same score gives the same file, so git sees no change.
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT)],
                   input=x.astype("<f4").tobytes(), check=True)
    print(f"{OUT.name}: {len(x) / RATE:.2f} s, peak {np.abs(x).max():.2f}")


if __name__ == "__main__":
    main()
