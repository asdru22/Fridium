package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.SanctuaryComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Keeps its holder at 1 health through a killing hit, spending the rescue of the first of {@code domes} that still has
 * one. Holders share the domes, so each saves only one of them, even from hits of the same tick.
 */
public record Rescue(List<SanctuaryComponent> domes) implements Perk {
    @Override
    public boolean survives(Entity self, Entity attacker, Hit fatal) {
        for (var dome : domes) {
            if (dome.spent) continue;
            dome.spent = true;
            return true;
        }
        return false;
    }
}
