package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.GroundSlam;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.JumpHeight;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.Sight;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A slam given to an orc: it takes no boss to have one.
 */
class SlamSystemTest {
    private static final Slam SLAM = new Slam(3, HitArea.blow(new Sphere(4.5f)), 1.2f, 2, 1, 5);
    /**
     * What it deals when an orc does it, to someone without defense.
     */
    private static final double DAMAGE = 11 * 2;
    private static final int WINDUP = Math.round((SLAM.warning() + Network.DRAWN_LATE) / Network.TICK);

    private Level level;
    private NavGrids nav;
    private World world;
    private Entity mob;

    /**
     * Open floor 13 by 13 with a pillar at (8, 6), the mob in the middle, at (6, 6).
     */
    private void arena() {
        var b = Level.builder(13, 13);
        for (int f = 0; f < 13; f++) for (int g = 0; g < 13; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        level = b.column(8, 6, Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR, Blocks.BARRIER)).build();
        nav = new NavGrids(level);
        var hits = new HitResolver(new SplittableRandom(1), level);
        world = new World()
            .addSystem(new ChaseSystem(nav))
            .addSystem(new SlamSystem(new SplittableRandom(1), level, hits))
            .addSystem(new PhysicsSystem(level));
        mob = EnemySpawner.spawn(world, Enemies.ORC, 6, 6);
        new GroundSlam(SLAM).give(mob);
    }

    private SlamComponent slam() {
        return mob.getComponent(SlamComponent.class).orElseThrow();
    }

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.max() - health.current();
    }

    private void ticks(int ticks) {
        for (int i = 0; i < ticks; i++) world.update(Network.TICK);
    }

    /**
     * At the top of the jump just as it lands.
     */
    @Test
    void aDoubleJumpEscapesItNearItsEdgeOnly() {
        arena();
        slam().cooldown = 0;
        var close = hero(6, 4);
        var edge = hero(1.4f, 6);
        var standing = hero(6, 10.6f);
        var hopping = hero(6, 1.4f);
        ticks(1);
        assertTrue(slam().announced());
        for (var jumper : new Entity[]{close, edge})
            jumper.getComponent(TransformComponent.class).orElseThrow().pos.z += JumpHeight.twice();
        hopping.getComponent(TransformComponent.class).orElseThrow().pos.z += JumpHeight.single();
        ticks(WINDUP + 1);
        assertFalse(slam().announced());
        assertEquals(DAMAGE, lost(close), 1e-6);
        assertEquals(0, lost(edge));
        assertEquals(DAMAGE, lost(standing), 1e-6, "as far away, on the ground");
        assertEquals(DAMAGE, lost(hopping), 1e-6, "one jump is not enough");
    }

    @Test
    void itHitsEveryoneAroundItWithoutCoverOnceAndPushesThem() {
        arena();
        slam().cooldown = 0;
        var near = hero(6, 4);
        var far = hero(6, 10);
        var outside = hero(1, 1);
        var covered = hero(10, 6);
        ticks(1);
        assertTrue(slam().announced());
        ticks(WINDUP - 2);
        assertEquals(0, lost(near), "announced, not yet landed");
        ticks(3);
        assertFalse(slam().announced());
        assertEquals(DAMAGE, lost(near), 1e-6);
        assertEquals(DAMAGE, lost(far), 1e-6, "all the way out");
        assertEquals(0, lost(outside));
        assertEquals(0, lost(covered), "behind the pillar");
        ticks(60);
        assertEquals(DAMAGE, lost(near), 1e-6);
        assertEquals(5, slam().cooldown + 1, 0.1);
    }

    @Test
    void steppingBehindAPillarInTimeSavesAndOneThatFellNoLonger() {
        for (boolean fell : new boolean[]{false, true}) {
            arena();
            slam().cooldown = 0;
            var hero = hero(6, 8);
            ticks(WINDUP - 5);
            hero.getComponent(TransformComponent.class).orElseThrow().pos.set(9.5f, 6, Level.FLOOR_H);
            if (fell) assertTrue(new LevelChanger(level, nav, c -> {
            }).change(world, Pillars.fall(level, 8, 6)));
            ticks(10);
            assertEquals(fell, lost(hero) > 0);
        }
    }

    @Test
    void itStandsStillMeanwhileAndDoesNotStartBehindCoverOrFarAway() {
        arena();
        slam().cooldown = 0;
        var hero = hero(9.5f, 6);
        ticks(1);
        assertFalse(slam().announced(), "no way to it");
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(6, 10, Level.FLOOR_H);
        ticks(1);
        assertFalse(slam().announced(), "4 tiles away");
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(6, 8, Level.FLOOR_H);
        ticks(1);
        assertTrue(slam().announced());
        var at = new Vector3(mob.getComponent(TransformComponent.class).orElseThrow().pos);
        ticks(WINDUP - 3);
        assertEquals(at, mob.getComponent(TransformComponent.class).orElseThrow().pos);
    }

    /**
     * What the area on the floor leaves free is what the slam does not hit.
     */
    @Test
    void theDrawnAreaEndsAtCover() {
        arena();
        var from = Hitbox.ACTOR.middle(new Vector3(6, 6, Level.FLOOR_H));
        for (int degrees = 0; degrees < 360; degrees += 5) {
            var dir = new Vector2(1, 0).rotateDeg(degrees);
            float free = Sight.clearFor(level, from, Level.FLOOR_H, dir.x, dir.y, 4.5f);
            for (float d = 0.5f; d < 4.5f; d += 0.5f) {
                if (Math.abs(d - free) < 0.3f) continue;
                assertEquals(d < free, Sight.clear(level, from,
                        new Vector3(6 + dir.x * d, 6 + dir.y * d, Level.FLOOR_H), Hitbox.ACTOR),
                    degrees + " degrees, " + d + " tiles");
            }
        }
        assertEquals(1.5f, Sight.clearFor(level, from, Level.FLOOR_H, 1, 0, 4.5f), 0.2f);
    }
}
