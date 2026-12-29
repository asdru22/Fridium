package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Gives its holder {@code amount} mana back, up to its maximum, on each kill by a hit of its own: not by its pets and
 * totems.
 */
public record ManaOnKill(double amount) implements Perk {
    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        self.getComponent(ManaComponent.class).ifPresent(mana -> mana.restore(amount));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("mana", amount);
    }
}
