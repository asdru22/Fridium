package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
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
    public static final float GRAVITY = 30;

    private Item() {
    }

    public static Entity spawn(World world, ItemDef def, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(ItemComponent.class, new ItemComponent(def, 0.5f))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ITEM, def.id()));
    }

}
