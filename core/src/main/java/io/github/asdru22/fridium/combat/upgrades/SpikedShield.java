package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each hit the hero's guard blocks hurts whoever dealt it, as {@code spikes} do for a hit that lands, grown by
 * the level of its weapon.
 */
public record SpikedShield(Thorns spikes) implements BraceUpgrade {
    @Override
    public void blocked(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        spikes.grown(Combat.strength(self)).hurtBack(hits, self, attacker);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return spikes.grown(stats.strength()).args(stats);
    }
}
