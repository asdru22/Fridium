package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * Server side: a living hero opens a door when its player clicks it (a
 * {@link io.github.asdru22.fridium.net.Protocol.Interact} that {@link #request} queues), the hero is in reach and the
 * door awaits nobody. Opening hands the door's destination to whoever moves the party; one click moves everyone.
 */
public final class DoorSystem implements GameSystem {
    private final Consumer<String> cross;
    /**
     * Clicks not handled yet. Filled and drained on the tick thread.
     */
    private final Queue<Request> requests = new ArrayDeque<>();

    /**
     * Calls {@code cross} with the map id of each door opened.
     */
    public DoorSystem(Consumer<String> cross) {
        this.cross = cross;
    }

    /**
     * Queues {@code hero}'s click on the door with network id {@code doorId}, for the next update.
     */
    public void request(Entity hero, int doorId) {
        requests.add(new Request(hero, doorId));
    }

    /**
     * Makes every door of {@code world} wait for {@code names}, or open when it is empty.
     */
    public static void await(World world, List<String> names) {
        var copy = List.copyOf(names);
        world.each(DoorComponent.class, door -> door.waiting = copy);
    }

    @Override
    public void update(World world, float delta) {
        for (Request r; (r = requests.poll()) != null; ) handle(world, r);
    }

    private void handle(World world, Request request) {
        var hero = request.hero();
        if (!world.contains(hero) || hero.hasComponent(DyingComponent.class)) return;
        var from = hero.getComponent(TransformComponent.class);
        if (from.isEmpty()) return;
        var found = world.find(DoorComponent.class, NetIdComponent.class, (e, d, id) -> id.id() == request.doorId());
        if (found.isEmpty()) return;
        var door = found.get().getComponent(DoorComponent.class).orElseThrow();
        var at = found.get().getComponent(TransformComponent.class);
        if (at.isEmpty() || !door.open() || !Reach.within(from.get().pos, at.get().pos, Door.REACH)) return;
        requests.clear();
        cross.accept(door.to);
    }

    private record Request(Entity hero, int doorId) {
    }
}
