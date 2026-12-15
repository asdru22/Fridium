package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: health the entity got back this tick. {@link io.github.asdru22.fridium.combat.Healing#heal} adds to it;
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} sends it to clients, which show it, and resets it.
 */
public final class HealsTakenComponent implements Component {
    public double amount;
}
