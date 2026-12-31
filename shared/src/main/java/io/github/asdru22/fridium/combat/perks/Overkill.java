package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.aftermaths.Spill;
import io.github.asdru22.fridium.components.combat.AftermathComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;

import java.util.Map;

/**
 * {@code percent} percent of the damage a killing hit of its holder had to spare hits each foe within {@link #REACH}
 * of the victim ({@link Spill}). That hit is not the weapon's, so held through {@link WeaponHits} it never sets
 * off another.
 */
public record Overkill(double percent) implements Perk {
    private static final HitArea REACH = HitArea.blow(new Sphere(2));

    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        if (excess <= 0) return;
        var hit = new Hit(excess * percent / 100, false, killing.hitKind());
        victim.getOrAdd(AftermathComponent.class, AftermathComponent::new).add(new Spill(self, hit, REACH));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", percent, "radius", (double) REACH.width());
    }
}
