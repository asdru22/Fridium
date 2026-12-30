package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ProjectileBounceTest {
    private final Level level = Level.parse(
        "#######",
        "#.....#",
        "#..P..#",
        "#.....#",
        "#######");

    @Test
    void bouncesOffWallsThenLandsOnTheNextOne() {
        var world = new World();
        world.addSystem(new PhysicsSystem(level));
        world.addSystem(new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));
        var shooter = world.spawn();
        var dir = new Vector2(1, 0.6f).nor();
        var bolt = ProjectileSpawner.spawn(world, Projectiles.LIGHT_BEAM.bouncing(10), shooter,
            new Vector3(3, 2, 1.6f), new Vector3(dir.x * 35, dir.y * 35, 0), dir, 0, null);
        var p = bolt.getComponent(ProjectileComponent.class).orElseThrow();
        var at = bolt.getComponent(TransformComponent.class).orElseThrow();

        for (int tick = 0; tick < 600 && world.first(ProjectileComponent.class).isPresent(); tick++) {
            world.update(1 / 60f);
            if (world.first(ProjectileComponent.class).isPresent())
                assertTrue(Float.isNaN(level.blockTopAt(at.pos.x, at.pos.y, at.pos.z)), "inside a wall at " + at.pos);
        }

        assertEquals(0, p.bounces);
        assertTrue(world.first(ProjectileComponent.class).isEmpty());
    }

    @Test
    void oneWithARangeFliesItAgainAfterEachBounce() {
        // Two tiles to the wall, then four back to the other one: a range of 3 ends on the way back.
        assertEquals(1, bouncesBeforeItVanishes(3));
        assertEquals(10, bouncesBeforeItVanishes(6), "every leg is shorter than its range");
    }

    private int bouncesBeforeItVanishes(float range) {
        var world = new World();
        world.addSystem(new PhysicsSystem(level));
        world.addSystem(new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));
        var bolt = ProjectileSpawner.spawn(world, Projectiles.LIGHT_BEAM.bouncing(10).reaching(range), world.spawn(),
            new Vector3(3, 2, 1.6f), new Vector3(10, 0, 0), new Vector2(1, 0), 0, null);
        var p = bolt.getComponent(ProjectileComponent.class).orElseThrow();
        for (int tick = 0; tick < 600 && world.first(ProjectileComponent.class).isPresent(); tick++) world.update(1 / 60f);
        assertTrue(world.first(ProjectileComponent.class).isEmpty());
        return 10 - p.bounces;
    }

    @Test
    void oneWithoutGravityIsGoneOnceItLeavesTheLevel() {
        for (var type : List.of(Projectiles.FIREBALL, Projectiles.BOLT, Projectiles.LIGHT_BEAM)) {
            var world = new World();
            world.addSystem(new PhysicsSystem(level));
            world.addSystem(new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));
            // Climbs over the wall, so no block ever stops it.
            ProjectileSpawner.spawn(world, type, world.spawn(), new Vector3(3, 2, 1.6f), new Vector3(10, 0, 5),
                new Vector2(1, 0), 0, null);

            for (int tick = 0; tick < 120; tick++) world.update(1 / 60f);

            assertTrue(world.first(ProjectileComponent.class).isEmpty(), type.toString());
        }
    }
}
