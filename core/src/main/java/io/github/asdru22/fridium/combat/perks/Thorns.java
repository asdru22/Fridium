package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Hurts back whoever hits its holder, by {@code amount} damage with no knockback, wherever they stand. The hit back
 * goes through {@link HitResolver} like any other, so it can be dodged and never lands on an ally. Two holders cannot
 * hurt each other back forever: the first hit's target is invulnerable to its attacker by the time the hit back would answer it.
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
        if (attacker == null || !hits.canHit(self, attacker)) return;
        hits.land(self, attacker, new Hit(amount, false, Hit.Kind.MAGIC), new Vector2(), 0);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", amount);
    }
}
