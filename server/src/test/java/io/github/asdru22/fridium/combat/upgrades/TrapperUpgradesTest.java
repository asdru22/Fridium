package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.WireSystem;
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
 * Each upgrade of the archer's Trapper, alone, on systems in the order of a match. Open grass of 20 by 20.
 */
class TrapperUpgradesTest {
    private static final int SIZE = 20;
    private static final float TICK = Network.TICK;
    /**
     * The middle of the field of {@link #field}.
     */
    private static final Vector2 MIDDLE = new Vector2(8, 6);
    private static final double DAMAGE = TripwireAbility.DAMAGE;
    private static final ClosingNet NET = new ClosingNet(0.4f, 1.5f);

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = open();
    private final World world = systems(level);
    private final Entity archer = actor(Team.HEROES, 15, 15);

    private World systems(Level level) {
        return new World().addSystem(new EffectRuleSystem()).addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
            .addSystem(new WireSystem(level, hits)).addSystem(new TrapSystem(hits))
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

    /**
     * Strings an Electric Field with its middle at {@link #MIDDLE} and sides up to 6 tiles long, already a tick old.
     */
    private WireComponent field() {
        return string(new Vector3(5, 4, Level.FLOOR_H), new Vector3(11, 4, Level.FLOOR_H),
            new Vector3(8, 10, Level.FLOOR_H));
    }

    private WireComponent string(Vector3... ends) {
        // Long enough for a field of any size here.
        stats(archer).with(Stat.TRIPWIRE_LENGTH, 10);
        var shots = new TripwireComponent(ends.length);
        System.arraycopy(ends, 0, shots.ends, 0, ends.length);
        shots.shot = ends.length;
        archer.addComponent(TripwireComponent.class, shots);
        world.update(TICK);
        return world.first(WireComponent.class).flatMap(e -> e.getComponent(WireComponent.class)).orElseThrow();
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

    private static float fromMiddle(Entity e) {
        return MIDDLE.dst(pos(e).x, pos(e).y);
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    private static void kill(Entity e) {
        e.getComponent(HealthComponent.class).orElseThrow().set(0);
    }

    @Test
    void aFieldHurtsEveryoneInsideAndNobodyOutside() {
        var inside = foe(8, 6);
        var outside = foe(5, 8);
        assertTrue(field().closed);
        assertEquals(DAMAGE, lost(inside), 1e-3);
        pass(TripwireAbility.EVERY);
        assertEquals(DAMAGE, lost(inside), 1e-3);
        assertEquals(0, lost(outside));
        assertEquals(0, lost(archer));
    }

    @Test
    void aFieldKeepsItsSizeWithoutClosingNet() {
        var foe = foe(7, 5);
        var field = field();
        pass(3);
        assertEquals(new Vector3(5, 4, Level.FLOOR_H), field.corners.getFirst());
        assertEquals(new Vector3(7, 5, Level.FLOOR_H), pos(foe));
    }

    @Test
    void closingNetShrinksToItsSmallestAndNeverTurnsInsideOut() {
        learn(NET);
        var field = field();
        float before = 6;
        while (world.first(WireComponent.class).isPresent()) {
            float side = field.corners.get(1).x - field.corners.get(0).x;
            assertTrue(side <= before && side >= 6 * 0.4f - 1e-3f, side + " after " + before);
            assertEquals(MIDDLE.x, (field.corners.get(0).x + field.corners.get(1).x + field.corners.get(2).x) / 3, 1e-3f);
            before = side;
            world.update(TICK);
        }
        assertEquals(6 * 0.4f, before, 0.02f);
    }

    @Test
    void closingNetDragsFoesToTheMiddleAndNotPastIt() {
        learn(NET);
        var foe = foe(9, 5);
        float before = fromMiddle(foe);
        field();
        pass(0.5f);
        assertEquals(before - 0.75f, fromMiddle(foe), 0.05f);
        pass(3);
        assertEquals(0, fromMiddle(foe), 1e-3f);
    }

    @Test
    void closingNetOnlySlowsABoss() {
        learn(NET);
        var boss = foe(9, 5).addComponent(ImmovableComponent.class, new ImmovableComponent());
        stats(boss).with(Stat.MOVE_SPEED, 10);
        field();
        for (int i = 0; i < 60; i++) {
            world.update(TICK);
            assertTrue(effects(boss).has(Effects.HINDERED), "tick " + i);
        }
        assertEquals(new Vector3(9, 5, Level.FLOOR_H), pos(boss));
        assertEquals(7, stats(boss).value(Stat.MOVE_SPEED), 1e-3);
        pos(boss).set(1, 15, Level.FLOOR_H);
        pass(0.5f);
        assertFalse(effects(boss).has(Effects.HINDERED));
    }

    @Test
    void anOpenWireDoesNotCloseInStayLongerOrExplode() {
        learn(NET, new FeedingCurrent(0.5f, 3), new Detonation(30, 0.2, 5, 1.5f));
        var foe = foe(8, 4);
        var wire = string(new Vector3(5, 4, Level.FLOOR_H), new Vector3(11, 4, Level.FLOOR_H));
        assertFalse(wire.closed);
        float left = wire.left;
        kill(foe);
        world.update(TICK);
        assertEquals(left - TICK, wire.left, 1e-4f);
        assertEquals(5, wire.corners.getFirst().x, 1e-4f);
        var late = foe(8, 5);
        pass(7);
        assertTrue(world.first(WireComponent.class).isEmpty());
        assertEquals(0, lost(late));
    }

    @Test
    void feedingCurrentPaysForDeathsInsideUpToItsLimit() {
        learn(new FeedingCurrent(0.5f, 3));
        var outside = foe(2, 15);
        for (int i = 0; i < 8; i++) foe(8, 6);
        var field = field();
        float left = field.left;
        kill(outside);
        world.update(TICK);
        assertEquals(left - TICK, field.left, 1e-4f);
        var first = field.caught.iterator().next();
        kill(first);
        world.update(TICK);
        assertEquals(left - 2 * TICK + 0.5f, field.left, 1e-4f);
        world.update(TICK);
        assertEquals(left - 3 * TICK + 0.5f, field.left, 1e-4f, "each death counts once");
        field.caught.forEach(TrapperUpgradesTest::kill);
        world.update(TICK);
        assertEquals(left - 4 * TICK + 3, field.left, 1e-3f);
    }

    @Test
    void overloadGrowsAsTheFieldCloses() {
        learn(NET, new Overload(0.5));
        var foe = foe(8, 6);
        var field = field();
        double first = lost(foe), last = first;
        assertEquals(DAMAGE, first, 0.05);
        while (world.first(WireComponent.class).isPresent()) {
            world.update(TICK);
            double hit = lost(foe);
            if (hit == 0) continue;
            assertTrue(hit > last);
            assertEquals(DAMAGE * (1 + 0.5 * field.closedIn), hit, 1e-3);
            last = hit;
        }
        assertTrue(last > 1.4 * DAMAGE, "" + last);
    }

    /**
     * What a foe at the middle takes as a field with {@code more} foes in it is up.
     */
    private double blast(int more) {
        var foe = foe(8, 6);
        for (int i = 0; i < more; i++) foe(8, 6);
        var field = field();
        // Nothing but the explosion hurts it from here on.
        field.waits.start(foe, 100);
        lost(foe);
        pass(TripwireAbility.SECONDS + 0.1f);
        assertTrue(world.first(WireComponent.class).isEmpty());
        return lost(foe);
    }

    @Test
    void detonationCountsWhomItCaught() {
        learn(new Detonation(30, 0.2, 5, 1.5f));
        assertEquals(30 * 1.2, blast(0), 1e-3);
    }

    @Test
    void detonationCountsNoMoreThanItsMost() {
        learn(new Detonation(30, 0.2, 5, 1.5f));
        assertEquals(30 * 2, blast(9), 1e-3);
    }

    @Test
    void detonationReachesAroundTheFieldButNotFurther() {
        learn(new Detonation(30, 0.2, 5, 1.5f));
        // Its farthest corner is 4 tiles from the middle.
        var beside = foe(4.5f, 7);
        var away = foe(3.8f, 6);
        field();
        pass(TripwireAbility.SECONDS + 0.1f);
        assertEquals(30, lost(beside), 1e-3, "outside the field: it does not count");
        assertEquals(0, lost(away));
    }

    @Test
    void aReplacedFieldDoesNotExplode() {
        learn(new Detonation(30, 0.2, 5, 1.5f));
        var foe = foe(8, 9);
        field();
        lost(foe);
        string(new Vector3(1, 14, Level.FLOOR_H), new Vector3(4, 14, Level.FLOOR_H), new Vector3(2, 17, Level.FLOOR_H));
        world.update(TICK);
        assertEquals(0, lost(foe));
    }

    @Test
    void ambushLeavesATrapForTheFirstFoe() {
        var ambush = new Ambush(1.5f, 1.5f, 6);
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
        new Ambush(1.5f, 1.5f, 6).tookOff(world, level, archer, new Vector3(5, 5, Level.FLOOR_H));
        var friend = actor(Team.HEROES, 5, 5);
        pass(5.9f);
        assertFalse(effects(friend).has(Effects.STUNNED));
        assertTrue(world.first(TrapComponent.class).isPresent());
        pass(0.2f);
        assertTrue(world.first(TrapComponent.class).isEmpty());
    }

    @Test
    void aMobInARushIsNotStunnedAndTheTrapWaitsForIt() {
        var ambush = new Ambush(1.5f, 1.5f, 6);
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
        var near = foe(6.4f, 5);
        var far = foe(6.6f, 5);
        new Ambush(1.5f, 1.5f, 6).landed(world, archer, new Vector3(5, 5, Level.FLOOR_H));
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
        float radius = ground.getComponent(HurtingGroundComponent.class).orElseThrow().radius;
        var on = foe(at.x, at.y);
        var off = foe(at.x - radius - 0.2f, at.y);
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
