package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Stores {@code percent} percent of the damage each hit does to its holder, after defense and shields, and adds all of it
 * to the next hit its holder lands: one hit, so neither the other strikes of an attack nor the other foes it reaches get
 * any, and one dodged or blocked keeps it. Added after the holder's own stats and crits, before the foe's defense. At most
 * {@link #MOST} percent of the holder's max health is stored, and it is lost {@link #SECONDS} after the last hit taken.
 * Meant to be held through {@link WeaponHits}.
 */
public record StoreDamage(double percent) implements Perk {
    /**
     * A share of max health, so it keeps up with the damage of deeper mobs as the health of armor does.
     */
    private static final double MOST = 25;
    private static final float SECONDS = 8;
    private static final SavedUp STORED = new SavedUp(Effects.RETALIATION);

    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        double more = landed.amount() * percent / 100;
        if (more <= 0) return;
        double most = self.getComponent(StatsComponent.class).map(StoreDamage::most).orElse(0.0);
        double stored = Math.min(most, STORED.of(self) + more);
        if (stored > 0) STORED.set(self, (float) stored, SECONDS);
    }

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return hit.withAmount(hit.amount() + STORED.of(self));
    }

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        STORED.clear(self);
    }

    @Override
    public void takenOff(Entity self) {
        STORED.clear(self);
    }

    private static double most(StatsComponent stats) {
        return stats.value(Stat.MAX_HEALTH) * MOST / 100;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", percent, "most", most(stats), "seconds", (double) SECONDS);
    }
}
