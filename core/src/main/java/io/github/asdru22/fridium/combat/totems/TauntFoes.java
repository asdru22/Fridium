package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.TotemAction;

/**
 * Taunts every foe within the totem's radius onto the totem for {@code seconds}, renewed each period, so
 * {@code seconds} should be a little longer than the totem's period: foes in reach strike nothing else while it stands.
 * A stronger totem reaches further.
 */
public record TauntFoes(float seconds) implements TotemAction {
    public TauntFoes {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void act(Pulse pulse) {
        Taunting.taunt(pulse.targets(), pulse.totem(), pulse.at(), pulse.radius(), seconds);
    }

    @Override
    public float reach(float radius, float power) {
        return radius * power;
    }
}
