package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Figures worked out from several stats at once, to sum a hero up: how much damage it deals over time and how much it
 * takes to bring it down. Averages over the chances a hit meets, not promises about one fight.
 */
public final class DerivedStats {
    private DerivedStats() {
    }

    /**
     * Damage per second of the basic attack: the average hit, crits counted at {@link Stat#CRIT_CHANCE}, times
     * {@link Stat#ATTACK_SPEED}. Before the target's defense; abilities are not counted.
     */
    public static double damagePerSecond(StatsComponent stats) {
        double plain = stats.damage(false).orElse(0.0);
        double crit = stats.damage(true).orElse(0.0);
        double chance = Math.clamp(stats.value(Stat.CRIT_CHANCE), 0, 1);
        return (plain * (1 - chance) + crit * chance) * stats.value(Stat.ATTACK_SPEED);
    }

    /**
     * Damage it takes, before {@link Stat#DAMAGE_TAKEN}, {@link Stat#DEFENSE} and dodges, to bring full {@link Stat#MAX_HEALTH} to 0 on average.
     * Infinite for a {@link Stat#DODGE_CHANCE} of 1 or more.
     */
    public static double effectiveHealth(StatsComponent stats) {
        double taken = HitResolver.defended(HitResolver.raised(1, stats.value(Stat.DAMAGE_TAKEN)), stats.value(Stat.DEFENSE));
        double landed = 1 - Math.clamp(stats.value(Stat.DODGE_CHANCE), 0, 1);
        return stats.value(Stat.MAX_HEALTH) / (taken * landed);
    }
}
