package io.github.asdru22.fridium.server.lock;


import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.PlacedProp;

import java.util.List;
import java.util.Set;

/**
 * Which mobs of a room keep one kind of door shut while they live: one per kind of exit, held on
 * {@link io.github.asdru22.fridium.server.route.Exit.Way#lock}. It names them by their markers, from the level alone,
 * so a room rebuilt after a reload locks the same. Mobs from no marker, as {@code /summon}ed ones, lock nothing.
 */
public interface DoorLock {
    /**
     * No fight shuts the door.
     */
    DoorLock NONE = (mobs, door) -> Set.of();
    /**
     * Every mob of the room: a side room cannot be fled.
     */
    DoorLock ROOM_MOBS = (mobs, door) -> Set.copyOf(mobs);
    /**
     * The {@link Guards} in front of the door: the rest of the room is optional.
     */
    DoorLock GUARDS = Guards::of;

    /**
     * The markers, of the room's mob markers {@code mobs}, whose mobs keep {@code door} shut.
     */
    Set<Marker> keepers(List<Marker> mobs, PlacedProp door);
}
