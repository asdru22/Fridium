package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.inventory.DoorHoldComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.server.route.RoomId;

import java.util.List;

/**
 * Server side: a living hero opens a door once its player has held the button on it
 * ({@link PlayerInputComponent#door}) for {@link Door#HOLD} seconds, in reach the whole time, while the door awaits
 * nobody and every living hero of the world is within {@link Door#GATHER} of it: the party goes through together.
 * Letting go, walking out of reach or holding another door starts the hold over. While someone is missing the hold
 * does not count, and the hero holding is refused once each time the party is not all there. Opening hands the hero and the door's destination to the {@link Listener}, which
 * moves the party.
 */
public final class DoorSystem implements GameSystem {
    private final Listener listener;

    public DoorSystem(Listener listener) {
        this.listener = listener;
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
        world.eachEntity(PlayerInputComponent.class, TransformComponent.class, (hero, in, at) -> {
            var hold = hero.getOrAdd(DoorHoldComponent.class, DoorHoldComponent::new);
            var door = in.door < 0 || hero.hasComponent(DyingComponent.class) ? null : openDoorInReach(world, in.door, at);
            if (door == null) {
                hold.release();
                return;
            }
            if (hold.door != in.door) hold.start(in.door);
            if (!gathered(world, door)) {
                if (!hold.refused) listener.refused(hero);
                hold.refused = true;
                hold.seconds = 0;
                return;
            }
            hold.refused = false;
            hold.seconds += delta;
            if (hold.seconds < Door.HOLD) return;
            hold.release();
            listener.cross(hero, door.getComponent(DoorComponent.class).orElseThrow().to);
        });
    }

    /**
     * Whether every living hero of {@code world} is within {@link Door#GATHER} of {@code door}.
     */
    private static boolean gathered(World world, Entity door) {
        var at = door.getComponent(TransformComponent.class).orElseThrow().pos;
        return world.find(PlayerInputComponent.class, TransformComponent.class,
            (hero, in, t) -> !hero.hasComponent(DyingComponent.class) && !Reach.within(t.pos, at, Door.GATHER)).isEmpty();
    }

    /**
     * The door with network id {@code id} if it awaits nobody and a hero at {@code from} reaches it, else null.
     */
    private static Entity openDoorInReach(World world, int id, TransformComponent from) {
        var found = world.find(DoorComponent.class, NetIdComponent.class, (e, d, netId) -> netId.id() == id);
        if (found.isEmpty()) return null;
        var door = found.get().getComponent(DoorComponent.class).orElseThrow();
        var at = found.get().getComponent(TransformComponent.class);
        if (at.isEmpty() || !door.open() || !Reach.within(from.pos, at.get().pos, Door.REACH)) return null;
        return found.get();
    }

    /**
     * What a hero holding a door asks for.
     */
    public interface Listener {
        /**
         * {@code hero} opened a door leading to room {@code to}, with the whole party at it.
         */
        void cross(Entity hero, RoomId to);

        /**
         * {@code hero} holds a door while some living hero is not near it.
         */
        void refused(Entity hero);
    }
}
