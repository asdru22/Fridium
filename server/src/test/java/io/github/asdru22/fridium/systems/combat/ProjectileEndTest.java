package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Where projectiles say they stopped, each shot from f = 1 along +f.
 */
class ProjectileEndTest {
    private static final Level OPEN = Level.parse("P...........");
    private static final Level WALLED = Level.parse("P.....#.....");

    /**
     * Where one of kind {@code def} stopped, checked to be told once, with foes at {@code foes}.
     */
    private static Vector3 end(Level level, ProjectileDef def, float speed, float... foes) {
        var world = new World();
        world.addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));
        for (float f : foes)
            world.spawn().addComponent(TransformComponent.class, new TransformComponent(f, 0, Level.FLOOR_H))
                .addComponent(HealthComponent.class, new HealthComponent(100));
        var told = new ArrayList<Vector3>();
        ProjectileSpawner.spawn(world, def, world.spawn(), new Vector3(1, 0, Level.FLOOR_H + 0.6f),
                new Vector3(speed, 0, 0), new Vector2(1, 0), 0, new Hit(1, false, Hit.Kind.RANGED))
            .getComponent(ProjectileComponent.class).orElseThrow().ends.add((w, at) -> {
                w.spawn();
                told.add(at);
            });
        // Long enough for one that sticks to be gone too.
        for (int i = 0; i < 300; i++) world.update(1 / 60f);
        assertEquals(1, told.size(), "told once");
        return told.getFirst();
    }

    @Test
    void onTheGround() {
        var end = end(OPEN, Projectiles.ARROW, 5);
        assertTrue(end.x > 1.5f && end.x < 5, end.toString());
        assertEquals(Level.FLOOR_H, end.z, 1e-4f);
    }

    @Test
    void atAWallWhetherItSticksThereOrNot() {
        for (var def : List.of(Projectiles.BOLT, Projectiles.BOLT.sticking()))
            assertEquals(5.3f, end(WALLED, def, 15).x, 0.26f);
    }

    /**
     * A trunk stops what meets it, however fast, and nothing that passes beside it on its tile.
     */
    @Test
    void atATrunkButNotBesideOne() {
        for (float aside : new float[]{0, 0.1f, -0.1f, 0.2f, -0.2f, 0.45f}) {
            var b = Level.builder(12, 3);
            for (int f = 0; f < 12; f++) for (int g = 0; g < 3; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
            var level = b.column(6, 1, Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES)).build();
            for (float speed : new float[]{8, 15, 35, 60}) {
                var world = new World().addSystem(new PhysicsSystem(level)).addSystem(
                    new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));
                var pos = ProjectileSpawner.spawn(world, Projectiles.LIGHT_BEAM, world.spawn(), new Vector3(1, 1 + aside, 1.6f),
                    new Vector3(speed, 0, 0), new Vector2(1, 0), 0, null).getComponent(TransformComponent.class).orElseThrow().pos;
                float farthest = 1;
                for (int i = 0; i < 40; i++) {
                    world.update(1 / 60f);
                    farthest = Math.max(farthest, pos.x);
                    if (world.first(ProjectileComponent.class).isEmpty()) break;
                }
                String shot = aside + " aside at " + speed + ": " + farthest;
                if (Math.abs(aside) < Blocks.TRUNK.shape().half()) {
                    // It goes back to where the tick took it from.
                    assertTrue(farthest <= 5.93f && farthest > 5.87f - speed / 60, shot);
                }
                else assertTrue(farthest > 6.2f, shot);
            }
        }
    }

    @Test
    void atItsLastTarget() {
        // As near as it came in the tick it touched them.
        assertEquals(3, end(OPEN, Projectiles.BOLT, 15, 3, 5, 7).x, 0.36f);
        assertEquals(5, end(OPEN, Projectiles.BOLT.piercing(1), 15, 3, 5, 7).x, 0.36f);
        assertEquals(5, end(OPEN, Projectiles.BOLT.jumping(1), 15, 3, 5, 9).x, 0.4f, "where it jumped to");
    }

    @Test
    void atTheEndOfItsRangeCountedFromItsLastBounce() {
        assertEquals(4, end(OPEN, Projectiles.BOLT.reaching(3), 15).x, 0.26f);
        assertEquals(0.4f, end(WALLED, Projectiles.BOLT.bouncing(1).reaching(5), 15).x, 0.3f, "back from the wall");
    }

    @Test
    void outsideTheLevel() {
        assertTrue(end(OPEN, Projectiles.BOLT, 15).x >= 11.5f);
    }
}
