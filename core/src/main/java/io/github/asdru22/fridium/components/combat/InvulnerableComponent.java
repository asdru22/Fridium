package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Invulnerability frames: while {@link #active()}, attacks skip the entity.
 */
public final class InvulnerableComponent implements Component {
    private float remaining;

    public void grant(float seconds) {
        remaining = Math.max(remaining, seconds);
    }

    public void tick(float delta) {
        remaining = Math.max(0, remaining - delta);
    }

    public boolean active() {
        return remaining > 0;
    }
}
