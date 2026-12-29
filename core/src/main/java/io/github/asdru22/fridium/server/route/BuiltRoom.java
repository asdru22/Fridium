package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;


/**
 * A room's level and what built it.
 *
 * @param pin names the source and what it built from, such as {@code map:cave#1a2b3c} or {@code generated:1}: the
 *            same pin means the same level, so a room's saved state, kept by marker tile, applies to it only while its
 *            pin holds
 */
public record BuiltRoom(Level level, String pin) {
    public BuiltRoom {
        if (level == null || pin == null) throw new IllegalArgumentException("A built room needs a level and a pin");
    }
}
