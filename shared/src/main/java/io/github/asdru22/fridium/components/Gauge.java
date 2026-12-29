package io.github.asdru22.fridium.components;

/**
 * A value between 0 and a maximum, such as health or mana. Starts full. The maximum changes only through
 * {@link #setMax}, when equipment changes. Clients copy the server's value with {@link #set}.
 */
public abstract class Gauge {
    private double max;
    private double current;

    protected Gauge(double max) {
        this.max = max;
        this.current = max;
    }

    public double current() {
        return current;
    }

    public double max() {
        return max;
    }

    /**
     * Current value as a fraction of the maximum, from 0 to 1.
     */
    public float fraction() {
        return max <= 0 ? 0 : (float) Math.clamp(current / max, 0, 1);
    }

    /**
     * Changes the maximum, keeping the current value but clamping it to the new maximum.
     */
    public void setMax(double max) {
        this.max = max;
        set(current);
    }

    /**
     * Sets the current value, clamped to 0 and the maximum.
     */
    public void set(double value) {
        current = Math.clamp(value, 0, max);
    }
}
