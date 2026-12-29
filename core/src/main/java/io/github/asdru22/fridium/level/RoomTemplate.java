package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.RoomPlacement;

/**
 * A hand-made map that may be a room of the run: its level and where it may go.
 */
public record RoomTemplate(Level level, RoomPlacement placement) {
}
