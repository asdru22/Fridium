package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Draws the sprite bobbing up and down on a sine wave, shadow left on the ground: {@code amplitude} game pixels
 * above and below its place, one full bob every {@code period} seconds.
 */
public final class HoverBobComponent implements Component {
    public final float amplitude, period;

    public HoverBobComponent(float amplitude, float period) {
        this.amplitude = amplitude;
        this.period = period;
    }

    /**
     * Height in game pixels at {@code time} seconds; {@code phase} (seconds) offsets it so neighbours do not bob in step.
     */
    public float lift(float time, float phase) {
        return amplitude * (float) Math.sin((time + phase) * 2 * Math.PI / period);
    }
}
