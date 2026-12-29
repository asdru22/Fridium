package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a totem that can save one hero inside it from death.
 * {@link io.github.asdru22.fridium.systems.ability.SanctuarySystem} gives the heroes inside the perk that does it.
 */
public final class SanctuaryComponent implements Component {
    /**
     * Whether it has saved someone, so it saves nobody else.
     */
    public boolean spent;
}
