package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.artefacts.SlowField;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.GroundSlam;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Strength;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The field of an hourglass: 4 tiles around where it was used, 4 seconds, everything of the foes at half speed.
 */
class SlowFieldSystemTest {
    private static final SlowField FIELD = new SlowField(Effects.SLOWED, Effects.SLOWED_PACE, new Sphere(4), 4);
    private static final int SECOND = Network.TICK_RATE;

    private final Level level = floor();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World()
        .addSystem(new SlowFieldSystem())
        .addSystem(new EffectRuleSystem())
        .addSystem(new ChaseSystem(new NavGrids(level)))
        .addSystem(new StrikeSystem(new SplittableRandom(1), hits))
        .addSystem(new SlamSystem(new SplittableRandom(1), level, hits))
        .addSystem(new PhysicsSystem(level))
        .addSystem(new ProjectileSystem(new SplittableRandom(1), level, hits))
        .addSystem(new HitReactionSystem(level))
        .addSystem(new EffectSystem())
        .addSystem(new AreaFlashSystem());

    private static Level floor() {
        var b = Level.builder(40, 13);
        for (int f = 0; f < 40; f++) for (int g = 0; g < 13; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.build();
    }

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private void use(Entity hero) {
        FIELD.use(new ArtefactAction.Use(world, hits, new Targeting(), hero, "test", new Vector3(), Strength.NONE));
    }

    private void ticks(int ticks) {
        for (int i = 0; i < ticks; i++) world.update(Network.TICK);
    }

    private static Vector3 at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static Vector3 speed(Entity e) {
        return e.getComponent(VelocityComponent.class).orElseThrow().v;
    }

    private int fields() {
        int[] n = {0};
        world.each(SlowFieldComponent.class, field -> n[0]++);
        return n[0];
    }

    @Test
    void foesInItWalkAtHalfSpeedUntilItEndsAndTheOthersDoNot() {
        var user = hero(6, 6);
        var near = EnemySpawner.spawn(world, Enemies.ORC, 9, 6);
        var far = EnemySpawner.spawn(world, Enemies.ORC, 6, 10.5f);
        ticks(1);
        float full = speed(near).len();
        assertTrue(full > 0);

        use(user);
        ticks(1);
        assertEquals(full / 2, speed(near).len(), 1e-3f);
        assertEquals(full, speed(far).len(), 1e-3f, "4.5 tiles away");
        assertEquals(1, Pace.of(user), "its own side is not slowed");
        assertFalse(user.getComponent(EffectsComponent.class).orElseThrow().has(Effects.SLOWED));

        ticks(4 * SECOND - 2);
        assertEquals(0.5f, Pace.of(near));
        assertEquals(1, fields());
        ticks(1 + Math.round(SlowFieldSystem.LINGER / Network.TICK) + 2);
        assertEquals(0, fields(), "4 seconds");
        assertEquals(1, Pace.of(near));
        assertEquals(1, Pace.of(far));
    }

    @Test
    void itStaysWhereItWasUsedAndIsShownThere() {
        var user = hero(6, 6);
        use(user);
        at(user).set(20, 6, Level.FLOOR_H);
        var left = EnemySpawner.spawn(world, Enemies.ORC, 6, 6);
        var followed = EnemySpawner.spawn(world, Enemies.ORC, 21, 6);
        ticks(1);
        assertEquals(0.5f, Pace.of(left));
        assertEquals(1, Pace.of(followed));
        var field = world.first(SlowFieldComponent.class);
        assertTrue(field.isPresent());
        int[] shown = {0};
        world.each(AreaComponent.class, TransformComponent.class, (area, t) -> {
            shown[0]++;
            assertEquals(6, t.pos.x);
        });
        assertEquals(1, shown[0]);
    }

    @Test
    void twoAtOnceDoNotAddUp() {
        use(hero(6, 6));
        use(hero(7, 6));
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 9, 6);
        var arrow = shoot(orc, 5, 10);
        at(arrow).x = 5;
        ticks(2);
        assertEquals(0.5f, Pace.of(orc));
        assertEquals(0.5f, Pace.of(arrow));
    }

    /**
     * A strike of an orc in reach comes after twice the wind-up, and the next after twice the wait.
     */
    @Test
    void foesWindUpAndWaitTwiceAsLong() {
        int plain = secondBlow(false), slowed = secondBlow(true);
        assertEquals(2 * plain, slowed, 4, plain + " ticks without");
    }

