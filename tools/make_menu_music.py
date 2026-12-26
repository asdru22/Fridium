"""Writes the menu's music, assets/music/menu.ogg, synthesized from the score below: the voices
of an old console, playing something calm.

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

from make_sounds import RATE, decay, sweep, times, triangle

OUT = Path(__file__).resolve().parent.parent / "assets" / "music" / "menu.ogg"
# An easy walk, and a whole number of samples per beat.
BPM = 100
BEAT = 60 / BPM
BEATS_PER_BAR = 4
# Loudest sample of the file.
PEAK = 0.95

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
    # Rest: calmer, leading back to the start.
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
# Which chord note the arpeggio plays on each half beat: up, and gently back.
ARPEGGIO = [0, 1, 2, 3, 4, 3, 2, 3]
# The rest is by section of eight bars: the theme, the theme again, the middle, the rest.
# What the bass plays in a bar: beat, beats, octaves above the chord's bass note. Held at the end, where it breathes.
WALK = [(0, 1.4, 0), (1.5, 0.4, 0), (2, 0.9, 1), (3, 0.4, 0), (3.5, 0.4, 1)]
BASS = [WALK, WALK, WALK, [(0, 3.8, 0)]]
# How much of its turn the melody's square wave is up: thin for the theme, hollow and rounder for the middle.
DUTY = [0.25, 0.25, 0.5, 0.25]
# Beats of a bar each drum plays on.
KICK = [(0, 2), (0, 2, 2.5), (0, 2, 2.5), (0,)]
SNARE = [(), (1, 3), (1, 3), ()]
HAT = [(0.5, 1.5, 2.5, 3.5)] * 4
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


@cache
def pulse_table(duty, partials):
    """One turn of a square wave that is up for `duty` of it, made of so few partials that none is above hearing and
    folds back as a wrong note. The highest are softened."""
    turn = np.arange(2048) / 2048
    return sum(np.sin(np.pi * k * duty) / k * np.cos(2 * np.pi * k * turn) / (1 + (k / partials) ** 2)
               for k in range(1, partials + 1))


def pulse(phase, freq, duty):
    """The console's square voice: a `duty` of 0.5 is hollow, less is thinner and more nasal."""
    table = pulse_table(duty, int(min(9000 / freq, 40)))
    return table[(phase * len(table)).astype(int) % len(table)]


def stepped(x, steps=16):
    """Only `steps` levels between 0 and 1, as the console's volume had."""
    return np.round(x * (steps - 1)) / (steps - 1)


def closed(t, seconds):
    """Opens and closes a note of `seconds` without a click."""
    return np.clip(t / 0.003, 0, 1) * np.clip((seconds - t) / 0.01, 0, 1)


@cache
def arpeggio(freq):
    """A thin short square."""
    t = times(0.45)
    return pulse(freq * t, freq, 0.125) * stepped(decay(t, 0.09)) * closed(t, 0.45)


def lead(freq, seconds, duty):
    """The voice of the melody: strong at first, then held softer, with a vibrato that comes in late."""
    t = times(seconds)
    vibrato = 0.005 * np.clip((t - 0.25) / 0.3, 0, 1) * np.sin(2 * np.pi * 5.5 * t)
    phase = np.cumsum(freq * (1 + vibrato)) / RATE
    return pulse(phase, freq, duty) * stepped(0.45 + 0.55 * decay(t, 0.14)) * decay(t, 1.5) * closed(t, seconds)


@cache
def pad(freq, seconds, detune):
    """Soft chords far behind, slightly out of tune with the other side."""
    t = times(seconds + 0.5)
    rise, fall = np.clip(t / 0.4, 0, 1), np.clip((seconds + 0.5 - t) / 0.5, 0, 1)
    return triangle(freq * detune * t) * np.sin(rise * np.pi / 2) ** 2 * np.sin(fall * np.pi / 2) ** 2


@cache
def bass(freq, seconds):
    """The console's triangle, whose sixteen levels give it its buzz."""
    t = times(seconds)
    return (2 * stepped((triangle(freq * t) + 1) / 2) - 1) * closed(t, seconds)


@cache
def kick():
    t = times(0.16)
    return triangle(sweep(t, 170, 48, 0.02)) * decay(t, 0.04) * closed(t, 0.16)


def noise(rng, t, rate):
    """The console's noise: a new random level `rate` times a second. Lower is darker."""
    return rng.choice([-1.0, 1.0], int(t[-1] * rate) + 1)[(t * rate).astype(int)]


def snare(rng):
    t = times(0.14)
    return noise(rng, t, 7000) * stepped(decay(t, 0.025)) * closed(t, 0.14)


def hat(rng):
    t = times(0.05)
    return noise(rng, t, 16000) * stepped(decay(t, 0.01)) * closed(t, 0.05)


def room(track, rng):
    """The echo of a small room, going round with the track."""
    t = times(1.2)
    tail = rng.normal(size=(len(t), 2)) * (decay(t, 0.14) * np.minimum(t / 0.01, 1))[:, None]
    spectrum = np.fft.rfft(tail, LENGTH, axis=0)
    freqs = np.fft.rfftfreq(LENGTH, 1 / RATE)
    # Dark, and without the lows, which would blur the bass.
    spectrum *= ((freqs / 250) ** 2 / (1 + (freqs / 250) ** 2) / (1 + (freqs / 3000) ** 2))[:, None]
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
    assert len(MELODY) == len(CHORDS) == 8 * len(KICK)
    rng = np.random.default_rng(72)
    dry, wet = Track(), Track()

    def play(beat, x, gain, pan, echo):
        dry.add(beat, x, gain, pan)
        wet.add(beat, x, gain * echo, pan)

    for bar, chord in enumerate(CHORDS):
        low, *notes = chord.split()
        start, section = bar * BEATS_PER_BAR, bar // 8
        for half, pick in enumerate(ARPEGGIO):
            # The lowest note of a bar is the chord's root, an octave above the bass.
            name = pitch(low) * 2 if pick == 0 else pitch(notes[pick - 1])
            play(start + half / 2, arpeggio(name), 0.17 if half % 4 == 0 else 0.13, -0.4, 0.5)
            # Repeated by a quieter voice on the other side, as consoles faked an echo.
            play(start + half / 2 + 0.75, arpeggio(name), 0.05, 0.6, 0.5)
        for note in notes:
            for side, detune in ((-0.9, 0.9985), (0.9, 1.0015)):
                play(start, pad(pitch(note), BEATS_PER_BAR * BEAT, detune), 0.04, side, 0.5)
        for beat, beats, octaves in BASS[section]:
            play(start + beat, bass(pitch(low) * 2 ** octaves, beats * BEAT), 0.26, 0, 0)
        for beat in KICK[section]:
            play(start + beat, kick(), 0.4, 0, 0)
        for beat in SNARE[section]:
            play(start + beat, snare(rng), 0.09, 0.1, 0.6)
        for beat in HAT[section]:
            play(start + beat, hat(rng), 0.045, 0.3, 0.2)

    for bar, beat, beats, name in melody_notes():
        x = lead(pitch(name), beats * BEAT * 0.94, DUTY[bar // 8])
        play(beat, x, 0.24, 0.1, 0.5)
        play(beat + 0.75, x, 0.07, -0.5, 0.5)

    mix = dry.samples + 0.45 * room(wet.samples, rng)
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
