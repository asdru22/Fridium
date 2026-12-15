package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Client side, on what is left of an item the client's own hero picked up: it no longer mirrors a server entity, and
 * {@link io.github.asdru22.fridium.systems.render.PickupFlightSystem} flies it into {@link #hero} until it vanishes.
 */
public final class PickupFlightComponent implements Component {
    /**
     * The hero replica it flies to.
     */
    public final Entity hero;
    /**
     * Seconds since it took off.
     */
    public float age;

    public PickupFlightComponent(Entity hero) {
        this.hero = hero;
    }
}
