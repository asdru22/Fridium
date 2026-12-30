package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.TripwireBonusComponent;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HastenedComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.WireSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the Skirmisher's Accelerator did with projectiles that fly through a wire. Open floor.
 */
class AcceleratorTest {
    private static final int SIZE = 20;
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = open();
    private final World world = new World().addSystem(new PhysicsSystem(level))
        .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits)).addSystem(new WireSystem(level, hits))
        .addSystem(new HitReactionSystem(level));
    private final Entity archer = actor(Team.HEROES, 15, 15);

    private static Level open() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) b.column(f, g, List.of(Blocks.GRASS));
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

    private static ProjectileComponent shot(Entity e) {
        return e.getComponent(ProjectileComponent.class).orElseThrow();
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    /**
     * An arrow of {@code by} that deals 1, with invulnerability frames of its own, flying along f from {@code (f, g)}.
     */
    private Entity arrow(Entity by, float f, float g) {
        var arrow = ProjectileSpawner.spawn(world, Projectiles.ARROW, by, new Vector3(f, g, FLOOR + Launch.HEIGHT),
            new Vector3(12, 0, 0), new Vector2(1, 0), 0, Combat.abilityHit(by, 1));
        shot(arrow).source = arrow;
        return arrow;
    }

    /**
     * A wire of the archer from (8, 2) to (8, 6), or a field on both sides of it.
     */
    private void string(Vector3... ends) {
        archer.addComponent(TripwireBonusComponent.class, new TripwireBonusComponent(10, 0, 1));
        var shots = new TripwireComponent(ends.length);
        System.arraycopy(ends, 0, shots.ends, 0, ends.length);
        shots.shot = ends.length;
        archer.addComponent(TripwireComponent.class, shots);
        world.update(TICK);
        assertTrue(world.first(WireComponent.class).isPresent());
    }

    @Test
    void acceleratorBoostsAProjectileOnceHoweverLongItIsInAField() {
        learn(archer, new Accelerator(0.4, 0.2));
        string(new Vector3(6, 2, FLOOR), new Vector3(6, 8, FLOOR), new Vector3(11, 5, FLOOR));
        var arrow = arrow(archer, 5, 5);
        pass(0.05f);
        assertEquals(1, shot(arrow).power, "not there yet");
        pass(0.15f);
        assertEquals(1.2, shot(arrow).power, 1e-6);
        assertEquals(1.4f, arrow.getComponent(HastenedComponent.class).orElseThrow().pace(), 1e-6);
    }

    @Test
    void acceleratorHelpsAlliesNotFoesEvenRightBeforeTheyHit() {
        learn(archer, new Accelerator(0.4, 0.2));
        string(new Vector3(8, 2, FLOOR), new Vector3(8, 8, FLOOR));
        // Behind the wire, but too far from it to be hurt by it.
        var foe = foe(8.5f, 5);
        arrow(actor(Team.HEROES, 1, 18), 7, 5);
        var hostile = arrow(foe(5, 18), 7, 3);
        pass(0.12f);
        assertEquals(1.2, lost(foe), 1e-3);
        assertEquals(1, shot(hostile).power);
        assertFalse(hostile.hasComponent(HastenedComponent.class));
    }
}
