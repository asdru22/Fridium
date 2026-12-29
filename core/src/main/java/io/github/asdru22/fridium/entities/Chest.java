package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Set;

/**
 * Server side: a chest on the floor that every player opens once, for their own {@code table} roll, by pressing the
 * interact key next to it ({@link io.github.asdru22.fridium.systems.inventory.ChestSystem}).
 */
public final class Chest {
    /**
     * How close a hero must be to open a chest.
     */
    public static final Reach.Range REACH = new Reach.Range(1.5f, 1f);
    private Chest() {
    }

    public static Entity spawn(World world, LootTable table, float f, float g) {
        return spawn(world, table, Set.of(), f, g);
    }

    /**
     * A chest nobody sees or opens while a mob from one of the markers {@code keepers} lives.
     */
    public static Entity spawn(World world, LootTable table, Set<Marker> keepers, float f, float g) {
        var chest = new ChestComponent(table, keepers);
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(ChestComponent.class, chest)
            // A chest a player opened is gone for them only.
            .addComponent(VisibilityComponent.class, new VisibilityComponent(id -> !chest.shut && !chest.openedBy.contains(id)))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.CHEST, null));
    }
}
