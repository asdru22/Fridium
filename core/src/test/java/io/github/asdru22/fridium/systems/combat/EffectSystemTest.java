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

    @Test
    void powerScalesWhatItAdds() {
        // Strength is +25% damage: a power of 1.2 makes it +30%.
        effects.apply(stats, Effects.STRENGTH, 1, 1.2f);
        assertEquals(8 * 1.3, stats.value(Stat.DAMAGE), 1e-5);
        world.update(1.1f);
        assertEquals(8, stats.value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void theStrongerPowerWins() {
        effects.apply(stats, Effects.STRENGTH, 1);
        effects.apply(stats, Effects.STRENGTH, 1, 2);
        assertEquals(12, stats.value(Stat.DAMAGE), 1e-9);
        world.update(0.75f);
        effects.apply(stats, Effects.STRENGTH, 1, 1.2f);
        assertEquals(12, stats.value(Stat.DAMAGE), 1e-9);
        assertEquals(2, effects.active().getFirst().power());
        assertEquals(1, effects.active().getFirst().remaining(), "a weaker one still starts it over");
    }

    @Test
    void aStrongPowerIsForgottenOnceItEnds() {
        effects.apply(stats, Effects.STRENGTH, 1, 2);
        world.update(1.1f);
        effects.apply(stats, Effects.STRENGTH, 1);
        assertEquals(10, stats.value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void anEffectNeedsAPower() {
        assertThrows(IllegalArgumentException.class, () -> effects.apply(stats, Effects.STRENGTH, 1, 0));
    }

    @Test
    void extendingAddsTimeUpToTheLimit() {
        effects.apply(stats, Effects.STRENGTH, 5);
        world.update(4);
        effects.extend(Effects.STRENGTH, 2, 8);
        var active = effects.active().getFirst();
        assertEquals(3, active.remaining(), 1e-5f);
        assertEquals(7, active.duration(), 1e-5f);
        effects.extend(Effects.STRENGTH, 2, 8);
        effects.extend(Effects.STRENGTH, 2, 8);
        assertEquals(4, active.remaining(), 1e-5f);
        assertEquals(8, active.duration(), 1e-5f);
    }

    @Test
    void extendingNeverShortensNorGives() {
        effects.extend(Effects.STRENGTH, 2, 8);
        assertTrue(effects.active().isEmpty());
        effects.apply(stats, Effects.STRENGTH, 5);
        effects.extend(Effects.STRENGTH, 2, 3);
        assertEquals(5, effects.active().getFirst().remaining());
    }
}
