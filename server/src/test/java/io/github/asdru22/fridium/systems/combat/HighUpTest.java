package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.JumpHeight;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Being high up is being far away: for blows, rushes and shots, from below and from above. Heroes here hang in the air
 * where they are put.
 */
@ExtendWith(TestItems.class)
class HighUpTest {
    /**
     * Higher than anything reaches.
     */
    private static final float FAR = 40;

    private final Level level = level();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World();

    HighUpTest() {
        var nav = NavGrid.of(level);
        var rng = new SplittableRandom(1);
        world.addSystem(new ChaseSystem(nav)).addSystem(new StrikeSystem(rng, hits, nav))
            .addSystem(new RushSystem(rng, level, hits)).addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(rng, level, hits)).addSystem(new AttackInputSystem(rng, hits));
    }

    private static Level level() {
        var rows = new String[11];
        Arrays.fill(rows, ".".repeat(20));
        rows[0] = "P" + rows[0].substring(1);
        return Level.parse(rows);
    }

    private Entity hero(float f, float g, float up) {
        return hero(world, f, g, up);
    }

    private static Entity hero(World world, float f, float g, float up) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H + up))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private static boolean hurt(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.current() < health.max();
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / Network.TICK); i++) world.update(Network.TICK);
    }

    @Test
    void nobodyFarBelowStrikesIt() {
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 5, 5);
        var hero = hero(5, 5, FAR);
        pass(3);
        assertFalse(hurt(hero));
        assertFalse(orc.getComponent(StrikeComponent.class).orElseThrow().windingUp());
        assertEquals(new Vector3(5, 5, Level.FLOOR_H), orc.getComponent(TransformComponent.class).orElseThrow().pos,
            "it never noticed");
    }

    @Test
    void nobodyFarBelowRushesAtIt() {
        var brute = EnemySpawner.spawn(world, Enemies.ORC_BRUTE, 5, 5);
        var rush = brute.getComponent(RushComponent.class).orElseThrow();
        rush.cooldown = 0;
        var hero = hero(9, 5, FAR);
        pass(3);
        assertFalse(rush.announced());
        assertFalse(hurt(hero));
    }

    @Test
    void anArrowAlongTheGroundPassesUnderIt() {
        var archer = EnemySpawner.spawn(world, Enemies.DUMMY, 2, 5);
        var above = hero(6, 5, FAR);
        var jumping = hero(8, 5, JumpHeight.single());
        var standing = hero(10, 5, 0);
        ProjectileSpawner.spawn(world, Projectiles.BOLT, archer, new Vector3(3, 5, Level.FLOOR_H + 0.6f),
            new Vector3(12, 0, 0), new Vector2(1, 0), 0, new Hit(1, false, Hit.Kind.RANGED));
        pass(2);
        assertFalse(hurt(above));
        assertFalse(hurt(jumping));
        assertTrue(hurt(standing));
    }

    @Test
    void itStrikesNobodyFarBelow() {
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 6, 5);
        var melee = new MeleeAttackComponent(TestItems.SWORD);
        var hero = hero(5, 5, FAR).addComponent(MeleeAttackComponent.class, melee)
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE));
        hero.getComponent(StatsComponent.class).orElseThrow()
            .with(Stat.ATTACK_SPEED, 1).with(Stat.RANGE, 1.5).with(Stat.DAMAGE, 20);
        var aim = new AimComponent();
        aim.dir.set(1, 0);
        hero.addComponent(AimComponent.class, aim);
        melee.clock.pressed = true;
        pass(0.1f);
        assertFalse(hurt(orc));
        // The same swing from the ground.
        hero.getComponent(TransformComponent.class).orElseThrow().pos.z = Level.FLOOR_H;
        pass(1.5f);
        assertFalse(hurt(orc), "nobody swings");
        melee.clock.pressed = true;
        pass(0.1f);
        assertTrue(hurt(orc));
    }

    /**
     * That {@code def} strikes a hero {@code up} blocks over the ground at most {@code tiles} away on the floor, from
     * middle to middle; never if that is 0.
     */
    private void assertStrikes(EnemyDef def, float up, float tiles) {
        if (tiles > 0) assertTrue(strikes(def, up, tiles - 0.02f), def.id() + " up " + up + " at " + tiles);
        assertFalse(strikes(def, up, tiles == 0 ? 0 : tiles + 0.02f), def.id() + " up " + up + " past " + tiles);
    }

    private static boolean strikes(EnemyDef def, float up, float tiles) {
        // Alone with its strike: it would walk nearer.
        var world = new World()
            .addSystem(new StrikeSystem(new SplittableRandom(1), new HitResolver(new SplittableRandom(1))));
        EnemySpawner.spawn(world, def, 5, 5);
        var hero = hero(world, 5 + tiles, 5, up);
        for (int i = 0; i < 90; i++) world.update(Network.TICK);
        return hurt(hero);
    }

    /**
     * Standing, and as high as a jump and a double one take a hero at the very most.
     */
    @Test
    void aJumpShortensEveryReachAndASecondOneEndsThatOfAllButTheWarlord() {
        float once = 1.35f, twice = 2.7f;
        assertTrue(JumpHeight.single() <= once && JumpHeight.twice() <= twice);
        assertStrikes(Enemies.ORC, 0, 1.4f);
        assertStrikes(Enemies.ORC, once, 0.97f);
        assertStrikes(Enemies.ORC, twice, 0);
        assertStrikes(Enemies.ORC_BRUTE, 0, 1.5f);
        assertStrikes(Enemies.ORC_BRUTE, once, 1.12f);
        assertStrikes(Enemies.ORC_BRUTE, twice, 0);
        assertStrikes(Enemies.ORC_LANCER, 0, 2);
        assertStrikes(Enemies.ORC_LANCER, once, 1.76f);
        assertStrikes(Enemies.ORC_LANCER, twice, 0);
        assertStrikes(Enemies.ORC_WARLORD, 0, 2.35f);
        assertStrikes(Enemies.ORC_WARLORD, once, 2.29f);
        assertStrikes(Enemies.ORC_WARLORD, twice, 1.11f);
    }
}
