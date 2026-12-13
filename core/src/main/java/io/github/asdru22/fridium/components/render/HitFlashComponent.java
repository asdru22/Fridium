package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Draws the entity white after a hit. {@link #intensity()} fades from 1 (solid white) to 0.
 */
public final class HitFlashComponent implements Component {
    private float duration;
    private float remaining;

    public void trigger(float seconds) {
        duration = seconds;
        remaining = seconds;
    }

    public void tick(float delta) {
        remaining = Math.max(0, remaining - delta);
    }

    public float intensity() {
        return duration <= 0 ? 0 : remaining / duration;
    }
}
