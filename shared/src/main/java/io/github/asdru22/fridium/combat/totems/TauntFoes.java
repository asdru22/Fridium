package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Taunts every foe in the totem's reach onto the totem for {@code seconds}, renewed each period, so
 * {@code seconds} should be a little longer than the totem's period: foes in reach strike nothing else while it stands.
 * A stronger totem reaches further.
 */
public record TauntFoes(float seconds) implements TotemAction {
    public TauntFoes {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void act(Pulse pulse) {
        Taunting.taunt(pulse.targets(), pulse.totem(), pulse.middle(), pulse.reach(), seconds);
    }

    @Override
    public ReachShape reach(ReachShape reach, float power) {
        return reach.scaled(power);
    }
}
