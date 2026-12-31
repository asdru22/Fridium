package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.HurtingGroundSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.TrapSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Each upgrade of the archer's Trapper but those of its kegs ({@link KegUpgradesTest}), alone, on systems in the order of a match. Open grass of 20 by 20.
 */
class TrapperUpgradesTest {
    private static final int SIZE = 20;
    private static final float TICK = Network.TICK;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = open();
    private final World world = systems(level);
    private final Entity archer = actor(Team.HEROES, 15, 15);

    private World systems(Level level) {
        return new World().addSystem(new EffectRuleSystem()).addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
            .addSystem(new TrapSystem(hits))
            .addSystem(new ArrowRainSystem(new SplittableRandom(3))).addSystem(new HurtingGroundSystem(hits))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new EffectSystem()).addSystem(new AreaFlashSystem());
    }

    private static Level open() {
        var rows = new String[SIZE];
        Arrays.fill(rows, ".".repeat(SIZE));
        rows[0] = "P" + ".".repeat(SIZE - 1);
        return Level.parse(rows);
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private void learn(AbilityUpgrade... upgrades) {
        for (var upgrade : upgrades) archer.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static EffectsComponent effects(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow();
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    @Test
    void ambushLeavesATrapForTheFirstFoe() {
        var ambush = new Ambush(1.5f, new Sphere(1.5f), 6);
        ambush.tookOff(world, level, archer, new Vector3(5, 5, Level.FLOOR_H));
        pass(1);
        var first = foe(5.3f, 5);
        world.update(TICK);
        assertTrue(effects(first).has(Effects.STUNNED));
        assertTrue(world.first(TrapComponent.class).isEmpty(), "sprung");
        var second = foe(5.3f, 5);
        pass(1);
        assertFalse(effects(second).has(Effects.STUNNED));
        pass(0.6f);
        assertFalse(effects(first).has(Effects.STUNNED));
    }

    @Test
    void ambushIsGoneInTimeAndNothingToItsOwnSide() {
        new Ambush(1.5f, new Sphere(1.5f), 6).tookOff(world, level, archer, new Vector3(5, 5, Level.FLOOR_H));
        var friend = actor(Team.HEROES, 5, 5);
        pass(5.9f);
        assertFalse(effects(friend).has(Effects.STUNNED));
        assertTrue(world.first(TrapComponent.class).isPresent());
        pass(0.2f);
        assertTrue(world.first(TrapComponent.class).isEmpty());
    }

    @Test
    void aMobInARushIsNotStunnedAndTheTrapWaitsForIt() {
        var ambush = new Ambush(1.5f, new Sphere(1.5f), 6);
        var rusher = foe(5, 5).addComponent(CommittedComponent.class, new CommittedComponent());
        ambush.tookOff(world, level, archer, new Vector3(5, 5, Level.FLOOR_H));
        ambush.landed(world, archer, new Vector3(5, 5, Level.FLOOR_H));
        pass(0.5f);
        assertFalse(effects(rusher).has(Effects.STUNNED));
        assertTrue(world.first(TrapComponent.class).isPresent());
        rusher.removeComponent(CommittedComponent.class);
        world.update(TICK);
        assertTrue(effects(rusher).has(Effects.STUNNED));
    }

    @Test
    void ambushStunsAroundTheLanding() {
        var near = foe(6.8f, 5);
        var far = foe(6.9f, 5);
        new Ambush(1.5f, new Sphere(1.5f), 6).landed(world, archer, new Vector3(5, 5, Level.FLOOR_H));
        assertTrue(effects(near).has(Effects.STUNNED));
        assertFalse(effects(far).has(Effects.STUNNED));
        assertFalse(effects(archer).has(Effects.STUNNED));
    }

    @Test
    void thornyGroundStaysWhereTheRainFell() {
        learn(new ThornyGround(4, 0.5f, 4));
        Abilities.ARROW_RAIN.cast(world, archer, new Vector2(12, 12));
        for (int i = 0; i < 1200 && world.first(HurtingGroundComponent.class).isEmpty(); i++) world.update(TICK);
        var ground = world.first(HurtingGroundComponent.class).orElseThrow();
        var at = pos(ground);
        float radius = ground.getComponent(HurtingGroundComponent.class).orElseThrow().reach.width();
        var on = foe(at.x, at.y);
        var off = foe(at.x - radius - Hitbox.ACTOR.radius() - 0.1f, at.y);
        world.update(TICK);
        assertEquals(4, lost(on), 1e-3);
        pass(1);
        assertEquals(8, lost(on), 1e-3);
        pass(3.2f);
        assertTrue(world.first(HurtingGroundComponent.class).isEmpty());
        lost(on);
        pass(1);
        assertEquals(0, lost(on));
        assertEquals(0, lost(off));
    }

    @Test
    void thornsGrowOnGroundThatBurnsToo() {
        var at = new Vector3(8, 8, Level.FLOOR_H);
        var burning = AreaFlash.spawn(world, at, 3, AreaLook.BURNING, 3)
            .addComponent(HurtingGroundComponent.class, new HurtingGroundComponent(archer, null, new Sphere(3), 0.5f));
        float left = burning.getComponent(AreaFlashComponent.class).orElseThrow().left;
        new ThornyGround(4, 0.5f, 4).landed(world, archer, at, new Sphere(1.5f));
        assertEquals(left, burning.getComponent(AreaFlashComponent.class).orElseThrow().left, "it burns no longer for it");
        assertTrue(world.find(HurtingGroundComponent.class, AreaComponent.class,
            (e, ground, area) -> area.look() == AreaLook.THORNS).isPresent());
    }

    @Test
    void blindingLightSlowsWhomTheBeamHits() {
        learn(new BlindingLight(2));
        var hit = foe(11, 15);
        var missed = foe(11, 12);
        Abilities.LIGHT_BEAM.cast(world, archer, new Vector2(11, 15));
        pass(0.5f);
        assertTrue(lost(hit) > 0);
        assertTrue(effects(hit).has(Effects.HINDERED));
        assertFalse(effects(missed).has(Effects.HINDERED));
        pass(2);
        assertFalse(effects(hit).has(Effects.HINDERED));
    }
}
