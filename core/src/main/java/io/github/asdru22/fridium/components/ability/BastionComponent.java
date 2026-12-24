package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.upgrades.Bastion;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero whose Guard covers the allies behind it: what was blocked since it was raised.
 * {@link io.github.asdru22.fridium.systems.ability.BastionSystem} gives those allies their cover, and lands the burst
 * and removes this once the guard is {@link #over}.
 */
public final class BastionComponent implements Component {
    public final Bastion bastion;
    /**
     * Damage kept off the hero and the allies it covers, before their defense.
     */
    public double blocked;
    /**
     * Whether the guard has ended, so what was blocked bursts out.
     */
    public boolean over;

    public BastionComponent(Bastion bastion) {
        this.bastion = bastion;
    }
}
