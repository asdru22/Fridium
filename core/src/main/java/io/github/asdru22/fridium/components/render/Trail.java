package io.github.asdru22.fridium.components.render;

/**
 * The light "trail" of a bar: after a loss it holds the old fraction for {@link #DELAY} seconds, then drains toward the
 * current one, so each hit reads clearly. Gains show at once. Starts empty, so the first fraction shows as it is: a bar
 * built anew, as on entering a room, replays no loss.
 */
public final class Trail {
    /**
     * Seconds the trail waits after a loss before draining.
     */
    public static final float DELAY = 0.4f;

    /**
     * Fraction of the bar drained per second.
     */
    private final float speed;
    private float value;
    private float delay;

    public Trail(float speed) {
        this.speed = speed;
    }

    /**
     * Restarts the wait before draining; call on a loss.
     */
    public void hold() {
        delay = DELAY;
    }

    /**
     * Forgets the losses so far, for a change that was none: the next fraction shows as it is.
     */
    public void reset() {
        value = 0;
        delay = 0;
    }

    public void update(float delta, float fraction) {
        if (fraction >= value) {
            value = fraction;
        } else if (delay > 0) {
            delay = Math.max(0, delay - delta);
        } else {
            value = Math.max(fraction, value - speed * delta);
        }
    }

    /**
     * The fraction the trail still shows; at least the current fraction.
     */
    public float value() {
        return value;
    }
}
