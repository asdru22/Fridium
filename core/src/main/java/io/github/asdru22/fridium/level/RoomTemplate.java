package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.Level;

/**
 * A hand-made map that may be a room of the run: its level and where it may go.
 */
public record RoomTemplate(Level level, RoomPlacement placement) {
}