    /**
     * Ticks until an orc's second blow lands on a hero beside it.
     */
    private int secondBlow(boolean slowed) {
        var target = hero(6, slowed ? 9 : 3);
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 6.8f, slowed ? 9 : 3);
        var health = target.getComponent(HealthComponent.class).orElseThrow();
        double last = health.current();
        for (int tick = 1, blows = 0; tick < 20 * SECOND; tick++) {
            // Renewed for as long as it takes.
            if (slowed && tick % SECOND == 1) use(target);
            ticks(1);
            if (health.current() < last && ++blows == 2) {
                world.despawn(orc);
                world.despawn(target);
                ticks(5 * SECOND);
                return tick;
            }
            last = health.current();
        }
        throw new AssertionError("never struck twice");
    }

    /**
     * An announced slam is told to clients as a share of its wind-up: that goes up all the time, only slower, and the
     * blow falls when it is full.
     */
    @Test
    void anAnnouncedSlamTakesLongerAndItsWarningWithIt() {
        var slam = new Slam(3, HitArea.blow(new Sphere(4.5f)), 1.2f, 2, 1, 5);
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 6, 6);
        new GroundSlam(slam).give(orc);
        var state = orc.getComponent(SlamComponent.class).orElseThrow();
        state.cooldown = 0;
        var target = hero(8, 6);
        var health = target.getComponent(HealthComponent.class).orElseThrow();
        ticks(1);
        assertTrue(state.announced());
        int windup = Math.round(state.windup / Network.TICK);
        ticks(windup / 2);
        use(target);
        float left = state.windupLeft;
        double before = health.current();
        ticks(20);
        assertEquals(left - 10 * Network.TICK, state.windupLeft, 1e-4f, "half as much in 20 ticks");
        int more = Math.round(state.windupLeft / Network.TICK * 2);
        ticks(more - 3);
        assertTrue(state.announced());
        assertEquals(before, health.current());
        ticks(6);
        assertFalse(state.announced());
        assertTrue(health.current() < before);
    }

    private Entity shoot(Entity shooter, float g, float speed) {
        return ProjectileSpawner.spawn(world, Projectiles.LIGHT_BEAM, shooter, new Vector3(1, g, 1.6f),
            new Vector3(speed, 0, 0), new Vector2(1, 0), 0, null);
    }

    @Test
    void aFoesProjectileIsSlowInItAndFastAgainOutsideAndKeepsItsWay() {
        use(hero(10, 1));
        var foe = EnemySpawner.spawn(world, Enemies.ORC, 35, 12);
        var friend = hero(35, 11);
        var theirs = shoot(foe, 3, 12);
        var ours = shoot(friend, 4, 12);
        ticks(5);
        assertEquals(2, at(theirs).x, 1e-4f, "outside it flies as ever");

        while (at(theirs).x < 8) ticks(1);
        float from = at(theirs).x;
        ticks(10);
        assertEquals(from + 1, at(theirs).x, 1e-4f, "half of 2 tiles");
        assertEquals(12, speed(theirs).x, "clients see where it points");
        assertEquals(3, at(theirs).y, 1e-4f);

        while (at(theirs).x < 14) ticks(1);
        from = at(theirs).x;
        ticks(10);
        assertEquals(from + 2, at(theirs).x, 1e-4f, "its speed back");
        assertTrue(at(ours).x > at(theirs).x + 2, "an ally's is not slowed");
    }

    /**
     * One that falls lands as far as it would have: it flies the same way in more time.
     */
    @Test
    void aFallingProjectileFliesTheSameCurve() {
        var foe = EnemySpawner.spawn(world, Enemies.ORC, 35, 12);
        var free = arc(foe, 11);
        ticks(20);
        var there = new Vector3(at(free));
        use(hero(6, 3));
        var slow = arc(foe, 3);
        ticks(1);
        assertEquals(0.5f, Pace.of(slow));
        ticks(39);
        assertEquals(there.x, at(slow).x, 0.15f);
        assertEquals(there.z, at(slow).z, 0.15f);
    }

    private Entity arc(Entity foe, float g) {
        return ProjectileSpawner.spawn(world, Projectiles.ARROW, foe, new Vector3(4, g, 3), new Vector3(6, 0, 3),
            new Vector2(1, 0), 0, null);
    }

    @Test
    void itGoesWithAnOwnerWhoLeavesAndStaysWhenItDies() {
        var dead = hero(6, 6);
        var leaver = hero(20, 6);
        use(dead);
        use(leaver);
        dead.getComponent(HealthComponent.class).orElseThrow().set(0);
        world.addSystem((w, delta) -> Belongings.despawn(w, leaver));
        ticks(2);
        assertEquals(1, fields());
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 7, 6);
        ticks(1);
        assertEquals(0.5f, Pace.of(orc));
    }
}
