package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Server side: an item lying in the world, for {@link io.github.asdru22.fridium.systems.inventory.PickupSystem}.
 */
public final class Item {
    /**
     * Fall acceleration of a dropped item, in tiles per second squared.
     */
    private static final float GRAVITY = 30;
    /**
     * Seconds after it appears before a hero may take it, so a dropped item is not grabbed back at once.
     */
    private static final float PICKUP_DELAY = 0.5f;

    private Item() {
    }

    /**
     * A public item: every client sees it and any hero may take it, like one a player dropped for others.
     */
    public static Entity spawn(World world, ItemDef def, float f, float g) {
        return spawn(world, def, f, g, Level.FLOOR_H);
    }

    /**
     * Loot for one player: only the client with {@code connectionId} is sent it, and only its hero may take it.
     */
    public static Entity spawnFor(World world, ItemDef def, float f, float g, float h, int connectionId) {
        return spawn(world, def, f, g, h).addComponent(VisibilityComponent.class, VisibilityComponent.only(connectionId));
    }

    private static Entity spawn(World world, ItemDef def, float f, float g, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(ItemComponent.class, new ItemComponent(def, PICKUP_DELAY))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ITEM, def.id()));
    }
}
