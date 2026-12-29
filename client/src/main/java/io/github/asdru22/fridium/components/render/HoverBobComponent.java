package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Draws the sprite floating {@code height} game pixels above its place, bobbing {@code amplitude} pixels above and
 * below that on a sine wave, one full bob every {@code period} seconds. The shadow stays on the ground, so the height
 * must clear it: a sprite drawn on its shadow hides it.
 */
public final class HoverBobComponent implements Component {
    public final float height, amplitude, period;

    public HoverBobComponent(float height, float amplitude, float period) {
        this.height = height;
        this.amplitude = amplitude;
        this.period = period;
    }

    /**
     * Raise in game pixels at {@code time} seconds; {@code phase} (seconds) offsets the bob so neighbours do not bob in step.
     */
    public float lift(float time, float phase) {
        return height + amplitude * (float) Math.sin((time + phase) * 2 * Math.PI / period);
    }
}
