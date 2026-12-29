package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sprites.Sprites;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EffectRuleSystemTest {
    private static final float DELTA = 0.25f;

    private final World world = new World().addSystem(new EffectRuleSystem()).addSystem(new EffectSystem());
    private final StatsComponent stats = new StatsComponent();
    private final EffectsComponent effects = new EffectsComponent();
    private final Entity hero = world.spawn()
        .addComponent(StatsComponent.class, stats)
        .addComponent(EffectsComponent.class, effects);
    private final List<String> calls = new ArrayList<>();

    /**
     * An effect outside the registry, which only these tests know.
     */
    private static EffectDef effect(EffectRule rule) {
        return new EffectDef("test", Sprites.EFFECTS_STRENGTH, List.of(), List.of(rule), false, null, false, false);
    }

    private final EffectDef recorded = effect(new EffectRule() {
        @Override
        public void start(World world, Entity e) {
            calls.add("start");
        }

        @Override
        public void renew(World world, Entity e) {
            calls.add("renew");
        }

        @Override
        public void tick(World world, Entity e, float delta) {
            assertSame(hero, e);
            assertEquals(DELTA, delta);
            calls.add("tick");
        }

        @Override
        public void end(World world, Entity e) {
            calls.add("end");
        }
    });

    @Test
    void aRuleTicksFromItsStartToItsEnd() {
        effects.apply(stats, recorded, 2 * DELTA);
        for (int i = 0; i < 4; i++) world.update(DELTA);
        assertEquals(List.of("start", "tick", "tick", "end"), calls);
    }

    @Test
    void applyingItAgainRenewsItInsteadOfStartingIt() {
        effects.apply(stats, recorded, 5);
        world.update(DELTA);
        effects.apply(stats, recorded, 5, 2);
        world.update(DELTA);
        assertEquals(List.of("start", "tick", "renew", "tick"), calls);
    }

    @Test
    void prolongingItOnlyMakesItLast() {
        effects.prolong(recorded, 5);
        assertFalse(effects.has(recorded));
        effects.apply(stats, recorded, 2);
        world.update(DELTA);
        effects.prolong(recorded, 1);
        assertEquals(2 - DELTA, effects.left(recorded), 1e-6f);
        effects.prolong(recorded, 3);
        assertEquals(3, effects.left(recorded), 1e-6f);
        world.update(DELTA);
        assertEquals(List.of("start", "tick", "tick"), calls);
    }

    @Test
    void aRuleDoesNotTickWhileTimeStandsStill() {
        hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        effects.apply(stats, recorded, 5);
        world.update(DELTA);
        assertEquals(List.of("start"), calls);
    }

    @Test
    void aTickMaySpawnEntitiesAndEndItsEffect() {
        var spawned = new ArrayList<Entity>();
        var self = new EffectDef[1];
        self[0] = effect(new EffectRule() {
            @Override
            public void tick(World world, Entity e, float delta) {
                spawned.add(world.spawn());
                effects.end(stats, self[0]);
            }
        });
        effects.apply(stats, self[0], 5);
        world.update(DELTA);
        world.update(DELTA);
        assertEquals(1, spawned.size());
        assertTrue(world.contains(spawned.getFirst()));
        assertTrue(effects.active().isEmpty());
    }
}
