package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.WireSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the Deadeye's First Shock did with the first hit of a wire. Open grass of 20 by 20.
 */
class FirstShockTest {
    private static final int SIZE = 20;
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = open();
    private final World world = new World().addSystem(new WireSystem(level, hits))
        .addSystem(new HitReactionSystem(level));
    private final Entity archer = actor(Team.HEROES, 15, 15);

    private static Level open() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.build();
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private static void learn(Entity hero, AbilityUpgrade... upgrades) {
        for (var upgrade : upgrades) hero.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    @Test
    void firstShockDoublesOnlyTheFirstHitOfEachWireOnEachFoe() {
        learn(archer, new FirstShock(2));
        var foe = foe(8, 10);
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(8, 10, FLOOR))
            .addComponent(WireComponent.class, new WireComponent(archer, Combat.abilityHit(archer, 10),
                List.of(new Vector3(8, 8, FLOOR), new Vector3(8, 12, FLOOR)), false, 6, WireUpgrade.of(archer)));
        world.update(TICK);
        assertEquals(20, lost(foe), 1e-3);
        pass(TripwireAbility.EVERY);
        assertEquals(10, lost(foe), 1e-3);
        var late = foe(8, 11);
        world.update(TICK);
        assertEquals(20, lost(late), 1e-3);
    }
}
