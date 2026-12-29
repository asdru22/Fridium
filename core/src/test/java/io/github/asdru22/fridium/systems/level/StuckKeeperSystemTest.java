package io.github.asdru22.fridium.systems.level;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.AggressorComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.KeeperComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.entities.EnemySpawner;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class StuckKeeperSystemTest {
    /**
     * A block four high at (8, 2), and a wall across the right with a pocket behind it.
     */
    private final Level level = Level.parse(
        "################",
        "#..........#...#",
        "#.......4..#...#",
        "#..........#...#",
        "################");
    private final Marker marker = new Marker(MarkerKind.MOB, 2, 2, "orcs");
    private final World world = new World()
        .addSystem(new DoorLockSystem())
        .addSystem(new StuckKeeperSystem(level, NavGrid.of(level)))
        .addSystem((w, delta) -> w.each(HitsTakenComponent.class, taken -> taken.hits.clear()));
    private final Entity hero = world.spawn()
        .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
        .addComponent(TransformComponent.class, new TransformComponent(1, 1, Level.FLOOR_H));
    private final Entity mob = EnemySpawner.spawn(world, Enemies.ORC, 2, 2)
        .addComponent(SpawnMarkerComponent.class, new SpawnMarkerComponent(marker));
    private final DoorComponent door = new DoorComponent(RoomId.spine(2), DoorLook.WOODEN);

    StuckKeeperSystemTest() {
        door.keepers = Set.of(marker);
        world.spawn().addComponent(DoorComponent.class, door);
        at().z = level.top(2, 2);
        mob.getComponent(RoamComponent.class)
            .ifPresent(roam -> roam.home.z = at().z);
        run(1);
    }

    private Vector3 at() {
        return mob.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private void run(float seconds) {
        for (int i = 0; i < Math.round(seconds * 4); i++) world.update(0.25f);
    }

    /**
     * Stands the mob at (f, g) on that tile's top, angry with the hero and with a path.
     */
    private void stuckAt(float f, float g) {
        at().set(f, g, level.top(Math.round(f), Math.round(g)));
        mob.getComponent(AggroComponent.class).orElseThrow().provoke(hero);
        var ai = mob.getComponent(ChaseAIComponent.class).orElseThrow();
        ai.chasing = true;
        ai.path.add(new GridPoint2(3, 3));
    }

    private void assertSentHome() {
        assertEquals(2, at().x);
        assertEquals(2, at().y);
        assertEquals(level.top(2, 2), at().z);
        assertNull(mob.getComponent(AggroComponent.class).orElseThrow().target);
        var ai = mob.getComponent(ChaseAIComponent.class).orElseThrow();
        assertFalse(ai.chasing);
        assertTrue(ai.path.isEmpty());
    }

    @Test
    void aMobNobodyReachesGoesBackToItsMarkerAsHurtAsItWas() {
        var health = mob.getComponent(HealthComponent.class).orElseThrow();
        health.hurt(5);
        run(0.25f);
        stuckAt(14, 2);
        run(19.5f);
        assertEquals(14, at().x, "not yet");
        run(0.5f);
        assertSentHome();
        assertEquals(health.max() - 5, health.current());
        assertTrue(door.shut, "it still keeps the door");
    }

    @Test
    void aMobInTheMiddleOfARushFinishesItFirst() {
        stuckAt(14, 2);
        mob.addComponent(CommittedComponent.class, new CommittedComponent());
        run(21);
        assertEquals(14, at().x);
        assertSame(hero, mob.getComponent(AggroComponent.class).orElseThrow().target);
        mob.removeComponent(CommittedComponent.class);
        run(0.25f);
        assertSentHome();
    }

    @Test
    void aMobPushedOntoASpotItCannotLeaveGoesBackThoughNear() {
        // Close enough to be within its roaming, were it on the floor.
        var near = new Marker(MarkerKind.MOB, 6, 2, "orcs");
        mob.addComponent(SpawnMarkerComponent.class, new SpawnMarkerComponent(near));
        door.keepers = Set.of(near);
        mob.getComponent(RoamComponent.class).orElseThrow().home.set(6, 2, level.top(6, 2));
        stuckAt(8, 2);
        run(21);
        assertEquals(6, at().x);
        assertEquals(level.top(6, 2), at().z);
    }

    @Test
    void aGuardThatNeverLeftItsMarkerDoesNotMove() {
        for (int i = 0; i < 5; i++) {
            at().set(3.5f, 1.5f, level.top(4, 2));
            run(21);
            assertEquals(3.5f, at().x);
            assertEquals(1.5f, at().y);
        }
    }

    @Test
    void hitsFromAnyoneKeepTheTimerAtZero() {
        var hits = new HitResolver(new SplittableRandom(1));
        // A totem, a pet or an arrow's shooter: whatever lands the hit.
        var totem = world.spawn();
        stuckAt(14, 2);
        run(15);
        hits.land(totem, mob, new Hit(1, false, Hit.Kind.RANGED), new Vector2(), 0);
        run(19);
        assertEquals(14, at().x);
        mob.getComponent(HitsTakenComponent.class).orElseThrow().add(null, new Hit(1, false, Hit.Kind.MELEE).block());
        run(19);
        assertEquals(14, at().x, "a blocked hit reached it too");
        // Damage that is no hit.
        mob.getComponent(HealthComponent.class).orElseThrow().hurt(1);
        run(19);
        assertEquals(14, at().x);
        run(2);
        assertEquals(2, at().x);
    }

    @Test
    void landingAHitItselfKeepsTheTimerAtZero() {
        stuckAt(14, 2);
        run(15);
        mob.getOrAdd(AggressorComponent.class, AggressorComponent::new).ago = 0;
        run(15);
        assertEquals(14, at().x);
    }

    @Test
    void theTimerStandsStillWhileTimeDoesAndWithNoLivingHero() {
        stuckAt(14, 2);
        hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        run(60);
        assertEquals(14, at().x);
        hero.removeComponent(TimeStoppedComponent.class);
        hero.addComponent(DyingComponent.class, new DyingComponent());
        run(60);
        assertEquals(14, at().x);
        assertEquals(0, mob.getComponent(KeeperComponent.class).orElseThrow().quiet, 1.01f);
    }

    @Test
    void aMobThatKeepsNoDoorIsLeftAlone() {
        var other = EnemySpawner.spawn(world, Enemies.ORC, 14, 2);
        run(30);
        assertEquals(14, other.getComponent(TransformComponent.class).orElseThrow().pos.x);
    }
}
