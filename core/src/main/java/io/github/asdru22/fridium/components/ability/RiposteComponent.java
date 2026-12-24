package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero with Riposte ({@link io.github.asdru22.fridium.combat.upgrades.Riposte}): the hits it took or
 * blocked while braced since its last dash.
 */
public final class RiposteComponent implements Component {
    public int hits;
}
