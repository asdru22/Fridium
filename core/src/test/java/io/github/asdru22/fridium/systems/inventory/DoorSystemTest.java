package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.components.inventory.DoorHoldComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.server.route.RoomId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorSystemTest {
    private static final RoomId CAVE = RoomId.spine(2);
    private static final int DOOR = 7;
    private static final float STEP = 0.1f;
    private final List<RoomId> crossed = new ArrayList<>();
    private final List<Entity> refused = new ArrayList<>();
    private final World world = new World();
    private final Entity hero = world.spawn()
        .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
        .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0));

    DoorSystemTest() {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(2, 1, 0))
            .addComponent(DoorComponent.class, new DoorComponent(CAVE, DoorLook.WOODEN))
            .addComponent(NetIdComponent.class, new NetIdComponent(DOOR));
    }

    private void open() {
        world.addSystem(new DoorSystem(new DoorSystem.Listener() {
            @Override
            public void cross(Entity hero, RoomId to) {
                crossed.add(to);
            }

            @Override
            public void refused(Entity hero) {
                refused.add(hero);
            }
        }));
    }

    private void hold(int door, int steps) {
        hero.getComponent(PlayerInputComponent.class).orElseThrow().held = door;
        for (int i = 0; i < steps; i++) world.update(STEP);
    }

    @Test
    void opensAfterASecondHeldAndNotBefore() {
        open();
        hold(DOOR, 9);
        assertTrue(crossed.isEmpty(), "0.9 s is not enough");
        hold(DOOR, 1);
        assertEquals(List.of(CAVE), crossed);
    }

    @Test
    void anEntranceNeverOpens() {
        var entrance = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(2, 1, 0))
            .addComponent(DoorComponent.class, new DoorComponent(CAVE, DoorLook.GATE, null, false))
            .addComponent(NetIdComponent.class, new NetIdComponent(DOOR + 1));
        open();
        hold(DOOR + 1, 30);
        assertTrue(crossed.isEmpty());
        assertTrue(refused.isEmpty());
        assertFalse(entrance.getComponent(DoorComponent.class).orElseThrow().open());
    }

    @Test
    void lettingGoStartsTheHoldOver() {
        open();
        hold(DOOR, 8);
        hold(-1, 1);
        assertEquals(0, hero.getComponent(DoorHoldComponent.class).orElseThrow().seconds);
        hold(DOOR, 9);
        assertTrue(crossed.isEmpty());
        hold(DOOR, 1);
        assertEquals(1, crossed.size());
    }

    @Test
    void walkingOutOfReachStartsTheHoldOver() {
        open();
        hold(DOOR, 8);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(9, 9, 0);
        hold(DOOR, 5);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(1, 1, 0);
        hold(DOOR, 9);
        assertTrue(crossed.isEmpty());
    }

    @Test
    void aDoorWaitsForEveryLivingHeroAndRefusesOnceEachTime() {
        open();
        var friend = world.spawn()
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(TransformComponent.class, new TransformComponent(9, 1, 0));
        hold(DOOR, 20);
        assertTrue(crossed.isEmpty());
        assertEquals(List.of(hero), refused);
        friend.getComponent(TransformComponent.class).orElseThrow().pos.set(3, 1, 0);
        hold(DOOR, 10);
        assertEquals(List.of(CAVE), crossed, "the hold counts from when everyone is there");
        friend.getComponent(TransformComponent.class).orElseThrow().pos.set(9, 1, 0);
        hold(DOOR, 1);
        assertEquals(2, refused.size(), "refused again once the party splits");
    }

    @Test
    void aDyingHeroIsNotWaitedFor() {
        open();
        world.spawn()
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(TransformComponent.class, new TransformComponent(9, 1, 0))
            .addComponent(DyingComponent.class, new DyingComponent());
        hold(DOOR, 10);
        assertEquals(List.of(CAVE), crossed);
    }
}
