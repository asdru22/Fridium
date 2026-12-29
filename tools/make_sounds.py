"""Writes the game's sound effects into assets/sounds/, each synthesized from the recipe below.

Run by hand after changing a recipe, never by the build: python tools/make_sounds.py [name ...]
Needs numpy, and ffmpeg on the PATH. With names, such as combat/hit, only those are written.

A recipe is a function that takes a random generator and returns samples from -1 to 1. It is registered with
@sound(name, variants): several variants become name_0.ogg, name_1.ogg, ... and the game picks one at random.
The game also shifts the pitch of every play, so variants need to differ in character and not in pitch.
Files are mono, as only mono sounds can be panned.
"""
import subprocess
import sys
import zlib
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "assets" / "sounds"
# Loudest sample of every file, leaving room for several sounds at once. "level" makes one quieter than the others.
PEAK = 0.7
RECIPES = {}


def sound(name, variants=1, level=1.0):
    def register(recipe):
        RECIPES[name] = (recipe, variants, level)
        return recipe

    return register


def times(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def decay(t, half):
    """Falls to half every `half` seconds."""
    return 0.5 ** (t / half)


def sweep(t, start, end, half):
    """Phase, in turns, of a tone gliding from `start` to `end` Hz, half of the way every `half` seconds."""
    return np.cumsum(end + (start - end) * decay(t, half)) / RATE


def sine(phase):
    return np.sin(2 * np.pi * phase)


def triangle(phase):
    return 4 * np.abs(phase % 1 - 0.5) - 1


def hiss(rng, t):
    return rng.uniform(-1, 1, len(t))


def bump(t, at, spread):
    """Swells to 1 at `at` seconds and falls again, about `spread` seconds either way."""
    return np.exp(-((t - at) / spread) ** 2)


def swoosh(rng, t, at, spread, low, high, width=0.5):
    """Air rushing past: loudest and highest at `at` seconds, going from `low` to `high` Hz and back."""
    near = bump(t, at, spread)
    freq = low + (high - low) * near
    # Filtered twice, or enough of the noise above stays to make it a hiss.
    return loudest(band(band(hiss(rng, t), freq, width), freq, width) * near)


def ring(t, partials, half):
    """Struck metal or stone: tones at the given Hz that do not fit together, higher ones dying sooner."""
    return loudest(sum(sine(f * t) * decay(t, half * partials[0] / f) / (i + 1) for i, f in enumerate(partials)))


def after(x, seconds, length):
    """`x` starting `seconds` later, in `length` samples."""
    out = np.zeros(length)
    start = int(seconds * RATE)
    part = x[:length - start]
    out[start:start + len(part)] = part
    return out


def crackle(rng, t, count, until, freq):
    """`count` tiny pops at random moments before `until` seconds, as fire or breaking things make."""
    out = np.zeros_like(t)
    for start in rng.uniform(0, until, count):
        since = np.maximum(t - start, 0)
        out += rng.uniform(0.4, 1) * (t >= start) * decay(since, 0.004) * hiss(rng, t)
    return loudest(band(out, freq, 0.8))


def band(x, freq, width):
    """Keeps what is around `freq` Hz, a number or one per sample; a smaller `width` rings more at it."""
    f = 2 * np.sin(np.pi * np.broadcast_to(freq, x.shape) / RATE)
    out, low, mid = np.empty_like(x), 0.0, 0.0
    for i in range(len(x)):
        low += f[i] * mid
        mid += f[i] * (x[i] - low - width * mid)
        out[i] = mid
    return out


def loudest(x):
    """Scaled to reach 1, so layers mix by the numbers written in the recipe."""
    return x / np.abs(x).max()


def note(t, freq, half, at=0.0):
    """A soft plucked note starting `at` seconds in: for sounds that carry a tune."""
    since = np.maximum(t - at, 0)
    tone = 0.75 * sine(freq * since) + 0.25 * triangle(freq * since) + 0.2 * sine(2 * freq * since) * decay(since, half / 2)
    return tone * decay(since, half) * np.clip((t - at) / 0.004, 0, 1)


def knock_on(t):
    """Wood hit once."""
    return triangle(sweep(t, 260, 120, 0.02)) * decay(t, 0.03)


def creak(t, start, end, freq):
    """Dry wood turning: clicks `start` to `end` a second, ringing at `freq` Hz."""
    phase = np.cumsum(np.linspace(start, end, len(t))) / RATE
    clicks = np.diff(np.floor(phase), prepend=0.0)
    return loudest(band(clicks, freq, 0.25))


@sound("combat/hit", variants=3)
def hit(rng):
    """A blow landing on a body: a low thud and a muffled slap, then a wet squelch. No clear note and nothing bright,
    which sound like wood."""
    t = times(0.28)
    thud = sine(sweep(t, rng.uniform(120, 150), 42, 0.025)) * decay(t, 0.045)
    slap = band(rng.uniform(-1, 1, len(t)), rng.uniform(420, 560), 0.9) * decay(t, 0.022)
    # Wet: a few soft bursts just after the blow, each sliding down.
    squelch = np.zeros_like(t)
    for start in np.cumsum(rng.uniform(0.014, 0.032, 4)):
        since = np.maximum(t - start, 0)
        burst = np.minimum(since / 0.004, 1) * decay(since, 0.014)
        squelch += burst * band(rng.uniform(-1, 1, len(t)), 280 + rng.uniform(700, 1100) * decay(since, 0.02), 0.35)
    mix = 0.9 * loudest(thud) + 0.75 * loudest(slap) + 0.5 * loudest(squelch) * decay(t, 0.07)
    # The first moments swell instead of clicking, and overdriving thickens it.
    return np.tanh(1.8 * mix * np.minimum(t / 0.003, 1))


@sound("combat/hurt", variants=2)
def hurt(rng):
    """The player's own hero hit: the same blow, deeper and with a second thud, to stand out from the others."""
    t = times(0.36)
    deep = sine(sweep(t, 95, 38, 0.04)) * decay(t, 0.07)
    second = after(sine(sweep(t, 80, 36, 0.03)) * decay(t, 0.05), 0.1, len(t))
    return np.tanh(1.6 * (0.7 * after(hit(rng), 0, len(t)) + 0.9 * deep + 0.6 * second))


@sound("combat/crit", variants=2, level=0.75)
def crit(rng):
    """Heard over the hit of a critical one: a sharp crunch."""
    t = times(0.22)
    snap = band(hiss(rng, t), 1900 + 1500 * decay(t, 0.02), 0.5) * decay(t, 0.018)
    crunch = crackle(rng, t, 9, 0.07, 1300)
    punch = sine(sweep(t, 260, 70, 0.018)) * decay(t, 0.03)
    return np.tanh(1.5 * (0.7 * loudest(snap) + 0.6 * crunch * decay(t, 0.05) + 0.8 * punch))


@sound("combat/block", variants=2, level=0.7)
def block(rng):
    """A blow stopped by a shield: a short clang over a thump."""
    t = times(0.32)
    base = rng.uniform(400, 460)
    clang = ring(t, [base * f for f in (1, 1.63, 2.41, 3.77, 5.3)], 0.07)
    thump = sine(sweep(t, 180, 80, 0.02)) * decay(t, 0.03)
    return clang * np.minimum(t / 0.001, 1) + 0.8 * thump + 0.3 * loudest(band(hiss(rng, t), 2600, 0.6) * decay(t, 0.006))


@sound("combat/dodge", variants=2, level=0.45)
def dodge(rng):
    """A blow that misses."""
    t = times(0.2)
    return swoosh(rng, t, 0.06, 0.04, 700, 2600)


@sound("combat/knock", variants=2, level=0.8)
def knock(rng):
    """A blow on something that is not alive: a totem or the training dummy."""
    t = times(0.18)
    body = triangle(sweep(t, rng.uniform(230, 290), 90, 0.02)) * decay(t, 0.03)
    return 0.9 * body + 0.4 * loudest(band(hiss(rng, t), 1500, 0.7) * decay(t, 0.008))


@sound("combat/death", variants=2)
def death(rng):
    """A creature falling: the last blow, then its body dropping and a puff of dust."""
    t = times(0.6)
    drop = loudest(sine(sweep(t, 85, 34, 0.04)) * decay(t, 0.07) + 0.5 * band(hiss(rng, t), 260, 0.9) * decay(t, 0.03))
    dust = loudest(band(hiss(rng, t), 700 - 400 * t / t[-1], 1.0) * bump(t, 0.26, 0.12))
    return np.tanh(1.4 * (0.6 * after(hit(rng), 0, len(t)) + 0.9 * after(drop, 0.17, len(t)) + 0.25 * dust))


@sound("combat/hero_death")
def hero_death(rng):
    """A hero falling: a heavy drop, and two low tolls going down."""
    t = times(1.5)
    drop = sine(sweep(t, 90, 32, 0.05)) * decay(t, 0.1)
    toll = lambda f: ring(t, [f, 2 * f, 2.4 * f, 3 * f, 4.2 * f], 0.28) * np.minimum(t / 0.006, 1)
    return np.tanh(1.2 * (0.8 * drop + 0.5 * toll(146.8) + 0.55 * after(toll(110), 0.32, len(t))))


@sound("combat/break", variants=2, level=0.75)
def breaking(rng):
    """A totem falling to pieces: knocks close together, then bits scattering."""
    t = times(0.55)
    out = 0.5 * crackle(rng, t, 22, 0.35, 1700) * decay(t, 0.13)
    for start in np.cumsum(rng.uniform(0.02, 0.07, 5)) - 0.02:
        out += rng.uniform(0.4, 0.9) * after(knock(rng), start, len(t)) * 0.8
    return np.tanh(out)


@sound("attack/sword", variants=2, level=0.5)
def sword(rng):
    """A blade cutting air. Its blow lands as it starts, so it peaks early."""
    t = times(0.24)
    edge = ring(t, [2900, 4350, 6100], 0.05) * bump(t, 0.05, 0.05)
    return swoosh(rng, t, 0.05, 0.045, 450, 2300) + 0.12 * edge


@sound("attack/daggers", variants=2, level=0.42)
def daggers(rng):
    """Two quick cuts, a tenth of a second apart as the daggers strike."""
    t = times(0.24)
    return swoosh(rng, t, 0.03, 0.02, 1100, 3600) + 0.85 * swoosh(rng, t, 0.13, 0.022, 1000, 3300)


@sound("attack/orc", variants=2, level=0.5)
def orc_swing(rng):
    """A rough weapon drawn back and swung: it starts with the wind-up, so it swells toward the blow."""
    t = times(0.42)
    return swoosh(rng, t, 0.24, 0.09, 200, 1100, 0.7)


@sound("attack/brute", variants=2, level=0.65)
def brute_swing(rng):
    """The same for a heavy blade and a longer wind-up."""
    t = times(0.8)
    return swoosh(rng, t, 0.52, 0.16, 110, 620, 0.7) + 0.5 * sine(sweep(t, 45, 70, 0.3)) * bump(t, 0.52, 0.15)


@sound("projectile/arrow_launch", variants=2, level=0.6)
def arrow_launch(rng):
    """A bowstring let go, and the arrow leaving."""
    t = times(0.24)
    string = triangle(sweep(t, 330, rng.uniform(165, 185), 0.015)) * decay(t, 0.028)
    return 0.8 * string + 0.5 * swoosh(rng, t, 0.05, 0.04, 900, 2800)


@sound("projectile/arrow_impact", variants=2, level=0.5)
def arrow_impact(rng):
    t = times(0.12)
    return triangle(sweep(t, 380, 150, 0.01)) * decay(t, 0.016) + 0.5 * loudest(band(hiss(rng, t), 2000, 0.6) * decay(t, 0.006))


@sound("projectile/beam_launch", variants=2, level=0.5)
def beam_launch(rng):
    """A bolt of light: a bright tone falling fast."""
    t = times(0.26)
    phase = sweep(t, rng.uniform(1700, 1900), 330, 0.035)
    return (triangle(phase) + 0.4 * sine(phase * 1.5)) * decay(t, 0.05) * np.minimum(t / 0.002, 1)


@sound("projectile/beam_impact", variants=2, level=0.45)
def beam_impact(rng):
    t = times(0.22)
    zap = triangle(sweep(t, 900, 180, 0.02)) * decay(t, 0.03)
    return 0.7 * zap + 0.7 * crackle(rng, t, 12, 0.1, 3200) * decay(t, 0.05)


@sound("projectile/fireball_launch", variants=2, level=0.6)
def fireball_launch(rng):
    """Fire catching and rushing off."""
    t = times(0.42)
    return swoosh(rng, t, 0.1, 0.1, 160, 850, 0.8) + 0.3 * crackle(rng, t, 14, 0.3, 1800) * decay(t, 0.12)


@sound("projectile/fireball_impact", variants=2, level=0.8)
def fireball_impact(rng):
    """A small burst of fire."""
    t = times(0.5)
    boom = sine(sweep(t, 130, 36, 0.035)) * decay(t, 0.07)
    burst = loudest(band(hiss(rng, t), 180 + 900 * decay(t, 0.06), 0.9) * decay(t, 0.06))
    return np.tanh(1.5 * (0.8 * boom + 0.7 * burst + 0.25 * crackle(rng, t, 16, 0.35, 1900) * decay(t, 0.12)))


@sound("projectile/stone_launch", variants=2, level=0.45)
def stone_launch(rng):
    """A slingshot's band snapping."""
    t = times(0.16)
    snap = triangle(sweep(t, 620, 210, 0.012)) * decay(t, 0.016)
    return 0.8 * snap + 0.4 * swoosh(rng, t, 0.04, 0.03, 900, 2200)


@sound("projectile/stone_impact", variants=2, level=0.5)
def stone_impact(rng):
    t = times(0.12)
    return ring(t, [rng.uniform(820, 960), 1510, 2380], 0.012) + 0.5 * crackle(rng, t, 4, 0.05, 2200)


@sound("ability/dash", variants=2, level=0.65)
def dash(rng):
    """A body rushing past: fuller and lower than a weapon."""
    t = times(0.34)
    push = sine(sweep(t, 150, 60, 0.03)) * decay(t, 0.04)
    return swoosh(rng, t, 0.09, 0.07, 220, 1500, 0.7) + 0.35 * push


@sound("ability/brace", level=0.65)
def brace(rng):
    """Setting one's feet behind armor: a heavy plate locking in place."""
    t = times(0.6)
    plate = ring(t, [196, 319, 472, 738], 0.13) * np.minimum(t / 0.002, 1)
    thump = sine(sweep(t, 140, 55, 0.03)) * decay(t, 0.05)
    return 0.6 * plate + 0.9 * thump + 0.25 * after(loudest(band(hiss(rng, t), 2400, 0.6) * decay(t, 0.007)), 0.05, len(t))


@sound("ability/guard", level=0.65)
def guard(rng):
    """A shield swung up, then set."""
    t = times(0.6)
    plate = ring(t, [262, 427, 631, 987], 0.1) * np.minimum(t / 0.002, 1)
    thump = sine(sweep(t, 170, 70, 0.025)) * decay(t, 0.04)
    return 0.5 * swoosh(rng, t, 0.07, 0.05, 300, 1300) + after(0.6 * plate + 0.8 * thump, 0.12, len(t))


@sound("ability/judgement", level=0.6)
def judgement(rng):
    """A foe marked: a bell struck over it, and a second one below."""
    t = times(1.1)
    bell = lambda f: ring(t, [f, 2.01 * f, 2.76 * f, 4.1 * f, 5.4 * f], 0.2) * np.minimum(t / 0.002, 1)
    return 0.7 * bell(587.3) + 0.6 * after(bell(440), 0.13, len(t))


@sound("ability/taunt", variants=2, level=0.7)
def taunt(rng):
    """A challenge: two beats of a war drum."""
    t = times(0.5)
    beat = lambda f: sine(sweep(t, 2 * f, f, 0.02)) * decay(t, 0.08) + 0.4 * loudest(band(hiss(rng, t), 500, 0.8) * decay(t, 0.012))
    return np.tanh(1.3 * (0.8 * beat(82) + after(beat(74), 0.15, len(t))))


@sound("ability/totem", variants=2, level=0.75)
def totem(rng):
    """A post driven into the ground, then waking up."""
    t = times(0.8)
    drive = sine(sweep(t, 160, 48, 0.03)) * decay(t, 0.07) + 0.4 * loudest(band(hiss(rng, t), 420, 0.9) * decay(t, 0.02))
    wake = note(t, 329.6, 0.12, 0.16) + note(t, 493.9, 0.14, 0.24)
    return 0.9 * drive + 0.5 * knock_on(t) + 0.3 * wake


@sound("ability/strength", level=0.55)
def strength(rng):
    """Power gathering: a low tone rising to a push."""
    t = times(0.6)
    rise = triangle(np.cumsum(110 + 220 * (t / t[-1]) ** 1.5) / RATE) * bump(t, 0.32, 0.17)
    return 0.8 * rise + 0.5 * swoosh(rng, t, 0.34, 0.12, 200, 900, 0.7)


@sound("ability/vanish", level=0.45)
def vanish(rng):
    """Fading out of sight: air and a few high notes going up."""
    t = times(0.8)
    air = swoosh(rng, t, 0.2, 0.16, 900, 3200, 0.6)
    return 0.6 * air + 0.35 * sum(note(t, f, 0.08, 0.07 * i) for i, f in enumerate((659.3, 784, 987.8, 1318.5)))


def current(t, freq, teeth):
    """Electricity: a hard buzz at `freq` Hz, broken up by as many jumps a second as `teeth`."""
    buzz = np.sign(sine(freq * t)) * (0.6 + 0.4 * np.sign(sine(teeth * t)))
    return loudest(band(buzz, 1800, 0.9)) + 0.4 * triangle(freq * t)


@sound("ability/tripwire", level=0.45)
def tripwire(rng):
    """Arrows charged: a buzz climbing to a spark."""
    t = times(0.45)
    rise = triangle(np.cumsum(180 + 900 * (t / t[-1]) ** 2) / RATE) * bump(t, 0.24, 0.12)
    return 0.7 * rise + 0.5 * current(t, 110, 38) * bump(t, 0.2, 0.12) \
        + 0.7 * after(crackle(rng, t, 6, 0.06, 3600) * decay(t, 0.04), 0.27, len(t))


@sound("ability/wire", variants=2, level=0.6)
def wire(rng):
    """A wire snapping tight between two arrows, live at once."""
    t = times(0.7)
    zap = triangle(sweep(t, rng.uniform(1300, 1500), 140, 0.025)) * decay(t, 0.05)
    hum = current(t, 100, rng.uniform(27, 33)) * decay(t, 0.14) * np.minimum(t / 0.01, 1)
    return 0.8 * zap + 0.45 * hum + 0.6 * crackle(rng, t, 22, 0.45, 3400) * decay(t, 0.18)


@sound("ability/wire_gone", variants=2, level=0.35)
def wire_gone(rng):
    """A wire going dead: its buzz sinks, with a last few sparks."""
    t = times(0.45)
    sink = triangle(sweep(t, 420, 55, 0.07)) * decay(t, 0.09)
    return 0.8 * sink + 0.5 * crackle(rng, t, 8, 0.25, 2600) * decay(t, 0.1)


@sound("ability/charge", level=0.4)
def charge(rng):
    """Light starting to gather in a drawn bow: a thin tone climbing and fading, as the charge may be let go early."""
    t = times(0.7)
    climb = (t / t[-1]) ** 1.4
    tone = sine(np.cumsum(220 + 330 * climb) / RATE) + 0.4 * sine(np.cumsum(331 + 497 * climb) / RATE)
    return tone * bump(t, 0.32, 0.17) + 0.25 * swoosh(rng, t, 0.3, 0.14, 700, 2200, 0.6)


@sound("ability/charged", level=0.4)
def charged(rng):
    """The charge is full: a bright glint."""
    t = times(0.5)
    return note(t, 1318.5, 0.09) + 0.7 * note(t, 1975.5, 0.09, 0.05)


@sound("life/heal", level=0.4)
def heal(rng):
    """Two soft notes going up. Heard every second near a healing totem, so quiet and short."""
    t = times(0.45)
    return note(t, 523.3, 0.07) + 0.9 * note(t, 784, 0.09, 0.08)


@sound("life/revive", level=0.65)
def revive(rng):
    """A hero back on its feet: a warm chord opening upward."""
    t = times(1.4)
    chord = sum(note(t, f, 0.25, 0.09 * i) for i, f in enumerate((261.6, 329.6, 392, 523.3, 659.3)))
    return chord + 0.5 * swoosh(rng, t, 0.35, 0.22, 400, 2200, 0.6)


@sound("movement/jump", variants=2, level=0.35)
def jump(rng):
    """Feet leaving the ground."""
    t = times(0.18)
    push = sine(sweep(t, 120, 190, 0.05)) * decay(t, 0.03)
    return 0.6 * push + 0.7 * swoosh(rng, t, 0.05, 0.035, 350, 1000, 0.7)


@sound("movement/land", variants=2, level=0.55)
def land(rng):
    """Landing from a height on grass."""
    t = times(0.26)
    thud = sine(sweep(t, 130, 45, 0.02)) * decay(t, 0.045)
    return thud + 0.45 * loudest(band(hiss(rng, t), 600, 0.9) * decay(t, 0.025))


@sound("loot/chest", level=0.7)
def chest(rng):
    """The lid creaks up and knocks back, and something inside glitters."""
    t = times(1.1)
    lid = creak(t, 45, 95, 750) * bump(t, 0.16, 0.11)
    stop = after(knock_on(t) + sine(sweep(t, 150, 60, 0.02)) * decay(t, 0.04), 0.34, len(t))
    glitter = sum(note(t, f, 0.1, 0.42 + 0.07 * i) for i, f in enumerate((784, 987.8, 1174.7, 1568)))
    return 0.55 * lid + 0.8 * stop + 0.3 * glitter


@sound("loot/drop", variants=2, level=0.35)
def drop(rng):
    """An item landing on the ground."""
    t = times(0.2)
    return knock_on(t) + 0.6 * loudest(band(hiss(rng, t), 900, 0.8) * decay(t, 0.014))


@sound("loot/item", variants=2, level=0.5)
def item(rng):
    """An item picked up."""
    t = times(0.3)
    return 0.4 * swoosh(rng, t, 0.05, 0.04, 500, 1800) + 0.7 * note(t, 440, 0.04, 0.02) + 0.8 * note(t, 659.3, 0.06, 0.08)


def clink(t, freq):
    return ring(t, [freq, 1.47 * freq, 2.09 * freq, 2.9 * freq], 0.045) * np.minimum(t / 0.001, 1)


@sound("loot/coin_drop", variants=2, level=0.3)
def coin_drop(rng):
    """Coins falling to the ground: a clink that bounces twice."""
    t = times(0.4)
    freq = rng.uniform(2100, 2500)
    return clink(t, freq) + 0.55 * after(clink(t, freq * 1.04), 0.1, len(t)) + 0.3 * after(clink(t, freq * 0.97), 0.17, len(t))


@sound("loot/coins", variants=3, level=0.45)
def coins(rng):
    """A handful of coins taken."""
    t = times(0.4)
    return sum(rng.uniform(0.5, 1) * after(clink(t, rng.uniform(2300, 3300)), at, len(t))
               for at in np.cumsum(rng.uniform(0.02, 0.055, 5)) - 0.02)


@sound("loot/xp", variants=2, level=0.28)
def xp(rng):
    """Dust drifting into the hero: faint high notes, closer and closer together."""
    t = times(1.1)
    return sum(0.7 * note(t, rng.choice((1046.5, 1174.7, 1318.5, 1568, 1760)), 0.05, at)
               for at in (0, 0.2, 0.36, 0.49, 0.59, 0.67, 0.74))


@sound("loot/level_up", level=0.8)
def level_up(rng):
    """A short fanfare."""
    t = times(1.5)
    run = sum(note(t, f, 0.12, 0.09 * i) for i, f in enumerate((392, 523.3, 659.3)))
    chord = sum(note(t, f, 0.32, 0.29) for f in (523.3, 659.3, 784, 1046.5))
    return 0.8 * run + 0.6 * chord


@sound("world/door", level=0.8)
def door(rng):
    """A heavy door: the latch, the hinges, and the way through."""
    t = times(1.3)
    latch = knock_on(t) + 0.4 * ring(t, [510, 830, 1290], 0.03)
    hinge = creak(t, 28, 60, 480) * bump(t, 0.42, 0.22)
    shut = after(sine(sweep(t, 110, 42, 0.04)) * decay(t, 0.1) + 0.4 * loudest(band(hiss(rng, t), 260, 0.9) * decay(t, 0.03)), 0.82, len(t))
    return 0.6 * latch + 0.5 * hinge + 1.0 * shut


@sound("world/game_over", level=0.85)
def game_over(rng):
    """The last hero has fallen: four slow notes down, the last one held."""
    t = times(3.4)
    tune = sum(note(t, f, half, at) + 0.5 * note(t, f / 2, half, at)
               for f, half, at in ((440, 0.22, 0), (392, 0.22, 0.38), (349.2, 0.25, 0.76), (293.7, 0.6, 1.2)))
    return tune + 0.5 * sine(sweep(t, 90, 36, 0.05)) * decay(np.maximum(t - 1.2, 0), 0.2) * (t >= 1.2)


def tick(t, freq, half=0.006):
    """A tiny dry click, the voice of the menus."""
    return triangle(sweep(t, 1.6 * freq, freq, 0.004)) * decay(t, half) * np.minimum(t / 0.0008, 1)


@sound("ui/move", level=0.2)
def ui_move(rng):
    """Another row highlighted. Heard on every row the mouse crosses, so barely there."""
    return tick(times(0.05), 880)


@sound("ui/click", level=0.4)
def ui_click(rng):
    """A button pressed or a row picked."""
    t = times(0.1)
    return tick(t, 520, 0.01) + 0.7 * after(tick(t, 780, 0.012), 0.03, len(t))


@sound("ui/refused", level=0.45)
def ui_refused(rng):
    """What the player tried cannot be done: two dull notes, the second lower."""
    t = times(0.26)
    low = lambda f: loudest(band(triangle(f * t), 500, 1.0)) * decay(t, 0.03) * np.minimum(t / 0.002, 1)
    return low(196) + after(low(155.6), 0.09, len(t))


@sound("ui/open", level=0.35)
def ui_open(rng):
    """A window unfolding."""
    t = times(0.2)
    return 0.7 * swoosh(rng, t, 0.07, 0.04, 500, 1700, 0.7) + 0.5 * after(tick(t, 660, 0.015), 0.07, len(t))


@sound("ui/close", level=0.35)
def ui_close(rng):
    """A window folding up."""
    t = times(0.18)
    return 0.7 * swoosh(rng, t, 0.04, 0.035, 350, 1200, 0.7) + 0.5 * after(tick(t, 440, 0.015), 0.08, len(t))


@sound("ui/tab", level=0.35)
def ui_tab(rng):
    """A page turned."""
    t = times(0.14)
    return 0.6 * swoosh(rng, t, 0.035, 0.025, 900, 2400, 0.7) + 0.5 * tick(t, 600, 0.01)


@sound("ui/item", variants=2, level=0.35)
def ui_item(rng):
    """An item lifted or put down in the bag."""
    t = times(0.12)
    return 0.7 * knock_on(t) + 0.4 * loudest(band(hiss(rng, t), 1300, 0.8) * decay(t, 0.01))


@sound("ui/equip", variants=2, level=0.5)
def ui_equip(rng):
    """An item worn or taken off: a buckle and leather."""
    t = times(0.3)
    buckle = ring(t, [1180, 1870, 2790], 0.03) * np.minimum(t / 0.001, 1)
    return 0.7 * knock_on(t) + 0.35 * after(buckle, 0.05, len(t)) + 0.35 * swoosh(rng, t, 0.05, 0.03, 500, 1400, 0.7)


@sound("ui/sell", level=0.5)
def ui_sell(rng):
    """An item turned into coins."""
    t = times(0.5)
    return 0.4 * knock_on(t) + sum(g * after(clink(t, f), at, len(t))
                                   for g, f, at in ((0.8, 2350, 0.03), (0.7, 2800, 0.08), (0.9, 3150, 0.15)))


@sound("ui/skill", level=0.6)
def ui_skill(rng):
    """A skill learnt: notes climbing to one that rings."""
    t = times(1.0)
    return sum(note(t, f, 0.07, 0.06 * i) for i, f in enumerate((392, 493.9, 587.3))) + note(t, 784, 0.22, 0.18) \
        + 0.5 * note(t, 1174.7, 0.2, 0.18)


def finish(x, level):
    """Fades both ends so none clicks, and sets the loudness."""
    x = x - x.mean()
    fade_in, fade_out = int(0.001 * RATE), int(0.02 * RATE)
    x[:fade_in] *= np.linspace(0, 1, fade_in)
    x[-fade_out:] *= np.linspace(1, 0, fade_out)
    return x * PEAK * level / np.abs(x).max()


def write(path, x):
    path.parent.mkdir(parents=True, exist_ok=True)
    # bitexact: the same recipe gives the same file, so git sees no change.
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "5", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(path)],
                   input=x.astype("<f4").tobytes(), check=True)


def main(names):
    for name in names or RECIPES:
        if name not in RECIPES:
            sys.exit(f"No recipe for {name}; there are: {', '.join(RECIPES)}")
        recipe, variants, level = RECIPES[name]
        for i in range(variants):
            # Seeded by name, so a new recipe changes no other sound.
            rng = np.random.default_rng([zlib.crc32(name.encode()), i])
            x = finish(recipe(rng), level)
            path = OUT / (f"{name}_{i}.ogg" if variants > 1 else f"{name}.ogg")
            write(path, x)
            print(f"{path.relative_to(OUT).as_posix()}: {len(x) / RATE:.2f} s, peak {np.abs(x).max():.2f}")


if __name__ == "__main__":
    main(sys.argv[1:])
