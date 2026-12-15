package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectsTest {
    @Test
    void effectChangesStatsUntilItRunsOut() {
        var stats = new StatsComponent().with(Stat.DAMAGE, 10);
        var fx = new EffectsComponent();
        fx.apply(stats, Effects.STRENGTH, 2f);
        assertEquals(12.5, stats.value(Stat.DAMAGE), 1e-9);

        fx.tick(stats, 1f);
        assertEquals(0.5f, fx.active().getFirst().progress(), 1e-6);
        assertEquals(12.5, stats.value(Stat.DAMAGE), 1e-9);

        fx.tick(stats, 1.1f);
        assertTrue(fx.active().isEmpty());
        assertEquals(10, stats.value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void reapplyingRestartsInsteadOfStacking() {
        var stats = new StatsComponent().with(Stat.DAMAGE, 10);
        var fx = new EffectsComponent();
        fx.apply(stats, Effects.STRENGTH, 2f);
        fx.tick(stats, 1.5f);
        fx.apply(stats, Effects.STRENGTH, 2f);
        assertEquals(1, fx.active().size());
        assertEquals(0f, fx.active().getFirst().progress(), 1e-6);
        assertEquals(12.5, stats.value(Stat.DAMAGE), 1e-9);
    }
}
