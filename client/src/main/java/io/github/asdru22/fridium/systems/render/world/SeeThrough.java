package io.github.asdru22.fridium.systems.render.world;

/**
 * Opacity of one block that turns see-through while someone is behind it, such as leaves. It fades, so walking through
 * a wood does not flicker.
 */
final class SeeThrough {
    /**
     * Opacity with someone behind it: they show, and the block is still plainly there.
     */
    static final float FADED = 0.4f;
    /**
     * Seconds from opaque to {@link #FADED}, and back.
     */
    static final float FADE_TIME = 0.15f;

    private float alpha = 1;

    /**
     * Its opacity {@code delta} seconds after the last call, with someone behind it or not.
     */
    float update(boolean hiding, float delta) {
        float step = (1 - FADED) * delta / FADE_TIME;
        alpha = hiding ? Math.max(FADED, alpha - step) : Math.min(1, alpha + step);
        return alpha;
    }
}
