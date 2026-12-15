package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.Gauge;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: seconds a replica that does not last, such as a totem, has left out of its whole lifetime, copied from
 * snapshots. Its {@link io.github.asdru22.fridium.components.render.OverheadBarComponent} shows it.
 */
public final class LifetimeComponent extends Gauge implements Component {
    /**
     * Starts with all of {@code lifetime} seconds left.
     */
    public LifetimeComponent(double lifetime) {
        super(lifetime);
    }
}
