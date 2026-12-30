"""The recipes of the sounds in archive/assets/sounds/ability: taken out of tools/make_sounds.py, whose helpers they use.

Put them back there to write the sounds again.
"""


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
