package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.inventory.DoorHoldComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorSystemTest {
    private static final int DOOR = 7;
    private static final float STEP = 0.1f;
    private final List<String> crossed = new ArrayList<>();
    private final List<Entity> refused = new ArrayList<>();
    private final World world = new World();
    private final Entity hero = world.spawn()
        .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
        .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0));

    DoorSystemTest() {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(2, 1, 0))
            .addComponent(DoorComponent.class, new DoorComponent("cave"))
            .addComponent(NetIdComponent.class, new NetIdComponent(DOOR));
    }

    private void open(boolean mayOpen) {
        world.addSystem(new DoorSystem(e -> mayOpen, new DoorSystem.Listener() {
            @Override
            public void cross(Entity hero, String to) {
                crossed.add(to);
            }

            @Override
            public void refused(Entity hero) {
                refused.add(hero);
            }
        }));
    }

    private void hold(int door, int steps) {
        hero.getComponent(PlayerInputComponent.class).orElseThrow().door = door;
        for (int i = 0; i < steps; i++) world.update(STEP);
    }

    @Test
    void opensAfterASecondHeldAndNotBefore() {
        open(true);
        hold(DOOR, 9);
        assertTrue(crossed.isEmpty(), "0.9 s is not enough");
        hold(DOOR, 1);
        assertEquals(List.of("cave"), crossed);
    }

    @Test
    void lettingGoStartsTheHoldOver() {
        open(true);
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
        open(true);
        hold(DOOR, 8);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(9, 9, 0);
        hold(DOOR, 5);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(1, 1, 0);
        hold(DOOR, 9);
        assertTrue(crossed.isEmpty());
    }

    @Test
    void aHeroThatMayNotOpenIsRefusedOncePerHold() {
        open(false);
        hold(DOOR, 20);
        assertTrue(crossed.isEmpty());
        assertEquals(List.of(hero), refused);
        hold(-1, 1);
        hold(DOOR, 1);
        assertEquals(2, refused.size(), "a new hold is refused again");
    }
}
