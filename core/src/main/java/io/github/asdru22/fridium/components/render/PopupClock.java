package io.github.asdru22.fridium.components.render;

/**
 * Timing of a popup, in seconds: it merges new hits for {@link #MERGE_WINDOW} after the last one, then fades out over
 * {@link #FADE_TIME}. Also eases the lift as it first appears.
 */
public final class PopupClock {
    public static final float MERGE_WINDOW = 0.55f;
    private static final float FADE_TIME = 0.5f;
    private static final float EMERGE_TIME = 0.18f;

    private float sinceHit;
    private float age;

    /**
     * Something was added: keep merging for another {@link #MERGE_WINDOW}.
     */
    public void hit() {
        sinceHit = 0;
    }

    public void update(float delta) {
        sinceHit += delta;
        age += delta;
    }

    /**
     * Whether the next hit on the target adds to this popup instead of starting a new one.
     */
    public boolean merging() {
        return sinceHit < MERGE_WINDOW;
    }

    public boolean finished() {
        return sinceHit >= MERGE_WINDOW + FADE_TIME;
    }

    /**
     * From 0 to 1, easing out, over the popup's first moments: lifts it as it appears.
     */
    public float emerge() {
        float p = 1 - Math.min(age / EMERGE_TIME, 1);
        return 1 - p * p * p;
    }

    /**
     * 0 while merging, then from 0 to 1 while fading out. Drives the rise.
     */
    public float fade() {
        return Math.clamp((sinceHit - MERGE_WINDOW) / FADE_TIME, 0f, 1f);
    }

    public float alpha() {
        float f = fade();
        return 1 - f * f;
    }
}
