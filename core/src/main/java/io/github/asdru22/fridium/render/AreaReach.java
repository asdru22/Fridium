package io.github.asdru22.fridium.render;

import com.badlogic.gdx.math.MathUtils;

/**
 * Client side: what every shape showing an area effect's reach shares, a circle on the floor
 * ({@link io.github.asdru22.fridium.components.render.AreaIndicatorComponent}) or a dome
 * ({@link io.github.asdru22.fridium.components.render.DomeIndicatorComponent}): its radius, and how strongly it shows
 * as it fades in and, if it pulses, throbs. Set in place by its component's {@code net.sync} field, aged by
 * {@link io.github.asdru22.fridium.systems.render.RenderSystem}.
 */
public final class AreaReach {
    /**
     * Seconds a shape takes to fade in.
     */
    private static final float FADE_IN = 0.12f;
    /**
     * Pulses per second of a shape's opacity.
     */
    private static final float PULSE = 2.5f;

    /**
     * Radius on the floor in tiles.
     */
    public float radius;
    /**
     * Whether its opacity throbs; steady when false.
     */
    public boolean pulse;
    /**
     * Seconds since it appeared, for fading in and pulsing.
     */
    public float age;

    /**
     * How much of its colours' opacity shows now, 0 to 1: rising as it fades in, then throbbing between 0.6 and 1 if
     * it pulses.
     */
    public float opacity() {
        float fade = Math.min(1, age / FADE_IN);
        return fade * (pulse ? 0.8f + 0.2f * MathUtils.sin(age * PULSE * MathUtils.PI2) : 1);
    }
}
