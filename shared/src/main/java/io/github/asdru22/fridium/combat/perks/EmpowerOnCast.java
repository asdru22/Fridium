package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * After its holder casts an ability, free or paid, the next hit it lands within {@link #SECONDS} does {@code percent}
 * percent more damage: one hit of one attack. More casts start the time over and do not add up; a hit dodged or blocked
 * does not use it up. Meant to be held through {@link WeaponHits}, so that abilities do not either.
 */
public record EmpowerOnCast(double percent) implements Perk {
    private static final float SECONDS = 10;
    private static final SavedUp READY = new SavedUp(Effects.SPELLBLADE);

    @Override
    public void onCast(HitResolver hits, World world, Entity self, double paid) {
        READY.set(self, 1, SECONDS);
    }

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return READY.of(self) > 0 ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        READY.clear(self);
    }

    @Override
    public void takenOff(Entity self) {
        READY.clear(self);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent, "seconds", (double) SECONDS);
    }
}
