package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;

/**
 * Builds the level of a room of the run. Its door markers become the room's exits as {@link DoorPlan} says, so a
 * builder places one per {@link Route#exits exit}, best naming it.
 */
@FunctionalInterface
public interface RoomLevels {
    /**
     * The level of {@code room}, a room of {@code route}, whose rolls follow from {@code seed} (the room's own,
     * {@link RoomId#seed}): the same every time.
     *
     * @throws RuntimeException if it cannot be built
     */
    Level build(RoomId room, Route route, long seed);
}
