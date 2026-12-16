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

import java.util.List;
import java.util.function.Predicate;

/**
 * Server side: a living hero opens a door once its player has held the button on it
 * ({@link PlayerInputComponent#door}) for {@link Door#HOLD} seconds, in reach the whole time, while the door awaits
 * nobody. Letting go, walking out of reach or holding another door starts the hold over. Opening hands the hero and
 * the door's destination to the {@link Listener}, which moves whoever goes through. A hero that may not open doors
 * here, such as a guest in the lobby, is refused once per hold.
 */
public final class DoorSystem implements GameSystem {
    private final Listener listener;
    /**
     * Whether a hero may open the doors of this world.
     */
    private final Predicate<Entity> mayOpen;

    public DoorSystem(Predicate<Entity> mayOpen, Listener listener) {
        this.mayOpen = mayOpen;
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
            if (!mayOpen.test(hero)) {
                if (!hold.refused) listener.refused(hero);
                hold.refused = true;
                return;
            }
            hold.seconds += delta;
            if (hold.seconds < Door.HOLD) return;
            hold.release();
            listener.cross(hero, door.to);
        });
    }

    /**
     * The door with network id {@code id} if it awaits nobody and a hero at {@code from} reaches it, else null.
     */
    private static DoorComponent openDoorInReach(World world, int id, TransformComponent from) {
        var found = world.find(DoorComponent.class, NetIdComponent.class, (e, d, netId) -> netId.id() == id);
        if (found.isEmpty()) return null;
        var door = found.get().getComponent(DoorComponent.class).orElseThrow();
        var at = found.get().getComponent(TransformComponent.class);
        if (at.isEmpty() || !door.open() || !Reach.within(from.pos, at.get().pos, Door.REACH)) return null;
        return door;
    }

    /**
     * What a hero holding a door asks for.
     */
    public interface Listener {
        /**
         * {@code hero} opened a door leading to the map with id {@code to}.
         */
        void cross(Entity hero, String to);

        /**
         * {@code hero} holds a door it may not open.
         */
        void refused(Entity hero);
    }
}
