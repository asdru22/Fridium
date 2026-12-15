package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.SplittableRandom;

/**
 * Server side: a living hero opens a chest for their player when the player presses the interact key over it (a
 * {@link io.github.asdru22.fridium.net.Protocol.Interact} that {@link #request} queues) and the hero is in reach. It
 * opens once per player: that player's own roll of the chest's table drops beside it, for them only, and the chest
 * disappears from their view ({@link io.github.asdru22.fridium.entities.Chest}). Other players still see it and open it
 * for their own roll. Add it after physics, so the drops land.
 */
public final class ChestSystem implements GameSystem {
    /**
     * Tiles, horizontally, within which a hero opens a chest.
     */
    public static final float RADIUS = 1.5f;
    /**
     * Tiles, vertically, within which a hero opens a chest.
     */
    public static final float REACH_H = 1f;

    private final SplittableRandom rng;
    /**
     * Interact presses not handled yet. Filled and drained on the tick thread.
     */
    private final Queue<Request> requests = new ArrayDeque<>();

    public ChestSystem(SplittableRandom rng) {
        this.rng = rng;
    }

    /**
     * Queues {@code hero}'s interact press over the chest with network id {@code chestId}, for the next update.
     */
    public void request(Entity hero, int chestId) {
        requests.add(new Request(hero, chestId));
    }

    @Override
    public void update(World world, float delta) {
        for (Request r; (r = requests.poll()) != null; ) handle(world, r);
    }

    private void handle(World world, Request request) {
        var hero = request.hero();
        if (!world.contains(hero) || hero.hasComponent(DyingComponent.class)) return;
        var connection = hero.getComponent(ClientConnectionComponent.class);
        var from = hero.getComponent(TransformComponent.class);
        if (connection.isEmpty() || from.isEmpty()) return;
        var found = world.find(ChestComponent.class, NetIdComponent.class, (e, c, id) -> id.id() == request.chestId());
        if (found.isEmpty()) return;
        var contents = found.get().getComponent(ChestComponent.class).orElseThrow();
        var at = found.get().getComponent(TransformComponent.class);
        int id = connection.get().connectionId();
        if (at.isEmpty() || contents.openedBy.contains(id)) return;
        if (!Reach.within(from.get().pos, at.get().pos, RADIUS, REACH_H)) return;
        contents.openedBy.add(id);
        LootDrops.dropFor(world, rng, contents.table, new Vector3(at.get().pos), id);
    }

    private record Request(Entity hero, int chestId) {
    }
}
