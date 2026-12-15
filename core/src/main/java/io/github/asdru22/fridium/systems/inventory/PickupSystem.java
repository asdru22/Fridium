package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Server side: a hero clicks an item in the world, a {@link Protocol.Interact} that {@link #request} queues; if the item
 * is within {@link #RADIUS} of the hero, the hero may take it and the bag has room, it goes in the first free bag cell
 * and the item despawns, and {@code pickedUp} is told the player's connection id and the item's network id, so its
 * client can be sent the new {@link Protocol.InventoryState} and show the item flying to the hero. A full bag, or an item
 * out of reach, leaves the item where it is. Each item goes to one hero only: the first request. Add it after physics,
 * so items have landed.
 */
public final class PickupSystem implements GameSystem {
    /**
     * Tiles, horizontally, within which a hero can take an item it clicked.
     */
    public static final float RADIUS = 3f;
    /**
     * Tiles, vertically, within which a hero can take an item: not one a floor above.
     */
    public static final float REACH_H = 1f;

    /**
     * Told of every item a player's hero took.
     */
    private final Listener pickedUp;
    /**
     * Clicks not handled yet. Filled and drained on the tick thread.
     */
    private final Queue<Request> requests = new ArrayDeque<>();

    public PickupSystem(Listener pickedUp) {
        this.pickedUp = pickedUp;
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

    /**
     * Queues {@code hero}'s click on the item with network id {@code itemId}, for the next update.
     */
    public void request(Entity hero, int itemId) {
        requests.add(new Request(hero, itemId));
    }

    @Override
    public void update(World world, float delta) {
        world.each(ItemComponent.class, item -> item.delay -= delta);
        for (Request r; (r = requests.poll()) != null; ) handle(world, r);
    }

    private void handle(World world, Request request) {
        var hero = request.hero();
        if (!world.contains(hero) || hero.hasComponent(DyingComponent.class)) return;
        var inventory = hero.getComponent(InventoryComponent.class);
        var at = hero.getComponent(TransformComponent.class);
        if (inventory.isEmpty() || at.isEmpty()) return;
        var found = world.find(ItemComponent.class, NetIdComponent.class, (drop, item, id) -> id.id() == request.itemId());
        if (found.isEmpty()) return;
        var drop = found.get();
        var item = drop.getComponent(ItemComponent.class).orElseThrow();
        var t = drop.getComponent(TransformComponent.class);
        if (t.isEmpty() || item.taken || item.delay > 0 || !mayTake(drop, hero)) return;
        if (!Reach.within(at.get().pos, t.get().pos, RADIUS, REACH_H)) return;
        if (!inventory.get().store(item.item)) return;
        item.taken = true;
        world.despawn(drop);
        int itemId = drop.getComponent(NetIdComponent.class).orElseThrow().id();
        hero.getComponent(ClientConnectionComponent.class).ifPresent(c -> pickedUp.pickedUp(c.connectionId(), itemId));
    }

    private record Request(Entity hero, int itemId) {
    }

    @FunctionalInterface
    public interface Listener {
        /**
         * The hero of the player with {@code connectionId} took the item with network id {@code itemId}.
         */
        void pickedUp(int connectionId, int itemId);
    }
}
