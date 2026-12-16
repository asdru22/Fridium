package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectSystemTest {
    private final World world = new World().addSystem(new EffectSystem());
    private final StatsComponent stats = new StatsComponent().with(Stat.DAMAGE, 8);
    private final EffectsComponent effects = new EffectsComponent();

    EffectSystemTest() {
        world.spawn()
            .addComponent(StatsComponent.class, stats)
            .addComponent(EffectsComponent.class, effects);
    }

    @Test
    void anEffectChangesStatsUntilItRunsOut() {
        effects.apply(stats, Effects.STRENGTH, 1);
        assertEquals(10, stats.value(Stat.DAMAGE), 1e-9);
        world.update(0.5f);
        assertEquals(0.5f, effects.active().getFirst().progress(), 1e-5f);
        assertEquals(10, stats.value(Stat.DAMAGE), 1e-9);
        world.update(0.6f);
        assertTrue(effects.active().isEmpty());
        assertEquals(8, stats.value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void applyingItAgainStartsOverInsteadOfStacking() {
        effects.apply(stats, Effects.STRENGTH, 1);
        world.update(0.75f);
        effects.apply(stats, Effects.STRENGTH, 1);
        assertEquals(1, effects.active().size());
        assertEquals(10, stats.value(Stat.DAMAGE), 1e-9);
        world.update(0.75f);
        assertEquals(1, effects.active().size());
    }
}
