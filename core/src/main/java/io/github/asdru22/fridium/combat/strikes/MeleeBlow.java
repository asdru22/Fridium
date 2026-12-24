package io.github.asdru22.fridium.combat.strikes;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.StrikeBlow;

/**
 * The striker's own attack, landing on the target at once.
 */
public record MeleeBlow() implements StrikeBlow {
    @Override
    public void deliver(Delivery d) {
        Combat.attack(d.striker(), d.rng()).ifPresent(hit ->
            d.hits().land(d.striker(), d.target(), hit, d.direction(), d.knockback()));
    }
}
