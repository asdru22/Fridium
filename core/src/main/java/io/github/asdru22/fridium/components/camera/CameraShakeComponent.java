package io.github.asdru22.fridium.components.camera;

import io.github.asdru22.fridium.ecs.Component;

/**
 * On the {@link CameraTargetComponent}: shakes the camera after it is hit. {@link #strength()} is the current shake radius in
 * world pixels, fading linearly to 0. {@link io.github.asdru22.fridium.systems.camera.CameraSystem} ticks and applies it.
 */
public final class CameraShakeComponent implements Component {
    private float duration;
    private float remaining;
    private float magnitude;

    /**
     * Starts a shake of {@code pixels} radius for {@code seconds}. A stronger shake already running is kept.
     */
    public void trigger(float pixels, float seconds) {
        if (strength() > pixels) return;
        magnitude = pixels;
        duration = seconds;
        remaining = seconds;
    }

    public void tick(float delta) {
        remaining = Math.max(0, remaining - delta);
    }

    public float strength() {
        return duration <= 0 ? 0 : magnitude * remaining / duration;
    }
}
