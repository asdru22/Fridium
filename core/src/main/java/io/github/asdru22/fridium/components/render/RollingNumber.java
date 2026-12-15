package io.github.asdru22.fridium.components.render;

/**
 * A total that rolls up to its new value, easing out over {@link #ROLL_TIME} seconds, and pops each time something is
 * added. The first amount shows at once.
 */
public final class RollingNumber {
    private static final float ROLL_TIME = 0.2f;
    private static final float POP_TIME = 0.15f;

    private double from;
    private double total;
    private double shown;
    private float rollTime = ROLL_TIME;
    private float popTime = POP_TIME;

    public void add(double amount) {
        from = total == 0 ? amount : shown;
        total += amount;
        rollTime = 0;
        popTime = 0;
    }

    public void update(float delta) {
        rollTime = Math.min(rollTime + delta, ROLL_TIME);
        popTime = Math.min(popTime + delta, POP_TIME);
        float p = 1 - rollTime / ROLL_TIME;
        shown = total - (total - from) * p * p * p; // ease-out cubic
    }

    /**
     * The value shown now, rounded.
     */
    public long shown() {
        return Math.round(shown);
    }

    /**
     * From 1 just after an add down to 0, easing out: how much the number is popped.
     */
    public float pop() {
        float p = 1 - popTime / POP_TIME;
        return p * p;
    }
}
