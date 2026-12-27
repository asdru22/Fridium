package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Hurts back whoever hits its holder, by {@code amount} damage with no knockback, wherever they stand. The hit back
 * goes through {@link HitResolver#hitBack}, so it can be dodged, never lands on an ally, keeps nobody from being hit
 * by anything else, and is never answered by another hit back: two holders cannot hurt each other forever.
 */
public record Thorns(double amount) implements Perk {
    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        hurtBack(hits, self, attacker);
    }

    /**
     * Hurts {@code attacker}, who just hit {@code self}, if it can be hit; null for a hit nobody dealt.
     */
    public void hurtBack(HitResolver hits, Entity self, Entity attacker) {
        hits.hitBack(self, attacker, new Hit(amount, false, Hit.Kind.MAGIC));
    }

    /**
     * These as an ability of a hero of {@code strength} gives them.
     */
    public Thorns grown(Strength strength) {
        return new Thorns(amount * strength.damage());
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", amount);
    }
}
