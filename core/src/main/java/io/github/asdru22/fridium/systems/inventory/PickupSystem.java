package io.github.asdru22.fridium.systems.inventory;

import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Server side: a living hero walking over an item in the world puts it in the first free bag cell and the item
 * despawns; the player's client is sent the new {@link Protocol.InventoryState}. A full bag leaves the item where it
 * is. Each item goes to one hero only, the first in spawn order within {@link #RADIUS}. Add it after physics, so
 * items have landed.
 */
public final class PickupSystem implements GameSystem {
    /**
     * Tiles, horizontally, within which a hero picks an item up.
     */
    public static final float RADIUS = 0.75f;
    /**
     * Tiles, vertically, within which a hero picks an item up: not one a floor above.
     */
    public static final float REACH_H = 1f;

    private final Server server;

    public PickupSystem(Server server) {
        this.server = server;
    }

    /**
     * A public item is for any hero; one only some clients see, such as loot, is only for their heroes.
     */
    private static boolean mayTake(Entity drop, Entity hero) {
        var visibility = drop.getComponent(VisibilityComponent.class);
        if (visibility.isEmpty()) return true;
        return hero.getComponent(ClientConnectionComponent.class)
            .map(c -> visibility.get().visibleTo().test(c.connectionId())).orElse(false);
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ItemComponent.class, TransformComponent.class, (drop, item, at) -> {
            item.delay -= delta;
            if (item.delay > 0) return;
            world.eachEntity(InventoryComponent.class, TransformComponent.class, (hero, inventory, t) -> {
                if (item.taken || hero.hasComponent(DyingComponent.class) || !mayTake(drop, hero)) return;
                float df = t.pos.x - at.pos.x, dg = t.pos.y - at.pos.y;
                if (df * df + dg * dg > RADIUS * RADIUS || Math.abs(t.pos.z - at.pos.z) > REACH_H) return;
                if (!inventory.store(item.def)) return;
                item.taken = true;
                world.despawn(drop);
                hero.getComponent(ClientConnectionComponent.class).ifPresent(connection -> {
                    var state = new Protocol.InventoryState();
                    state.cells = inventory.ids();
                    server.sendToTCP(connection.connectionId(), state);
                });
            });
        });
    }
}
