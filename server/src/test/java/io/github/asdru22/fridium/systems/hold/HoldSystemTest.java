package io.github.asdru22.fridium.systems.hold;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.hold.HoldComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HoldSystemTest {
    private static final RoomId CAVE = RoomId.spine(2);
    private static final int DOOR = 7;
    private static final int GRAVE = 8;
    /**
     * Exact in binary, so the holds of {@link Props#DOOR} (8 steps) and {@link Props#GRAVE} (40) are whole numbers of steps.
     */
    private static final float STEP = 0.125f;
    private final List<Entity> done = new ArrayList<>();
    private final List<Txt> refused = new ArrayList<>();
    private final World world = new World()
        .addSystem(new HoldSystem(new HoldSystem.Listener() {
            @Override
            public void done(Entity hero, Entity held) {
                done.add(held);
            }

            @Override
            public void refused(Entity hero, Txt reason) {
                refused.add(reason);
            }
        }))
        // Hits taken last only one tick, as SnapshotSystem clears them.
        .addSystem((w, delta) -> w.each(HitsTakenComponent.class, taken -> taken.hits.clear()));
    private final Entity hero = world.spawn()
        .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
        .addComponent(TransformComponent.class, new TransformComponent(1, 1, Level.FLOOR_H));
    private final Entity door = withId(Door.spawn(world, CAVE, DoorLook.WOODEN, true, 2, 1, Props.DOOR.facing(0)), DOOR);
    private final Entity grave = withId(Tombstone.spawn(world, "Ann", 1, 2), GRAVE);

    private static Entity withId(Entity e, int id) {
        return e.addComponent(NetIdComponent.class, new NetIdComponent(id));
    }

    private void hold(int id, int steps) {
        hero.getComponent(PlayerInputComponent.class).orElseThrow().held = id;
        for (int i = 0; i < steps; i++) world.update(STEP);
    }

    private HoldComponent holding() {
        return hero.getComponent(HoldComponent.class).orElseThrow();
    }

    private void moveHero(float f, float g) {
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(f, g, Level.FLOOR_H);
    }

    @Test
    void holdingNothingIsNoHold() {
        hold(-1, 50);
        assertTrue(done.isEmpty());
        assertEquals(0, holding().fraction());
    }

    @Test
    void holdingSomethingElseStartsTheHoldOver() {
        hold(GRAVE, 30);
        hold(DOOR, 7);
        assertTrue(done.isEmpty(), "the door counts from when it was taken hold of");
        hold(GRAVE, 39);
        assertTrue(done.isEmpty(), "so does the grave, taken hold of again");
        hold(GRAVE, 1);
        assertEquals(List.of(grave), done);
    }

    @Test
    void holdingAnUnknownIdIsNoHold() {
        hold(GRAVE + 1, 50);
        assertTrue(done.isEmpty());
        assertEquals(0, holding().fraction());
    }

    @Test
    void aDyingHeroHoldsNothing() {
        hero.addComponent(DyingComponent.class, new DyingComponent());
        hold(GRAVE, 50);
        hold(DOOR, 50);
        assertTrue(done.isEmpty());
    }

    @Test
    void theFractionGrowsToOne() {
        hold(DOOR, 4);
        assertEquals(0.5f, holding().fraction());
    }

    @Nested
    class Doors {
        @Test
        void opensAfterASecondHeldAndNotBefore() {
            hold(DOOR, 7);
            assertTrue(done.isEmpty(), "0.875 s is not enough");
            hold(DOOR, 1);
            assertEquals(List.of(door), done);
        }

        @Test
        void anEntranceIsNeverHeld() {
            var entrance = withId(Door.spawn(world, CAVE, DoorLook.GATE, false, 2, 1, Props.DOOR.facing(0)), DOOR + 10);
            hold(DOOR + 10, 30);
            assertTrue(done.isEmpty());
            assertTrue(refused.isEmpty());
            assertFalse(entrance.getComponent(DoorComponent.class).orElseThrow().open());
        }

        @Test
        void aDoorAwaitingSomeoneIsNotHeld() {
            door.getComponent(DoorComponent.class).orElseThrow().waiting = List.of("Bo");
            hold(DOOR, 30);
            assertTrue(done.isEmpty());
            assertTrue(refused.isEmpty());
        }

        @Test
        void lettingGoStartsTheHoldOver() {
            hold(DOOR, 6);
            hold(-1, 1);
            assertEquals(0, holding().seconds);
            hold(DOOR, 7);
            assertTrue(done.isEmpty());
            hold(DOOR, 1);
            assertEquals(1, done.size());
        }

        @Test
        void walkingOutOfReachStartsTheHoldOver() {
            hold(DOOR, 6);
            moveHero(9, 9);
            hold(DOOR, 5);
            moveHero(1, 1);
            hold(DOOR, 7);
            assertTrue(done.isEmpty());
        }

        @Test
        void waitsForEveryLivingHeroAndRefusesOnceEachTime() {
            var friend = world.spawn()
                .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
                .addComponent(TransformComponent.class, new TransformComponent(9, 1, Level.FLOOR_H));
            hold(DOOR, 20);
            assertTrue(done.isEmpty());
            assertEquals(List.of(Txt.DOOR_GATHER), refused);
            friend.getComponent(TransformComponent.class).orElseThrow().pos.set(3, 1, Level.FLOOR_H);
            hold(DOOR, 8);
            assertEquals(List.of(door), done, "the hold counts from when everyone is there");
            friend.getComponent(TransformComponent.class).orElseThrow().pos.set(9, 1, Level.FLOOR_H);
            hold(DOOR, 1);
            assertEquals(2, refused.size(), "refused again once the party splits");
        }

        @Test
        void aDoorShutDuringAHoldStartsItOverAndSaysWhy() {
            var component = door.getComponent(DoorComponent.class).orElseThrow();
            hold(DOOR, 6);
            component.shut = true;
            hold(DOOR, 20);
            assertTrue(done.isEmpty());
            assertEquals(0, holding().seconds);
            assertEquals(List.of(Txt.DOOR_SHUT), refused);
            component.shut = false;
            hold(DOOR, 7);
            assertTrue(done.isEmpty());
            hold(DOOR, 1);
            assertEquals(List.of(door), done);
        }

        @Test
        void aDyingHeroIsNotWaitedFor() {
            world.spawn()
                .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
                .addComponent(TransformComponent.class, new TransformComponent(9, 1, Level.FLOOR_H))
                .addComponent(DyingComponent.class, new DyingComponent());
            hold(DOOR, 8);
            assertEquals(List.of(door), done);
        }
    }

    @Nested
    class Graves {
        private void hit(Hit hit) {
            hero.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).add(null, hit);
        }

        @Test
        void bringsTheHeroBackAfterFiveSecondsHeldAndNotBefore() {
            hold(GRAVE, 39);
            assertTrue(done.isEmpty(), "4.875 s is not enough");
            hold(GRAVE, 1);
            assertEquals(List.of(grave), done);
        }

        @Test
        void lettingGoStartsTheHoldOver() {
            hold(GRAVE, 30);
            hold(-1, 1);
            assertEquals(0, holding().seconds);
            hold(GRAVE, 39);
            assertTrue(done.isEmpty());
            hold(GRAVE, 1);
            assertEquals(1, done.size());
        }

        @Test
        void walkingOutOfReachStartsTheHoldOver() {
            hold(GRAVE, 30);
            moveHero(9, 9);
            hold(GRAVE, 5);
            moveHero(1, 1);
            hold(GRAVE, 39);
            assertTrue(done.isEmpty());
        }

        @Test
        void damageStartsTheHoldOverWhileTheButtonStaysDown() {
            hold(GRAVE, 30);
            hit(new Hit(1, false, Hit.Kind.MELEE));
            hold(GRAVE, 1);
            assertEquals(0, holding().seconds, "the hit tick counts nothing");
            hold(GRAVE, 39);
            assertTrue(done.isEmpty());
            hold(GRAVE, 1);
            assertEquals(1, done.size());
            assertTrue(refused.isEmpty(), "damage tells nobody");
        }

        @Test
        void aDodgedHitDoesNotStopTheHold() {
            hold(GRAVE, 30);
            hit(new Hit(1, false, Hit.Kind.MELEE).dodge());
            hold(GRAVE, 10);
            assertEquals(1, done.size());
        }

        @Test
        void aBlockedHitDoesNotStopTheHold() {
            hold(GRAVE, 30);
            hit(new Hit(1, false, Hit.Kind.MELEE).block());
            hold(GRAVE, 10);
            assertEquals(1, done.size());
        }

        @Test
        void anotherHeroAwayDoesNotStopARevive() {
            world.spawn()
                .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
                .addComponent(TransformComponent.class, new TransformComponent(9, 9, Level.FLOOR_H));
            hold(GRAVE, 40);
            assertEquals(List.of(grave), done);
        }
    }
}
