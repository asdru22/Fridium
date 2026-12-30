package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

import io.github.asdru22.fridium.combat.HeldWeapon;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.combat.upgrades.EternalLight;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.GuardComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.BeamLineComponent;
import io.github.asdru22.fridium.components.render.BossBarComponent;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.GuardWallComponent;
import io.github.asdru22.fridium.components.render.HookLineComponent;
import io.github.asdru22.fridium.components.render.LinkLinesComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.components.render.RushLaneComponent;
import io.github.asdru22.fridium.components.net.AttackAnswerComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.render.SlamAreaComponent;
import io.github.asdru22.fridium.components.render.WireLineComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateFieldsTest {
    private static Protocol.EntityState write(io.github.asdru22.fridium.ecs.Entity e) {
        var s = new Protocol.EntityState();
        for (var field : StateFields.ALL) field.write(e, s);
        return s;
    }

    private static void read(io.github.asdru22.fridium.ecs.Entity e, Protocol.EntityState a, Protocol.EntityState b,
                             float alpha) {
        for (var field : StateFields.ALL) field.read(e, a, b, alpha);
    }

    @Test
    void healthManaAndLevelReachTheReplica() {
        var world = new World();
        var health = new HealthComponent(50);
        health.hurt(20);
        var mana = new ManaComponent(40);
        mana.spend(15);
        var server = world.spawn()
            .addComponent(HealthComponent.class, health)
            .addComponent(ManaComponent.class, mana)
            .addComponent(LevelComponent.class, new LevelComponent(7));
        var s = write(server);

        // The replica starts smaller: the maximum must be set before the value, or 30 would be clamped to 10.
        var replica = world.spawn()
            .addComponent(HealthComponent.class, new HealthComponent(10))
            .addComponent(ManaComponent.class, new ManaComponent(10));
        read(replica, s, s, 1);

        var h = replica.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(50, h.max(), 1e-6);
        assertEquals(30, h.current(), 1e-6);
        var m = replica.getComponent(ManaComponent.class).orElseThrow();
        assertEquals(40, m.max(), 1e-6);
        assertEquals(25, m.current(), 1e-6);
        assertEquals(7, replica.getComponent(LevelComponent.class).orElseThrow().level);
    }

    @Test
    void effectsReachTheReplicaWithTheirPower() {
        var world = new World();
        var effects = new EffectsComponent();
        effects.resume(new StatsComponent(), Effects.STRENGTH, 6, 8, 1.2f);
        var s = write(world.spawn().addComponent(EffectsComponent.class, effects));

        var icons = new EffectIconsComponent();
        read(world.spawn().addComponent(EffectIconsComponent.class, icons), s, s, 1);
        assertEquals(1, icons.size());
        assertEquals(Effects.STRENGTH, icons.effect(0));
        assertEquals(6, icons.secondsLeft(0), 1e-5);
        assertEquals(1.2f, icons.power(0));
    }

    @Test
    void theOwnHeroHearsWhatBecameOfItsClick() {
        var world = new World();
        var melee = new MeleeAttackComponent(null);
        melee.clock.press = 9;
        melee.clock.start(0.8f, 0);
        melee.clock.changeWait(0.5f);
        var s = write(world.spawn().addComponent(MeleeAttackComponent.class, melee)
            .addComponent(PlayerComponent.class, new PlayerComponent()));
        s.inputSeq = 12;

        var own = world.spawn().addComponent(PlayerComponent.class, new PlayerComponent());
        read(own, new Protocol.EntityState(), s, 0);
        var answer = own.getComponent(AttackAnswerComponent.class).orElseThrow();
        assertEquals(12, answer.applied);
        assertEquals(9, answer.started);
        assertEquals(0.5f, answer.wait);

        var other = world.spawn();
        read(other, s, s, 1);
        assertFalse(other.hasComponent(AttackAnswerComponent.class), "no bar shows another's");
    }

    @Test
    void levelZeroRemovesTheBadge() {
        var world = new World();
        var replica = world.spawn().addComponent(LevelComponent.class, new LevelComponent(3));
        var s = new Protocol.EntityState();
        read(replica, s, s, 0);
        assertFalse(replica.hasComponent(LevelComponent.class));
    }

    @Test
    void facingTheAimReachesTheReplicaAndEnds() {
        var world = new World();
        var s = write(world.spawn().addComponent(FaceAimComponent.class, new FaceAimComponent()));
        var replica = world.spawn();
        read(replica, s, s, 1);
        assertTrue(replica.hasComponent(FaceAimComponent.class));
        read(replica, s, new Protocol.EntityState(), 1);
        assertFalse(replica.hasComponent(FaceAimComponent.class));
    }

    @Test
    void aRaisedGuardShowsItsWallWhereItPointsUntilItIsLowered() {
        var world = new World();
        var aim = new AimComponent();
        var server = world.spawn()
            .addComponent(GuardComponent.class, new GuardComponent(150))
            .addComponent(AimComponent.class, aim);
        aim.dir.set(1, 0);
        var before = write(server);
        aim.dir.set(0, 1);
        var after = write(server);

        var replica = world.spawn();
        read(replica, before, after, 0.5f);
        var wall = replica.getComponent(GuardWallComponent.class).orElseThrow();
        assertEquals(150, wall.arc);
        assertEquals(45, wall.dir.angleDeg(), 1e-3);
        assertEquals(1, wall.dir.len(), 1e-5);

        read(replica, after, new Protocol.EntityState(), 1);
        assertFalse(replica.hasComponent(GuardWallComponent.class));
    }

    @Test
    void linksShowTheirLinesUntilTheyEnd() {
        var world = new World();
        var wall = new SpearWallComponent(2);
        wall.linked.add(world.spawn().addComponent(NetIdComponent.class, new NetIdComponent(3)));
        wall.linked.add(world.spawn().addComponent(NetIdComponent.class, new NetIdComponent(9)));
        var server = world.spawn().addComponent(SpearWallComponent.class, wall);
        var s = new Protocol.EntityState();
        s.id = 5;
        for (var field : StateFields.ALL) field.write(server, s);
        // 3 names this one in its own state.
        assertArrayEquals(new int[]{9}, s.links);

        var replica = world.spawn();
        read(replica, s, s, 1);
        assertArrayEquals(new int[]{9}, replica.getComponent(LinkLinesComponent.class).orElseThrow().to);
        read(replica, s, new Protocol.EntityState(), 1);
        assertFalse(replica.hasComponent(LinkLinesComponent.class));
    }

    @Test
    void aSlamShowsItsAreaInEveryStateUntilItIsOver() {
        var world = new World();
        var slam = new SlamComponent(new Slam(3, 4.5f, 1, 1, 1, 5));
        var server = world.spawn().addComponent(SlamComponent.class, slam);
        assertEquals(0, write(server).slamRadius);
        slam.windup = 2;
        slam.windupLeft = 1.5f;
        var before = write(server);
        slam.windupLeft = 1;
        var after = write(server);

        // As if every state before this one was lost.
        var replica = world.spawn();
        read(replica, before, after, 0.5f);
        var area = replica.getComponent(SlamAreaComponent.class).orElseThrow();
        assertEquals(4.5f, area.radius);
        assertEquals(0.375f, area.charge, 1e-6f);
        read(replica, after, new Protocol.EntityState(), 1);
        assertFalse(replica.hasComponent(SlamAreaComponent.class));
    }

    @Test
    void aBossShowsItsHealthAtTheTopInPlaceOfOverItsHead() {
        var world = new World();
        var s = write(EnemySpawner.spawn(world, Enemies.ORC_WARLORD, 0, 0));
        var replica = world.spawn()
            .addComponent(HealthComponent.class, new HealthComponent(1))
            .addComponent(OverheadBarComponent.class, new OverheadBarComponent(Color.RED));
        read(replica, s, s, 1);
        var bar = replica.getComponent(BossBarComponent.class).orElseThrow();
        assertSame(Enemies.ORC_WARLORD, bar.boss);
        assertFalse(replica.hasComponent(OverheadBarComponent.class));
        read(replica, s, s, 1);
        assertSame(bar, replica.getComponent(BossBarComponent.class).orElseThrow(), "its trail goes on");
        assertNull(write(EnemySpawner.spawn(world, Enemies.ORC, 0, 0)).boss);
    }

    @Test
    void aRushShowsItsLaneInEveryStateUntilItIsOver() {
        var world = new World();
        var rush = new RushComponent(new Rush(2, 6, 1, 12, 2, 2, 10));
        var server = world.spawn().addComponent(RushComponent.class, rush);
        assertEquals(0, write(server).rushWidth);

        rush.phase = RushComponent.Phase.WINDUP;
        rush.end.set(7, 3, 2);
        rush.windup = 1;
        rush.windupLeft = 0.75f;
        var before = write(server);
        rush.windupLeft = 0.25f;
        var after = write(server);
        var replica = world.spawn();
        read(replica, before, after, 0.5f);
        var lane = replica.getComponent(RushLaneComponent.class).orElseThrow();
        assertEquals(new com.badlogic.gdx.math.Vector3(7, 3, 2), lane.end);
        assertEquals(rush.rush.halfWidth(), lane.halfWidth);
        assertEquals(0.5f, lane.charge, 1e-6f);

        rush.phase = RushComponent.Phase.RUNNING;
        rush.dust = true;
        var running = write(server);
        assertEquals(1, running.rushCharge);
        assertTrue(running.dashDust);

        rush.phase = RushComponent.Phase.BROKEN;
        read(replica, running, write(server), 1);
        assertFalse(replica.hasComponent(RushLaneComponent.class));
    }

    @Test
    void aHiddenEntitysReplicaIsHiddenUntilItIsSeenAgain() {
        var world = new World();
        var server = world.spawn().addComponent(HiddenComponent.class, new HiddenComponent());
        var replica = world.spawn();
        var hidden = write(server);
        read(replica, hidden, hidden, 1);
        assertTrue(replica.hasComponent(HiddenComponent.class));

        var seen = new Protocol.EntityState();
        read(replica, hidden, seen, 1);
        assertFalse(replica.hasComponent(HiddenComponent.class));
    }

    @Test
    void anAbsorbShieldShowsOnTheReplicaUntilItIsGone() {
        var world = new World();
        var server = world.spawn().addComponent(AbsorbComponent.class, new AbsorbComponent(12, 5));
        var replica = world.spawn();
        var shielded = write(server);
        read(replica, shielded, shielded, 1);
        assertEquals(12, replica.getComponent(AbsorbComponent.class).orElseThrow().amount, 1e-6);

        read(replica, shielded, new Protocol.EntityState(), 1);
        assertFalse(replica.hasComponent(AbsorbComponent.class));
    }

    @Test
    void coinPilesSendTheirAmount() {
        var server = new World().spawn().addComponent(CoinComponent.class, new CoinComponent(3, 0));
        assertEquals(3, write(server).amount);
    }

    @Test
    void theAreaOfADyingTotemIsGoneAtOnce() {
        var world = new World();
        for (var type : List.of(AreaIndicatorComponent.class, DomeIndicatorComponent.class)) {
            var replica = world.spawn()
                .addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent())
                .addComponent(DomeIndicatorComponent.class, new DomeIndicatorComponent());
            var standing = new Protocol.EntityState();
            read(replica, standing, standing, 1);
            assertTrue(replica.hasComponent(type));

            var dying = new Protocol.EntityState();
            dying.dying = true;
            read(replica, standing, dying, 1);
            assertFalse(replica.hasComponent(type));
        }
    }

    @Test
    void aDomeStandsOnACircleOfItsOwnRadiusAndColour() {
        var dome = new DomeIndicatorComponent();
        var state = new Protocol.EntityState();
        state.domeRadius = 3;
        state.domeBottom = 0xFF000080;
        read(new World().spawn().addComponent(DomeIndicatorComponent.class, dome), state, state, 1);

        assertEquals(3, dome.floor.area.radius);
        assertEquals(new com.badlogic.gdx.graphics.Color(1, 0, 0, 1), dome.floor.outline);
        assertTrue(dome.floor.fill.a > 0 && dome.floor.fill.a < 1, "see-through inside");
    }

    @Test
    void movementSpeedsReachTheOwnHero() {
        var world = new World();
        var server = world.spawn()
            .addComponent(io.github.asdru22.fridium.components.control.WasdMovementComponent.class,
                new io.github.asdru22.fridium.components.control.WasdMovementComponent(5.5f))
            .addComponent(io.github.asdru22.fridium.components.physics.JumpComponent.class,
                new io.github.asdru22.fridium.components.physics.JumpComponent(11));
        var jumping = server.getComponent(io.github.asdru22.fridium.components.physics.JumpComponent.class).orElseThrow();
        jumping.airJumps = 2;
        jumping.air.used = 1;
        var s = write(server);
        assertEquals(1, s.airJumpsUsed);

        var walk = new io.github.asdru22.fridium.components.control.WasdMovementComponent(4);
        var jump = new io.github.asdru22.fridium.components.physics.JumpComponent(9);
        var replica = world.spawn()
            .addComponent(io.github.asdru22.fridium.components.control.WasdMovementComponent.class, walk)
            .addComponent(io.github.asdru22.fridium.components.physics.JumpComponent.class, jump);
        read(replica, s, s, 1);
        assertEquals(5.5f, walk.speed, 1e-6f);
        assertEquals(11, jump.speed, 1e-6f);
        assertEquals(2, jump.airJumps);

        var friend = new io.github.asdru22.fridium.components.animation.SquishComponent();
        read(world.spawn().addComponent(io.github.asdru22.fridium.components.animation.SquishComponent.class, friend), s, s, 1);
        assertEquals(1, friend.airJumps, "heard of any hero");
    }

    @Test
    void aHookIsDrawnWhereItIsBetweenTwoStates() {
        var world = new World();
        var hook = new HookComponent(new Vector2(1, 0), 5);
        var server = world.spawn().addComponent(HookComponent.class, hook);
        var none = write(server);
        assertNull(none.hook, "not on its way yet");
        hook.head = new Vector3(2, 1, 1.6f);
        var near = write(server);
        hook.head = new Vector3(4, 1, 1.6f);
        var far = write(server);

        var replica = world.spawn();
        read(replica, none, near, 0.5f);
        var line = replica.getComponent(HookLineComponent.class).orElseThrow();
        assertEquals(new Vector3(2, 1, 1.6f), line.head);
        read(replica, near, far, 0.25f);
        assertEquals(2.5f, line.head.x, 1e-6f);
        read(replica, far, none, 0.5f);
        assertFalse(replica.hasComponent(HookLineComponent.class));
    }

    @Test
    void aChargeAndABeamAreSeenUntilTheyEnd() {
        var world = new World();
        var hero = world.spawn();
        var none = write(hero);
        var charge = new ChargeComponent(HeldWeapon.of(hero));
        charge.full = 1;
        charge.over = 0.5f;
        hero.addComponent(ChargeComponent.class, charge);
        var charging = write(hero);
        var replica = world.spawn();
        read(replica, charging, charging, 1);
        assertEquals(1.5f, replica.getComponent(ChargeStateComponent.class).orElseThrow().fill, 1e-6f);
        read(replica, none, none, 1);
        assertFalse(replica.hasComponent(ChargeStateComponent.class));

        var beam = new BeamComponent(new EternalLight(0.15, 0.2f, 15, 90), charge, new Vector2(1, 0));
        beam.end = new Vector3(5, 0, 2);
        hero.addComponent(BeamComponent.class, beam);
        var shining = write(hero);
        read(replica, shining, shining, 1);
        assertEquals(new Vector3(5, 0, 2), replica.getComponent(BeamLineComponent.class).orElseThrow().end);
        assertEquals(2.5f, replica.getComponent(BeamLineComponent.class).orElseThrow().strength, 1e-6f);
        read(replica, none, none, 1);
        assertFalse(replica.hasComponent(BeamLineComponent.class));
    }

    @Test
    void aWireRunsWhereTheServerSays() {
        var world = new World();
        var corners = List.of(new Vector3(1, 2, 1), new Vector3(4, 2, 1.5f));
        var s = write(world.spawn().addComponent(WireComponent.class, new WireComponent(world.spawn(), null, corners, false, 6, List.of())));
        var replica = world.spawn();
        read(replica, s, s, 1);
        assertEquals(corners, replica.getComponent(WireLineComponent.class).orElseThrow().corners);

        var none = write(world.spawn());
        assertNull(none.wire);
        var other = world.spawn();
        read(other, none, none, 1);
        assertFalse(other.hasComponent(WireLineComponent.class));
    }

    @Test
    void aFieldComesBackToItsFirstCorner() {
        var world = new World();
        var corners = List.of(new Vector3(1, 2, 1), new Vector3(4, 2, 1), new Vector3(3, 5, 1));
        for (boolean closed : new boolean[]{true, false}) {
            var s = write(world.spawn().addComponent(WireComponent.class,
                new WireComponent(world.spawn(), null, corners, closed, 6, List.of())));
            var replica = world.spawn();
            read(replica, s, s, 1);
            var line = replica.getComponent(WireLineComponent.class).orElseThrow();
            assertEquals(closed, line.closed());
            assertEquals(closed ? 4 : 3, line.corners.size());
            assertEquals(corners, line.corners.subList(0, 3));
        }
    }
}
