package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HastenedComponent;
import io.github.asdru22.fridium.components.combat.SlowedComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: the one rule for whom time passes slower ({@link SlowedComponent}) or faster ({@link HastenedComponent}):
 * how fast a mob walks, waits between its attacks and winds them up, and how fast a projectile flies along its way. What was announced to players as already
 * under way, such as a rush that runs, keeps its speed, and so does the time an effect lasts.
 */
public final class Pace {
    private Pace() {
    }

    /**
     * Share of its usual speed {@code e} does things at: 1 unless it is slowed or hastened.
     */
    public static float of(Entity e) {
        return e.getComponent(SlowedComponent.class).map(SlowedComponent::pace).orElse(1f)
            * e.getComponent(HastenedComponent.class).map(HastenedComponent::pace).orElse(1f);
    }

    /**
     * Seconds that pass for {@code e} in a tick of {@code delta} seconds.
     */
    public static float delta(Entity e, float delta) {
        return delta * of(e);
    }
}
