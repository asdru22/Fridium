package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DerivedStatsTest {
    @Test
    void damagePerSecondAveragesCritsAndCountsAttackSpeed() {
        var stats = new StatsComponent()
            .with(Stat.DAMAGE, 10)
            .with(Stat.CRIT_CHANCE, 0.5)
            .with(Stat.CRIT_MULTIPLIER, 3)
            .with(Stat.ATTACK_SPEED, 2);
        double average = (stats.damage(false).orElseThrow() + stats.damage(true).orElseThrow()) / 2;
        assertEquals(average * 2, DerivedStats.damagePerSecond(stats), 1e-9);
        assertEquals(40, DerivedStats.damagePerSecond(stats), 1e-9);
    }

    @Test
    void defense100DoublesEffectiveHealth() {
        var stats = new StatsComponent().with(Stat.MAX_HEALTH, 50).with(Stat.DEFENSE, 100);
        assertEquals(100, DerivedStats.effectiveHealth(stats), 1e-9);
    }

    @Test
    void damageTakenLowersEffectiveHealth() {
        var stats = new StatsComponent().with(Stat.MAX_HEALTH, 50).with(Stat.DAMAGE_TAKEN, 25);
        assertEquals(40, DerivedStats.effectiveHealth(stats), 1e-9);
    }

    @Test
    void dodgeRaisesEffectiveHealth() {
        var stats = new StatsComponent().with(Stat.MAX_HEALTH, 50).with(Stat.DODGE_CHANCE, 0.5);
        assertEquals(100, DerivedStats.effectiveHealth(stats), 1e-9);
    }
}
