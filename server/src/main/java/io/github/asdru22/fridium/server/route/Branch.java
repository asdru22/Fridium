package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RoomId;

/**
 * One side branch of a depth: {@code length} rooms in a row off the spine room, numbered from 1. What each room holds
 * is up to {@link Route#contents}.
 *
 * @param number its branch number in its {@link RoomId}s, from 1
 */
public record Branch(int depth, int number, int length) {
    public Branch {
        if (number < 1 || length < 1) throw new IllegalArgumentException("branch " + number + ", length " + length);
    }

    /**
     * Room {@code index} of this branch, from 1.
     */
    public RoomId room(int index) {
        if (index < 1 || index > length)
            throw new IllegalArgumentException("room " + index + " of a branch of " + length);
        return new RoomId(depth, number, index);
    }

    /**
     * The last room, with the shortcut back to the spine room.
     */
    public RoomId last() {
        return room(length);
    }
}
