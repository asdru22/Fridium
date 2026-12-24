package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

/**
 * What one dash deals to each foe it hits: a hit that never crits, and a push. The dasher's {@link DashUpgrade}s change
 * it twice: once as the dash starts, then for each foe as it is hit.
 *
 * @param knockback tiles it pushes
 */
public record DashBlow(Hit hit, float knockback) {
    /**
     * The blow of a dash {@code caster} starts now, dealing {@code base} flat damage before its stats, and pushing by
     * its {@link Stat#KNOCKBACK}. Uses up whatever its upgrades saved for the next dash, so make one per cast.
     */
    public static DashBlow of(Entity caster, double base) {
        double raised = caster.getComponent(StatsComponent.class).map(s -> base * s.power(Stat.DASH_POWER)).orElse(base);
        var hit = Combat.abilityHit(caster, raised);
        for (var upgrade : DashUpgrade.of(caster)) hit = upgrade.charged(caster, hit);
        return new DashBlow(hit, Combat.stat(caster, Stat.KNOCKBACK));
    }

    /**
     * What a dash of {@code base} flat damage deals with {@code stats}: raised by {@link Stat#DASH_POWER}, then scaled
     * by {@link Stat#ABILITY_DAMAGE}.
     */
    public static double damage(StatsComponent stats, double base) {
        return stats.abilityDamage(base * stats.power(Stat.DASH_POWER));
    }

    /**
     * Lands on {@code target}, pushing it along {@code away}. The caller checks {@link HitResolver#canHit} first.
     */
    public void land(HitResolver hits, Entity self, Entity target, Vector2 away) {
        hits.land(self, target, on(self, target), away, knockback);
    }

    /**
     * {@link #land} on a target that may still be invulnerable from another hit ({@link HitResolver#followUp}). The
     * caller checks {@link HitResolver#canFollowUp} first.
     */
    public void followUp(HitResolver hits, Entity self, Entity target, Vector2 away) {
        hits.followUp(self, target, on(self, target), away, knockback);
    }

    private Hit on(Entity self, Entity target) {
        var changed = hit;
        for (var upgrade : DashUpgrade.of(self)) changed = upgrade.striking(self, target, changed);
        return changed;
    }
}
