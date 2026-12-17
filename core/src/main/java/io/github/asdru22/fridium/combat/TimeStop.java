package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: the one rule for an entity whose own time stands still ({@link TimeStoppedComponent}, a hero in the
 * lobby). What counts down or refills for an entity takes its seconds from {@link #delta}; what heals it asks
 * {@link #stopped}.
 */
public final class TimeStop {
    private TimeStop() {
    }

    /**
     * Whether time stands still for {@code e}, so nothing changes it on its own.
     */
    public static boolean stopped(Entity e) {
        return e.hasComponent(TimeStoppedComponent.class);
    }

    /**
     * Seconds that pass for {@code e} in a tick of {@code delta} seconds: none while its time stands still.
     */
    public static float delta(Entity e, float delta) {
        return stopped(e) ? 0 : delta;
    }
}
