package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ProjectileHitTest {
    private static final Level LEVEL = Level.parse(
        "............",
        "............",
        "P...........");
    /**
     * Tiles per second: more than a target is wide in one tick.
     */
    private static final float FAST = 35;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World()
        .addSystem(new PhysicsSystem(LEVEL))
        .addSystem(new ProjectileSystem(new SplittableRandom(1), LEVEL, hits));
    private final Entity shooter = actor(Team.HEROES, 1, 1);

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private ProjectileComponent shoot(int pierce) {
        var bolt = ProjectileSpawner.spawn(world, Projectiles.BOLT, shooter, new Vector3(1.35f, 1, Level.FLOOR_H + 0.6f),
            new Vector3(FAST, 0, 0), new Vector2(1, 0), 0, new Hit(10, false, Hit.Kind.MAGIC));
        var p = bolt.getComponent(ProjectileComponent.class).orElseThrow();
        p.pierce = pierce;
        return p;
    }

    private static boolean hurt(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current() < 100;
    }

    @Test
    void aFastOneHitsWhomItPassesWhereverTheTickFalls() {
        for (float f = 1.5f; f < 6; f += 0.1f) {
            var foe = actor(Team.MONSTERS, f, 1.3f);
            shoot(0);
            for (int i = 0; i < 20; i++) world.update(1 / 60f);
            assertTrue(hurt(foe), "a foe at " + f);
            world.despawn(foe);
            world.update(0);
        }
    }

    @Test
    void itHitsTheNearestOnItsWayFirst() {
        // Both within one tick's flight, the farther one spawned first.
        var far = actor(Team.MONSTERS, 1.85f, 1);
        var near = actor(Team.MONSTERS, 1.5f, 1);
        shoot(0);
        for (int i = 0; i < 20; i++) world.update(1 / 60f);
        assertTrue(hurt(near));
        assertFalse(hurt(far), "it was spent on the nearer one");
    }

    @Test
    void framesOfOneCastDoNotShieldFromTheShooter() {
        var foe = actor(Team.MONSTERS, 2, 1);
        var cast = world.spawn();
        shoot(0).source = cast;
        for (int i = 0; i < 3; i++) world.update(1 / 60f);
        assertTrue(hurt(foe));
        assertFalse(hits.canHit(shooter, cast, foe), "not twice at once by the same cast");
        assertTrue(hits.canHit(shooter, foe));
    }
}
