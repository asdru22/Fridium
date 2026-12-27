package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero with {@link io.github.asdru22.fridium.combat.perks.AttackTwice}: how far it is to the next attack
 * made twice.
 */
public final class AttackCountComponent implements Component {
    /**
     * Attacks made since the last one made twice.
     */
    public int attacks;
}
