package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.physics.Reach;

/**
 * Server side: a door standing on the floor, which a hero next to it clicks to take the whole party to another level
 * ({@link io.github.asdru22.fridium.systems.inventory.DoorSystem}).
 */
public final class Door {
    /**
     * How close a hero must be to open a door.
     */
    public static final Reach.Range REACH = new Reach.Range(1.5f, 1f);

    private Door() {
    }

    /**
     * A door at (f, g) leading to the map with id {@code to}.
     */
    public static Entity spawn(World world, String to, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(DoorComponent.class, new DoorComponent(to))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.DOOR, null));
    }
}
