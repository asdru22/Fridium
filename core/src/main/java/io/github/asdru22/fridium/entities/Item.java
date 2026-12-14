package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;

public final class Item {
    public static final float GRAVITY = 30;

    private Item() {
    }


    public static Entity spawn(World world, ItemDef def, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.HERO, def.id()));
    }


}
